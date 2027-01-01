// Rozšíří sítě Mistra (rada.js a kritik.js) o nové karty bez učení: nová karta dostane váhy podobné známé karty.
// node tools/ai/nova_karta.js <nová>=<vzor>[,<nová>=<vzor>…] <rada.json> <kritik.json>   (soubory přepíše) – spustit po přidání karty do cards.js, pak telefon.js
const fs=require('fs'),{D,F,N,IDS,KINDS}=require('./features.js'),{EX,SLOT}=require('./rada.js');
const [,,mapa,RADA,KRITIK]=process.argv,vzor=new Map(mapa.split(',').map(x=>x.split('='))),stare=IDS.filter(x=>!vzor.has(x)),n=stare.length,ix=new Map(stare.map((x,i)=>[x,i]));
for(const[a,b]of vzor)if(!IDS.includes(a)||!ix.has(b))throw new Error('neznámá karta '+a+'='+b);
const z=IDS.map(x=>ix.get(vzor.get(x)||x)),un=b=>new Float32Array(Uint8Array.from(Buffer.from(b,'base64')).buffer),ven=a=>Buffer.from(a.buffer).toString('base64');
/** Přeskládá řádky matice: bloky délky n (jedna váha na kartu) se rozšíří, ostatní řádky zůstanou. */
function radky(w,H,bloky){const r=[];for(const[karty,k]of bloky)if(karty)for(const i of z)r.push(k+i);else for(let i=0;i<k[1];i++)r.push(k[0]+i);const o=new Float32Array(r.length*H);r.forEach((x,i)=>o.set(w.subarray(x*H,x*H+H),i*H));return o}
const F0=D+3*n,vst=o=>[[0,[o,D]],[1,o+D],[1,o+D+n],[1,o+D+2*n]];
{const j=JSON.parse(fs.readFileSync(RADA,'utf8'));if(j.F!==F0+EX)throw new Error('rada má jiný počet karet');j.W1=ven(radky(un(j.W1),j.H1,[...vst(0),[0,[F0,EX]]]));
 j.ES=ven(radky(un(j.ES),j.H1,[[1,0],[1,n],[1,2*n],[0,[3*n,6+3*KINDS.length]]]));j.F=F+EX;j.SLOT=SLOT;fs.writeFileSync(RADA,JSON.stringify(j))}
{const j=JSON.parse(fs.readFileSync(KRITIK,'utf8')),H=un(j.c1).length;if(un(j.V1).length!==(2*F0+EX)*H)throw new Error('kritik má jiný počet karet');j.V1=ven(radky(un(j.V1),H,[...vst(0),[0,[F0,EX]],...vst(F0+EX)]));fs.writeFileSync(KRITIK,JSON.stringify(j))}
console.log('hotovo, karet',N);
