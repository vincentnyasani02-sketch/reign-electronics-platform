import subprocess
import time
import re
import os
import sys

def main():
    print("=" * 65)
    print("   REIGN ELECTRONICS — GLOBAL PUBLIC TESTING TUNNEL CONTROLLER")
    print("=" * 65)

    # 1. Start Localtunnel with free custom subdomain
    print("\n[*] Starting Primary Public Tunnel on free testing domain...")
    lt_cmd = ["npx.cmd", "-y", "localtunnel", "--port", "5000", "--subdomain", "reign-electronics-ke"]
    lt_proc = subprocess.Popen(lt_cmd, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, bufsize=1)

    lt_url = None
    start_t = time.time()
    while time.time() - start_t < 15:
        line = lt_proc.stdout.readline()
        if not line:
            break
        print(f"  [localtunnel] {line.strip()}")
        if "your url is:" in line.lower():
            match = re.search(r"https://[a-zA-Z0-9-]+\.loca\.lt", line)
            if match:
                lt_url = match.group(0)
                break

    # 2. Start Cloudflare Edge Quick Tunnel
    print("\n[*] Starting Secondary Cloudflare Global Edge Tunnel...")
    cf_exe = r"C:\Program Files (x86)\cloudflared\cloudflared.exe"
    cf_log = os.path.join(os.path.dirname(__file__), "scratch", "cf_public.log")
    os.makedirs(os.path.dirname(cf_log), exist_ok=True)
    if os.path.exists(cf_log):
        try: os.remove(cf_log)
        except Exception: pass

    cf_url = None
    cf_proc = None
    if os.path.exists(cf_exe):
        cf_cmd = [cf_exe, "tunnel", "--protocol", "http2", "--url", "http://127.0.0.1:5000", "--logfile", cf_log, "--loglevel", "info"]
        cf_proc = subprocess.Popen(cf_cmd)
        
        start_cf = time.time()
        while time.time() - start_cf < 20:
            time.sleep(1)
            if os.path.exists(cf_log):
                with open(cf_log, "r", encoding="utf-8", errors="ignore") as f:
                    data = f.read()
                    m = re.search(r"https://[a-zA-Z0-9-]+\.trycloudflare\.com", data)
                    if m:
                        cf_url = m.group(0)
                        break

    print("\n" + "=" * 65)
    print("   ACTIVE FREE TESTING DOMAINS — READY WORLDWIDE")
    print("=" * 65)
    if lt_url:
        print(f"  [1] Primary Testing Domain:  {lt_url}")
        print(f"      - Customer Website:      {lt_url}/")
        print(f"      - Admin Portal & POS:    {lt_url}/admin/")
        print(f"      - Mobile Apps API:       {lt_url}/api")
    if cf_url:
        print(f"  [2] Cloudflare Edge Mirror:  {cf_url}")
        print(f"      - Customer Website:      {cf_url}/")
        print(f"      - Admin Portal & POS:    {cf_url}/admin/")
        print(f"      - Mobile Apps API:       {cf_url}/api")
    print("=" * 65 + "\n")

    # Save active URLs to file for desktop shortcuts and scripts
    with open("active_public_domains.txt", "w") as f:
        f.write(f"PRIMARY_URL={lt_url or ''}\n")
        f.write(f"CLOUDFLARE_URL={cf_url or ''}\n")

    print("[*] Tunnels are active and serving traffic in the background.")
    try:
        while True:
            time.sleep(60)
    except KeyboardInterrupt:
        print("\nStopping tunnels...")
        if lt_proc: lt_proc.terminate()
        if cf_proc: cf_proc.terminate()

if __name__ == "__main__":
    main()
