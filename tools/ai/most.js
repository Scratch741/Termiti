// Převod zpráv z online hry (GAME_STATE) na pozici pro plánování. Ví jen to, co hráč: co prošlo jeho rukou a co ukázal soupeř.
const S=require('./sim.js');const {C,O}=S;
/** ids = můj balíček (30 id). Vrací paměť hráče s metodami remember(zpráva), position(zpráva), zahral(karta), novyTah(). */
module.exports=function most(ids){let deck=ids.slice(),mem;
const base=c=>c.realBaseId||c.baseId||String(c.id).split('_')[0],tmpl=id=>C.CARD_MAP.get(id);
const inst=c=>({...tmpl(base(c)),baseId:base(c),id:c.id,cost:c.cost,costType:c.costType,costModifier:c.costModifier||0,isGenerated:!!c.isGenerated});
const newMem=()=>({mine:new Map(),myPile:[],opPile:[],opSeen:new Set(),myTraps:[],opTraps:[],turn:-1,combo:false,clone:0,fx:[],type:null,acted:false,lastMe:null,lastOp:null});
const gen=(id,n)=>Array.from({length:n},()=>({...C.makeInstance(tmpl(id)),isGenerated:true}));
/** Paměť hráče: co už prošlo mou rukou, co ukázal soupeř a které pasti jsou zamíchané v balíčcích. */
function remember(m){const now=new Map(m.myState.hand.map(c=>[c.id,c]));for(const[id,c]of mem.mine)if(!now.has(id)&&!c.gone){c.gone=true;mem.myPile.push(inst(c))}for(const[id,c]of now)if(!mem.mine.has(id))mem.mine.set(id,{...c});
 const l=m.lastPlayedCard;if(!l)return;const k=l.id+'|'+m.lastPlayedAction+'|'+m.lastPlayedByMe;if(mem.opSeen.has(k))return;mem.opSeen.add(k);const b=l.baseId;if(!tmpl(b))return;
 const trap=b==='C37'||b==='134';if(trap){const a=m.lastPlayedByMe?mem.myTraps:mem.opTraps,i=a.indexOf(b);if(i>=0)a.splice(i,1)}
 if(m.lastPlayedAction==='PLAYED'){const e=tmpl(b).effects||[],k=m.lastPlayedByMe?'lastMe':'lastOp',j=m.lastPlayedByMe?'lastOp':'lastMe';if(e.some(f=>f.type==='Mirror')&&mem[j])mem[k]=mem[j];else if(!(e.some(f=>f.type==='Clone')&&mem[k]))mem[k]=inst(l)}   // co zkopíruje Zrcadlo / Klon
 if(!m.lastPlayedByMe)mem.opPile.push({...inst(l),isGenerated:l.isGenerated||trap});
 if(m.lastPlayedAction==='PLAYED')for(const f of tmpl(b).effects||[])if(f.type==='AddToOpponentDeck')(m.lastPlayedByMe?mem.opTraps:mem.myTraps).push(...Array(f.count).fill(f.cardId))}
/** Pozice pro hledání: moje karty přesně, soupeřovy skryté jen jako počet (doplní je odhad v deep.js). */
function position(m){const me=m.mySide,op=O(me),g=S.newGame(deck,deck,'normal',[],[]);g.phase='playing';g.activeSide=me;g.turnNumber=m.turnNumber;g.winTarget={[me]:m.myWinTarget,[op]:m.oppWinTarget};g.pendingDecision=null;g.skippedEmptyDeck={[me]:false,[op]:!!m.passEndsGame};g.actedThisTurn={[me]:mem.acted,[op]:false};g.discardUsedThisTurn={[me]:!!m.myState.discardUsed,[op]:false};
 for(const[s,x]of[[me,m.myState],[op,m.oppState]]){const p=g.state[s];Object.assign(p,{castleHP:x.castleHP,wallHP:x.wallHP,maxWall:x.maxWall,resources:{...x.resources},mines:{...x.mines},pendingResources:(x.pendingResources||[]).map(z=>({...z})),auras:(x.auras||[]).map(a=>({...a})),maxHandSize:x.maxHandSize,cardAttackBoost:{...(x.cardAttackBoost||{})},attackCardsThisTurn:x.attackCardsThisTurn||0})}
 const p=g.state[me],q=g.state[op];p.hand=m.myState.hand.map(inst);p.discardPile=mem.myPile.slice();q.discardPile=mem.opPile.slice();p.nextCardIsCombo=mem.combo;p.cloneNextPlayed=mem.clone;p.lastPlayedType=mem.type;
 // Co platí jen v tomto tahu, musí se předat zvlášť: Krvavý měsíc / Ochromení / Rozbahněná cesta, Pavoučí síť a efekty „za každou zahranou kartu“.
 const bon=m.myState.damageBonus||0;p.attackBonusTurn=Math.max(0,bon);p.damageMalusTurn=Math.max(0,-bon);p.lastAuraTick=(m.myState.lastAuraTick||[]).slice();p.auraTickSeq=m.myState.auraTickSeq||0;p.webbedTurn=p.auras.some(a=>a.kind==='WEB')&&p.lastAuraTick.includes('WEB');
 const per=t=>mem.fx.filter(f=>f.type===t);p.drawCardOnPlay=per('DrawPerCardPlayed').map(f=>f.cardType||'');p.gainResourcePerCardPlayed=per('GainResourcePerCardPlayed');p.gainCastlePerCardPlayed=per('GainCastlePerCardPlayed');
 const left=deck.slice();for(const c of mem.mine.values())if(!c.isGenerated){const i=left.indexOf(base(c));if(i>=0)left.splice(i,1)}
 const tr=mem.myTraps.slice(0,m.myState.deckSize);let d=C.shuffle(left.map(id=>C.makeInstance(tmpl(id)))).slice(0,Math.max(0,m.myState.deckSize-tr.length));while(d.length+tr.length<m.myState.deckSize)d.push(C.makeInstance(tmpl(left[0]||deck[0])));p.deck=C.shuffle([...d,...tr.flatMap(id=>gen(id,1))]);
 const ot=mem.opTraps.slice(0,m.oppState.deckSize),pick=()=>C.makeInstance(tmpl(deck[Math.random()*deck.length|0]));q.hand=Array.from({length:m.oppState.handSize},pick);q.deck=C.shuffle([...Array.from({length:m.oppState.deckSize-ot.length},pick),...ot.flatMap(id=>gen(id,1))]);
 g.state[me].lastPlayedCard=mem.lastMe;g.state[op].lastPlayedCard=mem.lastOp;return g}
mem=newMem();
return{mem,base,tmpl,inst,remember,position,
 novyTah(){mem.combo=false;mem.clone=0;mem.fx=[];mem.acted=false},
 zahral(c){const e=c.effects||[];mem.combo=e.some(f=>f.type==='NextCardIsCombo');mem.clone=(e.find(f=>f.type==='CloneNextPlayed')||{}).count||0;mem.type=S.E.deriveCardType(c);mem.fx.push(...e.filter(f=>/PerCardPlayed$/.test(f.type)))}}};
