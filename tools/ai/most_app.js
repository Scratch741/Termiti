// Most mezi aplikací a hráčem dohra.js: běží uvnitř skrytého WebView (balí ho telefon.js), volá ho AiSearch.kt.
// AI.tah(stav) → {t:'P'|'D'|'E', id, ms, n}. Volby u rozhodovacích karet řeší aplikace sama (AiDecisions.kt).
const S=require('./sim.js'),{Sim,E,C}=S,RADA=require('./rada.js'),KRITIK=require('./kritik.js'),D=require('./dohra.js');
const sit=j=>{const o={};for(const[k,v]of Object.entries(j)){if(!v||!v.f16){o[k]=v;continue}const b=Uint8Array.from(atob(v.f16),c=>c.charCodeAt(0)),u=new Uint16Array(b.buffer),f=new Float32Array(u.length);
 for(let i=0;i<u.length;i++){const x=u[i],e=x>>10&31,m=x&1023,z=x&32768?-1:1;f[i]=z*(e===0?m*2**-24:(1+m/1024)*2**(e-15))}o[k]=f}return o};
let opt=null;const priprav=()=>{if(!opt){const r=RADA.nacti(sit(window.SITE.rada));opt={sims:256,z:1,k:4,kol:1,rozh:1,rada:(g,s)=>r(g,s),skore:r.skore,kritik:KRITIK.nacti(sit(window.SITE.kritik))}}return opt};
/** Karta z aplikace: b = základní id, i = id v ruce, m = úprava ceny, g = vytvořená během hry, s = podoba Měňavce. */
function karta(k){const t=C.CARD_MAP.get(k.s||k.b);if(!t)return null;const c={...t,id:k.i,baseId:k.b,costModifier:k.m||0};if(k.g)c.isGenerated=true;if(k.s){c.displayBaseId=k.s;c.morphKind='shape'}return c}
const karty=l=>(l||[]).map(karta).filter(Boolean);
function hrac(p){return{castleHP:p.hrad,wallHP:p.zed,maxWall:p.maxZed,startCastle:p.hradStart,startWall:p.zedStart,resources:{MAGIC:0,ATTACK:0,STONES:0,CHAOS:0,...p.sur},mines:{...p.doly},pendingResources:(p.ceka||[]).map(x=>({type:x.t,amount:x.a,turnsLeft:x.n})),deck:karty(p.balicek),hand:karty(p.ruka),discardPile:karty(p.odhoz),
 lastPlayedType:p.typ||null,lastPlayedCard:p.posledni?karta(p.posledni):null,maxHandSize:p.maxRuka||7,drawCardOnPlay:p.liz||[],gainResourcePerCardPlayed:(p.zisk||[]).map(x=>({resType:x.t,amount:x.a,cardType:x.c||null})),gainCastlePerCardPlayed:(p.stavba||[]).map(x=>({amount:x.a,cardType:x.c||null})),
 cloneNextPlayed:p.klon||0,attackCardsThisTurn:p.utoku||0,nextCardIsCombo:!!p.kombo,auras:(p.aury||[]).map(a=>({kind:a.k,turnsLeft:a.n,amount:a.a})),attackBonusTurn:p.bonus||0,damageMalusTurn:p.malus||0,webbedTurn:!!p.sit,gateFired:!!p.brana,cardAttackBoost:p.posil||{},fatigueOn:!!p.unava,fatigue:p.unavaKolik||0}}
/** A = hráč, B = AI na tahu. */
function hra(j){const g=new Sim('app',null,'A',null,'B',null,null,null,j.super?'super_random':'normal',[],[]);g.state={A:hrac(j.hrac),B:hrac(j.ai)};g.phase='playing';g.activeSide='B';g.turnNumber=Math.max(1,j.kolo);g.winTarget={A:j.cilHrac,B:j.cilAi};
 g.unava=!!j.ai.unava;g.returned={A:[],B:karty(j.vraceno)};g.discardUsedThisTurn={A:false,B:!!j.zahozeno};g.actedThisTurn={A:false,B:!!j.hral};g.skippedEmptyDeck={A:!!j.pasoval,B:false};g.pendingDecision=null;return g}
function tah(j){const t0=performance.now(),g=hra(j),v=[],m=D.tah(g,'B',{...priprav(),cas:j.cas||0,vypis:v});return{t:m[0],id:m[1]||null,ms:Math.round(performance.now()-t0),n:v.length?Math.max(...v.map(x=>x.n)):0}}
module.exports={priprav:()=>{priprav();return window.SITE.verze},tah,hra,S,test:pocet=>zkouska(pocet)};
/** Měření rychlosti: AI hraje obě strany super náhodné hry, vrátí časy jednotlivých tahů v ms. */
function zkouska(pocet){priprav();const l=[];while(l.length<pocet){const g=S.newGame(null,null,'super_random');let n=0;while(g.phase!=='ended'&&l.length<pocet&&n++<400){const s=g.activeSide,r=!g.pendingDecision,t=performance.now(),m=D.tah(g,s,opt),d=performance.now()-t;if(r)l.push(+d.toFixed(1));if(!S.act(g,s,m))S.act(g,s,g.pendingDecision?['R',null]:['E'])}}return l}
