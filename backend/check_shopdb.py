import psycopg2

conn = psycopg2.connect(dbname='shopdb', user='postgres', password='Admin123!', host='localhost', port=5432)
cur = conn.cursor()
cur.execute("SELECT email, password_hash FROM users WHERE email='admin@shop.com';")
r = cur.fetchone()
print(f"User: {r[0]}, Hash prefix: {r[1][:20] if r else 'None'}")
conn.close()
