'use strict';
/** Celý server přes síť (WebSocket + HTTP) na volném portu. Potřebuje balíček ws (npm install). */
const { test, before, after } = require('node:test');
const assert = require('node:assert/strict');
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

/** Výpadek: kód jiný než 1000 = hráč má lhůtu na návrat. */
const drop = c => c.ws.close(4000);

test('lhůta na návrat se počítá pro každou hru znovu', async () => {
  let a = await join('Ada');
  const b = await join('Bob');
  await match(a, b);
  drop(a);
  assert.equal((await b.next('OPPONENT_DISCONNECTED')).timeoutSec, 60);
  await sleep(2100);
  a = await join('Ada');
  await b.next('OPPONENT_RECONNECTED');

  // druhý výpadek ve STEJNÉ hře: počítá se jen čas, kdy hráč opravdu chyběl
  drop(a);
  assert.equal((await b.next('OPPONENT_DISCONNECTED')).timeoutSec, 60);
  a = await join('Ada');
  await b.next('OPPONENT_RECONNECTED');

  a.send({ type: 'GAME_ACTION', action: 'FORFEIT' });
  await a.next('GAME_OVER');
  await b.next('GAME_OVER');

  // nová hra ve stejném spojení = znovu plná lhůta
  await match(a, b);
  drop(a);
  assert.equal((await b.next('OPPONENT_DISCONNECTED')).timeoutSec, 60);
  b.send({ type: 'GAME_ACTION', action: 'FORFEIT' });
  await b.next('GAME_OVER');
});

test('vstup do lobby s rozehranou hrou vrátí hráče do ní i se soupeřem, i po změně přezdívky', async () => {
  let a = await join('Eva');
  const b = await join('Filip');
  assert.equal(a.welcome.inGame, false);
  const { found } = await match(a, b);
  drop(a);
  await b.next('TURN_PAUSED');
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

test('odkaz /?key= přihlásí správce i pro další stránky', async () => {
  const url = `http://127.0.0.1:${port}`;
  const res = await fetch(`${url}/?key=${KEY}`);
  const cookie = (res.headers.get('set-cookie') || '').split(';')[0];
  assert.equal(cookie, `termiti_admin=${KEY}`);
  for (const p of ['/admin', '/replays', '/crash-logs'])
    assert.equal((await fetch(url + p, { headers: { cookie } })).status, 200, p);
});

test('bez klíče nebo se špatným klíčem správa nejde', async () => {
  const url = `http://127.0.0.1:${port}`;
  assert.equal((await fetch(url + '/')).headers.get('set-cookie'), null);
  assert.equal((await fetch(url + '/?key=spatny')).headers.get('set-cookie'), null);
  assert.equal((await fetch(url + '/admin')).status, 403);
  assert.equal((await fetch(url + '/admin?key=spatny')).status, 403);
});
