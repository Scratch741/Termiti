'use strict';
/** Pravidla jedné hry (GameSession) bez sítě. Spuštění: npm test */
const { test, after } = require('node:test');
const assert = require('node:assert/strict');
const path   = require('path');
const { copyServer, removeCopy } = require('./helpers');

console.log = () => {};   // herní logy by zahltily výstup testů
const dir = copyServer();
const { GameSession } = require(path.join(dir, 'game', 'GameSession'));
const { validateDeckIds, ALL_CARDS } = require(path.join(dir, 'game', 'cards'));
const open = new Set();
after(() => {
  for (const g of open) if (g.phase !== 'ended') g._endGame('DRAW');
  // záznamy her se zavírají asynchronně
  setTimeout(() => removeCopy(dir), 200);
});

let seq = 0;
function startGame({ mode = 'super_random' } = {}) {
  const ws = () => ({ readyState: 1, sent: [], send(s) { this.sent.push(JSON.parse(s)); } });
  const a = ws(), b = ws();
  const g = new GameSession('test' + ++seq, a, 'Ada', b, 'Bob', null, null, () => {}, mode);
  g.start();
  g.handleMulligan('A', []);
  g.handleMulligan('B', []);
  open.add(g);
  return { g, a, b };
}

// Odmítnutá akce nesmí zastavit odpočet (soupeř by čekal bez limitu)
const rejected = {
  'karta, která není v ruce': g => g.handleAction('A', 'PLAY_CARD', { cardId: 'neexistuje' }),
  'zahození karty, která není v ruce': g => g.handleAction('A', 'DISCARD_CARD', { cardId: 'neexistuje' }),
  'neznámá akce': g => g.handleAction('A', 'NESMYSL', {}),
  'nedostatek surovin': g => {
    const card = g.state.A.hand[0];
    Object.assign(card, { cost: 99, isXCost: false, costModifier: 0 });
    g.handleAction('A', 'PLAY_CARD', { cardId: card.id });
  },
  'druhé zahození v kole': g => {
    g.discardUsedThisTurn.A = true;
    g.handleAction('A', 'DISCARD_CARD', { cardId: g.state.A.hand[0].id });
  },
};
for (const [name, act] of Object.entries(rejected)) {
  test(`odpočet běží dál po odmítnuté akci: ${name}`, () => {
    const { g, a } = startGame();
    g.handleAction('A', 'TURN_READY', {});
    g.turnStartedAt -= 20_000;   // hráč už 20 s přemýšlí
    a.sent.length = 0;
    act(g);
    assert.ok(a.sent.some(m => m.type === 'GAME_ERROR'), 'akce měla být odmítnuta');
    assert.equal(g.activeSide, 'A');
    assert.ok(g._turnTimer, 'odpočet stojí');
    const left = g._buildTimerFor('A').turnRemainingMs;
    assert.ok(left > 20_000 && left <= 25_000, `zbývá ${left} ms, čekáno do 25 s`);
  });
}

test('oba hráči začínají tah s plným časem a TURN_TIMER říká, čí je', () => {
  const { g, a, b } = startGame();
  for (const [side, turn] of [['A', 1], ['B', 1], ['A', 2], ['B', 2]]) {
    assert.equal(g.activeSide, side); assert.equal(g.turnNumber, turn);
    for (const ws of [a, b]) {
      const st = ws.sent.filter(m => m.type === 'GAME_STATE').pop();
      assert.equal(st.activeSide, side); assert.equal(st.turnPaused, true); assert.equal(st.turnRemainingMs, 45_000);
      ws.sent.length = 0;
    }
    g.handleAction(side, 'TURN_READY', { turn });
    for (const ws of [a, b]) {
      const t = ws.sent.find(m => m.type === 'TURN_TIMER');
      assert.equal(t.activeSide, side); assert.ok(t.turnRemainingMs > 44_900 && t.turnRemainingMs <= 45_000);
    }
    g.turnStartedAt -= 12_000;   // hráč 12 s přemýšlel
    g.handleAction(side, 'END_TURN', {});
  }
});

test('odpočet tahu se bez TURN_READY rozběhne nejpozději po 8 s', (t) => {
  t.mock.timers.enable({ apis: ['setTimeout', 'Date'], now: Date.now() });
  const { g, b } = startGame();
  b.sent.length = 0;
  t.mock.timers.tick(7_900);
  assert.ok(!b.sent.some(m => m.type === 'TURN_TIMER'));
  t.mock.timers.tick(100);
  assert.equal(b.sent.filter(m => m.type === 'TURN_TIMER').length, 1);
  g._endGame('DRAW');
});

test('zpožděný stav comba nese aktuální čas, ne čas z fronty', () => {
  const { g, b } = startGame();
  g.handleAction('A', 'TURN_READY', { turn: 1 });
  b.sent.length = 0;
  g._sendStateBothPaced('A'); g._sendStateBothPaced('A');   // druhý čeká ve frontě
  g.turnStartedAt -= 5_000;
  clearTimeout(g._revealTimer.B); g._revealTimer.B = null; g._pumpRevealQueue('B');
  const left = b.sent.filter(m => m.type === 'GAME_STATE').map(m => m.turnRemainingMs);
  assert.equal(left.length, 2);
  assert.ok(left[1] <= 40_000, `zbývá ${left[1]} ms`);
});

test('po odmítnuté akci tah opravdu vyprší', (t) => {
  t.mock.timers.enable({ apis: ['setTimeout', 'Date'], now: Date.now() });
  const { g } = startGame();
  g.handleAction('A', 'TURN_READY', {});
  g.handleAction('A', 'PLAY_CARD', { cardId: 'neexistuje' });
  t.mock.timers.tick(45_000);
  assert.equal(g.activeSide, 'A', 'nejdřív se čerpá časová rezerva');
  t.mock.timers.tick(60_000);
  assert.equal(g.activeSide, 'B');
  g._endGame('DRAW');
});

test('opakované neplatné akce nenatáhnou časovou rezervu', (t) => {
  t.mock.timers.enable({ apis: ['setTimeout', 'Date'], now: Date.now() });
  const { g } = startGame();
  g.handleAction('A', 'TURN_READY', {});
  t.mock.timers.tick(45_000);
  for (let i = 0; i < 70 && g.activeSide === 'A'; i++) {
    g.handleAction('A', 'NESMYSL', {});
    t.mock.timers.tick(1);     // rozběhne se fáze rezervy (setTimeout 0)…
    t.mock.timers.tick(999);   // …a hráč z ní čerpá
  }
  assert.equal(g.activeSide, 'B');
  g._endGame('DRAW');
});

test('výjimka při zpracování akce odpočet nezastaví', () => {
  const { g } = startGame();
  g.handleAction('A', 'TURN_READY', {});
  g._handlePlayCard = () => { throw new Error('test'); };
  assert.throws(() => g.handleAction('A', 'PLAY_CARD', {}), /test/);
  assert.ok(g._turnTimer);
});

test('hráč mimo tah nemůže hrát a odpočet neovlivní', () => {
  const { g, b } = startGame();
  g.handleAction('A', 'TURN_READY', {});
  const timer = g._turnTimer;
  g.handleAction('B', 'PLAY_CARD', { cardId: g.state.B.hand[0].id });
  assert.equal(b.sent.at(-1).type, 'GAME_ERROR');
  assert.equal(g._turnTimer, timer);
});

test('balíček: neplatné složení se odmítne', () => {
  assert.ok(validateDeckIds(['001']));
  assert.ok(validateDeckIds(Array(30).fill('001')));
  assert.ok(validateDeckIds(Array(30).fill('neznama')));
  const deck = [];
  for (const c of ALL_CARDS) {
    if (c.isPlaceholder || c.effects.some(e => e.type === 'TrapOnDraw')) continue;
    if (deck.length < 30) deck.push(c.id);
  }
  assert.equal(validateDeckIds(deck), null);
});

test('náhodné hry vždy skončí a stav zůstane platný', () => {
  const pick = arr => arr[Math.floor(Math.random() * arr.length)];
  for (let n = 0; n < 150; n++) {
    const { g, a, b } = startGame({ mode: n % 2 ? 'normal' : 'super_random' });
    let steps = 0, last = '';
    while (g.phase !== 'ended') {
      assert.ok(++steps < 3000, `hra neskončila, naposledy ${last}`);
      const side = g.activeSide, hand = g.state[side].hand;
      if (g.pendingDecision) {
        const p = g.pendingDecision;
        const o = pick(p.options.length ? p.options : (p.resourceOptions || p.effect.options)) || {};
        last = p.effect.type;
        g.handleAction(p.side, 'DECISION_RESPONSE', { chosenId: o.id || o.resType });
      } else if (!hand.length || Math.random() < 0.12) {
        last = 'konec tahu';
        g.handleAction(side, hand.length ? 'END_TURN' : 'SKIP_TURN', {});
      } else {
        const c = pick(hand);
        last = c.baseId;
        g.handleAction(side, Math.random() < 0.1 ? 'DISCARD_CARD' : 'PLAY_CARD', { cardId: c.id });
      }
      assert.ok(g.phase === 'ended' || g.pendingDecision || g._turnTimer || g._readyTimer, `bez odpočtu po ${last}`);
      for (const s of [g.state.A, g.state.B]) {
        for (const v of [s.wallHP, ...Object.values(s.resources), ...Object.values(s.mines)])
          assert.ok(Number.isFinite(v) && v >= 0, `hodnota ${v} po ${last}`);
        assert.ok(Number.isFinite(s.castleHP), `hrad ${s.castleHP} po ${last}`);
        assert.ok(s.hand.length <= (s.maxHandSize || 7), `ruka ${s.hand.length} po ${last}`);
        const ids = [...s.hand, ...s.deck, ...s.discardPile].map(c => c.id);
        assert.equal(new Set(ids).size, ids.length, `dvojí ID karty po ${last}`);
      }
      a.sent.length = b.sent.length = 0;
    }
  }
});

test('limit kol: 60. kolo se ještě dohraje, pak vyhraje vyšší hrad', () => {
  const { g } = startGame();
  g.turnNumber = 59;
  g.activeSide = 'B';
  g.state.A.castleHP = 40;
  g.state.B.castleHP = 30;
  g.handleAction('B', 'END_TURN', {});
  assert.equal(g.turnNumber, 60);
  assert.notEqual(g.phase, 'ended', '60. kolo se má dohrát');
  g.handleAction('A', 'END_TURN', {});
  assert.notEqual(g.phase, 'ended', 'soupeř má mít svůj 60. tah');
  let winner = null;
  const end = g._endGame.bind(g);
  g._endGame = w => { winner = w; end(w); };
  g.handleAction('B', 'END_TURN', {});
  assert.equal(g.phase, 'ended');
  assert.equal(winner, 'A');
});

test('Únava: líznutí z prázdného balíčku ubírá hrad, přeskočení hru neukončí', () => {
  for (const mode of ['normal', 'super_random']) {
    const { g, a } = startGame({ mode });
    g.state.A.deck = []; g.state.B.deck = [];
    const hrad = { A: g.state.A.castleHP, B: g.state.B.castleHP };
    for (const side of ['A', 'B', 'A', 'B']) {
      assert.equal(g._buildStateFor(side).passEndsGame, false);
      g.handleAction(side, 'SKIP_TURN', {});
      assert.equal(g.phase, 'playing');
    }
    assert.equal(g.state.B.castleHP, hrad.B - 2 - 4);
    assert.equal(g.state.A.castleHP, hrad.A - 2 - 4);
    const st = a.sent.filter(m => m.type === 'GAME_STATE').at(-1);
    assert.deepEqual([st.myState.fatigueOn, st.myState.fatigue, st.oppState.fatigue], [true, 4, 4]);
    g.state.B.castleHP = 6;                       // třetí Únava bere 6
    g.handleAction('A', 'SKIP_TURN', {});
    assert.equal(g.phase, 'ended');
    assert.equal(g._winner, 'A');
  }
});

test('bez Únavy předání tahu ukončí hru, jen když soupeř přeskočil, nebo v posledním tahu', () => {
  const { g } = startGame();
  g.state.A.fatigueOn = g.state.B.fatigueOn = false;
  const flag = side => g._buildStateFor(side).passEndsGame;
  g.activeSide = 'A';
  assert.equal(flag('A'), false, 'plné balíčky');
  g.state.A.deck = []; g.state.B.deck = [];
  assert.equal(flag('A'), false, 'soupeř ještě nepřeskočil');
  g.handleAction('A', 'SKIP_TURN', {});
  assert.notEqual(g.phase, 'ended');
  assert.equal(flag('A'), false, 'není na tahu');
  assert.equal(flag('B'), true, 'soupeř přeskočil');
  g.actedThisTurn.B = true;
  assert.equal(flag('B'), false, 'po zahrané kartě se tah jen předá');
  g.turnNumber = 60;
  assert.equal(flag('B'), true, 'poslední tah posledního kola');
  g.turnNumber = 5; g.actedThisTurn.B = false;
  g.handleAction('B', 'SKIP_TURN', {});
  assert.equal(g.phase, 'ended');
});

// Podpora aur a kleteb (188–193)
function playCard(g, id) {
  const { makeInstance, CARD_MAP } = require(path.join(dir, 'game', 'cards'));
  const card = makeInstance(CARD_MAP.get(id));
  const s = g.state.A;
  s.hand.push(card); s.resources[card.costType] = 20;
  g.handleAction('A', 'TURN_READY', {});
  g.handleAction('A', 'PLAY_CARD', { cardId: card.id });
  return card;
}
const lastMsg = (ws, type) => ws.sent.filter(m => m.type === type).pop();

test('Lovec duší: vybraná kletba dopadne na soupeře, volba mimo nabídku propadne', () => {
  for (const cheat of [false, true]) {
    const { g, a } = startGame();
    g.state.A.auras.push({ kind: 'CODEX', turnsLeft: 1, amount: 1 });   // +1 kolo: i Kletba (1) přežije začátek soupeřova tahu
    playCard(g, '188');
    const req = lastMsg(a, 'DECISION_REQUEST');
    assert.equal(req.effectType, 'DecisionCastAura');
    assert.equal(req.curse, true);
    assert.equal(req.options.length, 4);
    assert.ok(req.options.every(o => o.id.startsWith('__cast_') && o.auraTurns > 0 && o.auraAmount != null));
    g._handleDecisionResponse('A', { chosenId: cheat ? '__cast_FREEZE' : req.options[1].id });
    assert.deepEqual(g.state.B.auras.map(x => '__cast_' + x.kind), cheat ? [] : [req.options[1].id]);
  }
});

test('Runový kameník a Probuzení run: vybraná aura platí pro hrajícího', () => {
  for (const id of ['190', '193']) {
    const { g, a } = startGame();
    playCard(g, id);
    const req = lastMsg(a, 'DECISION_REQUEST');
    assert.equal(req.curse, false);
    g._handleDecisionResponse('A', { chosenId: req.options[0].id });
    assert.deepEqual(g.state.A.auras.map(x => '__cast_' + x.kind), [req.options[0].id]);
  }
});

test('Kniha kleteb nabízí jen karty s kletbou', () => {
  const { g, a } = startGame();
  playCard(g, '192');
  const req = lastMsg(a, 'DECISION_REQUEST');
  assert.equal(req.options.length, 4);
  for (const o of req.options) assert.ok(ALL_CARDS.find(c => c.id === o.baseId).effects.some(e => e.type === 'AddAura' && e.onOpponent));
});

test('Prokletá brána: útočník dostane kletbu jen jednou za tah', () => {
  const { applyEffects, createPlayerState, addAura, generateResources } = require(path.join(dir, 'game', 'engine'));
  const me = createPlayerState([]), att = createPlayerState([]);
  me.wallHP = 30; addAura(me, 'CURSED_GATE', 2, 1);
  const hit = () => applyEffects([{ type: 'AttackPlayer', amount: 5 }], att, me, new Map(), null);
  hit(); hit();
  assert.equal(att.auras.length, 1);
  generateResources(me); hit();
  assert.equal(att.auras.length, 2);
});

test('kopie Zrcadla nebo Klonu, který neměl co kopírovat, se nezacyklí', () => {
  const { applyEffects, createPlayerState } = require(path.join(dir, 'game', 'engine'));
  const me = createPlayerState([]), opp = createPlayerState([]);
  const mirror = { effects: [{ type: 'Mirror' }] }, clone = { effects: [{ type: 'Clone' }] };
  me.lastPlayedCard = clone; opp.lastPlayedCard = mirror;
  const magic = me.resources.MAGIC;
  applyEffects(mirror.effects, me, opp, new Map(), null);
  applyEffects(clone.effects, me, opp, new Map(), null);
  assert.equal(me.resources.MAGIC, magic + 2);
});

test('Praporečník lízne jen kartu s aurou; bez ní nelízne nic', () => {
  for (const withAura of [false, true]) {
    const { g } = startGame();
    const plain = g.state.A.deck.concat(g.state.A.hand).find(c => !c.effects.some(e => e.type === 'AddAura' || e.type === 'Ward'));
    g.state.A.deck = [{ ...plain, id: 'x1' }, { ...plain, id: 'x2' }];
    if (withAura) g.state.A.deck.push({ ...plain, id: 'aura', effects: [{ type: 'AddAura', kind: 'FORGE', turns: 3, amount: 3 }] });
    g.state.A.hand = [];
    playCard(g, '189');
    assert.deepEqual(g.state.A.hand.map(c => c.id), withAura ? ['aura'] : []);
    assert.equal(g.state.A.deck.length, 2);
  }
});

test('Zloděj run ukradne vybranou auru; bez aur dá chaos', () => {
  const { g, a, b } = startGame();
  g.state.B.auras.push({ kind: 'FORGE', turnsLeft: 3, amount: 3 }, { kind: 'SHRINE', turnsLeft: 2, amount: 3 }, { kind: 'PLAGUE', turnsLeft: 3, amount: 3 });
  playCard(g, '195');
  const req = lastMsg(a, 'DECISION_REQUEST');
  assert.equal(req.effectType, 'DecisionStealAura');
  assert.deepEqual(req.options.map(o => o.id), ['__aura_opp_FORGE', '__aura_opp_SHRINE']);
  assert.ok(lastMsg(b, 'OPPONENT_DECIDING'), 'soupeř ví, že se vybírá');
  assert.ok(!lastMsg(a, 'OPPONENT_DECIDING'));
  g._handleDecisionResponse('A', { chosenId: '__aura_opp_SHRINE' });
  assert.ok(g.state.A.auras.some(x => x.kind === 'SHRINE'));
  assert.ok(!g.state.B.auras.some(x => x.kind === 'SHRINE'));
  const h = startGame(); const before = h.g.state.A.resources.CHAOS;
  playCard(h.g, '195');
  assert.equal(h.g.state.A.resources.CHAOS, before + 3);
});

test('Otrávený šíp sesílá vlastní kletbu, která běží vedle Moru', () => {
  const { applyEffects, applyAuraTicks, generateResources } = require(path.join(dir, 'game', 'engine'));
  const { g } = startGame();
  const card = id => ALL_CARDS.find(c => c.id === id);
  const [me, opp] = [g.state.A, g.state.B];
  opp.auras = []; opp.castleHP = 40; opp.wallHP = 0;
  applyEffects([...card('C50').effects, ...card('196').effects], me, opp, new Map(), null);
  assert.deepEqual(opp.auras.map(a => [a.kind, a.turnsLeft, a.amount]), [['PLAGUE', 3, 3], ['POISON', 2, 2]]);
  const hp = opp.castleHP;
  applyAuraTicks(generateResources(opp), opp, me);
  assert.equal(opp.castleHP, hp - 5);
});

test('Rozbahněná cesta sesílá vlastní kletbu, která běží vedle Ochromení', () => {
  const { applyEffects, applyAuraTicks, generateResources } = require(path.join(dir, 'game', 'engine'));
  const { g } = startGame();
  const card = id => ALL_CARDS.find(c => c.id === id);
  const [me, opp] = [g.state.A, g.state.B];
  opp.auras = []; me.castleHP = 40; me.wallHP = 0;
  applyEffects([...card('163').effects, ...card('197').effects], me, opp, new Map(), null);
  assert.deepEqual(opp.auras.map(a => [a.kind, a.turnsLeft, a.amount]), [['CRIPPLE', 2, 3], ['MUD', 2, 2]]);
  applyAuraTicks(generateResources(opp), opp, me);
  me.wallHP = 0; const hp = me.castleHP;
  applyEffects([{ type: 'AttackPlayer', amount: 8 }], opp, me, new Map(), null);
  assert.equal(me.castleHP, hp - 3);   // 8 − 3 − 2
});

test('konec hry pošle oběma skóre už se započtenou hrou, i po opětovném připojení', () => {
  const { g, a, b } = startGame();
  g.deviceId = { A: 'test-ada', B: 'test-bob' };
  g._endGame('A');
  const won  = { rating: 1025, wins: 1, losses: 0, draws: 0, games: 1 };
  const lost = { rating: lastMsg(b, 'GAME_OVER').newRating, wins: 0, losses: 1, draws: 0, games: 1 };
  assert.deepEqual(lastMsg(a, 'GAME_OVER').myStats, won);
  assert.deepEqual(lastMsg(a, 'GAME_OVER').opponentStats, lost);
  assert.deepEqual(lastMsg(b, 'GAME_OVER').myStats, lost);
  assert.deepEqual(lastMsg(b, 'GAME_OVER').opponentStats, won);
  a.sent.length = 0;
  g.resendStateTo('A', a);
  assert.deepEqual(lastMsg(a, 'GAME_OVER').opponentStats, lost);
});

test('Obří pavouk: 9, proti prokletému soupeři 16', () => {
  const { applyEffects } = require(path.join(dir, 'game', 'engine'));
  for (const [cursed, dmg] of [[false, 9], [true, 16]]) {
    const { g } = startGame(); const [me, opp] = [g.state.A, g.state.B];
    opp.castleHP = 40; opp.wallHP = 0; opp.auras = cursed ? [{ kind: 'MUD', turnsLeft: 1, amount: 2 }] : [];
    applyEffects(ALL_CARDS.find(c => c.id === '198').effects, me, opp, new Map(), null);
    assert.equal(opp.castleHP, 40 - dmg);
  }
});

test('Pavoučí síť: oběť zahraje v tahu jen 1 kartu, ani combo tah neprodlouží', () => {
  const { applyAuraTicks, generateResources } = require(path.join(dir, 'game', 'engine'));
  const combo = ALL_CARDS.find(c => c.isCombo && c.costType === 'ATTACK' && c.effects.every(f => f.type === 'AttackPlayer')).id;
  for (const web of [false, true]) {
    const h = startGame(); const s = h.g.state.A;
    s.auras = web ? [{ kind: 'WEB', turnsLeft: 2, amount: 1 }] : []; applyAuraTicks(generateResources(s), s, h.g.state.B);
    playCard(h.g, combo);
    assert.equal(h.g.activeSide === 'A' && !h.g._turnEnding, !web);
  }
});

test('log: kletby Sinistera vidí oba, karty z Temného kodexu jen majitel', () => {
  const h = startGame(); h.g.state.B.auras = []; playCard(h.g, '184');
  assert.equal(h.g.lastPlayedCard.casts.length, 3);
  assert.deepEqual(h.g._buildStateFor('B').lastPlayedCard.casts, h.g.lastPlayedCard.casts);
  const k = startGame(); playCard(k.g, '185');
  assert.equal(k.g._buildStateFor('A').lastPlayedCard.got.length, 2);
  assert.equal('got' in k.g._buildStateFor('B').lastPlayedCard, false);
});

test('Nekromant posílá hodnotu, se kterou zaútočil', () => {
  const id = ALL_CARDS.find(c => c.effects.some(f => f.type === 'AttackPerDiscard')).id;
  const h = startGame(); h.g.state.A.attackBonusTurn = 2; playCard(h.g, id);
  const l = h.g._buildStateFor('B').lastPlayedCard;
  assert.equal(l.pv, h.g.state.A.discardPile.length); assert.equal(l.pvBonus, 2);
});

test('aura za zahranou kartu platí i v posledním tahu jako „0“ a smaže se na jeho konci', () => {
  const { generateResources, perCardGains, expireAuras } = require(path.join(dir, 'game', 'engine'));
  for (const kind of ['DRUMS', 'ZEAL', 'FLOW']) {
    const s = startGame().g.state.A; s.auras = [{ kind, turnsLeft: 2, amount: 2 }]; s.gainResourcePerCardPlayed = [];
    generateResources(s); assert.equal(perCardGains(s).length, 1);
    generateResources(s); assert.equal(s.auras[0].turnsLeft, 0); assert.equal(perCardGains(s).length, 1);
    expireAuras(s); assert.equal(perCardGains(s).length, 0);
  }
});

// ── Nálezy revize 2026-12-24 ────────────────────────────────────────────────
const byId = id => ALL_CARDS.find(c => c.id === id);
let inst = 0;
const card = (id, extra = {}) => ({ ...byId(id), id: `${id}_t${++inst}`, baseId: id, ...extra });
/** Hráč A na tahu s danou rukou a dost surovinami. */
function onTurn(hand) {
  const x = startGame();
  x.g.activeSide = 'A';
  const s = x.g.state.A;
  s.hand = hand; s.deck = []; x.g.state.B.auras = []; s.auras = [];
  for (const r of ['MAGIC', 'ATTACK', 'STONES', 'CHAOS']) s.resources[r] = 30;
  return x;
}

test('Vzpomínka s plnou rukou kartu neztratí', () => {
  const { g } = onTurn([card('110'), ...Array.from({ length: 8 }, () => card('002'))]);
  const lost = card('051');
  g.state.A.discardPile = [lost];
  g.handleAction('A', 'PLAY_CARD', { cardId: g.state.A.hand[0].id });
  g.handleAction('A', 'DECISION_RESPONSE', { chosenId: lost.id });
  const all = [...g.state.A.hand, ...g.state.A.discardPile];
  assert.ok(all.some(c => c.baseId === '051'));
});

test('odmítnutá karta nezmění příznaky přeskočení', () => {
  const { g } = onTurn([card('002')]);
  g.skippedEmptyDeck.A = true; g.actedThisTurn.A = false;
  g.handleAction('A', 'PLAY_CARD', { cardId: 'neexistuje' });
  g.handleAction('A', 'DISCARD_CARD', { cardId: 'neexistuje' });
  assert.equal(g.skippedEmptyDeck.A, true);
  assert.equal(g.actedThisTurn.A, false);
});

test('Klon útočné karty se počítá jako útok', () => {
  const { g } = onTurn([card('C42')]);
  g.state.A.lastPlayedCard = card('007');
  g.state.A.attackCardsThisTurn = 0;
  let seen = null;
  Object.defineProperty(g.state.A, 'lastPlayedType', { set(v) { seen = v; }, get() { return seen; }, configurable: true });
  g.handleAction('A', 'PLAY_CARD', { cardId: g.state.A.hand[0].id });
  assert.equal(seen, 'Útok');
});

test('Měňavec si při proměně nechá slevu', () => {
  const { transformShapeShifters } = require(path.join(dir, 'game', 'engine'));
  const hand = [card('C34', { costModifier: -2, isGenerated: true })];
  transformShapeShifters(hand, ALL_CARDS, true);
  assert.equal(hand[0].costModifier, -2);
  assert.equal(hand[0].isGenerated, true);
  assert.ok(hand[0].displayBaseId);
});

test('odpojenému hráči zůstane konec hry na později', () => {
  const { g, a, b } = startGame();
  a.readyState = 3;
  g._endGame('B');
  assert.ok(g.undelivered.A.some(m => m.type === 'GAME_OVER' && m.youWin === false));
  assert.equal(g.undelivered.B.length, 0);
  assert.ok(b.sent.some(m => m.type === 'GAME_OVER'));
});

test('dotyk karty v ruce vidí soupeř jako pořadí, ne kartu, a odpočet se nehne', () => {
  const { g, a, b } = startGame();
  g.handleAction('A', 'TURN_READY', {});
  const timer = g._turnTimer;
  a.sent.length = b.sent.length = 0;
  const card = g.state.A.hand[2];
  g.handleAction('A', 'HAND_FOCUS', { cardId: card.id });
  g.handleAction('A', 'HAND_FOCUS', { cardId: card.id });
  g.handleAction('A', 'HAND_FOCUS', { cardId: card.id, mode: 'play' });
  g.handleAction('A', 'HAND_FOCUS', { cardId: card.id, mode: 'discard' });
  g.handleAction('A', 'HAND_FOCUS', { cardId: card.id, mode: 'cokoli' });
  g.handleAction('A', 'HAND_FOCUS', { cardId: '' });
  g.handleAction('B', 'HAND_FOCUS', { cardId: g.state.B.hand[0].id });   // i mimo tah
  assert.deepEqual(b.sent, [
    { type: 'OPPONENT_FOCUS', idx: 2, mode: 'look' }, { type: 'OPPONENT_FOCUS', idx: 2, mode: 'play' },
    { type: 'OPPONENT_FOCUS', idx: 2, mode: 'discard' }, { type: 'OPPONENT_FOCUS', idx: 2, mode: 'look' },
    { type: 'OPPONENT_FOCUS', idx: -1, mode: 'look' }]);
  assert.deepEqual(a.sent, [{ type: 'OPPONENT_FOCUS', idx: 0, mode: 'look' }]);
  assert.equal(g._turnTimer, timer);
});

test('zprávy v zápase: jen ze seznamu, s rozestupem a limitem, odpočet se nehne', t => {
  const { g, a, b } = startGame();
  let now = 1_000_000;
  t.mock.method(Date, 'now', () => now);
  const timer = g._turnTimer;
  a.sent.length = b.sent.length = 0;
  for (const id of [6, -1, 1.5, '1', null, undefined]) g.handleAction('A', 'EMOTE', { id });
  assert.deepEqual(b.sent, []);
  g.handleAction('A', 'EMOTE', { id: 0 });
  g.handleAction('B', 'EMOTE', { id: 5 });                    // limity má každý svoje, jde i mimo tah
  now += 4_000; g.handleAction('A', 'EMOTE', { id: 1 });      // moc brzy
  now += 1_000; g.handleAction('A', 'EMOTE', { id: 2 });
  now += 5_000; g.handleAction('A', 'EMOTE', { id: 3 });
  now += 5_000; g.handleAction('A', 'EMOTE', { id: 4 });      // čtvrtá za minutu
  now += 46_000; g.handleAction('A', 'EMOTE', { id: 5 });
  assert.deepEqual(b.sent, [0, 2, 3, 5].map(id => ({ type: 'OPPONENT_EMOTE', id })));
  assert.deepEqual(a.sent, [{ type: 'OPPONENT_EMOTE', id: 5 }]);
  assert.equal(g._turnTimer, timer);
});

test('vybraná karta při plné ruce skončí v odkládacím balíčku, neztratí se', () => {
  const full = () => Array.from({ length: 8 }, () => card('002'));
  // zdroj nabídky → jak se karta pozná v odkládacím balíčku
  const cases = {
    DecisionChooseType: s => { s.deck = []; return '007'; },
    DecisionMine:       s => { s.deck = []; return '007'; },
    SmartJoker:         s => { s.deck = []; return '007'; },
    DecisionFromDeck:   s => { s.deck = [card('051')]; return s.deck[0].id; }
  };
  for (const [type, prepare] of Object.entries(cases)) {
    const { g } = onTurn(full());
    const s = g.state.A; s.discardPile = [];
    const chosenId = prepare(s);
    g.pendingDecision = { effect: { type }, options: [{ id: chosenId, name: 'x' }], isCombo: true };
    g.pendingDecision.side = 'A';
    g._resolveDecision('A', chosenId);
    assert.equal(s.hand.length, 8, type);
    assert.equal(s.discardPile.length, 1, type);
  }
});

/** Nechá aktivnímu hráči dojít čas tahu (bez čekání). */
const expire = g => { const side = g.activeSide; clearTimeout(g._turnTimer); g._turnTimer = null; g._turnTimedOut(side); };

test('výpadek soupeře nezastaví mou hru ani čas', () => {
  const { g, a } = startGame();
  g.handleAction('A', 'TURN_READY', {});
  const timer = g._turnTimer;
  g.playerAway('B');
  assert.equal(g._turnTimer, timer);
  assert.deepEqual(lastMsg(a, 'OPPONENT_AWAY'), { type: 'OPPONENT_AWAY', missed: 0, maxMissed: 4 });
  g.handleAction('A', 'SKIP_TURN', {});
  assert.equal(g.activeSide, 'B');
  assert.ok(g._turnTimer && !g.turnPaused);                        // na animace se nečeká
  assert.ok(g._buildTimerFor('A').turnRemainingMs > 44000);        // první tah má plný čas
});

test('propadlý tah odpojeného zkrátí další na 15 s, po čtvrtém se mu rozpadne hrad', () => {
  const { g, a } = startGame();
  g.playerAway('B');
  for (let missed = 1; missed <= 4; missed++) {
    g.handleAction('A', 'SKIP_TURN', {});
    const left = g._buildTimerFor('A').turnRemainingMs;
    assert.ok(missed === 1 ? left > 44000 : left > 14000 && left <= 15000, `tah ${missed}: ${left}`);
    assert.equal(g.phase, 'playing');
    expire(g);
    if (missed < 4) { assert.equal(g.activeSide, 'A'); assert.equal(lastMsg(a, 'OPPONENT_AWAY').missed, missed); }
  }
  assert.equal(g.phase, 'ended');
  const over = lastMsg(a, 'GAME_OVER');
  assert.ok(over.youWin); assert.equal(over.reason, 'AWAY');
  assert.equal(lastMsg(a, 'GAME_STATE').oppState.castleHP, 0);
});

test('návrat ve zkráceném tahu doplní čas a první akce smaže promeškané tahy', () => {
  const { g, a, b } = startGame();
  g.playerAway('B');
  g.handleAction('A', 'SKIP_TURN', {}); expire(g); g.handleAction('A', 'SKIP_TURN', {});
  g.resendStateTo('B', b);
  assert.ok(g._buildTimerFor('B').turnRemainingMs > 44000);
  assert.ok(lastMsg(a, 'GAME_STATE').turnRemainingMs > 44000);
  g.playerAway('B'); g.resendStateTo('B', b);                      // dalším výpadkem čas nenaroste
  assert.ok(g._buildTimerFor('B').turnRemainingMs <= 45000);
  assert.equal(g.missedTurns.B, 1);
  g.handleAction('B', 'SKIP_TURN', {});
  assert.equal(g.missedTurns.B, 0);
});

test('odpojenému po čase tahu běží rezerva a tah propadne až po ní', async () => {
  const wait = ms => new Promise(r => setTimeout(r, ms));
  const { g, a, b } = startGame();
  g.playerAway('A');
  g._resumeTurnTimer(5);
  await wait(40);
  assert.equal(g.activeSide, 'A');                                 // tah došel, čerpá se rezerva
  assert.ok(g.timebankStartedAt !== null && g.missedTurns.A === 0);
  assert.ok(lastMsg(b, 'OPPONENT_AWAY').missed === 0);
  g.resendStateTo('A', a);                                         // návrat v rezervě: zbytek zůstává
  assert.ok(lastMsg(a, 'GAME_STATE').timebankMeMs > 59000);
  g.playerAway('A');
  g.timebank.A = 0.02; g._resumeTurnTimer(5);
  await wait(80);
  assert.equal(g.activeSide, 'B');
  assert.equal(g.timebank.A, 0);
  assert.equal(g.missedTurns.A, 1);
});

test('když vypadnou oba, hra se sama dohraje', () => {
  const { g } = startGame();
  g.playerAway('A'); g.playerAway('B');
  for (let i = 0; i < 10 && g.phase === 'playing'; i++) expire(g);
  assert.equal(g.phase, 'ended');
});

test('spálená karta nepředběhne zahrání, která soupeři ještě čekají ve frontě', () => {
  const { g, b } = startGame();
  g.handleAction('A', 'TURN_READY', {});
  g._sendStateBothPaced('A');   // rozběhne odstup
  g._sendStateBothPaced('A');   // čeká ve frontě
  b.sent.length = 0;
  // Studna vědomostí: Bobovi přeteče ruka
  const studna = { ...ALL_CARDS.find(c => (c.effects || []).some(e => e.type === 'DrawBoth')), id: 'studna_1', isCombo: true, cost: 0 };
  studna.baseId = ALL_CARDS.find(c => (c.effects || []).some(e => e.type === 'DrawBoth')).id;
  g.state.A.hand[0] = studna;
  g.state.B.deck = ALL_CARDS.filter(c => c.id === studna.baseId).concat(ALL_CARDS.filter(c => c.id === studna.baseId)).map((c, i) => ({ ...c, id: 'x' + i, baseId: c.id }));
  while (g.state.B.hand.length < (g.state.B.maxHandSize || 7)) g.state.B.hand.push({ ...studna, id: 'r' + g.state.B.hand.length });
  g.handleAction('A', 'PLAY_CARD', { cardId: 'studna_1' });
  assert.equal(b.sent.filter(m => m.type === 'CARD_LOST').length, 0, 'ztráta předběhla čekající stav');
  g._flushRevealQueue('B');
  const seen = b.sent.filter(m => m.type === 'CARD_LOST' || m.type === 'GAME_STATE');
  assert.deepEqual(seen.map(m => m.type), ['GAME_STATE', 'CARD_LOST', 'CARD_LOST', 'GAME_STATE']);
  assert.equal(seen[1].fromOverdraw, true);
  assert.equal(seen[3].lastPlayedCard.id, 'studna_1');
});

test('Poslední svého rodu nastaví hrad i hradby na začátek, jen když v balíčku nejsou dvojice', () => {
  const { applyEffects, createPlayerState, applyPassiveAbilities, checkCondition } = require(path.join(dir, 'game', 'engine'));
  const card = ALL_CARDS.find(c => c.id === '200'), a = ALL_CARDS.find(c => c.id === '001'), b = ALL_CARDS.find(c => c.id === '002');
  const inst = (c, i) => ({ ...c, id: `${c.id}_${i}`, baseId: c.id });
  const play = (deck, castle, wall, ab = []) => {
    const me = createPlayerState(deck, 50); applyPassiveAbilities(me, ab); me.castleHP = castle; me.wallHP = wall;
    applyEffects(card.effects, me, createPlayerState([]), new Map(ALL_CARDS.map(c => [c.id, c])));
    return [me.castleHP, me.wallHP];
  };
  assert.deepEqual(play([inst(a, 1), inst(b, 2)], 12, 0), [50, 15]);
  assert.deepEqual(play([inst(a, 1), inst(a, 2)], 12, 0), [12, 0], 'dvojice v balíčku');
  assert.deepEqual(play([], 80, 40), [50, 15], 'nastaví i dolů, prázdný balíček vyhoví');
  assert.deepEqual(play([inst(a, 1)], 12, 0, ['extra_castle', 'extra_wall']), [55, 20], 'pasivní schopnosti patří k začátku');
  assert.equal(checkCondition({ type: 'UniqueDeck' }, createPlayerState([inst(a, 1), inst(a, 2)])), false);
});

test('Krysař zamíchá 4 krysy soupeři a Výbuch sobě; výbuch sebere krysy a ubere za každou 4 + 4', () => {
  const inst = (id, i) => ({ ...ALL_CARDS.find(c => c.id === id), id: `${id}_${i}`, baseId: id });
  const play = (id, ward) => {
    const { g } = startGame();
    g.currentTurn = 'A';
    const me = g.state.A, op = g.state.B;
    me.hand = [inst(id, 1)]; me.deck = [inst('001', 9)]; me.resources.CHAOS = 8;
    op.hand = [inst('134', 1), inst('001', 2)]; op.deck = [inst('134', 3), inst('134', 4), inst('002', 5)];
    op.castleHP = 50; op.wallHP = 10;
    if (ward) op.auras = [{ kind: 'WARD', turnsLeft: 2, amount: 0 }];
    g.handleAction('A', 'PLAY_CARD', { cardId: id + '_1' });
    const of = (p, base) => [...p.hand, ...p.deck].filter(c => c.baseId === base).length;
    return [op.castleHP, op.wallHP, of(op, '134'), of(me, '202'), me.resources.CHAOS];
  };
  const [castle, wall, rats, booms] = play('201');
  assert.deepEqual([castle, wall, booms], [50, 10, 1]);
  assert.ok(rats >= 6 && rats <= 7, 'zamíchaly se 4 krysy');   // jednu krysu si soupeř mohl líznout, zůstane v ruce
  assert.deepEqual(play('202').slice(0, 3), [38, 0, 0]);
  assert.deepEqual(play('202', true).slice(0, 3), [50, 10, 0], 'Neprůrazná magie');
  assert.ok(ALL_CARDS.find(c => c.id === '202').isPlaceholder, 'do balíčku si ji hráč nedá');
});

// Upravený klient mohl místo ID karty poslat objekt, který nejde převést na text: výběr spadl a zápas zůstal bez odpočtu
test('nesmyslná odpověď na Rozhodnutí zápas nezmrazí', () => {
  for (const chosenId of [{ toString: null }, { toString: null, valueOf: null }, ['x'], 5, null]) {
    const { g } = startGame();
    const side = g.activeSide;
    g._clearTurnTimer();
    g.pendingDecision = { side, effect: { type: 'DecisionFromDeck' }, isCombo: true, options: [g.state[side].deck[0]] };
    try { g.handleAction(side, 'DECISION_RESPONSE', { chosenId }); } catch (_) {}
    assert.equal(g.pendingDecision, null, JSON.stringify(chosenId));
    assert.ok(g._turnTimer || g.phase === 'ended', 'odpočet stojí: ' + JSON.stringify(chosenId));
  }
});

test('Chaotická replikace nekopíruje další Replikaci, čeká na jinou kartu', () => {
  const { g } = startGame();
  const me = g.state.A;
  g.activeSide = 'A';
  const card = (id, n) => ({ ...ALL_CARDS.find(c => c.id === id), id: id + '_' + n, baseId: id, costModifier: 0 });
  me.hand = [card('116', 1), card('116', 2), card('037', 1)];
  me.resources = { MAGIC: 20, ATTACK: 20, STONES: 20, CHAOS: 20 };
  me.deck = [];
  const copies = id => me.deck.filter(c => c.baseId === id).length;
  g.handleAction('A', 'PLAY_CARD', { cardId: '116_1' });
  g.handleAction('A', 'PLAY_CARD', { cardId: '116_2' });
  assert.equal(copies('116'), 0);
  g.handleAction('A', 'PLAY_CARD', { cardId: '037_1' });
  assert.equal(copies('037'), 2);
});
