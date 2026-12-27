import os
import sys
from pathlib import Path

backend_dir = Path(__file__).resolve().parent
if str(backend_dir) not in sys.path:
    sys.path.insert(0, str(backend_dir))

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

    import time
    while True:
        try:
            logger.info(f"Starting Waitress production WSGI server on {host}:{port} with {threads} threads...")
            serve(
                app,
                host=host,
                port=port,
                threads=threads,
                connection_limit=int(os.getenv("WAITRESS_CONNECTION_LIMIT", 1000)),
                channel_timeout=int(os.getenv("WAITRESS_TIMEOUT", 60)),
                ident="ReignEnterprise/1.0"
            )
        except (KeyboardInterrupt, SystemExit):
            logger.info("WSGI server clean shutdown signal received.")
            break
        except Exception as err:
            logger.error(f"WSGI server encountered exception: {err}. Auto-recovering in 2 seconds...")
            time.sleep(2)
