import os
import sys
import uuid
import json

# Add backend directory to sys.path
backend_dir = r"C:\Users\HP\Desktop\EstateAgency\backend"
sys.path.insert(0, backend_dir)

from app import create_app, db
from app.models.product import Product

app = create_app()

with app.app_context():
    items = [
        {
            'sku': 'GAS-6KG-CYL',
            'title': '6kg Gas Cylinder (Refill Exchange & Starter Kit)',
            'category': 'lpg_gas',
            'brand': 'Reign Gas',
            'price': 1450.0,
            'original_price': 1750.0,
            'cost_price': 1200.0,
            'image': 'assets/img/gas/6kg.jpg',
            'stock': 50,
            'badge': 'POPULAR',
            'short_description': '6kg compact cooking gas cylinder with self-closing safety valve. Ideal for students, bachelors, and small kitchens.',
            'full_description': 'Certified EPRA and KEBS 6kg LPG gas cylinder. Pressure tested and safety verified. Suitable for compact cooking stoves and burners. Delivered in 30 minutes in Molo.',
            'specs_json': json.dumps({'capacity': '6kg', 'valve': '20mm', 'tare': '7.5kg', 'burn_time': '3-4 weeks', 'epra_sealed': True})
        },
        {
            'sku': 'GAS-13KG-CYL',
            'title': '13kg Gas Cylinder (Home Standard Refill & Complete Set)',
            'category': 'lpg_gas',
            'brand': 'Reign Gas',
            'price': 3200.0,
            'original_price': 3600.0,
            'cost_price': 2700.0,
            'image': 'assets/img/gas/13kg.jpg',
            'stock': 75,
            'badge': 'BESTSELLER',
            'short_description': '13kg family standard cooking gas cylinder with 20mm quick-fit safety valve. Kenya\'s #1 household choice.',
            'full_description': 'Genuine 13kg LPG gas cylinder conforming to KEBS KS 1938 standard. Factory sealed with tamper-proof security cap. Includes free doorstep leak check and digital scale weighing.',
            'specs_json': json.dumps({'capacity': '13kg', 'valve': '20mm quick-fit', 'tare': '15.2kg', 'burn_time': '2-3 months', 'epra_sealed': True})
        },
        {
            'sku': 'GAS-50KG-CYL',
            'title': '50kg Commercial Industrial Gas Cylinder',
            'category': 'lpg_gas',
            'brand': 'Reign Gas',
            'price': 11500.0,
            'original_price': 12500.0,
            'cost_price': 9800.0,
            'image': 'assets/img/gas/50kg.jpg',
            'stock': 20,
            'badge': 'COMMERCIAL',
            'short_description': '50kg heavy-duty industrial gas cylinder for hotels, restaurants, bakeries, and schools.',
            'full_description': 'High-capacity 50kg industrial LPG cylinder with dual lock safety valve and heavy gauge steel construction. High volume continuous blue flame output.',
            'specs_json': json.dumps({'capacity': '50kg', 'valve': 'Industrial dual-lock', 'tare': '42.0kg', 'burn_time': 'High output continuous', 'epra_sealed': True})
        },
        {
            'sku': 'GAS-FIT-REG',
            'title': 'EPRA Safety Low-Pressure Gas Regulator (20mm)',
            'category': 'lpg_gas',
            'brand': 'Reign Safety',
            'price': 850.0,
            'original_price': 1100.0,
            'cost_price': 550.0,
            'image': 'assets/img/gas/regulator.jpg',
            'stock': 100,
            'badge': 'SAFETY CERTIFIED',
            'short_description': 'Certified 20mm click-on low-pressure regulator with automatic excess flow shut-off.',
            'full_description': 'EPRA certified 20mm click-on gas regulator designed for 6kg and 13kg cylinders. Features automatic leak protection and solid brass internal components.',
            'specs_json': json.dumps({'outlet_pressure': '28-30 mbar', 'fitting': '20mm click-on', 'standard': 'KEBS certified'})
        },
        {
            'sku': 'GAS-FIT-HOSE',
            'title': '1.5m Reinforced Safety LPG Gas Hose',
            'category': 'lpg_gas',
            'brand': 'Reign Safety',
            'price': 350.0,
            'original_price': 500.0,
            'cost_price': 200.0,
            'image': 'assets/img/gas/hose.jpg',
            'stock': 150,
            'badge': 'SAFETY TESTED',
            'short_description': '3-layer flame retardant reinforced orange gas hose for stoves and cookers.',
            'full_description': 'Heavy-duty 1.5 meter flexible rubber gas hose reinforced with high tensile synthetic yarn. Oil, weather, and flame resistant.',
            'specs_json': json.dumps({'length': '1.5 meters', 'layers': '3-layer reinforced', 'diameter': '8mm internal'})
        },
        {
            'sku': 'GAS-FIT-CLAMP',
            'title': 'Stainless Steel Butterfly Hose Clamps (Pack of 2)',
            'category': 'lpg_gas',
            'brand': 'Reign Safety',
            'price': 120.0,
            'original_price': 200.0,
            'cost_price': 60.0,
            'image': 'assets/img/gas/clamps.jpg',
            'stock': 200,
            'badge': 'LEAK PROOF',
            'short_description': 'Stainless steel butterfly key clips for tight, tool-free leak-proof hose connection.',
            'full_description': 'Pack of 2 heavy-duty stainless steel butterfly key hose clamps. Hand-tightenable for secure, leak-proof fitting onto gas regulator and stove inlet.',
            'specs_json': json.dumps({'pack_size': '2 pieces', 'material': 'Stainless steel', 'feature': 'Hand butterfly wing key'})
        },
        {
            'sku': 'GAS-FIT-BURNER',
            'title': '6kg High-Heat Cast Iron Burner Top & Pot Stand',
            'category': 'lpg_gas',
            'brand': 'Reign Safety',
            'price': 650.0,
            'original_price': 850.0,
            'cost_price': 400.0,
            'image': 'assets/img/gas/burner.jpg',
            'stock': 60,
            'badge': 'HEAVY DUTY',
            'short_description': 'Heavy cast iron blue flame burner top with integrated wide pan support for 6kg cylinders.',
            'full_description': 'High thermal efficiency cast iron burner top engineered for 6kg compact gas cylinders. Blue flame combustion without soot, supporting cookware up to 20kg.',
            'specs_json': json.dumps({'fit': 'Direct screw-on for 6kg', 'material': 'Heavy duty cast iron', 'flame': 'High heat blue flame'})
        }
    ]

    for itm in items:
        p = Product.query.filter_by(sku=itm['sku']).first()
        if not p:
            p = Product(id=uuid.uuid4(), sku=itm['sku'])
            db.session.add(p)
        p.title = itm['title']
        p.category = itm['category']
        p.brand = itm['brand']
        p.price = itm['price']
        p.original_price = itm['original_price']
        p.cost_price = itm['cost_price']
        p.image = itm['image']
        p.stock = itm['stock']
        p.in_stock = True
        p.status = 'In Stock'
        p.badge = itm['badge']
        p.short_description = itm['short_description']
        p.full_description = itm['full_description']
        p.specs_json = itm['specs_json']
        print(f"Saved catalog product: [{p.sku}] {p.title} -> {p.image}")

    oryx = Product.query.filter_by(sku='ORYX-13KG').first()
    if oryx:
        oryx.image = 'assets/img/gas/13kg.jpg'
        oryx.category = 'lpg_gas'
        print("Updated ORYX-13KG image")

    db.session.commit()
    print("SUCCESS: All gas cylinders and fittings successfully committed to PostgreSQL database!")
