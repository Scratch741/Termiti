'use strict';

const { esc, page, slab, ranking } = require('./Web');
const CARD_DATA = require('./card_data.json');

const RESOURCES = Object.freeze({
  MAGIC:  { name: 'Magie', icon: 'magie_icon' },
  ATTACK: { name: 'Útok',  icon: 'utok_icon' },
  STONES: { name: 'Kámen', icon: 'kamen_icon2' },
  CHAOS:  { name: 'Chaos', icon: 'chaos_icon' }
});

const RARITIES = Object.freeze({
  COMMON:    { name: 'Běžná',      css: 'common' },
  RARE:      { name: 'Vzácná',     css: 'rare' },
  EPIC:      { name: 'Epická',     css: 'epic' },
  LEGENDARY: { name: 'Legendární', css: 'legendary' }
});

const has = (obj, key) =>
  Object.prototype.hasOwnProperty.call(obj, key);

const collator = new Intl.Collator('cs', {
  sensitivity: 'base',
  numeric: true
});

/**
 * Karty připravíme jednou při načtení modulu.
 * Zachováváme původní identifikátory včetně počátečních nul a písmen.
 */
const CARDS = Object.entries(CARD_DATA)
  .filter(([, card]) => !card.hidden)   // karty bossů by prozradily kampaň
  .map(([id, card]) => ({
    id,
    name: String(card.name ?? ''),
    art: String(card.art ?? ''),
    cost: card.cost ?? '–',
    costType: String(card.costType ?? ''),
    rarity: String(card.rarity ?? ''),
    description: String(card.desc ?? '')
  }))
  .sort((a, b) =>
    collator.compare(a.name, b.name) ||
    collator.compare(a.id, b.id)
  );

/**
 * Bezpečné HTML ID nezávislé na obsahu klíče v JSON.
 * Běžné identifikátory mají čitelný tvar, např. card-003.
 */
function cardAnchor(id) {
  const value = String(id);

  if (/^[A-Za-z0-9_-]+$/.test(value) && !value.startsWith('hex-')) {
    return `card-${value}`;
  }

  return `card-hex-${Buffer.from(value, 'utf8').toString('hex')}`;
}

function artUrl(card) {
  return /^art_\w+$/.test(card.art)
    ? `/web/${card.art}.webp`
    : '/web/card_icon.webp';
}

function resourceOf(type) {
  return has(RESOURCES, type)
    ? RESOURCES[type]
    : { name: type || 'Neznámá surovina', icon: 'card_icon' };
}

function rarityOf(type) {
  return has(RARITIES, type)
    ? RARITIES[type]
    : { name: type || 'Neuvedená', css: 'unknown' };
}

/**
 * Formátování povoluje pouze **tučný text** a zalomení řádků.
 * Nejprve escapujeme veškerý obsah z dat.
 */
function formatDescription(value) {
  return esc(value)
    .replace(/\r\n?/g, '\n')
    .replace(/\*\*([^*\n]+?)\*\*/g, '<strong>$1</strong>')
    .replace(/\n| \| /g, '<br>');
}

function cardWord(count) {
  return count === 1 ? 'karta' : count >= 2 && count <= 4 ? 'karty' : 'karet';
}

function playerWord(count) {
  return count === 1 ? 'hráč' : count >= 2 && count <= 4 ? 'hráči' : 'hráčů';
}

function renderCost(card, compact = false) {
  const resource = resourceOf(card.costType);

  return `<span class="cost">
    <span class="sr-only">Cena </span>
    <img src="/web/${esc(resource.icon)}.webp"
         width="26" height="26" alt="" loading="lazy" decoding="async">
    <strong>${esc(card.cost)}</strong>
    <span class="${compact ? 'sr-only' : 'resource-name'}">${esc(resource.name)}</span>
  </span>`;
}

function renderMaterials() {
  const items = Object.values(RESOURCES).map(resource =>
    `<li>
      <img src="/web/${esc(resource.icon)}.webp"
           width="30" height="30" alt="" loading="lazy" decoding="async">
      ${esc(resource.name)}
    </li>`
  ).join('');

  return `<ul class="materials" aria-label="Čtyři suroviny">${items}</ul>`;
}

/**
 * Vějíř používá skutečné karty z dat.
 * Při změně dat doplníme chybějící místa jinými existujícími kartami.
 */
function featuredCards() {
  const preferred = ['003', '201', '089'];
  const selected = [];

  for (const id of preferred) {
    const card = CARDS.find(item => item.id === id);
    if (card) selected.push(card);
  }

  for (const card of CARDS) {
    if (selected.length >= 3) break;
    if (!selected.includes(card)) selected.push(card);
  }

  return selected;
}

function renderSample(card) {
  const resource = resourceOf(card.costType);
  const label = `${card.name}, cena ${card.cost}, ${resource.name}. Zobrazit v katalogu`;

  return `<a class="sample"
             href="/cards#${esc(cardAnchor(card.id))}"
             aria-label="${esc(label)}">
    <span class="sample-inner">
      <img class="sample-art"
           src="${esc(artUrl(card))}"
           alt=""
           loading="lazy"
           decoding="async">
      <span class="sample-name">${esc(card.name)}</span>
      ${renderCost(card, true)}
    </span>
  </a>`;
}

function renderFooter() {
  return `<footer class="public-footer">
    <div class="rule" aria-hidden="true"></div>
    <p>Darkmage · Karetní hra pro Android</p>
  </footer>`;
}

/**
 * Veřejná hlavní stránka.
 *
 * season      číslo nebo označení aktuální sezóny
 * online      počet unikátních hráčů online
 * normal      řádky žebříčku Constructed
 * superRandom řádky žebříčku Super náhodného
 * avatarOf    funkce vracející název avataru
 * admin       zobrazit navigaci správce
 * extra       důvěryhodné HTML správce sestavené serverem
 */
function buildHome({
  season,
  online,
  normal,
  superRandom,
  avatarOf,
  admin = false,
  extra = ''
}) {
  const count = Number(online);
  const onlineCount = Number.isSafeInteger(count) && count >= 0 ? count : 0;
  const samples = featuredCards();

  const intro = `<section class="intro" aria-labelledby="intro-title">
    <div class="intro-copy">
      <p class="eyebrow">Karetní hra pro Android</p>

      <h1 id="intro-title">Dva hrady.<br>Dvě cesty k&nbsp;vítězství.</h1>

      <p>
        Proti sobě stojí dva hrady, každý za vlastní hradbou.
        <strong>Znič soupeřův hrad</strong> nebo dostav ten svůj.
        V režimu Constructed vyhraješ při výšce <strong>100</strong>,
        v Super náhodném stačí <strong>70</strong>.
      </p>

      <p>
        V Constructed si sestavíš vlastní balíček.
        Můžeš také projít příběhovou kampaň, zkusit Roguelike
        nebo si zahrát online proti ostatním hráčům.
      </p>

      <div class="actions">
        <a class="metal-link" href="/cards">
          Prohlédnout ${esc(CARDS.length)} ${esc(cardWord(CARDS.length))}
        </a>
        <a class="plain-link" href="#leaderboard">Žebříček sezóny</a>
      </div>

      <p class="availability">Hra zatím není veřejně vydaná.</p>
    </div>

    <div class="showcase">
      ${samples.length ? `
        <h2>Ukázka karet</h2>
        <div class="hand">${samples.map(renderSample).join('')}</div>
      ` : ''}
      ${renderMaterials()}
    </div>
  </section>`;

  const boards = `<section id="leaderboard" aria-labelledby="season-title">
    <div class="section-heading">
      <h2 id="season-title">Žebříček sezóny ${esc(season)}</h2>
    </div>

    <div class="season-info">
      <span class="${onlineCount ? 'on' : 'muted'}">
        Právě online
        <strong>${esc(onlineCount)} ${esc(playerWord(onlineCount))}</strong>
      </span>
      <a href="/season">Přehled sezón</a>
    </div>

    <div class="leaderboards">
      ${ranking('Constructed', normal, avatarOf)}
      ${ranking('Super náhodný', superRandom, avatarOf)}
    </div>
  </section>`;

  return page({
    title: 'Karetní hra pro Android a žebříček hráčů',
    here: '/',
    admin,
    body: `${intro}
      ${boards}
      ${admin && extra ? extra : ''}
      ${renderFooter()}`
  });
}

/**
 * Jeden záznam katalogu. Veškerý obsah je dostupný i bez JavaScriptu.
 */
function renderCard(card) {
  const rarity = rarityOf(card.rarity);
  const anchor = cardAnchor(card.id);
  const description = card.description.trim();

  const text = description
    ? `<p class="card-description">${formatDescription(description)}</p>`
    : '<p class="card-description missing">Popis zatím není k dispozici.</p>';

  return `<li class="card-entry"
              id="${esc(anchor)}"
              data-name="${esc(card.name)}"
              data-resource="${esc(card.costType)}"
              data-rarity="${esc(card.rarity)}">
    <article class="game-card" aria-labelledby="${esc(anchor)}-name">
      <div class="card-picture">
        <img src="${esc(artUrl(card))}"
             alt=""
             loading="lazy"
             decoding="async">
      </div>
      <div class="card-info">
        <h2 id="${esc(anchor)}-name">${esc(card.name)}</h2>
        <div class="card-meta">
          ${renderCost(card)}
          <span class="rarity rarity-${esc(rarity.css)}">
            <span class="sr-only">Vzácnost </span>${esc(rarity.name)}
          </span>
        </div>
        ${text}
      </div>
    </article>
  </li>`;
}

function renderOptions(values) {
  return Object.entries(values).map(([key, value]) =>
    `<option value="${esc(key)}">${esc(value.name)}</option>`
  ).join('');
}

function renderFilters() {
  const form = `<form id="card-filters" class="filters" role="search"
                      aria-label="Hledání a filtrování karet">
    <label class="search-field" for="card-name">
      Název karty
      <input id="card-name"
             name="q"
             type="search"
             placeholder="Například Ohnivá koule"
             autocomplete="off"
             spellcheck="false"
             aria-controls="card-list">
    </label>

    <label for="resource">
      Surovina
      <select id="resource" name="resource" aria-controls="card-list">
        <option value="">Všechny suroviny</option>
        ${renderOptions(RESOURCES)}
      </select>
    </label>

    <label for="rarity">
      Vzácnost
      <select id="rarity" name="rarity" aria-controls="card-list">
        <option value="">Všechny vzácnosti</option>
        ${renderOptions(RARITIES)}
      </select>
    </label>

    <button type="reset">Zrušit filtry</button>
  </form>`;

  // Ovládání odkryje až úspěšně spuštěný skript.
  return `<div id="catalog-controls" class="catalog-tools" hidden>
    ${slab('', form)}
  </div>`;
}

/**
 * Malý klientský skript bez knihoven.
 * Nemění HTML karet, filtruje již vykreslený seznam.
 * Uživatelský vstup nikdy nevkládá do innerHTML.
 */
const FILTER_SCRIPT = `
<script>
(function () {
  'use strict';

  var form = document.getElementById('card-filters');
  var search = document.getElementById('card-name');
  var resource = document.getElementById('resource');
  var rarity = document.getElementById('rarity');
  var count = document.getElementById('card-count');
  var empty = document.getElementById('no-match');
  var controls = document.getElementById('catalog-controls');

  if (!form || !search || !resource || !rarity || !count || !empty || !controls) {
    return;
  }

  function normalize(value) {
    return value.toLocaleLowerCase('cs')
      .normalize('NFD')
      .replace(/[\\u0300-\\u036f]/g, '')
      .trim();
  }

  var cards = Array.from(document.querySelectorAll('#card-list > li'))
    .map(function (element) {
      return {
        element: element,
        name: normalize(element.dataset.name || ''),
        resource: element.dataset.resource,
        rarity: element.dataset.rarity
      };
    });

  function applyFilters() {
    var query = normalize(search.value);
    var material = resource.value;
    var quality = rarity.value;
    var visible = 0;

    cards.forEach(function (card) {
      var match = (!query || card.name.includes(query)) &&
        (!material || card.resource === material) &&
        (!quality || card.rarity === quality);

      card.element.hidden = !match;
      if (match) visible++;
    });

    count.textContent = visible + ' z ' + cards.length;
    empty.hidden = visible !== 0;
  }

  form.addEventListener('submit', function (event) {
    event.preventDefault();
    applyFilters();
  });

  search.addEventListener('input', applyFilters);
  resource.addEventListener('change', applyFilters);
  rarity.addEventListener('change', applyFilters);

  form.addEventListener('reset', function () {
    requestAnimationFrame(function () {
      applyFilters();
      search.focus();
    });
  });

  window.addEventListener('pageshow', applyFilters);

  controls.hidden = false;
  applyFilters();

  // Po odkrytí filtrů zachováme správnou pozici odkazu z úvodní stránky.
  if (location.hash.indexOf('#card-') === 0) {
    var target = document.getElementById(location.hash.slice(1));

    if (target && !target.hidden) {
      requestAnimationFrame(function () {
        target.scrollIntoView({ block: 'center', behavior: 'instant' });
      });
    }
  }
})();
</script>`;

/**
 * Statické HTML katalogu sestavíme jednou.
 * Navigace a přístup správce se řeší pro každý požadavek zvlášť.
 */
const CATALOG_HTML = CARDS.map(renderCard).join('').replace(/\s*\n\s*/g, '\n');

function buildCards({ admin = false } = {}) {
  const total = CARDS.length;

  return page({
    title: 'Katalog karet',
    here: '/cards',
    admin,
    body: `
      <div class="catalog-head">
        <h1 id="catalog">Katalog karet</h1>
        <p>${esc(total)} ${esc(cardWord(total))} ze světa Darkmage</p>
      </div>

      ${renderFilters()}

      <noscript>
        <p class="status">
          Karty jsou seřazené podle názvu.
          Pro hledání můžeš použít vyhledávání v prohlížeči.
        </p>
      </noscript>

      <div class="catalog-result">
        <p role="status" aria-live="polite" aria-atomic="true">
          Zobrazeno <strong id="card-count">${esc(total)} z ${esc(total)}</strong>
        </p>
        <a href="/#leaderboard">Žebříček hráčů</a>
      </div>

      <p id="no-match" class="no-results"${total ? ' hidden' : ''}>
        Žádná karta neodpovídá výběru.
        Zkus jiný název nebo zruš některý z filtrů.
      </p>

      <ul class="card-grid" id="card-list" aria-label="Karty Darkmage">
        ${CATALOG_HTML}
      </ul>

      <p class="back-top"><a href="#catalog">Zpět na začátek katalogu</a></p>

      ${renderFooter()}
      ${FILTER_SCRIPT}
    `
  });
}

module.exports = { buildHome, buildCards };
