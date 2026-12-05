# BetterGovPH lite

A lightweight, non-commercial Android app for the public data on
[BetterGov.ph](https://bettergov.ph): search government services, offices and
officials, see today's BSP exchange rates, and check the weather in major
Philippine cities.

A community app, not an official BetterGov.ph app. The BetterGov.ph name and
logos belong to BetterGov.ph; see [NOTICE.md](NOTICE.md).

## Stack

| | Version |
| --- | --- |
| Android | compileSdk 37.1, targetSdk 37 (Android 17), minSdk 26 (Android 8.0) |
| Android Gradle Plugin | 9.5.3, with built-in Kotlin |
| Kotlin | 2.5.0 |
| Gradle | 9.9.3 (wrapper, checksum-pinned) |
| JDK | 25 (Temurin) to run Gradle; Java 21 bytecode |
| UI | Jetpack Compose BOM 2026.11.01, Material 3 |
| Network | OkHttp 5, kotlinx.serialization |

## BetterGov.ph endpoints used

| Screen | Request |
| --- | --- |
| Search | `POST https://bettergov.ph/api/search/indexes/bettergov/search` (Meilisearch body) |
| Forex | `GET https://bettergov.ph/api/forex` |
| Weather | `GET https://bettergov.ph/api/weather` |

BetterGov.ph rate-limits these to 120 requests per minute per IP, so search is
debounced and nothing polls in the background.

## Building

Every push to `main` and every `v*` tag builds a **signed release APK** in
GitHub Actions (`.github/workflows/android.yml`). Download it from the run's
**Artifacts** section. Pushing a tag such as `v0.1.0` also publishes a GitHub
Release with the APK attached.

Before the first release build, add the signing secrets: see
[docs/SIGNING.md](docs/SIGNING.md).

Pull requests build an unsigned debug APK and never see the signing secrets.

Locally, with Android Studio or the Android SDK installed:

```sh
./gradlew testDebugUnitTest assembleDebug
```

## License

Code: MIT (see `LICENSE`). Third-party code, fonts and the rules for the
BetterGov.ph data the app shows: see [NOTICE.md](NOTICE.md).
