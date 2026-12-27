import subprocess
import time
import re
import os
import sys
import threading
import json
import socket
import urllib.request
import ssl

CF_EXE = r"C:\Program Files (x86)\cloudflared\cloudflared.exe"
WORKSPACE_DIR = os.path.dirname(os.path.abspath(__file__))
STATUS_TXT = os.path.join(WORKSPACE_DIR, "active_public_domains.txt")
STATUS_JSON = os.path.join(WORKSPACE_DIR, "EstateAgency", "active_tunnel.json")
LOG_FILE = os.path.join(WORKSPACE_DIR, "cloudflared.log")
BACKEND_ENV = os.path.join(WORKSPACE_DIR, "backend", ".env")
BACKEND_DIR = os.path.join(WORKSPACE_DIR, "backend")
BACKEND_VENV_PYTHON = os.path.join(BACKEND_DIR, ".venv", "Scripts", "python.exe")
BACKEND_WSGI = os.path.join(BACKEND_DIR, "wsgi.py")
BACKEND_PORT = 5000

active_cf_url = None
current_proc = None
backend_proc = None
restart_requested = False
stop_requested = False

# ===================================================================
# BACKEND WATCHDOG — Ensures Waitress stays alive on port 5000
# ===================================================================

def is_backend_listening():
    """Check if something is listening on BACKEND_PORT."""
    try:
        s = socket.socket(socket.AF_INET, socket.SOCK_STREAM)
        s.settimeout(2)
        s.connect(("127.0.0.1", BACKEND_PORT))
        s.close()
        return True
    except Exception:
        return False

def start_backend():
    """Launch the Waitress WSGI backend as a child process."""
    global backend_proc
    if backend_proc and backend_proc.poll() is None:
        return  # Already running

    python_exe = BACKEND_VENV_PYTHON if os.path.exists(BACKEND_VENV_PYTHON) else "python.exe"
    if not os.path.exists(BACKEND_WSGI):
        print(f"  [!] Backend wsgi.py not found at: {BACKEND_WSGI}")
        return

    print(f"  [*] Starting backend server: {python_exe} wsgi.py (port {BACKEND_PORT})")
    try:
        backend_proc = subprocess.Popen(
            [python_exe, BACKEND_WSGI],
            cwd=BACKEND_DIR,
            stdout=subprocess.PIPE,
            stderr=subprocess.STDOUT,
            text=True,
            bufsize=1,
            creationflags=subprocess.CREATE_NO_WINDOW if sys.platform == "win32" else 0
        )
        # Drain stdout in background to avoid blocking
        def _drain(proc):
            try:
                for line in iter(proc.stdout.readline, ''):
                    if not line:
                        break
                    clean = line.rstrip()
                    if clean and ("ERROR" in clean.upper() or "exception" in clean.lower()):
                        print(f"  [backend] {clean}")
            except Exception:
                pass
        threading.Thread(target=_drain, args=(backend_proc,), daemon=True).start()
    except Exception as e:
        print(f"  [!] Failed to start backend: {e}")
        return

    # Wait up to 15 seconds for it to bind
    for i in range(15):
        time.sleep(1)
        if is_backend_listening():
            print(f"  [v] Backend API is ONLINE on port {BACKEND_PORT} (started in {i+1}s)")
            return
        if backend_proc.poll() is not None:
            print(f"  [!] Backend process exited with code {backend_proc.returncode}")
            break
    if not is_backend_listening():
        print(f"  [!] Backend did not start within 15 seconds. Will retry.")

def backend_watchdog():
    """Thread that keeps the backend alive by restarting it if it dies."""
    global backend_proc
    consecutive_failures = 0
    while not stop_requested:
        time.sleep(8)
        if stop_requested:
            break

        alive = backend_proc and backend_proc.poll() is None
        listening = is_backend_listening()

        if alive and listening:
            consecutive_failures = 0
            continue

        consecutive_failures += 1
        if not alive:
            reason = "process exited"
            rc = backend_proc.returncode if backend_proc else "N/A"
            print(f"  [!] Backend watchdog: {reason} (code {rc}). Restarting... (attempt {consecutive_failures})")
        elif not listening:
            reason = "port not responding"
            print(f"  [!] Backend watchdog: {reason}. Restarting... (attempt {consecutive_failures})")
            if backend_proc:
                try:
                    backend_proc.terminate()
                    backend_proc.wait(timeout=5)
                except Exception:
                    try: backend_proc.kill()
                    except Exception: pass

        time.sleep(2)
        start_backend()

        if consecutive_failures >= 5:
            print("  [!!] Backend failed 5 consecutive times. Cooling down 30s before retrying.")
            time.sleep(30)
            consecutive_failures = 0

def stop_backend():
    """Gracefully stop the backend process."""
    global backend_proc
    if backend_proc and backend_proc.poll() is None:
        print("  [*] Shutting down backend server...")
        try:
            backend_proc.terminate()
            backend_proc.wait(timeout=8)
        except Exception:
            try: backend_proc.kill()
            except Exception: pass
        print("  [v] Backend stopped.")

# ===================================================================
# UTILITY FUNCTIONS
# ===================================================================

def get_lan_ip():
    """Dynamically get the primary active LAN IP (e.g., Wi-Fi)."""
    try:
        s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
        s.connect(("8.8.8.8", 80))
        ip = s.getsockname()[0]
        s.close()
        return ip
    except Exception:
        return "127.0.0.1"

def update_backend_env(cf_url):
    """Keep backend/.env synced with active public URL for M-PESA & links."""
    if not os.path.exists(BACKEND_ENV) or not cf_url:
        return
    try:
        with open(BACKEND_ENV, "r", encoding="utf-8") as f:
            content = f.read()

        callback_url = f"{cf_url}/api/payments/callback"
        content = re.sub(r"MPESA_CALLBACK_URL=.*", f"MPESA_CALLBACK_URL={callback_url}", content)
        content = re.sub(r"PUBLIC_URL=.*", f"PUBLIC_URL={cf_url}", content)

        with open(BACKEND_ENV, "w", encoding="utf-8") as f:
            f.write(content)
        print(f"  [v] Synced backend/.env with PUBLIC_URL={cf_url}")
    except Exception as e:
        print(f"  [!] Failed to update backend/.env: {e}")

def update_desktop_shortcuts(cf_url):
    desktop = os.path.join(os.environ.get("USERPROFILE", r"C:\Users\HP"), "Desktop")
    lan_ip = get_lan_ip()
    primary = cf_url or f"http://{lan_ip}:5000"
    
    shortcuts = {
        "Reign Website (Cloud Host).url": f"{primary}/",
        "Reign Admin & POS (Cloud Host).url": f"{primary}/admin/",
        "Download Reign Customer App.url": f"{primary}/downloads/index.html",
        "Download Reign Admin Staff App.url": f"{primary}/downloads/index.html",
    }
    for fname, url in shortcuts.items():
        try:
            path = os.path.join(desktop, fname)
            with open(path, "w", encoding="utf-8") as f:
                f.write(f"[InternetShortcut]\nURL={url}\n")
        except Exception as e:
            print(f"  [!] Error creating shortcut {fname}: {e}")

def update_android_api_client(cf_url):
    """Keep all Android apps (Customer, Rider, Admin) synced with active Cloud Host tunnel URL."""
    if not cf_url:
        return
    new_url = f"{cf_url}/api"

    # 1. Customer App (ReignAndroidApp)
    api_client_path = os.path.join(WORKSPACE_DIR, "ReignAndroidApp", "app", "src", "main", "java", "com", "reign", "electronics", "data", "network", "ApiClient.kt")
    if os.path.exists(api_client_path):
        try:
            with open(api_client_path, "r", encoding="utf-8") as f:
                content = f.read()
            updated = re.sub(
                r'const val CLOUD_HOST_DEFAULT_URL = "[^"]+"',
                f'const val CLOUD_HOST_DEFAULT_URL = "{new_url}"',
                content
            )
            if updated != content:
                with open(api_client_path, "w", encoding="utf-8") as f:
                    f.write(updated)
                print(f"  [v] Synced Customer ApiClient.kt with Cloud Host URL: {new_url}")
        except Exception as e:
            print(f"  [!] Failed to update Customer ApiClient.kt: {e}")

    # 2. Rider App (ReignRiderApp)
    rider_client_path = os.path.join(WORKSPACE_DIR, "ReignRiderApp", "app", "src", "main", "java", "com", "reign", "rider", "data", "network", "RiderApiClient.kt")
    if os.path.exists(rider_client_path):
        try:
            with open(rider_client_path, "r", encoding="utf-8") as f:
                content = f.read()
            updated = re.sub(
                r'const val ONLINE_URL = "[^"]+"',
                f'const val ONLINE_URL = "{new_url}"',
                content
            )
            if updated != content:
                with open(rider_client_path, "w", encoding="utf-8") as f:
                    f.write(updated)
                print(f"  [v] Synced RiderApiClient.kt with Cloud Host URL: {new_url}")
        except Exception as e:
            print(f"  [!] Failed to update RiderApiClient.kt: {e}")

    # 3. Admin App (ReignAdminAndroidApp)
    admin_client_path = os.path.join(WORKSPACE_DIR, "ReignAdminAndroidApp", "app", "src", "main", "java", "com", "reign", "admin", "data", "api", "AdminApiClient.kt")
    if os.path.exists(admin_client_path):
        try:
            with open(admin_client_path, "r", encoding="utf-8") as f:
                content = f.read()
            updated = re.sub(
                r'const val DEFAULT_BASE_URL = "[^"]+"',
                f'const val DEFAULT_BASE_URL = "{new_url}"',
                content
            )
            updated = re.sub(
                r'var baseUrl: String = "[^"]+"',
                f'var baseUrl: String = "{new_url}"',
                updated
            )
            if updated != content:
                with open(admin_client_path, "w", encoding="utf-8") as f:
                    f.write(updated)
                print(f"  [v] Synced AdminApiClient.kt with Cloud Host URL: {new_url}")
        except Exception as e:
            print(f"  [!] Failed to update AdminApiClient.kt: {e}")

    # 4. Admin Repository default URL
    admin_repo_path = os.path.join(WORKSPACE_DIR, "ReignAdminAndroidApp", "app", "src", "main", "java", "com", "reign", "admin", "data", "repository", "AdminRepository.kt")
    if os.path.exists(admin_repo_path):
        try:
            with open(admin_repo_path, "r", encoding="utf-8") as f:
                content = f.read()
            updated = re.sub(
                r'DEFAULT_BASE_URL = "[^"]+"',
                f'DEFAULT_BASE_URL = "{new_url}"',
                content
            )
            if updated != content:
                with open(admin_repo_path, "w", encoding="utf-8") as f:
                    f.write(updated)
                print(f"  [v] Synced AdminRepository.kt with Cloud Host URL: {new_url}")
        except Exception as e:
            print(f"  [!] Failed to update AdminRepository.kt: {e}")

def publish_to_cloud_resolver(cf_url):
    """Publish the active cloud edge URL so mobile handsets discover it dynamically."""
    if not cf_url or "api.trycloudflare.com" in cf_url:
        return
    for attempt in range(3):
        try:
            req = urllib.request.Request(
                "https://ntfy.sh/reign_electronics_active_tunnel_v1",
                data=cf_url.encode("utf-8"),
                headers={"Title": "Active Reign Tunnel", "Priority": "1"}
            )
            urllib.request.urlopen(req, timeout=6)
            print(f"  [v] Published active Cloud Host to global resolver: {cf_url}")
            return
        except Exception as e:
            if attempt == 2:
                print(f"  [!] Failed to publish to global resolver: {e}")
            time.sleep(2)

def save_status(cf_url):
    global active_cf_url
    active_cf_url = cf_url
    lan_ip = get_lan_ip()
    local_url = f"http://{lan_ip}:5000"
    
    try:
        with open(STATUS_TXT, "w", encoding="utf-8") as f:
            f.write(f"CLOUDFLARE_URL={cf_url or ''}\n")
            f.write(f"LOCAL_WIFI_URL={local_url}\n")
            f.write(f"TIMESTAMP={int(time.time())}\n")

        os.makedirs(os.path.dirname(STATUS_JSON), exist_ok=True)
        with open(STATUS_JSON, "w", encoding="utf-8") as f:
            json.dump({
                "cloudflare_url": cf_url,
                "local_wifi_url": local_url,
                "api_endpoint": f"{cf_url}/api" if cf_url else f"{local_url}/api",
                "active": bool(cf_url)
            }, f, indent=2)

        # Save to temp file for batch scripts
        temp_dir = os.environ.get("TEMP", r"C:\Users\HP\AppData\Local\Temp")
        try:
            with open(os.path.join(temp_dir, "reign_cf_url.txt"), "w", encoding="utf-8") as f:
                f.write(cf_url or "")
        except Exception:
            pass

        update_backend_env(cf_url)
        update_desktop_shortcuts(cf_url)
        update_android_api_client(cf_url)
        publish_to_cloud_resolver(cf_url)
        print(f"[+] Status, .env, and Desktop shortcuts updated with Cloud URL: {cf_url}")
    except Exception as e:
        print(f"[!] Error updating status files: {e}")

# ===================================================================
# CLOUDFLARE TUNNEL MANAGEMENT
# ===================================================================

def pipe_reader(proc, log_f):
    global active_cf_url, restart_requested
    url_pattern = re.compile(r"https://[a-zA-Z0-9-]+\.trycloudflare\.com")
    
    for line in iter(proc.stdout.readline, ''):
        if not line or stop_requested:
            break
        try:
            log_f.write(line)
            log_f.flush()
        except Exception:
            pass
        
        # Capture Quick Tunnel URL
        m = url_pattern.search(line)
        if m:
            detected_url = m.group(0)
            if "api.trycloudflare.com" not in detected_url and detected_url != active_cf_url:
                print(f"\n[+] CLOUDFLARE EDGE TUNNEL READY: {detected_url}")
                save_status(detected_url)
                
        # Self-healing: Detect fatal tunnel disconnection on Cloudflare side
        lower = line.lower()
        if "unauthorized: tunnel not found" in lower:
            print("  [!] Cloudflare edge reported: 'Unauthorized: Tunnel not found'. Tunnel session expired.")
            print("  [*] Triggering automatic tunnel restart to acquire a new active endpoint...")
            restart_requested = True
            try:
                proc.terminate()
            except Exception:
                pass
            break

        if "error" in lower or "connection" in lower or "registered tunnel" in lower:
            clean = line.strip()
            print(f"  [cloudflared] {clean}")

def periodic_health_check():
    """Periodically verify that the public tunnel URL is actually responding."""
    global restart_requested, active_cf_url
    ctx = ssl.create_default_context()
    ctx.check_hostname = False
    ctx.verify_mode = ssl.CERT_NONE

    fail_count = 0
    while not stop_requested:
        time.sleep(25)
        if not active_cf_url or restart_requested:
            continue

        # Check local health first
        local_ok = False
        try:
            req = urllib.request.Request("http://127.0.0.1:5000/api/health", headers={"User-Agent": "ReignTunnelMonitor/1.0"})
            with urllib.request.urlopen(req, timeout=4) as resp:
                if resp.status == 200:
                    local_ok = True
        except Exception:
            local_ok = False

        if not local_ok:
            # Local server is down — the backend watchdog thread will handle restart
            # Don't blame cloudflared
            continue

        # Local server is healthy, now test public Cloudflare URL
        public_ok = False
        try:
            req = urllib.request.Request(f"{active_cf_url}/api/health", headers={"User-Agent": "ReignTunnelMonitor/1.0"})
            with urllib.request.urlopen(req, timeout=8, context=ctx) as resp:
                if resp.status == 200:
                    public_ok = True
        except Exception as e:
            # e.g., HTTP 530, DNS resolution failure, connection timeout
            pass

        if public_ok:
            fail_count = 0
        else:
            fail_count += 1
            print(f"  [!] Public tunnel health check failed ({fail_count}/3) for: {active_cf_url}")
            if fail_count >= 3:
                print("  [!] Public tunnel unresponsive 3 consecutive times while local server is healthy.")
                print("  [*] Restarting cloudflared to self-heal connection...")
                restart_requested = True
                fail_count = 0
                if current_proc:
                    try:
                        current_proc.terminate()
                    except Exception:
                        pass

# ===================================================================
# MAIN ENTRY POINT
# ===================================================================

def main():
    global active_cf_url, current_proc, restart_requested, stop_requested
    sys.stdout.reconfigure(encoding='utf-8', errors='replace')
    print("=" * 70)
    print("    REIGN ELECTRONICS — UNIFIED SYSTEM DAEMON")
    print("    Backend Watchdog + Cloudflare Edge Tunnel (Self-Healing)")
    print("=" * 70)

    # --- Step 1: Ensure Backend is Running ---
    print("\n[1/3] BACKEND SERVER")
    if is_backend_listening():
        print(f"  [v] Backend already listening on port {BACKEND_PORT}")
    else:
        start_backend()

    # Start backend watchdog thread (keeps it alive forever)
    bwd = threading.Thread(target=backend_watchdog, daemon=True)
    bwd.start()
    print("  [v] Backend watchdog thread active (auto-restart on crash)")

    # --- Step 2: Check cloudflared ---
    print("\n[2/3] CLOUDFLARE TUNNEL")
    if not os.path.exists(CF_EXE):
        print(f"  [!] cloudflared.exe not found at: {CF_EXE}")
        print("  [*] Running in LAN-only mode. Tunnel features disabled.")
        print("  [*] Backend watchdog will keep the server alive.")
        # Stay alive for the backend watchdog
        try:
            while not stop_requested:
                time.sleep(10)
        except KeyboardInterrupt:
            pass
        stop_backend()
        return

    lan_ip = get_lan_ip()
    print(f"  [*] Detected Local LAN IP: {lan_ip}")
    print(f"  [*] Local Store URL:      http://{lan_ip}:{BACKEND_PORT}/")

    # --- Step 3: Start Health Check + Tunnel Loop ---
    print("\n[3/3] STARTING SERVICES")
    hc_thread = threading.Thread(target=periodic_health_check, daemon=True)
    hc_thread.start()
    print("  [v] Tunnel health monitor active (25s interval, 3-strike restart)")

    while not stop_requested:
        restart_requested = False
        active_cf_url = None

        # Ensure backend is up before starting tunnel
        if not is_backend_listening():
            print("  [*] Waiting for backend to come online before starting tunnel...")
            for _ in range(20):
                if is_backend_listening():
                    break
                time.sleep(1)

        with open(LOG_FILE, "a", encoding="utf-8") as log_f:
            log_f.write(f"\n--- Tunnel Daemon Started at {time.ctime()} ---\n")
            
            cmd = [CF_EXE, "tunnel", "--url", f"http://127.0.0.1:{BACKEND_PORT}", "--protocol", "http2", "--no-autoupdate"]
            print("\n  [*] Launching Cloudflare Tunnel process...")
            try:
                proc = subprocess.Popen(cmd, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, bufsize=1)
                current_proc = proc
            except Exception as e:
                print(f"  [!] Failed to launch cloudflared: {e}")
                time.sleep(5)
                continue
            
            t = threading.Thread(target=pipe_reader, args=(proc, log_f), daemon=True)
            t.start()
            
            # Wait up to 30 seconds for initial URL
            for _ in range(30):
                if active_cf_url or restart_requested or proc.poll() is not None:
                    break
                time.sleep(1)
                
            if active_cf_url:
                print("\n" + "=" * 70)
                print(f"  [+] Active Cloud Edge URL:   {active_cf_url}")
                print(f"     - Storefront:            {active_cf_url}/")
                print(f"     - Backoffice & POS:      {active_cf_url}/admin/")
                print(f"     - Android App API:       {active_cf_url}/api")
                print(f"     - Downloads Center:      {active_cf_url}/downloads/index.html")
                print("=" * 70 + "\n")
            else:
                if not restart_requested:
                    print("  [!] Waiting for tunnel negotiation with Cloudflare...")

            try:
                while True:
                    if restart_requested:
                        print("  [*] Performing self-healing tunnel restart...")
                        try:
                            proc.terminate()
                            proc.wait(timeout=5)
                        except Exception:
                            try:
                                proc.kill()
                            except Exception:
                                pass
                        time.sleep(2)
                        break

                    ret = proc.poll()
                    if ret is not None:
                        print(f"  [!] cloudflared exited with code {ret}. Restarting in 3s...")
                        time.sleep(3)
                        break

                    time.sleep(5)
            except KeyboardInterrupt:
                print("\n[*] Shutting down Reign System...")
                stop_requested = True
                try:
                    proc.terminate()
                except Exception:
                    pass
                break

    # Clean shutdown
    stop_backend()
    print("[*] Reign System fully stopped.")

if __name__ == "__main__":
    main()
