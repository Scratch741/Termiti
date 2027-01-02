# Učená AI pro simulace (tools/ai)

Neuronová síť + plánování dopředu nad **serverovým enginem** (`server/game`), takže pravidla se neliší od online. Ve hře zatím není (offline AI = [[ai]]). Trénink jen Node a NumPy na procesoru.

## Měřítko: AI ze hry (2026-12-27 v noci)
„Ruční bodování“ níže na stránce je jen zjednodušené bodování ze simulátoru, **ne AI ze hry**. Skutečná AI ze hry (`AiEngine.kt`, `AiDecisions.kt`) je přepsaná v `hra.js`, pilot `hra`. Při změně Kotlinu srovnat; přímé porovnání voleb s Kotlinem zatím chybí.

Každá dvojice se hraje dvakrát s prohozenými AI. Síť bez plánování proti AI ze hry:

| Test (`arena.js`) | Výhry sítě | Her |
|---|---|---|
| stejný balíček proti stejnému (`zrcadlo`) | 68,2 ± 0,8 % | 14 778 |
| různé šablony, pak prohozeně | 65,5 ± 0,7 % | 13 960 |
| Super náhodný (`super`) | 51,0 ± 1,1 % | 7 772 |

- **Super náhodný je zkouška, co se AI opravdu naučila:** žádný předem daný balíček, zná jen pravidla skládání (50 karet, 15/15/15/5, oba stejné složení). Tam zatím AI ze hry nepřekonala.
- Plánování s dohráním každé možnosti do konce hry (`hra=1`) proti běžnému plánování jen 42,6 ± 4,4 %, nepoužívat. Jako odhad výhry pro učení se používá dál.
- `smycka.js` střídá kola šablon a Super náhodného. Síť hraje i proti AI ze hry, odhad výhry = 12 dohrání do konce (`gen.js … konec`). Nasadí se jen síť lepší než současná o celou chybu, která proti AI ze hry není horší.

## Co AI ví
- Svoji ruku, **složení** svého balíčku (ne pořadí), veřejný stav soupeře a karty, které ukázal. Soupeřova ruka se jen odhaduje.
- Super náhodný: jen viděné karty – vrácené při mulliganu, líznuté a ukázané soupeřem (`known.js`).
- Povaha balíčku (součty útoku, stavby, dolů, komb…) a „poznatky“: co půjde zahrát příští kolo, výhra v ruce, chybějící suroviny, propadlé hradby, hrozba spálení.

## Soubory
| Soubor | K čemu |
|---|---|
| `sim.js` | hraní her, hledání tahu (`turnSearch`) |
| `features.js`, `net.js` | vstupy sítě (1028) a její výpočet (1028 → 128 → 32 → 1) |
| `deep.js` | plánování: soupeřův a můj další tah, stejné skryté karty pro všechny možnosti |
| `mulligan.js` | výměna karet: všech 16 možností, volitelně s odehráním pár tahů |
| `gen.js` → `train.py` | hry sama se sebou → učení (`H`, `MODE`, `TD`, `INIT`, `LR`, `EP` v prostředí) |
| `arena.js` + `score.js` | souboj dvou AI se stejnými balíčky z obou stran |
| `bot.js` | učená AI jako soupeř v online hře (`node bot.js <ws adresa> <šablona> [jméno] [her] [záznam]`, potřebuje modul `ws`) |
| `meta.js` | šablony každá s každou |
| `nets/constructed.json`, `nets/super.json` | hotové sítě |

## Výsledky 2026-12-27
- Síť proti ručnímu bodování 64 % (1. generace), 70 % (2.). Další generace: širší síť 55 %, učení z hodnoty o kolo později (TD 0,6) 53,6 ± 2,1 % proti předchozí.
- Plánování nad stejnou sítí 56,6 ± 3,5 %, asi 3,5 s na hru místo 0,1 s.
- Super náhodný: vlastní síť s pamětí 64,1 ± 5,8 % proti síti bez ní.
- Mulligan podle sítě 53,6 ± 2,0 % proti pravidlu „vrať karty za 5+“; s odehráním tahů 54,3 ± 3,4 % (bez prokazatelného zisku, 14× pomalejší).
- Doučování na Miracle, Sabotéra, Krysy a Útočníka2: bez prokazatelného zisku, síť nenasazena.

## Meze
- Miracle hraje slabě (15–23 %, s plánováním 28 %), lidé s ním vyhrávají. Výsledkům kombových balíčků nevěřit.
- Změna pravidel, kterou síť nezná (např. zrušení výhry stavbou), vyžaduje nové učení. Start hradu 35–60, hradeb 5–30 a cíl 80–125 v učení byly.
- Po větší změně karet síť doučit; nová karta mění počet vstupů.

## Jak hraje člověk s Miracle (3 online hry 2026-12-27, 2 výhry)
- **Hromadit ruku:** plná ruka je zásoba na jeden velký tah a slabé karty v ní kryjí ty důležité před pálením ruky. Protiváha: soupeř může ukrást neutracené suroviny a při plné ruce se líznuté karty spálí. Je to vážení, ne pravidlo.
- **Archmág až s 9 magie**, do té doby nehrát ani karty, na které suroviny jsou. V 1. hře 5 kol bez jediné zahrané karty, pak 14 karet v tahu a 52 poškození.
- Mulligan nechává rozjezd surovin (Krvavý pakt, Nestabilní vír), vrací Krvavý měsíc a Rychlý útok.
- **AI ve stejných situacích (1. hra, kola 3–6) skoro nečekala:** hrála Válečné bubny nebo Žold a kombo spustila o kolo dřív, bez Archmága. Nepomohlo ani plánování na 6 tahů. Zda je čekání lepší, zatím dohráním ověřené není.
- Tahy člověka nejsou vzor: rozdíl se dohraje z téže situace a učí se jen z toho, co vyhrává častěji.
- Výhru v tomto tahu síť najde v ~99 % případů, s Miracle v 95 % (`ulohy.js`).

## Kolo s druhým PC (2026-12-27 odpoledne)
- `koordinator.js` (hlavní PC, port 8123) rozdává úlohy, `worker.js` běží na pomocném PC; spouští se příkazem, který koordinátor vypíše. Přístup jen z domácí sítě s klíčem v adrese.
- Učení z her s plánováním: `gen.js … hluboko` ukládá odhad výhry z dohrání, `train.py` ho míchá s výsledkem (`ROLL`, výchozí 0,7). Odhady sedí se skutečností (80–100 % → 90 % výher).
- Jen z her s plánováním síť horšila ostatní balíčky (47,4 ± 2,5 %). S přidanými rychlými hrami: 50,3 ± 1,6 % celkem, 52,5 ± 4,1 % s plánováním, Miracle 13,9 ± 2,1 → 19,9 ± 2,9 %. **Nasazeno** jako `nets/constructed.json`.
- `beam.js`: dlouhá komba se hledají po vrstvách, ne do hloubky. Ve velkém tahu člověka (67 poškození) dávala stará AI většinou 22–36, nová 65 ve 4 z 5 pokusů. Samo o sobě výhry prokazatelně nezvedlo.
- Vynucené čekání na Archmága výhry prokazatelně nezvedlo (15,5 ± 2,3 proti 13,9 ± 2,1 %).
- **Trénink bez dozoru:** `node tools/ai/smycka.js <složka> <hodin>` – pomocné PC bez přestávky sbírají hry s odhadem výhry (`gen.js … odhad`), hlavní PC učí dvě sítě a měří je proti současné; `nets/constructed.json` se vymění jen za síť, která vyhraje i druhé, nezávislé měření (nad 50 % aspoň o polovinu odchylky). Konec souborem `<složka>/smycka/stop`, zkouška nanečisto `ZKOUSKA=0.05`.
- **Nové karty:** `net.js` převede síť podle `nets/karty.json` (karty z doby učení). Nová karta začne bez zkušenosti a posuzuje se podle vlastností; propočet tahů ji zvládne hned. Po doučení na nových kartách: `node tools/ai/net.js karty`. Nový druh aury mění vstupy a převod ho neřeší. `train.py` má počet karet (259) napevno.
- Pomocníci na Linuxu: `curl …/worker -o worker.js && node worker.js <adresa>`.

## Kde je strop (2026-12-27 večer, 4 PC, běžné šablony)
- **Síla celkem:** s plánováním poráží AI bez učení (ruční bodování) v 78,6 ± 2,0 % her, v Super náhodném 79,8 ± 3,8 %. Proti ranní síti jen 50,7 ± 2,2 % s plánováním a 51,6 ± 0,8 % bez něj.
- **Další učení ze stejných her už nepomáhá:** pokračování 49,3 ± 1,4 %, dvakrát širší síť 49,9 ± 1,5 %.
- **Delší přemýšlení také ne** (proti základu 2 tahy, 12 dohrání): 48 dohrání 50,4 ± 3,4; 4 tahy 45,5 ± 6,1; víc možností 50,6 ± 3,0; důkladnější dohrávání 49,9 ± 2,6; paprsek 49,8 ± 2,4; dohrání do konce hry 39,9 ± 3,1 (při 12 dohráních moc šumu). Menší váha odhadu sítě (`prior` 2 místo 10) 51,3 ± 1,8 → výchozí hodnota.
- **Znalost soupeřovy ruky přidá málo:** 53,2 ± 3,7 % (`podvod=1`, jen k měření), znalost jeho balíčku 51,0 ± 2,8 %.
- **Rozbor chyb** (`rozbor.js`: každý první tah dohraný do konce, ztráta měřená na nezávislé sadě): 0,6 ± 0,4 % výhry na rozhodnutí, od 13. kola 3,2 ± 2,6 %. Pozor: hledá jen jednotlivé chybné tahy, ne lepší plán přes víc kol, protože zbytek hry dohrává stejná AI.
- `pokusy.js` = fronta soubojů na všech PC, `arena.js` umí `volby|síť|klíč=číslo`.

## Kontrola učení (2026-12-27 večer, podnět: v online hře AI útočila přes Ochromení)
Nalezené chyby, všechny opravené:
- **Propojení s online hrou** (`bot.js`) nepředávalo `damageBonus` (Ochromení, Rozbahněná cesta, Krvavý měsíc), Pavoučí síť ani efekty „za každou zahranou kartu“. AI počítala s plným poškozením. `KONTROLA=1` teď po každé kartě porovná čekaný a skutečný stav; ve 30 hrách se lišily jen náhodné aury.
- **Konec hry s prázdnými balíčky:** plánování nevidělo, že předání tahu hru ukončí.
- **Učení chválilo náhodné tahy:** pozice po náhodném tahu dostala odhad výhry nejlepší zvažované možnosti. Teď se odhad (`deep.odhad`) dohrává z přesně té pozice, která se ukládá, a náhodný tah může být i „konec tahu“.
- **Odhad byl nadsazený:** bral maximum z možností, šťastná líznutí a ze 45 % názor sítě samotné.
- **Kletby a aury** síť viděla jen jako „je tam, zbývá X kol“; přehled příštího tahu počítal s plným poškozením, všemi doly a bez zdražení. Nově `pristi()` = suroviny, hrad, hradby, úprava útoků, zdražení a síť na začátku příštího tahu obou hráčů (shoda s enginem v 99,96 % pozic).
- **Lich** (+4 Kostlivcům) ve vstupech vůbec nebyl, protože se čte z aury, ne z `cardAttackBoost`.
- **38 druhů efektů** neměla síť v povaze karty (krádež a pálení ruky, ničení dolů, očista, vyhledání karty…).
- **Rozhodnutí se soupeřovými kartami:** odhad soupeře nabízené karty smazal, volba v plánování nic neudělala.
- **Duplicity v hledání** nebraly soupeřovy suroviny, doly a velikost ruky: ze 4 voleb Sabotéra se při plánování zkoušela jedna.

**Únava:** `engine.js` ji umí za příznakem `state.fatigueOn`, který zapíná jen učení (`newGame(..., {unava: true})`); online se nezměnilo. Učí se v 60 % her, souboje v `arena.js` ji mají v polovině dvojic. Síť vidí, za kolik tahů Únava koho zabije.

**První síť z opravených dat** (320 tisíc pozic, 10 minut hraní na 4 PC): 51,9 ± 2,5 % proti původní bez plánování, tedy jen náznak. Učení trvá půl minuty, úzké hrdlo jsou data. Síť učená od nuly 47,9 ± 2,5 %.

**Hry Claude × AI (místně, s Únavou, 2026-12-27):** 1 : 1. Kletby porazily Upíry stavbou v 11. kole, Pekelný nájezd prohrál s Kletbami AI ve 26. kole (došly karty, AI zbývalo 21 hradu). Z nich dvě podezření:
- *Zbytečné pasování* – nepotvrdilo se. Pozice dohrané do konce: 5. kolo pas 67 % × nejlepší karta 65 %, 15. kolo 41 × 45 %, 16. kolo 55 × 57 %. V 82 náhodných pozicích karta místo pasu −2,0 ± 2,4 %. Výhrada: dohrává táž síť.
- *Zbytečné zahazování* – AI vyhodila kartu a v tomtéž tahu další zahrála, takže místo v ruce měla i bez toho. Takové sledy se teď vynechávají (`zbytecne` v `sim.js`): výhry 50,0 ± 2,6 % (beze změny), počítání o 14 % rychlejší.

**Online hra uživatel (Kletby) × AI (Upíři), prohra AI v 15. kole:**
- *Rychlá magie v 1. kole bez navazující karty* (postřeh uživatele): suroviny jen ležely a daly se ukrást, ve 3. kole by posloužily stejně. Karta, která jen přidá suroviny, se teď bez další karty v tomtéž tahu nehraje (`jenSur` v `sim.js`); souboj 51,4 ± 3,6 %, tedy neškodí.
- Zlom mezi 5. a 7. kolem (58 → asi 12 %): Prokletá koruna zdvojila kletby a AI měla jen základní doly a drahou ruku. Zahozený Velký pramen ve 13. kole už nic neměnil (soupeř 90/100, všechny tahy 0 %).

**Smyčka `smycka.js` (2026-12-27 večer):** nasazuje jen síť, která obstojí i v druhém nezávislém souboji. 1. a 2. kolo nic, 3. kolo 52,4 ± 1,6 % a 4. kolo 51,3 ± 1,6 % proti předchozí; proti původní síti 54,2 ± 2,1 % (bez plánování). Zlepšení je malé.

**Další online hry s uživatelem (AI Upíři):** prohra v 11. kole (uživatel přežil na 4 hradu a zahrál kombo za 67) a výhra v 19. kole. Slabina: soupeř v dohrávání je rychlá AI, která dlouhá komba nenajde, takže s nimi AI nepočítá. V prohrané pozici vybírá skoro náhodně.

## Přehrávání do konce (noc 2026-12-28, `dohra.js`)
Místo názoru sítě se každý zvažovaný tah mnohokrát dohraje do konce rychlým hráčem a vybere se ten s nejvíc výhrami. AI nevidí soupeřovu ruku ani pořadí balíčku, skryté karty se při každém dohrání zamíchají. Vše **bez pasivních schopností**, proti AI ze hry.

| Test | Dohrání na tah | Výhry | Her |
|---|---|---|---|
| Super náhodný | 16 | 57,3 ± 5,9 % | 294 |
| Super náhodný | 32 | 60,2 ± 5,6 % | 246 |
| Super náhodný | 64 | 66,7 ± 7,2 % a opakovaně 73,3 ± 6,8 % (dohromady asi 70 %) | 192 + 172 |
| Stejný balíček proti stejnému | 64 | 78,9 ± 4,1 % | 322 |
| Super náhodný, AI vidí skryté karty (strop, jen pro měření) | 64 | 77,3 ± 6,0 % | |

Pro srovnání samotná síť: super náhodný 60,8 ± 2,4 %, stejný balíček 68–70 %.

**Rada (`rada.js`, `smycka2.js`)** = malá síť, která se učí napodobit výběr přehrávajícího hráče, aby byl tah okamžitý. `smycka3.js` ji má potom zlepšovat hraním proti sobě (PPO). Rychlá síť hraje okamžitě a už po prvním kole (67 tisíc pozic, 20 minut sběru) poráží AI ze hry:

| Verze | Super náhodný | Stejný balíček |
|---|---|---|
| Rada, 1. kolo | 58,3 ± 0,9 % | 53,7 ± 0,6 % |
| Rada, 2. kolo | 60,0 ± 0,9 % | 55,0 ± 0,6 % |
| Rada, 3. kolo | 59,9 ± 1,5 % | 54,6 ± 0,8 % |

Rozdělení práce od 1:56: Doom a Server sbírají data pro radu s dohráváním přes AI ze hry (`BEZRADY=1`, 3× víc pozic než s radou), tento PC běží posilované učení (`smycka3.js`, 17 tisíc her za 35 s).

`pc/pauza.txt` (adresy, jedna na řádek) = koordinátor těm PC nedává práci, třeba když Linux kreslí obrázky.

### Posilované učení (`smycka3.js`, noc 2026-12-28)
Okamžitá síť hraje sama proti sobě a učí se z výsledků. Začátek: rada z 2. kola. Proti AI ze hry, bez schopností:

| Krok | Super náhodný | Stejný balíček | Poznámka |
|---|---|---|---|
| 1 | 60,1 ± 1,7 % | 54,4 ± 1,0 % | |
| 10 | 64,3 ± 1,6 % | 58,3 ± 1,0 % | |
| 20 | 64,8 ± 1,6 % | 59,8 ± 1,0 % | náhodnost tahů klesla z 1,30 na 0,67, proto dál `ENT=.01` |
| 30 | 66,4 ± 1,5 % | 60,5 ± 0,9 % | uložená jako nejlepší |
| 40 | 67,3 ± 1,5 % | 61,3 ± 0,9 % | sebe z kroku 30 neporazila |
| 50 | 66,4 ± 1,7 % | 60,7 ± 1,1 % | od kroku 40 dvakrát větší síť (`rozsir.py`), bez přínosu |
| 55 | 67,0 ± 1,7 % | 61,3 ± 1,1 % | menší kroky a dvojnásobek her, nová nejlepší (`nets/hry55.json`) |
| 60 | 67,3 ± 1,7 % | 62,9 ± 1,1 % | krok 55 neporazila |
| 65 | 68,4 ± 1,7 % | 62,2 ± 1,1 % | krok 55 neporazila |
| 70 | 67,0 ± 1,7 % | 61,7 ± 1,1 % | krok 55 neporazila |
| 75 | 67,5 ± 1,6 % | 61,2 ± 1,1 % | po opravě kritika (viz níž), nová nejlepší |
| 80 | 68,3 ± 1,6 % | 61,4 ± 1,0 % | krok 75 neporazila |
| 85 | 69,9 ± 1,7 % | 62,8 ± 1,1 % | krok 75 neporazila |
| 90 | 69,0 ± 1,7 % | 62,2 ± 1,1 % | krok 75 neporazila |
| 95 | 70,3 ± 1,6 % | 63,2 ± 1,0 % | nová nejlepší (`nets/hry95.json`) |
| 100 | 70,0 ± 1,7 % | 62,9 ± 1,1 % | krok 95 neporazila |
| 110 | 69,8 ± 1,6 % | 64,2 ± 1,0 % | krok 95 neporazila |
| 115 | 69,4 ± 1,6 % | 65,1 ± 1,0 % | krok 95 neporazila |
| 120 | 70,2 ± 1,7 % | 64,7 ± 1,1 % | nová nejlepší |

Mezi kroky 30 a 50 se to v rámci chyby měření nehnulo. Od kroku 50 proto menší kroky a dvojnásobek her (`SEK=70 MAX=1300000 ENT=.006 LR=1.5e-4`).

`dohra` s 64 dohráními a sítí z kroku 15 jako radou: super náhodný 74,1 ± 4,4 % (380 her), stejný balíček 76,2 ± 4,9 % (324 her, jen Server, 22 s na hru; Doom ve 3:55 vypadl). Bez rady to bylo asi 70 % a 78,9 ± 4,1 %, takže přínos rady průkazný není.

**Pozor:** pomocné PC můžou při zadání testu ještě dodělávat starou úlohu. `pokusy.js` proto s `POMOCNIKU=<počet>` čeká na jejich hlášení `hotovo`; bez toho jednou vyhodnotil 0 her.

**Chyba kritika nalezená v kroku 70.** Kritik (pomocná síť, která při učení odhaduje výsledek) se nejdřív naučil na dávce her a hned potom tytéž hry hodnotil. Hry si pamatoval podle složení balíčků: na naučených měl chybu 0,41, na nových 0,68 (náhoda = 0,69). Kroky 1–70 se tak učily skoro bez jeho pomoci. Oprava v `train_hry.py`:
- odhad se dělá před učením kritika, tedy na hrách, které neviděl; výpis `chyba kritika` je teď tahle poctivá hodnota,
- `VIDI=1`: kritik vidí i pozici očima soupeře (soubor `.v`), hráč ne. Po jedné dávce má na nových hrách 0,58–0,59, bez toho 0,59–0,61.

**Zrychlení `dohra` (`kritik.js`):** `k=4` zkouší jen 4 tahy, které rada cení nejvýš, `kritik=<soubor>|kol=2` dohraje jen 2 kola a zbytek odhadne kritik. Kritik vidí obě ruce, ale jen v rozdaných světech, kde je soupeřova ruka odhadnutá; skutečnou nikdo nezná. Na vytíženém PC klesl čas na hru z 212 s na 15 s (64 dohrání) a 7 s (32), jen z pár her. Sílu měří testy `rychla*`.

`dohra` s 64 dohráními, rada z kroku 55, balíček 1 proti 2 a naopak: 74,0 ± 5,6 % (192 her).

**Výsledek zrychleného hráče** (`dohra|sims=64|rada=hry75|k=4|kritik=kritik80|kol=2`): super náhodný **82,9 ± 3,8 %** (378 her, 14,5 s na hru na Serveru a Linuxu). Je tedy silnější i rychlejší než dohrávání do konce (74,1 ± 4,4 %).

Kontrola podvádění `unik.js`: v 331 pozicích dostal soupeř jiné skryté karty a hráč při stejné náhodě zahrál stejně v 330 (při jiné náhodě a stejných kartách jen v 72 %). Skryté karty tedy nevidí. Vyšší výsledek než „strop“ 77 % není spor, ten se měřil se slabším hráčem v dohrávání.

| Zrychlený hráč, super náhodný | Výhry | Her | Čas na hru |
|---|---|---|---|
| 64 dohrání, 2 kola | 82,9 ± 3,8 % | 378 | 14,5 s |
| 64 dohrání, 4 kola | 82,9 ± 4,8 % | 214 | 26,0 s |
| 32 dohrání, 2 kola | 77,0 ± 3,3 % | 638 | 8,5 s |

**Kritik lépe nejde jen nastavením:** menší část pozic (`PODIL`), vynechávání vstupů (`VYN`), silnější tlumení (`UTLUM`) ani menší síť chybu na nových hrách nesnížily (0,580–0,600 proti 0,577). Pomáhá jen víc her, po dalších 130 tisících byla 0,556–0,563.

Zrychlený hráč (64 dohrání, 2 kola, rada z kroku 75) **stejný balíček: 78,9 ± 2,7 %** (888 her, 6,1 s na hru). Nejlíp Iluzionista 93, Prokletá pevnost, Obránce a Miracle 90; nejhůř Krysy a mor 63, Pekelný nájezd 65 (asi 40 her na balíček).

**S novějšími sítěmi** (rada z kroku 95, `kritik100`): super náhodný 80,1 ± 3,7 % (464 her), rozdíl proti starším sítím neprůkazný, dohromady asi 81 %. Jen **1 kolo** dopředu: 79,9 ± 3,2 % (626 her) za 8,7 s na hru místo 15,6 s, nejlepší kandidát do telefonu. Sedm zkoušených tahů místo čtyř nepomohlo (stejný balíček 75,5 ± 3,0 %, 742 her).

### Závěrečné měření (2026-12-28 ráno, proti AI ze hry, bez schopností)
Učení zastaveno v kroku 130, od kroku 120 se nelepšilo. Sítě: `nets/hry120.json` (tahy), `nets/kritik130.json` (odhad).

| Test | Okamžitá síť (krok 120) | Zrychlený hráč, 2 kola (`hry95`, `kritik100`) |
|---|---|---|
| Super náhodný | 70,0 ± 0,2 % (190 tis. her) | 80,1 ± 3,7 % (464) |
| Stejný balíček | 64,5 ± 0,1 % (477 tis.) | 75,5 ± 2,2 % (1496) |
| Balíček 1 proti 2 a naopak | 62,7 ± 0,1 % (432 tis.) | 72,5 ± 2,2 % (1320) |
| Čas na hru na PC | 0,006–0,013 s | 6–16 s |

**Kandidát do telefonu:** zrychlený hráč s 1 kolem dopředu (`dohra|sims=64|rada=hry120|k=4|kritik=kritik130|kol=1`): super náhodný 78,8 ± 2,0 % (1524 her, 8,9 s na hru), stejný balíček 73,6 ± 1,4 % (3748 her, 3,6 s), balíček 1 proti 2 a naopak 71,4 ± 1,4 % (3246 her, 4.2 s). Časy jsou z PC, v telefonu neměřeno.

**Shoda soupeře s hrou** (kontrola čtením 2026-12-28): `tools/ai/hra.js` porovnán s `AiEngine.kt` a `AiDecisions.kt` (bodování karet, výherní tah, zahazování, volby rozhodovacích karet, Klon a Zrcadlo). Dva známé rozdíly: `BoostCardAttack` v přepisu chybí, ale nepoužívá ho žádná karta, a neřeší se hráčovo pasování s prázdnými balíčky. Pravidla obou enginů (server × Kotlin) se tím neporovnávala.

**Pokračování s jemnějšími kroky** (od 9:05, LR 8e-5, víc her na krok): krok 135 70,8/65,0 %, 140 71,6/65,4 %, 145 71,6/65,1 %, **150 71,5 ± 1,6 % / 65,5 ± 1,1 % (nová nejlepší**, krok 120 porazila 51,6 ± 2,0 % super a 52,2 ± 1,2 % stejný balíček). Uloženo jako `nets/hry150.json` a `nets/kritik150.json`.

Kroky 155 (71,3/65,2 %) a 160 (71,4/66,5 %) krok 150 neporazily. **Zrychlený hráč s `hry150` + `kritik150`, 1 kolo, super náhodný: 81,7 ± 1,8 %** (1660 her, 8,7 s na hru); s `hry120` + `kritik130` to bylo 78,8 ± 2,0 %, rozdíl je těsně nad chybou měření.

Stejný balíček s `hry150` + `kritik150`: **75,5 ± 1,3 %** (4056 her, 3,6 s na hru), s `hry120` 73,6 ± 1,4 %. Krok 165 (71,2/65,1 %) krok 150 neporazil.

### V aplikaci („Mistr“, 2026-12-28)
`AiSearch.kt` spouští stejného hráče ve skrytém WebView. Rychlost na SM-S911B (100 tahů): medián 57,5 ms, 90 % do 145 ms, nejvýš 269 ms.

- Prohozené šablony 72,9 ± 1,4 % (3590 her), stejný balíček 75,5 ± 1,3 %. Obě čísla jsou bez `rozh=1`.
- **Slabší v super náhodném:** přesná varianta z aplikace (`rozh=1`) má 74,3 ± 2,6 % (1036 her), bez `rozh=1` to bylo 81,7 ± 1,8 %. V aplikaci totiž volby u rozhodovacích karet dělá běžná AI (`AiDecisions.kt`). Úkol: nechat je na síti.

### Noční běh s novou kartou (od 2026-12-28 16:50, `smycka4.js`)
- Vstupy rozšířené o kartu 200 (Poslední svého rodu) a o „v lízacím balíčku nejsou dvě stejné karty“ (`EX` 13). `prevod_rady.py` převedl krok 150 na `nets/hry150n.json` a `kritik150n.json` (stejná síla). Starší rady a kritici v `nets/` už do nynějšího kódu nepasují.
- `decks.js`: 10 % náhodných balíčků je bez dvojic (`rodDeck`), jinak by se síť kartu neměla na čem naučit. `arena.js … rod` měří tyto balíčky; výchozí stav proti AI ze hry 58,2 %.
- `smycka4.js`: hry sbírají pomocné PC (`gen.js … hry … vidi,zip`), hlavní PC se mezitím učí z předchozí dávky. Když pomocníci nedodají 800 tisíc pozic, zbytek se dohraje tady.
- **Měření na Serveru** (od 2026-12-28): `smycka4.js` dává PC jménem `MERI` (výchozí Server) vlastní úlohu v `uloha_<jméno>.json`, ostatní dál sbírají hry z `uloha.json`. Měří se pořád dokola nejnovější síť, šest soubojů po `SM`=60 s, a učení se kvůli tomu nezastavuje. Měřené sítě jsou `nets/mer_ted.json` a `mer_nej.json`. Nová nejlepší musí být lepší o 1,5násobek chyby, protože se měří mnohem častěji. Když Server není připojený, měří se tady každých 5 kroků jako dřív. Po násilném zastavení smaž zbylý `uloha_Server.json`, jinak Server nedostane jinou práci.
- **Chyba nastavení, opraveno 17:20:** `smycka4.js` nepředávala brzdu kritika z dřívějších běhů (`EPV=1 LRV=1e-4 EP=3`), takže si hry pamatoval a chyba na nových rostla 0,55 → 0,88 během 5 kroků. Zkouška na odložených hrách: staré nastavení 0,750, opravené 0,559. Běh začal znovu od kroku 0. Hlídat `chyba kritika` v `kroky.txt`, má zůstat kolem 0,55.
- Do aplikace nic nejde samo: po výběru sítě spustit `telefon.js <rada> <kritik>`.

## Noc 28.–29. 12. 2026 (posilované učení rady, 187 kroků)

Doom sbíral hry, Server měřil, hlavní PC učil (`smycka4.js`). Výsledná síť je krok 187 (zatím mimo `nets/`, v aplikaci je dál `hry150n`). Nezávislé měření novými hrami na hlavním PC, samotná síť bez prohledávání:

| Krok 187 proti | stejný balíček | super náhodný | nová karta |
|---|---|---|---|
| `hry150n` (nynější Mistr) | 53,1 ± 0,5 % | 55,1 ± 0,8 % | 53,6 ± 0,5 % |
| AI podle pravidel (`hra`) | 68,6 ± 0,3 % | 74,6 ± 0,6 % | 61,4 ± 0,4 % |

Porovnání s „nejlepší" (kolem 50–51 %) pokrok podhodnocuje, protože se nejlepší síť v noci šestkrát posunula. Se zrychleným prohledáváním jako v telefonu zatím neměřeno.

## Nezávislé srovnání kroku 303 (2026-12-29)

Nové hry na PC Doom a Server. Krok 303 = nejlepší síť po běhu do kroku 314, zatím mimo aplikaci.

| Souboj | stejný balíček | super náhodný | nová karta |
|---|---|---|---|
| Síť 303 proti `hry150n` | 53,7 ± 0,4 % | 56,7 ± 0,6 % | 54,2 ± 0,4 % |
| Síť 303 proti kroku 187 | 50,6 ± 0,4 % | 51,3 ± 0,6 % | 50,6 ± 0,4 % |
| Síť 303 proti AI ze hry | 69,4 ± 0,3 % | 75,6 ± 0,4 % | 61,9 ± 0,3 % |
| **Celý Mistr (303) proti nynějšímu Mistrovi** | 51,0 ± 2,7 % | 49,2 ± 4,4 % | 52,7 ± 3,1 % |

Mistr = `dohra|sims=64|z=1|k=4|kol=1|rozh=1` s příslušnou radou a kritikem, dohromady 2612 her, asi 51,2 ± 1,9 %. Zlepšení samotné sítě se s prohledáváním neprokázalo.

**Nasazeno do aplikace 2026-12-29** na přání uživatele: `nets/hry303.json` + `nets/kritik303.json` (výchozí v `telefon.js`). Do té doby byl v aplikaci zabalený `hry150` + `kritik150` se staršími pravidly bez karty 200, ne `hry150n`. Kontrola: 7383 pozic bez rozdílu mezi Kotlinem a pravidly serveru, 200 tahů ze zabalené AI bez chyby.

## Srovnání po 12hodinovém běhu do kroku 500 (2026-12-30)

Nové hry na PC Doom a Server, samotné sítě bez prohledávání.

| Souboj | stejný balíček | super náhodný | nová karta |
|---|---|---|---|
| Noční nejlepší síť (8:35) proti `hry303` | 51,5 ± 0,3 % | 51,6 ± 0,4 % | 51,2 ± 0,2 % |
| Krok 500 proti `hry303` | 51,6 ± 0,3 % | 52,1 ± 0,4 % | 51,1 ± 0,3 % |
| Noční nejlepší síť proti AI ze hry | 70,4 ± 0,3 % | 77,1 ± 0,5 % | 63,0 ± 0,3 % |

Zlepšení je malé (1 až 2 body za 12 hodin), ale prokázané ve všech třech módech.

**Zabaleno do aplikace 2026-12-30** na přání uživatele: `nets/hry454.json` + `nets/kritik454.json` (výchozí v `telefon.js`).

Celý Mistr (454) proti Mistrovi (303): stejný balíček 51,1 ± 3,2 % (836 her), super náhodný 55,9 ± 4,9 % (340), nová karta 53,2 ± 3,2 % (540); dohromady asi 52,7 % z 1716 her.

## Nezávislá kontrola tréninku (2026-12-30, ChatGPT Astra 6.3)
Zásadní chybu ve výpočtu nenašla. Ověřeno v kódu:
- Zdvojené tahy (opraveno). Údaj „her“ v `kroky.txt` počítá každého hráče zvlášť, skutečných her je méně.
- Učení nehraje nikdy oba stejné balíčky, a karty „jen jednou“ má jen asi v desetině balíčků; měření přitom váží všechny tři režimy stejně.
- Průzkum je malý (náhodnost 0,25). Po kroku 454 už síť proti nejlepší skoro neroste (krok 504: 50,4 / 49,8 / 50,3).
- Návrhy na pokusy, vždy proti stejně dlouhé kontrole: víc her v měřených režimech, `ENT` 0,005, `LR` 6e-5. Vítěze potvrdit druhým měřením na nových hrách.

## Srovnání po 11,6hodinovém běhu, krok 754 (2026-12-31)

Nejlepší síť z běhu proti `hry454` z telefonu, nové hry na PC Doom a Server.

| Souboj | stejný balíček | super náhodný | nová karta |
|---|---|---|---|
| Síť 754 proti `hry454` | 52,9 ± 0,2 % | 50,9 ± 0,4 % | 50,9 ± 0,2 % |
| Poslední krok 761 proti `hry454` | 52,8 ± 0,3 % | 51,0 ± 0,5 % | 50,9 ± 0,3 % |
| Celý Mistr 754 proti Mistrovi 454 | 53,0 ± 3,7 % | 47,8 ± 5,7 % | 49,2 ± 3,3 % |

Samotná síť je prokazatelně lepší ve všech režimech, u celého Mistra je rozdíl v mezích chyby (her je málo). Uložena jako `nets/hry754.json` + `nets/kritik754.json`. Učení pokračuje 31. 12. od 2:36 do 10:57 (Doom, Server) s `ENT` 0,005 a `LR` 4e-5.

**Pozor:** učení sítě (`train_hry.py`) běží na hlavním PC jen na procesoru a s nejnižší prioritou. Vedle simulace soupeřů trval krok 32 minut místo 100 sekund. Simulace a trénink nepouštět současně, nebo učení po tu dobu zvednout prioritu na BelowNormal.

## Srovnání po tréninku 31. 12. dopoledne, síť 935

Kroky 761–958 (2:36–10:57, Server a Doom). Ve hře je `nets/hry935.json` + `nets/kritik935.json`.

| Proti síti 754 | Stejný balíček | Super náhodný | Nová karta |
|---|---|---|---|
| Síť 935 | 50,8 ± 0,2 % | 49,9 ± 0,4 % | 50,5 ± 0,2 % |
| Poslední krok 958 | 51,1 ± 0,3 % | 50,4 ± 0,5 % | 50,2 ± 0,3 % |
| Celý Mistr 935 | 52,9 ± 3,3 % | 48,4 ± 5,2 % | 49,5 ± 3,5 % |

Zlepšení je malé, učení se zpomaluje.

## Marné tahy a delší přemýšlení (2027-01-02)

- `dohra.js` → `marny()`: karta, která by jen zaplatila cenu a nic nezměnila, se nezkouší, dokud je v ruce místo. Zkouší se naostro na kopii. Pohlcení hradeb bez hradeb v 598 skutečných pozicích: dřív 5×, teď 0×.
- Aplikace: `sims` 64 → 256 (`most_app.js`), `THINK_MS` 1500 → 4500, `GIVE_UP_MS` 10 s. Přání uživatele; zisk síly viz log.
- **Jistá výhra** (`vyhra.js`, návrh Astra 6.3, test `vyhra_test.js`): před dohráváním projde posloupnosti karet; uzná jen tu, která vyhraje ve všech 8 náhodných světech (soupeřova ruka a pořadí balíčků skryté, volby dělá AI ze hry). Měřeno v 435 hrách: 538 nalezených výher, všechny vyšly; Mistr bez ní jich promarnil 37 a 6 z těch her prohrál. Na PC medián 5 ms, strop 0,6 s v aplikaci. Vypnout: `opt.bezVyhry=1`.

## Výměna karet na začátku (2027-01-02)

- Oba hráči vracejí karty náhodně (`vymena_data.js`, rychlá síť), `vymena_uc.py` z výsledků spočítá, o kolik karta v počáteční ruce zvedá šanci na výhru. Data: 294 tisíc her se stejnými šablonami, 324 tisíc super náhodných (hlavní PC, Doom, Server; přes `gen.js … vymena`). Shoda dvou polovin dat r = 0,89 / 0,83.
- Pravidlo (`AiMulligan.kt`, `vymena.js`): vrať kartu horší než průměr vlastního balíčku. Opravy: dvojice, stejný důl, další doly, kdo začíná, drahé karty pohromadě. Tabulka `assets/ai/vymena.json`.
- Nejlepší na začátek jsou doly i za 5–6 (Constructed: Výcvikové centrum +14 %, Velký kamenolom +12 %), nejhorší Chaotický drak, Nekromant, Rychlý útok; v super náhodném levné karty za 0–2.

| Nové hry, rychlá síť na obou stranách | proti „vrať 5+“ | proti žádné výměně |
|---|---|---|
| Constructed | 55,7 ± 1,3 % | 55,8 ± 1,3 % |
| Super náhodný | 52,6 ± 1,4 % | 52,3 ± 1,4 % |

Celý Mistr (první verze tabulky, jen 50–130 her na řádek): 50–55 %, bez průkazného rozdílu. Zkouška: `vymena_zkus.js`. Stejnou výměnu používá běžná AI i Mistr, jen v rychlé hře.
