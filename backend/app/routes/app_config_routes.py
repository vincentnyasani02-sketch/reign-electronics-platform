import json
from flask import Blueprint, request, jsonify
from app import db
from app.models.app_config import AppConfig
from app.services.cache_service import cache

app_config_bp = Blueprint('app_config', __name__)

@app_config_bp.route('', methods=['GET'])
@app_config_bp.route('/', methods=['GET'])
def get_app_config():
    try:
        cache_key = "config:app_config"
        cached = cache.get(cache_key)
        if cached is not None:
            resp = jsonify(cached)
            resp.headers['X-Reign-Cache'] = 'HIT'
            return resp, 200

        config = AppConfig.get_or_create()
        data = {
            "success": True,
            "config": config.to_dict()
        }
        cache.set(cache_key, data, ttl=600, tags=['config'])
        resp = jsonify(data)
        resp.headers['X-Reign-Cache'] = 'MISS'
        return resp, 200
    except Exception as e:
        return jsonify({
            "success": False,
            "error": str(e)
        }), 500

@app_config_bp.route('', methods=['POST', 'PUT'])
@app_config_bp.route('/', methods=['POST', 'PUT'])
def update_app_config():
    try:
        config = AppConfig.get_or_create()
        data = request.get_json() or {}

        if 'banners' in data:
            config.banners_json = json.dumps(data['banners'])
        if 'flashSale' in data:
            config.flash_sale_json = json.dumps(data['flashSale'])
        if 'lpgPrices' in data:
            config.lpg_prices_json = json.dumps(data['lpgPrices'])
        if 'announcement' in data:
            config.announcement_text = data['announcement']
        if 'storeInfo' in data:
            config.store_info_json = json.dumps(data['storeInfo'])
        if 'deliveryPoints' in data:
            config.delivery_points_json = json.dumps(data['deliveryPoints'])
        if 'gateways' in data:
            config.gateways_json = json.dumps(data['gateways'])

        db.session.commit()

        # Invalidate config cache
        cache.invalidate_tag('config')

        return jsonify({
            "success": True,
            "message": "App configuration saved successfully",
            "config": config.to_dict()
        }), 200
    except Exception as e:
        db.session.rollback()
        return jsonify({
            "success": False,
            "error": str(e)
        }), 500
