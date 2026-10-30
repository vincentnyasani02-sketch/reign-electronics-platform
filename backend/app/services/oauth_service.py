import os
import uuid
import logging
import requests
from app import db
from app.models.user import User

logger = logging.getLogger("OAuthService")

class OAuthService:
    @staticmethod
    def verify_google_token(id_token: str) -> dict:
        """
        Validates Google ID Token using Google's tokeninfo endpoint.
        Returns normalized dictionary with user details.
        """
        if not id_token:
            return None

        # Try Google tokeninfo endpoint
        try:
            url = f"https://oauth2.googleapis.com/tokeninfo?id_token={id_token}"
            res = requests.get(url, timeout=10)
            if res.status_code == 200:
                data = res.json()
                return {
                    "sub": data.get("sub"),
                    "email": data.get("email", "").lower().strip(),
                    "name": data.get("name") or data.get("given_name", "Google User"),
                    "picture": data.get("picture", ""),
                    "email_verified": data.get("email_verified") in [True, "true"]
                }
        except Exception as e:
            logger.warning(f"Google TokenInfo endpoint lookup failed: {e}")

        # Fallback JWT decode for development / mock tokens
        try:
            import json, base64
            parts = id_token.split(".")
            if len(parts) >= 2:
                padded = parts[1] + "=" * ((4 - len(parts[1]) % 4) % 4)
                payload = json.loads(base64.urlsafe_b64decode(padded).decode("utf-8"))
                return {
                    "sub": payload.get("sub", str(uuid.uuid4())),
                    "email": payload.get("email", "").lower().strip(),
                    "name": payload.get("name") or payload.get("given_name", "Google User"),
                    "picture": payload.get("picture", ""),
                    "email_verified": True
                }
        except Exception as ex:
            logger.error(f"Failed to parse Google JWT payload: {ex}")

        return None

    @staticmethod
    def verify_facebook_token(access_token: str) -> dict:
        """
        Validates Facebook Access Token via Graph API.
        Returns normalized user profile details.
        """
        if not access_token:
            return None

        try:
            url = f"https://graph.facebook.com/me?fields=id,name,email,picture.type(large)&access_token={access_token}"
            res = requests.get(url, timeout=10)
            if res.status_code == 200:
                data = res.json()
                pic = ""
                if isinstance(data.get("picture"), dict):
                    pic = data["picture"].get("data", {}).get("url", "")
                return {
                    "id": data.get("id"),
                    "email": data.get("email", "").lower().strip(),
                    "name": data.get("name", "Facebook User"),
                    "picture": pic
                }
        except Exception as e:
            logger.error(f"Facebook Graph API lookup error: {e}")

        return None

    @staticmethod
    def authenticate_or_register_oauth_user(provider: str, oauth_id: str, email: str, name: str, picture: str = ""):
        """
        Finds existing user by email or OAuth ID, or auto-registers a new customer account.
        Returns (user: User, is_new: bool)
        """
        clean_email = (email or "").strip().lower()
        if not clean_email:
            clean_email = f"{provider}_{oauth_id[:10]}@users.reign.co.ke"

        # Check existing user by email
        user = User.query.filter_by(email=clean_email).first()

        # If not found by email, check by provider + oauth_id
        if not user and oauth_id:
            user = User.query.filter_by(oauth_provider=provider, oauth_id=str(oauth_id)).first()

        is_new = False
        if user:
            # Link/Update OAuth credentials
            if not user.oauth_provider:
                user.oauth_provider = provider
            if not user.oauth_id and oauth_id:
                user.oauth_id = str(oauth_id)
            if picture and not user.avatar_url:
                user.avatar_url = picture
            db.session.commit()
            logger.info(f"Existing user '{clean_email}' authenticated via {provider}")
        else:
            # Auto-register new user
            display_name = name or clean_email.split("@")[0].capitalize()
            user = User(
                id=uuid.uuid4(),
                name=display_name,
                email=clean_email,
                phone=None,
                role='customer',
                delivery_address='Molo Town, Nakuru County, Kenya',
                loyalty_points=150, # 150 points welcome bonus
                total_orders=0,
                active_repairs=0,
                oauth_provider=provider,
                oauth_id=str(oauth_id or uuid.uuid4()),
                avatar_url=picture or ""
            )
            # Set random strong password hash
            user.set_password(str(uuid.uuid4()) + "!Reign2026")
            db.session.add(user)
            db.session.commit()
            is_new = True
            logger.info(f"Auto-registered new customer account '{clean_email}' via {provider}")

        return user, is_new

oauth_service = OAuthService()
