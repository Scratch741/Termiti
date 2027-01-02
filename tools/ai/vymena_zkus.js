// Porovná pravidla výměny: node vymena_zkus.js <normal|super_random> <sekund> <out.json> [tabulka.json] [mistr]
// Dvojice her se stejnými balíčky a prohozenými stranami; hráč 1 = naučená tabulka, hráč 2 = soupeřovo pravidlo (střídá se: nic / cena 5+).
const S=require('./sim.js'),{PRESET,names}=require('./decks.js'),fs=require('fs'),V=require('./vymena.js'),RA=require('./rada.js').nacti(__dirname+'/nets/hry935.json');
const [,,mod,sec,out,tab='',mistr='']=process.argv,T=V.nacti(tab||undefined),pick=a=>a[Math.random()*a.length|0],end=Date.now()+sec*1e3,r=[];let P=(g,s)=>RA(g,s),err=0;
if(mistr){const d={sims:64,z:1,k:4,kol:1,rozh:1,rada:P,skore:RA.skore,kritik:require('./kritik.js').nacti(__dirname+'/nets/kritik935.json')};P=(g,s)=>require('./dohra.js').tah(g,s,d)}
const SOU={nic:()=>[],cena5:(g,s)=>g.state[s].hand.filter(c=>(c.cost||0)>=5)};let i=Math.random()*2|0;
while(Date.now()<end){const n=Object.keys(SOU)[i++%2],d=[pick(names),pick(names)];for(const me of['A','B'])try{let k=0;const mull={[me]:(g,s)=>{const x=V.pro(mod,T)(g,s);k=x.length;return x},[me==='A'?'B':'A']:SOU[n]};
 const g=mod==='normal'?S.newGame(PRESET[d[me==='A'?0:1]],PRESET[d[me==='A'?1:0]],mod,[],[],null,mull):S.newGame(null,null,mod,[],[],null,mull),w=S.playOut(g,{A:P,B:P});r.push([n,me,w===me?1:w==='DRAW'?.5:0,k])}catch(e){if(err++<2)process.stderr.write(String(e.stack).slice(0,300)+'\n')}}
fs.writeFileSync(out,JSON.stringify(r));process.stdout.write(mod+' '+r.length+' chyb '+err+'\n');process.exit(0);
