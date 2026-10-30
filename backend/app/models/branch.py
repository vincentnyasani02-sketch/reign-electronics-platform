from datetime import datetime
from app import db

class StoreBranch(db.Model):
    __tablename__ = 'store_branches'

    id = db.Column(db.String(50), primary_key=True) # e.g. 'BRANCH-MOLO'
    code = db.Column(db.String(30), unique=True, nullable=False, index=True)
    name = db.Column(db.String(120), nullable=False)
    county = db.Column(db.String(60), default='Nakuru')
    town = db.Column(db.String(60), default='Molo')
    address = db.Column(db.String(255), nullable=False)
    phone = db.Column(db.String(30), nullable=False)
    email = db.Column(db.String(120), nullable=False)
    is_depot = db.Column(db.Boolean, default=False)
    is_active = db.Column(db.Boolean, default=True)
    latitude = db.Column(db.Float, default=-0.2472)
    longitude = db.Column(db.Float, default=35.7330)
    created_at = db.Column(db.DateTime, default=datetime.utcnow)

    def to_dict(self):
        return {
            "id": self.id,
            "code": self.code,
            "name": self.name,
            "county": self.county,
            "town": self.town,
            "address": self.address,
            "phone": self.phone,
            "email": self.email,
            "isDepot": self.is_depot,
            "isActive": self.is_active,
            "lat": self.latitude,
            "lng": self.longitude
        }
