// Exports BetterGov.ph's holidays.ts data unchanged as JSON.
const [, , src, out] = process.argv;
const m = await import(src);
const fs = await import('node:fs');
fs.writeFileSync(out, JSON.stringify({
  verifiedOn: m.HOLIDAYS_VERIFIED_ON,
  years: m.HOLIDAY_YEARS,
  pay: m.HOLIDAY_PAY,
  typeLabels: m.HOLIDAY_TYPE_LABEL,
}, null, 2) + '\n');
