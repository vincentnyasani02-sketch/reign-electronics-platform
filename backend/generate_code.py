import json

with open('clean_products_dump.json', 'r', encoding='utf-8') as f:
    products = json.load(f)

# Write JS fallback
with open('js_fallback.js', 'w', encoding='utf-8') as f:
    f.write('window.DEFAULT_CATALOG_FALLBACK = ')
    json.dump(products, f, indent=2)
    f.write(';\n')

# Write Kotlin products
def escape_kt(s):
    if not s:
        return '""'
    return json.dumps(s)

with open('kt_products.txt', 'w', encoding='utf-8') as f:
    f.write("    private val initialProducts = listOf(\n")
    for i, p in enumerate(products):
        pid = p.get('id')
        title = p.get('title', '').replace('"', '\\"')
        raw_cat = p.get('category') or 'Mali Mali'
        cat = raw_cat.lower().replace(' ', '_').replace('&', 'and')
        price = float(p.get('price', 0))
        orig_price = f"{float(p.get('originalPrice'))}" if p.get('originalPrice') else "null"
        rating = float(p.get('rating', 4.8))
        reviews = int(p.get('reviewsCount', 20))
        image = p.get('imageUrl') or p.get('image') or ''
        in_stock = "true" if p.get('inStock', True) else "false"
        stock = int(p.get('stockCount', p.get('stock', 10)))
        badge = f'"{p.get("badge")}"' if p.get('badge') else "null"
        deal = "true" if p.get('isDealOfDay') else "false"
        short_desc = p.get('shortDescription', title).replace('"', '\\"').replace('\n', ' ')
        full_desc = p.get('fullDescription', title).replace('"', '\\"').replace('\n', ' ')
        
        specs = p.get('specs') or {}
        specs_str = ", ".join([f'"{k}" to "{str(v).replace(chr(34), "")}"' for k, v in specs.items()])
        if not specs_str:
            specs_str = f'"Category" to "{raw_cat}", "Warranty" to "12 Months Reign Guarantee"'

        f.write(f"""        Product(
            id = "{pid}",
            title = "{title}",
            category = "{cat}",
            price = {price},
            originalPrice = {orig_price},
            rating = {rating},
            reviewsCount = {reviews},
            imageUrl = "{image}",
            inStock = {in_stock},
            stockCount = {stock},
            badge = {badge},
            isDealOfDay = {deal},
            shortDescription = "{short_desc}",
            fullDescription = "{full_desc}",
            specs = mapOf({specs_str})
        ){',' if i < len(products) - 1 else ''}\n""")
    f.write("    )\n")

print("Generated js_fallback.js and kt_products.txt")
