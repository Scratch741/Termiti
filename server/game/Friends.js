'use strict';
/**
 * Přátelé, žádosti a blokování. Klíčem je ID účtu; ven jde jen kód, jméno a obrázek.
 *
 *   data/friends.json = { "<ID>": { friends: [ID], requests: [ID, kteří mě chtějí přidat], blocked: [ID] } }
 */
const fs   = require('fs');
const path = require('path');
const { codeOf, idOfCode, infoOf } = require('./Players');

const DATA = path.join(__dirname, '..', 'data');
const FILE = path.join(DATA, 'friends.json');
const MAX_FRIENDS = 100, MAX_REQUESTS = 50;

let data = {};
for (const f of [FILE, FILE + '.bak']) {
  if (!fs.existsSync(f)) continue;
  try { data = JSON.parse(fs.readFileSync(f, 'utf8')); break; }
  catch (e) {
    console.error(`[Přátelé] ${path.basename(f)} nejde načíst:`, e.message);
    try { fs.copyFileSync(f, `${f}.poskozeny-${Date.now()}`); } catch {}
  }
}

function save() {
  try {
    fs.mkdirSync(DATA, { recursive: true });
    const fd = fs.openSync(FILE + '.tmp', 'w');
    try { fs.writeSync(fd, JSON.stringify(data)); fs.fsyncSync(fd); } finally { fs.closeSync(fd); }
    if (fs.existsSync(FILE)) fs.copyFileSync(FILE, FILE + '.bak');
    fs.renameSync(FILE + '.tmp', FILE);
  } catch (e) { console.error('[Přátelé] Chyba ukládání:', e.message); }
}

const EMPTY = Object.freeze({ friends: [], requests: [], blocked: [] });
const get  = id => (Object.hasOwn(data, id) ? data[id] : EMPTY);
const edit = id => (Object.hasOwn(data, id) ? data[id] : (data[id] = { friends: [], requests: [], blocked: [] }));
const drop = (list, id) => { const i = list.indexOf(id); if (i >= 0) list.splice(i, 1); return i >= 0; };

const areFriends = (a, b) => get(a).friends.includes(b);
const friendsOf  = id => get(id).friends;

function link(a, b) {
  for (const [x, y] of [[a, b], [b, a]]) {
    const e = edit(x);
    drop(e.requests, y);
    if (!e.friends.includes(y)) e.friends.push(y);
  }
}

/**
 * Akce hráče [me] nad hráčem s kódem [code].
 * @returns {{ note: string, touched: string[] }} zpráva pro hráče a účty, kterým se seznam změnil
 */
function act(me, action, code) {
  const other = idOfCode(code);
  if (!other) return { note: 'NOT_FOUND', touched: [] };
  if (other === me) return { note: 'SELF', touched: [] };
  const mine = get(me), theirs = get(other);
  const done = note => { save(); return { note, touched: [me, other] }; };
  switch (action) {
    case 'add': {
      if (areFriends(me, other)) return { note: 'ALREADY', touched: [] };
      if (mine.friends.length >= MAX_FRIENDS) return { note: 'FULL', touched: [] };
      if (mine.blocked.includes(other)) drop(edit(me).blocked, other);   // přidáním se blokování ruší
      // Blokovaný se nedozví, že je blokovaný; plný soupeř se tváří stejně
      if (theirs.blocked.includes(me) || theirs.friends.length >= MAX_FRIENDS) return { note: 'SENT', touched: [me] };
      if (mine.requests.includes(other)) { link(me, other); return done('ADDED'); }
      if (!theirs.requests.includes(me)) {
        const r = edit(other).requests;
        r.push(me);
        if (r.length > MAX_REQUESTS) r.shift();
      }
      return done('SENT');
    }
    case 'accept':
      if (!mine.requests.includes(other)) return { note: 'NOT_FOUND', touched: [me] };
      if (mine.friends.length >= MAX_FRIENDS || theirs.friends.length >= MAX_FRIENDS) return { note: 'FULL', touched: [] };
      link(me, other);
      return done('ADDED');
    case 'decline':
      drop(edit(me).requests, other);
      return done('DECLINED');
    case 'remove':
      drop(edit(me).friends, other); drop(edit(other).friends, me);
      return done('REMOVED');
    case 'block': {
      const e = edit(me), o = edit(other);
      drop(e.friends, other); drop(o.friends, me);
      drop(e.requests, other); drop(o.requests, me);
      if (!e.blocked.includes(other)) e.blocked.push(other);
      return done('BLOCKED');
    }
    case 'unblock':
      drop(edit(me).blocked, other);
      return done('UNBLOCKED');
    default: return { note: 'NOT_FOUND', touched: [] };
  }
}

/** Seznam pro hráče. [statusOf] vrací 'online' | 'dnd' | 'playing' | 'offline' (starší hra dnd nezná → status online + dnd: true), [unread](já, přítel) počet nepřečtených zpráv. */
function listFor(id, statusOf, unread = () => 0) {
  const show = x => ({ code: codeOf(x), ...infoOf(x) });
  const known = list => list.filter(x => codeOf(x));
  const e = get(id), rank = { online: 0, playing: 1, offline: 2 };
  return {
    friends: known(e.friends).map(x => { const st = statusOf(x); return { ...show(x), ...(st === 'dnd' ? { status: 'online', dnd: true } : { status: st }), unread: unread(id, x) }; })
      .sort((a, b) => rank[a.status] - rank[b.status] || b.lastSeen - a.lastSeen),
    requests: known(e.requests).map(show),
    blocked:  known(e.blocked).map(show),
  };
}

/** Kolik hráčů si [id] zablokovalo (pro správce). */
const blockedBy = id => Object.values(data).filter(e => e.blocked?.includes(id)).length;

module.exports = { act, listFor, friendsOf, blockedBy, areFriends };
