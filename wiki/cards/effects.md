# CardEffect — All Effects

> Sealed class `CardEffect` in `CardEffect.kt` defines every possible card effect. `GameLogic.kt` applies them; Decision effects are no-ops in GameLogic and handled by ViewModel / GameSession.

## Basic effects

| Effect | Parameters | Description |
|--------|------------|-------------|
| `AddResource` | type, amount | Instantly adds resources |
| `AddResourceDelayed` | type, amount, turns | Adds resources after N turns |
| `AddMine` | type, amount=1 | Permanently increases mine production |
| `BuildWall` | amount | Adds (or removes) wall height |
| `BuildCastle` | amount | Adds (or removes) castle height |
| `ConvertWallToCastle` | — | Converts the caster's ENTIRE current wall HP into castle HP (wall drops to 0). Value is dynamic (depends on wall HP at cast time), unlike the fixed-amount `BuildCastle`. |
| `ResetCastleWall` | — | SETS the caster's castle and wall to their values at the start of the battle (up or down). Start values include passive abilities and handicaps: `startCastle` / `startWall` in the player state, saved with roguelike battles. Used by `"200"` Poslední svého rodu. |
| `AttackPlayer` | amount | Attacks player — hits wall first, overflow goes to castle |
| `AttackWall` | amount | Attacks wall ONLY, no overflow to castle |
| `AttackCastle` | amount | Direct castle hit — ignores wall |
| `StealResource` | type, amount | Steals resources from opponent and adds them to self |
| `DrainResource` | type, amount | Destroys opponent's resources (no gain for self) |
| `StealCastle` | amount | Steals HP from opponent's castle and adds to own |
| `DestroyMine` | type, amount=1 | Reduces opponent's mine (min 1) |
| `StealCard` | count=1 | Steals random cards from opponent's hand |
| `BurnCard` | count=1 | Destroys random cards from opponent's hand |
| `AddCardsToDeck` | cardId, count | Adds copies of a card to own deck (shuffled in) |
| `ExplodeCards` | cardId, castle, wall | Every copy of the card in the opponent's hand and deck disappears and costs them castle and walls (card 201) |
| `AddToOpponentDeck` | cardId, count | Shuffles copies of a card into the **opponent's** deck |
| `DrawCard` | count=1 | Draws cards from own deck to hand |
| `DrawBoth` | count=1 | Both players draw cards |
| `GiveRandomCard` | costType | Puts a random card of given costType into **own** hand |
| `TrapOnDraw` | effect | Trap: instead of entering hand the card auto-triggers its effect on draw; card goes to discard. Supported inner effects: `AttackCastle/Wall/Player`, `BuildCastle`. Trap cards are filtered out of DeckBuilder. |
| `ModifyHandCost` | delta, targetOpponent=false | Raises or lowers card costs in one player's hand for the rest of the turn |
| `RandomizeHands` | — | Shuffles both hands together and redistributes randomly |
| `ConvertMine` | from, to | Converts 1 unit of mine `from` → `to` |
| `SwapHands` | — | Swaps both players' entire hands |
| `SmartJoker` | — | Decision: player picks 1 best card from a set of 4 — best of each type (Magic / Attack / Build / Chaos) |

## Conditional effects

| Effect | Parameters | Description |
|--------|------------|-------------|
| `ConditionalEffect` | condition, effect | Applies `effect` only if `condition` is true |

### Conditions
- `UniqueDeck` — no two cards with the same base id in the caster's current DRAW pile (not the starting deck). An empty pile qualifies; rats and bombs shuffled in by the opponent can break it. Online the server sends `uniqueDeck` in `myState`, because the client does not know its own deck.
- `ResourceAbove(type, threshold)` — player has ≥ threshold of resource type
- `ResourceMoreThanOpponent(type)` — player has more of resource type than opponent
- `WallAbove(threshold)` / `WallBelow(threshold)` — wall height
- `CastleAbove(threshold)` / `CastleBelow(threshold)` — castle height

## Persistent effects (This Turn)

| Effect | Parameters | Description |
|--------|------------|-------------|
| `CloneNextPlayed` | count=2 | Next played card is cloned N times into deck |
| `DrawPerCardPlayed` | cardType=null | Draw 1 card for each subsequent card played (of given type) |
| `GainResourcePerCardPlayed` | type, amount, cardType=null | Gain `amount` resources per subsequent card played |
| `GainCastlePerCardPlayed` | amount, cardType=null | Gain `amount` castle per subsequent card played |
| `ShapeShift` | — | At start of each turn, card transforms into a random card |

## X-cost effects

Card costs 0 but consumes ALL available resources of the given type on play (X = total consumed).

| Effect | Divisor | Description |
|--------|---------|-------------|
| `XScaledAttackPlayer` | 2 | Attacks for X/divisor |
| `XScaledAttackCastle` | 2 | Direct castle hit for X/divisor |
| `XScaledBuildCastle` | 2 | Repairs castle for X/divisor |
| `XScaledDualResource` | typeA, typeB, 2 | Adds X/divisor to both resource types |

## Decision effects (see [[cards/decisions]])

| Effect | Description |
|--------|-------------|
| `DecisionBurnOpponent` | N cards from opponent's deck; player picks one to discard |
| `DecisionChooseType` | N random cards of given type; player adds one to hand (with optional discount) |
| `DecisionFromDiscard` | N cards from own discard pile; player adds one to hand |
| `DecisionFromDeck` | N cards from own deck; a copy arrives in hand (original stays) |
| `DecisionMine` | Exactly 4 options: 1 random mine of each type (MAGIC/ATTACK/STONES/CHAOS), cost resource rolled first; `ConvertMine` counts |
| `DecisionChooseResource` | Options (`ResourceOption(type, amount)`) shown as placeholder cards; player gains the chosen resource |
| `SmartJoker` | 4 situationally-best cards (one per type); player adds one to hand |
| `PeekAndStealHand` | Shows opponent's full hand; player steals one card |

## Special attack effects

| Effect | Params | Description |
|--------|--------|-------------|
| `MomentumAttack` | base, bonusPerAttack | Attacks for `base + bonusPerAttack × attackCardsThisTurn` |
| `BoostCardAttack` | cardId, amount | Permanent: your cards `cardId` (hand, deck, added later) attack for `amount` more; stacks. Stored in `PlayerState.cardAttackBoost` (server `state.cardAttackBoost`, sent in myState/oppState). Applied at play by `Card.playEffects(p)` / server `playEffects(card, state)` – the first `AttackPlayer` gets the bonus. In hand the boosted value replaces the base number in bold (`boostedDescription`, `CardPreview.boost`). Lich `"175"` → Kostlivci +4. Helper cards.js `bca(id, n)`. |

## Morph cards (Mirror / Clone)

| Effect | Card | Description |
|--------|------|-------------|
| `Mirror` | `"C41"` Zrcadlo | On play, copies the effects of the **opponent's** last played card |
| `Clone` | `"C42"` Klon | On play, copies the effects of the **own** last played card |

**Cost rules** (identical offline and online — parity fixed 2026-07-12):
- **Zrcadlo** pays its own cost (3 MAGIC) + its own `costModifier` (Kletba cen / discounts).
- **Klon** pays in the **copied card's** resource type; cost = copied card's *effective* cost (incl. its discounts) **+1** + Klon's own `costModifier`. With no source (nothing played yet) it pays its own base cost and its effect falls back to +2 MAGIC.
- `costModifier` from `ModifyHandCost` must survive the morph re-stamp: offline `updateCloneCards` re-runs each turn and subtracts its previous +1 surcharge before re-applying; the online client takes `costModifier` from the server instead of hardcoding it.

Implementation: server charges in `GameSession._handlePlayCard` (cloneSrc branch), offline in `GameLogic.updateCloneCards`; the online client renders morph cards in `OnlineLobbyViewModel.parseCardArray`.

## Related pages
- [[cards/types]] — card types
- [[cards/decisions]] — Decision mechanic in detail
- [[mechanics/combo]] — Combo + CloneNextPlayed
- [[architecture]] — where effects are implemented

## Changelog
- 2026-12-06: `BlockMine` removed – mine blocks are curses (`MINE_BLOCK_AURAS`), see [[mechanics/auras]].
- 2026-05-21: Page created
- 2026-05-26: Added missing effects: GiveRandomCard, TrapOnDraw, AddToOpponentDeck, ModifyHandCost, RandomizeHands, SmartJoker
- 2026-05-28: Documented DecisionChooseResource, PeekAndStealHand, MomentumAttack
- 2026-07-12: Morph cards section (Mirror/Clone) + cost rules; fixed online/offline parity: online server now charges Klon as source+1 in source's resource type; Kletba cen (`ModifyHandCost`) no longer visually lost on Zrcadlo/Klon
- 2026-07-26: Added `ConvertWallToCastle` (new effect, first used by "Pohlcení hradeb" `"139"`) — wired through `CardEffect.kt`/`GameLogic.kt`/`CardRepository.kt`/`AiEngine.kt` offline and `engine.js`/`GameSession.js`/`cards.js` (`cwtc()` helper) online. See [[mechanics/discard]] changelog for the 6 new discard-mechanic cards added alongside it.
- 2026-05-29: DecisionChooseResource now shown as placeholder cards (not buttons)
- 2026-12-02: Nové efekty (0.10.5): `WallStrike` (Živá hradba – útok za vlastní hradby, ty padnou na 0), `AttackPerDiscard` (Nekromant – útok za velikost odhazovacího balíčku), `Ward` (Neprůrazná magie – aura, viz [[mechanics/auras]]), `DecisionConvertResource` (Kámen mudrců – dvoukrokové Rozhodnutí: co dáš → na co se celá zásoba přemění 1:1; klient `convertFrom` v GameViewModel, server `pendingDecision.convertFrom` + DECISION_REQUEST s `convertStep` 1/2), `ResourcePerWall` (Živá hradba při zahození – +1 suroviny za každých N hradeb). Helpery cards.js: `ws() apd() wrd() dcv() rpw()`. AI: `asPlainAttack`, `bestConvert`, `convertGain` v AiDecisions.kt.
- 2026-12-02: `AddAura(kind, turns, amount, onOpponent)` – obecný trvající efekt (Cech stavitelů `MASONS`, Polní tábor `CAMP`, Krvavý měsíc `BLOOD_MOON`, Mor `PLAGUE` na soupeři), viz [[mechanics/auras]]. Kámen mudrců je legendární.
- 2026-12-02: `DecisionDispelAura` (Očista), `DispelRandomAura` (Průzkumník) – rušení aur; Krvavý měsíc nastavuje `attackBonusTurn` tikem na začátku tahu.
- 2026-12-03: Nové aury `BONFIRE` (Strážní oheň), `FORGE` (Kovárna), `OBSERVATORY` (Hvězdná observatoř), `SINKHOLE` (Propadlina), `CRIPPLE` (Ochromení) – viz [[mechanics/auras]]; rozhodnutí `DecisionChooseEffect` (Válečná rada) a `DecisionDiscardCopies` (Kronikář věků) – viz [[cards/decisions]]. Útoky na hráče se při záporném bonusu ořežou na 0. Helpery cards.js: `dce(...)`, `ddc(n)`.
- 2026-12-04: `BoostCardAttack` (Lich – trvalé posílení útoku karet podle id; základ pro další mechaniky „vylepšení hodnot na kartě“). Kostlivec `"166"` je běžná karta (3 kopie).
- 2026-12-22: `DecisionStealAura(chaos)` (Zloděj run `"195"`) – ukradne vybranou soupeřovu auru, jinak chaos; popis v [[mechanics/auras]].
- 2026-12-22: `DecisionCastAura`, `DrawAuraCard`, `RandomAuraCard`, typ `CURSE` v `DecisionChooseType`, aura `CURSED_GATE` (karty 188–193) – popis v [[mechanics/auras]]. Zrcadlo / Klon nekopíruje jiné Zrcadlo / Klon bez předlohy (`isCopyCard`, dřív nekonečná smyčka).
