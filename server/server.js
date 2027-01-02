/**
 * Termiti – Lobby + Game server (Etapa 3)
 * WebSocket server: registrace hráčů, matchmaking, server-authoritative hra
 *
 * Port: 8765
 * Path: /lobby
 *
 * ── Lobby protokol ──────────────────────────────────────────────────────────
 * Klient → Server:
 *   { type:"JOIN",              protocolVersion:N, name:"...", avatar:"...", deviceId:"...", authCode?:"..." (kód od Googlu), authPass?:"..." (z WELCOME) }
 *   { type:"QUEUE_JOIN" }
 *   { type:"QUEUE_LEAVE" }
 *   { type:"PING" }
 *   { type:"QUEUE_JOIN", room:"..." }  – vstup do zápasu z přijaté výzvy
 *
 * ── Přátelé (druhé spojení, viz „Přátelé a výzvy“) ──────────────────────────
 *   → FRIENDS_JOIN {name, avatar, level, deviceId, authCode?|authPass?}, FRIENDS_STATUS {busy, show:"online"|"dnd"|"offline"},
 *     FRIEND {action:"add"|"accept"|"decline"|"remove"|"block"|"unblock", code}, INVITE {code, mode},
 *     INVITE_CANCEL {id}, INVITE_ANSWER {id, accept}, CHAT_RULES, CHAT_OPEN|CHAT_READ {code}, CHAT_REPORT {code, reason}, CHAT_SEND {code, text}
 *     RENAME_OK {at}   (hráč potvrdil varování kvůli přezdívce)
 *   ← RENAMED {name, warn:{at, old, name, reason}}, FRIENDS_OK má name, když hráč poslal zakázané jméno, a warn, dokud ho nepotvrdí
 *   ← CHAT_RULES_OK, CHAT {code, messages}, CHAT_MSG {code, message}, CHAT_NOTE {code, note}
 *     FRIENDS_OK {auth, chat, chatRules}, FRIENDS {code, friends, requests, blocked}, FRIEND_NOTE {note}, INVITE_SENT, INVITE,
 *     INVITE_END {id?, reason}, ROOM_READY {room, mode}
 *
 * Server → Klient:
 *   { type:"WELCOME",           online:N, queue:N, ratings:{...}, season:N, auth?:"...", code?:N (pevný kód hráče) }
 *   { type:"COUNT",             online:N, queue:N }
 *   { type:"QUEUE_OK" }
 *   { type:"MATCH_FOUND",       gameId:"...", opponentName:"...", opponentAvatar:"...", opponentCastleSkin:"...", opponentWallSkin:"...", background:"...", side:"A"|"B" }
 *   { type:"VERSION_MISMATCH",  server:N, client:N, msg:"..." }
 *   { type:"ERROR",             msg:"...", code?:"DECK_INVALID"|"MAINTENANCE"|"BANNED"|"AUTH_REQUIRED"|"AUTH_FAILED"|"REPLACED"|"NAME_NOT_ALLOWED" }
 *   { type:"MAINTENANCE",       at:ms (0 = zrušeno), closeAt:ms, msg:"...", serverTimeMs }
 *   { type:"PONG" }
 *
 * ── Game protokol ────────────────────────────────────────────────────────────
 * Klient → Server:
 *   { type:"MULLIGAN_DONE",     gameId:"...", returnIds:["001_1",...] }
 *   { type:"GAME_ACTION",       gameId:"...", action:"PLAY_CARD"|"DISCARD_CARD"|"END_TURN"|"SKIP_TURN", data:{...} }
 *   { type:"GAME_ACTION",       gameId:"...", action:"DECISION_RESPONSE", chosenId:"..." }
 *
 * Server → Klient:
 *   { type:"GAME_MULLIGAN",     hand:[...] }
 *   { type:"MULLIGAN_OK",       hand:[...] }
 *   { type:"OPPONENT_MULLIGAN_DONE" }
 *   { type:"GAME_STATE",        activeSide, isMyTurn, turnNumber, myState, oppState, log }
 *   { type:"DECISION_REQUEST", effectType, cardType?, picks, options:[{id,baseId,name,...}], timeoutMs }
 *   { type:"CARD_LOST",         cardId, action:"STOLEN"|"BURNED" }
 *   { type:"GAME_OVER",              winner:"A"|"B"|"DRAW", winnerName, youWin }
 *   { type:"GAME_ERROR",             msg:"..." }
 *   { type:"OPPONENT_LEFT" }
 *   { type:"OPPONENT_DISCONNECTED",  timeoutSec:N }
 *   { type:"OPPONENT_RECONNECTED" }
 */

'use strict';

const http      = require('http');
const WebSocket = require('ws');
// ID hráčů a her – vestavěné v Node.js (≥ 14.17); dřív balíček uuid, kvůli kterému hlásil npm audit
// zranitelnost (týkala se jen v3/v5/v6, server používal v4).
const { randomUUID: uuidv4 } = require('crypto');
const { GameSession } = require('./game/GameSession');
const { validateDeckIds } = require('./game/cards');
const { ratingSystem } = require('./game/RatingSystem');
const { cleanupOldLogs } = require('./game/GameLogger');
const { parseReplay, listReplays, replayTable, buildListHtml, buildViewerHtml, isFinished, publicReplay } = require('./game/ReplayViewer');
const adminStore = require('./game/AdminStore');
const googleAuth = require('./game/GoogleAuth');
ratingSystem.accountsOnly = googleAuth.enabled;   // v žebříčku jen hráči s číslem
const playerBook = require('./game/Players');
const friends = require('./game/Friends');
const chat = require('./game/Chat');
const { buildLoginHtml, buildAdminHtml, buildPlayerHtml, buildSeasonHtml } = require('./game/AdminPage');
const { buildPrivacyHtml } = require('./game/Privacy');
const { esc, page, slab, ranking } = require('./game/Web');
const { buildHome, buildCards } = require('./game/WebPages');

// Smaž staré logy při startu + jednou denně
cleanupOldLogs();
setInterval(() => { cleanupOldLogs(); chat.clean(); }, 24 * 60 * 60 * 1000);

/** Adresa hráče. Šifrovaná spojení předává Caddy z tohoto stroje (tls.sh) a adresu píše do hlavičky; jinému ji nevěříme. */
function clientIp(req) {
  const ip = req.socket.remoteAddress || '?';
  if (!/^(::ffff:)?127\.|^::1$/.test(ip)) return ip;
  return String(req.headers['x-forwarded-for'] || '').split(',').pop().trim() || ip;
}

const PORT = Number(process.env.PORT) || 8765;   // PORT nastavuje jen zátěžový test (loadtest.js)
const PATH = '/lobby';

/**
 * Verze síťového protokolu klient↔server. Klient ji posílá v JOIN; při neshodě
 * server odmítne registraci zprávou VERSION_MISMATCH (klient → "aktualizuj appku").
 * BUMP při KAŽDÉ breaking změně protokolu/sdílených karetních dat.
 * Musí odpovídat PROTOCOL_VERSION v app/.../OnlineLobbyViewModel.kt.
 */
const PROTOCOL_VERSION = 1;

/**
 * Pool pozadí bojiště pro online zápasy – zrcadlí RANDOM_BATTLE_BACKGROUNDS
 * v GameBattlefield.kt. Server ho vybere JEDNOU při vytvoření zápasu, aby oba
 * hráči viděli STEJNÉ pozadí (dřív si ho každý klient losoval nezávisle → mohlo se lišit).
 */
const BATTLE_BACKGROUNDS = ['castle_background', 'castle_background_swamp', 'castle_background_vulcan', 'castle_background_winter', 'castle_background_goblin', 'castle_background_citadela'];
function pickBattleBackground() {
  return BATTLE_BACKGROUNDS[Math.floor(Math.random() * BATTLE_BACKGROUNDS.length)];
}

// ── HTTP server (sdílený pro WS + REST + HTML) ────────────────────────────────

// ── Crash log adresář ─────────────────────────────────────────────────────────
const fs           = require('fs');
const nodePath     = require('path');
const ART_DIR      = nodePath.join(__dirname, 'art');
// Ukládáme do logs/crash_logs/ – tento adresář má ReadWritePaths v systemd (User=nobody)
const CRASH_LOG_DIR = nodePath.join(__dirname, 'logs', 'crash_logs');
const CRASH_MAX_BYTES    = 64_000;          // největší přijaté hlášení
const CRASH_MAX_FILES    = 500;             // na disku se drží jen nejnovější
const CRASH_PER_IP       = 5;               // hlášení z jedné adresy…
const CRASH_WINDOW_MS    = 10 * 60 * 1000;  // …za 10 minut
const crashReportHits    = new Map();       // ip → časy posledních hlášení

// ── Žebříček: limit dotazů na adresu + krátká cache odpovědí ─────────────────
const LB_PER_IP       = 20;            // dotazů na žebříček z jedné adresy…
const LB_WINDOW_MS    = 60 * 1000;     // …za minutu
const LB_CACHE_MS     = 5 * 1000;      // hotová odpověď platí 5 s
const leaderboardHits  = new Map();    // ip → časy dotazů
const leaderboardCache = new Map();    // 'mode:limit' → { at, body }

// Celý web z jedné adresy: soubor (obrázek, písmo) stojí 1 bod, stránka skládaná serverem 5.
const HTTP_PER_IP  = Number(process.env.HTTP_PER_IP) || 600;   // bodů za minutu (celý katalog karet = asi 260)
const PAGE_CACHE_MS = 30 * 1000;       // hotová veřejná stránka platí 30 s
const httpHits = new Map();            // ip → body v téhle minutě
setInterval(() => httpHits.clear(), 60_000).unref();
function httpAllowed(ip, path) {
  const n = (httpHits.get(ip) || 0) + (/^\/(web|art)\/|^\/(time|status)$/.test(path) ? 1 : 5);
  httpHits.set(ip, n);
  return n <= HTTP_PER_IP;
}
/** Veřejná stránka z paměti, nebo nově složená ([build]); leží v [leaderboardCache], takže ji smažou i zásahy správce. */
function cachedPage(key, build) {
  const hit = leaderboardCache.get(key);
  if (hit && Date.now() - hit.at < PAGE_CACHE_MS) return hit.body;
  const body = build();
  leaderboardCache.set(key, { at: Date.now(), body });
  return body;
}

function leaderboardAllowed(ip) {
  const now  = Date.now();
  const hits = (leaderboardHits.get(ip) || []).filter(t => now - t < LB_WINDOW_MS);
  if (hits.length >= LB_PER_IP) { leaderboardHits.set(ip, hits); return false; }
  hits.push(now);
  leaderboardHits.set(ip, hits);
  if (leaderboardHits.size > 2000) {
    for (const [k, v] of leaderboardHits) if (v.every(t => now - t >= LB_WINDOW_MS)) leaderboardHits.delete(k);
  }
  return true;
}

/** True, pokud adresa ještě nevyčerpala limit hlášení; zároveň hlášení započítá. */
function crashReportAllowed(ip) {
  const now  = Date.now();
  const hits = (crashReportHits.get(ip) || []).filter(t => now - t < CRASH_WINDOW_MS);
  if (hits.length >= CRASH_PER_IP) { crashReportHits.set(ip, hits); return false; }
  hits.push(now);
  crashReportHits.set(ip, hits);
  // Mapa nesmí růst donekonečna – občas vyhoď adresy, které už mají okno za sebou
  if (crashReportHits.size > 1000) {
    for (const [k, v] of crashReportHits) {
      if (v.every(t => now - t >= CRASH_WINDOW_MS)) crashReportHits.delete(k);
    }
  }
  return true;
}

/** Smaže nejstarší hlášení nad [CRASH_MAX_FILES] (název obsahuje čas, řadí se podle něj). */
function pruneCrashLogs() {
  try {
    const stamp = f => f.slice(f.indexOf('_') + 1);   // bez prefixu crash_/warn_
    const files = fs.readdirSync(CRASH_LOG_DIR).filter(f => f.endsWith('.json'))
      .sort((a, b) => stamp(a).localeCompare(stamp(b)));
    for (const f of files.slice(0, Math.max(0, files.length - CRASH_MAX_FILES))) {
      fs.unlinkSync(nodePath.join(CRASH_LOG_DIR, f));
    }
  } catch (_) { /* úklid nesmí shodit příjem hlášení */ }
}
try {
  if (!fs.existsSync(CRASH_LOG_DIR)) fs.mkdirSync(CRASH_LOG_DIR, { recursive: true });
} catch (e) {
  console.warn('[crash] Nelze vytvořit adresář crash_logs:', e.message);
}

// ─────────────────────────────────────────────────────────────────────────────

const httpServer = http.createServer((req, res) => {
  // Nesmyslná adresa nebo cookie nesmí nechat požadavek viset bez odpovědi
  try { handleHttp(req, res); }
  catch (e) {
    console.warn('[http] Chybný požadavek:', e.message);
    if (!res.headersSent) res.writeHead(400, { 'Content-Type': 'text/plain; charset=utf-8' });
    res.end('Chybný požadavek');
  }
});

function handleHttp(req, res) {
  const url   = new URL(req.url, `http://localhost:${PORT}`);
  const path  = url.pathname;

  if (!httpAllowed(clientIp(req), path)) {
    res.writeHead(429, { 'Content-Type': 'text/plain; charset=utf-8', 'Retry-After': '60' });
    res.end('Příliš mnoho požadavků, zkus to za minutu.');
    return;
  }

  // Stránky nejdou vložit do cizího webu a prohlížeč nehádá typ souboru
  res.setHeader('X-Content-Type-Options', 'nosniff');
  res.setHeader('X-Frame-Options', 'DENY');
  res.setHeader('Referrer-Policy', 'same-origin');
  // CORS pro Android klienty
  res.setHeader('Access-Control-Allow-Origin', '*');

  // ── GET /leaderboard?mode=normal&limit=20 ────────────────────────────────
  if (path === '/leaderboard') {
    // Ochrana: klient může být upravený, takže limit musí držet server – nejvýš
    // LB_PER_IP dotazů za minutu z jedné adresy, a hotová odpověď se 5 s drží v paměti
    // (řazení všech hráčů se tak nedělá při každém dotazu).
    const ip = clientIp(req);
    if (!leaderboardAllowed(ip)) {
      res.writeHead(429, { 'Content-Type': 'application/json; charset=utf-8' });
      res.end('{"error":"too many requests"}');
      return;
    }
    const mode  = url.searchParams.get('mode') === 'super_random' ? 'super_random' : 'normal';
    const limit = Math.max(1, Math.min(parseInt(url.searchParams.get('limit') || '20', 10) || 20, 100));
    const key   = mode + ':' + limit;
    const hit   = leaderboardCache.get(key);
    let body;
    if (hit && Date.now() - hit.at < LB_CACHE_MS) {
      body = hit.body;
    } else {
      const data = ratingSystem.getLeaderboard(mode, limit);
      body = JSON.stringify({ mode, players: data, total: ratingSystem.getTotalPlayers() });
      leaderboardCache.set(key, { at: Date.now(), body });
    }
    res.setHeader('Content-Type', 'application/json; charset=utf-8');
    res.end(body);
    return;
  }

  // ── GET /time → autoritativní server čas (anti-cheat pro denní questy) ──
  if (path === '/time') {
    res.setHeader('Content-Type', 'application/json; charset=utf-8');
    res.end(JSON.stringify({ serverTimeMs: Date.now() }));
    return;
  }

  // ── GET /status → živé počty pro stolní displej (CYD) ─────────────────
  // Jen čísla z paměti (žádné řazení), takže stačí bez limitu jako /time.
  if (path === '/status') {
    res.setHeader('Content-Type', 'application/json; charset=utf-8');
    res.end(JSON.stringify({
      online:       players.size,
      queueNormal:  queue.length,
      queueSuper:   superQueue.length,
      games:        games.size,
      totalPlayers: ratingSystem.getTotalPlayers(),
      serverTimeMs: Date.now(),
      maintenanceAt: maintenance ? maintenance.at : 0,
      queueClosed:  queueClosed(),
    }));
    return;
  }

  // ── GET /web/<soubor> → obrázky a písmo stránek serveru ─────────────────
  if (path.startsWith('/web/')) {
    const name = nodePath.basename(path);
    const full = nodePath.join(__dirname, 'web', name);
    if (!/^\w+\.(webp|ttf)$/.test(name) || !fs.existsSync(full)) { res.writeHead(404); res.end('not found'); return; }
    res.setHeader('Content-Type', name.endsWith('.ttf') ? 'font/ttf' : 'image/webp');
    res.setHeader('Cache-Control', 'public, max-age=86400');
    fs.createReadStream(full).pipe(res);
    return;
  }

  // ── GET /art/<name>.webp → card art thumbnails ──────────────────────────
  if (path.startsWith('/art/')) {
    const name = nodePath.basename(path);
    if (!/^art_[\w]+\.webp$/.test(name)) { res.writeHead(400); res.end('bad'); return; }
    const full = nodePath.join(ART_DIR, name);
    if (!fs.existsSync(full)) { res.writeHead(404); res.end('not found'); return; }
    res.setHeader('Content-Type', 'image/webp');
    res.setHeader('Cache-Control', 'public, max-age=86400');
    fs.createReadStream(full).pipe(res);
    return;
  }

  // ── GET /admin, /admin/reports… → záložky správy (jen správce) ──────────
  if (ADMIN_TABS[path]) {
    if (!requireAdmin(req, res, url)) return;
    const tab = ADMIN_TABS[path];
    res.setHeader('Content-Type', 'text/html; charset=utf-8');
    res.setHeader('Cache-Control', 'no-store');
    res.end(buildAdminHtml(tab, { ...flashOf(url), openReports: chat.listReports().length, ...adminData[tab](url) }));
    return;
  }

  // ── GET /admin/player?code=4821 → všechno o jednom hráči (jen správce) ──
  if (path === '/admin/player') {
    if (!requireAdmin(req, res, url)) return;
    const id = playerBook.idOfCode(url.searchParams.get('code'));
    res.setHeader('Content-Type', 'text/html; charset=utf-8');
    res.setHeader('Cache-Control', 'no-store');
    if (!id) { res.writeHead(303, { Location: '/admin?' + new URLSearchParams({ err: 'Hráč s tímhle kódem neexistuje.' }) }); res.end(); return; }
    const code = playerBook.codeOf(id);
    res.end(buildPlayerHtml({
      ...flashOf(url), openReports: chat.listReports().length,
      id, code, info: playerBook.infoOf(id), since: playerBook.sinceOf(id), status: statusOf(id), show: playerBook.showOf(id),
      stats: ratingSystem.getStats(id)?.modes,
      seasons: adminStore.listSeasons().flatMap(n => Object.entries(adminStore.readSeason(n)?.leaderboards || {}).flatMap(([mode, list]) => list.filter(p => p.code === code).map(p => ({ ...p, season: n, mode })))).reverse(),
      games: listReplays().filter(g => g.idA === id || g.idB === id).map(g => ({ ...g, codeA: playerBook.codeOf(g.idA), codeB: playerBook.codeOf(g.idB) })),
      warns: [...playerBook.warnsOf(id)].reverse(), bans: adminStore.bansOf(id), reports: chat.reportsOf(id).map(reportView).reverse(),
      friends: friends.friendsOf(id).map(personOf), blockedBy: friends.blockedBy(id),
    }));
    return;
  }

  // ── POST /admin/login → přihlášení správce ─────────────────────────────
  if (path === '/admin/login') {
    if (req.method === 'POST') adminLogin(req, res); else sendLogin(res, 200, '/admin');
    return;
  }

  // ── POST /admin/action → akce ze stránky správy (formuláře) ────────────
  if (path === '/admin/action' && req.method === 'POST') {
    if (!requireAdmin(req, res, url)) return;
    let body = '';
    req.on('data', c => { body += c; if (body.length > 8192) req.destroy(); });
    req.on('end', () => {
      const f = new URLSearchParams(body);
      let result = 'ok';
      try { flash = { at: Date.now(), ok: adminAction(f) }; } catch (e) { flash = { at: Date.now(), err: e.message }; result = 'err'; }
      const code = String(f.get('action') || '').replace(/[^a-z]/g, '').slice(0, 20) || 'unknown';
      let to = new URL('/admin', 'http://x');
      try { const next = new URL(f.get('next') || '/admin', to); if (ADMIN_TABS[next.pathname]) to = next; } catch (_) {}   // jen záložky správy
      const who = playerBook.idOfCode(f.get('back'));
      if (who) { to.pathname = '/admin/player'; to.search = '?code=' + playerBook.codeOf(who); }
      to.searchParams.delete('ok'); to.searchParams.delete('err'); to.searchParams.set(result, code);
      res.writeHead(303, { Location: to.pathname + to.search });
      res.end();
    });
    return;
  }

  // ── GET /season?n=N → veřejný archiv uzavřené sezóny ────────────────────
  if (path === '/season') {
    const n = parseInt(url.searchParams.get('n') || '', 10);
    res.setHeader('Content-Type', 'text/html; charset=utf-8');
    const admin = isAdmin(req), seasons = adminStore.listSeasons(), known = seasons.includes(n);   // cizí číslo paměť neplní
    const build = () => buildSeasonHtml(known ? adminStore.readSeason(n) : null, seasons, admin, avatarOfCode);
    res.end(admin ? build() : cachedPage('page:season:' + (known ? n : ''), build));
    return;
  }

  // ── GET /soukromi → zásady ochrany soukromí ─────────────────────────────
  if (path === '/soukromi' || path === '/privacy') {
    const html = buildPrivacyHtml();
    if (!html) { res.writeHead(404); res.end('Not found'); return; }
    res.setHeader('Content-Type', 'text/html; charset=utf-8');
    res.end(html);
    return;
  }

  // ── GET /admin/maintenance → plán údržby (jen správce) ──────────────────
  //   ?in=<minuty> nebo ?at=<ISO čas>, volitelně &msg=<text>; ?cancel=1 zruší; bez parametrů jen stav
  if (path === '/admin/maintenance') {
    if (!requireAdmin(req, res, url)) return;
    const q = url.searchParams;
    let err = null;
    if (q.get('cancel')) setMaintenance(null);
    else if (q.get('in') || q.get('at')) {
      const at = q.get('in') ? Date.now() + Math.round(parseFloat(q.get('in')) * 60_000) : Date.parse(q.get('at'));
      if (!Number.isFinite(at) || at <= Date.now() || at > Date.now() + 7 * 86_400_000) err = 'Čas musí být v budoucnu (nejvýš 7 dní).';
      else setMaintenance({ at, msg: String(q.get('msg') || '').slice(0, 200) });
    }
    res.writeHead(err ? 400 : 200, { 'Content-Type': 'application/json; charset=utf-8' });
    res.end(JSON.stringify({ error: err || undefined, maintenance, closeAt: maintenanceCloseAt() || undefined, queueClosed: queueClosed(), closeMinutesBefore: MAINTENANCE_CLOSE_MIN }, null, 2));
    return;
  }

  // ── GET /replays → seznam všech replay souborů ───────────────────────────
  if (path === '/replays') {
    if (!requireAdmin(req, res, url)) return;
    res.setHeader('Content-Type', 'text/html; charset=utf-8');
    res.end(buildListHtml(listReplays()));
    return;
  }

  // ── GET /replay?id=<gameId> → vizuální přehrávač ─────────────────────────
  if (path === '/replay') {
    const gameId = url.searchParams.get('id') || '';
    if (!gameId || !/^[0-9a-f-]{8,36}$/i.test(gameId)) {
      res.writeHead(400);
      res.end('Chybí nebo neplatný parametr id');
      return;
    }
    const events = parseReplay(gameId);
    // Rozehraná hra se neukazuje: záznam obsahuje obě ruce a hráč zná ID své hry
    if (!events || !isFinished(events)) {
      res.writeHead(404, { 'Content-Type': 'text/plain; charset=utf-8' });
      res.end(events ? 'Hra ještě běží – záznam bude dostupný po jejím konci.' : 'Replay nenalezen: ' + gameId);
      return;
    }
    res.setHeader('Content-Type', 'text/html; charset=utf-8');
    const start = events.find(e => e.event === 'game_start'), admin = isAdmin(req), both = pick => ({ A: pick(start?.playerA), B: pick(start?.playerB) });
    if (admin) res.setHeader('Cache-Control', 'no-store');
    res.end(buildViewerHtml(gameId, publicReplay(events), admin ? { admin, decks: both(p => p?.deck), codes: both(p => playerBook.codeOf(p?.deviceId)) } : {}));
    return;
  }

  // ── GET /replay-data?id=<gameId> → raw JSON pole eventů ─────────────────
  if (path === '/replay-data') {
    const gameId = url.searchParams.get('id') || '';
    if (!gameId || !/^[0-9a-f-]{8,36}$/i.test(gameId)) {
      res.writeHead(400);
      res.end('{"error":"bad id"}');
      return;
    }
    const events = parseReplay(gameId);
    if (!events || !isFinished(events)) {
      res.writeHead(404);
      res.end(events ? '{"error":"game in progress"}' : '{"error":"not found"}');
      return;
    }
    res.setHeader('Content-Type', 'application/json; charset=utf-8');
    res.end(JSON.stringify(publicReplay(events)));
    return;
  }

  // ── POST /crash-report → uloží crash log z Android klienta ─────────────
  if (path === '/crash-report' && req.method === 'POST') {
    // Endpoint je veřejný a bez přihlášení → omez, kolik toho jedna adresa smí poslat,
    // a kolik hlášení se celkem drží na disku (jinak jím šel zaplnit disk).
    const ip = clientIp(req);
    if (!crashReportAllowed(ip)) {
      res.writeHead(429);
      res.end('{"error":"too many reports"}');
      return;
    }
    let body = '';
    let tooBig = false;
    req.on('data', chunk => {
      if (tooBig) return;
      body += chunk;
      if (body.length > CRASH_MAX_BYTES) {   // větší tělo nečteme dál a nic neukládáme
        tooBig = true;
        res.writeHead(413);
        res.end('{"error":"too large"}');
        req.destroy();
      }
    });
    req.on('end', () => {
      if (tooBig) return;
      try {
        const report   = JSON.parse(body);
        const ts       = new Date().toISOString().replace(/[:.]/g, '-');
        const type     = report.type === 'non_fatal' ? 'warn' : 'crash';
        const filename = `${type}_${ts}.json`;
        fs.writeFileSync(nodePath.join(CRASH_LOG_DIR, filename), JSON.stringify(report, null, 2), 'utf8');
        pruneCrashLogs();
        console.log(`[crash] Uložen ${filename} — ${JSON.stringify([report.screen, report.lastAction]).slice(0, 200)}`);
        res.setHeader('Content-Type', 'application/json');
        res.end('{"ok":true}');
      } catch (e) {
        res.writeHead(400);
        res.end('{"error":"bad json"}');
      }
    });
    return;
  }

  // ── GET /crash-logs → HTML přehled crash logů ────────────────────────────
  if (path === '/crash-logs') {
    if (!requireAdmin(req, res, url)) return;
    const files = fs.existsSync(CRASH_LOG_DIR)
      ? fs.readdirSync(CRASH_LOG_DIR).filter(f => f.endsWith('.json')).sort().reverse()
      : [];
    const rows = files.map(f => {
      let info = {};
      try { info = JSON.parse(fs.readFileSync(nodePath.join(CRASH_LOG_DIR, f), 'utf8')); } catch (_) {}
      return `<tr><td class="${f.startsWith('crash_') ? 'ban">Pád' : 'muted">Varování'}</td><td>${esc(info.timestamp || f)}</td><td>${esc(info.version || '?')}</td>
        <td>${esc(info.device || '?')}</td><td>${esc(info.screen || '?')}</td><td>${esc(info.lastAction || '?')}</td>
        <td><a href="/crash-log?id=${encodeURIComponent(f)}">Podrobnosti</a></td></tr>`;
    }).join('');
    res.setHeader('Content-Type', 'text/html; charset=utf-8');
    res.end(page({ title: 'pády aplikace', here: '/crash-logs', admin: true, wide: true, body: `<h1>Pády aplikace</h1>${slab('', files.length
      ? `<div class="scroll"><table><thead><tr><th>Typ</th><th>Čas</th><th>Verze</th><th>Zařízení</th><th>Obrazovka</th><th>Poslední akce</th><th></th></tr></thead><tbody>${rows}</tbody></table></div>`
      : '<p class="muted">Žádné hlášení.</p>')}` }));
    return;
  }

  // ── GET /crash-log?id=<filename> → detail jednoho logu ───────────────────
  if (path === '/crash-log') {
    if (!requireAdmin(req, res, url)) return;
    const id       = url.searchParams.get('id') || '';
    const filename = nodePath.basename(id); // bezpečnostní sanitace
    const filepath = nodePath.join(CRASH_LOG_DIR, filename);
    if (!filename.endsWith('.json') || !fs.existsSync(filepath)) {
      res.writeHead(404); res.end('Not found'); return;
    }
    let report = {};
    try { report = JSON.parse(fs.readFileSync(filepath, 'utf8')); } catch (_) {}
    const facts = [['Čas', report.timestamp], ['Verze', `${report.version || '?'} (${report.versionCode || '?'})`], ['Zařízení', report.device], ['Android', report.android],
      ['Vlákno', report.thread], ['Obrazovka', report.screen], ['Poslední akce', report.lastAction], ...(report.tag ? [['Kde', `${report.tag}: ${report.message || ''}`]] : [])];
    res.setHeader('Content-Type', 'text/html; charset=utf-8');
    res.end(page({ title: 'hlášení', here: '/crash-logs', admin: true, body: `<h1>${report.type === 'non_fatal' ? 'Varování' : 'Pád aplikace'}</h1>
      ${slab('', `<dl>${facts.map(([k, v]) => `<dt>${k}</dt><dd>${esc(v || '?')}</dd>`).join('')}</dl>`)}
      ${slab('Výpis chyby', `<pre>${esc(report.stacktrace || '(bez výpisu)')}</pre>`)}<p><a href="/crash-logs">Zpět na seznam</a></p>` }));
    return;
  }

  // ── GET /cards → katalog karet ─────────────────────────────────────────
  if (path === '/cards') {
    res.setHeader('Content-Type', 'text/html; charset=utf-8');
    res.end(buildCards({ admin: isAdmin(req) }));   // hotové HTML, skládá se jen hlavička
    return;
  }

  // ── GET / → HTML stats stránka ───────────────────────────────────────────
  if (path === '/' || path === '/stats') {
    const admin  = isAdmin(req);
    res.setHeader('Content-Type', 'text/html; charset=utf-8');
    res.end(admin ? buildHomeHtml(true) : cachedPage('page:home', () => buildHomeHtml(false)));
    return;
  }

  res.writeHead(404);
  res.end('Not found');
}

/** Hlavní stránka. Poslední hry (a tím jejich ID) vidí jen správce; žebříček je veřejný. */
function buildHomeHtml(admin) {
  const recent = admin ? listReplays().slice(0, 5) : [];
  return buildHome({
    admin, avatarOf: avatarOfCode, season: adminStore.currentSeason().current,
    online: new Set([...players.values()].map(p => p.deviceId || p.id)).size,
    normal: ratingSystem.getLeaderboard('normal', 50), superRandom: ratingSystem.getLeaderboard('super_random', 50),
    extra: recent.length ? slab('Poslední hry', replayTable(recent) + '<p><a href="/replays">Všechny záznamy</a></p>') : ''
  });
}

/** Obrázek hráče pro žebříček na webu. */
const avatarOfCode = code => { const id = code && playerBook.idOfCode(code); return id ? playerBook.infoOf(id).avatar : ''; };

// ── Správcovské stránky (seznam her, crash logy) ──────────────────────────────
// Klíč: ADMIN_KEY z prostředí, jinak data/admin_key.txt – při prvním startu se vygeneruje (do logu se nevypisuje).
// Správce ho zadá jednou na /admin, prohlížeč si ho pak pamatuje v cookie. V adrese se klíč nepřijímá: zůstal by
// v historii prohlížeče a v záznamech. Prázdný klíč neplatí nikdy, pustil by do správy každého.
const ADMIN_KEY = (() => {
  const fromEnv = (process.env.ADMIN_KEY || '').trim();
  if (fromEnv) return fromEnv;
  const file = nodePath.join(__dirname, 'data', 'admin_key.txt');
  try {
    const saved = fs.readFileSync(file, 'utf8').trim();
    if (saved) return saved;
    console.warn('[ADMIN] Soubor s klíčem je prázdný, vytvářím nový klíč.');
  } catch (_) {}
  const key = require('crypto').randomBytes(18).toString('base64url');
  try {
    fs.mkdirSync(nodePath.dirname(file), { recursive: true });
    fs.writeFileSync(file, key + '\n', { mode: 0o600 });
  } catch (e) { console.error('[ADMIN] Klíč nejde uložit:', e.message); }
  console.log(`[ADMIN] Vygenerován správcovský klíč, zobrazíš ho: sudo cat ${file}`);
  return key;
})();

function keyMatches(given) {
  const a = Buffer.from(String(given || '')), b = Buffer.from(ADMIN_KEY);
  return b.length > 0 && a.length === b.length && require('crypto').timingSafeEqual(a, b);
}

function isAdmin(req) {
  const cookie = (/(?:^|;\s*)termiti_admin=([^;]+)/.exec(req.headers.cookie || '') || [])[1];
  if (!cookie) return false;
  try { return keyMatches(decodeURIComponent(cookie)); } catch (_) { return false; }   // rozbité %xx
}

/** Jen pro správce: jinak 403 a přihlašovací formulář, který po přihlášení vrátí na stejnou stránku. */
function requireAdmin(req, res, url) {
  if (isAdmin(req)) return true;
  sendLogin(res, 403, req.method === 'GET' ? url.pathname + url.search : '/admin');
  return false;
}

function sendLogin(res, status, next, err = '') {
  res.writeHead(status, { 'Content-Type': 'text/html; charset=utf-8', 'Cache-Control': 'no-store' });
  res.end(buildLoginHtml(next, err));
}

/** Přihlášení přes /admin/login. Port 8765 je veřejný a nešifrovaný, klíč se proto bere jen přes bránu (https). */
function adminLogin(req, res) {
  if (!/^(::ffff:)?127\.|^::1$/.test(req.socket.remoteAddress || '')) { sendLogin(res, 403, '/admin', 'Přihlásit se jde jen přes adresu s https.'); req.resume(); return; }
  let body = '';
  req.on('data', c => { body += c; if (body.length > 2048) req.destroy(); });
  req.on('end', () => {
    const f = new URLSearchParams(body), want = f.get('next') || '';
    const next = /^\/(?![\/\\])[\x21-\x7e]*$/.test(want) ? want : '/admin';   // jen stránka tohoto webu
    if (!keyMatches((f.get('key') || '').trim())) { log('ADMIN', `Špatný klíč z ${clientIp(req)}`); sendLogin(res, 403, next, 'Klíč nesouhlasí.'); return; }
    res.writeHead(303, { Location: next, 'Set-Cookie': `termiti_admin=${encodeURIComponent(ADMIN_KEY)}; Path=/; HttpOnly; Secure; SameSite=Strict; Max-Age=2592000` });
    res.end();
  });
}

// ── WebSocket server (sdílí HTTP server) ──────────────────────────────────────

// maxPayload: větší zprávu knihovna odmítne a spojení zavře DŘÍV, než ji celou načte do paměti.
// Výchozí strop ws je 100 MB – na serveru s 1 GB paměti a bez swapu by jedna obří zpráva
// mohla proces shodit. Největší skutečná zpráva (JOIN/QUEUE_JOIN s balíčkem) má pod 2 kB.
const wss = new WebSocket.Server({ server: httpServer, path: PATH, maxPayload: 16 * 1024 });

// ── Limity proti přetížení a botům (hodnoty jdou přepsat proměnnými prostředí) ──
// MAX_PLAYERS: zátěžový test na serveru (2 vCPU, 1 GB, bez swapu) zvládl 1000 hráčů,
// 500 nechává rezervu na paměť a na omezený trvalý výkon malého cloudového stroje.
const MAX_PLAYERS          = Number(process.env.MAX_PLAYERS)          || 1000;   // spojení; hráč má až dvě
// Limity na IP jsou volnější, než by stačilo jednomu hráči: mobilní operátoři schovávají
// mnoho zákazníků za jednu veřejnou adresu (CGNAT), takže z jedné IP můžou hrát i cizí lidé.
const MAX_CONN_PER_IP      = Number(process.env.MAX_CONN_PER_IP)      || 20;  // současně z jedné IP (hráč má dvě: lobby a přátele)
const MAX_NEW_CONN_PER_MIN = Number(process.env.MAX_NEW_CONN_PER_MIN) || 60;  // nových za minutu z jedné IP
const JOIN_TIMEOUT_MS      = Number(process.env.JOIN_TIMEOUT_MS)      || 10_000; // spojení bez JOIN se zavře

const connsPerIp   = new Map();   // ip → počet otevřených spojení
const recentConnIp = new Map();   // ip → časy nových spojení za poslední minutu
setInterval(() => {               // úklid, ať mapy nerostou s každou IP, která se kdy připojila
  const cutoff = Date.now() - 60_000;
  for (const [ip, times] of recentConnIp) {
    const kept = times.filter(t => t > cutoff);
    if (kept.length) recentConnIp.set(ip, kept); else recentConnIp.delete(ip);
  }
}, 60_000).unref();

/**
 * Odmítnutí spojení: klient dostane ERROR se zprávou a spojení se zavře kódem 1000.
 * Kód 1000 je záměr – aplikace pak nezkouší reconnect a nepřepíše zprávu obecným
 * „spojení ztraceno"; hráči zůstane obrazovka chyby s tímhle textem a tlačítkem Zkusit znovu.
 */
function refuse(ws, msg) {
  try { ws.send(JSON.stringify({ type: 'ERROR', msg })); } catch (_) {}
  ws.close(1000, 'refused');
}

// Hráči v lobby: Map<WebSocket, { id, name, inQueue, gameId|null }>
const players = new Map();

// Matchmaking fronty
const queue      = [];        // normální / vlastní balíček
const superQueue = [];        // super náhodný (50 karet, 15/15/15/5)

// Aktivní hry: Map<gameId, GameSession>
const games = new Map();

// ── Plánovaná údržba ──────────────────────────────────────────────────────────
// Správce naplánuje údržbu (/admin/maintenance?in=<min>&msg=...), všichni připojení dostanou
// MAINTENANCE a nové verze klienta ukážou banner. MAINTENANCE_CLOSE_MIN před začátkem se zavře
// fronta: čekající se z ní vyřadí s ERROR code MAINTENANCE (starší klienti ho ukážou v lobby
// jako varování) a nové vstupy se odmítnou. Rozehrané hry doběhnou. Plán se ukládá do
// data/maintenance.json; po startu serveru po čase údržby se smaže (údržba proběhla).
const MAINTENANCE_CLOSE_MIN = 30;
const MAINTENANCE_FILE = nodePath.join(__dirname, 'data', 'maintenance.json');
let maintenance = null;   // { at: ms, msg: string } | null
let maintenanceTimer = null;
try {
  const m = JSON.parse(fs.readFileSync(MAINTENANCE_FILE, 'utf8'));
  if (m && m.at > Date.now()) maintenance = { at: m.at, msg: String(m.msg || '') };
  else fs.rmSync(MAINTENANCE_FILE, { force: true });
} catch (e) { /* žádná naplánovaná */ }

function maintenanceCloseAt() { return maintenance ? maintenance.at - MAINTENANCE_CLOSE_MIN * 60_000 : 0; }
/** Fronta je zavřená (blíží se údržba). */
function queueClosed() { return !!maintenance && Date.now() >= maintenanceCloseAt(); }
/** Zpráva pro klienty; at = 0 → údržba zrušena. */
function maintenanceMsg() {
  return maintenance
    ? { type: 'MAINTENANCE', at: maintenance.at, closeAt: maintenanceCloseAt(), msg: maintenance.msg, serverTimeMs: Date.now() }
    : { type: 'MAINTENANCE', at: 0, closeAt: 0, msg: '', serverTimeMs: Date.now() };
}
function queueClosedText() {
  const t = new Date(maintenance.at).toLocaleTimeString('cs-CZ', { hour: '2-digit', minute: '2-digit', timeZone: 'Europe/Prague' });
  return `Blíží se údržba serveru (${t}). Nové hry teď nejde začít.` + (maintenance.msg ? ' ' + maintenance.msg : '');
}
/** Zavře frontu: čekající vyřadí s vysvětlením. */
function closeQueueForMaintenance() {
  maintenanceTimer = null;
  if (!queueClosed()) return;
  for (const ws of [...queue, ...superQueue]) {
    removeFromQueue(ws);
    send(ws, { type: 'ERROR', code: 'MAINTENANCE', msg: queueClosedText() });
  }
  log('MAINT', 'Fronta zavřena před údržbou');
  broadcastCount();
}
function setMaintenance(m) {
  maintenance = m;
  if (maintenanceTimer) { clearTimeout(maintenanceTimer); maintenanceTimer = null; }
  try {
    if (m) { fs.mkdirSync(nodePath.dirname(MAINTENANCE_FILE), { recursive: true }); fs.writeFileSync(MAINTENANCE_FILE, JSON.stringify(m)); }
    else fs.rmSync(MAINTENANCE_FILE, { force: true });
  } catch (e) { console.error('[MAINT] Plán nejde uložit:', e.message); }
  if (m) maintenanceTimer = setTimeout(closeQueueForMaintenance, Math.max(0, maintenanceCloseAt() - Date.now()));
  const msg = JSON.stringify(maintenanceMsg());
  for (const ws of players.keys()) if (ws.readyState === WebSocket.OPEN) ws.send(msg);
  log('MAINT', m ? `Údržba naplánována na ${new Date(m.at).toISOString()}${m.msg ? ' – ' + m.msg : ''}` : 'Údržba zrušena');
}
/** Akce ze stránky /admin. Vrací text potvrzení, chybu hází. */
const personOf = id => ({ id, name: playerBook.infoOf(id)?.name ?? '?', code: playerBook.codeOf(id) });
const reportView = r => ({ ...r, by: personOf(r.by), who: personOf(r.who), msgs: (r.msgs || []).map(m => ({ ...m, bad: m.from === r.who })) });

// ── Data pro záložky správy (AdminPage.js) ─────────────────────────────────────
const ADMIN_TABS = { '/admin': 'overview', '/admin/reports': 'reports', '/admin/players': 'players', '/admin/bans': 'bans', '/admin/server': 'server' };
const maintView = () => ({ maintenance, closeAt: maintenanceCloseAt(), queueClosed: queueClosed(), closeMin: MAINTENANCE_CLOSE_MIN });
const onlineMap = () => new Map([...players.values()].map(p => [p.deviceId || p.id, { name: p.name, deviceId: p.deviceId, gameId: p.gameId, code: playerBook.codeOf(p.deviceId) }]));
const isBanned = id => !!adminStore.findBan(id, '');
/** Nahlášení s tím, co je o obou hráčích známo. */
function reportCase(r) {
  const on = chat.reportsOf(r.who).filter(x => x.who === r.who), info = id => playerBook.infoOf(id) || {};
  const v = reportView(r);
  return { ...v,
    by: { ...v.by, avatar: info(r.by).avatar, reportsMade: new Set(chat.reportsOf(r.by).filter(x => x.by === r.by).map(x => x.who)).size },
    who: { ...v.who, avatar: info(r.who).avatar, level: info(r.who).level, reports: on.length, reporters: new Set(on.map(x => x.by)).size,
      bans: adminStore.bansOf(r.who).length, warns: playerBook.warnsOf(r.who).length, banned: isBanned(r.who) } };
}
function crashSummary() {
  try {
    const stamp = f => f.slice(f.indexOf('_') + 1), files = fs.readdirSync(CRASH_LOG_DIR).filter(f => f.startsWith('crash_') && f.endsWith('.json')).sort();
    const from = new Date(Date.now() - 7 * 86_400_000).toISOString().replace(/[:.]/g, '-');
    const last = files.length ? JSON.parse(fs.readFileSync(nodePath.join(CRASH_LOG_DIR, files[files.length - 1]), 'utf8')) : null;
    return { week: files.filter(f => stamp(f) >= from).length, last: last && { at: last.timestamp, version: last.version, screen: last.screen } };
  } catch (_) { return { week: 0, last: null }; }
}
const adminData = {
  overview() {
    const replays = listReplays(), day = ms => new Date(ms).toLocaleDateString('sv-SE', { timeZone: 'Europe/Prague' });
    const counts = {}; for (const g of replays) counts[day(g.at)] = (counts[day(g.at)] || 0) + 1;
    const noon = Date.parse(day(Date.now()) + 'T12:00:00Z');
    return {
      online: [...onlineMap().values()],
      live: [...games.values()].map(g => ({ a: g.name.A, b: g.name.B, mode: g.mode, startedAt: g._logger?.startedAt || null })),
      queue: { normal: queue.length, super_random: superQueue.length },
      perDay: Array.from({ length: 14 }, (_, i) => day(noon - (13 - i) * 86_400_000)).map(d => ({ day: d, games: counts[d] || 0 })),
      recent: replays.slice(0, 8), reports: chat.listReports().slice(0, 3).map(reportCase), crashes: crashSummary(),
      uptimeSec: Math.round(process.uptime()), memMb: Math.round(process.memoryUsage().rss / 1048576),
      playersTotal: ratingSystem.listPlayers().length - ratingSystem.oldIds().length, season: adminStore.currentSeason(), ...maintView(),
    };
  },
  reports(url) {
    const done = chat.doneReports(), open = chat.listReports(), show = url.searchParams.get('show') === 'done' ? 'done' : 'open';
    return { show, counts: { open: open.length, done: done.length }, selected: url.searchParams.get('id'), list: (show === 'done' ? done.filter((r, i) => i < 100 || String(r.id) === url.searchParams.get('id')) : open).map(reportCase) };
  },
  players: url => ({ q: url.searchParams.get('q'), players: ratingSystem.listPlayers(), old: ratingSystem.oldIds().length, online: [...onlineMap().values()],
    reported: new Set(chat.listReports().map(r => r.who)), findBan: adminStore.findBan }),
  bans: () => ({ bans: adminStore.listBans() }),
  server: () => ({ ...maintView(), season: adminStore.currentSeason(), seasons: adminStore.listSeasons() }),
};

/** Zpráva po akci správce: v adrese je jen kód (?ok=unban), český text drží server minutu. */
let flash = { at: 0 };
function flashOf(url) {
  const shown = (url.searchParams.has('ok') || url.searchParams.has('err')) && Date.now() - flash.at < 60_000;
  return shown ? { ok: flash.ok, err: flash.err } : {};
}

function adminAction(f) {
  const text = runAdminAction(f), report = String(f.get('report') || '');
  if (report && ['ban', 'rename'].includes(f.get('action')) && chat.closeReport(report)) return text + ' Nahlášení je vyřízené.';
  return text;
}

function runAdminAction(f) {
  const action = f.get('action');
  if (action === 'maint') {
    const mins = parseFloat(f.get('in'));
    if (!Number.isFinite(mins) || mins <= 0 || mins > 7 * 24 * 60) throw new Error('Zadej počet minut (nejvýš 7 dní).');
    setMaintenance({ at: Date.now() + Math.round(mins * 60_000), msg: String(f.get('msg') || '').slice(0, 200) });
    return `Údržba naplánována za ${mins} min.`;
  }
  if (action === 'maintcancel') { setMaintenance(null); return 'Údržba zrušena.'; }
  if (action === 'ban') {
    const byCode = String(f.get('name') || '').trim();
    const found  = f.get('deviceId') ? null : playerBook.idOfCode(byCode);
    if (byCode.startsWith('#') && !found && !f.get('deviceId')) throw new Error(`Hráč s kódem ${byCode} neexistuje.`);
    const ban = adminStore.addBan({ deviceId: f.get('deviceId') || found, name: f.get('name'), reason: f.get('reason'), days: f.get('days') });
    // připojení hráči: z fronty ven a zpráva; rozehraná hra doběhne
    for (const [ws, p] of players) {
      if (adminStore.findBan(p.deviceId, p.name) !== ban) continue;
      if (p.inQueue) removeFromQueue(ws);
      if (!p.gameId) send(ws, { type: 'ERROR', code: 'BANNED', msg: adminStore.banText(ban) });
    }
    for (const [id, w] of watchers) if (adminStore.findBan(id, '') === ban) { send(w, { type: 'ERROR', code: 'BANNED', msg: adminStore.banText(ban) }); w.close(1000); }
    broadcastCount();
    log('ADMIN', `Ban: ${ban.name || '-'} / ${ban.deviceId || '-'} (${ban.until ? 'do ' + new Date(ban.until).toISOString() : 'trvale'}) ${ban.reason}`);
    return `Hráč ${ban.name || ban.deviceId} zabanován.`;
  }
  if (action === 'rename') {
    const id = String(f.get('deviceId') || ''), w = playerBook.forceRename(id, f.get('reason'));
    ratingSystem.rename(id, w.name);
    for (const p of players.values()) if (p.deviceId === id && !p.gameId) p.name = w.name;   // rozehraná hra doběhne pod starým
    const ws = watchers.get(id);
    if (ws) send(ws, { type: 'RENAMED', name: w.name, warn: playerBook.openWarn(id) });
    leaderboardCache.clear();
    refreshList(id); statusChanged(id);
    log('ADMIN', `Vynucené přejmenování #${playerBook.codeOf(id)} na ${w.name}`);
    return `Hráč ${w.old} se teď jmenuje ${w.name} a dostal varování.`;
  }
  if (action === 'unban') {
    if (!adminStore.removeBan(String(f.get('id') || ''))) throw new Error('Ban nenalezen.');
    log('ADMIN', 'Ban zrušen ' + f.get('id'));
    return 'Ban zrušen.';
  }
  if (action === 'report') {
    if (!chat.closeReport(String(f.get('id') || ''))) throw new Error('Nahlášení nenalezeno.');
    return 'Nahlášení vyřízeno.';
  }
  if (action === 'delete') {
    const d = ratingSystem.deletePlayer(String(f.get('deviceId') || ''));
    if (!d) throw new Error('Hráč nenalezen.');
    leaderboardCache.clear();
    log('ADMIN', `Smazán hráč "${d.name}"`);
    return `Hráč ${d.name} smazán ze žebříčku.`;
  }
  if (action === 'deleteold') {
    const n = ratingSystem.deleteOld();
    if (!n) throw new Error('Žádné staré účty bez čísla nejsou.');
    leaderboardCache.clear();
    log('ADMIN', `Smazáno ${n} starých účtů bez čísla`);
    return `Smazáno starých účtů bez čísla: ${n}. Záloha je v datech serveru.`;
  }
  if (action === 'season') {
    if (String(f.get('confirm') || '').trim().toUpperCase() !== 'NEW SEASON') throw new Error('Pro potvrzení napiš NEW SEASON.');
    const r = adminStore.startNewSeason(ratingSystem, ['normal', 'super_random']);
    leaderboardCache.clear();
    log('ADMIN', `Sezóna ${r.ended} uzavřena, začíná ${r.current}`);
    return `Sezóna ${r.ended} uzavřena a archivována, začala sezóna ${r.current}.`;
  }
  throw new Error('Neznámá akce.');
}

// Plán přežil restart → časovač zavření fronty znovu
if (maintenance) maintenanceTimer = setTimeout(closeQueueForMaintenance, Math.max(0, maintenanceCloseAt() - Date.now()));

// ── Reconnect ─────────────────────────────────────────────────────────────────
// Hráči, kteří se odpojili uprostřed hry a čekají na reconnect
// Map<deviceId (bez něj id spojení), { id, name, avatar, level, deviceId, gameId, side }>
// Návrat nemá pevnou lhůtu: hráč se může vrátit, dokud hra běží (propadlé tahy hlídá GameSession).
const disconnectedPlayers = new Map();

// ── Helpers ───────────────────────────────────────────────────────────────────

function send(ws, data) {
  if (ws.readyState === WebSocket.OPEN) {
    ws.send(JSON.stringify(data));
  }
}

// Počet hráčů online / ve frontě se rozesílá všem nejvýš jednou za COUNT_INTERVAL_MS.
// Dřív šel každým připojením, odpojením i vstupem do fronty hned všem hráčům – zátěž rostla
// s druhou mocninou počtu hráčů: 1000 hráčů připojených naráz (restart serveru) čekalo
// na WELCOME 33 s při 100 % procesoru (měřeno loadtest.js). Další volání během čekání
// se jen připojí k už naplánovanému odeslání, které pošle aktuální čísla.
const COUNT_INTERVAL_MS = 1000;
let countTimer  = null;
let countSentAt = 0;

function broadcastCount() {
  if (countTimer) return;
  const wait = Math.max(0, COUNT_INTERVAL_MS - (Date.now() - countSentAt));
  countTimer = setTimeout(() => {
    countTimer  = null;
    countSentAt = Date.now();
    const msg = JSON.stringify({
      type:   'COUNT',
      online: players.size,
      queue:  queue.length + superQueue.length
    });
    for (const ws of players.keys()) {
      if (ws.readyState === WebSocket.OPEN) ws.send(msg);
    }
  }, wait);
}

// ── Heartbeat (detekce "zombie" spojení) ───────────────────────────────────────
// Bez tohoto: když klient zmizí bez čistého FIN/RST (výpadek WiFi, OS uspí appku,
// zabitá appka na pozadí – běžné na mobilu), TCP socket zůstane na serveru
// v limbu a ws.readyState hlásí OPEN klidně donekonečna (dokud OS TCP stack
// timeout nevyprší – řádově hodiny). Hráč tak zůstane navždy "duch" v players/
// queue/superQueue: nafoukne online count (nekonzistentně mezi zařízeními, podle
// toho kdy který klient dostal broadcastCount()) a matchmaking dvou SKUTEČNĚ
// online hráčů selže, pokud fronta obsahuje ducha (tryMatchFromQueue ho sice
// při shiftu odfiltruje díky readyState kontrole, ale jen když se DO fronty
// dostane – jinak prostě zůstává jako "online", i když spojení je mrtvé).
//
// Standardní ws-library řešení: pravidelný ping, pokud klient neodpoví pong
// do dalšího intervalu → terminate() (spustí 'close' → standardní cleanup).
function heartbeat() { this.isAlive = true; }

// 10 s: mrtvé spojení se pozná do 20 s (dřív až do minuty – soupeři mezitím běžel čas naprázdno)
const HEARTBEAT_INTERVAL_MS = 10_000;
const heartbeatTimer = setInterval(() => {
  for (const ws of wss.clients) {
    if (ws.isAlive === false) {
      const p = players.get(ws);
      log('HEARTBEAT', `Zombie spojení ukončeno${p ? ` (${p.name})` : ''} – klient neodpověděl na ping`);
      ws.terminate();
      continue;
    }
    ws.isAlive = false;
    ws.ping();
  }
}, HEARTBEAT_INTERVAL_MS);
wss.on('close', () => clearInterval(heartbeatTimer));

function removeFromQueue(ws) {
  const idx = queue.indexOf(ws);
  if (idx !== -1) queue.splice(idx, 1);
  const si = superQueue.indexOf(ws);
  if (si !== -1) superQueue.splice(si, 1);
  const p = players.get(ws);
  if (p) p.inQueue = false;
  if (p?.room) leaveRoom(p);
}

function log(tag, msg) {
  const ts = new Date().toISOString().replace('T', ' ').slice(0, 19);
  console.log(`[${ts}] [${tag}] ${msg}`);
}

// ── Přátelé a výzvy ───────────────────────────────────────────────────────────
// Seznam přátel má vlastní spojení (FRIENDS_JOIN), otevřené po celou dobu, co je hra na obrazovce –
// výzva tak dojde i do menu. Zápas samotný běží v běžném lobby spojení: po přijetí výzvy dostanou oba
// ROOM_READY s číslem místnosti a vstoupí do ní zprávou QUEUE_JOIN { room }.

const watchers = new Map();   // ID účtu → spojení se seznamem přátel (ws.busy = hraje offline)
const invites  = new Map();   // id výzvy → { from, to, mode, timer }
const rooms    = new Map();   // id místnosti → { ids: [A, B], mode, waiting: Map<ID, ws>, timer }
const INVITE_MS = 30_000, ROOM_MS = 45_000;

const lobbyOf = id => { for (const p of players.values()) if (p.deviceId === id) return p; return null; };
function statusOf(id) {
  const p = lobbyOf(id), w = watchers.get(id);
  if (p?.gameId || disconnectedPlayers.has(id)) return 'playing';
  if (w) return w.busy ? 'playing' : 'online';
  return p ? 'online' : 'offline';
}
/** Stav, jak ho vidí přátelé: hráč se může ukázat jako „nerušit“ nebo offline. */
function shownStatus(id) {
  const st = statusOf(id), show = playerBook.showOf(id);
  if (show === 'offline') return 'offline';
  return show === 'dnd' && st === 'online' ? 'dnd' : st;
}
const sendList = id => { const w = watchers.get(id); if (w) send(w, { type: 'FRIENDS', code: playerBook.codeOf(id), ...friends.listFor(id, shownStatus, chat.unread) }); };

// Změny se sbírají: při startu zápasu se jich sejde několik naráz
const dirty = new Set();
let dirtyTimer = null;
function refreshList(id) {
  if (!id || !watchers.has(id)) return;
  dirty.add(id);
  if (!dirtyTimer) dirtyTimer = setTimeout(() => { dirtyTimer = null; const ids = [...dirty]; dirty.clear(); ids.forEach(sendList); }, 250);
}
function statusChanged(id) { if (id) for (const f of friends.friendsOf(id)) refreshList(f); }

function endInvite(id, reason) {
  const i = invites.get(id);
  if (!i) return;
  clearTimeout(i.timer);
  invites.delete(id);
  for (const who of [i.from, i.to]) { const w = watchers.get(who); if (w) send(w, { type: 'INVITE_END', id, reason }); }
}
/** Hráč odešel, začal hrát nebo přestal být přítelem: jeho výzvy neplatí. */
function dropInvites(id, reason) { for (const [k, i] of [...invites]) if (i.from === id || i.to === id) endInvite(k, reason); }

function closeRoom(id, tell) {
  const r = rooms.get(id);
  if (!r) return;
  clearTimeout(r.timer);
  rooms.delete(id);
  for (const ws of r.waiting.values()) {
    const p = players.get(ws);
    if (p) { p.inQueue = false; p.room = null; }
    if (tell) send(ws, { type: 'ERROR', code: 'ROOM_GONE', msg: 'Soupeř do zápasu nepřišel.' });
  }
}
function leaveRoom(p) {
  const id = p.room;
  p.room = null;
  const r = rooms.get(id);
  if (r) { r.waiting.delete(p.deviceId); closeRoom(id, true); }
}
function enterRoom(ws, player, id) {
  const r = rooms.get(id);
  if (!r || !r.ids.includes(player.deviceId)) { send(ws, { type: 'ERROR', code: 'ROOM_GONE', msg: 'Výzva už neplatí.' }); return; }
  player.inQueue = true;
  player.room = id;
  r.waiting.set(player.deviceId, ws);
  send(ws, { type: 'QUEUE_OK' });
  if (r.waiting.size < 2) return;
  const pair = [...r.waiting.values()];
  if (Math.random() < 0.5) pair.reverse();   // strana A začíná
  closeRoom(id, false);
  startMatch(pair[0], pair[1], r.mode, true);
}

function friendsLeft(ws) {
  if (watchers.get(ws.friendId) !== ws) return;
  watchers.delete(ws.friendId);
  playerBook.seen(ws.friendId);
  dropInvites(ws.friendId, 'OFFLINE');
  statusChanged(ws.friendId);
}

/** Zprávy ze spojení přátel. */
function friendsMessage(ws, msg) {
  const me = ws.friendId;
  switch (msg.type) {
    case 'PING': send(ws, { type: 'PONG' }); return;
    case 'RENAME_OK': playerBook.ackWarn(me, msg.at); return;
    case 'FRIENDS_STATUS':
    {
      const busy = msg.busy === true, was = ws.busy;
      const shown = msg.show !== undefined && playerBook.setShow(me, msg.show);
      if (was === busy && !shown) return;
      ws.busy = busy;
      if (busy && !was) dropInvites(me, 'BUSY');
      if (playerBook.showOf(me) !== 'online') for (const [k, i] of [...invites]) if (i.to === me) endInvite(k, 'BUSY');
      statusChanged(me);
      return;
    }
    case 'FRIEND': {
      // Hádání cizích kódů a zahlcování žádostmi
      const now = Date.now();
      ws.friendActs = (ws.friendActs || []).filter(t => now - t < 60_000);
      if (ws.friendActs.length >= 20) { send(ws, { type: 'FRIEND_NOTE', note: 'SLOW' }); return; }
      ws.friendActs.push(now);
      const code = String(msg.code ?? '');
      const { note, touched } = friends.act(me, String(msg.action), code);
      if (note === 'REMOVED' || note === 'BLOCKED') {
        const other = playerBook.idOfCode(code);
        for (const [k, i] of [...invites]) if ([i.from, i.to].includes(me) && [i.from, i.to].includes(other)) endInvite(k, 'CANCELLED');
      }
      send(ws, { type: 'FRIEND_NOTE', note, action: String(msg.action) });
      touched.forEach(refreshList);
      return;
    }
    // ── Zprávy mezi přáteli ──
    case 'CHAT_RULES': chat.agree(me); send(ws, { type: 'CHAT_RULES_OK' }); return;
    case 'CHAT_OPEN': case 'CHAT_READ': case 'CHAT_SEND': case 'CHAT_REPORT': {
      const other = playerBook.idOfCode(msg.code), code = Number(playerBook.codeOf(other)) || 0;
      const no = note => send(ws, { type: 'CHAT_NOTE', note, code });
      if (!other || !friends.areFriends(me, other)) return no('NOT_FRIENDS');
      if (msg.type === 'CHAT_OPEN') send(ws, { type: 'CHAT', code, messages: chat.list(me, other) });
      if (msg.type === 'CHAT_OPEN' || msg.type === 'CHAT_READ') { if (chat.markRead(me, other)) refreshList(me); return; }
      if (msg.type === 'CHAT_REPORT') {
        if (!chat.report(me, other, msg.reason)) return no('NOTHING');
        log('CHAT', `Nahlášený rozhovor: #${playerBook.codeOf(me)} → #${code}`);
        return no('REPORTED');
      }
      if (!chat.agreed(me)) return no('RULES');
      const now = Date.now();
      ws.chatActs = (ws.chatActs || []).filter(t => now - t < 15_000);
      if (ws.chatActs.length >= 8) return no('SLOW');
      const m = chat.add(me, other, msg.text);
      if (!m) return;
      ws.chatActs.push(now);
      send(ws, { type: 'CHAT_MSG', code, message: chat.view(m, me) });
      const w = watchers.get(other);
      if (w) { send(w, { type: 'CHAT_MSG', code: Number(playerBook.codeOf(me)), message: chat.view(m, other) }); refreshList(other); }
      return;
    }
    case 'INVITE': {
      const to = playerBook.idOfCode(msg.code);
      const no = reason => send(ws, { type: 'INVITE_END', reason });
      if (!to || !friends.areFriends(me, to)) return no('OFFLINE');
      if (queueClosed()) return no('MAINTENANCE');
      if (statusOf(me) !== 'online' || lobbyOf(me)?.inQueue) return no('BUSY');
      const w = watchers.get(to), there = shownStatus(to);
      if (!w || there === 'offline') return no('OFFLINE');
      if (there !== 'online' || lobbyOf(to)?.inQueue || [...invites.values()].some(i => i.to === to || i.from === to)) return no('BUSY');
      for (const [k, i] of [...invites]) if (i.from === me) endInvite(k, 'CANCELLED');
      const id = uuidv4(), mode = msg.mode === 'super_random' ? 'super_random' : 'normal';
      invites.set(id, { from: me, to, mode, timer: setTimeout(() => endInvite(id, 'EXPIRED'), INVITE_MS) });
      const card = x => ({ code: playerBook.codeOf(x), ...playerBook.infoOf(x), lastSeen: undefined });
      send(ws, { type: 'INVITE_SENT', id, to: card(to), mode, ttlMs: INVITE_MS });
      send(w,  { type: 'INVITE', id, from: card(me), mode, ttlMs: INVITE_MS });
      return;
    }
    case 'INVITE_CANCEL': { const i = invites.get(msg.id); if (i?.from === me) endInvite(msg.id, 'CANCELLED'); return; }
    case 'INVITE_ANSWER': {
      const i = invites.get(msg.id);
      if (!i || i.to !== me) { send(ws, { type: 'INVITE_END', id: msg.id, reason: 'EXPIRED' }); return; }
      if (msg.accept !== true) { endInvite(msg.id, 'DECLINED'); return; }
      if (statusOf(i.from) !== 'online' || statusOf(me) !== 'online') { endInvite(msg.id, 'BUSY'); return; }
      clearTimeout(i.timer);
      invites.delete(msg.id);
      const room = uuidv4();
      rooms.set(room, { ids: [i.from, i.to], mode: i.mode, waiting: new Map(), timer: setTimeout(() => closeRoom(room, true), ROOM_MS) });
      for (const x of [i.from, i.to]) { const w = watchers.get(x); if (w) send(w, { type: 'ROOM_READY', id: msg.id, room, mode: i.mode }); }
      log('INVITE', `Výzva přijata, místnost ${room} [${i.mode}]`);
      return;
    }
  }
}

/** Ověřený účet otevřel spojení přátel. */
function friendsJoin(ws, id, msg) {
  const typed = [...String(msg.name ?? '').replace(/[\x00-\x1F\x7F]/g, '').trim()].slice(0, 20).join(''), name = playerBook.nameFor(id, typed);
  const ban = adminStore.findBan(id, name);
  if (ban) { send(ws, { type: 'ERROR', code: 'BANNED', msg: adminStore.banText(ban) }); return; }
  playerBook.ensureCode(id);
  playerBook.setShow(id, msg.show);
  playerBook.seen(id, {
    name: name.length >= 2 && playerBook.nameAllowed(name) ? name : null,
    avatar: /^player_icon_\d{1,2}$/.test(msg.avatar) ? msg.avatar : null,
    level: Math.max(1, Math.min(9999, parseInt(msg.level) || 1)),
  });
  const old = watchers.get(id);
  ws.friendId = id;
  ws.busy = msg.busy === true;
  watchers.set(id, ws);
  if (old && old !== ws) old.close(1000);   // jiný telefon se stejným účtem, nebo mrtvé spojení
  send(ws, { type: 'FRIENDS_OK', auth: googleAuth.issuePass(id) ?? undefined, chat: true, chatRules: chat.agreed(id), name: name !== typed ? name : undefined, warn: playerBook.openWarn(id) });
  sendList(id);
  statusChanged(id);
}

// ── Matchmaking ───────────────────────────────────────────────────────────────

// Výsledky skončených her, dokud je appka nepotvrdí: deviceId → { gameId, match, msgs, undelivered, at }. Pošlou se po WELCOME.
const pendingResults = new Map();
const PENDING_RESULT_MS = 4 * 60_000;   // déle, než appka po výpadku zkouší spojení (180 s)
/**
 * Výsledek hry čeká na potvrzení (RESULT_ACK): spojení mohlo být při konci hry mrtvé, aniž to server věděl,
 * nebo hráč appku zavřel dřív, než výsledek uviděl. Rating je už zapsaný, opakované poslání nic nepočítá;
 * odměnu v appce hlídá gameId. Starší appka potvrzovat neumí → jen nedoručený výsledek a jen jednou.
 */
function sendPendingResult(ws, deviceId, canAck) {
  for (const [id, r] of pendingResults) if (Date.now() - r.at > PENDING_RESULT_MS) pendingResults.delete(id);
  const r = deviceId && pendingResults.get(deviceId);
  if (!r) return;
  if (!canAck) {
    pendingResults.delete(deviceId);
    for (const m of r.undelivered) send(ws, m);
    return;
  }
  if (r.match) send(ws, { ...r.match, type: 'GAME_RESUME' });
  for (const m of [r.msgs.filter(m => m.type === 'GAME_STATE').pop(), r.msgs.find(m => m.type === 'GAME_OVER')]) if (m) send(ws, m);
}

function tryMatchFromQueue(q, mode) {
  while (q.length >= 2) {
    const wsA = q.shift();
    const wsB = q.shift();

    const pA = players.get(wsA);
    const pB = players.get(wsB);

    const aOk = pA && wsA.readyState === WebSocket.OPEN;
    const bOk = pB && wsB.readyState === WebSocket.OPEN;

    if (!aOk && !bOk) continue;
    if (!aOk) { q.unshift(wsB); if (pB) pB.inQueue = true; continue; }
    if (!bOk) { q.unshift(wsA); if (pA) pA.inQueue = true; continue; }

    startMatch(wsA, wsB, mode);
  }
}

/** Začne zápas dvou připojených hráčů; [friendly] = výzva mezi přáteli, bez ratingu. */
function startMatch(wsA, wsB, mode, friendly = false) {
  const pA = players.get(wsA);
  const pB = players.get(wsB);
  pA.inQueue = false;
  pB.inQueue = false;

  const gameId = uuidv4();
  log('MATCH', `${pA.name} vs ${pB.name} | game ${gameId} [${mode}]`);

  pA.gameId = gameId; pB.gameId = gameId;
  pA.side   = 'A';    pB.side   = 'B';

  const ratingA = pA.deviceId ? ratingSystem.getRating(pA.deviceId, mode) : null;
  const ratingB = pB.deviceId ? ratingSystem.getRating(pB.deviceId, mode) : null;

  // Skóre v daném módu (výhry/prohry/remízy) – pro VS intro tabulku
  const packStats = (deviceId) => {
    const m = deviceId ? (ratingSystem.getStats(deviceId)?.modes?.[mode] ?? null) : null;
    return m ? { wins: m.wins || 0, losses: m.losses || 0, draws: m.draws || 0, games: m.games || 0 } : null;
  };
  const statsA = packStats(pA.deviceId);
  const statsB = packStats(pB.deviceId);

  // Pozadí bojiště – vybráno jednou serverem, posláno oběma, aby ho měli stejné.
  const background = pickBattleBackground();

  const foundA = { type: 'MATCH_FOUND', gameId, opponentName: pB.name, opponentAvatar: pB.avatar ?? '👺', opponentCardBackSkin: pB.cardBackSkin ?? 'card_back_frame', opponentCastleSkin: pB.castleSkin ?? 'castle_player', opponentWallSkin: pB.wallSkin ?? 'wall_player', opponentBannerSkin: pB.bannerSkin ?? null, opponentLevel: pB.level ?? 1, opponentRating: ratingB, myRating: ratingA, myStats: statsA, opponentStats: statsB, opponentActiveAbilities: pB.activeAbilities ?? [], side: 'A', mode, background, friendly: friendly || undefined, opponentCode: playerBook.codeOf(pB.deviceId) ?? undefined };
  const foundB = { type: 'MATCH_FOUND', gameId, opponentName: pA.name, opponentAvatar: pA.avatar ?? '👺', opponentCardBackSkin: pA.cardBackSkin ?? 'card_back_frame', opponentCastleSkin: pA.castleSkin ?? 'castle_player', opponentWallSkin: pA.wallSkin ?? 'wall_player', opponentBannerSkin: pA.bannerSkin ?? null, opponentLevel: pA.level ?? 1, opponentRating: ratingA, myRating: ratingB, myStats: statsB, opponentStats: statsA, opponentActiveAbilities: pA.activeAbilities ?? [], side: 'B', mode, background, friendly: friendly || undefined, opponentCode: playerBook.codeOf(pA.deviceId) ?? undefined };
  send(wsA, foundA);
  send(wsB, foundB);

  const onGameEnd = (gid) => {
    // Konec hry, který odpojenému hráči nedošel → schovat do jeho návratu
    const ended = games.get(gid);
    for (const s of ['A', 'B'])
      if (ended && ended.deviceId[s] && ended.leftSide !== s && ended.finalMsgs)
        pendingResults.set(ended.deviceId[s], { gameId: gid, match: ended.matchInfo?.[s], msgs: ended.finalMsgs[s], undelivered: ended.undelivered[s], at: Date.now() });
    // Vyčisti přes přímou WS referenci (standard)
    if (players.get(wsA)) { players.get(wsA).gameId = null; players.get(wsA).side = null; }
    if (players.get(wsB)) { players.get(wsB).gameId = null; players.get(wsB).side = null; }
    // Záchrana: pokud hráč reconnectoval s novou WS, stará reference je mrtvá →
    // projdeme všechny hráče a vymažeme gameId pro ty, kteří patřili do téhle hry.
    for (const [, p] of players) {
      if (p.gameId === gid) { p.gameId = null; p.side = null; }
    }
    if (ended) for (const s of ['A', 'B']) statusChanged(ended.deviceId[s]);
    games.delete(gid);
    for (const [n, d] of disconnectedPlayers) if (d.gameId === gid) disconnectedPlayers.delete(n);
    log('GAME', `Session ${gid} ukončena a uvolněna`);
    broadcastCount();
  };

  const session = new GameSession(gameId, wsA, pA.name, wsB, pB.name, pA.deckIds, pB.deckIds, onGameEnd, mode,
    pA.activeAbilities || [], pB.activeAbilities || [], pA.deviceId || null, pB.deviceId || null,
    pA.castleSkin || 'castle_player', pA.wallSkin || 'wall_player',
    pB.castleSkin || 'castle_player', pB.wallSkin || 'wall_player', background);
  session.bannerSkin = { A: pA.bannerSkin ?? null, B: pB.bannerSkin ?? null };   // prapory do GAME_STATE (obnova po restartu appky)
  session.matchInfo = { A: foundA, B: foundB };   // pro návrat do hry (i po restartu appky), viz resumeGame
  session.friendly = friendly;
  games.set(gameId, session);
  for (const p of [pA, pB]) { dropInvites(p.deviceId, 'BUSY'); statusChanged(p.deviceId); }
  try {
    session.start();
  } catch (err) {
    log('ERR', `session.start() selhalo pro game ${gameId}: ${err.message}`);
    log('ERR', err.stack);
    send(wsA, { type: 'GAME_ERROR', msg: 'Chyba při spouštění hry. Zkus to znovu.' });
    send(wsB, { type: 'GAME_ERROR', msg: 'Chyba při spouštění hry. Zkus to znovu.' });
    games.delete(gameId);
    pA.gameId = null; pA.side = null;
    pB.gameId = null; pB.side = null;
  }

  broadcastCount();
}

/** Ratingy a sezona do WELCOME – i při návratu rovnou do hry, jinak by po ní v lobby chyběly. */
function welcomeStats(deviceId) {
  const st = deviceId ? ratingSystem.getStats(deviceId) : null;
  return { online: players.size, queue: queue.length + superQueue.length, ratings: st ? st.modes : {}, season: adminStore.currentSeason().current, auth: googleAuth.issuePass(deviceId) ?? undefined, code: playerBook.codeOf(deviceId) ?? undefined };
}

/**
 * Hráč má rozehranou hru: vrať ho do ní. inGame řekne klientovi hned při vstupu do lobby, že se vrací do hry,
 * GAME_RESUME nese soupeře a zápas (stejná pole jako MATCH_FOUND) a pak přijde aktuální stav.
 */
function resumeGame(ws, session, side) {
  const p = players.get(ws);
  send(ws, { type: 'WELCOME', inGame: true, ...welcomeStats(p.deviceId) });
  if (session.matchInfo) send(ws, { ...session.matchInfo[side], type: 'GAME_RESUME' });
  session.resendStateTo(side, ws);
  if (maintenance) send(ws, maintenanceMsg());
}

function tryMatch() {
  tryMatchFromQueue(queue,      'normal');
  tryMatchFromQueue(superQueue, 'super_random');
}

// ── Příchozí spojení ──────────────────────────────────────────────────────────

// Poslední záchrana: neošetřená výjimka (i z časovače hry) nesmí ukončit proces –
// spadly by všechny rozehrané hry. Zaloguj ji a běž dál.
// Vypnutí a restart služby: dopsat zprávy, které ještě čekají na uložení
for (const sig of ['SIGTERM', 'SIGINT']) process.once(sig, () => { chat.flush(); process.exit(0); });
process.on('uncaughtException', (err) => {
  log('ERR', `uncaughtException: ${err && err.stack || err}`);
});
process.on('unhandledRejection', (err) => {
  log('ERR', `unhandledRejection: ${err && err.stack || err}`);
});

wss.on('connection', (ws, req) => {
  const url = req.url || '';
  if (!url.startsWith(PATH)) {
    ws.close(1008, 'wrong path');
    return;
  }

  const ip = clientIp(req);

  // ── Limity připojení ─────────────────────────────────────────────────────
  // wss.clients už obsahuje i toto nové spojení
  if (wss.clients.size > MAX_PLAYERS) {
    log('LIMIT', `Server plný (${wss.clients.size - 1}/${MAX_PLAYERS}) – odmítnuto ${ip}`);
    refuse(ws, 'Server je plný, zkus to prosím za chvíli.');
    return;
  }
  const now0   = Date.now();
  const recent = (recentConnIp.get(ip) || []).filter(t => t > now0 - 60_000);
  recent.push(now0);
  recentConnIp.set(ip, recent);
  if (recent.length > MAX_NEW_CONN_PER_MIN) {
    log('LIMIT', `Příliš mnoho nových spojení z ${ip} (${recent.length}/min)`);
    refuse(ws, 'Příliš mnoho pokusů o připojení, zkus to za minutu.');
    return;
  }
  const open = (connsPerIp.get(ip) || 0) + 1;
  if (open > MAX_CONN_PER_IP) {
    log('LIMIT', `Příliš mnoho spojení z ${ip} (${open})`);
    refuse(ws, 'Z tvé sítě je připojeno příliš mnoho hráčů.');
    return;
  }
  connsPerIp.set(ip, open);
  ws.on('close', () => {
    const left = (connsPerIp.get(ip) || 1) - 1;
    if (left > 0) connsPerIp.set(ip, left); else connsPerIp.delete(ip);
  });
  // Spojení, které se do JOIN_TIMEOUT_MS nepřihlásí (JOIN), jen drží místo → zavřít
  const joinTimer = setTimeout(() => {
    if (!players.has(ws) && !ws.friendId) { log('LIMIT', `Spojení z ${ip} bez JOIN – zavírám`); ws.terminate(); }
  }, JOIN_TIMEOUT_MS);
  ws.on('close', () => clearTimeout(joinTimer));

  log('+', `Spojení z ${ip}`);

  ws.isAlive = true;
  ws.on('pong', heartbeat);

  // ── Rate limiting ─────────────────────────────────────────────────────────
  let msgCount   = 0;
  let windowStart = Date.now();
  const MSG_LIMIT  = 30;   // max zpráv za okno
  const MSG_WINDOW = 1000; // ms

  /** true = účet už známe. Jinak ho ověří u Googlu a zprávu pak pošle znovu. */
  let raw0 = null;
  function withAccount(msg) {
    if (ws.account) return true;
    if (ws.identifying) return false;
    ws.authTries = (ws.authTries || 0) + 1;
    if (ws.authTries > 5) { ws.terminate(); return false; }   // každý pokus je dotaz na Google
    const raw = raw0;
    const sent = String(msg.deviceId ?? '').replace(/[\x00-\x1F\x7F]/g, '').trim().slice(0, 64);
    ws.identifying = true;
    googleAuth.identify(msg, googleAuth.isAccount(sent) ? '' : sent).then(who => {
      ws.identifying = false;
      if (ws.readyState !== WebSocket.OPEN) return;
      if (!who.id) {
        log('JOIN', `Odmítnut (${who.code})`);
        send(ws, { type: 'ERROR', code: who.code, msg: who.msg });
        return;
      }
      ws.account = who.id;
      ws.emit('message', raw, false);
    }).catch(e => { ws.identifying = false; log('ERR', `Ověření účtu: ${e.message}`); });
    return false;
  }

  ws.on('message', (raw) => {
    raw0 = raw;
    // Zkontroluj velikost zprávy
    if (raw.length > 8192) {
      log('RATELIMIT', `Příliš velká zpráva (${raw.length} B) od ${ip}`);
      return;
    }
    // Rate limit: max MSG_LIMIT zpráv za MSG_WINDOW ms
    const now = Date.now();
    if (now - windowStart > MSG_WINDOW) { msgCount = 0; windowStart = now; }
    msgCount++;
    if (msgCount > MSG_LIMIT * 3) {
      // Hrubé zaplavování (žádná normální hra se k tomu nepřiblíží) → odpojit
      log('RATELIMIT', `Flood od ${ip} (${msgCount} zpráv/${MSG_WINDOW}ms) – odpojuji`);
      ws.terminate();
      return;
    }
    if (msgCount > MSG_LIMIT) {
      if (msgCount === MSG_LIMIT + 1) log('RATELIMIT', `Flood od ${ip} (> ${MSG_LIMIT} zpráv/${MSG_WINDOW}ms) – zahazuji`);
      return;
    }

    let msg;
    try { msg = JSON.parse(raw); }
    catch { return; }
    // Platný JSON nemusí být objekt ("null", číslo, pole) – msg.type by pak vyhodilo
    // výjimku a bez záchytu shodilo celý server.
    if (!msg || typeof msg !== 'object' || Array.isArray(msg)) return;

    if (ws.friendId) { friendsMessage(ws, msg); return; }
    const player = players.get(ws);

    switch (msg.type) {
      // ── Spojení pro seznam přátel (vedle lobby) ──────────────────────────────
      case 'FRIENDS_JOIN': {
        if (player) return;
        if (!googleAuth.enabled) { send(ws, { type: 'ERROR', code: 'FRIENDS_OFF', msg: 'Přátelé potřebují ověřené účty.' }); return; }
        if (!withAccount(msg)) return;
        friendsJoin(ws, ws.account, msg);
        break;
      }


      // ── Registrace hráče ─────────────────────────────────────────────────────
      case 'JOIN': {
        if (player) {
          send(ws, { type: 'ERROR', msg: 'Už jsi přihlášen' });
          return;
        }
        // Kontrola verze protokolu – odmítni nekompatibilní (starší/novější) klienty.
        // Spojení nezavíráme, aby klient nespustil reconnect smyčku; jen odmítneme JOIN.
        if (msg.protocolVersion !== PROTOCOL_VERSION) {
          log('JOIN', `Odmítnut: protocolVersion klienta=${msg.protocolVersion}, server=${PROTOCOL_VERSION}`);
          send(ws, {
            type: 'VERSION_MISMATCH',
            server: PROTOCOL_VERSION,
            client: msg.protocolVersion ?? null,
            msg: 'Tvá verze hry je zastaralá. Aktualizuj aplikaci pro hraní online.'
          });
          return;
        }
        // Sanitizace jména: odstraň řídicí znaky, ponech jen tisknutelné znaky + mezery
        const rawName  = String(msg.name ?? '').replace(/[\x00-\x1F\x7F]/g, '').trim();
        const typed    = [...rawName].slice(0, 20).join(''); // slice po znacích (bezpečné pro emoji)
        const sentId   = String(msg.deviceId ?? '').replace(/[\x00-\x1F\x7F]/g, '').trim().slice(0, 64);
        const phoneId  = googleAuth.isAccount(sentId) ? '' : sentId;   // za účet se zařízení vydávat nesmí
        // Kdo to je, řekne Google. Ověření chvíli trvá; pak se tahle zpráva zpracuje znovu už s účtem.
        if (googleAuth.enabled && !withAccount(msg)) return;
        const deviceId = ws.account || phoneId;   // klíč hráče: ověřený účet, bez ověřování zařízení
        const name     = playerBook.nameFor(deviceId, typed);   // jméno zakázané správcem se nahradí
        if (!name) {
          send(ws, { type: 'ERROR', msg: 'Přezdívka nesmí být prázdná' });
          return;
        }
        if (name.length < 2) {
          send(ws, { type: 'ERROR', msg: 'Přezdívka musí mít alespoň 2 znaky' });
          return;
        }

        // ── Návrat po výpadku a druhé připojení téhož hráče ──────
        // Hráče určuje jen ID účtu. Přezdívku může mít víc lidí, takže podle ní se nic nehledá.
        const dp = deviceId ? disconnectedPlayers.get(deviceId) : null;
        if (dp) {
          disconnectedPlayers.delete(deviceId);
          const session = games.get(dp.gameId);
          log('RECONNECT', `Path1 "${name}" – session=${!!session} phase=${session?.phase}`);
          if (session && session.phase !== 'ended') {
            // Celý záznam hráče včetně vzhledu, schopností a jména, se kterým do hry šel
            players.set(ws, { ...dp, deviceId, inQueue: false });
            resumeGame(ws, session, dp.side);
            // Informovat soupeře
            const opp = dp.side === 'A' ? 'B' : 'A';
            session._send(opp, { type: 'OPPONENT_RECONNECTED' });
            log('RECONNECT', `"${dp.name}" se vrátil do hry ${dp.gameId}`);
            broadcastCount();
            return;
          }
          games.delete(dp.gameId);
          log('RECONNECT', `"${name}" se vrátil, ale hra ${dp.gameId} již skončila`);
        }

        for (const [existingWs, p] of [...players.entries()]) {
          if (!deviceId || p.deviceId !== deviceId) continue;
          // Staré spojení (výpadek, nebo jiný telefon se stejným účtem) končí. Kód 1000 a REPLACED:
          // druhý telefon se nesmí sám připojovat zpátky, jinak by se oba vyhazovali dokola.
          removeFromQueue(existingWs);
          players.delete(existingWs);
          send(existingWs, { type: 'ERROR', code: 'REPLACED', msg: 'Tvůj účet se připojil z jiného zařízení.' });
          existingWs.close(1000);
          if (p.gameId) {
            const session = games.get(p.gameId);
            log('RECONNECT', `Path2 "${name}" – session=${!!session} phase=${session?.phase}`);
            if (session && session.phase !== 'ended') {
              // Hra běží dál, jen na novém spojení a s celým záznamem hráče (vzhled, schopnosti, jméno)
              players.set(ws, { ...p, deviceId, inQueue: false });
              resumeGame(ws, session, p.side);
              log('RECONNECT', `"${p.name}" se vrátil do hry ${p.gameId}`);
              broadcastCount();
              return;
            }
            games.delete(p.gameId);
          }
          log('RECONNECT', `"${name}" se vrátil do lobby`);
        }

        if (!playerBook.nameAllowed(name)) {
          log('JOIN', 'Odmítnut: nevhodná přezdívka');
          send(ws, { type: 'ERROR', code: 'NAME_NOT_ALLOWED', msg: 'Tahle přezdívka není povolená. Změň si ji v profilu.' });
          return;
        }

        const rawAvatar = String(msg.avatar ?? '⚔️').replace(/[\x00-\x1F\x7F]/g, '').trim();
        const avatar = /^player_icon_\d{1,2}$/.test(rawAvatar)
            ? rawAvatar
            : ([...rawAvatar].slice(0, 2).join('') || '⚔️');
        const level  = Math.max(1, Math.min(9999, parseInt(msg.level) || 1));
        // Skin rubu karty – přijmi jen povolené hodnoty
        const KNOWN_CARD_BACKS = new Set([
          'card_back_frame', 'card_back_frame_2', 'card_back_frame_3',
          'card_back_frame_4', 'card_back_frame_5', 'card_back_frame_6', 'card_back_frame_7', 'card_back_frame_8',
          'card_back_goblin', 'card_back_baziny', 'card_back_trpaslik', 'card_back_citadela', 'card_back_drak', 'card_back_gehenna',
          'card_back_mag', 'card_back_kosti', 'card_back_havran', 'card_back_ruze', 'card_back_kraken',
          'card_back_slunce', 'card_back_hodiny', 'card_back_fenix', 'card_back_sever', 'card_back_had',
          'card_back_vlk', 'card_back_mesic', 'card_back_draci_oko', 'card_back_krystal', 'card_back_strom', 'card_back_maska', 'card_back_duch',
          'card_back_brana', 'card_back_drak_vejce', 'card_back_lucerna', 'card_back_mura',
          'card_back_srdce', 'card_back_pecet', 'card_back_koruna', 'card_back_kosa', 'card_back_kostky'
        ]);
        const cardBackSkin = KNOWN_CARD_BACKS.has(msg.cardBackSkin) ? msg.cardBackSkin : 'card_back_frame';
        // Skin hradu – přijmi jen povolené hodnoty
        const KNOWN_CASTLE_SKINS = new Set([
          // castle_player_4 = kampaňový hrad goblinů, hráč si ho vybrat nemůže
          'castle_player', 'castle_player_2', 'castle_player_3', 'castle_player_5',
          'castle_player_6', 'castle_player_7', 'castle_player_8', 'castle_player_9', 'castle_player_10',
          'castle_player_11', 'castle_player_12', 'castle_player_13',
          'castle_player_14', 'castle_player_15', 'castle_player_16', 'castle_player_17', 'castle_player_18',
          'castle_player_19', 'castle_player_20', 'castle_player_21',
          'castle_player_22', 'castle_player_23', 'castle_player_24', 'castle_player_25', 'castle_player_26', 'castle_player_27',
          'castle_player_28', 'castle_player_29', 'castle_player_30',
          'castle_player_31', 'castle_player_32', 'castle_player_33', 'castle_player_34', 'castle_player_35', 'castle_player_36', 'castle_player_37'
        ]);
        const castleSkin = KNOWN_CASTLE_SKINS.has(msg.castleSkin) ? msg.castleSkin : 'castle_player';
        // Skin hradby – přijmi jen povolené hodnoty
        const KNOWN_WALL_SKINS = new Set(['wall_player', 'wall_player2', 'wall_player3', 'wall_player4', 'wall_player5', 'wall_player6',
          'wall_player7', 'wall_player8', 'wall_player9', 'wall_player10', 'wall_player11',
          'wall_player12', 'wall_player13', 'wall_player14', 'wall_player15', 'wall_player16', 'wall_player17', 'wall_player18', 'wall_player19', 'wall_player20',
          'wall_player21', 'wall_player22', 'wall_player23', 'wall_player24', 'wall_player25', 'wall_player26', 'wall_player27', 'wall_player28', 'wall_player29', 'wall_player30']);
        const wallSkin = KNOWN_WALL_SKINS.has(msg.wallSkin) ? msg.wallSkin : 'wall_player';
        // Prapor (Profil → Vzhled) – přijmi jen povolené; neznámý = null → klient soupeři vylosuje
        const KNOWN_BANNERS = new Set(['banner_blue', 'banner_red', 'banner_green', 'banner_purple', 'banner_black',
          'banner_gold', 'banner_white', 'banner_orange', 'banner_wolf', 'banner_lion', 'banner_serpent', 'banner_sun',
          'banner_raven', 'banner_stag', 'banner_kraken', 'banner_rose', 'banner_eye',
          'banner_phoenix', 'banner_skull', 'banner_bear', 'banner_moon', 'banner_griffin', 'banner_tower',
          'banner_spider', 'banner_storm', 'banner_boar', 'banner_hourglass', 'banner_frost', 'banner_scorpion',
          'banner_axes', 'banner_sword', 'banner_bloodhand', 'banner_executioner', 'banner_chalice', 'banner_swords', 'banner_redsword', 'banner_deathhead',
          'banner_goblins', 'banner_swamp', 'banner_dwarves', 'banner_citadel', 'banner_dragon', 'banner_gehenna',
          'banner_mag', 'banner_kosti', 'banner_retezy', 'banner_ruka', 'banner_kosa']);
        const bannerSkin = KNOWN_BANNERS.has(msg.bannerSkin) ? msg.bannerSkin : null;
        // Pasivní schopnosti – přijmi max 2 známá ID, ignoruj neznámá (anti-cheat)
        const KNOWN_ABILITIES = new Set([
          'extra_castle','extra_wall','extra_magic','extra_attack','extra_stones','extra_chaos',
          'quick_draw','boost_attack','boost_build','boost_magic','boost_chaos','boost_random',
          'extra_hand_card','iron_bastion'
        ]);
        const rawAbilities    = Array.isArray(msg.activeAbilities) ? msg.activeAbilities : [];
        const activeAbilities = [...new Set(rawAbilities)]   // stejná schopnost dvakrát by se sečetla
          .filter(a => typeof a === 'string' && KNOWN_ABILITIES.has(a))
          .slice(0, 2);
        // Zabanovaný hráč se do lobby nedostane (návrat do rozehrané hry výš projde, fronta ho pak odmítne)
        const ban = adminStore.findBan(deviceId, name) || adminStore.findBan(phoneId, name);
        if (ban) {
          log('JOIN', `Odmítnut (ban): "${name}"`);
          send(ws, { type: 'ERROR', code: 'BANNED', msg: adminStore.banText(ban) });
          return;
        }
        if (googleAuth.isAccount(deviceId)) ratingSystem.moveToAccount(phoneId, deviceId);   // hodnocení z doby před účty
        if (googleAuth.enabled) playerBook.ensureCode(deviceId);
        ratingSystem.rename(deviceId, name);
        playerBook.seen(deviceId, { name, avatar: /^player_icon_/.test(avatar) ? avatar : null, level });
        players.set(ws, { id: uuidv4(), name, avatar, cardBackSkin, castleSkin, wallSkin, bannerSkin, level, deviceId, activeAbilities, inQueue: false, gameId: null, side: null });
        log('JOIN', `${name} (online: ${players.size})`);

        // Pošli hráči jeho aktuální rating pro všechny módy
        send(ws, { type: 'WELCOME', inGame: false, ...welcomeStats(deviceId) });
        if (maintenance) send(ws, maintenanceMsg());
        sendPendingResult(ws, deviceId, msg.resultAck === true);
        broadcastCount();
        break;
      }

      // ── Matchmaking ───────────────────────────────────────────────────────────
      case 'QUEUE_JOIN': {
        if (!player) { send(ws, { type: 'ERROR', msg: 'Nejsi přihlášen' }); return; }
        // Auto-cleanup: gameId je nastavené, ale hra už neexistuje (race condition / reconnect bug)
        if (player.gameId && !games.has(player.gameId)) {
          log('QUEUE', `${player.name}: stale gameId ${player.gameId} vymazán před vstupem do fronty`);
          player.gameId = null;
          player.side   = null;
        }
        if (player.inQueue || player.gameId) return;
        if (queueClosed()) { send(ws, { type: 'ERROR', code: 'MAINTENANCE', msg: queueClosedText() }); return; }
        const qBan = adminStore.findBan(player.deviceId, player.name);
        if (qBan) { send(ws, { type: 'ERROR', code: 'BANNED', msg: adminStore.banText(qBan) }); return; }

        // Výzva: režim určuje místnost, ne zpráva
        const room = msg.room ? rooms.get(String(msg.room)) : null;
        if (msg.room && !room) { send(ws, { type: 'ERROR', code: 'ROOM_GONE', msg: 'Výzva už neplatí.' }); return; }
        const mode = (room ? room.mode : msg.mode) === 'super_random' ? 'super_random' : 'normal';

        if (room && mode === 'super_random') {
          player.deckIds = null;
          enterRoom(ws, player, String(msg.room));
          return;
        } else if (mode === 'super_random') {
          // Super náhodný: ignoruj vlastní balíček, speciální fronta
          player.deckIds = null;
          player.inQueue = true;
          superQueue.push(ws);
          log('QUEUE', `${player.name} čeká v SUPER frontě (${superQueue.length})`);
        } else {
          // Normální fronta
          console.log(`[QUEUE_JOIN] ${player.name}: deckIds type=${typeof msg.deckIds}, isArray=${Array.isArray(msg.deckIds)}, length=${Array.isArray(msg.deckIds) ? msg.deckIds.length : 'N/A'}, raw=${JSON.stringify(msg.deckIds)?.slice(0,80)}`);
          const deckIds = Array.isArray(msg.deckIds) ? msg.deckIds : null;
          // Neplatný balíček odmítni hned s důvodem. Dřív se ve hře potichu nahradil
          // náhodným a hráč nevěděl, proč hraje s cizími kartami.
          const deckProblem = deckIds ? validateDeckIds(deckIds) : null;
          if (deckProblem) {
            log('QUEUE', `${player.name}: balíček odmítnut – ${deckProblem}`);
            send(ws, { type: 'ERROR', code: 'DECK_INVALID', msg: deckProblem });
            return;
          }
          player.deckIds = deckIds;
          if (room) { enterRoom(ws, player, String(msg.room)); return; }
          player.inQueue = true;
          queue.push(ws);
          log('QUEUE', `${player.name} čeká (${queue.length} ve frontě)${player.deckIds ? ' [vlastní balíček]' : ''}`);
        }

        send(ws, { type: 'QUEUE_OK', mode });
        broadcastCount();
        tryMatch();
        break;
      }

      case 'QUEUE_LEAVE': {
        if (!player) return;
        removeFromQueue(ws);
        log('QUEUE', `${player.name} opustil frontu`);
        broadcastCount();
        break;
      }

      // ── Keepalive ─────────────────────────────────────────────────────────────
      case 'PING': {
        send(ws, { type: 'PONG' });
        break;
      }

      // ── Appka výsledek hry zpracovala ─────────────────────────────────────────
      case 'RESULT_ACK': {
        const r = player?.deviceId && pendingResults.get(player.deviceId);
        if (r && r.gameId === msg.gameId) pendingResults.delete(player.deviceId);
        break;
      }

      // ── Mulligan potvrzení ────────────────────────────────────────────────────
      case 'MULLIGAN_DONE': {
        if (!player) return;
        const session = games.get(msg.gameId || player.gameId);
        // Ownership check: WS musí být účastník té konkrétní hry
        if (!session || (session.ws.A !== ws && session.ws.B !== ws)) {
          send(ws, { type: 'GAME_ERROR', code: 'GAME_GONE', msg: 'Hra nenalezena' }); return;
        }

        const returnIds = Array.isArray(msg.returnIds) ? msg.returnIds : [];
        // Chyba v jedné hře nesmí shodit server (viz uncaughtException níže) – zaloguj a pokračuj.
        try { session.handleMulligan(player.side, returnIds); }
        catch (err) { log('ERR', `handleMulligan ${player.gameId}: ${err.stack || err}`); }
        break;
      }

      // ── Herní akce ────────────────────────────────────────────────────────────
      case 'GAME_ACTION': {
        if (!player) return;
        const session = games.get(msg.gameId || player.gameId);
        // Ownership check: WS musí být účastník té konkrétní hry
        if (!session || (session.ws.A !== ws && session.ws.B !== ws)) {
          send(ws, { type: 'GAME_ERROR', code: 'GAME_GONE', msg: 'Hra nenalezena' }); return;
        }

        // Vzdání – okamžitě ukonči hru, soupeř vítězí
        if (msg.action === 'FORFEIT') {
          if (session.phase === 'ended') return; // dvojitý klik
          const winner = player.side === 'A' ? 'B' : 'A';
          log('FORFEIT', `${player.name} (${player.side}) se vzdal ve hře ${player.gameId}`);
          session._endGame(winner); // pošle GAME_OVER oběma + zavolá onEnd → vyčistí games mapu
          return;
        }

        const data = (msg.data && typeof msg.data === 'object' && !Array.isArray(msg.data)) ? msg.data : {};
        try { session.handleAction(player.side, msg.action, data); }
        catch (err) {
          log('ERR', `handleAction ${player.gameId} (${msg.action}): ${err.stack || err}`);
          send(ws, { type: 'GAME_ERROR', msg: 'Chyba při zpracování akce.' });
        }
        break;
      }

      default:
        log('WARN', `Neznámý typ zprávy: ${typeof msg.type === 'string' ? msg.type.slice(0, 40) : typeof msg.type}`);
    }
  });

  ws.on('close', (code) => {
    if (ws.friendId) friendsLeft(ws);
    const player = players.get(ws);
    if (player) {
      removeFromQueue(ws);

      if (player.gameId) {
        const session = games.get(player.gameId);
        if (session && session.phase !== 'ended') {
          const opponent = player.side === 'A' ? 'B' : 'A';

          // code 1000 = úmyslné odpojení (hráč klikl Vzdát se / Odejít)
          // → hru okamžitě ukonči, žádný reconnect
          if (code === 1000) {
            session.leftSide = player.side;   // odešel sám, výsledek už zná
            session._endGame(opponent);
            session._send(opponent, { type: 'OPPONENT_LEFT' });
            games.delete(player.gameId);
            log('RECONNECT', `"${player.name}" se úmyslně odpojil (1000) – hra ${player.gameId} ukončena`);
          } else {
            // Výpadek sítě / crash → hra běží dál, hráč se může vrátit
            disconnectedPlayers.set(player.deviceId || player.id, {
              ...player,            // i vzhled (rub, hrad, hradba) a schopnosti
              activeAbilities: player.activeAbilities ?? [],
              inQueue: false,
            });

            session.playerAway(player.side);
            log('RECONNECT', `"${player.name}" odpojen – hra ${player.gameId} běží dál`);
          }
        } else {
          games.delete(player.gameId);
        }
      }

      players.delete(ws);
      playerBook.seen(player.deviceId);
      statusChanged(player.deviceId);
      log('-', `${player.name} odpojen (kód ${code}) | online: ${players.size}`);
      broadcastCount();
    }
  });

  ws.on('error', (err) => {
    log('ERR', err.message);
  });
});

httpServer.listen(PORT, () => {
  log('START', `WebSocket:  ws://0.0.0.0:${PORT}${PATH}`);
  log('START', `HTTP API:   http://0.0.0.0:${PORT}/leaderboard?mode=normal`);
  log('START', `HTML stats: http://0.0.0.0:${PORT}/`);
});
