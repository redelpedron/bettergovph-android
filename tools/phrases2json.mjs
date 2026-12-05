// Exports BetterGov.PH's travel phrasebook (src/pages/travel/communicating/phrasesData.ts) to JSON, unchanged.
// usage: node phrases2json.mjs <bettergov-repo> <out-file>
import fs from 'node:fs';
import path from 'node:path';
import vm from 'node:vm';

const [repo, out] = process.argv.slice(2);
const src = fs.readFileSync(path.join(repo, 'src/pages/travel/communicating/phrasesData.ts'), 'utf8');
const m = /export const phrasesData(?::[^=]+)? = /.exec(src);
if (!m) throw new Error('missing phrasesData');
let i = m.index + m[0].length, depth = 0, quote = null;
const start = i;
for (; i < src.length; i++) {
  const c = src[i];
  if (quote) { if (c === '\\') i++; else if (c === quote) quote = null; continue; }
  if (c === "'" || c === '"' || c === '`') quote = c;
  else if (c === '[' || c === '{') depth++;
  else if (c === ']' || c === '}') { depth--; if (depth === 0) { i++; break; } }
}
const data = vm.runInNewContext('(' + src.slice(start, i) + ')');
fs.mkdirSync(path.dirname(out), { recursive: true });
fs.writeFileSync(out, JSON.stringify(data, null, 2) + '\n');
