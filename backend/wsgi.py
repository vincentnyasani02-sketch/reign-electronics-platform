import os
import logging
from waitress import serve
from app import create_app
from app.config import Config

logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s [%(levelname)s] %(name)s: %(message)s"
)
logger = logging.getLogger("ReignProductionWSGI")

app = create_app()

if __name__ == "__main__":
    port = int(os.getenv("PORT", 5000))
    host = os.getenv("HOST", "0.0.0.0")
    threads = int(os.getenv("WAITRESS_THREADS", 16))
    public_url = os.getenv("PUBLIC_URL") or os.getenv("SERVER_URL")
    
    print("\n" + "=" * 60)
    print("  REIGN ELECTRONICS & MALI MALI — ENTERPRISE PRODUCTION SERVER")
    print("  Production WSGI Engine: Waitress")
    print(f"  Active Database: {app.config['DB_ENGINE']}")
    print(f"  Listening on: http://{host}:{port}")
    if public_url:
        print(f"  Public Domain / URL: {public_url}")
    print("=" * 60 + "\n")

    logger.info(f"Starting Waitress production WSGI server on {host}:{port} with {threads} threads...")
    serve(
        app,
        host=host,
        port=port,
        threads=threads,
        connection_limit=int(os.getenv("WAITRESS_CONNECTION_LIMIT", 1000)),
        channel_timeout=int(os.getenv("WAITRESS_TIMEOUT", 30)),
        ident="ReignEnterprise/1.0"
    )
