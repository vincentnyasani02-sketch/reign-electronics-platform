import urllib.request
import json

req = urllib.request.Request('http://127.0.0.1:5000/api/products')
resp = urllib.request.urlopen(req)
data = json.loads(resp.read().decode('utf-8'))
products = data.get('products', [])

with open('clean_products_dump.json', 'w', encoding='utf-8') as f:
    json.dump(products, f, indent=2)

print(f"Dumped {len(products)} clean products to clean_products_dump.json")
