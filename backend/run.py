import os
from app import create_app

app = create_app()

if __name__ == '__main__':
    port = int(os.getenv("PORT", 5000))
    debug = os.getenv("FLASK_DEBUG", "True").lower() in ["true", "1"]
    print("\n========================================================")
    print("  REIGN ELECTRONICS & MALI MALI — BACKEND API SERVER")
    print("  Unified Engine for Web Store, Admin, & Android Apps")
    print(f"  Listening on: http://127.0.0.1:{port}")
    print(f"  Health Check: http://127.0.0.1:{port}/api/health")
    print("========================================================\n")
    app.run(host='0.0.0.0', port=port, debug=debug)
