# Quiki Backend — Complete API Documentation

> Auto-generated from live OpenAPI 3.1 schema (`/docs/json`). **Total documented operations: 170 REST endpoints across 154 paths + WebSocket `/v1/ws`.**
>
> - **Live Server Base URL:** **`https://qback-ft4k.onrender.com`**
> - **Interactive Swagger UI (Live):** **`https://qback-ft4k.onrender.com/docs`**
> - **OpenAPI JSON (Live):** **`https://qback-ft4k.onrender.com/docs/json`**
> - **Local Base URL:** `http://localhost:3000` (Swagger: `http://localhost:3000/docs`)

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

### OTP Sign-In, User Creation, Phone Verify, Step-Up & Password Reset (Auto-Fill Mode)

Currently **no external SMS gateway is connected**; when `OTP_DEV_AUTOFILL=true`, the server generates a CSPRNG 6-digit OTP, stores ONLY its **salted HMAC-SHA256 hash**, and returns **`otp_autofill`** in the response so the Android app can read & auto-fill the OTP field automatically.

1. **Generate OTP:** `POST /v1/auth/otp/send`

   ```json
   {
     "phone": "+919876543210",
     "purpose": "signup"
   }
   ```

   Supported `purpose` values: `"login"`, `"signup"`, `"verify_phone"`, `"step_up"`, `"reset_password"`.
   Response (when `OTP_DEV_AUTOFILL=true`):
   ```json
   {
     "data": {
       "otp_id": "uuid",
       "phone_masked": "+91****210",
       "purpose": "signup",
       "expires_in": 600,
       "autofill_enabled": true,
       "otp_autofill": "482910"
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

| Role            | Access Scope                                                                                                  |
| --------------- | ------------------------------------------------------------------------------------------------------------- |
| `customer`    | Browse, cart, quote, order, book, wallet, reviews, tickets, own addresses/privacy                             |
| `store_owner` | Full management of own store, staff permissions, catalog, orders, settlements                                 |
| `store_staff` | Granular permissions per store: `orders`, `menu`, `inventory`, `finance`, `analytics`, `settings` |
| `rider`       | Shifts, GPS pings, minimized offers, pickup, OTP handover, separate cash/UPI collection, SOS                  |
| `provider`    | Own `service_radius_km`, availability, time off, bookings, start OTP, extras approval                       |
| `support`     | Support tickets, messages, attachments, review visibility (no finance/KYC writes)                             |
| `ops`         | Onboarding approvals, dispatch, emergency pauses, incidents, Firebase status, outbox                          |
| `catalog`     | Zones, categories, banners, packages, coupons + kill switch                                                   |
| `finance`     | Reconciliation, webhook inbox, refunds, UPI verify, cash deposits, maker-checker payouts                      |
| `super_admin` | Two-person role requests, audit logs, break-glass                                                             |

---

## 3. Location & Radius Rules (Critical Product Logic)

When a user opens the app and selects a GPS location (`lat`, `lng`) **OR** picks a saved address (`address_id` — requires Bearer token):

| Vertical                | Radius Rule                                                                                                      | Affected Endpoints                                                                                                |
| ----------------------- | ---------------------------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------- |
| **Food**          | **STRICT `2.0 km`** (`min(store.delivery_radius_km, 2.0)`)                                             | `/v1/home`, `/v1/stores`, `/v1/search`, `/v1/categories`, `/v1/banners`, `/v1/quotes`, `/v1/orders` |
| **Grocery**       | **STRICT `2.0 km`** (`min(store.delivery_radius_km, 2.0)`)                                             | `/v1/home`, `/v1/stores`, `/v1/search`, `/v1/categories`, `/v1/banners`, `/v1/quotes`, `/v1/orders` |
| **Home Services** | **Per-provider custom `service_radius_km` (1–40 km)** set by the provider via `PATCH /v1/provider/me` | `/v1/home`, `/v1/providers`, `/v1/packages`, `/v1/search`, `/v1/bookings`                               |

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

| RTDB Path                     | Payload                                                                                                                                          | Privacy Rule                                                                                    |
| ----------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------ | ----------------------------------------------------------------------------------------------- |
| `live_orders/{orderId}`     | `order_id`, `order_no`, `customer_uid`, `store_id`, `status`, `previous_status`, `rider_assigned`, `eta_minutes`, `updated_at` | **ZERO** OTP, phone, full address, bank/KYC                                               |
| `live_riders/{orderId}`     | `order_id`, `lat`, `lng`, `heading`, `updated_at`                                                                                      | Written only while `ready_for_pickup`/`picked_up`; **auto-deleted** on terminal state |
| `live_bookings/{bookingId}` | `booking_id`, `booking_no`, `customer_uid`, `provider_id`, `status`, `scheduled_start`, `updated_at`                               | **ZERO** OTP/address/PII                                                                  |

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

- `notifications:<ownUserId>`
- `order:<orderId>` (customer, store staff with `orders`, assigned rider, ops)
- `rider_location:<orderId>` (customer & ops while `ready_for_pickup`/`picked_up`)
- `booking:<bookingId>` (customer, assigned provider, ops)
- `ops:<anything>` (`ops` / `super_admin` only)

---

## 8. Common Error Codes

| Code                                              | HTTP    | Meaning                                                                                           |
| ------------------------------------------------- | ------- | ------------------------------------------------------------------------------------------------- |
| `VALIDATION_ERROR`                              | 400     | Invalid input / schema mismatch / float paise                                                     |
| `UNAUTHENTICATED`                               | 401     | Missing, invalid, or expired JWT                                                                  |
| `INVALID_SIGNATURE`                             | 400/401 | Razorpay checkout or webhook HMAC mismatch                                                        |
| `FORBIDDEN` / `MFA_REQUIRED`                  | 403     | Insufficient role, store permission, or missing staff MFA                                         |
| `NOT_FOUND`                                     | 404     | Resource missing or owned by another user                                                         |
| `CONFLICT` / `SLOT_TAKEN`                     | 409     | Duplicate action, illegal state, or overlapping provider booking                                  |
| `NOT_SERVICEABLE`                               | 422     | Outside active zone, > 2 km for food/grocery, or > provider radius                                |
| `STORE_CLOSED`                                  | 422     | Store closed, holiday exception, or paused                                                        |
| `ITEM_NOT_SERVED_NOW`                           | 422     | Item outside its serving window (e.g. breakfast/dinner timing) — added in Supabase `quicki_06` |
| `ADDON_SELECTION_INVALID`                       | 422     | Add-on group min/max choice constraint violated — added in Supabase `quicki_06`                |
| `INSUFFICIENT_STOCK` / `INSUFFICIENT_BALANCE` | 422     | Atomic stock/wallet check failed                                                                  |
| `REFUND_EXCEEDS_CAPTURED`                       | 422     | Locked remaining refundable balance exceeded                                                      |
| `MAKER_CHECKER_VIOLATION`                       | 403     | Initiator tried to approve their own payout or role request                                       |
| `COOLING_OFF_ACTIVE`                            | 422     | Payee bank account within 24h security cooling-off window                                         |
| `TICKET_CLOSED`                                 | 409     | Explicit reopen required before posting new messages                                              |
| `RATE_LIMITED` / `OTP_LOCKED`                 | 429     | Rate limit or OTP attempt lockout hit                                                             |
| `SERVICE_PAUSED` / `GATEWAY_NOT_CONFIGURED`   | 503     | Emergency pause active or gateway secret missing                                                  |

---

## 9. Complete Endpoint Reference (167 Operations)

### Meta (4)

| Method  | Endpoint       | Description                                                                  |
| ------- | -------------- | ---------------------------------------------------------------------------- |
| `GET` | `/`          | Service landing status & quick links                                         |
| `GET` | `/health`    | Liveness probe                                                               |
| `GET` | `/ready`     | Readiness probe (DB, Razorpay, Firebase & ImageKit status)                   |
| `GET` | `/v1/config` | Public app version, maintenance mode, active pauses & Firebase client config |

### Auth (6)

| Method   | Endpoint                | Description                                                                        |
| -------- | ----------------------- | ---------------------------------------------------------------------------------- |
| `POST` | `/v1/auth/login`      | Login with email or username (e.g. admin) + password (optional MFA code for staff) |
| `POST` | `/v1/auth/logout`     | Revoke refresh token(s)                                                            |
| `POST` | `/v1/auth/otp/send`   | Send hashed 6-digit phone OTP (rate-limited)                                       |
| `POST` | `/v1/auth/otp/verify` | Verify phone OTP with attempt limit                                                |
| `POST` | `/v1/auth/refresh`    | Rotate refresh token and issue new access token                                    |
| `POST` | `/v1/auth/register`   | Register a new customer account                                                    |

### Identity (9)

| Method     | Endpoint                      | Description                                                   |
| ---------- | ----------------------------- | ------------------------------------------------------------- |
| `GET`    | `/v1/addresses`             | List own delivery/service addresses                           |
| `POST`   | `/v1/addresses`             | Create a new address                                          |
| `DELETE` | `/v1/addresses/{addressId}` | Delete own address                                            |
| `PATCH`  | `/v1/addresses/{addressId}` | Update own address                                            |
| `POST`   | `/v1/devices`               | Register push notification device token                       |
| `DELETE` | `/v1/devices/{deviceId}`    | Deactivate own device token                                   |
| `GET`    | `/v1/me`                    | Get authenticated profile & roles                             |
| `PATCH`  | `/v1/me`                    | Update safe profile fields (name, avatar, notification prefs) |
| `POST`   | `/v1/me/check-in`           | Daily check-in coin reward (once per Asia/Kolkata date)       |

### Privacy (4)

| Method   | Endpoint                 | Description                                                    |
| -------- | ------------------------ | -------------------------------------------------------------- |
| `GET`  | `/v1/consents`         | List own consent records                                       |
| `POST` | `/v1/consents`         | Record DPDP consent decision                                   |
| `GET`  | `/v1/privacy-requests` | List own privacy requests                                      |
| `POST` | `/v1/privacy-requests` | Submit DPDP access/correction/erasure/export/grievance request |

### Referrals (2)

| Method   | Endpoint                | Description                     |
| -------- | ----------------------- | ------------------------------- |
| `GET`  | `/v1/referrals`       | Get own referral code & history |
| `POST` | `/v1/referrals/apply` | Apply a friend referral code    |

### Location & Discovery (6)

| Method   | Endpoint                     | Description                                                                                                                   |
| -------- | ---------------------------- | ----------------------------------------------------------------------------------------------------------------------------- |
| `GET`  | `/v1/home`                 | App-open location-scoped feed (2 km food/grocery, per-provider radius for services)                                           |
| `GET`  | `/v1/packages`             | List active home-service packages (when lat/lng or address_id given, only those served by a provider whose radius covers you) |
| `GET`  | `/v1/providers`            | List approved service providers (each filtered by their own service_radius_km when location supplied)                         |
| `GET`  | `/v1/search`               | Location-aware search: food/grocery strictly <= 2 km; services by EACH provider's own service_radius_km                       |
| `POST` | `/v1/serviceability/check` | Unified serviceability check (supports lat/lng or saved address_id)                                                           |
| `GET`  | `/v1/stores`               | Discover food & grocery stores strictly within 2 km of lat/lng or saved address_id                                            |

### Catalog (8)

| Method     | Endpoint                                  | Description                                                                |
| ---------- | ----------------------------------------- | -------------------------------------------------------------------------- |
| `GET`    | `/v1/banners`                           | List active promotional banners (optionally scoped to location/address_id) |
| `GET`    | `/v1/categories`                        | List active categories (optionally scoped to location/address_id)          |
| `GET`    | `/v1/favorites`                         | List own favorites                                                         |
| `POST`   | `/v1/favorites`                         | Add favorite                                                               |
| `DELETE` | `/v1/favorites/{targetType}/{targetId}` | Remove favorite                                                            |
| `GET`    | `/v1/stores/{storeId}`                  | Get store detail & menu                                                    |
| `GET`    | `/v1/stores/{storeId}/menu`             | Get store menu items, variants, and add-ons                                |
| `GET`    | `/v1/zones`                             | List active service zones                                                  |

### Cart & Orders (16)

| Method     | Endpoint                                                  | Description                                                            |
| ---------- | --------------------------------------------------------- | ---------------------------------------------------------------------- |
| `GET`    | `/v1/carts`                                             | List own carts with items                                              |
| `POST`   | `/v1/carts`                                             | Get or create single-store cart                                        |
| `POST`   | `/v1/carts/{cartId}/items`                              | Add or merge item into cart (validates store, variant, add-ons)        |
| `DELETE` | `/v1/carts/{cartId}/items/{cartItemId}`                 | Remove item from cart                                                  |
| `PATCH`  | `/v1/carts/{cartId}/items/{cartItemId}`                 | Update cart item quantity or notes                                     |
| `GET`    | `/v1/coupons`                                           | List active public promotional coupons (for Deals & Cart)              |
| `POST`   | `/v1/coupons/validate`                                  | Validate coupon code eligibility & discount                            |
| `GET`    | `/v1/orders`                                            | List own orders (cursor paginated, minimal fields)                     |
| `POST`   | `/v1/orders`                                            | Place idempotent order with atomic inventory/wallet/coupon reservation |
| `GET`    | `/v1/orders/{orderId}`                                  | Get order detail, timeline, items (OTP only for owner)                 |
| `POST`   | `/v1/orders/{orderId}/cancel`                           | Cancel order (policy-based restock & auto-refund queue)                |
| `GET`    | `/v1/orders/{orderId}/contacts`                         | Masked, audited contacts for live order only                           |
| `GET`    | `/v1/orders/{orderId}/invoice`                          | Get immutable order receipt/invoice breakdown                          |
| `POST`   | `/v1/orders/{orderId}/items/{orderItemId}/substitution` | Customer accept/reject proposed grocery substitution                   |
| `POST`   | `/v1/orders/{orderId}/reorder`                          | Copy items from past order into cart                                   |
| `GET`    | `/v1/orders/{orderId}/tracking`                         | Canonical live order tracking + Firebase RTDB & WebSocket channels     |
| `POST`   | `/v1/quotes`                                            | Generate immutable server-computed quote snapshot                      |

### Store Console (17)

| Method     | Endpoint                                                                | Description                                                       |
| ---------- | ----------------------------------------------------------------------- | ----------------------------------------------------------------- |
| `PATCH`  | `/v1/store/{storeId}`                                                 | Update store operational settings (commission & approval locked)  |
| `GET`    | `/v1/store/{storeId}/analytics/summary`                               | Daily store sales & order summary                                 |
| `POST`   | `/v1/store/{storeId}/exceptions`                                      | Add holiday or one-off store calendar exception                   |
| `PUT`    | `/v1/store/{storeId}/hours`                                           | Replace store opening hours (supports overnight & multi-interval) |
| `POST`   | `/v1/store/{storeId}/inventory/adjust`                                | Record audited stock adjustment movement                          |
| `GET`    | `/v1/store/{storeId}/inventory/low-stock`                             | List low-stock items                                              |
| `POST`   | `/v1/store/{storeId}/items`                                           | Create menu/catalog item                                          |
| `DELETE` | `/v1/store/{storeId}/items/{itemId}`                                  | Soft-delete catalog item                                          |
| `PATCH`  | `/v1/store/{storeId}/items/{itemId}`                                  | Update catalog item                                               |
| `POST`   | `/v1/store/{storeId}/items/{itemId}/addons`                           | Add add-on to item                                                |
| `POST`   | `/v1/store/{storeId}/items/{itemId}/variants`                         | Add variant to item                                               |
| `GET`    | `/v1/store/{storeId}/orders`                                          | Get store order queue                                             |
| `POST`   | `/v1/store/{storeId}/orders/{orderId}/action`                         | Accept, reject, start preparing, or mark order ready              |
| `POST`   | `/v1/store/{storeId}/orders/{orderId}/items/{orderItemId}/substitute` | Propose grocery item substitution for customer approval           |
| `GET`    | `/v1/store/{storeId}/settlements`                                     | Store earnings & payout statements                                |
| `POST`   | `/v1/store/{storeId}/staff`                                           | Grant granular staff permissions (owner only)                     |
| `POST`   | `/v1/store/apply`                                                     | Submit merchant onboarding application                            |

### Rider (14)

| Method   | Endpoint                                    | Description                                                                    |
| -------- | ------------------------------------------- | ------------------------------------------------------------------------------ |
| `POST` | `/v1/rider/apply`                         | Submit rider onboarding application                                            |
| `GET`  | `/v1/rider/cash`                          | Get cash-in-hand balance, cap & deposits                                       |
| `GET`  | `/v1/rider/earnings`                      | Get rider earnings & payout statements                                         |
| `POST` | `/v1/rider/location`                      | Submit validated live GPS telemetry (online riders only)                       |
| `GET`  | `/v1/rider/me`                            | Get rider profile, shift, cash-in-hand & active order                          |
| `GET`  | `/v1/rider/offers`                        | List pending delivery offers (minimized PII)                                   |
| `POST` | `/v1/rider/offers/{assignmentId}/respond` | Accept or decline delivery offer (atomic claim)                                |
| `POST` | `/v1/rider/orders/{orderId}/collection`   | Record COD or UPI-on-delivery collection proof separately from delivery OTP    |
| `GET`  | `/v1/rider/orders/{orderId}/contacts`     | Scoped masked contacts for assigned live order                                 |
| `POST` | `/v1/rider/orders/{orderId}/deliver`      | Complete handover via hashed 6-digit delivery OTP (payment tracked separately) |
| `POST` | `/v1/rider/orders/{orderId}/pickup`       | Confirm pickup of assigned order                                               |
| `POST` | `/v1/rider/shift/close`                   | Close active rider shift & go offline                                          |
| `POST` | `/v1/rider/shift/open`                    | Open rider shift & go online (max 1 active shift)                              |
| `POST` | `/v1/rider/sos`                           | Trigger emergency safety incident & pause new offers                           |

### Home Services (16)

| Method    | Endpoint                                              | Description                                                                                             |
| --------- | ----------------------------------------------------- | ------------------------------------------------------------------------------------------------------- |
| `GET`   | `/v1/bookings`                                      | List own bookings (cursor paginated)                                                                    |
| `POST`  | `/v1/bookings`                                      | Create conflict-free home-service booking                                                               |
| `GET`   | `/v1/bookings/{bookingId}`                          | Get booking detail, timeline, extras (start OTP for owner only)                                         |
| `POST`  | `/v1/bookings/{bookingId}/cancel`                   | Cancel booking with auto-refund if prepaid                                                              |
| `POST`  | `/v1/bookings/{bookingId}/extras/{extraId}/respond` | Customer approve/reject extra parts or labour quote                                                     |
| `POST`  | `/v1/bookings/{bookingId}/reschedule`               | Atomically reschedule booking to a new conflict-free slot                                               |
| `GET`   | `/v1/bookings/{bookingId}/tracking`                 | Canonical live booking tracking + Firebase RTDB & WebSocket channels                                    |
| `POST`  | `/v1/provider/apply`                                | Submit service-provider onboarding application                                                          |
| `PUT`   | `/v1/provider/availability`                         | Set weekly provider availability windows                                                                |
| `GET`   | `/v1/provider/bookings`                             | List bookings assigned to provider (exact address hidden until confirmed)                               |
| `POST`  | `/v1/provider/bookings/{bookingId}/action`          | Provider confirm/reject/on_the_way/arrived/complete/no_show                                             |
| `POST`  | `/v1/provider/bookings/{bookingId}/extras`          | Propose extra parts/labour quote requiring customer approval                                            |
| `POST`  | `/v1/provider/bookings/{bookingId}/start`           | Verify customer start OTP and begin service                                                             |
| `GET`   | `/v1/provider/me`                                   | Get provider profile & earnings                                                                         |
| `PATCH` | `/v1/provider/me`                                   | Update provider service_radius_km (1-40 km), base location, availability, bio, skills, or travel buffer |
| `POST`  | `/v1/provider/time-off`                             | Block provider time-off range                                                                           |

### Services (1)

| Method  | Endpoint                             | Description                                         |
| ------- | ------------------------------------ | --------------------------------------------------- |
| `GET` | `/v1/providers/{providerId}/slots` | Check available time slots for a provider & package |

### Payments & Wallet (13)

| Method   | Endpoint                           | Description                                                                                             |
| -------- | ---------------------------------- | ------------------------------------------------------------------------------------------------------- |
| `GET`  | `/v1/payments/{paymentId}`       | Get payment attempt status (owner or finance)                                                           |
| `POST` | `/v1/payments/{paymentId}/sync`  | Sync/confirm payment directly via Razorpay Orders/Payments API (no webhook secret needed)               |
| `POST` | `/v1/payments/create`            | Create or reuse Razorpay payment attempt for owned payable entity                                       |
| `POST` | `/v1/payments/verify`            | Verify Razorpay Checkout signature + live server-to-server capture check (works without webhook secret) |
| `POST` | `/v1/payouts/{payoutId}/dispute` | Raise a payout statement dispute                                                                        |
| `PUT`  | `/v1/payouts/bank-account`       | Add/update payee bank account (masked + 24h cooling-off)                                                |
| `GET`  | `/v1/refunds`                    | List own refunds                                                                                        |
| `POST` | `/v1/refunds`                    | Request refund (locked against remaining refundable balance)                                            |
| `GET`  | `/v1/refunds/{refundId}`         | Get refund status & history                                                                             |
| `GET`  | `/v1/wallet`                     | Get own wallet cash & coins balances                                                                    |
| `GET`  | `/v1/wallet/ledger`              | List immutable wallet ledger entries (cursor paginated)                                                 |
| `POST` | `/v1/wallet/topups`              | Create bounded wallet top-up intent (credited only on verified webhook capture)                         |
| `POST` | `/v1/webhooks/razorpay`          | Razorpay webhook receiver (raw-body HMAC verified)                                                      |

### Trust & Support (12)

| Method    | Endpoint                                    | Description                                                     |
| --------- | ------------------------------------------- | --------------------------------------------------------------- |
| `GET`   | `/v1/notifications`                       | List own notifications (cursor paginated)                       |
| `POST`  | `/v1/notifications/{notificationId}/read` | Mark notification read (only read_at mutated)                   |
| `POST`  | `/v1/notifications/read-all`              | Mark all own notifications read                                 |
| `GET`   | `/v1/reviews`                             | List published reviews for a store, rider, or provider          |
| `POST`  | `/v1/reviews`                             | Create review (completed order/booking only, once per target)   |
| `PATCH` | `/v1/reviews/{reviewId}/visibility`       | Publish/hide review and recompute aggregate rating              |
| `GET`   | `/v1/tickets`                             | List own tickets (or support queue for support role)            |
| `POST`  | `/v1/tickets`                             | Open support ticket (food_safety/safety auto-escalated)         |
| `GET`   | `/v1/tickets/{ticketId}`                  | Get ticket detail & messages                                    |
| `POST`  | `/v1/tickets/{ticketId}/attachments`      | Bind uploaded support attachment to ticket                      |
| `POST`  | `/v1/tickets/{ticketId}/messages`         | Append message to open ticket (closed tickets rejected)         |
| `POST`  | `/v1/tickets/{ticketId}/status`           | Transition ticket status (explicit reopen required from closed) |

### ImageKit Media (4)

| Method     | Endpoint                        | Description                                                                       |
| ---------- | ------------------------------- | --------------------------------------------------------------------------------- |
| `GET`    | `/v1/admin/imagekit/status`   | Check ImageKit configuration & upload stats                                       |
| `DELETE` | `/v1/media/imagekit/{fileId}` | Delete image asset from ImageKit                                                  |
| `POST`   | `/v1/media/imagekit/auth`     | Get short-lived signed upload params for ImageKit CDN (non-KYC public media only) |
| `POST`   | `/v1/media/imagekit/upload`   | Server-side image upload to ImageKit (base64 data URI or image URL)               |

### Storage (4)

| Method   | Endpoint                      | Description                                                          |
| -------- | ----------------------------- | -------------------------------------------------------------------- |
| `POST` | `/v1/storage/confirm`       | Confirm upload with optional magic-byte signature verification       |
| `GET`  | `/v1/storage/download`      | Verify signed download token metadata                                |
| `POST` | `/v1/storage/download-url`  | Generate short-lived audited signed download URL for private buckets |
| `POST` | `/v1/storage/upload-intent` | Request validated upload intent (MIME & size allowlist, opaque key)  |

### Admin (4)

| Method   | Endpoint                                        | Description                                                      |
| -------- | ----------------------------------------------- | ---------------------------------------------------------------- |
| `GET`  | `/v1/admin/audit-logs`                        | View redacted immutable audit trail                              |
| `POST` | `/v1/admin/roles/requests`                    | Initiate privileged role grant/revoke request (2-person control) |
| `POST` | `/v1/admin/roles/requests/{requestId}/decide` | Approve/reject role request (requester != approver enforced)     |
| `POST` | `/v1/admin/users/{userId}/suspend`            | Suspend or unsuspend a user account globally                     |

### Admin - Ops (13)

| Method   | Endpoint                                        | Description                                                                            |
| -------- | ----------------------------------------------- | -------------------------------------------------------------------------------------- |
| `GET`  | `/v1/admin/analytics/summary`                 | Marketplace GMV, orders, bookings, unit economics summary                              |
| `POST` | `/v1/admin/approvals/{entityType}/{entityId}` | Approve/reject/suspend store, rider, or provider + atomic role provisioning            |
| `POST` | `/v1/admin/dispatch/{orderId}`                | Trigger automatic or targeted rider dispatch offer                                     |
| `GET`  | `/v1/admin/dispatch/unassigned`               | List unassigned live orders awaiting dispatch                                          |
| `GET`  | `/v1/admin/firebase/status`                   | Inspect Firebase RTDB & FCM configuration & sync statistics                            |
| `GET`  | `/v1/admin/fraud-signals`                     | List fraud risk signals queue                                                          |
| `GET`  | `/v1/admin/incidents`                         | List operational/safety/privacy/payment incidents                                      |
| `POST` | `/v1/admin/notifications/test`                | Send test push notification via FCM HTTP v1 to a user device token                     |
| `GET`  | `/v1/admin/outbox`                            | Inspect outbox & dead-letter events                                                    |
| `POST` | `/v1/admin/outbox/process`                    | Process pending outbox batch                                                           |
| `POST` | `/v1/admin/pauses`                            | Activate emergency pause (global/vertical/zone/store/rider/provider/payments/checkout) |
| `POST` | `/v1/admin/pauses/{pauseId}/resume`           | Resume an active emergency pause                                                       |
| `GET`  | `/v1/admin/riders/stale`                      | List online riders with stale GPS locations                                            |

### Admin - Catalog (3)

| Method   | Endpoint                                     | Description                                         |
| -------- | -------------------------------------------- | --------------------------------------------------- |
| `POST` | `/v1/admin/coupons`                        | Create promotional coupon with budget & kill switch |
| `POST` | `/v1/admin/coupons/{couponId}/kill-switch` | Immediately kill or re-enable coupon campaign       |
| `POST` | `/v1/admin/zones`                          | Create service zone (radius/pincode/polygon)        |

### Admin - Finance (10)

| Method   | Endpoint                                                           | Description                                                       |
| -------- | ------------------------------------------------------------------ | ----------------------------------------------------------------- |
| `POST` | `/v1/admin/finance/bank-accounts/{entityType}/{entityId}/verify` | Verify payee bank account (optionally waive cooling-off for test) |
| `POST` | `/v1/admin/finance/collections/{collectionId}/verify`            | Finance verify pending UPI-on-delivery collection proof           |
| `POST` | `/v1/admin/finance/payouts/{payoutId}/approve`                   | Maker-checker approve/reject payout (initiator != approver)       |
| `POST` | `/v1/admin/finance/payouts/{payoutId}/execute`                   | Execute approved payout with verified bank & idempotency key      |
| `POST` | `/v1/admin/finance/payouts/generate`                             | Generate pending_approval payout batch from eligible earnings     |
| `POST` | `/v1/admin/finance/reconcile/payments`                           | Run payment & wallet reconciliation job                           |
| `POST` | `/v1/admin/finance/refunds/{refundId}/execute`                   | Execute queued refund via Razorpay or wallet ledger               |
| `POST` | `/v1/admin/finance/riders/{riderId}/deposits`                    | Record atomic rider COD cash deposit                              |
| `GET`  | `/v1/admin/finance/wallet-reconcile`                             | Compare materialized wallet balances vs immutable ledger net      |
| `GET`  | `/v1/admin/finance/webhooks`                                     | Inspect redacted webhook event inbox                              |

### Internal (1)

| Method   | Endpoint                         | Description                                                   |
| -------- | -------------------------------- | ------------------------------------------------------------- |
| `POST` | `/v1/internal/maintenance/run` | Run idempotent scheduled maintenance (x-cron-secret required) |

### WebSocket Endpoint (1)

| Protocol | Endpoint                                 | Description                                                     |
| -------- | ---------------------------------------- | --------------------------------------------------------------- |
| `WS`   | `/v1/ws?token=<jwt>&channel=<channel>` | Authenticated, channel-scoped live updates (strips OTP/KYC/PII) |

---

## 10. Live Supabase `foody` Database Sync (`schema.sql` Snapshot)

Updated [`schema.sql`](file:///D:/Projects/Quiki/schema.sql) directly from the live **Supabase `foody`** PostgreSQL database after migrations **`quicki_05_food_management_tables`** and **`quicki_06_checkout_rules_and_security`** (**99 total `public` tables**, **98 non-PostGIS**, **20 enums**, **55 custom `public` + `private` functions**, **128 RLS policies**, **3 storage buckets**).

### Applied Migration Histories (Note: dual history currently exists)

- **`supabase_migrations.schema_migrations`**:
  - `20261225010828` `archive_old_foody_schema`
  - `20261225010916` `quicki_01_tables`
  - `20261225011003` `quicki_02_order_functions`
  - `20261225011047` `quicki_03_booking_finance_triggers`
  - `20261225011109` `quicki_04_security_realtime_storage`
  - `20261225085810` `quicki_05_food_management_tables`
  - `20261225085835` `quicki_06_checkout_rules_and_security`
- **`public._schema_migrations`**:
  - `0006_additive_hardening_on_existing_schema.sql`
  - `0007_supabase_buckets_policies_and_hardening.sql`

### New Tables Added by `quicki_05` (22 tables)

| Area               | Tables                                                                                                    |
| ------------------ | --------------------------------------------------------------------------------------------------------- |
| Menu & Discovery   | `menu_sections`, `addon_groups`, `cuisines`, `store_cuisines`                                     |
| Orders & Billing   | `order_adjustments`, `invoices`, `cancellation_policies`                                            |
| Finance & Pricing  | `platform_ledger`, `payout_adjustments`, `commission_rules`, `surge_rules`                        |
| Riders & Marketing | `rider_incentives`, `rider_incentive_progress`, `campaigns`, `notification_templates`             |
| Grocery            | `suppliers`, `item_batches`, `purchase_orders`, `purchase_order_items`, `substitution_requests` |
| Home Services      | `booking_reschedules`, `warranty_claims`                                                              |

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

| RPC                              | Purpose                                                                                       |
| -------------------------------- | --------------------------------------------------------------------------------------------- |
| `my_store_terms()`             | Returns store owner's private commercial terms (`commission_pct`, etc.)                     |
| `provider_account()`           | Returns provider's own `base_location`, `cash_due_paise`, `commission_pct`              |
| `nearby_providers(...)`        | Public safe provider discovery filtered by provider radius & zone (no `base_location` leak) |
| `confirm_upi_collection(...)`  | Marks a UPI-on-delivery order as paid after collection proof                                  |
| `nearby_stores(...)`           | Service-zone-aware store discovery                                                            |
| `place_order(...)`             | Enforces `store_hours`, item timings, add-on group min/max                                  |
| `rider_deliver(...)`           | Completes handover via OTP; leaves UPI-on-delivery pending                                    |
| `mark_notification_read(uuid)` | Marks notification read (`UPDATE` grant locked to `read_at`)                              |
| `claim_outbox_events(int)`     | `service_role` only `FOR UPDATE SKIP LOCKED` queue claim                                  |
| `reconcile_wallets()`          | `service_role` only wallet vs ledger reconciliation                                         |

### Still Open on Live `foody` SQL (Tracked Honestly)

- **17 RLS policies** still reference `private.is_admin()` (replace with scoped `can_manage_*` helpers).
- **SQL OTP storage** (`order_otps` / `booking_otps`) still stores plaintext in the SQL baseline (note: the Render Fastify API stores **HMAC-SHA256 hashed OTPs**).
- **`payments` table** has no `CHECK` constraint enforcing `purpose` matches `order_id` / `booking_id` / `topup_intent_id`.
- **`providers.visiting_fee_paise`** has no upper/lower bound `CHECK` constraint.
- **Dual migration history** (`supabase_migrations.schema_migrations` vs `public._schema_migrations`) needs consolidation.
- **Hosting & architecture:** Backend runs on **Render** (`https://qback-ft4k.onrender.com`), NOT Supabase Edge Functions; update `DATABASE_URL` on Render to Supabase **Session pooler** (IPv4) URI so `/ready` passes `db_ok: true`.