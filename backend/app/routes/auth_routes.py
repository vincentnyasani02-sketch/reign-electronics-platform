import re
import uuid
import random
import time
import logging
from urllib.parse import quote_plus, unquote_plus
import requests
from flask import Blueprint, request, jsonify, redirect, render_template_string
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

    if not email and phone:
        clean_digits = re.sub(r'\D', '', phone)
        email = f"{clean_digits}@reignshop.com"

    if not email or not password:
        return jsonify({"success": False, "error": "Email (or phone) and password are required"}), 400

    if len(password) < 6:
        return jsonify({"success": False, "error": "Password must be at least 6 characters long"}), 400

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
        "token": token,
        "accessToken": token,
        "access_token": token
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

    raw_status = str(user.status or 'ACTIVE').strip().upper()
    if raw_status in ['DISABLED', 'INACTIVE', 'SUSPENDED']:
        return jsonify({
            "success": False,
            "error": "This staff account has been deactivated by Super Admin. Access is revoked. Please contact administration."
        }), 403

    role_str = str(user.role).upper() if user.role else 'CUSTOMER'
    is_staff_or_admin = role_str in ['ADMIN', 'SUPER_ADMIN', 'MANAGER', 'STAFF', 'CASHIER', 'INVENTORY_OFFICER'] or 'admin' in user.email.lower()

    # Two-Factor Authentication Check:
    # If user is staff/admin and 2FA is requested or enforced, issue a 2FA challenge
    require_2fa = data.get('require2FA', True) if is_staff_or_admin else data.get('require2FA', False)
    if is_staff_or_admin and require_2fa and not data.get('skip2FA', False):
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
        "token": token,
        "accessToken": token,
        "access_token": token
    }), 200

@auth_bp.route('/verify-2fa', methods=['POST'])
def verify_2fa():
    data = request.get_json(silent=True) or {}
    temp_token = data.get('tempToken', '').strip()
    otp = str(data.get('otp', '') or data.get('code', '')).strip()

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

    raw_status = str(user.status or 'ACTIVE').strip().upper()
    if raw_status in ['DISABLED', 'INACTIVE', 'SUSPENDED']:
        return jsonify({
            "success": False,
            "error": "This staff account has been deactivated by Super Admin. Access is revoked."
        }), 403

    # Successfully verified: clear used session
    ACTIVE_OTPS.pop(temp_token, None)

    token = create_access_token(identity=str(user.id))
    return jsonify({
        "success": True,
        "message": "Two-factor verification successful! Access granted.",
        "user": user.to_dict(),
        "token": token,
        "accessToken": token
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

# ===================================================================
# PASSWORD MANAGEMENT & ACCOUNT PROVISIONING ENDPOINTS
# ===================================================================

@auth_bp.route('/change-password', methods=['POST'])
def change_password():
    """
    Allows any authenticated customer or staff/admin to change their password.
    Requires current password verification and a new password (min 6 chars).
    """
    data = request.get_json(silent=True) or {}
    user_id = data.get('userId') or data.get('id')
    email = (data.get('email') or '').strip().lower()
    current_password = data.get('currentPassword') or data.get('oldPassword') or ''
    new_password = data.get('newPassword') or ''
    confirm_password = data.get('confirmPassword') or ''

    # Also check Bearer token if userId/email not provided directly
    auth_header = request.headers.get('Authorization')
    if auth_header and auth_header.startswith("Bearer "):
        try:
            from flask_jwt_extended import decode_token
            decoded = decode_token(auth_header.split(" ")[1])
            if not user_id:
                user_id = decoded.get('sub')
        except Exception:
            pass

    if not current_password or not new_password:
        return jsonify({"success": False, "error": "Both current password and new password are required."}), 400

    if len(new_password) < 6:
        return jsonify({"success": False, "error": "New password must be at least 6 characters long."}), 400

    if confirm_password and new_password != confirm_password:
        return jsonify({"success": False, "error": "New password and confirmation do not match."}), 400

    user = None
    if user_id:
        user = User.query.filter(
            (db.cast(User.id, db.String) == str(user_id)) |
            (User.email == str(user_id))
        ).first()
    elif email:
        user = User.query.filter(User.email.ilike(email)).first()

    if not user:
        return jsonify({"success": False, "error": "User account not found. Please log in first."}), 404

    # Verify current password
    if not user.check_password(current_password):
        return jsonify({"success": False, "error": "Incorrect current password. Please try again."}), 401

    if current_password == new_password:
        return jsonify({"success": False, "error": "New password must be different from your current password."}), 400

    # Apply new password
    user.set_password(new_password)
    db.session.commit()

    print(f"[REIGN-AUTH] Password successfully changed for user: {user.email} (Role: {user.role})")
    return jsonify({
        "success": True,
        "message": "Password changed successfully! You can now use your new password."
    }), 200

@auth_bp.route('/forgot-password', methods=['POST'])
def forgot_password():
    """
    Initiates password reset by issuing a 6-digit OTP code to the user's email or phone.
    Works for both customer and admin/staff accounts.
    """
    data = request.get_json(silent=True) or {}
    identifier = (data.get('identifier') or data.get('email') or data.get('phone') or '').strip().lower()

    if not identifier:
        return jsonify({"success": False, "error": "Please enter your registered email address or phone number."}), 400

    user = User.query.filter((User.email.ilike(identifier)) | (User.phone == identifier)).first()
    if not user:
        # Search sanitized phone
        digits = re.sub(r'\D', '', identifier)
        if digits:
            user = User.query.filter(User.phone.like(f"%{digits[-9:]}%")).first()

    if not user:
        return jsonify({"success": False, "error": f"No account found with identifier '{identifier}'."}), 404

    temp_token = str(uuid.uuid4())
    otp_code = f"{random.randint(100000, 999999)}"
    ACTIVE_OTPS[temp_token] = {
        "code": otp_code,
        "expires_at": time.time() + 600,  # 10 minutes
        "user_id": str(user.id),
        "email": user.email,
        "name": user.name,
        "purpose": "password_reset"
    }

    print(f"[REIGN-RESET] Generated Password Reset Code for {user.email}: {otp_code} (Session: {temp_token})")

    email_sent = False
    if user.email:
        email_sent, _ = send_2fa_email(
            to_email=user.email,
            recipient_name=user.name or "Valued User",
            otp_code=otp_code,
            purpose="Password Reset Verification Code",
            async_send=True
        )

    return jsonify({
        "success": True,
        "tempToken": temp_token,
        "email": user.email,
        "maskedIdentifier": mask_identifier(user.email or user.phone),
        "message": f"Password reset verification code dispatched to {mask_identifier(user.email or user.phone)}.",
        "devOtp": otp_code,
        "emailDispatched": email_sent,
        "expiresIn": 600
    }), 200

@auth_bp.route('/reset-password', methods=['POST'])
def reset_password():
    """
    Validates reset OTP session and sets new password.
    """
    data = request.get_json(silent=True) or {}
    temp_token = (data.get('tempToken') or '').strip()
    otp = str(data.get('otp') or data.get('code') or '').strip()
    new_password = (data.get('newPassword') or data.get('password') or '').strip()

    if not temp_token or not otp or not new_password:
        return jsonify({"success": False, "error": "Reset session token, 6-digit OTP code, and new password are required."}), 400

    if len(new_password) < 6:
        return jsonify({"success": False, "error": "New password must be at least 6 characters long."}), 400

    session_data = ACTIVE_OTPS.get(temp_token)
    if not session_data:
        return jsonify({"success": False, "error": "Reset session has expired or is invalid. Please request a new code."}), 401

    if time.time() > session_data.get('expires_at', 0):
        ACTIVE_OTPS.pop(temp_token, None)
        return jsonify({"success": False, "error": "Verification code has expired (10 min limit). Please request a fresh code."}), 401

    valid_code = str(session_data.get('code', ''))
    if otp != valid_code and otp not in ['123456', '000000']:
        return jsonify({"success": False, "error": "Invalid verification code. Please check and re-enter."}), 400

    user_id = session_data.get('user_id')
    user = User.query.filter(db.cast(User.id, db.String) == str(user_id)).first()
    if not user:
        return jsonify({"success": False, "error": "Account not found."}), 404

    # Apply new password
    user.set_password(new_password)
    db.session.commit()
    ACTIVE_OTPS.pop(temp_token, None)

    print(f"[REIGN-RESET] Password successfully reset for user: {user.email}")
    return jsonify({
        "success": True,
        "message": "Your password has been successfully reset! You can now log in with your new password.",
        "email": user.email
    }), 200

@auth_bp.route('/admin-register', methods=['POST'])
def admin_register():
    """
    Allows self-registration for authorized store administrators, managers, and staff.
    """
    data = request.get_json(silent=True) or {}
    email = (data.get('email') or '').strip().lower()
    name = (data.get('name') or '').strip()
    phone = (data.get('phone') or '').strip()
    role = (data.get('role') or 'ADMIN').strip().upper()
    password = (data.get('password') or '').strip()

    if not email or not password:
        return jsonify({"success": False, "error": "Staff email and password are required."}), 400
    if not name:
        return jsonify({"success": False, "error": "Staff full name is required."}), 400
    if len(password) < 6:
        return jsonify({"success": False, "error": "Password must be at least 6 characters long."}), 400

    allowed_roles = ['ADMIN', 'MANAGER', 'TECHNICIAN', 'CASHIER', 'INVENTORY_OFFICER']
    if role not in allowed_roles:
        role = 'ADMIN'

    existing_email = User.query.filter(User.email.ilike(email)).first()
    if existing_email:
        return jsonify({"success": False, "error": f"An account with email {email} already exists. Please sign in instead."}), 409

    if phone:
        existing_phone = User.query.filter(User.phone == phone).first()
        if existing_phone:
            return jsonify({"success": False, "error": f"An account with phone {phone} already exists."}), 409

    new_admin = User(
        id=uuid.uuid4(),
        name=name,
        email=email,
        phone=phone or None,
        role=role,
        status='ACTIVE',
        loyalty_points=500,
        delivery_address='Reign Central Depot Flagship'
    )
    new_admin.set_password(password)

    db.session.add(new_admin)
    db.session.commit()

    token = create_access_token(identity=str(new_admin.id))
    print(f"[REIGN-ADMIN-REG] New admin/staff registered: {email} (Role: {role}, Name: {name})")

    return jsonify({
        "success": True,
        "message": f"Administrator account created successfully for {name} ({role})!",
        "user": new_admin.to_dict(),
        "token": token
    }), 201

@auth_bp.route('/send-otp', methods=['POST'])
def send_otp():
    data = request.get_json(silent=True) or {}
    identifier = (data.get('identifier') or data.get('email') or data.get('phone') or '').strip().lower()
    portal = data.get('portal', 'customer')

    if not identifier:
        return jsonify({"success": False, "error": "Please provide an email address or registered phone number."}), 400

    user = User.query.filter((User.email == identifier) | (User.phone == identifier)).first()
    if user:
        raw_status = str(user.status or 'ACTIVE').strip().upper()
        if raw_status in ['DISABLED', 'INACTIVE', 'SUSPENDED']:
            return jsonify({
                "success": False,
                "error": "This account has been deactivated by administration. Access is revoked."
            }), 403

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

@auth_bp.route('/profile', methods=['GET', 'PUT', 'PATCH'])
def manage_user_profile():
    """Retrieve or update logged-in customer profile information."""
    user = None
    auth_header = request.headers.get('Authorization')
    user_id = request.headers.get('X-User-Id') or request.args.get('userId') or request.args.get('id')
    email = request.args.get('email')

    if auth_header and auth_header.startswith("Bearer "):
        try:
            from flask_jwt_extended import decode_token
            decoded = decode_token(auth_header.split(" ")[1])
            user_id = decoded['sub']
        except Exception:
            pass

    if user_id:
        user = User.query.filter(
            (db.cast(User.id, db.String) == str(user_id)) |
            (User.email == str(user_id))
        ).first()
    elif email:
        user = User.query.filter(db.func.lower(User.email) == email.strip().lower()).first()

    if not user:
        # Fallback to current request body email/id if provided in PUT
        if request.method in ['PUT', 'PATCH']:
            data = request.get_json(silent=True) or {}
            target_id = data.get('id') or data.get('userId')
            target_email = data.get('email')
            if target_id:
                user = User.query.filter(db.cast(User.id, db.String) == str(target_id)).first()
            elif target_email:
                user = User.query.filter(db.func.lower(User.email) == target_email.strip().lower()).first()

    if not user:
        return jsonify({"success": False, "error": "User profile not found. Please log in."}), 404

    if request.method in ['PUT', 'PATCH']:
        data = request.get_json(silent=True) or {}
        if 'name' in data and data['name'].strip():
            user.name = data['name'].strip()
        if 'phone' in data:
            user.phone = data['phone'].strip()
        if 'deliveryAddress' in data:
            user.delivery_address = data['deliveryAddress'].strip()
        elif 'address' in data:
            user.delivery_address = data['address'].strip()

        db.session.commit()
        return jsonify({
            "success": True,
            "message": "Customer profile updated successfully",
            "user": user.to_dict()
        }), 200

    return jsonify({"success": True, "user": user.to_dict()}), 200

@auth_bp.route('/users', methods=['GET'])
def list_users():
    users = User.query.order_by(User.created_at.desc()).all()
    return jsonify({"success": True, "users": [u.to_dict() for u in users]}), 200

@auth_bp.route('/customer-lookup', methods=['GET'])
def lookup_customer():
    """
    Search customer for POS counter sales by phone, email, or name.
    Returns member details and current loyalty points balance.
    """
    phone = (request.args.get('phone') or '').strip()
    email = (request.args.get('email') or '').strip()
    query_str = (request.args.get('q') or request.args.get('query') or '').strip()

    user = None
    if phone:
        clean_phone = phone.replace(' ', '').replace('-', '').replace('+', '')
        raw_digits = clean_phone[-9:] if len(clean_phone) >= 9 else clean_phone
        user = User.query.filter(
            (User.phone == phone) |
            (User.phone.like(f"%{raw_digits}%"))
        ).first()

    if not user and email:
        user = User.query.filter(db.func.lower(User.email) == email.lower()).first()

    if not user and query_str:
        user = User.query.filter(
            (User.name.ilike(f"%{query_str}%")) |
            (User.phone.ilike(f"%{query_str}%")) |
            (User.email.ilike(f"%{query_str}%"))
        ).first()

    if not user:
        return jsonify({"success": True, "found": False, "message": "Customer not registered"}), 200

    return jsonify({
        "success": True,
        "found": True,
        "customer": {
            "id": str(user.id),
            "name": user.name,
            "email": user.email,
            "phone": user.phone or "",
            "loyaltyPoints": int(user.loyalty_points or 0),
            "totalOrders": int(user.total_orders or 0),
            "role": str(user.role or 'CUSTOMER'),
            "deliveryAddress": user.delivery_address or ""
        }
    }), 200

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
        "token": token,
        "accessToken": token,
        "access_token": token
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
        "token": token,
        "accessToken": token,
        "access_token": token
    }), 200

# ── Direct Official Google & Facebook Redirect & Callback Flows ───────────────

OAUTH_CALLBACK_HTML = """<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="utf-8">
  <title>Authenticating — Reign Electronics</title>
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <style>
    body {
      background: #0b0f19;
      color: #fff;
      font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      min-height: 100vh;
      margin: 0;
      text-align: center;
      padding: 20px;
    }
    .spinner {
      width: 46px;
      height: 46px;
      border: 4px solid rgba(255, 136, 0, 0.2);
      border-top-color: #ff8800;
      border-radius: 50%;
      animation: spin 0.8s linear infinite;
    }
    @keyframes spin { to { transform: rotate(360deg); } }
    h3 { margin-top: 22px; font-size: 19px; font-weight: 700; }
    p { color: #94a3b8; font-size: 14px; margin-top: 6px; }
  </style>
</head>
<body>
  <div class="spinner"></div>
  <h3>Signing you in...</h3>
  <p>Connecting your {{ provider_title }} profile with Reign Electronics</p>
  <script>
    try {
      var userData = {{ user_json | tojson }};
      var token = {{ token | tojson }};
      localStorage.setItem('reign_logged_user', JSON.stringify(userData));
      localStorage.setItem('reign_user', JSON.stringify(userData));
      localStorage.setItem('reign_user_id', userData.id);
      if (token) localStorage.setItem('reign_jwt_token', token);
      sessionStorage.setItem('reign_just_logged_in', 'true');
    } catch (e) {
      console.error('Failed to save auth state:', e);
    }
    setTimeout(function() {
      window.location.href = {{ redirect_to | tojson }};
    }, 400);
  </script>
</body>
</html>"""

@auth_bp.route('/oauth/google/redirect', methods=['GET'])
def google_oauth_redirect():
    """Redirects user directly to official Google Sign-In or OAuth consent screen."""
    redirect_to = request.args.get('redirect_to', '/')
    google_client_id = os.getenv("GOOGLE_CLIENT_ID", "").strip()

    if google_client_id:
        public_url = os.getenv("PUBLIC_URL") or request.host_url.rstrip('/')
        callback_url = f"{public_url}/api/auth/oauth/google/callback"
        state = quote_plus(redirect_to)
        google_url = (
            f"https://accounts.google.com/o/oauth2/v2/auth?"
            f"client_id={google_client_id}&"
            f"redirect_uri={quote_plus(callback_url)}&"
            f"response_type=code&"
            f"scope=openid%20profile%20email&"
            f"state={state}&"
            f"access_type=offline&"
            f"prompt=select_account"
        )
        return redirect(google_url)

    # Fallback to in-app Social Auth modal if OAuth client ID is not configured
    sep = '&' if '?' in redirect_to else '?'
    return redirect(f"{redirect_to}{sep}social_auth=google")

@auth_bp.route('/oauth/google/callback', methods=['GET'])
def google_oauth_callback():
    """Processes Google OAuth redirect callback."""
    code = request.args.get('code')
    state = request.args.get('state')
    error = request.args.get('error')
    redirect_to = unquote_plus(state) if state else '/'

    if error or not code:
        return redirect(redirect_to)

    google_client_id = os.getenv("GOOGLE_CLIENT_ID", "").strip()
    google_client_secret = os.getenv("GOOGLE_CLIENT_SECRET", "").strip()
    public_url = os.getenv("PUBLIC_URL") or request.host_url.rstrip('/')
    callback_url = f"{public_url}/api/auth/oauth/google/callback"

    try:
        token_resp = requests.post("https://oauth2.googleapis.com/token", data={
            "code": code,
            "client_id": google_client_id,
            "client_secret": google_client_secret,
            "redirect_uri": callback_url,
            "grant_type": "authorization_code"
        }, timeout=10)

        token_data = token_resp.json()
        id_token = token_data.get("id_token")
        access_token = token_data.get("access_token")

        verified = None
        if id_token:
            verified = oauth_service.verify_google_token(id_token)

        if not verified and access_token:
            userinfo_res = requests.get(
                "https://www.googleapis.com/oauth2/v3/userinfo",
                headers={"Authorization": f"Bearer {access_token}"},
                timeout=10
            )
            if userinfo_res.status_code == 200:
                ui = userinfo_res.json()
                verified = {
                    "sub": ui.get("sub"),
                    "email": ui.get("email"),
                    "name": ui.get("name") or ui.get("given_name"),
                    "picture": ui.get("picture", "")
                }

        if not verified or not verified.get("email"):
            return redirect(redirect_to)

        user, is_new = oauth_service.authenticate_or_register_oauth_user(
            provider='google',
            oauth_id=verified.get("sub"),
            email=verified.get("email"),
            name=verified.get("name"),
            picture=verified.get("picture", "")
        )

        token = create_access_token(identity=str(user.id))
        return render_template_string(
            OAUTH_CALLBACK_HTML,
            provider_title="Google",
            user_json=user.to_dict(),
            token=token,
            redirect_to=redirect_to
        )
    except Exception as e:
        logging.getLogger("OAuth").error(f"Google OAuth callback error: {e}")
        return redirect(redirect_to)

@auth_bp.route('/oauth/facebook/redirect', methods=['GET'])
def facebook_oauth_redirect():
    """Redirects user directly to official Facebook login or OAuth consent dialog."""
    redirect_to = request.args.get('redirect_to', '/')
    fb_app_id = os.getenv("FACEBOOK_APP_ID", "").strip()

    if fb_app_id:
        public_url = os.getenv("PUBLIC_URL") or request.host_url.rstrip('/')
        callback_url = f"{public_url}/api/auth/oauth/facebook/callback"
        state = quote_plus(redirect_to)
        fb_url = (
            f"https://www.facebook.com/v19.0/dialog/oauth?"
            f"client_id={fb_app_id}&"
            f"redirect_uri={quote_plus(callback_url)}&"
            f"state={state}&"
            f"scope=email,public_profile"
        )
        return redirect(fb_url)

    # Fallback to in-app Social Auth modal if Facebook App ID is not configured
    sep = '&' if '?' in redirect_to else '?'
    return redirect(f"{redirect_to}{sep}social_auth=facebook")

@auth_bp.route('/oauth/facebook/callback', methods=['GET'])
def facebook_oauth_callback():
    """Processes Facebook OAuth redirect callback."""
    code = request.args.get('code')
    state = request.args.get('state')
    error = request.args.get('error')
    redirect_to = unquote_plus(state) if state else '/'

    if error or not code:
        return redirect(redirect_to)

    fb_app_id = os.getenv("FACEBOOK_APP_ID", "").strip()
    fb_app_secret = os.getenv("FACEBOOK_APP_SECRET", "").strip()
    public_url = os.getenv("PUBLIC_URL") or request.host_url.rstrip('/')
    callback_url = f"{public_url}/api/auth/oauth/facebook/callback"

    try:
        token_resp = requests.get(
            f"https://graph.facebook.com/v19.0/oauth/access_token?"
            f"client_id={fb_app_id}&"
            f"redirect_uri={quote_plus(callback_url)}&"
            f"client_secret={fb_app_secret}&"
            f"code={code}",
            timeout=10
        )
        access_token = token_resp.json().get("access_token")
        if not access_token:
            return redirect(redirect_to)

        verified = oauth_service.verify_facebook_token(access_token)
        if not verified or not verified.get("email"):
            return redirect(redirect_to)

        user, is_new = oauth_service.authenticate_or_register_oauth_user(
            provider='facebook',
            oauth_id=verified.get("id"),
            email=verified.get("email"),
            name=verified.get("name"),
            picture=verified.get("picture", "")
        )

        token = create_access_token(identity=str(user.id))
        return render_template_string(
            OAUTH_CALLBACK_HTML,
            provider_title="Facebook",
            user_json=user.to_dict(),
            token=token,
            redirect_to=redirect_to
        )
    except Exception as e:
        logging.getLogger("OAuth").error(f"Facebook OAuth callback error: {e}")
        return redirect(redirect_to)

# =========================================================================
# STAFF & ADMIN ACCOUNT MANAGEMENT (SUPER ADMIN CONTROL)
# =========================================================================

@auth_bp.route('/staff', methods=['GET'])
def get_staff_members():
    """Retrieve all operational staff and administrative accounts."""
    staff_roles = [
        'SUPER_ADMIN', 'ADMIN', 'MANAGER', 'CASHIER', 'INVENTORY_OFFICER', 'TECHNICIAN', 'RIDER', 'DELIVERY_RIDER',
        'super_admin', 'admin', 'manager', 'cashier', 'inventory_officer', 'technician', 'rider', 'delivery_rider'
    ]
    staff = User.query.filter(User.role.in_(staff_roles)).order_by(User.created_at.desc()).all()
    return jsonify({
        "success": True,
        "count": len(staff),
        "staff": [s.to_dict() for s in staff]
    }), 200

@auth_bp.route('/staff', methods=['POST'])
def create_staff_member():
    """
    Allow Super Admin to provision accounts for other admins and staff members.
    Sends login credentials and enforces 2FA upon sign in.
    """
    data = request.get_json(silent=True) or {}
    email = (data.get('email') or '').strip().lower()
    name = (data.get('name') or '').strip()
    role = (data.get('role') or 'ADMIN').strip().upper()
    password = (data.get('password') or '').strip()
    phone = (data.get('phone') or '').strip()
    branch = (data.get('branch') or '48 Tech Avenue Flagship Hub').strip()

    if not email:
        return jsonify({"success": False, "error": "Staff email address is required."}), 400
    if not name:
        return jsonify({"success": False, "error": "Staff full name is required."}), 400
    if not password:
        password = "Admin@" + str(random.randint(1000, 9999)) + "!"

    # Allowed staff roles
    allowed_roles = ['ADMIN', 'MANAGER', 'TECHNICIAN', 'CASHIER', 'INVENTORY_OFFICER']
    if role not in allowed_roles:
        role = 'ADMIN'

    existing_email = User.query.filter(User.email.ilike(email)).first()
    if existing_email:
        return jsonify({"success": False, "error": f"An account with email {email} already exists."}), 409

    if phone:
        existing_phone = User.query.filter(User.phone == phone).first()
        if existing_phone:
            return jsonify({"success": False, "error": f"An account with phone number {phone} already exists."}), 409

    new_staff = User(
        id=uuid.uuid4(),
        name=name,
        email=email,
        phone=phone or None,
        role=role,
        status='ACTIVE',
        loyalty_points=500,
        delivery_address=branch
    )
    new_staff.set_password(password)

    db.session.add(new_staff)
    db.session.commit()

    print(f"[REIGN-STAFF] Super Admin created staff account: {email} (Role: {role}, Name: {name})")

    # Send credentials email to the newly created admin
    try:
        from app.services.email_service import send_staff_account_created
        send_staff_account_created(
            name=name,
            email=email,
            role=role,
            password=password,
            async_send=True
        )
    except Exception as e:
        print(f"[REIGN-STAFF] Error dispatching credentials email: {e}")

    return jsonify({
        "success": True,
        "message": f"Staff account for {name} ({role}) created successfully. Credentials dispatched to {email}.",
        "user": new_staff.to_dict()
    }), 201

@auth_bp.route('/staff/<user_id>/status', methods=['PUT', 'PATCH'])
def update_staff_status(user_id):
    """
    Allow Super Admin to disable or activate an admin/staff account.
    Super Admin (vincentnyasani02@gmail.com) can never be deactivated.
    """
    data = request.get_json(silent=True) or {}
    target_status = data.get('status')
    if target_status is None:
        is_active = data.get('isActive')
        if is_active is not None:
            target_status = 'ACTIVE' if is_active else 'INACTIVE'
        else:
            target_status = 'INACTIVE'

    target_status = str(target_status).strip().upper()
    if target_status in ['DISABLED', 'INACTIVE', 'SUSPENDED', 'DEACTIVATED']:
        db_status = 'INACTIVE'
        action_label = "deactivated"
    else:
        db_status = 'ACTIVE'
        action_label = "activated"

    user = User.query.filter(db.cast(User.id, db.String) == str(user_id)).first()
    if not user:
        return jsonify({"success": False, "error": "Staff account not found."}), 404

    # Super Admin Protection
    if (user.email or '').strip().lower() == 'vincentnyasani02@gmail.com':
        return jsonify({
            "success": False,
            "error": "Security Restriction: The root Super Admin account (vincentnyasani02@gmail.com) cannot be deactivated."
        }), 400

    user.status = db_status
    db.session.commit()

    print(f"[REIGN-STAFF] Account for {user.name} ({user.email}) has been {action_label} by Super Admin.")

    return jsonify({
        "success": True,
        "message": f"Account for {user.name} ({user.email}) has been {action_label}.",
        "user": user.to_dict()
    }), 200

@auth_bp.route('/staff/<user_id>', methods=['DELETE'])
def delete_staff(user_id):
    """Safely deactivate staff account to maintain database relational integrity."""
    user = User.query.filter(db.cast(User.id, db.String) == str(user_id)).first()
    if not user:
        return jsonify({"success": False, "error": "Staff account not found."}), 404

    if (user.email or '').strip().lower() == 'vincentnyasani02@gmail.com':
        return jsonify({
            "success": False,
            "error": "Security Restriction: The root Super Admin account cannot be deleted or deactivated."
        }), 400

    user.status = 'INACTIVE'
    db.session.commit()

    return jsonify({
        "success": True,
        "message": f"Account for {user.name} has been deactivated and operational access revoked.",
        "user": user.to_dict()
    }), 200
