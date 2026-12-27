import sys
sys.path.insert(0, 'backend')
from app import create_app, db
from sqlalchemy import text

app = create_app()

with app.app_context():
    print("Migrating app_config table columns...")
    queries = [
        "ALTER TABLE app_config ADD COLUMN IF NOT EXISTS lpg_brands_json TEXT;",
        "ALTER TABLE app_config ADD COLUMN IF NOT EXISTS lpg_fittings_json TEXT;",
        "ALTER TABLE app_config ADD COLUMN IF NOT EXISTS lpg_sizes_json TEXT;"
    ]
    for q in queries:
        db.session.execute(text(q))
    db.session.commit()
    print("Database columns verified and migrated successfully!")

    # Verify get_or_create to_dict
    from app.models.app_config import AppConfig
    cfg = AppConfig.get_or_create()
    d = cfg.to_dict()
    print("Current Config LPG Brands Count:", len(d.get('lpgBrands', [])))
    print("Current Config LPG Fittings Count:", len(d.get('lpgFittings', [])))
    print("Current Config LPG Sizes Count:", len(d.get('lpgSizes', [])))
    print("MIGRATION COMPLETE!")
