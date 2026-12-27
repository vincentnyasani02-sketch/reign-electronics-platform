# Reign Electronics & Mali Mali — 100% Free Cloud Migration Guide

This guide walks you through migrating the entire Reign Electronics & Mali Mali platform from your local computer to a **100% permanently free cloud infrastructure**.

---

## 1. System Architecture Overview

| Component | Cloud Provider | Free Tier Specification | Cost |
| :--- | :--- | :--- | :--- |
| **Backend & Web Storefront** | [Render.com](https://render.com) or [Koyeb.com](https://koyeb.com) | 512 MB RAM, Python 3.13, Free SSL, Custom Domain | **$0.00** |
| **PostgreSQL Database** | [Neon.tech](https://neon.tech) | 0.5 GB Serverless PostgreSQL 16, **Never Expires** | **$0.00** |
| **Mobile APK Hosting** | GitHub Releases | Fast Global CDN, Unlimited Bandwidth | **$0.00** |
| **Uptime Keep-Alive** | [Cron-job.org](https://cron-job.org) | Pings `/api/health` every 10 min to keep service awake | **$0.00** |
| **Total Monthly Cost** | | | **$0.00 / month forever** |

---

## 2. Why Migrate to the Cloud?

* **No Need to Keep Your PC Running**: Your store runs 24/7 independently.
* **Permanent Domain**: No more random Cloudflare URLs that break when your PC restarts.
* **Android Apps Never Disconnect**: Customer, Rider, and Admin apps connect to one permanent URL (`https://your-app.onrender.com`).
* **Reliable M-Pesa Callbacks**: Safaricom Daraja can always reach your webhook without tunneling issues.

---

## 3. Step-by-Step Migration Instructions

### Step 1: Create Your Free Cloud Database on Neon.tech (2 Minutes)

1. Go to [https://neon.tech](https://neon.tech) and click **Sign Up** (Sign in with Google or GitHub — **no credit card required**).
2. Click **Create Project**:
   * **Project Name**: `reign-shop`
   * **Region**: Choose the closest region (e.g. `Europe (Frankfurt)` or `US East`).
3. Neon will display your **Connection Details**:
   * Copy the `Connection String` (starts with `postgresql://...`).
   * Example: `postgresql://alex:AbCdEf123@ep-cool-forest-12345.eu-central-1.aws.neon.tech/neondb?sslmode=require`

---

### Step 2: Migrate Your Local Database to Neon

Your local database has already been exported to `backend/shopdb_backup.sql` (49 users, 23 products, 59 orders, store configurations, loyalty points).

To upload your data to Neon, open PowerShell in your project folder and run:

```powershell
& "backend\.venv\Scripts\python.exe" backend\migrate_to_cloud_db.py "YOUR_NEON_CONNECTION_STRING"
```

The script will automatically upload all tables, indexes, and records, and verify the counts.

---

### Step 3: Push Your Code to GitHub

1. If you haven't created a GitHub repository yet, go to [https://github.com/new](https://github.com/new) and create a repository named `reign-electronics-store` (can be Private or Public).
2. In your terminal:

```powershell
git add .
git commit -m "Prepare 100% free cloud deployment"
git remote add origin https://github.com/YOUR_GITHUB_USERNAME/reign-electronics-store.git
git branch -M main
git push -u origin main
```

---

### Step 4: Deploy on Render.com (1-Click)

1. Sign up or log in to [https://render.com](https://render.com) using your GitHub account.
2. Click **New +** > **Web Service**.
3. Select your `reign-electronics-store` repository.
4. Fill in the settings:
   * **Name**: `reign-electronics-store`
   * **Region**: Frankfurt (or nearest)
   * **Branch**: `main`
   * **Runtime**: `Python 3`
   * **Build Command**: `pip install --upgrade pip && pip install -r backend/requirements.txt`
   * **Start Command**: `cd backend && gunicorn -c gunicorn.conf.py wsgi:app`
   * **Instance Type**: **Free**
5. Under **Environment Variables**, add:
   * `PYTHON_VERSION`: `3.13.0`
   * `FRONTEND_DIR`: `EstateAgency`
   * `FLASK_DEBUG`: `False`
   * `DATABASE_URL`: *(Paste your Neon connection string from Step 1)*
   * `SECRET_KEY`: *(Any random 32-character string)*
   * `JWT_SECRET_KEY`: *(Any random 32-character string)*
   * `CORS_ORIGINS`: `*`
   * `MPESA_ENV`: `sandbox` (or `production` when live)
   * `MPESA_SHORTCODE`: `174379`
   * `MPESA_PASSKEY`: `bfb279f9aa9bdbcf158e97dd71a467cd2e0c893059b10f78e6b72ada1ed2c919`
   * `MPESA_CONSUMER_KEY`: *(Your Daraja consumer key)*
   * `MPESA_CONSUMER_SECRET`: *(Your Daraja consumer secret)*
   * `MPESA_CALLBACK_URL`: `https://reign-electronics-store.onrender.com/api/orders/mpesa-callback`
   * `PUBLIC_URL`: `https://reign-electronics-store.onrender.com`
6. Click **Deploy Web Service**!
7. In about 2–3 minutes, your store will be live at:
   `https://reign-electronics-store.onrender.com`

---

### Step 5: Keep Free Tier Awake 24/7 (Optional but Recommended)

Render's free tier sleeps after 15 minutes of inactivity to save resources, causing a 30-second delay on the very first visit.

To keep it running **24/7 without ever sleeping**:
1. Go to [https://cron-job.org](https://cron-job.org) (100% Free).
2. Create a free recurring job:
   * **URL**: `https://reign-electronics-store.onrender.com/api/health`
   * **Schedule**: Every 10 minutes (`*/10 * * * *`).
3. Your server will stay warm and fast around the clock!

---

### Step 6: Update Android Apps with Your Permanent Domain

Now that your URL is permanent:
1. Update `CLOUD_HOST_DEFAULT_URL` in `ApiClient.kt` across the 3 Android projects:
   * `ReignAndroidApp/app/src/main/java/com/reign/electronics/data/network/ApiClient.kt`
   * `ReignRiderApp/app/src/main/java/com/reign/rider/data/network/RiderApiClient.kt`
   * `ReignAdminAndroidApp/app/src/main/java/com/reign/admin/data/api/AdminApiClient.kt`
2. Set the constant to:
   ```kotlin
   const val CLOUD_HOST_DEFAULT_URL = "https://reign-electronics-store.onrender.com"
   ```
3. Rebuild the final APKs. You will never need to update the server URL again!
