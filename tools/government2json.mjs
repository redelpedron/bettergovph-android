// Exports the data arrays from BetterGov.ph's Government at a glance page to JSON, unchanged.
// usage: node government2json.mjs <bettergov-repo> <out-file>
import fs from 'node:fs';
import path from 'node:path';
import vm from 'node:vm';

const [repo, out] = process.argv.slice(2);
const src = fs.readFileSync(path.join(repo, 'src/pages/government/overview/index.tsx'), 'utf8');

// Pull `const NAME = <literal> as const;` out of the TSX and evaluate only the literal.
function literal(name) {
  const m = new RegExp(`const ${name}(?::[^=]+)? = `).exec(src);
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

// The page's prose and sources sit in its JSX; they are copied here word for word.
const data = {
  title: 'Government at a glance',
  lede: 'How the Philippine government is organized under the 1987 Constitution, with direct paths to branch and agency directories.',
  structure: [
    'The Philippines is a democratic and republican State. Government authority is divided among the executive, legislative, and judicial branches so that each can exercise its constitutional role.',
    'This page is a general guide to the structure of government. For the controlling legal text, consult the 1987 Constitution and the official websites linked from each directory entry.',
  ],
  branches: literal('BRANCHES'),
  commissionsIntro: 'Article IX establishes three commissions that operate independently within their constitutional mandates: the Civil Service Commission, Commission on Elections, and Commission on Audit.',
  commissions: literal('COMMISSIONS'),
  localIntro: 'National agencies operate across the country, while local government is organized into provinces, cities, municipalities, and barangays. Regions group these areas for administration and statistics; they are not themselves local government units.',
  localMeta: 'PSGC · 30 June 2026',
  localCounts: literal('LOCAL_COUNTS'),
  sourcesMeta: 'Last verified 8 September 2026',
  sources: 'Constitutional descriptions are summarized from the 1987 Constitution. Current geographic counts are from the Philippine Statistics Authority’s Philippine Standard Geographic Code.',
  sourceLinks: [
    { label: '1987 Constitution', url: 'https://elibrary.judiciary.gov.ph/thebookshelf/showdocs/3/353' },
    { label: 'Congressional mandate', url: 'https://econgress.gov.ph/constitutional-mandate/' },
    { label: 'PSGC summary', url: 'https://psa.gov.ph/classification/psgc/summary' },
  ],
};
for (const p of data.structure.concat(data.commissionsIntro, data.localIntro, data.sources, data.lede)) {
  const words = p.split(/\s+/).slice(0, 6).join(' ');
  if (!src.replace(/\s+/g, ' ').includes(words)) throw new Error('not on the page any more: ' + words);
}
fs.mkdirSync(path.dirname(out), { recursive: true });
fs.writeFileSync(out, JSON.stringify(data, null, 2) + '\n');
