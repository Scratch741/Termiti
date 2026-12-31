// „Rada“: rychlá síť, která opravuje AI ze hry (hra.js). Pro pozici a možný tah odhadne, o kolik se zvýší šance na výhru proti tahu AI ze hry.
// Učí se z dohrávání (dohra.js): node gen.js … dohra → train_rada.py. Vstup = stav (features.js + rozehraný tah) + popis tahu; jeden výpočet stavu pro všechny tahy.
const fs=require('fs'),S=require('./sim.js'),{features,D,F,N,NS,IDS,KINDS,ST}=require('./features.js');const {moves,O}=S,UNI=S.E.isUniqueDeck;const H0=require('./hra.js').tah;
const IX=Object.fromEntries(IDS.map((x,i)=>[x,i])),KX=Object.fromEntries(KINDS.map((k,i)=>[k,i])),K=KINDS.length,RES=['MAGIC','ATTACK','STONES','CHAOS'];
const EX=13,SLOT=3*N+6+3*K,MD=3*NS+3,bid=c=>{for(const b of[c.displayBaseId,c.baseId,String(c.id).split('_')[0]])if(b in IX)return b;return null};
/** Co features.js nevidí: rozehraný tah. */
function extra(g,s,x,o){const p=g.state[s];x[o]=g.discardUsedThisTurn[s]?1:0;x[o+1]=p.nextCardIsCombo?1:0;x[o+2]=p.cloneNextPlayed||0;x[o+3]=(p.attackCardsThisTurn||0)/3;x[o+4]=p.webbedTurn?1:0;x[o+5]=(p.drawCardOnPlay||[]).length;x[o+6]=(p.gainResourcePerCardPlayed||[]).length;x[o+7]=(p.gainCastlePerCardPlayed||[]).length;
 x[o+8]=((p.attackBonusTurn||0)-(p.damageMalusTurn||0))/6;x[o+9]=g.pendingDecision?1:0;let n=0;for(const c of p.hand)if(c.isXCost||(p.resources[c.costType]||0)>=(c.cost||0)+(c.costModifier||0))n++;x[o+10]=n/5;x[o+11]=g.fatigueOn||p.fatigueOn?1:0;x[o+12]=UNI(p)?1:0/* v lízacím balíčku nejsou dvě stejné karty (Poslední svého rodu) */}
/** Číslo tahu a jeho popis: [slot, d], d = vlastnosti karty zvlášť pro hrát / zahodit / vybrat, změna ceny, zbytek surovin, je to tah AI ze hry. */
function popis(g,s,m,ja){const d=new Float32Array(MD),p=g.state[s];d[MD-1]=ja?1:0;if(m[0]==='E')return[3*N,d];const t=m[0]==='P'?0:m[0]==='D'?1:2;let c=null;
 if(t<2)c=p.hand.find(c=>c.id===m[1]);else{const q=g.pendingDecision,id=m[1];if(id===null||id===undefined)return[3*N+5+3*K,d];c=(q&&q.options||[]).find(c=>c.id===id);const r=RES.indexOf(id);if(r>=0)return[3*N+1+r,d];
  const a=/^__(aura_opp|aura_me|cast)_(.+)$/.exec(String(id));if(a&&a[2] in KX)return[3*N+5+['aura_opp','aura_me','cast'].indexOf(a[1])*K+KX[a[2]],d]}
 const b=c&&bid(c);if(!b)return[3*N+5+3*K,d];const v=ST[b];for(let i=0;i<NS;i++)d[t*NS+i]=v[i];d[MD-3]=(c.costModifier||0)/2;d[MD-2]=Math.max(-1,((p.resources[c.costType]||0)-(c.cost||0)-(c.costModifier||0))/10);return[t*N+IX[b],d]}
/** Stejná karta = stejný tah. */
const klic=(g,s,m)=>{const k=m[0]==='R'?null:g.state[s].hand.find(x=>x.id===m[1]);return m[0]+(k?(k.baseId||k.id)+'/'+(k.costModifier||0):m[1])};
/** Možné tahy bez stejných karet; tah AI ze hry je vždy mezi nimi. */
function moznosti(g,side,muj){const kl=m=>m.join();let c=moves(g,side);if(!g.pendingDecision)c.push(['E']);if(!c.some(m=>kl(m)===kl(muj)))c.push(muj);const vid=new Set(),mj=klic(g,side,muj);
 return c.filter(m=>{const j=klic(g,side,m);if(j===mj)return kl(m)===kl(muj);if(vid.has(j))return false;vid.add(j);return true})}
function nacti(file){const j=typeof file==='string'?JSON.parse(fs.readFileSync(file,'utf8')):file,f=k=>j[k]instanceof Float32Array?j[k]:new Float32Array(Uint8Array.from(Buffer.from(j[k],'base64')).buffer);if(j.F!==F+EX||j.SLOT!==SLOT||j.MD!==MD)throw new Error('rada je pro jiné vstupy');
 const H=j.H1,L=j.H2,W1=f('W1'),b1=f('b1'),ES=f('ES'),EM=f('EM'),W2=f('W2'),b2=f('b2'),W3=f('W3'),x=new Float32Array(F+EX),h=new Float32Array(H),k=new Float32Array(L);
 /** Všechny tahy s hodnotou sítě: {c, z, p (popisy), i (který je tah AI ze hry), x (vstup stavu, přepisuje se)}. */
 const skore=(g,side)=>{const muj=H0(g,side),c=moznosti(g,side,muj);if(c.length<2)return{c:[muj],z:[0],p:[],i:0,x};features(g,side,x.subarray(0,F));extra(g,side,x,F);h.set(b1);for(let i=0,o=0;i<F+EX;i++,o+=H){const v=x[i];if(v!==0)for(let a=0;a<H;a+=4){h[a]+=v*W1[o+a];h[a+1]+=v*W1[o+a+1];h[a+2]+=v*W1[o+a+2];h[a+3]+=v*W1[o+a+3]}}
  const mk=muj.join(),Z=[],PP=[];let I=0;for(const m of c){const ja=m.join()===mk,pp=popis(g,side,m,ja),[s,d]=pp;PP.push(pp);k.set(b2);const di=[];for(let i=0;i<MD;i++)if(d[i]!==0)di.push(i);for(let a=0;a<H;a++){let v=h[a]+ES[s*H+a];for(const i of di)v+=d[i]*EM[i*H+a];if(v>0)for(let q=0,o=a*L;q<L;q++)k[q]+=v*W2[o+q]}
   let z=0;for(let q=0;q<L;q++)if(k[q]>0)z+=k[q]*W3[q];if(ja)I=Z.length;Z.push(z)}return{c,z:Z,p:PP,i:I,x}};
 /** Tah: AI ze hry, pokud síť nevidí tah lepší aspoň o [prah]. */
 const tah=(g,side,prah=.01)=>{const{c,z,i}=skore(g,side);let b=i;for(let j=0;j<c.length;j++)if(z[j]>z[b])b=j;return z[b]-z[i]>prah?c[b]:c[i]};tah.skore=skore;return tah}
module.exports={klic,nacti,extra,popis,moznosti,EX,SLOT,MD};
