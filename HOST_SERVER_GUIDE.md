# 🖥 Reign Electronics & Mali Mali — Host Server Guide

Your Windows PC has been configured to serve as the **central host server** for the entire **Reign Electronics & Mali Mali** ecosystem (Web Store, Admin & POS Portal, Database, and Android Apps).

---

## 🌐 Server Connection Endpoints

### 1. On This Host PC:
| Service | URL |
|---|---|
| **Web Storefront** | [http://localhost:5000](http://localhost:5000) |
| **Admin & POS Portal** | [http://localhost:5000/admin/](http://localhost:5000/admin/) |
| **Backend REST API** | [http://localhost:5000/api](http://localhost:5000/api) |
| **System Health Check** | [http://localhost:5000/api/health](http://localhost:5000/api/health) |

### 2. From Any Phone, Tablet, or Laptop on the Same Wi-Fi / LAN:
| Service | Wi-Fi LAN URL |
|---|---|
| **Web Storefront** | `http://192.168.100.191:5000` |
| **Admin & POS Portal** | `http://192.168.100.191:5000/admin/` |
| **Android Apps API** | `http://192.168.100.191:5000/api` |
| **APK Direct Download** | `http://192.168.100.191:5000/downloads/reign-express.apk` |

*(If your router assigns a new IP address in the future, run `server_status.bat` to see your new IP instantly).*

### 3. Remote Access Outside Wi-Fi (4G Mobile Data & M-Pesa STK Callbacks):
When you run `start_cloudflare_tunnel.bat` (or `start_host_server.bat`), it connects through **Cloudflare Global Edge Tunneling**, giving you an instant secure public HTTPS URL (e.g. `https://xxxx.trycloudflare.com`) with zero interstitial browser warnings, full DDoS protection, and automatic M-PESA webhook updating.

---

## ⚙️ Host PC Setup Completed

1. **Windows Defender Firewall Configured**:
   - Inbound TCP Rule **`ReignServer5000`** is active. Other devices on your network can connect without being blocked by Windows security.
2. **PostgreSQL Database Service**:
   - Service `postgresql-x64-16` / `postgresql-x64-18` is set to **Automatic**. It starts automatically in the background whenever this PC powers on.
3. **High-Performance Production Engine**:
   - Running Waitress enterprise WSGI server on `0.0.0.0:5000` with 16 worker threads and connection pooling.
4. **Proxy & Cross-Origin Ready**:
   - Configured with `ProxyFix` and dynamic origin resolution for Android devices and web clients.

---

## 🎮 Host Server Control Scripts

All scripts are located in the project root:

| Script | Purpose |
|---|---|
| **`DEPLOY_PRODUCTION.bat`** | Master production system launcher with PostgreSQL & Waitress WSGI (16 threads) |
| **`start_cloudflare_tunnel.bat`** | Instant Cloudflare Global Edge HTTPS Tunnel with auto M-PESA callback sync |
| **`start_host_server.bat`** | Master 1-click launcher with live dashboard, LAN IP display & tunnel status |
| **`server_status.bat`** | Check if server is running, test `/api/health`, and view active IP |
| **`start_server_background.vbs`** | Silently start the server in the background (no open console window) |
| **`stop_host_server.bat`** | Cleanly shut down the backend server and any active tunnels |
| **`install_autostart.bat`** | **Run once** to make the server start automatically when your PC boots up |
| **`uninstall_autostart.bat`** | Remove auto-start from Windows boot |

---

## 📱 Connecting Android Handsets

1. **Customer & Admin App (`ReignElectronics-MoloHub-v1.0.0.apk`)**:
   - Install the APK on your phone.
   - Connect the phone to the same Wi-Fi network as this PC.
   - The app's `ApiClient.kt` already includes `http://192.168.100.191:5000/api` in its candidate list and connects automatically.
2. **Rider App (`ReignRider-MoloHub-v1.0.0.apk`)**:
   - Rider app connects to the same backend for instant dispatch, GPS telemetry, and order status updates.

---

## 🔐 Default Admin Account
- **Email**: `admin@reignshop.com`
- **Role**: `SUPER_ADMIN`
- **Password**: Standard shop password (configured in PostgreSQL database)
