from flask import Blueprint, jsonify, request
from app.services.cache_service import cache

cache_bp = Blueprint('cache', __name__)

@cache_bp.route('/stats', methods=['GET'])
def get_cache_stats():
    """Returns real-time efficiency and memory metrics for the in-memory cache system."""
    return jsonify({
        "success": True,
        "service": "Reign Performance & Caching Engine",
        "stats": cache.stats()
    }), 200

@cache_bp.route('/clear', methods=['POST'])
def clear_cache():
    """Flushes entire cache or specific tags (e.g. {'tag': 'products'})."""
    data = request.get_json(silent=True) or {}
    tag = data.get('tag')
    if tag:
        cache.invalidate_tag(tag)
        return jsonify({
            "success": True,
            "message": f"Cache invalidated for tag: '{tag}'",
            "stats": cache.stats()
        }), 200

    cache.clear()
    return jsonify({
        "success": True,
        "message": "Entire Reign cache flushed successfully",
        "stats": cache.stats()
    }), 200

@cache_bp.route('/warm', methods=['POST'])
def warm_cache():
    """Pre-warms critical queries into memory for sub-millisecond response times."""
    from app.models.product import Product
    from app.models.category import Category
    from app.models.branch import StoreBranch
    from app.models.app_config import AppConfig

    try:
        # Pre-cache products count and version
        latest_product = Product.query.order_by(Product.updated_at.desc().nullslast(), Product.created_at.desc()).first()
        Product.query.order_by(Product.sales.desc(), Product.created_at.desc()).all()
        Category.query.order_by(Category.display_order.asc()).all()
        StoreBranch.query.filter_by(is_active=True).all()
        AppConfig.get_or_create()

        return jsonify({
            "success": True,
            "message": "Reign cache pre-warmed successfully across products, categories, branches, and configs",
            "stats": cache.stats()
        }), 200
    except Exception as e:
        return jsonify({
            "success": False,
            "error": f"Cache warming failed: {str(e)}"
        }), 500
