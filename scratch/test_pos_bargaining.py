import json
import requests

BASE_URL = "http://127.0.0.1:5000/api"

def test_pos_bargain_flow():
    print("Testing POS Walk-in Customer Bargaining Flow...")

    # Scenario: Walk-in customer negotiates price on an item:
    # 1. Soundbar: Listed Price = 14,500. Cashier & customer agree on KSh 13,800 (-700 KSh bargain).
    # 2. Charging Cable: Listed Price = 500.
    # Total before basket discount = 13,800 + 500 = 14,300.
    # Customer then negotiates flat basket total: "Nipe na 14,000 flat" (-300 KSh flat round-off discount).
    # Final payable = 14,000.
    # Total customer savings = 700 (item bargain) + 300 (basket discount) = 1,000 KSh!

    order_payload = {
        "orderType": "pos",
        "customerName": "Kamau Walk-in (Negotiated)",
        "customerPhone": "0712987654",
        "paymentMethod": "CASH",
        "paymentStatus": "PAID",
        "status": "DELIVERED",
        "deliveryAddress": "In-Store POS Counter",
        "items": [
            {
                "id": "PROD-AUDIO-1",
                "title": "Sony Dolby Soundbar 300W",
                "price": 14500.0,
                "effectiveUnitPrice": 13800.0,
                "bargainedPrice": 13800.0,
                "isBargained": True,
                "bargainSavings": 700.0,
                "quantity": 1
            },
            {
                "id": "PROD-ACC-1",
                "title": "Braided Type-C Fast Cable",
                "price": 500.0,
                "effectiveUnitPrice": 500.0,
                "bargainedPrice": None,
                "isBargained": False,
                "bargainSavings": 0.0,
                "quantity": 1
            }
        ],
        "subtotal": 14300.0,
        "discountAmount": 300.0,
        "total": 14000.0,
        "cashTendered": 14000.0
    }

    res = requests.post(f"{BASE_URL}/orders/pos-checkout", json=order_payload)
    print(f"Checkout Status Code: {res.status_code}")
    res_data = res.json()
    print(f"Checkout Response: {json.dumps(res_data, indent=2)}")
    assert res.status_code in [200, 201], f"Expected 200/201, got {res.status_code}"
    order_id = res_data.get("order", {}).get("order_id") or res_data.get("order_id")
    print(f"Created POS Order ID: {order_id}")

    # Check shift summary
    summary_res = requests.get(f"{BASE_URL}/orders/pos-summary")
    print(f"POS Summary Status Code: {summary_res.status_code}")
    summary_data = summary_res.json()
    print(f"POS Summary: {json.dumps(summary_data, indent=2)}")
    assert summary_data["success"] is True
    print("ALL POS BARGAINING INTEGRATION TESTS PASSED!")

if __name__ == "__main__":
    test_pos_bargain_flow()
