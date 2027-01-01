'use strict';

/**
 * HTML stránky správy serveru: /admin (jen správce) a veřejný archiv sezón /season.
 * Akce se posílají formuláři POST na /admin/action (viz server.js); destruktivní vyžadují potvrzení.
 */

const { esc, page, slab, ranking } = require('./Web');

const fmt = ms => ms ? new Date(ms).toLocaleString('cs-CZ', { timeZone: 'Europe/Prague', day: 'numeric', month: 'numeric', year: 'numeric', hour: '2-digit', minute: '2-digit' }) : '—';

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
          <input name="reason" placeholder="důvod" aria-label="Důvod" size="14"><input name="days" placeholder="dní / trvale" aria-label="Počet dní, prázdné = trvale" size="10">
          <button>Ban</button></form>`}
        ${p.onlyOnline ? '' : `<form class="inline" method="post" action="/admin/action" onsubmit="return confirm('Opravdu smazat hráče ${esc(String(p.name).replace(/['"\\]/g, ''))} ze žebříčku? Jde to vrátit jen ze zálohy.')">
          <input type="hidden" name="action" value="delete"><input type="hidden" name="deviceId" value="${esc(p.deviceId)}">
          <button class="danger">Smazat</button></form>`}
      </td></tr>`;
  }).join('');

  const banRows = d.bans.map(b => `<tr><td><b>${esc(b.name || '—')}</b><div class="muted">${esc(b.deviceId ? b.deviceId.slice(0, 12) + '…' : 'jen podle přezdívky')}</div></td>
    <td>${esc(b.reason || '—')}</td><td class="muted">${esc(fmt(b.at))}</td><td>${b.until ? esc(fmt(b.until)) : '<b>trvale</b>'}</td>
    <td><form class="inline" method="post" action="/admin/action"><input type="hidden" name="action" value="unban"><input type="hidden" name="id" value="${esc(b.id)}"><button>Zrušit ban</button></form></td></tr>`).join('');

  const reportRows = d.reports.map(r => `<details><summary><b>${esc(r.who.name)}</b> <span class="muted">#${esc(r.who.code)}</span> – nahlásil hráč ${esc(r.by.name)} <span class="muted">#${esc(r.by.code)}, ${esc(fmt(r.at))}</span></summary>
    <div class="scroll"><table><tbody>${r.msgs.map(m => `<tr><td class="muted">${esc(fmt(m.at))}</td><td>${m.bad ? `<b>${esc(r.who.name)}</b>` : esc(r.by.name)}</td><td>${esc(m.text)}</td></tr>`).join('')}</tbody></table></div>
    <form class="inline" method="post" action="/admin/action"><input type="hidden" name="action" value="ban"><input type="hidden" name="deviceId" value="${esc(r.who.id)}"><input type="hidden" name="name" value="${esc(r.who.name)}">
      <input name="reason" size="18" value="nevhodné zprávy" aria-label="Důvod"> <input name="days" size="12" placeholder="dní / trvale" aria-label="Počet dní, prázdné = trvale"><button class="danger">Zabanovat</button></form>
    <form class="inline" method="post" action="/admin/action"><input type="hidden" name="action" value="report"><input type="hidden" name="id" value="${esc(r.id)}"><button>Vyřízeno</button></form></details>`).join('');

  const maint = d.maintenance
    ? `<p>Naplánovaná údržba: <b>${esc(fmt(d.maintenance.at))}</b>${d.maintenance.msg ? ' – ' + esc(d.maintenance.msg) : ''}<br>
       Fronta se zavře: ${esc(fmt(d.closeAt))} ${d.queueClosed ? '<span class="ban">(už zavřená)</span>' : ''}</p>
       <form class="row" method="post" action="/admin/action"><input type="hidden" name="action" value="maintcancel"><button class="danger">Zrušit údržbu</button></form>`
    : '<p class="muted">Žádná údržba není naplánovaná.</p>';

  const seasonLinks = d.seasons.map(n => `<a href="/season?n=${n}">Sezóna ${n}</a>`).join(', ') || '<span class="muted">zatím žádná uzavřená</span>';

  return page({ title: 'správa', here: '/admin', admin: true, wide: true, body: `
<h1>Správa serveru</h1>
${d.ok ? `<p class="note ok">${esc(d.ok)}</p>` : ''}${d.err ? `<p class="note err">${esc(d.err)}</p>` : ''}
${slab(`Hráči (${d.players.length} v žebříčku, ${onlineList.length} online)`, `
  <form class="row" method="get" action="/admin"><input name="q" value="${esc(d.q || '')}" placeholder="jméno, #kód nebo ID" aria-label="Hledat hráče" size="28"><button>Hledat</button></form>
  <div class="scroll"><table><thead><tr><th>Hráč</th><th>Constructed</th><th>Super náhodný</th><th>Naposledy</th><th>Akce</th></tr></thead><tbody>${playerRows}</tbody></table></div>
  ${rows.length > shown.length ? `<p class="muted">Zobrazeno ${shown.length} z ${rows.length} – zúž hledání.</p>` : ''}`)}
${slab(`Bany (${d.bans.length})`, `
  ${d.bans.length ? `<div class="scroll"><table><thead><tr><th>Hráč</th><th>Důvod</th><th>Od</th><th>Do</th><th></th></tr></thead><tbody>${banRows}</tbody></table></div>` : '<p class="muted">Nikdo není zabanovaný.</p>'}
  <form class="row" method="post" action="/admin/action"><input type="hidden" name="action" value="ban">
    Ban podle kódu: <input name="name" size="8" placeholder="#4821" aria-label="Kód hráče"> <input name="reason" size="18" placeholder="důvod" aria-label="Důvod"> <input name="days" size="16" placeholder="dní / trvale" aria-label="Počet dní, prázdné = trvale"><button class="danger">Zabanovat</button></form>`)}
${slab(`Nahlášené rozhovory (${d.reports.length})`, reportRows || '<p class="muted">Nic nahlášeného.</p>')}
<div class="cols">
${slab('Údržba', `${maint}
  <form class="row" method="post" action="/admin/action"><input type="hidden" name="action" value="maint">
    Za <input name="in" size="4" value="60" aria-label="Za kolik minut"> min <input name="msg" size="26" placeholder="zpráva hráčům" aria-label="Zpráva hráčům"><button>Naplánovat</button></form>
  <p class="muted">Fronta se zavře ${d.closeMin} min před začátkem, rozehrané hry doběhnou.</p>`)}
${slab(`Sezóna ${d.season.current}`, `
  <p>${d.season.startedAt ? `Běží od ${esc(fmt(Date.parse(d.season.startedAt)))}. ` : ''}Archiv: ${seasonLinks}</p>
  <p class="muted">Uzavřením se konečný žebříček uloží do archivu a všem hráčům se vynuluje rating a statistiky. Jména zůstanou a uloží se záloha.</p>
  <form class="row" method="post" action="/admin/action" onsubmit="return confirm('Uzavřít sezónu ${d.season.current} a vynulovat všechny ratingy?')">
    <input type="hidden" name="action" value="season">
    Napiš NOVÁ SEZÓNA: <input name="confirm" size="14" aria-label="Potvrzení"> <button class="danger">Začít sezónu ${d.season.current + 1}</button></form>`)}
</div>` });
}

/** Veřejný archiv sezóny. */
function buildSeasonHtml(s, seasons, admin, avatarOf) {
  const labels = { normal: 'Constructed', super_random: 'Super náhodný' };
  const links = seasons.map(n => (s && n === s.season ? `<b>Sezóna ${n}</b>` : `<a href="/season?n=${n}">Sezóna ${n}</a>`)).join(' &nbsp; ');
  if (!s) return page({ title: 'sezóny', here: '/season', admin, body: `<h1>Archiv sezón</h1>${slab('', `<p style="text-align:center">${links || 'Zatím neskončila žádná sezóna.'}</p>`)}` });
  const lists = Object.entries(s.leaderboards || {}).filter(([, list]) => list.length);
  return page({ title: `sezóna ${s.season}`, here: '/season', admin, body: `<h1>Sezóna ${s.season}</h1>
<p class="status">${s.startedAt ? esc(fmt(Date.parse(s.startedAt))) + ' – ' : 'do '}${esc(fmt(Date.parse(s.endedAt)))}<br>${links}</p>
<div class="cols">${lists.map(([mode, list]) => ranking(esc(labels[mode] || mode), list.slice(0, 100), avatarOf)).join('')}</div>` });
}

module.exports = { buildAdminHtml, buildSeasonHtml };
