'use strict';
/** Ověření účtu Google: server proti napodobenině Googlu na místním portu. */
const { test, before, after } = require('node:test');
const assert = require('node:assert/strict');
const fs     = require('fs');
const http   = require('http');
const net    = require('net');
const path   = require('path');
const { spawn } = require('child_process');
const { SRC, copyServer, removeCopy } = require('./helpers');

const dir = copyServer();
const sleep = ms => new Promise(r => setTimeout(r, ms));
const freePort = () => new Promise(r => {
  const s = net.createServer().listen(0, '127.0.0.1', () => { const p = s.address().port; s.close(() => r(p)); });
});
const sockets = [], used = new Set(), asked = [];
let srv, google, port, out = '';

before(async () => {
  // kód „kod-<hráč>-<cokoli>“ platí jednou
  google = http.createServer((req, res) => {
    let body = '';
    req.on('data', d => { body += d; });
    req.on('end', () => {
      const reply = (status, o) => { res.writeHead(status, { 'Content-Type': 'application/json' }); res.end(JSON.stringify(o)); };
      if (req.url === '/token') {
        const f = new URLSearchParams(body), code = f.get('code');
        asked.push(Object.fromEntries(f));
        if (!code.startsWith('kod-') || used.has(code)) return reply(400, { error: 'invalid_grant' });
        used.add(code);
        return reply(200, { access_token: 'tok-' + code.split('-')[1] });
      }
      reply(200, { player_id: req.headers.authorization.replace('Bearer tok-', '') });
    });
  });
  await new Promise(r => google.listen(0, '127.0.0.1', r));
  const g = `http://127.0.0.1:${google.address().port}`;
  port = await freePort();
  fs.mkdirSync(path.join(dir, 'data'), { recursive: true });
  fs.writeFileSync(path.join(dir, 'data', 'google_secret.txt'), 'tajne\n');
  fs.writeFileSync(path.join(dir, 'data', 'test_devices.txt'), 'muj-telefon\n');
  fs.writeFileSync(path.join(dir, 'data', 'ratings.json'), JSON.stringify({
    'stary-telefon': { name: 'Ada', lastSeen: '', modes: { normal: { rating: 1250, wins: 10, losses: 0, draws: 0, games: 10 } } } }));
  const NODE_PATH = [path.join(SRC, 'node_modules'), process.env.NODE_PATH].filter(Boolean).join(path.delimiter);
  srv = spawn(process.execPath, [path.join(dir, 'server.js')], { env: { ...process.env, PORT: String(port), ADMIN_KEY: 'k', NODE_PATH,
    MAX_CONN_PER_IP: '100', MAX_NEW_CONN_PER_MIN: '1000', GOOGLE_TOKEN_URL: g + '/token', GOOGLE_VERIFY_URL: g + '/verify' } });
  srv.stdout.on('data', d => { out += d; });
  srv.stderr.on('data', d => { out += d; });
  for (let i = 0; i < 100 && srv.exitCode === null; i++) {
    try { await fetch(`http://127.0.0.1:${port}/time`); return; } catch (_) { await sleep(100); }
  }
  throw new Error('Server nenaběhl:\n' + out);
});

after(async () => {
  for (const ws of sockets) ws.close();
  google.closeAllConnections?.(); google.close();
  if (srv && srv.exitCode === null) { const end = new Promise(r => srv.once('exit', r)); srv.kill(); await end; }
  removeCopy(dir);
});

/** Pošle JOIN a vrátí první odpověď (WELCOME nebo ERROR). */
async function join(name, extra = {}, keep = false) {
  const ws = new WebSocket(`ws://127.0.0.1:${port}/lobby`);
  sockets.push(ws);
  await new Promise((ok, bad) => { ws.onopen = ok; ws.onerror = bad; });
  const answer = new Promise((ok, bad) => {
    setTimeout(() => bad(new Error('bez odpovědi\n' + out)), 5000).unref();
    ws.onmessage = e => { const m = JSON.parse(e.data); if (m.type === 'WELCOME' || m.type === 'ERROR') ok(m); };
  });
  ws.send(JSON.stringify({ type: 'JOIN', protocolVersion: 1, name, deviceId: 'dev-' + name, ...extra }));
  const m = await answer;
  if (keep) return { m, ws };
  ws.close();
  await sleep(50);
  return m;
}

test('bez účtu, s vymyšleným kódem ani s cizím ID účtu se online hrát nedá', async () => {
  assert.equal((await join('Bez uctu')).code, 'AUTH_REQUIRED');
  assert.equal((await join('Podvodnik', { deviceId: 'g:Ada' })).code, 'AUTH_REQUIRED');
  assert.equal((await join('Vymysl', { authCode: 'nesmysl' })).code, 'AUTH_FAILED');
  assert.ok(!out.includes('tajne') && !out.includes('nesmysl'), 'tajný klíč ani kód nepatří do logu');
});

test('ověřený hráč dostane své hodnocení i propustku; kód platí jen jednou', async () => {
  const a = await join('Ada', { deviceId: 'stary-telefon', authCode: 'kod-Ada-1' });
  assert.equal(a.type, 'WELCOME');
  assert.equal(a.ratings.normal.rating, 1250);            // převedeno ze zařízení na účet
  assert.equal(asked.at(-1).client_secret, 'tajne');
  assert.equal(asked.at(-1).grant_type, 'authorization_code');
  assert.equal((await join('Ada', { authCode: 'kod-Ada-1' })).code, 'AUTH_FAILED');
  const again = await join('Ada', { deviceId: 'novy-telefon', authPass: a.auth });
  assert.equal(again.ratings.normal.rating, 1250);        // nový telefon, stejný účet
  assert.equal((await join('Cizi', { deviceId: 'stary-telefon', authCode: 'kod-Cizi-1' })).ratings.normal, undefined);
});

test('upravená propustka neplatí', async () => {
  const { auth } = await join('Eva', { authCode: 'kod-Eva-1' });
  const [, mac] = auth.split('.');
  const body = Buffer.from(JSON.stringify({ a: 'g:Ada', exp: Date.now() + 1e6 })).toString('base64url');
  assert.equal((await join('Eva', { authPass: `${body}.${mac}` })).code, 'AUTH_REQUIRED');
});

test('povolené testovací zařízení hraje bez účtu', async () => {
  const m = await join('Tester', { deviceId: 'muj-telefon' });
  assert.equal(m.type, 'WELCOME');
  assert.equal(m.auth, undefined);
});

test('dva účty smí mít stejné jméno, kód mají různý a při změně jména zůstává', async () => {
  const a = await join('Dvojnik', { authCode: 'kod-Prvni-1' }, true);
  const b = await join('Dvojnik', { authCode: 'kod-Druhy-1' }, true);
  assert.equal(a.m.type, 'WELCOME');
  assert.equal(b.m.type, 'WELCOME');
  assert.ok(a.m.code >= 1000 && b.m.code >= 1000 && a.m.code !== b.m.code);
  a.ws.close(); b.ws.close(); await sleep(50);
  assert.equal((await join('Jine jmeno', { authCode: 'kod-Prvni-2' })).code, a.m.code);
});

test('stejný účet na druhém telefonu: první dostane REPLACED a spojení skončí kódem 1000', async () => {
  const a = await join('Doma', { authCode: 'kod-Dva-1' }, true);
  const msgs = [];
  a.ws.onmessage = e => msgs.push(JSON.parse(e.data));
  const closed = new Promise(r => { a.ws.onclose = e => r(e.code); });
  assert.equal((await join('Venku', { deviceId: 'jiny', authCode: 'kod-Dva-2' })).type, 'WELCOME');
  assert.equal(await closed, 1000);
  assert.ok(msgs.some(m => m.code === 'REPLACED'));
});

test('žebříček ukazuje nové jméno a kód, ID účtu ne', async () => {
  const me = await join('Nova Ada', { authCode: 'kod-Ada-9' });
  const body = await (await fetch(`http://127.0.0.1:${port}/leaderboard?mode=normal&limit=7`)).text();
  const row = JSON.parse(body).players.find(p => p.code === me.code);
  assert.equal(row.name, 'Nova Ada');
  assert.equal(row.rating, 1250);
  assert.ok(!body.includes('g:'));
});

test('ban podle kódu platí pro účet i po změně jména, jmenovec hraje dál', async () => {
  const bad = await join('Zlobil', { authCode: 'kod-Zly-1' });
  const act = b => fetch(`http://127.0.0.1:${port}/admin/action?key=k`, { method: 'POST', redirect: 'manual', body: new URLSearchParams(b) });
  const res = await act({ action: 'ban', name: '#' + bad.code });
  assert.ok(res.headers.get('location').includes('ok='), res.headers.get('location'));
  assert.equal((await join('Hodny', { authCode: 'kod-Zly-2' })).code, 'BANNED');
  assert.equal((await join('Zlobil', { authCode: 'kod-Jiny-1' })).type, 'WELCOME');
  assert.ok((await act({ action: 'ban', name: '#999999999' })).headers.get('location').includes('err='));
});

test('nevhodné přezdívky neprojdou, slušné ano', async () => {
  assert.equal((await join('K0K0T', { authCode: 'kod-Spr-1' })).code, 'NAME_NOT_ALLOWED');
  const { nameAllowed } = require(path.join(dir, 'game', 'Players'));
  for (const n of ['kokooot', 'Čurák', 'x_FUCK_x', 'k u r v a', 'píča', 'negrmaňaaěéćčnňň', 'n1gger', 'Kunda 5', 'big tits', 'držka']) assert.equal(nameAllowed(n), false, n);
  for (const n of ['Scratchzzzzz', 'Týnulína', 'Picard', 'Montenegro', 'Sussex', 'Kurt', 'Peacock', 'xx Drak xx', 'Assassin', 'Kundalini', 'Hloubal', 'Classic', 'Tynulina 1']) assert.equal(nameAllowed(n), true, n);
});
