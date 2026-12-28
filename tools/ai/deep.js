// Plánování dopředu: nejlepší konce vlastního tahu se dohrají o pár tahů dál (soupeř, já, …) s náhodně
// doplněnými neznámými kartami a rozhoduje průměr. Soupeřova ruka a balíček se ODHADUJÍ z karet, které ukázal.
const S=require('./sim.js'),{PRESET,names,pool}=require('./decks.js');const {C,O,base,clone,moves,act,turnSearch,Sim}=S;const GS=Object.getPrototypeOf(Sim.prototype);
const {knownOpp,hide,nabidka}=require('./known.js');const sig=z=>1/(1+Math.exp(-z)),bid=c=>c.baseId||String(c.id).split('_')[0];
/** Konce tahu: pro každou první kartu nejlepší nalezený konec. */
function ends(g,side,val,nodes,keep){const r=clone(g);r.over=false;if(!keep){hide(r,side);C.shuffle(r.state[side].deck)}const by=new Map(),seen=new Set();let n=0;
 const key=x=>S.key(x,side);
 const zb=S.cfg.zb;const leaf=(x,f,z)=>{if(zb&&z&&S.zbytecne(x,side))return;const v=x.phase==='ended'?(x.winner===side?20:x.winner===O(side)?-20:0):val(x,side),k=f.join(),b=by.get(k);if(!b||b.v<v)by.set(k,{v,x,f})};
 (function dfs(x,first,z){if(x.over||x.phase==='ended')return leaf(x,first,z);if(!x.pendingDecision)leaf(x,first||['E'],z);
  const ms=moves(x,side).map(m=>{const y=clone(x);return act(y,side,m)?[m,y,base(y,side)]:null}).filter(Boolean).sort((a,b)=>b[2]-a[2]);n+=ms.length;
  for(const[m,y]of ms){const f=first||m,w=S.znak(z,x,side,m);if(y.over||y.phase==='ended'){leaf(y,f,w);continue}if(n>nodes&&first){if(!y.pendingDecision)leaf(y,f,w);continue}const k=key(y);if(first&&seen.has(k))continue;seen.add(k);dfs(y,f,w)}})(r,null,0);
 return by}
/** Doplní soupeři pravděpodobné karty podle toho, co už ukázal. */
function guess(g,side){const q=g.state[O(side)],shown=new Map();for(const c of q.discardPile)if(!c.isGenerated)shown.set(bid(c),(shown.get(bid(c))||0)+1);
 let deck;if(g.mode==='super_random')deck=C.shuffle(knownOpp(g,side));else{let best=[],bs=-1;for(const n of names){const d=PRESET[n];let s=0;for(const[id,k]of shown)s+=Math.min(k,d.filter(x=>x===id).length);s+=Math.random()*1.5;if(s>bs){bs=s;best=d}}deck=best.slice();
  for(const[id,k]of shown)for(let i=0;i<k;i++){const j=deck.indexOf(id);if(j>=0)deck.splice(j,1)}C.shuffle(deck)}
 const take=()=>{const id=deck&&deck.length&&Math.random()<.85?deck.pop():pool[Math.random()*pool.length|0];return C.makeInstance(C.CARD_MAP.get(id))};
 return Array.from({length:q.hand.length+q.deck.length+6},take)}
/** Jen pro měření stropu: 1 = vidí soupeřovu ruku i složení balíčku, 2 = zná jen, jaké karty soupeři zbývají (ne které má v ruce). */
function spy(g,side,how){const q=g.state[O(side)],d=C.shuffle(q.deck.filter(c=>!c.isGenerated)),x=Array.from({length:6},()=>C.makeInstance(C.CARD_MAP.get(pool[Math.random()*pool.length|0])));return how===1?[...q.hand,...d,...x]:[...C.shuffle([...q.hand,...d]),...x]}
/** Stejné neznámé karty pro všechny porovnávané možnosti: soupeři seznam z guess, mně pořadí balíčku podle [prio]. */
function deal(y,side,list,prio){const q=y.state[O(side)],h=q.hand.length,d=q.deck.length,cp=list.map(c=>({...c})),vyber=nabidka(y),vid=vyber.size?q.hand.filter(c=>vyber.has(c.id)):[],znam=q.deck.filter(c=>c.isGenerated||vyber.has(c.id));   // bomby, krysy, kostlivci: o nich se ví, odhad je nesmí smazat
 q.hand=[...vid,...cp.slice(0,h-vid.length)];q.deck=cp.slice(h,h+d-znam.length);if(znam.length){q.deck.push(...znam);C.shuffle(q.deck)}
 const pr=c=>{const k=c.id;let v=prio.get(k);if(v===undefined)prio.set(k,v=Math.random());return v};y.state[side].deck.sort((a,b)=>pr(a)-pr(b))}
function advance(x){const c=clone(x);const ended=c.over;c.probe=false;c.over=false;c.onTurnEnd=null;if(ended)GS._advanceTurn.call(c,true);else act(c,c.activeSide,['E']);return c}
/** Odehraje [plies] celých tahů: každý hráč zahraje nejlepší konec tahu, který rychlé hledání najde. */
function roll(c,plies,opt){if(opt.cestne)return rollCestne(c,plies,opt);for(let i=0;i<plies&&c.phase!=='ended';i++){let b=null;for(const e of ends(c,c.activeSide,opt.val,opt.nodes,true).values())if(!b||e.v>b.v)b=e;
  if(!b)break;if(b.x.phase==='ended')return b.x;if(i===plies-1)return b.x;c=advance(b.x)}return c}
/** Zbytek tahu po prvním kroku tak, jak se opravdu hraje: krok za krokem a bez znalosti, co se lízne.
 *  Konce z [ends] počítají s nejšťastnějším líznutím, takže líznutí a zahazování přeceňují. */
function dohraj(y,side,nodes,val){for(let n=0;n<40&&!y.over&&y.phase!=='ended'&&y.activeSide===side;n++){const m=turnSearch(y,side,{det:1,nodes,val});if(!act(y,side,m)&&!act(y,side,y.pendingDecision?['R',null]:['E']))break}}
/** Totéž krok za krokem: ani jeden hráč neví, co si lízne. Vrací stav po posledním tahu, activeSide = kdo ho hrál. */
function rollCestne(c,plies,opt){for(let i=0;i<plies&&c.phase!=='ended';i++){const x=clone(c);x.over=false;dohraj(x,x.activeSide,opt.nodes,opt.val);if(x.phase==='ended'||i===plies-1)return x;c=advance(x)}return c}
/** Šance hráče [side] z pozice na konci tahu: průměr z [n] dohrání o [plies] tahů. Neznámé je jen pořadí balíčků, soupeřova ruka je skutečná (jako vzorek je to správně), nikdo ji ale při hraní nevidí. */
function odhad(q,side,val,n,plies,nodes){let s=0;for(let i=0;i<n;i++){const y=clone(q);y.over=true;C.shuffle(y.state.A.deck);C.shuffle(y.state.B.deck);const z=rollCestne(advance(y),plies,{val,nodes});
  if(z.phase==='ended'){s+=z.winner===side?1:z.winner===O(side)?0:.5;continue}const p=sig(val(z,z.activeSide));s+=z.activeSide===side?p:1-p}return s/n}
/** opt: val (síť), k (kolik možností), sims (dohrání na možnost), plies (tahů dopředu, sudé číslo), nodes, beam (šířka paprsku pro dlouhá komba, viz beam.js), det (náhodných pořadí balíčku při hledání možností),
 *  poctive (uzlů na krok; zbytek vlastního tahu se v každém dohrání hraje znovu, viz dohraj) */
function deepSearch(g,side,opt){S.cfg.zb=opt.zb===undefined?2:opt.zb;const val=opt.val,DET=opt.det||2,T=new Map();
 for(let d=0;d<DET;d++)for(const[k,e]of opt.beam?require('./beam.js').beamEnds(g,side,val,opt.beam):ends(g,side,val,opt.nodes||120)){const t=T.get(k)||{f:e.f,v:0,xs:[]};t.v+=e.v;t.xs.push(e.x);T.set(k,t)}
 let c=[...T.values()].map(t=>({...t,v:t.v/t.xs.length})).sort((a,b)=>b.v-a.v);if(!c.length)return g.pendingDecision?['R',null]:['E'];
 if(c.length===1||c[0].v>=19)return c[0].f;c=c.filter(t=>t.v>c[0].v-(opt.margin||1.2)||t.f[0]==='E'&&opt.margin).slice(0,opt.k||5);if(c.length===1)return c[0].f;
 const worlds=Array.from({length:opt.sims},()=>{let muj=null;if(opt.poctive&&g.mode==='super_random'){const h=clone(g);hide(h,side);muj=h.state[side].deck}return[opt.podvod?spy(g,side,opt.podvod):guess(g,side),new Map(),muj]});const prior=opt.prior??2;const fast={det:1,nodes:opt.fast||25,val,cestne:opt.cestne};let best=null;
 if(opt.hra)return doKonce(g,side,c,worlds,opt,prior);
 for(const t of c){let s=0;for(let i=0;i<opt.sims;i++){
   if(opt.poctive){const y=clone(g);if(worlds[i][2])y.state[side].deck=worlds[i][2].map(c=>({...c}));deal(y,side,worlds[i][0],worlds[i][1]);if(!act(y,side,t.f)){s=-1e9;break}dohraj(y,side,opt.poctive,val);
    if(y.phase==='ended'){s+=y.winner===side?1:y.winner===O(side)?0:.5;continue}const z=roll(advance(y),opt.plies,fast);s+=z.phase==='ended'?(z.winner===side?1:z.winner===O(side)?0:.5):sig(val(z,side));continue}
   const x=t.xs[i%t.xs.length];if(x.phase==='ended'){s+=x.winner===side?1:0;continue}
   const y=clone(x);y.over=x.over;deal(y,side,worlds[i][0],worlds[i][1]);const z=roll(advance(y),opt.plies,fast);s+=z.phase==='ended'?(z.winner===side?1:z.winner===O(side)?0:.5):sig(val(z,side))}
  t.s=(s+prior*sig(t.v))/(opt.sims+prior);if(!best||t.s>best.s)best=t}
 if(opt.seen)opt.seen(side,g.turnNumber,best.s);return best.f}
/** Dohrání KAŽDÉ možnosti až do konce hry AI ze hry (hra.js) za obě strany: soupeř má jiný styl než síť a výsledek je skutečná výhra, ne názor sítě.
 *  hra=1: jen dohrání; prior = váha odhadu sítě v počtu dohrání. Polovina dohrání rozhodne o užším výběru, zbytek dostanou nejlepší dvě. */
function doKonce(g,side,c,worlds,opt,prior){const H=require('./hra.js').tah,P={A:H,B:H};for(const t of c){t.w=0;t.n=0}const jedno=(t,i)=>{const x=t.xs[i%t.xs.length];if(x.phase==='ended'){t.w+=x.winner===side?1:x.winner===O(side)?0:.5;t.n++;return}const y=clone(x);y.over=x.over;const w=worlds[i%worlds.length];deal(y,side,w[0],w[1]);const v=S.playOut(advance(y),P);t.w+=v===side?1:v===O(side)?0:.5;t.n++},sk=t=>(t.w+prior*sig(t.v))/(t.n+prior);
 const N=opt.sims,p=N>>1;for(const t of c)for(let i=0;i<p;i++)jedno(t,i);c.sort((a,b)=>sk(b)-sk(a));const uz=c.slice(0,2),dal=Math.round((N-p)*c.length/uz.length);for(const t of uz)for(let i=0;i<dal;i++)jedno(t,p+i);uz.sort((a,b)=>sk(b)-sk(a));if(opt.seen)opt.seen(side,g.turnNumber,sk(uz[0]));return uz[0].f}
/** Šance hráče [side] z pozice na konci tahu: [n] her dohraných až do konce AI ze hry (hra.js) za obě strany. Neznámé je jen pořadí balíčků. */
function odhadKonec(q,side,n){const H=require('./hra.js').tah,P={A:H,B:H};let s=0;for(let i=0;i<n;i++){const y=clone(q);y.over=true;C.shuffle(y.state.A.deck);C.shuffle(y.state.B.deck);const w=S.playOut(advance(y),P);s+=w===side?1:w===O(side)?0:.5}return s/n}
module.exports={deal,spy,odhadKonec,deepSearch,ends,guess,advance,roll,odhad};
