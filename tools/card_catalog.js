// Vygeneruje wiki/cards/catalog.md – výtah všech karet ze server/game/cards.js (zdroj pravdy)
// + české popisy z assets/lang/cs.json + poměry „efekt za 1 surovinu“ pro jednoduché karty.
// Spouštět z kořene repa: node tools/card_catalog.js   (po každé změně karet)
const fs = require('fs');
const ROOT = process.cwd();
const { ALL_CARDS } = require(ROOT + '/server/game/cards.js');
const cs = JSON.parse(fs.readFileSync(ROOT + '/app/src/main/assets/lang/cs.json', 'utf8')).cards;

const RES = { MAGIC: 'magie', ATTACK: 'útok', STONES: 'kámen', CHAOS: 'chaos' };
const TYPE_ORDER = ['ATTACK', 'MAGIC', 'STONES', 'CHAOS'];
const RAR = { COMMON: 'C', RARE: 'R', EPIC: 'E', LEGENDARY: 'L' };
const oneLine = s => (s || '').replace(/\n/g, ' ').replace(/\*\*/g, '').replace(/\s+/g, ' ').trim();

// ── Hodnota jednoduchých efektů (body) – stejné váhy jako hrubý odhad v AI ──────────
// Útok na hráče 1 = 1 b., přímo na hrad 1,3, krádež hradu 2 (−soupeř +já), hrad +1 = 1,1, hradby +1 = 0,7,
// surovina +1 = 0,5, krádež suroviny 0,9, odčerpání 0,4, důl +1 = 4,5, líz 3, combo +1,5.
const W = { AttackPlayer: 1, AttackCastle: 1.3, StealCastle: 2, BuildCastle: 1.1, BuildWall: 0.7, AttackWall: 0.5,
            AddResource: 0.5, StealResource: 0.9, DrainResource: 0.4, AddMine: 4.5, DrawCard: 3 };
function points(c) {
  let p = 0, simple = true;
  for (const e of c.effects) {
    if (W[e.type] === undefined) { simple = false; continue; }
    const a = e.type === 'AddMine' ? (e.amount || 1) : e.type === 'DrawCard' ? (e.count || 1) : (e.amount || 0);
    p += a * W[e.type];
  }
  if (c.isCombo) p += 1.5;
  return { p, simple: simple && c.effects.length > 0 };
}

const cards = ALL_CARDS.filter(c => !c.id.startsWith('T'));
const out = [];
out.push('# Katalog karet (výtah)');
out.push('');
out.push('> Generováno `node tools/card_catalog.js` ze `server/game/cards.js` + `assets/lang/cs.json`. **Neupravovat ručně** – po změně karet přegenerovat.');
out.push('> Před návrhem nové karty nebo změny balancu VŽDY porovnat s kartami stejné suroviny a ceny tady.');
out.push('');
out.push(`Karet: ${cards.length} (${TYPE_ORDER.map(t => `${RES[t]} ${cards.filter(c => c.costType === t).length}`).join(', ')}). ` +
         'Rarita: C obyčejná, R vzácná, E epická, L legendární. ⚡ = combo. „body“ = hrubý součet efektu (viz níže), jen u karet z jednoduchých efektů.');
out.push('');

// ── Poměry: body na 1 surovinu podle suroviny a ceny ───────────────────────────────
out.push('## Kolik efektu dá 1 surovina (jednoduché karty)');
out.push('');
out.push('Body = útok na hráče ×1, přímo hrad ×1,3, krádež hradu ×2, hrad +1 ×1,1, hradby +1 ×0,7, zboření hradeb ×0,5, surovina ×0,5, krádež suroviny ×0,9, odčerpání ×0,4, důl ×4,5, líz ×3, combo +1,5. Bez podmínek a zahození.');
out.push('');
out.push('| Surovina | cena 1–2 | 3–4 | 5–6 | 7–8 | 9+ |');
out.push('|---|---|---|---|---|---|');
const bands = [[1, 2], [3, 4], [5, 6], [7, 8], [9, 99]];
for (const t of TYPE_ORDER) {
  const row = bands.map(([a, b]) => {
    const xs = cards.filter(c => c.costType === t && !c.isPlaceholder && !c.isXCost && c.cost >= a && c.cost <= b)
      .map(c => ({ c, ...points(c) })).filter(x => x.simple && x.c.cost > 0);
    if (!xs.length) return '–';
    const r = xs.map(x => x.p / x.c.cost).sort((u, v) => u - v);
    return `${(r[Math.floor(r.length / 2)]).toFixed(1)} b./sur. (n=${xs.length})`;
  });
  out.push(`| ${RES[t]} | ${row.join(' | ')} |`);
}
out.push('');
out.push('Medián. Dražší karty dávají za surovinu víc (platí se i tah). Chaos se těží pomaleji, proto jeho karty dávají víc za kus.');
out.push('');

// ── Typické hodnoty čistých efektů ───────────────────────────────────────────
out.push('## Čisté efekty podle ceny');
out.push('');
const pure = (type) => cards.filter(c => !c.isPlaceholder && !c.isXCost && c.effects.length === 1 && c.effects[0].type === type && !(c.discardEffects || []).length);
for (const [type, label] of [['AttackPlayer', 'Zaútočí za N'], ['AttackCastle', 'Poškodí hrad −N'], ['BuildCastle', 'Hrad +N'], ['BuildWall', 'Hradby +N'], ['AddResource', 'Surovina +N']]) {
  const xs = pure(type);
  if (!xs.length) continue;
  out.push(`- **${label}:** ` + xs.sort((a, b) => a.cost - b.cost || a.costType.localeCompare(b.costType))
    .map(c => `${c.name} ${c.cost} ${RES[c.costType]}${c.isCombo ? '⚡' : ''} → ${c.effects[0].amount}`).join('; '));
}
out.push('');

// ── Všechny karty ──────────────────────────────────────────────────────────────
for (const t of TYPE_ORDER) {
  out.push(`## ${RES[t][0].toUpperCase() + RES[t].slice(1)}`);
  out.push('');
  out.push('| id | Karta | Cena | R | Popis | body |');
  out.push('|---|---|---|---|---|---|');
  for (const c of cards.filter(x => x.costType === t).sort((a, b) => a.cost - b.cost || a.id.localeCompare(b.id))) {
    const desc = oneLine(cs[c.id]?.desc) || '(bez popisu)';
    const pt = points(c);
    const tags = (c.isPlaceholder ? ' *(jen vložená)*' : '');
    out.push(`| ${c.id} | ${c.name}${c.isCombo ? ' ⚡' : ''}${tags} | ${c.isXCost ? 'X' : c.cost} | ${RAR[c.rarity] || '?'} | ${desc.replace(/\|/g, '/')} | ${pt.simple ? pt.p.toFixed(1) : ''} |`);
  }
  out.push('');
}
fs.writeFileSync(ROOT + '/wiki/cards/catalog.md', out.join('\n') + '\n');
console.log('wiki/cards/catalog.md: ' + cards.length + ' karet');
