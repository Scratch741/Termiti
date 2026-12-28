// Vyhodnocení naučené sítě: F → H1 → H2 → 1 (logit výhry).
const fs=require('fs');const {features,F,D,NS,TIPS,SKRYTE,PER,IDS}=require('./features.js');
/** Síť z 27. 12. (15 vlastností karty, bez výhledu na příští tah): váhy se přesunou na nová místa, nové vstupy začnou na nule. */
function rozsir(j){const n=fs.existsSync(KARTY)?JSON.parse(fs.readFileSync(KARTY,'utf8')).length:IDS.length,G=2*PER+2,D1=G+60+TIPS+SKRYTE;if(j.F!==D1+3*n)return;
 const w=new Float32Array(Uint8Array.from(Buffer.from(j.W1,'base64')).buffer),H=j.H1,r=new Float32Array((D+3*n)*H),mv=(a,b,k)=>r.set(w.subarray(a*H,(a+k)*H),b*H);
 mv(0,0,G);for(let i=0;i<4;i++)mv(G+15*i,G+NS*i,15);mv(G+60,G+4*NS,TIPS+SKRYTE);mv(D1,D,3*n);j.W1=Buffer.from(r.buffer).toString('base64');j.F=D+3*n}
// Přibyly nebo ubyly karty: váhy se přerovnají podle nets/karty.json (seznam karet z doby učení). Nová karta začne bez zkušenosti,
// síť ji posuzuje jen podle vlastností. Po doučení na nových kartách se seznam přepíše: node net.js karty
const KARTY=require('path').join(__dirname,'nets','karty.json');
function nove(j){if(!fs.existsSync(KARTY))return;const old=JSON.parse(fs.readFileSync(KARTY,'utf8'));if(old.join()===IDS.join()||j.F!==D+3*old.length)return;
 const w=new Float32Array(Uint8Array.from(Buffer.from(j.W1,'base64')).buffer),H=j.H1,n=new Float32Array(F*H);n.set(w.subarray(0,D*H));const ix=new Map(old.map((x,i)=>[x,i]));
 for(let b=0;b<3;b++)IDS.forEach((id,i)=>{const o=ix.get(id);if(o!==undefined){const s=(D+b*old.length+o)*H;n.set(w.subarray(s,s+H),(D+b*IDS.length+i)*H)}});j.W1=Buffer.from(n.buffer).toString('base64');j.F=F}
function loadNet(file){const j=JSON.parse(fs.readFileSync(file,'utf8'));rozsir(j);nove(j);if(j.F!==F)throw new Error('síť je pro jiné vstupy: '+j.F+' × '+F);
 const f=k=>new Float32Array(Uint8Array.from(Buffer.from(j[k],'base64')).buffer);let W1=f('W1');const W0=0,b1=f('b1'),W2=f('W2'),b2=f('b2'),W3=f('W3'),b3=f('b3'),H=j.H1,K=j.H2;
 const x=new Float32Array(F),h=new Float32Array(H),k=new Float32Array(K);
 return(g,side)=>{features(g,side,x);h.set(b1);for(let i=0,o=0;i<F;i++,o+=H){const v=x[i];if(v!==0)for(let a=0;a<H;a+=4){h[a]+=v*W1[o+a];h[a+1]+=v*W1[o+a+1];h[a+2]+=v*W1[o+a+2];h[a+3]+=v*W1[o+a+3]}}
  k.set(b2);for(let a=0;a<H;a++)if(h[a]>0)for(let b=0,o=a*K;b<K;b++)k[b]+=h[a]*W2[o+b];let z=b3[0];for(let b=0;b<K;b++)if(k[b]>0)z+=k[b]*W3[b];return z}}
module.exports={loadNet};
if(require.main===module&&process.argv[2]==='preved')for(const f of process.argv.slice(3)){const j=JSON.parse(fs.readFileSync(f,'utf8'));rozsir(j);nove(j);fs.writeFileSync(f,JSON.stringify(j))}
if(require.main===module&&process.argv[2]==='karty')fs.writeFileSync(KARTY,JSON.stringify(IDS));
