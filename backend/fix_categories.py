from app import create_app, db
from app.models.product import Product

app = create_app()
with app.app_context():
    p_fridge = Product.query.filter_by(sku='LG-FRIDGE-320').first()
    if p_fridge:
        p_fridge.category = 'Appliances'
        p_fridge.badge = 'Kitchen Premium'
        p_fridge.image = 'https://images.unsplash.com/photo-1584992236310-6edddc08acff?auto=format&fit=crop&w=600&q=80'

    p_s23 = Product.query.filter_by(sku='SAM-S23').first()
    if p_s23:
        p_s23.category = 'Mobile'
        p_s23.badge = 'Flagship'
        p_s23.image = 'https://images.unsplash.com/photo-1511707171634-5f897ff02aa9?auto=format&fit=crop&w=600&q=80'

    p_redmi = Product.query.filter_by(sku='XIA-REDMI12').first()
    if p_redmi:
        p_redmi.category = 'Mobile'
        p_redmi.badge = 'Best Budget'
        p_redmi.image = 'https://images.unsplash.com/photo-1598327105666-5b89351aff97?auto=format&fit=crop&w=600&q=80'

    p_oryx = Product.query.filter_by(sku='GAS-ORYX-13').first()
    if p_oryx:
        p_oryx.category = 'LPG Gas'
        p_oryx.badge = '30-Min Fast'
        p_oryx.image = 'https://images.unsplash.com/photo-1585338107529-13afc5f02586?auto=format&fit=crop&w=600&q=80'

    db.session.commit()
    print("Categories and images updated successfully in PostgreSQL.")
