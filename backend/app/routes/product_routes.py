import json
import uuid
from flask import Blueprint, request, jsonify, Response
from app import db
from app.models.product import Product
from app.services.cache_service import cache

product_bp = Blueprint('products', __name__)

@product_bp.route('', methods=['GET'])
def get_products():
    category = request.args.get('category')
    search = request.args.get('search')
    in_stock_only = request.args.get('inStock')

    # Retrieve version stamp for cache validation and ETag
    latest_product = Product.query.order_by(Product.updated_at.desc().nullslast(), Product.created_at.desc()).first()
    latest_update = (latest_product.updated_at or latest_product.created_at) if latest_product else None
    version_str = str(int(latest_update.timestamp())) if latest_update else "1"

    # Fast HTTP 304 Not Modified validation (0ms, 0 payload)
    client_etag = request.headers.get('If-None-Match')
    if not search and client_etag and client_etag.strip() in (f'"{version_str}"', version_str):
        res = Response(status=304)
        res.headers['ETag'] = f'"{version_str}"'
        res.headers['Cache-Control'] = 'public, max-age=60, stale-while-revalidate=120'
        res.headers['X-Reign-Cache'] = '304-NOT-MODIFIED'
        return res

    # Fast in-memory cache lookup
    cache_key = f"products:list:{category}:{search}:{in_stock_only}:{version_str}"
    cached_payload = cache.get(cache_key)
    if cached_payload is not None:
        response = jsonify(cached_payload)
        response.headers['ETag'] = f'"{version_str}"'
        response.headers['Cache-Control'] = 'public, max-age=60, stale-while-revalidate=120'
        response.headers['X-Reign-Cache'] = 'HIT'
        return response, 200

    query = Product.query

    if category and category.lower() != 'all':
        query = query.filter(Product.category.ilike(f"%{category}%"))

    if search:
        search_term = f"%{search}%"
        query = query.filter(
            (Product.title.ilike(search_term)) |
            (Product.sku.ilike(search_term)) |
            (Product.category.ilike(search_term)) |
            (Product.short_description.ilike(search_term))
        )

    if in_stock_only and in_stock_only.lower() in ['true', '1']:
        query = query.filter(Product.in_stock == True)

    products = query.order_by(Product.sales.desc(), Product.created_at.desc()).all()

    payload = {
        "success": True,
        "count": len(products),
        "version": version_str,
        "lastUpdated": latest_update.isoformat() if latest_update else None,
        "products": [p.to_dict() for p in products]
    }

    # Cache payload with 'products' tag for instant invalidation on writes
    cache.set(cache_key, payload, ttl=120, tags=['products'])

    response = jsonify(payload)
    response.headers['ETag'] = f'"{version_str}"'
    response.headers['Cache-Control'] = 'public, max-age=60, stale-while-revalidate=120'
    response.headers['X-Reign-Cache'] = 'MISS'
    return response, 200

@product_bp.route('/sync-status', methods=['GET'])
def get_sync_status():
    cache_key = "products:sync-status"
    cached_sync = cache.get(cache_key)
    if cached_sync is not None:
        resp = jsonify(cached_sync)
        resp.headers['X-Reign-Cache'] = 'HIT'
        return resp, 200

    total_count = Product.query.count()
    latest_product = Product.query.order_by(Product.updated_at.desc().nullslast(), Product.created_at.desc()).first()
    latest_update = (latest_product.updated_at or latest_product.created_at) if latest_product else None
    version_str = str(int(latest_update.timestamp())) if latest_update else "1"

    data = {
        "success": True,
        "count": total_count,
        "version": version_str,
        "lastUpdated": latest_update.isoformat() if latest_update else None
    }
    cache.set(cache_key, data, ttl=30, tags=['products'])
    resp = jsonify(data)
    resp.headers['X-Reign-Cache'] = 'MISS'
    return resp, 200

@product_bp.route('/categories', methods=['GET'])
def get_categories():
    cache_key = "products:categories"
    cached = cache.get(cache_key)
    if cached is not None:
        resp = jsonify(cached)
        resp.headers['X-Reign-Cache'] = 'HIT'
        return resp, 200

    from app.models.category import Category
    cats = Category.query.order_by(Category.display_order.asc()).all()
    if cats:
        data = {
            "success": True,
            "count": len(cats),
            "categories": [c.to_dict() for c in cats]
        }
        cache.set(cache_key, data, ttl=300, tags=['products', 'categories'])
        resp = jsonify(data)
        resp.headers['X-Reign-Cache'] = 'MISS'
        return resp, 200

    categories = db.session.query(Product.category, db.func.count(Product.id)).group_by(Product.category).all()
    results = [{"category": cat, "productCount": count} for cat, count in categories]
    data = {"success": True, "categories": results}
    cache.set(cache_key, data, ttl=300, tags=['products', 'categories'])
    resp = jsonify(data)
    resp.headers['X-Reign-Cache'] = 'MISS'
    return resp, 200

@product_bp.route('/branches', methods=['GET'])
def get_branches():
    cache_key = "products:branches"
    cached = cache.get(cache_key)
    if cached is not None:
        resp = jsonify(cached)
        resp.headers['X-Reign-Cache'] = 'HIT'
        return resp, 200

    from app.models.branch import StoreBranch
    branches = StoreBranch.query.filter_by(is_active=True).all()
    data = {
        "success": True,
        "count": len(branches),
        "branches": [b.to_dict() for b in branches]
    }
    cache.set(cache_key, data, ttl=600, tags=['branches'])
    resp = jsonify(data)
    resp.headers['X-Reign-Cache'] = 'MISS'
    return resp, 200

@product_bp.route('/<product_id>', methods=['GET'])
def get_product(product_id):
    cache_key = f"product:item:{product_id}"
    cached = cache.get(cache_key)
    if cached is not None:
        resp = jsonify(cached)
        resp.headers['X-Reign-Cache'] = 'HIT'
        return resp, 200

    product = Product.query.filter((db.cast(Product.id, db.String) == str(product_id)) | (Product.sku == str(product_id))).first()
    if not product:
        return jsonify({"success": False, "error": "Product not found"}), 404

    data = {"success": True, "product": product.to_dict()}
    cache.set(cache_key, data, ttl=180, tags=['products'])
    resp = jsonify(data)
    resp.headers['X-Reign-Cache'] = 'MISS'
    return resp, 200

@product_bp.route('', methods=['POST'])
def create_product():
    data = request.get_json() or {}
    title = data.get('title')
    price = data.get('price')

    if not title or price is None:
        return jsonify({"success": False, "error": "Title and price are required"}), 400

    raw_id = data.get('id')
    try:
        new_id = uuid.UUID(str(raw_id)) if raw_id else uuid.uuid4()
    except (ValueError, TypeError):
        new_id = uuid.uuid4()
    sku = data.get('sku') or f"REG-{uuid.uuid4().hex[:5].upper()}"
    stock = int(data.get('stock', data.get('stockCount', 10)))

    product = Product(
        id=new_id,
        sku=sku,
        title=title,
        category=data.get('category', 'Mali Mali'),
        price=float(price),
        original_price=float(data.get('originalPrice')) if data.get('originalPrice') else None,
        stock=stock,
        image=data.get('image', data.get('imageUrl', 'https://images.unsplash.com/photo-1550009158-9ebf69173e03?auto=format&fit=crop&w=400&q=80')),
        rating=float(data.get('rating', 4.8)),
        reviews_count=int(data.get('reviewsCount', 24)),
        badge=data.get('badge'),
        short_description=data.get('shortDescription') or data.get('description') or title,
        full_description=data.get('fullDescription') or data.get('description') or title,
        specs_json=json.dumps(data.get('specs', {}))
    )
    product.update_stock_status()

    db.session.add(product)
    db.session.commit()

    # Invalidate cache for products and dashboard stats
    cache.invalidate_tags('products', 'stats')

    return jsonify({
        "success": True,
        "message": "Product created successfully",
        "product": product.to_dict()
    }), 201

@product_bp.route('/<product_id>', methods=['PUT'])
def update_product(product_id):
    product = Product.query.filter((db.cast(Product.id, db.String) == str(product_id)) | (Product.sku == str(product_id))).first()
    if not product:
        return jsonify({"success": False, "error": "Product not found"}), 404

    data = request.get_json() or {}
    if 'title' in data:
        product.title = data['title']
    if 'category' in data:
        product.category = data['category']
    if 'price' in data:
        product.price = float(data['price'])
    if 'originalPrice' in data:
        product.original_price = float(data['originalPrice']) if data['originalPrice'] else None
    if 'stock' in data or 'stockCount' in data:
        product.stock = int(data.get('stock', data.get('stockCount', product.stock)))
        product.update_stock_status()
    if 'image' in data or 'imageUrl' in data:
        product.image = data.get('image', data.get('imageUrl'))
    if 'badge' in data:
        product.badge = data['badge']
    if 'isDealOfDay' in data or 'isOnOffer' in data or 'is_deal_of_day' in data:
        val = data.get('isDealOfDay', data.get('isOnOffer', data.get('is_deal_of_day')))
        product.is_deal_of_day = bool(val)
    if 'isFeatured' in data or 'is_featured' in data:
        val = data.get('isFeatured', data.get('is_featured'))
        product.is_featured = bool(val)
    if 'brand' in data:
        product.brand = data['brand']
    if 'description' in data:
        product.short_description = data['description']
        product.full_description = data['description']
    if 'shortDescription' in data:
        product.short_description = data['shortDescription']
    if 'fullDescription' in data:
        product.full_description = data['fullDescription']
    if 'specs' in data:
        product.specs_json = json.dumps(data['specs'])

    from datetime import datetime
    product.updated_at = datetime.utcnow()
    db.session.commit()

    # Invalidate cache for products and dashboard stats
    cache.invalidate_tags('products', 'stats')

    return jsonify({"success": True, "message": "Product updated", "product": product.to_dict()}), 200

@product_bp.route('/<product_id>/toggle-offer', methods=['POST'])
def toggle_product_offer(product_id):
    product = Product.query.filter((db.cast(Product.id, db.String) == str(product_id)) | (Product.sku == str(product_id))).first()
    if not product:
        return jsonify({"success": False, "error": "Product not found"}), 404

    data = request.get_json(silent=True) or {}
    product.is_deal_of_day = not product.is_deal_of_day

    if product.is_deal_of_day:
        if not product.original_price or product.original_price <= product.price:
            product.original_price = round(product.price * 1.25, -1)
        if not product.badge:
            product.badge = "Flash Sale"
    else:
        if product.badge == "Flash Sale":
            product.badge = None

    db.session.commit()

    # Invalidate cache
    cache.invalidate_tags('products', 'stats')

    return jsonify({
        "success": True,
        "message": f"Product '{product.title}' {'placed ON OFFER' if product.is_deal_of_day else 'removed from offers'}",
        "isOnOffer": product.is_deal_of_day,
        "product": product.to_dict()
    }), 200

@product_bp.route('/<product_id>', methods=['DELETE'])
def delete_product(product_id):
    product = Product.query.filter((db.cast(Product.id, db.String) == str(product_id)) | (Product.sku == str(product_id))).first()
    if not product:
        return jsonify({"success": False, "error": "Product not found"}), 404

    db.session.delete(product)
    db.session.commit()

    # Invalidate cache
    cache.invalidate_tags('products', 'stats')

    return jsonify({"success": True, "message": "Product deleted successfully"}), 200
