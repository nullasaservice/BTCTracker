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
- `app/build.gradle.kts` declares no test dependencies (junit, androidx.test, espresso). The template tests in `src/test` and `src/androidTest` won't compile until those dependencies are added.
- The build targets JDK 17 (`jvmToolchain(17)`), with minSdk 26 and compile/target SDK 36.

## Architecture

The code is layered by package. Each layer only calls the one below it:

- **Activities** (`MainActivity`, `SettingsActivity`): thin wiring only. They inflate the layout, look up views by ID, build the controller, and call `controller.init()`. All behavior lives in the controllers.
- **`ui/controller/`**: plain classes that receive views and dependencies through the constructor and attach listeners. `MainScreenController.load()` launches a coroutine on `Dispatchers.Main`, calls the repository, and writes the result into one `TextView`. `FakePriceController` toggles the fake-price mode and calls back into `load()`.
- **`repository/PortfolioRepository`**: the single place where the screen output is assembled. `loadPortfolio()` fetches the price and every balance in sequence and returns **one preformatted string**. The main screen displays that string as-is, so changing what the main screen shows means editing this string builder.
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
4. Add a section to `PortfolioRepository.loadPortfolio()` and add its balance to `total`.
5. Optionally update `Storage.isConfigured()`. It currently checks only addresses and Binance.

### Error handling

Any exception from any source fails the whole `loadPortfolio()` call. `MainScreenController` catches it and shows `Error: <message>` in place of the full output. Exchanges with no keys configured are skipped and show a "Please add API keys" line instead.
