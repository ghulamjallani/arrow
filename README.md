# Arrow Escape: Mind Maze

A minimalist, offline-first Android puzzle game built with **Kotlin**, **Jetpack Compose**, custom **Android Canvas** vector rendering, **Room SQLite**, and a deterministic procedural puzzle generator supporting **10,000+ validated levels**.

## Key Features
- **Custom Vector Canvas Engine:** Straight, L-shaped, U-shaped, zigzag, and multi-turn arrows with smooth rounded corners, sharp arrowheads, slithering curved-path escape animations, blocked bounce-back feedback, pinch-to-zoom, drag-to-pan, and double-tap zoom reset.
- **10,000+ Guaranteed-Solvable Levels:** Curated tutorial levels (1–10) plus a deterministic reverse-construction generator and `PuzzleSolver` validator ensuring zero deadlocks across all 8 tiers (Tutorial through Legendary).
- **7 Game Modes:** Classic, Daily Challenge (with streaks & 28-day history), Time Attack, Endless, Zen (unlimited lives), Expert, and Shape Mode (10 original silhouettes).
- **Intelligent Rule-Based Hint System:** Computes currently unobstructed arrows using the dependency graph — zero external AI API or internet required.
- **Offline Room Persistence:** Saves profile, levels, coins, hints, unlocked themes, 54 achievements, daily rewards, settings, and exact mid-level board state after every move. Includes JSON backup export/import via Android Storage Access Framework (works with local storage and Google Drive).
- **Synthesized Offline Audio & Haptics:** Original PCM `AudioTrack` SFX and optional ambient music loop with independent music, SFX, and vibration toggles.
- **10 Themes & Accessibility:** Classic Minimal, Midnight Dark, Ocean Blue, Forest Green, Soft Pastel, Arcade Dark, Warm Wood, Retro Print, Ink Mono, and Okabe-Ito Colorblind-Safe Colorful Flow, plus adjustable arrow thickness, high contrast, reduced motion, and visual feedback cues.
- **14 Localizations with RTL:** English, Urdu (RTL), Arabic (RTL), Hindi, Spanish, French, German, Portuguese, Turkish, Indonesian, Japanese, Korean, Chinese, and Russian. Puzzle board mechanics remain strictly LTR regardless of UI locale.

## Google Play Store Readiness

### Short Description (≤ 80 chars)
Minimalist arrow escape puzzle with 10,000+ solvable levels. Play offline!

### Long Description
Unwind and sharpen your focus with **Arrow Escape: Mind Maze**. Every board is a crisp, handcrafted tangle of directional arrows. Tap any arrow to slide it out along its path — clear blockers in the right order, protect your three lives, and watch every arrow glide cleanly off the board.

- **10,000+ Validated Puzzles:** Every level is generated deterministically and verified deadlock-free.
- **7 Ways to Play:** Classic, Daily Challenge, Time Attack, Endless, Zen, Expert, and Shape Mode.
- **Play Offline Anywhere:** Zero account required, instant launch, and automatic mid-puzzle save & restore.
- **Minimalist Design:** 10 high-contrast themes including colorblind-safe colors, dark mode, adjustable thickness, and smooth 60+ FPS vector animations.
- **54 Achievements & Daily Rewards:** Earn virtual coins to unlock themes and extra hints.

### Privacy Policy & Data Safety Disclosure Summary
- **Data Stored Locally Only:** Progress, coins, hints, achievements, daily streaks, and preferences are stored on-device in SQLite (`arrow_escape.db`). No account, login, or remote backend is required.
- **Optional Backup:** Users may export/import a local JSON backup via the Android Storage Access Framework (user-initiated).
- **Advertising:** Uses official Google AdMob test unit IDs during development (`AdsController.kt`). Replace test IDs with live AdMob IDs and complete the Google Play Data Safety advertising ID disclosure before production release.
- **Billing:** Product SKU `arrow_escape_remove_ads` is prepared in `BillingController.kt` for Google Play Billing Library checkout.

## Building APK / AAB
```bash
# Debug APK
./gradlew :app:assembleDebug

# Release Android App Bundle (.aab)
./gradlew :app:bundleRelease

# Run unit tests + 10,000-level batch validation + Robolectric persistence tests
./gradlew :app:testDebugUnitTest
```

## Replacing Test AdMob IDs for Production
1. Update `com.google.android.gms.ads.APPLICATION_ID` in `app/src/main/AndroidManifest.xml`.
2. Replace `TEST_BANNER_UNIT_ID`, `TEST_INTERSTITIAL_UNIT_ID`, and `TEST_REWARDED_UNIT_ID` in `app/src/main/java/com/example/monetization/AdsController.kt`.
3. Add the Play Store `play-services-ads` and `billing-ktx` artifacts when publishing with live ad traffic and store checkout.
