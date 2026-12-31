'use strict';
/**
 * Ověření hráče přes Google Play Games.
 *
 * Hra pošle v JOIN jednorázový kód (authCode). Server ho vymění u Googlu za přístupový token a zeptá se,
 * kterému hráči patří. ID hráče tak pochází od Googlu, ne ze hry, a nejde ho podvrhnout.
 * Po ověření dostane hra ve WELCOME podepsanou propustku (auth) pro návrat po výpadku – kód platí jen jednou.
 *
 * Zapíná se tajným klíčem klienta: GOOGLE_CLIENT_SECRET, nebo data/google_secret.txt. Bez něj server účty
 * nevyžaduje a hráče pozná podle zařízení jako dřív.
 * data/test_devices.txt = ID zařízení (jedno na řádek), která smí hrát bez účtu (testovací sestavení hry).
 */
const fs     = require('fs');
const path   = require('path');
const crypto = require('crypto');

const DATA      = path.join(__dirname, '..', 'data');
const CLIENT_ID = process.env.GOOGLE_CLIENT_ID || '339363613373-no1epvfgmveh74a6rg0jjbguep6hp873.apps.googleusercontent.com';
const APP_ID    = CLIENT_ID.split('-')[0];   // projekt Play Games = číslo na začátku ID klienta
const TOKEN_URL  = process.env.GOOGLE_TOKEN_URL  || 'https://oauth2.googleapis.com/token';
const VERIFY_URL = process.env.GOOGLE_VERIFY_URL || `https://games.googleapis.com/games/v1/applications/${APP_ID}/verify`;
const PASS_MS    = 12 * 60 * 60 * 1000;
const PREFIX     = 'g:';   // ID účtu v hodnocení a banech; ID zařízení takhle začínat nesmí

const readText = name => { try { return fs.readFileSync(path.join(DATA, name), 'utf8').trim(); } catch { return ''; } };

const secret  = (process.env.GOOGLE_CLIENT_SECRET || readText('google_secret.txt')).trim();
const enabled = secret !== '';

let passKey = null;
/** Klíč k podpisu propustek; přežije restart serveru. */
function key() {
  if (passKey) return passKey;
  passKey = readText('pass_key.txt');
  if (passKey.length < 32) {
    passKey = crypto.randomBytes(32).toString('hex');
    try {
      fs.mkdirSync(DATA, { recursive: true });
      fs.writeFileSync(path.join(DATA, 'pass_key.txt'), passKey, { mode: 0o600 });
    } catch (e) { console.error('[Auth] Klíč propustek se nepodařilo uložit:', e.message); }
  }
  return passKey;
}
const sign = body => crypto.createHmac('sha256', key()).update(body).digest('base64url');

/** Propustka pro ověřený účet; pro zařízení bez účtu null. */
function issuePass(account, now = Date.now()) {
  if (!enabled || !isAccount(account)) return null;
  const body = Buffer.from(JSON.stringify({ a: account, exp: now + PASS_MS })).toString('base64url');
  return `${body}.${sign(body)}`;
}

/** @returns účet z platné propustky, jinak null */
function readPass(pass, now = Date.now()) {
  const [body, mac, extra] = String(pass ?? '').split('.');
  if (!body || !mac || extra !== undefined) return null;
  const want = Buffer.from(sign(body)), got = Buffer.from(mac);
  if (want.length !== got.length || !crypto.timingSafeEqual(want, got)) return null;
  try {
    const p = JSON.parse(Buffer.from(body, 'base64url').toString('utf8'));
    return p.exp > now && isAccount(p.a) ? p.a : null;
  } catch { return null; }
}

const isAccount = id => typeof id === 'string' && id.startsWith(PREFIX);

async function askGoogle(url, init) {
  const res = await fetch(url, { ...init, signal: AbortSignal.timeout(8000) });
  const json = await res.json().catch(() => ({}));
  // Do logu jen kód chyby – v těle dotazu je tajný klíč a kód hráče
  if (!res.ok) throw new Error(`Google ${res.status} ${typeof json.error === 'string' ? json.error : json.error?.status ?? ''}`.trim());
  return json;
}

/** Vymění jednorázový kód za ID hráče. */
async function verifyCode(code) {
  const token = await askGoogle(TOKEN_URL, {
    method: 'POST',
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    body: new URLSearchParams({ client_id: CLIENT_ID, client_secret: secret, code, grant_type: 'authorization_code', redirect_uri: '' }),
  });
  const who = await askGoogle(VERIFY_URL, { headers: { Authorization: `Bearer ${token.access_token}` } });
  if (!/^[\w-]{1,60}$/.test(String(who.player_id ?? ''))) throw new Error('Google nevrátil ID hráče');
  return PREFIX + who.player_id;
}

/** Kdo se připojuje: @returns {{ id } | { code, msg }} */
async function identify(msg, deviceId) {
  if (deviceId && readText('test_devices.txt').split(/\s+/).includes(deviceId)) return { id: deviceId };
  const known = readPass(msg.authPass);
  if (known) return { id: known };
  const code = msg.authCode;
  if (typeof code !== 'string' || !code || code.length > 2048)
    return { code: 'AUTH_REQUIRED', msg: 'Pro online hru se přihlas účtem Google. Pokud přihlášení ve hře nevidíš, aktualizuj ji.' };
  try {
    return { id: await verifyCode(code) };
  } catch (e) {
    console.error('[Auth] Ověření se nepovedlo:', e.message);
    return { code: 'AUTH_FAILED', msg: 'Účet Google se nepodařilo ověřit. Zkus to znovu.' };
  }
}

module.exports = { enabled, identify, issuePass, readPass, isAccount };
