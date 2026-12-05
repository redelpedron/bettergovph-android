# BetterGov.PH Lite

A lightweight, non-commercial Android app for the public data on
[BetterGov.PH](https://bettergov.ph): browse government services by category,
look up departments, offices and officials with their contact details, search
flood control projects, and search the whole site. Exchange rates, weather and
About are in the top-right menu.

A community app, not an official BetterGov.PH app. The BetterGov.PH name and
logos belong to BetterGov.PH; see [NOTICE.md](NOTICE.md).

## Screenshots

<p>
  <img src="site/assets/screenshots/home.webp" width="200" alt="Home screen with a search box, popular service categories on the blue band, and the most requested passport guide" title="Home">
  <img src="site/assets/screenshots/hotlines.webp" width="200" alt="Hotlines screen listing the national emergency hotline 911 and NDRRMC numbers with call buttons" title="Hotlines">
  <img src="site/assets/screenshots/government.webp" width="200" alt="Office of the President page with its address, phone and website, and the official portrait of the President" title="Government">
</p>

<p>
  <img src="site/assets/screenshots/projects.webp" width="200" alt="Flood control projects screen with filters, totals of 9,855 projects and ₱547.6B, and a list of projects" title="Projects">
  <img src="site/assets/screenshots/peoples-budget.webp" width="200" alt="People's Budget list of inserted, increased and decreased projects, with amounts in red" title="People's Budget">
  <img src="site/assets/screenshots/home-dark.webp" width="200" alt="Home screen in the dark theme" title="Dark theme">
</p>

Home, Hotlines, Government (Office of the President), flood control Projects,
People's Budget and Home in the dark theme. The President's portrait is the official portrait from the Office of the President (public domain, via Wikimedia Commons).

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

## BetterGov.PH endpoints used

| Screen | Request |
| --- | --- |
| Hotlines | none: bundled in the app (offline) |
| Services | `POST /api/search/indexes/bettergov/search`, `type = "service"`, facets on `category.name` |
| Government | none: BetterGov.PH's directory files are bundled in the app (offline) |
| Projects | `POST /api/search/indexes/bettergov_flood_control/search` |
| Search | `POST /api/search/indexes/bettergov/search` |
| Exchange rates | `GET /api/forex` |
| Weather | `GET /api/weather` |

All paths are on `https://bettergov.ph`.

BetterGov.PH rate-limits these to 120 requests per minute per IP, so search is
debounced and nothing polls in the background.

## Download

Get the latest APK from https://redelpedron.github.io/bettergovph-android/
(the site is `site/`, published by `.github/workflows/pages.yml`).

## Building

Pushes and pull requests run the unit tests (accessibility checks included)
and lint only. A **signed release APK** is built by GitHub Actions
(`.github/workflows/android.yml`) for every `v*` tag, and on demand: run the
**Android** workflow from the Actions tab (**Run workflow**) and download the
APK from the run's **Artifacts** section. Pushing a tag such as `v1.0.0` also
publishes a GitHub Release with the APK attached, which installed apps offer
as an update. See [docs/RELEASING.md](docs/RELEASING.md).

Before the first release build, add the signing secrets: see
[docs/SIGNING.md](docs/SIGNING.md).

Pull requests build no APK and never see the signing secrets.

Locally, with Android Studio or the Android SDK installed:

```sh
./gradlew testDebugUnitTest assembleDebug
```

## Roadmap

What may come next, and why in that order: [ROADMAP.md](ROADMAP.md).

## AI disclosure

This app was built with help from AI: Claude, an AI model by Anthropic, wrote
much of the code, documentation and design under the maintainer's direction.
The maintainer decides what is built and reviews each change, and every change
is built and tested by GitHub Actions before it ships. The government data in
the app is not written by AI: it comes from BetterGov.PH and the sources it
names, shown as published.

## License

Code: MIT (see `LICENSE`). Third-party code, fonts and the rules for the
BetterGov.PH data the app shows: see [NOTICE.md](NOTICE.md).
