import sys
import os
import json
sys.path.insert(0, r"c:\Users\HP\Desktop\EstateAgency\backend")
from app import create_app, db
from app.models.app_config import AppConfig, DEFAULT_LPG_BRANDS, DEFAULT_LPG_FITTINGS, DEFAULT_LPG_SIZES

app = create_app()
with app.app_context():
    config = AppConfig.query.first()
    if config:
        config.lpg_brands_json = json.dumps(DEFAULT_LPG_BRANDS)
        config.lpg_fittings_json = json.dumps(DEFAULT_LPG_FITTINGS)
        config.lpg_sizes_json = json.dumps(DEFAULT_LPG_SIZES)
        db.session.commit()
        try:
            from app.services.cache_service import cache
            cache.invalidate_tag('config')
        except Exception:
            pass
        print("Database app_config updated and cache invalidated.")
    else:
        print("No AppConfig found in DB.")
