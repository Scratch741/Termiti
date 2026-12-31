'use strict';
/**
 * Pevné kódy hráčů (#4821) a kontrola přezdívek.
 *
 * Hráče určuje ID účtu, přezdívka je jen zobrazené jméno: smí se měnit a může ji mít víc lidí.
 * Kód dostane účet při prvním připojení, je jedinečný a nemění se. ID účtu se nikomu neukazuje.
 *
 *   data/players.json   = { "<ID účtu>": { code, since, name, avatar, level, lastSeen } }
 *   data/bad_names.txt  = další zakázaná slova, jedno na řádek (nepovinné, platí hned)
 */
const fs     = require('fs');
const path   = require('path');
const crypto = require('crypto');

const DATA = path.join(__dirname, '..', 'data');
const FILE = path.join(DATA, 'players.json');

function load() {
  for (const f of [FILE, FILE + '.bak']) {
    if (!fs.existsSync(f)) continue;
    try {
      const d = JSON.parse(fs.readFileSync(f, 'utf8'));
      if (d && typeof d === 'object' && !Array.isArray(d)) return d;
    } catch (e) {
      console.error(`[Hráči] ${path.basename(f)} nejde načíst:`, e.message);
      try { fs.copyFileSync(f, `${f}.poskozeny-${Date.now()}`); } catch {}
    }
  }
  return {};
}
const data  = load();
const taken = new Map(Object.entries(data).map(([id, p]) => [p.code, id]));

function save() {
  try {
    fs.mkdirSync(DATA, { recursive: true });
    const fd = fs.openSync(FILE + '.tmp', 'w');
    try { fs.writeSync(fd, JSON.stringify(data, null, 1)); fs.fsyncSync(fd); } finally { fs.closeSync(fd); }
    if (fs.existsSync(FILE)) fs.copyFileSync(FILE, FILE + '.bak');
    fs.renameSync(FILE + '.tmp', FILE);
  } catch (e) { console.error('[Hráči] Chyba ukládání:', e.message); }
}

/** Kód hráče, nebo null, když ho ještě nemá. */
const codeOf = id => (Object.hasOwn(data, id) ? data[id].code : null);

/** Kód hráče; při prvním připojení ho přidělí. Čtyři číslice, víc až bude polovina kódů rozdaná. */
function ensureCode(id) {
  if (!id) return null;
  if (codeOf(id)) return codeOf(id);
  let low = 1000;
  while (taken.size * 2 > low * 9) low *= 10;
  let code;
  do code = crypto.randomInt(low, low * 10); while (taken.has(code));
  data[id] = { code, since: new Date().toISOString() };
  taken.set(code, id);
  save();
  return code;
}

/** Jak se hráč naposled ukázal – pro seznam přátel, když není online. */
const infoOf = id => {
  const p = Object.hasOwn(data, id) ? data[id] : {};
  return { name: p.name && nameAllowed(p.name) ? p.name : 'Hráč', avatar: p.avatar || 'player_icon_1', level: p.level || 1, lastSeen: Date.parse(p.lastSeen || p.since) || 0 };
};
let saveTimer = null;
/** Zapíše jméno, obrázek a čas; na disk nejvýš jednou za 5 s, o pár vteřin údajů nejde. */
function seen(id, { name, avatar, level } = {}) {
  if (!id || !Object.hasOwn(data, id)) return;
  const p = data[id];
  if (name) p.name = name;
  if (avatar) p.avatar = avatar;
  if (level) p.level = level;
  p.lastSeen = new Date().toISOString();
  if (!saveTimer) { saveTimer = setTimeout(() => { saveTimer = null; save(); }, 5000); saveTimer.unref(); }
}

/** ID účtu podle „#4821“ nebo „4821“. */
const idOfCode = text => { const m = /^#?(\d{4,9})$/.exec(String(text ?? '').trim()); return m ? taken.get(+m[1]) ?? null : null; };

// ── Nevhodné přezdívky ───────────────────────────────────────────────────────

/** Části slov bez diakritiky; hledají se kdekoli ve jméně. Krátká a dvojznačná slova patří do WORDS. */
const PARTS = ['kokot', 'kurv', 'zmrd', 'mrdk', 'mrdat', 'jeba', 'jebn', 'curak', 'hovn', 'debil', 'buzer', 'buzna', 'sracka', 'posran', 'vyser',
  'negr', 'cikan', 'hitler', 'heil', 'fuck', 'bitch', 'cunt', 'nigger', 'nigga', 'faggot', 'whore', 'asshole', 'pussy', 'retard', 'pedofil'];
const WORDS = ['pica', 'pico', 'cigan', 'sex', 'porn', 'porno', 'nazi', 'ss', 'dick', 'cock', 'slut', 'rape', 'fag', 'shit', 'prdel', 'cige', 'penis', 'vagina'];
/** Slušná slova, která obsahují zakázanou část. */
const FINE  = ['montenegr', 'negroni', 'scunthorpe'];
const plain = s => String(s).normalize('NFKD').replace(/[\u0300-\u036f]/g, '').toLowerCase().trim();
const lines = f => { try { return fs.readFileSync(f, 'utf8').split(/\r?\n/).filter(l => l && !l.startsWith('#')).map(plain).filter(w => w.length > 1); } catch { return []; } };
/** Veřejný seznam LDNOOBW (viz hlavička souboru) – jen celá slova, jinak by spadla i slušná jména. */
const LISTED = [...WORDS, ...lines(path.join(__dirname, 'bad_words.txt'))].map(w => ` ${w} `);
const LEET  = { 0: 'o', 1: 'i', 3: 'e', 4: 'a', 5: 's', 7: 't', '@': 'a', $: 's', '!': 'i' };

function nameAllowed(name) {
  const text = plain(name);
  const more = lines(path.join(DATA, 'bad_names.txt'));
  for (const v of [text, text.replace(/[013457@$!]/g, c => LEET[c])]) {
    const words = ` ${v.replace(/[^a-z]+/g, ' ').trim()} `;
    if (LISTED.some(w => words.includes(w))) return false;
    let run = v.replace(/[^a-z]/g, '');
    for (const f of FINE) run = run.replaceAll(f, '');
    const once = run.replace(/(.)\1+/g, '$1');   // „kokooot“
    if ([...PARTS, ...more].some(p => run.includes(p) || once.includes(p))) return false;
  }
  return true;
}

module.exports = { infoOf, seen, codeOf, ensureCode, idOfCode, nameAllowed };
