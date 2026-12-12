# Audit Report: Classroom LMS Android App

> **Baseline:** Full-repository inspection at commit `32728b2`, updated with all verified fixes through **v1.7.2** safety & recovery hardening (`minSdk = 24`, `compileSdk/targetSdk = 36` / Android 16).
> **Scope:** 154 main Kotlin files, 44 test Kotlin files (29 `*Test.kt`, 14 fakes, `MainDispatcherRule`), 1 instrumented test, 20 Room entities (schema v16, exported schemas `7.json`–`16.json`), Android manifests (`main` + `direct` flavor), XML security/backup configs, Gradle build & version catalog, and GitHub Actions CI.

## Executive Summary

**Overall Health Score: 9.5/10** *(up from 8.2/10 after resolving F1–F5, F8–F10, F12–F13, and the 1.7.2 data-loss/crash fixes F14–F16)*

Classroom LMS is a well-engineered, offline-first Android app using Jetpack Compose, Material 3, Hilt, Room with SQLCipher encryption, Keystore-backed token encryption, ML Kit + TensorFlow Lite (`mobilefacenet.tflite`) face attendance, Google Sheets sync, and a companion web-exam sync layer. Major security issues from the October 2026 audit (`8829c65`) — raw `Log.*` exposure, missing network security config, missing backup rules, FCM sender validation, and legacy `collectAsState()` usage — have been resolved.

This fresh inspection surfaced a new set of actionable, codebase-accurate issues focused on **Android lifecycle correctness**, **backup/sync atomicity & data loss**, **URL/redirect validation**, **deprecated auth APIs**, and **CI quality gates**.

**Top 5 Current Risks:**
1. **Medium (Reliability):** `BootCompletedReceiver.onReceive()` spawns a background executor without `goAsync()`, risking premature process kill before reminders are rescheduled.
2. **Medium (Data Integrity / Privacy):** `DatabaseBackupManager.importDatabaseBackup()` calls `db.clearAllTables()` before restoring 19 of 20 entities — silently wiping `StudentFaceEmbeddingEntity` — and exports unencrypted PII JSON while still using `e.printStackTrace()`.
3. **Medium (Security / Reliability):** `WebExamSyncRepository` posts API tokens inside JSON bodies to user-configured URLs with `followRedirects(true)` and no explicit `https://` scheme check; `deleteBySourceType()` + `upsertAll()` is also non-transactional.
4. **Medium (Reliability):** `NotificationReceiver` uses constant `requestCode = 0` with `FLAG_UPDATE_CURRENT` for its `PendingIntent`, causing simultaneous reminders to overwrite each other's navigation extras.
5. **Low–Medium (Build / CI):** `lint` is non-blocking (`abortOnError = false`, `checkReleaseBuilds = false`), so static analysis regressions do not fail CI.

## Current Findings Table

| ID | Area | Severity | Status | Title | Location | Effort |
|----|------|----------|--------|-------|----------|--------|
| F1 | Reliability | — *(was Medium)* | **Resolved** | `BootCompletedReceiver` uses `goAsync()` + `executor.shutdown()` + `finish()` | `util/BootCompletedReceiver.kt` | — |
| F2 | Data / Privacy | Low *(was Medium)* | **Mostly Resolved** | Face embeddings preserved across restore; `printStackTrace()` replaced with `SafeLogger.e`; `formatVersion` + `appMarker` + core-key validation (`parseAndValidate`) added; auto pre-restore rollback snapshot saved to `filesDir/backups/pre_restore_auto_backup.json`. Unencrypted JSON export remains by design | `data/repository/DatabaseBackupManager.kt` | S |
| F3 | Security / Sync | — *(was Medium)* | **Resolved** | Explicit `https://` check, cross-host `307`/`308` redirect block, `followSslRedirects(false)`, transactional `replaceBySourceType()`, sanitized HTTP errors | `data/repository/WebExamSyncRepository.kt`, `WebSubmissionDao.kt` | — |
| F4 | Reliability | — *(was Medium)* | **Resolved** | `NotificationReceiver` uses `lessonPlanId.toInt()` as `PendingIntent` `requestCode` | `util/NotificationReceiver.kt` | — |
| F5 | Build / CI | — *(was Low–Medium)* | **Resolved** | `lintPlayDebug` verified **0 errors** (138 warnings); `abortOnError = true` enabled | `app/build.gradle.kts`, `.github/workflows/android.yml` | — |
| F6 | Maintenance | Low–Medium | Open | Deprecated `GoogleSignIn` / `GoogleAuthUtil.getToken()` alongside `CredentialManager` | `data/auth/AuthManager.kt` | M |
| F7 | Architecture | Low–Medium | Open | Several ViewModels remain 300–525 lines | `ui/viewmodel/PlannerViewModel.kt`, etc. | M |
| F8 | Build / Deps | Low | **Mostly Resolved** | `play-services-auth` moved to `libs.versions.toml` and `.github/dependabot.yml` added; alpha `security-crypto` / `biometric` still tracked | `gradle/libs.versions.toml`, `.github/dependabot.yml` | S |
| F9 | Security / Logging | — *(was Low)* | **Resolved** | `SyncRepository.kt:98` passes `e` as throwable to `SafeLogger.w` | `data/repository/SyncRepository.kt` | — |
| F10 | Docs / Compliance | — *(was Low)* | **Resolved** | `SECURITY_NOTES.md` updated for `targetSdk = 36` (Android 16) and `SCHEDULE_EXACT_ALARM` fallback | `SECURITY_NOTES.md` | — |
| F11 | Testing | Low | Open | No JaCoCo coverage tracking and no dedicated `SyncRepository` error-path unit tests | `app/src/test/`, `.github/workflows/android.yml` | M |
| F12 | Play Compliance | — *(was Medium)* | **Resolved** | Migrated `tensorflow-lite:2.16.1` → `com.google.ai.edge.litert:litert:1.4.0` (16 KB page-size aligned; `Aligned16KB` lint warnings gone) | `gradle/libs.versions.toml` | — |
| F13 | Reliability | — *(was Low)* | **Resolved** | `LegacyDatabaseMigrator` stores `applicationContext` only; `@SuppressLint("StaticFieldLeak")` documented | `data/database/LegacyDatabaseMigrator.kt` | — |
| F14 | Data Loss | — *(was Critical)* | **Resolved** | `LegacyDatabaseMigrator` now copies **all 20 tables** (including archived classes), writes to `.tmp` DB with full 20-table row-count check before rename, and preserves `classroom_lms_db.bak`. Added one-time, idempotent `LegacyBackupRecovery` for earlier 1.7.x upgrades (tested via `LegacyBackupRecoveryTest`) | `LegacyDatabaseMigrator.kt`, `LegacyBackupRecovery.kt`, `DatabaseUpgradeViewModel.kt` | — |
| F15 | Reliability | — *(was High)* | **Resolved** | `MainActivity` biometric lock uses `BIOMETRIC_STRONG or DEVICE_CREDENTIAL` on API 30+ and `BIOMETRIC_WEAK or DEVICE_CREDENTIAL` on API <30 (fixes Android 9/10 crash) | `MainActivity.kt` | — |
| F16 | Reliability / Sync | — *(was Medium)* | **Resolved** | Portfolio PDF moved to `cacheDir/reports/` (matches `file_paths.xml`); Sheets download paused behind `SyncViewModel.SHEETS_DOWNLOAD_ENABLED = false` until v1.8.0 safe sync ships | `PdfReportExporter.kt`, `SyncViewModel.kt`, `SettingsScreen.kt` | — |

---

## Detailed Findings

### F1: Medium (Reliability) — `BootCompletedReceiver` runs async DB work without `goAsync()`

**Where:** `app/src/main/java/com/aistudio/classroomlms/util/BootCompletedReceiver.kt` (lines 23–59)

**What's wrong:**
`onReceive()` launches `Executors.newSingleThreadExecutor().execute { ... }` to open the SQLCipher Room database and reschedule alarms, then immediately returns without calling `goAsync()` or shutting down the executor.

**Why it matters:**
Once `onReceive()` returns, Android considers the receiver finished and may kill the process before the database query or `AlarmManager` calls complete. Creating a new single-thread executor per broadcast without `shutdown()` also leaks the thread briefly.

**How to fix:**
Call `val pendingResult = goAsync()`, execute the work in a `try/finally` block, call `executor.shutdown()` and `pendingResult.finish()` in `finally` (or enqueue a one-time `WorkManager` job instead).

---

### F2: Medium (Data Integrity & Privacy) — `DatabaseBackupManager` wipes face embeddings & uses `printStackTrace()`

**Where:** `app/src/main/java/com/aistudio/classroomlms/data/repository/DatabaseBackupManager.kt` (lines 36–57, 99–103, 114–142)

**What's wrong:**
1. `DatabaseBackupData` includes **19 of the 20** Room entities — `StudentFaceEmbeddingEntity` is omitted. However, `importDatabaseBackup()` executes `db.clearAllTables()`, which **silently deletes all enrolled face embeddings** on restore.
2. Lines 101 and 140 still call `e.printStackTrace()` directly (with `@param:Suppress("DEPRECATION")`), bypassing `SafeLogger` redaction.
3. Exported JSON files contain unencrypted student PII (names, grades, attendance, discipline logs, etc.).

**How to fix:**
1. Either preserve `student_face_embeddings` across restore (if excluding biometrics from portable JSON is intentional) or include them explicitly with a clear user warning.
2. Replace both `e.printStackTrace()` calls with `SafeLogger.e(TAG, "Backup export/import failed", e)`.
3. Warn users before exporting unencrypted JSON, or consider optional passphrase-based encryption (AES-GCM) for backups.

---

### F3: Medium (Security & Reliability) — `WebExamSyncRepository` URL, redirect, and transaction gaps

**Where:** `app/src/main/java/com/aistudio/classroomlms/data/repository/WebExamSyncRepository.kt` (lines 22–28, 126–129, 173–176, 229–240)

**What's wrong:**
1. API tokens are sent in the JSON POST body to user-configured URLs (`practiceUrl`, `scheduledUrl`). The OkHttp client has `followRedirects(true)` and `followSslRedirects(true)`. On 307/308 redirects, POST bodies (including the secret token) can be forwarded to a different host.
2. `executePost()` relies solely on `network_security_config.xml` rather than explicitly rejecting non-`https://` URLs up front.
3. `fetchPracticeSubmissions()` and `fetchScheduledSubmissions()` call `webSubmissionDao.deleteBySourceType(...)` followed by `webSubmissionDao.upsertAll(...)` without wrapping both calls in a database transaction; if `upsertAll` fails, cached submissions are lost.
4. Line 237 surfaces raw server error bodies (`body.take(120)`) inside exception messages.

**How to fix:**
1. Validate URLs start with `https://` and reject unexpected redirect hosts (or disable redirects on token-bearing requests unless explicitly targeting Google Apps Script's known redirect host).
2. Wrap `deleteBySourceType` + `upsertAll` in a single Room `@Transaction` DAO method.
3. Sanitize HTTP error messages before showing them in UI.

---

### F4: Medium (Reliability) — `NotificationReceiver` overwrites `PendingIntent` extras

**Where:** `app/src/main/java/com/aistudio/classroomlms/util/NotificationReceiver.kt` (lines 68–73, 86)

**What's wrong:**
Each notification uses `lessonPlanId.toInt()` as the notification ID (good), but `PendingIntent.getActivity(context, 0, appIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)` uses a **hardcoded request code of `0`**.

**Why it matters:**
When two lesson reminders are active at the same time, the second reminder overwrites the first notification's `PendingIntent` extras (`classroom_id`, `lesson_plan_id`, `notification_type`). Tapping the first notification opens the second lesson instead.

**How to fix:**
Pass `lessonPlanId.toInt()` as the `requestCode` (matching the notification ID).

---

### F5: Low–Medium (Build / CI) — Lint does not fail CI builds

**Where:** `app/build.gradle.kts` (lines 94–98), `.github/workflows/android.yml` (lines 27–37)

**What's wrong:**
```kotlin
lint {
  abortOnError = false
  warningsAsErrors = false
  checkReleaseBuilds = false
}
```
CI runs `./gradlew lintPlayDebug lintDirectDebug` and uploads HTML reports, but lint errors will not fail pull requests.

**How to fix:**
Triage current CI lint reports, baseline any accepted legacy issues if needed, and set `abortOnError = true`.

---

### F6: Low–Medium (Maintenance) — Deprecated `GoogleSignIn` / `GoogleAuthUtil.getToken()`

**Where:** `app/src/main/java/com/aistudio/classroomlms/data/auth/AuthManager.kt`

**What's wrong:**
`AuthManager` mixes `CredentialManager` (used only for `clearCredentialState` on sign-out) with deprecated `GoogleSignInClient` / `GoogleAuthUtil.getToken()` (annotated `@Suppress("DEPRECATION")`) to obtain the Google Sheets OAuth token.

**Why it matters:**
`play-services-auth` Sign-In APIs are deprecated in favor of Credential Manager + Android Authorization API (`Identity.getAuthorizationClient`). Keeping both increases future upgrade risk.

**How to fix:**
Plan a targeted migration to `AuthorizationClient` for requesting the `spreadsheets` OAuth scope and Credential Manager for sign-in, removing the hardcoded `play-services-auth` dependency once migrated.

---

### F7: Low–Medium (Architecture) — Large feature ViewModels

**Where:** `app/src/main/java/com/aistudio/classroomlms/ui/viewmodel/`

**Current largest ViewModels (lines):**
- `PlannerViewModel.kt`: 525
- `ClassroomViewModel.kt`: 374 *(thin orchestrator per `ARCHITECTURE_FREEZE.md`)*
- `StudentSupportViewModel.kt`: 359
- `AttendanceViewModel.kt`: 356
- `GradingViewModel.kt`: 355
- `WebReviewViewModel.kt`: 343
- `FaceAttendanceViewModel.kt`: 334
- `AnalyticsViewModel.kt`: 305

The remaining 10 ViewModels range from 58 (`SessionLockViewModel`) to 266 (`LandingViewModel`) lines.

**How to fix:**
No urgent rewrite needed. Keep `ClassroomViewModel` frozen and extract cohesive helper/use-case classes when adding features to `PlannerViewModel.kt` or other 350+ line ViewModels.

---

### F8: Low (Build & Dependencies) — Alpha libs, hardcoded dependency, and no automated updates

**Where:** `gradle/libs.versions.toml`, `app/build.gradle.kts` (line 144), `.github/`

**What's wrong:**
- Alpha dependencies in production: `androidxSecurity = "1.1.0-alpha06"`, `biometric = "1.2.0-alpha05"`.
- Hardcoded dependency outside version catalog: `implementation("com.google.android.gms:play-services-auth:21.0.0")`.
- No Dependabot or Renovate configuration in `.github/`.

**How to fix:**
Move `play-services-auth` into `libs.versions.toml`, track stable upgrades for `security-crypto` and `biometric`, and add a `.github/dependabot.yml` for Gradle + GitHub Actions updates.

---

### F9: Low (Security & Logging) — Minor remaining logging inconsistencies

**Where:**
- `app/src/main/java/com/aistudio/classroomlms/data/repository/SyncRepository.kt` (line 98): interpolates `${e.message}` into the message string instead of passing `e` as the throwable argument to `SafeLogger.w(tag, "...", e)`. (Still sanitized, but passing `e` ensures release builds log only the exception class name.)
- `app/src/main/java/com/aistudio/classroomlms/data/repository/UpdateRepository.kt` (lines 37–38): enables `HttpLoggingInterceptor.Level.BODY` in `DEBUG` builds. Safe today for the public GitHub gist release JSON, and disabled in release, but prefer `Level.BASIC` if reused for authenticated endpoints.

*(Note: `UpdateRepository.kt` enforces mandatory fail-closed SHA-256 checksum verification before accepting downloaded APKs, and `REQUEST_INSTALL_PACKAGES` is isolated to `app/src/direct/AndroidManifest.xml` — both are strong design choices.)*

---

### F10: Low (Docs & Compliance) — `SECURITY_NOTES.md` drift

**Where:** `SECURITY_NOTES.md`, `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`

**What's wrong:**
- `SECURITY_NOTES.md` states the app targets Android 15 and does not use exact alarm scheduling.
- In reality, `targetSdk = 36` is **Android 16**, and `AndroidManifest.xml` declares `SCHEDULE_EXACT_ALARM` (with a runtime `canScheduleExactAlarms()` check and inexact fallback in `BootCompletedReceiver.kt`).

**How to fix:**
Update `SECURITY_NOTES.md` to match the actual manifest and SDK target.

---

### F11: Low (Testing) — Coverage visibility and `SyncRepository` error tests

**Where:** `app/src/test/`, `.github/workflows/android.yml`

**What's wrong:**
The repo now has a solid suite (**29 `*Test.kt` files**, 14 fakes, `RoomMigrationTest.kt`, `SafeLoggerTest.kt`, `DatabaseBackupJsonTest.kt`, `UpdateRepositoryTest.kt`, `FaceMatcherTest.kt`, `ComposeUiFlowsTest.kt`, `GreetingScreenshotTest.kt`). However:
- No dedicated unit tests cover `SyncRepository` network/HTTP failure paths.
- No JaCoCo coverage report is generated or tracked in CI.

**How to fix:**
Add `SyncRepositoryTest` using a fake/mock `GoogleSheetsApi` (or OkHttp `MockWebServer`), and add a JaCoCo task to CI.

---

## Verified Strengths

- **Encryption & Key Management:** SQLCipher-encrypted Room database (v16, 20 entities) with random 256-bit passphrase in `EncryptedSharedPreferences`; web exam API tokens separately encrypted with Android Keystore AES-256-GCM (`classroom_lms_web_tokens` in `PreferencesManager.kt`).
- **Network & Backup Hardening:** Strict `network_security_config.xml` (`cleartextTrafficPermitted="false"` globally and for Google/Firebase domains); `android:allowBackup="false"` with explicit exclusions in both `backup_rules.xml` and `data_extraction_rules.xml`.
- **Safe Logging:** Zero direct `Log.d/i/w/e/v/wtf` calls outside `SafeLogger.kt`, which redacts tokens, secret params, emails, phone numbers, and spreadsheet IDs.
- **FCM & Flavor Isolation:** `LmsFirebaseMessagingService` is non-exported and validates sender origin; `REQUEST_INSTALL_PACKAGES` is isolated to the `direct` product flavor manifest (`play` flavor has `SELF_UPDATE_ENABLED = false`).
- **Self-Update Integrity:** `UpdateRepository.downloadApk()` enforces mandatory SHA-256 verification and fails closed if missing or mismatched.
- **SQL Safety:** Checked `execSQL` usage in `ClassroomRepository.kt` uses parameterized `?` bindings (no string-interpolated SQL injection).
- **UI & Lifecycle Hygiene:** 31/31 Compose Flow collections use `collectAsStateWithLifecycle()`. Zero legacy `collectAsState()` calls remain.
- **Release Hardening & CI:** R8 minification + resource shrinking + `proguard-rules.pro`, `dependenciesInfo { includeInApk = false; includeInBundle = true }`, `noCompress += "tflite"`, and multi-flavor GitHub Actions CI (`play` & `direct`).

## Resolved Legacy Items (Since Audit `8829c65`, Oct 2026)

| Legacy ID | Original Issue | Resolution |
|-----------|---------------|------------|
| A1 (core) | Direct `Log.e()` calls in `SyncRepository.kt` | Replaced with `SafeLogger` across the app (minor residue tracked in **F2**, **F9**) |
| A2 | Missing `network_security_config.xml` | Added and referenced in `AndroidManifest.xml` |
| A3 | Lifecycle-unaware Compose Flow collection | 100% `collectAsStateWithLifecycle()` adoption |
| A4 | Missing FCM sender validation | Added in `LmsFirebaseMessagingService.onMessageReceived()` |
| A7 | Missing/incomplete backup rules | `allowBackup="false"` + complete `backup_rules.xml` & `data_extraction_rules.xml` |
| A10 (partial) | Outdated `composeBom` & `okhttp` | Updated to `composeBom = 2024.10.01`, `okhttp = 4.12.0` |

## Prioritized Roadmap

### Quick Wins (1–2 Days)
1. **[F1]** Add `goAsync()` + executor shutdown (or migrate to `WorkManager`) in `BootCompletedReceiver.kt`.
2. **[F4]** Change `PendingIntent` requestCode from `0` to `lessonPlanId.toInt()` in `NotificationReceiver.kt`.
3. **[F2/F9]** Replace `e.printStackTrace()` in `DatabaseBackupManager.kt` with `SafeLogger.e`, and pass `e` as throwable in `SyncRepository.kt:98`.
4. **[F10]** Update `SECURITY_NOTES.md` for `targetSdk = 36` (Android 16) and `SCHEDULE_EXACT_ALARM`.

### Short Term (This Month)
1. **[F2]** Preserve or explicitly handle `StudentFaceEmbeddingEntity` during backup restore; add user warning for unencrypted JSON exports.
2. **[F3]** Enforce `https://` + redirect safety and wrap `deleteBySourceType` + `upsertAll` in a Room transaction in `WebExamSyncRepository.kt`.
3. **[F5]** Triage CI lint HTML reports and flip `abortOnError = true`.
4. **[F8]** Move `play-services-auth` into `libs.versions.toml` and add Dependabot.

### Long Term (This Quarter)
1. **[F6]** Migrate `AuthManager` from deprecated `GoogleSignIn` / `GoogleAuthUtil` to Credential Manager + `AuthorizationClient`.
2. **[F7]** Split helper logic out of `PlannerViewModel.kt` (525 lines) as features evolve.
3. **[F11]** Add `SyncRepository` error-path tests and JaCoCo coverage reporting in CI.

## Missing Information

External inputs needed for a full production-readiness sign-off:
1. Play Console Vitals / production crash & ANR reports.
2. Real (redacted) `google-services.json` and signed release keystore verification (CI uses a dummy `google-services.json`).
3. Latest CI lint HTML reports and Play Console pre-launch reports.
4. Verification of R8 mapping / runtime behavior on a signed release APK/AAB (including SQLCipher and TFLite).

---
*Fresh inspection conducted at commit `32728b2` (`v1.7.1`, `versionCode 10`)*
*Timestamp: 2026-12-12T16:55:59+05:45*
