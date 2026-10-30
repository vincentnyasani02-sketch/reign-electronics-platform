import json
from datetime import datetime, timedelta
from app import create_app, db
from app.models.category import Category
from app.models.product import Product
from app.models.user import User
from app.models.order import Order, OrderItem
from app.models.payment import PaymentTransaction
from app.models.lpg import LpgCylinder
from app.models.branch import StoreBranch
from app.models.repair import RepairTicket
from app.models.rider import RiderProfile, RiderTripLog
from app.models.contact import ContactMessage

def seed_database():
    app = create_app()
    with app.app_context():
        print(f"[*] Initializing professional database schema on: {app.config['DB_ENGINE']}")
        db.create_all()

        # ---------------------------------------------------------
        # 1. STORE BRANCHES & REGIONAL HUBS
        # ---------------------------------------------------------
        if StoreBranch.query.count() == 0:
            print("[+] Seeding enterprise store branches and refill depots...")
            branches = [
                StoreBranch(
                    id="BRANCH-MOLO",
                    code="MOLO-HQ",
                    name="Reign Electronics & Mali Mali (Molo Flagship & Central Refill Depot)",
                    county="Nakuru",
                    town="Molo",
                    address="Posta Road, Opposite Total Petrol Station, Molo Town",
                    phone="+254 712 345 678",
                    email="molo.hq@reignshop.com",
                    is_depot=True,
                    is_active=True,
                    latitude=-0.2472,
                    longitude=35.7330
                ),
                StoreBranch(
                    id="BRANCH-NAIROBI",
                    code="NBO-CBD",
                    name="Reign Tech Plaza (Nairobi Experience Center)",
                    county="Nairobi",
                    town="Nairobi CBD",
                    address="Reign Plaza, 48 Tech Avenue, Nairobi Central",
                    phone="+254 700 888 999",
                    email="nairobi@reignshop.com",
                    is_depot=False,
                    is_active=True,
                    latitude=-1.286389,
                    longitude=36.817223
                ),
                StoreBranch(
                    id="BRANCH-NAKURU",
                    code="NKR-EXPRESS",
                    name="Reign Express Logistics Station (Nakuru Depot)",
                    county="Nakuru",
                    town="Nakuru",
                    address="Kenyatta Avenue, Near Gate House, Nakuru City",
                    phone="+254 722 555 444",
                    email="nakuru@reignshop.com",
                    is_depot=True,
                    is_active=True,
                    latitude=-0.3031,
                    longitude=36.0800
                )
            ]
            db.session.add_all(branches)
            db.session.commit()

        # ---------------------------------------------------------
        # 2. CATEGORIES HIERARCHY
        # ---------------------------------------------------------
        if Category.query.count() == 0:
            print("[+] Seeding 8 product categories...")
            categories = [
                Category(
                    id="cat-computing",
                    slug="computing",
                    name="Computing & Laptops",
                    icon="bi-laptop",
                    image="https://images.unsplash.com/photo-1496181133206-80ce9b88a853?auto=format&fit=crop&w=800&q=80",
                    description="Performance laptops, ultrabooks, creator rigs, desktop workstations and genuine accessories.",
                    display_order=1
                ),
                Category(
                    id="cat-audio",
                    slug="audio",
                    name="Audio & Sound Systems",
                    icon="bi-headphones",
                    image="https://images.unsplash.com/photo-1546435770-a3e426bf472b?auto=format&fit=crop&w=800&q=80",
                    description="Studio headphones, wireless ANC headsets, cinema soundbars and waterproof party boomboxes.",
                    display_order=2
                ),
                Category(
                    id="cat-smart-home",
                    slug="smart-home",
                    name="Smart Home & Security",
                    icon="bi-shield-check",
                    image="https://images.unsplash.com/photo-1558002038-1055907df827?auto=format&fit=crop&w=800&q=80",
                    description="Solar 4K AI CCTV cameras, biometric door deadbolts, smart ambient lights and motion sensors.",
                    display_order=3
                ),
                Category(
                    id="cat-appliances",
                    slug="appliances",
                    name="Kitchen & Modern Appliances",
                    icon="bi-egg-fried",
                    image="https://images.unsplash.com/photo-1556911220-e15b29be8c8f?auto=format&fit=crop&w=800&q=80",
                    description="Digital dual-zone air fryers, nutrient extractors, inverter refrigerators and water purifiers.",
                    display_order=4
                ),
                Category(
                    id="cat-gaming",
                    slug="gaming",
                    name="Gaming Gear & Consoles",
                    icon="bi-controller",
                    image="https://images.unsplash.com/photo-1585386959984-a4155224a1ad?auto=format&fit=crop&w=800&q=80",
                    description="High-tier consoles, mechanical RGB keyboards, racing simulation wheels and gaming peripherals.",
                    display_order=5
                ),
                Category(
                    id="cat-lpg",
                    slug="lpg-gas",
                    name="Express LPG Gas & Refills",
                    icon="bi-fire",
                    image="https://images.unsplash.com/photo-1585338107529-13afc5f02586?auto=format&fit=crop&w=800&q=80",
                    description="Certified Total, K-Gas, Afrigas, Rubis & ProGas cylinders. 15-minute doorstep delivery & exchange.",
                    display_order=6
                ),
                Category(
                    id="cat-mali-mali",
                    slug="mali-mali",
                    name="Mali Mali Household Essentials",
                    icon="bi-basket3",
                    image="https://images.unsplash.com/photo-1584269600464-37b1b58a9fe7?auto=format&fit=crop&w=800&q=80",
                    description="Granite non-stick cookware sets, vacuum thermal flasks, stainless steel storage and homeware.",
                    display_order=7
                ),
                Category(
                    id="cat-hardware",
                    slug="hardware-tools",
                    name="Hardware, Power & Tech Tools",
                    icon="bi-tools",
                    image="https://images.unsplash.com/photo-1581092160607-ee22621dd758?auto=format&fit=crop&w=800&q=80",
                    description="PD fast-charging power banks, digital soldering stations, diagnostic multimeters & heavy cables.",
                    display_order=8
                )
            ]
            db.session.add_all(categories)
            db.session.commit()

        # ---------------------------------------------------------
        # 3. USERS (Multi-Role Enterprise Directory)
        # ---------------------------------------------------------
        if User.query.count() == 0:
            print("[+] Seeding enterprise multi-role user accounts...")
            admin = User(
                id="USR-ADMIN",
                name="Vincent K. (System Admin)",
                email="admin@reignshop.com",
                phone="+254 700 000 000",
                role="admin",
                delivery_address="Reign Electronics HQ, Posta Road, Molo"
            )
            admin.set_password("admin123")

            customer = User(
                id="USR-001",
                name="Vincent Nyasani",
                email="vincent@reignshop.com",
                phone="+254 712 345 678",
                role="customer",
                delivery_address="Posta Road, Molo Town, Nakuru County, Kenya",
                loyalty_points=450,
                total_orders=5,
                active_repairs=1
            )
            customer.set_password("password123")

            customer2 = User(
                id="USR-002",
                name="Beatrice Wanjiku",
                email="beatrice@example.com",
                phone="+254 722 112 233",
                role="customer",
                delivery_address="Milimani Estate, Nakuru City",
                loyalty_points=180,
                total_orders=3,
                active_repairs=0
            )
            customer2.set_password("password123")

            tech = User(
                id="USR-TECH-01",
                name="Marcus Vance (Lead Tech)",
                email="tech@reignshop.com",
                phone="+254 733 445 566",
                role="technician",
                delivery_address="Reign Hardware Diagnostic Lab, Molo"
            )
            tech.set_password("tech123")

            rider_user1 = User(
                id="USR-RIDER-801",
                name="Samson Kimani",
                email="rider@reignshop.com",
                phone="+254 712 900 800",
                role="rider",
                delivery_address="Molo Central Depot Base"
            )
            rider_user1.set_password("rider123")

            rider_user2 = User(
                id="USR-RIDER-802",
                name="Brian Kiprono",
                email="rider2@reignshop.com",
                phone="+254 728 444 333",
                role="rider",
                delivery_address="Nakuru Express Hub Base"
            )
            rider_user2.set_password("rider123")

            cashier = User(
                id="USR-POS-01",
                name="Alice Chepkoech (Cashier)",
                email="cashier@reignshop.com",
                phone="+254 711 777 666",
                role="pos_clerk",
                delivery_address="Reign Storefront POS Terminal 1"
            )
            cashier.set_password("cashier123")

            db.session.add_all([admin, customer, customer2, tech, rider_user1, rider_user2, cashier])
            db.session.commit()

        # ---------------------------------------------------------
        # 4. RIDER PROFILES & TELEMETRY
        # ---------------------------------------------------------
        if RiderProfile.query.count() == 0:
            print("[+] Seeding active rider fleet profiles...")
            riders = [
                RiderProfile(
                    id="RDR-801",
                    user_id="USR-RIDER-801",
                    name="Samson Kimani",
                    phone="+254 712 900 800",
                    vehicle_type="Motorcycle",
                    vehicle_plate="KMDF 492X (Honda Ace 125)",
                    license_number="DL-NKU-7821",
                    depot_base="Molo Central Depot",
                    rating=4.9,
                    completed_trips=142,
                    today_earnings=3400.0,
                    total_earnings=78500.0,
                    is_online=True,
                    current_lat=-0.2472,
                    current_lng=35.7330
                ),
                RiderProfile(
                    id="RDR-802",
                    user_id="USR-RIDER-802",
                    name="Brian Kiprono",
                    phone="+254 728 444 333",
                    vehicle_type="Motorcycle",
                    vehicle_plate="KMDG 118Z (Boxer 150)",
                    license_number="DL-NKU-9041",
                    depot_base="Nakuru Express Depot",
                    rating=4.85,
                    completed_trips=98,
                    today_earnings=2600.0,
                    total_earnings=52300.0,
                    is_online=True,
                    current_lat=-0.3031,
                    current_lng=36.0800
                )
            ]
            db.session.add_all(riders)
            db.session.commit()

        # ---------------------------------------------------------
        # 5. ENTERPRISE PRODUCTS CATALOG (25+ Detailed Items)
        # ---------------------------------------------------------
        if Product.query.count() < 10:
            print("[+] Seeding 25+ products across all 8 enterprise categories...")
            products = [
                # --- Computing ---
                Product(
                    id="prod-1",
                    sku="REG-X16-PRO",
                    title='Apex Blade Pro 16" OLED Laptop',
                    category="Computing",
                    category_id="cat-computing",
                    brand="Reign Apex",
                    barcode="793573010011",
                    price=145000.0,
                    original_price=165000.0,
                    cost_price=120000.0,
                    stock=24,
                    in_stock=True,
                    status="In Stock",
                    image="https://images.unsplash.com/photo-1517336714731-489689fd1ca8?auto=format&fit=crop&w=600&q=80",
                    rating=4.9,
                    reviews_count=184,
                    badge="Best Seller",
                    warranty_months=24,
                    weight_kg=2.1,
                    is_featured=True,
                    short_description='16" 3.2K OLED 120Hz, Intel Core Ultra 9, 32GB RAM, 1TB NVMe, RTX 4070',
                    full_description="Flagship creator and gaming laptop engineered for precision, uncompromising speed, and thermal mastery.",
                    specs_json=json.dumps({"Display": "16-inch 3.2K OLED 120Hz", "Processor": "Intel Core Ultra 9 185H", "RAM": "32GB LPDDR5X", "Storage": "1TB Gen4 NVMe", "GPU": "RTX 4070 8GB GDDR6"}),
                    sales=184
                ),
                Product(
                    id="prod-2",
                    sku="REG-QC14-SLIM",
                    title='Quantum Core Ultra 14" Slimbook',
                    category="Computing",
                    category_id="cat-computing",
                    brand="Reign Quantum",
                    barcode="793573010028",
                    price=98000.0,
                    original_price=112000.0,
                    cost_price=80000.0,
                    stock=18,
                    in_stock=True,
                    status="In Stock",
                    image="https://images.unsplash.com/photo-1496181133206-80ce9b88a853?auto=format&fit=crop&w=600&q=80",
                    rating=4.8,
                    reviews_count=92,
                    badge="Popular",
                    warranty_months=12,
                    weight_kg=1.3,
                    is_featured=True,
                    short_description='14" 2.8K IPS, Intel Core i7 13th Gen, 16GB DDR5, 512GB NVMe, All-day Battery',
                    full_description="Ultralight magnesium alloy body offering 14 hours battery life for executives, engineers, and developers.",
                    specs_json=json.dumps({"Display": "14-inch 2.8K 90Hz", "Processor": "Intel Core i7-1360P", "RAM": "16GB LPDDR5", "Storage": "512GB NVMe", "Battery": "70Wh (14 hrs)"}),
                    sales=92
                ),
                Product(
                    id="prod-3",
                    sku="REG-TITAN-DESK",
                    title="Reign Titan Studio Workstation Desktop",
                    category="Computing",
                    category_id="cat-computing",
                    brand="Reign Custom",
                    barcode="793573010035",
                    price=185000.0,
                    original_price=205000.0,
                    cost_price=150000.0,
                    stock=8,
                    in_stock=True,
                    status="In Stock",
                    image="https://images.unsplash.com/photo-1587831990711-23ca6441447b?auto=format&fit=crop&w=600&q=80",
                    rating=4.95,
                    reviews_count=41,
                    badge="Creator Pro",
                    warranty_months=36,
                    weight_kg=12.5,
                    short_description="AMD Ryzen 9 7900X, 64GB DDR5, 2TB Gen4 SSD, RTX 4080 Super 16GB, Liquid Cooled",
                    full_description="Architectural CAD, 3D render, and AI model workstation with custom silent loop liquid cooling.",
                    specs_json=json.dumps({"CPU": "AMD Ryzen 9 7900X (12C/24T)", "RAM": "64GB DDR5 6000MHz", "GPU": "Nvidia RTX 4080 Super 16GB", "Storage": "2TB NVMe M.2"}),
                    sales=41
                ),
                Product(
                    id="prod-4",
                    sku="REG-PROTAB-11",
                    title='ProTab Elite 11" 2K Tablet with Active Stylus',
                    category="Computing",
                    category_id="cat-computing",
                    brand="Reign Tab",
                    barcode="793573010042",
                    price=52000.0,
                    original_price=58000.0,
                    cost_price=42000.0,
                    stock=30,
                    in_stock=True,
                    status="In Stock",
                    image="https://images.unsplash.com/photo-1544244015-0df4b3ffc6b0?auto=format&fit=crop&w=600&q=80",
                    rating=4.7,
                    reviews_count=73,
                    badge="Student Special",
                    warranty_months=12,
                    weight_kg=0.55,
                    short_description='11" 2.5K 120Hz, 8GB RAM, 256GB Storage, 4G LTE SIM slot, Magnetic Stylus included',
                    full_description="Ideal digital companion for sketching, university note-taking, and mobile spreadsheets.",
                    specs_json=json.dumps({"Screen": "11-inch 2560x1600 120Hz", "Connectivity": "4G LTE + WiFi 6", "RAM": "8GB", "Storage": "256GB UFS 3.1"}),
                    sales=73
                ),

                # --- Audio ---
                Product(
                    id="prod-5",
                    sku="REG-ECH-ULTRA",
                    title="EchoPulse Ultra Wireless Headset",
                    category="Audio",
                    category_id="cat-audio",
                    brand="EchoPulse",
                    barcode="793573020010",
                    price=28500.0,
                    original_price=32000.0,
                    cost_price=22000.0,
                    stock=35,
                    in_stock=True,
                    status="In Stock",
                    image="https://images.unsplash.com/photo-1505740420928-5e560c06d30e?auto=format&fit=crop&w=600&q=80",
                    rating=4.8,
                    reviews_count=210,
                    badge="Hot Deal",
                    warranty_months=12,
                    weight_kg=0.28,
                    is_featured=True,
                    short_description="Hybrid Active Noise Cancellation, 40mm Beryllium Drivers, 50-hour Playtime, Spatial Audio",
                    full_description="Audiophile-grade studio acoustic profiling engineered for pure acoustic clarity and immersive bass.",
                    specs_json=json.dumps({"Noise Cancellation": "Hybrid ANC up to -42dB", "Driver": "40mm Beryllium", "Battery": "50 Hours (Fast USB-C)", "Codec": "LDAC, AAC, SBC"}),
                    sales=210
                ),
                Product(
                    id="prod-6",
                    sku="REG-BASS-51",
                    title="BassForge Cinema 5.1 Wireless Soundbar System",
                    category="Audio",
                    category_id="cat-audio",
                    brand="BassForge",
                    barcode="793573020027",
                    price=42000.0,
                    original_price=48000.0,
                    cost_price=33000.0,
                    stock=14,
                    in_stock=True,
                    status="In Stock",
                    image="https://images.unsplash.com/photo-1545454675-3531b543be5d?auto=format&fit=crop&w=600&q=80",
                    rating=4.9,
                    reviews_count=88,
                    badge="Home Theater",
                    warranty_months=24,
                    weight_kg=8.5,
                    short_description="450W RMS Output, 8\" Wireless Down-Firing Subwoofer, Dolby Atmos, HDMI eARC, Bluetooth 5.3",
                    full_description="Transforms your living room into an IMAX theater with room-shaking low frequencies and dedicated center dialogue channel.",
                    specs_json=json.dumps({"Total Power": "450W RMS", "Subwoofer": "8-inch Wireless 200W", "Decoding": "Dolby Atmos & DTS:X", "Inputs": "HDMI eARC, Optical, BT 5.3"}),
                    sales=88
                ),
                Product(
                    id="prod-7",
                    sku="REG-BOOM-IP67",
                    title="SoundStream Rugged Party Boombox IP67",
                    category="Audio",
                    category_id="cat-audio",
                    brand="SoundStream",
                    barcode="793573020034",
                    price=14500.0,
                    original_price=17000.0,
                    cost_price=10500.0,
                    stock=40,
                    in_stock=True,
                    status="In Stock",
                    image="https://images.unsplash.com/photo-1546435770-a3e426bf472b?auto=format&fit=crop&w=600&q=80",
                    rating=4.75,
                    reviews_count=145,
                    badge="Waterproof",
                    warranty_months=12,
                    weight_kg=2.4,
                    short_description="80W Bass Boost, Floating Waterproof IP67, RGB Beat-Sync Lighting, 24h Power Bank Function",
                    full_description="Outdoor party speaker built to handle dust, rain, pool immersion, with dual passive radiators.",
                    specs_json=json.dumps({"Power": "80W Dual Tweeter + Woofer", "Waterproof": "IP67 Floating", "Battery": "10400mAh (24h play)", "Weight": "2.4kg"}),
                    sales=145
                ),

                # --- Smart Home & Security ---
                Product(
                    id="prod-8",
                    sku="REG-SENTINEL-4K",
                    title="Sentinel 360° AI Solar 4K Security Camera",
                    category="Smart Home",
                    category_id="cat-smart-home",
                    brand="Sentinel Tech",
                    barcode="793573030019",
                    price=18900.0,
                    original_price=22000.0,
                    cost_price=14000.0,
                    stock=22,
                    in_stock=True,
                    status="In Stock",
                    image="https://images.unsplash.com/photo-1557597774-9d273605dfa9?auto=format&fit=crop&w=600&q=80",
                    rating=4.88,
                    reviews_count=67,
                    badge="Solar Powered",
                    warranty_months=24,
                    weight_kg=1.8,
                    is_featured=True,
                    short_description="4K Ultra-HD, 360° Pan-Tilt Auto Human Tracking, Color Night Vision, 4G SIM & Solar Continuous Power",
                    full_description="Autonomous perimeter security with smart PIR human and vehicle detection, two-way audio siren, zero grid power needed.",
                    specs_json=json.dumps({"Resolution": "4K 8MP (3840x2160)", "Power": "12W Solar Panel + 18000mAh Battery", "Connectivity": "4G LTE SIM + 2.4GHz WiFi", "Night Vision": "Full Color Spotlight 30m"}),
                    sales=67
                ),
                Product(
                    id="prod-9",
                    sku="REG-SECLOCK-BIO",
                    title="SecureLock Biometric Smart Deadbolt with Camera",
                    category="Smart Home",
                    category_id="cat-smart-home",
                    brand="SecureLock",
                    barcode="793573030026",
                    price=16500.0,
                    original_price=19500.0,
                    cost_price=12500.0,
                    stock=15,
                    in_stock=True,
                    status="In Stock",
                    image="https://images.unsplash.com/photo-1558002038-1055907df827?auto=format&fit=crop&w=600&q=80",
                    rating=4.92,
                    reviews_count=53,
                    badge="Top Security",
                    warranty_months=24,
                    weight_kg=2.2,
                    short_description="Fingerprint, PIN, RFID Card, App Remote Unlock, Built-in Video Doorbell & Anti-Peeping Keypad",
                    full_description="Commercial-grade zinc alloy smart door lock with instant phone notification and guest temporary passcodes.",
                    specs_json=json.dumps({"Unlock Methods": "Biometric, PIN, NFC Card, Tuya App, Physical Key", "Battery": "8x AA (12 Months)", "Body": "Reinforced 304 Stainless"}),
                    sales=53
                ),

                # --- Kitchen & Appliances ---
                Product(
                    id="prod-10",
                    sku="REG-VORTEX-85",
                    title="Vortex Dual-Zone Digital Air Fryer 8.5L",
                    category="Appliances",
                    category_id="cat-appliances",
                    brand="Vortex Kitchen",
                    barcode="793573040018",
                    price=15800.0,
                    original_price=18500.0,
                    cost_price=11800.0,
                    stock=28,
                    in_stock=True,
                    status="In Stock",
                    image="https://images.unsplash.com/photo-1556911220-e15b29be8c8f?auto=format&fit=crop&w=600&q=80",
                    rating=4.86,
                    reviews_count=132,
                    badge="Energy Saver",
                    warranty_months=12,
                    weight_kg=6.4,
                    short_description="8.5 Liters Dual Independent Baskets, 2400W Rapid Crisp, 10 Smart Presets, Sync Cook Technology",
                    full_description="Cook two different dishes at two different temperatures simultaneously with 85% less oil than traditional deep frying.",
                    specs_json=json.dumps({"Capacity": "8.5L (4.25L + 4.25L)", "Power": "2400W Rapid Circulate", "Presets": "Air Fry, Roast, Broil, Dehydrate, Reheat"}),
                    sales=132
                ),
                Product(
                    id="prod-11",
                    sku="REG-NUTRI-1200",
                    title="PowerBlend Nutri-Extractor 1200W Commercial",
                    category="Appliances",
                    category_id="cat-appliances",
                    brand="PowerBlend",
                    barcode="793573040025",
                    price=8500.0,
                    original_price=10500.0,
                    cost_price=6200.0,
                    stock=45,
                    in_stock=True,
                    status="In Stock",
                    image="https://images.unsplash.com/photo-1570222094114-d054a817e56b?auto=format&fit=crop&w=600&q=80",
                    rating=4.78,
                    reviews_count=98,
                    badge="Kitchen Must-Have",
                    warranty_months=12,
                    weight_kg=3.1,
                    short_description="1200W Pure Copper Motor, 6-Wing Stainless Blades, 2L BPA-Free Tritan Pitcher, Ice Crusher",
                    full_description="High-velocity heavy duty blender capable of crushing whole grains, ice blocks, and leafy greens in 30 seconds.",
                    specs_json=json.dumps({"Motor": "1200W High Torque", "Speed": "28,000 RPM", "Pitcher": "2.0L Unbreakable Tritan"}),
                    sales=98
                ),

                # --- Gaming ---
                Product(
                    id="prod-12",
                    sku="REG-PHANTOM-X",
                    title="Reign Phantom X Next-Gen Gaming Console 1TB",
                    category="Gaming",
                    category_id="cat-gaming",
                    brand="Reign Gaming",
                    barcode="793573050017",
                    price=68000.0,
                    original_price=75000.0,
                    cost_price=58000.0,
                    stock=12,
                    in_stock=True,
                    status="In Stock",
                    image="https://images.unsplash.com/photo-1606813907291-d86efa9b94db?auto=format&fit=crop&w=600&q=80",
                    rating=4.96,
                    reviews_count=178,
                    badge="Ultra HD 4K",
                    warranty_months=24,
                    weight_kg=4.2,
                    is_featured=True,
                    short_description="4K 120FPS Gaming, 1TB Custom Gen4 SSD, Dual Haptic Controller included, Ray Tracing",
                    full_description="Experience unprecedented load speeds and photorealistic graphics with customized AMD RDNA3 computing architecture.",
                    specs_json=json.dumps({"Resolution": "True 4K up to 120Hz", "Storage": "1TB Custom NVMe", "Audio": "Tempest 3D Sound", "Controllers": "2x Haptic Wireless"}),
                    sales=178
                ),
                Product(
                    id="prod-13",
                    sku="REG-TURBO-WHEEL",
                    title="TurboDrive Dual-Force Racing Wheel & Pedals",
                    category="Gaming",
                    category_id="cat-gaming",
                    brand="TurboDrive",
                    barcode="793573050024",
                    price=34000.0,
                    original_price=39000.0,
                    cost_price=27000.0,
                    stock=9,
                    in_stock=True,
                    status="In Stock",
                    image="https://images.unsplash.com/photo-1585386959984-a4155224a1ad?auto=format&fit=crop&w=600&q=80",
                    rating=4.91,
                    reviews_count=44,
                    badge="Simulation Grade",
                    warranty_months=12,
                    weight_kg=7.2,
                    short_description="900° Dual-Motor Force Feedback, Hand-Stitched Leather Wheel, 3-Pedal Stainless Assembly",
                    full_description="Precision racing telemetry simulator compatible with PC, PlayStation, and Xbox for genuine road feel.",
                    specs_json=json.dumps({"Rotation": "900 degrees lock-to-lock", "Motor": "Dual Motor Helical Gearing", "Pedals": "Throttle, Pressure-Sensitive Brake, Clutch"}),
                    sales=44
                ),

                # --- Express LPG Gas ---
                Product(
                    id="prod-14",
                    sku="LPG-TOT-13KG-REF",
                    title="TotalEnergies 13kg LPG Gas (Refill Exchange)",
                    category="LPG Gas",
                    category_id="cat-lpg",
                    brand="TotalEnergies",
                    barcode="793573060016",
                    price=3200.0,
                    original_price=3400.0,
                    cost_price=2700.0,
                    stock=85,
                    in_stock=True,
                    status="In Stock",
                    image="https://images.unsplash.com/photo-1585338107529-13afc5f02586?auto=format&fit=crop&w=600&q=80",
                    rating=4.95,
                    reviews_count=420,
                    badge="15-Min Express",
                    warranty_months=0,
                    weight_kg=27.5,
                    is_featured=True,
                    short_description="Standard 13kg Empty Cylinder Exchange, Safety Valve Inspected, Express Doorstep Dispatch",
                    full_description="Genuine Total gas refill with safety shrink seal. Includes free hose leak check by certified delivery rider.",
                    specs_json=json.dumps({"Gas Type": "Liquefied Petroleum Gas (Propane/Butane)", "Net Weight": "13.0 kg", "Gross Weight": "approx. 27.5 kg", "Valve": "Standard 20mm Quick-On"}),
                    sales=420
                ),
                Product(
                    id="prod-15",
                    sku="LPG-TOT-13KG-COM",
                    title="TotalEnergies 13kg Complete Cylinder + Gas + Regulator Kit",
                    category="LPG Gas",
                    category_id="cat-lpg",
                    brand="TotalEnergies",
                    barcode="793573060023",
                    price=8900.0,
                    original_price=9600.0,
                    cost_price=7400.0,
                    stock=35,
                    in_stock=True,
                    status="In Stock",
                    image="https://images.unsplash.com/photo-1585338107529-13afc5f02586?auto=format&fit=crop&w=600&q=80",
                    rating=4.94,
                    reviews_count=230,
                    badge="Starter Package",
                    warranty_months=60,
                    weight_kg=27.5,
                    short_description="Brand New 13kg Cylinder, 13kg Gas Full, Low-Pressure Regulator, 2m Certified Hose & 2 Clamps",
                    full_description="Complete setup ready to plug into any domestic stove or cooker. Certified by Kenya Bureau of Standards (KEBS).",
                    specs_json=json.dumps({"Package": "Cylinder + Full Gas + Regulator + Hose + Clamps", "Standard": "KEBS KS 06-897", "Inspection": "Hydrostatically Tested"}),
                    sales=230
                ),
                Product(
                    id="prod-16",
                    sku="LPG-KGAS-6KG-REF",
                    title="K-Gas 6kg Clean Cooking Gas (Refill Exchange)",
                    category="LPG Gas",
                    category_id="cat-lpg",
                    brand="K-Gas",
                    barcode="793573060030",
                    price=1500.0,
                    original_price=1650.0,
                    cost_price=1250.0,
                    stock=95,
                    in_stock=True,
                    status="In Stock",
                    image="https://images.unsplash.com/photo-1585338107529-13afc5f02586?auto=format&fit=crop&w=600&q=80",
                    rating=4.9,
                    reviews_count=510,
                    badge="Most Popular",
                    warranty_months=0,
                    weight_kg=13.5,
                    short_description="6kg Gas Refill Exchange for K-Gas cylinders. Direct express delivery across Molo & Nakuru.",
                    full_description="High-heat blue flame cooking gas refill with verified tamper-proof hologram security seal.",
                    specs_json=json.dumps({"Net Weight": "6.0 kg", "Gross Weight": "approx. 13.5 kg", "Flame": "Clean Smokeless Blue"}),
                    sales=510
                ),
                Product(
                    id="prod-17",
                    sku="LPG-AFRI-13KG-REF",
                    title="Afrigas 13kg Gas (Refill Exchange)",
                    category="LPG Gas",
                    category_id="cat-lpg",
                    brand="Afrigas",
                    barcode="793573060047",
                    price=3150.0,
                    original_price=3350.0,
                    cost_price=2650.0,
                    stock=40,
                    in_stock=True,
                    status="In Stock",
                    image="https://images.unsplash.com/photo-1585338107529-13afc5f02586?auto=format&fit=crop&w=600&q=80",
                    rating=4.88,
                    reviews_count=160,
                    badge="Best Value",
                    warranty_months=0,
                    weight_kg=27.2,
                    short_description="Reliable household 13kg Afrigas refill with certified cylinder weight accuracy guarantee.",
                    full_description="Fast doorstep delivery from Molo Central Depot with rider tare-weight check.",
                    specs_json=json.dumps({"Brand": "Afrigas (Shell)", "Weight": "13.0 kg Net", "Valve": "20mm Quick-On"}),
                    sales=160
                ),
                Product(
                    id="prod-18",
                    sku="LPG-RUBIS-50KG-COM",
                    title="Rubis Energy 50kg Commercial LPG Cylinder + Gas",
                    category="LPG Gas",
                    category_id="cat-lpg",
                    brand="Rubis",
                    barcode="793573060054",
                    price=28000.0,
                    original_price=31000.0,
                    cost_price=23000.0,
                    stock=10,
                    in_stock=True,
                    status="In Stock",
                    image="https://images.unsplash.com/photo-1585338107529-13afc5f02586?auto=format&fit=crop&w=600&q=80",
                    rating=4.95,
                    reviews_count=35,
                    badge="Commercial",
                    warranty_months=60,
                    weight_kg=105.0,
                    short_description="Heavy Industrial 50kg LPG Cylinder for Hotels, Bakeries, Schools and Institutional Kitchens",
                    full_description="High volume commercial LPG supply with specialized pickup van delivery and depot installation assistance.",
                    specs_json=json.dumps({"Net Gas": "50.0 kg", "Use Case": "Bakeries, Commercial Kitchens, Hotels", "Valve": "POL Standard Threaded"}),
                    sales=35
                ),

                # --- Mali Mali Household Essentials ---
                Product(
                    id="prod-19",
                    sku="MM-GRANITE-12PC",
                    title="Granite Non-Stick Induction Cookware 12-Piece Set",
                    category="Mali Mali",
                    category_id="cat-mali-mali",
                    brand="Reign Home",
                    barcode="793573070015",
                    price=11500.0,
                    original_price=13500.0,
                    cost_price=8200.0,
                    stock=25,
                    in_stock=True,
                    status="In Stock",
                    image="https://images.unsplash.com/photo-1584269600464-37b1b58a9fe7?auto=format&fit=crop&w=600&q=80",
                    rating=4.93,
                    reviews_count=112,
                    badge="Mali Mali Favorite",
                    warranty_months=12,
                    weight_kg=7.8,
                    is_featured=True,
                    short_description="Die-Cast Granite Stone Non-Stick, Induction & Gas Compatible, Tempered Glass Lids, Cool-Touch Wooden Handles",
                    full_description="Premium scratch-resistant cookware set consisting of 3 casserole pots, 1 saucepan, 1 deep frypan and cooking utensils.",
                    specs_json=json.dumps({"Pieces": "12-Piece Set", "Coating": "5-Layer German Granite Stone", "Compatibility": "Gas, Induction, Ceramic, Electric"}),
                    sales=112
                ),
                Product(
                    id="prod-20",
                    sku="MM-THERMO-25L",
                    title="Double-Wall Stainless Thermal Vacuum Airpot 2.5L",
                    category="Mali Mali",
                    category_id="cat-mali-mali",
                    brand="ThermaPro",
                    barcode="793573070022",
                    price=3200.0,
                    original_price=3900.0,
                    cost_price=2100.0,
                    stock=50,
                    in_stock=True,
                    status="In Stock",
                    image="https://images.unsplash.com/photo-1517256064527-09c73fc73e38?auto=format&fit=crop&w=600&q=80",
                    rating=4.82,
                    reviews_count=87,
                    badge="24h Hot/Cold",
                    warranty_months=12,
                    weight_kg=1.6,
                    short_description="24-Hour Heat Retention, Food-Grade 304 Stainless Steel, Easy Lever Pump, 360° Swivel Base",
                    full_description="Essential family and hospitality flask keeping tea, coffee, and water piping hot throughout the day.",
                    specs_json=json.dumps({"Capacity": "2.5 Liters", "Insulation": "Double-Wall Vacuum 304 Stainless", "Retention": "24 Hours Hot / 36 Hours Cold"}),
                    sales=87
                ),

                # --- Hardware, Power & Tools ---
                Product(
                    id="prod-21",
                    sku="REG-PWR-30K-65W",
                    title="UltraCharge 30000mAh 65W PD Laptop Power Bank",
                    category="Hardware Tools",
                    category_id="cat-hardware",
                    brand="Reign Power",
                    barcode="793573080014",
                    price=6200.0,
                    original_price=7500.0,
                    cost_price=4400.0,
                    stock=38,
                    in_stock=True,
                    status="In Stock",
                    image="https://images.unsplash.com/photo-1609592426867-0c7f1a92e1b1?auto=format&fit=crop&w=600&q=80",
                    rating=4.89,
                    reviews_count=154,
                    badge="Charges Laptops",
                    warranty_months=12,
                    weight_kg=0.62,
                    is_featured=True,
                    short_description="65W Power Delivery Fast Output, Charges MacBooks & HP/Dell Laptops, 30,000mAh Lithium-Polymer, Digital Display",
                    full_description="Heavy duty portable powerhouse capable of running laptops, routers, and phones during blackouts.",
                    specs_json=json.dumps({"Capacity": "30,000mAh / 111Wh", "USB-C Output": "65W Max PD 3.0", "USB-A Output": "22.5W QC 3.0", "Display": "Digital Battery %"}),
                    sales=154
                ),
                Product(
                    id="prod-22",
                    sku="REG-SOLDER-STN",
                    title="Precision Digital Soldering Station & Tech Repair Toolkit",
                    category="Hardware Tools",
                    category_id="cat-hardware",
                    brand="Reign Tech Tools",
                    barcode="793573080021",
                    price=7800.0,
                    original_price=9200.0,
                    cost_price=5500.0,
                    stock=20,
                    in_stock=True,
                    status="In Stock",
                    image="https://images.unsplash.com/photo-1581092160607-ee22621dd758?auto=format&fit=crop&w=600&q=80",
                    rating=4.94,
                    reviews_count=62,
                    badge="Tech Certified",
                    warranty_months=12,
                    weight_kg=2.3,
                    short_description="80W Rapid Heating Ceramic Element, LED Temperature Display, 115-Piece Magnetic Screwdriver Kit",
                    full_description="Professional electronics repair station used daily by Reign technicians for motherboard rework and diagnostics.",
                    specs_json=json.dumps({"Power": "80W (200°C - 480°C)", "Display": "Digital LCD", "Includes": "Soldering Iron, Stand, Sponge, Solder Sucker, 115 Screwdrivers"}),
                    sales=62
                )
            ]
            db.session.add_all(products)
            db.session.commit()

        # ---------------------------------------------------------
        # 6. SERIAL-NUMBERED LPG CYLINDER PHYSICAL INVENTORY
        # ---------------------------------------------------------
        if LpgCylinder.query.count() == 0:
            print("[+] Seeding physical serial-numbered LPG cylinder fleet...")
            cylinders = [
                LpgCylinder(serial_number="TOT-13KG-88192", brand="Total", size_kg="13kg", status="FULL", tare_weight_kg=14.5, gross_weight_kg=27.5, depot_location="Molo Central Hub & Refill Depot"),
                LpgCylinder(serial_number="TOT-13KG-88193", brand="Total", size_kg="13kg", status="FULL", tare_weight_kg=14.6, gross_weight_kg=27.6, depot_location="Molo Central Hub & Refill Depot"),
                LpgCylinder(serial_number="TOT-13KG-88194", brand="Total", size_kg="13kg", status="IN_TRANSIT", tare_weight_kg=14.4, gross_weight_kg=27.4, depot_location="Rider Transit (Samson Kimani)"),
                LpgCylinder(serial_number="KGAS-6KG-40112", brand="K-Gas", size_kg="6kg", status="FULL", tare_weight_kg=7.2, gross_weight_kg=13.2, depot_location="Molo Central Hub & Refill Depot"),
                LpgCylinder(serial_number="KGAS-6KG-40113", brand="K-Gas", size_kg="6kg", status="FULL", tare_weight_kg=7.1, gross_weight_kg=13.1, depot_location="Molo Central Hub & Refill Depot"),
                LpgCylinder(serial_number="AFRI-13KG-55201", brand="Afrigas", size_kg="13kg", status="FULL", tare_weight_kg=14.8, gross_weight_kg=27.8, depot_location="Nakuru Express Station"),
                LpgCylinder(serial_number="RUBIS-50KG-1004", brand="Rubis", size_kg="50kg", status="FULL", tare_weight_kg=55.0, gross_weight_kg=105.0, depot_location="Molo Central Depot")
            ]
            db.session.add_all(cylinders)
            db.session.commit()

        # ---------------------------------------------------------
        # 7. ORDERS & NORMALIZED ORDER ITEMS
        # ---------------------------------------------------------
        if Order.query.count() == 0:
            print("[+] Seeding normalized orders & order items...")
            
            # Order 1: Laptop flagship purchase
            o1 = Order(
                order_id="REG-8924",
                user_id="USR-001",
                customer_name="Vincent Nyasani",
                customer_email="vincent@reignshop.com",
                customer_phone="+254 712 345 678",
                items_summary='Apex Blade Pro 16" OLED (1x)',
                subtotal_amount=145000.0,
                delivery_fee=0.0,
                total_amount=145000.0,
                payment_method="M-Pesa Express",
                payment_status="Paid",
                payment_reference="NLX8419JK2",
                status="Processing",
                order_type="ecommerce",
                delivery_address="Posta Road, Molo Town",
                customer_lat=-0.2472,
                customer_lng=35.7330,
                created_at=datetime.utcnow() - timedelta(hours=2)
            )
            db.session.add(o1)
            db.session.flush()

            oi1 = OrderItem(
                order_id=o1.id,
                product_id="prod-1",
                product_title='Apex Blade Pro 16" OLED Laptop',
                sku="REG-X16-PRO",
                unit_price=145000.0,
                quantity=1,
                subtotal=145000.0,
                image="https://images.unsplash.com/photo-1517336714731-489689fd1ca8?auto=format&fit=crop&w=400&q=80"
            )
            db.session.add(oi1)

            # Order 2: Audio Gear
            o2 = Order(
                order_id="REG-8923",
                user_id="USR-002",
                customer_name="Beatrice Wanjiku",
                customer_email="beatrice@example.com",
                customer_phone="+254 722 112 233",
                items_summary="EchoPulse Ultra Headset (1x)",
                subtotal_amount=28500.0,
                delivery_fee=200.0,
                total_amount=28700.0,
                payment_method="Credit Card",
                payment_status="Paid",
                payment_reference="TXN-CC-90184",
                status="Shipped",
                order_type="ecommerce",
                delivery_address="Milimani Estate, Nakuru City",
                rider_id="RDR-802",
                rider_status="PICKED_UP",
                created_at=datetime.utcnow() - timedelta(hours=5)
            )
            db.session.add(o2)
            db.session.flush()

            oi2 = OrderItem(
                order_id=o2.id,
                product_id="prod-5",
                product_title="EchoPulse Ultra Wireless Headset",
                sku="REG-ECH-ULTRA",
                unit_price=28500.0,
                quantity=1,
                subtotal=28500.0,
                image="https://images.unsplash.com/photo-1505740420928-5e560c06d30e?auto=format&fit=crop&w=400&q=80"
            )
            db.session.add(oi2)

            # Order 3: Walk-in POS In-Store Sale
            o3 = Order(
                order_id="REG-8922",
                customer_name="Walk-in POS Customer",
                customer_phone="+254 711 000 111",
                items_summary="UltraCharge 30000mAh Power Bank (1x)",
                subtotal_amount=6200.0,
                delivery_fee=0.0,
                total_amount=6200.0,
                payment_method="Cash Counter",
                payment_status="Paid",
                payment_reference="POS-REC-00412",
                status="Delivered",
                order_type="pos",
                delivery_address="Reign Storefront Counter, Molo",
                created_at=datetime.utcnow() - timedelta(hours=7)
            )
            db.session.add(o3)
            db.session.flush()

            oi3 = OrderItem(
                order_id=o3.id,
                product_id="prod-21",
                product_title="UltraCharge 30000mAh 65W PD Laptop Power Bank",
                sku="REG-PWR-30K-65W",
                unit_price=6200.0,
                quantity=1,
                subtotal=6200.0,
                image="https://images.unsplash.com/photo-1609592426867-0c7f1a92e1b1?auto=format&fit=crop&w=400&q=80"
            )
            db.session.add(oi3)

            # Order 4: Express LPG Gas Refill (Rider Dispatch Queue)
            o4 = Order(
                order_id="REG-8921",
                user_id="USR-001",
                customer_name="Vincent Nyasani",
                customer_email="vincent@reignshop.com",
                customer_phone="+254 712 345 678",
                items_summary="Total 13kg LPG Gas Refill Express (1x)",
                subtotal_amount=3200.0,
                delivery_fee=200.0,
                total_amount=3400.0,
                payment_method="M-Pesa Express",
                payment_status="Paid",
                payment_reference="QKX9812M44",
                status="Processing",
                order_type="lpg_delivery",
                cylinder_detail="Total 13kg Refill",
                delivery_address="Posta Road, Molo Doorstep",
                landmark_notes="Green Gate near Shell Petrol Station",
                scheduled_slot="⚡ Express 15-Min",
                rider_id="RDR-801",
                rider_status="INCOMING",
                customer_lat=-0.2472,
                customer_lng=35.7330,
                created_at=datetime.utcnow() - timedelta(minutes=25)
            )
            db.session.add(o4)
            db.session.flush()

            oi4 = OrderItem(
                order_id=o4.id,
                product_id="prod-14",
                product_title="TotalEnergies 13kg LPG Gas (Refill Exchange)",
                sku="LPG-TOT-13KG-REF",
                unit_price=3200.0,
                quantity=1,
                subtotal=3200.0,
                image="https://images.unsplash.com/photo-1585338107529-13afc5f02586?auto=format&fit=crop&w=400&q=80"
            )
            db.session.add(oi4)

            # Order 5: Mali Mali Household essentials
            o5 = Order(
                order_id="REG-8920",
                customer_name="Grace Chebet",
                customer_email="grace@example.com",
                customer_phone="+254 720 998 877",
                items_summary="Granite Cookware Set (1x), Thermal Flask (1x)",
                subtotal_amount=14700.0,
                delivery_fee=200.0,
                total_amount=14900.0,
                payment_method="M-Pesa Express",
                payment_status="Paid",
                payment_reference="PLM4412Z77",
                status="Delivered",
                order_type="ecommerce",
                delivery_address="Elburgon Road, Molo",
                rider_id="RDR-801",
                rider_status="DELIVERED",
                created_at=datetime.utcnow() - timedelta(days=1)
            )
            db.session.add(o5)
            db.session.flush()

            oi5a = OrderItem(
                order_id=o5.id,
                product_id="prod-19",
                product_title="Granite Non-Stick Induction Cookware 12-Piece Set",
                sku="MM-GRANITE-12PC",
                unit_price=11500.0,
                quantity=1,
                subtotal=11500.0,
                image="https://images.unsplash.com/photo-1584269600464-37b1b58a9fe7?auto=format&fit=crop&w=400&q=80"
            )
            oi5b = OrderItem(
                order_id=o5.id,
                product_id="prod-20",
                product_title="Double-Wall Stainless Thermal Vacuum Airpot 2.5L",
                sku="MM-THERMO-25L",
                unit_price=3200.0,
                quantity=1,
                subtotal=3200.0,
                image="https://images.unsplash.com/photo-1517256064527-09c73fc73e38?auto=format&fit=crop&w=400&q=80"
            )
            db.session.add_all([oi5a, oi5b])
            db.session.commit()

        # ---------------------------------------------------------
        # 8. PAYMENT AUDIT TRANSACTIONS
        # ---------------------------------------------------------
        if PaymentTransaction.query.count() == 0:
            print("[+] Seeding payment transaction records...")
            txns = [
                PaymentTransaction(
                    transaction_code="MPESA-NLX8419JK2",
                    order_id=1,
                    user_id="USR-001",
                    amount=145000.0,
                    payment_method="M-Pesa Express",
                    status="SUCCESS",
                    payer_phone="254712345678",
                    payer_name="Vincent Nyasani",
                    checkout_request_id="ws_CO_27102026_011928471",
                    result_desc="The service request is processed successfully."
                ),
                PaymentTransaction(
                    transaction_code="CARD-TXN-90184",
                    order_id=2,
                    user_id="USR-002",
                    amount=28700.0,
                    payment_method="Credit Card",
                    status="SUCCESS",
                    payer_phone="254722112233",
                    payer_name="Beatrice Wanjiku",
                    result_desc="Visa authorization confirmed."
                ),
                PaymentTransaction(
                    transaction_code="MPESA-QKX9812M44",
                    order_id=4,
                    user_id="USR-001",
                    amount=3400.0,
                    payment_method="M-Pesa Express",
                    status="SUCCESS",
                    payer_phone="254712345678",
                    payer_name="Vincent Nyasani",
                    checkout_request_id="ws_CO_27102026_041188392",
                    result_desc="The service request is processed successfully."
                )
            ]
            db.session.add_all(txns)
            db.session.commit()

        # ---------------------------------------------------------
        # 9. HARDWARE DIAGNOSTICS & REPAIR TICKETS
        # ---------------------------------------------------------
        if RepairTicket.query.count() == 0:
            print("[+] Seeding hardware repair diagnostic tickets...")
            repairs = [
                RepairTicket(
                    ticket_id="REP-104",
                    customer_name="Vincent Nyasani",
                    phone="+254 712 345 678",
                    device_name='Dell XPS 15 9520 OLED',
                    device_brand="Dell",
                    serial_number="D982K13L",
                    priority="HIGH",
                    issue_description="No display after power surge, fan spins on max rpm, orange battery LED blinking code 3-2.",
                    diagnostic_findings="Motherboard 19V rail shorted capacitor near primary VRM circuit. Core CPU intact.",
                    technician_name="Marcus Vance",
                    stage="DIAGNOSTIC",
                    estimated_cost=8500.0,
                    notes="Awaiting microscopic circuit inspection and replacement capacitor soldering."
                ),
                RepairTicket(
                    ticket_id="REP-103",
                    customer_name="Kiprono Evans",
                    phone="+254 724 118 990",
                    device_name="MacBook Pro 14 M2 Pro",
                    device_brand="Apple",
                    serial_number="C02FL981MD6R",
                    priority="URGENT",
                    issue_description="Liquid tea spill across spacebar and trackpad. Keyboard keys sticky, trackpad haptic inactive.",
                    diagnostic_findings="Ultrasonic board wash completed. Top case replacement required for full key travel.",
                    technician_name="Marcus Vance",
                    stage="IN_REPAIR",
                    estimated_cost=18500.0,
                    notes="Original replacement top case from Nairobi hub arrived. Currently reassembling."
                ),
                RepairTicket(
                    ticket_id="REP-102",
                    customer_name="Grace Chebet",
                    phone="+254 720 998 877",
                    device_name="HP EliteBook 840 G8",
                    device_brand="HP",
                    serial_number="5CG1489LMQ",
                    priority="NORMAL",
                    issue_description="Frequent thermal throttling and shutdown during Zoom calls. Battery discharging in 45 minutes.",
                    diagnostic_findings="Heatsink fins clogged with lint. Thermal paste completely dried out. Battery health 48%.",
                    technician_name="Marcus Vance",
                    stage="READY_FOR_PICKUP",
                    estimated_cost=6500.0,
                    actual_cost=6500.0,
                    notes="Heatsink ultrasonic-cleaned, Arctic MX-6 paste applied, brand new OEM battery installed. Tested 100%."
                ),
                RepairTicket(
                    ticket_id="REP-101",
                    customer_name="Samuel Karanja",
                    phone="+254 703 551 228",
                    device_name="JBL PartyBox 310 Audio System",
                    device_brand="JBL",
                    serial_number="GG08192841",
                    priority="NORMAL",
                    issue_description="Left channel subwoofer producing heavy distorted static sound at high volumes.",
                    diagnostic_findings="Left amplifier chip blown due to low generator voltage at event. Replaced TPA3255 class-D chip.",
                    technician_name="Marcus Vance",
                    stage="COMPLETED",
                    estimated_cost=9000.0,
                    actual_cost=9000.0,
                    notes="Sound output stress-tested at 100% volume for 4 hours. Customer picked up and warranty issued."
                )
            ]
            db.session.add_all(repairs)
            db.session.commit()

        # ---------------------------------------------------------
        # 10. CONTACT & SUPPORT INQUIRIES
        # ---------------------------------------------------------
        if ContactMessage.query.count() == 0:
            print("[+] Seeding customer support & inquiry messages...")
            messages = [
                ContactMessage(
                    name="Alice Mwangi",
                    email="alice@example.com",
                    phone="+254 712 345 678",
                    topic="order",
                    subject="LPG Refill delivery radius inquiry",
                    message="Hello Reign Team, do you deliver 13kg Total gas refills to Elburgon area outside Molo town?",
                    status="read"
                ),
                ContactMessage(
                    name="David Omondi",
                    email="david@techkenya.co.ke",
                    phone="+254 722 999 111",
                    topic="corporate",
                    subject="Bulk procurement quote for 15 HP laptops",
                    message="We need a formal invoice quote for 15 units of Quantum Core 14-inch laptops for our Nakuru office.",
                    status="unread"
                )
            ]
            db.session.add_all(messages)
        # ---------------------------------------------------------
        # 11. RIDER DISPATCH TRIP LOGS
        # ---------------------------------------------------------
        if RiderTripLog.query.count() == 0:
            print("[+] Seeding rider completed trip history...")
            trips = [
                RiderTripLog(
                    rider_id="RDR-801",
                    order_id="REG-8920",
                    pickup_address="Reign Central Depot, Posta Rd",
                    delivery_address="Elburgon Road, Molo Doorstep",
                    distance_km=4.2,
                    trip_fee=200.0,
                    status="COMPLETED",
                    started_at=datetime.utcnow() - timedelta(days=1, minutes=35),
                    completed_at=datetime.utcnow() - timedelta(days=1, minutes=12)
                ),
                RiderTripLog(
                    rider_id="RDR-801",
                    order_id="REG-8919",
                    pickup_address="Reign Central Depot, Posta Rd",
                    delivery_address="Molo Sub-County Hospital Area",
                    distance_km=2.8,
                    trip_fee=200.0,
                    status="COMPLETED",
                    started_at=datetime.utcnow() - timedelta(days=2, hours=3),
                    completed_at=datetime.utcnow() - timedelta(days=2, hours=2, minutes=40)
                ),
                RiderTripLog(
                    rider_id="RDR-802",
                    order_id="REG-8918",
                    pickup_address="Reign Nakuru Station, Kenyatta Ave",
                    delivery_address="Section 58, Nakuru",
                    distance_km=5.1,
                    trip_fee=250.0,
                    status="COMPLETED",
                    started_at=datetime.utcnow() - timedelta(days=1, hours=5),
                    completed_at=datetime.utcnow() - timedelta(days=1, hours=4, minutes=30)
                )
            ]
            db.session.add_all(trips)
            db.session.commit()

        print("[OK] Professional Enterprise Database successfully built and seeded!")

if __name__ == "__main__":
    seed_database()
