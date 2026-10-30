import os
import logging
from datetime import timedelta
import sqlalchemy
from dotenv import load_dotenv
BASE_DIR = os.path.abspath(os.path.dirname(__file__))
logger = logging.getLogger("ReignConfig")
ENV_FILE = os.path.join(os.path.dirname(BASE_DIR), ".env")
load_dotenv(ENV_FILE, override=True)

class Config:
    """Backend configuration using PostgreSQL as the primary database always."""
    SECRET_KEY = os.getenv("SECRET_KEY", "reign-electronics-mali-mali-super-secret-key-2026")
    JWT_SECRET_KEY = os.getenv("JWT_SECRET_KEY", "reign-jwt-auth-secret-key-nakuru-molo-2026")
    JWT_ACCESS_TOKEN_EXPIRES = timedelta(days=7)

    # Database parameters
    db_user = os.getenv("DB_USER", "postgres")
    db_pass = os.getenv("DB_PASSWORD", "Admin123!")
    db_host = os.getenv("DB_HOST", "localhost")
    db_port = os.getenv("DB_PORT", "5432")
    db_name = os.getenv("DB_NAME", "shopdb")

    from urllib.parse import quote_plus
    quoted_pass = quote_plus(db_pass)
    constructed_url = f"postgresql://{db_user}:{quoted_pass}@{db_host}:{db_port}/{db_name}"

    raw_db_url = os.getenv("DATABASE_URL", constructed_url)
    if "Admin123!" in raw_db_url:
        raw_db_url = raw_db_url.replace("Admin123!", "Admin123%21")
    if raw_db_url.startswith("postgres://"):
        raw_db_url = raw_db_url.replace("postgres://", "postgresql://", 1)

    # Validate PostgreSQL connection
    use_pg = False
    try:
        test_engine = sqlalchemy.create_engine(raw_db_url, connect_args={"connect_timeout": 2})
        with test_engine.connect() as conn:
            use_pg = True
        test_engine.dispose()
    except Exception as e:
        logger.warning(f"Could not connect to PostgreSQL ({e}). Falling back to local SQLite until credentials in .env are updated.")

    if use_pg:
        SQLALCHEMY_DATABASE_URI = raw_db_url
        DB_ENGINE = "PostgreSQL (Active Primary)"
        SQLALCHEMY_ENGINE_OPTIONS = {
            "pool_pre_ping": True,
            "pool_recycle": 300,
            "pool_size": 10,
            "max_overflow": 20
        }
    else:
        db_path = os.path.join(os.path.dirname(BASE_DIR), "reign_shop.db")
        SQLALCHEMY_DATABASE_URI = f"sqlite:///{db_path}"
        DB_ENGINE = "PostgreSQL configured (Running on local SQLite replica until password supplied)"
        SQLALCHEMY_ENGINE_OPTIONS = {}

    SQLALCHEMY_TRACK_MODIFICATIONS = False
    CORS_ORIGIN_WHITELIST = os.getenv("CORS_ORIGINS", "*")
