import os
import sys
import argparse

current_dir = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, current_dir)

from app.services.mpesa_service import daraja_service

def show_status():
    print("=" * 65)
    print("      SAFARICOM M-PESA DARAJA — CONFIGURATION & DIAGNOSTICS")
    print("=" * 65)
    daraja_service._refresh_config()
    
    env_str = daraja_service.env.upper()
    has_key = bool(daraja_service.consumer_key)
    has_sec = bool(daraja_service.consumer_secret)
    shortcode = daraja_service.shortcode
    tx_type = daraja_service.till_or_paybill
    cb_url = daraja_service._resolve_callback_url()
    
    print(f"  * Environment:      {env_str}")
    print(f"  * Shortcode / Till: {shortcode} ({tx_type})")
    print(f"  * Consumer Key:     {'[CONFIGURED]' if has_key else '[EMPTY - SIMULATION MODE]'}")
    print(f"  * Consumer Secret:  {'[CONFIGURED]' if has_sec else '[EMPTY - SIMULATION MODE]'}")
    print(f"  * Active Callback:  {cb_url}")
    print("=" * 65)
    
    if has_key and has_sec:
        print("\n[*] Testing Daraja OAuth Access Token connection...")
        token = daraja_service.get_access_token()
        if token:
            print(f"  [SUCCESS] Valid Daraja OAuth Token received: {token[:12]}...")
            return True
        else:
            print("  [ERROR] Failed to obtain OAuth token from Safaricom. Check credentials/network.")
            return False
    else:
        print("\n[i] Daraja keys are empty. The system currently runs in Simulated STK Mode.")
        print("    (Prompts simulate instant acceptance for testing without real charges).")
        return None

def send_test_stk(phone, amount=1.0):
    print(f"\n[*] Triggering test M-Pesa STK push for KSh {amount} to {phone}...")
    daraja_service._refresh_config()
    res = daraja_service.trigger_stk_push(phone=phone, amount=amount, order_id="TEST-STK-001")
    print("\n" + "-" * 65)
    print(f"  Live Daraja Call: {res.get('is_live_daraja')}")
    print(f"  Status Message:   {res.get('customer_message')}")
    print(f"  Checkout Req ID:  {res.get('checkout_request_id')}")
    print("-" * 65)
    return res

def set_credentials(env, key, secret, shortcode, passkey, tx_type="CustomerPayBillOnline"):
    env_path = os.path.join(current_dir, ".env")
    if not os.path.isfile(env_path):
        print("[!] .env not found")
        return
    
    with open(env_path, "r", encoding="utf-8") as f:
        lines = f.readlines()
        
    updates = {
        "MPESA_ENV": env.strip(),
        "MPESA_CONSUMER_KEY": key.strip(),
        "MPESA_CONSUMER_SECRET": secret.strip(),
        "MPESA_SHORTCODE": shortcode.strip(),
        "MPESA_PASSKEY": passkey.strip(),
        "MPESA_TYPE": tx_type.strip()
    }
    
    new_lines = []
    keys_written = set()
    for line in lines:
        matched = False
        for k, v in updates.items():
            if line.startswith(f"{k}="):
                new_lines.append(f"{k}={v}\n")
                keys_written.add(k)
                matched = True
                break
        if not matched:
            new_lines.append(line)
            
    for k, v in updates.items():
        if k not in keys_written:
            new_lines.append(f"{k}={v}\n")
            
    with open(env_path, "w", encoding="utf-8") as f:
        f.writelines(new_lines)
        
    print(f"[v] Saved M-Pesa configuration ({env}) to .env!")

if __name__ == "__main__":
    parser = argparse.ArgumentParser(description="M-Pesa Configuration & Test CLI")
    parser.add_argument("--status", action="store_true", help="Check current M-Pesa setup")
    parser.add_argument("--test", type=str, help="Send test STK push to phone number (e.g. 0712345678)")
    parser.add_argument("--amount", type=float, default=1.0, help="Amount for test STK (default: 1.0)")
    parser.add_argument("--set", action="store_true", help="Configure new credentials")
    parser.add_argument("--env", type=str, default="sandbox", help="sandbox or production")
    parser.add_argument("--key", type=str, default="", help="Consumer Key")
    parser.add_argument("--secret", type=str, default="", help="Consumer Secret")
    parser.add_argument("--shortcode", type=str, default="174379", help="Shortcode or Till")
    parser.add_argument("--passkey", type=str, default="bfb279f9aa9bdbcf158e97dd71a467cd2e0c893059b10f78e6b72ada1ed2c919")
    parser.add_argument("--type", type=str, default="CustomerPayBillOnline")
    
    args = parser.parse_args()
    
    if args.set:
        set_credentials(args.env, args.key, args.secret, args.shortcode, args.passkey, args.type)
        show_status()
    elif args.test:
        send_test_stk(args.test, args.amount)
    else:
        show_status()
