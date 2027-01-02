'use strict';

/**
 * ReplayViewer – vizuální přehrávač NDJSON logů online her.
 * Veřejná data zápasu a nástroje správce jsou oddělené na serveru.
 */

const fs = require('fs');
const path = require('path');

const LOGS_DIR = path.join(__dirname, '..', 'logs');
const CARD_DATA = (() => {
  try {
    return JSON.parse(fs.readFileSync(path.join(__dirname, 'card_data.json'), 'utf8'));
  } catch {
    return {};
  }
})();

const { esc, page, slab, BASE } = require('./Web');

function fmtDur(sec) {
  if (!Number.isFinite(sec) || sec < 0) return '?';
  return Math.floor(sec / 60) + ':' + String(Math.floor(sec % 60)).padStart(2, '0');
}

// ── Načítání záznamů ─────────────────────────────────────────────────────────

function parseReplay(gameId) {
  let files;
  try { files = fs.readdirSync(LOGS_DIR); } catch { return null; }
  const filename = files.find(f => f.endsWith('_' + gameId + '.jsonl'));
  if (!filename) return null;
  try {
    const raw = fs.readFileSync(path.join(LOGS_DIR, filename), 'utf8');
    return raw.trim().split('\n').filter(Boolean).map(line => {
      try { return JSON.parse(line); } catch { return null; }
    }).filter(Boolean);
  } catch { return null; }
}

function listReplays() {
  let files;
  try { files = fs.readdirSync(LOGS_DIR).filter(f => f.endsWith('.jsonl')); }
  catch { return []; }

  return files.map(f => {
    const m = f.match(/^(\d{4}-\d{2}-\d{2})_(.+)\.jsonl$/);
    if (!m) return null;
    const [, date, gameId] = m;
    try {
      const stat = fs.statSync(path.join(LOGS_DIR, f));
      const raw = fs.readFileSync(path.join(LOGS_DIR, f), 'utf8');
      const events = raw.trim().split('\n').filter(Boolean).map(l => {
        try { return JSON.parse(l); } catch { return null; }
      }).filter(Boolean);
      const startEv = events.find(e => e.event === 'game_start');
      const endEv = events.find(e => e.event === 'game_end');
      return {
        gameId, date,
        at: Date.parse(startEv?.ts) || Date.parse(date),
        deckA: startEv?.playerA?.deck || null,
        deckB: startEv?.playerB?.deck || null,
        sizeBytes: stat.size,
        idA: startEv?.playerA?.deviceId || null,
        idB: startEv?.playerB?.deviceId || null,
        nameA: startEv?.playerA?.name || '?',
        nameB: startEv?.playerB?.name || '?',
        mode: startEv?.mode || 'normal',
        winner: endEv?.winner || null,
        durationSec: endEv?.durationSec ?? null,
        actionCount: events.filter(e => e.event === 'action').length
      };
    } catch { return null; }
  })
    .filter(Boolean)
    .sort((a, b) => b.at - a.at || b.gameId.localeCompare(a.gameId));
}

const fmtAt = ms => new Date(ms).toLocaleString('cs-CZ', {
  timeZone: 'Europe/Prague',
  day: 'numeric',
  month: 'numeric',
  year: 'numeric',
  hour: '2-digit',
  minute: '2-digit'
});

// ── Balíčky ──────────────────────────────────────────────────────────────────

/** Kód balíčku, který jde vložit do hry. Musí dávat totéž co DeckCode.kt v aplikaci. */
function deckCode(counts) {
  const body = Object.entries(counts).filter(([id, n]) => n >= 1 && n <= 9 && id.length === 3).sort(([a], [b]) => (a < b ? -1 : 1)).map(([id, n]) => id + n).join('');
  let h = 7;
  for (const c of body) h = (h * 31 + c.charCodeAt(0)) % 1296;
  return 'DM1-' + body + h.toString(36).toUpperCase().padStart(2, '0');
}

const deckCards = deck => Object.entries(deck)
  .map(([id, n]) => `${n}× ${CARD_DATA[id]?.name || id}`)
  .sort((a, b) => a.slice(3).localeCompare(b.slice(3), 'cs'));

function deckButton(name, deck, label = name) {
  if (!deck) return '';
  const cards = deckCards(deck).join('\n');
  return `<button type="button" data-deck="${esc(name + '\n' + deckCode(deck))}" title="${esc(cards)}" onclick="copyDeck(this)">${esc(label)}</button>`;
}

const COPY_JS = `<script>async function copyDeck(b){const t=b.dataset.deck,n=b.textContent;
try{await navigator.clipboard.writeText(t)}catch{prompt('Zkopíruj kód balíčku:',t.split('\\n').pop());return}
b.disabled=true;b.textContent='Zkopírováno';setTimeout(()=>{b.disabled=false;b.textContent=n},1500)}</script>`;

// ── Seznam záznamů ───────────────────────────────────────────────────────────

/** Tabulka her pro /replays a úvodní stránku správce. */
function replayTable(replays) {
  const rows = replays.map(r => {
    const winner = r.winner === 'A' ? esc(r.nameA)
      : r.winner === 'B' ? esc(r.nameB)
        : r.winner === 'DRAW' ? 'Remíza'
          : '<span class="muted">nedohráno</span>';

    const mode = r.mode === 'super_random' ? 'super_random' : 'normal';

    return `<tr data-mode="${mode}">
      <td class="muted" style="white-space:nowrap">${esc(fmtAt(r.at)).replace(/ (?=\d+:)/, '<br>')}</td>
      <td class="replay-names"><b>${esc(r.nameA)}</b> <span class="muted">proti</span> <b>${esc(r.nameB)}</b></td>
      <td>${mode === 'super_random' ? 'Super náhodný' : 'Constructed'}</td>
      <td>${winner}</td>
      <td class="n">${esc(fmtDur(r.durationSec))}</td>
      <td class="n">${esc(r.actionCount)}</td>
      <td>${deckButton(r.nameA, r.deckA)} ${deckButton(r.nameB, r.deckB)}</td>
      <td>${r.winner ? `<a href="/replay?id=${esc(encodeURIComponent(r.gameId))}">Přehrát</a>` : ''}</td>
    </tr>`;
  }).join('');

  return `<div class="scroll"><table class="replay-table">
    <thead><tr>
      <th scope="col">Začátek</th>
      <th scope="col">Hráči</th>
      <th scope="col">Mód</th>
      <th scope="col">Vítěz</th>
      <th scope="col" class="n">Délka</th>
      <th scope="col" class="n">Akcí</th>
      <th scope="col">Zkopírovat balíček</th>
      <th scope="col"><span class="sr-only">Záznam</span></th>
    </tr></thead>
    <tbody>${rows}</tbody>
  </table></div>${COPY_JS}`;
}

function buildListHtml(replays) {
  const content = replays.length ? `
    <style>
      .replay-tools{
        display:flex;align-items:end;flex-wrap:wrap;
        gap:14px 22px;margin:0 0 20px
      }
      .replay-tools label{
        display:grid;gap:6px;color:var(--gold);
        font:600 14px/1.3 var(--display)
      }
      .replay-tools label:first-child{flex:1 1 260px}
      .replay-tools input,.replay-tools select{
        width:100%;height:44px;font:16px var(--body)
      }
      .replay-tools button,.replay-table button{min-height:40px}
      .replay-tools output{
        margin-left:auto;align-self:center;color:var(--muted)
      }
      .replay-table td:last-child a{
        display:inline-flex;align-items:center;min-height:40px
      }
      .replay-table td:nth-child(7){min-width:170px}
      .replay-table td:nth-child(7) button{
        max-width:240px;overflow:hidden;text-overflow:ellipsis
      }
      .replay-empty{text-align:center;color:var(--muted);padding:24px 0}
      @media(max-width:600px){
        .replay-tools label{flex:1 1 100%}
        .replay-tools output{margin-left:0}
      }
    </style>
    <form class="replay-tools" id="replayFilters" role="search">
      <label>Jméno
        <input id="replaySearch" type="search" autocomplete="off" placeholder="Hledat podle jména">
      </label>
      <label>Herní mód
        <select id="replayMode">
          <option value="">Všechny módy</option>
          <option value="normal">Constructed</option>
          <option value="super_random">Super náhodný</option>
        </select>
      </label>
      <button type="reset">Vymazat filtry</button>
      <output id="replayCount" aria-live="polite"></output>
    </form>
    <div id="replayResults">${replayTable(replays)}</div>
    <p id="replayEmpty" class="replay-empty" hidden>Žádný záznam neodpovídá filtrům.</p>
    <script>
    (() => {
      const form = document.getElementById('replayFilters');
      const search = document.getElementById('replaySearch');
      const mode = document.getElementById('replayMode');
      const count = document.getElementById('replayCount');
      const empty = document.getElementById('replayEmpty');
      const results = document.getElementById('replayResults');
      const normalize = value => String(value).normalize('NFD')
        .replace(/[\\u0300-\\u036f]/g, '').toLocaleLowerCase('cs').trim();
      const rows = Array.from(results.querySelectorAll('tbody tr')).map(row => ({
        row,
        names: Array.from(row.querySelectorAll('.replay-names b'))
          .map(node => normalize(node.textContent))
      }));

      function filter() {
        const query = normalize(search.value);
        let visible = 0;
        for (const item of rows) {
          const match = (!mode.value || item.row.dataset.mode === mode.value)
            && (!query || item.names.some(name => name.includes(query)));
          item.row.hidden = !match;
          if (match) visible++;
        }
        count.textContent = 'Zobrazeno ' + visible + ' z ' + rows.length;
        results.hidden = visible === 0;
        empty.hidden = visible !== 0;
      }

      form.addEventListener('submit', event => event.preventDefault());
      form.addEventListener('reset', () => setTimeout(filter, 0));
      search.addEventListener('input', filter);
      mode.addEventListener('change', filter);
      filter();
    })();
    </script>` : '<p class="muted">Zatím žádné záznamy.</p>';

  return page({
    title: 'záznamy her',
    here: '/replays',
    admin: true,
    wide: true,
    body: `<h1>Záznamy her</h1>${slab('', content)}`
  });
}

// ── Příprava dat přehrávače ──────────────────────────────────────────────────

const VIEWER_RESOURCES = ['MAGIC', 'ATTACK', 'STONES', 'CHAOS'];

const VIEWER_ASSETS = {
  avatar: {
    pattern: /^player_icon_\d+$/,
    fallback: 'player_icon_1'
  },
  castle: {
    pattern: /^castle_player(?:_\d+)?$/,
    fallback: 'castle_player'
  },
  wall: {
    pattern: /^wall_player(?:_?\d+)?$/,
    fallback: 'wall_player'
  },
  background: {
    pattern: /^castle_background(?:_[a-zA-Z0-9_]+)?$/,
    fallback: 'castle_background'
  },
  art: {
    pattern: /^art_[a-zA-Z0-9_-]+$/,
    fallback: 'art_default'
  }
};

function viewerAsset(kind, value) {
  const rule = VIEWER_ASSETS[kind];
  return typeof value === 'string' && rule.pattern.test(value)
    ? value
    : rule.fallback;
}

function safeJson(value) {
  return JSON.stringify(value).replace(/</g, '\\u003c');
}

function viewerNumber(value) {
  return typeof value === 'number' && Number.isFinite(value) ? value : null;
}

function viewerText(value) {
  return typeof value === 'string' || typeof value === 'number'
    ? String(value)
    : '';
}

function viewerSide(value) {
  return value === 'A' || value === 'B' ? value : null;
}

function viewerResource(value) {
  return VIEWER_RESOURCES.includes(value) ? value : null;
}

function viewerCost(value) {
  return value === 'X' ? 'X' : viewerNumber(value);
}

/**
 * Přenášíme pouze pole skutečně využitá přehrávačem.
 * Ani při předání nezpracovaného logu se metadata zařízení nebo balíčky
 * nedostanou do veřejných dat stránky.
 */
function prepareViewer(events) {
  const source = Array.isArray(events) ? events.filter(Boolean) : [];
  const start = source.find(event => event.event === 'game_start') || {};
  const end = source.find(event => event.event === 'game_end') || {};
  const cards = Object.create(null);
  const frames = [];
  const waiting = [];

  function player(side) {
    const data = start['player' + side] || {};
    const target = viewerNumber(start.winTarget?.[side]);

    return {
      name: viewerText(data.name) || 'Strana ' + side,
      avatar: viewerAsset('avatar', data.avatar),
      castle: viewerAsset('castle', data.castle),
      wall: viewerAsset('wall', data.wall),
      target: target !== null && target > 0 ? target : 70
    };
  }

  function rememberCard(value) {
    const id = viewerText(value);
    if (!id || Object.prototype.hasOwnProperty.call(cards, id)) return id;

    const data = Object.prototype.hasOwnProperty.call(CARD_DATA, id)
      ? CARD_DATA[id]
      : null;

    if (data && typeof data === 'object') {
      cards[id] = {
        name: viewerText(data.name),
        art: viewerAsset('art', data.art),
        cost: viewerCost(data.cost),
        costType: viewerResource(data.costType),
        rarity: viewerText(data.rarity).toUpperCase(),
        desc: viewerText(data.desc)
      };
    }

    return id;
  }

  function resources(values) {
    const result = {};
    for (const key of VIEWER_RESOURCES) {
      result[key] = viewerNumber(values?.[key]);
    }
    return result;
  }

  function stateSide(data) {
    if (!data || typeof data !== 'object') return null;

    return {
      hp: viewerNumber(data.hp),
      wall: viewerNumber(data.wall),
      res: resources(data.res),
      mines: resources(data.mines),
      deck: viewerNumber(data.deck),
      discard: viewerNumber(data.discard),
      hand: Array.isArray(data.hand)
        ? data.hand.filter(Boolean).map(card => ({
          id: rememberCard(card.id),
          name: viewerText(card.name),
          cost: viewerCost(card.cost),
          costType: viewerResource(card.costType),
          rarity: viewerText(card.rarity).toUpperCase()
        }))
        : null
    };
  }

  function snapshot(data) {
    if (!data || typeof data !== 'object') return null;
    const A = stateSide(data.A);
    const B = stateSide(data.B);
    return A || B ? { A, B } : null;
  }

  let pending = null;

  for (const event of source) {
    if (event.event === 'action') {
      const action = ['play', 'discard', 'end_turn', 'skip_turn'].includes(event.action)
        ? event.action
        : 'unknown';

      const hasCard = action === 'play' || action === 'discard';

      pending = {
        event: 'action',
        action,
        turn: viewerNumber(event.turn) ?? (viewerText(event.turn) || null),
        side: viewerSide(event.side),
        id: hasCard ? rememberCard(event.cardBaseId || event.cardId) : '',
        cardName: hasCard ? viewerText(event.cardName) : '',
        costPaid: hasCard ? viewerNumber(event.costPaid) : null,
        costType: hasCard ? viewerResource(event.costType) : null,
        isXCost: hasCard && event.isXCost === true,
        state: snapshot(event.state),
        extra: waiting.splice(0)
      };

      frames.push(pending);
    } else if (event.event === 'card_lost' || event.event === 'decision') {
      const extra = event.event === 'card_lost'
        ? {
          event: 'card_lost',
          causedBy: viewerSide(event.causedBy),
          action: event.action === 'BURNED' || event.action === 'STOLEN'
            ? event.action : null,
          cardName: viewerText(event.cardName)
        }
        : {
          event: 'decision',
          side: viewerSide(event.side),
          chosenName: viewerText(event.chosenName)
        };

      if (pending) pending.extra.push(extra);
      else waiting.push(extra);
    } else if (event.event === 'game_end') {
      frames.push({
        event: 'game_end',
        winner: event.winner === 'DRAW' ? 'DRAW' : viewerSide(event.winner),
        state: snapshot(event.state),
        extra: waiting.splice(0)
      });
      pending = null;
      break;
    }
  }

  return {
    meta: {
      A: player('A'),
      B: player('B'),
      background: viewerAsset('background', start.background),
      mode: start.mode === 'super_random' ? 'Super náhodný' : 'Constructed',
      durationSec: viewerNumber(end.durationSec)
    },
    frames,
    cards
  };
}

// ── Vektorové ovládací prvky ─────────────────────────────────────────────────

const VIEWER_ICONS = {
  first: '<path d="M5 5v14"/><path d="M19 5 9 12l10 7Z" fill="currentColor" stroke="none"/>',
  previous: '<path d="m15 5-7 7 7 7"/>',
  play: '<path d="M6 3.8 20 12 6 20.2Z" fill="currentColor" stroke="none"/>',
  pause: '<path d="M6 4h4v16H6zM14 4h4v16h-4z" fill="currentColor" stroke="none"/>',
  next: '<path d="m9 5 7 7-7 7"/>',
  last: '<path d="M19 5v14"/><path d="m5 5 10 7-10 7Z" fill="currentColor" stroke="none"/>',
  back: '<path d="M20 12H4m7-7-7 7 7 7"/>',
  link: '<path d="m9 15 6-6m-4-3 2-2a5 5 0 0 1 7 7l-3 3m-4 4-2 2a5 5 0 0 1-7-7l3-3"/>',
  close: '<path d="M5 5l14 14M19 5 5 19"/>',
  replay: '<path d="M3 11a9 9 0 1 1 2.5 7M3 4v7h7"/>',
  history: '<path d="M4 5h16M4 12h16M4 19h16"/>',
  down: '<path d="m5 9 7 7 7-7"/>',
  clock: '<circle cx="12" cy="12" r="9"/><path d="M12 6v6l4 2"/>',
  cards: '<path d="M8 5h12v16H8zM4 17H2V2h12v1"/>'
};

function viewerIcon(name) {
  return `<svg class="symbol" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" focusable="false">${VIEWER_ICONS[name] || ''}</svg>`;
}

function viewerControl(id, icon, label, key, primary = false) {
  return `<button type="button" class="transport${primary ? ' metal primary' : ''}"
    id="${id}" aria-label="${esc(label)}" title="${esc(label + (key ? ' [' + key + ']' : ''))}">
    ${viewerIcon(icon)}
  </button>`;
}

function viewerImage(kind, value, className) {
  const name = viewerAsset(kind, value);
  const fallback = VIEWER_ASSETS[kind].fallback;
  return `<img class="${className}" src="/web/${esc(name)}.webp"
    data-fallback="/web/${esc(fallback)}.webp" alt="" draggable="false">`;
}

function viewerPlayer(side, player, admin, decks, codes) {
  const code = admin === true ? codes?.[side] : null;
  const hasCode = code !== undefined && code !== null && code !== '';
  const name = esc(player.name);

  const identity = hasCode
    ? `<a class="player-name" href="/admin/player?code=${esc(encodeURIComponent(String(code)))}"
        title="${esc('Profil – ' + player.name)}">${name}</a>`
    : `<span class="player-name" title="${name}">${name}</span>`;

  const copy = admin === true && decks?.[side]
    ? `<div class="player-tools">${deckButton(player.name, decks[side], 'Kopírovat balíček')}</div>`
    : '';

  return `<section class="player player-${side}" aria-label="${name}">
    <div class="identity">
      <div class="portrait">${viewerImage('avatar', player.avatar, 'avatar')}</div>
      <div class="player-details">
        <h2>${identity}</h2>
        <div class="fort-stats">
          <div class="fort-stat">
            <img class="stat-icon" src="/web/castle_icon.webp" alt="Hrad">
            <span class="value-wrap">
              <strong class="hp" id="hp${side}">—</strong>
              <span class="change" id="hpChange${side}" hidden></span>
            </span>
            <span class="target">/ ${esc(player.target)}</span>
          </div>
          <div class="fort-stat wall-stat">
            <img class="stat-icon" src="/web/wall_icon.webp" alt="Hradby">
            <span class="value-wrap">
              <strong id="wall${side}">—</strong>
              <span class="change" id="wallChange${side}" hidden></span>
            </span>
          </div>
        </div>
        <div class="health-track" aria-hidden="true">
          <span id="health${side}"></span>
        </div>
      </div>
    </div>
    ${copy}
  </section>`;
}

function viewerFort(side, player) {
  return `<div class="fort fort-${side}" id="fort${side}" aria-hidden="true">
    <div class="castle" id="castle${side}">
      ${viewerImage('castle', player.castle, 'building')}
    </div>
    <div class="wall" id="wallImage${side}">
      ${viewerImage('wall', player.wall, 'building')}
    </div>
  </div>`;
}

function viewerHand(side, player) {
  const resources = [
    ['MAGIC', 'magie_icon', 'Magie'],
    ['ATTACK', 'utok_icon', 'Útok'],
    ['STONES', 'kamen_icon2', 'Kámen'],
    ['CHAOS', 'chaos_icon', 'Chaos']
  ];

  return `<section class="supply supply-${side}" aria-label="${esc('Suroviny a karty – ' + player.name)}">
    <div class="resources">
      ${resources.map(([key, image, label]) => `
        <div class="resource" title="${label}">
          <img src="/web/${image}.webp" alt="${label}">
          <div class="resource-numbers">
            <span class="value-wrap">
              <strong id="res${side}${key}">—</strong>
              <span class="change" id="resChange${side}${key}" hidden></span>
            </span>
            <span class="income">
              <span class="sr-only">Přírůstek </span>
              <span id="mine${side}${key}">—</span>
            </span>
          </div>
        </div>`).join('')}
    </div>
    <div class="hand-heading">
      <h2>Ruka <span id="handCount${side}"></span></h2>
      <div class="piles">
        <span>Balíček <b id="deck${side}">—</b></span>
        <span>Odhoz <b id="discard${side}">—</b></span>
      </div>
    </div>
    <div class="hand" id="hand${side}" aria-label="${esc('Karty v ruce – ' + player.name)}"></div>
  </section>`;
}

// ── Vzhled přehrávače ────────────────────────────────────────────────────────

const VIEWER_CSS = `
  :root{
    --bronze:#967344;
    --edge:#705332;
    --stone:#100d10;
    --ink:#0b090c;
    --side-a:#a9c9ed;
    --side-b:#f2a378;
    --scene-card:clamp(210px,17vw,282px);
    --hand-height:clamp(78px,11.3vh,124px);
    --side-space:clamp(16px,2.7vw,54px);
    --journal-width:clamp(268px,23vw,382px)
  }

  *{scrollbar-color:#82633e #110e10;scrollbar-width:thin}
  body,h1,h2,h3,p,figure,ol,ul{margin:0}
  button,input,select{font:inherit}
  button,select,input[type=range]{cursor:pointer}
  button,select,a,input{touch-action:manipulation}
  button{border:0;background:none;color:inherit;padding:0}
  button:disabled{opacity:.42;cursor:default}
  button:focus-visible,a:focus-visible,select:focus-visible,input:focus-visible{
    outline:2px solid #ffdc91;outline-offset:3px
  }
  button:focus:not(:focus-visible){outline:none}
  img{user-select:none;-webkit-user-drag:none}
  img.failed{visibility:hidden}
  a{color:var(--gold)}
  h1,h2,h3{font-family:var(--display);line-height:1.2}
  .symbol{display:block;width:21px;height:21px;flex:none}
  .side-A,.player-A,.fort-A,.supply-A{--side:var(--side-a)}
  .side-B,.player-B,.fort-B,.supply-B{--side:var(--side-b)}
  .side-A,.side-B{color:var(--side)}
  .muted{color:var(--muted)}
  .rule{
    height:1px;
    background:linear-gradient(90deg,transparent,#755837 22%,#bb955d 50%,#755837 78%,transparent)
  }

  body{
    color:var(--text);
    background:linear-gradient(#0b090cdd,#0b090cf0),url(/web/kov_kamen.webp);
    font:16px/1.35 var(--body);
    font-variant-numeric:lining-nums tabular-nums;
    min-width:0;
    height:100vh;
    height:100dvh;
    display:grid;
    grid-template-rows:auto minmax(0,1fr) auto;
    overflow:hidden
  }

  .skip{
    position:fixed;top:8px;left:8px;z-index:100;
    padding:12px 20px;background:#100d10;
    transform:translateY(-160%)
  }
  .skip:focus{transform:none}

  .metal{
    min-height:42px;
    border:8px solid transparent;
    border-image:url(/web/btn_kov.webp) 40 fill / 13px stretch;
    padding:2px 12px;
    color:var(--light-gold);
    font:600 14px/1.3 var(--display);
    text-shadow:0 2px 3px #000;
    display:inline-flex;align-items:center;justify-content:center;gap:8px;
    transition:filter .15s,transform .15s
  }
  .metal:hover:not(:disabled){filter:brightness(1.25)}
  .metal:active:not(:disabled){transform:translateY(1px)}

  /* Horní pás */
  .topbar{
    position:relative;z-index:5;
    min-height:54px;
    display:grid;
    grid-template-columns:1fr auto 1fr;
    align-items:center;
    padding:3px var(--side-space);
    gap:18px;
    background:linear-gradient(#181315e8,#0d0a0deb),url(/web/kov_kamen.webp);
    box-shadow:0 3px 14px #0008
  }
  .topbar::after,.battlefield::after,.playback::before{
    content:"";position:absolute;left:0;right:0;height:2px;
    background:linear-gradient(90deg,#3b2b1d,#987044 24%,#d1ab70 50%,#987044 76%,#3b2b1d);
    box-shadow:0 1px 0 #070607;
    pointer-events:none;z-index:5
  }
  .topbar::after,.battlefield::after{bottom:0}
  .back,.share{
    display:inline-flex;gap:9px;align-items:center;
    min-height:44px;min-width:44px;
    color:var(--gold);font:600 14px/1.3 var(--display);
    text-decoration:none
  }
  .back{justify-self:start}
  .share{justify-self:end;justify-content:flex-end}
  .back:hover,.share:hover:not(:disabled){color:#ffe7b5}
  .back .symbol,.share .symbol{width:19px;height:19px}
  .record-title{display:flex;align-items:center;justify-content:center;gap:16px}
  .record-title h1{font-size:18px;color:var(--light-gold);letter-spacing:.045em}
  .record-meta{display:flex;align-items:center;gap:15px;color:var(--muted);font-size:15px}
  .record-meta>span{display:flex;align-items:center;gap:6px}
  .record-meta .symbol{width:16px;height:16px}
  .record-meta::before{content:"";height:17px;width:1px;background:var(--edge)}
  .share-state{
    position:fixed;z-index:50;top:64px;right:var(--side-space);
    padding:12px 18px;background:#151014;
    color:var(--light-gold);box-shadow:0 6px 24px #000a;
    border-block:1px solid var(--bronze)
  }
  .share-state:empty{display:none}

  /* Bojiště */
  .match{
    min-height:0;
    display:grid;
    grid-template-rows:minmax(0,1fr) clamp(210px,28vh,295px)
  }
  .battlefield{
    position:relative;isolation:isolate;
    min-height:0;overflow:hidden;
    background:#17151a
  }
  .landscape{
    position:absolute;inset:0;z-index:-4;
    width:100%;height:100%;
    object-fit:cover;object-position:center bottom
  }
  .battlefield::before{
    content:"";position:absolute;inset:0;z-index:-3;
    background:
      linear-gradient(180deg,#09080bda 0%,#09080b80 18%,transparent 48%,#100c1026 76%,#080609c4 100%),
      linear-gradient(90deg,#09080b66,transparent 36%,transparent 64%,#09080b66)
  }
  .ground{
    position:absolute;bottom:0;left:0;right:0;
    height:15%;z-index:-1;
    background:linear-gradient(transparent,#0b080bd9);
    pointer-events:none
  }
  .fort{
    position:absolute;bottom:0;
    width:calc(50% - var(--scene-card) * .43);
    height:79%;z-index:-2;
    pointer-events:none
  }
  .fort-A{left:0}
  .fort-B{right:0;transform:scaleX(-1)}
  .castle,.wall{
    position:absolute;bottom:0;
    transition:height .55s cubic-bezier(.22,.74,.24,1),filter .4s,opacity .4s;
    transform-origin:center bottom;
    will-change:height
  }
  .castle{left:0;width:58%;height:73%}
  .wall{right:0;width:56%;height:66%;overflow:hidden}
  .building{
    width:100%;height:100%;display:block;
    object-fit:contain;object-position:center bottom;
    filter:drop-shadow(0 5px 5px #0007)
  }
  .wall .building{transform:translateY(var(--sunk,45%));transition:transform .55s cubic-bezier(.22,.74,.24,1)}
  .fort.unknown .building{filter:grayscale(.45) brightness(.66)}
  .fort.destroyed .castle{filter:grayscale(.9) brightness(.42)}
  .fort.hit .castle{animation:impact .36s ease-out}
  .fort.repaired .castle{animation:restore .52s ease-out}
  @keyframes impact{
    0%,100%{transform:translateX(0)}
    23%{transform:translateX(-5px)}
    48%{transform:translateX(4px)}
    72%{transform:translateX(-2px)}
  }
  @keyframes restore{
    0%,100%{filter:brightness(1)}
    42%{filter:brightness(1.28)}
  }

  /* Portréty a stav opevnění */
  .player{
    position:absolute;top:clamp(12px,2.1vh,28px);
    width:min(33%,510px);z-index:2;
    text-shadow:0 2px 3px #000,0 0 9px #000;
    isolation:isolate
  }
  .player::before{
    content:"";position:absolute;z-index:-1;
    inset:-18px -24px -24px;
    background:radial-gradient(ellipse at 38% 30%,#09070ae8 0%,#09070ab8 44%,transparent 76%);
    pointer-events:none
  }
  .player-A{left:var(--side-space)}
  .player-B{right:var(--side-space);text-align:right}
  .player-B::before{transform:scaleX(-1)}
  .identity{display:flex;align-items:center;gap:15px}
  .player-B .identity,.player-B .fort-stats{flex-direction:row-reverse}
  .portrait{
    flex:none;
    width:clamp(65px,5.6vw,94px);aspect-ratio:1;
    padding:3px;
    background:linear-gradient(135deg,#d4ad70,#5b4025 43%,#aa804a 78%,#49321f);
    box-shadow:0 2px 0 #080709,0 5px 14px #000a;
    clip-path:polygon(10% 0,90% 0,100% 10%,100% 90%,90% 100%,10% 100%,0 90%,0 10%)
  }
  .avatar{
    display:block;width:100%;height:100%;object-fit:cover;
    background:#110e11;clip-path:inherit
  }
  .player-details{min-width:0;flex:1;max-width:320px}
  .player h2{font-size:clamp(17px,1.45vw,26px);color:var(--side)}
  .player-name{
    display:block;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;
    color:var(--side);text-decoration-color:var(--side)
  }
  a.player-name{min-height:40px;line-height:40px}
  .fort-stats{
    display:flex;align-items:center;gap:clamp(12px,1.45vw,26px);
    margin:3px 0 6px
  }
  .fort-stat{display:flex;align-items:center;gap:6px;white-space:nowrap}
  .stat-icon{
    display:block;width:28px;height:28px;object-fit:contain;
    filter:drop-shadow(0 2px 2px #000)
  }
  .fort-stat strong{font:700 23px/1 var(--display);color:var(--text)}
  .fort-stat .hp{font-size:clamp(26px,2.2vw,38px);color:var(--side)}
  .target{color:#e0d1b8;font-size:16px}
  .health-track{height:5px;background:#070608;box-shadow:0 0 0 1px #8c704a99}
  .health-track span{
    display:block;height:100%;width:0;background:var(--side);
    transition:width .5s cubic-bezier(.22,.74,.24,1)
  }
  .player-B .health-track span{margin-left:auto}
  .player-tools{margin-top:5px}
  .player-tools button{
    color:var(--gold);font-size:14px;min-height:40px;
    padding:0 8px;text-shadow:0 1px 3px #000;
    background:#0b090bd9
  }
  .player-tools button:hover{color:#ffe6ae;text-decoration:underline}
  .value-wrap{display:inline-flex;position:relative;align-items:center}
  .change{
    position:absolute;bottom:100%;left:50%;
    z-index:6;pointer-events:none;
    transform:translate(-50%,-4px);
    font:700 17px/1.15 var(--body);
    padding:2px 6px;white-space:nowrap;
    background:#0b090df5;box-shadow:0 3px 8px #0007;
    animation:change-rise 1.65s ease-out both;
    text-shadow:none
  }
  .fort-stat .change{bottom:auto;top:calc(100% + 12px)}   /* pod údajem, ať nezakrývá jméno */
  .change.positive{color:var(--ok)}
  .change.negative{color:#ff9e89}
  @keyframes change-rise{
    0%{opacity:0;transform:translate(-50%,6px)}
    15%,73%{opacity:1;transform:translate(-50%,-4px)}
    100%{opacity:0;transform:translate(-50%,-16px)}
  }

  /* Ústřední karta */
  .focus-stage{
    position:absolute;inset:0;
    display:flex;flex-direction:column;
    align-items:center;justify-content:center;
    padding:8px 0 12px;pointer-events:none;z-index:3
  }
  .focus-stage>*{pointer-events:auto}
  .action-line{
    display:flex;align-items:center;justify-content:center;
    gap:8px;min-height:28px;max-width:36%;
    padding:3px 15px 5px;
    font:600 14px/1.25 var(--display);
    text-shadow:0 2px 3px #000;
    background:linear-gradient(90deg,transparent,#0b080bea 13%,#0b080bea 87%,transparent)
  }
  .action-line b{
    min-width:0;overflow:hidden;text-overflow:ellipsis;white-space:nowrap
  }
  .action-line span{white-space:nowrap}
  .action-line .discard-label{color:#f2b29d}
  .card-host{
    min-height:0;max-height:calc(100% - 32px);
    width:var(--scene-card);
    display:flex;justify-content:center;
    filter:drop-shadow(0 10px 13px #000b)
  }
  .game-card{
    width:100%;min-height:0;max-height:100%;
    display:flex;flex-direction:column;
    position:relative;
    background:linear-gradient(#2b211af7,#120e11fa 72%),url(/web/kov_kamen.webp);
    background-clip:padding-box;
    border:13px solid transparent;
    border-image:url(/web/ram_tichy.webp) 26 / 13px stretch;
    padding:4px;
    color:var(--text)
  }
  .game-card.enter{animation:deal .32s cubic-bezier(.2,.8,.2,1) both}
  @keyframes deal{
    from{opacity:.2;transform:translateY(15px) scale(.96)}
    to{opacity:1;transform:none}
  }
  .card-art{
    width:100%;position:relative;flex:1 1 auto;
    min-height:60px;height:clamp(100px,17vh,220px);
    background:#0b080b;
    box-shadow:0 0 0 1px #9b7748,0 0 0 3px #0a080a;
    overflow:hidden
  }
  .card-art>img{
    display:block;width:100%;height:100%;
    object-fit:cover;object-position:center 42%
  }
  .card-cost{
    position:absolute;left:0;top:0;
    display:inline-flex;align-items:center;gap:4px;
    min-height:35px;
    padding:3px 10px 5px 6px;
    background:linear-gradient(125deg,#0b080b 65%,#0b080bc9);
    clip-path:polygon(0 0,100% 0,100% 75%,84% 100%,0 100%);
    color:#fff0d4;font:700 20px/1.2 var(--display)
  }
  .card-cost img{width:25px;height:25px;object-fit:contain}
  .card-body{display:flex;flex-direction:column;min-height:0;padding:9px 5px 4px}
  .card-body h3{
    font-size:clamp(16px,1.19vw,22px);text-align:center;
    color:var(--light-gold);overflow-wrap:anywhere;text-wrap:balance
  }
  .rarity{
    display:flex;align-items:center;justify-content:center;
    margin:5px 0;gap:9px;font:600 13px/1.3 var(--display);
    letter-spacing:.04em;color:var(--muted)
  }
  .rarity::before,.rarity::after{
    content:"";height:1px;flex:1;
    background:linear-gradient(90deg,transparent,#8e7047)
  }
  .rarity::after{transform:scaleX(-1)}
  .rarity-RARE{color:#a7cff2}
  .rarity-EPIC{color:#dfbde8}
  .rarity-LEGENDARY{color:#f4c578}
  .card-description{
    min-height:0;
    max-height:clamp(58px,10vh,132px);
    overflow:auto;overscroll-behavior:contain;
    font-size:15px;line-height:1.32;
    overflow-wrap:anywhere;white-space:pre-line;
    padding:2px 3px;
    scrollbar-gutter:stable
  }
  .card-description strong{color:var(--light-gold)}
  .game-card.discarded .card-art>img{filter:grayscale(.82) brightness(.68)}
  .game-card.discarded{border-image-source:url(/web/ram_tichy.webp)}
  .discard-mark{
    position:absolute;bottom:13%;left:-5%;width:110%;
    transform:rotate(-8deg);
    color:#f3c1a9;
    background:#231315ed;
    border-block:1px solid #c38a69;
    padding:5px;text-align:center;
    font:700 14px/1.25 var(--display);letter-spacing:.075em
  }
  .inspect{
    display:block;width:100%;height:100%;min-height:40px;
    position:absolute;inset:0;cursor:zoom-in
  }
  .inspect:focus-visible{outline-offset:-4px}
  .scene-message{
    width:min(380px,38%);
    max-height:100%;overflow:auto;
    padding:24px 22px;text-align:center;
    background:linear-gradient(90deg,transparent,#0b090bf2 12%,#0b090bf2 88%,transparent);
    text-shadow:0 2px 4px #000
  }
  .scene-message h2{
    margin:9px 0;
    color:var(--light-gold);font-size:clamp(23px,2vw,34px);
    overflow-wrap:anywhere
  }
  .scene-message .eyebrow{
    font:600 14px/1.3 var(--display);
    color:var(--muted);letter-spacing:.09em
  }
  .scene-message .rule{margin:12px 0}
  .scene-message .metal{margin-top:15px}
  .trophy{display:block;width:58px;height:58px;object-fit:contain;margin:0 auto 8px}
  .final-score{
    display:flex;align-items:center;justify-content:center;
    gap:15px;font:700 28px/1.2 var(--display)
  }
  .final-score img{width:29px;height:29px;object-fit:contain;vertical-align:middle}
  .state-note{
    position:absolute;bottom:8px;left:var(--side-space);
    max-width:29%;font-size:14px;
    padding:4px 8px;background:#0b090bef;color:var(--muted);
    z-index:2
  }

  /* Dolní herní stůl */
  .tabletop{
    display:grid;
    grid-template-columns:minmax(0,1fr) var(--journal-width) minmax(0,1fr);
    min-height:0;
    background:linear-gradient(#171216e8,#0e0b0ef2),url(/web/kov_kamen.webp);
    box-shadow:inset 0 8px 22px #0007;
    position:relative
  }
  .supply{
    padding:0 clamp(14px,2vw,36px) 7px;
    min-width:0;min-height:0;
    display:flex;flex-direction:column
  }
  .resources{
    display:grid;grid-template-columns:repeat(4,minmax(0,1fr));
    align-items:center;
    gap:6px;
    min-height:clamp(55px,7.3vh,78px);
    border-bottom:1px solid var(--line)
  }
  .resource{
    display:flex;align-items:center;justify-content:center;
    gap:clamp(4px,.6vw,12px);min-width:0;
    position:relative
  }
  .resource:not(:last-child)::after{
    content:"";position:absolute;right:-3px;top:12%;height:76%;
    width:1px;background:linear-gradient(transparent,#715536,transparent)
  }
  .resource>img{
    width:clamp(26px,2.4vw,41px);height:clamp(26px,2.4vw,41px);
    object-fit:contain;
    filter:drop-shadow(0 2px 3px #000)
  }
  .resource-numbers{display:flex;align-items:baseline;gap:6px}
  .resource strong{
    font:700 clamp(19px,1.6vw,29px)/1 var(--display);
    color:#f1e4ce
  }
  .income{color:#a7d6a1;font-size:15px;white-space:nowrap}
  .hand-heading{
    display:flex;gap:12px;justify-content:space-between;
    align-items:center;min-height:38px
  }
  .hand-heading h2{
    font-size:15px;color:var(--side);white-space:nowrap;
    letter-spacing:.035em
  }
  .hand-heading h2 span{color:var(--muted);font-family:var(--body)}
  .piles{display:flex;align-items:center;gap:17px;color:var(--muted);font-size:14px}
  .piles b{color:var(--text);font-size:16px;margin-left:3px}
  .hand{
    flex:1;min-height:0;
    display:flex;align-items:center;justify-content:safe center;
    gap:clamp(5px,.6vw,12px);
    padding:9px 5px 6px;
    overflow-x:auto;overflow-y:hidden;
    overscroll-behavior-inline:contain
  }
  .hand-empty{color:var(--muted);font-style:italic;font-size:15px}
  .mini-card{
    flex:0 0 auto;position:relative;
    height:min(100%,var(--hand-height));
    min-width:40px;min-height:55px;aspect-ratio:5/7;
    background:#171115;
    box-shadow:0 0 0 1px #9c7647,0 0 0 3px #090709,0 5px 9px #0009;
    transition:transform .18s ease,filter .18s ease,box-shadow .18s ease
  }
  .mini-card>img{
    display:block;width:100%;height:100%;object-fit:cover
  }
  .mini-cost{
    position:absolute;top:0;left:0;
    display:flex;align-items:center;gap:2px;
    background:#0b090bf2;padding:2px 5px 3px 3px;
    color:#fff0d1;
    font:700 14px/1.2 var(--body)
  }
  .mini-cost img{width:16px;height:16px;object-fit:contain}
  .mini-card:focus-visible,.mini-card[aria-expanded=true]{
    z-index:2;transform:translateY(-5px);
    box-shadow:0 0 0 2px var(--light-gold),0 6px 13px #000
  }
  @media(hover:hover){
    .mini-card:hover{
      z-index:2;transform:translateY(-6px);
      filter:brightness(1.12);
      box-shadow:0 0 0 2px var(--light-gold),0 6px 13px #000
    }
  }

  /* Průběh */
  .journal{
    display:flex;flex-direction:column;min-height:0;min-width:0;
    background:linear-gradient(90deg,#08070977,#0c090dd9 12%,#0c090dd9 88%,#08070977);
    border-inline:1px solid #57412c
  }
  .journal-title{
    min-height:42px;padding:0 15px;
    display:flex;align-items:center;justify-content:space-between;
    gap:10px;border-bottom:1px solid var(--line)
  }
  .journal-title h2{
    color:var(--gold);font-size:15px;letter-spacing:.04em
  }
  .journal-title>span{color:var(--muted);font-size:14px}
  .journal-toggle,.journal-close{display:none}
  .timeline-log{
    min-height:0;flex:1;
    overflow:auto;overscroll-behavior:contain;
    padding:5px 0 12px;
    scroll-padding-block:6px
  }
  .turn-group h3{
    display:flex;align-items:center;gap:10px;
    padding:6px 14px 3px;
    font:600 13px/1.3 var(--display);
    color:var(--muted)
  }
  .turn-group h3::after{content:"";height:1px;background:var(--line);flex:1}
  .log-row{
    display:block;width:100%;min-height:42px;
    padding:7px 15px;
    text-align:left;font-size:15px;line-height:1.3;
    overflow-wrap:anywhere;position:relative;
    color:#ded2bf
  }
  .log-row:hover{background:#e2bc7612}
  .log-row[aria-current=step]{
    color:#fff0d4;
    background:linear-gradient(90deg,#71512d22,#a5794144 45%,#71512d22);
    box-shadow:inset 0 1px #906b3e,inset 0 -1px #906b3e
  }
  .log-row[aria-current=step] .log-action{font-weight:bold}
  .log-row:focus-visible{outline-offset:-3px}
  .log-actor{font-weight:700;margin-right:5px}
  .log-cost{display:inline-flex;align-items:center;gap:3px;white-space:nowrap;margin-left:5px}
  .log-cost img{width:17px;height:17px;object-fit:contain;vertical-align:middle}
  .log-extra{display:block;margin-top:3px;font-size:14px;color:#d3c4ae}
  .log-result{color:var(--light-gold);font-weight:bold}
  .log-empty{padding:16px;color:var(--muted)}

  /* Přehrávání a graf */
  .playback{
    z-index:6;position:relative;
    padding:6px var(--side-space) max(7px,env(safe-area-inset-bottom));
    background:linear-gradient(#120e12f5,#0a080bf7),url(/web/kov_kamen.webp);
    box-shadow:0 -4px 14px #0006
  }
  .playback::before{top:0}
  .controls{
    display:grid;
    grid-template-columns:auto minmax(160px,1fr) auto;
    align-items:center;
    gap:clamp(16px,2.2vw,45px)
  }
  .transport-group{display:flex;align-items:center;gap:3px}
  .transport{
    display:inline-flex;align-items:center;justify-content:center;
    width:44px;height:46px;color:var(--gold);
    transition:background .15s,color .15s,filter .15s
  }
  .transport .symbol{width:23px;height:23px}
  .transport:hover:not(:disabled){color:#ffebc1;background-color:#e2bc7612}
  .transport.primary{width:64px;height:54px;padding:0}
  .transport.primary .symbol{width:28px;height:28px}
  .scrubber{min-width:0;padding:0 1px}
  .chart-header{
    display:flex;align-items:center;justify-content:space-between;
    gap:14px;min-height:23px;
    font-size:14px;color:var(--muted)
  }
  .chart-header strong{font:600 15px/1.3 var(--display);color:var(--gold)}
  .legend{display:flex;align-items:center;gap:14px;min-width:0}
  .legend span{
    display:flex;align-items:center;gap:6px;min-width:0
  }
  .legend b{
    font-weight:400;white-space:nowrap;
    max-width:15vw;overflow:hidden;text-overflow:ellipsis
  }
  .legend span::before{
    content:"";width:20px;flex:none;height:0;
    border-top:2px solid currentColor
  }
  .legend .side-B::before{border-top-style:dashed}
  .graph{
    display:block;position:relative;width:calc(100% - 16px);
    margin:0 8px;
    height:clamp(40px,5.6vh,70px);
    cursor:crosshair;
    background:linear-gradient(transparent,#c3985e08);
    touch-action:pan-y
  }
  .graph svg{display:block;width:100%;height:100%;overflow:visible}
  .graph .grid-line{stroke:#5a4936;stroke-width:1;opacity:.65}
  .graph .series{
    fill:none;stroke-width:2.2;vector-effect:non-scaling-stroke;
    stroke-linejoin:round;stroke-linecap:round
  }
  .graph .series-A{stroke:var(--side-a)}
  .graph .series-B{stroke:var(--side-b);stroke-dasharray:6 4}
  .cursor-line{
    position:absolute;width:1px;top:0;bottom:0;
    background:#efd298;pointer-events:none;
    box-shadow:0 0 0 1px #0b090b88
  }
  .graph-point{
    position:absolute;width:9px;height:9px;
    transform:translate(-50%,-50%) rotate(45deg);
    background:var(--side);box-shadow:0 0 0 1px #090709;
    pointer-events:none
  }
  .graph-point.side-B{border-radius:50%}
  .graph-tip{
    position:absolute;bottom:100%;z-index:5;
    background:#100d10fa;box-shadow:0 4px 14px #0009;
    color:var(--text);font-size:14px;
    padding:7px 10px;white-space:nowrap;pointer-events:none;
    border-block:1px solid var(--bronze)
  }
  .range{
    display:block;width:100%;height:40px;
    margin:-7px 0 -7px;position:relative;
    padding:0;appearance:none;-webkit-appearance:none;background:transparent;
    --progress:0%
  }
  .range::-webkit-slider-runnable-track{
    height:5px;
    background:linear-gradient(90deg,#d4aa67 var(--progress),#54402c var(--progress));
    box-shadow:0 1px 0 #000
  }
  .range::-moz-range-track{
    height:5px;background:#54402c;box-shadow:0 1px 0 #000
  }
  .range::-moz-range-progress{height:5px;background:#d4aa67}
  .range::-webkit-slider-thumb{
    appearance:none;-webkit-appearance:none;
    height:16px;width:16px;margin-top:-5.5px;
    background:linear-gradient(135deg,#ffe6af,#ac7c42);
    border:2px solid #4a321d;
    transform:rotate(45deg);
    box-shadow:1px 1px 3px #000
  }
  .range::-moz-range-thumb{
    width:13px;height:13px;border-radius:0;
    background:linear-gradient(135deg,#ffe6af,#ac7c42);
    border:2px solid #4a321d;
    transform:rotate(45deg)
  }
  .speed-box{display:flex;align-items:center;gap:12px}
  .speed-label{display:grid;gap:3px;color:var(--muted);font-size:14px}
  .speed-label select{
    appearance:auto;min-width:84px;min-height:42px;
    padding:5px 9px;color:var(--light-gold);
    font:600 16px var(--body);background:#100d10;
    border:1px solid #8a693e;border-radius:0
  }
  .position-count{white-space:nowrap}
  .playback-message{font-size:14px;color:var(--muted);text-align:center}

  /* Detail karty na myši a v dialogu */
  .preview{
    position:fixed;z-index:30;
    width:min(275px,80vw);max-height:85vh;
    pointer-events:none;
    filter:drop-shadow(0 12px 20px #000e)
  }
  .preview .game-card{max-height:85vh}
  .preview .card-art{height:185px;flex-shrink:1}
  .preview .card-description{max-height:21vh}
  .card-dialog{
    color:var(--text);background:transparent;
    border:0;padding:0;
    width:min(360px,calc(100vw - 32px));
    max-height:calc(100dvh - 24px);
    overflow:auto;
    filter:drop-shadow(0 15px 30px #000e)
  }
  .card-dialog::backdrop{background:#070609cf}
  .dialog-toolbar{
    display:flex;justify-content:flex-end;align-items:center;
    background:#100d10;min-height:44px;padding:0 7px
  }
  .dialog-close,.journal-close{
    align-items:center;justify-content:center;
    gap:7px;min-width:44px;min-height:44px;
    color:var(--gold);font-size:15px
  }
  .dialog-close{display:inline-flex}
  .dialog-close:hover,.journal-close:hover{color:var(--light-gold)}
  .card-dialog .game-card{max-height:none}
  .card-dialog .card-art{
    height:auto;aspect-ratio:1/1;min-height:0;flex:none
  }
  .card-dialog .card-body h3{font-size:23px}
  .card-dialog .card-description{
    max-height:none;overflow:visible;font-size:17px;
    line-height:1.48;padding:7px
  }
  .card-dialog .rarity{font-size:14px;margin:10px 0}
  .empty-view{
    display:grid;place-items:center;
    height:100%;padding:20px;text-align:center
  }
  .empty-view h2{color:var(--gold);margin-bottom:10px}

  @media(min-width:1650px) and (min-height:900px){
    .topbar{min-height:64px}
    .action-line{font-size:16px;min-height:34px}
    .game-card{border-width:16px;border-image-width:16px;padding:6px}
    .card-description{font-size:17px}
    .journal-title{min-height:48px}
    .journal-title h2,.hand-heading h2{font-size:17px}
    .hand-heading{min-height:45px}
    .log-row{font-size:16px}
    .playback{padding-top:10px;padding-bottom:12px}
  }

  @media(max-height:850px) and (min-width:961px){
    :root{--scene-card:clamp(205px,16vw,245px)}
    .topbar{min-height:49px}
    .match{grid-template-rows:minmax(0,1fr) clamp(190px,27vh,230px)}
    .card-art{height:clamp(85px,15vh,132px)}
    .card-body{padding-top:7px}
    .card-description{font-size:14px;max-height:8.7vh}
    .game-card{border-width:11px;border-image-width:11px}
    .player{top:12px}
    .action-line{min-height:26px;font-size:13px}
    .hand-heading{min-height:34px}
    .resources{min-height:51px}
    .journal-title{min-height:38px}
    .playback{padding-top:5px;padding-bottom:5px}
    .graph{height:40px}
    .scene-message{padding:12px 18px}
    .trophy{width:46px;height:46px}
  }

  @media(max-width:1190px){
    :root{--side-space:18px;--journal-width:255px;--scene-card:210px}
    .identity{gap:10px}
    .portrait{width:64px}
    .fort-stats{gap:11px}
    .stat-icon{width:23px;height:23px}
    .fort-stat{gap:4px}
    .target{font-size:14px}
    .resource-numbers{flex-direction:column;gap:1px;align-items:center}
    .income{font-size:14px}
    .supply{padding-inline:13px}
    .piles{gap:10px}
    .record-title{gap:11px}
    .record-meta{gap:10px}
    .record-meta::before{display:none}
    .share,.back{font-size:13px}
    .controls{gap:16px}
    .transport{width:40px}
    .transport-group{gap:0}
    .speed-label select{min-width:75px}
  }

  @media(max-width:960px){
    :root{
      --scene-card:clamp(190px,26vw,235px);
      --hand-height:108px;--side-space:16px
    }
    body{height:auto;min-height:100vh;min-height:100dvh;overflow:visible}
    .topbar{grid-template-columns:1fr auto 1fr;gap:10px;min-height:55px}
    .record-title{flex-direction:column;gap:3px;padding:5px 0}
    .record-title h1{font-size:16px}
    .record-meta{font-size:14px}
    .share .wide-text{display:none}
    .share{justify-content:center;justify-self:end}
    .back{font-size:14px}
    .match{grid-template-rows:clamp(405px,52vh,560px) auto}
    .tabletop{grid-template-columns:minmax(0,1fr) minmax(0,1fr)}
    .supply-A{grid-column:1;grid-row:1;border-right:1px solid var(--line)}
    .supply-B{grid-column:2;grid-row:1}
    .supply{min-height:210px}
    .resources{min-height:62px}
    .hand{height:125px;flex:auto}
    .hand-heading{flex-wrap:wrap;gap:5px}
    .piles{font-size:14px}
    .journal{
      display:none;grid-column:1/-1;grid-row:2;
      max-height:330px;min-height:200px;border-inline:0;border-top:1px solid var(--edge)
    }
    .journal.open{display:flex}
    .journal-close{display:inline-flex}
    .journal-toggle{
      display:inline-flex;align-items:center;justify-content:center;
      min-height:44px;min-width:44px;gap:7px;color:var(--gold)
    }
    .journal-toggle .symbol{width:22px;height:22px}
    .journal-toggle[aria-expanded=true]{color:var(--light-gold)}
    .player{width:32%;top:14px}
    .identity{align-items:flex-start}
    .portrait{width:53px}
    .player h2{font-size:16px}
    .fort-stats{flex-wrap:wrap;gap:5px 10px}
    .fort-stat .hp{font-size:25px}
    .fort-stat strong{font-size:20px}
    .fort{height:68%}
    .castle{width:65%}
    .wall{width:58%}
    .player-tools button{font-size:13px}
    .focus-stage{padding-top:15px}
    .action-line{font-size:13px;max-width:38%;gap:5px}
    .scene-message{width:44%;padding-inline:16px}
    .scene-message h2{font-size:23px}
    .playback{position:sticky;bottom:0;padding-top:5px}
    .controls{gap:8px 12px;grid-template-columns:1fr auto}
    .scrubber{grid-column:1/-1;grid-row:1}
    .transport-group{grid-column:1;grid-row:2;justify-content:center}
    .speed-box{grid-column:2;grid-row:2}
    .speed-label{display:flex;align-items:center;gap:7px}
    .transport.primary{height:47px}
    .graph{height:40px}
    .legend b{max-width:23vw}
    .chart-header{min-height:22px}
    .range{margin-block:-7px}
    .journal-title{min-height:45px}
    .journal-title>span{margin-left:auto}
    .state-note{max-width:30%}
  }

  @media(max-width:680px){
    :root{
      --scene-card:clamp(172px,46vw,215px);
      --side-space:11px;--hand-height:85px
    }
    .topbar{min-height:55px;padding-block:2px;gap:5px}
    .back .wide-text,.share .wide-text{display:none}
    .back,.share{justify-content:center;min-width:44px}
    .back .symbol,.share .symbol{width:23px;height:23px}
    .record-title h1{font-size:16px}
    .record-meta{font-size:13px;gap:12px}
    .record-meta .symbol{width:15px;height:15px}
    .share-state{left:12px;right:12px;top:65px;text-align:center}
    .match{grid-template-rows:clamp(449px,62vh,545px) auto}
    .battlefield::before{
      background:linear-gradient(#08070af5,#09080bd9 18%,#09080b55 36%,transparent 75%,#080609be)
    }
    .player{width:calc(50% - 15px);top:10px}
    .identity{gap:7px}
    .portrait{width:clamp(40px,10.5vw,56px)}
    .player h2{font-size:15px}
    .player-name{line-height:1.35}
    a.player-name{line-height:40px;margin-top:-9px;margin-bottom:-6px}
    .player-details{max-width:none}
    .fort-stats{gap:3px 8px;margin:4px 0}
    .fort-stat{gap:3px}
    .stat-icon{width:20px;height:20px}
    .fort-stat .hp{font-size:21px}
    .fort-stat strong{font-size:18px}
    .target{font-size:13px}
    .health-track{height:4px}
    .player-tools{margin-top:2px}
    .player-tools button{min-height:40px;padding:0 4px;font-size:13px}
    .fort{height:52%;width:43%}
    .castle{width:85%;left:-8%}
    .wall{width:72%;right:-2%}
    .focus-stage{
      padding:0 0 15px;
      top:100px;bottom:0;justify-content:center
    }
    .battlefield.has-tools .focus-stage{top:137px}
    .action-line{max-width:90%;font-size:13px;min-height:27px}
    .action-line b{max-width:42vw}
    .game-card{border-width:10px;border-image-width:10px;padding:3px}
    .card-body{padding:7px 3px 3px}
    .card-body h3{font-size:16px}
    .card-art{height:clamp(92px,15vh,135px);min-height:55px}
    .card-description{font-size:14px;line-height:1.3;max-height:75px;padding:2px}
    .rarity{font-size:13px;margin:4px 0;letter-spacing:0}
    .card-cost{font-size:17px;min-height:30px}
    .card-cost img{width:21px;height:21px}
    .scene-message{width:82%;padding:15px 25px}
    .scene-message h2{font-size:23px}
    .trophy{width:46px;height:46px}
    .state-note{
      left:0;right:0;bottom:0;max-width:none;
      text-align:center;font-size:13px;padding:3px 6px
    }
    .battlefield.has-note .focus-stage{padding-bottom:32px}
    .supply{min-height:0;padding:0 8px 6px}
    .resources{
      grid-template-columns:repeat(2,minmax(0,1fr));
      padding:8px 0;gap:8px 3px;min-height:0
    }
    .resource{gap:4px}
    .resource:nth-child(2)::after{display:none}
    .resource>img{height:24px;width:24px}
    .resource-numbers{flex-direction:row;align-items:baseline;gap:3px}
    .resource strong{font-size:18px}
    .income{font-size:13px}
    .change{font-size:15px}
    .hand-heading{
      display:block;min-height:0;padding:7px 0 2px
    }
    .hand-heading h2{font-size:14px;margin-bottom:4px}
    .piles{justify-content:space-between;gap:3px;font-size:13px}
    .piles b{font-size:14px;margin-left:1px}
    .hand{height:102px;gap:7px;padding:7px 4px 8px}
    .mini-card{height:80px;width:57px;min-height:55px}
    .mini-cost{font-size:13px}
    .mini-cost img{width:15px;height:15px}
    .hand-empty{font-size:14px;text-align:center}
    .playback{padding:5px 10px max(5px,env(safe-area-inset-bottom))}
    .controls{gap:0 3px}
    .chart-header{font-size:13px;gap:7px}
    .chart-header strong{font-size:14px}
    .legend{gap:7px}
    .legend span{gap:4px}
    .legend span::before{width:13px}
    .legend b{max-width:19vw}
    .transport{width:40px;height:44px}
    .transport.primary{width:52px;height:46px}
    .transport .symbol{width:21px;height:21px}
    .transport.primary .symbol{width:25px;height:25px}
    .speed-label>span{position:absolute;width:1px;height:1px;overflow:hidden;clip-path:inset(50%)}
    .speed-box{gap:5px}
    .speed-label select{min-width:62px;min-height:42px;padding:3px;font-size:15px}
    .journal-toggle{min-width:40px}
    .graph{height:40px}
    .range{margin-block:-8px}
    .preview{display:none}
    .card-dialog .card-body h3{font-size:21px}
    .card-dialog .card-description{font-size:16px}
  }

  @media(max-width:400px){
    .portrait{width:40px}
    .fort-stats{gap:3px 5px}
    .fort-stat .hp{font-size:20px}
    .fort-stat strong{font-size:17px}
    .stat-icon{width:18px;height:18px}
    .resource>img{width:21px;height:21px}
    .resource strong{font-size:17px}
    .resource{gap:3px}
    .resource-numbers{gap:2px}
    .piles{font-size:13px}
    .player-tools button{letter-spacing:0}
    .legend b{max-width:16vw}
  }

  @media(max-width:355px){
    .controls{grid-template-columns:1fr}
    .speed-box{grid-column:1;grid-row:3;justify-content:center}
    .speed-label>span{position:static;width:auto;height:auto;clip-path:none}
    .match{grid-template-rows:475px auto}
    .portrait{display:none}
    .resource-numbers{flex-direction:column;gap:0;align-items:center}
    .piles{flex-wrap:wrap}
  }

  @media(min-width:961px) and (max-height:680px){
    body{height:auto;min-height:100vh;overflow:auto}
    .match{grid-template-rows:350px 195px}
    .playback{position:sticky;bottom:0}
  }

  @media(max-height:540px) and (max-width:960px){
    .playback{position:relative}
  }

  @media(prefers-reduced-motion:reduce){
    .change{opacity:1;transform:translate(-50%,-4px)}
    .mini-card:hover,.mini-card:focus-visible,.mini-card[aria-expanded=true]{
      transform:none
    }
  }

  @media(forced-colors:active){
    .metal,.game-card,.mini-card,.portrait{
      border-image:none;border:2px solid CanvasText
    }
    .log-row[aria-current=step]{outline:2px solid Highlight;outline-offset:-3px}
    .graph .series{stroke:CanvasText}
    .health-track span,.cursor-line{background:CanvasText}
    .range{appearance:auto}
  }
`;

// ── Klientská část přehrávače ────────────────────────────────────────────────

/**
 * Funkce je vložena jako statický zdrojový kód bez interpolace uživatelských dat.
 * Jediným zdrojem proměnných dat je samostatný blok application/json.
 */
function viewerClient() {
  'use strict';

  const $ = id => document.getElementById(id);
  const data = JSON.parse($('replayData').textContent);
  const META = data.meta;
  const FRAMES = data.frames;
  const CARDS = data.cards;
  const ICONS = data.icons;
  const SIDES = ['A', 'B'];
  const RESOURCES = ['MAGIC', 'ATTACK', 'STONES', 'CHAOS'];
  const RESOURCE_INFO = {
    MAGIC: ['magie_icon', 'Magie'],
    ATTACK: ['utok_icon', 'Útok'],
    STONES: ['kamen_icon2', 'Kámen'],
    CHAOS: ['chaos_icon', 'Chaos']
  };
  const RARITIES = {
    COMMON: 'Běžná',
    RARE: 'Vzácná',
    EPIC: 'Epická',
    LEGENDARY: 'Legendární'
  };

  const owns = (object, key) => Object.prototype.hasOwnProperty.call(object, key);
  const finite = value => typeof value === 'number' && Number.isFinite(value);
  const showNumber = value => finite(value) ? String(value) : '—';
  const clamp = (value, min, max) => Math.max(min, Math.min(max, value));
  const esc = value => String(value ?? '').replace(/[&<>"']/g, char => ({
    '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
  }[char]));

  const reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)');
  const narrow = window.matchMedia('(max-width: 960px)');
  const canHover = window.matchMedia('(hover: hover) and (min-width: 681px)');

  const last = FRAMES.length - 1;
  const slider = $('progress');
  const log = $('timelineLog');
  const graph = $('graph');
  const dialog = $('cardDialog');
  const preview = $('preview');
  const logRows = [];
  const changeTimers = new Map();

  let index = -1;
  let playing = false;
  let timer = null;
  let shareTimer = null;
  let previewAnchor = null;
  let dialogAnchor = null;
  let previewTimer = null;

  // Výchozí obrázek se zkouší nejvýše jednou.
  function recoverImage(image) {
    if (!(image instanceof HTMLImageElement)) return;

    const small = image.dataset.small;
    const fallback = image.dataset.fallback;

    if (small && image.getAttribute('src') !== small) {
      delete image.dataset.small;
      image.src = small;
      return;
    }

    if (fallback && image.getAttribute('src') !== fallback) {
      delete image.dataset.fallback;
      image.src = fallback;
      return;
    }

    image.classList.add('failed');
  }

  document.addEventListener('error', event => {
    recoverImage(event.target);
  }, true);

  for (const image of document.images) {
    if (image.complete && !image.naturalWidth) recoverImage(image);
  }

  function playerName(side) {
    return side === 'A' || side === 'B' ? META[side].name : 'Neznámá strana';
  }

  function sideClass(side) {
    return side === 'A' || side === 'B' ? 'side-' + side : '';
  }

  function cardData(id) {
    return id && owns(CARDS, id) ? CARDS[id] : {};
  }

  function cardInfo(card, action = false) {
    const original = cardData(card.id);
    const discarded = action && card.action === 'discard';
    const cost = action
      ? discarded
        ? original.cost ?? (card.isXCost ? 'X' : null)
        : card.costPaid ?? original.cost ?? null
      : card.cost ?? original.cost ?? null;

    const rarity = String(card.rarity || original.rarity || '').toUpperCase();
    const art = typeof original.art === 'string' && /^art_[a-zA-Z0-9_-]+$/.test(original.art)
      ? original.art
      : 'art_default';

    return {
      name: (action ? card.cardName : card.name) || original.name || 'Neznámá karta',
      art,
      cost: action && card.isXCost && !discarded
        ? finite(card.costPaid) ? 'X = ' + card.costPaid : 'X'
        : cost,
      costType: card.costType || original.costType || null,
      rarity: owns(RARITIES, rarity) ? rarity : null,
      desc: original.desc || '',
      discarded
    };
  }

  function resourceIcon(type) {
    if (!owns(RESOURCE_INFO, type)) return '';
    const [image, name] = RESOURCE_INFO[type];
    return '<img src="/web/' + image + '.webp" alt="' + esc(name) + '">';
  }

  function formatDescription(value) {
    return esc(value)
      .replace(/\r\n?/g, '\n')
      .replace(/\*\*([^*]+?)\*\*/g, '<strong>$1</strong>');
  }

  function artImage(card, large) {
    const small = '/art/' + card.art + '.webp';
    const source = large ? '/web/' + card.art + '.webp' : small;
    return '<img src="' + esc(source) + '"'
      + (large ? ' data-small="' + esc(small) + '"' : '')
      + ' data-fallback="/art/art_default.webp" alt="" draggable="false">';
  }

  function cardMarkup(card, options = {}) {
    const cost = card.cost !== null && card.cost !== undefined
      ? '<span class="card-cost"><span class="sr-only">Cena </span>'
        + resourceIcon(card.costType) + esc(card.cost) + '</span>'
      : '';

    const rarity = card.rarity
      ? '<div class="rarity rarity-' + card.rarity + '">'
        + esc(RARITIES[card.rarity]) + '</div>'
      : '<div class="rule" style="margin:7px 0"></div>';

    const description = card.desc
      ? '<div class="card-description"' + (options.scene ? ' tabindex="0"' : '') + '>'
        + formatDescription(card.desc) + '</div>'
      : '';

    const inspect = options.scene
      ? '<button type="button" class="inspect" id="inspectCard"'
        + ' aria-label="' + esc('Zobrazit detail karty ' + card.name) + '"'
        + ' aria-haspopup="dialog" title="Zobrazit detail karty"></button>'
      : '';

    return '<article class="game-card'
      + (card.discarded ? ' discarded' : '')
      + (options.animate ? ' enter' : '') + '">'
      + '<div class="card-art">' + artImage(card, true)
      + cost
      + (card.discarded ? '<span class="discard-mark">Zahozená karta</span>' : '')
      + inspect + '</div>'
      + '<div class="card-body"><h3'
      + (options.dialog ? ' id="dialogCardName"' : '') + '>'
      + esc(card.name) + '</h3>' + rarity + description + '</div></article>';
  }

  function hidePreview() {
    clearTimeout(previewTimer);
    previewTimer = null;
    if (previewAnchor) previewAnchor.setAttribute('aria-expanded', 'false');
    previewAnchor = null;
    preview.hidden = true;
    preview.replaceChildren();
  }

  function showPreview(anchor, card) {
    if (!canHover.matches || dialog.open || !anchor.isConnected) return;
    hidePreview();
    previewAnchor = anchor;
    anchor.setAttribute('aria-expanded', 'true');
    preview.innerHTML = cardMarkup(card);
    preview.hidden = false;

    const rect = anchor.getBoundingClientRect();
    const box = preview.getBoundingClientRect();
    const left = clamp(
      rect.left + rect.width / 2 - box.width / 2,
      10,
      Math.max(10, window.innerWidth - box.width - 10)
    );

    let top = rect.top - box.height - 12;
    if (top < 10) top = Math.min(rect.bottom + 12, window.innerHeight - box.height - 10);

    preview.style.left = left + 'px';
    preview.style.top = Math.max(10, top) + 'px';
  }

  function openCard(anchor, card) {
    pause();
    hidePreview();
    dialogAnchor = anchor;
    $('dialogContent').innerHTML = cardMarkup(card, { dialog: true });
    if (!dialog.open) dialog.showModal();
    dialog.scrollTop = 0;
    $('closeCard').focus({ preventScroll: true });
  }

  function closeCard() {
    if (dialog.open) dialog.close();
  }

  $('closeCard').addEventListener('click', closeCard);

  dialog.addEventListener('click', event => {
    if (event.target !== dialog) return;
    const rect = dialog.getBoundingClientRect();
    if (event.clientX < rect.left || event.clientX > rect.right
      || event.clientY < rect.top || event.clientY > rect.bottom) {
      closeCard();
    }
  });

  dialog.addEventListener('close', () => {
    $('dialogContent').replaceChildren();
    if (dialogAnchor?.isConnected) dialogAnchor.focus({ preventScroll: true });
    dialogAnchor = null;
  });

  window.addEventListener('resize', hidePreview);
  window.addEventListener('scroll', hidePreview, { passive: true });

  function bindMiniCard(button, card) {
    button.addEventListener('pointerenter', event => {
      if (event.pointerType === 'touch' || !canHover.matches) return;
      clearTimeout(previewTimer);
      previewTimer = setTimeout(() => showPreview(button, card), 120);
    });
    button.addEventListener('pointerleave', hidePreview);
    button.addEventListener('focus', () => {
      if (button.matches(':focus-visible')) showPreview(button, card);
    });
    button.addEventListener('blur', hidePreview);
    button.addEventListener('click', () => openCard(button, card));
  }

  function renderHand(side, hand) {
    const holder = $('hand' + side);
    const oldScroll = holder.scrollLeft;
    const oldFocus = holder.contains(document.activeElement)
      ? Array.from(holder.children).indexOf(document.activeElement)
      : -1;

    holder.replaceChildren();

    $('handCount' + side).textContent = Array.isArray(hand) ? '(' + hand.length + ')' : '';

    if (!Array.isArray(hand) || hand.length === 0) {
      const empty = document.createElement('span');
      empty.className = 'hand-empty';
      empty.textContent = Array.isArray(hand) ? 'Prázdná ruka' : 'Ruka není zaznamenána';
      holder.appendChild(empty);
      return;
    }

    const fragment = document.createDocumentFragment();

    hand.forEach((item, position) => {
      const card = cardInfo(item);
      const button = document.createElement('button');
      button.type = 'button';
      button.className = 'mini-card';
      button.setAttribute('aria-haspopup', 'dialog');
      button.setAttribute('aria-expanded', 'false');

      const resource = owns(RESOURCE_INFO, card.costType)
        ? ' ' + RESOURCE_INFO[card.costType][1] : '';
      const costText = card.cost !== null ? ', cena ' + card.cost + resource : '';

      button.setAttribute('aria-label',
        (position + 1) + '. ' + card.name + costText + '. Zobrazit detail');

      button.innerHTML = artImage(card, false)
        + (card.cost !== null
          ? '<span class="mini-cost">' + resourceIcon(card.costType) + esc(card.cost) + '</span>'
          : '');

      bindMiniCard(button, card);
      fragment.appendChild(button);
    });

    holder.appendChild(fragment);
    holder.scrollLeft = oldScroll;

    if (oldFocus >= 0) {
      const next = holder.children[Math.min(oldFocus, holder.children.length - 1)];
      if (next) next.focus({ preventScroll: true });
    }
  }

  for (const side of SIDES) {
    $('hand' + side).addEventListener('scroll', hidePreview, { passive: true });
  }

  // Poslední známý stav se počítá předem, takže zpětný skok nikdy
  // nezobrazí hodnoty z budoucího tahu.
  const snapshots = [];
  let previousA = null;
  let previousB = null;

  for (const frame of FRAMES) {
    if (frame.state?.A) previousA = frame.state.A;
    if (frame.state?.B) previousB = frame.state.B;
    snapshots.push({ A: previousA, B: previousB });
  }

  function delta(current, previous) {
    return finite(current) && finite(previous) ? current - previous : 0;
  }

  function showChange(id, amount) {
    const node = $(id);
    clearTimeout(changeTimers.get(id));
    changeTimers.delete(id);
    node.hidden = true;

    if (!amount || !finite(amount)) {
      node.textContent = '';
      return;
    }

    node.className = 'change ' + (amount > 0 ? 'positive' : 'negative');
    node.textContent = (amount > 0 ? '+' : '−') + Math.abs(amount);
    node.hidden = false;

    if (!reducedMotion.matches) {
      node.style.animation = 'none';
      void node.offsetWidth;
      node.style.animation = '';
    }

    changeTimers.set(id, setTimeout(() => {
      node.hidden = true;
      changeTimers.delete(id);
    }, 1700));
  }

  function renderPlayer(side, state, previous, currentKnown) {
    const target = META[side].target;
    const hp = state?.hp;
    const wall = state?.wall;
    const hpRatio = finite(hp) ? clamp(hp / target, 0, 1) : null;
    const wallRatio = finite(wall) ? clamp(wall / 40, 0, 1) : null /* strop hradeb: MAX_WALL v engine.js */;

    const hpChange = currentKnown ? delta(hp, previous?.hp) : 0;
    const wallChange = currentKnown ? delta(wall, previous?.wall) : 0;

    $('hp' + side).textContent = showNumber(hp);
    $('wall' + side).textContent = showNumber(wall);
    $('health' + side).style.width = (hpRatio === null ? 0 : hpRatio * 100) + '%';

    showChange('hpChange' + side, hpChange);
    showChange('wallChange' + side, wallChange);

    const fort = $('fort' + side);
    const castle = $('castle' + side);
    const wallImage = $('wallImage' + side);

    fort.classList.toggle('unknown', !state);
    fort.classList.toggle('destroyed', finite(hp) && hp <= 0);
    fort.classList.remove('hit', 'repaired');

    castle.style.height = hpRatio === null
      ? '70%'
      : hp <= 0 ? '46%' : (38 + hpRatio * 62) + '%';

    castle.style.opacity = finite(hp) && hp <= 0 ? '.8' : '1';

    // Nižší hradba se zasune do země, místo aby se zploštila
    wallImage.style.setProperty('--sunk', wallRatio === null ? '45%' : (78 * (1 - wallRatio)) + '%');

    wallImage.style.opacity = finite(wall) && wall <= 0 ? '0' : '1';

    if (hpChange && !reducedMotion.matches) {
      void fort.offsetWidth;
      fort.classList.add(hpChange < 0 ? 'hit' : 'repaired');
    }

    for (const key of RESOURCES) {
      const resource = state?.res?.[key];
      const income = state?.mines?.[key];

      $('res' + side + key).textContent = showNumber(resource);
      $('mine' + side + key).textContent = finite(income)
        ? (income >= 0 ? '+' : '−') + Math.abs(income)
        : '—';

      showChange(
        'resChange' + side + key,
        currentKnown ? delta(resource, previous?.res?.[key]) : 0
      );
    }

    $('deck' + side).textContent = showNumber(state?.deck);
    $('discard' + side).textContent = showNumber(state?.discard);
    renderHand(side, state?.hand);
  }

  function resultText(frame) {
    if (frame.winner === 'DRAW') return 'Remíza';
    if (frame.winner === 'A' || frame.winner === 'B') {
      return playerName(frame.winner) + ' vítězí';
    }
    return 'Konec zápasu';
  }

  function actionText(frame, includeCard = true) {
    const card = frame.action === 'play' || frame.action === 'discard'
      ? cardInfo(frame, true).name : '';

    switch (frame.action) {
      case 'play': return includeCard ? 'hraje ' + card : 'hraje kartu';
      case 'discard': return includeCard ? 'zahazuje ' + card : 'zahazuje kartu';
      case 'end_turn': return 'ukončuje tah';
      case 'skip_turn': return 'vynechává tah';
      default: return 'provádí akci';
    }
  }

  function extraText(extra) {
    if (extra.event === 'decision') {
      return playerName(extra.side) + (extra.chosenName
        ? ' vybírá kartu ' + extra.chosenName + '.'
        : ' dokončuje výběr karty.');
    }

    const card = extra.cardName ? 'kartu ' + extra.cardName : 'kartu';
    const actor = playerName(extra.causedBy);

    if (extra.action === 'BURNED') return actor + ' spaluje soupeři ' + card + '.';
    if (extra.action === 'STOLEN') return actor + ' krade soupeři ' + card + '.';
    return actor + ' připravuje soupeře o ' + card + '.';
  }

  function turnText(frame, position) {
    if (frame.event === 'game_end') return 'Konec zápasu';
    return frame.turn !== null && frame.turn !== undefined
      ? 'Tah ' + frame.turn
      : 'Akce ' + (position + 1);
  }

  function frameText(frame, position) {
    if (frame.event === 'game_end') return resultText(frame);
    return turnText(frame, position) + '. '
      + playerName(frame.side) + ' ' + actionText(frame) + '.';
  }

  function renderScene(frame, state, animate) {
    const stage = $('focusStage');
    stage.replaceChildren();

    if (frame.event === 'game_end') {
      const result = document.createElement('section');
      result.className = 'scene-message';
      const hasWinner = frame.winner === 'A' || frame.winner === 'B';

      result.innerHTML = (hasWinner
        ? '<img class="trophy" src="/web/trophy_icon.webp" alt="">'
        : '')
        + '<p class="eyebrow">Konec zápasu</p>'
        + '<h2>' + esc(resultText(frame)) + '</h2>'
        + '<div class="rule"></div>'
        + '<div class="final-score">'
        + '<span class="side-A"><span class="sr-only">' + esc(META.A.name)
        + ' – hrad </span>' + esc(showNumber(state.A?.hp)) + '</span>'
        + '<img src="/web/castle_icon.webp" alt="Body hradů">'
        + '<span class="side-B"><span class="sr-only">' + esc(META.B.name)
        + ' – hrad </span>' + esc(showNumber(state.B?.hp)) + '</span>'
        + '</div>'
        + (last > 0
          ? '<button type="button" class="metal" id="replayAgain">'
            + ICONS.replay + 'Přehrát znovu</button>'
          : '');

      stage.appendChild(result);

      if ($('replayAgain')) {
        $('replayAgain').addEventListener('click', () => {
          pause();
          goTo(0);
          $('play').focus({ preventScroll: true });
          play();
        });
      }
      return;
    }

    if (frame.action === 'play' || frame.action === 'discard') {
      const card = cardInfo(frame, true);
      const label = document.createElement('div');
      label.className = 'action-line';
      label.innerHTML = '<b class="' + sideClass(frame.side) + '">'
        + esc(playerName(frame.side)) + '</b><span'
        + (frame.action === 'discard' ? ' class="discard-label"' : '')
        + '>' + esc(actionText(frame, false)) + '</span>';

      const holder = document.createElement('div');
      holder.className = 'card-host';
      holder.innerHTML = cardMarkup(card, { scene: true, animate });

      stage.append(label, holder);

      const inspect = $('inspectCard');
      inspect.addEventListener('click', () => openCard(inspect, card));

      const description = holder.querySelector('.card-description');
      if (description && description.scrollHeight <= description.clientHeight + 1) {
        description.removeAttribute('tabindex');
      }

      return;
    }

    const message = document.createElement('section');
    message.className = 'scene-message';
    const title = frame.action === 'end_turn'
      ? 'Konec tahu'
      : frame.action === 'skip_turn'
        ? 'Vynechaný tah'
        : 'Herní akce';

    message.innerHTML = '<p class="eyebrow">' + esc(turnText(frame, index)) + '</p>'
      + '<h2>' + esc(title) + '</h2><div class="rule"></div>'
      + '<p><b class="' + sideClass(frame.side) + '">'
      + esc(playerName(frame.side)) + '</b> ' + esc(actionText(frame)) + '.</p>';

    stage.appendChild(message);
  }

  // Průběh se vytváří jednou. Při posunu se mění pouze aktuální řádek.
  function buildLog() {
    const fragment = document.createDocumentFragment();
    let group = null;
    let groupKey = null;

    FRAMES.forEach((frame, position) => {
      const key = frame.event === 'game_end'
        ? 'end'
        : frame.turn === null ? 'action-' + position : 'turn-' + frame.turn;

      if (key !== groupKey) {
        groupKey = key;
        group = document.createElement('section');
        group.className = 'turn-group';

        const heading = document.createElement('h3');
        heading.textContent = turnText(frame, position);

        group.appendChild(heading);
        fragment.appendChild(group);
      }

      const row = document.createElement('button');
      row.type = 'button';
      row.className = 'log-row';
      row.dataset.index = String(position);

      if (frame.event === 'game_end') {
        row.innerHTML = '<span class="log-result">' + esc(resultText(frame)) + '</span>';
      } else {
        const cost = frame.action === 'play' && finite(frame.costPaid)
          ? '<span class="log-cost">za ' + esc(frame.costPaid)
            + resourceIcon(frame.costType || cardData(frame.id).costType) + '</span>'
          : '';

        row.innerHTML = '<span class="log-actor ' + sideClass(frame.side) + '">'
          + esc(playerName(frame.side)) + '</span>'
          + '<span class="log-action">' + esc(actionText(frame)) + '</span>'
          + cost;
      }

      for (const extra of frame.extra) {
        const note = document.createElement('span');
        note.className = 'log-extra';
        note.textContent = extraText(extra);
        row.appendChild(note);
      }

      row.addEventListener('click', () => {
        seek(position);
        if (narrow.matches) {
          setJournal(false);
          $('journalToggle').focus({ preventScroll: true });
          $('battlefield').scrollIntoView({
            block: 'start',
            behavior: reducedMotion.matches ? 'auto' : 'smooth'
          });
        }
      });

      logRows.push(row);
      group.appendChild(row);
    });

    log.appendChild(fragment);
  }

  function revealCurrentRow() {
    const row = logRows[index];
    if (!row || !log.clientHeight) return;

    const visible = log.getBoundingClientRect();
    const rect = row.getBoundingClientRect();
    const heading = row.previousElementSibling?.tagName === 'H3'
      ? row.previousElementSibling.getBoundingClientRect().height : 0;

    if (rect.top - heading < visible.top) {
      log.scrollTop -= visible.top - rect.top + heading + 5;
    } else if (rect.bottom > visible.bottom) {
      log.scrollTop += rect.bottom - visible.bottom + 7;
    }
  }

  function setJournal(open) {
    const journal = $('journal');
    journal.classList.toggle('open', open);
    $('journalToggle').setAttribute('aria-expanded', String(open));
    $('journalToggle').setAttribute('aria-label',
      open ? 'Skrýt průběh zápasu' : 'Zobrazit průběh zápasu');
    $('journalToggle').title = open ? 'Skrýt průběh zápasu' : 'Zobrazit průběh zápasu';

    if (open) {
      pause();
      requestAnimationFrame(() => {
        revealCurrentRow();
        if (narrow.matches && journal.classList.contains('open')) {
          $('journalClose').focus({ preventScroll: true });
          journal.scrollIntoView({
            block: 'center',
            behavior: reducedMotion.matches ? 'auto' : 'smooth'
          });
        }
      });
    }
  }

  $('journalToggle').addEventListener('click', () => {
    setJournal(!$('journal').classList.contains('open'));
  });

  $('journalClose').addEventListener('click', () => {
    setJournal(false);
    $('journalToggle').focus({ preventScroll: true });
  });

  narrow.addEventListener('change', () => {
    setJournal(false);
    requestAnimationFrame(revealCurrentRow);
  });

  // Graf používá skutečné zaznamenané body. Chybějící úseky se nespojují.
  const graphValues = FRAMES.map(frame => ({
    A: finite(frame.state?.A?.hp) ? frame.state.A.hp : null,
    B: finite(frame.state?.B?.hp) ? frame.state.B.hp : null
  }));

  let graphMin = 0;
  let graphMax = 1;

  for (const values of graphValues) {
    for (const side of SIDES) {
      if (finite(values[side])) {
        graphMin = Math.min(graphMin, values[side]);
        graphMax = Math.max(graphMax, values[side]);
      }
    }
  }

  const graphX = position => last > 0 ? position / last * 1000 : 0;
  const graphY = value => 94 - (value - graphMin) / (graphMax - graphMin) * 88;

  function buildGraph() {
    const svg = $('historyGraph');
    const ns = 'http://www.w3.org/2000/svg';

    for (const y of [6, 50, 94]) {
      const line = document.createElementNS(ns, 'line');
      line.setAttribute('x1', '0');
      line.setAttribute('x2', '1000');
      line.setAttribute('y1', String(y));
      line.setAttribute('y2', String(y));
      line.setAttribute('class', 'grid-line');
      line.setAttribute('vector-effect', 'non-scaling-stroke');
      svg.appendChild(line);
    }

    for (const side of SIDES) {
      let path = '';
      let connected = false;

      graphValues.forEach((values, position) => {
        const value = values[side];
        if (!finite(value)) {
          connected = false;
          return;
        }

        const x = graphX(position);
        const y = graphY(value);

        path += (connected ? 'L' : 'M') + x.toFixed(3) + ',' + y.toFixed(3);

        const isolated = !connected && !finite(graphValues[position + 1]?.[side]);
        if (isolated) {
          path += 'l0.01,0';
        }

        connected = true;
      });

      const line = document.createElementNS(ns, 'path');
      line.setAttribute('d', path);
      line.setAttribute('class', 'series series-' + side);
      svg.appendChild(line);
    }
  }

  function updateGraph(position) {
    const percentage = last > 0 ? position / last * 100 : 0;
    $('graphCursor').style.left = percentage + '%';

    for (const side of SIDES) {
      const point = $('point' + side);
      const value = graphValues[position]?.[side];
      point.hidden = !finite(value);
      if (finite(value)) {
        point.style.left = percentage + '%';
        point.style.top = graphY(value) + '%';
      }
    }

    slider.style.setProperty('--progress', percentage + '%');
  }

  function graphPosition(event) {
    const rect = graph.getBoundingClientRect();
    const fraction = rect.width ? (event.clientX - rect.left) / rect.width : 0;
    return Math.round(clamp(fraction, 0, 1) * Math.max(0, last));
  }

  graph.addEventListener('click', event => {
    if (last < 0) return;
    seek(graphPosition(event));
  });

  graph.addEventListener('pointermove', event => {
    if (last < 0 || event.pointerType === 'touch') return;

    const position = graphPosition(event);
    const frame = FRAMES[position];
    const values = graphValues[position];
    const tip = $('graphTip');

    tip.innerHTML = esc(turnText(frame, position))
      + ' · <span class="side-A">' + esc(showNumber(values.A)) + '</span>'
      + ' / <span class="side-B">' + esc(showNumber(values.B)) + '</span>';
    tip.hidden = false;

    const x = last > 0 ? position / last * graph.clientWidth : 0;
    tip.style.left = clamp(
      x - tip.offsetWidth / 2,
      0,
      Math.max(0, graph.clientWidth - tip.offsetWidth)
    ) + 'px';
  });

  graph.addEventListener('pointerleave', () => {
    $('graphTip').hidden = true;
  });

  // Číslo v adrese je pořadí snímku od jedničky.
  // Více akcí ve stejném tahu tak má vlastní jednoznačnou adresu.
  function positionFromHash() {
    const match = /^#t=(\d+)$/.exec(window.location.hash);
    if (!match) return 0;
    const position = Number(match[1]);
    return Number.isSafeInteger(position) ? clamp(position - 1, 0, Math.max(0, last)) : 0;
  }

  function rememberPosition() {
    if (index < 0) return;
    const hash = '#t=' + (index + 1);
    if (window.location.hash === hash) return;
    try {
      history.replaceState(history.state, '', hash);
    } catch {
      // Přehrávání funguje i v prostředí s omezeným přístupem k historii.
    }
  }

  window.addEventListener('hashchange', () => {
    if (last >= 0 && location.hash.startsWith('#t=')) seek(positionFromHash());
  });

  $('share').addEventListener('click', async () => {
    if (index < 0) return;
    const url = new URL(window.location.href);
    url.hash = 't=' + (index + 1);
    const status = $('shareState');

    clearTimeout(shareTimer);

    try {
      await navigator.clipboard.writeText(url.href);
      status.textContent = 'Odkaz na tah je zkopírovaný.';
      shareTimer = setTimeout(() => { status.textContent = ''; }, 2500);
    } catch {
      window.prompt('Zkopírujte odkaz na tah:', url.href);
    }
  });

  function updatePlayButton() {
    const button = $('play');
    const label = playing ? 'Pozastavit' : index === last && last > 0
      ? 'Přehrát znovu' : 'Přehrát';

    button.innerHTML = playing ? ICONS.pause
      : index === last && last > 0 ? ICONS.replay : ICONS.play;
    button.setAttribute('aria-label', label);
    button.title = label + ' [Mezerník]';
  }

  function pause() {
    playing = false;
    clearTimeout(timer);
    timer = null;
    updatePlayButton();
  }

  function schedule() {
    clearTimeout(timer);
    if (!playing || index >= last) {
      pause();
      return;
    }

    const speed = Number($('speed').value) || 1;
    timer = setTimeout(() => {
      if (!playing) return;
      goTo(index + 1);
      if (playing) schedule();
    }, 1800 / speed);
  }

  function play() {
    if (last < 1 || dialog.open) return;
    if (index >= last) goTo(0);
    playing = true;
    updatePlayButton();
    schedule();
  }

  function togglePlay() {
    if (playing) pause();
    else play();
  }

  function seek(position) {
    pause();
    goTo(position);
  }

  function goTo(position) {
    if (last < 0 || !Number.isFinite(position)) return;

    const next = clamp(Math.round(position), 0, last);

    if (next === index) {
      rememberPosition();
      return;
    }

    hidePreview();

    const oldIndex = index;
    index = next;

    const frame = FRAMES[index];
    const state = snapshots[index];
    const previous = index > 0 ? snapshots[index - 1] : null;

    if (oldIndex >= 0) logRows[oldIndex]?.removeAttribute('aria-current');
    logRows[index]?.setAttribute('aria-current', 'step');

    slider.value = String(index);
    slider.setAttribute('aria-valuetext',
      frameText(frame, index) + ' Snímek ' + (index + 1) + ' z ' + FRAMES.length + '.');

    $('positionCount').textContent = (index + 1) + ' / ' + FRAMES.length;
    $('turnLabel').textContent = turnText(frame, index);
    $('first').disabled = $('previous').disabled = index === 0;
    $('next').disabled = $('last').disabled = index === last;

    for (const side of SIDES) {
      renderPlayer(side, state[side], previous?.[side], Boolean(frame.state?.[side]));
    }

    const hasMissing = !frame.state?.A || !frame.state?.B;
    const hasPrevious = (!frame.state?.A && state.A) || (!frame.state?.B && state.B);
    const note = $('stateNote');

    note.hidden = !hasMissing;
    note.textContent = hasMissing
      ? hasPrevious
        ? 'Chybějící údaje ukazují poslední známý stav.'
        : 'Stav není v záznamu úplný.'
      : '';

    $('battlefield').classList.toggle('has-note', hasMissing);

    renderScene(frame, state, oldIndex >= 0 && !reducedMotion.matches);
    updateGraph(index);
    revealCurrentRow();
    rememberPosition();

    if (index === last) pause();
    else updatePlayButton();

    if (!playing || index === last) {
      const extras = frame.extra.map(extraText).join(' ');
      $('announcement').textContent = frameText(frame, index)
        + (extras ? ' ' + extras : '')
        + ' Hrad ' + playerName('A') + ' ' + showNumber(state.A?.hp)
        + ', hrad ' + playerName('B') + ' ' + showNumber(state.B?.hp) + '.';
    }
  }

  $('first').addEventListener('click', () => seek(0));
  $('previous').addEventListener('click', () => seek(index - 1));
  $('play').addEventListener('click', togglePlay);
  $('next').addEventListener('click', () => seek(index + 1));
  $('last').addEventListener('click', () => seek(last));

  slider.addEventListener('input', () => seek(Number(slider.value)));
  $('speed').addEventListener('change', () => {
    if (playing) schedule();
  });

  document.addEventListener('keydown', event => {
    if (event.defaultPrevented || event.altKey || event.ctrlKey || event.metaKey) return;

    if (event.key === 'Escape') {
      if (dialog.open) return;
      hidePreview();

      if (narrow.matches && $('journal').classList.contains('open')) {
        setJournal(false);
        $('journalToggle').focus({ preventScroll: true });
      }
      return;
    }

    if (dialog.open || last < 0) return;

    const target = event.target;
    if (target instanceof HTMLElement && (
      target.isContentEditable
      || target.matches('input,select,textarea,.card-description,#timelineLog')
    )) return;

    if (event.key === ' ') {
      if (target instanceof HTMLElement && target.closest('button,a,summary')) return;
      event.preventDefault();
      if (!event.repeat) togglePlay();
      return;
    }

    if (event.key === 'ArrowLeft') {
      event.preventDefault();
      seek(index - 1);
    } else if (event.key === 'ArrowRight') {
      event.preventDefault();
      seek(index + 1);
    } else if (event.key === 'Home') {
      event.preventDefault();
      seek(0);
    } else if (event.key === 'End') {
      event.preventDefault();
      seek(last);
    }
  });

  document.addEventListener('visibilitychange', () => {
    if (document.hidden && playing) pause();
  });

  window.addEventListener('pagehide', pause);

  slider.max = String(Math.max(0, last));
  $('journalCount').textContent = String(FRAMES.filter(frame => frame.event === 'action').length)
    + ' akcí';

  if (last < 0) {
    $('focusStage').innerHTML = '<section class="scene-message">'
      + '<h2>Záznam neobsahuje žádné tahy</h2>'
      + '<p>Průběh zápasu není k dispozici.</p></section>';
    log.innerHTML = '<p class="log-empty">Žádné zaznamenané akce.</p>';
    $('turnLabel').textContent = 'Bez tahů';
    $('positionCount').textContent = '0 / 0';
    $('share').disabled = true;
    graph.style.cursor = 'default';

    for (const id of ['first', 'previous', 'play', 'next', 'last', 'progress', 'speed']) {
      $(id).disabled = true;
    }

    for (const side of SIDES) renderPlayer(side, null, null, false);
  } else {
    buildLog();
    buildGraph();

    $('play').disabled = last === 0;
    $('speed').disabled = last === 0;
    slider.disabled = last === 0;

    goTo(positionFromHash());
    requestAnimationFrame(revealCurrentRow);

    if (document.fonts?.ready) {
      document.fonts.ready.then(() => {
        revealCurrentRow();
        const description = $('focusStage').querySelector('.card-description');
        if (description && description.scrollHeight > description.clientHeight + 1) {
          description.tabIndex = 0;
        }
      });
    }
  }
}

// ── Výsledná stránka ─────────────────────────────────────────────────────────

function buildViewerHtml(gameId, events, { admin = false, decks = null, codes = null } = {}) {
  const isAdmin = admin === true;
  const { meta, frames, cards } = prepareViewer(events);

  const hasTools = isAdmin && Boolean(decks?.A || decks?.B);
  const backHref = isAdmin ? '/replays' : '/';
  const backLabel = isAdmin ? 'Záznamy her' : 'Úvod';

  const duration = meta.durationSec !== null && meta.durationSec >= 0
    ? `<span>${viewerIcon('clock')}<span class="sr-only">Délka zápasu </span>${esc(
      meta.durationSec === 0 ? '0:00' : fmtDur(meta.durationSec)
    )}</span>`
    : '';

  const payload = {
    meta,
    frames,
    cards,
    icons: {
      play: viewerIcon('play'),
      pause: viewerIcon('pause'),
      replay: viewerIcon('replay')
    }
  };

  return `<!DOCTYPE html>
<html lang="cs">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover">
  <meta name="theme-color" content="#0b0a0c">
  <title>Darkmage – ${esc(meta.A.name)} proti ${esc(meta.B.name)}</title>
  <link rel="icon" href="/web/trophy_icon.webp">
  <link rel="preload" href="/web/cinzel.ttf" as="font" type="font/ttf" crossorigin>
  <link rel="preload" href="/web/${esc(meta.background)}.webp" as="image">
  <style>${BASE}${VIEWER_CSS}</style>
</head>
<body>
  <a class="skip" href="#playback">Přejít na ovládání záznamu</a>

  <header class="topbar">
    <a class="back" href="${backHref}" aria-label="${backLabel}" title="${backLabel}">
      ${viewerIcon('back')}<span class="wide-text">${backLabel}</span>
    </a>
    <div class="record-title">
      <h1>Záznam zápasu</h1>
      <div class="record-meta">
        <span>${esc(meta.mode)}</span>
        ${duration}
      </div>
    </div>
    <button class="share" type="button" id="share"
      aria-label="Zkopírovat odkaz na tah" title="Zkopírovat odkaz na tah">
      ${viewerIcon('link')}<span class="wide-text">Zkopírovat odkaz na tah</span>
    </button>
  </header>

  <div class="share-state" id="shareState" role="status" aria-live="polite"></div>

  <main class="match" id="match">
    <section class="battlefield${hasTools ? ' has-tools' : ''}" id="battlefield"
      aria-label="Bojiště">
      ${viewerImage('background', meta.background, 'landscape')}

      ${viewerFort('A', meta.A)}
      ${viewerFort('B', meta.B)}
      <div class="ground" aria-hidden="true"></div>

      ${viewerPlayer('A', meta.A, isAdmin, decks, codes)}
      ${viewerPlayer('B', meta.B, isAdmin, decks, codes)}

      <div class="focus-stage" id="focusStage" aria-label="Aktuální akce"></div>
      <p class="state-note" id="stateNote" hidden></p>

      <noscript>
        <div class="empty-view">
          <p>Pro přehrávání záznamu je potřeba povolit JavaScript.</p>
        </div>
      </noscript>
    </section>

    <div class="tabletop">
      ${viewerHand('A', meta.A)}

      <aside class="journal" id="journal" aria-labelledby="journalTitle">
        <div class="journal-title">
          <h2 id="journalTitle">Průběh zápasu</h2>
          <span id="journalCount"></span>
          <button type="button" class="journal-close" id="journalClose"
            aria-label="Skrýt průběh zápasu" title="Skrýt průběh zápasu">
            ${viewerIcon('close')}
          </button>
        </div>
        <div class="timeline-log" id="timelineLog" tabindex="0"
          aria-label="Seznam tahů a akcí"></div>
      </aside>

      ${viewerHand('B', meta.B)}
    </div>
  </main>

  <footer class="playback" id="playback" tabindex="-1" aria-label="Ovládání záznamu">
    <div class="controls">
      <div class="transport-group" role="group" aria-label="Přehrávání">
        ${viewerControl('first', 'first', 'Začátek', 'Home')}
        ${viewerControl('previous', 'previous', 'Předchozí akce', 'šipka vlevo')}
        ${viewerControl('play', 'play', 'Přehrát', 'Mezerník', true)}
        ${viewerControl('next', 'next', 'Další akce', 'šipka vpravo')}
        ${viewerControl('last', 'last', 'Konec', 'End')}
      </div>

      <div class="scrubber">
        <div class="chart-header">
          <strong id="turnLabel">Tah</strong>
          <div class="legend" aria-label="Body hradů">
            <span class="side-A"><b title="${esc(meta.A.name)}">${esc(meta.A.name)}</b></span>
            <span class="side-B"><b title="${esc(meta.B.name)}">${esc(meta.B.name)}</b></span>
          </div>
          <span class="position-count" id="positionCount">—</span>
        </div>

        <div class="graph" id="graph" aria-hidden="true">
          <svg id="historyGraph" viewBox="0 0 1000 100" preserveAspectRatio="none"
            focusable="false"></svg>
          <div class="cursor-line" id="graphCursor"></div>
          <span class="graph-point side-A" id="pointA" hidden></span>
          <span class="graph-point side-B" id="pointB" hidden></span>
          <span class="graph-tip" id="graphTip" hidden></span>
        </div>

        <label class="sr-only" for="progress">Pozice v záznamu zápasu</label>
        <input class="range" id="progress" type="range"
          min="0" max="${Math.max(0, frames.length - 1)}" step="1" value="0"
          aria-describedby="rangeHelp">
        <span id="rangeHelp" class="sr-only">
          Šipkami přejdete na sousední akci. Home přejde na začátek a End na konec.
          Graf nad posuvníkem ukazuje vývoj bodů obou hradů.
        </span>
      </div>

      <div class="speed-box">
        <label class="speed-label">
          <span>Rychlost</span>
          <select id="speed" aria-label="Rychlost přehrávání">
            <option value="0.5">0,5×</option>
            <option value="1" selected>1×</option>
            <option value="1.5">1,5×</option>
            <option value="2">2×</option>
            <option value="3">3×</option>
          </select>
        </label>

        <button type="button" class="journal-toggle" id="journalToggle"
          aria-expanded="false" aria-controls="journal"
          aria-label="Zobrazit průběh zápasu" title="Zobrazit průběh zápasu">
          ${viewerIcon('history')}
        </button>
      </div>
    </div>
  </footer>

  <div class="preview" id="preview" aria-hidden="true" hidden></div>

  <dialog class="card-dialog" id="cardDialog" aria-labelledby="dialogCardName">
    <div class="dialog-toolbar">
      <button type="button" id="closeCard" class="dialog-close" autofocus>
        Zavřít ${viewerIcon('close')}
      </button>
    </div>
    <div id="dialogContent"></div>
  </dialog>

  <div class="sr-only" id="announcement" role="status" aria-live="polite"
    aria-atomic="true"></div>

  <script type="application/json" id="replayData">${safeJson(payload)}</script>
  ${isAdmin ? COPY_JS : ''}
  <script>(${viewerClient.toString()})();</script>
</body>
</html>`;
}

// ── Veřejné záznamy ──────────────────────────────────────────────────────────

/** Dohraná hra = záznam obsahuje game_end. Rozehranou hru veřejně neukazujeme (obě ruce). */
function isFinished(events) {
  return Array.isArray(events) && events.some(e => e && e.event === 'game_end');
}

/**
 * Záznam pro veřejné zobrazení: bez balíčků a bez ID zařízení hráčů.
 * ID zařízení je zatím jediná identita hráče – kdo ho zná, může hrát
 * pod jeho hodnocením nebo převzít jeho hru.
 */
function publicReplay(events) {
  const strip = pl => {
    if (!pl || typeof pl !== 'object') return pl;
    const { deviceId, deck, ...rest } = pl;
    return rest;
  };
  return events.map(e => {
    if (!e || typeof e !== 'object') return e;
    const out = { ...e };
    delete out.deviceId;
    if (out.playerA) out.playerA = strip(out.playerA);
    if (out.playerB) out.playerB = strip(out.playerB);
    return out;
  });
}

module.exports = {
  parseReplay,
  listReplays,
  replayTable,
  buildListHtml,
  buildViewerHtml,
  isFinished,
  publicReplay,
  deckCode,
  deckCards,
  deckButton,
  fmtDur,
  COPY_JS
};
