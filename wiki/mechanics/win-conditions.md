# Win Conditions

> The game ends when a win condition is met or after round 60.

## Win conditions (GameState.checkWinCondition)

| Condition | Result (GameResult) |
|-----------|---------------------|
| Round > 60 | Resolved by castle height (resolveByHp) |
| Both castles ≤ 0 (simultaneous) | DRAW_BOTH_DEAD |
| Both castles ≥ winTarget (simultaneous) | DRAW |
| Player's castle ≤ 0 | PLAYER_CASTLE_DESTROYED |
| AI castle ≤ 0 | AI_CASTLE_DESTROYED |
| Player's castle ≥ playerWinTarget | PLAYER_CASTLE_BUILT |
| AI castle ≥ aiWinTarget | AI_CASTLE_BUILT |
| Higher castle after round 60 (player) | PLAYER_HP_WINS |
| Higher castle after round 60 (AI) | AI_HP_WINS |
| Equal castles after round 60 | DRAW |

## Win target and starting castle

| Mode | Start castle | Win target (build) | Start wall | Wall cap |
|------|--------------|--------------------|------------|----------|
| Constructed – own deck offline, online `normal` | 50 (`CONSTRUCTED_START_CASTLE`) | 100 (`CONSTRUCTED_WIN_TARGET`) | 15 | 40 (`CONSTRUCTED_MAX_WALL`) |
| Random balanced, super-random (offline and online `super_random`) | 30 | 70 | 15 | 40 (`MAX_WALL`, since 0.6.4 the same in all modes) |
| Campaign, roguelike, arena | per opponent / run | per opponent / run | | |

The constructed wall cap went from 50 to 40 later on 2026-10-02 (35 was tried first; measurements in wiki/log.md).

Constructed went from 35 / 70 to 50 / 100 on 2026-10-02 so that a weak draw does not lose the game in two turns: both routes now need 50 (kill 50, build +50). Measured before the change (engine, `EngineSimulation.pacing`): games over by round 12 21.9 % -> 6.3 %, the side behind by >= 15 after round 8 wins 33.0 % -> 39.3 %, average 17.7 -> 21.5 rounds; cost: games decided on castle height 9 % -> 25 %, build presets without big finishers (Kartář, Obránce2) much weaker.

Passive abilities add **+5** to a target: `extra_castle` to its owner (and +5 start castle), `iron_bastion` to the opponent. Offline the two can stack for the AI (+10); online they do not (max +5). The castle cap is `MAX_CASTLE` = 150 (client `PlayerState.kt`, server `engine.js`) – it must stay above every target, otherwise a 105 target would be unreachable.

## 60-round limit

Implemented on both sides:

**Kotlin (GameState.kt):**
```kotlin
fun checkWinCondition(): GameResult? {
    // ... other conditions first
    currentTurn > ROUND_LIMIT -> resolveByHp()
}
```

**Node.js (GameSession.js):**
```javascript
if (this.turnNumber > ROUND_LIMIT) {
    this._endGame(resolveByHp(this.state.A, this.state.B));
    return;
}
```

## Empty-deck skip rule (online)

With **both decks empty**, the game ends by `resolveByHp` only after **both players passively skip** their turn in a row (`skippedEmptyDeck.A && skippedEmptyDeck.B` in `GameSession`).

A skip counts as *passive* only when the player did nothing that turn. The client sends `SKIP_TURN` whenever both decks are empty — even after the player played combo cards — so the server tracks `actedThisTurn` (set by `PLAY_CARD`/`DISCARD_CARD`, reset when the player's turn starts): a `SKIP_TURN` from a player who acted is treated as a normal end-turn and clears their skip flag. Any play/discard also clears the player's own flag; the offline ENDGAME AI branch never discards for the same reason (would prevent the draw condition from ever triggering).

**Button label:** „Ukončení hry" appears only when passing really ends the game. Online the server says so in `GAME_STATE.passEndsGame` (opponent already skipped and I have not acted, or it is the last turn of the round limit); offline `GameViewModel.waitEndsGame`. Since 2026-12-23 the offline game also ends when the AI skips first and the player right after it.

## Fatigue (Únava) – all modes since 2027-01-01 (trial)

Every draw from an empty deck costs castle height: 2, then 4, 6… (`FATIGUE_STEP`; `PlayerState.fatigue` = last damage, never resets). It counts the turn draw and draws from cards and ignores walls and Neprůrazná magie.

- **Switch:** `PlayerState.fatigueOn`, set for both players wherever `GameViewModel` creates a battle (constructed, super random, campaign, roguelike); the server sets it in `createPlayerState` (engine.js). Saved with the match (`fatigue` in `RogueBattleCodec`); a match saved before the change keeps the old rule.
- **Rule:** `PlayerState.drawCards` returns each fatigue draw in `DrawResult.traps` as a card from `fatigueCard(n)` (`FatigueCard.kt`). The card exists only in code: not in `cards.json`, the catalogue, the hand or the discard pile.
- **Online:** the server sends only `fatigue` (last damage) and `fatigueOn` with each state. `OnlineLobbyViewModel.playFatigue` shows every new step one by one; until then the board adds the missing damage back (`fatigueShown`, `fatigueOwed`). TURN_READY and the result wait for it. Older servers send neither field and play without Fatigue; older apps on a new server only see the castle drop.
- **End of game:** two passive skips and two empty hands no longer end the game. The 60-round limit stays as a safety net.
- **AI:** drawing beyond the deck is a cost (2 points per castle point), lethal draws are never chosen; making the opponent draw from an empty deck is a gain. The ENDGAME "just wait" branch is off.
- **UI:** `FatigueOverlay` flies the card from the empty deck and turns it over; the card dissolves into black smoke (`cardSoot`), which gathers above the castle and forms a black sword that stabs it (`fatigueSword` in `BattleFxFatigue.kt`; size, cracks, stones and smoke grow with the damage). Castle drops at the stab (`fatigueHitMs`; shorter when several come at once; without card effects right as the card dissolves). The empty deck shows a miniature with a bone outline (`FatigueMiniFrame`) and the next damage (`fatigueNext`). Preview: `tools/fx_nahled.sh <dir> unava2,unava14 0.1 0 -1`.

## Related pages
- [[overview]] — game overview
- [[mechanics/game-flow]] — turn flow
- [[systems/online]] — online resolution

## Changelog
- 2027-01-01: Fatigue in all modes.
- 2026-12-26: Fatigue in offline Constructed (trial).
- 2026-12-22: Limit 99 -> 60 rounds (`ROUND_LIMIT` in GameState.kt and GameSession.js); the server now also plays the last round out. Sim: 0 % of constructed and 0.02 % of super-random games last longer.
- 2026-12-07: Wall cap of the random modes corrected to 40 (the table still said 50). Sim of super-random with constructed values (50/100/40): games decided on castle height 25 % -> 56 %, kept 30/70.
- 2026-05-21: Page created; 60-round limit added
- 2026-07-12: Empty-deck skip rule documented + fix: SKIP_TURN after playing cards (combo) no longer counts as a passive skip — game ended prematurely instead of starting the next turn
