// Hraní her nad serverovým enginem (server/game) bez sítě a časovačů. Používá gen.js a arena.js.
const path=require('path'),Module=require('module');const GAME=path.join(__dirname,'..','..','server','game');
const realLog=console.log.bind(console); console.log=()=>{}; console.warn=()=>{};
global.setTimeout=()=>0; global.clearTimeout=()=>{};
// záznam her na disk se v simulaci vypíná
const load0=Module._load;const quiet=new Proxy(function(){},{get:(t,k)=>k==='prototype'?{}:()=>{},construct:()=>new Proxy({},{get:()=>()=>{}})});
Module._load=function(r,p,m){if(r==='./GameLogger')return{GameLogger:quiet,compactState:()=>null};return load0(r,p,m)};
// Druhá fáze bossů v kampani (PlayerState.rise): místo pádu hradu boss vstane. Musí být před načtením GameSession.
const ENG=require(GAME+'/engine.js'),win0=ENG.checkWin;
ENG.checkWin=(a,b,ta,tb)=>{for(const p of[a,b])if(p.nextPhase&&p.castleHP<=0){const f=p.nextPhase;p.nextPhase=null;p.castleHP=f.castle;p.wallHP=Math.min(p.maxWall,Math.max(p.wallHP,f.wall||0));p.mines={...p.mines};for(const t in f.mines||{})p.mines[t]=(p.mines[t]||0)+f.mines[t];p.auras=p.auras.filter(x=>!ENG.CURSE_AURAS.has(x.kind))}return win0(a,b,ta,tb)};
const G=require(GAME+'/GameSession.js');const GameSession=G.GameSession||G;
const E=require(GAME+'/engine.js'),C=require(GAME+'/cards.js');const {generateResources}=E,{shuffle}=C;const {hide}=require('./known.js');
class Sim extends GameSession{
 _send(){} _sendNow(){} _sendError(s,m){this.err=m} _sendStateBoth(){} _sendStateBothPaced(){} _startTurnTimerWhenReady(){} _resumeTurnTimer(){} _startTurnTimer(){} _clearTurnTimer(){}
 _log(){} _logFirst(){} _logFor(){} _flushRevealQueue(){}
 _endGame(w){this.phase='ended';this.winner=w;this.pendingDecision=null}
 _advanceTurn(k){ if(this.probe){this.over=true;return} if(this.onTurnEnd)this.onTurnEnd(this,this.activeSide); super._advanceTurn(k)}
}
const O=s=>s==='A'?'B':'A';
// Karty v balíčku se mění až po líznutí, takže stačí okopírovat vršek; zbytek se sdílí.
const top=d=>{const r=d.slice();for(let i=Math.min(8,r.length);i--;)r[i]={...r[i]};return r};
const cs=s=>({...s,cardAttackBoost:s.cardAttackBoost&&{...s.cardAttackBoost},resources:{...s.resources},mines:{...s.mines},hand:s.hand.map(c=>({...c})),deck:top(s.deck),discardPile:s.discardPile.slice(),
 auras:s.auras.map(a=>({...a})),drawCardOnPlay:(s.drawCardOnPlay||[]).slice(),gainResourcePerCardPlayed:(s.gainResourcePerCardPlayed||[]).slice(),gainCastlePerCardPlayed:(s.gainCastlePerCardPlayed||[]).slice(),pendingResources:(s.pendingResources||[]).map(x=>({...x}))});
function clone(g){const c=Object.create(Sim.prototype);Object.assign(c,g);c.state={A:cs(g.state.A),B:cs(g.state.B)};
 for(const k of ['skippedEmptyDeck','actedThisTurn','discardUsedThisTurn','timebank','quickDrawApplied'])c[k]={...g[k]};
 if(g.pendingDecision)c.pendingDecision={...g.pendingDecision};c.probe=true;return c}
function moves(g,side){
 const p=g.state[side],r=[];
 if(g.pendingDecision){const d=g.pendingDecision;const o=d.options&&d.options.length?d.options.map(c=>c.id):(d.resourceOptions||(d.effect.options||[]).map(x=>typeof x==='string'?{resType:x}:x)||[]).map(x=>x.resType);
  return o.length?o.map(i=>['R',i]):[['R',null]]}
 const seen=new Set();
 for(const c of p.hand){const k=(c.baseId||c.id)+'|'+(c.costModifier||0);if(seen.has(k))continue;seen.add(k);
  const cost=c.isXCost?0:Math.max(0,(c.cost||0)+(c.costModifier||0));
  const clon=(c.effects||[]).some(f=>f.type==='Clone');
  if(clon||(p.resources[c.costType]||0)>=cost)r.push(['P',c.id]);
  if(!g.discardUsedThisTurn[side]&&((c.discardEffects&&c.discardEffects.length)||p.hand.length>=7))r.push(['D',c.id]);}
 return r}
function act(g,side,m){g.err=null;
 if(m[0]==='P')g._handlePlayCard(side,{cardId:m[1]});
 else if(m[0]==='D')g._handleDiscardCard(side,{cardId:m[1]});
 else if(m[0]==='R')g._handleDecisionResponse(side,{chosenId:m[1]});
 else if(m[0]==='E'){   // prázdné balíčky: předání tahu může hru ukončit, plánování to musí vidět taky
  const a=g.state.A.deck.length+g.state.B.deck.length;a===0&&!g.unava?g._handleSkipTurn(side):g._handleEndTurn(side)}
 return !g.err}
const AV={BLOOD_MOON:9,DRUMS:6,WARD:12};
function base(g,side){
 const me=g.state[side],op=g.state[O(side)];
 if(g.phase==='ended')return g.winner===side?10000:g.winner==='DRAW'?0:-10000;
 const T=g.winTarget;
 const ef=(p,t)=>{const c=Math.max(0,p.castleHP);return c+.55*p.wallHP-(c<25?(25-c)*.8:0)+Math.max(0,c-(t-25))*1.2};
 const rs=p=>Object.values(p.resources).reduce((a,x)=>a+Math.min(x,14)*.45,0);
 const mn=p=>{const h=.35*Math.min(12,p.deck.length);return Object.values(p.mines).reduce((a,x)=>a+x*h,0)};
 const au=(p,q)=>(p.auras||[]).reduce((a,x)=>a+(x.turnsLeft>0?Math.min(4,x.turnsLeft)*(AV[x.kind]?AV[x.kind]/2:(x.amount||2)*.8)*(CURSE.has(x.kind)?-1:1):0),0);
 return ef(me,T[side])-ef(op,T[O(side)])+rs(me)-rs(op)+mn(me)-mn(op)+2.6*(me.hand.length-op.hand.length)+au(me)-au(op)}
const CURSE=E.CURSE_AURAS;
/** Otisk rozehrané pozice pro vyřazení duplicit. Musí v něm být VŠE, čím se mohou lišit dva sledy karet, jinak se lepší možnost tiše zahodí. */
const ruka=h=>h.map(c=>(c.baseId||c.id)+(c.costModifier||0)).sort().join(),rady=o=>Object.values(o).join(),aury=l=>(l||[]).map(a=>a.kind+a.turnsLeft).sort().join();
const key=(g,s)=>{const p=g.state[s],q=g.state[O(s)],d=g.pendingDecision;return[p.castleHP,p.wallHP,q.castleHP,q.wallHP,rady(p.resources),rady(q.resources),rady(p.mines),rady(q.mines),ruka(p.hand),q.hand.length,p.deck.length,q.deck.length,p.discardPile.length,aury(p.auras),aury(q.auras),
 p.nextCardIsCombo?1:0,p.cloneNextPlayed||0,p.attackCardsThisTurn||0,(p.attackBonusTurn||0)-(p.damageMalusTurn||0),p.webbedTurn?1:0,(p.drawCardOnPlay||[]).length,(p.gainCastlePerCardPlayed||[]).length,(p.pendingResources||[]).length,g.discardUsedThisTurn[s]?1:0,d?(d.options||[]).map(c=>c.id)+'|'+d.effect.type+(d.convertFrom||''):''].join(';')};
// nejvetsi poskozeni, ktere jde pristi tah z ruky dat (bez liznuti)
function burst(g0,side,lim){
 const g=clone(g0);g.over=false;g.phase='playing';g.activeSide=side;const p=g.state[side],q=g.state[O(side)];
 p.attackCardsThisTurn=0;p.nextCardIsCombo=false;p.drawCardOnPlay=[];p.gainResourcePerCardPlayed=[];p.gainCastlePerCardPlayed=[];g.discardUsedThisTurn[side]=true;
 generateResources(p);p.deck=[];q.auras=[];q.castleHP=500;const h0=q.castleHP+q.wallHP;let best=0,n=0;const seen=new Set();
 (function f(x){best=Math.max(best,h0-x.state[O(side)].castleHP-x.state[O(side)].wallHP);if(x.over||x.phase==='ended'||x.pendingDecision)return;
  for(const m of moves(x,side)){if(m[0]!=='P'||n>=lim)continue;n++;const y=clone(x);if(!act(y,side,m))continue;const k=key(y,side);if(seen.has(k))continue;seen.add(k);f(y)}})(g);
 return best}
/** Zbytečné zahození: karta bez efektu při zahození letí pryč, i když by na konci tahu bylo v ruce místo (limit 7 včetně líznuté). Takový sled se nebere. */
const cfg={zb:2};const jeZahoz=(x,side,m)=>{if(m[0]!=='D')return false;const c=x.state[side].hand.find(c=>c.id===m[1]);return!(c&&c.discardEffects&&c.discardEffects.length)},zbytecne=(x,side)=>x.phase!=='ended'&&x.state[side].hand.length<=5;
/** Totéž pro kartu, která jen přidá suroviny (Rychlá magie): bez další karty v tomtéž tahu suroviny jen leží a dají se ukrást, příště poslouží stejně. Bit 1 = zbytečné zahození, bit 2 = suroviny bez využití. */
const jenSur=c=>c.isCombo&&(c.effects||[]).length>0&&c.effects.every(f=>f.type==='AddResource'&&f.amount>0)&&!(c.discardEffects||[]).length;
const znak=(z,x,side,m)=>{if(m[0]==='D')return jeZahoz(x,side,m)?z|1:z;if(m[0]!=='P'||cfg.zb<2)return z;const p=x.state[side],c=p.hand.find(c=>c.id===m[1]);return c&&jenSur(c)&&!(p.drawCardOnPlay||[]).length&&!(p.gainResourcePerCardPlayed||[]).length&&!(p.gainCastlePerCardPlayed||[]).length?z|2:z&~2};
function turnSearch(g,side,opt){if(opt.zb!==undefined)cfg.zb=opt.zb;const zb=cfg.zb;
 const tot=new Map();
 for(let d=0;d<opt.det;d++){
  const r=clone(g);r.over=false;hide(r,side);shuffle(r.state[side].deck);
  const leaves=[];let n=0;const seen=new Set();
  const V=opt.val||base;const leaf=(x,f,z)=>zb&&z&&zbytecne(x,side)||leaves.push([x.phase==='ended'?base(x,side):V(x,side),x,f]);
  (function dfs(x,first,z){
   if(x.over||x.phase==='ended'){leaf(x,first,z);return}
   if(!x.pendingDecision)leaf(x,first||['E'],z);
   let ms=moves(x,side).map(m=>{const y=clone(x);return act(y,side,m)?[m,y,(opt.order||base)(y,side)]:null}).filter(Boolean);
   n+=ms.length;ms.sort((a,b)=>b[2]-a[2]);
   for(const [m,y] of ms){const f=first||m,w=znak(z,x,side,m);
    if(y.over||y.phase==='ended'){leaf(y,f,w);continue}
    if(n>opt.nodes&&first){leaf(y,f,w);continue}
    const k=key(y,side);if(seen.has(k)&&first)continue;seen.add(k);dfs(y,f,w)}
  })(r,null,0);
  leaves.sort((a,b)=>b[0]-a[0]);
  const by=new Map();let c=0;const hp=x=>{const q=x.state[O(side)];return q.castleHP+q.wallHP};
  const cnt=new Map();
  for(const [v,x,f] of leaves){const k=f.join();const cc=cnt.get(k)||0;let val=v;
   if(opt.burst&&x.phase!=='ended'){if(cc>=3)continue;const b=burst(x,side,opt.burst);val+=.3*Math.min(b,hp(x))+(b>=hp(x)?25:0)}
   cnt.set(k,cc+1);if(!by.has(k)||by.get(k)[0]<val)by.set(k,[val,f]);}
  for(const [k,[v,f]] of by){const t=tot.get(k)||[0,0,f];t[0]+=v;t[1]++;tot.set(k,t)}
 }
 let b=null;for(const [,t] of tot){if(t[1]<opt.det&&tot.size>1&&t[1]*2<opt.det)continue;const v=t[0]/t[1];if(!b||v>b[0])b=[v,t[2]]}
 return b?b[1]:['E']}
function greedy(g,side){let b=[base(clone(g),side)-(.5),['E']];if(g.pendingDecision)b=[-1e9,null];
 for(const m of moves(g,side)){const y=clone(g);shuffle(y.state[side].deck);if(act(y,side,m)){const v=base(y,side);if(v>b[0])b=[v,m]}}
 return b[1]||['R',null]}

/** start: {castle, wall, target, unava} – jiné začátky (roguelike, zkoušky pravidel) */
function newGame(deckA,deckB,mode='normal',abA=[],abB=[],start=null,mull={}){
 const g=new Sim('x',null,'A',null,'B',mode==='super_random'?null:deckA,mode==='super_random'?null:deckB,null,mode,abA,abB);g.start();
 g.unava=!(start&&start.unava===false);g.state.A.fatigueOn=g.state.B.fatigueOn=g.unava;   // Únava platí všude; unava:false ji vypne
 g.returned={A:[],B:[]};if(start)for(const s of ['A','B']){const p=g.state[s];if(start.castle){const d=start.castle-(mode==='super_random'?30:50);p.castleHP+=d;p.startCastle+=d}if(start.wall!=null){p.wallHP+=start.wall-15;p.startWall+=start.wall-15}if(start.target)g.winTarget[s]+=start.target-(mode==='super_random'?70:100)}
 for(const s of ['A','B']){const r=mull[s]?mull[s](g,s):g.state[s].hand.filter(c=>(c.cost||0)>=5);g.returned[s]=r.slice();g.handleMulligan(s,r.map(c=>c.id))}
 return g}
/** Dohraje hru; pilot[strana](g,strana) vrací tah. */
function playOut(g,pilot){let n=0;while(g.phase!=='ended'&&n++<1500){const s=g.activeSide,m=pilot[s](g,s);
 if(!act(g,s,m)){if(g.pendingDecision)act(g,s,['R',null]);else act(g,s,['E'])}}
 return g.phase==='ended'?g.winner:'DRAW'}
module.exports={Sim,cfg,znak,zbytecne,key,clone,moves,act,base,burst,turnSearch,greedy,newGame,playOut,realLog,O,E,C};
