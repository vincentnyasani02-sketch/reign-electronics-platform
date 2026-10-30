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

__all__ = [
    'auth_bp',
    'product_bp',
    'order_bp',
    'repair_bp',
    'rider_bp',
    'payment_bp',
    'stats_bp',
    'contact_bp',
    'app_config_bp',
    'cart_bp',
    'delivery_points_bp'
]
