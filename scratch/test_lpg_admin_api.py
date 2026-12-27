import requests
import json
import time

BASE_URL = "http://127.0.0.1:5000/api"

def test_lpg_admin_flow():
    print("--- 1. Testing GET /api/app-config ---")
    r = requests.get(f"{BASE_URL}/app-config")
    assert r.status_code == 200, f"GET failed with {r.status_code}"
    data = r.json()
    assert data.get("success"), "Config success is false"
    cfg = data.get("config", {})
    brands = cfg.get("lpgBrands", [])
    fittings = cfg.get("lpgFittings", [])
    sizes = cfg.get("lpgSizes", [])
    print(f"Loaded config: {len(brands)} brands, {len(fittings)} fittings, {len(sizes)} size cards.")

    print("\n--- 2. Testing Image Upload Endpoint ---")
    test_img_path = r"c:\Users\HP\Desktop\EstateAgency\EstateAgency\assets\img\gas\6kg.jpg"
    with open(test_img_path, "rb") as f:
        r_upload = requests.post(f"{BASE_URL}/app-config/upload-image", files={"image": f})
    assert r_upload.status_code == 200, f"Upload failed: {r_upload.text}"
    upload_data = r_upload.json()
    assert upload_data.get("success"), "Upload success is false"
    uploaded_url = upload_data.get("imageUrl")
    print(f"Uploaded test image: {uploaded_url}")

    print("\n--- 3. Testing Adding / Updating a Brand via POST /api/app-config ---")
    test_brand = {
        "id": "oryxenergies",
        "name": "Oryx Energies",
        "brandColor": "#EA580C",
        "certificationTag": "Oryx Global Standard • Flame Shield",
        "description": "Premium industrial & domestic gas with ultra-safe valve tech.",
        "imageUrl": uploaded_url
    }
    updated_brands = [b for b in brands if b.get("id") != "oryxenergies"] + [test_brand]
    
    # Also update 13kg card spec
    updated_sizes = []
    for s in sizes:
        s_copy = dict(s)
        if s_copy.get("size") == "13kg":
            s_copy["burnTime"] = "🔥 Lasts ~2-3 Months (Verified Family Meal Prep)"
            s_copy["priceRefill"] = 3200.0
            s_copy["priceNewSet"] = 6700.0
        updated_sizes.append(s_copy)

    post_payload = {
        "lpgBrands": updated_brands,
        "lpgFittings": fittings,
        "lpgSizes": updated_sizes
    }
    r_post = requests.post(f"{BASE_URL}/app-config", json=post_payload)
    assert r_post.status_code == 200, f"POST failed: {r_post.text}"
    post_res = r_post.json()
    assert post_res.get("success"), "Save failed"
    print("Successfully saved updated config with Oryx Energies brand and modified 13kg card specs!")

    print("\n--- 4. Verifying Persistence via fresh GET ---")
    r_verify = requests.get(f"{BASE_URL}/app-config")
    v_data = r_verify.json().get("config", {})
    v_brands = v_data.get("lpgBrands", [])
    found_oryx = any(b.get("id") == "oryxenergies" for b in v_brands)
    assert found_oryx, "Oryx Energies brand was not found after persist!"
    print(f"Verified! Found {len(v_brands)} brands including Oryx Energies.")

    # Clean up test brand
    clean_brands = [b for b in v_brands if b.get("id") != "oryxenergies"]
    requests.post(f"{BASE_URL}/app-config", json={"lpgBrands": clean_brands})
    print("Cleaned up temporary brand test entry.")
    print("\nALL LPG ADMIN API TESTS PASSED PERFECTLY!")

if __name__ == "__main__":
    test_lpg_admin_flow()
