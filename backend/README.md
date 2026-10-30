# Reign Electronics & Mali Mali — Unified Backend API Server

An enterprise-grade Python & Flask RESTful API server engineered to power the entire **Reign Electronics & Mali Mali** ecosystem:
1. **Web Storefront & Admin Portal** (`EstateAgency/` and `EstateAgency/admin/`)
2. **Reign Electronics Android App** (`ReignAndroidApp/` — Customer & Admin)
3. **Reign Rider Android App** (`ReignRiderApp/` — Express LPG Gas & Product Delivery)

---

## 🚀 Key Features

- **Relational Persistence**: Built with SQLAlchemy supporting **PostgreSQL** in production with automatic, zero-config **SQLite** fallback for instant local execution.
- **Enterprise 12-Table Schema Architecture**:
  - `users`: Multi-role system directory (`customer`, `admin`, `rider`, `technician`, `pos_clerk`) with secure PBKDF2/SHA-256 password hashing.
  - `categories`: Normalized taxonomy (Computing, Audio, Smart Home, Appliances, Gaming, LPG Gas, Mali Mali, Hardware Tools).
  - `products`: Enterprise catalog with SKU, brand, barcode, retail price, cost price, stock, warranty, weight, specs JSON, and auto-updating stock statuses.
  - `orders`: Unified multi-channel order processing supporting Web Storefront checkout, in-store Point of Sale (POS) register, and LPG Gas dispatch.
  - `order_items`: Normalized order item breakdown with unit prices, quantities, and cascade deletion.
  - `payment_transactions`: Audit log of M-Pesa STK Push Express codes, checkout request IDs, card charges, and payment verification.
  - `lpg_cylinders`: Physical serial-numbered cylinder fleet tracking (Total, K-Gas, Afrigas, Rubis, ProGas) with tare/gross weights and inspection dates.
  - `store_branches`: Multi-branch regional depots (Molo Flagship & Central Refill Depot, Nairobi Experience Center, Nakuru Express Station) with coordinates and contact info.
  - `repair_tickets`: Complete device diagnostics, hardware fault analysis, priority, technician assignment, repair stages (`DIAGNOSTIC` ➔ `IN_REPAIR` ➔ `READY_FOR_PICKUP` ➔ `COMPLETED`), and cost estimates.
  - `rider_profiles`: Real-time rider telemetry (GPS coordinates, availability status, completed trip counts, and daily earnings).
  - `rider_trip_logs`: Historical audit of completed delivery routes, distances in km, and rider payouts.
  - `contact_messages`: Inbound customer support inquiries, categories, and resolution workflows.
- **Authentication**: JWT tokens (`Flask-JWT-Extended`) with flexible header inspection (`Authorization: Bearer <token>` or `X-User-Id`).
- **Payments**: M-Pesa STK Push Express simulation and webhook callback receiver.
- **Cross-Origin Resource Sharing (CORS)** enabled across all `/api/*` endpoints.

---

## 🛠 Tech Stack

- **Language**: Python 3.13+
- **Framework**: Flask 3.1+
- **ORM & DB**: Flask-SQLAlchemy 3.1+, PostgreSQL (`psycopg2-binary`) / SQLite
- **Security & Tokens**: Flask-JWT-Extended, Werkzeug Security
- **Cross-Origin**: Flask-Cors

---

## 📦 Quick Start

### 1. Synchronize SQL Database Scripts (shop_database_v2.sql)

#### A. SQLite Synchronization (50 Tables - Ready for Instant Run)
```powershell
.\backend\.venv\Scripts\python.exe .\backend\load_v2_to_sqlite.py
```
This adapts and loads `shop_database_v2.sql` directly into `reign_shop.db` with all 50 tables, indexes, brands, staff, suppliers, inventory, products, orders, and system settings.

#### B. PostgreSQL Direct Load
```powershell
# Interactive prompt:
.\backend\load_postgres.bat

# Or direct with password:
.\backend\.venv\Scripts\python.exe .\backend\load_postgres.py --password YOUR_PASSWORD
```
This automatically creates the `shopdb` database in PostgreSQL, executes `shop_database_v2.sql` with full extensions, enums, triggers, and analytical views, and writes the `DATABASE_URL` to `backend/.env`.

### 2. Launch Development API Server
```powershell
.\backend\.venv\Scripts\python.exe .\backend\run.py
```
Server runs on: **`http://127.0.0.1:5000`** (and accessible on LAN `0.0.0.0:5000` for physical Android devices).

### 3. Run Automated Endpoint Test Suite & DB Audit
```powershell
# Run unit and integration tests (8/8 pass):
.\backend\.venv\Scripts\python.exe .\backend\test_api.py

# Inspect all active database tables and row counts:
.\backend\.venv\Scripts\python.exe .\backend\inspect_db.py
```

---

## 🗄 PostgreSQL Configuration

To connect the backend to your PostgreSQL database instance:
1. Open `backend/.env` (or copy from `backend/.env.example`).
2. Set your `DATABASE_URL`:
```env
DATABASE_URL=postgresql://username:password@localhost:5432/reign_db
```
3. Run `.\backend\.venv\Scripts\python.exe .\backend\seed.py` to auto-generate all PostgreSQL tables.

---

## 📡 API Reference Overview

### 🔐 Authentication & 2-Step Verification (`/api/auth`)
| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/auth/register` | Register customer, rider, or tech with name, email, password |
| `POST` | `/api/auth/login` | Authenticate user (triggers 2FA challenge & email dispatch for admin accounts) |
| `POST` | `/api/auth/verify-2fa` | Verify 6-digit code with verification session token (`tempToken`) |
| `POST` | `/api/auth/resend-2fa` | Generate fresh 6-digit code and re-dispatch security email |
| `POST` | `/api/auth/send-otp` | Request one-time sign-in code via email or phone |
| `POST` | `/api/auth/login-otp` | Authenticate via one-time sign-in code |
| `GET` | `/api/auth/me` | Fetch authenticated profile and role |
| `GET` | `/api/auth/users` | List registered users (Admin) |

---

## 📧 Two-Factor (2FA) Email Dispatch Configuration

To send live 2FA verification codes directly from your email account:

1. Open [`backend/.env`](file:///c:/Users/HP/Desktop/EstateAgency/backend/.env).
2. Configure your SMTP provider credentials:

### Using Gmail (Recommended):
```env
MAIL_SERVER=smtp.gmail.com
MAIL_PORT=587
MAIL_USE_TLS=True
MAIL_USE_SSL=False
MAIL_USERNAME=your_email@gmail.com
MAIL_PASSWORD=your_16_digit_google_app_password
MAIL_DEFAULT_SENDER=your_email@gmail.com
MAIL_SENDER_NAME=Reign Electronics & Mali Mali
```

> **Generating a Google App Password**:
> 1. Go to your **Google Account** (https://myaccount.google.com).
> 2. Open **Security** ➔ **2-Step Verification**.
> 3. Scroll to the bottom and click **App Passwords**.
> 4. Create a new App Password named `Reign Shop` and paste the generated 16-character code into `MAIL_PASSWORD`.

*(If `MAIL_USERNAME` or `MAIL_PASSWORD` are left empty, the server automatically operates in local development mode, logging the generated security codes directly to the terminal console and the login screen for instant testing without network calls).*

### 🛍 Products & Inventory (`/api/products`)
| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/products` | Query products (`?category=Audio`, `?search=Blade`, `?inStock=true`) |
| `GET` | `/api/products/<id_or_sku>` | Fetch product details and specifications |
| `POST` | `/api/products` | Create new product (Admin) |
| `PUT` | `/api/products/<id_or_sku>` | Update product details, pricing, stock count |
| `DELETE` | `/api/products/<id_or_sku>` | Remove product from inventory |
| `GET` | `/api/products/categories` | Get category breakdown with product counts |

### 📦 Orders & POS (`/api/orders`)
| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/orders` | List orders (`?status=Delivered`, `?type=ecommerce`, `?riderId=RDR-801`) |
| `GET` | `/api/orders/<order_id>` | Get single order details |
| `POST` | `/api/orders` | Create order (auto-deducts inventory stock and increments sales) |
| `POST` | `/api/orders/pos-checkout` | Physical store POS register quick checkout |
| `PUT` | `/api/orders/<order_id>/status` | Update order/payment status |

### 🔧 Device Repairs & Care (`/api/repairs`)
| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/repairs` | List repairs (`?stage=IN_REPAIR`, `?search=MacBook`) |
| `GET` | `/api/repairs/<ticket_id>` | Fetch ticket by ticket ID (`REP-104`) or phone |
| `GET` | `/api/repairs/track` | Customer lookup by ticket ID or phone number |
| `POST` | `/api/repairs` | Intake new device repair ticket |
| `PUT` | `/api/repairs/<ticket_id>/stage` | Update stage (`DIAGNOSTIC` -> `IN_REPAIR` -> `READY_FOR_PICKUP` -> `COMPLETED`) |

### 🛵 Reign Rider Delivery (`/api/rider`)
| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/rider/profile` | Fetch rider stats, rating, and today's earnings (`?riderId=RDR-801`) |
| `PUT` | `/api/rider/profile` | Update GPS coordinates and online/offline toggle |
| `GET` | `/api/rider/orders` | View available delivery offers and active deliveries |
| `POST` | `/api/rider/orders/<order_id>/accept` | Accept delivery offer |
| `POST` | `/api/rider/orders/<order_id>/status` | Progress delivery (`PICKED_UP`, `ARRIVED`, `DELIVERED` - auto credits earnings) |

### 💳 Payments (`/api/payments`)
| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/payments/stk-push` | Trigger M-Pesa STK Push prompt to phone |
| `POST` | `/api/payments/callback` | Webhook receiver for instant payment settlement |

### 📊 Admin Analytics (`/api/stats`)
| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/stats/dashboard` | Real-time revenue, total orders, active repair load, low-stock alerts, top selling |

---

## 🚢 Production Deployment

### 1. Automated Deployment Readiness Audit
Before deploying to production, run the end-to-end audit:
```powershell
.\backend\.venv\Scripts\python.exe backend\check_deployment.py
```
This automatically verifies environment configurations, PostgreSQL/SQLite connectivity, relational schema tables, admin credentials, frontend and APK asset routes, and API responses.

### 2. Docker & Docker Compose Deployment (Recommended)
Deploy the full enterprise stack with PostgreSQL 16 and Waitress/Gunicorn in one command:
```bash
# Build and start services in the background
docker compose up --build -d

# View live container logs
docker compose logs -f web

# Health check
curl http://localhost:5000/api/health
```

### 3. Cloud PaaS Deployment (Render / Railway / Heroku)
The repository contains native configurations ready for cloud platforms:
- **Render**: Connect the repository to [Render.com](https://render.com) using the included `render.yaml` Blueprint for 1-click deployment of both the web service and managed PostgreSQL database.
- **Railway / Heroku / DigitalOcean**: Deploy directly; the root `Procfile` is preconfigured:
  ```text
  web: cd backend && gunicorn -c gunicorn.conf.py wsgi:app
  ```

### 4. Windows Production Execution
Run Waitress production WSGI server directly on Windows:
```powershell
.\backend\start_production.bat
```

