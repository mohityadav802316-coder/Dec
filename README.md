# Peewee Block — Personal Guard V2.0

A privacy-first personal Android security application built with Kotlin, Jetpack Compose (Material 3), Room Database, Android Keystore, Coroutines, DataStore, and WorkManager.

**VPN Completely Removed:** No `VpnService`, TUN interface, local VPN, DNS packet interception, or Always-On VPN APIs are used anywhere in this app.

## Modules & Architecture
- `core/` — `AppContainer`, `AppPreferences` (DataStore), `FeatureState` transparency enum.
- `database/` — Room Database (`PeeweeDatabase`, entities, DAOs, reactive Flows).
- `rules/` — `DomainEngine` (exact/subdomain matching, allowlist override, adult TLD/keyword checks) and `DomainRepository` (CRUD, dedupe, false-positive reports, import/export).
- `networkfree/` — `LocalBackupManager` (SHA-256 checksums, JSON backup/restore snapshots, offline seed CSV loader).
- `recovery/` — `DatabaseUpdateManager` + `WorkManager` daily sync (StevenBlack `porn-only` hosts source, 3,000+ threshold check, backup before update, automatic rollback).
- `browser/` — `BrowserProtectionManager` (installed browser detection, compatibility report, SafeSearch status, local URL filter check).
- `accessibility/` — `GuardAccessibilityService` (consent-first monitoring of Settings, App Info, System UI, and browser UI events; `canRetrieveWindowContent="false"`, no scraping, no password/message reading, no notification content storage, no forced Settings exit).
- `authentication/` — `PinSecurityManager` (Android Keystore AES-256-GCM wrapped salted PBKDF2-HMAC-SHA256 120k-iteration PIN hash, progressive lockout, 24h recovery timer reset on reboot).
- `administration/` — `AndroidPolicyManager`, `AdminReceiver`, `BootReceiver` (official `DevicePolicyManager` uninstall/managed browser restrictions & safe owner release).
- `integrity/` — `AppIntegrityMonitor` (permissions, service health, DB checksum, Keystore, battery optimization, Android 16 / device compatibility report).
- `audit/` — `AuditRepository` (privacy-safe local event log with search and category filters; never stores PINs or browsing history).
- `ui/` — Central 3-palette minimal theme (`Color.kt`, `Type.kt`, `Spacing.kt`, `Shapes.kt`, `Theme.kt`), shared components (`AppComponents.kt`), and 10 Jetpack Compose screens.

## Theme Palettes
Switch the entire app palette by changing one line in `app/src/main/java/com/peewee/block/ui/theme/Color.kt`:
- `AppPalette.ForestPink` (default) — Forest green + soft pink (dark)
- `AppPalette.MidnightGold` — Midnight navy + warm gold (dark)
- `AppPalette.WarmTealCoral` — Warm off-white + deep teal + coral (light)

## How to Build the APK

### Option 1: GitHub Actions (Automatic — No PC Needed)
1. Push this repository to GitHub (using the AI Studio **GitHub** button or `git push`).
2. Open the **Actions** tab on GitHub and select **Build & Check Android APK** (runs automatically on every push to `main`/`master`, or click **Run workflow**).
3. After completion, download `peewee-block-debug-apk`, `peewee-block-release-apk`, and `android-lint-report` from the **Artifacts** section.

> **Note:** The workflow decodes `debug.keystore.base64` into `debug.keystore` (or creates a temporary keystore via `keytool`) to satisfy `signingConfigs.debugConfig` in `app/build.gradle.kts`. For Play Store publishing, replace with your own private release keystore stored in GitHub Secrets.

### Option 2: Command Line (JDK 17 + Android SDK 36)
```bash
# Decode signing keystore if missing
base64 --decode debug.keystore.base64 > debug.keystore

chmod +x gradlew
./gradlew :app:compileDebugKotlin :app:lintDebug
./gradlew :app:assembleDebug :app:assembleRelease
```
APKs are generated at:
- `app/build/outputs/apk/debug/app-debug.apk`
- `app/build/outputs/apk/release/app-release.apk`

### Option 3: Android Studio
Open the project root in Android Studio, allow Gradle sync to finish, then choose **Build → Build Bundle(s) / APK(s) → Build APK(s)**.

## Notes & Known Limitations
- **Offline seed CSV:** `app/src/main/assets/seed_domains.csv` is a compact offline fallback list (16 sample entries); the full 3,000+ domain list is fetched on sync when internet access is available.
- **Browser filtering scope:** URL filtering runs inside Peewee Block's own checker and supported managed browser policies — it does not claim system-wide DNS or private-tab interception across third-party apps.

## Device Owner Provisioning (Optional Uninstall Restriction)
Requires a PC and no accounts signed in on the device:

```bash
adb shell dpm set-device-owner com.peewee.block/.administration.AdminReceiver
```

Unlock with PIN inside the app before using **Device Owner हटाएँ (Safe Release)**.
