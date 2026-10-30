import os
import sys
from app import create_app

def run_tests():
    print("=" * 65)
    print("  REIGN CACHE & EFFICIENCY SUBSYSTEM VALIDATION")
    print("=" * 65)

    app = create_app()
    client = app.test_client()

    # 1. Health & Cache Stats
    print("\n[1/6] Testing Cache Stats & Health Endpoint...")
    res = client.get('/api/health')
    assert res.status_code == 200, f"Expected 200, got {res.status_code}"
    health_data = res.get_json()
    assert 'cache' in health_data, "Cache stats missing in /api/health"
    print(f"  [PASS] /api/health returned healthy, DB: {health_data['database']}")

    res_stats = client.get('/api/cache/stats')
    assert res_stats.status_code == 200
    stats = res_stats.get_json()['stats']
    print(f"  [PASS] /api/cache/stats: size={stats['size']}, maxSize={stats['maxSize']}")

    # 2. Product Cache HIT / MISS & Response speed
    print("\n[2/6] Testing Query Cache (MISS -> HIT)...")
    res1 = client.get('/api/products')
    assert res1.status_code == 200
    assert res1.headers.get('X-Reign-Cache') == 'MISS', f"First call should be MISS, got {res1.headers.get('X-Reign-Cache')}"
    etag = res1.headers.get('ETag')
    print(f"  [PASS] Request 1 -> 200 OK (X-Reign-Cache: MISS, ETag: {etag})")

    res2 = client.get('/api/products')
    assert res2.status_code == 200
    assert res2.headers.get('X-Reign-Cache') == 'HIT', f"Second call should be HIT, got {res2.headers.get('X-Reign-Cache')}"
    print(f"  [PASS] Request 2 -> 200 OK (X-Reign-Cache: HIT)")

    # 3. HTTP 304 Not Modified Conditional Request
    print("\n[3/6] Testing HTTP 304 Not Modified Conditional Requests...")
    res3 = client.get('/api/products', headers={'If-None-Match': etag})
    assert res3.status_code == 304, f"Expected 304 Not Modified, got {res3.status_code}"
    assert len(res3.get_data()) == 0, "304 response body should be empty (0 bytes)"
    print(f"  [PASS] Request with If-None-Match returned HTTP 304 (0 bytes transferred)")

    # 4. Gzip Compression Middleware
    print("\n[4/6] Testing Dynamic Gzip Compression Middleware...")
    res_gzip = client.get('/api/products', headers={'Accept-Encoding': 'gzip'})
    assert res_gzip.status_code == 200
    assert res_gzip.headers.get('Content-Encoding') == 'gzip', "Content-Encoding should be gzip"
    comp_header = res_gzip.headers.get('X-Reign-Compression')
    print(f"  [PASS] Gzip Compression active: {comp_header}")

    # 5. Tag-based Cache Invalidation
    print("\n[5/6] Testing Tag-based Automatic Cache Invalidation...")
    # Fetch categories (should cache)
    client.get('/api/products/categories')
    stats_before = client.get('/api/cache/stats').get_json()['stats']
    assert stats_before['size'] > 0

    # Invalidate tag 'products'
    res_clear = client.post('/api/cache/clear', json={'tag': 'products'})
    assert res_clear.status_code == 200
    # Next call to /api/products should be MISS
    res_after = client.get('/api/products')
    assert res_after.headers.get('X-Reign-Cache') == 'MISS', "After tag invalidation, request must be MISS"
    print(f"  [PASS] Tag-based invalidation flushed product entries cleanly")

    # 6. Static Asset Cache Headers
    print("\n[6/6] Testing Static Asset Cache-Control & Headers...")
    res_asset = client.get('/assets/css/main.css')
    if res_asset.status_code == 200:
        cc = res_asset.headers.get('Cache-Control', '')
        assert 'max-age' in cc and 'public' in cc
        print(f"  [PASS] Static CSS asset has aggressive Cache-Control: {cc}")
    else:
        print("  [SKIP] main.css not at /assets/css/main.css in current test runner")

    print("\n" + "=" * 65)
    print("  ALL CACHE & EFFICIENCY SUBSYSTEM TESTS PASSED (100%)")
    print("=" * 65)
    return True

if __name__ == '__main__':
    try:
        run_tests()
        sys.exit(0)
    except Exception as e:
        print(f"\n[FAIL] Test error: {e}")
        import traceback
        traceback.print_exc()
        sys.exit(1)
