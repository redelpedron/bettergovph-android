// Exports the data arrays from BetterGov.ph's Philippines pages to JSON, unchanged.
// usage: node philippines2json.mjs <bettergov-repo> <out-dir>
import fs from 'node:fs';
import path from 'node:path';
import vm from 'node:vm';

const [repo, out] = process.argv.slice(2);
const read = p => fs.readFileSync(path.join(repo, p), 'utf8');

// Pull `const NAME[: Type] = <literal>;` out of a TS file and evaluate only the literal.
function literal(src, name) {
  const m = new RegExp(`(?:export )?const ${name}(?::[^=]+)? = `).exec(src);
  if (!m) throw new Error('missing ' + name);
  let i = m.index + m[0].length, depth = 0, quote = null;
  const start = i;
  for (; i < src.length; i++) {
    const c = src[i];
    if (quote) { if (c === '\\') i++; else if (c === quote) quote = null; continue; }
    if (c === "'" || c === '"' || c === '`') quote = c;
    else if (c === '[' || c === '{') depth++;
    else if (c === ']' || c === '}') { depth--; if (depth === 0) { i++; break; } }
  }
  return vm.runInNewContext('(' + src.slice(start, i) + ')');
}

const regions = read('src/pages/philippines/regions/index.tsx');
const culture = read('src/pages/philippines/culture/index.tsx');
const heritage = read('src/data/heritage.ts');

const data = {
  source: 'bettergovph/bettergov src/pages/philippines/{regions,culture}/index.tsx, src/data/heritage.ts',
  regions: {
    Luzon: literal(regions, 'LUZON'),
    Visayas: literal(regions, 'VISAYAS'),
    Mindanao: literal(regions, 'MINDANAO'),
  },
  culture: {
    languages: literal(culture, 'languages'),
    festivals: literal(culture, 'festivals'),
    foods: literal(culture, 'foods'),
    sources: literal(heritage, 'cultureSources'),
  },
  historySources: literal(heritage, 'historySources'),
};
fs.writeFileSync(path.join(out, 'philippines.json'), JSON.stringify(data, null, 1) + '\n');
console.log(Object.values(data.regions).map(r => r.length), data.culture.languages.length,
  data.culture.festivals.length, data.culture.foods.length, Object.keys(data.historySources).length);
