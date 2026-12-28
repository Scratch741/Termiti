// Kontrola, že dohra.js nevidí skryté karty: vymění soupeři ruku a balíček a porovná zvolené tahy při stejné náhodě. node unik.js
const T=__dirname+'/',S=require(T+'sim.js'),D=require(T+'deep.js'),{hide}=require(T+'known.js'),R=require(T+'rada.js').nacti(T+'nets/hry75.json'),K=require(T+'kritik.js').nacti(T+'nets/kritik80.json'),{tah}=require(T+'dohra.js'),{randomDeck}=require(T+'decks.js'),H=require(T+'hra.js').tah;
const real=Math.random;const seed=n=>{let a=n;Math.random=()=>{a=a+0x6D2B79F5|0;let t=Math.imul(a^a>>>15,1|a);t=t+Math.imul(t^t>>>7,61|t)^t;return((t^t>>>14)>>>0)/4294967296}};
const opt={rada:(g,q)=>R(g,q),skore:R.skore,k:4,kritik:K,kol:2,sims:16};const ruka=(g,s)=>g.state[s].hand.map(c=>c.baseId||c.id).sort().join();
const P={};let n=0,jine=0,st=0,stS=0;const O=S.O,vz=[];
for(let h=0;h<24;h++){Math.random=real;const g=S.newGame(randomDeck(),randomDeck(),h%2?'super_random':'normal',[],[],null);let k=0;while(g.phase!=='ended'&&k++<400){const s=g.activeSide;Math.random=real;
 if(!g.pendingDecision&&Math.random()<.25){const y=S.clone(g);hide(y,s);D.deal(y,s,D.guess(g,s),new Map());y.state[s].deck=S.clone(g).state[s].deck;const sd=k*7919+h;seed(sd);const a=JSON.stringify(tah(S.clone(g),s,opt));seed(sd);const b=JSON.stringify(tah(S.clone(y),s,opt));seed(sd+1);const c=JSON.stringify(tah(S.clone(g),s,opt));
  if(ruka(g,O(s))!==ruka(y,O(s))){n++;jine++;st+=a===b;P[g.mode]=P[g.mode]||[0,0];P[g.mode][0]+=a===b;P[g.mode][1]++;stS+=a===c;if(a!==b&&vz.length<4)vz.push([g.mode,a,b])}}
 Math.random=real;const m=R(g,s);if(!S.act(g,s,m))S.act(g,s,g.pendingDecision?['R',null]:['E'])}}
S.realLog('pozic s jinou rukou soupere',n,'stejny tah',(100*st/n).toFixed(1)+'%','| stejna pozice, jina nahoda',(100*stS/n).toFixed(1)+'%',JSON.stringify(P),JSON.stringify(vz));process.exit()
