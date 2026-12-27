import urllib.request
import json
import sys

# Configure stdout for utf-8
if sys.stdout.encoding != 'utf-8':
    try:
        sys.stdout.reconfigure(encoding='utf-8')
    except Exception:
        pass

BASE_URL = "http://127.0.0.1:5000"

def log_test(name, passed, detail=""):
    mark = "[PASS]" if passed else "[FAIL]"
    print(f"{mark} | {name}: {detail}")
    if not passed:
        sys.exit(1)

def http_request(endpoint, method="GET", data=None):
    url = f"{BASE_URL}{endpoint}"
    req = urllib.request.Request(url, method=method)
    req.add_header("Content-Type", "application/json")
    body = json.dumps(data).encode("utf-8") if data else None
    try:
        with urllib.request.urlopen(req, data=body, timeout=10) as response:
            return response.status, json.loads(response.read().decode("utf-8"))
    except urllib.error.HTTPError as err:
        try:
            return err.code, json.loads(err.read().decode("utf-8"))
        except Exception:
            return err.code, {"error": str(err)}

print("=================================================================")
print("TESTING CUSTOMER PROFILE, CART, ORDERS & LOYALTY GOVERNANCE")
print("=================================================================")

# 1. Test GET /api/app-config has loyalty settings
status, res = http_request("/api/app-config")
log_test("GET /api/app-config", status == 200 and res.get("success"), f"Status {status}")
loyalty_cfg = res.get("config", {}).get("loyalty", {})
log_test("Loyalty Config Initial State", "enabled" in loyalty_cfg, f"enabled={loyalty_cfg.get('enabled')}, rate={loyalty_cfg.get('redemptionRate')}")

# 2. Register/Ensure test customer exists
test_email = "loyal_customer@reignshop.com"
status, reg_res = http_request("/api/auth/register", "POST", {
    "name": "Jane Muthoni",
    "email": test_email,
    "password": "Password123!",
    "phone": "+254712999888",
    "deliveryAddress": "Posta Road, Plot 4B, Molo"
})
if status == 201:
    log_test("Customer Registration (+150 Pts)", True, f"Welcome points: {reg_res.get('user', {}).get('loyaltyPoints')}")
    test_user_id = reg_res.get("user", {}).get("id")
else:
    # Login existing customer
    status, log_res = http_request("/api/auth/login", "POST", {
        "email": test_email,
        "password": "Password123!"
    })
    log_test("Customer Login", status == 200 and log_res.get("success"), f"Status {status}")
    test_user_id = log_res.get("user", {}).get("id")

# 3. Test Profile Update
status, prof_res = http_request("/api/auth/profile", "PUT", {
    "email": test_email,
    "id": test_user_id,
    "name": "Jane Muthoni Kamau",
    "phone": "+254722111222",
    "deliveryAddress": "West End Plaza, Floor 2, Molo Town"
})
log_test("Update Profile via /api/auth/profile", status == 200 and prof_res.get("success"), f"Updated Name: {prof_res.get('user', {}).get('name')}")

# 4. Test GET Profile
status, get_prof = http_request(f"/api/auth/profile?email={test_email}")
user_points_before = get_prof.get("user", {}).get("loyaltyPoints", 0)
log_test("GET Profile Balance", status == 200, f"Loyalty points balance: {user_points_before}")

# 5. Place order with loyalty points redemption (when enabled)
# Make sure loyalty is enabled
http_request("/api/app-config", "POST", {"loyalty": {"enabled": True, "redemptionRate": 1.0}})

status, order_res = http_request("/api/orders", "POST", {
    "userId": test_user_id,
    "email": test_email,
    "customer": "Jane Muthoni Kamau",
    "phone": "+254722111222",
    "total": 1250.0,
    "subtotal": 1100.0,
    "deliveryFee": 150.0,
    "pointsUsed": 50,
    "items": [
        {"title": "Sony Bluetooth Earbuds", "price": 1100.0, "quantity": 1}
    ]
})
log_test("Order Placement with Points Redemption", status == 201 and order_res.get("success"), f"Order: {order_res.get('order', {}).get('orderId')}, Points Used: {order_res.get('loyalty', {}).get('pointsUsed')}")

# 6. Verify Customer's Orders List
status, orders_res = http_request(f"/api/orders?email={test_email}")
user_orders = orders_res.get("orders", [])
log_test("Customer Orders Retrieval", status == 200 and len(user_orders) > 0, f"Found {len(user_orders)} orders for {test_email}")

# 7. Test Admin Disabling Loyalty Points
status, disable_res = http_request("/api/app-config", "POST", {
    "loyalty": {"enabled": False}
})
log_test("Admin Disable Loyalty Points", status == 200, f"Saved: enabled={disable_res.get('config', {}).get('loyalty', {}).get('enabled')}")

# 8. Verify order with points redemption is REJECTED when disabled by Admin
status, rejected_order = http_request("/api/orders", "POST", {
    "userId": test_user_id,
    "email": test_email,
    "customer": "Jane Muthoni Kamau",
    "phone": "+254722111222",
    "total": 950.0,
    "pointsUsed": 50,
    "items": [{"title": "USB-C Fast Cable", "price": 800.0, "quantity": 1}]
})
log_test("Order Rejection when Loyalty Disabled", status == 400 and not rejected_order.get("success"), f"Error message: '{rejected_order.get('error')}'")

# 9. Admin Re-enables Loyalty Points
status, enable_res = http_request("/api/app-config", "POST", {
    "loyalty": {"enabled": True}
})
log_test("Admin Re-enable Loyalty Points", status == 200 and enable_res.get("config", {}).get("loyalty", {}).get("enabled") == True, "Redemption re-enabled!")

print("=================================================================")
print("ALL 9/9 INTEGRATION TESTS PASSED WITH 100% SUCCESS!")
print("=================================================================")
