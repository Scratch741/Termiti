'use strict';
// Jistá výhra v tomto tahu: dřív než Mistr začne dohrávat (dohra.js), projde kombinace karet a zahraje tu, která vyhraje ve všech zkoušených světech. Návrh Astra 6.3.

var S = require('./sim.js');
var K = require('./known.js');
var D = require('./deep.js');

function ted() {
  return typeof performance !== 'undefined' && performance.now
    ? performance.now() : Date.now();
}

// clone zapíná probe, který by zastavil přechod do dalšího tahu.
function kopie(g) {
  var x = S.clone(g);
  x.probe = false;
  x.over = false;
  x.onTurnEnd = null;
  return x;
}

// Bezpečná horní mez jen pro jednoduché pozice.
// Počítáme i nezaplatitelné karty, všechny odhozy a ignorujeme hradby.
function nedosahne(x, s) {
  var p = x.state[s], q = x.state[S.O(s)];

  // Složitější případy rozhodne simulace.
  if (!x.unava || !(x.turnNumber < 60) ||
      p.auras.length || q.auras.length ||
      p.drawCardOnPlay.length ||
      p.gainCastlePerCardPlayed.length ||
      (p.cardAttackBoost && Object.keys(p.cardAttackBoost).length) ||
      q.deck.some(function(c) {
        return (c.effects || []).some(function(f) {
          return f.type === 'TrapOnDraw';
        });
      })) return false;

  var dmg = 0, stavba = 0;
  var bonus = Math.max(0, p.attackBonusTurn || 0);

  for (var i = 0; i < p.hand.length; i++) {
    var c = p.hand[i];
    var fx = (c.effects || []).concat(c.discardEffects || []);

    for (var j = 0; j < fx.length; j++) {
      var f = fx[j];

      switch (f.type) {
        case 'AttackPlayer':
        case 'AttackCastle':
          dmg += Math.max(0, f.amount + bonus);
          break;

        case 'BuildCastle':
          stavba += Math.max(0, f.amount);
          break;

        case 'BuildWall':
        case 'AttackWall':
        case 'AddResource':
        case 'AddMine':
          break;

        default:
          // Neznámý nebo dynamický efekt odhad zakazuje.
          return false;
      }
    }
  }

  // Bez aur a pastí nejvýš běžný líz a quick_draw.
  var n = Math.max(0, 2 - q.deck.length);
  var unava = n * (q.fatigue || 0) + n * (n + 1);

  return q.castleHP > dmg + unava &&
         p.castleHP + stavba < x.winTarget[s];
}

// Stejná karta v různých světech může mít jiné instanční ID.
function moznosti(x, s) {
  var h = x.state[s].hand;
  var map = new Map();
  var list = S.moves(x, s);

  // moves samo konec tahu nenabízí.
  list.push(['E']);

  list.forEach(function(m) {
    var c = h.find(function(a) {
      return a.id === m[1];
    });

    var k = m[0] === 'E' ? 'E' : JSON.stringify([
      m[0],
      c.baseId || c.id,
      c.displayBaseId,
      c.costModifier || 0,
      c.cost,
      c.costType,
      !!c.isCombo,
      !!c.isXCost,
      c.effects,
      c.discardEffects
    ]);

    // Odhad slouží pouze k řazení, nikdy k vyřazení.
    var v = 0;
    var fx = c && (m[0] === 'P' ? c.effects : c.discardEffects);

    (fx || []).forEach(function(f) {
      switch (f.type) {
        case 'AttackCastle':
        case 'AttackPlayer':
        case 'StealCastle':
        case 'BuildCastle':
          v += f.amount || 0;
          break;

        case 'WallStrike':
          v += x.state[s].wallHP;
          break;
      }
    });

    map.set(k, {m:m, v:v});
  });

  return map;
}

// S.key nerozlišuje např. zdroj Klonu, sílu aur ani pořadí balíčku.
// Otiskujeme celý herní stav každého dosud nevyhraného světa.
function otisk(x) {
  return [
    x.state,
    x.actedThisTurn,
    x.skippedEmptyDeck,
    x.discardUsedThisTurn,
    x.quickDrawApplied,
    x.turnNumber,
    x.winTarget,
    x.unava
  ];
}

/**
 * První krok nejkratší nalezené výhry v tomto tahu.
 *
 * opt.svety  počet náhodných světů, výchozí 8
 * opt.ms     čas hledání, výchozí 300 ms
 * opt.uzlu   počet volání S.act, výchozí 12000
 * opt.H0     skutečná rozhodovací funkce z hra.js
 */
function vyhra(g, side, opt) {
  opt = opt || {};

  var konec = ted() + (opt.ms == null ? 300 : Number(opt.ms));
  var n = opt.svety == null ? 8 : Math.floor(opt.svety);
  var limit = opt.uzlu == null ? 12000 : Math.floor(opt.uzlu);

  if (!(n > 0 && isFinite(n) && limit > 0 && ted() < konec) ||
      g.phase !== 'playing' ||
      g.activeSide !== side ||
      g.pendingDecision ||
      g.over ||
      g._turnEnding) return null;

  var svety = [];
  var videne = new Set();
  var uzlu = 0;

  // Stejný postup jako v dohra.js, vždy bez spy.
  for (var i = 0; i < n; i++) {
    if (ted() >= konec) return null;

    var x = kopie(g);
    K.hide(x, side);
    S.C.shuffle(x.state[side].deck);
    D.deal(x, side, D.guess(g, side), new Map());

    // Stačí jediný svět, ve kterém výhra není možná.
    if (nedosahne(x, side)) return null;

    svety.push(x);
  }

  function proved(y, m) {
    if (uzlu >= limit || ted() >= konec) return false;
    uzlu++;
    return S.act(y, side, m);
  }

  // BFS po akcích Mistra. Odpovědi H0 jsou součástí karty.
  var rada = [{xs:svety, prvni:null}];

  for (var r = 0; r < rada.length; r++) {
    if (ted() >= konec || uzlu >= limit) return null;

    var a = rada[r];
    var volby = [];

    var mapy = a.xs.map(function(y) {
      return moznosti(y, side);
    });

    // Uvolni již prohledaný uzel.
    rada[r] = null;

    mapy[0].forEach(function(t, k) {
      volby.push({k:k, t:t});
    });

    volby.sort(function(b, c) {
      return c.t.v - b.t.v;
    });

    // Jedna společná akce ve všech zbývajících světech.
    dalsi:
    for (var j = 0; j < volby.length; j++) {
      var v = volby[j];
      var prvni = a.prvni || v.t.m;
      var zbyva = [];

      for (var w = 0; w < a.xs.length; w++) {
        if (ted() >= konec || uzlu >= limit) return null;

        var tah = mapy[w].get(v.k);

        // Karta chybí nebo ji v tomto světě nelze použít.
        if (!tah) continue dalsi;

        var y = kopie(a.xs[w]);

        if (!proved(y, tah.m)) continue dalsi;

        // Rozhoduje H0, včetně vícekrokové přeměny surovin.
        while (y.phase === 'playing' && y.pendingDecision) {
          if (y.activeSide !== side ||
              y.pendingDecision.side !== side ||
              typeof opt.H0 !== 'function' ||
              ted() >= konec ||
              uzlu >= limit) continue dalsi;

          var odp = opt.H0(y, side);

          if (!odp || odp[0] !== 'R' ||
              !proved(y, odp)) continue dalsi;
        }

        // Kontrola vítěze musí předcházet kontrole activeSide.
        // Při začátku soupeřova tahu už je activeSide změněná.
        if (y.phase === 'ended') {
          if (y.winner !== side) continue dalsi;

          // V tomto světě už další kroky nejsou potřeba.
        } else {
          // Soupeř nesmí dostat možnost zahrát kartu.
          if (tah.m[0] === 'E' ||
              y.phase !== 'playing' ||
              y.over ||
              y.activeSide !== side ||
              y.turnNumber !== g.turnNumber) continue dalsi;

          zbyva.push(y);
        }
      }

      if (ted() >= konec) return null;

      // Všechny světy skončily naší výhrou.
      if (!zbyva.length) return prvni;

      var klic = JSON.stringify(zbyva.map(otisk));

      if (videne.has(klic)) continue;

      videne.add(klic);
      rada.push({xs:zbyva, prvni:prvni});
    }
  }

  return null;
}

module.exports = { vyhra };
