import json
import uuid
from flask import Blueprint, request, jsonify, Response
from app import db
from app.models.product import Product, ProductReview
from app.models.order import Order
from app.models.user import User
from app.services.cache_service import cache
from app.services.email_service import send_marketing_campaign_email

product_bp = Blueprint('products', __name__)

@product_bp.route('', methods=['GET'])
def get_products():
    category = request.args.get('category')
    search = request.args.get('search')
    in_stock_only = request.args.get('inStock')
    deals_only = request.args.get('dealsOnly') or request.args.get('deal_of_day') or request.args.get('onOffer')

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
    cache_key = f"products:list:{category}:{search}:{in_stock_only}:{deals_only}:{version_str}"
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

    if deals_only and deals_only.lower() in ['true', '1']:
        query = query.filter(Product.is_deal_of_day == True)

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

def _normalize_product_images(data, fallback_image=None):
    raw_list = []
    if isinstance(data.get('images'), list):
        raw_list.extend(data.get('images'))
    elif isinstance(data.get('images'), str) and data.get('images').strip():
        raw_list.extend([s.strip() for s in data.get('images').splitlines() if s.strip()])

    primary = data.get('image') or data.get('imageUrl') or fallback_image
    if primary and str(primary).strip():
        raw_list.insert(0, str(primary).strip())

    deduped = []
    for item in raw_list:
        val = str(item).strip()
        if val and val not in deduped:
            deduped.append(val)

    default_img = 'https://images.unsplash.com/photo-1550009158-9ebf69173e03?auto=format&fit=crop&w=400&q=80'
    if not deduped:
        deduped = [fallback_image or default_img]
    return deduped[0], deduped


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

    primary_image, images_list = _normalize_product_images(data)
    specs_dict = dict(data.get('specs', {}) if isinstance(data.get('specs'), dict) else {})
    if data.get('variants'):
        specs_dict['variants'] = data['variants']
    specs_dict['images'] = images_list

    product = Product(
        id=new_id,
        sku=sku,
        title=title,
        category=data.get('category', 'Mali Mali'),
        brand=data.get('brand', 'Reign'),
        price=float(price),
        original_price=float(data.get('originalPrice')) if data.get('originalPrice') else None,
        stock=stock,
        image=primary_image,
        rating=float(data.get('rating', 4.8)),
        reviews_count=int(data.get('reviewsCount', 24)),
        badge=data.get('badge'),
        is_deal_of_day=bool(data.get('isDealOfDay', data.get('isOnOffer', False))),
        is_featured=bool(data.get('isFeatured', False)),
        short_description=data.get('shortDescription') or data.get('description') or title,
        full_description=data.get('fullDescription') or data.get('description') or title,
        specs_json=json.dumps(specs_dict)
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
    if 'sku' in data and data['sku']:
        product.sku = data['sku']
    if 'price' in data:
        product.price = float(data['price'])
    if 'originalPrice' in data:
        product.original_price = float(data['originalPrice']) if data['originalPrice'] else None
    if 'stock' in data or 'stockCount' in data:
        product.stock = int(data.get('stock', data.get('stockCount', product.stock)))
        product.update_stock_status()

    try:
        current_specs = json.loads(product.specs_json) if product.specs_json else {}
        if not isinstance(current_specs, dict):
            current_specs = {}
    except Exception:
        current_specs = {}

    if 'specs' in data and isinstance(data['specs'], dict):
        current_specs.update(data['specs'])

    if 'images' in data or 'image' in data or 'imageUrl' in data:
        primary_image, images_list = _normalize_product_images(data, fallback_image=product.image)
        product.image = primary_image
        current_specs['images'] = images_list

    product.specs_json = json.dumps(current_specs)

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

# ==========================================================
# REVIEWS & CUSTOMER FEEDBACK FOR DELIVERED PURCHASES
# ==========================================================

@product_bp.route('/<product_id>/reviews', methods=['GET'])
def get_product_reviews(product_id):
    product = Product.query.filter((db.cast(Product.id, db.String) == str(product_id)) | (Product.sku == str(product_id))).first()
    pid_str = str(product.id) if product else str(product_id)

    reviews = ProductReview.query.filter_by(product_id=pid_str).order_by(ProductReview.created_at.desc()).all()
    avg_rating = round(sum(r.rating for r in reviews) / len(reviews), 1) if reviews else (product.rating if product else 5.0)

    return jsonify({
        "success": True,
        "count": len(reviews),
        "averageRating": avg_rating,
        "reviews": [r.to_dict() for r in reviews]
    }), 200

@product_bp.route('/<product_id>/reviews', methods=['POST'])
def submit_product_review(product_id):
    product = Product.query.filter((db.cast(Product.id, db.String) == str(product_id)) | (Product.sku == str(product_id))).first()
    if not product:
        return jsonify({"success": False, "error": "Product not found"}), 404

    data = request.get_json() or {}
    order_id = data.get('orderId') or data.get('order_id')
    rating = data.get('rating')
    comment = (data.get('comment') or '').strip()
    title = (data.get('title') or '').strip()
    customer_name = (data.get('customerName') or data.get('customer_name') or 'Verified Shopper').strip()
    customer_email = data.get('customerEmail') or data.get('customer_email')
    user_id = data.get('userId') or data.get('user_id')

    if not order_id:
        return jsonify({"success": False, "error": "Order ID is required to verify your delivered purchase."}), 400

    if not rating or not (1 <= int(rating) <= 5):
        return jsonify({"success": False, "error": "Please provide a valid rating between 1 and 5 stars."}), 400

    if not comment or len(comment) < 5:
        return jsonify({"success": False, "error": "Please provide a review comment (minimum 5 characters)."}), 400

    # Verify order exists and is delivered
    order = Order.query.filter(
        (Order.order_id == str(order_id)) | 
        (Order.id == str(order_id)) | 
        (Order.order_id == f"REG-{str(order_id).replace('REG-', '')}")
    ).first()

    if not order:
        return jsonify({"success": False, "error": f"Order #{order_id} not found in our system."}), 404

    # Enforce delivered status verified by admin/dispatch
    is_delivered = (
        (order.status and order.status.strip().lower() == 'delivered') or
        (order.rider_status and order.rider_status.strip().upper() == 'DELIVERED')
    )
    if not is_delivered:
        return jsonify({
            "success": False,
            "error": f"Reviews can only be submitted after your order has been delivered and checked by our dispatch team. Current order status: {order.status}."
        }), 400

    # Verify product was part of this order
    purchased = False
    try:
        items = json.loads(order.items_json) if order.items_json else []
        for it in items:
            it_id = str(it.get('id') or it.get('productId') or '')
            it_sku = str(it.get('sku') or '')
            it_title = str(it.get('title') or it.get('name') or '').lower()
            if (it_id and (it_id == str(product.id) or it_id == str(product.sku))) or \
               (it_sku and it_sku == str(product.sku)) or \
               (product.title.lower() in it_title or it_title in product.title.lower()):
                purchased = True
                break
    except Exception:
        purchased = True

    if not purchased and order.items_summary:
        if product.title.lower() in order.items_summary.lower() or str(product.sku).lower() in order.items_summary.lower():
            purchased = True

    if not purchased:
        return jsonify({
            "success": False,
            "error": f"This product does not appear to be part of order #{order.order_id}."
        }), 400

    # Prevent duplicate reviews from the same order for the same product
    existing = ProductReview.query.filter_by(
        product_id=str(product.id),
        order_id=str(order.order_id)
    ).first()
    if existing:
        return jsonify({
            "success": False,
            "error": f"You have already submitted a review for this product under order #{order.order_id}."
        }), 400

    # Create new verified review
    review = ProductReview(
        id=str(uuid.uuid4()),
        product_id=str(product.id),
        order_id=str(order.order_id),
        user_id=str(user_id) if user_id else order.user_id,
        customer_name=customer_name or order.customer_name or 'Verified Customer',
        customer_email=customer_email or order.customer_email,
        rating=int(rating),
        title=title or f"Review for {product.title}",
        comment=comment,
        is_verified_purchase=True
    )
    db.session.add(review)

    # Recalculate average rating & count
    all_revs = ProductReview.query.filter_by(product_id=str(product.id)).all()
    total_ratings = sum(r.rating for r in all_revs) + int(rating)
    count = len(all_revs) + 1
    new_avg = round(total_ratings / count, 1)

    product.rating = new_avg
    product.reviews_count = count
    db.session.commit()

    # Invalidate cache
    cache.invalidate_tags('products')

    return jsonify({
        "success": True,
        "message": "Thank you! Your verified product review has been submitted and published.",
        "review": review.to_dict(),
        "productRating": new_avg,
        "reviewsCount": count
    }), 201

# ==========================================================
# ADMIN MARKETING & FLASH SALE EMAIL CAMPAIGNS
# ==========================================================

@product_bp.route('/broadcast', methods=['POST'])
def broadcast_campaign():
    data = request.get_json() or {}
    campaign_type = data.get('campaignType') or 'flash_sale' # 'flash_sale' or 'new_product'
    title = (data.get('title') or data.get('headline') or 'Special Offer from Reign Electronics').strip()
    message = (data.get('message') or data.get('description') or '').strip()
    product_id = data.get('productId')
    discount_text = data.get('discountText') or data.get('discount') or 'UP TO 40% OFF'
    cta_url = data.get('ctaUrl') or 'https://reignshop.com/#deals'

    product_info = None
    if product_id:
        prod = Product.query.filter((db.cast(Product.id, db.String) == str(product_id)) | (Product.sku == str(product_id))).first()
        if prod:
            product_info = {
                "title": prod.title,
                "price": prod.price,
                "originalPrice": prod.original_price,
                "image": prod.image,
                "category": prod.category,
                "badge": prod.badge
            }

    # Fetch unique customer emails from registered users and past orders
    emails = set()
    users = User.query.filter(User.email.isnot(None)).all()
    for u in users:
        if u.email and '@' in u.email:
            emails.add(u.email.strip().lower())

    orders = Order.query.filter(Order.customer_email.isnot(None)).all()
    for o in orders:
        if o.customer_email and '@' in o.customer_email:
            emails.add(o.customer_email.strip().lower())

    email_list = list(emails)
    if not email_list:
        email_list = ['vip-customers@reignshop.com'] # Fallback demonstration list

    # Send campaign
    sent_count = send_marketing_campaign_email(
        recipient_emails=email_list,
        campaign_type=campaign_type,
        title=title,
        message=message or f"Don't miss our exclusive {campaign_type.replace('_', ' ').title()} at Reign Electronics & Tech Care Molo!",
        product_info=product_info,
        discount_text=discount_text,
        cta_url=cta_url,
        async_send=True
    )

    return jsonify({
        "success": True,
        "message": f"Marketing broadcast triggered successfully to {len(email_list)} customer(s).",
        "campaignType": campaign_type,
        "recipientsQueued": len(email_list),
        "title": title
    }), 200

