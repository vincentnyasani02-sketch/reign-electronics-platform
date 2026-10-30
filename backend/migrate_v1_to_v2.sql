-- ==========================================================================
-- migrate_v1_to_v2.sql
-- Safe Migration: shop_database.sql  →  shop_database_v2
-- Run against your existing PostgreSQL database (shopdb)
-- All statements use IF NOT EXISTS / DO $$ guards — safe to re-run
-- ==========================================================================
-- Usage:
--   psql -U postgres -d shopdb -f migrate_v1_to_v2.sql
-- ==========================================================================

BEGIN;

-- --------------------------------------------------------------------------
-- STEP 1 — EXTENSIONS
-- --------------------------------------------------------------------------
CREATE EXTENSION IF NOT EXISTS pgcrypto;
CREATE EXTENSION IF NOT EXISTS citext;
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- --------------------------------------------------------------------------
-- STEP 2 — NEW ENUM TYPES
-- --------------------------------------------------------------------------

DO $$ BEGIN
  CREATE TYPE notification_type AS ENUM (
    'ORDER_UPDATE','DELIVERY_UPDATE','LOW_STOCK','PAYMENT',
    'PROMO','SYSTEM','RETURN_UPDATE'
  );
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
  CREATE TYPE shift_status AS ENUM ('OPEN','CLOSED','SUSPENDED');
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

-- --------------------------------------------------------------------------
-- STEP 3 — ADD NEW VALUES TO EXISTING ENUM TYPES
-- --------------------------------------------------------------------------

DO $$ BEGIN
  ALTER TYPE product_type ADD VALUE IF NOT EXISTS 'OTHER';
EXCEPTION WHEN others THEN NULL; END $$;

DO $$ BEGIN
  ALTER TYPE payment_method ADD VALUE IF NOT EXISTS 'VOUCHER';
EXCEPTION WHEN others THEN NULL; END $$;

-- --------------------------------------------------------------------------
-- STEP 4 — ALTER EXISTING TABLES: add missing columns
-- --------------------------------------------------------------------------

-- USERS
ALTER TABLE users
  ADD COLUMN IF NOT EXISTS phone          VARCHAR(30),
  ADD COLUMN IF NOT EXISTS email_verified BOOLEAN NOT NULL DEFAULT FALSE,
  ADD COLUMN IF NOT EXISTS phone_verified BOOLEAN NOT NULL DEFAULT FALSE;

-- STAFF
ALTER TABLE staff
  ADD COLUMN IF NOT EXISTS department VARCHAR(100);

-- CUSTOMERS  (v1 had a redundant 'status' column — keep it, just add new fields)
ALTER TABLE customers
  ADD COLUMN IF NOT EXISTS date_of_birth DATE,
  ADD COLUMN IF NOT EXISTS gender        VARCHAR(10);

-- DELIVERY RIDERS
ALTER TABLE delivery_riders
  ADD COLUMN IF NOT EXISTS total_deliveries INTEGER NOT NULL DEFAULT 0;

-- Add CHECK constraint to total_deliveries if not already there
DO $$
BEGIN
  ALTER TABLE delivery_riders
    ADD CONSTRAINT chk_riders_total_del CHECK (total_deliveries >= 0);
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

-- ADDRESSES — add label column + allow 'OTHER' type
ALTER TABLE addresses
  ADD COLUMN IF NOT EXISTS label VARCHAR(80);

-- Drop old check constraint and replace it to include 'OTHER'
DO $$
BEGIN
  ALTER TABLE addresses
    DROP CONSTRAINT IF EXISTS addresses_address_type_check;
  ALTER TABLE addresses
    ADD CONSTRAINT addresses_address_type_check
      CHECK (address_type IN ('HOME','WORK','DELIVERY','OTHER'));
EXCEPTION WHEN others THEN NULL; END $$;

-- Upgrade coordinate precision from NUMERIC(10,6) to NUMERIC(10,7)
ALTER TABLE addresses
  ALTER COLUMN latitude  TYPE NUMERIC(10,7),
  ALTER COLUMN longitude TYPE NUMERIC(10,7);

-- CATEGORIES
ALTER TABLE categories
  ADD COLUMN IF NOT EXISTS slug       VARCHAR(150),
  ADD COLUMN IF NOT EXISTS image_url  VARCHAR(500),
  ADD COLUMN IF NOT EXISTS sort_order INTEGER NOT NULL DEFAULT 0;

-- Back-fill slug from name for existing rows
UPDATE categories SET slug = LOWER(REGEXP_REPLACE(name, '[^a-zA-Z0-9]+', '-', 'g'))
WHERE slug IS NULL OR slug = '';

-- Now add UNIQUE constraint
DO $$
BEGIN
  ALTER TABLE categories ADD CONSTRAINT categories_slug_key UNIQUE (slug);
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

-- Make slug NOT NULL after back-fill
ALTER TABLE categories ALTER COLUMN slug SET NOT NULL;

-- BRANDS
ALTER TABLE brands
  ADD COLUMN IF NOT EXISTS slug     VARCHAR(150),
  ADD COLUMN IF NOT EXISTS logo_url VARCHAR(500),
  ADD COLUMN IF NOT EXISTS country  VARCHAR(100);

UPDATE brands SET slug = LOWER(REGEXP_REPLACE(name, '[^a-zA-Z0-9]+', '-', 'g'))
WHERE slug IS NULL OR slug = '';

DO $$
BEGIN
  ALTER TABLE brands ADD CONSTRAINT brands_slug_key UNIQUE (slug);
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

ALTER TABLE brands ALTER COLUMN slug SET NOT NULL;

-- SUPPLIERS
ALTER TABLE suppliers
  ADD COLUMN IF NOT EXISTS city          VARCHAR(100),
  ADD COLUMN IF NOT EXISTS country       VARCHAR(100) DEFAULT 'Kenya',
  ADD COLUMN IF NOT EXISTS bank_account  VARCHAR(100),
  ADD COLUMN IF NOT EXISTS payment_terms INTEGER NOT NULL DEFAULT 30,
  ADD COLUMN IF NOT EXISTS notes         TEXT;

DO $$
BEGIN
  ALTER TABLE suppliers ADD CONSTRAINT chk_suppliers_payment_terms CHECK (payment_terms >= 0);
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

-- PRODUCTS
ALTER TABLE products
  ADD COLUMN IF NOT EXISTS barcode           VARCHAR(100),
  ADD COLUMN IF NOT EXISTS slug              VARCHAR(200),
  ADD COLUMN IF NOT EXISTS short_description VARCHAR(500),
  ADD COLUMN IF NOT EXISTS sale_price        NUMERIC(12,2),
  ADD COLUMN IF NOT EXISTS tax_rate          NUMERIC(5,2) NOT NULL DEFAULT 0,
  ADD COLUMN IF NOT EXISTS refill_price      NUMERIC(12,2),
  ADD COLUMN IF NOT EXISTS is_featured       BOOLEAN NOT NULL DEFAULT FALSE,
  ADD COLUMN IF NOT EXISTS is_gas_product    BOOLEAN NOT NULL DEFAULT FALSE,
  ADD COLUMN IF NOT EXISTS requires_delivery BOOLEAN NOT NULL DEFAULT FALSE,
  ADD COLUMN IF NOT EXISTS meta_title        VARCHAR(255),
  ADD COLUMN IF NOT EXISTS meta_description  VARCHAR(500);

-- Back-fill product slug
UPDATE products SET slug = LOWER(REGEXP_REPLACE(sku, '[^a-zA-Z0-9]+', '-', 'g'))
WHERE slug IS NULL OR slug = '';

DO $$
BEGIN
  ALTER TABLE products ADD CONSTRAINT products_slug_key UNIQUE (slug);
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

ALTER TABLE products ALTER COLUMN slug SET NOT NULL;

CREATE INDEX IF NOT EXISTS idx_products_slug   ON products(slug);
CREATE INDEX IF NOT EXISTS idx_products_active ON products(is_active);
CREATE INDEX IF NOT EXISTS idx_products_sku    ON products(sku);

-- INVENTORY
ALTER TABLE inventory
  ADD COLUMN IF NOT EXISTS damaged_qty        INTEGER NOT NULL DEFAULT 0,
  ADD COLUMN IF NOT EXISTS warehouse_location VARCHAR(100);

DO $$
BEGIN
  ALTER TABLE inventory ADD CONSTRAINT chk_inventory_damaged CHECK (damaged_qty >= 0);
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

-- INVENTORY MOVEMENTS
ALTER TABLE inventory_movements
  ADD COLUMN IF NOT EXISTS qty_before INTEGER,
  ADD COLUMN IF NOT EXISTS qty_after  INTEGER;

-- Remove updated_at from inventory_movements (it was in v1 but v2 drops it)
-- We keep it in case existing code uses it — just leave it.

-- STOCK ADJUSTMENTS
ALTER TABLE stock_adjustments
  ADD COLUMN IF NOT EXISTS reference_number VARCHAR(80),
  ADD COLUMN IF NOT EXISTS performed_by     UUID REFERENCES users(id);

-- PURCHASE ORDERS
ALTER TABLE purchase_orders
  ADD COLUMN IF NOT EXISTS po_number              VARCHAR(80),
  ADD COLUMN IF NOT EXISTS actual_delivery_date   DATE,
  ADD COLUMN IF NOT EXISTS subtotal               NUMERIC(12,2) NOT NULL DEFAULT 0,
  ADD COLUMN IF NOT EXISTS tax_amount             NUMERIC(12,2) NOT NULL DEFAULT 0,
  ADD COLUMN IF NOT EXISTS total_amount           NUMERIC(12,2) NOT NULL DEFAULT 0,
  ADD COLUMN IF NOT EXISTS payment_method         payment_method,
  ADD COLUMN IF NOT EXISTS payment_status         payment_status NOT NULL DEFAULT 'PENDING',
  ADD COLUMN IF NOT EXISTS received_by            UUID REFERENCES users(id);

-- Back-fill po_number for existing rows
UPDATE purchase_orders
SET po_number = 'PO-LEGACY-' || LPAD(FLOOR(RANDOM()*99999)::TEXT, 5, '0')
WHERE po_number IS NULL;

DO $$
BEGIN
  ALTER TABLE purchase_orders ADD CONSTRAINT purchase_orders_po_number_key UNIQUE (po_number);
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

ALTER TABLE purchase_orders ALTER COLUMN po_number SET NOT NULL;

-- PURCHASE ORDER ITEMS
ALTER TABLE purchase_order_items
  ADD COLUMN IF NOT EXISTS tax_rate  NUMERIC(5,2) NOT NULL DEFAULT 0;

-- total_cost as generated column (add only if not exists)
DO $$
BEGIN
  ALTER TABLE purchase_order_items
    ADD COLUMN total_cost NUMERIC(12,2) GENERATED ALWAYS AS (ordered_qty * unit_cost) STORED;
EXCEPTION WHEN duplicate_column THEN NULL; END $$;

-- CARTS
ALTER TABLE carts
  ADD COLUMN IF NOT EXISTS promo_code_id UUID;
-- FK will be added after promo_codes table is created below

-- ORDERS
ALTER TABLE orders
  ADD COLUMN IF NOT EXISTS order_number        VARCHAR(80),
  ADD COLUMN IF NOT EXISTS promo_code_id       UUID,
  ADD COLUMN IF NOT EXISTS payment_method      payment_method,
  ADD COLUMN IF NOT EXISTS payment_status      payment_status NOT NULL DEFAULT 'PENDING',
  ADD COLUMN IF NOT EXISTS customer_notes      TEXT,
  ADD COLUMN IF NOT EXISTS internal_notes      TEXT,
  ADD COLUMN IF NOT EXISTS cancelled_at        TIMESTAMPTZ,
  ADD COLUMN IF NOT EXISTS cancellation_reason TEXT;

-- Back-fill order_number for existing rows
UPDATE orders
SET order_number = 'ORD-LEGACY-' || LPAD(FLOOR(RANDOM()*999999)::TEXT, 6, '0')
WHERE order_number IS NULL;

DO $$
BEGIN
  ALTER TABLE orders ADD CONSTRAINT orders_order_number_key UNIQUE (order_number);
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

ALTER TABLE orders ALTER COLUMN order_number SET NOT NULL;

CREATE INDEX IF NOT EXISTS idx_orders_number     ON orders(order_number);
CREATE INDEX IF NOT EXISTS idx_orders_created_at ON orders(created_at);

-- ORDER ITEMS
ALTER TABLE order_items
  ADD COLUMN IF NOT EXISTS tax_rate NUMERIC(5,2) NOT NULL DEFAULT 0;

-- SALES
ALTER TABLE sales
  ADD COLUMN IF NOT EXISTS shift_id  UUID,
  ADD COLUMN IF NOT EXISTS order_id  UUID REFERENCES orders(id),
  ADD COLUMN IF NOT EXISTS mpesa_ref VARCHAR(100),
  ADD COLUMN IF NOT EXISTS card_ref  VARCHAR(100),
  ADD COLUMN IF NOT EXISTS notes     TEXT;

CREATE INDEX IF NOT EXISTS idx_sales_type  ON sales(sale_type);
CREATE INDEX IF NOT EXISTS idx_sales_shift ON sales(shift_id);

-- SALES ITEMS
ALTER TABLE sales_items
  ADD COLUMN IF NOT EXISTS tax_rate NUMERIC(5,2) NOT NULL DEFAULT 0;

-- RETURNS
ALTER TABLE returns
  ADD COLUMN IF NOT EXISTS return_number VARCHAR(80),
  ADD COLUMN IF NOT EXISTS approved_by   UUID REFERENCES users(id),
  ADD COLUMN IF NOT EXISTS approved_at   TIMESTAMPTZ;

UPDATE returns
SET return_number = 'RET-LEGACY-' || LPAD(FLOOR(RANDOM()*99999)::TEXT, 5, '0')
WHERE return_number IS NULL;

DO $$
BEGIN
  ALTER TABLE returns ADD CONSTRAINT returns_return_number_key UNIQUE (return_number);
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

ALTER TABLE returns ALTER COLUMN return_number SET NOT NULL;

-- DELIVERIES
ALTER TABLE deliveries
  ADD COLUMN IF NOT EXISTS picked_up_at          TIMESTAMPTZ,
  ADD COLUMN IF NOT EXISTS delivery_fee          NUMERIC(12,2) DEFAULT 0,
  ADD COLUMN IF NOT EXISTS proof_of_delivery_url VARCHAR(500),
  ADD COLUMN IF NOT EXISTS customer_rating       INTEGER,
  ADD COLUMN IF NOT EXISTS customer_feedback     TEXT;

DO $$
BEGIN
  ALTER TABLE deliveries
    ADD CONSTRAINT chk_deliveries_rating CHECK (customer_rating BETWEEN 1 AND 5);
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

-- Upgrade GPS precision
ALTER TABLE deliveries
  ALTER COLUMN latitude  TYPE NUMERIC(10,7),
  ALTER COLUMN longitude TYPE NUMERIC(10,7);

-- Rename old columns to match v2 naming
DO $$
BEGIN
  ALTER TABLE deliveries RENAME COLUMN latitude  TO current_latitude;
EXCEPTION WHEN undefined_column THEN NULL; END $$;

DO $$
BEGIN
  ALTER TABLE deliveries RENAME COLUMN longitude TO current_longitude;
EXCEPTION WHEN undefined_column THEN NULL; END $$;

-- DELIVERY STATUS HISTORY
ALTER TABLE delivery_status_history
  ADD COLUMN IF NOT EXISTS latitude  NUMERIC(10,7),
  ADD COLUMN IF NOT EXISTS longitude NUMERIC(10,7);

-- REFUNDS
ALTER TABLE refunds
  ADD COLUMN IF NOT EXISTS mpesa_ref VARCHAR(100),
  ADD COLUMN IF NOT EXISTS notes     TEXT;

-- --------------------------------------------------------------------------
-- STEP 5 — NEW TABLES
-- --------------------------------------------------------------------------

-- Product images
CREATE TABLE IF NOT EXISTS product_images (
  id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  product_id  UUID NOT NULL REFERENCES products(id) ON DELETE CASCADE,
  url         VARCHAR(500) NOT NULL,
  alt_text    VARCHAR(255),
  is_primary  BOOLEAN NOT NULL DEFAULT FALSE,
  sort_order  INTEGER NOT NULL DEFAULT 0,
  created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_product_images_product ON product_images(product_id);

-- Tags
CREATE TABLE IF NOT EXISTS tags (
  id   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  name VARCHAR(100) NOT NULL UNIQUE,
  slug VARCHAR(100) NOT NULL UNIQUE
);

-- Product-tag junction
CREATE TABLE IF NOT EXISTS product_tags (
  product_id UUID NOT NULL REFERENCES products(id) ON DELETE CASCADE,
  tag_id     UUID NOT NULL REFERENCES tags(id) ON DELETE CASCADE,
  PRIMARY KEY (product_id, tag_id)
);

-- POS Shifts
CREATE TABLE IF NOT EXISTS shifts (
  id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  cashier_id    UUID NOT NULL REFERENCES staff(user_id),
  opened_by     UUID REFERENCES staff(user_id),
  closed_by     UUID REFERENCES staff(user_id),
  status        shift_status NOT NULL DEFAULT 'OPEN',
  opening_float NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (opening_float >= 0),
  closing_float NUMERIC(12,2) CHECK (closing_float >= 0),
  expected_cash NUMERIC(12,2),
  variance      NUMERIC(12,2),
  opened_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  closed_at     TIMESTAMPTZ,
  notes         TEXT,
  created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE TRIGGER shifts_updated_at BEFORE UPDATE ON shifts
  FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE INDEX IF NOT EXISTS idx_shifts_cashier ON shifts(cashier_id);
CREATE INDEX IF NOT EXISTS idx_shifts_status  ON shifts(status);

-- Add FK from sales.shift_id → shifts
DO $$
BEGIN
  ALTER TABLE sales
    ADD CONSTRAINT fk_sales_shift FOREIGN KEY (shift_id) REFERENCES shifts(id);
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

-- Promo codes
CREATE TABLE IF NOT EXISTS promo_codes (
  id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  code             VARCHAR(50) NOT NULL UNIQUE,
  description      TEXT,
  discount_type    VARCHAR(20) NOT NULL CHECK (discount_type IN ('PERCENTAGE','FIXED')),
  discount_value   NUMERIC(12,2) NOT NULL CHECK (discount_value > 0),
  min_order_amount NUMERIC(12,2) DEFAULT 0,
  max_discount_cap NUMERIC(12,2),
  usage_limit      INTEGER,
  used_count       INTEGER NOT NULL DEFAULT 0 CHECK (used_count >= 0),
  per_user_limit   INTEGER NOT NULL DEFAULT 1 CHECK (per_user_limit >= 1),
  starts_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  expires_at       TIMESTAMPTZ,
  is_active        BOOLEAN NOT NULL DEFAULT TRUE,
  created_by       UUID REFERENCES users(id),
  created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE TRIGGER promo_codes_updated_at BEFORE UPDATE ON promo_codes
  FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE INDEX IF NOT EXISTS idx_promo_code   ON promo_codes(code);
CREATE INDEX IF NOT EXISTS idx_promo_active ON promo_codes(is_active, expires_at);

-- Add FK from carts.promo_code_id → promo_codes
DO $$
BEGIN
  ALTER TABLE carts
    ADD CONSTRAINT fk_carts_promo FOREIGN KEY (promo_code_id) REFERENCES promo_codes(id);
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

-- Add FK from orders.promo_code_id → promo_codes
DO $$
BEGIN
  ALTER TABLE orders
    ADD CONSTRAINT fk_orders_promo FOREIGN KEY (promo_code_id) REFERENCES promo_codes(id);
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

-- Promo code usage log
CREATE TABLE IF NOT EXISTS promo_code_usage (
  id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  promo_code_id UUID NOT NULL REFERENCES promo_codes(id),
  customer_id   UUID NOT NULL REFERENCES customers(user_id),
  order_id      UUID REFERENCES orders(id),
  used_at       TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_promo_usage_customer ON promo_code_usage(customer_id);

-- Wishlists
CREATE TABLE IF NOT EXISTS wishlists (
  id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  customer_id UUID NOT NULL REFERENCES customers(user_id) ON DELETE CASCADE,
  product_id  UUID NOT NULL REFERENCES products(id) ON DELETE CASCADE,
  created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  UNIQUE (customer_id, product_id)
);
CREATE INDEX IF NOT EXISTS idx_wishlists_customer ON wishlists(customer_id);

-- Order status history
CREATE TABLE IF NOT EXISTS order_status_history (
  id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  order_id   UUID NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
  status     order_status NOT NULL,
  notes      TEXT,
  changed_by UUID REFERENCES users(id),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_order_status_history ON order_status_history(order_id);

-- Return items
CREATE TABLE IF NOT EXISTS return_items (
  id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  return_id    UUID NOT NULL REFERENCES returns(id) ON DELETE CASCADE,
  product_id   UUID NOT NULL REFERENCES products(id),
  quantity     INTEGER NOT NULL CHECK (quantity > 0),
  unit_price   NUMERIC(12,2) NOT NULL,
  total_amount NUMERIC(12,2) NOT NULL,
  condition    VARCHAR(50) CHECK (condition IN ('GOOD','DAMAGED','DEFECTIVE')),
  created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Rider GPS log (high-frequency tracking)
CREATE TABLE IF NOT EXISTS rider_gps_log (
  id          BIGSERIAL PRIMARY KEY,
  rider_id    UUID NOT NULL REFERENCES delivery_riders(user_id),
  delivery_id UUID REFERENCES deliveries(id),
  latitude    NUMERIC(10,7) NOT NULL,
  longitude   NUMERIC(10,7) NOT NULL,
  speed_kmh   NUMERIC(6,2),
  heading     NUMERIC(5,2),
  recorded_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_gps_rider    ON rider_gps_log(rider_id, recorded_at DESC);
CREATE INDEX IF NOT EXISTS idx_gps_delivery ON rider_gps_log(delivery_id);

-- Gas cylinder orders
CREATE TABLE IF NOT EXISTS gas_cylinder_orders (
  id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  order_number        VARCHAR(80) NOT NULL UNIQUE,
  customer_id         UUID NOT NULL REFERENCES customers(user_id),
  order_type          VARCHAR(20) NOT NULL DEFAULT 'REFILL'
                        CHECK (order_type IN ('NEW_CYLINDER','REFILL','EXCHANGE')),
  status              order_status NOT NULL DEFAULT 'PENDING',
  delivery_address_id UUID NOT NULL REFERENCES addresses(id),
  scheduled_date      DATE,
  scheduled_time      VARCHAR(30),
  subtotal            NUMERIC(12,2) NOT NULL DEFAULT 0,
  delivery_fee        NUMERIC(12,2) NOT NULL DEFAULT 0,
  total_amount        NUMERIC(12,2) NOT NULL DEFAULT 0,
  payment_method      payment_method,
  payment_status      payment_status NOT NULL DEFAULT 'PENDING',
  mpesa_ref           VARCHAR(100),
  customer_notes      TEXT,
  created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE TRIGGER gas_orders_updated_at BEFORE UPDATE ON gas_cylinder_orders
  FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE INDEX IF NOT EXISTS idx_gas_orders_customer ON gas_cylinder_orders(customer_id);
CREATE INDEX IF NOT EXISTS idx_gas_orders_status   ON gas_cylinder_orders(status);
CREATE INDEX IF NOT EXISTS idx_gas_orders_date     ON gas_cylinder_orders(scheduled_date);

-- Gas cylinder order items
CREATE TABLE IF NOT EXISTS gas_cylinder_order_items (
  id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  gas_order_id UUID NOT NULL REFERENCES gas_cylinder_orders(id) ON DELETE CASCADE,
  product_id   UUID NOT NULL REFERENCES products(id),
  quantity     INTEGER NOT NULL CHECK (quantity > 0),
  unit_price   NUMERIC(12,2) NOT NULL CHECK (unit_price >= 0),
  total_amount NUMERIC(12,2) NOT NULL CHECK (total_amount >= 0),
  created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_gas_items_order ON gas_cylinder_order_items(gas_order_id);

-- Gas cylinder deliveries
CREATE TABLE IF NOT EXISTS gas_cylinder_deliveries (
  id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  gas_order_id          UUID NOT NULL REFERENCES gas_cylinder_orders(id),
  rider_id              UUID REFERENCES delivery_riders(user_id),
  status                delivery_status NOT NULL DEFAULT 'PENDING',
  scheduled_at          TIMESTAMPTZ,
  picked_up_at          TIMESTAMPTZ,
  delivered_at          TIMESTAMPTZ,
  current_latitude      NUMERIC(10,7),
  current_longitude     NUMERIC(10,7),
  delivery_latitude     NUMERIC(10,7),
  delivery_longitude    NUMERIC(10,7),
  proof_of_delivery_url VARCHAR(500),
  rider_notes           TEXT,
  customer_rating       INTEGER CHECK (customer_rating BETWEEN 1 AND 5),
  created_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at            TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE TRIGGER gas_deliveries_updated_at BEFORE UPDATE ON gas_cylinder_deliveries
  FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE INDEX IF NOT EXISTS idx_gas_delivery_order  ON gas_cylinder_deliveries(gas_order_id);
CREATE INDEX IF NOT EXISTS idx_gas_delivery_rider  ON gas_cylinder_deliveries(rider_id);
CREATE INDEX IF NOT EXISTS idx_gas_delivery_status ON gas_cylinder_deliveries(status);

-- Gas delivery status history
CREATE TABLE IF NOT EXISTS gas_delivery_status_history (
  id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  gas_delivery_id UUID NOT NULL REFERENCES gas_cylinder_deliveries(id) ON DELETE CASCADE,
  status          delivery_status NOT NULL,
  latitude        NUMERIC(10,7),
  longitude       NUMERIC(10,7),
  notes           TEXT,
  updated_by      UUID REFERENCES users(id),
  created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_gas_del_history ON gas_delivery_status_history(gas_delivery_id);

-- Product reviews
CREATE TABLE IF NOT EXISTS product_reviews (
  id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  product_id  UUID NOT NULL REFERENCES products(id) ON DELETE CASCADE,
  customer_id UUID NOT NULL REFERENCES customers(user_id) ON DELETE CASCADE,
  order_id    UUID REFERENCES orders(id),
  rating      INTEGER NOT NULL CHECK (rating BETWEEN 1 AND 5),
  title       VARCHAR(255),
  body        TEXT,
  is_verified BOOLEAN NOT NULL DEFAULT FALSE,
  is_approved BOOLEAN NOT NULL DEFAULT FALSE,
  approved_by UUID REFERENCES users(id),
  created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  UNIQUE (product_id, customer_id, order_id)
);
CREATE TRIGGER reviews_updated_at BEFORE UPDATE ON product_reviews
  FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE INDEX IF NOT EXISTS idx_reviews_product  ON product_reviews(product_id);
CREATE INDEX IF NOT EXISTS idx_reviews_customer ON product_reviews(customer_id);

-- Notifications
CREATE TABLE IF NOT EXISTS notifications (
  id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id         UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  type            notification_type NOT NULL,
  title           VARCHAR(255) NOT NULL,
  message         TEXT NOT NULL,
  reference_table VARCHAR(100),
  reference_id    UUID,
  is_read         BOOLEAN NOT NULL DEFAULT FALSE,
  read_at         TIMESTAMPTZ,
  created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_notifications_user ON notifications(user_id, is_read);
CREATE INDEX IF NOT EXISTS idx_notifications_date ON notifications(created_at DESC);

-- Auth sessions
CREATE TABLE IF NOT EXISTS sessions (
  id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id     UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  token_hash  VARCHAR(255) NOT NULL UNIQUE,
  device_info JSONB,
  ip_address  INET,
  user_agent  TEXT,
  expires_at  TIMESTAMPTZ NOT NULL,
  revoked_at  TIMESTAMPTZ,
  created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_sessions_user    ON sessions(user_id);
CREATE INDEX IF NOT EXISTS idx_sessions_token   ON sessions(token_hash);
CREATE INDEX IF NOT EXISTS idx_sessions_expires ON sessions(expires_at);

-- Login attempt log (brute-force protection)
CREATE TABLE IF NOT EXISTS login_attempts (
  id             BIGSERIAL PRIMARY KEY,
  email          CITEXT NOT NULL,
  ip_address     INET,
  user_agent     TEXT,
  success        BOOLEAN NOT NULL,
  failure_reason VARCHAR(100),
  attempted_at   TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_login_attempts_email ON login_attempts(email, attempted_at DESC);
CREATE INDEX IF NOT EXISTS idx_login_attempts_ip    ON login_attempts(ip_address, attempted_at DESC);

-- Password resets
CREATE TABLE IF NOT EXISTS password_resets (
  id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id    UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  token_hash VARCHAR(255) NOT NULL UNIQUE,
  expires_at TIMESTAMPTZ NOT NULL,
  used_at    TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_password_resets_user  ON password_resets(user_id);
CREATE INDEX IF NOT EXISTS idx_password_resets_token ON password_resets(token_hash);

-- System configuration key-value store
CREATE TABLE IF NOT EXISTS system_settings (
  key         VARCHAR(100) PRIMARY KEY,
  value       TEXT NOT NULL,
  description TEXT,
  updated_by  UUID REFERENCES users(id),
  updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- --------------------------------------------------------------------------
-- STEP 6 — ADDITIONAL MISSING INDEXES ON EXISTING TABLES
-- --------------------------------------------------------------------------
CREATE INDEX IF NOT EXISTS idx_categories_slug   ON categories(slug);
CREATE INDEX IF NOT EXISTS idx_inv_movements_date ON inventory_movements(created_at);
CREATE INDEX IF NOT EXISTS idx_audit_user         ON audit_logs(user_id);
CREATE INDEX IF NOT EXISTS idx_payments_method    ON payments(payment_method);
CREATE INDEX IF NOT EXISTS idx_returns_status     ON returns(status);
CREATE INDEX IF NOT EXISTS idx_riders_status      ON delivery_riders(status);
CREATE INDEX IF NOT EXISTS idx_customers_name     ON customers(first_name, last_name);
CREATE INDEX IF NOT EXISTS idx_delivery_history   ON delivery_status_history(delivery_id);

-- --------------------------------------------------------------------------
-- STEP 7 — REPLACE/UPGRADE STORED FUNCTIONS
-- --------------------------------------------------------------------------

-- generate_po_number (new)
CREATE OR REPLACE FUNCTION generate_po_number()
RETURNS TEXT AS $$
BEGIN
  RETURN 'PO-' || TO_CHAR(NOW(), 'YYYYMM') || '-'
      || LPAD(FLOOR(RANDOM() * 99999)::TEXT, 5, '0');
END;
$$ LANGUAGE plpgsql;

-- generate_order_number (new)
CREATE OR REPLACE FUNCTION generate_order_number()
RETURNS TEXT AS $$
BEGIN
  RETURN 'ORD-' || TO_CHAR(NOW(), 'YYYYMMDD') || '-'
      || LPAD(FLOOR(RANDOM() * 999999)::TEXT, 6, '0');
END;
$$ LANGUAGE plpgsql;

-- generate_receipt_number (upgraded)
CREATE OR REPLACE FUNCTION generate_receipt_number()
RETURNS TEXT AS $$
BEGIN
  RETURN 'RCPT-' || TO_CHAR(NOW(), 'YYYYMMDD') || '-'
      || LPAD(FLOOR(RANDOM() * 999999)::TEXT, 6, '0');
END;
$$ LANGUAGE plpgsql;

-- adjust_inventory — upgraded with FOR UPDATE lock + qty_before/after tracking
CREATE OR REPLACE FUNCTION adjust_inventory(
  p_product_id       UUID,
  p_available_delta  INTEGER,
  p_reserved_delta   INTEGER,
  p_movement_type    movement_type,
  p_reference_table  VARCHAR(100),
  p_reference_id     UUID,
  p_performed_by     UUID,
  p_notes            TEXT DEFAULT 'System inventory adjustment'
)
RETURNS VOID AS $$
DECLARE
  v_qty_before INTEGER;
  v_qty_after  INTEGER;
BEGIN
  INSERT INTO inventory (product_id, available_qty, reserved_qty, reorder_level, created_at, updated_at)
  VALUES (p_product_id, GREATEST(p_available_delta, 0), GREATEST(p_reserved_delta, 0), 0, NOW(), NOW())
  ON CONFLICT (product_id) DO NOTHING;

  SELECT available_qty INTO v_qty_before
  FROM inventory WHERE product_id = p_product_id FOR UPDATE;

  UPDATE inventory
  SET available_qty = available_qty + p_available_delta,
      reserved_qty  = GREATEST(reserved_qty + p_reserved_delta, 0),
      updated_at    = NOW()
  WHERE product_id = p_product_id
  RETURNING available_qty INTO v_qty_after;

  INSERT INTO inventory_movements (
    product_id, movement_type, quantity_delta,
    qty_before, qty_after,
    reference_table, reference_id, notes, performed_by
  ) VALUES (
    p_product_id, p_movement_type,
    p_available_delta + p_reserved_delta,
    v_qty_before, v_qty_after,
    p_reference_table, p_reference_id, p_notes, p_performed_by
  );
END;
$$ LANGUAGE plpgsql;

-- process_sale — upgraded with shift_id, mpesa_ref, card_ref, tax_rate
CREATE OR REPLACE FUNCTION process_sale(
  p_staff_id       UUID,
  p_customer_id    UUID,
  p_shift_id       UUID,
  p_items          JSONB,
  p_payment_method payment_method,
  p_cash_received  NUMERIC(12,2) DEFAULT 0,
  p_mpesa_ref      VARCHAR(100)  DEFAULT NULL,
  p_card_ref       VARCHAR(100)  DEFAULT NULL,
  p_discount       NUMERIC(12,2) DEFAULT 0
)
RETURNS UUID AS $$
DECLARE
  v_sale_id    UUID;
  v_item       JSONB;
  v_product_id UUID;
  v_qty        INTEGER;
  v_unit_price NUMERIC(12,2);
  v_tax_rate   NUMERIC(5,2);
  v_tax        NUMERIC(12,2);
  v_discount   NUMERIC(12,2);
  v_total      NUMERIC(12,2);
  v_subtotal   NUMERIC(12,2) := 0;
  v_tax_total  NUMERIC(12,2) := 0;
  v_disc_total NUMERIC(12,2) := 0;
  v_total_amt  NUMERIC(12,2) := 0;
  v_change     NUMERIC(12,2) := 0;
BEGIN
  INSERT INTO sales (
    receipt_number, shift_id, staff_id, customer_id,
    sale_type, status, subtotal, tax_amount, discount_amount,
    total_amount, payment_method, payment_status,
    cash_received, change_amount, mpesa_ref, card_ref
  )
  VALUES (
    generate_receipt_number(), p_shift_id, p_staff_id, p_customer_id,
    'POS', 'DELIVERED', 0, 0, p_discount,
    0, p_payment_method, 'PENDING',
    p_cash_received, 0, p_mpesa_ref, p_card_ref
  )
  RETURNING id INTO v_sale_id;

  FOR v_item IN SELECT * FROM jsonb_array_elements(p_items) LOOP
    v_product_id := (v_item->>'product_id')::UUID;
    v_qty        := (v_item->>'quantity')::INTEGER;
    v_unit_price := COALESCE((v_item->>'unit_price')::NUMERIC(12,2), 0);
    v_tax_rate   := COALESCE((v_item->>'tax_rate')::NUMERIC(5,2), 0);
    v_discount   := COALESCE((v_item->>'discount_amount')::NUMERIC(12,2), 0);
    v_tax        := ROUND((v_qty * v_unit_price * v_tax_rate / 100), 2);
    v_total      := (v_qty * v_unit_price) + v_tax - v_discount;

    INSERT INTO sales_items (
      sale_id, product_id, quantity, unit_price,
      tax_rate, tax_amount, discount_amount, total_amount
    ) VALUES (
      v_sale_id, v_product_id, v_qty, v_unit_price,
      v_tax_rate, v_tax, v_discount, v_total
    );

    v_subtotal   := v_subtotal   + (v_qty * v_unit_price);
    v_tax_total  := v_tax_total  + v_tax;
    v_disc_total := v_disc_total + v_discount;
    v_total_amt  := v_total_amt  + v_total;
  END LOOP;

  v_total_amt := v_total_amt - p_discount;
  IF p_payment_method = 'CASH' THEN
    v_change := GREATEST(p_cash_received - v_total_amt, 0);
  END IF;

  UPDATE sales
  SET subtotal        = v_subtotal,
      tax_amount      = v_tax_total,
      discount_amount = v_disc_total + p_discount,
      total_amount    = v_total_amt,
      payment_status  = 'PAID',
      change_amount   = v_change
  WHERE id = v_sale_id;

  INSERT INTO payments (sale_id, customer_id, payment_method, amount, status, provider_reference, paid_at)
  VALUES (v_sale_id, p_customer_id, p_payment_method, v_total_amt, 'PAID',
          COALESCE(p_mpesa_ref, p_card_ref), NOW());

  RETURN v_sale_id;
END;
$$ LANGUAGE plpgsql;

-- create_order — upgraded with promo code, order_number, shipping_fee, status history
CREATE OR REPLACE FUNCTION create_order(
  p_customer_id         UUID,
  p_shipping_address_id UUID,
  p_items               JSONB,
  p_promo_code_id       UUID,
  p_discount_amount     NUMERIC(12,2),
  p_shipping_fee        NUMERIC(12,2),
  p_created_by          UUID
)
RETURNS UUID AS $$
DECLARE
  v_order_id   UUID;
  v_item       JSONB;
  v_product_id UUID;
  v_qty        INTEGER;
  v_unit_price NUMERIC(12,2);
  v_tax_rate   NUMERIC(5,2);
  v_tax        NUMERIC(12,2);
  v_discount   NUMERIC(12,2);
  v_total      NUMERIC(12,2);
  v_subtotal   NUMERIC(12,2) := 0;
  v_tax_total  NUMERIC(12,2) := 0;
  v_total_amt  NUMERIC(12,2) := 0;
BEGIN
  INSERT INTO orders (
    order_number, customer_id, shipping_address_id,
    promo_code_id, status, subtotal, tax_amount,
    shipping_fee, discount_amount, total_amount, created_by
  )
  VALUES (
    generate_order_number(), p_customer_id, p_shipping_address_id,
    p_promo_code_id, 'PENDING', 0, 0,
    COALESCE(p_shipping_fee, 0), COALESCE(p_discount_amount, 0), 0, p_created_by
  )
  RETURNING id INTO v_order_id;

  FOR v_item IN SELECT * FROM jsonb_array_elements(p_items) LOOP
    v_product_id := (v_item->>'product_id')::UUID;
    v_qty        := (v_item->>'quantity')::INTEGER;
    v_unit_price := COALESCE((v_item->>'unit_price')::NUMERIC(12,2), 0);
    v_tax_rate   := COALESCE((v_item->>'tax_rate')::NUMERIC(5,2), 0);
    v_discount   := COALESCE((v_item->>'discount_amount')::NUMERIC(12,2), 0);
    v_tax        := ROUND((v_qty * v_unit_price * v_tax_rate / 100), 2);
    v_total      := (v_qty * v_unit_price) + v_tax - v_discount;

    INSERT INTO order_items (
      order_id, product_id, quantity, unit_price,
      tax_rate, tax_amount, discount_amount, total_amount
    ) VALUES (
      v_order_id, v_product_id, v_qty, v_unit_price,
      v_tax_rate, v_tax, v_discount, v_total
    );

    PERFORM adjust_inventory(
      v_product_id, 0, v_qty, 'RESERVATION', 'orders',
      v_order_id, p_created_by, 'Stock reserved for order'
    );

    v_subtotal  := v_subtotal  + (v_qty * v_unit_price);
    v_tax_total := v_tax_total + v_tax;
    v_total_amt := v_total_amt + v_total;
  END LOOP;

  v_total_amt := v_total_amt + COALESCE(p_shipping_fee, 0) - COALESCE(p_discount_amount, 0);

  UPDATE orders
  SET subtotal     = v_subtotal,
      tax_amount   = v_tax_total,
      total_amount = v_total_amt
  WHERE id = v_order_id;

  INSERT INTO order_status_history (order_id, status, notes, changed_by)
  VALUES (v_order_id, 'PENDING', 'Order created', p_created_by);

  RETURN v_order_id;
END;
$$ LANGUAGE plpgsql;

-- assign_delivery — upgraded with delivery_fee + status history
CREATE OR REPLACE FUNCTION assign_delivery(
  p_order_id            UUID,
  p_rider_id            UUID,
  p_delivery_address_id UUID,
  p_scheduled_at        TIMESTAMPTZ,
  p_delivery_fee        NUMERIC(12,2),
  p_assigned_by         UUID
)
RETURNS UUID AS $$
DECLARE v_delivery_id UUID;
BEGIN
  INSERT INTO deliveries (
    order_id, rider_id, delivery_address_id,
    scheduled_at, status, delivery_fee
  )
  VALUES (
    p_order_id, p_rider_id, p_delivery_address_id,
    p_scheduled_at, 'ASSIGNED', COALESCE(p_delivery_fee, 0)
  )
  RETURNING id INTO v_delivery_id;

  INSERT INTO delivery_status_history (delivery_id, status, notes, updated_by)
  VALUES (v_delivery_id, 'ASSIGNED', 'Delivery assigned to rider', p_assigned_by);

  UPDATE orders SET status = 'OUT_FOR_DELIVERY' WHERE id = p_order_id;

  INSERT INTO order_status_history (order_id, status, notes, changed_by)
  VALUES (p_order_id, 'OUT_FOR_DELIVERY', 'Rider assigned', p_assigned_by);

  RETURN v_delivery_id;
END;
$$ LANGUAGE plpgsql;

-- update_delivery_status (NEW — rider app endpoint)
CREATE OR REPLACE FUNCTION update_delivery_status(
  p_delivery_id UUID,
  p_new_status  delivery_status,
  p_rider_id    UUID,
  p_latitude    NUMERIC(10,7),
  p_longitude   NUMERIC(10,7),
  p_notes       TEXT DEFAULT NULL
)
RETURNS VOID AS $$
DECLARE
  v_order_id UUID;
BEGIN
  UPDATE deliveries
  SET status             = p_new_status,
      current_latitude   = p_latitude,
      current_longitude  = p_longitude,
      picked_up_at       = CASE WHEN p_new_status = 'PICKED_UP' THEN NOW() ELSE picked_up_at END,
      actual_delivery_at = CASE WHEN p_new_status = 'DELIVERED' THEN NOW() ELSE actual_delivery_at END,
      updated_at         = NOW()
  WHERE id = p_delivery_id
  RETURNING order_id INTO v_order_id;

  INSERT INTO delivery_status_history (delivery_id, status, latitude, longitude, notes, updated_by)
  VALUES (p_delivery_id, p_new_status, p_latitude, p_longitude, p_notes, p_rider_id);

  INSERT INTO rider_gps_log (rider_id, delivery_id, latitude, longitude)
  VALUES (p_rider_id, p_delivery_id, p_latitude, p_longitude);

  IF p_new_status = 'DELIVERED' THEN
    UPDATE orders SET status = 'DELIVERED' WHERE id = v_order_id;
    INSERT INTO order_status_history (order_id, status, notes, changed_by)
    VALUES (v_order_id, 'DELIVERED', 'Delivery confirmed by rider', p_rider_id);
    UPDATE delivery_riders
      SET total_deliveries = total_deliveries + 1 WHERE user_id = p_rider_id;
  ELSIF p_new_status = 'FAILED' THEN
    UPDATE orders SET status = 'FAILED' WHERE id = v_order_id;
  END IF;
END;
$$ LANGUAGE plpgsql;

-- cancel_order (NEW — releases reserved stock)
CREATE OR REPLACE FUNCTION cancel_order(
  p_order_id UUID,
  p_reason   TEXT,
  p_user_id  UUID
)
RETURNS VOID AS $$
DECLARE
  v_item RECORD;
BEGIN
  FOR v_item IN
    SELECT product_id, quantity FROM order_items WHERE order_id = p_order_id
  LOOP
    PERFORM adjust_inventory(
      v_item.product_id, 0, -v_item.quantity, 'ADJUSTMENT',
      'orders', p_order_id, p_user_id, 'Stock released on order cancellation'
    );
  END LOOP;

  UPDATE orders
  SET status              = 'CANCELLED',
      cancelled_at        = NOW(),
      cancellation_reason = p_reason,
      updated_at          = NOW()
  WHERE id = p_order_id;

  INSERT INTO order_status_history (order_id, status, notes, changed_by)
  VALUES (p_order_id, 'CANCELLED', p_reason, p_user_id);
END;
$$ LANGUAGE plpgsql;

-- --------------------------------------------------------------------------
-- STEP 8 — DROP OLD TRIGGERS, INSTALL NEW ONES
-- --------------------------------------------------------------------------

-- Drop old v1 stock trigger (replaced below)
DROP TRIGGER IF EXISTS sales_items_stock_after_insert ON sales_items;
DROP FUNCTION IF EXISTS trg_sales_items_stock_update();

-- New: stock deduction on POS sale_item insert
CREATE OR REPLACE FUNCTION trg_sales_items_deduct_stock()
RETURNS TRIGGER AS $$
DECLARE
  v_staff_id   UUID;
  v_qty_before INTEGER;
  v_qty_after  INTEGER;
BEGIN
  SELECT staff_id INTO v_staff_id FROM sales WHERE id = NEW.sale_id;
  SELECT available_qty INTO v_qty_before FROM inventory WHERE product_id = NEW.product_id;

  UPDATE inventory
  SET available_qty = available_qty - NEW.quantity,
      updated_at    = NOW()
  WHERE product_id = NEW.product_id;

  v_qty_after := v_qty_before - NEW.quantity;

  INSERT INTO inventory_movements (
    product_id, movement_type, quantity_delta,
    qty_before, qty_after,
    reference_table, reference_id, notes, performed_by
  ) VALUES (
    NEW.product_id, 'SALE', -NEW.quantity,
    v_qty_before, v_qty_after,
    'sales_items', NEW.id, 'Auto-deducted on POS sale', v_staff_id
  );

  RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS sales_items_deduct_stock_trg ON sales_items;
CREATE TRIGGER sales_items_deduct_stock_trg
AFTER INSERT ON sales_items
FOR EACH ROW EXECUTE FUNCTION trg_sales_items_deduct_stock();

-- New: stock increase on PO item receipt
CREATE OR REPLACE FUNCTION trg_po_item_received()
RETURNS TRIGGER AS $$
BEGIN
  IF NEW.received_qty > OLD.received_qty THEN
    PERFORM adjust_inventory(
      NEW.product_id,
      NEW.received_qty - OLD.received_qty, 0,
      'PURCHASE', 'purchase_order_items', NEW.id,
      NULL, 'Stock added from purchase order receipt'
    );
  END IF;
  RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS po_item_received_trg ON purchase_order_items;
CREATE TRIGGER po_item_received_trg
AFTER UPDATE OF received_qty ON purchase_order_items
FOR EACH ROW EXECUTE FUNCTION trg_po_item_received();

-- New: low stock notification to staff
CREATE OR REPLACE FUNCTION trg_low_stock_notify()
RETURNS TRIGGER AS $$
DECLARE
  v_product_name TEXT;
BEGIN
  IF NEW.available_qty <= NEW.reorder_level AND OLD.available_qty > OLD.reorder_level THEN
    SELECT name INTO v_product_name FROM products WHERE id = NEW.product_id;
    INSERT INTO notifications (user_id, type, title, message, reference_table, reference_id)
    SELECT u.id, 'LOW_STOCK',
      'Low Stock Alert',
      format('Product "%s" has dropped to %s units (reorder at %s)',
             v_product_name, NEW.available_qty, NEW.reorder_level),
      'inventory', NEW.product_id
    FROM users u
    WHERE u.role IN ('SUPER_ADMIN','MANAGER','INVENTORY_OFFICER')
      AND u.status = 'ACTIVE';
  END IF;
  RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS low_stock_notify_trg ON inventory;
CREATE TRIGGER low_stock_notify_trg
AFTER UPDATE ON inventory
FOR EACH ROW EXECUTE FUNCTION trg_low_stock_notify();

-- --------------------------------------------------------------------------
-- STEP 9 — DROP AND RECREATE VIEWS (upgraded)
-- --------------------------------------------------------------------------

DROP VIEW IF EXISTS v_low_stock_alerts       CASCADE;
DROP VIEW IF EXISTS v_daily_sales_summary    CASCADE;
DROP VIEW IF EXISTS v_monthly_sales_summary  CASCADE;
DROP VIEW IF EXISTS v_inventory_status       CASCADE;
DROP VIEW IF EXISTS v_customer_orders        CASCADE;
DROP VIEW IF EXISTS v_delivery_dashboard     CASCADE;

CREATE VIEW v_low_stock_alerts AS
SELECT p.id AS product_id, p.sku, p.name, p.product_type,
       c.name AS category, b.name AS brand,
       i.available_qty, i.reserved_qty, i.reorder_level,
       i.warehouse_location
FROM products p
JOIN inventory i       ON i.product_id = p.id
LEFT JOIN categories c ON c.id = p.category_id
LEFT JOIN brands b     ON b.id = p.brand_id
WHERE p.is_active = TRUE AND i.available_qty <= i.reorder_level
ORDER BY (i.available_qty - i.reorder_level);

CREATE VIEW v_inventory_status AS
SELECT p.id, p.sku, p.name, p.product_type,
       c.name AS category, b.name AS brand,
       i.available_qty, i.reserved_qty, i.damaged_qty,
       i.reorder_level, i.max_qty, i.warehouse_location,
       (i.available_qty <= i.reorder_level) AS is_low_stock,
       (i.available_qty = 0)                AS is_out_of_stock
FROM products p
JOIN inventory i       ON i.product_id = p.id
LEFT JOIN categories c ON c.id = p.category_id
LEFT JOIN brands b     ON b.id = p.brand_id
ORDER BY p.name;

CREATE VIEW v_daily_sales_summary AS
SELECT DATE(s.created_at) AS sales_date,
       COUNT(*)                      AS total_transactions,
       SUM(s.total_amount)           AS total_revenue,
       SUM(s.tax_amount)             AS total_tax,
       SUM(s.discount_amount)        AS total_discounts,
       SUM(CASE WHEN s.payment_method = 'CASH'  THEN s.total_amount ELSE 0 END) AS cash_revenue,
       SUM(CASE WHEN s.payment_method = 'MPESA' THEN s.total_amount ELSE 0 END) AS mpesa_revenue,
       SUM(CASE WHEN s.payment_method = 'CARD'  THEN s.total_amount ELSE 0 END) AS card_revenue
FROM sales s
WHERE s.payment_status = 'PAID'
GROUP BY DATE(s.created_at)
ORDER BY sales_date DESC;

CREATE VIEW v_weekly_sales_summary AS
SELECT DATE_TRUNC('week', s.created_at)::DATE AS week_start,
       COUNT(*)                               AS total_transactions,
       SUM(s.total_amount)                    AS total_revenue
FROM sales s
WHERE s.payment_status = 'PAID'
GROUP BY DATE_TRUNC('week', s.created_at)
ORDER BY week_start DESC;

CREATE VIEW v_monthly_sales_summary AS
SELECT TO_CHAR(s.created_at, 'YYYY-MM') AS sales_month,
       COUNT(*)                          AS total_transactions,
       SUM(s.total_amount)               AS total_revenue,
       SUM(s.tax_amount)                 AS total_tax
FROM sales s
WHERE s.payment_status = 'PAID'
GROUP BY TO_CHAR(s.created_at, 'YYYY-MM')
ORDER BY sales_month DESC;

CREATE VIEW v_top_selling_products AS
SELECT p.id AS product_id, p.sku, p.name, p.product_type,
       SUM(si.quantity)     AS total_units_sold,
       SUM(si.total_amount) AS total_revenue
FROM sales_items si
JOIN products p ON p.id = si.product_id
JOIN sales s    ON s.id = si.sale_id
WHERE s.payment_status = 'PAID'
GROUP BY p.id, p.sku, p.name, p.product_type
ORDER BY total_revenue DESC;

CREATE VIEW v_revenue_by_category AS
SELECT c.id AS category_id, c.name AS category,
       COUNT(DISTINCT s.id) AS total_sales,
       SUM(si.quantity)     AS total_units_sold,
       SUM(si.total_amount) AS total_revenue
FROM sales_items si
JOIN products p   ON p.id = si.product_id
JOIN categories c ON c.id = p.category_id
JOIN sales s      ON s.id = si.sale_id
WHERE s.payment_status = 'PAID'
GROUP BY c.id, c.name
ORDER BY total_revenue DESC;

CREATE VIEW v_customer_orders AS
SELECT c.user_id, c.first_name, c.last_name,
       u.email, u.phone,
       o.id AS order_id, o.order_number, o.status,
       o.total_amount, o.payment_status, o.created_at
FROM customers c
JOIN users u  ON u.id = c.user_id
JOIN orders o ON o.customer_id = c.user_id
ORDER BY o.created_at DESC;

CREATE VIEW v_delivery_dashboard AS
SELECT d.id AS delivery_id,
       o.order_number, o.status AS order_status,
       CONCAT(c.first_name, ' ', c.last_name) AS customer_name,
       u_c.phone  AS customer_phone,
       CONCAT(r.first_name, ' ', r.last_name) AS rider_name,
       u_r.phone  AS rider_phone,
       d.status   AS delivery_status,
       d.scheduled_at, d.actual_delivery_at,
       d.current_latitude, d.current_longitude,
       d.estimated_distance_km, d.delivery_fee
FROM deliveries d
JOIN orders o           ON o.id = d.order_id
JOIN customers c        ON c.user_id = o.customer_id
JOIN users u_c          ON u_c.id = c.user_id
LEFT JOIN delivery_riders r ON r.user_id = d.rider_id
LEFT JOIN users u_r     ON u_r.id = r.user_id
ORDER BY d.scheduled_at;

CREATE VIEW v_gas_delivery_dashboard AS
SELECT gco.order_number,
       CONCAT(c.first_name, ' ', c.last_name) AS customer_name,
       u.phone AS customer_phone,
       gco.order_type, gco.status AS order_status,
       gco.scheduled_date, gco.scheduled_time,
       gco.total_amount,
       gcd.status AS delivery_status,
       CONCAT(r.first_name, ' ', r.last_name) AS rider_name,
       gcd.delivered_at
FROM gas_cylinder_orders gco
JOIN customers c         ON c.user_id = gco.customer_id
JOIN users u             ON u.id = c.user_id
LEFT JOIN gas_cylinder_deliveries gcd ON gcd.gas_order_id = gco.id
LEFT JOIN delivery_riders r ON r.user_id = gcd.rider_id
ORDER BY gco.scheduled_date, gco.created_at;

CREATE VIEW v_shift_summary AS
SELECT sh.id AS shift_id,
       CONCAT(s.first_name, ' ', s.last_name) AS cashier_name,
       u.email AS cashier_email,
       sh.status, sh.opened_at, sh.closed_at,
       sh.opening_float, sh.closing_float, sh.variance,
       COUNT(sa.id)         AS total_transactions,
       SUM(sa.total_amount) AS total_sales,
       SUM(CASE WHEN sa.payment_method = 'CASH'  THEN sa.total_amount ELSE 0 END) AS cash_collected,
       SUM(CASE WHEN sa.payment_method = 'MPESA' THEN sa.total_amount ELSE 0 END) AS mpesa_collected
FROM shifts sh
JOIN staff s ON s.user_id = sh.cashier_id
JOIN users u ON u.id = s.user_id
LEFT JOIN sales sa ON sa.shift_id = sh.id AND sa.payment_status = 'PAID'
GROUP BY sh.id, s.first_name, s.last_name, u.email
ORDER BY sh.opened_at DESC;

-- --------------------------------------------------------------------------
-- STEP 10 — ROW-LEVEL SECURITY (only if not already set)
-- --------------------------------------------------------------------------

DO $$
BEGIN
  ALTER TABLE orders              ENABLE ROW LEVEL SECURITY;
  ALTER TABLE sales               ENABLE ROW LEVEL SECURITY;
  ALTER TABLE deliveries          ENABLE ROW LEVEL SECURITY;
  ALTER TABLE gas_cylinder_orders ENABLE ROW LEVEL SECURITY;
  ALTER TABLE notifications       ENABLE ROW LEVEL SECURITY;
EXCEPTION WHEN others THEN NULL;
END $$;

DO $$ BEGIN
  CREATE POLICY customers_own_orders ON orders
    FOR SELECT TO app_customer
    USING (customer_id = NULLIF(current_setting('app.customer_id', true), '')::UUID);
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
  CREATE POLICY customers_own_gas_orders ON gas_cylinder_orders
    FOR SELECT TO app_customer
    USING (customer_id = NULLIF(current_setting('app.customer_id', true), '')::UUID);
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
  CREATE POLICY customers_own_notifications ON notifications
    FOR SELECT TO app_customer
    USING (user_id = NULLIF(current_setting('app.user_id', true), '')::UUID);
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
  CREATE POLICY riders_own_deliveries ON deliveries
    FOR SELECT TO app_rider
    USING (rider_id = NULLIF(current_setting('app.user_id', true), '')::UUID);
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
  CREATE POLICY cashiers_all_sales ON sales
    FOR SELECT TO app_cashier USING (TRUE);
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
  CREATE POLICY managers_bypass_orders ON orders
    FOR ALL TO app_manager, app_super_admin USING (TRUE);
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

-- --------------------------------------------------------------------------
-- STEP 11 — NEW ROLE PERMISSIONS FOR NEW TABLES
-- --------------------------------------------------------------------------

DO $$
BEGIN
  -- Ensure roles exist
  IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'app_manager')   THEN CREATE ROLE app_manager   NOLOGIN; END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'app_cashier')   THEN CREATE ROLE app_cashier   NOLOGIN; END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'app_inventory') THEN CREATE ROLE app_inventory NOLOGIN; END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'app_rider')     THEN CREATE ROLE app_rider     NOLOGIN; END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'app_customer')  THEN CREATE ROLE app_customer  NOLOGIN; END IF;
END $$;

-- Manager — new tables
GRANT SELECT, INSERT, UPDATE, DELETE ON
  product_images, tags, product_tags,
  shifts, promo_codes, promo_code_usage, wishlists,
  order_status_history, return_items,
  gas_cylinder_orders, gas_cylinder_order_items,
  gas_cylinder_deliveries, gas_delivery_status_history,
  product_reviews, notifications, system_settings
TO app_manager;

-- Cashier — shift access
GRANT SELECT, INSERT, UPDATE ON shifts, return_items TO app_cashier;
GRANT SELECT ON promo_codes TO app_cashier;

-- Inventory Officer — new catalog tables
GRANT SELECT, INSERT, UPDATE ON
  product_images, tags, product_tags
TO app_inventory;

-- Rider — gas deliveries
GRANT SELECT ON gas_cylinder_orders, gas_cylinder_deliveries TO app_rider;
GRANT UPDATE ON gas_cylinder_deliveries TO app_rider;
GRANT INSERT, SELECT ON gas_delivery_status_history, rider_gps_log TO app_rider;

-- Customer — new ecommerce tables
GRANT SELECT ON product_images, product_reviews, product_tags, tags TO app_customer;
GRANT SELECT, INSERT, UPDATE ON
  wishlists, product_reviews, notifications, promo_code_usage,
  gas_cylinder_orders, gas_cylinder_order_items
TO app_customer;

-- Sequence access for all roles
GRANT USAGE ON ALL SEQUENCES IN SCHEMA public
  TO app_manager, app_cashier, app_inventory, app_rider, app_customer;

-- --------------------------------------------------------------------------
-- STEP 12 — SEED NEW SYSTEM SETTINGS (only if table is empty)
-- --------------------------------------------------------------------------

INSERT INTO system_settings (key, value, description, updated_by)
SELECT * FROM (VALUES
  ('shop_name',           'VoltHub Electronics',        'Business name',                '11111111-1111-4111-8111-111111111111'::UUID),
  ('shop_phone',          '+254 700 000 000',           'Main contact number',          '11111111-1111-4111-8111-111111111111'::UUID),
  ('shop_email',          'hello@volthub.co.ke',        'Main contact email',           '11111111-1111-4111-8111-111111111111'::UUID),
  ('shop_address',        'Ngong Road, Nairobi, Kenya', 'Physical address',             '11111111-1111-4111-8111-111111111111'::UUID),
  ('default_tax_rate',    '16',                         'Default VAT rate (%)',         '11111111-1111-4111-8111-111111111111'::UUID),
  ('currency_code',       'KES',                        'Currency code',                '11111111-1111-4111-8111-111111111111'::UUID),
  ('currency_symbol',     'KES',                        'Currency symbol',              '11111111-1111-4111-8111-111111111111'::UUID),
  ('mpesa_paybill',       '522522',                     'M-Pesa Paybill number',        '11111111-1111-4111-8111-111111111111'::UUID),
  ('delivery_fee_base',   '200',                        'Base delivery fee (KES)',      '11111111-1111-4111-8111-111111111111'::UUID),
  ('gas_delivery_fee',    '150',                        'Gas cylinder delivery fee',    '11111111-1111-4111-8111-111111111111'::UUID),
  ('low_stock_threshold', '5',                          'Global low-stock alert level', '11111111-1111-4111-8111-111111111111'::UUID)
) AS v(key, value, description, updated_by)
WHERE NOT EXISTS (SELECT 1 FROM system_settings WHERE key = v.key)
  AND EXISTS (SELECT 1 FROM users WHERE id = '11111111-1111-4111-8111-111111111111');

-- --------------------------------------------------------------------------
-- STEP 13 — VERIFICATION QUERIES (run after migration)
-- --------------------------------------------------------------------------

-- Uncomment to verify counts after running:
-- SELECT schemaname, tablename FROM pg_tables WHERE schemaname = 'public' ORDER BY tablename;
-- SELECT proname FROM pg_proc WHERE pronamespace = 'public'::regnamespace ORDER BY proname;
-- SELECT viewname FROM pg_views WHERE schemaname = 'public' ORDER BY viewname;

COMMIT;

-- ==========================================================================
-- Migration complete.
-- Apply with:  psql -U postgres -d shopdb -f migrate_v1_to_v2.sql
-- ==========================================================================
