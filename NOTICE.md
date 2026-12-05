# Notices

This app's own source code is under the MIT License (see `LICENSE`). It
includes or depends on the following, each under its own terms.

| What | Where in this repo | License |
| --- | --- | --- |
| BetterGov.ph color palette and search-link rules, adapted from [bettergovph/bettergov](https://github.com/bettergovph/bettergov) | `ui/theme/Color.kt`, `data/SearchHitMapper.kt` | MIT, Copyright (c) 2025-2026 BetterGov.ph contributors (`licenses/MIT-BetterGov.ph.txt`) |
| Figtree font | `app/src/main/res/font/figtree.ttf` | SIL OFL 1.1 (`licenses/OFL-Figtree.txt`) |
| Inter font | `app/src/main/res/font/inter.ttf` | SIL OFL 1.1 (`licenses/OFL-Inter.txt`) |
| Anton font | `app/src/main/res/font/anton.ttf` | SIL OFL 1.1 (`licenses/OFL-Anton.txt`) |
| JetBrains Mono font | `app/src/main/res/font/jetbrains_mono.ttf` | SIL OFL 1.1 (`licenses/OFL-JetBrainsMono.txt`) |
| People's Budget display rules (region labels, office names, list order), stage list parser, campaign page palette, adapted from [bettergovph/ai-budget](https://github.com/bettergovph/ai-budget) | `data/Budget.kt`, `ui/budget/` | MIT, Copyright (c) 2026 BetterGov.ph (`licenses/MIT-BetterGov-budget.txt`) |
| Material icon shapes | `app/src/main/res/drawable/ic_*.xml` | Apache 2.0 |
| AndroidX, Jetpack Compose, Kotlin, kotlinx.coroutines, kotlinx.serialization, OkHttp | Gradle dependencies | Apache 2.0 |

## Data shown in the app

Search results, exchange rates and weather are fetched at run time from
BetterGov.PH. BetterGov.PH content is licensed
[CC BY-NC-ND 4.0](https://creativecommons.org/licenses/by-nc-nd/4.0/). The app
therefore:

- credits BetterGov.PH on every screen that shows its data,
- shows the content unchanged (search descriptions may be shortened with an
  ellipsis by the search service itself),
- must stay **non-commercial**: no ads, no paid version, no in-app purchases.

The hotlines list is bundled in the app so it works offline:
`app/src/main/assets/bettergov/philippines_hotlines.json` is BetterGov.PH's
`src/data/philippines_hotlines.json`, copied unchanged from
bettergovph/bettergov at commit 6e32b76 (2026-12-01), CC BY-NC-ND 4.0.
The government directory is bundled the same way:
`app/src/main/assets/bettergov/directory/` holds BetterGov.PH's
`src/data/directory/*.json` and `lgu/*.json`, copied unchanged from the same
commit.

`app/src/main/assets/bettergov/holidays.json` is the data exported from
BetterGov.PH's `src/data/holidays.ts` at the same commit (years, holidays, pay
rules, type labels), with no change to its content.

`app/src/main/assets/bettergov/guides/` holds BetterGov.PH's guide manifest and
articles (`src/data/guides`), copied unchanged from the same commit and
rendered as written.

`app/src/main/assets/bettergov/home/trending.json` is the "Most requested this
week" list from BetterGov.PH's home page (`src/components/v2/home/data.ts` and
`public/locales/en/home.json`, commit 6e32b76, 1 December 2026), its text
copied unchanged. `app/src/main/res/drawable-nodpi/bettergov_passport_guide.webp`
is the site's `public/assets/guides/passport-guide.webp`, unchanged. The list is
the site's editorial pick, not live search counts, and the app says so.

`app/src/main/res/drawable-nodpi/official_*.jpg` are the official portraits of
the President and the Vice President and their head-and-shoulders thumbnails
from BetterGov.PH's `public/images/officials/`, unchanged. Both are public
domain official portraits, via Wikimedia Commons (credits and source links in
`ui/common/Portrait.kt` and shown in the app).

Photos of other officials are fetched at run time from Wikimedia Commons, as
found through Wikidata. They are not bundled; each is shown with its author,
license and a link to its Commons file page, as its license requires.

`app/src/main/assets/bettergov/visa/` holds BetterGov.PH's
`src/data/visa/philippines_visa_policy.json` and `philippines_visa_types.json`,
copied unchanged from the same commit. The list of visa-required nationals and
the India/China durations follow BetterGov.PH's travel page code (MIT).

`app/src/main/assets/bettergov/philippines/about-philippines.json` is
BetterGov.PH's English text for its Philippines pages
(`public/locales/en/about-philippines.json`), copied unchanged.
`philippines.json` next to it holds the regions table, culture lists and
source links from the same pages' code, exported with no change to their
content.

`app/src/main/assets/bettergov/flood_control/` holds BetterGov.PH's flood
control lookup files (`src/data/flood_control/lookups`: filter values with
counts and the overall totals), copied unchanged from the same commit.

Refresh these only by copying (or re-exporting) the newer files unchanged.

News comes live from the public e.gov.ph news feed (ws.e.gov.ph/pub/news),
the same feed and category labels bettergov.ph/news uses; articles belong to
their publishers and are credited as such in the app.

Exchange rates originate from Bangko Sentral ng Pilipinas and weather from
OpenWeather, as credited in the app.

## BetterGov.PH name and logos

The app is named "BetterGov.PH Lite" and uses the BetterGov.PH emblem (launcher
icon, About screen) and wordmark (top bar), taken unchanged from
`public/logos/` in [bettergovph/bettergov](https://github.com/bettergovph/bettergov):

| Asset | File |
| --- | --- |
| Emblem (converted from SVG to a vector drawable) | `res/drawable/ic_launcher_foreground.xml`, `res/drawable/bettergov_emblem.xml` |
| Wordmark (primary, from `public/logos/png/bettergov-primary.png`) | `res/drawable-nodpi/bettergov_wordmark.png` |
| Wordmark (white, from `public/logos/png/bettergov-inverse.png`), dark theme | `res/drawable-nodpi/bettergov_wordmark_inverse.png` |

BetterGov.PH states that neither its MIT nor its CC BY-NC-ND license covers
its name and logos. They remain BetterGov.PH's, and are used here to identify
the source of the data, by decision of this app's maintainer. Written
permission from BetterGov.PH is recommended. The app says on its About screen
that it is a community app, not an official BetterGov.PH app.

The download site in `site/` (GitHub Pages) uses the same emblem
(`site/assets/bettergov-emblem.svg`, the SVG itself) and wordmark, and the
Figtree and Inter fonts (SIL OFL 1.1, see `licenses/`).

The Bagong Pilipinas and eGovPH logos are not used.

## People's Budget (budget.bettergov.ph)

The People's Budget screen reads data from the People's Budget portal by the
People's Budget Coalition and BetterGov.PH. Its API and datasets are licensed
[CC BY 4.0](https://creativecommons.org/licenses/by/4.0/); the app credits
"People's Budget Coalition × BetterGov.PH" wherever it shows them and does not
change the amounts.

- "We are not ignorant" list: fetched at run time from
  `https://budget-assets.bettergov.ph/hgab/2027/changes-list.json` and kept on
  the phone for offline reading. Its footnote is the site's, unchanged.
- Stage tracker: `app/src/main/assets/budget/stages.json` is
  `BUDGET_2027_STAGES` from bettergovph/ai-budget `src/lib/budget-stage.ts`
  at commit 644c360, unchanged (`tools/budgetstages2json.mjs`). The app also
  reads that file from GitHub at run time so the tracker follows the site.
- Campaign art: `app/src/main/res/drawable-nodpi/budget_campaign_fist.webp` is
  the site's `public/campaign/fist.webp`, unchanged, credited to BetterGov.PH.

## Public audits (audits.bettergov.ph)

The Public audits screen reads BetterGov.PH's Philippine Public Audits
project ([bettergovph/audits](https://github.com/bettergovph/audits), code
MIT). Its figures come from the Commission on Audit's annual financial
reports, which the project describes as public-domain documents, with PSGC
codes and census populations from the Philippine Statistics Authority. The
app credits COA, PSA and BetterGov.PH Public Audits wherever it shows them,
does not change the amounts, and links each page and source report back to
the site. No code or files from that repository are copied into the app.

- Local governments: the site's public REST API, `https://audits.bettergov.ph/api/v1`
  (`/overview`, `/lgus`, `/lgus/{slug}`).
- National departments: the JSON files the site's own pages read,
  `https://audits.bettergov.ph/data/nga/departments.json` and
  `/data/nga/departments/{slug}.json`, as the API does not cover them yet.
- Opened files are kept on the phone for offline reading, and shown as
  archived if the site stops serving them.
