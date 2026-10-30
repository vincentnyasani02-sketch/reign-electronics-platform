import sqlite3

def inspect():
    conn = sqlite3.connect('./backend/reign_shop.db')
    cursor = conn.cursor()
    cursor.execute("SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%';")
    tables = [r[0] for r in cursor.fetchall()]
    print("==================================================")
    print(" REIGN ELECTRONICS & MALI MALI - DATABASE AUDIT")
    print("==================================================")
    total_records = 0
    for t in sorted(tables):
        cursor.execute(f"SELECT COUNT(*) FROM {t}")
        cnt = cursor.fetchone()[0]
        total_records += cnt
        print(f"  * Table: {t:<22} -> {cnt:>4} records")
    print("--------------------------------------------------")
    print(f"  Total Relational Tables: {len(tables)}")
    print(f"  Total Seeded Records:    {total_records}")
    print("==================================================")
    conn.close()

if __name__ == '__main__':
    inspect()
