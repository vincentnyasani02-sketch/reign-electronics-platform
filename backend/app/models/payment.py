from datetime import datetime
from app import db

class PaymentTransaction(db.Model):
    __tablename__ = 'payment_transactions'

    id = db.Column(db.Integer, primary_key=True, autoincrement=True)
    transaction_code = db.Column(db.String(60), unique=True, nullable=False, index=True) # e.g. 'NLX8419JK2'
    order_id = db.Column(db.String(60), nullable=True, index=True)
    user_id = db.Column(db.String(60), nullable=True, index=True)
    amount = db.Column(db.Float, nullable=False)
    currency = db.Column(db.String(10), default='KES')
    payment_method = db.Column(db.String(50), default='M-Pesa Express') # 'M-Pesa Express', 'Cash on Delivery', 'Credit Card', 'POS'
    status = db.Column(db.String(30), default='SUCCESS', index=True) # 'PENDING', 'SUCCESS', 'FAILED', 'REVERSED'
    payer_phone = db.Column(db.String(30), nullable=True)
    payer_name = db.Column(db.String(120), nullable=True)
    checkout_request_id = db.Column(db.String(100), nullable=True)
    merchant_request_id = db.Column(db.String(100), nullable=True)
    result_code = db.Column(db.Integer, default=0)
    result_desc = db.Column(db.String(255), default='Transaction completed successfully.')
    created_at = db.Column(db.DateTime, default=datetime.utcnow, index=True)

    def to_dict(self):
        return {
            "id": self.id,
            "transactionCode": self.transaction_code,
            "orderId": self.order_id,
            "userId": self.user_id,
            "amount": self.amount,
            "currency": self.currency,
            "paymentMethod": self.payment_method,
            "status": self.status,
            "payerPhone": self.payer_phone or "",
            "payerName": self.payer_name or "",
            "resultDesc": self.result_desc,
            "createdAt": self.created_at.isoformat() if self.created_at else None
        }
