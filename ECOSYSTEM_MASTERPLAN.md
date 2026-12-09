# هداية (Hidayat) — Ecosystem Expansion Architecture & Operations Guide

> **Application ID:** `com.aistudio.hidayat.xmrtal`  
> **Runtime:** Android (Kotlin, Jetpack Compose Material 3, Room 2.7.0, DataStore 1.1.7, Media3 ExoPlayer 1.5.0, Retrofit 2.12 + Moshi 1.15.2)

---

## 1. Modular Architecture Overview

| Layer | Package | Responsibilities |
| :--- | :--- | :--- |
| **UI & Sanctuary Theme** | `com.example.ui.*` | Sanctuary Editorial Compose screens, Modal Search Hub (`UnifiedSearchSheet`), Khatma Goal Planner (`KhatmaPlannerSheet`), Settings SAF Backup & Circuit Diagnostics. |
| **State & ViewModels** | `com.example.viewmodel.*` | `DashboardViewModel`, `AdhanViewModel`, `QuranViewModel`, `LibraryViewModel`, `AzkarViewModel`, `RadioViewModel`, `SettingsViewModel`. |
| **Domain Engines** | `com.example.domain.*` | Pure Kotlin calculators & policies: `PrayerCalculator`, `MuallimPageLayoutMapper`, `UnifiedSearchEngine`, `KhatmaPlannerEngine`, `NetworkResilienceRegistry`, `HidayatBackupCodec`, `HidayatDeepLinkParser`. |
| **Persistence & Sync** | `com.example.data.*` | Room (`AppDatabase`, `HidayatDao`, `Entities`), Jetpack `DataStore` (`HidayatPreferences`), and Pre-seeded Offline Datasets (`QuranSeedData`, `AzkarSeedData`, `IslamicLibraryCatalog`). |
| **Remote Gateways** | `com.example.data.remote.*` | Retrofit + OkHttp + Moshi clients protected by `NetworkResilienceRegistry` circuit breakers. |
| **Background Services** | `com.example.service.*` | `AdhanAudioService`, `AdhanAlarmScheduler`, `AdhanOverlayActivity`, `PrayerTimesWidgetProvider`. |

---

## 2. Verified Keyless External APIs & Licenses

| Service | Endpoint Base | Auth / Key | Purpose in Hidayat | Operational Policy / License Note |
| :--- | :--- | :--- | :--- | :--- |
| **AlQuran Cloud** | `https://api.alquran.cloud/v1` | None | Surah & Ayah Arabic text, Arabic Tafsir (`ar.muyassar`), Per-Ayah Audio URLs | Free public REST endpoints; cached into Room `QuranAyah` after first fetch. |
| **Quran.com API v4** | `https://api.quran.com/api/v4` | None (for public v4 endpoints) | Line-by-line & word-by-word Mushaf geometry (`words=true`), ayah recitation segments | Higher-volume platform scopes or official Quran Foundation Server SDK require OAuth2 client credentials. |
| **AlAdhan API** | `https://api.aladhan.com/v1` | None | Remote prayer timing cross-check alongside offline astronomical `PrayerCalculator` | Local astronomical calculator ensures immediate offline scheduling. |
| **MP3Quran API v3** | `https://www.mp3quran.net/api/v3` | None | Live Arabic Quran radio streams (`?language=ar`) | Streamed dynamically via Media3 ExoPlayer (`MediaItem`). |
| **Hadith API (jsDelivr CDN)** | `https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1` | None | Indexed Hadith collections & sections (`LibrarySourceType.HADITH_*`) | Repository scripts licensed under **The Unlicense**; verify upstream Hadith translation attribution before commercial redistribution. |
| **Tafsir API (jsDelivr CDN)** | `https://cdn.jsdelivr.net/gh/spa5k/tafsir_api@main` | None | Full 114-Surah Classical Tafsirs (`LibrarySourceType.TAFSIR_API`) | Framework licensed under **MIT**; scholarly Arabic tafsir books remain subject to publisher/edition terms. |
| **Internet Archive** | `https://archive.org` | None | Verified single-artist Muezzin audio, Al-Shaarawy post-Adhan Dua, Fiqh/Hadith PDFs | Audio & PDF volumes downloaded on demand to app storage. |

---

## 3. Schema-Versioned Backup & Restore (`HidayatBackupCodec`)

Exports user configuration and spiritual progress using Android's zero-permission **Storage Access Framework (`CreateDocument` / `OpenDocument`)** in `SettingsScreen`.

- **Format:** UTF-8 JSON (`application/json`)
- **Envelope Validation:**
  - `app`: Must equal `"Hidayat"`
  - `schemaVersion`: Currently `1` (`HidayatBackupPayload.CURRENT_SCHEMA_VERSION`)
- **Stored Domains:**
  - `location`: city, coordinates, timezone, calculation method, Asr madhab
  - `adhan`: primary muezzin, per-prayer muezzins, alert modes, minute offsets, pre-Adhan/Iqama timings, volume, silent-mode & Shaarawy dua toggles
  - `quran`: reciter, last Mushaf page (`1..604`), night parchment toggle, Mushaf edition, bookmark pages, active Khatma plan (`15/30/60/90` days), streak days
  - `library`: bookmarked book IDs, last opened book, reader font size
  - `appearanceAndTasbih`: Sanctuary theme mode, Tasbih total & target
- **Safety:** All numeric ranges are defensively clamped upon decode; malformed or foreign JSON fails cleanly via `Result.failure`.

---

## 4. Deep Links (`hidayat://`)

Registered on `MainActivity` with `HidayatDeepLinkParser`:

- `hidayat://home`
- `hidayat://adhan`
- `hidayat://azkar`
- `hidayat://qibla`
- `hidayat://radio`
- `hidayat://search` — Opens Sanctuary Unified Search Hub
- `hidayat://khatma` — Opens Interactive Khatma & Habit Sheet
- `hidayat://open/mushaf?page=255&surah=2` — Opens Mushaf page directly (`1..604`)
- `hidayat://open/muallim?page=1` — Opens Mushaf in Muallim mode
- `hidayat://open/library?book=tafsir_ibn_kathir` — Opens specific book reader

---

## 5. Network Circuit Breaker (`NetworkResilienceRegistry`)

Every Retrofit client in `IslamicNetworkClient` passes through `resilienceInterceptor`:
1. **States:** `HEALTHY` -> `DEGRADED` (1–2 failures) -> `OPEN_OFFLINE_FALLBACK` (after 3 consecutive failures/5xx/429).
2. **Cooldown:** `60,000 ms` automatic half-open recovery window; also manually resettable in **Settings -> صحة المصادر والكاش**.
3. **Offline First:** Room cached ayahs, offline library books, and astronomical `PrayerCalculator` continue working cleanly while circuits are open.

---

## 6. Verification & Offline Test Environment Note

Run pure JVM unit tests via:
```bash
gradle :app:testDebugUnitTest --tests com.example.ExampleUnitTest --tests com.example.EcosystemExpansionTest
```
> **Note:** Running unfiltered `gradle :app:testDebugUnitTest` executes `ExampleRobolectricTest`, which attempts a Maven download of Robolectric's `android-all` runtime JAR and fails in strictly offline build containers. Use the targeted `--tests` filter in offline CI environments.

---

## 7. Competitor Intelligence Matrix (2025–2026 Market Audit)

| Competitor | Core Strength | Verified User Pain Points | Hidayat Strategic Differentiation |
| :--- | :--- | :--- | :--- |
| **Tarteel AI** | Real-time AI Hifz voice mistake detection | Subscription paywall (~$9.99–$19.99/mo), dialect/noise false positives, thin Tafsir depth | 100% ad-free & free Al-Muallim word-level timing + offline Tafsirs & instant bookmarking |
| **Quran.com** | Authoritative open-source mushaf & 80+ translations | Zero prayer schedule alerts, no active Khatma habit coaching or Adhan audio | Unified Sanctuary combining Madani Mushaf + offline astronomical Adhan + Khatma streaks |
| **Muslim Pro** | Broad all-in-one feature catalog | Heavy ad load, paywalled offline audio, bloated UI, historical location-privacy skepticism | On-device astronomical timing (`PrayerCalculator`), manual SAF export, zero intrusive ad SDKs |
| **Athan (IslamicFinder)** | Established prayer brand & calendar | Delayed Adhan alarms under battery optimization, rising ad clutter | Exact alarm scheduler (`AdhanAlarmScheduler`), per-prayer muezzins, immediate post-Adhan Shaarawy Dua |

---

## 8. Technology Radar

| Quadrant / Tool | Ring | Verified Basis | Rationale in Hidayat |
| :--- | :--- | :--- | :--- |
| **Kotlin + Compose M3 + Room 2.7.0 + Media3 1.5.0** | `ADOPT` | In `libs.versions.toml` & production build | Stable offline-first core with adaptive compact/tablet layouts |
| **Shared `IslamicNetworkClient.sharedOkHttp` + `NetworkResilienceRegistry`** | `ADOPT` | Implemented across Retrofit, Tafsir/Hadith CDNs, and Archive.org PDFs | Centralized `HEALTHY -> DEGRADED -> OPEN_OFFLINE_FALLBACK` circuit breaker & latency tracking |
| **AlQuran Cloud Search + Quran.com v4 Word Timing** | `ADOPT` | Keyless endpoints verified (`api.alquran.cloud/v1/search`, `api.quran.com/api/v4`) | Powers live 6,236-ayah cloud fallback search + word-level Muallim highlight mapping |
| **Jetpack Glance (`androidx.glance:glance-appwidget:1.2.0`)** | `TRIAL` | Latest stable `1.2.0` (Aug 26, 2026) via official Android docs | Next-step upgrade path from `RemoteViews` once Gradle dependency additions are prioritized |
| **SQLite / Room `FTS4` (`@Fts4`)** | `TRIAL` | Verified in Android Room KB (`match` tokenizer queries) | Sub-millisecond full-text Quran/Library query indexing once full 6,236-ayah offline pack is downloaded |
| **Quran Foundation OAuth2 Server API** | `ASSESS` | Verified (`QF_CLIENT_ID` / `QF_CLIENT_SECRET` required) | Deferred until multi-device user sync or higher rate limits are explicitly approved |
| **Client-side Plain HTTP Logging / Anonymous Firebase Auth / Fake Seed Fallback** | `HOLD` | Hardened & audited in release/security sweep | OkHttp logs gated to `BuildConfig.DEBUG`; non-PDF CDN error bodies rejected via `%PDF-` magic-byte verification |

---

## 9. Hardening & Architecture Decision Log

1. **Unified Resilience & Stream Safety:** Consolidated isolated OkHttp clients in `IslamicLibraryRepository` onto `IslamicNetworkClient.sharedOkHttp` with URL host/path classification (`classifyServiceId`) and strict `%PDF-` header validation (`isValidPdfHeader`) before committing `.part` downloads.
2. **Release Log Redaction:** Gated `HttpLoggingInterceptor` behind `BuildConfig.DEBUG` (`BASIC` in debug, `NONE` in release) to avoid request/response metadata leakage.
3. **Hybrid Instant + Cloud Quran Search:** `UnifiedSearchEngine` resolves 0ms offline Surahs, curated landmarks (`آية الكرسي` p.42, `آية النور` p.354, etc.), quick tools, and Azkar category deep-navigation, seamlessly merging debounced `AlQuranApi.searchQuranText` hits when local cache < 6,236 ayahs.
4. **Offline 604-Page Pack Exposure & Reactive Efficiency:** Wired existing `HidayatRepository.downloadFullQuran()` into `SettingsViewModel`/`SettingsScreen`, collapsed 5 duplicate Khatma DataStore collectors in `DashboardViewModel` into one `combine`, and synced `HidayatWidgets` with live Khatma quota + `hidayat://open/mushaf?page=...`.

---

## 10. Next-Phase Roadmap (Deferred Beyond Current Implementation)

1. **Glance Prayer & Khatma Home Widgets:** Migrate `HidayatWidgets` (`RemoteViews`) to Jetpack Glance `1.2.0` once uncached artifact adoption is scheduled.
2. **Room `@Fts4` Virtual Table Migration:** Index normalized Arabic ayah & tafsir columns via `@Fts4` after offline pack ingestion.
3. **Quran Foundation OAuth2 Tier (Optional Keyed Expansion):** Support `QF_CLIENT_ID` / `QF_CLIENT_SECRET` via AI Studio Secrets when approved.
4. **Audio Offline Bundle Manager:** Batch-download Surah ranges (e.g., Juz Amma / Juz Tabarak) with storage quota management.
5. **Wear OS Companion Tile:** Minimalist next-prayer & Tasbih Wear OS tile synced via Wearable Data Layer.
