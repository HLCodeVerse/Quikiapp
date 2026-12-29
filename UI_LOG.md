# Quiki Customer App — UI Architecture & Craft Log

## 2026-12-29: Progressive Scroll-Reveal Home & Notification Fixes
- **Progressive Home Feed (`FoodAppHome.kt`):**
  - Replaced single-shot full-feed composition with a 3-stage `LazyColumn` (`rememberLazyListState` + `snapshotFlow`) that loads top discovery first (`Stage 0`), reveals Nearby Kitchens in batches of 6 on scroll (`Stage 1`), and reveals Fast Delivery, Saved Kitchens, Order Again, and Vegetarian Favorites (`Stage 2`) with a `ShimmerBox` scroll loader.
  - Added GPU-accelerated `ScrollRevealSlideUp` (`graphicsLayer { alpha; translationY }`, `300ms` `FastOutSlowInEasing`) so sections slide up smoothly at 60fps as they enter the viewport.
- **Notifications & Permissions:**
  - Added `audience=customer` query parameter across all `/v1/notifications` endpoints in `QuickiApiClient.kt` for multi-role phone numbers.
  - Keyed Android 13+ `POST_NOTIFICATIONS` permission check on `profile?.id` in `QuickiNavGraph.kt` so fresh logins prompt reliably.
- **CI Firebase Config:**
  - Removed `app/google-services.json` from `.gitignore` so GitHub Actions picks up `repo:app/google-services.json` automatically.
