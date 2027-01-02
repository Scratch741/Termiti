# Online Multiplayer

> Online games run over a Node.js WebSocket server. `GameSession.js` manages game state; the client (`OnlineLobbyViewModel.kt`) communicates via messages.

## Architecture

```
Android client ←→ WebSocket ←→ Node.js server (GameSession.js)
```

The client sends actions (play, discard, decision_response) and the server sends back the updated state.

## Protocol version handshake

The client sends `protocolVersion` in its `JOIN` message. The server compares it to `PROTOCOL_VERSION` (`server/server.js`, currently `1`) which must match `PROTOCOL_VERSION` in `OnlineLobbyViewModel.kt`. On mismatch the server **rejects the JOIN** (does not close the socket, to avoid a reconnect loop) with:

```javascript
{ type: 'VERSION_MISMATCH', server: N, client: N, msg: 'Tvá verze hry je zastaralá. Aktualizuj aplikaci…' }
```

Bump `PROTOCOL_VERSION` (both sides) on any breaking change to the protocol or shared card data. Independent of the game's SemVer (see [[architecture]]).

## Heartbeat (zombie connection detection)

`server.js` runs a 10s ping/pong heartbeat (30s before 2026-12-25) (`wss.clients` → `ws.ping()`, `ws.isAlive` flag flipped by the `pong` handler, `ws.terminate()` if a client missed the previous ping). Without this, a connection that dies without a clean TCP FIN/RST (WiFi drop, OS suspending the app, app killed in background — all common on mobile) stays `readyState === OPEN` on the server **indefinitely** (until the OS-level TCP timeout, often hours) — the player becomes a permanent "ghost" in `players`/`queue`/`superQueue`: inflates/desyncs the online count shown to different clients (depends on when each one last received a `COUNT` broadcast) and can leave a real player stuck searching forever if the ghost occupies the matchmaking queue. `ws.terminate()` triggers the normal `'close'` handler, so ghost cleanup reuses the existing disconnect/reconnect-grace-period logic — no separate cleanup path needed. Fixed 2026-07-16.

## Key messages

### Client → Server
| Message | Description |
|---------|-------------|
| `JOIN` | Register; carries `protocolVersion` (handshake) |
| `play` | Play a card (cardId) |
| `discard` | Discard a card (cardId) |
| `decision_response` | Decision overlay pick (chosenId) |
| `mulligan` | Mulligan selection |

### Server → Client
| Message | Description |
|---------|-------------|
| `STATE` | Updated game state |
| `DECISION_REQUEST` | Show Decision overlay (effectType, options, timeoutMs; `resourceOptions` for DecisionChooseResource) |
| `OPPONENT_DECIDING` | The other player is choosing in a Decision: hold the card animation and show "Soupeř vybírá" until the next `GAME_STATE` / `GAME_OVER` (old clients ignore it) |
| `CARD_LOST` | Card loss animation (burn, steal); `fromHand` marks losses taken out of a hand |
| `VERSION_MISMATCH` | Client protocol version incompatible → "update the app" |
| `GAME_OVER` | Game ended (result); `myStats` / `opponentStats` hold rating and W/L/D with this game counted, for the stats window (old servers omit them) |
| `GAME_ERROR` | Action error |

## Decision in online games

Server generates options via `_buildDecisionOptions()` and sends `DECISION_REQUEST`. Client shows overlay; after pick sends `decision_response` with `chosenId`.

**Timeout:** Remaining turn time + remaining timebank. On timeout the server auto-resolves to the first option.

**Timebank:** Each player has a timebank (seconds). Time spent on the Decision overlay is deducted from the timebank.

**Turn timer (v0.10.8):** 45 s per turn (`TURN_SECONDS`) + 60 s personal timebank (`TIMEBANK_SECONDS`). A new turn starts **paused** (`turnPaused` in GAME_STATE timer fields): the active player's client sends `GAME_ACTION` `TURN_READY {turn}` once the opponent's card animations, the "Your turn" banner (`TURN_BANNER_MS`) and aura ticks have finished (`BattleFxClock.awaitIdle`). The server then starts the countdown and sends `TURN_TIMER` (timer fields + `turnNumber`) to both. Fallback: `TURN_READY_MAX_MS` 8 s (15 s before 2026-12-23; while waiting the client hides the turn number); any action by the active player starts it immediately. Old clients (no TURN_READY) just get the 8 s grace; new clients only send TURN_READY when the state contains `turnPaused`. While the client holds the handover (opponent's last card still animating) it shows the opponent's time frozen.

**TURN_TIMER matching:** `turnNumber` is per *round* – both players' turns share it – so a timer must be matched by turn **and** `activeSide` (`withTurnTimer` in `ArenaClock.kt`). The server sends `activeSide` in TURN_TIMER; for older servers the client uses the side of the last received GAME_STATE (`lastActiveSide`). Delayed combo states (`_pumpRevealQueue`) get fresh timer fields when they are sent. All displayed values come from `OnlineGameState.clocks(now)`; time stands still while `turnPaused` or `turnEnding`. Tests: `OnlineClockTest`, `session.test.js`.

**Timer display:** `ArenaClock.kt` – the arc around the portrait drains (gold = turn, amber = last 10 s, red = timebank) (`PortraitClock`). Medallions sit on the ring: turn time on the outer side (active player only), timebank with an hourglass on the inner side (both players); while the timebank drains it grows, turns red and the turn medallion disappears. When the next turn's state arrives but waits for animations, the shown clock stops (`clockStopAt`). `TURN_FULL_MS` / `BANK_FULL_MS` must match the server constants.

**Loss order:** `CARD_LOST` is sent before the state of the card that caused it. The client holds losses caused by the opponent's card (`lossFromOppCard`, overdraw included) in `lossGate` until that state is shown. The server queues `CARD_LOST` behind paced states so it cannot overtake earlier plays. Flags `ownCard` + `causedByMe` together mean the opponent lost their **own** card.

## Gotcha: `lastPlayedCard` masking CARD_LOST displays

`GAME_STATE`'s `lastPlayedCard` field always wins over a preceding `CARD_LOST` message on the client — the client's discard-slot / ghost display (`NewBattlefield`'s `lastCard`/`lastCardAction`) is a single value, not a queue, so whichever message the client processes *last* determines what the center slot shows. `this.lastPlayedCard` on the server is only reset in `_handleEndTurn`/`_handleSkipTurn`, **not** automatically after `_handlePlayCard`'s non-combo branch calls `_advanceTurn()` — so a stale "X played card Y" can survive into the *next* player's `GAME_STATE` and silently overwrite a same-tick `CARD_LOST` (e.g. an overdraw burn), even though the burn is still correctly logged (the log is an append-only list, unaffected).

**Fix pattern:** explicitly `this.lastPlayedCard = null; this.lastPlayedAction = null;` before the next `_sendStateBoth()`/`GAME_STATE` whenever a *more visually important* event (trap explosion, self-inflicted burn) needs to own the discard slot instead. Two applied instances (2026-07-16):
- `_advanceTurn()`: natural per-turn draw — reset on `traps.length > 0 || burned.length > 0` (previously traps-only, so plain overdraw at turn start was masked).
- `_handlePlayCard()`: reset when `selfLostCards.length > 0` (DrawCard/DrawBoth overdraw, RandomizeHands) and no Decision effect is pending (Decision overlay wants the "played" reveal behind it, and doesn't depend on `lastPlayedCard` anyway — it has its own `DECISION_REQUEST`).

Any new effect that can cause a self-inflicted card loss mid-play should route through the same `onSelfLoss` callback into `selfLostCards`, which is now automatically covered by this reset.

### Related: Decision effects that burn/steal from the OPPONENT (Likvidace, Zákeřný špeh)

`DecisionBurnOpponent` (Likvidace) and `PeekAndStealHand` (Zákeřný špeh) resolve via `_resolveDecision`, which sends a `causedByMe: true` `CARD_LOST` for the lost card — the client's `causedByMe` handler sets `lastPlayedCard.value` to that lost card (BURNED/STOLEN ring). Unlike a *direct* BurnCard/StealCard effect (where `this.lastPlayedCard` on the server still equals the played card when the next `GAME_STATE` fires, so the display self-corrects), `_resolveDecision` used to unconditionally null `this.lastPlayedCard` after every decision type — so for these two, nothing ever corrected the display back to "Likvidace was played"; the slot got stuck showing the burned/stolen card indefinitely.

**Fix (2026-07-16):** `_resolveDecision` skips the null-reset for `DecisionBurnOpponent`/`PeekAndStealHand`, so the *same* played-card gets resent in the next `GAME_STATE`, correcting the display. This would normally duplicate the `gameLog` entry (the client used to blindly append on every non-null `lastPlayedCard`) — fixed by adding client-side dedup keyed on the card's unique instance `id` (`lastLoggedPlayedCardId` in `OnlineLobbyViewModel`): the display (`lastPlayedCard`/`lastPlayedAction`/`lastPlayedByMe`) always updates, but the log only appends once per unique id.

## Paced combo reveal for the opponent (`_sendStateBothPaced`)

A combo card doesn't end the turn, so a fast player can play several combo cards back-to-back almost instantly. If every play broadcast `GAME_STATE` immediately to both sides (the normal `_sendStateBoth()`), the opponent's client could receive the *second* card's state before it had rendered/registered the first — the play would flash by unnoticed.

**The player's own experience must stay instant** — only the *opponent's* copy needs pacing. `_sendStateBothPaced(actingSide)` (used at both combo-continuation call sites — the non-Decision branch of `_handlePlayCard` and the combo branch of `_resolveDecision`) sends `actingSide`'s state directly, but routes the opponent's copy through a per-side FIFO queue (`_queueRevealFor` → `_pumpRevealQueue`) that delivers one message at a time, at least `REVEAL_MIN_INTERVAL_MS` (1000ms) apart. Each individual combo play still gets its own delivery to the opponent (never dropped or coalesced into just the latest state) — they just arrive spaced out instead of all at once.

**Ordering gotcha:** the plain `_sendStateBoth()` (turn end, discard, decision request, game end — anything authoritative that must land *now*) always wins over a still-draining paced queue. Without a flush, a stale queued reveal (e.g. from combo card 2) could arrive to the opponent *after* an unpaced "turn ended" message that was sent immediately following combo card 3 — an out-of-order flicker. `_sendStateBoth()` therefore calls `_clearRevealQueue()` for both sides before sending, discarding any not-yet-delivered paced reveals in favor of the fresh authoritative state.

Fixed 2026-08-26 (replacing an earlier, cruder fix that delayed *processing* PLAY_CARD itself — which also slowed down the acting player's own combo, not just the opponent's view of it).

## GameSession.js — key methods

| Method | Description |
|--------|-------------|
| `_handlePlayCard(side, data)` | Handles card play |
| `_buildDecisionOptions(side, effect, playedCardId)` | Generates Decision options |
| `_resolveDecision(side, chosenId)` | Applies Decision pick |
| `_advanceTurn()` | Turn transition (increment turnNumber, check limit) |
| `_endGame(winner)` | Ends the game |

## 99-round limit (online)

```javascript
if (this.turnNumber > ROUND_LIMIT) {
    this._log('Round limit reached — resolved by castle height.');
    this._endGame(resolveByHp(this.state.A, this.state.B));
    return;
}
```

## Opponent hand-loss ghosts (`fromHand` in `CARD_LOST`)

When you burn or steal from the opponent's hand, one card back disappears from their strip; `NewBattlefield` marks it with a ghost effect showing the lost card's face. Offline this is driven by `GameViewModel.aiHandLossLog` — an ordered FIFO consumed one entry per removed slot. Online the queue was never filled, and the fallback (the singular `lastCard`/`lastCardAction`) never fired: `CARD_LOST` is sent *before* the `GAME_STATE` that shrinks `oppState.handSize`, so by the time `LaunchedEffect(aiHandSize)` runs, `GAME_STATE` has already overwritten `lastPlayedAction` back to `PLAYED` with the card the attacker played. Nothing was shown at all.

**Fix (2026-08-28):** `CARD_LOST` payloads carry `fromHand: true` when the card really came out of a hand — the direct `BurnCard`/`StealCard` path in `_playCardNow`, the same path fired by `discardEffects`, and `PeekAndStealHand` (Zákeřný špeh). `DecisionBurnOpponent` (Likvidace) deliberately does **not** set it: it burns from the opponent's *deck*, and an entry queued for it would never be consumed, shifting the cursor so every later loss showed the wrong card. The client (`OnlineLobbyViewModel.opponentHandLoss`) enqueues only `causedByMe` + `fromHand` events and passes the queue to `NewBattlefield(oppLossQueue = …)`, exactly as offline does. Ordering no longer matters — the queue survives until a slot is actually removed.

The field is additive: an old server simply omits it, the queue stays empty, and the client falls back to the previous behaviour, so `PROTOCOL_VERSION` was not bumped.

## Server hosting and capacity

**Hardware (2026-10-21):** Oracle Cloud VM `vnic-main`, IP `138.2.136.49`, port `8765` (`ws://…/lobby`, HTTP API on the same port). 2 vCPU, 954 MiB RAM (~510 MiB free with the game server running), **no swap**. Installed by `server/setup.sh` into `/opt/darkmage-server`, systemd unit `darkmage-lobby`. Single dependency: `ws` (`uuid` was replaced by `crypto.randomUUID()` on 2026-10-21).

**TLS (2027-01-01):** `https://darkmage-game.duckdns.org` (DuckDNS → the same IP), Caddy in front of port 8765, installed by `server/tls.sh`, Let's Encrypt certificate renewed by Caddy; ports 80 and 443 open in the Oracle security list. The app uses it since 0.12.9 (`https`/`wss`); release builds forbid cleartext (placeholder `cleartext` in `app/build.gradle.kts`), test builds allow it for a local server. Port 8765 stays open for older versions.

**Deploy / update (2026-12-25):** the same command installs and updates. It downloads only the `server` folder (about 3 MB instead of the whole project with its history):

```bash
rm -rf /tmp/darkmage && git clone --depth 1 --filter=blob:none --sparse https://github.com/Scratch741/Termiti.git /tmp/darkmage && git -C /tmp/darkmage sparse-checkout set server && sudo bash /tmp/darkmage/server/setup.sh && rm -rf /tmp/darkmage
```

- Push to `main` first; the command always takes the latest `main`.
- `setup.sh` copies the code to `/opt/darkmage-server` and restarts `darkmage-lobby`. `data/` (ratings, admin key) and `logs/` (replays) are kept.
- The restart ends all running matches.
- A new file in `server/game/` must also be added to the copy list in `setup.sh`.

**One lobby:** there is a single lobby with two queues (constructed and `super_random`). Players are paired into independent `GameSession` objects in memory; the number of simultaneous games is limited only by CPU and RAM.

### Server tests (`server/test/`)

`cd server && npm install && npm test` (about 10 s, Node's built-in runner). Tests work on a copy of the server in a temp folder, so real `data/` and `logs/` are never touched.

- `session.test.js` – one `GameSession` without network: the turn clock keeps running after any rejected action, deck validation, 150 random games with state checks.
- `server.test.js` – the whole server on a free port: reconnect grace period, duplicate abilities, admin login.
- `data.test.js` – `cards.json` and `card_data.json` match `cards.js`.

### Load test (`server/loadtest.js`)

Starts its **own** server instance from its folder on port `8766` (refuses `8765`) and connects N bots that play in pairs: mulligan without swap, end their turn after 2–4 s. Reports join time, server CPU, message-handling delay (event-loop lag) and memory. The instance writes `data/` and `logs/` next to itself, so run it from a clone, never from `/opt/darkmage-server`:

```bash
git clone --depth 1 --filter=blob:none --sparse https://github.com/Scratch741/Termiti.git /tmp/darkmage-load
git -C /tmp/darkmage-load sparse-checkout set server
cd /tmp/darkmage-load/server && npm install --omit=dev
node loadtest.js 1000 30 0     # bots, measured seconds, ramp-up seconds (0 = all at once)
```

### Results on the server (2026-10-21)

Production instance stopped during the test; the bots ran on the same VM and took part of the CPU, so join times are pessimistic. Bots end turns without playing cards, so real games cost slightly more per turn.

| Bots (games) | Join all at once | CPU while playing | Message delay p99 / max | Instance memory |
|---|---|---|---|---|
| 200 (100) | 5.5 s | 4 % of one core | 11 / 57 ms | 58 → 67 MB |
| 500 (250) | 15.5 s | 9 % | 13 / 58 ms | 60 → 89 MB |
| 1000 (500) | 27.5 s | 17 % | 15 / 222 ms | 60 → 99 MB |

No errors or disconnects at any size. Gameplay cost grows linearly and is cheap; by CPU the server could hold several thousand concurrent players. Caveats: the small cloud VM may throttle sustained CPU use (the test ran only 30 s), and with no swap an out-of-memory situation kills the process instead of slowing it down.

### Connection limits and anti-bot protection (`server.js`, 2026-10-21)

| Protection | Default | Env override | On violation |
|---|---|---|---|
| Max message size (`ws` `maxPayload`) | 16 kB | – | connection closed (1009) before the message is buffered; `ws` default was 100 MB |
| Players on the server (open connections) | 500 | `MAX_PLAYERS` | `ERROR` „Server je plný…" + close 1000 |
| Simultaneous connections per IP | 10 | `MAX_CONN_PER_IP` | `ERROR` + close 1000 |
| New connections per IP per minute | 30 | `MAX_NEW_CONN_PER_MIN` | `ERROR` + close 1000 |
| Connection without `JOIN` | 10 s | `JOIN_TIMEOUT_MS` | terminated |
| Messages per connection | 30 / s dropped, 90 / s | – | over 30 dropped, over 90 terminated |

Refusals close with code **1000** on purpose: the app then does not auto-reconnect and keeps the server's message on the error screen (any other code is replaced by the generic "connection lost" text). Per-IP limits are generous because mobile carriers put many customers behind one public IP (CGNAT). `loadtest.js` lifts the per-IP limits and sets `MAX_PLAYERS` above N for its own instance (all bots come from 127.0.0.1). Not covered: identity is the client-sent `deviceId` (can be spoofed; one person can farm rating with two connections) and volumetric DDoS (needs a proxy such as Cloudflare, i.e. a domain and `wss://`).

### Replays, admin pages and rating storage (2026-10-23)

- **Game logs** (`logs/*.jsonl`, `GameLogger`) are written live and contain both hands and both players' `deviceId`. `/replay` and `/replay-data` now serve a game only after it has a `game_end` event (in-progress → 404 „Hra ještě běží") and strip `deviceId` (`ReplayViewer.publicReplay`). Before, a player could open `/replay-data?id=<own gameId>` mid-game and read the opponent's hand, and `/replays` exposed every player's `deviceId` (the only identity – rating and reconnect takeover).
- **Admin tabs** (2027-01-02, `AdminPage.js`, data from `adminData` in `server.js`): `/admin` overview, `/admin/reports` (queue + case, `?id=`, `?show=done`), `/admin/players`, `/admin/bans`, `/admin/server` (maintenance, seasons). Forms post to `/admin/action`; `report=<id>` with a ban or rename also closes that report; `next` may only be one of the tabs.
- **Replay viewer** (`ReplayViewer.js`, `buildViewerHtml(id, events, { admin, decks, codes })`): deck codes and links to players only for the admin; `#t=<n>` opens the n-th frame. `game_start` also logs `background` and `playerA/B.avatar/castle/wall`. Pictures `server/web/castle_*`, `wall_player*` come from `tools/web_hrady.py` – run it after changing castle skins.
- **Player page** `/admin/player?code=<code>` (admin only): stats incl. past seasons, decks and matches from the 14-day logs, reports, ban history, friends. Linked from names in `/admin`. Only reported conversations are shown, never other messages.
- **Decks in game logs** (2027-01-01): `game_start.playerA/B.deck` = card counts, Constructed only. Admin list `/replays` copies them as a deck code for the game; the public `/replay` and `/replay-data` never include them.
- **Leaderboard** with accounts on lists only players with a code; old device entries stay hidden until moved to an account or deleted by the admin (`deleteold`, backup `data/ratings-stare-ucty-*.json`).
- **Admin-only:** `/replays`, `/crash-logs`, `/crash-log` and the recent-games section of `/`. Key = env `ADMIN_KEY`, else `data/admin_key.txt` (generated on first start, never logged; an empty key is ignored). Login = form on `/admin` (`POST /admin/login`, only through the https proxy), then a `Secure; HttpOnly; SameSite=Strict` cookie; `?key=` no longer works. Open `/admin` once; an HttpOnly cookie keeps it. The leaderboard on `/` stays public.
- **`ratings.json`** is saved via `.tmp` + fsync + rename, the previous version kept as `.bak`. A corrupt file is moved aside as `ratings.json.corrupt-<time>` and `.bak` is loaded – it is never overwritten with empty data (before, a corrupt file meant an empty leaderboard written over the old one on the next game end).
- `server/data/*` and `server/logs/` are git-ignored (admin key, ratings).

### `GET /status` (2026-10-31)

Live counters as JSON: `online`, `queueNormal`, `queueSuper`, `games`, `totalPlayers`, `serverTimeMs`. Reads only in-memory values (no sorting), so no rate limit, like `/time`. Used by the desk display, see [[systems/desk-display]].

### Gotcha: `broadcastCount()` was quadratic

`COUNT` (players online / in queue) used to be sent to **every** player on every join, leave and queue change. A mass reconnect (e.g. after a server restart) cost O(N²): measured on a PC, 1000 bots joining at once waited 33 s for `WELCOME` at 100 % CPU. Since 2026-10-21 `COUNT` goes out at most once per `COUNT_INTERVAL_MS` (1 s) with current numbers; joins now cost linearly (~27 ms per player on the VM, bots included). `WELCOME` still carries the counts immediately to the joining player.

## Reconnect, mulligan and unknown cards (2026-12-06)

- **Reconnect keeps the whole player record.** Both reconnect paths in `server.js` (Path1 via `disconnectedPlayers` after a grace-period disconnect, Path2 via a live/dead connection with the same `deviceId`) now copy the full record (`{ ...dp }` / `{ ...p }`). Before, they rebuilt it by hand and lost `cardBackSkin`, `castleSkin`, `wallSkin` (Path2 also `activeAbilities`), so the next match in the same connection used default skins and no passives.
- **Mulligan is not reset on reconnect.** `resendStateTo` used to set `mulliganDone[side] = false`: a player could disconnect and swap cards a second time, and because the side's mulligan timer was already cleared, a silent client stalled the game. Now `GAME_MULLIGAN` carries `done: true` for a finished mulligan; the client sets `mulliganSubmitted` from it and only shows "waiting for opponent". An unfinished mulligan is still guarded by the original timer.
- **Reveal queue is flushed before `GAME_OVER` and before a reconnect state.** `_endGame` and `resendStateTo` (phase `playing`) call `_flushRevealQueue` first, so a paced older `GAME_STATE` can no longer arrive after the final state and overwrite it.
- **Invalid deck is rejected at `QUEUE_JOIN`.** `validateDeckIds` (`cards.js`) returns a Czech reason; the server answers `ERROR` with `code: 'DECK_INVALID'` and does not queue the player. The client in `QUEUING` returns to the lobby with the reason. `buildDeckFromIds` keeps the random-deck fallback only as a safety net.
- **Unknown cards show as placeholders.** A client older than the server used to drop unknown card IDs (`continue` in `parseCardArray`), so the card was invisible though the server had it in hand. Now `unknownCard()` builds a placeholder from the server-sent `name`, `cost`, `costType`, `rarity`, `isCombo`, with the description `onlineUnknownCardDesc` ("update the app") and no effects; it can be played, the server resolves it. Used for hand, decision options, `lastPlayedCard` and `CARD_LOST`. The server therefore sends `isCombo` in `_serializeHand` and the card face (`cardFace()`) in every `CARD_LOST`. Unknown aura/curse kinds are still not shown.
- Small fixes: the Očista log reads `CARD_MAP.get(...)` (it is a `Map`), `DecisionChooseResource` caps at `MAX_RESOURCE`, copy/stolen card IDs get a counter suffix (`Date.now()` alone could repeat).

## Connection review (2026-12-25)

- **Resuming a running game.** `JOIN` looks for a running game by nickname and by `deviceId` (the nickname may have changed). If there is one, the server answers `WELCOME {inGame:true, ratings…}`, then `GAME_RESUME` (same fields as `MATCH_FOUND`), then `GAME_MULLIGAN` or `GAME_STATE` (`resumeGame`). With `inGame` the client always resets its game state first (keeping `matchInfo` and the log), so this also works after a manual retry and after an app restart. `inGame:false` after a lost game connection → lobby with "your last match has already ended". An old server sends no `inGame` → the old behaviour.
- **First state after a reconnect is shown in full** (`receivedAt == 0L` → no `_hold`, no waiting for animations). A held state (`handover`) is released even if `TURN_TIMER` replaced it with a copy; the old identity check left the player with an empty hand and no clock for the whole turn.
- **The game goes on while a player is away (2026-12-25, modelled on Hearthstone).** `playerAway(side)` marks the side as away and sends `OPPONENT_AWAY {missed, maxMissed}`; nothing is paused. The absent player's turns start at once (no `TURN_READY`). The clock is the same as for a connected player: 45 s, then the personal timebank (decided 2026-12-25: a short network problem deserves the reserve), so the first miss comes after up to 105 s. Once a turn has been missed (`missedTurns`), the timebank is empty and each following turn has `AWAY_TURN_SECONDS` = 15 s. The `AWAY_MAX_MISSED` = 4th missed turn sets their castle to 0 and ends the game with `GAME_OVER.reason = "AWAY"`, so the castle visibly collapses.
- **Coming back:** possible as long as the game runs (no fixed deadline; `disconnectedPlayers` is cleared in `onGameEnd`). Returning during a shortened turn extends it to the full length, once per turn (`_extendShortTurn`). Any real action resets `missedTurns`; merely reconnecting does not. The opponent gets `OPPONENT_RECONNECTED`.
- **What the opponent sees:** no blocking dialog, only an extinguished orb over the portrait and a plate with the number of missed turns (`AwayMark`, `AwayPlate`). Older clients ignore `OPPONENT_AWAY` and simply play on.
- **Client:** retries for 180 s (first after 0.5 s, then at most every 3 s), ping every 10 s. Lost connection in the lobby or queue → silent reconnect for 20 s and back into the queue. Leaving a running game without forfeiting (app closed, ViewModel cleared) closes with code **4001**, not 1000, so it is an outage and not a loss.
- `GAME_ERROR` with `code: GAME_GONE` → the client returns to the lobby instead of staying in a dead game.
- `GAME_MULLIGAN.start` carries both castles, walls and targets, because the battlefield is already visible under the mulligan (`startState`).

## Result after an outage (2026-12-27)

- **Problem:** a socket can be dead while the server still sees it as open, so `GAME_OVER` was lost and nothing was kept. Even a kept result first showed a dead battlefield (`GAME_STATE` → `GAME_PLAYING`, then waiting for animations).
- **Server:** `_endGame` collects the final messages of both sides (`finalMsgs`) and `pendingResults` keeps them by `deviceId` for `PENDING_RESULT_MS` (4 min, longer than the client's 180 s of retries). They are sent after `WELCOME {inGame:false}` as `GAME_RESUME`, last `GAME_STATE`, `GAME_OVER`, on every return until the client sends `RESULT_ACK {gameId}`. A player who left on purpose (code 1000) gets nothing.
- **Compatibility:** the client announces itself with `JOIN.resultAck = true`. Older clients get only an undelivered result and only once, as before. An older server sends no `gameId`, so nothing is acknowledged.
- **No farming:** rating is written once in `_endGame`; sending again only repeats messages. The app stores the last 20 rewarded `gameId`s in the profile together with the reward (`PlayerProfile.rewardedGames`), so XP, gold, stats and quests are granted once per game, also after an app restart. The ack goes out after the reward is saved.
- **Client:** game messages after `inGame:false` are marked `_late` (`lateMessage`): straight to the result screen, no battlefield, no waiting. `OPPONENT_LEFT` carries the same `gameId` in the result, because the server sends it right after `GAME_OVER`.
- Tests: `server.test.js` (repeat until ack, wrong ack, old client), `RewardOnceTest.kt`.

## Scheduled maintenance (2026-12-06)

- Admin plans it: `GET /admin/maintenance?in=<minutes>&msg=<text>` (or `&at=<ISO time>`, max 7 days ahead), `?cancel=1` cancels, no parameters = current state (JSON). Needs the admin cookie (log in on `/admin` first).
- Every connected player gets `{ type:"MAINTENANCE", at, closeAt, msg, serverTimeMs }` (also right after `WELCOME`; `at: 0` = cancelled). New clients show a countdown banner in the online lobby (`OnlineLobbyViewModel.maintenanceAt`, `LobbyPanel`); times are shifted to the local clock via `serverTimeMs`.
- `MAINTENANCE_CLOSE_MIN` (30) minutes before: the queue closes. Waiting players are removed with `ERROR code MAINTENANCE` (older clients show it as a warning in the lobby), new `QUEUE_JOIN` is refused, the lobby buttons are disabled and the banner turns red. Running games finish normally.
- The plan is stored in `server/data/maintenance.json` and survives a restart; a plan whose time has passed is deleted on startup (= the maintenance happened). `/status` shows `maintenanceAt` and `queueClosed`.
- Typical use: `in=45` → 15 min of warning with open queue, then 30 min for running games to finish, then deploy.

## Admin page: bans, player deletion, seasons (2026-12-06)

- `GET /admin` (admin key / cookie): maintenance (plan / cancel), current season + archive, ban list, player table (leaderboard players + connected players who never played; search `?q=`). Actions are POST forms to `/admin/action` (`action` = maint, maintcancel, ban, unban, delete, season), answered with a 303 redirect back to `/admin?ok=|err=`. Logic in `server.js` `adminAction()`, storage `game/AdminStore.js`, HTML `game/AdminPage.js`.
- **Ban** (`data/bans.json`): by deviceId and/or nickname (case-insensitive), reason, days (empty = permanent); expired bans drop out on read. Checked right before a new lobby join in `JOIN` and in `QUEUE_JOIN` → `ERROR code BANNED` with the reason and end time. Reconnect into a running game still passes (the game finishes), the queue is then refused. Banning an online player removes them from the queue and, if not in a game, sends the error at once.
- **Delete player**: `ratingSystem.deletePlayer` removes the entry (previous file stays in `ratings.json.bak`). If the device plays again, a fresh entry is created – combine with a ban to keep someone out.
- **New season**: confirm by typing „NEW SEASON“. Writes `data/seasons/season-N.json` (final leaderboards, public at `/season?n=N`, list at `/season`) and `season-N-ratings.json` (full backup), then `resetAllModes()` (names stay, all ratings back to 1000) and `data/season.json` → N+1. `WELCOME` carries `season` (client ignores it for now).
- `/` links to `/season` and, for the admin, to `/admin`.

## Related pages
- [[architecture]] — technical architecture, versioning
- [[cards/decisions]] — Decision mechanic
- [[systems/desk-display]] — CYD desk display reading `/status` and `/leaderboard`
- [[mechanics/win-conditions]] — win conditions online

## Changelog
- 2026-05-21: Page created
- 2026-05-29: Added `PROTOCOL_VERSION` handshake / `VERSION_MISMATCH`; `resourceOptions` in `DECISION_REQUEST`
- 2026-07-16: Documented `lastPlayedCard` masking gotcha + fix (self-inflicted overdraw burns weren't visible in the discard slot, only logged)
- 2026-07-16: Added WebSocket ping/pong heartbeat (`server.js`) — fixes ghost connections inflating/desyncing online count and blocking matchmaking
- 2026-08-26: Documented paced combo reveal (`_sendStateBothPaced`) — opponent-only delivery queue for rapid combo plays, with `_sendStateBoth()` flushing it to prevent out-of-order delivery
- 2026-08-28: Added `fromHand` to `CARD_LOST` + client-side `opponentHandLoss` queue — opponent hand-loss ghosts were invisible online
- 2026-10-21: Server hosting and capacity: hardware, one-lobby model, `loadtest.js`, load test results on the VM, `broadcastCount()` throttle
- 2026-10-21: Connection limits and anti-bot protection (maxPayload, MAX_PLAYERS, per-IP limits, JOIN timeout, flood disconnect)
- 2026-10-23: Replays only for finished games without deviceId, admin key for replay list and crash logs, atomic ratings.json with .bak
- 2026-10-31: `GET /status` endpoint for the desk display
- 2026-12-27: Result kept until acknowledged (`RESULT_ACK`), rewards once per `gameId`
- 2026-12-06: Reconnect keeps skins and abilities, no second mulligan after reconnect (`done` in `GAME_MULLIGAN`), reveal queue flushed before `GAME_OVER`, invalid deck rejected at `QUEUE_JOIN`, placeholder for unknown cards
- 2026-12-06: Opponent banner sent by the server (`bannerSkin` in JOIN, `opponentBannerSkin`, `oppState.bannerSkin`); a card that ends the turn is sent as its own state before the next turn starts, the client holds the turn change until animations finish
- 2026-12-22: Server tests; rejected action no longer stops the turn clock, reconnect deadline reset per match, abilities deduplicated
