# Roadmap

What might come next, ranked. New ideas are added here and ranked first,
not built straight away, so the app stays lite. An item moves up when it
is used daily, works offline, and its data's license allows it.

How items are ranked:

1. **Daily use**: services, hotlines, the directory and projects come first.
2. **Offline**: data that can ship in the app beats data that needs a connection.
3. **License**: only data whose terms allow it is shown natively; anything else is a link.
4. **Weight**: no heavy libraries, maps or WebViews; one APK of a few megabytes.

## Next

| # | Idea | Status | Blocked on |
|---|------|--------|-----------|
| 1 | Native charts for the visualizations (flood control, multi-purpose buildings, farm-to-market roads) | Linked from More from BetterGov | Permission from the open-data-visualization maintainers (the repo has no license) |
| 2 | Dynasties (dynasties.bettergov.ph) as a link in More from BetterGov | Proposed | The maintainer's go-ahead |
| 3 | Test code on the new Compose test APIs (`junit4.v2` rule) so tests compile without warnings too | Planned | — |
| 4 | Screenshots taken by CI (for example Roborazzi) so the gallery stays current | Idea | — |

## Later

- People's Budget pages that the API doesn't serve yet (Senate report, citizen
  reports, Learn, Glossary) become native if they join the API; they are links
  until then.
- From the code review (2026-12-05): pin GitHub Actions to commit SHAs; split
  data loading into repositories per feature; use search facets for the
  projects totals.

## Decided against

- **Maps**: too heavy for a lite app; places are shown as lists.
- **3D or WebGL charts**: same reason.
- **WebViews of other sites**: pages open in the browser (Custom Tabs) instead.
