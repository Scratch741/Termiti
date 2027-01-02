# Katalog karet (výtah)

> Generováno `node tools/card_catalog.js` ze `server/game/cards.js` + `assets/lang/cs.json`. **Neupravovat ručně** – po změně karet přegenerovat.
> Před návrhem nové karty nebo změny balancu VŽDY porovnat s kartami stejné suroviny a ceny tady.

Karet: 281 (útok 70, magie 87, kámen 64, chaos 60). Rarita: C obyčejná, R vzácná, E epická, L legendární. ⚡ = combo. „body“ = hrubý součet efektu (viz níže), jen u karet z jednoduchých efektů.

## Kolik efektu dá 1 surovina (jednoduché karty)

Body = útok na hráče ×1, přímo hrad ×1,3, krádež hradu ×2, hrad +1 ×1,1, hradby +1 ×0,7, zboření hradeb ×0,5, surovina ×0,5, krádež suroviny ×0,9, odčerpání ×0,4, důl ×4,5, líz ×3, combo +1,5. Bez podmínek a zahození.

| Surovina | cena 1–2 | 3–4 | 5–6 | 7–8 | 9+ |
|---|---|---|---|---|---|
| útok | 3.8 b./sur. (n=7) | 2.5 b./sur. (n=14) | 2.8 b./sur. (n=6) | 2.4 b./sur. (n=2) | 2.2 b./sur. (n=3) |
| magie | 3.0 b./sur. (n=12) | 1.5 b./sur. (n=17) | 2.1 b./sur. (n=10) | 2.5 b./sur. (n=4) | 2.7 b./sur. (n=1) |
| kámen | 3.2 b./sur. (n=8) | 2.4 b./sur. (n=12) | 2.4 b./sur. (n=7) | 2.3 b./sur. (n=3) | 2.1 b./sur. (n=4) |
| chaos | 2.7 b./sur. (n=3) | 3.0 b./sur. (n=3) | 3.3 b./sur. (n=4) | 2.3 b./sur. (n=1) | 3.1 b./sur. (n=3) |

Medián. Dražší karty dávají za surovinu víc (platí se i tah). Chaos se těží pomaleji, proto jeho karty dávají víc za kus.

## Čisté efekty podle ceny

- **Zaútočí za N:** Kostlivec 1 útok⚡ → 4; Rychlý útok 2 útok⚡ → 6; Silný úder 4 útok → 12; Bouře chaosu 6 chaos → 20
- **Poškodí hrad −N:** Déšť šípů 1 útok⚡ → 3; Přímý zásah 3 útok → 8; Ohnivá koule 3 magie → 8; Chaotický výbuch 6 chaos → 14
- **Hrad +N:** Záplata 1 kámen⚡ → 3; Posila hradu 2 kámen → 5; Renovace 3 kámen → 7; Zázrak chaosu 5 chaos → 15; Citadela 6 kámen → 13; Královská obnova 7 kámen → 15; Obnova království 14 kámen → 25
- **Hradby +N:** Obranný val 0 kámen⚡ → 4; Rychlá hradba 2 kámen⚡ → 7; Chaotický štít 4 chaos → 17; Kamenný val 4 kámen → 13; Mohutná věž 5 kámen → 15; Masivní zeď 6 kámen → 18
- **Surovina +N:** Chaotická jiskra 0 chaos⚡ → 2; Magie 0 magie⚡ → 2; Zásoby kamene 1 magie⚡ → 3; Mobilizace 1 magie⚡ → 3; Rychlá magie 1 magie⚡ → 4; Krvavá oběť 1 magie⚡ → 3; Temný rituál 2 magie⚡ → 5; Obchod s kamenem 2 kámen → 5; Vojenský rozkaz 3 magie⚡ → 6; Stavební boom 3 magie⚡ → 6

## Útok

| id | Karta | Cena | R | Popis | body |
|---|---|---|---|---|---|
| 101 | Náhlá smrt | X | L | Spotřebuje veškerý útok. Poškodí hrad −X/2. |  |
| 130 | Rabování ⚡ | 0 | R | Útok +2, kámen −2. [Combo] | 1.5 |
| 008 | Déšť šípů ⚡ | 1 | C | Poškodí hrad −3. [Combo] | 5.4 |
| 019 | Zápalné šípy ⚡ | 1 | C | Poškodí hradby −5. [Combo] | 4.0 |
| 046 | Goblin | 1 | R | Zaútočí za 2, ukradni 1 magii, chaos +1. | 3.4 |
| 166 | Kostlivec ⚡ | 1 | C | Zaútočí za 4. [Combo] | 5.5 |
| C43 | Nájezd ⚡ | 1 | E | Zaútočí za 2. Příští karta, kterou zahraješ, se chová jako [Combo]. [Combo] |  |
| 001 | Rychlý útok ⚡ | 2 | C | Zaútočí za 6. [Combo] | 7.5 |
| 027 | Válečné bubny | 2 | R | Zaútočí za 3. Aura (2): za každou zahranou kartu ÚTOK útok +2. |  |
| 055 | Poslední vzdor | 2 | E | Zaútočí za 3, útok +1. Pokud máš <5 hradeb, poškodí hrad −8. |  |
| 125 | Válečný zápal | 2 | R | Zaútočí za 5. Aura (2): za každou zahranou kartu ÚTOK chaos +2. |  |
| 132 | Zoufalý žold | 2 | R | Zaútočí za 6. / Zahození: útok +3. | 6.0 |
| 155 | Hlava hydry ⚡ *(jen vložená)* | 2 | C | Zaútočí za 8. [Combo] | 9.5 |
| 196 | Otrávený šíp | 2 | C | Zaútočí za 3. Kletba (2): hrad −2. |  |
| 199 | Pavoučí síť | 2 | E | Zaútočí za 4. Kletba (2): jen 1 karta za tah. |  |
| B17 | Duch Deathhanda ⚡ *(jen vložená)* | 2 | E | Ukradni 4 hradu. [Combo] | 9.5 |
| B18 | Duch Blackhanda ⚡ *(jen vložená)* | 2 | E | Poškodí hrad −6. [Combo] | 9.3 |
| D04 | Bojová taktika | 2 | C | Zaútočí za 4. Lízni 1 kartu. | 7.0 |
| 006 | Převaha síly | 3 | R | Pokud máš více útoku než soupeř, poškodí hrad −10. |  |
| 020 | Beranidlo ⚡ | 3 | R | Poškodí hradby −12. [Combo] | 7.5 |
| 022 | Přímý zásah | 3 | R | Poškodí hrad −8. | 10.4 |
| 025 | Protiútok | 3 | R | Pokud máš <10 hradeb, poškodí hrad −10. |  |
| 026 | Odstřelovač | 3 | E | Poškodí hrad −5. Pokud máš >5 útoku, znovu poškodí hrad −5. |  |
| 047 | Ogr | 3 | C | Zaútočí za 9, útok +1. | 9.5 |
| 049 | Jed | 3 | R | Zaútočí za 3, soupeř ztratí 3 magie, chaos +2. | 5.2 |
| 053 | Plamenomet | 3 | C | Poškodí hradby −10, útok +2. | 6.0 |
| 056 | Nájezdník | 3 | R | Ukradni 3 útoku, zaútočí za 4. | 6.7 |
| 098 | Hod cihlou | 3 | R | Vlastní hradby −4, zaútočí za 11. | 8.2 |
| 109 | Rekrut ⚡ | 3 | R | Rozhodnutí: Vyber si 1 kartu ÚTOK ze hry. Zlevni ji o 2. [Combo] |  |
| 123 | Momentum | 3 | E | Zaútočí za 2 + 4 za každou kartu ÚTOK zahranou v tomto tahu. |  |
| 136 | Poslední výpad | 3 | R | Zaútočí za 10. / Zahození: hradby −4. | 10.0 |
| 144 | Průlom | 3 | E | Zaútočí za 7. Pokud zasáhne hrad, lízni 1 kartu a [Combo]. |  |
| 161 | Kovárna | 3 | C | Aura (3): útok +3. |  |
| 164 | Válečná rada ⚡ | 3 | R | Rozhodnutí: zaútočí za 6, hradby +8, nebo útok +5. [Combo] |  |
| 189 | Praporečník | 3 | R | Zaútočí za 8. Lízni kartu s aurou. / Zahození: získáš náhodnou kartu s aurou. |  |
| 194 | Bořitel svatyní ⚡ | 3 | R | Zaútočí za 7. Zruš soupeři náhodnou auru. [Combo] |  |
| 007 | Silný úder | 4 | C | Zaútočí za 12. | 12.0 |
| 017 | Válečný sekyrník | 4 | R | Zaútočí za 8, ukradni 2 útoku. | 9.8 |
| 024 | Berserk | 4 | R | Pokud máš <5 hradeb, poškodí hrad −12. |  |
| 048 | Upír ⚡ | 4 | R | Zaútočí za 6, magie +3. [Combo] | 9.0 |
| 050 | Podkopání hradeb | 4 | R | Zaútočí za 8, soupeř ztratí 4 kameny. | 9.6 |
| 104 | Válečný trénink | 4 | R | Zaútočí za 5, důl útoku +1. | 9.5 |
| 119 | Válečný pokřik ⚡ | 4 | E | Zaútočí za 7. Dostaneš náhodnou kartu ÚTOK do ruky. [Combo] |  |
| 158 | Polní tábor | 4 | R | Zaútočí za 5. Aura (2): zaútočí za 5. |  |
| 179 | Krvácení | 4 | R | Zaútočí za 4. Kletba (3): hrad −3. |  |
| 198 | Obří pavouk | 4 | E | Zaútočí za 9. Pokud má soupeř kletbu, zaútočí za dalších 7. / Zahození: zamíchej kletbu do balíčku. |  |
| D06 | Elitní zvěd | 4 | C | Zaútočí za 8. Lízni 1 kartu. | 11.0 |
| 023 | Dvojitý úder | 5 | E | Poškodí hrad −7, zaútočí za 7. | 16.1 |
| 054 | Válečný pochod | 5 | R | Zaútočí za 13, útok +2. | 14.0 |
| 079 | Obléhání | 5 | E | Zaútočí za 14, soupeř ztratí 3 magie, chaos +2. | 16.2 |
| 181 | Kostlivý vojevůdce | 5 | E | Zaútočí za 11. Dostaneš 2 Kostlivce do ruky. |  |
| 187 | Válečný kněz | 5 | E | Zaútočí za 9. Sešle na tebe náhodnou auru. |  |
| 188 | Lovec duší | 5 | E | Zaútočí za 10. Rozhodnutí: Vyber si 1 kletbu a sešli ji. |  |
| B02 | Shinta a Zage *(jen vložená)* | 5 | E | Zaútočí za 6. Zaútočí za 6. Kletba (2): hrad −2. |  |
| B10 | Pomsti mě, bratře *(jen vložená)* | 5 | E | Zaútočí za 9. Pokud máš <25 hradu, poškodí hrad −9. |  |
| 021 | Dělostřelectvo | 6 | R | Zaútočí za 15. Kletba (1): soupeřův důl kamene nevyrábí. |  |
| 100 | Krvavý úder | 6 | E | Zaútočí za 7, ukradni 4 hradu. | 15.0 |
| 146 | Lámač bran | 6 | R | Poškodí hradby −18, pak zaútočí za 6. | 15.0 |
| 154 | Hydra | 6 | E | Zaútočí za 15. / Zahození: zamíchej do balíčku 3 Hlavy hydry. | 15.0 |
| B05 | Nikam neutečeš *(jen vložená)* | 6 | E | Zaútočí za 15. Kletba (1): jen 1 karta za tah. |  |
| B11 | Černá ruka *(jen vložená)* | 6 | E | Poškodí hrad −8. Kletba (3): hrad −3. |  |
| B19 | Naštvaný Astaroth *(jen vložená)* | 6 | E | Zaútočí za 9. Pokud máš <25 hradu, hrad +12. Kletba (2): útoky způsobují o 3 menší poškození. |  |
| 131 | Invaze | 7 | E | Zaútočí za 9. Znič 1 důl kamene. |  |
| 145 | Žoldnéřská skupina | 7 | R | Zaútočí za 17. / Zahození: útok +3. | 17.0 |
| 143 | Velké zemětřesení | 8 | L | Zničí všechny hradby – soupeřovy i tvoje. Pak zaútočí za 10. | 2.0 |
| 169 | Kostěný drak | 8 | E | Zaútočí za 10 + ½ odhazovacího balíčku. |  |
| 078 | Upíří drak | 10 | L | Poškodí hrad −10, ukradni 4 magie a 4 útoku, chaos +3. | 21.7 |
| 051 | Drak | 11 | L | Zaútočí za 14, poškodí hrad −8, chaos +3. | 25.9 |
| 052 | Démon | 14 | L | Poškodí hrad −18. Chaos +4. | 25.4 |
| 142 | Úder kolosu *(jen vložená)* | 20 | L | Zaútočí za 70. | 70.0 |

## Magie

| id | Karta | Cena | R | Popis | body |
|---|---|---|---|---|---|
| 004 | Magie ⚡ | 0 | R | Magie +2. [Combo] | 2.5 |
| 103 | Magické rozdělení | X | L | Spotřebuje veškerou magii. Útok +X/2, kámen +X/2. |  |
| 011 | Zásoby kamene ⚡ | 1 | R | Kámen +3. [Combo] | 3.0 |
| 012 | Mobilizace ⚡ | 1 | R | Útok +3. [Combo] | 3.0 |
| 037 | Rychlá magie ⚡ | 1 | R | Magie +4. [Combo] | 3.5 |
| 137 | Zapomenutá poznámka | 1 | R | Magie +2. / Zahození: lízni 1 kartu. | 1.0 |
| C04 | Krádež chaosu ⚡ | 1 | R | Ukradni 3 chaosu. [Combo] | 4.2 |
| C25 | Nestabilní vír ⚡ | 1 | R | Chaos +2, magie +2. [Combo] | 3.5 |
| C26 | Krvavá oběť ⚡ | 1 | R | Chaos +3. [Combo] | 3.0 |
| C28 | Chaotická trofej ⚡ | 1 | R | Ukradni 2 útoku, chaos +2. [Combo] | 4.3 |
| 040 | Alchymie | 2 | R | Pokud máš >4 magie, útok +8. |  |
| 065 | Zloděj | 2 | C | Ukradni 4 útoku. | 3.6 |
| 066 | Kamenná daň | 2 | C | Ukradni 4 kameny. | 3.6 |
| 067 | Sabotér | 2 | R | Rozhodnutí: Soupeř ztratí 4 magie, útoku, kamene nebo chaosu. |  |
| 068 | Demoralizace | 2 | R | Soupeř ztratí 4 útoku, lízni 1 kartu. | 4.6 |
| 110 | Vzpomínka | 2 | E | Rozhodnutí: Vyber si 1 kartu z odhazovacího balíčku. |  |
| 111 | Intuice | 2 | E | Rozhodnutí: Prohledej vlastní balíček a vyber si 1 kopii karty. |  |
| 115 | Studna vědomostí ⚡ | 2 | E | Oba hráči líznou 2 karty. [Combo] |  |
| 117 | Průzkum dolů ⚡ | 2 | E | Rozhodnutí: Vyber si 1 ze 4 různých dolů. [Combo] |  |
| 120 | Hromadná sleva | 2 | E | Všechny karty v tvé ruce zlevní o 1. |  |
| 124 | Alchymistova volba ⚡ | 2 | R | Rozhodnutí: magie, útok, kámen nebo chaos +4. [Combo] |  |
| 126 | Magický proud | 2 | E | Chaos +3. Aura (2): za každou zahranou kartu MAGIE chaos +2. |  |
| 153 | Kámen mudrců ⚡ | 2 | L | Přeměň celou zásobu jedné suroviny na jinou. [Combo] |  |
| 159 | Očista | 2 | R | Zruší všechny kletby na tobě. / Zahození: magie +2. |  |
| 173 | Věčný plamen ⚡ | 2 | E | Tvé aury vydrží o 2 kola déle. [Combo] / Zahození: získáš náhodnou auru. |  |
| C24 | Temný rituál ⚡ | 2 | R | Chaos +5. [Combo] | 4.0 |
| C27 | Odraz magie | 2 | R | Pokud máš >5 magie, chaos +7. |  |
| C42 | Klon ⚡ | 2 | L | Zkopíruje efekt poslední karty, co jsi zahrál. Cena +1. [Combo] |  |
| D01 | Průzkumník ⚡ | 2 | R | Lízni 1 kartu. Zruš soupeři náhodnou auru. [Combo] |  |
| D08 | Vize | 2 | R | Rozhodnutí: vezmi 1 ze 4 horních karet balíčku, zlevni ji o 2. |  |
| 003 | Ohnivá koule | 3 | R | Poškodí hrad −8. | 10.4 |
| 013 | Magický pramen | 3 | R | Důl magie +1. | 4.5 |
| 014 | Kamenolom | 3 | R | Důl kamene +1. | 4.5 |
| 015 | Výcvikový tábor | 3 | R | Důl útoku +1. | 4.5 |
| 038 | Vojenský rozkaz ⚡ | 3 | R | Útok +6. [Combo] | 4.5 |
| 039 | Stavební boom ⚡ | 3 | R | Kámen +6. [Combo] | 4.5 |
| 041 | Magické trio ⚡ | 3 | R | Magie +2, útok +2, kámen +2. [Combo] | 4.5 |
| 071 | Špión | 3 | E | Ukradni 1 od každého zdroje. Chaos +2. | 4.6 |
| 077 | Přeměna magie | 3 | R | Pokud máš >8 magie, útok +10. |  |
| 113 | Goblin šaman ⚡ | 3 | R | Rozhodnutí: Vyber si 1 kartu MAGIE ze hry. Zlevni ji o 2. [Combo] |  |
| 163 | Ochromení | 3 | R | Kletba (2): útoky způsobují o 3 menší poškození. |  |
| 165 | Kronikář věků | 3 | E | Rozhodnutí: zamíchej 2 kopie karty z odhazovacího balíčku. |  |
| 167 | Vyvolání nemrtvých | 3 | E | Dostaneš 3 Kostlivce do ruky. / Zahození: zamíchej 2 Kostlivce. |  |
| 170 | Kniha zaklínadel ⚡ | 3 | R | Rozhodnutí: Vyber si 1 kartu s aurou ze hry. Zlevni ji o 2. [Combo] |  |
| 171 | Svatyně | 3 | C | Aura (3): magie +3. |  |
| 192 | Kniha kleteb ⚡ | 3 | R | Rozhodnutí: Vyber si 1 kartu s kletbou ze hry. Zlevni ji o 2. [Combo] |  |
| C02 | Entropie | 3 | R | Chaos +5. Soupeř ztratí 2 magie. | 3.3 |
| C03 | Chaotický důl | 3 | L | Důl chaosu +1. | 4.5 |
| C41 | Zrcadlo ⚡ | 3 | E | Zkopíruje efekt poslední soupeřovy karty. [Combo] |  |
| D02 | Věštba | 3 | R | Lízni 2 karty. | 6.0 |
| D09 | Inspirace ⚡ | 3 | E | Toto kolo: za každou další zahranou kartu MAGIE lízni 1. [Combo] |  |
| 069 | Dvojitý agent | 4 | E | Ukradni 3 magie a 3 útoku, chaos +2. | 6.4 |
| 070 | Krize zásobování | 4 | R | Soupeř ztratí 5 kamenů a 5 útoku. | 4.0 |
| 072 | Zbrojnice | 4 | R | Útok +2, důl útoku +1. | 5.5 |
| 073 | Škola magie | 4 | R | Magie +2, důl magie +1. | 5.5 |
| 074 | Tržiště ⚡ | 4 | R | Magie +3, útok +3, kámen +3. [Combo] | 6.0 |
| 107 | Prokletí | 4 | E | Zaútočí za 3, chaos +2. Kletba (2): ztratíš 2 útoku a 2 kameny. |  |
| 118 | Magický žolík ⚡ | 4 | L | Rozhodnutí: Vyber si kartu, která se hodí do situace. [Combo] |  |
| 162 | Hvězdná observatoř | 4 | R | Aura (3): lízni 1 kartu. |  |
| 193 | Probuzení run | 4 | E | Rozhodnutí: Spusť 1 auru ze hry. / Zahození: zamíchej 2 karty s aurou. |  |
| 195 | Zloděj run | 4 | E | Rozhodnutí: Ukradni soupeři 1 auru. Pokud žádnou nemá, chaos +3. |  |
| C31 | Chaotický výměník | 4 | E | Chaos +4, soupeř ztratí 2 od každého zdroje. | 5.2 |
| 016 | Velký pramen | 5 | E | Doly magie +2. | 9.0 |
| 042 | Velký kamenolom | 5 | E | Doly kamene +2. | 9.0 |
| 043 | Výcvikové centrum | 5 | E | Doly útoku +2. | 9.0 |
| 156 | Neprůrazná magie | 5 | E | Aura (1): Do tvého dalšího tahu nepřijdeš o hrad ani hradby. Nelze prodloužit. |  |
| 168 | Nemrtvá legie | 5 | E | Aura (3): zaútočí za 5 a zamíchá do balíčku 1 Kostlivce. |  |
| 176 | Pijavice | 5 | E | Kletba (3): ukradne 3 hradu. |  |
| B03 | Dimenze stínů *(jen vložená)* | 5 | E | Dostaneš 2 Kostlivce do ruky. Kletba (2): útoky způsobují o 4 menší poškození. |  |
| B12 | Povstaňte, bratři *(jen vložená)* | 5 | L | Dostaneš do ruky Ducha Deathhanda a Ducha Blackhanda. Sešle na soupeře náhodnou kletbu. |  |
| C29 | Bouřlivá mysl | 5 | E | Chaos +3, důl chaosu +1. | 6.0 |
| D03 | Kronika | 5 | E | Lízni 3 karty. | 9.0 |
| D07 | Tajná knihovna | 5 | E | Lízni 2 karty. Důl magie +1. | 10.5 |
| 044 | Trifekta dolů | 6 | E | Důl magie, útoku i kamene +1. | 13.5 |
| 075 | Rozmach těžby | 6 | E | Doly magie +2, důl kamene +1. | 13.5 |
| 076 | Vojenská základna | 6 | E | Doly útoku +2, důl kamene +1. | 13.5 |
| 127 | Pyroblast | 6 | E | Poškodí hrad −10, soupeř ztratí 2 magie. | 13.8 |
| 045 | Očarované doly | 7 | L | Doly magie +3. | 13.5 |
| 147 | Meteor | 7 | E | Poškodí hradby −14, poškodí hrad −8. | 17.4 |
| 175 | Lich | 7 | L | Zaútočí za 8, zamíchá 3 Kostlivce. Aura (∞): útok Kostlivců +4. |  |
| B06 | Krevní pečeť *(jen vložená)* | 7 | L | Ukradni 4 hradu. Kletba (3): ukradne 3 hradu. |  |
| C30 | Chrám chaosu | 7 | L | Doly chaosu +2. | 9.0 |
| 099 | Temný přenos | 8 | E | Ukradni 10 hradu. | 20.0 |
| 128 | Archmág ⚡ | 9 | L | Lízni 3 karty. Všechny karty v tvé ruce zlevní o 2. [Combo] |  |
| 080 | Velkovýroba | 10 | L | Důl magie, útoku i kamene +2. | 27.0 |
| 152 | Nekromant | 10 | E | Zaútočí za počet karet ve tvém odhazovacím balíčku. |  |
| 141 | Probuzení kolosu *(jen vložená)* | 20 | L | Důl magie, útoku i kamene +1. Zamíchá Úder kolosu do tvého balíčku. |  |

## Kámen

| id | Karta | Cena | R | Popis | body |
|---|---|---|---|---|---|
| 058 | Obranný val ⚡ | 0 | R | Hradby +4. [Combo] | 4.3 |
| 102 | Kamenný příval | X | L | Spotřebuje veškerý kámen. Hrad +X/2. |  |
| 028 | Záplata ⚡ | 1 | C | Hrad +3. [Combo] | 4.8 |
| 129 | Příprava | 1 | R | Hradby +2, hrad +2. Zlevní náhodnou kartu STAVBA v ruce o 2. |  |
| 178 | Stavbyvedoucí | 1 | R | Hrad +3. Aura (3): zlevní 1 kartu STAVBA v ruce o 1. |  |
| 005 | Posila hradu | 2 | C | Hrad +5. | 5.5 |
| 010 | Palisáda | 2 | C | Hradby +6, kámen +1. | 4.7 |
| 029 | Opevnění | 2 | C | Hradby +6, hrad +3. | 7.5 |
| 033 | Zemní val | 2 | R | Pokud máš <8 hradeb, hradby +11. |  |
| 061 | Tunely | 2 | R | Hrad +4. Kletba (1): soupeřův důl útoku nevyrábí. |  |
| 081 | Rychlá hradba ⚡ | 2 | C | Hradby +7. [Combo] | 6.4 |
| 092 | Strategická výstavba | 2 | E | Hradby +5. Vyber si 1 kartu z horních 4 karet svého balíčku. |  |
| 095 | Obchod s kamenem | 2 | C | Kámen +5. | 2.5 |
| 150 | Tajná zásoba | 2 | R | Hradby +6. / Zahození: lízni 1 kartu. | 4.2 |
| D05 | Stavební plány ⚡ | 2 | R | Hradby +4. Lízni 1 kartu. [Combo] | 7.3 |
| 002 | Kamenná zeď | 3 | C | Hradby +9, kámen +1. | 6.8 |
| 031 | Renovace | 3 | C | Hrad +7. | 7.7 |
| 034 | Opravář | 3 | R | Pokud máš >15 hradeb, hrad +9. |  |
| 035 | Základní kámen | 3 | C | Hradby +6, hrad +4. / Zahození: kámen +1. | 8.6 |
| 036 | Hradní příkop | 3 | R | Hradby +7. Pokud máš <35 hradu, hradby +5. |  |
| 057 | Bašta | 3 | C | Hradby +3, hrad +5. | 7.6 |
| 064 | Zásobník | 3 | R | Pokud máš <40 hradu, hrad +10. |  |
| 083 | Nouzové opevnění | 3 | R | Pokud máš <10 hradeb, hradby +14. |  |
| 091 | Barikády | 3 | R | Hradby +9. Soupeř ztratí 2 útoku. | 7.1 |
| 093 | Cihla na cihlu ⚡ | 3 | E | Hrad +5. Toto kolo: za každou zahranou kartu STAVBA hrad +3. [Combo] |  |
| 094 | Sklad materiálu ⚡ | 3 | R | Hradby +6, kámen +2. [Combo] | 6.7 |
| 112 | Stavitel ⚡ | 3 | R | Rozhodnutí: Vyber si 1 kartu STAVBA ze hry. Zlevni ji o 2. [Combo] |  |
| 138 | Podkopané valy | 3 | R | Hradby +7, soupeř ztratí 3 kameny. / Zahození: hradby −5. | 6.1 |
| 160 | Strážní oheň | 3 | C | Hrad +4. Aura (2): hrad +3. |  |
| 172 | Kamenická huť | 3 | C | Aura (3): kámen +3. |  |
| 197 | Rozbahněná cesta | 3 | C | Hradby +6. Kletba (2): útoky způsobují o 2 menší poškození. |  |
| 009 | Pevné základy | 4 | C | Hrad +8, kámen +1. | 9.3 |
| 030 | Kamenný val | 4 | C | Hradby +13. | 9.1 |
| 059 | Pevnostní hrad | 4 | R | Hradby +4, hrad +6, soupeř ztratí 1 útok. | 9.8 |
| 084 | Velká oprava | 4 | C | Hradby +5, hrad +7. | 11.2 |
| 088 | Zesílené hradby | 4 | R | Hradby +10. Pokud máš >30 hradu, hradby +6 navíc. |  |
| 089 | Architekt | 4 | R | Hradby +5, důl kamene +1. | 8.0 |
| 122 | Stavební posila ⚡ | 4 | E | Hrad +7. Dostaneš náhodnou kartu STAVBA do ruky. [Combo] |  |
| 157 | Cech stavitelů | 4 | R | Aura (3): hradby +7. |  |
| 190 | Runový kameník | 4 | E | Hradby +5. Rozhodnutí: Vyber si 1 auru a spusť ji. |  |
| 191 | Prokletá brána | 4 | E | Hradby +8. Aura (2): když soupeř zaútočí, dostane náhodnou kletbu (1× za tah). |  |
| B01 | Ohnivý kruh *(jen vložená)* | 4 | E | Hradby +9. Aura (2): zaútočí za 3. |  |
| 018 | Mohutná věž | 5 | R | Hradby +15. | 10.5 |
| 062 | Obranná aliance | 5 | R | Hradby +7, hrad +5, kámen +2. | 11.4 |
| 063 | Věž strážní | 5 | R | Hradby +11, důl kamene +1. | 12.2 |
| 086 | Zednická rota | 5 | R | Hradby +8, hrad +6. | 12.2 |
| 182 | Hradní kaple | 5 | R | Hrad +9. Zruší všechny kletby na tobě. |  |
| 183 | Strážní věže | 5 | R | Hradby +13. Kletba (2): soupeř ztratí 3 útoku. |  |
| B07 | Sinisterova pomoc *(jen vložená)* | 5 | L | Hrad +9. Aura (2): hrad +3. |  |
| 032 | Citadela | 6 | R | Hrad +13. | 14.3 |
| 082 | Masivní zeď | 6 | R | Hradby +18. | 12.6 |
| 087 | Pevnost | 6 | R | Hradby +10, hrad +8. | 15.8 |
| 174 | Oltář světla | 6 | E | Hrad +6. Aura (3): hrad +3, hradby +3. |  |
| 085 | Královská obnova | 7 | R | Hrad +15. | 16.5 |
| 090 | Rozšíření těžby | 7 | E | Doly kamene +2. | 9.0 |
| 151 | Živá hradba | 7 | L | Zboří své hradby a zaútočí za ně. / Zahození: hradby −8. |  |
| 139 | Pohlcení hradeb | 8 | L | Převede všechny hradby na hrad. / Zahození: hrad −8. |  |
| 148 | Obléhací věž | 8 | E | Hradby +12, zaútočí za 10. | 18.4 |
| 200 | Poslední svého rodu | 8 | L | Pokud v balíčku nemáš dvě stejné karty, nastav svůj hrad a hradby na počáteční hodnoty. |  |
| 149 | Katedrála | 9 | E | Hrad +15. Lízni 2 karty. | 22.5 |
| 060 | Chrám | 10 | E | Hrad +18, kámen +2. | 20.8 |
| 096 | Nedobytná pevnost | 10 | L | Hradby +18, hrad +8. | 21.4 |
| 097 | Obnova království | 14 | L | Hrad +25. | 27.5 |
| 140 | Prastarý kolos | 20 | L | Hradby +15, hrad +10. Zamíchá Probuzení kolosu do tvého balíčku. |  |

## Chaos

| id | Karta | Cena | R | Popis | body |
|---|---|---|---|---|---|
| C01 | Chaotická jiskra ⚡ | 0 | R | Chaos +2. [Combo] | 2.5 |
| C34 | Shapeshifter | 0 | E | Na začátku každého tahu se promění v náhodnou kartu ze hry. |  |
| C37 | Bomba *(jen vložená)* | 0 | C | VÝBUCH! Hrad −5. (past – spustí se při líznutí) |  |
| C38 | Explodovaná bomba *(jen vložená)* | 0 | C | Okamžitě zahraj. Lízni kartu a −5 hradu. |  |
| 135 | Osudová mince | 1 | E | Ukradni 3 chaosu. / Zahození: chaos +2. | 2.7 |
| C21 | Bezedný toulec | 1 | R | Přidej 3 kopie 'Déšť šípů' do svého balíčku. |  |
| C23 | Nepodařený experiment | 1 | E | Zamíchá 3× Shapeshifter do tvého balíčku. |  |
| C45 | Chaotická šipka ⚡ | 1 | R | Ukradni 3 hradu. [Combo] | 7.5 |
| C48 | Krvavý pakt ⚡ | 1 | E | Vlastní hrad −4, chaos +4. Lízni 1 kartu. [Combo] | 2.1 |
| 116 | Chaotická replikace ⚡ | 2 | E | Toto kolo: příští karta kromě Chaotické replikace se po zahrání 2× zkopíruje do balíčku. [Combo] |  |
| 121 | Kletba cen | 2 | E | Kletba (1): karty v ruce zdraží o 1. |  |
| 177 | Prokletý idol | 2 | E | Zaútočí za 3. Sešle na soupeře náhodnou kletbu. |  |
| 180 | Krysí doupě | 2 | R | Poškodí hrad −4. Zamíchá 1× Zamořená Krysa do soupeřova balíčku. |  |
| 202 | Výbuch krys *(jen vložená)* | 2 | L | Zamořené krysy v soupeřově ruce a balíčku vybuchnou. Za každou: hrad −4, hradby −4. |  |
| C22 | Chaos manufaktura | 2 | E | Přidej 2 kopie 'Chaotický výbuch' do svého balíčku. |  |
| C35 | Chaotická přeměna | 2 | E | Přemění 1 tvůj DŮL MAGIE na DŮL CHAOSU (min. 1). |  |
| 108 | Likvidace | 3 | E | Rozhodnutí: Nahlédni do soupeřova balíku a zahoď 1 kartu. |  |
| 114 | Chaotický mudrc ⚡ | 3 | R | Rozhodnutí: Vyber si 1 kartu CHAOS ze hry. Zlevni ji o 2. [Combo] |  |
| 133 | Zamořené krysy | 3 | E | Zamíchá 3× Zamořená Krysa do soupeřova balíčku. |  |
| 134 | Zamořená Krysa *(jen vložená)* | 3 | C | Bez efektu. / Zahození: hrad i hradby −4. |  |
| B04 | Živým vstup zakázán *(jen vložená)* | 3 | E | Znič 1 náhodnou kartu ze soupeřovy ruky. Kletba (1): jen 1 karta za tah. |  |
| C17 | Telekineze | 3 | E | Ukradni 1 náhodnou kartu ze soupeřovy ruky. |  |
| C32 | Vzájemná zkáza | 3 | E | Poškodí hrad −10, vlastní hrad −10. | 2.0 |
| B09 | Budeme si hrát *(jen vložená)* | 4 | E | Zamíchej 2 BOMBY do soupeřova balíčku. Dostaneš 2 Kostlivce do ruky. |  |
| C07 | Chaotický štít | 4 | R | Hradby +17. | 11.9 |
| C11 | Chaos a řád | 4 | R | Hrad +8, hradby +8. | 14.4 |
| C19 | Spálená knihovna | 4 | E | Znič 2 náhodné karty ze soupeřovy ruky. |  |
| C36 | Skrytá bomba | 4 | E | Zamíchá 3 BOMBY do soupeřova balíčku. Po líznutí bomby HRAD −5. |  |
| C40 | Zákeřný špeh | 4 | E | Vidíš celou soupeřovu ruku. Vyber jednu kartu a ukradni ji. |  |
| C44 | Daň z chaosu | 4 | E | Poškodí hrad −7. Pokud máš více chaosu než soupeř, ukradni 4 hradu. |  |
| C49 | Krvavý měsíc | 4 | E | Zaútočí za 8. Aura (2): poškození +3. |  |
| C50 | Mor | 4 | R | Poškodí hrad −5. Kletba (3): hrad −3. |  |
| C51 | Propadlina | 4 | R | Poškodí hrad −6. Kletba (3): hradby −6. |  |
| 185 | Temný kodex | 5 | L | Dostaneš do ruky 2 náhodné karty kleteb. Aura (∞): tvé kletby vydrží o 1 kolo déle. |  |
| 201 | Krysař | 5 | L | Zamíchá 4× Zamořená Krysa do soupeřova balíčku a Výbuch krys do tvého. |  |
| B14 | Vysátá duše *(jen vložená)* | 5 | E | Ukradni 1 náhodnou kartu ze soupeřovy ruky. Ukradni 4 hradu. |  |
| B16 | Absolutní moc *(jen vložená)* | 5 | L | Vlastní hrad −6. Důl magie, útoku i kamene +1. Aura (2): poškození +3. |  |
| C08 | Zázrak chaosu | 5 | L | Hrad +15. | 16.5 |
| C13 | Sabotáž | 5 | E | Znič 1 důl magie. Kletba (2): soupeřův důl magie nevyrábí. |  |
| C14 | Ničení kamenolomu | 5 | E | Znič 1 důl kamene. Kletba (2): soupeřův důl kamene nevyrábí. |  |
| C15 | Zákeřnost | 5 | E | Znič 1 důl útoku. Kletba (2): soupeřův důl útoku nevyrábí. |  |
| C18 | Krádež osudu | 5 | L | Ukradni 2 náhodné karty ze soupeřovy ruky. |  |
| 184 | Sinister | 6 | L | Zaútočí za 8. Sešle na soupeře 3 náhodné kletby. |  |
| B08 | Morová cela *(jen vložená)* | 6 | E | Poškodí hrad −6. Zamíchej 2 Zamořené krysy do soupeřova balíčku. Kletba (3): hrad −3. |  |
| C05 | Chaotický výbuch | 6 | E | Poškodí hrad −14. | 18.2 |
| C06 | Bouře chaosu | 6 | E | Zaútočí za 20. | 20.0 |
| C46 | Entropická vlna | 6 | R | Poškodí hrad −7, soupeř ztratí 3 od každého zdroje. | 13.9 |
| 186 | Prokletá koruna | 7 | L | Sešle na soupeře kletbu. Zamíchá 3 kletby do balíčku. Aura (∞): tvé kletby jsou 2× silnější. |  |
| B13 | Čtyři akolyté *(jen vložená)* | 7 | E | Hrad +5. Poškodí hrad −5. Sešle na soupeře náhodnou kletbu. Kletba (2): útoky způsobují o 3 menší poškození. |  |
| B15 | Ash'tor in'ferno *(jen vložená)* | 7 | L | Poškodí hrad −11. Ukradni 2 od každého zdroje. | 21.5 |
| B20 | Z jiné dimenze *(jen vložená)* | 7 | E | Zaútočí za 11. Ukradne soupeři 1 kartu z ruky. |  |
| C09 | Chaotická krize | 7 | L | Kletba (2): žádný soupeřův důl nevyrábí. |  |
| C16 | Velká sabotáž | 7 | L | Znič 1 důl magie a 1 důl kamene. Kletba (2): soupeřovy doly magie a kamene nevyrábí. |  |
| C20 | Prázdná mysl | 7 | L | Znič 3 náhodné karty ze soupeřovy ruky. |  |
| C39 | Velký zmatek | 7 | L | Oba hráči zahodí celou ruku a líznou stejný počet nových karet. |  |
| C12 | Anarchie | 8 | L | Ukradni 5 od každého zdroje. | 18.0 |
| C33 | Krádež identity | 8 | L | Prohoď s oponentem celé ruce karet. |  |
| C47 | Temná trhlina | 9 | E | Zaútočí za 16, ukradni 6 hradu. | 28.0 |
| C10 | Chaotický drak | 11 | L | Zaútočí za 15, poškodí hrad −12. | 30.6 |
| L01 | Temný mág | 13 | L | Ukradni 3 magie, útoku a kamene. Poškodí hrad −18. Ukradni 5 hradu. | 41.5 |

