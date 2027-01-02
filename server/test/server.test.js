'use strict';
/** Celý server přes síť (WebSocket + HTTP) na volném portu. Potřebuje balíček ws (npm install). */
const { test, before, after } = require('node:test');
const assert = require('node:assert/strict');
const fs     = require('fs');
const net    = require('net');
const path   = require('path');
const { spawn } = require('child_process');
const { SRC, copyServer, removeCopy } = require('./helpers');

const KEY = 'test-klic';
const dir = copyServer();
const sockets = [];
let srv, port;

const sleep = ms => new Promise(r => setTimeout(r, ms));
const freePort = () => new Promise(r => {
  const s = net.createServer().listen(0, '127.0.0.1', () => { const p = s.address().port; s.close(() => r(p)); });
});

before(async () => {
  port = await freePort();
  // kopie leží mimo repozitář → modul ws se hledá přes NODE_PATH
  const NODE_PATH = [path.join(SRC, 'node_modules'), process.env.NODE_PATH].filter(Boolean).join(path.delimiter);
  srv = spawn(process.execPath, [path.join(dir, 'server.js')],
    { env: { ...process.env, PORT: String(port), ADMIN_KEY: KEY, NODE_PATH, MAX_CONN_PER_IP: '100', MAX_NEW_CONN_PER_MIN: '1000' } });
  let out = '';
  srv.stdout.on('data', d => { out += d; });
  srv.stderr.on('data', d => { out += d; });
  for (let i = 0; i < 100; i++) {
    if (srv.exitCode !== null) break;
    try { await fetch(`http://127.0.0.1:${port}/time`); return; } catch (_) { await sleep(100); }
  }
  throw new Error('Server nenaběhl:\n' + out);
});

after(async () => {
  for (const c of sockets) c.ws.close();
  if (srv && srv.exitCode === null) { const end = new Promise(r => srv.once('exit', r)); srv.kill(); await end; }
  removeCopy(dir);
});

/** Klient: zprávy se sbírají, next() čeká na první dosud nepřečtenou daného typu. */
async function join(name, extra = {}) {
  const ws = new WebSocket(`ws://127.0.0.1:${port}/lobby`);
  const c = { ws, name, inbox: [], send: m => ws.send(JSON.stringify(m)) };
  c.next = async (type, ms = 5000) => {
    for (const end = Date.now() + ms; Date.now() < end; await sleep(10)) {
      const i = c.inbox.findIndex(m => m.type === type);
      if (i !== -1) return c.inbox.splice(i, 1)[0];
    }
    throw new Error(`${name}: nepřišlo ${type}, čekají ${c.inbox.map(m => m.type)}`);
  };
  ws.onmessage = e => c.inbox.push(JSON.parse(e.data));
  sockets.push(c);
  await new Promise((ok, bad) => { ws.onopen = ok; ws.onerror = bad; });
  c.send({ type: 'JOIN', protocolVersion: 1, name, deviceId: 'dev-' + name, ...extra });
  c.welcome = await c.next('WELCOME');
  return c;
}

async function match(...clients) {
  for (const c of clients) { c.inbox.length = 0; c.send({ type: 'QUEUE_JOIN', mode: 'super_random' }); }
  const found = [];
  for (const c of clients) found.push(await c.next('MATCH_FOUND'));
  for (const c of clients) c.send({ type: 'MULLIGAN_DONE', returnIds: [] });
  const states = [];
  for (const c of clients) states.push(await c.next('GAME_STATE'));
  return { found, states };
}

/** Výpadek: kód jiný než 1000 = hráč se může vrátit. */
const drop = c => c.ws.close(4000);

test('výpadek hru nezastaví, hráč se může vrátit a po konci hry je přezdívka zase volná', async () => {
  let a = await join('Ada');
  const b = await join('Bob');
  await match(a, b);
  drop(a);
  assert.equal((await b.next('OPPONENT_AWAY')).missed, 0);
  a = await join('Ada');
  await b.next('OPPONENT_RECONNECTED');
  drop(a);
  await b.next('OPPONENT_AWAY');
  b.send({ type: 'GAME_ACTION', action: 'FORFEIT' });
  await b.next('GAME_OVER');
  a = await join('Ada', { deviceId: 'jine-zarizeni' });
  assert.equal(a.welcome.inGame, false);
});

test('vstup do lobby s rozehranou hrou vrátí hráče do ní i se soupeřem, i po změně přezdívky', async () => {
  let a = await join('Eva');
  const b = await join('Filip');
  assert.equal(a.welcome.inGame, false);
  const { found } = await match(a, b);
  drop(a);
  await b.next('OPPONENT_AWAY');
  a = await join('Eva Nova', { deviceId: 'dev-Eva' });
  assert.equal(a.welcome.inGame, true);
  const r = await a.next('GAME_RESUME');
  assert.equal(r.gameId, found[0].gameId);
  assert.equal(r.opponentName, 'Filip');
  assert.ok((await a.next('GAME_STATE')).myState.hand.length > 0);
  await b.next('OPPONENT_RECONNECTED');
  a.send({ type: 'GAME_ACTION', gameId: 'neni', action: 'END_TURN' });
  assert.equal((await a.next('GAME_ERROR')).code, 'GAME_GONE');
  a.send({ type: 'GAME_ACTION', action: 'FORFEIT' });
  await b.next('GAME_OVER');
});

test('výsledek hry čeká na potvrzení a po něm už nepřijde', async () => {
  let a = await join('Hana', { resultAck: true });
  const b = await join('Ivan', { resultAck: true });
  const { found } = await match(a, b);
  drop(a);
  await b.next('OPPONENT_AWAY');
  b.send({ type: 'GAME_ACTION', action: 'FORFEIT' });
  await b.next('GAME_OVER');
  const rating = [];
  for (let i = 0; i < 2; i++) {           // appka zavřená dřív, než výsledek zpracovala → přijde znovu
    a = await join('Hana', { resultAck: true });
    assert.equal(a.welcome.inGame, false);
    assert.equal((await a.next('GAME_RESUME')).opponentName, 'Ivan');
    await a.next('GAME_STATE');
    const over = await a.next('GAME_OVER');
    assert.equal(over.gameId, found[0].gameId);
    assert.equal(over.youWin, true);
    rating.push(a.welcome.ratings.super_random.rating, a.welcome.ratings.super_random.wins);
    if (i === 0) { a.send({ type: 'RESULT_ACK', gameId: 'jina-hra' }); await sleep(50); }
    else { a.send({ type: 'RESULT_ACK', gameId: over.gameId }); await sleep(50); }
    drop(a); await sleep(50);
  }
  assert.deepEqual(rating.slice(0, 2), rating.slice(2));   // rating se nepočítá znovu
  a = await join('Hana', { resultAck: true });
  await assert.rejects(a.next('GAME_OVER', 300));
});

test('starší appka dostane jen nedoručený výsledek a jen jednou', async () => {
  let a = await join('Jana');
  const b = await join('Karel');
  await match(a, b);
  drop(a);
  await b.next('OPPONENT_AWAY');
  b.send({ type: 'GAME_ACTION', action: 'FORFEIT' });
  await b.next('GAME_OVER');
  a = await join('Jana');
  assert.equal((await a.next('GAME_OVER')).youWin, true);
  drop(a); await sleep(50);
  a = await join('Jana');
  await assert.rejects(a.next('GAME_OVER', 300));
  drop(b); await sleep(50);
  await assert.rejects((await join('Karel')).next('GAME_OVER', 300));   // tomu výsledek přišel hned
});

test('stejná pasivní schopnost se započítá jen jednou', async () => {
  const c = await join('Cyril', { activeAbilities: ['extra_castle', 'extra_castle'] });
  const d = await join('Dana', { activeAbilities: ['extra_wall', 'extra_wall', 'extra_castle'] });
  const { found, states } = await match(c, d);
  assert.deepEqual(found[1].opponentActiveAbilities, ['extra_castle']);
  assert.deepEqual(found[0].opponentActiveAbilities, ['extra_wall', 'extra_castle']);
  assert.equal(states[0].myState.castleHP, 35);
  assert.equal(states[1].myState.wallHP, 20);   // základ 15 + 5
  c.send({ type: 'GAME_ACTION', action: 'FORFEIT' });
  await d.next('GAME_OVER');
});

const login = (key, next = '/replays') => fetch(`http://127.0.0.1:${port}/admin/login`, { method: 'POST', redirect: 'manual', body: new URLSearchParams({ key, next }) });

test('přihlášení formulářem platí i pro další stránky a vrací jen na tento web', async () => {
  const url = `http://127.0.0.1:${port}`;
  const res = await login(KEY), set = res.headers.get('set-cookie') || '', cookie = set.split(';')[0];
  assert.equal(cookie, `termiti_admin=${KEY}`);
  assert.ok(/; Secure/.test(set) && /; HttpOnly/.test(set) && /SameSite=Strict/.test(set), set);
  assert.deepEqual([res.status, res.headers.get('location')], [303, '/replays']);
  for (const bad of ['//zly.example', '/\\zly.example', 'https://zly.example', ''])
    assert.equal((await login(KEY, bad)).headers.get('location'), '/admin', bad);
  for (const p of ['/admin', '/replays', '/crash-logs'])
    assert.equal((await fetch(url + p, { headers: { cookie } })).status, 200, p);
});

test('správce zkopíruje balíčky ze záznamu Constructed, veřejný záznam je neukáže', async () => {
  const { deckCode } = require('../game/ReplayViewer');
  assert.equal(deckCode({ C49: 2, '001': 3, 200: 1 }), 'DM1-00132001C492OI');   // totéž v DeckCodeTest.kt
  const ids = require('../game/cards').ALL_CARDS.filter(c => c.maxCopies >= 3 && !c.isPlaceholder && !c.effects.some(x => x.type === 'TrapOnDraw')).slice(0, 10).flatMap(c => [c.id, c.id, c.id]);
  const e = await join('Emil'), f = await join('Fany');
  for (const c of [e, f]) c.send({ type: 'QUEUE_JOIN', mode: 'normal', deckIds: ids });
  const { gameId } = await e.next('MATCH_FOUND');
  for (const c of [e, f]) c.send({ type: 'MULLIGAN_DONE', returnIds: [] });
  await e.next('GAME_STATE');
  e.send({ type: 'GAME_ACTION', action: 'FORFEIT' });
  await f.next('GAME_OVER'); await sleep(100);
  const url = `http://127.0.0.1:${port}`, code = deckCode(Object.fromEntries(ids.map(id => [id, 3])));
  const list = await (await fetch(`${url}/replays`, { headers: { cookie: `termiti_admin=${KEY}` } })).text();
  assert.ok(list.includes(`data-deck="Emil\n${code}"`) && list.includes(`data-deck="Fany\n${code}"`));
  assert.match(list, /\d{1,2}\. \d{1,2}\. \d{4}<br>\d{1,2}:\d{2}/);
  const open = await (await fetch(`${url}/replay-data?id=${gameId}`)).json();
  assert.equal(open.find(x => x.event === 'game_start').playerA.deck, undefined);
});

test('bez klíče nebo se špatným klíčem správa nejde', async () => {
  const url = `http://127.0.0.1:${port}`;
  assert.equal((await fetch(url + '/')).headers.get('set-cookie'), null);
  for (const key of ['spatny', '']) {
    const r = await login(key);
    assert.deepEqual([r.status, r.headers.get('set-cookie')], [403, null], key);
  }
  for (const cookie of ['termiti_admin=', 'termiti_admin=%zz', 'termiti_admin=spatny'])
    assert.equal((await fetch(url + '/admin', { headers: { cookie } })).status, 403, cookie);
  assert.equal((await fetch(url + '/admin')).status, 403);
  assert.equal((await fetch(url + `/admin?key=${KEY}`)).status, 403);
});

test('prázdný klíč nikoho nepustí: server si vyrobí nový a do logu ho nevypíše', async () => {
  const d = copyServer(), file = path.join(d, 'data', 'admin_key.txt');
  fs.mkdirSync(path.dirname(file), { recursive: true }); fs.writeFileSync(file, '\n');
  const s = spawn(process.execPath, [path.join(d, 'server.js')], { env: { ...process.env, PORT: String(port + 1), ADMIN_KEY: ' ', NODE_PATH: [path.join(SRC, 'node_modules'), process.env.NODE_PATH].filter(Boolean).join(path.delimiter) } });
  let out = ''; s.stdout.on('data', x => { out += x; }); s.stderr.on('data', x => { out += x; });
  try {
    for (let i = 0; i < 50 && !out.includes('HTML stats'); i++) await sleep(100);
    const key = fs.readFileSync(file, 'utf8').trim();
    assert.ok(key.length >= 20 && !out.includes(key));
    assert.equal((await fetch(`http://127.0.0.1:${port + 1}/admin`, { headers: { cookie: 'termiti_admin=' } })).status, 403);
  } finally { const end = new Promise(r => s.once('exit', r)); s.kill(); await end; removeCopy(d); }
});

test('zásady soukromí: bez kontaktu se neukážou, s ním mají obě řeči a kontakt je ošetřený', () => {
  const { buildPrivacyHtml } = require('../game/Privacy');
  assert.equal(buildPrivacyHtml(''), null);
  const html = buildPrivacyHtml('a<b@example.com');
  assert.match(html, /Ochrana soukromí/); assert.match(html, /Privacy policy/); assert.ok(!html.includes('a<b'));
});
