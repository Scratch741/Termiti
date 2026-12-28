// node smycka.js <pracovní složka> <hodin> – trénink bez dozoru na všech PC. Pomocné PC bez přestávky sbírají hry s odhadem výhry (gen.js … odhad),
// hlavní PC mezitím učí dvě sítě, změří je proti současné a do konce kola sbírá taky. nets/constructed.json se vymění jen za silnější.
// Hry: síť proti sobě, proti AI ze hry (hra.js) i proti ručnímu bodování, odhad výhry = dohrání až do konce hry (gen.js … konec).
// Nasadí se jen síť, která je v opakovaném souboji lepší než současná o CELOU chybu a proti AI ze hry (stejný balíček proti stejnému) není horší.
// Konec: soubor <složka>/smycka/stop. Průběh: <složka>/smycka/prubeh.txt. Měřítko = AI ze hry.
const fs=require('fs'),path=require('path'),os=require('os'),{spawn}=require('child_process');
const cekej=setTimeout,pis=console.log.bind(console);   // sim.js obojí v procesu vypíná
const SC=+process.env.ZKOUSKA||1;   // ZKOUSKA=0.05 zkrátí všechny časy a nic nenasadí
const W=process.argv[2],END=Date.now()+(+process.argv[3]||6)*36e5,PC=path.join(W,'pc'),V=path.join(PC,'vysledky'),DIR=path.join(W,'smycka'),KOLO=600*SC,N=Math.max(2,os.cpus().length-2);
fs.mkdirSync(DIR,{recursive:true});const A=f=>path.join(__dirname,f),sleep=ms=>new Promise(r=>cekej(r,ms));
const say=s=>{const t=new Date().toLocaleTimeString('cs-CZ')+' '+s;pis(t);fs.appendFileSync(path.join(DIR,'prubeh.txt'),t+'\n')};
const stop=()=>Date.now()>END||fs.existsSync(path.join(DIR,'stop'));
const run=(cmd,args,env={})=>new Promise(res=>{const k=spawn(cmd,args,{env:{...process.env,...env},stdio:['ignore','pipe','pipe']});try{os.setPriority(k.pid,os.constants.priority.PRIORITY_LOW)}catch{}let o='',e='';k.stdout.on('data',d=>o+=d);k.stderr.on('data',d=>e+=d);k.on('close',c=>{if(c)say('chyba '+args[0]+': '+(e||c).toString().slice(-300));res(o)});k.on('error',x=>{say('chyba '+x.message);res('')})});
const node=(...a)=>run(process.execPath,a.map(String));const all=(n,f)=>Promise.all(Array.from({length:n},(_,i)=>f(i)));
const uloha=(id,script,args)=>fs.writeFileSync(path.join(PC,'uloha.json'),JSON.stringify({id,script,args:args.map(String)}));
function score(files){let w=0,n=0,p=[],D={};for(const f of files){let r;try{r=JSON.parse(fs.readFileSync(f))}catch{continue}w+=r.w;n+=r.n;p.push(...r.pairs);if(r.err)say('arena chyba '+r.msg);for(const k in r.D){const d=D[k]=D[k]||[0,0];d[0]+=r.D[k][0];d[1]+=r.D[k][1]}}
 const m=n?w/n:.5;return{m:100*m,e:n?196*Math.sqrt(p.reduce((a,x)=>a+(x/2-m)**2,0)/p.length/p.length):99,n,D}}
const txt=s=>`${s.m.toFixed(1)} ± ${s.e.toFixed(1)} % (${s.n} her)`;
const duel=async(a,b,s,id,druh)=>score(await all(N,async i=>{const o=path.join(DIR,`${id}_${i}.json`);await node(A('arena.js'),a,b,s*SC,o,...(druh?[druh]:[]));return o}));
const slabe=s=>Object.entries(s.D).map(([k,d])=>[k,100*d[0]/d[1]]).sort((a,b)=>a[1]-b[1]).slice(0,5).map(x=>x[0]+' '+x[1].toFixed(0)).join(', ');
const{D:DD,N:NN}=require('./features.js'),RADEK=DD*4+3*NN;   // hry s jinými vstupy se přeskočí
const xs=(d,re)=>fs.existsSync(d)?fs.readdirSync(d).filter(f=>re.test(f)&&fs.existsSync(path.join(d,f.replace(/x$/,'m')))).map(f=>path.join(d,f)):[];
/** Nejnovější data režimu [m], do [a] MB. */
function data(m,a){const pick=(l,mb)=>{let s=0;return l.map(f=>[f,fs.statSync(f)]).filter(x=>x[1].size>1e5&&Math.abs(x[1].size/(fs.statSync(x[0].replace(/x$/,'m')).size/24)-RADEK)<.5).sort((x,y)=>y[1].mtimeMs-x[1].mtimeMs).filter(x=>(s+=x[1].size/1e6)<=mb).map(x=>x[0].slice(0,-2))};
 return[...pick([...xs(V,new RegExp('^'+m.v+'\\d[\\w-]*\\.x$')),...xs(DIR,new RegExp('^'+m.p+'\\d+_.*\\.x$'))],a)]}
/** Smaže vlastní stará data smyčky, aby nezaplnila disk (nechává posledních [mb] MB). */
function uklid(mb){let s=0;for(const[f,t]of[...xs(V,/^(od|kn|sn)\d[\w-]*\.x$/),...xs(DIR,/^[kors]\d+_.*\.x$/)].map(f=>[f,fs.statSync(f)]).sort((x,y)=>y[1].mtimeMs-x[1].mtimeMs))if((s+=t.size/1e6)>mb){fs.rmSync(f);fs.rmSync(f.replace(/x$/,'m'),{force:true})}}
// Dva režimy se střídají po kolech: šablony (liché) a Super náhodný (sudé) – tam AI zná jen pravidla a složení balíčku, ne předem daný balíček.
const REZIM=[{jm:'SUPER NÁHODNÝ',net:'super.json',gen:'super',mode:'super',par:'super',v:'sn',p:'s'},{jm:'šablony',net:'constructed.json',gen:'normal',mode:'normal',par:'zrcadlo',v:'kn',p:'k'}].map(m=>({...m,NET:path.join(__dirname,'nets',m.net)}));
const varianty=NET=>[{INIT:NET,LR:'8e-4',EP:6,WDK:'1',DI:'.25',DH:'.15'},{INIT:NET,LR:'8e-4',EP:6,WD:'.05',WDK:'.5',DI:'.2',DH:'.1',ROLL:'.6'},{LR:'1.5e-3',EP:10,WDK:'.7',DI:'.25',DH:'.15'},{INIT:NET,LR:'4e-4',EP:5,WDK:'.5',ROLL:'.85'}];
(async()=>{let r=1;while(fs.existsSync(path.join(DIR,`hotovo${r}`)))r++;say(`start, kolo ${r}, konec nejpozději ${new Date(END).toLocaleTimeString('cs-CZ')}`);
 for(const m of REZIM){m.proti=await duel(`sit|${m.NET}`,'hra',60,'h0'+m.p,m.par);say(`${m.jm}: současná síť proti AI ze hry ${txt(m.proti)}, nejslabší: ${slabe(m.proti)}`)}
 for(;!stop();r++){const m=REZIM[r%2],NET=m.NET,VAR=varianty(NET),kolo=r>>1,t0=Date.now();uloha(`${m.v}${r}_${t0%1e5}`,'gen.js',[KOLO,'{out}','{ai}/nets/'+m.net,.06,m.gen,m.mode==='super'||r%3?'':'Miracle,Válečné prapory,Útočník2,Sabotér,Kolos,Krysy a mor','konec',.4]);
  const d=data(m,2000),c=[];if(d.length>5)for(const i of[kolo%4,(kolo+1)%4]){const o=path.join(DIR,`n${r}_${i}.json`),l=await run('python',['-X','utf8',A('train.py'),o,...d],{MODE:m.mode,H:128,ROLL:.75,OMP_NUM_THREADS:N,OPENBLAS_NUM_THREADS:N,...VAR[i]});if(!fs.existsSync(o))continue;
   const s=await duel(`sit|${o}`,`sit|${NET}`,70,`a${r}_${i}`,m.gen==='super'?'super':undefined),q=l.trim().split('\n');say(`kolo ${r} ${m.jm}, síť ${i}: ${txt(s)} | ${q[0].split(',')[0]} | ${q[1]?.slice(0,70)} | ${q.pop()}`);c.push([s,o])}
  c.sort((a,b)=>b[0].m-a[0].m);if(c.length&&c[0][0].m>49.5){const o=c[0][1],f=await duel(`sit|${o}`,`sit|${NET}`,120,`b${r}`,m.gen==='super'?'super':undefined);const h=await duel(`sit|${o}`,'hra',60,`h${r}`,m.par),ok=f.m-50>f.e&&h.m>m.proti.m-h.e;say(`  nejlepší znovu ${txt(f)}, proti AI ze hry ${txt(h)}`);
   if(ok&&SC===1){fs.copyFileSync(NET,path.join(DIR,`pred${r}_${m.net}`));fs.copyFileSync(o,NET);m.proti=h;say(`  >>> NOVÁ SÍŤ NASAZENA, proti AI ze hry ${txt(h)}, nejslabší: ${slabe(h)}`)}}
  const zb=(KOLO*1000-(Date.now()-t0))/1000;if(zb>40)await all(N,i=>node(A('gen.js'),zb-10,path.join(DIR,`${m.p}${r}_${i}`),NET,.06,m.gen,'','konec'));
  while(Date.now()-t0<KOLO*1000+15e3)await sleep(2000);uklid(5000);fs.writeFileSync(path.join(DIR,`hotovo${r}`),'')}
 say('konec')})();
