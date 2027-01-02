'use strict';

const { esc, page, slab, ranking } = require('./Web');
const { deckCode, deckCards, fmtDur } = require('./ReplayViewer');

const TABS = {
  overview: ['/admin', 'Přehled'],
  reports: ['/admin/reports', 'Nahlášení'],
  players: ['/admin/players', 'Hráči'],
  bans: ['/admin/bans', 'Bany'],
  server: ['/admin/server', 'Údržba a sezóny']
};

const MODES = {
  normal: 'Constructed',
  super_random: 'Super náhodný'
};

const REASONS = {
  INSULT: 'Urážky',
  THREAT: 'Vyhrožování',
  HARASS: 'Obtěžování',
  SPAM: 'Spam nebo reklama',
  SCAM: 'Podvod',
  OTHER: 'Jiný důvod'
};

const STATUS = {
  online: 'Online',
  playing: 'Ve hře',
  offline: 'Offline'
};

const SHOW = {
  online: 'online',
  dnd: 'nerušit',
  offline: 'offline'
};

const ZONE = 'Europe/Prague';

const dateFormat = new Intl.DateTimeFormat('cs-CZ', {
  timeZone: ZONE,
  day: 'numeric',
  month: 'numeric',
  year: 'numeric',
  hour: '2-digit',
  minute: '2-digit'
});

const dayFormat = new Intl.DateTimeFormat('cs-CZ', {
  timeZone: ZONE,
  weekday: 'long',
  day: 'numeric',
  month: 'long',
  year: 'numeric'
});

const timeFormat = new Intl.DateTimeFormat('cs-CZ', {
  timeZone: ZONE,
  hour: '2-digit',
  minute: '2-digit'
});

const numberFormat = new Intl.NumberFormat('cs-CZ');

const own = (obj, key) => Object.prototype.hasOwnProperty.call(obj, key);
const array = value => Array.isArray(value) ? value : [];
const encode = value => encodeURIComponent(String(value ?? ''));
const present = value => value !== undefined && value !== null && value !== '';
const valueOrDash = value => present(value) ? esc(value) : '—';

function timestamp(value) {
  if (!present(value)) return NaN;
  if (typeof value === 'number') return value;
  return new Date(value).getTime();
}

function fmt(value) {
  const ms = timestamp(value);
  return Number.isFinite(ms) && Number.isFinite(new Date(ms).getTime())
    ? dateFormat.format(ms)
    : '—';
}

function dateHtml(value, short = false) {
  const ms = timestamp(value);
  if (!Number.isFinite(ms) || !Number.isFinite(new Date(ms).getTime())) return '—';
  return `<time datetime="${esc(new Date(ms).toISOString())}" title="${esc(fmt(ms))}">${esc(short ? timeFormat.format(ms) : fmt(ms))}</time>`;
}

function number(value) {
  if (!present(value)) return '—';
  const n = Number(value);
  return Number.isFinite(n) ? esc(numberFormat.format(n)) : '—';
}

function duration(seconds) {
  const n = Number(seconds);
  if (!present(seconds) || !Number.isFinite(n) || n < 0) return '—';
  const days = Math.floor(n / 86400);
  const hours = Math.floor(n % 86400 / 3600);
  const minutes = Math.floor(n % 3600 / 60);
  if (days) return `${days} d ${hours} h`;
  if (hours) return `${hours} h ${minutes} min`;
  if (minutes) return `${minutes} min`;
  return `${Math.floor(n)} s`;
}

function age(value, now = Date.now()) {
  const ms = timestamp(value);
  if (!Number.isFinite(ms)) return '—';
  const seconds = Math.max(0, Math.floor((now - ms) / 1000));
  return seconds < 60 ? 'méně než minutu' : duration(seconds);
}

function pct(wins, games) {
  const w = Number(wins);
  const n = Number(games);
  return Number.isFinite(w) && Number.isFinite(n) && n > 0
    ? `${Math.round(w / n * 100)} %`
    : '—';
}

function modeLabel(mode) {
  return own(MODES, mode) ? MODES[mode] : String(mode || '—');
}

function reasonLabel(reason) {
  return own(REASONS, reason) ? REASONS[reason] : 'Důvod neuveden';
}

function defaultReason(reason) {
  return own(REASONS, reason) && reason !== 'OTHER'
    ? REASONS[reason].toLocaleLowerCase('cs-CZ')
    : 'nevhodné zprávy';
}

function avatar(icon, size = 44) {
  if (typeof icon !== 'string' || !/^player_icon_\d+$/.test(icon)) return '';
  return `<img class="portrait" src="/web/${esc(icon)}.webp" width="${size}" height="${size}" alt="" loading="lazy" decoding="async">`;
}

function playerUrl(code) {
  return `/admin/player?code=${encode(code)}`;
}

function playerName(p, linked = true) {
  const name = `<bdi>${esc(p.name || 'Bez jména')}</bdi>`;
  const hasCode = present(p.code);
  const label = linked && hasCode
    ? `<a href="${esc(playerUrl(p.code))}">${name}</a>`
    : name;
  return `<span class="player-name">${label}${hasCode ? ` <span class="player-code">#${esc(p.code)}</span>` : ''}</span>`;
}

function person(p, size = 44) {
  return `<div class="person">${avatar(p.avatar, size)}<div>${playerName(p)}</div></div>`;
}

function hidden(name, value) {
  return `<input type="hidden" name="${esc(name)}" value="${esc(value)}">`;
}

function fields(data) {
  return Object.entries(data)
    .filter(([, value]) => value !== undefined && value !== null)
    .map(([name, value]) => hidden(name, value))
    .join('');
}

function empty(text) {
  return `<p class="empty-state">${esc(text)}</p>`;
}

function notices(d) {
  return `${d.ok ? `<p class="message success" role="status">${esc(d.ok)}</p>` : ''}
    ${d.err ? `<p class="message failure" role="alert">${esc(d.err)}</p>` : ''}`;
}

function section(title, content, id = '', extra = '') {
  return `<section class="admin-section"${id ? ` id="${esc(id)}"` : ''}>
    <div class="section-title"><h2>${esc(title)}</h2>${extra}</div>
    ${content}
  </section>`;
}

function table(headers, rows, caption, cls = '') {
  return `<div class="table-wrap" tabindex="0" role="region" aria-label="${esc(caption)}">
    <table class="${esc(cls)}">
      <caption class="sr-only">${esc(caption)}</caption>
      <thead><tr>${headers.map(h => `<th scope="col">${esc(h)}</th>`).join('')}</tr></thead>
      <tbody>${rows}</tbody>
    </table>
  </div>`;
}

function facts(items) {
  return `<dl class="facts">${items.map(([label, content]) =>
    `<dt>${esc(label)}</dt><dd>${content}</dd>`).join('')}</dl>`;
}

function actionForm(action, data, content, options = {}) {
  const { confirm = '', cls = 'action-form', report = false } = options;
  return `<form method="post" action="/admin/action" class="${esc(cls)}"${
    confirm ? ` data-confirm="${esc(confirm)}"` : ''
  }${report ? ' data-resolution' : ''}>
    ${hidden('action', action)}${fields(data)}
    ${content}
    ${confirm ? `<noscript><label class="confirmation"><input type="checkbox" required> ${esc(confirm)} Potvrzuji.</label></noscript>` : ''}
  </form>`;
}

function banForm(p, destination, options = {}) {
  const { byCode = false, reason = '', report, compact = false } = options;
  const data = {
    ...destination,
    ...(byCode ? {} : { deviceId: p.deviceId ?? p.id ?? '', name: p.name }),
    report
  };

  return actionForm('ban', data, `
    ${byCode ? `<label>Kód hráče
      <input name="name" placeholder="#4821" pattern="#[0-9]+" title="Zadej znak # a číslo hráče." required size="10" autocomplete="off">
    </label>` : ''}
    <label class="grow">Důvod
      <input name="reason" value="${esc(reason)}" placeholder="Důvod banu" size="${compact ? 16 : 24}">
    </label>
    <label>Počet dní
      <input name="days" type="number" min="1" step="1" inputmode="numeric" placeholder="Trvale" class="days-input">
    </label>
    <button class="danger">Udělit ban</button>
    <span class="form-help">Prázdný počet dní znamená trvalý ban.</span>
  `, {
    cls: 'action-form ban-form',
    confirm: byCode ? 'Udělit ban podle zadaného kódu?' : `Zabanovat hráče ${p.name || ''}?`,
    report: present(report)
  });
}

function renameForm(p, destination, report) {
  return actionForm('rename', {
    ...destination,
    deviceId: p.deviceId ?? p.id,
    report
  }, `
    <label class="grow">Důvod přejmenování
      <input name="reason" placeholder="Nepovinný" size="24">
    </label>
    <button>Vynutit přejmenování</button>
  `, {
    confirm: `Nahradit přezdívku ${p.name || ''} náhodným jménem a odeslat varování?${present(report) ? ' Nahlášení se uzavře.' : ''}`,
    report: present(report)
  });
}

function unbanForm(b, destination) {
  return actionForm('unban', { ...destination, id: b.id },
    '<button>Zrušit ban</button>',
    { confirm: `Zrušit ban${b.name ? ` pro ${b.name}` : ''}?` });
}

function closeReportForm(r, destination) {
  return actionForm('report', { ...destination, id: r.id },
    '<button class="resolve-button">V pořádku – uzavřít</button>',
    { report: true });
}

const CSS = `
  main.wide{max-width:1580px;padding-inline:clamp(12px,2.7vw,46px)}
  header{padding-top:15px}
  header img{width:min(300px,68vw)}
  header nav{margin-bottom:20px}
  header nav a{min-height:44px}
  .admin{
    --surface:#151216;
    --faint:#392f27;
    --bronze:#997447;
    --quiet:#c4b59f;
    --warm:#f0cc8c;
    --alert:#f49881;
    --positive:#a2d49a;
    min-width:0;
    overflow-wrap:anywhere;
    color:var(--text);
    font-size:16px
  }
  .admin *{min-width:0}
  .admin h1{text-align:left;margin:0;font-size:clamp(25px,2.2vw,36px);color:var(--light-gold)}
  .admin h2{font-size:clamp(18px,1.35vw,22px);padding:0}
  .admin h3{
    font:600 16px/1.4 var(--display);
    color:var(--warm);
    margin:0 0 8px
  }
  .admin p{margin:8px 0 14px}
  .admin a{display:inline-flex;align-items:center;min-height:40px;max-width:100%}
  .admin a:hover{text-decoration-color:currentColor}
  .admin button,.admin input,.admin select{
    max-width:100%;
    min-height:44px;
    font-size:16px;
    border-radius:0
  }
  .admin button{
    font-size:14px;
    white-space:normal;
    text-wrap:balance;
    transition:filter .15s,transform .15s;
    color:#f7d99d
  }
  .admin button:active{transform:translateY(1px)}
  .admin button:disabled{opacity:.65;cursor:wait}
  .admin input,.admin select{
    padding:8px 11px;
    border-color:#8c6b45;
    box-shadow:inset 0 2px 6px #0008
  }
  .admin input::placeholder{color:#b4a58f}
  .admin select{cursor:pointer}
  .admin label{
    display:flex;
    flex-direction:column;
    gap:4px;
    color:var(--quiet);
    font-size:15px
  }
  .admin label input,.admin label select{width:100%}
  .admin label.confirmation{
    flex-direction:row;
    align-items:center;
    color:var(--alert);
    min-height:44px
  }
  .admin .confirmation input{width:22px;min-height:22px;flex:none}
  .admin summary{
    cursor:pointer;
    color:var(--gold);
    min-height:44px;
    padding:10px 2px;
    user-select:none
  }
  .admin summary::marker{color:var(--bronze)}
  .admin summary:hover{color:var(--light-gold)}
  .admin details[open]>summary{color:var(--light-gold)}
  .admin :focus-visible{outline:2px solid #ffdc91;outline-offset:3px}
  .admin .muted,.admin .quiet,.admin .player-code{
    color:var(--quiet);
    font-size:14px;
    white-space:normal
  }
  .admin .on{color:var(--positive)}
  .admin .ban,.admin .negative{color:var(--alert)}
  .admin .eyebrow{font-size:13px;margin:0 0 5px;color:var(--quiet);letter-spacing:.13em}
  .admin .empty-state{color:var(--quiet);padding:14px 0;margin:0}
  .admin .message{
    padding:12px 16px;
    margin:0 0 18px;
    background:#100e10;
    border-block:1px solid var(--line)
  }
  .admin .success{color:var(--positive)}
  .admin .failure{color:var(--alert)}
  .admin .heading,.admin .section-title,.admin .spread{
    display:flex;
    flex-wrap:wrap;
    align-items:center;
    justify-content:space-between;
    gap:8px 20px
  }
  .admin .heading{margin-bottom:16px}
  .admin .tabs{
    display:flex;
    flex-wrap:wrap;
    justify-content:flex-start;
    gap:0 clamp(16px,2.7vw,44px);
    margin:0 0 22px;
    padding:0;
    max-width:none;
    background:#100e10b8;
    border-top:1px solid #57412c
  }
  .admin .tabs a{
    font:600 15px/1.35 var(--display);
    letter-spacing:.025em;
    padding:14px 3px 12px;
    min-height:50px;
    gap:8px;
    border-bottom:3px solid transparent
  }
  .admin .tabs a[aria-current]{
    color:var(--light-gold);
    border-color:#d6aa66;
    background:linear-gradient(transparent,#b5813419)
  }
  .admin .tab-count{
    font:700 17px/1 var(--body);
    color:var(--alert)
  }
  .admin .tab-count.zero{color:var(--quiet)}
  .admin .stone{
    background:linear-gradient(115deg,#171316ed,#100e12f5),url(/web/kov_kamen.webp);
    border-block:1px solid #765736;
    padding:clamp(16px,2vw,30px);
    box-shadow:0 12px 30px #0005
  }
  .admin .admin-section{margin:0 0 30px;scroll-margin-top:16px}
  .admin .admin-section:last-child{margin-bottom:0}
  .admin .section-title{
    padding:0 0 10px;
    margin:0 0 12px;
    border-bottom:1px solid #664d33
  }
  .admin .section-title>a{margin-block:-6px}
  .admin .columns{
    display:grid;
    grid-template-columns:minmax(0,1.6fr) minmax(290px,1fr);
    gap:clamp(24px,3vw,48px);
    align-items:start
  }
  .admin .equal{grid-template-columns:repeat(2,minmax(0,1fr))}
  .admin .stack{display:grid;gap:12px;align-content:start}
  .admin .action-form,.admin .tool-row{
    display:flex;
    flex-wrap:wrap;
    align-items:end;
    gap:10px 14px;
    margin:8px 0
  }
  .admin .action-form noscript{flex-basis:100%}
  .admin .grow{flex:1 1 190px}
  .admin .days-input{max-width:110px}
  .admin .form-help{
    flex-basis:100%;
    color:var(--quiet);
    font-size:14px
  }
  .admin .facts{
    grid-template-columns:minmax(100px,max-content) minmax(0,1fr);
    gap:8px 22px;
    align-items:baseline
  }
  .admin .facts dt{color:var(--quiet);font-size:15px}
  .admin .facts dd{margin:0}
  .admin .facts dd a{margin-block:-6px}
  .admin .table-wrap{
    overflow:auto;
    padding:3px;
    scrollbar-color:#86663e #110e10
  }
  .admin table{font-size:15px}
  .admin th{font-size:14px;white-space:normal;line-height:1.35;padding:9px 10px}
  .admin td{padding:10px;overflow-wrap:anywhere;border-color:var(--faint)}
  .admin td:first-child,.admin th:first-child{padding-left:3px}
  .admin td:last-child,.admin th:last-child{padding-right:3px}
  .admin td time{white-space:nowrap;color:var(--quiet);font-size:14px}
  .admin td .action-form{margin:0}
  .admin td a{margin-block:-3px}
  .admin .person{display:flex;align-items:center;gap:12px}
  .admin .portrait{
    flex:none;
    object-fit:cover;
    border:1px solid #987145;
    box-shadow:0 0 0 2px #090809,0 5px 10px #0006
  }
  .admin .player-name{font-weight:700;overflow-wrap:anywhere}
  .admin .player-name a{max-width:100%}
  .admin .player-code{font-weight:400;white-space:nowrap}
  .admin .account-id{
    display:block;
    font:13px/1.5 Consolas,monospace;
    color:var(--quiet);
    overflow-wrap:anywhere
  }
  .admin .line-list{list-style:none;padding:0;margin:0}
  .admin .line-list>li{padding:11px 0;border-bottom:1px solid var(--faint)}
  .admin .line-list>li:last-child{border-bottom:0}
  .admin .line-list .player-name a{margin-block:-6px}
  .admin .link-list{display:flex;flex-wrap:wrap;gap:0 20px;align-items:center}
  .admin .summary-line{
    display:flex;
    flex-wrap:wrap;
    align-items:baseline;
    gap:8px 28px;
    margin:0 0 24px;
    padding:0 0 18px;
    border-bottom:1px solid var(--line);
    color:var(--quiet)
  }
  .admin .summary-line strong{font:700 21px/1.3 var(--display);color:var(--warm)}
  .admin .summary-line .primary-number{font-size:34px;color:var(--light-gold)}
  .admin .activity{
    display:grid;
    grid-template-columns:repeat(14,minmax(0,1fr));
    align-items:end;
    gap:clamp(3px,.7vw,12px);
    list-style:none;
    margin:16px 0 0;
    padding:0
  }
  .admin .activity li{text-align:center}
  .admin .activity-value{font-size:14px;color:var(--warm);display:block}
  .admin .activity-track{
    display:flex;
    align-items:end;
    justify-content:center;
    height:114px;
    margin:6px 0;
    border-bottom:1px solid #856540;
    background:linear-gradient(transparent,#c59b5710)
  }
  .admin .activity-bar{
    width:min(30px,80%);
    height:var(--height);
    background:linear-gradient(90deg,#78522d,#cca15c 55%,#8d6435);
    box-shadow:inset 0 1px #e6ca8d
  }
  .admin .activity-day{font-size:13px;color:var(--quiet)}
  .admin .overview-report{
    display:block;
    padding:10px 0;
    text-decoration:none;
    border-bottom:1px solid var(--faint)
  }
  .admin .overview-report:hover{background:#e2bc760b}
  .admin .overview-report .spread{gap:4px 12px}
  .admin .overview-report .quiet{display:block}
  .admin .game-pair{display:flex;flex-wrap:wrap;align-items:center;gap:2px 10px}
  .admin .game-pair .versus{color:var(--quiet);font-style:italic}
  .admin .winner{color:var(--positive);font-weight:700}
  .admin .report-tools{
    display:flex;
    align-items:end;
    justify-content:space-between;
    flex-wrap:wrap;
    gap:10px 24px;
    margin-bottom:16px
  }
  .admin .report-filters{display:flex;flex-wrap:wrap;gap:4px 24px}
  .admin .report-filters a{
    color:var(--quiet);
    font-size:17px;
    text-decoration:none;
    gap:8px;
    border-bottom:2px solid transparent;
    padding:6px 0
  }
  .admin .report-filters a[aria-current]{color:var(--light-gold);border-color:var(--gold)}
  .admin .report-filters strong{font-size:19px}
  .admin .sort-label{flex-direction:row;align-items:center;gap:12px}
  .admin .sort-label select{width:auto}
  .admin .inbox{
    display:grid;
    grid-template-columns:clamp(290px,25vw,390px) minmax(0,1fr);
    background:linear-gradient(110deg,#161316ed,#100e11f5),url(/web/kov_kamen.webp);
    border-block:1px solid #82623c;
    box-shadow:0 14px 30px #0006;
    align-items:start
  }
  .admin .queue{
    border-right:1px solid #59452e;
    background:#0b0a0c70;
    align-self:stretch
  }
  .admin .queue-heading{
    display:flex;
    align-items:center;
    justify-content:space-between;
    padding:18px 17px 12px;
    border-bottom:1px solid var(--line)
  }
  .admin .queue-heading h2{font-size:17px}
  .admin .case-list{
    list-style:none;
    padding:0;
    margin:0;
    overflow:auto;
    max-height:clamp(500px,78vh,1000px);
    scrollbar-color:#86663e #110e10
  }
  .admin .case-list li{margin:0;padding:0}
  .admin .case-link{
    display:grid;
    grid-template-columns:auto minmax(0,1fr);
    gap:12px;
    position:relative;
    padding:17px 16px;
    border-bottom:1px solid var(--faint);
    text-decoration:none;
    color:var(--text);
    transition:background-color .15s
  }
  .admin .case-link.no-image{grid-template-columns:minmax(0,1fr)}
  .admin .case-link:hover{background-color:#c49c5913}
  .admin .case-link[aria-current]{
    background:linear-gradient(100deg,#4a3423a6,#30251d99);
    box-shadow:inset 0 1px #8f693e,inset 0 -1px #8f693e
  }
  .admin .case-link[aria-current] .player-name{color:var(--light-gold)}
  .admin .case-link:focus-visible{outline-offset:-4px}
  .admin .case-link .portrait{margin-top:4px}
  .admin .case-link .player-name{font-size:17px}
  .admin .case-reason{display:block;margin:3px 0;color:var(--text)}
  .admin .case-meta{
    display:flex;
    flex-wrap:wrap;
    justify-content:space-between;
    gap:2px 10px;
    font-size:14px;
    color:var(--quiet)
  }
  .admin .repeat{color:#f0bb83}
  .admin .case-detail{padding:clamp(16px,2vw,30px)}
  .admin .case-detail:focus{outline:none}
  .admin .case-top{margin-bottom:16px}
  .admin .case-top h2{font-size:clamp(22px,1.8vw,28px)}
  .admin .case-top .quiet{margin:5px 0 0}
  .admin .case-people{
    display:grid;
    grid-template-columns:repeat(2,minmax(0,1fr));
    gap:16px 30px;
    padding:15px 0;
    border-block:1px solid var(--line)
  }
  .admin .case-people .person{gap:13px}
  .admin .case-people .player-name{font-size:19px}
  .admin .case-people .player-name a{margin-block:-5px}
  .admin .case-people .eyebrow{margin-bottom:8px}
  .admin .accused-label{color:var(--alert)}
  .admin .case-body{
    min-height:330px;
    display:grid;
    grid-template-columns:minmax(0,1fr) minmax(190px,24%);
    gap:clamp(16px,2vw,30px);
    padding:20px 0
  }
  .admin .chat-heading{
    display:flex;
    align-items:baseline;
    justify-content:space-between;
    gap:10px;
    margin-bottom:8px
  }
  .admin .chat-heading h3{margin:0}
  .admin .chat{
    min-height:120px;
    max-height:clamp(300px,46vh,650px);
    overflow:auto;
    padding:12px clamp(8px,1.25vw,18px) 18px;
    background:#09080abc;
    box-shadow:inset 0 3px 16px #0006;
    scrollbar-color:#86663e #110e10
  }
  .admin .day-divider{
    display:flex;
    align-items:center;
    justify-content:center;
    gap:12px;
    margin:10px 0 16px;
    color:var(--quiet);
    font-size:14px;
    text-align:center
  }
  .admin .day-divider::before,.admin .day-divider::after{
    content:"";
    height:1px;
    flex:1;
    background:var(--line)
  }
  .admin .chat-message{display:flex;flex-direction:column;align-items:flex-start;margin:0 0 14px}
  .admin .chat-message.accused{align-items:flex-end}
  .admin .chat-author{
    display:flex;
    align-items:baseline;
    flex-wrap:wrap;
    gap:3px 10px;
    font-size:14px;
    color:#b5cbe4;
    margin:0 2px 4px
  }
  .admin .accused .chat-author{color:#f4b39b;justify-content:flex-end}
  .admin .chat-author time{font-size:13px;color:var(--quiet)}
  .admin .bubble{
    max-width:86%;
    background:#242832;
    padding:10px 14px;
    color:#f1e8da;
    white-space:pre-wrap;
    overflow-wrap:anywhere;
    line-height:1.55;
    border-radius:0 8px 8px 8px
  }
  .admin .accused .bubble{background:#402b24;border-radius:8px 0 8px 8px;color:#ffead8}
  .admin .chat-message:last-child{margin-bottom:0}
  .admin .context{padding-top:1px}
  .admin .context h3{margin-bottom:12px}
  .admin .context dl{display:block}
  .admin .context dt{font-size:14px;color:var(--quiet);margin-top:13px}
  .admin .context dd{font-size:19px;color:var(--warm);margin:0}
  .admin .context .ban-state{margin-top:18px;padding-top:12px;border-top:1px solid var(--line)}
  .admin .decision{
    border-top:1px solid #8a653d;
    padding:18px 0 0;
    background:linear-gradient(#ba8b4310,transparent 90px)
  }
  @media(min-width:900px) and (min-height:640px){.admin .decision{position:sticky;bottom:0;z-index:2;background:#151015;padding:12px 0 10px}}
  .admin .decision-more{display:flex;flex-wrap:wrap;align-items:center;gap:4px 26px;margin-top:8px}
  .admin .decision-more>.quiet{margin:0 0 0 auto}
  .admin .decision-more details{margin:0}
  .admin .decision-more details[open]{flex-basis:100%}
  .admin .case-people>div{display:flex;flex-wrap:wrap;align-items:center;gap:2px 14px}
  .admin .case-people>div>.eyebrow{flex-basis:100%;margin:0 0 4px}
  /* Ve správě je důležitý obsah, logo stačí malé */
  body:has(.admin) header{padding-top:12px}
  body:has(.admin) header img{width:min(230px,60vw)}
  body:has(.admin) header nav{margin:2px auto 12px;padding-bottom:6px}
  .admin .decision h3{margin:0}
  .admin .decision .action-form{margin:0}
  .admin .decision .decision-top{margin-bottom:14px}
  .admin .decision .ban-choices{align-items:end;gap:8px}
  .admin .ban-choices .grow{flex-basis:210px}
  .admin .ban-buttons{display:flex;flex-wrap:wrap;gap:6px}
  .admin .decision details{margin-top:12px}
  .admin .decision details .action-form{padding:4px 0 12px}
  .admin .decision .resolve-button{color:#d8f1bd}
  .admin .mobile-back{display:none}
  .admin .queue-empty{padding:20px}
  .admin .search-form{margin:0 0 18px}
  .admin .search-form .grow{max-width:550px}
  .admin .players-table{min-width:820px}
  .admin .players-table td:first-child{width:29%}
  .admin .players-table td:last-child{width:21%}
  .admin .players-table .account-id{max-width:320px}
  .admin .mode-score{color:var(--warm);font-size:18px;display:block}
  .admin .mode-record{font-size:14px;color:var(--quiet);white-space:nowrap}
  .admin .row-actions[open]{min-width:225px}
  .admin .row-actions .action-form{margin:8px 0 12px}
  .admin .row-actions .grow{flex-basis:100%}
  .admin .row-actions .days-input{width:90px}
  .admin .row-actions summary{white-space:nowrap}
  .admin .risk-area{padding-top:18px;margin-top:24px;border-top:1px solid #76513b}
  .admin .profile-head{
    display:flex;
    align-items:center;
    flex-wrap:wrap;
    gap:16px 24px;
    margin-bottom:22px
  }
  .admin .profile-head .identity{flex:1 1 260px}
  .admin .profile-head h1{margin-bottom:6px}
  .admin .profile-head .player-code{font:400 18px var(--body)}
  .admin .profile-head p{margin:0}
  .admin .profile-tools{
    display:grid;
    grid-template-columns:minmax(0,1fr) minmax(0,1fr);
    gap:16px 36px;
    padding-bottom:22px;
    border-bottom:1px solid var(--line);
    margin-bottom:20px
  }
  .admin .profile-tools details{border-bottom:1px solid var(--faint)}
  .admin .profile-links{margin-bottom:22px}
  .admin .timeline{
    list-style:none;
    margin:0;
    padding:0
  }
  .admin .timeline>li{
    display:grid;
    grid-template-columns:165px minmax(0,1fr);
    gap:12px 24px;
    padding:18px 0;
    border-bottom:1px solid var(--faint)
  }
  .admin .timeline-date{color:var(--quiet);font-size:14px;padding-top:3px}
  .admin .timeline h3{margin:0 0 6px}
  .admin .timeline p{margin:4px 0}
  .admin .timeline .chat{max-width:850px;margin:8px 0 14px}
  .admin .timeline .player-name a{margin-block:-5px}
  .admin .deck-cards{margin:6px 0 12px;padding-left:22px}
  .admin .deck-copy{display:flex;flex-wrap:wrap;align-items:center;gap:8px}
  .admin .deck-copy input{width:180px;font:14px Consolas,monospace}
  .admin .copy-result{font-size:14px;color:var(--positive)}
  .admin .login-box{max-width:540px;margin:36px auto}
  .admin .login-box h1{text-align:center;margin-bottom:24px}
  .admin .login-box .action-form{display:grid;gap:18px}
  .admin .login-box button{justify-self:start}
  .admin .archive-title{text-align:center;margin-bottom:20px}
  .admin .archive-links{justify-content:center;margin:10px 0 24px}
  .admin .archive-links strong{color:var(--light-gold)}
  .admin .archive .ranking .top .rank{box-shadow:none}
  .admin .archive .ranking .place-1,.admin .archive .ranking .place-2,
  .admin .archive .ranking .place-3{border-left:0}
  .admin .archive .ranking .muted{font-size:14px}
  @media(min-width:1650px){
    main.wide{max-width:1700px}
    .admin .case-body{grid-template-columns:minmax(0,1fr) 250px}
    .admin .case-detail{padding:28px 34px}
    .admin .chat{max-height:55vh}
    .admin .case-link{padding:19px 22px}
  }
  @media(max-width:1150px){
    .admin .case-body{grid-template-columns:minmax(0,1fr)}
    .admin .context dl{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:4px 16px}
    .admin .context dl>div{display:block}
    .admin .context dt{margin:0}
    .admin .context .ban-state{margin-top:10px;padding-top:8px}
    .admin .columns{grid-template-columns:minmax(0,1.3fr) minmax(260px,1fr)}
    .admin .equal{grid-template-columns:repeat(2,minmax(0,1fr))}
    .admin .case-people .person{align-items:flex-start}
    .admin .case-people .portrait{width:42px;height:42px}
  }
  @media(max-width:900px){
    .admin .columns,.admin .equal,.admin .profile-tools{grid-template-columns:minmax(0,1fr)}
    .admin .columns{gap:26px}
    .admin .inbox{grid-template-columns:265px minmax(0,1fr)}
    .admin .case-link{padding:14px 12px;gap:9px}
    .admin .case-link .portrait{width:36px;height:36px}
    .admin .case-people{gap:16px}
    .admin .case-people .person{display:block}
    .admin .case-people .portrait{margin-bottom:6px}
    .admin .case-people .player-name{font-size:17px}
    .admin .context dl{grid-template-columns:repeat(2,minmax(0,1fr));gap:10px 16px}
    .admin .decision .ban-choices .grow{flex-basis:100%}
    .admin .tabs{gap:0 20px}
    .admin .tabs a{font-size:14px}
    .admin .timeline>li{grid-template-columns:140px minmax(0,1fr);gap:10px 18px}
  }
  @media(max-width:740px){
    header nav{margin-bottom:16px}
    .admin .heading{margin-bottom:12px}
    .admin .tabs{gap:0 18px;margin-bottom:18px}
    .admin .tabs a{min-height:44px;padding:10px 1px 8px;font-size:14px}
    .admin .inbox{display:block}
    .admin .queue{border-right:0}
    .admin .case-list{max-height:none}
    .admin .case-link{padding:16px;gap:14px}
    .admin .case-link .portrait{width:46px;height:46px}
    .admin .inbox[data-view="list"] .case-detail{display:none}
    .admin .inbox[data-view="detail"] .queue{display:none}
    .admin .mobile-back{display:inline-flex;margin-bottom:10px}
    .admin .case-people .person{display:flex}
    .admin .case-people .portrait{margin-bottom:0}
    .admin .case-body{padding:16px 0;gap:18px}
    .admin .chat{max-height:55vh}
    .admin .report-tools{gap:12px}
    .admin .report-filters{gap:4px 18px}
    .admin .sort-label{width:100%;justify-content:space-between}
    .admin .sort-label select{flex:1}
    .admin .timeline>li{grid-template-columns:minmax(0,1fr);gap:4px}
    .admin .timeline-date{padding:0}
    .admin .activity{grid-template-columns:repeat(7,minmax(0,1fr));gap:14px 6px}
    .admin .activity-track{height:78px}
    .admin .profile-head .portrait{width:70px;height:70px}
    .admin .profile-head .identity{flex-basis:180px}
    .admin .profile-head{gap:14px}
    .admin .summary-line{gap:8px 20px}
    .admin .summary-line .primary-number{font-size:28px}
    .admin .summary-line strong{font-size:19px}
    .admin .responsive-table,.admin .responsive-table tbody,
    .admin .responsive-table tr,.admin .responsive-table td{display:block;width:100%;min-width:0}
    .admin .responsive-table thead{
      position:absolute;
      width:1px;
      height:1px;
      overflow:hidden;
      clip-path:inset(50%)
    }
    .admin .responsive-table tr{padding:12px 0;border-bottom:1px solid var(--line)}
    .admin .responsive-table tr:last-child{border-bottom:0}
    .admin .responsive-table td{
      display:grid;
      grid-template-columns:minmax(88px,32%) minmax(0,1fr);
      gap:10px;
      padding:5px 0;
      border:0;
      align-items:baseline
    }
    .admin .responsive-table td::before{
      content:attr(data-label);
      color:var(--quiet);
      font-size:14px;
      font-weight:400
    }
    .admin .responsive-table td:first-child,.admin .responsive-table td:last-child{width:100%}
    .admin .responsive-table td:first-child{display:block;padding-bottom:9px;font-size:17px}
    .admin .responsive-table td:first-child::before{display:none}
    .admin .responsive-table td.action-cell{display:block}
    .admin .responsive-table td.action-cell::before{display:none}
    .admin .responsive-table .row-actions[open]{min-width:0}
    .admin .responsive-table td time{white-space:normal}
    .admin .responsive-table td>a{justify-self:start}
    .admin .responsive-table td .muted{white-space:normal}
  }
  @media(max-width:480px){
    main.wide{padding-inline:12px}
    .admin .stone{padding:15px 12px}
    .admin .tabs{gap:0 14px}
    .admin .tabs a{font-size:13px;letter-spacing:0}
    .admin .tab-count{font-size:16px}
    .admin .case-detail{padding:14px 12px}
    .admin .case-people{gap:14px}
    .admin .case-people .person{display:block}
    .admin .case-people .portrait{width:44px;height:44px;margin-bottom:4px}
    .admin .case-people .eyebrow{font-size:13px;letter-spacing:.04em}
    .admin .case-people .player-code{display:block}
    .admin .bubble{max-width:94%;padding:9px 11px}
    .admin .chat{padding-inline:9px}
    .admin .chat-author{gap:3px 7px}
    .admin .decision .decision-top{align-items:flex-start;gap:12px}
    .admin .ban-buttons{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));width:100%}
    .admin .ban-buttons button{width:100%}
    .admin .facts{grid-template-columns:minmax(90px,40%) minmax(0,1fr);gap:8px 12px}
    .admin .facts dd{margin:0}
    .admin .report-filters a{font-size:16px}
    .admin .report-filters{gap:2px 14px}
    .admin .sort-label{font-size:14px}
    .admin .action-form{gap:10px}
    .admin .action-form .grow{flex-basis:100%}
    .admin .profile-head .portrait{width:62px;height:62px}
    .admin .profile-head h1{font-size:24px}
    .admin .profile-head .player-code{font-size:16px}
    .admin .section-title{gap:4px 12px}
    .admin .deck-copy input{width:100%}
    .admin .mode-record{white-space:normal}
    .admin .responsive-table td{grid-template-columns:100px minmax(0,1fr)}
  }
  @media(prefers-reduced-motion:reduce){
    .admin *{transition:none!important;animation:none!important;scroll-behavior:auto!important}
    .admin button:active{transform:none}
  }
  @media(forced-colors:active){
    .admin .case-link[aria-current],.admin .tabs a[aria-current],
    .admin .report-filters a[aria-current]{outline:2px solid LinkText;outline-offset:-3px}
    .admin .bubble,.admin .portrait,.admin .activity-bar{border:1px solid CanvasText}
    .admin .activity-bar{background:CanvasText}
  }
`;

const JS = String.raw`
(function () {
  'use strict';

  const root = document.querySelector('.admin');
  if (!root) return;

  const inbox = root.querySelector('[data-inbox]');
  const mobile = window.matchMedia('(max-width: 740px)');
  const sort = root.querySelector('[data-case-sort]');
  const list = root.querySelector('[data-case-list]');
  const detail = root.querySelector('[data-case-detail]');
  const pendingKey = 'darkmage.admin.pendingReport';
  const sortKey = 'darkmage.admin.reportSort';

  function readStorage(key) {
    try { return sessionStorage.getItem(key); }
    catch (_) { return null; }
  }

  function writeStorage(key, value) {
    try {
      if (value === null) sessionStorage.removeItem(key);
      else sessionStorage.setItem(key, value);
    } catch (_) {}
  }

  function links() {
    return list ? Array.from(list.querySelectorAll('[data-case-id]')) : [];
  }

  function selectedLink() {
    return list && list.querySelector('[aria-current]');
  }

  function sortCases() {
    if (!sort || !list) return;
    const rows = Array.from(list.children);
    const order = sort.value;
    rows.sort(function (a, b) {
      const first = a.querySelector('[data-case-id]');
      const second = b.querySelector('[data-case-id]');
      const atA = Number(first.dataset.at);
      const atB = Number(second.dataset.at);
      if (order === 'repeat') {
        const diff = Number(second.dataset.reports) - Number(first.dataset.reports);
        if (diff) return diff;
      }
      if (order === 'newest') return atB - atA;
      return atA - atB;
    });
    const fragment = document.createDocumentFragment();
    rows.forEach(function (row) { fragment.appendChild(row); });
    list.appendChild(fragment);
    writeStorage(sortKey, order);
  }

  function showCase(id, options) {
    if (!inbox || !list || !detail) return false;
    options = options || {};
    const all = links();
    const link = all.find(function (item) { return item.dataset.caseId === String(id); });
    if (!link) return false;

    const template = document.getElementById(link.dataset.template);
    if (!template || template.tagName !== 'TEMPLATE') return false;

    if (detail.dataset.current !== link.dataset.caseId) {
      detail.replaceChildren(template.content.cloneNode(true));
      detail.dataset.current = link.dataset.caseId;
    }

    all.forEach(function (item) {
      if (item === link) item.setAttribute('aria-current', 'true');
      else item.removeAttribute('aria-current');
    });

    inbox.dataset.view = 'detail';

    if (options.history) {
      history.pushState({ report: link.dataset.caseId }, '', link.href);
    }

    if (options.focus) {
      detail.focus({ preventScroll: true });
      if (mobile.matches || detail.getBoundingClientRect().top < 0) {
        detail.scrollIntoView({ block: 'start' });
      }
    }

    if (options.reveal && !mobile.matches) {
      const row = link.getBoundingClientRect();
      const bounds = list.getBoundingClientRect();
      if (row.top < bounds.top || row.bottom > bounds.bottom) {
        list.scrollTop += row.top - bounds.top;
      }
    }

    return true;
  }

  function showList(focus) {
    if (!inbox) return;
    inbox.dataset.view = 'list';
    if (focus) {
      const selected = selectedLink() || links()[0];
      if (selected) selected.focus();
    }
  }

  if (sort && list) {
    const saved = readStorage(sortKey);
    if (Array.from(sort.options).some(function (option) { return option.value === saved; })) {
      sort.value = saved;
    }
    sort.parentElement.hidden = false;
    sortCases();
    sort.addEventListener('change', function () {
      sortCases();
      if (selectedLink() && !mobile.matches) {
        const selected = selectedLink();
        list.scrollTop += selected.getBoundingClientRect().top - list.getBoundingClientRect().top;
      }
    });
  }

  if (inbox && list && detail) {
    const url = new URL(location.href);
    const requested = url.searchParams.get('id');
    const initial = selectedLink();
    const pending = readStorage(pendingKey);
    writeStorage(pendingKey, null);

    let restored = false;
    if (pending && inbox.dataset.show === 'open' && !requested) {
      try {
        const state = JSON.parse(pending);
        const all = links();
        const previousExists = all.some(function (item) {
          return item.dataset.caseId === state.previous;
        });
        if (!previousExists && !root.querySelector('.failure')) {
          const next = all.find(function (item) {
            return item.dataset.caseId === state.next;
          }) || all[0];
          if (next) {
            restored = showCase(next.dataset.caseId, { reveal: true });
            if (restored) history.replaceState({ report: next.dataset.caseId }, '', next.href);
          }
        } else if (previousExists && root.querySelector('.failure')) {
          restored = showCase(state.previous, { reveal: true });
        }
      } catch (_) {}
    }

    if (!restored) {
      const first = requested
        ? links().find(function (item) { return item.dataset.caseId === requested; })
        : links()[0];
      const target = requested ? first : first || initial;
      if (target) {
        showCase(target.dataset.caseId, { reveal: true });
        if (!requested) showList(false);
      }
    }

    window.addEventListener('popstate', function () {
      const id = new URL(location.href).searchParams.get('id');
      if (id && showCase(id, { focus: true, reveal: true })) return;
      showList(mobile.matches);
      if (!mobile.matches && links()[0]) {
        showCase(links()[0].dataset.caseId, { reveal: true });
        showList(false);
      }
    });

    list.addEventListener('keydown', function (event) {
      if (event.altKey || event.ctrlKey || event.metaKey || event.shiftKey) return;
      const link = event.target.closest('[data-case-id]');
      if (!link) return;
      const all = links();
      const index = all.indexOf(link);
      let next = index;
      if (event.key === 'ArrowDown') next = Math.min(all.length - 1, index + 1);
      else if (event.key === 'ArrowUp') next = Math.max(0, index - 1);
      else if (event.key === 'Home') next = 0;
      else if (event.key === 'End') next = all.length - 1;
      else return;
      event.preventDefault();
      all[next].focus();
    });
  }

  root.addEventListener('submit', function (event) {
    const form = event.target;
    if (!(form instanceof HTMLFormElement)) return;
    if (form.dataset.sending === 'true') {
      event.preventDefault();
      return;
    }

    const submitter = event.submitter;
    let question = form.dataset.confirm || '';
    const action = form.elements.namedItem('action');
    const actionName = action ? action.value : '';

    if (actionName === 'ban') {
      const daysField = form.elements.namedItem('days');
      const days = submitter && submitter.name === 'days'
        ? submitter.value
        : daysField && typeof daysField.value === 'string' ? daysField.value : '';
      const nameField = form.elements.namedItem('name');
      const name = nameField ? nameField.value : '';
      if (days === '') {
        question = 'Trvale zabanovat hráče ' + name + '?';
        if (form.hasAttribute('data-resolution')) question += ' Nahlášení se uzavře.';
      } else {   // i rychlý ban: Enter v důvodu by jinak rovnou zabanoval na den
        question = 'Zabanovat hráče ' + name + ' na ' + days + (days === '1' ? ' den?' : /^[234]$/.test(days) ? ' dny?' : ' dní?');
        if (form.hasAttribute('data-resolution')) question += ' Nahlášení se uzavře.';
      }
    }

    if (question && !window.confirm(question)) {
      event.preventDefault();
      return;
    }

    if (inbox && form.hasAttribute('data-resolution')) {
      const current = selectedLink();
      const all = links();
      const index = all.indexOf(current);
      const next = all[index + 1] || all[index - 1];
      if (current) {
        writeStorage(pendingKey, JSON.stringify({
          previous: current.dataset.caseId,
          next: next ? next.dataset.caseId : null
        }));
      }
    }

    if (form.method.toLowerCase() === 'post') {
      form.dataset.sending = 'true';
      form.setAttribute('aria-busy', 'true');
    }
  });

  window.addEventListener('pageshow', function () {
    root.querySelectorAll('form[data-sending]').forEach(function (form) {
      delete form.dataset.sending;
      form.removeAttribute('aria-busy');
    });
  });

  root.addEventListener('click', async function (event) {
    const target = event.target;
    if (!(target instanceof Element)) return;

    const link = target.closest('[data-case-id]');
    if (link && !event.ctrlKey && !event.metaKey && !event.shiftKey &&
        !event.altKey && event.button === 0) {
      if (showCase(link.dataset.caseId, { history: true, focus: true })) {
        event.preventDefault();
      }
      return;
    }

    const back = target.closest('[data-case-back]');
    if (back && !event.ctrlKey && !event.metaKey && !event.shiftKey &&
        !event.altKey && event.button === 0) {
      event.preventDefault();
      history.pushState({}, '', back.href);
      showList(true);
      return;
    }

    const copy = target.closest('[data-copy-deck]');
    if (!copy) return;
    const wrapper = copy.closest('.deck-copy');
    const input = wrapper.querySelector('input');
    const result = wrapper.querySelector('[role="status"]');

    try {
      if (!navigator.clipboard || !navigator.clipboard.writeText) throw new Error();
      await navigator.clipboard.writeText(input.value);
      result.textContent = 'Zkopírováno.';
    } catch (_) {
      input.focus();
      input.select();
      let copied = false;
      try { copied = document.execCommand('copy'); } catch (_) {}
      result.textContent = copied
        ? 'Zkopírováno.'
        : 'Kód je označený. Zkopíruj ho ručně.';
    }
  });

  root.querySelectorAll('[data-copy-deck]').forEach(function (button) {
    button.hidden = false;
  });
})();
`;

function layout(title, body, options = {}) {
  return page({
    title,
    here: options.here || '/admin',
    admin: options.admin ?? true,
    wide: true,
    body: `<style>${CSS}</style>
      <div class="admin">${body}</div>
      <script>${JS}</script>`
  });
}

function navigation(tab, openReports) {
  return `<nav class="tabs" aria-label="Správa serveru">
    ${Object.entries(TABS).map(([key, [href, label]]) => {
      const count = key === 'reports' && present(openReports)
        ? `<span class="tab-count${Number(openReports) === 0 ? ' zero' : ''}"><span class="sr-only">Nevyřízeno </span>${number(openReports)}</span>`
        : '';
      return `<a href="${href}"${key === tab ? ' aria-current="page"' : ''}>${esc(label)}${count}</a>`;
    }).join('')}
  </nav>`;
}

function responsiveRow(headers, cells, actionIndex = -1) {
  return `<tr>${cells.map((cell, index) =>
    `<td data-label="${esc(headers[index])}"${index === actionIndex ? ' class="action-cell"' : ''}><div>${cell}</div></td>`
  ).join('')}</tr>`;
}

function reportUrl(id, show = 'open') {
  const params = new URLSearchParams();
  if (show === 'done') params.set('show', 'done');
  if (present(id)) params.set('id', String(id));
  const query = params.toString();
  return `/admin/reports${query ? `?${query}` : ''}`;
}

function seasonLinks(seasons, current) {
  return array(seasons).map(n =>
    n === current
      ? `<strong aria-current="page">Sezóna ${esc(n)}</strong>`
      : `<a href="/season?n=${encode(n)}">Sezóna ${esc(n)}</a>`
  ).join('');
}

function maintenanceInfo(d) {
  if (!d.maintenance) {
    return `<p class="quiet">Údržba není naplánovaná.</p>
      <p>Fronta <strong class="${d.queueClosed ? 'negative' : 'on'}">${d.queueClosed ? 'uzavřená' : 'otevřená'}</strong></p>`;
  }
  return facts([
    ['Začátek údržby', `<strong>${dateHtml(d.maintenance.at)}</strong>`],
    ['Uzavření fronty', `${dateHtml(d.closeAt)}${d.queueClosed ? ' <strong class="negative">Už uzavřená</strong>' : ''}`],
    ...(d.maintenance.msg ? [['Zpráva', esc(d.maintenance.msg)]] : [])
  ]);
}

function activityChart(perDay) {
  const days = array(perDay);
  if (!days.length) return empty('Údaje o zápasech nejsou k dispozici.');

  const max = Math.max(1, ...days.map(d => Number(d.games) || 0));
  const total = days.reduce((sum, d) => sum + (Number(d.games) || 0), 0);

  const items = days.map(d => {
    const games = Math.max(0, Number(d.games) || 0);
    const height = Math.round(games / max * 10000) / 100;
    const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(String(d.day));
    const label = match ? `${Number(match[3])}. ${Number(match[2])}.` : String(d.day || '—');
    const full = match ? `${label} ${match[1]}` : label;

    return `<li title="${esc(full)} – ${number(games)}">
      <span class="sr-only">${esc(full)}, počet zápasů </span>
      <strong class="activity-value">${number(games)}</strong>
      <span class="activity-track" aria-hidden="true">
        <span class="activity-bar" style="--height:${height}%"></span>
      </span>
      <span class="activity-day" aria-hidden="true">${esc(label)}</span>
    </li>`;
  }).join('');

  return `<div class="spread">
      <span class="quiet">Od nejstaršího dne</span>
      <span>Celkem <strong>${number(total)}</strong></span>
    </div>
    <ol class="activity" aria-label="Počet zápasů po dnech">${items}</ol>`;
}

function liveName(value) {
  return value && typeof value === 'object'
    ? playerName(value)
    : `<bdi>${valueOrDash(value)}</bdi>`;
}

function overviewRecent(games) {
  if (!games.length) return empty('Zatím žádné záznamy her.');
  const headers = ['Soupeři', 'Mód', 'Začátek', 'Výsledek', 'Délka', 'Záznam'];

  const rows = games.map(g => {
    const result = g.winner === 'DRAW'
      ? 'Remíza'
      : g.winner === 'A' || g.winner === 'B'
        ? `<span class="winner">${esc(g.winner === 'A' ? g.nameA : g.nameB)}</span>`
        : '<span class="quiet">Nedohráno</span>';

    return responsiveRow(headers, [
      `<div class="game-pair">${playerName({ name: g.nameA, code: g.codeA })}<span class="versus">proti</span>${playerName({ name: g.nameB, code: g.codeB })}</div>`,
      esc(modeLabel(g.mode)),
      dateHtml(g.at),
      result,
      present(g.durationSec) ? esc(fmtDur(g.durationSec)) : '—',
      g.winner && present(g.gameId) ? `<a href="/replay?id=${encode(g.gameId)}">Přehrát</a>` : '—'
    ]);
  }).join('');

  return table(headers, rows, 'Poslední zápasy', 'responsive-table');
}

function overviewPage(d) {
  const online = array(d.online);
  const live = array(d.live);
  const now = Date.now();
  const recent = array(d.recent).slice(0, 8);
  const reports = array(d.reports).slice(0, 3);
  const crashes = d.crashes || {};
  const season = d.season;
  const seasonNumber = season && typeof season === 'object' ? season.current : season;

  const matches = live.map(g => `<li>
    <div class="spread">
      <div class="game-pair">${liveName(g.a)}<span class="versus">proti</span>${liveName(g.b)}</div>
      <strong>${esc(age(g.startedAt, now))}</strong>
    </div>
    <div class="quiet">${esc(modeLabel(g.mode))} · začátek ${dateHtml(g.startedAt)}</div>
  </li>`).join('');

  const waiting = reports.map(r => `<a class="overview-report" href="${esc(reportUrl(r.id))}">
    <span class="spread">
      ${playerName(r.who, false)}
      <span class="quiet">Čeká ${esc(age(r.at, now))}</span>
    </span>
    <span class="quiet">${esc(reasonLabel(r.reason))} · od ${esc(r.by.name)}</span>
  </a>`).join('');

  const onlineRows = online.map(p => `<li class="spread">
    <div>${playerName(p)}
      ${p.deviceId ? `<span class="account-id">${esc(p.deviceId)}</span>` : ''}
    </div>
    <span class="on">${p.gameId ? 'Ve hře' : 'Online'}</span>
  </li>`).join('');

  return `<div class="stone">
    <div class="summary-line">
      <span><strong class="primary-number">${number(online.length)}</strong> online</span>
      <span><strong>${number(live.length)}</strong> rozehraných zápasů</span>
      <span><strong>${number(d.playersTotal)}</strong> hráčů celkem</span>
      ${present(seasonNumber) ? `<span>Sezóna <strong>${esc(seasonNumber)}</strong></span>` : ''}
    </div>
    <div class="columns">
      <div>
        ${section('Právě se hraje', matches
          ? `<ul class="line-list">${matches}</ul>`
          : empty('Právě neprobíhá žádný zápas.'))}
        ${section('Čekání na soupeře', `
          ${facts([
            [MODES.normal, `<strong>${number(d.queue?.normal)}</strong>`],
            [MODES.super_random, `<strong>${number(d.queue?.super_random)}</strong>`]
          ])}
          ${d.queueClosed ? '<p class="negative">Fronta je uzavřená.</p>' : ''}
        `)}
        ${section('Zápasy za posledních 14 dní', activityChart(d.perDay))}
      </div>
      <div>
        ${section('Nejstarší nahlášení', waiting || empty('Všechna nahlášení jsou vyřízená.'),
          '', `<a href="/admin/reports">Otevřít frontu${present(d.openReports) ? ` (${number(d.openReports)})` : ''}</a>`)}
        ${section('Stav serveru', `
          ${facts([
            ['Doba běhu', esc(duration(d.uptimeSec))],
            ['Paměť', `${number(d.memMb)} MB`],
            ['Pády za týden', `<a href="/crash-logs">${number(crashes.week)}</a>`]
          ])}
          ${crashes.last ? `<p class="quiet">Poslední pád ${dateHtml(crashes.last.at)}<br>
            Verze ${valueOrDash(crashes.last.version)} · ${valueOrDash(crashes.last.screen)}</p>` : ''}
          ${maintenanceInfo(d)}
        `, '', '<a href="/admin/server">Údržba</a>')}
      </div>
    </div>
    ${section('Poslední zápasy', overviewRecent(recent), '', '<a href="/replays">Všechny záznamy</a>')}
    ${section(`Připojení hráči (${online.length})`, onlineRows
      ? `<ul class="line-list">${onlineRows}</ul>`
      : empty('Nikdo není připojený.'), '', '<a href="/admin/players">Spravovat hráče</a>')}
  </div>`;
}

function chat(r) {
  const messages = array(r.msgs);
  if (!messages.length) return empty('Rozhovor neobsahuje žádné zprávy.');

  let previousDay = '';
  const content = messages.map(m => {
    const ms = timestamp(m.at);
    const valid = Number.isFinite(ms) && Number.isFinite(new Date(ms).getTime());
    const day = valid ? dayFormat.format(ms) : 'Datum neuvedeno';
    const divider = day !== previousDay ? `<div class="day-divider">${esc(day)}</div>` : '';
    previousDay = day;
    const author = m.bad ? r.who : r.by;

    return `${divider}
      <div class="chat-message${m.bad ? ' accused' : ''}">
        <div class="chat-author">
          <strong><bdi>${esc(author.name || 'Bez jména')}</bdi></strong>
          ${m.bad ? '<span>· nahlášený</span>' : '<span class="sr-only">· kdo nahlásil</span>'}
          ${dateHtml(m.at, true)}
        </div>
        <div class="bubble" dir="auto">${esc(m.text)}</div>
      </div>`;
  }).join('');

  return `<div class="chat" role="region" tabindex="0" aria-label="Rozhovor hráčů ${esc(r.by.name)} a ${esc(r.who.name)}">${content}</div>`;
}

function reportContext(who) {
  const count = value => Array.isArray(value) ? value.length : value;

  const context = [
    ['Nahlášení celkem', count(who.reports)],
    ['Kolik hráčů ho nahlásilo', count(who.reporters)],
    ['Bany v historii', count(who.bans)],
    ['Varování', count(who.warns)]
  ];

  return `<aside class="context" aria-label="Historie nahlášeného účtu">
    <h3>Co o něm víme</h3>
    <dl>${context.map(([label, value]) =>
      `<div><dt>${esc(label)}</dt><dd>${number(value)}</dd></div>`
    ).join('')}</dl>
    <div class="ban-state">
      ${who.banned === true ? '<strong class="ban">Aktivní ban</strong>' :
        who.banned === false ? '<span class="on">Bez aktivního banu</span>' : ''}
    </div>
    ${present(who.code) ? `<a href="${esc(playerUrl(who.code))}#history">Celá historie</a>` : ''}
  </aside>`;
}

function decision(r) {
  const destination = { next: '/admin/reports' };
  const who = r.who;
  const preset = defaultReason(r.reason);

  const quickBan = `<form method="post" action="/admin/action" class="action-form ban-choices" data-quick-ban data-resolution>
    ${fields({
      action: 'ban',
      ...destination,
      deviceId: who.id,
      name: who.name,
      report: r.id
    })}
    <label class="grow">Důvod banu
      <input name="reason" value="${esc(preset)}" required>
    </label>
    <div class="ban-buttons">
      <button name="days" value="1">Ban 1 den</button>
      <button name="days" value="7">Ban 7 dní</button>
      <button name="days" value="30">Ban 30 dní</button>
      <button class="danger" name="days" value="">Trvale</button>
    </div>
    <noscript>
      <label class="confirmation">
        <input type="checkbox" required>
        Potvrzuji udělení zvoleného banu a uzavření nahlášení.
      </label>
    </noscript>
  </form>`;

  return `<section class="decision" aria-label="Rozhodnutí">
    ${who.banned
      ? '<p class="negative">Účet už má aktivní ban. Případ můžeš uzavřít nebo vynutit přejmenování.</p>'
      : quickBan}
    <div class="decision-more">${closeReportForm(r, destination)}
    <details>
      <summary>Vynutit přejmenování</summary>
      <p class="quiet">Účet dostane náhodné jméno a varování.</p>
      ${renameForm(who, destination, r.id)}
    </details>
    <p class="quiet">Každé rozhodnutí případ uzavře.</p></div>
  </section>`;
}

function reportDetail(r, show) {
  const by = r.by;
  const who = r.who;

  return `<a class="mobile-back" href="${esc(reportUrl(null, show))}" data-case-back>← Zpět na seznam</a>
    <div class="case-top">
      <div class="spread">
        <h2>${esc(reasonLabel(r.reason))}</h2>
        <span class="quiet">Nahlášeno ${dateHtml(r.at)}${r.done ? ` · vyřízeno ${dateHtml(r.done)}` : ''}</span>
      </div>
    </div>
    <div class="case-people">
      <div>
        <p class="eyebrow">Kdo nahlásil</p>
        ${person(by, 42)}
        ${present(by.reportsMade) ? `<div class="quiet">Kolik hráčů už nahlásil: ${number(by.reportsMade)}</div>` : ''}
      </div>
      <div>
        <p class="eyebrow accused-label">Koho nahlásil</p>
        ${person(who, 42)}
        ${present(who.level) ? `<div class="quiet">Úroveň ${number(who.level)}</div>` : ''}
      </div>
    </div>
    <div class="case-body">
      <section>
        <div class="chat-heading">
          <h3>Rozhovor</h3>
          <span class="quiet">Zpráv: ${number(array(r.msgs).length)}</span>
        </div>
        ${chat(r)}
      </section>
      ${reportContext(who)}
    </div>
    ${r.done || show === 'done'
      ? `<div class="decision"><h3>Vyřízené nahlášení</h3>${r.done ? `<p class="quiet">${dateHtml(r.done)}</p>` : ''}</div>`
      : decision(r)}`;
}

function reportsPage(d) {
  const show = d.show === 'done' ? 'done' : 'open';
  const now = Date.now();
  const counts = d.counts || {};
  const list = [...array(d.list)].sort((a, b) => {
    const first = timestamp(a.at) || 0;
    const second = timestamp(b.at) || 0;
    return show === 'done' ? second - first : first - second;
  });

  const requested = present(d.selected)
    ? list.find(r => String(r.id) === String(d.selected))
    : null;

  const current = requested || list[0];

  const filters = `<div class="report-tools">
    <div class="report-filters" role="group" aria-label="Stav nahlášení">
      <a href="/admin/reports"${show === 'open' ? ' aria-current="page"' : ''}>Nevyřízené <strong>${number(counts.open ?? d.openReports)}</strong></a>
      <a href="/admin/reports?show=done"${show === 'done' ? ' aria-current="page"' : ''}>Vyřízené <strong>${number(counts.done)}</strong></a>
    </div>
    ${list.length > 1 ? `<label class="sort-label" hidden>Řazení
      <select data-case-sort>
        <option value="oldest"${show === 'open' ? ' selected' : ''}>Nejstarší první</option>
        <option value="newest"${show === 'done' ? ' selected' : ''}>Nejnovější první</option>
        <option value="repeat">Nejvíce nahlášení</option>
      </select>
    </label>` : ''}
  </div>`;

  if (!current) {
    return `${filters}<div class="stone">${empty(show === 'open'
      ? 'Všechna nahlášení jsou vyřízená.'
      : 'Zatím žádná vyřízená nahlášení.')}</div>`;
  }

  const queue = list.map((r, index) => {
    const who = r.who;
    const icon = avatar(who.avatar, 46);
    const reports = Array.isArray(who.reports) ? who.reports.length : Number(who.reports) || 0;
    const at = timestamp(r.at) || 0;

    return `<li>
      <a class="case-link${icon ? '' : ' no-image'}"
         href="${esc(reportUrl(r.id, show))}"
         data-case-id="${esc(r.id)}"
         data-template="report-template-${index}"
         data-at="${esc(at)}"
         data-reports="${esc(reports)}"
         ${r === current ? 'aria-current="true"' : ''}>
        ${icon}
        <span>
          ${playerName(who, false)}
          <span class="case-reason">${esc(reasonLabel(r.reason))}</span>
          <span class="case-meta">
            <span title="${esc(fmt(r.at))}">${show === 'done'
              ? `Vyřízeno ${esc(fmt(r.done))}`
              : `Čeká ${esc(age(r.at, now))}`}</span>
            ${reports > 1 ? `<span class="repeat">${number(reports)}× nahlášeno</span>` : ''}
          </span>
          ${who.banned ? '<span class="ban">Aktivní ban</span>' : ''}
        </span>
      </a>
    </li>`;
  }).join('');

  const templates = list.map((r, index) =>
    `<template id="report-template-${index}">${reportDetail(r, show)}</template>`
  ).join('');

  return `${filters}
    ${present(d.selected) && !requested ? '<p class="message failure" role="alert">Vybraný případ už v tomto seznamu není.</p>' : ''}
    <div class="inbox" data-inbox data-show="${show}" data-view="${requested ? 'detail' : 'list'}">
      <aside class="queue" aria-label="Fronta nahlášení">
        <div class="queue-heading">
          <h2>${show === 'done' ? 'Archiv případů' : 'Fronta případů'}</h2>
          <span class="quiet">${number(list.length)}</span>
        </div>
        <ol class="case-list" data-case-list>${queue}</ol>
      </aside>
      <article class="case-detail" tabindex="-1" aria-label="Detail nahlášení" data-case-detail data-current="${esc(current.id)}">
        ${reportDetail(current, show)}
      </article>
    </div>
    ${templates}`;
}

function modeCell(m) {
  if (!m) return '<span class="quiet">—</span>';
  return `<strong class="mode-score">${number(m.rating)}</strong>
    <span class="mode-record">
      <span class="sr-only">Výhry, prohry a remízy </span>
      ${number(m.wins)} / ${number(m.losses)} / ${number(m.draws)}
      · ${number(m.games)} her
    </span>`;
}

function playersPage(d) {
  const query = String(d.q || '').trim();
  const search = query.toLocaleLowerCase('cs-CZ');
  const next = query ? `/admin/players?q=${encode(query)}` : '/admin/players';
  const destination = { next };
  const online = array(d.online);
  const players = array(d.players);
  const onlineById = new Map();
  const onlineByName = new Map();

  for (const p of online) {
    if (p.deviceId) onlineById.set(p.deviceId, p);
    else onlineByName.set(p.name, p);
  }

  const connected = p => p.deviceId
    ? onlineById.get(p.deviceId)
    : onlineByName.get(p.name);

  const knownIds = new Set(players.filter(p => p.deviceId).map(p => p.deviceId));
  const knownNames = new Set(players.filter(p => !p.deviceId).map(p => p.name));

  const rows = [...players];
  for (const p of online) {
    if (p.deviceId ? knownIds.has(p.deviceId) : knownNames.has(p.name)) continue;
    rows.push({ ...p, onlyOnline: true, modes: {}, lastSeen: null });
    if (p.deviceId) knownIds.add(p.deviceId);
    else knownNames.add(p.name);
  }

  rows.sort((a, b) => {
    const onlineDiff = Number(Boolean(connected(b))) - Number(Boolean(connected(a)));
    return onlineDiff || (timestamp(b.lastSeen) || 0) - (timestamp(a.lastSeen) || 0);
  });

  const filtered = rows.filter(p => !search ||
    String(p.name || '').toLocaleLowerCase('cs-CZ').includes(search) ||
    String(p.deviceId || '').toLocaleLowerCase('cs-CZ').includes(search) ||
    (present(p.code) && `#${p.code}`.toLocaleLowerCase('cs-CZ').includes(search)));

  const shown = filtered.slice(0, 300);
  const headers = ['Účet', MODES.normal, MODES.super_random, 'Naposledy', 'Akce'];

  const content = shown.map(p => {
    const on = connected(p);
    const ban = d.findBan(p.deviceId, p.name);
    const reported = Boolean(p.deviceId && d.reported?.has(p.deviceId));

    const identity = `${playerName(p)}
      <div>
        ${on ? `<span class="on">${on.gameId ? 'Ve hře' : 'Online'}</span>` : ''}
        ${reported ? '<span class="ban"> Nahlášeno</span>' : ''}
        ${ban ? '<span class="ban"> Aktivní ban</span>' : ''}
      </div>
      <span class="account-id">${esc(p.deviceId || 'Bez ID zařízení')}</span>`;

    const actions = [
      !ban ? banForm(p, destination, { compact: true }) : '',
      !p.onlyOnline && p.deviceId
        ? actionForm('delete', { ...destination, deviceId: p.deviceId },
          '<button class="danger">Smazat ze žebříčku</button>',
          { confirm: `Smazat hráče ${p.name || ''} ze žebříčku? Obnova je možná jen ze zálohy.` })
        : ''
    ].join('');

    return responsiveRow(headers, [
      identity,
      modeCell(p.modes?.normal),
      modeCell(p.modes?.super_random),
      p.lastSeen ? dateHtml(p.lastSeen) : p.onlyOnline ? 'Jen online' : '—',
      `${actions ? `<details class="row-actions">
        <summary>Spravovat<span class="sr-only"> hráče ${esc(p.name)}</span></summary>${actions}
      </details>` : ''}
      ${ban ? '<a href="/admin/bans">Přejít na bany</a>' : ''}`
    ], 4);
  }).join('');

  return `<div class="stone">
    <form class="tool-row search-form" method="get" action="/admin/players" role="search">
      <label class="grow">Hledat hráče
        <input type="search" name="q" value="${esc(d.q || '')}" placeholder="Jméno, #kód nebo ID zařízení" autocomplete="off">
      </label>
      <button>Hledat</button>
      ${query ? '<a href="/admin/players">Zrušit hledání</a>' : ''}
    </form>
    <div class="summary-line">
      <span><strong>${number(Math.max(0, players.length - (Number(d.old) || 0)))}</strong> v žebříčku</span>
      <span><strong>${number(online.length)}</strong> online</span>
      ${query ? `<span>Nalezeno <strong>${number(filtered.length)}</strong></span>` : ''}
    </div>
    <div class="spread">
      <p class="quiet">Nahoře jsou připojení hráči. Pod ratingem jsou výhry, prohry a remízy.</p>
      <p class="quiet">Zobrazeno ${number(shown.length)} z ${number(filtered.length)}</p>
    </div>
    ${content ? table(headers, content, 'Seznam hráčů', 'players-table responsive-table')
      : empty(query ? 'Nikdo takový tu není.' : 'Zatím žádní hráči.')}
    ${filtered.length > 300 ? '<p class="quiet">Zobrazeno je nejvýše 300 hráčů. Upřesni hledání.</p>' : ''}
    ${d.old ? `<div class="risk-area">
      <details>
        <summary>Staré účty bez čísla (${number(d.old)})</summary>
        <p>Tyto účty se v žebříčku nezobrazují. Po smazání už při dalším přihlášení nezískají původní rating.</p>
        ${actionForm('deleteold', destination,
          '<button class="danger">Smazat všechny staré účty</button>',
          { confirm: `Smazat všechny staré účty bez čísla (${d.old})? Původní rating už nebude možné při přihlášení obnovit.` })}
      </details>
    </div>` : ''}
  </div>`;
}

function bansPage(d) {
  const bans = array(d.bans);
  const headers = ['Účet', 'Důvod', 'Od', 'Do', 'Akce'];

  const rows = bans.map(b => responsiveRow(headers, [
    `<strong><bdi>${esc(b.name || 'Bez jména')}</bdi></strong>
      <span class="account-id">${esc(b.deviceId || 'Pouze podle přezdívky')}</span>`,
    valueOrDash(b.reason),
    dateHtml(b.at),
    b.until ? dateHtml(b.until) : '<strong class="negative">Trvale</strong>',
    unbanForm(b, { next: '/admin/bans' })
  ], 4)).join('');

  return `<div class="stone">
    ${section('Ban podle kódu', `
      ${banForm({}, { next: '/admin/bans' }, { byCode: true })}
    `)}
    ${section(`Bany (${bans.length})`, rows
      ? table(headers, rows, 'Bany', 'responsive-table')
      : empty('Žádné aktivní bany.'))}
  </div>`;
}

function serverPage(d) {
  const destination = { next: '/admin/server' };
  const season = d.season || {};
  const archive = seasonLinks(d.seasons);

  return `<div class="stone">
    <div class="columns equal">
      <div>
        ${section('Údržba serveru', `
          ${maintenanceInfo(d)}
          ${d.maintenance ? actionForm('maintcancel', destination,
            '<button class="danger">Zrušit údržbu</button>',
            { confirm: 'Zrušit naplánovanou údržbu?' }) : ''}
          <div class="risk-area">
            <h3>${d.maintenance ? 'Změnit plán' : 'Naplánovat údržbu'}</h3>
            ${actionForm('maint', destination, `
              <label>Za kolik minut
                <input type="number" name="in" min="1" step="1" value="60" required inputmode="numeric">
              </label>
              <label class="grow">Zpráva hráčům
                <input name="msg" value="${esc(d.maintenance?.msg || '')}" placeholder="Nepovinná zpráva">
              </label>
              <button>${d.maintenance ? 'Změnit plán' : 'Naplánovat'}</button>
            `, {
              confirm: d.maintenance
                ? 'Nahradit dosavadní plán údržby?'
                : 'Naplánovat údržbu serveru?'
            })}
            <p class="quiet">Fronta se zavře ${number(d.closeMin)} min před začátkem. Rozehrané zápasy doběhnou.</p>
          </div>
        `)}
      </div>
      <div>
        ${section(`Sezóna ${season.current ?? '—'}`, `
          ${season.startedAt ? `<p>Běží od ${dateHtml(season.startedAt)}.</p>` : ''}
          <h3>Archiv sezón</h3>
          ${archive ? `<div class="link-list">${archive}</div>` : empty('Zatím žádná uzavřená sezóna.')}
          <div class="risk-area">
            <h3>Ukončit aktuální sezónu</h3>
            <p>Konečný žebříček se uloží do archivu. Všem hráčům se vynuluje rating a statistiky. Jména zůstanou a vznikne záloha.</p>
            ${actionForm('season', destination, `
              <label class="grow">Pro potvrzení napiš NEW SEASON
                <input name="confirm" pattern="NEW SEASON" required autocomplete="off" spellcheck="false" title="Napiš přesně NEW SEASON.">
              </label>
              <button class="danger">Začít sezónu ${number(Number(season.current) + 1)}</button>
            `, {
              confirm: `Uzavřít sezónu ${season.current} a vynulovat všechny ratingy a statistiky?`
            })}
          </div>
        `)}
      </div>
    </div>
  </div>`;
}

function buildAdminHtml(tab, d) {
  const renderers = {
    overview: overviewPage,
    reports: reportsPage,
    players: playersPage,
    bans: bansPage,
    server: serverPage
  };

  if (!own(renderers, tab)) tab = 'overview';

  const title = TABS[tab][1];

  return layout(`Správa – ${title}`, `
    <h1 class="sr-only">Správa serveru – ${esc(title)}</h1>
    ${navigation(tab, d.openReports ?? d.counts?.open)}
    ${notices(d)}
    ${renderers[tab](d)}
  `);
}

function activeBan(b, now) {
  return !b.lifted && (!b.until || timestamp(b.until) > now);
}

function playerStats(d) {
  const headers = ['Mód', 'Rating', 'Výhry / prohry / remízy', 'Her', 'Úspěšnost'];

  const current = Object.entries(MODES).map(([key, label]) => {
    const s = d.stats?.[key];
    if (!s) return '';
    return responsiveRow(headers, [
      `<strong>${esc(label)}</strong>`,
      `<strong class="mode-score">${number(s.rating)}</strong>`,
      `${number(s.wins)} / ${number(s.losses)} / ${number(s.draws)}`,
      number(s.games),
      esc(pct(s.wins, s.games))
    ]);
  }).join('');

  const past = array(d.seasons).map(s => responsiveRow(headers, [
    `<a href="/season?n=${encode(s.season)}">Sezóna ${esc(s.season)}</a> · ${esc(modeLabel(s.mode))}`,
    `${number(s.rating)}${present(s.rank) ? ` <span class="quiet">(${number(s.rank)}. místo)</span>` : ''}`,
    `${number(s.wins)} / ${number(s.losses)} / ${number(s.draws)}`,
    number(s.games),
    esc(pct(s.wins, s.games))
  ])).join('');

  return current || past
    ? table(headers, current + past, 'Statistiky herních módů', 'responsive-table')
    : empty('Zatím žádné hodnocené zápasy.');
}

function playerGames(d) {
  return array(d.games).map(g => {
    const sideA = g.idA === d.id;
    const result = g.winner === 'DRAW'
      ? 'draw'
      : !g.winner
        ? 'unfinished'
        : (g.winner === 'A') === sideA ? 'win' : 'loss';

    return {
      ...g,
      foe: sideA ? g.nameB : g.nameA,
      foeCode: sideA ? g.codeB : g.codeA,
      deck: sideA ? g.deckA : g.deckB,
      result
    };
  }).sort((a, b) => (timestamp(b.at) || 0) - (timestamp(a.at) || 0));
}

function deckList(played) {
  const decks = new Map();

  for (const g of played) {
    if (!g.deck) continue;
    const code = deckCode(g.deck);
    const record = decks.get(code) || {
      code,
      deck: g.deck,
      games: 0,
      wins: 0,
      at: null
    };
    record.games++;
    if (g.result === 'win') record.wins++;
    if (!record.at || timestamp(g.at) > timestamp(record.at)) record.at = g.at;
    decks.set(code, record);
  }

  return [...decks.values()].sort((a, b) => (timestamp(b.at) || 0) - (timestamp(a.at) || 0));
}

function deckTable(decks) {
  if (!decks.length) return empty('Za posledních 14 dní není k dispozici žádný balíček z Constructed.');

  const headers = ['Balíček', 'Naposledy', 'Her', 'Výher', 'Kód balíčku'];

  const rows = decks.map((entry, index) => {
    const cards = deckCards(entry.deck);
    return responsiveRow(headers, [
      `<details>
        <summary>${number(Object.keys(entry.deck).length)} různých karet</summary>
        <ul class="deck-cards">${cards.map(card => `<li>${esc(card)}</li>`).join('')}</ul>
      </details>`,
      dateHtml(entry.at),
      number(entry.games),
      `${number(entry.wins)} <span class="quiet">(${esc(pct(entry.wins, entry.games))})</span>`,
      `<div class="deck-copy">
        <input readonly value="${esc(entry.code)}" aria-label="Kód balíčku ${index + 1}">
        <button type="button" data-copy-deck hidden>Zkopírovat</button>
        <span class="copy-result" role="status"></span>
      </div>`
    ], 4);
  }).join('');

  return table(headers, rows, 'Použité balíčky', 'responsive-table');
}

function gameTable(played) {
  if (!played.length) return empty('Za posledních 14 dní žádné zápasy.');

  const results = {
    win: '<strong class="on">Výhra</strong>',
    loss: '<strong class="negative">Prohra</strong>',
    draw: 'Remíza',
    unfinished: '<span class="quiet">Nedohráno</span>'
  };

  const headers = ['Soupeř', 'Začátek', 'Mód', 'Výsledek', 'Délka', 'Záznam'];
  const rows = played.slice(0, 100).map(g => responsiveRow(headers, [
    playerName({ name: g.foe, code: g.foeCode }),
    dateHtml(g.at),
    esc(modeLabel(g.mode)),
    results[g.result],
    present(g.durationSec) ? esc(fmtDur(g.durationSec)) : '—',
    g.winner && present(g.gameId)
      ? `<a href="/replay?id=${encode(g.gameId)}">Přehrát</a>`
      : '—'
  ])).join('');

  return `${table(headers, rows, 'Zápasy za posledních 14 dní', 'responsive-table')}
    ${played.length > 100 ? '<p class="quiet">Zobrazeno posledních 100 zápasů.</p>' : ''}`;
}

function playerHistory(d, now) {
  const reports = array(d.reports);
  const bans = array(d.bans);
  const warns = array(d.warns);
  const events = [];
  const destination = { back: d.code };

  const received = reports.filter(r => r.who.id === d.id).length;
  const sent = reports.filter(r => r.by.id === d.id).length;

  for (const r of reports) {
    const incoming = r.who.id === d.id;

    events.push({
      at: r.at,
      content: `<h3>${incoming ? 'Přijaté nahlášení' : 'Odeslané nahlášení'} · ${esc(reasonLabel(r.reason))}</h3>
        <p>${incoming ? 'Nahlásil ho' : 'Nahlásil hráče'} ${playerName(incoming ? r.by : r.who)}</p>
        <p class="${r.done ? 'quiet' : 'negative'}">${r.done ? `Vyřízeno ${dateHtml(r.done)}` : 'Čeká na vyřízení'}</p>
        <details>
          <summary>Rozhovor (${number(array(r.msgs).length)})</summary>
          ${chat(r)}
          <div class="spread">
            <a href="${esc(reportUrl(r.id, r.done ? 'done' : 'open'))}">Otevřít případ</a>
            ${r.done ? '' : closeReportForm(r, destination)}
          </div>
        </details>`
    });
  }

  for (const b of bans) {
    const active = activeBan(b, now);
    events.push({
      at: b.at,
      content: `<h3>Ban${active ? ' · <span class="negative">aktivní</span>' : ''}</h3>
        <p>${esc(b.reason || 'Důvod neuveden')}</p>
        <p class="quiet">${b.until ? `Do ${dateHtml(b.until)}` : 'Trvalý ban'}
          ${b.lifted ? ` · zrušen ${dateHtml(b.lifted)}` : active ? '' : ' · vypršel'}
        </p>
        ${active ? unbanForm(b, destination) : ''}`
    });
  }

  for (const w of warns) {
    events.push({
      at: w.at,
      content: `<h3>Varování kvůli přezdívce</h3>
        <p><bdi>${valueOrDash(w.old)}</bdi> → <strong><bdi>${valueOrDash(w.name)}</bdi></strong></p>
        <p>${esc(w.reason || 'Důvod neuveden')}</p>
        <p class="quiet">${w.ack ? `Potvrzeno ${dateHtml(w.ack)}` : 'Zatím nepřečteno'}</p>`
    });
  }

  events.sort((a, b) => (timestamp(b.at) || 0) - (timestamp(a.at) || 0));

  return `<div class="summary-line">
      <span>Přijatá nahlášení <strong>${number(received)}</strong></span>
      <span>Odeslaná nahlášení <strong>${number(sent)}</strong></span>
      <span>Bany <strong>${number(bans.length)}</strong></span>
      <span>Varování <strong>${number(warns.length)}</strong></span>
    </div>
    ${events.length ? `<ol class="timeline">${events.map(event =>
      `<li><div class="timeline-date">${dateHtml(event.at)}</div><div>${event.content}</div></li>`
    ).join('')}</ol>` : empty('Žádná nahlášení, bany ani varování.')}`;
}

/**
 * Profil účtu.
 * @param d {{ok, err, openReports, id, code, info, since, status, show,
 *   warns, stats, seasons, games, bans, reports, friends, blockedBy}}
 */
function buildPlayerHtml(d) {
  const now = Date.now();
  const info = d.info || {};
  const played = playerGames(d);
  const decks = deckList(played);
  const bans = array(d.bans);
  const active = bans.filter(b => activeBan(b, now));
  const friends = array(d.friends);
  const destination = { back: d.code };
  const account = { ...info, id: d.id, code: d.code };
  const status = own(STATUS, d.status) ? STATUS[d.status] : 'Stav neuveden';
  const shown = own(SHOW, d.show) ? SHOW[d.show] : null;

  const profile = facts([
    ['Úroveň', number(info.level)],
    ['První připojení', dateHtml(d.since)],
    ['Naposledy', `${!d.status || d.status === 'offline' ? dateHtml(info.lastSeen) : 'Teď'}${
      d.show === 'offline' ? ' <span class="quiet">Při skrytém stavu se čas neaktualizuje.</span>' : ''
    }`],
    ['ID účtu', `<span class="account-id">${valueOrDash(d.id)}</span>`],
    ['Blokování ostatními', number(d.blockedBy)]
  ]);

  const actions = `
    ${active.length ? active.map(b => `
      <p class="negative">Ban ${b.until ? `do ${dateHtml(b.until)}` : 'na dobu neurčitou'}</p>
      ${b.reason ? `<p>${esc(b.reason)}</p>` : ''}
      ${unbanForm(b, destination)}
    `).join('') : `<details>
      <summary>Udělit ban</summary>
      ${banForm(account, destination)}
    </details>`}
    <details>
      <summary>Vynutit přejmenování</summary>
      <p class="quiet">Účet dostane náhodné jméno a varování.</p>
      ${renameForm(account, destination)}
    </details>`;

  return layout(`Profil – ${info.name || 'Bez jména'}`, `
    ${navigation('players', d.openReports)}
    ${notices(d)}
    <div class="stone">
      <div class="profile-head">
        ${avatar(info.avatar, 94)}
        <div class="identity">
          <p class="eyebrow">Profil hráče</p>
          <h1><bdi>${esc(info.name || 'Bez jména')}</bdi> <span class="player-code">#${esc(d.code)}</span></h1>
          <p>
            <strong class="${d.status === 'online' || d.status === 'playing' ? 'on' : 'quiet'}">${esc(status)}</strong>
            ${shown ? `<span class="quiet"> · přátelům se zobrazuje jako ${esc(shown)}</span>` : ''}
            ${active.length ? ' · <strong class="ban">Aktivní ban</strong>' : ''}
          </p>
        </div>
        <a href="/admin/players">← Zpět na hráče</a>
      </div>
      <div class="profile-tools">
        <div>${profile}</div>
        <div><h2>Co s ním</h2>${actions}</div>
      </div>
      <div class="link-list profile-links" role="group" aria-label="Části profilu">
        <a href="#stats">Statistiky</a>
        <a href="#decks">Balíčky</a>
        <a href="#games">Zápasy</a>
        <a href="#history">Historie chování</a>
        <a href="#friends">Přátelé</a>
      </div>
      ${section('Statistiky', playerStats(d), 'stats')}
      ${section(`Balíčky (${decks.length})`, deckTable(decks), 'decks')}
      ${section(`Zápasy za posledních 14 dní (${played.length})`, gameTable(played), 'games')}
      ${section('Historie chování', playerHistory(d, now), 'history')}
      ${section(`Přátelé (${friends.length})`, `
        ${friends.length ? `<div class="link-list">${friends.map(f => playerName(f)).join('')}</div>` : empty('Seznam přátel je prázdný.')}
        ${present(d.blockedBy) ? `<p class="quiet">Počet hráčů, kteří ho zablokovali: ${number(d.blockedBy)}</p>` : ''}
      `, 'friends')}
    </div>
  `);
}

/** Veřejný archiv ukončených sezón. */
function buildSeasonHtml(s, seasons, admin, avatarOf) {
  const links = seasonLinks(seasons, s?.season);

  if (!s) {
    return layout('Archiv sezón', `
      <div class="archive">
        <h1 class="archive-title">Archiv sezón</h1>
        ${slab('', links
          ? `<div class="link-list archive-links">${links}</div>`
          : empty('Zatím neskončila žádná sezóna.'))}
      </div>
    `, { here: '/season', admin: Boolean(admin) });
  }

  const lists = Object.entries(s.leaderboards || {})
    .filter(([, list]) => Array.isArray(list) && list.length);

  return layout(`Sezóna ${s.season}`, `
    <div class="archive">
      <h1 class="archive-title">Sezóna ${esc(s.season)}</h1>
      <p class="status">${s.startedAt ? `${dateHtml(s.startedAt)} – ` : 'Do '}${dateHtml(s.endedAt)}</p>
      <div class="link-list archive-links">${links}</div>
      ${lists.length
        ? `<div class="leaderboards">${lists.map(([mode, list]) =>
          ranking(modeLabel(mode), list.slice(0, 100), avatarOf)
        ).join('')}</div>`
        : slab('', empty('Pro tuto sezónu není k dispozici žádný žebříček.'))}
    </div>
  `, { here: '/season', admin: Boolean(admin) });
}

/** Správcovský klíč se odesílá výhradně v těle požadavku POST. */
function buildLoginHtml(next, err) {
  const target = String(next || '/admin');
  const safeNext = /^\/(?:admin(?:\/(?:reports|players|player|bans|server))?|replays|replay|crash-logs)(?:\?[^#\\\r\n]*)?$/.test(target)
    ? target
    : '/admin';

  return layout('Přihlášení správce', `
    <div class="login-box">
      <h1>Přihlášení správce</h1>
      ${notices({ err })}
      ${slab('', `
        <form class="action-form" method="post" action="/admin/login">
          ${hidden('next', safeNext)}
          <label for="key">Správcovský klíč
            <input id="key" name="key" type="password" autocomplete="current-password" required autofocus>
          </label>
          <button>Přihlásit</button>
        </form>
      `)}
    </div>
  `, { admin: false });
}

module.exports = {
  buildLoginHtml,
  buildAdminHtml,
  buildPlayerHtml,
  buildSeasonHtml
};
