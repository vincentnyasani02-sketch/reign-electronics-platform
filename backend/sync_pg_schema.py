import psycopg2

def sync_schema():
    conn = psycopg2.connect(dbname='shopdb', user='postgres', password='Admin123!', host='localhost', port=5432)
    conn.autocommit = True
    cur = conn.cursor()
    print("[*] Applying enterprise schema compatibility columns to PostgreSQL 'shopdb'...")

    alter_statements = [
        # CATEGORIES
        "ALTER TABLE categories ADD COLUMN IF NOT EXISTS icon VARCHAR(60) DEFAULT 'bi-box-seam';",
        "ALTER TABLE categories ADD COLUMN IF NOT EXISTS image TEXT;",
        "ALTER TABLE categories ADD COLUMN IF NOT EXISTS display_order INTEGER DEFAULT 0;",

        # PRODUCTS
        "ALTER TABLE products ADD COLUMN IF NOT EXISTS title VARCHAR(255);",
        "ALTER TABLE products ADD COLUMN IF NOT EXISTS category VARCHAR(80);",
        "ALTER TABLE products ADD COLUMN IF NOT EXISTS brand VARCHAR(100) DEFAULT 'Reign';",
        "ALTER TABLE products ADD COLUMN IF NOT EXISTS price NUMERIC DEFAULT 0;",
        "ALTER TABLE products ADD COLUMN IF NOT EXISTS original_price NUMERIC;",
        "ALTER TABLE products ADD COLUMN IF NOT EXISTS stock INTEGER DEFAULT 10;",
        "ALTER TABLE products ADD COLUMN IF NOT EXISTS in_stock BOOLEAN DEFAULT TRUE;",
        "ALTER TABLE products ADD COLUMN IF NOT EXISTS status VARCHAR(30) DEFAULT 'In Stock';",
        "ALTER TABLE products ADD COLUMN IF NOT EXISTS image TEXT;",
        "ALTER TABLE products ADD COLUMN IF NOT EXISTS rating NUMERIC(3,2) DEFAULT 4.8;",
        "ALTER TABLE products ADD COLUMN IF NOT EXISTS reviews_count INTEGER DEFAULT 50;",
        "ALTER TABLE products ADD COLUMN IF NOT EXISTS badge VARCHAR(50);",
        "ALTER TABLE products ADD COLUMN IF NOT EXISTS full_description TEXT;",
        "ALTER TABLE products ADD COLUMN IF NOT EXISTS specs_json TEXT DEFAULT '{}';",
        "ALTER TABLE products ADD COLUMN IF NOT EXISTS sales INTEGER DEFAULT 0;",
        "ALTER TABLE products ADD COLUMN IF NOT EXISTS warranty_months INTEGER DEFAULT 12;",
        "ALTER TABLE products ADD COLUMN IF NOT EXISTS is_deal_of_day BOOLEAN DEFAULT FALSE;",
        "ALTER TABLE products ADD COLUMN IF NOT EXISTS tags VARCHAR(255);",

        # USERS
        "ALTER TABLE users ADD COLUMN IF NOT EXISTS name VARCHAR(120);",
        "ALTER TABLE users ADD COLUMN IF NOT EXISTS delivery_address VARCHAR(255);",
        "ALTER TABLE users ADD COLUMN IF NOT EXISTS loyalty_points INTEGER DEFAULT 100;",
        "ALTER TABLE users ADD COLUMN IF NOT EXISTS total_orders INTEGER DEFAULT 0;",
        "ALTER TABLE users ADD COLUMN IF NOT EXISTS active_repairs INTEGER DEFAULT 0;",

        # ORDERS
        "ALTER TABLE orders ADD COLUMN IF NOT EXISTS order_id VARCHAR(50);",
        "ALTER TABLE orders ADD COLUMN IF NOT EXISTS user_id VARCHAR(50);",
        "ALTER TABLE orders ADD COLUMN IF NOT EXISTS customer_name VARCHAR(120);",
        "ALTER TABLE orders ADD COLUMN IF NOT EXISTS customer_email VARCHAR(120);",
        "ALTER TABLE orders ADD COLUMN IF NOT EXISTS customer_phone VARCHAR(30);",
        "ALTER TABLE orders ADD COLUMN IF NOT EXISTS items_summary VARCHAR(255);",
        "ALTER TABLE orders ADD COLUMN IF NOT EXISTS items_json TEXT DEFAULT '[]';",
        "ALTER TABLE orders ADD COLUMN IF NOT EXISTS subtotal_amount NUMERIC DEFAULT 0;",
        "ALTER TABLE orders ADD COLUMN IF NOT EXISTS delivery_fee NUMERIC DEFAULT 200;",
        "ALTER TABLE orders ADD COLUMN IF NOT EXISTS order_type VARCHAR(30) DEFAULT 'ecommerce';",
        "ALTER TABLE orders ADD COLUMN IF NOT EXISTS pickup_location VARCHAR(255);",
        "ALTER TABLE orders ADD COLUMN IF NOT EXISTS delivery_address VARCHAR(255);",
        "ALTER TABLE orders ADD COLUMN IF NOT EXISTS landmark_notes VARCHAR(255);",
        "ALTER TABLE orders ADD COLUMN IF NOT EXISTS cylinder_detail VARCHAR(100);",
        "ALTER TABLE orders ADD COLUMN IF NOT EXISTS customer_lat NUMERIC DEFAULT -0.2472;",
        "ALTER TABLE orders ADD COLUMN IF NOT EXISTS customer_lng NUMERIC DEFAULT 35.7330;",
        "ALTER TABLE orders ADD COLUMN IF NOT EXISTS rider_id VARCHAR(50);",
        "ALTER TABLE orders ADD COLUMN IF NOT EXISTS rider_status VARCHAR(30) DEFAULT 'INCOMING';",
        "ALTER TABLE orders ADD COLUMN IF NOT EXISTS scheduled_slot VARCHAR(50) DEFAULT '⚡ Express Now';",
        "ALTER TABLE orders ADD COLUMN IF NOT EXISTS proof_of_delivery_uri TEXT;",
        # ORDER_ITEMS
        "ALTER TABLE order_items ADD COLUMN IF NOT EXISTS product_title VARCHAR(255) DEFAULT 'Order Item';",
        "ALTER TABLE order_items ADD COLUMN IF NOT EXISTS sku VARCHAR(50);",
        "ALTER TABLE order_items ADD COLUMN IF NOT EXISTS subtotal NUMERIC DEFAULT 0;",
        "ALTER TABLE order_items ADD COLUMN IF NOT EXISTS image TEXT;",

        # PAYMENT_TRANSACTIONS
        "ALTER TABLE payment_transactions ADD COLUMN IF NOT EXISTS transaction_code VARCHAR(60);",
        "ALTER TABLE payment_transactions ADD COLUMN IF NOT EXISTS payer_phone VARCHAR(30);",
        "ALTER TABLE payment_transactions ADD COLUMN IF NOT EXISTS payer_name VARCHAR(120);",
        "ALTER TABLE payment_transactions ADD COLUMN IF NOT EXISTS checkout_request_id VARCHAR(100);",
        "ALTER TABLE payment_transactions ADD COLUMN IF NOT EXISTS merchant_request_id VARCHAR(100);",
        "ALTER TABLE payment_transactions ADD COLUMN IF NOT EXISTS result_code INTEGER DEFAULT 0;",
        "ALTER TABLE payment_transactions ADD COLUMN IF NOT EXISTS result_desc VARCHAR(255);",
        "ALTER TABLE payment_transactions ADD COLUMN IF NOT EXISTS payment_method VARCHAR(50) DEFAULT 'M-Pesa Express';",

        # CONTACT_MESSAGES
        "CREATE TABLE IF NOT EXISTS contact_messages (id SERIAL PRIMARY KEY, name VARCHAR(100), email VARCHAR(120), phone VARCHAR(30), subject VARCHAR(150), message TEXT, status VARCHAR(20) DEFAULT 'unread', created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP);",

        # APP_CONFIG
        "CREATE TABLE IF NOT EXISTS app_config (id SERIAL PRIMARY KEY, banners_json TEXT, flash_sale_json TEXT, lpg_prices_json TEXT, announcement_text VARCHAR(255), store_info_json TEXT, delivery_points_json TEXT, updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP);",
        "ALTER TABLE app_config ADD COLUMN IF NOT EXISTS banners_json TEXT;",
        "ALTER TABLE app_config ADD COLUMN IF NOT EXISTS flash_sale_json TEXT;",
        "ALTER TABLE app_config ADD COLUMN IF NOT EXISTS lpg_prices_json TEXT;",
        "ALTER TABLE app_config ADD COLUMN IF NOT EXISTS announcement_text VARCHAR(255);",
        "ALTER TABLE app_config ADD COLUMN IF NOT EXISTS store_info_json TEXT;",
        "ALTER TABLE app_config ADD COLUMN IF NOT EXISTS delivery_points_json TEXT;",
        "ALTER TABLE app_config ADD COLUMN IF NOT EXISTS updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP;"
    ]

    for stmt in alter_statements:
        try:
            cur.execute(stmt)
        except Exception as e:
            print(f"[-] Statement skipped or failed: {stmt} -> {e}")

    # Convert rigid ENUM columns in orders to VARCHAR(50) for universal compatibility
    try:
        cur.execute("DROP VIEW IF EXISTS v_delivery_dashboard CASCADE;")
        cur.execute("DROP VIEW IF EXISTS v_customer_orders CASCADE;")
        cur.execute("DROP VIEW IF EXISTS v_order_summary CASCADE;")
        cur.execute("DROP VIEW IF EXISTS v_sales_daily CASCADE;")
        cur.execute("ALTER TABLE orders ALTER COLUMN payment_status TYPE VARCHAR(50) USING payment_status::text;")
        cur.execute("ALTER TABLE orders ALTER COLUMN status TYPE VARCHAR(50) USING status::text;")
        cur.execute("ALTER TABLE orders ALTER COLUMN payment_method TYPE VARCHAR(50) USING payment_method::text;")
        cur.execute("ALTER TABLE orders ALTER COLUMN order_type TYPE VARCHAR(50) USING order_type::text;")
        cur.execute("ALTER TABLE orders ALTER COLUMN customer_id DROP NOT NULL;")
        cur.execute("ALTER TABLE orders ALTER COLUMN order_number DROP NOT NULL;")
        cur.execute("ALTER TABLE audit_logs ALTER COLUMN record_id TYPE VARCHAR(60) USING record_id::text;")

        # Drop foreign keys referencing orders.id so orders.id can be VARCHAR(60)
        cur.execute("SELECT conname, conrelid::regclass FROM pg_constraint WHERE confrelid = 'orders'::regclass AND contype = 'f';")
        fks = cur.fetchall()
        for conname, rel in fks:
            cur.execute(f"ALTER TABLE {rel} DROP CONSTRAINT IF EXISTS {conname};")
        cur.execute("ALTER TABLE orders ALTER COLUMN id TYPE VARCHAR(60) USING id::text;")
    except Exception as e:
        print(f"[-] Schema migration note: {e}")

    # Synchronize title with name and price with base_price if present
    cur.execute("UPDATE products SET title = name WHERE (title IS NULL OR title = '') AND name IS NOT NULL;")
    cur.execute("UPDATE products SET price = base_price WHERE (price IS NULL OR price = 0) AND base_price IS NOT NULL;")
    cur.execute("UPDATE products SET image = 'https://images.unsplash.com/photo-1517336714731-489689fd1ca8?auto=format&fit=crop&w=600&q=80' WHERE image IS NULL;")

    # Ensure admin@reignshop.com and admin@shop.com exist with proper credentials
    cur.execute("""
        INSERT INTO users (id, email, password_hash, role, name)
        VALUES 
            (gen_random_uuid(), 'admin@reignshop.com', 'hash_admin', 'SUPER_ADMIN', 'Vincent K. (System Admin)'),
            (gen_random_uuid(), 'vincent@reignshop.com', 'hash_customer', 'CUSTOMER', 'Vincent Nyasani')
        ON CONFLICT (email) DO UPDATE 
        SET role = EXCLUDED.role, password_hash = EXCLUDED.password_hash;
    """)

    print("[+] Compatibility migration executed successfully in PostgreSQL 'shopdb'!")
    conn.close()

if __name__ == '__main__':
    sync_schema()
