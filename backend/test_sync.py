 import requests

BASE_URL = 'http://127.0.0.1:5000/api'

print('--- TEST 1: Real Database Account Login ---')
res_real = requests.post(f'{BASE_URL}/auth/login', json={'email': 'vincent@reignshop.com', 'password': 'password123'})
print('Status:', res_real.status_code, res_real.json().get('message'))
assert res_real.status_code == 200
user_data = res_real.json()['user']
user_id = user_data['id']
print('Authenticated User:', user_data['name'], 'ID:', user_id)

print('\n--- TEST 2: Non-Existent Account Login (Should FAIL) ---')
res_fake = requests.post(f'{BASE_URL}/auth/login', json={'email': 'ghost_user_999@reignshop.com', 'password': 'password123'})
print('Status:', res_fake.status_code, res_fake.json().get('error'))
assert res_fake.status_code == 401
print('Non-existent account rejected successfully!')

print('\n--- TEST 3: Cross-Platform Cart Synchronization ---')
# Android adds Apex Blade Pro Laptop to Cart
android_cart = [
    {
        'id': 'PROD-001',
        'productId': 'PROD-001',
        'title': 'Apex Blade Pro 16" OLED Laptop',
        'price': 145000.0,
        'quantity': 1,
        'image': 'https://images.unsplash.com/photo-1517336714731-489689fd1ca8',
        'category': 'computing'
    }
]
res_sync1 = requests.post(f'{BASE_URL}/cart', json={'userId': user_id, 'items': android_cart})
print('Android Post Cart Status:', res_sync1.status_code, 'Saved items count:', len(res_sync1.json()['items']))

# Web storefront opens and queries customer cart
res_get_web = requests.get(f'{BASE_URL}/cart?user_id={user_id}')
web_items = res_get_web.json().get('items', [])
print('Web Fetched Cart Items:', [f"{i['title']} (qty: {i['quantity']})" for i in web_items])
assert len(web_items) == 1
assert web_items[0]['id'] == 'PROD-001'

# Web storefront adds Gas Refill to the same cart
web_cart = web_items + [
    {
        'id': 'lpg-progas-13kg-refill',
        'productId': 'lpg-progas-13kg-refill',
        'title': 'ProGas 13kg LPG Refill',
        'price': 2850.0,
        'quantity': 1,
        'image': 'https://images.unsplash.com/photo-1585338107529-13afc5f02586',
        'category': 'lpg_gas'
    }
]
res_sync2 = requests.post(f'{BASE_URL}/cart', json={'userId': user_id, 'items': web_cart})
print('Web Updated Cart Status:', res_sync2.status_code)

# Android App resumes or launches and fetches updated cart
res_get_android = requests.get(f'{BASE_URL}/cart?user_id={user_id}')
android_synced = res_get_android.json().get('items', [])
print('Android Synced Cart Items:', [f"{i['title']} (qty: {i['quantity']})" for i in android_synced])
assert len(android_synced) == 2

print('\nALL AUTHENTICATION AND CROSS-PLATFORM CART SYNCHRONIZATION TESTS PASSED!')
