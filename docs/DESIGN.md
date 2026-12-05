# Design principles

## Special sections degrade, never break

Some content is time-bound: campaign pages such as People's Budget's "We are
not ignorant", or notices that name the current stage of the budget. The
sites publish them for a while and may later take them down or stop updating
them. The app must never hard-code that they exist.

1. **Entry points follow the site.** A banner or menu entry for a special
   section shows only while the site serves its page or data, or while the
   app still has a copy. A quiet HEAD request decides (`BetterGovApi.probe`,
   `Special.availability`); a 404 or 410 with nothing kept hides the entry,
   and nothing else on the screen moves or errors.
2. **Keep the last good copy.** Special data is fetched through
   `BetterGovApi.special`, which saves the body to disk. When a later fetch
   fails, the kept copy is shown with a note: "Offline copy from …" for a
   network failure, "Archived as of …" when the site no longer serves it
   (`SpecialStatusNote`). Only a failure with nothing kept shows an error.
3. **Each section stands alone.** Each special section loads, fails and
   retries in its own state. One dead endpoint never blanks the rest of a
   screen (see `BudgetViewModel`: the stage tracker, the campaign entry and the
   list are independent).
4. **Follow the source, fall back to the bundle.** Where the site keeps state
   in code rather than an API (the budget stage list), the app bundles a copy
   and reads the current one from the site's public source at run time. A
   reshaped source is rejected and the bundled copy is used
   (`Budget.parseStagesSource`).

Public audits (audits.bettergov.ph) follows the same rules though it is not
a campaign: its menu, Home and Transparency entries show only while
`BetterGovApi.auditsAvailability` finds the API or a kept copy; the overview,
the department list and every opened file are kept (`special`), and the
national files, which the site serves as plain JSON with its page shell as
the fallback, pass `unreadableIsGone` so an HTML answer shows the kept copy
as archived.

To add a campaign: add its URL and parser to `Budget` (or a sibling object),
an `api.special(...)` loader and an availability check, then put a
`CampaignStrip` and its screen behind them. Nothing else changes when the
campaign ends.

## One page layout, after bettergov.ph

Every screen opens with the blue hero band (`HeroBand`): an optional title
and subtitle, then the screen's search (`SearchField` turns white on the
band), filters and quick picks (`Pill`, `PillRow`) and translucent cards
(`GlassCard`, `HeroStat`). Content sits below on white (`SectionCard` or plain
lists). These live in `ui/common/Hero.kt`; screens don't style their own
bands, so a change to the look is made once.

- Menu screens leave the title to the header and show only a subtitle.
- Home has search in its band, so the header leaves out its search icon there.
- Campaign pages (such as "We are not ignorant") keep their own look.

### Blue down the page

The band's blue carries down the page through section headers: a full-width
blue strip with white capitals (`SectionHeader`). Lists put one before each
part (a hotline group, the rates, the portals, a result count), and every
`SectionCard` is topped by the same strip. Screens don't draw their own
section labels; they call `SectionHeader`, so the look changes in one place.

A strip directly under the band touches it, with no white gap, on every page:
`HeroList` adds no spacing after the band (it has no spacing parameter), and
`SectionHeader` adds no outer margin. Rows that need air, such as cards, pad
themselves.

### Shared pieces

Screens build from the same few pieces, so a change is made once:

- **Cards**: `SectionCard` (topped by a strip) for a section, `ListCard` (white,
  hairline edge) for an item in a list. No tinted or solid cards, except Home's
  blue calendar panel, which follows bettergov.ph's.
- **Links**: `LinkText` and `TextWithIcon` (`ui/common/Links.kt`) put an icon
  after the text: a chevron for a page in the app, open-in-new for a page
  outside it, expand/collapse for a part that opens in place. No text arrows.
- **Contacts**: `ContactChip` for a number, e-mail or site, with its icon and a
  spoken action ("Call 911"), in Hotlines and the directory alike.
- **Chips**: `Pill` for filters and quick links, on the band and off it, with
  an optional icon. A set filter keeps its name ("Year · 2024").
- **Loading and errors**: `loadingRow()` and `errorRow()` under the band
  (`compact` for one part of a page); `OfflineContent` shows the page's band
  while bundled data loads.
- **Urgent strips**: `SectionHeader(alert = true)` draws the strip in red, for
  emergency hotlines.
- **Web links** open in a Custom Tab (`openUrl`); calls, texts and e-mail go to
  their apps.

### Words

- The name is **BetterGov.PH**; **bettergov.ph** is only the web address.
- Sentence case everywhere ("Birth certificate"), formal and plain.
- Links to a full list read "See all …" ("See all hotlines", "See all 19 holidays").
- Parts of a line are joined with " · ", one space each side.

### Offline

Offline is invisible while things work and gentle when they don't:

- One indicator only: `OfflineBanner`, a slim strip under the header shown
  only while the phone is offline (`NetworkStatus`, `LocalOnline`). No page
  carries a permanent "works offline" label; the download page may.
- Built-in data (hotlines, guides, directory, holidays) is read at start-up,
  and loading rows show a spinner only after 400 ms, so these pages open
  without one.
- Online-only pages keep their last copy and say "Updated 2 hours ago"
  (`FreshnessNote`). With nothing kept, `ErrorBox` says the part needs a
  connection, offers Retry, and retries by itself when the phone is back
  online (`RetryWhenBackOnline`).
- Online-only parts of Home show a cloud-off cue (`NeedsConnection`) while
  offline.
- Search covers the built-in data, so it never comes up empty offline.

### Light and dark

bettergov.ph is light only; the app's Dark theme is derived from its blues
(`DarkEd` in `ui/theme/Color.kt`): deep navy paper, pale blue-grey text, the
band and section strips still blue with white text, the site's white wordmark
in the header. Screens use `MaterialTheme.colorScheme` or the `Ed*` colors,
which follow the theme; never a fixed white or ink. The campaign page keeps
its own poster colors in both. The choice (Same as phone, Light, Dark; Light
by default) is kept in SharedPreferences by `ThemePrefs`.

### Portraits

People in the directory get a 4:5 frame beside their name (`PersonAvatar`):
a portrait only where bettergov.ph publishes one and both role and surname
match, shown whole (`ContentScale.Fit`, the site's own head-and-shoulders
thumbnail), the full photo and its credit on tap.

Everyone else may get a Wikimedia Commons photo, the source bettergov.ph uses
for its own portraits (person's decision, 5 December 2026). `CommonsPhotos`
searches Wikidata and takes the image (P18) only when exactly one Filipino
human (P31 Q5, P27 Q928) has both the given name and the surname in a label or
alias; any doubt shows initials. The avatar is framed on the face with
Android's built-in `FaceDetector` (no library), so full-body shots still show
the face; with no face found the whole photo is fitted, never blindly
cropped. Tapping shows the whole photo with its author, license and Commons
link. Lookups are cached on disk (misses retried after 30 days) and images in
an HTTP cache, at most three requests at a time, with the app's User-Agent.

### Home's copied lists

"Most requested this week" is an editorial list kept in bettergov.ph's code,
not live search counts. The app bundles it unchanged
(`assets/bettergov/home/trending.json`) and always shows whose pick it is and
the date it was copied, never "updated today". Refresh it by copying the
site's `src/components/v2/home/data.ts` and `home.json` again. Figures in
"BetterGov.ph in numbers" appear only once their data has loaded; a figure
whose source fails is left out rather than shown as zero.

### One scroll rule

The band always scrolls away with the page. No screen pins it above its
content, and sub-pages (a department, a record, an article, a contractor)
follow the same rule as top-level ones.

- Pages are built with `HeroList`: a `LazyColumn` whose first row is the band.
  A page that needs its own list setup (spacing, saved scroll state) may put
  `HeroBand` in its first `item` instead; never put it above the list.
- While a page loads or fails, it still shows its band: `HeroPending` for a
  whole page, `loadingRow()` / `errorRow()` for a part under the band.
- See "Back" below for how sub-pages go back.

## Following the bettergov.ph design guide

The guide is at bettergov.ph/design. Where the app follows it:

- **One flat band.** The hero band is one navy (`EdPalette.band`, #0A44BD in
  light), never a gradient, on the app and on the download site.
- **Mono labels.** Eyebrows, flags, field labels and the blue section strips
  use `Eyebrow`: JetBrains Mono, 11sp, capitals, 0.14em tracking.
- **Example queries.** Search fields show "Try: passport renewal, SSS, 911"
  style examples; the instruction ("Search hotlines") stays as the field's
  TalkBack label (`SearchField(label = …)`).
- **Square corners.** Cards, panels, fields, chips and photos are 2dp. Pills
  stay round, and dialogs and sheets keep Android's soft corner.
- **One name.** The app is "BetterGov.PH Lite" (LITE as the badge); the site
  is "BetterGov.PH" in text. The logo keeps its own lettering.

Where it differs on purpose, by the maintainer's choice: the band is on every
page (the site keeps it for front doors), section titles are blue strips
(the site uses plain headings), body text is a little smaller for a phone,
and there is a dark theme.

## Back

A page opened from another page is a sub-page: a department, a record, a
guide, a contractor, an article, a budget page, or a menu screen opened over
the tabs. Back always goes up one level, whether it is the phone's gesture or
the header's arrow.

- The header shows its back arrow on every sub-page. Screens mark a sub-page
  with `SubPageBack` (`ui/common/Navigation.kt`), which registers the Back
  step and shows the arrow; the arrow runs the same Back chain as the gesture.
  The band carries no back pill.
- Menu screens opened from each other stack up: Transparency, then People's
  Budget, then Back shows Transparency again. A news article opened from Home
  goes back to Home.
- A page keeps its scroll and inputs while a sub-page covers it, and each tab
  keeps its own while another tab is showing (`rememberSaveableStateHolder`
  around each tab, menu screen and sub-page).

## Other BetterGov sites are links, not copies

"More from BetterGov" (data/MoreSites.kt) lists other BetterGov.ph sites, each
topic opening in a Custom Tab. The visualizations site's repo has no license,
so the app copies none of its charts, data or text; descriptions are written
for the app. A site becomes native only when its license allows it and the
feature is worth carrying offline. To list a new site, add it to `MoreSites`.

## Accessible by default

The shared pieces carry the accessibility rules, so screens get them for free:

- **Contrast**: every text color meets WCAG AA (4.5:1) on its background in
  both themes; `ContrastTest` checks the palette. In Dark, `navy` is a light
  blue for text and links (with dark `onNavy` text on it), and section strips
  use the deeper `strip` blue under white text.
  Rises, cuts and cautions use the palette's `up`, `down` and `warn`, never
  fixed greens and reds; blue panels under white text use the band's blue,
  never `colorScheme.primary` (a light link blue in Dark); `outline` is for
  lines only, and past items use `ink4` rather than faded text.
- **Headings**: band titles, section strips, page titles and the app name are
  headings, so TalkBack users can jump between sections.
- **Touch targets**: anything tappable is at least 48dp
  (`minimumInteractiveComponentSize()` around small links and icons).
- **Large text**: rows and strips have minimum heights, never fixed ones, so
  text at 200% grows them instead of being clipped.
- **Labels**: icons next to text are decorative (`null`); icon-only actions,
  call chips ("Call 911") and photos ("View photo") say what they do.
- **Motion**: the app has no custom animations; Compose's own follow the
  phone's animation setting.
- **Charts** (bars in Projects and the budget) are decorative: the numbers are
  always written next to them.

`AccessibilityTest` renders the shared pieces and the offline screens in both
themes at double text size and runs Android's accessibility checks in CI.
