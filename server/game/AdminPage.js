'use strict';

/**
 * HTML stránky správy serveru: /admin (jen správce) a veřejný archiv sezón /season.
 * Akce se posílají formuláři POST na /admin/action (viz server.js); destruktivní vyžadují potvrzení.
 */

const { esc, page, slab, ranking } = require('./Web');
const { deckCode, deckCards, deckButton, fmtDur, COPY_JS } = require('./ReplayViewer');

const fmt = ms => ms ? new Date(ms).toLocaleString('cs-CZ', { timeZone: 'Europe/Prague', day: 'numeric', month: 'numeric', year: 'numeric', hour: '2-digit', minute: '2-digit' }) : '—';

const REASONS = { INSULT: 'urážky', THREAT: 'vyhrožování', HARASS: 'obtěžování', SPAM: 'spam nebo reklama', SCAM: 'podvod', OTHER: 'jiný důvod' };

const modeCell = m => m ? `<b>${m.rating}</b> <span class="muted">${m.wins}/${m.losses}/${m.draws} · ${m.games} her</span>` : '<span class="muted">—</span>';

/**
 * @param d {{ q, ok, err, players, online:Map<deviceId|name, {name, deviceId, gameId}>, bans, maintenance, closeAt,
 *             queueClosed, closeMin, season, seasons, findBan }}
 */
function buildAdminHtml(d) {
  const q = (d.q || '').trim().toLowerCase();
  const onlineList = [...d.online.values()];
  // hráči z žebříčku + připojení, kteří ještě nehráli (jde je zabanovat)
  const isOn = p => onlineList.some(o => p.deviceId && o.deviceId === p.deviceId);
  const rows = [...d.players].sort((a, b) => isOn(b) - isOn(a));   // připojení první, jinak podle posledního připojení
  for (const o of onlineList) if (!o.deviceId || !rows.some(p => p.deviceId === o.deviceId)) rows.unshift({ deviceId: o.deviceId || '', code: o.code, name: o.name, lastSeen: null, modes: {}, onlyOnline: true });
  const shown = rows.filter(p => !q || String(p.name).toLowerCase().includes(q) || String(p.deviceId).toLowerCase().includes(q) || (p.code && ('#' + p.code).includes(q))).slice(0, 300);

  const playerRows = shown.map(p => {
    const on = onlineList.find(o => (p.deviceId && o.deviceId === p.deviceId) || (!p.deviceId && o.name === p.name));
    const ban = d.findBan(p.deviceId, p.name);
    return `<tr>
      <td><b>${p.code ? `<a href="/admin/player?code=${p.code}">${esc(p.name)}</a>` : esc(p.name)}</b> ${p.code ? `<span class="muted">#${p.code}</span>` : ''} ${d.reports.some(r => r.who.id === p.deviceId) ? '<span class="ban">nahlášen</span>' : ''} ${on ? `<span class="on">● online${on.gameId ? ' (hraje)' : ''}</span>` : ''} ${ban ? '<span class="ban">ZABANOVÁN</span>' : ''}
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

  const reportRows = d.reports.map(r => `<details><summary><b><a href="/admin/player?code=${esc(r.who.code)}">${esc(r.who.name)}</a></b> <span class="muted">#${esc(r.who.code)}</span> – nahlásil hráč ${esc(r.by.name)} <span class="muted">#${esc(r.by.code)}, ${esc(fmt(r.at))}</span> – důvod: <b>${REASONS[r.reason] || 'neuveden'}</b></summary>
    <div class="scroll"><table><tbody>${r.msgs.map(m => `<tr><td class="muted">${esc(fmt(m.at))}</td><td>${m.bad ? `<b>${esc(r.who.name)}</b>` : esc(r.by.name)}</td><td>${esc(m.text)}</td></tr>`).join('')}</tbody></table></div>
    <form class="inline" method="post" action="/admin/action"><input type="hidden" name="action" value="ban"><input type="hidden" name="deviceId" value="${esc(r.who.id)}"><input type="hidden" name="name" value="${esc(r.who.name)}">
      <input name="reason" size="18" value="${r.reason && r.reason !== 'OTHER' ? REASONS[r.reason] : 'nevhodné zprávy'}" aria-label="Důvod"> <input name="days" size="12" placeholder="dní / trvale" aria-label="Počet dní, prázdné = trvale"><button class="danger">Zabanovat</button></form>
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
${slab(`Hráči (${d.players.length - d.old} v žebříčku, ${onlineList.length} online)`, `
  <form class="row" method="get" action="/admin"><input name="q" value="${esc(d.q || '')}" placeholder="jméno, #kód nebo ID" aria-label="Hledat hráče" size="28"><button>Hledat</button></form>
  <div class="scroll"><table><thead><tr><th>Hráč</th><th>Constructed</th><th>Super náhodný</th><th>Naposledy</th><th>Akce</th></tr></thead><tbody>${playerRows}</tbody></table></div>
  ${rows.length > shown.length ? `<p class="muted">Zobrazeno ${shown.length} z ${rows.length} – zúž hledání.</p>` : ''}
  ${d.old ? `<form class="row" method="post" action="/admin/action" onsubmit="return confirm('Smazat staré účty bez čísla (${d.old})? Kdo se pak poprvé přihlásí, svůj starý rating už nedostane.')">
    <input type="hidden" name="action" value="deleteold"><span>Staré účty bez čísla: <b>${d.old}</b>, v žebříčku se neukazují.</span> <button class="danger">Smazat všechny</button></form>` : ''}`)}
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
    Pro potvrzení napiš <b>NEW SEASON</b>: <input name="confirm" size="14" aria-label="Potvrzení"> <button class="danger">Začít sezónu ${d.season.current + 1}</button></form>`)}
</div>` });
}

const SHOW = { online: 'online', dnd: 'nerušit', offline: 'offline' }, STATUS = { online: '<span class="on">● online</span>', playing: '<span class="on">● hraje</span>', offline: 'offline' };
const MODES = { normal: 'Constructed', super_random: 'Super náhodný' };
const scroll = (head, rows) => `<div class="scroll"><table><thead><tr>${head.map(h => `<th>${h}</th>`).join('')}</tr></thead><tbody>${rows}</tbody></table></div>`;

/**
 * Přehled jednoho hráče.
 * @param d {{ ok, err, id, code, info, since, status, show, warns, stats, seasons:[{ season, mode, ...řádek žebříčku }], games, bans, reports, friends, blockedBy }}
 *   games = řádky z listReplays(), kde hráč hrál; reports = nahlášení na něj i od něj
 */
function buildPlayerHtml(d) {
  const now = Date.now(), act = '<form class="inline" method="post" action="/admin/action">' + `<input type="hidden" name="back" value="${d.code}">`;
  const played = d.games.map(g => {
    const a = g.idA === d.id;
    return { ...g, foe: a ? g.nameB : g.nameA, foeCode: a ? g.codeB : g.codeA, deck: a ? g.deckA : g.deckB, res: g.winner === 'DRAW' ? 'r' : !g.winner ? '' : (g.winner === 'A') === a ? 'v' : 'p' };
  });
  const who = (name, code) => (code ? `<a href="/admin/player?code=${code}">${esc(name)}</a> <span class="muted">#${code}</span>` : esc(name));
  const pct = (w, n) => (n ? Math.round(w / n * 100) + ' %' : '—');

  const statRows = Object.entries(MODES).map(([m, label]) => {
    const s = d.stats?.[m];
    return s ? `<tr><td>${label}</td><td class="big">${s.rating}</td><td>${s.wins} / ${s.losses} / ${s.draws}</td><td>${s.games}</td><td>${pct(s.wins, s.games)}</td></tr>` : '';
  }).join('') + d.seasons.map(s => `<tr><td class="muted">Sezóna ${s.season}, ${MODES[s.mode] || esc(s.mode)}</td><td>${s.rating} <span class="muted">(${s.rank}. místo)</span></td><td>${s.wins} / ${s.losses} / ${s.draws}</td><td>${s.games}</td><td>${pct(s.wins, s.games)}</td></tr>`).join('');

  const decks = new Map();
  for (const g of played) {
    if (!g.deck) continue;
    const key = deckCode(g.deck), e = decks.get(key) || { deck: g.deck, n: 0, w: 0, at: 0 };
    e.n++; if (g.res === 'v') e.w++; e.at = Math.max(e.at, g.at);
    decks.set(key, e);
  }
  const deckRows = [...decks.values()].sort((a, b) => b.at - a.at).map(e => `<tr><td class="muted">${esc(fmt(e.at))}</td><td>${e.n}</td><td>${e.w} <span class="muted">(${pct(e.w, e.n)})</span></td>
    <td><details><summary>${Object.keys(e.deck).length} různých karet</summary>${deckCards(e.deck).map(esc).join('<br>')}</details></td><td>${deckButton(d.info.name, e.deck, 'Zkopírovat')}</td></tr>`).join('');

  const RES = { v: '<span class="on">výhra</span>', p: '<span class="ban">prohra</span>', r: 'remíza', '': '<span class="muted">nedohráno</span>' };
  const gameRows = played.slice(0, 100).map(g => `<tr><td class="muted">${esc(fmt(g.at))}</td><td>${MODES[g.mode] || esc(g.mode)}</td><td>${who(g.foe, g.foeCode)}</td><td>${RES[g.res]}</td><td class="n">${fmtDur(g.durationSec)}</td>
    <td>${g.winner ? `<a href="/replay?id=${esc(g.gameId)}">Přehrát</a>` : ''}</td></tr>`).join('');

  const banRows = d.bans.map(b => {
    const live = !b.lifted && (!b.until || b.until > now);
    return `<tr><td>${esc(b.reason || '—')}</td><td class="muted">${esc(fmt(b.at))}</td><td>${b.until ? esc(fmt(b.until)) : 'trvale'}</td>
      <td>${live ? `<span class="ban">platí</span> ${act}<input type="hidden" name="action" value="unban"><input type="hidden" name="id" value="${esc(b.id)}"><button>Zrušit ban</button></form>` : b.lifted ? `<span class="muted">zrušen ${esc(fmt(b.lifted))}</span>` : '<span class="muted">vypršel</span>'}</td></tr>`;
  }).join('');
  const banned = d.bans.some(b => !b.lifted && (!b.until || b.until > now));

  const report = r => `<details${r.done ? '' : ' open'}><summary>${esc(fmt(r.at))} – důvod: <b>${REASONS[r.reason] || 'neuveden'}</b>, ${r.who.id === d.id ? 'nahlásil' : 'nahlášen'} ${r.who.id === d.id ? who(r.by.name, r.by.code) : who(r.who.name, r.who.code)} ${r.done ? '<span class="muted">(vyřízeno)</span>' : ''}</summary>
    <div class="scroll"><table><tbody>${r.msgs.map(m => `<tr><td class="muted">${esc(fmt(m.at))}</td><td>${m.bad ? `<b>${esc(r.who.name)}</b>` : esc(r.by.name)}</td><td>${esc(m.text)}</td></tr>`).join('')}</tbody></table></div>
    ${r.done ? '' : `${act}<input type="hidden" name="action" value="report"><input type="hidden" name="id" value="${esc(r.id)}"><button>Vyřízeno</button></form>`}</details>`;
  const on = d.reports.filter(r => r.who.id === d.id), by = d.reports.filter(r => r.by.id === d.id);
  const none = t => `<p class="muted">${t}</p>`;
  const icon = /^player_icon_\d+$/.test(d.info.avatar) ? `<img src="/web/${d.info.avatar}.webp" alt="" width="72" height="72" style="border:1px solid #7a5b38;vertical-align:middle;margin-right:14px">` : '';

  return page({ title: d.info.name, here: '/admin', admin: true, wide: true, body: `
<h1>${icon}${esc(d.info.name)} <span class="muted">#${d.code}</span></h1>
<p class="status">${STATUS[d.status] || ''}${d.show !== 'online' ? ` <span class="muted">(přátelům se ukazuje jako ${SHOW[d.show]})</span>` : ''} ${banned ? '<span class="ban">ZABANOVÁN</span>' : ''} &nbsp; <a href="/admin">Zpět na správu</a></p>
${d.ok ? `<p class="note ok">${esc(d.ok)}</p>` : ''}${d.err ? `<p class="note err">${esc(d.err)}</p>` : ''}
<div class="cols">
${slab('Profil', `<dl><dt>Úroveň</dt><dd>${d.info.level}</dd><dt>První připojení</dt><dd>${esc(fmt(d.since))}</dd><dt>Naposledy</dt><dd>${d.status === 'offline' ? esc(fmt(d.info.lastSeen)) : 'teď'}${d.show === 'offline' ? ' <span class="muted">(skrytý hráč, čas stojí)</span>' : ''}</dd><dt>ID účtu</dt><dd>${esc(d.id)}</dd></dl>
  ${banned ? '' : `<form class="row" method="post" action="/admin/action"><input type="hidden" name="back" value="${d.code}"><input type="hidden" name="action" value="ban"><input type="hidden" name="deviceId" value="${esc(d.id)}"><input type="hidden" name="name" value="${esc(d.info.name)}">
    <input name="reason" size="16" placeholder="důvod" aria-label="Důvod"><input name="days" size="11" placeholder="dní / trvale" aria-label="Počet dní, prázdné = trvale"><button class="danger">Zabanovat</button></form>`}
  <form class="row" method="post" action="/admin/action" onsubmit="return confirm('Přejmenovat hráče na náhodné jméno a poslat mu varování?')"><input type="hidden" name="back" value="${d.code}"><input type="hidden" name="action" value="rename"><input type="hidden" name="deviceId" value="${esc(d.id)}">
    <input name="reason" size="16" placeholder="důvod (nepovinný)" aria-label="Důvod přejmenování"><button>Vynutit přejmenování</button></form>`)}
${slab('Statistiky', statRows ? scroll(['Mód', 'Rating', 'V / P / R', 'Her', 'Úspěšnost'], statRows) : none('Zatím neodehrál hodnocený zápas.'))}
</div>
${slab(`Balíčky (${decks.size})`, deckRows ? scroll(['Naposledy', 'Her', 'Výher', 'Karty', ''], deckRows) + COPY_JS : none('Žádný balíček z Constructed za posledních 14 dní.'))}
${slab(`Zápasy za posledních 14 dní (${played.length})`, gameRows ? scroll(['Začátek', 'Mód', 'Soupeř', 'Výsledek', 'Délka', ''], gameRows) + (played.length > 100 ? none('Zobrazeno posledních 100.') : '') : none('Žádné zápasy.'))}
<div class="cols">
${slab(`Nahlášení na hráče (${on.length})`, on.map(report).join('') || none('Nikdo ho nenahlásil.'))}
${slab(`Koho nahlásil (${by.length})`, by.map(report).join('') || none('Nikoho.'))}
${slab(`Bany (${d.bans.length})`, banRows ? scroll(['Důvod', 'Od', 'Do', ''], banRows) : none('Nikdy nebyl zabanovaný.'))}
${slab(`Varování kvůli přezdívce (${d.warns.length})`, d.warns.length ? scroll(['Kdy', 'Původní jméno', 'Nové', 'Důvod', ''], d.warns.map(w => `<tr><td class="muted">${esc(fmt(w.at))}</td><td>${esc(w.old)}</td><td>${esc(w.name)}</td><td>${esc(w.reason || '—')}</td><td class="muted">${w.ack ? 'potvrdil ' + esc(fmt(w.ack)) : 'zatím neviděl'}</td></tr>`).join('')) : none('Žádné.'))}
${slab(`Přátelé (${d.friends.length})`, `${d.friends.map(f => who(f.name, f.code)).join(', ') || none('Nikoho nemá.')}${d.blockedBy ? `<p>Zablokovalo ho hráčů: <b>${d.blockedBy}</b></p>` : ''}`)}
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

/** Přihlášení správce. Klíč jde v těle formuláře, ne v adrese; [next] = kam po přihlášení. */
function buildLoginHtml(next, err) {
  return page({ title: 'přihlášení správce', here: '/admin', body: `<h1>Přihlášení správce</h1>
${err ? `<p class="note err">${esc(err)}</p>` : ''}
${slab('', `<form class="row" method="post" action="/admin/login"><input type="hidden" name="next" value="${esc(next)}">
  <label for="key">Správcovský klíč</label> <input id="key" name="key" type="password" size="30" autocomplete="current-password" required autofocus>
  <button>Přihlásit</button></form>`)}` });
}

module.exports = { buildLoginHtml, buildAdminHtml, buildPlayerHtml, buildSeasonHtml };
