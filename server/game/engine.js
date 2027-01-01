'use strict';
/**
 * Herní engine – portováno z GameLogic.kt + PlayerState.kt + GameState.kt
 * Veškerá logika je čistá (bez side-effectů na síťovou vrstvu).
 */
const { ALL_CARDS, CARD_MAP, makeInstance, shuffle } = require('./cards');

const MAX_RESOURCE = 999;
const MAX_MINES    = 99;
// Strop hradu – nad každým cílem výhry (constructed 100 + 5 z pasivních schopností),
// jinak by se stavbou nedalo vyhrát. Stejně jako MAX_CASTLE v PlayerState.kt.
const MAX_CASTLE   = 150;
/** Výchozí strop hradeb (náhodné módy). Constructed má nižší – viz GameSession.startGame. */
const MAX_WALL     = 40;

// ── PlayerState ───────────────────────────────────────────────────────────────

function createPlayerState(deckCards, startCastle = 30, maxWall = MAX_WALL) {
  return {
    castleHP: startCastle,
    wallHP:   Math.min(15, maxWall),
    /** Hodnoty na začátku hry i s pasivními schopnostmi (Poslední svého rodu). */
    startCastle, startWall: Math.min(15, maxWall),
    /** Strop hradeb – 40 ve všech módech (MAX_WALL). */
    maxWall,
    resources: { MAGIC: 0, ATTACK: 0, STONES: 0, CHAOS: 0 },
    mines:     { MAGIC: 1, ATTACK: 1, STONES: 1 },
    /** Odložené suroviny – aplikují se po N kolech. */
    pendingResources: [],
    deck:  [...deckCards],
    hand:  [],
    discardPile: [],
    lastPlayedType: null,
    /** Maximální velikost ruky – výchozí 7, extra_hand_card → 8. */
    maxHandSize: 7,
    /** Aktivní DrawPerCardPlayed filtry ('' = libovolný typ, 'Magie' = jen Magie); sčítají se
     *  (Inspirace + Archmág = 2 líznutí za kartu Magie). Resetuje se při přechodu na nový tah. */
    drawCardOnPlay: [],
    /** Seznam aktivních GainResourcePerCardPlayed efektů pro toto kolo. */
    gainResourcePerCardPlayed: [],
    /** Seznam aktivních GainCastlePerCardPlayed efektů pro toto kolo. */
    gainCastlePerCardPlayed: [],
    /** true = příští karta se chová jako combo (neukončí tah). Spotřebuje se po zahraní příští karty. */
    nextCardIsCombo: false,
    /** Trvající efekty (aury): [{ kind:'WARD', turnsLeft }], max MAX_AURAS. */
    auras: [],
    fatigueOn: true,
    fatigue: 0
  };
}

/**
 * Odvodí kategoriový typ karty (odpovídá Card.type v Kotlinu).
 * Karty s efektem AddMine → "Důl"; jinak dle costType.
 */
// Typ, který karta ukazuje v aplikaci (CardPresentation.kt), kde se liší od pravidla níž.
// Bez toho počítaly typové efekty online jinak než offline (Inspirace, Cihla na cihlu,
// Stavitel, Chaotický mudrc, Stavební posila…).
const CARD_TYPE_OVERRIDES = {
  C07: 'Stavba', C08: 'Stavba', C11: 'Stavba',   // chaosové stavby
  C35: 'Důl',                                    // Chaotická přeměna (mění důl)
  C28: 'Chaos', C31: 'Chaos', C41: 'Chaos', C42: 'Chaos',  // placené magií, ale chaosové
  '141': 'Magie',                                // Probuzení kolosu
};

function deriveCardType(card) {
  const base = card.baseId || card.id;
  if (CARD_TYPE_OVERRIDES[base]) return CARD_TYPE_OVERRIDES[base];
  const hasMine = card.effects && card.effects.some(e => e.type === 'AddMine');
  if (hasMine) return 'Důl';
  switch (card.costType) {
    case 'ATTACK': return 'Útok';
    case 'STONES': return 'Stavba';
    case 'MAGIC':  return 'Magie';
    case 'CHAOS':  return 'Chaos';
    default:       return card.costType;
  }
}

/**
 * Volá se na začátku každého tahu hráče:
 * 1. Aplikuje odložené suroviny, které dozrály (turnsLeft → 0).
 * 2. Generuje produkci dolů (přeskočí zablokované a sníží čítač).
 */
const MAX_AURAS = 3;   // zvlášť aury a zvlášť kletby (CURSE_AURAS): každých nejvýš 3
/** Neprůrazná magie: hrad ani hradby teď nemohou klesnout. */
function isWarded(state) { return (state.auras || []).some(a => a.kind === 'WARD' && a.turnsLeft > 0); }
/**
 * Přidá auru/kletbu. Aury a kletby na hráči mají každé svých MAX_AURAS míst: stejný druh jen obnoví kola
 * (a hodnotu), nový druh se při plných místech nevejde a propadne (vrací false). Klient PlayerState.addAura.
 */
function addAura(state, kind, turns, amount = 0) {
  state.auras = state.auras || [];
  const a = state.auras.find(x => x.kind === kind);
  if (a) { a.turnsLeft = Math.max(a.turnsLeft, turns); a.amount = Math.max(a.amount || 0, amount); return true; }
  const curse = CURSE_AURAS.has(kind);
  if (state.auras.filter(x => CURSE_AURAS.has(x.kind) === curse).length >= MAX_AURAS) return false;
  state.auras.push({ kind, turnsLeft: turns, amount });
  return true;
}
/** Aury, které jde ukrást (kletby ne, dosluhující také ne). Klient stealableAuras. */
function stealableAuras(p) { return (p.auras || []).filter(a => !CURSE_AURAS.has(a.kind) && a.turnsLeft > 0); }
/**
 * Sešle kletbu [kind] na [opponent] za hráče [self]. Temný kodex (aura CODEX, ∞) přidá kola.
 * Sílu Prokleté koruny řeší až tik (cursePower) – platí i pro kletby seslané dřív. Klient castCurse.
 */
function castCurse(self, opponent, kind, turns, amount = 0) {
  const extra = (self.auras || []).filter(a => a.turnsLeft > 0 && a.kind === 'CODEX').reduce((n, a) => n + (a.amount || 0), 0);
  return addAura(opponent, kind, turns + extra, amount);
}
/** Prokletá koruna (CROWN, ∞) u toho, kdo kletbu seslal (caster): kletba tikne 2× silněji (kletby na doly sílu nemají). Klient cursePower. */
function cursePower(a, caster) {
  return (CURSE_AURAS.has(a.kind) && (a.amount || 0) > 0 && ((caster && caster.auras) || []).some(x => x.kind === 'CROWN' && x.turnsLeft > 0))
    ? { ...a, amount: a.amount * 2 } : a;
}
/** Karty, které sesílají kletbu – pro Temný kodex / Prokletou korunu (bez nich samých). Klient curseCardPool. */
const CURSE_CARD_EXCLUDE = new Set(['185', '186']);
function curseCardPool() {
  return ALL_CARDS.filter(c => !c.isPlaceholder && !CURSE_CARD_EXCLUDE.has(c.id) &&
    c.effects.some(e => (e.type === 'AddAura' && e.onOpponent && CURSE_AURAS.has(e.kind))));
}
/** Zrcadlo / Klon, který neměl co kopírovat – kopírovat ho by se zacyklilo. Klient Card.isCopyCard. */
function isCopyCard(c) { return c.effects.some(e => e.type === 'Mirror' || e.type === 'Clone'); }
/** Karta s aurou na hráče (ne kletba). Klient Card.isAuraCard. */
function isAuraCard(c) { return c.effects.some(e => (e.type === 'AddAura' && !e.onOpponent) || e.type === 'Ward'); }
/**
 * Nabídka DecisionCastAura: [{ kind, turns, amount }] – co se na cíl vejde, přednostně druhy, které tam nejsou. Klient castChoices.
 */
function castChoices(fx, self, opponent) {
  const auras = (fx.curse ? opponent : self).auras || [];
  const has   = k => auras.some(a => a.kind === k);
  const slot  = auras.filter(a => CURSE_AURAS.has(a.kind) === !!fx.curse).length < MAX_AURAS;
  return shuffle((fx.curse ? RANDOM_CURSES : RANDOM_AURAS).map(([kind, turns, amount]) => ({ kind, turns, amount })))
    .filter(p => slot || has(p.kind)).sort((x, y) => has(x.kind) - has(y.kind)).slice(0, fx.picks || 3);
}
/** Provede volbu z castChoices. */
function castChosenAura(fx, cast, self, opponent) {
  if (fx.curse) castCurse(self, opponent, cast.kind, cast.turns, cast.amount);
  else addAura(self, cast.kind, cast.turns, cast.amount);
}

/** Kletby blokující doly (dřív BlockMine): druh → blokované doly. Klient MINE_BLOCK_AURAS. */
const MINE_BLOCK_AURAS = { SHELLING: ['STONES'], TUNNELS: ['ATTACK'], SABOTAGE: ['MAGIC'], QUARRY_WRECK: ['STONES'],
  TREACHERY: ['ATTACK'], GREAT_SABOTAGE: ['MAGIC', 'STONES'], FREEZE: ['MAGIC', 'ATTACK', 'STONES', 'CHAOS'] };
/** Kolik kol je který důl ještě zablokovaný kletbou – jen pro zobrazení (starší klienti čtou mineBlockedTurns). */
function mineBlockedTurns(state) {
  const out = { MAGIC: 0, ATTACK: 0, STONES: 0 };
  for (const a of state.auras || []) if (a.turnsLeft > 0) for (const t of MINE_BLOCK_AURAS[a.kind] || []) out[t] = Math.max(out[t] || 0, a.turnsLeft);
  return out;
}
/** Kámen mudrců: celá zásoba suroviny from → to (1:1). */
function convertResource(state, from, to) {
  if (!from || !to || from === to) return 0;
  const n = state.resources[from] || 0;
  state.resources[from] = 0;
  state.resources[to] = Math.min(MAX_RESOURCE, (state.resources[to] || 0) + n);
  return n;
}

/** Aury spouštěné na začátku tahu vlastníka (Cech stavitelů, Polní tábor, Mor). */
const TICK_AURAS = new Set(['HEX', 'PRICE', 'LEECH', 'MASONS', 'CAMP', 'PLAGUE', 'BLOOD_MOON', 'BONFIRE', 'FORGE', 'OBSERVATORY', 'SINKHOLE', 'CRIPPLE', 'LEGION', 'SHRINE', 'QUARRY', 'ALTAR', 'FOREMAN', 'BLEED', 'POISON', 'MUD', 'WATCH', 'WEB']);
/** Kletby (aury seslané soupeřem) – Průzkumník je neruší. */
const CURSE_AURAS = new Set(['PLAGUE', 'SINKHOLE', 'CRIPPLE', 'LEECH', 'PRICE', 'HEX', 'BLEED', 'POISON', 'MUD', 'WATCH', 'WEB',
  'SHELLING', 'TUNNELS', 'SABOTAGE', 'QUARRY_WRECK', 'TREACHERY', 'GREAT_SABOTAGE', 'FREEZE']);
/** Náhodná kletba na soupeře (Prokletý idol, Sinister) – 15 kleteb s hodnotami karet, které je sesílají. Klient RANDOM_CURSES. */
const RANDOM_CURSES = [
  ['PLAGUE', 3, 3], ['SINKHOLE', 3, 6], ['CRIPPLE', 2, 3], ['LEECH', 3, 3], ['PRICE', 1, 1], ['HEX', 2, 2], ['BLEED', 3, 3],
  ['WATCH', 2, 3], ['SHELLING', 1, 0], ['TUNNELS', 1, 0], ['SABOTAGE', 2, 0], ['QUARRY_WRECK', 2, 0], ['TREACHERY', 2, 0],
  ['GREAT_SABOTAGE', 2, 0], ['WEB', 2, 1],
];
/** Aury bez odpočtu kol (Lich): platí, dokud je někdo nezruší. Klient PERMANENT_AURAS. */
const PERMANENT_AURAS = new Set(['LICH', 'CODEX', 'CROWN']);
const AURA_SOURCE = { WARD: '156', MASONS: '157', CAMP: '158', BLOOD_MOON: 'C49', PLAGUE: 'C50',
  BONFIRE: '160', FORGE: '161', OBSERVATORY: '162', SINKHOLE: 'C51', CRIPPLE: '163',
  LEGION: '168', SHRINE: '171', QUARRY: '172', ALTAR: '174', LICH: '175', LEECH: '176', PRICE: '121', HEX: '107',
  FOREMAN: '178', BLEED: '179', POISON: '196', MUD: '197', WEB: '199', WATCH: '183', CODEX: '185', CROWN: '186', DRUMS: '027', ZEAL: '125', FLOW: '126', CURSED_GATE: '191',
  SHELLING: '021', TUNNELS: '061', SABOTAGE: 'C13', QUARRY_WRECK: 'C14', TREACHERY: 'C15', GREAT_SABOTAGE: 'C16', FREEZE: 'C09' };
/** Nemrtvá legie: kolik Kostlivců zamíchá každý tik. */
const LEGION_SKELETONS = 1;
/** Kostlivec – vkládaná karta (Vyvolání nemrtvých, Nemrtvá legie, Kostěný drak). */
const SKELETON_ID = '166';
/** Náhodná aura (Věčný plamen při zahození, Válečný kněz): všech 11 běžných aur [druh, kola, hodnota] s hodnotami jejich karet – bez trvalých (Lich, Temný kodex, Prokletá koruna) a Neprůrazné magie. Klient RANDOM_AURAS. */
const RANDOM_AURAS = [['BONFIRE', 2, 3], ['FORGE', 3, 3], ['OBSERVATORY', 3, 1], ['SHRINE', 3, 3], ['QUARRY', 3, 3],
  ['MASONS', 3, 7], ['CAMP', 2, 5], ['BLOOD_MOON', 2, 3], ['LEGION', 3, 5], ['ALTAR', 3, 3], ['FOREMAN', 3, 1],
  ['DRUMS', 2, 2], ['ZEAL', 2, 2], ['FLOW', 2, 2], ['CURSED_GATE', 2, 1]];
/** Aury „za každou zahranou kartu typu X dostaneš surovinu“: druh → [surovina, typ karty]. Klient PER_CARD_AURAS. */
const PER_CARD_AURAS = { DRUMS: ['ATTACK', 'Útok'], ZEAL: ['CHAOS', 'Útok'], FLOW: ['CHAOS', 'Magie'] };
/** GainResourcePerCardPlayed tohoto kola + z aktivních aur (Válečné bubny, Válečný zápal, Magický proud). Klient perCardGains. */
function perCardGains(state) {
  const fromAuras = (state.auras || []).filter(a => PER_CARD_AURAS[a.kind])   // i s „0“ koly: platí do konce tahu (LINGER_AURAS)
    .map(a => ({ type: 'GainResourcePerCardPlayed', resType: PER_CARD_AURAS[a.kind][0], amount: a.amount, cardType: PER_CARD_AURAS[a.kind][1] }));
  return [...(state.gainResourcePerCardPlayed || []), ...fromAuras];
}
/** Věčný plamen: tvé aury (ne kletby od soupeře, ne ward) vydrží o `turns` kol déle. */
function extendAuras(state, turns) {
  for (const a of state.auras || []) if (!CURSE_AURAS.has(a.kind) && a.kind !== 'WARD' && !PERMANENT_AURAS.has(a.kind)) a.turnsLeft += turns;
}
/** Aury, jejichž účinek trvá celý tah – po posledním tiku zůstanou s 0 až do konce tahu vlastníka. */
const LINGER_AURAS = new Set(['BLOOD_MOON', 'CRIPPLE', 'MUD', 'WEB', ...Object.keys(PER_CARD_AURAS)]);
/** Konec tahu vlastníka: aury s počtem kol 0 dosloužily. */
function expireAuras(state) { state.auras = (state.auras || []).filter(a => a.turnsLeft > 0); }
/** Zrušená aura, která v tomto tahu tikla (Krvavý měsíc / Ochromení hrajícího), vezme s sebou i bonus k útokům. */
function undoTurnBonus(state, a) {
  if (!(state.lastAuraTick || []).includes(a.kind)) return;
  const b = state.attackBonusTurn || 0;
  if (a.kind === 'BLOOD_MOON' && b > 0) state.attackBonusTurn = b - Math.min(a.amount || 0, b);
  const m = state.damageMalusTurn || 0;
  if ((a.kind === 'CRIPPLE' || a.kind === 'MUD') && m > 0) state.damageMalusTurn = m - Math.min(a.amount || 0, m);
  if (a.kind === 'WEB') state.webbedTurn = false;
}
/** Hvězdná observatoř: kolik karet navíc líznout (z aur vrácených generateResources). */
function auraExtraDraw(fired) { return (fired || []).filter(a => a.kind === 'OBSERVATORY').reduce((n, a) => n + (a.amount || 0), 0); }
/** Krvavý měsíc: bonus k útokům na hráče v tomto tahu (nastaví tik aury na začátku tahu). */
/** Úprava každého poškození v tomto tahu: Krvavý měsíc (+), Ochromení (−). */
function attackBonus(state) { return (state.attackBonusTurn || 0) - (state.damageMalusTurn || 0); }
/** Provede aury vrácené z generateResources (stejně jako klient applyAuraTicks). */
function applyAuraTicks(fired0, self, opponent) {
  const fired = (fired0 || []).map(a => cursePower(a, opponent));   // Prokletá koruna soupeře zesílí kletby na mně
  if (fired && fired.length) { self.auraTickSeq = (self.auraTickSeq || 0) + 1; self.lastAuraTick = fired.map(a => a.kind); }
  // Bonusy k útokům (Krvavý měsíc, Ochromení) nejdřív – platí i pro tik Polního tábora
  const first = k => LINGER_AURAS.has(k) ? 0 : 1;
  for (const a of [...(fired || [])].sort((x, y) => first(x.kind) - first(y.kind))) {
    if (a.kind === 'BLOOD_MOON') self.attackBonusTurn = (self.attackBonusTurn || 0) + (a.amount || 0);
    else if (a.kind === 'CRIPPLE' || a.kind === 'MUD') self.damageMalusTurn = (self.damageMalusTurn || 0) + (a.amount || 0);
    else if (a.kind === 'WEB') self.webbedTurn = true;   // Pavoučí síť: tah skončí první zahranou kartou, i když má [Combo]
    else if (a.kind === 'BONFIRE') self.castleHP = Math.min(MAX_CASTLE, self.castleHP + a.amount);
    else if (a.kind === 'FORGE') self.resources.ATTACK = Math.min(MAX_RESOURCE, (self.resources.ATTACK || 0) + a.amount);
    else if (a.kind === 'SHRINE') self.resources.MAGIC = Math.min(MAX_RESOURCE, (self.resources.MAGIC || 0) + a.amount);
    else if (a.kind === 'QUARRY') self.resources.STONES = Math.min(MAX_RESOURCE, (self.resources.STONES || 0) + a.amount);
    else if (a.kind === 'ALTAR') { self.castleHP = Math.min(MAX_CASTLE, self.castleHP + a.amount); self.wallHP = Math.min(self.maxWall || MAX_WALL, Math.max(0, self.wallHP + a.amount)); }
    else if (a.kind === 'LEGION') applyEffects([{ type: 'AttackPlayer', amount: a.amount }, { type: 'AddCardsToDeck', cardId: SKELETON_ID, count: LEGION_SKELETONS }], self, opponent, CARD_MAP, null);
    else if (a.kind === 'SINKHOLE') { if (!isWarded(self)) self.wallHP = Math.max(0, self.wallHP - a.amount); }
    // OBSERVATORY: líz provede GameSession (auraExtraDraw)
    else if (a.kind === 'MASONS') self.wallHP = Math.min(self.maxWall || MAX_WALL, Math.max(0, self.wallHP + a.amount));
    else if (a.kind === 'CAMP') applyEffects([{ type: 'AttackPlayer', amount: a.amount }], self, opponent, new Map(), null);
    else if (a.kind === 'PLAGUE' && !isWarded(self)) self.castleHP -= a.amount;
    else if (a.kind === 'BLEED' && !isWarded(self)) self.castleHP -= a.amount;
    else if (a.kind === 'POISON' && !isWarded(self)) self.castleHP -= a.amount;
    else if (a.kind === 'WATCH') self.resources.ATTACK = Math.max(0, (self.resources.ATTACK || 0) - (a.amount || 0));
    else if (a.kind === 'FOREMAN') applyEffects([{ type: 'DiscountRandomCard', delta: 1, count: a.amount || 1, cardType: 'Stavba' }], self, opponent, new Map(), null);
    else if (a.kind === 'HEX') { for (const t of ['ATTACK', 'STONES']) self.resources[t] = Math.max(0, (self.resources[t] || 0) - (a.amount || 0)); }
    else if (a.kind === 'PRICE') self.hand = self.hand.map(c => ({ ...c, costModifier: (c.costModifier || 0) + (a.amount || 0) }));
    else if (a.kind === 'LEECH' && !isWarded(self)) { const n = Math.min(a.amount || 0, Math.max(0, self.castleHP)); self.castleHP -= n; opponent.castleHP = Math.min(MAX_CASTLE, opponent.castleHP + n); }
  }
}

/** @returns aury, které se teď spouštějí (zavolat applyAuraTicks se soupeřem). */
function generateResources(state) {
  // 0. Aury (trvající efekty) – odpočet na začátku vlastního tahu
  state.attackBonusTurn = 0;
  state.damageMalusTurn = 0;
  state.webbedTurn = false;
  state.gateFired = false;   // Prokletá brána: 1× za soupeřův tah
  state.auras = (state.auras || []).filter(a => a.turnsLeft > 0);   // pojistka: aura „0“ z minula
  // Kletby na doly platí v tomto tahu, pokud trvaly na jeho začátku (Kletba (1) = 1 tah bez produkce)
  const blockedNow = new Set(state.auras.flatMap(a => MINE_BLOCK_AURAS[a.kind] || []));
  const fired = state.auras.filter(a => TICK_AURAS.has(a.kind) && a.turnsLeft > 0).map(a => ({ ...a }));
  // Krvavý měsíc / Ochromení po posledním tiku platí celý tah → zůstanou s 0 do konce tahu (expireAuras)
  state.auras = state.auras.filter(a => PERMANENT_AURAS.has(a.kind) || --a.turnsLeft > 0 || LINGER_AURAS.has(a.kind));
  // 1. Odložené suroviny
  state.pendingResources = (state.pendingResources || []).filter(p => {
    p.turnsLeft--;
    if (p.turnsLeft <= 0) {
      state.resources[p.type] = Math.min(MAX_RESOURCE, (state.resources[p.type] || 0) + p.amount);
      return false; // odeber ze seznamu
    }
    return true; // nechej v seznamu
  });

  // 2. Produkce dolů (zablokované kletbou nevyrábí)
  for (const [type, amount] of Object.entries(state.mines)) {
    if (!blockedNow.has(type)) state.resources[type] = Math.min(MAX_RESOURCE, (state.resources[type] || 0) + amount);
  }
  return fired;
}

/**
 * Lízne count karet. Pokud narazí na pascu (TrapOnDraw), spustí efekt okamžitě
 * na hráče, který lízl, karta jde do odkladiště a hráč lízne náhradní kartu.
 * @returns {{ burned: Card[], traps: Card[] }}
 *   burned – karty zahozené kvůli plné ruce
 *   traps  – karty, které explodovaly jako pasti
 */
/** Únava (všechny módy, PlayerState.fatigueOn): každé líznutí z prázdného balíčku ubere hradu o tolik víc.
 *  state.fatigue = poslední rána; klient z ní pozná, kolik Únav přibylo. Vypíná ji jen měření (tools/ai). */
const FATIGUE_STEP = 2;
function drawCards(state, count, maxHand = 7) {
  const burned = [];
  const traps  = [];
  let remaining = count;
  while (remaining > 0) {
    if (state.deck.length === 0) {
      if (!state.fatigueOn) break;
      remaining--;
      state.fatigue = (state.fatigue || 0) + FATIGUE_STEP;
      state.castleHP -= state.fatigue;
      continue;
    }
    const card = state.deck.shift();
    const trap = card.effects && card.effects.find(fx => fx.type === 'TrapOnDraw');
    if (trap) {
      // Pasca: spustí efekt ihned, karta jde do odkladiště.
      // remaining se NEsnižuje → hráč lízne náhradní kartu.
      const e = trap.effect;
      const c0 = state.castleHP, w0 = state.wallHP;
      switch (e && e.type) {
        case 'AttackCastle': state.castleHP -= e.amount; break;
        case 'AttackWall':   state.wallHP = Math.max(0, state.wallHP - e.amount); break;
        case 'AttackPlayer': {
          const dmg = Math.min(e.amount, state.wallHP);
          state.wallHP  -= dmg;
          state.castleHP -= (e.amount - dmg);
          break;
        }
        case 'BuildCastle': state.castleHP = Math.min(MAX_CASTLE, state.castleHP + e.amount); break;
      }
      // Neprůrazná magie: past nesmí ubrat hrad ani hradby
      if (isWarded(state)) { state.castleHP = Math.max(state.castleHP, c0); state.wallHP = Math.max(state.wallHP, w0); }
      state.discardPile.push(card);
      traps.push(card);
    } else {
      remaining--;
      if (state.hand.length < maxHand) {
        state.hand.push(card);
      } else {
        state.discardPile.push(card);
        burned.push(card);
      }
    }
  }
  return { burned, traps };
}

// ── checkCondition ────────────────────────────────────────────────────────────

/** Žádné dvě stejné karty v lízacím balíčku (prázdný taky vyhoví). */
function isUniqueDeck(player) {
  const ids = player.deck.map(c => c.baseId || c.id);
  return new Set(ids).size === ids.length;
}

function checkCondition(cond, player, opponent) {
  switch (cond.type) {
    case 'ResourceAbove': {
      // Podmínka "máš X surovin" se vyhodnocuje proti stavu PŘED zaplacením
      // ceny karty – jinak by karta, na kterou hráč právě měl, nemohla splnit
      // svou vlastní podmínku. _preCostResources nastavuje GameSession.playCard.
      const r = player._preCostResources || player.resources;
      return (r[cond.resType] || 0) > cond.threshold;
    }
    case 'OpponentCursed': return ((opponent && opponent.auras) || []).some(a => CURSE_AURAS.has(a.kind) && a.turnsLeft > 0);
    case 'WallAbove':     return player.wallHP   > cond.threshold;
    case 'WallBelow':     return player.wallHP   < cond.threshold;
    case 'CastleAbove':    return player.castleHP > cond.threshold;
    case 'CastleBelow':    return player.castleHP < cond.threshold;
    case 'UniqueDeck':     return isUniqueDeck(player);
    case 'LastPlayedType': return player.lastPlayedType === cond.cardType;
    case 'ResourceMoreThanOpponent': {
      const r = player._preCostResources || player.resources;
      const playerRes   = r[cond.resType] || 0;
      const opponentRes = (opponent && opponent.resources[cond.resType]) || 0;
      return playerRes > opponentRes;
    }
    default: return false;
  }
}

/** Krysař: kolik karet [cardId] má hráč v ruce a v lízacím balíčku. */
function explodeCount(p, cardId) { return [...p.hand, ...p.deck].filter(c => (c.baseId || c.id) === cardId).length; }

// ── applyEffects ──────────────────────────────────────────────────────────────

/**
 * @param {Array}    effects
 * @param {object}   self           – hráč, který hrál kartu
 * @param {object}   opponent       – soupeř
 * @param {Map}      cardMap        – CARD_MAP pro AddCardsToDeck
 * @param {Function} onOpponentLoss – (card, action) => void, volá se, když soupeř přijde o kartu
 * @param {number}   xValue         – hodnota X pro X-kost efekty (spotřebovaný zdroj)
 * @param {Function} onSelfLoss     – (card, action) => void, volá se, když self přijde o kartu (RandomizeHands)
 *
 * Oba ztrátové callbacky dostávají 3. argument `overdraw`:
 *   true  = karta shořela JEN proto, že cílová ruka byla plná (přelíznutí)
 *   false = cílené odebrání (BurnCard, StealCard) nebo past
 * GameSession podle toho rozhoduje, co si zaslouží střed bojiště a co je
 * skutečná ztráta z ruky (viz `fromHand` / `fromOverdraw` v CARD_LOST).
 */
function applyEffects(effects, self, opponent, cardMap, onOpponentLoss, xValue = 0, onSelfLoss = null) {
  const oppCastleBefore = opponent.castleHP;
  // Neprůrazná magie: kdo ji má, nesmí přijít o hrad ani hradby – ztráty se na konci vrátí
  const oppWallBefore = opponent.wallHP, selfCastleBefore = self.castleHP, selfWallBefore = self.wallHP;
  for (const fx of effects) {
    switch (fx.type) {

      case 'AddResource':
        self.resources[fx.resType] = Math.min(MAX_RESOURCE, Math.max(0, (self.resources[fx.resType] || 0) + fx.amount));
        break;

      case 'AddResourceDelayed':
        // Přidá do fronty odložených surovin
        self.pendingResources = self.pendingResources || [];
        self.pendingResources.push({ type: fx.resType, amount: fx.amount, turnsLeft: fx.turns || 1 });
        break;

      case 'AddMine':
        self.mines[fx.resType] = Math.min(MAX_MINES, Math.max(0, (self.mines[fx.resType] || 0) + fx.amount));
        break;

      case 'BuildWall':
        self.wallHP = Math.min(self.maxWall || MAX_WALL, Math.max(0, self.wallHP + fx.amount));
        break;

      case 'BuildCastle':
        self.castleHP = Math.min(MAX_CASTLE, self.castleHP + fx.amount);
        break;

      case 'ResetCastleWall':
        self.castleHP = self.startCastle ?? 30;
        self.wallHP   = self.startWall ?? 15;
        break;

      case 'ConvertWallToCastle':
        self.castleHP = Math.min(MAX_CASTLE, self.castleHP + self.wallHP);
        self.wallHP = 0;
        break;

      case 'AttackPlayer': {
        const total = Math.max(0, fx.amount + attackBonus(self));
        const wallDmg = Math.min(total, opponent.wallHP);
        opponent.wallHP -= wallDmg;
        const overflow = total - wallDmg;
        if (overflow > 0) opponent.castleHP -= overflow;
        break;
      }

      case 'AttackWall':
        opponent.wallHP = Math.max(0, opponent.wallHP - Math.max(0, fx.amount + attackBonus(self)));
        break;

      case 'AttackCastle':
        opponent.castleHP -= Math.max(0, fx.amount + attackBonus(self));
        break;

      case 'StealResource': {
        const taken = Math.min(fx.amount, opponent.resources[fx.resType] || 0);
        opponent.resources[fx.resType] = (opponent.resources[fx.resType] || 0) - taken;
        self.resources[fx.resType]     = Math.min(MAX_RESOURCE, (self.resources[fx.resType] || 0) + taken);
        break;
      }

      case 'DrainResource': {
        const drained = Math.min(fx.amount, opponent.resources[fx.resType] || 0);
        opponent.resources[fx.resType] = (opponent.resources[fx.resType] || 0) - drained;
        break;
      }

      case 'ConditionalEffect':
        if (checkCondition(fx.condition, self, opponent))
          applyEffects([fx.effect], self, opponent, cardMap, onOpponentLoss, xValue, onSelfLoss);
        break;

      case 'DestroyMine': {
        // Minimum 1 pro MAGIC/ATTACK/STONES, pro CHAOS minimum 0
        const cur = opponent.mines[fx.resType] || 0;
        const min = fx.resType === 'CHAOS' ? 0 : 1;
        if (cur > min) opponent.mines[fx.resType] = Math.max(min, cur - fx.amount);
        break;
      }

      case 'ConvertMine': {
        // Chaos důl se vždy zvýší; zdrojový důl se sníží jen pokud je nad floorem.
        // Non-CHAOS dol nejde pod 1 (nelze si zničit poslední magický důl).
        const floor   = fx.from === 'CHAOS' ? 0 : 1;
        const curFrom = self.mines[fx.from] || 0;
        self.mines[fx.to] = Math.min(MAX_MINES, (self.mines[fx.to] || 0) + 1);
        if (curFrom > floor) self.mines[fx.from] = curFrom - 1;
        break;
      }

      case 'StealCard':
        for (let i = 0; i < fx.count; i++) {
          if (opponent.hand.length > 0) {
            const idx = Math.floor(Math.random() * opponent.hand.length);
            const stolen = opponent.hand.splice(idx, 1)[0];
            if (self.hand.length < (self.maxHandSize || 7)) {
              self.hand.push({ ...stolen, isGenerated: true });
            } else {
              self.discardPile.push(stolen);  // ruka plná → ukradená karta shoří
            }
            onOpponentLoss && onOpponentLoss(stolen, 'STOLEN');
          }
        }
        break;

      case 'BurnCard':
        for (let i = 0; i < fx.count; i++) {
          if (opponent.hand.length > 0) {
            const idx = Math.floor(Math.random() * opponent.hand.length);
            const burned = opponent.hand.splice(idx, 1)[0];
            opponent.discardPile.push(burned);
            onOpponentLoss && onOpponentLoss(burned, 'BURNED');
          }
        }
        break;

      case 'AddCardsToDeck': {
        const tmpl = cardMap && cardMap.get(fx.cardId);
        if (tmpl) {
          for (let i = 0; i < fx.count; i++) {
            self.deck.push({ ...makeInstance(tmpl), isGenerated: true });
          }
          shuffle(self.deck);
        }
        break;
      }

      case 'BoostCardAttack': {
        // Lich: tvé karty fx.cardId útočí natrvalo o fx.amount víc (sčítá se) – viz playEffects
        self.cardAttackBoost = self.cardAttackBoost || {};
        self.cardAttackBoost[fx.cardId] = (self.cardAttackBoost[fx.cardId] || 0) + (fx.amount || 0);
        break;
      }

      case 'AddCardsToHand': {
        // Vyvolání nemrtvých: kopie rovnou do ruky, co se nevejde, jde do odhazovacího balíčku
        const tmpl = (cardMap && cardMap.get(fx.cardId)) || CARD_MAP.get(fx.cardId);
        if (tmpl) {
          for (let i = 0; i < fx.count; i++) {
            const card = { ...makeInstance(tmpl), isGenerated: true };
            if (self.hand.length < (self.maxHandSize || 7)) self.hand.push(card);
            else self.discardPile.push(card);
          }
        }
        break;
      }

      case 'AddToOpponentDeck': {
        const tmpl = cardMap && cardMap.get(fx.cardId);
        if (tmpl) {
          for (let i = 0; i < fx.count; i++) {
            opponent.deck.push({ ...makeInstance(tmpl), isGenerated: true });
          }
          shuffle(opponent.deck);
        }
        break;
      }

      // Krysař: karty [cardId] v soupeřově ruce a lízacím balíčku vybuchnou – zmizí a každá ubere hrad i hradby
      case 'ExplodeCards': {
        const n = explodeCount(opponent, fx.cardId);
        const keep = c => (c.baseId || c.id) !== fx.cardId;
        opponent.hand = opponent.hand.filter(keep);
        opponent.deck = opponent.deck.filter(keep);
        opponent.castleHP -= n * fx.castle;
        opponent.wallHP = Math.max(0, opponent.wallHP - n * fx.wall);
        break;
      }

      case 'TrapOnDraw':
        break; // no-op při zahraní – efekt se spustí až při líznutí v drawCards()

      case 'DrawCard': {
        // Reportuj spálené overdraw karty a pasti – jinak se neukážou
        // v odhazovacím balíčku ani v logu
        const r = drawCards(self, fx.count, self.maxHandSize || 7);
        r.burned.forEach(c => onSelfLoss && onSelfLoss(c, 'BURNED', true));
        r.traps.forEach(c  => onSelfLoss && onSelfLoss(c, 'BURNED', false));
        break;
      }

      case 'DrawBoth': {
        // Studna vědomostí apod.: lížou OBA hráči – spálené overdraw karty
        // a pasti obou stran se musí reportovat (odhazovací balíček + log)
        const rs = drawCards(self, fx.count, self.maxHandSize || 7);
        rs.burned.forEach(c => onSelfLoss && onSelfLoss(c, 'BURNED', true));
        rs.traps.forEach(c  => onSelfLoss && onSelfLoss(c, 'BURNED', false));
        const ro = drawCards(opponent, fx.count, opponent.maxHandSize || 7);
        ro.burned.forEach(c => onOpponentLoss && onOpponentLoss(c, 'BURNED', true));
        ro.traps.forEach(c  => onOpponentLoss && onOpponentLoss(c, 'BURNED', false));
        break;
      }

      case 'CloneNextPlayed':
        self.cloneNextPlayed = fx.count;
        break;

      case 'NextCardIsCombo':
        self.nextCardIsCombo = true;
        break;

      case 'StealCastle': {
        if (isWarded(opponent)) break;
        const stolen = Math.min(fx.amount, Math.max(0, opponent.castleHP));
        opponent.castleHP -= stolen;
        self.castleHP = Math.min(MAX_CASTLE, self.castleHP + stolen);
        break;
      }

      case 'DrawPerCardPlayed':
        (self.drawCardOnPlay = self.drawCardOnPlay || []).push(fx.cardType || '');
        break;

      case 'GainResourcePerCardPlayed':
        self.gainResourcePerCardPlayed.push(fx);
        break;

      case 'GainCastlePerCardPlayed':
        self.gainCastlePerCardPlayed.push(fx);
        break;

      // Pasivní příznak – transformace probíhá v transformShapeShifters() při startu tahu
      case 'ShapeShift': break;

      // Rozhodnutí – řeší GameSession (pošle DECISION_REQUEST klientovi, čeká na výběr).
      // V applyEffects jsou no-ops; GameSession detekuje tyto efekty PŘED voláním applyEffects
      // a zpracuje je odděleně (přerušení tahu + interakce s hráčem).
      case 'DecisionBurnOpponent':
      case 'DecisionChooseType':
      case 'DecisionFromDiscard':
      case 'DecisionFromDeck':
      case 'SmartJoker':
        break;

      case 'SwapHands': {
        const selfOldHand     = [...self.hand];
        const opponentOldHand = [...opponent.hand];
        self.hand.length     = 0;
        opponent.hand.length = 0;
        self.hand.push(...opponentOldHand.map(c => ({ ...c, isGenerated: true })));
        opponent.hand.push(...selfOldHand.map(c => ({ ...c, isGenerated: true })));
        // Zaloguj každou kartu z původní soupeřovy ruky jako ukradenou
        for (const card of opponentOldHand) {
          onOpponentLoss && onOpponentLoss(card, 'STOLEN');
        }
        break;
      }

      case 'ModifyHandCost': {
        const target = fx.targetOpponent ? opponent : self;
        for (let i = 0; i < target.hand.length; i++) {
          target.hand[i] = { ...target.hand[i], costModifier: (target.hand[i].costModifier || 0) + fx.delta };
        }
        break;
      }

      case 'DiscountRandomCard': {
        const pool = self.hand
          .map((c, i) => ({ c, i }))
          .filter(({ c }) => (!fx.costType || c.costType === fx.costType) && (!fx.cardType || deriveCardType(c) === fx.cardType));
        const count = fx.count || 1;
        pool.sort(() => Math.random() - 0.5).slice(0, count).forEach(({ i }) => {
          self.hand[i] = { ...self.hand[i], costModifier: (self.hand[i].costModifier || 0) - (fx.delta || 2) };
        });
        break;
      }

      case 'GiveRandomCard': {
        // „Náhodná karta STAVBA / ÚTOK" = podle TYPU karty (deriveCardType), jak říká text –
        // dřív podle suroviny, takže padaly i karty s dolem (Architekt) a chaosové stavby ne.
        const wanted = { STONES: 'Stavba', ATTACK: 'Útok', MAGIC: 'Magie', CHAOS: 'Chaos' }[fx.costType];
        const pool = ALL_CARDS.filter(c => deriveCardType(c) === wanted && !c.isPlaceholder);
        if (pool.length) {
          const tmpl = pool[Math.floor(Math.random() * pool.length)];
          const card = makeInstance(tmpl);
          card.isGenerated = true;
          if (self.hand.length < (self.maxHandSize || 7)) self.hand.push(card);
          else self.discardPile.push(card);
        }
        break;
      }

      case 'RandomizeHands': {
        const selfCount  = self.hand.length;
        const oppCount   = opponent.hand.length;
        const selfSnapshot = [...self.hand];
        self.discardPile.push(...self.hand);
        self.hand.length = 0;
        selfSnapshot.forEach(c => onSelfLoss && onSelfLoss(c, 'BURNED'));
        const oppSnapshot = [...opponent.hand];
        opponent.discardPile.push(...opponent.hand);
        opponent.hand.length = 0;
        oppSnapshot.forEach(c => onOpponentLoss && onOpponentLoss(c, 'BURNED'));
        drawCards(self, selfCount, self.maxHandSize || 7);
        drawCards(opponent, oppCount, opponent.maxHandSize || 7);
        break;
      }

      case 'Breakthrough':
        // Průlom: karta poškodila soupeřův hrad → lízni a neukončuj tah (GameSession čte brokeThrough)
        if (opponent.castleHP < oppCastleBefore && !isWarded(opponent)) {
          self.brokeThrough = true;
          applyEffects([{ type:'DrawCard', count: fx.draw || 1 }], self, opponent, cardMap, onOpponentLoss, xValue, onSelfLoss);
        }
        break;

      case 'WallStrike': {
        // Živá hradba: útok za vlastní hradby, ty pak padnou na 0
        const total = Math.max(0, self.wallHP + attackBonus(self));
        self.wallHP = 0;
        const wallDmg = Math.min(total, opponent.wallHP);
        opponent.wallHP -= wallDmg;
        if (total > wallDmg) opponent.castleHP -= total - wallDmg;
        break;
      }

      case 'AttackPerDiscard': {
        // Nekromant: útok za počet karet v odhazovacím balíčku (včetně právě zahrané)
        // every > 1: počítá se jen každá N-tá karta, base = útok navíc (Kostěný drak: 10 + 1 za každé 2)
        const total = Math.max(0, (fx.base || 0) + Math.floor((self.discardPile || []).length / Math.max(1, fx.every || 1)) * (fx.perCard || 1) + attackBonus(self));
        const wallDmg = Math.min(total, opponent.wallHP);
        opponent.wallHP -= wallDmg;
        if (total > wallDmg) opponent.castleHP -= total - wallDmg;
        break;
      }

      case 'Ward':
        addAura(self, 'WARD', fx.turns || 1);
        break;

      case 'CleanseCurses':
        // Očista: zruš všechny kletby na sobě
        self.auras = (self.auras || []).filter(a => !CURSE_AURAS.has(a.kind));
        break;
      case 'DispelRandomAura': {
        // Průzkumník: zruš soupeři náhodnou auru (ne kletbu, kterou na něj seslal hrající)
        const own = (opponent.auras || []).filter(a => !CURSE_AURAS.has(a.kind));
        if (own.length) { const a = own[Math.floor(Math.random() * own.length)]; opponent.auras = opponent.auras.filter(x => x !== a); }
        break;
      }
      case 'ExtendAuras':
        extendAuras(self, fx.turns || 2);
        break;
      case 'RandomCurse': {
        // Přednostně kletba, kterou soupeř ještě nemá (Sinister jich sesílá 3 – jinak by se často jen obnovila)
        const fresh = RANDOM_CURSES.filter(([k]) => !(opponent.auras || []).some(a => a.kind === k));
        const pool  = fresh.length ? fresh : RANDOM_CURSES;
        const [k, t, n] = pool[Math.floor(Math.random() * pool.length)];
        castCurse(self, opponent, k, t, n);
        break;
      }
      case 'RandomAura': {
        // Přednostně aura, kterou hráč ještě nemá (jinak by se jen obnovila)
        const freshA = RANDOM_AURAS.filter(([k]) => !(self.auras || []).some(a => a.kind === k));
        const poolA  = freshA.length ? freshA : RANDOM_AURAS;
        const [k, t, n] = poolA[Math.floor(Math.random() * poolA.length)];
        addAura(self, k, t, n);
        break;
      }
      case 'DrawAuraCard': {
        // Praporečník: karta s aurou navrch balíčku a běžný líz; není-li v balíčku, nelízne nic
        const i = self.deck.findIndex(isAuraCard);
        if (i < 0) break;
        if (i > 0) self.deck.unshift(self.deck.splice(i, 1)[0]);
        applyEffects([{ type: 'DrawCard', count: 1 }], self, opponent, cardMap, onOpponentLoss, xValue, onSelfLoss);
        break;
      }
      case 'DecisionStealAura':
        // Výběr řeší GameSession; tady jen náhrada, když není co ukrást
        if (!stealableAuras(opponent).length) applyEffects([{ type: 'AddResource', resType: 'CHAOS', amount: fx.chaos || 3 }], self, opponent, cardMap, onOpponentLoss, xValue, onSelfLoss);
        break;
      case 'DecisionCastAura':
      case 'DecisionDispelAura':
      case 'DecisionChooseEffect':
      case 'DecisionDiscardCopies':
        break; // řeší GameSession (Rozhodnutí)

      case 'AddAura':
        // Cech stavitelů / Polní tábor / Krvavý měsíc na sebe, Mor (onOpponent) na soupeře
        if (fx.onOpponent && CURSE_AURAS.has(fx.kind)) castCurse(self, opponent, fx.kind, fx.turns || 1, fx.amount || 0);
        else addAura(fx.onOpponent ? opponent : self, fx.kind, fx.turns || 1, fx.amount || 0);
        break;

      case 'RandomAuraCard':
      case 'RandomCurseCards': {
        // Náhodné karty s kletbou: Temný kodex (do ruky) / Prokletá koruna (do balíčku);
        // s aurou: Praporečník (do ruky) / Probuzení run (do balíčku) při zahození
        const pool = fx.type === 'RandomCurseCards' ? curseCardPool() : ALL_CARDS.filter(c => !c.isPlaceholder && isAuraCard(c));
        for (let i = 0; i < (fx.count || 1) && pool.length; i++) {
          const card = { ...makeInstance(pool[Math.floor(Math.random() * pool.length)]), isGenerated: true };
          if (!fx.toHand) self.deck.push(card);
          else if (self.hand.length < (self.maxHandSize || 7)) self.hand.push(card);
          else self.discardPile.push(card);
        }
        if (!fx.toHand) shuffle(self.deck);
        break;
      }

      case 'ResourcePerWall':
        // +1 suroviny za každých `per` vlastních hradeb (Živá hradba při zahození)
        self.resources[fx.resType] = Math.min(MAX_RESOURCE, (self.resources[fx.resType] || 0) + Math.floor((self.wallHP || 0) / Math.max(1, fx.per || 5)));
        break;

      case 'MomentumAttack': {
        const total   = Math.max(0, fx.base + (self.attackCardsThisTurn || 0) * fx.bonusPerAttack + attackBonus(self));
        const wallDmg = Math.min(total, opponent.wallHP);
        opponent.wallHP -= wallDmg;
        const overflow = total - wallDmg;
        if (overflow > 0) opponent.castleHP -= overflow;
        break;
      }

      case 'PeekAndStealHand':
        // Řeší GameSession._resolveDecision po výběru hráče – zde no-op.
        // (Dřívější auto-steal způsoboval dvojité ukradení karty.)
        break;

      case 'DecisionChooseResource':
      case 'DecisionConvertResource':
        // Řeší GameSession._resolveDecision po výběru hráče – zde no-op
        break;

      case 'Mirror': {
        const src = opponent.lastPlayedCard;
        if (src && src.effects && src.effects.length && !isCopyCard(src)) {
          // X-kost karta: spotřebuj vlastní zdroje jako X
          let mirrorX = xValue;
          if (src.isXCost) {
            mirrorX = self.resources[src.costType] || 0;
            self.resources[src.costType] = 0;
          }
          applyEffects(src.effects, self, opponent, cardMap, onOpponentLoss, mirrorX, onSelfLoss);
        }
        break;
      }

      case 'Clone': {
        const src = self.lastPlayedCard;
        if (src && src.effects && src.effects.length && !isCopyCard(src)) {
          // X-kost karta: spotřebuj zbývající zdroje jako X
          let cloneX = xValue;
          if (src.isXCost) {
            cloneX = self.resources[src.costType] || 0;
            self.resources[src.costType] = 0;
          }
          applyEffects(src.effects, self, opponent, cardMap, onOpponentLoss, cloneX, onSelfLoss);
        } else {
          // Fallback: hráč ještě nic nezahrál → +2 magie (shodné s offline GameLogic.kt)
          self.resources['MAGIC'] = Math.min(MAX_RESOURCE, (self.resources['MAGIC'] || 0) + 2);
        }
        break;
      }

      // ── X-kost efekty ────────────────────────────────────────────────────────
      case 'XScaledAttackPlayer': {
        const dmg     = Math.max(0, Math.floor(xValue / (fx.divisor || 2)) + attackBonus(self));
        const wallDmg = Math.min(dmg, opponent.wallHP);
        opponent.wallHP -= wallDmg;
        const overflow = dmg - wallDmg;
        if (overflow > 0) opponent.castleHP -= overflow;
        break;
      }

      case 'XScaledAttackCastle':
        opponent.castleHP -= Math.max(0, Math.floor(xValue / (fx.divisor || 2)) + attackBonus(self));
        break;

      case 'XScaledBuildCastle': {
        const amount = Math.floor(xValue / (fx.divisor || 2));
        self.castleHP = Math.min(MAX_CASTLE, self.castleHP + amount);
        break;
      }

      case 'XScaledDualResource': {
        const amount = Math.floor(xValue / (fx.divisor || 2));
        self.resources[fx.typeA] = Math.min(MAX_RESOURCE, (self.resources[fx.typeA] || 0) + amount);
        self.resources[fx.typeB] = Math.min(MAX_RESOURCE, (self.resources[fx.typeB] || 0) + amount);
        break;
      }
    }
  }
  if (isWarded(opponent)) { opponent.castleHP = Math.max(opponent.castleHP, oppCastleBefore); opponent.wallHP = Math.max(opponent.wallHP, oppWallBefore); }
  if (isWarded(self))     { self.castleHP = Math.max(self.castleHP, selfCastleBefore);         self.wallHP = Math.max(self.wallHP, selfWallBefore); }
  // Prokletá brána: kdo ubral hrad nebo hradby, dostane náhodnou kletbu (1× za tah)
  if (!opponent.gateFired && opponent.castleHP + opponent.wallHP < oppCastleBefore + oppWallBefore) {
    const gate = (opponent.auras || []).find(a => a.kind === 'CURSED_GATE' && a.turnsLeft > 0);
    if (gate) {
      opponent.gateFired = true;
      applyEffects(Array.from({ length: Math.max(1, gate.amount || 1) }, () => ({ type: 'RandomCurse' })), opponent, self, cardMap, null);
    }
  }
}

// ── Passive abilities ─────────────────────────────────────────────────────────

/**
 * Aplikuje pasivní schopnosti na startovní stav hráče.
 * Voláno jednou hned po createPlayerState(), před rozdáním karet.
 * @param {object}   state     – výsledek createPlayerState()
 * @param {string[]} abilities – seznam ID aktivních schopností hráče
 */
function applyPassiveAbilities(state, abilities) {
  for (const id of (abilities || [])) {
    switch (id) {
      case 'extra_castle':  state.castleHP          += 5; state.startCastle += 5; break; // +5 ke startu (35→40 constructed, 30→35 super_random)
      case 'extra_wall':    state.wallHP             += 5; state.startWall += 5; break; // 10 → 15
      case 'extra_magic':   state.resources.MAGIC   += 1; break;
      case 'extra_attack':  state.resources.ATTACK  += 1; break;
      case 'extra_stones':  state.resources.STONES  += 1; break;
      case 'extra_chaos':      state.resources.CHAOS += 1; break;
      case 'extra_hand_card':  state.maxHandSize      = 8; break; // max ruka 7 → 8
      // ── Posily balíčku ───────────────────────────────────────────────────────
      case 'boost_attack':  _addBoostCards(state, t => t === 'Útok',  2); break;
      case 'boost_build':   _addBoostCards(state, t => t === 'Stavba',2); break;
      case 'boost_magic':   _addBoostCards(state, t => t === 'Magie', 2); break;
      case 'boost_chaos':   _addBoostCards(state, t => t === 'Chaos', 2); break;
      case 'boost_random':  _addBoostCards(state, t => t !== 'Důl',   3); break;
      // quick_draw se řeší v GameSession.start() při rozdávání karet
    }
  }
}

/** Přidá [count] náhodných karet filtrovaných podle typu do balíčku hráče. */
function _addBoostCards(state, typeFilter, count) {
  const pool = ALL_CARDS.filter(c => typeFilter(deriveCardType(c)) && !c.isPlaceholder);
  if (pool.length === 0) return;
  const picked = shuffle([...pool]).slice(0, count);
  for (const tmpl of picked) {
    state.deck.push({ ...makeInstance(tmpl), isGenerated: true });
  }
  shuffle(state.deck);
}

// ── Win condition ─────────────────────────────────────────────────────────────

/**
 * @returns {'A'|'B'|'DRAW'|null}  strana výherce, nebo null = pokračuj
 * @param {object} stateA
 * @param {object} stateB
 * @param {number} winTargetA – hrad A musí dosáhnout ≥ teto hodnoty (default 70, s extra_castle nebo soupeřovým iron_bastion 75)
 * @param {number} winTargetB – hrad B musí dosáhnout ≥ teto hodnoty
 */
function checkWin(stateA, stateB, winTargetA = 60, winTargetB = 60) {
  const aDead  = stateA.castleHP <= 0;
  const bDead  = stateB.castleHP <= 0;
  const aBuilt = stateA.castleHP >= winTargetA;
  const bBuilt = stateB.castleHP >= winTargetB;

  if (aDead && bDead) return 'DRAW_BOTH_DEAD';
  if (aDead)   return 'B';
  if (bDead)   return 'A';
  if (aBuilt && bBuilt) return 'DRAW';
  if (aBuilt)  return 'A';
  if (bBuilt)  return 'B';
  return null;
}

/** Porovná hrady (při oboustranném přeskočení s prázdnými balíčky). */
function resolveByHp(stateA, stateB) {
  if (stateA.castleHP > stateB.castleHP) return 'A';
  if (stateB.castleHP > stateA.castleHP) return 'B';
  return 'DRAW';
}

/**
 * Transformuje ShapeShift karty v ruce v náhodné karty z pool.
 *
 * @param {boolean} [onlyNew=false]  true  = transformuj POUZE netransformované karty
 *                                          (mají stále ShapeShift efekt; vhodné pro líz uprostřed tahu).
 *                                   false = transformuj VŠECHNY instance (normální použití na začátku tahu).
 *
 * Volá se na začátku každého tahu (onlyNew=false) a po každém lízu uprostřed tahu (onlyNew=true).
 * Původní instance ID je zachováno, aby klientský stav nerekrekoval slot.
 */
/** true = karta je (nebo byla) Shapeshifter – trackovano přes baseId i efekty */
function isShapeShifterInstance(card) {
  return card.baseId === 'C34' ||
         (card.effects && card.effects.some(fx => fx.type === 'ShapeShift'));
}

function transformShapeShifters(hand, cardPool, onlyNew = false) {
  const validPool = cardPool.filter(c => !c.effects.some(fx => fx.type === 'ShapeShift') && !c.isPlaceholder);
  if (validPool.length === 0) return;
  for (let i = 0; i < hand.length; i++) {
    const shouldTransform = onlyNew
      ? (hand[i].effects && hand[i].effects.some(fx => fx.type === 'ShapeShift'))  // jen nové
      : isShapeShifterInstance(hand[i]);                                             // všechny
    if (shouldTransform) {
      const tmpl = validPool[Math.floor(Math.random() * validPool.length)];
      // baseId = 'C34' zachováme → příští kolo se znovu transformuje
      // displayBaseId = ID šablony → klient zobrazí správnou kartu, ne původní Shapeshifter
      hand[i] = { ...tmpl, id: hand[i].id, baseId: 'C34', displayBaseId: tmpl.id, morphKind: 'shape',
        costModifier: hand[i].costModifier || 0, isGenerated: hand[i].isGenerated };
    }
  }
}

/**
 * Efekty karty při zahrání s trvalým posílením útoku (state.cardAttackBoost, Lich → Kostlivci):
 * první AttackPlayer dostane bonus. Klient: Card.playEffects (GameLogic.kt).
 */
function playEffects(card, state) {
  const base = String(card.id || '').split('_')[0];
  const lich = base === SKELETON_ID ? (state.auras || []).filter(a => a.kind === 'LICH' && a.turnsLeft > 0).reduce((n, a) => n + (a.amount || 0), 0) : 0;
  const b = ((state.cardAttackBoost || {})[base] || 0) + lich;
  if (!b) return card.effects;
  let done = false;
  return card.effects.map(fx => {
    if (!done && fx.type === 'AttackPlayer') { done = true; return { ...fx, amount: (fx.amount || 0) + b }; }
    return fx;
  });
}

module.exports = {
  playEffects,
  MAX_CASTLE,
  MAX_RESOURCE,
  createPlayerState, generateResources, drawCards,
  explodeCount, isWarded, addAura, attackBonus, perCardGains, cursePower, convertResource, applyAuraTicks, AURA_SOURCE, CURSE_AURAS, mineBlockedTurns, auraExtraDraw, expireAuras, undoTurnBonus,
  stealableAuras, isAuraCard, curseCardPool, castChoices, castChosenAura,
  checkCondition, isUniqueDeck, deriveCardType, applyEffects,
  applyPassiveAbilities, checkWin, resolveByHp,
  transformShapeShifters
};
