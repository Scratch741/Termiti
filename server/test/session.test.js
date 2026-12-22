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
