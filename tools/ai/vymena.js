// Výměna karet na začátku podle naučené tabulky (vymena_data.js → vymena_uc.py → assets/ai/vymena.json). Stejné pravidlo jako AiMulligan.kt.
// vyber(tabulka,ruka,balíček,začíná) → karty k vrácení
const fs=require('fs'),path=require('path');
const nacti=(f=path.join(__dirname,'../../app/src/main/assets/ai/vymena.json'))=>JSON.parse(fs.readFileSync(f,'utf8'));
const id=c=>c.baseId||c.id,doly=c=>(c.effects||[]).filter(f=>f.type==='AddMine').map(f=>f.resType||f.resource||f.mine);
function vyber(t,ruka,balicek,zacina){if(balicek.length<ruka.length)return[];const v=c=>t.karty[id(c)]||0,prum=balicek.reduce((s,c)=>s+v(c),0)/balicek.length;
 return ruka.filter(c=>{const o=ruka.filter(x=>x!==c),m=doly(c),ce=(c.cost||0)-3;const x=[o.some(y=>id(y)===id(c))?1:0,o.some(y=>doly(y).some(d=>m.includes(d)))?1:0,m.length?o.filter(y=>doly(y).length).length:0,zacina?ce/3:0,o.length?(o.reduce((s,y)=>s+(y.cost||0),0)/o.length-3)*ce/9:0];
  return v(c)+x.reduce((s,a,i)=>s+a*(t.kon[i]||0),0)<prum})}
/** Pro S.newGame(..., mull): mull[strana]=pro(mód) */
const pro=(mod,T=nacti())=>(g,s)=>vyber(T[mod],g.state[s].hand,g.state[s].deck,g.activeSide===s);
module.exports={nacti,vyber,pro};
