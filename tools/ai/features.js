// Co síť o hře vidí. Jen to, co smí vědět hráč: svoji ruku, SLOŽENÍ svého balíčku (ne pořadí),
// svůj odhazovací balíček, soupeřův veřejný stav a karty, které soupeř už ukázal.
const {E,C,O}=require('./sim.js');const {knownDeck}=require('./known.js');
/* bez karet bossů kampaně (Bxx): síť je nezná a mimo kampaň se neobjeví */const IDS=C.ALL_CARDS.map(c=>c.id).filter(x=>!/^B\d\d$/.test(x)).sort(),IX=Object.fromEntries(IDS.map((x,i)=>[x,i])),N=IDS.length;
const KINDS=Object.keys(E.AURA_SOURCE),KX=Object.fromEntries(KINDS.map((k,i)=>[k,i]));
const RES=['MAGIC','ATTACK','STONES','CHAOS'],MIN=['MAGIC','ATTACK','STONES','CHAOS'];
// Povaha karty: 0 útok, 1 přímo do hradu, 2 boření hradeb, 3 stavba hradu, 4 hradby, 5 doly, 6 suroviny,
// 7 líznutí a karty navíc, 8 kletba, 9 aura, 10 kombo, 11–14 cena podle suroviny, 15 karty z ruky soupeře, 16 ničení dolů, 17 očista a ochrana
const NS=18;const AU={LEECH:[[1,1],[3,1]],BLEED:[[1,1]],POISON:[[1,1]],BONFIRE:[[3,1]],ALTAR:[[3,1],[4,1]],MASONS:[[4,1]],OBSERVATORY:[[7,1]],CAMP:[[6,1]],FORGE:[[6,1]],QUARRY:[[6,1]]};
function stat(c){const v=new Float32Array(NS);const f=(e,w)=>{if(!e)return;const a=(+e.amount||0)*w;switch(e.type){
 case'AttackPlayer':v[0]+=a;break;case'AttackPerDiscard':v[0]+=((e.base||0)+8)*w;break;case'WallStrike':v[0]+=12*w;break;case'MomentumAttack':v[0]+=(a||4*w);break;case'XScaledAttackPlayer':v[0]+=8*w;break;
 case'AttackCastle':v[1]+=a;break;case'XScaledAttackCastle':v[1]+=6*w;break;case'StealCastle':v[1]+=a;v[3]+=a;break;case'AttackWall':v[2]+=a;break;
 case'BuildCastle':v[3]+=a;break;case'ConvertWallToCastle':v[3]+=12*w;break;case'XScaledBuildCastle':v[3]+=6*w;break;case'BuildWall':v[4]+=a;break;
 case'AddMine':v[5]+=(a||w);break;case'ConvertMine':v[5]+=.3*w;break;case'AddResource':v[6]+=a;break;case'StealResource':case'DrainResource':v[6]+=a;break;case'DrawCard':v[7]+=(a||w);break;
 case'DecisionDrawFromDeck':case'DecisionFromDeck':case'DecisionFromDiscard':case'DecisionChooseType':case'DecisionMine':case'SmartJoker':case'DrawAuraCard':case'Mirror':case'Clone':case'CloneNextPlayed':case'RandomAuraCard':v[7]+=w;break;
 case'GiveRandomCard':case'AddCardsToHand':v[7]+=(e.count||1)*w;break;case'DrawPerCardPlayed':v[7]+=2*w;break;case'AddCardsToDeck':v[7]+=.2*(e.count||1)*w;break;
 case'StealCard':v[7]+=(e.count||1)*w;v[15]+=(e.count||1)*w;break;case'PeekAndStealHand':v[7]+=w;v[15]+=1.3*w;break;case'BurnCard':v[15]+=(e.count||1)*w;break;case'DecisionBurnOpponent':v[15]+=.3*w;break;
 case'DestroyMine':v[16]+=(a||w);break;case'ModifyHandCost':v[6]+=-4*(e.delta||0)*w;break;case'DiscountRandomCard':v[6]+=(e.delta||2)*(e.count||1)*w;break;case'DecisionChooseResource':v[6]+=((e.options||[])[0]||{}).amount*w||0;break;
 case'XScaledDualResource':v[6]+=4*w;break;case'GainCastlePerCardPlayed':v[3]+=2*a;break;case'GainResourcePerCardPlayed':v[6]+=2*a;break;case'Ward':v[17]+=w;break;case'CleanseCurses':case'DecisionDispelAura':case'DispelRandomAura':v[17]+=w;break;
 case'DecisionStealAura':v[9]+=w;v[17]+=w;break;case'RandomAura':case'ExtendAuras':v[9]+=w;break;case'DecisionCastAura':v[e.curse?8:9]+=w;break;case'NextCardIsCombo':v[10]+=.7*w;break;case'Breakthrough':v[7]+=.6*w;break;
 case'AddToOpponentDeck':v[1]+=2.5*(e.count||1)*w;break;case'ExplodeCards':v[1]+=3*e.castle*w;v[2]+=3*e.wall*w;break;case'RandomCurse':case'RandomCurseCards':v[8]+=w;break;case'ConditionalEffect':f(e.effect,w*.6);break;case'DecisionChooseEffect':(e.options||[]).forEach(o=>(o.effects||[o.effect||o]).forEach(x=>f(x,w/((e.options||[]).length||1))));break;
 case'AddAura':v[E.CURSE_AURAS.has(e.kind)?8:9]+=w;for(const[i,k]of AU[e.kind]||[])v[i]+=(e.amount||1)*Math.min(4,e.turns||1)*k*w;break}};
 (c.effects||[]).forEach(e=>f(e,1));for(const i of[0,1,2,3,4])v[i]/=10;v[6]/=5;if(c.isCombo)v[10]=1;v[11+RES.indexOf(c.costType)]=(c.cost||0)/8;return v}
const ST=Object.fromEntries(C.ALL_CARDS.map(c=>[c.id,stat(c)]));
const bid=c=>{const b=c.displayBaseId||c.baseId||String(c.id).split('_')[0];return b in IX?b:null};
// Útoky karty: [cíl 0 hráč / 1 hrad / 2 hradby, síla, zvláštní výpočet, váha podmíněného efektu]
const atk=c=>{const r=[];const f=(e,w)=>{if(!e)return;switch(e.type){case'AttackPlayer':r.push([0,e.amount,null,w]);break;case'AttackCastle':r.push([1,e.amount,null,w]);break;case'AttackWall':r.push([2,e.amount,null,w]);break;case'StealCastle':r.push([1,e.amount,'sat',w]);break;
 case'AttackPerDiscard':case'WallStrike':case'MomentumAttack':r.push([0,0,e,w]);break;case'XScaledAttackCastle':r.push([1,0,e,w]);break;case'ConditionalEffect':f(e.effect,w*.6)}};(c.effects||[]).forEach(e=>f(e,1));return r};
const AT=Object.fromEntries(C.ALL_CARDS.map(c=>[c.id,atk(c)]));
const PER=6+4+4+3+KINDS.length;const TIPS=22,SKRYTE=10,BL=17,BLIZKO=2*BL+3,D=2*PER+2+4*NS+TIPS+SKRYTE+BLIZKO,F=D+3*N;
/** x = Float32Array(F). Pozice „hráč side právě skončil tah“. */
function features(g,side,x=new Float32Array(F)){x.fill(0);let o=0;
 for(const s of[side,O(side)]){const p=g.state[s],T=g.winTarget[s],c=Math.max(0,p.castleHP);
  x[o]=c/50;x[o+1]=p.wallHP/20;x[o+2]=Math.max(0,20-c)/20;x[o+3]=Math.max(0,c-(T-25))/25;x[o+4]=(T-c)/50;x[o+5]=Math.max(0,10-p.wallHP)/10;o+=6;
  for(const r of RES)x[o++]=Math.min(30,p.resources[r]||0)/10;for(const r of MIN)x[o++]=(p.mines[r]||0)/3;
  x[o++]=p.hand.length/7;x[o++]=p.deck.length/30;x[o++]=(p.pendingResources||[]).length/2;
  for(const a of p.auras||[])if(a.turnsLeft>0&&a.kind in KX)x[o+KX[a.kind]]+=Math.min(4,a.turnsLeft)/3;o+=KINDS.length}
 x[o++]=g.turnNumber/30;x[o++]=g.mode==='super_random'?1:0;
 const me=g.state[side],op=g.state[O(side)];const add=(list,so,oo,w)=>{for(const c of list){const b=bid(c);if(!b)continue;const t=ST[b];for(let i=0;i<NS;i++)x[so+i]+=t[i]*w;if(oo>=0)x[oo+IX[b]]+=1}};
 add(me.hand,o,D,.25);for(const c of me.hand)x[o+11]+=(c.costModifier||0)*.03;
 const kd=g.mode==='super_random'?knownDeck(g,side).map(id=>C.CARD_MAP.get(id)):me.deck;add(kd,o+NS,D+N,1/Math.max(6,kd.length)*2);
 const all=me.deck.length+me.discardPile.length+me.hand.length;if(g.mode!=='super_random'){for(const l of[me.deck,me.hand,me.discardPile])add(l,o+2*NS,-1,2/all)}else add(me.discardPile,o+2*NS,-1,.1);
 add(op.discardPile,o+3*NS,D+2*N,.1);tips(g,side,x,o+4*NS);skryte(me,op,x,o+4*NS+TIPS);blizko(me,op,x,o+4*NS+TIPS+SKRYTE);return x}
const lich=p=>{let s=0;for(const a of p.auras||[])if(a.kind==='LICH'&&a.turnsLeft>0)s+=a.amount||0;return s};
// Zamíchané bomby a krysy (oba o nich vědí, neví se jen kde jsou) a trvalé posílení kostlivců: nejdřív soupeř, pak já.
function skryte(me,op,x,o){[op,me].forEach((p,i)=>{let b=0,k=0;for(const c of p.deck)if(c.isGenerated){const t=bid(c);if(t==='C37')b++;else if(t==='134')k++}const n=Math.max(1,p.deck.length);
 x[o+i*5]=b/3;x[o+i*5+1]=Math.min(1,3*b/n);x[o+i*5+2]=k/3;x[o+i*5+3]=Math.min(1,3*k/n);let s=lich(p);for(const v of Object.values(p.cardAttackBoost||{}))s+=v;x[o+i*5+4]=s/6})}
// Na co myslí člověk: co půjde zahrát příští kolo, jestli je v ruce výhra, co chybí a co propadne.
function tips(g,side,x,o){const me=g.state[side],op=g.state[O(side)],T=g.winTarget[side];const need={MAGIC:0,ATTACK:0,STONES:0,CHAOS:0},P=pristi(me,op),next=P.r;let dmg=0,wall=0,cas=0,build=0,play=0,combo=0,bestD=0,bestB=0,cheap=0;const left={...next};
 const rana=(b,left,cost,ct)=>{const t=[0,0,0];for(const[cil,a,e,w]of AT[b]||[]){let v=a;if(e==='sat')v=a;else{if(e)v=e.type==='AttackPerDiscard'?(e.base||0)+Math.floor((me.discardPile.length+1)/Math.max(1,e.every||1))*(e.perCard||1):e.type==='WallStrike'?me.wallHP+P.zed:e.type==='MomentumAttack'?e.base:Math.floor((next[ct]||0)/(e.divisor||1));
   else if(cil===0)v+=((me.cardAttackBoost||{})[b]||0)+(b==='166'?lich(me):0);v=Math.max(0,v+P.bon)}t[cil]+=v*w}return t};
 const hand=me.hand.map(c=>{const b=bid(c),t0=ST[b];if(!t0)return[c,null,0];const t=Float32Array.from(t0),k=Math.max(0,(c.cost||0)+(c.costModifier||0)+P.cena);if((AT[b]||[]).length){const d=rana(b,0,k,c.costType);t[0]=d[0]/10;t[1]=d[1]/10;t[2]=d[2]/10}return[c,t,k]}).filter(h=>h[1]).sort((a,b)=>(b[0].isCombo?1:0)-(a[0].isCombo?1:0)||a[2]-b[2]);
 for(const[c,t,k]of hand){const r=c.costType;need[r]+=k;if(k<=next[r]){play++;bestD=Math.max(bestD,(t[0]+t[1])*10);bestB=Math.max(bestB,t[3]*10)}
  if(c.isCombo&&!P.web&&k<=left[r]){left[r]-=k;combo++;dmg+=t[0]*10;cas+=t[1]*10;wall+=t[2]*10;build+=t[3]*10;if(t[6])left[r]+=t[6]*5}}
 let endD=0,endC=0,endB=0;for(const[c,t,k]of hand)if((!c.isCombo||P.web)&&k<=left[c.costType]){endD=Math.max(endD,t[0]*10);endC=Math.max(endC,t[1]*10);endB=Math.max(endB,t[3]*10)}
 const oc=Math.max(1,op.castleHP),ow=Math.max(0,op.wallHP-wall),hit=Math.max(0,dmg+endD-ow)+cas+endC,miss=Math.max(1,T-me.castleHP);
 x[o]=play/5;x[o+1]=combo/4;x[o+2]=Math.min(2,hit/oc);x[o+3]=hit>=oc?1:0;x[o+4]=Math.min(2,(build+endB)/miss);x[o+5]=build+endB>=miss?1:0;x[o+6]=bestD/15;x[o+7]=bestB/15;
 for(let i=0;i<4;i++){const r=RES[i];x[o+8+i]=Math.min(3,Math.max(0,need[r]-next[r])/10);x[o+12+i]=Math.min(3,Math.max(0,next[r]-need[r])/10)}
 x[o+16]=Math.max(0,me.hand.length+1-(me.maxHandSize||7))+(me.hand.length>=6?.5:0);x[o+17]=Math.max(0,me.wallHP-28)/12;x[o+18]=play===0?1:0;
 // soupeř: kolik hradu mu nejvýš chybí k výhře a jak moc je zásoben
 x[o+19]=Math.max(0,20-(g.winTarget[O(side)]-op.castleHP))/20;let s=0;for(const r of RES)s+=(op.resources[r]||0)+(op.mines[r]||0);x[o+20]=s/30;x[o+21]=(me.castleHP-op.castleHP+(me.wallHP-op.wallHP)/2)/50}
/** Co hráče [p] čeká na začátku jeho příštího tahu: suroviny po dolech, blokádách a odebírání, změna hradu a hradeb, úprava útoků, zdražení, Pavoučí síť. */
function pristi(p,q){const au=p.auras||[],crown=(q.auras||[]).some(a=>a.kind==='CROWN'&&a.turnsLeft>0),bl=new Set(),r={MAGIC:0,ATTACK:0,STONES:0,CHAOS:0};let hrad=0,celkem=0,zed=0,bon=0,utok=0,cena=0,web=0,watch=0,hex=0;
 if(au.length){const m=E.mineBlockedTurns(p);for(const t in m)if(m[t]>0)bl.add(t)}
 for(const t of RES)r[t]=(p.resources[t]||0)+(bl.has(t)?0:p.mines[t]||0);for(const x of p.pendingResources||[])if(x.turnsLeft<=1)r[x.type]=(r[x.type]||0)+x.amount;
 for(const a of au){if(!(a.turnsLeft>0))continue;const n=a.turnsLeft,m=(a.amount||0)*(crown&&E.CURSE_AURAS.has(a.kind)?2:1);switch(a.kind){case'BLOOD_MOON':bon+=m;break;case'CRIPPLE':case'MUD':bon-=m;break;case'WEB':web=1;break;case'PRICE':cena+=m;break;
  case'BONFIRE':hrad+=m;celkem+=m*n;break;case'ALTAR':hrad+=m;zed+=m;celkem+=m*n;break;case'MASONS':zed+=m;break;case'SINKHOLE':zed-=m;break;case'PLAGUE':case'BLEED':case'POISON':case'LEECH':hrad-=m;celkem-=m*n;break;
  case'FORGE':r.ATTACK+=m;break;case'SHRINE':r.MAGIC+=m;break;case'QUARRY':r.STONES+=m;break;case'CAMP':case'LEGION':utok+=m;break;case'WATCH':watch+=m;break;case'HEX':hex+=m}}
 r.ATTACK=Math.max(0,r.ATTACK-watch-hex);r.STONES=Math.max(0,r.STONES-hex);if(utok)utok=Math.max(0,utok+bon);
 return{r,hrad,celkem,zed,bon,utok,cena,web,bloku:bl.size}}
/** Za kolik vlastních tahů hráče zabije Únava (balíček + rostoucí ztráty), když se nic nezmění. */
function unavaTahu(p,extra){let c=p.castleHP+extra,f=p.fatigue||0,n=p.deck.length;while(c>0&&n<99){f+=2;c-=f;n++}return n}
function blizko(me,op,x,o){const kon=[];[[me,op],[op,me]].forEach(([p,q],i)=>{const P=pristi(p,q),b=o+i*BL;x[b]=P.hrad/10;x[b+1]=P.celkem/20;x[b+2]=P.zed/10;x[b+3]=P.bon/6;x[b+4]=P.utok/10;x[b+5]=P.cena/2;x[b+6]=P.web;x[b+7]=P.bloku/2;
  for(let j=0;j<4;j++)x[b+8+j]=Math.min(30,P.r[RES[j]])/10;x[b+12]=p.castleHP+P.celkem<=0?1:0;let k=0;for(const a of p.auras||[])if(a.turnsLeft>0&&E.CURSE_AURAS.has(a.kind))k++;x[b+13]=k/3;
  if(p.fatigueOn){const n=unavaTahu(p,P.celkem);kon.push(n);x[b+14]=6/(n+3);x[b+15]=Math.max(0,6-p.deck.length)/6;x[b+16]=(p.fatigue||0)/10}});
 if(kon.length===2){x[o+2*BL]=1;const d=kon[1]-kon[0];x[o+2*BL+1]=Math.max(-6,Math.min(6,d))/6;x[o+2*BL+2]=(d>=0?1:-1)*4/(Math.min(...kon)+2)}}
module.exports={ST,features,F,D,N,NS,TIPS,SKRYTE,BLIZKO,PER,IDS,KINDS,pristi};
