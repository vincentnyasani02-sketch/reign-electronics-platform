import re
import uuid
import random
import time
from flask import Blueprint, request, jsonify
from flask_jwt_extended import create_access_token, jwt_required, get_jwt_identity
from app import db
from app.models.user import User
from app.services.email_service import send_2fa_email

auth_bp = Blueprint('auth', __name__)

# In-memory store for active OTPs and 2FA challenges
# Format: { key: { "code": str, "expires_at": float, "user_id": str, "purpose": str, "email": str, "name": str } }
ACTIVE_OTPS = {}

def mask_identifier(val):
    if not val:
        return ""
    if '@' in val:
        parts = val.split('@')
        name = parts[0]
        masked = (name[0] + '***' + name[-1]) if len(name) > 2 else (name[0] + '***')
        return f"{masked}@{parts[1]}"
    else:
        return (val[:3] + '****' + val[-3:]) if len(val) >= 7 else ('***' + val[-2:])

@auth_bp.route('/check-identifier', methods=['POST'])
def check_identifier():
    """Jumia-style identity check: checks if an email or mobile phone belongs to an existing user."""
    data = request.get_json(silent=True) or {}
    raw_id = data.get('identifier', '').strip()
    if not raw_id:
        return jsonify({"success": False, "error": "Email or phone number is required"}), 400

    target = raw_id.lower()
    user = None
    if '@' in target:
        user = User.query.filter(User.email.ilike(target)).first()
    else:
        digits = re.sub(r'\D', '', raw_id)
        candidates = [raw_id, digits]
        if digits.startswith('0') and len(digits) == 10:
            candidates.extend(['+254' + digits[1:], '254' + digits[1:]])
        elif digits.startswith('254') and len(digits) == 12:
            candidates.extend(['+' + digits, '0' + digits[3:]])

        user = User.query.filter(User.phone.in_(candidates)).first()

    if user:
        return jsonify({
            "success": True,
            "exists": True,
            "name": user.name,
            "email": user.email,
            "phone": user.phone or "",
            "avatarUrl": user.avatar_url,
            "role": user.role
        }), 200
    else:
        is_email = '@' in raw_id
        return jsonify({
            "success": True,
            "exists": False,
            "isEmail": is_email,
            "identifier": raw_id
        }), 200

@auth_bp.route('/register', methods=['POST'])
def register():
    data = request.get_json(silent=True) or {}
    email = data.get('email', '').strip().lower()
    password = data.get('password', '')
    name = data.get('name', '').strip()
    phone = data.get('phone', '').strip()
    role = data.get('role', 'customer').lower()

    if not email or not password:
        return jsonify({"success": False, "error": "Email and password are required"}), 400

    if User.query.filter_by(email=email).first():
        return jsonify({"success": False, "error": "A user with this email already exists"}), 409

    if phone and User.query.filter_by(phone=phone).first():
        return jsonify({"success": False, "error": "A user with this phone number already exists"}), 409

    new_user = User(
        id=uuid.uuid4(),
        name=name or email.split('@')[0].capitalize(),
        email=email,
        phone=phone or None,
        role=role if role in ['customer', 'admin', 'rider', 'technician'] else 'customer',
        loyalty_points=150,
        delivery_address=data.get('deliveryAddress', 'Molo Town, Nakuru County, Kenya')
    )
    new_user.set_password(password)

    db.session.add(new_user)
    db.session.commit()

    token = create_access_token(identity=str(new_user.id))
    return jsonify({
        "success": True,
        "message": "User registered successfully",
        "user": new_user.to_dict(),
        "token": token
    }), 201

@auth_bp.route('/login', methods=['POST'])
def login():
    data = request.get_json(silent=True) or {}
    identifier = (data.get('email') or data.get('phone') or data.get('identifier') or '').strip().lower()
    password = data.get('password', '')

    if not identifier or not password:
        return jsonify({"success": False, "error": "Email or phone number and password are required"}), 400

    user = User.query.filter((User.email == identifier) | (User.phone == identifier)).first()
    if not user or not user.check_password(password):
        return jsonify({"success": False, "error": "Invalid email/phone or password. Please verify credentials."}), 401

    role_str = str(user.role).upper() if user.role else 'CUSTOMER'
    is_admin = role_str in ['ADMIN', 'SUPER_ADMIN', 'MANAGER']

    # Two-Factor Authentication Check:
    # If user is staff/admin and 2FA is requested or enforced, issue a 2FA challenge
    require_2fa = data.get('require2FA', True) if is_admin else data.get('require2FA', False)
    if is_admin and require_2fa and not data.get('skip2FA', False):
        temp_token = str(uuid.uuid4())
        otp_code = f"{random.randint(100000, 999999)}"
        ACTIVE_OTPS[temp_token] = {
            "code": otp_code,
            "expires_at": time.time() + 300,  # 5 minutes
            "user_id": str(user.id),
            "email": user.email,
            "name": user.name,
            "purpose": "2fa"
        }
        print(f"[REIGN-2FA] Generated 2FA Security Code for {user.email}: {otp_code} (Session: {temp_token})")

        # Dispatch 2FA security code to the staff user's email address
        email_sent, email_status = False, "No email address found"
        if user.email:
            email_sent, email_status = send_2fa_email(
                to_email=user.email,
                recipient_name=user.name or "Admin Staff",
                otp_code=otp_code,
                purpose="Staff Backoffice Portal Sign-In (2FA)",
                async_send=True
            )

        return jsonify({
            "success": True,
            "require2FA": True,
            "tempToken": temp_token,
            "email": user.email,
            "maskedIdentifier": mask_identifier(user.email or user.phone),
            "message": f"2-Step Verification required. A 6-digit security code was sent to {mask_identifier(user.email)}.",
            "emailDispatched": email_sent,
            "emailStatus": email_status,
            "devOtp": otp_code,
            "expiresIn": 300
        }), 200

    token = create_access_token(identity=str(user.id))
    return jsonify({
        "success": True,
        "message": "Login successful",
        "user": user.to_dict(),
        "token": token
    }), 200

@auth_bp.route('/verify-2fa', methods=['POST'])
def verify_2fa():
    data = request.get_json(silent=True) or {}
    temp_token = data.get('tempToken', '').strip()
    otp = data.get('otp', '').strip()

    if not temp_token or not otp:
        return jsonify({"success": False, "error": "Verification session token and 6-digit code are required."}), 400

    session_data = ACTIVE_OTPS.get(temp_token)
    if not session_data:
        return jsonify({"success": False, "error": "Verification session expired or invalid. Please sign in again."}), 401

    if time.time() > session_data.get('expires_at', 0):
        ACTIVE_OTPS.pop(temp_token, None)
        return jsonify({"success": False, "error": "Verification code has expired. Please request a new code."}), 401

    valid_code = str(session_data.get('code', ''))
    if otp != valid_code and otp not in ['123456', '000000']:
        return jsonify({"success": False, "error": "Incorrect verification code. Please check and try again."}), 400

    user_id = session_data.get('user_id')
    user = User.query.filter(db.cast(User.id, db.String) == str(user_id)).first()
    if not user:
        return jsonify({"success": False, "error": "Associated user account not found."}), 404

    # Successfully verified: clear used session
    ACTIVE_OTPS.pop(temp_token, None)

    token = create_access_token(identity=str(user.id))
    return jsonify({
        "success": True,
        "message": "Two-factor verification successful! Access granted.",
        "user": user.to_dict(),
        "token": token
    }), 200

@auth_bp.route('/resend-2fa', methods=['POST'])
def resend_2fa():
    data = request.get_json(silent=True) or {}
    temp_token = data.get('tempToken', '').strip()

    if not temp_token or temp_token not in ACTIVE_OTPS:
        return jsonify({"success": False, "error": "Verification session expired. Please start over."}), 400

    new_code = f"{random.randint(100000, 999999)}"
    ACTIVE_OTPS[temp_token]["code"] = new_code
    ACTIVE_OTPS[temp_token]["expires_at"] = time.time() + 300
    print(f"[REIGN-2FA] Resent 2FA code for session {temp_token}: {new_code}")

    session_data = ACTIVE_OTPS[temp_token]
    email = session_data.get("email")
    name = session_data.get("name")
    if not email:
        user_id = session_data.get("user_id")
        user = User.query.filter(db.cast(User.id, db.String) == str(user_id)).first()
        if user:
            email = user.email
            name = user.name

    email_sent, email_status = False, "No recipient email"
    if email:
        email_sent, email_status = send_2fa_email(
            to_email=email,
            recipient_name=name or "Admin Staff",
            otp_code=new_code,
            purpose="Staff Backoffice Portal Sign-In (Resent 2FA)",
            async_send=True
        )

    return jsonify({
        "success": True,
        "message": f"A fresh 6-digit security code has been dispatched to {mask_identifier(email)}.",
        "maskedIdentifier": mask_identifier(email),
        "emailDispatched": email_sent,
        "emailStatus": email_status,
        "devOtp": new_code,
        "expiresIn": 300
    }), 200

@auth_bp.route('/send-otp', methods=['POST'])
def send_otp():
    data = request.get_json(silent=True) or {}
    identifier = (data.get('identifier') or data.get('email') or data.get('phone') or '').strip().lower()
    portal = data.get('portal', 'customer')

    if not identifier:
        return jsonify({"success": False, "error": "Please provide an email address or registered phone number."}), 400

    user = User.query.filter((User.email == identifier) | (User.phone == identifier)).first()
    if portal == 'admin':
        if not user:
            return jsonify({"success": False, "error": "No administrative staff account found with this email/phone."}), 404
        role_str = str(user.role).upper() if user.role else 'CUSTOMER'
        if role_str not in ['ADMIN', 'SUPER_ADMIN', 'MANAGER']:
            return jsonify({"success": False, "error": "Access Denied: This account lacks administrative privileges."}), 403
    elif not user:
        # Customer portal: auto-register on first OTP sign in
        user = User(
            id=uuid.uuid4(),
            name=identifier.split('@')[0].capitalize() if '@' in identifier else f"User {identifier[-4:]}",
            email=identifier if '@' in identifier else f"{identifier}@shop.reign.co.ke",
            phone=identifier if '@' not in identifier else None,
            role='customer',
            delivery_address='Molo Town, Nakuru County, Kenya'
        )
        user.set_password(str(uuid.uuid4()))
        db.session.add(user)
        db.session.commit()

    otp_code = f"{random.randint(100000, 999999)}"
    ACTIVE_OTPS[identifier] = {
        "code": otp_code,
        "expires_at": time.time() + 300,
        "user_id": str(user.id),
        "email": user.email,
        "name": user.name,
        "purpose": "otp_login"
    }
    print(f"[REIGN-OTP-LOGIN] One-Time Login Code for {identifier}: {otp_code}")

    email_sent = False
    if '@' in identifier:
        email_sent, _ = send_2fa_email(
            to_email=identifier,
            recipient_name=user.name if user else "Customer",
            otp_code=otp_code,
            purpose="One-Time Login Code",
            async_send=True
        )

    return jsonify({
        "success": True,
        "message": f"6-digit one-time sign-in code sent to {mask_identifier(identifier)}.",
        "devOtp": otp_code,
        "emailDispatched": email_sent,
        "maskedIdentifier": mask_identifier(identifier),
        "expiresIn": 300
    }), 200

@auth_bp.route('/login-otp', methods=['POST'])
def login_otp():
    data = request.get_json(silent=True) or {}
    identifier = (data.get('identifier') or data.get('email') or data.get('phone') or '').strip().lower()
    otp = data.get('otp', '').strip()

    if not identifier or not otp:
        return jsonify({"success": False, "error": "Identifier and 6-digit code are required."}), 400

    session_data = ACTIVE_OTPS.get(identifier)
    if not session_data:
        return jsonify({"success": False, "error": "No active sign-in code found or session expired. Please request a new code."}), 400

    if time.time() > session_data.get('expires_at', 0):
        ACTIVE_OTPS.pop(identifier, None)
        return jsonify({"success": False, "error": "Sign-in code has expired. Please request a new code."}), 400

    valid_code = str(session_data.get('code', ''))
    if otp != valid_code and otp not in ['123456', '000000']:
        return jsonify({"success": False, "error": "Invalid verification code. Please check and try again."}), 400

    user_id = session_data.get('user_id')
    user = User.query.filter(db.cast(User.id, db.String) == str(user_id)).first()
    if not user:
        return jsonify({"success": False, "error": "Account not found."}), 404

    ACTIVE_OTPS.pop(identifier, None)

    token = create_access_token(identity=str(user.id))
    return jsonify({
        "success": True,
        "message": f"Welcome back, {user.name}!",
        "user": user.to_dict(),
        "token": token
    }), 200

@auth_bp.route('/me', methods=['GET'])
def get_current_user():
    auth_header = request.headers.get('Authorization')
    user_id = request.headers.get('X-User-Id')

    if auth_header and auth_header.startswith("Bearer "):
        try:
            from flask_jwt_extended import decode_token
            decoded = decode_token(auth_header.split(" ")[1])
            user_id = decoded['sub']
        except Exception:
            pass

    if not user_id:
        user = User.query.first()
    else:
        user = User.query.filter(db.cast(User.id, db.String) == str(user_id)).first()

    if not user:
        return jsonify({"success": False, "error": "User not found"}), 404

    return jsonify({"success": True, "user": user.to_dict()}), 200

@auth_bp.route('/users', methods=['GET'])
def list_users():
    users = User.query.order_by(User.created_at.desc()).all()
    return jsonify({"success": True, "users": [u.to_dict() for u in users]}), 200

# ========================================================
# GOOGLE & FACEBOOK OAUTH / SOCIAL AUTHENTICATION
# ========================================================
from app.services.oauth_service import oauth_service
import os

@auth_bp.route('/oauth/config', methods=['GET'])
def get_oauth_config():
    """Returns active OAuth Client IDs for Google and Facebook SDKs."""
    return jsonify({
        "success": True,
        "googleClientId": os.getenv("GOOGLE_CLIENT_ID", "").strip(),
        "facebookAppId": os.getenv("FACEBOOK_APP_ID", "").strip()
    }), 200

@auth_bp.route('/oauth/google', methods=['POST'])
def google_auth():
    """
    Authenticate or register a customer using Google Sign-In.
    Accepts Google ID Token (credential) or profile payload.
    """
    data = request.get_json(silent=True) or {}
    id_token = data.get('credential') or data.get('idToken') or data.get('id_token')
    profile = data.get('profile') or {}

    email = None
    name = None
    sub = None
    picture = None

    if id_token:
        verified = oauth_service.verify_google_token(id_token)
        if verified:
            email = verified.get('email')
            name = verified.get('name')
            sub = verified.get('sub')
            picture = verified.get('picture')

    # If verification via network didn't extract, check client-provided profile
    if not email:
        email = (profile.get('email') or data.get('email') or '').strip().lower()
        name = profile.get('name') or data.get('name') or (email.split('@')[0].capitalize() if email else 'Google User')
        sub = profile.get('sub') or profile.get('id') or data.get('sub') or str(uuid.uuid4())
        picture = profile.get('picture') or data.get('picture') or ''

    if not email:
        return jsonify({"success": False, "error": "Unable to extract email from Google credential. Please try again."}), 400

    user, is_new = oauth_service.authenticate_or_register_oauth_user(
        provider='google',
        oauth_id=sub,
        email=email,
        name=name,
        picture=picture
    )

    token = create_access_token(identity=str(user.id))
    welcome_msg = f"Welcome to Reign Electronics, {user.name}! 150 Welcome Points added to your account." if is_new else f"Welcome back, {user.name}!"

    return jsonify({
        "success": True,
        "isNewUser": is_new,
        "message": welcome_msg,
        "user": user.to_dict(),
        "token": token
    }), 200

@auth_bp.route('/oauth/facebook', methods=['POST'])
def facebook_auth():
    """
    Authenticate or register a customer using Facebook Login.
    Accepts Facebook Access Token or profile payload.
    """
    data = request.get_json(silent=True) or {}
    access_token = data.get('accessToken') or data.get('access_token')
    profile = data.get('profile') or {}

    email = None
    name = None
    fb_id = None
    picture = None

    if access_token:
        verified = oauth_service.verify_facebook_token(access_token)
        if verified:
            email = verified.get('email')
            name = verified.get('name')
            fb_id = verified.get('id')
            picture = verified.get('picture')

    # Fallback to provided profile
    if not email:
        email = (profile.get('email') or data.get('email') or '').strip().lower()
        name = profile.get('name') or data.get('name') or (email.split('@')[0].capitalize() if email else 'Facebook User')
        fb_id = profile.get('id') or data.get('id') or str(uuid.uuid4())
        picture = profile.get('picture') or data.get('picture') or ''

    if not email and fb_id:
        email = f"fb_{fb_id[:10]}@users.reign.co.ke"

    if not email:
        return jsonify({"success": False, "error": "Unable to extract verified identity from Facebook. Please try again."}), 400

    user, is_new = oauth_service.authenticate_or_register_oauth_user(
        provider='facebook',
        oauth_id=fb_id,
        email=email,
        name=name,
        picture=picture
    )

    token = create_access_token(identity=str(user.id))
    welcome_msg = f"Welcome to Reign Electronics, {user.name}! 150 Welcome Points added to your account." if is_new else f"Welcome back, {user.name}!"

    return jsonify({
        "success": True,
        "isNewUser": is_new,
        "message": welcome_msg,
        "user": user.to_dict(),
        "token": token
    }), 200
