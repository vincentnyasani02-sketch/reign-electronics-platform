from datetime import datetime
from app import db

class Category(db.Model):
    __tablename__ = 'categories'

    id = db.Column(db.String(50), primary_key=True) # e.g. 'cat-computing'
    slug = db.Column(db.String(80), unique=True, nullable=False, index=True)
    name = db.Column(db.String(100), nullable=False)
    icon = db.Column(db.String(60), default='bi-box-seam')
    image = db.Column(db.Text, nullable=True)
    description = db.Column(db.Text, nullable=True)
    display_order = db.Column(db.Integer, default=0)
    is_active = db.Column(db.Boolean, default=True)
    created_at = db.Column(db.DateTime, default=datetime.utcnow)

    # Relationship to products
    @property
    def products(self):
        try:
            from app.models.product import Product
            return Product.query.filter((db.cast(Product.category_id, db.String) == str(self.id)) | (Product.category.ilike(f"%{self.name}%"))).all()
        except Exception:
            return []

    def to_dict(self):
        return {
            "id": self.id,
            "slug": self.slug,
            "name": self.name,
            "icon": self.icon,
            "image": self.image,
            "description": self.description or "",
            "displayOrder": self.display_order,
            "isActive": self.is_active,
            "productCount": len(self.products) if self.products else 0
        }
