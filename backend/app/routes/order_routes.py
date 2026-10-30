import json
import random
from datetime import datetime
from flask import Blueprint, request, jsonify
from app import db
from app.models.order import Order, OrderItem
from app.models.product import Product
from app.services.cache_service import cache

order_bp = Blueprint('orders', __name__)

def generate_order_id():
    return f"REG-{random.randint(1000, 9999)}"

@order_bp.route('', methods=['GET'])
def get_orders():
    status = request.args.get('status')
    order_type = request.args.get('type')
    user_id = request.args.get('userId')
    rider_id = request.args.get('riderId')

    query = Order.query

    if status and status.lower() != 'all':
        query = query.filter(db.cast(Order.status, db.String).ilike(f"%{status}%"))
    if order_type:
        query = query.filter(db.cast(Order.order_type, db.String).ilike(f"%{order_type}%"))
    if user_id:
        query = query.filter(Order.user_id == user_id)
    if rider_id:
        query = query.filter(Order.rider_id == rider_id)

    orders = query.order_by(Order.created_at.desc()).all()
    return jsonify({
        "success": True,
        "count": len(orders),
        "orders": [o.to_dict() for o in orders]
    }), 200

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
    order_type = data.get('orderType', 'ecommerce')

    # Deduct stock if items provided with product IDs
    summary_parts = []
    if isinstance(items, list):
        for item in items:
            p_id = item.get('productId') or item.get('id')
            qty = int(item.get('quantity', 1))
            name = item.get('title') or item.get('name', 'Product')
            summary_parts.append(f"{name} ({qty}x)")

            if p_id:
                product = Product.query.filter(
                    (db.cast(Product.id, db.String) == str(p_id)) | 
                    (Product.sku == str(p_id))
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
        user_id=data.get('userId'),
        customer_name=customer_name,
        customer_email=customer_email,
        customer_phone=customer_phone,
        items_summary=items_summary,
        items_json=json.dumps(items) if isinstance(items, list) else json.dumps([]),
        total_amount=total,
        payment_method=payment_method,
        payment_status=data.get('paymentStatus', 'Paid' if 'm-pesa' in payment_method.lower() or 'card' in payment_method.lower() else 'Pending'),
        status=data.get('status', 'Processing'),
        order_type=order_type,
        pickup_location=data.get('pickupLocation') or data.get('deliveryPoint') or 'Reign Central Depot • Posta Rd Flagship',
        delivery_address=data.get('deliveryAddress') or data.get('destinationAddress') or data.get('pickupLocation') or data.get('deliveryPoint'),
        landmark_notes=data.get('landmarkNotes') or data.get('landmark') or data.get('stationHours'),
        cylinder_detail=data.get('cylinderDetail'),
        delivery_fee=float(data['deliveryFee']) if data.get('deliveryFee') is not None else float(data.get('deliveryFeePayout', 150.0 if order_type == 'ecommerce' else 200.0)),
        customer_lat=float(data.get('customerLat', -0.2472)),
        customer_lng=float(data.get('customerLng', 35.7330)),
        rider_id=data.get('riderId'),
        rider_status=data.get('riderStatus', 'INCOMING'),
        scheduled_slot=data.get('scheduledSlot', '⚡ Express Now')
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

    return jsonify({
        "success": True,
        "message": f"Order {order_id} recorded successfully",
        "order": new_order.to_dict()
    }), 201

@order_bp.route('/<order_id>/status', methods=['PUT'])
def update_order_status(order_id):
    order = Order.query.filter((Order.order_id == order_id) | (Order.id == int(order_id) if order_id.isdigit() else False)).first()
    if not order:
        return jsonify({"success": False, "error": "Order not found"}), 404

    data = request.get_json() or {}
    if 'status' in data:
        order.status = data['status']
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

@order_bp.route('/pos-checkout', methods=['POST'])
def pos_checkout():
    """Point of Sale quick checkout endpoint for physical store register"""
    data = request.get_json() or {}
    data['orderType'] = 'pos'
    data['status'] = 'Delivered'
    data['paymentStatus'] = 'Paid'
    if not data.get('customer'):
        data['customer'] = 'Walk-in Customer (POS)'
    return create_order()
