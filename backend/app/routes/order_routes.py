import json
import random
from datetime import datetime
from flask import Blueprint, request, jsonify
from app import db
from app.models.order import Order, OrderItem
from app.models.product import Product
from app.models.user import User
from app.models.app_config import AppConfig
from app.services.cache_service import cache
from app.services.email_service import (
    send_admin_new_order_alert,
    send_customer_order_receipt,
    send_customer_delivery_arrival
)

order_bp = Blueprint('orders', __name__)

def generate_order_id():
    return f"REG-{random.randint(1000, 9999)}"

@order_bp.route('', methods=['GET'])
def get_orders():
    status = request.args.get('status')
    order_type = request.args.get('type')
    user_id = request.args.get('userId')
    email = request.args.get('email')
    rider_id = request.args.get('riderId')

    query = Order.query

    if status and status.lower() != 'all':
        query = query.filter(db.cast(Order.status, db.String).ilike(f"%{status}%"))
    if order_type:
        query = query.filter(db.cast(Order.order_type, db.String).ilike(f"%{order_type}%"))
    if user_id and email:
        clean_email = email.strip().lower()
        query = query.filter(
            (Order.user_id == user_id) | 
            (db.func.lower(Order.customer_email) == clean_email)
        )
    elif user_id:
        query = query.filter((Order.user_id == user_id) | (db.func.lower(Order.customer_email) == user_id.strip().lower()))
    elif email:
        clean_email = email.strip().lower()
        query = query.filter(db.func.lower(Order.customer_email) == clean_email)
    if rider_id:
        query = query.filter(Order.rider_id == rider_id)

    orders = query.order_by(Order.created_at.desc()).all()
    return jsonify({
        "success": True,
        "count": len(orders),
        "orders": [o.to_dict() for o in orders]
    }), 200

@order_bp.route('/pos-summary', methods=['GET'])
def get_pos_summary():
    """
    Returns real-time POS shift register statistics:
    Cash, M-Pesa, Split, Card totals, discounts given, and transaction count.
    """
    start_date_str = request.args.get('startDate') or request.args.get('date')
    if start_date_str:
        try:
            start_dt = datetime.strptime(start_date_str.strip(), '%Y-%m-%d')
        except Exception:
            start_dt = datetime.utcnow().replace(hour=0, minute=0, second=0, microsecond=0)
    else:
        now = datetime.utcnow()
        start_dt = datetime(now.year, now.month, now.day, 0, 0, 0)

    pos_orders = Order.query.filter(
        (Order.order_type == 'pos') &
        (Order.created_at >= start_dt)
    ).all()

    cash_total = 0.0
    mpesa_total = 0.0
    card_total = 0.0
    split_total = 0.0
    total_sales = 0.0
    total_discounts = 0.0

    for o in pos_orders:
        amt = float(o.total_amount or 0.0)
        disc = float(o.discount_amount or 0.0)
        total_sales += amt
        total_discounts += disc
        pm = (o.payment_method or '').upper()

        if 'SPLIT' in pm:
            split_total += amt
            ref = o.payment_reference or ""
            if "Cash KSh" in ref and "M-Pesa KSh" in ref:
                try:
                    import re
                    m_cash = re.search(r'Cash KSh ([\d,]+)', ref)
                    m_mpesa = re.search(r'M-Pesa KSh ([\d,]+)', ref)
                    if m_cash: cash_total += float(m_cash.group(1).replace(',', ''))
                    if m_mpesa: mpesa_total += float(m_mpesa.group(1).replace(',', ''))
                except Exception:
                    cash_total += amt / 2
                    mpesa_total += amt / 2
            else:
                cash_total += amt / 2
                mpesa_total += amt / 2
        elif 'CASH' in pm:
            cash_total += amt
        elif 'M-PESA' in pm or 'MPESA' in pm:
            mpesa_total += amt
        elif 'CARD' in pm:
            card_total += amt
        else:
            cash_total += amt

    return jsonify({
        "success": True,
        "date": start_dt.strftime('%Y-%m-%d'),
        "stationId": "Station #01",
        "totalOrders": len(pos_orders),
        "totalSales": round(total_sales, 2),
        "totalDiscounts": round(total_discounts, 2),
        "tenderBreakdown": {
            "cash": round(cash_total, 2),
            "mpesa": round(mpesa_total, 2),
            "card": round(card_total, 2),
            "split": round(split_total, 2)
        },
        "recentSales": [o.to_dict() for o in pos_orders[-10:]]
    }), 200

@order_bp.route('/pos-checkout', methods=['POST'])
def pos_checkout():
    """Point of Sale quick checkout endpoint for physical store register"""
    data = request.get_json() or {}
    data['orderType'] = 'pos'
    data['status'] = 'Delivered'
    data['paymentStatus'] = 'Paid'
    if not data.get('customer') and not data.get('customerName'):
        data['customer'] = 'Walk-in Customer (POS)'
    return create_order()

@order_bp.route('/<order_id>', methods=['GET'])
def get_order(order_id):
    order = Order.query.filter((Order.order_id == order_id) | (Order.id == int(order_id) if order_id.isdigit() else False)).first()
    if not order:
        return jsonify({"success": False, "error": "Order not found"}), 404
    return jsonify({"success": True, "order": order.to_dict()}), 200

@order_bp.route('', methods=['POST'])
def create_order():
    data = request.get_json() or {}
    items = data.get('items', [])
    total = float(data.get('total', data.get('orderAmount', 0.0)))
    customer_name = data.get('customer', data.get('customerName', 'Valued Customer'))
    customer_email = data.get('email', data.get('customerEmail'))
    customer_phone = data.get('phone', data.get('customerPhone'))
    payment_method = data.get('payment', data.get('paymentMethod', data.get('paymentMode', 'M-Pesa Express')))
    order_type = str(data.get('orderType', 'ecommerce')).lower()

    # General Ticket Discount (Percentage or Flat KSh from POS or promo code)
    ticket_discount = float(data.get('discount') or data.get('discountAmount') or data.get('ticketDiscount') or 0.0)

    # Loyalty points processing & administrative validation
    points_used = int(data.get('pointsUsed') or data.get('loyaltyPointsUsed') or data.get('pointsRedeemed') or data.get('loyaltyRedeemed') or 0)
    loyalty_discount = 0.0

    # Retrieve store config
    try:
        app_cfg = AppConfig.get_or_create()
        loyalty_cfg = app_cfg.to_dict().get('loyalty', {})
        loyalty_enabled = loyalty_cfg.get('enabled', True)
        redemption_rate = float(loyalty_cfg.get('redemptionRate', 1.0))
    except Exception:
        loyalty_enabled = True
        redemption_rate = 1.0

    # User lookup: By User ID, Email, OR Phone number (essential for POS counter sales)
    user = None
    user_id_param = data.get('userId')
    if user_id_param:
        user = User.query.filter(
            (db.cast(User.id, db.String) == str(user_id_param)) |
            (User.email == str(user_id_param))
        ).first()
    if not user and customer_email:
        user = User.query.filter(db.func.lower(User.email) == customer_email.strip().lower()).first()
    if not user and customer_phone:
        clean_phone = customer_phone.replace(' ', '').replace('-', '').replace('+', '')
        raw_digits = clean_phone[-9:] if len(clean_phone) >= 9 else clean_phone
        user = User.query.filter(
            (User.phone == customer_phone) |
            (User.phone.like(f"%{raw_digits}%"))
        ).first()

    if points_used > 0:
        if not loyalty_enabled:
            return jsonify({
                "success": False,
                "error": "Customer loyalty points redemption is currently disabled by store administration."
            }), 400

        if not user:
            # For POS walk-in, if user not found, accept loyalty redeemed if authorized by cashier
            loyalty_discount = min(float(points_used) * redemption_rate, total)
        else:
            user_balance = int(user.loyalty_points or 0)
            actual_points = min(points_used, user_balance)
            loyalty_discount = float(actual_points) * redemption_rate
            user.loyalty_points = max(0, user_balance - actual_points)

    # Total combined discount applied
    total_discount_amount = round(ticket_discount + loyalty_discount, 2)

    # Award 5% back in loyalty points on order (min 10 points)
    earned_points = max(10, int(total * 0.05))
    if user:
        user.loyalty_points = (user.loyalty_points or 0) + earned_points
        user.total_orders = (user.total_orders or 0) + 1

    # Payment Reference & Split Tender Handling
    payment_ref = data.get('paymentReference') or data.get('mpesaReceiptNumber') or data.get('ref') or ""
    split_info = data.get('splitInfo')
    if payment_method.upper() == 'SPLIT' and isinstance(split_info, dict):
        cash_val = float(split_info.get('cash', 0.0))
        mpesa_val = float(split_info.get('mpesa', 0.0))
        code_val = split_info.get('ref') or payment_ref
        payment_ref = f"Split: Cash KSh {cash_val:,.0f} + M-Pesa KSh {mpesa_val:,.0f}" + (f" (Ref: {code_val})" if code_val else "")

    # POS vs E-Commerce delivery defaults
    if order_type == 'pos':
        default_delivery_fee = 0.0
        default_status = 'DELIVERED'
        default_payment_status = 'PAID'
        default_delivery_addr = 'In-Store POS Counter'
        default_scheduled = '⚡ Over the Counter'
    else:
        default_delivery_fee = 150.0 if order_type == 'ecommerce' else 200.0
        default_status = 'Processing'
        default_payment_status = 'Paid' if 'm-pesa' in payment_method.lower() or 'card' in payment_method.lower() else 'Pending'
        default_delivery_addr = 'Reign Central Depot • Posta Rd Flagship'
        default_scheduled = '⚡ Express Now'

    delivery_fee = float(data['deliveryFee']) if data.get('deliveryFee') is not None else default_delivery_fee
    final_status = data.get('status', default_status)
    final_payment_status = data.get('paymentStatus', default_payment_status)

    # Deduct stock if items provided with product IDs or SKUs
    summary_parts = []
    if isinstance(items, list):
        for item in items:
            p_id = item.get('productId') or item.get('id')
            p_sku = item.get('sku')
            qty = int(item.get('quantity', 1))
            name = item.get('title') or item.get('name', 'Product')
            summary_parts.append(f"{name} ({qty}x)")

            # Ignore custom on-the-fly line items (e.g. CUSTOM-1234)
            if p_id and not str(p_id).startswith('CUSTOM-'):
                product = Product.query.filter(
                    (db.cast(Product.id, db.String) == str(p_id)) | 
                    (Product.sku == str(p_id)) |
                    ((Product.sku == str(p_sku)) if p_sku else False)
                ).first()
                if product:
                    product.stock = max(0, product.stock - qty)
                    product.sales += qty
                    product.update_stock_status()

    items_summary = data.get('itemsSummary') or (", ".join(summary_parts) if summary_parts else (data.get('cylinderDetail') or "Assorted Goods"))

    order_id = data.get('orderId') or generate_order_id()
    # Check uniqueness
    while Order.query.filter_by(order_id=order_id).first():
        order_id = generate_order_id()

    new_order = Order(
        order_id=order_id,
        user_id=str(user.id) if user else data.get('userId'),
        customer_name=customer_name,
        customer_email=customer_email or (user.email if user else None),
        customer_phone=customer_phone or (user.phone if user else None),
        items_summary=items_summary,
        items_json=json.dumps(items) if isinstance(items, list) else json.dumps([]),
        subtotal_amount=float(data.get('subtotal', max(0.0, total - delivery_fee))),
        discount_amount=total_discount_amount,
        total_amount=total,
        payment_method=payment_method,
        payment_status=final_payment_status,
        payment_reference=payment_ref,
        status=final_status,
        order_type=order_type,
        pickup_location=data.get('pickupLocation') or data.get('deliveryPoint') or 'Reign Central Depot • Posta Rd Flagship',
        delivery_address=data.get('deliveryAddress') or data.get('destinationAddress') or default_delivery_addr,
        landmark_notes=data.get('landmarkNotes') or data.get('landmark') or data.get('stationHours'),
        cylinder_detail=data.get('cylinderDetail'),
        delivery_fee=delivery_fee,
        customer_lat=float(data.get('customerLat', -0.2472)),
        customer_lng=float(data.get('customerLng', 35.7330)),
        rider_id=data.get('riderId'),
        rider_status=data.get('riderStatus', 'DELIVERED' if order_type == 'pos' else 'INCOMING'),
        scheduled_slot=data.get('scheduledSlot', default_scheduled)
    )

    db.session.add(new_order)
    db.session.flush()

    # Create normalized OrderItem records
    if isinstance(items, list):
        for item in items:
            p_id = item.get('productId') or item.get('id')
            qty = int(item.get('quantity', 1))
            name = item.get('title') or item.get('name', 'Product')
            price = float(item.get('price', 0.0))
            subtotal = float(item.get('subtotal', price * qty))
            image = item.get('image') or item.get('imageUrl')

            order_item = OrderItem(
                order_id=str(new_order.id),
                product_id=str(p_id) if p_id else None,
                product_title=name,
                sku=item.get('sku'),
                unit_price=price,
                quantity=qty,
                subtotal=subtotal,
                image=image
            )
            db.session.add(order_item)

    db.session.commit()
    cache.invalidate_tags('products', 'stats')

    # Real-Time System Notifications: Admin alert & Customer purchase receipt
    try:
        send_admin_new_order_alert(new_order, async_send=True)
        send_customer_order_receipt(new_order, async_send=True)
    except Exception as notif_err:
        print(f"[REIGN-ORDER-NOTIF-ERROR] {notif_err}")

    return jsonify({
        "success": True,
        "orderId": order_id,
        "id": order_id,
        "message": f"Order {order_id} recorded successfully",
        "order": new_order.to_dict(),
        "loyalty": {
            "pointsUsed": points_used,
            "discountApplied": loyalty_discount,
            "pointsEarned": earned_points,
            "newBalance": user.loyalty_points if user else (data.get('loyaltyPoints') or 0)
        }
    }), 201

@order_bp.route('/<order_id>/status', methods=['PUT'])
def update_order_status(order_id):
    order = Order.query.filter((Order.order_id == order_id) | (Order.id == int(order_id) if order_id.isdigit() else False)).first()
    if not order:
        return jsonify({"success": False, "error": "Order not found"}), 404

    data = request.get_json() or {}
    prev_status = str(order.status or '')
    if 'status' in data:
        order.status = data['status']
        if str(data['status']).upper() == 'DELIVERED' and prev_status.upper() != 'DELIVERED':
            try:
                send_customer_delivery_arrival(order, async_send=True)
            except Exception as arr_err:
                print(f"[REIGN-DELIVERY-NOTIF-ERROR] {arr_err}")
    if 'paymentStatus' in data:
        order.payment_status = data['paymentStatus']
    if 'riderStatus' in data:
        order.rider_status = data['riderStatus']
    if 'riderId' in data:
        order.rider_id = data['riderId']
    if 'riderFee' in data or 'deliveryFeePayout' in data:
        order.rider_fee = float(data.get('riderFee') or data.get('deliveryFeePayout') or 150.0)
    if 'returnEmptyCylinder' in data:
        order.return_empty_cylinder = bool(data['returnEmptyCylinder'])
    if 'collectCash' in data:
        order.collect_cash = bool(data['collectCash'])
    if 'cashAmountToCollect' in data:
        order.cash_amount_to_collect = float(data['cashAmountToCollect'])
    if 'proofOfDeliveryUri' in data:
        order.proof_of_delivery_uri = data['proofOfDeliveryUri']

    db.session.commit()
    cache.invalidate_tag('stats')
    return jsonify({"success": True, "message": "Order status updated", "order": order.to_dict()}), 200
