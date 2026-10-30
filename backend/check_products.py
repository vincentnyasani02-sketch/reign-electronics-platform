import urllib.request
import json

req = urllib.request.Request('http://127.0.0.1:5000/api/products')
resp = urllib.request.urlopen(req)
data = json.loads(resp.read().decode('utf-8'))
print('Total products in PostgreSQL:', data.get('count'))
for p in data.get('products', []):
    print(f" - [{p.get('id')}] {p.get('title')} (KES {p.get('price')}) Stock: {p.get('stock')} Category: {p.get('category')}")
