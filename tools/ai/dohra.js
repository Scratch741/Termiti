// Hráč „dohrávání“: každý možný tah se mnohokrát dohraje až do konce hry AI ze hry (hra.js) za obě strany a porovná se s tahem,
// který by zahrála ona sama. Změní ho, jen když je jiný tah lepší o víc než [z] směrodatných chyb. Bez sítě, nezná předem žádný balíček.
// Všechny tahy se zkouší ve stejných světech (stejné karty soupeře i pořadí balíčků), porovnávají se tedy po dvojicích.
const S=require('./sim.js'),{clone,act,O,C}=S,D=require('./deep.js'),{hide}=require('./known.js'),H0=require('./hra.js').tah,P0={A:H0,B:H0},{moznosti}=require('./rada.js');
/** opt: rada (rychlá síť místo AI ze hry, viz rada.js), sims (nejvýš dohrání na tah), z (jistota), podvod (1 = vidí soupeřovu ruku; jen měření stropu),
 *  cas (nejvýš tolik ms na tah, pak rozhodne to, co stihl), rozh (1 = volby u rozhodovacích karet nechat na AI ze hry, tak to dělá aplikace),
 *  k (zkoušet jen k tahů, které rada cení nejvýš), kritik + kol (dohrát jen tolik kol a zbytek odhadnout, viz kritik.js) */
function dohraj(y,P,side,opt){if(!opt.kritik)return S.playOut(y,P);const cil=y.turnNumber+(opt.kol||2);let n=0;while(y.phase!=='ended'&&n++<1500){const s=y.activeSide;if(s===side&&y.turnNumber>=cil&&!y.pendingDecision)return opt.kritik(y,side);const m=P[s](y,s);if(!act(y,s,m))act(y,s,y.pendingDecision?['R',null]:['E'])}return y.winner}
function tah(g,side,opt){if(opt.rozh&&g.pendingDecision)return H0(g,side);const konec=opt.cas?performance.now()+opt.cas:Infinity;const H=opt.rada||H0,P=opt.rada?{A:H,B:H}:P0,kl=m=>m.join(),muj=H(g,side),c=vyber(g,side,muj,opt);
 if(c.length<2)return muj;const T=c.map(m=>({m,r:[],ja:kl(m)===kl(muj)})),zak=T.find(t=>t.ja);let zive=T,n=0;
 const svet=()=>{const y=clone(g);y.probe=false;y.over=false;y.onTurnEnd=null;hide(y,side);C.shuffle(y.state[side].deck);D.deal(y,side,opt.podvod?D.spy(g,side,opt.podvod):D.guess(g,side),new Map());return y};
 for(let kolo=0;n<opt.sims;kolo++){let k=Math.min(opt.sims-n,Math.max(opt.min||16,n)),stop=false;for(let i=0;i<k;i++){if(n+i>=8&&performance.now()>konec){k=i;stop=true;break}const w=svet();for(const t of zive){const y=clone(w);y.probe=false;y.over=false;y.onTurnEnd=null;if(!act(y,side,t.m)){t.r.push(-1);continue}const v=y.phase==='ended'?y.winner:dohraj(y,P,side,opt);t.r.push(typeof v==='number'?v:v===side?1:v===O(side)?0:.5)}}
  n+=k;for(const t of T)if(t.r.length===n&&!t.ja){const d=t.r.map((x,i)=>x-zak.r[i]),a=d.reduce((x,y)=>x+y,0)/n;t.d=a;t.e=Math.sqrt((d.reduce((x,y)=>x+(y-a)**2,0)+(opt.kritik?.05:1))/n/n)}
  const max=Math.max(0,...zive.filter(t=>!t.ja).map(t=>t.d));zive=zive.filter(t=>t.ja||t.d+1.5*t.e>=max&&t.d+t.e*2>0);if(stop||zive.length<2)break}
 if(opt.vypis)opt.vypis.push(...T.map(t=>({m:t.m,ja:t.ja,d:t.ja?0:t.d,p:t.r.reduce((x,y)=>x+y,0)/t.r.length,n:t.r.length})).sort((a,b)=>b.p-a.p));
 const b=zive.filter(t=>!t.ja).sort((a,b)=>b.d-a.d)[0];return b&&b.d>(opt.z??1)*b.e?b.m:muj}
/** Možné tahy; s opt.k jen ty, které rada cení nejvýš (její vlastní tah vždy). */
function vyber(g,side,muj,opt){if(!opt.k||!opt.skore)return moznosti(g,side,muj);const q=opt.skore(g,side),kl=m=>m.join(),o=q.c.map((m,i)=>[m,q.z[i]]).sort((a,b)=>b[1]-a[1]).slice(0,opt.k).map(x=>x[0]);if(!o.some(m=>kl(m)===kl(muj)))o.push(muj);return o}
module.exports={tah};
