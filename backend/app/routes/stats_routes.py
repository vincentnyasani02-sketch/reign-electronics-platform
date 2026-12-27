from flask import Blueprint, jsonify, request
from datetime import datetime, timedelta
from app import db
from app.models.order import Order
from app.models.user import User
from app.models.product import Product
from app.models.repair import RepairTicket
from app.models.rider import RiderProfile
from app.models.branch import StoreBranch
from app.models.category import Category
from app.services.cache_service import cache

stats_bp = Blueprint('stats', __name__)

@stats_bp.route('', methods=['GET'])
@stats_bp.route('/dashboard', methods=['GET'])
def get_dashboard_metrics():
    period = request.args.get('period', '30d').strip().lower()
    start_date_param = request.args.get('startDate') or request.args.get('start_date')
    end_date_param = request.args.get('endDate') or request.args.get('end_date')
    bypass_cache = request.args.get('refresh', '').lower() in ['1', 'true', 'yes']

    now = datetime.utcnow()
    end_dt = now

    # Determine date window
    if start_date_param and end_date_param:
        try:
            start_dt = datetime.strptime(start_date_param.strip(), '%Y-%m-%d')
            parsed_end = datetime.strptime(end_date_param.strip(), '%Y-%m-%d')
            end_dt = parsed_end.replace(hour=23, minute=59, second=59)
            period_label = f"{start_dt.strftime('%b %d, %Y')} – {parsed_end.strftime('%b %d, %Y')}"
            period = 'custom'
        except Exception:
            start_dt = (now - timedelta(days=30)).replace(hour=0, minute=0, second=0, microsecond=0)
            period_label = "Last 30 Days"
            period = '30d'
    elif period == 'today':
        start_dt = datetime(now.year, now.month, now.day, 0, 0, 0)
        period_label = f"Today ({now.strftime('%b %d, %Y')})"
    elif period == '7d':
        start_dt = (now - timedelta(days=7)).replace(hour=0, minute=0, second=0, microsecond=0)
        period_label = "Last 7 Days"
    elif period == '30d':
        start_dt = (now - timedelta(days=30)).replace(hour=0, minute=0, second=0, microsecond=0)
        period_label = "Last 30 Days"
    elif period in ['month', 'this_month']:
        start_dt = datetime(now.year, now.month, 1, 0, 0, 0)
        period_label = f"This Month ({now.strftime('%B %Y')})"
    elif period == '90d':
        start_dt = (now - timedelta(days=90)).replace(hour=0, minute=0, second=0, microsecond=0)
        period_label = "Last 90 Days"
    elif period == 'year':
        start_dt = datetime(now.year, 1, 1, 0, 0, 0)
        period_label = f"This Year ({now.year})"
    elif period == 'all':
        start_dt = datetime(2020, 1, 1, 0, 0, 0)
        period_label = "All Time"
    else:
        start_dt = (now - timedelta(days=30)).replace(hour=0, minute=0, second=0, microsecond=0)
        period_label = "Last 30 Days"
        period = '30d'

    cache_key = f"stats:dashboard:{period}:{start_dt.strftime('%Y%m%d')}:{end_dt.strftime('%Y%m%d')}"
    if not bypass_cache:
        cached = cache.get(cache_key)
        if cached is not None:
            resp = jsonify(cached)
            resp.headers['X-Reign-Cache'] = 'HIT'
            return resp, 200

    # 1. Total & New Users
    total_users_count = User.query.count()
    new_users_query = User.query.filter(User.created_at >= start_dt, User.created_at <= end_dt)
    new_users_count = new_users_query.count()

    # Previous period comparison for growth rates
    period_duration = (end_dt - start_dt)
    prev_start_dt = start_dt - period_duration
    prev_end_dt = start_dt
    prev_users_count = User.query.filter(User.created_at >= prev_start_dt, User.created_at < prev_end_dt).count()
    if prev_users_count > 0:
        user_growth_pct = round(((new_users_count - prev_users_count) / prev_users_count) * 100, 1)
    else:
        user_growth_pct = 100.0 if new_users_count > 0 else 0.0

    # 2. Orders & Revenue in Period
    period_orders = Order.query.filter(Order.created_at >= start_dt, Order.created_at <= end_dt).all()
    period_orders_count = len(period_orders)
    total_orders_count = Order.query.count()

    period_revenue = sum(float(o.total_amount or 0.0) for o in period_orders)
    avg_order_value = round(period_revenue / period_orders_count, 2) if period_orders_count > 0 else 0.0

    # Previous period orders comparison
    prev_orders = Order.query.filter(Order.created_at >= prev_start_dt, Order.created_at < prev_end_dt).all()
    prev_orders_count = len(prev_orders)
    prev_revenue = sum(float(o.total_amount or 0.0) for o in prev_orders)
    if prev_orders_count > 0:
        order_growth_pct = round(((period_orders_count - prev_orders_count) / prev_orders_count) * 100, 1)
    else:
        order_growth_pct = 100.0 if period_orders_count > 0 else 0.0

    if prev_revenue > 0:
        revenue_growth_pct = round(((period_revenue - prev_revenue) / prev_revenue) * 100, 1)
    else:
        revenue_growth_pct = 100.0 if period_revenue > 0 else 0.0

    # All-time revenue
    total_revenue = db.session.query(db.func.sum(Order.total_amount)).filter(
        (db.cast(Order.payment_status, db.String).ilike('%PAID%')) |
        (db.cast(Order.status, db.String).in_(['Paid', 'Delivered', 'PAID', 'DELIVERED']))
    ).scalar() or 0.0

    # Orders status breakdown in period
    status_counts = {
        "Delivered": 0,
        "Out for Delivery": 0,
        "Processing": 0,
        "Paid": 0,
        "Pending": 0,
        "Cancelled": 0
    }
    for o in period_orders:
        st = (o.status or 'Processing').capitalize()
        if st in status_counts:
            status_counts[st] += 1
        elif 'deliver' in st.lower():
            status_counts['Delivered'] += 1
        elif 'transit' in st.lower() or 'shipped' in st.lower():
            status_counts['Out for Delivery'] += 1
        else:
            status_counts['Processing'] += 1

    # 3. Riders Fleet Statistics
    total_riders = RiderProfile.query.count()
    online_riders = RiderProfile.query.filter(RiderProfile.is_online == True).count()
    offline_riders = total_riders - online_riders
    active_deliveries = Order.query.filter(
        Order.rider_status.in_(['ACCEPTED', 'PICKED_UP', 'IN_TRANSIT', 'ARRIVED'])
    ).count()

    riders_list = []
    for r in RiderProfile.query.order_by(RiderProfile.is_online.desc(), RiderProfile.rating.desc()).all():
        riders_list.append({
            "id": r.id,
            "name": r.name,
            "phone": r.phone,
            "vehicleType": r.vehicle_type or "Motorcycle",
            "vehiclePlate": r.vehicle_plate or "",
            "isOnline": bool(r.is_online),
            "rating": r.rating or 5.0,
            "completedTrips": r.completed_trips or 0,
            "todayEarnings": r.today_earnings or 0.0,
            "totalEarnings": r.total_earnings or 0.0
        })

    # 4. Time Series Generation for Graphs (Daily or Grouped)
    days_diff = max(1, (end_dt - start_dt).days)
    time_series = []

    if period == 'today':
        # Hourly breakdown
        hourly_orders = {h: 0 for h in range(24)}
        hourly_revenue = {h: 0.0 for h in range(24)}
        hourly_users = {h: 0 for h in range(24)}

        for o in period_orders:
            if o.created_at:
                hourly_orders[o.created_at.hour] += 1
                hourly_revenue[o.created_at.hour] += float(o.total_amount or 0.0)

        for u in new_users_query.all():
            if u.created_at:
                hourly_users[u.created_at.hour] += 1

        for h in range(24):
            time_series.append({
                "label": f"{h:02d}:00",
                "orders": hourly_orders[h],
                "revenue": round(hourly_revenue[h], 2),
                "newUsers": hourly_users[h]
            })
    else:
        # Daily breakdown
        cur = start_dt.date()
        end_date = end_dt.date()
        daily_orders = {}
        daily_revenue = {}
        daily_users = {}

        while cur <= end_date:
            d_str = cur.strftime('%Y-%m-%d')
            daily_orders[d_str] = 0
            daily_revenue[d_str] = 0.0
            daily_users[d_str] = 0
            cur += timedelta(days=1)

        for o in period_orders:
            if o.created_at:
                d_str = o.created_at.strftime('%Y-%m-%d')
                if d_str in daily_orders:
                    daily_orders[d_str] += 1
                    daily_revenue[d_str] += float(o.total_amount or 0.0)

        for u in new_users_query.all():
            if u.created_at:
                d_str = u.created_at.strftime('%Y-%m-%d')
                if d_str in daily_users:
                    daily_users[d_str] += 1

        cur = start_dt.date()
        while cur <= end_date:
            d_str = cur.strftime('%Y-%m-%d')
            time_series.append({
                "date": d_str,
                "label": cur.strftime('%b %d'),
                "orders": daily_orders.get(d_str, 0),
                "revenue": round(daily_revenue.get(d_str, 0.0), 2),
                "newUsers": daily_users.get(d_str, 0)
            })
            cur += timedelta(days=1)

    # 5. Ancillary metrics
    active_repairs = RepairTicket.query.filter(RepairTicket.stage != 'COMPLETED').count()
    low_stock_products = Product.query.filter(Product.stock <= 5).all()
    recent_orders = Order.query.order_by(Order.created_at.desc()).limit(6).all()
    top_products = Product.query.order_by(Product.sales.desc()).limit(5).all()
    branches_count = StoreBranch.query.filter(StoreBranch.is_active == True).count()
    categories_count = Category.query.count()

    payload = {
        "success": True,
        "period": period,
        "periodLabel": period_label,
        "startDate": start_dt.strftime('%Y-%m-%d'),
        "endDate": end_dt.strftime('%Y-%m-%d'),
        "metrics": {
            # User tracking
            "newUsers": new_users_count,
            "totalUsers": total_users_count,
            "userGrowthPct": user_growth_pct,
            
            # Orders tracking in specified period
            "periodOrders": period_orders_count,
            "totalOrders": total_orders_count,
            "orderGrowthPct": order_growth_pct,
            "periodRevenue": round(period_revenue, 2),
            "totalRevenue": round(float(total_revenue), 2),
            "revenueGrowthPct": revenue_growth_pct,
            "averageOrderValue": avg_order_value,

            # Rider tracking
            "totalRiders": total_riders,
            "onlineRiders": online_riders,
            "offlineRiders": offline_riders,
            "activeDeliveries": active_deliveries,

            # Operational counts
            "activeRepairs": active_repairs,
            "lowStockCount": len(low_stock_products),
            "branchesCount": branches_count,
            "categoriesCount": categories_count
        },
        "ordersByStatus": status_counts,
        "riders": riders_list,
        "timeSeries": time_series,
        "recentOrders": [o.to_dict() for o in recent_orders],
        "lowStockProducts": [p.to_dict() for p in low_stock_products],
        "topSelling": [p.to_dict() for p in top_products]
    }

    cache.set(cache_key, payload, ttl=30, tags=['stats'])
    resp = jsonify(payload)
    resp.headers['X-Reign-Cache'] = 'MISS'
    return resp, 200
