// Super náhodný: oba hráči mají stejně složený balíček, ale neznají ho. AI ví jen to, co viděla:
// karty vrácené při mulliganu, svoje líznuté a ty, které ukázal soupeř.
const G=require('../../server/game/cards.js');
const bid=c=>c.baseId||String(c.id).split('_')[0];
const count=(...lists)=>{const m=new Map();for(const l of lists)for(const c of l||[])if(!c.isGenerated){const b=bid(c);m.set(b,(m.get(b)||0)+1)}return m};
const op=s=>s==='A'?'B':'A';
/** Karty, o kterých hráč ví, že mu ještě zbývají v balíčku (id s opakováním). */
function knownDeck(g,side){const me=g.state[side],mine=count(me.hand,me.discardPile),opp=count(g.state[op(side)].discardPile),ret=count(g.returned&&g.returned[side]);
 const out=[];for(const id of new Set([...opp.keys(),...ret.keys()])){const n=Math.max(opp.get(id)||0,ret.get(id)||0)-(mine.get(id)||0);for(let i=0;i<n;i++)out.push(id)}return out.slice(0,me.deck.length)}
/** Karty, které podle mých líznutých musí mít soupeř v ruce nebo v balíčku. */
function knownOpp(g,side){const mine=count(g.state[side].hand,g.state[side].discardPile,g.returned&&g.returned[side]),opp=count(g.state[op(side)].discardPile);
 const out=[];for(const[id,k]of mine)for(let i=k-(opp.get(id)||0);i>0;i--)out.push(id);return out}
/** Karty, ze kterých se právě vybírá (Rozhodnutí): odhad je nesmí smazat, jinak by volba nic neudělala. */
const nabidka=g=>new Set(g.pendingDecision&&g.pendingDecision.options?g.pendingDecision.options.map(c=>c.id):[]);
const cache=[];   // sestavení balíčku je pomalé, vzorky se opakují
/** Nahradí skutečný balíček odhadem, aby hledání nevědělo víc než hráč. */
function hide(g,side){if(g.mode!=='super_random')return;const p=g.state[side],vyber=nabidka(g),znam=p.deck.filter(c=>c.isGenerated||vyber.has(c.id)),n=p.deck.length-znam.length,k=knownDeck(g,side).map(id=>G.makeInstance(G.CARD_MAP.get(id)));
 if(cache.length<60)cache.push(G.superBalancedDeck());let f=cache[Math.random()*cache.length|0].slice(k.length).map(c=>({...c}));while(f.length<n)f=f.concat(cache[Math.random()*cache.length|0].map(c=>({...c,id:c.id+'x'})));p.deck=[...k,...f].slice(0,n).concat(znam);G.shuffle(p.deck)}
module.exports={knownDeck,knownOpp,hide,bid,nabidka};
