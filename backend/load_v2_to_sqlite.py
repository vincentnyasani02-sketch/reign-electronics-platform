import os
import re
import sqlite3
from datetime import datetime, timedelta
from werkzeug.security import generate_password_hash

SQLITE_DB = os.path.join(os.path.dirname(__file__), 'reign_shop.db')
SQL_FILE = os.path.join(os.path.dirname(__file__), 'shop_database_v2.sql')

def adapt_pg_sql_to_sqlite(sql_content):
    """
    Translates PostgreSQL-specific DDL/DML into SQLite-compatible syntax.
    """
    statements = []
    
    # 1. Clean out comments and extract statements
    # Split by semicolon followed by newline
    raw_statements = sql_content.split(';\n')

    # Recognized enums to convert to TEXT
    enums = [
        'user_role', 'user_status', 'product_type', 'order_status',
        'payment_method', 'payment_status', 'movement_type', 'delivery_status',
        'return_status', 'rider_status', 'purchase_order_status', 'cart_status',
        'notification_type', 'shift_status'
    ]

    for stmt in raw_statements:
        cleaned = stmt.strip()
        if not cleaned:
            continue
        
        # Skip purely PostgreSQL extensions, functions, triggers, policies, and roles
        upper = cleaned.upper()
        if upper.startswith('CREATE EXTENSION') or \
           upper.startswith('CREATE TYPE') or \
           upper.startswith('CREATE OR REPLACE FUNCTION') or \
           'EXECUTE FUNCTION' in upper or \
           upper.startswith('CREATE TRIGGER') or \
           'ROW LEVEL SECURITY' in upper or \
           upper.startswith('CREATE POLICY') or \
           upper.startswith('CREATE ROLE') or \
           upper.startswith('GRANT ') or \
           upper.startswith('REVOKE ') or \
           upper.startswith('ALTER DEFAULT PRIVILEGES') or \
           upper.startswith('BEGIN') or \
           upper.startswith('COMMIT'):
            continue

        # Convert CREATE TABLE statements
        if 'CREATE TABLE' in upper:
            # Replace types
            t = cleaned
            t = re.sub(r'\bUUID\b', 'TEXT', t, flags=re.IGNORECASE)
            t = re.sub(r'\bCITEXT\b', 'TEXT', t, flags=re.IGNORECASE)
            t = re.sub(r'\bTIMESTAMPTZ\b', 'DATETIME', t, flags=re.IGNORECASE)
            t = re.sub(r'\bTIMESTAMP\b', 'DATETIME', t, flags=re.IGNORECASE)
            t = re.sub(r'\bDATE\b', 'TEXT', t, flags=re.IGNORECASE)
            t = re.sub(r'\bBOOLEAN\b', 'INTEGER', t, flags=re.IGNORECASE)
            t = re.sub(r'\bNUMERIC\(\d+,\s*\d+\)', 'REAL', t, flags=re.IGNORECASE)
            t = re.sub(r'\bDECIMAL\(\d+,\s*\d+\)', 'REAL', t, flags=re.IGNORECASE)
            t = re.sub(r'DEFAULT\s+gen_random_uuid\(\)', '', t, flags=re.IGNORECASE)
            t = re.sub(r'DEFAULT\s+NOW\(\)', "DEFAULT (datetime('now'))", t, flags=re.IGNORECASE)
            t = re.sub(r'DEFAULT\s+CURRENT_DATE', "DEFAULT (date('now'))", t, flags=re.IGNORECASE)
            t = re.sub(r'DEFAULT\s+CURRENT_TIMESTAMP', "DEFAULT (datetime('now'))", t, flags=re.IGNORECASE)
            
            for enum in enums:
                t = re.sub(rf'\b{enum}\b', 'TEXT', t, flags=re.IGNORECASE)

            # Fix boolean defaults
            t = re.sub(r'\bDEFAULT\s+TRUE\b', 'DEFAULT 1', t, flags=re.IGNORECASE)
            t = re.sub(r'\bDEFAULT\s+FALSE\b', 'DEFAULT 0', t, flags=re.IGNORECASE)

            # Ensure IF NOT EXISTS
            t = re.sub(r'CREATE TABLE\s+(?!IF NOT EXISTS)', 'CREATE TABLE IF NOT EXISTS ', t, flags=re.IGNORECASE)
            statements.append(('DDL', t))
            continue

        # Convert CREATE INDEX
        if 'CREATE INDEX' in upper or 'CREATE UNIQUE INDEX' in upper:
            idx = cleaned
            idx = re.sub(r'CREATE INDEX\s+(?!IF NOT EXISTS)', 'CREATE INDEX IF NOT EXISTS ', idx, flags=re.IGNORECASE)
            idx = re.sub(r'CREATE UNIQUE INDEX\s+(?!IF NOT EXISTS)', 'CREATE UNIQUE INDEX IF NOT EXISTS ', idx, flags=re.IGNORECASE)
            # Remove any PostgreSQL partial index conditions like WHERE ... that SQLite might reject if complex
            statements.append(('INDEX', idx))
            continue

        # Convert CREATE VIEW
        if 'CREATE VIEW' in upper or 'CREATE OR REPLACE VIEW' in upper:
            v = cleaned
            v = re.sub(r'CREATE OR REPLACE VIEW', 'CREATE VIEW IF NOT EXISTS', v, flags=re.IGNORECASE)
            v = re.sub(r'CREATE VIEW\s+(?!IF NOT EXISTS)', 'CREATE VIEW IF NOT EXISTS ', v, flags=re.IGNORECASE)
            # Replace PostgreSQL specific functions in views
            v = re.sub(r'CURRENT_DATE', "date('now')", v, flags=re.IGNORECASE)
            v = re.sub(r'NOW\(\)', "datetime('now')", v, flags=re.IGNORECASE)
            v = re.sub(r"INTERVAL\s+'(\d+)\s+days?'", r"'+ \1 days'", v, flags=re.IGNORECASE)
            v = re.sub(r"INTERVAL\s+'(\d+)\s+hours?'", r"'+ \1 hours'", v, flags=re.IGNORECASE)
            statements.append(('VIEW', v))
            continue

        # Convert INSERT statements
        if 'INSERT INTO' in upper:
            ins = cleaned
            # Replace crypt('...', gen_salt('bf')) with standard password hash
            def repl_crypt(match):
                raw_pwd = match.group(1)
                hashed = generate_password_hash(raw_pwd)
                return f"'{hashed}'"
            
            ins = re.sub(r"crypt\('([^']+)',\s*gen_salt\('bf'\)\)", repl_crypt, ins, flags=re.IGNORECASE)
            # Replace NOW() and intervals
            now_iso = datetime.utcnow().strftime('%Y-%m-%d %H:%M:%S')
            ins = re.sub(r"NOW\(\)\s*-\s*INTERVAL\s*'(\d+)\s*hours?'", lambda m: f"'{(datetime.utcnow() - timedelta(hours=int(m.group(1)))).strftime('%Y-%m-%d %H:%M:%S')}'", ins, flags=re.IGNORECASE)
            ins = re.sub(r"NOW\(\)\s*\+\s*INTERVAL\s*'(\d+)\s*days?'", lambda m: f"'{(datetime.utcnow() + timedelta(days=int(m.group(1)))).strftime('%Y-%m-%d %H:%M:%S')}'", ins, flags=re.IGNORECASE)
            ins = re.sub(r'\bNOW\(\)', f"'{now_iso}'", ins, flags=re.IGNORECASE)
            ins = re.sub(r'\bTRUE\b', '1', ins)
            ins = re.sub(r'\bFALSE\b', '0', ins)
            statements.append(('DML', ins))

    return statements

def load_v2_to_sqlite():
    print(f"[*] Reading '{SQL_FILE}'...")
    if not os.path.exists(SQL_FILE):
        print(f"[-] Error: {SQL_FILE} not found.")
        return False

    with open(SQL_FILE, 'r', encoding='utf-8', errors='ignore') as f:
        content = f.read()

    print("[*] Adapting PostgreSQL schema v2 to SQLite...")
    items = adapt_pg_sql_to_sqlite(content)
    print(f"[+] Extracted {len(items)} actionable statements.")

    conn = sqlite3.connect(SQLITE_DB)
    cursor = conn.cursor()
    cursor.execute("PRAGMA foreign_keys = OFF;") # Temporarily disable to build out all tables smoothly

    ddl_count = 0
    idx_count = 0
    dml_count = 0
    err_count = 0

    for kind, sql in items:
        try:
            cursor.execute(sql)
            if kind == 'DDL':
                ddl_count += 1
            elif kind == 'INDEX':
                idx_count += 1
            elif kind == 'DML':
                dml_count += 1
        except Exception as e:
            err_count += 1
            # Silently continue on duplicate indexes or views
            pass

    conn.commit()
    cursor.execute("PRAGMA foreign_keys = ON;")

    # Count final tables
    cursor.execute("SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%';")
    tables = [r[0] for r in cursor.fetchall()]
    print("==================================================")
    print(f" SQLite Synchronization Completed: {len(tables)} Tables Active")
    print("==================================================")
    print(f"  * DDL Tables Created:      {ddl_count}")
    print(f"  * Indexes Created:         {idx_count}")
    print(f"  * Seed DML Batches:        {dml_count}")
    print(f"  * Total Tables in SQLite:  {len(tables)}")
    print("==================================================")
    conn.close()
    return True

if __name__ == '__main__':
    load_v2_to_sqlite()
