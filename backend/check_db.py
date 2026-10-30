import urllib.request
import json

def check():
    urls = [
        ("Health", "http://127.0.0.1:5000/api/health"),
        ("Categories", "http://127.0.0.1:5000/api/products/categories"),
        ("Branches", "http://127.0.0.1:5000/api/products/branches"),
        ("Products", "http://127.0.0.1:5000/api/products"),
        ("Orders", "http://127.0.0.1:5000/api/orders"),
        ("Repairs", "http://127.0.0.1:5000/api/repairs"),
        ("Rider Orders", "http://127.0.0.1:5000/api/rider/orders"),
        ("Dashboard Stats", "http://127.0.0.1:5000/api/stats/dashboard")
    ]
    for label, url in urls:
        try:
            req = urllib.request.urlopen(url)
            data = json.loads(req.read().decode())
            print(f"[OK] {label}: status={req.status}, keys={list(data.keys())[:3]}")
        except Exception as e:
            print(f"[FAIL] {label}: {e}")

if __name__ == '__main__':
    check()
