// Mistr pro simulace v Kotlinu (EngineSimulation, ENGINE_SIM_MISTR=1): tentýž balík jako v telefonu (assets/ai).
// Na vstupu řádek = pozice z AiSearchCodec, na výstupu řádek = tah {t, id}. Chyba = {t:'X'}, zahraje běžná AI.
global.window=global;const fs=require('fs'),path=require('path'),pis=s=>fs.writeSync(1,s+'\n');
for(const f of['site.js','ai.js'])(0,eval)(fs.readFileSync(path.join(__dirname,'../../app/src/main/assets/ai',f),'utf8'));
AI.priprav();let zb='';
process.stdin.setEncoding('utf8').on('data',d=>{zb+=d;let i;while((i=zb.indexOf('\n'))>=0){const r=zb.slice(0,i);zb=zb.slice(i+1);let o;try{o=AI.tah(JSON.parse(r))}catch(e){o={t:'X',id:String(e&&e.stack||e).slice(0,300)}}pis(JSON.stringify(o))}}).on('end',()=>process.exit(0));
