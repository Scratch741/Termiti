'use strict';

/**
 * HTML stránky správy serveru: /admin (jen správce) a veřejný archiv sezón /season.
 * Akce se posílají formuláři POST na /admin/action (viz server.js); destruktivní vyžadují potvrzení.
 */

function esc(s) {
  return String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
}
const fmt = ms => ms ? new Date(ms).toLocaleString('cs-CZ', { timeZone: 'Europe/Prague', day: 'numeric', month: 'numeric', year: 'numeric', hour: '2-digit', minute: '2-digit' }) : '—';

const STYLE = `
  body{background:#0d0a0e;color:#ede0c4;font-family:sans-serif;padding:24px;max-width:1100px;margin:0 auto}
  h1{color:#d4a843;letter-spacing:3px}h2{color:#3dbfad;margin-top:34px;letter-spacing:1px;font-size:16px;border-bottom:1px solid #2a2330;padding-bottom:6px}
  table{width:100%;border-collapse:collapse;margin-top:8px;font-size:13px}
  th{background:#1a1320;color:#7a6e5f;font-size:11px;letter-spacing:1px;padding:6px 8px;text-align:left}
  td{padding:6px 8px;border-bottom:1px solid #1e1a2a;vertical-align:middle}
  tr:hover td{background:#13101a}
  .muted{color:#7a6e5f;font-size:11px}.ok{background:#1e3a22;border:1px solid #3c7a44;padding:8px 12px;border-radius:6px}
  .err{background:#3a1e1e;border:1px solid #7a3c3c;padding:8px 12px;border-radius:6px}
  .on{color:#6fdc8c;font-weight:bold}.ban{color:#e06060;font-weight:bold}
  input,button{background:#1a1320;color:#ede0c4;border:1px solid #3a3040;border-radius:5px;padding:5px 8px;font-size:12px}
  button{cursor:pointer;border-color:#d4a84366;color:#d4a843}button.danger{border-color:#e0606066;color:#e06060}
  form.inline{display:inline-flex;gap:4px;align-items:center;margin:0}
  a{color:#3dbfad}.box{background:#15111a;border:1px solid #2a2330;border-radius:8px;padding:12px 14px;margin-top:10px}
`;

function page(title, body) {
  return `<!DOCTYPE html><html lang="cs"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>${esc(title)}</title><style>${STYLE}</style></head><body>${body}</body></html>`;
}

const modeCell = m => m ? `<b>${m.rating}</b> <span class="muted">${m.wins}/${m.losses}/${m.draws} · ${m.games} her</span>` : '<span class="muted">—</span>';

/**
 * @param d {{ q, ok, err, players, online:Map<deviceId|name, {name, deviceId, gameId}>, bans, maintenance, closeAt,
 *             queueClosed, closeMin, season, seasons, findBan }}
 */
function buildAdminHtml(d) {
  const q = (d.q || '').trim().toLowerCase();
  const onlineList = [...d.online.values()];
  // hráči z žebříčku + připojení, kteří ještě nehráli (jde je zabanovat)
  const rows = [...d.players];
  for (const o of onlineList) if (!o.deviceId || !rows.some(p => p.deviceId === o.deviceId)) rows.unshift({ deviceId: o.deviceId || '', code: o.code, name: o.name, lastSeen: null, modes: {}, onlyOnline: true });
  const shown = rows.filter(p => !q || String(p.name).toLowerCase().includes(q) || String(p.deviceId).toLowerCase().includes(q) || (p.code && ('#' + p.code).includes(q))).slice(0, 300);

  const playerRows = shown.map(p => {
    const on = onlineList.find(o => (p.deviceId && o.deviceId === p.deviceId) || (!p.deviceId && o.name === p.name));
    const ban = d.findBan(p.deviceId, p.name);
    return `<tr>
      <td><b>${esc(p.name)}</b> ${p.code ? `<span class="muted">#${p.code}</span>` : ''} ${on ? `<span class="on">● online${on.gameId ? ' (hraje)' : ''}</span>` : ''} ${ban ? '<span class="ban">ZABANOVÁN</span>' : ''}
        <div class="muted" title="${esc(p.deviceId)}">${esc(p.deviceId || 'bez zařízení')}</div></td>
      <td>${modeCell(p.modes.normal)}</td><td>${modeCell(p.modes.super_random)}</td>
      <td class="muted">${p.lastSeen ? esc(fmt(Date.parse(p.lastSeen))) : (p.onlyOnline ? 'jen online' : '—')}</td>
      <td>
        ${ban ? '' : `<form class="inline" method="post" action="/admin/action">
          <input type="hidden" name="action" value="ban"><input type="hidden" name="deviceId" value="${esc(p.deviceId)}"><input type="hidden" name="name" value="${esc(p.name)}">
          <input name="reason" placeholder="důvod" size="12"><input name="days" placeholder="dní (prázdné = trvale)" size="14">
          <button>Ban</button></form>`}
        ${p.onlyOnline ? '' : `<form class="inline" method="post" action="/admin/action" onsubmit="return confirm('Opravdu smazat hráče ${esc(String(p.name).replace(/['"\\]/g, ''))} ze žebříčku? Jde to vrátit jen ze zálohy.')">
          <input type="hidden" name="action" value="delete"><input type="hidden" name="deviceId" value="${esc(p.deviceId)}">
          <button class="danger">Smazat</button></form>`}
      </td></tr>`;
  }).join('');

  const banRows = d.bans.map(b => `<tr><td><b>${esc(b.name || '—')}</b><div class="muted">${esc(b.deviceId ? b.deviceId.slice(0, 12) + '…' : 'jen podle přezdívky')}</div></td>
    <td>${esc(b.reason || '—')}</td><td class="muted">${esc(fmt(b.at))}</td><td>${b.until ? esc(fmt(b.until)) : '<b>trvale</b>'}</td>
    <td><form class="inline" method="post" action="/admin/action"><input type="hidden" name="action" value="unban"><input type="hidden" name="id" value="${esc(b.id)}"><button>Zrušit ban</button></form></td></tr>`).join('');

  const maint = d.maintenance
    ? `<div class="box">Naplánovaná údržba: <b>${esc(fmt(d.maintenance.at))}</b>${d.maintenance.msg ? ' – ' + esc(d.maintenance.msg) : ''}<br>
       Fronta se zavře: ${esc(fmt(d.closeAt))} ${d.queueClosed ? '<span class="ban">(už zavřená)</span>' : ''}
       <form class="inline" method="post" action="/admin/action" style="margin-left:10px"><input type="hidden" name="action" value="maintcancel"><button class="danger">Zrušit údržbu</button></form></div>`
    : '<div class="box muted">Žádná údržba naplánovaná.</div>';

  const seasonLinks = d.seasons.map(n => `<a href="/season?n=${n}">Sezóna ${n}</a>`).join(' · ') || '<span class="muted">zatím žádná uzavřená</span>';

  return page('Termiti – správa', `
<h1>⚙️ Správa serveru</h1>
<p class="muted"><a href="/">Žebříček</a> · <a href="/replays">Záznamy her</a> · <a href="/crash-logs">Pády aplikace</a> · <a href="/admin/maintenance">Údržba (JSON)</a></p>
${d.ok ? `<p class="ok">${esc(d.ok)}</p>` : ''}${d.err ? `<p class="err">${esc(d.err)}</p>` : ''}

<h2>🔧 Údržba</h2>${maint}
<form class="inline box" method="post" action="/admin/action"><input type="hidden" name="action" value="maint">
  Za <input name="in" size="4" value="60"> min, zpráva <input name="msg" size="40" placeholder="např. Nová verze 0.10.12"><button>Naplánovat</button>
  <span class="muted">Fronta se zavře ${d.closeMin} min před začátkem, rozehrané hry doběhnou.</span></form>

<h2>🏆 Sezóna</h2>
<div class="box">Aktuální sezóna: <b>${d.season.current}</b>${d.season.startedAt ? ` (od ${esc(fmt(Date.parse(d.season.startedAt)))})` : ''}<br>Archiv: ${seasonLinks}</div>
<form class="box" method="post" action="/admin/action" onsubmit="return confirm('Uzavřít sezónu ${d.season.current} a vynulovat všechny ratingy?')">
  <input type="hidden" name="action" value="season">
  Uzavřít sezónu ${d.season.current}: konečný žebříček se archivuje, všem hráčům se vynuluje rating a statistiky (jména zůstanou, záloha se uloží).<br>
  Pro potvrzení napiš <b>NOVÁ SEZÓNA</b>: <input name="confirm" size="14"> <button class="danger">Začít sezónu ${d.season.current + 1}</button></form>

<h2>🚫 Bany (${d.bans.length})</h2>
${d.bans.length ? `<table><tr><th>Hráč</th><th>Důvod</th><th>Od</th><th>Do</th><th></th></tr>${banRows}</table>` : '<div class="box muted">Nikdo není zabanovaný.</div>'}
<form class="inline box" method="post" action="/admin/action"><input type="hidden" name="action" value="ban">
  Ban podle kódu: <input name="name" size="14" placeholder="#4821"> <input name="reason" size="16" placeholder="důvod"> <input name="days" size="8" placeholder="dní"><button>Ban</button></form>

<h2>👥 Hráči (${d.players.length} v žebříčku, ${onlineList.length} online)</h2>
<form method="get" action="/admin" class="inline"><input name="q" value="${esc(d.q || '')}" placeholder="hledat jméno, #kód nebo ID" size="30"><button>Hledat</button></form>
<table><tr><th>Hráč</th><th>Constructed</th><th>Super náhodný</th><th>Naposledy</th><th>Akce</th></tr>${playerRows}</table>
${rows.length > shown.length ? `<p class="muted">Zobrazeno ${shown.length} z ${rows.length} – zúž hledání.</p>` : ''}
`);
}

/** Veřejný archiv sezóny. */
function buildSeasonHtml(s, seasons) {
  const labels = { normal: 'Constructed', super_random: 'Super Náhodný' };
  const links = seasons.map(n => `<a href="/season?n=${n}">Sezóna ${n}</a>`).join(' · ');
  if (!s) return page('Termiti – sezóny', `<h1>🏆 Archiv sezón</h1><p>${links || 'Zatím žádná uzavřená sezóna.'}</p><p><a href="/">← Aktuální žebříček</a></p>`);
  let body = `<h1>🏆 Sezóna ${s.season}</h1><p class="muted">${s.startedAt ? esc(fmt(Date.parse(s.startedAt))) + ' – ' : 'do '}${esc(fmt(Date.parse(s.endedAt)))}</p><p>${links} · <a href="/">Aktuální žebříček</a></p>`;
  for (const [mode, list] of Object.entries(s.leaderboards || {})) {
    if (!list.length) continue;
    body += `<h2>${esc(labels[mode] || mode)}</h2><table><tr><th>#</th><th>Hráč</th><th>Rating</th><th>W</th><th>L</th><th>Her</th></tr>` +
      list.slice(0, 100).map(p => `<tr><td>${p.rank}</td><td>${esc(p.name)}${p.code ? ` <span class="muted">#${p.code}</span>` : ''}</td><td><b>${p.rating}</b></td><td>${p.wins}</td><td>${p.losses}</td><td>${p.games}</td></tr>`).join('') + '</table>';
  }
  return page(`Termiti – sezóna ${s.season}`, body);
}

module.exports = { buildAdminHtml, buildSeasonHtml };
