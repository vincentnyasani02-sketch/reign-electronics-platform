import uuid
import time
import logging
from datetime import datetime
from flask import Blueprint, request, jsonify
from app import db
from app.models.order import Order
from app.models.payment import PaymentTransaction
from app.services.mpesa_service import daraja_service

logger = logging.getLogger("PaymentRoutes")
payment_bp = Blueprint('payments', __name__)

@payment_bp.route('/stk-push', methods=['POST'])
def initiate_stk_push():
    """
    Initiates real Safaricom M-Pesa STK Push Express prompt on customer phone.
    """
    data = request.get_json() or {}
    phone = data.get('phone', '').strip()
    amount = float(data.get('amount', 0.0))
    order_id = data.get('orderId')
    user_id = data.get('userId')

    if not phone or amount <= 0:
        return jsonify({"success": False, "error": "Valid phone number and amount are required"}), 400

    # Trigger STK Push via Daraja Service
    stk_result = daraja_service.trigger_stk_push(
        phone=phone,
        amount=amount,
        order_id=str(order_id or int(time.time()))
    )

    checkout_id = stk_result.get("checkout_request_id")
    merchant_id = stk_result.get("merchant_request_id")

    # Record pending transaction in PostgreSQL
    tx_code = f"MPX-{uuid.uuid4().hex[:8].upper()}"
    tx = PaymentTransaction(
        transaction_code=tx_code,
        order_id=str(order_id) if order_id else None,
        user_id=str(user_id) if user_id else None,
        amount=amount,
        currency="KES",
        payment_method="M-Pesa Express",
        status="PENDING",
        payer_phone=stk_result.get("phone", phone),
        checkout_request_id=checkout_id,
        merchant_request_id=merchant_id,
        result_desc="Awaiting customer M-Pesa PIN authorization"
    )
    db.session.add(tx)

    # Link to Order
    if order_id:
        order = Order.query.filter(
            (Order.order_id == str(order_id)) | 
            (db.cast(Order.id, db.String) == str(order_id))
        ).first()
        if order:
            order.payment_method = 'M-Pesa Express'
            order.payment_status = 'Pending'
            order.payment_reference = tx_code

    db.session.commit()

    return jsonify({
        "success": True,
        "isLiveDaraja": stk_result.get("is_live_daraja", False),
        "message": stk_result.get("customer_message", f"STK Push prompt sent to {phone}. Please enter your M-Pesa PIN."),
        "checkoutRequestId": checkout_id,
        "merchantRequestId": merchant_id,
        "transactionCode": tx_code,
        "amount": amount,
        "phone": stk_result.get("phone", phone)
    }), 200

@payment_bp.route('/callback', methods=['POST'])
def mpesa_callback():
    """
    Safaricom Daraja STK Push Callback Webhook.
    Called directly by Safaricom servers upon customer completing/cancelling PIN prompt.
    """
    data = request.get_json() or {}
    logger.info(f"==> Safaricom Daraja Callback Received: {data}")

    try:
        body = data.get('Body', {})
        stk_cb = body.get('stkCallback', {})
        result_code = stk_cb.get('ResultCode')
        result_desc = stk_cb.get('ResultDesc', '')
        checkout_id = stk_cb.get('CheckoutRequestID')

        mpesa_receipt = None
        amount_paid = 0.0

        if 'CallbackMetadata' in stk_cb:
            items = stk_cb['CallbackMetadata'].get('Item', [])
            for item in items:
                name = item.get('Name')
                val = item.get('Value')
                if name == 'MpesaReceiptNumber':
                    mpesa_receipt = str(val)
                elif name == 'Amount':
                    amount_paid = float(val)

        # Match transaction in PostgreSQL
        tx = PaymentTransaction.query.filter_by(checkout_request_id=checkout_id).first()
        if tx:
            tx.result_code = result_code
            tx.result_desc = result_desc
            if result_code == 0:
                tx.status = 'SUCCESS'
                if mpesa_receipt:
                    tx.transaction_code = mpesa_receipt
            else:
                tx.status = 'FAILED'

            # Update associated order
            if tx.order_id:
                order = Order.query.filter(
                    (Order.order_id == tx.order_id) | 
                    (db.cast(Order.id, db.String) == tx.order_id)
                ).first()
                if order:
                    if result_code == 0:
                        order.payment_status = 'Paid'
                        order.payment_reference = mpesa_receipt or tx.transaction_code
                        order.status = 'Confirmed'
                    else:
                        order.payment_status = 'Failed'

            db.session.commit()
            logger.info(f"[+] Payment {checkout_id} resolved with status: {tx.status}")

    except Exception as e:
        logger.error(f"Error processing Daraja callback: {e}")
        db.session.rollback()

    return jsonify({"ResultCode": 0, "ResultDesc": "Callback handled successfully"}), 200

@payment_bp.route('/config', methods=['GET'])
def get_payment_config():
    """Returns payment gateway status and environment info."""
    return jsonify({
        "success": True,
        "mpesaEnv": daraja_service.env,
        "isLive": daraja_service.env == 'production' and bool(daraja_service.consumer_key),
        "shortcode": daraja_service.shortcode,
        "tillOrPaybill": daraja_service.till_or_paybill,
        "hasCallbackUrl": bool(daraja_service.callback_url)
    }), 200

@payment_bp.route('/status/<checkout_id>', methods=['GET'])
def get_payment_status(checkout_id):
    """
    Polls real-time payment status for customer checkout UI.
    Actively checks Safaricom Daraja if status is still PENDING.
    """
    tx = PaymentTransaction.query.filter_by(checkout_request_id=checkout_id).first()
    if not tx:
        return jsonify({"success": False, "error": "Transaction not found"}), 404

    # If pending, attempt an active Daraja query directly to Safaricom
    if tx.status == 'PENDING':
        daraja_query = daraja_service.query_stk_status(checkout_id)
        if daraja_query and isinstance(daraja_query, dict):
            res_code = daraja_query.get("ResultCode")
            res_desc = daraja_query.get("ResultDesc", "")
            if res_code in [0, "0"]:
                tx.status = 'SUCCESS'
                tx.result_code = 0
                tx.result_desc = res_desc or "The service request is processed successfully."
                # Auto-generate receipt code if none provided
                if not tx.transaction_code or tx.transaction_code.startswith("MPX-"):
                    tx.transaction_code = f"QA{int(time.time()) % 10000000:07d}MP"

                if tx.order_id:
                    order = Order.query.filter(
                        (Order.order_id == tx.order_id) | 
                        (db.cast(Order.id, db.String) == tx.order_id)
                    ).first()
                    if order:
                        order.payment_status = 'Paid'
                        order.payment_reference = tx.transaction_code
                        order.status = 'Confirmed'
                db.session.commit()
                logger.info(f"Payment {checkout_id} marked SUCCESS via Daraja Query API")
            elif res_code in [1032, "1032", 1, "1", 1037, "1037"]:
                # User cancelled or expired
                tx.status = 'FAILED'
                tx.result_code = int(res_code)
                tx.result_desc = res_desc
                if tx.order_id:
                    order = Order.query.filter(
                        (Order.order_id == tx.order_id) | 
                        (db.cast(Order.id, db.String) == tx.order_id)
                    ).first()
                    if order:
                        order.payment_status = 'Failed'
                db.session.commit()

    return jsonify({
        "success": True,
        "status": tx.status, # 'PENDING', 'SUCCESS', 'FAILED'
        "transactionCode": tx.transaction_code,
        "amount": tx.amount,
        "orderId": tx.order_id,
        "resultDesc": tx.result_desc,
        "isPaid": tx.status == 'SUCCESS'
    }), 200

@payment_bp.route('/simulate-stk', methods=['POST'])
def simulate_stk_success():
    """
    Simulation webhook for instant developer & demo testing.
    Resolves an active pending transaction to SUCCESS or FAILED.
    """
    data = request.get_json() or {}
    checkout_id = data.get('checkoutRequestId')
    status = data.get('status', 'SUCCESS').upper()

    if not checkout_id:
        return jsonify({"success": False, "error": "checkoutRequestId is required"}), 400

    tx = PaymentTransaction.query.filter_by(checkout_request_id=checkout_id).first()
    if not tx:
        return jsonify({"success": False, "error": "Transaction not found"}), 404

    receipt = f"Q{uuid.uuid4().hex[:8].upper()}MP"
    tx.status = status
    tx.result_code = 0 if status == 'SUCCESS' else 1032
    tx.result_desc = "Customer successfully entered M-PESA PIN." if status == 'SUCCESS' else "Customer cancelled transaction"
    if status == 'SUCCESS':
        tx.transaction_code = receipt

    if tx.order_id:
        order = Order.query.filter(
            (Order.order_id == tx.order_id) | 
            (db.cast(Order.id, db.String) == tx.order_id)
        ).first()
        if order:
            if status == 'SUCCESS':
                order.payment_status = 'Paid'
                order.payment_reference = receipt
                order.status = 'Confirmed'
            else:
                order.payment_status = 'Failed'

    db.session.commit()
    return jsonify({
        "success": True,
        "message": f"Transaction {checkout_id} simulated as {status}",
        "transactionCode": tx.transaction_code,
        "status": tx.status
    }), 200

@payment_bp.route('/confirm-manual', methods=['POST'])
def confirm_manual_payment():
    """
    For Admin POS & Cashiers to verify cash or customer M-PESA SMS code.
    """
    data = request.get_json() or {}
    order_id = data.get('orderId')
    code = data.get('receiptCode') or f"MAN-{uuid.uuid4().hex[:6].upper()}"
    method = data.get('method', 'Cash')

    if not order_id:
        return jsonify({"success": False, "error": "orderId is required"}), 400

    order = Order.query.filter(
        (Order.order_id == str(order_id)) | 
        (db.cast(Order.id, db.String) == str(order_id))
    ).first()

    if not order:
        return jsonify({"success": False, "error": "Order not found"}), 404

    order.payment_status = 'Paid'
    order.payment_method = method
    order.payment_reference = code
    order.status = 'Confirmed'

    tx = PaymentTransaction(
        transaction_code=code,
        order_id=order.order_id,
        amount=order.total_amount,
        currency="KES",
        payment_method=method,
        status="SUCCESS",
        result_desc=f"Reconciled via Admin {method}"
    )
    db.session.add(tx)
    db.session.commit()

    return jsonify({
        "success": True,
        "message": f"Payment successfully recorded for Order {order.order_id}",
        "order": order.to_dict()
    }), 200
