// Bitvy kampaně v Node (pravidla serveru): hráč A = Mistr jako v telefonu, soupeř B = běžná AI nebo taky Mistr, s Únavou a bez ní.
// Spouští se přes arena.js, aby ji uměly i pomocné PC. Data soupeřů: kampan_data.js (node tools/regen_deckbuilder_campaign.js).
// Výstup: { "id|souper|unava|balicek": [her, body hráče, kol, H zbořil, H dostavěl, S zbořil, S dostavěl, jinak, her s prázdným balíčkem hráče, … soupeře, hráče dorazila Únava, soupeře dorazila Únava, ms] }
const fs=require('fs'),path=require('path');const S=require('./sim.js'),{Sim,E,C}=S,{PRESET}=require('./decks.js'),DATA=require('./kampan_data.js'),HRA=require('./hra.js').tah;
const SABLONY=Object.keys(PRESET).filter(n=>n!=='Miracle');   // stejné šablony jako ENGINE_SIM_CAMPAIGN
let mistr=null;const MISTR=()=>{if(!mistr){const N=x=>path.join(__dirname,'nets',x),r=require('./rada.js').nacti(N('hry935.json')),o={sims:64,z:1,k:4,kol:1,rozh:1,rada:(g,s)=>r(g,s),skore:r.skore,kritik:require('./kritik.js').nacti(N('kritik935.json'))},D=require('./dohra.js');mistr=(g,s)=>D.tah(g,s,o)}return mistr};
const karty=m=>C.shuffle(Object.entries(m).flatMap(([id,n])=>Array.from({length:n},()=>{const t=C.CARD_MAP.get(id);if(!t)throw new Error('neznámá karta '+id);return C.makeInstance(t)})));
const pocty=l=>l.reduce((o,x)=>(o[x]=(o[x]||0)+1,o),{}),mez=(x,a,b)=>Math.max(a,Math.min(b,x));
/** Totéž co GameViewModel.createCampaignState (bez pasivních schopností). */
function nova(o,balicek,unava){const g=new Sim('k',null,'A',null,'B',Array(30).fill('001'),Array(30).fill('001'),null,'normal',[],[]);g.start();const h=o.playerHandicap||{};
 const strana=(deck,hrad,zed,max,sur,doly,ruka)=>{const p=E.createPlayerState(karty(deck),hrad,max);p.castleHP=hrad;p.wallHP=zed;if('startCastle'in p)p.startCastle=hrad;if('startWall'in p)p.startWall=zed;Object.assign(p.resources,sur);for(const t in doly||{})p.mines[t]=Math.max(0,(p.mines[t]||0)+doly[t]);p.fatigueOn=unava;E.drawCards(p,ruka);return p};
 const n=x=>Math.max(0,x||0);
 g.state.A=strana(balicek,Math.max(5,30+(h.extraCastle||0)),n(15+(h.extraWall||0)),40,{MAGIC:n(h.extraMagic),ATTACK:n(h.extraAttack),STONES:n(h.extraStones)},h.extraMines,mez(o.playerStartHandSize??4,1,7));
 g.state.B=strana(o.deckCardCounts,o.aiCastle??30,o.aiWall??10,o.aiMaxWall??40,{MAGIC:n(o.aiStartMagic),ATTACK:n(o.aiStartAttack),STONES:n(o.aiStartStones)},o.aiExtraMines,mez(o.aiStartHandSize??4,1,10));
 if(o.phase2)g.state.B.nextPhase=o.phase2;g.winTarget={A:o.winTarget??60,B:o.aiWinTarget??60};g.unava=unava;g.returned={A:[],B:[]};g.mulliganDone={A:true,B:true};g.phase='playing';g.turnEnding=false;
 g.activeSide=Math.random()<.5?'A':'B';g.turnNumber=g.activeSide==='A'?1:0;E.generateResources(g.state[g.activeSide]);return g}
function hra(o,balicek,unava,souper){const g=nova(o,balicek,unava),t=performance.now(),prazdno={A:0,B:0},P={A:MISTR(),B:souper==='M'?MISTR():HRA};
 g.onTurnEnd=x=>{for(const s of['A','B'])if(!x.state[s].deck.length)prazdno[s]=1};
 const w=S.playOut(g,P),a=g.state.A,b=g.state.B,cil=g.winTarget,r=Array(13).fill(0);r[0]=1;r[1]=w==='A'?1:w==='B'?0:.5;r[2]=g.turnNumber;
 r[w==='A'&&b.castleHP<=0?3:w==='A'&&a.castleHP>=cil.A?4:w==='B'&&a.castleHP<=0?5:w==='B'&&b.castleHP>=cil.B?6:7]=1;r[8]=prazdno.A;r[9]=prazdno.B;
 const ztrata=p=>{const f=p.fatigue||0;return f/2*(f/2+1)},unavou=p=>p.castleHP<=0&&p.castleHP+ztrata(p)>0?1:0;r[10]=unavou(a);r[11]=unavou(b);r[12]=performance.now()-t;return r}
/** filtr: {id:[…začátky id nebo lokace], souper:['H','M'], unava:[0,1], starter:[…začátky lokací se startovním balíčkem], jenZaklad:true = bez šablon} jako JSON v base64 */
function beh(sekund,out,filtr){const f=filtr?JSON.parse(Buffer.from(filtr,'base64').toString()):{},R={},konec=Date.now()+sekund*1000,chyby={};
 const sou=DATA.souperi.filter(o=>!f.id||f.id.some(x=>o.id.startsWith(x)||o.lokace.startsWith(x))),bunky=[];
 for(const o of sou)for(const s of f.souper||['H','M'])for(const u of f.unava||[0,1]){if(!f.jenZaklad)bunky.push([o,s,u,'sablony']);if((f.starter||[]).some(x=>o.lokace.startsWith(x)))bunky.push([o,s,u,'zaklad'])}
 let fronta=[];while(Date.now()<konec){if(!fronta.length)fronta=C.shuffle(bunky.slice());const[o,s,u,b]=fronta.pop();
  try{const r=hra(o,b==='zaklad'?DATA.starter:pocty(PRESET[SABLONY[Math.random()*SABLONY.length|0]]),!!u,s),k=[o.id,s,u,b].join('|'),q=R[k]=R[k]||Array(13).fill(0);r.forEach((x,i)=>q[i]+=x)}catch(e){const m=String(e.stack).slice(0,300);chyby[m]=(chyby[m]||0)+1}}
 fs.writeFileSync(out,JSON.stringify({R,chyby}))}
module.exports={nova,hra,beh,DATA};
