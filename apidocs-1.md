# Quiki Backend — Complete API Documentation

> Curated API guide. The running server's OpenAPI document at `/docs/json` is authoritative for the current route list and schemas; operation totals in older snapshots were inconsistent.
> - **Live Server Base URL:** **`https://qback-ft4k.onrender.com`**
> - **Interactive Swagger UI (Live):** **`https://qback-ft4k.onrender.com/docs`**
> - **OpenAPI JSON (Live):** **`https://qback-ft4k.onrender.com/docs/json`**
> - **Local Base URL:** `http://localhost:3000` (Swagger: `http://localhost:3000/docs`)

### Latest Backend & Business Rules (December 2026)
- **Elastic-Style Fuzzy Search (`GET /v1/search`):** Uses Damerau-Levenshtein edit distance, trigram similarity, prefix matching, and culinary/service synonyms (`"biriyani"` → `"Biryani"`, `"chiken"` → `"Chicken"`, `"masla dsa"` → `"Masala Dosa"`, `"pakhla"` → `"Pakhala"`). Returns relevance `score`, `fuzzy_matched`, and `did_you_mean` suggestions while strictly enforcing the **2.0 km** Food/Grocery radius and per-provider `service_radius_km`.
- **Store Cross-Sell & Add-Ons (`GET /v1/stores/:storeId/suggestions?exclude_item_ids=...`):** Returns other available items and add-ons (`public.item_addons`) from the same seller for Cart & Checkout upsell strips.
- **Database-Driven Dynamic Delivery Fee Slabs (`public.app_config.delivery_fee_slabs`, migration `0009`):** Editable JSONB slabs in Supabase (`₹0+ → ₹20`, `₹500+ → ₹15`, `₹800+ → ₹10`, `₹20,000+ → ₹0 FREE`), plus `platform_fee_paise = 1000` (**₹10**). `GET /v1/config` exposes `delivery_fee_slabs`, and `POST /v1/quotes` returns `next_delivery_tier` (`target_subtotal_paise`, `amount_needed_paise`, `fee_paise`, `savings_paise`, `is_free`, `message`) so Cart & Checkout can nudge customers to add items for a cheaper delivery fee.
- **Shareable Live Tracking Links (`POST /v1/orders/:orderId/share-link`, `GET /v1/track/:orderId?token=...`, `GET /track/:orderId?token=...`):** Generates an HMAC-SHA256 signed 24-hour link (`share_url` + `app_deep_link: quiki://order_track/<orderId>?token=...`) for family/friends when ordering for others. Public endpoints leak **zero** OTP, phone, street address, or payment data; `/track/:orderId` redirects straight into the Android app.
- **Active-Only Categories & Drill-Down (`GET /v1/categories`, `GET /v1/categories/:categoryId/items`):** Categories across `/v1/home` and `/v1/categories` strictly return **only categories that have ≥ 1 available item sold by an open nearby store** (with `item_count` and `store_count`). Calling `GET /v1/categories/:categoryId/items` (UUID or slug) returns `{ category, stores, items }` for that category strictly from open nearby stores.
- **Rich Product Card Fields (migration `0010`):** `public.items` now stores `rating` and `rating_count` alongside `mrp_paise`, `unit_label`, `prep_minutes`, and `is_recommended`. Product payloads (`/v1/home`, `/v1/stores/:storeId/menu`, `/v1/search`, `/v1/stores/:storeId/suggestions`, `/v1/search/suggestions`) return `price_paise`, `mrp_paise`, `discount_paise`, `discount_pct`, `rating_avg`, `rating_count`, `prep_minutes`, `unit_label`, `is_bestseller`, `is_recommended`, `has_addons`, and `addon_count` for strikethrough pricing, `% OFF` badges, and star ratings.
- **Swiggy/Zomato-Style Store Hours, Countdown & Open-Only Dishes:** Store payloads (`/v1/home`, `/v1/stores`, `/v1/search`) now include `cover_url`, `is_effectively_open`, `store_status_label` (e.g. `"Open"`, `"Opens in 45 min"`, `"Opens tomorrow at 8:00 AM"`), `opens_at_label`, and `minutes_until_open` computed in `Asia/Kolkata` (IST). Home feeds and search `items` strictly exclude dishes from closed/offline stores, while `search.stores` still shows closed stores with their opening countdown.
- **Time-of-Day Meal Suggestions & Search History (`GET /v1/search/suggestions`, `DELETE /v1/search/history`):** `GET /v1/home` and `GET /v1/search/suggestions` return `meal_period`, `meal_period_label` (*Morning Breakfast Picks*, *Lunch Specials*, *Evening Snacks & Tea Time*, *Dinner Cravings — Biryani & More*, *Late Night Cravings*), `best_sellers`, `time_based_suggestions`, `recent_searches`, `popular_searches`, and `reorder_items` from past orders. `GET /v1/search` tracks search keywords per user automatically.
- **Coupons Locked (`coupons_enabled: false`):** `GET /v1/coupons` returns `{ items: [], enabled: false }` and `POST /v1/coupons/validate` returns `403 COUPONS_DISABLED` unless `COUPONS_ENABLED=true`.
- **Supercoins Policy (`GET /v1/config`, `POST /v1/quotes`, `POST /v1/orders`):**
  - New user sign-up bonus: **5–10 Supercoins** (saved in `public.wallets.coins`).
  - Unlock rule: must complete **5 delivered orders** before redeeming (`422 COINS_LOCKED` below 5 orders).
  - Max redemption per order: **3 Supercoins** (`max_coin_redeem_per_order: 3`).
  - Earn per delivered order: UI displays `"1–10 Supercoins"` (`coin_earn_display_label`), backend awards **1 or 2 Supercoins**.
- **Checkout Compatibility (`POST /v1/carts/:cartId/items`, `POST /v1/quotes`, `POST /v1/orders`, `POST /v1/payments/create`):**
  - Cart items accept `qty` or `quantity`.
  - Quotes and orders auto-sync a server cart if `cart_id` is omitted with `store_id` + `items[]`.
  - `POST /v1/quotes` returns both snake_case (`total_paise`, `subtotal_paise`, `delivery_fee_paise`, `platform_fee_paise`, `tax_paise`, `packing_fee_paise`, `discount_paise`, `coin_discount_paise`, `tip_paise`) and camelCase fields.
  - `POST /v1/payments/create` accepts canonical `order_id` / `booking_id` / `topup_intent_id` (or legacy `reference_type` + `reference_id`).
- **Persistent Supabase Sync:** `auth.users`, `public.profiles`, `public.user_roles`, `public.wallets`, `public.app_refresh_tokens` (SHA-256 hashes surviving Render deploys), `public.addresses`, `public.orders`, `public.order_items`, `public.order_otps`, `public.payments`, `public.service_zones`, `public.categories`, `public.stores`, `public.store_hours`, `public.items`, `public.item_addons`, `public.service_packages`, `public.banners`, `public.coupons`, and `public.app_config`.
- **Enriched Order Tracking (`GET /v1/orders/:orderId/tracking`) & Invoice (`GET /v1/orders/:orderId/invoice`):** Returns `pickup_location`, `drop_location`, `store_lat`/`store_lng`, `drop_lat`/`drop_lng`, `rider_lat`/`rider_lng`, `rider_name`, `live_rider_location`, plus live rider telemetry (`distance_km`, `speed_kmh`, `eta_minutes`) calculated on every GPS update and pushed to Firebase RTDB (`/live_riders/{orderId}` and `/live_orders/{orderId}`). `POST /v1/orders` and `GET /v1/orders/:orderId` embed the owner-only 6-digit `delivery_otp` directly inside `order` (as well as top-level `delivery_otp` / `delivery_otp_owner_only`) and lazily generate/persist a missing OTP for active orders. Invoices return flattened top-level totals (`subtotal_paise`, `tax_paise`, `packing_fee_paise`, `delivery_fee_paise`, `platform_fee_paise`, `coupon_discount_paise`, `discount_paise`, `coin_discount_paise`, `tip_paise`, `total_paise`), `breakdown`, `store_address`, `customer_address`, `address_text`, and normalized snake_case + snapshot `items`.

- **Server-Driven Home Header (`GET /v1/home?schema=`):** Backend-resolved header/theme configuration stored in `public.home_headers` (migration `0011`). Resolution rules:
  1. `active = true`
  2. Within schedule (`starts_at` ≤ now ≤ `ends_at`, either bound nullable)
  3. `schema_version` ≤ client `schema` query param
  4. Zone-specific header beats global (`zone_id` match > `NULL`)
  5. Highest `priority`, then most recently updated
  
  The response includes `header` (null if none matches) and `header_schema_version`. Config supports gradient/image/solid backgrounds, Lottie animations, title/subtitle (UTF-8 safe, e.g. ₹50), CTA deep links, and search hints. Admin endpoints (`catalog`/`ops` roles): `POST /v1/admin/home-headers`, `GET /v1/admin/home-headers`, `PATCH /v1/admin/home-headers/:id`, `POST /v1/admin/home-headers/:id/publish`, `POST /v1/admin/home-headers/:id/disable`, `POST /v1/admin/home-headers/:id/preview`. Config is validated against a strict schema (hex colors, HTTPS URLs from allowed hosts, allowed deep links, text length limits).

---

- **Dev OTP Mode, Persistence & Enriched Cards (Dec 26, 2026):**
  - **WhatsApp OTP Flow (Global All-Purpose)**: Phone OTP uses `POST /v1/auth/otp/send` (accepts any `purpose` — `login`, `signup`, `verify_phone`, `step_up`, `reset_password`, `wallet`, `checkout`, `profile_update`, etc. — and dispatches a formatted message via the Evolution WhatsApp Gateway when `WHATSAPP_OTP_ENABLED=true`, returning `whatsapp_sent` and `delivery_channel`). Autofill is disabled when WhatsApp OTP is enabled.
  - **`PATCH /v1/me`**: `notification_prefs` now accepts optional `order_updates: boolean` alongside `push`, `sms`, `email`, `marketing`.
  - **`GET /v1/favorites`**: Item favorites now include `storeId` (`null` for non-item favorites).
  - **`DELETE /v1/carts/:cartId/items/:cartItemId`**: Verifies the cart item belongs to `:cartId` (`404` otherwise).
  - **Enriched Orders**: `POST /v1/orders`, `GET /v1/orders`, and `GET /v1/orders/:orderId` include `storeName` and `reviewed`; `GET /v1/orders/:orderId` also includes `items[].isVeg`.
  - **Enriched Bookings**: `POST /v1/bookings`, `GET /v1/bookings`, `GET /v1/bookings/:bookingId`, and `POST /v1/bookings/:bookingId/reschedule` include `reviewed`, `provider_name`, `package_name`, and `service_type`.
  - **Provider Slot Validation**: `GET /v1/providers/:providerId/slots` verifies the requested `packageId` is actively offered by that provider (`404` otherwise).
  - **Refund Lookup & Metadata**: `POST /v1/refunds` accepts either `payment_id` or `{ reference_type: "order" | "booking", reference_id }`; refund responses include `entity_type` and `entity_id`.
  - **Review Target Validation**: `POST /v1/reviews` & `GET /v1/reviews` support `target_type` values `'store'`, `'rider'`, `'provider'`, and `'item'` (`'product'`/`'order'`/`'booking'` aliases also normalized). Enforces ownership on delivered orders or completed bookings.
  - **Restart-Safe References**: Order, booking, and ticket numbers now use UUID suffixes (`QKO-YYYYMMDD-<UUID>`, `QKB-YYYYMMDD-<UUID>`, `QKT-YYYYMMDD-<UUID>`).
  - **Bookings-Only Cancellation Policy**: Customers can cancel **only home-service bookings** (`POST /v1/bookings/:bookingId/cancel`). `POST /v1/orders/:orderId/cancel` returns `403 ORDER_CANCELLATION_DISABLED`.
  - **Live Support Ticket Chat WebSocket**: `/v1/ws?channel=ticket:<ticketId>&token=<jwt>` (owner or support role only); `POST /v1/tickets/:ticketId/messages` broadcasts `ticket_message` events in real time for non-internal messages.
  - **Booking Invoice Endpoint**: Added `GET /v1/bookings/:bookingId/invoice` returning itemized package price, visiting fee, tax, platform fee, extras, discount, and total.
  - **Home Header Zone Resolution Fix**: `GET /v1/home?schema=` now passes the resolved `serviceability.zone.id` to `resolveHomeHeader` so zone-specific headers properly override global ones.
  - **Razorpay Customer-Paid Fee Verification & Recovery (Dec 26, 2026):** `POST /v1/payments/verify`, `POST /v1/payments/:paymentId/sync`, and `POST /v1/webhooks/razorpay` now fetch authoritative Razorpay order details (`order.amount_paid`, `order.status`) and support customer-paid convenience fees (e.g. ?10.00 order captured as ?10.24 with `fee=24`, `order.amount_paid=1000`, `status='paid'`). Underpayments and unverified deltas remain strictly rejected as `mismatch`, and wallets/orders/bookings are ALWAYS settled for the exact base `amount_paise` only. Authorized payments are auto-captured server-side.
  - **Live Supabase Hardening & Pooler Stability (Dec 26, 2026):** Applied migration `20261226221000_revoke_anon_grants_hardening.sql` (revoked write/truncate grants from `anon` on all public tables and private `SELECT` grants), lowered default `DB_POOL_MAX` to `6` with bounded startup hydration concurrency (2) to eliminate Supavisor `EMAXCONNSESSION`, added constant-time secret comparison on `POST /v1/internal/maintenance/run`, aligned live banners with `coupons_enabled: false`, added 3 new banner images, and seeded 3 active winter `home_headers` (`food`, `grocery`, `services`).
  - **Co-Purchase Recommendation Engine (`GET /v1/stores/:storeId/suggestions`)**: Ranks available in-stock items from open stores using same-order co-purchases (weighted by zone/region and authenticated user history), complementary categories (sauces/drinks/sides/desserts), and ratings; returns `recommendation_reason` and `recommendation_score` per item.
  - **Variants + Add-ons Together**: `serializeItemCard` now returns both `variants` (`has_variants`, `variant_count`) and `addons` (`has_addons`, `addon_count`) on all discovery/search/suggestion/home item cards.
  - **Zero Packaging Fee**: `packing_fee_paise` is strictly `0` across quotes, orders, and all live Supabase stores.
  - **Strict Postgres Startup**: In `DB_MODE=postgres`, startup hydrates `public.customer_state_details` and fails fast if migration `20261226124109_customer_state_details.sql` is missing.
  - **Rider Onboarding & Supabase Persistence (Dec 27, 2026):** `POST /v1/rider/apply` now persists directly to live Supabase `public.riders` (with `id = authUser.id` referencing `public.profiles(id)`) and `public.rider_private` (`license_no`, `documents` JSONB), and `POST /v1/admin/approvals/rider/:entityId`, `POST /v1/rider/shift/open`, `POST /v1/rider/shift/close`, `POST /v1/rider/location`, and `POST /v1/rider/sos` sync live to `public.riders`, `public.user_roles`, `public.rider_shifts`, and `public.rider_locations`, with full startup hydration via `hydrateRidersFromSupabase`.
    - **Durable Rider Dispatch (migration `20261228140000_dispatch_sync_alignment.sql`):** Rider/shift columns are reconciled between the checked-in migrations and the captured live schema; delivery offers are persisted in `public.delivery_assignments`, refreshed from Supabase on rider offer reads, and claimed transactionally with `orders.rider_id` and `riders.is_busy`. `GET /v1/rider/orders` lists accepted/in-progress jobs across app replicas. When a store marks an order ready, dispatch logs a reason if no offer is possible; ops can retry with `POST /v1/admin/dispatch/{orderId}`, which returns `{ offer, reason }`. Eligibility still requires an approved online rider in the order zone, a fresh GPS fix (default 30 seconds), in radius, not paused/busy, and within COD cash capacity when applicable. Riders must open a shift and submit GPS before dispatch can select them.
    - **Migration safety:** `npm run db:migrate` still applies the full local migration series by default. To run one reviewed SQL migration without replaying the divergent historical baselines, set `MIGRATION_FILE` to that exact filename. Reconcile Supabase's migration history separately before resuming full-series production migrations.
  - **Gemini AI Support & Executive Handoff (Dec 27, 2026):** `POST /v1/tickets` posts an automatic `ai_assistant` welcome message asking for language (`English` / `ଓଡ଼ିଆ`); `POST /v1/tickets/:ticketId/messages` accepts optional `language: "english" | "odia"` and returns `{ ...msg, ai_reply }` in minimal format grounded in the customer's orders, wallet/coins & Quiki policies; `POST /v1/tickets/:ticketId/escalate` hands off the same chat window to a live Support Executive (`status = "escalated"`). Admins can view/edit `ai_model` (default `gemini-3.5-flash-lite`) and `ai_support_enabled` in `public.app_config` via `GET/PATCH /v1/admin/config/ai`.
  - **Stage-Wise Rich FCM Push Notifications & Token Hygiene (Dec 27, 2026):** `POST /v1/devices` deactivates stale tokens for the same `(userId, device_fingerprint)`. Immediate rich FCM pushes (`image_url`, `channel_id: "quicki_orders"`, `route: "order_track/<orderId>"`, `action: "track_order"`) are dispatched on `placed`, `accepted`, `preparing`, `ready_for_pickup`, `rider_assigned`, `picked_up`, `delivered`, `cancelled`, `rejected`, plus rider `delivery_offer`.
  - **Canonical OTP Matching:** `POST /v1/auth/otp/verify` normalizes `10-digit`, `0-prefixed`, `91-prefixed`, and `+91` phone numbers and trims OTP whitespace across all OTP purposes.
  - **Qounter Store Console Expansion (Dec 27, 2026):** Added `GET /v1/stores/mine` (`GET /v1/store` alias), `GET /v1/store/{storeId}`, `GET /v1/store/{storeId}/hours`, `GET/DELETE /v1/store/{storeId}/exceptions`, `GET/PATCH/DELETE /v1/store/{storeId}/staff` + `GET /v1/store/{storeId}/staff/lookup?phone=`, `GET/PUT /v1/store/{storeId}/bank-account`, `GET /v1/store/{storeId}/items`, `PATCH/DELETE` item variants & addons, `menu-sections`, `addon-groups`, `inventory/movements`, `substitutions`, `settlements/{payoutId}`, `analytics/insights`, `plan` & `plan/upgrade`, `POST /v1/reviews/{reviewId}/reply`, `orders.accept_expires_at` (5-min acceptance countdown), `POST /v1/devices` `app` (`customer|store|rider|provider`), `store:<storeId>` WebSocket channel, and store FCM pushes (`new_order`, `order_cancelled`, `substitution_responded`, `store_approved`).
  - **Request Reliability, DB Timeout Guards & Render Keep-Alive (Dec 28, 2026):** No endpoint, request/response field, or status-code changes. Render free-tier spin-down is prevented by Supabase `pg_cron` + `pg_net` job `quiki-render-keepwarm` pinging `GET /health` every 5 minutes (`supabase/migrations/20261228130000_render_keepalive.sql`). Postgres pool now enforces `DB_CONNECTION_TIMEOUT_MS` (default `10000`), `DB_QUERY_TIMEOUT_MS` (default `8000`), per-connection `SET statement_timeout`, client `query_timeout`, TCP keepalive, and `pool.on('error')`. Startup hydration runs in parallel dependency waves overlapped with Fastify setup, order reconciliation loads snapshots outside the write lock with a mutation-version guard, background timers use in-flight guards, and the customer write lock releases at the end of `onSend` after persist/rollback. See [Request Reliability & Render Keep-Alive](#request-reliability--render-keep-alive-2026-12-28).

---

## Server-Driven UI — Home Header Config Schema

| Field | Type | Constraints |
|-------|------|-------------|
| `background.type` | enum | `gradient` \| `image` \| `solid` |
| `background.colors` | string[] | 1-4 hex colors (#RRGGBB or #RGB) |
| `background.imageUrl` | string \| null | HTTPS URL from allowed hosts |
| `animation.type` | enum | `lottie` \| `none` |
| `animation.url` | string \| null | HTTPS URL from allowed hosts (Lottie ≤ 300 KB) |
| `animation.loop` | boolean | default true |
| `title` | string | 1-120 chars |
| `subtitle` | string \| null | 0-200 chars, UTF-8 safe (₹ supported) |
| `textColor` | string | hex color |
| `statusBarIcons` | enum | `light` \| `dark` |
| `cta` | object \| null | `{ label: string (1-40), deepLink: string (quiki:// or https://quiki.app/) }` |
| `searchHints` | string[] | max 8 items, 1-60 chars each |

**Image upload limits:** Lottie ≤ 300 KB, images ≤ 200 KB. KYC documents (Aadhaar, PAN, license, bank) must go to Supabase `kyc` bucket — never ImageKit.

---

## 1. Base URL, Money & Standard Envelope

- **Production Base URL:** `https://qback-ft4k.onrender.com`
- **Local Base URL:** `http://localhost:3000`
- **Currency:** Integer **paise** (`₹1.00 = 100 paise`). Floats are strictly rejected.
- **Timestamps:** ISO 8601 UTC (`timestamptz`). Business dates/hours use **`Asia/Kolkata` (IST)**.
- **Idempotency:** Pass `Idempotency-Key` header (or `idempotency_key` body field) on orders, bookings, payments, top-ups, and refunds.
- **Every response uses this envelope:**

```json
{
  "data": { "...": "..." },
  "error": null,
  "request_id": "uuid-correlation-id"
}
```

Error responses return `"data": null` and `"error": { "code": "...", "message": "...", "details": ... }`.

---

## 2. Authentication & Roles

Pass the JWT access token on authenticated routes:
```http
Authorization: Bearer <access_token>
```

### Login (`POST /v1/auth/login`)
Supports **either `username` OR `email`** plus `password` (and optional 6-digit `mfa_code` for staff accounts when `STAFF_REQUIRE_MFA=true`).
**Brute-force protection:** 5 failed login attempts lock that identifier for 15 minutes (`429 RATE_LIMITED`).
```json
{
  "username": "admin",
  "password": "<password>",
  "mfa_code": "123456"
}
```
> **Security reminder:** Change any default/dev admin credentials and enable `STAFF_REQUIRE_MFA=true` before exposing to the public internet.

### Global WhatsApp OTP (All Purposes: Sign-In, Sign-Up, Verify, Step-Up, Wallet, Checkout, Reset Password)
When `WHATSAPP_OTP_ENABLED=true`, the server generates a CSPRNG 6-digit OTP, stores ONLY its **salted HMAC-SHA256 hash**, and delivers a formatted verification message directly to the user's WhatsApp via the Evolution API (`POST /otp/send` with `/message/sendText/{instance}` fallback). `otp_autofill` is omitted (`autofill_enabled: false`) so the user reads the code from WhatsApp.

1. **Generate OTP:** `POST /v1/auth/otp/send`
   ```json
   {
     "phone": "+919876543210",
     "purpose": "login"
   }
   ```
   Global `purpose` accepts any 2–40 character purpose string (default `"login"`, e.g. `"login"`, `"signup"`, `"verify_phone"`, `"step_up"`, `"reset_password"`, `"wallet"`, `"checkout"`, `"profile_update"`).
   Response:
   ```json
   {
     "data": {
       "otp_id": "uuid",
       "phone_masked": "+91****210",
       "purpose": "login",
       "expires_in": 600,
       "autofill_enabled": false,
       "whatsapp_sent": true,
       "delivery_channel": "whatsapp"
     },
     "error": null,
     "request_id": "..."
   }
   ```
2. **Verify OTP & Sign-In / Create User / Reset Password:** `POST /v1/auth/otp/verify`
   ```json
   {
     "otp_id": "uuid",
     "otp": "482910",
     "full_name": "Aarav Sharma",
     "email": "aarav@example.com",
     "referral_code": "OPTIONAL12CH"
   }
   ```
   - For `purpose: "reset_password"`, pass `"new_password": "StrongPassword!123"` (min 8 chars; revokes old refresh tokens).
   - For `purpose: "login"` or `"signup"`, returns `{ verified, is_new_user, access_token, refresh_token, expires_in, user }`.
   - **Database Persistence (`DB_MODE=postgres`):** On new sign-ups (`POST /v1/auth/register` and `POST /v1/auth/otp/verify`), the backend automatically persists the user in Supabase PostgreSQL (`auth.users`, `public.profiles`, `public.user_roles` with `customer`, and `public.wallets`), and hydrates existing `public.profiles` on server startup.
   - Wrong attempts increment and **lock after 5 failures** (`429 OTP_LOCKED`).
   - **Pre-launch note:** Set `OTP_DEV_AUTOFILL=false` in Render/env as soon as an SMS provider (MSG91 / Twilio / Firebase Phone Auth) is connected!

### Anti-Hack, Anti-SQLi & Anti-Bot Security (Built-In)
- **100% parameterized SQL** (`$1, $2` placeholders — zero string interpolation).
- **Query SQLi / XSS probe filter** blocks `UNION SELECT`, `DROP TABLE`, `SLEEP()`, `<script>`, `javascript:` in query strings.
- **Prototype pollution & null-byte blocker** rejects `__proto__`, `constructor`, `prototype`, `\0`, and deep JSON bombs (`> 12` levels).
- **Scanner & bot blocking** rejects exploit scanner User-Agents (`sqlmap`, `nikto`, `nmap`, etc.) + honeypot field `website` on `POST /v1/auth/register`.
- **Rate limiting** (`trustProxy: true` for Render) + strict per-route limits on login, signup, and OTP endpoints.
- **Security headers** (`Helmet`, `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, `Referrer-Policy`, `Permissions-Policy`, strict CORS allowlist).

### Roles Matrix
| Role | Access Scope |
|---|---|
| `customer` | Browse, cart, quote, order, book, wallet, reviews, tickets, own addresses/privacy |
| `store_owner` | Full management of own store, staff permissions, catalog, orders, settlements |
| `store_staff` | Granular permissions per store: `orders`, `menu`, `inventory`, `finance`, `analytics`, `settings` |
| `rider` | Shifts, GPS pings, minimized offers, pickup, OTP handover, separate cash/UPI collection, SOS |
| `provider` | Own `service_radius_km`, availability, time off, bookings, start OTP, extras approval |
| `support` | Support tickets, messages, attachments, review visibility (no finance/KYC writes) |
| `ops` | Onboarding approvals, dispatch, emergency pauses, incidents, Firebase status, outbox |
| `catalog` | Zones, categories, banners, packages, coupons + kill switch |
| `finance` | Reconciliation, webhook inbox, refunds, UPI verify, cash deposits, maker-checker payouts |
| `super_admin` | Two-person role requests, audit logs, break-glass |

---

## 3. Location & Radius Rules (Critical Product Logic)

When a user opens the app and selects a GPS location (`lat`, `lng`) **OR** picks a saved address (`address_id` — requires Bearer token):

| Vertical | Radius Rule | Affected Endpoints |
|---|---|---|
| **Food** | **STRICT `2.0 km`** (`min(store.delivery_radius_km, 2.0)`) | `/v1/home`, `/v1/stores`, `/v1/search`, `/v1/categories`, `/v1/banners`, `/v1/quotes`, `/v1/orders` |
| **Grocery** | **STRICT `2.0 km`** (`min(store.delivery_radius_km, 2.0)`) | `/v1/home`, `/v1/stores`, `/v1/search`, `/v1/categories`, `/v1/banners`, `/v1/quotes`, `/v1/orders` |
| **Home Services** | **Per-provider custom `service_radius_km` (1–40 km)** set by the provider via `PATCH /v1/provider/me` | `/v1/home`, `/v1/providers`, `/v1/packages`, `/v1/search`, `/v1/bookings` |

Distance is computed via Haversine (`straight_line` disclosed clearly until an external road-routing provider is configured).

### App-Open Example (`GET /v1/home`)
```http
GET /v1/home?lat=12.974&lng=77.604
# OR using a saved address:
GET /v1/home?address_id=<uuid>
Authorization: Bearer <access_token>
```
Returns in one call: `location`, `radius_rules`, `serviceability`, `banners`, `categories`, `food: { stores, items }`, `grocery: { stores, products }`, `services: { providers, packages }`.

---

## 4. Razorpay Payment Flow (Works WITHOUT Webhook Secret)

1. Create order/booking/wallet top-up (`POST /v1/orders`, `POST /v1/bookings`, or `POST /v1/wallet/topups`).
2. Create Razorpay Order server-side: `POST /v1/payments/create` (amount strictly recomputed from DB in integer paise).
3. Customer completes Razorpay Checkout in app using returned `razorpay_key_id` & `razorpay_order_id`.
4. App submits checkout response to **`POST /v1/payments/verify`** with `{ razorpay_order_id, razorpay_payment_id, razorpay_signature }`.
   - Server verifies HMAC-SHA256 using `RAZORPAY_KEY_SECRET`.
   - Server **immediately fetches the payment from Razorpay API** (`GET /v1/payments/{id}`) and confirms capture atomically!
5. If the app closes before step 4, call **`POST /v1/payments/:paymentId/sync`** to query Razorpay `GET /v1/orders/{id}/payments` and confirm capture.
6. Optional webhook endpoint **`POST /v1/webhooks/razorpay`** stays fail-closed until `RAZORPAY_WEBHOOK_SECRET` is configured.

---

## 5. Firebase Realtime Database Live Tracking & FCM Push

RTDB Base URL: `https://gen-lang-client-0208091625-default-rtdb.asia-southeast1.firebasedatabase.app`

| RTDB Path | Payload | Privacy Rule |
|---|---|---|
| `live_orders/{orderId}` | `order_id`, `order_no`, `customer_uid`, `store_id`, `status`, `previous_status`, `rider_assigned`, `eta_minutes`, `updated_at` | **ZERO** OTP, phone, full address, bank/KYC |
| `live_riders/{orderId}` | `order_id`, `lat`, `lng`, `heading`, `distance_km`, `speed_kmh`, `eta_minutes`, `status`, `updated_at` | Written while rider is assigned (`accepted`/`preparing`/`ready_for_pickup`/`picked_up`); **auto-deleted** on terminal state |
| `live_bookings/{bookingId}` | `booking_id`, `booking_no`, `customer_uid`, `provider_id`, `status`, `scheduled_start`, `updated_at` | **ZERO** OTP/address/PII |

Security rules file: `firebase/database.rules.json` (default deny, server-only writes, customer/ops scoped reads).

---

## 6. ImageKit Public Media vs Private Storage

- **Public catalog / store / item / banner / package / avatar images → ImageKit:**
  - `POST /v1/media/imagekit/auth` — signed client upload params (`token`, `expire`, `HMAC-SHA1 signature`).
  - `POST /v1/media/imagekit/upload` — server-side base64/URL upload returning CDN URL + optimized WebP thumbnail.
  - Private KYC filenames (`aadhaar`, `pan_card`, `passport`, `kyc`, `bank`) are **explicitly blocked** from ImageKit!
- **Private KYC & Support Evidence → Supabase Storage (`kyc`, `support` buckets):**
  - `POST /v1/storage/upload-intent` → `POST /v1/storage/confirm` (magic-byte check) → `POST /v1/storage/download-url` (audited, short-lived).

---

## 7. Realtime WebSocket (`/v1/ws`)

```text
# Live (Render):
wss://qback-ft4k.onrender.com/v1/ws?token=<access_token>&channel=<channel>
# Local:
ws://localhost:3000/v1/ws?token=<access_token>&channel=<channel>
```

Allowed channels (strictly authorized):
- `notifications:<ownUserId>` — audience-scoped. Each notification carries an `audience` (`customer` | `store` | `rider` | `provider`). A socket only receives notifications whose `audience` matches its resolved app audience. Pass `?audience=<customer|store|rider|provider>` (or `?app=` / `?role=`) on the WebSocket URL; without it the socket defaults to the legacy `customer` audience.
- `order:<orderId>` (customer, store staff with `orders`, assigned rider, ops)
- `store:<storeId>` (store owner, store staff with `orders`, ops; broadcasts `new_order`, `order_status_changed`, `substitution_responded`, `store_approved`)
- `ticket:<ticketId>` (ticket owner or support role)
- `rider_location:<orderId>` (customer & ops while `ready_for_pickup`/`picked_up`)
- `booking:<bookingId>` (customer, assigned provider, ops)
- `ops:<anything>` (`ops` / `super_admin` only)

---

## 8. Common Error Codes

| Code | HTTP | Meaning |
|---|---|---|
| `VALIDATION_ERROR` | 400 | Invalid input / schema mismatch / float paise |
| `UNAUTHENTICATED` | 401 | Missing, invalid, or expired JWT |
| `INVALID_SIGNATURE` | 400/401 | Razorpay checkout or webhook HMAC mismatch |
| `FORBIDDEN` / `MFA_REQUIRED` | 403 | Insufficient role, store permission, or missing staff MFA |
| `NOT_FOUND` | 404 | Resource missing or owned by another user |
| `CONFLICT` / `SLOT_TAKEN` | 409 | Duplicate action, illegal state, or overlapping provider booking |
| `NOT_SERVICEABLE` | 422 | Outside active zone, > 2 km for food/grocery, or > provider radius |
| `STORE_CLOSED` | 422 | Store closed, holiday exception, or paused |
| `ITEM_NOT_SERVED_NOW` | 422 | Item outside its serving window (e.g. breakfast/dinner timing) — added in Supabase `quicki_06` |
| `ADDON_SELECTION_INVALID` | 422 | Add-on group min/max choice constraint violated — added in Supabase `quicki_06` |
| `INSUFFICIENT_STOCK` / `INSUFFICIENT_BALANCE` | 422 | Atomic stock/wallet check failed |
| `REFUND_EXCEEDS_CAPTURED` | 422 | Locked remaining refundable balance exceeded |
| `MAKER_CHECKER_VIOLATION` | 403 | Initiator tried to approve their own payout or role request |
| `COOLING_OFF_ACTIVE` | 422 | Payee bank account within 24h security cooling-off window |
| `TICKET_CLOSED` | 409 | Explicit reopen required before posting new messages |
| `RATE_LIMITED` / `OTP_LOCKED` | 429 | Rate limit or OTP attempt lockout hit |
| `SERVICE_PAUSED` / `GATEWAY_NOT_CONFIGURED` | 503 | Emergency pause active or gateway secret missing |

---

## 9. Endpoint Reference

### Meta

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/` | Service landing status & quick links |
| `GET` | `/health` | Liveness probe |
| `GET` | `/ready` | Readiness probe (DB, Razorpay, Firebase & ImageKit status) |
| `GET` | `/v1/config` | Public app version, maintenance mode, active pauses & Firebase client config |

### Auth

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/v1/auth/login` | Login with email or username (e.g. admin) + password (optional MFA code for staff) |
| `POST` | `/v1/auth/logout` | Revoke refresh token(s) |
| `POST` | `/v1/auth/otp/send` | Send hashed 6-digit phone OTP (rate-limited) |
| `POST` | `/v1/auth/otp/verify` | Verify phone OTP with attempt limit |
| `POST` | `/v1/auth/refresh` | Rotate refresh token and issue new access token |
| `POST` | `/v1/auth/register` | Register a new customer account |

### Identity

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/v1/addresses` | List own delivery/service addresses |
| `POST` | `/v1/addresses` | Create a new address |
| `DELETE` | `/v1/addresses/{addressId}` | Delete own address |
| `PATCH` | `/v1/addresses/{addressId}` | Update own address |
| `POST` | `/v1/devices` | Register push notification device token |
| `DELETE` | `/v1/devices/{deviceId}` | Deactivate own device token |
| `GET` | `/v1/me` | Get authenticated profile & roles |
| `PATCH` | `/v1/me` | Update safe profile fields (name, avatar, notification prefs) |
| `POST` | `/v1/me/check-in` | Daily check-in coin reward (once per Asia/Kolkata date) |

### Privacy

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/v1/consents` | List own consent records |
| `POST` | `/v1/consents` | Record DPDP consent decision |
| `GET` | `/v1/privacy-requests` | List own privacy requests |
| `POST` | `/v1/privacy-requests` | Submit DPDP access/correction/erasure/export/grievance request |

### Referrals

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/v1/referrals` | Get own referral code & history |
| `POST` | `/v1/referrals/apply` | Apply a friend referral code |

### Location & Discovery

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/v1/home` | App-open location-scoped feed (2 km food/grocery, per-provider radius for services) |
| `GET` | `/v1/packages` | List active home-service packages (when lat/lng or address_id given, only those served by a provider whose radius covers you) |
| `GET` | `/v1/providers` | List approved service providers (each filtered by their own service_radius_km when location supplied) |
| `GET` | `/v1/search` | Location-aware search: food/grocery strictly <= 2 km; services by EACH provider's own service_radius_km |
| `POST` | `/v1/serviceability/check` | Unified serviceability check (supports lat/lng or saved address_id) |
| `GET` | `/v1/stores` | Discover food & grocery stores strictly within 2 km of lat/lng or saved address_id |

### Catalog

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/v1/banners` | List active promotional banners (optionally scoped to location/address_id) |
| `GET` | `/v1/categories` | List active categories (optionally scoped to location/address_id) |
| `GET` | `/v1/favorites` | List own favorites |
| `POST` | `/v1/favorites` | Add favorite |
| `DELETE` | `/v1/favorites/{targetType}/{targetId}` | Remove favorite |
| `GET` | `/v1/stores/{storeId}` | Get store detail & menu |
| `GET` | `/v1/stores/{storeId}/menu` | Get store menu items, variants, and add-ons |
| `GET` | `/v1/zones` | List active service zones |

### Cart & Orders

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/v1/carts` | List own carts with items |
| `POST` | `/v1/carts` | Get or create single-store cart |
| `POST` | `/v1/carts/{cartId}/items` | Add or merge item into cart (validates store, variant, add-ons) |
| `DELETE` | `/v1/carts/{cartId}/items/{cartItemId}` | Remove item from cart |
| `PATCH` | `/v1/carts/{cartId}/items/{cartItemId}` | Update cart item quantity or notes |
| `GET` | `/v1/coupons` | List coupons only when enabled; otherwise returns an empty list with `enabled: false` |
| `POST` | `/v1/coupons/validate` | Validate coupon code when enabled; otherwise returns `403 COUPONS_DISABLED` |
| `GET` | `/v1/orders` | List own orders (cursor paginated, minimal fields) |
| `POST` | `/v1/orders` | Place idempotent order with atomic inventory/wallet/coupon reservation |
| `GET` | `/v1/orders/{orderId}` | Get order detail, timeline, items (OTP only for owner) |
| `POST` | `/v1/orders/{orderId}/cancel` | **Disabled for customers (`403 ORDER_CANCELLATION_DISABLED`)** ? only home-service bookings can be cancelled |
| `GET` | `/v1/orders/{orderId}/contacts` | Masked, audited contacts for live order only |
| `GET` | `/v1/orders/{orderId}/invoice` | Get immutable order receipt/invoice breakdown |
| `POST` | `/v1/orders/{orderId}/items/{orderItemId}/substitution` | Customer accept/reject proposed grocery substitution |
| `GET` | `/v1/orders/{orderId}/substitutions` | List substitution requests for an order |
| `POST` | `/v1/orders/{orderId}/reorder` | Copy items from past order into cart |
| `GET` | `/v1/orders/{orderId}/tracking` | Canonical live order tracking + Firebase RTDB & WebSocket channels |
| `POST` | `/v1/quotes` | Generate immutable server-computed quote snapshot |

### Store Console

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/v1/stores/mine` | List owned or staffed stores (including `pending`, `rejected`, `suspended`) |
| `GET` | `/v1/store` | Alias for `GET /v1/stores/mine` |
| `POST` | `/v1/store/apply` | Submit merchant onboarding application |
| `GET` | `/v1/store/{storeId}` | Get store console profile & private KYC/bank summary |
| `PATCH` | `/v1/store/{storeId}` | Update store operational settings (commission & approval locked) |
| `GET` | `/v1/store/{storeId}/hours` | Get weekly store opening hours |
| `PUT` | `/v1/store/{storeId}/hours` | Replace store opening hours (supports overnight & multi-interval) |
| `GET` | `/v1/store/{storeId}/exceptions` | List store calendar exceptions |
| `POST` | `/v1/store/{storeId}/exceptions` | Add holiday or one-off store calendar exception |
| `DELETE` | `/v1/store/{storeId}/exceptions/{exceptionId}` | Delete store calendar exception |
| `GET` | `/v1/store/{storeId}/staff/lookup` | Look up user by `?phone=` for staff invite (owner only) |
| `GET` | `/v1/store/{storeId}/staff` | List active store staff & permissions |
| `POST` | `/v1/store/{storeId}/staff` | Grant granular staff permissions by `user_id` or `phone` (owner only) |
| `PATCH` | `/v1/store/{storeId}/staff/{staffId}` | Update staff permissions or active status (owner only) |
| `DELETE` | `/v1/store/{storeId}/staff/{staffId}` | Revoke/remove store staff member (owner only) |
| `GET` | `/v1/store/{storeId}/bank-account` | Get store payout bank account (masked) |
| `PUT` | `/v1/store/{storeId}/bank-account` | Set/update bank account for a specific store (owner only) |
| `GET` | `/v1/store/{storeId}/orders` | Get store order queue (includes `accept_expires_at` 5-min countdown) |
| `POST` | `/v1/store/{storeId}/orders/{orderId}/action` | Accept, reject, start preparing, or mark order ready |
| `POST` | `/v1/store/{storeId}/orders/{orderId}/items/{orderItemId}/substitute` | Propose grocery item substitution for customer approval |
| `GET` | `/v1/store/{storeId}/substitutions` | List substitution requests for store orders |
| `GET` | `/v1/store/{storeId}/items` | List all store items including inactive/out-of-hours items |
| `POST` | `/v1/store/{storeId}/items` | Create menu/catalog item |
| `PATCH` | `/v1/store/{storeId}/items/{itemId}` | Update catalog item |
| `DELETE` | `/v1/store/{storeId}/items/{itemId}` | Soft-delete catalog item |
| `POST` | `/v1/store/{storeId}/items/{itemId}/variants` | Add variant to item |
| `PATCH` | `/v1/store/{storeId}/items/{itemId}/variants/{variantId}` | Update item variant |
| `DELETE` | `/v1/store/{storeId}/items/{itemId}/variants/{variantId}` | Delete item variant |
| `POST` | `/v1/store/{storeId}/items/{itemId}/addons` | Add add-on to item |
| `PATCH` | `/v1/store/{storeId}/items/{itemId}/addons/{addonId}` | Update item add-on |
| `DELETE` | `/v1/store/{storeId}/items/{itemId}/addons/{addonId}` | Delete item add-on |
| `GET` | `/v1/store/{storeId}/menu-sections` | List store menu sections |
| `POST` | `/v1/store/{storeId}/menu-sections` | Create store menu section |
| `PATCH` | `/v1/store/{storeId}/menu-sections/{sectionId}` | Update store menu section |
| `DELETE` | `/v1/store/{storeId}/menu-sections/{sectionId}` | Delete store menu section |
| `GET` | `/v1/store/{storeId}/addon-groups` | List store add-on groups |
| `POST` | `/v1/store/{storeId}/addon-groups` | Create store add-on group |
| `DELETE` | `/v1/store/{storeId}/addon-groups/{groupId}` | Delete store add-on group |
| `POST` | `/v1/store/{storeId}/inventory/adjust` | Record audited stock adjustment movement |
| `GET` | `/v1/store/{storeId}/inventory/low-stock` | List low-stock items |
| `GET` | `/v1/store/{storeId}/inventory/movements` | List audited stock adjustment movements |
| `GET` | `/v1/store/{storeId}/analytics/summary` | Daily store sales & order summary |
| `GET` | `/v1/store/{storeId}/analytics/insights` | Premium insights: peak hours, top items, trends, retention & lost sales |
| `GET` | `/v1/store/{storeId}/settlements` | Store earnings & payout statements |
| `GET` | `/v1/store/{storeId}/settlements/{payoutId}` | Single store settlement/payout statement detail |
| `GET` | `/v1/store/{storeId}/plan` | Get store subscription plan tier & benefits |
| `POST` | `/v1/store/{storeId}/plan/upgrade` | Upgrade or change store subscription plan tier (owner only) |

### Rider

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/v1/rider/apply` | Submit rider onboarding application (requires auth; persists to `public.riders` & `public.rider_private` with `id = user.id`; body: `zone_id`, `vehicle_type`, optional `vehicle_number`, `dl_number_masked`, `emergency_contact_phone`) |
| `GET` | `/v1/rider/cash` | Get cash-in-hand balance, cap & deposits |
| `GET` | `/v1/rider/earnings` | Get rider earnings & payout statements |
| `POST` | `/v1/rider/location` | Submit validated live GPS telemetry (online riders only; auto-resolves active assigned order when `order_id` is omitted, derives `speed_kmh` from GPS delta if `speed_mps` is omitted, computes `distance_km` & `eta_minutes` against the order's store/drop address, and syncs `/live_riders/{orderId}` + `/live_orders/{orderId}` in Firebase RTDB) |
| `GET` | `/v1/rider/me` | Get rider profile, shift, cash-in-hand & active order |
| `GET` | `/v1/rider/offers` | List pending delivery offers (minimized PII) |
| `GET` | `/v1/rider/orders` | List accepted and in-progress deliveries assigned to this rider |
| `POST` | `/v1/rider/offers/{assignmentId}/respond` | Accept or decline delivery offer (atomic claim) |
| `POST` | `/v1/rider/orders/{orderId}/collection` | Record COD or UPI-on-delivery collection proof separately from delivery OTP |
| `GET` | `/v1/rider/orders/{orderId}/contacts` | Scoped masked contacts for assigned live order |
| `POST` | `/v1/rider/orders/{orderId}/deliver` | Complete handover via hashed 6-digit delivery OTP (payment tracked separately) |
| `POST` | `/v1/rider/orders/{orderId}/pickup` | Confirm pickup of assigned order |
| `POST` | `/v1/rider/shift/close` | Close active rider shift & go offline |
| `POST` | `/v1/rider/shift/open` | Open rider shift & go online (max 1 active shift) |
| `POST` | `/v1/rider/sos` | Trigger emergency safety incident & pause new offers |

### Home Services

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/v1/bookings` | List own bookings (cursor paginated) |
| `POST` | `/v1/bookings` | Create conflict-free home-service booking |
| `GET` | `/v1/bookings/{bookingId}` | Get booking detail, timeline, extras (start OTP for owner only) |
| `GET` | `/v1/bookings/{bookingId}/invoice` | Get itemized receipt/invoice breakdown for a home-service booking |
| `POST` | `/v1/bookings/{bookingId}/cancel` | Cancel booking with auto-refund if prepaid |
| `POST` | `/v1/bookings/{bookingId}/extras/{extraId}/respond` | Customer approve/reject extra parts or labour quote |
| `POST` | `/v1/bookings/{bookingId}/reschedule` | Atomically reschedule booking to a new conflict-free slot |
| `GET` | `/v1/bookings/{bookingId}/tracking` | Canonical live booking tracking + Firebase RTDB & WebSocket channels |
| `POST` | `/v1/provider/apply` | Submit service-provider onboarding application |
| `PUT` | `/v1/provider/availability` | Set weekly provider availability windows |
| `GET` | `/v1/provider/bookings` | List bookings assigned to provider (exact address hidden until confirmed) |
| `POST` | `/v1/provider/bookings/{bookingId}/action` | Provider confirm/reject/on_the_way/arrived/complete/no_show |
| `POST` | `/v1/provider/bookings/{bookingId}/extras` | Propose extra parts/labour quote requiring customer approval |
| `POST` | `/v1/provider/bookings/{bookingId}/start` | Verify customer start OTP and begin service |
| `GET` | `/v1/provider/me` | Get provider profile & earnings |
| `PATCH` | `/v1/provider/me` | Update provider service_radius_km (1-40 km), base location, availability, bio, skills, or travel buffer |
| `POST` | `/v1/provider/time-off` | Block provider time-off range |

### Services

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/v1/providers/{providerId}/slots` | Check available time slots for a provider & package |

### Payments & Wallet

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/v1/payments/{paymentId}` | Get payment attempt status (owner or finance) |
| `POST` | `/v1/payments/{paymentId}/sync` | Sync/confirm payment directly via Razorpay Orders/Payments API (no webhook secret needed) |
| `POST` | `/v1/payments/create` | Create or reuse Razorpay payment attempt for owned payable entity |
| `POST` | `/v1/payments/verify` | Verify Razorpay Checkout signature + live server-to-server capture check (works without webhook secret) |
| `POST` | `/v1/payouts/{payoutId}/dispute` | Raise a payout statement dispute |
| `PUT` | `/v1/payouts/bank-account` | Add/update payee bank account (masked + 24h cooling-off) |
| `GET` | `/v1/refunds` | List own refunds |
| `POST` | `/v1/refunds` | Request refund (locked against remaining refundable balance) |
| `GET` | `/v1/refunds/{refundId}` | Get refund status & history |
| `GET` | `/v1/wallet` | Get own wallet cash & coins balances |
| `GET` | `/v1/wallet/ledger` | List immutable wallet ledger entries (cursor paginated) |
| `POST` | `/v1/wallet/topups` | Create bounded wallet top-up intent (credited only on verified webhook capture) |
| `POST` | `/v1/webhooks/razorpay` | Razorpay webhook receiver (raw-body HMAC verified) |

### Trust & Support

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/v1/notifications` | List own notifications (cursor paginated) |
| `POST` | `/v1/notifications/{notificationId}/read` | Mark notification read (only read_at mutated) |
| `DELETE` | `/v1/notifications/{notificationId}` | Delete own notification after reading |
| `POST` | `/v1/notifications/read-all` | Mark all own notifications read |
| `GET` | `/v1/reviews` | List published reviews for a `store`, `rider`, `provider`, or `item` |
| `POST` | `/v1/reviews` | Create review (delivered order / completed booking only, once per target) |
| `POST` | `/v1/reviews/{reviewId}/reply` | Store owner/staff or provider reply to a customer review |
| `PATCH` | `/v1/reviews/{reviewId}/visibility` | Publish/hide review and recompute aggregate rating |
| `GET` | `/v1/tickets` | List own tickets (or support queue for support role) |
| `POST` | `/v1/tickets` | Open support ticket (food_safety/safety auto-escalated) |
| `GET` | `/v1/tickets/{ticketId}` | Get ticket detail & messages |
| `POST` | `/v1/tickets/{ticketId}/attachments` | Bind uploaded support attachment to ticket |
| `POST` | `/v1/tickets/{ticketId}/messages` | Append message to open ticket (accepts optional `language: "english" \| "odia"`; returns `ai_reply` while handled by AI) |
| `POST` | `/v1/tickets/{ticketId}/escalate` | Escalate an active AI support chat ticket to a live human Support Executive in the same window |
| `POST` | `/v1/tickets/{ticketId}/status` | Transition ticket status (explicit reopen required from closed) |

### ImageKit Media

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/v1/admin/imagekit/status` | Check ImageKit configuration & upload stats |
| `DELETE` | `/v1/media/imagekit/{fileId}` | Delete image asset from ImageKit |
| `POST` | `/v1/media/imagekit/auth` | Get short-lived signed upload params for ImageKit CDN (non-KYC public media only) |
| `POST` | `/v1/media/imagekit/upload` | Server-side image upload to ImageKit (base64 data URI or image URL) |

### Storage

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/v1/storage/confirm` | Confirm upload with optional magic-byte signature verification |
| `GET` | `/v1/storage/download` | Verify signed download token metadata |
| `POST` | `/v1/storage/download-url` | Generate short-lived audited signed download URL for private buckets |
| `POST` | `/v1/storage/upload-intent` | Request validated upload intent (MIME & size allowlist, opaque key) |

### Admin

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/v1/admin/audit-logs` | View redacted immutable audit trail |
| `POST` | `/v1/admin/roles/requests` | Initiate privileged role grant/revoke request (2-person control) |
| `POST` | `/v1/admin/roles/requests/{requestId}/decide` | Approve/reject role request (requester != approver enforced) |
| `POST` | `/v1/admin/users/{userId}/suspend` | Suspend or unsuspend a user account globally |

### Admin - Ops

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/v1/admin/analytics/summary` | Marketplace GMV, orders, bookings, unit economics summary |
| `POST` | `/v1/admin/approvals/{entityType}/{entityId}` | Approve/reject/suspend store, rider, or provider + atomic role provisioning |
| `POST` | `/v1/admin/dispatch/{orderId}` | Trigger automatic or targeted dispatch; returns an offer or a no-candidate reason |
| `GET` | `/v1/admin/dispatch/unassigned` | List unassigned live orders awaiting dispatch |
| `GET` | `/v1/admin/firebase/status` | Inspect Firebase RTDB & FCM configuration & sync statistics |
| `GET` | `/v1/admin/fraud-signals` | List fraud risk signals queue |
| `GET` | `/v1/admin/incidents` | List operational/safety/privacy/payment incidents |
| `POST` | `/v1/admin/notifications/test` | Send test push notification via FCM HTTP v1 to a user device token |
| `GET` | `/v1/admin/outbox` | Inspect outbox & dead-letter events |
| `POST` | `/v1/admin/outbox/process` | Process pending outbox batch |
| `POST` | `/v1/admin/pauses` | Activate emergency pause (global/vertical/zone/store/rider/provider/payments/checkout) |
| `POST` | `/v1/admin/pauses/{pauseId}/resume` | Resume an active emergency pause |
| `GET` | `/v1/admin/riders/stale` | List online riders with stale GPS locations |

### Admin - Catalog

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/v1/admin/coupons` | Create promotional coupon with budget & kill switch |
| `POST` | `/v1/admin/coupons/{couponId}/kill-switch` | Immediately kill or re-enable coupon campaign |
| `POST` | `/v1/admin/zones` | Create service zone (radius/pincode/polygon) |
| `POST` | `/v1/admin/home-headers` | Create server-driven home header (vertical + zone scoped) |
| `GET` | `/v1/admin/home-headers` | List all home headers |
| `PATCH` | `/v1/admin/home-headers/{headerId}` | Edit home header (config validated against strict schema) |
| `POST` | `/v1/admin/home-headers/{headerId}/publish` | Publish (activate) a home header |
| `POST` | `/v1/admin/home-headers/{headerId}/disable` | Disable a home header |
| `POST` | `/v1/admin/home-headers/{headerId}/preview` | Validate header config without saving |

### Admin - Finance

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/v1/admin/finance/bank-accounts/{entityType}/{entityId}/verify` | Verify payee bank account (optionally waive cooling-off for test) |
| `POST` | `/v1/admin/finance/collections/{collectionId}/verify` | Finance verify pending UPI-on-delivery collection proof |
| `POST` | `/v1/admin/finance/payouts/{payoutId}/approve` | Maker-checker approve/reject payout (initiator != approver) |
| `POST` | `/v1/admin/finance/payouts/{payoutId}/execute` | Execute approved payout with verified bank & idempotency key |
| `POST` | `/v1/admin/finance/payouts/generate` | Generate pending_approval payout batch from eligible earnings |
| `POST` | `/v1/admin/finance/reconcile/payments` | Run payment & wallet reconciliation job |
| `POST` | `/v1/admin/finance/refunds/{refundId}/execute` | Execute queued refund via Razorpay or wallet ledger |
| `POST` | `/v1/admin/finance/riders/{riderId}/deposits` | Record atomic rider COD cash deposit |
| `GET` | `/v1/admin/finance/wallet-reconcile` | Compare materialized wallet balances vs immutable ledger net |
| `GET` | `/v1/admin/finance/webhooks` | Inspect redacted webhook event inbox |

### Internal

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/v1/internal/maintenance/run` | Run idempotent scheduled maintenance (x-cron-secret required) |

### WebSocket Endpoint (1)

| Protocol | Endpoint | Description |
|---|---|---|
| `WS` | `/v1/ws?token=<jwt>&channel=<channel>` | Authenticated, channel-scoped live updates (strips OTP/KYC/PII) |

---

## 10. Live Supabase `foody` Database Sync (`schema.sql` Snapshot)

Updated [`schema.sql`](file:///D:/Projects/Quiki/schema.sql) from live **Supabase `foody`** (including `20261226120208_create_partner_applications`) plus local backend migrations (`0008`?`0011` and `20261226124109_customer_state_details.sql`). Live Supabase now contains all **102 non-PostGIS `public` tables** (including `partner_applications`, `home_headers`, and `customer_state_details`). The snapshot also includes the **`pg_cron` + `pg_net`** extensions and the `quiki-render-keepwarm` cron schedule from `20261228130000_render_keepalive.sql`. Mirror this file into the Android project's `schema.sql` when re-syncing docs.

### Applied Migration Histories (Note: dual history currently exists)
- **`supabase_migrations.schema_migrations`**:
  - `20261225010828` `archive_old_foody_schema`
  - `20261225010916` `quicki_01_tables`
  - `20261225011003` `quicki_02_order_functions`
  - `20261225011047` `quicki_03_booking_finance_triggers`
  - `20261225011109` `quicki_04_security_realtime_storage`
  - `20261225085810` `quicki_05_food_management_tables`
  - `20261225085835` `quicki_06_checkout_rules_and_security`
  - `20261226120208` `create_partner_applications` (**live** ? adds `public.partner_applications` with RLS & `partner_applications_insert` policy for `anon`/`authenticated` where `status = 'pending'`)
- **Applied Live Hardening & Backend Migrations (`public._schema_migrations`):**
  - `0011_home_headers.sql` ? adds `public.home_headers` (RLS enabled, no client grants)
  - `20261226124109_customer_state_details.sql` ? adds `public.customer_state_details` (RLS enabled, revoked from `public`/`anon`/`authenticated`) and `client_id uuid UNIQUE` on `public.ticket_messages` and `public.wallet_ledger`
  - `20261226215000_fix_secure_otp_and_hardening.sql` ? fixes `private.secure_otp()` to preserve explicit 4?8 digit OTPs and generate 6-digit CSPRNG OTPs when blank; revokes `anon` write grants on `stores`, `providers`, `notifications`, and all grants on `app_refresh_tokens`; fixes `?` UTF-8 banner glyph
  - `20261228130000_render_keepalive.sql` ? enables `pg_cron` (`pg_catalog`) and `pg_net` (`extensions`) and schedules `cron.job` **`quiki-render-keepwarm`** every 5 minutes to `GET https://qback-ft4k.onrender.com/health` (15s timeout) so Render's free tier never idles into a cold start
- **`public._schema_migrations`**:
  - `0006_additive_hardening_on_existing_schema.sql`
  - `0007_supabase_buckets_policies_and_hardening.sql`

### New Tables Added by `quicki_05` (22 tables)
| Area | Tables |
|---|---|
| Menu & Discovery | `menu_sections`, `addon_groups`, `cuisines`, `store_cuisines` |
| Orders & Billing | `order_adjustments`, `invoices`, `cancellation_policies` |
| Finance & Pricing | `platform_ledger`, `payout_adjustments`, `commission_rules`, `surge_rules` |
| Riders & Marketing | `rider_incentives`, `rider_incentive_progress`, `campaigns`, `notification_templates` |
| Grocery | `suppliers`, `item_batches`, `purchase_orders`, `purchase_order_items`, `substitution_requests` |
| Home Services | `booking_reschedules`, `warranty_claims` |
| Partner Onboarding (live `20261226120208`) | `partner_applications` |
| Server-Driven UI & Persistence (applied live) | `home_headers`, `customer_state_details` (plus `ticket_messages.client_id`, `wallet_ledger.client_id`) |

> **Note:** Tables exist for invoice generation, cancellation fees, surge rules, incentives, payout adjustments, and campaigns; business logic/routes for those specific tables should be implemented before turning them on for customers.

### Breaking / Behavioural Changes from `quicki_06` (Important for App & Backend!)
1. **Column-level privacy on `stores` & `providers`:**
   - `anon` and `authenticated` can **no longer read** `stores.commission_pct`, `providers.base_location`, `providers.cash_due_paise`, or `providers.commission_pct`.
   - **Never run `select *` on `stores` or `providers` with `anon` or user JWT keys** — it will fail. Always list safe columns explicitly.
   - Read restricted owner/store fields through the new RPCs below.
2. **UPI-on-delivery decoupled from delivery OTP:**
   - `rider_deliver` keeps `upi_on_delivery` payments **pending** until `confirm_upi_collection()` is called. Unpaid orders are excluded from payouts.
3. **Checkout validation hardened:**
   - `place_order` now enforces `store_hours`, item serving windows, and add-on group min/max limits.
   - Handle these error codes cleanly in the Android app: `STORE_CLOSED`, `ITEM_NOT_SERVED_NOW`, `ADDON_SELECTION_INVALID`.
4. **Zone-aware store listing:** `nearby_stores` now respects `service_zones`.
5. **Cryptographic OTP generation:** `private.secure_otp()` replaced PostgreSQL `random()`.

### New / Updated Supabase RPCs (Call With Appropriate JWT / Role)
| RPC | Purpose |
|---|---|
| `my_store_terms()` | Returns store owner's private commercial terms (`commission_pct`, etc.) |
| `provider_account()` | Returns provider's own `base_location`, `cash_due_paise`, `commission_pct` |
| `nearby_providers(...)` | Public safe provider discovery filtered by provider radius & zone (no `base_location` leak) |
| `confirm_upi_collection(...)` | Marks a UPI-on-delivery order as paid after collection proof |
| `nearby_stores(...)` | Service-zone-aware store discovery |
| `place_order(...)` | Enforces `store_hours`, item timings, add-on group min/max |
| `rider_deliver(...)` | Completes handover via OTP; leaves UPI-on-delivery pending |
| `mark_notification_read(uuid)` | Marks notification read (`UPDATE` grant locked to `read_at`) |
| `claim_outbox_events(int)` | `service_role` only `FOR UPDATE SKIP LOCKED` queue claim |
| `reconcile_wallets()` | `service_role` only wallet vs ledger reconciliation |

### Still Open on Live `foody` SQL (Tracked Honestly)
- **17 RLS policies** still reference `private.is_admin()` (replace with scoped `can_manage_*` helpers).
- **SQL OTP storage** (`order_otps` / `booking_otps`) still stores plaintext in the SQL baseline (note: the Render Fastify API stores **HMAC-SHA256 hashed OTPs**).
- **`payments` table** has no `CHECK` constraint enforcing `purpose` matches `order_id` / `booking_id` / `topup_intent_id`.
- **`providers.visiting_fee_paise`** has no upper/lower bound `CHECK` constraint.
- **Dual migration history** (`supabase_migrations.schema_migrations` vs `public._schema_migrations`) needs consolidation.
- **Hosting & architecture:** Backend runs on **Render** (`https://qback-ft4k.onrender.com`), NOT Supabase Edge Functions; update `DATABASE_URL` on Render to Supabase **Session pooler** (IPv4) URI so `/ready` passes `db_ok: true`.


---

## Admin-Controlled Rider & Dispatch Config (`2026-12-27`)

All rider payout and dispatch thresholds are stored in `public.app_config` (no hardcoded rider pay/radius/TTL in code):

- `GET /v1/admin/config/rider` (`ops` role)
- `PATCH /v1/admin/config/rider` (`ops` role)
  - Body (all optional):
    - `rider_base_pay_paise` (int, default `2500`)
    - `rider_per_km_paise` (int, default `700`)
    - `rider_dispatch_radius_km` (number, default `8`)
    - `rider_offer_ttl_seconds` (int, default `60`)
    - `rider_location_freshness_seconds` (int, default `30`)
    - `default_rider_cash_limit_paise` (int, default `500000`)

---

## Device Token Retention & Workflow Push Routing (`2026-12-27`)

- `POST /v1/devices`: Retains at most the **latest 2 active device tokens** per `(user_id, app)` ordered by last-seen time; older tokens are automatically deactivated/deleted.
- `POST /v1/store/:storeId/staff` & `PATCH /v1/store/:storeId/staff/:staffId`: Accept optional `staff_role` (`manager`, `chef`, `kitchen`, `packing`, `cashier`, `staff`).
- **Order Notification Flow:**
  - `placed` → Customer + Store/Restaurant Owner + active `orders` staff
  - `accepted` → Customer + Store/Restaurant Owner + `manager`/`chef`/`kitchen`/`staff` + eligible online riders in `zone_id`
  - `preparing` → Customer + Store/Restaurant Owner + `manager`/`chef`/`kitchen`/`packing`/`staff` + assigned rider
  - `ready_for_pickup` → Customer + Store/Restaurant Owner + `manager`/`packing`/`staff` + nearest-first `dispatchOrder()` offer push (`delivery_offer`) + assigned rider
  - `rider_assigned` (`respondToOffer`) → Customer + Store/Restaurant Owner + `manager`/`packing`/`cashier`/`staff`
  - `picked_up` / `delivered` / `cancelled` / `rejected` → Customer + Store/Restaurant Owner + active `orders` staff + assigned rider

**Notification audience scoping:** Every in-app notification now carries an explicit `audience` (`customer` | `store` | `rider` | `provider`) so a single profile holding customer, store and rider identities only sees/manages notifications for its own app role.
- `GET /v1/notifications`, `POST /v1/notifications/:id/read`, `DELETE /v1/notifications/:id`, `POST /v1/notifications/read-all` accept an optional `audience` (alias `app` / `role`) query parameter. Without it they default to the legacy `customer` audience.
- Push targets only device tokens whose `app` matches the notification audience (`sendPushToStore` → `app:'store'`, rider offers → `app:'rider'`, order pushes → `app:'customer'`).
- WebSocket `notifications:<ownUserId>` delivers only notifications whose `audience` matches the socket's resolved audience; pass `?audience=<...>` on the WS URL (defaults to `customer`).
- DB triggers (`private.on_order_status`, `private.on_booking_status`) and `public.offer_order` write the correct audience (`order`→customer, `store_order`→store, `delivery_offer`→rider, `pro_booking`→provider); `private.notify` accepts an optional audience (default `customer`).

---

## Complete Rider App API Reference (`app: "rider"`)

1. **Auth & Device Registration:**
   - `POST /v1/auth/otp/send` (`{ phone, motive: "login" }`) → `POST /v1/auth/otp/verify`
    - `POST /v1/devices` (`{ platform: "android", app: "rider", token, device_fingerprint }`) — keeps latest 2 devices
2. **Onboarding & Profile:**
   - `POST /v1/rider/apply` (vehicle type, zone, KYC details)
   - `GET /v1/rider/me` (profile, approval status, `is_online`, `is_busy`, `cash_in_hand_paise`, `cash_limit_paise`)
3. **Shift & Real-Time Location:**
   - `POST /v1/rider/shift/open` (go online)
   - `POST /v1/rider/shift/close` (go offline)
   - `POST /v1/rider/location` (`{ lat, lng, heading?, speed_mps?, accuracy_m?, battery_pct?, order_id? }`) — must be sent within `rider_location_freshness_seconds` to stay eligible for offers; updates Firebase RTDB `live_riders/{orderId}` & `live_orders/{orderId}` when on an active order
4. **Delivery Offers & Acceptance:**
   - `GET /v1/rider/offers` (lists active `offered` assignments with `pickup` name/address, `distance_to_pickup_km`, `trip_distance_km`, `estimated_payout_paise`, `offer_expires_at`, `drop_area_pincode`)
   - `POST /v1/rider/offers/:assignmentId/respond` (`{ accept: true | false, decline_reason? }`) — atomic claim lock; returns `409 Conflict` if already claimed by another rider
5. **Pickup, Contacts, OTP Delivery & Cash Collection:**
   - `GET /v1/rider/orders/:orderId/contacts` (masked customer & store contacts while order is live)
   - `POST /v1/rider/orders/:orderId/pickup` (marks order `picked_up`)
   - `POST /v1/rider/orders/:orderId/deliver` (`{ otp }` — verifies 6-digit delivery OTP, marks `delivered`, credits rider earnings, wipes RTDB GPS)
   - `POST /v1/rider/orders/:orderId/collection` (`{ mode: "cod" | "upi", collected_paise, provider_reference?, evidence_path?, notes? }`)
6. **Cash, Earnings & Safety:**
   - `GET /v1/rider/cash` (cash-in-hand & deposit ledger)
   - `GET /v1/rider/earnings` (per-order rider payout ledger & totals)
   - `POST /v1/rider/sos` (emergency safety alert)

---

## Request Reliability & Render Keep-Alive (`2026-12-28`)

**Reliability-only release note:** The request reliability changes did not alter contracts at the time. This curated guide may lag; the live `/docs/json` document is authoritative for current operation totals and request/response schemas.

### Render keep-alive (`pg_cron` + `pg_net`)

- Migration: `supabase/migrations/20261228130000_render_keepalive.sql`
- Installs `pg_cron` (extension schema `pg_catalog`) and `pg_net` (extension schema `extensions`).
- Schedules cron job **`quiki-render-keepwarm`** in database `postgres` as user `postgres` every 5 minutes (`*/5 * * * *`):
  ```sql
  select net.http_get(
    'https://qback-ft4k.onrender.com/health',
    '{}'::jsonb,
    '{"User-Agent": "quiki-keepwarm/1.0"}'::jsonb,
    15000
  );
  ```
- Why: Render's free web service spins down after 15 minutes without inbound HTTP traffic; the next user request then pays a 30-60s cold start. The 5-minute in-memory `/health` ping keeps the process warm.
- `/health` remains an in-memory liveness probe (no DB dependency). `/ready` remains the deep readiness check (DB, Razorpay, Firebase, ImageKit status).
- Operational verification queries:
  ```sql
  select jobid, jobname, schedule, active from cron.job where jobname = 'quiki-render-keepwarm';
  select runid, status, start_time, end_time from cron.job_run_details order by runid desc limit 5;
  select id, status_code, timed_out, error_msg from net._http_response order by id desc limit 5;
  ```
- Capacity note: always-warm uses ~744 of Render's 750 free instance-hours in a 31-day month, leaving ~6 hours for deploys/restarts. Use a paid instance or a longer ping interval if frequent deploys are expected.

### Postgres pool & timeout guards (`src/db/pool.ts`, `src/config/env.ts`)

| Env var | Default | Behavior |
|---|---|---|
| `DB_POOL_MAX` | `6` | Max pool clients; stays below Supabase Supavisor session pool size |
| `DB_CONNECTION_TIMEOUT_MS` | `10000` | Max wait to acquire/create a connection (`connectionTimeoutMillis`) |
| `DB_QUERY_TIMEOUT_MS` | `8000` | Per-connection `SET statement_timeout = <ms>` applied via pg-pool `verify` (Supavisor ignores startup `statement_timeout` params); server cancels runaway queries with SQLSTATE `57014` |

Also configured on the pool:
- `query_timeout: DB_QUERY_TIMEOUT_MS + 2000` as a client-side backstop that destroys an unresponsive socket.
- `keepAlive: true` with `keepAliveInitialDelayMillis: 10000`.
- `pool.on('error')` listener that logs `[db] idle client error` instead of crashing on idle client failures.

### Startup hydration & background sync

- **`src/db/startup-hydration.ts`** starts immediately and overlaps DB round-trips with Fastify plugin/route registration, executing independent loads in parallel dependency waves:
  1. `catalog`, `users`, `refreshTokens`, `addresses`
  2. `orders`, `riders`, `legacyCustomerData`
  3. `payments`, then `customerDetails` (so `customer_state_details` overrides are applied last)
- Startup still **fails fast** if migration `20261226124109_customer_state_details.sql` or the legacy persistence schema is missing.
- Legacy customer hydration, rider hydration, and stale outbox `customer_state_details` updates issue their independent queries in parallel.
- **Order reconciliation (`reconcileOrdersOnce`):** every 15s the authoritative snapshot is loaded **outside** the write lock; it is applied atomically inside `runExclusive` only if `getMutationVersion()` is unchanged since load start, then stale order/payment mirror rows are purged from `customer_state_details`. This prevents a slow snapshot from blocking request writes or reverting a newer order mutation.
- **In-flight guards:** the 30s catalog refresh and 15s order reconciliation timers skip a tick if the previous run is still executing.
- **Persistence lock:** `installCustomerPersistence` releases the write lock at the end of `onSend` immediately after persistence/rollback instead of waiting for socket flush/`onResponse`; `onResponse` and `onRequestAbort` remain as rollback fallbacks for requests that exit before `onSend`.

### Migration history addendum

- `20261228130000_render_keepalive.sql` - enables `pg_cron` / `pg_net` and schedules `quiki-render-keepwarm` every 5 minutes.

---

## Rider & Store Owner Production API Update (`2026-12-29`)

### 1. Notification Audience Isolation (Shared Phone / Multi-Role Accounts)
All notification endpoints strictly filter by `audience` (`customer | store | rider | provider`):
- `GET /v1/notifications?audience=rider` (or header `x-app: rider` / `x-notification-audience: rider`)
- `POST /v1/notifications/:notificationId/read?audience=rider`
- `DELETE /v1/notifications/:notificationId?audience=rider`
- `POST /v1/notifications/read-all?audience=rider`
- WebSocket `/v1/ws?audience=rider` (or `customer` / `store` / `provider`)

---

### 2. Rider App APIs (KYC Gate, Auto-Dispatch, Anti-False-Pickup, Razorpay QR & Manual OTP)

#### Onboarding & KYC (Required Before Seeing Orders)
- `POST /v1/rider/apply`
  - Body: `{ zone_id, vehicle_type ('bicycle'|'ebike'|'scooter'|'motorcycle'), vehicle_number?, dl_number_masked?, aadhaar_last4?, pan_number?, rc_number?, emergency_contact_phone?, kyc_doc_paths?, kyc_documents? }`
  - Returns `rider`, `kyc_status`, and `required_documents`.
- `GET /v1/rider/kyc` — Returns `approval_status`, `kyc_status`, submitted fields/docs, and `required_documents` checklist (`aadhaar_front`, `aadhaar_back`, `selfie`, plus `dl_front`, `dl_back`, `rc_book` for motorized vehicles).
- `POST /v1/rider/kyc` — Submit or update KYC document paths and vehicle/ID numbers (`kyc_status` moves to `under_review`).
- **Approval Enforcement:** Until `approval_status === 'approved'`, `POST /v1/rider/shift/open`, `POST /v1/rider/location`, `GET /v1/rider/offers`, and `POST /v1/rider/offers/:assignmentId/respond` return `403 RIDER_NOT_APPROVED`.

#### Auto-Dispatch, Shift & Live Location
- `POST /v1/rider/shift/open` / `POST /v1/rider/shift/close` — Open shift automatically dispatches any waiting `ready_for_pickup` orders in the rider's zone if GPS is fresh.
- `POST /v1/rider/location` — `{ lat, lng, heading?, speed_mps?, accuracy_m?, battery_pct?, order_id? }`. Pushes live coordinates, distance, speed, and ETA to Firebase RTDB (`live_riders/{orderId}`, `live_orders/{orderId}`) and triggers zone auto-dispatch when idle.
- `GET /v1/rider/offers` — Pending delivery offers (Push + WhatsApp sent on offer).
- `POST /v1/rider/offers/:assignmentId/respond` — `{ accept: true | false, decline_reason? }`. Atomic claim lock (`409` if already claimed).
- `GET /v1/rider/orders` — Active assigned orders.
- `GET /v1/rider/orders/history` — Completed/cancelled deliveries (last 50).
- `GET /v1/rider/orders/:orderId` — Assigned order detail (items, store location, drop address/coordinates, payment & collection status).

#### Anti-False-Pickup, Manual Delivery OTP & Razorpay QR Collection
- `POST /v1/rider/orders/:orderId/pickup`
  - Optional body: `{ lat?, lng?, pickup_code? }`
  - Verifies rider is within `rider_pickup_radius_meters` (default `300m`, admin-configurable) of the store **or** matches the order's 4-digit `pickup_code` shown in the Store Console.
  - Errors: `422 PICKUP_TOO_FAR` (with `distance_meters` & `max_meters`), `400 PICKUP_CODE_INVALID`.
- `POST /v1/rider/orders/:orderId/otp/send`
  - Manually resends the 6-digit delivery OTP to the customer via **WhatsApp**, **FCM Push**, and **in-app notification** (30s cooldown; `429 RATE_LIMITED`).
- `POST /v1/rider/orders/:orderId/payment/qr`
  - Generates a single-use **Razorpay UPI QR code** (`qr_id`, `qr_image_url`, `amount_paise`, `expires_at`) for `cod` / `upi_on_delivery` orders.
- `GET /v1/rider/orders/:orderId/payment/status`
  - Polls Razorpay QR payment status (also auto-updated by `qr_code.credited` webhook); reconciles `payment_status = 'captured'` and `collection_status = 'verified_upi'`.
- `POST /v1/rider/orders/:orderId/deliver` — `{ otp }` (verifies 6-digit OTP, completes delivery, credits rider earnings, wipes live RTDB GPS, triggers auto-dispatch for waiting orders).
- `POST /v1/rider/orders/:orderId/collection` — `{ mode: 'cod' | 'upi_on_delivery', collected_paise, provider_reference?, evidence_path?, notes? }`.
- `GET /v1/rider/cash`, `GET /v1/rider/earnings`, `POST /v1/rider/sos`.

---

### 3. Store & Service Provider APIs (Vertical Onboarding, KYC, Order Code & Paid Subscriptions)

#### Vertical-Specific Onboarding & KYC (`food` | `grocery` | `services`)
- `POST /v1/store/apply`
  - `vertical`: `'food' | 'grocery' | 'services'`
  - Returns `required_kyc_documents` tailored to the vertical:
    - `food`: `['fssai_license_doc', 'pan_card', 'store_front_photo', 'kitchen_hygiene_photo']`
    - `grocery`: `['trade_license_doc', 'pan_card', 'gst_certificate', 'store_front_photo']`
    - `services`: creates a `provider` + `provider_private` profile with `['aadhaar_or_id_proof', 'pan_card', 'police_verification_doc', 'skill_certificate']`
- `GET /v1/store/:storeId/kyc` — Current KYC status, rejection reason, and required checklist.
- `POST /v1/store/:storeId/kyc` — Submit/update KYC numbers (`fssai_license_no`, `trade_license_no`, `pan_masked`, `gstin`) and private document keys (`kyc_documents`).

#### Store Order Detail (with Rider Pickup Code)
- `GET /v1/store/:storeId/orders/:orderId` — Full order detail including `items`, masked `rider`, and 4-digit `pickup_code` for handover verification.

#### Store Subscriptions (Razorpay Gateway) & Analytics Gate
- `GET /v1/store/:storeId/plan` — Current `plan_tier` (`free | pro | enterprise`), `plan_expires_at`, `active_subscription`, and `available_plans`.
- `POST /v1/store/:storeId/plan/checkout` — `{ plan_tier: 'pro' | 'enterprise' }` → creates Razorpay order (`razorpay_key_id`, `razorpay_order_id`, `amount_paise`, `subscription_id`).
- `POST /v1/store/:storeId/plan/verify` — `{ razorpay_order_id, razorpay_payment_id, razorpay_signature }` → verifies signature and activates plan for 30 days.
- `POST /v1/store/:storeId/plan/upgrade` — Allows `{ plan_tier: 'free' }` downgrade; returns `402 PAYMENT_REQUIRED` if attempting paid tiers without checkout.
- `GET /v1/store/:storeId/analytics/insights` — Requires active `pro` or `enterprise` plan (`403 PLAN_UPGRADE_REQUIRED` on `free` or expired plans).
