from datetime import datetime
from app import db

class RiderProfile(db.Model):
    __tablename__ = 'rider_profiles'

    id = db.Column(db.String(50), primary_key=True) # e.g. 'RDR-801'
    user_id = db.Column(db.String(50), nullable=True)
    name = db.Column(db.String(120), nullable=False)
    phone = db.Column(db.String(30), nullable=False)
    vehicle_type = db.Column(db.String(50), default='Motorcycle') # 'Motorcycle', 'TukTuk', 'Pickup Van'
    vehicle_plate = db.Column(db.String(80), default='KMDF 492X (Honda Ace 125)')
    license_number = db.Column(db.String(50), nullable=True)
    national_id = db.Column(db.String(30), nullable=True)
    depot_base = db.Column(db.String(100), default='Molo Central Depot')
    rating = db.Column(db.Float, default=4.9)
    completed_trips = db.Column(db.Integer, default=142)
    today_earnings = db.Column(db.Float, default=3400.0)
    total_earnings = db.Column(db.Float, default=78500.0)
    is_online = db.Column(db.Boolean, default=True)
    current_lat = db.Column(db.Float, default=-0.2472)
    current_lng = db.Column(db.Float, default=35.7330)
    updated_at = db.Column(db.DateTime, default=datetime.utcnow, onupdate=datetime.utcnow)

    # Relationships
    trips = db.relationship('RiderTripLog', backref='rider', lazy=True)

    def to_dict(self):
        return {
            "riderId": self.id,
            "id": self.id,
            "userId": self.user_id,
            "name": self.name,
            "phone": self.phone,
            "vehicleType": self.vehicle_type,
            "vehiclePlate": self.vehicle_plate,
            "licenseNumber": self.license_number or "",
            "depotBase": self.depot_base,
            "rating": self.rating,
            "completedTrips": self.completed_trips,
            "todayEarnings": self.today_earnings,
            "totalEarnings": self.total_earnings,
            "isOnline": self.is_online,
            "currentLat": self.current_lat,
            "currentLng": self.current_lng,
            "updatedAt": self.updated_at.isoformat() if self.updated_at else None
        }


class RiderTripLog(db.Model):
    __tablename__ = 'rider_trip_logs'

    id = db.Column(db.Integer, primary_key=True, autoincrement=True)
    rider_id = db.Column(db.String(50), db.ForeignKey('rider_profiles.id'), nullable=False, index=True)
    order_id = db.Column(db.String(50), nullable=False, index=True)
    pickup_address = db.Column(db.String(255), nullable=False)
    delivery_address = db.Column(db.String(255), nullable=False)
    distance_km = db.Column(db.Float, default=3.5)
    trip_fee = db.Column(db.Float, default=200.0)
    status = db.Column(db.String(30), default='COMPLETED') # 'IN_PROGRESS', 'COMPLETED', 'CANCELLED'
    started_at = db.Column(db.DateTime, default=datetime.utcnow)
    completed_at = db.Column(db.DateTime, default=datetime.utcnow)

    def to_dict(self):
        return {
            "id": self.id,
            "riderId": self.rider_id,
            "orderId": self.order_id,
            "pickup": self.pickup_address,
            "delivery": self.delivery_address,
            "distanceKm": self.distance_km,
            "fee": self.trip_fee,
            "status": self.status,
            "startedAt": self.started_at.isoformat() if self.started_at else None,
            "completedAt": self.completed_at.isoformat() if self.completed_at else None
        }
