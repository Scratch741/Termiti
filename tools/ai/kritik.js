// Odhad výsledku z pozice, když jsou vidět obě ruce (kritik z train_hry.py, VIDI=1). Jen pro rozdané světy v dohra.js, ne pro skutečnou hru: skutečnou ruku soupeře nikdo nezná.
// Vytvoření: python kritik_export.py <kritik_vidi.npz> <výstup.json>
const fs=require('fs'),{features,D,F,N}=require('./features.js'),R=require('./rada.js'),{O}=require('./sim.js');
function nacti(file){const j=typeof file==='string'?JSON.parse(fs.readFileSync(file,'utf8')):file,f=k=>j[k]instanceof Float32Array?j[k]:new Float32Array(Uint8Array.from(Buffer.from(j[k],'base64')).buffer),V1=f('V1'),c1=f('c1'),V2=f('V2'),c2=f('c2')[0],H=c1.length,I=F+R.EX+F;if(V1.length!==I*H)throw new Error('kritik je pro jiné vstupy');
 const x=new Float32Array(I),h=new Float32Array(H);
 return(g,side)=>{features(g,side,x.subarray(0,F));R.extra(g,side,x,F);features(g,O(side),x.subarray(F+R.EX));h.set(c1);for(let i=0,o=0;i<I;i++,o+=H){const v=x[i];if(v!==0)for(let a=0;a<H;a++)h[a]+=v*V1[o+a]}
  let z=c2;for(let a=0;a<H;a++)if(h[a]>0)z+=h[a]*V2[a];return 1/(1+Math.exp(-z))}}
module.exports={nacti};
