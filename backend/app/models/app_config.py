import json
from datetime import datetime
from app import db

DEFAULT_BANNERS = [
    {
        "id": "banner-1",
        "tag": "FLASH SALES",
        "title": "REIGN MEGA DEALS",
        "subtitle": "Up to 60% OFF electronics, laptops & smart TVs",
        "bgGradient": ["#E61601", "#F68B1E"],
        "actionText": "Shop Now",
        "actionLink": "catalog",
        "isActive": True
    },
    {
        "id": "banner-2",
        "tag": "REIGN EXPRESS",
        "title": "30-MIN LPG GAS DISPATCH",
        "subtitle": "Doorstep cylinder delivery & free leak valve safety check",
        "bgGradient": ["#F68B1E", "#D7700B"],
        "actionText": "Order Gas",
        "actionLink": "lpg",
        "isActive": True
    },
    {
        "id": "banner-3",
        "tag": "OFFICIAL BRAND FESTIVAL",
        "title": "GENUINE 2-YR WARRANTY",
        "subtitle": "Official Apple, Samsung, Sony, Ramtons & HP store",
        "bgGradient": ["#0077D6", "#0F172A"],
        "actionText": "Explore Brands",
        "actionLink": "catalog",
        "isActive": True
    }
]

DEFAULT_FLASH_SALE = {
    "enabled": True,
    "title": "FLASH SALES",
    "durationHours": 4,
    "announcement": "⚡ Limited Stock Mega Flash Sales - Up to 60% OFF in Molo!"
}

DEFAULT_LPG = {
    "price6kg": 1450.0,
    "price13kg": 3200.0,
    "price50kg": 11500.0,
    "deliveryFee": 150.0,
    "expressMinutes": 30,
    "riderPhone": "+254712345678"
}

DEFAULT_STORE_INFO = {
    "name": "Reign Electronics & Mali Mali",
    "email": "hello@reignshop.com",
    "hotline": "+254 712 345 678",
    "currency": "KES",
    "currencySymbol": "KSh",
    "address": "Posta Road, Next to Posta Molo, Molo Town, Nakuru County, Kenya"
}

DEFAULT_DELIVERY_POINTS = [
    {
        "id": "dp-molo-central",
        "name": "Molo Central Flagship Hub",
        "town": "Molo",
        "address": "Posta Road, Opp. Post Office",
        "landmark": "Reign Electronics Main Flagship Store",
        "hours": "Mon - Sat: 8:00 AM - 8:30 PM | Sun: 10:00 AM - 6:00 PM",
        "fee": 80.0,
        "phone": "+254712345678",
        "isActive": True
    },
    {
        "id": "dp-nakuru-cbd",
        "name": "Nakuru CBD Station",
        "town": "Nakuru",
        "address": "Kenyatta Avenue, West End Mall, Ground Floor",
        "landmark": "Near Naivas Supermarket Entrance",
        "hours": "Mon - Sat: 8:30 AM - 7:30 PM",
        "fee": 100.0,
        "phone": "+254722000111",
        "isActive": True
    },
    {
        "id": "dp-nairobi-central",
        "name": "Nairobi Central Hub",
        "town": "Nairobi",
        "address": "Moi Avenue, Kenya Cinema Plaza, Shop G12",
        "landmark": "Opposite Bazaar Plaza",
        "hours": "Mon - Sat: 8:00 AM - 8:00 PM",
        "fee": 120.0,
        "phone": "+254733999888",
        "isActive": True
    },
    {
        "id": "dp-elburgon-town",
        "name": "Elburgon Town Delivery Point",
        "town": "Elburgon",
        "address": "Commercial Street, Opp. Equity Bank Agent",
        "landmark": "TotalEnergies Junction",
        "hours": "Mon - Sat: 8:30 AM - 6:30 PM",
        "fee": 80.0,
        "phone": "+254715444333",
        "isActive": True
    },
    {
        "id": "dp-salgaa-rongai",
        "name": "Salgaa / Rongai Junction Hub",
        "town": "Salgaa",
        "address": "Highway Trading Center, Plaza 4",
        "landmark": "Next to Salgaa Total Station",
        "hours": "Mon - Sat: 8:30 AM - 7:00 PM",
        "fee": 90.0,
        "phone": "+254718555666",
        "isActive": True
    }
]

class AppConfig(db.Model):
    __tablename__ = 'app_config'

    id = db.Column(db.Integer, primary_key=True)
    banners_json = db.Column(db.Text, default=lambda: json.dumps(DEFAULT_BANNERS))
    flash_sale_json = db.Column(db.Text, default=lambda: json.dumps(DEFAULT_FLASH_SALE))
    lpg_prices_json = db.Column(db.Text, default=lambda: json.dumps(DEFAULT_LPG))
    announcement_text = db.Column(db.String(255), default="Welcome to Reign Electronics & Mali Mali — Free delivery in Molo for orders over KSh 2,000!")
    store_info_json = db.Column(db.Text, default=lambda: json.dumps(DEFAULT_STORE_INFO))
    delivery_points_json = db.Column(db.Text, default=lambda: json.dumps(DEFAULT_DELIVERY_POINTS))
    gateways_json = db.Column(db.Text, default=lambda: json.dumps({"mpesa": True, "stripe": True, "paypal": True, "pod": True}))
    updated_at = db.Column(db.DateTime, default=datetime.utcnow, onupdate=datetime.utcnow)

    def to_dict(self):
        try:
            banners = json.loads(self.banners_json) if self.banners_json else DEFAULT_BANNERS
        except Exception:
            banners = DEFAULT_BANNERS

        try:
            flash_sale = json.loads(self.flash_sale_json) if self.flash_sale_json else DEFAULT_FLASH_SALE
        except Exception:
            flash_sale = DEFAULT_FLASH_SALE

        try:
            lpg = json.loads(self.lpg_prices_json) if self.lpg_prices_json else DEFAULT_LPG
        except Exception:
            lpg = DEFAULT_LPG

        try:
            store_info = json.loads(self.store_info_json) if self.store_info_json else DEFAULT_STORE_INFO
        except Exception:
            store_info = DEFAULT_STORE_INFO

        try:
            delivery_points = json.loads(self.delivery_points_json) if self.delivery_points_json else DEFAULT_DELIVERY_POINTS
        except Exception:
            delivery_points = DEFAULT_DELIVERY_POINTS

        try:
            gateways = json.loads(self.gateways_json) if self.gateways_json else {"mpesa": True, "stripe": True, "paypal": True, "pod": True}
        except Exception:
            gateways = {"mpesa": True, "stripe": True, "paypal": True, "pod": True}

        return {
            "banners": banners,
            "flashSale": flash_sale,
            "lpgPrices": lpg,
            "announcement": self.announcement_text,
            "storeInfo": store_info,
            "deliveryPoints": delivery_points,
            "gateways": gateways,
            "updatedAt": self.updated_at.isoformat() if self.updated_at else None
        }

    @classmethod
    def get_or_create(cls):
        config = cls.query.filter_by(id=1).first()
        if not config:
            config = cls(id=1)
            db.session.add(config)
            db.session.commit()
        return config
