from flask import Blueprint, jsonify
from app import db
from app.models.order import Order
from app.models.product import Product
from app.models.repair import RepairTicket
from app.services.cache_service import cache

stats_bp = Blueprint('stats', __name__)

@stats_bp.route('', methods=['GET'])
@stats_bp.route('/dashboard', methods=['GET'])
def get_dashboard_metrics():
    cache_key = "stats:dashboard"
    cached = cache.get(cache_key)
    if cached is not None:
        resp = jsonify(cached)
        resp.headers['X-Reign-Cache'] = 'HIT'
        return resp, 200

    # Total revenue
    total_revenue = db.session.query(db.func.sum(Order.total_amount)).filter(
        (db.cast(Order.payment_status, db.String).ilike('%PAID%')) |
        (db.cast(Order.status, db.String).in_(['Paid', 'Delivered', 'PAID', 'DELIVERED']))
    ).scalar() or 0.0

    total_orders = Order.query.count()
    active_repairs = RepairTicket.query.filter(RepairTicket.stage != 'COMPLETED').count()
    low_stock_products = Product.query.filter(Product.stock <= 5).all()

    recent_orders = Order.query.order_by(Order.created_at.desc()).limit(5).all()
    recent_repairs = RepairTicket.query.order_by(RepairTicket.date_created.desc()).limit(4).all()
    top_products = Product.query.order_by(Product.sales.desc()).limit(5).all()

    from app.models.rider import RiderProfile
    from app.models.branch import StoreBranch
    from app.models.category import Category

    riders_online = RiderProfile.query.filter(RiderProfile.is_online == True).count()
    branches_count = StoreBranch.query.filter(StoreBranch.is_active == True).count()
    categories_count = Category.query.count()

    payload = {
        "success": True,
        "metrics": {
            "totalRevenue": float(total_revenue),
            "grossRevenue": float(total_revenue),
            "totalOrders": total_orders,
            "activeRepairs": active_repairs,
            "lowStockCount": len(low_stock_products),
            "ridersOnline": riders_online,
            "branchesCount": branches_count,
            "categoriesCount": categories_count
        },
        "lowStockProducts": [p.to_dict() for p in low_stock_products],
        "recentOrders": [o.to_dict() for o in recent_orders],
        "recentRepairs": [r.to_dict() for r in recent_repairs],
        "topSelling": [p.to_dict() for p in top_products]
    }

    cache.set(cache_key, payload, ttl=30, tags=['stats'])
    resp = jsonify(payload)
    resp.headers['X-Reign-Cache'] = 'MISS'
    return resp, 200
