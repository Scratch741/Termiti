// node koordinator.js <složka na data> [port] – rozdává práci pomocnému PC v domácí síti (viz worker.js).
// Přístup jen z místní sítě a s náhodným klíčem v adrese. Úloha = <složka>/uloha.json, výsledky = <složka>/vysledky/.
// Vlastní práce pro jeden PC: <složka>/uloha_<jméno PC>.json má přednost před uloha.json (null = nemá nic dělat). Jméno PC hlásí worker.js, uložené je i ve stav_<jméno>.txt.
const http=require('http'),fs=require('fs'),path=require('path'),crypto=require('crypto'),os=require('os');
const DIR=process.argv[2],PORT=+process.argv[3]||8123,R=path.join(__dirname,'..','..'),OUT=path.join(DIR,'vysledky');fs.mkdirSync(OUT,{recursive:true});
const kf=path.join(DIR,'klic.txt');if(!fs.existsSync(kf))fs.writeFileSync(kf,crypto.randomBytes(5).toString('hex'));const KEY=fs.readFileSync(kf,'utf8').trim();
const lan=a=>{a=a.replace(/^::ffff:/,'');return a==='127.0.0.1'||a==='::1'||/^(192\.168|10|172\.(1[6-9]|2\d|3[01]))\./.test(a)};
const pack=()=>{const f={};const add=(p)=>f[p]=fs.readFileSync(path.join(R,p)).toString('base64');
 for(const x of fs.readdirSync(R+'/server/game'))if(/\.(js|json)$/.test(x))add('server/game/'+x);for(const x of fs.readdirSync(__dirname))if(/\.js$/.test(x)&&x!=='koordinator.js')add('tools/ai/'+x);for(const x of fs.readdirSync(__dirname+'/nets'))if(x.endsWith('.json'))add('tools/ai/nets/'+x);
 const st=path.join(__dirname,'..','ai_stare');if(fs.existsSync(st))for(const x of [...fs.readdirSync(st),...fs.readdirSync(st+'/nets').map(x=>'nets/'+x)])if(/\.(js|json)$/.test(x))add('tools/ai_stare/'+x);   // záloha pro srovnání
 add('app/src/main/java/com/example/termiti/PresetDecks.kt');const s=JSON.stringify(f);return{hash:crypto.createHash('sha1').update(s).digest('hex'),s}};
const log=s=>console.log(new Date().toISOString().slice(11,19)+' '+s);const seen=new Set(),jmena=new Map();let stav={};
http.createServer((q,r)=>{const end=(c,b='',t='text/plain; charset=utf-8')=>{r.writeHead(c,{'content-type':t});r.end(b)};const ip=q.socket.remoteAddress||'';const u=q.url.split('?')[0].split('/').slice(1).map(decodeURIComponent);
 if(!lan(ip)||u[0]!==KEY)return end(404);if(!seen.has(ip)){seen.add(ip);log('připojen '+ip)}
 try{
  if(u[1]==='start')return end(200,`$ErrorActionPreference='Stop'
if(-not (Get-Command node -ErrorAction SilentlyContinue)){Write-Host 'Chybi Node.js. Nainstaluj ho prikazem: winget install OpenJS.NodeJS.LTS  - pak otevri nove okno a zkus to znovu.';return}
$d=Join-Path $env:LOCALAPPDATA 'DarkmageAI';New-Item -ItemType Directory -Force $d|Out-Null
Invoke-WebRequest -UseBasicParsing 'http://${q.headers.host}/${KEY}/worker' -OutFile (Join-Path $d 'worker.js')
try{$k=Add-Type -PassThru -Name Okno -Namespace Darkmage -MemberDefinition '[DllImport("kernel32.dll")] public static extern IntPtr GetStdHandle(int n);[DllImport("kernel32.dll")] public static extern bool GetConsoleMode(IntPtr h,out uint m);[DllImport("kernel32.dll")] public static extern bool SetConsoleMode(IntPtr h,uint m);'
$h=$k::GetStdHandle(-10);[uint32]$m=0;if($k::GetConsoleMode($h,[ref]$m)){[void]$k::SetConsoleMode($h,[uint32](($m -band 0xFFFFFFBFL) -bor 0x80))}}catch{}
node (Join-Path $d 'worker.js') 'http://${q.headers.host}/${KEY}'`);
  if(u[1]==='worker')return end(200,fs.readFileSync(__dirname+'/worker.js'));
  if(u[1]==='uloha'){let j=null;
   const pf=path.join(DIR,'pauza.txt');if(fs.existsSync(pf)&&fs.readFileSync(pf,'utf8').split(/\s+/).includes(ip.replace(/^::ffff:/,'')))return end(200,'null','application/json');   // pauza pro jeden PC: jeho adresa v pauza.txt
  const kdo=jmena.get(ip);if(!kdo)return end(200,'null','application/json');   // po připojení se PC do 15 s ohlásí jménem
  const vl=path.join(DIR,`uloha_${kdo}.json`);try{j=JSON.parse(fs.readFileSync(fs.existsSync(vl)?vl:path.join(DIR,'uloha.json'),'utf8'))}catch{}return end(200,JSON.stringify(j&&{...j,balik:pack().hash}),'application/json')}
  if(u[1]==='stav'){const s=u.slice(2,5).join(' ').replace(/[^\w -]/g,'').slice(0,80);const kdo=u[2]||'',t=new Date().toLocaleTimeString('cs-CZ')+' '+s;fs.writeFileSync(path.join(DIR,'stav.txt'),t);if(/^[\w-]{1,40}$/.test(kdo)){jmena.set(ip,kdo);fs.writeFileSync(path.join(DIR,`stav_${kdo}.txt`),t)}if(s!==stav[kdo]){stav[kdo]=s;log('stav: '+s+' vláken')}return end(200)}
  if(u[1]==='balik')return end(200,pack().s,'application/json');
  if(u[1]==='vysledek'&&q.method==='PUT'&&/^[\w-]+(\.\w+)?$/.test(u[2]||'')){const to=path.join(OUT,u[2]),w=fs.createWriteStream(to+'.part');let n=0;q.on('data',d=>{n+=d.length;if(n>3e9)q.destroy()});q.pipe(w);w.on('finish',()=>{fs.renameSync(to+'.part',to);log(`přijato ${u[2]} ${(n/1e6).toFixed(1)} MB`);end(200)});return}
 }catch(e){log('chyba '+e.message);return end(500)}
 end(404)}).listen(PORT,'0.0.0.0',()=>{for(const l of Object.values(os.networkInterfaces()).flat())if(l.family==='IPv4'&&!l.internal&&lan(l.address))log(`irm http://${l.address}:${PORT}/${KEY}/start | iex`)});
