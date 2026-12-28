// node gen.js <sekund> <výstup bez přípony> [síť.json|-] [podíl náhodných tahů] [režim: normal|super|vse] [doučované šablony oddělené čárkou] [učitel] [podíl her s doučovanou šablonou]
// učitel: prázdné = jen výsledky her; „odhad“ = rychlé hry a každá pozice má navíc odhad výhry z dohrání (viz deep.odhad); „hluboko“ = totéž, ale obě strany plánují dopředu.
// Odhad se počítá z PŘESNĚ té pozice, která se ukládá (dřív to byl odhad nejlepší zvažované možnosti, takže náhodné tahy vypadaly dobře).
// Každý vzorek: vlastnosti pozice na konci tahu (D čísel float32, pak počty karet uint8), výsledek, číslo hry a ruční bodování pro srovnání.
const fs=require('fs');const S=require('./sim.js'),{features,F,D}=require('./features.js'),{randomDeck,focusDeck}=require('./decks.js');
const [,,secs,out,netf,eps='0.07',mode='vse',focus='',plan='',podil='1',volby='']=process.argv;if(volby.includes('vidi'))process.env.VIDI='1';const val=plan!=='dohra'&&plan!=='hry'&&netf&&netf!=='-'?require('./net.js').loadNet(netf):null;
const ab=()=>[];   // bez pasivních schopností
if(plan==='rozbor'){require('./rozbor.js')(+secs,out,val,focus,+podil||1);process.exit()}
// „hry“: posilované učení rady (train_hry.py). Rada hraje s náhodou podle svých hodnot (teplota = [podíl]) sama se sebou, s AI ze hry a se starší radou ([doučované šablony] = cesta), ukládá se zvolený tah a výsledek hry.
// VIDI=1: navíc .v = tatáž pozice očima soupeře (jeho ruka a balíček), jen pro kritika při učení; hráč ji nikdy nevidí.
// Soubory .s (stavy), .t (tahy: stav, slot, zvolený, 0, 0 + popis), .h (stav: číslo hry a hráč, výsledek, ln pravděpodobnosti zvoleného tahu, režim)
if(plan==='hry'){const R=require('./rada.js'),HR=require('./hra.js').tah,rada=R.nacti(netf),stara=focus?R.nacti((l=>l[Math.random()*l.length|0])(focus.split(';'))):null,W=F+R.EX,TAU=+podil||.03,f1=fs.openSync(out+'.s','w'),f2=fs.openSync(out+'.t','w'),f3=fs.openSync(out+'.h','w'),end=Date.now()+secs*1000;let i=0,her=0,chyb=0,msg='',vy=[0,0],bs=[],bt=[],bh=[],bv=[];const f4=process.env.VIDI==='1'?fs.openSync(out+'.v','w'):0,vx=new Float32Array(F),VF=require('./features.js').features;
 const zapis=()=>{if(f4)fs.writeSync(f4,Buffer.concat(bv));bv=[];fs.writeSync(f1,Buffer.concat(bs));fs.writeSync(f2,Buffer.from(Float32Array.from(bt).buffer));fs.writeSync(f3,Buffer.from(Float32Array.from(bh).buffer));bs=[];bt=[];bh=[]};
 while(Date.now()<end)try{const sup=mode==='super'||mode==='vse'&&Math.random()<.5,g=S.newGame(randomDeck(),randomDeck(),sup?'super_random':'normal',[],[],!sup&&Math.random()<.5?{unava:true}:null);const krok=[];
  const uci=(g,s)=>{const q=rada.skore(g,s);if(q.c.length<2)return q.c[0];const mx=Math.max(...q.z),e=q.z.map(z=>Math.exp((z-mx)/TAU)),sm=e.reduce((a,b)=>a+b,0);let r=Math.random()*sm,j=0;while(j<e.length-1&&(r-=e[j])>0)j++;
   krok.push([s,Buffer.concat([Buffer.from(Float32Array.of(...q.x.subarray(0,D),...q.x.subarray(F)).buffer),Buffer.from(Uint8Array.from(q.x.subarray(D,F)))]),q.p,j,Math.log(e[j]/sm),f4?(VF(g,s==='A'?'B':'A',vx),Buffer.concat([Buffer.from(Float32Array.from(vx.subarray(0,D)).buffer),Buffer.from(Uint8Array.from(vx.subarray(D,F)))])):null]);return q.c[j]};
  const r=Math.random(),s=r<.5?[uci,uci]:r<.75||!stara?[uci,HR]:[uci,(g,q)=>stara(g,q)],pil=Math.random()<.5?{A:s[0],B:s[1]}:{A:s[1],B:s[0]};const w=S.playOut(g,pil);if(r>=.5&&r<.75){vy[1]++;const u=pil.A===uci?'A':'B';vy[0]+=w===u?1:w==='DRAW'?.5:0}
  for(const[s,b,p,j,l,v]of krok){bs.push(b);if(v)bv.push(v);p.forEach(([q,d],k)=>bt.push(i,q,k===j?1:0,0,0,...d));bh.push(her*2+(s==='B'?1:0),w===s?1:w==='DRAW'?.5:0,l,sup?1:0);i++}her++;if(bs.length>2000)zapis()}catch(e){chyb++;msg=String(e.stack).slice(0,300)}
 zapis();if(volby.includes('zip'))for(const x of['s','t','h','v'])if(fs.existsSync(out+'.'+x)){fs.writeFileSync(out+'.'+x+'z',require('zlib').gzipSync(fs.readFileSync(out+'.'+x),{level:1}));fs.rmSync(out+'.'+x)}/* pro posílání z pomocných PC */
 S.realLog(JSON.stringify({her,stavu:i,protiHre:vy,chyb,msg}));process.exit()}
// „dohra“: sběr pro radu (rada.js). Hraje dohrávání (dohra.js) proti sobě i AI ze hry; u každého rozhodnutí uloží stav a o kolik je který tah lepší než tah AI ze hry.
// [síť] = rada pro dohrávání z minulého kola nebo „-“, [doučované šablony] se nepoužijí, [podíl] = dohrání na tah. Soubory .s (stavy), .t (tahy: stav, slot, rozdíl, počet, je to základní tah = rady nebo AI ze hry, + popis)
if(plan==='dohra'){const R=require('./rada.js'),DH=require('./dohra.js').tah,HR=require('./hra.js').tah,rada=netf&&netf!=='-'?(n=>(g,s)=>n(g,s))(R.nacti(netf)):null,W=F+R.EX,fs1=fs.openSync(out+'.s','w'),fs2=fs.openSync(out+'.t','w'),end=Date.now()+secs*1000;let i=0,her=0,chyb=0,msg='';
 const buf=new Float32Array(W);const pil=(g,s)=>{if(Math.random()<+eps){const ms=S.moves(g,s);if(!g.pendingDecision)ms.push(['E']);if(ms.length)return ms[Math.random()*ms.length|0]}const v=[],m=DH(g,s,{sims:+podil||32,z:.7,rada,vypis:v});
  if(v.length>1){features(g,s,buf.subarray(0,F));R.extra(g,s,buf,F);fs.writeSync(fs1,Buffer.from(Float32Array.of(...buf.subarray(0,D),...buf.subarray(F)).buffer));fs.writeSync(fs1,Buffer.from(Uint8Array.from(buf.subarray(D,F))));
   const h=R.klic(g,s,HR(g,s)),b=[];for(const t of v){const[q,d]=R.popis(g,s,t.m,R.klic(g,s,t.m)===h);b.push(i,q,t.d,t.n,t.ja?1:0,...d)}fs.writeSync(fs2,Buffer.from(Float32Array.from(b).buffer));i++}return m};
 const zaklad=rada||HR;while(Date.now()<end)try{const sup=mode==='super'||mode==='vse'&&Math.random()<.5,g=S.newGame(randomDeck(),randomDeck(),sup?'super_random':'normal',[],[],!sup&&Math.random()<.5?{unava:true}:null);const r=Math.random(),A=r<.75?pil:zaklad,B=r<.25||r>=.75?pil:zaklad;let n=0;while(g.phase!=='ended'&&n++<1500&&Date.now()<end+20000){const s=g.activeSide,m=(s==='A'?A:B)(g,s);if(!S.act(g,s,m)){if(g.pendingDecision)S.act(g,s,['R',null]);else S.act(g,s,['E'])}}her++}catch(e){chyb++;msg=String(e.stack).slice(0,300)}
 fs.closeSync(fs1);fs.closeSync(fs2);S.realLog(JSON.stringify({her,stavu:i,W,D,F,EX:R.EX,SLOT:R.SLOT,MD:R.MD,chyb,msg}));process.exit()}
const DP=require('./deep.js'),odhad=(q,s)=>plan==='konec'?DP.odhadKonec(q,s,12):DP.odhad(q,s,val,6,4,20);
// „konec“: síť hraje i proti jiným soupeřům (AI ze hry, ruční bodování), ne jen sama proti sobě
const HRA=require('./hra.js').tah;const dvojice=()=>{const r=Math.random(),n=pil(val);const p=r<.4?[n,n]:r<.8?[n,HRA]:r<.9?[n,pil(null)]:[HRA,HRA];return Math.random()<.5?p:[p[1],p[0]]};
const fd=fs.openSync(out+'.x','w'),meta=[];const end=Date.now()+secs*1000;let n=0,err=0,msg='';const seed=Math.random()*1e9|0;
// náhodný tah: i „konec tahu“, aby síť viděla, co stojí nehrát
const nahodny=(g,s)=>{const ms=S.moves(g,s);if(!g.pendingDecision&&Math.random()<.25)ms.push(['E']);return ms.length?ms[Math.random()*ms.length|0]:null};
const deep=(g,s)=>{if(Math.random()<+eps*.5){const m=nahodny(g,s);if(m)return m}return DP.deepSearch(g,s,{val,plies:2,sims:8,k:4,prior:2,fast:20,poctive:15,margin:2,beam:g.state[s].hand.filter(c=>c.isCombo).length>=3?30:0})};const mul=(g,s)=>require('./mulligan.js').chooseMulligan(g,s,val,16,{k:4,plies:0});
const pil=v=>(g,s)=>{if(Math.random()<+eps){const m=nahodny(g,s);if(m)return m}return S.turnSearch(g,s,{det:plan?2:1,nodes:50,val:v})};
while(Date.now()<end){try{const buf=[];const r=mode==='normal'?.4+.6*Math.random():Math.random(),sup=mode==='super'||r<.2,rnd=(a,b)=>a+(Math.random()*(b-a+1)|0);let da=focus&&Math.random()<+podil?focusDeck(focus.split(',')):randomDeck(),db=randomDeck();if(Math.random()<.5)[da,db]=[db,da];
 let st=sup&&mode==='super'?null:r<.8?null:{castle:rnd(35,60),wall:rnd(5,30),target:rnd(80,125)};if(st&&Math.random()<.4){const n=rnd(18,28);da=S.C.shuffle(da).slice(0,n);db=S.C.shuffle(db).slice(0,n)}
 if(!sup&&Math.random()<.6)st={...st,unava:true};   // offline Constructed má Únavu, online ne
 const g=S.newGame(da,db,sup?'super_random':'normal',ab(),ab(),st,plan==='hluboko'||plan&&Math.random()<.5?{A:mul,B:mul}:{});
 g.onTurnEnd=(q,s)=>{if(q.phase==='playing')buf.push([s,features(q,s),plan?odhad(q,s):S.base(q,s)])};
 const mix=val&&!plan&&Math.random()<.25;const kdo=plan==='konec'&&val?dvojice():null;const w=S.playOut(g,kdo?{A:kdo[0],B:kdo[1]}:plan==='hluboko'?{A:deep,B:deep}:{A:pil(val),B:pil(mix?null:val)});
 for(const[s,x,b]of buf){fs.writeSync(fd,Buffer.concat([Buffer.from(x.buffer,x.byteOffset,D*4),Buffer.from(Uint8Array.from(x.subarray(D)))]));meta.push(w===s?1:(w==='A'||w==='B')?0:.5,seed+n,b)}n++}catch(e){err++;msg=String(e.stack).slice(0,400)}}
fs.closeSync(fd);const m=Float64Array.from(meta);fs.writeFileSync(out+'.m',Buffer.from(m.buffer));S.realLog(JSON.stringify({her:n,vzorku:meta.length/3,F,err,msg}));
