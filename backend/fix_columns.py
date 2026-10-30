import sys
sys.path.append('backend')
from app import create_app, db
from sqlalchemy import inspect

app = create_app()
with app.app_context():
    insp = inspect(db.engine)
    cols = insp.get_columns('products')
    for c in cols:
        name = c['name']
        if not c['nullable'] and name not in ['id', 'sku', 'title', 'price']:
            try:
                db.session.execute(db.text(f'ALTER TABLE products ALTER COLUMN "{name}" DROP NOT NULL;'))
                db.session.commit()
                print(f"Dropped NOT NULL on {name}")
            except Exception as e:
                db.session.rollback()
                print(f"Error on {name}: {e}")
    print("Done adjusting column nullability.")
