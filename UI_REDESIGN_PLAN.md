# Quicki Customer UI Redesign Plan

Status: Phase 1 — implementation in progress

## Scope and design direction

Quicki is a multi-vertical customer marketplace: food delivery, grocery delivery, and home services. The reference images are visual inspiration only. They do not define Quicki's copy, brand, navigation, data, or business rules.

The redesign will keep the existing Android Jetpack Compose architecture, repository/API contracts, navigation graph, and real state handling. It will improve hierarchy, density, touch ergonomics, motion, accessibility, and resilience across compact and large phones.

Design direction: **Quicki Local** — warm, fast, trustworthy, and distinctly local. The UI should feel premium through clear information hierarchy, strong food/product imagery, confident spacing, useful feedback, and restrained motion—not through decorative clutter or competitor imitation.

## Existing product evidence

- Platform: Android, Jetpack Compose, Material 3, min SDK 24, target SDK 37.
- Existing verticals: `FOOD`, `GROCERY`, and `SERVICES`.
- Existing navigation: Home, Search, Orders, Profile plus push routes for stores, catalogs, services, cart, checkout, tracking, rewards, wallet, support, and privacy.
- Existing domain/data: authenticated API client, repository/ViewModel state, cart, addresses, orders/bookings, notifications, wallet, rewards, Razorpay, WebSocket/live tracking, and local persistence.
- Existing visual foundation: Plus Jakarta Sans, semantic accent tokens, shared Quicki components, edge-to-edge activity, and existing local image assets.
- Important backend constraints to preserve: store hours, item serving windows, add-on min/max validation, zone-aware discovery, payment verification, UPI-on-delivery pending state, and live order/booking updates.

## Primary customer flows

1. Discover: launch → onboarding/auth (when needed) → location → vertical home → search/category/store/provider.
2. Buy food or grocery: listing → detail/menu → customization → cart → address/payment → confirmation → tracking → review.
3. Book a service: services → service type → provider/package → slot/address → payment → booking confirmation → booking tracking → review.
4. Manage account: orders/bookings → order detail/tracking → support/review; profile → addresses/wallet/rewards/notifications/favourites/privacy.

## Screen inventory and delivery order

### Phase 1 — foundation and first vertical slice

Goal: establish the visual system and ship one coherent food ordering journey.

1. Splash / launch — brand entry and session routing.
2. Onboarding — value proposition, permission context, and skip/continue behavior.
3. OTP sign-in — phone entry, verification, loading, retry, and error states.
4. Home — location, global search, vertical switcher, offers, categories, recommendations, and bottom navigation.
5. Search — query, recent searches, filters, empty/error/offline states.
6. Restaurant listing / subcategory — sort/filter, store cards, delivery metadata, pagination/loading.
7. Restaurant menu — store header, sections, item cards, add-ons, unavailable/closed states.
8. Cart — quantity bounds, substitutions/availability, coupon, totals, and sticky checkout action.
9. Checkout — address, payment, fee/discount breakdown, validation, Razorpay/UPI states, and retry.
10. Order success — confirmation, receipt summary, next actions.

### Phase 2 — fulfillment and retention

11. Active order tracking — status timeline, map, rider/store contact, ETA, cancellation/support.
12. Orders and bookings — active/history tabs, filters, empty and retry states.
13. Review — rating, comments, target context, submit/error/success.
14. Deals and offers — offer cards, eligibility, applied/expired states.
15. Favourites — saved stores/items, remove/restore feedback, empty state.

### Phase 3 — grocery vertical

16. Grocery home — category-led discovery, household missions, delivery windows.
17. Grocery catalog/subcategory — dense but readable product list, stock/substitution states.
18. Grocery store/detail — product variants, quantity limits, availability and delivery context.

### Phase 4 — home services vertical

19. Services home — service categories, trust signals, urgent entry points.
20. Provider list — filters, provider cards, availability and service radius messaging.
21. Provider detail/package — pricing, inclusions, reviews, slots, policies.
22. Booking checkout/success — slot, address, payment, reschedule/cancellation rules.
23. Booking tracking — provider status, OTP/start flow, extras approval, support.

### Phase 5 — account and trust surfaces

24. Profile — identity, shortcuts, account sections, sign-out.
25. Addresses — add/edit/delete/default, receiver details and validation.
26. Notifications — read/unread, mark all read, deep-link behavior.
27. Wallet — cash/coins balances, ledger, top-up and payment status.
28. Rewards/referrals — balance, progress, referral sharing and redemption states.
29. Help/support — issue categories, ticket list/detail, attachments/messages.
30. Privacy/consent and informational pages — readable legal content, consent state.

## Shared UI system to standardize before screen work

- Semantic roles: background, surface, elevated surface, primary text, muted text, border, accent, success, warning, danger, info, disabled.
- Spacing: existing 4/8 rhythm, with screen gutters and content-driven heights; no fixed device-specific coordinates.
- Shapes: separate control, card, media, sheet, and pill roles rather than one universal radius.
- Components: location header, search field, vertical switcher, section header, offer rail, category tile, store card, item row, quantity stepper, filter chip, address card, payment row, sticky action bar, skeleton, empty/error/offline card, snackbar, and confirmation sheet.
- States: default, pressed, focused, selected, disabled, loading, empty, error, offline, permission denied, partial data, and success.
- Accessibility: minimum 48dp touch targets, content descriptions for meaningful imagery, semantic labels for icon actions, scalable typography, contrast checks, and reduced-motion behavior.

## Motion contract

- Navigation: short fade/slide continuity between list and detail; interruptible by back.
- Add to cart: pressed feedback, quantity/count transition, and cart bar reveal; no blocking animation.
- Sheets: platform-like bottom-sheet entrance/dismissal with drag and back support.
- Tracking: animate only meaningful status/map changes; avoid decorative loops.
- Reduced motion: remove spatial transitions and use opacity/state changes only.
- Performance: animate transforms/alpha where possible, keep image work off the main thread, and use lazy lists for long content.

## Phase checklist

Each phase is complete only when every screen in it has:

- Intent, structure, navigation/back behavior, and primary action documented.
- Real existing state wired; mock data clearly isolated if unavoidable.
- Loading, empty, error, offline, disabled, and success states handled where relevant.
- Compact-phone and larger-phone layout checked, including insets and keyboard behavior.
- Touch semantics, contrast, text scaling, and reduced-motion behavior checked.
- Formatter, static analysis, relevant unit/UI tests, and a debug build run.
- Visual inspection performed on representative screenshots or emulator surfaces.

## First implementation slice

The first code slice will be Phase 1 screens 4–10: Home → Search/listing → restaurant menu → Cart → Checkout → Success. This gives Quicki a real end-to-end customer journey and establishes reusable components before the remaining routes are restyled.

Before implementation sign-off, verify the existing API and ViewModel state paths rather than inventing behavior. In particular, preserve checkout error handling for `STORE_CLOSED`, `ITEM_NOT_SERVED_NOW`, and `ADDON_SELECTION_INVALID`, and do not present payment success until the existing payment verification flow confirms it.

## Phase 0 audit result

The repository already contains route coverage and domain screens for the inventory above. The redesign should therefore be an incremental UI/interaction modernization, not a framework migration or a disconnected set of image mockups. No PNG asset generation is required for Phase 0; existing local assets will be reused first, and new assets will be added only where they solve a real hierarchy or product communication need.

## Implementation log

### Completed

- Audited the existing Compose navigation, screen inventory, design tokens, ViewModel/repository wiring, local assets, and API/schema documentation.
- Preserved pre-existing user changes in `ApiQuickiStore.kt`, `CartCheckoutScreens.kt`, and `gradle.properties`.
- Updated the shared sticky cart action to apply navigation-bar insets and expose button semantics for accessibility.
- Updated the shared search control so click-to-search variants expose an accessible button role and meaningful label while retaining the editable search behavior.
- Redesigned the Food Home content surface with a premium Quicki welcome hero, functional search CTA, value badges, and a softer surface hierarchy while keeping banners, stores, dishes, orders, and cart actions backed by existing state.
- Redesigned Search discovery with a premium gradient discovery hero, functional focus CTA, and softer result-surface hierarchy while retaining real query, recent-search, filter, sort, store, item, provider, loading, error, and empty-state behavior.
- Added project-local PNG assets for auth/onboarding imagery: `quicki_auth_hero.png`, `quicki_onboarding_food.png`, `quicki_onboarding_grocery.png`, and `quicki_onboarding_services.png`.
- Updated onboarding and mobile OTP authentication to consume the PNG assets and added a secure sign-in reassurance panel without changing the real OTP/login/signup backend flow.
- Added Android Compose `ContentType.PhoneNumber` autofill metadata to the mobile input so tapping/focusing the field can surface a saved phone number from the device autofill service; manual entry remains supported.
- Verified the autofill change with `:app:compileDebugKotlin`: **BUILD SUCCESSFUL**.
- Redesigned the restaurant/catalog listing route with a context-aware premium hero, clearer listing hierarchy, softer surface background, and retained live filters, store/item data, favorites, add-to-cart, detail sheets, and sticky cart behavior.
- Verified the catalog redesign with `:app:assembleDebug`: **BUILD SUCCESSFUL**.
- Fixed root-stage routing so DataStore startup defaults cannot keep the app stuck on Splash; onboarding, auth, and authenticated app stages now resolve from concrete defaults after the splash timer.
- Added a fifth bottom tab, Categories, with separate Food/Grocery/Services category labels, copy, icons, and subcategory navigation that updates the active vertical instead of mixing content.
- Improved the Food Home surface hierarchy so its editorial promo, categories, restaurants, and dishes read as elevated modules rather than one flat white canvas.
- Verified the navigation, Categories, and Home hierarchy changes with a clean `:app:assembleDebug`: **BUILD SUCCESSFUL**.
- Redesigned the Orders/Bookings space as a premium fulfillment hub with a gradient journey header, elevated order and booking cards, softer background hierarchy, and preserved tracking, reorder, rating, active/past, loading, error, and empty-state behavior.
- Verified the Orders redesign with `:app:compileDebugKotlin`: **BUILD SUCCESSFUL**.
- Reworked order and booking card internals to prevent overlap/overflow: long names wrap safely, item/service metadata is contained, totals have their own column, primary actions have dedicated space, and rating actions use full-width rows on compact phones.
- Verified the responsive card reflow with `:app:compileDebugKotlin`: **BUILD SUCCESSFUL**.
- Ran `:app:testDebugUnitTest` through the available POSIX Gradle wrapper: **BUILD SUCCESSFUL** (33 actionable tasks).
- Built the redesigned debug app with `:app:assembleDebug`: **BUILD SUCCESSFUL** (39 actionable tasks).

### In progress

- Restyling the Phase 1 Home → discovery → menu → cart → checkout vertical slice with shared components and real state.
- Verifying checkout/backend edge cases against existing API behavior before adding any new integration.
