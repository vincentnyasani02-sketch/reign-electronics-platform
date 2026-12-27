import os
import time
import logging
from flask import Flask, jsonify, send_from_directory, request
from flask_sqlalchemy import SQLAlchemy
from flask_jwt_extended import JWTManager
from flask_cors import CORS
from app.config import Config

db = SQLAlchemy()
jwt = JWTManager()

def resolve_frontend_dir():
    base_backend = os.path.dirname(os.path.dirname(__file__))
    repo_root = os.path.abspath(os.path.join(base_backend, ".."))
    candidates = []
    env_dir = os.getenv("FRONTEND_DIR")
    if env_dir:
        candidates.extend([
            env_dir,
            os.path.join(env_dir, "EstateAgency"),
            os.path.join(repo_root, env_dir),
            os.path.join(repo_root, env_dir, "EstateAgency"),
        ])
    candidates.extend([
        os.path.join(repo_root, "EstateAgency"),
        os.path.join(repo_root, "EstateAgency", "EstateAgency"),
        os.path.join(base_backend, "EstateAgency"),
        os.path.join(base_backend, "EstateAgency", "EstateAgency"),
        "/app/EstateAgency",
        "/app/EstateAgency/EstateAgency",
    ])
    for cand in candidates:
        abs_cand = os.path.abspath(cand)
        if os.path.isfile(os.path.join(abs_cand, "index.html")):
            return abs_cand
    for cand in candidates:
        abs_cand = os.path.abspath(cand)
        if os.path.isdir(abs_cand):
            return abs_cand
    return os.path.join(repo_root, "EstateAgency")

FRONTEND_DIR = resolve_frontend_dir()

def create_app(config_class=Config):
    app = Flask(__name__)
    app.config.from_object(config_class)

    # Reverse proxy support (Render, Railway, Nginx, AWS, Cloudflare)
    try:
        from werkzeug.middleware.proxy_fix import ProxyFix
        app.wsgi_app = ProxyFix(app.wsgi_app, x_for=1, x_proto=1, x_host=1, x_port=1, x_prefix=1)
    except Exception as e:
        logging.getLogger("ReignAPI").warning(f"Could not initialize ProxyFix: {e}")

    # Logging setup
    logging.basicConfig(level=logging.INFO)
    logger = logging.getLogger("ReignAPI")
    logger.info(f"==> Booting Reign Backend API with DB: {app.config['DB_ENGINE']}")
    logger.info(f"==> Serving frontend from: {FRONTEND_DIR}")

    # Initialize extensions
    db.init_app(app)
    jwt.init_app(app)
    
    cors_origins = app.config.get("CORS_ORIGIN_WHITELIST", "*")
    if cors_origins == "*":
        CORS(app, resources={r"/api/*": {"origins": "*"}}, supports_credentials=True)
    else:
        origins_list = [o.strip() for o in cors_origins.split(",") if o.strip()]
        CORS(app, resources={r"/api/*": {"origins": origins_list}}, supports_credentials=True)

    from app.services.cache_service import cache
    from app.services.http_efficiency import apply_compression, add_static_cache_headers

    http_logger = logging.getLogger("ReignHTTP")

    @app.before_request
    def log_incoming_request():
        from flask import request
        if request.path != "/api/health":
            http_logger.info(f"--> [{request.method}] {request.path} (from {request.remote_addr})")

    # Storefront & Admin Portal Serving with Gzip Compression
    @app.after_request
    def post_process_response(response):
        response.headers["ngrok-skip-browser-warning"] = "1"
        response.headers["bypass-tunnel-reminder"] = "1"
        try:
            from flask import request
            if request.path != "/api/health":
                http_logger.info(f"<-- [{request.method}] {request.path} -> {response.status_code}")
        except Exception:
            pass
        return apply_compression(response)

    @app.route("/", methods=["GET"])
    def serve_index():
        if os.path.exists(os.path.join(FRONTEND_DIR, "index.html")):
            resp = send_from_directory(FRONTEND_DIR, "index.html")
            return add_static_cache_headers(resp, "index.html")
        return jsonify({
            "service": "Reign Electronics & Mali Mali Unified API",
            "version": "1.0.0",
            "status": "Online",
            "database": app.config['DB_ENGINE'],
            "docs": "/api/health"
        })

    @app.route("/admin", methods=["GET"])
    @app.route("/admin/", methods=["GET"])
    def serve_admin():
        resp = send_from_directory(os.path.join(FRONTEND_DIR, "admin"), "index.html")
        return add_static_cache_headers(resp, "index.html")

    @app.route("/admin/<path:filename>", methods=["GET"])
    def serve_admin_files(filename):
        admin_dir = os.path.join(FRONTEND_DIR, "admin")
        if os.path.isfile(os.path.join(admin_dir, filename)):
            resp = send_from_directory(admin_dir, filename)
            return add_static_cache_headers(resp, filename)
        if os.path.isfile(os.path.join(admin_dir, "index.html")):
            resp = send_from_directory(admin_dir, "index.html")
            return add_static_cache_headers(resp, "index.html")
        return jsonify({"success": False, "error": "Admin page not found"}), 404

    @app.route("/downloads", methods=["GET"])
    @app.route("/downloads/", methods=["GET"])
    @app.route("/downloads/<path:filename>", methods=["GET"])
    def serve_downloads(filename="index.html"):
        downloads_dir = os.path.join(FRONTEND_DIR, "downloads")
        if not filename:
            filename = "index.html"
        if os.path.exists(os.path.join(downloads_dir, filename)):
            mimetype = "application/vnd.android.package-archive" if filename.endswith(".apk") else None
            resp = send_from_directory(downloads_dir, filename, mimetype=mimetype, as_attachment=False)
            return add_static_cache_headers(resp, filename)
        return jsonify({"success": False, "error": "Download file not found"}), 404

    @app.route("/robots.txt", methods=["GET"])
    def serve_robots():
        robots_file = os.path.join(FRONTEND_DIR, "robots.txt")
        if os.path.exists(robots_file):
            return send_from_directory(FRONTEND_DIR, "robots.txt")
        return "User-agent: *\nAllow: /\nDisallow: /admin/\nDisallow: /api/\n", 200, {"Content-Type": "text/plain"}

    @app.route("/<path:filename>", methods=["GET"])
    def serve_frontend_files(filename):
        if filename.startswith("api/"):
            return jsonify({"success": False, "error": "Endpoint not found"}), 404
        if os.path.exists(os.path.join(FRONTEND_DIR, filename)):
            resp = send_from_directory(FRONTEND_DIR, filename)
            return add_static_cache_headers(resp, filename)
        if os.path.exists(os.path.join(FRONTEND_DIR, "index.html")):
            resp = send_from_directory(FRONTEND_DIR, "index.html")
            return add_static_cache_headers(resp, "index.html")
        return jsonify({"success": False, "error": "File not found"}), 404

    @app.route("/api/health", methods=["GET"])
    def health_check():
        tunnel_url = None
        status_file = os.path.join(os.path.dirname(os.path.dirname(os.path.dirname(__file__))), "active_public_domains.txt")
        if os.path.exists(status_file):
            try:
                with open(status_file, "r", encoding="utf-8") as f:
                    for line in f:
                        if line.startswith("CLOUDFLARE_URL="):
                            tunnel_url = line.split("=", 1)[1].strip() or None
                            break
            except Exception:
                pass

        return jsonify({
            "status": "healthy",
            "service": "Reign Electronics & Mali Mali Unified API",
            "database": app.config['DB_ENGINE'],
            "tunnel_url": tunnel_url,
            "version": "1.6.2",
            "timestamp": int(time.time()),
            "cache": cache.stats(),
            "clients": [
                "Web Storefront & Admin Portal",
                "Reign Electronics Android App",
                "Reign Rider Delivery App"
            ]
        }), 200

    @app.route("/api/system/status", methods=["GET"])
    def system_status():
        tunnel_url = None
        lan_url = None
        status_file = os.path.join(os.path.dirname(os.path.dirname(os.path.dirname(__file__))), "active_public_domains.txt")
        if os.path.exists(status_file):
            try:
                with open(status_file, "r", encoding="utf-8") as f:
                    for line in f:
                        if line.startswith("CLOUDFLARE_URL="):
                            tunnel_url = line.split("=", 1)[1].strip() or None
                        elif line.startswith("LOCAL_WIFI_URL="):
                            lan_url = line.split("=", 1)[1].strip() or None
            except Exception:
                pass

        return jsonify({
            "status": "online",
            "service": "Reign Electronics & Mali Mali Unified API",
            "database": app.config['DB_ENGINE'],
            "port": 5000,
            "api_base": "/api",
            "tunnel_url": tunnel_url,
            "lan_url": lan_url,
            "host_url": request.host_url,
            "version": "1.6.2",
            "timestamp": int(time.time()),
            "cache": cache.stats()
        }), 200

    # Register blueprints
    from app.routes.auth_routes import auth_bp
    from app.routes.product_routes import product_bp
    from app.routes.order_routes import order_bp
    from app.routes.repair_routes import repair_bp
    from app.routes.rider_routes import rider_bp
    from app.routes.payment_routes import payment_bp
    from app.routes.stats_routes import stats_bp
    from app.routes.contact_routes import contact_bp
    from app.routes.app_config_routes import app_config_bp
    from app.routes.cart_routes import cart_bp
    from app.routes.delivery_points_routes import delivery_points_bp
    from app.routes.cache_routes import cache_bp

    app.register_blueprint(auth_bp, url_prefix="/api/auth")
    app.register_blueprint(product_bp, url_prefix="/api/products")
    app.register_blueprint(order_bp, url_prefix="/api/orders")
    app.register_blueprint(repair_bp, url_prefix="/api/repairs")
    app.register_blueprint(rider_bp, url_prefix="/api/rider")
    app.register_blueprint(payment_bp, url_prefix="/api/payments")
    app.register_blueprint(payment_bp, url_prefix="/api/payment", name="payment_singular_bp")
    app.register_blueprint(stats_bp, url_prefix="/api/stats")
    app.register_blueprint(contact_bp, url_prefix="/api/contact")
    app.register_blueprint(app_config_bp, url_prefix="/api/app-config")
    app.register_blueprint(cart_bp, url_prefix="/api/cart")
    app.register_blueprint(delivery_points_bp, url_prefix="/api/delivery-points")
    app.register_blueprint(cache_bp, url_prefix="/api/cache")

    # Auto-create tables for all registered models if they don't exist
    with app.app_context():
        from app.models import (
            User, Category, Product, Order, OrderItem,
            PaymentTransaction, LpgCylinder, StoreBranch,
            RepairTicket, RiderProfile, RiderTripLog, ContactMessage,
            AppConfig, Cart
        )
        db.create_all()

    # Global error handlers
    @app.errorhandler(400)
    def bad_request(error):
        return jsonify({"success": False, "error": "Bad request"}), 400

    @app.errorhandler(401)
    def unauthorized(error):
        return jsonify({"success": False, "error": "Unauthorized"}), 401

    @app.errorhandler(403)
    def forbidden(error):
        return jsonify({"success": False, "error": "Forbidden"}), 403

    @app.errorhandler(404)
    def not_found(error):
        return jsonify({"success": False, "error": "Endpoint not found"}), 404

    @app.errorhandler(405)
    def method_not_allowed(error):
        return jsonify({"success": False, "error": "Method not allowed"}), 405

    @app.errorhandler(500)
    def internal_error(error):
        return jsonify({"success": False, "error": "Internal server error"}), 500

    return app
