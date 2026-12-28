// node ulohy.js <síť.json> <sekund> <výstup.json> [šablona] – najde AI výhru v tomhle tahu? Pravda = důkladné hledání (výhra existuje při 5 různých pořadích balíčku).
const fs=require('fs');const S=require('./sim.js'),{PRESET,names}=require('./decks.js'),{loadNet}=require('./net.js'),{ends}=require('./deep.js');
const [,,net,secs,out,only='']=process.argv,val=loadNet(net),AB=['extra_castle','extra_wall'],R={};const end=Date.now()+secs*1000,pick=()=>names[Math.random()*names.length|0];
const pilots={rychla:(g,s)=>S.turnSearch(g,s,{det:3,nodes:150,val}),dukladna:(g,s)=>S.turnSearch(g,s,{det:5,nodes:1200,val})};
const wins=(g,s,nodes)=>{for(const e of ends(g,s,val,nodes).values())if(e.x.phase==='ended'&&e.x.winner===s)return true;return false};
// odehraje jen tenhle tah a řekne, jestli vyhrál
const solve=(g0,s,p)=>{const g=S.clone(g0);g.over=false;const t=g.turnNumber;for(let i=0;i<40&&g.phase!=='ended'&&g.activeSide===s&&g.turnNumber===t;i++){const m=p(g,s);if(!m||m[0]==='E')break;if(!S.act(g,s,m))break}return g.phase==='ended'&&g.winner===s};
while(Date.now()<end){const na=only||pick(),nb=pick(),D={A:na,B:nb},last={};
 const play=(g,s)=>{const k=g.turnNumber+s;if(last.k!==k&&!g.pendingDecision&&g.turnNumber>8&&(!only||s==='A')&&Date.now()<end){last.k=k;let ok=true;for(let i=0;i<5&&ok;i++)ok=wins(g,s,3000);
   if(ok){const r=R[D[s]]=R[D[s]]||{n:0,rychla:0,dukladna:0};r.n++;for(const p in pilots)if(solve(g,s,pilots[p]))r[p]++}}return pilots.rychla(g,s)};
 S.playOut(S.newGame(PRESET[na],PRESET[nb],'normal',AB,AB),{A:play,B:play})}
fs.writeFileSync(out,JSON.stringify(R));
