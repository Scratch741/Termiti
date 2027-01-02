// Složí hráče „dohra“ (pravidla ze serveru + dvě sítě) do souborů pro aplikaci: app/src/main/assets/ai/{ai.js,site.js,index.html}.
// node tools/ai/telefon.js [rada.json] [kritik.json]      Spustit po každé změně server/game/cards.js, engine.js, GameSession.js, PresetDecks.kt nebo sítí.
const fs=require('fs'),path=require('path'),K=path.join(__dirname,'../..'),OUT=path.join(K,'app/src/main/assets/ai');
const [,,RADA='hry935.json',KRITIK='kritik935.json']=process.argv;
const M={cards:'server/game/cards.js',engine:'server/game/engine.js',GameSession:'server/game/GameSession.js'};for(const m of['known','sim','decks','deep','hra','features','rada','kritik','vyhra','dohra','most_app'])M[m]='tools/ai/'+m+'.js';
const src=fs.readFileSync(path.join(K,'app/src/main/java/com/example/termiti/PresetDecks.kt'),'utf8'),bal=[...src.matchAll(/^\s*"([^"]+)" to mapOf\(([\s\S]*?)^\s*\)/gm)].map(m=>m[0]).join('\n');
let js=`'use strict';(()=>{const DEF={},MOD={},TICHO=new Proxy(function(){},{get:(t,k)=>k==='prototype'?{}:()=>{},construct:()=>new Proxy({},{get:()=>()=>{}})});
const NAHR={fs:{readFileSync:()=>PRESETY},path:{join:(...a)=>a.join('/')},module:{_load:()=>TICHO},RatingSystem:{ratingSystem:TICHO},GameLogger:{GameLogger:TICHO,compactState:()=>null}};
const global=window,process={argv:[],env:{}},__dirname='';const PRESETY=${JSON.stringify(bal)};
const req=n=>{n=n.split('/').pop().replace(/\\.js$/,'');if(n in NAHR)return NAHR[n];if(MOD[n])return MOD[n].exports;if(!DEF[n])throw new Error('chybí modul '+n);const m=MOD[n]={exports:{}};DEF[n](m,m.exports,req);return m.exports};
`;
for(const[n,f]of Object.entries(M))js+=`DEF[${JSON.stringify(n)}]=(module,exports,require)=>{${fs.readFileSync(path.join(K,f),'utf8')}\n};\n`;
js+=`window.AI=req('most_app')})();\n`;
// Sítě v poloviční přesnosti (16 bitů na číslo): poloviční velikost, síla se nemění.
function pul(v){const f=new Float32Array([v]),x=new Uint32Array(f.buffer)[0],s=x>>>16&0x8000,e=(x>>>23&255)-112,m=x&0x7fffff;if(e>=31)throw new Error('mimo rozsah '+v);if(e<=0){if(e<-10)return s;const q=(m|0x800000)>>(14-e);return s|q+((m|0x800000)>>(13-e)&1)}return(s|e<<10|m>>13)+(m>>12&1)}
function sit(f){const j=JSON.parse(fs.readFileSync(path.join(__dirname,'nets',f),'utf8')),o={};for(const[k,v]of Object.entries(j)){if(typeof v!=='string'||v.length<4||!/^[A-Za-z0-9+/=]+$/.test(v)){o[k]=v;continue}const a=new Float32Array(Uint8Array.from(Buffer.from(v,'base64')).buffer);o[k]={f16:Buffer.from(Uint16Array.from(a,pul).buffer).toString('base64')}}return o}
fs.mkdirSync(OUT,{recursive:true});fs.writeFileSync(path.join(OUT,'ai.js'),js);
fs.writeFileSync(path.join(OUT,'site.js'),`window.SITE=${JSON.stringify({verze:RADA+'+'+KRITIK,rada:sit(RADA),kritik:sit(KRITIK)})};\n`);
fs.writeFileSync(path.join(OUT,'index.html'),'<!doctype html><meta charset="utf-8"><script src="site.js"></script><script src="ai.js"></script>\n');
for(const f of['ai.js','site.js'])console.log(f,Math.round(fs.statSync(path.join(OUT,f)).size/1024)+' kB');
