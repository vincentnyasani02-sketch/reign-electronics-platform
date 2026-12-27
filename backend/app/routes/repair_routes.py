import random
from datetime import datetime, timedelta
from flask import Blueprint, request, jsonify
from app import db
from app.models.repair import RepairTicket

repair_bp = Blueprint('repairs', __name__)

def generate_ticket_id():
    return f"REP-{random.randint(100, 999)}"

@repair_bp.route('', methods=['GET'])
def get_repairs():
    stage = request.args.get('stage')
    search = request.args.get('search')
    phone = request.args.get('phone')

    query = RepairTicket.query

    if stage and stage.lower() != 'all':
        query = query.filter(RepairTicket.stage.ilike(stage))
    if phone:
        query = query.filter(RepairTicket.phone.ilike(f"%{phone}%"))
    if search:
        search_term = f"%{search}%"
        query = query.filter(
            (RepairTicket.ticket_id.ilike(search_term)) |
            (RepairTicket.customer_name.ilike(search_term)) |
            (RepairTicket.device_name.ilike(search_term)) |
            (RepairTicket.issue_description.ilike(search_term)) |
            (RepairTicket.phone.ilike(search_term))
        )

    repairs = query.order_by(RepairTicket.date_created.desc()).all()
    return jsonify({
        "success": True,
        "count": len(repairs),
        "repairs": [r.to_dict() for r in repairs]
    }), 200

@repair_bp.route('/<ticket_id>', methods=['GET'])
def get_repair(ticket_id):
    repair = RepairTicket.query.filter(
        (RepairTicket.ticket_id == ticket_id) |
        (RepairTicket.phone == ticket_id)
    ).first()
    if not repair:
        return jsonify({"success": False, "error": "Repair ticket not found"}), 404
    return jsonify({"success": True, "repair": repair.to_dict()}), 200

@repair_bp.route('/track', methods=['GET'])
def track_repair():
    query_val = request.args.get('query') or request.args.get('ticketId') or request.args.get('phone')
    if not query_val:
        return jsonify({"success": False, "error": "Please provide a ticket ID or phone number"}), 400

    repair = RepairTicket.query.filter(
        (RepairTicket.ticket_id.ilike(query_val.strip())) |
        (RepairTicket.phone.ilike(f"%{query_val.strip()}%"))
    ).first()

    if not repair:
        return jsonify({"success": False, "error": "No matching repair ticket found"}), 404

    return jsonify({"success": True, "repair": repair.to_dict()}), 200

@repair_bp.route('', methods=['POST'])
def create_repair():
    data = request.get_json() or {}
    customer_name = (data.get('customer') or data.get('customerName') or data.get('customer_name') or '').strip()
    phone = (data.get('phone') or data.get('customerPhone') or data.get('customer_phone') or '').strip()
    device_name = (data.get('device') or data.get('deviceName') or data.get('device_name') or f"{data.get('deviceType', '')} {data.get('brandModel', '')}").strip()
    fault = (data.get('fault') or data.get('issueDescription') or data.get('issue_description') or data.get('issue') or data.get('problem') or '').strip()

    if not customer_name or not phone or not device_name or not fault:
        return jsonify({"success": False, "error": "Customer name, phone, device, and fault description are required"}), 400

    ticket_id = data.get('ticketId') or generate_ticket_id()
    while RepairTicket.query.filter_by(ticket_id=ticket_id).first():
        ticket_id = generate_ticket_id()

    cost = float(data.get('cost', data.get('estimatedCost', 0.0)))
    technician = data.get('technician') or data.get('technicianName', 'Marcus Vance')
    stage = data.get('stage', 'DIAGNOSTIC').upper()
    if stage in ['DIAGNOSTIC', 'IN REPAIR', 'READY FOR PICKUP', 'COMPLETED']:
        stage = stage.replace(' ', '_')

    intake_method = data.get('intakeMethod') or data.get('intake_method') or 'DROP_OFF'
    pickup_address = (data.get('pickupAddress') or data.get('pickup_address') or '').strip()
    raw_notes = data.get('notes') or ''

    if intake_method == 'RIDER_PICKUP':
        intake_tag = f"[Intake: Rider Pick-up | Location: {pickup_address or 'Customer Address'}]"
    else:
        intake_tag = "[Intake: Station Drop-off (48 Tech Ave Flagship)]"

    final_notes = f"{intake_tag} {raw_notes}".strip() if raw_notes else intake_tag

    new_repair = RepairTicket(
        ticket_id=ticket_id,
        customer_name=customer_name,
        phone=phone,
        device_name=device_name,
        issue_description=fault,
        technician_name=technician,
        stage=stage,
        estimated_cost=cost,
        notes=final_notes
    )

    db.session.add(new_repair)
    db.session.commit()

    return jsonify({
        "success": True,
        "message": f"Repair ticket {ticket_id} created successfully",
        "repair": new_repair.to_dict()
    }), 201

@repair_bp.route('/<ticket_id>/stage', methods=['PUT'])
def update_repair_stage(ticket_id):
    repair = RepairTicket.query.filter_by(ticket_id=ticket_id).first()
    if not repair:
        return jsonify({"success": False, "error": "Repair ticket not found"}), 404

    data = request.get_json() or {}
    new_stage = data.get('stage')
    if new_stage:
        clean_stage = new_stage.upper().replace(' ', '_')
        repair.stage = clean_stage

    if 'cost' in data or 'estimatedCost' in data:
        repair.estimated_cost = float(data.get('cost', data.get('estimatedCost')))
    if 'technician' in data or 'technicianName' in data:
        repair.technician_name = data.get('technician', data.get('technicianName'))
    if 'notes' in data:
        repair.notes = data['notes']

    db.session.commit()
    return jsonify({
        "success": True,
        "message": f"Repair ticket {ticket_id} updated to {repair.get_stage_display()}",
        "repair": repair.to_dict()
    }), 200
