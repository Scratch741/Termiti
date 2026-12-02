# Trvající efekty (aury)

Efekty, které platí přes několik tahů. Karty: **Neprůrazná magie** (`"156"`, `Ward`), **Cech stavitelů** (`"157"`), **Polní tábor** (`"158"`), **Krvavý měsíc** (`"C49"`), **Mor** (`"C50"`) – poslední čtyři přes obecný efekt `AddAura(kind, turns, amount, onOpponent)`.

| Aura | Karta | Na kom | Co dělá | kola |
|---|---|---|---|---|
| `WARD` | Neprůrazná magie | na sobě | hrad ani hradby nemůžou klesnout | 1 |
| `MASONS` | Cech stavitelů (4 kámen, R) | na sobě | na začátku tahu hradby +8 | 3 |
| `CAMP` | Polní tábor (4 útok, R; hned zaútočí za 5) | na sobě | na začátku tahu zaútočí za 5 | 2 |
| `BLOOD_MOON` | Krvavý měsíc (4 chaos, E; hned zaútočí za 8) | na sobě | na začátku tahu: útoky na hráče v tomto tahu (`AttackPlayer`, `MomentumAttack`, `WallStrike`, `AttackPerDiscard`, tik Polního tábora) +3 (`attackBonusTurn`) | 2 |
| `PLAGUE` | Mor (4 chaos, R; hned hrad −5) | na soupeři | na začátku jeho tahu hrad −3 | 3 |

**Keyword „Aura (N)“** v textu karty: spouští se na začátku tahu vlastníka, N = kolikrát (kol). Např. Mor „Poškodí hrad −5. Aura (3): soupeřův hrad −3“. Vysvětlení keywordu je v popupu odznaku aury (`auraKeyword`). Neprůrazná magie zůstává s vlastním textem (`Ward`, ne tik).

**Rušení aur:** Průzkumník (`"D01"`) při zahrání `DispelRandomAura` – zruší soupeři náhodnou auru, ale ne kletbu, kterou na něj seslal hrající (`CURSE_AURAS` = PLAGUE). Očista (`"159"`, 2 magie, R): `DecisionDispelAura` – Rozhodnutí v overlayi (stejně jako jiná rozhodnutí), volby = aury obou stran jako karty s artem (`auraOptionCards`, id `__aura_me_KIND` / `__aura_opp_KIND`, popis „Tvoje/Soupeřova aura, zbývá kol: N“); bez aur se rozhodnutí přeskočí. Zahození: magie +2. AI vybírá přes `bestDispel` (nejsilnější soupeřova posila vs. nejhorší vlastní kletba, `auraWorth`). Server: `_buildDecisionOptions` (pole `auraTurns`), `_resolveDecision` (ověří volbu proti nabídce).

## Pravidla
- `PlayerState.auras: MutableList<Aura(kind, turnsLeft, amount)>`, max **3** aury na hráče (`MAX_AURAS`). Stejný druh jen obnoví počet kol, při čtvrté vypadne nejstarší (`addAura`).
- Odpočet na **začátku vlastního tahu** v `generateResources()` (klient `PlayerState`, server `engine.js`): `turnsLeft--`, při 0 aura zmizí. `turns = 1` = do začátku tvého příštího tahu.
- Tikající aury (`TICK_AURAS` = MASONS, CAMP, PLAGUE): `generateResources()` je před odpočtem vrátí (klient `List<Aura>`, server pole) a volající je provede `applyAuraTicks(fired, self, opp)` (GameLogic.kt / engine.js) – kvůli Polnímu táboru, který potřebuje soupeře. `turns = 3` = spustí se na začátku 3 dalších tahů vlastníka. Ward se odečte dřív, takže Mor na začátku tvého tahu už Neprůrazná magie z minulého tahu nezastaví; soupeřův ward tik Polního tábora zastaví.
- Volání: GameViewModel (začátek tahu AI i hráče, pak `checkWinCondition` – Mor může dorazit hrad), GameSession `_advanceTurn` (výhru kontroluje už dřív), EngineSimulation. Log: `logAuraWall`, `logAuraAttack`, `logAuraPlague`.
- Mor se přidává do aur soupeře, takže se počítá do jeho limitu 3 (při plných aurách mu vytlačí nejstarší).
- `AURA_WARD` (Neprůrazná magie): `applyEffects` si na začátku zapamatuje hrad/hradby obou stran a na konci vrátí ztráty tomu, kdo má ward (`warded`). `StealCastle` proti wardu nic neudělá (zloděj nic nezíská), Průlom neskončí lízáním. Pasti při líznutí (`drawCards`) taky nic neuberou. Stavět se dál smí.
- Online: server posílá `auras` v `myState` i `oppState`, klient je čte v `parsePlayerState` → `OnlinePlayerState.auras` → `toPlayerState`. Uložená bitva (RogueBattleCodec) je ukládá jako `auras`.
- AI: útočné efekty proti soupeři s wardem hodnotí −6 (`hurtsOpponent()`), `isLethal` je nepočítá. `AddAura` hodnotí jako ¾ celkového účinku přes všechna kola minus srážka za zpoždění; Krvavý měsíc podle počtu útočných karet v ruce.

## UI (varianta C z design/ui_redesign/enchant)
- Aura přímo na stavbě: `Modifier.wardDome()` (AuraUi.kt) – fialová kupole od země přes hrad a hradbu, pulzující okraj, runy na oblouku. Zapíná ji `NewCastleStructure(warded = …)`.
- Odznak s počtem zbývajících kol: `AuraBadges` – v aréně pod lištou ruky (`ArenaUnderPanel`), v klasickém rozložení vedle pasivek v `NewTopBar`. Klepnutím popup s názvem, popisem a „Zbývá kol“.
- Animace zahrání: `wardRise()` (BattleFxEffects5.kt); Cech `blueprint()`, Polní tábor `horn()` + ohnivá salva, Krvavý měsíc `warcry()`, Mor `poison()`, Očista `cleanse()`.
- Animace tiku na začátku tahu (BattleFxEffects6.kt): Cech `masonsTick()` (zedník na hradbě), tábor `campTick()` (ohnivá salva), měsíc `moonTick()` (rudé pulzy nad hradem), mor `plagueTick()` (jedovatý dým a sliz). Spouští je `BattleFxHost.auraTicks()` z `battleFxHp`, když vzroste `PlayerState.auraTickSeq` (nastavuje `applyAuraTicks`, server posílá `auraTickSeq` + `lastAuraTick` v myState/oppState) – funguje offline i online.
- Barvy odznaků (`auraInfo`): ward fialová, Cech pískově zlatá, tábor oranžová, měsíc karmínová, mor jedovatě zelená.

## Changelog
- 2026-12-02: Vytvořeno – Neprůrazná magie, systém aur, UI varianta C.
- 2026-12-02: `AddAura` + tiky na začátku tahu; Cech stavitelů, Polní tábor, Krvavý měsíc, Mor.
- 2026-12-02: Keyword „Aura (N)“, Krvavý měsíc jako tik (2 kola), animace tiků, rušení aur (Průzkumník, Očista).
