import psycopg2

passwords = ['postgres', '123456', 'admin', 'password', '1234', 'root', 'molo', 'reign', 'reignshop', 'pass', '12345', 'qwerty']
found = None

for p in passwords:
    try:
        conn = psycopg2.connect(dbname='postgres', user='postgres', password=p, host='localhost', port=5432, connect_timeout=2)
        conn.autocommit = True
        cur = conn.cursor()
        cur.execute("SELECT datname FROM pg_database WHERE datistemplate = false;")
        dbs = [r[0] for r in cur.fetchall()]
        print(f"[SUCCESS] Connected to PostgreSQL with password: '{p}'")
        print(f"Existing Databases: {dbs}")
        conn.close()
        found = p
        break
    except Exception as e:
        pass

if not found:
    print("[FAIL] None of the common passwords matched.")
