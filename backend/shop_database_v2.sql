-- ==========================================================================
-- shop_database_v2.sql
-- Production-Ready PostgreSQL Database
-- Electronics Shop | POS | E-commerce | Gas Cylinder Delivery System
-- Version: 2.0.0  |  Date: 2026-09-27
-- Designed for PostgreSQL 14+
-- ==========================================================================

-- --------------------------------------------------------------------------
-- 0. EXTENSIONS
-- --------------------------------------------------------------------------
CREATE EXTENSION IF NOT EXISTS pgcrypto;
CREATE EXTENSION IF NOT EXISTS citext;
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- --------------------------------------------------------------------------
-- 1. ENUM TYPES
-- --------------------------------------------------------------------------

CREATE TYPE user_role AS ENUM (
  'SUPER_ADMIN', 'MANAGER', 'CASHIER', 'INVENTORY_OFFICER',
  'DELIVERY_RIDER', 'CUSTOMER'
);

CREATE TYPE user_status AS ENUM (
  'ACTIVE', 'INACTIVE', 'PENDING_VERIFICATION', 'SUSPENDED'
);

CREATE TYPE product_type AS ENUM (
  'ELECTRONICS', 'APPLIANCE', 'ACCESSORY', 'GAS_CYLINDER', 'OTHER'
);

CREATE TYPE order_status AS ENUM (
  'PENDING', 'CONFIRMED', 'PROCESSING', 'PACKED',
  'OUT_FOR_DELIVERY', 'DELIVERED', 'CANCELLED', 'RETURNED', 'FAILED'
);

CREATE TYPE payment_method AS ENUM (
  'CASH', 'MPESA', 'CARD', 'BANK_TRANSFER', 'WALLET', 'VOUCHER'
);

CREATE TYPE payment_status AS ENUM (
  'PENDING', 'PAID', 'PARTIAL', 'FAILED', 'REFUNDED'
);

CREATE TYPE movement_type AS ENUM (
  'PURCHASE', 'SALE', 'ADJUSTMENT', 'RETURN_IN',
  'RETURN_OUT', 'RESERVATION', 'DAMAGE', 'TRANSFER'
);

CREATE TYPE delivery_status AS ENUM (
  'PENDING', 'ASSIGNED', 'PICKED_UP', 'IN_TRANSIT',
  'DELIVERED', 'FAILED', 'CANCELLED'
);

CREATE TYPE return_status AS ENUM (
  'REQUESTED', 'APPROVED', 'REJECTED', 'COMPLETED'
);

CREATE TYPE rider_status AS ENUM (
  'ACTIVE', 'OFFLINE', 'SUSPENDED'
);

CREATE TYPE purchase_order_status AS ENUM (
  'DRAFT', 'PENDING', 'PARTIAL', 'RECEIVED', 'CANCELLED'
);

CREATE TYPE cart_status AS ENUM (
  'ACTIVE', 'CHECKED_OUT', 'ABANDONED'
);

CREATE TYPE notification_type AS ENUM (
  'ORDER_UPDATE', 'DELIVERY_UPDATE', 'LOW_STOCK', 'PAYMENT',
  'PROMO', 'SYSTEM', 'RETURN_UPDATE'
);

CREATE TYPE shift_status AS ENUM (
  'OPEN', 'CLOSED', 'SUSPENDED'
);

-- --------------------------------------------------------------------------
-- 2. HELPER: auto updated_at trigger function
-- --------------------------------------------------------------------------

CREATE OR REPLACE FUNCTION set_updated_at()
RETURNS TRIGGER AS $$
BEGIN
  NEW.updated_at = NOW();
  RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- --------------------------------------------------------------------------
-- 3. USERS & AUTHENTICATION
-- --------------------------------------------------------------------------

CREATE TABLE users (
  id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  email           CITEXT NOT NULL UNIQUE,
  phone           VARCHAR(30),
  password_hash   VARCHAR(255) NOT NULL,
  role            user_role NOT NULL,
  status          user_status NOT NULL DEFAULT 'PENDING_VERIFICATION',
  email_verified  BOOLEAN NOT NULL DEFAULT FALSE,
  phone_verified  BOOLEAN NOT NULL DEFAULT FALSE,
  last_login_at   TIMESTAMPTZ,
  created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE TRIGGER users_updated_at BEFORE UPDATE ON users
  FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE INDEX idx_users_email  ON users(email);
CREATE INDEX idx_users_role   ON users(role);
CREATE INDEX idx_users_status ON users(status);

-- --------------------------------------------------------------------------
-- 4. STAFF
-- --------------------------------------------------------------------------

CREATE TABLE staff (
  user_id       UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
  first_name    VARCHAR(100) NOT NULL,
  last_name     VARCHAR(100) NOT NULL,
  national_id   VARCHAR(50),
  department    VARCHAR(100),
  hire_date     DATE NOT NULL DEFAULT CURRENT_DATE,
  manager_id    UUID REFERENCES staff(user_id),
  created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE TRIGGER staff_updated_at BEFORE UPDATE ON staff
  FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE INDEX idx_staff_manager ON staff(manager_id);

-- --------------------------------------------------------------------------
-- 5. CUSTOMERS
-- --------------------------------------------------------------------------

CREATE TABLE customers (
  user_id        UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
  first_name     VARCHAR(100) NOT NULL,
  last_name      VARCHAR(100) NOT NULL,
  date_of_birth  DATE,
  gender         VARCHAR(10),
  loyalty_points INTEGER NOT NULL DEFAULT 0 CHECK (loyalty_points >= 0),
  created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE TRIGGER customers_updated_at BEFORE UPDATE ON customers
  FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE INDEX idx_customers_name ON customers(first_name, last_name);

-- --------------------------------------------------------------------------
-- 6. DELIVERY RIDERS
-- --------------------------------------------------------------------------

CREATE TABLE delivery_riders (
  user_id         UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
  first_name      VARCHAR(100) NOT NULL,
  last_name       VARCHAR(100) NOT NULL,
  vehicle_type    VARCHAR(50),
  license_number  VARCHAR(80),
  status          rider_status NOT NULL DEFAULT 'ACTIVE',
  rating          NUMERIC(3,2) NOT NULL DEFAULT 0 CHECK (rating >= 0 AND rating <= 5),
  total_deliveries INTEGER NOT NULL DEFAULT 0 CHECK (total_deliveries >= 0),
  created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE TRIGGER delivery_riders_updated_at BEFORE UPDATE ON delivery_riders
  FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE INDEX idx_riders_status ON delivery_riders(status);

-- --------------------------------------------------------------------------
-- 7. ADDRESSES
-- --------------------------------------------------------------------------

CREATE TABLE addresses (
  id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id        UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  address_type   VARCHAR(30) NOT NULL CHECK (address_type IN ('HOME','WORK','DELIVERY','OTHER')),
  label          VARCHAR(80),
  line1          VARCHAR(255) NOT NULL,
  line2          VARCHAR(255),
  city           VARCHAR(100) NOT NULL,
  state          VARCHAR(100),
  postal_code    VARCHAR(30),
  country        VARCHAR(100) NOT NULL DEFAULT 'Kenya',
  latitude       NUMERIC(10,7),
  longitude      NUMERIC(10,7),
  is_default     BOOLEAN NOT NULL DEFAULT FALSE,
  created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE TRIGGER addresses_updated_at BEFORE UPDATE ON addresses
  FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE INDEX idx_addresses_user ON addresses(user_id);

-- --------------------------------------------------------------------------
-- 8. PRODUCT CATALOG
-- --------------------------------------------------------------------------

CREATE TABLE categories (
  id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  name               VARCHAR(150) NOT NULL,
  slug               VARCHAR(150) NOT NULL UNIQUE,
  parent_category_id UUID REFERENCES categories(id),
  description        TEXT,
  image_url          VARCHAR(500),
  sort_order         INTEGER NOT NULL DEFAULT 0,
  is_active          BOOLEAN NOT NULL DEFAULT TRUE,
  created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE TRIGGER categories_updated_at BEFORE UPDATE ON categories
  FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE INDEX idx_categories_parent ON categories(parent_category_id);
CREATE INDEX idx_categories_slug   ON categories(slug);

CREATE TABLE brands (
  id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  name        VARCHAR(150) NOT NULL UNIQUE,
  slug        VARCHAR(150) NOT NULL UNIQUE,
  logo_url    VARCHAR(500),
  website     VARCHAR(255),
  country     VARCHAR(100),
  is_active   BOOLEAN NOT NULL DEFAULT TRUE,
  created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE TRIGGER brands_updated_at BEFORE UPDATE ON brands
  FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TABLE suppliers (
  id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  name            VARCHAR(200) NOT NULL,
  contact_name    VARCHAR(150),
  phone           VARCHAR(30),
  email           VARCHAR(255),
  address         TEXT,
  city            VARCHAR(100),
  country         VARCHAR(100) DEFAULT 'Kenya',
  tax_number      VARCHAR(100),
  bank_account    VARCHAR(100),
  payment_terms   INTEGER NOT NULL DEFAULT 30 CHECK (payment_terms >= 0),
  is_active       BOOLEAN NOT NULL DEFAULT TRUE,
  notes           TEXT,
  created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE TRIGGER suppliers_updated_at BEFORE UPDATE ON suppliers
  FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TABLE products (
  id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  sku                VARCHAR(100) NOT NULL UNIQUE,
  barcode            VARCHAR(100),
  name               VARCHAR(200) NOT NULL,
  slug               VARCHAR(200) NOT NULL UNIQUE,
  description        TEXT,
  short_description  VARCHAR(500),
  category_id        UUID NOT NULL REFERENCES categories(id),
  brand_id           UUID REFERENCES brands(id),
  supplier_id        UUID REFERENCES suppliers(id),
  product_type       product_type NOT NULL,
  unit_of_measure    VARCHAR(30) NOT NULL DEFAULT 'PCS',
  cost_price         NUMERIC(12,2) NOT NULL CHECK (cost_price >= 0),
  base_price         NUMERIC(12,2) NOT NULL CHECK (base_price > 0),
  sale_price         NUMERIC(12,2) CHECK (sale_price >= 0),
  tax_rate           NUMERIC(5,2) NOT NULL DEFAULT 0 CHECK (tax_rate >= 0),
  weight_kg          NUMERIC(10,3),
  cylinder_size_kg   NUMERIC(8,2),
  refill_price       NUMERIC(12,2) CHECK (refill_price >= 0),
  is_active          BOOLEAN NOT NULL DEFAULT TRUE,
  is_featured        BOOLEAN NOT NULL DEFAULT FALSE,
  is_gas_product     BOOLEAN NOT NULL DEFAULT FALSE,
  requires_delivery  BOOLEAN NOT NULL DEFAULT FALSE,
  meta_title         VARCHAR(255),
  meta_description   VARCHAR(500),
  created_by         UUID REFERENCES users(id),
  created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE TRIGGER products_updated_at BEFORE UPDATE ON products
  FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE INDEX idx_products_category ON products(category_id);
CREATE INDEX idx_products_brand    ON products(brand_id);
CREATE INDEX idx_products_supplier ON products(supplier_id);
CREATE INDEX idx_products_type     ON products(product_type);
CREATE INDEX idx_products_sku      ON products(sku);
CREATE INDEX idx_products_slug     ON products(slug);
CREATE INDEX idx_products_active   ON products(is_active);

CREATE TABLE product_images (
  id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  product_id  UUID NOT NULL REFERENCES products(id) ON DELETE CASCADE,
  url         VARCHAR(500) NOT NULL,
  alt_text    VARCHAR(255),
  is_primary  BOOLEAN NOT NULL DEFAULT FALSE,
  sort_order  INTEGER NOT NULL DEFAULT 0,
  created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_product_images_product ON product_images(product_id);

CREATE TABLE tags (
  id   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  name VARCHAR(100) NOT NULL UNIQUE,
  slug VARCHAR(100) NOT NULL UNIQUE
);

CREATE TABLE product_tags (
  product_id UUID NOT NULL REFERENCES products(id) ON DELETE CASCADE,
  tag_id     UUID NOT NULL REFERENCES tags(id) ON DELETE CASCADE,
  PRIMARY KEY (product_id, tag_id)
);

-- --------------------------------------------------------------------------
-- 9. INVENTORY
-- --------------------------------------------------------------------------

CREATE TABLE inventory (
  product_id         UUID PRIMARY KEY REFERENCES products(id) ON DELETE CASCADE,
  available_qty      INTEGER NOT NULL DEFAULT 0 CHECK (available_qty >= 0),
  reserved_qty       INTEGER NOT NULL DEFAULT 0 CHECK (reserved_qty >= 0),
  damaged_qty        INTEGER NOT NULL DEFAULT 0 CHECK (damaged_qty >= 0),
  reorder_level      INTEGER NOT NULL DEFAULT 0 CHECK (reorder_level >= 0),
  max_qty            INTEGER CHECK (max_qty >= 0),
  warehouse_location VARCHAR(100),
  last_counted_at    TIMESTAMPTZ,
  created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE TRIGGER inventory_updated_at BEFORE UPDATE ON inventory
  FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE INDEX idx_inventory_reorder ON inventory(reorder_level);

CREATE TABLE inventory_movements (
  id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  product_id       UUID NOT NULL REFERENCES products(id),
  movement_type    movement_type NOT NULL,
  quantity_delta   INTEGER NOT NULL,
  qty_before       INTEGER,
  qty_after        INTEGER,
  reference_table  VARCHAR(100),
  reference_id     UUID,
  notes            TEXT,
  performed_by     UUID REFERENCES users(id),
  created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_inv_movements_product ON inventory_movements(product_id);
CREATE INDEX idx_inv_movements_type    ON inventory_movements(movement_type);
CREATE INDEX idx_inv_movements_date    ON inventory_movements(created_at);

CREATE TABLE stock_adjustments (
  id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  product_id       UUID NOT NULL REFERENCES products(id),
  adjustment_type  VARCHAR(20) NOT NULL CHECK (adjustment_type IN ('INCREASE','DECREASE')),
  quantity         INTEGER NOT NULL CHECK (quantity > 0),
  reason           TEXT NOT NULL,
  reference_number VARCHAR(80),
  approved_by      UUID REFERENCES users(id),
  performed_by     UUID REFERENCES users(id),
  created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE TRIGGER stock_adjustments_updated_at BEFORE UPDATE ON stock_adjustments
  FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE INDEX idx_stock_adj_product ON stock_adjustments(product_id);

CREATE TABLE purchase_orders (
  id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  po_number              VARCHAR(80) NOT NULL UNIQUE,
  supplier_id            UUID NOT NULL REFERENCES suppliers(id),
  status                 purchase_order_status NOT NULL DEFAULT 'DRAFT',
  expected_delivery_date DATE,
  actual_delivery_date   DATE,
  subtotal               NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (subtotal >= 0),
  tax_amount             NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (tax_amount >= 0),
  total_amount           NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (total_amount >= 0),
  payment_method         payment_method,
  payment_status         payment_status NOT NULL DEFAULT 'PENDING',
  notes                  TEXT,
  ordered_by             UUID REFERENCES users(id),
  received_by            UUID REFERENCES users(id),
  created_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at             TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE TRIGGER purchase_orders_updated_at BEFORE UPDATE ON purchase_orders
  FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE INDEX idx_po_supplier ON purchase_orders(supplier_id);
CREATE INDEX idx_po_status   ON purchase_orders(status);

CREATE TABLE purchase_order_items (
  id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  purchase_order_id UUID NOT NULL REFERENCES purchase_orders(id) ON DELETE CASCADE,
  product_id        UUID NOT NULL REFERENCES products(id),
  ordered_qty       INTEGER NOT NULL CHECK (ordered_qty > 0),
  received_qty      INTEGER NOT NULL DEFAULT 0 CHECK (received_qty >= 0),
  unit_cost         NUMERIC(12,2) NOT NULL CHECK (unit_cost >= 0),
  tax_rate          NUMERIC(5,2) NOT NULL DEFAULT 0,
  total_cost        NUMERIC(12,2) GENERATED ALWAYS AS (ordered_qty * unit_cost) STORED,
  created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE TRIGGER purchase_order_items_updated_at BEFORE UPDATE ON purchase_order_items
  FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- --------------------------------------------------------------------------
-- 10. POS SHIFTS
-- --------------------------------------------------------------------------

CREATE TABLE shifts (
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
CREATE INDEX idx_shifts_cashier ON shifts(cashier_id);
CREATE INDEX idx_shifts_status  ON shifts(status);

-- --------------------------------------------------------------------------
-- 11. PROMOTIONS
-- --------------------------------------------------------------------------

CREATE TABLE promo_codes (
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
CREATE INDEX idx_promo_code   ON promo_codes(code);
CREATE INDEX idx_promo_active ON promo_codes(is_active, expires_at);

CREATE TABLE promo_code_usage (
  id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  promo_code_id UUID NOT NULL REFERENCES promo_codes(id),
  customer_id   UUID NOT NULL REFERENCES customers(user_id),
  order_id      UUID,
  used_at       TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_promo_usage_customer ON promo_code_usage(customer_id);

-- --------------------------------------------------------------------------
-- 12. CARTS & WISHLISTS
-- --------------------------------------------------------------------------

CREATE TABLE carts (
  id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  customer_id     UUID NOT NULL UNIQUE REFERENCES customers(user_id) ON DELETE CASCADE,
  cart_status     cart_status NOT NULL DEFAULT 'ACTIVE',
  promo_code_id   UUID REFERENCES promo_codes(id),
  discount_amount NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (discount_amount >= 0),
  created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE TRIGGER carts_updated_at BEFORE UPDATE ON carts
  FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TABLE cart_items (
  id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  cart_id    UUID NOT NULL REFERENCES carts(id) ON DELETE CASCADE,
  product_id UUID NOT NULL REFERENCES products(id),
  quantity   INTEGER NOT NULL CHECK (quantity > 0),
  unit_price NUMERIC(12,2) NOT NULL CHECK (unit_price >= 0),
  added_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  UNIQUE (cart_id, product_id)
);
CREATE TRIGGER cart_items_updated_at BEFORE UPDATE ON cart_items
  FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE INDEX idx_cart_items_cart ON cart_items(cart_id);

CREATE TABLE wishlists (
  id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  customer_id UUID NOT NULL REFERENCES customers(user_id) ON DELETE CASCADE,
  product_id  UUID NOT NULL REFERENCES products(id) ON DELETE CASCADE,
  created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  UNIQUE (customer_id, product_id)
);
CREATE INDEX idx_wishlists_customer ON wishlists(customer_id);

-- --------------------------------------------------------------------------
-- 13. ORDERS
-- --------------------------------------------------------------------------

CREATE TABLE orders (
  id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  order_number        VARCHAR(80) NOT NULL UNIQUE,
  customer_id         UUID NOT NULL REFERENCES customers(user_id),
  shipping_address_id UUID NOT NULL REFERENCES addresses(id),
  status              order_status NOT NULL DEFAULT 'PENDING',
  promo_code_id       UUID REFERENCES promo_codes(id),
  subtotal            NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (subtotal >= 0),
  tax_amount          NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (tax_amount >= 0),
  shipping_fee        NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (shipping_fee >= 0),
  discount_amount     NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (discount_amount >= 0),
  total_amount        NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (total_amount >= 0),
  payment_method      payment_method,
  payment_status      payment_status NOT NULL DEFAULT 'PENDING',
  customer_notes      TEXT,
  internal_notes      TEXT,
  cancelled_at        TIMESTAMPTZ,
  cancellation_reason TEXT,
  created_by          UUID REFERENCES users(id),
  created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE TRIGGER orders_updated_at BEFORE UPDATE ON orders
  FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE INDEX idx_orders_customer   ON orders(customer_id);
CREATE INDEX idx_orders_status     ON orders(status);
CREATE INDEX idx_orders_created_at ON orders(created_at);
CREATE INDEX idx_orders_number     ON orders(order_number);

ALTER TABLE promo_code_usage
  ADD CONSTRAINT fk_promo_usage_order FOREIGN KEY (order_id) REFERENCES orders(id);

CREATE TABLE order_items (
  id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  order_id        UUID NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
  product_id      UUID NOT NULL REFERENCES products(id),
  quantity        INTEGER NOT NULL CHECK (quantity > 0),
  unit_price      NUMERIC(12,2) NOT NULL CHECK (unit_price >= 0),
  tax_rate        NUMERIC(5,2) NOT NULL DEFAULT 0,
  tax_amount      NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (tax_amount >= 0),
  discount_amount NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (discount_amount >= 0),
  total_amount    NUMERIC(12,2) NOT NULL CHECK (total_amount >= 0),
  created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE TRIGGER order_items_updated_at BEFORE UPDATE ON order_items
  FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE INDEX idx_order_items_order   ON order_items(order_id);
CREATE INDEX idx_order_items_product ON order_items(product_id);

CREATE TABLE order_status_history (
  id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  order_id   UUID NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
  status     order_status NOT NULL,
  notes      TEXT,
  changed_by UUID REFERENCES users(id),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_order_status_history ON order_status_history(order_id);

-- --------------------------------------------------------------------------
-- 14. POS SALES
-- --------------------------------------------------------------------------

CREATE TABLE sales (
  id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  receipt_number  VARCHAR(80) NOT NULL UNIQUE,
  shift_id        UUID REFERENCES shifts(id),
  staff_id        UUID NOT NULL REFERENCES staff(user_id),
  customer_id     UUID REFERENCES customers(user_id),
  order_id        UUID REFERENCES orders(id),
  sale_type       VARCHAR(20) NOT NULL DEFAULT 'POS' CHECK (sale_type IN ('POS','ONLINE','HYBRID')),
  status          order_status NOT NULL DEFAULT 'DELIVERED',
  subtotal        NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (subtotal >= 0),
  tax_amount      NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (tax_amount >= 0),
  discount_amount NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (discount_amount >= 0),
  total_amount    NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (total_amount >= 0),
  payment_method  payment_method NOT NULL,
  payment_status  payment_status NOT NULL DEFAULT 'PENDING',
  cash_received   NUMERIC(12,2) DEFAULT 0 CHECK (cash_received >= 0),
  change_amount   NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (change_amount >= 0),
  mpesa_ref       VARCHAR(100),
  card_ref        VARCHAR(100),
  notes           TEXT,
  created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE TRIGGER sales_updated_at BEFORE UPDATE ON sales
  FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE INDEX idx_sales_staff      ON sales(staff_id);
CREATE INDEX idx_sales_customer   ON sales(customer_id);
CREATE INDEX idx_sales_created_at ON sales(created_at);
CREATE INDEX idx_sales_shift      ON sales(shift_id);
CREATE INDEX idx_sales_type       ON sales(sale_type);

CREATE TABLE sales_items (
  id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  sale_id         UUID NOT NULL REFERENCES sales(id) ON DELETE CASCADE,
  product_id      UUID NOT NULL REFERENCES products(id),
  quantity        INTEGER NOT NULL CHECK (quantity > 0),
  unit_price      NUMERIC(12,2) NOT NULL CHECK (unit_price >= 0),
  tax_rate        NUMERIC(5,2) NOT NULL DEFAULT 0,
  tax_amount      NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (tax_amount >= 0),
  discount_amount NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (discount_amount >= 0),
  total_amount    NUMERIC(12,2) NOT NULL CHECK (total_amount >= 0),
  created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE TRIGGER sales_items_updated_at BEFORE UPDATE ON sales_items
  FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE INDEX idx_sales_items_sale    ON sales_items(sale_id);
CREATE INDEX idx_sales_items_product ON sales_items(product_id);

-- --------------------------------------------------------------------------
-- 15. PAYMENTS
-- --------------------------------------------------------------------------

CREATE TABLE payments (
  id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  sale_id            UUID REFERENCES sales(id),
  order_id           UUID REFERENCES orders(id),
  customer_id        UUID REFERENCES customers(user_id),
  payment_method     payment_method NOT NULL,
  amount             NUMERIC(12,2) NOT NULL CHECK (amount > 0),
  provider_reference VARCHAR(255),
  status             payment_status NOT NULL DEFAULT 'PENDING',
  provider_response  JSONB,
  paid_at            TIMESTAMPTZ,
  created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  CONSTRAINT chk_payment_source CHECK (
    (sale_id IS NOT NULL AND order_id IS NULL) OR
    (sale_id IS NULL AND order_id IS NOT NULL) OR
    (sale_id IS NULL AND order_id IS NULL)
  )
);
CREATE TRIGGER payments_updated_at BEFORE UPDATE ON payments
  FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE INDEX idx_payments_sale   ON payments(sale_id);
CREATE INDEX idx_payments_order  ON payments(order_id);
CREATE INDEX idx_payments_status ON payments(status);
CREATE INDEX idx_payments_method ON payments(payment_method);

-- --------------------------------------------------------------------------
-- 16. RETURNS & REFUNDS
-- --------------------------------------------------------------------------

CREATE TABLE returns (
  id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  return_number  VARCHAR(80) NOT NULL UNIQUE,
  sale_id        UUID REFERENCES sales(id),
  order_id       UUID REFERENCES orders(id),
  customer_id    UUID NOT NULL REFERENCES customers(user_id),
  reason         TEXT NOT NULL,
  status         return_status NOT NULL DEFAULT 'REQUESTED',
  return_amount  NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (return_amount >= 0),
  approved_by    UUID REFERENCES users(id),
  approved_at    TIMESTAMPTZ,
  created_by     UUID REFERENCES users(id),
  created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE TRIGGER returns_updated_at BEFORE UPDATE ON returns
  FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE INDEX idx_returns_customer ON returns(customer_id);
CREATE INDEX idx_returns_status   ON returns(status);

CREATE TABLE return_items (
  id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  return_id    UUID NOT NULL REFERENCES returns(id) ON DELETE CASCADE,
  product_id   UUID NOT NULL REFERENCES products(id),
  quantity     INTEGER NOT NULL CHECK (quantity > 0),
  unit_price   NUMERIC(12,2) NOT NULL,
  total_amount NUMERIC(12,2) NOT NULL,
  condition    VARCHAR(50) CHECK (condition IN ('GOOD','DAMAGED','DEFECTIVE')),
  created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE refunds (
  id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  return_id      UUID NOT NULL REFERENCES returns(id) ON DELETE CASCADE,
  payment_method payment_method NOT NULL,
  amount         NUMERIC(12,2) NOT NULL CHECK (amount > 0),
  status         payment_status NOT NULL DEFAULT 'PENDING',
  mpesa_ref      VARCHAR(100),
  processed_by   UUID REFERENCES staff(user_id),
  processed_at   TIMESTAMPTZ,
  notes          TEXT,
  created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE TRIGGER refunds_updated_at BEFORE UPDATE ON refunds
  FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- --------------------------------------------------------------------------
-- 17. DELIVERIES
-- --------------------------------------------------------------------------

CREATE TABLE deliveries (
  id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  order_id              UUID NOT NULL REFERENCES orders(id),
  rider_id              UUID REFERENCES delivery_riders(user_id),
  pickup_address_id     UUID REFERENCES addresses(id),
  delivery_address_id   UUID NOT NULL REFERENCES addresses(id),
  scheduled_at          TIMESTAMPTZ,
  picked_up_at          TIMESTAMPTZ,
  actual_delivery_at    TIMESTAMPTZ,
  status                delivery_status NOT NULL DEFAULT 'PENDING',
  current_latitude      NUMERIC(10,7),
  current_longitude     NUMERIC(10,7),
  estimated_distance_km NUMERIC(8,2) DEFAULT 0,
  delivery_fee          NUMERIC(12,2) DEFAULT 0 CHECK (delivery_fee >= 0),
  delivery_notes        TEXT,
  proof_of_delivery_url VARCHAR(500),
  customer_rating       INTEGER CHECK (customer_rating BETWEEN 1 AND 5),
  customer_feedback     TEXT,
  created_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at            TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE TRIGGER deliveries_updated_at BEFORE UPDATE ON deliveries
  FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE INDEX idx_deliveries_order  ON deliveries(order_id);
CREATE INDEX idx_deliveries_rider  ON deliveries(rider_id);
CREATE INDEX idx_deliveries_status ON deliveries(status);

CREATE TABLE delivery_status_history (
  id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  delivery_id UUID NOT NULL REFERENCES deliveries(id) ON DELETE CASCADE,
  status      delivery_status NOT NULL,
  latitude    NUMERIC(10,7),
  longitude   NUMERIC(10,7),
  notes       TEXT,
  updated_by  UUID REFERENCES users(id),
  created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_delivery_history ON delivery_status_history(delivery_id);

CREATE TABLE rider_gps_log (
  id          BIGSERIAL PRIMARY KEY,
  rider_id    UUID NOT NULL REFERENCES delivery_riders(user_id),
  delivery_id UUID REFERENCES deliveries(id),
  latitude    NUMERIC(10,7) NOT NULL,
  longitude   NUMERIC(10,7) NOT NULL,
  speed_kmh   NUMERIC(6,2),
  heading     NUMERIC(5,2),
  recorded_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_gps_rider    ON rider_gps_log(rider_id, recorded_at DESC);
CREATE INDEX idx_gps_delivery ON rider_gps_log(delivery_id);

-- --------------------------------------------------------------------------
-- 18. GAS CYLINDER DELIVERY SYSTEM
-- --------------------------------------------------------------------------

CREATE TABLE gas_cylinder_orders (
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
CREATE INDEX idx_gas_orders_customer ON gas_cylinder_orders(customer_id);
CREATE INDEX idx_gas_orders_status   ON gas_cylinder_orders(status);
CREATE INDEX idx_gas_orders_date     ON gas_cylinder_orders(scheduled_date);

CREATE TABLE gas_cylinder_order_items (
  id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  gas_order_id UUID NOT NULL REFERENCES gas_cylinder_orders(id) ON DELETE CASCADE,
  product_id   UUID NOT NULL REFERENCES products(id),
  quantity     INTEGER NOT NULL CHECK (quantity > 0),
  unit_price   NUMERIC(12,2) NOT NULL CHECK (unit_price >= 0),
  total_amount NUMERIC(12,2) NOT NULL CHECK (total_amount >= 0),
  created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_gas_items_order ON gas_cylinder_order_items(gas_order_id);

CREATE TABLE gas_cylinder_deliveries (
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
CREATE INDEX idx_gas_delivery_order  ON gas_cylinder_deliveries(gas_order_id);
CREATE INDEX idx_gas_delivery_rider  ON gas_cylinder_deliveries(rider_id);
CREATE INDEX idx_gas_delivery_status ON gas_cylinder_deliveries(status);

CREATE TABLE gas_delivery_status_history (
  id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  gas_delivery_id UUID NOT NULL REFERENCES gas_cylinder_deliveries(id) ON DELETE CASCADE,
  status          delivery_status NOT NULL,
  latitude        NUMERIC(10,7),
  longitude       NUMERIC(10,7),
  notes           TEXT,
  updated_by      UUID REFERENCES users(id),
  created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_gas_del_history ON gas_delivery_status_history(gas_delivery_id);

-- --------------------------------------------------------------------------
-- 19. PRODUCT REVIEWS
-- --------------------------------------------------------------------------

CREATE TABLE product_reviews (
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
CREATE INDEX idx_reviews_product ON product_reviews(product_id);
CREATE INDEX idx_reviews_customer ON product_reviews(customer_id);

-- --------------------------------------------------------------------------
-- 20. NOTIFICATIONS
-- --------------------------------------------------------------------------

CREATE TABLE notifications (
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
CREATE INDEX idx_notifications_user ON notifications(user_id, is_read);
CREATE INDEX idx_notifications_date ON notifications(created_at DESC);

-- --------------------------------------------------------------------------
-- 21. SECURITY & SESSIONS
-- --------------------------------------------------------------------------

CREATE TABLE sessions (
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
CREATE INDEX idx_sessions_user    ON sessions(user_id);
CREATE INDEX idx_sessions_token   ON sessions(token_hash);
CREATE INDEX idx_sessions_expires ON sessions(expires_at);

CREATE TABLE login_attempts (
  id             BIGSERIAL PRIMARY KEY,
  email          CITEXT NOT NULL,
  ip_address     INET,
  user_agent     TEXT,
  success        BOOLEAN NOT NULL,
  failure_reason VARCHAR(100),
  attempted_at   TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_login_attempts_email ON login_attempts(email, attempted_at DESC);
CREATE INDEX idx_login_attempts_ip    ON login_attempts(ip_address, attempted_at DESC);

CREATE TABLE password_resets (
  id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id    UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  token_hash VARCHAR(255) NOT NULL UNIQUE,
  expires_at TIMESTAMPTZ NOT NULL,
  used_at    TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_password_resets_user  ON password_resets(user_id);
CREATE INDEX idx_password_resets_token ON password_resets(token_hash);

-- --------------------------------------------------------------------------
-- 22. AUDIT LOGS
-- --------------------------------------------------------------------------

CREATE TABLE audit_logs (
  id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id    UUID REFERENCES users(id),
  table_name VARCHAR(100) NOT NULL,
  record_id  UUID,
  action     VARCHAR(50) NOT NULL,
  old_values JSONB,
  new_values JSONB,
  ip_address INET,
  user_agent TEXT,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_audit_table_record ON audit_logs(table_name, record_id);
CREATE INDEX idx_audit_user         ON audit_logs(user_id);
CREATE INDEX idx_audit_created_at   ON audit_logs(created_at DESC);

CREATE OR REPLACE FUNCTION audit_trigger_fn()
RETURNS TRIGGER AS $$
DECLARE
  v_old JSONB := '{}';
  v_new JSONB := '{}';
BEGIN
  IF TG_OP = 'INSERT' THEN
    v_new := to_jsonb(NEW);
    INSERT INTO audit_logs (user_id, table_name, record_id, action, new_values)
    VALUES (
      NULLIF(current_setting('app.user_id', true), '')::UUID,
      TG_TABLE_NAME, NEW.id, 'INSERT', v_new
    );
    RETURN NEW;
  ELSIF TG_OP = 'UPDATE' THEN
    v_old := to_jsonb(OLD);
    v_new := to_jsonb(NEW);
    INSERT INTO audit_logs (user_id, table_name, record_id, action, old_values, new_values)
    VALUES (
      NULLIF(current_setting('app.user_id', true), '')::UUID,
      TG_TABLE_NAME, NEW.id, 'UPDATE', v_old, v_new
    );
    RETURN NEW;
  ELSIF TG_OP = 'DELETE' THEN
    v_old := to_jsonb(OLD);
    INSERT INTO audit_logs (user_id, table_name, record_id, action, old_values)
    VALUES (
      NULLIF(current_setting('app.user_id', true), '')::UUID,
      TG_TABLE_NAME, OLD.id, 'DELETE', v_old
    );
    RETURN OLD;
  END IF;
  RETURN NULL;
END;
$$ LANGUAGE plpgsql;

DO $$
DECLARE
  t TEXT;
  audit_tables TEXT[] := ARRAY[
    'users','staff','customers','delivery_riders','addresses',
    'products','inventory','purchase_orders','purchase_order_items',
    'stock_adjustments','orders','order_items','sales','sales_items',
    'payments','returns','refunds','deliveries',
    'gas_cylinder_orders','gas_cylinder_deliveries',
    'promo_codes','shifts'
  ];
BEGIN
  FOREACH t IN ARRAY audit_tables LOOP
    EXECUTE format(
      'CREATE TRIGGER %I AFTER INSERT OR UPDATE OR DELETE ON %I
       FOR EACH ROW EXECUTE FUNCTION audit_trigger_fn()',
      t || '_audit', t
    );
  END LOOP;
END $$;

-- --------------------------------------------------------------------------
-- 23. SYSTEM SETTINGS
-- --------------------------------------------------------------------------

CREATE TABLE system_settings (
  key         VARCHAR(100) PRIMARY KEY,
  value       TEXT NOT NULL,
  description TEXT,
  updated_by  UUID REFERENCES users(id),
  updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- --------------------------------------------------------------------------
-- 24. STORED FUNCTIONS
-- --------------------------------------------------------------------------

-- Generate unique receipt number
CREATE OR REPLACE FUNCTION generate_receipt_number()
RETURNS TEXT AS $$
BEGIN
  RETURN 'RCPT-' || TO_CHAR(NOW(), 'YYYYMMDD') || '-'
      || LPAD(FLOOR(RANDOM() * 999999)::TEXT, 6, '0');
END;
$$ LANGUAGE plpgsql;

-- Generate PO number
CREATE OR REPLACE FUNCTION generate_po_number()
RETURNS TEXT AS $$
BEGIN
  RETURN 'PO-' || TO_CHAR(NOW(), 'YYYYMM') || '-'
      || LPAD(FLOOR(RANDOM() * 99999)::TEXT, 5, '0');
END;
$$ LANGUAGE plpgsql;

-- Generate order number
CREATE OR REPLACE FUNCTION generate_order_number()
RETURNS TEXT AS $$
BEGIN
  RETURN 'ORD-' || TO_CHAR(NOW(), 'YYYYMMDD') || '-'
      || LPAD(FLOOR(RANDOM() * 999999)::TEXT, 6, '0');
END;
$$ LANGUAGE plpgsql;

-- Core inventory adjustment (thread-safe)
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

-- Process POS sale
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

-- Create e-commerce order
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

-- Assign delivery rider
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

-- Rider updates delivery status with GPS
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
    UPDATE delivery_riders SET total_deliveries = total_deliveries + 1 WHERE user_id = p_rider_id;
  ELSIF p_new_status = 'FAILED' THEN
    UPDATE orders SET status = 'FAILED' WHERE id = v_order_id;
  END IF;
END;
$$ LANGUAGE plpgsql;

-- Cancel order and release reserved stock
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
-- 25. TRIGGERS
-- --------------------------------------------------------------------------

-- Auto-deduct inventory on POS sale item insert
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

CREATE TRIGGER sales_items_deduct_stock_trg
AFTER INSERT ON sales_items
FOR EACH ROW EXECUTE FUNCTION trg_sales_items_deduct_stock();

-- Auto-increase inventory when PO items are received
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

CREATE TRIGGER po_item_received_trg
AFTER UPDATE OF received_qty ON purchase_order_items
FOR EACH ROW EXECUTE FUNCTION trg_po_item_received();

-- Auto-notify staff on low stock crossing reorder threshold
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

CREATE TRIGGER low_stock_notify_trg
AFTER UPDATE ON inventory
FOR EACH ROW EXECUTE FUNCTION trg_low_stock_notify();

-- --------------------------------------------------------------------------
-- 26. ANALYTICAL VIEWS
-- --------------------------------------------------------------------------

CREATE VIEW v_low_stock_alerts AS
SELECT p.id AS product_id, p.sku, p.name, p.product_type,
       c.name AS category, b.name AS brand,
       i.available_qty, i.reserved_qty, i.reorder_level,
       i.warehouse_location
FROM products p
JOIN inventory i  ON i.product_id = p.id
LEFT JOIN categories c ON c.id = p.category_id
LEFT JOIN brands b     ON b.id  = p.brand_id
WHERE p.is_active = TRUE AND i.available_qty <= i.reorder_level
ORDER BY (i.available_qty - i.reorder_level);

CREATE VIEW v_inventory_status AS
SELECT p.id, p.sku, p.name, p.product_type,
       c.name AS category, b.name AS brand,
       i.available_qty, i.reserved_qty, i.damaged_qty,
       i.reorder_level, i.max_qty, i.warehouse_location,
       (i.available_qty <= i.reorder_level) AS is_low_stock,
       (i.available_qty = 0) AS is_out_of_stock
FROM products p
JOIN inventory i ON i.product_id = p.id
LEFT JOIN categories c ON c.id = p.category_id
LEFT JOIN brands b     ON b.id  = p.brand_id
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
       COUNT(DISTINCT s.id)    AS total_sales,
       SUM(si.quantity)        AS total_units_sold,
       SUM(si.total_amount)    AS total_revenue
FROM sales_items si
JOIN products p    ON p.id = si.product_id
JOIN categories c  ON c.id = p.category_id
JOIN sales s       ON s.id = si.sale_id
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
       CONCAT(c.first_name, ' ', c.last_name)  AS customer_name,
       u_c.phone AS customer_phone,
       CONCAT(r.first_name, ' ', r.last_name)  AS rider_name,
       u_r.phone AS rider_phone,
       d.status AS delivery_status,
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
JOIN customers c ON c.user_id = gco.customer_id
JOIN users u     ON u.id = c.user_id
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
-- 27. ROW-LEVEL SECURITY
-- --------------------------------------------------------------------------

ALTER TABLE orders              ENABLE ROW LEVEL SECURITY;
ALTER TABLE sales               ENABLE ROW LEVEL SECURITY;
ALTER TABLE deliveries          ENABLE ROW LEVEL SECURITY;
ALTER TABLE gas_cylinder_orders ENABLE ROW LEVEL SECURITY;
ALTER TABLE notifications       ENABLE ROW LEVEL SECURITY;

CREATE POLICY customers_own_orders ON orders
  FOR SELECT TO app_customer
  USING (customer_id = NULLIF(current_setting('app.customer_id', true), '')::UUID);

CREATE POLICY customers_own_gas_orders ON gas_cylinder_orders
  FOR SELECT TO app_customer
  USING (customer_id = NULLIF(current_setting('app.customer_id', true), '')::UUID);

CREATE POLICY customers_own_notifications ON notifications
  FOR SELECT TO app_customer
  USING (user_id = NULLIF(current_setting('app.user_id', true), '')::UUID);

CREATE POLICY riders_own_deliveries ON deliveries
  FOR SELECT TO app_rider
  USING (rider_id = NULLIF(current_setting('app.user_id', true), '')::UUID);

CREATE POLICY cashiers_all_sales ON sales
  FOR SELECT TO app_cashier USING (TRUE);

CREATE POLICY managers_bypass_orders ON orders
  FOR ALL TO app_manager, app_super_admin USING (TRUE);

-- --------------------------------------------------------------------------
-- 28. DATABASE ROLES & PERMISSIONS
-- --------------------------------------------------------------------------

DO $$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'app_super_admin') THEN
    CREATE ROLE app_super_admin WITH LOGIN PASSWORD 'Ch@ngeMe!SuperAdmin2026';
  ELSE
    ALTER ROLE app_super_admin WITH LOGIN PASSWORD 'Ch@ngeMe!SuperAdmin2026';
  END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'app_manager')   THEN CREATE ROLE app_manager   NOLOGIN; END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'app_cashier')   THEN CREATE ROLE app_cashier   NOLOGIN; END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'app_inventory') THEN CREATE ROLE app_inventory NOLOGIN; END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'app_rider')     THEN CREATE ROLE app_rider     NOLOGIN; END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'app_customer')  THEN CREATE ROLE app_customer  NOLOGIN; END IF;
END $$;

GRANT CONNECT ON DATABASE shopdb TO app_super_admin, app_manager, app_cashier, app_inventory, app_rider, app_customer;
GRANT USAGE ON SCHEMA public TO app_super_admin, app_manager, app_cashier, app_inventory, app_rider, app_customer;

-- Super Admin
GRANT ALL PRIVILEGES ON ALL TABLES    IN SCHEMA public TO app_super_admin;
GRANT ALL PRIVILEGES ON ALL SEQUENCES IN SCHEMA public TO app_super_admin;

-- Manager
GRANT SELECT, INSERT, UPDATE, DELETE ON
  users, staff, customers, delivery_riders, addresses,
  categories, brands, suppliers, products, product_images, tags, product_tags,
  inventory, inventory_movements, stock_adjustments,
  purchase_orders, purchase_order_items,
  orders, order_items, order_status_history,
  sales, sales_items, payments,
  returns, return_items, refunds,
  deliveries, delivery_status_history,
  gas_cylinder_orders, gas_cylinder_order_items, gas_cylinder_deliveries,
  gas_delivery_status_history,
  promo_codes, promo_code_usage, shifts, wishlists, product_reviews,
  notifications, system_settings
TO app_manager;

-- Cashier
GRANT SELECT ON products, inventory, categories, brands, customers, addresses, promo_codes TO app_cashier;
GRANT SELECT, INSERT, UPDATE ON
  sales, sales_items, payments, returns, return_items, refunds,
  shifts, orders, order_items, notifications
TO app_cashier;

-- Inventory Officer
GRANT SELECT ON products, categories, brands, suppliers, orders TO app_inventory;
GRANT SELECT, INSERT, UPDATE ON
  inventory, inventory_movements, stock_adjustments,
  purchase_orders, purchase_order_items, product_images, tags, product_tags
TO app_inventory;

-- Delivery Rider
GRANT SELECT ON deliveries, orders, addresses, gas_cylinder_orders,
  gas_cylinder_deliveries, customers, users TO app_rider;
GRANT UPDATE ON deliveries, gas_cylinder_deliveries TO app_rider;
GRANT INSERT, SELECT ON delivery_status_history, gas_delivery_status_history, rider_gps_log TO app_rider;

-- Customer
GRANT SELECT ON products, categories, brands, product_images, product_reviews, product_tags, tags TO app_customer;
GRANT SELECT, INSERT, UPDATE ON
  carts, cart_items, orders, order_items, addresses, wishlists,
  product_reviews, notifications, promo_code_usage,
  gas_cylinder_orders, gas_cylinder_order_items
TO app_customer;

GRANT USAGE ON ALL SEQUENCES IN SCHEMA public
  TO app_super_admin, app_manager, app_cashier, app_inventory, app_rider, app_customer;

-- --------------------------------------------------------------------------
-- 29. SEED DATA
-- --------------------------------------------------------------------------

INSERT INTO users (id, email, phone, password_hash, role, status, email_verified) VALUES
  ('11111111-1111-4111-8111-111111111111', 'admin@shop.co.ke',     '+254700000001', crypt('Admin@2026!',    gen_salt('bf')), 'SUPER_ADMIN',      'ACTIVE', TRUE),
  ('22222222-2222-4222-8222-222222222222', 'manager@shop.co.ke',   '+254700000002', crypt('Manager@2026!', gen_salt('bf')), 'MANAGER',          'ACTIVE', TRUE),
  ('33333333-3333-4333-8333-333333333333', 'cashier@shop.co.ke',   '+254700000003', crypt('Cashier@2026!', gen_salt('bf')), 'CASHIER',          'ACTIVE', TRUE),
  ('44444444-4444-4444-8444-444444444444', 'inventory@shop.co.ke', '+254700000004', crypt('Inv@2026!',     gen_salt('bf')), 'INVENTORY_OFFICER','ACTIVE', TRUE),
  ('55555555-5555-4555-8555-555555555555', 'rider@shop.co.ke',     '+254700000005', crypt('Rider@2026!',   gen_salt('bf')), 'DELIVERY_RIDER',   'ACTIVE', TRUE),
  ('66666666-6666-4666-8666-666666666666', 'customer@shop.co.ke',  '+254700000006', crypt('Customer@2026!',gen_salt('bf')), 'CUSTOMER',         'ACTIVE', TRUE);

INSERT INTO staff (user_id, first_name, last_name, national_id, department, hire_date, manager_id) VALUES
  ('11111111-1111-4111-8111-111111111111', 'System', 'Admin',   '12345678', 'Administration', '2024-01-01', NULL),
  ('22222222-2222-4222-8222-222222222222', 'David',  'Kamau',   '23456789', 'Management',     '2024-01-15', '11111111-1111-4111-8111-111111111111'),
  ('33333333-3333-4333-8333-333333333333', 'Jane',   'Njeri',   '87654321', 'Sales',          '2024-02-10', '22222222-2222-4222-8222-222222222222'),
  ('44444444-4444-4444-8444-444444444444', 'Peter',  'Kariuki', '22113344', 'Inventory',      '2024-03-15', '22222222-2222-4222-8222-222222222222');

INSERT INTO customers (user_id, first_name, last_name, loyalty_points) VALUES
  ('66666666-6666-4666-8666-666666666666', 'Mary', 'Wanjiku', 150);

INSERT INTO delivery_riders (user_id, first_name, last_name, vehicle_type, license_number, status, rating) VALUES
  ('55555555-5555-4555-8555-555555555555', 'James', 'Mogaka', 'Motorbike', 'DL-12045', 'ACTIVE', 4.8);

INSERT INTO categories (id, name, slug, parent_category_id, description, sort_order, is_active) VALUES
  ('aaaa0001-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 'Electronics',     'electronics',     NULL, 'Consumer electronics and gadgets', 1, TRUE),
  ('aaaa0002-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 'Home Appliances', 'home-appliances', NULL, 'Household appliances',             2, TRUE),
  ('aaaa0003-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 'Gas Cylinders',   'gas-cylinders',   NULL, 'Gas cylinders and products',       3, TRUE),
  ('aaaa0004-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 'Mobile Phones',   'mobile-phones',   'aaaa0001-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 'Smartphones and feature phones', 1, TRUE),
  ('aaaa0005-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 'Audio',           'audio',           'aaaa0001-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 'Speakers, earphones, headsets',   2, TRUE),
  ('aaaa0006-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 'Laptops',         'laptops',         'aaaa0001-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 'Laptops and notebooks',           3, TRUE),
  ('aaaa0007-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 'Accessories',     'accessories',     'aaaa0001-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 'Cables, chargers, accessories',   4, TRUE);

INSERT INTO brands (id, name, slug, website, country, is_active) VALUES
  ('bbbb0001-bbbb-4bbb-8bbb-bbbbbbbbbbbb', 'Samsung',  'samsung',  'https://samsung.com', 'South Korea', TRUE),
  ('bbbb0002-bbbb-4bbb-8bbb-bbbbbbbbbbbb', 'Xiaomi',   'xiaomi',   'https://xiaomi.com',  'China',       TRUE),
  ('bbbb0003-bbbb-4bbb-8bbb-bbbbbbbbbbbb', 'LG',       'lg',       'https://lg.com',      'South Korea', TRUE),
  ('bbbb0004-bbbb-4bbb-8bbb-bbbbbbbbbbbb', 'Apple',    'apple',    'https://apple.com',   'USA',         TRUE),
  ('bbbb0005-bbbb-4bbb-8bbb-bbbbbbbbbbbb', 'HP',       'hp',       'https://hp.com',      'USA',         TRUE),
  ('bbbb0006-bbbb-4bbb-8bbb-bbbbbbbbbbbb', 'Total Gas','total-gas','https://total.co.ke', 'Kenya',       TRUE),
  ('bbbb0007-bbbb-4bbb-8bbb-bbbbbbbbbbbb', 'Oryx Gas', 'oryx-gas', 'https://oryx.co.ke',  'Kenya',       TRUE);

INSERT INTO suppliers (id, name, contact_name, phone, email, city, tax_number, payment_terms) VALUES
  ('cccc0001-cccc-4ccc-8ccc-cccccccccccc', 'Nairobi Tech Supplies',  'Ann Wairimu',    '+254700111111', 'sales@techsupplies.co.ke', 'Nairobi', 'P051234567A', 30),
  ('cccc0002-cccc-4ccc-8ccc-cccccccccccc', 'East Africa Gas Supply', 'Daniel Njoroge', '+254700222222', 'sales@easgas.co.ke',       'Mombasa', 'P059876543B', 14),
  ('cccc0003-cccc-4ccc-8ccc-cccccccccccc', 'AppleStar Distributors', 'Grace Mutua',    '+254700333333', 'grace@applestar.co.ke',    'Nairobi', 'P053344556C', 30);

INSERT INTO products (id, sku, barcode, name, slug, description, short_description, category_id, brand_id, supplier_id, product_type, unit_of_measure, cost_price, base_price, tax_rate, weight_kg, is_active, is_featured, created_by) VALUES
  ('prod0001-0000-4000-8000-000000000001', 'SAM-S24',    '8806094945850', 'Samsung Galaxy S24',     'samsung-galaxy-s24',     '6.2" Dynamic AMOLED flagship smartphone with AI features.',         'Samsung flagship phone', 'aaaa0004-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 'bbbb0001-bbbb-4bbb-8bbb-bbbbbbbbbbbb', 'cccc0001-cccc-4ccc-8ccc-cccccccccccc', 'ELECTRONICS', 'PCS', 58000, 79999, 16, 0.167, TRUE, TRUE,  '11111111-1111-4111-8111-111111111111'),
  ('prod0002-0000-4000-8000-000000000002', 'XIA-RED13',  '6934177777777', 'Xiaomi Redmi 13',        'xiaomi-redmi-13',        '6.79" IPS LCD budget smartphone with 5000mAh battery.',             'Budget Xiaomi phone',    'aaaa0004-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 'bbbb0002-bbbb-4bbb-8bbb-bbbbbbbbbbbb', 'cccc0001-cccc-4ccc-8ccc-cccccccccccc', 'ELECTRONICS', 'PCS', 14000, 21999, 16, 0.195, TRUE, FALSE, '11111111-1111-4111-8111-111111111111'),
  ('prod0003-0000-4000-8000-000000000003', 'LG-REF-320', '8806098765432', 'LG Refrigerator 320L',   'lg-refrigerator-320l',   'Double door frost-free refrigerator with inverter compressor.',      'LG 320L fridge',         'aaaa0002-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 'bbbb0003-bbbb-4bbb-8bbb-bbbbbbbbbbbb', 'cccc0001-cccc-4ccc-8ccc-cccccccccccc', 'APPLIANCE',   'PCS', 45000, 68000, 16, 38.0, TRUE, FALSE, '11111111-1111-4111-8111-111111111111'),
  ('prod0004-0000-4000-8000-000000000004', 'ORYX-13KG',  '1234567890001', 'Oryx Gas Cylinder 13kg', 'oryx-gas-cylinder-13kg', 'Standard 13kg LPG cooking gas cylinder. Safety certified.',          'Oryx 13kg gas',          'aaaa0003-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 'bbbb0007-bbbb-4bbb-8bbb-bbbbbbbbbbbb', 'cccc0002-cccc-4ccc-8ccc-cccccccccccc', 'GAS_CYLINDER','PCS',  2800,  4500,  0, 13.0, TRUE, FALSE, '11111111-1111-4111-8111-111111111111'),
  ('prod0005-0000-4000-8000-000000000005', 'ORYX-6KG',   '1234567890002', 'Oryx Gas Cylinder 6kg',  'oryx-gas-cylinder-6kg',  'Compact 6kg LPG gas cylinder, ideal for small households.',          'Oryx 6kg gas',           'aaaa0003-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 'bbbb0007-bbbb-4bbb-8bbb-bbbbbbbbbbbb', 'cccc0002-cccc-4ccc-8ccc-cccccccccccc', 'GAS_CYLINDER','PCS',  1400,  2200,  0,  6.0, TRUE, FALSE, '11111111-1111-4111-8111-111111111111'),
  ('prod0006-0000-4000-8000-000000000006', 'HP-ELI-840', '0889233456789', 'HP EliteBook 840 G10',   'hp-elitebook-840-g10',   '14" business laptop Intel Core i7, 16GB RAM, 512GB SSD.',            'HP EliteBook laptop',    'aaaa0006-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 'bbbb0005-bbbb-4bbb-8bbb-bbbbbbbbbbbb', 'cccc0001-cccc-4ccc-8ccc-cccccccccccc', 'ELECTRONICS', 'PCS', 75000,105000, 16,  1.37, TRUE, TRUE,  '11111111-1111-4111-8111-111111111111');

INSERT INTO inventory (product_id, available_qty, reserved_qty, reorder_level, max_qty, warehouse_location) VALUES
  ('prod0001-0000-4000-8000-000000000001', 12, 0, 3, 50, 'SHELF-A1'),
  ('prod0002-0000-4000-8000-000000000002', 20, 0, 5, 50, 'SHELF-A2'),
  ('prod0003-0000-4000-8000-000000000003',  8, 0, 2, 20, 'STORE-B1'),
  ('prod0004-0000-4000-8000-000000000004', 15, 0, 4, 30, 'GAS-STORE'),
  ('prod0005-0000-4000-8000-000000000005', 10, 0, 3, 25, 'GAS-STORE'),
  ('prod0006-0000-4000-8000-000000000006',  5, 0, 2, 20, 'SHELF-B2');

INSERT INTO addresses (id, user_id, address_type, label, line1, city, state, postal_code, latitude, longitude, is_default) VALUES
  ('addr0001-0000-4000-8000-000000000001', '66666666-6666-4666-8666-666666666666', 'HOME',     'Home',   'Kilimani Road 15',    'Nairobi', 'Nairobi County', '00100', -1.2960, 36.7890, TRUE),
  ('addr0002-0000-4000-8000-000000000002', '66666666-6666-4666-8666-666666666666', 'DELIVERY', 'Office', 'Westlands Avenue 22', 'Nairobi', 'Nairobi County', '00800', -1.2660, 36.8020, FALSE);

INSERT INTO promo_codes (id, code, description, discount_type, discount_value, min_order_amount, usage_limit, per_user_limit, starts_at, expires_at, is_active, created_by) VALUES
  ('promo001-0000-4000-8000-000000000001', 'WELCOME20', '20% off for new customers', 'PERCENTAGE', 20,  1000, 500, 1, NOW(), NOW() + INTERVAL '90 days', TRUE, '11111111-1111-4111-8111-111111111111'),
  ('promo002-0000-4000-8000-000000000002', 'SAVE500',   'Flat KES 500 discount',     'FIXED',       500, 5000, 200, 2, NOW(), NOW() + INTERVAL '30 days', TRUE, '11111111-1111-4111-8111-111111111111');

INSERT INTO shifts (id, cashier_id, opened_by, status, opening_float, opened_at) VALUES
  ('shift001-0000-4000-8000-000000000001', '33333333-3333-4333-8333-333333333333', '33333333-3333-4333-8333-333333333333', 'OPEN', 5000.00, NOW() - INTERVAL '2 hours');

INSERT INTO system_settings (key, value, description, updated_by) VALUES
  ('shop_name',           'VoltHub Electronics',         'Business name',               '11111111-1111-4111-8111-111111111111'),
  ('shop_phone',          '+254 700 000 000',            'Main contact number',         '11111111-1111-4111-8111-111111111111'),
  ('shop_email',          'hello@volthub.co.ke',         'Main contact email',          '11111111-1111-4111-8111-111111111111'),
  ('shop_address',        'Ngong Road, Nairobi, Kenya',  'Physical address',            '11111111-1111-4111-8111-111111111111'),
  ('default_tax_rate',    '16',                          'Default VAT rate (%)',        '11111111-1111-4111-8111-111111111111'),
  ('currency_code',       'KES',                         'Currency code',               '11111111-1111-4111-8111-111111111111'),
  ('currency_symbol',     'KES',                         'Currency symbol',             '11111111-1111-4111-8111-111111111111'),
  ('mpesa_paybill',       '522522',                      'M-Pesa Paybill number',       '11111111-1111-4111-8111-111111111111'),
  ('delivery_fee_base',   '200',                         'Base delivery fee (KES)',     '11111111-1111-4111-8111-111111111111'),
  ('gas_delivery_fee',    '150',                         'Gas cylinder delivery fee',   '11111111-1111-4111-8111-111111111111'),
  ('low_stock_threshold', '5',                           'Global low-stock alert level','11111111-1111-4111-8111-111111111111');

-- ==========================================================================
-- END OF shop_database_v2.sql
-- ==========================================================================
