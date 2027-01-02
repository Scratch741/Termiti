# Decision Cards

> Decision cards interrupt the game flow — after playing, an overlay appears with card choices. The player picks one, the effect is applied, then the turn continues.

## How Decision cards work

1. Player plays a Decision card
2. `playCard()` detects a Decision effect → saves state to `decisionPlayer/decisionAi/decisionOld/decisionEffect`
3. UI shows `DecisionState` overlay (4 options)
4. Player picks → `resolveDecision(chosen)` → effect applied → turn continues

### Which cards an offer may contain
Non-collectible cards (`isPlaceholder`) are split by `Card.isPileJunk` (server `isPileJunk` in `cards.js`):

| Offer source | Rule | Effects |
|---|---|---|
| Full card pool | never any `isPlaceholder` card | `DecisionChooseType`, `DecisionMine`, `SmartJoker` |
| A concrete pile (deck, discard, hand) | hide only `isPileJunk` = trap (`TrapOnDraw`, Bomba) or dead card with no play effect (Krysa, Explodovaná bomba) | `DecisionBurnOpponent`, `DecisionFromDiscard`, `DecisionFromDeck`, `DecisionDrawFromDeck`, `PeekAndStealHand` |

Chain steps such as Probuzení kolosu (141) and Úder kolosu (142) are real playable cards once they are in a pile, so pile decisions offer them; full-pool offers must not, otherwise Rekrut or Průzkum dolů could create them out of nothing.

### Critical implementation note
If a Decision card also has `DrawPerCardPlayed` or other accumulated draws, they are saved to `decisionPendingDraws` and executed **after** the player's choice inside `resolveDecision()`.

## Decision effects and their cards

### `DecisionChooseType(cardType, picks=4, costReduction=0)`
Offers `picks` random cards of `cardType` from the full pool. Player adds the chosen one to hand with a `costReduction` discount.

| Card | ID | Cost | cardType | costReduction |
|------|----|------|----------|---------------|
| Rekrut | 109 | 3 ATTACK | "Útok" | 2 |
| Stavitel | 112 | 3 STONES | "Stavba" | 2 |
| Goblin šaman | 113 | 3 MAGIC | "Magie" | 2 |
| Chaotický mudrc | 114 | 3 CHAOS | "Chaos" | 2 |

### `DecisionBurnOpponent(picks=4)`
Shows `picks` random cards from opponent's **deck**. Player picks one to discard (moves to opponent's discard pile).

| Card | ID | Cost |
|------|----|------|
| Likvidace | 108 | 4 CHAOS |

### `DecisionFromDiscard(picks=4)`
Shows `picks` cards from own **discard pile** (excludes the just-played card). Player adds chosen one to hand.

| Card | ID | Cost |
|------|----|------|
| Vzpomínka | 110 | 2 MAGIC |

### `DecisionFromDeck(picks=4)`
Shows `picks` cards from own **deck**. A **copy** arrives in hand — original stays in deck.

| Card | ID | Cost |
|------|----|------|
| Intuice | 111 | 2 MAGIC |

### `DecisionMine`
Shows exactly **4 options**: 1 random mine of each type (MAGIC, ATTACK, STONES, CHAOS). For each type the **cost resource** is rolled first, then a card of that cost, because most mine cards cost magic. A conversion (`ConvertMine`, Chaotická přeměna C35) counts as a mine of its target type. Player adds the chosen mine to hand.

| Card | ID | Cost |
|------|----|------|
| Průzkum dolů | 117 | 1 MAGIC |

### `DecisionChooseResource(options, drain)`
`drain = true` (Sabotér `067`, 2026-12-01): the chosen resource is lost by the opponent instead of gained; the AI picks `bestDrain`.

Each option is a `ResourceOption(type, amount)`. The overlay renders each option as a **placeholder card** (`resourcePlaceholderCard()` builds a synthetic `Card` carrying an `AddResource` effect + the matching resource art), so it reuses the normal card-picker UI rather than custom buttons. On pick, `resolveDecision` reads the placeholder's `AddResource` effect and grants the resource. Online sends `chosenId = resType.name`.

| Card | ID | Cost | Options |
|------|----|------|---------|
| Alchymistova volba | 124 | 2 MAGIC | 4 Magic / 4 Attack / 4 Stones |

Title/subtitle come from `decisionAlchemyTitle` / `decisionAlchemySubtitle` (localized).

### `DecisionChooseEffect(options)` (2026-12-03)
Each option is a whole list of effects; the chosen list is applied with `applyEffects`. Options are shown as cards built by `effectOptionCards` (AiDecisions.kt, shared offline/online): id `__eff_N`, text from `effectOptionText` (`effAttack` / `effWall` / `effCastle` / resource), art: Válečná rada has its own (`WAR_COUNCIL_ARTS`: `art_rada_utok`, `art_rada_hradby`, `art_rada_zbrane`); any other card falls back to Silný úder `"007"` for an attack, Kamenný val `"030"` for walls, resource placeholder art for a resource. AI: `bestEffectOption` (lethal attack › walls when low › resource when short). Server: options `__eff_N` with `baseId` = the card; the client rebuilds texts and art from its own card data.

| Card | ID | Cost | Options |
|------|----|------|---------|
| Válečná rada | 164 | 3 ATTACK, combo | zaútočí za 6 / hradby +8 / útok +5 |

### `DecisionDiscardCopies(copies=2, picks=4)` (2026-12-03)
Offer = up to 4 distinct cards from your own discard pile (not the card just played, no `isPileJunk`). The chosen card stays in the discard pile; `copies` fresh copies (`isGenerated`, new id) are inserted at random positions of the deck (`shuffleCopiesIntoDeck`). AI: `bestChronicle` = most expensive card. Server sends `copies` in DECISION_REQUEST.

| Card | ID | Cost |
|------|----|------|
| Kronikář věků | 165 | 3 MAGIC |

## AI behavior for Decision cards

AI auto-picks the first option for most Decision effects. Exceptions:

- **`DecisionMine`** — AI picks the mine type it has the **least** of (minimizes `ai.mines[resType]`)
- **`DecisionChooseResource`** — AI picks the resource it has the **least** of (minimizes `ai.resources[type]`)

## Picking what to offer (`scoreCardForSituation`)

`Magický žolík` (`"118"`, `SmartJoker`) offers one card per type — the best **Magie / Útok / Stavba / Chaos** card for the situation — and the same scorer picks the AI's own Decision options (`GameViewModel:1946/1959`). It must therefore see what a card really does **right now**:

- **Conditional effects are resolved first.** `ConditionalEffect` is flattened against the current state via `checkCondition`: condition met → score the inner effect, not met → contribute nothing. (Before 2026-09-25 the whole `ConditionalEffect` fell through to `else -> 2.0`.)
- **Lethality is summed over the whole card, not per effect.** Castle damage from every effect is added up — `AttackCastle`, `StealCastle`, the X-scaled variants, and the part of `AttackPlayer` that gets past the wall (an `AttackWall` on the same card lowers that wall first) — and only the total is compared with the opponent's castle HP. The same applies to building: total `BuildCastle` + `ConvertWallToCastle` + X-scaled vs. the HP still missing to `winTarget`. A winning card scores 200.

Worked example (the bug that prompted this): opponent at 9 castle / 9 wall, player holding 7 attack. `Odstřelovač` (`"026"`, 5 castle damage + 5 more while attack > 5) deals 10 and wins, but per-effect scoring gave it 5×12/9 + 2.0 = **8.67** and offered `Přímý zásah` (8 damage, **10.67**) instead — a card that does not win. Now Odstřelovač returns 200; with only 4 attack its condition fails and it correctly drops to 6.67, below Přímý zásah.

## Online (GameSession.js)

Server handles Decision via:
- `_buildDecisionOptions(side, effect, playedCardId)` — generates options
- `DECISION_REQUEST` message → client shows overlay
- `_resolveDecision(side, chosenId)` — applies the choice
- Timeout = remaining turn time + remaining timebank; auto-resolves to first option

## Related pages
- [[cards/effects]] — all effects
- [[mechanics/combo]] — Combo + Decision interaction
- [[systems/ai]] — AI scoring of Decision cards
- [[systems/online]] — server implementation

## Changelog
- 2026-05-21: Page created; Průzkum dolů (117) added
- 2026-05-28: Added `DecisionChooseResource` (Alchymistova volba 124)
- 2026-05-29: `DecisionChooseResource` now renders options as placeholder cards (not buttons); localized titles
- 2026-09-25: Documented `scoreCardForSituation` after fixing it — conditional effects were scored as a flat 2.0 and lethality was judged per effect, so Magický žolík could withhold the card that wins the game.
- 2026-10-02: Pile decisions offer chain steps (Probuzení/Úder kolosu) via `isPileJunk`; Průzkum dolů (`DecisionMine`) no longer offers non-collectible cards.
- 2026-12-01: `DecisionMine` offers conversions (C35) and rolls the cost resource first.
- 2026-12-02: `DecisionDispelAura` (Očista `"159"`): volby = aury obou stran jako karty (`auraOptionCards`), viz [[mechanics/auras]].
- 2026-12-03: `DecisionChooseEffect` (Válečná rada `"164"`) a `DecisionDiscardCopies` (Kronikář věků `"165"`).
- 2027-01-02: Krysař (`"201"`) is no longer a decision: `AddToOpponentDeck(134, 4)` + `AddCardsToDeck(202)`. `"202"` Výbuch krys (token, 2 chaos) = `ExplodeCards(134, 4, 4)`. The engine still supports `ExplodeCards` inside `DecisionChooseEffect`.
