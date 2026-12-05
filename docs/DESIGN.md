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

To add a campaign: add its URL and parser to `Budget` (or a sibling object),
an `api.special(...)` loader and an availability check, then put a
`CampaignStrip` and its screen behind them. Nothing else changes when the
campaign ends.
