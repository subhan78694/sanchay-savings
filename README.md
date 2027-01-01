<p align="center">
  <img src="assets/sanchay_logo.png" alt="Sanchay Logo" width="128" height="128" style="border-radius: 28px;" />
</p>

<h1 align="center">Sanchay — Savings Challenge Tracker</h1>

<p align="center">
  A tactile, skeuomorphic Android Savings Challenge Tracker built with <strong>Kotlin</strong>, <strong>Jetpack Compose</strong>, <strong>Material 3</strong>, <strong>Room</strong>, <strong>DataStore</strong>, <strong>Jetpack Glance</strong>, and <strong>Supabase</strong> cloud sync — featuring deterministic Indian Rupee (<code>en-IN</code>, e.g., <code>₹1,33,590</code>) formatting.
</p>

<p align="center">
  <a href="https://github.com/subhan78694/sanchay-savings/releases/latest">
    <img src="https://img.shields.io/badge/Download-Sanchay_APK_v1.0.1-145938?style=for-the-badge&logo=android&logoColor=white" alt="Download APK" />
  </a>
</p>

<p align="center">
  <img src="assets/sanchay_banner.png" alt="Sanchay App Banner" width="100%" />
</p>

## Features

- **4 Exact Savings Formulas**
  - **Multiplier (365-Day Standard)**: `1x`, `2x`, `5x`, `10x` + custom (`day × multiplier`, target `66,795 × multiplier`, amber warning chip on `5x+`)
  - **Reverse (365-Day Descending)**: default `2x` + custom (`(366 − day) × multiplier`)
  - **52-Week Formula**: `₹100` / `₹200` + custom (`week × base`, target `base × 52 × 53 / 2`)
  - **Monthly SIP**: `₹1,00,000` / `₹2,00,000` / `₹5,00,000` + custom (`ceil(target / 12)`)
- **Skeuomorphic Material System & 120Hz Motion**
  - Light (linen cream ledger & forest leather) and Dark (brushed obsidian slate & hunter leather) themes, plus optional Material You dynamic colors.
  - `drawWithCache`-cached grain/pebble textures, recessed glass progress tubes, watch-dial progress ring, spring-animated sliding segmented toggle, convex depressing push-buttons, smooth `Double`-precision rupee count-up & odometer wheels, `PathMeasure` SVG checkmarks, `SharedTransitionLayout` plan morphing, swipe-to-pay/undo, and Canvas confetti bursts (`25% / 50% / 75% / 100%`) with reduced-motion support.
- **Offline-First Persistence + Instant Supabase Sync**
  - Local Room DB (v2 with UUID `remoteId` migration) + DataStore Preferences.
  - Email/Password Supabase Auth with Welcome screen, password visibility toggle, Confirm Password, Forgot Password, Resend Confirmation, and an animated **Email Confirmed** screen via `sanchay://auth-confirmed`.
  - Pull-first re-login clears untouched sample data and restores your real cloud plans.
  - Instant background push on every create/duplicate/edit/reset/delete/import & Glance widget action, backed by a real-time `NetworkMonitor`, persistent pending-delete/dirty-upload queues, foreground resume sync, and 15-minute WorkManager auto-sync.
- **Compact Glance Widget, Reminders & Backups**
  - Responsive 4×1 strip / 4×2 utility Glance widget with one-tap `Pay` and `Undo`.
  - WorkManager smart reminders (skips already-paid slots) with time picker.
  - Local JSON/CSV export & JSON import via Storage Access Framework.

## Local Setup

1. Copy `local.properties.example` to `local.properties` and set:
   - `sdk.dir` (your Android SDK path)
   - `supabase.url` (`https://<project-ref>.supabase.co`)
   - `supabase.publishable.key` (`sb_publishable_...`)
2. In Supabase Auth → URL Configuration, add `sanchay://auth-confirmed` to **Redirect URLs**.
3. Build and run tests:

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```
