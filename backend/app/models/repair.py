from datetime import datetime, timedelta
from app import db

class RepairTicket(db.Model):
    __tablename__ = 'repair_tickets'

    id = db.Column(db.Integer, primary_key=True, autoincrement=True)
    ticket_id = db.Column(db.String(50), unique=True, nullable=False, index=True) # e.g. 'REP-104'
    customer_name = db.Column(db.String(120), nullable=False)
    phone = db.Column(db.String(30), nullable=False, index=True)
    device_name = db.Column(db.String(150), nullable=False)
    device_brand = db.Column(db.String(80), nullable=True) # e.g. 'Lenovo', 'Apple', 'HP'
    serial_number = db.Column(db.String(80), nullable=True)
    priority = db.Column(db.String(20), default='NORMAL') # 'NORMAL', 'HIGH', 'URGENT'
    issue_description = db.Column(db.Text, nullable=False)
    diagnostic_findings = db.Column(db.Text, nullable=True)
    technician_name = db.Column(db.String(100), default='Marcus Vance')
    # Stages: 'DIAGNOSTIC', 'IN_REPAIR', 'READY_FOR_PICKUP', 'COMPLETED'
    stage = db.Column(db.String(50), default='DIAGNOSTIC', index=True)
    estimated_cost = db.Column(db.Float, default=0.0)
    actual_cost = db.Column(db.Float, default=0.0)
    notes = db.Column(db.Text, nullable=True)
    date_created = db.Column(db.DateTime, default=datetime.utcnow, index=True)
    estimated_completion_date = db.Column(db.DateTime, default=lambda: datetime.utcnow() + timedelta(days=2))
    completed_at = db.Column(db.DateTime, nullable=True)

    def get_stage_display(self):
        stage_map = {
            'DIAGNOSTIC': 'Diagnostic',
            'IN_REPAIR': 'In Repair',
            'READY_FOR_PICKUP': 'Ready for Pickup',
            'COMPLETED': 'Completed'
        }
        return stage_map.get(self.stage.upper(), self.stage)

    def to_dict(self):
        created_str = self.date_created.strftime('%b %d, %Y') if self.date_created else ''
        completion_str = self.estimated_completion_date.strftime('%b %d, %Y') if self.estimated_completion_date else ''

        intake_method = "RIDER_PICKUP" if "[Intake: Rider Pick-up" in (self.notes or "") else "DROP_OFF"
        pickup_address = ""
        if "[Intake: Rider Pick-up" in (self.notes or ""):
            import re
            match = re.search(r"Location:\s*([^\]]+)", self.notes or "")
            if match:
                pickup_address = match.group(1).strip()

        return {
            "id": self.ticket_id,
            "ticketId": self.ticket_id,
            "numericId": self.id,
            "customer": self.customer_name,
            "customerName": self.customer_name,
            "phone": self.phone,
            "device": self.device_name,
            "deviceName": self.device_name,
            "brand": self.device_brand or "",
            "serialNumber": self.serial_number or "",
            "priority": self.priority,
            "fault": self.issue_description,
            "issueDescription": self.issue_description,
            "diagnosticFindings": self.diagnostic_findings or "",
            "technician": self.technician_name,
            "technicianName": self.technician_name,
            "stage": self.get_stage_display(),
            "rawStage": self.stage,
            "cost": self.estimated_cost,
            "estimatedCost": self.estimated_cost,
            "actualCost": self.actual_cost,
            "intakeMethod": intake_method,
            "intakeMethodDisplay": "Rider Pick-up" if intake_method == "RIDER_PICKUP" else "Pick-up Station Drop-off",
            "pickupAddress": pickup_address,
            "date": created_str,
            "dateCreated": created_str,
            "estimatedCompletionDate": completion_str,
            "completedAt": self.completed_at.isoformat() if self.completed_at else None,
            "notes": self.notes or ""
        }
