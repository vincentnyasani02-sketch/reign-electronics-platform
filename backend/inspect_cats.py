import json

with open('clean_products_dump.json', 'r', encoding='utf-8') as f:
    products = json.load(f)

print(f"Loaded {len(products)} products")
categories_set = set()
for p in products:
    cat = (p.get('category') or 'all').lower().replace(' ', '_').replace('&', 'and')
    categories_set.add(cat)

print("Categories present in DB products:", categories_set)
