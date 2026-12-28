// Hledá slepá místa: v náhodné pozici dohraje KAŽDÝ možný první tah mnohokrát až do konce a porovná ho s volbou AI.
// Spouští se přes gen.js (… rozbor), výstup <výstup>.json: řádek = pozice. Ztráta se měří na druhé, nezávislé sadě dohrání.
const fs=require('fs');const S=require('./sim.js'),{PRESET,names}=require('./decks.js'),{deepSearch}=require('./deep.js');const {C,O,moves,act,clone,turnSearch}=S;
const pick=a=>a[Math.random()*a.length|0],AB=['extra_castle','extra_wall'];
module.exports=function(secs,out,val,focus,od=1){const end=Date.now()+secs*1000,rows=[];const fast=(g,s)=>turnSearch(g,s,{det:1,nodes:25,val}),mid=(g,s)=>turnSearch(g,s,{det:1,nodes:50,val});
 while(Date.now()<end){try{const da=focus&&Math.random()<.3?focus:pick(names),db=pick(names),miracle=n=>n==='Miracle'?['extra_magic','extra_hand_card']:AB;
  const g=S.newGame(PRESET[da],PRESET[db],'normal',miracle(da),miracle(db));const stop=od+(Math.random()*(od>1?14:16)|0);let n=0;const side=Math.random()<.7?'A':'B';
  while(g.phase!=='ended'&&n++<900&&!(g.activeSide===side&&g.turnNumber>=stop&&!g.pendingDecision)){const s=g.activeSide,m=mid(g,s);if(!act(g,s,m)){if(g.pendingDecision)act(g,s,['R',null]);else act(g,s,['E'])}}
  if(g.phase==='ended')continue;
  const world=()=>{const w=clone(g),q=w.state[O(side)],h=q.hand.length,z=q.deck.filter(c=>c.isGenerated),p=C.shuffle([...q.hand,...q.deck.filter(c=>!c.isGenerated)]);w.probe=false;w.over=false;q.hand=p.slice(0,h);q.deck=C.shuffle([...p.slice(h),...z]);C.shuffle(w.state[side].deck);return w};
  const ms=[...moves(g,side),['E']],key=m=>m.join();const Q=ms.map(m=>({m,a:0,an:0,b:0,bn:0,bad:false}));
  const play=(q,w,x)=>{const y=clone(w);y.probe=false;y.over=false;if(!act(y,side,q.m)){q.bad=true;return}const r=S.playOut(y,{A:fast,B:fast}),v=r===side?1:r===O(side)?0:.5;q[x]+=v;q[x+'n']++};
  const good=()=>Q.filter(q=>!q.bad);const batch=(l,k,x)=>{for(let i=0;i<k;i++){const w=world();for(const q of l)if(!q.bad)play(q,w,x)}};
  const pl=deepSearch(g,side,{val,plies:2,sims:12,k:4,prior:2,fast:25}),ne=mid(g,side);const is=(q,m)=>key(q.m)===key(m);
  batch(good(),24,'a');const top=good().sort((x,y)=>y.a/y.an-x.a/x.an).slice(0,4);batch(top,56,'a');const best=top.sort((x,y)=>y.a/y.an-x.a/x.an)[0];
  const fin=[...new Set([best,Q.find(q=>is(q,pl)),Q.find(q=>is(q,ne))].filter(q=>q&&!q.bad))];batch(fin,120,'b');const r=q=>q&&q.bn?+(q.b/q.bn).toFixed(3):null;
  const nm=m=>{if(m[0]==='E')return'KONEC';const c=g.state[side].hand.find(c=>m.slice(1).some(z=>z===c.id||z===c||(z&&z.id===c.id)));return m[0]+':'+(c?c.name:JSON.stringify(m).slice(0,40))};
  rows.push({deck:side==='A'?da:db,opp:side==='A'?db:da,t:g.turnNumber,n:ms.length,best:nm(best.m),pl:nm(pl),ne:nm(ne),qb:r(best),qp:r(Q.find(q=>is(q,pl))),qn:r(Q.find(q=>is(q,ne)))})}catch(e){rows.push({chyba:String(e.stack).slice(0,300)})}
  fs.writeFileSync(out+'.json',JSON.stringify(rows))}
 S.realLog(JSON.stringify({pozic:rows.length}))};
