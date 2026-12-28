# Proposals

> Game ideas that are agreed to be worth doing but not scheduled or implemented yet — with the open decisions that block them.

## Status legend

| Status | Meaning |
|---|---|
| idea | proposed, not designed yet |
| design | being designed, open questions below |
| pilot | a few cards/prototype in the game, being measured |
| done | implemented — move the details to the relevant page and keep a one-line entry here |

---

## Škubnutí při prvním efektu karty – zahřívací kolo

**Status:** design · uživatel 2026-12-22 („občas se při prvním efektu lehce zaškubne telefon“) · nic není implementováno ani změřeno

### Co už se připravuje předem

Sprity efektů (`FxArt.load` v `rememberBattleFx`, mimo hlavní vlákno, `prepareToDraw`; 100 obrázků, ~37 MB), zvuky dopadů (`SoundManager.loadFx`), vrstvy karet (`PrewarmCardLayers`), stavy hradů (`loadStages`).

### Pravděpodobné příčiny (z kódu, neměřeno)

1. GPU pipeline se překládají až při prvním kreslení: sčítání (`PorterDuff.ADD`), `saveLayer` s maskou `DST_IN` a `MULTIPLY` v `BattleFx.drawBuilding`, `LightingColorFilter` / `ColorMatrix`, `drawBitmapMesh`, `SweepGradient` v `G.crescent`. Totéž rozpad zdiva v `CastleDamage.kt`.
2. Textury nahrané přes `prepareToDraw` může systém uvolnit, když se delší dobu nekreslí.
3. Studený kód efektů (aplikace nemá baseline profil); v ladicím sestavení výrazně horší. APK z GitHub Actions je ladicí.

### Postup

1. Telefon přes USB, `./gradlew installPerf` (balíček `com.example.termiti.debug`, data zůstanou). Neměřit ladicí sestavení.
2. **Před úpravou:** studený start aplikace, hra proti AI; `adb shell dumpsys gfxinfo com.example.termiti.debug reset` těsně před první kartou s efektem, po doběhnutí `dumpsys gfxinfo com.example.termiti.debug framestats`. Totéž pro druhé zahrání podobné karty. Rozdíl první × druhý = cena prvního spuštění. Zopakovat aspoň 3× (každá hra je jiná), zapsat tepelný stav (`dumpsys thermalservice`).
3. **Úprava:** během mulliganu vykreslit pod jeho oknem několik snímků se vzorky všech způsobů kreslení (výbuch, záře, kouř, trhlina a stopa na zdi, srpek, síť, padající zdivo) – bez zvuku, vibrací a vlivu na `BattleFxClock`, rozložené do více snímků. Průhlednost nesmí být 0, `G.raw` takové kreslení přeskočí. Offline i online, v úsporném režimu méně vzorků.
4. **Po úpravě** stejné měření. Baseline profil přidat, jen pokud to nestačí.

---

## Dual-colour cards (dvoubarevné karty)

**Status:** idea · proposed by the user 2026-09-28

### Rule

A card has two cost resources (e.g. Attack + Chaos). It is paid **entirely with the one the player has more of**. On a tie the choice is deterministic.

Why: fixes the stuck hand when one resource is short and another is overflowing; creates bridges between archetypes (Útok+Chaos, Magie+Kámen, …). Automatic payment keeps it one-tap on mobile and trivial for the AI.

### Open decisions

1. **Tie-break** — recommended: the card's **first (primary) resource**, printed first on the card, so the player sees it without memorising a global order (alternative: a fixed global order such as Magic > Attack > Stone > Chaos).
2. **Which card type it counts as** for type-matters effects ("Toto kolo: za každou zahranou kartu **ÚTOK**…" — War Drums, Momentum, War Zeal; type discounts — Recruit/Builder/Goblin Shaman/Chaos Sage; random card of a type; LastPlayedType conditions; `attackCardsThisTurn` counts `costType == ATTACK`):
   - both types — most synergy, risk of being too strong (recommended to start with, measured in the simulator),
   - primary type only — predictable,
   - the type actually paid with — logical but the card behaves differently depending on resources, hard to read.
3. **Balance** — at equal cost and effect a dual card is strictly better than a single-colour one (playable whenever either resource suffices). Expect +1 cost or a slightly weaker effect; measure in `deckbuilder.html`.
4. **Automatic payment can hurt** — e.g. Attack 6 / Chaos 5 with a pure-Attack 6 card also in hand: the dual card takes the Attack. Keep the simple rule but show in the cost badge which resource will be taken right now; the AI must account for it in its move scoring.
5. **Exclusions** — X-cost cards (spend everything) should not be dual.

### Implementation scope (measured 2026-09-28)

- `costType` is referenced in 102 places in 17 Kotlin files and 35 places in the server (`engine.js`, `GameSession.js`, `GameLogger.js`, `ReplayViewer.js`, `cards.js`).
- Card model: a second cost resource (`cards.js` format, `Card`, `CardRepository`), one shared "which resource pays" function used by player, AI and server; every affordability check (hand highlight, AI filter, `canPlay`).
- UI: dual frame art (from the user), split cost badge, log cost chip; deck builder filters, composition stats (count in both?) and mana curve.
- Simulator `deckbuilder.html`: payment rule in `simAI`/`simOneGame`, `CARD_EFFECTS_DB` generation.
- Online: new card field + payment rule on the server → **bump `PROTOCOL_VERSION`** (old clients could neither show nor pay such a card).

### Suggested path

Pilot with 4–6 cards (e.g. Útok+Chaos, Magie+Kámen), simulate against the presets first, then frame art, deck builder, online.

## New cards with new mechanics (5 + 2 backup)

**Status:** idea · proposed 2026-10-05, the user likes all seven; not scheduled. Numbers are starting guesses – measure each in the engine (`EngineSimulation`) before adding. All need engine work on client, server, simulator and AI.

| Card | Type / cost / rarity | Text (CZ) | Hook | Counterplay | New mechanic |
|---|---|---|---|---|---|
| **Proroctví** | Magie 3, EPIC, combo | „Vyber typ karty (Útok / Stavba / Magie / Chaos). Pokud soupeřova příští zahraná karta bude toho typu, ukradni 8 hradu a lízni 1." | Mind game: the opponent sees a prophecy is active but not the chosen type – bluff, delay, play around it. | Play a different type, even a worse move. | Hidden choice + condition waiting for the opponent's next play (online: hidden state). AI guesses from the opponent's deck composition. Largest effort. |
| **Prokletý amulet** | Chaos 3, RARE | „Vloží Prokletý amulet do soupeřovy ruky. Kdo ho má v ruce, ztratí na začátku svého tahu 3 hradu. Zahrát ho stojí 2 chaosu (combo) a vrátí ho do ruky soupeře, kde škodí o 1 víc." | Hot potato that escalates each pass; only chaos can bounce it, so chaos decks play with it and others suffer. | Save chaos, or spend the once-per-turn discard on it. | Card into the opponent's HAND (today only into a deck), "while in hand" effect, power counter on the card. |
| **Semínko zloby** | Útok 2, RARE | „Poškodí hrad −2. Za každé kolo, kdy je v tvé ruce, poškození +2." | Hold or fire? A visible growing number; if stolen (Telekineze, Krádež osudu) the opponent throws your grown seed at you, Spálená knihovna turns it to ash. | Hand steal / burn finally have a juicy target. | Counter on a card in hand growing each round (same base as the amulet). |
| **Hradní zahrada** | Kámen 5, EPIC | „Trvalé: dokud máš aspoň 10 hradeb, na začátku tvého tahu hrad +3." | First card that makes walls valuable (sims show walls decide little today); a slow unstoppable engine for builders. | Knock walls under 10 – wall-damage cards (Beranidlo, Zápalné šípy) gain a purpose. | Persistent aura while a condition holds + an icon on the battlefield. |
| **Váhy osudu** | Magie 7, LEGENDARY | „Hrady obou hráčů se vyrovnají na jejich průměr." | Direct answer to the "run over in two turns" problem: 90 vs 30 becomes 60 / 60. Dead when ahead – a pure comeback tool. | Do not leave the opponent low for long, or finish before they save 7 magic. | One simple effect (smallest effort). AI should play it only when clearly behind. |
| *Obětní oltář* (backup) | Chaos ~4, EPIC | „Zahodí celou tvou ruku. Za každou zahozenou kartu hrad soupeře −4. Efekty zahození se spustí." | Big combo turn with the discard cards (Zoufalý žold, Osudová mince, Zapomenutá poznámka). | Burn/steal the hand before the combo. | Discard-hand effect that triggers each discard effect. |
| *Fénix* (backup) | Magie ~4, EPIC | „Poškodí hrad −6. Pak se zamíchá zpět do tvého balíčku a příště poškodí o 4 víc." | Recurring, growing threat late in the game. | Likvidace (burn from deck). | Self-reshuffle with a per-instance power counter. |

Suggested order: Váhy osudu (one effect) → Hradní zahrada (aura + icon) → Semínko zloby + Prokletý amulet (shared counter-on-card base, amulet adds card-to-opponent-hand) → Proroctví (hidden choice, online sync).

Earlier lists from 2026-10-02 (not recorded in detail here): 11 cards to reach 200 (Vrhací sekera, Obléhací věž, Generál, Magický šíp, Kontrašpionáž, Ohnivý déšť, Prastará runa, Poslední kámen, Divoký blesk, Hrobník, Rozštěpená realita) and the wall cards Pád hradeb (opponent's walls to 0, ATTACK 3 combo – measured as an average card) / Zemětřesení (both walls to 0, needs AI scoring by the actual own-wall loss) – see wiki/log.md 2026-10-02.

---

## Cards for thin cost slots + aura/curse slot rule (2026-12-05)

**Status:** design · discussed with the user 2026-12-05. Gaps from [[cards/catalog]]: Útok 5 (3 cards), Kámen 5 (4), Chaos 3 (4 playable), Útok 2 (6 playable), Chaos 2 (4), Kámen 1 (2). Numbers are starting guesses – measure in `EngineSimulation` (via spec, not cards.json) before adding.

### Approved by the user – implemented 2026-12-05 as `"178"`–`"183"` (see [[mechanics/auras]], wiki/log.md)

| Card | Cost / rarity | Text (CZ) | Effects | Note |
|---|---|---|---|---|
| **Stavbyvedoucí** | Kámen 1, C | „Hrad +3. Aura (3): na začátku tahu zlevní 1 náhodnou kartu STAVBA v ruce o 1." | `bc(3), aura('FOREMAN',3,1)` | User's idea. New aura kind, tick = `costModifier −1` on a random Stavba in hand (base exists from Kletba cen). Wasted tick if no Stavba in hand. |
| **Krvácení** | Útok 2, R | „Zaútočí za 4. Kletba (2): hrad −2." | `ap(4), aura('BLEED',2,2,true)` | Own curse kind `BLEED` (not PLAGUE) so it runs together with Mor. ≈ 9.2 b. – top of the 2-cost attack range. |
| **Krysí doupě** | Chaos 2, C | „Poškodí hrad −4. Zamíchá 1 Zamořenou krysu do soupeřova balíčku." | `ac(4), aod('134',1)` | Existing effects. |
| **Kostlivý vojevůdce** | Útok 5, E | „Zaútočí za 11. Dostaneš 2 Kostlivce do ruky." | `ap(11), ach('166',2)` | User raised attack 7 → 11. With skeletons 19 dmg for 7 attack, with Lich 27. |
| **Hradní kaple** | Kámen 5, R | „Hrad +9. Zruší všechny kletby na tobě." | `bc(9), ccl()` | First curse answer outside Magie. |
| **Strážní věže** | Kámen 5, E | „Hradby +10. Kletba (3): soupeř ztratí 3 útoku." | `bw(10), aura('<new>',3,3,true)` | New curse kind: drain a resource each tick. |

### Proposed, no reaction yet
Lešení (Kámen 1, C: hradby +5 / zahození kámen +2), Podpěra (Kámen 1, R: <10 hradeb → hradby +7), Zedníkův učeň (Kámen 1, R ⚡: hrad +2, toto kolo Stavba → hrad +2), Vrhací sekera (Útok 2, C: zaútočí 3, hrad −3), Pochodeň (Útok 2, C ⚡: hradby −6, zaútočí 2), Zkřivení (Chaos 2, R ⚡: ukradni 3 hradu, soupeř −3 magie), Ďáblova sázka (Chaos 2, E, new CoinFlip: soupeřův hrad −10, nebo oba hrady −3), Pekelná jiskra (Chaos 3, C: hrad −8), Rozvrat (Chaos 3, R: zaútočí 6, soupeř −2 od každého zdroje), Prokletý amulet (see above), Těžká jízda (Útok 5, C: zaútočí 11 / zahození útok +4), Lovec mágů (Útok 5, R: zaútočí 9, zruš náhodnou auru, lízni 1), Kamenný obr (Kámen 5, E: hradby +6, zaútočí za ½ hradeb).

**Rejected** (user: "stavební návrhy za 5 jsou katastrofa"): Kamenný golem (hradby +10, útok 4), Hradní pokladnice (hradby +8, `rpw('STONES',4)`), Hradní zahrada at Kámen 5.

### Mine blocks → Kletba (X)
**Implemented 2026-12-06** – one curse kind per card (badge shows that card), Velká sabotáž = one curse blocking magic + stone (user). Slot rule implemented the same day.

All `BlockMine` cards become curses: Dělostřelectvo `"021"`, Tunely `"061"`, Sabotáž `"C13"`, Ničení kamenolomu `"C14"`, Zákeřnost `"C15"`, Velká sabotáž `"C16"` (two curses). One curse kind per mine type (magic / attack / stones). Visible as a badge, removable by Očista and Hradní kaple. Same kind no longer adds turns (today blocks sum up to 5). `mineBlockedTurns` today goes through online state, GameHUD, ArenaLayout and the roguelike save – derive it from the curse or remove it everywhere.

### Aura/curse slot rule (user decision)
- ~~Shared 3 slots~~ → since 2026-12-06 **separate 3 auras + 3 curses** (user decision, two badge rows).
- **Full = does not fit:** a new aura/curse into 3 occupied slots fizzles (today the oldest is pushed out). The card is still playable, its other effects apply. Applies to RandomAura / RandomCurse too.
- **Same kind refreshes:** turns and amount = max of old and new (as today).
- **Different kinds coexist** (Mor + Krvácení both tick).
- To do with it: hint on the card in hand when its aura/curse would not fit, AI scoring for the fizzle, client + server `addAura`.

---

## Aura/curse support cards (2026-12-22)

**Implemented 2026-12-22** as `"188"`–`"193"` (user's pick and changes): Lovec duší, Praporečník, Runový kameník, Prokletá brána, Kniha kleteb, Probuzení run – see [[mechanics/auras]].

**Rejected** (user: too situational, or need the right cards in the deck, which super random does not guarantee): Exekuce (attack per curse on the opponent), Souznění (castle per own aura), Velekněz run (3 auras from the deck).

## Aura/curse tutors: play straight from the deck (idea, 2026-12-06)

**Status: idea.** User request: cards for the aura and curse archetypes that pull aura / curse cards from the deck and **play them at once**, like Hearthstone's *Mysterious Challenger* (puts one of each different Secret from your deck into play).

Sketches (values not balanced yet, compare with [[cards/catalog]] before choosing):
- **Aura version** – e.g. "Plays 2 different aura cards from your deck." Only cards whose effect is an own aura (`AddAura` without `onOpponent`), different kinds, for free; their other effects happen too.
- **Curse version** – e.g. "Plays 2 different curse cards (Kletba (X)) from your deck on the opponent." Pool = `curseCardPool` (cards with "Kletba (X)", without Temný kodex / Prokletá koruna).
- A legendary "challenger" that does both (1 aura + 1 curse) is possible too.

Open questions:
- Played for free, or only the aura/curse part of the card (without attacks / builds)?
- Do the played cards count as "played this turn" (Momentum, per-card triggers, combo)?
- Slot limits: 3 auras + 3 curses – a played card whose aura does not fit still goes to the discard pile?
- Super random mode: the deck may have no such card → fallback (draw a card? random aura/curse?) so the card is not dead.
- Online: needs a new server effect (e.g. `PlayFromDeck { filter, count }`) + client animation (card flies from the deck to the slot, then its own FX), and AI scoring.

## Aura of curse immunity (idea, 2026-12-06)

**Status: idea.** User request: an aura that makes the player immune to curses – a counter to the curse archetype (Sinister, Pijavice, Prokletá koruna) besides Hradní kaple `"182"` (one-time cleanse).

Sketch (values not balanced, compare with [[cards/catalog]] first):
- Working name e.g. **Svatá pečeť** / **Amulet očisty**, MAGIC or STONES, cost ~4, rare/epic.
- "**Aura (3):** kletby na tebe nepůsobí." New curses on the owner fizzle (`addAura` refuses a kind in `CURSE_AURAS` while the aura is active); optionally existing curses do not tick either (skip in `applyAuraTicks` / `applyAuraTick`).
- Variant with an instant part so it is not dead without curses in play (super random): e.g. "Hrad +4. **Aura (3):** kletby na tebe nepůsobí." or "Zruší kletby na tobě. **Aura (2):** …".

Open questions:
- Block new curses only, or also freeze the ones already on the player? Do frozen curses still count down?
- Mine-block curses (Dělostřelectvo, Tunely, Sabotáž…) included? (They are in `CURSE_AURAS`, so by default yes.)
- Interaction with Prokletá koruna / Temný kodex (the caster's curses are simply blocked) and with the random curse of Sinister / Prokletý idol (fizzles = card loses part of its value).
- Takes one of the 3 own aura slots – fine as the cost of protection.
- Visual: shield/halo on the castle while active; a blocked curse shows a short "deflected" effect instead of its icon.
- Online: same check on the server (`addAura` in `engine.js`) and client (`PlayerState.addAura`), AI scoring (value grows with the opponent's curse cards).

## Balance TODO: Archmág (128) – lízací smyčka

**Status:** resolved (2026-12-23) – Archmág was reworked: draw 3 cards, cards in hand cost 2 less; no per-card draw/magic any more, so the loop below is gone. The rest of this section is history.

The user's deck Archmág + Nájezd + Momentum + Válečné bubny (constructed) kills from a full castle around round 6–9. Momentum is not the problem (it is only a finisher against walls). The loop: Archmág draws 1 card and gives 1 magic for every further card played, with no limit; any "per card played → resource" effect (Archmág's own magic, Válečné bubny +2 attack per attack card, Válečný zápal, Magický proud) pays for the cheap cards, so the chain only ends when the deck is empty. The opponent has no window to react (no instant-speed interaction). The simulator cannot measure it – the AI does not plan such a turn (3.9 % wins with the deck).

Considered and rejected: Momentum legendary (Archmág finds a single copy anyway – both-cards chance drops only 39 → 34 %), Momentum cap 22 (kills the archetype), Archmág without magic (Bubny keep the loop running), Bubny not stacking (one Bubny still refunds 1–2 cost attack cards), Archmág delayed to next turn (gives warning but the deck still dumps).

**Recommended:** cap Archmág – „Toto kolo: za každou z dalších 5 karet, které zahraješ, lízni 1 a získej 1 magii." (tune 4–6). Needs a max-count parameter on DrawPerCardPlayed / GainResourcePerCardPlayed (client engine, server engine, AI, texts). Measure other decks in the engine; the user tests the combo by hand.

## Fatigue instead of "higher castle wins" (Únava, 2026-12-26)

**Status:** built 2026-12-26 as a trial **in offline Constructed only** (first 1, 2, 3…, the same day changed to 2, 4, 6…), see [[mechanics/win-conditions]]. Online, random modes, campaign and roguelike still use the old rule.

**Rule:** every draw from an empty deck costs the player castle height: 1, then 2, 3, 4… (Hearthstone). The counter never resets. It counts the turn draw and draws from cards. The damage ignores walls. The end by two passive skips with empty decks (`skippedEmptyDeck`) and the castle-height decision would go away.

**Measured** (server engine copy, 6 constructed decks against each other, search bot, 926–996 games per row):

| | today | fatigue 1, 2, 3… | fatigue 2, 4, 6… |
|---|---|---|---|
| Decided by castle height | 13.3 % | 0 % | 0 % |
| Killed by fatigue (would have survived without it) | – | 15.6 % | 16.7 % |
| Castle destroyed otherwise | 70.1 % | 66.6 % | 66.4 % |
| Castle built | 16.7 % | 17.8 % | 16.9 % |
| Average / p90 / longest round | 16.8 / 24 / 33 | 17.7 / 28 / 39 | 17.5 / 27 / 34 |

Win rate per deck moved by at most 9 points; about 8 is noise. The draw-heavy castle deck was the only one lower in both variants (52 % → 44 / 43 %). The bot does not plan for fatigue, so stalling and milling are not measured. Random modes, campaign and roguelike were not measured either.

**Step:** 2, 4, 6… since the first real game: with 1, 2, 3… it dragged on for 11–12 more rounds after both decks were empty. Rounds from both decks empty to the end (defensive decks against attackers, 80–88 such games per row):

| step | average | p90 | longest |
|---|---|---|---|
| 1 | 5.2 | 9 | 13 |
| 2 (used) | 3.5 | 7 | 9 |
| 3 | 2.7 | 5 | 7 |

Step 3 was not taken: five empty draws at once (Velký zmatek) would cost 45, with step 2 it is 30.

**Open decisions:**
- Neprůrazná magie does not block fatigue in the trial, otherwise it becomes a way around the rule.
- Cards that make the opponent draw (Studna vědomostí) become finishers against an empty deck.
- Cards that add to a deck change value: own additions (Chaos manufaktura, Bezedný toulec, Hydra) delay fatigue; bombs and rats shuffled into the opponent's deck delay it for them too.
- Copy loops (Chaotická replikace) could avoid fatigue for long; keep the 60-round limit as a safety net at least at first.
- Archmág with an empty deck would cost 2+4+6.
- Super-random starts at castle 30, needs its own measurement.

**Scope:** `drawCards` in `engine.js` and its Kotlin twin, end-of-game rules on both sides, AI (value of drawing, not drawing when empty), UI (counter on the empty deck, animation, log), tutorial text. Online the server must be deployed together with the app update, otherwise old apps lose castle without an explanation.

## Related pages
- [[cards/types]] — card types and `costType`, `deriveCardType`
- [[mechanics/resources]] — resources and payment
- [[mechanics/combo]] — type-matters "this turn" effects
- [[systems/ai]] — affordability and move scoring
- [[systems/online]] — protocol version

## Changelog
- 2026-09-28: Page created; first proposal: dual-colour cards.
- 2026-10-05: Seven new-mechanic card ideas (Proroctví, Prokletý amulet, Semínko zloby, Hradní zahrada, Váhy osudu; backup Obětní oltář, Fénix).
- 2026-12-05: Cards for thin cost slots, mine blocks → curses, shared aura/curse slot rule (full = fizzle, same kind refreshes).
- 2026-12-26: Fatigue for empty decks (simulation), then built as a trial in offline Constructed.

## Strop hradu 100 bez výhry stavbou („boj do konce“) – jen simulace 2026-12-27

Pravidlo: hrad nejvýš 100, dostavění nevyhrává, končí se zničením nebo Únavou (krok 2). Kopie serverového enginu, 23 balíčků každý s každým, AI „turn“.

| | teď online | teď + Únava | strop 100 + Únava |
|---|---|---|---|
| her | 1792 | 1750 | 1320 |
| kol průměrně | 18,8 | 19,3 | 23,5 |
| hry nad 30 kol | 3 % | 11 % | 30 % |
| zničení / stavba / výška / Únava | 57 / 28 / 15 / 0 % | 53 / 27 / 0 / 20 % | 58 / 0 / 0 / 42 % |

- Hry dřív vyhrané stavbou skoro všechny končí Únavou, ne bojem. Čistě stavební „AI Obránce“ zůstává na 62 % (63 % s výhrou stavbou), jen za 32 kol místo 19 a z 99 výher je 96 Únavou.
- Šablona Obránce klesne z 38 na 15 %; jedna zkušební verze s útokem měla 31 % (před změnou pravidla 29 %).
- Strop 80 ani krok Únavy 3 nic podstatného nemění (26–30 % her nad 30 kol, Únava 42–44 %).
- Přesnost: výsledky balíčků zhruba ±5–10 bodů. Hra se nezměnila.

## Start 40 hradu a víc hradeb – jen simulace 2026-12-27

Cíl stavby 100 beze změny, online pravidla bez Únavy, 23 balíčků každý s každým (oba hráči navíc schopnosti +5 hrad a +5 hradby).

| start | her | kol průměrně | konec do 12. kola | zničení / stavba / výška |
|---|---|---|---|---|
| 50/15 (teď) | 3587 | 18,9 | 12,9 % | 57,2 / 27,6 / 15,2 % |
| 40/20 | 2709 | 18,7 | 16,1 % | 60,2 / 24,2 / 15,5 % |
| 40/25 | 2607 | 18,9 | 12,8 % | 60,5 / 24,7 / 14,8 % |

Malý posun od stavby k boji (~3 body), délka stejná. Většina balíčků se pohne v mezích přesnosti (±6 bodů). Hra se nezměnila.

Záměr uživatele u 40/25: strop hradeb 40 přibrzdí karty hrad + hradby a balíčky bez stavby hradu budou zranitelné přímými zásahy. Měření (6145 her na 50/15, 5020 na 40/25, skupiny podle počtu karet stavějících hrad):

| skupina | propadlé hradby na hru | výhry proti ostatním skupinám |
|---|---|---|
| bez hradu (0–2 karty) | 0,1 → 0,4 | 50,0 → 47,8 % |
| trochu (3–6) | 2,0 → 4,5 | 53,1 → 53,3 % |
| stavební (7+) | 7,2 → 11,5 (16 → 25 % získaných) | 46,2 → 48,5 % |

Hradby opravdu víc propadají, stavební balíčky tím ale neoslabí. Posuny výher jsou ~2 body při nejistotě ±3, tedy neprůkazné.

## Proč vyhrávají Upíři a boření hradeb – jen simulace 2026-12-27

Šablona Upíři proti 22 balíčkům: 81–82 % výher. Výhry, když dané karty nemají účinek (~265 her, ±6 bodů): všechny krádeže hradu (Krvavý úder, Chaotická šipka, Temná trhlina, Pijavice, Temný přenos; 8 karet) 8 %, stavba hradu (5 karet) 31 %, Magie + Rychlá magie + Temný rituál (5 karet) 50 %. Po jedné: Pijavice 58, Temný přenos 60, Velký pramen 60, Temný rituál 63, Chaotická šipka 64 %.

Slabší verze jen v tomto balíčku (~610 her, ±4 body): beze změny 81, Temný přenos 10 → 8: 77, Pijavice 3 → 2: 72, obojí 65, navíc Chaotická šipka 3 → 2: 58 %.

Boření hradeb: v AI Útočníkovi 2× Hod cihlou a 2× Přímý zásah → 2× Lámač bran, Beranidlo, Meteor (~2000 her na buňku, ±2 body): start 50/15 61,1 → 63,7 %, start 40/25 60,1 → 62,1 %. Karty obstojí, start 40/25 jim navíc nepomáhá. Hra se nezměnila.

## Oprava dřívějších závěrů učenou AI – 2026-12-27

Start 50/15, 40/20 a 40/25 přeměřen sítí z [[systems/ai-training]] (3188 / 2149 / 3155 her). Délka 18,6 / 18,3 / 18,6 kola, výhry stavbou 31,6 / 28,9 / 28,2 % – to se potvrdilo. **Neplatí** ale závěr o skupinách: výhry proti ostatním skupinám 50/15 → 40/25 jsou bez hradu 40,4 → 35,5 %, trochu 53,7 → 56,0 %, stavební 56,9 → 59,9 % (±2,5). Start 40/25 tedy balíčky bez stavby hradu průkazně trestá, jenže ty jsou už dnes nejslabší.

Stará AI podceňovala Aury (48 → 69 %), Chaos (30 → 51 %) a Obránce (32 → 50 %) a přeceňovala Pekelný nájezd (63 → 48 %) a AI Útočníka (60 → 44 %). Upíři 81 → 76 %. Strop hradu 100 bez výhry stavbou a úpravy karet Upírů novou AI přeměřené nejsou.
