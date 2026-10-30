import os
import sys
import argparse
import psycopg2
from urllib.parse import quote_plus

BASE_DIR = os.path.dirname(os.path.abspath(__file__))
DEFAULT_SQL = os.path.join(BASE_DIR, 'shop_database_v2.sql')

def load_to_postgres(host='localhost', port=5432, user='postgres', password=None, dbname='shopdb', sql_file=None):
    if not sql_file:
        sql_file = DEFAULT_SQL
    elif not os.path.isabs(sql_file) and not os.path.exists(sql_file):
        alt = os.path.join(BASE_DIR, sql_file)
        if os.path.exists(alt):
            sql_file = alt

    if not password:
        password = os.environ.get('PGPASSWORD') or os.environ.get('POSTGRES_PASSWORD')
    
    if not password:
        # Check .env
        env_path = os.path.join(os.path.dirname(__file__), '.env')
        if os.path.exists(env_path):
            with open(env_path, 'r', encoding='utf-8') as f:
                for line in f:
                    if line.startswith('DATABASE_URL='):
                        url = line.strip().split('=', 1)[1]
                        if '://' in url and '@' in url:
                            try:
                                auth_part = url.split('://')[1].split('@')[0]
                                if ':' in auth_part:
                                    password = auth_part.split(':')[1]
                            except Exception:
                                pass

    print(f"[*] Target PostgreSQL: {user}@{host}:{port}/{dbname}")
    
    if not password:
        print("[!] No password provided. Please supply password via --password or set PGPASSWORD in environment.")
        return False

    # Step 1: Connect to maintenance db 'postgres' to check/create target database
    print(f"[*] Connecting to maintenance database 'postgres' to verify '{dbname}'...")
    try:
        conn = psycopg2.connect(dbname='postgres', user=user, password=password, host=host, port=port, connect_timeout=5)
        conn.autocommit = True
        cur = conn.cursor()
        cur.execute("SELECT 1 FROM pg_database WHERE datname = %s;", (dbname,))
        exists = cur.fetchone()
        if not exists:
            print(f"[+] Creating database '{dbname}'...")
            cur.execute(f'CREATE DATABASE "{dbname}";')
        else:
            print(f"[i] Database '{dbname}' already exists.")
        conn.close()
    except Exception as e:
        print(f"[-] Failed connecting to PostgreSQL with user '{user}': {e}")
        return False

    # Step 2: Connect to target db and execute SQL script
    print(f"[*] Reading SQL script from '{sql_file}'...")
    if not os.path.exists(sql_file):
        print(f"[-] File not found: {sql_file}")
        return False

    with open(sql_file, 'r', encoding='utf-8', errors='ignore') as f:
        sql_script = f.read()

    print(f"[*] Executing SQL script into '{dbname}' ({len(sql_script):,} bytes)...")
    try:
        conn = psycopg2.connect(dbname=dbname, user=user, password=password, host=host, port=port, connect_timeout=10)
        conn.autocommit = True
        cur = conn.cursor()
        cur.execute(sql_script)
        print(f"[+] Successfully loaded '{sql_file}' into PostgreSQL database '{dbname}'!")

        # Query summary
        cur.execute("SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = 'public';")
        tbl_cnt = cur.fetchone()[0]
        print(f"[+] Total tables in public schema: {tbl_cnt}")
        conn.close()

        # Update .env
        env_file = os.path.join(os.path.dirname(__file__), '.env')
        encoded_pass = quote_plus(password)
        db_url_line = f"DATABASE_URL=postgresql://{user}:{encoded_pass}@{host}:{port}/{dbname}\n"
        
        lines = []
        if os.path.exists(env_file):
            with open(env_file, 'r', encoding='utf-8') as f:
                lines = f.readlines()
        
        updated = False
        new_lines = []
        for line in lines:
            if line.strip().startswith('DATABASE_URL=') or line.strip().startswith('# DATABASE_URL='):
                new_lines.append(db_url_line)
                updated = True
            else:
                new_lines.append(line)
        if not updated:
            new_lines.append(db_url_line)

        with open(env_file, 'w', encoding='utf-8') as f:
            f.writelines(new_lines)
        print(f"[+] Updated backend/.env with DATABASE_URL for '{dbname}'.")
        return True

    except Exception as e:
        print(f"[-] Execution error on '{dbname}': {e}")
        return False

if __name__ == '__main__':
    parser = argparse.ArgumentParser(description="Load shop_database_v2.sql into PostgreSQL")
    parser.add_argument('--password', '-p', type=str, help='PostgreSQL user password')
    parser.add_argument('--user', '-u', type=str, default='postgres', help='PostgreSQL user')
    parser.add_argument('--dbname', '-d', type=str, default='shopdb', help='Target database name')
    parser.add_argument('--host', type=str, default='localhost', help='Host')
    parser.add_argument('--port', type=int, default=5432, help='Port')
    parser.add_argument('--file', '-f', type=str, default=DEFAULT_SQL, help='SQL file')
    args = parser.parse_args()

    load_to_postgres(host=args.host, port=args.port, user=args.user, password=args.password, dbname=args.dbname, sql_file=args.file)
