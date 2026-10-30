from flask import Blueprint, request, jsonify
from app import db
from app.models.cart import Cart

cart_bp = Blueprint('cart', __name__)

def get_current_user_id():
    user_id = request.headers.get('X-User-Id') or request.args.get('user_id') or request.args.get('userId')
    if user_id:
        return str(user_id).strip()

    auth_header = request.headers.get('Authorization')
    if auth_header and auth_header.startswith("Bearer "):
        try:
            from flask_jwt_extended import decode_token
            decoded = decode_token(auth_header.split(" ")[1])
            return str(decoded['sub'])
        except Exception:
            pass
    return None

@cart_bp.route('', methods=['GET'])
def get_cart():
    user_id = get_current_user_id()
    if not user_id:
        return jsonify({"success": True, "items": [], "message": "Guest cart empty"}), 200

    cart = Cart.query.filter_by(user_id=user_id).first()
    if not cart:
        return jsonify({
            "success": True,
            "userId": user_id,
            "items": [],
            "cart": {"userId": user_id, "items": []}
        }), 200

    return jsonify({
        "success": True,
        "userId": user_id,
        "items": cart.get_items(),
        "cart": cart.to_dict()
    }), 200

@cart_bp.route('', methods=['POST', 'PUT'])
def sync_cart():
    data = request.get_json(silent=True) or {}
    user_id = data.get('user_id') or data.get('userId') or get_current_user_id()
    items = data.get('items', [])

    if not user_id:
        return jsonify({"success": False, "error": "user_id is required to sync cart"}), 400

    user_id = str(user_id).strip()
    cart = Cart.query.filter_by(user_id=user_id).first()
    if not cart:
        cart = Cart(user_id=user_id)
        db.session.add(cart)

    cart.set_items(items)
    db.session.commit()

    return jsonify({
        "success": True,
        "message": "Cart synchronized with database",
        "userId": user_id,
        "items": cart.get_items(),
        "cart": cart.to_dict()
    }), 200

@cart_bp.route('', methods=['DELETE'])
def clear_cart():
    user_id = get_current_user_id()
    data = request.get_json(silent=True) or {}
    if not user_id:
        user_id = data.get('user_id') or data.get('userId')

    if not user_id:
        return jsonify({"success": False, "error": "user_id required"}), 400

    user_id = str(user_id).strip()
    cart = Cart.query.filter_by(user_id=user_id).first()
    if cart:
        cart.set_items([])
        db.session.commit()

    return jsonify({"success": True, "message": "Cart cleared", "items": []}), 200
