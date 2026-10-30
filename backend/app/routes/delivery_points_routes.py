import json
from flask import Blueprint, request, jsonify
from app import db
from app.models.app_config import AppConfig, DEFAULT_DELIVERY_POINTS

from app.services.cache_service import cache

delivery_points_bp = Blueprint('delivery_points', __name__)

@delivery_points_bp.route('', methods=['GET'])
def get_delivery_points():
    cache_key = "config:delivery_points"
    cached = cache.get(cache_key)
    if cached is not None:
        resp = jsonify(cached)
        resp.headers['X-Reign-Cache'] = 'HIT'
        return resp, 200

    try:
        config = AppConfig.get_or_create()
        pts = config.to_dict().get('deliveryPoints', DEFAULT_DELIVERY_POINTS)
        payload = {
            "success": True,
            "deliveryPoints": pts,
            "count": len(pts)
        }
        cache.set(cache_key, payload, ttl=600, tags=['config'])
        resp = jsonify(payload)
        resp.headers['X-Reign-Cache'] = 'MISS'
        return resp, 200
    except Exception as e:
        return jsonify({
            "success": True,
            "deliveryPoints": DEFAULT_DELIVERY_POINTS,
            "count": len(DEFAULT_DELIVERY_POINTS)
        }), 200

@delivery_points_bp.route('', methods=['POST'])
def save_delivery_points():
    try:
        config = AppConfig.get_or_create()
        data = request.get_json(silent=True) or {}
        points = data.get('deliveryPoints')
        
        # If single point sent, append or update
        if not points and 'name' in data:
            current = config.to_dict().get('deliveryPoints', DEFAULT_DELIVERY_POINTS)
            new_id = data.get('id') or f"dp-{data.get('town', 'hub').lower()}-{len(current)+1}"
            new_pt = {
                "id": new_id,
                "name": data.get('name'),
                "town": data.get('town', 'Kenya'),
                "address": data.get('address', ''),
                "landmark": data.get('landmark', ''),
                "hours": data.get('hours', 'Mon - Sat: 8:00 AM - 8:00 PM'),
                "fee": float(data.get('fee', 80.0)),
                "phone": data.get('phone', '+254712345678'),
                "isActive": bool(data.get('isActive', True))
            }
            existing_idx = next((i for i, p in enumerate(current) if p.get('id') == new_id), -1)
            if existing_idx != -1:
                current[existing_idx] = new_pt
            else:
                current.append(new_pt)
            points = current

        if points is not None:
            config.delivery_points_json = json.dumps(points)
            db.session.commit()
            cache.invalidate_tag('config')
            return jsonify({
                "success": True,
                "message": "Delivery points updated successfully",
                "deliveryPoints": points
            }), 200
        else:
            return jsonify({"success": False, "error": "No delivery points provided"}), 400
    except Exception as e:
        db.session.rollback()
        return jsonify({"success": False, "error": str(e)}), 500

@delivery_points_bp.route('/<point_id>', methods=['DELETE'])
def delete_delivery_point(point_id):
    try:
        config = AppConfig.get_or_create()
        current = config.to_dict().get('deliveryPoints', DEFAULT_DELIVERY_POINTS)
        updated = [p for p in current if p.get('id') != point_id]
        config.delivery_points_json = json.dumps(updated)
        db.session.commit()
        cache.invalidate_tag('config')
        return jsonify({
            "success": True,
            "message": f"Delivery point {point_id} deleted successfully",
            "deliveryPoints": updated
        }), 200
    except Exception as e:
        db.session.rollback()
        return jsonify({"success": False, "error": str(e)}), 500
