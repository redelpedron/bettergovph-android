# Data export scripts

Some bettergov.ph data lives in TypeScript files rather than JSON. These Node
scripts export it to JSON without changing the content. Run them against a
checkout of bettergovph/bettergov:

    node tools/holidays2json.mjs <bettergov-repo>/src/data/holidays.ts app/src/main/assets/bettergov/holidays.json
    node tools/philippines2json.mjs <bettergov-repo> app/src/main/assets/bettergov/philippines

Node 22.18 or newer runs holidays.ts directly (type stripping). Use an
absolute path for the .ts file.
