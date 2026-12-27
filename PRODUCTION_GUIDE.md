# 🚀 Reign Electronics & Mali Mali — Production Deployment Guide
## Complete System — Market Ready v2.0.0

---

## System Overview

| Component | Technology | Status |
|---|---|---|
| Backend API | Python 3.13 + Flask + PostgreSQL | ✅ Production Ready |
| Web Storefront | HTML5 + CSS3 + Vanilla JS | ✅ Production Ready |
| Admin Web Portal | Bootstrap + Admin JS | ✅ Production Ready |
| Customer Android App | Kotlin + Jetpack Compose | ✅ Production Ready |
| Admin Android App | Kotlin + Jetpack Compose | ✅ Production Ready |
| Rider Android App | Kotlin + Jetpack Compose | ✅ Production Ready |
| Database | PostgreSQL 16 | ✅ Active |
| Authentication | JWT + 2FA Email OTP | ✅ Active |
| Payments | Safaricom M-PESA Daraja | ✅ Sandbox (go live anytime) |
| Email Notifications | Gmail SMTP | ✅ Active |
| Tunneling | Cloudflare Tunnel | ✅ Ready |

---

## Quick Start (Self-Hosted Windows PC)

### Step 1 — Start the Production Server
Double-click: **DEPLOY_PRODUCTION.bat**

This will:
- Start PostgreSQL if not running
- Create shopdb database if it doesn't exist
- Verify Python virtual environment
- Kill any process on port 5000
- Start Waitress WSGI server (16 threads)
- Run system health check

### Step 2 — Start Cloudflare Tunnel (Public Internet Access)
Double-click: **start_cloudflare_tunnel.bat**

This will:
- Connect to Cloudflare global edge network
- Generate a free HTTPS public URL instantly
- Auto-update M-PESA callback URL in .env
- Open your live store in the browser

---

## System Endpoints

| URL | Description |
|---|---|
| http://localhost:5000/ | Web Storefront (Customer) |
| http://localhost:5000/admin | Admin Portal |
| http://localhost:5000/api/health | API Health Check |
| http://localhost:5000/api/products | Product Catalog API |
| http://localhost:5000/api/orders | Orders API |
| http://localhost:5000/downloads/ | APK Downloads |

---

## Android APKs

| App | File | Users |
|---|---|---|
| Customer App | ReignElectronics-MoloHub-v1.0.0.apk | Customers |
| Admin App | ReignAdmin-v1.4.0-StaffReady.apk | Store managers |
| Rider App | ReignRider-v1.3.0-NotificationsReady.apk | Delivery riders |

---

## Default Admin Credentials
> **Change these after first login!**

- Email: admin@reignshop.com
- Password: Admin123!
- Role: SUPER_ADMIN

---

## Going Live with M-PESA

1. Register at https://developer.safaricom.co.ke (Daraja Portal)
2. Get Production Consumer Key + Consumer Secret
3. Update backend/.env with production credentials
4. Set MPESA_ENV=production
5. Restart server

---

## Security Checklist

- [x] .env file excluded from git
- [x] JWT authentication on all admin routes
- [x] HTTPS via Cloudflare (free DDoS protection)
- [x] Passwords hashed with bcrypt
- [x] 2FA email OTP for admin login
- [ ] Change admin password (Admin123!) — DO THIS NOW
- [ ] Update SECRET_KEY and JWT_SECRET_KEY to unique values
