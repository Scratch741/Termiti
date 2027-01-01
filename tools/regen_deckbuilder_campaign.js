// Přepíše kampaň v deckbuilder.html (CAMPAIGN_LOCATIONS_RAW) podle CampaignData.kt,
// aby webový tvůrce balíčků ukazoval stejné soupeře a balíčky jako hra.
//
// Spuštění z kořene repa:  node tools/regen_deckbuilder_campaign.js
const fs = require('fs');
const DIR = process.cwd() + '/app/src/main/java/com/example/termiti/';
const HTML = DIR + 'deckbuilder.html';
const src = fs.readFileSync(DIR + 'CampaignData.kt', 'utf8').replace(/\r\n/g, '\n').replace(/^\s*\/\/.*$/gm, '');
const data = src.slice(src.indexOf('val locations'));

// Vnitřek závorky, která začíná na pozici `open`; závorky v řetězcích se nepočítají.
function inner(s, open) {
  let depth = 0, str = false;
  for (let i = open; i < s.length; i++) {
    const c = s[i];
    if (str) { if (c === '\\') i++; else if (c === '"') str = false; continue; }
    if (c === '"') str = true;
    else if (c === '(') depth++;
    else if (c === ')' && --depth === 0) return { body: s.slice(open + 1, i), end: i };
  }
  throw new Error('Neuzavřená závorka v CampaignData.kt');
}
function calls(s, name) {
  const out = []; let i = 0;
  while ((i = s.indexOf(name + '(', i)) >= 0) { const r = inner(s, i + name.length); out.push(r); i = r.end; }
  return out;
}
// "a = 1, b = mapOf(…)" → { a: '1', b: 'mapOf(…)' }
function fields(body) {
  const o = {}; let i = 0;
  while (i < body.length) {
    const m = /^[\s,]*(\w+)\s*=\s*/.exec(body.slice(i)); if (!m) break;
    i += m[0].length; let depth = 0, str = false, j = i;
    for (; j < body.length; j++) {
      const c = body[j];
      if (str) { if (c === '\\') j++; else if (c === '"') str = false; continue; }
      if (c === '"') str = true; else if (c === '(') depth++; else if (c === ')') depth--; else if (c === ',' && depth === 0) break;
    }
    o[m[1]] = body.slice(i, j).trim(); i = j;
  }
  return o;
}
function value(v) {
  if (v.startsWith('mapOf(')) {
    const o = {}; const re = /(?:"([^"]+)"|ResourceType\.(\w+))\s+to\s+(-?\d+)/g; let m;
    while ((m = re.exec(v))) o[m[1] || m[2]] = +m[3];
    return o;
  }
  const obj = /^(PlayerHandicap|BossPhase)\(/.exec(v);
  if (obj) { const f = fields(inner(v, obj[1].length).body); return Object.fromEntries(Object.entries(f).map(([k, x]) => [k, value(x)])); }
  if (v === 'MAX_WALL') return 40;
  return JSON.parse(v);
}
// Objekt v ukázce zapisuje klíče map jako {"ATTACK": 1}; klíče polí soupeře bez uvozovek.
const lit = v => v && typeof v === 'object' ? '{' + Object.entries(v).map(([k, x]) => `"${k}": ${lit(x)}`).join(', ') + '}' : JSON.stringify(v);

const sim = [];   // totéž pro simulace v Node (tools/ai/kampan.js)
const locs = calls(data, 'CampaignLocation').map(l => {
  const f = fields(l.body);
  const skins = /\.map\s*\{\s*it\.copy\(([^)]*)\)/.exec(l.body);
  const common = skins ? fields(skins[1]) : {};
  const opponents = calls(l.body, 'CampaignOpponent').map(o => {
    const x = Object.assign(fields(o.body), common);
    const s = { lokace: value(f.id) };
    for (const k of ['id', 'name', 'isBoss', 'aiCastle', 'aiWall', 'aiMaxWall', 'aiStartMagic', 'aiStartAttack', 'aiStartStones', 'aiExtraMines', 'deckCardCounts', 'phase2', 'winTarget', 'aiWinTarget', 'aiStartHandSize', 'playerStartHandSize', 'playerHandicap']) if (x[k] !== undefined) s[k] = value(x[k]);
    sim.push(s);
    return '      {' + Object.entries(x).map(([k, v]) => `${k}:${lit(value(v))}`).join(',') + '}';
  });
  if (!opponents.length) throw new Error('Lokace bez soupeřů: ' + f.id);
  return `  {\n    id: ${f.id}, name: ${f.name}, emoji: ${f.emoji},\n    description: ${f.description},\n    opponents: [\n${opponents.join(',\n')}\n    ]\n  }`;
});

const raw = fs.readFileSync(HTML, 'utf8'); const crlf = raw.includes('\r\n'); const html = raw.replace(/\r\n/g, '\n');
const a = html.indexOf('const CAMPAIGN_LOCATIONS_RAW = ['); const b = html.indexOf('\n];', a);
if (a < 0 || b < 0) throw new Error('CAMPAIGN_LOCATIONS_RAW v deckbuilder.html nenalezeno');
const out = html.slice(0, a) + 'const CAMPAIGN_LOCATIONS_RAW = [\n' + locs.join(',\n') + html.slice(b);
fs.writeFileSync(HTML, crlf ? out.replace(/\n/g, '\r\n') : out);
const starter = value(/STARTER_DECK = (mapOf\([\s\S]*?\n\))/.exec(fs.readFileSync(DIR + 'StarterDeck.kt', 'utf8').replace(/\r\n/g, '\n').replace(/\/\/.*$/gm, ''))[1]);
fs.writeFileSync(process.cwd() + '/tools/ai/kampan_data.js', '// Vygenerováno: node tools/regen_deckbuilder_campaign.js\nmodule.exports=' + JSON.stringify({ starter, souperi: sim }) + ';\n');
console.log(`Lokací ${locs.length}, soupeřů ${calls(data, 'CampaignOpponent').length}`);
