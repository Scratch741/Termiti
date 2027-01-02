# AiEngine

> `AiEngine.kt` is a pure function (no Android dependencies) that returns an `AiAction` — either `Play(card)` or `Discard(card)` — for each AI turn.

## Architecture

```kotlin
sealed class AiAction {
    data class Play(val card: Card)    : AiAction()
    data class Discard(val card: Card) : AiAction()
}
```

AI iterates over the hand, scores each card, picks the highest.

## Scoring formula

```
score = effectScore - costForScore - chaosBlock + totoKoloPenalty + clonePenalty + totoBuff + waitForSetupPenalty + noise
```

### effectScore — effect value
AI sums the value of all card effects:

| Effect | Value |
|--------|-------|
| AttackPlayer(n) | n |
| AttackCastle(n) | n × 1.3 (direct hit is more valuable) |
| AttackWall(n) | n × 0.7 |
| BuildCastle(n) | n × 1.2 |
| BuildWall(n) | n × 0.5 |
| AddResource(t, n) | n × 0.8 |
| AddMine(t, n) | n × 8 (mines are highly valued) |
| StealResource(t, n) | n × 1.5 |
| DrawCard(n) | n × 3 |
| DecisionChooseType | 5 |
| DecisionMine | 6 |
| CloneNextPlayed | 6 (before penalty) |
| ShapeShift | 5 |

### costForScore — cost penalty
AI prefers cheaper cards at equal effect:
```kotlin
val costForScore = card.effectiveCost * 0.5
```

### chaosBlock — penalty when AI has no Chaos
If the card costs CHAOS and AI has 0 Chaos resources:
```kotlin
val chaosBlock = if (card.costType == ResourceType.CHAOS && ai.resources[CHAOS] == 0) 50 else 0
```

### totoKoloPenalty / totoBuff / waitForSetupPenalty — TOTO KOLO effects (Inspirace etc.)

`DrawPerCardPlayed`, `GainResourcePerCardPlayed`, `GainCastlePerCardPlayed` all take an optional
`cardType` filter (e.g. `"Magie"`). The trigger (`GameViewModel._playCard`) checks the type of the
*next played card* against this filter — **not** `card.isCombo`. A card can trigger the buff without
being combo itself (it just ends the turn right after triggering it).

**Fixed 2026-07-16** — the AI used to gate all three of these on `comboCardsInHand` (count of any
`isCombo` card in hand, ignoring type). This meant Inspirace (`DrawPerCardPlayed(cardType="Magie")`)
was scored as valuable whenever the AI held *any* unrelated combo card, and scored as worthless when
it held only non-combo Magie cards — both wrong, since the trigger only cares about `card.type`. The
AI would play Inspirace with nothing to follow it, or waste it after already playing its Magie cards.

Fix: `matchingTypeCount(cardType, excludeId)` counts hand cards whose `.type` matches the effect's
filter (`null`/`""` = any type), independent of `isCombo`. Three places now use it:

- **`totoKoloPenalty`** — if, after paying for this TOTO KOLO card, no hand card of the matching type
  is still affordable, penalty `-25` (the buff would fire on nothing).
- **`totoBuff`** — while a buff from a previously-played card is active this turn, a candidate card
  gets a bonus (`+10` draw / `+6` resource / `+6` castle) **only if its own type matches** the active
  buff's filter — not just for being combo.
- **`waitForSetupPenalty`** *(new)* — the reverse case: if a not-yet-played TOTO KOLO card in hand
  would match the type of the card currently being scored, and is affordable, apply `-8` to discourage
  playing the payoff card *before* its setup card (which would waste the buff). This is what stops the
  AI from playing its Magie cards first and Inspirace last with nothing left to trigger.

### clonePenalty — CloneNextPlayed penalty
If AI plays Chaotická replikace but cannot afford any other card → penalty −30:
```kotlin
val canAffordAny = ai.hand.any { other ->
    other.id != card.id && (residualRes[other.costType] ?: 0) >= other.effectiveCost
}
val clonePenalty = if (hasCloneNextPlayed && !canAffordAny) -30 else 0
```

### noise — randomness
Small random value for AI move variety.

## AI and Decision cards

AI auto-picks the first option for most Decision effects. Exception:

**`DecisionMine`** — AI picks the mine type it currently has the least of:
```kotlin
val best = opts.minByOrNull { card ->
    ai.mines[card.firstMineType] ?: 0
}
```

## Lethal detection

`isLethal(card, xVal)` simulates a card's damage (wall → castle overflow / direct castle hit) and self-castle gain; if it would drop the opponent's castle to ≤0 or push AI's castle to its win target this turn, the card gets an override score (`1000 ± noise`) so the AI always takes the kill.

### Combo-chain lethal (1-step lookahead)
`comboSetupForLethal()` catches kills that need a setup card first. For each affordable **combo** card that generates resources (`AddResource`), it recomputes AI resources after paying the cost + adding the gains, then checks whether a currently-**unaffordable** hand card becomes affordable **and** lethal. If so, the AI plays the setup combo first; the game loop then plays the finisher and wins.

> Example: `Vojenský rozkaz` (+6 ATTACK) → `Démon` becomes affordable and lethal. Without this lookahead the AI only saw single-step lethals and missed the win.

## Endgame: passing can be the winning move (both decks empty, AI ahead)

Waiting with both decks empty is not idling — in `GameViewModel`'s `AiAction.Wait` branch, `playerWaited && player.deck.isEmpty() && ai.deck.isEmpty()` immediately resolves the game through `resolveByHp()`, i.e. the taller castle wins. So when the player has just passed and the AI's castle is **strictly** higher, passing wins on the spot, and playing anything instead only hands the player another turn to catch up.

`aiChooseAction` therefore takes `playerWaited` (threaded from `finishTurn`, including the mid-combo peek-ahead call) and returns `Wait` at the top of the `bothDecksEmpty` branch when `playerWaited && ai.castleHP > opponent.castleHP`. Equal castles are deliberately excluded — `resolveByHp` would call that a draw, so the AI keeps playing and tries to get ahead.

Without this the AI knew only whether it was *losing* (see below) and would keep casting while sitting on a won position.

## Endgame last-chance fallback (both decks empty, AI losing)

In the `bothDecksEmpty` branch, if no card scores > 0 and the AI is losing, it tries a "last chance" play rather than passively waiting (waiting when losing risks the empty-deck draw resolution locking in a loss). Two safeguards, both fixed 2026-07-12:

1. **`realizedAttackOrBuild()`** — the candidate search recurses into `ConditionalEffect` and calls `checkCondition` before counting a card as "attacks/builds now". A shallow top-level check would miss cards like `Zásobník` (`ConditionalEffect(CastleBelow(40), BuildCastle(10))` — top-level effect is `ConditionalEffect`, not `BuildCastle`).
2. **Absolute fallback gate** — if no card matches (1), the AI plays the highest-scored card ONLY if `card.effects.sumOf { scoreEffect(it) } > 0` (it does *something* right now). Without this, a conditional card with an unmet condition (effectScore = 0) still had a mildly-negative-but-not-catastrophic total score (`0 − cost + noise`, e.g. ≈ −3) — well above the `≤ −50` no-op threshold reserved for Mirror/Clone-without-source (`-100`) — so it slipped through and got force-played for **zero effect**, just wasting the cost.

## Cards that would do nothing right now

`isNoOpNow(card)` / `effectsDoNothing(effects, depth)` filter cards out of `affordable` **before** any decision path runs — deliberately structural, not score-based, because `scoreEffect` also returns 0 for effects it simply does not model. The filter has to sit there rather than at the score threshold, since two paths bypass that threshold (an active `CloneNextPlayed`, and the endgame last-chance fallback).

Covered:

| Effect | Does nothing when |
|---|---|
| `ConditionalEffect` | the condition is false now |
| `Mirror` | the opponent has no last played card (or it does nothing) |
| `Clone` | the copied card itself does nothing (no source = +2 magic fallback, so not a no-op) |
| `ShapeShift` | untransformed instance — `applyEffects` is a no-op for it |
| `DecisionBurnOpponent` | the opponent's **deck** is empty (Likvidace) |
| `DecisionFromDiscard` | the AI's own discard pile is empty (Vzpomínka) |
| `DecisionFromDeck`, `DecisionDrawFromDeck` | the AI's own deck is empty (Intuice) |
| `StealCard`, `BurnCard`, `PeekAndStealHand` | the opponent's **hand** is empty |

Each test uses the same `!isPlaceholder` filter as `buildDecisionOptions`, so it agrees with what the offer would actually contain. A card is only filtered when **all** its effects do nothing — `Strategická výstavba` (wall 5 + `DecisionDrawFromDeck`) still gets played with an empty deck, for the wall.

`bestDiscard()` scores such a card's effects as 0, so it is the first thing thrown away when the hand is full.

## Discard rules

Discard follows the **same rule as the player's** (`GameViewModel.discardCard`): at most **once per turn**, and it does **not** end the turn. The AI loop tracks `aiDiscardUsed` and passes `canDiscard = !aiDiscardUsed` to `aiChooseAction`; every `AiAction.Discard` return is guarded by it, so the loop cannot spin. After a discard the loop shows the intermediate state, waits 1 s, and asks the AI again — it can then play normally (including a card it just drew).

*History: until 2026-09-21 an AI discard set `aiContinues = false`, i.e. it ended the AI's turn while the player's discard did not — the AI played under stricter rules than the player.*

**Deliberate discard (cards with `discardEffects`).** Because the discard does not cost the turn's play, the question is only whether the card is worth more discarded than kept. `discardValueNow(card)` scores the discard effects on the same scale as `score()`: `DrawCard` = 5 per useful card (7 when ≤ 2 cards remain in hand after the discard; 0 with an empty deck, capped by free slots and deck size), positive `AddResource` = `3 + amount/2` (as in `scoreEffect`), everything else via `scoreDiscardEffect` so self-harm stays negative. `keepValue(card)` = the card's own play value without noise (`effectScore − cost`). `bestDeliberateDiscard()` picks the card with the largest positive `discardValueNow − keepValue`. It runs **before** choosing a play (the drawn card may be the better play) unless a lethal play exists (score ≥ 1000), and also when nothing is affordable. Never in the both-decks-empty ENDGAME branch. Resulting behaviour: Zapomenutá poznámka (`"137"`, keep = 4 − 1 = 3, discard = draw ≈ 5–7) is discarded and the AI then continues its turn; Osudová mince (`"135"`) is discarded for +2 chaos only when the opponent has no chaos to steal; Zoufalý žold (`"132"`) is kept and played; self-harm cards (`"134"`, `"136"`, `"138"`, `"139"`) are never discarded on purpose.

**Discard to afford (`discardToAfford`).** A discard effect that adds resources (Zoufalý žold `"132"` attack +3, Osudová mince `"135"` chaos +2) also pays for other cards in the same turn, because the discard does not end the turn. For every such card D in hand the AI adds D's resource gains to its current resources and looks for a card T that is unaffordable now but affordable after (not X-cost, not a no-op). Net value = `score(T) − keepValue(D)`; the AI discards D when the net is positive and larger than what it would otherwise play (`bestNow` = the best affordable score, or 0 when nothing is affordable). A lethal T scores ≥ 1000, so a discard that enables a win always wins. The loop then plays T. Checked **before** `bestDeliberateDiscard()` in both places (nothing affordable / before choosing a play, unless a lethal play already exists). Covered by `AiDiscardToAffordTest` (discard enables a lethal card → discard; already discarded this turn → play; nothing to enable → play). Mirrored in the deckbuilder.html simulator.

**Discard for resources (`discardForResources`).** A resource-gaining discard is free (the turn continues), so when the hand holds **another card of that resource type** (not X-cost) the gained resources will be spent and discarding beats playing the card. `score()` cannot see this — every attack gets a flat base, so "attack for 5 for 2" (Zoufalý žold, keep ≈ 7) always outscored "+3 Attack" (≈ 4) and the AI played Žold instead of using it as a free +3. Checked after `discardToAfford`, before `bestDeliberateDiscard`, never over a lethal play. Measured in the simulator: in AI Útočník, 2× Žold with this rule = +3.7 pts over Rabování + Válečný sekyrník (played-only Žold was −2.4). Test `discardsZoldWhenAnotherAttackCardWillSpendIt`.

**Forced discard.** Otherwise (and only while `canDiscard`) the AI discards when the hand is full (7) **and** its deck still has cards — freeing a slot for the next draw (a draw into a full hand would burn the card). In every other "stuck" situation it waits:

- hand not full → waiting costs nothing, next turn draws a new card
- own deck empty → discarding is a pure card loss (nothing to draw into the freed slot); resources grow every round, so unaffordable cards become affordable over time
- both decks empty → separate ENDGAME branch: never discard, otherwise the "both waiting with empty decks" draw condition (`resolveByHp`) could never trigger

`bestDiscard()` picks the card with the lowest hand value: `effectScore × 2 − turnsToAfford × 2 + costBonus` (strong/expensive cards are kept even if currently unaffordable; the affordability penalty is capped at 4 turns).

## Chaotická replikace (CloneNextPlayed)

The next card played this turn is copied N× (2) into the own deck, so the copies only matter if the AI draws them in time and if they move the game. `cloneValue(card, copies)` = copies × `cloneQuality(card)` × draw chance:
- `turnsLeftEstimate()` = min(distance to win of either side, by destruction or building) / 6, clamped 1..12 – an average turn moves a castle by about 6;
- draw chance = turns left / (deck size + copies), capped at 1;
- `cloneQuality` = sum of `scoreEffect` without cost, except resources (AddResource/Delayed) = 1, mines = full value only with >= 6 turns left (else 2), and copy effects / AddCardsToDeck = 0.

Playing Replikace: `score()` adds the best `cloneValue` among cards still affordable after paying it; below 5 it is -15 (no worthwhile target or the game is ending), no follow-up at all -30. While the flag is active, the AI picks the card with the highest `score + cloneValue` (a lethal play still wins) and waits instead of playing when even the best combination is <= 0. Test `CloneNextPlayedAiTest`. The deckbuilder.html simulator models CloneNextPlayed differently (one copy per following card) and was not changed.

## AI and Combo vs. Non-combo

Combo cards receive a bonus score (AI prefers to chain Combo sequences). A non-combo card ends the AI's turn.

> The standalone game **simulator** mirrors this logic (combo-chain lethal ported) so balance sims match real AI behavior.

## Simulating with the real engine (EngineSimulation)

`app/src/test/java/com/example/termiti/EngineSimulation.kt` plays AI vs AI on the **game's own code**: cards from cards.json via `CardRepository.parseCardsJson`, `applyEffects`, `aiChooseAction`, `PlayerState`, `GameState.checkWinCondition`, `decisionOptions`/`scoreCardForSituation` (AiDecisions.kt) and `PRESET_DECKS` (PresetDecks.kt). Only the turn orchestration is its own - a port of the AI branch of `GameViewModel.finishTurn` without UI, sound, log and delays (`playTurn`, `resolveDecisions`); keep it in step when the turn rules change. Setup = constructed: castle 35, wall 15, target 70, hand 4, max hand 7, random first player, **no passive abilities** (the in-game AI gets 2 random ones).

Skipped in normal test runs. Round robin of all presets (~1000 games/s):

```
ENGINE_SIM=1 ENGINE_SIM_GAMES=2000 ./gradlew testDebugUnitTest --tests "*EngineSimulation*" --rerun-tasks
```

Ablation (card groups replaced by a blank card that the AI never plays, measured against the other presets):

```
ENGINE_SIM_ABLATION="label=id,id;label2=id" ENGINE_SIM_DECK="🌀 AI Chaos" ./gradlew testDebugUnitTest --tests "*EngineSimulation.ablation" --rerun-tasks
```

Two more gated tests: `cardVariants` (ENGINE_SIM_VARIANTS=1 - card what-ifs defined in code: overrides of cost/effects, a wall-conversion hook for Pohlcení caps, deck edits) and `pohlceniCost` (ENGINE_SIM_POHLCENI=1 - Pohlcení at several costs plus how often each deck plays/discards it). Round robins run the pairs in parallel. Output goes to stdout and `app/build/engine-sim.txt` / `engine-ablation.txt` / `engine-variants.txt` / `engine-pohlceni.txt`. The deckbuilder.html simulator is a separate JavaScript port of the rules and AI - fine for quick what-ifs, but decks tuned in it can overfit its AI (AI Chaos: 90.8 % there, 80.7 % in the engine), so confirm important results here.

### Náhodné módy: hodnota karty (randomModeCards, randomModeDiag) – revize 2026-12-02
- `ENGINE_SIM_RANDOM="popis=X|Y;…"` (X/Y = `id`, `BLANK` nebo `id=cena:combo:efekty:Zefekty-při-zahození`), `ENGINE_SIM_MODE=super|balanced`, `ENGINE_SIM_GAMES`. Výstup `app/build/engine-random.txt` má **dva sloupce**: *celá hra* (do konce) a *tempo* (konec po `ENGINE_SIM_TEMPO`=15 kolech, vyhrává hrad ×2 + hradby) a podíl her, které došly až do vyčerpání balíčků.
- **Pozor: úpravy `assets/cards.json` se do simulace nedostanou** – gradle task `syncCards` ho před každým buildem přegeneruje z `server/game/cards.js`. Varianty proto zadávej v příkazu; jiné karty (např. Hlava hydry) přes `ENGINE_SIM_OVERRIDE="155=3:AP6,…"` (platí i v `ablation`). Kódy navíc: `AU.<druh>.<kola>.<síla>[.O]` libovolná aura (O = kletba na soupeře), `RCU` náhodná kletba, `RCC.<n>` n karet s kletbou do balíčku. Vlastní balíček: `ENGINE_SIM_EXTRA_DECK="Název=id:n,…"` + `ENGINE_SIM_DECK="Název"`.
- Nové kódy efektů: `DC` líz, `WS0` Živá hradba, `APD1` Nekromant, `WRD1` Neprůrazná magie, `DCV0` Kámen mudrců, `RPS5` kámen za hradby, `SCA` krádež hradu; `Z…` = efekty zahození (`Z` samotné = žádné).
- Nastavení a složení náhodného módu: `ENGINE_SIM_SETTINGS="30/70/40;50/100/40"` (randomModeSettings – délka, konce, kdo dokončí), `ENGINE_SIM_SKILL` + `ENGINE_SIM_SKILL_P` (randomModeSkill, `ENGINE_SIM_MODE=super|balanced|constructed|mirror` – plná AI proti AI s p náhodných tahů, comebacky), `ENGINE_SIM_DECKGEN="popis=C5,M15,A15,S15,w1,N50;…"` + `ENGINE_SIM_SETUP` (superDeckVariants – kvóty surovin, váha karet, které neútočí ani nestaví, `N` velikost balíčku, `K` kopií na výběr, `H`/`X` startovní/maximální ruka).
- `ENGINE_SIM_DIAG=<id>` (randomModeDiag): jak hry končí, průměr kol, jak často AI kartu zahraje / zahodí → `engine-diag.txt`.
- **Proč „celá hra“ klame:** ve vyváženém módu AI proti AI dojdou do vyčerpání balíčků ~75–80 % her (průměr ~25 kol). Kdo má víc karet, hraje na konci sám → karty, které balíček prodlouží (Hydra: 3 hlavy), dostanou obří bonus a lízání (Průzkumník, Krvavý pakt) je naopak záporné. Tempo tenhle efekt odstraní. Pravda bude mezi – záleží, jak dlouho trvají skutečné hry.

## Related pages
- [[cards/effects]] — effects and their values
- [[cards/decisions]] — AI with Decision cards
- [[mechanics/combo]] — Combo + AI interaction

## Changelog
- 2026-05-21: Page created; DecisionMine AI logic added
- 2026-05-29: Documented lethal detection + combo-chain lethal lookahead (`comboSetupForLethal`); DecisionChooseResource AI picks least-held resource; smarter discard (keep strong cards)
- 2026-07-12: Discard rules documented + fix: AI no longer discards with an empty deck (was a pure card loss — e.g. threw away Nedobytná pevnost instead of waiting); discard now only with a full hand + non-empty deck
- 2026-07-12: Endgame last-chance fallback fix: AI no longer force-plays a zero-effect conditional card (e.g. Zásobník with unmet CastleBelow condition) as a "last chance" when losing with empty decks — `realizedAttackOrBuild()` now condition-aware, absolute fallback requires effectScore > 0
- 2026-07-16: Fixed Inspirace/TOTO KOLO scoring: `totoKoloPenalty`/`totoBuff` used to key off `comboCardsInHand` (any `isCombo` card), but the actual trigger checks `card.type` against the effect's `cardType` filter — unrelated. Replaced with `matchingTypeCount()`; added new `waitForSetupPenalty` to stop the AI playing its Magie payoff cards before the Inspirace-style setup card
- 2026-09-21: Deliberate discard — the AI now weighs a card's `discardEffects` against its best play (`discardValueNow`/`bestDeliberateDiscard`); previously discard was only a forced fallback, so Zapomenutá poznámka was always played even with a 2-card hand and plenty of magic.
- 2026-09-21: AI discard now matches the player's rule — once per turn, does not end the turn (`canDiscard`/`aiDiscardUsed`); deliberate discard compares against the card's keep value instead of the best play.
- 2026-09-26: Decision cards with an empty source (Likvidace against an empty deck, Vzpomínka with an empty discard, Intuice with an empty deck) and hand-targeting cards against an empty hand are now treated as no-ops — the AI no longer pays for them, and discards them first.
- 2026-09-26: The AI now passes to win — with both decks empty, the player just passed and a higher castle, waiting resolves the game in its favour; it used to play on and give the lead away.
- 2026-09-28: Discard to afford — the AI discards a card with a resource-gaining discard effect (Zoufalý žold) when that makes an otherwise unaffordable, more valuable card playable in the same turn (`discardToAfford`); unit test `AiDiscardToAffordTest`. Before, it always played Zoufalý žold (keep 7 vs discard 4) and never used it to reach an expensive card.
- 2026-09-28: Discard for resources — a card whose discard adds resources is discarded when another card of that resource is in hand (`discardForResources`); fixes Zoufalý žold being played for 5 instead of used as a free +3 Attack (user's point).

## Soupeřova Prokletá brána (2026-12-23)

`gatePenalty()` v `AiEngine.score()`: dokud brána v tomto tahu nezasáhla, útok dostane −14, pokud škoda zvládnutelná za tah (`gateTurnDamage` = útoky s Combem + nejsilnější ukončující) nedosáhne 10 (+8 s Prokletou korunou, +3 s Temným kodexem). Jinak jen malá srážka, aby AI začala nejsilnějším útokem. Neplatí pro vítězný útok, soupeře pod 20 hradu nebo blízko výhry stavbou, plnou ruku a prázdné balíčky. Testy `AiCursedGateTest`.

## Visible thinking and mulligan (2027-01-02)

- `AiGestures.kt` drives the same `OppFocus` gestures as a live online opponent. They are not random: drawn card first, then the up to three best moves by `aiChooseAction` (`aiOptions` in `GameViewModel`), then hesitation between the best two while Mistr computes; a clear move is played at once. A card is held for discarding only when discarding is a real option. No effect on the chosen move.
- `AiMulligan.kt`: learned opening exchange, quick game only (campaign and roguelike are tuned without it). Runs after the player's mulligan in `afterMulligan`; the player is locked meanwhile. Details: [[systems/ai-training]].
