// Výměna karet na začátku: zkusí všechny kombinace, náhrady losuje z vlastního balíčku a vybere ruku,
// kterou síť hodnotí nejlíp. Pořadí balíčku nezná; v Super náhodném losuje z odhadu (known.hide).
const {hide}=require('./known.js'),{clone,E}=require('./sim.js'),{ends}=require('./deep.js');const {generateResources,drawCards}=E;
function chooseMulligan(g,side,val,sims=24,opt={k:6,rolls:16,plies:4,nodes:25}){const p=g.state[side],hand=p.hand.slice(),deck=p.deck.slice(),n=hand.length;const all=[];
 // pro všechny možnosti stejná losování, ať nerozhoduje štěstí
 const draws=[];for(let i=0;i<sims;i++){p.deck=deck.slice();hide(g,side);const d=p.deck.slice();for(let j=0;j<Math.min(n,d.length);j++){const k=j+(Math.random()*(d.length-j)|0);[d[j],d[k]]=[d[k],d[j]]}draws.push(d)}
 for(let m=0;m<1<<n;m++){const keep=hand.filter((c,i)=>!(m>>i&1)),ret=hand.filter((c,i)=>m>>i&1);let s=0;for(const d of draws){p.hand=[...keep,...d.slice(0,ret.length)];p.deck=[...d.slice(ret.length),...ret];s+=1/(1+Math.exp(-val(g,side)))}
  all.push({s:s/draws.length,keep,ret})}
 // Síť podceňuje levné kombo karty v ruce (na konci tahu bývají zahrané), proto se nejlepší možnosti kousek odehrají.
 all.sort((a,b)=>b.s-a.s);const top=all.slice(0,opt.k);const opts={val,nodes:opt.nodes};if(opt.plies)for(const o of top){let s=0;for(let i=0;i<opt.rolls;i++){const d=draws[i%draws.length];p.hand=[...o.keep,...d.slice(0,o.ret.length)];p.deck=[...d.slice(o.ret.length),...o.ret];const y=clone(g);y.phase='playing';y.activeSide=side;y.turnNumber=1;y.over=false;y.probe=true;y.onTurnEnd=null;generateResources(y.state[side]);
   // jen vlastní tahy: soupeř zatím stojí, jde o rozjezd
   let z=y;for(let t=0;t<opt.plies;t++){let b=null;for(const e of ends(z,side,val,opt.nodes,true).values())if(!b||e.v>b.v)b=e;if(!b)break;z=b.x;if(z.phase==='ended'||t===opt.plies-1)break;z=clone(z);z.over=false;z.activeSide=side;z.turnNumber++;z.discardUsedThisTurn[side]=false;const q=z.state[side];q.nextCardIsCombo=false;q.drawCardOnPlay=[];q.gainResourcePerCardPlayed=[];q.gainCastlePerCardPlayed=[];generateResources(q);drawCards(q,1)}
   s+=1/(1+Math.exp(-val(z,side)))}o.s=s/opt.rolls}
 if(opt.plies)top.sort((a,b)=>b.s-a.s);p.hand=hand;p.deck=deck;return top[0].ret}
module.exports={chooseMulligan};
