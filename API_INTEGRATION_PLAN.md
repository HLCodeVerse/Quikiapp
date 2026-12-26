# Quiki Android API integration

## Scope and architecture

The Android project is `D:\Projects\quikicustomer` and the Fastify backend is `D:\Projects\Quiki`. The Android API base URL is configured in `app/build.gradle.kts`. Requests pass through `QuickiApiClient`, `ApiQuickiStore`, `QuickiRepository`, and `QuickiViewModel` to Compose screens. The repository also retains local and Firestore paths. Backend contracts are defined by the Zod schemas in `src/routes` and the services in `src/services`.

Use server prices, availability, status, and permissions as authoritative. Persist tokens through `QuickiPrefsDataStore`, refresh on 401, and show actionable errors. Coordinates and contact details must come from the saved address. Keep payment secrets on the server. Test mutations against a local test backend or sandbox.

## Phase 1 — Launch, authentication and location

| Screen | Contract | Verification |
| --- | --- | --- |
| Splash | `GET /v1/config`, GitHub release check, persisted session and token refresh | Fresh launch, valid session, expired session, offline launch |
| Onboarding | Local first-launch preference | Three slides, skip, get started, relaunch |
| Mobile sign-in | `POST /v1/auth/otp/send` | +91 validation, device hint, legal sheets, rate limits |
| OTP | `POST /v1/auth/otp/verify`, `POST /v1/auth/refresh`, `GET /v1/me` | Invalid and expired OTP, resend, session restore |
| Startup location | Address CRUD, `POST /v1/serviceability/check` and `GET /v1/home` | GPS denied, pin selection, receiver details, save and refresh |

## Phase 2 — Main tabs

| Screen | Contract | Verification |
| --- | --- | --- |
| Food, Grocery, Services home | `GET /v1/home`, `/v1/stores`, `/v1/providers`, `/v1/packages`, `/v1/categories`, `/v1/banners`, `/v1/coupons` | Location filtering, empty feeds, open stores, vertical switching |
| Search | `GET /v1/search`, local recent queries | Debounce, stale response cancellation, empty query, mixed results |
| Categories | `GET /v1/categories` | All three verticals, location changes |
| Orders and bookings | `GET /v1/orders`, `/v1/bookings` | Active and past records, refresh and navigation |
| Profile and edit | `GET/PATCH /v1/me`, `POST /v1/auth/logout`, privacy request for erasure | Save, sign out, account deletion request and failure handling |

## Phase 3 — Discovery and stores

| Screen | Contract | Verification |
| --- | --- | --- |
| Subcategory explorer | `GET /v1/categories/:categoryId/items` | Correct category and location |
| Catalog mode | `GET /v1/stores`, `/v1/packages`, `/v1/providers` and home feed | See-all navigation and empty results |
| Deals | `GET /v1/coupons`, `POST /v1/coupons/validate` | Eligible and rejected codes |
| Restaurant and grocery | `GET /v1/stores/:id`, `/v1/stores/:id/menu`, `/v1/reviews` | Menu, stock, reviews and cart |
| Item detail | Menu variants and add-ons, `POST /v1/favorites` | Valid selections, quantity, favorites, store replacement |

## Phase 4 — Cart, checkout and tracking

| Screen | Contract | Verification |
| --- | --- | --- |
| Cart and receiver gate | `GET/POST /v1/carts`, `POST/DELETE /v1/carts/:id/items`, address CRUD, coupon validation | Single store, quantity changes, missing receiver and map pin |
| Checkout | `POST /v1/quotes`, `POST /v1/orders`, `POST /v1/payments/create` and `/verify` | Server totals, tip, coins, COD, wallet, Razorpay, repeated submission |
| Order success | Order ID returned by placement | Navigate to home and tracking after successful placement |
| Live tracking | `GET /v1/orders/:id/tracking`, `/invoice`, `/contacts`, `POST /v1/orders/:id/cancel`, `/reorder`, item substitution | Status updates, map, OTP visibility, cancel and reorder |

## Phase 5 — Home services

| Screen | Contract | Verification |
| --- | --- | --- |
| Service types | `GET /v1/categories?vertical=services` | Categories and navigation |
| Packages | `GET /v1/packages` | Package selection and price |
| Providers | `GET /v1/providers` | Verified providers and location |
| Provider detail and booking | `GET /v1/providers/:id/slots?package_id=…&date=…`, `GET /v1/reviews`, `POST /v1/bookings` | Package-specific slots, timezone, conflict, address and payment |
| Booking success | Booking ID returned by creation | Navigate to tracking |
| Booking tracking | `GET /v1/bookings/:id/tracking`, `POST /v1/bookings/:id/reschedule`, `/cancel`, `/extras/:id/respond`, `/warranty-claims` | Reschedule, conflicts, approval and warranty |

## Phase 6 — Reviews and account

| Screen | Contract | Verification |
| --- | --- | --- |
| Review | `POST /v1/reviews` | Completed order or booking, duplicate rejection |
| Favourites | `GET/POST /v1/favorites`, `DELETE /v1/favorites/:type/:id` | Add, remove, reload |
| Saved addresses | `GET/POST/PATCH/DELETE /v1/addresses` | Contact fields, coordinates and default address |
| Notifications | `GET /v1/notifications`, `POST /v1/notifications/:id/read`, `/read-all`, `POST /v1/devices` | Read state and push registration |
| Rewards and referral | `POST /v1/me/check-in`, `GET /v1/referrals`, `POST /v1/referrals/apply` | Idempotent check-in and referral validation |
| Wallet | `GET /v1/wallet`, `/ledger`, `POST /v1/wallet/topups`, payment create and verify | Credit only after verified payment |
| Support | `GET/POST /v1/tickets`, `GET /v1/tickets/:id`, `POST /v1/tickets/:id/messages`, `GET/POST /v1/refunds` | Ticket chat, refund status and validation |
| Privacy | `GET/POST /v1/consents`, `GET/POST /v1/privacy-requests` | Versioned consent and erasure request status |

## Phase 7 — Global gates

| Overlay | Contract | Verification |
| --- | --- | --- |
| Update | `GET /v1/config`, GitHub release metadata, APK updater | Optional and forced update, download failure |
| Replace cart | Local confirmation followed by server cart synchronization | Reject preserves cart, accept replaces it |
| Maintenance | `GET /v1/config` and backend pause errors | Gate on maintenance, retry after recovery |

## Verification and release checklist

1. Run backend `npm run typecheck` and `npm test` from `D:\Projects\Quiki`.
2. Run `java -classpath gradle/wrapper/gradle-wrapper.jar org.gradle.wrapper.GradleWrapperMain :app:testDebugUnitTest :app:assembleDebug` from the Android project.
3. Run on an Android device with a reachable test backend. Exercise each row above with valid, empty, rejected, and offline responses. Use test SMS and Razorpay credentials.
4. Verify persisted data after process restart and confirm that payment, deletion, cancellation and booking failures never show success.

## Known boundaries

Account erasure is a privacy request until the backend processes it. Live SMS, push delivery, Razorpay capture, map tiles, routing and APK installation require configured external services and device testing. Backend automated tests use test fixtures and do not establish production deployment health.

## Implementation and verification record

The existing API-backed repository supplies the screen flows above. This pass aligned saved-address contacts, consent versions, notification preferences, wallet balances and ledgers, favourites, order line snapshots and substitutions, booking metadata and extras, package-specific live slots and rescheduling, refund requests, and account erasure requests. Cart synchronization is serialized and stops on failed removal. Backend changes include ownership checks for cart removal, refund references and review targets.

Backend type checking and all 46 automated tests passed against the local test application. Android debug assembly and all 33 unit tests passed. The configured public `/health` endpoint returned HTTP 502 during the live check. Device-level end-to-end verification and external provider checks remain outstanding.
