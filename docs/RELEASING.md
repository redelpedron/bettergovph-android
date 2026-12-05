# Releasing

1. Add a section for the new version at the top of
   `app/src/main/assets/CHANGELOG.md`, headed `## 1.2.3`. Write it for people
   using the app: it becomes the GitHub release notes and the in-app
   "What's new".
2. Commit that to `main`.
3. Tag the commit and push the tag:

       git tag v1.2.3
       git push origin v1.2.3

   Or on GitHub: Releases, then "Draft a new release", type the new tag
   `v1.2.3` with target `main`, and publish. Leave the notes empty: the
   workflow attaches the APK and fills in the notes a few minutes later.

The workflow builds the signed APK with versionName `1.2.3` and versionCode
`1020300` ((major × 10000 + minor × 100 + patch) × 100), then publishes a GitHub Release
with two copies of the APK: `BetterGovPH-lite-1.2.3.apk` and
`BetterGovPH-lite.apk`. The app is called "BetterGov.PH Lite", but these file
names keep their first spelling on purpose: installed copies look for them
to update, and the download link must not break. The second name never changes, so
`https://github.com/redelpedron/bettergovph-android/releases/latest/download/BetterGovPH-lite.apk`
always downloads the newest release. The release fails if the tag isn't
`vX.Y.Z` or the changelog has no section for it.

Builds that aren't releases (pushes to `main`, manual runs) are named after
the last release and the commit, such as `1.2.3-4-gabc1234`, and use the
last release's versionCode plus the commits since it (at most 99), such as
`1020304`. So they install over the release they follow, the next release
installs over them, and they never prompt to "update" to the release they were
built after. Releases before 1.1.2 used major × 10000 + minor × 100 + patch
(10101 for 1.1.1); every code in this scheme is higher, so they update cleanly.

Installed apps check the latest release at launch (at most every 12 hours) and
from About, download the APK and hand it to Android's installer, which only
accepts it when it is signed with the same key.
