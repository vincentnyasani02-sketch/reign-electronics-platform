import os
import sys
import json
import logging

logging.basicConfig(level=logging.ERROR)

def run_check():
    print("=" * 65)
    print("  REIGN ELECTRONICS & MALI MALI — DEPLOYMENT READINESS CHECK")
    print("=" * 65)
    
    overall_ok = True
    
    # 1. Environment & Path Resolution
    print("\n[1/7] Environment & Directory Checks...")
    current_dir = os.path.dirname(os.path.abspath(__file__))
    workspace_root = os.path.dirname(current_dir)
    print(f"  * Workspace Root: {workspace_root}")
    print(f"  * Backend Dir:    {current_dir}")
    
    env_file = os.path.join(current_dir, ".env")
    if os.path.isfile(env_file):
        print(f"  [PASS] .env file detected ({os.path.getsize(env_file)} bytes)")
    else:
        print("  [WARN] .env not found; relying on system environment variables")
        
    # 2. Frontend Assets Check
    print("\n[2/7] Web Storefront & Admin Portal Verification...")
    from app import FRONTEND_DIR
    print(f"  * Resolved Frontend Dir: {FRONTEND_DIR}")
    
    critical_frontend_files = [
        "index.html",
        "admin/index.html",
        "admin/login.html",
        "admin/pos.html",
        "admin/products.html",
        "admin/orders.html",
        "admin/repairs.html",
        "admin/settings.html",
        "assets/js/main.js",
        "admin/assets/js/admin.js",
        "downloads/reign-express.apk"
    ]
    for rel_f in critical_frontend_files:
        full_p = os.path.join(FRONTEND_DIR, rel_f)
        if os.path.isfile(full_p):
            size_kb = os.path.getsize(full_p) / 1024
            print(f"  [PASS] {rel_f:<30} ({size_kb:.1f} KB)")
        else:
            print(f"  [FAIL] Missing frontend file: {rel_f}")
            overall_ok = False

    # 3. Application Bootstrapping
    print("\n[3/7] Flask Application & Configuration Bootstrapping...")
    try:
        from app import create_app, db
        app = create_app()
        print(f"  [PASS] Flask app created successfully")
        print(f"  * Active DB Engine: {app.config.get('DB_ENGINE')}")
    except Exception as e:
        print(f"  [FAIL] Failed to create Flask app: {e}")
        return False

    # 4. Database Connectivity & Table Check
    print("\n[4/7] Database & Models Verification...")
    with app.app_context():
        try:
            from sqlalchemy import inspect
            inspector = inspect(db.engine)
            tables = inspector.get_table_names()
            print(f"  [PASS] Connected to database: {len(tables)} tables discovered")
            
            # Check core tables
            required_tables = ["users", "categories", "products", "orders", "repair_tickets", "lpg_cylinders", "store_branches"]
            for tbl in required_tables:
                if tbl in tables:
                    from sqlalchemy import text
                    count = db.session.execute(text(f"SELECT COUNT(*) FROM {tbl}")).scalar()
                    print(f"  [PASS] Table '{tbl}': {count} records")
                else:
                    print(f"  [FAIL] Required table missing: {tbl}")
                    overall_ok = False
        except Exception as e:
            print(f"  [FAIL] Database check failed: {e}")
            overall_ok = False

    # 5. Core Admin Account Check
    print("\n[5/7] Core User Authentication Check...")
    with app.app_context():
        from app.models.user import User
        admin_user = User.query.filter_by(email="admin@reignshop.com").first()
        if admin_user:
            print(f"  [PASS] Admin account found: {admin_user.email} (Role: {admin_user.role})")
        else:
            print("  [WARN] Default admin@reignshop.com not found. Checking any admin...")
            any_admin = User.query.filter_by(role="admin").first()
            if any_admin:
                print(f"  [PASS] Admin account found: {any_admin.email}")
            else:
                print("  [FAIL] No admin account registered in database")
                overall_ok = False

    # 6. WSGI Test Client Endpoint Audits
    print("\n[6/7] HTTP Endpoint Integration Audits...")
    client = app.test_client()
    endpoints_to_test = [
        ("/", 200, "Web Storefront Index"),
        ("/admin/", 200, "Admin Portal Index"),
        ("/api/health", 200, "API Health Endpoint"),
        ("/api/products", 200, "Products Catalog API"),
        ("/api/app-config", 200, "App Configuration API"),
        ("/downloads/reign-express.apk", 200, "Android APK Download Route"),
        ("/robots.txt", 200, "Robots.txt SEO Route"),
    ]
    for url, exp_code, label in endpoints_to_test:
        try:
            res = client.get(url)
            if res.status_code == exp_code:
                print(f"  [PASS] {label:<28} -> HTTP {res.status_code}")
            else:
                print(f"  [FAIL] {label:<28} -> Expected {exp_code}, Got {res.status_code}")
                overall_ok = False
        except Exception as e:
            print(f"  [FAIL] {label} threw exception: {e}")
            overall_ok = False

    # 7. Deployment Artifacts Summary
    print("\n[7/7] Production Deployment Manifests Check...")
    manifest_files = [
        "Dockerfile",
        ".dockerignore",
        "docker-compose.yml",
        "Procfile",
        "render.yaml",
        "backend/gunicorn.conf.py",
        "backend/requirements.txt",
        "backend/.env.example"
    ]
    for mf in manifest_files:
        full_mf = os.path.join(workspace_root, mf)
        if os.path.isfile(full_mf):
            print(f"  [PASS] Deployment config: {mf:<25} ({os.path.getsize(full_mf)} bytes)")
        else:
            print(f"  [FAIL] Missing manifest file: {mf}")
            overall_ok = False

    print("\n" + "=" * 65)
    if overall_ok:
        print("  RESULT: ALL CHECKS PASSED - SYSTEM IS 100% DEPLOYMENT READY!")
    else:
        print("  RESULT: SOME CHECKS FAILED - PLEASE REVIEW LOGS ABOVE.")
    print("=" * 65 + "\n")
    return overall_ok

if __name__ == "__main__":
    success = run_check()
    sys.exit(0 if success else 1)
