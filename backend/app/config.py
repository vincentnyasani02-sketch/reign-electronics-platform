import os
import logging
import secrets
from datetime import timedelta

import sqlalchemy
from dotenv import load_dotenv

BASE_DIR = os.path.abspath(os.path.dirname(__file__))
logger = logging.getLogger("ReignConfig")
ENV_FILE = os.path.join(os.path.dirname(BASE_DIR), ".env")
load_dotenv(ENV_FILE, override=True)


def _generate_secret(label):
    generated = secrets.token_hex(32)
    logger.warning(
        "%s was not configured. Generated a secure ephemeral value for this session. "
        "Set it in backend/.env for stable production behavior.",
        label,
    )
    return generated


class Config:
    """Production-safe backend configuration with secure defaults and SQLite fallback."""
    ENVIRONMENT = os.getenv("APP_ENV", os.getenv("FLASK_ENV", "development")).lower()
    DEBUG = os.getenv("FLASK_DEBUG", "False").lower() in {"1", "true", "yes", "on"}

    SECRET_KEY = os.getenv("SECRET_KEY") or _generate_secret("SECRET_KEY")
    JWT_SECRET_KEY = os.getenv("JWT_SECRET_KEY") or _generate_secret("JWT_SECRET_KEY")
    JWT_ACCESS_TOKEN_EXPIRES = timedelta(days=7)

    SESSION_COOKIE_HTTPONLY = True
    SESSION_COOKIE_SECURE = not DEBUG and ENVIRONMENT in {"production", "prod"}
    SESSION_COOKIE_SAMESITE = "Lax"
    REMEMBER_COOKIE_SECURE = not DEBUG and ENVIRONMENT in {"production", "prod"}
    JWT_COOKIE_SECURE = not DEBUG and ENVIRONMENT in {"production", "prod"}
    MAX_CONTENT_LENGTH = 16 * 1024 * 1024
    JSON_SORT_KEYS = False

    # Database parameters
    db_user = os.getenv("DB_USER", "postgres")
    db_pass = os.getenv("DB_PASSWORD") or os.getenv("DB_PASS") or ""
    db_host = os.getenv("DB_HOST", "localhost")
    db_port = os.getenv("DB_PORT", "5432")
    db_name = os.getenv("DB_NAME", "shopdb")

    from urllib.parse import quote_plus
    raw_db_url = os.getenv("DATABASE_URL")
    if raw_db_url:
        if raw_db_url.startswith("postgres://"):
            raw_db_url = raw_db_url.replace("postgres://", "postgresql://", 1)
    elif db_pass:
        quoted_pass = quote_plus(db_pass)
        raw_db_url = f"postgresql://{db_user}:{quoted_pass}@{db_host}:{db_port}/{db_name}"
    else:
        raw_db_url = ""

    # Validate PostgreSQL connection only when credentials are explicitly configured.
    use_pg = False
    if raw_db_url:
        try:
            test_engine = sqlalchemy.create_engine(raw_db_url, connect_args={"connect_timeout": 10})
            with test_engine.connect() as conn:
                use_pg = True
            test_engine.dispose()
        except Exception as e:
            logger.warning(
                "Could not connect to PostgreSQL (%s). Falling back to local SQLite until DB credentials are corrected.",
                e,
            )

    if use_pg:
        SQLALCHEMY_DATABASE_URI = raw_db_url
        DB_ENGINE = "PostgreSQL (Active Primary)"
        SQLALCHEMY_ENGINE_OPTIONS = {
            "pool_pre_ping": True,
            "pool_recycle": 300,
            "pool_size": 10,
            "max_overflow": 20,
        }
    else:
        db_path = os.path.join(os.path.dirname(BASE_DIR), "reign_shop.db")
        SQLALCHEMY_DATABASE_URI = f"sqlite:///{db_path}"
        DB_ENGINE = "SQLite (Local fallback)"
        SQLALCHEMY_ENGINE_OPTIONS = {}

    SQLALCHEMY_TRACK_MODIFICATIONS = False
    CORS_ORIGIN_WHITELIST = os.getenv("CORS_ORIGINS", "*")
