// node smycka2.js <pracovní složka> <hodin> [minut sběru] – učení rady (rada.js) od dohrávání (dohra.js) na všech PC.
// Kolo: sběr rozhodnutí (gen.js … dohra) → train_rada.py → souboj s AI ze hry v obou režimech a s předchozí radou → lepší rada se nasadí do nets/rada.json a dohrávání ji příště použije.
// Prostředí: BEZRADY=1 dohrávat jen AI ze hry (3× víc dat), BEZTADY=1 nesbírat na tomhle PC, POMOCNIKU=kolik PC čekat.
// Konec: soubor <složka>/rada/stop, průběh: <složka>/rada/prubeh.txt
const fs=require('fs'),path=require('path'),os=require('os'),{spawn}=require('child_process');const cekej=setTimeout,pis=console.log.bind(console);
const W=process.argv[2],END=Date.now()+(+process.argv[3]||6)*36e5,SBER=(+process.argv[4]||20)*60,PC=path.join(W,'pc'),V=path.join(PC,'vysledky'),DIR=path.join(W,'rada'),NET=path.join(__dirname,'nets','rada.json'),N=Math.max(2,os.cpus().length-2),SIMS=+process.env.SIMS||32;
const{D,N:NN}=require('./features.js'),R=require('./rada.js'),ROZMER=[D,3*NN,R.EX,R.SLOT,R.MD].join();fs.mkdirSync(DIR,{recursive:true});const A=f=>path.join(__dirname,f),sleep=ms=>new Promise(r=>cekej(r,ms));
const say=s=>{const t=new Date().toLocaleTimeString('cs-CZ')+' '+s;pis(t);fs.appendFileSync(path.join(DIR,'prubeh.txt'),t+'\n')},stop=()=>Date.now()>END||fs.existsSync(path.join(DIR,'stop'));
const run=(cmd,args,env={})=>new Promise(res=>{const k=spawn(cmd,args.map(String),{env:{...process.env,...env},stdio:['ignore','pipe','pipe']});try{os.setPriority(k.pid,os.constants.priority.PRIORITY_LOW)}catch{}let o='',e='';k.stdout.on('data',d=>o+=d);k.stderr.on('data',d=>e+=d);k.on('close',c=>{if(c)say('chyba '+path.basename(args[0])+': '+(e||c).toString().slice(-400));res(o)})});
const all=f=>Promise.all(Array.from({length:N},(_,i)=>f(i)));
const duel=async(a,b,s,druh,id)=>{const fsx=await all(async i=>{const o=path.join(DIR,`${id}_${i}.json`);await run(process.execPath,[A('arena.js'),a,b,s,o,druh]);return o});let w=0,n=0,p=[],D={};for(const f of fsx)try{const r=JSON.parse(fs.readFileSync(f));fs.rmSync(f);w+=r.w;n+=r.n;p=p.concat(r.pairs);if(r.err)say('arena chyba '+r.msg);for(const k in r.D){const d=D[k]=D[k]||[0,0];d[0]+=r.D[k][0];d[1]+=r.D[k][1]}}catch{}
 const m=w/n;return{m:100*m,e:196*Math.sqrt(p.reduce((a,x)=>a+(x/2-m)**2,0)/p.length/p.length),n,D}};const txt=s=>`${s.m.toFixed(1)} ± ${s.e.toFixed(1)} %`;
(async()=>{let r=1;while(fs.existsSync(path.join(DIR,`hotovo${r}`)))r++;say(`start, kolo ${r}, konec nejpozději ${new Date(END).toLocaleTimeString('cs-CZ')}`);
 for(;!stop();r++){const mam=fs.existsSync(NET),id=`rd${r}_${Date.now()%1e5}`;
  if(!process.env.JENUC){fs.writeFileSync(path.join(PC,'uloha.json'),JSON.stringify({id,script:'gen.js',args:[SBER,'{out}',mam&&!process.env.BEZRADY?'{ai}/nets/rada.json':'-',.04,'vse','','dohra',SIMS].map(String)}));
   if(process.env.BEZTADY)await sleep(SBER*1000);else await all(i=>run(process.execPath,[A('gen.js'),SBER,path.join(DIR,`${id}_tady_${i}`),mam&&!process.env.BEZRADY?NET:'-',.04,'vse','','dohra',SIMS]));for(let i=0;i<30&&fs.readdirSync(V).filter(f=>f.startsWith(id)&&f.endsWith('.hotovo')).length<(+process.env.POMOCNIKU||3);i++)await sleep(3000)}
  const d=[V,DIR].flatMap(q=>fs.readdirSync(q).filter(f=>/^rd\d+_.*\.s$/.test(f)).map(f=>path.join(q,f))).sort((a,b)=>+/rd(\d+)_/.exec(b)[1]-+/rd(\d+)_/.exec(a)[1]);let mb=0;const files=d.filter(f=>(mb+=fs.statSync(f).size/1e6)<3000).map(f=>f.slice(0,-2));
  const o=path.join(DIR,`rada${r}.json`),l=(await run('python',['-X','utf8',A('train_rada.py'),o,...files],{ROZMER,OMP_NUM_THREADS:N,OPENBLAS_NUM_THREADS:N})).trim().split('\n');say(`kolo ${r}: ${l[0]} | ${l[l.length-1]}`);
  if(fs.existsSync(o)){const z=await duel(`rada|${o}`,'hra',25,'zrcadlo','z'),s=await duel(`rada|${o}`,'hra',25,'super','s');let ok=z.m+s.m>100;say(`  rada ${r} proti AI ze hry: stejný deck ${txt(z)}, super náhodný ${txt(s)} (${z.n+s.n} her)`);
   if(mam){const a=await duel(`rada|${o}`,`rada|${NET}`,25,'zrcadlo','a'),b=await duel(`rada|${o}`,`rada|${NET}`,25,'super','b');ok=a.m+b.m-100>Math.hypot(a.e,b.e);say(`  proti minulé radě: ${txt(a)}, super ${txt(b)}`)}
   if(ok){fs.copyFileSync(o,NET);say('  >>> NOVÁ RADA NASAZENA')}}
  fs.writeFileSync(path.join(DIR,`hotovo${r}`),'');if(process.env.JENUC)break}
 say('konec')})();
