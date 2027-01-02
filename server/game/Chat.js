'use strict';
/**
 * Zprávy mezi přáteli. Klíčem je dvojice ID účtů; ven jde jen kód hráče.
 *
 *   data/chat.json    = { talks: { "<ID>|<ID>": { seq, msgs: [{ n, from, at, text, raw? }], read: { "<ID>": n } } }, rules: { "<ID>": ms } }
 *   data/reports.json = [{ id, at, by, who, reason, done?, msgs: [{ from, at, text }] }]   (nahlášené rozhovory pro správce; done = vyřízeno)
 *
 * text = sprostá slova s hvězdičkami, raw = původní znění (jen když se liší); co ukázat, řídí filtr v nastavení hry.
 * Rozhovor drží posledních KEEP zpráv, nejdéle DAYS dní; nahlášení REPORT_DAYS dní.
 */
const fs     = require('fs');
const path   = require('path');
const crypto = require('crypto');
const { nameAllowed } = require('./Players');

const DATA = path.join(__dirname, '..', 'data');
const FILE = path.join(DATA, 'chat.json');
const REPORTS = path.join(DATA, 'reports.json');
const KEEP = 50, DAYS = 30, REPORT_DAYS = 90, MAX_LEN = 200, MAX_REPORTS = 500, DAY = 86_400_000;

function load(file, fallback, ok) {
  for (const f of [file, file + '.bak']) {
    if (!fs.existsSync(f)) continue;
    try { const d = JSON.parse(fs.readFileSync(f, 'utf8')); if (ok(d)) return d; throw new Error('jiný tvar'); }
    catch (e) {
      console.error(`[Chat] ${path.basename(f)} nejde načíst:`, e.message);
      try { fs.copyFileSync(f, `${f}.poskozeny-${Date.now()}`); } catch {}
    }
  }
  return fallback;
}
function write(file, d) {
  try {
    fs.mkdirSync(DATA, { recursive: true });
    const fd = fs.openSync(file + '.tmp', 'w');
    try { fs.writeSync(fd, JSON.stringify(d)); fs.fsyncSync(fd); } finally { fs.closeSync(fd); }
    if (fs.existsSync(file)) fs.copyFileSync(file, file + '.bak');
    fs.renameSync(file + '.tmp', file);
  } catch (e) { console.error('[Chat] Chyba ukládání:', e.message); }
}

const data = load(FILE, { talks: {}, rules: {} }, d => d && d.talks && d.rules);
let reports = load(REPORTS, [], Array.isArray);

// Psaní se sbírá, ať se celý soubor nezapisuje po každé zprávě; při vypnutí serveru se zapíše hned (flush).
let timer = null;
function save() { if (!timer) { timer = setTimeout(flush, 2000); timer.unref?.(); } }
function flush() { if (!timer) return; clearTimeout(timer); timer = null; write(FILE, data); }

const keyOf = (a, b) => (a < b ? `${a}|${b}` : `${b}|${a}`);
const talkOf = (a, b) => { const k = keyOf(a, b); return Object.hasOwn(data.talks, k) ? data.talks[k] : null; };

/** Smaže staré zprávy, prázdné rozhovory a stará nahlášení. */
function clean(now = Date.now()) {
  for (const [k, t] of Object.entries(data.talks)) {
    const live = t.msgs.filter(m => now - m.at < DAYS * DAY);
    if (live.length !== t.msgs.length) { t.msgs = live; save(); }
    if (!live.length) { delete data.talks[k]; save(); }
  }
  const keep = reports.filter(r => now - r.at < REPORT_DAYS * DAY);
  if (keep.length !== reports.length) { reports = keep; write(REPORTS, reports); }
}
clean();

/** Sprostá slova nahradí hvězdičkami, zbytek zprávy nechá. */
function censor(text) {
  return text.split(/(\s+)/).map(w => (/\p{L}/u.test(w) && !nameAllowed(w) ? w.replace(/[\p{L}\p{N}@$]/gu, '*') : w)).join('');
}
const tidy = text => [...String(text ?? '').replace(/[\x00-\x1F\x7F\u200B-\u200F\u202A-\u202E\u2060-\u2069]+/g, ' ').replace(/\s+/g, ' ').trim()].slice(0, MAX_LEN).join('');

const agreed = id => Object.hasOwn(data.rules, id);
function agree(id) { data.rules[id] = Date.now(); save(); }

/** @returns zpráva, nebo null (prázdný text) */
function add(from, to, raw) {
  const plain = tidy(raw), text = censor(plain);
  if (!text) return null;
  const k = keyOf(from, to);
  const t = talkOf(from, to) ?? (data.talks[k] = { seq: 0, msgs: [], read: {} });
  const m = { n: ++t.seq, from, at: Date.now(), text, ...(plain !== text && { raw: plain }) };
  t.msgs.push(m);
  if (t.msgs.length > KEEP) t.msgs.splice(0, t.msgs.length - KEEP);
  t.read[from] = m.n;
  save();
  return m;
}
/** Zpráva tak, jak ji vidí [me]. */
const view = (m, me) => ({ n: m.n, mine: m.from === me, at: m.at, text: m.text, ...(m.raw && { raw: m.raw }) });
const list = (me, other) => (talkOf(me, other)?.msgs ?? []).filter(m => Date.now() - m.at < DAYS * DAY).map(m => view(m, me));

function unread(me, other) {
  const t = talkOf(me, other);
  return t ? t.msgs.filter(m => m.from !== me && m.n > (t.read[me] ?? 0)).length : 0;
}
/** @returns true, když bylo co označit */
function markRead(me, other) {
  const t = talkOf(me, other);
  if (!t || (t.read[me] ?? 0) >= t.seq) return false;
  t.read[me] = t.seq;
  save();
  return true;
}

/** Důvody, které nabízí hra (ChatScreen.kt); starší verze důvod neposílá → null. */
const REASONS = new Set(['INSULT', 'THREAT', 'HARASS', 'SPAM', 'SCAM', 'OTHER']);
/** Nahlásí rozhovor správci i s jeho obsahem v původním znění. Stejný rozhovor od stejného hráče se jen obnoví. */
function report(by, who, reason) {
  const msgs = (talkOf(by, who)?.msgs ?? []).filter(m => Date.now() - m.at < DAYS * DAY).map(({ from, at, text, raw }) => ({ from, at, text: raw ?? text }));
  if (!msgs.some(m => m.from === who)) return false;
  reports = reports.filter(r => !(r.by === by && r.who === who && !r.done));
  reports.push({ id: crypto.randomBytes(6).toString('hex'), at: Date.now(), by, who, reason: REASONS.has(reason) ? reason : null, msgs });
  if (reports.length > MAX_REPORTS) reports.splice(Math.max(0, reports.findIndex(r => r.done)), 1);   // nejdřív vyřízená
  write(REPORTS, reports);
  return true;
}
/** Nevyřízená nahlášení. Vyřízená zůstanou v historii hráče, než jim projde doba uložení. */
const listReports = () => reports.filter(r => !r.done);
/** Vyřízená nahlášení od naposledy vyřízeného. */
const doneReports = () => reports.filter(r => r.done).sort((a, b) => b.done - a.done);
const reportsOf = id => reports.filter(r => r.who === id || r.by === id);
function closeReport(id) {
  const r = listReports().find(x => x.id === id);
  if (!r) return false;
  r.done = Date.now();
  write(REPORTS, reports);
  return true;
}

module.exports = { add, view, list, unread, markRead, agreed, agree, report, listReports, doneReports, reportsOf, closeReport, clean, censor, flush };
