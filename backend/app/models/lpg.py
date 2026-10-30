from datetime import datetime
from app import db

class LpgCylinder(db.Model):
    __tablename__ = 'lpg_cylinders'

    id = db.Column(db.Integer, primary_key=True, autoincrement=True)
    serial_number = db.Column(db.String(60), unique=True, nullable=False, index=True) # e.g. 'TOT-13KG-88192'
    brand = db.Column(db.String(50), nullable=False, index=True) # 'Total', 'K-Gas', 'Afrigas', 'Rubis', 'ProGas', 'Shell'
    size_kg = db.Column(db.String(20), nullable=False, index=True) # '6kg', '13kg', '50kg'
    status = db.Column(db.String(30), default='FULL', index=True) # 'FULL', 'EMPTY_RETURNED', 'DELIVERED', 'IN_TRANSIT', 'INSPECTION'
    valve_type = db.Column(db.String(50), default='Standard Quick-on 20mm')
    tare_weight_kg = db.Column(db.Float, default=14.5)
    gross_weight_kg = db.Column(db.Float, default=27.5)
    depot_location = db.Column(db.String(100), default='Molo Central Hub & Refill Depot')
    last_filled_date = db.Column(db.DateTime, default=datetime.utcnow)
    created_at = db.Column(db.DateTime, default=datetime.utcnow)

    def to_dict(self):
        return {
            "id": self.id,
            "serialNumber": self.serial_number,
            "brand": self.brand,
            "sizeKg": self.size_kg,
            "status": self.status,
            "valveType": self.valve_type,
            "tareWeightKg": self.tare_weight_kg,
            "grossWeightKg": self.gross_weight_kg,
            "depotLocation": self.depot_location,
            "lastFilledDate": self.last_filled_date.isoformat() if self.last_filled_date else None
        }
