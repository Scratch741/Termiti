'use strict';
/**
 * Databáze karet – portováno z Kotlin allCards v Gameviewmodel.kt
 * Formát řádku: [id, name, cost, costType, isCombo, effects[], rarity]
 */

// ── Effect helpers ────────────────────────────────────────────────────────────
const ar = (t,n)    => ({ type:'AddResource',       resType:t, amount:n });
const am = (t,n=1)  => ({ type:'AddMine',           resType:t, amount:n });
const bw = (n)      => ({ type:'BuildWall',          amount:n });
const bc = (n)      => ({ type:'BuildCastle',        amount:n });
const rcw = ()      => ({ type:'ResetCastleWall' });                  // hrad i hradby na hodnoty ze začátku hry (nahoru i dolů)
const uDk = ()      => ({ type:'UniqueDeck' });                       // podmínka: v lízacím balíčku nejsou dvě stejné karty
const cwtc= ()      => ({ type:'ConvertWallToCastle' });
const ap = (n)      => ({ type:'AttackPlayer',       amount:n });
const aw = (n)      => ({ type:'AttackWall',         amount:n });
const ac = (n)      => ({ type:'AttackCastle',       amount:n });
const sr = (t,n)    => ({ type:'StealResource',      resType:t, amount:n });
const dr = (t,n)    => ({ type:'DrainResource',      resType:t, amount:n });
const cd = (c,e)    => ({ type:'ConditionalEffect',  condition:c, effect:e });
const dm = (t,n=1)  => ({ type:'DestroyMine',        resType:t, amount:n });
const sc = (n=1)    => ({ type:'StealCard',          count:n });
const bn = (n=1)    => ({ type:'BurnCard',           count:n });
const ad = (id,n)   => ({ type:'AddCardsToDeck',     cardId:id, count:n });
const bca= (id,n)   => ({ type:'BoostCardAttack',    cardId:id, amount:n });
const aod= (id,n)   => ({ type:'AddToOpponentDeck',  cardId:id, count:n });
const exc= (id,c,w) => ({ type:'ExplodeCards',       cardId:id, castle:c, wall:w });   // Krysař: každá karta [id] v soupeřově ruce a balíčku zmizí a ubere mu hrad a hradby
const tod= (e)      => ({ type:'TrapOnDraw',          effect:e });
const dc = (n=1)    => ({ type:'DrawCard',           count:n });
const dbb= (n=1)    => ({ type:'DrawBoth',           count:n });
const cnp= (n=2)    => ({ type:'CloneNextPlayed',    count:n });
const sca= (n)      => ({ type:'StealCastle',        amount:n });
// X-kost efekty
const xap= (d=2)    => ({ type:'XScaledAttackPlayer', divisor:d });
const xac= (d=2)    => ({ type:'XScaledAttackCastle', divisor:d });
const xbc= (d=2)    => ({ type:'XScaledBuildCastle',  divisor:d });
const xdr= (tA,tB,d=2) => ({ type:'XScaledDualResource', typeA:tA, typeB:tB, divisor:d });
const swh= ()       => ({ type:'SwapHands' });
const rnh= ()       => ({ type:'RandomizeHands' });
const grc= (ct)     => ({ type:'GiveRandomCard', costType:ct });
const mhc= (d,opp=false) => ({ type:'ModifyHandCost', delta:d, ...(opp ? {targetOpponent:true} : {}) });
const dpc= (ct=null)=> ({ type:'DrawPerCardPlayed', ...(ct ? {cardType:ct} : {}) });
const grp= (t,n,ct=null) => ({ type:'GainResourcePerCardPlayed', resType:t, amount:n, ...(ct ? {cardType:ct} : {}) });
const gcp= (n,ct=null)   => ({ type:'GainCastlePerCardPlayed',   amount:n,             ...(ct ? {cardType:ct} : {}) });
const ss = ()            => ({ type:'ShapeShift' });
const cvM= (from,to)     => ({ type:'ConvertMine', from, to });
// Rozhodnutí
const dbo= (n=4)         => ({ type:'DecisionBurnOpponent',  picks:n });
const dct= (ct,n=4,cr=0) => ({ type:'DecisionChooseType',    cardType:ct, picks:n, ...(cr ? {costReduction:cr} : {}) });
const dfd= (n=4)         => ({ type:'DecisionFromDiscard',   picks:n });
const dfk= (n=4)         => ({ type:'DecisionFromDeck',      picks:n });
const dfkd=(n=4,cr=0)    => ({ type:'DecisionDrawFromDeck',  picks:n, ...(cr ? {costReduction:cr} : {}) });
const dmine= ()          => ({ type:'DecisionMine' });
const sj   = ()          => ({ type:'SmartJoker' });
const brk  = (n=1)       => ({ type:'Breakthrough', draw:n });
const ws   = ()          => ({ type:'WallStrike' });                       // útok za vlastní hradby, ty padnou na 0
const apd  = (n=1,every=1,base=0) => ({ type:'AttackPerDiscard', perCard:n, ...(every > 1 ? {every} : {}), ...(base ? {base} : {}) }); // útok za počet karet v odhazovacím balíčku (every = za každé N, base = útok navíc)
const ach  = (id,n)      => ({ type:'AddCardsToHand', cardId:id, count:n });                 // kopie karty rovnou do ruky
const exa  = (t=2)       => ({ type:'ExtendAuras', turns:t });                               // tvé aury vydrží o t kol déle
const rau  = ()          => ({ type:'RandomAura' });
const rcc  = (n,hand)     => ({ type:'RandomCurseCards', count:n, ...(hand ? {toHand:true} : {}) });       // n náhodných karet kleteb do ruky / balíčku
const dca  = (curse) => ({ type:'DecisionCastAura', picks:4, ...(curse ? {curse:true} : {}) }); // vyber auru / kletbu a hned ji spusť
const dsa  = (chaos=3)   => ({ type:'DecisionStealAura', chaos });         // ukradni soupeři auru; nemá-li žádnou, chaos
const dac  = ()          => ({ type:'DrawAuraCard' });                     // lízni kartu s aurou (když není, nelízne nic)
const rac  = (n,hand)    => ({ type:'RandomAuraCard', count:n, toHand:!!hand }); // n náhodných karet s aurou do ruky / balíčku
const rcu  = ()          => ({ type:'RandomCurse' });                                        // náhodná kletba na soupeře (RANDOM_CURSES)                                         // náhodná aura (RANDOM_AURAS v engine.js)
const wrd  = (t=1)       => ({ type:'Ward', turns:t });                    // aura: nemůžeš přijít o hrad ani hradby
const dcv  = ()          => ({ type:'DecisionConvertResource' });          // Kámen mudrců: celá zásoba suroviny → jiná
const dda  = ()          => ({ type:'DecisionDispelAura' });               // (dřív Očista) vyber auru a zruš ji
const ccl  = ()          => ({ type:'CleanseCurses' });                    // Očista: zruš všechny kletby na sobě
const dra  = ()          => ({ type:'DispelRandomAura' });                 // zruš soupeři náhodnou auru (ne kletbu)
const aura = (kind,t,n,opp=false) => ({ type:'AddAura', kind, turns:t, amount:n, ...(opp ? {onOpponent:true} : {}) }); // trvající efekt
const rpw  = (t,per)     => ({ type:'ResourcePerWall', resType:t, per });  // +1 suroviny za každých `per` hradeb
const mma  = (b,bon)     => ({ type:'MomentumAttack', base:b, bonusPerAttack:bon });
const psh  = ()          => ({ type:'PeekAndStealHand' });
const dcr  = (opts)      => ({ type:'DecisionChooseResource', options:opts });
const ddr  = (opts)      => ({ type:'DecisionChooseResource', options:opts, drain:true });   // vybranou surovinu ztratí soupeř
const dce  = (...opts)   => ({ type:'DecisionChooseEffect', options:opts });                 // Válečná rada: vyber jednu z možností (každá = seznam efektů)
const ddc  = (n=2,p=4)   => ({ type:'DecisionDiscardCopies', copies:n, picks:p });          // Kronikář věků: karta z odhazovacího balíčku → n kopií do balíčku

// Conditions
const rA  = (t,v) => ({ type:'ResourceAbove',           resType:t, threshold:v });
const rMO = (t)   => ({ type:'ResourceMoreThanOpponent', resType:t });
const oCu = ()    => ({ type:'OpponentCursed' });   // na soupeři je aspoň 1 kletba (Obří pavouk)
const wA  = (v)   => ({ type:'WallAbove',     threshold:v });
const wB  = (v)   => ({ type:'WallBelow',     threshold:v });
const cA  = (v)   => ({ type:'CastleAbove',   threshold:v });
const cB  = (v)   => ({ type:'CastleBelow',   threshold:v });

// ── Rarity max copies ─────────────────────────────────────────────────────────
const MAX_COPIES = { COMMON:3, RARE:2, EPIC:2, LEGENDARY:1 };

// ── Raw card data ─────────────────────────────────────────────────────────────
// [id, name, cost, costType, isCombo, effects, rarity]
const RAW = [
  // ── Útok (platí ATTACK) ──────────────────────────────────────────────────
  ['001','Rychlý útok',    2,'ATTACK',1,[ap(6)],               'COMMON'],
  ['008','Déšť šípů',      1,'ATTACK',1,[ac(3)],               'COMMON'],
  ['003','Ohnivá koule',   3,'MAGIC', 0,[ac(8)],               'RARE'],
  ['007','Silný úder',     4,'ATTACK',0,[ap(12)],              'COMMON'],
  ['006','Převaha síly',   3,'ATTACK',0,[cd(rMO('ATTACK'), ac(10))],   'RARE'],
  ['017','Válečný sekyrník',4,'ATTACK',0,[ap(8),sr('ATTACK',2)],       'RARE'],

  // ── Stavba (platí STONES) ────────────────────────────────────────────────
  ['002','Kamenná zeď',    3,'STONES',0,[bw(9), ar('STONES',1)],'COMMON'],
  ['010','Palisáda',       2,'STONES',0,[bw(6), ar('STONES',1)],'COMMON'],
  ['005','Posila hradu',   2,'STONES',0,[bc(5)],               'COMMON'],
  ['009','Pevné základy',  4,'STONES',0,[bc(8), ar('STONES',1)],'COMMON'],
  ['018','Mohutná věž',    5,'STONES',0,[bw(15)],              'RARE'],

  // ── Zdroje okamžité (platí MAGIC) ────────────────────────────────────────
  ['004','Magie',          0,'MAGIC', 1,[ar('MAGIC',2)],       'RARE'],
  ['011','Zásoby kamene',  1,'MAGIC', 1,[ar('STONES',3)],      'RARE'],
  ['012','Mobilizace',     1,'MAGIC', 1,[ar('ATTACK',3)],      'RARE'],

  // ── Doly (platí MAGIC) ───────────────────────────────────────────────────
  ['013','Magický pramen', 3,'MAGIC', 0,[am('MAGIC',1)],       'RARE'],
  ['014','Kamenolom',      3,'MAGIC', 0,[am('STONES',1)],      'RARE'],
  ['015','Výcvikový tábor',3,'MAGIC', 0,[am('ATTACK',1)],      'RARE'],
  ['016','Velký pramen',   5,'MAGIC', 0,[am('MAGIC',2)],       'EPIC'],

  // ── Útok – rozšíření ─────────────────────────────────────────────────────
  ['019','Zápalné šípy',   1,'ATTACK',1,[aw(5)],               'COMMON'],
  ['020','Beranidlo',      3,'ATTACK',1,[aw(12)],              'RARE'],
  ['021','Dělostřelectvo', 6,'ATTACK',0,[ap(15), aura('SHELLING',1,0,true)], 'RARE'],
  ['022','Přímý zásah',    3,'ATTACK',0,[ac(8)],               'RARE'],
  ['023','Dvojitý úder',   5,'ATTACK',0,[ac(7), ap(7)],        'EPIC'],
  ['024','Berserk',        4,'ATTACK',0,[cd(wB(5), ac(12))],   'RARE'],
  ['025','Protiútok',      3,'ATTACK',0,[cd(wB(10), ac(10))],  'RARE'],
  ['026','Odstřelovač',     3,'ATTACK',0,[ac(5), cd(rA('ATTACK',5), ac(5))], 'EPIC'],
  ['027','Válečné bubny',  2,'ATTACK',0,[ap(3), aura('DRUMS',2,2)], 'RARE'],

  // ── Stavba – rozšíření ───────────────────────────────────────────────────
  ['028','Záplata',        1,'STONES',1,[bc(3)],               'COMMON'],
  ['029','Opevnění',       2,'STONES',0,[bw(6),bc(3)],          'COMMON'],
  ['030','Kamenný val',    4,'STONES',0,[bw(13)],              'COMMON'],
  ['031','Renovace',       3,'STONES',0,[bc(7)],               'COMMON'],
  ['032','Citadela',       6,'STONES',0,[bc(13)],              'RARE'],
  ['033','Zemní val',      2,'STONES',0,[cd(wB(8), bw(11))],   'RARE'],
  ['034','Opravář',        3,'STONES',0,[cd(wA(15), bc(9))],   'RARE'],
  ['035','Základní kámen', 3,'STONES',0,[bw(6), bc(4)],        'COMMON',false,undefined,false,[ar('STONES',1)]],
  ['036','Hradní příkop',  3,'STONES',0,[bw(7), cd(cB(35), bw(5))], 'RARE'],

  // ── Zdroje – rozšíření ───────────────────────────────────────────────────
  ['037','Rychlá magie',   1,'MAGIC', 1,[ar('MAGIC',4)],       'RARE'],
  ['038','Vojenský rozkaz',3,'MAGIC', 1,[ar('ATTACK',6)],      'RARE'],
  ['039','Stavební boom',  3,'MAGIC', 1,[ar('STONES',6)],      'RARE'],
  ['040','Alchymie',       2,'MAGIC', 0,[cd(rA('MAGIC',4), ar('ATTACK',8))], 'RARE'],
  ['041','Magické trio',   3,'MAGIC', 1,[ar('MAGIC',2), ar('ATTACK',2), ar('STONES',2)], 'RARE'],

  // ── Doly – rozšíření ──────────────────────────────────────────────────────
  ['042','Velký kamenolom',5,'MAGIC', 0,[am('STONES',2)],      'EPIC'],
  ['043','Výcvikové centrum',5,'MAGIC',0,[am('ATTACK',2)],     'EPIC'],
  ['044','Trifekta dolů',  6,'MAGIC', 0,[am('MAGIC',1), am('ATTACK',1), am('STONES',1)], 'EPIC'],
  ['045','Očarované doly', 7,'MAGIC', 0,[am('MAGIC',3)],       'LEGENDARY'],

  // ── Útok – Arcomage / Mravenci inspirace ──────────────────────────────────
  ['046','Goblin',         1,'ATTACK',0,[ap(2), sr('MAGIC',1), ar('CHAOS',1)], 'RARE'],
  ['047','Ogr',            3,'ATTACK',0,[ap(9), ar('ATTACK',1)], 'COMMON'],
  ['048','Upír',           4,'ATTACK',1,[ap(6), ar('MAGIC',3)],        'RARE'],
  ['T48','Upír (zlatý)',   4,'ATTACK',1,[ap(6), ar('MAGIC',3)],        'RARE'],   // test: zlatá karta (úroveň 1)
  ['049','Jed',            3,'ATTACK',0,[ap(3), dr('MAGIC',3), ar('CHAOS',2)], 'RARE'],
  ['050','Podkopání hradeb',4,'ATTACK',0,[ap(8), dr('STONES',4)],       'RARE'],
  ['051','Drak',          11,'ATTACK',0,[ap(14), ac(8), ar('CHAOS',3)],'LEGENDARY'],
  ['052','Démon',         14,'ATTACK',0,[ac(18), ar('CHAOS',4)],       'LEGENDARY'],
  ['053','Plamenomet',     3,'ATTACK',0,[aw(10), ar('ATTACK',2)],      'COMMON'],
  ['054','Válečný pochod', 5,'ATTACK',0,[ap(13), ar('ATTACK',2)],      'RARE'],
  ['055','Poslední vzdor', 2,'ATTACK',0,[ap(3), ar('ATTACK',1), cd(wB(5), ac(8))], 'EPIC'],
  ['056','Nájezdník',      3,'ATTACK',0,[sr('ATTACK',3), ap(4)],       'RARE'],

  // ── Stavba – Arcomage / Mravenci inspirace ────────────────────────────────
  ['057','Bašta',          3,'STONES',0,[bw(3), bc(5)],         'COMMON'],
  ['058','Obranný val',    0,'STONES',1,[bw(4)],               'RARE'],
  ['059','Pevnostní hrad', 4,'STONES',0,[bw(4), bc(6), dr('ATTACK',1)], 'RARE'],
  ['060','Chrám',         10,'STONES',0,[bc(18), ar('STONES',2)], 'EPIC'],
  ['061','Tunely',         2,'STONES',0,[bc(4), aura('TUNNELS',1,0,true)], 'RARE'],
  ['062','Obranná aliance',5,'STONES',0,[bw(7), bc(5), ar('STONES',2)], 'RARE'],
  ['063','Věž strážní',    5,'STONES',0,[bw(11), am('STONES',1)],      'RARE'],
  ['064','Zásobník',       3,'STONES',0,[cd(cB(40), bc(10))],  'RARE'],

  // ── Sabotáž a krádež (platí MAGIC) ────────────────────────────────────────
  ['065','Zloděj',         2,'MAGIC', 0,[sr('ATTACK',4)],      'COMMON'],
  ['066','Kamenná daň',    2,'MAGIC', 0,[sr('STONES',4)],      'COMMON'],
  ['067','Sabotér',        2,'MAGIC', 0,[ddr(['MAGIC','ATTACK','STONES','CHAOS'].map(r => ({ resType:r, amount:4 })))], 'RARE'],
  ['068','Demoralizace',   2,'MAGIC', 0,[dr('ATTACK',4), dc(1)], 'RARE'],
  ['069','Dvojitý agent',  4,'MAGIC', 0,[sr('MAGIC',3), sr('ATTACK',3), ar('CHAOS',2)], 'EPIC'],
  ['070','Krize zásobování',4,'MAGIC',0,[dr('STONES',5), dr('ATTACK',5)], 'RARE'],
  ['071','Špión',          3,'MAGIC', 0,[sr('MAGIC',1), sr('ATTACK',1), sr('STONES',1), sr('CHAOS',1), ar('CHAOS',2)], 'EPIC'],

  // ── Zdroje + doly – Arcomage / Mravenci inspirace ──────────────────────────
  ['072','Zbrojnice',      4,'MAGIC', 0,[ar('ATTACK',2), am('ATTACK',1)], 'RARE'],
  ['073','Škola magie',    4,'MAGIC', 0,[ar('MAGIC',2), am('MAGIC',1)],   'RARE'],
  ['074','Tržiště',        4,'MAGIC', 1,[ar('MAGIC',3), ar('ATTACK',3), ar('STONES',3)], 'RARE'],
  ['075','Rozmach těžby',  6,'MAGIC', 0,[am('MAGIC',2), am('STONES',1)],  'EPIC'],
  ['076','Vojenská základna',6,'MAGIC',0,[am('ATTACK',2), am('STONES',1)],'EPIC'],
  ['077','Přeměna magie',  3,'MAGIC', 0,[cd(rA('MAGIC',8), ar('ATTACK',10))], 'RARE'],
  ['078','Upíří drak',    10,'ATTACK',0,[ac(10), sr('MAGIC',4), sr('ATTACK',4), ar('CHAOS',3)], 'LEGENDARY'],
  ['079','Obléhání',       5,'ATTACK',0,[ap(14), dr('MAGIC',3), ar('CHAOS',2)], 'EPIC'],
  ['080','Velkovýroba',   10,'MAGIC', 0,[am('MAGIC',2), am('ATTACK',2), am('STONES',2)], 'LEGENDARY'],

  // ── Stavba – nové posily (STONES buff) ─────────────────────────────────────
  ['129','Příprava',       1,'STONES',0,[bw(2),bc(2),{ type:'DiscountRandomCard', delta:2, cardType:'Stavba', count:1 }], 'RARE'],
  ['081','Rychlá hradba',  2,'STONES',1,[bw(7)],               'COMMON'],
  ['082','Masivní zeď',    6,'STONES',0,[bw(18)],              'RARE'],
  ['083','Nouzové opevnění',3,'STONES',0,[cd(wB(10), bw(14))], 'RARE'],
  ['084','Velká oprava',   4,'STONES',0,[bw(5), bc(7)],        'COMMON'],
  ['085','Královská obnova',7,'STONES',0,[bc(15)],             'RARE'],
  ['086','Zednická rota',  5,'STONES',0,[bw(8), bc(6)],        'RARE'],
  ['087','Pevnost',        6,'STONES',0,[bw(10), bc(8)],       'RARE'],
  ['088','Zesílené hradby',4,'STONES',0,[bw(10), cd(cA(30), bw(6))], 'RARE'],
  ['089','Architekt',      4,'STONES',0,[bw(5), am('STONES',1)],'RARE'],
  ['090','Rozšíření těžby', 7,'STONES',0,[am('STONES',2)],      'EPIC'],
  ['091','Barikády',       3,'STONES',0,[bw(9), dr('ATTACK',2)],'RARE'],
  ['092','Strategická výstavba',2,'STONES',0,[bw(5), dfkd()], 'EPIC'],
  ['093','Cihla na cihlu', 3,'STONES',1,[bc(5), gcp(3,'Stavba')],'EPIC'],
  ['094','Sklad materiálu',3,'STONES',1,[bw(6), ar('STONES',2)],'RARE'],
  ['095','Obchod s kamenem',2,'STONES',0,[ar('STONES',5)],     'COMMON'],
  ['096','Nedobytná pevnost',10,'STONES',0,[bw(18), bc(8)],    'LEGENDARY'],
  ['097','Obnova království',14,'STONES',0,[bc(25)],           'LEGENDARY'],

  // ── Chaos (platí CHAOS) ──────────────────────────────────────────────────
  ['C01','Chaotická jiskra',0,'CHAOS',1,[ar('CHAOS',2)],       'RARE'],
  ['C02','Entropie',        3,'MAGIC',0,[ar('CHAOS',5), dr('MAGIC',2)], 'RARE'],
  ['C03','Chaotický důl',   3,'MAGIC',0,[am('CHAOS',1)],       'LEGENDARY'],
  ['C04','Krádež chaosu',   1,'MAGIC',1,[sr('CHAOS',3)],       'RARE'],

  // Karty platící Chaosem – silné efekty
  ['C05','Chaotický výbuch',6,'CHAOS',0,[ac(14)],              'EPIC'],
  ['C06','Bouře chaosu',    6,'CHAOS',0,[ap(20)],              'EPIC'],
  ['C07','Chaotický štít',  4,'CHAOS',0,[bw(17)],              'RARE'],
  ['C08','Zázrak chaosu',   5,'CHAOS',0,[bc(15)],              'LEGENDARY'],
  ['C09','Chaotická krize', 7,'CHAOS',0,[aura('FREEZE',2,0,true)], 'LEGENDARY'],
  ['C10','Chaotický drak', 11,'CHAOS',0,[ap(15), ac(12)],      'LEGENDARY'],
  ['C11','Chaos a řád',     4,'CHAOS',0,[bc(8), bw(8)],        'RARE'],
  ['C12','Anarchie',        8,'CHAOS',0,[sr('MAGIC',5), sr('ATTACK',5), sr('STONES',5), sr('CHAOS',5)], 'LEGENDARY'],

  // ── Chaos – ničení dolů ───────────────────────────────────────────────────
  ['C13','Sabotáž',         5,'CHAOS',0,[dm('MAGIC',1),  aura('SABOTAGE',2,0,true)],                           'EPIC'],
  ['C14','Ničení kamenolomu',5,'CHAOS',0,[dm('STONES',1), aura('QUARRY_WRECK',2,0,true)],                          'EPIC'],
  ['C15','Zákeřnost',       5,'CHAOS',0,[dm('ATTACK',1), aura('TREACHERY',2,0,true)],                           'EPIC'],
  ['C16','Velká sabotáž',   7,'CHAOS',0,[dm('MAGIC',1), dm('STONES',1), aura('GREAT_SABOTAGE',2,0,true)], 'LEGENDARY'],

  // ── Chaos – krádež karet ──────────────────────────────────────────────────
  ['C17','Telekineze',      3,'CHAOS',0,[sc(1)],               'EPIC'],
  ['C18','Krádež osudu',    5,'CHAOS',0,[sc(2)],               'LEGENDARY'],
  ['C33','Krádež identity', 8,'CHAOS',0,[swh()],               'LEGENDARY'],
  ['C34','Shapeshifter',    0,'CHAOS',0,[ss()],                'EPIC'],
  ['C35','Chaotická přeměna',2,'CHAOS',0,[cvM('MAGIC','CHAOS')], 'EPIC'],
  ['C36','Skrytá bomba',    4,'CHAOS',0,[aod('C37',3)],          'EPIC'],
  ['C37','Bomba',           0,'CHAOS',0,[tod(ac(5))],             'COMMON', false, 0, true], // placeholder – vkládána pouze efektem C36
  ['C38','Explodovaná bomba',0,'CHAOS',0,[],                      'COMMON', false, 0, true], // placeholder po výbuchu, isPlaceholder:true
  ['C39','Velký zmatek',    7,'CHAOS',0,[rnh()],                  'LEGENDARY'],

  // ── Chaos – ničení karet ──────────────────────────────────────────────────
  ['C19','Spálená knihovna',4,'CHAOS',0,[bn(2)],               'EPIC'],
  ['C20','Prázdná mysl',    7,'CHAOS',0,[bn(3)],               'LEGENDARY'],

  // ── Chaos – přidání karet do balíčku ──────────────────────────────────────
  ['C21','Bezedný toulec',  1,'CHAOS',0,[ad('008',3)],         'RARE'],
  ['C22','Chaos manufaktura',2,'CHAOS',0,[ad('C05',2)],        'EPIC'],
  ['C23','Nepodařený experiment',1,'CHAOS',0,[ad('C34',3)],    'EPIC'],

  // ── Chaos – nové generátory ───────────────────────────────────────────────
  ['C24','Temný rituál',    2,'MAGIC', 1,[ar('CHAOS',5)],       'RARE'],
  ['C25','Nestabilní vír',  1,'MAGIC', 1,[ar('CHAOS',2), ar('MAGIC',2)], 'RARE'],
  ['C26','Krvavá oběť',     1,'MAGIC', 1,[ar('CHAOS',3)],       'RARE'],
  ['C27','Odraz magie',     2,'MAGIC', 0,[cd(rA('MAGIC',5), ar('CHAOS',7))], 'RARE'],
  ['C28','Chaotická trofej',1,'MAGIC', 1,[sr('ATTACK',2), ar('CHAOS',2)], 'RARE'],
  ['C29','Bouřlivá mysl',   5,'MAGIC', 0,[ar('CHAOS',3), am('CHAOS',1)], 'EPIC'],
  ['C30','Chrám chaosu',    7,'MAGIC', 0,[am('CHAOS',2)],       'LEGENDARY'],
  ['C31','Chaotický výměník',4,'MAGIC', 0,[ar('CHAOS',4), dr('MAGIC',2), dr('ATTACK',2), dr('STONES',2), dr('CHAOS',2)], 'EPIC'],
  ['C32','Vzájemná zkáza',  3,'CHAOS', 0,[ac(10), bc(-10)],     'EPIC'],

  // ── Lízni karet ───────────────────────────────────────────────────────────
  ['D01','Průzkumník',     2,'MAGIC', 1,[dc(1), dra()],        'RARE'],
  ['D02','Věštba',         3,'MAGIC', 0,[dc(2)],               'RARE'],
  ['D03','Kronika',        5,'MAGIC', 0,[dc(3)],               'EPIC'],
  ['D04','Bojová taktika', 2,'ATTACK',0,[ap(4), dc(1)],        'COMMON'],
  ['D05','Stavební plány', 2,'STONES',1,[bw(4), dc(1)],        'RARE'],
  ['D06','Elitní zvěd',    4,'ATTACK',0,[ap(8), dc(1)],        'COMMON'],
  ['D07','Tajná knihovna', 5,'MAGIC', 0,[dc(2), am('MAGIC',1)],'EPIC'],
  ['D08','Vize',           2,'MAGIC', 0,[dfkd(4,2)],            'RARE'],
  ['D09','Inspirace',      3,'MAGIC', 1,[dpc('Magie')],              'EPIC'],

  // ── Speciální útočné karty ────────────────────────────────────────────────
  ['098','Hod cihlou',     3,'ATTACK',0,[bw(-4), ap(11)],      'RARE'],
  ['099','Temný přenos',   8,'MAGIC', 0,[sca(10)],             'EPIC'],
  ['100','Krvavý úder',    6,'ATTACK',0,[ap(7), sca(4)],       'EPIC'],
  ['104','Válečný trénink',4,'ATTACK',0,[ap(5), am('ATTACK',1)],'RARE'],
  ['107','Prokletí',       4,'MAGIC', 0,[ap(3), ar('CHAOS',2), aura('HEX',2,2,true)], 'EPIC'],
  ['108','Likvidace',      3,'CHAOS', 0,[dbo()],               'EPIC'],
  ['109','Rekrut',         3,'ATTACK',1,[dct('Útok',4,2)],     'RARE'],
  ['110','Vzpomínka',      2,'MAGIC', 0,[dfd()],               'EPIC'],
  ['111','Intuice',        2,'MAGIC', 0,[dfk()],               'EPIC'],
  ['112','Stavitel',       3,'STONES',1,[dct('Stavba',4,2)],   'RARE'],

  ['113','Goblin šaman',    3,'MAGIC', 1,[dct('Magie',4,2)],   'RARE'],
  ['114','Chaotický mudrc', 3,'CHAOS', 1,[dct('Chaos',4,2)],   'RARE'],
  ['115','Studna vědomostí',2,'MAGIC', 1,[dbb(2)],             'EPIC'],
  ['116','Chaotická replikace',2,'CHAOS',1,[cnp(2)],           'EPIC'],
  ['117','Průzkum dolů',      2,'MAGIC',1,[dmine()],           'EPIC'],
  ['118','Magický žolík',    4,'MAGIC',1,[sj()],              'LEGENDARY'],
  ['119','Válečný pokřik',  4,'ATTACK',1,[ap(7),grc('ATTACK')],'EPIC'],
  ['120','Hromadná sleva',  2,'MAGIC', 0,[mhc(-1)],           'EPIC'],
  ['121','Kletba cen',      2,'CHAOS', 0,[aura('PRICE',1,1,true)], 'EPIC'],
  ['122','Stavební posila', 4,'STONES',1,[bc(7),grc('STONES')],'EPIC'],
  ['123','Momentum',        3,'ATTACK',0,[mma(2,4)],           'EPIC'],
  ['C40','Zákeřný špeh',   4,'CHAOS', 0,[psh()],              'EPIC'],
  ['C41','Zrcadlo',        3,'MAGIC', 1,[{ type:'Mirror' }], 'EPIC'],
  ['C42','Klon',           2,'MAGIC', 1,[{ type:'Clone'  }], 'LEGENDARY'],

  // ── Nové karty (2026) ─────────────────────────────────────────────────────
  ['124','Alchymistova volba', 2,'MAGIC', 1,[dcr([{resType:'MAGIC',amount:4},{resType:'ATTACK',amount:4},{resType:'STONES',amount:4},{resType:'CHAOS',amount:4}])], 'RARE'],
  ['125','Válečný zápal',      2,'ATTACK',0,[ap(5), aura('ZEAL',2,2)], 'RARE'],
  ['126','Magický proud',      2,'MAGIC', 0,[ar('CHAOS',3), aura('FLOW',2,2)], 'EPIC'],
  ['127','Pyroblast',          6,'MAGIC', 0,[ac(10),dr('MAGIC',2)],         'EPIC'],
  ['128','Archmág',            9,'MAGIC', 1,[dc(3),mhc(-2)],         'LEGENDARY'],

  // ── Temný mág – ikonická legenda ──────────────────────────────────────────
  ['L01','Temný mág',         13,'CHAOS', 0,[sr('MAGIC',3),sr('ATTACK',3),sr('STONES',3),ac(18),sca(5)], 'LEGENDARY'],

  // ── Nájezd ────────────────────────────────────────────────────────────────
  ['C43','Nájezd',             1,'ATTACK',1,[ap(2),{ type:'NextCardIsCombo' }], 'EPIC'],
  ['130','Rabování',           0,'ATTACK',1,[ar('ATTACK',2), ar('STONES',-2)],  'RARE'],

  // ── Daň z chaosu ──────────────────────────────────────────────────────────
  // Odměna za chaosovou převahu: základ je slabý úder, ale kdo má víc chaosu
  // než soupeř, urve si navíc kus hradu (poškození + léčení v jednom).
  ['C44','Daň z chaosu',      4,'CHAOS', 0,[ac(7), cd(rMO('CHAOS'), sca(4))], 'EPIC'],

  // ── Chaotická šipka ───────────────────────────────────────────────────────
  // Nejlevnější chaosový útok ve hře a jediná chaosová COMMON karta. Krádež
  // hradu = poškození i léčení, takže rozdíl ve skóre je 6 za jeden chaos –
  // vysoká efektivita na surovinu, ale malý dopad na slot (viz wiki/log.md).
  ['C45','Chaotická šipka',   1,'CHAOS', 1,[sca(3)], 'RARE'],

  // ── Invaze ────────────────────────────────────────────────────────────────
  ['131','Invaze',             7,'ATTACK',0,[ap(9), dm('STONES',1)], 'EPIC'],

  // ── X-kost karty ──────────────────────────────────────────────────────────
  ['101','Náhlá smrt',      0,'ATTACK',0,[xac(2)],             'LEGENDARY', true],
  ['102','Kamenný příval',  0,'STONES',0,[xbc(2)],             'LEGENDARY', true],
  ['103','Magické rozdělení',0,'MAGIC',0,[xdr('ATTACK','STONES',2)], 'LEGENDARY', true],

  // ── Mechanika "Zahození" (testovací karty) ──────────────────────────────────
  // discardEffects (11. pozice) = alternativní efekt spuštěný MÍSTO effects,
  // pokud hráč kartu zahodí místo zahraje. Viz wiki/mechanics/discard.md.
  ['132','Zoufalý žold',    2,'ATTACK',0,[ap(6)],              'RARE', false, undefined, false, [ar('ATTACK',3)]],

  // ── Mechanika "Zahození" (ostré karty) ───────────────────────────────────────
  ['133','Zamořené krysy',  3,'CHAOS', 0,[aod('134',3)],       'EPIC',   false, undefined, false, []],
  ['134','Zamořená Krysa',  3,'CHAOS', 0,[],                   'COMMON', false, 0,         true, [bc(-4),bw(-4)]], // placeholder – vkládána pouze efektem 133; bez play efektu, jen ukončí tah
  ['135','Osudová mince',   1,'CHAOS', 0,[sr('CHAOS',3)],      'EPIC',   false, undefined, false, [ar('CHAOS',2)]],
  ['136','Poslední výpad',  3,'ATTACK',0,[ap(10)],             'RARE',   false, undefined, false, [bw(-4)]],
  ['137','Zapomenutá poznámka',1,'MAGIC',0,[ar('MAGIC',2)],    'RARE', false, undefined, false, [dc(1)]],
  ['138','Podkopané valy',  3,'STONES',0,[bw(7),dr('STONES',3)],'RARE',  false, undefined, false, [bw(-5)]],
  ['139','Pohlcení hradeb', 8,'STONES',0,[cwtc()],             'LEGENDARY', false, undefined, false, [bc(-8)]],

  // ── Rituál kolosu: 3 kroky, každý zamíchá další do vlastního balíčku ─────────
  // 141 a 142 jsou placeholdery (nesbíratelné) – vkládá je jen předchozí krok.
  ['140','Prastarý kolos',  20,'STONES',0,[bw(15), bc(10), ad('141',1)], 'LEGENDARY'],
  ['141','Probuzení kolosu',20,'MAGIC', 0,[am('MAGIC'), am('ATTACK'), am('STONES'), ad('142',1)], 'LEGENDARY', false, 0, true],
  ['142','Úder kolosu',     20,'ATTACK',0,[ap(70)],              'LEGENDARY', false, 0, true],
  // Velké zemětřesení: zboří hradby OBĚMA stranám (40 = strop hradeb), pak útok 10 dopadne na hrad.
  ['143','Velké zemětřesení', 8,'ATTACK',0,[aw(40), bw(-40), ap(10)], 'LEGENDARY'],
  // 0.10.3
  ['144','Průlom', 3,'ATTACK',0,[ap(7), brk(1)], 'EPIC'],
  ['145','Žoldnéřská skupina', 7,'ATTACK',0,[ap(17)], 'RARE', false, undefined, false, [ar('ATTACK',3)]],
  ['146','Lámač bran', 6,'ATTACK',0,[aw(18), ap(6)], 'RARE'],
  ['147','Meteor', 7,'MAGIC',0,[aw(14), ac(8)], 'EPIC'],
  ['148','Obléhací věž', 8,'STONES',0,[bw(12), ap(10)], 'EPIC'],
  ['149','Katedrála', 9,'STONES',0,[bc(15), dc(2)], 'EPIC'],
  ['150','Tajná zásoba', 2,'STONES',0,[bw(6)], 'RARE', false, undefined, false, [dc(1)]],
  ['C46','Entropická vlna', 6,'CHAOS',0,[ac(7), dr('MAGIC',3), dr('ATTACK',3), dr('STONES',3), dr('CHAOS',3)], 'RARE'],
  ['C47','Temná trhlina', 9,'CHAOS',0,[ap(16), sca(6)], 'EPIC'],
  ['C48','Krvavý pakt',    1,'CHAOS',1,[bc(-4), ar('CHAOS',4), dc(1)], 'EPIC'],
  ['151','Živá hradba',    7,'STONES',0,[ws()], 'LEGENDARY', false, undefined, false, [bw(-8)]],
  ['152','Nekromant',     10,'MAGIC', 0,[apd(1)], 'EPIC'],
  ['153','Kámen mudrců',   2,'MAGIC', 1,[dcv()], 'LEGENDARY'],
  ['154','Hydra',          6,'ATTACK',0,[ap(15)], 'EPIC',   false, undefined, false, [ad('155',3)]],
  ['155','Hlava hydry',    2,'ATTACK',1,[ap(8)], 'COMMON', false, 0,         true,  []], // placeholder – vkládána jen zahozením Hydry
  ['156','Neprůrazná magie',5,'MAGIC',0,[wrd(1)], 'EPIC'],
  ['157','Cech stavitelů', 4,'STONES',0,[aura('MASONS',3,7)], 'RARE'],
  ['158','Polní tábor',    4,'ATTACK',0,[ap(5), aura('CAMP',2,5)], 'RARE'],
  ['C49','Krvavý měsíc',   4,'CHAOS', 0,[ap(8), aura('BLOOD_MOON',2,3)], 'EPIC'],
  ['159','Očista',         2,'MAGIC', 0,[ccl()], 'RARE', false, undefined, false, [ar('MAGIC',2)]],
  ['C50','Mor',            4,'CHAOS', 0,[ac(5), aura('PLAGUE',3,3,true)], 'RARE'],
  ['160','Strážní oheň',   3,'STONES',0,[bc(4), aura('BONFIRE',2,3)], 'COMMON'],
  ['161','Kovárna',        3,'ATTACK',0,[aura('FORGE',3,3)], 'COMMON'],
  ['162','Hvězdná observatoř',4,'MAGIC',0,[aura('OBSERVATORY',3,1)], 'RARE'],
  ['C51','Propadlina',     4,'CHAOS', 0,[ac(6), aura('SINKHOLE',3,6,true)], 'RARE'],
  ['163','Ochromení',      3,'MAGIC', 0,[aura('CRIPPLE',2,3,true)], 'RARE'],
  ['164','Válečná rada',   3,'ATTACK',1,[dce([ap(6)], [bw(8)], [ar('ATTACK',5)])], 'RARE'],
  ['165','Kronikář věků',  3,'MAGIC', 0,[ddc(2)], 'EPIC'],
  // 0.10.9 – archetypy Nekromant (kostlivci) a Aury
  ['166','Kostlivec',      1,'ATTACK',1,[ap(4)], 'COMMON'], // běžná karta (3 kopie); vkládají ji i Vyvolání nemrtvých, Nemrtvá legie, Kostěný drak, Lich
  ['167','Vyvolání nemrtvých',3,'MAGIC',0,[ach('166',3)], 'EPIC', false, undefined, false, [ad('166',2)]],
  ['168','Nemrtvá legie',  5,'MAGIC', 0,[aura('LEGION',3,5)], 'EPIC'],
  ['169','Kostěný drak',   8,'ATTACK',0,[apd(1,2,10)], 'EPIC'],
  ['170','Kniha zaklínadel',3,'MAGIC',1,[dct('AURA',4,2)], 'RARE'],
  ['171','Svatyně',        3,'MAGIC', 0,[aura('SHRINE',3,3)], 'COMMON'],
  ['172','Kamenická huť',  3,'STONES',0,[aura('QUARRY',3,3)], 'COMMON'],
  ['173','Věčný plamen',   2,'MAGIC', 1,[exa(2)], 'EPIC',   false, undefined, false, [rau()]],
  ['174','Oltář světla',   6,'STONES',0,[bc(6), aura('ALTAR',3,3)], 'EPIC'],
  ['176','Pijavice',       5,'MAGIC', 0,[aura('LEECH',3,3,true)], 'EPIC'],
  ['177','Prokletý idol',  2,'CHAOS', 0,[ap(3), rcu()], 'EPIC'],
  // 0.10.11 – karty do slabých cen (Kámen 1, Útok 2, Chaos 2, Útok 5, Kámen 5)
  ['178','Stavbyvedoucí',  1,'STONES',0,[bc(3), aura('FOREMAN',3,1)], 'RARE'],
  ['179','Krvácení',       4,'ATTACK',0,[ap(4), aura('BLEED',3,3,true)], 'RARE'],
  ['180','Krysí doupě',    2,'CHAOS', 0,[ac(4), aod('134',1)], 'RARE'],
  ['181','Kostlivý vojevůdce',5,'ATTACK',0,[ap(11), ach('166',2)], 'EPIC'],
  ['182','Hradní kaple',   5,'STONES',0,[bc(9), ccl()], 'RARE'],
  ['183','Strážní věže',   5,'STONES',0,[bw(13), aura('WATCH',2,3,true)], 'RARE'],
  // Sinister – hlavní záporák hráčovy staré hry „Sinister – Chaos a tma“ (Minecraft RPG server)
  ['184','Sinister',       6,'CHAOS', 0,[ap(8), rcu(), rcu(), rcu()], 'LEGENDARY'],
  // Archetyp kleteb: trvalé aury (∞) posilující kletby, které hráč sešle (castCurse v engine.js)
  ['185','Temný kodex',    5,'CHAOS', 0,[aura('CODEX',1,1), rcc(2,true)], 'LEGENDARY'],
  ['186','Prokletá koruna',7,'CHAOS', 0,[aura('CROWN',1,2), rcu(), rcc(3,false)], 'LEGENDARY'],
  ['187','Válečný kněz',   5,'ATTACK',0,[ap(9), rau()], 'EPIC'],   // archetyp aur: útok + náhodná aura (hratelný i sám v Super náhodném)
  // Podpora aur a kleteb (2026-12-22)
  ['188','Lovec duší',     5,'ATTACK',0,[ap(10), dca(true)], 'EPIC'],
  ['189','Praporečník',    3,'ATTACK',0,[ap(8), dac()], 'RARE',  false, undefined, false, [rac(1,true)]],
  ['190','Runový kameník', 4,'STONES',0,[bw(5), dca(false)], 'EPIC'],
  ['191','Prokletá brána', 4,'STONES',0,[bw(8), aura('CURSED_GATE',2,1)], 'EPIC'],
  ['192','Kniha kleteb',   3,'MAGIC', 1,[dct('CURSE',4,2)], 'RARE'],
  ['193','Probuzení run',  4,'MAGIC', 0,[dca(false)], 'EPIC',   false, undefined, false, [rac(2,false)]],
  ['194','Bořitel svatyní',3,'ATTACK',1,[ap(7), dra()], 'RARE'],
  ['195','Zloděj run',     4,'MAGIC', 0,[dsa(3)], 'EPIC'],
  // Běžné kletby (2026-12-23)
  ['196','Otrávený šíp',   2,'ATTACK',0,[ap(3), aura('POISON',2,2,true)], 'COMMON'],
  ['197','Rozbahněná cesta',3,'STONES',0,[bw(6), aura('MUD',2,2,true)], 'COMMON'],
  // Pavouci (2026-12-23)
  ['198','Obří pavouk',    4,'ATTACK',0,[ap(9), cd(oCu(), ap(7))], 'EPIC', false, undefined, false, [rcc(1,false)]],
  ['199','Pavoučí síť',    2,'ATTACK',0,[ap(4), aura('WEB',2,1,true)], 'EPIC'],
  ['200','Poslední svého rodu', 8,'STONES',0,[cd(uDk(), rcw())], 'LEGENDARY'],
  ['201','Krysař',         5,'CHAOS', 0,[aod('134',4), ad('202',1)], 'LEGENDARY'],
  ['202','Výbuch krys',    2,'CHAOS', 0,[exc('134',4,4)],       'LEGENDARY', false, 0, true], // zamíchá jen Krysař
  ['175','Lich',           7,'MAGIC', 0,[ap(8), ad('166',3), aura('LICH',1,4)], 'LEGENDARY'],
  // Karty jen pro bosse kampaně (isPlaceholder: nejsou ve sbírce, náhodných balíčcích ani nabídkách; v souboji je hráč může ukrást či zkopírovat)
  ['B01','Ohnivý kruh',4,'STONES',0,[bw(9), aura('CAMP',2,3)], 'EPIC', false, 0, true],
  ['B02','Shinta a Zage',5,'ATTACK',0,[ap(6), ap(6), aura('POISON',2,2,true)], 'EPIC', false, 0, true],
  ['B03','Dimenze stínů',5,'MAGIC',0,[aura('CRIPPLE',2,4,true), ach('166',2)], 'EPIC', false, 0, true],
  ['B04','Živým vstup zakázán',3,'CHAOS',0,[bn(1), aura('WEB',1,1,true)], 'EPIC', false, 0, true],
  ['B05','Nikam neutečeš',6,'ATTACK',0,[ap(15), aura('WEB',1,1,true)], 'EPIC', false, 0, true],
  ['B06','Krevní pečeť',7,'MAGIC',0,[sca(4), aura('LEECH',3,3,true)], 'LEGENDARY', false, 0, true],
  ['B07','Sinisterova pomoc',5,'STONES',0,[bc(9), aura('BONFIRE',2,3)], 'LEGENDARY', false, 0, true],
  ['B08','Morová cela',6,'CHAOS',0,[ac(6), aura('PLAGUE',3,3,true), aod('134',2)], 'EPIC', false, 0, true],
  ['B09','Budeme si hrát',4,'CHAOS',0,[aod('C37',2), ach('166',2)], 'EPIC', false, 0, true],
  ['B10','Pomsti mě, bratře',5,'ATTACK',0,[ap(9), cd(cB(25), ac(9))], 'EPIC', false, 0, true],
  ['B11','Černá ruka',6,'ATTACK',0,[ac(8), aura('PLAGUE',3,3,true)], 'EPIC', false, 0, true],
  ['B12','Povstaňte, bratři',5,'MAGIC',0,[ach('B17',1), ach('B18',1), rcu()], 'LEGENDARY', false, 0, true],
  ['B13','Čtyři akolyté',7,'CHAOS',0,[bc(5), ac(5), aura('CRIPPLE',2,3,true), rcu()], 'EPIC', false, 0, true],
  ['B14','Vysátá duše',5,'CHAOS',0,[sc(1), sca(4)], 'EPIC', false, 0, true],
  ['B15','Ash\'tor in\'ferno',7,'CHAOS',0,[ac(11), sr('MAGIC',2), sr('ATTACK',2), sr('STONES',2), sr('CHAOS',2)], 'LEGENDARY', false, 0, true],
  ['B16','Absolutní moc',5,'CHAOS',0,[bc(-6), am('MAGIC'), am('ATTACK'), am('STONES'), aura('BLOOD_MOON',2,3)], 'LEGENDARY', false, 0, true],
  ['B17','Duch Deathhanda',2,'ATTACK',1,[sca(4)], 'EPIC', false, 0, true],
  ['B20','Z jiné dimenze',7,'CHAOS',0,[ap(11), sc(1)], 'EPIC', false, 0, true],
  ['B19','Naštvaný Astaroth',6,'ATTACK',0,[ap(9), cd(cB(25), bc(12)), aura('CRIPPLE',2,3,true)], 'EPIC', false, 0, true],
  ['B18','Duch Blackhanda',2,'ATTACK',1,[ac(6)], 'EPIC', false, 0, true],
];

// ── Sestavení mapy ────────────────────────────────────────────────────────────
// discardEffects (11. pozice, volitelné): mechanika "Zahození" – efekty spuštěné
// MÍSTO [effects], pokud hráč kartu zahodí (swipe-to-discard) místo zahrání.
const ALL_CARDS = RAW.map(([id, name, cost, costType, isCombo, effects, rarity, isXCost, maxCopiesOverride, isPlaceholder, discardEffects]) => ({
  id, name, cost, costType, isCombo: !!isCombo, effects,
  rarity: rarity || 'COMMON',
  maxCopies: maxCopiesOverride !== undefined ? maxCopiesOverride : (MAX_COPIES[rarity || 'COMMON'] || 4),
  isXCost: !!isXCost,
  isPlaceholder: !!isPlaceholder,
  discardEffects: discardEffects || [],
  baseId: id    // pro instance je baseId = id šablony
}));

const CARD_MAP = new Map(ALL_CARDS.map(c => [c.id, c]));

/**
 * Karta, kterou rozhodnutí nad hromádkou (balíček, odhozené, ruka) nenabízí:
 * past (Bomba) nebo mrtvá karta bez efektu zahrání (Krysa, Explodovaná bomba).
 * Nesbíratelné kroky řetězu (Probuzení/Úder kolosu) jsou skutečné karty – nabízejí se.
 * Nabídky z celé databáze (Rekrut, Průzkum dolů…) dál vylučují každý isPlaceholder.
 * Zrcadlo Card.isPileJunk v Kotlinu.
 */
function isPileJunk(c) {
  return !!c.isPlaceholder &&
    (c.effects.length === 0 || c.effects.some(fx => fx.type === 'TrapOnDraw'));
}

/** Pomocné: resType prvního AddMine efektu karty, nebo null */
function mineResType(card) {
  const fx = card.effects.find(f => f.type === 'AddMine');
  return fx ? fx.resType : null;
}

/** Pomocné: je karta generátorem Chaosu? */
function isChaosGen(card) {
  return card.effects.some(f =>
    (f.type === 'AddResource' && f.resType === 'CHAOS') ||
    (f.type === 'AddMine'     && f.resType === 'CHAOS')
  );
}

/**
 * Sdílené jádro generátoru balíčků.
 * Opravy oproti staré verzi:
 *  • uniqueLimit odstraněn → celý pool se prochází, žádná karta není předem vyřazena
 *  • váha cost-0 zvýšena 0.45 → 0.80 (bezplatné karty jsou herně silné)
 *  • rarityCaps: strop celkového počtu karet dané vzácnosti v balíčku
 *    (zabraňuje 8+ různým Legendary kartám v jednom balíčku)
 */
/** Karty zakázané v supernáhodném módu (moc silné ve sdíleném balíčku). Klient: SUPER_RANDOM_BANNED v DeckGenerator.kt. */
const SUPER_RANDOM_BANNED = new Set(['152']);

function buildDeckCore(quota, totalTarget, rarityCaps, banned = new Set()) {
  const cards  = ALL_CARDS.filter(c => !c.id.startsWith('T') && !c.isPlaceholder && !banned.has(c.id));
  const counts = {};

  const total      = () => Object.values(counts).reduce((s, n) => s + n, 0);
  const countByCT  = ct => cards.filter(c => c.costType === ct)
                               .reduce((s, c) => s + (counts[c.id] || 0), 0);
  const rarityTotal = r => cards.filter(c => c.rarity === r)
                               .reduce((s, c) => s + (counts[c.id] || 0), 0);
  const chaosCount = ()  => cards.filter(isChaosGen)
                               .reduce((s, c) => s + (counts[c.id] || 0), 0);

  function tryAdd(card) {
    if (total() >= totalTarget) return false;
    const cur = counts[card.id] || 0;
    if (cur >= card.maxCopies) return false;
    const cap = rarityCaps[card.rarity];
    if (cap !== undefined && rarityTotal(card.rarity) >= cap) return false;
    counts[card.id] = cur + 1;
    return true;
  }

  function weight(card) {
    if (card.cost <= 1)  return card.cost === 0 ? 0.80 : 0.85;  // dříve 0.45
    if (card.cost <= 4)  return 1.00;
    return 0.55;
  }

  function weightedShuffle(pool) {
    return pool
      .map(c => ({ c, w: Math.random() * weight(c) }))
      .sort((a, b) => b.w - a.w)
      .map(x => x.c);
  }

  // Krok 1: povinný 1 důl pro každý hlavní zdroj
  for (const res of ['MAGIC', 'ATTACK', 'STONES']) {
    const cands = weightedShuffle(cards.filter(c => mineResType(c) === res));
    for (const c of cands) {
      if (countByCT(c.costType) >= (quota[c.costType] || 0)) continue;
      if (tryAdd(c)) break;
    }
  }

  // Krok 2: alespoň 3 chaos generátory
  const cgCands = weightedShuffle(cards.filter(isChaosGen));
  for (const c of cgCands) {
    if (chaosCount() >= 3) break;
    if (countByCT(c.costType) >= (quota[c.costType] || 0)) continue;
    tryAdd(c);
  }

  // Krok 3: doplnit každý bucket na kvótu
  // Prochází celý pool opakovaně (max 4 průchody = COMMON.maxCopies).
  // tryAdd() zastaví přidávání jakmile karta dosáhne maxCopies nebo rarity-cap.
  for (const [ct, target] of Object.entries(quota)) {
    const pool = weightedShuffle(cards.filter(c => c.costType === ct));
    if (!pool.length) continue;
    for (let pass = 0; pass < 4; pass++) {
      if (countByCT(ct) >= target || total() >= totalTarget) break;
      for (const c of pool) {
        if (countByCT(ct) >= target || total() >= totalTarget) break;
        tryAdd(c);
      }
    }
  }

  // Krok 4: filler do cíle
  if (total() < totalTarget) {
    const filler = weightedShuffle(cards);
    for (let pass = 0; pass < 4; pass++) {
      if (total() >= totalTarget) break;
      for (const c of filler) {
        if (total() >= totalTarget) break;
        tryAdd(c);
      }
    }
  }

  // Rozložit counts → instance pole
  const deck = [];
  for (const [id, n] of Object.entries(counts)) {
    const tmpl = CARD_MAP.get(id);
    if (tmpl) for (let i = 0; i < n; i++) deck.push(makeInstance(tmpl));
  }
  return shuffle(deck);
}

/**
 * Vyvážený náhodný balíček – 30 karet (9/9/9/3).
 * Rarity stropy: LEGENDARY ≤ 2, EPIC ≤ 6, RARE ≤ 12.
 */
function balancedDeck() {
  return buildDeckCore(
    { CHAOS: 3, MAGIC: 9, ATTACK: 9, STONES: 9 },
    30,
    { LEGENDARY: 2, EPIC: 6, RARE: 12 }
  );
}

/**
 * Super náhodný balíček – 50 karet (15/15/15/5).
 * Rarity stropy: LEGENDARY ≤ 4, EPIC ≤ 10, RARE ≤ 20.
 */
function superBalancedDeck() {
  return buildDeckCore(
    { CHAOS: 5, MAGIC: 15, ATTACK: 15, STONES: 15 },
    50,
    { LEGENDARY: 4, EPIC: 10, RARE: 20 },
    SUPER_RANDOM_BANNED
  );
}

/** Původní čistě náhodný balíček (zachován pro zpětnou kompatibilitu) */
function randomDeck() {
  const all  = ALL_CARDS.filter(c => !c.isPlaceholder);   // bez vkládaných karet a karet bossů kampaně
  const pool = [...all, ...all];
  for (let i = pool.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [pool[i], pool[j]] = [pool[j], pool[i]];
  }
  return pool.slice(0, 30).map(c => makeInstance(c));
}

/**
 * Ověří balíček od klienta. Vrací null, když je v pořádku, jinak důvod (česky, pro hráče).
 * Kontroluje 30 karet, známá ID, jen karty, které jdou dát do balíčku, a maxCopies.
 */
function validateDeckIds(baseIds) {
  if (!Array.isArray(baseIds) || baseIds.length !== 30) return 'Balíček musí mít přesně 30 karet.';
  const counts = {};
  for (const id of baseIds) {
    const tmpl = CARD_MAP.get(id);
    if (!tmpl) return 'Balíček obsahuje kartu, kterou server nezná. Aktualizuj aplikaci.';
    // Jen karty, které jdou dát do balíčku v klientu (DeckBuilderScreen): žádné zástupné /
    // nesbíratelné (fáze rituálu 141/142, Krysa, Explodovaná bomba…) ani pasti (TrapOnDraw).
    if (tmpl.isPlaceholder || tmpl.effects.some(fx => fx.type === 'TrapOnDraw'))
      return `Karta ${tmpl.name} nejde dát do balíčku.`;
    counts[id] = (counts[id] || 0) + 1;
    if (counts[id] > tmpl.maxCopies) return `Karta ${tmpl.name} je v balíčku víckrát, než je dovoleno (max. ${tmpl.maxCopies}).`;
  }
  return null;
}

/** Sestaví balíček z ID. Neplatný (neměl by projít QUEUE_JOIN) → náhodný jako pojistka. */
function buildDeckFromIds(baseIds) {
  const problem = validateDeckIds(baseIds);
  if (problem) {
    console.warn(`[buildDeckFromIds] FAIL: ${problem} → fallback na náhodný`);
    return randomDeck();
  }
  const cards = baseIds.map(id => makeInstance(CARD_MAP.get(id)));
  shuffle(cards);
  console.log(`[buildDeckFromIds] OK: sestaven balíček ${cards.length} karet`);
  return cards;
}

let _instanceCounter = 0;
function makeInstance(tmpl) {
  return { ...tmpl, id: `${tmpl.id}_${++_instanceCounter}`, baseId: tmpl.id };
}

function shuffle(arr) {
  for (let i = arr.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [arr[i], arr[j]] = [arr[j], arr[i]];
  }
  return arr;
}

module.exports = { ALL_CARDS, CARD_MAP, isPileJunk, randomDeck, balancedDeck, superBalancedDeck, buildDeckFromIds, validateDeckIds, makeInstance, shuffle, MAX_COPIES };
