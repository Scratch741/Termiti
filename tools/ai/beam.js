// Hledání dlouhých tahů (komba): místo do hloubky rozvíjí po vrstvách [width] nejslibnějších rozehraných tahů najednou.
// Do hloubky totiž u 10+ karet za sebou limit vyčerpá první větev a lepší pořadí AI vůbec neuvidí.
const S=require('./sim.js');const {clone,moves,act,base,O,C}=S;const {hide}=require('./known.js');const RES=['MAGIC','ATTACK','STONES','CHAOS'];
const bid=c=>c.baseId||c.id;const sig=z=>1/(1+Math.exp(-z));
const key=S.key;
const MOM=[...C.CARD_MAP.values()].filter(c=>c.name==='Momentum').map(c=>c.id);
/** Slib rozehraného tahu: poškození + karty a suroviny, které z něj ještě můžou být. */
function slib(x,s,h0){const p=x.state[s],q=x.state[O(s)];return h0-Math.max(0,q.castleHP)-q.wallHP+3.2*p.hand.length+1.1*Math.min(p.resources.ATTACK,12)+.6*Math.min(p.resources.MAGIC,9)+.5*Math.min(6,p.resources.CHAOS)+(p.hand.some(c=>MOM.includes(bid(c)))?4*(p.attackCardsThisTurn||0):0)}
/** Pro jedno náhodné pořadí balíčku: první krok → nejlepší konec tahu {v,x,f}. */
function beamEnds(g,side,val,width=40,depth=24){const h0=Math.max(0,g.state[O(side)].castleHP)+g.state[O(side)].wallHP;
 const r=clone(g);r.over=false;hide(r,side);C.shuffle(r.state[side].deck);const best=new Map();
  const leaf=(x,f)=>{const v=x.phase==='ended'?(x.winner===side?20:x.winner===O(side)?-20:0):val(x,side),k=f.join(),b=best.get(k);if(!b||b.v<v)best.set(k,{v,x,f})};
  if(!r.pendingDecision)leaf(r,['E']);let B=[{x:r,f:null}];const seen=new Set();
  for(let k=0;k<depth&&B.length;k++){const N=[];for(const n of B)for(const m of moves(n.x,side)){const y=clone(n.x);if(!act(y,side,m))continue;const f=n.f||m;if(y.over||y.phase==='ended'){leaf(y,f);continue}
     const q=key(y,side)+(k?'':m.join());if(seen.has(q))continue;seen.add(q);let v=0;if(!y.pendingDecision){leaf(y,f);v=val(y,side)}N.push({x:y,f,v,s:slib(y,side,h0)})}
   if(N.length<=width)B=N;else{const a=N.slice().sort((p,q)=>q.s-p.s).slice(0,width>>1),z=new Set(a);for(const n of N.sort((p,q)=>q.v-p.v)){if(z.size>=width)break;z.add(n)}
    if(!k)for(const n of N)z.add(n);B=[...z]}}
  return best}
/** opt: val (síť), det (kolik náhodných pořadí balíčku), width, depth */
function beamSearch(g,side,opt){const{val,det=5}=opt,T=new Map();const root=moves(g,side);if(!g.pendingDecision)root.push(['E']);if(root.length===1)return root[0];
 for(let d=0;d<det;d++)for(const[k,{v,f}]of beamEnds(g,side,val,opt.width,opt.depth)){const t=T.get(k)||[0,0,f];t[0]+=sig(v);t[1]++;T.set(k,t)}
 let b=null;for(const[,t]of T){if(t[1]*2<det)continue;const v=t[0]/t[1];if(!b||v>b[0])b=[v,t[2]]}
 return b?b[1]:(g.pendingDecision?['R',null]:['E'])}
/** Krátké tahy po staru (rychle), dlouhé paprskem. */
function smart(g,side,opt){const p=g.state[side];let c=0;for(const x of p.hand)if(x.isCombo&&(p.resources[x.costType]||0)>=Math.max(0,(x.cost||0)+(x.costModifier||0)))c++;
 return c>=(opt.od??3)||p.nextCardIsCombo&&c>=2||(p.attackCardsThisTurn||0)>=2&&c?beamSearch(g,side,opt):S.turnSearch(g,side,{det:3,nodes:150,val:opt.val})}
module.exports={beamSearch,beamEnds,smart};
