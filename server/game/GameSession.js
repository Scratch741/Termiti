'use strict';
/**
 * GameSession – server-side game instance.
 * Manages one complete game between two WebSocket clients.
 */
const {
  CARD_MAP, ALL_CARDS, isPileJunk, makeInstance, balancedDeck, superBalancedDeck, buildDeckFromIds, shuffle
} = require('./cards');
const {
  MAX_RESOURCE, MAX_CASTLE,
  createPlayerState, generateResources, drawCards, perCardGains, convertResource, applyAuraTicks, cursePower, AURA_SOURCE, CURSE_AURAS, mineBlockedTurns, auraExtraDraw, expireAuras, undoTurnBonus,
  stealableAuras, addAura, isAuraCard, curseCardPool, castChoices, castChosenAura,
  applyEffects, playEffects, deriveCardType, applyPassiveAbilities, checkWin, resolveByHp,
  transformShapeShifters, checkCondition, isUniqueDeck, attackBonus, explodeCount,
} = require('./engine');

/** Síla aur podle druhu (kola a hodnota) – pro porovnání před kartou a po ní. */
const auraPower   = p => new Map((p.auras || []).map(a => [a.kind, a.turnsLeft * 1000 + (a.amount || 0)]));
const gainedAuras = (p, before) => (p.auras || []).filter(a => a.turnsLeft * 1000 + (a.amount || 0) > (before.get(a.kind) || 0)).map(a => a.kind);

const DECISION_TYPES = new Set(['DecisionStealAura', 'DecisionCastAura', 'DecisionChooseEffect', 'DecisionDiscardCopies', 'DecisionDispelAura', 'DecisionBurnOpponent', 'DecisionChooseType', 'DecisionFromDiscard', 'DecisionFromDeck', 'DecisionDrawFromDeck', 'DecisionMine', 'SmartJoker', 'PeekAndStealHand', 'DecisionChooseResource', 'DecisionConvertResource']);
const RES_TYPES = ['MAGIC', 'ATTACK', 'STONES', 'CHAOS'];
// Počítadlo pro jedinečná ID kopií a ukradených karet (Date.now() samo se mohlo opakovat).
let _genCounter = 0;

/**
 * Jméno, cena, surovina a rarita karty pro zprávy klientovi. Klient, který kartu nezná
 * (starší verze než server), z nich sestaví zástupnou kartu místo toho, aby ji vynechal.
 */
function cardFace(c) {
  return { name: c.name, cost: c.cost, costType: c.costType, rarity: c.rarity, isCombo: !!c.isCombo };
}

/**
 * Ohodnotí vhodnost karty pro aktuální herní situaci.
 * Vyšší skóre = karta se lépe hodí do situace.
 * @param {Object} card       - karta (šablona z ALL_CARDS)
 * @param {Object} self       - stav hrajícího hráče
 * @param {Object} opp        - stav soupeře
 * @param {number} winTarget  - cílové HP hradu hráče
 * @returns {number}
 */
function _scoreCardForSituation(card, self, opp, winTarget = 70) {
  let score = 0;
  const selfHpMissing = Math.max(1, winTarget - self.castleHP);
  const oppHpLeft     = Math.max(1, opp.castleHP);
  const resources     = self.resources || {};
  const mines         = self.mines || {};

  const oppWall = Math.max(0, opp.wallHP || 0);
  const xValue  = (resources[card.costType] || 0);

  // Podmíněné efekty, jejichž podmínka teď platí, se počítají jako běžné (port z AiDecisions.kt).
  const flatten = (effects, depth = 0) => (effects || []).flatMap(fx =>
    fx.type === 'ConditionalEffect' && depth < 3
      ? (checkCondition(fx.condition, self, opp) ? flatten([fx.effect], depth + 1) : [])
      : [fx]);
  // Dynamické útoky (Živá hradba, Nekromant) jako obyčejný útok podle stavu hrajícího
  const plain = fx => fx.type === 'WallStrike' ? { type: 'AttackPlayer', amount: self.wallHP || 0 }
    : fx.type === 'AttackPerDiscard' ? { type: 'AttackPlayer', amount: (fx.base || 0) + Math.floor(((self.discardPile || []).length + 1) / Math.max(1, fx.every || 1)) * (fx.perCard || 1) }
    : fx;
  const effects = flatten(card.effects).map(plain);

  // Výherní karta: 200, mezi více výherními levnější a kombo (stejně jako AiDecisions.kt)
  const winScore = 200 - Math.max(0, (card.cost || 0) + (card.costModifier || 0)) * 0.1 + (card.isCombo ? 0.05 : 0);

  // Vyhrává karta TEĎ? Poškození se sčítá přes VŠECHNY efekty karty, ne po jednom –
  // Chaotický drak (hráč 15 + hrad 12) zabije soupeře s 21 hradem a bez hradeb až součtem.
  // Dřív se každý efekt porovnával se soupeřovým hradem zvlášť a žolík pak drakovi dal
  // nízké skóre (stejná oprava jako scoreCardForSituation v AiDecisions.kt).
  let wallLeft  = oppWall;
  let castleDmg = 0;
  for (const fx of effects) {
    switch (fx.type) {
      case 'AttackWall':          wallLeft = Math.max(0, wallLeft - (fx.amount || 0)); break;
      case 'AttackCastle':
      case 'StealCastle':         castleDmg += fx.amount || 0; break;
      case 'XScaledAttackCastle': castleDmg += xValue / (fx.divisor || 2); break;
      case 'AttackPlayer': {
        const amt = fx.amount || 0;
        castleDmg += Math.max(0, amt - wallLeft);
        wallLeft = Math.max(0, wallLeft - amt);
        break;
      }
      case 'XScaledAttackPlayer': {
        const amt = xValue / (fx.divisor || 2);
        castleDmg += Math.max(0, amt - wallLeft);
        wallLeft = Math.max(0, wallLeft - amt);
        break;
      }
    }
  }
  if (castleDmg >= oppHpLeft) return winScore;

  // Dostaví karta hrad rovnou na vítěznou výšku?
  const buildTotal = effects.reduce((sum, fx) => {
    switch (fx.type) {
      case 'BuildCastle':         return sum + (fx.amount || 0);
      case 'ConvertWallToCastle': return sum + (self.wallHP || 0);
      case 'ResetCastleWall':     return sum + (self.startCastle - self.castleHP);
      case 'XScaledBuildCastle':  return sum + xValue / (fx.divisor || 2);
      default:                    return sum;
    }
  }, 0);
  if (buildTotal >= selfHpMissing) return winScore;

  // Váhy stejné jako scoreCardForSituation v AiDecisions.kt (body za jeden bod efektu,
  // jedno měřítko pro hrad, hradby, poškození i suroviny).
  const danger    = 1 + Math.max(0, 30 - self.castleHP) / 30;
  const progress  = Math.min(1, Math.max(0, self.castleHP / winTarget));
  const buildPt   = (2 + progress) * danger;
  const dmgPt     = 2 + Math.min(1, Math.max(0, 1 - oppHpLeft / winTarget));
  const wallPt    = 1.5 * danger;
  const oppWallPt = 1.5;
  let wallNow = oppWall;

  for (const fx of effects) {
    const amount = fx.amount || 0;
    switch (fx.type) {
      case 'AttackPlayer': {
        const absorbed = Math.min(amount, wallNow);
        wallNow -= absorbed;
        score += (amount - absorbed) * dmgPt + absorbed * oppWallPt;
        break;
      }
      case 'AttackCastle':        score += amount * dmgPt; break;
      case 'XScaledAttackPlayer': {
        const dmg = xValue / (fx.divisor || 2);
        const absorbed = Math.min(dmg, wallNow);
        wallNow -= absorbed;
        score += (dmg - absorbed) * dmgPt + absorbed * oppWallPt;
        break;
      }
      case 'XScaledAttackCastle': score += xValue / (fx.divisor || 2) * dmgPt; break;
      case 'XScaledBuildCastle':  score += xValue / (fx.divisor || 2) * buildPt; break;
      case 'AttackWall': {
        const hit = Math.min(amount, wallNow);
        wallNow -= hit;
        score += hit * oppWallPt;
        break;
      }
      case 'BuildCastle':         score += amount * buildPt; break;
      case 'ResetCastleWall':     score += (self.startCastle - self.castleHP) * buildPt + (self.startWall - (self.wallHP || 0)) * wallPt; break;
      case 'ConvertWallToCastle': score += (self.wallHP || 0) * (buildPt - wallPt); break;
      case 'BuildWall': {
        if (amount < 0) { score -= Math.min(-amount, self.wallHP || 0) * wallPt; break; }
        const effective = Math.max(0, Math.min(amount, (self.maxWall || 40) - (self.wallHP || 0)));
        score += effective * wallPt;
        break;
      }
      case 'AddMine': {
        const mine = Math.max(1, mines[fx.resType] || 1);
        score += 20 / mine;
        break;
      }
      case 'AddResource': {
        const res = resources[fx.resType] || 0;
        score += amount * (res < 3 ? 1.5 : 1);
        break;
      }
      case 'StealResource':  score += amount * 1.5; break;
      case 'DrainResource':  score += amount * 0.8; break;
      case 'DecisionChooseResource':
        if (fx.drain) score += Math.max(0, ...(fx.options || []).map(o => Math.min(o.amount, (opp.resources || {})[o.resType] || 0))) * 0.8;
        break;
      case 'Breakthrough':   if (castleDmg > 0) score += (fx.draw || 1) * 8 + 4; break;
      case 'DrawCard':       score += (fx.count || 1) * 8; break;
      case 'StealCastle':    score += amount * (dmgPt + buildPt); break;
      case 'DestroyMine':    score += 10; break;
      case 'StealCard':
        score += 12;
        break;
      case 'BurnCard':
        score += 8;
        break;
      case 'BoostCardAttack':  // Lich: posílí Kostlivce v ruce/balíčku i ty, co teprve přijdou
        score += amount * 4;
        break;
      default:
        score += 2;
    }
  }
  // Ve fallback (žádná dostupná karta): preferuj tu nejblíže k dostupnosti
  const res = resources[card.costType] || 0;
  const effectiveCost = Math.max(0, (card.cost || 0) + (card.costModifier || 0));
  const deficit = Math.max(0, effectiveCost - res);
  if (deficit > 0) score -= deficit * 5;  // penalizace za každý chybějící zdroj
  return score;
}

const { ratingSystem } = require('./RatingSystem');
const { GameLogger, compactState } = require('./GameLogger');

const MULLIGAN_HAND_SIZE    = 4;
const MULLIGAN_TIMEOUT_MS   = 35_000;   // 35 s na mulligan (VS intro ukusuje ~4 s); po vypršení auto-skip
const TURN_HAND_DRAW        = 1;
const ROUND_LIMIT           = 60;       // po konci tohoto kola rozhodne vyšší hrad; stejně v aplikaci (GameState.kt)
const TURN_SECONDS          = 45;
const TIMEBANK_SECONDS      = 60;
const AWAY_TURN_SECONDS     = 15;       // tah odpojeného hráče, který už nějaký tah promeškal
const AWAY_MAX_MISSED       = 4;        // tolik propadlých tahů odpojeného = prohra
// Nový tah se začne odpočítávat, až klient hráče na tahu nahlásí TURN_READY (doběhly
// animace soupeřových karet, banner „Tvůj tah“ a tiky aur) – animace se do času tahu
// nepočítají. Pojistka pro starý / zaseklý klient: nejpozději po TURN_READY_MAX_MS.
const TURN_READY_MAX_MS     = 8_000;
// Min. rozestup mezi GAME_STATE zprávami DORUČENÝMI SOUPEŘI během combo řetězce
// (viz _sendStateBothPaced). Hráč sám hraje karty bez zpoždění – jde jen o to,
// aby soupeřův klient stihl vykreslit/zaregistrovat jednu odhalenou kartu, než
// dorazí další, když hráč zahraje 2+ combo karty rychle po sobě.
const REVEAL_MIN_INTERVAL_MS = 1000;

/**
 * Karta z výběru (Rozhodnutí, krádež) jde do ruky; když je plná, skončí v odkládacím balíčku.
 * Stejné pravidlo jako offline (PlayerState.takeCard) – dřív se tu vybraná karta při plné ruce ztratila.
 */
function takeCard(state, card) {
  (state.hand.length < (state.maxHandSize || 7) ? state.hand : state.discardPile).push(card);
}

// Zprávy v zápase: počet v seznamu, rozestup a nejvyšší počet za minutu (stejně v OnlineLobbyViewModel.kt)
const EMOTES = 6, EMOTE_GAP_MS = 5_000, EMOTE_MAX = 3, EMOTE_WINDOW_MS = 60_000;

class GameSession {

  /**
   * @param {string}    gameId
   * @param {WebSocket} wsA
   * @param {string}    nameA
   * @param {WebSocket} wsB
   * @param {string}    nameB
   * @param {string[]|null} deckIdsA  – 30 base ID karet pro hráče A (null = náhodný)
   * @param {string[]|null} deckIdsB  – 30 base ID karet pro hráče B (null = náhodný)
   * @param {Function|null} onEnd     – callback(gameId) volaný při ukončení hry
   * @param {string}  castleSkinA/B  – kosmetický skin hradu (pro GAME_STATE.oppState, viz reconnect)
   * @param {string}  wallSkinA/B    – kosmetický skin hradby (pro GAME_STATE.oppState, viz reconnect)
   * @param {string}  background     – pozadí bojiště, vybrané JEDNOU serverem při matchmakingu,
   *                                   stejné pro oba hráče (viz pickBattleBackground() v server.js)
   */
  constructor(gameId, wsA, nameA, wsB, nameB, deckIdsA = null, deckIdsB = null, onEnd = null, mode = 'normal', abilitiesA = [], abilitiesB = [], deviceIdA = null, deviceIdB = null,
    castleSkinA = 'castle_player', wallSkinA = 'wall_player', castleSkinB = 'castle_player', wallSkinB = 'wall_player', background = 'castle_background') {
    this.gameId = gameId;
    this.onEnd  = onEnd;
    this.mode   = mode;   // 'normal' | 'super_random'
    this.friendly = false;   // výzva mezi přáteli: bez ratingu (nastaví server.js)

    this.ws        = { A: wsA,       B: wsB       };
    this.name      = { A: nameA,     B: nameB     };
    this.deviceId  = { A: deviceIdA, B: deviceIdB };
    this.deckIds   = { A: deckIdsA,  B: deckIdsB  };
    this.abilities = { A: abilitiesA, B: abilitiesB };
    // Kosmetika hráčů – server ji "trackuje" po celou dobu zápasu (ne jen v MATCH_FOUND),
    // aby ji GAME_STATE mohl dodat i při rekonstrukci matchInfo po restartu appky (reconnect).
    this.castleSkin = { A: castleSkinA, B: castleSkinB };
    this.wallSkin   = { A: wallSkinA,   B: wallSkinB   };
    this.background = background;

    // Game state
    this.state     = { A: null, B: null };
    this.phase     = 'mulligan';         // 'mulligan' | 'playing' | 'ended'
    this.activeSide = 'A';               // whose turn it is
    this.turnNumber = 0;

    // Mulligan tracking
    this.mulliganDone    = { A: false, B: false };
    this._mulliganTimers = { A: null, B: null };
    this._mulliganStartedAt = null;   // pro výpočet zbývajícího času při reconnectu

    // Quick-draw tracking (1 extra card on first turn, not in mulligan)
    this.quickDrawApplied = { A: false, B: false };

    // Empty-deck skip tracking: hra skončí až oba hráči přeskočí tah s prázdnými balíčky
    this.skippedEmptyDeck = { A: false, B: false };
    // Hráč v tomto tahu zahrál/odhodil kartu → jeho SKIP_TURN se nepočítá jako
    // pasivní přeskočení (klient posílá SKIP_TURN vždy, když jsou balíčky prázdné,
    // i po zahrání combo karet – bez tohoto by hra skončila předčasně).
    this.actedThisTurn = { A: false, B: false };
    // Zahození karty NEukončuje tah, ale je povolené jen 1× za kolo.
    this.discardUsedThisTurn = { A: false, B: false };
    // Fronta GAME_STATE zpráv čekajících na doručení SOUPEŘI s odstupem
    // REVEAL_MIN_INTERVAL_MS (viz _sendStateBothPaced/_queueRevealFor).
    // _revealTimer[side] != null ⇔ právě běží odstup po poslední doručené zprávě.
    this._revealQueue = { A: [], B: [] };
    this._revealTimer = { A: null, B: null };

    // Last played/discarded card (sent to both clients so they can animate it)
    this.lastPlayedCard    = null;
    this.lastPlayedAction  = null;  // 'PLAYED' | 'DISCARDED' | 'BURNED' | 'STOLEN'
    this.lastPlayedBySide  = null;
    this.lastPlayedCardIdx = null;  // index v ruce před zahráním

    // Timer
    this.timebank          = { A: TIMEBANK_SECONDS, B: TIMEBANK_SECONDS };
    this.turnStartedAt     = 0;   // kdy začal aktuální tah (fáze 1)
    this.timebankStartedAt = null; // null = ve fázi tahu; timestamp = ve fázi timebanku
    this.emotes            = { A: [], B: [] };   // časy poslaných zpráv (limit proti spamu)
    this.handFocus         = { A: { idx: -1 }, B: { idx: -1 } }; // karta v ruce, které se hráč dotýká (pořadí)
    this.turnPaused        = false; // nový tah čeká na TURN_READY (odpočet stojí)
    this._readyTimer       = null;
    this._turnTimer        = null;
    this._away             = new Set(); // odpojení hráči (čeká se na návrat)
    this.missedTurns       = { A: 0, B: 0 }; // tahy, které odpojenému propadly (vynuluje je jakákoli akce)
    this._shortTurn        = false;     // běží zkrácený tah odpojeného
    this.endReason         = null;      // 'AWAY' = prohra kvůli odpojení

    // Log of last actions (sent to both clients each state push)
    this.lastLog = [];
    // Per-side private log (sent only to that player – hides decision choices from opponent)
    this.privateLog = { A: [], B: [] };

    // Strukturovaný server-side log (soubor na disk)
    this._logger = new GameLogger(gameId);

    // Pending Decision state (set while waiting for DECISION_RESPONSE from client)
    this.pendingDecision      = null;  // { side, effect, isCombo, options }
    this._decisionTimer       = null;
    this._decisionStartedAt   = null;  // timestamp kdy byl odeslán DECISION_REQUEST
    this._decisionTurnPhaseMs = null;  // zbývající ms ve fázi kola v tom okamžiku (bez timebanku)
  }

  // ── Start ──────────────────────────────────────────────────────────────────

  start() {
    // Build decks – vlastní balíček pokud poslaný, jinak náhodný
    console.log(`[GameSession] ${this.name.A} deckIds: ${this.deckIds.A ? `${this.deckIds.A.length} karet` : 'náhodný'}`);
    console.log(`[GameSession] ${this.name.B} deckIds: ${this.deckIds.B ? `${this.deckIds.B.length} karet` : 'náhodný'}`);
    // super_random: oba hráči mají STEJNÉ složení balíčku, ale KAŽDÝ své vlastní
    // nezávislé instance karet s unikátním id.
    // Dřív se sdílel jeden balíček přes [...sharedSuperDeck] – to je jen MĚLKÁ kopie
    // pole, takže oba hráči drželi TYTÉŽ objekty karet se stejným id. Když pak jeden
    // ukradl kartu druhému (Telekineze/StealCard), dostaly se do jedné ruky dvě karty
    // se stejným id → duplicitní klíč v LazyRow ruky = pád UI. (Navíc by se sdílené
    // objekty navzájem mutovaly – costModifier, morph, isGenerated…)
    const sharedSuperDeck = this.mode === 'super_random' ? superBalancedDeck() : null;
    const buildDeck = (ids) => {
      if (sharedSuperDeck) {
        // Re-instancuj stejné složení → každý hráč vlastní karty s unikátním id.
        return shuffle(sharedSuperDeck.map(c => makeInstance(CARD_MAP.get(c.baseId) || c)));
      }
      return ids ? buildDeckFromIds(ids) : balancedDeck();
    };
    const deckA = buildDeck(this.deckIds.A);
    const deckB = buildDeck(this.deckIds.B);
    const counts = deck => deck.reduce((o, c) => { o[c.baseId] = (o[c.baseId] || 0) + 1; return o; }, {});
    if (!sharedSuperDeck) this._loggedDecks = { A: counts(deckA), B: counts(deckB) };   // pro export ze záznamu

    // Constructed ('normal'): start hradu 50 a cíl 100 – k výhře je to 50 bořením
    // i stavbou a hra po slabším dobírání neskončí za 2 kola (stejně jako offline,
    // CONSTRUCTED_START_CASTLE / CONSTRUCTED_WIN_TARGET v PlayerState.kt).
    // super_random zůstává na 30 / 70 (kvótovaný balíček, ověřená balance).
    const constructed = this.mode !== 'super_random';
    const startCastle = constructed ? 50 : 30;
    const baseTarget  = constructed ? 100 : 70;
    // Strop hradeb: 40 ve všech módech (klient MAX_WALL).
    const maxWall     = 40;
    this.state.A = createPlayerState(deckA, startCastle, maxWall);
    this.state.B = createPlayerState(deckB, startCastle, maxWall);

    // Aplikuj pasivní schopnosti na startovní stav (před rozdáním karet)
    applyPassiveAbilities(this.state.A, this.abilities.A);
    applyPassiveAbilities(this.state.B, this.abilities.B);

    // Vítězný cíl hradu (základ 100 constructed / 70 super_random):
    //   extra_castle  → vlastní cíl +5 (výměna za 5 HP navíc při startu)
    //   iron_bastion  → soupeřův cíl +5 (soupeř musí postavit více)
    // Obě schopnosti NESTACKUJÍ – navíc je vždy jen +5, ne +10.
    this.winTarget = {
      A: baseTarget + ((this.abilities.A.includes('extra_castle') || this.abilities.B.includes('iron_bastion')) ? 5 : 0),
      B: baseTarget + ((this.abilities.B.includes('extra_castle') || this.abilities.A.includes('iron_bastion')) ? 5 : 0)
    };

    // Deal opening hands
    drawCards(this.state.A, MULLIGAN_HAND_SIZE);
    drawCards(this.state.B, MULLIGAN_HAND_SIZE);

    // Pick who goes first (already decided in matchmaking, side A = first player)
    this.activeSide = 'A';

    // Notify both clients
    this._mulliganStartedAt = Date.now();
    for (const s of ['A', 'B']) this._send(s, { type: 'GAME_MULLIGAN', hand: this._serializeHand(s), timeoutMs: MULLIGAN_TIMEOUT_MS, start: this._startInfo(s) });

    // Auto-confirm after timeout if player hasn't responded
    for (const side of ['A', 'B']) {
      this._mulliganTimers[side] = setTimeout(() => {
        if (this.phase !== 'mulligan' || this.mulliganDone[side]) return;
        console.log(`[Mulligan ${this.gameId}] Timeout pro ${this.name[side]}(${side}) – auto-skip`);
        this.handleMulligan(side, []);
      }, MULLIGAN_TIMEOUT_MS);
    }
  }

  /** Hrady a hradby na začátku hry – bojiště je vidět už pod výměnou karet, dřív než přijde první GAME_STATE. */
  _startInfo(side) {
    const opp = side === 'A' ? 'B' : 'A';
    return {
      myCastle: this.state[side].castleHP, myWall: this.state[side].wallHP, myTarget: this.winTarget[side],
      oppCastle: this.state[opp].castleHP, oppWall: this.state[opp].wallHP, oppTarget: this.winTarget[opp]
    };
  }

  // ── Mulligan ───────────────────────────────────────────────────────────────

  /**
   * @param {'A'|'B'} side
   * @param {string[]} returnIds  – instance IDs the player wants to swap back
   */
  handleMulligan(side, returnIds) {
    console.log(`[Mulligan ${this.gameId}] ${this.name[side]}(${side}) odeslal – phase=${this.phase} doneA=${this.mulliganDone.A} doneB=${this.mulliganDone.B}`);
    if (this.phase !== 'mulligan') { console.log(`[Mulligan ${this.gameId}] BLOKOVÁNO – phase není mulligan`); return; }
    if (this.mulliganDone[side])   { console.log(`[Mulligan ${this.gameId}] BLOKOVÁNO – ${side} už odeslal`);  return; }

    // Zruš mulligan timer pro tuto stranu
    if (this._mulliganTimers[side]) { clearTimeout(this._mulliganTimers[side]); this._mulliganTimers[side] = null; }

    const ps = this.state[side];

    if (returnIds && returnIds.length > 0) {
      // Odděl vrácené a ponechané karty. `freedSlots` = pozice, které se
      // výměnou uvolnily; náhrady půjdou přesně tam, aby ponechané karty
      // nepřeskakovaly doleva (klient by ukázal teleport ještě před dolíznutím).
      const kept       = [];
      const returned   = [];
      const freedSlots = [];
      ps.hand.forEach((card, i) => {
        if (returnIds.includes(card.id)) { returned.push(card); freedSlots.push(i); }
        else kept.push(card);
      });
      ps.hand = kept.slice();

      // Lízni náhrady DŘÍV než vrácené karty dáš zpět do balíčku
      // → hráč nemůže dostat zpět přesně ty samé instance
      const keptCount = ps.hand.length;
      drawCards(ps, returned.length);
      const keptOnly = ps.hand.slice(0, keptCount);
      const drawn    = ps.hand.slice(keptCount);

      // Slož ruku zpět s náhradami v uvolněných slotech
      const rebuilt = [];
      let ki = 0, di = 0;
      for (let i = 0; i < keptOnly.length + drawn.length; i++) {
        if (freedSlots.includes(i) && di < drawn.length) rebuilt.push(drawn[di++]);
        else if (ki < keptOnly.length)                   rebuilt.push(keptOnly[ki++]);
        else if (di < drawn.length)                      rebuilt.push(drawn[di++]);
      }
      ps.hand = rebuilt;

      // Teď vrácené karty zamíchej do balíčku
      for (const c of returned) ps.deck.push(c);
      shuffle(ps.deck);
    }

    this.mulliganDone[side] = true;
    this._logger.logMulligan(side, returnIds ? returnIds.length : 0);

    // Acknowledge to the submitting player
    this._send(side, {
      type: 'MULLIGAN_OK',
      hand: this._serializeHand(side)
    });

    // Vždy notifikuj druhého hráče o potvrzení
    const other = side === 'A' ? 'B' : 'A';
    this._send(other, { type: 'OPPONENT_MULLIGAN_DONE' });

    // If both done → start game
    if (this.mulliganDone.A && this.mulliganDone.B) {
      // Pošli OPPONENT_MULLIGAN_DONE i tomu, kdo právě potvrdil (= druhý potvrzovatel),
      // aby měl klient spolehlivý signál pro watchdog recovery před příchodem GAME_STATE
      this._send(side, { type: 'OPPONENT_MULLIGAN_DONE' });
      console.log(`[Mulligan ${this.gameId}] Oba hráči hotovi → startGame`);
      this._startGame();
    } else {
      console.log(`[Mulligan ${this.gameId}] Čekám na ${other} → OPPONENT_MULLIGAN_DONE → ${this.name[other]}`);
    }
  }

  // ── Game start ─────────────────────────────────────────────────────────────

  _startGame() {
    this.phase      = 'playing';
    this.turnNumber = 1;

    // First player gets resources but NO extra draw
    generateResources(this.state[this.activeSide]);

    // quick_draw: hráč A (jde první) dostane 1 kartu navíc na začátku svého 1. tahu
    if (this.abilities[this.activeSide].includes('quick_draw') && !this.quickDrawApplied[this.activeSide]) {
      this.quickDrawApplied[this.activeSide] = true;
      drawCards(this.state[this.activeSide], 1);
    }

    // Transformuj shapeshiftery pro oba hráče před prvním tahem
    // (_advanceTurn to dělá automaticky od 2. tahu, ale první tah hráče A by bez toho byl netransformovaný)
    transformShapeShifters(this.state.A.hand, ALL_CARDS);
    transformShapeShifters(this.state.B.hand, ALL_CARDS);

    this._log(`Hra začala. Na tahu: ${this.name[this.activeSide]}`);

    this._logger.logStart({
      nameA:      this.name.A,      nameB:      this.name.B,
      deviceIdA:  this.deviceId.A,  deviceIdB:  this.deviceId.B,
      abilitiesA: this.abilities.A, abilitiesB: this.abilities.B,
      deckA:      this._loggedDecks?.A, deckB: this._loggedDecks?.B,
      mode:       this.mode,
      winTargetA: this.winTarget.A, winTargetB: this.winTarget.B,
      background: this.background, lookA: this._lookOf('A'), lookB: this._lookOf('B')
    });

    this._startTurnTimerWhenReady();  // nejdřív nastav stav časovače, pak pošli stav
    this._sendStateBoth();
  }

  /** Vzhled hráče do záznamu. Portrét zná jen MATCH_FOUND soupeře (starý klient posílá znak místo obrázku). */
  _lookOf(side) {
    const avatar = this.matchInfo?.[side === 'A' ? 'B' : 'A']?.opponentAvatar;
    return { avatar: /^player_icon_\d+$/.test(avatar) ? avatar : undefined, castle: this.castleSkin[side], wall: this.wallSkin[side] };
  }

  // ── Turn timer ─────────────────────────────────────────────────────────────
  //
  // Dvoufázové odpočítávání:
  //   Fáze 1 – kolo (TURN_SECONDS): hráč hraje zadarmo, timebank se nespotřebovává
  //   Fáze 2 – timebank hráče: pokud nevyprší → tah přeskočen
  //
  // Každý hráč má VLASTNÍ timebank (this.timebank[A/B]).
  // Při normálním zahrání karty / ukončení tahu se odečte jen čas strávený
  // v timebank fázi (elapsed - TURN_SECONDS).

  _startTurnTimer() {
    this._shortTurn = this._away.has(this.activeSide) && this.missedTurns[this.activeSide] > 0;
    this._resumeTurnTimer((this._shortTurn ? AWAY_TURN_SECONDS : TURN_SECONDS) * 1000);
  }

  /**
   * Spustí odpočet tahu se zadaným ZBÝVAJÍCÍM časem fáze tahu (ms).
   * _startTurnTimer() = plných TURN_SECONDS (začátek nového tahu).
   * Menší hodnota se používá při POKRAČOVÁNÍ tahu (combo karta, zahození,
   * vyřešené Rozhodnutí) – hráč nesmí dostat nových 15 s navíc.
   */
  _resumeTurnTimer(remainingTurnMs) {
    this._clearTurnTimer();
    const side             = this.activeSide;
    // turnStartedAt posunutý dozadu tak, aby _buildTimerFor hlásil přesně remainingTurnMs
    this.turnStartedAt     = Date.now() - (TURN_SECONDS * 1000 - remainingTurnMs);
    this.timebankStartedAt = null;   // začínáme ve fázi tahu

    // Fáze 1: zbytek času kola
    this._turnTimer = setTimeout(() => {
      if (this.activeSide !== side || this.phase !== 'playing') return;

      const bank = this.timebank[side];
      if (bank <= 0) {
        // Timebank prázdný → přeskoč okamžitě
        this._log(`${this.name[side]} vypršel čas – tah přeskočen.`);
        this._turnTimedOut(side);
        return;
      }

      // Fáze 2: začíná timebank tohoto hráče
      this.timebankStartedAt = Date.now();

      this._turnTimer = setTimeout(() => {
        if (this.activeSide !== side || this.phase !== 'playing') return;
        this.timebank[side]    = 0;
        this.timebankStartedAt = null;
        this._log(`${this.name[side]} vypršel čas i timebank – tah přeskočen.`);
        this._turnTimedOut(side);
      }, bank * 1000);

    }, remainingTurnMs);
  }

  /** Nový tah: odpočet stojí, dokud klient hráče na tahu nepošle TURN_READY (max. TURN_READY_MAX_MS). */
  _startTurnTimerWhenReady() {
    this._clearTurnTimer();
    this._clearReadyTimer();
    if (this._away.has(this.activeSide)) { this.turnPaused = false; this._startTurnTimer(); return; }
    this.turnPaused = true;
    const side = this.activeSide, turn = this.turnNumber;
    this._readyTimer = setTimeout(() => {
      this._readyTimer = null;
      if (this.activeSide === side && this.turnNumber === turn) this._turnReady(side);
    }, TURN_READY_MAX_MS);
  }

  _clearReadyTimer() {
    if (this._readyTimer) { clearTimeout(this._readyTimer); this._readyTimer = null; }
  }

  /** Hráč na tahu je připraven (nebo už hraje) → rozběhni odpočet a dej vědět oběma. */
  _turnReady(side) {
    if (!this.turnPaused || side !== this.activeSide || this.phase !== 'playing') return;
    this.turnPaused = false;
    this._clearReadyTimer();
    this._startTurnTimer();
    for (const s of ['A', 'B']) this._send(s, { type: 'TURN_TIMER', turnNumber: this.turnNumber, activeSide: this.activeSide, ...this._buildTimerFor(s) });
  }

  // ── Výpadek spojení (jako v Hearthstone) ───────────────────────────────────
  // Hra se nezastavuje: soupeř hraje dál a odpojenému běží jeho tah a po něm rezerva. Když nestihne ani tu,
  // tah propadne a každý další má jen AWAY_TURN_SECONDS. Po AWAY_MAX_MISSED propadlých tazích se mu rozpadne hrad a prohrává.

  playerAway(side) {
    this._away.add(side);
    if (this.phase === 'ended') return;
    this._sendAway(side);
    if (side === this.activeSide) this._turnReady(side);   // animace už nehlásí nikdo, tah běží hned
  }

  /** Řekne soupeři, že [side] je pryč a kolik tahů už promeškal. */
  _sendAway(side) {
    this._send(side === 'A' ? 'B' : 'A', { type: 'OPPONENT_AWAY', missed: this.missedTurns[side], maxMissed: AWAY_MAX_MISSED });
  }

  /** Hráči na tahu došel čas → další tah; odpojenému se propadlý tah počítá. */
  _turnTimedOut(side) {
    if (this._away.has(side)) {
      if (++this.missedTurns[side] >= AWAY_MAX_MISSED) {
        this._log(`${this.name[side]} se nevrátil – jeho hrad se rozpadl.`);
        this.state[side].castleHP = 0;
        this.endReason = 'AWAY';
        this._endGame(side === 'A' ? 'B' : 'A');
        return;
      }
      this._sendAway(side);
    }
    this._advanceTurn();
  }

  /** Návrat uprostřed zkráceného tahu: zbytek se doplní do plné délky (jednou za tah). */
  _extendShortTurn(side) {
    if (!this._shortTurn || this.phase !== 'playing' || side !== this.activeSide || !this._turnTimer || this.timebankStartedAt !== null) return;
    this._shortTurn = false;
    this._resumeTurnTimer(this._buildTimerFor(side).turnRemainingMs + (TURN_SECONDS - AWAY_TURN_SECONDS) * 1000);
    const opp = side === 'A' ? 'B' : 'A';
    this._flushRevealQueue(opp);
    this._send(opp, this._buildStateFor(opp));
  }

  _clearTurnTimer() {
    if (this._turnTimer) { clearTimeout(this._turnTimer); this._turnTimer = null; }
    this.timebankStartedAt = null;
  }

  _clearMulliganTimers() {
    for (const side of ['A', 'B']) {
      if (this._mulliganTimers[side]) { clearTimeout(this._mulliganTimers[side]); this._mulliganTimers[side] = null; }
    }
  }

  /**
   * Odečte spotřebovaný timebank aktivního hráče při jeho akci.
   * Voláno PŘED _clearTurnTimer().
   */
  _consumeTimebank(side) {
    if (this.timebankStartedAt === null) return;  // fáze tahu – timebank se nespotřebovává
    const bankUsed = Math.ceil((Date.now() - this.timebankStartedAt) / 1000);
    this.timebank[side] = Math.max(0, this.timebank[side] - bankUsed);
  }

  // ── Public: reconnect – pošli aktuální stav znovu ─────────────────────────

  resendStateTo(side, newWs) {
    this.ws[side] = newWs;
    this._away.delete(side);
    this._extendShortTurn(side);
    const away = side === 'A' ? 'B' : 'A';
    if (this._away.has(away) && this.phase !== 'ended') this._sendAway(away);   // mezitím vypadl i soupeř
    console.log(`[Reconnect ${this.gameId}] resendStateTo(${side}) phase=${this.phase} doneA=${this.mulliganDone.A} doneB=${this.mulliganDone.B}`);

    // Hra už skončila – hráč se reconnectoval poté, co mu GAME_OVER nedorazilo.
    // Pošleme mu finální stav + GAME_OVER znovu, aby odblokoval UI.
    if (this.phase === 'ended') {
      const w         = this._winner || 'DRAW';
      const winnerName = w === 'A' ? this.name.A : w === 'B' ? this.name.B : null;
      this._send(side, {
        type:        'GAME_OVER',
        winner:       w,
        winnerName,
        mode:         this.mode,
        youWin:       w === side,
        ratingChange: null,
        newRating:    null,
        ...this._statsAfter(side)
      });
      console.log(`[Reconnect ${this.gameId}] Hra skončila → posílám GAME_OVER znovu → ${side} (winner=${w})`);
      return;
    }

    if (this.phase === 'mulligan') {
      // Hotový mulligan se NEresetuje: dřív šlo odpojením a návratem vyměnit karty
      // podruhé, a protože se jeho časovač už nespustil, hra mohla v mulliganu uvíznout.
      // Klient dostane ruku s příznakem done → ukáže jen čekání na soupeře.
      // Nehotový mulligan dál hlídá původní časovač z _startMulligan.
      const mulliganElapsed   = this._mulliganStartedAt ? (Date.now() - this._mulliganStartedAt) : MULLIGAN_TIMEOUT_MS;
      const mulliganRemaining = Math.max(3000, MULLIGAN_TIMEOUT_MS - mulliganElapsed);
      this._send(side, { type: 'GAME_MULLIGAN', hand: this._serializeHand(side), timeoutMs: mulliganRemaining,
                         done: this.mulliganDone[side], start: this._startInfo(side) });
      // Pokud soupeř už svůj mulligan dokončil, informuj reconnectujícího hráče,
      // aby věděl, že stačí jen potvrdit svůj vlastní výběr.
      const other = side === 'A' ? 'B' : 'A';
      if (this.mulliganDone[other]) {
        console.log(`[Reconnect ${this.gameId}] ${other} už dokončil mulligan → posílám OPPONENT_MULLIGAN_DONE → ${side}`);
        this._send(side, { type: 'OPPONENT_MULLIGAN_DONE' });
      }
    } else if (this.phase === 'playing') {
      // Stavy čekající ve frontě jsou starší než ten aktuální → pošli je před ním,
      // ať po něm nedorazí a nepřepíšou ho.
      this._flushRevealQueue(side);
      this._send(side, this._buildStateFor(side));

      // Pokud čekáme na Decision odpověď od tohoto hráče, znovu pošli DECISION_REQUEST.
      // Klient ho při restartu appky neviděl – bez toho by neměl jak overlay zobrazit.
      if (this.pendingDecision && this.pendingDecision.side === side) {
        const pd      = this.pendingDecision;
        const effect  = pd.effect;
        // Zbývající čas = původní timeout mínus čas který už uplynul
        const totalDecisionMs = (this._decisionTurnPhaseMs || 0) + (this.timebank[side] * 1000);
        const elapsedMs       = this._decisionStartedAt ? (Date.now() - this._decisionStartedAt) : totalDecisionMs;
        const remainingMs     = Math.max(5000, totalDecisionMs - elapsedMs);
        console.log(`[Reconnect ${this.gameId}] Znovu posílám DECISION_REQUEST → ${side} (${effect.type}), remainingMs=${remainingMs}`);
        const reconnectMsg = this._decisionRequest(pd, remainingMs);
        this._send(side, reconnectMsg);
      }
    }
  }

  /** Nabídka výběru pro klienta – stejná při prvním poslání i po návratu do hry. */
  _decisionRequest(pd, timeoutMs) {
    const fx  = pd.effect;
    const msg = {
      type:       'DECISION_REQUEST',
      effectType: fx.type,
      cardType:   fx.cardType || null,
      picks:      fx.picks    || 4,
      curse:      !!fx.curse,        // DecisionCastAura: kletba na soupeře
      copies:     fx.copies   || 0,  // Kronikář věků
      options:    pd.options.map(c => ({
        id:           c.id,
        baseId:       c.baseId || c.id,
        name:         c.name,
        cost:         c.cost,
        costType:     c.costType,
        rarity:       c.rarity,
        costModifier: c.costModifier || 0,
        ...(c.auraTurns != null ? { auraTurns: c.auraTurns } : {}),
        ...(c.explodes != null ? { explodes: c.explodes } : {}),
        ...(c.auraAmount != null ? { auraAmount: c.auraAmount } : {})
      })),
      timeoutMs
    };
    if (fx.type === 'DecisionConvertResource') {
      msg.resourceOptions = pd.resourceOptions || [];
      msg.convertStep = pd.convertFrom ? 2 : 1;
      if (pd.convertFrom) { msg.convertFrom = pd.convertFrom; msg.picks = 3; }
    } else if (fx.type === 'DecisionChooseResource') {
      msg.resourceOptions = fx.options || [];
      msg.drain = !!fx.drain;
    }
    return msg;
  }

  // ── Action dispatcher ──────────────────────────────────────────────────────

  /**
   * Main entry point for client GAME_ACTION messages.
   * @param {'A'|'B'} side
   * @param {string}  action  – 'PLAY_CARD' | 'DISCARD_CARD' | 'END_TURN' | 'SKIP_TURN'
   * @param {object}  data    – action-specific payload
   */
  handleAction(side, action, data) {
    if (this.phase !== 'playing') {
      this._sendError(side, 'Hra není aktivní.');
      return;
    }

    // Klient doběhl animace začátku tahu → odpočet může běžet
    if (action === 'TURN_READY') {
      if (data.turn == null || data.turn === this.turnNumber) this._turnReady(side);
      return;
    }
    // Hráč se dotkl karty v ruce: soupeř uvidí vysunutý rub (jen pořadí, ne která karta to je).
    // Není to tah – nesmí hýbat odpočtem ani čekat na Rozhodnutí.
    if (action === 'HAND_FOCUS') {
      this._setHandFocus(side, this.state[side].hand.findIndex(c => c.id === data.cardId), data.mode);
      return;
    }
    // Předem daná zpráva soupeři; taky není tah
    if (action === 'EMOTE') { this._emote(side, data.id); return; }
    this.missedTurns[side] = 0;   // zase hraje
    // Hráč hraje dřív, než nahlásil připravenost → odpočet začíná teď
    if (this.turnPaused && side === this.activeSide) this._turnReady(side);

    // ── Čekáme na výběr Rozhodnutí ──────────────────────────────────────────
    if (this.pendingDecision) {
      if (action === 'DECISION_RESPONSE' && side === this.pendingDecision.side) {
        try { this._handleDecisionResponse(side, data); }
        finally { this._ensureTurnTimer(0); }
      } else if (side === this.pendingDecision.side) {
        this._sendError(side, 'Nejdříve vyber kartu (Rozhodnutí).');
      }
      return;
    }

    if (side !== this.activeSide) {
      this._sendError(side, 'Nejsi na tahu.');
      return;
    }

    // Zachyť zbývající čas PŘED vymazáním timeru – použijeme ho jako základ pro timeout Rozhodnutí.
    // Timeout = zbývající turn čas + zbývající timebank (resp. jen timebank pokud jsme v timebank fázi).
    const _now = Date.now();
    if (this.timebankStartedAt !== null) {
      // Jsme ve fázi timebanku → turn čas je pryč; zbývající čas bude jen z timebanku
      this._remainingTurnMsAtAction = 0;
    } else {
      // Jsme ve fázi kola → zbývající ms v tomto kole (bez Min5000 – přičteme timebank)
      this._remainingTurnMsAtAction = Math.max(0, TURN_SECONDS * 1000 - (_now - this.turnStartedAt));
    }

    this._consumeTimebank(side);  // odečti spotřebovaný timebank (pokud byl použit)
    this._clearTurnTimer();       // hráč reagoval – zastav odpočet

    try {
      switch (action) {
        case 'PLAY_CARD':    this._setHandFocus(side, -1, 'play'); this._handlePlayCard(side, data); break;
        case 'DISCARD_CARD': this._setHandFocus(side, -1, 'discard'); this._handleDiscardCard(side, data); break;
        case 'END_TURN':     this._handleEndTurn(side); break;
        case 'SKIP_TURN':    this._handleSkipTurn(side); break;
        default:
          this._sendError(side, `Neznámá akce: ${action}`);
      }
    } finally {
      this._ensureTurnTimer(this._remainingTurnMsAtAction);
    }
  }

  /**
   * Pořadí karty v ruce, které se hráč dotýká (-1 = žádné) → soupeři, jen při změně.
   * mode: 'look' = jen povytažená, 'play' / 'discard' = drží ji tam, kde by ji puštění zahrálo / zahodilo.
   * S idx -1 mode říká, že karta z ruky opravdu odešla (rub se nemá vracet).
   */
  _setHandFocus(side, idx, mode) {
    const m = mode === 'play' || mode === 'discard' ? mode : 'look';
    const cur = this.handFocus[side];
    if (cur.idx === idx && (idx < 0 || cur.mode === m)) return;
    this.handFocus[side] = { idx, mode: m };
    this._send(side === 'A' ? 'B' : 'A', { type: 'OPPONENT_FOCUS', idx, mode: m });
  }

  /** Zpráva z pevného seznamu (jen číslo, text má klient). Častější, než dovolují limity, se zahodí. */
  _emote(side, id) {
    if (!Number.isInteger(id) || id < 0 || id >= EMOTES) return;
    const now = Date.now(), sent = this.emotes[side] = this.emotes[side].filter(t => now - t < EMOTE_WINDOW_MS);
    if (sent.length >= EMOTE_MAX || now - (sent.at(-1) ?? -Infinity) < EMOTE_GAP_MS) return;
    sent.push(now);
    this._send(side === 'A' ? 'B' : 'A', { type: 'OPPONENT_EMOTE', id });
  }

  /**
   * Pojistka: běžící tah musí mít vždy odpočet. Odmítnutá akce (karta není v ruce, málo
   * surovin…) nebo výjimka při zpracování skončí dřív, než se odpočet zase rozběhne –
   * soupeř by pak čekal bez limitu. Pokračuje se jen se zbývajícím časem, nic navíc.
   */
  _ensureTurnTimer(remainingTurnMs) {
    if (this.phase !== 'playing' || this.pendingDecision || this.turnPaused || this._turnTimer) return;
    this._resumeTurnTimer(remainingTurnMs);
  }

  // ── Play card ──────────────────────────────────────────────────────────────

  _handlePlayCard(side, { cardId }) {
    const self = this.state[side];
    const opp  = this.state[side === 'A' ? 'B' : 'A'];

    // Find card in hand
    const cardIdx = self.hand.findIndex(c => c.id === cardId);
    if (cardIdx === -1) {
      this._sendError(side, 'Karta není v ruce.');
      return;
    }
    const card = self.hand[cardIdx];

    // Check resources – všechny typy (MAGIC, ATTACK, STONES, CHAOS) fungují stejně
    // X-kost karty spotřebují veškerý dostupný zdroj
    //
    // Klon (parita s offline updateCloneCards): platí se v surovině KOPÍROVANÉ
    // karty a cena = efektivní cena originálu +1 (+ případný costModifier na
    // Klonu samotném, např. Kletba cen). Bez zdroje (hráč ještě nic nezahrál)
    // platí Klon svou vlastní cenu. self.lastPlayedCard je tady ještě předchozí
    // vlastní karta – nastavuje se až po zahrání, tedy přesně zdroj kopie.
    const cloneSrc = (!card.isXCost
      && Array.isArray(card.effects) && card.effects.some(fx => fx.type === 'Clone'))
      ? self.lastPlayedCard : null;
    const res = cloneSrc ? cloneSrc.costType : card.costType;
    let xValue = 0;
    // effectiveCost = základní cena + costModifier, omezeno na 0–99
    const baseCost = cloneSrc
      ? Math.min(99, Math.max(0, (cloneSrc.cost || 0) + (cloneSrc.costModifier || 0))) + 1
      : (card.cost || 0);
    const effectiveCost = card.isXCost ? 0
      : Math.min(99, Math.max(0, baseCost + (card.costModifier || 0)));
    if (card.isXCost) {
      xValue = self.resources[res] || 0;
    } else {
      if (res && effectiveCost > 0 && (self.resources[res] || 0) < effectiveCost) {
        this._sendError(side, 'Nedostatek zdrojů.');
        return;
      }
    }
    // Karta je platná → příznaky až teď, odmítnutá akce hru nijak neovlivní (není to skip)
    this.skippedEmptyDeck[side] = false;
    this.actedThisTurn[side]    = true;
    // Snapshot zdrojů PŘED zaplacením – ConditionalEffect (ResourceAbove) se
    // vyhodnocuje proti tomuto stavu, aby karta mohla splnit vlastní podmínku.
    self._preCostResources = { ...self.resources };
    // Zaplatit až teď (X-kost = vynuluj, jinak odečti effectiveCost)
    if (card.isXCost) {
      self.resources[res] = 0;
    } else {
      if (res && effectiveCost > 0) self.resources[res] -= effectiveCost;
    }

    // Remove from hand → discard
    self.hand.splice(cardIdx, 1);
    self.discardPile.push(card);

    // Zapamatuj si zahranou kartu + index v ruce (před splice) pro zobrazení soupeři
    // baseId = skutečná karta (Shapeshifter/Zrcadlo/Klon) – klient zobrazí její jméno
    // displayBaseId = kopírovaná karta – klient může zobrazit její art (volitelně)
    this.lastPlayedCard    = { id: card.id, baseId: card.baseId, name: card.name,
                                displayBaseId: card.displayBaseId || null,
                                cost: card.cost, costType: card.costType, rarity: card.rarity,
                                isCombo: card.isCombo || false,
                                isGenerated: card.isGenerated || false,
                                costModifier: card.costModifier || 0,
                                playedAtTurn: this.turnNumber };
    this.lastPlayedAction  = 'PLAYED';
    this.lastPlayedBySide  = side;
    this.lastPlayedCardIdx = cardIdx;

    // Handle combo cards: apply effects only if isCombo check passes (always for now)
    // Nastav typ právě hrané karty před applyEffects – podmínka LastPlayedType to přečte
    // Zrcadlo, Klon a Měňavec mají typ karty, kterou právě jsou (jako offline updateMirrorCards / updateCloneCards)
    const isCopy   = t => card.effects.some(fx => fx.type === t);
    const typeCard = (isCopy('Mirror') && opp.lastPlayedCard) || (isCopy('Clone') && self.lastPlayedCard)
      || (card.displayBaseId && CARD_MAP.get(card.displayBaseId)) || card;
    const cardType = typeCard.displayBaseId && CARD_MAP.get(typeCard.displayBaseId)
      ? deriveCardType(CARD_MAP.get(typeCard.displayBaseId)) : deriveCardType(typeCard);
    self.lastPlayedType = cardType;

    // NextCardIsCombo: flag nastaven předchozí kartou → tato karta se chová jako combo (neukončí tah)
    let nextComboBoost = !!self.nextCardIsCombo;
    if (nextComboBoost) self.nextCardIsCombo = false;
    self.brokeThrough = false;
    // CloneNextPlayed: flag nastaven předchozí kartou → přidej kopie právě zahrané karty do balíčku
    // Další Chaotická replikace se nekopíruje (jinak by se množila sama); čeká se na první jinou kartu
    const cloneCount = (card.effects || []).some(f => f.type === 'CloneNextPlayed') ? 0 : self.cloneNextPlayed || 0;
    if (cloneCount > 0) {
      for (let i = 0; i < cloneCount; i++) {
        self.deck.push({ ...makeInstance(CARD_MAP.get(card.baseId) || card), isGenerated: true });
      }
      shuffle(self.deck);
      self.cloneNextPlayed = 0;
    }
    // DrawPerCardPlayed: efekty nastavené předchozími kartami → líz 1 za každý odpovídající filtr
    const drawCount = (self.drawCardOnPlay || []).filter(f => f === '' || f === cardType).length;
    for (let _dpc = 0; _dpc < drawCount; _dpc++) {
      const { burned: drawBurned, traps: drawTraps } = drawCards(self, 1, self.maxHandSize || 7);
      const oppSideForDrawBurn = side === 'A' ? 'B' : 'A';
      for (const bc of drawBurned) {
        this._send(side, { type: 'CARD_LOST', cardId: bc.id, baseId: bc.baseId || bc.id, ...cardFace(bc),
          action: 'BURNED', isGenerated: bc.isGenerated || false, ownCard: true, fromOverdraw: true });
        this._send(oppSideForDrawBurn, { type: 'CARD_LOST', cardId: bc.id, baseId: bc.baseId || bc.id, ...cardFace(bc),
          action: 'BURNED', isGenerated: bc.isGenerated || false, causedBySelf: true, fromOverdraw: true });
        this._log(`${this.name[side]} přetáhl – ${bc.name} shořela.`);
      }
      const _drawTrapOppSide = side === 'A' ? 'B' : 'A';
      for (const trap of drawTraps) {
        // POZOR: za past se NEposílá CARD_LOST pro samotnou "Bombu" (C37) –
        // ta je jen placeholder v balíčku kvůli cílenému odstranění (Likvidace).
        // Jako událost se hlásí výhradně exploze (C38) níž, jinak jedno líznutí
        // vypadá jako dvě spálené karty. Příčinu vysvětlí textová hláška.
        this._log(`${this.name[side]} lízl past – ${trap.name} vybuchla.`);
        const c38Tmpl2 = CARD_MAP.get('C38');
        if (c38Tmpl2) {
          const c38Inst2 = { ...makeInstance(c38Tmpl2), isGenerated: true };
          self.discardPile.push(c38Inst2);
          this._send(side,             { type: 'CARD_LOST', cardId: c38Inst2.id, baseId: c38Inst2.baseId || c38Inst2.id,
            action: 'BURNED', isGenerated: true, ownCard: true });
          this._send(_drawTrapOppSide, { type: 'CARD_LOST', cardId: c38Inst2.id, baseId: c38Inst2.baseId || c38Inst2.id,
            action: 'BURNED', isGenerated: true });
        }
      }
    }
    // GainResourcePerCardPlayed: přidej zdroje nastavené předchozí kartou (s filtrem typu)
    for (const grp of perCardGains(self)) {   // + aury Válečné bubny / zápal / Magický proud
      if (!grp.cardType || grp.cardType === cardType) {
        self.resources[grp.resType] = Math.min(MAX_RESOURCE, (self.resources[grp.resType] || 0) + grp.amount);
      }
    }
    // GainCastlePerCardPlayed: přidej HP hradu nastavené předchozí kartou (s filtrem typu)
    for (const gcpp of (self.gainCastlePerCardPlayed || [])) {
      if (!gcpp.cardType || gcpp.cardType === cardType) {
        self.castleHP = Math.min(MAX_CASTLE, self.castleHP + gcpp.amount);
      }
    }

    // ── Rozhodnutí: detekuj Decision efekt PŘED applyEffects ───────────────
    // Decision efekty jsou no-ops v engine.applyEffects; zpracováváme je zde.
    let decisionFx = card.effects.find(fx => DECISION_TYPES.has(fx.type));

    // Mirror/Klon: pokud kopírovaná karta obsahuje Decision efekt, propaguj ho sem.
    // Jinak by zůstal no-op a hráč by nedostal overlay na výběr.
    if (!decisionFx) {
      const mirrorFx = card.effects.find(fx => fx.type === 'Mirror');
      if (mirrorFx) {
        const mirrorSrc = opp.lastPlayedCard;
        if (mirrorSrc && mirrorSrc.effects) {
          decisionFx = mirrorSrc.effects.find(fx => DECISION_TYPES.has(fx.type)) || null;
        }
      }
      const cloneFx = card.effects.find(fx => fx.type === 'Clone');
      if (cloneFx) {
        const cloneSrc = self.lastPlayedCard;
        if (cloneSrc && cloneSrc.effects) {
          decisionFx = cloneSrc.effects.find(fx => DECISION_TYPES.has(fx.type)) || null;
        }
      }
    }

    const lostCards     = [];
    const selfLostCards = [];
    // Očista: které kletby na hrajícím zruší (do logu jako u offline poznámky)
    if (card.effects.some(fx => fx.type === 'CleanseCurses'))
      this.lastPlayedCard.cleansed = (self.auras || []).filter(a => CURSE_AURAS.has(a.kind)).map(a => a.kind);
    // Zrcadlo / Klon hrají efekty jiné karty (soupeřovy / mé poslední)
    const shownFx = [...card.effects,
      ...(card.effects.some(fx => fx.type === 'Mirror') && opp.lastPlayedCard ? opp.lastPlayedCard.effects || [] : []),
      ...(card.effects.some(fx => fx.type === 'Clone') && self.lastPlayedCard ? self.lastPlayedCard.effects || [] : [])];
    const hasFx = t => shownFx.some(fx => fx.type === t);
    // Hodnota, se kterou se karta hraje (závorka v popisu a poškození v logu) – vstup stejný jako v Card.withPlayedValue
    const pv = card.isXCost ? xValue : hasFx('AttackPerDiscard') ? self.discardPile.length
      : hasFx('WallStrike') ? self.wallHP : hasFx('MomentumAttack') ? (self.attackCardsThisTurn || 0) : null;
    if (pv !== null) { this.lastPlayedCard.pv = pv; this.lastPlayedCard.pvBonus = attackBonus(self); }
    const aurasBefore = [auraPower(self), auraPower(opp)];
    const handBefore  = new Set(self.hand.map(c => c.id));
    applyEffects(
      playEffects(card, self),
      self,
      opp,
      CARD_MAP,
      (c, action, overdraw) => lostCards.push({ card: c, action, overdraw: !!overdraw }),
      xValue,
      (c, action, overdraw) => selfLostCards.push({ card: c, action, overdraw: !!overdraw })
    );
    // Snapshot už není potřeba – vyčistit, aby neovlivnil další vyhodnocení
    delete self._preCostResources;
    // Do logu obou hráčů: seslané kletby, kletby z Prokleté brány a náhodně získané aury (na hráčích je oba vidí)
    const casts = gainedAuras(opp, aurasBefore[1]).filter(k => CURSE_AURAS.has(k) && AURA_SOURCE[k] !== card.baseId);
    const mine  = gainedAuras(self, aurasBefore[0]);
    const gate  = mine.filter(k => CURSE_AURAS.has(k));
    const gainA = hasFx('RandomAura') ? mine.filter(k => !CURSE_AURAS.has(k) && AURA_SOURCE[k] !== card.baseId) : [];
    if (casts.length) this.lastPlayedCard.casts = casts;
    if (gate.length)  this.lastPlayedCard.gate  = gate;
    if (gainA.length) this.lastPlayedCard.auras = gainA;
    // Karty kleteb do ruky (Temný kodex) jsou TAJNÉ – _buildStateFor je pošle jen majiteli
    const got = shownFx.some(fx => fx.type === 'RandomCurseCards' && fx.toHand)
      ? self.hand.filter(c => !handBefore.has(c.id) && c.isGenerated).map(c => c.baseId || c.id) : [];
    if (got.length) this.lastPlayedCard.got = got;
    // Průlom: zásah hradu dělá z karty combo
    if (self.brokeThrough) { nextComboBoost = true; self.brokeThrough = false; }
    // DrawCard efekt mohl přidat Shapeshifter do ruky – ihned ho transformuj,
    // aby hráč neviděl (a nepřehrál) netransformovanou kartu jako no-op
    transformShapeShifters(self.hand, ALL_CARDS, true);

    // Momentum: sleduj útočné karty zahranné v tomto tahu
    if (res === 'ATTACK') self.attackCardsThisTurn = (self.attackCardsThisTurn || 0) + 1;
    // Mirror/Clone: ulož předchozí lastPlayedCard pro Klon-po-Klonu
    const prevSelfLastPlayed = self.lastPlayedCard;
    // lastPlayedCard nastavit na zahranou kartu (soupeř může zkopírovat přes Zrcadlo)
    self.lastPlayedCard = card;
    // Mirror/Klon: aktualizuj lastPlayedCard na efektivně kopírovanou kartu,
    // aby příští Klon v ruce zkopíroval správnou kartu (Intuici), ne [Mirror]/[Clone] efekt.
    if (card.effects.some(fx => fx.type === 'Mirror') && opp.lastPlayedCard) {
      self.lastPlayedCard = opp.lastPlayedCard;
    } else if (card.effects.some(fx => fx.type === 'Clone') && prevSelfLastPlayed) {
      self.lastPlayedCard = prevSelfLastPlayed;
    }

    // Loguj změnu velikosti balíčku po AddToOpponentDeck
    const hasAOD = card.effects && card.effects.some(fx => fx.type === 'AddToOpponentDeck');
    if (hasAOD) {
      console.log(`[AOD] game=${this.gameId} card=${card.baseId} side=${side} oppDeckSize=${opp.deck.length}`);
    }

    // Zaloguj akci na disk
    this._logger.logAction({
      turn:       this.turnNumber,
      side,
      action:     'play',
      cardId:     card.id,
      cardBaseId: card.baseId || card.id,
      cardName:   card.name,
      costPaid:   card.isXCost ? xValue : effectiveCost,
      costType:   card.costType || null,
      isXCost:    card.isXCost || false
    }, compactState(this.state.A, this.state.B));

    // Notify both players about stolen/burned cards via structured CARD_LOST
    // (místo textového logu – klient zobrazí CardEvent s artworkem)
    const victimSide = side === 'A' ? 'B' : 'A';
    for (const { card: lc, action, overdraw } of lostCards) {
      const payload = {
        type:        'CARD_LOST',
        cardId:      lc.id,
        baseId:      lc.baseId || lc.id,
        ...cardFace(lc),
        action,
        isGenerated: lc.isGenerated || false,
        // StealCard i BurnCard berou vždy z opponent.hand (engine.js) → útočníkův
        // klient podle toho ví, že soupeři ubude RUB v ruce, a může ztrátu ukázat
        // ghost efektem nad jeho stripem. Ztráty z BALÍČKU (DecisionBurnOpponent)
        // tento příznak NEmají – tam se v ruce nic neděje.
        //
        // Přelíznutí (DrawBoth se soupeřovou plnou rukou) také NE: karta šla
        // z balíčku rovnou do odhazovacího, ruka zůstala stejně velká. Kdyby
        // sem šla, útočníkovi by se do fronty ghostů přidala položka, kterou
        // nikdy nic nespotřebuje, a kurzor by se rozjel na všechny další ztráty.
        fromHand:     !overdraw,
        fromOverdraw: !!overdraw
      };
      this._send(victimSide, payload);                            // oběť – jejich karta
      this._send(side,       { ...payload, causedByMe: true });   // útočník – způsobil ztrátu
      this._logger.logCardLost(side, action, lc.name || lc.id);
    }
    // Vlastní zahozené karty (RandomizeHands / Velký zmatek) – jde o hráčovy vlastní karty
    for (const { card: lc, action, overdraw } of selfLostCards) {
      const payload = {
        type:        'CARD_LOST',
        cardId:      lc.id,
        baseId:      lc.baseId || lc.id,
        ...cardFace(lc),
        action,
        isGenerated: lc.isGenerated || false,
        ownCard:     true,  // příznak: hráč přišel o vlastní kartu (ne soupeřovu)
        fromOverdraw: !!overdraw
      };
      this._send(side,       payload);          // hráč, který Velký zmatek zahrál
      this._send(victimSide, { ...payload, causedByMe: true });
      this._logger.logCardLost(side, action, lc.name || lc.id);
    }
    // POZNÁMKA: dřív se tu lastPlayedCard nulovalo při jakékoli vlastní ztrátě karty
    // (overdraw, past z DrawCard, RandomizeHands), aby ho následné GAME_STATE
    // nepřepsalo přes CARD_LOST-driven zobrazení spálené karty ve stejném slotu.
    // Klient teď ale sám řadí zobrazení za sebe (viz playedDisplayJob/reveal.join()
    // v OnlineLobbyViewModel.kt – GAME_STATE počká, až doběhne rozehraný řetěz
    // CARD_LOST revealů, teprve pak ukáže zahranou kartu), takže nulování tu už
    // jen škodilo: karta, která TAHLE past/přetažení SAMA způsobila (např.
    // "Průzkumník" táhnoucí past), zmizela úplně – nezobrazila se v odhazovacím
    // slotu ani se nezalogovala jako zahraná.

    // ── Decision: přeruš tah, pošli výběr hráči ─────────────────────────────
    if (decisionFx) {
      // Předej ID právě zahrané karty – DecisionFromDiscard ji vyloučí z nabídky
      // (karta je už v discardu, ale efekt by měl proběhnout "před" zahozením)
      const options = this._buildDecisionOptions(side, decisionFx, card.id);

      const isConvert = decisionFx.type === 'DecisionConvertResource';
      const isResourceDecision = decisionFx.type === 'DecisionChooseResource' ||
        (isConvert && RES_TYPES.some(t => (this.state[side].resources[t] || 0) > 0));

      // Pokud nejsou žádné možnosti (prázdný discard / balíček), přeskoč rozhodnutí
      // a pokračuj normálním průběhem – jinak by hráč uvízl bez možnosti výběru.
      // Výjimka: DecisionChooseResource nemá card options, ale má resourceOptions.
      if (options.length === 0 && !isResourceDecision) {
        console.log(`[Decision ${this.gameId}] Žádné options pro ${decisionFx.type} – přeskakuji`);
        // (pokračuje pod blokem if decisionFx)
      } else {
      this.pendingDecision = { side, effect: decisionFx, isCombo: (card.isCombo || nextComboBoost) && !self.webbedTurn, options };
      // Kámen mudrců, 1. krok: suroviny, které hráč má (co dá)
      if (isConvert) this.pendingDecision.resourceOptions = RES_TYPES
        .filter(t => (this.state[side].resources[t] || 0) > 0)
        .map(t => ({ resType: t, amount: this.state[side].resources[t] }));

      // Pošli aktuální stav oběma (suroviny odečteny, karta v discardu)
      this._sendStateBoth();

      // Timeout = zbývající turn čas + zbývající timebank hráče
      // (po _consumeTimebank je this.timebank[side] již aktuální)
      const decisionTurnPhaseMs = this._remainingTurnMsAtAction ?? 0;
      const decisionTimebankMs  = this.timebank[side] * 1000;
      const decisionTimeoutMs   = Math.max(5000, decisionTurnPhaseMs + decisionTimebankMs);

      // Zapamatuj si kdy začalo rozhodnutí – při _resolveDecision odečteme spotřebovaný timebank
      this._decisionStartedAt   = Date.now();
      this._decisionTurnPhaseMs = decisionTurnPhaseMs;

      // Pošli nabídku aktivnímu hráči
      const decisionMsg = this._decisionRequest(this.pendingDecision, decisionTimeoutMs);
      this.pendingDecision.deadline = Date.now() + decisionTimeoutMs;
      this._send(side, decisionMsg);
      // Soupeř ví, že se vybírá: animaci karty u něj spustí až další stav (starší klient zprávu ignoruje)
      this._send(side === 'A' ? 'B' : 'A', { type: 'OPPONENT_DECIDING' });

      // Auto-resolve po timeoutu – timebank byl spotřebován celý
      this._decisionTimer = setTimeout(() => {
        if (!this.pendingDecision || this.pendingDecision.side !== side) return;
        console.log(`[Decision ${this.gameId}] Timeout – auto-resolve`);
        // Nastav start na null, aby _resolveDecision neodečítal znovu (timeout = celý timebank pryč)
        this.timebank[side]         = 0;
        this._decisionStartedAt     = null;
        this._decisionTurnPhaseMs   = null;
        this._resolveDecision(side, options[0]?.id ?? null);
      }, decisionTimeoutMs);

      return;
      } // konec else (options.length > 0)
    }

    // ── Normální průběh ────────────────────────────────────────────────────
    const winner = checkWin(this.state.A, this.state.B, this.winTarget.A, this.winTarget.B);
    if (winner !== null) {
      this._endGame(winner);
      return;
    }

    // Non-combo karta → automaticky ukončí tah (jako offline hra)
    // nextComboBoost: flag nastaven předchozí kartou (NextCardIsCombo efekt) – tato karta se chová jako combo
    // Pavoučí síť (webbedTurn): tah končí i po combo kartě
    if ((!card.isCombo && !nextComboBoost) || self.webbedTurn) {
      this._advanceTurn(true);   // tah ukončila právě zahraná karta – nech ji vidět
    } else {
      // Combo karta (nebo boost z NextCardIsCombo) → hráč pokračuje v tahu
      // se ZBÝVAJÍCÍM časem (žádných +15 s navíc). Bez resume by serverový
      // timer zůstal vypnutý (handleAction ho vymazal) a hráče by nikdy nepřeskočil.
      this._resumeTurnTimer(this._remainingTurnMsAtAction ?? 0);
      this._sendStateBothPaced(side);
    }
  }

  // ── Decision: sestav nabídku karet ─────────────────────────────────────────

  _buildDecisionOptions(side, effect, playedCardId = null) {
    const self = this.state[side];
    const opp  = this.state[side === 'A' ? 'B' : 'A'];
    const n    = effect.picks || 4;

    switch (effect.type) {
      case 'DecisionBurnOpponent': {
        // N náhodných karet ze soupeřova balíčku (hráč si vybere, která shoří)
        return [...opp.deck]
          .filter(c => !isPileJunk(c))
          .sort(() => Math.random() - 0.5).slice(0, n);
      }
      case 'DecisionChooseType': {
        // N náhodných karet daného typu z celého poolu (šablony) – bez placeholderů.
        // costModifier zobrazí slevu (costReduction) přímo v nabídce, ne až po výběru.
        // cardType 'AURA' (Kniha zaklínadel) = libovolná karta s aurou na sobě (AddAura bez onOpponent / Ward), ne kletba
        // 'CURSE' (Kniha kleteb) = karta, která sesílá konkrétní kletbu
        const pool = effect.cardType === 'CURSE' ? curseCardPool()
          : ALL_CARDS.filter(c => (effect.cardType === 'AURA' ? isAuraCard(c) : deriveCardType(c) === effect.cardType) && !c.isPlaceholder);
        const costReduction = effect.costReduction || 0;
        return [...pool].sort(() => Math.random() - 0.5).slice(0, n)
          .map(c => ({ ...c, id: c.id, baseId: c.id, costModifier: costReduction > 0 ? -costReduction : 0 }));
      }
      case 'DecisionFromDiscard': {
        // N náhodných karet z vlastního odhazovacího balíčku – bez placeholderů
        // Vyloučí právě zahranou kartu – ta sice fyzicky leží v discardu, ale efekt
        // Vzpomínky by měl proběhnout "před" zahozením (hráč si nemůže vzít sám sebe)
        return [...self.discardPile]
          .filter(c => c.id !== playedCardId && !isPileJunk(c))
          .sort(() => Math.random() - 0.5)
          .slice(0, n);
      }
      case 'DecisionFromDeck': {
        // N náhodných karet z vlastního balíčku – bez pastí a mrtvých karet (Bomba/C37 přidaná přes C36)
        return [...self.deck]
          .filter(c => !isPileJunk(c))
          .sort(() => Math.random() - 0.5).slice(0, n);
      }
      case 'DecisionDrawFromDeck': {
        // Horních N karet z vlastního balíčku (pravý draw – bez shuffle, pořadí balíčku zachováno)
        return self.deck
          .filter(c => !isPileJunk(c))
          .slice(0, n)
          .map(c => effect.costReduction ? { ...c, costModifier: (c.costModifier || 0) - effect.costReduction } : c);
      }
      case 'DecisionMine': {
        // Přesně 4 možnosti: 1 náhodný důl každého typu (Magie, Útok, Kámen, Chaos).
        // Deduplikace přes baseId – karta s více AddMine efekty (Trifekta dolů) by se
        // jinak mohla objevit vícekrát pro různé typy.
        const mineTypes = ['MAGIC', 'ATTACK', 'STONES', 'CHAOS'];
        const seen = new Set();
        return mineTypes
          .map(resType => {
            const pool = ALL_CARDS.filter(c =>
              !seen.has(c.id) && !c.isPlaceholder &&
              c.effects.some(e => (e.type === 'AddMine' && e.resType === resType) ||
                                  (e.type === 'ConvertMine' && e.to === resType))
            );
            if (pool.length === 0) return null;
            // Nejdřív se losuje surovina ceny, pak karta (většina dolů stojí magii).
            const costs = [...new Set(pool.map(c => c.costType))];
            const cost  = costs[Math.floor(Math.random() * costs.length)];
            const group = pool.filter(c => c.costType === cost);
            const tmpl  = group[Math.floor(Math.random() * group.length)];
            seen.add(tmpl.id);
            return { ...tmpl, id: tmpl.id, baseId: tmpl.id };
          })
          .filter(Boolean);
      }
      case 'SmartJoker': {
        // Z každého typu (Magie, Útok, Stavba, Chaos) nejdřív filtr na dostupné karty,
        // teprve z nich vybere situačně nejlepší. Fallback = celý pool, pokud nic nedostupného.
        const cardTypes = ['Magie', 'Útok', 'Stavba', 'Chaos'];
        const winTarget = this.winTarget[side] || 70;
        const selfRes   = self.resources || {};
        return cardTypes
          .map(typeName => {
            const pool = ALL_CARDS.filter(c =>
              deriveCardType(c) === typeName && !c.isPlaceholder
            );
            if (pool.length === 0) return null;
            const affordable = pool.filter(c => {
              const res  = selfRes[c.costType] || 0;
              const cost = Math.max(0, (c.cost || 0) + (c.costModifier || 0));
              return res >= cost;
            });
            const candidates = affordable.length > 0 ? affordable : pool;
            const best = candidates.reduce((a, b) =>
              _scoreCardForSituation(b, self, opp, winTarget) >
              _scoreCardForSituation(a, self, opp, winTarget) ? b : a
            );
            return { ...best, id: best.id, baseId: best.id };
          })
          .filter(Boolean);
      }
      case 'PeekAndStealHand': {
        // Zobrazí celou ruku soupeře (bez placeholderů)
        return opp.hand.filter(c => !isPileJunk(c));
      }
      case 'DecisionChooseEffect': {
        // Válečná rada: každá volba = seznam efektů; karta-volba nese id __eff_N (klient si ji vykreslí sám)
        const src = ALL_CARDS.find(c => c.effects.includes(effect)) || CARD_MAP.get(String(playedCardId || '').split('_')[0]);
        if (!src) return [];
        return (effect.options || []).map((effs, i) => {
          const ex = effs.find(e => e.type === 'ExplodeCards');   // Krysař: klient ukáže, kolik krys vybuchne
          return { ...src, id: `__eff_${i}`, baseId: src.id, cost: 0, isCombo: false, effects: effs, discardEffects: [], ...(ex ? { explodes: explodeCount(opp, ex.cardId) } : {}) };
        });
      }
      case 'DecisionDiscardCopies': {
        // Kronikář věků: N náhodných (různých) karet z odhazovacího balíčku – bez právě zahrané a bez smetí
        const seen = new Set();
        return [...self.discardPile]
          .filter(c => c.id !== playedCardId && !isPileJunk(c))
          .sort(() => Math.random() - 0.5)
          .filter(c => { const b = c.baseId || c.id; if (seen.has(b)) return false; seen.add(b); return true; })
          .slice(0, n);
      }
      case 'DecisionCastAura':
        // Aury / kletby jako karty (baseId = karta, ze které aura je)
        return castChoices(effect, self, opp).map(cast => {
          const t = CARD_MAP.get(AURA_SOURCE[cast.kind]);
          return t ? { ...t, id: `__cast_${cast.kind}`, baseId: t.id, cost: 0, auraTurns: cast.turns, auraAmount: cast.amount, cast } : null;
        }).filter(Boolean);
      case 'DecisionStealAura':
        return stealableAuras(opp).map(a => {
          const t = CARD_MAP.get(AURA_SOURCE[a.kind]);
          return t ? { ...t, id: `__aura_opp_${a.kind}`, baseId: t.id, cost: 0, auraTurns: a.turnsLeft } : null;
        }).filter(Boolean);
      case 'DecisionDispelAura': {
        // Očista: aury obou stran jako karty (baseId = karta, ze které aura je)
        const mk = (a, mine) => {
          const t = CARD_MAP.get(AURA_SOURCE[a.kind]);
          return t ? { ...t, id: `__aura_${mine ? 'me' : 'opp'}_${a.kind}`, baseId: t.id, cost: 0, auraTurns: a.turnsLeft } : null;
        };
        return [...(self.auras || []).map(a => mk(a, true)), ...(opp.auras || []).map(a => mk(a, false))].filter(Boolean);
      }
      case 'DecisionChooseResource':
      case 'DecisionConvertResource':
        // Žádné karty – možnosti jsou resource options, posílají se zvlášť
        return [];
      default: return [];
    }
  }

  // ── Decision: zpracuj odpověď hráče ────────────────────────────────────────

  _handleDecisionResponse(side, { chosenId }) {
    if (!this.pendingDecision || this.pendingDecision.side !== side) {
      this._sendError(side, 'Žádné čekající rozhodnutí.');
      return;
    }
    // jen text: objekt od upraveného klienta by výběr shodil až po zrušení odpočtu a zápas by zamrzl
    this._resolveDecision(side, typeof chosenId === 'string' ? chosenId : null);
  }

  _resolveDecision(side, chosenId) {
    if (this._decisionTimer) { clearTimeout(this._decisionTimer); this._decisionTimer = null; }

    const { effect, isCombo } = this.pendingDecision;
    if (effect.type === 'DecisionConvertResource' && !this.pendingDecision.convertFrom) {
      // Kámen mudrců, 1. krok: zapamatuj surovinu a pošli 2. krok (na co se přemění)
      const pd   = this.pendingDecision;
      const from = (pd.resourceOptions.find(o => o.resType === chosenId) || pd.resourceOptions[0] || {}).resType;
      if (from) {
        pd.convertFrom = from;
        const n = this.state[side].resources[from] || 0;
        pd.resourceOptions = RES_TYPES.filter(t => t !== from).map(t => ({ resType: t, amount: n }));
        const timeoutMs = Math.max(5000, (pd.deadline || Date.now()) - Date.now());
        this._send(side, { type: 'DECISION_REQUEST', effectType: effect.type, cardType: null, picks: 3, options: [],
          resourceOptions: pd.resourceOptions, convertStep: 2, convertFrom: from, timeoutMs });
        this._decisionTimer = setTimeout(() => {
          if (this.pendingDecision !== pd) return;
          this.timebank[side] = 0; this._decisionStartedAt = null; this._decisionTurnPhaseMs = null;
          this._resolveDecision(side, null);
        }, timeoutMs);
        return;
      }
    }
    // Anti-cheat: vybrat lze jen kartu z NABÍDKY, kterou server poslal. Dřív se chosenId
    // hledalo rovnou v databázi karet / v celém balíčku – upravený klient si tak mohl
    // vzít libovolnou kartu ve hře. Neplatná volba = žádný výběr (efekt propadne).
    // DecisionChooseResource nemá karty; resType se ověřuje proti effect.options níž.
    const convertPd = effect.type === 'DecisionConvertResource' ? this.pendingDecision : null;
    if (effect.type !== 'DecisionChooseResource' && effect.type !== 'DecisionConvertResource'
        && !this.pendingDecision.options.some(c => c.id === chosenId)) {
      if (chosenId != null) console.warn(`[Decision ${this.gameId}] ${this.name[side]}: volba mimo nabídku (${String(chosenId).slice(0, 40)}) – ignoruji`);
      chosenId = null;
    }
    // Zaloguj rozhodnutí ještě před vymazáním pendingDecision
    const _chosenCard = this.pendingDecision.options.find(c => c.id === chosenId);
    this._logger.logDecision(side, effect.type, chosenId || null, _chosenCard?.name || null);
    this.pendingDecision = null;

    // Spotřebuj timebank hráče za dobu strávenou výběrem (pokud hráč odpověděl sám, ne timeout)
    // a zapamatuj si zbývající čas fáze tahu – u combo karet v něm hráč pokračuje
    // (timeout = _decisionStartedAt je null → zbývá 0).
    let remainingTurnMs = 0;
    if (this._decisionStartedAt !== null) {
      const decisionElapsed  = Date.now() - this._decisionStartedAt;
      const turnPhaseMs      = this._decisionTurnPhaseMs || 0;
      remainingTurnMs        = Math.max(0, turnPhaseMs - decisionElapsed);
      const timebankUsedMs   = Math.max(0, decisionElapsed - turnPhaseMs);
      const timebankUsedSec  = Math.ceil(timebankUsedMs / 1000);
      this.timebank[side]    = Math.max(0, this.timebank[side] - timebankUsedSec);
      this._decisionStartedAt   = null;
      this._decisionTurnPhaseMs = null;
    }

    const self = this.state[side];
    const opp  = this.state[side === 'A' ? 'B' : 'A'];

    switch (effect.type) {
      case 'DecisionCastAura': {
        if (_chosenCard) {
          castChosenAura(effect, _chosenCard.cast, self, opp);
          this._log(`${this.name[side]} ${effect.curse ? 'seslal kletbu' : 'spustil auru'}: ${_chosenCard.name}.`);
        }
        break;
      }
      case 'DecisionBurnOpponent': {
        if (chosenId) {
          const idx = opp.deck.findIndex(c => c.id === chosenId);
          if (idx !== -1) {
            const [burned] = opp.deck.splice(idx, 1);
            opp.discardPile.push(burned);
            const oppSide = side === 'A' ? 'B' : 'A';
            // fromHand se ZÁMĚRNĚ neposílá – Likvidace pálí z BALÍČKU, soupeři se
            // ruka nezmenší a položka ve frontě ghostů by se nikdy nespotřebovala.
            const payload = { type: 'CARD_LOST', cardId: burned.id, baseId: burned.baseId || burned.id,
              action: 'BURNED', isGenerated: burned.isGenerated || false };
            this._send(oppSide, payload);
            this._send(side, { ...payload, causedByMe: true });
            // Textová hláška do logu – offline ji má (logBurnedFromOppDeck),
            // online chyběla, takže po Likvidaci nebylo v logu napsané, co shořelo.
            this._log(`${this.name[side]} zahodil ze soupeřova balíčku: ${burned.name}.`);
          }
        }
        break;
      }
      case 'DecisionChooseType': {
        if (chosenId) {
          const tmpl = CARD_MAP.get(chosenId);
          if (tmpl) {
            const costReduction = effect.costReduction || 0;
            const newCard = { ...makeInstance(tmpl), isGenerated: true };
            if (costReduction > 0) newCard.costModifier = -costReduction;
            takeCard(self, newCard);
            const discountStr = costReduction > 0 ? ` (−${costReduction})` : '';
            this._logFor(side, `${this.name[side]} přidal ${tmpl.name}${discountStr} do ruky.`);
          }
        }
        break;
      }
      case 'DecisionFromDiscard': {
        if (chosenId) {
          const idx = self.discardPile.findIndex(c => c.id === chosenId);
          if (idx !== -1) {
            const [card] = self.discardPile.splice(idx, 1);
            takeCard(self, { ...card, isGenerated: true });
            this._logFor(side, `${this.name[side]} vrátil ${card.name} z odhazovacího balíčku.`);
          }
        }
        break;
      }
      case 'DecisionFromDeck': {
        if (chosenId) {
          const orig = self.deck.find(c => c.id === chosenId);
          if (orig) {
            // Kopie – originál zůstane v balíčku, do ruky přijde kopie s novým ID
            const copy = { ...orig, id: `${orig.baseId || orig.id}_copy_${Date.now()}_${++_genCounter}`, isGenerated: true };
            takeCard(self, copy);
            this._logFor(side, `${this.name[side]} zkopíroval z balíčku: ${orig.name}.`);
          }
        }
        break;
      }
      case 'DecisionDrawFromDeck': {
        if (chosenId) {
          const idx = self.deck.findIndex(c => c.id === chosenId);
          if (idx !== -1) {
            const drawn = self.deck.splice(idx, 1)[0]; // pravý draw – karta opustí balíček
            const orig  = effect.costReduction ? { ...drawn, costModifier: (drawn.costModifier || 0) - effect.costReduction } : drawn;
            takeCard(self, orig);
            this._logFor(side, `${this.name[side]} vytáhl z balíčku: ${orig.name}.`);
          }
        }
        break;
      }
      case 'DecisionMine': {
        if (chosenId) {
          const tmpl = CARD_MAP.get(chosenId);
          if (tmpl) {
            const newCard = { ...makeInstance(tmpl), isGenerated: true };
            takeCard(self, newCard);
            this._logFor(side, `${this.name[side]} si vybral důl: ${tmpl.name}.`);
          }
        }
        break;
      }
      case 'SmartJoker': {
        if (chosenId) {
          const tmpl = CARD_MAP.get(chosenId);
          if (tmpl) {
            const newCard = { ...makeInstance(tmpl), isGenerated: true };
            takeCard(self, newCard);
            this._logFor(side, `${this.name[side]} si zvolil Magického žolíka: ${tmpl.name}.`);
          }
        }
        break;
      }
      case 'PeekAndStealHand': {
        if (chosenId) {
          const idx = opp.hand.findIndex(c => c.id === chosenId);
          if (idx !== -1) {
            const [stolen] = opp.hand.splice(idx, 1);
            const oppSide  = side === 'A' ? 'B' : 'A';
            const payload  = { type: 'CARD_LOST', cardId: stolen.id, baseId: stolen.baseId || stolen.id,
              action: 'STOLEN', isGenerated: stolen.isGenerated || false, fromHand: true };
            this._send(oppSide, payload);
            this._send(side, { ...payload, causedByMe: true });
            // Shapeshifter: vlož čerstvou instanci C34 (bez displayBaseId) – bude se znovu transformovat
            const stolenBase = stolen.baseId === 'C34'
              ? { ...makeInstance(CARD_MAP.get('C34') || stolen) }
              : { ...stolen, id: `${stolen.baseId || stolen.id}_stolen_${Date.now()}_${++_genCounter}` };
            stolenBase.isGenerated = true;
            takeCard(self, stolenBase);
            this._log(`${this.name[side]} ukradl ze soupeřovy ruky: ${stolen.name}.`);
          }
        }
        break;
      }
      case 'DecisionChooseEffect': {
        const idx = parseInt(String(chosenId || '').replace('__eff_', ''), 10);
        const effs = (effect.options || [])[idx];
        if (effs) {
          applyEffects(effs, self, opp, CARD_MAP, () => {}, 0, () => {});
          this._logFor(side, `${this.name[side]} zvolil: ${effs.map(e => e.type + ' ' + (e.amount || '')).join(', ')}.`);
        }
        break;
      }
      case 'DecisionDiscardCopies': {
        const card = chosenId && self.discardPile.find(c => c.id === chosenId);
        const tmpl = card && CARD_MAP.get(card.baseId || card.id);
        if (tmpl) {
          for (let i = 0; i < (effect.copies || 2); i++) {
            const copy = { ...makeInstance(tmpl), isGenerated: true };
            self.deck.splice(Math.floor(Math.random() * (self.deck.length + 1)), 0, copy);
          }
          this._logFor(side, `${this.name[side]} zamíchal do balíčku ${effect.copies || 2}× ${tmpl.name}.`);
        }
        break;
      }
      case 'DecisionStealAura': {
        const a = stealableAuras(opp).find(x => `__aura_opp_${x.kind}` === chosenId);
        if (!a) break;
        opp.auras = opp.auras.filter(x => x !== a);
        addAura(self, a.kind, a.turnsLeft, a.amount);
        this._log(`${this.name[side]} ukradl auru: ${(CARD_MAP.get(AURA_SOURCE[a.kind]) || {}).name || a.kind}.`);
        break;
      }
      case 'DecisionDispelAura': {
        if (!chosenId) break;
        const mine = String(chosenId).startsWith('__aura_me_');
        const kind = String(chosenId).replace(/^__aura_(me|opp)_/, '');
        const owner = mine ? self : opp;
        const before = (owner.auras || []).length;
        const gone = (owner.auras || []).find(a => a.kind === kind);
        if (gone && mine) undoTurnBonus(self, cursePower(gone, opp));
        owner.auras = (owner.auras || []).filter(a => a.kind !== kind);
        if (owner.auras.length < before) this._log(`${this.name[side]} – Očista: zrušená aura ${(CARD_MAP.get(AURA_SOURCE[kind]) || {}).name || kind}.`);
        break;
      }
      case 'DecisionConvertResource': {
        // Kámen mudrců, 2. krok: chosenId = cílová surovina (ověří se proti nabídce)
        const to = ((convertPd.resourceOptions || []).find(o => o.resType === chosenId) || (convertPd.resourceOptions || [])[0] || {}).resType;
        const n  = convertResource(self, convertPd.convertFrom, to);
        if (to) this._logFor(side, `${this.name[side]} přeměnil ${n}× ${String(convertPd.convertFrom).toLowerCase()} na ${to.toLowerCase()}.`);
        break;
      }
      case 'DecisionChooseResource': {
        // chosenId je resType (např. "MAGIC", "ATTACK", "STONES")
        const chosen = (effect.options || []).find(o => o.resType === chosenId);
        if (chosen && effect.drain) {
          // Sabotér: vybranou surovinu ztratí soupeř
          opp.resources[chosen.resType] = Math.max(0, (opp.resources[chosen.resType] || 0) - chosen.amount);
          this._logFor(side, `Soupeř ztrácí ${chosen.amount}× ${chosen.resType.toLowerCase()}.`);
        } else if (chosen) {
          self.resources[chosen.resType] = Math.min(MAX_RESOURCE, (self.resources[chosen.resType] || 0) + chosen.amount);
          this._logFor(side, `${this.name[side]} si vybral ${chosen.amount}× ${chosen.resType.toLowerCase()}.`);
        }
        break;
      }
    }

    // lastPlayedCard už byl zalogován při prvním state pushu (řádek s _sendStateBoth()
    // před DECISION_REQUEST) → normálně ho vymažeme, aby se nezalogoval znovu.
    //
    // VÝJIMKA: DecisionBurnOpponent (Likvidace) a PeekAndStealHand (Zákeřný špeh)
    // způsobí ZTRÁTU SOUPEŘOVY karty → CARD_LOST(causedByMe) výše dočasně přepíše
    // klientův "poslední zahraná karta" slot na tu ZTRACENOU kartu (s prstencem
    // BURNED/STOLEN). Bez opětovného odeslání by se toto přepsání NIKDY nevrátilo
    // zpět na "zahráno Likvidace" – klient nemá jak si to sám opravit, protože další
    // GAME_STATE dorazí s lastPlayedCard=null a klient necháva starou hodnotu beze
    // změny. Necháme tedy lastPlayedCard živé i pro tento další state push; klient
    // deduplikuje log podle unikátního card.id, takže re-odeslání STEJNÉ karty
    // nezpůsobí duplicitní log záznam, ale correctly opraví zobrazený slot.
    const causesOpponentLoss = effect.type === 'DecisionBurnOpponent' || effect.type === 'PeekAndStealHand';
    if (!causesOpponentLoss) {
      this.lastPlayedCard   = null;
      this.lastPlayedAction = null;
    }

    // Vybraný nebo líznutý Měňavec se promění hned, jinak by šel zahrát naprázdno
    transformShapeShifters(self.hand, ALL_CARDS, true);

    const winner = checkWin(this.state.A, this.state.B, this.winTarget.A, this.winTarget.B);
    if (winner !== null) { this._endGame(winner); return; }

    if (!isCombo) {
      this._advanceTurn(true);   // tah ukončila právě dohraná karta s Rozhodnutím
    } else {
      // Combo: hráč pokračuje v tahu – POUZE se zbývajícím časem.
      // Dřív se restartoval plných 15 s → hráč získal čas navíc za každé Rozhodnutí.
      this._resumeTurnTimer(remainingTurnMs);
      this._sendStateBothPaced(side);
    }
  }

  // ── Discard card ───────────────────────────────────────────────────────────

  _handleDiscardCard(side, { cardId }) {
    // Zahození je povolené jen 1× za kolo
    if (this.discardUsedThisTurn[side]) {
      this._sendError(side, 'Zahodit lze jen jednu kartu za kolo.');
      return;
    }

    const self = this.state[side];

    const cardIdx = self.hand.findIndex(c => c.id === cardId);
    if (cardIdx === -1) {
      this._sendError(side, 'Karta není v ruce.');
      return;
    }
    this.discardUsedThisTurn[side] = true;
    // Hráč odhodil kartu → resetuj příznak prázdného přeskočení
    this.skippedEmptyDeck[side] = false;
    this.actedThisTurn[side]    = true;

    const card = self.hand.splice(cardIdx, 1)[0];
    self.discardPile.push(card);

    this.lastPlayedCard   = { id: card.id, baseId: card.baseId, name: card.name,
                               displayBaseId: card.displayBaseId || null,
                               cost: card.cost, costType: card.costType, rarity: card.rarity,
                               isCombo: card.isCombo || false,
                               isGenerated: card.isGenerated || false,
                               costModifier: card.costModifier || 0,
                               playedAtTurn: this.turnNumber };
    this.lastPlayedAction  = 'DISCARDED';
    this.lastPlayedBySide  = side;
    this.lastPlayedCardIdx = cardIdx;

    this._log(`${this.name[side]} odhodil ${card.name}`);
    this._logger.logAction({
      turn:       this.turnNumber,
      side,
      action:     'discard',
      cardId:     card.id,
      cardBaseId: card.baseId || card.id,
      cardName:   card.name,
      costPaid:   null,
      isXCost:    false
    }, compactState(this.state.A, this.state.B));

    // ── Mechanika "Zahození": alternativní efekty MÍSTO normálního zahrání ────
    // card.effects se NEAPLIKUJÍ – jde o kartu se speciálním chováním, které
    // se spustí právě a jen když je zahozena (ne zahrána).
    if (card.discardEffects && card.discardEffects.length > 0) {
      const opp = this.state[side === 'A' ? 'B' : 'A'];
      const lostCards     = [];
      const selfLostCards = [];
      applyEffects(
        card.discardEffects, self, opp, CARD_MAP,
        (c, action, overdraw) => lostCards.push({ card: c, action, overdraw: !!overdraw }),
        0,
        (c, action, overdraw) => selfLostCards.push({ card: c, action, overdraw: !!overdraw })
      );
      this._log(`Zahozením karty ${card.name} se spustil efekt!`);

      const victimSide = side === 'A' ? 'B' : 'A';
      for (const { card: lc, action, overdraw } of lostCards) {
        const payload = { type: 'CARD_LOST', cardId: lc.id, baseId: lc.baseId || lc.id, action, isGenerated: lc.isGenerated || false, fromHand: !overdraw, fromOverdraw: !!overdraw };
        this._send(victimSide, payload);
        this._send(side,       { ...payload, causedByMe: true });
        this._logger.logCardLost(side, action, lc.name || lc.id);
      }
      for (const { card: lc, action, overdraw } of selfLostCards) {
        const payload = { type: 'CARD_LOST', cardId: lc.id, baseId: lc.baseId || lc.id, action, isGenerated: lc.isGenerated || false, ownCard: true, fromOverdraw: !!overdraw };
        this._send(side,       payload);
        this._send(victimSide, { ...payload, causedByMe: true });
        this._logger.logCardLost(side, action, lc.name || lc.id);
      }

      // Líznutý Měňavec se promění hned, stejně jako po zahrané kartě
      transformShapeShifters(self.hand, ALL_CARDS, true);

      const winner = checkWin(this.state.A, this.state.B, this.winTarget.A, this.winTarget.B);
      if (winner !== null) {
        this._endGame(winner);
        return;
      }
    }

    // Zahození NEukončuje tah (1× za kolo) – hráč pokračuje, stejně jako po combo
    // kartě, tj. se ZBÝVAJÍCÍM časem tahu (žádných +15 s navíc)
    this._resumeTurnTimer(this._remainingTurnMsAtAction ?? 0);
    this._sendStateBoth();
  }

  // ── End turn ───────────────────────────────────────────────────────────────

  _handleEndTurn(side) {
    // Hráč aktivně ukončil tah → resetuj příznak prázdného přeskočení
    this.skippedEmptyDeck[side] = false;
    // Vymaž lastPlayedCard, aby se karta nezalogovala podruhé v GAME_STATE po změně tahu
    // (platí zejména pro combo karty, kde _sendStateBoth bylo voláno i při zahraní karty)
    this.lastPlayedCard   = null;
    this.lastPlayedAction = null;
    this._advanceTurn();
  }

  // ── Skip turn (empty deck) ─────────────────────────────────────────────────

  _handleSkipTurn(side) {
    // Stejně jako END_TURN: vymaž lastPlayedCard, aby nedošlo k duplicitě v logu
    this.lastPlayedCard   = null;
    this.lastPlayedAction = null;

    // Hráč tento tah zahrál/odhodil kartu (např. combo řetěz) → nejde o pasivní
    // přeskočení, ale o normální ukončení tahu. Klient posílá SKIP_TURN vždy,
    // když jsou oba balíčky prázdné – bez této kontroly by hra skončila hned,
    // jakmile soupeř předtím skutečně přeskočil.
    if (this.actedThisTurn[side]) {
      this.skippedEmptyDeck[side] = false;
      this._advanceTurn();
      return;
    }

    const self = this.state[side];
    const opp  = this.state[side === 'A' ? 'B' : 'A'];

    // S Únavou hra přeskočením nekončí, prázdný balíček ubírá hrad
    if (self.fatigueOn) { this._advanceTurn(); return; }

    // Both decks empty → zaznamenej, že tento hráč přeskočil
    // Hra skončí teprve až OBA hráči přeskočí tah s prázdnými balíčky
    if (self.deck.length === 0 && opp.deck.length === 0) {
      this.skippedEmptyDeck[side] = true;
      if (this.skippedEmptyDeck.A && this.skippedEmptyDeck.B) {
        // Oba přeskočili → rozhodne hrad
        const winner = resolveByHp(this.state.A, this.state.B);
        this._log('Oba hráči přeskočili s prázdnými balíčky – konec hry!');
        this._endGame(winner);
        return;
      }
      // Jeden z hráčů teprve přeskočil – předej tah druhému
      this._advanceTurn();
      return;
    }

    // Balíčky ještě nejsou oba prázdné – resetuj příznaky a pokračuj normálně
    this.skippedEmptyDeck = { A: false, B: false };
    this._advanceTurn();
  }

  /** Skončila by hra, kdyby [side] teď předal tah? (soupeř už přeskočil s prázdnými balíčky, nebo je poslední tah limitu kol) */
  _passEndsGame(side) {
    if (this.phase !== 'playing' || this.activeSide !== side || this._turnEnding) return false;
    if (side === 'B' && this.turnNumber >= ROUND_LIMIT) return true;   // kolo končí tahem strany B
    return !this.actedThisTurn[side] && this.skippedEmptyDeck[side === 'A' ? 'B' : 'A']
      && this.state.A.deck.length === 0 && this.state.B.deck.length === 0;
  }

  // ── Advance turn ───────────────────────────────────────────────────────────

  /**
   * @param {boolean} keepLastPlayed – true, když tah ukončila PRÁVĚ zahraná karta
   *   (auto-advance po nekombo kartě / po vyřešení Rozhodnutí). Taková karta se
   *   nesmí vynulovat níž při pasti/přetažení soupeře – hráč by pak vůbec neviděl
   *   (ani v logu), čím tah ukončil. Volající, kteří lastPlayedCard nulují sami
   *   (_handleEndTurn/_handleSkipTurn), nechávají false.
   */
  _advanceTurn(keepLastPlayed = false) {
    // Tah ukončila zahraná karta → nejdřív pošli stav jen s jejím účinkem, teprve pak
    // začátek dalšího tahu (lízání, suroviny, tiky aur, přelíznutí). Klient tak další
    // zprávu podrží, dokud nedoběhne animace karty, a nový tah nezačne uprostřed ní.
    // turnEnding: v tomhle mezistavu je hrající pořád „na tahu“, ale hrát už nesmí (klient zamkne ruku;
    // jinak šlo během animace na pomalejším zařízení zahrát další kartu, kterou server pak odmítl).
    if (keepLastPlayed) { this._turnEnding = true; try { this._sendStateBoth(); } finally { this._turnEnding = false; } }

    // Reset per-card-played efektů pro hráče, který právě skončil tah
    const prevState = this.state[this.activeSide];
    prevState.drawCardOnPlay = [];
    prevState.gainResourcePerCardPlayed = [];
    prevState.gainCastlePerCardPlayed = [];
    prevState.cloneNextPlayed = 0;
    prevState.attackCardsThisTurn = 0;
    prevState.nextCardIsCombo = false;

    // Switch active side
    this.activeSide = this.activeSide === 'A' ? 'B' : 'A';
    // Nový tah = hráč zatím nejednal (pro rozlišení SKIP_TURN vs. konec tahu po combu)
    this.actedThisTurn[this.activeSide] = false;
    // Nový tah = zahození opět k dispozici
    this.discardUsedThisTurn[this.activeSide] = false;
    // Increment round counter only when A's turn starts (= one full round completed)
    if (this.activeSide === 'A') {
      this.turnNumber++;
    }

    const next = this.state[this.activeSide];
    expireAuras(this.state[this.activeSide === 'A' ? 'B' : 'A']);   // konec tahu předchozího hráče: aury „0“ dosloužily
    const ticks = generateResources(next);
    if (ticks.length) {
      applyAuraTicks(ticks, next, this.state[this.activeSide === 'A' ? 'B' : 'A']);
      for (const a of ticks) this._log(`${this.name[this.activeSide]}: ${(CARD_MAP.get(AURA_SOURCE[a.kind]) || {}).name || a.kind}${a.kind === 'WEB' ? ' – v tomto tahu jen 1 karta' : ` (${cursePower(a, this.state[this.activeSide === 'A' ? 'B' : 'A']).amount})`}.`);
    }

    // quick_draw: hráč B (jde druhý) dostane 1 kartu navíc na začátku svého 1. tahu
    let extraDraw = auraExtraDraw(ticks);   // Hvězdná observatoř
    if (this.abilities[this.activeSide].includes('quick_draw') && !this.quickDrawApplied[this.activeSide]) {
      this.quickDrawApplied[this.activeSide] = true;
      extraDraw = 1;
    }
    const deckBeforeDraw  = next.deck.length;
    const { burned, traps } = drawCards(next, TURN_HAND_DRAW + extraDraw, next.maxHandSize || 7);
    if (traps.length > 0 || burned.length > 0) {
      console.log(`[DRAW] game=${this.gameId} side=${this.activeSide} deckBefore=${deckBeforeDraw} deckAfter=${next.deck.length} traps=${traps.length} burned=${burned.length}`);
    }
    transformShapeShifters(next.hand, ALL_CARDS);

    const oppSideForOverdraw = this.activeSide === 'A' ? 'B' : 'A';
    for (const bc of burned) {
      this._send(this.activeSide, { type: 'CARD_LOST', cardId: bc.id, baseId: bc.baseId || bc.id, ...cardFace(bc),
        action: 'BURNED', isGenerated: bc.isGenerated || false, ownCard: true, fromOverdraw: true });
      this._send(oppSideForOverdraw, { type: 'CARD_LOST', cardId: bc.id, baseId: bc.baseId || bc.id, ...cardFace(bc),
        action: 'BURNED', isGenerated: bc.isGenerated || false, causedBySelf: true, fromOverdraw: true });
      this._log(`${this.name[this.activeSide]} přetáhl – ${bc.name} shořela.`);
    }
    // Pasty: injektuj placeholder C38, reportuj klientovi (oběma stranám), zkontroluj výhru
    const oppSideForTrap = this.activeSide === 'A' ? 'B' : 'A';
    for (const trap of traps) {
      // Samotná "Bomba" (C37) se jako událost NEHLÁSÍ – je to jen placeholder
      // v balíčku, aby šla cíleně odstranit (Likvidace). Klient by jinak ukázal
      // dvě spálené karty za jedno líznutí. Viditelná je jen exploze (C38).
      this._log(`${this.name[this.activeSide]} lízl past – ${trap.name} vybuchla.`);
      // Injektuj C38 placeholder a pošli CARD_LOST oběma stranám jako samostatný event
      // (NEstavíme lastPlayedCard – GAME_STATE musí přijít s null, aby nepřepsal
      //  sekvenční bomb display zpracovávaný s delay na klientu)
      const c38Tmpl = CARD_MAP.get('C38');
      if (c38Tmpl) {
        const c38Inst = { ...makeInstance(c38Tmpl), isGenerated: true };
        next.discardPile.push(c38Inst);
        this._send(this.activeSide, { type: 'CARD_LOST', cardId: c38Inst.id, baseId: c38Inst.baseId || c38Inst.id,
          action: 'BURNED', isGenerated: true, ownCard: true });
        this._send(oppSideForTrap, { type: 'CARD_LOST', cardId: c38Inst.id, baseId: c38Inst.baseId || c38Inst.id,
          action: 'BURNED', isGenerated: true });
      }
    }
    // Anuluj lastPlayedCard → GAME_STATE přijde s null → klient nenahradí ghost/bomb
    // display stálou "PLAYED" kartou z minulého tahu. Platí i pro obyčejné přetažení
    // (burned) bez pasti – dřív se resetovalo jen pro pasti, takže běžný overdraw na
    // začátku kola zůstal zamaskovaný předchozí zahranou kartou (lastPlayedCard se
    // nuluje jen v _handleEndTurn/_handleSkipTurn, ne při automatickém _advanceTurn()
    // po nekombo kartě – tzn. mohl přežít až sem).
    // Kartu, která tenhle tah PRÁVĚ ukončila, nechat žít (keepLastPlayed) –
    // jinak ji hráč, který ji zahrál, nikdy neuvidí ani v logu, kdykoli si
    // soupeř na začátku svého tahu lízne past nebo přetáhne. Klient si pořadí
    // zobrazení pohlídá sám: zahraná karta hned, ztráta až po ní.
    if ((traps.length > 0 || burned.length > 0) && !keepLastPlayed) {
      this.lastPlayedCard   = null;
      this.lastPlayedAction = null;
    }
    if (traps.length > 0) {
      const winner = checkWin(this.state.A, this.state.B, this.winTarget.A, this.winTarget.B);
      if (winner !== null) { this._endGame(winner); return; }
    }

    this._logFirst(`Tah ${this.turnNumber}: ${this.name[this.activeSide]}`);

    // Limit kol: po odehrání posledního kola rozhoduje výška hradu
    if (this.turnNumber > ROUND_LIMIT) {
      this._log(`Dosažen limit ${ROUND_LIMIT} kol – hra rozhodnuta výší hradu.`);
      this._endGame(resolveByHp(this.state.A, this.state.B));
      return;
    }

    // Win check (shouldn't happen mid-turn but be safe)
    const winner = checkWin(this.state.A, this.state.B, this.winTarget.A, this.winTarget.B);
    if (winner !== null) {
      this._endGame(winner);
      return;
    }

    this._startTurnTimerWhenReady();  // nejdřív nastav stav časovače, pak pošli stav
    this._sendStateBoth();
  }

  // ── Game over ──────────────────────────────────────────────────────────────

  _endGame(winner) {
    this.undelivered = { A: [], B: [] };
    this.finalMsgs   = { A: [], B: [] };   // konec hry pro oba, dokud ho appka nepotvrdí (server.js: pendingResults)
    this.phase   = 'ended';
    this._winner = winner;  // uložíme pro případ resendStateTo po reconnectu
    this._clearTurnTimer();
    this._clearReadyTimer();
    this._clearMulliganTimers();
    if (this._decisionTimer) { clearTimeout(this._decisionTimer); this._decisionTimer = null; }
    this.pendingDecision = null;

    let winnerName = null;
    if (winner === 'A') winnerName = this.name.A;
    else if (winner === 'B') winnerName = this.name.B;

    // ── Rating update ────────────────────────────────────────────────────────
    // Přátelský zápas (výzva) rating nemění
    const ratingResult = this.friendly ? null : ratingSystem.recordResult(
      this.deviceId.A, this.name.A,
      this.deviceId.B, this.name.B,
      winner,
      this.mode,
      this.gameId
    );
    // ratingResult = { deltaA, deltaB, newRatingA, newRatingB } | null

    // Čekající stavy z combo řetězce odešli hned teď – jinak by mohly dorazit až po
    // GAME_OVER a přepsat finální stav (s odhalenou rukou) starším.
    this._flushRevealQueue('A');
    this._flushRevealQueue('B');

    // Finální stav – odhal soupeřovu ruku pro review mód
    this._send('A', this._buildStateFor('A', true));
    this._send('B', this._buildStateFor('B', true));

    const base = {
      type:      'GAME_OVER',
      gameId:    this.gameId,  // odměnu za hru appka připíše jen jednou, i když výsledek přijde znovu
      winner,                // 'A' | 'B' | 'DRAW'
      winnerName,
      mode:      this.mode,
      reason:    this.endReason,
      friendly:  this.friendly || undefined,
    };

    // Přidej rating info pokud existuje (deviceId byl k dispozici)
    this._send('A', {
      ...base,
      youWin:       winner === 'A',
      ratingChange: ratingResult ? ratingResult.deltaA       : null,
      newRating:    ratingResult ? ratingResult.newRatingA   : null,
      ...this._statsAfter('A'),
    });
    this._send('B', {
      ...base,
      youWin:       winner === 'B',
      ratingChange: ratingResult ? ratingResult.deltaB       : null,
      newRating:    ratingResult ? ratingResult.newRatingB   : null,
      ...this._statsAfter('B'),
    });

    this._log(`Konec hry. Vítěz: ${winnerName || 'REMÍZA'}`);
    console.log(`[Game ${this.gameId}] ended – winner: ${winner}`);

    this._logger.logEnd(winner, compactState(this.state.A, this.state.B));
    this._logger.close();

    // Uvolni hráče – aby mohli znovu vstoupit do fronty
    if (this.onEnd) this.onEnd(this.gameId);
  }

  // ── Helpers ────────────────────────────────────────────────────────────────

  /**
   * Skóre obou hráčů v tomto módu už se započtenou hrou – okno statistik po zápase.
   * Absolutní hodnoty, takže opakované poslání (reconnect) nic nezapočte dvakrát.
   */
  _statsAfter(side) {
    const pack = (deviceId) => {
      const m = deviceId ? ratingSystem.getStats(deviceId)?.modes?.[this.mode] : null;
      return m ? { rating: m.rating, wins: m.wins || 0, losses: m.losses || 0, draws: m.draws || 0, games: m.games || 0 } : null;
    };
    return { myStats: pack(this.deviceId[side]), opponentStats: pack(this.deviceId[side === 'A' ? 'B' : 'A']) };
  }

  /** Serialize a player's hand for transmission (full card data for owner). */
  _serializeHand(side) {
    return this.state[side].hand.map(c => ({
      id:          c.id,
      // baseId = co se má VYKRESLIT (art/popis/efekty): pro Shapeshifter/Mirror/Klon
      // je to displayBaseId (transformovaná/kopírovaná karta), jinak skutečné baseId.
      baseId:       c.displayBaseId || c.baseId,
      // realBaseId = skutečná identita karty (C34/C41/C42) – klient z ní bere jméno
      // (Zrcadlo/Klon zůstávají pojmenované, Shapeshifter dostane jméno transformace).
      realBaseId:   c.baseId,
      morphKind:         c.morphKind || null,   // 'shape' | 'mirror' | 'clone' | null
      // Klon: efektivní cena originální karty (se slevou), klient přidá +1
      cloneSourceCost:   c.morphKind === 'clone' && c._cloneSourceEffectiveCost != null
                           ? c._cloneSourceEffectiveCost : undefined,
      name:         c.name,
      cost:         c.cost,
      costType:     c.costType,
      rarity:       c.rarity,
      isGenerated:  c.isGenerated  || false,
      costModifier: c.costModifier || 0,
      isCombo:      !!c.isCombo           // pro zástupnou kartu u klienta, který kartu nezná
    }));
  }

  /**
   * Doplní displayBaseId + morphKind na Mirror/Klon karty v ruce hráče [side]
   * podle naposledy zahrané karty (Mirror = soupeřova, Klon = vlastní).
   * Volá se v _buildStateFor před serializací ruky.
   */
  _stampMorphCards(side) {
    const self = this.state[side];
    const opp  = this.state[side === 'A' ? 'B' : 'A'];
    for (const c of self.hand) {
      if (!c.effects) continue;
      if (c.effects.some(fx => fx.type === 'Mirror')) {
        const src = opp.lastPlayedCard;
        c.displayBaseId = src ? (src.displayBaseId || src.baseId) : null;
        c.morphKind = 'mirror';
      } else if (c.effects.some(fx => fx.type === 'Clone')) {
        const src = self.lastPlayedCard;
        c.displayBaseId = src ? (src.displayBaseId || src.baseId) : null;
        c.morphKind = 'clone';
        // Efektivní cena původní karty (zohledňuje slevy) – klient přidá +1
        c._cloneSourceEffectiveCost = src
          ? Math.min(99, Math.max(0, (src.cost || 0) + (src.costModifier || 0)))
          : null;
      }
    }
  }

  /**
   * Build the state payload to send to one player.
   * @param {boolean} revealOppHand – true = odhal soupeřovu ruku (posílá se jen při konci hry)
   */
  /** Poslední zahraná karta; karty, které si hrající vzal do ruky (got), vidí jen on. */
  _lastPlayedFor(side) {
    if (!this.lastPlayedCard || !this.lastPlayedCard.got || this.lastPlayedBySide === side) return this.lastPlayedCard;
    const { got, ...open } = this.lastPlayedCard;
    return open;
  }

  _buildStateFor(side, revealOppHand = false) {
    const mySide  = side;
    const oppSide = side === 'A' ? 'B' : 'A';
    const my  = this.state[mySide];
    const opp = this.state[oppSide];

    // Doplň display data na Mirror/Klon karty v ruce (a soupeřově ruce při reveal)
    this._stampMorphCards(mySide);
    if (revealOppHand) this._stampMorphCards(oppSide);

    const oppStatePayload = {
      castleHP:        opp.castleHP,
      wallHP:          opp.wallHP,
      maxWall:         opp.maxWall || 40,
      resources:       { ...opp.resources },
      mines:           { ...opp.mines },
      mineBlockedTurns: mineBlockedTurns(opp),
      handSize:        opp.hand.length,
      deckSize:        opp.deck.length,
      discardSize:     opp.discardPile.length,
      maxHandSize:     opp.maxHandSize || 7,
      lastPlayedIdx:   this.lastPlayedBySide === oppSide ? this.lastPlayedCardIdx : null,
      castleSkin:      this.castleSkin[oppSide],
      wallSkin:        this.wallSkin[oppSide],
      bannerSkin:      (this.bannerSkin || {})[oppSide] || null,   // prapor soupeře (nastavuje server.js)
      auras:           (opp.auras || []).map(a => ({ ...a })),
      auraTickSeq:     opp.auraTickSeq || 0,
      lastAuraTick:    opp.lastAuraTick || [],
      cardAttackBoost: { ...(opp.cardAttackBoost || {}) },
      fatigueOn:       !!opp.fatigueOn,
      fatigue:         opp.fatigue || 0
    };

    // Při konci hry přidej skutečné karty soupeře – klient je zobrazí v review módu
    if (revealOppHand) {
      oppStatePayload.hand = this._serializeHand(oppSide);
    }

    return {
      type: 'GAME_STATE',
      gameId:     this.gameId,   // klient potřebuje gameId pro GAME_ACTION po restartu appky
      mySide:     side,          // klient potřebuje vědět, která strana je jeho
      background: this.background, // stejné pro oba hráče – vybráno serverem při matchmakingu
      handFocus:  true,          // server umí HAND_FOCUS
      emotes:     true,          // server umí EMOTE
      activeSide: this.activeSide,
      isMyTurn:   this.activeSide === side,
      turnEnding: !!this._turnEnding,   // tah právě skončil zahranou kartou, začátek dalšího přijde vzápětí
      passEndsGame: this._passEndsGame(side),   // popisek tlačítka: „Ukončení hry“ místo „Ukončit tah“
      turnNumber: this.turnNumber,
      myState: {
        castleHP:        my.castleHP,
        wallHP:          my.wallHP,
        maxWall:         my.maxWall || 40,
        resources:       { ...my.resources },
        mines:           { ...my.mines },
        mineBlockedTurns: mineBlockedTurns(my),
        pendingResources: (my.pendingResources || []).map(p => ({ ...p })),
        hand:            this._serializeHand(mySide),
        deckSize:        my.deck.length,
        uniqueDeck:      isUniqueDeck(my),   // záře karty Poslední svého rodu
        discardSize:     my.discardPile.length,
        maxHandSize:     my.maxHandSize || 7,
        discardUsed:     this.discardUsedThisTurn[mySide],
        auras:           (my.auras || []).map(a => ({ ...a })),
        auraTickSeq:     my.auraTickSeq || 0,
        lastAuraTick:    my.lastAuraTick || [],
        // Momentum: náhled poškození v popisu karty (útočné karty v tomto tahu, bonus/malus poškození)
        attackCardsThisTurn: my.attackCardsThisTurn || 0,
        damageBonus:     (my.attackBonusTurn || 0) - (my.damageMalusTurn || 0),
        cardAttackBoost: { ...(my.cardAttackBoost || {}) },
        fatigueOn:       !!my.fatigueOn,
        fatigue:         my.fatigue || 0
      },
      oppState:     oppStatePayload,
      myWinTarget:  this.winTarget[mySide],
      oppWinTarget: this.winTarget[oppSide],
      log:              [...this.lastLog, ...this.privateLog[side]],
      lastPlayedCard:   this._lastPlayedFor(side),
      lastPlayedAction: this.lastPlayedAction,
      lastPlayedByMe:   this.lastPlayedBySide === side,

      // ── Timer (relativní – eliminuje desynchronizaci hodin mezi zařízeními) ──
      // turnRemainingMs  = zbývající ms ve fázi tahu (0 pokud jsme ve fázi timebanku)
      // timebankMeMs     = zbývající ms v mém timebanku  (klesá jen ve fázi timebanku)
      // timebankOppMs    = zbývající ms v timebankuoponenta (statické, dokud není jeho tah)
      ...this._buildTimerFor(side)
    };
  }

  /**
   * Vrátí časové údaje relativní k okamžiku odeslání zprávy.
   * Klient si uloží čas přijetí a odpočítává od toho – bez závislosti
   * na synchronizaci hodin mezi zařízeními.
   *
   * turnRemainingMs  – zbývající ms ve fázi tahu (0 pokud jsme ve fázi timebanku)
   * timebankMeMs     – zbývající ms v mém timebanku
   * timebankOppMs    – zbývající ms v timebankuoponenta
   */
  _buildTimerFor(side) {
    const now      = Date.now();
    const actSide  = this.activeSide;
    const oppSide  = actSide === 'A' ? 'B' : 'A';

    let turnRemainingMs;
    let activeBankMs;

    if (this.turnPaused) {
      // Nový tah čeká na TURN_READY – odpočet stojí na plném čase
      turnRemainingMs = TURN_SECONDS * 1000;
      activeBankMs    = this.timebank[actSide] * 1000;
    } else if (this.timebankStartedAt !== null) {
      // Jsme ve fázi timebanku aktivního hráče
      turnRemainingMs = 0;
      activeBankMs    = Math.max(0, this.timebank[actSide] * 1000 - (now - this.timebankStartedAt));
    } else {
      // Jsme ve fázi tahu
      turnRemainingMs = Math.max(0, TURN_SECONDS * 1000 - (now - this.turnStartedAt));
      activeBankMs    = this.timebank[actSide] * 1000;
    }

    const oppBankMs = this.timebank[oppSide] * 1000;

    // Přeložit do perspektivy "side" (Me = já, Opp = soupeř)
    const isActivePlayer = side === actSide;
    return {
      turnRemainingMs,
      turnPaused:    this.turnPaused,
      timebankMeMs:  isActivePlayer ? activeBankMs : oppBankMs,
      timebankOppMs: isActivePlayer ? oppBankMs    : activeBankMs
    };
  }

  _sendStateBoth() {
    // Tahle zpráva je autoritativní a jde OBĚMA stranám HNED – vyprázdni proto
    // rozdělané "paced" fronty (viz _sendStateBothPaced), jinak by mohla dorazit
    // zastaralá zpožděná zpráva AŽ PO téhle (typicky: konec tahu hned po poslední
    // combo kartě) a klientovi na chvíli přehrát stav v nesprávném pořadí.
    // Vyprázdnit ≠ zahodit: čekající zprávy odejdou hned a v pořadí před touhle.
    this._flushRevealQueue('A');
    this._flushRevealQueue('B');
    const stateA = this._buildStateFor('A');
    const stateB = this._buildStateFor('B');
    console.log(`[DECK] game=${this.gameId} turn=${this.turnNumber} A.deck=${stateA.myState.deckSize} B.deck=${stateB.myState.deckSize} active=${this.activeSide}`);
    this._send('A', stateA);
    this._send('B', stateB);
    this.lastLog = [];
    this.privateLog = { A: [], B: [] };
    // lastPlayedCard se NEresetuje – zůstane viditelný, dokud ho nenahradí nová karta
  }

  /**
   * Vyprázdní čekající frontu paced-reveal zpráv pro [side] – ale NEZAHODÍ ji:
   * všechny čekající GAME_STATE odejdou HNED a v pořadí, teprve pak smí
   * odejít autoritativní zpráva volajícího. Pořadí tím zůstane správné
   * (kvůli tomu tu fronta původně byla mazána), ale nic se neztratí.
   *
   * Zahazování mělo ošklivý důsledek: soupeř zahrál kartu a hned ukončil tah,
   * čímž _sendStateBoth() smazal jeho ještě nedoručený reveal. Když navíc
   * druhý hráč vzápětí lízl past, _advanceTurn() vynuloval lastPlayedCard –
   * a zahraná karta se pak neobjevila NIKDE, ani v logu.
   */
  _flushRevealQueue(side) {
    const pending = this._revealQueue[side];
    this._revealQueue[side] = [];
    if (this._revealTimer[side]) {
      clearTimeout(this._revealTimer[side]);
      this._revealTimer[side] = null;
    }
    for (const payload of pending) this._sendNow(side, payload);
  }

  /**
   * Jako _sendStateBoth(), ale pro combo řetězec: hraje AKTIVNÍ hráč, takže JEHO
   * GAME_STATE jde vždy okamžitě (žádné umělé zpoždění vlastního hraní). SOUPEŘOVA
   * kopie ale prochází frontou s min. odstupem REVEAL_MIN_INTERVAL_MS – bez toho
   * šlo zahrát 2+ combo karty tak rychle po sobě, že soupeřův klient dostal druhé
   * GAME_STATE dřív, než stihl vykreslit/zaregistrovat to první, a zahrání si nevšiml.
   * Fronta (ne throttle/coalesce): každá jednotlivá karta se soupeři DORUČÍ, jen
   * s odstupem – nezahodí se ani se nesloučí do jedné "poslední" zprávy.
   */
  _sendStateBothPaced(actingSide) {
    const oppSide = actingSide === 'A' ? 'B' : 'A';
    this._send(actingSide, this._buildStateFor(actingSide));
    this._queueRevealFor(oppSide, this._buildStateFor(oppSide));
    this.lastLog = [];
    this.privateLog = { A: [], B: [] };
  }

  /** Zařadí GAME_STATE payload pro [side] do fronty a spustí/pokračuje její vyprazdňování. */
  _queueRevealFor(side, payload) {
    this._revealQueue[side].push(payload);
    this._pumpRevealQueue(side);
  }

  /**
   * Pošle další frontu čekající zprávu pro [side], pokud zrovna neběží odstup od
   * poslední. Po odeslání nastaví timer na REVEAL_MIN_INTERVAL_MS, po jehož
   * uplynutí se zavolá znovu – takže fronta se vyprazdňuje přesně tímhle tempem.
   */
  _pumpRevealQueue(side) {
    if (this._revealTimer[side]) return;               // odstup po předchozí zprávě ještě běží
    let payload = this._revealQueue[side].shift();
    // Ztráta patří ke stavu hned za ní – odejde bez odstupu
    while (payload && payload.type === 'CARD_LOST') { this._sendNow(side, payload); payload = this._revealQueue[side].shift(); }
    if (!payload) return;                               // fronta prázdná
    // Zpráva ve frontě čekala → čas v ní je starý; u téhož tahu ho obnov
    if (payload.activeSide === this.activeSide && !this.pendingDecision) Object.assign(payload, this._buildTimerFor(side));
    this._send(side, payload);
    this._revealTimer[side] = setTimeout(() => {
      this._revealTimer[side] = null;
      this._pumpRevealQueue(side);
    }, REVEAL_MIN_INTERVAL_MS);
  }

  _log(msg) {
    this.lastLog.push(msg);
  }

  // Prepends msg so it always appears at the bottom in the client's reversed (newest-first) display
  _logFirst(msg) {
    this.lastLog.unshift(msg);
  }

  // Přidá zprávu pouze do logu daného hráče – soupeř ji nevidí
  _logFor(side, msg) {
    this.privateLog[side].push(msg);
  }

  _send(side, obj) {
    // Ztracená karta nesmí předběhnout dřívější zahrání, která ještě čekají ve frontě
    if (obj.type === 'CARD_LOST' && this._revealQueue[side].length) { this._revealQueue[side].push(obj); return; }
    this._sendNow(side, obj);
  }

  _sendNow(side, obj) {
    const ws = this.ws[side];
    if (this.phase === 'ended') this.finalMsgs[side].push(obj);
    if (ws && ws.readyState === 1 /* OPEN */) {
      ws.send(JSON.stringify(obj));
    } else if (this.phase === 'ended') {
      // Hráč je zrovna odpojený → konec hry dostane po návratu (server.js: pendingResults)
      this.undelivered[side].push(obj);
    }
  }

  _sendError(side, msg) {
    this._send(side, { type: 'GAME_ERROR', msg });
  }
}

module.exports = { GameSession };
