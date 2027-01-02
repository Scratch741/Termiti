'use strict';

var assert = require('assert');
var S = require('./sim.js');
var D = require('./deep.js');
var H0 = require('./hra.js').tah;
var vyhra = require('./vyhra.js').vyhra;

// Umělé karty s běžnými efekty skutečného enginu.
function karta(id, fx, combo) {
  return {
    id:id,
    baseId:id,
    name:id,
    cost:0,
    costType:'ATTACK',
    effects:[fx],
    discardEffects:[],
    isCombo:!!combo
  };
}

function utok(id, n, combo) {
  return karta(id, {type:'AttackCastle', amount:n}, combo);
}

function hra(h) {
  var g = new S.Sim('test', null, 'A', null, 'B');

  g.state = {
    A:S.E.createPlayerState([], 50),
    B:S.E.createPlayerState([], 10)
  };

  g.state.A.hand = h;
  g.phase = 'playing';
  g.activeSide = 'A';
  g.turnNumber = 1;
  g.winTarget = {A:100, B:100};
  g.unava = true;

  return g;
}

var pocet = 0;

function over(g, m) {
  var pred = JSON.stringify(g);

  var vysledek = vyhra(g, 'A', {
    H0:H0,
    ms:2000,
    svety:8,
    uzlu:12000
  });

  assert.deepStrictEqual(vysledek, m);
  assert.strictEqual(JSON.stringify(g), pred, 'Změněný vstupní stav');

  pocet++;
}

// 1. Přímá výhra.
over(hra([utok('a', 10)]), ['P','a']);

// 2. Výhra dvěma kartami, první musí být combo.
over(hra([
  utok('b', 4, true),
  utok('c', 6)
]), ['P','b']);

// 3. Dostavění hradu na cíl.
over(hra([
  karta('d', {type:'BuildCastle', amount:50})
]), ['P','d']);

// 4. Ani s Únavou výhra nestačí.
over(hra([utok('e', 1)]), null);

// 5. Kratší výhra má přednost.
// g za 8 a následná Únava za 2 stačí.
over(hra([
  utok('f', 7, true),
  utok('g', 8)
]), ['P','g']);

// 6. Samotné předání tahu vyhraje Únavou.
var g = hra([]);
g.state.B.castleHP = 2;
over(g, ['E']);

// 7. Při předání zabije soupeře kletba a Únava.
g = hra([]);
g.state.B.auras = [
  {kind:'POISON', amount:8, turnsLeft:1}
];
over(g, ['E']);

// 8. Výhra zahozením.
var d = utok('odhoz', 0);
d.discardEffects = [{type:'AttackCastle', amount:10}];
over(hra([d]), ['D','odhoz']);

// 9. H0 při shodě vybere magii.
// Libovolná volba útoku by vedla k falešné výhře.
var volba = karta('volba', {
  type:'DecisionChooseResource',
  options:[
    {resType:'MAGIC', amount:1},
    {resType:'ATTACK', amount:1}
  ]
}, true);

var rana = utok('rana', 10);
rana.cost = 1;

g = hra([volba, rana]);
over(g, null);

// 10. Teď H0 skutečně zvolí útok.
g.state.A.resources.MAGIC = 1;
over(g, ['P','volba']);

// Vynutíme střídání vrchní karty až po obou mícháních.
// Test tak nemůže náhodou dostat osm stejných výsledků.
var deal = D.deal, i = 0;

try {
  D.deal = function(x, s, list, prio) {
    deal(x, s, list, prio);

    var h = x.state[s].deck;

    h.sort(function(a, b) {
      return a.id.localeCompare(b.id);
    });

    if (i++ % 2) h.reverse();
  };

  // 11. Výhra pouze při šťastném líznutí.
  g = hra([
    karta('liz', {type:'DrawCard', count:1}, true)
  ]);

  g.state.A.deck = [utok('a', 10), utok('b', 0)];
  over(g, null);

  // 12. Obě líznuté karty vyhrávají,
  // ale každá vyžaduje jinou posloupnost.
  g.state.A.deck[1] = utok('b', 10);
  over(g, null);

  // 13. Dvě instance stejné vítězné karty.
  g.state.A.deck[1].baseId = 'a';
  over(g, ['P','liz']);

} finally {
  D.deal = deal;
}

S.realLog('vyhra_test OK (' + pocet + ' pozic)');
