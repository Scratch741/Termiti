// Balíčky pro učení a zkoušky: šablony z PresetDecks.kt, jejich směsi a úpravy.
const fs=require('fs'),path=require('path');const {C}=require('./sim.js');
const src=fs.readFileSync(path.join(__dirname,'../../app/src/main/java/com/example/termiti/PresetDecks.kt'),'utf8');
const mk=s=>s.trim().split(/[\s;]+/).flatMap(p=>{const[a,n]=p.split(':');return Array(+n||1).fill(a)});
const PRESET={};
for(const m of src.matchAll(/^\s*"([^"]+)" to mapOf\(([\s\S]*?)^\s*\)/gm))PRESET[m[1]]=mk([...m[2].matchAll(/^\s*"(\w+)" to (\d+)/gm)].map(x=>x[1]+':'+x[2]).join(' '));
PRESET.Miracle=mk('D08:2 104:2 115:2 D05:2 132:1 046:1 C25:2 048:2 128:1 C48:2 C49:2 027:2 001:3 C43:2 167:2 123:2');
const names=Object.keys(PRESET),pick=a=>a[Math.random()*a.length|0];
const pool=C.ALL_CARDS.filter(c=>!c.isPlaceholder&&!C.isPileJunk(c)&&!C.validateDeckIds(Array(30).fill(c.id))?.includes?.('unknown')).map(c=>c.id);
const max=id=>{const c=C.CARD_MAP.get(id);return c.maxCopies||C.MAX_COPIES[c.rarity]||2};
/** Náhodný balíček: 45 % šablona, 35 % upravená šablona, 20 % směs dvou. */
function randomDeck(){if(Math.random()<.1)return rodDeck();const r=Math.random();let d=PRESET[pick(names)].slice();if(r<.45)return d;
 const other=r<.8?pool:PRESET[pick(names)];const k=r<.8?2+(Math.random()*13|0):15;
 for(let i=0;i<k;i++){for(let t=0;t<20;t++){const c=pick(other);if(d.filter(x=>x===c).length<max(c)){d[Math.random()*d.length|0]=c;break}}}
 return d}
/** Balíček pro Poslední svého rodu (200): každá karta jen jednou, většinou z několika šablon, občas odkudkoli. */
function rodDeck(){const z=new Set(['200']);const zdroj=Math.random()<.8?[1,2,3,4].flatMap(()=>PRESET[pick(names)]):pool;for(let t=0;t<600&&z.size<30;t++)z.add(pick(t<300?zdroj:pool));return C.shuffle([...z])}
/** Doučování: šablona ze seznamu, občas s pár změnami. */
function focusDeck(list){const d=PRESET[pick(list)].slice();if(Math.random()<.4)for(let i=0;i<3;i++){const c=pick(pool);if(d.filter(x=>x===c).length<max(c))d[Math.random()*d.length|0]=c}return d}
module.exports={rodDeck,focusDeck,PRESET,names,randomDeck,pool,mk};
