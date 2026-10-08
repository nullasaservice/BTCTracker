# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project

BTCTracker is a single-module Android app (`:app`, package `com.example.btctracker`) that shows the BTC price and the user's total BTC holdings, adding up on-chain wallet balances and Binance and Kraken exchange balances. It's written in Kotlin with classic Views and XML layouts (no Compose), AppCompat and Material, and coroutines. There's no networking library or DI framework.

## Commands

```bash
./gradlew assembleDebug          # build debug APK
./gradlew installDebug           # install on connected device/emulator
./gradlew lint                   # Android lint
./gradlew test                   # JVM unit tests
./gradlew test --tests "com.example.btctracker.ExampleUnitTest.addition_isCorrect"   # single test
./gradlew connectedAndroidTest   # instrumented tests (needs device)
```

Build setup to know about:
- Plugin versions are hardcoded in the root `build.gradle.kts` (AGP 8.3.2, Kotlin 1.9.22), and dependencies are hardcoded in `app/build.gradle.kts`. `gradle/libs.versions.toml` is leftover template content (Compose, AGP 9.x) and nothing references it. Don't assume the version catalog is in use.
- Only `junit` is declared, for `src/test`. `src/androidTest` has no androidx.test or espresso dependencies, so `connectedAndroidTest` won't compile until they're added.
- The app theme must stay a MaterialComponents/Material3 theme (`Theme.BTCTracker`), because `MaterialCardView` and `TabLayout` crash under plain AppCompat.
- targetSdk 36 forces edge-to-edge drawing and the app can't opt out, so activity root layouts need `android:fitsSystemWindows="true"`. Without it, the status bar overlaps the content.
- The build targets JDK 17 (`jvmToolchain(17)`), with minSdk 26 and compile/target SDK 36.

## Architecture

The code is layered by package. Each layer only calls the one below it:

- **Activities** (`MainActivity`, `SettingsActivity`): thin wiring only. They inflate the layout, look up views by ID, build the controller, and call `controller.init()`. All behavior lives in the controllers.
- **`ui/controller/`**: plain classes that receive views and dependencies through the constructor and attach listeners. `MainScreenController.load()` launches a coroutine on `Dispatchers.Main`, calls the repository, and hands the result to `PortfolioView`. `FakePriceController` toggles the fake-price mode and calls back into `load()`.
- **`ui/PortfolioView` + `ui/SourceCardAdapter`**: render the main screen. The top of the screen is a summary card with the BTC price and the total balance. Below it, a `ViewPager2` "peek" carousel shows one `MaterialCardView` per source (`item_source_card.xml`), with `TabLayout` page dots. Cards are ordered by `sortedByRelevance()` (`Portfolio.kt`): funded sources first, largest balance first, then failed, then empty, then not configured. After each load the pager resets to the first card. Cards with no keys configured open Settings when tapped. `ui/Format` holds the BTC, fiat and address formatting.
- **`repository/PortfolioRepository`**: `loadPortfolio()` fetches the price and every source **in parallel** and returns a structured `Portfolio` (`repository/Portfolio.kt`). Each source is a `SourceBalance` whose `SourceStatus` is `Ok(btc)`, `NotConfigured` or `Failed(msg)`. The total counts only `Ok` sources.
- **`network/`**: stateless `object`s. Each one exposes a `suspend` function that switches to `Dispatchers.IO` itself. Everything goes through `HttpClient`, a thin `HttpURLConnection` wrapper with GET/POST and 10s timeouts that throws `IOException` on non-2xx responses. JSON is parsed with `org.json`.
  - `PriceApi`: CoinGecko simple price (USD/EUR), sent with the `x-cg-demo-api-key` header.
  - `BlockchainApi`: blockchain.info address balance, in satoshi, converted to BTC.
  - `BinanceApi`: `/api/v3/account` signed with HMAC-SHA256. It uses the server time minus 1s to avoid timestamp errors.
  - `KrakenApi`: `/0/private/Balance` signed with HMAC-SHA512 over `path + SHA256(nonce + postData)`. The secret is base64-decoded. The BTC balance is read from `XXBT` or `XBT`.
- **`data/Storage`**: a `SharedPreferences` file named `"btc"` that stores the API keys and secrets in plain text, plus the wallet addresses as a single comma-separated string.
- **`state/AppState`**: a global in-memory singleton that holds `fakePriceUsd`, which is not persisted. When it's set, the repository still fetches real prices to get the USD→EUR rate, then replaces the USD price with the fake value.

### Adding a new exchange or balance source

Recent commits added Kraken this way:
1. Add a `network/<Name>Api` object with a `suspend` getter.
2. Add key/secret getters and setters to `Storage`.
3. Add `EditText` fields to `activity_settings.xml`, wire them in `SettingsActivity`, and add them to `SettingsScreenController`.
4. Add a `SourceKind` value and an `async { SourceBalance(...) }` entry in `PortfolioRepository.loadPortfolio()`, using `fetchWithKeys`. The new source gets a carousel card and is counted in the total automatically.
5. Optionally update `Storage.isConfigured()`. It currently checks only addresses and Binance.

### Error handling

Per-source exceptions are caught in `PortfolioRepository.fetch`, which turns them into `SourceStatus.Failed`. The error shows on that source's card, and the summary notes the total is partial. Only a price fetch failure reaches `MainScreenController`, which shows `Error: <message>`. `MainActivity.onRestart()` reloads the data, so changes saved in Settings show up right away.
