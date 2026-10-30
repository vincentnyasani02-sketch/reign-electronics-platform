from flask import Blueprint, request, jsonify
from app import db
from app.models.contact import ContactMessage

contact_bp = Blueprint('contact', __name__)

@contact_bp.route('', methods=['POST'])
def submit_contact_message():
    data = request.get_json() or {}
    name = data.get('name', '').strip()
    email = data.get('email', '').strip()
    subject = data.get('subject', '').strip()
    message = data.get('message', '').strip()

    if not name or not email or not message:
        return jsonify({"success": False, "error": "Name, email, and message are required."}), 400

    new_msg = ContactMessage(
        name=name,
        email=email,
        phone=data.get('phone', '').strip(),
        topic=data.get('topic', 'general'),
        subject=subject or 'Customer Inquiry',
        message=message
    )

    db.session.add(new_msg)
    db.session.commit()

    return jsonify({
        "success": True,
        "message": "Thank you! Your message has been received by our support team.",
        "inquiry": new_msg.to_dict()
    }), 201

@contact_bp.route('', methods=['GET'])
def get_contact_messages():
    messages = ContactMessage.query.order_by(ContactMessage.created_at.desc()).all()
    return jsonify({
        "success": True,
        "count": len(messages),
        "messages": [m.to_dict() for m in messages]
    }), 200
