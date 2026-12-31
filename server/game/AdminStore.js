'use strict';

/**
 * Správa serveru: bany hráčů a sezóny žebříčku.
 *
 *   data/bans.json    = [{ id, deviceId, name, reason, at, until }]   (until = ms nebo null = trvale)
 *   data/season.json  = { current: N, startedAt: ISO }
 *   data/seasons/season-N.json         = konečný žebříček sezóny N (veřejný archiv)
 *   data/seasons/season-N-ratings.json = celá data ratingů před resetem (záloha, jen pro správce)
 *
 * Soubory se zapisují přes .tmp + přejmenování (soubor je vždy celý starý, nebo celý nový).
 */

const fs     = require('fs');
const path   = require('path');
const crypto = require('crypto');

const DATA_DIR    = path.join(__dirname, '..', 'data');
const BANS_FILE   = path.join(DATA_DIR, 'bans.json');
const SEASON_FILE = path.join(DATA_DIR, 'season.json');
const SEASONS_DIR = path.join(DATA_DIR, 'seasons');

function readJson(file, fallback) {
  try { return JSON.parse(fs.readFileSync(file, 'utf8')); } catch (e) { return fallback; }
}
function writeJson(file, data) {
  fs.mkdirSync(path.dirname(file), { recursive: true });
  const tmp = file + '.tmp';
  fs.writeFileSync(tmp, JSON.stringify(data, null, 2));
  fs.renameSync(tmp, file);
}
const norm = s => String(s || '').trim().toLowerCase();

// ── Bany ──────────────────────────────────────────────────────────────────────

let bans = readJson(BANS_FILE, []);
if (!Array.isArray(bans)) bans = [];

/** Platné bany (vypršené se při čtení vyřadí). */
function listBans() {
  const now = Date.now();
  const live = bans.filter(b => !b.until || b.until > now);
  if (live.length !== bans.length) { bans = live; writeJson(BANS_FILE, bans); }
  return bans;
}

/**
 * Ban, který se na hráče vztahuje, jinak null. Přezdívku může mít víc lidí, takže ban s ID platí jen pro to ID;
 * jméno v něm je pro správce. Podle přezdívky platí jen ban, který ID nemá.
 */
function findBan(deviceId, name) {
  const n = norm(name);
  return listBans().find(b => (b.deviceId && deviceId && b.deviceId === deviceId) || (!b.deviceId && b.name && n && norm(b.name) === n)) || null;
}

/** @param days 0/prázdné = trvale */
function addBan({ deviceId, name, reason, days }) {
  deviceId = String(deviceId || '').trim().slice(0, 64);
  name     = String(name || '').trim().slice(0, 20);
  if (!deviceId && !name) throw new Error('Chybí zařízení i přezdívka.');
  const d = Number(days);
  const ban = {
    id: crypto.randomBytes(6).toString('hex'), deviceId: deviceId || null, name: name || null,
    reason: String(reason || '').trim().slice(0, 200), at: Date.now(),
    until: Number.isFinite(d) && d > 0 ? Date.now() + Math.round(d * 86_400_000) : null,
  };
  bans.push(ban); writeJson(BANS_FILE, bans);
  return ban;
}

function removeBan(id) {
  const before = bans.length;
  bans = bans.filter(b => b.id !== id);
  if (bans.length !== before) writeJson(BANS_FILE, bans);
  return bans.length !== before;
}

/** Text pro zabanovaného hráče. */
function banText(ban) {
  const until = ban.until
    ? 'do ' + new Date(ban.until).toLocaleString('cs-CZ', { timeZone: 'Europe/Prague', day: 'numeric', month: 'numeric', year: 'numeric', hour: '2-digit', minute: '2-digit' })
    : 'trvale';
  return `Máš zablokovaný přístup k online hře (${until}).` + (ban.reason ? ` Důvod: ${ban.reason}` : '');
}

// ── Sezóny ────────────────────────────────────────────────────────────────────

let season = readJson(SEASON_FILE, null);
if (!season || !Number.isInteger(season.current)) season = { current: 1, startedAt: null };

function currentSeason() { return season; }

/** Archivované sezóny (čísla, sestupně). */
function listSeasons() {
  try {
    return fs.readdirSync(SEASONS_DIR).map(f => /^season-(\d+)\.json$/.exec(f)).filter(Boolean)
      .map(m => Number(m[1])).sort((a, b) => b - a);
  } catch (e) { return []; }
}

function readSeason(n) {
  if (!Number.isInteger(n) || n < 1) return null;
  return readJson(path.join(SEASONS_DIR, `season-${n}.json`), null);
}

/**
 * Uzavře aktuální sezónu: uloží konečné žebříčky a zálohu všech ratingů, pak ratingy vynuluje
 * (záznamy hráčů zůstanou, smažou se jen statistiky módů) a začne další sezóna.
 */
function startNewSeason(ratingSystem, modes) {
  const n = season.current;
  const now = new Date().toISOString();
  const leaderboards = {};
  for (const m of modes) leaderboards[m] = ratingSystem.getLeaderboard(m, Number.MAX_SAFE_INTEGER);
  writeJson(path.join(SEASONS_DIR, `season-${n}-ratings.json`), ratingSystem.exportAll());
  writeJson(path.join(SEASONS_DIR, `season-${n}.json`), { season: n, startedAt: season.startedAt, endedAt: now, leaderboards });
  ratingSystem.resetAllModes();
  season = { current: n + 1, startedAt: now };
  writeJson(SEASON_FILE, season);
  return { ended: n, current: season.current };
}

module.exports = { listBans, findBan, addBan, removeBan, banText, currentSeason, listSeasons, readSeason, startNewSeason };
