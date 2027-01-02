# Changelog

Všechny významné změny v této hře jsou dokumentovány zde.
Formát vychází z [Keep a Changelog](https://keepachangelog.com/), verzování dle [SemVer](https://semver.org/) (`MAJOR.MINOR.PATCH`).

Hra je v **beta fázi** (verze `0.x`) — API a obsah se mohou měnit.

## Verzovací pravidla

- **MAJOR** — breaking změna, která vyžaduje nový klient i server současně.
- **MINOR** — nové karty, mechaniky, balanc, lokalizace (zpětně kompatibilní obsah).
- **PATCH** — opravy chyb, drobné úpravy.
- **`versionCode`** (Android) roste o 1 při **každém** vydaném buildu — jinak Android odmítne update.
- **`PROTOCOL_VERSION`** (klient `OnlineLobbyViewModel.kt` ↔ server `server.js`) je nezávislé
  na verzi hry; bump jen při změně, která rozbije kompatibilitu online protokolu nebo sdílených
  karetních dat. Při neshodě server odmítne připojení (`VERSION_MISMATCH`).

---

## [Nevydáno]

### Přidáno
- **Soupeř si na začátku mění karty** (Constructed a Super náhodný). Je vidět, které vrací a že si líže nové. Rozhoduje se podle stovek tisíc odehraných her: nechává si hlavně doly, vrací slabé karty.
- Soupeř nad tahem viditelně přemýšlí: podívá se na líznutou kartu, zvažuje své možnosti, váhá u těžkých tahů a jasné hraje rychle.
- Web: nový **přehrávač záznamů**. Hrady a hradby hráčů na bojišti, ruce, suroviny, zahraná karta, průběh zápasu po tazích, graf hradů, rychlost a odkaz na konkrétní tah. Funguje i na mobilu. U her nahraných po aktualizaci serveru ukáže skutečné bojiště, hrady a ikony hráčů.
- Web správce: nová záložka **Nahlášení**. Fronta případů, celý rozhovor, co o hráči víme a rozhodnutí na jednom místě; ban nebo přejmenování případ rovnou uzavře.

### Změněno
- Chaotická replikace už nekopíruje další Chaotickou replikaci, počká na první jinou kartu.
- Web správce: správa rozdělená na Přehled, Nahlášení, Hráče, Bany a Údržbu a sezóny.
- Kopírování balíčku ze záznamu vidí jen správce.

- Mistr před každým tahem hledá jistou výhru. Když existuje, zahraje ji.
- Mistr na těžké tahy víc přemýšlí: čtyřikrát víc zkušebních dohrání a až 4,5 sekundy (dřív 1,5). Jasné tahy hraje rychle jako dřív.

### Opraveno
- Mistr už nezahraje kartu, která by v tu chvíli nic neudělala (třeba Pohlcení hradeb bez hradeb), když má v ruce místo.
- Online: nesmyslná odpověď na Rozhodnutí z upravené hry mohla zápas zmrazit.
- Web posílá ochranné hlavičky proti vložení stránek do cizího webu.

## [0.12.14] – 2027-01-02

### Přidáno
- Šablona balíčku **Poslední z rodu**: 30 různých karet kolem karty Poslední svého rodu. Hraje s ní i soupeř včetně Mistra.
- Nastavení: **Filtr sprostých slov** ve zprávách od přátel, zapnout / vypnout (výchozí zapnuto). Vypnutí vyžaduje aktualizovaný server.
- Web správce: nahlášené rozhovory se ukazují v původním znění, bez hvězdiček.
- Přátelé: zablokovaný hráč vidí, že má ban, do kdy a proč, místo nekonečného připojování. Stejně se ohlásí i přihlášení účtu na jiném zařízení.
- Online žebříček ukazuje jen hráče s číslem; staré účty z doby před přihlášením Googlem jdou ve správě smazat jedním tlačítkem (se zálohou).
- Web správce: u záznamů Constructed jde zkopírovat balíček každého hráče jako kód do hry (jen zápasy po aktualizaci serveru) a u zápasu je i čas začátku.
- Nahlášení rozhovoru: hráč vybere důvod (urážky, vyhrožování, obtěžování, spam, podvod, jiný) a správce ho vidí u nahlášení.
- Přátelé: můžeš se ukazovat jako **Online**, **Nerušit** (bez výzev a vyskakujících zpráv) nebo **Offline**.
- Web správce: stránka hráče (klepnutí na jméno) se statistikami, balíčky, zápasy, bany, nahlášeními a přáteli. Skončené bany a vyřízená nahlášení zůstávají v historii.
- Web: nová úvodní stránka s představením hry a **katalog 255 karet** (`/cards`) s hledáním a filtry podle suroviny a vzácnosti.
- Web serveru: nejvýš 120 stránek za minutu z jedné adresy a hotové veřejné stránky se 30 s drží v paměti, aby server nezahltil jeden člověk.
- Nevhodná přezdívka: správce hráče přejmenuje na náhodné jméno, hráč dostane varování a může si vybrat jinou. K původní se vrátit nemůže.

### Změněno
- Šablona Krysy a mor se jmenuje **Krysař** a má nové složení: krysy, skryté bomby, Mor, Pijavice a hradby.
- Šablona Válečné prapory: místo Kostlivce má druhý Průlom.
- **Krysař** stojí 5 chaosu místo 8 a funguje jinak: soupeři zamíchá 4 krysy a tobě novou kartu **Výbuch krys** (2 chaosu), která je později odpálí, jednu po druhé.
- Ochromení, Rozbahněná cesta a karty bossů se stejnou kletbou mají srozumitelnější text: „útoky způsobují o 3 menší poškození“.

### Opraveno
- Web správce: přihlášení formulářem na `/admin` (klíč už není v adrese ani ve výpisu serveru), prázdný klíč neplatí a přihlášení se posílá jen šifrovaně.
- Chat: zprávy mají malovaný podklad bez rámečku, zprávy po sobě drží u sebe a pozadí okna se při otevření klávesnice nehýbe.
- Okno rozhodnutí a okno ztracených karet: záře kolem karet už není po stranách uříznutá.

## [0.12.13] – 2027-01-01

### Přidáno
- **Výzvy:** nová záložka v profilu s dlouhodobými cíli. Za stovky až tisíce výher, za výhry v jednotlivých módech, za Roguelike na Noční můru a za propojení účtu Google jsou vzhledy, které nejdou koupit: 5 nových rubů, 5 praporů, Krvavá katedrála a Pevnost z lebky.
- **Zprávy přátelům i během zápasu,** offline i online: tlačítko vlevo dole s počtem nepřečtených, nové zprávy jako bubliny. Bubliny jdou vypnout v Nastavení (Zprávy během hry).
- Příprava na achievementy služby Google Play Hry.
- Profil, záložka Debug: přepínač „Všechny vzhledy odemčeny“.
- Server: stránka `/soukromi` se zásadami ochrany soukromí (česky a anglicky). Ukáže se až po vyplnění kontaktního e-mailu.

### Změněno
- Kostěný hrad a rub s kostmi už nejsou za Nekromanta, jsou za 1000 a 500 výher.
- Online: rychlé zprávy soupeři (GG a další) se otevřou klepnutím na vlastní portrét vlevo nahoře, jsou tam i statistiky a ztlumení.
- Obchod: přehledná tabulka balíčků s cenami a šancemi, vlevo vlastní balíčky k otevření.
- Výzva příteli: balíček se vybírá ze stejné nabídky šesti balíčků jako v síni soubojů, místo šipek.
- Denní úkoly dávají víc krystalů, průměrně asi 3 denně místo 0,4.
- Záloha serveru: příkaz `darkmage-zaloha disk` umí po vypršení obnovit přihlášení ke Google Drive bez nového nastavování.
- Nová animace karty Kámen mudrců: za kamenem se nakreslí alchymistické znamení, krystal nasaje zvolenou surovinu, zabarví se, vybuchne a vyvrhne novou. Počítadla surovin se mění s jednotlivými kusy.
- Nová animace karty Poslední svého rodu: ze země vystoupí rozbité sochy předků, dědic v rudém plášti zarazí meč do země, sochy se složí a jejich duchové obnoví hrad i hradby.

## [0.12.12] – 2027-01-01

### Přidáno
- Výběr balíčku: balíček jde smazat košem na jeho dlaždici (hra se nejdřív zeptá).
- **Zamčené vzhledy:** ikony, ruby karet a prapory se odemykají. Od začátku má hráč tři ikony, jeden rub a tři prapory. Zbytek je odměna za soupeře v kampani, nebo se kupuje za zlato a krystaly. Po klepnutí na zamčený vzhled je vidět cena, nebo kde ho získat.
- Nové zprávy od přátel se ukazují jako bubliny vlevo dole, nejvýš tři pod sebou. Klepnutí otevře rozhovor na jakékoli obrazovce mimo zápas.
- Výzva příteli: balíček jde změnit přímo v okně výzvy, před odesláním i před přijetím.

### Změněno
- Hrady: poškozené podoby 29 hradů překreslené podle hradů s novými okny.
- Kampaň: srozumitelnější texty při odjezdu z Thodosu a v Ydrai; u druidů má hrdina v levé dlani znamení ᚱ místo plamene.
- Kampaň: příběh používá tvoje jméno z profilu: ve vzpomínce v Dominoru, cestou k Síni smrti, v závěru a po výhře nad Shadowbeastem.
- Únava platí ve všech módech: online, v kampani, v Super náhodném i v Roguelike. Přeskočení tahu s prázdnými balíčky už hru neukončí.
- Hrady: 29 staveb má nová okna – méně, v patrech a bez svíček na parapetech.
- Výběr módu: Constructed má nový obraz (kovárna karet, létají jiskry a hoří výheň), Roguelike ožil (hořící věž, vlající plášť, mlha, oči). Stejné živé obrazy jsou i na stránkách módů, u Super náhodného se na pozadí točí vír.
- Výběr módu: na dlaždici Kampaň hoří zelený oheň a svíčky.
- Výběr módu: dlaždice Super náhodný má nový živý vír, který se pomalu stáčí dovnitř a šlehají v něm blesky.
- Základní balíček má nově dvakrát Rekruta (místo jednoho Ogra a jednoho Magického pramene) a po jedné kartě Kamenná zeď a Pevnostní hrad (místo dvou Palisád). Rekruta má od začátku každý hráč.
- Výchozí ikona hráče je postava v kápi s runou.
- Schopnosti se odemykají postupně od úrovně 2 do úrovně 20. Koupené zůstávají.
- Nové ikony Sitri, Baal, Deathhand, Flamewaker, Efrít a Stínový bojovník a nové ruby Duše v dlaních, Brána, Dračí vejce, Lucerna a Smrtihlav. Rub Vlk je odstraněný.
- Pět základních hradů má nové obrázky a přibyl Záplatovaný hrad. Hrady se odemykají stejně jako ostatní vzhledy.

### Opraveno
- Přehrávač všech cutscén: když se mění jen text, obraz se nezačne přibližovat znovu.
- Nadpisy oken sedí na desce svisle uprostřed, i když mají háčky a čárky.
- Profil, Obchod, Nastavení a Online se za otevřeným oknem už nezmenší a neukáže se systémová lišta Androidu.
- Ruby karet se v profilu neroztahují do šířky.

## [0.12.11] – 2027-01-01

### Přidáno
- Menu: číslo na zeleném kameni u Přátel ukazuje, kolik přátel je online; čekající žádosti jsou na červeném (kameny jako u ceny karet).
- Online zápas: šest předem daných zpráv soupeři (tlačítko vedle logu) s limitem proti spamu a možností soupeře ztlumit.
- Zprávy mezi přáteli: rozhovor ze seznamu přátel, počet nepřečtených, doručení i po odpojení, souhlas s pravidly, filtr sprostých slov, nahlášení správci.
- Karta Krysař (legendární, 8 chaosu): vyber, jestli vybuchnou všechny Zamořené krysy v soupeřově ruce a balíku (každá -4 hrad a -4 hradby), nebo mu jich 5 zamícháš do balíku.

### Změněno
- Kampaň: české texty mezi souboji, před nimi a po nich i epilog přepsané do delších a plynulejších vět. Dlouhé texty jsou rozdělené na víc stránek se stejným obrazem, i v angličtině.
- Výzva mezi přáteli nedává zkušenosti ani zlato a nepočítá se do úkolů a statistik.
- Profil: jméno je menší a vždy na jednom řádku.
- Boj: menší tři čárky na tlačítku menu.

## [0.12.10] – 2027-01-01

### Přidáno
- Při prvním spuštění je nutné přihlásit se účtem Google. Stačí jednou, pak jde hrát i bez internetu.

### Změněno
- Server: složka `/opt/darkmage-server` a služba `darkmage-lobby` místo starého názvu Termiti; `setup.sh` data přesune sám.

### Opraveno
- Server: knihovna `ws` 8.23.4 opravuje chyby, přes které šel server na dálku shodit.

## [0.12.9] – 2027-01-01

### Přidáno
- Server: `server/zaloha.sh` kopíruje data hráčů každých 5 minut na záložní server, hlídá výpadek hlavního a umí převzít provoz i vrátit ho zpátky (návod ve `wiki/systems/server-backup.md`).

### Změněno
- Online hra, žebříček, čas úkolů i hlášení pádů jdou šifrovaně přes `darkmage-game.duckdns.org` (https/wss). Vydaná verze nešifrované spojení vůbec nedovolí; starší verze hrají dál přes port 8765.
- Zahození karty tažením: pruh u kraje obrazovky je o čtvrtinu užší, aby se karta nezahodila omylem.
- Kletby, které oslabují útoky (Ochromení, Rozbahněná cesta a karty bossů), píšou „sníží způsobené poškození o 3“ místo „poškození −3“. Vypadalo to, že kletba sama zraňuje.

### Opraveno
- V úrovni ruky se karta zahodila už kousek vedle vějíře. Hranice je teď stejná po celé výšce obrazovky.
- Nápověda při tažení karty se psala dole přes počet karet, kde ji zakrývala ruka. Teď je na destičce u tažené karty.
- Popis trvalé aury: „platí, dokud ji někdo nezruší“ (dřív chybně „nikdo“).
- Mapa kampaně: ve vodě mezi Thodosem a Ydrai svítily zelené hranaté fleky (zbytky světla cesty pod hýbající se vodou).
- Mapa kampaně na tabletu a užších telefonech: malba i ztmavení okrajů jsou přes celou obrazovku, dřív ztmavení končilo na hraně herního rámu.

## [0.12.8] – 2026-12-31

### Přidáno
- **Přátelé.** Tlačítko v síni soubojů otevře seznam přátel: kdo je online, kdo právě hraje a kdy tu byl kdo naposledy. Přítele přidáš jeho kódem, nebo po zápase tlačítkem na výsledku; druhý hráč to musí potvrdit. Přítele jde odebrat nebo zablokovat.
- **Výzvy.** Přítele, který je online, můžeš vyzvat na zápas (Constructed i Super náhodný). Výzva mu dojde i do hlavního menu a platí 30 sekund. Přátelský zápas nemění rating a odměna je stejná jako za hru proti AI. Po zápase jde soupeře vyzvat znovu.
- Server: `server/game/Friends.js` a druhé spojení pro seznam přátel (zprávy `FRIENDS_JOIN`, `FRIEND`, `INVITE`…). Vyžaduje nasazení serveru.
- Hlavní menu: tlačítko **Přátelé** vlevo od Nastavení, červený odznak ukazuje počet žádostí.
- Kampaň, vylekaný Goblin Lapka: opravené ruce (pět prstů) a lžíce ve vzduchu.
- Kampaň, Domobrana: klidnější uvěřitelný obličej v obou obrazech, stejný jako na portrétu, a k němu upravené věty.
- Stránky serveru (žebříček, sezóny, správa, záznamy her, pády) mají vzhled hry: rámy, písmo a obrázky hráčů. Fungují i na mobilu.
- Server: `server/tls.sh` zapne šifrované připojení (Caddy, adresa `darkmage-game.duckdns.org`). Hra zatím používá starou adresu.

### Opraveno
- Když server odmítne vstup do fronty (třeba kvůli balíčku), síň soubojů ukáže důvod.

## [0.12.7] – 2026-12-31

### Přidáno
- Přezdívku jde kdykoli změnit v profilu (tužka u jména). Při další online hře ji uvidí i ostatní.
- Každý účet má pevný kód hráče, třeba #4821. Je vidět v profilu a v žebříčku a nemění se.

### Změněno
- Stejnou přezdívku může mít víc hráčů; hodnocení a bany patří k účtu, ne ke jménu.
- Server nepustí do online hry sprosté přezdívky.

### Opraveno
- Stejný účet na dvou zařízeních: online zůstane to, které se připojilo později, a první se dozví proč. Dřív by se vyhazovala dokola.

## [0.12.6] – 2026-12-31

### Změněno
- Online multiplayer jde spustit jen po přihlášení účtem Google. Offline hra přihlášení nepotřebuje.
- Server ověřuje účet přímo u Googlu. Hodnocení a bany patří k účtu, takže přežijí nový telefon; dosavadní hodnocení se převede při prvním přihlášení.
- Výběr mezi postupem v telefonu a zálohou ukazuje každý postup ve vlastním okně: portrét, úroveň, zlato, získané karty a postup kampaní. Tlačítko je přímo pod postupem, kterého se týká.
- Na novém telefonu má okno nadpis „Našli jsme tvůj postup“ a upozorní, že nový začátek zálohu přepíše.

## [0.12.5] – 2026-12-31

### Přidáno
- Přihlášení k Play Games a záloha postupu do účtu Google (jen ve verzi z Google Play). Zálohuje se profil, karty, balíčky, úkoly, kampaň a rozehraný roguelike. Když se záloha liší od telefonu, hráč si vybere, který postup chce. Hrát jde dál i bez přihlášení a bez internetu.
- V nastavení je stav zálohy a tlačítko pro přihlášení nebo zálohování.

### Změněno
- Flamewaker je mocný démon z lávy uvnitř sopky: nová profilovka, tři nové obrazy i texty. Sinister mu na volání o pomoc odpoví naštvaně.
- Corpsemaker místo hraček sešívá z mrtvol obří zrůdy, Soulreaper jí duše padlých a Deathhand pravou rukou mění v popel vše, čeho se dotkne. Blackhand pozná bratrovu rukavici. Vše s novými obrazy.
- Abaddon má novou profilovku a obrazy v pekelné krajině. Po jeho porážce Rahovarth vypráví o sobě a Sinisterovi.
- Stínový Lord v Drakharu je pán stínů z pekla: černý kostlivec v kožené zbroji s mečem a štítem. Má novou profilovku, tři nové obrazy, popisek i hlášky.
- Pekelná brána tě pustí díky temné moci, kterou v sobě neseš. Ledový orb tě chrání před lávou na cestě k ní.
- Stavba s krystalem je obrovská jako na mapě světa a Tarkanova prosba má dvě stránky.
- Kerning: příšery v kanálech zesílily spojením Sinisterovy moci a drogy, kterou lidé vylévali při raziích. Hnilák je v opravdové městské stoce.
- Tarkan už ví, že jeho bratr zemřel, protože to cítil.
- Na mapě světa přibyl Infernalův most přes lávu a Baalův stánek.

### Odstraněno
- Tlačítko Pravidla na stránkách módů Constructed, Super náhodný a Roguelike.
- Lucifer z Gehenny.

### Opraveno
- Infernal, Sinister na trůnu, duchové bratrů, Plaguemaster a Jeskynní netvor mají správné proporce a prsty.
- Přízrak v Drakharu má hlavu ve správné velikosti a při nástupu zavřenou tlamu.
- Seth v Komnatách zla má na všech obrazech holou lebku a černý meč.

## [0.12.4] – 2026-12-31

### Přidáno
- Mapa světa: v Gehenně stojí Vševidoucí oko a ze země trčí velké čedičové trny.
- Mapu světa jde přiblížit dvěma prsty až na dvojnásobek.
- Nové obrázky lokací, které odpovídají tomu, jak místa vypadají na mapě.
- Mapa světa žije: hýbe se sama malba – moře, láva, plyn nad Kerningem, mraky, plameny, stromy, obilí, praporky i lodě. K tomu se točí mlýny, kouří komíny a krouží racci a havrani.
- Dominor na mapě má poprašek sněhu a na nejvyšší věži balistu.
- Kampaň má širokou malovanou mapu světa, která se posouvá do stran: nedobyté lokace zakrývá mlha a po výhře se cesta dokreslí k další. Vlastní mapu má i Jiná dimenze.

### Změněno
- Obrazy příběhu odpovídají mapě světa: Dominor, Drakhar, Thodos z lodi, Draunn, Kerning i Síň smrti v závěru. U Ydrai přibyl na mapu obelisk, u kterého padla Draga.
- Příběh: v úvodu na Thodosu je hned jasné, že na pláži ležíš ty, a i další scény kampaně tě přímo oslovují.
- Domky ve městech na mapě světa mají rovné vchody, okna i střechy.
- Přes třicet obrazů příběhu je opravených, aby seděly k textu i k sousedním obrazům.
- Kampaň: hlavní boss je teď v každé lokaci nejtěžší. Někteří obyčejní soupeři jsou slabší a bossové od Mrazivé pustiny dál silnější.
- Mistr hraje o něco lépe, má novou síť z dalšího tréninku.
- Souboje za pekelnou bránou se odehrávají v podzemí: jeskyně s lávopády a Sinisterův trůn v zelené jeskyni.
- Portál do Exatramu na hřbitově je větší a zarostlý popínavou rostlinou.
- První goblini v kampani méně kradou magii.
- Kampaň: do pekla se vchází stavbou se zeleným krystalem a čtyřmi drápy, stejnou jako na mapě. Scéna má nové obrazy i text.
- Otrávený šíp a Strážní oheň patří mezi základní karty, má je každý hráč hned.
- Balíček Začátečník: místo dvou Mobilizací dva Zoufalé žoldy.
- Mapa kampaně: přibyla místa z příběhu (kostelík a jeskyně na Thodosu, Měsíční studna a katakomby v lese, důl a orčí tábor u Dominoru, puklina v Draunnu, tábor odboje v Gehenně a další). Portál do Exatramu je schovaný za hřbitovem a Síň smrti má vrata ve skále.
- Příběh: démoni chtějí udělat peklo z celého světa, protože už v nikom nepoznají čistou duši a chtějí vyhladit všechno zlo.
- Závěr kampaně: nový obraz proměny v Temného pána a širší obraz u Sinisterova těla. Text u něj je nahoře a na dva kroky, takže tělo nezakrývá.

### Opraveno
- Obrazy příběhu: znamení v dlani je všude stejně otočené a hrdina má v síti Rybáře správné nohy. Goblin Král má na všech obrazech stejnou nohu. Z rituální mísy se kouří na všech obrazech.
- Kampaň od Drakharu do konce: texty lépe sedí k obrázkům a k sobě navzájem.
- Angličtina: sedmi soupeřům v kampani chyběly věty pod obrázky.
- Mapa světa: domky ve městech mají rovné dveře a okna.
- Kampaň: znamení má hrdina ve všech obrazech v levé dlani, ruka u Kněze a u druidů je přemalovaná a nejstarší druid pořádně drží hůl.

## [0.12.3] – 2026-12-30

### Přidáno
- Kampaň je lehčí: první třetina se dá projít i se startovním balíčkem, od Draunnu obtížnost plynule roste.
- Kampaň: soupeři hrají karty, které k nim patří – vesničané z Thodosu už neposílají gobliny a ogry, kněz má svatyni a kapli, Hlavu hydry nemá nikdo.
- Balíček Začátečník: místo 2× Průzkumník, 1× Rychlý útok a 1× Bojová taktika má 2× Strážní oheň a 2× Otrávený šíp. Kdo si ho neupravil, dostane nové složení sám.
- Kampaň: nová obrazovka prohry – výhled přes trosky tvého hradu na bojiště a hrad soupeře v tom stavu, v jakém bitvu skončil.
- Kampaň: po posledním soupeři lokace svítí tlačítko Další lokace; starý obraz se propálí a pod ním se ukáže nové místo s názvem kapitoly.
- Kampaň: desítky oprav obrazů a textů od Thodosu po Dominor podle průchodu cutscénami (runa v dlani, Kukudráp, Strážce orbu, Lich, Okultistka, Mrazivý démon).
- Profil → Debug: tlačítko, které projde všechny cutscény kampaně i texty před bojem a po něm, s číslem a jménem obrazu.
- Kampaň: všech 29 nových bojišť se hýbe – ohně, kouř, mlha, sníh, déšť, vlny, vodopády, tráva, ptáci a občasné blesky.
- Příběh: na cestu zpátky v čase jsou potřeba dvoje hodiny a Tarkan má jen jedny; o bratrově smrti se dozví už uprostřed Kerningu; princ před smrtí dostane Sethův vzkaz.
- Kampaň: opravené chyby v 15 obrazech příběhu (skřet se třemi rukama, Goblin Král bez rukou, dvojitý démon u Dragy, špatná Tarkanova hůl a další) a 28 nejasných míst v textech.
- Kampaň: přemalovaná Bashova ruka se smaragdem.
- Kampaň: karta hlavního soupeře v lokaci už nemá štítek BOSS, pozná se podle legendárního rámu.
- Kampaň: Goblin Král má i na kartě v lokaci trůn z kormidla a jen jednu botu; Lucifer má všude stejnou korunu; menší náhrobky na bojišti rituálu.
- Příběh: opravené díry a nejasné věty podle další nezávislé kontroly; Mistr už nezvažuje stejnou kartu dvakrát.
- Příběh kampaně: nová scéna s Tarkanem uprostřed Drakharu a stopa k Sinisterovu tajemství v Komnatách zla.
- Kampaň: obrazovka po prohře ukazuje hlášku soupeře, čím bitva skončila, v kolikátém kole a jak vysoké byly oba hrady.
- Kampaň: každý soupeř má hrad, prapor a rub karet podle toho, kdo je a kde se bojuje. V souboji sám se sebou má soupeř tvůj hrad.
- Kampaň: 14 nových bojišť v měřítku hradů a přes 40 opravených obrazů příběhu, nová scéna s Dragou a démonem.
- Kampaň: srozumitelnější texty tam, kde nebylo jasné, kdo mluví.
- Příběh kampaně: všechny lokace, soupeři, epilog i hlášky v boji přepsané srozumitelně, česky i anglicky.
- Příběh kampaně: je jasné, o co jde démonům, Sinisterovi, Tarkanovi a Rahovarthovi.
- Kampaň: opravené obrazy Goblin Krále a Domobrany; obraz po výhře se už neukazuje před opakovaným bojem.
- Kampaň: texty před bojem a po něm se vejdou celé, bez posouvání.
- Thodos: Bash, Domobrana a Kněz mají vlastní hrady, goblini a Bash nová bojiště; opravené obrazy rukou a odplutí.
- Kampaň: srozumitelnější příběh na Thodosu, nové popisky všech soupeřů a text scén už nezakrývá obraz.
- Soupeř Mistr má nově naučenou síť a zná i nejnovější karty.
- Kampaň: linka se ztraceným jménem hrdiny, Dragin dopis má v příběhu roli, dvě nové stránky meziher (Tarkanův stůl, Erwin čte dopis) a nové texty po dvanácti soubojích.
- **Kampaň – příběh po třetím kole kritiky:** asi 70 srozumitelnějších textů v češtině i angličtině, 28 nových hlášek v boji, jasnější konec a 24 přemalovaných scén.
- **Temný les:** nové texty Impa a Nightmara, Nekromancer s rukou na tváři, Damien přeměňuje zem; Prorok teď vidí budoucnost.
- Ostrov Thodos má nový příběh: goblini tě okradou, vesnice tě pošle pro ukradenou zlatou mísu a teprve potom na Bashe. S Rybářem už se nebojuje.
- Thodos má dvě nová bojiště: pobřeží vraků a přístavní město.
- Roguelike má vlastní úvodní obrazovku s vysvětlením pravidel. Otazníky u Kampaně a Roguelike zmizely.
- Každá lokace kampaně má vlastní úvod v obrazech. Dřív začínala rovnou soubojem.
- Střední část příběhu na sebe navazuje: z Drakharu vede stopa do Komnat zla, odtud k odboji pod Gehennou a teprve tam potkáš Rahovartha.
- Ledový orb má v příběhu význam, v Drakharu zjistíš, jaký byl Sinister ve škole, a portál k Shadowbeastovi otevřel Tarkan.
- Kerning je kratší: zmizely Krvelačná piraňa, Topivec a Leviatan.
- Ostrov Thodos, Temný les, důl Ledového orbu, zamrzlá poušť, zlatý důl orků, Komnaty zla, Sinisterův trůnní sál a Síň smrti mají nová bojiště a kampaň má v menu nový obraz.
- Prorok na konci Kerningu vypráví, jak vzniklo peklo.
- V Mrazivé pustině najdeš nedoručený dopis od Dragy.
- Příběh kampaně je souvislejší: víc důvodů k soubojům a silnější závěr.
- V každé lokaci kampaně je tlačítko Příběh, které znovu přehraje, co se v ní zatím stalo.
- Nová kampaň: desítky nepřátel v devíti lokacích (Ostrov Thodos, Temný les, Mrazivá pustina, Dominor, Draunn, Drakhar, Komnaty zla, Gehenna a Za pekelnou bránou) s novým příběhem od ztroskotání až po trůn. A možná to za pekelnou bránou nekončí. Postup v kampani začíná od začátku.
- Komiksové scénky u desítek nepřátel a mezihry mezi lokacemi. Znovu si je pustíš v úvodu před bojem a tlačítkem Příběh na mapě.
- Bojiště: hradby jsou o čtvrtinu větší, na začátku hry ještě výraznější a poškozují se rovnoměrněji, počítadla hradu a hradby jsou bez ikonek, tlačítko konce tahu už neukazuje číslo kola a nápis má uprostřed.
- Každé místo v kampani má vlastní bojiště: Temný les, katakomby, zmrzlé jezero, dvůr orků, síně Dominoru a Drakharu, Komnaty zla, peklo i trůnní sál.
- Výzva po dohrání kampaně: za portálem do jiné dimenze čeká Shadowbeast. Má dvě fáze a nejvyšší odměnu v kampani.
- Kasadya má druhou fázi: když jí srazíš hrad, její akolyté ji zvednou a boj pokračuje. Vstane s novým hradem, silnější a bez kleteb.
- Soupeři v kampani mluví i během boje: na začátku, po velké ráně, při své speciální kartě a když padnou.
- Bossové kampaně mají vlastní karty, které jinde nezískáš. V boji jim je ale můžeš ukrást nebo zkopírovat.
- Nová legendární karta Poslední svého rodu (8 kamene): pokud v balíčku nemáš dvě stejné karty, nastaví tvůj hrad i hradby na počáteční hodnoty. Počítá se balíček, ze kterého právě lížeš.
- Soupeř Mistr v offline hrách: mnohem silnější umělá inteligence, která promýšlí tahy dopředu.

### Opraveno
- Postavy v kampani vypadají ve scénkách stejně jako na své kartě: přemalováno přes sto obrazů.
- Příběh kampaně prošel kontrolou lokaci po lokaci, takže na sebe místa a postavy lépe navazují.
- Karta posledního soupeře v Síni smrti už předem neprozradí, kdo na tebe čeká.
- Hrad Citadely, goblinský tábor a Ledový hrad stojí bránou k bojišti, ne od něj.
- Tabulka s výsledkem boje v kampani se už neposouvá.
- Tlačítko Bojuj v kampani má zase velký a čitelný nápis.
- Druhé zahození v kole: karta přetažená ke kraji obrazovky se vrátí do ruky. Dřív se nad úrovní karet omylem zahrála.
- Archmág: když ho zahraješ hned po jiné kartě, nejdřív doletí líznuté karty a až potom zlevní celá ruka. Dřív animace zlevnění proběhla před líznutím.
- Archmág: cena každé karty v ruce se změní až ve chvíli, kdy do ní uhodí modrý blesk, ne už před ním.
- Online: když ti na konci zápasu vypadne spojení nebo appku zavřeš, po návratu do 4 minut hned uvidíš výsledek. Dřív se na chvíli ukázalo mrtvé bojiště a výsledek se mohl ztratit.
- Online: odměna, statistiky a questy za jeden zápas se připíšou jen jednou, i když výsledek přijde víckrát.

### Změněno
- Příběh kampaně prošel celkovou kontrolou: děj na sebe líp navazuje a postavy vysvětlí, kdo je kdo.
- Bossové v boji mluví běžným písmem místo samých velkých písmen.
- Tarkan má kouzelnou hůl a několik obrazů příběhu je překreslených.
- Pijavice v boji vypadá jako na kartě: modrý přízrak s runami, který připlave k hradu a zakousne se.
- Hra je o víc než polovinu menší. Obrázky a zvuky mají úspornější formát.
- Obří pavouk má nový obrázek bez světlého obrysu.

## [0.12.2] – 2026-12-26

### Přidáno
- Únava (zkouška, jen offline Constructed): z prázdného balíčku si dál lížeš, ale místo karty přiletí Únava a ubere hradu 2, pak 4, 6… Rozpadne se na černý kouř a z něj hrad probodne černý meč. Hradby ani Neprůrazná magie ji nezastaví. Prázdný balíček ukazuje, kolik ubere příští líznutí.
- Devět nových druhů denních questů: útočné, stavební, magické, chaos a combo karty, doly, stavění hradu a hradeb, dohrané zápasy a výhry v roguelike.

### Změněno
- Denní questy mají v profilu vlastní záložku a jsou to tři karty s malbou vedle sebe: úkol, odměna a postup. Každý den přijde jeden quest na výhry, jeden na karty a jeden na zápas, takže se nepodobají.
- Přehled v profilu ukazuje i tvůj prapor: vlaje vpravo přes celou výšku okna.
- Mor má novou animaci: z hradu vyletí mrtvá morová krysa se zelenou stopou a o soupeřův hrad se rozprskne na sliz.
- Výměna questu se nejdřív zeptá a upozorní na ztracený postup. Vždy přijde jiný druh.
- Splněný quest, který si nevyzvedneš, se další den vyplatí sám.
- Offline Constructed už nekončí porovnáním hradů, když oběma dojdou karty; vyšší hrad rozhoduje jen po 60. kole.
- Rozhodnutí: čas na výběr je jen u tlačítka konce tahu, v okně s výběrem se už neopakuje.

### Opraveno
- Questy „zahraj karty“ a „uber hrad“ se počítají i v online zápasech, dřív jen offline.
- Questy mají správné tvary („Vyhraj 1 hru“) a nové přijdou i tehdy, když aplikace zůstane otevřená přes půlnoc.
- Online: když tvoje karta shoří kvůli Studni vědomostí soupeře, uvidíš nejdřív Studnu a až potom spálenou kartu.
- Online: karta, kterou soupeř spálil sám sobě (třeba přetažením ruky), se ukáže a zapíše do logu jako jeho, ne jako tvoje.

## [0.12.1] – 2026-12-26

### Přidáno
- Kampaň a roguelike: klepnutím na portrét soupeře se otevře okno s jeho jménem, praporem a popisem, v kampani i s příběhem.

### Změněno
- Tvorba balíčku: číslo strany je v pravém dolním rohu alba pod šipkou, hledání je díky tomu širší.
- Bojiště: log otevírá tlačítko s knihou a čárky na tlačítku menu jsou větší.
- Bojiště: soupeři kampaně a roguelike mají pod portrétem krátké jméno, které se vejde celé; dlouhé přezdívky hráčů se zmenší.
- Kampaň: u poraženého soupeře se na kartě už neukazuje odměna, dává se jen za první výhru.
- Bojiště: kartu jde zahodit odtažením ke kraji obrazovky v kterékoli výšce, ne jen vedle ruky.
- Krvavý měsíc: měsíc po úderu nezapadá, rozplyne se nahoře, a při spuštění aury se tam rovnou rozsvítí.
- Odstřelovač: text říká, že hrad poškodí podruhé, a při splněné podmínce opravdu vystřelí dvakrát (animace i zvuk). Efekt je stejný.

### Opraveno
- Lichovi kostlivci už neběží na hrad pozadu.

## [0.12.0] – 2026-12-25

### Přidáno
- Velký náhled karty ve hře ukazuje vlevo i kartu, kterou vytváří (Hydra, Prastarý kolos, Lich…).
- **Nové hlavní menu**: Temný mág v gotické síni, za ním se pomalu otáčí runové kolo, nad dlaněmi se vznášejí ohnivé koule a po stranách hoří koše. U podlahy se válí tmavá fialovošedá mlha. Obchod a Nastavení jsou v dolních rozích, Konec zmizel.
- **Výběr módu** jako čtyři velké dlaždice: Kampaň, Constructed, Super náhodný a Roguelike. Obrazy na nich jemně žijí.
- **Stránka módu** pro Constructed a Super náhodný: startovní hrad, hradby a cíl na první pohled, podrobná pravidla pod tlačítkem. V Constructed rovnou vybereš balíček: listuj šipkami nebo tažením, klepnutím na karty otevřeš přehled všech balíčků.
- **Kampaň** má nový vzhled: lokace jsou široké obrazy, mezi kterými listuješ tažením do stran (ta na řadě žhne, zamčená je vyhaslá), za soupeři a výsledkem boje je krajina dané lokace a karty soupeřů jsou větší. Otevírá se bez seknutí.
- **Roguelike, odměna po výhře**: balíček vpravo má stejný bronzový rám jako v Tvorbě balíčku, nabízené karty jsou větší a leží přímo na kůži, nadpis je na kované desce. Bonus za bosse se vejde bez posouvání.
- Zpět je v obchodu, profilu, nastavení, žebříčku, Síni soubojů, kampani i ve výběru módu vlevo nahoře; zlato, drahokamy a prach vidíš v profilu a v obchodu vpravo nahoře.
- Praporečník, Lovec duší, Sinister, Válečný kněz a Bořitel svatyní už při zahrání nemají navíc obecný zvuk seku.
- Počet karet v ruce je vidět i dole uprostřed pod kartami.
- Cena karet v seznamu balíčku je na stejném kameni jako na kartách; nadpisy statistik mají tmavý obrys.
- **Síň soubojů** nahradila online lobby: dvě brány vedle sebe (vlastní balíček a super náhodný), mezi nimi tvoje hodnocení a posledních pět výsledků. Hledání i nalezení soupeře se odehraje ve stejné síni. Poslední výsledky se počítají od této verze.
- Podržením ikony, hradu, rubu nebo praporu v profilu (Vzhled) se obrázek zvětší přes celou obrazovku.
- Kampaň má souvislý příběh od prologu až po epilog. Každý soupeř má úvod před bojem a dohru po výhře; prolog se ukáže při prvním vstupu do kampaně a tlačítkem „Příběh“ se dá pustit znovu.
- Nová, šestá lokace kampaně **Gehenna**: Hrdlořez, Lycosa, Král zombií, Deathhand, Kasadya, Shadowsoul, Flamewaker, Rahovarth, Sitri a na konci Sinister. Má vlastní hrad, hradbu, bojiště, rub karet a prapor.
- Nástup bosse před bojem: portrét, zkřížené zbraně, jméno a živel podle lokace. Klepnutím se přeskočí.
- Lokace i soupeři na kartách kampaně jemně žijí: ohně a oči pomalu pohasínají a rozhořívají se, stoupají jiskry.
- Osm nových profilovek s bossy Gehenny: Sinister, Sitri, Lycosa, Shadowsoul, Deathhand, Flamewaker, Kasadya a Král zombií.
- Všech 60 profilovek je animovaných.
- Hrady mají živé pochodně u bran a skutečně hoří i svíčky, koše a výhně, které byly dosud jen namalované. Při poničení hradu zhasnou.
- Velký náhled karty (ve hře i v tvorbě balíčku) vysvětluje klíčová slova, která karta má: Combo, Rozhodnutí, Aura, Kletba, Toto kolo, Cena X, Past a Zahození.
- Klepnutím na odhazovací balíček se vrchní karta ukáže velká, šipkami jde listovat staršími.
- Všech 30 rubů karet je živých, v profilu i v bitvě: dračí oko se rozhlíží a mrká, havran mává křídly, v hodinách se sype písek, runové kruhy se otáčejí.
- Prapory vlají i v profilu.
- Kliknutí při stisku „Ukončit tah“.
- S kódem balíčku se přenese i jeho název.

### Změněno
- Šablona Hydra: Lich místo Opevnění (posiluje kostlivce, kterých balíček vytváří hodně).
- Výměna karet na začátku hry: karty jsou svisle uprostřed mezi nadpisem a tlačítky.
- Názvy šablon balíčků už nemají na začátku emoji; zmizí i z balíčků, které se podle šablony pojmenovaly dřív.
- Tvorba balíčku: filtry (surovina, doly, vzácnost, cena, jen moje karty) se rozbalí tlačítkem Filtry, které ukazuje, kolik jich je zapnutých. Spodní lišta zmizela, karty jsou větší a mají mezi řadami víc místa.
- Tvorba balíčku: balíček se přejmenuje tužkou u jména ve výběru balíčků. Složení balíčku a mana křivka mají větší, vystředěné písmo a počet karet je pod nadpisem.
- Neprůrazná magie má na kartě napsané „Aura (1)“ a „Nelze prodloužit“, pravidla se nemění.
- Mor má novou animaci: v patě hradu praskne zeď a z díry se vyhrnou krysy se zelenou mlhou.
- Výsledek souboje v kampani má stejnou desku jako úvod před bojem, jen zrcadlově: vlevo příběh a odměna, vpravo velký portrét. Poražený soupeř zešedne a přes portrét se mu vypálí ohnivý šrám.
- Tvorba balíčku: kroužek s cenou v seznamu karet má barvu suroviny, kterou karta stojí.
- Čísla a počty (30/30 v balíčku, stránky, ceny, počty ve výpravě, žebříček, historie) mají stejné písmo jako zbytek hry. Ceny na kartách jsou větší a tučnější.
- Demoralizace má nový zvuk: klesající válečný roh.
- Kamenická huť: krumpáč seká do kamenného kvádru, při zahrání i každé kolo.
- Profil, záložka Vzhled: ikona, hrad, rub karet a prapor jsou ve sloupci vlevo i s náhledem toho, co máš nasazené.
- Mulligan je bez vysvětlujícího textu nad kartami.
- Démon drží ohnivou kouli v rukou po celý nápřah a pustí ji, až když je má natažené; jeho smích sedí na řev.
- Kovárna: kladívko teď opravdu buší do kovadliny se žhavou čepelí, při zahrání i každé kolo.
- Krvácení: dýka a krev jsou o polovinu menší.
- Kampaň: Gehenna má temně fialovou kartu, Temná citadela černou. Sinister na trůnu v závěru příběhu je namalovaný znovu, realističtěji.
- Karta, kterou soupeř právě zahrál, se už neukazuje v jeho ruce. V online hře se místo toho vysune rub karty, které se soupeř zrovna dotýká nebo ji táhne (až po nasazení nového serveru).
- Shadowsoul má nový portrét v kampani i jako profilovka.
- Lich hledí na soupeře a mává na něj správnou rukou.
- Výchozí síla vibrací je 70 % (dřív 35 %).
- **Devatenáct karet má vlastní animaci podle svého obrázku.**
  - *Sinister*: z tmy vystoupí postava v kápi, krystal nad její hlavou pije rudé blesky, pod hradem vyrostou a roztříští se krystalové hroty a nakonec vyletí tři kletby.
  - *Lich*: vyroste z duchovního ohně, vyvolá tři kostlivce a pošle je na hrad i s ohnivou koulí.
  - *Prastarý kolos*: ze země se vynoří sedící kamenný obr, rozsvítí se mu oči a vlna zvedne hrad i hradby.
  - *Archmág*: čaroděj v prstenci modrého ohně přivolá do hole blesk.
  - *Anarchie*: hořící trůn se převrátí a vysypou se z něj mince. *Prázdná mysl*: žhnoucí mozek vtáhne tři karty.
  - *Nedobytná pevnost*: hrad i hradba zesílí kamenem a před ně dopadne štít s erbem. *Katedrála*: barevné paprsky z gotické rozety.
  - *Chaotická krize*: fialové blesky vypálí do dolů runy. *Velká sabotáž*: na dolech vybuchnou sudy s prachem.
  - *Válečný kněz*, *Ogr* (palici vede zpoza hlavy vrchem až na zem), *Berserk*, *Válečný sekyrník* a *Nájezd*: na hrad zaútočí přímo postavy z obrázků.
  - *Prokletý idol* chrlí kletbu z tlamy, *Skrytá bomba* se rozdělí na tři a *Krvácení* zabodne do zdi dýku.
- Temný Lučištník a goblin lučištník střílejí Otrávenými šípy.

### Opraveno
- Výběr balíčku: štítek „aktivní“ už nepřekrývá delší název a systémové Zpět zavře jen otevřené okno (výběr, detail karty, šablony…), ne celou tvorbu balíčku.
- Online: soupeřova karta je vidět, i když ji má zvětšenou v ruce; když ji chce zahrát, drží ji vedle odhazovací hromádky, a když ji chce zahodit, drží ji z druhé strany hromádky s křížkem. (Vyžaduje nový server.)
- Zahraná i zahozená karta soupeře letí z jeho ruky na hromádku a cestou se otočí lícem (online i offline).
- Online: vstup do lobby sám pozná rozehranou hru a vrátí tě do ní se správným soupeřem, i po zavření a novém spuštění hry. (Vyžaduje nový server.)
- Online: když soupeř vypadne, hraješ dál a žádné okno ti nezakrývá bojiště. Běží mu jeho tah i časová rezerva, a když je nestihne, tah propadne; další už mají jen 15 sekund, a po čtvrtém promeškaném se mu rozpadne hrad a vyhráváš. Jakmile se vrátí a zahraje, má zase plný čas. (Vyžaduje nový server.)
- Online: appka se vrací do hry až tři minuty (dřív to po půl minutě vzdala), první pokus udělá hned a výpadek pozná do 20 sekund. Po výpadku v lobby nebo ve frontě se připojí sama a hledá dál.
- Online: zavření hry ze seznamu aplikací už není okamžitá prohra, dokud zápas běží, můžeš se vrátit.
- Online: hrad v Constructed má už při výměně karet 50, dřív na začátku hry „dorostl“ ze 30.
- Zahazování tažením jde jen do stran. Karta stažená dolů se vrátí do ruky, takže ji při vracení nezahodíš omylem.
- Hlášky o připojení mají stejné písmo jako zbytek hry.
- Informace o hráči a soupeři (úvod zápasu i klepnutí na portrét) mají nové souměrné rozvržení: nahoře portrét, jméno a úroveň, uprostřed prapor a výsledky po jeho stranách.
- Online: po návratu z výpadku se vždy ukážou karty i odpočet. Dřív mohl hráč na tahu zůstat s prázdnou rukou a bez času, i když soupeř viděl, jak mu čas ubíhá.
- Aktuální číslo u Živé hradby stojí hned za útokem, ne až za Zahozením.
- Rozhodnutí: karty s proměnlivou hodnotou (Nekromant, Živá hradba, Momentum, cena X) ukazují v závorce aktuální číslo stejně jako v ruce.
- Prastarý kolos: svítící oči sedí v obličeji a hýbou se s hlavou.
- Soupeř řízený počítačem počká, až mu líznutá karta doletí do ruky, a teprve pak zahraje.
- Skrytá bomba: bomby v animaci padají do soupeřova balíčku, ne do ruky.
- Plná ruka: vybraná karta z Rozhodnutí, která se do ruky nevejde, jde vždy do odkládacího balíčku, online i offline stejně. Dřív se v některých případech ztratila (online až po nasazení nového serveru).
- Online: když mi karta soupeře spálí nebo ukradne karty z ruky, nejdřív se ukáže ta karta a teprve potom ztráta. Dřív to bylo obráceně.
- Online: po výpadku na samém konci zápasu se výsledek doručí i po návratu do hry.
- Online: hráč, který zápas vzdal nebo odešel, se do něj už sám nevrací; hláška o odpojení soupeře nezůstává viset do další hry.
- Klon, Zrcadlo a Měňavec se počítají do Momenta podle toho, co opravdu zahrály. Vylosovaný Měňavec se promění hned, i po rozhodnutí nebo zahození.
- Vzpomínka při plné ruce kartu nezničí, vrátí ji na odkládací balíček.
- Bomby líznuté efektem zahození vybuchnou a rozhodnutá hra skončí hned.
- Tutoriál nezůstane zapnutý v další hře; rozehraná výprava se po výhře smaže, až když je vyzvednutá odměna.
- Server nespadne na chybně zadané adrese.

## [0.11.3] – 2026-12-24

### Přidáno
- 8 krvavých praporů: Zkřížené sekyry, Meč, Krvavá ruka, Katova sekyra, Krvavý pohár, Tři meče, Krvavý meč a Umrlčí hlava.
- 3 profilovky ve stylu kata, každá v jedné barvě: pytlový zabiják, zakuklenec a démonická maska.
- Přes polovinu profilovek (30) se jemně hýbe, vždy jen jedna část obrázku: plameny a svíčky se vlní, oči, runy a láva žhnou, drakovi stoupá kouř z nozdry, od havrana klesá fialová mlha a po katově sekeře, žabí koruně a krystalech občas přejede odlesk.
- Nová karta **Obří pavouk** (4 útok, epická): zaútočí za 9, proti prokletému soupeři za dalších 7. Zahození: zamíchej kletbu do balíčku.
- Nová karta **Pavoučí síť** (2 útok, epická): zaútočí za 4 a sešle kletbu (2) – soupeř zahraje jen 1 kartu za tah, i když má Combo. Může ji seslat i náhodná kletba.
- Log ukazuje, co karta způsobila: seslané kletby (Sinister), kletby z Prokleté brány a náhodné aury. Karty získané do ruky (Temný kodex) vidí jen jejich majitel.
- 6 nových praporů (Pavouk, Blesk, Kanec, Přesýpací hodiny, Sněhová vločka, Škorpion) a 6 profilovek (kočka, ropucha s korunkou, šašek, krystaly, lich, pavouk).

### Změněno
- **Bořitel svatyní** bije v animaci válečným kladivem z obrázku karty místo zednické paličky.
- **Bořitel svatyní** má Combo.
- Multiplayer (připojování, lobby, hledání soupeře, chyba) je v desce jako Profil a Žebříček.
- **Temný mág** má novou, nejdelší animaci ve hře: obloha potemní do fialova, mág se zhmotní z trhliny před hradem, pálí obsidián, oheň a temnou energii, všechno zakončí paprskem a zase zmizí.
- **Démon** má novou animaci: démon z obrázku karty vyroste z trhliny před hradem se zaťatými pěstmi, rozpřáhne se a zařve, zvedne pařáty nad hlavu a mrští na hrad kouli pekelného ohně.
- **Profilovky:** mág a viking mají skutečně hořící oheň s jiskrami, z lebek stoupá kouř, na hradech se rozsvěcují a zhasínají okna a do bouřkového hradu občas uhodí blesk.
- **Prapory:** znak už nezakrývá jmenovka hráče, u 21 praporů je posunutý níž.
- **Hydra:** krky se při útoku ohýbají a jejich začátky zůstávají schované v těle.
- **Krvavý měsíc**: celé pozadí zrudne, za hrady vyjde krvavý měsíc a jeho paprsek udeří do soupeře. Měsíc krátce vyjde i na začátku tahu, kdy aura působí.
- Nové zvuky **Sabotáže** (praskání energie, výbuch krystalu a sesuv dolu) a **Válečné rady** (rozvinutí mapy, dýka zabodnutá do stolu, posun figurek).
- Nekromant a další karty s proměnnou hodnotou mají v závorce i bonus a postih k poškození (Krvavý měsíc, Ochromení).
- Online log píše u aur a kleteb jména karet místo kódů.
- Lišta s počtem karet má vždy dvě místa pro pasivní schopnosti. Nevyužité místo je prázdný kroužek, takže počet karet zůstává na svém místě.
- Online: po skončení zápasu ukazuje okno statistik obou hráčů už nové hodnocení, výhry a prohry.
- Bouře chaosu má zvuk skutečného hromu: velká rána s duněním a prásknutí u každého blesku.

### Opraveno
- **Válečné bubny, Válečný zápal a Magický proud**: aura v posledním tahu nezmizí hned na jeho začátku, ale platí do konce tahu (odznak „0“) jako Krvavý měsíc.
- Online: po výbuchu bomby nebo po spálení karty Likvidací se do odhazovacího balíčku znovu vrátila karta, která to způsobila (Skrytá bomba, Likvidace).
- Ukončení tahu během animace: tlačítko i ruka zareagují hned. Proti počítači jde tah ukončit i při dolízávání karet, skončí hned po něm.
- Po zahrání zůstane u karty závorka s hodnotou (Nekromant, X-karty, Živá hradba) – u mých i soupeřových, ve slotu i v logu.
- Offline: poznámka o zrušené nebo ukradené auře se u AI psala k její předchozí kartě.
- Online: po konci tahu soupeři až 15 s viselo 45 s. Čekání na jeho animace teď trvá nejvýš 8 s a číslo se ukáže, až čas opravdu běží.

## [0.11.2] – 2026-12-23

### Přidáno
- Okno Změny karet: po aktualizaci tvorba balíčku ukáže, kterým kartám se změnila rarita, cena, surovina, síla, Combo nebo účinek.

### Změněno
- Počet rozebraných kopií v okně změn je na kované pečeti.
- Obranná aliance: v animaci se srazí modrý štít s věží a červený se lvem jako na obrázku karty.

### Opraveno
- Online: čas je přehlednější – kolem portrétu hráče na tahu ubývá prsten (zlatý = tah, červený = rezerva), na něm je medailonek s časem tahu a menší s hodinami pro rezervu.
- Online: čas hráče, který hraje v kole jako druhý, začínal náhodně (třeba na 39 s) a skákal. Teď každý tah začíná na 45 s a jen klesá; po konci tahu se čas hned zastaví.
- Online: mód se všude jmenuje Constructed (dřív místy Rychlý zápas).
- Online: úvodní stránka zápasu „versus“ má stejný vzhled jako nové statistiky.
- Online: nové okno statistik po klepnutí na portrét (prapor, hodnocení, poměr výher a proher, popis schopností).
- Online: tlačítko tahu ukazovalo „Konec combo“ na začátku tahu, když soupeř svůj tah přeskočil.
- Otrávený šíp sesílal kletbu Mor. Teď má vlastní kletbu s vlastním odznakem a názvem, která běží vedle Moru.
- Rozbahněná cesta sesílala kletbu Ochromení (odznak ukazoval −3 místo −2). Teď má vlastní kletbu, která běží vedle Ochromení a sčítá se s ním.
- Karty se vždy hrají tažením, ikony stavu karty jsou vlevo a bojiště je Aréna. Volby z Nastavení i klasické bojiště zmizely.
- Tlačítko „Ukončení hry“ se ukáže, jen když hra opravdu skončí (soupeř už tah přeskočil a oba balíčky jsou prázdné). Jinak je tam „Ukončit tah“. Proti AI teď hra skončí i tehdy, když přeskočí nejdřív AI a pak hráč.
- Online: Rozhodnutí u Magického žolíka a Špehování má pod nadpisem popis, dřív se tam jen opakoval nadpis.
- Po remíze ukazovala odměna nápis „Prohra“ s lebkou, teď je tam „Remíza“.
- Okno aury a kletby už dole nevysvětluje, co je aura nebo kletba.
- Svatyně má novou animaci: svatyňka vyroste před hradbami, zapálí se svíčky a krystal pošle do hradu tři světla. Vlastní animaci má i každé kolo aury.
- Okno Změny karet při posouvání měnilo výšku podle karet, které byly zrovna vidět.
- Kde jde obsah posouvat do strany (Změny karet, Rozhodnutí, spálené karty, mapa a lokace kampaně), ukazují to šipky na okraji. Lištu má i příběh před bojem, bonusy v roguelike, výsledky a detail karty.
- Hlášení o změně limitů karet se mohlo ztratit, když hráč hru zavřel dřív, než ho viděl.

## [0.11.1] – 2026-12-23

### Přidáno
- Dvě běžné karty s kletbou: Otrávený šíp (2 útoku) a Rozbahněná cesta (3 kameny).
- Sedm nových šablon balíčků: Upíři, Prokletá pevnost, Pekelný nájezd, Hydra, Lovci duší, Krysy a mor, Válečné prapory. Hraje s nimi i AI.
- Kód balíčku: ve výběru balíčku ho jde zkopírovat jako krátký text a poslat, nebo cizí kód vložit. Karty, které nemáš, se vynechají a hra je vypíše.
- Nastavení: ikona suroviny u ceny karty (když se pletou barvy rámů) a méně pohybu (bez otřesů, záblesků a pulzování).

### Změněno
- Silnější šablony Útočník, Chaos a Obránce.
- AI zvažuje, jestli se jí vyplatí zaútočit na Prokletou bránu.
- Nové zvuky zvonů: Obnova království, Chrám, Renovace, Královská obnova, Náhlá smrt, Chaos a řád a Chrám chaosu odbijí dvakrát skutečným kostelním zvonem.
- Nová ikona poháru.
- Otevírání balíčku už není výbuch: balíček pukne podél spáry, poloviny se rozestoupí, karty vyjedou ze světla mezi nimi a kusy se rozdrolí na oltář. Zvuk je tišší a bez rány. Velké světlo zůstává jen legendární kartě.
- Rarity karet: Lovec duší, Runový kameník, Kronikář věků, Věčný plamen, Skrytá bomba, Zamořené krysy a Nájezd jsou epické; Citadela, Královská obnova, Pevnost, Obranná aliance, Zásobník, Chaotický štít, Chaos a řád, Zbrojnice, Škola magie a Válečný trénink jsou vzácné.
- Kamenný val a Bašta jsou běžné (až 3 kopie v balíčku); Chaotická šipka, Zapomenutá poznámka a Tajná zásoba jsou vzácné (nejvýš 2 kopie).
- Kletba cen a Pijavice jsou epické; Strážní věže a Dělostřelectvo jsou vzácné.

### Opraveno
- Kampaň: obrázek soupeře v úvodu souboje už nevyčuhuje zpod rámu.
- Temný kodex ukáže otevírající se knihu, ne přesýpací hodiny.
- Statistiky v profilu jsou vystředěné.
- Kovový rám kolem obrazovek a oken má klidnou hranu, světlá a tmavá místa se na ní už pravidelně nestřídají.
- Hudba hry nehraje přes hudbu nebo video z jiné aplikace, při hovoru se zastaví a při krátkém oznámení ztiší.
- Ztmavený duplikát v balíčku měl kolem zaoblené karty hranaté tmavé rohy.

## [0.11.0] – 2026-12-22

### Přidáno
- Šest karet na podporu aur a kleteb: Lovec duší, Praporečník, Runový kameník, Prokletá brána, Kniha kleteb a Probuzení run. Každá má vlastní animaci.
- Dvě karty proti aurám: Bořitel svatyní (3 útoku: zaútočí za 7 a zruší soupeři náhodnou auru) a Zloděj run (4 magie: ukradne soupeři vybranou auru; pokud žádnou nemá, chaos +3).
- Tvorba balíčku: karty jde přetahovat. Z alba do balíčku kartu přidáš, z balíčku ven ji odebereš. Klepnutí otevře náhled, tah od mezery mezi řadami vždy listuje.

### Změněno
- Nová tlačítka v celé hře: kovaný rám s drápy a kamenná deska ve stylu nadpisu mulliganu. Hlavní tlačítko a zapnuté filtry žhnou, vypnuté je vyhaslé. Platí i pro obchod a tvorbu balíčku.
- Profil, Nastavení, Žebříček a balíček v Tvorbě balíčku jsou v okně s kovaným rámem a deskou nadpisu jako úvod před bossem. Uvnitř rámu je světlá bronzová deska. Filtry karet a hledání leží na bronzových deskách a žhne jen zapnutý filtr, řádky balíčku a questů jsou klidnější. Karty kampaně, odměny v roguelike a karty zařazené v balíčku mají místo barevné čáry světlo zespodu.
- Tvorba balíčku: miniatury karet v seznamu ukazují hlavu postavy nebo hlavní předmět.
- Tlačítka v kampani, dialozích, mulliganu, na konci hry, v profilu i tutoriálu mají jednotný vzhled.
- Tlačítka menu, log a konec tahu v bojišti sedí na středu kamenné zdi.
- Prokletí stojí 4 magie (dřív 3).
- Praporečník lízne jen kartu s aurou. Když v balíčku žádná není, nelízne nic.
- Karty v ruce mají místo svítících čar světlo zespodu, které se jemně přelévá. Odznaky aur a kleteb mají kovaný prsten s kamínkem v barvě suroviny, za kterou se karta hraje.
- Karty s Rozhodnutím spustí animaci až po výběru, i u soupeře online. Tlačítko tahu mezitím ukazuje „Soupeř vybírá“.
- Karta, kterou soupeř ukáže v ruce, má stejný kovaný rám jako ostatní karty. Karty v roztaženém odhazovacím balíčku mají místo obrysu stejné světlo jako karta na stole. Spálená a ukradená karta také svítí, místo aby měla silný obrys.
- Tvorba balíčku má nové pozadí z kůže a bronzu.
- Savana: tráva u paty hradů je tmavší a splývá se zemí.
- Limit hry zkrácen z 99 na 60 kol ve všech módech. Po 60. kole vyhrává vyšší hrad.
- Otevírání balíčků je nové: při držení se balíčkem ze středu šíří žhavé pukliny, spára se rozevře a balíček se roztříští na kusy. Odehrává se v kryptě s oltářem, světlo, paprsky, kouř a jiskry jsou z textur místo kreslených kruhů. Všechny zvuky otevírání jsou nové, z nahrávek kovu, kamene, gongu a zvonu.
- Prokletá brána má stejnou démonskou hlavu jako na kartě. Když útočníkovi sešle kletbu, hlava z brány vyletí a zakousne se mu do hradu.
- Tažení karty: místo pro zahrání svítí jako karty v ruce a surovina, kterou zaplatíš, má pod ikonou teplé světlo (rudé, když nestačí). Barevné obrysy zmizely. Prázdný odhazovací balíček je tmavá prohlubeň.
- Tvorba balíčku má kolem obrazu kovaný rám s drápy.
- Bublina odměn vpravo dole (zkušenosti, zlato, splněný úkol, nová úroveň) má kovaný rám s bronzovou deskou místo textury starého tlačítka.

### Opraveno
- Zimní mapa: závěje už nelezou přes přední věž a bránu hradu, sníh leží jen kolem paty stavby.
- Vysvětlivka kletby už netvrdí, že kletba zabírá místo pro aury (kletby mají svá vlastní 3 místa).
- Zrcadlo nebo Klon zahraný dřív, než bylo co kopírovat, už při dalším kopírování nezacyklí hru.
- Start hry z menu a z kampaně už neproblikne černě.
- Když nejsi na tahu, jsou všechny karty v ruce ztmavené.
- Tutoriál: karta, kterou máš zahrát, svítí jen kolem okrajů a je zase čitelná. Zvýraznění ostatních prvků je jemnější.
- Oprava: karta, kterou hra odmítla zahrát (tutoriál, online), mohla zůstat v ruce neviditelná, když hráč hned zahrál další. V tutoriálu se teď špatná karta rovnou vrátí do ruky. Barevná je tam jen karta, kterou má hráč zahrát.
- Kampaň: karty lokací a soupeřů jsou na obou obrazovkách přesně ve stejné výšce, při přepnutí neposkočí.
- Lízání nebrzdí hru (offline): po combo kartě, která líže, můžeš hned hrát další. Karta počká na bojišti a zahraje se po dolíznutí. Ruka počítá s cenou čekajících karet, takže karta, na kterou už nezbývá, zešedne. Za kartu, která končí tah, už nic zařadit nejde.
- Nadpis okna se spálenými a ukradenými kartami se vejde do desky.

## [0.10.13] – 2026-12-22

### Přidáno
- Válečná rada: každá volba rozhodnutí má vlastní obrázek (útok, hradby, zbraně).
- Malá animace při získání aury (jiskry se stáhnou a odznak vyskočí) a kletby (odznak dopadne a otřese se).
- Nové sety hradu a hradby: Křižácký, Hlubinný, Vlčí klan a Havraní.
- Nové vzhledy: 6 praporů (Fénix, Lebka, Medvěd, Měsíc, Gryf, Meče a věž), 6 rubů karet (Vlk, Měsíc, Dračí oko, Krystal, Prastarý strom, Maska) a 8 profilovek.
- Prapor hráče visí i na hradbách.
- Kampaň: Temná citadela a Dračí impérium mají souvislý příběh – úvod před bojem (portrét, příběh, pravidla souboje) a dovětek po výhře.

### Změněno
- Bojiště: všech šest pozadí je překresleno ve vyšším rozlišení a hrady i hradby v nich pevně stojí – stín podle tvaru stavby, tráva, sníh a kamení u paty, barvy sladěné se scénou.
- Dračí impérium se hraje na sopce (dřív ve výchozí pustině).
- Kampaň: nové popisky a přízviska soupeřů v posledních dvou lokacích.
- Elfí set má nový hrad i hradbu; Houbový set nahradil Alchymistický (kdo ho měl vybraný, má nový).
- Potvrzovací dialogy (rozehraná hra, neúplný balíček) mají rám jako ostatní.
- Kampaň: noví soupeři v Temné citadele (5–10) a celém Dračím impériu (1–10) – tematické balíčky s novými kartami, aurami a kletbami, plynulejší obtížnost až k Dračímu Císaři.
- Tažená karta puštěná zpět do ruky plynule dosedne na své místo (velikost, natočení a jemné prolnutí), bez škubnutí.
- Krátké prolnutí při přechodu mezi stránkami menu; hra se při vstupu rozsvítí z černé.
- Popisek aury a kletby na bojišti ukazuje jen text od „Aura (N)“ / „Kletba (N)“, ne celou kartu.
- Tvorba balíčku se otevírá plynuleji: obrázky se načtou předem a nedekódují se zbytečně zvětšené (totéž pozadí bojiště a kampaně).
- Animace mají malované textury místo jednobarevných tvarů: zemní val (Podkopané valy a další stavby), podkopávání hradeb, vodní příkop, tůň hydry a stránky knih.
- Pijavice: při zahrání se jen hodí na soupeřův hrad a zakousne se; život saje až na začátku jeho tahu.

### Opraveno
- Vzácný pád hned při spuštění hry (okno chvíli s nulovou velikostí).
- Sníh, tráva a kameny u paty hradu už nevisí ve vzduchu pod střechou ani po poničení hradu.
- Obrázky soupeřů v Temné citadele: Temný Lučištník má jeden toulec, na věži Temného Čaroděje už nekouká cizí hlava a Černokněžník má dlaň se správnými prsty.
- Ikona karty v profilu a balíčcích už není černý obdélník.
- Aura Polní tábor (a Nemrtvá legie) střílela v animaci do hradu, i když zásah pohltila hradba.
- Online: odmítnutá akce už nezastaví odpočet tahu, soupeř tak nezůstane čekat bez limitu.
- Online: po výpadku spojení je na návrat v každé hře znovu plných 60 sekund.

## [0.10.12] – 2026-12-09

### Přidáno
- Vibrace při zásahu: telefon zavibruje, když ubude hrad nebo hradba – čím větší zásah, tím silněji (zásah soupeře slabší). Dvě krátká ťuknutí, když taženou kartu nejde zahrát. Vypíná se v Nastavení.
- Online: plánovaná údržba – v lobby banner s odpočtem, fronta se 30 min předem zavře.

### Změněno
- Aury a kletby mají zvlášť 3 + 3 místa; odznaky ve dvou řadách (kletby pod aurami, fialový rám s trny).
- Prokletá koruna zesílí i kletby seslané před ní (zdvojení platí při každém tiku); po zrušení koruny tikají kletby zase základní silou. Nový vzhled efektu koruny.
- Temný kodex a Prokletá koruna rozdávají jen karty s „Kletba (X)“.
- Pijavice (5 magie): **Kletba (3):** ukradne 3 hradu. Krvácení (4 útoku): zaútočí za 4, **Kletba (3):** hrad −3. Strážní věže: hradby +13, **Kletba (2)**. Velká sabotáž **Kletba (2)**. Démon poškodí hrad −18.
- AI počítá s aurami a kletbami: pod Ochromením nehraje útoky, které by nic nezpůsobily, Nájezd hraje jen s další zahratelnou kartou a Hvězdnou observatoř ne, když by přelízla.
- Náhled karty ukazuje i další krok řetězu (Prastarý kolos → Probuzení → Úder kolosu).
- Kostěný drak má nový řev.

### Opraveno
- Odznaky aur: na začátku tahu kolo ubylo, na chvíli se vrátilo a ubylo znovu.
- Tiky aur: kolo ubude / odznak zmizí až po dohrání animace dané aury.
- Líz z karty počká, až doběhnou animace předchozích karet.
- Online: po kartě, která ukončila tah, už nejde na pomalejším telefonu zahrát další.

## [0.10.11] – 2026-12-06

### Přidáno
- Stavbyvedoucí (obyčejná, 1 kámen): hrad +3, **Aura (3):** zlevní 1 kartu STAVBA v ruce o 1.
- Krvácení (vzácná, 2 útoku): zaútočí za 4, **Kletba (2):** hrad −2 – běží souběžně s Morem.
- Krysí doupě (obyčejná, 2 chaosu): poškodí hrad −4, zamíchá 1 Zamořenou krysu do soupeřova balíčku.
- Kostlivý vojevůdce (epická, 5 útoku): zaútočí za 11, dostaneš 2 Kostlivce do ruky.
- Hradní kaple (vzácná, 5 kamenů): hrad +9, zruší všechny kletby na tobě.
- Strážní věže (epická, 5 kamenů): hradby +10, **Kletba (3):** soupeř ztratí 3 útoku.
- Sinister (legendární, 8 chaosu): zaútočí za 8, sešle na soupeře 3 různé náhodné kletby – záporák ze staré hry „Sinister – Chaos a tma“.
- Temný kodex (legendární, 5 chaosu): **Aura (∞):** tvé kletby vydrží o 1 kolo déle, 2 náhodné karty kleteb do ruky.
- Prokletá koruna (legendární, 7 chaosu): **Aura (∞):** tvé kletby jsou 2× silnější, sešle náhodnou kletbu, 3 náhodné karty kleteb do balíčku.
- Válečný kněz (epická, 5 útoku): zaútočí za 9, sešle na tebe náhodnou auru.
- Šablona 🕯️ Kletby: stavba s kletbami za magii a kámen, Temný kodex a Prokletá koruna (simulace 60,9 % výher).
- Momentum: na konci popisu v ruce ukáže, za kolik teď zaútočí.

### Změněno
- Prokletý idol stojí 2 chaosu (dřív 4), Hvězdná observatoř 4 magie (dřív 3).
- Dělostřelectvo: Kletba na novém řádku.
- Blokace dolů jsou kletby: Dělostřelectvo a Tunely **Kletba (1)**, Sabotáž, Ničení kamenolomu a Zákeřnost **Kletba (2)**, Velká sabotáž **Kletba (3)** na doly magie i kamene jako jedna kletba. Ukážou se jako odznak, Očista a Hradní kaple je zruší; stejná kletba se už nesčítá, jen obnoví.
- Aury a kletby: když má hráč obsazená všechna 3 místa, nová aura nebo kletba propadne (dřív vytlačila nejstarší); stejná se obnoví.
- Draft aréna odstraněna.
- Šablona Nekromant podle návrhu hráče: rozjezd magie, obrana a dorážka Nekromantem, Kostěným drakem a Kostlivci (simulace 51 % výher, dřív 24 %).
- Zvuk „ťukání kamene“ (stejný jako u zvýšení dolu) zůstal jen u dolů, lomu a padajících kvádrů; ostatní animace mají zvuk podle děje (dřevo u beden a brány, papír u plánů, zedník u stavby, šíp u Odstřelovače, těžký úder u dopadů).

### Opraveno
- Online: po návratu do hry se už neztratí vzhled hradu, hradby a rubu karet ani pasivní schopnosti pro další zápas.
- Online: odpojením v mulliganu už nejde vyměnit karty podruhé a hra v mulliganu neuvízne.
- Online: po konci hry už nedorazí starší stav, který přepsal finální.
- Online: neplatný balíček server odmítne s důvodem (dřív ho potichu nahradil náhodným).
- Online: kartu, kterou starší verze aplikace nezná, ukáže jako zástupnou s výzvou k aktualizaci (dřív zmizela).
- Online: soupeř vidí tvůj skutečný prapor (dřív si každý telefon soupeřův prapor vylosoval sám).
- Online: „Hrát znovu“ po výpadku spojení hraje s tvým balíčkem (dřív dostal náhodný).
- Online: začátek tahu (lízání, suroviny, aury) až po doběhnutí animace karty, která tah ukončila.
- Karta spálená přelíznutím hoří u balíčku stejně jako po Likvidaci (online i offline).
- Kostlivci posílení soupeřovým Lichem ukazují i u soupeře posílený útok (dřív za 4).
- Náhodná kletba (Prokletý idol, Sinister) se losuje ze všech 14 kleteb a přednostně volí druh, který soupeř ještě nemá.
- Náhodná aura (Věčný plamen, Válečný kněz) se losuje ze všech 11 běžných aur a přednostně volí druh, který hráč ještě nemá.
- Odznaky aur a kleteb ubývají a mizí postupně, každý až se začátkem své animace (dřív všechny naráz).
- Lich: sek obyčejným mečem bez červeného krvavého švihu; Kostlivci se do balíčku zase zamíchají s animací (v 0.10.10 omylem chyběli).

---

## [0.10.10] – 2026-12-04

### Změněno
- Kletba cen: **Kletba (1):** karty v ruce zdraží o 1 – zdraží až na začátku soupeřova tahu, je vidět jako kletba a Očista ji zruší.
- Prokletí: „Zaútočí za 3, chaos +2. **Kletba (2):** ztratíš 2 útoku a 2 kameny.“ (dřív jednorázově soupeř −3 útoku a −3 kameny).
- Lich: po seku už do balíčku nevlétají karty Kostlivců.
- Kostěný drak: hlubší řev, zazní s otevřením tlamy.
- Úder kolosu: nový ničivý zvuk dopadu pěsti.
- Ochromení: **Kletba (2):** poškození −3 – ubírá ze všeho poškození (útok na hráče, hrad i hradby, Nekromant, Momentum…), ne jen z „Zaútočí za“.
- Krvavý měsíc: **Aura (2):** poškození +3 – přidává ke všemu poškození (i hrad a hradby), zrcadlově k Ochromení.
- Cech stavitelů: **Aura (3):** hradby +7 (dřív +8).
- Pijavice stojí 2 magie (dřív 4).

---

## [0.10.9] – 2026-12-04

### Přidáno
- Pijavice (vzácná, 4 magie): **Kletba (3):** ukradne 2 hradu – oběť každé kolo ztratí 2 hradu, ty je získáš.
- Prokletý idol (epická, 4 chaosu): zaútočí za 3 a sešle na soupeře náhodnou kletbu (Mor, Propadlina, Ochromení, Pijavice).
- Lich (legendární, 7 magie): zaútočí za 8, zamíchá do balíčku 3 Kostlivce a dá **trvalou auru** – dokud trvá, tvoji Kostlivci útočí o 4 víc (v ruce tučně 4 → **8**). Trvalá aura neubývá (odznak ∞), Věčný plamen ji neprodlužuje, zrušit ji může soupeřův Průzkumník.
- Kostlivec je běžná karta do balíčku (obyčejná, 3 kopie).

### Změněno
- Animace Vyvolání nemrtvých: před hradem se roztrhne zem a vyderou se tři kostlivci, pak odletí jako duše do ruky.
- Animace Kostěného draka: místo zeleně přebarveného draka kostěná lebka se zeleným ohněm v oku i v tlamě.
- Kostěný drak už nemá efekt při zahození (text se nevešel na kartu); popis „Zaútočí za 10 + polovinu odhazovacího balíčku.“ s poškozením v závorce.
- Odznak aury ukazuje změnu počtu kol letícím +N / −N jako u surovin.
- Dlouhé popisy karet se samy zmenší, aby se vešly celé (v ruce i v Tvorbě balíčku) – dřív přetékaly přes štítek typu nebo končily „…“ (Nájezd, Magický proud a další).
- Kratší popisy: Lich, Vyvolání nemrtvých, Živá hradba, Kronikář věků, Kostěný drak.
- Kletba: aury, které působí na soupeře (Mor, Propadlina, Ochromení), se na kartách jmenují **Kletba (X)** – „Kletba (3): hrad −3“ místo „Aura (3): soupeřův hrad −3“. Očista: „zruš 1 auru nebo kletbu“. Detail kletby má vlastní vysvětlivku.
- Očista zruší všechny kletby na tobě (bez výběru); soupeřovy aury ruší jen Průzkumník. V logu je vidět, které kletby zmizely.
- Animace Nemrtvé legie a Licha: přízračné vojsko kostlivců místo armády lidí.
- Kovárna stojí 3 útoku (dřív 2) – všechny zdrojové aury (Kovárna, Svatyně, Kamenická huť) jsou za 3.

### Opraveno
- Kniha zaklínadel už nenabízí kletby (Mor, Propadlina, Ochromení), jen karty s aurou pro sebe.

### Změněno
- Nemrtvá legie: Aura (3) zaútočí za 5 (dřív 3) a zamíchá do balíčku 1 Kostlivce.
- Oltář světla: Aura (3) hrad +3 (dřív +2), hradby +3.
- Šablony balíčků Nekromant a Aury přestavěné: Nekromant kolem Vyvolání nemrtvých, Legie, Nekromanta a Kostěného draka s levnými útoky; Aury kolem stavitelských aur (Strážní oheň, Cech stavitelů, Oltář světla, Věčný plamen) se stavitelským jádrem. V simulaci proti ostatním šablonám 31 % a 71 % výher (dřív 14 % a 17 %).

---

## [0.10.8] – 2026-12-03

### Změněno
- Online časovač: 45 s na tah a 60 s time bank (dřív 15 s a 120 s).
- Online: odpočet nového tahu se rozběhne, až hráč na tahu doběhne animace (soupeřovy karty, banner „Tvůj tah“, tiky aur) – animace se do času nepočítají (nejvýš 15 s; zahraná karta ho spustí hned). Během dohrávání soupeřových animací se jeho čas ukazuje zastavený, místo aby u něj běžel můj odpočet.
- Animace aur na začátku tahu až po dokončení banneru „Tvůj tah“ (offline i online).
- Úvod online zápasu (VS) ve stylu obsidián a bronz: desky hráčů, bronzový medailon VS, pruh „Začínáš první“.
- Detail aury po klepnutí na odznak: obsidiánová karta s artem, názvem, štítkem Aura/Kletba, popisem a zbývajícími koly.
- Log: u Očisty je vidět zrušená aura, u Nekromanta způsobené poškození (online jako řádek logu ze serveru).
- Okno „Soupeř se odpojil“: malovaná ikona věštecké koule místo satelitu, obsidiánová deska, odpočet v medailonu.
- Konec online hry: „Porazil jsi X“ / „X zvítězil“ světlým písmem (dřív šedé na tmavém).
- Banner „Tvůj tah“ se ukáže před animacemi aur a ty na něj plynule navážou.
- Získané a zničené suroviny se v počítadle přičítají / odečítají po žetonech, jak dolétají.
- Krádež surovin (Nájezdník, Zloděj…) také po koulích: oběti ubývá, jak koule vylétají, zloději přibývá, jak dopadají (dřív se ukázal výsledek hned).
- Vysvětlivka aury v detailu: „Aura (X)“ místo „Aura (N)“, jednotně s ostatními kartami.
- Okno „Ztraceno připojení“ v obsidiánu a bronzu s malovanou ikonou rozlomeného runového amuletu (místo emoji).

### Opraveno
- Zrcadlo, Klon a Shapeshifter v podobě Nekromanta ukazují v závorce poškození a mají ho i v logu (offline i server); stejně Živá hradba, X-karty, fajfka podmínky a Průlom.

---

## [0.10.7] – 2026-12-03

### Změněno
- Strážní oheň: hrad +4, Aura (2): hrad +3.
- Výchozí je rozložení Aréna, hraní karet tažením a ikonky stavu na kartě vlevo (uložené nastavení zůstává).
- Tutoriál běží v Aréně a nově učí i aury (Strážní oheň).
- Slabší telefony a tablety už nemají efekty karet vypnuté – běží v úsporné kvalitě (menší obrázky, méně částic). Nastavení → Kvalita efektů: Automaticky / Plná / Úsporná.

## [0.10.6] – 2026-12-03

### Změněno
- Klíčové slovo „Aura (N):“ je v textech karet tučně, stejně jako Zahození a Rozhodnutí.
- Hydra má novou animaci: tři malované krky vylézají z bažiny a koušou do stavby.
- Archmág: animace zlevnění už neukazuje ikonu magie na kartách.
- Zrušená nebo vypršelá aura se v řadě odznaků krátce rozzáří a rozpadne na jiskry.
- Hydra má nový obrázek (jedno tělo, tři hlavy).
- Živá hradba: nový text „Spotřebuje všechny hradby a zaútočí s nimi.“, zahození ti ubere 8 hradeb (dřív kámen +1 za 5 hradeb).
- Krvavý měsíc a Ochromení zůstávají vidět (odznak „0“) až do konce tahu, ve kterém ještě platí. Očista takovou auru zruší i s bonusem.
- Aury se na začátku tahu spouštějí postupně, v pořadí, v jakém vznikly – každá s vlastní animací.
- Kratší texty: Válečný zápal, Náhlá smrt (−X/2 na novém řádku).

### Přidáno
- Strážní oheň (3 kámen): hrad +2, Aura (2): hrad +3.
- Kovárna (2 útok): Aura (3): útok +3.
- Hvězdná observatoř (3 magie): Aura (3): lízni 1 kartu.
- Propadlina (4 chaos): poškodí hrad −6, Aura (3): soupeřovy hradby −6.
- Ochromení (3 magie): Aura (2): soupeřovy útoky −3.
- Válečná rada (3 útok, combo): Rozhodnutí – zaútočí za 6, hradby +8, nebo útok +5.
- Kronikář věků (3 magie): Rozhodnutí – vyber kartu z odhazovacího balíčku, 2 její kopie se zamíchají do balíčku.

## [0.10.5] – 2026-12-02

### Přidáno
- Nová karta Krvavý pakt (1 chaos, obyčejná): vlastní hrad −4, chaos +4, lízni kartu, [Combo].
- Živá hradba (7 kamene, legendární): zaútočí za tolik, kolik máš hradeb, hradby padnou na 0. Zahození: kámen +1 za každých 5 hradeb.
- Nekromant (10 magie, epická): zaútočí za počet karet v odhazovacím balíčku. V supernáhodném módu zakázaný.
- Kámen mudrců (2 magie, legendární, combo): přeměň celou zásobu jedné suroviny na jinou (dvoukrokové Rozhodnutí).
- Hydra (6 útoku, epická): zaútočí za 15. Zahození: zamíchá do balíčku 3 Hlavy hydry (2 útoku, zaútočí za 8, combo).
- Neprůrazná magie (5 magie, epická): do začátku tvého dalšího tahu nemůžeš přijít o hrad ani hradby. První trvající efekt (aura) – kupole na hradu a odznak s počtem kol.
- Seznam karet zakázaných v supernáhodném módu.
- Nekromant a Živá hradba ukazují v ruce aktuální poškození v závorce.
- Karty s trvajícím efektem: Cech stavitelů (4 kámen: 3 tahy hradby +8), Polní tábor (4 útok: zaútočí za 5 a další 2 tahy znovu za 5), Krvavý měsíc (4 chaos: zaútočí za 8, tento a další 2 tahy každý útok +3), Mor (4 chaos: hrad −5, soupeřovy další 3 tahy hrad −3).

- Očista (2 magie): vyber jednu auru (svou nebo soupeřovu) a zruš ji. Zahození: magie +2.
- Animace aur na začátku tahu (Cech stavitelů, Polní tábor, Krvavý měsíc, Mor).
- Deckbuilder: u karet, které vytvářejí jiné karty (Hydra, Bomba, krysy…), je v náhledu vidět i vytvářená karta.

### Změněno
- Kámen mudrců je legendární.
- Klíčové slovo „Aura (N)“ – kratší texty karet s trvajícím efektem. Krvavý měsíc: Aura (2), útoky v tom tahu +3.
- Průzkumník navíc zruší soupeři náhodnou auru.
- Chrám: navíc kámen +2.
- Hydra má vlastní animaci (krky z bažiny) místo draka.
- Kratší texty Vize a Živé hradby.

### Opraveno
- Archmág: animace zlevnění počká, až líznuté karty doletí do ruky, a očaruje i je.
- Daň z chaosu: při nesplněné podmínce se v animaci nevracejí úlomky do vlastního hradu.

## [0.10.4] – 2026-12-02

### Změněno
- Balanc: Zoufalý žold zaútočí za 6, Obléhání za 14, Chaotický štít hradby +17, Prastarý kolos hradby +15.
- Žoldnéřská kumpanie přejmenována na Žoldnéřská skupina, zahození dává útok +3.
- Nové arty: Meteor (ohnivý), Obléhací věž (dřevěná), Bašta, Lámač bran.
- Nové animace: Žoldnéřská skupina (série seků), Meteor (hořící balvan), Lámač bran (okované beranidlo, dva údery s jiskrami), Daň z chaosu (vír a kometa chaosu), Archmág zlevní karty v ruce modrým efektem s ikonou magie.
- Průlom ukazuje ✓/✗ podle toho, zda útok projde na hrad.
- Typografie popisů: číslovky a jednopísmenné předložky nezůstávají na konci řádku; Vize má zalomený popis.

## [0.10.3] – 2026-12-01

### Nové
- Devět nových karet s vlastním artem, zvukem a animací: Průlom, Žoldnéřská kumpanie, Lámač bran, Meteor, Obléhací věž, Katedrála, Tajná zásoba, Entropická vlna, Temná trhlina.
- Nová mechanika Průlomu: zásah hradu lízne kartu a karta neukončí tah.

## [0.10.2] – 2026-12-01

### Změněno
- Zvuky: slyšitelný výbuch Pyroblastu při dopadu, nový zvuk Temného mága, Strategické výstavby, Goblin šamana a zásahu Zoufalého žoldu. Velké zemětřesení je pořádně slyšet.
- Masivní zeď a Nedobytná pevnost: místo padajícího balvanu vyroste ze země stěna z kvádrů.
- Průzkum dolů nabízí i Chaotickou přeměnu a výrazně častěji doly, které nestojí magii.
- Balanc: Opevnění hrad +3, Základní kámen hradby +6 a zahození kámen +1, Rychlá hradba hradby +7, Obranná aliance hradby +7.
- Sabotér: vybereš si, kterou surovinu soupeř ztratí (4). Demoralizace: soupeř ztratí 4 útoku a lízneš 1 kartu.
- Balanc: Ogr dává navíc útok +1, Silný úder útočí za 12, Obléhání za 13, Invaze za 9. Lupič se jmenuje Zloděj.
- Vize: vybereš si 1 z horních 4 karet balíčku a zlevní o 2.
- Archmág: lízni 3 karty a celá ruka zlevní o 2 (místo lízání za každou další kartu).
- Nové ikonky combo, Zrcadla a Klonu.
- Aréna: ruka je méně citlivá (klepnutí snese posun prstu) a přiblížení je plynulejší.

### Opravy
- Nabídka pokračovat v rozehrané hře se ukáže, jen když jde hra načíst, a ťuknutí vedle ji nezavře.

## [0.10.1] – 2026-12-01

### Nové
- Animace surovin a dolů (získání, ničení, krádeže v přesném počtu), zamíchání karet do balíčku, zjevení vytvořených karet, hořící karty, Kletba cen, Chaotický výměník, Zamořené krysy, Invaze.
- Zvuky karet sladěné s úderem a zvuky dopadů.
- Rozložení „Aréna“ i v online hře.
- Vlastní animace pro 71 dalších karet: lízání, rozhodnutí, „toto kolo“, výměny rukou, doly a všechny stavitelské karty (každá rodina staví jinak).
- Šest nových setů hradu a hradby: Upíří, Pirátský, Houbový, Chrám slunce, Východní, Nebeský.
- Nové zvuky efektů (zvon, roh, dřevo, zedník, voda, vichr, záře, listy, jeřáb).
- Upravená místa pod hrady v pěti pozadích a stín přímo pod stavbami.

### Opravy
- Líznutí soupeře při zahrání karty (Inspirace) se znovu animuje.

### Změněno
- Animace jdou po sobě (moje s pauzou 0,25 s), soupeř a výsledek hry na ně čekají; online se karty soupeře přehrávají frontou.
- Přepracované animace řady karet (Berserk, Momentum, Vzájemná zkáza, Démon…), nové zvuky Prokletí a Válečného pokřiku. Efekty jsou pod kartami v ruce.

### Opraveno
- Bomby vybuchují jedna po druhé a nezmizí, když je líznutí vyvolala jiná karta. Shapeshifter, Zrcadlo a Klon mají animaci zdrojové karty.
- Animace se už během hry nezaseknou; zvuk výhry hraje až s výsledkem.

## [0.10.0] – 2026-11-30

### Nové
- **Efekty karet na bojišti:** 66 karet má vlastní animaci (útoky, krádeže a sabotáže). Životy se ubírají až při dopadu, soupeř na dopad počká.
- **Nastavení → Efekty karet** je zapíná a vypíná. Na slabých zařízeních jsou vypnuté vždy.

### Změněno
- **Rozpad staveb:** hrad je celý od 43 % životů, hradba od 37 %, další stavy od 30 a 15 %, sutiny jen při 0.
- **Nové ikony hradu a hradby**, v Aréně větší.

## [0.9.0] – 2026-11-30

### Nové
- **Hrady a hradby se rozpadají:** pět stavů od celé stavby po sutiny, padající kusy, prach, oheň a kouř.
- **Oprava a stavění** mají tři efekty: žhavé runy, magie a lešení.
- **Světla v oknech** hradů se mihotají.
- **Nové sety:** Pouštní, Ledový a Elfí.

### Změněno
- **Hrad a hradba tvoří set** (Profil → Vzhled → Hrad), 13 setů. Podobné hrady byly vyřazeny, uložený výběr se převede na nejbližší set.
- Soupeři mimo kampaň dostávají náhodný celý set.

### Opraveno
- Tažená karta ukazuje splněnou podmínku a hodnotu X.

## [0.8.0] – 2026-11-29

### Nové
- **Rozehraná hra se ukládá:** rychlá hra, super náhodný mód, kampaň i aréna přežijí uspání telefonu i vypnutí systémem.
- **10 rubů karet:** Temný mág, Kosti, Havran, Růže, Kraken, Slunce, Přesýpací hodiny, Fénix, Severský štít a Had.
- **14 ikon pasivních schopností**, každá má vlastní.
- **Zrcadlo a Klon** mají na kartě značku kopie.

### Změněno
- **Profil a žebříček** leží v plném panelu, staré tlačítko nahrazeno v multiplayeru, dialogu opuštění hry i ve výsledku zápasu.
- **Online výběr balíčku** používá stejné okno jako Tvorba balíčku.
- **Aréna:** větší lišta s počtem karet a pasivkami, rozevřené zahrané karty jsou nad panely.

### Opraveno
- Karta vrácená Vzpomínkou (nebo líznutá znovu) už není v ruce neviditelná.
- Tažená karta drží přesně pod prstem.
- Tlačítko Zpět nezavře rozehranou hru, otevře dialog opuštění.
- Hra se po odemčení telefonu neprobudí v menu.
- Znaky praporů nejsou schované pod portrétem; text o zahození karty se vejde celý; odpočet v žebříčku nehýbe řádkem.

## [0.7.9] – 2026-11-29

### Nové
- **5 hradů a 5 hradeb:** Obsidián, Kosti, Trpasličí, Severský a Krystal (Profil → Vzhled).
- **8 praporů:** Lev, Had, Slunce, Havran, Jelen, Kraken, Růže a Oko.
- **10 avatarů:** vlk, drak, královna, morový doktor, čarodějnice, trpaslík, havran, strážce lesa, upír a rytíř.

### Změněno
- **Aréna:** lišta s rukou a pasivkami je u portrétu, balíček na vnitřní straně.

## [0.7.8] – 2026-11-29

### Nové
- **Aréna – suroviny ve čtyřech sloupcích** s názvem, zásobou a přírůstkem dolu na nové desce.
- **Aréna – balíček:** pod surovinami stojí hromádka rubů s počtem karet, u soupeře zrcadlově. Líznuté karty přilétají z ní.
- **Aréna – prapory se vlní ve větru.**
- **Aréna – nová tlačítka** Menu, Log a Konec tahu.

### Změněno
- **Plynulost:** karty v ruce a pulzující rámečky karet se vykreslují úsporněji, Aréna s plnou rukou drží 120 Hz.
- **Aréna:** lišta s rukou a pasivkami je menší, desky jsou blíž ke středu, zeď už nezakrývá medailony.
- **Zvuky:** Špión a Posila hradu bez vrzání dveří.
- **Sestavení:** vydaná verze se optimalizuje přes R8.

## [0.7.7] – 2026-11-27

### Nové
- **Online statistiky hráče:** klepnutí na svůj nebo soupeřův avatar v horní liště ukáže hodnocení, hry, výhry, prohry, remízy, % výher a pasivní schopnosti.
- **Prapory:** v Aréně visí pod portrétem prapor. 14 praporů (9 základních a 5 lokací kampaně) na výběr v Profil → Vzhled → Prapor; soupeři v kampani mají prapor své lokace.
- **Nastavení → Ikony stavu karty:** vlevo nebo vpravo (vlevo je v ruce nepřekryje další karta).

### Změněno
- **Aréna:** ruka leží na kamenné zdi přes spodek obrazovky, karty v ruce mají stín, pod rukou soupeře je stín; suroviny a řádek pod nimi jsou na kamenné desce.

## [0.7.6] – 2026-11-27

### Nové
- **Rozložení bojiště Aréna (test):** Nastavení → Bojiště (test), zatím jen offline. Ruka jako vějíř (klepnutí přiblíží, další klepnutí zvětší kartu), soupeřova ruka jako obrácený vějíř, velké hrady a hradby s medailony životů, panely surovin s letícím +N/−N, nápověda při tažení a nápis „Váš tah“.
- **6 slotů balíčků** (constructed i roguelike) s novým výběrem 3×2.
- **Nové ruby karet:** styly 2–7 přegenerované, nový styl 8 (dračí vejce).

### Změněno
- **Profil a kampaň** ve stylu obsidián a bronz; dialog konce hry s kovaným nadpisem.
- **Mulligan** se objeví a zmizí plynule (místo naskočení naráz).
- **Tažení karty:** náklon za pohybem, zahození tažením bez letu.
- **Aréna:** řádek pod surovinami je u obou hráčů zrcadlový (ruka · balíček · pasivky), větší panel surovin, zahraná karta soupeře má náklon jako rub ve vějíři.

### Opraveno
- **Aréna:** „Váš tah“ se ukazoval i po líznutí karty z [Combo]; klepnutí na kartu v přiblížené ruce ji občas zavřelo; čísla surovin při změně uhýbala do strany.
- **Plynulost Arény:** tažení karty už nepřekresluje celou obrazovku, animace pozadí a pulzující záře mají vlastní vrstvy a běží jen když je potřeba.

## [0.7.5] – 2026-11-23

### Nové
- **Úvod hlavního menu:** nápis DARKMAGE se plynule snese nad kápi, truhla (Obchod) se otevře a zůstane otevřená, kolo (Nastavení) se otočí a dveře (Konec) se pootevřou – postupně shora dolů.
- **Temný mág ožil:** zhruba jednou za 15 s rudě zažhne očima a pomalu mrkne, prsty se nepatrně hýbou.

### Změněno
- **Obchod:** nové rozložení – balíček se vznáší mezi rukama mága, kované tlačítko Koupit / Otevřít, nákup 5× a 10× do zásoby, šance jako drahokamy.
- **Šance na vzácnost v balíčku:** běžná 55 %, vzácná 28 %, epická 15 %, legendární 2 % (dřív 60 / 25 / 10 / 5). Garantovaný slot (vzácná nebo lepší) a záruka legendární za 10 balíčků beze změny.
- **Otevírání balíčků:** nové zvuky z nahrávek (trhání obalu, karty, cembalo a žestě podle vzácnosti) místo syntetických tónů; tlačítka a souhrn ve stylu obsidián a bronz.
- **Nastavení:** jeden obsidiánový panel, bronzové posuvníky a přepínače.
- Nadpisy obrazovek mají tenký tmavý obrys, v online lobby je název balíčku bronzově.
- Při spuštění už nebliká bílá obrazovka.

### Opraveno
- Systémové tlačítko Zpět v Obchodě a Nastavení zavřelo celou hru.

## [0.7.4] – 2026-11-23

### Změněno
- **Hlavní menu, menu Hrát a online lobby:** volby jsou zlaté nápisy bez tmavých desek, takže je vidět Temný mág v pozadí. HRÁT září, otazníky s pravidly jsou hned za názvem režimu.
- Nápis DARKMAGE bez desky, nad kápí mága; při přechodu do menu Hrát už neposkočí.
- **Animované pozadí menu:** levitující krystaly se vznášejí, z dlaní mága stoupají jiskry a vedle rukou kouř. Animace při přepínání menu plynule pokračují.

### Opraveno
- Temný mág v pozadí měl na levé ruce jen čtyři prsty.
- Krátké probliknutí animací při přepnutí obrazovky menu.

## [0.7.3] – 2026-11-23

### Změněno
- Nové ručně malované ikony: hvězda, prach, diamant, zlato, přesýpací hodiny, fajfka a kladivo (ostřejší, ve stylu Darkmage).
- Hraní karet tažením: karta se nad bojištěm už nezvětšuje, zónu zahrání ukazuje zlatý okraj (jen u karty, kterou lze zahrát).

## [0.7.2] – 2026-11-23

### Nové
- **Nastavení → Hraní karet:** druhý způsob hraní. Kartu přetáhneš nad bojiště a pustíš, zahodíš ji tahem dolů mimo obrazovku. Výchozí zůstává klepnutí.

### Opraveno
- Obchod: text „NOVÁ“ nad novou kartou při otevírání balíčků je na středu štítku.

## [0.7.1] – 2026-11-23

Nový vzhled „obsidián a bronz“ ve stylu Darkmage a nová grafika skoro všech karet.

### Nová grafika
- Nové obrázky karet: všechny chaos, stavební, magické a důlní karty a různorodější karty Útoku.
- Přemalované hrady a hradby, avatary hráčů i soupeřů a karty z balíčků v obchodě.
- Kampaň: noví soupeři, bossové a lokace. Dračí impérium má poprvé vlastní portréty a obrázek lokace. Soupeř má ve hře svůj portrét.
- Hlavní menu s Temným mágem a úvodním vynořením loga. Pozadí s mágem mají i všechna sub-menu.

### Vylepšeno
- Dialogy (mulligan, konec hry, výsledek kampaně, konec roguelike běhu, opuštění hry, rozhodovací karty a další) mají rám z černého bronzu, uvnitř malovanou bronzovou desku a nadpis na desce v horním okraji rámu.
- Tlačítka menu: písmo Cinzel se zlatým přechodem, HRÁT se zvýrazňuje bronzovou září, tlačítko se při stisku zmáčkne.
- Tvorba balíčku a roguelike odměna ve stylu obsidián a bronz.
- Vlastní zvuk zahrání pro všech 197 karet.
- Supernáhodný a vlastní balíček: AI soupeř má náhodný rub karet.

### Opraveno
- Čekání AI po zahrané kartě už neukončí hru porovnáním hradů, když mají oba hráči prázdný balíček.

## [0.7.0] – 2026-11-17

Začíná práce na nové grafice: obrázky karet se postupně přegenerovávají v jednotném
malířském stylu (tmavé tyrkysové a uhlové tóny), čtvercové 512×512.

### Nová grafika karet
- Elitní zvěd, Zoufalý žold, Silný úder, Válečný sekyrník, Podkopání hradeb, Upír.

### Vylepšeno
- Návrh nového vzhledu UI „bronz a tmavé dřevo" (zatím jen návrh v `design/bronze_wood`).

## [0.6.6] – 2026-11-05

### Změněno
- **Roguelike:** výhra stavbou hradu je nově na 100 (dřív 70). Pravidla módu jsou upravená.
- **Roguelike:** obtížnosti, odměny za celý běh a soupeři s archetypy.
- **AI:** hodnocení karet v jednom měřítku (hrad, hradby, útok, suroviny).

### Opraveno
- **Roguelike:** vypnutí a zapnutí hry během mulliganu už nerozdá novou ruku.
- Po odchodu do menu už stará hra nedohrává na pozadí.

### Server (vyžaduje nasazení)
- Záznamy her jsou dostupné až po konci hry a bez ID zařízení; seznam her a crash logy jen se správcovským klíčem.
- Hodnocení se ukládá bezpečně se zálohou, poškozený soubor už žebříček nesmaže.
- Limity připojení a ochrana proti botům (strop hráčů, limity na IP, velikost zpráv).
- Počet hráčů online se rozesílá nejvýš jednou za sekundu; nový zátěžový test `loadtest.js`.
- Žebříček stahuje oba módy najednou; endpoint `/status` pro stolní displej.

## [0.6.5] – 2026-10-20

### Opraveno
- **AI zahazovala karty, jejichž zahození škodí** – hlavně Pohlcení hradeb (zahození = hrad −8).
  S plnou rukou teď radši čeká, Zamořenou Krysu se zbavuje zahráním. V simulaci klesl počet
  takových zahození ze 144 na 2.
- **Online „Hrát znovu"** po zápase Constructed dávalo náhodný balíček místo vybraného.
- **Magický žolík** (online) nenabízel smrtící kartu poskládanou z více útoků (např. Chaotický
  drak proti soupeři s 21 hradem bez hradeb) a naopak přednostně nabízel Velké zemětřesení
  i soupeři bez hradeb. Stejně opraveno i offline. Vyžaduje nasazení serveru.

### Vylepšeno
- **Slabší zařízení:** animace trávy na savaně se kreslí úsporněji. Na tabletu SM-T515
  savana dřív jela kolem 14 fps, teď kolem 45.

## [0.6.4] – 2026-10-19

### Změněno
- **Kampaň – Temná citadela:** výhra stavbou hradu je u pěti soupeřů o 20 výš
  (90 / 83 / 85 / 85 / 90). Soupeři, které jde porazit jen zničením hradu, beze změny.
- **Roguelike:** nabízené karty po výhře leží v rámečku ve stejném stylu jako
  Složení balíčku a Mana křivka.

### Opraveno
- **Online mulligan:** nadpis „Mulligan" byl při čekání na soupeře posunutý doleva.
- **Online:** když ti soupeř spálil nebo ukradl kartu (např. Spálenou knihovnou),
  ukázala se tvá karta v jeho ruce, jako by ji zahrál on.
- **Online – Prohlédnout hru:** po konci hry nešlo roztáhnout odhazovací balíček
  a podívat se na dřív zahrané karty.

## [0.6.3] – 2026-10-11

### Vylepšeno
- **Roguelike – odměna po výhře:** obrazovka má stejné rozložení jako Tvorba balíčku.
  Vpravo je balíček se složením a mana křivkou, karty se berou klepnutím, výzva
  „Vyber kartu do balíčku" s počtem zbývajících výběrů je velkým písmem a „Nová nabídka"
  je velké tlačítko pod kartami.
- **Hrady a hradby:** kámen všech hradů a hradeb hráče má jednotnou barvu.
- **Oznámení o odměnách:** vystředěný nadpis, herní ikony místo emoji; splněný quest
  říká, že si odměnu máš vyzvednout v profilu.

### Změněno
- **Strop hradeb je 40 ve všech módech** (dřív 50 mimo Constructed): Super náhodný mód
  offline i online, Roguelike a kampaň. Dva soupeři v kampani se stropem 50 mají nově 40.
  Online vyžaduje nasazení nového serveru.

### Odstraněno
- Hradba „Klasická". Kdo ji měl nastavenou, uvidí místo ní první kamennou hradbu.

## [0.6.2] – 2026-10-10

### Vylepšeno
- **Multiplayer v novém kabátě:** lobby, hledání soupeře, „soupeř nalezen" i žebříček
  používají stejný rám jako hlavní menu – tlačítka stojí na stejných místech, vlevo je
  hráč s hodnocením, vpravo počet hráčů online a ve frontě.
- **Lobby:** módy se jmenují stejně jako v nabídce Hrát (Constructed, Super náhodný mód)
  a mají otazník s pravidly. Balíček se vybírá z dlaždic a při vstupu je předvybraný
  aktivní balíček.
- **Žebříček:** bez emoji, vlastní řádek je zvýrazněný a vlevo je vidět umístění.
  Při prohlížení se už neodpojuje od serveru.
- **Tlačítka menu:** jednotný rám a odstín, nové ikony – kostky (Super náhodný mód),
  lebka (Roguelike), svitek (Kampaň), trofej (Žebříček), věž s lešením (Constructed);
  Tvorba balíčku má karty, Obchod truhlu.
- **Herní log:** přelíznutí se píše jako „přelíznul"; online log na začátku ukazuje
  pasivní schopnosti obou hráčů.

### Opraveno
- Let zahrané karty na displejích s jiným poměrem stran (tablet) začínal mimo ruku.

## [0.6.1] – 2026-10-09

### Vylepšeno
- **Barevné sladění herního UI:** horní lišta, dřevo pod rukou, oddělovače a boční
  panely mají stejnou teplou hnědou a bronzově zlaté rámy; červený obrys horní
  lišty je pryč.
- **Bitevní obrazovka bez kreslených rámečků:** počítadlo hradu, hradeb a karet je
  na herní destičce, pasivní schopnosti a počet karet v balíčku jsou bez rámečku.
  Údaje v počítadle mají pevnou šířku a neposouvají se při změně čísla.
- **Tvorba balíčku:** v panelu zvětšené karty sedí název níž a tlačítko Hotovo
  už nepřekrývá spodek rámu.

## [0.6.0] – 2026-10-09

### Nové
- **Oživená pozadí bojiště:** všech šest pozadí se hýbe. Savana – tráva ve větru,
  oheň s jiskrami, kouř, prach; bažiny – bludičky, světlušky, mlha, měsíc; zima –
  sněžení, sníh hnaný při zemi, zářící krystaly; sopka – žhnoucí kráter, pulzující
  láva, jiskry; Temná citadela – světlo za citadelou, fialová okna, ptáci kolem
  věží, mlha; výchozí pustina – slunce za mraky, ohniště, světlo pochodní, prach.
- **Skriptovaný tutoriál:** celý zápas proti prvnímu goblinovi krok za krokem –
  mulligan, suroviny a doly, combo, stavba, zahození s efektem a útok přímo na hrad.
  Zlatý rám ukazuje, co zahrát a o čem je řeč. Zatím se spouští z Profil → Debug.
- **Otevírání balíčků jako obřad,** zásoba neotevřených balíčků a záruka legendární
  karty nejpozději v desátém balíčku; nový obrázek balíčku.
- **Nahlédnutí pod odhazovací balíček:** tažením do strany se rozloží poslední
  zahrané karty.
- **Rub karet u počítadla balíčku** v horní liště – tvůj i soupeřův.

### Vylepšeno
- **Výkon:** karty ve hře kreslí rám a vzácnost ze zmenšených kopií; grafická paměť
  v pozdní hře klesla zhruba ze 100 MB na 30 MB a zmizelo občasné zaseknutí hry
  na pár snímků za sekundu.
- **Obchod:** nákup balíčků se nejdřív zeptá; záře karet při otevírání podle vzácnosti.
- **Roguelike:** konec běhu na herních texturách.

### Opraveno
- Nové ruby karet bez bílých rohů; miniatura rubu ve správném poměru stran.
- **AI:** Zrcadlo získané během tahu se obnoví před zahráním.
- **Herní log:** přelíznutou kartu spálil ten, komu přetekla ruka.

## [0.5.1] – 2026-10-07

### Nové
- **Ruby karet:** devět nových – Styl 4 až 7 a tematické Goblin, Bažiny, Trpaslík,
  Citadela a Drak (budoucí odměny za bosse kampaně, zatím odemčené všem).
  Soupeři v kampani hrají s rubem své lokace.
- **Tutoriál (první verze):** bitva proti prvnímu goblinovi s pevným balíčkem
  a nápovědou v devíti krocích. Zatím se spouští z Profil → Debug.

### Vylepšeno
- **Nastavení** na herních texturách: položky na destičkách, vlastní posuvník
  hlasitosti, podtržený nadpis, vybraný jazyk se zlatým obrysem.
- **Rolovací lišta** v seznamech, které jdou posouvat: záložky profilu, pravidla
  režimů, herní log, seznam karet v balíčku, žebříček.

### Opraveno
- **Server:** návrat odpojeného hráče už nejde zrušit přihlášením z jiného zařízení;
  `/crash-report` má limit na adresu, velikost i počet uložených hlášení.

## [0.5.0] – 2026-10-06

### Nové karty
- **Prastarý kolos** (20 kamene, legendární) – rituál o třech krocích, každý zamíchá
  další do tvého balíčku: Prastarý kolos (hradby +20, hrad +10) → Probuzení kolosu
  (důl magie, útoku i kamene +1) → Úder kolosu (zaútočí za 70).
- **Nepodařený experiment** a **Bezedný toulec** – přidávají karty do vlastního balíčku.
- Karta 026 se jmenuje **Odstřelovač**.

### Pravidla
- **Constructed:** hrad začíná na 50 a staví se do 100 (dřív 35 / 70), strop hradeb
  je 40 (dřív 50). Náhodné módy zůstávají na 30 / 70 a hradbách do 50.
- **Constructed s nedokončeným balíčkem:** soupeř má vždy šablonu a tvůj balíček
  se pro hru doplní z vlastněných karet se zachováním poměru surovin.

### Nové
- **Tvorba balíčku jako album:** karty se listují po stránkách 4×2, nahoře filtr
  surovin a vzácnosti, dole cena, hledání a zámek (jen odemčené). Klik kartu přidá,
  podržení otevře detail. Balíček se vybírá v okně po kliknutí na jeho název a má
  ikonu převládající suroviny. Šablona se před přepsáním balíčku zeptá, při odchodu
  s rozdělaným balíčkem se nabídne automatické doplnění.
- **Roguelike:** balíček se sestavuje v Tvorbě balíčku (20 karet, rozpočet vzácností).
- **Profil na záložky:** Přehled (úroveň, statistiky, denní úkoly), Vzhled (ikona,
  hrad, hradby, rub karet), Schopnosti a Debug – ve stejné scéně jako hlavní menu.
- **Otazník s pravidly** u každého režimu v menu Hrát, včetně výhry vyšším hradem.
- **Kontrola celého balíčku** před hrou.
- **Šablony:** nový Mágik, Sabotér, Iluzionista, AI Obránce a Kolos; Kartář
  a Obránce2 odstraněny.
- **Kampaň:** vlastní obrázky Temné citadely a jejích deseti soupeřů.

### Vylepšeno
- **AI:** Chaotická replikace kopíruje jen karty, které za to stojí.
- **Obchod:** po otevření balíčku „Duplikáty +X“ s ikonou prachu, větší číslo
  prachu na duplikátní kartě; nadpis s oddělovačem místo obrázku balíčku.
- **Herní log:** větší jméno a činnost.
- Nadpisy dialogů ve hře a v lobby písmem Cinzel; textury tlačítek bez
  roztažených rohů; toast s odměnami na herní textuře.

### Opraveno
- **Rituál kolosu v rozhodnutích:** Strategická výstavba a další karty vybírající
  z balíčku nabízejí Probuzení i Úder kolosu; Průzkum dolů je už nenabízí.
- **Inspirace a Archmág** se navzájem přepisovaly.
- **Spálená knihovna** na 2 karty v ruce soupeře ukázala jen 1 spálení.
- Rozebraná karta mizí z balíčků; mulligan bez druhého křížku v rohu karty;
  karta při zahazování mizí pod dělicí čarou.
- **Server:** pád jednou zprávou, výběr mimo nabídku, nesbíratelné karty v balíčku.

## [0.4.2] – 2026-09-29

### Nové
- **Zvuky karet:** Chaotický výbuch, Přímý zásah, Ostřelovač, Goblin, Plamenomet,
  Spálená knihovna a Válečný sekyrník mají vlastní zvuk; surovinové karty bez
  vlastního zvuku místo „pop“ tónu nový zvuk, útočné karty náhodně ze 4 zvuků.
- **Herní log:** cena karty (skutečně zaplacená, u X-karet X=n) v kolečku u náhledu,
  odznaky vygenerovaná / combo / zahození, výraznější popis a číslo kola;
  pasivní schopnosti obou stran na začátku hry s ikonou a popisem.
- **Šablony balíčků:** nový Obránce a Sabotér, testovací AI Chaos a AI Útočník.

### Vylepšeno
- **AI:** zahazuje karty, jejichž zahození dá suroviny (Zoufalý žold), když je hned
  využije nebo si tím zpřístupní dražší kartu.
- **Kampaň:** nové pozadí, výběr lokace i detail lokace uvnitř rámu, všech 5 lokací
  vedle sebe, nadpisy písmem Cinzel se zlatým přechodem, oblé rohy karet a záře
  podle stavu (zelená hotovo, žlutá rozehráno, červená zamčeno), přehlednější
  obrazovka výsledku bitvy s portrétem soupeře.
- **Výsledek hry ve všech módech:** nadpis výhry / prohry / remízy písmem Cinzel
  (zlatý / červený / stříbrný) místo poháru a lebky.
- **Texty karet:** sjednocené české i anglické popisy („+1 kámen“ místo „vrátí
  1 kámen“, jedno „Poškodí hrad −N“, doly vždy „důl útoku/magie/kamene“), dlouhé
  anglické popisy zkrácené na 4 řádky karty.
- **Menu:** „Tvorba balíčku“ v angličtině DECKBUILDER; v menu Hrát „Constructed“
  a „Super náhodný mód“.

### Opraveno
- Popis schopnosti **Pevný hrad** (cíl 70 → 75, ne 60 → 65).

## [0.4.1] – 2026-09-26

### Vylepšeno
- **Tvorba balíčku:** přepracovaný panel „Složení balíčku“ a „Mana křivka“ –
  vlastní tmavý podklad, zlaté nadpisy, větší ikony a čísla surovin, výraznější
  proužky, vyšší sloupce mana křivky s počtem karet nad každým a čitelnější osa.

## [0.4.0] – 2026-09-26

### Nové karty
- **Daň z chaosu** (4 chaos, epická) – poškodí hrad −7; máš-li víc chaosu
  než soupeř, ukradne navíc 4 hradu.
- **Chaotická šipka** (1 chaos, běžná, combo) – ukradne 3 hradu. První levný
  chaosový útok a první běžná chaosová karta, kterou lze vyrobit.

### Balanc
- **Chaotický důl** zlevněn ze 4 na 3 magie.
- **Šablony balíčků:** nový **Útočník2**, přepracovaný **Chaos**.
- **Magické bažiny:** upravené startovní suroviny, doly a cíle soupeřů.

### Změny
- **Šípy** přejmenovány na **Déšť šípů**.
- **Sjednocené popisy karet** – stejný efekt se všude píše stejně
  (např. „Poškodí hrad −14." místo „Přímý zásah: hrad −14, ignoruje hradby.").
- **Tvorba balíčku roluje plynule** – obrázky se už nedekódují zbytečně
  zvětšené a na hlavním vlákně (zaseknuté snímky 25 % → 9 %).

### Opravy
- AI už nehraje **Likvidaci** a podobné karty, když není z čeho vybírat
  (prázdný balíček nebo ruka soupeře), a takové karty zahazuje jako první.
- AI v koncovce **ukončí kolo a vyhraje**, když má vyšší hrad a oba balíčky
  jsou prázdné – dřív hrála dál a náskok zbytečně pouštěla.
- Po výbuchu pasti se zahraná karta na okamžik **nevracela zpět do ruky**.
- Kampaň: **„CHAOS to 1"** u soupeře dávalo dva chaosové doly místo jednoho.
- Tvorba balíčku v interním nástroji: seznam karet se už nesráží na nulu.

---

## [0.3.0] – 2026-09-25

### Nové
- **Nová kampaňová lokace „Magické bažiny"** mezi Goblinským táborem a
  Trpasličími horami: 10 soupeřů s vlastními ilustracemi, vlastním hradem,
  hradbou i pozadím bojiště. Soupeři nebijí silou — odsávají
  zdroje, pálí karty z ruky a sypou do balíčku krysy a bomby.
- **Angličtina v celé hře.** Multiplayer (lobby, přihlášení, chyby připojení),
  obchod, žebříček, herní dialogy, aréna, kampaň, profil, tvorba balíčku
  i roguelike — přes 180 textů, které byly dosud napsané natvrdo česky.
  Texty posílané serverem (online log, chybové hlášky) zůstávají česky.
- **„Prohlédnout hru" i v kampani.** Po bitvě se lze vrátit na dohranou desku
  a projít si log, poslední tahy i soupeřovu ruku.
- Profil → DEBUG: přepínač „Celá kampaň odemčena". Obchází jen zámky, skutečný
  postup ani odměny nemění, takže vypnutím se nic neztratí.

### Opravy
- **Pád hry hned po startu** (jen ve verzi 0.2.x z GitHubu po překladech) —
  Android odmítl načíst třídu s příliš mnoha parametry.
- **Vypnutá hudba se konečně vypne.** Hlasitost 0 jen ztišila přehrávač, který
  hrál dál — a některé telefony si ho pak samy zesílily.
- **Magický žolík** nenabízel kartu, kterou šlo vyhrát hru, pokud vyhrávala
  díky podmínce (např. Ostřelovač) nebo součtem dvou efektů.
- **AI zahazuje podle stejných pravidel jako hráč** — 1× za kolo a tah tím
  nekončí. Dřív po zahození přišla o celý tah. Navíc už pozná, že se některé
  karty (Zapomenutá poznámka) vyplatí spíš zahodit než zahrát.
- Kampaň: soupeři měli v balíčcích karty za chaos, na který neměli důl, takže
  je nikdy nezahráli. Opraveno v Magických bažinách.

---

## [0.2.1] – 2026-08-31

### Opravy
- Online: zahraná karta, která si sama vytáhla past (např. **Průzkumník**), už
  se nezatratila beze stopy — objeví se v odhazovacím balíčku i v logu.
- Online: tlačítko po zahrání combo karty teď správně píše „Ukončit combo"
  místo „Ukončit tah".
- Mulligan: tlačítka po odeslání volby jen zešednou, dřív úplně zmizela a
  panel se zmenšil i s kartami.
- Hrad soupeře v kampani (Trpasličí hory a další nové skiny) se už nevznáší
  nad okrajem bojiště.
- Oprava tří ilustrací soupeřů v kampani, kde ořez utínal hlavu.
- AI: karty stavějící hradby a přidávající suroviny se nezahazovaly zbytečně
  často — jejich hodnota se dřív neškálovala podle síly efektu.
- AI: v combo řetězu je pauza mezi kartami 1 s, ale po poslední kartě jen 0,5 s
  (dřív čekala zbytečně dlouho i na konci).
- Build z GitHubu už nevyžaduje podpisový klíč a je rovnou instalovatelný
  (debug build).

### Nové
- Nový vzhled hradu/hradby pro lokace Temná citadela a Dračí impérium,
  Trpasličí hory mají vlastní zimní pozadí bojiště.
- Mimo kampaň (vlastní balíček, super náhodné, roguelike) má soupeř náhodný
  vzhled hradu/hradby místo pořád stejného výchozího.
- Nový hráč dostává při založení účtu 500 zlaťáků místo 300.

---

## [0.2.0] – 2026-08-28

### Balanc
- Zlevněno šest chaosových karet: **Chaotická přeměna** 4→2, **Anarchie** 9→8,
  **Chaotický výbuch** 7→6, **Likvidace** 4→3, **Kletba cen** 3→2,
  **Osudová mince** 2→1.
- **Bouře chaosu** přesunuta z Legendární na Epickou (limit kopií 1→2). Její poměr
  20 poškození za 6 chaosu odpovídá vzácným kartám, ne legendárním.
- **Ohnivá koule** je nově základní karta — dostupná od začátku bez craftění.
  Ve startovním balíčku nahradila 2× Lupiče.

### Opravy
- **Přelíznutí** (líz s plnou rukou) se konečně zobrazuje: spálená karta se objeví
  uprostřed bojiště s plamenem. Offline se neukazovalo, když kartu vyvolal soupeř,
  online ji přebilo následující obnovení stavu.
- **Útočník vidí, které karty soupeři zničil.** Při více ztrátách naráz
  (Spálená knihovna, Prázdná mysl) byla dřív vidět jen poslední.
- **Skrytá bomba** hlásila dvě karty místo jedné (Bomba + Explodovaná bomba).
  Bomba zůstává v balíčku jako placeholder pro cílené odstranění, ale už není
  vidět jako událost.
- Online: soupeřova zahraná karta mohla zmizet i z logu, pokud hned ukončil tah
  a hráč si vzápětí lízl past.
- Karty se v historii zapisovaly dvakrát; líznutí ignorovalo pasivní schopnost
  na větší ruku a spálilo kartu o jednu dřív.
- Popisky 33 karet se rozcházely mezi vestavěným textem a jazykovými balíčky;
  tři z nich uváděly věcně špatné hodnoty.
- Offline log zobrazuje jméno hráče z profilu místo obecného „Hráč".

### Nové
- **Limity kopií se srovnávají samy.** Když se sníží limit karty, přebytečné kopie
  se rozeberou na prach, uložené balíčky se ořežou podle kolekce a hráč dostane
  v Stavitel balíčků přehled, o co přišel. Dřív to vyžadovalo ruční zásah v kódu.
- Mulligan v online hře ukazuje, kolik času zbývá soupeři na rozhodnutí.
- Kampaň: vycentrované názvy na kartách lokací i soupeřů, XP mezi zobrazenými
  odměnami.

---

## [0.1.0] – 2026-05-29

První verzovaný build. Shrnutí dosavadního stavu hry:

### Hra
- Karetní hradní bitva: 4 typy zdrojů (Magie, Útok, Kameny, Chaos), hradby + hrad, doly.
- 176 karet včetně mechanik: doly, X-kost, combo, „toto kolo" buffy, rozhodovací karty,
  krádeže/ničení zdrojů a dolů, klonování, shapeshift, pasti.
- Ikonická legendární karta **Temný mág** (Darkmage), stejnojmenná se hrou.
- Offline hra proti AI (heuristický engine) i online multiplayer.

### Režimy
- Hra proti AI, Aréna (draft), online multiplayer s matchmakingem a ratingem, kampaň.
- Stavitel balíčků, obchod s balíčky karet, profil hráče.

### Lokalizace
- Plně lokalizovatelné UI **i karty** přes soubory `assets/lang/<code>.json`.
- Kompletní čeština (`cs`) a angličtina (`en`) — všech 176 karet (názvy + popisy).
- Komunitní překlady: stačí přidat nový jazykový soubor (viz `lang/TRANSLATION_GUIDE.md`).

### Infrastruktura
- Server-authoritative online hra (WebSocket lobby + game server, Node.js).
- Zavedeno verzování: SemVer, `versionCode`/`versionName`, `PROTOCOL_VERSION` handshake,
  git tagy, tento changelog.

[0.2.1]: https://github.com/Scratch741/Termiti/releases/tag/v0.2.1
[0.2.0]: https://github.com/Scratch741/Termiti/releases/tag/v0.2.0
[0.1.0]: https://github.com/Scratch741/Termiti/releases/tag/v0.1.0
