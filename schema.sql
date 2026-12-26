-- ============================================================================
-- QUICKI LIVE SUPABASE SCHEMA SNAPSHOT (`foody`)
-- Captured live from PostgreSQL on: 2026-12-25T09:07:10.143Z
-- Total public BASE TABLEs: 99 (includes PostGIS system table spatial_ref_sys)
--
-- Applied `supabase_migrations.schema_migrations`:
--   - 20261225010828  archive_old_foody_schema
--   - 20261225010916  quicki_01_tables
--   - 20261225011003  quicki_02_order_functions
--   - 20261225011047  quicki_03_booking_finance_triggers
--   - 20261225011109  quicki_04_security_realtime_storage
--   - 20261225085810  quicki_05_food_management_tables
--   - 20261225085835  quicki_06_checkout_rules_and_security
-- Applied `public._schema_migrations`:
--   - 0006_additive_hardening_on_existing_schema.sql  (2026-12-25T02:18:17.837Z)
--   - 0007_supabase_buckets_policies_and_hardening.sql  (2026-12-25T02:21:14.441Z)
--
-- IMPORTANT SECURITY & ARCHITECTURE NOTES:
--   1. Dual migration history currently exists (supabase_migrations + public._schema_migrations).
--      Consolidate into a single migration system before future production rollouts.
--   2. `stores` and `providers` have column-level SELECT grants for anon/authenticated.
--      Do NOT use `select *` with anon or user JWTs — list safe columns explicitly.
--      Use RPCs: `my_store_terms()`, `provider_account()`, `nearby_providers()`.
--   3. `rider_deliver` keeps UPI-on-delivery pending until `confirm_upi_collection()`.
--   4. Checkout enforces `store_hours`, item timings & add-on limits
--      (error codes: STORE_CLOSED, ITEM_NOT_SERVED_NOW, ADDON_SELECTION_INVALID).
--   5. STILL OPEN on live DB: 17 policies still reference private.is_admin();
--      SQL OTP storage is still plaintext; payments purpose CHECK & provider visiting_fee bound pending.
-- ============================================================================

BEGIN;

CREATE SCHEMA IF NOT EXISTS extensions;
CREATE SCHEMA IF NOT EXISTS private;
CREATE EXTENSION IF NOT EXISTS postgis WITH SCHEMA public;
CREATE EXTENSION IF NOT EXISTS pg_trgm WITH SCHEMA public;
CREATE EXTENSION IF NOT EXISTS btree_gist WITH SCHEMA extensions;
CREATE EXTENSION IF NOT EXISTS pgcrypto WITH SCHEMA extensions;

-- ============================================================================
-- 1. ENUMS
-- ============================================================================
CREATE TYPE public.account_status AS ENUM ('active', 'suspended', 'deleted');
CREATE TYPE public.app_role AS ENUM ('customer', 'rider', 'store_owner', 'store_staff', 'service_pro', 'support', 'ops', 'catalog', 'finance', 'super_admin');
CREATE TYPE public.approval_status AS ENUM ('pending', 'approved', 'rejected', 'suspended');
CREATE TYPE public.assignment_status AS ENUM ('offered', 'accepted', 'declined', 'expired', 'completed', 'cancelled');
CREATE TYPE public.booking_status AS ENUM ('pending_payment', 'requested', 'confirmed', 'on_the_way', 'in_progress', 'completed', 'cancelled', 'rejected');
CREATE TYPE public.collection_status AS ENUM ('not_required', 'pending_collection', 'collected_cod', 'pending_verification', 'verified_upi', 'short_collected', 'disputed', 'reconciled');
CREATE TYPE public.discount_type AS ENUM ('flat', 'percent');
CREATE TYPE public.incident_severity AS ENUM ('low', 'medium', 'high', 'critical');
CREATE TYPE public.ledger_type AS ENUM ('credit', 'debit', 'refund', 'cashback', 'referral', 'check_in', 'redeem', 'topup', 'adjustment');
CREATE TYPE public.order_status AS ENUM ('pending_payment', 'placed', 'accepted', 'preparing', 'ready_for_pickup', 'picked_up', 'delivered', 'cancelled', 'rejected');
CREATE TYPE public.outbox_status AS ENUM ('pending', 'processing', 'processed', 'dead_letter');
CREATE TYPE public.payee_type AS ENUM ('store', 'rider', 'provider', 'item');
CREATE TYPE public.payment_method AS ENUM ('razorpay', 'wallet', 'cod', 'upi_on_delivery');
CREATE TYPE public.payment_purpose AS ENUM ('order', 'booking', 'wallet_topup');
CREATE TYPE public.payment_status AS ENUM ('pending', 'authorized', 'paid', 'failed', 'refund_pending', 'partially_refunded', 'refunded');
CREATE TYPE public.payout_status AS ENUM ('pending', 'processing', 'paid', 'failed');
CREATE TYPE public.refund_status AS ENUM ('requested', 'pending_provider', 'processing', 'processed', 'failed', 'cancelled');
CREATE TYPE public.rider_availability AS ENUM ('offline', 'online', 'busy');
CREATE TYPE public.ticket_status AS ENUM ('open', 'in_progress', 'resolved', 'closed');
CREATE TYPE public.vertical AS ENUM ('food', 'grocery', 'services');

-- ============================================================================
-- 2. TABLES (98 non-PostGIS tables)
-- ============================================================================
-- Table: public._schema_migrations
CREATE TABLE public._schema_migrations (
  filename text NOT NULL,
  applied_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT _schema_migrations_pkey PRIMARY KEY (filename)
);

-- Table: public.addon_groups
CREATE TABLE public.addon_groups (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  item_id uuid NOT NULL,
  name text NOT NULL,
  min_select integer NOT NULL DEFAULT 0,
  max_select integer NOT NULL DEFAULT 1,
  sort_order integer NOT NULL DEFAULT 0,
  CONSTRAINT addon_groups_check CHECK (((max_select >= 1) AND (max_select >= min_select))),
  CONSTRAINT addon_groups_min_select_check CHECK ((min_select >= 0)),
  CONSTRAINT addon_groups_pkey PRIMARY KEY (id)
);

-- Table: public.addresses
CREATE TABLE public.addresses (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  user_id uuid NOT NULL,
  label text NOT NULL DEFAULT 'Home'::text,
  recipient_name text,
  recipient_phone text,
  flat_house text,
  full_address text NOT NULL,
  landmark text,
  city text NOT NULL,
  state text,
  pincode text NOT NULL,
  location geography NOT NULL,
  instructions text,
  is_default boolean NOT NULL DEFAULT false,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  updated_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT addresses_label_check CHECK ((label = ANY (ARRAY['Home'::text, 'Work'::text, 'Other'::text]))),
  CONSTRAINT addresses_pincode_check CHECK ((pincode ~ '^[1-9][0-9]{5}$'::text)),
  CONSTRAINT addresses_pkey PRIMARY KEY (id)
);

-- Table: public.analytics_events
CREATE TABLE public.analytics_events (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  event_name text NOT NULL,
  actor_type text,
  zone_id uuid,
  vertical text,
  aggregate_id text,
  schema_version integer NOT NULL DEFAULT 1,
  properties jsonb NOT NULL DEFAULT '{}'::jsonb,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT analytics_events_pkey PRIMARY KEY (id)
);

-- Table: public.app_config
CREATE TABLE public.app_config (
  id integer NOT NULL DEFAULT 1,
  platform_fee_paise bigint NOT NULL DEFAULT 500,
  delivery_fee_paise bigint NOT NULL DEFAULT 2500,
  free_delivery_above_paise bigint NOT NULL DEFAULT 29900,
  per_km_fee_paise bigint NOT NULL DEFAULT 800,
  base_distance_km numeric NOT NULL DEFAULT 2,
  service_platform_fee_paise bigint NOT NULL DEFAULT 1900,
  coin_value_paise integer NOT NULL DEFAULT 100,
  max_coin_redeem_pct numeric NOT NULL DEFAULT 20,
  coin_earn_pct numeric NOT NULL DEFAULT 2,
  tds_pct numeric NOT NULL DEFAULT 1,
  rider_base_pay_paise bigint NOT NULL DEFAULT 2500,
  rider_per_km_paise bigint NOT NULL DEFAULT 600,
  maintenance_mode boolean NOT NULL DEFAULT false,
  min_version_code integer NOT NULL DEFAULT 1,
  latest_version_code integer NOT NULL DEFAULT 1,
  latest_version_name text NOT NULL DEFAULT '1.0'::text,
  update_url text,
  update_message text,
  support_phone text,
  support_email text,
  delivery_fee_slabs jsonb NOT NULL DEFAULT '[
    {"min_subtotal_paise": 0, "fee_paise": 2000},
    {"min_subtotal_paise": 50000, "fee_paise": 1500},
    {"min_subtotal_paise": 80000, "fee_paise": 1000},
    {"min_subtotal_paise": 2000000, "fee_paise": 0}
  ]'::jsonb,
  updated_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT app_config_id_check CHECK ((id = 1)),
  CONSTRAINT app_config_pkey PRIMARY KEY (id)
);

-- Table: public.audit_log
CREATE TABLE public.audit_log (
  id bigint NOT NULL,
  actor_id uuid,
  table_name text NOT NULL,
  action text NOT NULL,
  row_key text,
  old_data jsonb,
  new_data jsonb,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT audit_log_pkey PRIMARY KEY (id)
);

-- Table: public.banners
CREATE TABLE public.banners (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  vertical vertical NOT NULL,
  zone_id uuid,
  title text NOT NULL,
  subtitle text,
  image_url text NOT NULL,
  cta_label text,
  deep_link text,
  sort_order integer NOT NULL DEFAULT 0,
  active boolean NOT NULL DEFAULT true,
  CONSTRAINT banners_pkey PRIMARY KEY (id)
);

-- Table: public.booking_events
CREATE TABLE public.booking_events (
  id bigint NOT NULL,
  booking_id uuid NOT NULL,
  status booking_status NOT NULL,
  actor_id uuid,
  note text,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT booking_events_pkey PRIMARY KEY (id)
);

-- Table: public.booking_otps
CREATE TABLE public.booking_otps (
  booking_id uuid NOT NULL,
  start_otp text NOT NULL,
  attempts integer NOT NULL DEFAULT 0,
  CONSTRAINT booking_otps_pkey PRIMARY KEY (booking_id)
);

-- Table: public.booking_reschedules
CREATE TABLE public.booking_reschedules (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  booking_id uuid NOT NULL,
  old_slot tstzrange NOT NULL,
  new_slot tstzrange NOT NULL,
  reason text,
  requested_by uuid,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT booking_reschedules_pkey PRIMARY KEY (id)
);

-- Table: public.bookings
CREATE TABLE public.bookings (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  booking_no text NOT NULL DEFAULT ((('QS-'::text || to_char(now(), 'YYMMDD'::text)) || '-'::text) || nextval('booking_no_seq'::regclass)),
  user_id uuid NOT NULL,
  provider_id uuid NOT NULL,
  package_id uuid NOT NULL,
  package_name text NOT NULL,
  slot tstzrange NOT NULL,
  status booking_status NOT NULL,
  payment_method payment_method NOT NULL,
  payment_status payment_status NOT NULL DEFAULT 'pending'::payment_status,
  price_paise bigint NOT NULL,
  visiting_fee_paise bigint NOT NULL,
  tax_paise bigint NOT NULL,
  platform_fee_paise bigint NOT NULL,
  extra_paise bigint NOT NULL DEFAULT 0,
  total_paise bigint NOT NULL,
  address_snapshot jsonb NOT NULL,
  location geography NOT NULL,
  notes text,
  cancel_reason text,
  idempotency_key text NOT NULL,
  completed_at timestamp with time zone,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  updated_at timestamp with time zone NOT NULL DEFAULT now(),
  collection_status collection_status NOT NULL DEFAULT 'not_required'::collection_status,
  no_show_by text,
  CONSTRAINT bookings_no_show_by_check CHECK ((no_show_by = ANY (ARRAY['customer'::text, 'provider'::text]))),
  CONSTRAINT bookings_pkey PRIMARY KEY (id),
  CONSTRAINT bookings_booking_no_key UNIQUE (booking_no),
  CONSTRAINT bookings_user_id_idempotency_key_key UNIQUE (user_id, idempotency_key),
  CONSTRAINT no_double_booking EXCLUDE USING gist (provider_id WITH =, slot WITH &&) WHERE ((status <> ALL (ARRAY['cancelled'::booking_status, 'rejected'::booking_status])))
);

-- Table: public.campaigns
CREATE TABLE public.campaigns (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  name text NOT NULL,
  template_id uuid,
  coupon_id uuid,
  zone_id uuid,
  audience jsonb NOT NULL DEFAULT '{}'::jsonb,
  status text NOT NULL DEFAULT 'draft'::text,
  scheduled_at timestamp with time zone,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT campaigns_status_check CHECK ((status = ANY (ARRAY['draft'::text, 'scheduled'::text, 'sent'::text, 'cancelled'::text]))),
  CONSTRAINT campaigns_pkey PRIMARY KEY (id)
);

-- Table: public.cancellation_policies
CREATE TABLE public.cancellation_policies (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  vertical vertical NOT NULL,
  store_id uuid,
  stage text NOT NULL,
  fee_pct numeric NOT NULL DEFAULT 0,
  fee_flat_paise bigint NOT NULL DEFAULT 0,
  version integer NOT NULL DEFAULT 1,
  active boolean NOT NULL DEFAULT true,
  CONSTRAINT cancellation_policies_fee_flat_paise_check CHECK ((fee_flat_paise >= 0)),
  CONSTRAINT cancellation_policies_fee_pct_check CHECK (((fee_pct >= (0)::numeric) AND (fee_pct <= (100)::numeric))),
  CONSTRAINT cancellation_policies_stage_check CHECK ((stage = ANY (ARRAY['placed'::text, 'accepted'::text, 'preparing'::text, 'ready_for_pickup'::text, 'picked_up'::text, 'confirmed'::text, 'on_the_way'::text, 'no_show'::text]))),
  CONSTRAINT cancellation_policies_pkey PRIMARY KEY (id)
);

-- Table: public.cart_items
CREATE TABLE public.cart_items (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  cart_id uuid NOT NULL,
  item_id uuid NOT NULL,
  variant_id uuid,
  addon_ids uuid[] NOT NULL DEFAULT '{}'::uuid[],
  quantity integer NOT NULL,
  note text,
  CONSTRAINT cart_items_quantity_check CHECK (((quantity >= 1) AND (quantity <= 50))),
  CONSTRAINT cart_items_pkey PRIMARY KEY (id)
);

-- Table: public.carts
CREATE TABLE public.carts (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  user_id uuid NOT NULL,
  store_id uuid NOT NULL,
  updated_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT carts_pkey PRIMARY KEY (id),
  CONSTRAINT carts_user_id_store_id_key UNIQUE (user_id, store_id)
);

-- Table: public.cash_collections
CREATE TABLE public.cash_collections (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  order_id uuid,
  booking_id uuid,
  collector_id uuid NOT NULL,
  collector_role text NOT NULL,
  mode text NOT NULL,
  expected_paise bigint NOT NULL,
  collected_paise bigint NOT NULL,
  status collection_status NOT NULL,
  provider_reference text,
  evidence_path text,
  verified_by uuid,
  verified_at timestamp with time zone,
  notes text,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT cash_collections_check CHECK (((((order_id IS NOT NULL))::integer + ((booking_id IS NOT NULL))::integer) = 1)),
  CONSTRAINT cash_collections_collected_paise_check CHECK ((collected_paise >= 0)),
  CONSTRAINT cash_collections_collector_role_check CHECK ((collector_role = ANY (ARRAY['rider'::text, 'provider'::text]))),
  CONSTRAINT cash_collections_expected_paise_check CHECK ((expected_paise > 0)),
  CONSTRAINT cash_collections_mode_check CHECK ((mode = ANY (ARRAY['cod'::text, 'upi_on_delivery'::text]))),
  CONSTRAINT cash_collections_pkey PRIMARY KEY (id),
  CONSTRAINT cash_collections_provider_reference_key UNIQUE (provider_reference)
);

-- Table: public.categories
CREATE TABLE public.categories (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  vertical vertical NOT NULL,
  parent_id uuid,
  slug text NOT NULL,
  name text NOT NULL,
  image_url text,
  accent_hex text,
  sort_order integer NOT NULL DEFAULT 0,
  active boolean NOT NULL DEFAULT true,
  updated_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT categories_pkey PRIMARY KEY (id),
  CONSTRAINT categories_slug_key UNIQUE (slug)
);

-- Table: public.commission_rules
CREATE TABLE public.commission_rules (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  store_id uuid,
  zone_id uuid,
  vertical vertical,
  pct numeric NOT NULL,
  starts_at timestamp with time zone NOT NULL DEFAULT now(),
  ends_at timestamp with time zone,
  active boolean NOT NULL DEFAULT true,
  CONSTRAINT commission_rules_pct_check CHECK (((pct >= (0)::numeric) AND (pct <= (60)::numeric))),
  CONSTRAINT commission_rules_pkey PRIMARY KEY (id)
);

-- Table: public.consent_records
CREATE TABLE public.consent_records (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  user_id uuid NOT NULL,
  purpose text NOT NULL,
  notice_version text NOT NULL,
  granted boolean NOT NULL,
  source text NOT NULL DEFAULT 'app'::text,
  withdrawn_at timestamp with time zone,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT consent_records_pkey PRIMARY KEY (id)
);

-- Table: public.coupons
CREATE TABLE public.coupons (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  code text NOT NULL,
  title text NOT NULL,
  description text,
  type discount_type NOT NULL,
  value bigint NOT NULL,
  min_order_paise bigint NOT NULL DEFAULT 0,
  max_discount_paise bigint,
  vertical vertical,
  store_id uuid,
  usage_limit integer,
  per_user_limit integer NOT NULL DEFAULT 1,
  first_order_only boolean NOT NULL DEFAULT false,
  starts_at timestamp with time zone NOT NULL DEFAULT now(),
  expires_at timestamp with time zone NOT NULL,
  active boolean NOT NULL DEFAULT true,
  CONSTRAINT coupons_check CHECK (((type = 'flat'::discount_type) OR (value <= 100))),
  CONSTRAINT coupons_code_check CHECK ((code = upper(code))),
  CONSTRAINT coupons_value_check CHECK ((value > 0)),
  CONSTRAINT coupons_pkey PRIMARY KEY (id),
  CONSTRAINT coupons_code_key UNIQUE (code)
);

-- Table: public.cuisines
CREATE TABLE public.cuisines (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  name text NOT NULL,
  image_url text,
  active boolean NOT NULL DEFAULT true,
  CONSTRAINT cuisines_pkey PRIMARY KEY (id),
  CONSTRAINT cuisines_name_key UNIQUE (name)
);

-- Table: public.delivery_assignments
CREATE TABLE public.delivery_assignments (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  order_id uuid NOT NULL,
  rider_id uuid NOT NULL,
  status assignment_status NOT NULL DEFAULT 'offered'::assignment_status,
  offered_at timestamp with time zone NOT NULL DEFAULT now(),
  expires_at timestamp with time zone NOT NULL DEFAULT (now() + '00:01:00'::interval),
  responded_at timestamp with time zone,
  CONSTRAINT delivery_assignments_pkey PRIMARY KEY (id),
  CONSTRAINT delivery_assignments_order_id_rider_id_key UNIQUE (order_id, rider_id)
);

-- Table: public.device_tokens
CREATE TABLE public.device_tokens (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  user_id uuid NOT NULL,
  token text NOT NULL,
  platform text NOT NULL,
  app text NOT NULL DEFAULT 'customer'::text,
  app_version text,
  updated_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT device_tokens_app_check CHECK ((app = ANY (ARRAY['customer'::text, 'rider'::text, 'store'::text, 'pro'::text, 'admin'::text]))),
  CONSTRAINT device_tokens_platform_check CHECK ((platform = ANY (ARRAY['android'::text, 'ios'::text, 'web'::text]))),
  CONSTRAINT device_tokens_pkey PRIMARY KEY (id),
  CONSTRAINT device_tokens_token_key UNIQUE (token)
);

-- Table: public.earnings
CREATE TABLE public.earnings (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  payee_type payee_type NOT NULL,
  payee_id uuid NOT NULL,
  order_id uuid,
  booking_id uuid,
  gross_paise bigint NOT NULL,
  commission_paise bigint NOT NULL DEFAULT 0,
  tds_paise bigint NOT NULL DEFAULT 0,
  net_paise bigint NOT NULL,
  payout_id uuid,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT earnings_pkey PRIMARY KEY (id),
  CONSTRAINT earnings_payee_type_booking_id_key UNIQUE (payee_type, booking_id),
  CONSTRAINT earnings_payee_type_order_id_key UNIQUE (payee_type, order_id)
);

-- Table: public.emergency_pauses
CREATE TABLE public.emergency_pauses (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  scope text NOT NULL,
  target_id text,
  reason text NOT NULL,
  is_active boolean NOT NULL DEFAULT true,
  paused_by uuid NOT NULL,
  resumed_by uuid,
  resumed_at timestamp with time zone,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT emergency_pauses_scope_check CHECK ((scope = ANY (ARRAY['global'::text, 'vertical'::text, 'zone'::text, 'store'::text, 'rider'::text, 'provider'::text, 'payments'::text, 'checkout'::text]))),
  CONSTRAINT emergency_pauses_pkey PRIMARY KEY (id)
);

-- Table: public.favorites
CREATE TABLE public.favorites (
  user_id uuid NOT NULL,
  store_id uuid NOT NULL,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT favorites_pkey PRIMARY KEY (user_id, store_id)
);

-- Table: public.fraud_signals
CREATE TABLE public.fraud_signals (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  user_id uuid,
  signal_type text NOT NULL,
  severity incident_severity NOT NULL DEFAULT 'low'::incident_severity,
  score integer NOT NULL,
  evidence jsonb NOT NULL DEFAULT '{}'::jsonb,
  status text NOT NULL DEFAULT 'open'::text,
  reviewed_by uuid,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT fraud_signals_score_check CHECK (((score >= 0) AND (score <= 100))),
  CONSTRAINT fraud_signals_pkey PRIMARY KEY (id)
);

-- Table: public.incident_records
CREATE TABLE public.incident_records (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  incident_type text NOT NULL,
  severity incident_severity NOT NULL,
  title text NOT NULL,
  description text NOT NULL,
  status text NOT NULL DEFAULT 'open'::text,
  commander_id uuid,
  affected_entity_type text,
  affected_entity_id text,
  actions_taken jsonb NOT NULL DEFAULT '[]'::jsonb,
  reported_by uuid,
  resolved_at timestamp with time zone,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  updated_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT incident_records_pkey PRIMARY KEY (id)
);

-- Table: public.inventory_movements
CREATE TABLE public.inventory_movements (
  id bigint NOT NULL,
  item_id uuid NOT NULL,
  variant_id uuid,
  qty_change integer NOT NULL,
  reason text NOT NULL,
  order_id uuid,
  actor_id uuid,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT inventory_movements_pkey PRIMARY KEY (id)
);

-- Table: public.invoices
CREATE TABLE public.invoices (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  invoice_no text NOT NULL DEFAULT ((('INV-'::text || to_char((now() AT TIME ZONE 'Asia/Kolkata'::text), 'YYMM'::text)) || '-'::text) || nextval('invoice_no_seq'::regclass)),
  order_id uuid,
  booking_id uuid,
  user_id uuid NOT NULL,
  seller_name text NOT NULL,
  seller_gstin text,
  taxable_paise bigint NOT NULL,
  cgst_paise bigint NOT NULL DEFAULT 0,
  sgst_paise bigint NOT NULL DEFAULT 0,
  igst_paise bigint NOT NULL DEFAULT 0,
  total_paise bigint NOT NULL,
  lines jsonb NOT NULL DEFAULT '[]'::jsonb,
  issued_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT invoices_check CHECK ((num_nonnulls(order_id, booking_id) = 1)),
  CONSTRAINT invoices_pkey PRIMARY KEY (id),
  CONSTRAINT invoices_booking_id_key UNIQUE (booking_id),
  CONSTRAINT invoices_invoice_no_key UNIQUE (invoice_no),
  CONSTRAINT invoices_order_id_key UNIQUE (order_id)
);

-- Table: public.item_addons
CREATE TABLE public.item_addons (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  item_id uuid NOT NULL,
  name text NOT NULL,
  price_paise bigint NOT NULL DEFAULT 0,
  is_veg boolean NOT NULL DEFAULT true,
  available boolean NOT NULL DEFAULT true,
  group_id uuid,
  CONSTRAINT item_addons_price_paise_check CHECK ((price_paise >= 0)),
  CONSTRAINT item_addons_pkey PRIMARY KEY (id)
);

-- Table: public.item_batches
CREATE TABLE public.item_batches (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  item_id uuid NOT NULL,
  batch_no text,
  expiry_date date,
  quantity integer NOT NULL,
  cost_paise bigint,
  received_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT item_batches_quantity_check CHECK ((quantity >= 0)),
  CONSTRAINT item_batches_pkey PRIMARY KEY (id)
);

-- Table: public.item_variants
CREATE TABLE public.item_variants (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  item_id uuid NOT NULL,
  label text NOT NULL,
  price_paise bigint NOT NULL,
  mrp_paise bigint NOT NULL,
  stock integer NOT NULL DEFAULT 0,
  available boolean NOT NULL DEFAULT true,
  CONSTRAINT item_variants_check CHECK ((mrp_paise >= price_paise)),
  CONSTRAINT item_variants_price_paise_check CHECK ((price_paise > 0)),
  CONSTRAINT item_variants_stock_check CHECK ((stock >= 0)),
  CONSTRAINT item_variants_pkey PRIMARY KEY (id)
);

-- Table: public.items
CREATE TABLE public.items (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  store_id uuid NOT NULL,
  category_id uuid,
  name text NOT NULL,
  description text,
  unit_label text,
  sku text,
  barcode text,
  image_url text,
  price_paise bigint NOT NULL,
  mrp_paise bigint NOT NULL,
  tax_pct numeric NOT NULL DEFAULT 5,
  is_veg boolean NOT NULL DEFAULT true,
  is_recommended boolean NOT NULL DEFAULT false,
  available boolean NOT NULL DEFAULT true,
  track_stock boolean NOT NULL DEFAULT false,
  stock integer NOT NULL DEFAULT 0,
  low_stock_at integer NOT NULL DEFAULT 5,
  rating numeric(3,2) NOT NULL DEFAULT 0,
  rating_count integer NOT NULL DEFAULT 0,
  sort_order integer NOT NULL DEFAULT 0,
  deleted_at timestamp with time zone,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  updated_at timestamp with time zone NOT NULL DEFAULT now(),
  menu_section_id uuid,
  available_from time without time zone,
  available_to time without time zone,
  prep_minutes integer,
  hsn_code text,
  CONSTRAINT items_check CHECK ((mrp_paise >= price_paise)),
  CONSTRAINT items_prep_minutes_check CHECK (((prep_minutes >= 0) AND (prep_minutes <= 240))),
  CONSTRAINT items_price_paise_check CHECK ((price_paise > 0)),
  CONSTRAINT items_stock_check CHECK ((stock >= 0)),
  CONSTRAINT items_tax_pct_check CHECK (((tax_pct >= (0)::numeric) AND (tax_pct <= (40)::numeric))),
  CONSTRAINT items_pkey PRIMARY KEY (id),
  CONSTRAINT items_store_id_sku_key UNIQUE (store_id, sku)
);

-- Table: public.job_locks
CREATE TABLE public.job_locks (
  job_name text NOT NULL,
  locked_by text NOT NULL,
  locked_until timestamp with time zone NOT NULL,
  CONSTRAINT job_locks_pkey PRIMARY KEY (job_name)
);

-- Table: public.job_runs
CREATE TABLE public.job_runs (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  job_name text NOT NULL,
  status text NOT NULL,
  processed_count integer NOT NULL DEFAULT 0,
  error_message text,
  started_at timestamp with time zone NOT NULL DEFAULT now(),
  finished_at timestamp with time zone,
  CONSTRAINT job_runs_pkey PRIMARY KEY (id)
);

-- Table: public.media_assets
CREATE TABLE public.media_assets (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  owner_id uuid NOT NULL,
  provider text NOT NULL DEFAULT 'imagekit'::text,
  file_id text,
  folder text NOT NULL,
  url text,
  file_path text NOT NULL,
  mime_type text,
  size_bytes bigint,
  is_public boolean NOT NULL DEFAULT true,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT media_assets_provider_check CHECK ((provider = ANY (ARRAY['imagekit'::text, 'supabase_private'::text]))),
  CONSTRAINT media_assets_pkey PRIMARY KEY (id),
  CONSTRAINT media_assets_file_id_key UNIQUE (file_id)
);

-- Table: public.menu_sections
CREATE TABLE public.menu_sections (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  store_id uuid NOT NULL,
  name text NOT NULL,
  sort_order integer NOT NULL DEFAULT 0,
  active boolean NOT NULL DEFAULT true,
  CONSTRAINT menu_sections_pkey PRIMARY KEY (id),
  CONSTRAINT menu_sections_store_id_name_key UNIQUE (store_id, name)
);

-- Table: public.notification_templates
CREATE TABLE public.notification_templates (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  key text NOT NULL,
  channel text NOT NULL,
  title text NOT NULL,
  body text NOT NULL,
  active boolean NOT NULL DEFAULT true,
  CONSTRAINT notification_templates_channel_check CHECK ((channel = ANY (ARRAY['push'::text, 'sms'::text, 'whatsapp'::text, 'email'::text, 'in_app'::text]))),
  CONSTRAINT notification_templates_pkey PRIMARY KEY (id),
  CONSTRAINT notification_templates_key_key UNIQUE (key)
);

-- Table: public.notifications
CREATE TABLE public.notifications (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  user_id uuid NOT NULL,
  type text NOT NULL,
  title text NOT NULL,
  body text NOT NULL,
  data jsonb NOT NULL DEFAULT '{}'::jsonb,
  read_at timestamp with time zone,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT notifications_pkey PRIMARY KEY (id)
);

-- Table: public.order_adjustments
CREATE TABLE public.order_adjustments (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  order_id uuid NOT NULL,
  order_item_id uuid,
  quantity integer,
  amount_paise bigint NOT NULL,
  reason text NOT NULL,
  status text NOT NULL DEFAULT 'requested'::text,
  created_by uuid,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT order_adjustments_amount_paise_check CHECK ((amount_paise > 0)),
  CONSTRAINT order_adjustments_quantity_check CHECK ((quantity > 0)),
  CONSTRAINT order_adjustments_status_check CHECK ((status = ANY (ARRAY['requested'::text, 'approved'::text, 'rejected'::text, 'refunded'::text]))),
  CONSTRAINT order_adjustments_pkey PRIMARY KEY (id)
);

-- Table: public.order_events
CREATE TABLE public.order_events (
  id bigint NOT NULL,
  order_id uuid NOT NULL,
  status order_status NOT NULL,
  actor_id uuid,
  note text,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT order_events_pkey PRIMARY KEY (id)
);

-- Table: public.order_items
CREATE TABLE public.order_items (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  order_id uuid NOT NULL,
  item_id uuid NOT NULL,
  variant_id uuid,
  name text NOT NULL,
  unit_label text,
  quantity integer NOT NULL,
  unit_price_paise bigint NOT NULL,
  addons jsonb NOT NULL DEFAULT '[]'::jsonb,
  tax_pct numeric NOT NULL,
  line_total_paise bigint NOT NULL,
  stock_tracked boolean NOT NULL DEFAULT false,
  CONSTRAINT order_items_quantity_check CHECK ((quantity > 0)),
  CONSTRAINT order_items_pkey PRIMARY KEY (id)
);

-- Table: public.order_otps
CREATE TABLE public.order_otps (
  order_id uuid NOT NULL,
  delivery_otp text NOT NULL,
  attempts integer NOT NULL DEFAULT 0,
  CONSTRAINT order_otps_pkey PRIMARY KEY (order_id)
);

-- Table: public.orders
CREATE TABLE public.orders (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  order_no text NOT NULL DEFAULT ((('QK-'::text || to_char(now(), 'YYMMDD'::text)) || '-'::text) || nextval('order_no_seq'::regclass)),
  user_id uuid NOT NULL,
  store_id uuid NOT NULL,
  zone_id uuid NOT NULL,
  vertical vertical NOT NULL,
  status order_status NOT NULL,
  payment_method payment_method NOT NULL,
  payment_status payment_status NOT NULL DEFAULT 'pending'::payment_status,
  subtotal_paise bigint NOT NULL,
  tax_paise bigint NOT NULL,
  delivery_fee_paise bigint NOT NULL,
  packing_fee_paise bigint NOT NULL,
  platform_fee_paise bigint NOT NULL,
  tip_paise bigint NOT NULL DEFAULT 0,
  discount_paise bigint NOT NULL DEFAULT 0,
  coin_discount_paise bigint NOT NULL DEFAULT 0,
  coins_redeemed bigint NOT NULL DEFAULT 0,
  total_paise bigint NOT NULL,
  coupon_id uuid,
  address_snapshot jsonb NOT NULL,
  pickup_location geography NOT NULL,
  drop_location geography NOT NULL,
  distance_km numeric NOT NULL,
  customer_note text,
  rider_id uuid,
  cancel_reason text,
  cancelled_by uuid,
  idempotency_key text NOT NULL,
  placed_at timestamp with time zone,
  delivered_at timestamp with time zone,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  updated_at timestamp with time zone NOT NULL DEFAULT now(),
  collection_status collection_status NOT NULL DEFAULT 'not_required'::collection_status,
  tax_rule_version text NOT NULL DEFAULT 'gst-pending-ca-review'::text,
  cancellation_policy_version text NOT NULL DEFAULT 'cancel-v1'::text,
  estimated_prep_minutes integer,
  promised_delivery_at timestamp with time zone,
  CONSTRAINT orders_total_paise_check CHECK ((total_paise >= 0)),
  CONSTRAINT orders_pkey PRIMARY KEY (id),
  CONSTRAINT orders_order_no_key UNIQUE (order_no),
  CONSTRAINT orders_user_id_idempotency_key_key UNIQUE (user_id, idempotency_key)
);

-- Table: public.outbox_events
CREATE TABLE public.outbox_events (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  aggregate_type text NOT NULL,
  aggregate_id text NOT NULL,
  event_type text NOT NULL,
  payload jsonb NOT NULL,
  idempotency_key text NOT NULL,
  status outbox_status NOT NULL DEFAULT 'pending'::outbox_status,
  attempts integer NOT NULL DEFAULT 0,
  max_attempts integer NOT NULL DEFAULT 5,
  available_at timestamp with time zone NOT NULL DEFAULT now(),
  processed_at timestamp with time zone,
  last_error text,
  correlation_id text,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT outbox_events_pkey PRIMARY KEY (id),
  CONSTRAINT outbox_events_idempotency_key_key UNIQUE (idempotency_key)
);

-- Table: public.payee_bank_accounts
CREATE TABLE public.payee_bank_accounts (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  entity_type text NOT NULL,
  entity_id uuid NOT NULL,
  account_holder_name text NOT NULL,
  account_number_masked text NOT NULL,
  ifsc text NOT NULL,
  upi_id_masked text,
  provider_fund_account_id text,
  is_verified boolean NOT NULL DEFAULT false,
  verified_by uuid,
  cooling_off_until timestamp with time zone,
  updated_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT payee_bank_accounts_entity_type_check CHECK ((entity_type = ANY (ARRAY['store'::text, 'rider'::text, 'provider'::text]))),
  CONSTRAINT payee_bank_accounts_ifsc_check CHECK ((ifsc ~ '^[A-Z]{4}0[A-Z0-9]{6}$'::text)),
  CONSTRAINT payee_bank_accounts_pkey PRIMARY KEY (id),
  CONSTRAINT payee_bank_accounts_entity_type_entity_id_key UNIQUE (entity_type, entity_id)
);

-- Table: public.payments
CREATE TABLE public.payments (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  user_id uuid NOT NULL,
  purpose payment_purpose NOT NULL,
  order_id uuid,
  booking_id uuid,
  method payment_method NOT NULL,
  status payment_status NOT NULL DEFAULT 'pending'::payment_status,
  amount_paise bigint NOT NULL,
  gateway_order_id text,
  gateway_payment_id text,
  failure_reason text,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  updated_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT payments_amount_paise_check CHECK ((amount_paise >= 0)),
  CONSTRAINT payments_pkey PRIMARY KEY (id),
  CONSTRAINT payments_gateway_order_id_key UNIQUE (gateway_order_id),
  CONSTRAINT payments_gateway_payment_id_key UNIQUE (gateway_payment_id)
);

-- Table: public.payout_adjustments
CREATE TABLE public.payout_adjustments (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  payee_type payee_type NOT NULL,
  payee_id uuid NOT NULL,
  amount_paise bigint NOT NULL,
  reason text NOT NULL,
  payout_id uuid,
  created_by uuid,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT payout_adjustments_amount_paise_check CHECK ((amount_paise <> 0)),
  CONSTRAINT payout_adjustments_pkey PRIMARY KEY (id)
);

-- Table: public.payout_approvals
CREATE TABLE public.payout_approvals (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  payout_id uuid NOT NULL,
  actor_id uuid NOT NULL,
  decision text NOT NULL,
  note text NOT NULL DEFAULT ''::text,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT payout_approvals_decision_check CHECK ((decision = ANY (ARRAY['approved'::text, 'rejected'::text]))),
  CONSTRAINT payout_approvals_pkey PRIMARY KEY (id)
);

-- Table: public.payouts
CREATE TABLE public.payouts (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  payee_type payee_type NOT NULL,
  payee_id uuid NOT NULL,
  period_start date NOT NULL,
  period_end date NOT NULL,
  net_paise bigint NOT NULL,
  status payout_status NOT NULL DEFAULT 'pending'::payout_status,
  utr text,
  processed_by uuid,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  paid_at timestamp with time zone,
  CONSTRAINT payouts_pkey PRIMARY KEY (id),
  CONSTRAINT payouts_utr_key UNIQUE (utr)
);

-- Table: public.platform_ledger
CREATE TABLE public.platform_ledger (
  id bigint NOT NULL,
  entry_type text NOT NULL,
  category text NOT NULL,
  amount_paise bigint NOT NULL,
  order_id uuid,
  booking_id uuid,
  note text,
  entry_date date NOT NULL DEFAULT ((now() AT TIME ZONE 'Asia/Kolkata'::text))::date,
  created_by uuid,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT platform_ledger_amount_paise_check CHECK ((amount_paise > 0)),
  CONSTRAINT platform_ledger_entry_type_check CHECK ((entry_type = ANY (ARRAY['revenue'::text, 'expense'::text]))),
  CONSTRAINT platform_ledger_pkey PRIMARY KEY (id)
);

-- Table: public.privacy_requests
CREATE TABLE public.privacy_requests (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  user_id uuid NOT NULL,
  request_type text NOT NULL,
  details text NOT NULL DEFAULT ''::text,
  status text NOT NULL DEFAULT 'open'::text,
  resolution_note text,
  handled_by uuid,
  completed_at timestamp with time zone,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  updated_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT privacy_requests_request_type_check CHECK ((request_type = ANY (ARRAY['access'::text, 'correction'::text, 'erasure'::text, 'export'::text, 'grievance'::text]))),
  CONSTRAINT privacy_requests_pkey PRIMARY KEY (id)
);

-- Table: public.profiles
CREATE TABLE public.profiles (
  id uuid NOT NULL,
  full_name text NOT NULL DEFAULT ''::text,
  email text,
  phone text,
  avatar_url text,
  status account_status NOT NULL DEFAULT 'active'::account_status,
  referral_code text NOT NULL DEFAULT upper(substr(md5((gen_random_uuid())::text), 1, 8)),
  referred_by uuid,
  last_check_in date,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  updated_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT profiles_email_check CHECK ((length(email) <= 160)),
  CONSTRAINT profiles_full_name_check CHECK ((length(full_name) <= 80)),
  CONSTRAINT profiles_pkey PRIMARY KEY (id),
  CONSTRAINT profiles_phone_key UNIQUE (phone),
  CONSTRAINT profiles_referral_code_key UNIQUE (referral_code)
);

-- Table: public.provider_availability
CREATE TABLE public.provider_availability (
  provider_id uuid NOT NULL,
  day_of_week smallint NOT NULL,
  starts time without time zone NOT NULL,
  ends time without time zone NOT NULL,
  CONSTRAINT provider_availability_check CHECK ((ends > starts)),
  CONSTRAINT provider_availability_day_of_week_check CHECK (((day_of_week >= 0) AND (day_of_week <= 6))),
  CONSTRAINT provider_availability_pkey PRIMARY KEY (provider_id, day_of_week, starts)
);

-- Table: public.provider_packages
CREATE TABLE public.provider_packages (
  provider_id uuid NOT NULL,
  package_id uuid NOT NULL,
  CONSTRAINT provider_packages_pkey PRIMARY KEY (provider_id, package_id)
);

-- Table: public.provider_private
CREATE TABLE public.provider_private (
  provider_id uuid NOT NULL,
  id_proof_ref text,
  police_verified boolean NOT NULL DEFAULT false,
  bank_account_masked text,
  payout_provider_ref text,
  documents jsonb NOT NULL DEFAULT '[]'::jsonb,
  CONSTRAINT provider_private_pkey PRIMARY KEY (provider_id)
);

-- Table: public.provider_time_off
CREATE TABLE public.provider_time_off (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  provider_id uuid NOT NULL,
  during tstzrange NOT NULL,
  CONSTRAINT provider_time_off_pkey PRIMARY KEY (id)
);

-- Table: public.providers
CREATE TABLE public.providers (
  id uuid NOT NULL,
  zone_id uuid NOT NULL,
  display_name text NOT NULL,
  bio text,
  photo_url text,
  skills text[] NOT NULL DEFAULT '{}'::text[],
  experience_years integer NOT NULL DEFAULT 0,
  base_location geography NOT NULL,
  service_radius_km numeric NOT NULL DEFAULT 8,
  visiting_fee_paise bigint NOT NULL DEFAULT 0,
  commission_pct numeric NOT NULL DEFAULT 15,
  status approval_status NOT NULL DEFAULT 'pending'::approval_status,
  is_available boolean NOT NULL DEFAULT false,
  cash_due_paise bigint NOT NULL DEFAULT 0,
  rating numeric NOT NULL DEFAULT 0,
  rating_count integer NOT NULL DEFAULT 0,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  updated_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT providers_pkey PRIMARY KEY (id)
);

-- Table: public.purchase_order_items
CREATE TABLE public.purchase_order_items (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  purchase_order_id uuid NOT NULL,
  item_id uuid NOT NULL,
  quantity integer NOT NULL,
  cost_paise bigint NOT NULL,
  CONSTRAINT purchase_order_items_cost_paise_check CHECK ((cost_paise >= 0)),
  CONSTRAINT purchase_order_items_quantity_check CHECK ((quantity > 0)),
  CONSTRAINT purchase_order_items_pkey PRIMARY KEY (id)
);

-- Table: public.purchase_orders
CREATE TABLE public.purchase_orders (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  store_id uuid NOT NULL,
  supplier_id uuid NOT NULL,
  status text NOT NULL DEFAULT 'draft'::text,
  total_paise bigint NOT NULL DEFAULT 0,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT purchase_orders_status_check CHECK ((status = ANY (ARRAY['draft'::text, 'ordered'::text, 'received'::text, 'cancelled'::text]))),
  CONSTRAINT purchase_orders_pkey PRIMARY KEY (id)
);

-- Table: public.quote_snapshots
CREATE TABLE public.quote_snapshots (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  user_id uuid NOT NULL,
  cart_id uuid,
  store_id uuid,
  zone_id uuid,
  vertical text NOT NULL,
  fee_rule_version integer NOT NULL DEFAULT 1,
  tax_rule_version text NOT NULL DEFAULT 'gst-pending-ca-review'::text,
  cancellation_policy_version text NOT NULL DEFAULT 'cancel-v1'::text,
  distance_km numeric NOT NULL DEFAULT 0,
  distance_basis text NOT NULL DEFAULT 'straight_line'::text,
  total_paise bigint NOT NULL,
  lines jsonb NOT NULL DEFAULT '[]'::jsonb,
  expires_at timestamp with time zone NOT NULL,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT quote_snapshots_total_paise_check CHECK ((total_paise >= 0)),
  CONSTRAINT quote_snapshots_pkey PRIMARY KEY (id)
);

-- Table: public.reconciliation_items
CREATE TABLE public.reconciliation_items (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  run_id uuid NOT NULL,
  entity_type text NOT NULL,
  entity_id text NOT NULL,
  issue_type text NOT NULL,
  internal_amount_paise bigint,
  external_amount_paise bigint,
  status text NOT NULL DEFAULT 'open'::text,
  resolution_note text,
  resolved_by uuid,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT reconciliation_items_pkey PRIMARY KEY (id)
);

-- Table: public.reconciliation_runs
CREATE TABLE public.reconciliation_runs (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  run_type text NOT NULL,
  status text NOT NULL,
  checked_count integer NOT NULL DEFAULT 0,
  mismatch_count integer NOT NULL DEFAULT 0,
  summary jsonb NOT NULL DEFAULT '{}'::jsonb,
  started_at timestamp with time zone NOT NULL DEFAULT now(),
  finished_at timestamp with time zone,
  CONSTRAINT reconciliation_runs_pkey PRIMARY KEY (id)
);

-- Table: public.refund_events
CREATE TABLE public.refund_events (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  refund_id uuid NOT NULL,
  from_status refund_status,
  to_status refund_status NOT NULL,
  note text,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT refund_events_pkey PRIMARY KEY (id)
);

-- Table: public.refunds
CREATE TABLE public.refunds (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  payment_id uuid NOT NULL,
  amount_paise bigint NOT NULL,
  reason text NOT NULL,
  status payment_status NOT NULL DEFAULT 'refund_pending'::payment_status,
  gateway_refund_id text,
  created_by uuid,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  refund_state refund_status NOT NULL DEFAULT 'requested'::refund_status,
  CONSTRAINT refunds_amount_paise_check CHECK ((amount_paise > 0)),
  CONSTRAINT refunds_pkey PRIMARY KEY (id),
  CONSTRAINT refunds_gateway_refund_id_key UNIQUE (gateway_refund_id)
);

-- Table: public.reviews
CREATE TABLE public.reviews (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  user_id uuid NOT NULL,
  order_id uuid,
  booking_id uuid,
  target_type payee_type NOT NULL,
  target_id uuid NOT NULL,
  rating integer NOT NULL,
  comment text,
  reply text,
  published boolean NOT NULL DEFAULT true,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT reviews_check CHECK ((num_nonnulls(order_id, booking_id) = 1)),
  CONSTRAINT reviews_comment_check CHECK ((length(comment) <= 1000)),
  CONSTRAINT reviews_rating_check CHECK (((rating >= 1) AND (rating <= 5))),
  CONSTRAINT reviews_pkey PRIMARY KEY (id),
  CONSTRAINT reviews_booking_id_target_type_key UNIQUE (booking_id, target_type),
  CONSTRAINT reviews_order_id_target_type_key UNIQUE (order_id, target_type)
);

-- Table: public.rider_cash_deposits
CREATE TABLE public.rider_cash_deposits (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  rider_id uuid NOT NULL,
  amount_paise bigint NOT NULL,
  reference text NOT NULL,
  received_by uuid NOT NULL,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT rider_cash_deposits_amount_paise_check CHECK ((amount_paise > 0)),
  CONSTRAINT rider_cash_deposits_pkey PRIMARY KEY (id),
  CONSTRAINT rider_cash_deposits_reference_key UNIQUE (reference)
);

-- Table: public.rider_incentive_progress
CREATE TABLE public.rider_incentive_progress (
  incentive_id uuid NOT NULL,
  rider_id uuid NOT NULL,
  deliveries integer NOT NULL DEFAULT 0,
  online_minutes integer NOT NULL DEFAULT 0,
  rewarded_at timestamp with time zone,
  CONSTRAINT rider_incentive_progress_pkey PRIMARY KEY (incentive_id, rider_id)
);

-- Table: public.rider_incentives
CREATE TABLE public.rider_incentives (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  zone_id uuid,
  title text NOT NULL,
  target_deliveries integer NOT NULL,
  min_online_minutes integer NOT NULL DEFAULT 0,
  reward_paise bigint NOT NULL,
  starts_at timestamp with time zone NOT NULL,
  ends_at timestamp with time zone NOT NULL,
  active boolean NOT NULL DEFAULT true,
  CONSTRAINT rider_incentives_check CHECK ((ends_at > starts_at)),
  CONSTRAINT rider_incentives_reward_paise_check CHECK ((reward_paise > 0)),
  CONSTRAINT rider_incentives_target_deliveries_check CHECK ((target_deliveries > 0)),
  CONSTRAINT rider_incentives_pkey PRIMARY KEY (id)
);

-- Table: public.rider_location_history
CREATE TABLE public.rider_location_history (
  id bigint NOT NULL,
  rider_id uuid NOT NULL,
  order_id uuid,
  location geography NOT NULL,
  recorded_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT rider_location_history_pkey PRIMARY KEY (id)
);

-- Table: public.rider_locations
CREATE TABLE public.rider_locations (
  rider_id uuid NOT NULL,
  location geography NOT NULL,
  heading real,
  speed_kmh real,
  accuracy_m real,
  battery_pct integer,
  updated_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT rider_locations_pkey PRIMARY KEY (rider_id)
);

-- Table: public.rider_private
CREATE TABLE public.rider_private (
  rider_id uuid NOT NULL,
  license_no text,
  bank_account_masked text,
  payout_provider_ref text,
  documents jsonb NOT NULL DEFAULT '[]'::jsonb,
  updated_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT rider_private_pkey PRIMARY KEY (rider_id)
);

-- Table: public.rider_shifts
CREATE TABLE public.rider_shifts (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  rider_id uuid NOT NULL,
  started_at timestamp with time zone NOT NULL DEFAULT now(),
  ended_at timestamp with time zone,
  CONSTRAINT rider_shifts_pkey PRIMARY KEY (id)
);

-- Table: public.riders
CREATE TABLE public.riders (
  id uuid NOT NULL,
  zone_id uuid NOT NULL,
  vehicle_type text NOT NULL,
  vehicle_no text,
  status approval_status NOT NULL DEFAULT 'pending'::approval_status,
  availability rider_availability NOT NULL DEFAULT 'offline'::rider_availability,
  cash_in_hand_paise bigint NOT NULL DEFAULT 0,
  cash_limit_paise bigint NOT NULL DEFAULT 300000,
  rating numeric NOT NULL DEFAULT 0,
  rating_count integer NOT NULL DEFAULT 0,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  updated_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT riders_cash_in_hand_paise_check CHECK ((cash_in_hand_paise >= 0)),
  CONSTRAINT riders_vehicle_type_check CHECK ((vehicle_type = ANY (ARRAY['bike'::text, 'scooter'::text, 'ev'::text, 'bicycle'::text]))),
  CONSTRAINT riders_pkey PRIMARY KEY (id)
);

-- Table: public.role_change_requests
CREATE TABLE public.role_change_requests (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  target_user_id uuid NOT NULL,
  role text NOT NULL,
  action text NOT NULL,
  reason text NOT NULL,
  requested_by uuid NOT NULL,
  approved_by uuid,
  status text NOT NULL DEFAULT 'pending'::text,
  decided_at timestamp with time zone,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT role_change_requests_action_check CHECK ((action = ANY (ARRAY['grant'::text, 'revoke'::text]))),
  CONSTRAINT role_change_requests_check CHECK (((approved_by IS NULL) OR (approved_by <> requested_by))),
  CONSTRAINT role_change_requests_status_check CHECK ((status = ANY (ARRAY['pending'::text, 'approved'::text, 'rejected'::text, 'cancelled'::text]))),
  CONSTRAINT role_change_requests_pkey PRIMARY KEY (id)
);

-- Table: public.role_grant_audit
CREATE TABLE public.role_grant_audit (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  target_user_id uuid NOT NULL,
  role text NOT NULL,
  action text NOT NULL,
  grantor_id uuid,
  approver_id uuid,
  reason text NOT NULL,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT role_grant_audit_pkey PRIMARY KEY (id)
);

-- Table: public.service_job_materials
CREATE TABLE public.service_job_materials (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  booking_id uuid NOT NULL,
  provider_id uuid NOT NULL,
  description text NOT NULL,
  qty integer NOT NULL DEFAULT 1,
  unit_cost_paise bigint NOT NULL,
  total_cost_paise bigint NOT NULL,
  status text NOT NULL DEFAULT 'requested'::text,
  customer_responded_at timestamp with time zone,
  acceptance_proof text,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT service_job_materials_qty_check CHECK (((qty >= 1) AND (qty <= 50))),
  CONSTRAINT service_job_materials_status_check CHECK ((status = ANY (ARRAY['requested'::text, 'approved'::text, 'rejected'::text, 'cancelled'::text]))),
  CONSTRAINT service_job_materials_total_cost_paise_check CHECK ((total_cost_paise > 0)),
  CONSTRAINT service_job_materials_unit_cost_paise_check CHECK ((unit_cost_paise > 0)),
  CONSTRAINT service_job_materials_pkey PRIMARY KEY (id)
);

-- Table: public.service_packages
CREATE TABLE public.service_packages (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  category_id uuid NOT NULL,
  name text NOT NULL,
  description text,
  image_url text,
  price_paise bigint NOT NULL,
  mrp_paise bigint NOT NULL,
  tax_pct numeric NOT NULL DEFAULT 18,
  duration_minutes integer NOT NULL,
  active boolean NOT NULL DEFAULT true,
  sort_order integer NOT NULL DEFAULT 0,
  warranty_days integer NOT NULL DEFAULT 0,
  sac_code text,
  CONSTRAINT service_packages_check CHECK ((mrp_paise >= price_paise)),
  CONSTRAINT service_packages_duration_minutes_check CHECK (((duration_minutes >= 15) AND (duration_minutes <= 600))),
  CONSTRAINT service_packages_price_paise_check CHECK ((price_paise > 0)),
  CONSTRAINT service_packages_warranty_days_check CHECK ((warranty_days >= 0)),
  CONSTRAINT service_packages_pkey PRIMARY KEY (id)
);

-- Table: public.service_zones
CREATE TABLE public.service_zones (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  name text NOT NULL,
  city text NOT NULL,
  state text NOT NULL DEFAULT 'Odisha'::text,
  pincodes text[] NOT NULL DEFAULT '{}'::text[],
  center geography NOT NULL,
  radius_km numeric NOT NULL,
  surge_multiplier numeric NOT NULL DEFAULT 1,
  active boolean NOT NULL DEFAULT true,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  updated_at timestamp with time zone NOT NULL DEFAULT now(),
  boundary geography,
  CONSTRAINT service_zones_radius_km_check CHECK ((radius_km > (0)::numeric)),
  CONSTRAINT service_zones_surge_multiplier_check CHECK (((surge_multiplier >= (1)::numeric) AND (surge_multiplier <= (3)::numeric))),
  CONSTRAINT service_zones_pkey PRIMARY KEY (id)
);

-- Table: public.storage_access_logs
CREATE TABLE public.storage_access_logs (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  actor_id uuid,
  bucket text NOT NULL,
  object_path text NOT NULL,
  action text NOT NULL,
  reason text,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT storage_access_logs_pkey PRIMARY KEY (id)
);

-- Table: public.store_calendar_exceptions
CREATE TABLE public.store_calendar_exceptions (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  store_id uuid NOT NULL,
  exception_date date NOT NULL,
  is_closed boolean NOT NULL DEFAULT true,
  opens time without time zone,
  closes time without time zone,
  reason text NOT NULL DEFAULT ''::text,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT store_calendar_exceptions_pkey PRIMARY KEY (id),
  CONSTRAINT store_calendar_exceptions_store_id_exception_date_key UNIQUE (store_id, exception_date)
);

-- Table: public.store_cuisines
CREATE TABLE public.store_cuisines (
  store_id uuid NOT NULL,
  cuisine_id uuid NOT NULL,
  CONSTRAINT store_cuisines_pkey PRIMARY KEY (store_id, cuisine_id)
);

-- Table: public.store_hours
CREATE TABLE public.store_hours (
  store_id uuid NOT NULL,
  day_of_week smallint NOT NULL,
  opens time without time zone NOT NULL,
  closes time without time zone NOT NULL,
  CONSTRAINT store_hours_day_of_week_check CHECK (((day_of_week >= 0) AND (day_of_week <= 6))),
  CONSTRAINT store_hours_pkey PRIMARY KEY (store_id, day_of_week, opens)
);

-- Table: public.store_private
CREATE TABLE public.store_private (
  store_id uuid NOT NULL,
  fssai_no text,
  gstin text,
  pan text,
  bank_account_masked text,
  payout_provider_ref text,
  documents jsonb NOT NULL DEFAULT '[]'::jsonb,
  updated_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT store_private_pkey PRIMARY KEY (store_id)
);

-- Table: public.store_staff
CREATE TABLE public.store_staff (
  store_id uuid NOT NULL,
  user_id uuid NOT NULL,
  role text NOT NULL,
  permissions text[] NOT NULL DEFAULT '{orders}'::text[],
  active boolean NOT NULL DEFAULT true,
  CONSTRAINT store_staff_role_check CHECK ((role = ANY (ARRAY['manager'::text, 'chef'::text, 'packer'::text, 'cashier'::text]))),
  CONSTRAINT store_staff_pkey PRIMARY KEY (store_id, user_id)
);

-- Table: public.stores
CREATE TABLE public.stores (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  owner_id uuid NOT NULL,
  zone_id uuid NOT NULL,
  vertical vertical NOT NULL,
  name text NOT NULL,
  tagline text,
  logo_url text,
  cover_url text,
  phone text NOT NULL,
  address text NOT NULL,
  city text NOT NULL,
  pincode text NOT NULL,
  location geography NOT NULL,
  delivery_radius_km numeric NOT NULL DEFAULT 6,
  min_order_paise bigint NOT NULL DEFAULT 0,
  packing_fee_paise bigint NOT NULL DEFAULT 0,
  avg_prep_minutes integer NOT NULL DEFAULT 20,
  veg_only boolean NOT NULL DEFAULT false,
  is_open boolean NOT NULL DEFAULT false,
  accepting_orders boolean NOT NULL DEFAULT true,
  commission_pct numeric NOT NULL DEFAULT 18,
  status approval_status NOT NULL DEFAULT 'pending'::approval_status,
  rating numeric NOT NULL DEFAULT 0,
  rating_count integer NOT NULL DEFAULT 0,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  updated_at timestamp with time zone NOT NULL DEFAULT now(),
  cost_for_two_paise bigint,
  CONSTRAINT stores_commission_pct_check CHECK (((commission_pct >= (0)::numeric) AND (commission_pct <= (60)::numeric))),
  CONSTRAINT stores_cost_for_two_paise_check CHECK ((cost_for_two_paise >= 0)),
  CONSTRAINT stores_packing_fee_paise_check CHECK ((packing_fee_paise >= 0)),
  CONSTRAINT stores_vertical_check CHECK ((vertical = ANY (ARRAY['food'::vertical, 'grocery'::vertical]))),
  CONSTRAINT stores_pkey PRIMARY KEY (id)
);

-- Table: public.substitution_requests
CREATE TABLE public.substitution_requests (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  order_id uuid NOT NULL,
  order_item_id uuid NOT NULL,
  substitute_item_id uuid NOT NULL,
  price_diff_paise bigint NOT NULL DEFAULT 0,
  status text NOT NULL DEFAULT 'pending'::text,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT substitution_requests_status_check CHECK ((status = ANY (ARRAY['pending'::text, 'accepted'::text, 'declined'::text, 'expired'::text]))),
  CONSTRAINT substitution_requests_pkey PRIMARY KEY (id)
);

-- Table: public.suppliers
CREATE TABLE public.suppliers (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  store_id uuid NOT NULL,
  name text NOT NULL,
  phone text,
  gstin text,
  CONSTRAINT suppliers_pkey PRIMARY KEY (id)
);

-- Table: public.support_tickets
CREATE TABLE public.support_tickets (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  user_id uuid NOT NULL,
  order_id uuid,
  booking_id uuid,
  category text NOT NULL,
  subject text NOT NULL,
  status ticket_status NOT NULL DEFAULT 'open'::ticket_status,
  assigned_to uuid,
  resolution text,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  updated_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT support_tickets_category_check CHECK ((category = ANY (ARRAY['missing_item'::text, 'late'::text, 'quality'::text, 'payment'::text, 'refund'::text, 'safety'::text, 'other'::text]))),
  CONSTRAINT support_tickets_pkey PRIMARY KEY (id)
);

-- Table: public.surge_rules
CREATE TABLE public.surge_rules (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  zone_id uuid NOT NULL,
  day_of_week smallint,
  starts time without time zone NOT NULL,
  ends time without time zone NOT NULL,
  multiplier numeric NOT NULL,
  active boolean NOT NULL DEFAULT true,
  CONSTRAINT surge_rules_check CHECK ((ends > starts)),
  CONSTRAINT surge_rules_day_of_week_check CHECK (((day_of_week >= 0) AND (day_of_week <= 6))),
  CONSTRAINT surge_rules_multiplier_check CHECK (((multiplier >= (1)::numeric) AND (multiplier <= (3)::numeric))),
  CONSTRAINT surge_rules_pkey PRIMARY KEY (id)
);

-- Table: public.ticket_messages
CREATE TABLE public.ticket_messages (
  id bigint NOT NULL,
  ticket_id uuid NOT NULL,
  sender_id uuid NOT NULL,
  body text NOT NULL,
  attachment_path text,
  client_id uuid UNIQUE, -- migration 20261226124109_customer_state_details.sql (applied to live Supabase)
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT ticket_messages_body_check CHECK ((length(body) <= 4000)),
  CONSTRAINT ticket_messages_pkey PRIMARY KEY (id)
);

-- Table: public.user_roles
CREATE TABLE public.user_roles (
  user_id uuid NOT NULL,
  role app_role NOT NULL,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT user_roles_pkey PRIMARY KEY (user_id, role)
);

-- Table: public.app_refresh_tokens
CREATE TABLE IF NOT EXISTS public.app_refresh_tokens (
  id uuid PRIMARY KEY,
  user_id uuid NOT NULL,
  token_hash text NOT NULL UNIQUE,
  expires_at timestamptz NOT NULL,
  revoked_at timestamptz,
  created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_app_refresh_tokens_user_id
  ON public.app_refresh_tokens (user_id);

CREATE INDEX IF NOT EXISTS idx_app_refresh_tokens_active
  ON public.app_refresh_tokens (token_hash)
  WHERE revoked_at IS NULL;

ALTER TABLE public.app_refresh_tokens ENABLE ROW LEVEL SECURITY;
REVOKE ALL ON TABLE public.app_refresh_tokens FROM anon, authenticated;

-- Table: public.wallet_ledger
CREATE TABLE public.wallet_ledger (
  id bigint NOT NULL,
  user_id uuid NOT NULL,
  asset text NOT NULL,
  type ledger_type NOT NULL,
  amount bigint NOT NULL,
  balance_after bigint NOT NULL,
  reference_id uuid,
  client_id uuid UNIQUE, -- migration 20261226124109_customer_state_details.sql (applied to live Supabase)
  idempotency_key text NOT NULL,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT wallet_ledger_amount_check CHECK ((amount <> 0)),
  CONSTRAINT wallet_ledger_asset_check CHECK ((asset = ANY (ARRAY['money'::text, 'coin'::text]))),
  CONSTRAINT wallet_ledger_pkey PRIMARY KEY (id),
  CONSTRAINT wallet_ledger_idempotency_key_key UNIQUE (idempotency_key)
);

-- Table: public.wallet_topup_intents
CREATE TABLE public.wallet_topup_intents (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  user_id uuid NOT NULL,
  idempotency_key text NOT NULL,
  amount_paise bigint NOT NULL,
  currency text NOT NULL DEFAULT 'INR'::text,
  status text NOT NULL DEFAULT 'pending'::text,
  credited_at timestamp with time zone,
  expires_at timestamp with time zone NOT NULL,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT wallet_topup_intents_amount_paise_check CHECK (((amount_paise >= 1000) AND (amount_paise <= 1000000))),
  CONSTRAINT wallet_topup_intents_currency_check CHECK ((currency = 'INR'::text)),
  CONSTRAINT wallet_topup_intents_pkey PRIMARY KEY (id),
  CONSTRAINT wallet_topup_intents_user_id_idempotency_key_key UNIQUE (user_id, idempotency_key)
);

-- Table: public.wallets
CREATE TABLE public.wallets (
  user_id uuid NOT NULL,
  balance_paise bigint NOT NULL DEFAULT 0,
  coins bigint NOT NULL DEFAULT 0,
  updated_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT wallets_balance_paise_check CHECK ((balance_paise >= 0)),
  CONSTRAINT wallets_coins_check CHECK ((coins >= 0)),
  CONSTRAINT wallets_pkey PRIMARY KEY (user_id)
);

-- Table: public.warranty_claims
CREATE TABLE public.warranty_claims (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  booking_id uuid NOT NULL,
  description text NOT NULL,
  status text NOT NULL DEFAULT 'open'::text,
  resolution text,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT warranty_claims_status_check CHECK ((status = ANY (ARRAY['open'::text, 'approved'::text, 'rejected'::text, 'resolved'::text]))),
  CONSTRAINT warranty_claims_pkey PRIMARY KEY (id)
);

-- Table: public.webhook_events
CREATE TABLE public.webhook_events (
  event_id text NOT NULL,
  provider text NOT NULL,
  payload jsonb NOT NULL,
  received_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT webhook_events_pkey PRIMARY KEY (event_id)
);

-- Table: public.home_headers
-- Server-driven home screen header / theme configuration.
-- Backend resolves per vertical + zone + schedule. No client RLS policies.
CREATE TABLE public.home_headers (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  vertical public.vertical NOT NULL,
  zone_id uuid REFERENCES public.service_zones(id),
  name text NOT NULL,
  config jsonb NOT NULL,
  schema_version integer NOT NULL DEFAULT 1,
  priority integer NOT NULL DEFAULT 0,
  starts_at timestamp with time zone,
  ends_at timestamp with time zone,
  active boolean NOT NULL DEFAULT false,
  updated_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT home_headers_schedule_check CHECK ((ends_at IS NULL OR starts_at IS NULL OR ends_at > starts_at)),
  CONSTRAINT home_headers_pkey PRIMARY KEY (id)
);

ALTER TABLE public.home_headers ENABLE ROW LEVEL SECURITY;
REVOKE ALL ON TABLE public.home_headers FROM anon, authenticated;

-- Table: public.partner_applications
-- Live Supabase migration: 20261226120208_create_partner_applications
CREATE TABLE IF NOT EXISTS public.partner_applications (
  id uuid NOT NULL DEFAULT gen_random_uuid(),
  role text NOT NULL,
  contact_name text NOT NULL,
  phone text NOT NULL,
  business_name text,
  area text NOT NULL,
  detail text,
  licence_no text,
  consent boolean NOT NULL,
  status text NOT NULL DEFAULT 'pending'::text,
  created_at timestamp with time zone NOT NULL DEFAULT now(),
  CONSTRAINT partner_applications_area_check CHECK (((char_length(area) >= 2) AND (char_length(area) <= 200))),
  CONSTRAINT partner_applications_business_name_check CHECK ((char_length(business_name) <= 120)),
  CONSTRAINT partner_applications_consent_check CHECK (consent),
  CONSTRAINT partner_applications_contact_name_check CHECK (((char_length(contact_name) >= 2) AND (char_length(contact_name) <= 80))),
  CONSTRAINT partner_applications_detail_check CHECK ((char_length(detail) <= 120)),
  CONSTRAINT partner_applications_licence_no_check CHECK ((char_length(licence_no) <= 40)),
  CONSTRAINT partner_applications_phone_check CHECK ((phone ~ '^[6-9][0-9]{9}$'::text)),
  CONSTRAINT partner_applications_phone_role_key UNIQUE (phone, role),
  CONSTRAINT partner_applications_pkey PRIMARY KEY (id),
  CONSTRAINT partner_applications_role_check CHECK ((role = ANY (ARRAY['restaurant'::text, 'seller'::text, 'rider'::text]))),
  CONSTRAINT partner_applications_status_check CHECK ((status = ANY (ARRAY['pending'::text, 'approved'::text, 'rejected'::text])))
);

ALTER TABLE public.partner_applications ENABLE ROW LEVEL SECURITY;

-- Table: public.customer_state_details
-- Private application fields with no column in marketplace tables (backend DB connection only).
-- Added by migration 20261226124109_customer_state_details.sql (applied to live Supabase).
CREATE TABLE IF NOT EXISTS public.customer_state_details (
  collection text NOT NULL,
  record_key text NOT NULL,
  payload jsonb NOT NULL,
  CONSTRAINT customer_state_details_pkey PRIMARY KEY (collection, record_key)
);

ALTER TABLE public.customer_state_details ENABLE ROW LEVEL SECURITY;
REVOKE ALL ON TABLE public.customer_state_details FROM public, anon, authenticated;

-- ============================================================================
-- 3. FOREIGN KEY CONSTRAINTS
-- ============================================================================
ALTER TABLE public.addon_groups ADD CONSTRAINT addon_groups_item_id_fkey FOREIGN KEY (item_id) REFERENCES items(id) ON DELETE CASCADE;
ALTER TABLE public.addresses ADD CONSTRAINT addresses_user_id_fkey FOREIGN KEY (user_id) REFERENCES profiles(id) ON DELETE CASCADE;
ALTER TABLE public.banners ADD CONSTRAINT banners_zone_id_fkey FOREIGN KEY (zone_id) REFERENCES service_zones(id);
ALTER TABLE public.booking_events ADD CONSTRAINT booking_events_booking_id_fkey FOREIGN KEY (booking_id) REFERENCES bookings(id) ON DELETE CASCADE;
ALTER TABLE public.booking_otps ADD CONSTRAINT booking_otps_booking_id_fkey FOREIGN KEY (booking_id) REFERENCES bookings(id) ON DELETE CASCADE;
ALTER TABLE public.booking_reschedules ADD CONSTRAINT booking_reschedules_booking_id_fkey FOREIGN KEY (booking_id) REFERENCES bookings(id);
ALTER TABLE public.booking_reschedules ADD CONSTRAINT booking_reschedules_requested_by_fkey FOREIGN KEY (requested_by) REFERENCES profiles(id);
ALTER TABLE public.bookings ADD CONSTRAINT bookings_package_id_fkey FOREIGN KEY (package_id) REFERENCES service_packages(id);
ALTER TABLE public.bookings ADD CONSTRAINT bookings_provider_id_fkey FOREIGN KEY (provider_id) REFERENCES providers(id);
ALTER TABLE public.bookings ADD CONSTRAINT bookings_user_id_fkey FOREIGN KEY (user_id) REFERENCES profiles(id);
ALTER TABLE public.campaigns ADD CONSTRAINT campaigns_coupon_id_fkey FOREIGN KEY (coupon_id) REFERENCES coupons(id);
ALTER TABLE public.campaigns ADD CONSTRAINT campaigns_template_id_fkey FOREIGN KEY (template_id) REFERENCES notification_templates(id);
ALTER TABLE public.campaigns ADD CONSTRAINT campaigns_zone_id_fkey FOREIGN KEY (zone_id) REFERENCES service_zones(id);
ALTER TABLE public.cancellation_policies ADD CONSTRAINT cancellation_policies_store_id_fkey FOREIGN KEY (store_id) REFERENCES stores(id);
ALTER TABLE public.cart_items ADD CONSTRAINT cart_items_cart_id_fkey FOREIGN KEY (cart_id) REFERENCES carts(id) ON DELETE CASCADE;
ALTER TABLE public.cart_items ADD CONSTRAINT cart_items_item_id_fkey FOREIGN KEY (item_id) REFERENCES items(id) ON DELETE CASCADE;
ALTER TABLE public.cart_items ADD CONSTRAINT cart_items_variant_id_fkey FOREIGN KEY (variant_id) REFERENCES item_variants(id) ON DELETE CASCADE;
ALTER TABLE public.carts ADD CONSTRAINT carts_store_id_fkey FOREIGN KEY (store_id) REFERENCES stores(id) ON DELETE CASCADE;
ALTER TABLE public.carts ADD CONSTRAINT carts_user_id_fkey FOREIGN KEY (user_id) REFERENCES profiles(id) ON DELETE CASCADE;
ALTER TABLE public.cash_collections ADD CONSTRAINT cash_collections_booking_id_fkey FOREIGN KEY (booking_id) REFERENCES bookings(id) ON DELETE CASCADE;
ALTER TABLE public.cash_collections ADD CONSTRAINT cash_collections_collector_id_fkey FOREIGN KEY (collector_id) REFERENCES profiles(id);
ALTER TABLE public.cash_collections ADD CONSTRAINT cash_collections_order_id_fkey FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE;
ALTER TABLE public.cash_collections ADD CONSTRAINT cash_collections_verified_by_fkey FOREIGN KEY (verified_by) REFERENCES profiles(id);
ALTER TABLE public.categories ADD CONSTRAINT categories_parent_id_fkey FOREIGN KEY (parent_id) REFERENCES categories(id) ON DELETE RESTRICT;
ALTER TABLE public.commission_rules ADD CONSTRAINT commission_rules_store_id_fkey FOREIGN KEY (store_id) REFERENCES stores(id);
ALTER TABLE public.commission_rules ADD CONSTRAINT commission_rules_zone_id_fkey FOREIGN KEY (zone_id) REFERENCES service_zones(id);
ALTER TABLE public.consent_records ADD CONSTRAINT consent_records_user_id_fkey FOREIGN KEY (user_id) REFERENCES profiles(id) ON DELETE CASCADE;
ALTER TABLE public.coupons ADD CONSTRAINT coupons_store_id_fkey FOREIGN KEY (store_id) REFERENCES stores(id);
ALTER TABLE public.delivery_assignments ADD CONSTRAINT delivery_assignments_order_id_fkey FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE;
ALTER TABLE public.delivery_assignments ADD CONSTRAINT delivery_assignments_rider_id_fkey FOREIGN KEY (rider_id) REFERENCES riders(id);
ALTER TABLE public.device_tokens ADD CONSTRAINT device_tokens_user_id_fkey FOREIGN KEY (user_id) REFERENCES profiles(id) ON DELETE CASCADE;
ALTER TABLE public.earnings ADD CONSTRAINT earnings_booking_id_fkey FOREIGN KEY (booking_id) REFERENCES bookings(id);
ALTER TABLE public.earnings ADD CONSTRAINT earnings_order_id_fkey FOREIGN KEY (order_id) REFERENCES orders(id);
ALTER TABLE public.earnings ADD CONSTRAINT earnings_payout_id_fkey FOREIGN KEY (payout_id) REFERENCES payouts(id);
ALTER TABLE public.emergency_pauses ADD CONSTRAINT emergency_pauses_paused_by_fkey FOREIGN KEY (paused_by) REFERENCES profiles(id);
ALTER TABLE public.emergency_pauses ADD CONSTRAINT emergency_pauses_resumed_by_fkey FOREIGN KEY (resumed_by) REFERENCES profiles(id);
ALTER TABLE public.favorites ADD CONSTRAINT favorites_store_id_fkey FOREIGN KEY (store_id) REFERENCES stores(id) ON DELETE CASCADE;
ALTER TABLE public.favorites ADD CONSTRAINT favorites_user_id_fkey FOREIGN KEY (user_id) REFERENCES profiles(id) ON DELETE CASCADE;
ALTER TABLE public.fraud_signals ADD CONSTRAINT fraud_signals_reviewed_by_fkey FOREIGN KEY (reviewed_by) REFERENCES profiles(id);
ALTER TABLE public.fraud_signals ADD CONSTRAINT fraud_signals_user_id_fkey FOREIGN KEY (user_id) REFERENCES profiles(id);
ALTER TABLE public.incident_records ADD CONSTRAINT incident_records_commander_id_fkey FOREIGN KEY (commander_id) REFERENCES profiles(id);
ALTER TABLE public.incident_records ADD CONSTRAINT incident_records_reported_by_fkey FOREIGN KEY (reported_by) REFERENCES profiles(id);
ALTER TABLE public.inventory_movements ADD CONSTRAINT inventory_movements_item_id_fkey FOREIGN KEY (item_id) REFERENCES items(id);
ALTER TABLE public.inventory_movements ADD CONSTRAINT inventory_movements_variant_id_fkey FOREIGN KEY (variant_id) REFERENCES item_variants(id);
ALTER TABLE public.invoices ADD CONSTRAINT invoices_booking_id_fkey FOREIGN KEY (booking_id) REFERENCES bookings(id);
ALTER TABLE public.invoices ADD CONSTRAINT invoices_order_id_fkey FOREIGN KEY (order_id) REFERENCES orders(id);
ALTER TABLE public.invoices ADD CONSTRAINT invoices_user_id_fkey FOREIGN KEY (user_id) REFERENCES profiles(id);
ALTER TABLE public.item_addons ADD CONSTRAINT item_addons_group_id_fkey FOREIGN KEY (group_id) REFERENCES addon_groups(id) ON DELETE CASCADE;
ALTER TABLE public.item_addons ADD CONSTRAINT item_addons_item_id_fkey FOREIGN KEY (item_id) REFERENCES items(id) ON DELETE CASCADE;
ALTER TABLE public.item_batches ADD CONSTRAINT item_batches_item_id_fkey FOREIGN KEY (item_id) REFERENCES items(id) ON DELETE CASCADE;
ALTER TABLE public.item_variants ADD CONSTRAINT item_variants_item_id_fkey FOREIGN KEY (item_id) REFERENCES items(id) ON DELETE CASCADE;
ALTER TABLE public.items ADD CONSTRAINT items_category_id_fkey FOREIGN KEY (category_id) REFERENCES categories(id);
ALTER TABLE public.items ADD CONSTRAINT items_menu_section_id_fkey FOREIGN KEY (menu_section_id) REFERENCES menu_sections(id) ON DELETE SET NULL;
ALTER TABLE public.items ADD CONSTRAINT items_store_id_fkey FOREIGN KEY (store_id) REFERENCES stores(id) ON DELETE CASCADE;
ALTER TABLE public.media_assets ADD CONSTRAINT media_assets_owner_id_fkey FOREIGN KEY (owner_id) REFERENCES profiles(id) ON DELETE CASCADE;
ALTER TABLE public.menu_sections ADD CONSTRAINT menu_sections_store_id_fkey FOREIGN KEY (store_id) REFERENCES stores(id) ON DELETE CASCADE;
ALTER TABLE public.notifications ADD CONSTRAINT notifications_user_id_fkey FOREIGN KEY (user_id) REFERENCES profiles(id) ON DELETE CASCADE;
ALTER TABLE public.order_adjustments ADD CONSTRAINT order_adjustments_created_by_fkey FOREIGN KEY (created_by) REFERENCES profiles(id);
ALTER TABLE public.order_adjustments ADD CONSTRAINT order_adjustments_order_id_fkey FOREIGN KEY (order_id) REFERENCES orders(id);
ALTER TABLE public.order_adjustments ADD CONSTRAINT order_adjustments_order_item_id_fkey FOREIGN KEY (order_item_id) REFERENCES order_items(id);
ALTER TABLE public.order_events ADD CONSTRAINT order_events_order_id_fkey FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE;
ALTER TABLE public.order_items ADD CONSTRAINT order_items_item_id_fkey FOREIGN KEY (item_id) REFERENCES items(id);
ALTER TABLE public.order_items ADD CONSTRAINT order_items_order_id_fkey FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE;
ALTER TABLE public.order_items ADD CONSTRAINT order_items_variant_id_fkey FOREIGN KEY (variant_id) REFERENCES item_variants(id);
ALTER TABLE public.order_otps ADD CONSTRAINT order_otps_order_id_fkey FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE;
ALTER TABLE public.orders ADD CONSTRAINT orders_coupon_id_fkey FOREIGN KEY (coupon_id) REFERENCES coupons(id);
ALTER TABLE public.orders ADD CONSTRAINT orders_rider_id_fkey FOREIGN KEY (rider_id) REFERENCES riders(id);
ALTER TABLE public.orders ADD CONSTRAINT orders_store_id_fkey FOREIGN KEY (store_id) REFERENCES stores(id);
ALTER TABLE public.orders ADD CONSTRAINT orders_user_id_fkey FOREIGN KEY (user_id) REFERENCES profiles(id);
ALTER TABLE public.orders ADD CONSTRAINT orders_zone_id_fkey FOREIGN KEY (zone_id) REFERENCES service_zones(id);
ALTER TABLE public.payee_bank_accounts ADD CONSTRAINT payee_bank_accounts_verified_by_fkey FOREIGN KEY (verified_by) REFERENCES profiles(id);
ALTER TABLE public.payments ADD CONSTRAINT payments_booking_id_fkey FOREIGN KEY (booking_id) REFERENCES bookings(id);
ALTER TABLE public.payments ADD CONSTRAINT payments_order_id_fkey FOREIGN KEY (order_id) REFERENCES orders(id);
ALTER TABLE public.payments ADD CONSTRAINT payments_user_id_fkey FOREIGN KEY (user_id) REFERENCES profiles(id);
ALTER TABLE public.payout_adjustments ADD CONSTRAINT payout_adjustments_created_by_fkey FOREIGN KEY (created_by) REFERENCES profiles(id);
ALTER TABLE public.payout_adjustments ADD CONSTRAINT payout_adjustments_payout_id_fkey FOREIGN KEY (payout_id) REFERENCES payouts(id);
ALTER TABLE public.payout_approvals ADD CONSTRAINT payout_approvals_actor_id_fkey FOREIGN KEY (actor_id) REFERENCES profiles(id);
ALTER TABLE public.payout_approvals ADD CONSTRAINT payout_approvals_payout_id_fkey FOREIGN KEY (payout_id) REFERENCES payouts(id) ON DELETE CASCADE;
ALTER TABLE public.platform_ledger ADD CONSTRAINT platform_ledger_booking_id_fkey FOREIGN KEY (booking_id) REFERENCES bookings(id);
ALTER TABLE public.platform_ledger ADD CONSTRAINT platform_ledger_created_by_fkey FOREIGN KEY (created_by) REFERENCES profiles(id);
ALTER TABLE public.platform_ledger ADD CONSTRAINT platform_ledger_order_id_fkey FOREIGN KEY (order_id) REFERENCES orders(id);
ALTER TABLE public.privacy_requests ADD CONSTRAINT privacy_requests_handled_by_fkey FOREIGN KEY (handled_by) REFERENCES profiles(id);
ALTER TABLE public.privacy_requests ADD CONSTRAINT privacy_requests_user_id_fkey FOREIGN KEY (user_id) REFERENCES profiles(id) ON DELETE CASCADE;
ALTER TABLE public.profiles ADD CONSTRAINT profiles_id_fkey FOREIGN KEY (id) REFERENCES auth.users(id) ON DELETE CASCADE;
ALTER TABLE public.profiles ADD CONSTRAINT profiles_referred_by_fkey FOREIGN KEY (referred_by) REFERENCES profiles(id);
ALTER TABLE public.provider_availability ADD CONSTRAINT provider_availability_provider_id_fkey FOREIGN KEY (provider_id) REFERENCES providers(id) ON DELETE CASCADE;
ALTER TABLE public.provider_packages ADD CONSTRAINT provider_packages_package_id_fkey FOREIGN KEY (package_id) REFERENCES service_packages(id) ON DELETE CASCADE;
ALTER TABLE public.provider_packages ADD CONSTRAINT provider_packages_provider_id_fkey FOREIGN KEY (provider_id) REFERENCES providers(id) ON DELETE CASCADE;
ALTER TABLE public.provider_private ADD CONSTRAINT provider_private_provider_id_fkey FOREIGN KEY (provider_id) REFERENCES providers(id) ON DELETE CASCADE;
ALTER TABLE public.provider_time_off ADD CONSTRAINT provider_time_off_provider_id_fkey FOREIGN KEY (provider_id) REFERENCES providers(id) ON DELETE CASCADE;
ALTER TABLE public.providers ADD CONSTRAINT providers_id_fkey FOREIGN KEY (id) REFERENCES profiles(id) ON DELETE RESTRICT;
ALTER TABLE public.providers ADD CONSTRAINT providers_zone_id_fkey FOREIGN KEY (zone_id) REFERENCES service_zones(id);
ALTER TABLE public.purchase_order_items ADD CONSTRAINT purchase_order_items_item_id_fkey FOREIGN KEY (item_id) REFERENCES items(id);
ALTER TABLE public.purchase_order_items ADD CONSTRAINT purchase_order_items_purchase_order_id_fkey FOREIGN KEY (purchase_order_id) REFERENCES purchase_orders(id) ON DELETE CASCADE;
ALTER TABLE public.purchase_orders ADD CONSTRAINT purchase_orders_store_id_fkey FOREIGN KEY (store_id) REFERENCES stores(id);
ALTER TABLE public.purchase_orders ADD CONSTRAINT purchase_orders_supplier_id_fkey FOREIGN KEY (supplier_id) REFERENCES suppliers(id);
ALTER TABLE public.quote_snapshots ADD CONSTRAINT quote_snapshots_user_id_fkey FOREIGN KEY (user_id) REFERENCES profiles(id) ON DELETE CASCADE;
ALTER TABLE public.reconciliation_items ADD CONSTRAINT reconciliation_items_resolved_by_fkey FOREIGN KEY (resolved_by) REFERENCES profiles(id);
ALTER TABLE public.reconciliation_items ADD CONSTRAINT reconciliation_items_run_id_fkey FOREIGN KEY (run_id) REFERENCES reconciliation_runs(id) ON DELETE CASCADE;
ALTER TABLE public.refund_events ADD CONSTRAINT refund_events_refund_id_fkey FOREIGN KEY (refund_id) REFERENCES refunds(id) ON DELETE CASCADE;
ALTER TABLE public.refunds ADD CONSTRAINT refunds_payment_id_fkey FOREIGN KEY (payment_id) REFERENCES payments(id);
ALTER TABLE public.reviews ADD CONSTRAINT reviews_booking_id_fkey FOREIGN KEY (booking_id) REFERENCES bookings(id);
ALTER TABLE public.reviews ADD CONSTRAINT reviews_order_id_fkey FOREIGN KEY (order_id) REFERENCES orders(id);
ALTER TABLE public.reviews ADD CONSTRAINT reviews_user_id_fkey FOREIGN KEY (user_id) REFERENCES profiles(id);
ALTER TABLE public.rider_cash_deposits ADD CONSTRAINT rider_cash_deposits_received_by_fkey FOREIGN KEY (received_by) REFERENCES profiles(id);
ALTER TABLE public.rider_cash_deposits ADD CONSTRAINT rider_cash_deposits_rider_id_fkey FOREIGN KEY (rider_id) REFERENCES riders(id);
ALTER TABLE public.rider_incentive_progress ADD CONSTRAINT rider_incentive_progress_incentive_id_fkey FOREIGN KEY (incentive_id) REFERENCES rider_incentives(id) ON DELETE CASCADE;
ALTER TABLE public.rider_incentive_progress ADD CONSTRAINT rider_incentive_progress_rider_id_fkey FOREIGN KEY (rider_id) REFERENCES riders(id);
ALTER TABLE public.rider_incentives ADD CONSTRAINT rider_incentives_zone_id_fkey FOREIGN KEY (zone_id) REFERENCES service_zones(id);
ALTER TABLE public.rider_location_history ADD CONSTRAINT rider_location_history_rider_id_fkey FOREIGN KEY (rider_id) REFERENCES riders(id) ON DELETE CASCADE;
ALTER TABLE public.rider_locations ADD CONSTRAINT rider_locations_rider_id_fkey FOREIGN KEY (rider_id) REFERENCES riders(id) ON DELETE CASCADE;
ALTER TABLE public.rider_private ADD CONSTRAINT rider_private_rider_id_fkey FOREIGN KEY (rider_id) REFERENCES riders(id) ON DELETE CASCADE;
ALTER TABLE public.rider_shifts ADD CONSTRAINT rider_shifts_rider_id_fkey FOREIGN KEY (rider_id) REFERENCES riders(id) ON DELETE CASCADE;
ALTER TABLE public.riders ADD CONSTRAINT riders_id_fkey FOREIGN KEY (id) REFERENCES profiles(id) ON DELETE RESTRICT;
ALTER TABLE public.riders ADD CONSTRAINT riders_zone_id_fkey FOREIGN KEY (zone_id) REFERENCES service_zones(id);
ALTER TABLE public.role_change_requests ADD CONSTRAINT role_change_requests_approved_by_fkey FOREIGN KEY (approved_by) REFERENCES profiles(id);
ALTER TABLE public.role_change_requests ADD CONSTRAINT role_change_requests_requested_by_fkey FOREIGN KEY (requested_by) REFERENCES profiles(id);
ALTER TABLE public.role_change_requests ADD CONSTRAINT role_change_requests_target_user_id_fkey FOREIGN KEY (target_user_id) REFERENCES profiles(id) ON DELETE CASCADE;
ALTER TABLE public.service_job_materials ADD CONSTRAINT service_job_materials_booking_id_fkey FOREIGN KEY (booking_id) REFERENCES bookings(id) ON DELETE CASCADE;
ALTER TABLE public.service_job_materials ADD CONSTRAINT service_job_materials_provider_id_fkey FOREIGN KEY (provider_id) REFERENCES providers(id);
ALTER TABLE public.service_packages ADD CONSTRAINT service_packages_category_id_fkey FOREIGN KEY (category_id) REFERENCES categories(id);
ALTER TABLE public.store_calendar_exceptions ADD CONSTRAINT store_calendar_exceptions_store_id_fkey FOREIGN KEY (store_id) REFERENCES stores(id) ON DELETE CASCADE;
ALTER TABLE public.store_cuisines ADD CONSTRAINT store_cuisines_cuisine_id_fkey FOREIGN KEY (cuisine_id) REFERENCES cuisines(id) ON DELETE CASCADE;
ALTER TABLE public.store_cuisines ADD CONSTRAINT store_cuisines_store_id_fkey FOREIGN KEY (store_id) REFERENCES stores(id) ON DELETE CASCADE;
ALTER TABLE public.store_hours ADD CONSTRAINT store_hours_store_id_fkey FOREIGN KEY (store_id) REFERENCES stores(id) ON DELETE CASCADE;
ALTER TABLE public.store_private ADD CONSTRAINT store_private_store_id_fkey FOREIGN KEY (store_id) REFERENCES stores(id) ON DELETE CASCADE;
ALTER TABLE public.store_staff ADD CONSTRAINT store_staff_store_id_fkey FOREIGN KEY (store_id) REFERENCES stores(id) ON DELETE CASCADE;
ALTER TABLE public.store_staff ADD CONSTRAINT store_staff_user_id_fkey FOREIGN KEY (user_id) REFERENCES profiles(id) ON DELETE CASCADE;
ALTER TABLE public.stores ADD CONSTRAINT stores_owner_id_fkey FOREIGN KEY (owner_id) REFERENCES profiles(id);
ALTER TABLE public.stores ADD CONSTRAINT stores_zone_id_fkey FOREIGN KEY (zone_id) REFERENCES service_zones(id);
ALTER TABLE public.substitution_requests ADD CONSTRAINT substitution_requests_order_id_fkey FOREIGN KEY (order_id) REFERENCES orders(id);
ALTER TABLE public.substitution_requests ADD CONSTRAINT substitution_requests_order_item_id_fkey FOREIGN KEY (order_item_id) REFERENCES order_items(id);
ALTER TABLE public.substitution_requests ADD CONSTRAINT substitution_requests_substitute_item_id_fkey FOREIGN KEY (substitute_item_id) REFERENCES items(id);
ALTER TABLE public.suppliers ADD CONSTRAINT suppliers_store_id_fkey FOREIGN KEY (store_id) REFERENCES stores(id) ON DELETE CASCADE;
ALTER TABLE public.support_tickets ADD CONSTRAINT support_tickets_assigned_to_fkey FOREIGN KEY (assigned_to) REFERENCES profiles(id);
ALTER TABLE public.support_tickets ADD CONSTRAINT support_tickets_booking_id_fkey FOREIGN KEY (booking_id) REFERENCES bookings(id);
ALTER TABLE public.support_tickets ADD CONSTRAINT support_tickets_order_id_fkey FOREIGN KEY (order_id) REFERENCES orders(id);
ALTER TABLE public.support_tickets ADD CONSTRAINT support_tickets_user_id_fkey FOREIGN KEY (user_id) REFERENCES profiles(id);
ALTER TABLE public.surge_rules ADD CONSTRAINT surge_rules_zone_id_fkey FOREIGN KEY (zone_id) REFERENCES service_zones(id) ON DELETE CASCADE;
ALTER TABLE public.ticket_messages ADD CONSTRAINT ticket_messages_sender_id_fkey FOREIGN KEY (sender_id) REFERENCES profiles(id);
ALTER TABLE public.ticket_messages ADD CONSTRAINT ticket_messages_ticket_id_fkey FOREIGN KEY (ticket_id) REFERENCES support_tickets(id) ON DELETE CASCADE;
ALTER TABLE public.user_roles ADD CONSTRAINT user_roles_user_id_fkey FOREIGN KEY (user_id) REFERENCES profiles(id) ON DELETE CASCADE;
ALTER TABLE public.wallet_ledger ADD CONSTRAINT wallet_ledger_user_id_fkey FOREIGN KEY (user_id) REFERENCES profiles(id);
ALTER TABLE public.wallet_topup_intents ADD CONSTRAINT wallet_topup_intents_user_id_fkey FOREIGN KEY (user_id) REFERENCES profiles(id);
ALTER TABLE public.wallets ADD CONSTRAINT wallets_user_id_fkey FOREIGN KEY (user_id) REFERENCES profiles(id) ON DELETE RESTRICT;
ALTER TABLE public.warranty_claims ADD CONSTRAINT warranty_claims_booking_id_fkey FOREIGN KEY (booking_id) REFERENCES bookings(id);
ALTER TABLE public.home_headers ADD CONSTRAINT home_headers_zone_id_fkey FOREIGN KEY (zone_id) REFERENCES service_zones(id);

-- ============================================================================
-- 4. INDEXES
-- ============================================================================
CREATE INDEX addon_groups_item_id_idx ON public.addon_groups USING btree (item_id);
CREATE UNIQUE INDEX addresses_one_default ON public.addresses USING btree (user_id) WHERE is_default;
CREATE INDEX addresses_user_id_idx ON public.addresses USING btree (user_id);
CREATE UNIQUE INDEX bookings_booking_no_key ON public.bookings USING btree (booking_no);
CREATE INDEX bookings_provider_id_status_idx ON public.bookings USING btree (provider_id, status);
CREATE INDEX bookings_user_id_created_at_idx ON public.bookings USING btree (user_id, created_at DESC);
CREATE UNIQUE INDEX bookings_user_id_idempotency_key_key ON public.bookings USING btree (user_id, idempotency_key);
CREATE INDEX no_double_booking ON public.bookings USING gist (provider_id, slot) WHERE (status <> ALL (ARRAY['cancelled'::booking_status, 'rejected'::booking_status]));
CREATE INDEX cart_items_cart_id_idx ON public.cart_items USING btree (cart_id);
CREATE UNIQUE INDEX carts_user_id_store_id_key ON public.carts USING btree (user_id, store_id);
CREATE UNIQUE INDEX cash_collections_provider_reference_key ON public.cash_collections USING btree (provider_reference);
CREATE INDEX idx_cash_collections_order ON public.cash_collections USING btree (order_id) WHERE (order_id IS NOT NULL);
CREATE INDEX idx_cash_collections_status ON public.cash_collections USING btree (status, created_at DESC);
CREATE UNIQUE INDEX categories_slug_key ON public.categories USING btree (slug);
CREATE UNIQUE INDEX coupons_code_key ON public.coupons USING btree (code);
CREATE UNIQUE INDEX cuisines_name_key ON public.cuisines USING btree (name);
CREATE UNIQUE INDEX delivery_assignments_order_id_rider_id_key ON public.delivery_assignments USING btree (order_id, rider_id);
CREATE INDEX delivery_assignments_rider_id_status_idx ON public.delivery_assignments USING btree (rider_id, status);
CREATE UNIQUE INDEX one_accepted_rider ON public.delivery_assignments USING btree (order_id) WHERE (status = 'accepted'::assignment_status);
CREATE UNIQUE INDEX device_tokens_token_key ON public.device_tokens USING btree (token);
CREATE UNIQUE INDEX earnings_payee_type_booking_id_key ON public.earnings USING btree (payee_type, booking_id);
CREATE UNIQUE INDEX earnings_payee_type_order_id_key ON public.earnings USING btree (payee_type, order_id);
CREATE INDEX earnings_payee_type_payee_id_idx ON public.earnings USING btree (payee_type, payee_id) WHERE (payout_id IS NULL);
CREATE INDEX idx_fraud_signals_open ON public.fraud_signals USING btree (status, score DESC) WHERE (status = 'open'::text);
CREATE INDEX idx_incidents_status_sev ON public.incident_records USING btree (status, severity, created_at DESC);
CREATE UNIQUE INDEX invoices_booking_id_key ON public.invoices USING btree (booking_id);
CREATE UNIQUE INDEX invoices_invoice_no_key ON public.invoices USING btree (invoice_no);
CREATE UNIQUE INDEX invoices_order_id_key ON public.invoices USING btree (order_id);
CREATE INDEX item_addons_item_id_idx ON public.item_addons USING btree (item_id);
CREATE INDEX item_batches_item_id_expiry_date_idx ON public.item_batches USING btree (item_id, expiry_date);
CREATE INDEX item_variants_item_id_idx ON public.item_variants USING btree (item_id);
CREATE INDEX items_name_idx ON public.items USING gin (name gin_trgm_ops);
CREATE INDEX items_store_id_category_id_idx ON public.items USING btree (store_id, category_id) WHERE (deleted_at IS NULL);
CREATE UNIQUE INDEX items_store_id_sku_key ON public.items USING btree (store_id, sku);
CREATE INDEX idx_media_assets_owner ON public.media_assets USING btree (owner_id, folder);
CREATE UNIQUE INDEX media_assets_file_id_key ON public.media_assets USING btree (file_id);
CREATE INDEX menu_sections_store_id_idx ON public.menu_sections USING btree (store_id);
CREATE UNIQUE INDEX menu_sections_store_id_name_key ON public.menu_sections USING btree (store_id, name);
CREATE UNIQUE INDEX notification_templates_key_key ON public.notification_templates USING btree (key);
CREATE INDEX notifications_user_id_created_at_idx ON public.notifications USING btree (user_id, created_at DESC);
CREATE INDEX order_adjustments_order_id_idx ON public.order_adjustments USING btree (order_id);
CREATE INDEX order_events_order_id_idx ON public.order_events USING btree (order_id);
CREATE INDEX order_items_order_id_idx ON public.order_items USING btree (order_id);
CREATE UNIQUE INDEX orders_order_no_key ON public.orders USING btree (order_no);
CREATE INDEX orders_rider_id_status_idx ON public.orders USING btree (rider_id, status);
CREATE INDEX orders_store_id_status_created_at_idx ON public.orders USING btree (store_id, status, created_at DESC);
CREATE INDEX orders_user_id_created_at_idx ON public.orders USING btree (user_id, created_at DESC);
CREATE UNIQUE INDEX orders_user_id_idempotency_key_key ON public.orders USING btree (user_id, idempotency_key);
CREATE INDEX orders_zone_id_status_idx ON public.orders USING btree (zone_id, status);
CREATE INDEX idx_outbox_pending ON public.outbox_events USING btree (available_at) WHERE (status = 'pending'::outbox_status);
CREATE UNIQUE INDEX outbox_events_idempotency_key_key ON public.outbox_events USING btree (idempotency_key);
CREATE UNIQUE INDEX payee_bank_accounts_entity_type_entity_id_key ON public.payee_bank_accounts USING btree (entity_type, entity_id);
CREATE INDEX payments_booking_id_idx ON public.payments USING btree (booking_id);
CREATE UNIQUE INDEX payments_gateway_order_id_key ON public.payments USING btree (gateway_order_id);
CREATE UNIQUE INDEX payments_gateway_payment_id_key ON public.payments USING btree (gateway_payment_id);
CREATE INDEX payments_order_id_idx ON public.payments USING btree (order_id);
CREATE INDEX payout_adjustments_payee_type_payee_id_idx ON public.payout_adjustments USING btree (payee_type, payee_id) WHERE (payout_id IS NULL);
CREATE UNIQUE INDEX payouts_utr_key ON public.payouts USING btree (utr);
CREATE INDEX platform_ledger_entry_date_idx ON public.platform_ledger USING btree (entry_date);
CREATE UNIQUE INDEX profiles_phone_key ON public.profiles USING btree (phone);
CREATE UNIQUE INDEX profiles_referral_code_key ON public.profiles USING btree (referral_code);
CREATE INDEX providers_base_location_idx ON public.providers USING gist (base_location);
CREATE UNIQUE INDEX refunds_gateway_refund_id_key ON public.refunds USING btree (gateway_refund_id);
CREATE UNIQUE INDEX reviews_booking_id_target_type_key ON public.reviews USING btree (booking_id, target_type);
CREATE UNIQUE INDEX reviews_order_id_target_type_key ON public.reviews USING btree (order_id, target_type);
CREATE INDEX reviews_target_type_target_id_created_at_idx ON public.reviews USING btree (target_type, target_id, created_at DESC);
CREATE UNIQUE INDEX rider_cash_deposits_reference_key ON public.rider_cash_deposits USING btree (reference);
CREATE INDEX rider_location_history_order_id_recorded_at_idx ON public.rider_location_history USING btree (order_id, recorded_at);
CREATE INDEX rider_locations_location_idx ON public.rider_locations USING gist (location);
CREATE INDEX idx_zones_boundary_gist ON public.service_zones USING gist (boundary) WHERE (boundary IS NOT NULL);
CREATE INDEX service_zones_center_idx ON public.service_zones USING gist (center);
CREATE UNIQUE INDEX store_calendar_exceptions_store_id_exception_date_key ON public.store_calendar_exceptions USING btree (store_id, exception_date);
CREATE INDEX stores_location_idx ON public.stores USING gist (location);
CREATE INDEX stores_name_idx ON public.stores USING gin (name gin_trgm_ops);
CREATE INDEX stores_zone_id_vertical_status_idx ON public.stores USING btree (zone_id, vertical, status);
CREATE INDEX support_tickets_status_created_at_idx ON public.support_tickets USING btree (status, created_at);
CREATE UNIQUE INDEX wallet_ledger_idempotency_key_key ON public.wallet_ledger USING btree (idempotency_key);
CREATE INDEX wallet_ledger_user_id_created_at_idx ON public.wallet_ledger USING btree (user_id, created_at DESC);
CREATE UNIQUE INDEX wallet_topup_intents_user_id_idempotency_key_key ON public.wallet_topup_intents USING btree (user_id, idempotency_key);

-- ============================================================================
-- 5. FUNCTIONS & RPCs (55 custom public + private functions)
-- ============================================================================
-- private.audit
CREATE OR REPLACE FUNCTION private.audit()
 RETURNS trigger
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO 'public'
AS $function$
begin
  insert into audit_log(actor_id,table_name,action,row_key,old_data,new_data)
  values (auth.uid(),tg_table_name,tg_op,coalesce(to_jsonb(new),to_jsonb(old))->>'id',to_jsonb(old),to_jsonb(new));
  return null;
end $function$;

-- private.can_handle_support
CREATE OR REPLACE FUNCTION private.can_handle_support(uid uuid DEFAULT auth.uid())
 RETURNS boolean
 LANGUAGE sql
 STABLE SECURITY DEFINER
 SET search_path TO 'pg_catalog', 'public'
AS $function$
  SELECT EXISTS (SELECT 1 FROM public.user_roles WHERE user_id = uid AND role IN ('support','super_admin'));
$function$;

-- private.can_manage_catalog
CREATE OR REPLACE FUNCTION private.can_manage_catalog(uid uuid DEFAULT auth.uid())
 RETURNS boolean
 LANGUAGE sql
 STABLE SECURITY DEFINER
 SET search_path TO 'pg_catalog', 'public'
AS $function$
  SELECT EXISTS (SELECT 1 FROM public.user_roles WHERE user_id = uid AND role IN ('catalog','super_admin'));
$function$;

-- private.can_manage_finance
CREATE OR REPLACE FUNCTION private.can_manage_finance(uid uuid DEFAULT auth.uid())
 RETURNS boolean
 LANGUAGE sql
 STABLE SECURITY DEFINER
 SET search_path TO 'pg_catalog', 'public'
AS $function$
  SELECT EXISTS (SELECT 1 FROM public.user_roles WHERE user_id = uid AND role IN ('finance','super_admin'));
$function$;

-- private.can_manage_operations
CREATE OR REPLACE FUNCTION private.can_manage_operations(uid uuid DEFAULT auth.uid())
 RETURNS boolean
 LANGUAGE sql
 STABLE SECURITY DEFINER
 SET search_path TO 'pg_catalog', 'public'
AS $function$
  SELECT EXISTS (SELECT 1 FROM public.user_roles WHERE user_id = uid AND role IN ('ops','super_admin'));
$function$;

-- private.can_see_booking
CREATE OR REPLACE FUNCTION private.can_see_booking(b uuid)
 RETURNS boolean
 LANGUAGE sql
 STABLE SECURITY DEFINER
 SET search_path TO 'public'
AS $function$ select exists(select 1 from bookings x where x.id = b and
     (x.user_id = auth.uid() or x.provider_id = auth.uid() or private.is_admin())) $function$;

-- private.can_see_order
CREATE OR REPLACE FUNCTION private.can_see_order(o uuid)
 RETURNS boolean
 LANGUAGE sql
 STABLE SECURITY DEFINER
 SET search_path TO 'public'
AS $function$ select exists(select 1 from orders x where x.id = o and (
     x.user_id = auth.uid() or x.rider_id = auth.uid()
     or (x.status <> 'pending_payment' and private.store_access(x.store_id))
     or private.is_admin())) $function$;

-- private.check_order_hours
CREATE OR REPLACE FUNCTION private.check_order_hours()
 RETURNS trigger
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO 'public'
AS $function$
declare t timestamp := now() at time zone 'Asia/Kolkata'; ex store_calendar_exceptions; prep int;
begin
  select * into ex from store_calendar_exceptions where store_id=new.store_id and exception_date=t::date limit 1;
  if found then
    if ex.is_closed or (ex.opens is not null and ex.closes is not null and t::time not between ex.opens and ex.closes) then raise exception 'STORE_CLOSED'; end if;
  elsif exists(select 1 from store_hours where store_id=new.store_id)
    and not exists(select 1 from store_hours h where h.store_id=new.store_id and (
      (h.closes>h.opens and h.day_of_week=extract(dow from t) and t::time between h.opens and h.closes)
      or (h.closes<=h.opens and ((h.day_of_week=extract(dow from t) and t::time>=h.opens) or (h.day_of_week=extract(dow from t - interval '1 day') and t::time<=h.closes))))) then
    raise exception 'STORE_CLOSED';
  end if;
  select avg_prep_minutes into prep from stores where id=new.store_id;
  new.estimated_prep_minutes := prep;
  new.promised_delivery_at := now() + make_interval(mins => prep + ceil(new.distance_km*3)::int);
  return new;
end $function$;

-- private.check_order_item
CREATE OR REPLACE FUNCTION private.check_order_item()
 RETURNS trigger
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO 'public'
AS $function$
declare i items; t time := (now() at time zone 'Asia/Kolkata')::time;
begin
  select * into i from items where id=new.item_id;
  if i.available_from is not null and i.available_to is not null and not (
     case when i.available_from<i.available_to then t between i.available_from and i.available_to else t>=i.available_from or t<=i.available_to end)
  then raise exception 'ITEM_NOT_SERVED_NOW'; end if;
  if exists(select 1 from addon_groups g where g.item_id=new.item_id and
       (select count(*) from jsonb_array_elements(new.addons) e join item_addons a on a.id=(e->>'id')::uuid where a.group_id=g.id) not between g.min_select and g.max_select)
  then raise exception 'ADDON_SELECTION_INVALID'; end if;
  return new;
end $function$;

-- private.close_booking
CREATE OR REPLACE FUNCTION private.close_booking(p_booking uuid, p_status booking_status, p_reason text, p_actor uuid)
 RETURNS void
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO 'public'
AS $function$
declare b bookings; pay payments; st payment_status := 'failed';
begin
  select * into b from bookings where id=p_booking for update;
  if b.status in ('completed','cancelled','rejected') then raise exception 'BOOKING_CLOSED'; end if;
  select * into pay from payments where booking_id=b.id order by created_at desc limit 1;
  if pay.status='paid' then
    st := case when pay.method='wallet' then 'refunded'::payment_status else 'refund_pending' end;
    insert into refunds(payment_id,amount_paise,reason,created_by,status) values (pay.id,pay.amount_paise,p_reason,p_actor,st);
    if pay.method='wallet' then
      perform private.post_ledger(b.user_id,'money','refund',pay.amount_paise,b.id,'booking-refund:'||b.id);
    end if;
  end if;
  update payments set status=st, updated_at=now() where id=pay.id;
  update bookings set status=p_status, cancel_reason=p_reason, payment_status=st where id=b.id;
end $function$;

-- private.close_order
CREATE OR REPLACE FUNCTION private.close_order(p_order uuid, p_status order_status, p_reason text, p_actor uuid)
 RETURNS void
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO 'public'
AS $function$
declare o orders; li record; pay payments;
begin
  select * into o from orders where id = p_order for update;
  if o.status in ('delivered','cancelled','rejected') then raise exception 'ORDER_CLOSED'; end if;

  for li in select * from order_items where order_id = o.id and stock_tracked order by item_id loop
    if li.variant_id is null then
      update items set stock = stock + li.quantity where id = li.item_id;
    else
      update item_variants set stock = stock + li.quantity where id = li.variant_id;
    end if;
    insert into inventory_movements(item_id,variant_id,qty_change,reason,order_id,actor_id)
    values (li.item_id, li.variant_id, li.quantity, 'order_'||p_status, o.id, p_actor);
  end loop;

  perform private.post_ledger(o.user_id,'coin','refund',o.coins_redeemed,o.id,'order-coin-refund:'||o.id);

  select * into pay from payments where order_id = o.id order by created_at desc limit 1;
  if pay.status = 'paid' then
    insert into refunds(payment_id,amount_paise,reason,created_by,status)
    values (pay.id, pay.amount_paise, p_reason, p_actor,
            case when pay.method='wallet' then 'refunded'::payment_status else 'refund_pending' end);
    if pay.method = 'wallet' then
      perform private.post_ledger(o.user_id,'money','refund',pay.amount_paise,o.id,'order-refund:'||o.id);
    end if;
    update payments set status = case when method='wallet' then 'refunded'::payment_status else 'refund_pending' end,
           updated_at = now() where id = pay.id;
  else
    update payments set status = 'failed', failure_reason = p_reason, updated_at = now() where id = pay.id;
  end if;

  update delivery_assignments set status='cancelled' where order_id = o.id and status in ('offered','accepted');
  update riders set availability='online' where id = o.rider_id and availability='busy';
  update orders set status = p_status, cancel_reason = p_reason, cancelled_by = p_actor,
    payment_status = case when pay.status='paid' and pay.method='wallet' then 'refunded'::payment_status
                          when pay.status='paid' then 'refund_pending' else 'failed' end
  where id = o.id;
end $function$;

-- private.guard
CREATE OR REPLACE FUNCTION private.guard()
 RETURNS trigger
 LANGUAGE plpgsql
AS $function$
declare col text;
begin
  if current_user in ('authenticated','anon') and not private.is_admin() then
    foreach col in array tg_argv loop
      if (to_jsonb(new)->col) is distinct from (to_jsonb(old)->col) then
        raise exception 'PROTECTED_COLUMN: %', col;
      end if;
    end loop;
  end if;
  return new;
end $function$;

-- private.handle_new_user
CREATE OR REPLACE FUNCTION private.handle_new_user()
 RETURNS trigger
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO 'public'
AS $function$
begin
  insert into profiles(id,email,phone,full_name)
  values (new.id,new.email,nullif(new.phone,''),left(coalesce(new.raw_user_meta_data->>'full_name',''),80));
  insert into user_roles(user_id,role) values (new.id,'customer');
  insert into wallets(user_id) values (new.id);
  return new;
end $function$;

-- private.has_role
CREATE OR REPLACE FUNCTION private.has_role(VARIADIC r app_role[])
 RETURNS boolean
 LANGUAGE sql
 STABLE SECURITY DEFINER
 SET search_path TO 'public'
AS $function$ select exists(select 1 from user_roles u join profiles p on p.id = u.user_id
     where u.user_id = auth.uid() and p.status = 'active' and (u.role = any(r) or u.role = 'super_admin')) $function$;

-- private.is_admin
CREATE OR REPLACE FUNCTION private.is_admin()
 RETURNS boolean
 LANGUAGE sql
 STABLE SECURITY DEFINER
 SET search_path TO 'public'
AS $function$ select private.has_role('ops','support','finance','catalog') $function$;

-- private.is_super_admin
CREATE OR REPLACE FUNCTION private.is_super_admin(uid uuid DEFAULT auth.uid())
 RETURNS boolean
 LANGUAGE sql
 STABLE SECURITY DEFINER
 SET search_path TO 'pg_catalog', 'public'
AS $function$
  SELECT EXISTS (SELECT 1 FROM public.user_roles WHERE user_id = uid AND role = 'super_admin');
$function$;

-- private.notify
CREATE OR REPLACE FUNCTION private.notify(u uuid, t text, title text, body text, data jsonb DEFAULT '{}'::jsonb)
 RETURNS void
 LANGUAGE sql
 SECURITY DEFINER
 SET search_path TO 'public'
AS $function$ insert into notifications(user_id,type,title,body,data) values (u,t,title,body,data) $function$;

-- private.on_booking_status
CREATE OR REPLACE FUNCTION private.on_booking_status()
 RETURNS trigger
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO 'public'
AS $function$
begin
  insert into booking_events(booking_id,status,actor_id) values (new.id,new.status,auth.uid());
  perform private.notify(new.user_id,'booking','Booking '||new.booking_no, replace(new.status::text,'_',' '),
                         jsonb_build_object('booking_id',new.id));
  if new.status='requested' then
    perform private.notify(new.provider_id,'pro_booking','New booking',new.booking_no,jsonb_build_object('booking_id',new.id));
  end if;
  return new;
end $function$;

-- private.on_order_status
CREATE OR REPLACE FUNCTION private.on_order_status()
 RETURNS trigger
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO 'public'
AS $function$
declare cfg app_config; ref uuid;
begin
  insert into order_events(order_id,status,actor_id) values (new.id,new.status,auth.uid());
  perform private.notify(new.user_id,'order','Order '||new.order_no, replace(new.status::text,'_',' '),
                         jsonb_build_object('order_id',new.id));
  if new.status='placed' then
    perform private.notify(s.owner_id,'store_order','New order',new.order_no,jsonb_build_object('order_id',new.id))
      from stores s where s.id=new.store_id;
  elsif new.status='delivered' then
    select * into cfg from app_config where id=1;
    if cfg.coin_value_paise>0 then
      perform private.post_ledger(new.user_id,'coin','cashback',
        floor(new.subtotal_paise*cfg.coin_earn_pct/100/cfg.coin_value_paise)::bigint,new.id,'cashback:'||new.id);
    end if;
    select referred_by into ref from profiles where id=new.user_id;
    if ref is not null then
      perform private.post_ledger(ref,'coin','referral',50,new.user_id,'ref-inviter:'||new.user_id);
      perform private.post_ledger(new.user_id,'coin','referral',100,new.user_id,'ref-invitee:'||new.user_id);
    end if;
  end if;
  return new;
end $function$;

-- private.post_ledger
CREATE OR REPLACE FUNCTION private.post_ledger(u uuid, p_asset text, p_type ledger_type, p_amt bigint, p_ref uuid, p_key text)
 RETURNS void
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO 'public'
AS $function$
declare bal bigint;
begin
  if p_amt = 0 then return; end if;
  perform 1 from wallets where user_id = u for update;
  if exists(select 1 from wallet_ledger where idempotency_key = p_key) then return; end if;
  update wallets set balance_paise = balance_paise + case when p_asset='money' then p_amt else 0 end,
                     coins = coins + case when p_asset='coin' then p_amt else 0 end,
                     updated_at = now()
   where user_id = u
   returning case when p_asset='money' then balance_paise else coins end into bal;
  if bal is null then raise exception 'WALLET_NOT_FOUND'; end if;
  insert into wallet_ledger(user_id,asset,type,amount,balance_after,reference_id,idempotency_key)
  values (u,p_asset,p_type,p_amt,bal,p_ref,p_key);
end $function$;

-- private.refresh_rating
CREATE OR REPLACE FUNCTION private.refresh_rating()
 RETURNS trigger
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO 'public'
AS $function$
declare r reviews := coalesce(new,old); a numeric; n int;
begin
  select coalesce(avg(rating),0), count(*) into a,n from reviews
   where target_type=r.target_type and target_id=r.target_id and published;
  if r.target_type='store' then update stores set rating=a, rating_count=n where id=r.target_id;
  elsif r.target_type='rider' then update riders set rating=a, rating_count=n where id=r.target_id;
  elsif r.target_type='provider' then update providers set rating=a, rating_count=n where id=r.target_id;
  elsif r.target_type='item' then update items set rating=a, rating_count=n where id=r.target_id; end if;
  return null;
end $function$;

-- private.secure_otp
CREATE OR REPLACE FUNCTION private.secure_otp()
 RETURNS trigger
 LANGUAGE plpgsql
 SET search_path TO 'public', 'extensions'
AS $function$
DECLARE
  existing_code text;
  generated_code text := lpad((('x' || encode(extensions.gen_random_bytes(4), 'hex'))::bit(32)::bigint % 1000000)::text, 6, '0');
BEGIN
  IF tg_table_name = 'order_otps' THEN
    existing_code := btrim(coalesce(new.delivery_otp, ''));
    IF existing_code = '' OR existing_code !~ '^[0-9]{4,8}$' THEN
      new.delivery_otp := generated_code;
    ELSE
      new.delivery_otp := existing_code;
    END IF;
  ELSE
    existing_code := btrim(coalesce(new.start_otp, ''));
    IF existing_code = '' OR existing_code !~ '^[0-9]{4,8}$' THEN
      new.start_otp := generated_code;
    ELSE
      new.start_otp := existing_code;
    END IF;
  END IF;
  RETURN new;
END
$function$;

-- private.store_access
CREATE OR REPLACE FUNCTION private.store_access(s uuid, perm text DEFAULT NULL::text)
 RETURNS boolean
 LANGUAGE sql
 STABLE SECURITY DEFINER
 SET search_path TO 'public'
AS $function$ select exists(select 1 from stores where id = s and owner_id = auth.uid())
   or (perm is distinct from 'owner' and exists(select 1 from store_staff
        where store_id = s and user_id = auth.uid() and active and (perm is null or perm = any(permissions)))) $function$;

-- private.set_updated_at
CREATE OR REPLACE FUNCTION private.set_updated_at()
 RETURNS trigger
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO 'pg_catalog', 'public'
AS $function$ begin new.updated_at = now(); return new; end $function$;

-- private.touch
CREATE OR REPLACE FUNCTION private.touch()
 RETURNS trigger
 LANGUAGE plpgsql
AS $function$ begin new.updated_at = now(); return new; end $function$;

-- public.apply_referral
CREATE OR REPLACE FUNCTION public.apply_referral(p_code text)
 RETURNS void
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO 'public'
AS $function$
declare ref uuid;
begin
  select id into ref from profiles where referral_code=upper(p_code) and id<>auth.uid() and status='active';
  if ref is null then raise exception 'INVALID_CODE'; end if;
  update profiles set referred_by=ref where id=auth.uid() and referred_by is null
     and not exists(select 1 from orders where user_id=auth.uid() and status='delivered');
  if not found then raise exception 'NOT_ELIGIBLE'; end if;
end $function$;

-- public.cancel_booking
CREATE OR REPLACE FUNCTION public.cancel_booking(p_booking uuid, p_reason text)
 RETURNS void
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO 'public'
AS $function$
declare b bookings;
begin
  select * into b from bookings where id=p_booking for update;
  if not found or not coalesce(b.user_id=auth.uid() or private.has_role('ops','support'), false) then raise exception 'NOT_ALLOWED'; end if;
  if not private.has_role('ops','support') and b.status not in ('pending_payment','requested','confirmed')
  then raise exception 'TOO_LATE_TO_CANCEL'; end if;
  perform private.close_booking(b.id,'cancelled',p_reason,auth.uid());
end $function$;

-- public.cancel_order
CREATE OR REPLACE FUNCTION public.cancel_order(p_order uuid, p_reason text)
 RETURNS void
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO 'public'
AS $function$
declare o orders;
begin
  select * into o from orders where id=p_order for update;
  if not found or not coalesce(o.user_id=auth.uid() or private.has_role('ops','support'), false) then raise exception 'NOT_ALLOWED'; end if;
  if not private.has_role('ops','support') and o.status not in ('pending_payment','placed') then raise exception 'TOO_LATE_TO_CANCEL'; end if;
  perform private.close_order(o.id,'cancelled',p_reason,auth.uid());
end $function$;

-- public.claim_outbox_events
CREATE OR REPLACE FUNCTION public.claim_outbox_events(p_limit integer DEFAULT 20)
 RETURNS SETOF outbox_events
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO 'pg_catalog', 'public'
AS $function$
BEGIN
  RETURN QUERY
  WITH claimed AS (
    SELECT id FROM public.outbox_events
    WHERE status = 'pending' AND available_at <= now()
    ORDER BY created_at ASC
    LIMIT LEAST(GREATEST(p_limit, 1), 100)
    FOR UPDATE SKIP LOCKED
  )
  UPDATE public.outbox_events o
  SET status = 'processing', attempts = o.attempts + 1
  FROM claimed c
  WHERE o.id = c.id
  RETURNING o.*;
END;
$function$;

-- public.confirm_payment
CREATE OR REPLACE FUNCTION public.confirm_payment(p_event_id text, p_gateway_order_id text, p_gateway_payment_id text, p_amount_paise bigint, p_payload jsonb)
 RETURNS void
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO 'public'
AS $function$
declare pay payments; o order_status; b booking_status;
begin
  insert into webhook_events(event_id,provider,payload) values (p_event_id,'razorpay',p_payload) on conflict do nothing;
  if not found then return; end if;
  select * into pay from payments where gateway_order_id=p_gateway_order_id for update;
  if not found then raise exception 'PAYMENT_NOT_FOUND'; end if;
  if pay.amount_paise<>p_amount_paise then raise exception 'AMOUNT_MISMATCH'; end if;
  if pay.status not in ('pending','authorized','failed') then return; end if;
  update payments set status='paid', gateway_payment_id=p_gateway_payment_id, failure_reason=null, updated_at=now() where id=pay.id;

  if pay.purpose='wallet_topup' then
    perform private.post_ledger(pay.user_id,'money','topup',pay.amount_paise,pay.id,'topup:'||pay.id);
  elsif pay.purpose='order' then
    select status into o from orders where id=pay.order_id for update;
    if o='pending_payment' then
      update orders set status='placed', payment_status='paid', placed_at=now() where id=pay.order_id;
    else
      update payments set status='refund_pending' where id=pay.id;
      insert into refunds(payment_id,amount_paise,reason) values (pay.id,pay.amount_paise,'late_payment');
    end if;
  else
    select status into b from bookings where id=pay.booking_id for update;
    if b='pending_payment' then
      update bookings set status='requested', payment_status='paid' where id=pay.booking_id;
    else
      update payments set status='refund_pending' where id=pay.id;
      insert into refunds(payment_id,amount_paise,reason) values (pay.id,pay.amount_paise,'late_payment');
    end if;
  end if;
end $function$;

-- public.confirm_upi_collection
CREATE OR REPLACE FUNCTION public.confirm_upi_collection(p_order uuid, p_reference text)
 RETURNS void
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO 'public'
AS $function$
begin
  if not private.has_role('finance','ops') then raise exception 'NOT_ALLOWED'; end if;
  if nullif(trim(p_reference),'') is null then raise exception 'REFERENCE_REQUIRED'; end if;
  update cash_collections set status='verified_upi', collected_paise=expected_paise, provider_reference=p_reference, verified_by=auth.uid(), verified_at=now()
   where order_id=p_order and mode='upi_on_delivery' and status='pending_verification';
  if not found then raise exception 'NOTHING_PENDING'; end if;
  update orders set payment_status='paid' where id=p_order;
  update payments set status='paid', updated_at=now() where order_id=p_order and status='pending';
end $function$;

-- public.create_booking
CREATE OR REPLACE FUNCTION public.create_booking(p_provider uuid, p_package uuid, p_address uuid, p_start timestamp with time zone, p_method payment_method, p_idempotency_key text, p_notes text DEFAULT NULL::text)
 RETURNS uuid
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO 'public', 'extensions'
AS $function$
declare uid uuid := auth.uid(); pr providers; pk service_packages; a addresses; cfg app_config;
  v_end timestamptz; l1 timestamp; l2 timestamp; v_tax bigint; v_total bigint; v_id uuid;
begin
  if uid is null or not exists(select 1 from profiles where id=uid and status='active') then raise exception 'NOT_ALLOWED'; end if;
  perform pg_advisory_xact_lock(hashtextextended(uid::text,0));
  select id into v_id from bookings where user_id=uid and idempotency_key=p_idempotency_key;
  if v_id is not null then return v_id; end if;
  select * into cfg from app_config where id=1;
  if cfg.maintenance_mode then raise exception 'MAINTENANCE'; end if;
  select * into pr from providers where id=p_provider and status='approved' and is_available and id<>uid;
  if not found then raise exception 'PROVIDER_UNAVAILABLE'; end if;
  select sp.* into pk from service_packages sp join provider_packages pp on pp.package_id=sp.id
   where sp.id=p_package and sp.active and pp.provider_id=pr.id;
  if not found then raise exception 'PACKAGE_UNAVAILABLE'; end if;
  select * into a from addresses where id=p_address and user_id=uid;
  if not found then raise exception 'ADDRESS_NOT_FOUND'; end if;
  if st_distance(pr.base_location,a.location) > pr.service_radius_km*1000 then raise exception 'OUT_OF_RANGE'; end if;
  if p_start < now()+interval '1 hour' or p_start > now()+interval '30 days' then raise exception 'BAD_SLOT'; end if;
  v_end := p_start + make_interval(mins => pk.duration_minutes);
  l1 := p_start at time zone 'Asia/Kolkata'; l2 := v_end at time zone 'Asia/Kolkata';
  if l1::date<>l2::date or not exists(select 1 from provider_availability where provider_id=pr.id
       and day_of_week=extract(dow from l1) and starts<=l1::time and ends>=l2::time)
     or exists(select 1 from provider_time_off where provider_id=pr.id and during && tstzrange(p_start,v_end))
  then raise exception 'SLOT_UNAVAILABLE'; end if;

  v_tax := round(pk.price_paise*pk.tax_pct/100);
  v_total := pk.price_paise + v_tax + pr.visiting_fee_paise + cfg.service_platform_fee_paise;
  begin
    insert into bookings(user_id,provider_id,package_id,package_name,slot,status,payment_method,price_paise,
      visiting_fee_paise,tax_paise,platform_fee_paise,total_paise,address_snapshot,location,notes,idempotency_key)
    values (uid,pr.id,pk.id,pk.name,tstzrange(p_start,v_end),
      case when p_method='razorpay' then 'pending_payment'::booking_status else 'requested' end,
      p_method,pk.price_paise,pr.visiting_fee_paise,v_tax,cfg.service_platform_fee_paise,v_total,
      to_jsonb(a)-'location',a.location,left(p_notes,1000),p_idempotency_key)
    returning id into v_id;
  exception when exclusion_violation then raise exception 'SLOT_TAKEN';
  end;
  insert into booking_otps(booking_id,start_otp) values (v_id, lpad((floor(random()*10000))::int::text,4,'0'));
  if p_method='wallet' then
    if (select balance_paise from wallets where user_id=uid) < v_total then raise exception 'INSUFFICIENT_BALANCE'; end if;
    perform private.post_ledger(uid,'money','debit',-v_total,v_id,'booking-pay:'||v_id);
    update bookings set payment_status='paid' where id=v_id;
  end if;
  insert into payments(user_id,purpose,booking_id,method,amount_paise,status)
  values (uid,'booking',v_id,p_method,v_total,case when p_method='wallet' then 'paid'::payment_status else 'pending' end);
  return v_id;
end $function$;

-- public.daily_check_in
CREATE OR REPLACE FUNCTION public.daily_check_in()
 RETURNS void
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO 'public'
AS $function$
declare d date := (now() at time zone 'Asia/Kolkata')::date;
begin
  update profiles set last_check_in=d where id=auth.uid() and status='active' and last_check_in is distinct from d;
  if not found then raise exception 'ALREADY_CHECKED_IN'; end if;
  perform private.post_ledger(auth.uid(),'coin','check_in',5,null,'checkin:'||auth.uid()||':'||d);
end $function$;

-- public.expire_unpaid
CREATE OR REPLACE FUNCTION public.expire_unpaid()
 RETURNS void
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO 'public'
AS $function$
declare r record;
begin
  for r in select id from orders where status='pending_payment' and created_at < now()-interval '15 minutes' for update skip locked loop
    perform private.close_order(r.id,'cancelled','payment_timeout',null);
  end loop;
  for r in select id from bookings where status='pending_payment' and created_at < now()-interval '15 minutes' for update skip locked loop
    perform private.close_booking(r.id,'cancelled','payment_timeout',null);
  end loop;
  delete from rider_location_history where recorded_at < now()-interval '30 days';
end $function$;

-- public.generate_payouts
CREATE OR REPLACE FUNCTION public.generate_payouts(p_from date, p_to date)
 RETURNS integer
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO 'public'
AS $function$
declare r record; pid uuid; n int := 0;
begin
  if not private.has_role('finance') then raise exception 'NOT_ALLOWED'; end if;
  perform pg_advisory_xact_lock(hashtext('generate_payouts'));
  for r in select e.payee_type, e.payee_id, sum(e.net_paise) amt, array_agg(e.id) ids from earnings e left join orders o on o.id=e.order_id
            where e.payout_id is null and e.net_paise>0 and (e.order_id is null or o.payment_status='paid')
              and (e.created_at at time zone 'Asia/Kolkata')::date between p_from and p_to group by 1,2 loop
    pid := gen_random_uuid();
    insert into payouts(id,payee_type,payee_id,period_start,period_end,net_paise) values (pid,r.payee_type,r.payee_id,p_from,p_to,r.amt);
    update earnings set payout_id=pid where id=any(r.ids);
    n := n+1;
  end loop;
  return n;
end $function$;

-- public.mark_notification_read
CREATE OR REPLACE FUNCTION public.mark_notification_read(p_notification_id uuid)
 RETURNS boolean
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO 'pg_catalog', 'public'
AS $function$
BEGIN
  UPDATE public.notifications
  SET read_at = COALESCE(read_at, now())
  WHERE id = p_notification_id AND user_id = auth.uid();
  RETURN FOUND;
END;
$function$;

-- public.my_offers
CREATE OR REPLACE FUNCTION public.my_offers()
 RETURNS TABLE(assignment_id uuid, order_no text, store_name text, store_address text, distance_km numeric, cod_paise bigint, expires_at timestamp with time zone)
 LANGUAGE sql
 STABLE SECURITY DEFINER
 SET search_path TO 'public'
AS $function$
  select d.id, o.order_no, s.name, s.address, o.distance_km,
         case when o.payment_method='cod' then o.total_paise else 0 end, d.expires_at
  from delivery_assignments d join orders o on o.id=d.order_id join stores s on s.id=o.store_id
  where d.rider_id=auth.uid() and d.status='offered' and d.expires_at>now()
$function$;

-- public.my_store_terms
CREATE OR REPLACE FUNCTION public.my_store_terms(p_store uuid)
 RETURNS TABLE(commission_pct numeric)
 LANGUAGE sql
 STABLE SECURITY DEFINER
 SET search_path TO 'public'
AS $function$ select s.commission_pct from stores s where s.id=p_store and (private.store_access(p_store,'owner') or private.has_role('finance','ops')) $function$;

-- public.nearby_providers
CREATE OR REPLACE FUNCTION public.nearby_providers(p_lat double precision, p_lng double precision, p_package uuid)
 RETURNS TABLE(id uuid, display_name text, photo_url text, rating numeric, visiting_fee_paise bigint, distance_km numeric)
 LANGUAGE sql
 STABLE SECURITY DEFINER
 SET search_path TO 'public', 'extensions'
AS $function$ select p.id, p.display_name, p.photo_url, p.rating, p.visiting_fee_paise, round((st_distance(p.base_location, st_point(p_lng,p_lat)::geography)/1000)::numeric,1)
   from providers p join provider_packages pp on pp.provider_id=p.id and pp.package_id=p_package
   where p.status='approved' and p.is_available and st_dwithin(p.base_location, st_point(p_lng,p_lat)::geography, p.service_radius_km*1000)
   order by 6 limit 50 $function$;

-- public.nearby_stores
CREATE OR REPLACE FUNCTION public.nearby_stores(p_lat double precision, p_lng double precision, p_vertical vertical DEFAULT NULL::vertical)
 RETURNS TABLE(id uuid, name text, vertical vertical, cover_url text, rating numeric, distance_km numeric, eta_minutes integer, is_open boolean)
 LANGUAGE sql
 STABLE
 SET search_path TO 'public', 'extensions'
AS $function$
  select s.id, s.name, s.vertical, s.cover_url, s.rating,
         round((st_distance(s.location, st_point(p_lng,p_lat)::geography)/1000)::numeric,2),
         s.avg_prep_minutes + ceil(st_distance(s.location, st_point(p_lng,p_lat)::geography)/1000*3)::int,
         s.is_open and s.accepting_orders
  from stores s join service_zones z on z.id=s.zone_id and z.active
  where s.status='approved' and (p_vertical is null or s.vertical = p_vertical)
    and st_dwithin(s.location, st_point(p_lng,p_lat)::geography, s.delivery_radius_km*1000)
    and case when z.boundary is not null then st_covers(z.boundary, st_point(p_lng,p_lat)::geography)
             else st_dwithin(z.center, st_point(p_lng,p_lat)::geography, z.radius_km*1000) end
  order by 8 desc, 6 limit 100
$function$;

-- public.offer_order
CREATE OR REPLACE FUNCTION public.offer_order(p_order uuid, p_rider uuid DEFAULT NULL::uuid)
 RETURNS uuid
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO 'public', 'extensions'
AS $function$
declare o orders; r uuid; aid uuid;
begin
  if not (private.has_role('ops') or coalesce(auth.role(),'')='service_role') then raise exception 'NOT_ALLOWED'; end if;
  select * into o from orders where id=p_order for update;
  if o.rider_id is not null or o.status not in ('accepted','preparing','ready_for_pickup') then raise exception 'NOT_ASSIGNABLE'; end if;
  update delivery_assignments set status='expired' where order_id=o.id and status='offered' and expires_at<now();
  select rd.id into r from riders rd join rider_locations l on l.rider_id=rd.id
   where rd.status='approved' and rd.availability='online' and rd.zone_id=o.zone_id
     and l.updated_at > now()-interval '2 minutes'
     and (p_rider is null or rd.id=p_rider)
     and (o.payment_method<>'cod' or rd.cash_in_hand_paise+o.total_paise <= rd.cash_limit_paise)
     and not exists(select 1 from delivery_assignments d where d.order_id=o.id and d.rider_id=rd.id)
   order by l.location <-> o.pickup_location limit 1;
  if r is null then return null; end if;
  insert into delivery_assignments(order_id,rider_id) values (o.id,r) returning id into aid;
  perform private.notify(r,'delivery_offer','New delivery',o.order_no,jsonb_build_object('assignment_id',aid));
  return aid;
end $function$;

-- public.order_contacts
CREATE OR REPLACE FUNCTION public.order_contacts(p_order uuid)
 RETURNS TABLE(party text, name text, phone text)
 LANGUAGE sql
 STABLE SECURITY DEFINER
 SET search_path TO 'public'
AS $function$
  select x.party, p.full_name, p.phone from orders o
  cross join lateral (values ('rider',o.rider_id,o.user_id), ('customer',o.user_id,o.rider_id)) x(party,who,viewer)
  join profiles p on p.id=x.who
  where o.id=p_order and x.viewer=auth.uid() and o.status not in ('delivered','cancelled','rejected')
$function$;

-- public.place_order
CREATE OR REPLACE FUNCTION public.place_order(p_cart uuid, p_address uuid, p_method payment_method, p_idempotency_key text, p_coupon text DEFAULT NULL::text, p_coins bigint DEFAULT 0, p_tip_paise bigint DEFAULT 0, p_note text DEFAULT NULL::text)
 RETURNS uuid
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO 'public', 'extensions'
AS $function$
declare
  uid uuid := auth.uid(); c carts; s stores; a addresses; z service_zones; cfg app_config; cp coupons;
  ci record; it items; v item_variants; ads jsonb; ad_total bigint; unit bigint; line bigint;
  v_sub bigint := 0; v_tax numeric := 0; v_fee bigint; v_disc bigint := 0; v_coins bigint := 0;
  v_coin_disc bigint := 0; v_total bigint; v_dist numeric; v_id uuid;
begin
  if uid is null or not exists(select 1 from profiles where id=uid and status='active') then raise exception 'NOT_ALLOWED'; end if;
  perform pg_advisory_xact_lock(hashtextextended(uid::text,0));
  select id into v_id from orders where user_id=uid and idempotency_key=p_idempotency_key;
  if v_id is not null then return v_id; end if;

  select * into cfg from app_config where id=1;
  if cfg.maintenance_mode then raise exception 'MAINTENANCE'; end if;
  if p_coins < 0 or p_tip_paise < 0 or p_tip_paise > 100000 then raise exception 'BAD_INPUT'; end if;
  select * into c from carts where id=p_cart and user_id=uid for update;
  if not found then raise exception 'CART_NOT_FOUND'; end if;
  select * into s from stores where id=c.store_id;
  if s.status<>'approved' or not s.is_open or not s.accepting_orders then raise exception 'STORE_CLOSED'; end if;
  select * into a from addresses where id=p_address and user_id=uid;
  if not found then raise exception 'ADDRESS_NOT_FOUND'; end if;
  v_dist := round((st_distance(s.location,a.location)/1000)::numeric,2);
  if v_dist > s.delivery_radius_km then raise exception 'OUT_OF_RANGE'; end if;
  select * into z from service_zones where id=s.zone_id and active;
  if not found then raise exception 'ZONE_INACTIVE'; end if;

  v_id := gen_random_uuid();
  create temp table if not exists _lines (like order_items including defaults) on commit drop;
  truncate _lines;

  for ci in select * from cart_items where cart_id=c.id order by item_id loop
    select * into it from items where id=ci.item_id and store_id=s.id and deleted_at is null for update;
    if not found or not it.available then raise exception 'ITEM_UNAVAILABLE'; end if;
    unit := it.price_paise; v := null;
    if ci.variant_id is not null then
      select * into v from item_variants where id=ci.variant_id and item_id=it.id for update;
      if not found or not v.available then raise exception 'ITEM_UNAVAILABLE'; end if;
      unit := v.price_paise;
    end if;
    select coalesce(jsonb_agg(jsonb_build_object('id',id,'name',name,'price_paise',price_paise)),'[]'),
           coalesce(sum(price_paise),0)
      into ads, ad_total from item_addons where item_id=it.id and available and id = any(ci.addon_ids);
    if jsonb_array_length(ads) <> cardinality(ci.addon_ids) then raise exception 'ADDON_UNAVAILABLE'; end if;

    if it.track_stock then
      if ci.variant_id is null then
        update items set stock=stock-ci.quantity where id=it.id and stock>=ci.quantity;
      else
        update item_variants set stock=stock-ci.quantity where id=v.id and stock>=ci.quantity;
      end if;
      if not found then raise exception 'OUT_OF_STOCK: %', it.name; end if;
      insert into inventory_movements(item_id,variant_id,qty_change,reason,order_id,actor_id)
      values (it.id, ci.variant_id, -ci.quantity, 'sale', v_id, uid);
    end if;

    line := (unit + ad_total) * ci.quantity;
    v_sub := v_sub + line;
    v_tax := v_tax + line * it.tax_pct / 100;
    insert into _lines(order_id,item_id,variant_id,name,unit_label,quantity,unit_price_paise,addons,tax_pct,line_total_paise,stock_tracked)
    values (v_id,it.id,ci.variant_id,it.name,coalesce(v.label,it.unit_label),ci.quantity,unit,ads,it.tax_pct,line,it.track_stock);
  end loop;

  if v_sub = 0 then raise exception 'CART_EMPTY'; end if;
  if v_sub < s.min_order_paise then raise exception 'BELOW_MIN_ORDER'; end if;

  if v_sub >= cfg.free_delivery_above_paise then v_fee := 0;
  else v_fee := round((cfg.delivery_fee_paise + greatest(v_dist-cfg.base_distance_km,0)*cfg.per_km_fee_paise) * z.surge_multiplier);
  end if;

  if nullif(trim(p_coupon),'') is not null then
    select * into cp from coupons where code=upper(trim(p_coupon)) and active
       and now() between starts_at and expires_at for update;
    if not found or v_sub < cp.min_order_paise
       or (cp.vertical is not null and cp.vertical<>s.vertical)
       or (cp.store_id is not null and cp.store_id<>s.id)
       or (cp.first_order_only and exists(select 1 from orders where user_id=uid and status not in ('cancelled','rejected')))
       or (select count(*) from orders where coupon_id=cp.id and status not in ('cancelled','rejected')) >= coalesce(cp.usage_limit,2147483647)
       or (select count(*) from orders where coupon_id=cp.id and user_id=uid and status not in ('cancelled','rejected')) >= cp.per_user_limit
    then raise exception 'COUPON_INVALID'; end if;
    v_disc := case cp.type when 'flat' then cp.value else v_sub*cp.value/100 end;
    v_disc := least(v_disc, v_sub, coalesce(cp.max_discount_paise, v_disc));
  end if;

  if p_coins > 0 and cfg.coin_value_paise > 0 then
    select least(p_coins, coins, floor((v_sub-v_disc)*cfg.max_coin_redeem_pct/100/cfg.coin_value_paise)::bigint)
      into v_coins from wallets where user_id=uid for update;
    v_coin_disc := v_coins * cfg.coin_value_paise;
  end if;

  v_total := v_sub + round(v_tax) + v_fee + s.packing_fee_paise + cfg.platform_fee_paise + p_tip_paise - v_disc - v_coin_disc;

  insert into orders(id,user_id,store_id,zone_id,vertical,status,payment_method,subtotal_paise,tax_paise,
    delivery_fee_paise,packing_fee_paise,platform_fee_paise,tip_paise,discount_paise,coin_discount_paise,coins_redeemed,
    total_paise,coupon_id,address_snapshot,pickup_location,drop_location,distance_km,customer_note,idempotency_key,placed_at)
  values (v_id,uid,s.id,s.zone_id,s.vertical,
    case when p_method='razorpay' then 'pending_payment'::order_status else 'placed' end,
    p_method,v_sub,round(v_tax),v_fee,s.packing_fee_paise,cfg.platform_fee_paise,p_tip_paise,v_disc,v_coin_disc,v_coins,
    v_total,cp.id,to_jsonb(a)-'location',s.location,a.location,v_dist,left(p_note,500),p_idempotency_key,
    case when p_method<>'razorpay' then now() end);
  insert into order_items select * from _lines;
  insert into order_otps(order_id,delivery_otp) values (v_id, lpad((floor(random()*10000))::int::text,4,'0'));

  perform private.post_ledger(uid,'coin','redeem',-v_coins,v_id,'order-coin:'||v_id);
  if p_method='wallet' then
    if (select balance_paise from wallets where user_id=uid) < v_total then raise exception 'INSUFFICIENT_BALANCE'; end if;
    perform private.post_ledger(uid,'money','debit',-v_total,v_id,'order-pay:'||v_id);
    update orders set payment_status='paid' where id=v_id;
  end if;
  insert into payments(user_id,purpose,order_id,method,amount_paise,status)
  values (uid,'order',v_id,p_method,v_total,case when p_method='wallet' then 'paid'::payment_status else 'pending' end);

  delete from carts where id=c.id;
  return v_id;
end $function$;

-- public.provider_account
CREATE OR REPLACE FUNCTION public.provider_account(p_provider uuid DEFAULT auth.uid())
 RETURNS TABLE(commission_pct numeric, cash_due_paise bigint, lat double precision, lng double precision)
 LANGUAGE sql
 STABLE SECURITY DEFINER
 SET search_path TO 'public', 'extensions'
AS $function$ select p.commission_pct, p.cash_due_paise, st_y(p.base_location::geometry), st_x(p.base_location::geometry) from providers p
   where p.id=p_provider and (p_provider=auth.uid() or private.has_role('finance','ops')) $function$;

-- public.reconcile_wallets
CREATE OR REPLACE FUNCTION public.reconcile_wallets()
 RETURNS TABLE(user_id uuid, wallet_balance bigint, ledger_balance bigint, diff bigint)
 LANGUAGE sql
 STABLE SECURITY DEFINER
 SET search_path TO 'pg_catalog', 'public'
AS $function$
  SELECT
    w.user_id,
    w.balance_paise,
    COALESCE(SUM(CASE WHEN l.asset = 'money' THEN l.amount ELSE 0 END), 0)::bigint,
    (w.balance_paise - COALESCE(SUM(CASE WHEN l.asset = 'money' THEN l.amount ELSE 0 END), 0))::bigint
  FROM public.wallets w
  LEFT JOIN public.wallet_ledger l ON l.user_id = w.user_id
  GROUP BY w.user_id, w.balance_paise
  HAVING w.balance_paise <> COALESCE(SUM(CASE WHEN l.asset = 'money' THEN l.amount ELSE 0 END), 0);
$function$;

-- public.record_cash_deposit
CREATE OR REPLACE FUNCTION public.record_cash_deposit(p_rider uuid, p_amount bigint, p_reference text)
 RETURNS void
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO 'public'
AS $function$
begin
  if not private.has_role('finance','ops') then raise exception 'NOT_ALLOWED'; end if;
  insert into rider_cash_deposits(rider_id,amount_paise,reference,received_by) values (p_rider,p_amount,p_reference,auth.uid());
  update riders set cash_in_hand_paise=cash_in_hand_paise-p_amount where id=p_rider;
end $function$;

-- public.respond_to_offer
CREATE OR REPLACE FUNCTION public.respond_to_offer(p_assignment uuid, p_accept boolean)
 RETURNS void
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO 'public'
AS $function$
declare d delivery_assignments; o orders;
begin
  select * into d from delivery_assignments where id=p_assignment and rider_id=auth.uid() for update;
  if not found or d.status<>'offered' or d.expires_at<now() then raise exception 'OFFER_EXPIRED'; end if;
  if p_accept then
    select * into o from orders where id=d.order_id for update;
    if o.rider_id is not null or o.status not in ('accepted','preparing','ready_for_pickup') then raise exception 'NOT_ASSIGNABLE'; end if;
    update riders set availability='busy' where id=auth.uid() and availability='online' and status='approved';
    if not found then raise exception 'RIDER_NOT_AVAILABLE'; end if;
    update orders set rider_id=auth.uid() where id=o.id;
  end if;
  update delivery_assignments set status=case when p_accept then 'accepted'::assignment_status else 'declined' end,
    responded_at=now() where id=d.id;
end $function$;

-- public.rider_deliver
CREATE OR REPLACE FUNCTION public.rider_deliver(p_order uuid, p_otp text)
 RETURNS boolean
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO 'public'
AS $function$
declare o orders; k order_otps; s stores; cfg app_config; comm bigint; tds bigint; pay bigint; base bigint; v_pct numeric; upi boolean;
begin
  select * into o from orders where id=p_order and rider_id=auth.uid() and status='picked_up' for update;
  if not found then raise exception 'NOT_ALLOWED'; end if;
  select * into k from order_otps where order_id=o.id for update;
  if k.attempts>=5 then raise exception 'OTP_LOCKED'; end if;
  if k.delivery_otp is distinct from p_otp then
    update order_otps set attempts=attempts+1 where order_id=o.id; return false;
  end if;
  select * into s from stores where id=o.store_id;
  select * into cfg from app_config where id=1;
  upi := o.payment_method='upi_on_delivery';

  update orders set status='delivered', delivered_at=now(),
    payment_status=case when upi then 'pending'::payment_status else 'paid'::payment_status end where id=o.id;
  if not upi then update payments set status='paid', updated_at=now() where order_id=o.id and status='pending'; end if;
  if o.payment_method in ('cod','upi_on_delivery') then
    insert into cash_collections(order_id,collector_id,collector_role,mode,expected_paise,collected_paise,status)
    values (o.id,o.rider_id,'rider',o.payment_method::text,o.total_paise,case when upi then 0 else o.total_paise end,
            case when upi then 'pending_verification'::collection_status else 'collected_cod'::collection_status end);
  end if;

  select r.pct into v_pct from commission_rules r where r.active and now()>=r.starts_at and (r.ends_at is null or now()<r.ends_at)
     and (r.store_id is null or r.store_id=o.store_id) and (r.zone_id is null or r.zone_id=o.zone_id) and (r.vertical is null or r.vertical=o.vertical)
   order by (r.store_id is not null) desc, (r.zone_id is not null) desc, r.starts_at desc limit 1;
  base := o.subtotal_paise + o.packing_fee_paise;
  comm := round(o.subtotal_paise*coalesce(v_pct,s.commission_pct)/100);
  tds  := round(base*cfg.tds_pct/100);
  insert into earnings(payee_type,payee_id,order_id,gross_paise,commission_paise,tds_paise,net_paise)
  values ('store',o.store_id,o.id,base,comm,tds,base-comm-tds);
  pay := cfg.rider_base_pay_paise + round(o.distance_km*cfg.rider_per_km_paise) + o.tip_paise;
  insert into earnings(payee_type,payee_id,order_id,gross_paise,net_paise) values ('rider',o.rider_id,o.id,pay,pay);

  update riders set availability='online',
    cash_in_hand_paise = cash_in_hand_paise + case when o.payment_method='cod' then o.total_paise else 0 end
  where id=o.rider_id;
  update delivery_assignments set status='completed' where order_id=o.id and status='accepted';
  return true;
end $function$;

-- public.rider_pickup
CREATE OR REPLACE FUNCTION public.rider_pickup(p_order uuid)
 RETURNS void
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO 'public'
AS $function$
begin
  update orders set status='picked_up' where id=p_order and rider_id=auth.uid() and status='ready_for_pickup';
  if not found then raise exception 'NOT_ALLOWED'; end if;
end $function$;

-- public.set_rider_online
CREATE OR REPLACE FUNCTION public.set_rider_online(p_online boolean)
 RETURNS void
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO 'public'
AS $function$
begin
  update riders set availability = case when p_online then 'online'::rider_availability else 'offline' end
   where id=auth.uid() and status='approved' and availability<>'busy';
  if not found then raise exception 'NOT_ALLOWED'; end if;
  update rider_shifts set ended_at=now() where rider_id=auth.uid() and ended_at is null and not p_online;
  if p_online and not exists(select 1 from rider_shifts where rider_id=auth.uid() and ended_at is null) then
    insert into rider_shifts(rider_id) values (auth.uid());
  end if;
end $function$;

-- public.settle_provider_dues
CREATE OR REPLACE FUNCTION public.settle_provider_dues(p_provider uuid, p_amount_paise bigint)
 RETURNS void
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO 'public'
AS $function$
begin
  if not private.has_role('finance') then raise exception 'NOT_ALLOWED'; end if;
  update providers set cash_due_paise=cash_due_paise-p_amount_paise
   where id=p_provider and p_amount_paise>0 and cash_due_paise>=p_amount_paise;
  if not found then raise exception 'BAD_AMOUNT'; end if;
  insert into audit_log(actor_id,table_name,action,row_key,new_data)
  values (auth.uid(),'providers','dues_settled',p_provider::text,jsonb_build_object('amount_paise',p_amount_paise));
end $function$;

-- public.submit_review
CREATE OR REPLACE FUNCTION public.submit_review(p_order uuid, p_booking uuid, p_target payee_type, p_rating integer, p_comment text DEFAULT NULL::text)
 RETURNS void
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO 'public'
AS $function$
declare t uuid;
begin
  if p_order is not null and p_booking is null and p_target in ('store','rider') then
    select case when p_target='store' then store_id else rider_id end into t
      from orders where id=p_order and user_id=auth.uid() and status='delivered';
  elsif p_booking is not null and p_order is null and p_target='provider' then
    select provider_id into t from bookings where id=p_booking and user_id=auth.uid() and status='completed';
  end if;
  if t is null then raise exception 'NOT_ALLOWED'; end if;
  insert into reviews(user_id,order_id,booking_id,target_type,target_id,rating,comment)
  values (auth.uid(),p_order,p_booking,p_target,t,p_rating,p_comment);
end $function$;

-- public.unassign_rider
CREATE OR REPLACE FUNCTION public.unassign_rider(p_order uuid)
 RETURNS void
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO 'public'
AS $function$
declare r uuid;
begin
  if not private.has_role('ops') then raise exception 'NOT_ALLOWED'; end if;
  select rider_id into r from orders where id=p_order and status in ('accepted','preparing','ready_for_pickup') for update;
  if r is null then raise exception 'NOT_ASSIGNED'; end if;
  update orders set rider_id=null where id=p_order;
  update delivery_assignments set status='cancelled' where order_id=p_order and rider_id=r;
  update riders set availability='online' where id=r;
end $function$;

-- public.update_booking_status
CREATE OR REPLACE FUNCTION public.update_booking_status(p_booking uuid, p_status booking_status, p_otp text DEFAULT NULL::text, p_extra_paise bigint DEFAULT 0)
 RETURNS boolean
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO 'public'
AS $function$
declare b bookings; k booking_otps; pr providers; cfg app_config; base bigint; comm bigint; tds bigint; cash boolean;
begin
  select * into b from bookings where id=p_booking and provider_id=auth.uid() for update;
  if not found then raise exception 'NOT_ALLOWED'; end if;
  if (b.status,p_status) in (('requested','rejected'),('confirmed','rejected')) then
    perform private.close_booking(b.id,'rejected','Rejected by provider',auth.uid()); return true;
  end if;
  if (b.status,p_status) not in (('requested','confirmed'),('confirmed','on_the_way'),('on_the_way','in_progress'),('in_progress','completed'))
  then raise exception 'INVALID_TRANSITION % -> %', b.status, p_status; end if;
  if p_status='in_progress' then
    select * into k from booking_otps where booking_id=b.id for update;
    if k.attempts>=5 then raise exception 'OTP_LOCKED'; end if;
    if k.start_otp is distinct from p_otp then
      update booking_otps set attempts=attempts+1 where booking_id=b.id; return false;
    end if;
  end if;
  if p_status<>'completed' then update bookings set status=p_status where id=b.id; return true; end if;

  cash := b.payment_method in ('cod','upi_on_delivery');
  if p_extra_paise<0 or p_extra_paise>2000000 or (p_extra_paise>0 and not cash) then raise exception 'BAD_EXTRA'; end if;
  select * into pr from providers where id=b.provider_id;
  select * into cfg from app_config where id=1;
  base := b.price_paise + b.visiting_fee_paise + p_extra_paise;
  comm := round(base*pr.commission_pct/100);
  tds  := round(base*cfg.tds_pct/100);
  update bookings set status='completed', completed_at=now(), extra_paise=p_extra_paise,
     total_paise=total_paise+p_extra_paise, payment_status='paid' where id=b.id;
  update payments set status='paid', amount_paise=amount_paise+p_extra_paise, updated_at=now()
   where booking_id=b.id and status='pending';
  insert into earnings(payee_type,payee_id,booking_id,gross_paise,commission_paise,tds_paise,net_paise)
  values ('provider',b.provider_id,b.id,base,comm,tds,base-comm-tds);
  if cash then
    update providers set cash_due_paise = cash_due_paise + comm + tds + b.tax_paise + b.platform_fee_paise where id=b.provider_id;
    update earnings set net_paise=0 where booking_id=b.id and payee_type='provider';
  end if;
  return true;
end $function$;

-- public.update_order_status
CREATE OR REPLACE FUNCTION public.update_order_status(p_order uuid, p_status order_status, p_note text DEFAULT NULL::text)
 RETURNS void
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO 'public'
AS $function$
declare o orders; admin boolean := private.has_role('ops');
begin
  select * into o from orders where id=p_order for update;
  if not found then raise exception 'NOT_FOUND'; end if;
  if not (admin or private.store_access(o.store_id,'orders')) then raise exception 'NOT_ALLOWED'; end if;
  if (o.status,p_status) in (('placed','rejected'),('accepted','rejected')) then
    perform private.close_order(o.id,'rejected',coalesce(p_note,'Rejected by store'),auth.uid()); return;
  end if;
  if (o.status,p_status) not in (('placed','accepted'),('accepted','preparing'),('preparing','ready_for_pickup'))
  then raise exception 'INVALID_TRANSITION % -> %', o.status, p_status; end if;
  update orders set status=p_status where id=o.id;
end $function$;

-- public.update_rider_location
CREATE OR REPLACE FUNCTION public.update_rider_location(p_lat double precision, p_lng double precision, p_heading real DEFAULT NULL::real, p_speed real DEFAULT NULL::real, p_accuracy real DEFAULT NULL::real, p_battery integer DEFAULT NULL::integer)
 RETURNS void
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO 'public', 'extensions'
AS $function$
declare oid uuid; pt geography := st_point(p_lng,p_lat)::geography;
begin
  if not exists(select 1 from riders where id=auth.uid() and status='approved' and availability<>'offline')
  then raise exception 'NOT_ALLOWED'; end if;
  if p_lat not between -90 and 90 or p_lng not between -180 and 180 then raise exception 'BAD_INPUT'; end if;
  insert into rider_locations(rider_id,location,heading,speed_kmh,accuracy_m,battery_pct)
  values (auth.uid(),pt,p_heading,p_speed,p_accuracy,p_battery)
  on conflict (rider_id) do update set location=excluded.location, heading=excluded.heading,
    speed_kmh=excluded.speed_kmh, accuracy_m=excluded.accuracy_m, battery_pct=excluded.battery_pct, updated_at=now();
  select id into oid from orders where rider_id=auth.uid() and status='picked_up' limit 1;
  if oid is not null and not exists(select 1 from rider_location_history
       where order_id=oid and recorded_at > now()-interval '30 seconds') then
    insert into rider_location_history(rider_id,order_id,location) values (auth.uid(),oid,pt);
  end if;
end $function$;

-- ============================================================================
-- 6. COLUMN-LEVEL GRANTS (stores, providers, notifications)
-- ============================================================================
GRANT SELECT (body,created_at,data,id,read_at,title,type,user_id) ON public.notifications TO anon;
GRANT UPDATE (body,created_at,data,id,read_at,title,type,user_id) ON public.notifications TO anon;
GRANT SELECT (body,created_at,data,id,read_at,title,type,user_id) ON public.notifications TO authenticated;
GRANT UPDATE (read_at) ON public.notifications TO authenticated;
GRANT SELECT (bio,created_at,display_name,experience_years,id,is_available,photo_url,rating,rating_count,service_radius_km,skills,status,updated_at,visiting_fee_paise,zone_id) ON public.providers TO anon;
GRANT UPDATE (base_location,bio,cash_due_paise,commission_pct,created_at,display_name,experience_years,id,is_available,photo_url,rating,rating_count,service_radius_km,skills,status,updated_at,visiting_fee_paise,zone_id) ON public.providers TO anon;
GRANT SELECT (bio,created_at,display_name,experience_years,id,is_available,photo_url,rating,rating_count,service_radius_km,skills,status,updated_at,visiting_fee_paise,zone_id) ON public.providers TO authenticated;
GRANT UPDATE (base_location,bio,cash_due_paise,commission_pct,created_at,display_name,experience_years,id,is_available,photo_url,rating,rating_count,service_radius_km,skills,status,updated_at,visiting_fee_paise,zone_id) ON public.providers TO authenticated;
GRANT SELECT (accepting_orders,address,avg_prep_minutes,city,cost_for_two_paise,cover_url,created_at,delivery_radius_km,id,is_open,location,logo_url,min_order_paise,name,owner_id,packing_fee_paise,phone,pincode,rating,rating_count,status,tagline,updated_at,veg_only,vertical,zone_id) ON public.stores TO anon;
GRANT UPDATE (accepting_orders,address,avg_prep_minutes,city,commission_pct,cost_for_two_paise,cover_url,created_at,delivery_radius_km,id,is_open,location,logo_url,min_order_paise,name,owner_id,packing_fee_paise,phone,pincode,rating,rating_count,status,tagline,updated_at,veg_only,vertical,zone_id) ON public.stores TO anon;
GRANT SELECT (accepting_orders,address,avg_prep_minutes,city,cost_for_two_paise,cover_url,created_at,delivery_radius_km,id,is_open,location,logo_url,min_order_paise,name,owner_id,packing_fee_paise,phone,pincode,rating,rating_count,status,tagline,updated_at,veg_only,vertical,zone_id) ON public.stores TO authenticated;
GRANT UPDATE (accepting_orders,address,avg_prep_minutes,city,commission_pct,cost_for_two_paise,cover_url,created_at,delivery_radius_km,id,is_open,location,logo_url,min_order_paise,name,owner_id,packing_fee_paise,phone,pincode,rating,rating_count,status,tagline,updated_at,veg_only,vertical,zone_id) ON public.stores TO authenticated;

-- ============================================================================
-- 7. ROW LEVEL SECURITY POLICIES (128 public + storage policies)
-- ============================================================================
CREATE POLICY manage ON public.addon_groups AS PERMISSIVE FOR ALL TO public USING ((EXISTS ( SELECT 1
   FROM items i
  WHERE ((i.id = addon_groups.item_id) AND (private.store_access(i.store_id, 'menu'::text) OR private.has_role(VARIADIC ARRAY['catalog'::app_role]))))));
CREATE POLICY read ON public.addon_groups AS PERMISSIVE FOR SELECT TO public USING ((EXISTS ( SELECT 1
   FROM items i
  WHERE (i.id = addon_groups.item_id))));
CREATE POLICY own ON public.addresses AS PERMISSIVE FOR ALL TO public USING ((user_id = auth.uid()));
CREATE POLICY admin ON public.app_config AS PERMISSIVE FOR UPDATE TO public USING (private.has_role(VARIADIC ARRAY['super_admin'::app_role]));
CREATE POLICY read ON public.app_config AS PERMISSIVE FOR SELECT TO public USING (true);
CREATE POLICY read ON public.audit_log AS PERMISSIVE FOR SELECT TO public USING (private.has_role(VARIADIC ARRAY['super_admin'::app_role]));
CREATE POLICY admin ON public.banners AS PERMISSIVE FOR ALL TO public USING (private.has_role(VARIADIC ARRAY['catalog'::app_role, 'ops'::app_role]));
CREATE POLICY read ON public.banners AS PERMISSIVE FOR SELECT TO public USING ((active OR private.is_admin()));
CREATE POLICY read ON public.booking_events AS PERMISSIVE FOR SELECT TO public USING (private.can_see_booking(booking_id));
CREATE POLICY read ON public.booking_otps AS PERMISSIVE FOR SELECT TO public USING ((EXISTS ( SELECT 1
   FROM bookings b
  WHERE ((b.id = booking_otps.booking_id) AND (b.user_id = auth.uid())))));
CREATE POLICY manage ON public.booking_reschedules AS PERMISSIVE FOR ALL TO public USING (private.has_role(VARIADIC ARRAY['ops'::app_role, 'support'::app_role]));
CREATE POLICY read ON public.booking_reschedules AS PERMISSIVE FOR SELECT TO public USING (private.can_see_booking(booking_id));
CREATE POLICY read ON public.bookings AS PERMISSIVE FOR SELECT TO public USING (((user_id = auth.uid()) OR private.is_admin() OR ((provider_id = auth.uid()) AND (status <> 'pending_payment'::booking_status))));
CREATE POLICY manage ON public.campaigns AS PERMISSIVE FOR ALL TO public USING (private.has_role(VARIADIC ARRAY['ops'::app_role, 'catalog'::app_role]));
CREATE POLICY manage ON public.cancellation_policies AS PERMISSIVE FOR ALL TO authenticated USING (private.has_role(VARIADIC ARRAY['ops'::app_role]));
CREATE POLICY read ON public.cancellation_policies AS PERMISSIVE FOR SELECT TO public USING (active);
CREATE POLICY own ON public.cart_items AS PERMISSIVE FOR ALL TO public USING ((EXISTS ( SELECT 1
   FROM carts c
  WHERE ((c.id = cart_items.cart_id) AND (c.user_id = auth.uid())))));
CREATE POLICY own ON public.carts AS PERMISSIVE FOR ALL TO public USING ((user_id = auth.uid()));
CREATE POLICY admin ON public.categories AS PERMISSIVE FOR ALL TO public USING (private.has_role(VARIADIC ARRAY['catalog'::app_role]));
CREATE POLICY read ON public.categories AS PERMISSIVE FOR SELECT TO public USING ((active OR private.is_admin()));
CREATE POLICY manage ON public.commission_rules AS PERMISSIVE FOR ALL TO public USING (private.has_role(VARIADIC ARRAY['finance'::app_role]));
CREATE POLICY consent_select_own ON public.consent_records AS PERMISSIVE FOR SELECT TO authenticated USING (((user_id = auth.uid()) OR private.is_super_admin()));
CREATE POLICY admin ON public.coupons AS PERMISSIVE FOR ALL TO public USING (private.has_role(VARIADIC ARRAY['ops'::app_role, 'finance'::app_role]));
CREATE POLICY read ON public.coupons AS PERMISSIVE FOR SELECT TO public USING (((active AND ((now() >= starts_at) AND (now() <= expires_at))) OR private.is_admin()));
CREATE POLICY manage ON public.cuisines AS PERMISSIVE FOR ALL TO public USING (private.has_role(VARIADIC ARRAY['catalog'::app_role]));
CREATE POLICY read ON public.cuisines AS PERMISSIVE FOR SELECT TO public USING (true);
CREATE POLICY read ON public.delivery_assignments AS PERMISSIVE FOR SELECT TO public USING (((rider_id = auth.uid()) OR private.is_admin()));
CREATE POLICY own ON public.device_tokens AS PERMISSIVE FOR ALL TO public USING ((user_id = auth.uid()));
CREATE POLICY read ON public.earnings AS PERMISSIVE FOR SELECT TO public USING ((private.has_role(VARIADIC ARRAY['finance'::app_role]) OR ((payee_type = ANY (ARRAY['rider'::payee_type, 'provider'::payee_type])) AND (payee_id = auth.uid())) OR ((payee_type = 'store'::payee_type) AND private.store_access(payee_id, 'owner'::text))));
CREATE POLICY own ON public.favorites AS PERMISSIVE FOR ALL TO public USING ((user_id = auth.uid()));
CREATE POLICY read ON public.inventory_movements AS PERMISSIVE FOR SELECT TO public USING (((EXISTS ( SELECT 1
   FROM items i
  WHERE ((i.id = inventory_movements.item_id) AND private.store_access(i.store_id)))) OR private.is_admin()));
CREATE POLICY read ON public.invoices AS PERMISSIVE FOR SELECT TO public USING (((user_id = auth.uid()) OR private.has_role(VARIADIC ARRAY['finance'::app_role])));
CREATE POLICY manage ON public.item_addons AS PERMISSIVE FOR ALL TO public USING ((EXISTS ( SELECT 1
   FROM items i
  WHERE ((i.id = item_addons.item_id) AND (private.store_access(i.store_id, 'menu'::text) OR private.has_role(VARIADIC ARRAY['catalog'::app_role]))))));
CREATE POLICY read ON public.item_addons AS PERMISSIVE FOR SELECT TO public USING ((EXISTS ( SELECT 1
   FROM items i
  WHERE (i.id = item_addons.item_id))));
CREATE POLICY manage ON public.item_batches AS PERMISSIVE FOR ALL TO public USING (((EXISTS ( SELECT 1
   FROM items i
  WHERE ((i.id = item_batches.item_id) AND private.store_access(i.store_id, 'stock'::text)))) OR private.has_role(VARIADIC ARRAY['ops'::app_role])));
CREATE POLICY manage ON public.item_variants AS PERMISSIVE FOR ALL TO public USING ((EXISTS ( SELECT 1
   FROM items i
  WHERE ((i.id = item_variants.item_id) AND (private.store_access(i.store_id, 'menu'::text) OR private.has_role(VARIADIC ARRAY['catalog'::app_role]))))));
CREATE POLICY read ON public.item_variants AS PERMISSIVE FOR SELECT TO public USING ((EXISTS ( SELECT 1
   FROM items i
  WHERE (i.id = item_variants.item_id))));
CREATE POLICY manage ON public.items AS PERMISSIVE FOR ALL TO public USING ((private.store_access(store_id, 'menu'::text) OR private.has_role(VARIADIC ARRAY['catalog'::app_role])));
CREATE POLICY read ON public.items AS PERMISSIVE FOR SELECT TO public USING ((((deleted_at IS NULL) AND (EXISTS ( SELECT 1
   FROM stores s
  WHERE ((s.id = items.store_id) AND (s.status = 'approved'::approval_status))))) OR private.store_access(store_id) OR private.is_admin()));
CREATE POLICY media_assets_public_read ON public.media_assets AS PERMISSIVE FOR SELECT TO anon,authenticated USING (((is_public = true) OR (owner_id = auth.uid())));
CREATE POLICY manage ON public.menu_sections AS PERMISSIVE FOR ALL TO public USING ((private.store_access(store_id, 'menu'::text) OR private.has_role(VARIADIC ARRAY['catalog'::app_role])));
CREATE POLICY read ON public.menu_sections AS PERMISSIVE FOR SELECT TO public USING (true);
CREATE POLICY manage ON public.notification_templates AS PERMISSIVE FOR ALL TO public USING (private.has_role(VARIADIC ARRAY['ops'::app_role, 'catalog'::app_role]));
CREATE POLICY mark ON public.notifications AS PERMISSIVE FOR UPDATE TO public USING ((user_id = auth.uid()));
CREATE POLICY read ON public.notifications AS PERMISSIVE FOR SELECT TO public USING ((user_id = auth.uid()));
CREATE POLICY manage ON public.order_adjustments AS PERMISSIVE FOR ALL TO public USING (private.has_role(VARIADIC ARRAY['support'::app_role, 'finance'::app_role]));
CREATE POLICY read ON public.order_adjustments AS PERMISSIVE FOR SELECT TO public USING (private.can_see_order(order_id));
CREATE POLICY read ON public.order_events AS PERMISSIVE FOR SELECT TO public USING (private.can_see_order(order_id));
CREATE POLICY read ON public.order_items AS PERMISSIVE FOR SELECT TO public USING (private.can_see_order(order_id));
CREATE POLICY read ON public.order_otps AS PERMISSIVE FOR SELECT TO public USING ((EXISTS ( SELECT 1
   FROM orders o
  WHERE ((o.id = order_otps.order_id) AND (o.user_id = auth.uid())))));
CREATE POLICY read ON public.orders AS PERMISSIVE FOR SELECT TO public USING (private.can_see_order(id));
CREATE POLICY read ON public.payments AS PERMISSIVE FOR SELECT TO public USING (((user_id = auth.uid()) OR private.has_role(VARIADIC ARRAY['finance'::app_role, 'support'::app_role])));
CREATE POLICY manage ON public.payout_adjustments AS PERMISSIVE FOR ALL TO public USING (private.has_role(VARIADIC ARRAY['finance'::app_role]));
CREATE POLICY finance ON public.payouts AS PERMISSIVE FOR UPDATE TO public USING (private.has_role(VARIADIC ARRAY['finance'::app_role]));
CREATE POLICY read ON public.payouts AS PERMISSIVE FOR SELECT TO public USING ((private.has_role(VARIADIC ARRAY['finance'::app_role]) OR ((payee_type = ANY (ARRAY['rider'::payee_type, 'provider'::payee_type])) AND (payee_id = auth.uid())) OR ((payee_type = 'store'::payee_type) AND private.store_access(payee_id, 'owner'::text))));
CREATE POLICY manage ON public.platform_ledger AS PERMISSIVE FOR ALL TO public USING (private.has_role(VARIADIC ARRAY['finance'::app_role]));
CREATE POLICY privacy_select_own ON public.privacy_requests AS PERMISSIVE FOR SELECT TO authenticated USING (((user_id = auth.uid()) OR private.is_super_admin()));
CREATE POLICY own_read ON public.profiles AS PERMISSIVE FOR SELECT TO public USING (((id = auth.uid()) OR private.is_admin()));
CREATE POLICY own_update ON public.profiles AS PERMISSIVE FOR UPDATE TO public USING (((id = auth.uid()) OR private.has_role(VARIADIC ARRAY['ops'::app_role, 'support'::app_role])));
CREATE POLICY manage ON public.provider_availability AS PERMISSIVE FOR ALL TO public USING (((provider_id = auth.uid()) OR private.has_role(VARIADIC ARRAY['ops'::app_role])));
CREATE POLICY read ON public.provider_availability AS PERMISSIVE FOR SELECT TO public USING (true);
CREATE POLICY manage ON public.provider_packages AS PERMISSIVE FOR ALL TO public USING (((provider_id = auth.uid()) OR private.has_role(VARIADIC ARRAY['ops'::app_role])));
CREATE POLICY read ON public.provider_packages AS PERMISSIVE FOR SELECT TO public USING (true);
CREATE POLICY admin ON public.provider_private AS PERMISSIVE FOR ALL TO public USING (private.has_role(VARIADIC ARRAY['ops'::app_role]));
CREATE POLICY own ON public.provider_private AS PERMISSIVE FOR SELECT TO public USING (((provider_id = auth.uid()) OR private.has_role(VARIADIC ARRAY['ops'::app_role, 'finance'::app_role])));
CREATE POLICY own_insert ON public.provider_private AS PERMISSIVE FOR INSERT TO public WITH CHECK (((provider_id = auth.uid()) AND (NOT police_verified)));
CREATE POLICY manage ON public.provider_time_off AS PERMISSIVE FOR ALL TO public USING (((provider_id = auth.uid()) OR private.has_role(VARIADIC ARRAY['ops'::app_role])));
CREATE POLICY apply ON public.providers AS PERMISSIVE FOR INSERT TO public WITH CHECK (((id = auth.uid()) AND (status = 'pending'::approval_status) AND (commission_pct = (15)::numeric) AND (cash_due_paise = 0) AND (rating = (0)::numeric) AND (rating_count = 0)));
CREATE POLICY manage ON public.providers AS PERMISSIVE FOR UPDATE TO public USING (((id = auth.uid()) OR private.has_role(VARIADIC ARRAY['ops'::app_role])));
CREATE POLICY read ON public.providers AS PERMISSIVE FOR SELECT TO public USING (((status = 'approved'::approval_status) OR (id = auth.uid()) OR private.is_admin()));
CREATE POLICY manage ON public.purchase_order_items AS PERMISSIVE FOR ALL TO public USING ((EXISTS ( SELECT 1
   FROM purchase_orders p
  WHERE ((p.id = purchase_order_items.purchase_order_id) AND (private.store_access(p.store_id, 'stock'::text) OR private.has_role(VARIADIC ARRAY['ops'::app_role]))))));
CREATE POLICY manage ON public.purchase_orders AS PERMISSIVE FOR ALL TO public USING ((private.store_access(store_id, 'stock'::text) OR private.has_role(VARIADIC ARRAY['ops'::app_role]))) WITH CHECK (((private.store_access(store_id, 'stock'::text) OR private.has_role(VARIADIC ARRAY['ops'::app_role])) AND (EXISTS ( SELECT 1
   FROM suppliers s
  WHERE ((s.id = purchase_orders.supplier_id) AND (s.store_id = purchase_orders.store_id))))));
CREATE POLICY quote_select_own ON public.quote_snapshots AS PERMISSIVE FOR SELECT TO authenticated USING (((user_id = auth.uid()) OR private.can_manage_operations()));
CREATE POLICY read ON public.refunds AS PERMISSIVE FOR SELECT TO public USING (((EXISTS ( SELECT 1
   FROM payments p
  WHERE ((p.id = refunds.payment_id) AND (p.user_id = auth.uid())))) OR private.has_role(VARIADIC ARRAY['finance'::app_role, 'support'::app_role])));
CREATE POLICY read ON public.reviews AS PERMISSIVE FOR SELECT TO public USING ((published OR (user_id = auth.uid()) OR private.is_admin()));
CREATE POLICY reply ON public.reviews AS PERMISSIVE FOR UPDATE TO public USING ((((target_type = 'store'::payee_type) AND private.store_access(target_id, 'owner'::text)) OR ((target_type = 'provider'::payee_type) AND (target_id = auth.uid())) OR private.has_role(VARIADIC ARRAY['support'::app_role])));
CREATE POLICY read ON public.rider_cash_deposits AS PERMISSIVE FOR SELECT TO public USING (((rider_id = auth.uid()) OR private.has_role(VARIADIC ARRAY['finance'::app_role, 'ops'::app_role])));
CREATE POLICY manage ON public.rider_incentive_progress AS PERMISSIVE FOR ALL TO public USING (private.has_role(VARIADIC ARRAY['ops'::app_role]));
CREATE POLICY read ON public.rider_incentive_progress AS PERMISSIVE FOR SELECT TO public USING (((rider_id = auth.uid()) OR private.has_role(VARIADIC ARRAY['ops'::app_role, 'finance'::app_role])));
CREATE POLICY manage ON public.rider_incentives AS PERMISSIVE FOR ALL TO public USING (private.has_role(VARIADIC ARRAY['ops'::app_role]));
CREATE POLICY read ON public.rider_incentives AS PERMISSIVE FOR SELECT TO public USING ((active OR private.has_role(VARIADIC ARRAY['ops'::app_role])));
CREATE POLICY read ON public.rider_location_history AS PERMISSIVE FOR SELECT TO public USING (((rider_id = auth.uid()) OR private.has_role(VARIADIC ARRAY['ops'::app_role, 'support'::app_role])));
CREATE POLICY read ON public.rider_locations AS PERMISSIVE FOR SELECT TO public USING (((rider_id = auth.uid()) OR private.has_role(VARIADIC ARRAY['ops'::app_role, 'support'::app_role]) OR (EXISTS ( SELECT 1
   FROM orders o
  WHERE ((o.rider_id = rider_locations.rider_id) AND (o.user_id = auth.uid()) AND (o.status = 'picked_up'::order_status))))));
CREATE POLICY own ON public.rider_private AS PERMISSIVE FOR ALL TO public USING (((rider_id = auth.uid()) OR private.has_role(VARIADIC ARRAY['ops'::app_role, 'finance'::app_role])));
CREATE POLICY read ON public.rider_shifts AS PERMISSIVE FOR SELECT TO public USING (((rider_id = auth.uid()) OR private.is_admin()));
CREATE POLICY admin ON public.riders AS PERMISSIVE FOR UPDATE TO public USING (private.has_role(VARIADIC ARRAY['ops'::app_role]));
CREATE POLICY apply ON public.riders AS PERMISSIVE FOR INSERT TO public WITH CHECK (((id = auth.uid()) AND (status = 'pending'::approval_status) AND (availability = 'offline'::rider_availability) AND (cash_in_hand_paise = 0) AND (cash_limit_paise = 300000) AND (rating = (0)::numeric) AND (rating_count = 0)));
CREATE POLICY read ON public.riders AS PERMISSIVE FOR SELECT TO public USING (((id = auth.uid()) OR private.is_admin()));
CREATE POLICY admin ON public.service_packages AS PERMISSIVE FOR ALL TO public USING (private.has_role(VARIADIC ARRAY['catalog'::app_role]));
CREATE POLICY read ON public.service_packages AS PERMISSIVE FOR SELECT TO public USING ((active OR private.is_admin()));
CREATE POLICY admin ON public.service_zones AS PERMISSIVE FOR ALL TO public USING (private.has_role(VARIADIC ARRAY['ops'::app_role]));
CREATE POLICY read ON public.service_zones AS PERMISSIVE FOR SELECT TO public USING ((active OR private.is_admin()));
CREATE POLICY manage ON public.store_cuisines AS PERMISSIVE FOR ALL TO public USING ((private.store_access(store_id, 'menu'::text) OR private.has_role(VARIADIC ARRAY['catalog'::app_role])));
CREATE POLICY read ON public.store_cuisines AS PERMISSIVE FOR SELECT TO public USING (true);
CREATE POLICY manage ON public.store_hours AS PERMISSIVE FOR ALL TO public USING ((private.store_access(store_id, 'owner'::text) OR private.has_role(VARIADIC ARRAY['ops'::app_role])));
CREATE POLICY read ON public.store_hours AS PERMISSIVE FOR SELECT TO public USING (true);
CREATE POLICY owner ON public.store_private AS PERMISSIVE FOR ALL TO public USING ((private.store_access(store_id, 'owner'::text) OR private.has_role(VARIADIC ARRAY['finance'::app_role, 'ops'::app_role])));
CREATE POLICY manage ON public.store_staff AS PERMISSIVE FOR ALL TO public USING ((private.store_access(store_id, 'owner'::text) OR private.has_role(VARIADIC ARRAY['ops'::app_role])));
CREATE POLICY read ON public.store_staff AS PERMISSIVE FOR SELECT TO public USING (((user_id = auth.uid()) OR private.store_access(store_id, 'owner'::text) OR private.is_admin()));
CREATE POLICY apply ON public.stores AS PERMISSIVE FOR INSERT TO public WITH CHECK (((owner_id = auth.uid()) AND (status = 'pending'::approval_status) AND (commission_pct = (18)::numeric) AND (rating = (0)::numeric) AND (rating_count = 0)));
CREATE POLICY manage ON public.stores AS PERMISSIVE FOR UPDATE TO public USING (((owner_id = auth.uid()) OR private.has_role(VARIADIC ARRAY['ops'::app_role])));
CREATE POLICY read ON public.stores AS PERMISSIVE FOR SELECT TO public USING (((status = 'approved'::approval_status) OR (owner_id = auth.uid()) OR private.store_access(id) OR private.is_admin()));
CREATE POLICY manage ON public.substitution_requests AS PERMISSIVE FOR ALL TO public USING (private.has_role(VARIADIC ARRAY['ops'::app_role, 'support'::app_role]));
CREATE POLICY read ON public.substitution_requests AS PERMISSIVE FOR SELECT TO public USING (private.can_see_order(order_id));
CREATE POLICY manage ON public.suppliers AS PERMISSIVE FOR ALL TO public USING ((private.store_access(store_id, 'stock'::text) OR private.has_role(VARIADIC ARRAY['ops'::app_role])));
CREATE POLICY open ON public.support_tickets AS PERMISSIVE FOR INSERT TO public WITH CHECK (((user_id = auth.uid()) AND (status = 'open'::ticket_status) AND (assigned_to IS NULL) AND (resolution IS NULL) AND ((order_id IS NULL) OR private.can_see_order(order_id)) AND ((booking_id IS NULL) OR private.can_see_booking(booking_id))));
CREATE POLICY read ON public.support_tickets AS PERMISSIVE FOR SELECT TO public USING (((user_id = auth.uid()) OR private.has_role(VARIADIC ARRAY['support'::app_role, 'ops'::app_role])));
CREATE POLICY work ON public.support_tickets AS PERMISSIVE FOR UPDATE TO public USING (private.has_role(VARIADIC ARRAY['support'::app_role, 'ops'::app_role]));
CREATE POLICY manage ON public.surge_rules AS PERMISSIVE FOR ALL TO authenticated USING (private.has_role(VARIADIC ARRAY['ops'::app_role]));
CREATE POLICY read ON public.surge_rules AS PERMISSIVE FOR SELECT TO public USING (active);
CREATE POLICY read ON public.ticket_messages AS PERMISSIVE FOR SELECT TO public USING ((EXISTS ( SELECT 1
   FROM support_tickets t
  WHERE (t.id = ticket_messages.ticket_id))));
CREATE POLICY send ON public.ticket_messages AS PERMISSIVE FOR INSERT TO public WITH CHECK (((sender_id = auth.uid()) AND (EXISTS ( SELECT 1
   FROM support_tickets t
  WHERE (t.id = ticket_messages.ticket_id)))));
CREATE POLICY admin ON public.user_roles AS PERMISSIVE FOR ALL TO public USING (private.has_role(VARIADIC ARRAY['super_admin'::app_role]));
CREATE POLICY read ON public.user_roles AS PERMISSIVE FOR SELECT TO public USING (((user_id = auth.uid()) OR private.is_admin()));
CREATE POLICY read ON public.wallet_ledger AS PERMISSIVE FOR SELECT TO public USING (((user_id = auth.uid()) OR private.has_role(VARIADIC ARRAY['finance'::app_role, 'support'::app_role])));
CREATE POLICY topup_select_own ON public.wallet_topup_intents AS PERMISSIVE FOR SELECT TO authenticated USING (((user_id = auth.uid()) OR private.can_manage_finance()));
CREATE POLICY read ON public.wallets AS PERMISSIVE FOR SELECT TO public USING (((user_id = auth.uid()) OR private.has_role(VARIADIC ARRAY['finance'::app_role, 'support'::app_role])));
CREATE POLICY claim ON public.warranty_claims AS PERMISSIVE FOR INSERT TO public WITH CHECK (((status = 'open'::text) AND (resolution IS NULL) AND (EXISTS ( SELECT 1
   FROM (bookings b
     JOIN service_packages p ON ((p.id = b.package_id)))
  WHERE ((b.id = warranty_claims.booking_id) AND (b.user_id = auth.uid()) AND (b.status = 'completed'::booking_status) AND ((b.completed_at + make_interval(days => p.warranty_days)) > now()))))));
CREATE POLICY read ON public.warranty_claims AS PERMISSIVE FOR SELECT TO public USING (private.can_see_booking(booking_id));
CREATE POLICY work ON public.warranty_claims AS PERMISSIVE FOR UPDATE TO public USING (private.has_role(VARIADIC ARRAY['ops'::app_role, 'support'::app_role]));
CREATE POLICY partner_applications_insert ON public.partner_applications AS PERMISSIVE FOR INSERT TO anon, authenticated WITH CHECK ((status = 'pending'::text));
CREATE POLICY read ON public.webhook_events AS PERMISSIVE FOR SELECT TO public USING (private.has_role(VARIADIC ARRAY['finance'::app_role]));
CREATE POLICY kyc_owner_upload ON storage.objects AS PERMISSIVE FOR INSERT TO authenticated WITH CHECK (((bucket_id = 'kyc'::text) AND ((storage.foldername(name))[1] = (auth.uid())::text)));
CREATE POLICY kyc_scoped_read ON storage.objects AS PERMISSIVE FOR SELECT TO authenticated USING (((bucket_id = 'kyc'::text) AND (((storage.foldername(name))[1] = (auth.uid())::text) OR private.can_manage_operations())));
CREATE POLICY media_owner_delete ON storage.objects AS PERMISSIVE FOR DELETE TO authenticated USING (((bucket_id = 'media'::text) AND (((storage.foldername(name))[1] = (auth.uid())::text) OR private.can_manage_catalog())));
CREATE POLICY media_public_read ON storage.objects AS PERMISSIVE FOR SELECT TO anon,authenticated USING ((bucket_id = 'media'::text));
CREATE POLICY media_role_insert ON storage.objects AS PERMISSIVE FOR INSERT TO authenticated WITH CHECK (((bucket_id = 'media'::text) AND ((storage.foldername(name))[1] = (auth.uid())::text) AND (EXISTS ( SELECT 1
   FROM user_roles ur
  WHERE ((ur.user_id = auth.uid()) AND (ur.role = ANY (ARRAY['store_owner'::app_role, 'service_pro'::app_role, 'catalog'::app_role, 'ops'::app_role, 'super_admin'::app_role])))))));
CREATE POLICY support_owner_upload ON storage.objects AS PERMISSIVE FOR INSERT TO authenticated WITH CHECK (((bucket_id = 'support'::text) AND ((storage.foldername(name))[1] = (auth.uid())::text)));
CREATE POLICY support_scoped_read ON storage.objects AS PERMISSIVE FOR SELECT TO authenticated USING (((bucket_id = 'support'::text) AND (((storage.foldername(name))[1] = (auth.uid())::text) OR private.can_handle_support())));

-- ============================================================================
-- 8. STORAGE BUCKETS
-- ============================================================================
INSERT INTO storage.buckets (id, name, public, file_size_limit, allowed_mime_types) VALUES ('kyc', 'kyc', false, 10485760, ARRAY['image/jpeg', 'image/png', 'image/webp', 'application/pdf']) ON CONFLICT (id) DO NOTHING;
INSERT INTO storage.buckets (id, name, public, file_size_limit, allowed_mime_types) VALUES ('media', 'media', true, 5242880, ARRAY['image/jpeg', 'image/png', 'image/webp']) ON CONFLICT (id) DO NOTHING;
INSERT INTO storage.buckets (id, name, public, file_size_limit, allowed_mime_types) VALUES ('support', 'support', false, 10485760, ARRAY['image/jpeg', 'image/png', 'image/webp', 'application/pdf']) ON CONFLICT (id) DO NOTHING;

-- ============================================================================
-- 9. TRIGGERS (42 live public triggers synced from Supabase)
-- ============================================================================
CREATE TRIGGER touch BEFORE UPDATE ON public.addresses FOR EACH ROW EXECUTE FUNCTION private.touch();
CREATE TRIGGER audit AFTER INSERT OR DELETE OR UPDATE ON public.app_config FOR EACH ROW EXECUTE FUNCTION private.audit();
CREATE TRIGGER touch BEFORE UPDATE ON public.app_config FOR EACH ROW EXECUTE FUNCTION private.touch();
CREATE TRIGGER secure_otp BEFORE INSERT ON public.booking_otps FOR EACH ROW EXECUTE FUNCTION private.secure_otp();
CREATE TRIGGER booking_created AFTER INSERT ON public.bookings FOR EACH ROW EXECUTE FUNCTION private.on_booking_status();
CREATE TRIGGER booking_status_changed AFTER UPDATE OF status ON public.bookings FOR EACH ROW WHEN ((old.status IS DISTINCT FROM new.status)) EXECUTE FUNCTION private.on_booking_status();
CREATE TRIGGER touch BEFORE UPDATE ON public.bookings FOR EACH ROW EXECUTE FUNCTION private.touch();
CREATE TRIGGER touch BEFORE UPDATE ON public.carts FOR EACH ROW EXECUTE FUNCTION private.touch();
CREATE TRIGGER touch BEFORE UPDATE ON public.categories FOR EACH ROW EXECUTE FUNCTION private.touch();
CREATE TRIGGER audit AFTER INSERT OR DELETE OR UPDATE ON public.coupons FOR EACH ROW EXECUTE FUNCTION private.audit();
CREATE TRIGGER touch BEFORE UPDATE ON public.device_tokens FOR EACH ROW EXECUTE FUNCTION private.touch();
CREATE TRIGGER guard BEFORE UPDATE ON public.items FOR EACH ROW EXECUTE FUNCTION private.guard('id', 'store_id');
CREATE TRIGGER touch BEFORE UPDATE ON public.items FOR EACH ROW EXECUTE FUNCTION private.touch();
CREATE TRIGGER check_item BEFORE INSERT ON public.order_items FOR EACH ROW EXECUTE FUNCTION private.check_order_item();
CREATE TRIGGER secure_otp BEFORE INSERT ON public.order_otps FOR EACH ROW EXECUTE FUNCTION private.secure_otp();
CREATE TRIGGER check_hours BEFORE INSERT ON public.orders FOR EACH ROW EXECUTE FUNCTION private.check_order_hours();
CREATE TRIGGER order_created AFTER INSERT ON public.orders FOR EACH ROW EXECUTE FUNCTION private.on_order_status();
CREATE TRIGGER order_status_changed AFTER UPDATE OF status ON public.orders FOR EACH ROW WHEN ((old.status IS DISTINCT FROM new.status)) EXECUTE FUNCTION private.on_order_status();
CREATE TRIGGER touch BEFORE UPDATE ON public.orders FOR EACH ROW EXECUTE FUNCTION private.touch();
CREATE TRIGGER touch BEFORE UPDATE ON public.payments FOR EACH ROW EXECUTE FUNCTION private.touch();
CREATE TRIGGER audit AFTER INSERT OR DELETE OR UPDATE ON public.payouts FOR EACH ROW EXECUTE FUNCTION private.audit();
CREATE TRIGGER guard BEFORE UPDATE ON public.profiles FOR EACH ROW EXECUTE FUNCTION private.guard('id', 'status', 'phone', 'referral_code', 'referred_by', 'last_check_in');
CREATE TRIGGER touch BEFORE UPDATE ON public.profiles FOR EACH ROW EXECUTE FUNCTION private.touch();
CREATE TRIGGER audit_provider AFTER UPDATE OF status, commission_pct ON public.providers FOR EACH ROW EXECUTE FUNCTION private.audit();
CREATE TRIGGER guard BEFORE UPDATE ON public.providers FOR EACH ROW EXECUTE FUNCTION private.guard('id', 'zone_id', 'status', 'commission_pct', 'cash_due_paise', 'rating', 'rating_count');
CREATE TRIGGER touch BEFORE UPDATE ON public.providers FOR EACH ROW EXECUTE FUNCTION private.touch();
CREATE TRIGGER audit AFTER INSERT OR DELETE OR UPDATE ON public.refunds FOR EACH ROW EXECUTE FUNCTION private.audit();
CREATE TRIGGER guard BEFORE UPDATE ON public.reviews FOR EACH ROW EXECUTE FUNCTION private.guard('user_id', 'target_id', 'rating', 'comment', 'published');
CREATE TRIGGER rating AFTER INSERT OR DELETE OR UPDATE ON public.reviews FOR EACH ROW EXECUTE FUNCTION private.refresh_rating();
CREATE TRIGGER touch BEFORE UPDATE ON public.rider_locations FOR EACH ROW EXECUTE FUNCTION private.touch();
CREATE TRIGGER touch BEFORE UPDATE ON public.rider_private FOR EACH ROW EXECUTE FUNCTION private.touch();
CREATE TRIGGER audit_rider AFTER UPDATE OF status, cash_limit_paise ON public.riders FOR EACH ROW EXECUTE FUNCTION private.audit();
CREATE TRIGGER touch BEFORE UPDATE ON public.riders FOR EACH ROW EXECUTE FUNCTION private.touch();
CREATE TRIGGER audit AFTER INSERT OR DELETE OR UPDATE ON public.service_zones FOR EACH ROW EXECUTE FUNCTION private.audit();
CREATE TRIGGER touch BEFORE UPDATE ON public.service_zones FOR EACH ROW EXECUTE FUNCTION private.touch();
CREATE TRIGGER touch BEFORE UPDATE ON public.store_private FOR EACH ROW EXECUTE FUNCTION private.touch();
CREATE TRIGGER audit_store AFTER UPDATE OF status, commission_pct, owner_id ON public.stores FOR EACH ROW EXECUTE FUNCTION private.audit();
CREATE TRIGGER guard BEFORE UPDATE ON public.stores FOR EACH ROW EXECUTE FUNCTION private.guard('id', 'owner_id', 'zone_id', 'vertical', 'status', 'commission_pct', 'rating', 'rating_count');
CREATE TRIGGER touch BEFORE UPDATE ON public.stores FOR EACH ROW EXECUTE FUNCTION private.touch();
CREATE TRIGGER touch BEFORE UPDATE ON public.support_tickets FOR EACH ROW EXECUTE FUNCTION private.touch();
CREATE TRIGGER audit AFTER INSERT OR DELETE OR UPDATE ON public.user_roles FOR EACH ROW EXECUTE FUNCTION private.audit();
CREATE TRIGGER touch BEFORE UPDATE ON public.wallets FOR EACH ROW EXECUTE FUNCTION private.touch();

-- ============================================================================
-- 10. REALTIME PUBLICATION (7 live tables synced from Supabase)
-- ============================================================================
-- bookings, delivery_assignments, notifications, order_events, orders, rider_locations, ticket_messages
-- ALTER PUBLICATION supabase_realtime ADD TABLE public.bookings, public.delivery_assignments, public.notifications, public.order_events, public.orders, public.rider_locations, public.ticket_messages;

-- Hardening (migration 20261226215000_fix_secure_otp_and_hardening.sql)
REVOKE INSERT, UPDATE, DELETE, TRUNCATE, REFERENCES, TRIGGER ON TABLE public.stores FROM anon;
REVOKE INSERT, UPDATE, DELETE, TRUNCATE, REFERENCES, TRIGGER ON TABLE public.providers FROM anon;
REVOKE INSERT, UPDATE, DELETE, TRUNCATE, REFERENCES, TRIGGER ON TABLE public.notifications FROM anon;
REVOKE ALL ON TABLE public.app_refresh_tokens FROM public, anon, authenticated;

-- Hardening (migration 20261226221000_revoke_anon_grants_hardening.sql)
-- Defense-in-depth hardening: revoke direct write/truncate privileges from `anon`
-- across all public tables (TRUNCATE bypasses RLS!), and revoke direct SELECT from
-- `anon` on private/transactional/internal tables.
-- The Fastify backend connects via privileged server role (DATABASE_URL), so API
-- endpoints continue to operate normally while a leaked anon key cannot touch data.

DO $$
DECLARE
  r RECORD;
BEGIN
  -- 1. Revoke INSERT, UPDATE, DELETE, TRUNCATE, REFERENCES, TRIGGER from `anon` on EVERY public table.
  FOR r IN
    SELECT tablename
    FROM pg_tables
    WHERE schemaname = 'public'
      AND tablename NOT IN ('spatial_ref_sys')
  LOOP
    EXECUTE format('REVOKE INSERT, UPDATE, DELETE, TRUNCATE, REFERENCES, TRIGGER ON TABLE public.%I FROM anon;', r.tablename);
  END LOOP;

  -- 2. Revoke SELECT from `anon` on all private / transactional / internal tables.
  -- (Only intentionally public catalog tables like stores, items, categories, banners,
  --  home_headers, service_zones, service_packages, providers, app_config remain RLS-guarded.)
  FOR r IN
    SELECT tablename
    FROM pg_tables
    WHERE schemaname = 'public'
      AND tablename IN (
        '_schema_migrations',
        'addresses',
        'app_refresh_tokens',
        'audit_log',
        'booking_events',
        'booking_otps',
        'bookings',
        'cart_items',
        'carts',
        'cash_collections',
        'consent_records',
        'customer_state_details',
        'delivery_assignments',
        'device_tokens',
        'earnings',
        'favorites',
        'fraud_signals',
        'incident_records',
        'inventory_movements',
        'notifications',
        'order_events',
        'order_items',
        'order_otps',
        'orders',
        'partner_applications',
        'payee_bank_accounts',
        'payments',
        'payout_approvals',
        'payouts',
        'platform_ledger',
        'privacy_requests',
        'profiles',
        'provider_private',
        'quote_snapshots',
        'refunds',
        'rider_cash_deposits',
        'rider_location_history',
        'rider_locations',
        'rider_private',
        'rider_shifts',
        'role_change_requests',
        'store_private',
        'store_staff',
        'support_tickets',
        'ticket_messages',
        'user_roles',
        'wallet_ledger',
        'wallet_topup_intents',
        'wallets',
        'warranty_claims',
        'webhook_events'
      )
  LOOP
    EXECUTE format('REVOKE SELECT ON TABLE public.%I FROM anon;', r.tablename);
  END LOOP;

  -- 3. Also ensure `authenticated` cannot TRUNCATE any table in public.
  FOR r IN
    SELECT tablename
    FROM pg_tables
    WHERE schemaname = 'public'
      AND tablename NOT IN ('spatial_ref_sys')
  LOOP
    EXECUTE format('REVOKE TRUNCATE ON TABLE public.%I FROM authenticated;', r.tablename);
  END LOOP;
END $$;

-- 4. Prevent future tables created in public from granting writes to anon.
ALTER DEFAULT PRIVILEGES IN SCHEMA public REVOKE INSERT, UPDATE, DELETE, TRUNCATE, REFERENCES, TRIGGER ON TABLES FROM anon;
ALTER DEFAULT PRIVILEGES IN SCHEMA public REVOKE TRUNCATE ON TABLES FROM authenticated;

COMMIT;
