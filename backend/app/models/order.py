import json
import uuid
from datetime import datetime
from app import db

class Order(db.Model):
    __tablename__ = 'orders'

    id = db.Column(db.String(60), primary_key=True, default=lambda: str(uuid.uuid4()))
    order_id = db.Column(db.String(50), unique=True, nullable=False, index=True) # e.g. 'REG-8924'
    user_id = db.Column(db.String(50), nullable=True)
    customer_name = db.Column(db.String(120), nullable=False)
    customer_email = db.Column(db.String(120), nullable=True)
    customer_phone = db.Column(db.String(30), nullable=True)
    items_summary = db.Column(db.String(255), nullable=True)
    items_json = db.Column(db.Text, default='[]')
    
    # Financial breakdown
    subtotal_amount = db.Column(db.Float, default=0.0)
    delivery_fee = db.Column(db.Float, default=200.0)
    discount_amount = db.Column(db.Float, default=0.0)
    tax_amount = db.Column(db.Float, default=0.0)
    total_amount = db.Column(db.Float, nullable=False, default=0.0)
    
    # Payment status
    payment_method = db.Column(db.String(50), default='M-Pesa Express')
    payment_status = db.Column(db.String(30), default='Pending', index=True) # 'Pending', 'Paid', 'Failed'
    payment_reference = db.Column(db.String(100), nullable=True)
    
    # Order status
    status = db.Column(db.String(50), default='Processing', index=True) # 'Processing', 'Paid', 'Shipped', 'Delivered', 'Cancelled'
    order_type = db.Column(db.String(30), default='ecommerce', index=True) # 'ecommerce', 'pos', 'lpg_delivery'
    
    # Specific fields for LPG Gas / Rider Dispatch integration
    pickup_location = db.Column(db.String(255), default='Reign Central Depot • Posta Rd Flagship')
    delivery_address = db.Column(db.String(255), nullable=True)
    landmark_notes = db.Column(db.String(255), nullable=True)
    cylinder_detail = db.Column(db.String(100), nullable=True)
    customer_lat = db.Column(db.Float, default=-0.2472)
    customer_lng = db.Column(db.Float, default=35.7330)
    rider_id = db.Column(db.String(50), nullable=True, index=True)
    rider_status = db.Column(db.String(30), default='INCOMING', index=True) # 'INCOMING', 'ACCEPTED', 'PICKED_UP', 'ARRIVED', 'DELIVERED'
    rider_fee = db.Column(db.Float, default=150.0)
    return_empty_cylinder = db.Column(db.Boolean, default=False)
    collect_cash = db.Column(db.Boolean, default=False)
    cash_amount_to_collect = db.Column(db.Float, default=0.0)
    scheduled_slot = db.Column(db.String(50), default='⚡ Express Now')
    proof_of_delivery_uri = db.Column(db.Text, nullable=True)

    created_at = db.Column(db.DateTime, default=datetime.utcnow, index=True)
    updated_at = db.Column(db.DateTime, default=datetime.utcnow, onupdate=datetime.utcnow)

    # Normalized relational items
    @property
    def items(self):
        try:
            return OrderItem.query.filter(
                (db.cast(OrderItem.order_id, db.String) == str(self.id)) | 
                (db.cast(OrderItem.order_id, db.String) == str(self.order_id))
            ).all()
        except Exception:
            return []

    @property
    def transactions(self):
        try:
            from app.models.payment import PaymentTransaction
            return PaymentTransaction.query.filter(
                (db.cast(PaymentTransaction.order_id, db.String) == str(self.id)) | 
                (db.cast(PaymentTransaction.order_id, db.String) == str(self.order_id))
            ).all()
        except Exception:
            return []

    def to_dict(self):
        try:
            items_list = json.loads(self.items_json) if self.items_json else []
        except Exception:
            items_list = []

        # If normalized items exist, combine with high fidelity
        if self.items:
            items_list = [item.to_dict() for item in self.items]

        formatted_date = self.created_at.strftime('%b %d, %Y - %H:%M') if self.created_at else ''

        return {
            "id": self.order_id,
            "orderId": self.order_id,
            "numericId": self.id,
            "userId": self.user_id,
            "customer": self.customer_name,
            "customerName": self.customer_name,
            "email": self.customer_email or "",
            "phone": self.customer_phone or "",
            "customerPhone": self.customer_phone or "",
            "items": self.items_summary or "",
            "itemsDetail": items_list,
            "total": self.total_amount,
            "orderAmount": self.total_amount,
            "subtotal": self.subtotal_amount or (self.total_amount - self.delivery_fee),
            "deliveryFee": self.delivery_fee,
            "discount": self.discount_amount or 0.0,
            "discountAmount": self.discount_amount or 0.0,
            "date": formatted_date,
            "createdAt": self.created_at.isoformat() if self.created_at else None,
            "payment": self.payment_method,
            "paymentMethod": self.payment_method,
            "paymentStatus": self.payment_status,
            "paymentReference": self.payment_reference or "",
            "status": self.status,
            "orderType": self.order_type,
            "type": self.order_type,
            "deliveryAddress": self.delivery_address or "Reign Flagship Counter",
            "destinationAddress": self.delivery_address or "Reign Flagship Counter",
            "pickupLocation": self.pickup_location,
            "landmark": self.landmark_notes or "",
            "cylinderDetail": self.cylinder_detail or "",
            "scheduledSlot": self.scheduled_slot,
            "customerLat": self.customer_lat,
            "customerLng": self.customer_lng,
            "riderId": self.rider_id or "",
            "riderStatus": self.rider_status,
            "riderFee": float(self.rider_fee) if self.rider_fee is not None else 150.0,
            "deliveryFeePayout": float(self.rider_fee) if self.rider_fee is not None else 150.0,
            "returnEmptyCylinder": bool(self.return_empty_cylinder),
            "collectCash": bool(self.collect_cash),
            "cashAmountToCollect": float(self.cash_amount_to_collect or 0.0),
            "proofOfDeliveryUri": self.proof_of_delivery_uri or ""
        }


class OrderItem(db.Model):
    __tablename__ = 'order_items'
    id = db.Column(db.String(60), primary_key=True, default=lambda: str(uuid.uuid4()))
    order_id = db.Column(db.String(60), nullable=False, index=True)
    product_id = db.Column(db.String(60), nullable=True, index=True)
    product_title = db.Column(db.String(255), nullable=False)
    sku = db.Column(db.String(50), nullable=True)
    unit_price = db.Column(db.Float, nullable=False, default=0.0)
    quantity = db.Column(db.Integer, nullable=False, default=1)
    subtotal = db.Column(db.Float, nullable=False, default=0.0)
    image = db.Column(db.Text, nullable=True)

    def to_dict(self):
        return {
            "id": self.id,
            "orderId": self.order_id,
            "productId": self.product_id,
            "title": self.product_title,
            "productTitle": self.product_title,
            "sku": self.sku or "",
            "price": self.unit_price,
            "unitPrice": self.unit_price,
            "quantity": self.quantity,
            "subtotal": self.subtotal,
            "image": self.image or ""
        }
