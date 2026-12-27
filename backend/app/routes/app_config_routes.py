import os
import time
import json
import shutil
from werkzeug.utils import secure_filename
from flask import Blueprint, request, jsonify, current_app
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
            fs_data = data['flashSale']
            if isinstance(fs_data, dict):
                # Calculate endTimeMillis if reset or requested
                if fs_data.get('resetTimer') or (not fs_data.get('endTimeMillis') and 'durationHours' in fs_data):
                    hours = int(fs_data.get('durationHours', 4))
                    mins = int(fs_data.get('durationMinutes', 0))
                    fs_data['endTimeMillis'] = int(time.time() * 1000) + (hours * 3600 + mins * 60) * 1000
                
                # Sync dealProductIds with database products
                if 'dealProductIds' in fs_data and isinstance(fs_data['dealProductIds'], list):
                    deal_ids = [str(x) for x in fs_data['dealProductIds']]
                    from app.models.product import Product
                    if deal_ids:
                        Product.query.filter(
                            (db.cast(Product.id, db.String).in_(deal_ids)) | (Product.sku.in_(deal_ids))
                        ).update({Product.is_deal_of_day: True}, synchronize_session=False)
                        Product.query.filter(
                            ~((db.cast(Product.id, db.String).in_(deal_ids)) | (Product.sku.in_(deal_ids))),
                            Product.is_deal_of_day == True
                        ).update({Product.is_deal_of_day: False}, synchronize_session=False)
                    else:
                        Product.query.filter_by(is_deal_of_day=True).update({Product.is_deal_of_day: False}, synchronize_session=False)
                    cache.invalidate_tags('products', 'stats')
            config.flash_sale_json = json.dumps(fs_data)
        if 'lpgPrices' in data:
            config.lpg_prices_json = json.dumps(data['lpgPrices'])
        if 'lpgBrands' in data:
            config.lpg_brands_json = json.dumps(data['lpgBrands'])
        if 'lpgFittings' in data:
            config.lpg_fittings_json = json.dumps(data['lpgFittings'])
        if 'lpgSizes' in data:
            config.lpg_sizes_json = json.dumps(data['lpgSizes'])
        if 'announcement' in data:
            config.announcement_text = data['announcement']
        if 'storeInfo' in data:
            config.store_info_json = json.dumps(data['storeInfo'])
        if 'deliveryPoints' in data:
            config.delivery_points_json = json.dumps(data['deliveryPoints'])
        if 'gateways' in data:
            config.gateways_json = json.dumps(data['gateways'])
        if 'loyalty' in data:
            try:
                current_loyalty = json.loads(config.loyalty_json) if config.loyalty_json else {}
            except Exception:
                current_loyalty = {}
            if isinstance(data['loyalty'], dict):
                current_loyalty.update(data['loyalty'])
                config.loyalty_json = json.dumps(current_loyalty)
            elif isinstance(data['loyalty'], bool):
                current_loyalty['enabled'] = data['loyalty']
                config.loyalty_json = json.dumps(current_loyalty)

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

@app_config_bp.route('/upload-image', methods=['POST'])
def upload_lpg_image():
    """Uploads a gas brand or fitting image file and returns its URL."""
    try:
        if 'image' not in request.files:
            return jsonify({"success": False, "error": "No image file provided in form-data ('image')"}), 400

        file = request.files['image']
        if not file or file.filename == '':
            return jsonify({"success": False, "error": "Empty filename"}), 400

        filename = secure_filename(file.filename)
        timestamp = int(time.time())
        unique_name = f"lpg_{timestamp}_{filename}"

        # Target directory inside EstateAgency/assets/img/gas
        frontend_dir = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..', '..', 'EstateAgency', 'EstateAgency'))
        if not os.path.exists(frontend_dir):
            frontend_dir = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..', '..', 'EstateAgency'))

        gas_dir = os.path.join(frontend_dir, 'assets', 'img', 'gas')
        os.makedirs(gas_dir, exist_ok=True)

        destination = os.path.join(gas_dir, unique_name)
        file.save(destination)

        # Also mirror to alternate root if existing
        try:
            alt_dir = os.path.abspath(os.path.join(frontend_dir, '..', 'assets', 'img', 'gas'))
            if os.path.exists(os.path.dirname(alt_dir)):
                os.makedirs(alt_dir, exist_ok=True)
                shutil.copy2(destination, os.path.join(alt_dir, unique_name))
        except Exception:
            pass

        relative_url = f"assets/img/gas/{unique_name}"
        return jsonify({
            "success": True,
            "message": "Image uploaded successfully",
            "imageUrl": relative_url,
            "filename": unique_name
        }), 200
    except Exception as e:
        return jsonify({
            "success": False,
            "error": str(e)
        }), 500


@app_config_bp.route('/flash-sale/timer', methods=['POST'])
def update_flash_sale_timer():
    """Allows admin to dynamically start, stop, pause, or reset the Deals countdown timer."""
    try:
        config = AppConfig.get_or_create()
        data = request.get_json() or {}
        try:
            fs = json.loads(config.flash_sale_json) if config.flash_sale_json else {}
        except Exception:
            fs = {}

        action = data.get('action', 'start') # 'start', 'stop', 'pause', 'reset'
        hours = int(data.get('durationHours', fs.get('durationHours', 4)))
        mins = int(data.get('durationMinutes', fs.get('durationMinutes', 0)))
        enabled = data.get('enabled', True)

        if action in ['stop', 'pause']:
            fs['enabled'] = False
            fs['endTimeMillis'] = 0
            fs['endTime'] = ""
        else:
            # Action is start or reset
            fs['enabled'] = True if enabled is None else bool(enabled)
            fs['durationHours'] = hours
            fs['durationMinutes'] = mins
            if 'endTimeMillis' in data and int(data['endTimeMillis']) > int(time.time() * 1000):
                fs['endTimeMillis'] = int(data['endTimeMillis'])
            else:
                total_seconds = (hours * 3600) + (mins * 60)
                fs['endTimeMillis'] = int(time.time() * 1000) + (total_seconds * 1000)
            
            from datetime import datetime, timezone
            fs['endTime'] = datetime.fromtimestamp(fs['endTimeMillis'] / 1000.0, tz=timezone.utc).isoformat()

        if 'title' in data and data['title']:
            fs['title'] = str(data['title']).strip()

        config.flash_sale_json = json.dumps(fs)
        db.session.commit()
        cache.invalidate_tag('config')

        return jsonify({
            "success": True,
            "message": f"Deals countdown timer {action}ed successfully",
            "flashSale": config.to_dict()["flashSale"]
        }), 200
    except Exception as e:
        db.session.rollback()
        return jsonify({"success": False, "error": str(e)}), 500

@app_config_bp.route('/flash-sale/deals', methods=['GET'])
def get_flash_sale_deals():
    """Returns all goods placed in Deals / Flash Sales."""
    try:
        from app.models.product import Product
        config = AppConfig.get_or_create()
        try:
            fs = json.loads(config.flash_sale_json) if config.flash_sale_json else {}
        except Exception:
            fs = {}

        deal_ids = [str(x) for x in fs.get('dealProductIds', [])]
        query = Product.query.filter(
            (Product.is_deal_of_day == True) | 
            (db.cast(Product.id, db.String).in_(deal_ids)) | 
            (Product.sku.in_(deal_ids))
        ).order_by(Product.sales.desc(), Product.created_at.desc())
        products = query.all()

        return jsonify({
            "success": True,
            "count": len(products),
            "timer": {
                "enabled": fs.get("enabled", True),
                "title": fs.get("title", "FLASH SALES"),
                "durationHours": fs.get("durationHours", 4),
                "durationMinutes": fs.get("durationMinutes", 0),
                "endTimeMillis": fs.get("endTimeMillis", 0),
                "endTime": fs.get("endTime", "")
            },
            "products": [p.to_dict() for p in products]
        }), 200
    except Exception as e:
        return jsonify({"success": False, "error": str(e)}), 500

@app_config_bp.route('/flash-sale/deals/add', methods=['POST'])
def add_product_to_deals():
    """Admin endpoint to place a product directly into Deals."""
    try:
        data = request.get_json() or {}
        product_id = data.get('productId') or data.get('id')
        if not product_id:
            return jsonify({"success": False, "error": "productId is required"}), 400

        from app.models.product import Product
        product = Product.query.filter(
            (db.cast(Product.id, db.String) == str(product_id)) | (Product.sku == str(product_id))
        ).first()

        if not product:
            return jsonify({"success": False, "error": "Product not found"}), 404

        product.is_deal_of_day = True

        # Handle custom deal price or discount
        deal_price = data.get('dealPrice') or data.get('price')
        if deal_price is not None:
            deal_price = float(deal_price)
            if not product.original_price or product.original_price <= deal_price:
                product.original_price = product.price if product.price > deal_price else round(deal_price * 1.25, -1)
            product.price = deal_price
        else:
            # Default deal discount if no original price
            if not product.original_price or product.original_price <= product.price:
                product.original_price = round(product.price * 1.25, -1)

        custom_badge = data.get('badge')
        if custom_badge:
            product.badge = custom_badge
        elif not product.badge:
            product.badge = "Flash Sale"

        # Update app_config dealProductIds
        config = AppConfig.get_or_create()
        try:
            fs = json.loads(config.flash_sale_json) if config.flash_sale_json else {}
        except Exception:
            fs = {}
        deal_ids = list(fs.get('dealProductIds', []))
        if str(product.id) not in deal_ids:
            deal_ids.append(str(product.id))
        fs['dealProductIds'] = deal_ids
        config.flash_sale_json = json.dumps(fs)

        db.session.commit()
        cache.invalidate_tags('products', 'config', 'stats')

        return jsonify({
            "success": True,
            "message": f"Product '{product.title}' placed in Flash Deals!",
            "product": product.to_dict()
        }), 200
    except Exception as e:
        db.session.rollback()
        return jsonify({"success": False, "error": str(e)}), 500

@app_config_bp.route('/flash-sale/deals/remove', methods=['POST'])
def remove_product_from_deals():
    """Admin endpoint to remove a product from Deals."""
    try:
        data = request.get_json() or {}
        product_id = data.get('productId') or data.get('id')
        if not product_id:
            return jsonify({"success": False, "error": "productId is required"}), 400

        from app.models.product import Product
        product = Product.query.filter(
            (db.cast(Product.id, db.String) == str(product_id)) | (Product.sku == str(product_id))
        ).first()

        if product:
            product.is_deal_of_day = False
            if product.badge == "Flash Sale":
                product.badge = None

        config = AppConfig.get_or_create()
        try:
            fs = json.loads(config.flash_sale_json) if config.flash_sale_json else {}
        except Exception:
            fs = {}
        deal_ids = [str(x) for x in fs.get('dealProductIds', []) if str(x) != str(product_id) and (not product or str(x) != str(product.id))]
        fs['dealProductIds'] = deal_ids
        config.flash_sale_json = json.dumps(fs)

        db.session.commit()
        cache.invalidate_tags('products', 'config', 'stats')

        return jsonify({
            "success": True,
            "message": f"Product removed from Flash Deals",
            "productId": str(product_id)
        }), 200
    except Exception as e:
        db.session.rollback()
        return jsonify({"success": False, "error": str(e)}), 500
