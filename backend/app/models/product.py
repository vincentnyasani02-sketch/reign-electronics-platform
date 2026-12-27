import json
from datetime import datetime
from sqlalchemy.dialects.postgresql import UUID
from app import db

class Product(db.Model):
    __tablename__ = 'products'

    id = db.Column(UUID(as_uuid=True), primary_key=True)
    sku = db.Column(db.String(50), unique=True, nullable=False, index=True)
    title = db.Column(db.String(255), nullable=False)
    category = db.Column(db.String(80), nullable=True, index=True)
    category_id = db.Column(UUID(as_uuid=True), nullable=True, index=True)
    brand = db.Column(db.String(100), default='Reign', index=True)
    barcode = db.Column(db.String(100), nullable=True, unique=True)
    price = db.Column(db.Float, nullable=False)
    original_price = db.Column(db.Float, nullable=True)
    cost_price = db.Column(db.Float, default=0.0)
    stock = db.Column(db.Integer, default=10)
    in_stock = db.Column(db.Boolean, default=True)
    status = db.Column(db.String(30), default='In Stock') # 'In Stock', 'Low Stock', 'Out of Stock'
    image = db.Column(db.Text, nullable=False)
    rating = db.Column(db.Float, default=4.8)
    reviews_count = db.Column(db.Integer, default=50)
    badge = db.Column(db.String(50), nullable=True)
    short_description = db.Column(db.Text, nullable=True)
    full_description = db.Column(db.Text, nullable=True)
    specs_json = db.Column(db.Text, default='{}') # JSON string of specifications
    sales = db.Column(db.Integer, default=0)
    warranty_months = db.Column(db.Integer, default=12)
    weight_kg = db.Column(db.Float, default=1.0)
    is_featured = db.Column(db.Boolean, default=False)
    is_deal_of_day = db.Column(db.Boolean, default=False)
    tags = db.Column(db.String(255), nullable=True)
    created_at = db.Column(db.DateTime, default=datetime.utcnow)
    updated_at = db.Column(db.DateTime, default=datetime.utcnow, onupdate=datetime.utcnow)

    # Relationships
    @property
    def order_items(self):
        try:
            from app.models.order import OrderItem
            return OrderItem.query.filter(
                (db.cast(OrderItem.product_id, db.String) == str(self.id)) | 
                (OrderItem.sku == str(self.sku))
            ).all()
        except Exception:
            return []

    def update_stock_status(self):
        if self.stock <= 0:
            self.stock = 0
            self.in_stock = False
            self.status = 'Out of Stock'
        elif self.stock <= 5:
            self.in_stock = True
            self.status = 'Low Stock'
        else:
            self.in_stock = True
            self.status = 'In Stock'

    def to_dict(self):
        try:
            specs = json.loads(self.specs_json) if self.specs_json else {}
        except Exception:
            specs = {}

        if not isinstance(specs, dict):
            specs = {}

        raw_images = specs.get("images") if isinstance(specs.get("images"), list) else []
        images_list = [str(u).strip() for u in raw_images if u and str(u).strip()]
        if self.image and self.image not in images_list:
            images_list.insert(0, self.image)
        elif not images_list and self.image:
            images_list = [self.image]

        public_specs = {k: v for k, v in specs.items() if k not in ("images", "variants")}

        return {
            "id": str(self.id),
            "sku": self.sku,
            "title": self.title,
            "name": self.title,
            "category": self.category,
            "categoryId": str(self.category_id) if self.category_id else None,
            "variants": specs.get("variants") if "variants" in specs else None,
            "brand": self.brand,
            "barcode": self.barcode or "",
            "price": self.price,
            "originalPrice": self.original_price,
            "costPrice": self.cost_price,
            "stock": self.stock,
            "stockCount": self.stock,
            "inStock": self.in_stock,
            "status": self.status,
            "image": images_list[0] if images_list else self.image,
            "imageUrl": images_list[0] if images_list else self.image,
            "images": images_list,
            "rating": self.rating,
            "reviewsCount": self.reviews_count,
            "badge": self.badge,
            "shortDescription": self.short_description or self.title,
            "fullDescription": self.full_description or self.title,
            "specs": public_specs,
            "sales": self.sales,
            "warrantyMonths": self.warranty_months,
            "weightKg": self.weight_kg,
            "isFeatured": self.is_featured,
            "isDealOfDay": self.is_deal_of_day,
            "isOnOffer": bool(self.is_deal_of_day or (self.original_price and self.original_price > self.price)),
            "isOffer": bool(self.is_deal_of_day or (self.original_price and self.original_price > self.price)),
            "tags": self.tags.split(',') if self.tags else [],
            "createdAt": self.created_at.isoformat() if self.created_at else None,
            "updatedAt": (self.updated_at or self.created_at).isoformat() if (self.updated_at or self.created_at) else None
        }

class ProductReview(db.Model):
    __tablename__ = 'product_reviews'

    id = db.Column(db.String(50), primary_key=True)
    product_id = db.Column(db.String(100), nullable=False, index=True)
    order_id = db.Column(db.String(50), nullable=True, index=True)
    user_id = db.Column(db.String(100), nullable=True)
    customer_name = db.Column(db.String(150), nullable=False)
    customer_email = db.Column(db.String(150), nullable=True)
    rating = db.Column(db.Integer, nullable=False, default=5) # 1 to 5
    title = db.Column(db.String(200), nullable=True)
    comment = db.Column(db.Text, nullable=False)
    is_verified_purchase = db.Column(db.Boolean, default=True)
    created_at = db.Column(db.DateTime, default=datetime.utcnow)

    def to_dict(self):
        return {
            "id": self.id,
            "productId": self.product_id,
            "orderId": self.order_id,
            "userId": self.user_id,
            "customerName": self.customer_name,
            "customerEmail": self.customer_email,
            "rating": self.rating,
            "title": self.title or "",
            "comment": self.comment,
            "isVerifiedPurchase": self.is_verified_purchase,
            "createdAt": self.created_at.strftime('%b %d, %Y') if self.created_at else ""
        }
