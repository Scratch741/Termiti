// Měření výměny karet na začátku: oba hráči vracejí karty náhodně (každou na 50 %), hraje rychlá síť (rada.js).
// node vymena_data.js <normal|super_random> <sekund> <out.json>   → řádky {a,b,w}: a/b = [ruka [[karta,nechal]], balíček, začínal], w = vyhrál A
// Vyhodnocení: vymena_uc.py
const S=require('./sim.js'),{PRESET,names}=require('./decks.js'),fs=require('fs'),R=require('./rada.js').nacti(__dirname+'/nets/hry935.json');
function sbirej(mod,sec,out){const pick=a=>a[Math.random()*a.length|0],end=Date.now()+sec*1e3,r=[];let err=0;const P=(g,s)=>R(g,s);
while(Date.now()<end){try{const z={};const m=(g,s)=>{const p=g.state[s],k=p.hand.map(c=>[c.baseId||c.id,Math.random()<.5?1:0]);z[s]=[k,p.deck.map(c=>c.baseId||c.id)];return p.hand.filter((c,i)=>!k[i][1])};
 const g=mod==='normal'?S.newGame(PRESET[pick(names)],PRESET[pick(names)],mod,[],[],null,{A:m,B:m}):S.newGame(null,null,mod,[],[],null,{A:m,B:m});const f=g.activeSide;z.A.push(f==='A'?1:0);z.B.push(f==='B'?1:0);
 const w=S.playOut(g,{A:P,B:P});r.push({a:z.A,b:z.B,w:w==='A'?1:w==='B'?0:.5})}catch(e){err++;if(err<3)process.stderr.write(String(e.stack).slice(0,400)+'\n')}}
fs.writeFileSync(out,JSON.stringify(r));process.stdout.write(mod+' her '+r.length+' chyb '+err+'\n')}
module.exports={sbirej};if(require.main===module){sbirej(process.argv[2],+process.argv[3],process.argv[4]);process.exit(0)}
