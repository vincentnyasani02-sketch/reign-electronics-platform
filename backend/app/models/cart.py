import json
import uuid
from datetime import datetime
from sqlalchemy.dialects.postgresql import UUID
from app import db

class Cart(db.Model):
    __tablename__ = 'customer_carts'

    id = db.Column(UUID(as_uuid=True), primary_key=True, default=uuid.uuid4)
    user_id = db.Column(db.String(100), unique=True, nullable=False, index=True)
    items_json = db.Column(db.Text, default='[]')
    updated_at = db.Column(db.DateTime, default=datetime.utcnow, onupdate=datetime.utcnow)

    def set_items(self, items):
        if isinstance(items, list):
            self.items_json = json.dumps(items)
        elif isinstance(items, str):
            self.items_json = items
        else:
            self.items_json = '[]'

    def get_items(self):
        try:
            return json.loads(self.items_json) if self.items_json else []
        except Exception:
            return []

    def to_dict(self):
        return {
            "id": str(self.id),
            "userId": self.user_id,
            "items": self.get_items(),
            "updatedAt": self.updated_at.isoformat() if self.updated_at else None
        }
