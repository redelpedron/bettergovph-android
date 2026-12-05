// Exports the People's Budget site's budget-cycle stages
// (bettergovph/ai-budget src/lib/budget-stage.ts) unchanged as JSON.
const [, , src, out, commit] = process.argv;
const m = await import(src);
const fs = await import('node:fs');
fs.writeFileSync(out, JSON.stringify({
  year: Number(Object.keys(m).find((k) => /^BUDGET_\d{4}_STAGES$/.test(k))?.slice(7, 11)),
  source: 'bettergovph/ai-budget src/lib/budget-stage.ts',
  commit: commit ?? null,
  stages: Object.entries(m).find(([k]) => /^BUDGET_\d{4}_STAGES$/.test(k))?.[1],
}, null, 2) + '\n');
