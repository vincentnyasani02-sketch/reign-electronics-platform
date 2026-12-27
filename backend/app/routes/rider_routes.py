import uuid
import random
from flask import Blueprint, request, jsonify
from app import db
from app.models.rider import RiderProfile
from app.models.user import User
from app.models.order import Order
from app.services.email_service import send_rider_assignment_alert, send_customer_delivery_arrival

rider_bp = Blueprint('rider', __name__)

@rider_bp.route('/register', methods=['POST'])
def register_rider():
    data = request.get_json(silent=True) or {}
    name = data.get('name', '').strip()
    phone = data.get('phone', '').strip()
    password = data.get('password', '').strip()
    vehicle_plate = data.get('vehiclePlate', '').strip() or 'KMDF 000X'
    vehicle_type = data.get('vehicleType', 'Motorcycle').strip()
    national_id = data.get('nationalId', '').strip()
    depot_base = data.get('depotBase', 'Molo Central Depot').strip()
    email = data.get('email', '').strip()

    if not name or not phone:
        return jsonify({"success": False, "error": "Rider full name and phone number are required"}), 400

    if not password:
        password = "password123"

    # Normalize phone: +254...
    clean_digits = "".join(filter(str.isdigit, phone))
    if clean_digits.startswith('0') and len(clean_digits) == 10:
        phone = '+254' + clean_digits[1:]
    elif clean_digits.startswith('254') and len(clean_digits) == 12:
        phone = '+' + clean_digits

    # Check if rider already exists with this phone
    existing_rider = RiderProfile.query.filter_by(phone=phone).first()
    if existing_rider:
        return jsonify({
            "success": True,
            "message": "Welcome back! Rider profile already registered.",
            "rider": existing_rider.to_dict()
        }), 200

    # Auto-generate email if empty
    if not email:
        clean_name = "".join(filter(str.isalnum, name.lower()))
        email = f"{clean_name}_{random.randint(100, 999)}@reignrider.com"

    # Generate unique Rider ID like RDR-802, RDR-803
    count = RiderProfile.query.count()
    rider_id = f"RDR-{800 + count + 1}"
    while RiderProfile.query.filter_by(id=rider_id).first():
        rider_id = f"RDR-{random.randint(810, 999)}"

    # Create User account if not exists
    user = User.query.filter((User.email == email) | (User.phone == phone)).first()
    if not user:
        user = User(
            id=uuid.uuid4(),
            name=name,
            email=email,
            phone=phone,
            role='rider'
        )
        user.set_password(password)
        db.session.add(user)
        db.session.flush()

    new_rider = RiderProfile(
        id=rider_id,
        user_id=str(user.id),
        name=name,
        phone=phone,
        vehicle_type=vehicle_type,
        vehicle_plate=vehicle_plate,
        national_id=national_id,
        depot_base=depot_base,
        rating=5.0,
        completed_trips=0,
        today_earnings=0.0,
        total_earnings=0.0,
        is_online=True
    )
    db.session.add(new_rider)
    db.session.commit()

    return jsonify({
        "success": True,
        "message": f"Welcome aboard, {name}! Your Reign Rider ID is {rider_id}",
        "rider": new_rider.to_dict()
    }), 201


@rider_bp.route('/login', methods=['POST'])
def login_rider():
    data = request.get_json(silent=True) or {}
    identifier = data.get('identifier', '').strip()
    password = data.get('password', '').strip()

    if not identifier:
        return jsonify({"success": False, "error": "Phone number, Rider ID, or email is required"}), 400

    # Normalize possible phone formats
    clean_digits = "".join(filter(str.isdigit, identifier))
    phone_variants = [identifier]
    if clean_digits.startswith('0') and len(clean_digits) == 10:
        phone_variants.extend(['+254' + clean_digits[1:], clean_digits[1:]])
    elif clean_digits.startswith('254') and len(clean_digits) == 12:
        phone_variants.extend(['+' + clean_digits, '0' + clean_digits[3:], clean_digits[3:]])
    elif len(clean_digits) == 9:
        phone_variants.extend(['+254' + clean_digits, '0' + clean_digits])

    # Look up by ID, phone, or name
    rider_filters = [
        RiderProfile.id.ilike(identifier),
        RiderProfile.name.ilike(f"%{identifier}%")
    ]
    for pv in phone_variants:
        rider_filters.append(RiderProfile.phone.ilike(f"%{pv}%"))

    rider = RiderProfile.query.filter(db.or_(*rider_filters)).first()

    if not rider:
        # Check user table
        user_filters = [User.email.ilike(identifier)]
        for pv in phone_variants:
            user_filters.append(User.phone.ilike(f"%{pv}%"))
        user = User.query.filter(db.or_(*user_filters)).first()
        if user:
            rider = RiderProfile.query.filter_by(user_id=str(user.id)).first()

    if not rider:
        # If demo rider requested, create or return RDR-801
        if identifier.upper() in ['RDR-801', 'SAMSON']:
            rider = RiderProfile.query.filter_by(id='RDR-801').first()
            if not rider:
                rider = RiderProfile(
                    id='RDR-801',
                    name="Samson Kimani",
                    phone="+254 712 900 800",
                    vehicle_plate="KMDF 492X (Honda Ace 125)",
                    rating=4.9,
                    completed_trips=142,
                    today_earnings=3400.0,
                    is_online=True
                )
                db.session.add(rider)
                db.session.commit()
            return jsonify({"success": True, "rider": rider.to_dict()}), 200

        return jsonify({"success": False, "error": "Rider account not found. Please create an account."}), 404

    # If user account is linked and password is provided, check password
    if rider.user_id and password:
        user = None
        try:
            val_uuid = uuid.UUID(str(rider.user_id))
            user = User.query.get(val_uuid)
        except (ValueError, AttributeError, TypeError):
            user = None

        if user and not user.check_password(password):
            return jsonify({"success": False, "error": "Incorrect password or security PIN"}), 401

    # Mark rider online on active login
    rider.is_online = True
    db.session.commit()

    return jsonify({
        "success": True,
        "message": f"Welcome back, {rider.name}!",
        "rider": rider.to_dict()
    }), 200


@rider_bp.route('/profile', methods=['GET'])
def get_rider_profile():
    rider_id = request.args.get('riderId', 'RDR-801')
    rider = RiderProfile.query.filter_by(id=rider_id).first()
    if not rider:
        # Auto-create sample rider profile if none exists yet
        rider = RiderProfile(
            id=rider_id,
            name="Samson Kimani",
            phone="+254 712 900 800",
            vehicle_plate="KMDF 492X (Honda Ace 125)",
            rating=4.9,
            completed_trips=142,
            today_earnings=3400.0,
            is_online=True
        )
        db.session.add(rider)
        db.session.commit()

    return jsonify({"success": True, "rider": rider.to_dict()}), 200

@rider_bp.route('/profile', methods=['PUT'])
def update_rider_telemetry():
    rider_id = request.args.get('riderId', 'RDR-801')
    rider = RiderProfile.query.filter_by(id=rider_id).first()
    if not rider:
        return jsonify({"success": False, "error": "Rider not found"}), 404

    data = request.get_json() or {}
    if 'isOnline' in data:
        rider.is_online = bool(data['isOnline'])
    if 'currentLat' in data:
        rider.current_lat = float(data['currentLat'])
    if 'currentLng' in data:
        rider.current_lng = float(data['currentLng'])

    db.session.commit()
    return jsonify({"success": True, "rider": rider.to_dict()}), 200

@rider_bp.route('/orders', methods=['GET'])
def get_rider_orders():
    """Returns available delivery offers and active delivery orders"""
    rider_id = request.args.get('riderId', 'RDR-801')
    
    # Active orders for this rider or pending incoming LPG delivery offers
    orders = Order.query.filter(
        ((Order.rider_id == rider_id) | (Order.order_type == 'lpg_delivery')) &
        (Order.rider_status != 'DELIVERED')
    ).order_by(Order.created_at.desc()).all()

    return jsonify({
        "success": True,
        "count": len(orders),
        "orders": [o.to_dict() for o in orders]
    }), 200

@rider_bp.route('', methods=['GET'])
@rider_bp.route('/list', methods=['GET'])
@rider_bp.route('/dashboard', methods=['GET'])
def list_all_riders():
    """Lists all registered delivery riders with live status (Online/Offline)"""
    riders = RiderProfile.query.order_by(RiderProfile.is_online.desc(), RiderProfile.name.asc()).all()
    return jsonify({
        "success": True,
        "count": len(riders),
        "riders": [r.to_dict() for r in riders]
    }), 200

@rider_bp.route('/assign', methods=['POST'])
def assign_rider_to_order():
    """Admin assigns an order to a rider with specific payout, gas container return, and cash collection rules"""
    data = request.get_json(silent=True) or {}
    order_id = str(data.get('orderId', '')).strip()
    rider_id = str(data.get('riderId', '')).strip()
    payout = float(data.get('deliveryFeePayout') or data.get('riderFee') or 150.0)
    return_empty_cylinder = bool(data.get('returnEmptyCylinder', False))
    collect_cash = bool(data.get('collectCash', False))
    cash_amount = float(data.get('cashAmountToCollect', 0.0))

    if not order_id or not rider_id:
        return jsonify({"success": False, "error": "Both orderId and riderId are required"}), 400

    order = Order.query.filter(
        (Order.order_id == order_id) | 
        (db.cast(Order.id, db.String) == order_id)
    ).first()
    if not order:
        return jsonify({"success": False, "error": f"Order {order_id} not found"}), 404

    rider = RiderProfile.query.filter_by(id=rider_id).first()
    if not rider:
        return jsonify({"success": False, "error": f"Rider {rider_id} not found"}), 404

    # CRITICAL RULE: If a rider is offline, admin CANNOT assign them the order!
    if not rider.is_online:
        return jsonify({
            "success": False,
            "error": f"Cannot assign: Rider {rider.name} ({rider.id}) is currently OFFLINE. Only active online riders can be assigned deliveries."
        }), 400

    # Assign order to rider
    order.rider_id = rider.id
    order.rider_status = 'ACCEPTED'
    order.status = 'Processing'
    order.rider_fee = payout
    order.return_empty_cylinder = return_empty_cylinder
    order.collect_cash = collect_cash
    order.cash_amount_to_collect = cash_amount if collect_cash else 0.0

    db.session.commit()

    # System Notification: Dispatch alert to courier
    try:
        send_rider_assignment_alert(rider, order, async_send=True)
    except Exception as r_err:
        print(f"[REIGN-RIDER-NOTIF-ERROR] {r_err}")

    return jsonify({
        "success": True,
        "message": f"Order {order.order_id} successfully assigned to {rider.name} ({rider.id})!",
        "order": order.to_dict(),
        "rider": rider.to_dict()
    }), 200

@rider_bp.route('/orders/<order_id>/accept', methods=['POST'])
def accept_delivery(order_id):
    order = Order.query.filter((Order.order_id == order_id) | (Order.id == int(order_id) if order_id.isdigit() else False)).first()
    if not order:
        return jsonify({"success": False, "error": "Order not found"}), 404

    data = request.get_json() or {}
    rider_id = data.get('riderId', 'RDR-801')

    order.rider_id = rider_id
    order.rider_status = 'ACCEPTED'
    order.status = 'Processing'
    db.session.commit()

    return jsonify({
        "success": True,
        "message": f"Order {order.order_id} accepted by rider {rider_id}",
        "order": order.to_dict()
    }), 200

@rider_bp.route('/orders/<order_id>/status', methods=['POST'])
def update_delivery_status(order_id):
    order = Order.query.filter((Order.order_id == order_id) | (Order.id == int(order_id) if order_id.isdigit() else False)).first()
    if not order:
        return jsonify({"success": False, "error": "Order not found"}), 404

    data = request.get_json() or {}
    new_status = data.get('status') or data.get('riderStatus')
    proof_uri = data.get('proofOfDeliveryUri')

    if not new_status:
        return jsonify({"success": False, "error": "New delivery status is required"}), 400

    new_status = new_status.upper()
    order.rider_status = new_status
    if proof_uri:
        order.proof_of_delivery_uri = proof_uri

    if new_status == 'DELIVERED':
        order.status = 'Delivered'
        order.payment_status = 'Paid'
        
        # Credit rider earnings
        if order.rider_id:
            rider = RiderProfile.query.filter_by(id=order.rider_id).first()
            if rider:
                rider.completed_trips += 1
                rider.today_earnings += order.delivery_fee

    db.session.commit()

    if new_status == 'DELIVERED':
        try:
            send_customer_delivery_arrival(order, async_send=True)
        except Exception as arr_err:
            print(f"[REIGN-ARRIVAL-NOTIF-ERROR] {arr_err}")

    return jsonify({
        "success": True,
        "message": f"Delivery updated to {new_status}",
        "order": order.to_dict()
    }), 200
