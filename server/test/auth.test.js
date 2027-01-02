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
    'stary-telefon': { name: 'Ada', lastSeen: '', modes: { normal: { rating: 1250, wins: 10, losses: 0, draws: 0, games: 10 } } },
    'davny-telefon': { name: 'Pradavny', lastSeen: '', modes: { normal: { rating: 1900, wins: 40, losses: 0, draws: 0, games: 40 } } } }));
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

const ADM = { cookie: 'termiti_admin=k' };   // přihlášený správce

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
  const act = b => fetch(`http://127.0.0.1:${port}/admin/action`, { headers: ADM, method: 'POST', redirect: 'manual', body: new URLSearchParams(b) });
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

// ── Přátelé ──────────────────────────────────────────────────────────────────

/** Spojení se seznamem přátel; next(typ) čeká na zprávu, list(podmínka) na seznam, který jí vyhoví. */
async function link(who, extra = {}) {
  const ws = new WebSocket(`ws://127.0.0.1:${port}/lobby`);
  sockets.push(ws);
  await new Promise((ok, bad) => { ws.onopen = ok; ws.onerror = bad; });
  const inbox = [];
  ws.onmessage = e => inbox.push(JSON.parse(e.data));
  const c = { ws, inbox, send: m => ws.send(JSON.stringify(m)) };
  c.next = async (type, ok = () => true) => {
    for (const end = Date.now() + 4000; Date.now() < end; await sleep(10)) {
      const i = inbox.findIndex(m => m.type === type && ok(m));
      if (i !== -1) return inbox.splice(i, 1)[0];
    }
    throw new Error(`${who}: nepřišlo ${type}, čeká ${JSON.stringify(inbox).slice(0, 400)}`);
  };
  c.act = async (action, code) => { c.send({ type: 'FRIEND', action, code }); return (await c.next('FRIEND_NOTE')).note; };
  c.send({ type: 'FRIENDS_JOIN', name: who, avatar: 'player_icon_3', level: 4, deviceId: 'tel-' + who, authCode: `kod-${who}-${Math.random()}`, ...extra });
  c.hello = await c.next('FRIENDS_OK');
  c.pass = c.hello.auth;
  c.list = await c.next('FRIENDS');
  c.code = c.list.code;
  return c;
}
/** Dva přátelé připojení k serveru. */
async function pair(x, y) {
  const a = await link(x), b = await link(y);
  assert.equal(await a.act('add', '#' + b.code), 'SENT');
  assert.equal(await b.act('accept', a.code), 'ADDED');
  await a.next('FRIENDS', m => m.friends.some(f => f.code === b.code));
  return [a, b];
}

test('přátelé: žádost, přijetí, stav online a odebrání; ID účtu ven nejde', async () => {
  const a = await link('Pavla'), b = await link('Quido');
  assert.equal(await a.act('add', '9'), 'NOT_FOUND');
  assert.equal(await a.act('add', a.code), 'SELF');
  assert.equal(await a.act('add', '#' + b.code), 'SENT');
  const req = await b.next('FRIENDS', m => m.requests.length === 1);
  assert.deepEqual([req.requests[0].name, req.requests[0].code, req.friends.length], ['Pavla', a.code, 0]);
  assert.ok(!JSON.stringify(req).includes('g:'));
  assert.equal(await b.act('accept', a.code), 'ADDED');
  assert.equal((await a.next('FRIENDS', m => m.friends.length === 1)).friends[0].status, 'online');
  b.send({ type: 'FRIENDS_STATUS', busy: true });
  await a.next('FRIENDS', m => m.friends[0]?.status === 'playing');
  b.ws.close();
  await a.next('FRIENDS', m => m.friends[0]?.status === 'offline');
  assert.equal(await a.act('remove', b.code), 'REMOVED');
  await a.next('FRIENDS', m => m.friends.length === 0);
});

test('zablokovaný hráč se to nedozví a žádost nedorazí', async () => {
  const a = await link('Radek'), b = await link('Sona');
  assert.equal(await b.act('block', a.code), 'BLOCKED');
  assert.equal(await a.act('add', b.code), 'SENT');
  await sleep(400);
  assert.ok(!b.inbox.some(m => m.type === 'FRIENDS' && m.requests.length));
  a.send({ type: 'INVITE', code: b.code });
  assert.equal((await a.next('INVITE_END')).reason, 'OFFLINE');
});

test('výzva: přijetí spustí zápas bez ratingu, cizí do místnosti nesmí', async () => {
  const [a, b] = await pair('Tom', 'Uma');
  a.send({ type: 'INVITE', code: b.code, mode: 'super_random' });
  const inv = await b.next('INVITE');
  assert.deepEqual([inv.from.name, inv.mode], ['Tom', 'super_random']);
  b.send({ type: 'INVITE_ANSWER', id: inv.id, accept: true });
  const { room } = await a.next('ROOM_READY');
  await b.next('ROOM_READY');
  const enter = async (who, c) => {
    const { ws } = await join(who, { authPass: c.pass }, true);
    const box = []; ws.onmessage = e => box.push(JSON.parse(e.data));
    ws.send(JSON.stringify({ type: 'QUEUE_JOIN', room }));
    return { ws, get: async type => { for (let i = 0; i < 400; i++) { const m = box.find(x => x.type === type); if (m) return m; await sleep(10); } throw new Error('nepřišlo ' + type + JSON.stringify(box).slice(0, 300)); } };
  };
  const stranger = await link('Vetrelec');
  assert.equal((await (await enter('Vetrelec', stranger)).get('ERROR')).code, 'ROOM_GONE');
  const ga = await enter('Tom', a), gb = await enter('Uma', b);
  const found = await ga.get('MATCH_FOUND');
  assert.deepEqual([found.friendly, found.mode, found.opponentCode], [true, 'super_random', b.code]);
  await a.next('FRIENDS', m => m.friends[0].status === 'playing');
  gb.ws.send(JSON.stringify({ type: 'GAME_ACTION', gameId: found.gameId, action: 'FORFEIT' }));
  const over = await ga.get('GAME_OVER');
  assert.deepEqual([over.youWin, over.friendly, over.ratingChange], [true, true, null]);
  assert.deepEqual((await join('Tom', { authPass: a.pass })).ratings, {});
});

test('zprávy: jen mezi přáteli a po souhlasu s pravidly, nepřečtené počkají, sprosté slovo zmizí', async () => {
  const [a, b] = await pair('Zora', 'Adamek'), c = await link('Cizinec');
  const note = async who => (await who.next('CHAT_NOTE')).note;
  a.send({ type: 'CHAT_SEND', code: b.code, text: 'ahoj' });
  assert.equal(await note(a), 'RULES');
  for (const x of [a, b, c]) { x.send({ type: 'CHAT_RULES' }); await x.next('CHAT_RULES_OK'); }
  c.send({ type: 'CHAT_SEND', code: a.code, text: 'ahoj' });
  assert.equal(await note(c), 'NOT_FRIENDS');
  a.send({ type: 'CHAT_REPORT', code: b.code });
  assert.equal(await note(a), 'NOTHING');
  a.send({ type: 'CHAT_SEND', code: b.code, text: '  Jdeš   hrát,\nkokot? 455 ' });
  assert.equal((await a.next('CHAT_MSG')).message.mine, true);
  const got = await b.next('CHAT_MSG');
  assert.deepEqual([got.code, got.message.mine, got.message.text], [a.code, false, 'Jdeš hrát, *****? 455']);
  assert.equal(got.message.raw, 'Jdeš hrát, kokot? 455');   // pro hráče s vypnutým filtrem
  assert.ok(!JSON.stringify(got).includes('g:'));
  await b.next('FRIENDS', m => m.friends[0]?.unread === 1);
  b.ws.close();
  a.send({ type: 'CHAT_SEND', code: b.code, text: 'druhá' });
  const b2 = await link('Adamek');
  await b2.next('FRIENDS', () => true).catch(() => {});
  b2.send({ type: 'CHAT_OPEN', code: a.code });
  const old = (await b2.next('CHAT')).messages;
  assert.deepEqual(old.map(m => m.text), ['Jdeš hrát, *****? 455', 'druhá']);
  assert.deepEqual(old.map(m => m.raw), ['Jdeš hrát, kokot? 455', undefined]);
  await b2.next('FRIENDS', m => m.friends[0]?.unread === 0);
  b2.send({ type: 'CHAT_REPORT', code: a.code, reason: 'INSULT' });
  assert.equal(await note(b2), 'REPORTED');
  const admin = await (await fetch(`http://127.0.0.1:${port}/admin/reports`, { headers: ADM })).text();
  assert.ok(admin.includes('Jdeš hrát, kokot? 455') && !admin.includes('*****?'), 'správce vidí původní znění');
  assert.match(admin, /<h2>Urážky<\/h2>/);
  for (let i = 0; i < 7; i++) a.send({ type: 'CHAT_SEND', code: b.code, text: 'x' + i });
  assert.equal(await note(a), 'SLOW');
  assert.equal(await b2.act('block', a.code), 'BLOCKED');
  a.send({ type: 'CHAT_SEND', code: b.code, text: 'ještě' });
  assert.equal(await note(a), 'NOT_FRIENDS');
});

test('hráč se může ukázat jako nerušit nebo offline a výzvy pak nechodí', async () => {
  const [a, b] = await pair('Skryty', 'Kukatko');
  const seen = ok => b.next('FRIENDS', m => ok(m.friends[0])).then(m => m.friends[0]);
  a.send({ type: 'FRIENDS_STATUS', busy: false, show: 'dnd' });
  assert.equal((await seen(f => f.dnd)).status, 'online');
  b.send({ type: 'INVITE', code: a.code });
  assert.equal((await b.next('INVITE_END')).reason, 'BUSY');
  a.send({ type: 'FRIENDS_STATUS', busy: false, show: 'offline' });
  const gone = await seen(f => f.status === 'offline');
  assert.equal(gone.dnd, undefined);
  b.send({ type: 'INVITE', code: a.code });
  assert.equal((await b.next('INVITE_END')).reason, 'OFFLINE');
  // nové připojení skrytého hráče ani jeho lobby ho neprozradí, ani čas
  const a2 = await link('Skryty', { show: 'offline' });
  await join('Skryty', { authCode: 'kod-Skryty-lobby' });
  await sleep(300);
  b.ws.close();
  const b2 = await link('Kukatko');
  const f = b2.list.friends[0];
  assert.deepEqual([f.status, f.lastSeen], ['offline', gone.lastSeen]);
  // skrytý hráč vyzývat může
  a2.send({ type: 'FRIENDS_STATUS', busy: false, show: 'offline' });
  a2.send({ type: 'INVITE', code: b.code });
  assert.ok((await b2.next('INVITE')).id);
  a2.send({ type: 'FRIENDS_STATUS', busy: false, show: 'online' });
  await b2.next('FRIENDS', m => m.friends[0]?.status === 'online');
});

test('vynucené přejmenování: náhodné jméno hned, varování do potvrzení, staré jméno už nejde', async () => {
  const a = await link('Hnusnejmeno');
  await fetch(`http://127.0.0.1:${port}/admin/action`, { headers: ADM, method: 'POST', redirect: 'manual', body: new URLSearchParams({ action: 'rename', deviceId: 'g:Hnusnejmeno', reason: 'urážlivé' }) }).then(r => assert.ok(r.headers.get('location').includes('ok='), r.headers.get('location')));
  const m = await a.next('RENAMED');
  assert.match(m.name, /^\p{L}+ \d{4}$/u);
  assert.deepEqual([m.warn.old, m.warn.name, m.warn.reason], ['Hnusnejmeno', m.name, 'urážlivé']);
  // starší hra se hlásí dál starým jménem: hraje pod náhodným
  const b = await link('Hnusnejmeno');
  assert.deepEqual([b.hello.name, b.hello.warn.at], [m.name, m.warn.at]);
  b.send({ type: 'RENAME_OK', at: m.warn.at }); await sleep(50);
  const c = await link('Hnusnejmeno', { name: 'Slusnejmeno' });
  assert.deepEqual([c.hello.name, c.hello.warn], [undefined, undefined]);
  const sheet = await (await fetch(`http://127.0.0.1:${port}/admin/player?code=${a.code}`, { headers: ADM })).text();
  assert.match(sheet, /<h1>[\s\S]*Slusnejmeno[\s\S]*Varování kvůli přezdívce[\s\S]*Hnusnejmeno/);
});

test('ban řekne důvod i ve spojení přátel: hned při udělení i při dalším připojení', async () => {
  const a = await link('Otrava');
  await fetch(`http://127.0.0.1:${port}/admin/action`, { headers: ADM, method: 'POST', redirect: 'manual', body: new URLSearchParams({ action: 'ban', name: '#' + a.code, reason: 'nadávky' }) });
  const sheet = () => fetch(`http://127.0.0.1:${port}/admin/player?code=${a.code}`, { headers: ADM }).then(r => r.text());
  assert.match(await sheet(), /<h3>Ban · <span class="negative">aktivní<\/span><\/h3>\s*<p>nadávky/);
  const now = await a.next('ERROR');
  assert.deepEqual([now.code, now.msg], ['BANNED', 'Máš zablokovaný přístup k online hře (trvale). Důvod: nadávky']);
  await assert.rejects(link('Otrava'), /BANNED/);
  const id = /name="id" value="(\w+)"[\s\S]{0,200}?Zrušit ban/.exec(await sheet())[1];
  const back = await fetch(`http://127.0.0.1:${port}/admin/action`, { headers: ADM, method: 'POST', redirect: 'manual', body: new URLSearchParams({ action: 'unban', id, back: a.code }) });
  assert.ok(back.headers.get('location').startsWith(`/admin/player?code=${a.code}&ok=`));
  assert.ok((await link('Otrava')).pass);                       // ban zrušen, v historii zůstal
  assert.match(await sheet(), /<h3>Ban<\/h3>\s*<p>nadávky[\s\S]*?zrušen/);
  assert.equal((await fetch(`http://127.0.0.1:${port}/admin/player?code=${a.code}`)).status, 403);
});

test('staré účty bez čísla nejsou v žebříčku a správce je smaže naráz se zálohou', async () => {
  const body = await (await fetch(`http://127.0.0.1:${port}/leaderboard?mode=normal&limit=9`)).text();
  assert.ok(body.includes('Ada') && !body.includes('Pradavny'), body);
  const act = () => fetch(`http://127.0.0.1:${port}/admin/action`, { headers: ADM, method: 'POST', redirect: 'manual', body: new URLSearchParams({ action: 'deleteold' }) }).then(r => r.headers.get('location'));
  assert.ok((await act()).includes('ok='));
  const saved = JSON.parse(fs.readFileSync(path.join(dir, 'data', 'ratings.json'), 'utf8'));
  assert.ok(!saved['davny-telefon'] && Object.values(saved).some(p => p.modes.normal?.rating === 1250));
  const copy = fs.readdirSync(path.join(dir, 'data')).find(f => f.startsWith('ratings-stare-ucty-'));
  assert.equal(JSON.parse(fs.readFileSync(path.join(dir, 'data', copy), 'utf8'))['davny-telefon'].modes.normal.rating, 1900);
  assert.ok((await act()).includes('err='));
});

test('výzvu jde odmítnout i zrušit a hrajícího přítele vyzvat nejde', async () => {
  const [a, b] = await pair('Xena', 'Yvo');
  a.send({ type: 'INVITE', code: b.code });
  b.send({ type: 'INVITE_ANSWER', id: (await b.next('INVITE')).id, accept: false });
  assert.equal((await a.next('INVITE_END')).reason, 'DECLINED');
  await b.next('INVITE_END'); await b.next('FRIENDS');
  await a.next('INVITE_SENT');
  a.send({ type: 'INVITE', code: b.code });
  a.send({ type: 'INVITE_CANCEL', id: (await a.next('INVITE_SENT')).id });
  assert.equal((await b.next('INVITE_END')).reason, 'CANCELLED');
  await a.next('INVITE_END');
  b.send({ type: 'FRIENDS_STATUS', busy: true }); await sleep(50);
  a.send({ type: 'INVITE', code: b.code });
  assert.equal((await a.next('INVITE_END')).reason, 'BUSY');
});

test('kdo se z místnosti odpojí, druhý se dozví, že soupeř nepřišel', async () => {
  const [a, b] = await pair('Zora', 'Adam');
  a.send({ type: 'INVITE', code: b.code, mode: 'super_random' });
  b.send({ type: 'INVITE_ANSWER', id: (await b.next('INVITE')).id, accept: true });
  const { room } = await a.next('ROOM_READY');
  const { ws } = await join('Zora', { authPass: a.pass }, true);
  ws.send(JSON.stringify({ type: 'QUEUE_JOIN', room }));
  await sleep(100);
  ws.send(JSON.stringify({ type: 'QUEUE_LEAVE' }));
  await sleep(100);
  const late = await join('Adam', { authPass: b.pass }, true);
  const got = new Promise(r => { late.ws.onmessage = e => { const m = JSON.parse(e.data); if (m.type === 'ERROR') r(m.code); }; });
  late.ws.send(JSON.stringify({ type: 'QUEUE_JOIN', room }));
  assert.equal(await got, 'ROOM_GONE');
});

test('za šifrovací bránou se limity počítají na adresu hráče, ne na bránu', async () => {
  const get = ip => fetch(`http://127.0.0.1:${port}/leaderboard?mode=normal`, { headers: { 'X-Forwarded-For': ip } }).then(r => r.status);
  let status = 200;
  for (let i = 0; i < 200 && status === 200; i++) status = await get('podvrh, 203.0.113.5');
  assert.equal(status, 429);
  assert.equal(await get('203.0.113.6'), 200);
});

test('katalog karet ukazuje karty do balíčku, karty bossů ne', async () => {
  const r = await fetch(`http://127.0.0.1:${port}/cards`, { headers: { 'X-Forwarded-For': '203.0.113.60' } }), html = await r.text();
  assert.equal(r.status, 200);
  assert.ok(html.includes('id="card-201"') && html.includes('id="card-003"'));
  assert.ok(!/id="card-B\d\d"|id="card-134"/.test(html));
});

test('web má limit požadavků na adresu a hlavní stránka jde z paměti', async () => {
  const get = (path, ip, h) => fetch(`http://127.0.0.1:${port}${path}`, { headers: { 'X-Forwarded-For': ip, ...h } });
  const codes = [];
  for (let i = 0; i < 121; i++) codes.push((await get('/', '203.0.113.50')).status);
  assert.deepEqual([codes.filter(c => c === 200).length, codes.at(-1)], [120, 429]);
  assert.equal((await get('/', '203.0.113.51')).status, 200);            // jiná adresa jede dál
  assert.equal((await get('/time', '203.0.113.50')).status, 429);
  const pub = await (await get('/', '203.0.113.52')).text(), adm = await (await get('/', '203.0.113.52', ADM)).text();
  assert.ok(!pub.includes('/admin') && adm.includes('/admin'));          // stránka správce se do paměti nedostane
  assert.ok(!(await (await get('/', '203.0.113.52')).text()).includes('/admin'));
});

test('správa: ban z nahlášení případ zároveň uzavře a návrat vede jen na záložky správy', async () => {
  const [a, b] = await pair('Zlobivec', 'Slusnak');
  for (const x of [a, b]) { x.send({ type: 'CHAT_RULES' }); await x.next('CHAT_RULES_OK'); }
  await sleep(50);
  a.send({ type: 'CHAT_SEND', code: b.code, text: 'zmiz odsud' }); await sleep(100);
  b.send({ type: 'CHAT_REPORT', code: a.code, reason: 'HARASS' }); await sleep(100);
  const page = show => fetch(`http://127.0.0.1:${port}/admin/reports${show}`, { headers: ADM }).then(r => r.text());
  const html = await page('');
  assert.ok(html.includes('zmiz odsud'));
  const id = [...html.matchAll(/data-case-id="(\w+)"/g)].at(-1)[1];
  const act = f => fetch(`http://127.0.0.1:${port}/admin/action`, { headers: ADM, method: 'POST', redirect: 'manual', body: new URLSearchParams(f) }).then(r => r.headers.get('location'));
  assert.equal(await act({ action: 'ban', name: '#' + a.code, reason: 'obtěžování', days: '7', report: id, next: '/admin/reports' }), '/admin/reports?ok=ban');
  assert.ok(!(await page('')).includes(`data-case-id="${id}"`) && (await page('?show=done')).includes(`data-case-id="${id}"`));
  for (const next of ['//zly.example', 'https://zly.example/x', 'http://[', '/replays']) assert.equal(await act({ action: 'nic', next }), '/admin?err=nic', next);
  for (const tab of ['', '/reports', '/players', '/bans', '/server']) {
    assert.equal((await fetch(`http://127.0.0.1:${port}/admin${tab}`, { headers: ADM })).status, 200, tab);
    assert.equal((await fetch(`http://127.0.0.1:${port}/admin${tab}`)).status, 403, tab);
  }
});
