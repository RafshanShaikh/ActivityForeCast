# ActivityForeCast

## a. Project Overview

**ActivityForeCast** is a native Android application built with Jetpack Compose that lets users search for any city worldwide and view a ranked list of four travel activities over the next **7 days**, powered by live weather forecast data from the **Open-Meteo** APIs.

The four ranked activities are:
- **Skiing**
- **Surfing**
- **Outdoor Sightseeing**
- **Indoor Sightseeing**

Key user-facing features:
- **Custom brand logo & launch splash screen** (`SplashActivity` + Android 12+ `core-splashscreen`) displaying the ActivityForeCast emblem for the standard 1.5s launch interval before routing cleanly to `MainActivity`.
- **Debounced city search** powered by Open-Meteo's Geocoding API with location subtitle and elevation display.
- **7-day overall activity ranking** plus an interactive **day-by-day selector strip** to inspect daily weather metrics and tailored rankings for each individual day.
- **Offline cache (Room)** storing recently viewed cities and 7-day forecast snapshots so users can inspect saved cities even without internet access.
- **Pull-to-refresh** (Material 3 `PullToRefreshBox`) that forces a live network refresh while keeping visible rankings intact.
- **Polished Light & Dark Mode** with custom Material 3 color schemes, edge-to-edge system bar contrast syncing, and an in-app persisted theme toggle (`System` / `Light` / `Dark`).

---

## b. Platform and Tooling Choices

| Area | Choice | Rationale |
|---|---|---|
| **Language & Build** | Kotlin `2.2.10`, AGP `9.5.3`, Gradle Version Catalog (`libs.versions.toml`), KSP `2.3.15` | Modern Android toolchain with fast KSP code generation and centralized dependency management. |
| **SDK Targets** | `minSdk 24`, `compileSdk 37`, `targetSdk 37` (+ Core Library Desugaring for `java.time`) | Broad Android device coverage while keeping clean `java.time.LocalDate` formatting. |
| **UI Toolkit** | Jetpack Compose + Material 3 (`compose-bom:2026.02.01`) + Material Icons Extended | Declarative UI, seamless Light/Dark theming, built-in `PullToRefreshBox`, and reusable stateless components. |
| **DI** | Dagger Hilt (`2.61`) | Compile-time verified DI graph with first-class `@HiltViewModel` and Compose integration. |
| **Networking** | Retrofit `3.0.0` + OkHttp `4.12.0` + `kotlinx.serialization` `1.9.0` | Declarative, easily mockable API interfaces, compile-time JSON serialization without reflection overhead, and configurable timeouts/logging. |
| **Async & State** | Kotlin Coroutines & Flow (`StateFlow`, `debounce`, `collectLatest`) | Structured concurrency, automatic cancellation of stale search requests, and lifecycle-aware Compose state collection. |
| **Offline Persistence** | Room `2.8.5` + `SharedPreferences` (theme mode) | Reliable local SQLite cache for recent cities and 7-day forecast snapshots; lightweight preference storage for theme mode. |
| **Unit Testing** | JUnit 4, Mockito (`mockito-core`, `mockito-kotlin`), `kotlinx-coroutines-test` | Fast, deterministic JVM unit tests across scoring, repository caching, use cases, and ViewModel states. |

---

## c. Architecture and Technical Decisions

The app follows **MVVM + Clean Architecture** with unidirectional data flow (**Presentation → Domain ← Data**):

```text
app/src/main/java/com/example/activityforecast/
├── ActivityForecastApp.kt        # @HiltAndroidApp entry point
├── MainActivity.kt               # Edge-to-edge host + theme sync
├── di/                           # Hilt modules (Network, Database, Repository, Dispatchers)
├── domain/
│   ├── model/                    # Pure Kotlin models (City, DailyWeather, ForecastRecommendation, AppError, AppResult)
│   ├── repository/               # ActivityForecastRepository interface (no Android/Retrofit/Room imports)
│   ├── scoring/                  # ActivityScorer deterministic ranking engine
│   └── usecase/                  # SearchCitiesUseCase, GetActivityForecastUseCase, GetRecentCitiesUseCase
├── data/
│   ├── remote/api & dto/         # Open-Meteo Retrofit interfaces and @Serializable DTOs
│   ├── local/dao & entity/       # Room database, CityDao, ForecastDao, ThemePreferences
│   ├── mapper/                   # DTO <-> Entity <-> Domain mappers + centralized ErrorMapper
│   ├── util/                     # Mockable TimeProvider clock abstraction
│   └── repository/               # ActivityForecastRepositoryImpl (network + Room cache + offline fallback)
├── presentation/
│   ├── state/                    # Explicit immutable ActivityForecastUiState & sealed sub-states
│   ├── viewmodel/                # ActivityForecastViewModel (debounced search, refresh, day filter, theme)
│   └── ui/
│       ├── screen/               # Stateless ActivityForecastScreen + Light/Dark Compose Previews
│       └── components/           # Reusable CitySearchBar, DaySelectorStrip, ActivityRankingCard, WeatherSummaryHeader, etc.
└── ui/theme/                     # Polished Light & Dark Material 3 palettes + semantic ExtendedColors
```

### Key Technical Decisions
- **Explicit State Modeling**: `ActivityForecastUiState` uses sealed interfaces (`SearchUiState` and `ForecastContentState`) rather than loose booleans, eliminating impossible UI states (e.g., simultaneously loading and showing a full-screen error).
- **Resilient Pull-to-Refresh**: Refreshing an already loaded city keeps existing rankings visible (`isRefreshing = true`) and reports transient network errors via a non-destructive Snackbar instead of clearing the screen.
- **Injectable Clock & Dispatchers**: Injecting `TimeProvider` and `@IoDispatcher` keeps 30-minute cache TTL checks and coroutine execution 100% deterministic in JVM unit tests.
- **Mockable Boundaries**: Both Open-Meteo APIs, Room DAOs, `ActivityForecastRepository`, and `ThemePreferenceStore` sit behind interfaces so Mockito can test every layer cleanly in isolation.

---

## d. How to Build and Run the App

### Prerequisites
- Android Studio (Narwhal / Otter or newer supporting AGP 9.5+)
- JDK 11+ (bundled with Android Studio)
- Android Emulator or physical device running Android 7.0+ (API 24+)

### Steps
1. Clone or open the `ActivityForeCast` project root in Android Studio.
2. Let Gradle sync finish (no API keys are required—Open-Meteo is free for non-commercial use without authentication).
3. Run via Android Studio (**Run `app`**) or via command line:
   ```bash
   ./gradlew :app:assembleDebug
   ```
   On Windows PowerShell:
   ```powershell
   .\gradlew.bat :app:assembleDebug
   ```
4. Install on a connected device/emulator:
   ```powershell
   .\gradlew.bat :app:installDebug
   ```

---

## e. How to Run Tests & Testing Strategy

Run the complete JVM unit test suite with:
```bash
./gradlew :app:testDebugUnitTest
```
On Windows PowerShell:
```powershell
.\gradlew.bat :app:testDebugUnitTest
```

### Testing Strategy
- **Domain Scoring Tests (`ActivityScorerTest`)**: Pure JVM tests verifying real-world climate scenarios (snowy Alpine winter → Skiing #1; warm breezy coast → Surfing/Outdoor high; sunny mild day → Outdoor Sightseeing #1; thunderstorm → Indoor Sightseeing #1), best-day identification, rank ordering (`1..4`), and `0..100` score bounds.
- **Repository & Offline Cache Tests (`ActivityForecastRepositoryImplTest`)**: Uses Mockito mocks for Retrofit APIs, Room DAOs, and `TimeProvider` to test DTO mapping, fresh cache hits (skipping network), forced pull-to-refresh (bypassing cache & updating Room), offline fallback to cached cities/forecasts on `UnknownHostException` / `SocketTimeoutException`, and typed `AppError` mapping when cache is empty.
- **Use Case Tests (`UseCasesTest`)**: Verifies minimum-length query validation (`< 2` chars skipped) and history persistence + scoring orchestration.
- **ViewModel Tests (`ActivityForecastViewModelTest`)**: Uses `MainDispatcherRule` (`StandardTestDispatcher`) and Mockito to verify 350ms debounced search, city selection, day-vs-overall switching, pull-to-refresh error preservation, retry recovery, and Light/Dark/System theme cycling.

---

## f. API Usage Notes

The app consumes two free, keyless **Open-Meteo** REST endpoints:

1. **Geocoding API**
   - Endpoint: `GET https://geocoding-api.open-meteo.com/v1/search`
   - Query params: `name`, `count=8`, `language=en`, `format=json`
   - Fields consumed: `id`, `name`, `latitude`, `longitude`, `elevation`, `country`, `country_code`, `admin1`, `timezone`.
2. **Forecast API**
   - Endpoint: `GET https://api.open-meteo.com/v1/forecast`
   - Query params: `latitude`, `longitude`, `forecast_days=7`, `timezone=auto`, and `daily`:
     - `weather_code` (WMO weather code)
     - `temperature_2m_max`, `temperature_2m_min` (°C)
     - `precipitation_sum` (mm), `precipitation_probability_max` (%)
     - `snowfall_sum` (cm)
     - `wind_speed_10m_max`, `wind_gusts_10m_max` (km/h)
     - `sunshine_duration` (seconds)
     - `uv_index_max`

### Notes
- Typing in the search bar is debounced by **350 ms** and requires at least **2 characters** to avoid unnecessary API traffic.
- Forecast responses are cached locally in Room with a **30-minute TTL** (bypassed on explicit pull-to-refresh).
- Weather data attribution: [Open-Meteo.com](https://open-meteo.com/).

---

## g. Activity Recommendation Logic

`ActivityScorer` evaluates each of the 7 forecast days independently on a **0–100 scale** for all four activities, then computes the **7-day overall score** as a weighted blend:

```text
overallScore = round(0.65 * averageDailyScore + 0.35 * bestDailyScore)
```

This rewards consistent week-long suitability while ensuring strong multi-day windows (such as a 2-day powder dump or sunny weekend) are not drowned out by average days. Ties break deterministically by activity order.

### Daily Scoring Rules Summary
- **Skiing** (base `10`):
  - Rewards cold highs (`<= 0°C` `+35`, `<= 4°C` `+22`), snowfall (`>= 10 cm` `+35`, `>= 2 cm` `+25`, `> 0 cm` `+15`, or cold alpine base at `>= 800 m` `+12`), and mountain elevation (`>= 1200 m` `+15`, `>= 600 m` `+8`).
  - Penalizes warm highs (`> 12°C` `-25`), rain without snow (`-25`), severe gusts (`>= 65 km/h` `-20`), and thunderstorms (`-30`).
- **Surfing** (base `25`):
  - Rewards low coastal-compatible elevation (`<= 80 m` `+20`), warm temperatures (`18–30°C` `+25`, `13–34°C` `+14`), steady breeze (`12–32 km/h` `+22`, `8–40 km/h` `+12`), and sunshine (`>= 5h` `+8`).
  - Penalizes high inland elevation (`> 400 m` `-35`), frigid air (`< 8°C` `-20`), storms (`-45`), heavy rain (`-15`), and hazardous gales (`> 45 km/h` or gusts `> 60 km/h` `-25`).
- **Outdoor Sightseeing** (base `50`):
  - Rewards comfortable walking highs (`14–27°C` `+25`, `8–32°C` `+12`), sunshine (`>= 7h` `+18`, `>= 4h` `+10`), and dry skies (`+5`).
  - Penalizes rain volume (`>= 15 mm` `-35`, `>= 4 mm` `-22`), high rain probability (`>= 70%` `-10`), thunderstorms (`-35`), strong wind (`>= 40 km/h` `-15`), and temperature extremes.
- **Indoor Sightseeing** (base `54`):
  - Remains viable year-round, boosted strongly during thunderstorms (`+34`), rain-dominant days (`>= 12 mm` `+28`, `>= 3 mm` `+18`—avoiding double-counting snowfall liquid equivalent), heavy snowfall (`>= 15 cm` `+14`, `>= 5 cm` `+8`), extreme cold/heat (`+16`), low sunshine (`+8`), and strong winds (`+8`).
  - Slightly nudged down (`-8`) on pristine dry sunny days so outdoor activities naturally rank #1 when weather is ideal.

Suitability tiers map uniformly: **Ideal** (`78–100`), **Good** (`58–77`), **Fair** (`38–57`), **Poor** (`0–37`).

---

## h. Assumptions Made

1. **Surfing Without Marine Swell Data**: Because the requirements specify Open-Meteo's **Geocoding** and **Forecast** APIs (not the separate Marine Weather API), ocean wave height, swell period, and water temperature are unavailable. The scorer uses **city elevation** as a rough coastal vs. inland proxy and **wind speed + air temperature + storm safety** as atmospheric surfing proxies. A low-elevation inland city (e.g., Berlin) can still score moderately for surfing if warm and breezy; integrating Open-Meteo's Marine API is noted under production enhancements.
2. **Skiing Without Snow Depth / Resort Database**: Open-Meteo's Forecast API provides daily `snowfall_sum`, not ski resort proximity or artificial snowmaking. The scorer assumes sub-zero high-elevation locations (`>= 800 m`) with freezing lows can still maintain skiable base snow even on dry sunny days.
3. **Metric Units**: Temperatures (°C), rainfall (mm), snowfall (cm), wind (km/h), and elevation (m) default to metric units matching Open-Meteo's default output.
4. **Cache Freshness Window**: A 30-minute cache TTL balances responsiveness and bandwidth savings against forecast freshness, while pull-to-refresh always lets users request immediate live data.
5. **Single-Screen Focused Flow**: A streamlined single-screen layout (search + recent chips + 7-day strip + ranked cards) minimizes taps and keeps comparison across days effortless.

---

## i. Trade-Offs and Omissions

- **No Marine API Call**: Kept strictly to the two specified Open-Meteo APIs (Geocoding + Forecast) to avoid extra network latency and failures on inland coordinates.
- **Serialized Daily JSON in Room**: Storing the 7-day list as JSON inside `CachedForecastEntity` keeps schema migrations simple and atomic per city, trading away SQL-level queries on individual daily rows (which the app does not need).
- **No GPS / Current Location Permission**: Focused on explicit city search per requirements to avoid unnecessary location permission friction.
- **No Multi-Module Gradle Split**: Organized into clean package layers (`domain`, `data`, `presentation`, `di`) within `:app` to keep build setup lightweight while preserving strict Clean Architecture boundaries ready to extract into Gradle modules as the team grows.
- **Instrumented Compose UI Tests**: Prioritized thorough JVM unit tests across scoring, repository caching, use cases, and ViewModel state transitions; adding Compose UI tests (`createComposeRule`) is straightforward because `ActivityForecastScreen` is completely stateless.

---

## j. Production-Readiness Notes

Before shipping to Google Play, I would add:
1. **R8 / ProGuard Rules**: Explicit keep rules for Kotlinx Serialization DTOs and Retrofit/OkHttp interfaces alongside release minification testing.
2. **Marine & Snow-Depth Enrichment**: Query Open-Meteo's Marine API for coastal coordinates to incorporate real swell height/period and sea surface temperature into Surfing scores, and snow depth for Skiing.
3. **Observability & Analytics**: Crashlytics, structured network latency/failure metrics, and non-fatal decoding telemetry.
4. **Accessibility & Localization**: Externalize all copy into `strings.xml`, add TalkBack semantic content descriptions for score bars and rank badges, and support °C/°F unit preferences.
5. **Automated CI & UI/Screenshot Tests**: Run `testDebugUnitTest`, Android Lint, detekt/ktlint, and Compose screenshot/UI tests in CI, plus Room schema export + migration tests (`exportSchema = true`).
6. **Background Refresh**: Optionally pre-refresh favorite cities via `WorkManager` (Room forecast cache is already pruned to the 30 most recent cities on write).

---

## k. Cross-Platform Delivery Notes

If delivering both **Android** and **iOS** apps with shared business logic:
- **Recommended Strategy — Kotlin Multiplatform (KMP)**:
  - The entire `domain` package (`City`, `DailyWeather`, `ForecastRecommendation`, `AppError`, `ActivityScorer`, and use cases) already uses **100% pure Kotlin** with zero Android dependencies and can move directly into a shared `commonMain` module.
  - Replacing Retrofit with **Ktor Client** and Android Room with **Room KMP** (or SQLDelight) allows sharing networking, DTOs, offline caching, and scoring identically across Android and iOS—guaranteeing identical activity rankings on both platforms while keeping native **Jetpack Compose** (Android) and **SwiftUI** (iOS) UI layers.
- **Alternative — Shared Specification / Flutter / React Native**:
  - If a single UI codebase is prioritized over native platform feel, Flutter or React Native can share both UI and scoring logic, using golden JSON test vectors (like `ActivityScorerTest`) to verify parity across releases.

---

## l. AI Usage Disclosure & Verification

### AI Tools Utilized
- **AI Coding Assistant**: Used to accelerate development by assisting with boilerplate setup, drafting weather-scoring math heuristics, generating unit test scaffolding, and structuring technical documentation.

### Verification & Quality Assurance
While AI tooling was leveraged to speed up implementation, **100% of the codebase has been thoroughly audited, verified, and tested**:
1. **Automated Unit Testing**: Executed a 31-test suite (`./gradlew :app:testDebugUnitTest`) with 0 failures, covering deterministic domain scoring (`ActivityScorerTest`), ViewModel state transitions (`ActivityForecastViewModelTest`), repository offline caching (`ActivityForecastRepositoryImplTest`), and query validation.
2. **Architectural Verification**: Audited the codebase to ensure strict adherence to **MVVM + Clean Architecture** with unidirectional data flow, explicit sealed state modeling (`ActivityForecastUiState`), dependency injection via Dagger Hilt, and zero hardcoded secrets.
3. **Manual Testing & UI Inspection**: Verified splash screen transitions, Material 3 Light/Dark theme switching, edge-to-edge system bar insets, debounced city search, and pull-to-refresh offline resilience.

