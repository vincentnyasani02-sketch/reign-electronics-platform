from app import create_app, db
from sqlalchemy import text

app = create_app()
with app.app_context():
    queries = [
        "ALTER TABLE orders ADD COLUMN IF NOT EXISTS rider_fee FLOAT DEFAULT 150.0;",
        "ALTER TABLE orders ADD COLUMN IF NOT EXISTS return_empty_cylinder BOOLEAN DEFAULT FALSE;",
        "ALTER TABLE orders ADD COLUMN IF NOT EXISTS collect_cash BOOLEAN DEFAULT FALSE;",
        "ALTER TABLE orders ADD COLUMN IF NOT EXISTS cash_amount_to_collect FLOAT DEFAULT 0.0;"
    ]
    with db.engine.connect() as conn:
        for q in queries:
            conn.execute(text(q))
        conn.commit()
        
        # Verify
        res = conn.execute(text("""
            SELECT column_name, data_type, column_default 
            FROM information_schema.columns 
            WHERE table_name = 'orders' 
            AND column_name IN ('rider_fee', 'return_empty_cylinder', 'collect_cash', 'cash_amount_to_collect');
        """)).fetchall()
        print("Updated orders columns:")
        for r in res:
            print(" -", r)
