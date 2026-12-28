// Pomocný PC: node worker.js <adresa koordinátora> [vláken]. Bere úlohy, hraje hry a posílá výsledky zpět. Konec = zavřít okno.
const fs=require('fs'),path=require('path'),os=require('os'),http=require('http'),{spawn}=require('child_process');
const URL0=process.argv[2],T=+process.argv[3]||Math.max(1,os.cpus().length-(os.cpus().length>6?2:1)),ROOT=path.join(__dirname,'balik'),TMP=path.join(__dirname,'tmp');const OK=new Set(['gen.js','arena.js','meta.js']);
const NAME=os.hostname().replace(/[^\w-]/g,'')||'pc';const say=s=>console.log(new Date().toLocaleTimeString('cs-CZ')+'  '+s);let last=null,have=null,kids=[],warned=false;
process.on('exit',()=>kids.forEach(k=>k.kill()));process.on('SIGINT',()=>process.exit());
const get=async p=>{const r=await fetch(URL0+p,{signal:AbortSignal.timeout(30000)});if(!r.ok)throw new Error('odpověď '+r.status);return r.json()};
const put=f=>new Promise((ok,no)=>{const q=http.request(URL0+'/vysledek/'+path.basename(f),{method:'PUT',headers:{'content-length':fs.statSync(f).size}},r=>{r.resume();r.on('end',()=>r.statusCode===200?ok():no(new Error('odpověď '+r.statusCode)))});q.on('error',no);fs.createReadStream(f).pipe(q)});
async function update(h){if(have===h)return;const f=await get('/balik');fs.rmSync(ROOT,{recursive:true,force:true});for(const p in f){const t=path.resolve(ROOT,p);if(!t.startsWith(ROOT+path.sep))continue;fs.mkdirSync(path.dirname(t),{recursive:true});fs.writeFileSync(t,Buffer.from(f[p],'base64'))}have=h;say('herní soubory aktualizovány')}
const run=(job,i)=>new Promise(res=>{const base=`${job.id}_${NAME}_${i}`,ai=path.join(ROOT,'tools','ai');const args=[path.join(ai,job.script),...job.args.map(a=>String(a).replaceAll('{out}',path.join(TMP,base)).replaceAll('{i}',i).replaceAll('{ai}',ai))];
 const k=spawn(process.execPath,args,{stdio:['ignore','ignore','pipe']});kids.push(k);try{os.setPriority(k.pid,os.constants.priority.PRIORITY_BELOW_NORMAL)}catch{}let e='';k.stderr.on('data',d=>e+=d);k.on('error',x=>e+=x);
 k.on('close',async c=>{kids=kids.filter(x=>x!==k);if(c||e)say('chyba: '+(e||c).toString().slice(0,300));let n=0;for(const f of fs.readdirSync(TMP))if(f===base||f.startsWith(base+'.')){const p=path.join(TMP,f);for(let t=0;t<5;t++)try{await put(p);n++;break}catch(x){say('odesílání: '+x.message);await new Promise(r=>setTimeout(r,3000))}fs.rmSync(p,{force:true})}res(n)})});
const stav=()=>fetch(URL0+'/stav/'+NAME+'/'+(kids.length?last:'ceka')+'/'+kids.length,{signal:AbortSignal.timeout(8000)}).then(r=>r.text()).catch(()=>{});setInterval(stav,15000);
async function loop(){try{const job=await get('/uloha');if(warned){warned=false;say('spojení obnoveno')}
  if(job&&job.id!==last){last=job.id;if(!/^[\w-]+$/.test(job.id)||!OK.has(job.script))say('neznámá úloha, přeskakuji');else{await update(job.balik);fs.rmSync(TMP,{recursive:true,force:true});fs.mkdirSync(TMP,{recursive:true});say(`úloha ${job.id} (${job.script})…`);
   const n=(await Promise.all(Array.from({length:T},(_,i)=>run(job,i)))).reduce((a,b)=>a+b,0);const f=path.join(TMP,`${job.id}_${NAME}.hotovo`);fs.writeFileSync(f,JSON.stringify({vlaken:T,souboru:n}));await put(f);say(`hotovo, odesláno ${n} souborů`)}}
 }catch(e){last=null;if(!warned){warned=true;say('hlavní PC neodpovídá, zkouším dál ('+(e.cause?.code||e.message)+')')}}setTimeout(loop,5000)}
say(`Připraveno: ${NAME}, ${T} vláken. Čekám na práci. Konec: zavřít okno.`);loop();
