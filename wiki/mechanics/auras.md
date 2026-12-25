# Trvající efekty (aury)

Efekty, které platí přes několik tahů. Karty: **Neprůrazná magie** (`"156"`, `Ward`), **Cech stavitelů** (`"157"`), **Polní tábor** (`"158"`), **Krvavý měsíc** (`"C49"`), **Mor** (`"C50"`) – poslední čtyři přes obecný efekt `AddAura(kind, turns, amount, onOpponent)`.

| Aura | Karta | Na kom | Co dělá | kola |
|---|---|---|---|---|
| `WARD` | Neprůrazná magie | na sobě | hrad ani hradby nemůžou klesnout | 1 |
| `MASONS` | Cech stavitelů (4 kámen, R) | na sobě | na začátku tahu hradby +7 | 3 |
| `CAMP` | Polní tábor (4 útok, R; hned zaútočí za 5) | na sobě | na začátku tahu zaútočí za 5 | 2 |
| `BLOOD_MOON` | Krvavý měsíc (4 chaos, E; hned zaútočí za 8) | na sobě | na začátku tahu: **všechno poškození** v tomto tahu +N (`attackBonusTurn`; AttackPlayer, AttackCastle, AttackWall, XScaled útoky, Momentum, WallStrike, AttackPerDiscard, tik Polního tábora a Legie) | 2 |
| `PLAGUE` | Mor (4 chaos, R; hned hrad −5) | na soupeři | na začátku jeho tahu hrad −3 | 3 |
| `BONFIRE` | Strážní oheň (`"160"`, 3 kámen, C; hned hrad +4) | na sobě | na začátku tahu hrad +3 | 2 |
| `FORGE` | Kovárna (`"161"`, 2 útok, C) | na sobě | na začátku tahu útok (surovina) +3 | 3 |
| `OBSERVATORY` | Hvězdná observatoř (`"162"`, 3 magie, R) | na sobě | na začátku tahu lízne 1 kartu navíc (`auraExtraDraw` – líz provede volající: GameViewModel u běžného lízu na začátku tahu, server `extraDraw` v `_advanceTurn`) | 3 |
| `SINKHOLE` | Propadlina (`"C51"`, 4 chaos, R; hned hrad −6) | na soupeři | na začátku jeho tahu hradby −6 (ne pod 0) | 3 |
| `CRIPPLE` | Ochromení (`"163"`, 3 magie, R) | **kletba** na soupeři | na začátku jeho tahu: všechno jeho poškození v tomto tahu −N (`damageMalusTurn`, nikdy pod 0) | 2 |
| `LEGION` | Nemrtvá legie (`"168"`, 5 magie, E) | na sobě | na začátku tahu zaútočí za N (5) a zamíchá do balíčku 1 Kostlivce (`"166"`, `SKELETON_ID`, `LEGION_SKELETONS`) | 3 |
| `SHRINE` | Svatyně (`"171"`, 3 magie, C) | na sobě | na začátku tahu magie +N | 3 |
| `QUARRY` | Kamenická huť (`"172"`, 3 kámen, C) | na sobě | na začátku tahu kámen +N | 3 |
| `ALTAR` | Oltář světla (`"174"`, 6 kámen, E; hned hrad +6) | na sobě | na začátku tahu hrad +N, hradby +N (N = 3) | 3 |
| `LICH` | Lich (`"175"`, 7 magie, L; hned útok 8 a 3 Kostlivci do balíčku) | na sobě | **trvalá** (`PERMANENT_AURAS`): neubývá, `ExtendAuras` ji neprodlužuje; dokud trvá, Kostlivci (`"166"`) útočí o N víc (`PlayerState.attackBoostFor`, server `playEffects`) | ∞ (turns 1) |
| `LEECH` | Pijavice (`"176"`, 5 magie, R, N = 3) | **kletba** na soupeři | na začátku tahu oběti: hrad −N, ten, kdo kletbu seslal, hrad +N (Neprůrazná magie chrání) | 3 |
| `PRICE` | Kletba cen (`"121"`, 2 chaos, R) | **kletba** na soupeři | na začátku tahu oběti: karty v ruce `costModifier` +N | 1 |
| `HEX` | Prokletí (`"107"`, 3 magie, E; hned útok 3, chaos +2) | **kletba** na soupeři | na začátku tahu oběti: útok −N, kámen −N | 2 |
| `FOREMAN` | Stavbyvedoucí (`"178"`, 1 kámen, C; hned hrad +3) | na sobě | na začátku tahu zlevní N (1) náhodnou kartu STAVBA v ruce o 1 (`DiscountRandomCard`, sleva zůstává i po konci aury; bez stavby v ruce tik propadne) | 3 |
| `DRUMS` | Válečné bubny (`"027"`, 2 útoku, R; hned zaútočí za 3) | na sobě | dokud trvá, za každou zahranou kartu ÚTOK útok +N (2); netiká, jen odpočítává kola | 2 |
| `ZEAL` | Válečný zápal (`"125"`, 2 útoku, R; hned zaútočí za 5) | na sobě | dokud trvá, za každou zahranou kartu ÚTOK chaos +N (2) | 2 |
| `FLOW` | Magický proud (`"126"`, 2 magie, E; hned chaos +3) | na sobě | dokud trvá, za každou zahranou kartu MAGIE chaos +N (2) | 2 |
| `BLEED` | Krvácení (`"179"`, 2 útok, R; hned zaútočí za 4) | **kletba** na soupeři | na začátku tahu oběti hrad −N (2); vlastní druh, běží souběžně s Morem (Neprůrazná magie chrání) | 2 |
| `POISON` | Otrávený šíp (`"196"`, 2 útok, C; hned zaútočí za 3) | **kletba** na soupeři | na začátku tahu oběti hrad −2; vlastní druh, běží souběžně s Morem i Krvácením (Neprůrazná magie chrání); není v `RANDOM_CURSES` | 2 |
| `MUD` | Rozbahněná cesta (`"197"`, 3 kámen, C; hned hradby +6) | **kletba** na soupeři | všechno jeho poškození v tomto tahu −2; vlastní druh, běží souběžně s Ochromením (postihy se sčítají, spolu −5); není v `RANDOM_CURSES` | 2 |
| `WEB` | Pavoučí síť (`"199"`, 2 útok, E; hned zaútočí za 4) | **kletba** na soupeři | tah oběti skončí první zahranou kartou, i když má [Combo] (`webbedTurn`); je v `RANDOM_CURSES` | 2 |
| `WATCH` | Strážní věže (`"183"`, 5 kámen, E; hned hradby +10) | **kletba** na soupeři | na začátku tahu oběti útok (surovina) −N (3) | 3 |
| `SHELLING` | Dělostřelectvo (`"021"`, 6 útok, E; hned zaútočí za 15) | **kletba** na soupeři | důl kamene oběti nevyrábí (`MINE_BLOCK_AURAS`) | 1 |
| `TUNNELS` | Tunely (`"061"`, 2 kámen, E; hned hrad +4) | **kletba** na soupeři | důl útoku oběti nevyrábí | 1 |
| `SABOTAGE` | Sabotáž (`"C13"`, 5 chaos, E; hned zničí 1 důl magie) | **kletba** na soupeři | důl magie oběti nevyrábí | 2 |
| `QUARRY_WRECK` | Ničení kamenolomu (`"C14"`, 5 chaos, E; hned zničí 1 důl kamene) | **kletba** na soupeři | důl kamene oběti nevyrábí | 2 |
| `TREACHERY` | Zákeřnost (`"C15"`, 5 chaos, E; hned zničí 1 důl útoku) | **kletba** na soupeři | důl útoku oběti nevyrábí | 2 |
| `GREAT_SABOTAGE` | Velká sabotáž (`"C16"`, 7 chaos, L; hned zničí 1 důl magie a 1 kamene) | **kletba** na soupeři | **jedna** kletba: doly magie i kamene oběti nevyrábí | 3 |

**Keyword „Aura (N)“** v textu karty (tučně jako ostatní keywordy: `**Aura (N):**`, i v popupu odznaku přes `parseCardDesc`): spouští se na začátku tahu vlastníka, N = kolikrát (kol). Např. Mor „Poškodí hrad −5. Aura (3): soupeřův hrad −3“. Popup odznaku keyword nevysvětluje (odstraněno 2026-12-23). Neprůrazná magie má od 2026-12-25 taky „**Aura (1):**“, i když netiká (`Ward`): chrání během soupeřova tahu. Věčný plamen ji neprodlužuje a má to napsané na kartě.

**Rušení aur:** Průzkumník (`"D01"`) při zahrání `DispelRandomAura` – zruší soupeři náhodnou auru, ale ne kletbu, kterou na něj seslal hrající (`CURSE_AURAS` = PLAGUE, SINKHOLE, CRIPPLE, LEECH, PRICE, HEX, BLEED, POISON, MUD, WATCH, WEB + kletby na doly z `MINE_BLOCK_AURAS`). Očista (`"159"`, 2 magie, R): `DecisionDispelAura` – Rozhodnutí v overlayi (stejně jako jiná rozhodnutí), volby = aury obou stran jako karty s artem (`auraOptionCards`, id `__aura_me_KIND` / `__aura_opp_KIND`, popis „Tvoje/Soupeřova aura, zbývá kol: N“); bez aur se rozhodnutí přeskočí. Zahození: magie +2. AI vybírá přes `bestDispel` (nejsilnější soupeřova posila vs. nejhorší vlastní kletba, `auraWorth`). Server: `_buildDecisionOptions` (pole `auraTurns`), `_resolveDecision` (ověří volbu proti nabídce).

**Prodloužení a náhodná aura:** Věčný plamen (`"173"`, 2 magie, R, combo): `ExtendAuras(2)` – tvé aury (ne kletby od soupeře, ne ward) +2 kola (`extendAuras`). Zahození: `RandomAura` – náhodná aura z `RANDOM_AURAS` (Strážní oheň, Kovárna, Observatoř, Svatyně, Kamenická huť se stejnými hodnotami jako na kartách). Kniha zaklínadel (`"170"`, 3 magie, R, combo): `DecisionChooseType("AURA", 4, 2)` – 4 náhodné karty s aurou ze hry (`Card.isAuraCard` = `AddAura` nebo `Ward`, `matchesChooseType`), vybraná do ruky −2.

**Podpora aur a kleteb (2026-12-22):**
- `DecisionCastAura(curse, picks=4)` – Rozhodnutí: vyber 1 ze 4 aur (kleteb) a hned se spustí. Spustí se **jen aura / kletba**, ne zbytek karty, ze které je. Nabídka `castChoices` (GameLogic.kt / engine.js): druhy z `RANDOM_AURAS` / `RANDOM_CURSES`, přednostně ty, které na cíli nejsou; při plných místech jen obnovení. Volby mají id `__cast_KIND`, server ověřuje volbu proti nabídce. AI: `bestCast`.
- Lovec duší `"188"` (útok 5, R): zaútočí za 10 + vyber kletbu. Runový kameník `"190"` (kámen 4, R): hradby +5 + vyber auru. Probuzení run `"193"` (magie 4, E): vyber auru ze hry; zahození: zamíchá 2 náhodné karty s aurou (`RandomAuraCard(2, toHand=false)`).
- Bořitel svatyní `"194"` (útok 3, R, combo): zaútočí za 7 + `DispelRandomAura`. Zloděj run `"195"` (magie 4, E): `DecisionStealAura(chaos = 3)` – vyber soupeřovu auru (kletby a dosluhující ne, `stealableAuras`), přejde ke zloději se zbývajícími koly; bez volného místa se jen zruší. Soupeř bez aur → chaos +3, rozhodnutí se neotevře.
- Praporečník `"189"` (útok 3, R): zaútočí za 8, `DrawAuraCard` (lízne první kartu s aurou, bez ní nelízne nic); zahození `RandomAuraCard` (náhodná karta s aurou do ruky).
- Kniha kleteb `"192"` (magie 3, R, combo): `DecisionChooseType("CURSE", 4, 2)` – 4 karty s kletbou ze hry (`Card.isCurseCard`), vybraná do ruky −2.
- Prokletá brána `"191"` (kámen 4, E): hradby +8, aura `CURSED_GATE` (2): když soupeř ubere vlastníkovi hrad nebo hradby (kartou i aurou), dostane náhodnou kletbu, 1× za jeho tah (`gateFired`, nuluje se na začátku tahu vlastníka). Vyhodnocuje konec `applyEffects`. Je i v `RANDOM_AURAS`.

## Pravidla

- **Aura vs. Kletba (terminologie, 2026-12-04):** *Aura* působí na toho, kdo ji zahrál (text karty „**Aura (X):** …“), *Kletba* je aura seslaná na soupeře (`AddAura.onOpponent`, `CURSE_AURAS`; text „**Kletba (X):** hrad −3“ bez „soupeřův“). Kletba leží v seznamu aur oběti, ale má vlastní 3 místa – aurám je nebere. Věčný plamen prodlužuje jen aury, Průzkumník ruší soupeři jen aury (ne kletby od hrajícího), Očista zruší auru i kletbu. Kniha zaklínadel nabízí jen karty s aurou (`isAuraCard` bez `onOpponent`, server `isAura`). Detail: štítek Aura/Kletba.

- **Pořadí tiků:** offline se tiky provádějí postupně v pořadí vzniku aur (`GameViewModel.runAuraTicksSeq`: každý tik = vlastní `auraTickSeq` + jedna aura v `lastAuraTick`, zveřejnění stavu, pauza 1 s; bonusy k útokům `applyAuraBonuses` hned v 1. kroku). `applyAuraTicks` = `applyAuraBonuses` + `applyAuraTick` pro každou auru (server, simulace, testy – vše naráz). Online server pošle všechny tiky v jednom stavu; `BattleFxHost.auraTicks` pak animace rozloží po 1 s (čísla se změní hned).

- **Aura „0“ (`LINGER_AURAS` = BLOOD_MOON, CRIPPLE, MUD, WEB a od 2026-12-24 i DRUMS, ZEAL, FLOW):** jejich účinek (bonus k útokům, surovina za zahranou kartu) trvá celý tah, proto po posledním tiku zůstanou v seznamu s `turnsLeft = 0` – odznak ukazuje „0“, je ztlumený a popup říká „Platí do konce tahu“ (`auraThisTurn`). Smaže je `expireAuras()` na začátku tahu soupeře (klient GameViewModel před `generateResources` druhého hráče, server `_advanceTurn`, EngineSimulation); `generateResources` je pro jistotu smaže taky. Do limitu 3 aur se počítají. Očista na auru, která v tomto tahu tikla, vrátí i bonus (`undoTurnBonus`, jen v rozsahu platného `attackBonusTurn`); v nabídce Očisty „Tvoje aura, platí do konce tahu“ (`auraYoursNow`).
- `PlayerState.auras: MutableList<Aura(kind, turnsLeft, amount)>`, max **3 aury a zvlášť 3 kletby** na hráče (`MAX_AURAS` pro každou skupinu, kletba = druh v `CURSE_AURAS`; `PlayerState.hasAuraSlot`, server `addAura`) – rozhodnutí uživatele 2026-12-06 (do té doby 3 sdílená místa). Odznaky ve dvou řadách: nahoře aury, pod nimi kletby s fialovým rámem s trny (`AuraBadges`, `curseThorns`); bez aur zůstane horní řada prázdná. Návrh `design/ui_redesign/aury_kletby/navrh_A_dve_rady.png`. Stejný druh jen obnoví počet kol a hodnotu (max ze staré a nové); nový druh se do plných míst **nevejde a propadne** (`addAura` vrací false, server totéž), ostatní efekty karty platí. Platí i pro `RandomAura` / `RandomCurse`. Různé druhy běží souběžně (Mor + Krvácení, Dělostřelectvo + Ničení kamenolomu). Do 2026-12-06 při čtvrté vypadla nejstarší. AI (`AiEngine` `AddAura`) aurě, která by propadla, dává 0.
- Odpočet na **začátku vlastního tahu** v `generateResources()` (klient `PlayerState`, server `engine.js`): `turnsLeft--`, při 0 aura zmizí. `turns = 1` = do začátku tvého příštího tahu.
- Tikající aury (`TICK_AURAS` = MASONS, CAMP, PLAGUE, BLOOD_MOON, BONFIRE, FORGE, OBSERVATORY, SINKHOLE, CRIPPLE). Pořadí tiků: nejdřív bonusy k útokům (Krvavý měsíc, Ochromení), pak ostatní – takže Ochromení oslabí i tik Polního tábora. `generateResources()` je před odpočtem vrátí (klient `List<Aura>`, server pole) a volající je provede `applyAuraTicks(fired, self, opp)` (GameLogic.kt / engine.js) – kvůli Polnímu táboru, který potřebuje soupeře. `turns = 3` = spustí se na začátku 3 dalších tahů vlastníka. Ward se odečte dřív, takže Mor na začátku tvého tahu už Neprůrazná magie z minulého tahu nezastaví; soupeřův ward tik Polního tábora zastaví.
- Volání: GameViewModel (začátek tahu AI i hráče, pak `checkWinCondition` – Mor může dorazit hrad), GameSession `_advanceTurn` (výhru kontroluje už dřív), EngineSimulation. Log: `logAuraWall`, `logAuraAttack`, `logAuraPlague`.
- Mor se přidává do aur soupeře, takže se počítá do jeho limitu 3 kleteb (při plných místech propadne).
- **Kletby na doly** (`MINE_BLOCK_AURAS`, dřív efekt `BlockMine` + počitadlo `mineBlockedTurns`): `generateResources` si před odpočtem kol zjistí doly zablokované kletbami a ty v tomto tahu nevyrobí – Kletba (N) = N tahů bez produkce. Nejsou v `TICK_AURAS` (žádná animace ani log tiku). `PlayerState.mineBlockedTurns` je teď jen odvozený pohled pro HUD (zámek na dole); server posílá `mineBlockedTurns(state)` kvůli starším klientům, nový klient ho nečte. Roguelike save už pole `blocked` neukládá. AI: dřívější skóre `BlockMine` (7 za kolo a důl, −6 když soupeř důl nemá), `auraWorth` −7 × kola × doly.
- `AURA_WARD` (Neprůrazná magie): `applyEffects` si na začátku zapamatuje hrad/hradby obou stran a na konci vrátí ztráty tomu, kdo má ward (`warded`). `StealCastle` proti wardu nic neudělá (zloděj nic nezíská), Průlom neskončí lízáním. Pasti při líznutí (`drawCards`) taky nic neuberou. Stavět se dál smí.
- Online: server posílá `auras` v `myState` i `oppState`, klient je čte v `parsePlayerState` → `OnlinePlayerState.auras` → `toPlayerState`. Uložená bitva (RogueBattleCodec) je ukládá jako `auras`.
- AI: útočné efekty proti soupeři s wardem hodnotí −6 (`hurtsOpponent()`), `isLethal` je nepočítá. `AddAura` hodnotí jako ¾ celkového účinku přes všechna kola minus srážka za zpoždění; Krvavý měsíc podle počtu útočných karet v ruce.

## UI (varianta C z design/ui_redesign/enchant)
- Aura přímo na stavbě: `Modifier.wardDome()` (AuraUi.kt) – fialová kupole od země přes hrad a hradbu, pulzující okraj, runy na oblouku. Zapíná ji `NewCastleStructure(warded = …)`.
- Odznak s počtem zbývajících kol: `AuraBadges` – v aréně pod lištou ruky (`ArenaUnderPanel`). Klepnutím popup s názvem, popisem a „Zbývá kol“.
- Animace zahrání: `wardRise()` (BattleFxEffects5.kt); Cech `blueprint()`, Polní tábor `horn()` + ohnivá salva, Krvavý měsíc `warcry()`, Mor `poison()`, Očista `cleanse()`.
- Animace tiku na začátku tahu (BattleFxEffects6.kt): Cech `masonsTick()` (zedník na hradbě), tábor `campTick()` (ohnivá salva), měsíc `moonTick()` (rudé pulzy nad hradem), mor `plagueTick()` (jedovatý dým a sliz), Strážní oheň `bonfireTick()` (plameny na cimbuří), Kovárna `forgeTick()` (jiskry z kovadliny), Observatoř `observatoryTick()` (hvězdy nad hradem), Propadlina `sinkholeTick()` (otřes, praskliny, kameny – cíl hradba oběti), Ochromení `crippleTick()` (modré runy kolem hradu oběti). Spouští je `BattleFxHost.auraTicks()` z `battleFxHp`, když vzroste `PlayerState.auraTickSeq` (nastavuje `applyAuraTicks`, server posílá `auraTickSeq` + `lastAuraTick` v myState/oppState) – funguje offline i online.
- Barvy odznaků (`auraInfo`): ward fialová, Cech pískově zlatá, tábor oranžová, měsíc karmínová, mor jedovatě zelená.

## Changelog
- 2026-12-02: Vytvořeno – Neprůrazná magie, systém aur, UI varianta C.
- 2026-12-02: `AddAura` + tiky na začátku tahu; Cech stavitelů, Polní tábor, Krvavý měsíc, Mor.
- 2026-12-02: Keyword „Aura (N)“, Krvavý měsíc jako tik (2 kola), animace tiků, rušení aur (Průzkumník, Očista).
- 2026-12-03: Aury `BONFIRE`, `FORGE`, `OBSERVATORY`, `SINKHOLE`, `CRIPPLE` (karty 160–163, C51); zrušená/vypršelá aura se v řadě odznaků rozpadne (`AuraBadgeVanish` v AuraUi.kt: bílý záblesk, kroužek a jiskry v barvě aury, ~0,85 s).
- 2026-12-04: Aury `LEGION`, `SHRINE`, `QUARRY`, `ALTAR` (karty 168, 171, 172, 174), `ExtendAuras`, `RandomAura` (Věčný plamen 173), rozhodnutí AURA (Kniha zaklínadel 170).
- 2026-12-04: Trvalá aura `LICH` (Lich 175) – `PERMANENT_AURAS` (klient PlayerState, server engine.js): bez odpočtu, Věčný plamen ji neprodlužuje, odznak ∞, detail „Trvalá“. Odznak aury ukazuje změnu kol letícím +N/−N.
- 2026-12-04: Kletba `LEECH` (Pijavice 176), náhodná kletba `RandomCurse` (Prokletý idol 177, `RANDOM_CURSES` = Mor, Propadlina, Ochromení, Pijavice). Očista (`CleanseCurses`) ruší všechny kletby na sobě. Kovárna za 3.
- 2026-12-04: Kletby `PRICE` (Kletba cen) a `HEX` (Prokletí) – dřív jednorázové efekty, teď kletby (vidět, Očista je ruší; tehdy ještě sdílely místa s aurami, od 2026-12-06 mají vlastní).
- 2026-12-06: Blokace dolů předělány na kletby (6 druhů, Velká sabotáž = 1 kletba na 2 doly); pravidlo plných míst – nový druh propadne místo vytlačení nejstarší.
- 2026-12-05: Aura `FOREMAN` (Stavbyvedoucí 178), kletby `BLEED` (Krvácení 179) a `WATCH` (Strážní věže 183); Hradní kaple (182) ruší kletby jako Očista.
- 2026-12-09: Aury za zahranou kartu `DRUMS`, `ZEAL`, `FLOW` (dřív „toto kolo“ + combo na kartách 027, 125, 126). Aura (2) platí zbytek tahu, kdy byla zahraná, a celé další dva tahy (druhý jako „0“; do 2026-12-24 jen jeden); karta, která ji seslala, se nepočítá. Zisky = `perCardGains()` (klient PlayerState.kt, server engine.js) = `gainResourcePerCardPlayed` + `PER_CARD_AURAS`. Jsou i mezi náhodnými aurami (`RANDOM_AURAS`).

**Odznak:** kamínek nahoře na prstenu má barvu suroviny, za kterou se zdrojová karta hraje (útok červená, magie modrá, kámen šedá, chaos oranžová). Platí pro aury i kletby.
