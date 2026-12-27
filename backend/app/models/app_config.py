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
    "durationMinutes": 0,
    "endTime": "",
    "endTimeMillis": 0,
    "dealProductIds": [],
    "announcement": "⚡ Limited Stock Mega Flash Sales - Up to 60% OFF in Molo!"
}

DEFAULT_LPG = {
    "price3kg": 750.0,
    "price6kg": 1450.0,
    "price13kg": 3200.0,
    "price22kg": 5800.0,
    "price50kg": 11500.0,
    "complete13kg": 6900.0,
    "deliveryFee": 150.0,
    "expressMinutes": 30,
    "riderPhone": "+254712345678"
}

DEFAULT_LPG_BRANDS = [
    {
        "id": "progas",
        "name": "ProGas",
        "brandColor": "#00A859",
        "certificationTag": "EPRA Certified",
        "description": "Clean blue flame",
        "imageUrl": "assets/img/gas/progas.jpg"
    },
    {
        "id": "totalenergies",
        "name": "TotalEnergies",
        "brandColor": "#E52420",
        "certificationTag": "Total Shesha Cap",
        "description": "Anti-leak safety",
        "imageUrl": "assets/img/gas/totalenergies.jpg"
    },
    {
        "id": "kgas",
        "name": "K-Gas",
        "brandColor": "#FF9800",
        "certificationTag": "KenolKobil Original",
        "description": "High heat flame",
        "imageUrl": "assets/img/gas/kgas.jpg"
    },
    {
        "id": "afrigas",
        "name": "Afrigas",
        "brandColor": "#0082C8",
        "certificationTag": "Vivo Energy",
        "description": "Brass safety valve",
        "imageUrl": "assets/img/gas/afrigas.jpg"
    },
    {
        "id": "rubis",
        "name": "Rubis",
        "brandColor": "#D32F2F",
        "certificationTag": "Rubis Ultra-Safe",
        "description": "Pressure tested",
        "imageUrl": "assets/img/gas/13kg.jpg"
    },
    {
        "id": "lakegas",
        "name": "LakeGas",
        "brandColor": "#0288D1",
        "certificationTag": "Lake Oil Certified",
        "description": "Clean burn",
        "imageUrl": "assets/img/gas/6kg.jpg"
    }
]

DEFAULT_LPG_FITTINGS = [
    {
        "id": "regulator",
        "name": "EPRA Gas Regulator",
        "price": 850.0,
        "description": "Auto shut-off safety valve",
        "imageUrl": "assets/img/gas/regulator.jpg"
    },
    {
        "id": "hose",
        "name": "Safety Gas Hose (1.5m)",
        "price": 350.0,
        "description": "Flame-retardant tube",
        "imageUrl": "assets/img/gas/hose.jpg"
    },
    {
        "id": "clamps",
        "name": "Steel Clamps (2 Pcs)",
        "price": 120.0,
        "description": "Leak-proof seal",
        "imageUrl": "assets/img/gas/clamps.jpg"
    },
    {
        "id": "burner",
        "name": "High-Heat Burner Top",
        "price": 650.0,
        "description": "Heavy pot stand",
        "imageUrl": "assets/img/gas/burner.jpg"
    }
]

DEFAULT_LPG_SIZES = [
    {
        "size": "6kg",
        "title": "6kg Compact",
        "profile": "Small & Portable (1-2 People)",
        "burnTime": "",
        "tareSpec": "",
        "priceRefill": 1450.0,
        "priceNewSet": 3250.0,
        "badgeText": "PORTABLE",
        "badgeColor": "#2563EB",
        "isFeatured": False,
        "imageUrl": "assets/img/gas/6kg.jpg"
    },
    {
        "size": "13kg",
        "title": "13kg Standard",
        "profile": "Family Size (Most Popular)",
        "burnTime": "",
        "tareSpec": "",
        "priceRefill": 3200.0,
        "priceNewSet": 6700.0,
        "badgeText": "★ MOST POPULAR",
        "badgeColor": "#DC2626",
        "isFeatured": True,
        "imageUrl": "assets/img/gas/13kg.jpg"
    },
    {
        "size": "50kg",
        "title": "50kg Heavy",
        "profile": "Commercial Heavy Output",
        "burnTime": "",
        "tareSpec": "",
        "priceRefill": 11500.0,
        "priceNewSet": 21000.0,
        "badgeText": "COMMERCIAL",
        "badgeColor": "#1E3A8A",
        "isFeatured": False,
        "imageUrl": "assets/img/gas/50kg.jpg"
    }
]

DEFAULT_STORE_INFO = {
    "name": "Reign Electronics & Mali Mali",
    "email": "hello@reignshop.com",
    "hotline": "+254 712 345 678",
    "currency": "KES",
    "currencySymbol": "KSh",
    "address": "Posta Road, Next to Posta Molo, Molo Town, Nakuru County, Kenya"
}

DEFAULT_LOYALTY = {
    "enabled": True,                      # Admin can toggle loyalty points redemption on or off
    "redemptionRate": 1.0,               # 1 point = KSh 1.0 discount
    "welcomePoints": 150,                # Welcome bonus points for new accounts
    "pointsEarnedRate": 0.05,            # 5% reward on purchases
    "maxRedemptionPercentage": 50,       # Can pay up to 50% of subtotal with points
    "statusNotice": "Active — 1 loyalty point = KSh 1 store discount"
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
    lpg_brands_json = db.Column(db.Text, default=lambda: json.dumps(DEFAULT_LPG_BRANDS))
    lpg_fittings_json = db.Column(db.Text, default=lambda: json.dumps(DEFAULT_LPG_FITTINGS))
    lpg_sizes_json = db.Column(db.Text, default=lambda: json.dumps(DEFAULT_LPG_SIZES))
    announcement_text = db.Column(db.String(255), default="Welcome to Reign Electronics & Mali Mali — Free delivery in Molo for orders over KSh 2,000!")
    store_info_json = db.Column(db.Text, default=lambda: json.dumps(DEFAULT_STORE_INFO))
    delivery_points_json = db.Column(db.Text, default=lambda: json.dumps(DEFAULT_DELIVERY_POINTS))
    gateways_json = db.Column(db.Text, default=lambda: json.dumps({"mpesa": True, "stripe": True, "paypal": True, "pod": True}))
    loyalty_json = db.Column(db.Text, default=lambda: json.dumps(DEFAULT_LOYALTY))
    updated_at = db.Column(db.DateTime, default=datetime.utcnow, onupdate=datetime.utcnow)

    def to_dict(self):
        try:
            banners = json.loads(self.banners_json) if self.banners_json else DEFAULT_BANNERS
        except Exception:
            banners = DEFAULT_BANNERS

        try:
            flash_sale = json.loads(self.flash_sale_json) if self.flash_sale_json else {}
            merged_fs = dict(DEFAULT_FLASH_SALE)
            if isinstance(flash_sale, dict):
                merged_fs.update(flash_sale)
            flash_sale = merged_fs
        except Exception:
            flash_sale = dict(DEFAULT_FLASH_SALE)

        try:
            from app.models.product import Product
            active_deal_ids = [str(p.id) for p in Product.query.filter_by(is_deal_of_day=True).all()]
            existing_ids = list(flash_sale.get("dealProductIds", []))
            all_deal_ids = list(dict.fromkeys(existing_ids + active_deal_ids))
            flash_sale["dealProductIds"] = all_deal_ids
        except Exception:
            pass

        try:
            lpg = json.loads(self.lpg_prices_json) if self.lpg_prices_json else DEFAULT_LPG
        except Exception:
            lpg = DEFAULT_LPG

        try:
            lpg_brands = json.loads(self.lpg_brands_json) if self.lpg_brands_json else DEFAULT_LPG_BRANDS
        except Exception:
            lpg_brands = DEFAULT_LPG_BRANDS

        try:
            lpg_fittings = json.loads(self.lpg_fittings_json) if self.lpg_fittings_json else DEFAULT_LPG_FITTINGS
        except Exception:
            lpg_fittings = DEFAULT_LPG_FITTINGS

        try:
            lpg_sizes = json.loads(self.lpg_sizes_json) if self.lpg_sizes_json else DEFAULT_LPG_SIZES
        except Exception:
            lpg_sizes = DEFAULT_LPG_SIZES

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

        try:
            loyalty = json.loads(self.loyalty_json) if self.loyalty_json else DEFAULT_LOYALTY
        except Exception:
            loyalty = DEFAULT_LOYALTY

        return {
            "banners": banners,
            "flashSale": flash_sale,
            "lpgPrices": lpg,
            "lpgBrands": lpg_brands,
            "lpgFittings": lpg_fittings,
            "lpgSizes": lpg_sizes,
            "announcement": self.announcement_text,
            "storeInfo": store_info,
            "deliveryPoints": delivery_points,
            "gateways": gateways,
            "loyalty": loyalty,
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
