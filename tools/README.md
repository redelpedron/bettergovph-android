# Data export scripts

Some bettergov.ph data lives in TypeScript files rather than JSON. These Node
scripts export it to JSON without changing the content. Run them against a
checkout of bettergovph/bettergov:

    node tools/holidays2json.mjs <bettergov-repo>/src/data/holidays.ts app/src/main/assets/bettergov/holidays.json
    node tools/philippines2json.mjs <bettergov-repo> app/src/main/assets/bettergov/philippines
    node tools/government2json.mjs <bettergov-repo> app/src/main/assets/bettergov/government/overview.json
    node tools/phrases2json.mjs <bettergov-repo> app/src/main/assets/bettergov/travel/phrases.json

The salary schedule files are the site's own JSON, copied unchanged from
src/pages/government/salary-grade/ into app/src/main/assets/bettergov/government/,
and so is src/data/websites.json.

Node 22.18 or newer runs holidays.ts directly (type stripping). Use an
absolute path for the .ts file.

The People's Budget stage tracker comes from bettergovph/ai-budget:

    node tools/budgetstages2json.mjs <ai-budget-repo>/src/lib/budget-stage.ts app/src/main/assets/budget/stages.json <commit>

The app also reads that file from GitHub at run time, so re-running this only
refreshes the offline fallback.
