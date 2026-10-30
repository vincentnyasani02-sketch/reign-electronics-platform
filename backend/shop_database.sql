-- ==========================================
-- shop_database.sql
-- PostgreSQL database for Electronics Shop
-- ==========================================

CREATE EXTENSION IF NOT EXISTS pgcrypto;
CREATE EXTENSION IF NOT EXISTS citext;

CREATE TYPE user_role AS ENUM (
  'SUPER_ADMIN', 'MANAGER', 'CASHIER', 'INVENTORY_OFFICER', 'DELIVERY_RIDER', 'CUSTOMER'
);

CREATE TYPE user_status AS ENUM (
  'ACTIVE', 'INACTIVE', 'PENDING_VERIFICATION', 'SUSPENDED'
);

CREATE TYPE product_type AS ENUM (
  'ELECTRONICS', 'APPLIANCE', 'ACCESSORY', 'GAS_CYLINDER'
);

CREATE TYPE order_status AS ENUM (
  'PENDING', 'CONFIRMED', 'PROCESSING', 'PACKED', 'OUT_FOR_DELIVERY', 'DELIVERED', 'CANCELLED', 'RETURNED', 'FAILED'
);

CREATE TYPE payment_method AS ENUM (
  'CASH', 'MPESA', 'CARD', 'BANK_TRANSFER', 'WALLET'
);

CREATE TYPE payment_status AS ENUM (
  'PENDING', 'PAID', 'PARTIAL', 'FAILED', 'REFUNDED'
);

CREATE TYPE movement_type AS ENUM (
  'PURCHASE', 'SALE', 'ADJUSTMENT', 'RETURN_IN', 'RETURN_OUT', 'RESERVATION', 'DAMAGE', 'TRANSFER'
);

CREATE TYPE delivery_status AS ENUM (
  'PENDING', 'ASSIGNED', 'PICKED_UP', 'IN_TRANSIT', 'DELIVERED', 'FAILED', 'CANCELLED'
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

CREATE TABLE users (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  email CITEXT NOT NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL,
  role user_role NOT NULL,
  status user_status NOT NULL DEFAULT 'ACTIVE',
  last_login_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE staff (
  user_id UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
  first_name VARCHAR(100) NOT NULL,
  last_name VARCHAR(100) NOT NULL,
  phone VARCHAR(30),
  national_id VARCHAR(50),
  hire_date DATE NOT NULL DEFAULT CURRENT_DATE,
  manager_id UUID REFERENCES staff(user_id),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE customers (
  user_id UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
  first_name VARCHAR(100) NOT NULL,
  last_name VARCHAR(100) NOT NULL,
  phone VARCHAR(30),
  status user_status NOT NULL DEFAULT 'ACTIVE',
  loyalty_points INTEGER NOT NULL DEFAULT 0 CHECK (loyalty_points >= 0),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE delivery_riders (
  user_id UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
  first_name VARCHAR(100) NOT NULL,
  last_name VARCHAR(100) NOT NULL,
  phone VARCHAR(30) NOT NULL,
  vehicle_type VARCHAR(50),
  license_number VARCHAR(80),
  status rider_status NOT NULL DEFAULT 'ACTIVE',
  rating NUMERIC(3,2) NOT NULL DEFAULT 0 CHECK (rating >= 0 AND rating <= 5),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE addresses (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  address_type VARCHAR(30) NOT NULL CHECK (address_type IN ('HOME','WORK','DELIVERY')),
  line1 VARCHAR(255) NOT NULL,
  line2 VARCHAR(255),
  city VARCHAR(100) NOT NULL,
  state VARCHAR(100),
  postal_code VARCHAR(30),
  country VARCHAR(100) NOT NULL DEFAULT 'Kenya',
  latitude NUMERIC(10,6),
  longitude NUMERIC(10,6),
  is_default BOOLEAN NOT NULL DEFAULT FALSE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE categories (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  name VARCHAR(150) NOT NULL UNIQUE,
  parent_category_id UUID REFERENCES categories(id),
  description TEXT,
  is_active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE brands (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  name VARCHAR(150) NOT NULL UNIQUE,
  website VARCHAR(255),
  is_active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE suppliers (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  name VARCHAR(200) NOT NULL,
  contact_name VARCHAR(150),
  phone VARCHAR(30),
  email VARCHAR(255),
  address TEXT,
  tax_number VARCHAR(100),
  is_active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE products (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  sku VARCHAR(100) NOT NULL UNIQUE,
  name VARCHAR(200) NOT NULL,
  description TEXT,
  category_id UUID NOT NULL REFERENCES categories(id),
  brand_id UUID REFERENCES brands(id),
  supplier_id UUID REFERENCES suppliers(id),
  product_type product_type NOT NULL,
  unit_of_measure VARCHAR(30) NOT NULL DEFAULT 'PCS',
  cost_price NUMERIC(12,2) NOT NULL CHECK (cost_price >= 0),
  base_price NUMERIC(12,2) NOT NULL CHECK (base_price > 0),
  weight_kg NUMERIC(10,3),
  cylinder_size_kg NUMERIC(8,2),
  is_active BOOLEAN NOT NULL DEFAULT TRUE,
  created_by UUID REFERENCES users(id),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE inventory (
  product_id UUID PRIMARY KEY REFERENCES products(id) ON DELETE CASCADE,
  available_qty INTEGER NOT NULL DEFAULT 0 CHECK (available_qty >= 0),
  reserved_qty INTEGER NOT NULL DEFAULT 0 CHECK (reserved_qty >= 0),
  reorder_level INTEGER NOT NULL DEFAULT 0 CHECK (reorder_level >= 0),
  max_qty INTEGER,
  last_counted_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE purchase_orders (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  supplier_id UUID NOT NULL REFERENCES suppliers(id),
  status purchase_order_status NOT NULL DEFAULT 'DRAFT',
  expected_delivery_date TIMESTAMPTZ,
  ordered_by UUID REFERENCES users(id),
  notes TEXT,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE purchase_order_items (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  purchase_order_id UUID NOT NULL REFERENCES purchase_orders(id) ON DELETE CASCADE,
  product_id UUID NOT NULL REFERENCES products(id),
  ordered_qty INTEGER NOT NULL CHECK (ordered_qty > 0),
  received_qty INTEGER NOT NULL DEFAULT 0 CHECK (received_qty >= 0),
  unit_cost NUMERIC(12,2) NOT NULL CHECK (unit_cost >= 0),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE inventory_movements (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  product_id UUID NOT NULL REFERENCES products(id),
  movement_type movement_type NOT NULL,
  quantity_delta INTEGER NOT NULL,
  reference_table VARCHAR(100),
  reference_id UUID,
  notes TEXT,
  performed_by UUID REFERENCES users(id),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE stock_adjustments (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  product_id UUID NOT NULL REFERENCES products(id),
  adjustment_type VARCHAR(20) NOT NULL CHECK (adjustment_type IN ('INCREASE','DECREASE')),
  quantity INTEGER NOT NULL CHECK (quantity > 0),
  reason TEXT NOT NULL,
  approved_by UUID REFERENCES users(id),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE carts (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  customer_id UUID NOT NULL UNIQUE REFERENCES customers(user_id) ON DELETE CASCADE,
  cart_status cart_status NOT NULL DEFAULT 'ACTIVE',
  discount_amount NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (discount_amount >= 0),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE cart_items (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  cart_id UUID NOT NULL REFERENCES carts(id) ON DELETE CASCADE,
  product_id UUID NOT NULL REFERENCES products(id),
  quantity INTEGER NOT NULL CHECK (quantity > 0),
  unit_price NUMERIC(12,2) NOT NULL CHECK (unit_price >= 0),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE orders (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  customer_id UUID NOT NULL REFERENCES customers(user_id),
  shipping_address_id UUID NOT NULL REFERENCES addresses(id),
  status order_status NOT NULL DEFAULT 'PENDING',
  subtotal NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (subtotal >= 0),
  tax_amount NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (tax_amount >= 0),
  shipping_fee NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (shipping_fee >= 0),
  discount_amount NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (discount_amount >= 0),
  total_amount NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (total_amount >= 0),
  notes TEXT,
  created_by UUID REFERENCES users(id),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE order_items (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  order_id UUID NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
  product_id UUID NOT NULL REFERENCES products(id),
  quantity INTEGER NOT NULL CHECK (quantity > 0),
  unit_price NUMERIC(12,2) NOT NULL CHECK (unit_price >= 0),
  tax_amount NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (tax_amount >= 0),
  discount_amount NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (discount_amount >= 0),
  total_amount NUMERIC(12,2) NOT NULL CHECK (total_amount >= 0),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE sales (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  staff_id UUID NOT NULL REFERENCES staff(user_id),
  customer_id UUID REFERENCES customers(user_id),
  receipt_number VARCHAR(80) NOT NULL UNIQUE,
  sale_type VARCHAR(20) NOT NULL DEFAULT 'POS' CHECK (sale_type IN ('POS','ONLINE','HYBRID')),
  status order_status NOT NULL DEFAULT 'PENDING',
  subtotal NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (subtotal >= 0),
  tax_amount NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (tax_amount >= 0),
  discount_amount NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (discount_amount >= 0),
  total_amount NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (total_amount >= 0),
  payment_method payment_method NOT NULL,
  payment_status payment_status NOT NULL DEFAULT 'PENDING',
  cash_received NUMERIC(12,2) DEFAULT 0 CHECK (cash_received >= 0),
  change_amount NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (change_amount >= 0),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE sales_items (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  sale_id UUID NOT NULL REFERENCES sales(id) ON DELETE CASCADE,
  product_id UUID NOT NULL REFERENCES products(id),
  quantity INTEGER NOT NULL CHECK (quantity > 0),
  unit_price NUMERIC(12,2) NOT NULL CHECK (unit_price >= 0),
  tax_amount NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (tax_amount >= 0),
  discount_amount NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (discount_amount >= 0),
  total_amount NUMERIC(12,2) NOT NULL CHECK (total_amount >= 0),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE payments (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  sale_id UUID REFERENCES sales(id),
  order_id UUID REFERENCES orders(id),
  customer_id UUID REFERENCES customers(user_id),
  payment_method payment_method NOT NULL,
  amount NUMERIC(12,2) NOT NULL CHECK (amount > 0),
  provider_reference VARCHAR(255),
  status payment_status NOT NULL DEFAULT 'PENDING',
  provider_response JSONB,
  paid_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  CHECK (
    (sale_id IS NOT NULL AND order_id IS NULL) OR
    (sale_id IS NULL AND order_id IS NOT NULL) OR
    (sale_id IS NULL AND order_id IS NULL)
  )
);

CREATE TABLE returns (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  sale_id UUID REFERENCES sales(id),
  order_id UUID REFERENCES orders(id),
  customer_id UUID NOT NULL REFERENCES customers(user_id),
  reason TEXT NOT NULL,
  status return_status NOT NULL DEFAULT 'REQUESTED',
  return_amount NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (return_amount >= 0),
  created_by UUID REFERENCES users(id),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE refunds (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  return_id UUID NOT NULL REFERENCES returns(id) ON DELETE CASCADE,
  payment_method payment_method NOT NULL,
  amount NUMERIC(12,2) NOT NULL CHECK (amount > 0),
  status payment_status NOT NULL DEFAULT 'PENDING',
  processed_by UUID REFERENCES staff(user_id),
  processed_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE deliveries (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  order_id UUID NOT NULL REFERENCES orders(id),
  rider_id UUID REFERENCES delivery_riders(user_id),
  pickup_address_id UUID REFERENCES addresses(id),
  delivery_address_id UUID NOT NULL REFERENCES addresses(id),
  scheduled_at TIMESTAMPTZ,
  actual_delivery_at TIMESTAMPTZ,
  status delivery_status NOT NULL DEFAULT 'PENDING',
  latitude NUMERIC(10,6),
  longitude NUMERIC(10,6),
  estimated_distance_km NUMERIC(8,2) DEFAULT 0,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE delivery_status_history (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  delivery_id UUID NOT NULL REFERENCES deliveries(id) ON DELETE CASCADE,
  status delivery_status NOT NULL,
  notes TEXT,
  updated_by UUID REFERENCES users(id),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE audit_logs (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id UUID REFERENCES users(id),
  table_name VARCHAR(100) NOT NULL,
  record_id UUID,
  action VARCHAR(50) NOT NULL,
  old_values JSONB,
  new_values JSONB,
  ip_address INET,
  user_agent TEXT,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE OR REPLACE FUNCTION set_updated_at()
RETURNS TRIGGER AS $$
BEGIN
  NEW.updated_at = NOW();
  RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DO $$
DECLARE r RECORD;
BEGIN
  FOR r IN
    SELECT DISTINCT c.table_name
    FROM information_schema.columns c
    WHERE c.table_schema = 'public' AND c.column_name = 'updated_at'
  LOOP
    EXECUTE format(
      'CREATE TRIGGER %I_updated_at BEFORE UPDATE ON %I FOR EACH ROW EXECUTE FUNCTION set_updated_at()',
      r.table_name || '_updated_at',
      r.table_name
    );
  END LOOP;
END $$;

CREATE OR REPLACE FUNCTION audit_trigger_fn()
RETURNS TRIGGER AS $$
DECLARE
  v_old JSONB := '{}';
  v_new JSONB := '{}';
BEGIN
  IF TG_OP = 'INSERT' THEN
    v_new := to_jsonb(NEW);
    INSERT INTO audit_logs (user_id, table_name, record_id, action, new_values)
    VALUES (NULLIF(current_setting('app.user_id', true), '')::UUID, TG_TABLE_NAME, NEW.id, 'INSERT', v_new);
    RETURN NEW;
  ELSIF TG_OP = 'UPDATE' THEN
    v_old := to_jsonb(OLD);
    v_new := to_jsonb(NEW);
    INSERT INTO audit_logs (user_id, table_name, record_id, action, old_values, new_values)
    VALUES (NULLIF(current_setting('app.user_id', true), '')::UUID, TG_TABLE_NAME, NEW.id, 'UPDATE', v_old, v_new);
    RETURN NEW;
  ELSIF TG_OP = 'DELETE' THEN
    v_old := to_jsonb(OLD);
    INSERT INTO audit_logs (user_id, table_name, record_id, action, old_values)
    VALUES (NULLIF(current_setting('app.user_id', true), '')::UUID, TG_TABLE_NAME, OLD.id, 'DELETE', v_old);
    RETURN OLD;
  END IF;
  RETURN NULL;
END;
$$ LANGUAGE plpgsql;

DO $$
DECLARE r RECORD;
BEGIN
  FOR r IN
    SELECT DISTINCT c.table_name
    FROM information_schema.columns c
    WHERE c.table_schema = 'public' AND c.column_name = 'id' AND c.table_name <> 'audit_logs'
  LOOP
    EXECUTE format(
      'CREATE TRIGGER %I_audit_trigger AFTER INSERT OR UPDATE OR DELETE ON %I FOR EACH ROW EXECUTE FUNCTION audit_trigger_fn()',
      r.table_name || '_audit_trigger',
      r.table_name
    );
  END LOOP;
END $$;

CREATE OR REPLACE FUNCTION generate_receipt_number()
RETURNS TEXT AS $$
BEGIN
  RETURN 'RCPT-' || TO_CHAR(NOW(), 'YYYYMMDDHH24MISS') || '-' || FLOOR(RANDOM() * 100000)::INT;
END;
$$ LANGUAGE plpgsql;

CREATE OR REPLACE FUNCTION adjust_inventory(
  p_product_id UUID,
  p_available_delta INTEGER,
  p_reserved_delta INTEGER,
  p_movement_type movement_type,
  p_reference_table VARCHAR(100),
  p_reference_id UUID,
  p_performed_by UUID
)
RETURNS VOID AS $$
BEGIN
  INSERT INTO inventory (product_id, available_qty, reserved_qty, reorder_level, created_at, updated_at)
  VALUES (p_product_id, GREATEST(p_available_delta, 0), GREATEST(p_reserved_delta, 0), 0, NOW(), NOW())
  ON CONFLICT (product_id) DO NOTHING;

  UPDATE inventory
  SET available_qty = available_qty + p_available_delta,
      reserved_qty = reserved_qty + p_reserved_delta,
      updated_at = NOW()
  WHERE product_id = p_product_id;

  INSERT INTO inventory_movements (
    product_id, movement_type, quantity_delta, reference_table, reference_id, notes, performed_by
  ) VALUES (
    p_product_id,
    p_movement_type,
    p_available_delta + p_reserved_delta,
    p_reference_table,
    p_reference_id,
    'System inventory adjustment',
    p_performed_by
  );
END;
$$ LANGUAGE plpgsql;

CREATE OR REPLACE FUNCTION create_order(
  p_customer_id UUID,
  p_shipping_address_id UUID,
  p_items JSONB,
  p_created_by UUID
)
RETURNS UUID AS $$
DECLARE
  v_order_id UUID;
  v_item JSONB;
  v_product_id UUID;
  v_qty INTEGER;
  v_unit_price NUMERIC(12,2);
  v_tax NUMERIC(12,2);
  v_discount NUMERIC(12,2);
  v_total NUMERIC(12,2);
  v_subtotal NUMERIC(12,2) := 0;
  v_tax_total NUMERIC(12,2) := 0;
  v_total_amt NUMERIC(12,2) := 0;
BEGIN
  INSERT INTO orders (customer_id, shipping_address_id, status, subtotal, tax_amount, shipping_fee, discount_amount, total_amount, created_by)
  VALUES (p_customer_id, p_shipping_address_id, 'PENDING', 0, 0, 0, 0, 0, p_created_by)
  RETURNING id INTO v_order_id;

  FOR v_item IN SELECT * FROM jsonb_array_elements(p_items)
  LOOP
    v_product_id := (v_item->>'product_id')::UUID;
    v_qty := (v_item->>'quantity')::INTEGER;
    v_unit_price := COALESCE((v_item->>'unit_price')::NUMERIC(12,2), 0);
    v_tax := COALESCE((v_item->>'tax_amount')::NUMERIC(12,2), 0);
    v_discount := COALESCE((v_item->>'discount_amount')::NUMERIC(12,2), 0);
    v_total := COALESCE((v_item->>'total_amount')::NUMERIC(12,2), v_qty * v_unit_price);

    INSERT INTO order_items (order_id, product_id, quantity, unit_price, tax_amount, discount_amount, total_amount)
    VALUES (v_order_id, v_product_id, v_qty, v_unit_price, v_tax, v_discount, v_total);

    PERFORM adjust_inventory(v_product_id, 0, v_qty, 'RESERVATION', 'orders', v_order_id, p_created_by);

    v_subtotal := v_subtotal + (v_qty * v_unit_price);
    v_tax_total := v_tax_total + v_tax;
    v_total_amt := v_total_amt + v_total;
  END LOOP;

  UPDATE orders
  SET subtotal = v_subtotal,
      tax_amount = v_tax_total,
      total_amount = v_total_amt
  WHERE id = v_order_id;

  RETURN v_order_id;
END;
$$ LANGUAGE plpgsql;

CREATE OR REPLACE FUNCTION process_sale(
  p_staff_id UUID,
  p_customer_id UUID,
  p_items JSONB,
  p_payment_method payment_method,
  p_cash_received NUMERIC(12,2) DEFAULT 0
)
RETURNS UUID AS $$
DECLARE
  v_sale_id UUID;
  v_item JSONB;
  v_product_id UUID;
  v_qty INTEGER;
  v_unit_price NUMERIC(12,2);
  v_tax NUMERIC(12,2);
  v_discount NUMERIC(12,2);
  v_total NUMERIC(12,2);
  v_subtotal NUMERIC(12,2) := 0;
  v_tax_total NUMERIC(12,2) := 0;
  v_discount_total NUMERIC(12,2) := 0;
  v_total_amt NUMERIC(12,2) := 0;
  v_change NUMERIC(12,2) := 0;
BEGIN
  INSERT INTO sales (staff_id, customer_id, receipt_number, sale_type, status, subtotal, tax_amount, discount_amount, total_amount, payment_method, payment_status, cash_received, change_amount)
  VALUES (p_staff_id, p_customer_id, generate_receipt_number(), 'POS', 'PENDING', 0, 0, 0, 0, p_payment_method, 'PENDING', p_cash_received, 0)
  RETURNING id INTO v_sale_id;

  FOR v_item IN SELECT * FROM jsonb_array_elements(p_items)
  LOOP
    v_product_id := (v_item->>'product_id')::UUID;
    v_qty := (v_item->>'quantity')::INTEGER;
    v_unit_price := COALESCE((v_item->>'unit_price')::NUMERIC(12,2), 0);
    v_tax := COALESCE((v_item->>'tax_amount')::NUMERIC(12,2), 0);
    v_discount := COALESCE((v_item->>'discount_amount')::NUMERIC(12,2), 0);
    v_total := COALESCE((v_item->>'total_amount')::NUMERIC(12,2), v_qty * v_unit_price);

    INSERT INTO sales_items (sale_id, product_id, quantity, unit_price, tax_amount, discount_amount, total_amount)
    VALUES (v_sale_id, v_product_id, v_qty, v_unit_price, v_tax, v_discount, v_total);

    PERFORM adjust_inventory(v_product_id, -v_qty, 0, 'SALE', 'sales', v_sale_id, p_staff_id);

    v_subtotal := v_subtotal + (v_qty * v_unit_price);
    v_tax_total := v_tax_total + v_tax;
    v_discount_total := v_discount_total + v_discount;
    v_total_amt := v_total_amt + v_total;
  END LOOP;

  IF p_payment_method = 'CASH' THEN
    v_change := GREATEST(p_cash_received - v_total_amt, 0);
  END IF;

  UPDATE sales
  SET subtotal = v_subtotal,
      tax_amount = v_tax_total,
      discount_amount = v_discount_total,
      total_amount = v_total_amt,
      payment_status = 'PAID',
      change_amount = v_change,
      status = 'DELIVERED'
  WHERE id = v_sale_id;

  INSERT INTO payments (sale_id, customer_id, payment_method, amount, status, paid_at)
  VALUES (v_sale_id, p_customer_id, p_payment_method, v_total_amt, 'PAID', NOW());

  RETURN v_sale_id;
END;
$$ LANGUAGE plpgsql;

CREATE OR REPLACE FUNCTION update_inventory(
  p_product_id UUID,
  p_delta INTEGER,
  p_reason TEXT,
  p_reference_table VARCHAR(100),
  p_reference_id UUID,
  p_user_id UUID
)
RETURNS VOID AS $$
BEGIN
  UPDATE inventory
  SET available_qty = available_qty + p_delta,
      updated_at = NOW()
  WHERE product_id = p_product_id;

  INSERT INTO inventory_movements (
    product_id, movement_type, quantity_delta, reference_table, reference_id, notes, performed_by
  ) VALUES (
    p_product_id,
    CASE WHEN p_delta > 0 THEN 'PURCHASE' ELSE 'ADJUSTMENT' END,
    p_delta,
    p_reference_table,
    p_reference_id,
    p_reason,
    p_user_id
  );
END;
$$ LANGUAGE plpgsql;

CREATE OR REPLACE FUNCTION assign_delivery(
  p_order_id UUID,
  p_rider_id UUID,
  p_delivery_address_id UUID,
  p_scheduled_at TIMESTAMPTZ,
  p_assigned_by UUID
)
RETURNS UUID AS $$
DECLARE v_delivery_id UUID;
BEGIN
  INSERT INTO deliveries (order_id, rider_id, delivery_address_id, scheduled_at, status, estimated_distance_km)
  VALUES (p_order_id, p_rider_id, p_delivery_address_id, p_scheduled_at, 'ASSIGNED', 0)
  RETURNING id INTO v_delivery_id;

  INSERT INTO delivery_status_history (delivery_id, status, notes, updated_by)
  VALUES (v_delivery_id, 'ASSIGNED', 'Delivery assigned to rider', p_assigned_by);

  UPDATE orders SET status = 'OUT_FOR_DELIVERY' WHERE id = p_order_id;

  RETURN v_delivery_id;
END;
$$ LANGUAGE plpgsql;

CREATE OR REPLACE FUNCTION trg_sales_items_stock_update()
RETURNS TRIGGER AS $$
BEGIN
  UPDATE inventory
  SET available_qty = available_qty - NEW.quantity,
      updated_at = NOW()
  WHERE product_id = NEW.product_id;

  INSERT INTO inventory_movements (
    product_id, movement_type, quantity_delta, reference_table, reference_id, notes, performed_by
  ) VALUES (
    NEW.product_id,
    'SALE',
    -NEW.quantity,
    'sales_items',
    NEW.id,
    'Stock reduced after POS sale',
    (SELECT staff_id FROM sales WHERE id = NEW.sale_id)
  );

  RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER sales_items_stock_after_insert
AFTER INSERT ON sales_items
FOR EACH ROW
EXECUTE FUNCTION trg_sales_items_stock_update();

CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_users_role ON users(role);
CREATE INDEX idx_users_status ON users(status);
CREATE INDEX idx_staff_manager_id ON staff(manager_id);
CREATE INDEX idx_customers_phone ON customers(phone);
CREATE INDEX idx_addresses_user_id ON addresses(user_id);
CREATE INDEX idx_categories_parent ON categories(parent_category_id);
CREATE INDEX idx_products_category ON products(category_id);
CREATE INDEX idx_products_brand ON products(brand_id);
CREATE INDEX idx_products_supplier ON products(supplier_id);
CREATE INDEX idx_products_type ON products(product_type);
CREATE INDEX idx_inventory_reorder ON inventory(reorder_level);
CREATE INDEX idx_orders_customer ON orders(customer_id);
CREATE INDEX idx_orders_status ON orders(status);
CREATE INDEX idx_sales_staff ON sales(staff_id);
CREATE INDEX idx_sales_customer ON sales(customer_id);
CREATE INDEX idx_sales_created_at ON sales(created_at);
CREATE INDEX idx_deliveries_order ON deliveries(order_id);
CREATE INDEX idx_deliveries_rider ON deliveries(rider_id);
CREATE INDEX idx_deliveries_status ON deliveries(status);
CREATE INDEX idx_audit_logs_table_record ON audit_logs(table_name, record_id);
CREATE INDEX idx_audit_logs_created_at ON audit_logs(created_at);

INSERT INTO users (id, email, password_hash, role, status)
VALUES
  ('11111111-1111-4111-8111-111111111111', 'admin@shop.com', 'hash_admin', 'SUPER_ADMIN', 'ACTIVE'),
  ('22222222-2222-4222-8222-222222222222', 'manager@shop.com', 'hash_manager', 'MANAGER', 'ACTIVE'),
  ('33333333-3333-4333-8333-333333333333', 'cashier@shop.com', 'hash_cashier', 'CASHIER', 'ACTIVE'),
  ('44444444-4444-4444-8444-444444444444', 'inventory@shop.com', 'hash_inventory', 'INVENTORY_OFFICER', 'ACTIVE'),
  ('55555555-5555-4555-8555-555555555555', 'rider@shop.com', 'hash_rider', 'DELIVERY_RIDER', 'ACTIVE'),
  ('66666666-6666-4666-8666-666666666666', 'customer1@shop.com', 'hash_customer', 'CUSTOMER', 'ACTIVE');

INSERT INTO staff (user_id, first_name, last_name, phone, national_id, hire_date, manager_id)
VALUES
  ('11111111-1111-4111-8111-111111111111', 'System', 'Admin', '+254700000001', '12345678', '2024-01-01', NULL),
  ('33333333-3333-4333-8333-333333333333', 'Jane', 'Njeri', '+254700000003', '87654321', '2024-02-10', '11111111-1111-4111-8111-111111111111'),
  ('44444444-4444-4444-8444-444444444444', 'Peter', 'Kariuki', '+254700000004', '22113344', '2024-03-15', '11111111-1111-4111-8111-111111111111');

INSERT INTO customers (user_id, first_name, last_name, phone, status, loyalty_points)
VALUES
  ('66666666-6666-4666-8666-666666666666', 'Mary', 'Wanjiku', '+254700000006', 'ACTIVE', 150);

INSERT INTO delivery_riders (user_id, first_name, last_name, phone, vehicle_type, license_number, status, rating)
VALUES
  ('55555555-5555-4555-8555-555555555555', 'James', 'Mogaka', '+254700000005', 'Motorbike', 'DL-12045', 'ACTIVE', 4.8);

INSERT INTO categories (id, name, parent_category_id, description, is_active)
VALUES
  ('aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 'Electronics', NULL, 'Consumer electronics', TRUE),
  ('bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb', 'Home Appliances', NULL, 'Household appliances', TRUE),
  ('cccccccc-cccc-4ccc-8ccc-cccccccccccc', 'Gas Cylinders', NULL, 'Gas products and cylinders', TRUE),
  ('dddddddd-dddd-4ddd-8ddd-dddddddddddd', 'Mobile Phones', 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 'Phones and accessories', TRUE);

INSERT INTO brands (id, name, website, is_active)
VALUES
  ('11111111-1111-4111-8111-111111111111', 'Samsung', 'https://samsung.com', TRUE),
  ('22222222-2222-4222-8222-222222222222', 'Xiaomi', 'https://xiaomi.com', TRUE),
  ('33333333-3333-4333-8333-333333333333', 'LG', 'https://lg.com', TRUE),
  ('44444444-4444-4444-8444-444444444444', 'Total Gas', 'https://example.com', TRUE);

INSERT INTO suppliers (id, name, contact_name, phone, email, address, tax_number)
VALUES
  ('aaa11111-1111-4111-8111-111111111111', 'Nairobi Tech Supplies', 'Ann Wairimu', '+254700111111', 'sales@techsupplies.co.ke', 'Nairobi', 'TAX-001'),
  ('bbb22222-2222-4222-8222-222222222222', 'East Africa Gas Supply', 'Daniel Njoroge', '+254700222222', 'sales@gas.co.ke', 'Mombasa', 'TAX-002');

INSERT INTO products (id, sku, name, description, category_id, brand_id, supplier_id, product_type, unit_of_measure, cost_price, base_price, weight_kg, cylinder_size_kg, is_active, created_by)
VALUES
  ('aaaaaaaa-0000-4000-8000-000000000001', 'SAM-S23', 'Samsung S23', 'Flagship smartphone', 'dddddddd-dddd-4ddd-8ddd-dddddddddddd', '11111111-1111-4111-8111-111111111111', 'aaa11111-1111-4111-8111-111111111111', 'ELECTRONICS', 'PCS', 42000, 60000, 0.2, NULL, TRUE, '11111111-1111-4111-8111-111111111111'),
  ('aaaaaaaa-0000-4000-8000-000000000002', 'XIA-REDMI12', 'Xiaomi Redmi 12', 'Budget smartphone', 'dddddddd-dddd-4ddd-8ddd-dddddddddddd', '22222222-2222-4222-8222-222222222222', 'aaa11111-1111-4111-8111-111111111111', 'ELECTRONICS', 'PCS', 18000, 26000, 0.19, NULL, TRUE, '11111111-1111-4111-8111-111111111111'),
  ('aaaaaaaa-0000-4000-8000-000000000003', 'LG-FRIDGE-320', 'LG Refrigerator 320L', 'Home appliance', 'bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb', '33333333-3333-4333-8333-333333333333', 'aaa11111-1111-4111-8111-111111111111', 'APPLIANCE', 'PCS', 45000, 68000, 38, NULL, TRUE, '11111111-1111-4111-8111-111111111111'),
  ('aaaaaaaa-0000-4000-8000-000000000004', 'ORYX-13KG', 'Oryx Gas Cylinder 13kg', 'Cooking gas cylinder', 'cccccccc-cccc-4ccc-8ccc-cccccccccccc', '44444444-4444-4444-8444-444444444444', 'bbb22222-2222-4222-8222-222222222222', 'GAS_CYLINDER', 'PCS', 2800, 4200, 13, 13, TRUE, '11111111-1111-4111-8111-111111111111');

INSERT INTO inventory (product_id, available_qty, reserved_qty, reorder_level, max_qty)
VALUES
  ('aaaaaaaa-0000-4000-8000-000000000001', 12, 0, 3, 50),
  ('aaaaaaaa-0000-4000-8000-000000000002', 20, 0, 5, 50),
  ('aaaaaaaa-0000-4000-8000-000000000003', 8, 0, 2, 20),
  ('aaaaaaaa-0000-4000-8000-000000000004', 15, 0, 4, 30);

INSERT INTO addresses (id, user_id, address_type, line1, city, state, postal_code, country, latitude, longitude, is_default)
VALUES
  ('90000000-0000-4000-8000-000000000001', '66666666-6666-4666-8666-666666666666', 'HOME', 'Kilimani Road 15', 'Nairobi', 'Nairobi', '00100', 'Kenya', -1.2960, 36.7890, TRUE),
  ('90000000-0000-4000-8000-000000000002', '66666666-6666-4666-8666-666666666666', 'DELIVERY', 'Westlands Avenue 22', 'Nairobi', 'Nairobi', '00100', 'Kenya', -1.2660, 36.8020, FALSE);

INSERT INTO carts (id, customer_id, cart_status, discount_amount)
VALUES
  ('70000000-0000-4000-8000-000000000001', '66666666-6666-4666-8666-666666666666', 'ACTIVE', 0);

INSERT INTO cart_items (id, cart_id, product_id, quantity, unit_price)
VALUES
  ('80000000-0000-4000-8000-000000000001', '70000000-0000-4000-8000-000000000001', 'aaaaaaaa-0000-4000-8000-000000000001', 1, 60000),
  ('80000000-0000-4000-8000-000000000002', '70000000-0000-4000-8000-000000000001', 'aaaaaaaa-0000-4000-8000-000000000004', 2, 2600);

INSERT INTO orders (id, customer_id, shipping_address_id, status, subtotal, tax_amount, shipping_fee, discount_amount, total_amount, created_by)
VALUES
  ('0a000000-0000-4000-8000-000000000001', '66666666-6666-4666-8666-666666666666', '90000000-0000-4000-8000-000000000002', 'CONFIRMED', 60000, 0, 300, 0, 60300, '11111111-1111-4111-8111-111111111111');

INSERT INTO order_items (id, order_id, product_id, quantity, unit_price, tax_amount, discount_amount, total_amount)
VALUES
  ('1a000000-0000-4000-8000-000000000001', '0a000000-0000-4000-8000-000000000001', 'aaaaaaaa-0000-4000-8000-000000000001', 1, 60000, 0, 0, 60000);

INSERT INTO sales (id, staff_id, customer_id, receipt_number, sale_type, status, subtotal, tax_amount, discount_amount, total_amount, payment_method, payment_status, cash_received, change_amount)
VALUES
  ('2a000000-0000-4000-8000-000000000001', '33333333-3333-4333-8333-333333333333', '66666666-6666-4666-8666-666666666666', 'RCPT-20260927-1001', 'POS', 'DELIVERED', 2600, 0, 0, 2600, 'CASH', 'PAID', 3000, 400);

INSERT INTO sales_items (id, sale_id, product_id, quantity, unit_price, tax_amount, discount_amount, total_amount)
VALUES
  ('3a000000-0000-4000-8000-000000000001', '2a000000-0000-4000-8000-000000000001', 'aaaaaaaa-0000-4000-8000-000000000004', 1, 2600, 0, 0, 2600);

INSERT INTO deliveries (id, order_id, rider_id, pickup_address_id, delivery_address_id, scheduled_at, status, latitude, longitude, estimated_distance_km)
VALUES
  ('4a000000-0000-4000-8000-000000000001', '0a000000-0000-4000-8000-000000000001', '55555555-5555-4555-8555-555555555555', '90000000-0000-4000-8000-000000000001', '90000000-0000-4000-8000-000000000002', NOW() + INTERVAL '1 day', 'ASSIGNED', -1.2960, 36.7890, 12.5);

INSERT INTO delivery_status_history (id, delivery_id, status, notes, updated_by)
VALUES
  ('5a000000-0000-4000-8000-000000000001', '4a000000-0000-4000-8000-000000000001', 'ASSIGNED', 'Delivery assigned to rider', '11111111-1111-4111-8111-111111111111');

INSERT INTO stock_adjustments (id, product_id, adjustment_type, quantity, reason, approved_by)
VALUES
  ('6a000000-0000-4000-8000-000000000001', 'aaaaaaaa-0000-4000-8000-000000000004', 'DECREASE', 2, 'Inventory correction', '11111111-1111-4111-8111-111111111111');

CREATE VIEW v_low_stock_alerts AS
SELECT p.id AS product_id, p.sku, p.name, i.available_qty, i.reorder_level
FROM products p JOIN inventory i ON i.product_id = p.id
WHERE p.is_active = TRUE AND i.available_qty <= i.reorder_level;

CREATE VIEW v_daily_sales_summary AS
SELECT DATE(created_at) AS sales_date, COUNT(*) AS total_transactions, SUM(total_amount) AS total_revenue, SUM(tax_amount) AS total_tax
FROM sales
GROUP BY DATE(created_at)
ORDER BY sales_date DESC;

CREATE VIEW v_monthly_sales_summary AS
SELECT TO_CHAR(created_at, 'YYYY-MM') AS sales_month, COUNT(*) AS total_transactions, SUM(total_amount) AS total_revenue
FROM sales
GROUP BY TO_CHAR(created_at, 'YYYY-MM')
ORDER BY sales_month DESC;

CREATE VIEW v_inventory_status AS
SELECT p.id, p.sku, p.name, p.product_type, i.available_qty, i.reserved_qty, i.reorder_level,
       (i.available_qty <= i.reorder_level) AS low_stock
FROM products p
JOIN inventory i ON i.product_id = p.id
ORDER BY p.name;

CREATE VIEW v_customer_orders AS
SELECT c.user_id, c.first_name, c.last_name, o.id AS order_id, o.status, o.total_amount, o.created_at
FROM customers c
JOIN orders o ON o.customer_id = c.user_id;

CREATE VIEW v_delivery_dashboard AS
SELECT d.id AS delivery_id, o.id AS order_id, CONCAT(c.first_name, ' ', c.last_name) AS customer_name,
       CONCAT(r.first_name, ' ', r.last_name) AS rider_name, d.status, d.scheduled_at, d.estimated_distance_km
FROM deliveries d
JOIN orders o ON o.id = d.order_id
JOIN customers c ON c.user_id = o.customer_id
LEFT JOIN delivery_riders r ON r.user_id = d.rider_id;

DO $$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'app_super_admin') THEN
    CREATE ROLE app_super_admin WITH LOGIN PASSWORD 'StrongPassword!123';
  ELSE
    ALTER ROLE app_super_admin WITH LOGIN PASSWORD 'StrongPassword!123';
  END IF;

  IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'app_manager') THEN
    CREATE ROLE app_manager NOLOGIN;
  END IF;

  IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'app_cashier') THEN
    CREATE ROLE app_cashier NOLOGIN;
  END IF;

  IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'app_inventory') THEN
    CREATE ROLE app_inventory NOLOGIN;
  END IF;

  IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'app_rider') THEN
    CREATE ROLE app_rider NOLOGIN;
  END IF;

  IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'app_customer') THEN
    CREATE ROLE app_customer NOLOGIN;
  END IF;
END
$$;

GRANT CONNECT ON DATABASE shopdb TO app_super_admin, app_manager, app_cashier, app_inventory, app_rider, app_customer;
GRANT USAGE ON SCHEMA public TO app_super_admin, app_manager, app_cashier, app_inventory, app_rider, app_customer;
GRANT ALL PRIVILEGES ON ALL TABLES IN SCHEMA public TO app_super_admin;
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO app_manager;
GRANT SELECT, INSERT, UPDATE ON TABLE sales, sales_items, payments, customers, orders, order_items TO app_cashier;
GRANT SELECT, INSERT, UPDATE ON TABLE inventory, products, inventory_movements, purchase_orders, purchase_order_items, stock_adjustments TO app_inventory;
GRANT SELECT, UPDATE ON TABLE deliveries, delivery_status_history TO app_rider;
GRANT SELECT ON TABLE products, categories, brands, orders TO app_customer;
GRANT INSERT, SELECT ON TABLE orders, cart_items TO app_customer;
