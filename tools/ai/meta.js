// node meta.js <pilot: rucni|sit|hluboko> <sekund> <výstup.json> <posun> [hrad] [hradby] – šablony každá s každou, oba hrají stejně chytře
const fs=require('fs'),path=require('path');const S=require('./sim.js'),{PRESET,names}=require('./decks.js');const {loadNet}=require('./net.js');
const [,,pil,secs,out,off,castle='50',wall='15']=process.argv;const val=pil==='rucni'?null:loadNet(path.join(__dirname,'nets/constructed.json'));
const P=pil==='hluboko'?(g,s)=>require('./deep.js').deepSearch(g,s,{val,plies:2,sims:12,k:4,prior:10,fast:20}):(g,s)=>S.turnSearch(g,s,{det:3,nodes:150,val});
const pairs=[];for(const a of names)for(const b of names)if(a!==b)pairs.push([a,b]);let q=12345;const rnd=()=>(q=(q*1103515245+12345)&0x7fffffff)/0x7fffffff;for(let i=pairs.length-1;i>0;i--){const j=rnd()*(i+1)|0;[pairs[i],pairs[j]]=[pairs[j],pairs[i]]}
const AB=['extra_castle','extra_wall'],end=Date.now()+secs*1000,r=[];let k=+off;
while(Date.now()<end){const[a,b]=pairs[k++%pairs.length];try{const g=S.newGame(PRESET[a],PRESET[b],'normal',AB,AB,{castle:+castle,wall:+wall});const w=S.playOut(g,{A:P,B:P}),x=g.state.A,y=g.state.B,T=g.winTarget;
 r.push([a,b,w,g.turnNumber,(x.castleHP<=0||y.castleHP<=0)?'zniceni':(x.castleHP>=T.A||y.castleHP>=T.B)?'stavba':'vyska',x.deck.length*y.deck.length===0?1:0,null])}catch(e){r.push(['ERR',String(e.stack).slice(0,300)])}}
fs.writeFileSync(out,JSON.stringify(r));
