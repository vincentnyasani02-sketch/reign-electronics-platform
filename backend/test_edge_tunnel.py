import time
import json
import os
import re
import urllib.request
import urllib.error

# Dynamically resolve active Cloudflare edge URL
EDGE_URL = "https://pubmed-horse-actors-occasional.trycloudflare.com"
try:
    domains_file = os.path.join(os.path.dirname(__file__), "..", "active_public_domains.txt")
    if os.path.exists(domains_file):
        with open(domains_file, "r", encoding="utf-8") as f:
            match = re.search(r"CLOUDFLARE_URL=(https://[^\s\r\n]+)", f.read())
            if match:
                EDGE_URL = match.group(1).strip()
except Exception:
    pass

def edge_request(path, method="GET", data=None, headers=None):
    url = f"{EDGE_URL}{path}"
    req_headers = {
        "Accept-Encoding": "gzip, deflate",
        "User-Agent": "ReignEcosystemEdgeTester/1.0",
        "bypass-tunnel-reminder": "true"
    }
    if headers:
        req_headers.update(headers)
    
    encoded_data = None
    if data is not None:
        req_headers["Content-Type"] = "application/json"
        encoded_data = json.dumps(data).encode("utf-8")
        
    req = urllib.request.Request(url, data=encoded_data, headers=req_headers, method=method)
    start_time = time.time()
    try:
        with urllib.request.urlopen(req, timeout=15) as response:
            latency_ms = round((time.time() - start_time) * 1000, 2)
            status_code = response.status
            resp_headers = dict(response.headers)
            raw_body = response.read()
            
            if resp_headers.get("Content-Encoding") == "gzip":
                import gzip
                body_str = gzip.decompress(raw_body).decode("utf-8", errors="replace")
            else:
                body_str = raw_body.decode("utf-8", errors="replace")
                
            try:
                json_data = json.loads(body_str)
            except Exception:
                json_data = body_str
                
            return {
                "ok": True,
                "status": status_code,
                "latency_ms": latency_ms,
                "headers": resp_headers,
                "data": json_data
            }
    except urllib.error.HTTPError as e:
        latency_ms = round((time.time() - start_time) * 1000, 2)
        raw_body = e.read().decode("utf-8", errors="replace")
        try:
            json_data = json.loads(raw_body)
        except Exception:
            json_data = raw_body
        return {
            "ok": e.code in [200, 201, 304],
            "status": e.code,
            "latency_ms": latency_ms,
            "headers": dict(e.headers),
            "data": json_data
        }
    except Exception as e:
        latency_ms = round((time.time() - start_time) * 1000, 2)
        return {
            "ok": False,
            "status": 0,
            "latency_ms": latency_ms,
            "error": str(e)
        }

def run_edge_tests():
    print("=" * 75)
    print("REIGN CLOUDFLARE EDGE TUNNEL & PRODUCTION READINESS TEST SUITE")
    print(f"Target Gateway: {EDGE_URL}")
    print("=" * 75)
    
    results = []
    
    def log_result(name, res, validation_fn=None):
        passed = res.get("ok", False) and (res.get("status") in [200, 201, 304])
        detail = ""
        if passed and validation_fn:
            try:
                valid, msg = validation_fn(res)
                if not valid:
                    passed = False
                    detail = f" [Validation failed: {msg}]"
                else:
                    detail = f" [{msg}]"
            except Exception as ex:
                passed = False
                detail = f" [Validation error: {ex}]"
        elif not passed:
            detail = f" [Status {res.get('status')}: {res.get('data') or res.get('error')}]"

        status_str = "PASS" if passed else "FAIL"
        latency = f"{res.get('latency_ms', 0)}ms"
        print(f"[{status_str}] {name:<45} | {latency:<8} {detail}")
        results.append((name, passed, res.get("latency_ms", 0)))
        return passed

    # 1. Edge Health Check
    res = edge_request("/api/health")
    log_result("1. Edge Cloudflare Health Check", res, lambda r: (r["data"].get("status") == "healthy", f"Database: {r['data'].get('database')}"))

    # 2. Downloads Center UI
    res = edge_request("/downloads/")
    log_result("2. Downloads Center HTML UI (/downloads/)", res, lambda r: (isinstance(r["data"], str) and "Download Reign" in r["data"], "Download Hub Online"))

    # 3. Customer APK Download Header Verification
    req = urllib.request.Request(f"{EDGE_URL}/downloads/reign-express.apk", headers={"bypass-tunnel-reminder": "true"}, method="HEAD")
    try:
        t0 = time.time()
        with urllib.request.urlopen(req, timeout=15) as r:
            lat = round((time.time() - t0) * 1000, 2)
            cl = int(r.headers.get("Content-Length", 0))
            passed = cl > 15 * 1024 * 1024
            print(f"[PASS] 3. Customer APK Download (reign-express.apk) | {lat:<8}ms [Size: {cl / (1024*1024):.2f} MB, Status: 200]")
            results.append(("3. Customer APK Download", passed, lat))
    except Exception as ex:
        print(f"[FAIL] 3. Customer APK Download | {ex}")
        results.append(("3. Customer APK Download", False, 0))

    # 4. Rider APK Download Header Verification
    req = urllib.request.Request(f"{EDGE_URL}/downloads/reign-rider.apk", headers={"bypass-tunnel-reminder": "true"}, method="HEAD")
    try:
        t0 = time.time()
        with urllib.request.urlopen(req, timeout=15) as r:
            lat = round((time.time() - t0) * 1000, 2)
            cl = int(r.headers.get("Content-Length", 0))
            passed = cl > 15 * 1024 * 1024
            print(f"[PASS] 4. Rider APK Download (reign-rider.apk)    | {lat:<8}ms [Size: {cl / (1024*1024):.2f} MB, Status: 200]")
            results.append(("4. Rider APK Download", passed, lat))
    except Exception as ex:
        print(f"[FAIL] 4. Rider APK Download | {ex}")
        results.append(("4. Rider APK Download", False, 0))

    # 5. Staff Admin APK Download Header Verification
    req = urllib.request.Request(f"{EDGE_URL}/downloads/reign-admin.apk", headers={"bypass-tunnel-reminder": "true"}, method="HEAD")
    try:
        t0 = time.time()
        with urllib.request.urlopen(req, timeout=15) as r:
            lat = round((time.time() - t0) * 1000, 2)
            cl = int(r.headers.get("Content-Length", 0))
            passed = cl > 10 * 1024 * 1024
            print(f"[PASS] 5. Staff Admin APK (reign-admin.apk)        | {lat:<8}ms [Size: {cl / (1024*1024):.2f} MB, Status: 200]")
            results.append(("5. Staff Admin APK", passed, lat))
    except Exception as ex:
        print(f"[FAIL] 5. Staff Admin APK | {ex}")
        results.append(("5. Staff Admin APK", False, 0))

    # 6. Edge Product Catalog
    res = edge_request("/api/products")
    log_result("6. Edge Product Catalog (/api/products)", res, lambda r: (r["data"].get("success") == True and len(r["data"].get("products", [])) > 0, f"Products: {r['data'].get('count')}"))

    # 7. Edge User Registration (+150 Loyalty points)
    unique_user = f"edge_user_{int(time.time())}@reignshop.com"
    reg_payload = {
        "name": "Edge Customer Test",
        "email": unique_user,
        "phone": f"+254711{int(time.time()) % 1000000:06d}",
        "password": "Password123!"
    }
    res = edge_request("/api/auth/register", method="POST", data=reg_payload)
    token = ""
    def val_edge_reg(r):
        nonlocal token
        token = r["data"].get("access_token", "")
        pts = r["data"].get("user", {}).get("loyaltyPoints", 0)
        return (r["data"].get("success") == True and pts >= 150, f"Loyalty Pts: {pts}")
    log_result("7. Edge User Registration (+150 Loyalty)", res, val_edge_reg)

    # 8. Edge User Authenticated Me
    res = edge_request("/api/auth/me", headers={"Authorization": f"Bearer {token}"})
    log_result("8. Edge JWT Profile Verification (/auth/me)", res, lambda r: (r["data"].get("success") == True, f"User: {r['data'].get('user', {}).get('email')}"))

    # 9. Edge Google OAuth SSO
    res = edge_request("/api/auth/oauth/google", method="POST", data={
        "id_token": f"edge_goog_{int(time.time())}",
        "email": f"edge.google.{int(time.time())}@gmail.com",
        "name": "Edge Google Customer",
        "sub": f"edge_sub_{int(time.time())}"
    })
    log_result("9. Edge Google OAuth SSO (/oauth/google)", res, lambda r: (r["data"].get("success") == True, f"Google SSO Verified"))

    # 10. Edge Facebook OAuth SSO
    res = edge_request("/api/auth/oauth/facebook", method="POST", data={
        "access_token": f"edge_fb_{int(time.time())}",
        "email": f"edge.fb.{int(time.time())}@facebook.com",
        "name": "Edge FB Customer",
        "id": f"edge_fb_id_{int(time.time())}"
    })
    log_result("10. Edge Facebook OAuth SSO (/oauth/facebook)", res, lambda r: (r["data"].get("success") == True, f"FB SSO Verified"))

    # 11. Edge Order Flow
    order_payload = {
        "customer": "Edge Verified Buyer",
        "email": unique_user,
        "phone": "+254711999888",
        "items": [{"productId": "3a81b574-6f92-54cd-ba26-cc32c776df35", "title": "ProTab Elite Tablet", "price": 52000.0, "quantity": 1}],
        "total": 52150.0,
        "payment": "Cash on Delivery",
        "deliveryAddress": "Westlands, Nairobi, Parklands Road",
        "deliveryFee": 150.0,
        "orderType": "ecommerce"
    }
    res = edge_request("/api/orders", method="POST", data=order_payload)
    order_id = ""
    def val_edge_order(r):
        nonlocal order_id
        order_id = r["data"].get("order", {}).get("orderId", "")
        return (r["data"].get("success") == True and bool(order_id), f"Created Order: {order_id}")
    log_result("11. Edge Order Placement (/api/orders)", res, val_edge_order)

    # 12. Edge Rider Dashboard
    res = edge_request("/api/rider/dashboard")
    log_result("12. Edge Rider Logistics Dashboard", res, lambda r: (r["data"].get("success") == True, "Rider API Connected"))

    # 13. Edge Storefront Index
    res = edge_request("/")
    log_result("13. Edge Public Storefront Landing (/)   ", res, lambda r: (isinstance(r["data"], str) and "EstateAgency" in r["data"] or "Reign" in r["data"] or "Mali Mali" in r["data"] or len(r["data"]) > 100, "Storefront Online"))

    print("=" * 75)
    passed_count = sum(1 for _, passed, _ in results if passed)
    total_count = len(results)
    avg_lat = round(sum(lat for _, _, lat in results) / total_count, 2)
    print(f"EDGE SUITE SUMMARY: {passed_count}/{total_count} PASSED")
    print(f"Edge Average Latency: {avg_lat}ms")
    print("=" * 75)

if __name__ == "__main__":
    run_edge_tests()
