# PulseScore

**PulseScore** is a native Android sports scores, live match tracker, breaking sports news, and offline 2D arcade app built with **Kotlin** and **Jetpack Compose (Material 3)**.

- **Application ID:** `com.aistudio.pulsescore.vrmkqz`
- **Minimum SDK:** Android 7.0 (API 24)
- **Target / Compile SDK:** Android 16 (API 36)

---

## Features

### Live Scores & Detailed Match Scorecards
- **Multi-Sport Coverage:** Cricket (IPL, ICC tournaments, international, T20 leagues, Women's/WPL, **Under-19**, and **Local/Club/Domestic** matches across multiple global regions), Football/Soccer (EPL, UCL, La Liga, Serie A, Bundesliga, MLS), Basketball (NBA), American Football (NFL, CFB), Baseball (MLB), Hockey (NHL), Tennis (ATP/WTA), Formula 1, UFC/MMA, Golf (PGA), and Rugby.
- **Cricket Detailed Scorecards:** Innings selector tabs, full batting tables (`R`, `B`, `4s`, `6s`, `SR`, dismissal info), extras & run rate breakdown, Did-Not-Bat badges, Fall of Wickets, and full bowling figures (`O`, `M`, `R`, `W`, `ECON`).
- **Multi-Sport Box Scores & Lineups:** Team-filtered, horizontally scrollable player stat tables and match lineups, plus head-to-head team stats comparison.

### Interactive 2D Tactical Field View
- Real-time animated 2D pitch/field visualization with an inline live scoreboard strip that reacts directly to live score updates (`+6 SIX`, `+4 FOUR`, `WICKET`, quick runs, goals, and points).
- Live player movement, cricket fielding positions (Powerplay / Attacking / Death Overs), wagon-wheel ball trajectory animations, and **tap-to-inspect** player hotspots showing player names and roles.

### All-Sports & Cricket Events News
- Global multi-sport news wire spanning 12 major sports and dedicated Cricket coverage.
- Filter by sport category (`All Sports`, `Cricket`, `Football`, `NFL / CFB`, `Basketball`, `Baseball`, `Tennis`, `Hockey`, `F1 Racing`, `UFC / MMA`, `Golf`, `Rugby`) or drill down into specific leagues.
- Built-in article reader with bookmarking/saved articles.

### 2D Arcade & Card Games (Offline Playable)
16 built-in games with persistent high scores and win tracking via DataStore:
- **Card Games:** Blackjack (4-deck shoe, Hit/Stand/Double Down), FreeCell (52-card supermoves & auto-foundation), Spider Solitaire (1-Suit & 2-Suit), Klondike Solitaire, Memory Match (4×4 Sports Pairs)
- **2D Puzzles & Board:** Chess (vs AI & 2-Player), 2048, Sudoku (9×9), Sliding Puzzle (3×3 & 4×4), Minesweeper (8×8 & 9×9), Connect 4 (vs Smart AI & 2-Player), Snake (Wrap / Solid walls + swipe & D-pad)
- **Sports Mini-Games:** Super Over Cricket, 5-Kick Penalty Duel, 3-Point Basketball Contest, and Live 2D Tactical Arena

### Following, Theme & In-App Updates
- Follow favorite leagues and save articles locally.
- Instant Day / Night theme toggle.
- Built-in GitHub Releases update checker pointing to `amit503591-ui/pulse-score`.

---

## Tech Stack

- **UI:** Jetpack Compose, Material 3, Edge-to-Edge layout, adaptive Window Size support
- **Architecture:** MVVM with `ViewModel`, Kotlin Coroutines, and `StateFlow`
- **Networking & Parsing:** Retrofit, OkHttp, Moshi, custom defensive JSON parsers for live sports endpoints
- **Image Loading:** Coil Compose
- **Local Preferences:** Jetpack DataStore Preferences
- **Testing:** JUnit 4 unit test suite (`ExampleUnitTest`)

---

## Building & Testing Locally

### Prerequisites
- JDK 21
- Android SDK (API 36)

### Commands
```bash
# Run unit tests
./gradlew :app:testDebugUnitTest --tests com.example.ExampleUnitTest

# Build debug APK
./gradlew :app:assembleDebug

# Build signed release APK & AAB (requires signing environment variables)
KEYSTORE_PATH=/path/to/upload.jks \
STORE_PASSWORD=your_store_password \
KEY_PASSWORD=your_key_password \
./gradlew :app:assembleRelease :app:bundleRelease
```

---

## Automated GitHub Releases & APK Signing

`.github/workflows/android-release.yml` runs automatically on pushes to `main`, `v*` tags, pull requests, and manual `workflow_dispatch` triggers. It executes unit tests, builds signed release `.apk` and `.aab` artifacts, verifies signatures with `apksigner`, and publishes a GitHub Release with a strictly increasing `versionCode` (`1000 + GITHUB_RUN_NUMBER`).

### Signing Priority
1. **GitHub Secrets (Recommended for Google Play Console):** Configure these repository secrets under **Settings → Secrets and variables → Actions**:
   - `ANDROID_KEYSTORE_BASE64` — Base64-encoded `.jks` / `.p12` upload keystore (`base64 -w 0 my-upload-key.jks`)
   - `STORE_PASSWORD` — Keystore password
   - `KEY_PASSWORD` — Key password (optional if identical to `STORE_PASSWORD`)
2. **Repository Keystore:** Uses `debug.keystore` / `debug.keystore.base64` if present in the repository.
3. **Persistent CI Sideload Branch (`ci-signing-key`):** If no secrets or repo keystore exist, the workflow automatically creates and reuses an orphan `ci-signing-key` branch so every GitHub Release APK keeps the exact same certificate and installs directly over previous releases without uninstalling.
4. **Ephemeral Fallback:** If no secrets are set and branch push is restricted, the workflow falls back to an ephemeral signing key with a warning so builds still succeed.

> **In-Place Updates Note:** Android requires matching signing certificates and a higher `versionCode` to update an installed APK in-place. If your device currently has an older build signed with a different key, uninstall it once; all subsequent releases signed with the same persistent key will update cleanly while preserving your data.

---

## Adsterra Banner Ads

PulseScore displays **320×50 inline Adsterra iframe banners** inside sandboxed, lifecycle-aware `WebView` cards (HTTPS-only, no native JavaScript bridge, no file/content access) placed cleanly **between content on every screen**:
- **Scores Feed:** Between live, upcoming, and final match card rows
- **News Wire:** Between the Lead Story hero card and mid-feed articles
- **Explore Archive:** Between featured Player/Team rows and World Events / Cricket Facts
- **Games Arcade:** Between the active 2D game board and Arcade Records
- **Following:** Between Followed Leagues, Sync Settings, Saved Articles, and API Telemetry
- **Match Detail:** Across all 4 tabs (Scorecard, 2D Live Field, Key Plays, and Overview)
- **Player Profile, Team Profile & Major Event Detail:** Between hero overview and detailed stats/history sections

- **Adsterra Banner Key:** `4cb4dd95ecfd628476c9ae184274fbca`
- **Format / Size:** `iframe` (`320×50`)
- **Script URL:** `https://bicea.org/22/4cb4dd95ecfd628476c9ae184274fbca`


