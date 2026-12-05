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
| 1 | Native charts of the visualizations' own data (multi-purpose buildings, farm-to-market roads, roads and bridges) | Linked from More from BetterGov | A license or permission from the open-data-visualization maintainers (the repo has no license) |

**License watch:** if open-data-visualization adopts a license, revisit and
align the app's licensing and attributions with it, then chart its data
natively under those terms. The app's own code stays MIT either way.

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

## Done

- Charts (menu and Home): enacted budget by year, the 2027 proposal's biggest
  changes and largest departments, from People's Budget (CC BY 4.0, credited);
  flood control charts stay in the Projects tab. Nothing is copied from
  open-data-visualization.
- Screenshots taken by CI from the real app: the Screenshots workflow (Actions tab), publish to update the gallery.
- Tests on the current Compose test APIs; app and test code compile without warnings.
- Dynasties (dynasties.bettergov.ph) as a link in More from BetterGov.
