# Termiti Wiki — Log

> Append-only log of all operations. Add entries as `## [YYYY-MM-DD] type | description`.
> Quick scan of recent entries: every entry starts with `## [`.

---

## [2026-05-21] init | Wiki created

Initial wiki structure created for Termiti game following the Karpathy LLM Wiki pattern.

**Pages created:**
- `CLAUDE.md` — LLM agent schema
- `index.md` — page catalog
- `overview.md` — CZ game overview
- `architecture.md` — technical architecture
- `cards/types.md` — card types
- `cards/effects.md` — CardEffect sealed class
- `cards/decisions.md` — Decision cards
- `mechanics/game-flow.md` — turn flow
- `mechanics/resources.md` — resource system
- `mechanics/mines.md` — mine system
- `mechanics/combo.md` — Combo system
- `mechanics/win-conditions.md` — win conditions
- `systems/ai.md` — AiEngine
- `systems/online.md` — online multiplayer

**Knowledge base built from:**
- Full development conversation (Lottie removal, Decision bugs, cards 113–117, rarity changes, starter deck, 99-round limit)
- Source files: CardEffect.kt, Gameviewmodel.kt, GameSession.js, cards.js, AiEngine.kt

## [2026-05-21] ingest | Card 117 — Průzkum dolů

New card `117 Průzkum dolů` added (1 MAGIC, Combo, EPIC) with `DecisionMine` effect.
Updated pages: `cards/decisions.md`, `mechanics/mines.md`, `systems/ai.md`, `cards/effects.md`.

## [2026-05-26] ingest | Cards 119–121, C39 + new effects

New cards added (4 ATTACK Combo EPIC `119 Válečný pokřik`, 2 MAGIC EPIC `120 Hromadná sleva`, 3 CHAOS RARE `121 Kletba cen`, C39 CHAOS EPIC `Velký zmatek`).

New effects introduced: `GiveRandomCard(costType)`, `ModifyHandCost(delta, targetOpponent)`, `RandomizeHands`.

Updated pages: `cards/effects.md`.

## [2026-05-26] ingest | Card 122 Stavební pokřik + win-condition fix

New card `122 Stavební pokřik` (4 STONES, Combo, EPIC): `bc(7)` + `grc('STONES')` — direct building mirror of `119 Válečný pokřik`.

Win condition fix in `GameState.kt`: `currentTurn > 99` (was `>= 99`); both-decks-empty path now always uses `resolveByHp()` even when turn limit fires; castle/death conditions evaluated before turn limit.

Top bar texture replaced: `bg_top_bar.png` (1920×160 px) replaces `bg_top_panel.png`.

Updated pages: `cards/effects.md`, `log.md`.

## [2026-05-28] ingest | Cards 124–128 (new + cost-6 magic)

New cards added:
- `124 Alchymistova volba` (2 MAGIC, Combo, RARE): `DecisionChooseResource` — pick 4 Magic / 4 Attack / 4 Stones.
- `125 Válečný zápal` (2 ATTACK, Combo, RARE): `ap(4)` + `grp(CHAOS,1,'Útok')`.
- `126 Magický proud` (3 MAGIC, Combo, EPIC): `grp(CHAOS,2,'Magie')`.
- `127 Pyroblast` (6 MAGIC, EPIC): `ac(10)` + `dr(MAGIC,2)` — direct castle hit + magic drain.
- `128 Archmág` (6 MAGIC, Combo, LEGENDARY): `dpc()` + `grp(MAGIC,1)` — this turn, each extra card played draws 1 and gains 1 Magic (dual engine).

New effect introduced: `DecisionChooseResource(options)` — decision overlay shows resource buttons instead of cards; resolved via `resolveResourceDecision` (offline) / `resolveOnlineResourceDecision` (online). Server: added to `DECISION_TYPES`, `_buildDecisionOptions`, `_resolveDecision`; `DECISION_REQUEST` carries `resourceOptions`.

127/128 use only existing effects (`AttackCastle`, `DrainResource`, `DrawPerCardPlayed`, `GainResourcePerCardPlayed`).

Updated pages: `cards/effects.md`, `cards/decisions.md`, `log.md`.

## [2026-05-29] ingest | v0.1.0 — localization, versioning, Temný mág, AI lethal lookahead

Large upstream pull (`30baa61..123c54a`, 44 files). Wiki synced to reflect:

- **Localization system landed** (was only "prepared"): UI strings + all 176 card texts + passive abilities localizable via `assets/lang/<code>.json`; complete `cs` + `en`; Czech fallback chain. New types `LanguagePack`, `CardText`, `AppStrings`, `LanguageManager`. → **new page `systems/localization.md`**.
- **Versioning introduced**: SemVer + `CHANGELOG.md` + git tag `v0.1.0`, `versionCode`/`versionName`, and `PROTOCOL_VERSION` client↔server handshake (`VERSION_MISMATCH` on mismatch). → `architecture.md`, `systems/online.md`.
- **App display name** renamed Termiti → **Darkmage**. → `overview.md`, `architecture.md`.
- **New card `L01` Temný mág** (13 CHAOS, LEGENDARY): `sr` MAGIC/ATTACK/STONES 3 each + `ac(18)` + `sca(5)` — iconic namesake legendary. Card total now **176**.
- **`DecisionChooseResource` reworked**: options now render as **placeholder cards** (`resourcePlaceholderCard()`) reusing the card-picker UI, not custom buttons; localized titles. → `cards/decisions.md`, `cards/effects.md`.
- **AI**: documented `isLethal` + combo-chain lethal lookahead (`comboSetupForLethal`, ported to simulator), smarter discard, DecisionChooseResource picks least-held resource. → `systems/ai.md`.
- **`syncCards` now regenerates `cards.json` at build** (no more manual sync) — corrected the stale "Node.js not in PATH" workaround. → `architecture.md`.
- **Card balance**: `125 Válečný zápal` chaos trigger now counts **every** card (`grp('CHAOS',1)`, no type filter); Temný mág cost 8→13.

Updated pages: `overview.md`, `architecture.md`, `systems/online.md`, `systems/ai.md`, `cards/decisions.md`, `cards/effects.md`, `index.md` + new `systems/localization.md`.

## [2026-05-21] maintenance | Translated wiki to English

## [2026-05-21] ingest | Localization infrastructure

Added language switching (Czech / English) preparation:
- `Language.kt` — enum with CZECH / ENGLISH + label + flag
- `LanguageManager.kt` — singleton, SharedPreferences persistence, `currentState: MutableState<Language>` for reactive Compose updates
- `AppStrings.kt` — `AppStrings` data class with all UI strings + `CzStrings` + `EnStrings` + `LocalStrings` CompositionLocal + `currentStrings` shortcut
- `CardPresentation.kt` — `CardPres.descriptionEn` field added; `localizedDescription(language)` helper
- `SettingsScreen.kt` — language toggle (CZ 🇨🇿 / EN 🇬🇧) + strings via `LocalStrings`
- `MainActivity.kt` — `LanguageManager.init()` + `CompositionLocalProvider(LocalStrings provides ...)`

Migration status: SettingsScreen strings migrated. All other screens still use hardcoded Czech strings — migrate by replacing literals with `LocalStrings.current.*`.

All pages rewritten in English for token efficiency. `overview.md` kept in Czech as a human-readable overview.
## [2026-07-12] ingest | AI discard fix: discards only with a full hand + non-empty deck (previously discarded even with an empty deck = pure card loss); Discard rules section added to systems/ai.md
## [2026-07-12] ingest | Mirror/Clone cost parity: online server charges Klon as source effectiveCost+1 in source costType (was: own cost 2 + modifier); ModifyHandCost costModifier preserved on morph cards (online client no longer hardcodes it, offline updateCloneCards keeps curse idempotently); Morph cards section added to cards/effects.md
## [2026-07-12] ingest | Online empty-deck fix: SKIP_TURN from a player who played/discarded this turn (combo) is treated as normal end-turn via actedThisTurn tracking; game no longer ends prematurely. Documented in mechanics/win-conditions.md
## [2026-07-12] ingest | Discard rule change: discarding a card no longer ends the turn, allowed 1x per turn (offline GameViewModel.playerDiscardUsed + online GameSession.discardUsedThisTurn, server-authoritative with myState.discardUsed for the client). Documented in mechanics/game-flow.md
## [2026-07-12] ingest | AI endgame last-chance fallback fix: force-played zero-effect conditional cards (e.g. Zasobnik with unmet condition) when losing with empty decks. realizedAttackOrBuild() now recurses into ConditionalEffect + checkCondition; absolute fallback now requires effectScore > 0. Documented in systems/ai.md
## [2026-07-16] ingest | Online: self-inflicted overdraw burns (natural turn-draw with full hand, DrawCard/DrawBoth cards like Studna vedomosti, RandomizeHands) were logged but not shown in the discard slot - GAME_STATE's stale lastPlayedCard (only reset in _handleEndTurn/_handleSkipTurn, not after _advanceTurn's non-combo path) overwrote the CARD_LOST-driven display. Fixed in _advanceTurn (burned.length gate, was traps-only) and _handlePlayCard (selfLostCards gate). Documented in systems/online.md
## [2026-07-16] ingest | Online: Likvidace (DecisionBurnOpponent) / Zakerny spion (PeekAndStealHand) left the discard slot permanently stuck showing the lost opponent card instead of reverting to 'played [card]', because _resolveDecision unconditionally nulled lastPlayedCard, preventing the natural self-correction that direct BurnCard/StealCard plays get for free. Fixed: skip the null for these two decision types + client-side gameLog dedup by card instance id (lastLoggedPlayedCardId) to avoid duplicate log entries from the resend. Documented in systems/online.md
## [2026-07-16] ingest | server.js had NO WebSocket heartbeat at all - a connection that dies without a clean TCP close (WiFi drop, OS-suspended app) stays readyState=OPEN on the server indefinitely, becoming a permanent ghost in players/queue/superQueue. Matches reported bug: two devices in lobby saw different online counts, and both searching super_random never matched each other. Added standard ws-library ping/pong heartbeat (30s interval, ws.terminate() on missed pong, reuses existing 'close' cleanup path). Documented in systems/online.md
## [2026-07-16] ingest | AI: Inspirace (DrawPerCardPlayed cardType="Magie") played with no effect - AI's totoKoloPenalty/totoBuff gated on comboCardsInHand (any isCombo card in hand), but the real trigger (GameViewModel._playCard) checks card.type against the effect's cardType filter, unrelated to isCombo. AI overvalued Inspirace when holding unrelated combo cards (played it alone, nothing to trigger it) and undervalued/misordered it against non-combo Magie cards (played those first, Inspirace last = wasted). Fixed: matchingTypeCount()/typeMatches() replace the combo-count check in DrawPerCardPlayed/GainResourcePerCardPlayed/GainCastlePerCardPlayed scoring + totoKoloPenalty + totoBuff; added waitForSetupPenalty to discourage playing a matching payoff card before its still-unplayed setup card. Documented in systems/ai.md
## [2026-07-17] ingest | Balance: Spion (071) reworked to "Steal 1 of each resource. +2 Chaos." (added ar('CHAOS',2) on top of the existing 4x steal-1). Text cleanup: removed the redundant "vc. chaosu"/"incl. Chaos" clause from Spion, Chaoticka krize (C09), Anarchie (C12), Chaoticky vymenik (C31) descriptions - "kazdeho zdroje"/"each resource" already implies Chaos, no functional change for those three. Updated cards.js, cards.json, CardPresentation.kt, cs.json, en.json, deckbuilder.html.
## [2026-07-17] ingest | Balance: Drak (051) and Upiri drak (078) chaos bonus reduced from +4 to +3 (ar('CHAOS',4) -> ar('CHAOS',3)). Demon (052) chaos +4 left unchanged (not requested). Updated cards.js, cards.json, CardPresentation.kt, cs.json, en.json, deckbuilder.html.
## [2026-07-19] ingest | Fixed offline auto-pass glitch: when the player's hand+deck are both empty, finishTurn() recursively calls itself every round (only AI acting) with just delay(700L) between rounds - felt like a glitch, AI appearing to rapid-fire several identical cards in a row with no breathing room. Added delay(600L) before the recursive finishTurn() call in this branch only (normal turn transitions unaffected). Documented in mechanics/game-flow.md.
## [2026-07-19] ingest | Found the real cause of the "AI plays the same card 3x in a row" + spurious lose-sound-then-win glitch: the auto-pass branch (player hand+deck both empty) set gameState.value with activePlayer=PLAYER before its own delay/recursive finishTurn() call. endPlayerTurn()/waitTurn() guard only on activePlayer==PLAYER, so the player could click during that window and start a SECOND concurrent finishTurn() coroutine racing the queued one - two AI turns played out over separate deep-copied state (interleaved plays looked like duplicated cards) and could independently reach scheduleGameEnd() with different results (stale lose sound fires synchronously, then the correct win result overwrites the pending reveal). Fixed: auto-pass branch now locks activePlayer=AI immediately, matching the pattern already used elsewhere in finishTurn (documented in mechanics/game-flow.md).
## [2026-07-20] ingest | New "Discard" mechanic: Card.discardEffects (List<CardEffect>, default empty) - alternative effect list fired ONLY when a card is discarded instead of played; card.effects never runs for that instance. Reuses existing CardEffect types (no new effect kinds); self-harm designs use negative amounts on self-targeting effects. Wired into all four game paths: offline human discardCard(), offline AI (AiAction.Discard branch in finishTurn), online server _handleDiscardCard() (GameSession.js, with CARD_LOST notifications + win check), and the deckbuilder.html simulator. AiEngine.bestDiscard() gained scoreDiscardEffect() (separate from scoreEffect, correctly signed for self-harm) so the AI avoids discarding cards that would hurt it and prefers discarding ones that would help it. UI: GameCardView.kt shows a skull badge (DiscardRed border) on cards with discardEffects. New log string logDiscardEffectTriggered (cs/en). Infrastructure only - no card uses the mechanic yet (example discussed: "Zamořené krysy", not created). Documented in new page mechanics/discard.md.
## [2026-07-26] ingest | Campaign localization: CampaignLocation/CampaignOpponent had zero i18n (raw hardcoded Czech .name/.title/.description read directly by all 3 campaign screens). Added title field to CardText, campaignLocations/campaignOpponents maps to LanguagePack, matching LanguageManager lookups, and displayName/displayTitle/displayDescription getters (mirroring Card.displayName). Screens switched to display* properties. Full en+cs content for 4 locations + 40 opponents added to lang/*.json. Also backfilled missing en/cs translations for cards "133"-"139" (see below - added same day, translations were skipped). Documented in systems/localization.md.
## [2026-07-26] ingest | 6 new discard-mechanic cards ("133"-"139", skipping none) + new CardEffect ConvertWallToCastle (converts caster's entire current wall HP into castle HP, first used by Legendary "139" Pohlcení hradeb). Two earlier drafts of the STONES self-harm card ("Zazděný poklad", "Vázaný duch") were rejected by design review as strictly-worse duplicates of existing cards "009"/"013" and redesigned around fresh effect combos (DrainResource(STONES) primary, siphon patterns) before final approval as "138" Podkopané valy. New effect wired offline (CardEffect.kt, GameLogic.kt applyEffects, CardRepository.kt JSON parsing, AiEngine.kt scoreEffect, GameViewModel.kt scoreCardForSituation + sound detection, GameCardView.kt icon, DeckBuilderScreen.kt/ArenaDraftScreen.kt category) and online (engine.js applyEffects, GameSession.js smart-pick scoring, cards.js cwtc() helper) - exhaustive-when compiler errors used to find every offline call site. New placeholder card "134" Krysa (TrapOnDraw(AttackWall(3)), isPlaceholder, maxCopies:0) shuffled in by "133" Zamořené krysy, realizing the hypothetical example mechanics/discard.md originally used to motivate the whole mechanic. Not updated: deckbuilder.html SIMULÁTOR tab's separate hand-authored shorthand effect DB (DECK BUILDER tab unaffected, reads real cards.json). Server-side changes not runtime-tested (no Node.js in this environment). Documented in cards/effects.md and mechanics/discard.md.
## [2026-08-26] ingest | "134" redesigned per explicit user spec, replacing the draw-triggered trap with a real playable curse card. Was: Krysa, 0 CHAOS, effects:[TrapOnDraw(AttackWall(3))] (fired automatically on draw, no player choice). Now: Zamořená Krysa, 3 CHAOS, effects:[] (no play effect - playing it purely costs chaos and, being non-combo, ends the turn via the existing default turn-end-after-play rule, no new CardEffect needed), discardEffects:[BuildCastle(-4), BuildWall(-4)]. Net: whoever draws it must choose between burning a turn + 3 chaos for nothing or taking 4 castle + 4 wall via discard. isPlaceholder/maxCopies:0 unchanged - still only enters play via "133"'s AddToOpponentDeck, still excluded from all reward/decision/deck-builder pools. Updated cards.json, CardPresentation.kt, cards.js, cs.json, en.json. Documented in mechanics/discard.md.
## [2026-07-24] ingest | Wired real card art for the 8 discard-mechanic cards "132"-"139" (Zoufaly zold, Zamorene krysy, Zamorena krysa, Osudova mince, Posledni vypad, Zapomenuta poznamka, Podkopani hradeb for "138" Podkopane valy, Pohlceni hradeb), replacing the art_placeholder_* stand-ins in CardPresentation.kt. User supplied the PNGs directly into app/src/main/res/drawable/ (untracked, no "art_" prefix, distinct from the pre-existing "050" Podkopani hradeb's art_podkopani_hradeb.png). No effect/balance changes.
## [2026-08-26] ingest | Balance: "133" Zamorene krysy - removed its own discardEffects ([bw(-5)]) entirely, now [] (no effect if 133 itself is discarded unplayed). Only "134" Zamorena Krysa (the seeded curse card) still punishes on discard (-4 castle, -4 wall) - correctly hits whoever actually holds and discards it (the opponent, since only their deck receives copies via AddToOpponentDeck). "136" Posledni vypad: AttackPlayer amount 7->10, rarity EPIC->RARE (maxCopies unchanged at 2, both rarities map to the same value). Updated cards.js, cards.json, CardPresentation.kt, cs.json, en.json.
## [2026-08-26] ingest | Online: added server-side PLAY_CARD throttle (PLAY_CARD_MIN_INTERVAL_MS=1000) so two combo cards played back-to-back by the same side are processed at least 1s apart - previously a fast double-tap during a combo chain could get processed almost instantly, sending GAME_STATE updates too fast for the opponent's client to render/notice. Implemented as a queueing wrapper (_handlePlayCard reserves the next free per-side slot >= now, >= end of previous reservation, then calls the renamed _playCardNow via setTimeout if needed) rather than outright rejection, so 3+ rapid taps queue up 1s apart instead of colliding. Guards against the game ending/turn changing mid-delay (same activeSide/phase==='playing' check pattern as the existing _turnTimer callbacks). Server-side only (server/game/GameSession.js) - offline has no equivalent issue (single device, no opponent client to outrun).
## [2026-08-26] ingest | Balance/text: "080" Velkovyroba's description said "Kazdy dul +2" ("every mine +2") but the actual effect ([am('MAGIC',2), am('ATTACK',2), am('STONES',2)]) never included Chaos - misleading. Reworded to match "044" Trifekta dolu's pattern ("Dul magie, utoku i kamene +2"), no effect change. Updated CardPresentation.kt, cs.json, en.json.
## [2026-08-26] ingest | Reworked the PLAY_CARD pacing fix from earlier today: the previous approach delayed *processing* of PLAY_CARD itself (server-side queue before _playCardNow ran), which meant the acting player's own combo also felt sluggish/blocked, not just the opponent's view - not what was wanted. Replaced with _sendStateBothPaced(): the acting player's GAME_STATE always sends immediately (their own play stays instant), only the opponent's copy is routed through a new per-side FIFO delivery queue (_queueRevealFor/_pumpRevealQueue) spaced >=1s apart (REVEAL_MIN_INTERVAL_MS), so each combo card still gets its own reveal to the opponent instead of being skipped/coalesced. Added _clearRevealQueue(), called from the plain _sendStateBoth() before every authoritative broadcast (turn end, discard, decision, game end), to prevent a stale queued reveal from arriving after a later "urgent" message and flickering the opponent's UI out of order. Removed the old _nextAllowedPlayAt/PLAY_CARD_MIN_INTERVAL_MS processing-delay mechanism entirely. Documented in systems/online.md.
## [2026-08-28] ingest | Online mulligan: "Čekám na soupeře…" now shows the opponent's remaining decision time. The countdown (`mulliganSecondsLeft`) was cancelled the moment we submitted, so after confirming there was no clock at all. It now keeps running past our own submit — both clients start it from the same server deadline (`timeoutMs/1000 - 2`), so the remaining seconds ARE the opponent's remaining seconds; the auto-confirm at 0 is harmless because `confirmMulligan()` early-returns once submitted. Cancelled instead on `OPPONENT_MULLIGAN_DONE` (then we're waiting on GAME_STATE, not on them) and on confirm/skip when the opponent had already finished. New localized key `mulliganWaitingOpponentTimer` ("Čekám na soupeře… (%d s)" / "Waiting for opponent… (%ds)"); `MulliganOverlay` gained `waitingSecondsLeft`, fed by `OnlineMulliganLayer` as `secondsLeft.takeIf { submitted && !oppDone }`. Offline passes null → unchanged.
## [2026-08-28] ingest | Card text: CardPresentation.kt (the built-in Czech fallback) had drifted from assets/lang/cs.json for 33 of 190 cards. The language pack is what actually renders (every call site uses Card.displayDescription → LanguageManager.cardDesc), so the fallback only surfaces when a pack omits a key — but it had genuinely wrong content: "104" Válečný trénink claimed "[Combo]" (cards.js isCombo=0), "131" Invaze said "Zaútočí za 6" (effect is ap(8)), "124" Alchymistova volba listed 3 of its 4 resource options. Verified the packs against the actual effects in cards.json for every divergence — the packs were right in all 33 cases — then rewrote the CardPresentation strings from cs.json (script-driven, exact match now 0 differences). No effect or balance change; cs.json/en.json untouched.
## [2026-08-28] ingest | Online: ghost effect for cards burned/stolen out of the OPPONENT's hand never rendered (offline it does, via GameViewModel.aiHandLossLog). NewBattlefield consumes an ordered oppLossQueue, one entry per rub removed from the opponent's strip; online passed nothing and the documented "fallback na lastCard" could not work, because CARD_LOST arrives BEFORE the GAME_STATE that shrinks oppState.handSize — by the time LaunchedEffect(aiHandSize) reruns, GAME_STATE has reset lastPlayedAction to PLAYED with the attacker's own card, so the branch bailed out via return@let. Fixed by giving online a real queue: server tags CARD_LOST with fromHand:true where the card genuinely left a hand (direct BurnCard/StealCard in _playCardNow, the same path from discardEffects, PeekAndStealHand), deliberately NOT for DecisionBurnOpponent which burns from the deck (a queued entry there is never consumed and would shift the cursor, showing the wrong card for every later loss). Client adds OnlineLobbyViewModel.opponentHandLoss, filled only on causedByMe + fromHand, reset in resetGameState, passed as oppLossQueue. Additive protocol field, no PROTOCOL_VERSION bump. Server changes not runtime-tested (no Node.js in this environment). Documented in systems/online.md.
## [2026-08-26] ingest | Wired in new user-supplied assets: (1) 10 new castle skins (castle_player_4..13) + brand-new wall skin system (wall_player2..6, PlayerProfile.wallSkin was previously nonexistent - a single hardcoded wall_player.png was used everywhere). Added wallSkinDrawable() resolver (GameBattlefield.kt, mirrors castleSkinDrawable), threaded playerWallResId/opponentWallResId through NewBattlefield/NewCastleStructure/WallBlock, wired into GameScreen.kt (offline) and OnlineGameScreen.kt/OnlineLobbyViewModel.kt/server.js (online JOIN + MATCH_FOUND propagation, KNOWN_WALL_SKINS whitelist, mirrors castleSkin's existing pattern). ProfileScreen.kt: extended CastleSkinPicker to all 13 skins + new WallSkinPicker section, both converted from weight(1f) Row to horizontalScroll (fixed 84dp cells) since 13 items no longer fit un-scrolled. New localized labels: castleOutlawCamp (castle_player_4's distinct skull/wood theme), castleVariant/wallVariant (%d template for the visually-similar numbered variants), wallClassic. (2) Campaign: 10 goblin_*.png character portraits wired as the "Goblinský tábor" location's 10 CampaignOpponent avatars (exact 1:1 name match confirmed against CampaignData.kt); AvatarView resolver whitelist extended in both CampaignLocationScreen.kt and CampaignResultScreen.kt (duplicated function, both updated). goblin_kral_profil (close-up) used for the boss avatar slot; goblin_kral (wide throne scene) has no existing UI slot, left unwired. castle_goblin.png in the user's campaign/goblin/ folder was byte-identical to castle_player_4.png - kept only the flat copy, deleted the duplicate. wall_goblin.png is unique (spiked wood palisade) - wired as the goblin location's opponent battle wall in GameScreen.kt (checks campaignOpponent?.id?.startsWith("gob_")). Files under res/drawable/campaign/goblin/ were flattened to res/drawable/ root (Android does not support subdirectories under res/<type>/ - the nested files would not have compiled at all).
## [2026-08-26] ingest | Fix: goblin campaign portraits were rendered as a small 60dp centered icon in the opponent roster card (CampaignLocationScreen.kt), same treatment as the old enemy_icon_1/2/3 placeholders - wrong, since these are full illustrations meant to fill the card's art window like real game cards do. Extracted avatarDrawableRes() from AvatarView's inline when-block, added FULL_ART_AVATARS set (the 10 goblin_* ids) and a new OpponentCardArt() composable that renders full-bleed (fillMaxWidth/height(artH), ContentScale.Crop) for full-art avatars, falling back to the old small centered AvatarView for icon-style avatars (enemy_icon_N, emoji). CampaignResultScreen.kt's AvatarView (40dp, victory/defeat summary row) was correct as-is and left untouched - that's a genuinely small-icon context, not a card art window.
## [2026-08-26] ingest | Fixed goblin campaign art assignment per user correction: goblin_kral (wide throne scene) is the roster CARD art for the boss, goblin_kral_profil (close-up) is the small in-battle icon (NewTopBar, top-right during a live match) - I had these backwards. Added CampaignOpponent.cardArt: String? = null (falls back to avatar when unset) to let the roster card and the battle icon differ per opponent. All 9 non-king goblins: avatar="player_icon_10" (generic, no individual battle icon exists for them) + cardArt="goblin_X" (their individual full illustration, unchanged from before). gob_king: avatar="goblin_kral_profil" (unchanged) + cardArt="goblin_kral" (new). CampaignLocationScreen.kt's OpponentCardArt call now reads opponent.cardArt ?: opponent.avatar; FULL_ART_AVATARS swapped goblin_kral_profil for goblin_kral; avatarDrawableRes gained goblin_kral + player_icon_10. CampaignResultScreen.kt's local resolver gained player_icon_10 (its small 40dp victory/defeat-screen icon still reads opponent.avatar, unaffected in scope but now needs to resolve the new default). ProfileScreen.kt's central avatarResId (used by AvatarDisplay, called from NewTopBar) gained goblin_kral_profil so the live-battle top-right icon actually renders it instead of falling through to emoji-text. Also: new user-supplied goblin_tabor.png (goblin camp scene) wired as the "loc_goblins" location art in both CampaignLocationScreen.kt and CampaignMapScreen.kt's locationArtRes() - previously borrowed R.drawable.art_goblin (the "046 Goblin" playing card's own art, left untouched since it's still used there).
## [2026-08-26] ingest | Campaign opponent roster rarity was hardcoded to EPIC for every non-boss opponent (LEGENDARY only for the boss) - all purple, no progression. Added opponentRarityRes(order, total, isBoss) in CampaignLocationScreen.kt: splits the non-boss opponents evenly into common/rare/epic thirds by position (e.g. 9 regular opponents -> 1-3 common, 4-6 rare, 7-9 epic), boss always legendary. Threaded a new `total` param through OpponentCard (location.opponents.size). Generic over opponent-count per location, not hardcoded to 10.
## [2026-08-26] ingest | Added battlefield background rotation: 3 new user-supplied backgrounds (castle_background_swamp/vulcan/winter) join the original castle_background in a random pool (randomBattleBackground() in GameBattlefield.kt), picked once per match and held in GameViewModel.battleBackgroundResId / OnlineLobbyViewModel.battleBackgroundResId (set at every "new match" entry point: restartGame, startArenaBattle, roguelike battle start, and MATCH_FOUND/reconnect-recovery online - never re-picked on recomposition). Campaign is exempt from the pool: startCampaignBattle forces castle_background_goblin for "gob_"-prefixed opponents (Goblinsky tabor), default castle_background otherwise (no themed art yet for the other 3 locations). Critical constraint: the 6 torch-flame positions (TorchFlame composable, hardcoded % coordinates) are fitted to castle_background.png's specific torch-sconce pixel positions only - NewBattlefield now takes a backgroundResId param and gates the entire flames/crop-math block on backgroundResId == R.drawable.castle_background, so every other background renders flame-free instead of showing torches floating in the wrong spot. Threaded through GameScreen.kt (offline/WiFi/arena/campaign/roguelike, shared) and OnlineGameScreen.kt.
## [2026-08-26] ingest | Campaign location-selection screens (CampaignMapScreen.kt - pick a location, CampaignLocationScreen.kt - pick an opponent within one) switched their background from menu_bg/bg_game to bg_plain.png per user request.
## [2026-08-26] ingest | ProfileScreen.kt: back button changed from FantasyButton to PlainButton (matching CampaignMapScreen.kt/CampaignLocationScreen.kt's back button style - textColor/fontSize/padding identical) per user request ("divne tlacitko zpet"). Background swapped from deckbuild_bg to bg_plain.png (matching the campaign screens' new background); bg_side_panels (side panel textures) and bg_separator (section dividers) left untouched per explicit instruction.
## [2026-08-26] ingest | Found the actual cause of ProfileScreen's "weird back button": LocalStrings.current.back already equals "<- ZPET" (arrow + all-caps baked into the localized string, cs.json/en.json), and my earlier fix had wrapped it as "<- ${back}" - producing a literal double-arrow all-caps "<- <- ZPET". Changed to a plain hardcoded "Zpet" (Title Case, no arrow), matching what the user asked for and consistent with CampaignMapScreen.kt/CampaignLocationScreen.kt's back button, which also hardcodes its Czech text directly rather than going through the shared (arrow+caps) `back` string.
## [2026-08-26] ingest | Fixed campaign location-selection screens looking almost black: CampaignMapScreen.kt/CampaignLocationScreen.kt both had a 0xBF (~75% opacity) near-black overlay tuned for the OLD background (menu_bg/bg_game). Since switching to bg_plain.png (an already-dark stone-frame texture, see prior entry), the same heavy overlay hid it almost entirely. Reduced both to 0x40 (~25%) - just enough tint for text legibility, background texture now actually visible.
## [2026-08-26] ingest | Fixed the location description text in CampaignLocationScreen.kt's left panel (the "card" showing e.g. "Goblinsky tabor" + its description): (1) it literally overlapped the curved location name - ArcCardName occupies y=110..142dp but the description Box started at y=140dp, a 2dp overlap. Moved to y=145dp (height 54->50dp, keeps the same 3-4dp gap before the "X/Y porazeno" status text at y=198dp). (2) Font bumped 8sp->9sp / lineHeight 11sp->12sp for readability, horizontal padding 12->14dp for a small safety margin against the card frame art. (3) Color was ClMuted (0xFF7A6E5F, a dark muted brown - barely visible against the dark art background); switched to ClText (0xFFEDE0C4, close to the 0xFFDDD0B0 real game cards use for description text in GameCardView.kt).
## [2026-08-26] ingest | Same fix applied to the individual opponent cards (right panel of CampaignLocationScreen.kt, e.g. "Goblin Pruzkumnik") - had the identical bug as the location panel fixed earlier: description Box started at y=140dp while ArcCardName ends at y=142dp (2dp overlap). Moved to y=145dp (height 54->50dp), font 7.5sp->8.5sp / lineHeight 9.5sp->10.5sp, horizontal padding 12->14dp. Color was already Color(0xFFDDD0B0) here (matches real game cards), left unchanged - the "too dark" complaint was specific to the location panel's ClMuted, not this one.
## [2026-08-26] ingest | Opponent card text (CampaignLocationScreen.kt right panel) pushed further down per user feedback to match the location panel's approved position: offset y=145dp->151dp, height 50dp->44dp (kept bottom edge stable so the reward-chips row below still clears the status row at y=198dp).
## [2026-08-26] ingest | Applied the same text fix to CampaignMapScreen.kt's LocationCard (the location-picker cards on the campaign map, e.g. "Goblinsky tabor") - same overlap bug as CampaignLocationScreen.kt: description Box started at y=153dp while ArcCardName ends at y=155dp (offset 120+height 35). Moved to y=158dp (height 40->36dp, keeps bottom edge clear of the progress/status block at y=196dp), font 8sp->9sp, lineHeight 11sp->12sp, padding 12->14dp. Color (CmDesc/CmMuted toggle by unlocked state) was already correct here, left unchanged. Also iterated several small dp nudges on CampaignLocationScreen.kt per user feedback: opponent-card description Box (145->151->154dp offset, height 50->44->41dp), status row "Porazen/Bojuj!" text (198->199->200dp), and the location screen's own back button shifted right (padding start 16dp->28dp).
## [2026-08-26] ingest | Traced the "status text not in the frame" complaint by actually measuring card_frame_attack.png pixels (Python/PIL) instead of guessing dp offsets: the frame's small dark footer tab (meant for the status/type label) sits at ~94-99% of the card's height, not ~90% where the status texts were positioned. Fixed CampaignLocationScreen.kt's location-panel "X/Y porazeno" (offset 200->207dp, height 12dp added, font 10sp->8sp) and opponent-card "Porazen/Bojuj!" (same 200->207dp/12dp, icon 11->9dp, font 9->8sp) - both use a 220dp-tall card, matching the measured fraction directly. Also realized the user's prior "vycisteno/citac" instruction was actually about CampaignMapScreen.kt's LocationCard status ("Vycisteno"/"$defeated / $total"), which uses a taller 240dp card and had NOT been touched (hence "beze zmeny") - moved its Column (progress bar + status row) from offset 196dp to 218dp so the status row (last element) lands inside the proportionally-scaled footer tab (~225-238dp for a 240dp card) instead of higher up in the description-panel area.
## [2026-08-28] fix | Reverted the pixel-measurement-based footer-tab fix per user report ("rozesral jsi v lokaci to porazeno - vrat to"): the ~94-99% card-height fraction derived from card_frame_attack.png pixel sampling was wrong in practice. CampaignLocationScreen.kt's opponent-card "Porazen/Bojuj!/Zamcen" status row reverted to its prior working values: offset 207dp->200dp (height 12dp modifier removed entirely), icon 9dp->11dp, spacer 3dp->4dp, font 8sp->9sp (location-panel "X/Y porazeno" text was already reverted to offset 200dp/font 10sp in the same pass). CampaignMapScreen.kt's LocationCard status Column - confirmed directionally correct (196->218dp was the right direction) but overshot per user feedback ("nesedi, chce to o trochu nahoru") - pulled back up to 208dp as a conservative middle-ground pending further pixel-level user feedback. Lesson: pixel-sampling a frame PNG to infer a text-safe zone does not reliably match how the art actually reads on-screen; iterative dp nudges from user visual feedback remain the trustworthy method for this UI.
## [2026-08-28] fix | CampaignMapScreen.kt LocationCard status Column nudged 208dp->210dp per user feedback ("o 2dp nize").
## [2026-08-28] ingest | Unified CampaignMapScreen.kt's LocationCard description text (the 4 location-picker cards) with CampaignLocationScreen.kt's opponent-card description styling per user request: fontSize 9sp->8.5sp, lineHeight 12sp->10.5sp, unlocked color CmDesc(0xFFCBBFA5)->Color(0xFFDDD0B0) (exact match to the opponent card's fixed color), offset 158dp->167dp (proportionally shifted down to match the opponent card's post-name gap on its taller 240dp card vs the opponent card's 220dp). Locked-location dimming (CmMuted) kept as a distinct branch - the opponent card has no locked/unlocked color split to mirror, and removing the lock cue wasn't requested. CmDesc color constant removed (now unused).
## [2026-08-28] fix | PlayerProfileManager.kt createProfile(): starting gold for a brand-new account raised 300->500 per user request.
## [2026-08-28] fix | Two online-multiplayer bugs fixed per user request: (1) opponent's castle/wall cosmetic skin was only ever sent once, in MATCH_FOUND - if the app was killed/restarted mid-game and matchInfo was lost, the GAME_STATE-reconstruction fallback in OnlineLobbyViewModel.kt (matchInfo.value == null branch) had no way to recover it and silently defaulted to "castle_player"/"wall_player" (wrong skin shown for the rest of the match). Fixed by making GameSession.js (server) actually track each side's castleSkin/wallSkin for the FULL lifetime of the match (constructor params castleSkinA/B, wallSkinA/B, stored as this.castleSkin/this.wallSkin), not just pass them through once at matchmaking time - _buildStateFor() now includes castleSkin/wallSkin on oppStatePayload in every GAME_STATE push, so the client's reconstruction fallback reads the real values from oppState instead of hardcoding defaults. (2) Battle background was picked independently by EACH client (GameBattlefield.kt's randomBattleBackground(), called separately in OnlineLobbyViewModel.kt's MATCH_FOUND handler and its GAME_STATE-reconstruction fallback) - two players in the same online match could see different backgrounds. Fixed by moving the random pick server-side: server.js gained BATTLE_BACKGROUNDS pool + pickBattleBackground() (mirrors GameBattlefield.kt's RANDOM_BATTLE_BACKGROUNDS, no castle_background_goblin since that's campaign-only), picked ONCE per match in the matchmaking block and sent as `background` in both MATCH_FOUND messages AND stored on GameSession (this.background, included in every GAME_STATE payload) for the same reconstruction-after-restart case as the skins. Client: added battleBackgroundDrawable(id: String): Int in GameBattlefield.kt (string->drawable resolver, mirrors castleSkinDrawable/wallSkinDrawable), OnlineLobbyViewModel.kt's MATCH_FOUND and GAME_STATE-reconstruction handlers now call battleBackgroundDrawable(json.optString("background",...)) instead of randomBattleBackground(). Offline/campaign/arena/roguelike are unaffected - they're single-player, so client-side randomBattleBackground() stays correct there; only online needed server authority.
## [2026-08-28] ingest | Wired 6 new user-supplied campaign castle/wall skins (castle_citadela/hory/drak.png, wall_citadela/hory/drak.png) as the AI's battlefield look for the 3 non-goblin campaign locations, matching by location name (Trpasličí hory->hory, Temná citadela->citadela, Dračí impérium->drak). Generalized the mechanism that previously only special-cased "Goblinský tábor": added CampaignOpponent.aiCastleSkin/aiWallSkin: String fields (default "castle_player"/"wall_player"), applied per-location via `.map { it.copy(aiCastleSkin=..., aiWallSkin=...) }` on each location's opponents list (loc_goblins keeps castle_player_4/wall_goblin, now expressed as data instead of a GameScreen.kt id-prefix check). GameScreen.kt's opponentCastleResId/opponentWallResId now read `campaignOpponent?.aiCastleSkin/aiWallSkin` through castleSkinDrawable()/wallSkinDrawable() generically (falls back to defaults outside campaign), replacing the old `id?.startsWith("gob_")` hardcoded hack. castleSkinDrawable/wallSkinDrawable in GameBattlefield.kt extended with the 3 new skin ids (+ wall_goblin, which existed as an asset but had never been added to wallSkinDrawable's whitelist since the goblin location was wired through the hardcoded check instead).
## [2026-08-28] ingest | GameViewModel.kt startCampaignBattle(): Trpasličí hory (dwf_ opponent id prefix) now forces castle_background_winter as the battle background, same mechanism as Goblinský tábor's castle_background_goblin (id-prefix when-check). Other 2 locations still fall through to the default castle_background.
## [2026-08-28] ingest | Wired 11 new user-supplied assets for Trpasličí hory (matched by filename, "hory_X" -> the dwarf opponent whose title/role matches X): trpaslici_hory.png = location art (locationArtRes() in both CampaignLocationScreen.kt and CampaignMapScreen.kt, was art_opevneni placeholder). 10 individual portraits mapped to all 10 dwf_ opponents same as the goblin location's pattern: avatar changed from emoji/hammer_icon placeholders to "player_icon_10" (generic battle icon, no location has per-opponent battle icons except the goblin boss) + cardArt set to the matching hory_* roster-card illustration - dwf_miner->hory_hornik, dwf_carpenter->hory_tesar, dwf_guardian->hory_strazce, dwf_smith->hory_kovar, dwf_ranger->hory_ranger, dwf_warrior->hory_bojovnik, dwf_mage->hory_mag, dwf_general->hory_general, dwf_colossus->hory_kolos, dwf_thane->hory_thane (boss - only one image supplied, so unlike goblin_kral/goblin_kral_profil there's no separate close-up battle-icon variant for this boss, same avatar="player_icon_10" as the rest). FULL_ART_AVATARS set + avatarDrawableRes() in CampaignLocationScreen.kt extended with all 10 hory_* ids (CampaignResultScreen.kt's separate resolver untouched - it renders opponent.avatar, not cardArt, and player_icon_10 was already mapped there).
## [2026-08-28] fix | Fixed a small gap between the castle/wall structures and the bottom edge of the battlefield (background visible peeking through underneath), reported by the user. NewBattlefield's two NewCastleStructure calls (GameBattlefield.kt) both had `padding(bottom = 4.dp)` in addition to `.align(Alignment.BottomStart/End)` - removed the bottom padding so both castles sit flush against the battlefield's bottom edge (start/end padding kept, only vertical gap removed).
## [2026-08-28] fix | User reported ~3 opponent card art images in campaign have the head cropped at the card edge. Visually inspected all 22 goblin_*/hory_* full-art portraits (496x496 source, ~1.05:1 display crop window in OpponentCardArt - minimal crop margin, ~2.5% off each edge with the default centered Alignment.Center). Found 3 where the headdress/head touches the very top pixel row of the source art itself, so even that small centered crop clips it: goblin_troll (ear tips), goblin_valecny_nacelnik (skull-horn headdress), goblin_kral (crown spikes - also the boss's roster card art). Added TOP_ALIGNED_AVATARS set + alignment param on OpponentCardArt's Image (CampaignLocationScreen.kt): these 3 now crop with Alignment.TopCenter (crop comes only from the bottom) instead of the default Alignment.Center, so their tops render uncut. All other 19 portraits had comfortable margin at 1.05:1 crop and were left on the default centered alignment.
## [2026-08-28] fix | GameViewModel.kt's AI-turn combo loop (shared by offline/campaign/arena/roguelike - the AI plays a combo chain of multiple cards back-to-back within one turn) had only 450ms between each combo card's reveal - too fast to read what the AI just played. Bumped to 1000ms per user request. Single location (line ~1740, the `if (aiCard.isCombo || aiNextComboBoost) { ... delay(...) }` branch) - non-combo AI turns are unaffected (already end after 1 card, gated by the ~500-1000ms pre-turn delay).
## [2026-08-28] fix | Follow-up per user feedback: the 1000ms combo-card delay applied even after the LAST card of a combo chain (a card flagged isCombo=true that just happened to be the final one played, before AI ran out of things to do) - wasted 1s waiting for a "next card" reveal that never came. Restructured GameViewModel.kt's AI-turn while loop to peek ahead: right after playing a combo card, calls aiChooseAction() once to see what happens next, stores it in a new `pendingAiChoice` var consumed by the next loop iteration (avoids a second/inconsistent aiChooseAction() call - the function has a random +-2 scoring fuzz per its own doc comment, so calling it twice could give a different answer than the peek predicted). Delay is now 1000ms only if the peek says another card is coming (AiAction.Play), else 500ms (chain is actually ending - Wait/Discard).
## [2026-08-28] fix | CampaignLocationScreen.kt's location panel (left side) status text simplified from "$defeated / $total poraženo" to "$defeated / $total" per user request - the word was redundant/cluttering next to the numeric counter.
## [2026-08-28] fix | User reported dwarf-location (Trpasličí hory) opponent castles appear to "float" above the battlefield's bottom edge at full castle HP. Root cause: CastleTowerBlock (GameBattlefield.kt) renders the castle Image at a fixed 110x165dp box with contentScale=Fit and the DEFAULT alignment=Center. castle_player.png's aspect ratio (176x249, ~0.71) is close to the box's (0.67), so letterboxing was negligible - but castle_hory.png is 221x210 (~1.05, much wider/flatter), so Fit-scaling it to fit the box width leaves a large empty gap split evenly above AND below the image (Center alignment) instead of the castle sitting flush at the bottom like castle_player. Fixed by adding `alignment = Alignment.BottomCenter` to the Image - any letterbox gap from an aspect-ratio mismatch now goes to the top only, so the castle silhouette (whatever its native proportions) always sits flush with its box's bottom edge, composing correctly with the existing "emerge from ground" offsetY animation. Also fixed an unrelated stray `=` syntax error the user had left in CampaignData.kt line 403 (dwf_thane's deckCardCounts, "021" to 2=) while editing aiMaxWall - build was broken until this was removed.
## [2026-08-28] fix | Diagnosed user report: AI (Trpasličí Thane boss) discarded "Mohutná zeď" (BuildWall +15, cost 5 stone) despite having plenty of stone and wall room. Root cause found in AiEngine.kt's scoreEffect() BuildWall branch: the "plná hodnota" (full value, not urgent, not near cap) case returned a FLAT score of 5 regardless of fx.amount - unlike the sibling BuildCastle branch, which scales with `fx.amount / 5`. A cost-5 card giving +15 wall netted score ~5(effect) - 5(cost) = 0, well within the "bestScore <= 0" threshold that triggers a discard when hand is full (7/7) - so a genuinely efficient, high-value wall card got systematically undervalued relative to its cost and became prime discard bait, purely a scoring oversight rather than a logic bug (the discard/afford/hand-full branching itself was working as designed). Fixed by scaling the full-value case the same way as BuildCastle: `5 + fx.amount / 5` - a +15 wall card now scores 8 (net +3 after its 5-stone cost) instead of 0.
## [2026-08-28] fix | Same root-cause category, different case: user reported AI (Goblin Král) discarded "Vojenský rozkaz" (AddResource ATTACK +6, cost 3 magic, a combo setup card) despite it being a strong effect - AI only had 1/3 magic available, hand was full (7/7, now 6/7 post-discard), forcing a discard via the "can't afford anything in hand" branch, which picks the globally worst card in the WHOLE hand via bestDiscard() (not just unaffordable ones). AiEngine.kt's scoreEffect() had `is CardEffect.AddResource -> 3` - a FLAT score ignoring fx.amount entirely (unlike its own sibling CardEffect.AddResourceDelayed, which already scales via `fx.amount * 2` - the immediate version was the odd one out). A "+6 attack for 3 magic" card scored the same flat 3 as a "+1 attack" card, undervaluing it in bestDiscard()'s comparison against the rest of the hand and making it a discard candidate despite being a good combo-setup piece. Fixed to `3 + fx.amount / 2` (amount=1 unchanged at 3, amount=6 -> 6) - doesn't change whether the AI could AFFORD to play it that turn (it genuinely couldn't, 1<3 magic), but now correctly values it higher when forced to pick which card in a full hand to sacrifice, so it protects strong cards like this and discards something actually weak instead.
## [2026-08-28] ingest | Per user request: castle_background_goblin and the new castle_background_citadela joined RANDOM_BATTLE_BACKGROUNDS (GameBattlefield.kt) - previously castle_background_goblin was excluded from the general pool (campaign-only). Mirrored the same addition into server.js's BATTLE_BACKGROUNDS (online match backgrounds are server-picked, must stay in sync with the client pool - see the earlier server-authoritative-background fix). Also wired castle_background_citadela as the forced battle background for Temná citadela (cit_ opponent id prefix) in GameViewModel.kt's startCampaignBattle(), same when-branch pattern as goblin/dwarves. Dračí impérium (loc_dragon) is now the only location still on the default background. Also fixed another stray-character syntax error the user had left in CampaignData.kt line 398 (dwf_thane aiMaxWall = 50*, trailing asterisk) - same pattern as the two prior stray-typo fixes this session, build was broken until removed.
## [2026-08-28] ingest | Per user request: offline non-campaign matches started with a custom deck or super-random mode now get a random opponent castle/wall skin instead of the always-default castle_player/wall_player - normal mode is unchanged (stays default). Added RANDOM_OPPONENT_CASTLE_SKINS/RANDOM_OPPONENT_WALL_SKINS pools in GameBattlefield.kt (the same castle_player..castle_player_13 / wall_player..wall_player6 set the player can pick from in Profil - campaign-only skins like castle_hory/wall_goblin excluded) + randomOpponentCastleResId()/randomOpponentWallResId() pickers. GameViewModel.kt gained opponentCastleResId/opponentWallResId state (same pattern as battleBackgroundResId), set in restartGame() conditionally on `randomDeck || superRandom`. GameScreen.kt's NewBattlefield call now falls back to these instead of hardcoded "castle_player"/"wall_player" strings when campaignOpponent is null (campaign still takes priority via CampaignOpponent.aiCastleSkin/aiWallSkin, unaffected). Arena/roguelike battles were left untouched (out of scope - user specifically asked about the offline custom-deck/super-random mode picker).
## [2026-08-28] fix | User follow-up: "Vlastní balíček" and Roguelike still showed the default opponent skin, only Super Random worked. Two separate bugs: (1) MainActivity.kt's PLAY_MENU handlers both call restartGame(randomDeck = false, ...) - onOwnDeck passes randomDeck=false (it means something else entirely, unrelated to "custom deck" as a UI concept) and onSuperRandom ALSO passes randomDeck=false (only superRandom=true) - so the `if (randomDeck || superRandom)` gate added in the prior commit could only ever be satisfied by Super Random, never by "Vlastní balíček". Removed the gate entirely - restartGame() is only reachable from these two non-campaign PLAY_MENU entries, so it now always randomizes. (2) Roguelike sets activeCampaignOpponent to a procedurally-generated CampaignOpponent (generateRogueEnemy(), GameViewModel.kt) - GameScreen.kt's campaignOpponent-first fallback logic (from the same prior commit) therefore ALWAYS took the campaign branch for roguelike, reading aiCastleSkin/aiWallSkin off that generated opponent - which generateRogueEnemy() never set, so it silently defaulted to the CampaignOpponent data class's own "castle_player"/"wall_player" defaults, bypassing viewModel.opponentCastleResId/WallResId entirely regardless of what those held. Fixed by giving generateRogueEnemy() its own random skin per battle: added randomOpponentCastleSkinId()/randomOpponentWallSkinId() (String-returning siblings of the existing Int-returning randomOpponentCastleResId()/WallResId(), GameBattlefield.kt, both now built from a shared RANDOM_OPPONENT_CASTLE_SKIN_IDS/WALL_SKIN_IDS string pool) and set them on the generated CampaignOpponent's aiCastleSkin/aiWallSkin fields - flows through the normal per-opponent-skin campaign path, no GameScreen.kt changes needed this time.
## [2026-08-28] fix | Per user request: .github/workflows/build.yml no longer requires signing secrets to build. Removed the "Decode keystore + create local.properties" step (previously hard-failed the whole workflow if RELEASE_KEYSTORE_BASE64/RELEASE_KEYSTORE_PASSWORD/RELEASE_KEY_ALIAS/RELEASE_KEY_PASSWORD secrets weren't set). app/build.gradle.kts already handles a missing local.properties gracefully - `keystorePath` is null, the signingConfigs block is skipped entirely, and `release.signingConfig` resolves to null, so assembleRelease just produces an unsigned APK instead of failing. The APK still needs signing (apksigner) before it can be installed on a device, but the CI build itself no longer depends on any GitHub Secrets being configured.
## [2026-08-28] fix | Follow-up: user hit "chyba při instalaci" trying to install the unsigned release APK from the previous fix - expected, Android's PackageManager flatly refuses to install an unsigned package. Switched .github/workflows/build.yml from `assembleRelease` to `assembleDebug` - the debug build type is auto-signed by Gradle's built-in debug keystore (generated on the fly, no secrets, no local.properties needed) so the resulting APK installs normally. Updated artifact/release paths from apk/release/ to apk/debug/ and the artifact name suffix from -release to -debug accordingly. Tradeoff: debug builds carry applicationIdSuffix=".debug" (installs as a separate package from any real release build, by design - see build.gradle.kts) and skip proguard/minification, but that's the right tradeoff for "build and actually install it from CI without touching signing".
## [2026-08-28] fix | User noticed DeckBuilderScreen.kt's compact deck-list row (DeckCardRow, 28dp tall - used by both the normal Deck Builder AND RogueScreens.kt's roguelike deck builder/overview, which reuses the same internal composable) drew its cost badge as a flat solid-color CircleShape + plain text, visually inconsistent with how real cards show cost: GameCardView.kt's CardViewTextured/CardPreview never draw a flat circle at all - the "circle" is baked into the card_frame_magic/attack/stones/chaos.png artwork itself, and the composable just overlays outlined text on top of it at a fixed 18dp/100x140dp position. Added CardCostBadge(card, size) in DeckBuilderScreen.kt that reproduces this: renders the actual frame drawable oversized (scaled so its baked-in badge circle lands exactly in a `size`-sized viewport) with a matching negative offset, clipped to a circle, then overlays the same 4-way-outline text technique - so the small badge in the deck list now shows the genuine ornate card-frame circle instead of a flat dot. Swapped into DeckCardRow only (CardPreview already did this correctly; CardActionPanel's rarity+cost line has no circle to begin with, out of scope).
## [2026-08-28] fix | User caught that the cropped badge was showing the whole card frame instead of just the circle. Root cause: CardCostBadge's outer Box has contentAlignment = Alignment.Center (needed so the cost text stays centered) - the oversized frame Image, with no explicit align, was defaulting to that SAME center alignment before my offset was applied, so the offset was shifting from an already-centered position instead of from the top-left corner my math assumed. Verified the crop math itself was correct by cropping card_frame_magic.png (800x1195px) at the equivalent pixel region with PIL directly - it does show exactly the ornate circle, confirming the bug was purely the missing anchor, not the offset/scale formula. Fixed by adding `.align(Alignment.TopStart)` to the Image's modifier (overrides the Box's contentAlignment for that one child only), so the offset now correctly starts from (0,0).
## [2026-08-28] fix | User reported the badge was STILL wrong after the align(TopStart) fix. Found the real, more fundamental bug: the oversized Image used `Modifier.size(100.dp*scale, 140.dp*scale)`, but plain `.size()` is only a PREFERRED size that Compose still clamps down to whatever max constraints the parent Box proposes (here, the tiny `size` dp box, e.g. 20dp) - so the "oversized" image never actually got measured at its intended ~111x155dp, it got squeezed down to fit the 20dp box before ContentScale.FillBounds even ran, meaning the WHOLE card frame got stretched into the tiny circle (exactly what the user saw), not just the badge corner. Replaced `.size()` with `.requiredSize()` - forces the exact size regardless of the parent's incoming constraints, letting the image genuinely overflow the small Box so `.clip(CircleShape)` on the ancestor can crop it down to just the badge. Also restructured the cost-text block into its own inner `Box(Modifier.matchParentSize(), contentAlignment = Alignment.Center)` so its centering no longer shares (and can't be confused with) the image's positioning.
## [2026-08-28] fix | User reported the requiredSize fix STILL didn't work (now looked like "an underlined number" - the badge image apparently wasn't rendering at all, leaving just the outlined text). Rather than keep guessing at Modifier/constraint interactions (size vs requiredSize vs align vs offset had already burned two iterations), switched CardCostBadge (DeckBuilderScreen.kt) to a fundamentally different, lower-level technique: Canvas + DrawScope.drawImage(image, srcOffset, srcSize, dstOffset, dstSize) - this is the standard Compose API for sprite-sheet-style bitmap cropping, taking explicit source and destination pixel rectangles directly, with no dependency on Box alignment/constraint propagation at all. Loads the frame drawable via ImageBitmap.imageResource(id), computes the source rect as a fraction of the bitmap's actual runtime pixel dimensions (1.5/100, 2/140, 18/100, 18/140 - same reference ratios as before, resolution-independent since computed from bitmap.width/height at runtime rather than hardcoded pixels) and draws it stretched into the full Canvas (which matchParentSize()s the already-circle-clipped outer Box). Added imports: ImageBitmap, imageResource, IntOffset, IntSize, kotlin.math.roundToInt.
## [2026-08-28] fix | ProfileSetupScreen.kt's "VSTOUPIT DO HRY" confirm button (first-launch name entry screen) replaced a hand-rolled gradient/border/shadow Box with the shared PlainButton composable (PlainButton.kt), matching the plain_button_longer full-width convention already used for primary actions elsewhere (GameOverlay.kt's "DALŠÍ BITVA"/"UKONČIT ARÉNU"/"PROHLÉDNOUT HRU" etc.) - modifier=fillMaxWidth(), paddingH=0.dp, paddingV=10.dp, buttonRes=plain_button_longer, enabled=canConfirm (PlainButton's built-in disabled-state alpha/non-clickable handling replaces the old manual `if (canConfirm) ... else ...` gradient/border/text-color branching). Removed now-unused Brush and clickable imports.
## [2026-08-28] fix | Main menu "Balíček" button (MenuScreen.kt, s.buildDeck) renamed to "TVORBA BALÍČKU" per user request - updated both assets/lang/cs.json's buildDeck key (the actual active-language source, takes priority per LanguageManager's fallback lookup) and LanguagePack.kt's built-in Kotlin fallback default (kept in sync, same pair-of-places rule as the earlier campaign-description discussion). en.json's "DECK" left untouched (not requested). Text is noticeably longer than the old "BALÍČEK" (and other menu labels) - MenuButton's font size auto-scales with button width but has no maxLines/overflow guard, so this may render tight; flagged to user, no visual confirmation possible without running the app.
## [2026-08-28] ingest | Per user request, uppercased all button text reachable from the main menu's "Hrát" flow (PlayMenuScreen.kt): assets/lang/cs.json + en.json + LanguagePack.kt fallbacks for ownDeck/superRandom/campaign (only used by this screen's MenuButtons, confirmed no other call sites - safe to change the shared string directly rather than wrapping with .uppercase() in code), plus the hardcoded "Roguelike" literal -> "ROGUELIKE". s.shop/s.settings/s.back were already uppercase, untouched.
## [2026-08-28] ingest | Same treatment for the Multiplayer flow (OnlineMpScreen.kt) per user follow-up - all hardcoded button texts uppercased (none of these route through LocalStrings, all literal Kotlin strings unique to this file): the 4 main lobby MenuButtons (Rychlý zápas/Super Náhodný/Žebříček/Odpojit), NameInputPanel's 2 OnBtn buttons (Připojit se/Zpět), ConnectingPanel's cancel OnBtn (Zrušit), QueuingPanel's IconMenuButton (Zpět), ErrorPanel's 2 OnBtn buttons (Zkusit znovu/Zpět). MatchFoundPanel has no buttons (auto-advances), left alone. Status/label texts that aren't buttons (queuing mode label, stat block titles) were left as-is - scope was buttons specifically, per the user's wording both times.
## [2026-08-31] fix | GameOverlay.kt's shared MulliganOverlay (used by offline/WiFi/online) hid its "Hrát bez výměny"/"Vyměnit" button Row entirely behind `if (!submitted)` - once the player confirmed their mulligan, the buttons (and the spacedBy(14.dp) gap above them) vanished from the Column, shrinking the panel and shifting the card row, reported by the user specifically in the online flow. Removed the conditional wrapper - the Row now always renders, with both PlainButtons switched to `enabled = false` (locked = submitted || busy) once submitted, matching PlainButton's existing disabled-state dimming (0.35 alpha, non-clickable) instead of disappearing. Panel size and card position now stay stable across the submit transition.
## [2026-08-31] fix | DecisionOverlay.kt's "peeking" mode (game preview reached from a Decision card's overlay) had a hand-rolled floating "Zpět na rozhodnutí" button - custom rounded Box with background/border/clickable, matching the "vibe coded" look the user wanted replaced elsewhere in the app this session. Swapped for the shared PlainButton (plain_button.png texture) per user request, arrow folded into the text ("↩ ${s.decisionBackToDecision}") since PlainButton takes one text string; the countdown timer (color shifts red at <=10s) stays as a separate Text next to the button rather than inside it - PlainButton has no secondary-color-slot for a timer.
## [2026-08-31] fix | Online end-turn button always said "Ukončit tah" even mid-combo-chain, unlike offline which switches to "Ukončit combo" (GameViewModel.kt's isPlayerComboTurn). Root cause: OnlineGameScreen.kt hardcoded `isComboTurn = false` at all 3 call sites (NewTopBar, HandPanel, the bottomSlot end-turn NewPanelButton) - online never tracked this at all. Server logic (GameSession.js _handlePlayCard) only skips `_advanceTurn()` (leaving `isMyTurn` true after MY OWN play) for combo cards or NextCardIsCombo boost - a non-combo card always ends the turn immediately server-side. So `gs.isMyTurn && lastCardByMe` (both already available in OnlineGameScreen.kt's OnlineGameplay scope) is a complete, correct proxy for "I'm mid-combo-chain" - it's true if and only if the turn stayed active specifically because of MY last play, which per server logic can only happen for combo continuations (covers the NextCardIsCombo edge case too, since the payload's own `isCombo` flag on lastPlayedCard doesn't account for that boost but isMyTurn staying true does). Computed once as `isComboTurn` near the top of OnlineGameplay and threaded through all 3 sites - also fixes the "COMBO" badge in NewTopBar and HandPanel's combo-turn card interactivity, which had the same bug.
## [2026-08-31] fix | User report: playing "Průzkumník" (D01, DrawCard effect) online sometimes draws a trap (Bomba/C37→C38) - the bomb explosion shows correctly, but "Průzkumník" itself never appears in the discard slot reveal or the game log. Traced to GameSession.js's PLAY_CARD handler: after applying a card's effects, it nulled `this.lastPlayedCard`/`lastPlayedAction` whenever the play caused ANY self-loss (`selfLostCards.length > 0`, which includes trap draws from the card's own DrawCard effect) or overdraw - originally meant to stop a same-tick GAME_STATE from clobbering the CARD_LOST-driven "you lost card X" reveal before the player could read it. That protection is now redundant and actively harmful: OnlineLobbyViewModel.kt already has its own client-side sequencing (playedDisplayJob waits for the active cardLostRevealJob to finish via reveal.join() before applying the GAME_STATE's lastPlayedCard) added in a later change, so the server nulling it out just means the played card's own reveal/log entry never happens at all - server-authoritative history genuinely lost the fact that "Průzkumník" was played. Removed the nulling block for this PLAY_CARD-effects case (left the analogous nulling in the start-of-turn draw path and the decision/end-turn dedup paths alone - those solve different, still-valid problems: a genuinely stale previous-turn lastPlayedCard, and duplicate-log-entry prevention, respectively - only the one that discarded the CURRENTLY-being-played card's own record was wrong).
## [2026-08-31] fix | Online mulligan: animations "sometimes" didn't play and the panel still jumped, despite the earlier button-visibility fix. Two independent causes. (1) OnlineGameScreen.kt rendered OnlineMulliganLayer only inside the `OnlinePhase.GAME_MULLIGAN` branch of the phase `when` - the instant both players confirmed, the server's GAME_STATE flipped phase to GAME_PLAYING and the overlay was torn down mid-animation. With DRAW_STAGGER_MS = 500 the deal animation for 5 cards takes ~2.5s, so whoever confirmed SECOND essentially never saw it (and never got the cards-fly-to-hand handoff at all) while whoever confirmed FIRST had idle time waiting for the opponent and did - exactly the reported "sometimes yes, sometimes no". Fixed by merging the GAME_MULLIGAN/GAME_PLAYING branches and gating the overlay on a local `mulliganVisible` latch that only clears when the overlay itself reports finished, so it survives the phase flip and plays out over the now-visible board (the smooth mulligan→hand transition the user asked for), with a 6s stuck-state fallback sized above the ~3.9s worst-case full-hand animation. MulliganOverlay (GameOverlay.kt) gained a `startHandoff: Boolean? = null` param: null keeps the old self-driven offline behavior (handoff right after swap/skip), non-null means externally driven - it stays up after the player's own confirm (waiting for the opponent) and only starts the handoff when the signal flips true, setting finishAfterDeal so any in-flight dealing COMPLETES first rather than being cut. (2) Two more layout-shifting elements besides the buttons: the countdown timer was removed from the title Row on submit (panel narrows) and the "who goes first" badge only appears once both confirmed (panel grows a row) - since the panel is centre-aligned, both shift the cards. Timer now renders with Color.Transparent instead of being removed (width preserved) and the badge lives in a fixed 14dp slot.
## [2026-08-31] fix | Online: burning/stealing a card showed the causing card TWICE - e.g. Telekineze → stolen card → Telekineze again. Cause: the server sends CARD_LOST before the GAME_STATE carrying lastPlayedCard, so OnlineLobbyViewModel.kt compensated by deferring the played-card display until the CARD_LOST reveal chain finished (playedDisplayJob + reveal.join()) - which put the played card AFTER the loss, and since an earlier GAME_STATE had already shown it, the player saw it on both sides of the loss. Inverted the fix to match the intended reading order (play the card → see what it destroyed): the played card now applies immediately, and the FIRST loss in a reveal chain gets a PLAYED_BEFORE_LOSS_MS (1s) lead-in so it lands after it, ending on the loss. Chained losses (Spálená knihovna's 2 burns) keep the existing CARD_LOST_HOLD_MS spacing and skip the lead-in; bombs keep their own 800ms ramp (taken as max, not summed, so a trap draw doesn't stall 1.8s). Removed the now-unused playedDisplayJob field.
## [2026-08-31] fix | Online mulligan dealt its cards behind the VS intro: OnlineMulliganLayer composed as soon as phase hit GAME_MULLIGAN, while OnlineVersusIntro (drawn on top, 4150ms) covered it - so the ~2.5s deal animation played out unseen and the player found a finished hand when the intro cleared. Hoisted the `showVsIntro` state above the phase `when` block (it was declared below it, after the mulligan render site, so it couldn't be referenced there) and gated the overlay on `mulliganVisible && !showVsIntro`, so dealing starts only once the intro is done. Timing checked: the server's 30s mulligan window (client counts 28s) minus 4.15s intro and ~2.5s deal still leaves ~21s to choose.
## [2026-08-31] fix | The fixed 14dp "who goes first" badge slot added earlier left a visible gap under the MULLIGAN title: as its own Column child it picked up the Column's Arrangement.spacedBy(14.dp) on both sides, so an empty badge cost 14+14+14 = 42dp where the layout previously had just 14dp. Merged the badge and the subtitle into a single one-line Box slot (a three-way when: badge → waiting text → instruction), so there is exactly one child and one 14dp gap in every state - the hole is gone AND the badge still can't shift the cards, since it now replaces the subtitle rather than stacking above it. Dropping the "Čekám na soupeře…" line in the badge state is also more correct: the badge only appears once the opponent HAS confirmed. Affects offline and online alike (shared MulliganOverlay).
## [2026-08-31] fix | Online: a burn/steal card that also ENDED the turn never showed itself in the discard slot (nor the log). Two contributing causes, both fixed. (a) Server: `_advanceTurn()` nulls lastPlayedCard whenever the player STARTING their turn draws a trap or overdraws - a documented mitigation (see _flushRevealQueue's comment) that also wipes the card the previous player just ended their turn with, intermittently, depending on the opponent's draw. Added an `_advanceTurn(keepLastPlayed)` flag, passed true from the two play-driven call sites (auto-advance after a non-combo card, and after resolving a Decision), so only a genuinely STALE card from an earlier turn still gets nulled; _handleEndTurn/_handleSkipTurn keep the old behaviour since they already null it themselves. (b) Client: the discard slot only shows the player's OWN card once its hand→discard flight lands (FlightOverlay, 300ms), so the 1s lead-in before the loss reveal left it visible for well under a second. The first loss in a chain now adds PLAYED_FLIGHT_MS when the loss was caused by my own play (causedByMe || ownCard), giving a full second of readable time.
## [2026-08-31] fix | Online: the burned/stolen thumbnail ghost over the opponent's hand strip sometimes never appeared, or surfaced several turns later on an unrelated action. GameBattlefield.kt drove the ghost off the strip SHRINKING (aiSlotIds.size > aiHandSize) and only then pulled the matching entry off oppLossQueue. But when a burn also ends the turn, the single GAME_STATE that follows contains both the burn (-1 card) and the opponent's turn-start draw (+1), so the hand size is unchanged, no shrink is observed, no ghost plays - and since the cursor never advanced, the queued entry sat there until some later shrink, which is where the "appears a few turns later" came from. (The same swallowing happened whenever the removed slot had no recorded rect.) Ghosts are now driven by the QUEUE itself: a new LaunchedEffect(oppLossQueue.size) drains pending entries as they arrive, spawning each from a random known card-back rect (the backs are anonymous, so the origin slot doesn't matter) with a 220ms stagger for multi-card losses. The shrink branch now only keeps the legacy lastCardAction fallback for older servers that don't send `fromHand`, gated on the queue being empty so it can't double-spawn.
## [2026-08-28] ingest | Balance: šest chaosových karet zlevněno – C35 Chaotická přeměna 4→2, C12 Anarchie 9→8, C05 Chaotický výbuch 7→6, "108" Likvidace 4→3, "121" Kletba cen 3→2, "135" Osudová mince 2→1. Navíc rarita C06 Bouře chaosu LEGENDARY→EPIC (maxCopies 1→2): její poměr 20 poškození / 6 chaosu = 3,33 na jednotku ji řadí na úroveň RARE karet (098 Hod cihlou 3,67; 136 Poslední výpad 3,33) a i pod ni (047 Ogr 3,00 je COMMON) – legendární status nesla jen kvůli velikosti jednorázového čísla. Zároveň tím mizí přesah s C05, který po zlevnění na 6 stál stejně, ale směl ve 2 kopiích: teď jsou obě EPIC za 6 a liší se profilem (C05 jistých 14 do hradu skrz hradby, C06 20 syrových, které nejdřív sežerou hradby). V cards.js stačí rarita (maxCopies se odvodí z MAX_COPIES), v cards.json bylo nutné ručně i materializované maxCopies. Bez změny efektů ani textů (popisy cenu neuvádějí). Cena žije ve třech souborech: server/game/cards.js (zdroj pravdy), app/src/main/assets/cards.json (ručně – node není v PATH, takže gradle task syncCards se tiše přeskočí) a server/game/card_data.json (cache pro ReplayViewer.js; "135" v ní chybí, stejně jako celá řada "133"–"139" – card_data.json má 183 z 190 karet). deckbuilder.html vlastní ceny nedrží (jeho zkrácená FX databáze má jen costType a efekty, ceny čte z cards.json). POZOR: cena je sdílená klient↔server data, takže podle wiki/architecture.md by vydání této změny mělo bumpnout PROTOCOL_VERSION (obě strany 1) – neuděláno, je to rozhodnutí o vyřazení starých klientů. Bez bumpu starý klient ukazuje a validuje staré ceny proti novému serveru (server je autoritativní, takže jde o nesoulad zobrazení/aktivace tlačítka, ne o korupci stavu).
## [2026-08-28] ingest | Copy-limit reconciliation is now self-triggering. Lowering a card's copy limit (rarity change, or an edit to the Rarity.maxCopies table) can leave a player holding more copies than allowed, in the collection and in saved decks. The old GameViewModel.migrateRarityLimits() handled this once, gated on a hardcoded prefs flag ("rarity_migration_v2") whose comment said to bump it manually on every future limit change - easy to forget, and the player keeps an illegal deck. Replaced with reconcileCardLimits(): a FNV-1a 64bit fingerprint over the whole catalog (id -> rarity.maxCopies, sorted by id) is stored in prefs and compared on every ViewModel init; any limit change flips it and the reconciliation runs by itself. No stored fingerprint = fresh install or first launch of this build -> write the baseline and report nothing. Note the fingerprint keys on the LIMIT, not the rarity, so a RARE<->EPIC move is a no-op (both allow 2) - correct, there is nothing to trim. applyCardLimits() does collection first (excess -> dust at rarity.dustValue), decks second, clamped to CardCollectionManager.usableCopies() so decks reflect the collection AFTER it was reconciled, per the request. Basic cards are clamped without dust (dismantleCard refuses them and they are free at full maxCopies, so nothing is lost) and stay out of the report. Two footguns guarded: an empty catalog returns early (cardMap would be empty and every deck entry would look like a deleted card -> all three decks wiped), and a null profile falls back to rarity.maxCopies for decks (usableCopies returns 0 without a profile, same wipe). Both are safety nets, not the normal path: MainActivity inits CardRepository and PlayerProfileManager in onCreate, while the ViewModel is lazy (by viewModels()) and first touched inside setContent.
## [2026-08-28] ingest | UI for the above: the report no longer shows as a Material AlertDialog in MainActivity (removed) but as CardLimitChangeOverlay in the deck builder, styled after MulliganOverlay - same mulligan_background, gold border and rhythm, because it is the same kind of moment (look at cards, acknowledge what happened to them). Shows each affected card via CardView with a red -N badge and its new limit, plus dust gained and cards removed from decks. New data model CardLimitChange / CardLimitReport carries per-card detail instead of the old totals-only RarityMigrationResult. The pending report is persisted in prefs ("card_limits_report", format id:collection:decks:dust|...) and only cleared when the player dismisses it, so it survives a restart - without that, a player who never opened the deck builder that session would silently lose the copies and never be told, since the fingerprint would already match on the next launch. A second limit change before the report is seen merges into the pending one rather than replacing it. New localized keys limitChangeTitle/Subtitle/NewLimit/Dust/Decks/Confirm (cs+en); the old hardcoded Czech "Limity kopii karet byly snizeny na 3/2/2/1" text is gone. Still missing: wiki page systems/deck-builder.md (listed as TODO in index.md) would be the natural home for the collection/dust economy this touches.
## [2026-08-28] ingest | Overdraw ("prelizuti") was logged but never SHOWN. Two separate bugs, one per mode. OFFLINE: when the AI plays a DrawBoth card (Studna vedomosti) and the player's hand is full, GameLogic reports the burn through onOpponentCardLost, which on the AI turn is recordOpponentLoss() - that only appends to cardHistory/gameLog/lostToOpponent and never touches lastCard/lastCardAction, so the centre slot (which already renders a flame for CardAction.BURNED) stayed on whatever was there. The mirrored player-turn call site does call recordCard() for opponent losses, so the asymmetry only bit the AI direction. ONLINE: the victim's CARD_LOST does set lastPlayedCard, but the GAME_STATE that follows overwrites it with the attacker's played card - the documented `this.lastPlayedCard = null` fix pattern existed but was gated on selfLostCards only, and an opponent-side DrawBoth overdraw lands in lostCards instead.
## [2026-08-28] ingest | Overdraw fix. New optional applyEffects hook onOverdrawBurn(card, isSelf) in GameLogic.kt, kept separate from onSelfCardLost/onOpponentCardLost (those stay bookkeeping) because it is purely visual: only a full-hand burn earns the centre slot, targeted burns (Spalena knihovna, Likvidace) must leave it to the played card. On the AI turn the burns are collected and replayed AFTER recordCard(aiCard, PLAYED) with a 650ms delay, so the player first sees what the opponent played and then the card that burned - showing it immediately would have hidden the cause. Server mirrors this: engine.js now passes a third `overdraw` argument to both loss callbacks (traps deliberately pass false - they are not overdraw), GameSession tags CARD_LOST with fromOverdraw and extends the lastPlayedCard reset to `selfLostCards.length > 0 || hadOverdraw`. Also fixed in passing: DrawCard/DrawBoth in GameLogic.kt drew with the hardcoded default 7 instead of the real max hand, so a player with the extra_hand_card passive (8) burned a card one too early; applyEffects gained opponentMaxHandSize and the recursive calls (ConditionalEffect, Mirror, Clone) now forward every hook - previously a Mirror/Clone of Studna vedomosti silently reported nothing. Server changes not runtime-tested (no Node.js in this environment).
## [2026-08-28] ingest | Regression caught while doing the above: the `fromHand: true` flag added earlier the same day to _playCardNow's lostCards loop was applied to EVERY loss on that path, including DrawBoth overdraw burns. An overdraw goes deck -> discard and never changes the opponent's hand size, so the attacker's opponentHandLoss ghost queue would have gained an entry that nothing ever consumes, shifting the FIFO cursor and mislabelling every later hand loss - exactly the failure mode DecisionBurnOpponent was excluded to avoid. Now `fromHand: !overdraw` on both the play and discardEffects paths.
## [2026-08-28] ingest | Attacker can now see WHICH cards they destroy. Multi-card losses (Spálená knihovna burns 2, Prázdná mysl 3, DrawBoth can overdraw both sides) were all written into the single centre slot in a tight loop, so only the last one was ever visible. Online had a second problem on top: GAME_STATE follows CARD_LOST immediately and overwrote the slot with the attacker's own played card before anything could be read. Offline: opponent losses are collected during applyEffects and replayed by revealOpponentLosses() one at a time, 700 ms apart (single loss stays instant). Online: the bomb-only chaining (bombDisplayJob) was generalised into cardLostRevealJob — every CARD_LOST joins the previous, displays, then holds the slot CARD_LOST_HOLD_MS=700 ms; bombs keep their extra 800 ms lead-in. GAME_STATE's played-card display is deferred behind that chain via playedDisplayJob (cancelled and re-armed if a newer GAME_STATE arrives); the gameLog entry is still written immediately, order of display does not affect it. Net effect: the played card reappears after the reveal chain instead of pre-empting it, so both the cause and the casualties are visible.
## [2026-08-28] ingest | Two bugs found while wiring the above. (1) The offline player-turn onOpponentCardLost handler called BOTH cardHistory.appendHistory() and recordCard() — which appends again — so every card the player burned or stole from the AI appeared twice in the card-history strip. Display and bookkeeping are now separate: appendHistory in the callback, new display-only showLostCard()/showOverdrawBurn() helpers for the slot (recordCard keeps both jobs for genuinely-played cards). (2) Offline twin of the fromHand regression: recordAiHandLoss() was fed every opponent loss including overdraw burns, which never shrink the AI's hand — the ghost queue in NewBattlefield consumes one entry per removed card back, so a phantom entry would desync the cursor and mislabel every later loss. Overdraw ids are collected via onOverdrawBurn and filtered out after applyEffects (order-independent, unlike checking inside the callback: GameLogic fires onOpponentCardLost before onOverdrawBurn for the same card). Same treatment applied to the discardEffects path.
## [2026-08-28] ingest | Skrytá bomba (C36) fired TWO card events per draw instead of one. Drawing the seeded trap "Bomba" (C37) reported the trap card itself AND the injected "Explodovaná bomba" (C38) placeholder, so the log read "burned Bomba" immediately followed by "burned Explodovaná bomba". C37 exists only as a deck placeholder so it can be targeted for removal (Likvidace); it is not meant to be a visible event. Now only the C38 explosion is reported, in both modes. Offline: the five copy-pasted trap blocks in GameViewModel (player draw ×3, AI draw ×2) were collapsed into reportTrap(trap, state, isPlayer) which injects the placeholder, shows it centre-stage via recordCard and logs it as the card event; the trap card itself only feeds the explanatory system line trapLogMsg ("Lízl jsi Bombu — hrad −5"), which names the real cause. Server: both trap loops (_advanceTurn's turn draw and the DrawPerCardPlayed path in _playCardNow) dropped their C37 CARD_LOST sends and gained a matching text line. The misleading verb "spálil" on the explosion is unchanged - CardAction has no EXPLODED and adding one would touch the enum, every when-branch and the wire format; the system line carries the real wording instead.
## [2026-08-28] ingest | Root-caused the companion report: after the opponent played a card and ended their turn, a trap draw could make that played card vanish from the victim's view AND log entirely. Two mechanisms had to line up. _sendStateBothPaced queues the opponent's GAME_STATE copy with >=1s spacing; _sendStateBoth (reached via _handleEndTurn -> _advanceTurn) then called _clearRevealQueue, which DISCARDED anything still queued - so a fast play-then-end-turn threw away the only message carrying lastPlayedCard. Normally the authoritative _sendStateBoth that follows still carries this.lastPlayedCard and the client logs it late, but _advanceTurn nulls lastPlayedCard whenever traps or burns fire, so with a bomb draw nothing carried it at all. Fixed by making the queue FLUSH rather than drop: pending payloads are sent immediately and in order before the authoritative one, which preserves the ordering guarantee the clearing was introduced for while losing nothing. Renamed to _flushRevealQueue to match. Verified offline is unaffected - there the AI's play appends straight into the log list (addCardLog) and nothing can drop it. Server changes not runtime-tested (no Node.js in this environment).
## [2026-08-28] ingest | Mulligan is now dealt, not just displayed. Previously the four cards simply existed in playerState.hand from the first frame: the overlay rendered them instantly and HandPanel showed the same cards behind it, so the hand was full before the player had chosen anything. MulliganOverlay gained a small phase machine (DEALING -> IDLE -> LEAVING -> HANDOFF) and reuses HandPanel's draw animation verbatim - each undealt card flies in from the right screen edge (translationX from the measured distance to the edge, slight rise, 8 degree tilt, alpha gated until its turn) staggered 380ms with a draw sound per card. Swapping now animates: the selected cards fly back out to the right first, and only after that (LEAVING + 420ms) does the ViewModel actually perform the swap, so the cards are visibly returned to the deck rather than vanishing; the replacements then deal in the same way. Buttons and card taps are disabled while any phase other than IDLE is running.
## [2026-08-28] ingest | Mulligan wiring. GameViewModel.confirmMulligan() no longer closes the mulligan or starts the game - it only performs the swap; the new finishMulligan() does the closing and is called by the overlay once the cards have "gone to hand" (HANDOFF). skipMulligan() likewise only clears the selection. GameScreen passes an EMPTY hand to HandPanel while isMulligan, which is what makes the bottom hand stay empty during the mulligan - and, as a side effect, gives the arrival for free: HandPanel's dealtIds is empty at that point, so when the mulligan closes all cards register as new and fly in with the standard draw animation. That is also why finishMulligan re-derives the AI-first-turn delay from the hand size ((n-1)*500 + 450 + 250) - the old delay lived in confirmMulligan and covered the redraw only; without it the first turn would start mid-deal and the hand would visibly jump. HANDOFF was kept to a short fade with a 40dp drift rather than a full slide to the hand, so it does not fight the fly-in that follows. Online passes no onFinished, so the overlay never enters HANDOFF there - after confirming it stays open on the "waiting for opponent" state and the server's MULLIGAN_OK replacements deal in normally. NOT verified on a device: this is animation timing and needs a visual check.
## [2026-08-28] ingest | Deck-list thumbnails can now be tuned independently of the card art. DeckCardRow (shared by the deck builder and the roguelike deck panel) reused card.artBiasX/Y/artScale, but its crop is a 72x28dp horizontal strip while the card art window is a 100x90dp vertical one - a bias tuned for the card frequently sits wrong in the strip. Added nullable listBiasX / listBiasY / listScale to CardPres and Card (null = inherit the card's value, so nothing changes until a card is deliberately retuned), plumbed through CardRepository, and centralised the maths in ArtDefaults.deckListArt(card) which returns (scale, pivotX, pivotY) for graphicsLayer. deckbuilder.html DESIGNER MODE gained a matching "Miniatura v seznamu balíčku" group: a 1:1 live preview of the row (same 72dp art peek and left gradient) plus three sliders, and the export snippet now emits listScale/listBiasX/listBiasY - but only when they differ from the card values, so the Kotlin side keeps its nulls. Verified the override/reset/export logic in the browser; the page had to be driven with a localStorage stub because it loads as a data: URL there, and cards.json cannot be fetched from one, so the check used an injected card.
## [2026-08-28] ingest | Card preview popups gained deck +/- controls. Adding a card previously required closing the preview and using the [-]/[+] on the catalog tile. New shared DeckCountStepper (built on the existing CountBtn/CostChip so it matches the tiles) is now shown in the deck builder's CardActionPanel under the card name, and in CardFullPreviewOverlay for the roguelike draft. The overlay's controls are opt-in (deckCount defaults to null) so the in-game card preview, which must not edit anything, is unaffected; the stepper also swallows clicks so tapping +/- does not dismiss the overlay. Limits mirror the tiles exactly - deck builder caps on usableCopies and the 30-card deck, roguelike additionally on the rarity budget (RogueConfig.BUDGET) and counts copies by baseId because the draft holds generated instances. New localized key dbInDeck (cs "V BALÍČKU" / en "IN DECK").
## [2026-08-28] ingest | deckbuilder.html campaign data regenerated from CampaignData.kt. The HTML kept a hand-written copy of all 4 locations x 10 opponents that had drifted badly: every goblin's castle HP was stale (20->25, 21->27 ... 28->40), several winTargets were wrong (dwf_guardian 70->95, dwf_colossus 80->100), decks, avatars and descriptions had all moved on, and three fields added since - cardArt, aiMaxWall, aiWinTarget - were missing entirely. Rather than re-typing it, wrote a Python parser for CampaignData.kt (balanced-paren block extraction + named-arg parsing that understands mapOf, ResourceType.X to N, PlayerHandicap(...) and nested maps) and regenerated the CAMPAIGN_LOCATIONS_RAW literal, so the sync is repeatable next time. Had to anchor the parse to `object CampaignData` - otherwise the `data class CampaignLocation` declaration itself matched as a fifth location.
## [2026-08-28] ingest | Campaign editor round-trip fixed alongside. normOpp gained defaults for cardArt/aiMaxWall and formatCampaignOpponentKotlin now emits them, both conditionally so untouched opponents keep their current shape. Without this the editor would have silently DROPPED cardArt and aiMaxWall from any opponent exported back to Kotlin - the fields survived normOpp via Object.assign but the exporter never wrote them. Verified in the browser: 4 locations / 40 opponents parse, and exporting gob_scout reproduces the Kotlin source form including cardArt, aiMaxWall and aiWinTarget.
## [2026-08-28] ingest | Mulligan animation, second pass on user feedback. (1) Deal timing now matches the hand exactly - HandPanel's 500ms stagger / 450ms flight were extracted into shared DRAW_STAGGER_MS / DRAW_FLIGHT_MS and the overlay uses them, instead of its own faster 380ms stagger; keeping the numbers in one place is the point, two copies had already drifted once. (2) The handoff genuinely moves the cards into the hand now (the 25% shrink first tried here was removed - scaling each card about its own centre leaves the Row's spacing untouched, so the gaps visibly widen and the group falls apart mid-flight; the alternatives were to converge the cards toward the row centre by the same fraction or to drop the shrink, and dropping it is the one that needs no new measurement). Before, the overlay nudged them 40dp down and faded, and HandPanel - seeing a hand for the first time, since it was empty throughout the mulligan - treated all four as freshly drawn and dealt them AGAIN from the deck edge, so the cards read as going back to the deck and being redrawn one by one. The overlay now measures each card's distance to the bottom of the screen (onGloballyPositioned) and animates the full drop with a 25% shrink, fading only in the last third so the destination stays readable; GameScreen suppresses HandPanel's deal for that transition via a short-lived skipHandDeal flag feeding the existing animateDraws param. finishMulligan's AI-turn delay dropped from "(n-1)*500+700" to a flat 300ms breath, since there is no longer a hand-deal animation to wait for. Still needs a visual check on a device.
## [2026-08-28] ingest | Deck-list thumbnail cropped to centre regardless of bias. Reported as: card "Magie" (004, artBiasY = -1.00) shows no head in the in-game thumbnail, but the head IS visible in deckbuilder.html's new thumbnail preview. The HTML was right and the Kotlin was wrong. Compose needs TWO things to place a cropped image: `alignment` decides which part of the source survives the crop, `graphicsLayer`'s transformOrigin only decides what the zoom expands around. The card's big illustration passes both (artModifier + artAlignment), but DeckCardRow passed only graphicsLayer, so alignment silently defaulted to Alignment.Center - the bias moved the zoom pivot but never the crop window. For 004 the effective bias is 0.25 + (-1.00) = -0.75, i.e. crop near the top, which is exactly the head. The HTML preview mirrors the big-card formula (objectPosition = bias, transformOrigin = bias) and therefore showed the intended result all along. Added deckListAlignment(card) next to deckListArt(), both now deriving from one private deckListBias() so the pair cannot drift, and passed it to the Image. Affects the roguelike deck panel too - it shares DeckCardRow.
## [2026-08-28] ingest | AI played a card whose condition was not met, paying 3 attack for literally nothing (reported: "Protiútok" (025) = ConditionalEffect(WallBelow 10, AttackCastle 10) played with 15 walls). scoreEffect already returns 0 for an unmet ConditionalEffect, so the card scores 0 - cost + noise = about -3 on its own. The actual route was the NORMAL decision path: the AI had played "Válečné bubny" (027, Combo) the same turn, whose GainResourcePerCardPlayed(ATTACK, 2, cardType="Útok") sets a this-turn buff, and score() adds a flat +6 totoBuff to any card matching the buff's type filter. Protiútok is type "Útok", so 0 - 3 + 6 + noise = +1..+5, comfortably over the `bestScore > 0` threshold. The buff is real (playing the card does trigger +2 attack) but it does not pay for the card: 3 attack out, 2 back, zero effect. Two further branches bypass the threshold entirely and had the same hole - an active CloneNextPlayed returns Play(best) unconditionally, and the both-decks-empty last-chance fallback (that one already had an ad-hoc bestHasEffect guard). Fixed at the source rather than by re-tuning the +6 heuristic (which cannot be validated without playtesting) or patching each branch: cards whose effects are ALL unmet ConditionalEffects are filtered out of `affordable` right where it is built, so no decision path can reach them. The test is structural (every effect is a ConditionalEffect with a false condition), deliberately not score-based - scoreEffect returns 0 for effects it does not model too, so a score filter would also drop cards that really do something. Audited the card set: 11 of the 15 conditional cards carry a single conditional effect and can therefore be complete no-ops (006, 024, 025, 033, 034, 040, 064, 077, 083, C27, D08), so this was not specific to Protiútok; the other four (026, 036, 055, 088) always have an unconditional effect alongside and are correctly left alone. Also checked that no card uses Condition.LastPlayedType, which is the one condition whose value differs between decide-time and play-time (lastPlayedType is set to the card being played just before applyEffects) and would have made a structural pre-check wrong.
## [2026-08-28] ingest | Mulligan: kept cards teleported instead of staying put. Swapping cards 1-3 of 4 made the fourth card jump to slot 1 the instant the swap resolved, before the replacements were dealt. Cause was the same in both modes: the swap removed the returned cards and APPENDED the replacements, so [c1 c2 c3 c4] became [c4] and then [c4 n1 n2 n3] - the kept card genuinely changed index, and the Row re-laid it out immediately. Fixed by remembering which slots the swap frees and putting the replacements back into exactly those slots, so kept cards keep their index and never move: offline in GameViewModel.confirmMulligan(), online in GameSession.handleMulligan() (identical logic, both were written the same way). Chose this over animating the card from slot 4 to slot 1 - nothing needs to move at all, so there is no motion to animate. Verified the rebuild against five cases including single/middle/last/all-four swaps: no kept card changes index in any of them. The one case where kept cards still shift is a deck that runs dry mid-mulligan and returns fewer replacements than were swapped out - the hand genuinely shrinks then, so a shift is unavoidable.
## [2026-08-28] ingest | deckbuilder.html ART_MAP regenerated from CardPresentation.kt. Reported as three cards (Osudová mince, Příprava, Zoufalý žold) whose art the designer could not find; the audit showed the map was 181 entries against 190 cards. Ten ids were missing entirely - "129", "130" and the whole discard batch "132"-"139" - so ART_MAP[id] came back undefined and the lookup fell through to the 'art_' + id fallback, i.e. a file named art_135 that does not exist. One more was actively wrong ("131" Invaze pointed at art_default) and a stale 'T01' had no card at all. Regenerated the whole literal from CardPresentation.kt (same balanced-paren parser used for the campaign sync) rather than adding the three by hand, and left a comment above it saying where it comes from. Verified in the browser: 190 entries, all three reported cards resolve, "131" now art_invaze, T01 gone.
## [2026-08-28] ingest | listBiasY set on 20 cards from user tuning in the designer: 005 -0.80, 019 -0.55, 029 -0.90, 040 -0.25, 055 +0.45, 065 -0.70, 067 -0.50, 068 -0.15, 111 -0.40, 115 -0.55, 124 -0.60, 126 -0.25, C01 -0.35, C24 -0.65, C25 -0.40, C27 -0.20, C28 -0.55, C43 +0.35, D01 -0.55, D05 -0.50. These are deck-list thumbnail overrides only; the cards' own artBiasY is untouched, so the illustration on the card itself is unchanged.
## [2026-08-28] ingest | Opponent's hand strip could show one card fewer than the model. Reported offline: strip shows 2 card backs, "Prohlédnout hru" shows 3 in the AI hand. Not a state desync - both the strip and the review read the same gameState; the difference is that the review renders the model through HandPanel while the strip renders its own animation bookkeeping (aiSlotIds). The AI's newly drawn back flies in from off-screen with translationX = flyStartPx and, unlike HandPanel's version, has NO alpha gate, so at the start of the animation the card is fully rendered but parked past the right edge. The slot therefore exists and is counted, it just is not visible. Any interruption in that ~400ms window (plus its 200ms-per-card stagger) leaves it there permanently - and the game ending is exactly such an interruption, which matches the report that the game ended before the third draw was shown. Worth noting the AI's normal turn-start draw never pushes gameState on its own (only the burned/trap branches do), so the strip first learns about the card on a later push, which narrows the window in which the animation has to complete. Fixed by giving NewBattlefield an animateDraws flag mirroring HandPanel's: new backs skip the fly-in when it is false, and a LaunchedEffect(animateDraws) snaps any in-flight back to its resting position, so a card caught mid-animation is not stranded. GameScreen passes gameOver == null, OnlineGameScreen passes !isGameOver.
## [2026-08-28] ingest | "Krádež osudu" (C18, StealCard 2) flashed. revealOpponentLosses() already spaced multiple losses 700ms apart, but nothing waited for it: finishTurn's AI coroutine slept only its own random 500-1000ms and then recordCard(aiCard, PLAYED) stomped the slot, so both stolen cards plus the AI's play went by in under a second. Two changes: finishTurn now joins oppLossRevealJob before the AI acts, and the reveal job holds the last card for one more interval instead of ending on it. Added a 500ms lead-in as well - the player's own card is still flying into the slot (FlightOverlay ~300ms, and GameBattlefield only swaps the static slot once the flight lands) so without it the first stolen card replaced the played card before it ever appeared. Single losses now go through the same job rather than being set instantly, which is why one burn also reads properly now. Resulting sequence: play -> 500ms -> loss 1 -> 700ms -> loss 2 -> 700ms hold -> AI's own 500-1000ms -> AI plays; about 2.4-2.9s for two stolen cards.
## [2026-08-28] ingest | Likvidace (108, DecisionBurnOpponent) did not show what it destroyed. The two modes were each missing a different half. OFFLINE had only a plain text line (logBurnedFromOppDeck / logAiDiscardFromDeck): no card in the centre discard slot and no CardEvent in the log, so the player never saw the artwork of the card they had just burned out of the opponent's deck. ONLINE had the opposite - CARD_LOST drives both the centre slot and the CardEvent, but _resolveDecision never wrote a text line, unlike the sibling DecisionChooseType / DecisionFromDiscard branches which use _logFor. Fixed both directions: offline now appends to cardHistory, adds a CardEvent via addCardLog and reveals the card through revealOpponentLosses (player's turn) or the deferred queue (AI's turn); the server adds a _log line to both players. Deliberately NOT routed through the hand-loss ghost queue in either mode - Likvidace burns from the DECK, the opponent's hand does not shrink, so a queued ghost would never be consumed and would shift the cursor for every later loss (same rule as the fromHand flag, which this payload also still omits). While here, renamed the AI turn's aiOverdrawBurns list to aiPendingReveals since it now carries deck burns too, and its consumer uses showLostCard(BURNED) instead of the overdraw-specific helper.
## [2026-08-28] ingest | AI played "Zrcadlo" (C41, Mirror) with nothing to copy. scoreEffect already returns -100 for Mirror/Clone with a null source, which the normal path rejects, but the score has a floor: `src.effects.sumOf { scoreEffect(it) }.coerceIn(2, 20)` returns 2 even when the source card has NO effects to copy, so the card scored 2 - 3 + noise and could go positive - and with a this-turn buff for its type (+6, the same mechanism that pushed Protiútok through) it goes positive comfortably. "134" Zamořená Krysa is such a source: effects: [] by design. The clone-active branch bypasses the threshold entirely on top of that. Extended the isNoOpNow filter added earlier today into a recursive effectsDoNothing(): Mirror with a null source or a source whose effects themselves do nothing, Clone likewise (but NOT clone-without-source, which has a real +2 magic fallback and is merely bad, not a no-op - the -100 covers it), and ShapeShift, whose applyEffects branch is a documented no-op. Depth capped at 2 so a Mirror-of-Mirror chain cannot recurse forever. Checked Shapeshifter separately as asked: it is fine in practice because transformShapeShifters replaces the instance with the target template - the ShapeShift effect is gone from the card by the time the AI scores it - so the new branch is only a safety net for an untransformed instance reaching the hand some other way.
## [2026-08-28] ingest | burn_icon.png replaces the 🔥 emoji on burned cards, in both places that mark a card as burned: the big centre discard slot (48dp, matching the cross_icon used for DISCARDED there) and the mini card in the history strip (12dp, same). The mini card's BURNED case moved out of the text-based overlayIcon path into the image branch that already handled DISCARDED, so both actions now draw an icon the same way; STOLEN keeps its 🃏 text overlay since no icon was supplied. Left alone deliberately: the 🔥 in GameCardView's effect-icon table (BurnCard / DecisionBurnOpponent) describes an EFFECT in card text, not a burned card, and logVerbBurned ("🔥 spálil") is a localizable string that community translators own - neither is "a burned card". NOTE for future assets: the file arrived in app/src/main/res/drawable/icons/, which is an archive of originals, not a resource directory Android reads - subfolders under res/drawable do not generate R entries, so it had to be copied up to res/drawable/ before R.drawable.burn_icon existed. Verified with a full assembleDebug, not just compileDebugKotlin, since resource linking is what would fail here.
## [2026-09-06] ingest | New campaign location inserted between the goblins and the dwarves: loc_swamp "Magické bažiny" (10 opponents, swp_frog .. boss swp_lord). Theme is magic denial rather than raw damage - the decks lean on Jed (049), Prokletí (107), Sabotér/Demoralizace (067/068), Krize zásobování (070), Lupič/Špión (065/071), Zamořené krysy (133) + Skrytá bomba (C36), Spálená knihovna (C19) + Telekineze (C17), and the boss adds Temný přenos (099, StealCastle 10). Walls stay deliberately low (aiMaxWall 8-20) so the location reads as a drain fight, not a siege. Ramp: winTarget 60->70, decks 24->36, aiCastle 30->42, handicaps only from #5 on. Nothing needed structural changes - the campaign is fully data-driven (CampaignMapScreen iterates CampaignData.locations, CampaignManager gates on the PREVIOUS location's clear via indexOf, and progress is stored by opponent id, so an insertion in the middle neither breaks saves nor renumbers anything). Wiring beyond CampaignData.kt was four when-branches and the strings: locationArtRes/locationRarityRes (CampaignLocationScreen) and locationFrameRes/locationArtRes/locationRarityRes (CampaignMapScreen), the battlefield background in GameViewModel.startCampaignBattle (swp_ -> the already-present castle_background_swamp), plus campaignLocations + 10 campaignOpponents entries in BOTH cs.json and en.json - the Kotlin literals are only fallbacks, LanguageManager reads the pack first. Placeholder art: no bažina_* PNGs exist yet, so the opponents use emoji avatars (the established pattern for loc_citadel/loc_dragon) and the location card borrows art_magicky_pramen; castle/wall skins are castle_player_2 (the tower with the lit window) and wall_player5, since there is no swamp skin pair. deckbuilder.html's CAMPAIGN_LOCATIONS_RAW copy got the new location too, generated from the Kotlin by a parser rather than typed (scratchpad/gen_swamp_js.py) and verified by loading the literal in node. NOTE: that literal was ALREADY stale for the goblins before this change (gob_scout has "001": 6 where the Kotlin now has "132": 4 + "001": 2, and gob_shaman/gob_warrior differ likewise) - not touched here, it wants its own full regeneration pass. Verified with assembleDebug; balance is untested, the numbers are a first pass and want playtesting.
## [2026-09-08] ingest | DEBUG toggle in the profile that unlocks the whole campaign. Modelled on the existing allCardsUnlocked switch: a persisted boolean consulted at the query site, not a bulk write of progress. CampaignManager gained _allUnlocked (stored in its own prefs under debug_unlock_all, saved and loaded alongside the defeated/rewarded sets) plus allUnlocked/setAllUnlocked, and an early `return true` in BOTH gates - isUnlocked and isLocationUnlocked. Deliberately NOT wired into isDefeated: that would make every "X/10" counter read 10/10 and paint every opponent as beaten, so the flag only bypasses the locks while the displayed progress stays honest and turning it off returns the player exactly where they were - nothing is destroyed. Rewards are unaffected either way since claimReward gates on isRewarded, so beating an opponent reached through the toggle still pays out once. The audit confirmed those two functions are the ONLY gates (CampaignMapScreen line 119/132, CampaignLocationScreen line 196); every other CampaignManager call is a counter or a checkmark. UI: the ~25 lines of inline toggle markup in the unlock-all-cards row were extracted into a shared private DebugToggle composable (same look, ON/OFF via the existing toggleOn/toggleOff strings) and the new campaign row reuses it, so the two switches cannot drift apart. New localized key profileUnlockCampaign (cs "Celá kampaň odemčena" / en "Whole campaign unlocked") added to AppStrings, LanguagePack and both packs. The campaign screens read CampaignManager at composition time rather than from state, which is fine here - the toggle lives on another screen, so the map is recomposed on the way back. Verified with assembleDebug.
## [2026-09-21] ingest | Reported: music sometimes starts while clicking through menus although it is turned off in settings. There is no music on/off switch - "off" means the music slider at 0 - and the root weakness was that 0 never stopped anything: the MediaPlayer kept running with setVolume(0,0), so anything that re-applies or resets that gain makes it audible again. Code reading found no deterministic path that raises the gain from exactly 0 (every setVolume call scales musicVolume), so the two realistic culprits are (a) the slider label rounds to whole percent, so "0 %" can be 0.1-0.4 % which is audible on headphones, and (b) device-level gain resets on a running player (audio route/focus changes) - neither is fixable by more volume bookkeeping. Fix in SoundManager: volumes under MUSIC_MUTE_THRESHOLD (1 %) snap to 0 both in setMusicVolume and when loading the saved value; volume 0 now STOPS and releases the player, and startBackgroundMusic / playTrack / resumeBackgroundMusic all refuse to play while it is 0, so there is no silent player left to wake up. Raising the slider from 0 starts a fresh track via appContext. Also tightened duckMusic: its 5 s restore thread wrote to whatever bgPlayer was current then, which after a track change or stop could be a different (or released) player - it now restores only the player it ducked. Playback MediaPlayers are created from appContext instead of the Activity, since the completion listener holds the context for the whole track. Verified with assembleDebug; not reproduced on a device.
## [2026-09-21] ingest | English was missing across large parts of the UI - reported for Multiplayer (incl. the login screen), Shop "and so on". The localization system itself was fine; the screens simply bypassed it with hardcoded Czech literals, and a few existing keys (shopBuy, onlineConnecting, ...) were defined but never read. Swept the whole client with a literal scanner (diacritics, plus a second pass for Czech words without diacritics such as RUKA, VYBRAT, Fronta, ODPOJIT, which the first pass missed) and moved ~180 strings into AppStrings/LanguagePack/cs.json/en.json via a scripted batch applier (exact-match replacements with occurrence-count asserts, so a stale anchor fails loudly instead of silently skipping). Covered: OnlineMpScreen + OnlineLobbyViewModel (lobby, login, queue, match found, all connection-error texts), ShopScreen, LeaderboardScreen, OnlineGameScreen (reconnect banners, surrender dialog, end dialog), GameScreen/GameOverlay (leave dialog, burned & stolen panel, arena game-over), GameBattlefield/GameHUD/GameCardView/GameLog/ReplayOverlay, DecisionOverlay resource labels, ArenaDraftScreen, Campaign map/location status labels, ProfileSetupScreen, reward-toast sources, DeckBuilder labels, and RogueScreens + RogueData (act titles and enemy names are now getters over pipe-separated strings, one per act, so a translator cannot misalign acts). Rarity got a displayLabel (label stays the Czech internal name); localizedDeckName now also maps the stored Czech starter deck and preset template names. Deliberately left Czech: internal comparison keys (effect categories, card type, LogEntry actor "Hráč"), debug/Log messages, accessibility contentDescriptions on the battlefield. NOT fixed and flagged: the online server still sends Czech prose - game-log lines (_log/_logFor, 37 call sites) and ERROR/GAME_ERROR messages - so the online log stays Czech for English players; that needs codes + params from the server. VERSION_MISMATCH was switched to always use the local string, since its meaning is unambiguous. cs/en key parity verified (390/390); verified with assembleDebug, not visually on a device.
## [2026-09-21] ingest | CRASH at startup after the i18n sweep: java.lang.VerifyError in LanguagePack$Companion.buildStrings - "expected 141 argument registers, method signature has 142 or more". AppStrings was a data class with one constructor parameter per UI string; the sweep took it to 396 parameters. Dalvik/ART invoke-range encodes the argument-register count in 8 bits (max 255), so 396 wrapped to 396 mod 256 = 141 and the verifier rejected the call. kotlinc and D8 both accept it, so it only fails on a device - assembleDebug alone could not catch it, which is why the previous entry's "verified with assembleDebug" was not enough. Fix: AppStrings is now a plain class `AppStrings(languageCode, values: Map<String, String>)` whose properties delegate to the map (`val ok: String by values`, property name = JSON key), and buildStrings builds `mapOf("ok" to str("ok", "OK"), ...)`. Call sites (`s.ok`, `LocalStrings.current.x`) are unchanged. Side benefit: fbVal - a hand-written when(key) with ~120 branches that had silently fallen behind (none of the ~200 newer keys were in it) - became `fb[key]` and now covers every key. A missing map key would throw on first read, so the migration cross-checked 395 delegated properties against 395 map keys (exact match). Installed on the device (adb install Success) but the device dropped off adb before the launch could be checked.
## [2026-09-21] ingest | AI never discarded on purpose - reported: Zapomenutá poznámka ("137", play = +2 magic for 1, discard = draw 1) was played even with 2 cards in hand and plenty of magic. aiChooseAction only used AiAction.Discard as a forced fallback (full hand + non-empty deck, or nothing worth playing with a full hand); the value of discardEffects entered only bestDiscard's ranking, never the play-vs-discard decision. Added discardValueNow (discard effects on the score() scale, DrawCard contextual on hand size/deck/slots) and bestDeliberateDiscard; the AI now discards when that value beats the best play's score, and prefers a useful discard over waiting when nothing is affordable. ENDGAME (both decks empty) unchanged. Walked all 8 discard-effect cards through the new rule (see [[systems/ai]] Discard rules). Offline only - the online game has no AI. Built, not playtested.
## [2026-09-21] ingest | Follow-up question from playtesting: the AI discarded Zapomenutá poznámka twice and then played nothing - chance, or does a discard end the AI's turn? It did end it, and that was a real rules mismatch, not intended design: the player's discardCard() is once per turn and explicitly does NOT end the turn, but the AI's AiAction.Discard branch set aiContinues = false. The earlier deliberate-discard change today was built on the wrong premise ("discarding and playing both end the turn") and so made the AI throw away its play more often. Fixed at the rule level: aiChooseAction gained canDiscard; the AI loop tracks aiDiscardUsed, passes canDiscard = !aiDiscardUsed (also to the combo peek-ahead call), and after a discard keeps the turn going with a 1 s visual pause. All four Discard return sites are guarded, so the loop terminates. Deliberate discard re-derived for the correct rule: since it no longer costs the turn's play, it compares discard value against the card's own keep value (effectScore - cost) instead of the best play's score, and runs before picking a play (the drawn card may be the better play), except when a lethal play exists. Stale ENDGAME comment ("discarding would lose the turn") rewritten. Built; not playtested.
## [2026-09-22] ingest | deckbuilder.html campaign data re-synced from CampaignData.kt (5 locations / 50 opponents, incl. loc_swamp). The copy had drifted again: gob_scout/gob_shaman/gob_warrior had part of their Rychlý útok swapped for Zoufalý žold (132) in Kotlin, swp_frog's deck was reworked 24 -> 29 cards with a shorter description - and all 50 opponents were missing aiCastleSkin/aiWallSkin, which the HTML did not know about at all. Those skins are NOT written per opponent in Kotlin but applied to a whole location via `opponents = listOf(...).map { it.copy(aiCastleSkin = ..., aiWallSkin = ...) }`, so a parser that only reads CampaignOpponent(...) args silently misses them; the new parser reads the it.copy(...) suffix and spreads it onto every opponent of that location. The HTML stores them per opponent (so normOpp's Object.assign keeps them) but the Kotlin exporter deliberately does not emit them, since pasting one opponent back must not duplicate what the location's .map already sets. Also fixed my own earlier mistake: normOpp defaulted aiMaxWall to 0, but the Kotlin default is MAX_WALL = 50, so every opponent without an explicit cap displayed a wall cap of 0. Default is now 50 and the exporter emits aiMaxWall only when it differs from 50. Verified: re-diff against Kotlin reports 0 differences; in the browser swp_frog has 29 cards and swamp skins, dwf_thane (no explicit cap) reads 50, and exporting gob_scout still emits its explicit aiMaxWall = 5 while dwf_thane emits none.
## [2026-09-23] ingest | Swamp opponents 1-4 rebalanced in CampaignData.kt (user's own pass): swp_frog lost its 037 copies (29 -> 27 cards); swp_leech is stronger and no longer a pure leech (castle 31 -> 35, aiWinTarget 43 -> 47, extra MAGIC+ATTACK mines, deck reworked 25 -> 29); swp_witch got castle 32 -> 37, aiWinTarget 44 -> 52, a second mine (STONES), startMagic 2 -> 1, deck 26 -> 30; swp_ratcatcher got a CHAOS mine, startMagic 2 -> 1 and a heavier rat/bomb deck (27 -> 32). Descriptions shortened. All referenced card ids checked against cards.json (none unknown) and the "N karet" header comments match the actual counts. deckbuilder.html re-synced from Kotlin right after - re-diff reports 0 differences across all 5 locations / 50 opponents.
## [2026-09-24] ingest | Art for Magické bažiny wired up. Eleven PNGs (496x496 RGB, same format as the existing campaign art) arrived in res/drawable/123/; moved into res/drawable/ and renamed to the per-location convention used by the other locations (goblin_*, hory_*): the ten opponents became bazina_zaba/pijavice/carodejka/zaklinac/alchymista/jezibaba/had/bludicka/druid/pan_mlhy, the location art magicke_baziny.png, and the 123/ folder was deleted (subfolders under res/drawable generate no R entries anyway, so nothing there was reachable). CampaignData: each swamp opponent kept its emoji avatar (small HUD icon) and gained cardArt = its new illustration - same split the goblins and dwarves use. CampaignLocationScreen: the ten names added to FULL_ART_AVATARS and to avatarDrawableRes; locationArtRes in both CampaignLocationScreen and CampaignMapScreen switched from the placeholder art_magicky_pramen to magicke_baziny. deckbuilder.html's campaign copy got the matching cardArt fields (verified by evaluating the literal in node). Built with assembleDebug; not checked on a device, so the head-cropping question (TOP_ALIGNED_AVATARS) is still open until the cards are seen.
## [2026-09-24] ingest | Five swamp opponents (čarodějka, zaklínač, ježibaba, druid, Pán Mlhy) needed their card art ~10 % lower. Alignment could not do it: the illustrations are square (496x496) and the art window is 148 x ~141 dp, so after ContentScale.Crop the image overhangs vertically by only ~6.5 dp - alignment can move it about 2 %, and offsetting further would expose the dark backing layer at the top. Added ART_SHIFT_Y (avatar -> fraction of the art window, positive = down) next to TOP_ALIGNED_AVATARS; OpponentCardArt draws a shifted avatar into a box that is taller by 2x the shift (requiredHeight, so the parent cannot clamp it), offsets it, and lets the parent clipToBounds cut it - the extra height covers both edges, so no gap can appear at either end. Zero-shift avatars keep the original single-Image path untouched. Side effect worth knowing: because Crop scales to cover the taller box, a 10 % shift also zooms the art by ~15 %. Verified the geometry by reproducing the crop in PIL (before/after render): at shift 0.10 the top edge lands exactly flush, i.e. 0.10 is the largest gap-free shift for the current 1 + 2*shift box; larger values need the box formula widened. Built with assembleDebug; not checked on a device.
## [2026-09-24] ingest | Reported: after a win/loss there is no way to look back at the game and see what killed you. Turned out the feature was already built and simply never reachable: GameReplay/ReplayFrame/ReplayManager record every play and discard, scheduleGameEnd() stores the finished game in ReplayManager.lastReplay, and ReplayOverlay is a complete 277-line step-through player (banner of who played what, full battlefield, hand, play/pause and frame stepping) - but nothing ever called it, and GameOverDialog's onReplay parameter was dead. The existing 'Prohlédnout hru' button is a different thing: it only hides the dialog to show the FINAL board (reviewMode), it does not replay the game, and it was missing in campaign and arena entirely (campaign navigates to CampaignResultScreen instead of showing a dialog). Wired ReplayOverlay to: the standard offline game-over dialog (new ZÁZNAM HRY button under 'Prohlédnout hru'), ArenaGameOverDialog (new onReplay param + button), and CampaignResultScreen (button shown only when a replay exists, plus a CampaignReplayLayer drawn last inside the root BoxWithConstraints so it covers the screen). Important detail: GameDialog is a real Dialog, i.e. its own window ABOVE the app, so an in-tree overlay would render behind it - GameScreen therefore hides the game-over dialog while showReplay is true and brings it back when the replay closes. New key replayWatch (cs 'ZÁZNAM HRY' / en 'GAME REPLAY'). Not covered: online matches record no frames (OnlineLobbyViewModel never builds a GameReplay), so online still only has the final-board review. Built and installed on the device (launches clean); the replay UI itself was not driven through a finished game.
## [2026-09-24] ingest | Correction to the previous entry: the ask was 'Prohlédnout hru' in the CAMPAIGN, not a replay player. The ZÁZNAM HRY buttons were removed again from all three places (offline game-over dialog, ArenaGameOverDialog incl. its onReplay param, CampaignResultScreen) together with the replayWatch key; ReplayOverlay/GameReplay stay recorded but unreachable, as before - the user considers the replay unfinished. Implemented instead: campaign result screen got a 'Prohlédnout hru' button (existing inspectGame key) leading to a new Screen.CAMPAIGN_REVIEW that re-renders GameScreen over the same GameViewModel, so the finished board, log and opponent hand are all still there. GameScreen gained startInReview (opens directly in reviewMode) and onExitReview (Menu in review returns to the result screen instead of just closing review, which in campaign would leave the player on a dead board since campaign shows no game-over dialog); onGameEnd is null for the review screen so the result is not recorded twice. Had to move the campaign reward payout out of CampaignResultScreen: it ran inside remember(opponent.id, playerWon) during composition, and leaving for the review and coming back re-runs it - markDefeated is idempotent but claimReward would then return false and the screen would switch from 'reward' to 'already claimed'. MainActivity now claims once in the campaign onGameEnd and passes rewardClaimed into the screen (also removes a side effect from composition). Installed on the device and launched; the campaign review flow itself was not walked through in a real battle.
## [2026-09-25] ingest | Decks for the last two Magické bažiny opponents, written to match the style the user gave 1-8 (one signature cluster in high counts, a cheap defensive backbone, one or two expensive bombs). Druid (#9, 33 cards) is the location's engine: mine growth (073 x3, 016 x2, 075 x2, 044 x2) plus draw (D07, D09, 115) feeding magic damage (003 x4, 127 x3, 107 x4); its only STONES cards are the ones that also add a stone mine (063, 089, 094), since the AI has just 1 stone/turn. Pán Mlhy (#10 boss, 36 cards) sums the location up: theft (071, 069, 099 x3 Temný přenos - the card his description names), illusion (C41 Zrcadlo x3, C42 Klon x2), curses and spells (107, 003, 127), 021 as the one attack card (he has the extra attack mine), 037/004/016 for tempo and 059/029 to hold the wall. Checked both against the AI's actual income: no card costs a resource the opponent has no mine for, and the priciest card per type stays within reach. ALSO synced the language packs: the user's renames and rewrites of opponents 1-8 in CampaignData.kt had no effect in game, because LanguageManager reads assets/lang/<code>.json FIRST and the Kotlin literal is only a fallback - cs.json still held the original names (e.g. 'Bažinná Žába' vs the new 'Magická Žába', 'Bludička' vs 'Prokletá bludička'). All 10 swamp opponents are now generated from CampaignData.kt into cs.json, with fresh en.json translations. deckbuilder.html's campaign copy updated for #9/#10. FLAGGED, not changed: Bludička (#8) has 17 of 36 cards costing CHAOS with zero chaos income (only C31/C28 trickle a little), and Pijavice (#2) has 3 such cards (C17 x2, C18) - those cards are mostly unplayable for the AI as the decks stand. Built with assembleDebug; balance untested.
## [2026-09-25] ingest | Follow-up 'udělej to vše'. Note first: CampaignData.kt had been overwritten in the IDE between the previous entry and this one, so the #9/#10 decks written earlier were gone while cs.json kept their new descriptions - the two sources had silently diverged. Re-applied, and from now on deckbuilder.html's swamp block is REGENERATED from CampaignData.kt (scratchpad/regen_swamp_js.py) rather than patched, because its copies for #5-#8 had drifted too (sizes 28/29/30/31 vs the real 33/34/36/36). Changes: Pijavice (#2) gained a CHAOS mine (C17 x2 + C18 were unplayable without one; Bludička's chaos mine the user had already added herself). Movočálový Had (#7): playerHandicap said extraMines STONES to 1, i.e. it GAVE the player an extra stone mine, while its description promises 'Důl kamene −1' - the sign was wrong, now -1. Stale header comments fixed (#7 and #8 claimed 30/31 cards, both are 36; #3 now mentions the stone mine too). Re-verified every one of the 10 opponents against its own income: no card costs a resource the AI has no mine for, in any deck. cs.json/en.json confirmed identical to the Kotlin for all ten (names, titles, descriptions). Built with assembleDebug; the device was disconnected, so nothing was installed and none of this is playtested.
## [2026-09-25] ingest | User's own rework of Druid (#9) applied verbatim: he is now a BUILDER, not a spell engine - aiCastle 42, aiStartStones 3, ATTACK mine -1 (so zero attack income, which is fine since the deck holds no attack cards), 15 of 36 cards cost stones (122 x3, 086 x3, 060 Chrám x3, 063/089/094), and his own win target is 56 against a start of 42, i.e. +14. Kept the magic half (107 x4, 003 x4, 127 x3, 016/075 mines, D09, 115, 120). Verified: no card costs a resource without income (ATTACK mine drops to exactly 0 via 1 + (-1), and nothing in the deck costs attack), and every effect used - ModifyHandCost (120), GiveRandomCard (122), DrawBoth (115) - is scored by AiEngine, so nothing sits unplayed for scoring reasons. Two balance notes raised with the user, not changed: (a) the deck holds +93 castle while only +14 is needed to win by building, and two cards (Chrám +18, or 122 + 086) can end it outright, so the fight can stop abruptly; (b) stone income is 1/turn from 3 - Chrám at 10 stones lands around turn 7 without extra mines, and three copies is a lot of dead weight early. deckbuilder.html regenerated from the Kotlin again. Built; not playtested.
## [2026-09-25] ingest | Druid tuned per user: aiWinTarget 56 -> 64 and Chrám 3 -> 2 copies (deck 36 -> 35). He now needs +22 castle from a start of 42 instead of +14, and no single card ends it (Chrám is +18); the deck still carries +75 of castle, so the build race stays his plan, just not a two-card finish. Header comment updated, deckbuilder.html regenerated. Built; not playtested.
## [2026-09-25] ingest | Swamp castle/wall skins wired: castle_baziny.png + wall_baziny.png (already correctly named in res/drawable) added to castleSkinDrawable/wallSkinDrawable, and loc_swamp's trailing .map now copies aiCastleSkin = castle_baziny / aiWallSkin = wall_baziny instead of the borrowed player skins castle_player_2 / wall_player5. Aspect note: the castle slot is 110x165 dp (ratio 0.67) and the art is 202x231 (0.87), so ContentScale.Fit scales it by width to ~126 dp tall and Alignment.BottomCenter keeps it standing on the ground - no floating (that class of bug was fixed earlier by the BottomCenter alignment), it just does not fill the slot's height, same as castle_hory (1.05). A taller image would fill it. Verified by reproducing the Fit+BottomCenter framing in PIL. Built; not seen on a device.
## [2026-09-25] ingest | Build broke with a syntax error (CampaignOpponent(+ typo from the IDE) and, worse, MY OWN earlier edit had silently corrupted the campaign: a script located the Druid entry by slicing between the comment markers '// 9 ──' and '// 10 BOSS ──', which are NOT unique - every location has them - so it hit the FIRST match and replaced gob_warchief (Goblin Válečný náčelník, #9 of the goblin camp) with the Druid, while the swamp kept its old Druid. It compiled fine, because the result was valid Kotlin with wrong data, so nothing flagged it. Restored gob_warchief verbatim from HEAD, moved the Druid into the swamp (anchored on id = "swp_druid", which IS unique), re-applied the skin map (castle_baziny/wall_baziny) that the same overwrite had reverted, and regenerated deckbuilder.html. Lesson for this file: never anchor on the '// N ──' comments; anchor on the opponent id. Added a full-campaign verifier (balanced-paren parse of every CampaignOpponent in every location) that checks each location has 10 opponents, compares the id sequence against HEAD, and reports cards whose cost type the AI has no mine for - this is what proved nothing else was lost. That verifier also surfaced a PRE-EXISTING issue far beyond the swamp: CHAOS-cost cards in decks without a chaos mine - 8 of the 10 Dračí impérium opponents (incl. drg_emperor with 4 such cards), dwf_mage, gob_archer (Replikace) and gob_looter (Anarchie). Reported to the user, not changed. Built; device was disconnected so nothing was installed.
## [2026-09-25] ingest | Reported: with the opponent at 9 castle / 9 wall and 7 attack in hand, Magický žolík did NOT offer Ostřelovač, which would have won. Reproduced the scoring by hand: scoreCardForSituation had no ConditionalEffect branch, so Ostřelovač's second half (5 more castle damage while attack > 5) fell into `else -> 2.0` and the card scored 5*12/9 + 2 = 8.67, losing to Přímý zásah at 8*12/9 = 10.67 - which does not win. Two defects, both fixed: (1) conditional effects are now flattened against the live state with checkCondition (met -> score the inner effect, unmet -> nothing, recursion capped at depth 3); (2) lethality is summed over the whole card instead of per effect - castle damage from AttackCastle/StealCastle/X-scaled plus the AttackPlayer overflow past the wall (an AttackWall on the same card lowers that wall first), and symmetrically total BuildCastle/ConvertWallToCastle/X-scaled against the HP missing to winTarget; a winning card returns 200. That second half also fixes cards that only win by combining effects, e.g. Dvojitý úder (7 castle + 7 player). Same scorer drives the AI's own Decision picks (GameViewModel:1946/1959), so the AI gained the same sight. Verified by mirroring the old and new formulas numerically on the reported position (Ostřelovač 8.67 -> 200 with 7 attack; 6.67 with 4 attack, correctly below Přímý zásah). Documented in [[cards/decisions]]. Built; not verified on a device.
## [2026-09-25] ingest | User asked why `ResourceType.CHAOS to 1` gives a campaign opponent TWO chaos mines. It did, and it was a real bug: PlayerState.mines is initialised as {MAGIC:1, ATTACK:1, STONES:1} with CHAOS deliberately absent (nobody starts with a chaos mine), while all four mine-adding paths read `(mines[type] ?: 1) + bonus`. For MAGIC/ATTACK/STONES the elvis never fires, so the bug was invisible; for CHAOS the missing key fell back to 1 and the bonus landed on top -> 2. Changed to `?: 0` (plus coerceAtLeast(0)) in all four places: campaign AI mines, player handicap mines, roguelike run bonus mines and roguelike enemy mines. Balance consequence to be aware of: the three swamp opponents with CHAOS to 1 (Pijavice, Krysí Zaklínač, Prokletá bludička) were actually running on 2 chaos/turn during playtesting and now get 1 - if the old feel was right, the data should say CHAOS to 2 rather than the code being reverted. No other campaign opponent declares a chaos mine, and the roguelike generator never grants one. Left alone: GameViewModel:796 `(self.mines[fx.type] ?: 1).coerceAtLeast(1)` in scoreCardForSituation - that value is only a divisor for AddMine scoring (20.0 / mine) and coerceAtLeast(1) makes 0 and 1 identical there. Built; not playtested.
## [2026-09-26] ingest | Reported: the AI played Likvidace ("108", CHAOS 3, DecisionBurnOpponent) while the player's deck was empty - it burns a card from the opponent's DECK, so it paid 3 chaos for nothing. Cause: decision effects had flat scores in scoreEffect (DecisionBurnOpponent 6, DecisionFromDiscard 4, DecisionFromDeck/DrawFromDeck 5) with no check that the pool they draw from actually has cards, and effectsDoNothing did not know about them either. Extended the structural no-op filter instead of re-tuning the scores: DecisionBurnOpponent is a no-op with an empty opponent deck, DecisionFromDiscard with an empty own discard, DecisionFromDeck/DecisionDrawFromDeck with an empty own deck, and StealCard/BurnCard/PeekAndStealHand against an empty opponent hand; each uses the same !isPlaceholder filter as buildDecisionOptions. Cards are only filtered when ALL their effects do nothing, so e.g. Strategická výstavba still gets played for its wall. Also made bestDiscard() score a no-op card's effects as 0, so it is thrown away first when the hand is full - the user's 'better to discard it'. Checked the other half too: a played card with an empty offer does not hang anything - the player path is guarded by options.isNotEmpty() and the AI paths by firstOrNull()/maxByOrNull, so it just fizzles. Built; not playtested.
## [2026-09-26] ingest | Reported: with both decks empty and the AI ahead on castle HP, it played a card instead of ending its turn, which would have won the game on the spot. Confirmed: the bothDecksEmpty branch only ever asked whether the AI was LOSING (aiIsLosing) and otherwise played any card scoring > 0; more fundamentally aiChooseAction had no way to know the win was available, because the resolution trigger lives in GameViewModel (Wait branch: playerWaited && both decks empty -> resolveByHp) and 'the player just passed' was never passed to the engine. Added a playerWaited parameter (threaded from finishTurn to both call sites, including the mid-combo peek) and an early `if (playerWaited && ai.castleHP > opponent.castleHP) return AiAction.Wait` at the top of that branch. Strictly greater on purpose: equal castles resolve as a DRAW, so there the AI keeps playing to get ahead. Checked the other endgame path (both sides with empty hand AND deck) - that one resolves automatically in GameViewModel with no AI decision involved, so nothing to do there. Built; not playtested.
## [2026-09-26] ingest | Reported while playing Krysí Zaklínač: after a bomb goes off, playing a card makes it flash back into the hand for ~0.5 s before disappearing again. Root cause was not the animation at all: the trap-on-draw pause at the end of the AI's turn pushed `old.copy(playerState = player.deepCopy(), aiState = ai.deepCopy())` and then slept 1 s - without `activePlayer = ActivePlayer.AI`. `old` is the state from the PLAYER's turn, so that push silently handed control back to the player for a second; the card they played was then overwritten by finishTurn's own (older) copies of player/ai, which still contained it in hand - hence the card reappearing, then vanishing on the next push. Fixed by re-asserting activePlayer = AI in that push. Audited every other gameState push inside the AI turn: 1738/1743 (mid-play traps), 2082 (AI discard pause) and the initial lock all already had it, and the two trap loops on the player's own turn set it too - this was the only omission. Documented the invariant in [[mechanics/game-flow]], next to the 2026-07-19 auto-pass bug, which was the same class of mistake. Built; not playtested.
## [2026-09-26] ingest | deckbuilder.html: the deck list was squeezed to a sliver (screenshot showed the mana curve and the controls, with barely a few pixels of list between them). Cause is plain flexbox: #deck-panel-view is a column flex, #deck-list had flex:1, and the block below it (mana curve + two selects + four generator buttons + three output boxes) wants ~660 px and could not shrink, because a flex item's default min-height is auto. So the only item that could give way was the list, and it collapsed toward zero. Fix: #deck-list gets flex:1 1 auto + min-height:260px (a row is 28 px + 3 px margin, so ~8 rows always visible); the mana curve and the controls were wrapped in one container with flex:0 1 auto, min-height:160px and overflow-y:auto, so THAT part scrolls when space is tight; and #deck-panel-view itself got overflow-y:auto as a last resort when even both minimums do not fit. Measured in the browser on the real file: at 720 px viewport the list is 260 px (8 rows) and the lower block scrolls; at 1080 px the list grows to 339 px (10 rows) and nothing scrolls; at ~330 px both minimums hold and the panel itself scrolls instead of anything collapsing.
## [2026-09-26] ingest | New deck template "⚔️ Útočník2" added to GameViewModel.presetTemplates, placed right after Útočník. Validated before adding: exactly 30 cards, every id exists, and no count exceeds its rarity's copy limit (the three legendaries - Upíří drak, Drak, Démon - are 1x each). Split 21 attack / 5 magic / 4 stones, so unlike the original Útočník (26 attack / 4 magic) it carries its own defence (Pevnostní hrad, Pevnost). Also added the presetAttacker2 key and its branch in localizedDeckName, so the template button is localized like the others instead of showing the stored Czech name in English. Re-checked all eight templates afterwards: each is still exactly 30 cards. Built.
## [2026-09-26] ingest | Updated the deck simulator in deckbuilder.html - the user suspected it had gone stale, and it had, in three ways. (1) CARD_EFFECTS_DB was a hand-maintained copy of the card data and had drifted badly: 7 cards missing entirely (the whole 133-139 discard-effect batch), one phantom (T01), C01 on the wrong cost type (MAGIC instead of CHAOS), at least 9 wrong isCombo flags, drifted amounts (e.g. 001 Rychlý útok as 5 damage where the game says 6), and NINE cards whose effect had never been converted at all - they sat in the DB as {t:'?',raw:'DecisionBurnOpponent'} etc. and therefore did nothing in simulation (108, 109, 110, 111, 112, 113, 114, 116, D09). Rather than patching, the DB is now GENERATED from server/game/cards.js by tools/regen_sim_db.js (kept in the repo, prints the card count, refuses to write if it meets an effect type it cannot map) and the literal carries a 'do not edit by hand' header. (2) simFx had no ConvertWallToCastle; added it matching engine.js/GameLogic.kt (castle += wall capped at 100, wall = 0), plus AI scoring for it and for NextCardIsCombo, which was also unscored. Coverage is now checked mechanically: every effect code the DB can emit is handled by simFx AND scored by the AI, and every condition by simCond. (3) The simulator still ended the turn on a discard - the old rule. Ported today's change: discard is once per turn and does not end the turn (simAI gained canDiscard, the turn loop tracks discardUsed). Verified in the browser on the real file: DB parses to 190/190 cards with no mismatch in cost type, combo, xCost or effect counts against cards.js; 300 simulated games run in ~50 ms with no exceptions and an average of 25 turns; and each previously-broken effect was exercised individually (Rekrut +1 card, Likvidace -1 card from the opponent's deck, Vzpomínka +1, Chaotická replikace cnp=2, Inspirace dpc, Pohlcení hradeb 40 castle + 20 wall -> 60/0, Zapomenutá poznámka discard draws, Nájezd ncc).
## [2026-09-26] ingest | New card C44 "Daň z chaosu" (CHAOS 4, EPIC, max 2): AttackCastle 6 plus ConditionalEffect(ResourceMoreThanOpponent CHAOS) -> StealCastle 4, i.e. a modest hit that pays a damage+heal bonus only while you out-chaos the opponent. Uses only existing effects and conditions, so no engine work was needed - added to the four mandatory places (server/game/cards.js, CardPresentation.kt, cs.json, en.json); cards.json re-synced itself during assembleDebug (191 cards) and the simulator DB was regenerated with tools/regen_sim_db.js. Art is a placeholder (art_chaoticka_trofej, shared with C28) until a dedicated illustration exists. Balance-checked in the deck simulator rather than by feel: swapping 2 copies into a chaos deck beats the same deck running 2x Vzájemná zkáza 93.5:4.3, but LOSES to the same deck running 2 extra Chaotický výbuch 10.8:61.8, and a mirror of the C44 deck is 41.8:38.0 - so the card is clearly not overpowered; it is strong against non-chaos decks (the condition always holds) and deliberately weak in the chaos mirror, where both sides contest the chaos lead. Context: this replaced a legendary combo idea the user and I talked through - 'the next chaos card's damage heals you 1:1' - which would have healed 14-27 in a turn (and, since healing is BuildCastle, also pushed the build win), with Chaotická replikace able to double it; the user dropped it as too strong.
## [2026-09-26] ingest | C44 Daň z chaosu: dedicated art (art_dan_z_chaosu.png, supplied by the user) replaced the borrowed art_chaoticka_trofej, artBiasY relaxed from -0.95 to -0.50 for the new illustration, and base damage raised 6 -> 7 in all four places plus a regenerated cards.json and simulator DB. Re-measured with 2000 games per matchup, always the same 32-card chaos deck differing only in the two slots: against a deck running 2 extra Chaotický výbuch it went from 10.8:61.8 at 6 damage to 42.4:57.6 at 7, i.e. +1 damage moved it from clearly worse to roughly comparable; the mirror stays even (38.9:40.1 with 420 draws) and vs Vzájemná zkáza it is 94.5:3.5. Against an aggro attack deck (where the condition always holds, since the opponent holds no chaos) the C44 build wins 84.7 % versus 79.3 % for the extra-Chaotický-výbuch build - so it is now slightly the better anti-aggro card while staying worse in the chaos mirror, which is the intended shape. Note on an earlier measurement in this session: the first 'with vs without' aggro comparison was not like-for-like (30 vs 32 cards, so the weaker deck was also card-starved); the numbers above swap cards instead of removing them.
## [2026-09-26] ingest | Card description wording unified after the user pointed out Chaotický výbuch should read simply "Poškodí hrad −14.". Audited by grouping every single-effect card by effect type and comparing phrasings: most families were already uniform (Magie +N, Důl magie +N, Hrad +N, Hradby +N), four were not. Canon adopted - AttackPlayer 'Zaútočí za N.' / 'Attack for N.'; AttackCastle 'Poškodí hrad −N.' / 'Castle damage −N.'; AttackWall 'Poškodí hradby −N.' / 'Wall damage −N.'; StealCastle 'Ukradni N hradu.' / 'Steal N castle HP.'. AttackPlayer deliberately kept the SHORT form because 21 compound cards already used it, against only 7 single-effect cards saying 'Zaútočí na nepřítele za N'. 44 descriptions rewritten across cs.json + en.json + the CardPresentation.kt fallback (e.g. 'Přímý zásah: hrad −14, ignoruje hradby' -> 'Poškodí hrad −14.', 'Udeř hrad −8' -> 'Poškodí hrad −8.', 'Poškodí jen hradby o 12' -> 'Poškodí hradby −12.', 'Ukradni 10 životů hradu soupeři' -> 'Ukradni 10 hradu.'), plus the ASCII hyphen used as a minus normalised to U+2212 everywhere, 'Kameny +3' -> 'Kámen +3', 'Ukradni 4 kameny' -> 'Ukradni 4 kamene', and C22's wrong card name ('Chaos výbuch' -> 'Chaotický výbuch'). Two self-inflicted problems worth recording: the first pass reordered wrongly and turned Dvojitý úder into 'Poškodí hrad −7 a na soupeře za 7' (combined patterns must precede the simple ones), and a regex meant to fix the minus inside Kotlin string literals paired quotes across CODE and rewrote 145 float literals (artBiasY = −0.60f), breaking the build - reverted by matching the float-literal shape. Both caught by building. Final state verified mechanically: every single-effect family now has exactly one phrasing per effect, no deprecated phrases remain, and all 191 Kotlin fallback descriptions are identical to cs.json.
## [2026-09-26] ingest | Added C45 "Chaotická šipka" (CHAOS 1, COMMON, [Combo], StealCastle 3) and renamed "008" Šípy -> "Déšť šípů" (EN Arrows -> Arrow Rain). C45 fills two gaps the data made obvious: chaos had NO attack card below cost 3 (the cheapest, Vzájemná zkáza, costs you 10 of your own castle) and NO common card at all - everything chaos was RARE or above, so a chaos deck had nothing cheap to craft or to play early. Numbers chosen from simulation, not intuition, and it corrected me: I first warned that 3 stolen castle for 1 chaos is 2.5x over curve (6 points of swing per chaos vs 2.33 for Chaotický výbuch), but a like-for-like test said otherwise - three copies of a 1-cost steal-3 lose ~1:99 to three copies of the 4-cost Daň z chaosu, because per-resource efficiency is not the binding constraint; turns and deck slots are. Steal 2 is dead (loses 0.2:99.8 to steal 3), cost 1 vs 2 made no measurable difference, and the user chose cost 1 for feel. The rename touched every place the old name is referenced: cards.js, cs/en packs, and C21 Replikace's description (it names the card it copies) in both packs and the Kotlin fallback. Also regenerated server/game/card_data.json (the ReplayViewer cache) with a new tools/regen_card_data.js - it was another hand-maintained copy that had drifted to 183 of 192 cards, still said "Šípy", and - not noticed before - had rarity COMMON on EVERY card, so the replay viewer drew every card with a common frame. Now 26/70/70/26 across COMMON/RARE/EPIC/LEGENDARY. NOT done, flagged for the user: cards are shared client<->server data, and wiki/architecture.md says PROTOCOL_VERSION (both sides currently 1) should be bumped on shared-card-data changes. Adding two cards means an old client can receive a card id it cannot render; bumping locks those clients out instead, which is a release decision.
## [2026-09-26] ingest | Balance: C03 Chaotický důl 4 -> 3 MAGIC (user's call). It is the cheapest way to get a permanent chaos mine, which matters because nobody starts with chaos income - PlayerState.mines has no CHAOS key - so every chaos deck needs an enabler before its cards do anything. Cost lives in three places and all three now agree: server/game/cards.js (source), app/src/main/assets/cards.json (re-synced by the gradle syncCards task during assembleDebug) and server/game/card_data.json (regenerated with tools/regen_card_data.js). deckbuilder.html holds no costs of its own - its FX database carries only cost type and effects, and reads prices from cards.json. Same shared-data caveat as the two new cards: per wiki/architecture.md a price change is client<->server data and would argue for a PROTOCOL_VERSION bump; still not done, still a release decision.
## [2026-09-26] ingest | Measured the C03 Chaotický důl price cut (4 -> 3) in the deck simulator. Setup: the in-game preset "🌀 Chaos" (which runs 1x C03) against four in-game presets, 2000 games per condition, only C03's cost differing; this time with the FULL real cost table for all 192 cards (the earlier ad-hoc tests defaulted unknown costs to 3, which skewed them). Instrumented simGenRes/simFx to record the turn a player first gains a chaos mine. Result: the mechanism works but win rate does not move. First chaos mine arrives ~0.25-0.4 turns earlier on average (Útočník 6.30->5.95, Mágik 7.08->6.67, Obránce2 7.66->7.43, Kartář 6.96->6.60), while win rate changes by +0.1 / -0.5 / -0.8 / -0.2 points - all inside the noise of about ±1.5 points for a difference of two 2000-game runs. Diagnostic (illegal deck, 3x the legendary instead of 2x Nestabilní vír): the first mine then comes a full ~0.9 turns earlier (6.1 -> 5.3), yet win rate still does not move (+0.5 / +0.3 / -0.2), and the 3-copy deck is slightly worse overall than the legal one. So it is NOT that one legendary copy dilutes the effect: chaos-mine timing is simply not what decides these games. Correction to an earlier claim in this session: I said chaos decks lose 300:0 to aggro because of their slow start. That was an ad-hoc deck with guessed costs. The real Chaos preset wins 42 % vs Útočník and 90 % vs Obránce2; its genuine weak spots are Mágik (~20 %) and Kartář (~13 %), and cheaper ramp does not address them. The price cut is harmless and makes the card feel better, but it is not a chaos fix.
## [2026-09-26] ingest | Reworked the "🌀 Chaos" preset to the user's list plus 2x C44 Daň z chaosu (30 cards, copy limits verified: C03 and C10 are the legendaries at 1x). Simulated against every other preset with the full real cost table. Old vs new against the seven other presets, 2000 games each: Útočník 41.5 -> 70.4, Útočník2 26.3 -> 49.0, Mágik 20.8 -> 87.7, Obránce 47.3 -> 88.6, Obránce2 89.8 -> 97.9, Kartář 13.3 -> 92.6, Sabotér 15.9 -> 91.3 (average 36.4 -> 82.5 %); new beats old head-to-head 87.4 %. It fixes exactly the two matchups the previous test flagged (Mágik, Kartář). Round-robin of all eight presets (1000 games per pair) puts it FIRST by a wide margin: Chaos 82.3, Útočník2 65.8, Kartář 62.9, Obránce2 53.8, Sabotér 52.7, Mágik 35.9, Útočník 29.5, Obránce 17.2. Why that matters beyond the deck builder: in 'own deck' mode the AI opponent is presetDeck() = presetTemplates.random(), so the player now meets this deck in roughly one game in eight. Ablation of the user's addition: the 28-card core with 2x Bouře chaosu instead of Daň averages 64.5 %, with 2x extra Chaotický výbuch 75.9 %, with 2x Daň 82.7 % - so the new core list is the larger share of the jump (+29 points over the old preset) and Daň adds a further ~7-18. That also means Daň z chaosu at 7 damage performs a little better in a real chaos shell than the earlier synthetic test suggested (there it was ~42:58 against extra Chaotický výbuch); its condition always holds against non-chaos opponents. Left as the user specified; reported that swapping Daň for Bouře chaosu would land it at ~64.5 %, level with the current top preset.
## [2026-09-26] ingest | Reinterpretation of the preset round-robin, on information from the user: Útočník2 and the new Chaos are the only two presets he built and playtested by hand; the other six were generated. That turns 'Chaos is overpowered' (it beats the other presets 82 % on average) into 'the generated presets are weak' - and the data agrees: the two hand-built decks are #1 and #2 with a clear gap to everything else. The one matchup between two genuinely tuned decks is Chaos vs Útočník2 at 49:51, i.e. two different archetypes, both properly built, dead even - a GOOD signal for card balance, not a nerf case. The real issue the data points to: in 'own deck' mode the AI draws a random preset, so difficulty swings from the two strong hand-built decks down to Obránce at 17 %. Suggested fix is to rebuild the weak generated presets (Obránce, Útočník, Mágik), e.g. with the deck builder's win-rate optimizer, which is only meaningful now that the simulator's card DB is generated from cards.js.
## [2026-09-26] ingest | deckbuilder.html now ships with every card built in. Until now it had no card data of its own: the catalog was empty until you loaded cards.json by hand, after which the cards lived in localStorage. New tools/regen_deckbuilder_cards.js embeds EMBEDDED_CARDS (all 192, generated from server/game/cards.js with the real in-game descriptions from cs.json) plus a content-hash EMBEDDED_CARDS_VERSION between '<<EMBEDDED_CARDS>>' markers; init() loads them first. Three things had to change around it to make that trustworthy: (1) the in-page converter convertJsonEffect lacked ConvertWallToCastle, so loading cards.json broke Pohlcení hradeb into {t:'?'} - added; and it was checked against tools/regen_sim_db.js card by card - the only difference was that the page stores the decision offer size (pr: picks), which simFx never reads; the generator now emits it too, so both produce identical DBs for all 192 cards. (2) Cards and the effects DB are no longer restored from localStorage: they are derived data, and an old cache (e.g. from an earlier cards.json load) would have silently shadowed the fresh built-in cards - the same staleness class fixed elsewhere today. A manually loaded cards.json now lasts until reload; the deck, art tweaks and globals are still remembered. (3) init() read localStorage BEFORE loading any cards, and localStorage throws in data: URLs, private windows and with storage blocked - which killed initialisation entirely (found because the IDE preview serves local files as data: URLs). Cards now load first and both restore and save are wrapped. Descriptions render through a small fmtDesc (HTML-escaped, **bold** -> <b>, newline -> <br>); before, the raw text went straight into innerHTML, so the game texts' markup would have shown literally. Verified in the browser on a fresh load with no injected data: source 'vestavěné karty (192, verze 7a035e5db4)', 192 tiles, the new cards and the Déšť šípů rename present, no unconverted effects, 32 descriptions with bold, 29 with line breaks, 0 with literal asterisks. Art images are still loaded separately (Nahrát obrázky), since embedding ~190 PNGs would add tens of MB.
## [2026-09-26] ingest | deckbuilder.html looked for art_C45.png although the game uses art_chaoticka_sipka.png. Cause: ART_MAP (card id -> drawable) is yet another hand-maintained copy, last regenerated before today's two new cards, and for a missing id the page falls back to 'art_' + id, a file that never exists. Both C44 (art_dan_z_chaosu) and C45 (art_chaoticka_sipka) were missing; the other 190 entries matched CardPresentation.kt exactly. Folded ART_MAP into tools/regen_deckbuilder_cards.js, so it is regenerated from CardPresentation.kt together with the embedded cards and cannot fall behind again; the tool reports any card without art. Verified: 192 entries, every referenced file exists under res/drawable, and on a fresh page load every card resolves an artRes (C45 -> art_chaoticka_sipka).
## [2026-09-26] ingest | listBiasY set from user tuning in the designer: C10 Chaotický drak -0.40, "114" Chaotický mudrc -0.55. Deck-list thumbnail overrides only (the right-hand deck list in the in-game deck builder, and the roguelike deck panel, which shares DeckCardRow); both cards keep artBiasY -1.00 for the card illustration itself. Built.
## [2026-09-26] ingest | listBiasY (deck-list thumbnails) set on 11 more cards from designer tuning: C45 Chaotická šipka 0.40, C44 Daň z chaosu 0.25, 078 Upíří drak -0.60, 052 Démon -0.75, L01 Temný mág -0.80, 097 Obnova království -0.40, 096 Nedobytná pevnost 0.10, 060 Chrám 0.10, 128 Archmág -0.35, C33 Krádež identity -0.40, C30 Chrám chaosu 0.10. None had an override before, so all were appended. Added tools/set_list_bias.py for this recurring task: 'python tools/set_list_bias.py C45=0.40 C44=0.25 ...' finds the card's CardPres(...) call with a paren scanner that skips string literals (descriptions contain parentheses), then replaces an existing listBiasY or appends one - which matters because the blocks vary in shape (some end in descriptionEn or nameAccusative, L01 spans six lines). Diff reviewed: only listBiasY additions. Built.
## [2026-09-26] ingest | Deck builder scrolling lag, measured and fixed. Root cause found by reading the tile code and confirmed with dumpsys gfxinfo on the user's phone (density 480 = 3x): every catalog tile (CardPreview, shared with the shop) draws three bitmaps through painterResource - art, card frame, rarity overlay. All images live in res/drawable/ with no density qualifier, so Android treats them as mdpi and decodes them UPSCALED by the device density: the 800x1195 frame becomes 2400x3585 (~34 MB) to be drawn into a ~300x420 px tile, and the per-card art (up to 576x576 -> 1728x1728, ~12 MB) is decoded synchronously on the UI thread every time a tile scrolls into view. gfxinfo agreed: 42 slow-UI-thread frames and zero slow bitmap uploads, i.e. the main thread, not the GPU. Fix: new CardBitmapCache.kt - decodes with inScaled=false and an inSampleSize chosen for the tile's pixel size (frame -> 400x597, ~1 MB instead of ~34 MB; art at native resolution, no upscale), off the UI thread (LaunchedEffect + Dispatchers.IO), in a 48 MB LruCache shared by all tiles; rememberCardBitmap() returns the cached bitmap immediately on a hit and null for one frame on a miss. CardPreview now draws art/frame/overlay from it with the same ContentScale/alignment/artModifier, so framing is unchanged (checked on a device screenshot). Also parseCardDesc is remembered per description instead of re-parsed on every recomposition. Measured with an identical automated fling sequence (6 up + 6 down, adb input swipe): before 197 frames rendered, 24.9 % janky, p90 48 ms / p95 65 ms / p99 105 ms; after, cold cache 465 frames, 12.9 % janky, p90 34 / p95 46 / p99 117 ms; after, warm cache 694 frames, 9.1 % janky, p90 24 / p95 28 / p99 44 ms. The frame count matters as much as the percentages: the same swipes now produce 2.4-3.5x more frames because the UI thread keeps up. Remaining: ~60 slow-UI-thread frames still occur, now spread over 3x more frames - the next suspect is tile composition itself (the cost label is drawn as five stacked Text layouts for its outline). Not changed yet.
## [2026-09-26] ui | Deck builder right panel: "Složení balíčku" and "Mana křivka" redesigned for legibility (user: too small, ugly, unreadable). The block now sits on its own dark panel (black 50 %, gold 1 dp border, rounded 8 dp) with a gold divider between the two halves, so it no longer blends into the stone texture. Both halves get a gold uppercase header (9 sp bold, shared `StatsHeader`); the composition header uses the existing `dbComposition` string. Composition: 2x2 grid, resource icon 15 dp + count 13 sp bold white (muted when 0), under it a 5 dp bar in the full resource colour showing the share of the deck. Mana curve: 60 dp chart, bars share the height left after the count label (weights, so labels never overlap bars), card count above every non-empty bar, axis labels 8 sp (bright for used costs, muted for empty). Verified on the phone (2340x1080). DeckBuilderScreen.kt only.
## [2026-09-26] release | v0.4.1 (versionCode 8): deck builder stats panel redesign. PROTOCOL_VERSION unchanged (UI-only change).
## [2026-09-27] preset | "🏰 Obránce" replaced with the user's hand-built deck (30 cards, all STONES except 2x 042 Velký kamenolom): 122x2, 129x2, 139x1, D05x2, 092x2, 096x1, 095x3, 061x2, 089x2, 059x2, 084x2, 086x2, 087x2, 090x2, 097x1, 042x2. Verified all ids exist and copy limits hold (legendaries 096/097/139 x1, 095 is COMMON x3). GameViewModel.kt only; deckbuilder.html has no fixed Obránce list (its archetypes are generated), so nothing to regenerate there. Built; not simulated.
## [2026-09-27] sim | New "🏰 Obránce" measured in deckbuilder.html (presets taken from GameViewModel.kt, embedded card data, C03 at 3). Against the other 7 presets, 2000 games each: new 62.7 % avg vs old 16.9 % (+45.8). Per opponent new/old: Útočník 74.2/61.6, Útočník2 64.9/32.3, Mágik 68.3/6.3, Obránce2 46.0/0.7, Kartář 58.6/2.5, Sabotér 69.5/2.5, Chaos 57.6/12.4. With sides swapped (Obránce as B) 62.2 % avg, so no first-player artefact. Head-to-head new vs old 95.7 %. Round robin, 800 games per ordered pair: Chaos 75.8, Obránce 62.2, Útočník2 60.7, Kartář 55.5, Obránce2 46.8, Sabotér 43.7, Mágik 28.0, Útočník 27.2. Games vs Útočník run long (41.9 turns avg, 28/2000 draws). The three hand-built decks are now the top three; Mágik and Útočník (both generated) are the weak ones.
## [2026-09-27] sim | Win target 100 vs 70 (what-if, nothing changed in the game). deckbuilder.html patched at runtime only: simWin uses a variable target and simAI's "close to win" threshold follows it (target - 20, as AiEngine does); castle cap stays 100, so 100 is reachable. Round robin of the 8 presets, 1000 games per ordered pair. At 70 -> 100: Chaos 75.7 -> 81.2, Obránce 62.2 -> 69.8, Útočník2 61.1 -> 63.0, Kartář 55.2 -> 50.0, Obránce2 46.8 -> 44.6, Sabotér 44.2 -> 40.5, Útočník 27.0 -> 28.1, Mágik 27.8 -> 22.7. Games 37.7 -> 41.6 turns, draws 0.6 -> 1.2 %, wins by building 37.7 -> 23.1 % of all wins. Chaos wins 99 % by destruction either way. The builder Obránce still wins by building (84 % of its wins at 100, 97 % at 70), but 16 % of its wins at 100 come from out-lasting (decks empty, higher castle) and games vs it run 34 -> 45 turns. The mid decks that mix building and attack (Kartář, Sabotér, Mágik) lose most: their build finish becomes out of reach. Caveat: the sim has no "build to win" lethal check (AiEngine has one at line ~399), same at both targets.
## [2026-09-27] sim | Why the builder Obránce feels hard to counter at target 70. Constructed starts at castle 35, so a build win needs +35. Measured which card lands the winning build (new Obránce vs 7 presets, 2000 games each): 139 Pohlcení hradeb finishes 57.2 % of its build wins, jumping on average from castle 46 by +42.8 (whole wall into castle, wall cap 50). Obnova království (+25) finishes only 2.4 %, Pevnost 10.4 %, Zednická rota 7.2 %, Velká oprava 6.7 %. Variants of the Obránce avg win rate (1500 games per opponent): today 62.4 %; Pohlcení converts half the wall (wall -> 0) 52.3 %; Pohlcení capped at +20 51.2 %; capped at +15 48.4 %; without Pohlcení (3rd Velká oprava) 44.6 %; target 85 with Pohlcení unchanged 70.5 % (higher target makes this deck STRONGER: rival builders drop out, one Pohlcení still covers most of the gap). vs Chaos: today 58 %, half 26 %, target 85 40 %. Nothing changed in the game; sim patched at runtime only.
## [2026-09-27] sim | Win target x wall cap what-if (runtime patch of deckbuilder.html only: simWin target, BuildWall cap, AI wall-room cap, AI close-to-win = target-20; optional Pohlcení = half the wall). Round robin, 600 games per ordered pair (8400 games per deck). Obránce / Chaos / spread best-worst / turns / build-win share / Pohlcení share of build wins:
A today 70/50: 62.6 / 75.4 / 48.1 / 37.6 / 37.6 % / 27.7 %
B 75/30 (user's idea): 59.2 / 81.0 / 57.5 / 39.4 / 33.3 % / 21.3 %
C 70/30: 55.9 / 79.5 / 52.2 / 38.0 / 36.7 % / 18.1 %
D 75/50: 67.1 / 76.9 / 52.2 / 38.9 / 34.2 % / 38.1 %
E 75/40: 66.1 / 78.2 / 54.2 / 38.9 / 34.1 % / 32.0 %
F 70/50 + Pohlcení half: 53.4 / 80.4 / 52.7 / 38.1 / 36.8 % / 13.0 %
G 75/30 + Pohlcení half: 47.3 / 83.3 / 58.8 / 40.1 / 31.7 % / 8.1 %
Findings: B lowers Obránce only 3.4 pts (Pohlcení max +30 from avg castle 46 still reaches 75) but makes every wall weaker, so pure aggression gains (Chaos +5.6, Útočník2 +2.1) and the gap between presets widens. Raising the target alone (D, E) strengthens Obránce again. Every variant that weakens Obránce strengthens Chaos (Obránce is its main counter) - Chaos at 75-83 % is the real outlier.
## [2026-09-27] sim | Same what-if restricted to the 3 hand-built presets (Chaos, Obránce, Útočník2), 3000 games per pair, sides alternated. Overall win % Chaos / Obránce / Útočník2 (pairs Ch-Ob, Ch-Ú2, Ob-Ú2 from the first deck's view): today 70/50: 44.5 / 62.3 / 43.2 (41.4, 47.5, 66.1); 75/30: 61.4 / 42.2 / 46.4 (73.4, 49.4, 57.7); 70/50 + Pohlcení half: 60.5 / 43.5 / 46.0 (72.6, 48.4, 59.5); 75/30 + half: 69.2 / 27.1 / 53.7. Grid target {70,72,75,78} x wall cap {35,40,45}, sorted by max deviation from 50 %: 75/45 50.0 / 54.6 / 45.5 (dev 4.6, Ch-Ob 50.7), 75/40 52.7 / 52.1 / 45.2 (4.8), 72/40 (6.0), 75/35 (6.4) ... 78/x worst (11-12, Útočník2 drops to 38). Among the top decks the wall cap matters more than in the full pool: lower walls let Chaos through, so 75/30 and the Pohlcení nerf both overshoot (Chaos beats Obránce 73 %). Obránce vs Útočník2 stays ~60-66 % for Obránce in every rule set -> deck/card level, not rules. Note this contradicts the 8-preset pool for 75/40 (there Obránce rose to 66 % from beating the weak hybrids).
## [2026-09-27] sim | Top-3 presets at target 100 / wall cap 50 (3000 games per pair): Chaos 62.3 / Obránce 40.5 / Útočník2 47.2 %; Chaos-Obránce 76.5 : 23.5, Obránce-Útočník2 57.6 : 42.4, Chaos-Útočník2 48.0 : 52.0; 42.8 turns (today 34.3); build wins 32.5 % of all wins, of those 60.8 % finished by Pohlcení hradeb. Rerun of today 70/50 for comparison: 46.2 / 61.9 / 41.8. Opposite of the 8-preset pool, where 100 raised Obránce to 69.8 % by beating the weak hybrids.
## [2026-09-27] ui | In-game log shows the card's cost and status badges. LogEntry.CardEvent got `paidCost: Int?` (what was actually paid; X value for X-cost cards) and `asCombo` (own combo or made combo by the previous card's NextCardIsCombo). GameViewModel fills both for player and AI plays (nextCardIsCombo is read before it is reset); other actions and online entries leave the defaults, so they show the printed cost (`effectiveCost`, or "X"). GameLog.kt row 2 is now: cost chip (resource icon + number, border in resource colour, green = discounted, red = more expensive, "X=n" for X cards) · card name · badges like on the hand card: hammer = generated, ⚡ = combo, skull = has a discard effect. Built; not checked on the device (phone disconnected).
## [2026-09-27] ui | Log row redesign after phone screenshot (the cost chip in the name row was tall and bulky, badges looked scattered). Cost is now a round badge in the top-left corner of the card thumbnail, like on the card: filled with the resource colour (gradient to dark), black outline, bold number trimmed to the glyph (green/red for discount/markup, "X" or "X6" pill for X cards). Thumbnail 27x36 -> 30x40 dp inside a 36x44 box so the badge overhangs. Badges (hammer / ⚡ / skull) moved to the top row next to the turn marker, 14 dp boxes with 9 dp icons. The name row is just the name again. Built and installed; not yet seen on the device (phone locked).
## [2026-09-27] ui | Log row tweak per user: badges (hammer / ⚡ / skull) moved from the top row right next to the card name; card description brighter and bigger (card text colour DDD0B0 at 88 %, 7 -> 8 sp, line height 9 -> 10 sp).
## [2026-09-27] ui | Log turn marker made prominent: "T5" is now a label - 9 sp bold, light text (TextPrimary 90 %), dark background, gold 1 dp border, rounded 4 dp (was 7 sp muted at 50 %).
## [2026-09-27] ui | Log turn marker: box removed per user, kept only the emphasis (9 sp bold, TextPrimary 90 %).
## [2026-09-27] ui | Passive abilities at game start are logged with what they do. Before: one hard-coded Czech line "🤖 AI dostala schopnosti: <icon title, …>" (quick game only, AI only, no description). Now `logStartAbilities()` in GameViewModel adds one SystemEvent per ability, AI first then the player's active ones: "🤖 Soupeř: 🏗️ **Stavební posila** – Do balíčku se přidají 2 náhodné stavební karty." / "🛡️ Ty: …", localized title + description (new keys logAbilityAi, logAbilityPlayer in cs/en + LanguagePack fallback). Called from restartGame and startCampaignBattle (campaign AI has no random passives, so there only the player's show). Also fixed the stale "Pevný hrad" description: win target rises 70 -> 75, not 60 -> 65 (cs.json, en.json, PassiveAbility.kt fallback; game and server already used 75), and the matching stale JSDoc in server/game/engine.js. Built and installed; not seen on the device yet.
## [2026-09-27] ui | Passive abilities in the log redone without emoji (user: use our icons, the opponent's actual icon). New `LogEntry.AbilityEvent(ability, actorName, isMe, ownerAvatar)` drawn by `LogAbilityRow` in GameLog.kt in the same layout as a card row: left a 30x40 tile with the ability's own drawable (`PassiveAbility.iconRes`, same as the profile screen) and the owner's avatar as an 18 dp circle in the top-left corner (teal border = player, crimson = opponent); right "<name> · pasivní schopnost", ability title in gold, description in card-text colour. Owner avatar: player = profile avatar; campaign opponent = portrait (`cardArt`, e.g. bazina_zaba - swamp avatars are emoji), otherwise the same random enemy icon as the top bar. For that the random enemy avatar moved from GameScreen (`remember { randomEnemyAvatar() }`) into GameViewModel (`randomOpponentAvatar`, re-rolled in restartGame and startArenaBattle), so top bar and log always agree. `avatarDrawableRes` (CampaignLocationScreen) made internal for reuse; avatars it cannot resolve fall back to enemy_icon_1 / player_icon_1. Actor name translation shared by card and ability rows (`logActorLabel`). Removed the emoji strings logAbilityAi/logAbilityPlayer; new key logVerbAbility (cs "pasivní schopnost", en "passive ability"). Built and installed; not seen on the device (phone locked).
## [2026-09-27] sound | Chaotický výbuch (C05) has its own play sound: res/raw/chaoticky_vybuch.wav (1.69 s, 48 kHz stereo 16 bit, peak -1.3 dBFS, RMS -18.9 dBFS - in line with the other card sounds, -13.6..-22.8 RMS, so not normalised). Recorded by the user playing it on the PC and capturing the output via WASAPI loopback (PyAudioWPatch; the soundcard library crashes on Python 3.13), trimmed to the sound with 0.15 s before and 0.3 s tail. Wired via soundResId in CardPresentation.kt.
## [2026-09-27] sound | Přímý zásah (022) has its own play sound: res/raw/primy_zasah.wav (1.51 s, 48 kHz, mono content in stereo, 16 bit). Recorded from the PC output like chaoticky_vybuch: ~0.55 s of quiet crackle, then a sharp double hit at 0.64-0.78 s, short tail. Raised +3.2 dB to peak -0.5 dBFS (RMS -26.4 -> -23.3, close to arrow_hit -22.8; more would clip). Start not trimmed. Wired via soundResId in CardPresentation.kt.
## [2026-09-27] sound | primy_zasah.wav trimmed (user: too long, AI plays the next card ~1 s later - delay(1000L) - before the sound ends). Re-cut from the original recording: starts 15 ms before the main hit (first sample over -8 dBFS, at 0.649 s; the crackle before it is gone), ends where 20 ms RMS drops below -45 dBFS, 5 ms fade-in, 120 ms fade-out. 1.51 s -> 0.47 s, hit right on play; same +3.2 dB gain, RMS now -18.3 dBFS (the quiet crackle no longer drags the average down).
## [2026-09-27] sound | chaoticky_vybuch.wav shortened (same AI pacing issue): re-cut from the original recording from where 20 ms RMS first exceeds -40 dBFS (0.18 s), 0.95 s long, 30 ms fade-in, 250 ms fade-out; peak of the swell now at 0.40 s. 1.69 -> 0.95 s, peak -1.3 dBFS, RMS -16.4 dBFS.
## [2026-09-27] sound | Ostřelovač (026) has its own play sound: res/raw/ostrelovac.wav, recorded from the PC output. Sharp hit with a long rumbling decay (2.19 s raw, plus a click at ~2.0 s from the end of playback). Cut 5 ms before the onset, 0.80 s long, 3 ms fade-in, 300 ms fade-out, gain to peak -0.5 dBFS (+2.7 dB), RMS -19.9 dBFS. Wired via soundResId in CardPresentation.kt. Card sounds so far all stay under 1 s so they end before the AI's next card (~1 s, delay(1000L)).
## [2026-09-27] sound | ostrelovac.wav +40 % louder per user (x1.4 amplitude, +2.9 dB): re-cut from the original recording, gain x1.4 on top of the -0.5 dBFS normalisation, then a soft tanh limiter (knee -4 dBFS, ceiling -0.3 dBFS) so the hit peaks do not hard-clip; the limiter touches 1.1 % of samples (~9 ms). RMS -19.9 -> -17.0 dBFS, peak -0.4 dBFS, length unchanged 0.80 s.
## [2026-09-27] sound | Goblin (046) has its own play sound: res/raw/goblin.wav, recorded from the PC output. A voice: a rising squawk (0.05-0.3 s) then four "he-he" laugh pulses (0.47-1.1 s), fading out by 1.75 s; recorded quietly (peak -13.8, RMS -33.1 dBFS). Cut from the onset to 1.17 s (1.12 s long, 5 ms fade-in, 120 ms fade-out) - the one card sound slightly over 1 s, shorter would cut the last laugh; +13.3 dB to peak -0.5 dBFS, RMS -17.1 dBFS. Wired via soundResId in CardPresentation.kt.
## [2026-09-27] sound | Plamenomet (053) and Spálená knihovna (C19) got their own play sounds from one recording (the user played it twice by mistake; the two copies correlate 1.000, only the first was used). The sound has two ~1.6 s parts separated by silence (-93 dB at 1.61 s); per user part 1 = res/raw/plamenomet.wav, part 2 = res/raw/spalena_knihovna.wav. Both cut from their onset to 1.00 s (5 ms fade-in, 250 ms fade-out) to finish before the AI's next card, and set to RMS -16 dBFS like the other card sounds (-1.7 / -2.5 dB): plamenomet peak -7.3, RMS -17.5 dBFS; spalena_knihovna peak -8.1, RMS -16.2 dBFS. Wired via soundResId in CardPresentation.kt.
## [2026-09-27] sound | Válečný sekyrník (017) has its own play sound: res/raw/valecny_sekyrnik.wav, recorded from the PC output. Two hits in quick succession (0.23 s and 0.39 s after a low swell) with a deep ringing decay. Already short and at card level (peak -0.7 dBFS), so only trimmed to the audible part (5 ms before onset to 20 ms after the last sample over -45 dBFS, 5 ms fade-in, 100 ms fade-out): 1.33 -> 0.87 s, RMS -15.6 dBFS, no gain change. Wired via soundResId in CardPresentation.kt.
## [2026-09-27] sound | The generic "pop" for resource cards is gone. Cards without their own sound whose effects are only resources / cards to deck / draw (auto-detected CardSound.RESOURCE, e.g. Rychlá magie, Tržiště) used SoundManager.playResource() = a synthesized 660 Hz 90 ms tone. Now it plays res/raw/card_resource.wav through SoundPool (loaded with the other base sounds, volume sfx(0.70f) like build); the tone stays only as a fallback if the file failed to load. Sound recorded from the PC output: a swelling shimmer/rustle with repeating falling sweeps, peak around 0.45 s; recorded very quietly (peak -15.6 dBFS) -> +14.6 dB to peak -1.0 dBFS, cut from onset to 1.00 s (5 ms fade-in, 250 ms fade-out), RMS -15.2 dBFS. The other fallbacks are unchanged: CARD_PLAY uses card_play.mp3, ATTACK card_attack(_2).mp3, BUILD build.mp3.
## [2026-09-27] sound | Two more generic attack sounds added by the user: card_attack_3.mp3 (0.91 s, audible 0.03-0.74 s, peak -1.6, RMS -20.8 dBFS) and card_attack_4.mp3 (1.63 s, audible 0.05-1.14 s, peak -1.5, RMS -19.6 dBFS) - in line with card_attack (RMS -19.1) and card_attack_2 (-26.7), used as is. SoundManager loads them into SoundPool and playAttack() now picks randomly from all loaded card_attack…card_attack_4 (was a coin flip between the first two). Used by attack cards without their own sound.
## [2026-09-27] i18n | English card descriptions unified - 63 of 192 in en.json, names untouched. Rules now in wiki/systems/localization.md (English card text style): +1 Stone instead of "refund 1 Stone" (002, 010, 009 - the effect is plain AddResource), mines as "+N <X> mine(s)" without "Permanently", one castle-damage wording "Castle damage −N" / "Attack for N", "+N Magic" order everywhere, "opponent loses N <X>", conditions "If you have …, walls +11" (not "build +11"), manual mid-sentence line breaks removed (17 cards). Accuracy fixes checked against cards.js: 092 you choose 1 of the top 4 (DecisionDrawFromDeck), C13-C16 block only the destroyed mine's type (BlockMine per type), 055 the <5-walls bonus is castle damage to the opponent. Czech texts not changed.
## [2026-09-27] i18n | English card descriptions that did not fit the 4-line card text (user: Chaotic Conversion cut off) shortened. The longest Czech text is 77 chars and fits; English was up to 92, and bold upper-case keywords take extra width. Now at most 71 visible chars: C35 92->58 ("Converts 1 of your MAGIC MINES into a CHAOS MINE (min. 1)."), C44 79->60, C16 78->66, C39 77->59, 128 76->71, L01 74->70, C36 74->65, C34 73->55, 109/112/113/114 72-71 -> 64-63 ("…from the game, 2 cheaper."). Main menu button in English "DECK" -> "DECKBUILDER" (buildDeck; same length as MULTIPLAYER next to it; the screen title stays "DECK BUILDER"). en.json only.
## [2026-09-27] i18n | Czech card descriptions unified (61 cards) to the rules already used by most cards; same change in the built-in fallback texts in CardPresentation.kt (checked: all 192 identical to cs.json) and deckbuilder.html regenerated. Resource word first ("kámen +1" not "vrátí 1 kámen", "útok +2" not "+2 útoku", "získej +3 magie" -> "magie +3"); one castle-damage phrase "poškodí hrad −N" (was "udeř hrad za", "Přímý zásah hradu za", "Poškodí hrad o 5", "Soupeř −10 hrad"); "hradby +11" / "hrad +9" instead of "postav +11" / "oprav hrad o 9"; castle conditions "Pokud máš <40 hradu"; build pairs with a comma ("Hradby +5, hrad +4"; fixed "Hradba" and capital "Hrad" in 096); mines always "důl útoku / magie / kamene" (was "útočný výcvik", "útočný důl", "kamenný důl") and sabotage blocks only that mine ("Zablokuj ho"); steals without "od soupeře"/"soupeři"; grammar "3 kameny", "4 kameny"; "Toto kolo" with "kartu **TYP**"; "Rozhodnutí:" followed by a capital letter; discard effects word-first ("hradby −4"). Chaotická přeměna shortened like the English one (77 -> 55). English follow-ups (27 cards) so both languages say the same: no "gain" before "+N", castle conditions "If you have <40 castle", build pairs with a comma, steals without "from the opponent", discard effects "walls −4", Alchemist's Choice "+4 Magic, Attack, Stone or Chaos", War Drums shortened to 66 chars. Longest description now 75 (cs) / 71 (en).
## [2026-09-28] ingest | New page wiki/proposals.md for agreed-but-not-scheduled ideas (added to index). First entry: dual-colour cards - two cost resources, paid entirely with the one the player has more of, deterministic tie-break (recommended: the card's primary resource). Open decisions recorded (tie-break, which type the card counts as for type-matters effects, balance +1 cost, auto-payment side effects, no X-cost duals), implementation scope (costType: 102 refs in 17 Kotlin files, 35 in the server), PROTOCOL_VERSION bump needed, suggested pilot of 4-6 cards via the simulator. Nothing implemented.
## [2026-09-28] preset | "🕵️ Sabotér" replaced with the user's hand-built deck (30 cards): 116x1, 037x2, C29x1, 046x2, C22x2, C35x2, 084x2, 086x2, 087x2, 074x2, 022x2, 026x2, 016x2, 071x2, C31x2, C19x2. Verified ids exist and copy limits hold. GameViewModel.kt only (deckbuilder.html has no fixed Sabotér list). Built; not simulated.
## [2026-09-28] sim | New "🕵️ Sabotér" measured in deckbuilder.html (presets from GameViewModel.kt; sim knows all its effects: CM, AddD, CNP, BurnC). vs the other 7 presets, 2000 games each: new 52.2 % avg vs old 43.7 % (+8.5); head-to-head new vs old 95.3 %. Very polarised - new/old per opponent: Mágik 96.7/91.8, Kartář 88.4/17.1, Obránce2 73.3/22.7, Útočník 35.3/87.2, Útočník2 35.5/46.7, Obránce 26.1/31.7, Chaos 9.9/8.6. Against the three hand-built top decks only ~24 % avg. Games vs the slow decks run long (57 turns vs Mágik/Kartář/Obránce2). Round robin, 700 games per ordered pair: Chaos 75.8, Obránce 63.1, Útočník2 61.7, Sabotér 51.9, Kartář 45.1, Obránce2 40.6, Útočník 34.6, Mágik 27.2.
## [2026-09-28] sim | Deck search for a very strong deck (deckbuilder.html, runtime only). Hill climbing from the 4 hand-built presets (Chaos, Obránce, Útočník2, new Sabotér): each step swaps 1-2 card copies (30 cards, rarity copy limits, placeholders C37/C38/134 excluded), fitness = win % vs all 8 presets with Chaos/Obránce/Útočník2 weighted x2, 120 games per opponent, current deck re-measured every 25 steps against lucky noise; 350 steps per seed (~3 min total). Validated on fresh games (1500 per opponent). Best = deck A from the Chaos seed: 95.1 % avg vs the 8 presets (Útočník 93.2, Útočník2 94.6, Mágik 100, Obránce 90.5, Obránce2 96.8, Kartář 98.9, Sabotér 98.5, Chaos 87.9); beats the other search results 60-82 %; wins 59 % by destruction, 41 % by building, ~29 turns. Deck A: C25x2, 011, 117x2, C24, C42, C02, C29, C30, 100x2, 092, 064x2, 083, 063x2, 085, 139, C22, C35x2, C44x2, C11, C08, C05x2, L01. Other seeds converged on the same core: Pohlcení hradeb + Krvavý úder + big heals (Zázrak chaosu, Královská obnova) + walls (Věž strážní, Pevnost). Caveat: tuned against these 8 presets and the sim AI, not humans; uses 5 legendaries.
## [2026-09-28] preset | Search result deck A added as test preset "🌀 AI Chaos" (after Chaos in GameViewModel.kt, 30 cards, name not localized - same in cs/en like "🌀 Chaos").
## [2026-09-28] sim | Aggressive deck search (deckbuilder.html, runtime only). Constraint: only Attack- or Magic-cost cards (no Stone/Chaos, no X-cost, no placeholders), at least 18 Attack cards; opponents = the 9 presets incl. AI Chaos, weighted x2 for Chaos/AI Chaos/Obránce/Útočník2. Seeds Útočník (fitness 30.7 -> 60.3) and Útočník2 with its 4 Stone cards swapped for Ogr/Silný úder (31.3 -> 62.2), then a second 450-step round from the latter (-> 68.3). Validated on fresh games (700 per opponent): 70.3 % avg vs the 9 presets, 99 % of wins by destroying the castle; Útočník 79.4, Útočník2 62.3, Mágik 55.9, Obránce 73.6, Obránce2 94.1, Kartář 79.9, Sabotér 92.3, Chaos 61.4, AI Chaos 33.9. Deck: 004x2, 037x2, C42, 038, 069, 043, 076, 099x2, 130, 022x2, 098x2, 006x2, 053, 104, 007, 017, 054x2, 023, 100x2, 021, 078, 051 (19 Attack + 11 Magic; legendaries Klon, Upíří drak, Drak). Not added to the game.
## [2026-09-28] preset | Aggressive search result added as test preset "⚔️ AI Útočník" (after AI Chaos in GameViewModel.kt, 30 cards; name same in cs/en).
## [2026-09-28] sim | User challenged card choices in AI Útočník; single-swap tests on it (900-2000 games per opponent, noise ~±0.5 pts): Vojenská základna -> 2nd Výcvikové centrum +1.2..+3.1 (h2h 52:48; also dominated on paper: same +2 Attack mines, 1 cheaper, no wasted Stone mine); Silný úder -> Ogr/Ostřelovač/Zoufalý žold ~0, -> Poslední výpad +0.4..0.7 (noise); Rabování -> Zoufalý žold -4.7; one Magie -> Ostřelovač -2.9; Dvojitý agent -> Ostřelovač -2.4. A hand-reasoned rebuild (10 Magic + 20 Attack, Ogr/Poslední výpad/Ostřelovač/Zoufalý žold instead of Dělostřelectvo/Plamenomet/Dvojitý agent/Silný úder/…) measured 59.4 % vs 70.4 % (h2h 35:65). Known sim inaccuracies found while checking: (1) simAI discards only when stuck (hand full / nothing playable / deck empty) - it never discards on purpose for a discard effect, unlike AiEngine's deliberate discard (bestDeliberateDiscard), so discard-value cards (Zoufalý žold, Zapomenutá poznámka, Osudová mince) are undervalued; (2) no "build to win" lethal check (AiEngine has one); (3) Decision cards auto-resolved; (4) AI vs AI, not human play. Conditions use the pre-payment resources like the game (Ostřelovač fine), negative AddResource clamps at 0 (Rabování fine).
## [2026-09-28] sim+preset | (1) deckbuilder.html simAI now does deliberate discard - 1:1 port of AiEngine.discardValueNow / keepValue / bestDeliberateDiscard (DrawCard value by hand size, AddResource 3 + a/2, others sde()), called like in the game: when nothing is affordable (before the full-hand discard) and before playing the best card unless it is lethal (score >= 1000). Checked: the port is active and the sim AI discards on purpose. Finding: neither the sim nor the game AI ever discards Zoufalý žold (keep 7 = attack 5 score 9 - cost 2 vs discard +3 Attack = 4); its real use - discard for +3 Attack to afford an expensive card in the same turn - is modelled by neither AI, so its value cannot be measured in the sim. (2) "⚔️ AI Útočník": Vojenská základna -> 2nd Výcvikové centrum (same +2 Attack mines, 1 cheaper, no wasted Stone mine), Silný úder -> Poslední výpad (10 for 3 vs 11 for 4). Measured with the fixed sim (1500 games per opponent): 70.3 -> 72.4 % avg over the 9 presets, better against every one (Útočník2 61.5 -> 66.0, AI Chaos 35.9 -> 39.9), head-to-head new vs old 52.2 %.
## [2026-09-28] ai | New AI rule "discard to afford" (AiEngine.discardToAfford, before bestDeliberateDiscard): a card whose discard adds resources (Zoufalý žold +3 Attack, Osudová mince +2 Chaos) is discarded when that makes an unaffordable card playable this turn and score(that card) − keepValue(discarded) beats the best current play (or 0). Lethal enablers always pass (score ≥ 1000). Unit test app/src/test/.../AiDiscardToAffordTest.kt (3 cases, pass; verified it fails without the change). Same rule ported to the deckbuilder.html simulator. Effect: with Žold in AI Útočník the AI now discards it 47× and plays it 203× in 500 games vs Chaos (before: never discarded). Re-measured Žold in AI Útočník with the new AI (1500 games per opponent, 9 presets): Rabování -> Žold −3.0, Válečný sekyrník -> Žold −1.1, both -> 2× Žold −4.4 - Rabování (free, combo, its −2 Stone costs nothing in a no-Stone deck) stays the better card here; AI Útočník unchanged. No preset contains Žold/Osudová mince, so preset results are unaffected. wiki/systems/ai.md updated.
## [2026-09-28] ai+preset | User pointed out that discarding Zoufalý žold (+3 Attack, turn continues) beats Rabování (+2). Confirmed: with the AI forced to discard Žold whenever possible, Žold replacing Rabování was +2.1 and replacing Válečný sekyrník +3.5 (the earlier −3.0 measured how the AI misplays it: score() gives every attack a flat base, so "attack 5 for 2" ≈ 7 beat "+3 Attack" ≈ 4). New AI rule AiEngine.discardForResources (+ sim port): discard a resource-gaining card when another card of that resource is in hand; tested two policies in the sim (always discard vs only when the resource will be spent) - equal within noise, the second chosen. Unit test added (4 tests pass). With the new AI: AI Útočník with 2× Žold instead of Rabování + Válečný sekyrník = 76.1 vs 72.3 % avg over the other 9 presets, better against every one, head-to-head 58.7 %; preset updated.
## [2026-09-29] ingest | Campaign screens: the back button jumped 12 dp right when going from location select (CampaignMapScreen, padding 16.dp) to the location detail (CampaignLocationScreen, padding start = 28.dp - introduced in 22ce5c0, both were 16.dp before). Both now use Modifier.padding(16.dp); size, font and colour were already identical. New background bg_campaign.png (1700x925, painted stone frame around a dark centre) on all three campaign screens: location select, location detail and the result screen (victory + defeat, previously bg_game). ContentScale.FillBounds instead of Crop, because Crop trims top/bottom on displays wider than 1.84:1 and the frame would fall off-screen. Result screen overlay lowered 0xCC -> 0x40 to match the other two - 0xCC was there for the bright bg_game and would have hidden the new art. Compiled, not seen on a device.
## [2026-09-29] ingest | castle_player_4 ("Tábor psanců") removed from player-selectable castle skins - it is the goblin location's campaign castle (CampaignData.kt loc_goblins .map { it.copy(aiCastleSkin = "castle_player_4") }). Removed from ProfileScreen CASTLE_SKINS (label branch + castleOutlawCamp string dropped from AppStrings, LanguagePack, cs.json, en.json - AppStrings is map-delegated, so a key must go from all of them together), from RANDOM_OPPONENT_CASTLE_SKIN_IDS in GameBattlefield (its own doc says campaign skins do not belong there, so random non-campaign and roguelike opponents could roll the goblin camp), and from the server's KNOWN_CASTLE_SKINS whitelist (falls back to castle_player; needs a server deploy). castleSkinDrawable keeps the mapping, the campaign still renders it. PlayerProfileManager.loadFromPrefs gained migrate(): a saved castleSkin of castle_player_4 is replaced with castle_player on load. Compiled, not run.
## [2026-09-29] ui | Campaign location picker (CampaignMapScreen) re-laid out per user: content now sits inside the stone frame painted in bg_campaign.png - insets as fractions of the screen because the background is FillBounds (measured: sides ~4.5 % of width, top ~6 %, bottom ~7.5 % of height, plus 8-10 dp); top bar with Zpět at the left and KAMPAŇ + hint centred (trophy removed, hint is one line now - campaignPickHint without the line break in cs/en/fallback); all 5 locations in one centred row instead of a LazyRow squeezed into the right two thirds (only 3 were visible). LocationCard keeps its 160x240 dp design (all internal offsets are computed for it) and is scaled as a whole via graphicsLayer; the outer box takes the scaled size and the click. Scale = fit to width/height, capped 0.72-1.1 (0.80 on the 2340x1080 test phone); if even 0.72 does not fit, the row scrolls. Checked on the phone.
## [2026-09-29] ui | Campaign picker tweaks per user: Zpět moved 8 dp right / 6 dp down from the frame's inner edge (now positioned on its own, not in the title row); title block and cards in a Column with SpaceEvenly, so the title sits midway between the top frame and the location cards (card scale now computed from the inner height minus ~60 dp for the title); title "KAMPAŇ" styled like the DARKMAGE logo without a custom font - FontFamily.Serif bold, 28 sp, letterSpacing 5, vertical gold gradient (FFF1C1 -> E8C467 -> B07A2A -> 7A4E1C) and a dark shadow (CampaignTitle). The DARKMAGE logo is an image (logo_darkmage), the project has no custom fonts; Cinzel (Google Fonts, OFL) would match it but needs a download - asked the user. Built and installed; not seen on the device (phone locked).
## [2026-09-29] ui | Campaign title now uses Cinzel Decorative Bold (downloaded with the user's OK from github.com/google/fonts, ofl/cinzeldecorative, 62 kB; SIL OFL 1.1, checked full Czech glyph coverage incl. Ň). Added as res/font/cinzel_decorative_bold.ttf, licence shipped in assets/licenses/CinzelDecorative-OFL.txt (OFL requires it with the bundled font). CampaignTitle: 30 sp, letterSpacing 3, same gold gradient + shadow. First custom font in the project. Checked on the phone: title centred between frame and cards, Zpět clear of the frame.
## [2026-09-29] ui | Campaign picker: (1) static status glow around each location card - green = cleared, amber = unlocked in progress, red = locked (drawStatusGlow: 12 concentric rounded-rect strokes fading outwards, 12 dp spread; no BlurMaskFilter because it only works on the hardware canvas from API 28 and minSdk is 26). Drawn before the card's alpha so locked cards' glow is not dimmed; the scroll row got 12 dp inner horizontal padding (horizontalScroll clips at its width) and the fit scale accounts for it. (2) Title font: user disliked Cinzel Decorative's swashes; rendered a comparison (Cinzel Bold, Marcellus SC, Uncial Antiqua, Cinzel Decorative) on the campaign background, user picked Cinzel Bold. res/font/cinzel.ttf = the unmodified variable font from github.com/google/fonts (ofl/cinzel, 125 kB, full Czech coverage), weight 700 via FontVariation.Settings (instancing a static Bold would be a Modified Version, which OFL forbids to name "Cinzel"); licence assets/licenses/Cinzel-OFL.txt; Cinzel Decorative and its licence removed. Checked on the phone.
## [2026-09-29] ui | Campaign cards rounded + location screen re-laid out like the picker. (1) Location cards: the whole card is clipped to a rounded rect (LOCATION_CORNER 14 dp in design size, via graphicsLayer shape+clip) - the card_frame_* art has sharp corners; the glow's inner radius matches it and grows 1.6x faster than the glow so its outline gets rounder outwards. Zpět moved a bit lower (+16 dp from the frame's inner top). (2) CampaignLocationScreen now uses the same layout: inside the frame (shared campaignInsetX/Top/Bottom and CampaignBackButton in CampaignMapScreen.kt), location name as the Cinzel gold CampaignTitle with description + "defeated / total" under it, opponent cards in one centred horizontally scrolling row, auto-scrolled to the first undefeated opponent (one card before it stays visible). The old left location card was dropped - the header carries the same info. Opponent cards scaled to the same on-screen height as the location cards (map scale for 5 cards x 240/220), rounded corners in the same ratio, status glow green = defeated, amber = next/unlocked, red = locked (drawn before the locked-card alpha). Removed now-unused locationArtRes/locationRarityRes/ClText from CampaignLocationScreen.kt. Built and installed; the location screen not yet seen on the device (phone locked).
## [2026-09-29] ui | Opponent cards were ~1.2 dp wider on screen than location cards (user noticed): the two designs had different aspect ratios (opponent 148x220 = 0.673, location 160x240 = 0.667) and the opponent card is scaled to the location card's height. OPP_CARD_W is now derived from the location ratio (220 x 160/240 = 146.7 dp), so both are 160 x scale wide on screen (checked on the phone: first card spans the same pixels on both screens). Text padding in the opponent card 14 -> 13 dp so the 1.3 dp narrower design does not truncate a description (Goblin Drancovač).
## [2026-09-29] ui | Campaign result screen polish per user: trophy (and the defeat skull) removed - the result is carried by the title; "VÍTĚZSTVÍ!" / "PORÁŽKA" now the Cinzel CampaignTitle at 40 sp with the gold gradient (win) or a new blood-red gradient TitleBlood (loss) - CampaignTitle got optional fontSize/gradient; opponent block centred vertically: round 84 dp portrait from the opponent's card art (cardArt, else avatar via the shared avatarDrawableRes/avatarResId, emoji avatars fall back to enemy_icon_1) with a gold/red ring and coloured shadow, name 18 sp bold with shadow, title in italic gold; the "reward already claimed" box is brighter (bg 85 %), centred, 13 sp with a check icon; first-kill reward heading 13 sp. The file's own AvatarView (a partial copy of the avatar mapping without swamp/mountain opponents) removed. Built and installed; not seen yet (needs a finished battle).
## [2026-09-29] ui | Campaign result screen spacing: content was taller than the space inside the stone frame, so the title touched the top frame and the buttons the bottom one. Now padded by the shared campaign frame insets (+8 dp top/bottom) and slightly denser: title 40 -> 36 sp, portrait 84 -> 64 dp, spacers 14/8/20/26 -> 10/6/14/18 dp, reward box vertical padding 14 -> 10 dp, buttons paddingV 14 -> 12 dp (~280 dp of content in ~295 dp). Installed; waiting for the user's next finished battle to check.
## [2026-09-29] i18n | Play menu buttons renamed per user: ownDeck "VLASTNÍ BALÍČEK" / "OWN DECK" -> "CONSTRUCTED" (both languages), superRandom "SUPER NÁHODNÉ" -> "SUPER NÁHODNÝ MÓD" / "SUPER RANDOM" -> "SUPER RANDOM MODE" (cs.json, en.json, LanguagePack fallback). Only used in PlayMenuScreen; the online/leaderboard super-random labels (mpSuperRandom, lbModeSuperRandom, …) are separate keys and unchanged. Built; not checked on the device (phone disconnected).
## [2026-09-29] release | Version 0.4.2 (versionCode 9), CHANGELOG entry covering everything since 0.4.1 (card sounds, log cost/badges/abilities, presets, AI discard, campaign UI + Cinzel titles + status glow, result titles in all modes, card text unification, menu renames, Pevný hrad description fix). Also: result screens of quick game, arena, online, rogue run end and rogue battle win now use CampaignTitle (gold win / blood loss / new TitleSilver for draw or unknown) instead of trophy/skull/clock/shield icons. PROTOCOL_VERSION unchanged (no protocol or card-data change).
## [2026-09-29] ui | Main menu: tapping the profile picture in the left column opens the profile (same as the PROFIL button, with the menu tap sound). ProfileInfo got an optional onAvatarClick; MenuScreen passes onProfile, PlayMenuScreen (the play sub-menu shows the same column) leaves it null - no profile callback there. Built; not checked on the device (phone disconnected).
## [2026-09-29] ui | Screen titles switched to the Cinzel CampaignTitle (gold gradient + shadow) per user: Settings (26 sp), Shop "packs" (28) and "pack opened" (26), Online MP main "ONLINE" (same dynamic size), "ONLINE MULTIPLAYER" (26), "opponent found" (28, was green), connection error (24, TitleBlood), Leaderboard (22), Arena draft header (20) and arena ended (26, TitleBlood, skull removed). In-game dialog headings (mulligan, Decision overlay, limit change, leave/surrender confirm) left as they were. Built; not checked on the device (phone disconnected).
## [2026-09-29] ui | Online lobby: the big "LOBBY" word under "ONLINE" was still the default font (missed in the title pass) - now CampaignTitle too, same size as before (centerW x 0.115). Checked on the phone.
## [2026-09-29] ui | In-game dialog headings switched to the Cinzel CampaignTitle too: mulligan (26 sp; shared by offline and online), Decision overlay title (26), hand-limit change (24), lost cards (20), game log dialog (20), leave-game / surrender confirmations and the online in-game menu (24, were white), rogue boss bonus (20, the ★ decorations dropped - Cinzel has no star glyph). Mulligan checked on the phone.
## [2026-09-29] ui | (1) Card dragged up to discard (and a drawn card flying in) no longer shows above the separator between hand and battlefield: HandPanel's Column clips to its bounds (the LazyRow only clipped horizontally; the separator has zIndex 1 but the battlefield sibling is drawn before the hand, so the card overlapped it). Played cards fly in their own FlightOverlay layer, unaffected. Applies to offline, online and replay hands. Checked on the phone mid-drag. (2) Cinzel dialog titles moved 6 dp down from the ornate top edge (mulligan, Decision, hand-limit change, lost cards, leave/surrender, online menu); CampaignTitle got an optional modifier.
## [2026-09-30] ingest | Game log (shared LogOverlay/LogPanel, online + offline): the "who · what" header above each card/ability was hard to read. Actor name 8 -> 10 sp, action verb (zahrál/zahodil/spálil/ukradl, pasivní schopnost) 7 -> 9.5 sp, actor max width 60 -> 110 dp so longer names do not ellipsize earlier at the bigger size (the overlay is ~360 dp wide). Shared constants LOG_ACTOR_SIZE/LOG_VERB_SIZE/LOG_ACTOR_MAX_W at the top of GameLog.kt, used by both the card row and the ability row. Card name left at 9.5 sp. Compiled, not seen on a device.
## [2026-09-30] ingest | Reported: Spálená knihovna (C19, BurnCard x2) on an opponent holding 2 cards - only one burn ghost appeared in the opponent's hand strip. Game logic was fine (two BURNED callbacks, two queue entries). Cause in NewBattlefield: the ghost loop picked a random card-back rect right before each ghost and waited delay(220) between ghosts; in the same frame the hand-size effect (2 -> 0) removed both slots and their rects, so the second ghost found no rect and `continue` dropped it silently. With more cards in hand the second ghost could also land on the same back as the first. Fix: every pending loss gets a distinct slot and its rect captured up front, before the first delay (lossOrigins: queue index -> slot + rect, survives an effect restart when online CARD_LOST messages arrive one by one); the chosen slots go to lossSlotKeys and the shrink path removes those first, so the back that disappears is the one the ghost burned over, not another random one. lossSlotKeys is cleared when the hand grows (a redraw in the same state means the pending removal never comes). Compiled, not played.
## [2026-09-30] sim | Balance review of 100 Krvavý úder, C44 Daň z chaosu, 139 Pohlcení hradeb (nothing changed in the game; deckbuilder.html patched at runtime only). Round robin of all 10 presets from GameViewModel.kt, 1500 games per pair (SE ~0.5 pts per deck). Baseline: AI Chaos 90.8, AI Útočník 76.4, Chaos 64.0, Útočník2 52.2, Obránce 52.6, Sabotér 41.0, Kartář 36.7, Obránce2 31.9, Útočník 29.3, Mágik 25.1. Krvavý úder (in Útočník2, Chaos, AI Chaos, AI Útočník): replacing it with the same-cost EPIC Dělostřelectvo (021, attack 15) drops Chaos 64.0 -> 53.0, Útočník2 -> 47.6, AI Chaos -> 86.0 - the RARE card clearly beats an EPIC of equal cost, because StealCastle ignores walls (6 steal = 12-point castle swing). Steal 6 -> 4: Útočník2 47.8, Chaos 60.8, AI Útočník 74.1, Mágik 25.1 -> 28.1; attack 4 + steal 4 same (Chaos 61.1); attack 8 + steal 3: Chaos 58.8, Útočník2 47.4; cost 6 -> 7 does almost nothing (Chaos 62.8, Útočník2 51.7) - consistent with the earlier finding that turns and deck slots, not resources, are the binding constraint. Daň z chaosu (Chaos, AI Chaos): damage 7 -> 6 Chaos 62.3; steal 4 -> 2 Chaos 59.0; cost 4 -> 5 Chaos 62.4; AI Chaos stays ~89-91 in all - it is not what makes the chaos decks strong. Pohlcení hradeb (Obránce, AI Chaos): cap 20 Obránce 44.6 / Chaos 67.7; cap 25 46.7 / 67.7; half the wall 45.3 / 68.0; cost 8 -> 11 47.7 / 64.8. Every nerf moves Obránce from mid-pack down and pushes Chaos up (Obránce is its main counter); AI Chaos unaffected. Combined steal 4 + Pohlcení cap 25: Chaos 63.5, Obránce 49.1, Útočník2 49.1. Sim variants for Pohlcení kept the effect code CWC (with a cap/half parameter) so the sim AI scores them exactly like the original. Recommendation given: only Krvavý úder steal 6 -> 4; leave Daň z chaosu; leave Pohlcení unless its one-card +40 swing is a feel problem, and then only together with the Krvavý úder nerf. Separately: AI Chaos (hill-climbed test preset, 90.8 %) is the real outlier and none of the three cards explains it; it is in presetTemplates, so the AI picks it for ~1 game in 10.
## [2026-09-30] sim+tool | New EngineSimulation (src/test): AI vs AI on the game's real engine instead of the deckbuilder.html JS port - see [[systems/ai]] 'Simulating with the real engine'. Behaviour-preserving moves so the JVM test can reach the code without Application/Context: CardRepository.parseCardsJson(json) split out of init; scoreCardForSituation and the decision-option builder moved from private GameViewModel members to top-level AiDecisions.kt (decisionOptions takes allCards and a resourceCard factory; the VM keeps a private buildDecisionOptions wrapper passing its resourcePlaceholderCard); presetTemplates moved to PresetDecks.kt as PRESET_DECKS (VM exposes the same list). build.gradle.kts: testImplementation org.json:json:20240303 (android.jar ships org.json as throwing stubs) and unitTests.isReturnDefaultValues = true (CardRepository logs parse errors via android.util.Log). All unit tests pass (5 run, the 2 simulation tests skipped without ENGINE_SIM). Round robin, 2000 games per pair, engine vs HTML sim (1500/pair): AI Chaos 80.7 vs 90.8, AI Útočník 74.2 vs 76.4, Chaos 64.1 vs 64.0, Útočník2 56.8 vs 52.2, Obránce 54.8 vs 52.6, Kartář 40.2 vs 36.7, Útočník 39.3 vs 29.3, Sabotér 37.0 vs 41.0, Obránce2 29.4 vs 31.9, Mágik 23.6 vs 25.1. Same top of the table; the two outliers are AI Chaos (-10, it was hill-climbed in the HTML sim and overfits that AI) and Útočník (+10). Why AI Chaos is on top (engine): it is the only deck with two real win routes - 42 % of its wins by destruction, 57 % by building (Chaos 94 % destruction, Obránce 97 % building) - paid mostly from one currency, chaos. Matchups 99.5 % vs Mágik, 93-95 % vs Kartář/Obránce2/Sabotér, 85 % vs Obránce; only AI Útočník beats it (62 %), Chaos manages 28 %. Ablation (group replaced by blank cards, 1000 games vs each of the 9 others, base 80.3): chaos damage 2x C05 + 2x C44 + L01 -32.4 (-6.5 per card); walls 2x 063, 2x 064, 083, 092 -20.0; build finishers 139 + 085 + C08 + C11 -18.4 (alone: 085 -5.1, 139 -4.0, C08 -3.1); chaos mines 2x C35 + C29 + C30 -16.5; free chaos combos 2x C25 + C24 -15.7 (-5.2 per card); 2x Krvavý úder -11.2; 2x Průzkum dolů + Zásoby kamene + Klon +0.1 - four dead slots.
## [2026-09-30] sim | Re-measured the Krvavý úder / Daň z chaosu / Pohlcení hradeb variants in the real engine (EngineSimulation.cardVariants, round robin of 10 presets, 2000 games per pair, runs in parallel on 4 cores, ~17 s per variant). Pohlcení caps/half are applied by a harness hook while the card keeps ConvertWallToCastle, so the AI scores it exactly like the original (same trick as in the HTML sim; a cap built from existing effects would need BuildWall(-N), which the AI scores as a big penalty and would barely play). Baseline: AI Chaos 80.0, AI Útočník 75.0, Chaos 64.2, Útočník2 57.0, Obránce 54.3. Krvavý úder: steal 6->4 Útočník2 -4.5, Chaos -3.1, AI Útočník -2.6, AI Chaos -1.6, Mágik +3.0; attack 8 + steal 3 Chaos -4.5, Útočník2 -5.4; attack 4 + steal 4 Útočník2 -5.4, Chaos -3.4; cost 6->7 at most -1.2; replaced by Dělostřelectvo Chaos -10.1, AI Chaos -8.1, Útočník2 -4.3, Mágik +7.5 - confirms the HTML-sim finding that it clearly beats the same-cost EPIC. Daň z chaosu: damage 7->6 Chaos -1.7, steal 4->2 Chaos -5.6, cost 4->5 Chaos -1.5; AI Chaos -0.3..-1.6. Pohlcení: cap 20 Obránce -7.4 / Chaos +3.3; cap 25 -4.7 / +1.4; half the wall -7.0 / +3.7 (AI Chaos -2.7); cost 11 -2.9 / +0.5. Steal 4 + cap 25: Útočník2 -4.6, AI Chaos -2.7, Obránce -2.4, Chaos -1.2. Same direction and similar size as the HTML sim throughout.
## [2026-09-30] sim | User's idea: make Pohlcení hradeb much more expensive (15-16), expecting mono-build Obránce to afford it thanks to its stone mines while attack+build hybrids could not. Measured in the engine (EngineSimulation.pohlceniCost, 2000 games per pair, plus play/discard tracking of card 139 per deck). Win %, change vs cost 8 - Obránce: 11 -3.3, 13 -3.8, 15 -6.8, 16 -7.3; AI Chaos: 11 +0.3, 13 -0.7, 15 -0.7, 16 -1.4; Chaos (does not run it) gains +1.4/+2.0 at 15/16. Played in % of games (avg round of first play): Obránce 30.0 (18.2) at 8, 20.6 at 11, 16.4 at 13, 13.6 at 15, 12.3 (22.8) at 16; AI Chaos 41.3 (14.6) at 8 -> 12.9 (20.5) at 16. Discarded 3-4 % of Obránce games and ~0.3 % of AI Chaos games at every cost, so the -8 discard penalty is not a factor. The hypothesis does not hold: the hybrid plays the card MORE often and earlier than Obránce at every cost, and loses almost nothing when it cannot. Reason: the price is in stones. For Obránce stones are the only currency - every point saved for Pohlcení is a build card not played - while AI Chaos pays its other cards with chaos and magic, so its stones pile up idle and pay for Pohlcení on the side; and Pohlcení is worth only ~4 points to AI Chaos anyway (ablation), versus being the main finisher for Obránce. A higher cost therefore nerfs the mono-build deck and indirectly strengthens Chaos. With Krvavý úder steal 4 on top: cost 15 Obránce -3.7, AI Chaos -2.6, Chaos -1.9.
## [2026-09-30] sim | C35 Chaotická přeměna cost 2 -> 3 (and 4, its cost before the 2026-08-28 cut) measured in the engine with the new generic EngineSimulation.costVariants (ENGINE_SIM_COSTS="C35=3;C35=4", 2000 games per pair). Change in avg win %: cost 3 - Chaos -2.0, AI Chaos -2.3, Sabotér -0.4, the rest -0.3..+1.5 (Útočník2 +1.5, Obránce +1.1); cost 4 - Chaos -3.0, AI Chaos -4.2, Sabotér -1.2, Útočník2 +2.2, Útočník +1.9. Played in % of games (avg round of first play), cost 2 / 3 / 4: Chaos 80.0 (8.4) / 70.6 (10.1) / 58.6 (11.8), AI Chaos 66.3 (9.2) / 53.0 (11.3) / 37.9 (13.0), Sabotér 79.5 (11.9) / 68.1 (13.9) / 53.6 (16.2). A targeted nerf: it only touches the three decks running the card, most of all the two chaos presets. Nothing changed in the game.
## [2026-09-30] sim | Krvavý úder (100) as attack 7 + steal 4, vs the earlier recommendation attack 5 + steal 4, in the engine (costVariants now also takes effect codes: ENGINE_SIM_COSTS="100=fx:AP7+SC4;100=fx:AP5+SC4", codes AP/AC/AW/SC/BC/BW; 2000 games per pair). Change in avg win % vs today (attack 5 + steal 6): AP7+SC4 - Útočník2 -3.0, AI Chaos -2.9, Chaos -2.6, AI Útočník -1.1, the rest +0.8..+2.3 (Mágik +2.3, Kartář +2.0); AP5+SC4 - Útočník2 -4.7, Chaos -3.0, AI Chaos -2.5, AI Útočník -2.1, the rest +1.1..+3.3. So attack 7 is the milder version: about the same on the chaos decks (within noise, ~0.4 SE) but 1-2 points softer on the attack decks. Play rate barely moves (Chaos 84 %, AI Chaos 85 %, Útočník2 67-71 %). Nothing changed in the game.
## [2026-09-30] sim | Combination Krvavý úder attack 7 + steal 4 AND Chaotická přeměna cost 3, engine, 2000 games per pair (ENGINE_SIM_COSTS="100=fx:AP7+SC4,C35=3"). Avg win % today -> combo: AI Chaos 80.3 -> 74.7 (-5.6), Chaos 63.7 -> 59.2 (-4.5), AI Útočník 74.9 -> 74.4 (-0.5), Útočník2 56.3 -> 55.9 (-0.4), Obránce +1.4, Útočník +3.2, Mágik +2.5, Kartář +2.0, Obránce2 +1.7, Sabotér +0.3. Roughly additive on the chaos decks (separately -2.9/-2.3 AI Chaos, -2.6/-2.0 Chaos). Útočník2 loses only 0.4 although the Krvavý change alone cost it 3.0: it gains back what it wins against the weaker chaos decks. Spread best-worst 56.5 -> 48.4 points, standard deviation of the 10 presets 18.1 -> 16.0. AI Chaos and AI Útočník end level at the top (74.7 / 74.4). Nothing changed in the game.
## [2026-09-30] sim | Per-card ablation of AI Chaos in the engine (every copy of one card replaced by a blank, 1000 games vs each of the 9 others, base 80.3). Per copy: C25 Nestabilní vír -5.9 (2 copies -11.8 - the most valuable card in the deck), 085 Královská obnova -5.2, 100 Krvavý úder -5.1, 139 Pohlcení hradeb -4.8, L01 Temný mág -4.3, 064 Zásobník -3.6, C24 Temný rituál -3.3, C29 Bouřlivá mysl -3.0, C35 -2.9, C44 -2.9, 063 Věž strážní -2.5, C02 -2.5, C05 -2.3, C08 -2.2, C11 -1.9, 083 -1.9, 092 -1.3, C30 -1.0, C42 Klon -0.5, 011 Zásoby kamene 0.0, 117 Průzkum dolů +0.9, C22 Chaos manufaktura +1.6 (the last four are dead or harmful slots). Nestabilní vír (MAGIC 1, combo, chaos +2 magic +2) pays for itself and profits: net +1 magic +2 chaos without ending the turn, played in 86 % of games around round 6; its peers are Chaotická jiskra (0, chaos +2) and Krvavá oběť (1 magic, chaos +3), so it is strictly the best of the class.
## [2026-09-30] sim | Balancing AI Chaos on top of the combo Krvavý úder attack 7 + steal 4 and Chaotická přeměna cost 3 (engine, 2000 games per pair; today AI Chaos 80.2, AI Útočník 75.2, Chaos 63.5). Nestabilní vír magic +2 -> +1 alone: AI Chaos -2.9, everyone else within +-1.3. Combo alone: AI Chaos 74.9, Chaos 59.2. Combo + Vír magic +1: AI Chaos 70.4 (-9.8), Chaos 58.6 (-4.9), AI Útočník 75.7 (+0.5), Útočník2 56.6 (+0.5), every other deck +1.1..+3.3. Combo + Vír cost 1 -> 2 (same net economy): AI Chaos 70.6, Chaos 57.9 - equivalent. Combo + Temný rituál cost 2 -> 3: AI Chaos 73.1, Chaos 58.1. Combo + Vír magic +1 + Rituál 3: AI Chaos 68.8, Chaos 57.2. Standard deviation of the 10 presets: today 18.1, combo 16.0, combo + Vír 15.4; best-worst 56.6 -> 48.1 -> 49.4. With the Vír change AI Útočník (the other hill-climbed test preset) becomes the top deck. Nothing changed in the game.
## [2026-09-30] sim | User caught a design flaw in the recommended Nestabilní vír change (chaos +2, magic +1 at cost 1): its net effect is 0 magic + 2 chaos + combo, i.e. exactly Chaotická jiskra (C01, cost 0, chaos +2, combo) but requiring 1 magic up front - a strictly worse clone apart from counting as a Magic-type card. Tested alternatives on top of the combo Krvavý úder 7+4 + Chaotická přeměna 3 (engine, 2000 games per pair; harness gained delayed-resource codes ADM/ADA/ADS/ADC = AddResourceDelayed). AI Chaos / Chaos: combo alone 74.8 / 58.4; + chaos 2, magic 1 (the Jiskra clone) 71.2 / 58.9; + chaos 2 now, magic 2 next turn 74.6 / 58.8 (no nerf - AI Chaos is not short of magic within the turn); + chaos 3, magic 1 74.7 / 59.6 (no nerf); + magic 2, chaos 1 71.9 / 57.7, AI Útočník 75.5, all others -0.3..+3.7. The lever is the chaos amount, not the magic. Recommended instead: Nestabilní vír = magic +2, chaos +1 (net +1 magic +1 chaos, combo) - a magic card that also drips a little chaos, distinct from Jiskra (pure chaos) and in line with the cheap resource combos (Magie 0 -> +2 magic, Rychlá magie 1 -> +4 magic, Krvavá oběť 1 magic -> +3 chaos). Nothing changed in the game.
## [2026-09-30] sim | Nestabilní vír without combo (effects unchanged: cost 1, chaos +2, magic +2, playing it ends the turn) - harness costVariants now takes combo/nocombo tokens (ENGINE_SIM_COSTS="C25=nocombo"). Engine, 2000 games per pair, today AI Chaos 80.5 / Chaos 64.3. No combo alone: Chaos -3.2, AI Chaos -1.8, others -0.7..+1.8. On top of Krvavý úder 7+4 + Chaotická přeměna 3 (74.6 / 58.5): no combo 73.1 / 56.2; magic +2 chaos +1 (still combo) 71.3 / 57.5. AI Útočník 75.2-75.8 in all; every other deck -0.2..+4.5. So removing combo hits the plain Chaos preset harder and AI Chaos less than the magic +2 / chaos +1 version. The AI still plays the non-combo Vír in 86 % of games around round 6, i.e. it happily spends a whole turn on +1 magic +2 chaos - a human would likely value it lower, so the measured effect of no-combo is a lower bound of the nerf for human play. Nothing changed in the game.
## [2026-09-30] sim | Deck swap Nestabilní vír (C25) -> Krvavá oběť (C26, MAGIC 1, combo, chaos +3) in both presets that run it (Chaos, AI Chaos, 2 copies each); costVariants now takes swap tokens (ENGINE_SIM_COSTS="C25>C26"). Engine, 2000 games per pair, today AI Chaos 80.6 / Chaos 63.9. Swap alone: AI Chaos -3.7, Chaos +0.2, others -0.4..+1.7. On top of Krvavý úder 7+4 + Chaotická přeměna 3 (75.0 / 59.2): swap 71.2 / 59.3; Vír magic +2 chaos +1 71.8 / 57.7. Krvavá oběť is played as often as Vír was (83-85 % of games, round ~6). Reading: for the plain Chaos preset the two cards are interchangeable, but AI Chaos gets ~3.7 points more out of Vír - its +2 magic feeds the decks magic-paid chaos generators (Temný rituál 2 magic -> 5 chaos, Entropie, Bouřlivá mysl, Chrám chaosu). So Vír is over-tuned specifically as a magic-to-chaos engine piece, and a Vír nerf would cost the plain Chaos deck little, since it can switch to Krvavá oběť at no loss. Nothing changed in the game.
## [2026-09-30] preset+sim | "🔮 Mágik" replaced with the users hand-built deck (30 cards, name kept - the paste was titled "Nový Balíček", the deck builders default): 100x2, 139x1, 004x1, 037x2, 003x2, 074x2, 076x2, 026x2, 098x2, 025x2, 024x1, 087x2, 059x2, 084x2, 022x2, 052x1, 051x1, 078x1. All ids exist, copy limits hold (legendaries 139/052/051/078 x1). PresetDecks.kt only (deckbuilder.html SIM_PRESETS has its own long-stale Mágik list, not touched). Engine round robin, 2000 games per pair: Mágik 23.6 -> 77.9 %, now the top preset - 61 % of its wins by destruction, 35 % by building (Pohlcení hradeb finishes 23 % of its wins), avg 16.9 rounds; head-to-head 50 : 50 vs AI Chaos, 54.5 vs AI Útočník, 72-97 vs the rest. Everyone else drops because the weakest deck became the strongest: AI Chaos 80.6 -> 74.8, AI Útočník 74.9 -> 73.0, Chaos 63.9 -> 57.3, Útočník2 56.4 -> 50.1, Obránce 54.9 -> 49.6, Kartář 40.4 -> 30.8, Sabotér 37.2 -> 27.1, Obránce2 29.1 -> 20.4. Same pattern as AI Chaos: two real win routes (attack + Pohlcení) on a magic engine (Magie, Rychlá magie, Tržiště, Vojenská základna). The proposed card changes barely touch it: Krvavý úder 7+4 alone -1.1; the full package (Krvavý úder 7+4, Chaotická přeměna 3, Nestabilní vír magic 2 chaos 1) +1.2 (it gains from weaker chaos decks: AI Chaos 65.6, Chaos 51.3). Note: presets are also the AIs deck pool in own-deck mode, so the opponent pool got noticeably harder (the old Mágik was the weakest deck).
## [2026-09-30] preset+sim | "🕵️ Sabotér" replaced with the users hand-built deck (30 cards, name kept): 116x1, 139x1, 037x2, 074x2, 026x2, 087x2, 084x2, 022x2, 071x1, C31x2, 069x1, 016x1, C29x2, 086x2, C19x2, C44x2, C35x1, 046x2 - vs the previous list: +Pohlcení hradeb, +2x Daň z chaosu, +Dvojitý agent, 2nd Bouřlivá mysl; -2x Chaos manufaktura, one each of Chaotická přeměna, Velký pramen, Špión. Ids and copy limits checked. PresetDecks.kt only. Engine round robin, 2000 games per pair (with the new Mágik already in): Sabotér 27.1 -> 44.2 % (7th of 10); wins 30 % destruction, 44 % building, 26 % on castle height when decks run out (longest games, 21.6 rounds); finishers Pohlcení hradeb 26 %, Daň z chaosu 16 %, Přímý zásah 11 %. Beats Obránce2 91.8, Kartář 91.4, Útočník 62.6, Obránce 58.7; loses to Mágik 8.5, AI Chaos 15.0, Chaos 16.5, AI Útočník 19.5, Útočník2 33.8. Others: Obránce 49.6 -> 45.8, Útočník 39.1 -> 35.3, Obránce2 20.4 -> 17.2, Kartář 30.8 -> 29.2; top three unchanged within noise (Mágik 77.0, AI Chaos 74.1, AI Útočník 71.4).
## [2026-10-02] ui | Reward toast (bottom right - quest completed, XP/gold/gems, level-up; RewardToastOverlay.kt) used a hand-made flat look: purple #1A1520 fill, 1 dp lavender border, 12 dp rounded corners, lavender quest text. Now the games own panel texture plain_button_longer (dark textured plate, bronze frame, corner rivets; the one PlainButton uses) painted with ContentScale.FillBounds like PlainButton, padding 16/11 dp so content clears the frame and rivets; quest text in Gold instead of lavender. Chosen over mulligan_background (the dialog texture): its large gold corner ornaments would be cropped or squashed on a ~260 x 60 dp strip. Checked the stretch with an HTML mock of the three toast shapes (one-line quest, two-line quest, rewards only, 160-260 dp wide): frame and rivets stay clean. Compiled, not seen on a device.
## [2026-10-02] sim | Redesign of C23 Klonování (CHAOS 1, 2x Rychlý útok into own deck) and C21 Replikace (CHAOS 1, 3x Déšť šípů; used by campaign gob_archer x2). User idea: Klonování -> "Nepovedený experiment" shuffling 2-3 Shapeshifters (C34) into the deck; second card to be proposed. Measured in the engine by putting each candidate into the C35 slot of the three chaos decks (Sabotér 1, Chaos 2, AI Chaos 2; harness gained DECK.<id>.<n> / OPP.<id>.<n> effect codes), 2000 games per pair, compared with a blank card in the same slot (Chaos -3.6, AI Chaos -6.0). Finding: every own-deck adder is WORSE than a blank, whatever it adds - todays Klonování -8.4 / -10.6, Replikace -8.9 / -9.4, Chaos manufaktura (2x Chaotický výbuch) -7.4 / -12.2, 3x or 2x Shapeshifter -7.3 / -10.6, 2x Klon -7.5 / -10.3; making them combo changed nothing. Games last ~17 rounds, the card is played around round 8, the added cards are mostly not drawn in time and dilute a tuned deck, and the chaos spent delays the big chaos cards. Only versions with an immediate payoff beat the blank: Nepovedený experiment cost 1, combo, chaos +2 + 2x Shapeshifter: Chaos -2.6, AI Chaos -5.9, Sabotér +3.2; Replikace cost 1, combo, magic +2 + 1x Klon: Chaos -4.9, AI Chaos -3.2, Sabotér +3.2. Cost-0 combo versions without the bonus still lose to the blank (Experiment 2x -4.6 / -8.0, Replikace 2x Klon -5.3 / -9.4). Nothing changed in the game.
## [2026-10-02] sim | User: Klonování / Replikace are meant for the random modes (super-random), not constructed - so the constructed measurement above was the wrong context. New paired test EngineSimulation.randomModeCards (ENGINE_SIM_RANDOM="label=X|Y", ENGINE_SIM_MODE super|balanced): per game a fresh deck of the mode (super: 50 cards shared by both players, castle 30), 2 random copies replaced by X for player A and by Y for player B, otherwise identical decks; As win % - 50 = how much better X is than Y. 20000 games per row, 95 % CI +-0.7. Unmodified cards keep their real id (a Shapeshifter is recognised by the C34_ id prefix and would otherwise transform only once). Super-random, vs a blank card: Shapeshifter (= an average card of the pool) +8.0; Klonování today +1.1; Replikace today +10.6 (Déšť šípů is a free combo hit); Experiment 2x Shapeshifter +7.2, 3x +10.2 (vs Klonování +10.0, vs a plain Shapeshifter +2.0); Experiment chaos +2 + 2x SS combo +9.1; Replikace 2x Klon +4.4, magic +2 + 1x Klon combo +3.7 (Klon idea dropped - weaker than todays Replikace, -5.3 head to head); 2x Zrcadlo +7.9, 3x Zrcadlo +10.6 (vs todays Replikace +1.0, i.e. equal), 2x Zrcadlo at cost 0 +9.9; 2x Chaotická replikace -0.7; Zrcadlo + Klon +6.1. Proposal: Nepovedený experiment = Klonování slot, CHAOS 1, 3x Shapeshifter into own deck (no bonus needed in this mode); Replikace = 3x Zrcadlo into own deck (same strength as today, but interactive). Nothing changed in the game.
## [2026-10-02] sim | Card ranking for the super-random mode (new EngineSimulation.randomModeRanking, ENGINE_SIM_RANK=1 ENGINE_SIM_MODE=super): every non-placeholder card (189) measured with the paired method - 2 copies of the card for player A vs 2 blank cards for player B in an otherwise identical fresh super-random deck - 4000 games per card, 95 % CI +-1.6, 350 s total. An average card (Shapeshifter) is +9.0. Top: C08 Zázrak chaosu +26.5, 085 Královská obnova +26.0, 100 Krvavý úder +26.0, 099 Temný přenos +25.8, 032 Citadela +24.8, 122 Stavební posila +23.1, 097 Obnova království +22.3, C05 Chaotický výbuch +21.2, C44 Daň z chaosu +21.0, 052 Démon +20.8, 051 Drak +20.7, 078 Upíří drak +20.7, 087 Pevnost +20.6, L01 Temný mág +20.5, C36 Skrytá bomba +20.5. Bottom (no better than a blank): C13 Sabotáž -3.5, 117 Průzkum dolů -1.3, 045 Očarované doly -1.0, 120 Hromadná sleva -0.9, 128 Archmág -0.8, 016 Velký pramen -0.8, C15 Zákeřnost -0.5, D02 Věštba -0.3, C16 Velká sabotáž 0.0, 090 Rozšíření těžby +0.2, D09 Inspirace +0.2, C14 Ničení kamenolomu +0.2, D07 Tajná knihovna +0.3, 121 Kletba cen +0.3. Pattern: cards that move castle HP directly (big build, big direct damage, castle steal) dominate; economy (mines, resources), card draw and mine sabotage are worth about nothing - a turn spent on them pays off too slowly in a race to +40 build / -30 kill, and a random deck has no synergy for the extra resources or cards to feed. Caveat: measured with the game AI playing both sides, so cards the AI plays badly (decisions, combo-chain enablers, mines) can rank lower than they would for a human. Full list in app/build/engine-rank-super.txt / .csv (build output, regenerate with the command above).
## [2026-10-02] cards | C23 Klonování -> "Nepodařený experiment" (EN "Failed Experiment"): CHAOS 1, RARE, unchanged cost/rarity, effect AddCardsToDeck 001 x2 (Rychlý útok) -> AddCardsToDeck C34 x3 (Shapeshifter); CS "Zamíchá **3× Shapeshifter** do tvého balíčku.", EN "Shuffles **3× Shapeshifter** into your deck.". Intended for the random modes: measured +10.2 vs a blank in super-random (old Klonování +1.1, an average card +8-9). Edited by hand in every copy because node is not on this machine: server/game/cards.js (source of truth), app/src/main/assets/cards.json, server/game/card_data.json (ReplayViewer cache, name only), lang cs/en, CardPresentation.kt fallback text, deckbuilder.html EMBEDDED_CARDS (+ EMBEDDED_CARDS_VERSION recomputed the generators way: sha1 of the JSON text, first 10 hex - checked to reproduce the old value 61f420744c before editing, new 6760bb72bc) and the simulator CARD_EFFECTS_DB. Art left as art_klonovani until a dedicated illustration exists. Server needs no code change: engine.js AddCardsToDeck makes instances with baseId C34, which transformShapeShifters recognises. C21 Replikace stays as is (3x Déšť šípů) per user; only a new name is being discussed. Unit tests pass. Shared card data changed - PROTOCOL_VERSION not bumped (user decision from earlier releases).
## [2026-10-02] cards | C21 Replikace renamed to "Bezedný toulec" (EN "Bottomless Quiver", was "Replication") - the effect stays 3x Déšť šípů into own deck, so the name now matches it (user picked between Nekonečný / Bezedný toulec). Name only, in every copy: server/game/cards.js, cards.json, card_data.json, lang cs/en, deckbuilder.html EMBEDDED_CARDS (EMBEDDED_CARDS_VERSION recomputed: f0d9aa0280). The logReplication strings ("Replikace: %d× %s zamícháno do balíčku") belong to 116 Chaotická replikace (CloneNextPlayed) and were left alone. Campaign gob_archer keeps it (id-based), and it now fits the archer thematically.
## [2026-10-02] sim | Design idea from the user: a card that destroys all walls. One-sided version (opponents walls to 0 = AttackWall 99, no new effect needed) measured in the engine. Super-random paired vs blank (12000 games/row, CI +-0.9; average card ~+9): Beranidlo today +4.2; wipe at cost 5 (not combo) +4.7, cost 7 +3.3; wipe at cost 4 combo +7.4, cost 3 combo +9.6. Constructed, in place of 2x Hod cihlou in Útočník, Útočník2, Mágik, AI Útočník (2000 games/pair; blank in that slot: Útočník -6.8, Útočník2 -3.5, AI Útočník -4.8): cost 5 not combo -5.7 / -1.7 / -2.3; cost 4 combo -6.6 / -1.7 / -0.9; cost 3 combo -5.6 / +0.2 / +0.3 (Mágik +3.4..+4.3). Walls decide little - attack overflows into the castle anyway - so a pure wipe is only playable when cheap and combo (wipe, then hit the castle in the same turn); at ATTACK 3 combo it is an average card in super-random and level with Hod cihlou in the attack presets. The AI plays it rarely (AttackWall scores 2 + wall/4 and is not linked to the follow-up), so a human will likely get more out of it. Symmetric version (both players walls to 0) not measurable yet: BuildWall(-99) on self scores -99 in AiEngine, so the AI would never play it; it needs AI scoring by the actual wall lost. Nothing changed in the game.
## [2026-10-02] sim | Rules what-if in the engine (EngineSimulation now takes ENGINE_SIM_WIN, ENGINE_SIM_MAXWALL, ENGINE_SIM_START; engine and AI read the wall cap from PlayerState.maxWall, castle cap stays 100): round robin of the 10 current presets, 2000 games per pair. Today 70/50: Mágik 77.5, AI Chaos 73.4, AI Útočník 71.2, Chaos 56.9, Útočník2 49.2, Obránce 45.3, Sabotér 44.4, Útočník 35.1, Kartář 29.3, Obránce2 17.7 (SD 18.8). Users 100/30 (start 35): Mágik 79.7, AI Chaos 75.5, AI Útočník 73.5, Chaos 63.5, Útočník2 53.6, Sabotér 47.2, Obránce 38.3, Útočník 36.0, Kartář 22.9, Obránce2 9.9 (SD 22.3) - the strong decks gain, the builders lose; building almost stops being a win route (Obránce 97 % -> 69 % of its wins by building, Obránce2 79 % -> 32 %, the rest won on castle height when decks run out: Obránce2 68 %, Sabotér 55 %), games 1-6 rounds longer, Pohlcení hradeb drops from ~45 % to 5 % of Obránces finishes (a 30-wall conversion cannot cover +65), Obránce2 wins 0-1 % against six of the presets. Split: 100/50 Obránce 50.5 / Obránce2 10.2 / Kartář 20.7 (SD 21.6); 70/30 Obránce 41.2 / Obránce2 16.0 (SD 19.2). Start castle raised for the 100 target (kill and build distances closer): start 50 - Mágik 79.7, AI Útočník 78.0, Obránce 38.0, Kartář 15.1, Obránce2 15.2 (SD 22.4); start 45 - SD 22.7, Obránce 40.0 - a higher start also keeps attack decks alive longer, so it does not rescue the builders. Conclusion: with todays cards 100/30 widens the gap and makes the build route much weaker; it would need stronger/cheaper build cards to work. Nothing changed in the game.
## [2026-10-02] sim | Rules what-if 100/50, start castle 45, start wall 15 (engine round robin, 2000 games per pair): Mágik 78.3, AI Útočník 76.6, AI Chaos 73.7, Chaos 56.8, Útočník2 54.9, Obránce 53.9, Sabotér 40.3, Útočník 38.5, Obránce2 13.7, Kartář 13.2 (SD 22.5, today 18.8). Versus today 70/50/35: Obránce +8.6 (Pohlcení hradeb still finishes 41 % of its wins), AI Útočník +5.4, Útočník2 +5.7; Kartář -16.1 (build wins 54 % -> 16 % of its wins), Obránce2 -4.0, Sabotér -4.1, Chaos 0. Win types over all decided games (weighted by wins): today destruction 57.9 % / building 33.0 % / castle height 9.1 %, 17.7 rounds; 100/50/35 62.0 / 17.6 / 20.4 %, 19.7 rounds; 100/50/45 54.8 / 21.6 / 23.6 %, 21.1 rounds; 100/30/35 63.1 / 13.5 / 23.4 %, 20.2 rounds. So the 100 target roughly 2.5x the share of games decided on castle height (decks run out first) and costs the build route about a third of its wins; start 45 gives some of the building back and takes it from destruction. Obránce2 still wins 0-1 % against six presets, Kartář 0-3 % against five. Nothing changed in the game.
## [2026-10-02] sim | Pacing (user: games end too fast - a weak draw and the opponent wins in ~2 turns because the castle is low and the win target is close). New EngineSimulation.pacing (ENGINE_SIM_PACING=1; rules via ENGINE_SIM_WIN / MAXWALL / START / new STARTWALL; round robin of the 10 presets, 1500 games per pair; castle history recorded per round). Metrics: length; burst = how far the winner still was from winning 2 rounds before the end (min(target - own castle, opponent castle)); comeback = games where after round 8 one side leads by >= 15 in distance-to-win, share won by the trailing side. Results (target/wall cap/start castle/start wall): 70/50/35/15 today - 17.7 rounds avg, 21.9 % of games over by round 12, burst 15.2 (>= 25 in 13.7 %), comeback 33.0 %, wins destroy 58.0 / build 33.0 / height 9.0 %, preset SD 19.1. 100/50/45/15 - 21.1 rounds, 8.6 % by round 12, burst 18.3 (22.7 %), comeback 39.3 %, 54.5 / 21.6 / 23.9 %, SD 22.4 (Kartář 13.0, Obránce2 14.1). 100/50/50/15 - 21.5, 6.3 %, 18.5 (23.5 %), 39.3 %, 51.1 / 24.1 / 24.8 %, SD 22.1. 90/50/45/15 - 20.4, 9.7 %, 17.8 (22.1 %), 38.1 %, 53.6 / 26.8 / 19.6 %, SD 21.6 (Kartář 16.2, Obránce2 15.5). 70/50/35/25 (only stronger start walls) - 17.8, 19.8 %, 15.9 (16.8 %), 32.6 %, SD 19.4 - barely changes the pace, moves balance from attack (Útočník 35.3 -> 27.0, AI Útočník 70.9 -> 65.9) to Obránce/Sabotér. 100/50/50/25 - 21.6, 5.5 %, 19.5 (27.6 %), 39.8 %, 47.6 / 27.8 / 24.7 %, SD 22.0. Reading: bigger castle numbers clearly cut the fast games (22 % -> 6-10 % over by round 12) and raise comebacks (33 % -> 38-40 %); the final push in absolute points grows, but relative to the distance to win it stays similar (35 -> 43 % of it today, 45 -> 41 %, 50 -> 37 %). Costs: more games decided on castle height when decks run out (9 % -> 20-25 %) and a wider preset spread, mainly because build decks without big finishers (Kartář, Obránce2) cannot reach 90-100. Nothing changed in the game.
## [2026-10-02] rules | Constructed rules changed to win target 100 / wall cap 50 / start castle 50 / start wall 15 (was 70 / 50 / 35 / 15), offline (own-deck quick game) and online (mode `normal`); super-random, random balanced, campaign, roguelike and arena unchanged (30 / 70 or their own values). Offline: new constants CONSTRUCTED_START_CASTLE = 50 and CONSTRUCTED_WIN_TARGET = 100 in PlayerState.kt, used by GameViewModel.createInitialState only when !randomDeck && !superRandom. Online: GameSession start castle and base target per mode (normal 50 / 100, super_random 30 / 70). The castle cap 100 had to go - with extra_castle / iron_bastion the target becomes 105, which a cap of 100 makes unreachable: new MAX_CASTLE = 150 on both sides (Kotlin GameLogic x4, GameViewModel x2, PlayerState trap; server engine.js x5, GameSession x1). Passive descriptions said "70 -> 75" literally; now relative ("cíl se zvýší o 5" / "o 5 bodů hradu víc") in PassiveAbility.kt and cs/en. The AI needs no change - its close-to-win thresholds are target - 20. Tools follow the game: deckbuilder.html simulator SIM_START_CASTLE 50 / SIM_WIN_TARGET 100 / SIM_MAX_CASTLE 150 and close-to-win at target - 20 (was a fixed 50); EngineSimulation defaults to the CONSTRUCTED_* constants and passes the target per game, so the random-mode tests still play 30 / 70. Check run (engine round robin, 1500 games per pair, new defaults) reproduces the earlier 100/50/50/15 measurement: Mágik 78.2, AI Útočník 77.7, AI Chaos 73.5, Útočník2 54.7, Chaos 54.4, Obránce 51.9, Útočník 42.1, Sabotér 39.2, Obránce2 15.8, Kartář 12.5. assembleDebug and unit tests pass; server JS not run (no node here) - line-level edits only. Rule change on the server: old clients take the targets from the server state (myWinTarget / oppWinTarget), so PROTOCOL_VERSION was not bumped; online needs a server deploy. wiki/mechanics/win-conditions.md updated.
## [2026-10-02] cards | Colossus ritual (user design: three cards in one, legendary): 140 Prastarý kolos / Ancient Colossus (STONES 20, LEGENDARY, collectible: walls +20, castle +10, shuffles 141 into own deck) -> 141 Probuzení kolosu / Colossus Awakening (MAGIC 20, placeholder: +1 magic, attack and stone mine, shuffles 142) -> 142 Úder kolosu / Colossus Strike (ATTACK 20, placeholder: castle damage -100). User decisions: costs 20/20/20, next stage shuffled into the deck (not to hand), stages 1-2 with an immediate effect; final strike hits the castle directly, so it is fatal unless the castle is over 100 (only possible with a 105 target), which also makes Mirror/Clone copying irrelevant (late game castle+wall > 100 in 12.5 % of states, measured - so an AttackPlayer 100 would not have been). Named Prastarý kolos, not Kamenný kolos, because the dwarf campaign boss dwf_colossus is called Kamenný Kolos. No new engine effect needed (BuildWall, BuildCastle, AddMine, AddCardsToDeck, AttackCastle). AI: AddCardsToDeck of a ritual stage (RITUAL_STAGE_IDS = 141, 142 in AiEngine.kt) scores 20 instead of 4 - otherwise a 20-cost card scores about 0 and the AI never plays it, and the same value keeps stage cards out of bestDiscard; the strike is lethal, so isLethal plays it. Added in every copy by hand (no node): cards.js, cards.json, card_data.json, cs/en, CardPresentation.kt (art_placeholder_kamen/magie/utok until real art), deckbuilder.html EMBEDDED_CARDS (version aeaa408d3c), ART_MAP, simulator DB and simAI AddD scoring. Build and unit tests pass.
## [2026-10-02] sim | Colossus ritual in the engine (constructed 100/50/50/15, 1500 games per pair). Test deck "🗿 Kolos" via the new ENGINE_SIM_EXTRA_DECK (11th deck in the round robin, not a game preset): Trifekta x2, Velkovýroba, Kamenolom x2, Velký kamenolom x2, Výcvikový tábor x2, Výcvikové centrum x2, Velký pramen x2, Rozšíření těžby x2, Prastarý kolos, Pevnost x2, Pevnostní hrad x2, Velká oprava x2, Zásobník x2, Nedobytná pevnost, Přímý zásah x2, Ohnivá koule x2, Rychlá magie (30). Stage played in % of its games (avg round): 140 55.8 % (20.2), 141 18.5 % (26.1), 142 the strike 15.8 % (28.3) - the ritual finishes in about 1 game in 6, very late. The deck averages 21.2 %; with Obnova království instead of the colossus 14.4 %, with a blank 3.9 % - the ritual is the whole win condition of an economy deck, but the deck stays weak and no preset is threatened (others move by -2.6..+4.9 between the variants). ENGINE_SIM_TRACK overrides the tracked card. Nothing else changed.
## [2026-10-02] sim | Colossus deck variants (engine, constructed 100/50/50/15, 1500 games per pair, each as the 11th deck via ENGINE_SIM_EXTRA_DECK). Win % / stone statue played % (round) / strike played % (round): V0 my first list, 15 economy cards - 21.2 / 56.3 (20.1) / 15.8 (28.4). V1 lean, 10 economy (Trifekta x2, Velkovýroba, Velký kamenolom x2, Výcvikové centrum x2, Kamenolom, Velký pramen x2) + Prastarý kolos + defence (Pevnost x2, Pevnostní hrad x2, Velká oprava x2, Zásobník x2, Nedobytná pevnost, Obnova království) + pressure (Ohnivá koule x2, Pyroblast x2, Přímý zásah x2) + Rychlá magie x2, Magie - 53.1 / 63.6 (19.5) / 30.3 (27.4); its wins: destruction 65 %, building 18 %, castle height 17 %, finished by Úder kolosu 58 %, Obnova království 16 %; beats Kartář 95, Obránce2 93, Útočník2 80, Útočník 58; loses to AI Chaos 17, Sabotér 31, Mágik 32, Obránce 39. V2 Obránce preset + colossus, Trifekta x2, Výcvikové centrum x2 (out: Příprava x2, Stavební plány x2, 1 Obchod s kamenem) - 53.9 / 26.5 (21.9) / 11.4 (28.1): plays like Obránce, the ritual hardly matters. V3 = V1 with 7 draw cards (Průzkumník x2, Stavební plány x2, Tajná knihovna x2, Věštba; out: Velká oprava x2, Pyroblast x2, Velký pramen x2, Magie), users idea - 24.0 / 59.9 (19.4) / 13.8 (25.3): the strike comes 2 rounds earlier when it comes, but half as often and the deck loses far more - the deck has to survive to round ~27, and the draw cards took the slots of defence and castle pressure. Takeaway: the ritual needs moderate economy plus enough defence/pressure to live long, not maximum economy or draw.
## [2026-10-02] sim | Colossus ritual at 15/15/15 instead of 20/20/20, deck V1 (engine, constructed 100/50/50/15, 1500 games per pair). Harness fix first: card overrides now also apply to cards created during the game (AddCardsToDeck etc. took the template from the original allCards, so 141/142 would have kept cost 20) - applyEffects gets allCards with the overrides (pool). Earlier variant runs were not affected (none overrode a card that another card creates). Result: deck win % 53.6 -> 55.4 and 52.7 -> 54.7 in the two runs (+1.7..+2.0), statue played 64.6 % -> 70.7 % (round 19.5 -> 18.1), strike 30.1 % -> 33.4 % (round 27.4 -> 27.0); other presets within +-1 except Chaos -0.7..-2.0. Cost is not the bottleneck: the stages are shuffled into a deck of ~10-15 cards, so each takes ~5 turns to be drawn. A faster ritual would need the next stage near the top or in hand, not a lower price. Nothing changed in the game.

## [2026-10-02] art | Rituál kolosu – vlastní arty

Karty 140–142 dostaly místo zástupných `art_placeholder_*` vlastní art (ořez na čtverec ze středu, 496×496, RGB):
- 140 Prastarý kolos → `art_prastary_kolos.png` (původně kolos1.png)
- 141 Probuzení kolosu → `art_probuzeni_kolosu.png` (kolos2.png)
- 142 Úder kolosu → `art_uder_kolosu.png` (kolos3.png)

Upraveno v `CardPresentation.kt` a v mapě artů `deckbuilder.html`.

## [2026-10-02] fix | Rituál kolosu v rozhodnutích

Nalezeno při testu Prastarého kolosu:
1. **Strategická výstavba nenabídla Probuzení kolosu**, i když leželo nahoře v balíčku. Rozhodnutí nad hromádkou (balíček, odhozené, ruka) vyřazovala každou `isPlaceholder` kartu – a kroky rituálu 141/142 jsou nesbíratelné, tedy placeholdery. Nový `Card.isPileJunk` (server `isPileJunk` v `cards.js`) vyřadí jen pasti (`TrapOnDraw` – Bomba) a mrtvé karty bez efektu zahrání (Krysa, Explodovaná bomba). Použito v `decisionOptions` (Likvidace, Vzpomínka, Intuice, Strategická výstavba, Zákeřný špeh), v kontrole „rozhodnutí nemá z čeho vybírat“ v `AiEngine` a v `GameSession._buildDecisionOptions`.
2. **Probuzení kolosu šlo získat z Průzkumu dolů** (hlášeno jako „rozhodovací karty typu Rekrut“). `DecisionMine` bral z celé databáze všechny karty s `AddMine` bez filtru placeholderů a Probuzení dává 3 doly. Doplněn filtr `!isPlaceholder` (Kotlin i server). Rekrut/Stavitel/Goblin šaman/Chaotický mudrc filtr už měly.

Test `ChainCardDecisionTest` (5 testů nad skutečným `cards.json`). Pravidla v [[cards/decisions]].

## [2026-10-02] rules | Constructed: strop hradeb 35

Strop hradeb v constructed snížen z 50 na 35 (`CONSTRUCTED_MAX_WALL` v `PlayerState.kt`; server `GameSession.startGame` → `createPlayerState(deck, start, maxWall)`, `engine.js` BuildWall bere `self.maxWall`). Náhodné módy, super-random, kampaň, roguelike a aréna zůstávají na 50 (`MAX_WALL`). Server posílá `maxWall` v `myState`/`oppState`, online klient ho zobrazí (`wallHP/maxWall`); starý server ho neposílá → klient použije 50. Hodnocení BuildWall v AI serveru (`_scoreCardForSituation`) počítá s `self.maxWall`. `EngineSimulation` má výchozí strop `CONSTRUCTED_MAX_WALL`, náhodné módy v ní hrají s `MAX_WALL`. Simulátor v `deckbuilder.html` má strop 50 (a cíl 70) dál napevno.

Měření `EngineSimulation.pacing` (1000 her na dvojici, 10 presetů), strop 50 → 35:
- délka hry beze změny (21,5 → 21,6 kola), výhry boření 51,5 → 51,7 %, stavbou 24,2 → 22,2 %, výškou hradu 24,3 → 26,1 %
- obraty (vedení ≥ 15 po 8. kole otočí slabší) 39,5 → 36,3 %
- Obránce 52,1 → 42,7 %, Sabotér 39,1 → 43,6 %, ostatní presety ±2; rozptyl presetů SD 22,1 beze změny (Mágik 80 %, AI Útočník 77 %, Kartář 15 %, Obránce2 15 % zůstávají mimo)

## [2026-10-03] rules | Constructed: strop hradeb 40 (místo 35)

`CONSTRUCTED_MAX_WALL` a server (`GameSession.startGame`) 35 → 40. Měření `EngineSimulation.pacing` (1000 her na dvojici) pro strop 50 / 35 / **40**:
- obraty (vedení ≥ 15 po 8. kole otočí slabší): 39,5 / 36,3 / **38,3 %**
- výhry stavbou: 24,2 / 22,2 / **23,4 %**, výškou hradu 24,3 / 26,1 / **25,3 %**, délka beze změny (~21,5 kola)
- Obránce: 52,1 / 42,7 / **47,9 %**, Sabotér 39,1 / 43,6 / **42,5 %**, ostatní ±2; rozptyl presetů SD 22,1 / 22,1 / **21,9**

## [2026-10-03] ui | Mulligan bez malého křížku v rohu

`CardView` v `discardMode` už nekreslí malý odznak s křížkem vpravo nahoře, jen červený nádech. Jediný volající s `discardMode = true` je mulligan, který má vlastní velký křížek uprostřed karty – vybraná karta tak měla křížky dva.
## [2026-10-05] ingest | Seven new-mechanic card ideas recorded in wiki/proposals.md (Proroctví, Prokletý amulet, Semínko zloby, Hradní zahrada, Váhy osudu; backup Obětní oltář, Fénix) with text, hook, counterplay, needed mechanic and suggested order; the user likes them, not scheduled.
## [2026-10-05] sim | Users new deck (strong for them against the offline AI; magic mines fast, then copies Temný přenos): Krvavý úder x2, Intuice, Chaotická replikace x2, Magický žolík, Stavební posila x2, Pyroblast x2, Rychlá magie x2, Ohnivá koule x2, Pevnost x2, Pevnostní hrad x2, Chaotický výměník x2, Klon, Zrcadlo x2, Rozmach těžby x2, Temný přenos x2, Architekt x2, Obnova království (30, limits ok). Engine, constructed 100/40/50/15, as the 11th deck, 1500 games per pair: 53.3 % (6th of 11); wins building 47.8 % / castle height 34.7 % / destruction 17.5 %, 24.7 rounds; finishers Obnova království 23 %, Temný přenos 12 %, Pohlcení hradeb 7 % (copied from the opponent by Zrcadlo); beats Kartář 95, Obránce2 87, Útočník2 61, Sabotér 55, Obránce 52; loses to AI Útočník 25, Chaos 33, AI Chaos 39, Mágik 40, Útočník 46. Ablation (blank instead, 1000 games vs each of 10, base 54.7): Krvavý úder x2 -17.5, Rozmach těžby x2 -15.3, Temný přenos x2 -7.3, Chaotická replikace x2 -5.9, Klon -2.8, Zrcadlo x2 -0.6, Magický žolík +0.2, Intuice +2.7, Chaotický výměník x2 +7.6. Variant B with Temný rituál x2 instead of Chaotický výměník x2 (cheap combo chaos for Replikace instead of a turn-ending 4-cost card): 60.3 % (4th, behind AI Útočník, Mágik, AI Chaos), vs Mágik 40 -> 53, Chaos 33 -> 47, AI Chaos 39 -> 45, Útočník2 61 -> 70. Caveat: AI-piloted; the decks key line (Replikace right before Temný přenos, Klon after it) is a sequencing a human does deliberately and the AI only partly, so for a human it is likely stronger than measured. Not added as a preset.
## [2026-10-05] preset | New preset "🪞 Iluzionista" (the users deck, name chosen from my suggestions; original list with Chaotický výměník x2 - the Temný rituál x2 variant measured 60.3 % is a one-line change): Krvavý úder x2, Intuice, Chaotická replikace x2, Magický žolík, Stavební posila x2, Pyroblast x2, Rychlá magie x2, Ohnivá koule x2, Pevnost x2, Pevnostní hrad x2, Chaotický výměník x2, Klon, Zrcadlo x2, Rozmach těžby x2, Temný přenos x2, Architekt x2, Obnova království. PresetDecks.kt (appended last); it is now also in the AIs own-deck opponent pool.
## [2026-10-05] ai | Chaotická replikace (CloneNextPlayed) - user: the AI copies bad cards, e.g. Rychlá magie in the late game. Before: playing Replikace scored +0..12 whenever ANY follow-up was affordable (bonus = best follow-up effect score / 3), and with the flag active the AI played its normal best card. Now AiEngine has cloneValue = copies x cloneQuality x draw chance (turns left estimated from the smaller distance to win / 6, draw chance = turns left / (deck + copies)); cloneQuality counts resources as 1, mines only with >= 6 turns left, copy effects and deck adders as 0. Replikace is scored by its best targets cloneValue (< 5 -> -15, so it is not played without a worthwhile target or at the end of the game); with the flag active the AI picks max(score + cloneValue) and waits if that is <= 0. Engine round robin (11 presets incl. Iluzionista, 1500 games per pair), cloned cards before -> after: Rychlá magie 9.1 % -> 0.2 % of all clones, Chaotická přeměna 5.3 % -> 1.5 %, Krvavý úder 4.5 % -> 11.1 % (now the top target), Pevnost, Chaotický výbuch, Daň z chaosu next; Temný přenos 2.0 % (round ~20 - it needs 8 magic plus the chaos for Replikace in one turn). Win rates move within noise (Iluzionista 54.8 -> 54.0-54.2, Chaos 56.6 -> 57.8-58.7, Sabotér 42.3 -> 42.2-42.9): better targets, small effect on results, since copies in the deck matter little anyway. New test CloneNextPlayedAiTest (late game: no Replikace on Rychlá magie; active flag picks Temný přenos over Rychlá magie; early game plays Replikace before a valuable target). EngineSimulation round robin now lists what Replikace copied (share, average round). deckbuilder.html simulator not changed (models CloneNextPlayed as one copy per following card). wiki/systems/ai.md updated.
## [2026-10-05] fix | Inspirace (D09, this turn: draw 1 per further MAGIE card) and Archmág (128, this turn: draw 1 per further card + 1 magic) overwrote each other - reported by the user. PlayerState.drawCardOnPlay was a single type filter (String?: null off, "" any, "Magie"), so the second card replaced the first: Inspirace -> Archmág gave 1 draw per magic card instead of 2; Archmág -> Inspirace narrowed the filter to Magie, so non-magic cards drew nothing; two Inspirations drew once. (Archmágs +1 magic was already a list - GainResourcePerCardPlayed - and stacked fine.) Now drawCardOnPlay is a list of filters and each matching filter draws 1: offline player and AI paths in GameViewModel, GameLogic (add instead of assign), AiEngine (buffDrawActive = list not empty; the this-turn draw bonus +10 per matching filter), roguelike save (new key drawOnPlayList, old single drawOnPlay still read), server engine.js / GameSession.js (array, draw loop per matching filter, reset to []), EngineSimulation. New test DrawPerCardPlayedStackTest (both orders, two Inspirations, deepCopy not sharing the list). Build and unit tests pass; server JS not run (no node). deckbuilder.html simulator keeps its single boolean dpc (not changed).
## [2026-10-05] ui | Log -> Spálené & ukradené (LostCardsOverlay): removed the "Menu" button (hard-coded, not localized; it was shown offline only, online never passed onMenu). The overlay now has just Zavřít; onMenu parameter removed, GameScreen updated. Compiled.
## [2026-10-05] ui | Two hand-made (flat colour + 1 dp border + rounded) panels replaced with game textures: (1) pack opening, the "Duplikáty -> +N prachu" strip (ShopScreen) now uses plain_button_longer with FillBounds like PlainButton / the reward toast, padding 16/7 dp; (2) deck builder, the card action panel opened by a long press (DeckBuilderScreen.CardActionPanel, 210 x up to 340 dp, was BgPanel + gold border) now uses bg_side_panels (the tall side-panel texture, bronze frame with corner medallions, already used in the HUD side panels and the profile) with FillBounds; padding 14 -> 18/20 dp so text clears the frame and medallions. Checked with an HTML mock at 340 and 240 dp height: frame and medallions stay clean (slightly wider at the shorter height). Compiled, not seen on a device.

## [2026-10-05] ui | Obchod: „Duplikáty → X prachu“ na střed panelu

Po otevření balíčku byl text s ikonou prachu přilepený vlevo: textura `plain_button_longer` roztáhne řádek na svou šířku a `Arrangement.spacedBy(6.dp)` řadí od začátku. Opraveno na `spacedBy(6.dp, Alignment.CenterHorizontally)` v `PackOpeningOverlay` (`ShopScreen.kt`). Text zkrácen na „Duplikáty +X“ (bez šipky) a ikona prachu přesunuta za číslo (`shopDuplicates` v cs/en + fallback). Panel má `sizeToIntrinsics = false`, takže obepíná text a není širší než tlačítko Dokončit; to je větší (15sp, padding 40×10). Odznak prachu na duplikátní kartě zvětšen (text 8 → 13sp, ikona 9 → 14dp, barva prachu místo šedé, ikona za číslem).

## [2026-10-05] ui | Profil přestavěn na záložky

`ProfileScreen.kt` přepsán. Dřív dva dlouhé scrollovací sloupce (vlevo jméno/měny/statistiky/questy/debug, vpravo ikony, skiny s vodorovným scrollem, schopnosti). Nově stejná scéna jako hlavní menu a obchod (`menu_bg`, pochodně, vlevo `ProfileInfo`, vpravo Zpět `button_6`) a ve středním rámu záložky:
- **Přehled** – jméno (Cinzel), úroveň + XP s ukazatelem, 4 dlaždice statistik (výhry, online výhry, odehráno, úspěšnost), denní úkoly jako řádky s ukazatelem postupu, odměnami a tlačítkem Převzít / přelosovat.
- **Vzhled** – podzáložky Ikona / Hrad / Hradby / Rub karet; mřížka 6 dlaždic na řádek (`LookGrid`), bez vodorovného scrollu; vybraná má zlatý rámeček a `check_icon`, pod mřížkou název vybraného skinu.
- **Schopnosti** – řádky s ikonou, popisem a tlačítkem stavu (Lv. X / cena / ZAP / VYP / PLNO); aktivní má zelený rámeček.
- **Debug** – +500 zlata, +50 drahokamů, +500 prachu, +100 XP, přepínače „všechny karty“ a „celá kampaň“.

Jen stávající textury: `plain_button` (dlaždice statistik, tlačítka), `plain_button_longer` (řádky), `plain_button_mini` (dlaždice vzhledu), `bg_separator`. Pomocný `TexturedPanel` kreslí texturu přes `matchParentSize`, takže velikost určuje obsah (ne intrinsics textury jako u `Modifier.paint`). Střed je širší než v menu (`W * 0.53`), boční sloupce se proto posouvají o `sideFix`, aby zůstaly ve výklencích pozadí.

Nové texty (cs/en + fallback): `profileTabOverview/Look/Abilities/Debug`, `profileLookAvatar/Castle/Wall/CardBack`, `profileWinsOnline`, `profileWinRate`, `questsAllDone`.

## [2026-10-05] ui | Tvorba balíčku: pruh filtrů, jedna lišta, víc místa na karty

`DeckBuilderScreen.kt`:
- **Filtr „Efekt“ odstraněn** (Útok/Obrana/Zdroje/Doly/Kombo/Rozhodnutí) i se stavem `filterCat`. Roguelike draft (`RogueScreens.kt`) má vlastní filtry a nemění se.
- **`FilterRail`** – svislý pruh u levého okraje (38dp): Zpět, 4 ikonové chipy surovin (`IconChip`), dole přepínač „jen odemčené“ (`check_icon`). Nahrazuje dva vodorovné řádky filtrů.
- **`CatalogTopBar`** – jediná lišta nad katalogem: chipy ceny 0–7+, hledání přes zbylou šířku, počet zobrazených karet. Spodní lišta (`ManaCostFilterBar`) zrušena. Nápověda hledání bez emoji (`dbSearchHint` „Hledat…“).
- **Panel balíčku** – složení + mana křivka jsou první položkou seznamu karet (odjedou se scrollem, seznam pak má celou výšku). Tlačítka Šablony / Vymazat / Aktivní balíček jsou v pevném řádku pod seznamem (dřív až na konci scrollu). Šablony se vybírají v překryvu `PresetOverlay` místo vodorovně scrollovaného řádku.
- Poměr šířek katalog : balíček 3 : 2 → 1,62 : 1 (`CATALOG_WEIGHT`), aby se vedle pruhu vešly 4 karty na řádek.

Profil: nadpis „PROFIL“ nad záložkami (Cinzel 28sp).

## [2026-10-05] ui | Tvorba balíčku: hnědé pozadí

Modročerný kámen (`deckbuild_bg`, `deckbuild_bg2`) nahrazen texturami z rodiny menu/profilu: celá obrazovka `bg_plain` (zvětšená přes `graphicsLayer`, aby kamenný rám skončil za okrajem), panel balíčku jen ztmavuje společné pozadí (textura `bg_side_panels` měla rám těsně vedle dělicí čáry a zdvojovala ji). Horní lišta katalogu i hlavička balíčku mají stejnou výšku `TOP_BAR_HEIGHT`, takže oddělovače pod nimi navazují přes svislou dělicí čáru. Lišty a pruh filtrů mají teplou tmavou `DbBar` místo `BgPanel`, dlaždice karet v katalogu `0xE60E0A08`. `deckbuild_bg` dál používá roguelike draft.

## [2026-10-05] ui | Tvorba balíčku: album se stránkami (varianta B)

Svislý pruh filtrů a scrollovací mřížka nahrazeny albem (`DeckBuilderScreen.kt`):
- **`ResourceTabBar`** – nahoře Zpět + záložky Magie / Útok / Kámen / Chaos (ikona + text). Záložka „Vše“ není: klik na aktivní záložku filtr zruší.
- **`HorizontalPager` + `AlbumPage`** – stránka = 2 řádky po 4 kartách (`CARDS_PER_PAGE = 8`), karty zmenšené tak, aby se vešly celé. Listuje se tažením nebo šipkami (`PageArrow`); změna filtru vrací na 1. stranu.
- **`AlbumCard`** – bez řádku −/+: klik přidá kopii, a když přidat nejde (zamčená, plný počet kopií, plný balíček), otevře detail; podržení otevře detail vždy (výroba, rozebrání, přidat/odebrat). Tečky kopií (`CopyDots`) jsou v rohu karty. Odebírá se klikem na řádek v seznamu balíčku nebo v detailu.
- **`CatalogBottomBar`** – cena 0–7+, hledání slova v názvu i textu karty, zámek (`lock_icon`, jen odemčené karty), číslo strany.
- **Výběr balíčku** – sloty 1/2/3 zrušeny. Klik na název balíčku v hlavičce otevře `DeckPickerOverlay` (dlaždice s `mulligan_background`: ikona, název, počet karet, „aktivní“). Výběr platného balíčku ho jako dřív nastaví aktivním.
- **Ikona balíčku** – `Deck.dominantResource()`: surovina s nejvíc kartami (bez shody na 1. místě); jinak `card_icon`. V hlavičce i ve výběru.

Poměr šířek katalog : balíček 1,5 : 1. Nový text `dbPickDeck`. Původní `CatalogCardItem` (s −/+) zůstává pro roguelike draft.

## [2026-10-05] fix | Šablona pojmenuje balíček

`GameViewModel.loadPreset` po nahrání karet přejmenuje balíček na název šablony (`renameDeck`). Dřív zůstal původní název („Balíček 2“), i když obsah byl třeba Útočník. Název se ukládá česky i s ikonou šablony, `localizedDeckName` ho přeloží.

## [2026-10-05] fix | Výběr balíčku: obsah dlaždice uvnitř rámu

V `DeckPickerOverlay` přetékal obsah dlaždice přes zdobený rám `mulligan_background` (ikona nahoře, „aktivní“ dole) – výchozí řádkování `Text` je vyšší než písmo. Řádky mají pevné `lineHeight`, ikona 30 → 22dp, dlaždice 184×124dp.

## [2026-10-05] fix | Název balíčku ze šablony bez druhé ikony

Balíček pojmenovaný po šabloně nesl její emoji („🪞 Iluzionista“) a vedle ikony převládající suroviny tak měl ikony dvě. Nový `deckTitle()` v `DeckBuilderScreen.kt` úvodní emoji při zobrazení odřízne (hlavička panelu balíčku, `DeckPickerOverlay`). Uložený název se nemění – `localizedDeckName` podle něj dál překládá a online výběr balíčku ho ukazuje celý.

## [2026-10-05] ui | Tvorba balíčku: doladění lišt alba

`ResourceTabBar`: Zpět větší (76×30dp, 9sp) a dál od okraje; záložky surovin mají pevnou šířku 82dp a sedí uprostřed zbylého místa (dřív roztažené přes celou lištu). `CatalogBottomBar`: hledání má pevnou šířku 110dp, zámek a číslo strany zůstávají vpravo. Obě lišty začínají na `BAR_INSET` (33dp), takže Zpět i chipy ceny jsou v zákrytu s levým okrajem první karty alba.

## [2026-10-06] preset | Smazány šablony Kartář a Obránce2

Z `PRESET_DECKS` odebrány „📚 Kartář“ a „🏰 Obránce2“ (dlouhodobě ~15 % výher). Zůstává 9 šablon. Texty `presetCardsmith` / `presetDefender2` a překlad v `localizedDeckName` zůstávají kvůli balíčkům, které si hráč po šabloně dřív pojmenoval.

Round robin 9 šablon (`EngineSimulation.roundRobinOfPresets`, 1000 her na dvojici, cíl 100, strop hradeb 40, start hradu 50):

| Šablona | Výhry | Bořením | Stavbou | Výškou hradu | Kola |
|---|---|---|---|---|---|
| Mágik | 71,6 % | 62,9 % | 19,1 % | 18,0 % | 20,6 |
| AI Útočník | 70,6 % | 89,1 % | 0,0 % | 10,9 % | 17,1 |
| AI Chaos | 63,8 % | 49,6 % | 29,4 % | 20,9 % | 22,4 |
| Chaos | 47,0 % | 73,9 % | 1,0 % | 25,1 % | 23,5 |
| Iluzionista | 45,8 % | 25,1 % | 38,4 % | 36,5 % | 25,0 |
| Obránce | 44,2 % | 0,1 % | 88,7 % | 11,2 % | 20,2 |
| Útočník2 | 43,9 % | 79,5 % | 0,0 % | 20,5 % | 20,5 |
| Útočník | 35,9 % | 93,6 % | 0,0 % | 6,4 % | 17,6 |
| Sabotér | 27,1 % | 20,7 % | 31,4 % | 48,0 % | 25,2 |

Nejvyhraněnější dvojice: Mágik × Sabotér 94 : 6, AI Útočník × Sabotér 95 : 5, Chaos × Sabotér 90 : 10, Mágik × Útočník 84 : 16. Mágik × AI Chaos 50,5 : 49,5; AI Útočník poráží Mágika 54 : 46 i AI Chaos 67 : 33.

## [2026-10-06] preset | AI Obránce a Kolos, hledání balíčku v simulaci

- **`EngineSimulation.deckSearch`** (`ENGINE_SIM_SEARCH="<název presetu>"`): horolezení nad herním enginem – výměna jedné kopie karty, kritérium průměr výher proti všem presetům, krok se přijme jen po opakovaném měření. Balíček drží jako stavitelský (žádná karta za útok ani s útočným efektem, ≥ 15 karet za kámen). Volby `ENGINE_SIM_SEARCH_SECONDS`, `ENGINE_SIM_SEARCH_STONES`, výstup `app/build/engine-search.txt`.
- **„🏰 AI Obránce“** – výsledek hledání ze šablony Obránce (450 s, 1117 kroků, 21 přijatých): 45 % → 82 % proti tehdejším 9 presetům. Hlavní změny: víc dolů a zdrojů (Velký kamenolom, Trifekta dolů, Rozmach těžby, Rychlá magie), Královská obnova ×2, Citadela, Temný přenos, Prastarý kolos; pryč Tunely, Pevnostní hrad, Strategická výstavba, Nedobytná pevnost.
- **„🗿 Kolos“** – balíček od uživatele kolem rituálu Prastarého kolosu.

Round robin 11 presetů (1000 her na dvojici, cíl 100, strop hradeb 40, start hradu 50):

| Šablona | Výhry | Bořením | Stavbou | Výškou hradu | Kola |
|---|---|---|---|---|---|
| AI Obránce | 78,6 % | 16,6 % | 81,0 % | 2,4 % | 17,5 |
| Kolos | 68,9 % | 61,1 % | 30,0 % | 8,9 % | 21,6 |
| Mágik | 64,8 % | 57,9 % | 23,5 % | 18,5 % | 20,6 |
| AI Útočník | 64,1 % | 90,4 % | 0,0 % | 9,6 % | 17,1 |
| AI Chaos | 58,7 % | 43,6 % | 34,9 % | 21,5 % | 21,9 |
| Chaos | 41,8 % | 73,8 % | 1,0 % | 25,2 % | 23,6 |
| Iluzionista | 41,1 % | 23,3 % | 43,9 % | 32,8 % | 24,2 |
| Obránce | 38,3 % | 0,1 % | 89,3 % | 10,6 % | 19,7 |
| Útočník2 | 36,4 % | 78,0 % | 0,0 % | 22,0 % | 20,8 |
| Útočník | 30,2 % | 93,4 % | 0,0 % | 6,6 % | 17,7 |
| Sabotér | 27,0 % | 17,5 % | 34,0 % | 48,5 % | 25,1 |

AI Obránce prohrává jen s Kolosem (44,5 %); s Mágikem 54,7 %, s AI Chaosem 56,8 %, s AI Útočníkem 91,3 %, s oběma Útočníky 97–100 %. Úder kolosu dokončuje 38 % výher Kolosu a 17 % výher AI Obránce.

## [2026-10-06] sim | Ablace Prastarého kolosu

`EngineSimulation.ablation` (karta nahrazena prázdnou, 2000 her proti každému z 10 ostatních presetů):

| Balíček | Bez karty | Výhry | Změna |
|---|---|---|---|
| AI Obránce | – | 78,8 % | |
| AI Obránce | Prastarý kolos | 66,2 % | −12,6 |
| AI Obránce | Pohlcení hradeb | 67,8 % | −11,0 |
| AI Obránce | Obnova království | 74,1 % | −4,7 |
| AI Obránce | Královská obnova (1 ze 2) | 74,7 % | −4,0 |
| AI Obránce | Citadela | 75,3 % | −3,5 |
| AI Obránce | Temný přenos | 75,5 % | −3,3 |
| Kolos | – | 68,6 % | |
| Kolos | Prastarý kolos | 41,4 % | −27,2 |
| Kolos | Pohlcení hradeb | 48,5 % | −20,1 |

Běžná silná karta má v AI Obránci hodnotu 3–5 bodů; Prastarý kolos a Pohlcení hradeb 11–13. AI Obránce bez kolosu (66 %) zůstává nad Mágikem a AI Útočníkem (~64 %).

## [2026-10-06] sim | Varianty oslabení rituálu kolosu

`EngineSimulation.costVariants`, 1000 her na dvojici, 11 presetů. Úspěšnost balíčku Kolos / AI Obránce (výchozí 69,5 / 78,3 %):

| Varianta | Kolos | AI Obránce |
|---|---|---|
| Úder: zaútočí za 100 (přes hradby) | 68,0 | 78,0 |
| Úder: zaútočí za 70 | 65,0 | 77,4 |
| Úder: hrad −50 | 63,0 | 78,0 |
| Úder: zaútočí za 50 | 58,5 | 77,2 |
| Prastarý kolos: jen hradby +20 (bez hradu +10) | 63,6 | 75,8 |
| Prastarý kolos: jen hradby +10 | 62,4 | 74,4 |
| Probuzení: bez dolů (jen zamíchá Úder) | 64,5 | 78,1 |
| Prastarý kolos hradby +10 a Probuzení bez dolů | 57,3 | 75,1 |

Ostatní presety se hýbou o 0–3 body (nejvíc Mágik a AI Chaos, +3 až +5 u nejsilnějších oslabení). AI Obránce na oslabení Úderu skoro nereaguje – jeho síla je ve stavbě, ne v rituálu.

## [2026-10-06] balance | Úder kolosu: „Zaútočí za 70“ místo „hrad −100“

Karta 142: `ac(100)` → `ap(70)` (`cards.js`, `CardPresentation.kt`, cs/en; `cards.json`, `card_data.json` a `EMBEDDED_CARDS` přegenerovány). Úder teď jde přes hradby – soupeř s hradbami 40 a hradem 50 přežije s 20 body hradu, takže stavět obranu proti rituálu má smysl. Dřív byl úder jistá výhra bez odpovědi (mimo hradby, víc než strop hradu).

Round robin po změně (1000 her na dvojici): Kolos 68,9 → 64,6 % (Úder dokončuje 38 → 27 % jeho výher), AI Obránce 78,6 → 77,1 % (Úder 17 → 6 % výher), Mágik 65,5 %, AI Útočník 63,6 %, AI Chaos 61,0 %; ostatní beze změny v rámci šumu.

## [2026-10-06] ui | Potvrzení před nahráním šablony

Výběr šablony v Tvorbě balíčku se nejdřív zeptá (`PresetConfirmOverlay`: „Použít šablonu? Šablona „X“ přepíše všechny karty v balíčku „Y“.“, Zrušit / Použít). Do prázdného balíčku se šablona nahraje rovnou. Nové texty `dbPresetConfirmTitle`, `dbPresetConfirmMsg`, `dbPresetConfirmYes`.

## [2026-10-06] sim | Podíl rychlých výher v round robinu

`EngineSimulation.roundRobinOfPresets` vypisuje navíc podíl her, které balíček vyhraje do 10. a do 12. kola. AI Obránce 5,4 % / 18,0 %, AI Útočník 4,8 % / 14,7 %, ostatní presety do 1 % / do 4 %. Podnět: hráč hlásil výhru AI Obránce v 9. kole constructed.

## [2026-10-06] ui | Tvorba balíčku: bez tlačítka „Aktivní balíček“

Tlačítko „Nastavit aktivní / ✓ Aktivní balíček“ odstraněno. Upravovaný balíček se stává aktivním sám, jakmile má 30 karet (`LaunchedEffect(editingIdx, editingDeck.isValid)` v `DeckBuilderScreen`) – po výběru hotového balíčku i po doplnění poslední karty nebo nahrání šablony. Nedokončený balíček aktivní balíček nemění. Pod seznamem zůstávají Šablony a Vymazat; označení „aktivní“ je ve výběru balíčku. Texty `dbActiveDeck` / `dbSetActive` zůstaly nepoužité.

## [2026-10-06] ui | Počet karet u „Složení balíčku“

Počet karet se přesunul z hlavičky panelu balíčku do nadpisu statistik: „SLOŽENÍ BALÍČKU  X/30“ – zeleně při 30 kartách, jinak červeně (dřív zlatě při neúplném balíčku). Hlavička teď nese jen název balíčku s ikonou a přejmenování.

## [2026-10-06] ui | Tvorba balíčku: bez spodního řádku, Šablony v hlavičce

Spodní řádek tlačítek pod seznamem karet zrušen – seznam jde až ke spodnímu okraji. Tlačítko Šablony je vpravo v hlavičce panelu balíčku. Tlačítko Vymazat odstraněno (`GameViewModel.clearDeck` zůstává nepoužité); balíček se vyprázdní odebíráním karet nebo přepíše šablonou. Název balíčku v hlavičce už nemá `weight` (dělil se o místo s mezerou a zkracoval se), jen `widthIn(max = 170.dp)`.

## [2026-10-06] ui | Tvorba balíčku: širší název balíčku, hledání u zámku

Tlačítko s názvem balíčku má minimální šířku 150dp (max 190dp). Ve spodní liště katalogu se hledání přesunulo doprava k zámku a číslu strany a je o něco širší (110 → 130dp); volné místo je mezi chipy ceny a hledáním.

## [2026-10-06] feat | Doplnění rozdělaného balíčku, constructed s nedokončeným balíčkem

- **`completeDeck()`** (`DeckGenerator.kt`): doplní balíček na 30 karet, stávající karty nechá. Drží poměr surovin, který v balíčku už je (kartu za chaos přidá jen tam, kde nějaká je), vybírá váženě s předností ceně 2–4, jen z vlastněných kopií, bez X-karet, pastí a nesbíratelných. Test `CompleteDeckTest`.
- **Odchod z Tvorby balíčku s 1–29 kartami** (tlačítko Zpět): dotaz „Balíček není kompletní“ s volbami Zůstat / Odejít / Doplnit. Doplnit zavolá `GameViewModel.autoCompleteDeck` a zůstane v editoru. `ChoiceOverlay` nahradil `PresetConfirmOverlay` (sdílí ho i potvrzení šablony). Nové texty `dbIncomplete*`.
- **Constructed s nedokončeným aktivním balíčkem** (`createInitialState`): hráčův balíček se pro hru doplní přes `completeDeck` (dřív čistě náhodnými vlastněnými kartami) a soupeř dostane šablonu jako vždy (dřív dostal při nedokončeném balíčku náhodný vyvážený balíček `balancedDeck()`). Uložený balíček se nemění.
## [2026-10-06] ui | Playing with your own deck now requires a full deck (30/30) and says so (user request). Before: the own-deck quick game silently filled an incomplete deck via completeDeck for that game, and a campaign battle silently replaced it with a random balanced deck - the player played something other than what they built. Now MainActivity.withFullDeck checks the active deck before PlayMenu -> Vlastní balíček and before every campaign battle start (opponent pick, retry, next opponent); an incomplete deck does not start the game and shows ChoiceOverlay (made internal, with Choice and deckTitle, in DeckBuilderScreen) titled "Balíček není kompletní" with the new text deckIncompletePlayMsg ("V balíčku „%s“ je %d z 30 karet. Do hry potřebuješ celý balíček (30/30).") and buttons Zavřít / Upravit balíček (deckIncompleteEdit, opens the deck builder). New strings in AppStrings, LanguagePack, cs/en. Online already blocked it (lobbyDeckNot30 when a concrete deck with fewer than 30 cards is selected). The completeDeck / balancedDeck fallbacks inside GameViewModel stay as a safety net. Super-random, roguelike and arena do not use the players deck and are unaffected. Build and unit tests pass; not seen on a device.
## [2026-10-06] ui | Deck builder card detail panel (CardActionPanel, long press on a card) redone after a user screenshot: (1) the name is centred and drawn like the name on the card - bold white with a black outline (OutlinedTitle: stroke 0.28 x font size, same ratio as ArcCardName), up to 2 lines; (2) rarity shown with the cards own gem instead of a coloured dot - RarityGem crops it from the frame overlay rarity_*.png (800x1195, gem at x 355-445, y 4-94) via Canvas.drawImage like CardCostBadge; rarity, cost with the resource icon and owned copies (card_icon) sit in one centred row; (3) section dividers are bg_separator instead of HorizontalDivider; (4) Vyrobit / Rozebrat rows lost the flat rounded boxes and the sparkle emoji baked into the strings: each row is a plain_button_longer plate with the action icon (hammer_icon / explode_icon, 18 dp), the label and the dust amount with dust_icon, then the - n + stepper; the dust balance has its own right-aligned line, the pending cost/gain a centred line with dust_icon; (5) the Hotovo / Potvrdit button uses check_icon instead of a tick character. Strings dbCraft, dbDisassemble, dbDustGain, dbDustCost, dbConfirm, dbDone no longer contain emoji or the amount placeholder for the label (cs, en, LanguagePack fallbacks). Layout checked with an HTML mock built from the real textures and icons (one- and two-line names); built, not seen on a device.
## [2026-10-06] ui | Deck builder card panel: pressing + / - on Vyrobit or Rozebrat used to add a new line with the dust cost / gain, which pushed the Potvrdit button down and out of the visible part of the scrolling panel (user report; my redesign earlier today still had that conditional line). Fixed two ways: the pending result is shown in the dust-balance line that is always there ("135 -> 95", old value muted, new value in the action colour), so nothing below moves; and the confirm button is pinned at the bottom outside the scrolling column (outer Column with padding, inner Column weight(1f, fill = false) + verticalScroll), so no content change can scroll it away. dbDustCost / dbDustGain strings are no longer used by the panel. Built, not seen on a device.
## [2026-10-06] ui | Deck builder card panel: the corner medallions of bg_side_panels.png were oval - the 336x704 image (1 : 2.1) was painted with FillBounds into a 210 x ~300 dp panel (1 : 1.4), a 1.3-1.8x horizontal stretch depending on the content height. The user asked for a squashed copy of the image; a fixed copy would only fit one height (the panel is as tall as its content: no craft rows for basic cards, two-line names), so instead the texture is drawn in three bands at a uniform scale given by the width (Modifier.sidePanelBackground, drawBehind + drawImage): the top and bottom 112 of 704 px with the corners and ornaments at their true aspect ratio, only the middle band with the straight side rails stretched vertically. No new asset. Checked with an HTML mock at 340 / 300 / 230 px next to the old stretched version: medallions round at every height, no visible seams. Built, not seen on a device. Other users of bg_side_panels (HUD side panels, online lobby) still use Crop/FillBounds at near-native ratios and were not touched.
## [2026-10-06] ui | Stretched buttons (user report: the deck-name button in the deck builder, 150-190 x 28 dp, drawn from plain_button 297x107 - corner ornaments twice as wide as tall). New shared Modifier.buttonTexture(res, colorFilter, alpha) in PlainButton.kt draws plain_button / plain_button_longer / plain_button_mini as a nine-slice: the four corners (40 of 107 px square) at one scale given by the element height, only the straight edges and the centre stretched; when the element is narrower than two corners the scale follows the width and the vertical middle stretches. Element size is still decided by an invisible paint() of the same texture, because buttons without explicit size have always been measured by the texture - layout of all screens is unchanged, only the drawing. Used in: PlainButton, PlainButtonWithIcon (all HUD / overlay / rogue / profile-setup buttons), deck-name button, deck-builder filter chips and CostChip, card panel confirm button and ActionCounter plates, ProfileScreen.TexturedPanel, reward toast, pack-opening duplicates strip, RogueBonusCard, campaign result reward boxes. Main-menu buttons (button_1..9) were already drawn at their native ratio (FillWidth) and are untouched. Checked with an HTML mock (old vs new at 9 real sizes); build and unit tests pass, not seen on a device.
## [2026-10-06] ui | Deck builder search field (user: the default flat rounded frame stuck out). New SearchField: BasicTextField whose decorationBox is a plain_button_longer plate (buttonTexture, 150 x 27 dp, same height as the cost chips) with a Canvas-drawn magnifier on the left (no such icon among the game icons; gold when a query is typed), bold text, gold cursor (the default black one was invisible on the dark bar) and the clear button as cross_icon inside the plate on the right, so the bar no longer shifts when the separate x button appeared. The deck rename field in the top bar got the same treatment (plain_button plate 150 x 28 dp, gold cursor) instead of the white-tinted box with a gold border. Built; not seen on a device, no mock.
## [2026-10-06] cards | Card 026 renamed Ostřelovač -> Odstřelovač (user; EN name is Sniper, 'ostřelovač' means one who shells). Changed in server/game/cards.js, cards.json, card_data.json, lang/cs.json and deckbuilder.html (EMBEDDED_CARDS + recomputed EMBEDDED_CARDS_VERSION). Asset names art_ostrelovac / ostrelovac.wav kept. Effects unchanged.
## [2026-10-06] campaign | Temná citadela got its own art (user supplied 11 images 496x496 in drawable/temna_citadela/). Location card: temna_citadela.png (was art_temny_ritual). Opponent portraits moved to drawable/ as citadela_rytir, _lucistnik, _carodej, _nekromant, _valecnik, _strazce, _saboter, _drak, _general, _pan and wired as cardArt of cit_knight ... cit_lord in CampaignData.kt, avatarDrawableRes + FULL_ART_AVATARS in CampaignLocationScreen.kt, and cardArt in deckbuilder.html campaign data. Emoji avatars stay as fallback. Folder removed. Built; not seen on a device.
## [2026-10-06] fix | Dismantled cards stayed in decks (user report): dismantleCard only changed the collection, so a card put into a deck and then turned into dust was still in the deck and playable. New GameViewModel.trimDecksToOwned(cardId), called from the deck builder right after each dismantle, lowers the count of that card in all three decks to CardCollectionManager.usableCopies. A deck that drops below 30 is then blocked from play by the existing full-deck check. Decks already saved with dismantled cards are NOT healed automatically (a global trim on load was skipped: it is unverified that every starter / generated deck card is in the collection); they fix themselves when the card is touched again or can be fixed by hand. Online: the server deck check is unchanged. Built, unit tests pass; not tried on a device.
## [2026-10-06] security | Basic bug/exploit review of the server (read-only, no node here) and three fixes. (1) Server crash by one message: the WS text `null` is valid JSON, msg.type threw and nothing caught it - no try/catch, no uncaughtException handler, so the process died with all games. Now non-object messages are dropped, handleMulligan / handleAction are wrapped in try/catch (error logged, GAME_ERROR to the sender), msg.data must be an object, and process.on('uncaughtException' / 'unhandledRejection') logs instead of exiting (covers game timers too). (2) Decisions accepted any chosenId: DecisionChooseType / SmartJoker / DecisionMine looked it up in CARD_MAP, DecisionBurnOpponent / FromDeck / DrawFromDeck in the whole deck (instance ids are <id>_<counter>, guessable) - a modified client could take any card in the game, e.g. Uder kolosu. _resolveDecision now nulls a chosenId that is not in pendingDecision.options (DecisionChooseResource is checked against effect.options as before). (3) buildDeckFromIds accepted any known id: now rejects isPlaceholder cards (ritual stages 141/142, Krysa, Explodovana bomba) and TrapOnDraw cards, same rule as the client deck builder; invalid deck still falls back to a random one. NOT fixed, by user decision / plan: the DEBUG profile tab stays visible to everyone for testing; identity is name + client deviceId (plan: Google Play account id, possibly cloud progress backup); server cannot verify card ownership; reconnect grace can be cancelled by another device using the same name; /crash-report unauthenticated and unlimited; cleartext ws/http. Server JS was not executed - needs deployment and a test game.
## [2026-10-06] docs | New page systems/roadmap-accounts-monetization: future plan agreed with the user - (1) Google Play Games identity verified by the server, offline play stays available without sign-in, (2) progress and economy on the server with cloud save, (3) DEBUG tab only in debug builds, (4) paid packs / gold via Google Play Billing with server-side purchase verification; plus fees, loot-box odds disclosure, open decisions and the server gaps left from today's review. Added to index. Nothing implemented.
## [2026-10-06] ui | Play menu (Hlavní menu -> Hrát): a '?' button (plain_button_mini, gold) to the right of each of the four mode buttons - Constructed, Super random, Roguelike, Campaign - opens RulesOverlay with the rules of that mode (title 'Pravidla: <mode>', scrollable text, Zavřít / tap outside). ModeRow keeps the mode buttons at their old width and centring; the '?' is offset past the column edge. New strings rulesTitle, rulesConstructed, rulesSuperRandom, rulesRoguelike, rulesCampaign (AppStrings, LanguagePack, cs, en). Numbers taken from code: constructed 50 castle / 15 wall (max 40) / win 100; super random shared 50-card deck 15/15/15/5, 30 / 15 (max 50) / win 70; roguelike RogueConfig (20 cards, budget 20, 12 battles, castle 30 carried over, +5 heal, 2 / 3 card picks, 3 rerolls, win target maxCastle + 15, min 70); campaign per-opponent values, first-win reward. These texts must be updated when the rules change. Built; not seen on a device.
## [2026-10-06] ui | Roguelike deck building now IS the deck builder (user request). RogueDraftScreen is a thin wrapper over DeckBuilderScreen(rogue = true); the old screen (scrolling grid, four filter rows, flat save-slot boxes with a floppy emoji) is gone. In rogue mode the screen edits the three roguelike decks (GameViewModel.roguePresets, same prefs keys rogue_preset_N so saved ones carry over) directly with auto-save like constructed decks - new setRogueCardCount, renameRoguePreset (names persisted as rogue_preset_name_N), rogueSlot / setRogueSlot (selected deck, persisted, rebuilds rogueDraft which startRogueRun reads). Deck size is RogueConfig.DECK_SIZE (20) instead of 30 everywhere on the screen (counter, deck picker, add limits); the rarity budget blocks adding a card that would exceed RogueConfig.BUDGET and is shown under the card count in the composition box; the Sablony button is replaced by ZAHAJIT RUN, enabled only for a complete deck in budget; leaving with an unfinished deck asks nothing. startRogueRun also re-checks budget and owned copies; trimDecksToOwned trims roguelike decks too. Behaviour change: rogue catalog now shows all cards with the lock filter (as constructed) instead of owned only, and crafting / dismantling works from there. New for both modes: rarity filter - four gem chips (RarityChip, crop of the card frame) in the top bar next to the resource filter, which shrank from labelled buttons to icon chips to make room. Built, unit tests pass; not seen on a device.

## [2026-10-06] ui | Citadela níž, výhra vyšším hradem v pravidlech, rozpočet roguelike

- **Temná citadela:** všech 10 soupeřů má v `ART_SHIFT_Y` (`CampaignLocationScreen.kt`) posun artu o 20 % dolů – hlavy postav byly u horního okraje pod drahokamem rámu.
- **Otazníky v menu Hrát:** do všech čtyř pravidel (`rulesConstructed/SuperRandom/Roguelike/Campaign`, cs + en + fallback) doplněn bod „Když oběma dojde balíček a oba ukončí tah bez zahrání karty, vyhrává vyšší hrad. Stejně rozhodne konec 99. kola.“ (odpovídá `GameViewModel`: oba čekali + oba balíčky prázdné → `resolveByHp`; `GameState`: kolo > 99).
- **Rozpočet v roguelike balíčku:** řádek ve stylu nadpisu „Složení balíčku“ – „ROZPOČET“ zlatě verzálkami, hodnota „20 / 20 BODŮ“ 11sp tučně, zeleně v rozpočtu a červeně nad ním (dřív 9sp zlatě, malými písmeny).

## [2026-10-06] ui | Oddělovač pod nadpisem Profil a Obchod

Pod nadpis „PROFIL“ (`ProfileScreen.kt`) a „BALÍČKY“ (`ShopScreen.kt`) přidán oddělovač `bg_separator` – stejný jako `LobbyDivider` v lobby multiplayeru. V obchodě odstraněn obrázek balíčku `deck_logo` nad nadpisem.

## [2026-10-06] release | Verze 0.5.0

`versionName` 0.4.2 → 0.5.0, `versionCode` 9 → 10 (`app/build.gradle.kts`), záznam v `CHANGELOG.md`. MINOR: nové karty (rituál kolosu), pravidla constructed 50 / 100 / hradby 40, album v Tvorbě balíčku, profil na záložky. `PROTOCOL_VERSION` beze změny.

## [2026-10-06] ui | Výraznější číslo verze v hlavním menu

Verze vpravo dole (`MenuScreen.kt`): světlá béžová `TextPrimary` na 75 % místo ztlumené `TextMuted` na 45 %, písmo 9 → 10sp.
## [2026-10-07] ui | Settings screen redone on game textures (user: nothing vibe coded): the title got the bg_separator underline like the Profile screen; each setting sits on a plain_button_longer plate (SettingsPlate, nine-slice buttonTexture); the Material Slider is replaced by GameSlider - groove = plain_button_longer 12 dp, thumb = plain_button_mini 22 dp with a gold dot, gold fill, tap and horizontal drag anywhere in the row (pointerInput, rememberUpdatedState); percentage in gold; language buttons have a fixed 30 dp height and mark the selected language with a gold outline instead of dimming the others to 50 %. Profile -> Schopnosti: a scroll rail on the right (ScrollRail: dark groove with bronze edge, gold thumb sized to the visible share, hidden when everything fits) so it is clear the list scrolls; the list got 11 dp end padding for it. Built; not seen on a device.
## [2026-10-07] skins | Nine new card backs (user supplied card_Back*.png, 256x416; capital letters are not valid in Android resource names). Renamed: card_Back1-4 -> card_back_frame_4 ... _7 (plain styles, continuing the existing numbering), card_Back_goblin / _baziny / _trpaslik / _citadela / _drak -> card_back_goblin / card_back_baziny / card_back_trpaslik / card_back_citadela / card_back_drak. Wired into cardBackSkinDrawable (GameCardView), CARD_BACK_SKINS and cardBackLabel (ProfileScreen, new strings cardBackStyle '%d', cardBackGoblin / Swamp / Dwarf / Citadel / Dragon in AppStrings, LanguagePack, cs, en) and the server whitelist KNOWN_CARD_BACKS (until the server is deployed, opponents online see the default back for the new ones). The five themed backs are meant as rewards for beating the boss of a campaign location - mapping recorded in CARD_BACK_BOSS_REWARDS (skin -> location id) but NOT enforced: by user decision all backs are unlocked for everyone for now. Built; not seen on a device.
## [2026-10-07] campaign | Campaign opponents use the card back of their location: new CampaignOpponent.aiCardBackSkin (default card_back_frame), set per location next to the castle / wall skins - goblins card_back_goblin, swamp card_back_baziny, dwarves card_back_trpaslik, citadel card_back_citadela, dragon location card_back_drak. GameScreen passes it to GameBattlefield as opponentCardBackResId (it passed nothing before, so the AI always had the default back): opponent hand strip and the burn / steal loss animation. Quick game and roguelike opponents keep the default back. Built; not seen on a device.
## [2026-10-07] ui | Scroll rail in the other scrolling lists (user request). The rail from Profile -> Schopnosti became a shared modifier in the new ScrollRail.kt: Modifier.scrollRail(ScrollState) and scrollRail(LazyListState) draw the dark groove with a bronze edge and the gold thumb over the right edge of the viewport (drawWithContent, must stand before verticalScroll) and reserve SCROLL_RAIL_RESERVE = 11 dp of content width; nothing is drawn when the content fits. The lazy version estimates position and thumb length from the visible items (average item size x item count) and snaps to the bottom at the end. Used in: Profile tabs Prehled, Vzhled (tile width now computed without the reserve), Schopnosti, Debug; mode rules overlay in the Play menu; the scrolling game log (LogOverlay / side log); deck list in the deck builder (also roguelike); leaderboard. Not added to full-screen forms (online lobby, campaign result). Built; not seen on a device.
## [2026-10-07] feature | First version of an interactive tutorial (user request; started from Profile -> DEBUG -> 'Spustit tutorial' for now). GameViewModel.startTutorial starts a campaign battle against the first campaign opponent (gob_scout) with tutorialActive = true; startCampaignBattle got a tutorial parameter, so any normal campaign start (incl. Retry) turns it off. In the tutorial the player gets the fixed 30-card TUTORIAL_DECK (same composition as the starter deck Zacatecnik) instead of the active deck. New TutorialOverlay.kt: a plate at the top centre of GameScreen (plain_button_longer), hidden during mulligan / game over / review, that does NOT block the game underneath. Nine steps: goal (with the real win target), castle and wall, resources and mines, 'play a card' (waits for the first player action - a played or discarded card counted from cardHistory - or for the turn passing), opponent turn (ends itself when the player is active again), combo, discard (drag up, once per round), ending the turn, done. Info steps advance with a button, 'End tutorial' is always available. Strings tut* in AppStrings, LanguagePack, cs, en. Known limits: no highlighting of the UI elements the text talks about, steps do not force a specific card, the mulligan is not explained by the tutorial, and a tutorial win counts as a normal campaign win over gob_scout (defeated flag + first-win reward). Built, unit tests pass; never run on a device.
## [2026-10-07] security | Two leftovers from the 2026-10-06 server review fixed (server.js, not executed - no node here). (1) Reconnect grace could be cancelled by anyone: a JOIN with the name of a disconnected player from a different deviceId deleted the disconnectedPlayers entry AND cleared the forfeit timer, so the original player could not return and the game did not end. Now such a JOIN is rejected with ERROR 'Prezdivka je obsazena' and the grace period runs to its end (return or forfeit); the name is reserved for the original device for at most RECONNECT_TIMEOUT_SEC (60 s). Side effect: a player who reinstalls mid-game (new deviceId) must wait out the grace period. (2) /crash-report was unauthenticated and unlimited: now max CRASH_PER_IP = 5 reports per 10 minutes per remote address (429), bodies over 64 kB are rejected with 413 instead of being truncated and saved, and only the newest CRASH_MAX_FILES = 500 reports are kept (pruneCrashLogs after each save). Still open: cleartext ws/http, public /crash-logs and /replays, identity = name + deviceId (roadmap page).
## [2026-10-07] release | v0.5.1 (user request): versionName 0.5.0 -> 0.5.1, versionCode 10 -> 11, CHANGELOG entry (new card backs incl. campaign opponents, tutorial v1 from Debug, Settings on game textures, scroll rails, two server fixes). PROTOCOL_VERSION unchanged (1). Debug build and unit tests pass; nothing in this release was seen on a device and the server changes were not executed.

## [2026-10-07] art | Ruby karet bez bílých rohů

Osm nových rubů (`card_back_baziny`, `_citadela`, `_drak`, `_frame_5`, `_frame_6`, `_frame_7`, `_goblin`, `_trpaslik`) mělo kolem zaoblených rohů neprůhledné bílé pozadí (RGB bez alfy). Pozadí odstraněno záplavovým vyplněním od okrajů (skoro bílé pixely spojené s okrajem), hrana stažena o 1 px a zjemněna, obrázky uloženy jako RGBA a oříznuty těsně na kartu (bažiny 256×412, trpaslík 256×411, ostatní 256×416). `card_back_frame_4` a starší ruby bílé pozadí neměly.

## [2026-10-07] ui | Rub karet u počítadla balíčku

Počítadla balíčků v horní liště hry (`NewTopBar` v `GameHUD.kt`) ukazují místo obecné ikony karty rub karet daného hráče: u hráče jeho zvolený rub (`playerCardBackResId()`), u soupeře nový parametr `opponentCardBackResId` – v kampani rub lokace, online rub ze soupeřova profilu (`matchInfo.opponentCardBackSkin`), jinak základní. Nový `DeckCountChip` (56×34dp, rub 16×26dp + počet) nahradil `PlainButtonWithIcon` s ikonou 9dp. Platí offline i online.

## [2026-10-07] feat | Skriptovaný tutoriál

Tutoriál (Profil → Debug) je nově celý skriptovaný zápas proti prvnímu soupeři kampaně (`TutorialOverlay.kt`):
- **Pevný průběh:** hráč vždy začíná, oba balíčky mají dané pořadí (`TUTORIAL_PLAYER_ORDER`, `TUTORIAL_AI_ORDER`, nemíchá se), pasivní schopnosti hráče se neuplatní, soupeř hraje karty z fronty (`GameViewModel.tutorialAiChoice`, zavěšeno před `aiChooseAction`).
- **Kroky `TUTORIAL_STEPS`** (16): mulligan (vyměnit Draka) → cíl hry, hradby, suroviny → Mobilizace (kombo) + Silný úder → tah soupeře (Goblin) → Palisáda → soupeř Mobilizace + Ogr → zahodit Zoufalého žolda (+3 útok) → Rychlý útok + Ogr → soupeř Zoufalý žold → Ohnivá koule přímo do hradu = výhra ve 4. kole.
- **Vynucení:** `tutorialExpect` (`TutExpect.Mulligan / Play / Discard / Info / Opponent`). `playCard`, `discardCard`, `waitTurn`, `endPlayerTurn` a `toggleMulliganCard` ignorují cokoli, co krok nečeká; „Hrát bez výměny“ je v mulliganu vypnuté. Správná akce posune krok.
- **Zvýraznění:** `Modifier.tutorialGlow` (zlatý pulzující rám) – karta v ruce (`HandPanel.tutorialCardBaseId`), karta a tlačítko Vyměnit v mulliganu (`MulliganOverlay.forcedCardBaseId`, text kroku v `tutorialHint`), hrad / hradby / soupeřův hrad (`NewBattlefield.tutorialTargets`), panel surovin, tlačítko Pokračovat.
- **Pojistky:** „Ukončit tutoriál“ kdykoli vypne skript a hra pokračuje volně; když karta, kterou krok chce, není v ruce, tutoriál se ukončí sám.
- **Test `TutorialScriptTest`:** přehraje skript nad herním enginem – každá karta je v ruce a zaplatitelná, soupeř zahraje celou frontu, skript končí zničením hradu. Spadne při změně ceny/efektu karet 012, 007, 010, 051, 001, 132, 047, 003, 046.

Nové texty `tutMulligan`, `tutPlayMobilize`, `tutPlayStrike`, `tutOpponentAgain`, `tutWallHit`, `tutPlayPalisade`, `tutOpponentCombo`, `tutDiscardMerc`, `tutPlayQuick`, `tutPlayOgre`, `tutFinisher`. Staré `tutPlayCard`, `tutCombo`, `tutDiscard`, `tutEndTurn`, `tutDone` zůstaly nepoužité.

## [2026-10-07] ui | Tutoriál: doladění po prvním průchodu

- **Destička s textem** je užší (max 290dp) a úplně nahoře: překrývá „Kolo“ a „Váš tah“ v horní liště místo středu bojiště se zahranou kartou a nezasahuje do odznaku soupeřova hradu.
- **Zásoby a doly zvlášť** (17 kroků): `TutTarget.RES_AMOUNTS` zvýrazní bílá čísla zásob vpravo, `RES_MINES` zlatá čísla dolů vlevo (`NewResourcePanel.glowAmounts / glowMines`), každý krok má vlastní text (`tutResources`, nový `tutMines`).
- **„Combo“ místo „Kombo“** ve všech českých textech (tutoriál i `catCombo`).
- **Jen karta ze skriptu vypadá hratelně** – ostatní karty v ruce nemají rámeček hratelné karty (`HandPanel.tutorialCardBaseId`, prázdný řetězec = krok žádnou kartu nečeká).
- **Rychlé líznutí (QUICK_DRAW)** se v tutoriálu neuplatní ani na druhém místě v `finishTurn` – hráč s touto schopností dostal ve 2. kole kartu navíc.

Celý tutoriál projet na zařízení přes adb od mulliganu po obrazovku vítězství.
## [2026-10-08] ui | Card-back miniature (user: the back next to the deck counter looked stretched / squashed). The 16 x 26 dp image had the right aspect ratio, but a whole 256 x 416 back scaled to ~42 px wide is a smudge - the detailed frame eats the area and the motif is unreadable. New CardBackMini (GameCardView.kt): draws a centre crop of the back (62 % of the width = the centre medallion) whose aspect always equals the target, with FilterQuality.High, clipped to a card shape with 3 dp corners and its own 1 dp bronze border. No new assets, works for every back. Used by DeckCountChip in the top bar (18 x 28 dp) and by CardBack (opponent hand strip, 22 x 32 dp), which until now stretched the back 12 % wider with FillBounds. Compared with an HTML mock at phone density for all 12 backs (old vs crop 0.62 vs 0.8; 0.62 chosen). Built; not seen on a device.
## [2026-10-08] feature | Pack opening rebuilt as a three-act ceremony (user: make buying and opening exciting, done properly). DATA (CardCollectionManager, PlayerProfile): packs are now bought into a stash - PlayerProfile.unopenedPacks - with buyPacks(1 / 5 / 10) and opened one at a time with openStoredPack; the content is rolled at opening, saved immediately (cards are owned even if the app dies mid-reveal). New pity rule PITY_PACKS = 10 via PlayerProfile.packsSinceLegendary: if no legendary dropped in 9 packs in a row, the guaranteed rare+ slot of the 10th is a legendary (PackResult.pityUsed). The roll is a pure function rollPack(pool, collection, forceLegendary, random) with a seedable Random; the result order is shuffled so the position in the fan does not give away the guaranteed slot; CardGain.isNew marks the first copy of a card; collectionProgress() counts owned / all deck-buildable cards; grantPacks() is ready for rewards. The old buy-and-open openPack is gone. TESTS: PackRollTest (7 tests, real cards.json): 5 cards and a rare+ in every pack, pity always yields a legendary and only on the last allowed pack, longest streak without legendary <= 9 over 3000 packs, positions do not leak the best card, duplicates -> dust with collection never above maxCopies, buying stores packs without touching the collection, collection progress. UI (new PackOpening.kt, ShopScreen): shop shows a shelf with up to three packs (deck_logo.png with a radial alpha mask - the image has an opaque black background) and a count, bounces on purchase; main button opens the stash or, with an empty shelf, buys one and starts opening; row of buy x1 / x5 / x10; odds with rarity gems and the pity line. Opening overlay: (1) sealed pack - hold ~0.85 s to charge (shake, glow, rays, progress ring, rising chime + haptic tick at each quarter; releasing lets it drain), leaving before the tear keeps the pack; (2) burst flash + screen shake, five cards fly out face down into a fan; holding a card shows its rarity as a glow without flipping (onLongPress swallowed), a tap flips it with a ceremony per rarity: common quick and quiet; rare blue ring, sparks and two notes; epic lifts, trembles, flips slower with a spark burst and arpeggio and blocks other cards meanwhile; legendary dims the other cards, rises with rotating rays, flips with a golden full-screen flash, screen shake, 54 sparks, two rings, a fanfare with ducked music and a strong haptic. New cards get a NOVA plate; duplicates darken, show '+N dust' and send dust particles along a curve to a counter in the corner. 'Flip all' reveals from the most common to the rarest. (3) summary: new cards, dust, collection X / Y, pity status, and 'Open next (N)' (or 'Buy and open' when the shelf is empty and gold suffices) so the loop continues in one tap; Back button behaves accordingly. Card backs in the fan are drawn 86 x 140 (true ratio) instead of stretched to 100 x 140. SOUND: procedural for now (SoundManager: bell with harmonics and exponential decay, noiseBurst, mix; playPackBuy / Charge / Burst / Flip / Anticipation / Reveal(rarity) / Dust) - each can later be swapped for a recorded file. Haptics use View.performHapticFeedback (no VIBRATE permission). Animated values are read in the draw / layer phase so the flash does not recompose the five cards every frame. Verified: debug build, all unit tests, static HTML mock of the sealed pack, the fan and the shelf at 800 x 360 (card glow changed from 5 visible bands to 16 thin layers after the mock). NOT verified: any motion, timing, sound or haptics - never run on a device. Not done yet (phase 3 of the proposal): daily free pack, packs as quest / campaign rewards, themed packs, collection milestones; real pack art and recorded sounds from the user.

## [2026-10-08] art | Nový obrázek balíčku v obchodě

`PackVisual` (`PackOpening.kt`) kreslí nový `pack_art.png` místo `deck_logo.png`. Dodaný obrázek (256×448, šedé pozadí, stín pod balíčkem) je vyříznutý: pozadí a stín odstraněny záplavovým vyplněním od okrajů, hrana zjemněna, oříznuto těsně na balíček (223×331, RGBA). Kruhová maska, která schovávala černé pozadí starého obrázku, už není potřeba. Používá se v obchodě (zásoba balíčků) i při otevírání. `deck_logo.png` zůstal v projektu nepoužitý.

## [2026-10-08] ui | Obchod: potvrzení nákupu balíčků

Každý nákup balíčků (1× / 5× / 10× i „koupit a otevřít“) se nejdřív zeptá – `BuyConfirmOverlay` v `ShopScreen.kt`: počet balíčků, cena s ikonou zlata, kolik zlata zbyde, tlačítka Zrušit / Koupit. Klepnutí mimo okno nákup zruší. Otevření balíčku ze zásoby se neptá (nic nestojí). Nové texty `shopBuyConfirmTitle`, `shopBuyConfirmCount`, `shopBuyConfirmLeft`.
## [2026-10-09] ui | Roguelike end-of-run screen (RogueEndScreen) redone on game textures (user: the flat box and the 'button' with won battles looked vibe coded). The rounded gradient panel with a coloured border on a radial-gradient background is replaced by the same scene as the campaign result: bg_campaign with the stone frame, content inside the campaign insets, title + bg_separator. 'Won battles X / 12' is now a plain stat with trophy_icon instead of a gold-bordered box that read as a button, and under it a row of 12 markers in three acts (shield_icon for a battle, larger skull_icon for the boss of each act; won ones lit, the rest dimmed). Back-to-menu button has a fixed size on plain_button_longer. Built; not seen on a device.
## [2026-10-09] fix | AI played a discounted Zrcadlo (C41, from Chaoticky mudrc) that looked like a plain card with no effect (user report, offline). Cause: Mirror cards in the AI hand get the art / description / sound of the player's last card only in updateMirrorCards at the START of the AI turn; Chaoticky mudrc is a combo card, so the Zrcadlo it generated entered the hand mid-turn, missed that refresh and was revealed and logged with its bare art and text. The effect itself is resolved in applyEffects from player.lastPlayedCard and did not depend on the refresh. Fix: updateMirrorCards(ai.hand, player.lastPlayedCard) is now also called after every card the AI plays (next to the existing updateCloneCards), which covers cards generated by decisions and cards drawn during a combo chain. Player side already refreshes after each decision. Not reproduced in a running game - found by reading the code; built, unit tests pass.
## [2026-10-09] feature | Peek under the discard pile (user request). Dragging the last-played card slot on the battlefield left or right slides the older cards out from under the top one; releasing the finger springs them back onto the pile. Up to PILE_PEEK_MAX = 6 cards. The k-th card (1 = right under the top) travels with the finger until it reaches k steps and stays there, so a longer drag leaves more cards lying behind each other; the step is two thirds of a card, reduced so that all six fit inside the battlefield. The top card stays in place. Each revealed card looks like the top one (ring colour by action and owner, cross / burn icon). The battlefield keeps the list itself (pileUnder: every card that was shown on top goes under the next one), so it works the same offline, online and in the replay viewer without new data from the view models; it is cleared when a new game starts and is empty after resuming a saved game. Drawn only while peeking; the offset is read in the layer phase. Built, unit tests pass; not tried on a device.
## [2026-10-09] feature | Discard-pile peek changed per user: the TOP card now travels with the finger (the player knows it, it may sit under the finger) and the older cards trail behind it like a spread fan - the k-th card is k steps behind (offset = max(0, |pull| - k * step)), so the oldest stay on the pile and more cards peel off the further the drag goes; at the limit (6 steps) all six are spread. Before, the top card stayed and the older ones slid out. Built; not tried on a device.
## [2026-10-09] ui | Pack opening after the first real screenshot from the user: the rarity glow of the revealed cards was too wide and strong - every card had a halo reaching 34 % of a card width, so neighbouring cards merged into one coloured blob. drawCardGlow got a reach parameter and the glow now scales with rarity: common 9 % reach / 0.20 intensity (was 0.30), rare 13 % / 0.42 (was 0.62), epic 26 % / 0.80, legendary unchanged 34 % / 0.95 with rays. Duplicates are darkened less (black veil 0.50 -> 0.30): in the screenshot the duplicate legendary looked dimmed by mistake - the veil is intentional for duplicates but was too heavy. Built; change not seen on a device.
## [2026-10-09] fix | Game log blamed the wrong player for an overdrawn card (user report): when the opponent's hand overflowed during MY turn (my Studna vedomosti / DrawBoth made both draw), the log said that I burned the card. The actor of a burn was simply whoever played the card. Now an overdrawn card is logged as burned by the player whose hand overflowed. Offline (GameViewModel): the log entries for cards the opponent lost are written after applyEffects, when overdrawIds is known (onOverdrawBurn fires after onOpponentCardLost) - player's played card and discard effect, and mirrored for the AI's played card and discard effect via recordOpponentLoss(selfInflicted). Online (OnlineLobbyViewModel): CARD_LOST already carries fromOverdraw from the server; the client now uses it to pick the actor on both sides - no server change, no protocol change. The centre-slot display, hand-strip ghosts and the 'Spalene a ukradene' list are unchanged (an overdraw forced by the opponent's card still counts as a card lost to the opponent). Real burns and steals keep the acting player as the actor. Built, unit tests pass; not tried in a game.

## [2026-10-09] ui | Nahlížení pod odhazovací balíček: vidět 4/5 karty

Krok vějíře při tažení odhazovacího balíčku je 4/5 šířky karty (`PILE_PEEK_VISIBLE = 0.8`, dřív dvě třetiny, ale stažené tak, aby se vešlo všech 6 karet – ve výsledku asi polovina). Aby se karty vešly, vějíř se rozevírá od středu na obě strany: vrchní karta jede ve směru tahu poloviční rychlostí prstu a zbytek balíčku ustupuje opačně. Počet odhalitelných karet se řídí šířkou bojiště (`pileMaxUnder`, na telefonu 4 starší karty + vrchní), pamatuje se dál 6.

## [2026-10-09] perf | Trhání hry: přetečená grafická paměť

Hlášeno: občas hra při roztahování odhazovacího balíčku spadne na pár snímků za sekundu. Zachyceno živě na telefonu (kolo 16, plná ruka 8 karet):
- `RenderThread` 93–100 % CPU, hlavní vlákno 3–7 % → nejde o skládání UI, ale o vykreslování.
- `dumpsys gfxinfo`: medián snímku 150 ms (~6 fps), „Slow issue draw commands“ u každého snímku – **i v klidu, bez tažení**. Tažení to jen zviditelnilo.
- Textury v GPU cache 99,8 MB při limitu 121 MB („Max resource usage“). Po chvíli se cache uvolnila a snímky se vrátily na 13 ms.

Příčina: grafická paměť těsně pod stropem. Jakmile se do ní potřebné textury nevejdou, vyhazují se a nahrávají znovu každý snímek. Karta se kreslí z velkých bitmap (rám `card_frame_*` 800×1195 = 3,8 MB, překryv `rarity_*` stejně, art), k tomu pozadí po 6,3 MB. Vějíř přidával až sedm dalších plně kreslených karet.

Opravy:
- **Karty vějíře jako vrstvy** (`CompositingStrategy.Offscreen` v `GameBattlefield.kt`): každá se nakreslí jednou do vlastní malé textury a při tažení se jen posouvá, místo aby se sedm karet kreslilo z velkých bitmap každý snímek.
- **Karty vějíře žijí po celé gesto** (`fanOpen` místo prahu `|pull| > 0,5 px`), posun je obyčejný stav měněný přímo v obsluze tažení (bez korutiny na každou událost), návrat jednou animací.
- **`art_default.png` a `art_beranidlo.png` zmenšeny** z 1059×1486 na 400×560 jako ostatní arty (6,3 MB → 0,9 MB v paměti každý, soubory 2,0 a 2,5 MB → 0,3 a 0,4 MB).

Měření tažení ve hře po opravě (kolo 12, vějíř 4 karet, 8 karet v ruce): medián 12–13 ms, 90. percentil 14 ms, 99. percentil 18 ms. Textury v cache 93 MB – **strop 121 MB je pořád blízko**, zásek se může vrátit jinde (plná ruka + animace). Trvalé řešení: zmenšit `card_frame_*` a `rarity_*` (8 × 3,8 MB) a velká pozadí.

## [2026-10-09] feat | Oživené pozadí savany (goblinský tábor)

Předloha v `anim_savanna/` (`savanna_src.webp`) je stejný obrázek jako stávající `castle_background_goblin.png`, takže se pozadí nemění – přibylo jen oživení `SavannaAmbience` v `GameBattlefield.kt`, kreslené pro `castle_background_goblin`: mihotání vzdáleného ohně (tři průhledné přechody) a tři sloupce stoupajícího kouře (po třech obláčcích). Pozice jsou v pixelech obrázku 1200×400 s přepočtem na ořez `ContentScale.Crop`.

Zvolena nenáročná varianta z `anim_savanna/HANDOFF.md`: žádný animovaný soubor (96 snímků celého pozadí by se 20× za sekundu nahrávalo do grafické paměti, která je už teď u stropu – viz záznam o trhání výše), žádná textura navíc, čas se posouvá 20× za sekundu. Vlnění trávy, keřů, hadrů a oblohy z hotové animace se v této variantě nedělá. Server ani id pozadí se nemění (`castle_background_goblin` zůstává v náhodném výběru, v kampani u goblinů i online).

První verze byla na zařízení skoro neviditelná (oheň a kouř zabírají na displeji jen pár desítek pixelů a kouř je v obrázku už namalovaný). Zesíleno: větší a jasnější oheň s jiskrami, tmavší a vyšší kouř unášený větrem (5 obláčků na sloupec), pomalé prosvítání slunce uprostřed oblohy a 14 zrnek prachu táhnoucích nad trávou přes celou šířku. Po zpětné vazbě: čas se posouvá každý snímek (při 20 krocích za sekundu se prach viditelně trhal) a přibyla **tráva ve větru** – šest ploch trávy (`SAVANNA_GRASS`, mnohoúhelníky z `animate.py`) se překresluje z obrázku pozadí po dlaždicích 24×6 px, každá posunutá do strany podle procházející vlny; bližší tráva víc. Nehybné pozadí pod nimi zakrývá mezery, ořez na mnohoúhelník drží pohyb mimo kameny a ploty.

Měřeno na zařízení v zápase s goblinem (klid, 4 s): medián snímku 13 ms, 99. percentil 16 ms, žádný pomalý snímek; hlavní vlákno ~43 % a vykreslovací ~39 % jednoho jádra, protože se obrazovka překresluje každý snímek. Obrázek pozadí se načítá v původní velikosti 1200×400 (ověřeno v logu), textury 59 MB.

## [2026-10-09] feat | Oživené pozadí bažin, společný základ pro oživení pozadí

- **Společný základ** (`GameBattlefield.kt`): `BattlefieldAmbience(backgroundResId)` vybere scénu podle pozadí, `BackgroundAmbience` drží čas a plátno, `AmbienceScope` nabízí `glow(x, y, poloměr, barva, alfa)` a `sway(plochy trávy)` v pixelech obrázku 1200×400. Savana (`savannaScene`) na něj byla převedena beze změny vzhledu. Další pozadí = nová funkce scény + řádek ve `when`.
- **Bažiny** (`swampScene`, `castle_background_swamp`): šest bludiček namalovaných v obrázku pulzuje a pohupuje se, deset světlušek bloudí nad trávou a vodou, šest pásů mlhy táhne nízko nad vodou, měsíc za mraky sílí a slábne i se svitem na mracích, odlesky na hladině, tráva na ostrůvku a březích (`SWAMP_GRASS`, slabší než v savaně).

Měřeno na zařízení v kampani proti Magické žábě (klid, 4 s): medián snímku 10 ms, 99. percentil 12 ms, žádný pomalý snímek.

## [2026-10-09] feat | Oživené zimní pozadí

`winterScene` pro `castle_background_winter` (`GameBattlefield.kt`): 90 vloček ve třech hloubkách nesených větrem doprava, šest pásů sněhu hnaného při zemi, osm ledových krystalů namalovaných v obrázku (`WINTER_CRYSTALS`) se studenou pulzující září a občasným zábleskem, měsíc za mraky. Pro desítky drobných částic přibyl v `AmbienceScope` levnější `dot()` (plný kruh místo přechodu).

Měřeno na zařízení v kampani proti Horníkovi (klid, 4 s): medián snímku 9 ms, 99. percentil 13 ms, žádný pomalý snímek.

## [2026-10-09] feat | Oživená zbylá pozadí: sopka, citadela, výchozí pustina

Všech šest pozadí bojiště má teď scénu v `BattlefieldAmbience` (`GameBattlefield.kt`):
- **Sopka** (`volcanoScene`, `castle_background_vulcan`): žhnoucí kráter, kouř stáčený větrem doleva, dým v dálce, 12 míst pulzující lávy (`VOLCANO_LAVA`), 60 jisker stoupajících z lávy (`VOLCANO_EMBERS`).
- **Temná citadela** (`citadelScene`, `castle_background_citadela`): přelévající se světlo za citadelou, fialová okna, šest ptáků kroužících kolem věží, mlha na obzoru, tráva v popředí a pruh louky (`CITADEL_GRASS`), pyl nad loukou.
- **Výchozí pustina** (`wastelandScene`, `castle_background`): slunce za mraky s odrazem na pláni, mihotavé světlo na zemi pod pochodněmi, dvě doutnající ohniště s jiskrami, prach. Stávající plameny pochodní (`TorchFlame`) se nemění a kreslí se nad scénou.
- **Náhodné částice:** vločky (`WINTER_FLAKES`, 120) a prach v savaně (`SAVANNA_DUST`) se losují jednou s pevným semínkem. Dřív se počítaly z pořadového čísla a vločky padaly ve viditelných šikmých řadách.

Měřeno na zařízení (klid, 4 s, žádný pomalý snímek): sopka medián 10 ms / 99. percentil 14 ms, citadela 11 / 15 ms, pustina 12 / 14 ms, zima po znáhodnění 13 / 15 ms.

## [2026-10-09] perf | Karty ve hře: rámy a vzácnost ze zmenšených bitmap

Pokračování záznamu o přetečené grafické paměti. `CardView` (`GameCardView.kt`) kreslil rám `card_frame_*` a překryv `rarity_*` přes `painterResource` z originálů 800×1195 px (3,8 MB v GPU každý, osm vrstev přes 30 MB). Nově je bere z `rememberCardLayer()` (`CardBitmapCache.kt`): kopie zmenšená přesně na šířku `CARD_LAYER_WIDTH` = 150 dp (`CardBitmapCache.scaled`, `createScaledBitmap` s vyhlazením; na 3× displeji 450×672 px, 1,2 MB) a držená v LRU cache. `PrewarmCardLayers()` v `GameScreen` je připraví na pozadí během mulliganu; když karta přijde dřív, dekóduje se na místě.

Kvalita: karta ve hře se kreslí nejvýš 1,35× (405 px na 3× displeji), kopie má 450 px, takže se nezvětšuje. Velký náhled karty (`CardFullPreviewOverlay`, `FullCardPreview`, až 756 px) dál kreslí originál – soubory v `res/drawable` se neměnily. Obrázky karet (art 400×560) zůstávají beze změny.

Citadela: oživení pozadí se kreslí jako první vrstva bojiště (pod kartami soupeře), přelet hejna zleva doprava po zkoušce odstraněn, zůstali ptáci kroužící kolem věží.

Měřeno na zařízení (paměť textur v GPU, `dumpsys gfxinfo`, limit 121 MB):
- tutoriál na savaně, 4 karty v ruce: 59,1 MB → 23,6 MB
- pozdní hra, plná ruka: 93–100 MB (stav, ve kterém se hra sekala) → 31,5 MB

Snímek 14 ms, 99. percentil 16 ms, žádný pomalý snímek; vytížení procesoru beze změny (hlavní vlákno ~65 %, vykreslovací ~55 % jednoho jádra – to dělá překreslování každý snímek, ne textury). Ostrost karet porovnána na stejném záběru z tutoriálu před a po ve zvětšení: bez viditelného rozdílu.

## [2026-10-09] release | Verze 0.6.0

`versionName` 0.5.1 → 0.6.0, `versionCode` 11 → 12, záznam v `CHANGELOG.md`. MINOR: oživená pozadí, skriptovaný tutoriál, výkon (zmenšené vrstvy karet). `PROTOCOL_VERSION` beze změny. Podklady `anim_savanna/` (27 MB) zůstávají mimo git.

## [2026-10-09] ui | Bitevní obrazovka: poslední kreslené rámečky pryč, sjednocené barvy

- **Odznak hradu / hradeb / ruky** (`CastleHpBadge`, `GameBattlefield.kt`): místo černého zaobleného rámečku herní destička `plain_button_longer` (168×28 dp). Hrad i hradby mají barvu strany (tyrkysová / červená), počet karet v ruce neutrální `TextPrimary` (dřív tři různé odstíny na jedné destičce). Soupeřův odznak ukazuje soupeřův rub karet (dřív vždy hráčův).
- **Pasivní schopnosti v horní liště** (`NewTopBar`): bez fialového rámečku, jen ikony 17 dp přímo na liště.
- **Počítadlo balíčku** (`DeckCountChip`): bez destičky, jen rub karty a číslo.
- **Tlačítko Ukončit tah:** záře tyrkysová jako jeho popisek a „Váš tah“ (dřív zelená `HpGreen`).

Paleta bitevní obrazovky po úpravě: zlatá (nadpisy, doly, úroveň, kolo), pergamenová `TextPrimary` (čísla), tyrkysová (hráč a jeho akce), červená (soupeř) + barvy surovin.

## [2026-10-09] art | Barevné sladění textur herního UI

Textury bitevní obrazovky tvořily dvě barevné rodiny (měřeno, medián odstínu hnědé v HSV):

| Textura | Odstín před | Sytost před | Odstín po | Sytost po |
|---|---|---|---|---|
| `bg_top_bar` (kůže + rám) | 17° | 0,78 | 25° | ~0,65 |
| `hand_background` (dřevo) | 17° | 0,85 | ~23° | ~0,72 |
| `bg_separator` | 17° | 0,42 | ~26° | 0,38 |
| `bg_side_panels` | 30° | 0,56 | 26° | 0,62 |
| `plain_button*` (beze změny) | 32° | 0,5 | – | – |

Horní lišta, dřevo ruky a oddělovač byly červenohnědé (17°) s výrazně červeno-oranžovým rámem lišty; boční panely a destičky tlačítek žlutohnědé až bronzové (30–32°). Po úpravě mají velké plochy teplou hnědou kolem 23–26° a světlé rámy a odlesky bronzově zlatou kolem 33° (jako rohy `plain_button`); červený obrys konců horní lišty je zlatý. Tyrkysové kameny v rozích bočních panelů a ostatní nehnědé pixely se nemění.

Postup je ve skriptu `tools/grade_ui_textures.py <zdroj> <cíl>` (posun odstínu podle jasu pixelu, 60 % místní odchylky odstínu zachováno, aby textura nezplacatěla). Originály jsou v gitu před tímto commitem. Textury se používají i mimo bitvu (Tvorba balíčku, Profil, Nastavení, Obchod, online lobby, roguelike, přehrávač) – změna se projeví i tam.

## [2026-10-09] ui | Pevná šířka údajů v odznaku hradu, panel karty v Tvorbě balíčku

- **Odznak hradu / hradeb / ruky** (`CastleHpBadge`): každý údaj má pevně široké místo (63 / 50 / 33 dp podle nejdelší hodnoty „100/105“, „40/40“, „8/8“), destička 178 dp. Řádek se už neposouvá, když číslo přejde z dvouciferného na jednociferné.
- **Panel zvětšené karty** (`CardActionPanel`, `DeckBuilderScreen.kt`): obsah má nahoře 33 dp a dole 34 dp odstup od rámu (dřív 20 dp), takže název sedí pod horními medailony a tlačítko Hotovo nad spodními ornamenty; tlačítko je navíc o 8 dp užší z každé strany. Maximální výška panelu 340 → 366 dp.

## [2026-10-09] release | Verze 0.6.1

`versionName` 0.6.0 → 0.6.1, `versionCode` 12 → 13, záznam v `CHANGELOG.md`. PATCH: barevné sladění textur a úpravy UI. `PROTOCOL_VERSION` beze změny.

## [2026-10-09] ui | Panel zvětšené karty se nemusí rolovat

`CardActionPanel` (`DeckBuilderScreen.kt`): maximální výška 366 → 404 dp, mezery mezi řádky 10 → 8 dp, odstup od rámu 31 dp nahoře i dole. U karty s řádky Vyrobit a Rozebrat přetékal obsah o pár dp a vnitřek šel trochu posouvat. Rolování zůstává jen jako pojistka pro nižší displeje.

## [2026-10-09] art | Konce horní lišty ztlumené k okolním rámům

Po prvním sladění měly ozdobné konce `bg_top_bar` správný odstín (33°), ale byly sytější a jasnější než sousední rámy: sytost 0,70 / jas 0,65 proti bočním panelům 0,63 / 0,50 a oddělovači 0,53 / 0,48. Na koncích lišty (70–150 px od kraje, do ztracena) je u světlých ozdob sytost snížena o 24 % a jas o 20 %, nejjasnější odlesky v rozích o dalších 10 %. Kůže a dlouhé hrany lišty beze změny.

## [2026-10-09] ui | Odznak hradu: údaje blíž k sobě

`CastleHpBadge`: mezery mezi údaji 6 → 3 dp, pevné šířky hrad 59 dp, hradby 53 dp, karty 30 dp, destička 171 dp (dřív 63 / 50 / 33 a 178 dp). Šířky zůstávají pevné, takže se řádek při změně počtu cifer neposouvá; hradby mají šířku nastavenou tak, aby mezera před kartami odpovídala mezeře mezi hradem a hradbami.

## [2026-10-09] fix | Let zahrané karty na displejích s jiným poměrem stran

Na tabletu (1920×1200) vylétala zahraná karta zpod ruky, od spodku displeje, a přistávala pod svým místem. Pozice karet (`FlightOverlayState.sources`, `target`, `LossGhost.rect`) se měří přes `boundsInRoot()` vůči kořeni okna, ale letící karta se kreslí uvnitř herního rámu `DesignFrame`, který je na displeji s jiným poměrem stran vystředěný mezi černými pruhy – celý let byl posunutý o výšku pruhu. Nový `FlightOverlayState.origin` (poloha vrstvy letu v okně, měří ji `Spacer` ve `FlightOverlayBox`) se od pozic odečítá u letu karty i u efektů spálené / ukradené karty. Na telefonu s poměrem 19,5 : 9 jsou pruhy nulové a nic se nemění. Ověřeno uživatelem na tabletu SM-T515.

## [2026-10-09] ui | Herní log: „přelíznul“ místo „spálil“ u přelíznutí

Karta, která shořela kvůli plné ruce, má v logu sloveso `logVerbOverdrew` („přelíznul“ / „overdrew“) místo „spálil“. `LogEntry.CardEvent` má nový příznak `overdraw`.
- **Offline** (`GameViewModel`): příznak se nastavuje u všech 8 míst, kde se loguje `drawCards(...).burned`, u ztrát označených v `overdrawIds` / `dOverdrawIds` a v `recordOpponentLoss(selfInflicted = true)`. Cílené pálení (Spálená knihovna, Likvidace) a výbuch pasti zůstávají „spálil“.
- **Online** (`OnlineLobbyViewModel`): bere se `fromOverdraw` ze zprávy `CARD_LOST`. Server (`GameSession.js`) ho nově posílá u všech přelíznutí včetně vlastní karty (`ownCard`, `causedBySelf`, `selfLostCards`). Se starším serverem, který ho u vlastní karty neposílal, se přelíznutí pozná podle `causedBySelf`, nebo podle toho, že vlastní karta shořela a není to výbuch pasti.

## [2026-10-09] ui | Online log: pasivní schopnosti obou hráčů

Při `MATCH_FOUND` se herní log online zápasu (`OnlineLobbyViewModel.gameLog`) založí záznamy `LogEntry.AbilityEvent` pro soupeřovy schopnosti (`opponentActiveAbilities` ze serveru, s jeho jménem a avatarem) a pro hráčovy aktivní schopnosti z profilu – stejné řádky s ikonou, názvem a popisem jako offline (`GameViewModel.logStartAbilities`). Po návratu do zápasu přes obnovení spojení (matchInfo rekonstruované z `GAME_STATE`) se záznamy nedoplní – server v tu chvíli soupeřovy schopnosti neposílá.

## [2026-10-10] ui | Tlačítka menu: jeden rám, jeden tón, nové ikony

- `button_1..9.png` přegenerována skriptem `tools/make_menu_buttons.py`: všechna sdílejí rám z původních 6–9 (1–5 byly jiné rendery – jiný odstín i poloha medailonu), tón ikon srovnán (odstín 31,5°, sytost 0,32).
- Nová tlačítka: `button_10` kostky, `button_11` trofej, `button_12` svitek, `button_13` lebka (reliéf z herních ikon `trophy_icon`/`scroll_icon`/`skull_icon`, kostky kreslené skriptem).
- Původní soubory jsou v `tools/menu_buttons_src/` (vstup skriptu).
- Přiřazení: Tvorba balíčku = karty (7), Obchod = truhla (3), Super náhodný = kostky (10), Roguelike = lebka (13), Kampaň = svitek (12); online: Rychlá hra / Hrát znovu = palcát (2), Žebříček = trofej (11), Zpět do lobby = dveře (6), Prohlédnout hru = svitek (12).
- `button_14` věž s lešením (z `stavba_icon`) pro Constructed, aby neměl stejný hrad jako Hrát.
- `button_9` (wifi) zůstává v drawable, ale nikde se teď nepoužívá.

## [2026-10-10] ui | Multiplayer: lobby, fronta, zápas nalezen a žebříček v rámu hlavního menu

- `OnlineMpScreen.kt` přepsán. Nový sdílený rám `MenuFrame` (+ `MenuHeader`, `MenuBody`, `Medallion`, `PlateIdentity`, `RatingBlock`): pozadí `menu_bg` s pochodněmi, vlevo deska s hráčem, uprostřed záhlaví na místě loga a tělo na místě čtyř tlačítek, vpravo deska s ikonami. Tlačítka lobby tak stojí přesně tam, kde tlačítka hlavního menu.
- Lobby: Rychlý zápas / Super náhodný / Balíček · název / Žebříček; vlevo avatar, jméno a hodnocení v obou módech, vpravo počty Online a Fronta a Zpět (dveře) na obvyklém místě. „Odpojit" jako čtvrté tlačítko zrušeno.
- Balíček se vybírá v překryvu s dlaždicemi (stejný vzhled jako výběr v tvorbě balíčku); neúplné balíčky jsou ztlumené a nejdou vybrat.
- **Změna chování:** při vstupu do lobby se předvybere aktivní balíček (je-li úplný, jinak první úplný). Dřív nebyl vybraný žádný a rychlý zápas bez ručního výběru hrál s náhodným balíčkem. `OnlineMpScreen` nově dostává `allCards` a `activeDeckIndex`.
- Fronta, připojování: místo Material spinneru medailon módu s obíhajícím zlatým obloukem. Zápas nalezen: hráč na levé desce, soupeř na pravé, uprostřed VS.
- Žebříček (`LeaderboardScreen.kt`) ve stejném rámu, bez emoji; vlastní řádek zvýrazněn, na levé desce umístění hráče. Otevírá se uvnitř lobby (stav `showLeaderboard`), takže se při prohlížení neodpojuje od serveru; trasa `Screen.LEADERBOARD` v MainActivity zůstala, ale lobby ji už nepoužívá.
- Texty: nové `mpDeckRandom`, `mpOnline`, `lbRefresh`; z `lbTitle`, `lbModeSuperRandom`, `lbRetry` odstraněny emoji. `MenuButton` zkracuje dlouhý popisek výpustkou.
- Levá deska je ukotvená shora (`PlateColumn`): avatar má stejnou velikost a polohu jako v hlavním menu, takže při překlikávání menu → lobby → žebříček → fronta neposkakuje. Úspěšnost v % je jen v žebříčku, v lobby zůstal rating a bilance.
- Tlačítka módů v lobby se jmenují jako v nabídce Hrát (Constructed, Super náhodný mód) a mají otazník s pravidly online módu (`rulesOnlineConstructed`, `rulesOnlineSuperRandom`); `ModeRow` a `RulesOverlay` z PlayMenuScreen jsou nově `internal`.

## [2026-10-10] ui | Oznámení o odměnách (toast vpravo dole)

- Nadpis i odměny jsou vystředěné; emoji v nadpisech nahrazeny herními ikonami (`RewardEvent.iconRes`: výhra = `trophy_icon`, prohra = `skull_icon`, quest = `scroll_icon`).
- Splněný quest: nadpis „Quest splněn" + nový řádek `questCompletedHint` („Odměnu si vyzvedni v profilu") místo „převzít odměnu!", které vypadalo jako tlačítko (`RewardEvent.note`).
- Texty `rewardWin`, `rewardLoss`, `rewardOnlineWin`, `questCompletedNotif` bez emoji.

## [2026-10-10] ui | Hrady a hradby hráče: jednotná barva kamene, zrušena hradba „Klasická"

- `tools/grade_castles.py` přebarvil kámen 12 hradů (`castle_player`, `_2`, `_3`, `_5`–`_13`) a 5 hradeb (`wall_player2`–`6`) na jednu paletu: odstín 172°, sytost 0,19, medián jasu 0,24, světla 0,55. Dřív se odstín pohyboval od 62° (teple šedá) přes 89° (olivová) po 190° (modrá). Akcenty (svítící okna, sytější dřevo) zůstávají. Původní soubory jsou v `tools/castle_src/`.
- Tematické skiny kampaně (bažiny, citadela, drak, hory, goblin vč. `castle_player_4`) se nemění – vlastní barevnost mají záměrně.
- Barevné sladění neřeší rozdílnou kresbu a rozlišení (`castle_player`, `_2`, `_3` jsou menší a hrubší než ostatní).
- Hradba „Klasická" (`wall_player.png`) odstraněna z výběru, z náhodných skinů soupeře i z drawable. ID `wall_player` (starší profily, kampaň, výchozí hodnota serveru) se kreslí jako `wall_player2`; hradby se v profilu jmenují Hradba 1–5.

## [2026-10-11] ui | Roguelike: odměna po výhře v rozložení Tvorby balíčku

- `RogueRewardScreen` přepsán: vlevo horní lišta (Menu, Vzdát se, postup, hrad/hradby), nabízené karty a spodní lišta (Nová nabídka, nápověda), vpravo za svislou linkou hlavička „Tvůj balíček (N)" a panel balíčku.
- Panel balíčku je přímo `DeckPanel` z Tvorby balíčku (složení, mana křivka, karty podle suroviny) přes nové sdílené díly `DbDeckPanel`, `DbBackground`, `DbSeparator`, `DbVerticalSeparator`, `DbBarHeight/Inset/Color`; vlastní `RogueDeckOverview` zrušen.
- Karty se kreslí stejně jako v albu (`CardPreview`) a zvětšují se podle místa; klepnutí kartu vezme. Tlačítka „PŘIDAT" pod kartami zrušena.
- Reroll bez emoji: nový text `rogueReroll` („Nová nabídka (%d×)"), velké tlačítko hned pod kartami; spodní lišta zrušena.
- Výzva pod nadpisem velkým písmem: „VYBER KARTU  zbývá N×" (`roguePickCard`, `roguePicksLeft`). Text `rogueTapToAdd` zůstal v jazykových souborech, ale nepoužívá se.

## [2026-10-11] balance | Strop hradeb 40 ve všech módech

- `MAX_WALL` 50 → 40 (`PlayerState.kt`, `server/game/engine.js`); `GameSession.startGame` dává 40 i pro super_random, záložní hodnoty `|| 50` → `|| 40`. `CONSTRUCTED_MAX_WALL` zůstává 40, teď shodný s `MAX_WALL`.
- Kampaň: výchozí `aiMaxWall` je tím 40; dva soupeři s výslovným `aiMaxWall = 50` sníženi na 40.
- Pravidla Super náhodného módu (offline i online) uvádějí „nejvýš 40".
- Balance Super náhodného módu byla ověřována se stropem 50; se 40 simulace neproběhla.
- `deckbuilder.html` (kopie dat kampaně) má pořád výchozí strop 50 – neupraveno.
- `PROTOCOL_VERSION` beze změny: strop posílá server ve stavu hry, starší klient ho jen zobrazí.
- [2026-10-11] Roguelike odměna: pod nabízenými kartami je rámeček ve stejném stylu jako Složení balíčku a Mana křivka (tmavý podklad, tenký zlatý okraj, zaoblení 8 dp).
## [2026-10-13] campaign | Stinovy Rytir (cit_knight, first opponent of Temna citadela) redefined exactly as supplied by the user: new 32-card deck (104 x2, 115 x3, 119 x4, 136 x2, 071 x3, 046 x2, C19 x1, C28 x2, C03 x1, 084 x3, 087 x3, 076 x2, D06 x2, 048 x2 - was 30 basic attack / magic cards), aiStartMagic 2 (new), extra mine MAGIC +1 (was ATTACK +1), player win target 70 (was 62), player handicap extraMagic -1 (was -2), description without 'Zacinas s mene magii'. Castle 33, wall 15, reward 100 unchanged. All 14 card ids verified against cards.json. Same change in the campaign data of deckbuilder.html. Not simulated or played; built.
## [2026-10-13] campaign | Temny Lucistnik (cit_archer, 2nd opponent of Temna citadela) redefined exactly as supplied by the user: 44-card deck (115 x4, 123 x3, 132 x2, 008 x6, 019 x4, 022 x5, 027 x5, 012 x4, C21 x3, C45 x6, D06 x2 - was 30 cards), castle 55 (was 33), wall 15 (was 12), aiStartMagic 1 and aiStartAttack 2 (new), extra mines ATTACK +2 and CHAOS +1 (was ATTACK +1), AI starting hand 6 (was the default 4). Win target 63 and reward 110 unchanged. All 11 card ids verified against cards.json; the extra CHAOS mine is applied correctly (aiExtraMines uses ?: 0). Same change in deckbuilder.html. Not simulated or played; built.
## [2026-10-13] campaign | Temny Carodej (cit_mage, 3rd opponent of Temna citadela) redefined exactly as supplied by the user: 34-card magic / chaos deck (107 x3, 120 x2, 003 x3, C02 x2, C24 x3, C26 x3, C03 x1, C29 x2, C30 x1, C22 x5, C44 x3, C08 x3, C11 x3 - was 33 cards), castle 45 (was 35), wall 20 (was 12), player handicap extraAttack -1 (was -2). Extra mines MAGIC +2, win target 65, reward 120 and the description unchanged. All 13 card ids verified against cards.json. The deck has 14 CHAOS-cost cards and no starting chaos mine or chaos - chaos comes only from its own cards (C24 / C26 / C02 resources, C03 / C29 / C30 mines). Same change in deckbuilder.html. Not simulated or played; built.

## [2026-10-13] balance | Kampaň – Temná citadela: výhra hradem o 20 výš

- `winTarget` hráče +20 u pěti soupeřů, kde šlo vyhrát výstavbou: Stínový Rytíř 70 → 90, Temný Lučištník 63 → 83, Temný Čaroděj 65 → 85, Nekromant 65 → 85, Temný Strážce 70 → 90 (popis upraven na „Výstavba na 90").
- Pět soupeřů s `winTarget = 999` (výhra jen zničením hradu) beze změny. Cíle AI (`aiWinTarget`) beze změny.
- `deckbuilder.html` má pořád staré hodnoty.
## [2026-10-14] campaign | Temna citadela tuning (user): Stinovy Rytir castle 33 -> 43 and AI build-win target 60 -> 70 (aiWinTarget, was the default 60); Temny Lucistnik AI build-win target 60 -> 65 (castle 55 stays, so it now needs +10 instead of +5); Temny Carodej Chaos manufaktura (C22) 5 -> 3, deck 34 -> 32 cards. Player win targets (90 / 83 / 85 from yesterday's +20 commit) unchanged. deckbuilder.html synced: it still had the old player win targets 70 / 63 / 65 from before that commit - now 90 / 83 / 85 plus the changes above. Built; not simulated or played.
## [2026-10-14] ui | Card-back miniature for Citadela (user: it looked odd). The generic CardBackMini centre crop (62 % of the width) of card_back_citadela showed mostly dark grey gothic stone around a narrow crystal, which at 18 x 28 dp read as a grey smudge. New dedicated asset card_back_citadela_mini.png (120 x 180 px, 2 : 3): a tighter crop of the crystal (40 % of the width, centred at 53 % height), low-saturation stone darkened to 55 %, purple boosted (saturation x1.5, gain x1.25) and a soft purple radial glow. Made with a browser canvas from the original (no PIL here); chosen from three variants compared at phone density in the top-bar chip. CardBackMini uses a dedicated miniature when cardBackMiniOverride() returns one (drawn whole, crop 1.0); other backs keep the centre crop. Applies to the deck counter and the opponent hand strip. Built; not seen on a device.
- [2026-10-19] Mulligan (online): nadpis „Mulligan“ je vždy přesně uprostřed – vlevo od něj je neviditelné zrcadlo timeru. Dřív byl posunutý doleva o půl šířky timeru, nejvíc vidět při čekání na soupeře (timer průhledný).
- [2026-10-19] Online – Spálená knihovna apod.: soupeřovi se v ruce odkrývá jen karta, kterou sám zahrál nebo zahodil (`oppPlayedFromHand` v `OnlineGameScreen`). Moje spálená/ukradená karta má také `lastPlayedByMe = false` a dřív se odkryla na místě jeho zahrané karty, jako by ji zahrál on.
- [2026-10-19] Online – Prohlédnout hru: hrací plocha je jedna instance pro hru i prohlížení. Dřív ji přechod GAME_PLAYING → GAME_OVER složil znovu v jiné větvi `when`, plocha přišla o historii odhazovacího balíčku a vějíř pod vrchní kartou nešel roztáhnout.

## [2026-10-19] text | Kampaň: doly jednotně jako „důl"

- Pravidlo pro texty: v pravidlech a efektech vždy „důl magie / útoku / kamene / chaosu" (anglicky „magic / attack / stone / chaos mine"). Vlastní jména (Kamenolom, Výcvikový tábor, Zbrojnice) jen jako názvy karet nebo v příběhové části popisu.
- Popisy soupeřů v češtině bez anglického „mine": Trpasličí generál, Nekromant, Dračí šaman, Dračí sabotér, Jedový drak, Archon (+ záložní text Goblinského krále v `CampaignData.kt`). Upraveno v `CampaignData.kt`, `cs.json` a `deckbuilder.html`; anglické texty už byly v pořádku.

## [2026-10-16] campaign | 4th opponent of Temna citadela redefined as supplied by the user and renamed Nekromant -> Cernoknieznik (EN Necromancer -> Warlock; user: it does nothing necromantic). New 33-card deck (100 x3, 121 x2, 049 x3, 003 x5, 013 x3, 037 x3, 069 x3, 040 x3, 078 x2, D08 x3, 061 x3 - was 33 cards of 7 kinds), castle 45 (was 35), wall 20 (was 12), AI build-win target 55 (new; was the default 60, so with castle 45 it needs only +10), player win target 85 and handicap (castle -3, magic mine -1), extra mine MAGIC +1, reward 130 unchanged. Title 'Pan jedu a stinu' and description kept. id cit_necromancer and art citadela_nekromant kept on purpose so saved campaign progress (defeated / rewarded ids) stays valid. All 11 card ids verified. Name changed in CampaignData.kt, cs.json / en.json (campaignOpponents, which override the Kotlin name) and deckbuilder.html; deckbuilder.html also synced (its player win target was still 65). Built; not simulated.
## [2026-10-20] sim | Krvavy uder (100) is seen as OP and Delostrelectvo (021) as useless (user); measured in the engine under the current constructed rules (castle 50, win 100, wall cap 40), EngineSimulation.costVariants, 1000 games per pair, preset round robin (each preset average over ~10k games, SE ~0.5 pt). Reference: 100 is in 7 presets x2, 021 in one preset x1; super-random ranking had 100 at #3 (+26.0) and 021 at #43 (+12.0, average card +9). (1) Krvavy uder variants, change in avg win % of the decks that run it: cost 7 (effects unchanged) barely matters (AI Chaos -0.6, Chaos -1.1, Iluzionista -1.0, play rate 92 % -> 92 %); AP7+SC4 AI Chaos -2.2 / Chaos -2.4 / Iluzionista -2.9 / AI Utocnik -1.4; AP4+SC5 -0.3 / -2.4 / -2.3 / -2.0; AP8+SC3 -4.2 / -2.6 / -3.5 / -1.7, Kolos -3.2 (strongest nerf; decks without it gain +3..+4). (2) Delostrelectvo variants measured as the 2-copy replacement of Krvavy uder in the same decks (baseline = current Krvavy uder): current AP15 AI Chaos -10.5, Chaos -4.0, Iluzionista -4.8; AP18 -9.6 / -4.0 / -4.5; cost 5 -9.0 / -2.9 / -4.8; AP12+AC4 -7.5 / -1.4 / -3.8; AP10+AC6 -5.4 / -0.2 / -4.7; AW10+AP10 -10.0 / -1.1 / -6.0. Reading: raw attack or a lower cost does not help 021 - its 15 attack goes into walls (cap 40), while Krvavy uder's value is the wall-bypassing castle steal (damage + own castle toward the 100 target). Giving 021 a direct castle component (attack 10, castle -6) closes most of the gap. Nothing changed in the game; recommendation pending user decision.
## [2026-10-20] sim | Delostrelectvo re-measured in the ATTACK decks (user: testing it in place of Krvavy uder in chaos decks makes no sense). Swap 024 Berserk -> 021 in all presets that run Berserk: Utocnik x2, Utocnik2 x2 (and Magik x1, unavoidable with the global swap); AI Utocnik keeps its own 1 copy and also feels the effect variants. 1000 games per pair, constructed rules. Change in avg win %: current 021 (attack 15) Utocnik +4.1, Utocnik2 +6.7, AI Utocnik +0.9 - so 021 is already better than Berserk; but the AI plays it in only 53-58 % of games and late (round 13-17). Attack 18: +7.7 / +10.8 / +1.0 (played 55-63 %). Cost 5: +5.0 / +7.9 / +0.6 (60-67 %). Attack 12 + castle -4: +4.7 / +9.2 / -0.5. Attack 10 + castle -6: +4.6 / +9.2 / +0.5 (played 69-79 % of games, round 11-12). Combined attack 10 + castle -6 for 021 AND Krvavy uder attack 8 + steal 3: Utocnik +6.9, Utocnik2 +10.4, AI Utocnik 0.0, Chaos -3.4, AI Chaos -6.3, Iluzionista -5.4, Kolos -6.1, Obrance +0.3, Saboter +2.3, AI Obrance +2.1 - compresses the field (weak attack decks up, strong chaos / Kolos decks down). Nothing changed in the game.
## [2026-10-20] sim | User idea: Delostrelectvo keeps attack 15 and additionally blocks the opponent's stone mine for 1 round. EngineSimulation: fxFromCode got mine-block codes BMM / BMA / BMS / BMC<turns> (CardEffect.BlockMine). Same setup as before (024 Berserk -> 021 in Utocnik / Utocnik2 / Magik, AI Utocnik own copy; 1000 games per pair, constructed). Change in avg win % (Utocnik / Utocnik2 / AI Utocnik / Obrance): current AP15 +2.7 / +8.2 / +0.1 / -2.6 (played 53-57 % of games, round 13-17); AP15 + stone block 1 +3.0 / +10.1 / +0.1 / -5.2 (played 63-79 %, round 11-12); AP12 + block 1 -0.1 / +6.6 / -0.6 / -3.5; AP15 + block 2 +6.1 / +14.0 / +0.6 / -7.1 (84 %, round 10-11); reference AP10 + castle -6 +3.1 / +9.6 / +0.4 / -4.0. Note: the same 'current AP15' row measured +4.1 / +6.7 an hour earlier - run-to-run noise is about +-1.5. Reading: the block adds little raw strength but makes the AI play the card far more often and earlier (AiEngine scores BlockMine 7 per turn), and it hits stone builders specifically (Obrance -5.2). Nothing changed in the game.
## [2026-10-20] cards | Balance change applied (user decision after today's measurements): 021 Delostrelectvo now attack 15 AND blocks the opponent's stone mine for 1 round (was attack 15 only); 100 Krvavy uder now attack 7 + steal 4 castle (was attack 5 + steal 6). Costs and rarities unchanged (both 6 attack; EPIC / RARE). Changed in server/game/cards.js (source of truth: ap(15), bm('STONES',1) / ap(7), sca(4)), app cards.json, lang cs / en descriptions ('Zautoci za 15. Zablokuj souperuv dul kamene na 1 kolo.' / 'Zautoci za 7, ukradni 4 hradu.'), CardPresentation.kt fallback texts, deckbuilder.html (EMBEDDED_CARDS + recomputed EMBEDDED_CARDS_VERSION, CARD_EFFECTS_DB codes BLK / AP / SC). card_data.json has no effects - unchanged. Online needs the server deployed. Expected from the sims (separate runs, not measured together): Delostrelectvo gets played in ~70-80 % of games instead of ~55 %, Krvavy uder decks -1.4 to -2.9 points.
## [2026-10-20] cards | New card 143 'Velke zemetreseni' (EN Great Earthquake), variant C chosen by the user from my wall-destroying proposals: LEGENDARY, 8 attack, effects in order AttackWall 40 (= wall cap), BuildWall -40 (own walls), AttackPlayer 10 - so the 10 always lands on the castle. Desc 'Znici vsechny hradby - souperovy i tvoje. Pak zautoci za 10.' Added to server/game/cards.js (aw(40), bw(-40), ap(10)), card_data.json, app cards.json (maxCopies 1, collectible - drops from packs), lang cs / en, CardPresentation.kt, deckbuilder.html (EMBEDDED_CARDS + version, ART_MAP, CARD_EFFECTS_DB). Art is a PLACEHOLDER (art_placeholder_utok) until the user supplies art_velke_zemetreseni. AI (AiEngine): self wall loss (negative BuildWall) now costs only the walls the AI really has, at half weight (was the full amount, so bw(-40) scored -40 even with no walls - Hod cihlou -4 is slightly less penalised too); AttackWall of 30+ that wipes all walls scores 2 + walls / 3; the lethal check subtracts the card's own AttackWall from the opponent's walls before counting AttackPlayer damage. Measured (engine, constructed, 1000 games per pair, the card replaces Demon 052 x1 in Utocnik / Utocnik2 / Magik): before the AI fix it was played in only 11-27 % of games; after: cost 8 Utocnik +2.7, Utocnik2 -0.2, Magik +2.7, Obrance -3.1, Kolos -2.5 (played 17-36 % of games, round 19-25); cost 7 +3.9 / +0.8 / +3.2 / -3.8; cost 10 +2.4 / -0.6 / +1.6 / -2.7; replacing Upiri drak instead +3.8 / -0.1 / +2.5 / -3.9. Reading: comparable to the other legendary attack cards, hurts wall builders as intended, not overpowered at 8. Built, unit tests pass.
## [2026-10-20] art | Velke zemetreseni (143) got its art from the user: res/drawable/art_velke_zemetreseni.png (496 x 496 PNG, same format as the Kolos cards) replacing the placeholder in CardPresentation.kt, server card_data.json and the deckbuilder.html ART_MAP. No .webp copy in server/art (the Kolos cards have none either), so the web replay viewer has no picture for it. Built; framing (artScale 0.80, default bias) not checked on a device.
## [2026-10-20] analysis | Card pool gap analysis (191 collectible cards, placeholders and traps excluded). By type x cost: MAGIC 65 (bulk at 2-3: 33, thin at 4: 7 and 7+: 5), ATTACK 43 (cheap 0-2 only 11, 7-9 only 2), STONES 47 (cost 0-1 only 3), CHAOS 36 (only 1 common). By role: STONES has 0 damage cards and only 3 mine cards; MAGIC 0 wall / castle builders; ATTACK 0 castle builders, 1 mine card, 4 card-draw cards; only 4 cards hit walls (all ATTACK); hand / deck disruption exists only in CHAOS (10); discard effects on just 6 cards; commons are rare overall (23 of 191: MAGIC 3, CHAOS 1). Proposed 9 cards to reach 200, each aimed at a gap (Katapult, Kamenna lavina, Korist, Pleneni, Runova bariera, Arkanni boure, Rozmar osudu, Odhozeny stit, Dezerter) - see the chat of 2026-10-20; nothing added to the game.
## [2026-10-20] sim | User's combo deck 'Archmag + Momentum + Najezd' (they kill by round 9 in constructed): 104x2, 109x2, 115x2, 123x2, 128x1, 132x3, 137x2, 037x1, 046x2, 012x2, C43x2, 001x3, 027x2, C21x1, 092x1, D05x2 (30, limits ok). As the 12th deck in the engine round robin (1000 games per pair): 3.9 % wins; the AI plays Archmag in 72 % of games (round 11.5) but does not chain the turn. So the simulator cannot judge this deck - the AI scores cards one by one and never plans a draw-everything turn; the number says only that the deck has nothing without the combo. Assessment given to the user instead (no change): earliest kill is bounded by Archmag's cost 9 against one magic mine (only Rychla magie x1 / Zapomenuta poznamka x2 accelerate) and by drawing the single Archmag (about 15-17 of 30 cards seen by round 9 -> roughly 50-57 %); Momentum scales without a cap (2 + 4 per attack card this turn) and the Inspirace / Archmag draw now stacks; counterplay exists (walls absorb Momentum first, hand theft / burn, magic denial: Dvojity agent, Entropie, Jed, Pyroblast, Sabotaz) but nothing during the combo turn. Lever if it turns out too strong online: cap Momentum (e.g. max +4 x4 = 18).
## [2026-10-20] ui | Online VS intro before the mulligan rebuilt (user: it looked awful). New OnlineVersusIntro.kt replaces the old flat composables in OnlineGameScreen (dark full-screen box, emoji trophy, plain text columns). Scene: the battlefield the server picked for this match (battleBackgroundResId), darkened with a vignette and a slow zoom-out; mode title in Cinzel (CampaignTitle) with bg_separator; two boards on bg_side_panels (sidePanelBackground, now internal) fly in from the sides on a spring - avatar in a ring of the side's colour (teal me / crimson opponent), name in Cinzel with a teal / blood gradient, level (star_icon) and rating (trophy_icon) on plain_button chips, mode record wins · losses · win % (or 'first match in this mode'), separator, up to 2 passive abilities with icon plates, title and 2-line description (or 'no passive abilities'). Centre: 'VS' slams in from 2.6x with a sound (playPackBurst), white-gold flash, screen shake, breathing gold glow, ring and vertical light lines between the boards. Bottom: who starts on a plain_button_longer plate (strings without emoji), a gold bar counting down to the mulligan and 'tap to skip' - tapping now skips the intro (before it only blocked input). Total ~4.3 s + 0.4 s exit (boards slide out). New strings vsYouStart, vsOpponentStarts, vsTapToSkip, vsNoAbilities, vsFirstGame. Built; not seen on a device or online.
## [2026-10-20] ui | VS intro: passive abilities on the boards are now centred like the rest of the board (user, from the mock): icon plate + title centred on one row, the 2-line description centred under it - before they were left-aligned rows (icon left, text column right). Built.
## [2026-10-20] ui | VS intro: 'VS' was ~2 dp above the centre of its ring - Cinzel capitals sit 0.048 em above the line-box centre (cap height 700, ascent 976, descent 372 per 1000, read from the font's head / hhea / OS/2 tables), i.e. 1.9 dp at 40 sp. Offset 2 dp down. Horizontally it was already centred (CampaignTitle pads the start by the 3 sp letter spacing that trails the last letter). Built.
## [2026-10-20] ui | VS intro, checked in a mock with Compose-like Cinzel metrics: VS sits centred in its ring after the 2 dp offset; two passive abilities stacked under each other overflowed the board onto its bottom ornament (needed ~87 dp, ~67 dp free). Abilities are now side-by-side centred columns (icon plate, title, description up to 3 lines at 8 sp), ~65 dp tall. Built.
## [2026-10-20] ui | VS intro: ability columns got 10 dp extra side padding so the descriptions stay clear of the board's bottom corner medallions. Mock (800 x 360, real textures, Cinzel metrics): both descriptions of two abilities fit, content ends at 279.5 dp vs the board's inner edge at 282 dp. Built.

## [2026-10-20] ai | AI nezahazuje karty, jejichž zahození škodí

- `AiEngine.bestDiscard` (plná ruka, nic nejde zahrát) vynechává karty, jejichž efekt při zahození AI skutečně něco stojí – nový `discardHarm`: ztráta hradu, nebo hradeb, které AI má. Když jiná karta k zahození není, AI čeká (shoří jen líznutá karta). Výjimka: mrtvé karty bez efektu při zahrání (Zamořená Krysa) se zahazovat smí.
- Příčina: Pohlcení hradeb má bez hradeb nulovou hodnotu a efekt zahození „hrad −8" ho chránil jen malou penalizací, takže vycházelo jako nejslabší karta v ruce.
- Měření (EngineSimulation round robin, 150 her na dvojici): zahození, která AI stála hrad nebo hradby, 144 → 7 ze ~17 800 zahození (Pohlcení hradeb 121 → 0, Podkopané valy 7 → 0, Poslední výpad 4 → 0; zbývá jen Zamořená Krysa).
- `EngineSimulation.roundRobinOfPresets` nově vypisuje škodlivá zahození s kontextem. Test `AiHarmfulDiscardTest`.
- [2026-10-20] Online – „Hrát znovu" po zápase Constructed dostal náhodný balíček: `returnToLobby()` nuloval výběr balíčku a „Hrát znovu" hned volá `joinQueue()`, takže fronta dostala zápas bez balíčku. Výběr teď zůstává; nuluje ho až `disconnect()` (odchod z multiplayeru), aby se při dalším vstupu předvybral aktivní balíček s aktuálními kartami.
- [2026-10-20] Doplněk: Zamořená Krysa (134) nemá efekt, ale zahrát se dá (3 chaos) – tak se jí AI zbavuje. `score()` jí s plnou rukou dává 10 − cena, jinak 2 − cena; zahodit ji AI smí jen tehdy, když na ni nemá a nemá ani důl chaosu (jinak by v ruce zůstala natrvalo). Simulace: škodlivá zahození 7 → 2 (obě Krysa bez možnosti ji zaplatit).

## [2026-10-20] perf | Tablet SM-T515: sekání na savaně

- Měření na tabletu (32bitový systém, 1,8 GB RAM), bitva bez akce, `dumpsys gfxinfo`, medián snímku: savana 73 ms (14 fps), savana bez animace trávy 24 ms, celé oživení pozadí vypnuté 22 ms, bažiny 24 ms. Grafický čip sám ~16–19 ms na snímek → 60 fps tablet nezvládne ani u statické scény; úzké hrdlo savany bylo kreslicí vlákno (vydávání příkazů ~28 ms).
- Příčina: tráva ve větru (`AmbienceScope.sway`) kreslí plochu trávy po dlaždicích 24×6 px obrázku, každá je samostatné `drawImage` – na savaně několik set za snímek.
- Oprava: na slabém zařízení (`isLowEndDevice`: 32bitový systém, < 3 GB RAM nebo `isLowRamDevice`) dlaždice 48×12 (4× méně volání). Savana na tabletu 73 → 22 ms, švy mezi dlaždicemi na snímku obrazovky nejsou vidět. Telefon a výkonná zařízení beze změny.

## [2026-10-20] fix | Online Magický žolík nenabízel smrtící kartu

- Hlášeno: 11 chaosu, soupeř 21 hradu a 0 hradeb, žolík nenabídl Chaotického draka (hráč 15 + hrad 12 = 27 → zabije).
- Příčina: serverové `_scoreCardForSituation` (`GameSession.js`) porovnávalo se soupeřovým hradem každý útočný efekt zvlášť, takže smrtící karta poskládaná z více efektů vyšla slabě. Offline verze (`AiDecisions.scoreCardForSituation`) to už sčítala správně.
- Oprava: port ze `AiDecisions.kt` – podmíněné efekty se splněnou podmínkou se počítají, poškození se sčítá přes všechny efekty (zeď pohltí jen útok na hráče), stejně tak výstavba na vítěznou výšku → skóre 200.
- Ověřeno v Node na nahlášené situaci: dřív v Chaosu nejlépe Anarchie (100), drak nebyl ani mezi prvními čtyřmi; teď drak 200. Vyžaduje nasazení serveru.
- Doplněk: žolík (server i offline `AiDecisions`) přednostně nabízel Velké zemětřesení i soupeři bez hradeb. `AttackWall` se teď boduje jen do výše soupeřových hradeb (dřív vždy amount × 3 = 120) a záporné `BuildWall` (ztráta vlastních hradeb) ubírá min(ztráta, vlastní hradby) × 1,5 (dřív 0). Útok, soupeř bez hradeb: dřív Velké zemětřesení 122, teď Upíří drak 47; soupeř s 30 hradbami: Zemětřesení 60, pořád první.

## [2026-10-20] sim | Uživatelský balíček s Velkým zemětřesením (143)

- `deckbuilder.html`: karta 143 už v seznamu i v databázi simulátoru byla (ověřeno v prohlížeči, 196 karet); přegenerováno `regen_deckbuilder_cards.js` a `regen_sim_db.js` – zastaralá byla jen 142 Úder kolosu v databázi simulátoru (AC 100 → AP 70) a verze vestavěných karet.
- Balíček (30): 100×2, 104×2, 132×3, 037×2, 098×2, 059×2, 087×2, 097, 076×2, 022×2, 026×2, 056×2, 021×2, 052, 051, 078, 143. Round robin s 11 presety, 1000 her na dvojici: 61,9 % (4. z 12; AI Obránce 78,1, Mágik 63,0, AI Útočník 62,4, Kolos 61,7). 79 % výher bořením, průměrně 19,4 kola. Nejhorší proti AI Obránci (36,0), Kolosu (47,5), Mágovi (48,1).
- Ablace (2000 her proti každému): bez Zemětřesení 59,4 % (−2,1 za kartu), bez 2× Krvavý úder −6,3 za kartu, bez 2× Dělostřelectvo −6,5 za kartu.
- Výměna za jinou kartu (2000 her na dvojici): Silný úder (007) +0,9; nad limit kopií jen pro srovnání: 3. Přímý zásah (022) +1,2, 3. Dělostřelectvo (021) +3,3, 2. Drak (051) +5,5.
- AI v simulaci zahraje Zemětřesení jen v 18 % her, průměrně ve 20. kole – AiEngine ho hodnotí nízko (bourání hradeb 2 + hradby/3, vlastní hradby −40 jako penalta), takže jeho síla v rukou hráče může být vyšší, než simulace ukazuje.
## [2026-10-21] fix | 'Dostanes nahodnou kartu STAVBA' (122 Stavebni posila) gave Architekt, a mine card (user report). GiveRandomCard picked from all cards of the same COST type, but cards with AddMine are typed Dul (DOLY on the card, deriveCardType on the server), not Stavba / Utok. Now mine cards are excluded from the pool on the client (GameLogic, AddMine check) and the server (engine.js, deriveCardType !== 'Dul'). Same bug and fix for 119 Valecny pokrik ('nahodnou kartu UTOK' could give Valecny trenink). Stone cards that can no longer come: Architekt, Vez strazni, Rozsireni tezby; attack: Valecny trenink. Server needs deploying for online. Built, unit tests pass.
## [2026-10-21] fix | Card-type audit after the Stavebni posila report. The client decides 'card of type X' by Card.type (the label shown on the card, CardPresentation.kt); the server by deriveCardType (mine effect -> Dul, else by cost type). 10 cards differed, so every type-based effect (Inspirace, Cihla na cihlu, Valecne bubny, Valecny zapal, Magicky proud, Stavitel / Rekrut / Goblin saman / Chaoticky mudrc offers, Priprava, passive boosts) behaved differently online than offline: C07 Chaoticky stit, C08 Zazrak chaosu, C11 Chaos a rad (shown Stavba, server Chaos), C35 Chaoticka premena (Dul vs Chaos), C28 Chaoticka trofej, C31 Chaoticky vymenik, C41 Zrcadlo, C42 Klon (shown Chaos, server Magie), 141 Probuzeni kolosu (Magie vs Dul), 072 Zbrojnice (client typo 'Doly' instead of 'Dul' - it fell through every 'Dul' filter). Fixed: typo corrected; server deriveCardType got CARD_TYPE_OVERRIDES so it returns the shown type for those cards; GiveRandomCard (Stavebni posila, Valecny pokrik) now picks by card TYPE on both sides as its text says (Stavba / Utok), replacing this morning's AddMine-only exclusion - so chaos 'Stavba' cards can now come from Stavebni posila, mine cards cannot. Not changed: Momentum counts cards paid with ATTACK (both sides), so Valecny trenink (type Dul) still counts as an attack card for it. Server needs deploying. Built, unit tests pass.

## [2026-10-21] server | Bez balíčku uuid

- `npm audit` na serveru hlásil zranitelnost v `uuid` (jen v3/v5/v6 s vlastním bufferem; server používal `v4`). Oprava přes `--force` by povýšila `uuid` 9 → 14 (možná jen ESM, `require` by selhal). Místo toho `server.js` generuje ID vestavěným `crypto.randomUUID()` (Node ≥ 14.17, setup.sh instaluje 18+) a `uuid` zmizel z `package.json`; zbývá jediná závislost `ws`.
- Ověřeno lokálně: server startuje, 200 testovacích hráčů dostalo WELCOME za 0,7 s. Vyžaduje nasazení serveru (`npm install` při nasazení nepotřebný balíček odebere).

## [2026-10-21] server | Rozesílání počtu hráčů nejvýš 1× za sekundu, zátěžový test

- `broadcastCount()` posílal COUNT všem hráčům při každém připojení, odpojení i vstupu do fronty → zátěž rostla s druhou mocninou počtu hráčů. Měřeno lokálně (PC, ne server): 1000 botů připojených naráz čekalo na WELCOME 33 s při 100 % jednoho jádra; při samotném hraní 500 her jen ~8 % jádra, 148 MB.
- Oprava: COUNT se odešle nejvýš jednou za `COUNT_INTERVAL_MS` (1 s) s aktuálními čísly; WELCOME dostává připojený hráč dál hned.
- Nový `server/loadtest.js`: spustí vlastní instanci serveru na portu 8766 (ostrý 8765 odmítne) a N botů, kteří hrají v párech; vypíše dobu připojení, procesor, zpoždění zpracování zpráv a paměť. Instance zapisuje data a logy vedle sebe → spouštět z naklonovaného repozitáře, ne z /opt/termiti-server. `server.js` bere port z proměnné `PORT` (výchozí 8765).
- Měření na serveru (Oracle, 2 vCPU, 1 GB RAM, bez swapu; `loadtest.js`, oprava rozesílání už v kódu; boti běží na stejném stroji a berou část procesoru):

  | boti (hry) | připojení naráz | procesor při hraní | zpoždění zpráv p99 / max | paměť instance |
  |---|---|---|---|---|
  | 200 (100) | 5,5 s | 4 % jádra | 11 / 57 ms | 58 → 67 MB |
  | 500 (250) | 15,5 s | 9 % | 13 / 58 ms | 60 → 89 MB |
  | 1000 (500) | 27,5 s | 17 % | 15 / 222 ms | 60 → 99 MB |

  Hraní roste lineárně a je levné; připojení naráz trvá ~27 ms na hráče (lineárně – dřív kvadraticky), v tom je ale i práce botů na stejném stroji.
- [2026-10-21] Výsledky zátěžového testu a parametry serveru zapsány do [[systems/online]] (sekce Server hosting and capacity); index aktualizován.

## [2026-10-21] server | Limity připojení a ochrana proti botům

- `maxPayload` 16 kB (dřív výchozí 100 MB), strop 500 hráčů, 10 současných a 30 nových spojení za minutu z jedné IP, zavření spojení bez JOIN po 10 s, odpojení při > 90 zprávách/s (nad 30/s se dál jen zahazují). Hodnoty v proměnných prostředí, popis v [[systems/online]].
- Ověřeno funkčně na PC (pár spojení): 6. spojení z IP při limitu 5 odmítnuto, 3. hráč při MAX_PLAYERS=2 dostal „Server je plný", zpráva 100 kB → close 1009, spojení bez JOIN zavřeno, flood 200 zpráv → odpojeno, 11. nové spojení za minutu při limitu 10 odmítnuto. Výchozí limity na IP pak zvolněny na 10 / 30 kvůli CGNAT u mobilních operátorů.
## [2026-10-23] fix | Dismantled cards and decks (user: in roguelike and in normal decks a dismantled card must leave the deck). Dismantling in the deck builder already trimmed both constructed and roguelike decks since 2026-10-06 (trimDecksToOwned). Gaps closed: (1) decks saved before that, or built with 'unlock all' and the switch turned off, kept unowned cards - new GameViewModel.trimAllDecksToOwned() clamps every constructed and roguelike deck to CardCollectionManager.usableCopies; it runs when the deck builder opens (both modes), before a game with the own deck / campaign battle starts (MainActivity.withFullDeck, before the 30/30 check) and when the roguelike starts. Safe for the starter deck (all 13 of its cards are basic, i.e. always usable) and presets (loadPreset already filters by ownership); does nothing without a loaded profile. (2) A roguelike deck with an unowned card looked complete but 'ZAHAJIT RUN' silently did nothing (startRogueRun re-checks ownership) - now the card is removed on opening, so the deck shows 19/20 instead. (3) The copy-limit reconciliation after a game update (applyCardLimits) now trims roguelike decks too (not counted in its report). Built, unit tests pass.
## [2026-10-23] ui | Deck builder (and roguelike deck building, same screen): mine filter (user request) - an icon-only chip right after the four resource chips in the top bar, same IconChip style (plain_button_mini plate, orange outline when active). Shows cards whose type is Dul or that add / choose / convert a mine (AddMine, DecisionMine, ConvertMine); combines with the resource, rarity, cost and text filters (e.g. Magie + Doly = magic mines). The game had no mine icon, so a new mine_icon.png (96 x 96, pickaxe: steel head, wooden handle, dark outline, in the style of hammer_icon) was drawn on a browser canvas and checked inside the 30 dp chip at phone density. Built; not seen on a device.
## [2026-10-23] online | Leaderboard requests (user: switching Constructed / Super random re-fetched every time - players could hammer the server). Client (LeaderboardScreen): both modes are fetched once when the screen opens (2 requests) and kept in an in-memory LeaderboardCache; switching modes sends nothing; reopening within 60 s reuses the cache; the Obnovit button refetches both, then is disabled for 15 s with a visible countdown 'Obnovit (12)' (always enabled after an error). Server (server.js): /leaderboard now allows at most 20 requests per minute per remote address (429 above), caches each finished response for 5 s per mode + limit, and sanitises mode (normal / super_random only) and limit (1-100, NaN -> 20). The server limit is what actually protects it - a modified client could ignore the client-side cooldown. Built; server not executed (no node here).
## [2026-10-23] ui | Log -> Spalene a ukradene (LostCardsOverlay): (1) the title 'SPALENE & UKRADENE KARTY' at 20 sp Cinzel with 3 sp letter spacing is wider than the panel, wrapped to two lines and the second line was left-aligned (Text default). CampaignTitle now centres its text (TextAlign.Center) - fixes every wrapped title in the game; this title is also 18 sp so it fits one line more often. (2) The cards row scrolls sideways with no hint - new Modifier.horizontalScrollRail(ScrollState) in ScrollRail.kt (same groove + gold thumb as the vertical rail, at the bottom edge, reserves 11 dp, hidden when everything fits) applied to the row. Built; not seen on a device.

## [2026-10-23] server | Záznamy her a bezpečné ukládání hodnocení (revize kódu)

- Záznam hry (`/replay`, `/replay-data`) jen po jejím konci a bez ID zařízení; dřív šlo během hry přes ID vlastní hry číst soupeřovu ruku a ze seznamu `/replays` vytáhnout ID zařízení všech hráčů. Seznam her, crash logy a poslední hry na úvodní stránce jen se správcovským klíčem (`ADMIN_KEY` nebo `data/admin_key.txt`, vypíše `setup.sh`). Žebříček zůstal veřejný.
- `ratings.json`: zápis přes .tmp + fsync + přejmenování, předchozí verze v .bak; poškozený soubor se odloží a načte se .bak (dřív by ho první dohraná hra přepsala prázdnými daty).
- Ověřeno funkčně na PC: /replays bez klíče 403, s klíčem 200 + cookie; rozehraná hra 404, dohraná 200 bez ID zařízení; poškozený ratings.json odložen, načteno 2 hráčů z .bak. Identita hráče (falšovatelné ID zařízení) zůstává – řeší se později přihlášením přes Google Play Games.
- `.gitignore`: `server/data/*` (kromě .gitkeep) a `server/logs/`.

## [2026-10-31] display | Stolní displej CYD + `/status`

- Nový firmware `display/termiti_cyd/` pro ESP32 CYD (LVGL 9.2): přehled online / fronta / rozehrané hry / hráči celkem, žebříčky obou módů, nastavení (jas, LED, automatické listování, zapomenutí Wi-Fi). Wi-Fi přes portál `Termiti-Displej`. Vlastní převodník fontů `tools/ttf2lvgl.py` kvůli české diakritice. Popis v [[systems/desk-display]].
- Server: `GET /status` (online, fronty, hry, hráči celkem) – jen čísla z paměti, bez limitu. Do nasazení displej ukazuje jen žebříčky.
- Ověřeno: sestavení, nahrání na desku (COM3), start bez pádu, Wi-Fi portál běží (sériový výpis). Vzhled obrazovky a dotyk zatím nikdo neviděl; `/status` na serveru zatím není nasazený (živý server vrací 404).
## [2026-10-27] fix | Offline game kept running after leaving to the menu (user: left right after the mulligan and heard the opponent play Goblin and end the turn in the menu). All game coroutines (AI turn, staggered draws, decision timer, opponent-loss reveal, game-end navigation, first-turn start delay) were launched in viewModelScope, which lives as long as the app; leaving only called restartGame(), which built a new state but did not stop the running AI turn - it finished in the background with sounds and could even overwrite the new game's state. Now they run in a separate gameScope (child SupervisorJob of viewModelScope) that cancelGameJobs() cancels and recreates at the start of restartGame (also used by 'leave to menu'), startCampaignBattle, startArenaBattle, startRogueBattle, resumeRoguelike, exitArena and exitRoguelike. Online games are unaffected (server-driven; leaving forfeits). Built, unit tests pass; not reproduced on a device.
## [2026-11-05] ai | Card valuation weights rebalanced (user: Magicky zolik with 14 stone at castle 50 / 100 offered Nedobytna pevnost (walls 18 + castle 8) over Obnova kralovstvi (castle 25); its Chaos option preferred resource theft over attacks). Cause in scoreCardForSituation (zolik offer, AI zolik pick, Zakerny speh pick): a castle point was worth 10 / points missing to the target (0.2 at 50 of 100) against 1.5 per wall point, and damage 12 / opponent castle (0.24 at castle 50) against 5 per stolen resource - the constructed target 100 / castle 50 made castle and damage nearly worthless. New common scale per point: own castle (2.0 + progress to the target) x danger, castle damage 2.0 + progress towards razing it, own walls 1.5 x danger, destroyed enemy walls 1.5 (AttackPlayer now values the part the walls absorb too, walls tracked across the card's effects), resource ~1 (1.5 when below 3), steal 1.5, drain 0.8, StealCastle = damage + build value, ConvertWallToCastle = castle gained minus walls lost; instant wins (200) and mines / draws unchanged. Example castle 50 / 100: Obnova kralovstvi 5.0 -> 62.5, Nedobytna pevnost 28.6 -> 47.0; Chaos at opponent castle 50: Anarchie (steal 5 x4) 100 -> 30, Chaoticky vybuch (castle -14) 3.4 -> 35. Ported identically to the server's _scoreCardForSituation (GameSession.js, online zolik). Main AI scoring (AiEngine.scoreEffect) had the same bias via a flat base per effect (castle and walls both urgency/5 + amount/5, so a 'walls + castle' card always beat a bigger pure castle): BuildCastle now urgency + amount x 2/5, BuildWall 2 + amount / 4 (urgent low-wall and near-cap branches unchanged). Engine round robin before -> after (1000 games per pair): AI Obrance 79.5 -> 81.4, Obrance 39.5 -> 40.9, AI Chaos 58.2 -> 60.1, Chaos 42.1 -> 40.9, Saboter 29.6 -> 27.8, the rest within +-1.1 (noise ~+-1.5). Built, unit tests pass; server not executed.
## [2026-11-05] ai | Check of the new joker weights for Magie and Utok (temporary probe test, deleted afterwards; best affordable offers by scoreCardForSituation, target 100). Balanced 50/15 vs 50/15, 8 of each resource: Magie Temny prenos 50 > Pyroblast 26.6 > Kronika 24 > Ohniva koule 20; Utok Krvavy uder 30.5 > Dvojity uder 28 > Odstrelovac 25 = Velke zemetreseni 25. Opponent at 18 / no walls: Delostrelectvo 44.3 > Krvavy uder 41 > Dvojity uder 39.5. Me at 15 / no walls vs 70 / 20: Utok Velke zemetreseni 53 (my walls are 0, it razes 20 enemy walls and hits 10); Magie Temny prenos 55 (steal castle heals). Rich 14 each, enemy walls 35: Velke zemetreseni 55 > Drak 44 = Demon 44. Poor start 3 each: Ohniva koule 20 / Primy zasah 20 > Beranidlo 18. No resource-theft card wins any of these anymore; damage, castle steal and wall breaking rank sensibly. Note: Temny prenos (8 magic, steal 10 castle) is the Magie offer whenever 8 magic is available. Nothing changed.
## [2026-11-05] ai | Joker tie-break between winning cards (user: 2 stone, 3 castle missing -> it offered Posila hradu (2, castle +5) instead of Zaplata (1, castle +3, combo); both finish the build). Every winning card scored exactly 200 and maxByOrNull took the first in card order. Now a winning card scores 200 - 0.1 x effective cost + 0.05 if combo, so the cheapest (then combo) winner is offered / picked. Same in the server copy. Built.
## [2026-11-05] feature | Roguelike: difficulties, run rewards, archetype opponents (user request). (1) Four difficulties (RogueDifficulty in new RogueEnemies.kt): Učeň and Rytíř open, Vojevůdce unlocks after completing Rytíř, Noční můra after Vojevůdce (PlayerProfile.rogueCleared). They change enemy castle/walls, heal after a win, enemy deck quality, rerolls and enemy start resources; chosen in a new dialog after 'ZAHÁJIT RUN' (last choice remembered). (2) Rewards: act boss 40 / 80 gold, completion 150 gold + packs + XP, all × difficulty (Učeň 0.5 ... Noční můra 2), extra packs for the first completion of each difficulty (1 / 2 / 3 / 5); boss gold credited immediately, the end screen shows a summary (gold, packs, XP, first-clear bonus, newly unlocked difficulty) and the reward screen bar shows the difficulty. No entry fee. (3) Opponents: random balanced decks replaced by archetypes (Attacker, Mage, Defender, Colossus, Saboteur, Chaos) built from preset decks, never the same twice in a row, names per archetype and act (old per-act name lists removed). Deck quality now grows per battle instead of jumping per act (rarity caps by quality) and only part of the deck comes from the archetype (coherence 10 % -> 55 %), the rest is a random balanced deck; over-cap / banned cards are replaced by same-resource, closest-cost cards. Run saves remember difficulty, last archetype and gold earned (older saves continue as Rytíř). New EngineSimulation.rogueRuns (whole runs, AI as the player) used for tuning: full presets were far stronger than the old random decks even downgraded to commons, so coherence was lowered; final 2000 runs each: before 10.7 % completed, Učeň 22.9 %, Rytíř 9.2 %, Vojevůdce 1.3 %, Noční můra 0 % (boss 1 reached in 17 %). New RogueEnemyGenTest (deck size, caps, bans, presets exist, unlock chain). New page [[systems/roguelike]]. Built, unit tests pass; UI not seen on a device.

## [2026-11-05] fix | Roguelike: vypnutí hry během mulliganu dávalo nový mulligan

- Rozehraná bitva se ukládala až od prvního tahu (`PLAYER_IDLE` / `AI_TURN`); během mulliganu snapshot neexistoval a po zapnutí se bitva rozdala znovu.
- Nové snapshoty `MULLIGAN` (hned po rozdání v `startRogueBattle`) a `MULLIGAN_DONE` (po výměně i „bez výměny"). Obnova: `MULLIGAN` otevře stejný mulligan se stejnou rukou a pořadím balíčku, `MULLIGAN_DONE` rovnou rozjede první tah. Popis v [[systems/roguelike]].
- Snapshot se ukládá jen ve fázi BATTLE – odchod z bitvy do menu run ukončí (`exitRoguelike`), takže hra v jiném módu roguelike uložení nepřepíše.

## [2026-11-05] design | Návrh UI „bronz a tmavé dřevo" (neimplementováno)

- Ze tří variant (bronz + dřevo, zlato + kůže, železo + kámen) vybrána „bronz a tmavé dřevo". Uloženo do `design/bronze_wood/` (knihovna prvků, ukázka Profilu, pravidla stylu a paleta v README), generátor `tools/bronze_kit.py`.
- Zatím jen návrh pro další testy – do hry se nenasazuje. Otevřené body: procedurální náhled je třeba nahradit skutečnými texturami, výraznější rohové kování, méně dřeva na pozadí panelů.
- [2026-11-05] Roguelike: výhra stavbou nejméně na 100 (`RogueEnemyGen.MIN_WIN_TARGET`, dřív 70); pravidla cs/en a [[systems/roguelike]] upraveny. Verze 0.6.6.

## [2026-11-17] art | Elitní zvěd (D06) – nový obrázek

- Přegenerováno v ComfyUI (workflow krea, styly `darkmage` + `card`), vybrána varianta 1 z 4: zvěd v kapuci s napnutým lukem na skále nad nepřátelským táborem. Starý obrázek měl zdeformovaný luk.
- `art_elitni_zved.png` nově čtvercový 512×512 (generováno 1024×1024 a zmenšeno – nový standard pro arty karet); v `CardPresentation.kt` ořez jako u ostatních čtvercových artů (`artScale = 0.80f`, bez `artBiasY`). Miniatura pro serverový přehrávač `server/art/art_elitni_zved.webp` 80×112 (střed čtverce).

## [2026-11-17] art | Zoufalý žold (132) – nový obrázek

- Přegenerováno v ComfyUI (krea, `darkmage` + `card`), 512×512. Námět ze starého obrázku zachován (žoldáci u stolu, poslední mince z měšce), ale čtyři odlišné postavy: starší holohlavý kapitán s jizvou přes slepé oko, mladý zrzavý žoldák, snědý silák se spleteným vousem, lučištnice s blond copem. Dřívější pokusy měly postavy jako klony (obecný popis v promptu) a kapitán s páskou přes oko měl nesmyslný druhý pásek přes hlavu – páska nahrazena jizvou. Vybrána varianta 4.
- Ořez v `CardPresentation.kt` beze změny (byl už čtvercový, `artScale = 0.80f`).

## [2026-11-17] art | Silný úder (007) – nový obrázek

- Dřív abstraktní modrý záblesk na rozpraskané zemi (bez postavy, působil spíš jako magie). Nově obrněný bojovník v rudém plášti zarazí obří kladivo do země před sebou – kráter, výbuch kamení a prachu. Vygenerováno v ComfyUI (krea, `darkmage` + `card`), dopad kladiva posunut před bojovníka editací (Qwen Image Edit). 512×512.
- `CardPresentation.kt`: ořez jako u ostatních čtvercových artů (`artScale = 0.80f`, bez `artBiasY = -1.00f`). Miniatura `server/art/art_silny_uder.webp` 80×112 obnovena.

## [2026-11-17] art | Válečný sekyrník (017) – nový obrázek

- Dřív statická póza v hladkém 3D vzhledu, který neladil s malířským stylem ostatních karet. Nově sekerník v útoku přes hořící bojiště, sekera v rozmachu (ComfyUI krea, `darkmage` + `card`, varianta 3 ze 4; varianta 1 měla nesmyslnou sekeru s ostřím na obou koncích násady). 512×512.
- `CardPresentation.kt`: ořez jako u ostatních čtvercových artů (bez `artBiasY = -1.00f`); miniatura `server/art/art_valecny_sekyrnik.webp` obnovena.

## [2026-11-17] art | Podkopání hradeb (050) a Upír (048) – nové obrázky; verze 0.7.0

- Podkopání hradeb: dva odlišní podkopníci (starý šedovousý horník, mladý začouzený s pochodní) utíkají z tunelu pod hroutící se hradbou (varianta 4). Upír: stříbrovlasý upír na cimbuří vysává z vojáka fialovou magii (varianta 3). Oba 512×512, ořez bez `artBiasY`, serverové miniatury obnoveny.
- Dvojitý úder zatím beze změny (varianty nevybrány).
- Verze 0.7.0 – začátek práce na nové grafice karet (jednotný malířský styl, 512×512).

## [2026-11-05] balance | Preset decks updated to the user's decks (screenshots from the deck builder). Mágik is now attack-led: Magie 6 (Rychlá magie 2, Ohnivá koule 2, Vojenská základna 2), Útok 19 (Zoufalý žold 3, Odstřelovač 2, Protiútok 2, Přímý zásah 2, Berserk 2, Válečný trénink 2, Krvavý úder 2, Velké zemětřesení, Upíří drak, Drak, Démon), Kámen 5 (Velká oprava 2, Pevnost 2, Pohlcení hradeb); out: Magie, Tržiště, Hod cihlou, Pevnostní hrad. Iluzionista: Pevnostní hrad 2 -> Magický pramen 2. Útočník2: Studna vědomostí (`"115"`) -> Velké zemětřesení (`"143"`) (the user wrote 'Studna věčnosti', no such card). Engine round robin, 1000 games per pair, before -> after: Mágik 62.8 -> 68.4, Iluzionista 40.9 -> 55.7, Útočník2 36.4 -> 38.0; the others lose 0.1-6.8 points as a result (Kolos 63.4 -> 56.6, AI Chaos 59.3 -> 54.7, Sabotér 27.7 -> 24.4). Mágik is also a roguelike archetype (MAGE): whole-run simulation after the change Rytíř 10.1 % completed (9.2 % before, noise), MAGE still among the two strongest archetypes. Iluzionista stays out of the roguelike archetypes (built on Zrcadlo / Klon, which are banned for roguelike opponents). Built, unit tests pass.
## [2026-11-05] balance | Roguelike opponents may use Zrcadlo, Klon and Shapeshifter again; new Illusionist archetype (user request). The ban (ENEMY_DECK_BANLIST) dated from the first roguelike version (2026-07-21, random enemy decks) and was never measured - its only reason was a comment ('acts oddly in a random deck or the AI plays them weakly'). The AI now plays them well (Iluzionista preset 55.7 % in the preset round robin, Clone AI covered by CloneNextPlayedAiTest) and the battle save re-derives morph cards on restore. Still banned for opponents: Krádež identity and Velký zmatek (hand swap / shuffle - the player would lose the cards they picked for the battle), Skrytá bomba, X-cards (not measured). New RogueArchetype.ILLUSIONIST (preset Iluzionista, quality >= 4; Zrcadlo is epic and Klon legendary, so they survive the downgrade only at higher quality), names Kouzelník / Iluzionista / Mistr iluzí (en Conjurer / Illusionist / Master of Illusions). The simulation player may now start from the Iluzionista preset too. rogueRuns, 2000 runs each: before-difficulties 9.0 %, Učeň 22.1 %, Rytíř 8.9 %, Vojevůdce 1.0 %, Noční můra 0 % completed; Illusionist mid-strength (player wins 79.8 / 70.2 / 67.0 / 38.7 / 15.0 % at quality 0 / 3 / 6 / 9 / 12). Page [[systems/roguelike]] updated. Built, unit tests pass.
## [2026-11-05] balance | Roguelike enemy deck grows with the player's deck (user request). Measured first (temporary counters in rogueRuns, removed): battles last 17-22 rounds and the fixed 30-card enemy deck ran out in ~30-40 % of battles; in the last act the player had 38-44 cards (≈18 left at the end) while the enemy ran out in 36 % of last-boss fights (≈5 left) and could then only pass - a hidden advantage for the player. Now the enemy deck = max(30, player's deck size) (RogueEnemyGen.deckSize); rarity caps scale with the size (RarityCaps.scaledTo), the archetype share is a share of the whole deck but never more than the preset's 30 cards, the rest is random balanced filler. After: enemy ran out in 16 % of last-boss fights (≈13 left). rogueRuns, 2000 runs each: before-difficulties 8.0 %, Učeň 15.6 % (was 22.1), Rytíř 7.7 % (8.9), Vojevůdce 0.9 % (1.0), Noční můra 0 % - Rytíř still matches the old mode, no retuning needed. New test enemyDeckGrowsWithPlayerDeck. Built, unit tests pass.
## [2026-11-06] ui | Roguelike reward screen (user request): (1) the card offer is always 4 cards, also after a boss (REWARD_CARD_OFFERS_BOSS = 5 removed; a boss still gives 3 picks + the bonus). (2) Mines were not visible anywhere outside a battle - the header of the deck panel now shows, right of 'TVŮJ BALÍČEK (n)', the mines the player starts the next battle with: mine icon + resource icon and count for magic / attack / stone / chaos (0 dimmed). New RogueRun.startMines = the player's default mines (PlayerState) + boss bonus mines, the same as createRogueState uses, so a +1 mine bonus shows immediately. Built, unit tests pass; not seen on a device.
## [2026-11-06] ui | Roguelike reward offer shows rarity (user request): every offered card gets a 2 dp outline and a soft 9 dp glow in its rarity colour (same colours as pack opening, packRarityColor): common faint grey, rare blue, epic purple, legendary gold; epic and legendary pulse slowly (0.75-1.0, 1.4 s). Drawn behind the card in RewardCardRow (14 thin layers, no banding); the card scale leaves room so the panel frame does not clip the glow. Checked on a canvas mock in the browser (4 rarities side by side); built, not seen on a device.

## [2026-11-18] art | Nové arty karet čitelnější v malém (Upír, Válečný sekyrník, Elitní zvěd, Zoufalý žold, Silný úder, Podkopání hradeb)

- Problém (uživatel): v malém na kartě jsou postavy skoro tmavé siluety – postava i pozadí mají podobnou světlost (tmavé postavy na tmavě tyrkysovém pozadí), karta ilustraci ještě ztmaví přechodem (nahoře 30 %, dole 82 %).
- Vyzkoušeno na všech šesti, srovnání v herní velikosti i velké: A originál; C „reflektor" bez AI; D / D2 maska postavy z BiRefNet (ComfyUI, ~1 s, masky čisté i u skupiny čtyř žoldáků) + zesvětlení jen postavy a teplý okraj; E přesvícení přes Qwen Image Edit 2.1 (15–30 s; bez věty o zachování barev přebarvil Sekerníkovi nebe do oranžova – s větou „keep the original color palette (dark teal sky, charcoal smoke, only the small fires orange)" drží paletu); E 80 % = úprava přes originál s krytím 0,8 (kompozice sedí přesně, bez dvojitých obrysů); F img2img krea denoise 0,35 (skoro bez efektu, zrnitá textura – nepoužitelné). Uživatel: D2 nepřirozené (kromě Žoldu), vybral C pro pět karet a E 80 % + C pro Silný úder.
- C (deterministická úprava, bez AI): gamma 0,80 na RGB, S-křivka kolem 0,45 se strmostí 1,18, sytost ×1,15, eliptický reflektor se středem na postavě (poloosy 0,42 × 0,50 obrázku): uvnitř jas ×(1,28 − 0,28·d²) a teplý nádech (+0,06·(1−d) do R, polovina do G), venku ztmavení až o 22 %. Středy (x, y): Upír 0,46/0,45, Sekerník 0,50/0,45, Zvěd 0,45/0,48, Žold 0,50/0,55, Silný úder 0,52/0,50, Podkopání 0,50/0,55.
- Výstup 512×512 PNG do `res/drawable` (≈ 530–560 kB, dřív 260–380 kB) a miniatury `server/art/*.webp` 80×112 (střed čtverce) se stejnou úpravou; Zoufalý žold miniaturu na serveru dosud neměl – přidána. Zpracováno v prohlížeči (canvas), zdroje AI úprav v `Pictures/ComfyUI-Claude/art_pop_test`. Sestaveno; na telefonu zatím neviděno.

## [2026-11-18] art | Reflektor C jako workflow v ComfyUI a nástroj MCP (pro další nové arty)

- ComfyUI (192.168.125.140): uložené workflow `Reflektor_C` – LoadImage → BiRefNet (RemoveBackground) → GLSLShader „Těžiště postavy" (1×1 px, těžiště masky 64×64 vzorků) → GLSLShader „Reflektor C" (stejné operace jako ruční verze ze záznamu výše) → SaveImage; parametry jako pojmenované uzly PrimitiveFloat, popis v poznámce. Jen jádro ComfyUI, bez rozšíření; ~1 s na obrázek. Střed světla automaticky z masky + posun o 0,06 výš (těžiště stahují nohy a pláště); ruční střed jde zadat. Výsledek prakticky shodný s ručně laděnou verzí.
- Rozšíření Claude „Ollama + ComfyUI (LAN)" 2.6.0 (`Desktop/ollama-comfy-lan-2.6.0.mcpb`, zdroj `Documents/ollama-comfy-lan`): nový nástroj `comfy_art_light` – obrázek (cesta nebo odkaz na úlohu), všechny parametry reflektoru, volitelně `blend_image` (výsledek `comfy_edit` s AI přesvícením) + `blend` 0,8 = varianta „E 80 % + C". Ověřeno: workflow přes API i z rozhraní ComfyUI, větev se smícháním na Silném úderu; syntaxe JS zkontrolována (node tu není), samotný nástroj se vyzkouší po instalaci.
- Postup pro nové arty karet: vygenerovat (krea, `darkmage` + `card`) → `comfy_art_light` (většina karet) nebo `comfy_edit` s přesvícením („add a warm rim light along the edges of the character… keep the original color palette …") + `comfy_art_light` s `blend_image` (karty, kde to vyjde lépe, např. Silný úder) → 512×512 do `res/drawable` + miniatura 80×112 do `server/art`.
- [2026-11-18] Ověřeno po instalaci rozšíření 2.6.0: `comfy_art_light` na Upírovi (jen reflektor, 1,1 s), na Silném úderu s `blend_image` = soubor s AI úpravou (1,1 s) a celý řetězec `comfy_edit` → `comfy_art_light` s `blend_image` = odkaz "<job>#1" na Elitním zvědovi (3,1 s); výsledky odpovídají obrázkům ve hře.

## [2026-11-18] docs | Nástroje pro grafiku zapsané do projektu (uživatel: aby je viděla i relace na jiném PC)

- Nový kořenový `CLAUDE.md` (Claude Code ho načte v každé relaci v repozitáři): obrázky jen přes ComfyUI a rozšíření „Ollama + ComfyUI (LAN)" ≥ 2.6.0, odkaz na postup.
- Nová stránka [[systems/art-pipeline]] (index aktualizován): nástroje, styly, postup krok za krokem, reflektor C, rozměry a umístění souborů.
- V repozitáři `tools/mcp/ollama-comfy-lan-2.6.0.mcpb` (balíček rozšíření k instalaci na jiném PC) a `tools/comfy/art_reflektor_api.json` (workflow Reflektor C v API formátu).
- Styly v ComfyUI na tomto PC: `darkmage` dřív neexistoval (je jen na druhém PC) – založen a rozdělen: `darkmage` = malířský vzhled pro všechny karty, nový `herolight` = světlo na postavu (karty s postavou). Karty s budovou / předmětem jen `darkmage`, bez `card` (ten tlačí do středu velkou postavu – u Opevnění to uživatel nechce).

## [2026-11-18] art | Opevnění (029) – nový obrázek

- Dřív hrad na výšku s modrým magickým ohněm a dělníky u jeřábů ve starém 3D vzhledu. Nově zpevněný úsek hradby za soumraku: dvě věže spojené novým krytým dřevěným ochozem, světlé nové kvádry v tmavém starém zdivu, jeřáb zvedá kámen, lešení po stranách, lidé jen malí na ochozu (ComfyUI krea, styl jen `darkmage`, varianta 4 ze 4, seed 3004).
- První pokus (styl `card`) dal do středu velkého stavitele s kvádrem – uživatel nechce postavu uprostřed, téma je opevnění; proto u budov jen `darkmage` a kompozice v promptu.
- Upraveno `comfy_art_light` (reflektor C) – hradba teplejší a vystupuje z tmavého nebe; 512×512 do `res/drawable/art_opevneni.png`, miniatura `server/art/art_opevneni.webp` 80×112. `CardPresentation.kt`: `artScale = 0.80f`, bez `artBiasY` / `listBiasY` (čtvercový art). Sestaveno; na telefonu neviděno.

## [2026-11-18] art | Plamenomet (053) – nový obrázek

- Dřív moderní plamenomet s nádrží na zádech, celý obrázek do oranžova. Nově středověký ohnivý sifon: voják v železné přilbě a ožehnuté kožené zástěře, bronzová tryska s dračí hlavou na dlouhé trubce, kožená hadice ze sudu na zádech; proud ohně z dračí tlamy zapaluje nepřátelskou dřevěnou palisádu (karta boří hradby).
- Krea (`darkmage` + `card` + `herolight`, seed 5302) nakreslila zařízení i pózu správně, ale ve všech 4 variantách místo plamene jen kouř – oheň domalován přes Qwen Image Edit (náhrada kouře proudem ohně, varianta 1 ze 2, seed 77), pak `comfy_art_light`. Postup zapsán do [[systems/art-pipeline]].
- 512×512 do `res/drawable/art_plamenomet.png`, miniatura `server/art/art_plamenomet.webp` 80×112; `CardPresentation.kt`: `artScale = 0.80f` bez `artBiasX` / `artBiasY`, zvuk beze změny. Sestaveno; na telefonu neviděno.

## [2026-11-18] art | Beranidlo (020) – nový obrázek

- Dřív kryté beranidlo u hradní brány v davu vojáků, celé do oranžova, starý 3D vzhled. Nově kryté beranidlo na šesti kolech pod šindelovou stříškou s kůží, kmen na řetězech s kovanou beraní hlavou naráží do hradby, kvádry odlétají; vojáci jen menší pod stříškou (krea, jen `darkmage` – předmět jako hlavní motiv, varianta 2 ze 4, seed 2002; varianta 3 měla hradbu na opačné straně).
- Krea dala ve všech variantách hlavu s rovnými rohy dopředu (spíš býk) – přes Qwen Image Edit předělána na beraní hlavu s rohy stočenými do spirály (varianta 1 ze 2: kované železo, verze 2 měla mosazné rohy), pak `comfy_art_light`.
- 512×512 do `res/drawable/art_beranidlo.png`, miniatura `server/art/art_beranidlo.webp` 80×112; `CardPresentation.kt`: `artScale = 0.80f` (dřív 0.85) bez `artBiasY`. Sestaveno; na telefonu neviděno.

## [2026-11-18] art | Válečný pokřik (119) – nový obrázek

- Dřív abstraktní výbuch světla mezi dvěma šiky (starý styl). Nově šedivý vousatý vojevůdce s jizvami ve vlčí kožešině na skále řve bojový pokřik s mečem nad hlavou, za ním vojsko s prapory, sekerami a pochodněmi křičí v odpověď (posily = karta navíc do ruky). Krea (`darkmage` + `card` + `herolight`, varianta 2 ze 4, seed 1192).
- Meč podle uživatele dvakrát upraven přes Qwen Image Edit: nejdřív výrazně větší (varianta 1 ze 2, druhá měla jílec u ramene), pak čepel o třetinu užší (varianta 1 ze 2, druhá byla tenká jako rapír). Pak `comfy_art_light`.
- 512×512 do `res/drawable/art_valecny_pokrik.png`, miniatura `server/art/art_valecny_pokrik.webp` 80×112; `CardPresentation.kt`: `artScale = 0.80f` bez `artBiasY`. Sestaveno; na telefonu neviděno.

## [2026-11-18] art | Bojová taktika (D04) a Převaha síly (006) – nové obrázky

- Bojová taktika: dřív vojáci v útoku s modrým magickým plánem na nebi. Nově veterán kapitán (šedivé vlasy, jizva, plát, rudá šerpa) ve stanu posouvá dřevěnou figurku po válečné mapě, mladý poručík poslouchá, svíčky a lampa, venku vojsko (krea, `darkmage` + `card` + `herolight`, varianta 2 ze 4, seed 4042).
- Převaha síly: dřív abstraktní výbuch světla. Nově mohutný šampion v černém plátu s rohatou přilbou rozráží obřím kladivem štítovou hradbu, obránce padá, za ním hustá armáda s prapory (stejné styly, varianta 1 ze 4, seed 601).
- Obě `comfy_art_light`, 512×512 do `res/drawable`, miniatury `server/art/*.webp` 80×112; `CardPresentation.kt`: `artScale = 0.80f` bez `artBiasY`. Sestaveno; na telefonu neviděno.

## [2026-11-18] art | Zápalné šípy (019) – nový obrázek

- Dřív abstraktní ohnivé šípy na černočerveném pozadí. Uživatel chtěl roj zápalných šípů v letu: salva desítek šípů letí rovnoběžně zleva shora na nepřátelskou palisádu vpravo dole, každý hrot hoří a táhne ohnivý chvost, palisáda v místě zásahu hoří (krea, jen `darkmage`, varianta 3 ze 4, seed 1923).
- Zadání „swarm … in a high arc" dalo ve všech variantách vějíř šípů vyletujících z pevnosti vzhůru a bez ohně – pomohlo popsat směr („side view … parallel arrows streak diagonally from the upper left to the lower right … all pointing the same direction"). Hořela jen asi polovina šípů → Qwen Image Edit „set every arrow on fire" (varianta 1 ze 2, výraznější plameny), pak `comfy_art_light` (funguje i bez postavy).
- 512×512 do `res/drawable/art_zapalne_sipy.png`, miniatura `server/art/art_zapalne_sipy.webp` 80×112; `CardPresentation.kt`: `artScale = 0.80f` bez `artBiasY` / `listBiasY`, zvuk beze změny. Sestaveno; na telefonu neviděno.

## [2026-11-18] art | Berserk (024) – nový obrázek ve stejném motivu

- Uživatel chtěl zachovat motiv dosavadního obrázku (rohatá démonická bestie zblízka, řve s tesáky, rudé oči, drápy k divákovi, fialová mlha) jen v novém malířském stylu. Krea (`darkmage` + `herolight`, bez `card` – ten vynucuje celou postavu, tady záběr zblízka), mlha tmavě fialovo-tyrkysová; varianta 1 ze 4, seed 2401.
- Dvě opravy přes Qwen Image Edit: oči rozžhaveny do ruda se září na čelo a tváře (varianta 1 ze 2), pak ruce – uživatel si všiml chybějícího prstu na levé ruce, obě ruce dokresleny na pět prstů s drápy (varianta 1 ze 2). Pak `comfy_art_light`.
- 512×512 do `res/drawable/art_berserk.png`, miniatura `server/art/art_berserk.webp` 80×112; `CardPresentation.kt`: `artScale = 0.80f` (dřív 0.75) bez `artBiasY`. Sestaveno; na telefonu neviděno.
- [2026-11-18] Berserk bez reflektoru C – uživateli měla verze s reflektorem moc kontrastu; ve hře je obrázek po opravě rukou (rudé oči už dodávají světlo), miniatura obnovena.

## [2026-11-18] art | Válečný zápal (125) – nový obrázek

- Dřív vojsko v útoku před hořícím hradem, celé rudé a lávové. Nově zuřivý válečník (holá hlava, válečné malování přes oči, zrzavý vous, kroužková košile a kožešina) s řevem běží v čele útoku se sekerou a kulatým štítem, za ním další bojovníci; kolem sekery, paží a ramen víří oranžová chaotická magie (oranžová = chaos ve hře – karta za útočné karty přidává chaos). Krea (`darkmage` + `card` + `herolight`, varianta 4 ze 4, seed 1254).
- Chaos zesílen přes Qwen Image Edit (oranžové stuhy a jiskry kolem sekery, paží a ramen; varianta 1 ze 2), pak `comfy_art_light` – uživatel vybral verzi s reflektorem.
- 512×512 do `res/drawable/art_valecny_zapal.png`, miniatura `server/art/art_valecny_zapal.webp` 80×112; `CardPresentation.kt`: `artScale = 0.80f` bez `artBiasY`. Sestaveno; na telefonu neviděno.

## [2026-11-18] art | Náhlá smrt (101), Nájezd (C43), Déšť šípů (008) – nové obrázky

- Náhlá smrt: dřív abstraktní rudý výbuch. Nově smrtka v černých cárech s kosou, ve věži hradu za ní žhnou rudé trhliny (krea, `darkmage` + `card`, varianta 4 ze 4, seed 1014). Oči zesíleny přes Qwen Image Edit, uživateli pak záře moc silná → `comfy_art_light` s `blend_image` = úprava očí a `blend` 0.6 (záře o 40 % slabší, bez dalšího AI běhu) + reflektor.
- Nájezd: dřív vojáci u hořící brány (starý styl). Nově jezdec lehké jízdy se šátkem přes ústa, šavlí a pochodní cválá nepřátelským táborem, stany hoří (krea, `darkmage` + `card` + `herolight`, varianta 3 ze 4, seed 433) + reflektor.
- Déšť šípů: dřív šedé šípy v mracích. „Jako Zápalné šípy, ale bez ohně": odstranění ohně z jiné varianty Zápalných šípů přes Qwen Edit vymazalo i většinu šípů (zahozeno); nově vygenerováno zadáním salvy bez ohně – hustá salva šípů šikmo do palisády (krea, jen `darkmage`, varianta 1 ze 4, seed 811), Qwen Edit „add many more arrows" (varianta 1 ze 2) + reflektor.
- Vše 512×512 do `res/drawable` (`art_nahla_smrt`, `art_najezd`, `art_sipy`), miniatury `server/art/*.webp` 80×112; `CardPresentation.kt`: `artScale = 0.80f` bez posunů ořezu (Déšť šípů měl výchozí měřítko). Sestaveno; na telefonu neviděno.
- [2026-11-18] Oprava: Náhlá smrt po smíchání s AI úpravou (blend 0.6) byla rozmazaná – Qwen Edit generuje v 1024 a zmenšuje, s originálem nesedí na pixel; nahrazeno novou úpravou se střídmou září očí (bez míchání) + reflektor. Déšť šípů měl po „add many more arrows" šípů přehnaně – nahrazeno úpravou „add just a few more arrows, about ten" + reflektor.

## [2026-11-18] art | Rabování (130) – nový obrázek; Déšť šípů (008) znovu jako opravdový déšť

- Rabování: dřív pokladnice se zlatem (starý styl). První pokus (nájezdník s páskou přes oko) působil pirátsky, druhý (vojáci s vozíkem kořisti) „jako převoz věcí". Nově plenění vesnice v noci: voják v železném klobouku s pytlem a svícnem vybíhá z hořící chalupy, další vylézá dveřmi s kořistí, jiný táhne truhlu, utíkají slepice a vesničan (krea, `darkmage` + `card` + `herolight`, varianta 3 ze 4, seed 1323) + reflektor.
- Déšť šípů: salva šikmo do palisády uživateli nesedla – „šípy by měly být jako déšť, že prší z nebe". Nově šípy padají z bouřkového nebe skoro svisle, hroty dolů, na ochoz hradeb, obránci se krčí pod štíty (krea, jen `darkmage`, varianta 3 ze 4, seed 823) + reflektor. Zadání: „arrows plunge steeply down from the sky like heavy rain, nearly vertical, every arrow pointing downward".
- 512×512 do `res/drawable` (`art_rabovani`, `art_sipy`), miniatury `server/art/*.webp` 80×112; `CardPresentation.kt`: Rabování `artScale = 0.80f` bez `artBiasY`. Sestaveno; na telefonu neviděno.

## [2026-11-18] art | Poslední vzdor (055), Válečné bubny (027), Rychlý útok (001) – nové obrázky

- Poslední vzdor: dřív vojáci před hořící branou se blesky (starý styl). Nově šedivý zraněný rytíř stojí na troskách proražené hradby mezi padlými druhy, meč vzhůru, za ním roztrhaný prapor, dole přesila (krea, `darkmage` + `card` + `herolight`, varianta 3 ze 4, seed 553) + reflektor.
- Válečné bubny: dřív samotné bubny na rudém pozadí. Nově mohutný bubeník (holá hlava, spletený vous, tetování) buší do velkého bubnu na kopci, pod ním pochoduje vojsko (stejné styly, varianta 3 ze 4, seed 273). Povzbuzení znázorněno přes Qwen Image Edit: z bubnu se šíří rudo-zlaté pulzující kruhy a zbraně vojska chytají rudou záři (rudá = útok ve hře; varianta 1 ze 2) + reflektor.
- Rychlý útok (sdílí soubor `art_zakladni_utok`): první pokus (šermíř ve výpadu) se nelíbil; nově bleskový přepad – zrzavá velitelka v zeleném plášti vede přepadovou četu z mlhy na nepřátelské stany (stejné styly, varianta 3 ze 4, seed 123) + reflektor.
- Vše 512×512 do `res/drawable`, miniatury `server/art/*.webp` 80×112; `CardPresentation.kt`: `artScale = 0.80f` bez posunů ořezu (Rychlý útok dřív bez měřítka), zvuky beze změny. Sestaveno; na telefonu neviděno.

## [2026-11-18] art | Momentum (123), Hod cihlou (098), Jed (049) – nové obrázky

- Momentum: dřív rudý vír nad lávou. Nově obrněný rytíř na obrněném koni v trysku se sklopeným kopím v čele klínu jízdy (krea, `darkmage` + `card` + `herolight`, varianta 2 ze 4, seed 1232) + reflektor.
- Hod cihlou: dřív samotná zářící cihla. První pokus (voják vytrhává cihlu z vlastní hradby) uživatel nahradil makrem: detail ruky v koženém návleku mrští cihlou, vzadu rozbitá hradba s pochodní (krea, jen `darkmage`, varianta 2 ze 4, seed 992). Cihla přes Qwen Image Edit předělána na středověkou (ručně dělaná, nepravidelné hrany, šedohnědá hlína s maltou – původně moderní pálená; varianta 1 ze 2) + reflektor.
- Jed: dřív lahvička mezi lebkami ve sytě zeleném stylu. První pokus (travička s dýkou) uživatel nahradil čistým lektvarem: baňka se zářícím zeleným jedem, pára, rulík, lebka (krea, jen `darkmage`, varianta 1 ze 4, seed 501). Pára šla přes korkovou zátku – Qwen Edit zátku odstranil (pára z otevřeného hrdla) a jed zezelenal (varianta 1 ze 2); uživatel vybral verzi bez reflektoru.
- Vše 512×512 do `res/drawable`, miniatury `server/art/*.webp` 80×112; `CardPresentation.kt`: `artScale = 0.80f` bez posunů ořezu, zvuk Jedu beze změny. Sestaveno; na telefonu neviděno.

## [2026-11-18] art | Odstřelovač (026), Ogr (047), Nájezdník (056) – nové obrázky

- Odstřelovač: dřív trpaslík s mušketou v jednodušším stylu. První pokus s kuší uživatel odmítl („má mít zbraň se střelným prachem"); nově šedovousý trpaslík na cimbuří věže právě vystřelil z dlouhé muškety s doutnákem – záblesk a oblak prachového kouře, prachový roh u pasu, v dálce nepřátelský hrad (krea, `darkmage` + `card` + `herolight`, varianta 4 ze 4, seed 274) + reflektor.
- Ogr: dřív zelený ogr v kreslíř-komiksovém stylu. První pokus (ogr u brány) málo naštvaný; nově zuřivě řvoucí šedozelený ogr s vyceněnými kly stojí na hradbách a tříští cimbuří ostnatým kyjem, obránci útočí kopími a prchají (varianta 2 ze 4, seed 482) + reflektor.
- Nájezdník: dřív muž v plátu mezi meči. První pokus (odnáší náruč ukradených zbraní) působil jako „sběrač kovu"; nově řvoucí severský nájezdník s válečnými barvami a sekerou v každé ruce se žene od lodí na pobřeží do hořící vesnice, za ním další (varianta 1 ze 4, seed 571) + reflektor.
- Vše 512×512 do `res/drawable`, miniatury `server/art/*.webp` 80×112; `CardPresentation.kt`: `artScale = 0.80f` bez posunů ořezu, zvuky beze změny. Sestaveno; na telefonu neviděno.

## [2026-11-18] feature | Zlatá karta – testovací Upír (T48)

- Nová testovací karta `"T48"` „Upír (zlatý)" / „Vampire (golden)": stejná data jako `"048"`, `isBasic` (vždy v albu), prefix T = mimo náhodné balíčky. Upraveno `cards.js`, `cards.json`, `CardPresentation.kt`, `cs.json`, `en.json`; přegenerováno `deckbuilder.html` a `card_data.json`.
- `Card`/`CardPres`: nové `golden` a `artLayers` (`ArtLayers`: pozadí, postavy, střed a barva magické záře). Kód v `GoldenCard.kt`, zapojeno v `CardViewTextured` (hra), `CardPreview` (album) a `FullCardPreview` (detail).
- Úroveň 1 (efekty v kódu): pulzující zlatá záře kolem karty, lesk přejíždějící po rámu (SrcAtop – jen po rámu, ne přes obrázek), stoupající jiskry v ilustraci. Přebarvení celého rámu do zlata uživatel odmítl – nebylo poznat, za jaký zdroj se karta platí; rám zůstává v barvě zdroje. Lesk se původně usekával (nedojel dolů) – pruh teď jede po úhlopříčce a začíná i končí mimo kartu; intenzita lesku i záře snížena.
- Úroveň 2 (rozvrstvený obrázek): `comfy_remove_bg` z `art_upir` → `art_upir_fg.png` (postavy s průhledností); pozadí bez postav přes Qwen Image Edit („remove the vampire and the kneeling knight…, keep … unchanged", varianta 1 ze 2) → `art_upir_bg.png`. Inpaint (krea) se neosvědčil – jiná zem (postavy levitovaly) a tmavý obrys po masce. V kartě pozadí pomalu krouží (hloubka), postavy „dýchají" od nohou a mírně se posouvají proti pozadí, v rukou pulzuje fialová magie (BiRefNet ji z výřezu vyřízl).
- Ověřeno na telefonu (album, detail karty).
- Úprava pohybu (na přání uživatele): postavy se místo kroužení do stran a „dýchání" lehounce vznášejí nahoru a dolů (±1,4 % výšky, perioda 3 s); pozadí se nepatrně pohne opačně, do stran se nehýbe nic. Ověřeno na telefonu.
- Postup zlatých karet sepsán na nové stránce `wiki/systems/golden-cards.md` (rozhodnutí uživatele, úroveň 1 a 2, co chybí do systému). Zlaté karty jsou zatím odložené – přednost má přegenerování současných obrázků karet.

## [2026-11-19] art | Zpětná vazba: nové arty se ve hře špatně rozlišují (stejné tmavě tyrkysové pozadí, tmavá postava uprostřed). Do [[systems/art-pipeline]] přidána pravidla pro různorodost (méně postav, víc předmětů v makru, různé přiblížení, barva světla, póza, kontrola sousedních karet) a odkaz v `CLAUDE.md`.

## [2026-11-19] art | Různorodost: Poslední vzdor (055), Válečný pokřik (119), Rychlý útok (001) přegenerovány

- Podle nových pravidel různorodosti ([[systems/art-pipeline]], Variety): žádná tmavá postava uprostřed na tyrkysovém pozadí.
- Poslední vzdor: zátiší bez postav – meč zabodnutý v sutinách proražené hradby, přes záštitu roztrhaný prapor, přilba a rozštípnutý štít, zlatý úsvit (krea, jen `darkmage`, varianta 4 ze 4, seed 5504) + reflektor.
- Válečný pokřik: detail řvoucí tváře v přilbě s nánosníkem, rudé světlo zdola a jiskry (krea, jen `darkmage`, varianta 3 ze 4, seed 1203) + reflektor.
- Rychlý útok (`art_zakladni_utok`): uživatel odmítl postavu zezadu v dešti, makro dvou čepelí, jízdu shora i letící meč („meč musí být v ruce“); šíp do štítu se líbil, ale efekt (protáhlá stopa) k meči nesedí. Výsledek: detail paže v plátu udeří mečem do cizího štítu, výbuch fialových jisker v místě zásahu, déšť, stříbrno-fialová paleta (varianta 3 ze 4, seed 203). Qwen Edit: odstraněn kruh kapek kolem zásahu, opravena rukavice (měla 6 prstů), pak reflektor. Pozor: varianta 4 té série probodávala vlastní štít – u zbraní kontrolovat, čí štít zasahují.
- 512×512 do `res/drawable`, miniatury `server/art/*.webp`. Sestaveno; na telefonu neviděno.

## [2026-11-19] art | Poslední výpad (136), Protiútok (025), Přímý zásah (022) – nové obrázky (různorodost)

- Poslední výpad: pohled zevnitř brány – obránci jako černé siluety vybíhají proti stěně oranžového ohně z hořícího obléhacího tábora (krea, jen `darkmage`, varianta 4 ze 4, seed 1374) + reflektor.
- Protiútok: detail štítu ve sněhu uživateli „nevypadal jako protiútok“; nově bod zvratu – obránci vyrážejí z průlomu a ženou útočníky dolů ze zasněženého svahu, bílo-šedá zimní paleta (varianta 2 ze 4, seed 272) + reflektor.
- Přímý zásah: balvan do věže (první pokus měl katapult na zasahované věži – nesmysl) uživatel nahradil šípem „do černého“: makro slaměného terče se šípem přesně ve středu; první série vybledlá, nová se sytými barvami (sytě rudé a zlaté kruhy, ostré večerní světlo; varianta 1 ze 4, seed 251) + reflektor.
- 512×512 do `res/drawable`, miniatury `server/art/*.webp`; `CardPresentation.kt`: `artScale = 0.80f` bez `artBiasY`. Sestaveno; na telefonu neviděno.

## [2026-11-19] art | Obléhání (079), Goblin (046), Válečný trénink (104), Dvojitý úder (023) – nové obrázky (různorodost)

- Obléhání: panorama z kopce na hrad obklíčený táborem s ohni, obléhací věže, purpurovo-fialové noční nebe (krea, jen `darkmage`, varianta 2 ze 4, seed 792) + reflektor.
- Goblin: na přání podobně jako dosavadní art – zelený goblin skáče po hradbách věže a z obou rukou mu šlehají stuhy oranžového ohně chaosu, za ním šplhají další (varianta 2 ze 4, seed 472) + reflektor.
- Válečný trénink: samotné cvičiště shora bylo málo; nově vojenská základna na kopci (věž, kasárna, kovárna) a před ní cvičiště s řadami vojáků a figurínami, zlaté ranní světlo (varianta 3 ze 4, seed 1053) + reflektor.
- Dvojitý úder (`art_dvojity_utok`): dlouhé hledání – samuraj (odmítnut), rytíř se dvěma meči (generátor vždy dal jen jeden), kopí + sekera (asijská zbroj), seveřan meč + štít, zářezy na štítu (generátor kreslí zabodnuté zbraně), dva útočníci, makro dvou mečů (generátor i Qwen Edit je vždy kříží do X; souběžné vodorovné bodnutí šlo, ale uživatel chtěl jednu osobu). Výsledek: jeden bojovník se dvěma meči – jedním právě seká do štítu se zlatou stopou a jiskrami, druhý má napřažený nad hlavou s rudou stopou (varianta 2 ze 4, seed 332) + reflektor. Poučení: dva meče na štítu = generátor je kříží; pomáhá popsat dvě různé fáze pohybu („one striking, one wound up“) nebo výslovně „parallel horizontal, never crossing, no X shape“.
- 512×512 do `res/drawable`, miniatury `server/art/*.webp`; `CardPresentation.kt`: `artScale = 0.80f` bez posunů ořezu. Sestaveno; na telefonu neviděno.

## [2026-11-19] art | 8 karet Útoku – různorodé arty (Válečný pochod, Dělostřelectvo, Krvavý úder, Invaze, Velké zemětřesení, Upíří drak, Drak, Démon)

Podle pravidel Variety: každá karta jiný záběr a jiná barva světla, žádná tyrkysová obloha (paleta přepsána v promptu, jen styl `darkmage`, krea, 512×512).
- Válečný pochod (054): pohled od země – obrněné boty v blátě, kopí a prapory v protisvětle zlatého úsvitu (varianta 4; v3 měla namalovaný podpis).
- Dělostřelectvo (021): 1. kolo detail ústí děla – uživatel chtěl „jak původní". Baterie z boku ve 2. kole mířila od hradu, zezadu ve 3. kole se nelíbilo; výsledek: tři bronzová děla z boku míří doleva na hrad vlevo nahoře, proražená hořící hradba, obsluha vpravo, kouřový soumrak (varianta 3; varianta 2 měla chybu). Pro směr pomohlo napsat stranu výslovně („barrels pointing to the LEFT … castle in the upper LEFT").
- Krvavý úder (100): 1. kolo (ruka s mečem) slabé; nově zubatá čepel seká karmínový oblouk s krví na rudočerném pozadí (varianta 4).
- Invaze (131): 1. kolo shora v noci příliš tmavé; nově letecký pohled za soumraku – armáda s pochodněmi a rudými prapory vtrhne do světlého lomu, jeřáby a boudy hoří (varianta 2).
- Velké zemětřesení (143): okrová krajina, puklina s magmatem mezi dvěma hrady, hradby se sesouvají (varianta 1).
- Upíří drak (078): černá silueta s křídly na věži před obřím krvavým měsícem, indigová noc (varianta 2).
- Drak (051): pohled zdola z hradeb, drak nad hlavou chrlí oheň, bouřkově šedé nebe (varianta 3).
- Démon (052): kolosální démon z dýmu a žhavých trhlin sahá po malém hradu v pekelném ohni (varianta 2).
- Reflektor na všech 8 (uživatel); `comfy_art_light` v relaci nebyl, spuštěno přímo přes API ComfyUI s `tools/comfy/art_reflektor_api.json` (upload obrázku, `/prompt`, stažení výstupu). `res/drawable` 512×512, miniatury `server/art/*.webp` 80×112; `CardPresentation.kt`: `artScale = 0.80f`, odstraněny staré `artBiasX/Y` a `listBiasY`.
- Rekrut (109): verbířský stůl na návsi za šedého rána – šedovousý jednooký seržant v kyrysu přisouvá měšec, urostlý kovář (zástěra, tmavý vous) se podepisuje brkem do knihy, rudá korouhev, přihlížející vesničané (varianta 1, reflektor). Zamítnuto: kluk místo dospělého rekruta („nedával bych tam dítě") a podávání meče (působilo jako výhrůžka) – rekrut je beze zbraně.
- Momentum (123) znovu: rytíř na koni (2026-11-18) se pletl s Nájezdem. Zamítnuto: hořící balvan ze svahu, série seků s odlesky, kamenné domino, vír čepelí, mamut v zimě. Výsledek: obrněný válečný mamut s plošinou v rozběhu na prašné stepi při západu slunce, jemné červené stopy pohybu (krea, varianta 4), Qwen Edit rudě žhnoucí oči („soft, subtle red glow", varianta 1), přiblíženo ořezem na 85 %, reflektor.
- Ogr (047) znovu: přiblížený záběr od pasu, řvoucí šedozelený ogr tříští cimbuří ostnatým kyjem, nazelenalé světlo (krea, varianta 1) + reflektor.
- Odstřelovač (026): stejný trpaslík, Qwen Edit vyměnil pozadí za pevnost na zasněžené hoře za růžovozlatého úsvitu (varianta 1) + reflektor.
- Nájezdník (056): Qwen Edit přidal jemné oranžové stopy pohybu od seker a těla (varianta 1) + reflektor.
- Rabování (130) znovu: lidé rabující v hořícím domě nedávali smysl; nově zátiší kořisti – roztržený pytel s mincemi, zlatý pohár, svícny, perly, dýka, ruka v rukavici hrabe mince, svíčkové světlo (krea, varianta 1) + reflektor.
- Podkopání hradeb (050) znovu: řez s tunelem a záškodníky se nelíbil („nefeeluju to"); nově okamžik zřícení zvenku – pata hradby se propadá, z ústí tunelu šlehá oheň a černý dým, kameny se sesouvají, popelavé nebe (krea, varianta 2) + reflektor.

## [2026-11-19] tool | tools/art_batch.py – dávková výroba artů bez Clauda

- `gen` vygeneruje varianty přímo přes API ComfyUI (Krea 2 Turbo, styl z `styles.json`) a složí přehled do `design/art_review/`; `apply` na vybrané varianty pustí reflektor, uloží art + miniaturu, upraví `CardPresentation.kt`, přegeneruje `card_data.json` a zapíše do logu. Workflow `tools/comfy/krea_api.json` (kopie uživatelova Krea2Turbo). Ověřeno testovací dávkou (1 obrázek, ~28 s) a úpravou `CardPresentation.kt` na kopii. Popis v `wiki/systems/art-pipeline.md`.
- `tools/art_plan.py`: prompty píše lokální Ollama (`mimo-v2.6` na tomto PC) podle pravidel Variety → dávka pro `art_batch.py` (`--gen` rovnou generuje). Ověřeno na kartě Ogr (~50 s na prompt); model se umí zacyklit – skript bere jen první prompt.

## [2026-11-20] tool | Animace karet – Wan 2.2 I2V 14B + tools/animate_card.py

- Na ComfyUI server staženy přes ComfyUI-Manager Wan 2.2 I2V 14B fp8 (high + low noise), `umt5_xxl_fp8_e4m3fn_scaled`, `wan_2.1_vae` (volba uživatele: 14B místo 5B). LoRA lightx2v Manager odmítl (není v katalogu) – nutno nahrát ručně.
- `tools/animate_card.py`: art karty → animovaný WebP, výchozí smyčka přes `WanFirstLastFrameToVideo` (stejný první i poslední snímek). Test `art_drak` 1 s: 131 s.
- Server: první běh spadl na OOM (~28 GB RSS) → uživatel přidal 16GB swap, smazal starý `/swap.img`, rezerva ext4 na 1 %, `docker system prune -a` (uvolněno 36 GB).
- Do hry zatím nic nezapojeno. Popis: `wiki/systems/card-animation.md`.
- Oprava: první test (smyčka se stejným prvním i posledním snímkem) se ve skutečnosti nehýbal, jen pulzoval jas – chybně jsem ho popsal jako funkční (upozornil uživatel). Smyčka přestavěna na dva kroky (pohyb tam přes `WanImageToVideo` + návrat přes `WanFirstLastFrameToVideo`), srovnání barev a prolnutí spoje; ověřeno měřením (spoj 1,2, jas 85–86) a uživatel schválil vzhled. Pohyb hodnotit čísly (rozdíl snímků, jas), ne od oka z náhledů.
- Smyčka v2 (uživatel: předchozí „tak na 90 %“): návrat dostává jako začátek posledních 5 snímků kroku tam a jako konec prvních 5 snímků smyčky, barvy se srovnávají po snímcích a překryvy se prolínají. Změřeno: oba spoje 2,7–4,5 (běžný krok 3–5), jas 85–86.
- Kontrast v návratu „dýchal“ (uživatel) – korekce průměr/odchylka nahrazena srovnáním histogramu po snímcích; černá 10–12, bílá 187–190, rozptyl 55–56 po celou smyčku.
- Návrat z druhého běhu se lokálně liší (sytost, obloha, kresba) – histogram nestačí. Hledání bodu smyčky v 5s klipu nenašlo shodu (12,7 vs. krok 3,2). Nabídnuta varianta tam a zpět z jednoho běhu (spoj 0,4); čeká na verdikt uživatele.
- Uživatel práci odložil („ulož tu možnost, vrátíme se k tomu“). Skript má režimy `--mode pingpong` (výchozí, tam a zpět – pro Draka kvůli couvajícímu ohni ne ideální, pro jiné karty OK), `free` a `return` (pokus se 2 běhy). Do hry nic nezapojeno.

## [2026-11-20] tool | LoRA stylu artů darkmage_zimage_v1 (Z-Image Turbo)

- Uživatel vybral LoRA stylu artů pro Z-Image (jediný model, který `lora_train` v rozšíření umí). Dataset `darkmage_cards`: 42 artů v novém stylu (bez Krvavého úderu a Přímého zásahu), ruční anglické popisky obsahu/záběru/světla, trigger `dkmg style` → `tools/lora/darkmage_cards.json`.
- Trénink: rank 16, lr 1e-4, 2000 kroků, 512 px, layer offloading; ~2 s/krok, ~65 min. První pokus OOM (bez offloadingu), druhý `CUDNN_STATUS_SUBLIBRARY_VERSION_MISMATCH` – systémové cuDNN 9.21.1 z apt vs. pip 9.20 ve venv ai-toolkitu; uživatel povýšil `nvidia-cudnn-cu13` na 9.21.1.3.
- Test 4 prompty × (bez LoRA / LoRA 1.0 / 0.7, seed 4242): LoRA dává čitelné siluety a kartový vzhled; samotný trigger u makra předmětu sklouzl do fotky → používat s textem stylu `darkmage`; táhne oblohu do teal. Přehled `design/art_review/lora_darkmage_zimage_v1.png`, popis `wiki/systems/lora-training.md`.

## [2026-11-20] tool | LoRA stylu artů darkmage_krea2_v1 (Krea 2 Turbo)

- AI Toolkit na serveru umí Krea 2 (`krea2:turbo` s training adapterem); rozšíření ne → ruční config `tools/lora/darkmage_krea2_v1.yaml`, spouští uživatel (`run.py` přes nohup), sleduje se log a checkpointy v ComfyUI.
- Místo na disku: uživatel smazal Z-Image (ComfyUI + HF cache) a Wan 2.2 14B high/low (animace odložené) → 70 GB volno. Workflow `zimage` a LoRA `darkmage_zimage_v1` do znovustažení nefungují.
- Uživatel přijal licenci Krea 2 Community License (shrnutí ve wiki: výstupy patří uživateli, komerčně do obratu 1 M USD); přihlášení `hf auth login` (první pokus s `read -s … &` poslal prázdný token).
- Trénink: stejný dataset `darkmage_cards`, 1500 kroků, float8 + 60 % vrstev v RAM, 2,4 s/krok, ~60 min + ~10 min stahování 36 GB.
- Test 4 prompty × (bez LoRA / nová LoRA / krea2_darkbrush) + bez textu stylu: s `darkmage` jemné zlepšení (kontrast, teplé akcenty, detail), bez textu nese styl u postav, ne u makra předmětů; darkbrush je jiný (tušová skica). Přehled `design/art_review/lora_darkmage_krea2_v1.png`, popis `wiki/systems/lora-training.md`.
- 2026-11-21: Test chaos magie (čaroděj, oranžová/fialová, „no teal“, stejné seedy) s LoRA + `darkmage`, s LoRA bez `darkmage` a bez LoRA. Teal pozadí drží LoRA sama; bez LoRA víc fialové a pestrý hábit. Uživatel: výsledky skoro stejné → arty zatím bez LoRA (Krea + `darkmage`). Obrázky `Pictures/Generated/chaos_magie/`.

## [2026-11-21] art | Chaos karty – sada 1 (nejlevnější), pravidla pro chaos

- Seznam nepředělaných artů (151, z toho 43 chaos karet / 42 artů) v `design/art_review/nepredelane_arty.md`; chaos karty se dělají od nejlevnější po sadách 5. Karta „Chaos“ neexistuje – `art_chaos.png` je nepoužitý bonusový obrázek.
- Pravidla uživatele (zapsána v [[systems/art-pipeline]]): jednoznačná oranžová chaos magie, pozadí žluto-oranžovo-červené nebo občas teal, bez lidí (ani rukou), pokud je karta výslovně nezmiňuje. Styl `herolight` na serverovém PC chybí → text psát do promptu.
- Shapeshifter `"C34"`: bytost z oranžového chaos kouře, přední část vlk, havraní křídla, hadí ocas, teal noc (krea, varianta 2, seed 971145935775) + reflektor. Verze s člověkem napůl vlkem a tvář se šupinami zamítnuty (lidé).
- Bomba / Skrytá bomba `"C37"`/`"C36"` (společný `art_skryta_bomba`): makro doutnáku runové bomby, teal rozostřené pozadí (krea, seed 1008044944973); uživatel chtěl víc chaosu → Qwen Edit „fuse erupts into a wild fountain of bright orange chaos energy…, glowing orange cracks…, runes glow bright orange; keep the dark teal background, composition…“ (`enhance` false, varianta 1 ze 3) + reflektor.
- Explodovaná bomba `"C38"`: široký záběr, runová bomba vybuchuje o hradbu, oranžový chaos výbuch s bleskem a létajícím kamením, žluto-oranžová obloha (krea, varianta 1, seed 501092092914) + reflektor (výbuch výraznější).
- Osudová mince `"135"`: makro rotující bronzové mince (lebka / slunce) s oranžovými stuhami chaosu, žluto-rudé pozadí (krea, varianta 2, seed 667915980025) + reflektor. Mince na hraně zamítnuta (bez chaosu), krádež rukou zamítnuta (člověk).
- 512×512 do `res/drawable`, miniatury `server/art/*.webp` 80×112 (`art_osudova_mince.webp` nově), `artScale = 0.80f` bez posunů ořezu (i u `"C37"`), `card_data.json` přegenerováno.
- Chaotická jiskra `"C01"`: samotná jiskra – jediná oranžová jiskra s bílo-žlutým jádrem, praskající oranžové blesky a odletující jiskry v tmavém teal-rudém oparu (krea, `j7_jiskra_v3`) + reflektor. Zamítnuty prsty, lucerna, obsidián, spirála, skřítek, krystaly („ať je to prostě jiskra“) i velké jiskry přes celý obraz. Odstraněny `artBiasY = -1.00f` a `listBiasY = -0.35f`.

## [2026-11-21] art | dávka chaos_sada2 (tools/art_batch.py)

- C21 Toulec: Low-angle close-up of an old worn leather quiver lying on its side on dark stones, its opening glows like a bottomless rift of swirling bright orange chaos magi… (krea, varianta 3, seed 722661955955) + reflektor.
- C28 Trofej: Macro close-up of a battered iron war helmet with curved horns mounted as a trophy on a wooden pole, captured enemy swords and spears are being pulled toward it… (krea, varianta 3, seed 678065227555) + reflektor.
- C45 Sipka: Wide dramatic shot of a single arrow wrapped in spiralling bright orange chaos lightning striking a tall dark castle wall, the impact rips a chunk of glowing st… (krea, varianta 3, seed 1037829273656) + reflektor.
- 116 Replikace: Top-down view of a single glowing rune tablet of carved stone lying on a dark slate floor inside a circle of orange chaos sigils, bright orange chaos magic spli… (krea, varianta 4, seed 161799810477) + reflektor.
- 512×512 do `res/drawable`, miniatury `server/art/*.webp` 80×112, `artScale = 0.80f` bez posunů ořezu.

## [2026-11-21] art | dávka chaos_sada2_c23b (tools/art_batch.py)

- C23 nadoba: Low-angle shot of a tall shattered glass specimen vat on a stone pedestal, liquid and glass shards burst outward, a shapeless glowing orange chaos creature mid-… (krea, varianta 1, seed 496338536102) + reflektor. Zamítnuty: baňka s roztomilými bytůstkami (slabý chaos) a kotel se třemi zrůdami (`chaos_sada2_c23a`).
- 512×512 do `res/drawable`, miniatury `server/art/*.webp` 80×112, `artScale = 0.80f` bez posunů ořezu.

## [2026-11-21] art | dávka chaos_sada3 (tools/art_batch.py)

- C22 Manufaktura: Wide shot of a huge dark iron foundry of giant gears, chains and furnaces with no workers, molten bright orange chaos energy pours from a cauldron into moulds a… (krea, varianta 4, seed 892532028731) + reflektor.
- C42 Klon: Medium shot of a black raven perched on a gnarled dead branch, beside it sits its exact copy made entirely of glowing bright orange chaos fire and smoke, mirror… (krea, varianta 4, seed 201899647020) + reflektor.
- 512×512 do `res/drawable`, miniatury `server/art/*.webp` 80×112, `artScale = 0.80f` bez posunů ořezu.

## [2026-11-21] art | Chaos karty – sada 3 (doplnění úprav)

- Kletba cen `"121"`: váha se zlaťáky na nočním trhu v teal (krea `chaos_sada3` v2) → Qwen Edit „a wild vortex of bright orange chaos energy erupts from the pile of gold coins…, lightning arcs…, orange curse runes…; keep the dark teal background, composition“ (`enhance` false, varianta 1 ze 3, seed 744050560903) + reflektor.
- Chaotická přeměna `"C35"`: štola s vozíkem, modré krystaly vlevo / oranžové vpravo (krea `chaos_sada3` v4) → Qwen Edit „a wave of bright orange chaos energy surges from the right…, lightning strikes the blue crystals, they crack and turn orange…“ (varianta 1, seed 1003814084470) + reflektor.
- Likvidace `"108"`: hořící karta vytržená z balíčku nad stolem, karmínové pozadí (krea `chaos_sada3` v1) → Qwen Edit „the floating card is burning fiercely, tall orange and yellow flames…, crumbles into embers and ash“ (varianta 1, seed 568126920233) + reflektor.
- Chaos manufaktura `"C22"` a Klon `"C42"` viz záznam dávky `chaos_sada3` výše. `artScale = 0.80f` bez posunů ořezu u všech, miniatury 80×112, `card_data.json` přegenerováno.

## [2026-11-21] art | dávka chaos_sada4 (tools/art_batch.py)

- 114 Mudrc: Close-up portrait of one old hermit sage with a long tangled white beard and a deep hood, wrinkled face lit from below by a floating open ancient book whose pag… (krea, varianta 1, seed 789381714024) + reflektor.
- C17 Telekineze: Medium shot of a single playing card with a plain dark ornate back floating in mid-air, pulled across the frame by several thin glowing threads of bright orange… (krea, varianta 2, seed 576956084295) + reflektor.
- C32 Zkaza: Wide epic shot of two dark castles standing on opposite cliffs across a deep chasm, one giant forked bolt of bright orange chaos lightning strikes both castles … (krea, varianta 2, seed 9430384488) + reflektor.
- 512×512 do `res/drawable`, miniatury `server/art/*.webp` 80×112, `artScale = 0.80f` bez posunů ořezu.

## [2026-11-21] art | Chaos karty – sada 4 (doplnění krys)

- Zamořené krysy `"133"`: přesně 3 krysy u rozbité mříže kanálu ve sklepě (každá popsána zvlášť: velká černá s natrženým uchem, hubená šedá, malá hnědá), teal klenby (krea `chaos_sada4_krysy` v1) → Qwen Edit „make all three rats infected by orange chaos plague: glowing orange cracks and boils, eyes glow orange, smoke from mouths; fire → swirling orange chaos smoke with lightning“ (`enhance` false, varianta 2 ze 3, seed 220694788346) + reflektor. První verze s hejnem krys zamítnuta (karta = 3 krysy).
- Zamořená Krysa `"134"`: krysa na drolící se hradbě, rudý západ (krea `chaos_sada4` v2) → Qwen Edit „infected by orange chaos plague: missing fur, glowing orange cracks and boils, eyes glow orange, smoke from mouth and nostrils“ (varianta 1, seed 44188840013) + reflektor.
- Mudrc `"114"`, Telekineze `"C17"`, Vzájemná zkáza `"C32"` viz záznam dávky `chaos_sada4` výše. `artScale = 0.80f` bez posunů ořezu, miniatury 80×112, `card_data.json` přegenerováno.

## [2026-11-21] art | dávka chaos_sada5 (tools/art_batch.py)

- C41 Zrcadlo: Medium shot of a tall ornate antique standing mirror with a cracked black iron frame in a dark empty stone hall, a bolt of bright orange chaos lightning strikes… (krea, varianta 3, seed 365143740712) + reflektor.
- C07 Stit: Wide shot of a dark stone castle wall on a hill protected by a huge curved translucent barrier of bright orange chaos energy made of crackling glowing hexagons,… (krea, varianta 1, seed 722698677807) + reflektor.
- C11 Chaos a rad: Low-angle shot of one tall castle tower split down the middle: the left half is built of perfectly neat smooth pale stone blocks with calm cold blue order runes… (krea, varianta 3, seed 1032088817095) + reflektor.
- C31 Vymenik: Close-up of a strange brass and iron alchemical machine with a glass funnel on top, it sucks in a stream of blue magic crystals, small grey stones and tiny stee… (krea, varianta 3, seed 716655132226) + reflektor.
- 512×512 do `res/drawable`, miniatury `server/art/*.webp` 80×112, `artScale = 0.80f` bez posunů ořezu.

## [2026-11-21] art | Chaos karty – sada 5 (doplnění knihovny)

- Spálená knihovna `"C19"`: knihovna s vírem stránek a blesky (krea `chaos_sada5` v2) – uživatel: „nejsou tam plameny, má být spálená“ → Qwen Edit „set the whole library on fire: roaring orange and yellow flames engulf the shelves up to the ceiling, books charred black, pages burning to ash, smoke, orange chaos lightning“ (`enhance` false, varianta 1 ze 3, seed 829751128032) + reflektor.
- Zrcadlo `"C41"`, Chaotický štít `"C07"`, Chaos a řád `"C11"`, Chaotický výměník `"C31"` viz záznam dávky `chaos_sada5` výše. `artScale = 0.80f` bez posunů ořezu (u C19 zůstává `soundResId`), miniatury 80×112, `card_data.json` přegenerováno.

## [2026-11-21] art | dávka chaos_sada6 (tools/art_batch.py)

- C44 Dan: Medium shot of a heavy iron-bound treasure chest standing open on a rocky hill, a swirling vortex of bright orange chaos energy pours out of it and rips glowing… (krea, varianta 1, seed 979612066410) + reflektor.
- C14 Kamenolom: Wide shot of a large stone quarry with terraced grey rock walls, a wooden crane and stacked stone blocks, a massive glowing bright orange chaos crack splits the… (krea, varianta 1, seed 796143657727) + reflektor.
- 512×512 do `res/drawable`, miniatury `server/art/*.webp` 80×112, `artScale = 0.80f` bez posunů ořezu.

## [2026-11-21] art | Chaos karty – sada 6 (Špeh, Zázrak, Sabotáž podle originálů)

- Uživatel: první verze Špeha, Zázraku a Sabotáže (`chaos_sada6`) „nic moc, zkus to více jak originály“ → nové prompty podle kompozice původních artů (`chaos_sada6b`).
- Zákeřný špeh `"C40"`: zahalená postava za stolem s mapami a dýkami v klenuté chodbě s pochodněmi, oranžové oči a kouř chaosu, teal mlha (krea `chaos_sada6b` v3) + reflektor.
- Zázrak chaosu `"C08"`: hrad se špičatými věžemi na sutinách, z něj do nebe sloup oranžové energie s blesky (krea `chaos_sada6b` v3) + reflektor.
- Sabotáž `"C13"`: pohled do kulaté štoly s modro-fialovými krystaly a sítí oranžových blesků (krea `chaos_sada6b` v2) → Qwen Edit „make the chaos lightning much stronger: thick orange bolts strike every crystal, crystals explode into shards, orange cracks“ (`enhance` false, varianta 2 ze 2, seed 1069691632940) + reflektor.
- Daň z chaosu `"C44"` a Ničení kamenolomu `"C14"` viz záznam dávky `chaos_sada6` výše. `artScale = 0.80f` bez posunů ořezu, miniatury 80×112, `card_data.json` přegenerováno.

## [2026-11-21] art | dávka chaos_sada7 (tools/art_batch.py)

- C18 Kradez osudu: A dark void with a swirling spiral vortex of bright orange chaos energy in the centre, long glowing orange threads of fate spiral out of the vortex and pull in … (krea, varianta 3, seed 978776527485) + reflektor.
- C05 Vybuch: A gigantic explosion of bright orange chaos fire bursting from the centre of the frame, swirling flame tendrils and a blinding white-yellow core, a ring-shaped … (krea, varianta 4, seed 901244109651) + reflektor.
- C06 Boure: Wide shot of a vast flat dark plain under a gigantic churning storm of bright orange chaos clouds, dozens of jagged bright orange lightning bolts strike the gro… (krea, varianta 3, seed 587272902405) + reflektor.
- C09 Krize: Medium shot of a medieval town square collapsing into chaos: crooked half-timbered houses tilt and crack, a chasm of glowing bright orange chaos fire opens in t… (krea, varianta 2, seed 285681847357) + reflektor.
- 512×512 do `res/drawable`, miniatury `server/art/*.webp` 80×112, `artScale = 0.80f` bez posunů ořezu.

## [2026-11-21] art | Chaos karty – sada 7 (doplnění Zákeřnosti)

- Sada 7 vycházela z kompozice původních artů (uživatel u sady 6: „zkus to více jak originály“).
- Zákeřnost `"C15"`: první verze (hořící věž zbrojírny se dvěma skřítky) zamítnuta. Nově jeden šedý skřítek na regálu ve zbrojnici lije oranžový lektvar chaosu a zbraně se taví, teal zbrojnice (krea `chaos_sada7_z2` v1) → Qwen Edit „stream of orange chaos liquid melts the blades, lightning between them, orange smoke, goblin's eyes glow orange“ (`enhance` false, varianta 2 ze 2, seed 904766166942) + reflektor. Alternativa s dýkou chaosu v kovadlině (`chaos_sada7_z1`) nevybrána.
- Krádež osudu `"C18"`, Chaotický výbuch `"C05"` (zůstává `soundResId`), Bouře chaosu `"C06"`, Chaotická krize `"C09"` viz záznam dávky `chaos_sada7` výše. `artScale = 0.80f` bez posunů ořezu, miniatury 80×112, `card_data.json` přegenerováno.

## [2026-11-21] art | dávka chaos_sada8 (tools/art_batch.py)

- C16 Velka sabotaz: Wide night shot of a dark mining fortress with wooden scaffolding, a crane and a mine entrance full of blue magic crystals, huge explosions of bright orange cha… (krea, varianta 2, seed 605355815351) + reflektor.
- C20 Prazdna mysl: A huge glowing ring of bright orange chaos energy shaped like the folds of a brain floating in darkness, its centre is an empty pitch-black void, glowing orange… (krea, varianta 3, seed 946126008460) + reflektor.
- C39 Velky zmatek: A giant whirlwind of bright orange chaos fire tearing through a ruined grey town under a stormy sky, the whirlwind sweeps up hundreds of flying playing cards, t… (krea, varianta 2, seed 562074657766) + reflektor.
- C12 Anarchie: Medium shot of a ruined royal throne hall, the great golden throne is toppled on its side and burning in bright orange chaos flames, a golden crown lies dented … (krea, varianta 2, seed 924392388635) + reflektor.
- C33 Kradez identity: Two ornate venetian masquerade masks floating in darkness and swapping places around each other in a spiral of bright orange chaos energy, the first mask is whi… (krea, varianta 3, seed 795456528831) + reflektor.
- 512×512 do `res/drawable`, miniatury `server/art/*.webp` 80×112, `artScale = 0.80f` bez posunů ořezu.

## [2026-11-21] art | dávka chaos_sada9 (tools/art_batch.py)

- C10 Drak: A colossal two-headed dragon made entirely of living bright orange chaos fire coils its long serpentine body in a spiral through the frame, both heads roar towa… (krea, varianta 2, seed 53504630100) + reflektor.
- L01 Temny mag: Front view of one powerful dark mage sitting on a tall throne of jagged black obsidian crystal shards, he wears a deep black hood and long black robes embroider… (krea, varianta 3, seed 512054156571) + reflektor.
- 512×512 do `res/drawable`, miniatury `server/art/*.webp` 80×112, `artScale = 0.80f` bez posunů ořezu.

## [2026-11-21] art | Chaos karty – sada 9 (Drak, Temný mág) – všechny chaos karty hotové

- Chaotický drak `"C10"` (krea `chaos_sada9` v2) a Temný mág `"L01"` (`art_darkmage`, krea `chaos_sada9` v3) podle kompozice původních artů – viz záznam dávky výše. `art_chaoticky_drak` je zároveň obrázek lokace `loc_dragon` na mapě kampaně (CampaignMapScreen), změnil se i tam.
- Tím je předěláno všech 40 chaos karet (od nejlevnější po nejdražší, sady po 5). Seznam v `design/art_review/nepredelane_arty.md` upraven.

## [2026-11-21] art | dávka stavba_sada1 (tools/art_batch.py)

- 058 Obranny val: Low-angle shot along a freshly built earthen rampart topped with a row of sharpened wooden stakes leading up a grassy hill to a pale stone castle with round tow… (krea, varianta 3, seed 786912608139) + reflektor.
- 102 Kamenny prival: Wide shot of a massive torrent of grey stone blocks pouring like a river down a mountainside and flowing straight up into a rising castle tower, the blocks stac… (krea, varianta 2, seed 1063069444326) + reflektor.
- 028 Zaplata: Macro close-up of an old cracked castle wall where a hole has just been patched with a few bright new stone blocks and fresh wet grey mortar, a mason's iron tro… (krea, varianta 1, seed 1054078001486) + reflektor.
- 129 Priprava: Top-down view of a heavy wooden table covered with unrolled parchment building plans of a castle tower, a brass compass, a set square, a plumb line, a small car… (krea, varianta 4, seed 444592720144) + reflektor.
- 005 Posila hradu: Medium shot of a tall stone castle keep being reinforced, wooden scaffolding wraps around it, a large wooden treadwheel crane lifts a huge stone block on ropes … (krea, varianta 1, seed 936045817926) + reflektor.
- 512×512 do `res/drawable`, miniatury `server/art/*.webp` 80×112, `artScale = 0.80f` bez posunů ořezu.

## [2026-11-21] art | dávka stavba_sada2 (tools/art_batch.py)

- 061 Tunely: Medium shot inside a narrow underground tunnel dug through dark earth and rock, supported by rough wooden beams, a hanging oil lantern casts warm amber light, a… (krea, varianta 2, seed 250503047858) + reflektor.
- 512×512 do `res/drawable`, miniatury `server/art/*.webp` 80×112, `artScale = 0.80f` bez posunů ořezu.

## [2026-11-21] art | dávka stavba_sada3 (tools/art_batch.py)

- 095 Obchod s kamenem: Medium shot of a busy medieval market corner at morning, a heavy wooden cart loaded with neatly cut pale stone blocks, on the counter beside it a big brass merc… (krea, varianta 1, seed 989785249174) + reflektor.
- D05 Stavebni plany: Close-up of a large parchment blueprint of a fortress wall pinned to a slanted wooden drawing board in a mason's lodge, rolled scrolls tied with string, a quill… (krea, varianta 3, seed 832852119480) + reflektor.
- 031 Renovace: Interior of a great castle hall under restoration, wooden scaffolding along the walls, freshly carved stone columns next to old worn ones, a new stained glass w… (krea, varianta 2, seed 444630396122) + reflektor.
- 036 Hradni prikop: Wide shot of a stone castle standing behind a wide deep water moat at sunset, the castle perfectly reflected in the still water, a raised wooden drawbridge with… (krea, varianta 3, seed 150279709790) + reflektor.
- 057 Basta: Dramatic low-angle shot of the sharp corner of a massive angular stone bastion jutting toward the viewer, thick sloped walls, crenellations and banners on top, … (krea, varianta 2, seed 713660687265) + reflektor.
- 064 Zasobnik: Medium shot of a tall round stone granary tower attached to a castle wall in autumn, heavy wagons full of grain sacks, barrels and firewood unloaded at its door… (krea, varianta 3, seed 62145920098) + reflektor.
- 083 Nouzove opevneni: Medium shot at night of a breached castle gate hastily blocked with an improvised barricade of overturned carts, barrels, sandbags, doors and heavy beams, torch… (krea, varianta 3, seed 232401603792) + reflektor.
- 091 Barikady: Wide shot of a muddy battlefield at dawn blocked by several rows of spiked wooden barricades of crossed sharpened stakes, broken enemy spears and arrows stuck i… (krea, varianta 2, seed 897985869662) + reflektor.
- 094 Sklad materialu: Wide shot of an outdoor builders' yard beside a castle under a cloudy sky, tall neat stacks of timber beams, piles of cut stone blocks, sacks of lime, a smoking… (krea, varianta 4, seed 335929091432) + reflektor.
- 112 Stavitel: Medium shot from behind of one master builder in a long hooded cloak standing on top of an unfinished cathedral wall with scaffolding, holding a large rolled pl… (krea, varianta 3, seed 37124555574) + reflektor.
- 138 Podkopane valy: Wide shot at dusk of an enemy earthen rampart collapsing into a sinkhole where a hidden tunnel beneath it has caved in, broken wooden tunnel props sticking out,… (krea, varianta 1, seed 953941528380) + reflektor.
- 512×512 do `res/drawable`, miniatury `server/art/*.webp` 80×112, `artScale = 0.80f` bez posunů ořezu.

## [2026-11-21] art | dávka stavba_sada4 (tools/art_batch.py)

- 010 Palisada: Medium shot of a wooden palisade being built along a river bank at sunset, a long row of freshly sharpened pine logs driven upright into the earth, the last few… (krea, varianta 2, seed 841430135729) + reflektor.
- 033 Zemni val: Low-angle side view of a tall steep grassy earthen rampart reinforced with timber facing, a wooden walkway with a railing and small banners on top, a water-fill… (krea, varianta 1, seed 330597321619) + reflektor.
- 092 Strategicka vystavba: Close-up of a commander's war table at night with a miniature castle model on a map, beside it four different carved wooden tower models stand in a row and one … (krea, varianta 2, seed 283507289449) + reflektor.
- 002 Kamenna zed: Wide shot of a long massive grey stone castle wall snaking along a rocky hill ridge with square towers at intervals, heavy rain falling, wet stones glistening, … (krea, varianta 1, seed 922925012321) + reflektor.
- 034 Opravar: Painterly stylized medium-wide shot of one castle repairman standing on wooden scaffolding against a damaged castle wall, he is a sturdy old man with a grey bea… (krea, varianta 2, seed 720616457266) + reflektor.
- 035 Zakladni kamen: Wide shot of a hilltop at dawn where the stone foundation outline of a new castle is laid out with ropes and stakes, in the exact centre a large carved cornerst… (krea, varianta 1, seed 89126148404) + reflektor.
- 093 Cihla na cihlu: Medium close-up of a medieval brick tower under construction, rough uneven handmade old red bricks of irregular shapes and sizes, thick lumpy lime mortar, woode… (krea, varianta 4, seed 625579889715) + reflektor.
- 512×512 do `res/drawable`, miniatury `server/art/*.webp` 80×112, `artScale = 0.80f` bez posunů ořezu.

## [2026-11-21] art | dávka stavba_sada5 (tools/art_batch.py)

- 059 Pevnostni hrad: Medium shot of a fortified castle on a cliff edge, heavy battlements with arrow slits, a hail of enemy arrows bounces and breaks harmlessly against the thick wa… (krea, varianta 2, seed 907982809490) + reflektor.
- 084 Velka oprava: Wide busy scene of a large damaged castle gatehouse being repaired, wrapped in wooden scaffolding with three wooden cranes lifting stone blocks, many tiny worke… (krea, varianta 2, seed 980613547400) + reflektor.
- 088 Zesilene hradby: Close-up of a thick castle wall being reinforced: heavy dark iron bands and huge iron bolts hammered across the stones, a second layer of new stone blocks added… (krea, varianta 2, seed 99267578899) + reflektor.
- 122 Stavebni posila: Wide shot of a long convoy of ox-drawn wagons loaded with stone blocks, timber and tools arriving along a winding road toward an open castle gate, banners on th… (krea, varianta 3, seed 985101264845) + reflektor.
- 018 Mohutna vez: Extreme low-angle view looking straight up the side of a gigantic massive round stone tower that rises into the clouds, its top lost in the sky, birds circling … (krea, varianta 2, seed 899970032244) + reflektor.
- 086 Zednicka rota: Painterly medium-wide shot of a company of masons building a castle wall together in the morning: the first mason is a tall young man carrying a stone block on … (krea, varianta 3, seed 6572471011) + reflektor.
- 032 Citadela: Three-quarter aerial view of a mighty citadel on top of a hill above a medieval city, concentric rings of walls with towers, a tall inner keep at the centre, th… (krea, varianta 2, seed 996426470434) + reflektor.
- 082 Masivni zed: Wide shot of a colossal fortified wall blocking an entire snowy mountain pass from cliff to cliff, enormous height, a huge gate in the middle, tiny horsemen on … (krea, varianta 3, seed 904743411189) + reflektor.
- 087 Pevnost: Wide night shot of a huge heavy fortress with thick walls, round towers and a water moat, lit by hundreds of torches and warm glowing windows, reflections in th… (krea, varianta 4, seed 886368942086) + reflektor.
- 085 Kralovska obnova: Low-angle shot of a freshly restored gleaming white castle with golden roofs, huge royal banners with a golden crown emblem being raised on the towers, the old … (krea, varianta 3, seed 973380401739) + reflektor.
- 139 Pohlceni hradeb: The outer walls of a castle dissolve into flowing rivers of stone blocks that stream inward across the courtyard and merge into the central keep, which grows ta… (krea, varianta 1, seed 900497336849) + reflektor.
- 060 Chram: Wide shot of a huge gothic temple on a hill with tall spires and enormous glowing stained glass windows, heavenly rays of light falling from the clouds onto it,… (krea, varianta 2, seed 950045087799) + reflektor.
- 096 Nedobytna pevnost: Wide shot of an impregnable fortress built on top of a lone sheer rock pinnacle rising from a stormy sea, huge waves crashing against the rock, lightning in dar… (krea, varianta 1, seed 464004097952) + reflektor.
- 097 Obnova kralovstvi: Panoramic view of a whole kingdom rebuilt in a green valley: a shining castle on a hill, a town with new roofs, a stone bridge over a river, farm fields and win… (krea, varianta 1, seed 994604575295) + reflektor.
- 512×512 do `res/drawable`, miniatury `server/art/*.webp` 80×112, `artScale = 0.80f` bez posunů ořezu.

## [2026-11-21] art | dávka stavba_sada6 (tools/art_batch.py)

- 030 Kamenny val: Medium-wide shot of a cyclopean rampart made of enormous rough boulders fitted together without mortar, curving along a hillside around a small stone fort, autu… (krea, varianta 1, seed 182403454160) + reflektor.
- 062 Obranna aliance: Close-up of two different heraldic shields hanging side by side on a stone castle wall: a blue shield with a silver tower and a red shield with a golden lion, t… (krea, varianta 1, seed 773255318107) + reflektor.
- 512×512 do `res/drawable`, miniatury `server/art/*.webp` 80×112, `artScale = 0.80f` bez posunů ořezu.

## [2026-11-21] art | dávka stavba_sada7b (tools/art_batch.py)

- 009 neotresitelny: Wide dramatic shot of a sturdy stone castle standing completely unshaken on a solid rock hill during a violent earthquake and storm, around it the ground cracks… (krea, varianta 2, seed 106595128058) + reflektor.
- 512×512 do `res/drawable`, miniatury `server/art/*.webp` 80×112, `artScale = 0.80f` bez posunů ořezu.

## [2026-11-21] art | Stavební karty – všechny kromě Prastarého kolosu

- 42 stavebních karet předěláno dávkami `stavba_sada1`–`stavba_sada7c` (záznamy dávek výše), od nejlevnější, sady po 5 a pak po 20 (uživatel byl pryč). Paleta kámen / zemina / zlato s různým světlem (mlha, déšť, západ, měsíc, bouře, podzim, sníh), postavy jen u karet, které je jmenují (Opravář, Stavitel, Zednická rota) – malířsky a z dálky, ne realisticky zblízka (uživatel).
- Zamítnuto a předěláno: Palisáda, Zemní val, Rychlá hradba („vypadá jako ničení“, „rozsypané kamení“ → nakonec zeď se zlatou magií: Qwen Edit „floating blocks surrounded by golden light and sparkling dust, golden runes along the mortar joints“, seed 937762744493 + reflektor), Strategická výstavba (bez karet – čtyři modely věží), Kamenná zeď (méně zblízka), Opravář, Základní kámen, Cihla na cihlu („moc moderní cihly“), Pevné základy (4× – řez, věž na skále, jáma; vybrán hrad neotřesený zemětřesením, `stavba_sada7b` v2), Kamenný val, Obranná aliance (dva erby spojené řetězem).
- `"140"` Prastarý kolos zatím nepředělávat (uživatel) – navazuje na Probuzení / Úder kolosu.
- Opravena kolize `art_boure_chaosu.jpg` × `.png` (stará .jpg smazána) – při předělávce artu s jinou příponou smazat starý soubor, jinak build padá na „Duplicate resources“.

## [2026-11-21] art | dávka dul_stavba (tools/art_batch.py)

- 063 Vez strazni: Low-angle shot of a tall square stone watchtower standing on the edge of a cliff above a working stone quarry at its foot, braziers burning on top of the tower,… (krea, varianta 3, seed 1082065580579) + reflektor.
- 089 Architekt: Painterly medium-wide shot of one master architect, a lean middle-aged man with a short dark beard and a long brown coat, standing at a wooden drafting table on… (krea, varianta 2, seed 29914760897) + reflektor.
- 090 Rozsireni tezby: Aerial view of a huge stone quarry being expanded: deep terraced pits of pale stone with new terraces freshly cut into the hillside, two brand-new quarry pits o… (krea, varianta 3, seed 569278210484) + reflektor.
- 512×512 do `res/drawable`, miniatury `server/art/*.webp` 80×112, `artScale = 0.80f` bez posunů ořezu.

## [2026-11-21] art | dávka magie_sada1 (tools/art_batch.py)

- 004 Magie: Macro close-up of a cluster of glowing blue mana crystals growing out of dark rock, soft pulsing light inside them, tiny floating motes of blue magic drifting u… (krea, varianta 2, seed 400723964958) + reflektor.
- 103 Magicke rozdeleni: A large glowing bright blue magic orb floating in a dark stone chamber splits in two: the left stream of energy turns into a cascade of red-hot steel swords and… (krea, varianta 4, seed 430370521916) + reflektor.
- 011 Zasoby kamene: Medium shot of a glowing blue magic circle drawn on the ground of a quarry at dusk, neatly cut stone blocks materialize out of rising blue light and stack thems… (krea, varianta 4, seed 1010913418124) + reflektor.
- 037 Rychla magie: A streak of fast electric blue magic energy racing through the dark night sky like a comet, spiralling in a tight vortex with long motion-blurred light trails a… (krea, varianta 2, seed 928571917548) + reflektor.
- 137 Zapomenuta poznamka: Macro close-up of an old crumpled yellowed parchment note forgotten under a dusty brass candleholder in a cluttered attic, the faded ink glows faintly magical b… (krea, varianta 3, seed 143459521640) + reflektor.
- C04 Kradez chaosu: A net of glowing bright blue magic threads captures a swirl of bright orange chaos sparks and drags it into an ornate glass jar with a silver lid on a dark tabl… (krea, varianta 1, seed 799459605203) + reflektor.
- C25 Nestabilni vir: An unstable swirling vortex of mixed blue magic and bright orange chaos energy hovering in a ruined stone chamber, the two energies twist around each other and … (krea, varianta 3, seed 470954405184) + reflektor.
- C26 Krvava obet: Close-up of a dark stone altar with a silver ritual dagger and an ornate chalice of dark red blood, drops of blood falling from the chalice turn into bright ora… (krea, varianta 4, seed 902613197294) + reflektor.
- 065 Lupic: Painterly medium-wide shot at night of one masked thief in a dark hooded cloak climbing out of an armory window onto a rooftop, carrying a bundle of stolen swor… (krea, varianta 3, seed 932356226555) + reflektor.
- 066 Kamenna dan: Wide shot at dusk of cut stone blocks lifting out of an enemy quarry and floating away in a long line along a stream of bright blue magic toward a distant wizar… (krea, varianta 1, seed 207678634764) + reflektor.
- 067 Saboter: Painterly medium-wide shot from behind of one hooded saboteur crouching in a stone quarry at night, lighting the fuse of a small powder keg wedged under stacked… (krea, varianta 2, seed 853301256113) + reflektor.
- 068 Demoralizace: Wide shot of an abandoned army camp in cold rain, dropped swords and shields in the mud, torn banners hanging limp, empty tents, a creeping dark bright blue mag… (krea, varianta 2, seed 37128123013) + reflektor.
- 110 Vzpominka: A pile of old discarded parchments and broken wax seals in a dim stone corner, one parchment glows soft blue and floats up out of the pile, ghostly translucent … (krea, varianta 1, seed 767410817816) + reflektor.
- 111 Intuice: Close-up of a crystal pendulum on a silver chain swinging above a fanned row of face-down cards with plain ornate backs on a velvet cloth, one card beneath the … (krea, varianta 1, seed 367326384481) + reflektor.
- 115 Studna vedomosti: An old round stone well in a moonlit overgrown garden, from its depths glowing blue light rises and dozens of glowing book pages swirl upward into the night sky… (krea, varianta 2, seed 555219417228) + reflektor.
- 120 Hromadna sleva: A merchant's market stall at night where a wave of bright blue magic sweeps over the goods: heavy iron weights on a brass scale float up and become lighter, gol… (krea, varianta 3, seed 928259167911) + reflektor.
- 124 Alchymistova volba: Macro close-up of four ornate potion bottles standing in a row on an alchemist's shelf: a glowing blue potion, a glowing red potion, a glowing pale grey stone-d… (krea, varianta 1, seed 884610222277) + reflektor.
- 512×512 do `res/drawable`, miniatury `server/art/*.webp` 80×112, `artScale = 0.80f` bez posunů ořezu.

## [2026-11-21] art | dávka magie_sada1b (tools/art_batch.py)

- 040 Alchymie: Close-up of an alchemist's workbench where a plain steel longsword lies across an iron cradle, glowing bright blue alchemical liquid is poured over the blade fr… (krea, varianta 4, seed 822520607594) + reflektor.
- 117 Pruzkum dolu: Wide shot at dusk of a mountainside with four different mine entrances carved into the rock, each glowing in a different colour: one sapphire blue, one blood re… (krea, varianta 2, seed 301503144737) + reflektor.
- 512×512 do `res/drawable`, miniatury `server/art/*.webp` 80×112, `artScale = 0.80f` bez posunů ořezu.

## [2026-11-21] art | dávka magie_sada2 (tools/art_batch.py)

- 012 Mobilizace: Wide shot of a castle courtyard at dawn, a great war horn mounted on a stand on the wall glows with bright blue magic and sends rippling rings of blue magical s… (krea, varianta 1, seed 813946441460) + reflektor.
- 126 Magicky proud: A river of glowing bright blue liquid magic flowing through a dark rocky canyon at night, swirling currents of light, bright orange chaos sparks spinning off it… (krea, varianta 3, seed 856532784391) + reflektor.
- C24 Temny ritual: Top-down view of a ritual circle drawn on a dungeon stone floor with glowing bright blue runes and black candles at its points, in the centre a pillar of bright… (krea, varianta 4, seed 473478719716) + reflektor.
- C27 Odraz magie: A beam of glowing bright blue magic strikes a polished round silver shield standing on a stone floor and bounces off it transformed into a crackling beam of bri… (krea, varianta 2, seed 867386212044) + reflektor.
- D01 Pruzkumnik: Painterly wide shot from behind of one scout in a hooded green cloak standing on a cliff edge at night, looking through a brass spyglass at a distant valley wit… (krea, varianta 1, seed 237423155730) + reflektor.
- D08 Vize: Close-up of a large crystal ball on an ornate silver stand in a dark mystical room, inside the ball swirls a glowing bright blue vision of a distant castle and … (krea, varianta 3, seed 441043022636) + reflektor.
- 003 Ohniva koule: A huge magical fireball with a blinding blue-white core and roaring orange flames streaks across a night sky toward a castle tower, leaving a long trail of fire… (krea, varianta 1, seed 5288463845) + reflektor.
- 038 Vojensky rozkaz: Close-up of an unrolled military order scroll on a war table, a large red wax seal on it glows with bright blue magic runes, a drawn sword lies across the table… (krea, varianta 4, seed 345845547905) + reflektor.
- 039 Stavebni boom: Wide shot of a growing medieval town where dozens of stone blocks fly through the air on streams of glowing bright blue magic to many scaffoldings at once, new … (krea, varianta 1, seed 18494837464) + reflektor.
- 041 Magicke trio: Three objects floating in a perfect triangle around each other in a dark arcane chamber: a glowing bright blue magic crystal, a red-hot steel sword and a grey c… (krea, varianta 2, seed 707779006807) + reflektor.
- 071 Spion: Painterly medium shot of one spy in a dark cloak and a wide-brimmed hat hiding in the shadows of a castle corridor, listening at a door, one of his eyes glows b… (krea, varianta 4, seed 48563592313) + reflektor.
- 077 Premena magie: A swirling tornado of bright blue magic energy over a battlefield transforms into hundreds of glowing spectral blue spears and swords flying out of it in a wave… (krea, varianta 4, seed 388393847335) + reflektor.
- 107 Prokleti: A cursed totem of an animal skull on a wooden pole planted on a hill above an enemy army camp at night, from its eye sockets pours glowing blue curse smoke mixe… (krea, varianta 1, seed 808707796972) + reflektor.
- 113 Goblin saman: Painterly medium shot of one goblin shaman with green skin, long pointed ears, a bone necklace and a feathered headdress, holding a gnarled staff topped with a … (krea, varianta 1, seed 344092336901) + reflektor.
- C02 Entropie: Macro close-up of a cluster of bright blue magic crystals decaying: their tips crumble and dissolve into swirling orange chaos dust and sparks that drift away, … (krea, varianta 4, seed 605932207464) + reflektor.
- D02 Vestba: A dark stone scrying bowl filled with still water on a pedestal in a moonlit chamber, the water reflects glowing bright blue starlight and shows two shimmering … (krea, varianta 3, seed 331165062862) + reflektor.
- D09 Inspirace: A quill pen writing by itself on an open manuscript on a desk at night, glowing bright blue magic sparks and floating motes of light pour from the nib and swirl… (krea, varianta 3, seed 1038634649892) + reflektor.
- 069 Dvojity agent: Painterly medium shot of one double agent standing in a doorway, his cloak split down the middle - the left half deep blue with a blue banner badge, the right h… (krea, varianta 1, seed 857063127416) + reflektor.
- 070 Krize zasobovani: Wide shot of an enemy supply depot struck by a blue magic frost spell: broken wagons, empty smashed crates, spilled arrows and swords frozen in blue ice, piles … (krea, varianta 1, seed 658704321302) + reflektor.
- 074 Trziste: Wide shot of a busy fantasy market square at night with colourful stalls selling glowing bright blue magic crystals, racks of swords and shields and stacks of c… (krea, varianta 3, seed 66968148027) + reflektor.
- D03 Kronika: A huge ancient chronicle book open on a carved lectern in a vaulted library, its pages turning by themselves in a whirl of glowing bright blue magic, illustrati… (krea, varianta 3, seed 424217821038) + reflektor.
- 128 Archmag: Painterly wide shot of one archmage, a tall old wizard with a long white beard and a deep blue robe, standing on the top of a high tower with his staff raised, … (krea, varianta 3, seed 320403379675) + reflektor.
- 512×512 do `res/drawable`, miniatury `server/art/*.webp` 80×112, `artScale = 0.80f` bez posunů ořezu.

## [2026-11-21] art | Magické karty – všechny kromě Probuzení kolosu

- 44 magických karet předěláno dávkami `magie_sada1`, `magie_sada1b`, `magie_sada2`, `magie_sada2b` (záznamy dávek výše), po 20–25 kartách. Pravidlo uživatele: magické karty víc vibrant, výrazná zářivá **modrá magie** jako podpis zdroje (zapsáno v [[systems/art-pipeline]]); chaos karty placené magií modrá + oranžový chaos; postavy malířsky a ne zblízka.
- Úpravy přes Qwen Edit (`enhance` false) + reflektor: Mobilizace nakonec nový koncept (roh s modrými vlnami nad nádvořím s vojáky; varianta s létajícími zbraněmi „jako by je magie chtěla probodnout“ zamítnuta), Alchymie (alchymie vylepšuje meč – runy na čepeli), Průzkum dolů (koleje vedou ke vchodům), Magický žolík (hrací karta se šaškem v modrých plamenech; zkomolené „JOKR“ v rozích nahrazeno hvězdičkami, seed 207807640002), Pyroblast („je to oheň“ – sloup ohně s modrobílým jádrem, seed 989339282207), Temný přenos („saje život“ – rudo-modrý proud, levý hrad šedne, seed 417337794388).
- `"141"` Probuzení kolosu nechán (série kolosu zatím ne).

## [2026-11-21] art | dávka doly_sada1 (tools/art_batch.py)

- 013 Magicky pramen: Close-up of a small natural spring bubbling out between mossy rocks in a forest clearing at night, the water glows bright blue with magic, small blue crystals g… (krea, varianta 3, seed 624973844020) + reflektor.
- 014 Kamenolom: Medium shot of a small working stone quarry cut into a grey hillside, a single wooden crane, a few freshly cut stone blocks stacked on a sledge, chisels and wed… (krea, varianta 2, seed 886711639158) + reflektor.
- 015 Vycvikovy tabor: Wide shot of a small military training camp in a meadow at dawn: straw target dummies with arrows stuck in them, a wooden weapon rack with swords and spears, a … (krea, varianta 3, seed 897962713381) + reflektor.
- 016 Velky pramen: Wide shot of a grand magical spring: a tall waterfall of glowing bright blue magic water pouring from a cliff into a large lake, giant blue crystals rising from… (krea, varianta 2, seed 450824851087) + reflektor.
- 042 Velky kamenolom: Wide panoramic shot of a huge terraced stone quarry carved deep into a mountain, many wooden cranes and ramps, rows of cut blocks, ox wagons on switchback roads… (krea, varianta 2, seed 32449248888) + reflektor.
- 043 Vycvikove centrum: Wide aerial view of a large fortified military training centre: a stone barracks complex around a big sand training yard with rows of soldiers drilling in forma… (krea, varianta 4, seed 1071956887827) + reflektor.
- 044 Trifekta dolu: Wide shot of a mountain valley with three different mines side by side: on the left a cave glowing bright blue with magic crystals, in the middle a pale stone q… (krea, varianta 4, seed 205656203727) + reflektor.
- 045 Ocarovane doly: Inside a vast enchanted mine cavern: enormous glowing bright blue crystal veins run through every wall and ceiling, mine carts overflowing with blue crystals on… (krea, varianta 4, seed 695318843710) + reflektor.
- 072 Zbrojnice: Interior of a castle armory workshop: a glowing forge with a red-hot sword on the anvil, racks full of new swords, axes and shields, chainmail hanging on stands… (krea, varianta 1, seed 235628199138) + reflektor.
- 073 Skola magie: Interior of a tall circular magic school hall: rows of wooden desks with open spellbooks glowing bright blue, floating books and quills, a huge blue magic orb h… (krea, varianta 2, seed 667552718900) + reflektor.
- 075 Rozmach tezby: Wide shot of a booming mining hillside: two new glowing bright blue magic crystal mines with timber entrances and a new stone quarry being opened next to them, … (krea, varianta 1, seed 406327880504) + reflektor.
- 076 Vojenska zakladna: Wide shot of a large military base on a hill: a stone fort with a palisade, rows of tents, a smoking forge, weapon racks, a training yard, red banners, and a ne… (krea, varianta 4, seed 25743418713) + reflektor.
- 080 Velkovyroba: Grand wide shot of a huge production complex in a valley: a great waterwheel-powered workshop city with a glowing bright blue crystal refinery, a roaring red fo… (krea, varianta 1, seed 875618817232) + reflektor.
- C03 Chaoticky dul: Medium shot of a mine entrance in a black rock cliff, inside glowing veins of bright orange chaos crystal crackle with small orange lightning, a mine cart full … (krea, varianta 1, seed 314985254369) + reflektor.
- C29 Bourliva mysl: A giant glowing crystal brain floating above a dark landscape, inside it a raging storm of bright orange chaos lightning and swirling clouds, orange lightning b… (krea, varianta 3, seed 271519586731) + reflektor.
- C30 Chram chaosu: Wide low-angle shot of a twisted dark temple of chaos with jagged asymmetric spires built from black stone, glowing orange chaos runes and cracks all over it, t… (krea, varianta 2, seed 901136493865) + reflektor.
- D07 Tajna knihovna: A secret library hidden behind a revolving bookshelf that is half open, revealing a hidden room with towering shelves of ancient books glowing bright blue with … (krea, varianta 1, seed 1095690922483) + reflektor.
- 512×512 do `res/drawable`, miniatury `server/art/*.webp` 80×112, `artScale = 0.80f` bez posunů ořezu.

## [2026-11-21] art | Důlní karty – všechny hotové

- 17 důlních karet předěláno dávkou `doly_sada1` (záznam výše), 063 / 089 / 090 už dříve v `dul_stavba`. Barva podle zdroje dolu: magie zářivě modrá, kámen zemitá / zlatá, útok červená, chaos oranžová; malé a velké verze téhož dolu odlišné (studánka × vodopád se svatyní, malý lom × terasovitý lom v hoře, tábor × výcvikové centrum).
- Tím jsou předělané všechny karty kromě série kolosu (`"140"`, `"141"`, `"142"` – uživatel je zatím nechává).

## [2026-11-21] art | Skiny hradů a hradeb přemalované (stejný tvar)

- Návrh UI bojiště (`design/ui_redesign/`, viz README tam): uživatel odmítl předělání bojiště i jiná pojetí hradů (vysoké pevnosti, létající ostrovy, siluety, obrazy v rámu) – chtěl „čistě hrady jak jsou, jen je vylepšit“. Nápady na později (stavy poškození až po ruinu, záře strany, hradba před hradem, efekty zásahu) zapsané v `design/ui_redesign/README.md`.
- Všech 27 skinů (`castle_player`, `castle_player_2`–`13`, `castle_hory/drak/baziny/citadela`, `wall_player2`–`6`, `wall_hory/goblin/drak/baziny/citadela`) přemalováno přes Qwen Image Edit („repaint this exact castle with higher quality while keeping its exact shape, silhouette… and original colour scheme: richer stone, moss, warm candle light in windows, subtle rim light, deeper shadows“, `enhance` false), pozadí odstraněno BiRefNetem, oříznuto přesně na původní rámování → stejný poměr i okraje, vyšší rozlišení (výška 460 px místo ~250–360). Kód beze změny.
- Nástroj `tools/castle_skin.py` (`prep` = šedé plátno 512×512 pro edit, `final` = ořez na původní rámování a uložení do drawable). Výchozí hrad: varianta „c“ (drží šedomodrý kámen), hradba „b“. Ostatní skiny trochu zteplaly do hnědošedé; `castle_player_2` přišel o zelené světlo v okně.
- Sestaveno a nainstalováno do telefonu; na bojišti v telefonu neověřeno (telefon zamčený).

## [2026-11-22] ui | Nový rám dialogů „kámen + pergamen, začernalý bronz“

- Z návrhu UI (`design/ui_redesign/`, kolo 3) se uživateli líbil rám dialogu a mulligan → nasazeno všude. Nové textury (vyřezané z AI náhledu přes Qwen Edit, BiRefNet): `dialog_frame.png` (1110×698, pergamen ztmavený a oteplený kvůli čitelnosti), `dialog_title_plaque.png`, `button_bronze.png`, `button_iron.png` (výška 107 px jako `plain_button`, takže sedí na `buttonTexture`).
- `PlainButton.kt`: `Modifier.frameTexture()` (devítidílný rám s pevnými rohy – nic se neořezává ani nedeformuje) a `Modifier.dialogFrame()`; barvy `BronzeButtonText` (tmavý text na bronzu) a `DialogTextMuted` (ztlumený text čitelný na pergamenu).
- Mulligan (`GameOverlay.kt`): rám, nadpis na kamenné desce přes horní lem, „Hrát bez výměny“ železné, „Vyměnit“ bronzové; vybraná karta = zlatý obrys + bronzový medailon ⇄ (místo červeného nádechu s křížkem).
- `mulligan_background` nahrazen `dialogFrame()` ve všech 11 dialozích: rozhodovací karty, log, ztracené karty, změna limitů, konec hry (offline i online), opuštění hry, online menu, roguelike vzdání a výběr obtížnosti. U potvrzovacích dialogů „Zůstat“ bronzové a „Odejít/Vzdát“ železné s červeným textem. `mulligan_background` zůstal jen jako podklad dlaždic v Tvorbě balíčku a online lobby.
- Ověřeno v telefonu: mulligan, Opustit hru?, herní log. Ostatní dialogy jen sestaveny.
- Doplněno: nadpisy všech dialogů na kamenné desce jako u mulliganu – `DialogTitle()` v `PlainButton.kt` (deska `dialog_title_plaque` třídílně: konce 165 px se jen škálují podle výšky, natahuje se rovný střed; první verze přes 9-slice s rohy 75 px rozsekla ozdobné konce – uživatel: „nadpisy máš v rozbitém rámečku“). Použito v rozhodovacích kartách, logu, ztracených kartách, změně limitů, konci hry (offline i online), opuštění hry, online menu, roguelike vzdání a výběru obtížnosti.

## [2026-11-22] ui | Tvorba balíčku ve stylu „obsidián a bronz“

- Návrhy Tvorby balíčku v `design/ui_redesign/deck/`. Uživatel odmítl tyto směry:
  - 1–8: AI překreslení (kámen, grimoár, knihovna, truhla, runy, jiné rozložení).
  - 9–11: rámy dialogu.
  - A–D: jen nové pozadí a tlačítka.
- Chtěl „decentně v barvách obsidián/bronz“. Vybraný návrh je `obsidian_bronz.png` (skript `podklady/obsidian.py`).
- Nový `ObsidianBronze.kt`, vše kreslené v Compose (žádné textury):
  - `obsidianSurface()`: svislý přechod a slabý lesk.
  - `bronzeRim()`: černá linka, bronz světlý nahoře a tmavý dole, vlasový odlesk.
  - `bronzeCorners()`: kosočtverce v rozích.
  - `obsidianPanel()`.
  - `obsidianTile()`: filtry; aktivní má teplejší sklo, jasnou hranu a záři.
  - `ObsButton` (`primary` = plný bronz s tmavým textem).
  - `BronzeDivider`, `BronzeDividerVertical`.
  - `BronzeMedallion`, font `ObsCinzel`.
- Pozadí `db_bg_obsidian.jpg` (1700×925): krea + darkmage, odbarveno z modrozelené na neutrální černé sklo a ztmaveno do krajů.
- Úpravy v `DeckBuilderScreen.kt`:
  - `DbBackground()` je nově obsidián (dřív `bg_plain`). Oddělovače jsou bronzové linky místo `bg_separator`.
  - Lišty: Zpět, filtry surovin, dolů a vzácnosti, ceny, hledání a zámek.
  - Hlavička balíčku: název Cinzelem, ✎. Šablony a roguelike „Zahájit běh“ jsou bronzová hlavní tlačítka.
  - Panel složení a mana křivky: obsidiánový panel, Cinzel nadpisy, bronzové sloupce, drážky pruhů.
  - Řádky seznamu: obsidián, proužek v barvě suroviny vlevo, cena v bronzovém medailonu (místo výřezu z rámu karty), ×počet v bronzovém rámečku.
  - Roguelike odměna (`RogueScreens.kt`) používá stejné díly, takže styl dostala taky.
- Ověřeno v telefonu: hlavní obrazovka Tvorby balíčku, aktivní filtry.
- Neověřeno v telefonu: přejmenování balíčku, výběr balíčku, šablony, roguelike odměna.
- Doplněno: hlavička balíčku má vpravo odsazení 26 dp (bylo 10 dp). Zaoblený roh displeje usekával tlačítko Šablony; ověřeno v telefonu.
- Doplněno: panel vedle detailu karty (`CardActionPanel`) je ve stylu obsidián/bronz.
  - Obsidiánový panel s bronzovou hranou a rohy místo textury `bg_side_panels`.
  - Název Cinzelem, oddělovače bronzové.
  - Vyrobit/Rozebrat na vtlačených destičkách; vybraná akce má jasnější hranu.
  - Hotovo/Potvrdit je bronzové hlavní tlačítko.
  - `sidePanelBackground()` zůstává pro úvod online zápasu. Ověřeno v telefonu.
- Doplněno: panel u detailu karty (uživatel: „vypadá to docela cheap“) má nový rám.
  - Rám je textura `panel_obsidian.png` (597×970): obsidián v kovaném bronzu s gotickým filigránem. Krea + darkmage, odbarveno z modrozelené na neutrální čerň a teplý bronz.
  - Panel má pevně 240×353 dp, stejně vysoký jako náhled karty.
  - Vyrobit/Rozebrat mají ikonu v bronzovém medailonu, ikony obarvené do bronzu.
  - Hotovo je bez zelené fajfky.
  - `ObsButton(primary)` má kovaný bronz: tři tóny, linky reliéfu a ražené písmo. Týká se i Šablon a Zahájit běh. Ověřeno v telefonu.
- Doplněno: panel u detailu karty předělán podruhé (uživatel: „oblejší strany, celkově nesedí“).
  - `panel_obsidian.png` (526×925, s průhledností) je teď oblý rám: hladký tmavý bronz s rytou linkou, medailony s drahokamem nahoře a dole, obsidiánové sklo. Krea + darkmage + BiRefNet, střed odbarven z modrozelené.
  - Panel má 214×353 dp, v poměru textury.
  - Destičky Vyrobit/Rozebrat mají oblé rohy (14 dp). Hotovo je pilulka.
  - `ObsButton` umí `radius`. Tlačítka −/+ jsou kulatá ObsButton místo `CostChip`.
- Oprava: tlačítka „nefungovala“.
  - Ve skutečnosti byla správně vypnutá (plný balíček, vše odemčeno), ale vypnutý `CostChip` měl po přestylování průhlednost 0,8 a vypadal jako zapnutý.
  - Vypnuté `ObsButton` má teď průhlednost 0,32. Nedostupná destička Vyrobit/Rozebrat je celá ztlumená.
  - Ověřeno v telefonu: + a − u „V balíčku“ (0/1 → 1/1 → 0/1) a Hotovo zavře panel. Balíček vrácen do původního stavu.
- Výroba/rozebrání „nešly“: v profilu je zapnutý ladicí přepínač „Všechny karty odemčeny“ (`allCardsUnlocked: true`). Hra pak výrobu i rozebrání záměrně vypíná, tato logika je beze změny.
- Panel teď v tom režimu destičky Vyrobit/Rozebrat skryje a místo nich ukáže poznámku `profileUnlockAll`. Destičky jsou vidět jen u sběratelných karet. Ověřeno v telefonu.
- Doplněno: panel u detailu se vejde bez rolování i u sběratelské karty.
  - Zůstatek prachu je uprostřed oddělovače (bez vlastního řádku).
  - Mezery 8 → 5 dp, název 14 sp, nižší destičky Vyrobit/Rozebrat (medailon 22 dp).
  - Ověřeno v telefonu na Obranném valu (prach, Vyrobit i Rozebrat).
  - Dvouřádkový název („Nepodařený experiment“) jen dopočten ze zbylého místa (~25 dp), v telefonu nevyzkoušen.

- Obrazovka odměny v roguelike (`RogueScreens.kt`) převedena do stylu obsidián/bronz.
  - Menu, Vzdát se, Nová nabídka a Přeskočit jsou `ObsButton`. Vypnutá Nová nabídka je zřetelně ztlumená.
  - Hrad a hradby jsou v obsidiánové destičce bez zalamování; text o běhu se zkracuje (dřív se „30 / 30“ rozpadlo na dva řádky).
  - Výzva je napsaná Cinzelem.
  - Podklad nabídky karet je obsidiánový panel s bronzovými rohy.
  - Hlavička „Tvůj balíček“ a bonusové karty po bossovi jsou na obsidiánu s bronzovou hranou.
  - Sestaveno, v telefonu neověřeno (je potřeba vyhrát bitvu v roguelike).
- Mulligan: medailon výměny na vybrané kartě je `SwapMedallion()` v `ObsidianBronze.kt`.
  - Kovaný bronzový prstenec, obsidiánový střed, dvě kreslené zahnuté šipky do kruhu.
  - Nahrazuje znak „⇄“ z písma, který nebyl na středu (uživatel: „mega cheap“).
  - Ověřeno v telefonu.
- Lišta odměny v roguelike: text o běhu je ve dvou řádcích („obtížnost · akt“ a pod tím „následuje Bitva X / 12“ bronzově). Na jeden řádek se nevešel a končil „následuj…“.
- Mana křivka (`ManaCurveChart`): sloupce jsou složené z úseků v barvách surovin (zdola magie, útok, kámen, chaos) s tmavou spárou a leskem nahoře. Bronzový přechod je pryč. Nápad uživatele, ověřeno v telefonu.
- Dotaz „vrátilo se to bez odměny?“: ze save (`termiti_rogue.xml`) plyne, že bonus za bosse vybraný byl (bonusový důl chaosu +1), poté začala Bitva 9. Uložení a obnovení fáze odměny je v pořádku.

## [2026-11-22] fix | Konec hry „oba přeskočili“ po zahrané kartě AI

- Hlášení uživatele (roguelike, prohraná hra): oba balíčky prázdné, hráč 50 : AI 46, hráč čekal. AI zahrála Chaotickou šipku (combo) → 47 : 49, pak zvolila „čekat“. Hra to vyhodnotila jako „oba přeskočili kolo“ a `resolveByHp()` dal prohru.
- Příčina:
  - Větev `AiAction.Wait` ve `finishTurn` brala jakékoli čekání AI jako pas kola, i po zahrané kartě. Čekání po combu ale jen ukončuje tah.
  - `AiEngine` (endgame `bothDecksEmpty`) navíc při `playerWaited` a vyšším hradu čeká záměrně, takže po zahrané kartě to zneužila.
- Oprava (`GameViewModel.kt`):
  - Nová proměnná `aiPlayedThisTurn`. Konec hry porovnáním hradů nastane jen při `playerWaited && !aiPlayedThisTurn`.
  - Do `aiChooseAction` jde `playerWaited` jen do první zahrané karty (u nakouknutí comba `false`). AI po kartě nevolí „čekat kvůli výhře“.
- Sestaveno, nainstalováno; scénář v telefonu nepřehrán. Server (`engine.js`) je PvP bez AI, netýká se ho.
- Mulligan: označení karty k výměně je malovaný ohnivý křížek (`mulligan_x.png`) místo medailonu se šipkami.
  - Krea + darkmage (`x_fire`), alfa podle rudé barvy, vycentrováno na těžiště tahů.
  - `MulliganCross()` v `ObsidianBronze.kt`: rudá záře, „vražení“ při objevení (zvětšení 1,7 → 1 se zákmitem, prolnutí).
  - Uprostřed celé karty (`centerY = 0.5`), karta je ztmavená jen o 18 %.
  - Kreslené varianty (medailon `SwapMedallion`, kovaný kříž) uživatel odmítl; `SwapMedallion` zůstává v souboru, ale nepoužívá se.
  - Ověřeno v telefonu.

## [2026-11-22] ui | Hlavní menu s Temným mágem

- Z návrhu UI (`design/ui_redesign/po_menu.jpg`, uživateli se líbil) nasazen Temný mág do středového okna hlavního menu.
- Malba: Qwen Image Edit z `art_darkmage.png` („close-up wide landscape“: mág od hrudi nahoru, kápě uprostřed, svatozář z run za hlavou, ruce s ohnivou magií u okrajů), vygenerováno přímo v rozměru okna 1003×744 (`menu_mage_close_v3`).
  - První verze (mág celý na trůnu, menší) byla schovaná za logem a tlačítky. Uživatel: „přes tlačítka a nadpis to není moc vidět“.
  - Teď je svatozář kolem loga, kápě v mezeře nad HRÁT a ohnivé ruce po stranách tlačítek.
- `menu_bg_mage.jpg` = `menu_bg.png` s malbou vloženou do okna (x 368–1371, y 87–831, zkosené rohy, vnitřní stín). Rám, pochodně a boční panely jsou pixelově stejné, souřadnice pochodní v `MenuScreen.kt` platí beze změny. Skript `tools/menu_mage.py`.
- Jen hlavní menu (`MenuScreen.kt`). Obchod, profil, nastavení a výběr módu dál používají prázdný `menu_bg`.
- Ověřeno v telefonu.
- Úvod menu (`MenuScreen.kt`): po spuštění hry je 1 s v okně jen mág. Boční sloupce (profil, obchod…) jsou vidět hned. Pak se během 1,6 s vynoří logo a tlačítka (průhlednost + posun 10 dp).
  - Jen jednou za běh aplikace (`menuIntroPlayed`); při návratu do menu se ukáže hned. Klepnutí kamkoli úvod přeskočí a nespustí tlačítko.
  - Varianta „průhledná tlačítka, dokud neklepneš“ zamítnuta: tlačítka by vypadala vypnutě.
  - Ověřeno v telefonu záznamem obrazovky (`design/ui_redesign/menu_uvod.png`).
- Hlavní menu: odstraněn `statusBarsPadding`/`navigationBarsPadding`. Při startu jsou systémové lišty chvíli vidět a po přepnutí na celou obrazovku se boční sloupce posouvaly. Sestaveno a nainstalováno, v telefonu zatím neověřeno.

## [2026-11-22] art | Přegenerování zbylé grafiky do stylu darkmage (varianty k výběru, nic nenasazeno)

- Úkol: přegenerovat grafiku, která ještě nemá nový styl, s důrazem na kampaň a bosse. Analýza stylu, inventář a přehledy jsou v `design/regen/README.md`.
- Dávky v `tools/art_batches/`:
  - `kampan_goblini`, `kampan_baziny`, `kampan_hory`, `kampan_citadela`, `kampan_draci` (Dračí impérium dosud nemělo žádné arty);
  - druhá pojetí `kampan_goblini_b`, `kampan_baziny_b`;
  - `ostatni_a` (pozadí hradů, bojiště, balíček, ruby karet, avatary, ikona) + druhá pojetí `ostatni_c`;
  - `ostatni_b` (kolosy 140–142, záložní arty, výchozí art).
- `tools/art_batch.py`:
  - položka smí mít `aspect`, `size` a `mp` pro nečtvercovou grafiku (výstup se ořízne na střed a zmenší na `size`);
  - `alt` = další pojetí promptu, varianty se mezi nimi střídají. Sousední seedy v Krea dávají skoro stejné obrázky.
- `tools/regen_review.py <dávka> [<dávka_b>…]` vytvoří `design/regen/<dávka>.jpg`: sloupec STARÉ (současná grafika) a vedle očíslované varianty ze všech dávek.
- Nasazení až po výběru uživatelem.

## [2026-11-22] art | Nasazeny nové arty kampaně a záložní arty

- Uživatel vybral varianty z `design/regen/`. Nasazeno skriptem `tools/deploy_regen.py`: slovník výběru `PICK`, zmenšení na rozměr starého souboru, nové soubory 496×496.
  - Kampaň 5 × 11 obrázků: soupeři, bossové, lokace a `goblin_kral_profil`.
  - Záložní arty surovin a `art_default`: dřív 400×560, teď 512×512 jako ostatní arty karet.
- Úpravy po výběru:
  - Trpasličí Tesař: kladivo nahrazeno sekerou (Qwen Edit).
  - Mokřadní Druid: „temná varianta“ = výřez tmavé poloviny dvojobrazu, překreslený Qwen Editem.
  - Kamenný Strážce: nové pojetí. Dřív trpaslík se štítem, teď kamenný golem z hradebních kvádrů s padací mříží v hrudi (dávka `hory_strazce_novy`, nasazena v1).
- Dračí impérium napojeno v kódu:
  - `CampaignData.kt`: `cardArt = "draci_*"` u všech 10 soupeřů, emoji avatar zůstává.
  - `CampaignLocationScreen.kt`: `FULL_ART_AVATARS` + `avatarDrawableRes`.
  - `CampaignMapScreen.kt`: lokace `loc_dragon` → `draci_imperium` (dřív `art_chaoticky_drak`).
- Kolosy (140–142) se nemění. Pozadí, ruby karet, avatary a ikona čekají na výběr.
- Sestaveno; v telefonu neověřeno (nebyl připojen).

## [2026-11-22] art | Nasazeny avatary, ruby karet, balíček a ikona; nová pozadí bojiště k výběru

- Avatary (400×400):
  - nasazeny vybrané varianty `player_icon_1/2/5/7/10/12`, `enemy_icon_1/2`;
  - `player_icon_8` je nový „učedník“ inspirovaný Hereticem (kápě s rudou podšívkou, tvář ve stínu, žluté oči);
  - **nové avatary `player_icon_13–16`** (lebka, mág s ohněm v dlani, maskovaný stín, řvoucí vojevůdce), přidány do `AVATARS` a `avatarResId` v `ProfileScreen.kt`.
- Ruby karet:
  - celá karta se zaoblenými rohy a celým rámem; Qwen Edit u vybraných, u bažin a trpaslíků nové designy;
  - pozadí vyříznuto do PNG (`tools/cutout_white.py`: flood fill bílé od okrajů, `stretch` na poměr karty 512×832).
- `pack_art.png`: železem kovaný balíček s oranžovou runou, pozadí odstraněno přes BiRefNet, 446×662.
- `app_icon.png` (launcher ikona v manifestu): mág v kápi, 512×512, zaoblené rohy průhledné podle bronzového rámu.
- Pozadí bojiště (`castle_background*`): první pokus (dávka `bojiste`) měl švy uprostřed a hrady na krajích, prompt zmiňoval „levou a pravou čtvrtinu“. Proto nová dávka `bojiste2`:
  - prompty z prvního kola, které se uživateli líbily;
  - souvislá malba, dominanta uprostřed horizontu, volné kraje;
  - bez kouře a ohně (doanimují se).
- `tools/battlefield_mock.py`: náhled pozadí s hrady a hradbami v rozměrech hry (ořez Crop, hrad 110×165 dp, hradba 42×58 dp). Výstup je `design/regen/bojiste_mock.jpg`.
- Pozadí zatím **nenasazena**. Animace v `BattlefieldAmbience` a plameny pochodní jsou napasované na pixely starých obrázků. Po výměně se musí vypnout nebo přenastavit.
- Sestaveno, nainstalováno; v telefonu neověřeno (zamčený).

## [2026-11-22] ui | Mulligan: texturovaná bronzová deska místo ploché výplně

- Střed panelu mulliganu byl roztažený plochý „pergamen“ ze středu `dialog_frame` (devítidílné kreslení ho roztáhne asi 2,5×), takže působil mdle.
- Nově:
  - `dialog_frame_open.png` je stejný rám s průhledným středem; maska vznikla flood fillem olivového pergamenu, okraje jsou vyhlazené.
  - `mulligan_bronz.jpg` je samostatně malovaná deska, Krea + darkmage, 1680×720: patina, jemné škrábance, slabě vyryté runy a filigrán u okrajů. Původně modrošedou malbu jsem gradientní mapou převedl do bronzového tónu starého pergamenu.
  - `Modifier.frameTextureFilled()` (`PlainButton.kt`) kreslí výplň ořezem (Crop, bez roztažení) pod devítidílný rám s otvorem.
- Použito jen v `MulliganOverlay`. Ostatní dialogy (`dialogFrame()`) se nemění.
- Varianty (hladká rytina, tepané důlky) jsou v `design/ui_redesign/mulligan_bronz_varianty.jpg`, snímek z telefonu v `mulligan_bronz_telefon.png`.
- Ověřeno v telefonu.

## [2026-11-22] art | Zbylé avatary ve stylu darkmage

- Přegenerovány i avatary, které v prvním kole chyběly: `player_icon_3/4/6/9/11` a `enemy_icon_3`. Dávka `avatary_zbytek`, přehled `design/regen/avatary_zbytek.jpg`.
- Témata zůstala, ale liší se od ostatních avatarů: obsidiánová lebka s rudou trhlinou, rohatá démonická lebka, hrad za soumraku, runový mág, goblin s hořícími kartami, ghúl.
- Nasazeno: 3→v2, 4→v1, 6→v1, 9→v1, 11→v3, enemy 3→v2.
- Zmetky: brána 2/4 má v bráně kreslenou postavičku, goblin 1 má bílý roh.
- Přegenerované jsou teď všechny `player_icon_1–16` a `enemy_icon_1–3`. `hammer_icon` je ikona UI, ne avatar.
- Oprava čitelnosti (uživatel: text a vypnuté tlačítko „Vyměnit“ splývají):
  - `mulligan_bronz.jpg` je tmavší a klidnější: velké světlé skvrny utlumené high-passem, rytina a škrábance zůstaly, odchylka jasu klesla z 18 na 10;
  - texty mulliganu (podtitulek, badge, nápověda tutoriálu, timer) mají tmavý stín `MullTextStyle`;
  - vypnuté „Vyměnit“ je železné se ztlumeným textem místo 35% bronzu. Bronzové je, až když jsou vybrané karty. „Hrát bez výměny“ má po potvrzení 75 % místo 35 %;
  - `PlainButton` dostal parametr `disabledAlpha`, výchozí hodnota 0,35 zůstává.
- Ověřeno v telefonu: text je čitelný, vypnuté „Vyměnit“ je železné, po výběru karty se rozsvítí bronzové.
- Tlačítko „Vyměnit“ má pevnou šířku: `rememberTextMeasurer` změří „{mulliganSwap} (88)“ a přičte paddingy. Dřív se po výběru karty přidalo „(1)“, tlačítko se rozšířilo a řada tlačítek poskočila.
  - `widthIn(min)` nestačil, zůstal posun 2 px; proto `width`.
  - Ověřeno v telefonu porovnáním snímků (0 karet / 1 / 2): posun 0 px.

## [2026-11-22] art | Výběr zbylých avatarů uživatelem, avatary 17–20

- Podle výběru: `player_icon_4` → v3, `enemy_icon_3` → v3. `player_icon_3/6/9` zůstaly (v2/v1/v1).
- Goblin (`player_icon_11`) měl v ruce obyčejné hrací karty se symboly barev. Přes Qwen Edit s referencí `card_back_frame.png` jsou teď herní karty s naším rubem.
- **Nové avatary `player_icon_17–20`** (obsidiánová lebka v3, beraní lebka v2, runový mág s runou v dlani v2, goblin vějířem herních karet v2) přidány do `AVATARS` a `avatarResId` v `ProfileScreen.kt`. V profilu je teď 20 avatarů.
- Ruby Bažin (v3) a Trpaslíků (v1) nasazené už v `98c83bf`, uživatel výběr nechal na mně.
- Ověřeno v telefonu (Profil → Vzhled → Ikona).

## [2026-11-22] fix | Ikona soupeře v kampani ukazuje jeho portrét

- Hlášení: v kampaňové hře měl soupeř v horní liště starou nebo náhodnou ikonu (Krysí Zaklínač: emoji krysy).
- Příčina: horní lišta (`GameScreen`) a záznam hry (`GameViewModel`) braly `CampaignOpponent.avatar`. To je u většiny soupeřů emoji nebo sdílená `player_icon_10`. `avatarResId()` navíc portréty kampaně neznal.
- Oprava:
  - nová vlastnost `CampaignOpponent.portrait` = `cardArt`, výjimka je samostatný `*_profil` (Goblin král);
  - používá se v horní liště, záznamu hry, logu schopností a na výsledkové obrazovce;
  - `avatarResId()` padá na `avatarDrawableRes()`, takže zná `goblin_*`, `hory_*`, `bazina_*`, `citadela_*`, `draci_*`;
  - v `GameHUD` obrázkový avatar vyplní celý kruh (26 dp), emoji zůstává 20 dp.
- Ověřeno v telefonu: Dračí Šaman má v horní liště svůj portrét, který vyplní celý kruh.

## [2026-11-22] sound | Vlastní zvuk zahrání pro 178 karet

- Hlášení: plno karet nemělo vlastní zvuk, hrály jen obecné `card_attack*`, `build`, `card_resource`, `card_play`. Vlastní zvuk mělo 18 z 197 karet.
- Uživatel chtěl 1–1,5 s, kvalitně a podle obrázku i textu karty.
- 178 zvuků vygeneroval lokálně Stable Audio 3 Small-SFX přes `comfy_sound` (rozšíření „Ollama + ComfyUI (LAN)“).
  - Prompty jsou psané anglicky podle názvu, popisu a artu karty.
  - Na kartu vznikly 3 varianty, u 28 karet s krátkým nebo řídkým výsledkem další 4–8 s hutnějším promptem.
- Výběr a úprava skriptem:
  - skóre = délka znění + hustota − přebuzení;
  - ořez od nástupu na 1,0–1,5 s, fade-in 5 ms, fade-out 200 ms;
  - hlasitost: nejhlasitější 400 ms na −14 dBFS RMS (medián starších zvuků karet), špička ≤ −1 dBFS, měkký limiter max. 4 dB.
- Formát: WAV 16 bit stereo 44,1 kHz jako `arrow_hit.wav`, celkem ~39 MB. APK debug má 250 MB.
- `CardPresentation.kt`: `soundResId = R.raw.<nazev>` doplněn do 179 záznamů (`"T48"` Upír zlatý sdílí `upir.wav`). Všech 197 karet má teď vlastní zvuk.
- Nová stránka [[systems/card-sounds]]: postup a tabulka karta → zvuk. Zvuky k poslechu jsou v `C:\Users\Scratch\Pictures\Generated\zvuky\karty\vybrane\`.
- Sestaveno a nainstalováno do telefonu, aplikace se spustí. Zvuky ve hře uživatel zatím neposlouchal.

## [2026-11-22] tool | deckbuilder.html: poslech zvuků karet a označení špatných

- Uživatel chtěl zvuky karet poslouchat ve stránce, protože „některé jsou opravdu zlé“.
- Každá dlaždice karty má 🔊 (přehraje zvuk z `res/raw`, `stopPropagation`, takže v Deck Builderu kartu nepřidá) a 👎 (označí zvuk jako špatný, `localStorage` `termiti_bad_sounds`, červený proužek na dlaždici).
- V hlavičce je „👎 Špatné zvuky: N“, kliknutí zkopíruje seznam do schránky. Přibyl filtr „👎 Zvuk“. V Designer módu jsou tlačítka u vybrané karty.
- `SOUND_MAP` (197 karet, ID → soubor včetně `.mp3`) je vygenerovaný z `CardPresentation.kt`. Cesta je relativní `../../../../res/raw/`.
- Ověřeno v prohlížeči přes lokální HTTP server se stejnou strukturou složek: všech 197 zvuků se načte, přehrání nezmění balíček, označení, počítadlo a filtr fungují. Přes `file://` jsem to netestoval, panel prohlížeče otevírá soubory jako `data:` URL.

## [2026-11-22] sound | Zvuky karet z knihoven nahrávek místo Stable Audio

- Uživatel: většina vygenerovaných zvuků je „hrozná“, Magický pramen „uši rvoucí“. Dobré jsou Berserk a Nestabilní vír.
- Příčina:
  - 54 ze 178 zvuků mělo přes 10 % energie nad 6 kHz (syčení), dobré zvuky kolem 1 %;
  - normalizace podle RMS je ještě zesílila: Magický pramen −8,3 LUFS proti mediánu −12,1;
  - výběr variant byl naslepo.
- Uživatel stáhl Sonniss GDC 2024 (23,5 GB) a GDC 2026 (7,5 GB). Weby Sonnissu a Kenneyho blokují automatické stahování Cloudflarem. K tomu RPG Sound Pack (CC0) z dřívějška.
- 436 relevantních WAV je rozbaleno mimo repozitář do `C:\Users\Scratch\Pictures\Generated\zvuky\knihovny\` a rozřezáno na události.
- Ke každé ze 176 karet je v `map.tsv` 1–3 vrstvy (zdroj, událost nebo čas, posun, zesílení).
- `render.py`:
  - míchá, převzorkuje na 44,1 kHz a ořízne na max 1,5 s;
  - K-vážená hlasitost −12,5 LUFS;
  - u jasných zvuků low-pass 10 kHz a −1,5 dB;
  - limiter −1 dBFS.
- Kontroly: zesílení nad +15 dB (šum) a pozdní nástup (nad 0,3 s) vedly k výměně zdroje nebo výřezu u 23 karet.
- Berserk, Nestabilní vír a starší nahrané zvuky zůstaly. Kód se neměnil, soubory mají stejná jména.
- Sestaveno (`assembleDebug`). Instalace do telefonu neproběhla, adb telefon neviděl.
- Licence Sonniss zakazuje šířit zvuky jako zvuky, a repozitář je veřejný. Uživatel 2026-11-23 rozhodl pushnout i tak, na vlastní riziko.
- Lokální Ollama má jen `gemma4:12b`, ta audio neumí.

## [2026-11-23] ingest | Revize zvuků karet, Náhlá smrt
- Uživatel: Náhlá smrt má být dvojí úder zvonu stejné hloubky, zněla „skoro jak na svatbě“. Rozbor potvrdil dva různé zvony (E6 → F5) ze zdroje Church Bells „3 Different“.
- Syntetický zvon uživatel odmítl („odporný“). Výsledek: první úder z původního `nahla_smrt.wav` (0,32–0,92 s, před nástupem zvonu F5) zahraný 2×, 1,2 s, −12,5 LUFS, `tools/nahla_smrt_2x.py`.
- Magické rozdělení `"103"`: uživatel „zní jak špatné Star Wars“ (zdroj ELECMisc Impact Electric). V revizi přidán seznam dalších sci-fi/elektrických zdrojů.
- Magie `"004"`: uživatel „odporně, nemagicky“ (zdroj MAGAngl Magic Light Spell, vrchol až v 1,0 s).
- Chaotická jiskra `"C01"`: uživatel „jak starý rozbitý CRT televizor“ (zdroj ArcDesign15 + praskání ohně). Elektrické zdroje jsou zatím 3 ze 3 špatně.
- Krádež chaosu `"C04"`: „není nic slyšet“. Příčina systémová: `render.py` srovnává hlasitost v celém pásmu, u dunivých zvuků je tak slyšitelná část na telefonu o 15–30 dB tišší (měřeno po high-passu 300 Hz; nejhorší Telekineze −43,8 LUFS). Seznam 14 karet v `design/zvuky_revize.md`.
- Chaotická trofej `"C28"`: „bouchnutí do stolu s příbory“ (chainmail + pilník o železo).
- Zásoby kamene `"011"`: „jak prolítající UFO“ (RPG Sound Pack „spell“ + stone impact).
- Posila hradu `"005"`: „skřípající dveře“ (Creaking Door + kámen až v 0,58 s).
- Náhlá smrt podruhé: výřez do 0,92 s zněl „useknutě“. Nově oba údery doznívají (1,93 s), druhý zvon F5 je z dozvuku vyfiltrovaný notch filtry.
- Závěr: zdroje z 2026-11-22 byly vybrány podle názvů souborů bez poslechu, 8 z 8 poslechnutých karet nesedí. Nové zdroje vybírat jen s poslechem (MiMo-Audio nebo uživatel).
- Rozbor všech 193 WAVů (výška úderů, nástupy, vrchol) + porovnání zdrojů s kartami: `design/zvuky_revize.md`. Nikdo to zatím neposlouchal; opravy s novými zdroji patří na PC se zdroji.

## [2026-11-23] ingest | Dialogy: bronzová deska jako mulligan, nadpis na lemu rámu
- Uživatel: textura mulliganu (malovaná deska `mulligan_bronz.jpg`) se líbí, chce ji i v ostatních dialozích; nadpis má splývat s okrajem rámu jako v návrhu (`design/ui_redesign/po_dialog.jpg`), ne viset jako tlačítko uprostřed pergamenu.
- `PlainButton.kt`:
  - `dialogFrame()` kreslí `frameTextureFilled(dialog_frame_open, mulligan_bronz)` místo `dialog_frame` s natahovaným pergamenem;
  - nový `DialogPanel` = rám, horní odsazení jen `DialogTitleTop` (3 dp), takže deska nadpisu leží na horním lemu rámu, a stín pod texty (`DialogTextShadow`, jako `MullTextStyle` mulliganu);
  - `DialogTitle` má měkký vržený stín pod deskou.
- Přes `DialogPanel` jdou: konec hry (výhra, prohra, remíza), konec arény, online konec hry a online menu, opuštění hry, log, ztracené karty, změna limitu, rozhodovací karty (`DecisionOverlay`), vzdání a volba obtížnosti roguelike.
- Výsledek kampaně (`CampaignResultScreen`) a konec roguelike běhu (`RogueEndScreen`): obsah je nově v tomto panelu, velký volný nadpis nahradila deska na lemu (26 sp); oddělovač pod nadpisem konce běhu zmizel.
- Beze změny: mulligan (už to tak měl), roguelike odměna (`RogueRewardScreen`, obsidiánová obrazovka jako Tvorba balíčku, není to dialog na pergamenu).
- Sestaveno (`assembleDebug`). Emulátor nešel spustit (málo místa na disku pro userdata) a telefon nebyl připojený. Srovnání s návrhem je proto vykreslené skriptem ze stejných textur a geometrie: `design/ui_redesign/dialog_nadpis_srovnani.jpg`. Ve hře zatím neověřeno.

## [2026-11-23] ingest | Náhodný rub karet AI v supernáhodném a constructed
- Uživatel: v supernáhodném a vlastním balíčku (constructed) má AI soupeř náhodný cardback.
- `GameBattlefield.kt`: `randomOpponentCardBackResId()` losuje ze všech 12 rubů: obecné `card_back_frame` až `card_back_frame_7` i ruby lokací kampaně (goblin, bažiny, trpaslík, citadela, drak). Ruby lokací uživatel výslovně chtěl přidat, i když jsou odměnou za bosse (u náhodných hradů zůstávají skiny lokací vynechané).
- `GameViewModel.opponentCardBackResId` se losuje jednou v `restartGame()` (jen supernáhodný a constructed). Kampaň, aréna a roguelike ho nastaví zpět na základní rub. `GameScreen` ho použije, když hra nemá `campaignOpponent`.
- Kampaň beze změny (rub lokace), roguelike a aréna mají dál základní rub.
- Sestaveno (`assembleDebug`), ve hře neověřeno (emulátor nemá místo na disku).

## [2026-11-23] ingest | Sub-menu s pozadím Temného mága
- Uživatel: po prokliknutí z hlavního menu (např. „Hrát“) chybělo pozadí s mágem.
- `PlayMenuScreen`, `OnlineMpScreen`, `ProfileScreen`, `ProfileSetupScreen`, `SettingsScreen` a `ShopScreen` používají `menu_bg_mage` místo `menu_bg`. Rám a pochodně jsou v obou obrázcích pixelově stejné, takže pozice pochodní ani rozložení se nemění. `menu_bg` teď v kódu nic nepoužívá.
- Sestaveno (`assembleDebug`), ve hře neověřeno (emulátor nemá místo na disku). U obsahem bohatých obrazovek (obchod, profil, nastavení) zkontrolovat čitelnost nad malbou mága.

## [2026-11-23] ingest | Tlačítka hlavního menu: hierarchie, Cinzel, odezva na stisk
- Uživatel vybral z návrhu body 1–3 (hierarchie, písmo, stisk). Body 4 (barevná záře medailonu) a 5 (popisky ikon vpravo) zatím ne.
- `MenuScreen.kt`, `MenuButton` (platí i pro sub-menu, která ho používají):
  - nový parametr `primary`; v hlavním menu ho má HRÁT. Kolem desky pulzuje žhavá bronzová záře (2,2 s), plocha desky je teple nasvícená a text je o 10 % větší v plném zlatě (`TitleGold`);
  - text všech obrázkových tlačítek je Cinzel Bold verzálkami se svislým přechodem a stínem jako logo. Vedlejší tlačítka mají tlumený pergamen (`MenuTextParchment`);
  - stisk: tlačítko se zmáčkne na 97 % a rozjasní (Screen 14 %). Obdélníkový ripple se zaoblenými rohy, který na tvar textury neseděl, je pryč (`indication = null`).
- `CinzelBold` v `CampaignMapScreen.kt` je nově `internal`.
- Sestaveno (`assembleDebug`), ve hře neověřeno (emulátor nemá místo na disku). Náhled vykreslený skriptem ze stejných textur: `design/ui_redesign/menu_tlacitka_srovnani.jpg`.

## [2026-11-23] ingest | Otevírání balíčků: „NOVÁ“ na středu štítku
- Uživatel: v obchodě při otevírání karet není text „NOVÁ“ nad kartou vystředěný ve štítku.
- Příčina: `Text` v `Box(contentAlignment = Center)` centruje celý řádek písma, tedy i rezervu na diakritiku nahoře, dotažnice dole a `letterSpacing` za posledním písmenem. Verzálky ve štítku 58×20 dp pak opticky nesedí.
- `PackOpening.kt`: štítek kreslí text přes `TextMeasurer`/`drawText`. Střed výšky verzálek (0,711 em, Roboto) je na středu štítku a šířka je bez mezery za posledním písmenem.
- Sestaveno (`assembleDebug`), ve hře neověřeno (emulátor nemá místo na disku).

## [2026-11-23] ingest | Nastavení: hraní karet tažením
- Uživatel: druhá možnost hraní karet. Výchozí zůstává klepnutí (zahrát) a tah nahoru (zahodit). Nově lze kartu přetáhnout na střed obrazovky jako ve skutečnosti a zahodit ji tahem dolů mimo obrazovku.
- Nastavení → „🃏 Hraní karet“: Klepnutím / Tažením, s nápovědou pod volbou. Ukládá `GameSettings.dragToPlay` (nový `GameSettings.kt`, klíč `drag_to_play` v `termiti_settings`, init v `MainActivity`). Texty jsou v `cs.json`, `en.json` a `LanguagePack`. Střed nastavení se teď dá posouvat, protože volba přidala výšku.
- `HandDrag.kt`, `Modifier.cardDragToPlay` na kartě v ruce (`GameHUD.HandPanel`):
  - gesto začne jen převážně svislým tahem, vodorovný tah dál posouvá ruku;
  - tažená karta se kreslí ve vrstvě letu (`FlightOverlayState.dragGhost`, `DragGhostView`), protože ruka ořezává obsah (`clipToBounds`, `LazyRow`). Karta v ruce je mezitím skrytá;
  - zóny podle panelu ruky: střed karty nad horní hranou = zahrát (karta se zvětší na 108 %), pod spodní hranou = zahodit (karta zčervená). Jinde se karta vrátí do ruky;
  - při zahrání a zahození se pozice puštění zapíše do `flight.sources` a připíchne (`pinnedSources`). Let do slotu tak začne odtud a `trackFlightSource` ho nepřepíše. Po 1,5 s se připíchnutí uvolní (odmítnuté zahrání online → karta se v ruce znovu ukáže).
  - Nehratelná karta (suroviny, ne na tahu) nebo už použité zahození se jen vrátí.
- V režimu tažením klepnutí kartu nezahraje a tah nahoru ji nezahodí. Podržení (náhled karty) funguje dál. Tutoriál používá vždy klepnutí.
- Platí pro offline i online hru (obě používají `HandPanel` a `LocalFlightOverlay`).
- Sestaveno (`assembleDebug`), ve hře neověřeno (emulátor nemá místo na disku). Na telefonu vyzkoušet hlavně posouvání plné ruky do stran a zahození tahem dolů.

## [2026-11-23] design | Návrhy nových malých UI ikon (ComfyUI)
- V ComfyUI (krea, 512×512, průhledné pozadí přes BiRefNet) vygenerovány návrhy: hvězda, prach, diamant, zlato, k tomu hodiny, fajfka a kladivo. U hvězdy, prachu, diamantu a zlata jsou dva koncepty (A, B), u ostatních jeden; od každého 4 varianty.
  - hvězda A tlumené kované zlato, B zářivé zlato;
  - prach A hromádka fialového třpytu, B víření (tmavý okraj);
  - diamant A z boku 3/4, B souměrný zepředu;
  - zlato A mince s věží (tlumená, nazelenalá), B sloupek zářivých mincí s korunou;
  - hodiny jako přesýpací hodiny, fajfka ze smaragdu se zlatým okrajem, kladivo kovářské.
- U prachu dal styl `darkmage` celou scénu s pochodněmi. Pro malé ikony je lepší ho vynechat a štětcový styl psát rovnou do promptu („painterly hand-painted… isolated on a plain flat background, no scene“).
- Srovnání se současnými ikonami (velký náhled a skutečná velikost): `design/ui_redesign/ikony_navrhy.png`. Originály jsou v `Pictures/ComfyUI-Claude/ui_ikony/<ikona>/`. Zatím nic nenasazeno, čeká na výběr.

## [2026-11-23] design | Nasazeny nové malé UI ikony
- Výběr uživatele z `design/ui_redesign/ikony_navrhy.png`: hvězda B1, prach A4, diamant B3, zlato A1 (mince s věží), hodiny A1 (přesýpací hodiny), fajfka A3, kladivo A4.
- Uloženy přes stávající `star_icon`, `dust_icon`, `diamond_icon`, `goldcoin_icon`, `clock_icon`, `check_icon`, `hammer_icon` (`res/drawable`). Oříznuté na obsah, delší strana 128 px (dřív asi 50 px), průhledné pozadí. Kód se neměnil, ikony se všude kreslí do čtverce a zmenšují se, aby se vešly.
- Náhled vedle čísel (před a po): `design/ui_redesign/ikony_nasazene.png`. Sestaveno (`assembleDebug`).

## [2026-11-23] fix | Tažení karty: bez zvětšení na hraně ruky
- Režim „Tažením“: karta už se při přechodu z ruky nad bojiště nezvětšuje (dřív skokem na 108 %, hráč to vnímal jako rušivé). Velikost zůstává stejná, zónu pro zahrání ukazuje jen zlatý okraj (`DragGhostView` ve `FlightOverlay.kt`).
- Zlatý okraj se ukáže jen u karty, kterou lze zahrát (`DragGhost.playable` plní `cardDragToPlay` z `canPlay`). Dřív se rozsvítil i u nehratelné karty.

## [2026-11-23] release | v0.7.3
- `versionCode` 22, `versionName` 0.7.3; CHANGELOG: nové ikony, tažená karta bez zvětšení.

## [2026-11-23] ui | Hlavní menu, menu Hrát a online lobby: volby jako nápisy (varianta B)
- Uživateli se nelíbily velké tmavé desky tlačítek, které zakrývaly mága v pozadí. Ze tří náhledů z reálných prvků hry (`design/ui_redesign/menu_varianty.jpg`: A obsidiánové desky, B jen nápisy, C medailony) vybral B. Po prvním nasazení chtěl odebrat medailony s ikonami před nápisy a text trochu zvýraznit; pak totéž i pro online lobby.
- `MenuScreen.kt`, nové prvky:
  - `MenuTextOption`: nápis v Cinzelu na ose sloupce, případně otazník s pravidly za ním (vlevo stejně široké prázdné místo, text zůstává na ose); `enabled` ztlumí a vypne volbu, dlouhý text se zkrátí třemi tečkami.
  - Pod písmeny je druhá vrstva textu plnou barvou s rozmazaným stínem: tmavý obrys pro čitelnost přes plameny, u HRÁT pulzující žhavá záře. Stín nesmí mít vrstva s `brush` – Android ho pak kreslí barvami přechodu, takže místo tmavého obrysu vznikla světlá mlhavá záře.
  - `MenuHelpBadge` (kulatý bronzový otazník), `MenuOptionDivider` (bronzová linka s kosočtverečkem), `Modifier.menuVeil()` (tmavý oválný závoj za volbami).
- Písmo: HRÁT 7,4 % výšky obrazovky v plném zlatě, ostatní 5,2 % ve světlém pergamenu (`MenuTextBright`).
- Použito v hlavním menu, `PlayMenuScreen` (pod logem bronzová linka) a v online lobby (`LobbyPanel` v `OnlineMpScreen.kt`). `MenuButton` s deskami zůstává jinde (připojení k serveru, obchod, konec hry); nepoužívaný `ModeRow` smazán.
- Sestaveno, nainstalováno a ověřeno v telefonu (S23): všechna tři menu, otazník otevře pravidla. Snímek: `design/ui_redesign/menu_napisy_telefon.jpg`.

## [2026-11-23] ui | Nápis DARKMAGE bez desky, hlava mága je vidět
- Uživatel: logo s deskou zakrývalo hlavu Temného mága v pozadí, chtěl z něj jen text.
- `res/drawable/logo_darkmage_text.png` (863×170): zlatá písmena vyříznutá z `logo_darkmage.png` (oblast x 276–1112, y 120–258). Maska podle teploty barvy (R−B), ne jen jasu: spodní zkosení písmen je tmavé (jas 37–66), ale teplé (R−B 37–61), deska je jas ~10 a R−B do 10. Volnější práh platí jen do ~6 px od jasného těla písmen, nad písmeny jen jasné patky, malé oddělené skvrny se zahodí. Dřívější verze (vysoký práh jasu a zúžení masky) usekávala spodek D a G. Pod písmeny zapečený tmavý stín. Skript: `design/ui_redesign/logo_text_extract.py`.
- `MenuTitle` (`MenuScreen.kt`): umístění se počítá z pozadí (ořez jako u pochodní), ne z vystředěného sloupce voleb – spodek písmen je těsně nad špičkou kápě (y = 225 z 925 px pozadí). Dřív nápis při přechodu do menu Hrát poskočil nahoru (menu Hrát má `statusBarsPadding` a vyšší sloupec). Ve sloupcích zůstává prázdné místo po logu (`menuTitleSpace`), volby se neposunuly. Ověřeno: oblast nápisu je v obou menu na pixel stejná. `logo_darkmage.png` dál používá první nastavení profilu.
- Ověřeno v telefonu (S23), snímek: `design/ui_redesign/menu_napis_darkmage.jpg`.

## [2026-11-23] ui | Pozadí menu: opravená ruka mága a animace (krystaly, oheň, kouř)
- Uživatel: Temný mág měl na levé ruce (vpravo na obrázku) jen čtyři prsty; pozadí chtěl animované – kouř, oheň, levitující krystaly.
- Ruka: `comfy_inpaint` dával velké bledé realistické ruce bez ohně (i jemný inpaint 0,35 měnil barvu do červena a ztrácel prsty). Použito zrcadlo druhé ruky (pět prstů, stejný ohnivý styl, pozice zrcadlově +10/+10 px) vložené přes měkkou eliptickou masku; maska končí u konečků prstů, jinak se do obrázku dostal kus zrcadleného rámu okna. Uloženo do `menu_bg_mage.jpg`; originál v `Pictures/Generated/ui/menu_bg/menu_bg_mage_puvodni.jpg`.
- Animace (`MenuBackground.kt`, nahrazuje statické `menu_bg_mage` ve všech obrazovkách menu: hlavní, Hrát, lobby, profil, první nastavení, nastavení, obchod):
  - `menu_bg_mage_clean.jpg`: pozadí bez osmi levitujících krystalů (místa doplněná `comfy_inpaint`, denoise 1, mimo krystaly originál);
  - `menu_bg_crystals.png`: krystaly vyříznuté z originálu jako atlas 628×394 od bodu 557,86 pozadí. Maska = rozdíl originálu a čistého pozadí, bez tyrkysové mlhy, konvexní obal větších částí; krystal vpravo nahoře splývá s tmavým pozadím, má ručně zadaný obrys. Skript: `design/ui_redesign/menu_bg_crystals_extract.py`;
  - krystaly se vznášejí ±5 px pozadí a kývají ±3° (perioda 3,6–5,7 s, každý jinak), z dlaní stoupají jiskry (26 na ruku, aditivně) a mihotá se záře, vedle rukou stoupá kouř: chuchvalce z textury `menu_smoke.png` (fraktální šum, 2×256 px, bílá s průhledností) zbarvené do světle tyrkysové, rostou, točí se a mizí (první verze z prostých kruhových přechodů na tyrkysovém pozadí skoro nebyla vidět);
  - obrázky se načítají v původní velikosti (`inScaled = false`), `res/drawable` by je jinak zvětšil podle hustoty displeje; čas se čte jen při kreslení, menu se kvůli animaci nerekomponuje.
- `menu_bg_mage.jpg` (s krystaly) kód už nepoužívá, zůstává jako zdroj.
- Animace se při přepnutí menu (Hrát → Constructed, lobby…) neresetují: `rememberMenuTime()` je sdílený čas od prvního snímku po spuštění aplikace (osa Choreographeru). Používá ho pozadí i `TorchFlame` (pochodně, i na bojišti) – dřív měla každá obrazovka vlastní `rememberInfiniteTransition` od nuly. Kývání pochodně je teď −cos (dřív FastOutSlowIn tam a zpět), periody zůstaly. Obrázky pozadí se načtou jednou za běh. Sdílený čas se v nové obrazovce hned nastaví na aktuální hodnotu (System.nanoTime − počátek): s nulou první snímek po přepnutí nakreslil animace ve stavu z času 0 a pak skočily zpět – uživatel to viděl jako lehké probliknutí. Ověřeno záznamem obrazovky (118 fps, tři přepnutí menu ↔ Hrát): celkový jas stejný, skokově se mění jen obsah menu v jediném snímku, krystaly, nápis a pochodně navazují.

## [2026-11-23] release | v0.7.4
- `versionCode` 23, `versionName` 0.7.4; CHANGELOG: menu s nápisy místo desek, nápis DARKMAGE nad kápí, animované pozadí (krystaly, jiskry, kouř), opravená ruka mága, bez probliknutí při přepnutí menu. `PROTOCOL_VERSION` beze změny.

## [2026-11-23] ui | Úvod menu: nápis DARKMAGE plynule najede
- Uživatel: při prvním spuštění má nápis plynule najet.
- `MenuScreen.kt`: nápis má vlastní nájezd `titleIn` (start 0,7 s, 2,2 s, `MenuIntroEasing` = ease-out quint `CubicBezierEasing(0.22, 1, 0.36, 1)`): snese se o 30 dp shora, rozsvítí se v první polovině a dosedne ze zvětšení 105 %. Volby se vynoří až po něm (start 1,8 s, 1,4 s). Klepnutí úvod přeskočí jako dřív.
- Ověřeno záznamem obrazovky: nápis se objeví ~1 s po vykreslení menu, za 1,2 s plynule sjede o 21 px na místo nad kápí, snímky po ≤ 17 ms, bez zaškobrtnutí.
- Plynulost: podmínka „úvod běží“ (vrstva pro přeskočení klepnutím) četla animovanou hodnotu přímo při skládání, takže se celé hlavní menu během úvodu přepočítávalo v každém snímku. Teď `derivedStateOf` – přepočet jen na začátku a na konci.

## [2026-11-23] ui | Rudé oči Temného mága, tmavé spuštění
- Uživatel: ať mág občas rudě zažhne očima (zhruba jednou za 15 s, mrkne); pak „o něco větší a pomalejší mrknutí“.
- `MenuBackground.kt`: oči pod kápí (pozadí x 853 a 887, y 331; obličej je tmavý ovál se středem x = 870), mírně skloněné dovnitř (mračí se). Každých 15 s jednou, v cyklu pokaždé jindy (2–11 s, `hash01`): náběh 0,5 s, svítí s jemným mihotáním, pomalé mrknutí 1,3–1,9 s (víčko oko svisle zúží až do zavření a zase otevře), doznění 0,7 s. Rudá záře kolem + žhavé jádro (aditivně). Řídí se sdíleným časem, při přepnutí menu se neresetují. Snímky mrknutí z telefonu: `design/ui_redesign/menu_oci_mrknuti.png`.
- Spuštění: `Theme.Material.Light` mělo bílé pozadí okna, takže před vykreslením hry ~0,4 s svítila bílá obrazovka (i systémová úvodní obrazovka Androidu 12+). `windowBackground` a `windowSplashScreenBackground` (values-v31) jsou teď `@color/launch_background` (#0E0B0C). Ověřeno záznamem: jas od spuštění nepřekročí 35.

## [2026-11-23] ui | Pohyb prstů mága, úvod ikon: truhla, kolo, dveře
- Uživatel: ať mág nepatrně hýbe prsty; při prvním spuštění ať se truhla (Obchod) otevře, kolo (Nastavení) zatočí a dveře (Konec) pootevřou – dnešní pootevřené dveře jsou konečný stav, animace začíná ze zavřených.
- Prsty (`MenuBackground.kt`): oblasti rukou (pozadí x 370 / 1170, y 555 / 565, 170×160) se kreslí přes `drawBitmapMesh` se sítí 10×10; okraje stojí, uvnitř posun nejvýš ~2 px pozadí, fáze se mění napříč rukou (každý prst jinak), periody ~3,3 a ~4 s. Výřezy rukou z `menu_bg_mage_clean` se vytvoří jednou za běh.
- Ikony: `menu_icon_chest_open.png` (Qwen Image Edit z medailonu `button_3`, varianta 2), `menu_icon_door_closed.png` (z `button_6`, varianta 4, barvy srovnané s originálem – Qwen ji dal světlejší), `menu_icon_gear_disk.png` (vnitřní kotouč `button_5`). Všechny 106×107 = výřez textury kolem medailonu, jen vnitřní kruh (poloměr 41 / 36 px). Zdroje v `Pictures/Generated/ui/menu_ikony/`.
- `IconMenuButton(overlay = …)` + `MedallionLayer` (`MenuScreen.kt`): vrstva přes medailon, alfa a natočení se čtou až při kreslení. Úvod hlavního menu (jen při prvním zobrazení za běh): truhla se v 1,2 s otevře (0,38 s), drží 1,5 s, zavře; kolo se od 1,5 s jednou otočí (1,9 s); dveře jsou od začátku zavřené a v 2,0 s se pootevřou (0,65 s). Klepnutí úvod přeskočí do konečného stavu.
- Oprava po prvním vyzkoušení (uživatel: „truhla je zavřená“, „kolečko se netočilo kolem své osy“):
  - úvod se nespouštěl: hra po spuštění přepne na šířku a Android aktivitu vytvoří znovu; úvod se rozběhl v první (neviditelné) verzi, ve viditelné už byl označený jako přehraný. Teď je úvod jedna časová osa pro celý proces (`menuIntroStartNs`), začíná v prvním snímku na šířku a všechny fáze (nápis, volby, truhla, kolo, dveře) se z ní počítají (`introPhase`), takže znovuvytvoření aktivity úvod nepřeruší;
  - kolo se točilo kolem středu medailonu (76 / 53,5), ale kolo na ikoně má střed 74 / 52,5 → `MedallionLayer(pivotTexX, pivotTexY)`. Ověřeno záznamem: fitovaný střed otáčení leží ve středu díry kola (odchylka ≤ 1 px obrazovky), truhla se otevře v 1,6–2,8 s, dveře se pootevřou kolem 2,4 s.
- Uživatel: truhla má po úvodu zůstat otevřená. `chestOpen` = jen otevření v 1,2 s (0,38 s), bez zavření; i při návratu do menu a po přeskočení úvodu je otevřená.

## [2026-11-23] ui | Nadpisy s tmavým obrysem, bronzový název balíčku v lobby
- Uživatel: nadpisy mimo hlavní menu splývají s pozadím; v multiplayeru označit název balíčku bronzově.
- `CampaignTitle` (`CampaignMapScreen.kt`, používají ho nadpisy všech obrazovek menu, kampaně, žebříčku, arény, dialogů i `PlainButton` s nadpisem): tři vrstvy se stejnou sazbou – měkký tmavý závoj (rozmazaný stín, ~35 % velikosti písma), tenký tmavý obrys (`Stroke`, ~5,5 % velikosti písma, min. 1 dp, kulatá spojení; 10 % bylo na uživatele moc tlusté) a zlatý přechod navrch. Dřív jen jemný stín.
- `MenuTextOption(highlight = …)`: část textu za popiskem bronzovým přechodem (`MenuTextBronze`); v online lobby „BALÍČEK · “ pergamenově a název balíčku bronzově.
- Ověřeno v telefonu (online lobby).
- Otevřená truhla (`MedallionLayer(menu_icon_chest_open)`) i na ikoně Obchodu v menu Hrát, profilu, nastavení a obchodu – dřív tam byla původní zavřená (uživatel).

## [2026-11-23] sound | Zvuky otevírání balíčků z nahrávek
- Uživatel: proces otevírání balíčků se líbí, zvuky ne. Byly syntetické (zvonky, šum, sweep v `SoundManager`).
- Nahrávky z „400 Sounds Pack“ (Chequered Ink, CC0, https://ci.itch.io/400-sounds-pack; zip v Downloads) a Sonniss GDC, sestavené skriptem `Pictures/Generated/zvuky/knihovny/_postup/pack_render.py` (K-vážená hlasitost jako zvuky karet, UI tišší): `pack_buy` (mince, −19 LUFS), `pack_charge` (šustnutí obalu, krok 1–3 výš přes rychlost SoundPoolu), `pack_burst` (trhnutí papíru + jasné kouzlo g294, −13), `pack_flip_1..3` (lízání karty), `pack_tension_short/long` (konec kovového riseru g069), `pack_reveal_rare` (cembalo), `pack_reveal_epic` (cembalo + kouzlo), `pack_reveal_legend` (žestě + úder g031 + kouzlo, −13,8, ztlumí hudbu), `pack_dust` (třpyt). Běžná karta má jen zvuk otočení. Poslech: `Pictures/Generated/zvuky/balicky/`.
- `SoundManager`: všechny se načtou do SoundPoolu (`packPlay`), API funkcí `playPack*` se nezměnilo.

## [2026-11-23] ui | Úvod ikon postupně, návrh Obchodu a Nastavení
- Ikony v úvodu hlavního menu jedou za sebou shora dolů (uživatel): truhla 1,2 s (0,45 s), kolo 1,85 s (1,3 s), dveře 3,3 s (0,7 s).
- Uživatel: Obchod (otevírání balíčků) a Nastavení vypadají proti hlavnímu menu špatně. Náhled nového vzhledu z reálných prvků (obsidián + bronz, Cinzel, art balíčku, drahokamy vzácnosti): `design/ui_redesign/obchod_nastaveni_navrh.jpg`. Schváleno a nasazeno (záznam níže).

## [2026-11-23] ui | Obchod, Nastavení a otevírání balíčků ve stylu obsidián a bronz
- Podle schváleného návrhu `design/ui_redesign/obchod_nastaveni_navrh.jpg`; prvky z `ObsidianBronze.kt` (`ObsButton`, `obsidianSurface`, `bronzeRim`, `obsidianPanel`, `BronzeDivider`, `obsLabelStyle`).
- `ShopScreen.kt`: střed rozdělený – vlevo zásoba balíčků (`PackShelf`, větší, odznak počtu jako obsidiánová pilulka, prázdná zásoba ztlumená s nápisem „ZÁSOBA JE PRÁZDNÁ“), vpravo bronzové hlavní tlačítko „OTEVŘÍT“ (se žhavou září) nebo „KOUPIT · 100“, „DO ZÁSOBY“ s obsidiánovými dlaždicemi 1× / 5× / 10× (`BuyTile`), drahokamy vzácnosti s procenty a záruka legendární karty Cinzelem. Nové texty `shopToStock`, `shopOpen`; `shopNoPacks` je „Zásoba je prázdná“ / „No packs in stock“.
- `SettingsScreen.kt`: jeden obsidiánový panel; popisky sekcí zlatým Cinzelem (emoji z jazykového souboru se při zobrazení odstraní), posuvníky kreslené (tmavá drážka s bronzovou hranou, bronzová výplň, jezdec bronzový kosočtverec se září), jazyk a hraní karet jako dvojice desek (`ObsButton`, vybraná bronzová).
- `PackOpening.kt`: proces beze změny; tlačítka Zpět / Otočit vše / Dokončit / Otevřít další / Koupit a otevřít jako `ObsButton`, ukazatele prachu a balíčků, štítky NOVÁ a prachu a řádek souhrnu jako obsidián s bronzovou hranou, nápovědy Cinzelem.
- Systémové Zpět v obchodě (zavře dotaz na nákup / otevírání, jinak menu) a v nastavení – dřív zavřelo celou hru (`BackHandler`).

## [2026-11-23] ui | Obchod: rozložení „Oltář“, šance na vzácnost
- Uživatel: první předělaný Obchod (balíček vlevo, akce vpravo) se nelíbil; z variant `design/ui_redesign/obchod_rozlozeni_varianty.jpg` vybral A „Oltář“ a hezčí tlačítko KOUPIT.
- `ShopScreen.kt`: sloupec na ose – nadpis, balíček mezi rukama mága pod kápí (`PackShelf`, vždy plně viditelný, odznak „× n“ i „× 0“ – uživatel: balíček nesmí být průsvitný), kované tlačítko `ForgedButton` (textura `button_bronze` z dialogů, ražený tmavý Cinzel, mince, pulzující záře; vedlejší `button_iron` se světlým textem): „KOUPIT · 100“ / „OTEVŘÍT“, pod ním 5× / 10× (se zásobou 1× / 5× / 10×), drahokamy šancí a dva řádky záruk. Dotaz na nákup s `ObsButton`.
- `Rarity.packWeight` (standardní sloty balíčku a údaje v Obchodě): běžná 55, vzácná 28, epická 15, legendární 2 (dřív 60 / 25 / 10 / 5) – zadání uživatele. Garantovaný slot `RARE_PLUS_WEIGHTS` (70 / 25 / 5) a záruka legendární za `PITY_PACKS` = 10 beze změny.

## [2026-11-23] release | v0.7.5
- `versionCode` 24, `versionName` 0.7.5; CHANGELOG: úvod menu (nápis, ikony), oči a prsty mága, Obchod Oltář, šance 55/28/15/2, zvuky otevírání, Nastavení, obrysy nadpisů, tmavé spuštění, systémové Zpět. `PROTOCOL_VERSION` beze změny (šance balíčků jsou jen v klientu).

## [2026-11-24] fix | Úvod menu: nápis DARKMAGE sjede shora
- Nápis při spuštění působil, že přijíždí z boku. Příčina: `graphicsLayer` byl v řetězci před `offset`, takže střed zmenšení (1,05 → 1) byl u levého okraje obrazovky a nápis při dosedání ujížděl do strany. Svislý posun byl navíc jen 30 dp.
- `MenuTitle` má teď parametr `enter: () -> Float` a vrstvu za `offset`. Nápis začíná celý nad horním okrajem obrazovky, sjíždí svisle dolů na své místo (stejné dobrzdění `MenuIntroEasing`, 0,7 s + 2,2 s) a během první části se rozsvítí. Nabídka Hrát volá `MenuTitle` bez animace.
- Sestaveno (`assembleDebug`), na telefonu neověřeno.

## [2026-11-24] fix | Nabídka Hrát: oddělovače na stejných místech jako v hlavním menu
- Odebrán nadbytečný oddělovač nad první volbou (Constructed). Sloupec voleb byl o něj vyšší, po vystředění se posunul a oddělovače neseděly s hlavním menu.
- Rozložení už nepočítá s okraji pro systémové lišty (`statusBarsPadding`/`navigationBarsPadding`), stejně jako hlavní menu.
- Obě obrazovky mají teď stejnou stavbu: 4 volby (výška `H*0.12`), mezi nimi 3 oddělovače široké `centerW*0.55`. Sestaveno, na telefonu neověřeno.

## [2026-11-24] ui | Profil ve stylu obsidián a bronz
- Uživatel: Profil by chtělo předělat (byly v něm texturové desky s rohy „X“, tlačítka `PlainButton`, Roboto, malé texty).
- `ProfileScreen.kt`, struktura beze změny (Přehled / Vzhled / Schopnosti / Debug), převedeno na prvky `ObsidianBronze.kt` jako schválené Nastavení: záložky a podzáložky vzhledu jako `ObsButton` (vybraná bronzová), `TexturedPanel` kreslí obsidián s bronzovou hranou (dlaždice statistik, řádky úkolů a schopností, mřížka vzhledu), nadpisy sekcí zlatým Cinzelem s `BronzeDivider`, ukazatele postupu v tmavé drážce s bronzovou hranou, tlačítka Převzít / ↺ / cena / ZAP / VYP jako `ObsButton`, vybraný vzhled s bronzovým rámečkem. Systémové Zpět vrací do menu.
- Ověřeno v telefonu (všechny tři hlavní záložky).

## [2026-11-24] ui | Kampaň: dorovnání do stylu obsidián a bronz
- Uživatel: „mrkni na kampaň“. Karty lokací a soupeřů zůstaly (jsou ve stylu karet), dorovnány prvky, které zůstaly ve starém stylu:
  - `CampaignBackButton` (obě obrazovky kampaně) jako `ObsButton` „← ZPĚT“;
  - podnadpis mapy Cinzelem s tmavým stínem a bronzovou linkou, popis lokace Cinzelem a počet „4 / 10“ bronzově;
  - stav pod kartou (VYČIŠTĚNO / n / 10 / ZAMČENO, PORAŽEN / BOJUJ!) Cinzelem, splněné bronzově světle místo zelené, odměny Cinzelem;
  - ukazatel postupu lokace v tmavé drážce s bronzovou hranou, výplň bronzová (vyčištěná zlatá) místo zelené / tyrkysové.
- Ověřeno v telefonu (mapa kampaně i lokace Temná citadela).
- Oprava (uživatel: BOJUJ / PORAŽEN nebylo na středu štítku): Cinzel bez odsazení písma je nižší než Roboto, stav soupeře posunut o 6 dp níž (offset 206 dp) a na mapě o 5 dp, písmo 9–9,5 sp s menším prostrkáním, aby se vešlo do štítku. Ověřeno na kartě soupeře, na mapě kampaně po posunu neověřeno.

## [2026-11-24] art | Ruby karet Styl 2–7 v novém stylu

- Poslední staré ruby `card_back_frame_2` až `_7` (256×416, čistě digitální styl) přemalovány malířsky jako ostatní ruby: dávka `tools/art_batches/ruby_styly.json` (Krea 2:3, celá karta se zaoblenými rohy na bílém pozadí), vyříznuto `tools/cutout_white.py … 512 832 48 0 1` → RGBA 512×832.
- Každý styl drží motiv a barvu originálu: 2 zlatá kompasová hvězda (navy + krémová, v1), 3 smaragd ve zelené gotické filigránu (v3; v rohu zbylo pár tmavých pixelů – alfa rohů převzata z rubu 2), 4 safírová koule se zlatými paprsky (v1), 5 ametystová koule ve stříbrném půlměsíci na fialovém sametu (2. kolo, v1; první pojetí „atom“ uživatel zamítl), 6 azurový krystal v mrazu (v1), 7 listový smaragd s dubovým listím (v1).
- Ruby nebyly stejně velké (uživatel v Profilu): `card_back_baziny`, `_citadela` a `_drak` měly kartu menší než plátno (okraj 20–40 px, rozměr obrysu zkreslovaly zbloudilé pixely na hraně), `_frame_3` měl useknutých horních 35 px. Všechny čtyři oříznuty podle řádků/sloupců s >50 % plných pixelů, roztaženy na 512×832 a rohy sjednoceny podle alfy `card_back_frame_2`. Teď všech 12 rubů vyplňuje plátno shodně (okraj 2–5 px).
- Nový 13. rub `card_back_frame_8` („Styl 8", dračí vejce): stříbrně černý, uprostřed dračí vejce s černostříbrnými šupinami ve stříbrném držáku, kolem černé ornamenty. Krea (varianta 4 z prvního kola), Qwen Edit světlejší pozadí a okraj v barvě vejce (varianta 2); další úpravy (okrajový ornament, jen pozadí) uživatel nevzal. Vyříznuto jako ostatní ruby (512×812 → 512×832, rohy podle `card_back_frame_2`). Přidán do `cardBackSkinDrawable` (GameCardView), `CARD_BACK_SKINS` (Profil, popisek „Styl 8" automaticky), náhodného rubu AI (`RANDOM_OPPONENT_CARD_BACK_SKIN_IDS`) a serverového `KNOWN_CARD_BACKS` (online ho soupeř uvidí až po nasazení serveru).

## [2026-11-24] fix | Zahození tažením bez letu, bez probliknutí slotu
- Karta zahozená tažením dolů se v odhazovacím slotu objeví rovnou (žádný let zpět nahoru) – GameScreen.kt, OnlineGameScreen.kt.
- GameBattlefield.kt: po dopadu letu se stará karta v slotu už neukáže na mezisnímek (pendingSwap → alpha 0), odstraněno probliknutí staré a nové karty.

## [2026-11-24] ui | Dialog konce hry: textura nadpisu, kovaná tlačítka
- dialog_title_plaque.png: líc desky s texturou obsidiánu (Qwen edit v2, původní alfa zachována; stará verze v design/ui_redesign/dialog_title_plaque_old.png) – platí pro nadpisy všech dialogů.
- GameOverDialog: Hrát znovu = button_bronze (tmavý text), Prohlédnout hru a Zpět do menu = button_iron.

## [2026-11-24] ui | 6 slotů balíčků, nový výběr balíčku
- GameViewModel.decks: 6 slotů (deck_3..deck_5 v prefs, staré 3 sloty beze změny).
- DeckBuilderScreen DeckPickerOverlay: mřížka 3×2, DeckSlotTile = obsidiánová dlaždice s bronzovým lemem, ikona převládající suroviny v medailonu, název, počet karet, pruh složení podle surovin, štítek aktivní; nadpis na desce DialogTitle, Zpět = button_iron.
- Doladění DeckSlotTile: lesk přes celou dlaždici (zmizel světlý obdélník), řádek počtů karet podle surovin, prázdný slot = tlumený název + „+“, výška 100 dp.
- DeckSlotTile: pozadí textura deck_slot_bg.webp (obsidián, Krea, ui_deckslot/slot_bg_2), prázdný slot ztmavený. Nadpis dbPickDeck → „Výběr balíčku“ / „Deck selection“.
- Roguelike: roguePresets také 6 slotů (rogue_preset_3..5), sdílí nový výběr balíčku.

## [2026-11-24] ui | Náklon tažené karty (režim Tažením)
- FlightOverlay.kt DragGhostView: náklon podle rychlosti prstu – do strany rotationZ + rotationY, nahoru/dolů rotationX; úhly dobíhají tlumenou pružinou (k 170, c 14), max 13° / 10°.
- Náklon zúžen jen na rotationY (do strany, max ~18°); rotace v rovině a rotationX odstraněny.
- Náklon bez náhodnosti: silnější vyhlazení rychlosti, mrtvá zóna 60 dp/s, kriticky tlumená pružina (bez houpání), jen vodorovný pohyb.
- Náklon: přepínač DRAG_TILT_FULL (true = původní varianta Z+Y+X se zhoupnutím, false = jen do strany); nastaveno zpět na původní.

## [2026-11-24] ui | TEST rozložení bojiště „Aréna“
- Nastavení → Bojiště (test): Klasické / Aréna (GameSettings.arenaLayout, pref arena_layout). Jen offline GameScreen mimo tutoriál; online beze změny.
- Aréna: NewBattlefield(arena = true) přes celou obrazovku – ruka soupeře nahoře v obráceném oblouku (ruby 1,6×), hrady nad pásem ARENA_HAND_ZONE, štítky hradu pod hrady, menší zahraná karta ve středu.
- ArenaLayout.kt: rohy z kouřového skla – já vlevo nahoře, soupeř vpravo nahoře (portrét + suroviny 2×2 s přírůstkem dolu), vlevo dole ArenaInfoStack (kolo, tah, balíček, menu, Log), vpravo dole ArenaEndTurnButton (bronz/železo).
- HandPanel(arena = true): překrývání podle rozpětí 430 dp, oblouk (5°/kartu, pokles k²·1,8 dp), panel zmenšený na 82 %, celé karty nad spodním okrajem.
- Návrh: design/ui_redesign/bojiste2/ (navrh.html, navrh_A2.png).
- Aréna: ARENA_HAND_ZONE 112 → 150 dp (štítek hradu se překrýval s blokem kolo/tah vlevo dole).
- Aréna: štítky životů nad hrady (ARENA_CASTLE_H 100 dp), ARENA_HAND_ZONE 140 dp, ruka 95 %.
- Aréna: přiblížení ruky – klepnutí na ruku 0,95 → 1,2 (200 ms), tažení karty nebo klepnutí jinam vrátí zpět (pointerInput Initial na kořeni, nic nekonzumuje).

## [2026-11-26] ui | Aréna 2: vějíře, velké hrady, obsidián a bronz
- Hráč: „otřesné na gameplay“ – soupeřova ruka mimo střed a divně natočená, ruka se přibližovala při každém dotyku, karty šly chytit jen za levou část, malé hrady, „vibe coded“ boxy.
- Příčina chytání za levou část: oblouk ruky byl graphicsLayer UVNITŘ gesta (cardDragToPlay) → dotyková plocha zůstala nenatočená na původním místě. LazyRow navíc bral vodorovný pohyb jako posun ruky.
- ArenaHand.kt (nové): moje ruka jako skutečný vějíř – fanSlot() dává polohu i natočení na kružnici (R 900 dp), rozestup 44–80 dp, natočení vně gesta (sahá se na to, co je vidět), zdroj letu = nenatočená poloha. Karta jde vytáhnout libovolným směrem (cardDragToPlay anyDirection). Posun karet pružinou při zahrání/líznutí.
- Přiblížení ruky jako v HS: jen krátké klepnutí na kartu (< 300 ms, bez pohybu) → 1,28×; klepnutí jinam vrátí 0,95×; začátek tažení zmenší hned. Jen v režimu Tažením.
- Tažená kopie má vždy přirozenou velikost se středem na kartě v ruce (i z přiblížené ruky) a začne natočená jako ve vějíři (DragGhost.rot0), pružina ji narovná.
- Ruka soupeře (NewBattlefield arena): obrácený vějíř přesně uprostřed nahoře (R 520 dp, ruby 46×74 celé – ArenaCardBack), navrchu karta nejvíc vlevo (zrcadlo soupeřovy ruky), horních 8 dp za okrajem. Odhalená zahraná karta 1,6× na svém místě ve vějíři.
- Hrady 1,45× (ARENA_CASTLE_SCALE), pata ve výšce ARENA_GROUND 118 dp, min. vynoření 30 % (start hry už není pahýl), stín na zemi. Životy jako bronzové medailony u paty hradu (48 dp, cíl výhry) a hradby (38 dp) – ArenaHpMedallion; štítek CastleHpBadge v Aréně není.
- ArenaLayout.kt přepsán do stylu Obsidián a bronz (ObsidianBronze.kt): portrét v kovaném prstenci se jmenovkou, pulzující záře strany na tahu; suroviny 2×2 na obsidiánu s bronzovým křížem; řádek balíček / ruka n/max / pasivní schopnosti (bronzové mince); vlevo dole kulatá tlačítka ☰ a Log; vpravo dole Konec tahu (bronz s pulzující září, na tahu soupeře obsidián „Tah soupeře“, číslo kola jako druhý řádek – ObsButton subText).
- HandPanel: odstraněn parametr arena (oblouk přešel do ArenaHand).

## [2026-11-26] ui | Aréna 3: čitelná ruka, nápovědy, zpětná vazba
- Hráč: v přiblížené ruce nešly číst popisky, medailony zakrývaly hrad/hradbu, přírůstek dolů nevýrazný, Konec tahu a Tah soupeře neseděly na sebe, záře tlačítka „glitchovala“.
- ArenaHand přepsán (jako HS): plocha ruky ARENA_HAND_BOX 250 dp (bez gest, dotyky mimo karty projdou), pás pro zóny tažení ARENA_HAND_BAND 150 dp. Klepnutí na kartu = přiblížení (karty 1,30×, téměř rovná řada přes celou šířku, mezera 4 dp) a ZAMĚŘENÍ klepnuté karty (1,62×, rovně, vyjede, sousedé uhnou) – celý text jde přečíst. Dotyk jiné karty v přiblížené ruce přepne zaměření; klepnutí jinam vrátí; tažení vrátí hned. Za přiblíženou rukou ztmavení. Stisknutá karta v klidu se nadzvedne (16 dp, 1,06×). Animace pozic/natočení/velikosti pružinou.
- Medailony životů celé POD patou stavby (offset size + 3 dp), ikona dole na prstenci; ARENA_GROUND 128 dp. Číslo při změně poskočí.
- Spodek vynořující se stavby se rozplývá do země (softGroundEdge – maska DstIn), místo ostrého řezu.
- Přírůstek dolu: zelená MineIncome, ExtraBold 11 sp (zablokovaný rudě, nulový tlumeně). Zásoba suroviny při změně poskočí a vypustí letící +N / −N (ValueWithDelta).
- Konec tahu: pevný rozměr 196 × 78 dp v obou stavech (dřív se rámeček záře objevoval jen na mém tahu → tlačítko poskočilo), záře ze soustředných obrysů (dřív radiální přechod oříznutý do pilulky = zubatý okraj). Bez hratelné karty pulzuje výrazněji (hint).
- ArenaDragHints: při tažení rámeček nad slotem (zlatý = zahraje se, rudý = málo surovin, přerušovaný mimo zónu), dole rudý pruh zahození (šedý po zahození v kole), destička nad taženou kartou „Pusť – zahrát / Nedostatek surovin / Pusť – zahodit / Zahodit lze jednou za kolo“. Nové řetězce arenaDropPlay, arenaNoResources, arenaDropDiscard, arenaDragDiscard, arenaDiscardUsed (cs/en/LanguagePack/AppStrings).
- ArenaTurnBanner: „Váš tah“ přes střed na začátku mého tahu (pod rukou). Pozor: předčasný `return` v composable po čtení Animatable způsobil, že se nápis nevykreslil – v ArenaLayout.kt bez early return.
- Zaměřená / tažená karta zvýrazní v mém panelu surovinu, kterou stojí (zlatě = stačí, rudě = nestačí).
- Prázdný slot uprostřed: přerušovaný bronzový obrys s kosočtvercem. ObsButton: stisk = zmáčknutí 0,95× (platí i pro Tvorbu balíčku), volitelný subText.
- Ověřeno na emulátoru v rozlišení S23 (2340×1080, 420 dpi): přiblížení 4 i 7 karet, tažení a zóny, hraní klepnutím, celá hra do konce, Prohlédnout hru.
- Aréna: stavba, které klesly životy, se krátce otřese (hitShake, keyframes 360 ms).

## [2026-11-27] fix | Banner „Váš tah“ (bojiště Aréna) se ukazoval i po líznutí karty z [Combo] a u rozhodovacích karet – během lízání se activePlayer dočasně přepne na AI a zpět, LaunchedEffect to bral jako nový tah. GameScreen teď banner ukáže jen jednou za kolo (pamatuje si currentTurn, pro které už se zobrazil; currentTurn roste s každým návratem tahu k hráči ve finishTurn). Sestaveno; na telefonu neviděno.
## [2026-11-27] ui | Mulligan: plynulý příchod a odchod (uživatel: overlay naskočil naráz). MulliganOverlay (GameOverlay.kt, offline i online): ztmavení a panel se rozplynou dovnitř za 650 ms (FastOutSlowIn, panel se přitom přiblíží z 0,92 na 1); při předání do ruky (HANDOFF, 460 ms) mizí rám a ztmavení až v druhé půlce, aby karty byly vidět letět do ruky. Měřítko panelu se při odchodu nemění (dolet karet počítá s MULL_PANEL_SCALE). Sestaveno; na telefonu neviděno.
## [2026-11-27] fix | Bojiště Aréna – přiblížená ruka (uživatel): (1) klepnutí na kartu v přiblížené ruce ji občas zavřelo. Příčina: zaměřená karta se po dotyku posune a zvětší pod prstem, karta pak v svých souřadnicích vidí „pohyb“ a klepnutí nevezme, zatímco bojiště (GameScreen) ho vzalo jako klepnutí mimo ruku a oddálilo. Nově karta při dotyku nastaví cardTouched a bojiště při puštění na kartu nikdy neoddaluje. (2) První klepnutí na ruku ji jen přiblíží bez vybrané karty; kartu (zvětšení) vybírá až další klepnutí / dotyk. Sestaveno; na telefonu neviděno.
## [2026-11-27] ui | Bojiště Aréna (uživatel): (1) řádek pod surovinami je zrcadlový – od portrétu ven ruka · balíček · pasivky (já vlevo), u soupeře pasivky · balíček · ruka (dřív u mě balíček · ruka · pasivky). (2) Box surovin větší: buňka 72×27 → 80×30 dp, ikona 20 dp, číslo 19 sp, přírůstek 12 sp; řádek pod ním stejně široký. Roh je teď ~266 dp široký, na vějíř soupeře zbývá ~360 dp uprostřed (plná ruka 10 karet ~260 dp). (3) Zahraná karta soupeře (líc ve vějíři) má stejný náklon jako rub na tom místě (rotationZ = ar). Sestaveno; na telefonu neviděno.
- [2026-11-27] Bojiště Aréna: čísla surovin se při změně posouvala do strany – letící rozdíl (+N/−N) byl ve stejném Boxu a na chvíli ho rozšířil, navíc proporcionální číslice měnily šířku (9 → 10). ValueWithDelta: pevná šířka 26 dp zarovnaná vlevo, číslice stejné šířky (tnum), poskočení kolem levého okraje, letící rozdíl ve vrstvě nulové velikosti. Sestaveno; na telefonu neviděno.

## [2026-11-27] perf | Bojiště Aréna působilo méně plynule než klasické (uživatel). Bez zařízení neprofilováno; opraveno podle kódu:
- Tažení karty: GameScreen a ArenaHand četly `flight.dragGhost` přímo v kompozici – mění se každý snímek tažení (nová poloha), takže se při každém pohybu prstu překomponovala celá obrazovka Arény i ruka. Nově `derivedStateOf` (jen táhne/netáhne a tažená karta).
- Oživení pozadí (BackgroundAmbience, Canvas překreslovaný každý snímek) bez vlastní vrstvy – s ním se každý snímek znovu nahrávalo celé bojiště pod ním, v Aréně přes celou obrazovku. Nově `graphicsLayer()` (platí i pro klasické bojiště).
- Portréty: pulz záře běžel u obou stran pořád; nově jen u strany na tahu a plátno má vlastní vrstvu. Tlačítko Konec tahu: pulz jen na mém tahu, vlastní vrstva.
- Další kandidát, pokud to nestačí: softGroundEdge u velkých hradů a hradeb (4× CompositingStrategy.Offscreen ve zvětšení 1,45×).
- [2026-11-27] Aréna – nápověda při tažení: rudá záře zahození byla pruh 84 dp přes celou šířku obrazovky (uživatel: moc). Nově nízká eliptická záře jen pod kartami (66 % šířky, 34 dp, do stran a nahoru se ztrácí); v zóně zahození pulzuje jako dřív. Sestaveno; na telefonu neviděno.
- [2026-11-27] Text „VÁŠ TAH“ → „TVŮJ TAH“ (cs.json + výchozí v LanguagePack; tyká se jako jinde ve hře). Platí pro banner v Aréně i horní lištu klasického bojiště; anglicky beze změny (YOUR TURN).
## [2026-11-27] ui | Online: klepnutí na vlastní nebo soupeřův avatar (i jméno) v horní liště otevře malé okno se statistikami hráče, ve stejném stylu jako okno spálených a ukradených karet. Ukazuje avatar, jméno, úroveň, mód (Rychlý zápas / Super random), hodnocení, počet her, výhry, prohry, remízy (jen když nějaké jsou), % výher a pasivní schopnosti. Data jsou z MATCH_FOUND (myStats/opponentStats, myRating/opponentRating, opponentActiveAbilities), server se nemění. Nové komponenty: OnlinePlayerStatsOverlay a StatRow (GameOverlay.kt). NewTopBar má volitelné onPlayerAvatarClick a onOpponentAvatarClick; offline se nepředávají, takže tam avatary klikat nejdou. Nové texty: playerStatsTitle, statRating, statDraws, statAbilities. Sestaveno; na telefonu neviděno.
- [2026-11-27] Návrhy podkladu pod ruku v Aréně (uživatel: karty vypadají, že levitují). Náhled v `design/podklad_ruky/`: A dnes, B jen stín (kód), C kamenný stupeň, D kožená podložka, E runový kruh, F okraj stolu. C–F jsou z ComfyUI (krea + darkmage, pozadí odstraněné přes BiRefNet), zdroje v `Pictures/ComfyUI-Claude/ui/podklad_ruky/`. Zatím jen návrh, nic není ve hře.
- [2026-11-27] Aréna – podklad pod ruku (uživatel vybral F, k soupeři stín B). Dole přes celou šířku okraj válečného stolu `drawable/arena_table_edge.png` (1800×161, FillWidth → ~72 dp na 800 dp, pod rukou i pod tlačítky; ComfyUI krea + darkmage „teplé dubové dřevo, železné pásy“, varianta stul_teply_v2, pozadí BiRefNet, ořez a ztmavení na 82 %). Karty v mé ruce mají stín (graphicsLayer shadowElevation 10 dp, jen když je karta vidět). Pod rukou soupeře je měkká tmavá elipsa 380×150 dp (Canvas s vlastní vrstvou). Náhled `design/podklad_ruky/podklad_ve_hre.png`. Sestaveno; na telefonu neviděno.
- [2026-11-27] Aréna – podklad pod ruku: místo dřevěného okraje stolu kamenná zeď (uživatel: ve variantě F viděl zeď z kamene; ta F byla tmavé dřevo, které v malém vypadalo jako kámen). Nový `drawable/arena_stone_edge.png` (1800×168, ~75 dp na 800 dp): ComfyUI krea + darkmage „nízký parapet z tmavého šedozeleného kamene, římsa s ornamentem, železné pásy s nýty“, varianta zed_kamen_v3, pozadí BiRefNet, ořez bez čel a svíček (zeď jde od kraje ke kraji), horních 62 %, tón jako F (sepia 0,4), spodek do tmy. `arena_table_edge.png` odstraněn ze hry (kopie v `design/podklad_ruky/arena_table_edge_drevo.png`). Sestaveno; na telefonu neviděno.
- [2026-11-27] Nastavení → „Ikony stavu karty“: Vlevo / Vpravo (uživatel: v ruce ikony vpravo překrývá další karta). Týká se sloupce ikon v CardView – kladívko (vytvořená karta), combo ⚡, podmínka ✓/✗ a lebka (efekt zahození). Vlevo jsou pod kruhem ceny (top 23 dp, start 4 dp), vpravo jako dřív. GameSettings.cardBadgesLeft (pref `card_badges_left`, výchozí vpravo), CardBadgesToggle v SettingsScreen, texty cardBadgesLabel/Right/Left/Hint (cs, en). Platí pro klasické bojiště i Arénu; mini karty (log) beze změny. Sestaveno; na telefonu neviděno.
- [2026-11-27] Návrhy podkladu za rohové panely Arény (portrét, suroviny, řádek pod nimi) – uživatel: „prvek i za avatar a zdroje“. Náhled `design/podklad_rohu/`: A dnes, B stín (kód), C kamenná deska za celým rohem, D prapor za avatarem (můj modrý, soupeřův rudý) + stín, E prapor + kamenná deska za surovinami. Z ComfyUI (krea + darkmage, BiRefNet): deska_v2, prapor_modry_v1, prapor_rudy_v1 v `Pictures/ComfyUI-Claude/ui/podklad_rohu/`. Zatím jen návrh.
- [2026-11-27] Aréna – rohy (uživatel vybral variantu E + prapory volitelné v Profilu). Za portrétem visí prapor od horního okraje (66×132 dp, `ArenaBanner`, kreslí se mimo rozměry rohu, soupeřův zrcadlený, stín = tmavá posunutá kopie). Za surovinami a řádkem pod nimi kamenná deska `arena_res_plaque.png` (přes okraje 12/10/9 dp, `Modifier.arenaPlaque()`, pod ní měkký stín). 9 praporů `arena_banner_<id>.png` (256×512, ComfyUI krea + darkmage, BiRefNet, stejný tvar – tyč nahoře, vlaštovčí konec se střapci): blue (Tyrkysový, výchozí), red (Rudý), green (Dub), purple (Půlměsíc), black (Lebka), gold (Drak), white (Věž – vyšel šedozelený), orange (Plamen), wolf (Vlk). PlayerProfile.bannerSkin, Profil → Vzhled → záložka PRAPOR (BANNER_SKINS, bannerSkinDrawable v ArenaLayout.kt). Soupeř: v kampani rudý, jinak náhodný, vždy jiný než hráčův (opponentBannerSkin, jednou za hru). Aréna je zatím jen offline – na server se prapor neposílá. Pozor: znak uprostřed praporu ve hře zakrývá portrét, vidět jsou barva, lem a konec. Náhledy `design/podklad_rohu/prapory_*.png`. Sestaveno; na telefonu neviděno.
- [2026-11-27] Prapory lokací kampaně (uživatel). 5 nových `arena_banner_<id>.png` (ComfyUI krea + darkmage, BiRefNet, laděné k rubu karet lokace): goblins (záplatovaná rezavá kůže, zelená goblinská lebka, klacek s kostmi a pery, v2), swamp (zatuchlá zelená látka, orobinec a leknín, světlušky, kořen, mech, v2), dwarves (břidlicově modrá, zlatý pletenec, kladivo s modrým krystalem, zlaté třásně, v2), citadel (černofialový samet, trnitý lem, fialový krystal, ostnatá tyč, v1), dragon (karmínová s dračími šupinami, zlatá křídla kolem rudého drahokamu s plamenem, v1). CampaignOpponent.aiBannerSkin (výchozí banner_red), každá lokace má svůj prapor v .map { copy(…) } spolu s rubem. Mimo kampaň soupeř losuje jen ze základních 9 (randomOpponentBannerSkin, jiný než hráčův). Prapory lokací jsou i v Profilu → Prapor (zatím odemčené všem, stejně jako ruby lokací). Texty bannerGoblins/Swamp/Dwarves/Citadel/Dragon. Náhled `design/podklad_rohu/prapory_kampan.png`. Sestaveno; na telefonu neviděno.
- [2026-11-27] Aréna – rohy: panel surovin průhlednější (obsidián 0,92 → 0,45, bronzový lem slabší, bez bronzových rohů), aby podkladem byla kamenná deska. Stín pod rukou soupeře silnější (430×175 dp, střed 0,92 / 0,62 v půlce). Návrhy (zatím nic ve hře): poloha praporu „pod avatarem“ (znak vidět pod jmenovkou) – `design/podklad_rohu/prapor_poloha.png`; přegenerované prapory se sytější barvou bez stylu darkmage (ten táhne do tyrkysové; styl vepsaný do promptu bez palety): Věž slonovinově bílá, Lebka čistě černá, Vlk světle šedý s černým vlkem, Tyrkysový → královsky modrý – `design/podklad_rohu/prapory_navrhy.png`, zdroje `Pictures/ComfyUI-Claude/ui/prapory/navrh_*`. Sestaveno; na telefonu neviděno.
- [2026-11-27] Aréna – rohy (uživatel): prapor visí pod portrétem (B): 62×124 dp, horní okraj 50 dp pod vrchem rohu, tyč schovaná za prstencem a jmenovkou, znak je vidět. Panel surovin bez vlastního rámu (obsidián + bronzový lem pryč), podkladem je jen kamenná deska, zůstal bronzový kříž mezi buňkami. Prapory Věž, Lebka, Vlk a Modrý (dřív Tyrkysový) nahrazené návrhy se sytější barvou (bílá, čistě černá, světle šedá, královsky modrá). Náhled `design/podklad_rohu/rohy_ve_hre_*.png`. Pozor: konec praporu je zhruba ve výšce věží hradů – ověřit na telefonu. Sestaveno; na telefonu neviděno.
- [2026-11-27] Vydání 0.7.7 (versionCode 26): online statistiky hráče, prapory (Aréna, Profil, kampaň), volba strany ikon stavu karty, kamenná zeď a deska v Aréně. CHANGELOG doplněn.
- [2026-11-27] Debug build má vlastní název ikony „Darkmage TEST“ (`app/src/debug/res/values/strings.xml`) – instaluje se vedle vydané hry (com.example.termiti.debug, vlastní data). Release APK 0.7.7 sestaveno (`app/build/outputs/apk/release/darkmage-0.7.7-release.apk`, 246 MB, podpis CN=Scratch z release.jks) – aktualizace vydané hry, progress zůstane. Kvůli plnému disku C: odinstalován emulátor (system image android-37, AVD Pixel_5, balík emulator; ≈ 5,9 GB).
- [2026-11-27] Aréna – rohy a zeď (uživatel podle screenu z telefonu): (1) kamenná zeď pod rukou zasahovala do ikony na spodku medailonů hradu a hradby → `arena_stone_edge` posunutá o 14 dp níž (offset, spodek zdi tmavne do ztracena). (2) Místo jedné desky za surovinami i řádkem pod nimi jsou dvě textury: `arena_res_tablet.png` (640×238, jen za surovinami 2×2, rám s keltským uzlem a zkosenými rohy; ComfyUI krea + darkmage, BiRefNet, res_deska_v1) a pod ní menší lišta `arena_stat_plate.png` (560×152; stat_deska_v4) s ruka · balíček · pasivky. Železné pásky na horní hraně lišty (14,7 % výšky obrázku, STAT_PLATE_STRAPS) sahají přes spodek desky, takže lišta vypadá přišroubovaná. Modifikátory `arenaTablet()` a `arenaStatPlate()` (ArenaLayout.kt), mezera STAT_PLATE_GAP 19 dp, lišta šířky min. 152 dp na střed pod deskou. Stará `arena_res_plaque.png` vyřazena (kopie `design/podklad_rohu/arena_res_plaque_stara.png`). Zdroje v `Pictures/Generated/ui/arena_roh/`. Ověřeno na telefonu.
- [2026-11-27] Aréna – nová tlačítka Menu, Log a Konec tahu (uživatel: „hezčí buttony“). Textury z ComfyUI (krea + darkmage, BiRefNet) ve stylu kamenné desky surovin: `arena_btn_round.png` (256×256, kamenný kotouč v bronzovém prstenci s nýty; btn_kulate_v2) pro Menu (kreslené tři bronzové čárky) a Log (nápis LOG Cinzel), obě 50 dp. `arena_btn_end.png` (640×194, protáhlý šestiúhelník s kamenným polem v bronzovém rámu; btn_konec_v4) pro Konec tahu 172×52 dp. Na mém tahu střed zevnitř jantarově žhne (radiální přechod, BlendMode.Screen, pulz; bez hratelné karty silněji) + měkká eliptická záře za deskou, nápis světle zlatý; na tahu soupeře deska ztmavená (ColorFilter.tint … BlendMode.Modulate – Multiply barvil průhledné okraje na šedý obdélník) a nápis tlumený. Společná komponenta `ArenaTexturedButton` (ArenaLayout.kt): stín, zmáčknutí 0,94× a ztmavení při stisku. Varianta „aktivní“ přes img2img měnila tvar desky → záře se dělá kódem, tlačítko v obou stavech stejné. Zdroje v `Pictures/Generated/ui/arena_roh/`. Ověřeno na telefonu (můj tah i tah soupeře).
- [2026-11-27] Aréna – deska surovin a lišta pod ní přebarvené do tónu kamenné zdi dole (uživatel). `arena_res_tablet.png` a `arena_stat_plate.png`: jas zachovaný (kontrast ×1,35, jas ×1,05), barva = teplá šedá podle průměru `arena_stone_edge` (tint 1,03 / 1,01 / 0,88); teplé (bronzové) pixely – pásky, nýty – zůstaly. Původní tyrkysové verze `Pictures/Generated/ui/arena_roh/*_teal.png`. Ověřeno na telefonu.
- [2026-11-27] Aréna – desky surovin a lišty (u mě i u soupeře) o 16 dp blíž ke středu / ruce soupeře (uživatel: „jen o trošku“); portrét s praporem zůstává u kraje (10 dp). Mezera portrét → deska 4 → 20 dp (ArenaPlayerCorner / ArenaOpponentCorner). Ověřeno na telefonu.
## [2026-11-27] perf | Aréna se s délkou hry zasekávala (uživatel: „nepřijde mi ta hra plynulá“)
- Měřeno na S23 (`dumpsys gfxinfo`, 4 s klidu ve hře, 120 Hz): klasické bojiště 0,4 % zaseknutých snímků; Aréna na začátku hry taky v pořádku, ale s každým tahem hůř – v 8. tahu 40 % zaseknutých snímků, medián 30 ms. GPU stále 6–8 ms, rostl RenderThread (IssueDrawCommands ~10 ms).
- Příčina: stín karet v ruce přes `graphicsLayer.shadowElevation` – u každé natočené karty se stín počítá každý snímek (a snímky běží pořád kvůli pulzům a oživení pozadí); s plnou rukou 8 karet to nestíhalo. Bez stínů (A/B přes dočasné přepínače): 40 % → 0–3 % v jednom běhu, 7–9 % v druhém; každý běh je jiná náhodná hra.
- Oprava: předkreslený rozmazaný stín `drawable/arena_card_shadow.png` (karta 100×140 dp + 16 dp okraj, ve 3×, Gaussian blur, alfa 0,78), kreslí se `drawBehind` uvnitř vrstvy karty (natočí se s ní), posunutý o 5 dp dolů. Vzhled stejný.
- Po opravě: tahy 1–6 v Aréně 0,4–1,8 % zaseknutých snímků (stejně jako začátek hry). Samostatně byl ještě zkoušen jen softGroundEdge, a to jen na začátku hry (bez rozdílu). Stín pod rukou soupeře byl vypnutý jen spolu se stíny karet; desky, prapory, zeď a ztmavení okrajů se NEMĚŘILY.
- Pozor: měří se debug build (debuggable, bez R8) – release bude ještě o něco rychlejší.
- [2026-11-27] perf | Karta v ruce (CardView, GameCardView.kt): pulz zeleného rámečku (zahratelná se splněnou podmínkou) a fialového (Shapeshifter / Zrcadlo / Klon) se četl v kompozici (`animateFloat(...).value`) → celá karta včetně artu a textů se překomponovala každý snímek, u každé takové karty. Ke konci hry je takových karet víc (uživatel: „při konci hry to relativně lagovalo“). Nově se předává `State` a hodnota se čte jako lambda až při kreslení (`drawWithContent` / `drawBehind`): rámeček a zelený překryv se jen překreslí. Platí pro klasické bojiště i Arénu. Sestaveno; na telefonu zatím neměřeno (nabíjí se).
- [2026-11-27] perf | Nový build type `perf` (app/build.gradle.kts): kopie debug (balíček `com.example.termiti.debug`, ladicí klíč → instaluje se přes debug a data zůstanou), ale `isDebuggable = false`. Instalace `./gradlew installPerf`. Důvod: uživatel cítil lag, ale měřil se debug build. Měření celých tahů na S23 (tažení 5 karet + tah soupeře, Aréna; pokaždé jiná náhodná hra, jeden běh na variantu): **debug** 7–23 % zaseknutých snímků, 99. percentil 57–93 ms; **perf** 0,5–4 %, 99. percentil 25–36 ms; konec hry (výhra/prohra a okno) v obou plynulé. Většina citelného lagu je tedy režijní náklad ladicího buildu (Compose v debuggable aplikaci). Plynulost posuzovat a ladit na `perf`. Pozor: v `perf` nefunguje `adb run-as` (nastavení přes prefs se pak musí zapsat v debug buildu). Release má `isMinifyEnabled = false` – zapnutí R8 by pomohlo ještě víc, zatím nezkoušeno (riziko reflexe/serializace).
- [2026-11-27] build | R8 zapnuté: `release` i `perf` mají `isMinifyEnabled = true` (zdroje se nezmenšují – obrázky se hledají přes getIdentifier podle jména). Nová pravidla v `app/proguard-rules.pro`: zachovat všechny výčty `com.example.termiti.**` (názvy se ukládají a čtou jako text – ResourceType.valueOf z karet, uložené hry, server), serializéry kotlinx.serialization, čísla řádků do výpisů pádů. Ověřeno na S23 (perf + R8): menu, profil a uložená data, tvorba balíčku s kartami, online lobby (připojení a hodnocení ze serveru), celá hra Aréna do konce. Plynulost celých tahů (jeden běh, jiná hra – rozdíl proti perf bez R8 je v rozptylu měření, přínos R8 není prokázaný): 0,9–2 % zaseknutých snímků, 99. percentil ~30 ms (perf bez R8 0,5–4 % / 25–36 ms, debug 7–23 % / 57–93 ms). `assembleRelease` vytvoří `darkmage-0.7.7-release.apk` NEPODEPSANÝ – local.properties nemá KEYSTORE_PATH; podepsat přes Android Studio (Generate Signed APK) nebo doplnit klíč. R8 se použije v obou případech.
- [2026-11-29] zvuky | Bez vrzání dveří (uživatel): Posila hradu `"005"` = dopad kamene + kámen na kámen + ťuknutí kladivem (`g178:0 g041:2+0.25 g043:0+0.6~-3`, 1,05 s, −12,8 LUFS); Špión `"071"` = cvaknutí starého zámku + šustnutí látkového vaku (`g228:1 g292:0+0.3`, 0,94 s, −12,6 LUFS). `map.tsv` (záloha `map.tsv.bak_20261129`), `render.py … posila_hradu,spion`, TARGET_LUFS −12,5. Tabulka v `systems/card-sounds.md` aktualizovaná. Dveře mají dál i Beranidlo, Velká oprava, Pevnost, Poslední výpad, Stavitel, Zásobník, Barikády a Pevnostní hrad.
- [2026-11-29] návrh | Aréna – přehlednost surovin (méně zdatný hráč: „nepřehledný počet zdrojů“). Náhledy z reálného screenu, ikon (`magie_icon`, `utok_icon`, `kamen_icon2`, `chaos_icon`, `mine_icon`), desek a Cinzelu, skript `scratchpad/mock_res.py`: `design/ui_redesign/arena_suroviny/` – A řádky s názvem suroviny, zásobou a krumpáčem +N (sloupce ZÁSOBA / DŮL), B čtyři velké žetony v barvě suroviny s „+1/kolo“ pod nimi, C dva řádky ZÁSOBA a DOLY (krumpáč) + vysvětlivka po klepnutí na panel. Lišta pod deskou v návrzích s popisky „Ruka 5/8 · Balíček 25“. Zatím jen návrh.
- [2026-11-29] návrh | Aréna – balíček jako v Hearthstone (hromádka rubů s počtem, líznutá karta letí z ní do ruky): `design/ui_redesign/arena_balicek/` – A můj balíček vlevo dole vedle Logu (soupeřův vlevo od jeho ruky), B na zdi mezi rukou a Koncem tahu (soupeřův vpravo od jeho ruky). Skript `scratchpad/mock_deck.py`. Zatím jen návrh.
- [2026-11-29] návrh | Aréna suroviny, 2. kolo (uživatel: „zkus jiné návrhy“; A–C nevybral). `design/ui_redesign/arena_suroviny/`: D drahokamy vyřezané z kruhu ceny na rámech karet (`card_frame_*`) s číslem, názvem a krumpáčem +N – suroviny vypadají stejně jako cena na kartě; E „TEĎ → PŘÍŠTÍ KOLO“ (zásoba, zelená šipka, hodnota po přírůstku dolů); F sloupce jako mana (výška = zásoba, světlý dílek = přírůstek). Skript `scratchpad/mock_res2.py`.
- [2026-11-29] návrh | Aréna balíček musí mít i soupeř, souměrně (uživatel). `design/ui_redesign/arena_balicek/`: S1 oba balíčky nahoře po stranách soupeřovy ruky vedle desek surovin; S2 u okrajů obrazovky pod prapory, každý u svého hradu. Skript `scratchpad/mock_deck2.py`. Původní A/B (jen můj balíček) překonané.
- [2026-11-29] ui | Aréna – suroviny podle návrhu uživatele (`design/ui_redesign/arena_suroviny/navrh_uzivatel.png`): čtyři sloupce na desce (ikona, zásoba, přírůstek dolu +N bez trojúhelníku, název v barvě suroviny). Textura `arena_res_tablet.png` (960×348) je vyříznutá z jeho obrázku, obsah buněk odstraněný (skript `panel_tex.py`), předěly a rohy v textuře. Původní 2×2 deska: `Pictures/Generated/ui/arena_roh/arena_res_tablet_2x2_kamen.png`. Sloupec 51×70 dp, okraje rámu 9,5/7/8 dp, mezera portrét → deska 14 dp, lišta o 15 dp níž. Čísla a názvy mají světlejší barvy (arenaResNumber / arenaResLabel). ValueWithDelta má `centered`. Na telefonu ověřen vzhled v 1. kole; zvýraznění ceny, letící ±N a dvouciferné hodnoty neověřeny.
- [2026-11-29] návrh | Aréna balíček, 3. kolo (uživatel: i za cenu posunutí prvků, kandidát lišta pod zdroji). `design/ui_redesign/arena_balicek/` (skript `deck3.py`, screen z telefonu + čisté pozadí): 1 stojící hromádka pod zdroji, lišta zkrácená vedle ní; 2 vyšší lišta jako výklenek s ležícím balíčkem; 3 na zdi u ruky, souměrně; 4 ležící balíček u hradu jako na obrázku uživatele, hrad i jeho medailon o 42 dp ke středu. Počet karet je ve všech na hromádce, na liště zůstává ruka a pasivky. Dřívější náhledy měly prohozené ruby. Zatím jen návrh.
- [2026-11-29] ui | Aréna – balíček pod surovinami (uživatel): lišta zmenšená jen na ruku a pasivky (výška 15 dp, mince 15 dp) a posunutá na vnitřní stranu desky; na straně portrétu malý balíček `ArenaDeck` 28×45 dp (hromádka rubů, tloušťka podle počtu, číslo v bronzovém kroužku, poskok při změně, prázdný = přerušovaný obrys), u soupeře zrcadlově (`ArenaUnderPanel`). Líznuté karty (moje i rub soupeře) přilétají z balíčku místo zprava a cestou rostou (`ArenaDecks` drží polohy). Platí i pro karty získané jinak než líznutím. Sestaveno (perf); na telefonu neviděno.
- [2026-11-29] ui | Balíček pod surovinami ověřen na telefonu (vzhled, let uživatel potvrdil „funguje to“).
- [2026-11-29] perf | Uživatel: „začalo to lagovat dost“. Pasivně změřeno během jeho hry (S23, perf): 20 → 32 → 43 % zaseknutých snímků ve třech 8s úsecích, tepelné omezení 2, povrch 42,3 °C, baterie 42,6 °C; IssueDrawCommands 8,5–10,3 ms při rozpočtu 8,3 ms (120 Hz), GPU 7–8 ms. Souběžně běžely snímky obrazovky při ověřování (mohly přispět dřív). Jestli přidal i balíček a nová deska, NENÍ změřeno. Nově `BattleRefreshRate()` – Aréna běží na 60 Hz (preferredDisplayModeId, stejné rozlišení, po odchodu se vrátí). Sestaveno (perf), účinek zatím neměřen.
- [2026-11-29] perf | Aréna na 60 Hz změřena pasivně při hře uživatele (S23, perf, 30 úseků po ~9 s; telefon pořád s tepelným omezením 2): úseky na 60 Hz většinou 0–0,9 % zaseknutých snímků (nejvýš 3,1 % při přechodu mezi hrami), ~550 snímků na úsek = stálých 60/s, p90 18–29 ms, p99 22–57 ms (první úsek 81). Předtím 120 Hz ve stejném tepelném stavu 20–43 %. Srovnání není úplně stejné: jiná hra a na 60 Hz je limit zaseknutí dvojnásobný. Baterie při hře klesla z 42,8 na 41,4 °C. Přepnutí na 120 Hz mimo bojiště funguje (úsek 21).
- [2026-11-29] perf | Aréna zpět na 120 Hz (uživateli 60 Hz nevyhovovalo; `BattleRefreshRate` odstraněn) a nalezena skutečná příčina. Dočasné vypínače přepínané za běhu (`setprop debug.termiti`, odstraněno) v JEDNÉ rozehrané hře na S23, plný stav měřen mezi jednotlivými kroky, tepelné omezení 2. S 5 kartami: IssueDrawCommands plný stav 5,2–6,1 ms, bez ruky 3,5; všechno ostatní (oživení pozadí, pulzy, rohy, desky, balíček, stíny textu, portréty, hrady, medailony, vějíř soupeře, zeď, tlačítka, stíny karet, prapory) v rozptylu. S 8 kartami, střídavě: plný stav 8,2–8,5 ms, celkem 28–29,5 ms, 7–12 % zaseknutých; karta jako offscreen vrstva 5,6–5,9 ms, 14 ms, 0–0,2 %; bez ruky 4,9 ms. Oprava v ArenaHand: CardView v klidu v `CompositingStrategy.Offscreen` vrstvě 120×160 dp (přesah na záři), v přiblížené ruce Auto (ostrý text). Pravděpodobný důvod: zaoblený ořez v natočené vrstvě (neprofilováno). Balíček ani nová deska lag měřitelně nepřidaly.
- [2026-11-29] ui | Aréna – prapory se lehce vlní ve větru (uživatel). `ArenaBanner.kt` (přesunuto z ArenaLayout): obrázek na síti 5×16 (`drawBitmapMesh`), horních 16 % (tyč) stojí, výchylka k cípu 3,2 dp, zvlnění na výšku 1 dp, záhyby stíněné barvou vrcholů, pomalé poryvy; soupeřův prapor zrcadlený, jiná fáze, stejný směr větru. Goblini (dřevěná žerď v obrázku) jen 35 %. Na slabém zařízení (isLowEndDevice) nehybný. Vlastní vrstva, čas se čte jen při kreslení; bitmapa se jednou zmenší na cílovou velikost. Ověřeno na telefonu (dva prapory). Plynulost s prapory při hře uživatele: 0,8–1,0 % zaseknutých, 120 snímků/s, celkem 12–14 ms; A/B s nehybnými prapory neměřeno.
- [2026-11-29] Vydání 0.7.8 (versionCode 27): Aréna – suroviny ve sloupcích, balíček, vlající prapory, nová tlačítka, plynulost; R8; zvuky Špión a Posila hradu. CHANGELOG doplněn. PROTOCOL_VERSION beze změny.
- [2026-11-29] ui | 8 nových praporů (Lev, Had, Slunce, Havran, Jelen, Kraken, Růže, Oko; `arena_banner_<id>.png` 256×512, v BANNER_BASE, texty cs/en). Generováno `tools/skin_batch.py` (Krea + BiRefNet, dávka `skiny1.json`), zdroje `Pictures/Generated/ui/skiny/`.
- [2026-11-29] ui | 10 avatarů `player_icon_21`–`30` (vlk, drak, královna, morový doktor, čarodějnice, trpaslík, havran, strážce lesa, upír, rytíř). První kolo (fotorealistické portréty) uživatel odmítl: „absolutně nemají podobný art styl“. Druhé kolo původním postupem: `tools/art_batch.py`, styl `darkmage`, „Game avatar portrait, painterly brush strokes… Palette: <1 svítící barva>, black“ (dávka `avatary2.json`). Avatary vždy takhle.
- [2026-11-29] ui | 5 hradů se zdmi: Obsidián, Kosti, Trpasličí, Severský, Krystal (`castle_player_14`–`18`, `wall_player7`–`11`, texty skinObsidian…; server KNOWN_CASTLE_SKINS / KNOWN_WALL_SKINS doplněn, NUTNÉ NASADIT SERVER). První verze (Krea) uživatel: „nejsou v současném stylu“ – moc syté a svítící. Přemalováno přes `comfy_edit` (Qwen, bez referenčního obrázku – ten přebral tvar): „keep exact shape… realistic hand-painted dark fantasy, rough weathered blocks of muted grey-green stone, desaturated, matte, small warm candle-lit windows, no cartoon look“; severská zeď vznikla přestavbou `wall_player6`. Skripty `scratchpad/final_skins.py`. Soupeř mimo kampaň je nelosuje (hrad a zeď se losují zvlášť a nesedly by k sobě). Porovnání `design/skiny/porovnani_styl.png`.
- [2026-11-29] ui | Aréna – lišta s rukou a pasivkami a balíček prohozené (uživatel): lišta na straně portrétu, balíček na vnitřní straně; u soupeře zrcadlově.
- [2026-11-29] ui | Avatary 21–30: varianty vybral uživatel z `design/art_review/avatary2.png`: vlk 3, drak 3, královna 1, morový doktor 3, čarodějnice 3, trpaslík 2, havran 2, strážce lesa 2, upír 1, rytíř 3.
- [2026-11-29] fix | Otočení nových hradů a hradeb (uživatel): zrcadleny `castle_player_14`, `17`, `18` a `wall_player7`, `8`. Pravidlo: hráčův hrad má bránu vpravo, hradba bližší konec vlevo (soupeř se zrcadlí v kódu).
- [2026-11-29] Vydání 0.7.9 (versionCode 28): hrady, hradby, prapory, avatary, prohození lišty a balíčku v Aréně. CHANGELOG doplněn, PROTOCOL_VERSION beze změny. Pro online nasadit server (KNOWN_CASTLE_SKINS / KNOWN_WALL_SKINS).
- [2026-11-29] fix | Neviditelná karta v ruce po Vzpomínce (uživatel, Aréna): zahrání tažením si kartu připíchne (`pinnedSources`), odepnutí po 1,5 s běželo ve scope karty, takže s jejím odchodem z ruky zaniklo a karta se stejným id se vrátila skrytá. `trackFlightSource` teď při příchodu karty do ruky připnutí zruší (FlightOverlay.kt; platí i pro klasickou ruku, online a zamíchaný odhazovací balíček).
- [2026-11-29] fix | Prapory: znak 9 praporů (eye, raven, lion, stag, serpent, kraken, rose, sun, wolf) posunut níž, schovával se pod portrét se jmenovkou (`tools/banner_emblem_down.py`, znak nedeformovaný). Pravidlo pro nové prapory: portrét kryje horních 21 %, znak musí začínat nejvýš ve 26 % výšky.
- [2026-11-29] ui | Profil: záložky i obsah leží v plném obsidiánovém panelu jako Nastavení (splývaly s mágem na pozadí), dlaždice a řádky jsou světlejší a neprůsvitné, tlumený text čitelnější (uživatel).
- [2026-11-29] ui | Profil: panel protažený dolů skoro k rámu (spodní okraj 8,5 % → 2,6 %), dlaždice statistik s menšími okraji kvůli „Online výhry“.
- [2026-11-29] ui | Žebříček: přepínač módů i tabulka v plném obsidiánovém panelu jako Profil (skoro k rámu), tlačítka `PlainButton` → `ObsButton` (vybraný mód bronzový), bronzová linka pod nadpisem, hlavička tabulky Cinzelem.
- [2026-11-29] návrh | 10 nových rubů karet ke schválení (mág, kosti, havran, růže, kraken, slunce, hodiny, fénix, štít, had), dávka `tools/art_batches/ruby_nove.json`, přehledy `design/art_review/ruby_nove_1.png` a `_2.png`. Zatím nenasazeno.
- [2026-11-29] art | Nasazeno 10 rubů (výběr uživatele 2 3 1 1 3 3 2 3 3 3): `card_back_mag`, `_kosti`, `_havran`, `_ruze`, `_kraken`, `_slunce`, `_hodiny`, `_fenix`, `_sever`, `_had` (512×832, rohy podle `card_back_frame_2`). Profil, náhodný rub AI, texty `cardBack*`, server `KNOWN_CARD_BACKS` (nutné nasadit server). Návrat ve výběru balíčku multiplayeru je `ObsButton`.
- [2026-11-29] ui | Multiplayer: Chyba připojení (hláška v obsidiánovém panelu) a zadání přezdívky mají místo starého `MenuButton` kované `ForgedButton` z Obchodu (nově internal).
- [2026-11-29] ui | Poslední staré `MenuButton` nahrazeny `ForgedButton`: dialog opuštění hry (Nastavení, offline i online) a výsledek online zápasu (Hrát znovu bronzové se září, Zpět do lobby / Prohlédnout / Odejít železné).
- [2026-11-29] ui | Chyba připojení bez panelu (uživatel), hláška s tmavým obrysem; hlavička žebříčku zarovnaná se sloupci (rezerva na rolovací lištu).
- [2026-11-29] fix | Žebříček: odpočet Obnovit má pevné místo vedle tlačítka (pevná šířka), řádek už neposkakuje.
- [2026-11-29] návrh | Ikony pasivních schopností: 14 kulatých malířských znaků ke schválení (`tools/art_batches/schopnosti.json`, přehled `design/art_review/schopnosti.png`). Zatím nenasazeno.
- [2026-11-29] art | Každá pasivní schopnost má vlastní kulatou ikonu `ability_<id>` (192×192, výběr uživatele 2 1 1 1 1 1 3 1 1 2 2 2 2 1), v Profilu 36 dp, v Aréně vyplňuje minci (13 dp).
- [2026-11-29] ui | Aréna: lišta s rukou a pasivkami větší u obou hráčů (výška 15 → 20 dp, šířka 84 → 108, mince 15 → 21, číslo 10 → 13 sp).
- [2026-11-29] fix | Aréna: nápověda „Zahodit lze jen 1 kartu za kolo“ se vejde celá (destička nad taženou kartou 180 → 300 dp), text upřesněn cs/en.
- [2026-11-29] ui | Zrcadlo a Klon mají na kartě fialovou značku kopie (`CopyBadge`: ruční zrcátko / dvě karty) a výraznější fialový okraj i u nezahratelné karty (30 → 60 %, platí i pro Shapeshifter). Barva rámu zůstává podle suroviny, kterou se platí (rozhodnutí uživatele, pravidla beze změny).
- [2026-11-29] ui | Online výběr balíčku používá stejné okno jako Tvorba balíčku (`DeckPickerOverlay`, mřížka 3×2, `onlyValid` – neúplné ztlumené); starý `OnlineDeckPicker` s jednou řadou (šest balíčků se nevešlo) smazán.
- [2026-11-29] fix | Tažená karta drží přesně pod prstem (uživatel: „padá“): pohyb se počítal v místních souřadnicích natočené a zmenšené karty (Aréna), teď v souřadnicích kořene; karta se drží za místo, kde ji prst chytil, a náklon se točí kolem prstu (`DragGhost.grab`).
- [2026-11-29] fix | Rozehraná offline hra (rychlá, kampaň, aréna) přežije zabití procesu: `MatchSaveManager` + `RogueBattleCodec` (čisté body tahu, navíc uložení při uspání uprostřed mého tahu), po návratu se obnoví sama (`rememberSaveable` obrazovky), po studeném startu dialog Pokračovat / Zahodit. Aktivita má `configChanges`, zamknutí ji už nezakládá znovu (hra se probouzela v menu). Tutoriál se neukládá.
- [2026-11-29] fix | Systémové Zpět: ve hře zavře panel nebo otevře dialog odchodu (dřív zavřelo aplikaci a partie se ztratila), online menu zápasu, jinde o úroveň výš. Prapor soupeře je odvozený ze vzhledu soupeře (po obnově stejný). Ověřeno v emulátoru (am kill uprostřed super náhodné hry).
- [2026-11-29] fix | Nadpis „Opustit hru?“ se vejde na jeden řádek (17 sp, deska nadpisu dialogu má okraje 36 dp místo 50).
- [2026-11-29] ui | Aréna: ikonka vějíře u počtu karet v ruce posunutá o 2,5 dp výš, sedí na ose s číslem a mincemi.
- [2026-11-29] fix | Rozevřený vějíř zahraných karet se kreslí ve vrstvě letu (`FlightOverlayState.pileContent`), nad lištou s rukou a pasivkami, balíčkem a ostatními panely.
- [2026-11-29] Vydání 0.8.0 (versionCode 29): ukládání rozehrané hry, ruby, ikony schopností, UI multiplayeru a profilu, opravy. CHANGELOG doplněn, PROTOCOL_VERSION beze změny. Pro online nasadit server (KNOWN_CARD_BACKS, KNOWN_CASTLE_SKINS, KNOWN_WALL_SKINS).
- [2026-11-29] návrh | Poškození hradu: zkouška na `castle_player_13` – 5 stavů (celý, popraskaný, pobořený, těžce pobořený, ruina) přes Qwen Edit z téhož obrázku, rozpad na padající kusy, prach, oheň a kouř, stavění odspodu. `design/hrad_poskozeni/zkouska.html` (klikací, vedle dnešní podoby), snímky `snimky.png`. Ve hře nenasazeno.
- [2026-11-29] ui | Zkouška ve hře: hrad `castle_player_13` se rozpadá v pěti stavech (`CastleDamage.kt`, obrázky `drawable-nodpi/castle_player_13_dmg0–4.webp`, 340 kB), ostatní hrady beze změny. Hranice 38 / 27 / 16 / 6 % vítězného cíle, na slabém zařízení jen obrázky bez částic. Ověřeno v emulátoru až do zničení.
- [2026-11-29] fix | Tažená karta ukazuje fajfku / křížek podmínky a hodnotu X stejně jako v ruce (`DragGhost.conditionMet`, `xPreview`; Aréna i klasická ruka).
- [2026-11-29] ui | Zkouška rozpadu i na hradbě `wall_player4` (Hradba 3): `DamageSpec` v `CastleDamage.kt` popisuje hrad i hradbu, obrázky `wall_player4_dmg0–4.webp`. Hranice 30 / 20 / 12 % maxima, sutiny jen při 0.
- [2026-11-29] návrh | Oprava hradu místo zlaté linky: tři pojetí (magie s létajícími kameny a runovým kruhem, stavění s lešením, žhavé runy), klikací ukázka `design/hrad_poskozeni/oprava.html`. Přechod přes plynulou masku (výška + šum, jen změněná místa). Ve hře nenasazeno.
- [2026-11-30] ui | Hrad + hradba = set (`CastleSets.kt`, 13 setů hráče + 5 kampaně); hradba se odvozuje z hradu, v Profilu jedna záložka. Vyřazeny `castle_player_2, 5, 6, 7, 8, 9, 11` (zálohy `tools/castle_src/*_final.png`, převod `RETIRED_CASTLES`), nové `castle_player_19–21` + `wall_player12–14` (Pouštní, Ledový, Elfí). Server: KNOWN_CASTLE_SKINS / KNOWN_WALL_SKINS rozšířeny, starší hodnoty zůstaly kvůli starším klientům.
- [2026-11-30] art | Stavy poškození pro všech 36 staveb: `tools/castle_damage.py` (Qwen Edit, `tools/comfy/qwen_edit_api.json`, výběr `tools/art_batches/castle_damage_pick.json`) → `drawable-nodpi/<id>_dmg0–4.webp` (7 MB) a generovaný `CastleDamageData.kt` (rozměry, ohniště, světla v oknech).
- [2026-11-30] ui | `CastleDamage.kt`: opravy náhodně žhavé runy 45 % / magie 35 % / stavění 20 %, magie v barvě strany, plynulý přechod maskou; světla v oknech (25 snímků/s ve vlastní vrstvě). Na slabém zařízení jen obrázky stavů. Ověřeno v emulátoru (všechny efekty, obě strany); na telefonu neviděno, plynulost neměřena.
- [2026-11-30] Vydání 0.9.0 (versionCode 30). PROTOCOL_VERSION beze změny. Pro online nasadit server.
- [2026-11-30] Hranice rozpadu (uživatel), hrad i hradba stejně: celá od 43 %, popraskaná 30–43 %, pobořená 15–30 %, zřícenina pod 15 %, sutiny jen při 0 (dřív hrad 38 / 27 / 16 / 6 %, hradba 30 / 20 / 12 / 0 %). V datech 0,428, aby hrad v náhodných módech (30 / 70 = 42,9 %) začínal celý. `tools/castle_damage.py` i `CastleDamageData.kt` (bez přegenerování obrázků). Hradba na startu (15 / 40 = 37,5 %) začíná popraskaná. Na telefonu neviděno.
- [2026-11-30] Hradba: horní hranice snížena ze 43 na 37 % (uživatel), aby na startu (15 / 40 = 37,5 %) stála celá; ostatní hranice a hrad beze změny. Na telefonu neviděno.
- [2026-11-30] návrh | Efekty karet, 1. kolo (zatím jen klikací ukázka, ve hře nic): `design/efekty_karet/ukazka.html` (zdroj `ukazka_zdroj.html`, sprity `sprity/`). Pět efektů: ohnivá koule, bomba uvnitř hradu (doutnák, pulzující okna, paprsky z oken, výbuch zevnitř), úder mečem (švih s malovaným srpkem, žhavá rána ve zdivu), déšť šípů (zůstanou zaražené), zápalné šípy. Oheň, kouř, výbuch, plameny, srpek, šíp a meč jsou malované sprity z ComfyUI (krea, černé pozadí převedené na průhlednost), nasvícení staveb = kresba × světlo přičtené, krátké zastavení při zásahu, saze a žhavé okraje na zdivu.
- [2026-11-30] návrh | Efekty karet, 2. kolo (pořád jen ukázka `design/efekty_karet/ukazka.html`): bomba o polovinu menší (uživatel: „atomovka“), Ohnivá koule menší než Pyroblast, nově Plamenomet (bronzová dračí hlaveň, proud do hradby), Dvojitý úder, Odstřelovač, Hod cihlou, Dělostřelectvo, Beranidlo (do hradby), Drak (přelet a dech), Chaotický výbuch (blesky a žhavé praskliny), Krvavý úder (krvavá mlha k útočníkovi), Velké zemětřesení. Nové sprity v `sprity/` (blesk, krev, trhlina, balvan, drak, beran, sifon). Výkon: světla jedné stavby se sčítají do jedné vrstvy 200 px, automatické ubírání částic při pomalých snímcích, tlačítko Měření.
- [2026-11-30] návrh | Efekty karet, 3. kolo (jen ukázka): Odstřelovač = jedna rána z dlouhé muškety, Beranidlo jeden úder, Drak = obří hlava zpoza okraje (zavřená / otevřená tlama, Qwen Edit) s proudem ohně, Dělostřelectvo = dělo a železné koule, balvany přesunuté na Obléhání, Hod cihlou má cihlu, Krvavý úder = krvavý meč, Temný přenos = krvavá řeka s fialovým okrajem a doplněním života útočníka.
- [2026-11-30] ui | Ikony hradu a hradby (`castle_icon.png`, `wall_icon.png`) nově malované 160×160 (ComfyUI krea, BiRefNet; hrad 1, hradba 2) místo ~50 px (stará hradní měla černý čtverec). V medailonech Arény větší: 0,46 velikosti medailonu, posun 0,28 (dřív 0,34 / 0,2). Stejné soubory používají i karty, roguelike, kampaň a klasické bojiště. Náhled `design/ikony_zivotu/nahled.png`. Sestaveno; na telefonu neviděno.
- [2026-11-30] návrh | Efekty karet, 4. kolo (jen ukázka, celkem 31): Válečný sekyrník, Berserk (tři seky), Ogr (kyj), Podkopání hradeb, Jed, Upír (netopýři), Démon (pařát), Náhlá smrt (smrtka s kosou), Úder kolosu (pěst), Prokletí, Bouře chaosu, Chaotická šipka, Vzájemná zkáza.
- [2026-11-30] návrh | Efekty karet, 5. kolo (jen ukázka, celkem 66): zbylé útoky (kladivo, těžký úder, přesný šíp, Elitní zvěd, pěší útoky Protiútok / Válečný pochod / Poslední výpad / Invaze, jezdec, vržené sekery, mamut, bubny, pokřik, ohnivá sekera, meč z nebe, goblin, Chaotický a Upíří drak, Temný mág, Daň z chaosu), krádeže surovin (Lupič, Kamenná daň, Dvojitý agent, Špión, Krádež chaosu, Chaotická trofej, Osudová mince, Anarchie), krádeže karet (Telekineze, Krádež osudu, Zákeřný špeh) a sabotáže dolů (Sabotáž, Ničení kamenolomu, Zákeřnost, Velká sabotáž). Krádeže a sabotáže míří na políčka panelu surovin (v ukázce napodobený).
- [2026-11-30] ui | Efekty karet ve hře (66 karet, offline i online, Aréna i klasické bojiště). Nativně přes android Canvas, bez WebView: `BattleFx.kt` (jádro), `BattleFxEffects.kt` + `BattleFxEffects2.kt` (efekty, přiřazení `CARD_FX` podle `baseId`), `BattleFxOverlay.kt` (napojení), sprity `drawable-nodpi/fx_*.webp` (1,4 MB, v paměti cca 23 MB). Životy se na bojišti podrží a ubírají až při dopadu; AI a obrazovka výsledku na dopad čekají (`BattleFxClock`, nejvýš 3,5 s). Cíl = strana a stavba, která přišla o víc životů; když útok nic neubral, efekt se nespustí. Nová karta předchozí efekt ukončí. Smyčka běží jen během efektu, při pomalých snímcích ubírá částice (`ql` 1 → 0,35). Nastavení → Efekty karet (zapnuto / vypnuto); slabá zařízení a přehrávač je nemají. Test `BattleFxTest` projede každý efekt na obě strany, hrad i hradbu. Na telefonu neviděno, vzhled ani plynulost neověřeny.
- [2026-11-30] Vydání 0.10.0 (versionCode 31): efekty karet, hranice rozpadu, ikony hradu a hradby. PROTOCOL_VERSION beze změny, server se nemění. Release APK nesestaveno.
- [2026-11-30] zvuk | Zvuky 66 karet s efektem sladěny s efektem: hlavní úder nahrávky zazní při výstřelu / dopadu (`BattleFxSound.kt`, `CARD_CUES` = okamžik v efektu a okamžik v nahrávce, `CardSoundSync` předá zvuk z herní logiky bojišti). Dřív hrály hned při zahrání, efekt přitom začíná o 330 ms později. Bez efektů (vypnuté, slabé zařízení, přehrávač) beze změny. Nové zvuky dopadů `res/raw/fxs_*.wav` (10 ks, `tools/fx_sounds.py`, Sonniss): šípy, oheň, výbuch, kámen, kov, krev, blesk, krystal, těžký úder, svist. Dělostřelectvo a Obléhání: rána při každém výstřelu. Bomba a karty s efektem zahození (Bojová taktika, Elitní zvěd) mají zvuk s efektem. Upraveno tempo: Dvojitý úder, Válečné bubny (podle nahrávky), let šípu Elitního zvěda. Testy prošly; poslechem na telefonu neověřeno.
- [2026-11-30] ui | Efekty karet, 2. vlna připomínek: efekty běží **souběžně** (další karta je nepřeruší; `FxRun` v `BattleFx.kt`, životy drží `Hold` po kartách). Oprava „čtverce“ kolem hradby (krajní řada bodů vrstvy nebyla celá pod maskou – ořez dovnitř) a žhavých stop mimo zdivo (maska). Plovoucí číslo životů: zásahy po částech se sčítají do jednoho čísla (`HpFloats`). Explodovaná bomba (C38) konečně spouští výbuch – past se hlásí jako C38, ne C37.
- [2026-11-30] ui | Nové animace: Poslední výpad, Protiútok a Bojová taktika = švih zbraní, Silný úder = menší kladivo, Berserk = drápy, Momentum = dupnutí mamutí nohy, Zamořené krysy a Zamořená Krysa = smečka krys. Spálená karta (moje i soupeřova z ruky) opravdu shoří: `BurningCard` + `BurnMask` ve `FlightOverlay.kt`, jiskry a kouř `BattleFx.burn`. Sprity `fx_krysa`, `fx_krysa2`, `fx_noha`, `fx_drapy` (dávka `tools/art_batches/fx2.json`), `fx_mamut` z aplikace odebrán.
- [2026-11-30] zvuk | Nové zvuky Válečný pokřik (hlasy mužů + roh) a Prokletí (sílící šepot, rána, vytí), nový `fxs_krysy` – skript `tools/fx_voices.py`. Ověřeno v emulátoru (obraz), poslechem neověřeno.
- [2026-11-30] ui | Likvidace: spálená karta shoří u balíčku svého majitele (`BurnFromDeck`, offline `deckBurnLog`, online `deckBurns`). Vzájemná zkáza přepracovaná (z obou hradů vytržený chaos, srážka ve vír, úder do obou; prolínané snímky). Démon: zápěstí, prsty a palec se ohýbají sítí bodů (`G.mesh`). Saze po výbuchu průhlednější.
- [2026-11-30] oprava | Bomby vybuchují jedna po druhé (rozestup 1,6 s) a každá ubere svých 5: `drawCards` ubere životy naráz, zobrazený stav je proto vrací a pouští po jedné (`revealTraps` offline, `bombShown` online). Past líznutá mimo začátek tahu (Studna vědomostí, líz za zahranou kartu, Velký zmatek) se už neztratí: soupeřova se hlásila před zahranou kartou a ta ji přebila, moje se hlásila jako C37 bez výbuchu (`applyEffects(onTrap)`). AI líz za zahranou kartu dřív pasti i přelíznutí zahazoval bez hlášení a nectil vlastní limit ruky. Ověřeno v emulátoru (Studna + 2 bomby soupeře); online neověřeno.
- [2026-11-30] ui | Karta vytvořená nebo vzatá odjinud než z balíčku (Vzpomínka, Intuice, Rekrut, ukradené…) už nepřiletí z balíčku: od zahrané karty přiletí světlo a karta se v kruhu znaků zhmotní (`conjuredIds`, `conjureProgress`, `Modifier.conjured` ve `FlightOverlay.kt`, `BattleFx.conjure`, zvuk `fxs_kouzlo`). Offline se pozná podle obsahu balíčku, online a u soupeře podle toho, o kolik se zmenšil. Ruka soupeře jen v Aréně.
- [2026-11-30] ui | Bojové efekty jsou POD mou rukou (Aréna: vrstva před `ArenaHand`; klasické a online: ořez nad pruhem ruky). Hoření a zjevení karet má vlastní jádro `BattleFxHost.hi` nad rukou (`BattleFxTopLayer`). Nájezd = švih mečem (`fx_jezdec` odebrán).
- [2026-11-30] hra | AI zpomalena: 1,5 s po konci hráčova tahu a 1,5 s mezi svými kartami i po zahození (`AI_PAUSE_MS`; dřív 0,5–1 s a 1 s).
- [2026-11-30] ui | Suroviny: získané vyletí ze zahrané karty na políčko (`BattleFx.gain`), zničené vyskočí a rozpadnou se (`drain`) – podle efektů karty, počet odpovídá, podmíněné jen při splněné podmínce; platí i pro efekt zahození. Krádeže letí jen tolik, kolik oběť měla (`FxRun.avail`). Nové animace: Kletba cen (`hexCards`, na kartách v ruce oběti, vrstva nad rukou), Chaotický výměník (`exchange`), zamíchání karet do balíčku (`shuffleIn`: Bezedný toulec, Chaos manufaktura, Nepodařený experiment, Skrytá bomba, Zamořené krysy, kolos, Chaotická replikace). Berserk = zvířecí tlapa (`fx_tlapa`, dávka `fx3.json`, `fx_drapy` odebrán), Zoufalý žold = malý meč. Zahození už nespouští efekt krádeže (Osudová mince).
- [2026-11-30] ui | Výsledek hry čeká na celý poslední efekt a dopad stavby (`BattleFxClock.awaitEnd`, nejvýš cca 5 s; offline i online).
- [2026-11-30] ui | Zamíchání karet do balíčku ukazuje rub hráče, který kartu zahrál; krádeže karet rub okradeného (`BattleFx.back`, `FxArt.cardBack`).
- [2026-11-30] oprava | Proměněný Shapeshifter, Zrcadlo a Klon mají efekt a zvuk karty, za kterou jsou (`Card.fxSource`, podle obrázku – id mají svoje). Alchymistova volba: vybraná surovina přiletí na políčko (`watchChoice` pozná výběr z nárůstu, i u soupeře a online).
- [2026-11-30] zvuk | Zvuk výhry a prohry hraje až s výsledkem, po doběhnutí poslední animace (dřív hned; online už tak bylo).
- [2026-11-30] oprava | Efekty karet se během hry natrvalo zastavily: smyčka se spouštěla přes `LaunchedEffect(host.running)` a start ve stejném snímku jako konec předchozího efektu se ztratil. Teď jeden trvalý běh (`BattleFxTopLayer`).
- [2026-11-30] ui | Získaný důl: ražba (`BattleFx.mineGain`) – úlomky z karty, žíla v políčku v barvě suroviny, tři seky krumpáče; „+N“ se v Aréně drží na staré hodnotě do posledního seknutí (`shownMine`). Invaze = obléhací věž s deštěm pochodní (`invasion`). Sprity `fx_vez`, `fx_pochoden`, `fx_krumpac` (dávky fx4, fx5).
- [2026-11-30] hra | AI čeká na konec všech animací (`BattleFxClock.awaitIdle`, `pending` + `acting`) a pak 1 s; bez animace 1,5 s. Předání tahu hráči 0,75 s po poslední animaci (`afterEffects`).
- [2026-11-30] online | Herní zprávy (GAME_STATE, CARD_LOST, DECISION_REQUEST, GAME_OVER) jdou frontou po jedné (`OnlineLobbyViewModel.gameQueue`): karta soupeře čeká na konec předchozí animace + 0,75 s; když kartou končí jeho tah, ukáže se stav nejdřív bez mého tahu a nových karet a tah se předá až po animaci (`handover`). Moje karty nečekají. Při frontě nad 4 zprávy se čekání zkracuje. Odpočet tahu běží od skutečného přijetí zprávy – server o čekání neví. Online neověřeno.
- [2026-11-30] ui | Suroviny „toto kolo za každou zahranou kartu“ (Válečné bubny, Válečný zápal, Magický proud, Archmág) mají také přílet na políčko.
- [2026-11-30] ui | Animace mých karet jdou po sobě s pauzou 0,25 s (`Ticket` v `BattleFxOverlay.kt`; herní logika nečeká, životy ubývají s animací). Pauza mezi animacemi soupeře online a před předáním tahu 0,5 s (dřív 0,75).
- [2026-11-30] online | Rozložení „Aréna“ i v online hře (`OnlineArena` v `OnlineGameScreen.kt`; dřív jen offline): odpočty pod jmény, klepnutí na portrét = statistiky. Úvodní ruka se online nezjevuje kouzlem. Vyzkoušeno proti robotovi na místní kopii serveru v emulátoru: rozložení, fronta animací soupeře, předání tahu, konec hry. Odpočet běží od skutečného konce tahu soupeře – po třech animacích ubylo z 15 s až 9,5 s.

## [2026-11-30] design | Usazení hradů do pozadí – rozbor a návrhy

Srovnávací listy `design/hrady_pozadi/zima.png` a `savana.png` (teď / jen úprava hradů / nová pozadí), simulace `blend.py`, zkušební pozadí `tools/art_batches/bg_test.json`, `bg_test2.json`. Ve hře zatím nic.

## [2026-11-30] design | Hradba – návrhy

`design/hrady_pozadi/hradba_zima.png`, `hradba_savana.png` (teď / větší / oblouková s bránou / šikmá), simulace `walls.py`, zkušební hradby `tools/art_batches/hradby_test.json`. Ve hře zatím nic.

## [2026-11-30] design | Hradba – půloblouk

`design/hrady_pozadi/puloblouk_zima.png`, `puloblouk_savana.png` (A brána + věž, B menší, C bašta v ohybu), simulace `pul.py`, dávka `tools/art_batches/hradby_pul.json`. Ve hře zatím nic.

## [2026-11-30] fix | Animace líznutí v ruce soupeře

Když soupeř kartu zahrál a v témže stavu si lízl (Inspirace), velikost ruky se nezměnila a přílet se neukázal; se 2 líznutými se ukázal jen jeden. `OppHandTrack` v `GameBattlefield.kt` počítá, kolik karet odešlo a kolik přibylo (offline podle id, online podle balíčku a zahrané karty). Test `OppHandTrackTest`.

## [2026-11-30] design | Úprava stávajících pozadí pod hrady

Zkouška přes Qwen Image Edit (2048×688 místo 1200×400, vyklizená rovná místa pro hrady): `design/hrady_pozadi/uprava_pozadi_zima.png`, `uprava_pozadi_savana.png`. Návrhy nových hradeb zamítnuty. Ve hře zatím nic.

## [2026-11-30] feature | Efekty karet: lízání, rozhodnutí, „toto kolo“, ruce, doly

24 karet (`BattleFxEffects3.kt`): D01, D02, D03, D07, D08, D09, 115, 109–114, 117, 118, 116, 126, 128, 120, C33, C39, C35, 061, 103. Nové sprity `fx_dalekohled, kristal, kniha, oko, pero, studna, roh, hodiny, svitek, saman, lucerna, zolik, hul` (dávka `fx6.json`). Hromadná sleva se kreslí nad rukou jako Kletba cen (`HAND_FX`). Magické rozdělení navíc ukáže získané suroviny. Bez vlastního efektu zbývají stavby.

## [2026-11-30] feature | Efekty stavitelských karet a místa pod hrady

47 stavitelských karet má vlastní efekt (`BattleFxEffects4.kt`, `CardFx.build`): kvádry, kůly, zedníci, zemní val, příkop, jeřáb, cihly, strážní věž, štít, chrám se zvonem, koruna, základní kámen, bedny, aliance, plány, obruče, poplach, chaos, pohlcení hradeb, lavina, kolos. Životy naskočí až s dopadem (`onHeal`); nesplněná podmínka = efekt se nekoná. Vzhled opravy určuje karta (`CastleFx.forced`). Sprity fx7.json. Magické rozdělení ukazuje získané suroviny.

Pozadí (pustina, zima, sopka, bažiny, savana): upraveno jen místo pod hrady, původní obrázky v `design/hrady_pozadi/puvodni/`. Z oživení pozadí odebrána místa, která zmizela (ohniště v pustině, láva vlevo u hradu, jeden krystal, tráva pod pravým hradem). Těsný stín pod patou hradu a hradby.

## [2026-12-01] feature | Šest nových setů hradu a hradby, zvuky efektů

Sety `castle_player_22–27` + `wall_player15–20` (upíří, pirátský, houbový, chrám slunce, východní, nebeský): návrhy `tools/art_batches/sety2.json`, poškození `tools/castle_damage.py` (přehled `design/hrad_poskozeni/arch_7.png`), texty `set*`, whitelist v `server.js` (nutné nasadit server, jinak je soupeř online uvidí jako výchozí set). Nové hradby jsou široké, proto v `castle_damage.py` větší měřítko.

Zvuky `fxs_zvon, roh, drevo, zednik, voda, vichr, zare, list, jerab` (Stable Audio, `tools/fx_sounds_ai.py`; vybrané podle tvaru vlny, neposlechnuté).
- [2026-12-01] Vydání 0.10.1 (versionCode 32): animace 71 karet, šest setů hradu a hradby, zvuky, upravená pozadí. CHANGELOG uzavřen, PROTOCOL_VERSION beze změny. Pro nové sety online nasadit server. Release APK nesestaveno.

## [2026-12-01] ui | Efekty karet – připomínky

Posila hradu a Opevnění bez vlastního efektu (výchozí oprava). Stavební posila = jen svitek vedle karty. Mohutná věž = věž vyrůstá z vrstev zdiva (`bigTower`). Architekt = palička. Zednická rota = menší jeřáb. Prastarý kolos = chvění a runy, bez pěsti. Probuzení kolosu = modrá záře (`awaken`, nový efekt 141). Berserk: tlapa se ohýbá v zápěstí a prstech (síť bodů ve `slash0`). Zákeřný špeh se přehraje až po výběru karty (`BattleFxHost.play` čeká na úbytek ruky oběti; mezitím na něj nikdo nečeká). Karty zamíchané do balíčku mají rub majitele balíčku (dřív hrajícího).

Více střel (Déšť šípů, Dělostřelectvo, Dvojitý úder, Obléhání, Chaotický výbuch, Bouře chaosu): když zásah padne na hradbu i hrad, první střely jdou na hradbu a zbytek na hrad, životy ubývají podle nich (`BattleFx.shot`, `FxRun.share`, `Hold.fracOf`; test `shotsSplitBetweenWallAndCastle`). Po získaném dolu stačí pauza 0,25 s a nečeká se na dohasnutí žíly (`FxRun.tail`, `BattleFxClock.shortGap`).

Zvuk Temný přenos nahrazen (Stable Audio, varianta 2; všechny v `design/zvuky_temny_prenos/`), poslechem neověřen. Sestaveno, 58 testů prošlo; na telefonu ani v emulátoru neviděno.

## [2026-12-01] design | Návrhy hradeb v novém stylu

18 starších hradeb ve tvaru věž + zeď dozadu + menší věž: dávka `tools/art_batches/hradby2.json`, přehledy `design/hrady_pozadi/hradby_navrhy_*.png`. Ve hře zatím nic.

## [2026-12-01] ui | Efekty karet – připomínky 2

Válečný zápal = malá letící ohnivá sekera (`fireAxe`). Hod cihlou začíná vytržením cihly z vlastní hradby, její ztráta se ukáže hned (`brickThrow`, `FxRun.selfHit`). Chaotický výbuch má nový efekt (`chaosBurst`: nasátí a výbuch); původní `chaosBlast` zůstává v kódu nepoužitý pro novou kartu. Zvuky: Pyroblast má původní zvuk Chaotického výbuchu, Chaotický výbuch (var. 3) a Chaotická jiskra (b, var. 4) nové ze Stable Audio, všechny varianty `design/zvuky_chaos/`; poslechem neověřeno. Sestaveno, testy prošly, na telefonu neviděno.

## [2026-12-01] feature | 18 starších hradeb v novém stylu, zvuky

Hradby (výběr uživatele 1 2 1 2 3 3 3 3 1 3 3 2 3 3 1 2 2 3 v pořadí přehledů) nahradily `drawable/wall_player2–14`, `wall_goblin`, `wall_baziny`, `wall_hory`, `wall_citadela`, `wall_drak`; původní v `design/hrady_pozadi/puvodni_hradby/`. Nové stavy poškození (`design/hrad_poskozeni/arch_hradby2.png`); stavy 2 a 3 z nového příkazu `tower` v `tools/castle_damage.py` – WP nechával nárožní věž celou (platí pořád pro wall_player15–20). `build` umí nechat stavby bez podkladů beze změny, měřítko 1,32 mají všechny hradby. Id se nemění, server se nemění.

Zesílení hradby bez vlastního efektu (`bands` odebrán). Zvuky: Temný rituál (Stable Audio v4), Zásoby kamene (v5), Královská obnova (složeno z fxs_kamen, fxs_zednik, fxs_zvon). Varianty `design/zvuky_dalsi/`. Poslechem neověřeno, na telefonu neviděno.

## [2026-12-01] ui | Poškození hradeb wall_player15–20

Stavy 2 a 3 znovu přes `castle_damage.py tower` (věž se opravdu rozbije), stavy 0, 1 a 4 beze změny. Podklady stavů 1 a 4 na tomto PC jsou jen zvětšené z webp. Přehled `design/hrad_poskozeni/arch_hradby3.png`.

## [2026-12-01] fix | První úder mířil na hrad, Prokletí, Vize, Převaha síly

- `BattleFxHost.play`: cíl se vybíral před prvním `sync()`, hradba měla šířku 0 (`Bld.ready` = false) a efekt ji nahradil hradem. `sync()` se teď volá i před výběrem cíle.
- Prokletí (`curse`): kostěná maska (`fx_maska`, Krea) nad stavbou, z očí jí tečou slzy kletby a stékají po zdivu (`drip`). Zásah zůstal v 1,2 s kvůli zvuku.
- Vize: nový `vize.wav` (Stable Audio, varianta 3, zpomaleno na 0,85), ostatní v `design/zvuky_dalsi/vize_v*.wav`. Poslechem neověřeno.
- Převaha síly: kladivo 1,05 → 0,92.
- Bašta: místo padající věže čtyři rány paličkou, dvě do hradby a dvě do hradu (`mason(…, both)`).

## [2026-12-01] design | Ostřejší pozadí bojiště – návrhy

Pozadí 1200×400 se v Aréně roztahuje asi 2,7× (z 1200 bodů šířky je vidět 867). `tools/bojiste_ostre.py` (4x-UltraSharp + přemalování po dlaždicích přes Krea) dělá návrhy 3240×1080, `tools/bojiste_nahled.py` náhledy v `design/bojiste_ostre/`. Zatím jen výchozí pustina, ve hře nic. Oživení pozadí počítá v souřadnicích 1200×400 podle šířky obrázku; při větším rozlišení patří soubor do `drawable-nodpi`.

## [2026-12-01] ui | Strážní věž

Věž už nepadá: mezi hradem a hradbou se vyzdí po vrstvách ze země a nahoře se rozhoří oheň (`watch`).

## [2026-12-01] ui | Strategická výstavba, nové návrhy pláně

Strategická výstavba (092) = palička (`mason(true, 3)`) místo modré sítě; síť výkresu zůstává u D05 a Přípravy (129). Úplně nové návrhy výchozí pláně: `tools/bojiste_nove.py`, dávka `tools/art_batches/bojiste_nove_pustina.json`, ve hře nic.

## [2026-12-01] audio | Nouzové opevnění

Nový `nouzove_opevneni.wav` složený z fxs_drevo, fxs_kamen a fxs_tezky; původní v `design/zvuky_dalsi/`. Poslechem neověřeno.

V efektu (`alarm`) odbíjel zvon šestkrát po 0,185 s a údery se slévaly; teď dva tišší.

## [2026-12-01] design | Nové pláně, druhý pokus

Rozpukaná hlína (1–8) zamítnuta jako suchá; doostření po dlaždicích navíc barvy zešedne, nepoužívat. Osm nových scén 2688×896 přímo z Krea (`bojiste_nove_pustina2.json`, čísla 11–18, `design/bojiste_ostre/castle_background_prehled_11.jpg`). Ve hře nic.

## [2026-12-01] design | Pláně: celá sada ve středním měřítku

Měřítko: detailní popředí (11–18) bylo moc blízko (stéblo jako hradba), pohled z dálky (21–28, 31–33) moc daleko (hrad jako mrakodrap). Dávky `tools/art_batches/plane_*.json`, čísla 41–43: mírně zvýšený pohled, strom asi třetina hradu, žádné popředí. Přehledy `design/bojiste_ostre/sada_41_0–2.jpg`. Ve hře nic.

Sopka, zima a bažiny znovu (51–53, vlastní povrch země; `design/bojiste_ostre/sada_51.jpg`). Vyšlapaná zem kolem hradu a hradby: `tools/bojiste_plac.py` (předkreslený ovál + Qwen Edit ve výřezu; Krea img2img ho zarůstá trávou). Citadela 43 vybraná, hotová jako 43p.

## [2026-12-01] feature | Nové pláně: citadela, sopka, zima

`drawable-nodpi/castle_background_citadela|vulcan|winter.webp` (2688×896, návrhy 43p, 52p, 51p s ušlapanou zemí kolem hradů); původní v `design/hrady_pozadi/puvodni_plane/`. Oživení (`citadelScene`, `volcanoScene`, `winterScene`) posazené na nové obrázky. Pustina a savana zatím zůstávají, bažiny čekají na výběr (61–64, voda jen v dálce). Na telefonu neviděno.

## [2026-12-01] balance | Průzkum dolů (117)

Hlášení: nikdy nenabídl Chaotickou přeměnu (C35) a skoro jen karty za magii. Příčina: výběr bral jen `AddMine` (C35 má `ConvertMine`) a losoval z karet, kde většina stojí magii (průměr asi 3,5 ze 4). Teď se počítá i přeměna a nejdřív se losuje surovina ceny (průměr 2,5 ze 4; přeměna v polovině nabídek). `decisionOptions`, `GameSession.js` (nasadit server), výběr AI přes `firstMineType`, test `mineDecisionOffersConversionAndOtherCosts`. PROTOCOL_VERSION beze změny.

## [2026-12-01] audio | Pyroblast, Temný mág

Pyroblast: výbuch v nahrávce leží v okamžiku dopadu z 60–90 % pod 100 Hz a telefon ho nezahraje. Dopad teď pouští `VYBUCH`, `OHEN` a `TEZKY`, dva menší výbuchy po něm taky. Temný mág: nový `temny_mag.wav` (sbor, vrčení, šepot, 3,3 s) a nová rána `fxs_temny.wav` (`FxSnd.TEMNY`, poslední obsidián), skládá `tools/zvuk_temny_mag.py`; vrstvy a původní zvuk v `design/zvuky_dalsi/temny_mag_*`. Poslechem neověřeno.

Strategická výstavba: místo zvuku deskové hry (zněl jako odměna) pokládání trámů a kvádrů, `tools/zvuk_vystavba.py`; původní v `design/zvuky_dalsi/`.

Goblin šaman: elektrický oblouk z nahrávky odstraněn, místo něj kostěné chrastítko a buben (`tools/zvuk_saman.py`); hlas zůstal. Poslechem neověřeno.

## [2026-12-01] ui | Masivní zeď, Nedobytná pevnost

Místo padajícího balvanu (`monolith`) se ze země na tři záběry vytlačí stěna z kvádrů a splyne se stavbou.

Zoufalý žold: zásah už nezní jako krumpáč při přidání dolu (`KOV`), má vlastní sek čepelí do kamene (`FxSnd.SEK`, `fxs_sek.wav`, Stable Audio) a drcení kamene. Poslechem neověřeno.

## [2026-12-01] ui | Ikonky combo, Zrcadlo, Klon

Odznaky na kartě (a combo v logu) mají malované ikonky `combo_icon`, `mirror_icon`, `clone_icon` (96×96, Krea + BiRefNet; uživatel vybral návrhy 5) místo znaku ⚡ a kreslených tvarů. Návrhy `design/odznaky/`.

## [2026-12-01] ui+perf | Aréna: ruka méně citlivá, plynulejší přiblížení

- Karta se utrhne až po 20 dp (`HAND_DRAG_SLOP`, dřív systémových 8 dp), klepnutí snese stejný posun a trvá až do dlouhého stisku. Posun prstu se měří v kořeni: stisknutá karta se zvedá o 16 dp a v jejích souřadnicích to vypadalo jako pohyb, takže klepnutí nevyšlo.
- Měření na S23 (perf, 120 Hz, 8 karet): přiblížení 9–12 vynechaných snímků, RenderThread 12–15 ms; příčinou je kreslení natočených karet přímo. Karta je teď textura ve velikosti zaměřené karty (`HAND_TEX`), přiblížená i v klidu. Ztmavení se čte až při kreslení. V emulátoru karty ostré, klepnutí se svezením 15 dp i tažení fungují; výsledek na S23 zatím nezměřen.

## [2026-12-01] balanc | Opevnění, Základní kámen, Rychlá hradba, Obranná aliance

- Opevnění: hradby +6, hrad +3 (dřív +2). Základní kámen: hradby +6, hrad +4 (dřív hradby +5), nově **Zahození:** kámen +1. Rychlá hradba: hradby +7 (dřív +6). Obranná aliance: hradby +7 (dřív +6), hrad +5, kámen +2.
- Upraveno: `cards.json`, `server/game/cards.js`, `CardPresentation.kt`, `cs.json`, `en.json`, přegenerované `card_data.json` a `deckbuilder.html`. Server je potřeba nasadit.

## [2026-12-01] oprava | Pokračování v rozehrané hře

- Nabídka „Rozehraná hra“ se ukáže, jen když jde hra opravdu načíst (`GameViewModel.canRestoreMatch`); dřív stačil jakýkoli záznam a po „Pokračovat“ hráč skončil v menu. Důvod nečitelného záznamu jde do logu (značka `MatchSave`).
- Ťuknutí vedle tlačítek nabídku nezavře.

## [2026-12-01] zvuk | Velké zemětřesení

- Původní nahrávka měla 91 % energie pod 150 Hz (reproduktor telefonu ji nezahraje). Nový zvuk (`tools/zvuk_zemetreseni.py`, 2,7 s): dunění s kamením, praskání země a tři údery zřícení podle animace; nad 250 Hz o ~12 dB hlasitější. Původní v `design/zvuky_dalsi/velke_zemetreseni_puvodni.wav`.

## [2026-12-01] balanc | Sabotér a Demoralizace

- Sabotér (067): **Rozhodnutí:** soupeř ztratí 4 magie, útoku, kamene nebo chaosu (dřív 5 kamenů). Demoralizace (068): soupeř ztratí 4 útoku, lízni 1 kartu (dřív jen 5 útoku).
- `DecisionChooseResource` má nově `drain` (cards.json i `server/game/cards.js` `ddr`): vybranou surovinu ztratí soupeř. Nabídka „Sabotáž“, karty „−4 …“ s `DrainResource`; AI bere surovinu, ze které zničí nejvíc (`bestDrain`), při shodě tu, které má hráč méně; animace ztráty po výběru v `BattleFxOverlay` (`Choice.drain`). Server posílá `drain` v `DECISION_REQUEST`.
- Starší klient s novým serverem ukáže u Sabotéra nabídku „+4“, účinek je správný. PROTOCOL_VERSION beze změny.

## [2026-12-01] balanc | Ogr, Silný úder, Obléhání, Invaze; Lupič → Zloděj

- Ogr: zaútočí za 9, nově útok +1. Silný úder 12 (dřív 11). Obléhání 13 (dřív 12). Invaze 9 (dřív 8). Karta 065 Lupič se jmenuje Zloděj (EN Thief).

## [2026-12-01] balanc | Vize

- D08 Vize (2 magie): **Rozhodnutí:** vyber si 1 kartu z horních 4 karet svého balíčku a zlevni ji o 2 (dřív „pokud máš >4 magie, lízni 2 karty“, moc podobné Věštbě). `DecisionDrawFromDeck` má nově `costReduction` (hra i server); nabídka ukazuje už zlevněnou cenu, karta se z balíčku bere podle id.

## [2026-12-01] ui | Příprava a Stavební plány bez mřížky

- Efekty Přípravy (129) a Stavebních plánů (D05) už nekreslí modrou síť výkresu přes hrad a hradby; svitek a lešení zůstávají.

## [2026-12-01] balanc | Archmág

- 128 Archmág (9 magie, legendární, combo): lízni 3 karty a pak všechny karty v ruce zlevní o 2 (dřív „toto kolo: za každou další kartu lízni 1 a získej 1 magii“ – nekonečný řetěz, v constructed skoro jistá výhra).
- Hráč líže až po efektech, proto `applyEffects(onHandCostAfterDraw)`: `ModifyHandCost` za `DrawCard` téže karty se provede po dolíznutí, slevu tak mají i líznuté karty. Server a AI lížou hned, pořadí vychází samo.

## [2026-12-01] release | verze 0.10.2 (versionCode 33)

## [2026-12-01] art | dávka nove_0102 (tools/art_batch.py)

- Průlom: Low angle close view of a heavy iron warhammer smashing straight through a castle wall, stone blocks bursting outward towards the viewer, a bright golden gap of… (krea, varianta 2) + reflektor.
- Žoldnéřská kumpanie: Wide shot from behind of a ragged mercenary company of about ten men marching down a muddy road at a fiery red sunset, long pikes and halberds on shoulders form… (krea, varianta 1) + reflektor.
- Meteor: Wide shot of one gigantic glowing blue magical meteor plunging diagonally from the upper left towards a tiny castle on the horizon, long blazing tail of bright … (krea, varianta 2) + reflektor.
- Obléhací věž: Low angle view of one tall wooden and stone siege tower on huge wheels in front of a pale morning sky, its drawbridge just dropping open, hide and shield covere… (krea, varianta 2) + reflektor.
- Katedrála: Interior view looking up along the nave of a gigantic gothic stone cathedral, tall pillars, ribbed vault, a huge round stained glass rose window pouring red, vi… (krea, varianta 3) + reflektor.
- Entropická vlna: A colossal breaking wave made of bright orange chaos magic, crackling orange lightning and glowing cracks, curling over like an ocean tsunami, in its path castl… (krea, varianta 1) + reflektor.
- Temná trhlina: A jagged vertical rift torn in the air above a ruined stone courtyard, black void inside with blazing orange chaos edges and crackling orange lightning, pieces … (krea, varianta 2) + reflektor.
- Tajná zásoba: Close view of one loose stone block pulled out of an old castle wall, revealing a hidden hollow with a small oil lantern, a rolled parchment, a key, a bread loa… (krea, varianta 4) + reflektor.
- 512×512 do `res/drawable`, miniatury `server/art/*.webp` 80×112, `artScale = 0.80f` bez posunů ořezu.

## [2026-12-01] art | dávka nove_0102 (tools/art_batch.py)

- Lámač bran: View from inside a castle: a massive battering ram, a thick tree trunk with a blunt black iron head, bursts through the middle of a closed oak double gate towar… (krea, varianta 3, seed 1053074827926) + reflektor.
- 512×512 do `res/drawable`, miniatury `server/art/*.webp` 80×112, `artScale = 0.80f` bez posunů ořezu.

## [2026-12-01] cards | devět nových karet (144–150, C46, C47)

- 144 Průlom (3 útoku, epická): zaútočí za 7, pokud zasáhne hrad, lízni 1 kartu a [Combo]. Nový efekt `Breakthrough(draw)` (dává se až za útok): porovná soupeřův hrad před kartou a po ní, lízne a nastaví `PlayerState.brokeThrough` → `GameViewModel`, AI, `EngineSimulation` i server kartu berou jako combo. Online odznak comba na kartě není (combo je podmíněné).
- 145 Žoldnéřská kumpanie (7 útoku, vzácná): zaútočí za 17, zahození útok +4. 146 Lámač bran (6 útoku, vzácná): hradby −18, pak zaútočí za 6. 147 Meteor (7 magie, epická): hradby −14, hrad −8. 148 Obléhací věž (8 kamene, epická): hradby +12, zaútočí za 10. 149 Katedrála (9 kamene, epická): hrad +15, lízni 2. 150 Tajná zásoba (2 kamene, obyčejná): hradby +6, zahození lízni 1. C46 Entropická vlna (6 chaosu, vzácná): hrad −7, soupeř ztratí 3 od každého zdroje. C47 Temná trhlina (9 chaosu, epická): zaútočí za 16, ukradni 6 hradu.
- Arty: dávka `tools/art_batches/nove_0103.json`, přehled `design/art_review/nove_0103_prehled.png` (Lámač bran přegenerován, `nove_0103_lamac.png`). Zvuky: `tools/zvuk_karty_0103.py` (Stable Audio + `fxs_*`). Animace: `BattleFxEffects5.kt` (breach, gateBreaker, meteor, siegeTower, entropyWave, rift), jinak `charge`, `temple`, `crates`.
- Síla (super náhodný mód, 4000 her, 2 kopie proti prázdné kartě): Průlom +5,6, Kumpanie +9,4, Lámač +14,0, Meteor +14,2, Věž +9,4, Katedrála +23,5, Zásoba +2,9, Vlna +11,8, Trhlina +18,1 (pro srovnání Ogr +6,9, Válečný pochod +11,9, Pyroblast +17,5, Citadela +25,4, Chaotický výbuch +17,3).

## [2026-12-01] release | verze 0.10.3 (versionCode 34)

## [2026-12-02] ui | Žoldnéřská skupina, nový Meteor

- Žoldnéřská kumpanie (145) přejmenována na Žoldnéřská skupina (cards.json, cs/en, server `cards.js`, `card_data.json`, `deckbuilder.html`); zahození útok +4 → +3. Animace už není kopie Pochodně (`charge`), ale šest rychlých seků mečem, sekerou a kyjem střídavě z obou stran (`mercenaries`), dělené mezi hradbu a hrad. Názvy souborů (`art_zoldnerska_kumpanie`, `zoldnerska_kumpanie.wav`) zůstaly.
- Meteor (147): místo modré koule šikmo padající hořící balvan z rudě rozžhavených mraků, ohon plamenů a kouře, žhavé jádro, dopad = trojitý výbuch, rozmetané plameny a kamení, oheň na stavbě, rázová vlna. Dopad zůstal v 1,2 s kvůli zvuku.

## [2026-12-02] ui | Lámač bran se liší od Beranidla

- `gateBreaker` už nevolá `ram()`: okované (ztmavené) beranidlo s rozžhavenou hlavicí, za letu z ní odletují jiskry. Udeří dvakrát – první úder (1,08 s, kvůli zvuku) vyšlehne menší spršku jisker a odhalí 55 % zásahu, odskok, druhý úder (1,46 s) s velkou sprškou jisker, opálením a třískami rozbije bránu; třísky pak dopadnou na hrad.

## [2026-12-02] art | Obléhací věž ze dřeva

- `art_oblehaci_vez`: nový art (dávka `tools/art_batches/vez_drevo.json`, varianta 2 z 6, reflektor) – věž celá z trámů a prken s kůžemi a štíty na dřevěných kolech, padací most dole. Starý byl kamenný na kolečkách. Ostatní varianty v `Pictures/Generated/karty/art_oblehaci_vez/`, přehled `design/art_review/vez_drevo.png`.

## [2026-12-02] art | Ohnivý Meteor

- `art_meteor`: místo modrého magického meteoru hořící balvan s žhavým popraskaným jádrem a ohonem plamenů nad hradem na kopci, rudé mraky (dávka `tools/art_batches/meteor_ohen.json`, varianta 4 z 6, reflektor). Sedí k nové ohnivé animaci. Přehled `design/art_review/meteor_ohen.png`.

## [2026-12-02] ui | Vize: zalomení popisu

- D08 (cs, en, `CardPresentation.kt`): zalomení před „1 kartu" a poslední věta („Zlevni ji o 2." / „It costs 2 less.") na samostatném řádku.

## [2026-12-02] balance | Zoufalý žold zaútočí za 6

- 132 Zoufalý žold: útok 5 → 6 (cards.json, cs/en, `CardPresentation.kt`, deckbuilder, `server/game/cards.js`). Zahození zůstává útok +3. Server je potřeba nasadit.

## [2026-12-02] art | Nová Bašta

- `art_basta`: místo zelenošedé věže v bouři mohutná kruhová bašta z pískovce předsunutá z hradeb, nahoře zedníci s jeřábem a lešením, teplé odpolední světlo (dávka `tools/art_batches/basta.json`, varianta 5 z 6, reflektor). Přehled `design/art_review/basta.png`.

## [2026-12-02] ui | Typografie popisů karet

- `parseCardDesc` volá nové `glueNumbers` (GameCardView.kt): mezery kolem číslovek a za jednopísmennými předložkami/spojkami (v, s, z, k, o, u, a, i) se nahradí pevnou mezerou, takže číslo nezůstane na konci řádku („1 kartu", „za 6", „útok +3"). Platí pro všechny karty, Rozhodnutí i herní log. Test `GlueNumbersTest`.

## [2026-12-02] balance | Chaotický štít hradby +17

- C07 Chaotický štít: hradby 16 → 17 (cards.json, cs/en, `CardPresentation.kt`, deckbuilder, `server/game/cards.js`). Server je potřeba nasadit.

## [2026-12-02] balance | Obléhání zaútočí za 14

- 079 Obléhání: útok 13 → 14 (cards.json, cs/en, `CardPresentation.kt`, deckbuilder, `server/game/cards.js`). Server je potřeba nasadit.

## [2026-12-02] art | Lámač bran – okamžik průrazu

- `art_lamac_bran`: starý vypadal, jako by brána měla díru už postavenou. Nový zachycuje okamžik nárazu – okovaná hlavice beranidla právě prorazila dubovou bránu, prkna praskají, letí třísky a jiskry, oranžové světlo proniká trhlinou (dávka `tools/art_batches/lamac_bran.json`, varianta 3 z 6, reflektor). Přehled `design/art_review/lamac_bran.png`.

## [2026-12-02] balance | Prastarý kolos hradby +15

- 140 Prastarý kolos: hradby 20 → 15, hrad +10 a zamíchání Probuzení kolosu beze změny (cards.json, cs/en, `CardPresentation.kt`, deckbuilder, `server/game/cards.js`). Server je potřeba nasadit.

## [2026-12-02] ui | Průlom ukazuje ✓/✗

- `cardConditionMet` dostal `oppWallHp`: u karty s `Breakthrough` vrací, zda součet `AttackPlayer` přeroste hradby soupeře (útok projde na hrad → lízne a [Combo]). Hradby soupeře se předávají z `ArenaHand` a `HandPanel` (offline, online, replay). Test `BreakthroughConditionTest`.

## [2026-12-02] ui | Daň z chaosu – epičtější střela

- C44 má vlastní `chaosTax()` (dřív sdílený `dart(2.0)` s C45): nad vlastním hradem se 0,45 s nabíjí ohnivý vír chaosu s kroužícími jiskrami, pak vyletí velká kometa s bleskovým kopím a žhavou stopou, dopad v 0,95 s = výbuch, 7 výbojů, 50 jisker, rázový prstenec, opálení. Žhavé úlomky se pak obloukem vrátí do vlastního hradu (krádež, `onHeal` v 1,05 s). Zvukový cue posunut na `cue(0.95, 0.73)`, aby dopad seděl se zvukem.

## [2026-12-02] ui | Archmág zlevní karty i vizuálně

- Po úderu hole (`archmage`) běží nad rukou hrajícího `magicDiscount(1.25)` (BattleFxEffects3.kt): modré koule letí na každou kartu, karta se rozzáří modrým výbojem po obvodu (tónované `I.bolt`) a do rohu s cenou se vtiskne ikona magie (`I.icons[0]`). Obdoba Kletby cen v modrém.
- BattleFxOverlay: `HAND_TOO` (128 kreslí i nad ruku přes `hi`), `OWN_HAND_FX` (120, 128 míří na vlastní ruku). BattleFx: `hexSource`/`freshHex()` – místa karet se čtou až ve chvíli zlevnění, aby se zahrnuly i 3 právě líznuté karty.

## [2026-12-02] release | v0.10.4

- versionCode 35, versionName 0.10.4, CHANGELOG. Server je potřeba nasadit (balanc 132, 145, 079, C07, 140).

## [2026-12-02] fix | Archmág – zlevnění až po dolíznutí

- `magicDiscount(delay, draws)` (BattleFxEffects3.kt) už nespouští zlevnění pevně po 1,25 s: v `cust` sleduje `freshHex()` a pustí `discountHand()` až když počet karet v ruce dosáhne výchozí + líznuté (součet `DrawCard` z karty) a 0,3 s se nemění; pojistka 4 s (přelíznutí při plné ruce). Dřív efekt doběhl dřív, než karty doletěly (líz po 0,5 s + let), a očaroval jen původní karty.

## [2026-12-02] fix | Daň z chaosu – bez krádeže při nesplněné podmínce

- `FxRun.selfGain` (BattleFx.kt) = o kolik přibyl hrad hrajícího (nastavuje `BattleFxOverlay` před `begin`). `chaosTax()` si ho přečte na začátku (`steal`); když je 0 (hráč nemá víc chaosu než soupeř), vynechá žhavé úlomky letící do vlastního hradu i záblesk na něm.

## [2026-12-02] design | Návrh UI pro trvající efekty (enchant)

- `design/ui_redesign/enchant/`: A) položené karty u hradu (3 sloty, v kouli zbývající kola), B) odznaky pod panelem karet s popisem po klepnutí, C) aura na hradu + odznaky. Přehled `prehled.png`, skript `ench.py` (kreslí do snímku bojiště). Zatím jen návrh, mechanika trvajících efektů neexistuje.

## [2026-12-02] art | dávka krvavy_pakt (tools/art_batch.py)

- Krvavý pakt: Macro close-up of a curved ritual dagger stuck point-first into the dark stone battlement of a castle tower, a cut human palm pressed flat on the stone beside i… (krea, varianta 2, seed 1011509522224) + reflektor.
- 512×512 do `res/drawable`, miniatury `server/art/*.webp` 80×112, `artScale = 0.80f` bez posunů ořezu.

## [2026-12-02] card | C48 Krvavý pakt

- 0 chaosu, obyčejná, [Combo]: vlastní hrad −4, chaos +4, lízni 1 kartu (`bc(-4), ar('CHAOS',4), dc(1)`). Zapsáno v cards.js, cards.json, CardPresentation.kt, cs/en.json; přegenerováno card_data, deckbuilder, sim DB.
- Animace `bloodPact()` (BattleFxEffects5.kt): nad vlastním hradem krvavý kruh run, krvavý meč (`I.mecK`) se šikmo ze strany bojiště zabodne do hradu, krev vystříkne a v ohni se změní v jiskry chaosu. `env()` v BattleFxEffects3.kt je teď `internal`. Zvuk `krvavy_pakt.wav` (`tools/zvuk_karty_0105.py`, Stable Audio + fxs krev/ohen/temny), cue 0,70 s.
- Simulace (4000 her, ±1,6): supernáhodný −1,5 (při ceně 1: −2,6), balanced −8. Sim podceňuje líznutí (Průzkumník −3,5) a bez líznutí vychází karta na 0. Karta je palivo pro chaos/nízký hrad, v náhodných módech sama nic nevyhrává.
- Archmág: čekání na líznuté karty teď počítá s velikostí ruky hned po zahrání (`Hold.handAtPlay`, z `res[18/19]` v `observe`), protože při startu efektu už mohla být část karet líznutá; navíc pojistka „0,9 s beze změny“. Ověřeno v emulátoru: zlevní všechny 4 karty.

## [2026-12-02] art | dávka nove_0105 (tools/art_batch.py)

- Živá hradba: Wide low-angle shot of a fortress curtain wall coming alive: its massive stone blocks tear loose from the battlements and hurl forward as a crashing avalanche o… (krea, varianta 2, seed 152651219835) + reflektor.
- Nekromant: Medium shot of one gaunt necromancer in tattered black robes standing in a stone crypt, raising a staff topped with a skull; from a heap of torn discarded cards… (krea, varianta 1, seed 267872335820) + reflektor.
- Kámen mudrců: Extreme macro close-up of the philosopher's stone: a glowing blood-red faceted crystal resting in a small brass alchemical cradle on an alchemist's table; aroun… (krea, varianta 2, seed 712391480136) + reflektor.
- Hydra: Dramatic full shot of a huge multi-headed swamp hydra with five serpent heads and dark green scales rising from a misty marsh at dusk; one neck freshly severed … (krea, varianta 2, seed 704333097188) + reflektor.
- Neprůrazná magie: A lone medieval castle tower enclosed in a shimmering translucent dome of arcane force with glowing hexagonal runes on the barrier; burning arrows and catapult … (krea, varianta 2, seed 40394808520) + reflektor.
- 512×512 do `res/drawable`, miniatury `server/art/*.webp` 80×112, `artScale = 0.80f` bez posunů ořezu.

## [2026-12-02] art | dávka nove_0105 (tools/art_batch.py)

- Hlava hydry: Macro side view of a single hydra serpent head striking forward out of swamp fog, fangs bared, venom dripping, glistening dark green scales, yellow slit eye, re… (krea, varianta 3, seed 545526114140) + reflektor.
- 512×512 do `res/drawable`, miniatury `server/art/*.webp` 80×112, `artScale = 0.80f` bez posunů ořezu.

## [2026-12-02] art | dávka nove_0105 (tools/art_batch.py)

- Hydra: Dramatic full shot of a huge hydra: a heavy four-legged reptilian dragon-like beast with a massive scaled body and five long necks, each ending in a horned drag… (krea, varianta 1, seed 301954240858) + reflektor.
- Hlava hydry: Close-up of a single horned dragon-like hydra head on a thick scaled neck lunging forward with jaws wide open, rows of fangs, frilled crest and spiky horns, dri… (krea, varianta 3, seed 389534634858) + reflektor.
- 512×512 do `res/drawable`, miniatury `server/art/*.webp` 80×112, `artScale = 0.80f` bez posunů ořezu.

## [2026-12-02] card | Šest nových karet, aury, zákaz v supernáhodném

- Krvavý pakt cena 1 chaos (uživatel).
- `151` Živá hradba (7 kamene, legendární): `WallStrike`; zahození `ResourcePerWall(STONES,5)`. `152` Nekromant (10 magie, epická): `AttackPerDiscard`. `153` Kámen mudrců (2 magie, vzácná, combo): `DecisionConvertResource`. `154` Hydra (6 útoku, epická): útok 15, zahození `ad('155',3)`. `155` Hlava hydry (2 útoku, combo, útok 8, placeholder jen ze zahození Hydry). `156` Neprůrazná magie (5 magie, epická, bez comba): `Ward(1)`.
- Nový systém aur – [[mechanics/auras]]: `Aura`, `MAX_AURAS=3`, odpočet v `generateResources`, ward clamp v `applyEffects` (klient i server), stav přes online, uložená bitva. UI: `AuraUi.kt` (`AuraBadges`, `Modifier.wardDome`).
- Supernáhodný mód: `SUPER_RANDOM_BANNED = {"152"}` (DeckGenerator.kt + cards.js `buildDeckCore(..., banned)`). Seznam pro další moc silné karty.
- Animace: `livingWall()`, `necro()`, `wardRise()`, `hydraBite()` (BattleFxEffects5), `transmute()` (BattleFxEffects3), Hydra = `dragon(3)` (zelený jedovatý drak). Zvuky `tools/zvuk_karty_0105.py`. Arty dávka `nove_0105.json` (Hydra i hlava jako dračí bestie, ne had), přehled `design/art_review/nove_0105_prehled.png`.
- Deckbuilder.html a regen_sim_db znají nové efekty (WS, APD, WRD, DCV, RPW). Testy `NewEffects0105Test` (8), serverový skript ověřil dvoukrokovou přeměnu, ward proti Hydře, Živou hradbu, Nekromanta a zákaz v supernáhodném balíčku. Emulátor: všechny animace, dialog Přeměny (2 kroky), kupole + odznak, AI Hydra pod wardem nic neubrala.
- Simulace (4000 her, ±1,6, super / balanced): Pakt −2,2 / −9,0; Živá hradba +1,9 / +2,4; Nekromant +21 / +16; Kámen mudrců +2,3 / +2,5; Hydra +12 / +30; Neprůrazná −2,7 / −2,1; Démon +21 / +19. Hydra v balanced vychází +30 i s útokem 1 nebo bez hlav → podezřelá interakce se zahozením v simulaci, neověřeno.
- Pozor online: starý klient nezná karty 151–156 ani rozhodnutí `DecisionConvertResource` (zasekl by se). Zvážit PROTOCOL_VERSION.

## [2026-12-02] sim | Revize hodnocení karet v simulaci

- Zjištěno: všechny dřívější pokusy s ručně upraveným `cards.json` byly neplatné – `syncCards` ho při buildu přegeneruje z cards.js (Hydra „nezávislá na hlavách“, varianty Krvavého paktu přes JSON). Platné byly jen varianty zadané ve specifikaci.
- EngineSimulation: sloupec *tempo* (limit kol, `ENGINE_SIM_TEMPO`/`ENGINE_SIM_ROUNDS`), statistika konců her, `ENGINE_SIM_OVERRIDE` pro další karty, efekty při zahození ve specifikaci (`Z…`), nové kódy (DC, WS, APD, WRD, DCV, RPS, SCA), test `randomModeDiag`.
- Výsledek (balanced, 3000 her, ±1,8, celá hra / tempo): Pakt −9,9/−1,6; Živá hradba +3,1/+4,0; Nekromant +15,5/+0,3; Kámen mudrců +0,9/+2,6; Hydra +30,0/+7,5 (bez hlav +19, 2 hlavy +23 v celé hře); Neprůrazná −2,0/−2,0; Ogr +13,1/+9,3; Démon +19,0/+3,8; Průzkumník −2,7/+2,6.
- Nekromant a Živá hradba ukazují v ruce aktuální poškození v závorce (`CardPreview`, `cardPreviewInput` v GameCardView.kt, stav nastavuje GameScreen / OnlineGameScreen).

## [2026-12-02] fix | Archmág – efekt i na líznuté karty (skutečná příčina), větší odznak aury

- Příčina: `Hold.victimHand` si v `observe` uložil HODNOTU lambdy `myHand`/`oppHand` z okamžiku zahrání, ta drží starý seznam karet v ruce – `freshHex()` pak pořád vracel 2 karty. Teď `{ myHand() }` (čte vlastnost při každém volání). Ověřeno v emulátoru: počet karet 2→5, zlevnění zasáhne všech 5.
- Odznak aury (AuraUi.kt) 44 dp místo 30, číslo kol ve 19dp kroužku vycentrované (bez písmového odsazení, LineHeightStyle Center/Trim.Both).

## [2026-12-02] wiki | Katalog karet

- `tools/card_catalog.js` → `wiki/cards/catalog.md`: všech 212 karet podle suroviny a ceny (rarita, combo, český popis, hrubé body) + medián bodů za 1 surovinu a čisté efekty podle ceny. Přegenerovat po každé změně karet.
- wiki/CLAUDE.md: opravena zastaralá poznámka (cards.json se při buildu generuje z cards.js) a přidáno pravidlo porovnat návrh s katalogem.

## [2026-12-02] art | dávka aury_0212 (tools/art_batch.py)

- Cech stavitelů: Bird's-eye view looking straight down into a busy medieval stonemasons' yard beside a half-built fortress wall: wooden cranes with treadwheels hoisting cut ston… (krea, varianta 2, seed 463466293802) + reflektor.
- Polní tábor: Wide twilight panorama of a military field camp on a hill facing an enemy castle in the distance: rows of striped canvas tents, banners on poles, glowing campfi… (krea, varianta 1, seed 329799410358) + reflektor.
- Krvavý měsíc: A huge blood-red full moon filling half the night sky above a jagged black mountain ridge; crimson moonlight floods a battlefield below where countless raised s… (krea, varianta 2, seed 222079297704) + reflektor.
- Mor: Close-up of a rotting castle gate and walls consumed by plague: crumbling mossy stones oozing sickly green slime, swarms of rats pouring out of cracks, a black … (krea, varianta 1, seed 594093772718) + reflektor.
- 512×512 do `res/drawable`, miniatury `server/art/*.webp` 80×112, `artScale = 0.80f` bez posunů ořezu.

## [2026-12-02] ingest | Karty s trvajícím efektem: Cech stavitelů, Polní tábor, Krvavý měsíc, Mor; Kámen mudrců legendární

- Nový efekt `AddAura(kind, turns, amount, onOpponent)` (CardEffect, CardRepository, GameLogic, engine.js, cards.js helper `aura()`), `Aura.amount`, tiky na začátku tahu `generateResources()` → `applyAuraTicks()` (klient GameViewModel, server `_advanceTurn`, EngineSimulation). Krvavý měsíc přičítá `attackBonus` ke všem útokům na hráče. Podrobně [[mechanics/auras]].
- `"157"` Cech stavitelů (4 kámen, R): 3 tahy hradby +8. `"158"` Polní tábor (4 útok, R): zaútočí za 5, 2 tahy zaútočí za 5. `"C49"` Krvavý měsíc (4 chaos, E): zaútočí za 8, tento + 2 tahy útoky +3. `"C50"` Mor (4 chaos, R): hrad −5, soupeřovy 3 tahy hrad −3.
- Kámen mudrců `"153"`: rarita LEGENDARY, z popisu odstraněno „(1:1)“.
- Simulace (balanced, 3000 her, ±1,8, celá hra / tempo): Cech (+6) +2,8/+6,3, (+7) +4,9/+6,1, (+8) +4,4/+10,9 vs Kamenný val +5,1/+9,2 → +8. Tábor +21,4/+13,9 vs Silný úder +17,6/+11,2. Měsíc (útok 6) +8,4/+6,4, (útok 8) +15,3/+10,2 vs Chaotický štít +4,8/+13,0 → útok 8. Mor +33,7/+20,9 vs Daň z chaosu +28,9/+20,8.
- Arty dávka `aury_0212`, zvuky `tools/zvuk_karty_aury.py` (Stable Audio vrstvy v design/zvuky_dalsi/karty_aury), animace přes existující efekty (blueprint, horn+volley, warcry, poison). Odznaky aur v AuraUi.kt, logy tiků, deckbuilder.html (popis + zjednodušená simulace `AUR`), regen_sim_db. Testy `AuraCardsTest` (5).
- Pozor online: starší klient nezná `AddAura` → karty bez efektu v popisu, server je ale vyhodnotí správně.

## [2026-12-02] art | dávka ocista_0212 (tools/art_batch.py)

- Očista: Macro close-up of a silver ritual bowl filled with glowing clear water on a weathered stone altar; above it a cracked black rune tablet crumbles into drifting m… (krea, varianta 1, seed 404899460853) + reflektor.
- 512×512 do `res/drawable`, miniatury `server/art/*.webp` 80×112, `artScale = 0.80f` bez posunů ořezu.

## [2026-12-02] ingest | Keyword Aura (N), tiky s animací, Očista, Průzkumník ruší aury, nová Hydra, kratší texty, deckbuilder ukazuje vytvářené karty

- Keyword „Aura (N)“: texty Cechu („Aura (3): hradby +8“), Polního tábora, Krvavého měsíce a Moru zkráceny; vysvětlení v popupu odznaku (`auraKeyword`). Krvavý měsíc sjednocen s ostatními: aura (2) se spouští na začátku tahu a dává útokům v tom tahu +3 (`PlayerState.attackBonusTurn`, server `state.attackBonusTurn`); cards.js `aura('BLOOD_MOON',2,3)`.
- Animace tiků aur (BattleFxEffects6.kt: `masonsTick`, `campTick`, `moonTick`, `plagueTick`) přes `BattleFxHost.auraTicks()` a počítadlo `auraTickSeq`/`lastAuraTick` (klient i server → online). Ověřeno na emulátoru (Pixel_6, 4 GB; s 2 GB hra efekty vypíná jako slabé zařízení a demo zabil low-memory killer).
- Hydra `"154"`: nová vlastní animace `hydraNecks()` – bažinatá tůň před cílem, tři šupinaté krky (kreslené, ne sprite draka) postupně koušou do stavby; cue zvuku 0,89 s.
- Průzkumník `"D01"`: navíc `DispelRandomAura` (zruší soupeři náhodnou auru, ne kletbu). Nová karta Očista `"159"` (2 magie, R): `DecisionDispelAura` – vyber auru v overlayi Rozhodnutí; zahození magie +2. Art dávka `ocista_0212` (varianta 1), zvuk `ocista.wav`, animace `cleanse()`. Klient (GameViewModel, AI `bestDispel`, AiEngine), online (OnlineLobbyViewModel), server (engine.js, GameSession.js), deckbuilder.html, regen_sim_db.
- Kratší texty: Vize („**Rozhodnutí:** vezmi 1 ze 4 horních karet balíčku, zlevni ji o 2.“), Živá hradba („Zaútočí za své hradby, ty padnou na 0. | **Zahození:** kámen +1 za 5 hradeb.“).
- Chrám `"060"`: hrad +18, **kámen +2**.
- Deckbuilder (DeckBuilderScreen.kt): v náhledu karty vlevo menší náhledy karet, které karta vytváří (`AddCardsToDeck`/`AddToOpponentDeck`, i v zahození a podmínkách), max 2 pod sebou.
- Testy `AuraCardsTest` (7).

## [2026-12-02] release | v0.10.5

- versionCode 36, versionName 0.10.5; CHANGELOG [Nevydáno] → [0.10.5]. Obsah: aury (Neprůrazná magie, Cech stavitelů, Polní tábor, Krvavý měsíc, Mor, keyword Aura (N), tiky s animací, Očista, Průzkumník ruší aury), Krvavý pakt, Živá hradba, Nekromant, Kámen mudrců (legendární), Hydra + Hlava hydry (vlastní animace), katalog karet, revize simulace. PROTOCOL_VERSION beze změny (rozhodnutí 2026-09-26) – starší klienti neznají nová Rozhodnutí (Kámen mudrců, Očista) → doporučeno aktualizovat klienta i server současně.

## [2026-12-03] ingest | Keyword Aura (N) tučně

- Texty Cechu stavitelů, Polního tábora, Krvavého měsíce a Moru: `**Aura (N):**` tučně jako `**Zahození:**`/`**Rozhodnutí:**` (cs/en.json, CardPresentation.kt, deckbuilder.html). Popup odznaku aury (`AuraUi.kt`) vykresluje `auraKeyword` přes `parseCardDesc`.

## [2026-12-03] ui | Hydra se sprity z ComfyUI, Archmág bez ikony magie

- Hydra `"154"` (`hydraNecks()`, BattleFxEffects6.kt): místo kreslených čar tři malované krky – sprity `fx_hydra1..3` (drawable-nodpi, 420 px, spodek krku vybledne). ComfyUI krea + styl darkmage, `comfy_variants` → varianty 1, 3, 4 → `comfy_remove_bg`; zdroje v `Pictures/Generated/fx/hydra`. Krk se otáčí kolem paty v tůni, pod hladinou se sprite ořízne (clipRect); při kousnutí se natočí a natáhne (max 1,45×) k bodu zásahu, pata zůstává v tůni. Krky odstíněné (zadní tmavší). Cue zvuku 0,97 s. Ověřeno na emulátoru.
- Archmág `"128"` (`discountHand`, BattleFxEffects3.kt): odebrána ikona magie, která naskakovala v rohu zlevněných karet.

## [2026-12-03] art | dávka aury2_0312 (tools/art_batch.py)

- Strážní oheň: Macro close-up of a burning iron signal brazier standing on a castle battlement at night, bright sparks rising, stone merlons, distant watchtower with another f… (krea, varianta 2, seed 478554052797) + reflektor.
- Kovárna: Low angle close shot inside a blacksmith forge: a red-hot sword blade lying on a black iron anvil, glowing coals in the hearth behind, hammer and tongs resting … (krea, varianta 1, seed 408424794034) + reflektor.
- Hvězdná observatoř: View from below inside an observatory dome: a large ornate brass telescope pointing up through an open slit full of stars, a celestial star map with constellati… (krea, varianta 2, seed 203662225849) + reflektor.
- Propadlina: Wide shot of a fortified stone wall collapsing into a huge glowing crack opening in the ground, chunks of masonry falling into the chasm, red and violet light p… (krea, varianta 1, seed 122273781912) + reflektor.
- Ochromení: Close-up of a sword stabbed into a stone, its blade wrapped tightly in rusty iron chains engraved with glowing blue runes, cold mist around, frost on the stone.… (krea, varianta 3, seed 593217386647) + reflektor.
- Válečná rada: Top-down view of a war council table: an old parchment map of a fortress and valley, carved wooden army figurines and banners, a dagger stuck into the map, a bu… (krea, varianta 2, seed 925391231165) + reflektor.
- Kronikář věků: Macro shot of an old feather quill hovering above an ancient open chronicle book, glowing pages tearing free and swirling upward in a spiral, dusty library shel… (krea, varianta 2, seed 928327466961) + reflektor.
- 512×512 do `res/drawable`, miniatury `server/art/*.webp` 80×112, `artScale = 0.80f` bez posunů ořezu.

## [2026-12-03] art | dávka hydra3_0312 (tools/art_batch.py)

- Hydra: A hydra with exactly three heads rising out of a dark misty swamp, three long scaly serpent necks from one massive body, each head distinct: the left head roari… (krea, varianta 2, seed 392564944980) + reflektor.
- 512×512 do `res/drawable`, miniatury `server/art/*.webp` 80×112, `artScale = 0.80f` bez posunů ořezu.

## [2026-12-03] ingest | 7 nových karet (5 aur + 2 rozhodnutí), rozpad odznaku aury, Hydra se třemi hlavami

- Karty (cards.js, CardPresentation.kt, cs/en.json, deckbuilder, sim DB, katalog): Strážní oheň `"160"` (3 kámen, C: hrad +2, Aura (2): hrad +3), Kovárna `"161"` (2 útok, C: Aura (3): útok +3), Hvězdná observatoř `"162"` (3 magie, R: Aura (3): lízni 1), Propadlina `"C51"` (4 chaos, R: hrad −6, Aura (3): soupeřovy hradby −6), Ochromení `"163"` (3 magie, R: Aura (2): soupeřovy útoky −3), Válečná rada `"164"` (3 útok, R, combo: Rozhodnutí 6 útok / hradby +8 / útok +5), Kronikář věků `"165"` (3 magie, R: Rozhodnutí – karta z odhazovacího balíčku, 2 kopie do balíčku). Strážní oheň dle uživatele s hradem místo hradeb, Kronikář za 3.
- Nové aury v PlayerState/engine.js (`TICK_AURAS`, `CURSE_AURAS` + SINKHOLE/CRIPPLE, `AURA_SOURCE`, `auraExtraDraw`), tiky v `applyAuraTicks` (bonusy k útokům napřed). Útoky na hráče ořezané na ≥ 0 (klient i server). Nové efekty `DecisionChooseEffect` (`effectOptionCards`, `bestEffectOption`) a `DecisionDiscardCopies` (`shuffleCopiesIntoDeck`, `bestChronicle`) – klient offline i online, server (`_buildDecisionOptions`, `_resolveDecision`, `copies` v DECISION_REQUEST), AI, EngineSimulation (+ Očista, + líz z observatoře, spec kódy BNF/FRG/OBS/SNK/CRP).
- Simulace (balanced, 3000 her, celá hra / tempo, ±1,8): Strážní oheň hrad+2 vs Renovace +3,1/+0,4 (hrad+3 bylo +5,8/+4,2); Kovárna vs Zoufalý žold −1,1/−2,6; Observatoř za 3 vs Kronika −12,5/−2,8 (za 4: −11,3/−5,2; líz vychází v „celé hře“ záporně); Propadlina za 4 vs Mor −14,0/−2,9 (za 5: −16,4/−6,5); Ochromení vs Kletba cen −3,0/+0,3; Válečná rada vs Alchymistova volba +3,4/+0,9; Kronikář vs Vzpomínka +5,6/−2,5.
- Animace: zahrání – oheň `aegis` + plameny, Kovárna `forge()` (kladivo), Observatoř `observatory()` (dalekohled, hvězda do ruky), Ochromení `cripple()` (spoutaný meč, runy nad soupeřem), Propadlina `quake()`, Válečná rada `horn()`, Kronikář `memory()`; tiky viz [[mechanics/auras]]. Arty dávka `aury2_0312` (2,1,2,1,3,2,2), zvuky `tools/zvuk_karty_aury2.py`. Barvy odznaků v AuraUi.
- Rozpad odznaku aury při zrušení i vypršení (`AuraBadgeVanish`).
- Hydra `"154"`: nový art se třemi hlavami (dávka `hydra3_0312`, varianta 2) – sedí ke třem krkům v animaci a 3 Hlavám hydry při zahození.
- Ověřeno na emulátoru (demo): okno Válečné rady (3 volby s artem), Kronikáře, Očista zruší auru s rozpadem odznaku, tiky Propadliny (−6 hradby) a Ochromení (Hydra AI 15 → 12, Rychlý útok 6 → 3), odznaky aur obou stran. Testy `AuraCards2Test` (7).

## [2026-12-03] ui | Aura „0“ – Krvavý měsíc a Ochromení viditelné do konce tahu

- `LINGER_AURAS` (PlayerState.kt, engine.js): po posledním tiku zůstanou s 0 kol, smaže je `expireAuras()` na začátku tahu soupeře (GameViewModel, GameSession `_advanceTurn`, EngineSimulation). Odznak „0“ ztlumený, popup `auraThisTurn`, Očista `auraYoursNow`; zrušení aury, která v tomto tahu tikla, vrátí bonus (`undoTurnBonus` klient i server). Testy v `AuraCards2Test` (+2).

## [2026-12-03] art | dávka hydra3b_0312 (tools/art_batch.py)

- Hydra: A hydra monster standing on the muddy bank of a dark swamp, full body clearly visible: ONE single massive bulky reptilian body like a heavy crocodile-dinosaur, … (krea, varianta 2, seed 206385870281) + reflektor.
- 512×512 do `res/drawable`, miniatury `server/art/*.webp` 80×112, `artScale = 0.80f` bez posunů ořezu.
- [2026-12-03] art | Hydra `"154"` znovu: jedno tělo (4 nohy, ocas) a 3 krky z ramen (dávka `hydra3b_0312`, varianta 2) – předchozí art `hydra3_0312` vypadal jako 3 hadi.
- [2026-12-03] karta | Živá hradba `"151"`: text „Spotřebuje všechny hradby a zaútočí s nimi.“; zahození místo `ResourcePerWall` (kámen +1 za 5 hradeb) nově `BuildWall(-8)` – „tvé hradby −8“ (zahození má hráče stát, ne poškodit soupeře).
- [2026-12-03] text | Válečný zápal `"125"`: „každá karta **ÚTOK** přidá 2 chaosu“ (bez „zahraná“) – text se nevešel na kartu.
- [2026-12-03] text | Náhlá smrt `"101"`: „Poškodí hrad −X/2.“ na novém řádku (cs i en).
- [2026-12-03] ui | Tiky aur postupně v pořadí vzniku (`runAuraTicksSeq`, `applyAuraBonuses`/`applyAuraTick` v GameLogic.kt; online animace po 1 s v `BattleFxHost.auraTicks`).

## [2026-12-03] release | v0.10.6

- versionCode 37, versionName 0.10.6; CHANGELOG [Nevydáno] → [0.10.6]. Obsah: 7 nových karet (Strážní oheň, Kovárna, Hvězdná observatoř, Propadlina, Ochromení, Válečná rada, Kronikář věků), aura „0“, rozpad odznaku, postupné tiky, Hydra (art + animace se sprity), Živá hradba, texty, Archmág bez ikony. PROTOCOL_VERSION beze změny – nasadit server spolu s klientem.
- [2026-12-03] karta | Strážní oheň `"160"`: Aura (3) místo (2) – hrad +2, Aura (3): hrad +3. Sim (balanced, 3000, celá hra/tempo): vs Renovace +12,8/+7,8; bez okamžitého hradu +2 jen +2,7/−1,3.

- [2026-12-03] karta | Strážní oheň `"160"` podle uživatele: hrad +4, Aura (2): hrad +3.

## [2026-12-03] perf | Úsporné efekty místo vypnutí na slabých zařízeních

- Dřív: `BattleFxHost.enabled = cardEffects && !lowEnd` → na slabém zařízení (`isLowEndDevice`: 32bit, < 3 GB RAM nebo isLowRamDevice; např. tablet SM-T515) žádné efekty karet.
- Teď: efekty běží vždy (podle přepínače), `BattleFxHost.low` = úsporný režim: sprity v polovičním rozlišení (`FxArt.load(res, low)` – `inSampleSize = 2`, `Spr.k` drží logický rozměr, `G.part` počítá výřez v pixelech bitmapy; ~8 MB místo ~32 MB) a strop detailu `ql` 0,5 (`qlMax`). Nastavení → „Kvalita efektů“: Automaticky (úsporná na slabém zařízení) / Plná / Úsporná (`GameSettings.fxQuality`, pref `fx_quality`). Ostatní úspory slabého zařízení (stavy hradu bez částic, banner, tráva) zůstávají.
- Měření na tabletu SM-T515 (perf build, demo s 8 kartami, 48 s, gfxinfo/meminfo): bez efektů medián 25 ms / 90 % 40 ms, PSS ~168 MB; úsporné efekty 38 / 61 ms, PSS 184–201 MB, swap ~70 MB, bez pádu; plné efekty jen 846 vykreslených snímků (úsporné 2500), PSS až 219 MB, swap ~116 MB.
- [2026-12-03] perf | FPS na tabletu SM-T515 (perf build, demo partie, ~34 s, snímky za sekundu z gfxinfo): bez efektů průměr 55 fps (propady 32–47), úsporné efekty 51 fps (podruhé; poprvé 45), propady 16–40 při Hydře/salvě/Propadlině, plné efekty 48 fps s častějšími propady 21–36 a vyšší pamětí (swap). Bez pádu.

## [2026-12-03] ui | Aréna výchozí, tutoriál v Aréně, aury v tutoriálu

- Výchozí nastavení (GameSettings): rozložení Aréna, hraní tažením, ikonky stavu na kartě vlevo. Nastavení → „Bojiště“ (bez „test“). Uložená volba hráče zůstává.
- Tutoriál běží i v Aréně (dřív vždy klasické): `NewBattlefield`/`ArenaPlayerCorner` dostávají `tutorialTargets` (zlaté rámy hradů, zásob `glowAmounts`, dolů `glowMines`, odznaků aur `glowAuras`), `ArenaHand(tutorialCardBaseId)` – karta kroku svítí a tažení je v tutoriálu zapnuté vždy. Texty s variantou pro Arénu: `tutResourcesArena`, `tutMinesArena`, `tutPlayMobilizeDrag` (vytáhni nahoru), `tutDiscardMercDrag` (stáhni dolů). Destička tutoriálu vykresluje **tučné** (`parseCardDesc`).
- Aury v tutoriálu: ve 2. kole místo Palisády Strážní oheň (`tutPlayAura`), po tahu soupeře krok s tikem aury (`tutAuraTick`, cíl `TutTarget.AURAS`); hráč začíná s kamenem navíc (`TUTORIAL_EXTRA_STONES`). `TutorialScriptTest` počítá tiky aur. Odehráno celé na tabletu SM-T515 v Aréně až k výhře.
- 2026-12-03 — release v0.10.7 (versionCode 38): Aréna výchozí, tutoriál v Aréně s aurami, úsporné FX.
- 2026-12-03 — UI drobnosti: `OnlineVersusIntro` předělán do obsidián/bronz (`VersusIntroContent` oddělen od VM kvůli náhledu); `AuraDetail` v AuraUi.kt (štítek Aura/Kletba, kosočtverce kol); `LogEntry.CardEvent.note` (Očista – zrušená aura, Nekromant – poškození), server loguje totéž; okno odpojení soupeře s ikonou `icon_disconnect` (ComfyUI krea, věštecká koule); světlejší podtitulek výsledku online; `GameViewModel.playerTurnBanner` + `TURN_BANNER_LEAD_MS` – banner „Tvůj tah“ před tiky aur (online `BattleFxHost.onlineTurnLead` odloží vlastní tiky o 1 s); `BattleFxHost.shownRes` – suroviny se v Aréně přičítají po dopadu žetonů (`gain`/`drain` callback `onLand`), letící ±N se sčítá.
- 2026-12-03 — fix: krádež surovin (`CardEffect.StealResource`) se drží v `shownRes` jako zisk/ztráta – `Hold.steal`, `FxRun.onSteal` volaný z `orb()` při vzletu (oběť −1) a dopadu (zloděj +1), uvolnění v `release(h)`. Ověřeno na tabletu: postupný chaos u Krvavé oběti, detail aury (Mor, Kletba), banner „Tvůj tah“ před tikem aury.
- 2026-12-03 — `auraKeyword` „Aura (X)“ (cs/en/LanguagePack); overlay vlastního reconnectu v OnlineGameScreen předělán na `obsidianPanel` s ikonou `icon_conn_lost` (ComfyUI krea `icon_connlost_002_2`, rozlomený runový amulet s tyrkysovou nití) místo emoji 🔄.
- 2026-12-03 — online časovač: server `TURN_SECONDS` 45, `TIMEBANK_SECONDS` 60; nový tah `_startTurnTimerWhenReady` (turnPaused) čeká na akci `TURN_READY` od klienta (pojistka `TURN_READY_MAX_MS` 15 s, akce hráče ho spustí hned), pak pošle oběma `TURN_TIMER`. Klient: `OnlineGameState.turnPaused/readySupported`, `maybeSendReady` po `BattleFxClock.awaitIdle` + `TURN_BANNER_MS`, `lateTimer` pro TURN_TIMER, který předběhl frontu stavů; pozdržený stav (handover) ukazuje soupeřův čas zastavený a drží `auraTickSeq` (tiky aur až s mým tahem). `TURN_BANNER_MS` = 1520 (ArenaLayout); odklad aur offline i online = banner + 80 ms. Morph karty (Zrcadlo/Klon/Shapeshifter): náhled `xPreviewSuffix`/`cardPreviewInput`, `cardConditionMet` a `necroNote` berou efekty z `fxSource()`; server loguje poškození Nekromanta i přes Zrcadlo/Klon. Release v0.10.8 (versionCode 39).

## [2026-12-04] ui | Hydra jako jeden tvor, Berserk se 2 seky

- Hydra `"154"` (`hydraNecks()`, BattleFxEffects6.kt): art má jedno tělo se třemi krky, animace ale ukazovala tři samostatné hady z tůně. Nově se z tůně vynoří jeden šupinatý tvor – sprite těla `fx_hydra_telo` (drawable-nodpi, 640 px, Krea + styl darkmage `comfy_variants` varianta 1, BiRefNet, okraje vyblednou do vody) – a tři krky `fx_hydra1..3` vyrůstají těsně vedle sebe z jeho ramen (tělo se kreslí přes paty krků). Vynořuje se celý najednou se šplíchanci, při každém kousnutí se tělo pohne dopředu, pata krku zůstává u těla (posun max 18 %). Časování kousnutí i zásahů beze změny (cue 0,97 s).
- Berserk `"024"`: 2 seky drápy místo 3 (0 s a 0,32 s), zvuky seků v 0,6 a 0,92 s.

## [2026-12-04] ui | Tutoriál: chaos, +X, hromádka karet a log

- `tutResources`/`tutResourcesArena` (cs, en, LanguagePack): mezi surovinami chyběl chaos.
- `tutMinesArena`: „+N" → „+X".
- Nový krok `tutPileLog` (Info, po `tutOpponentCombo`): zahrané a zahozené karty uprostřed bojiště jdou tažením vrchní karty do strany rozevřít, celá historie je v logu (LOG vlevo dole).
- Tutoriál: soupeř v posledním tahu místo Zoufalého žoldu (`"132"`) vystaví Zemní val (`"033"`, 2 kameny, při hradbách <8 hradby +11; strop soupeře je 5) – finále „Ohnivá koule míří přímo na hrad, hradby ji nezastaví" teď dává smysl, protože hradby stojí. `TutorialScriptTest` prošel (konec: soupeř hrad −5, hradby 5).

## [2026-12-04] ingest | Archetypy Nekromant a Aury – 9 nových karet, šablony balíčků

- Karty (cards.js + ručně cards.json, cs/en, CardPresentation, deckbuilder.html, server card_data.json): Kostlivec `"166"` (1 útok, vkládaná, Zaútočí za 4, Combo), Vyvolání nemrtvých `"167"` (3 magie, R: 3 Kostlivci do ruky, zahození: 2 do balíčku), Nemrtvá legie `"168"` (5 magie, E: Aura (3) zaútočí za 3 + 1 Kostlivec do balíčku), Kostěný drak `"169"` (8 útok, E: zaútočí za 10 + 1 za každé 2 karty v odhazovacím balíčku, zahození: 2 Kostlivci do balíčku), Kniha zaklínadel `"170"` (3 magie, R, combo: Rozhodnutí 1 ze 4 karet s aurou −2), Svatyně `"171"` (3 magie, C: Aura (3) magie +3), Kamenická huť `"172"` (3 kámen, C: Aura (3) kámen +3), Věčný plamen `"173"` (2 magie, R, combo: tvé aury +2 kola, zahození: náhodná aura), Oltář světla `"174"` (6 kámen, E: hrad +6, Aura (3) hrad +2, hradby +3).
- Nové efekty (klient CardEffect/CardRepository/GameLogic/AI, server engine.js/GameSession.js/cards.js): `AddCardsToHand`, `AttackPerDiscard(perCard, every, base)` (+ `damage()`, náhled v ruce, poznámka v logu), `ExtendAuras`, `RandomAura`, `DecisionChooseType` s typem `AURA`. Aury `LEGION`, `SHRINE`, `QUARRY`, `ALTAR` (tiky, `AURA_SOURCE`, odznaky AuraUi, logy `logAuraMagic/Stone/Legion/Altar`, AI `auraWorth` + skóre). Tik Legie potřebuje databázi karet: `applyAuraTicks`/`applyAuraTick` mají parametr `allCards` (výchozí `CardRepository.allCards`). Podrobně [[mechanics/auras]].
- Šablony `PRESET_DECKS`: „💀 Nekromant“ (Vyvolání, Legie, Drak, Nekromant, Vzpomínka, Kronikář, karty se zahozením, Upír, Mobilizace…) a „✨ Aury“ (Svatyně, Kamenická huť, Věčný plamen, Kniha, Oltář + Strážní oheň, Kovárna, Observatoř, Cech, Polní tábor, Neprůrazná magie, Ochromení, Silný úder, Ohnivá koule), lokalizace `presetNecro`/`presetAuras`. Hráči šablona dá jen vlastněné karty (jako ostatní šablony), nové karty padají z balíčků.
- Animace (BattleFxEffects3.kt): Kostlivec seknutí mečem, `raiseDead` (kostěná maska, duše do ruky), `legion` (přízračné vojsko z mlhy), Kostěný drak = `dragon(3)` (zelená varianta hlavy), `grimoire` (kniha, tři kruhy aur), `shrine` (modrý krystal), `quarry` (krumpáč), `eternalFlame` (zlatý plamen s prstenci), `altarLight` (sloup světla na hrad); tiky `legionTick`, `shrineTick`, `quarryTick`, `altarTick`. Cue zvuků 0,06 s.
- Arty dávka `tools/art_batches/archetypy_0412.json` (varianty 2,2,2,2,4,2,3,1,2), přehled `design/art_review/archetypy_0412.png`. Zvuky `tools/zvuk_karty_archetypy.py` (Stable Audio vrstvy v `design/zvuky_dalsi/karty_archetypy`, varianty v2 + fxs_*), poslechem neověřeno.
- Testy `ArchetypeCardsTest` (8). Node chybí: neproběhl `regen_card_data.js`/`regen_deckbuilder_cards.js` (doplněno ručně), `card_catalog.js` (katalog bez nových karet) ani `regen_sim_db.js` (EngineSimulation je nezná). Server je potřeba nasadit.
- Oprava: aura `"172"` se původně jmenovala Kamenolom a generátor artu a zvuku přepsal `art_kamenolom.png`, `server/art/art_kamenolom.webp` a `kamenolom.wav` základní karty Kamenolom `"014"`. Ty jsou vrácené z gitu; nová karta je **Kamenická huť** (en Stonemason's Lodge) se soubory `art_kamenicka_hut` / `kamenicka_hut.wav`.

- 2026-12-04 — debug build se jmenuje „Darkmage“ (dřív „Darkmage TEST“); balíček `.debug` zůstává.
- 2026-12-04 — balanc: Nemrtvá legie `"168"` aura LEGION amount 3 → 4, tik zamíchá 2 Kostlivce (`LEGION_SKELETONS` v PlayerState.kt a engine.js); cards.js, cards.json, cs/en, CardPresentation, deckbuilder.html, AI skóre, ArchetypeCardsTest.
- 2026-12-04 — balanc: Oltář světla `"174"` aura ALTAR amount 2 → 3 a hradby už +N místo +(N+1) → hrad +3, hradby +3 (engine.js, GameLogic, log, AI skóre, cards.js/json, cs/en, CardPresentation, deckbuilder.html, test).
- 2026-12-04 — šablony `PRESET_DECKS` „💀 Nekromant“ a „✨ Aury“ přestavěné podle simulace (`EngineSimulation.roundRobinOfPresets`, `ENGINE_SIM_EXTRA_DECK`, 200 her na dvojici, po buffu Legie a Oltáře):
  - Nekromant: původní 13,8 %; v2 (levné combo karty na plnění odhazovacího balíčku) 14,1 %; v3 (jádro 167×2, 168×2, 152×2, 169×1 + silné karty z Mágika: 137, 037, 132×3, 022, 026, 024, 003, 100, 076, 084, 087) **30,7 %** → použit; v4 (2× Drak + Vzpomínka místo Velké opravy) 23,3 %. Výhry hlavně Berserk/Ohnivá koule/Přímý zásah, archetyp sám je pomalý (Nekromant 10 magie).
  - Aury: původní 17,3 %; v2 (čisté aury + Polní tábor/Kovárna) 17,4 %; v3 (aury 160×3, 157, 174, 172, 173, 162×1 + stavitelské jádro AI Obránce: 037, 095×3, 042, 089, 122, 086, 087, 085, 139, 097) **70,6 %**, 96 % výher stavbou → použit.
- 2026-12-04 — nová karta Lich `"175"` (L, 7 magie): `ap(8)`, `ad('166',3)`, nový efekt `BoostCardAttack('166',4)` (`PlayerState.cardAttackBoost`, `Card.playEffects`, server `playEffects` + `cardAttackBoost` ve stavu hráče, uložení `cab` v RogueBattleState, AI skóre podle Kostlivců v ruce a balíčku). Zobrazení: `boostedDescription` nahradí první hodnotu útoku tučně, jen u mých karet v ruce (`CardPreview.boost/boostIds`). Kostlivec `"166"` už není placeholder (COMMON, 3 kopie). Art `art_lich` (krea, varianta 1 ze 4 + reflektor; ledově modrý lich s korunou, zdviženou rukou a třemi kostlivci, modrá místo zelené ostatních nekromantských karet), zvuk `lich.wav` (Stable Audio, varianta 1 ze 4), FX `legion()` + sek. Přegenerováno: deckbuilder.html, card_data.json, catalog.md. Test `lichShufflesAndBoostsSkeletons`.
- 2026-12-04 — Kostěný drak `"169"`: kratší popis (nevešel se na kartu) – „Zaútočí za 10 + polovinu odhazovacího balíčku. | **Zahození:** zamíchej 2 Kostlivce.“ (cs, en, CardPresentation, deckbuilder.html).
- 2026-12-04 — FX nekromantů: `raiseDead()` (Vyvolání nemrtvých `"167"`) přepsáno – tři místa před vlastním hradem, kameny a zelený kouř z rozervané země, sprite `fx_kostlivec` (krea, transparent, světlé kosti, 196×320) vyjíždí zpod linie země (clipRect na GY), pak `wisp` do ruky; maska pryč. Kostěný drak (`dragon(3)`): hlavy `fx_kostdrak_hlava/_tlama` (Qwen Edit z `fx_hlava`/`fx_tlama` – stejná póza a výřez, kostěná lebka, zelený plamen v oku a tlamě; BiRefNet, spodní a levý okraj rozplynutý) místo zeleného přebarvení. Na zařízení zatím neověřeno.
- 2026-12-04 — Kostěný drak `"169"` bez discardEffects (`ad('166',2)` pryč), popis jen „Zaútočí za 10 + polovinu odhazovacího balíčku.“ (náhled (N) přes `AttackPerDiscard.damage`). Nemrtvá legie: amount 5, `LEGION_SKELETONS` = 1 (klient i engine.js), log bez „2“. Odznak aury (`AuraBadge`): změna `turnsLeft` → letící `DeltaFloat` (+N/−N, teď `internal` v ArenaLayout.kt) u kroužku s počtem kol; odznaky v řadě klíčované `key(kind)`, aby stav nepřeskočil na jinou auru.
- 2026-12-04 — Lich jako trvalá aura: `aura('LICH',1,4)` místo `BoostCardAttack` (efekt zůstává pro další karty). `AURA_LICH`, `PERMANENT_AURAS` (generateResources ji nesnižuje, extendAuras/ExtendAuras ji vynechá), `PlayerState.attackBoostFor/attackBoosts` (trvalé + aura) → `playEffects` a náhled v ruce; server `PERMANENT_AURAS`, `playEffects` přičte aury LICH. AI: AddAura LICH skóre podle Kostlivců, `auraWorth` LICH = amount×4 (Očista ji ruší přednostně). UI: odznak ∞, detail „Trvalá – platí, dokud ji nikdo nezruší“, vysvětlivka trvalé aury (cs/en). Text: „Zaútočí za 8, zamíchá 3 **Kostlivce**. **Trvalá aura:** tvoji Kostlivci útočí o 4 víc.“ Test `lichShufflesAndBoostsSkeletonsWhileAuraLasts`.
- 2026-12-04 — oprava: posílený Kostlivec (aura Licha) se v odhazovacím balíčku ukazoval za 4 – `CardPreview.boostIds` offline = ruka + balíček + odhazovací balíček, online = všechny karty, které prošly mou rukou (`remember(gameId)`); soupeřovy karty zůstávají bez posílení.
- 2026-12-04 — popisy karet: `BasicText` s `autoSize = TextAutoSize.StepBased` (malá karta 7 → min 4,5 sp, max výška 34 dp; velká 16 → min 10 sp, 76 dp; výška řádku v em) v GameCardView (ruka, odhazovací balíček) i v DeckBuilderScreen místo `maxLines = 4` + „…“. Odhad podle zalomení ~20 znaků/řádek: 42 karet mělo 4+ řádky. Zkrácené texty: Lich „Zaútočí za 8, zamíchá 3 Kostlivce. **Aura (∞):** útok Kostlivců +4.“, Vyvolání nemrtvých, Živá hradba, Kronikář věků, Kostěný drak („+ ½ odhazovacího balíčku“). Ověřeno na tabletu v Tvorbě balíčku.
- 2026-12-04 — terminologie Kletba: Mor C50, Propadlina C51, Ochromení 163 → „**Kletba (X):**“ (cs/en, CardPresentation), Očista 159 „zruš 1 auru nebo kletbu“, nová vysvětlivka `curseKeyword` v detailu kletby. Kniha zaklínadel nenabízela jen aury – `isAuraCard` (klient) a `isAura` (server) teď vynechávají `AddAura.onOpponent`; test v ArchetypeCardsTest. Věčný plamen (RANDOM_AURAS) kletby neobsahoval.
- 2026-12-04 — Očista `"159"`: nový efekt `CleanseCurses` (cards.js `ccl()`) místo `DecisionDispelAura` – zruší všechny kletby na hrajícím; log `cleanseNote` (`logNoteCleanse`/`logNoteNoCurse`), server log „Očista: zrušené kletby …“; AI skóre podle `auraWorth` kleteb. Texty: Očista „Zruší všechny kletby na tobě.“, vysvětlivka kletby „Zruší ji Očista.“, trvalé aury „zrušit ji může soupeřův Průzkumník“. Průzkumník beze změny (soupeřova náhodná aura, ne kletby). `DecisionDispelAura` zůstává v kódu, žádná karta ho teď nemá. FX `legion()` (Nemrtvá legie, Lich): `fx_armada_kostry` (Qwen Edit z `fx_armada`, kostlivci se štíty a potrhanými prapory) místo armády lidí. Test `cleansingRemovesAllOwnCursesButKeepsAuras`.
- 2026-12-04 — nové karty: Pijavice `"176"` (R, 4 MAGIC, `aura('LEECH',3,2,true)`) a Prokletý idol `"177"` (E, 4 CHAOS, `ap(3)` + `RandomCurse`). Kletba `AURA_LEECH` (klient PlayerState/GameLogic `applyAuraTick`, server engine.js): oběť hrad −2, sesílající +2, ward chrání; v `CURSE_AURAS`, `TICK_AURAS`, `AURA_SOURCE`. `RANDOM_CURSES` (klient + server). AI: AddAura LEECH ≈ StealCastle, `auraWorth` LEECH záporná, RandomCurse 10. FX: `leechTick()` (rudé kapky z hradu oběti k sesílajícímu, BattleFxEffects6), Pijavice při zahrání stejný efekt, Idol `poison()`. Art `art_pijavice` (krea var. 2: přízračná pijavice s modrými runami vysává krev z věže) a `art_proklety_idol` (krea var. 4: obsidiánová modla s oranžovýma očima a chaos blesky), bez reflektoru. Zvuky `pijavice.wav` (v3), `proklety_idol.wav` (v2), neposlechnuté. Kovárna `"161"` cena 2 → 3. Kniha zaklínadel a simulátor deckbuilderu kletbu LEECH vynechávají. Test `leechStealsCastleEachTurnAndIdolCurses`.
- 2026-12-04 — release v0.10.9 (versionCode 40): Lich, Pijavice, Prokletý idol, Kletba, Očista, animace nemrtvých, zmenšování popisů.
- 2026-12-04 — Kletba cen `"121"` → `aura('PRICE',1,1,true)` (tik: karty v ruce oběti `costModifier` +1), Prokletí `"107"` → `ap(3), ar('CHAOS',2), aura('HEX',2,2,true)` (tik: útok −2, kámen −2); obě v CURSE_AURAS/TICK_AURAS/AURA_SOURCE (klient i server), log `logAuraPrice`/`logAuraHex`, tik FX `priceTick(c1, c2)` (oranžový / fialový vír), AI skóre, simulátor deckbuilderu. Lich: `resourceChange` u `"175"` nepočítá AddCardsToDeck → žádný let karet do balíčku po seku. Kostěný drak: `kosteny_drak.wav` = Stable Audio Medium (varianta 4, těžiště ~1 200 Hz místo 3 750 Hz), cue `169` (1.05, 0.10) = otevření tlamy. Úder kolosu: `uder_kolosu.wav` nový (varianta 1, nejhlubší, nejsilnější náraz), cue `142` (0.88, 0.01), v `colossus()` při dopadu navíc `TEZKY` + `VYBUCH`. Zvuky vybrané podle spektra, neposlechnuté. Test `priceCurseAndHexTickOnVictimsTurn`.
- 2026-12-04 — Ochromení `"163"`: vlastní počítadlo `damageMalusTurn` (klient PlayerState + RogueBattleState `dmt`, server `damageMalus()`), odečítá se od AttackPlayer, AttackCastle, AttackWall, XScaled útoků, WallStrike, AttackPerDiscard, Momentum (min. 0); Krvavý měsíc dál jen `attackBonusTurn` na útoky na hráče. Text „**Kletba (2):** poškození −3.“, log „poškození v tomto tahu −X“. Test `crippleReducesAllDamage`.
- 2026-12-04 — Pijavice `"176"` cena 4 → 2 magie.
- 2026-12-04 — Krvavý měsíc `"C49"`: `attackBonusTurn` se teď přičítá ke všemu poškození (AttackCastle, AttackWall, XScaled útoky – klient i server `attackBonus()` = bonus − Ochromení), text „**Aura (2):** poškození +3.“, log „poškození v tomto tahu +X“. Cech stavitelů `"157"` aura MASONS 8 → 7.
- 2026-12-04 — release v0.10.10 (versionCode 41): Kletba cen a Prokletí jako kletby, Ochromení/Krvavý měsíc na veškeré poškození, Pijavice za 2, Cech stavitelů +7, zvuky Kostěného draka a Úderu kolosu, Lich bez letu karet.
- 2026-12-04 — Lich: vráceno zamíchání 3 Kostlivců (shuffleIn), pryč je červený švih krvavého meče – `slash(..., kd = 0)` místo `kd = 1`.
- 2026-12-04 — zvuky FX: `FxSnd.KAMEN` (ťuknutí, i u zvýšení dolu) byl nejpoužívanější (30×) → 16 míst nahrazeno: snipe→SIP, hurl/cannonBall/plunge/gateBreaker 2. úder/livingWall→TEZKY, stomp/rift→VYBUCH, raiseDead→TEMNY, earthwork/crane/bricks/absorb→ZEDNIK, crates/gateBreaker brána→DREVO, plans→LIST. KAMEN zůstává u dolů (mineGain, mineHit, convertMine, caveIn), lomu, padajících kvádrů, Hodu cihlou, meteoru, Propadliny (14×). Neposlechnuto na zařízení.
- 2026-12-05 — šablona „💀 Nekromant“ nahrazena návrhem hráče (2× Magie, Rychlá magie, Hvězdná observatoř, Vyvolání nemrtvých, Velký pramen, Vojenská základna, Nekromant, Upír, Kostěný drak, Stavební plány, Velká oprava, Pevnost; 3× Bojová taktika; 1× Lich, Archmág, Oltář světla). Round robin 400 her/dvojici: 51,4 % (stará šablona 24,0 %), dokončení hry Nekromant 57 %, Kostěný drak 24 %, Kostlivec 12 %.
- 2026-12-05 — návrhy karet do slabých cen (Útok 2/5, Kámen 1/5, Chaos 2/3) a pravidla aur/kleteb zapsány do [[proposals]]: schváleno Stavbyvedoucí, Krvácení (kletba BLEED), Krysí doupě, Kostlivý vojevůdce (útok 11), Hradní kaple, Strážní věže; blokace dolů → Kletba (X); sdílená 3 místa, plno = aura/kletba propadne, stejný druh se obnoví, různé druhy běží současně. Nic neimplementováno.

## [2026-12-05] art | dávka mezery_0512 (tools/art_batch.py)

- Stavbyvedoucí: Medium shot from behind and slightly above: a stocky grey-bearded master builder in a leather apron stands on a wooden scaffold holding an unrolled parchment pl… (krea, varianta 4, seed 286248688347) + reflektor.
- Krvácení: Extreme macro close-up of a jagged serrated black iron arrowhead embedded in a cracked castle stone block, thick drops of dark red blood running down the stone … (krea, varianta 1, seed 104302462898) + reflektor.
- Krysí doupě: Low angle view into a dark sewer tunnel under a castle: a writhing nest of many plague rats with glowing orange eyes pours out of a broken brick drain, cracklin… (krea, varianta 1, seed 799624240489) + reflektor.
- Kostlivý vojevůdce: Low angle shot of a skeleton warlord in rusted black plate armour and a horned helmet riding a skeletal warhorse, pointing a broad notched greatsword forward to… (krea, varianta 1, seed 91322247390) + reflektor.
- Hradní kaple: Wide shot of a small white stone chapel with a slender bell tower inside a snowy castle courtyard at night, warm golden light shines from its tall stained-glass… (krea, varianta 1, seed 992096055093) + reflektor.
- Strážní věže: Wide view from the outside at dusk: two tall stone watchtowers on a long castle wall with blazing signal fires on top, a volley of arrows rains down from them o… (krea, varianta 1, seed 992836644067) + reflektor.
- 512×512 do `res/drawable`, miniatury `server/art/*.webp` 80×112, `artScale = 0.80f` bez posunů ořezu.

## [2026-12-05] ingest | 6 karet do slabých cen – Stavbyvedoucí, Krvácení, Krysí doupě, Kostlivý vojevůdce, Hradní kaple, Strážní věže

- Karty `"178"`–`"183"` (cards.js, cs/en, CardPresentation, deckbuilder.html, card_data.json, catalog.md): Stavbyvedoucí (1 kámen, C: `bc(2), aura('FOREMAN',3,1)`), Krvácení (2 útok, R: `ap(4), aura('BLEED',2,2,true)`), Krysí doupě (2 chaos, C: `ac(4), aod('134',1)`), Kostlivý vojevůdce (5 útok, E: `ap(11), ach('166',2)`), Hradní kaple (5 kámen, R: `bc(9), ccl()`), Strážní věže (5 kámen, E: `bw(10), aura('WATCH',3,3,true)`).
- Nové aury (klient PlayerState/GameLogic, server engine.js/GameSession.js): `FOREMAN` (tik = `DiscountRandomCard` delta 1 na STAVBU v ruce), kletby `BLEED` (hrad −N, vlastní druh vedle Moru) a `WATCH` (útok −N); `CURSE_AURAS`, `TICK_AURAS`, `AURA_SOURCE`; AI skóre (`AiEngine`, `auraWorth`), odznaky AuraUi, logy `logAuraWatch`/`logAuraForeman` (BLEED používá `logAuraPlague`), tiky FX (`bleedTick()` nové v BattleFxEffects6, FOREMAN/WATCH `priceTick` zlatě/červeně), simulátor deckbuilderu (`AUR` BLEED/WATCH/FOREMAN).
- Animace zahrání z existujících efektů: 178 `plansOnly()`, 179 `slash(kd = 1)`, 180 `rats(true)`, 181 `raiseDead()` + sek, 182 `temple()` + `cleanse()`, 183 `watch()` + ohnivá salva. Na zařízení neověřeno.
- Arty `tools/art_batches/mezery_0512.json` (batch skript, varianty 4,1,1,1,1,1, reflektor), přehled `design/art_review/mezery_0512.png`. Zvuky: nový skript `tools/sa3_gen.py` (Stable Audio 3 přes ComfyUI API bez MCP, dávka `tools/zvuky_batches/mezery_0512.json`, 3 varianty → `design/zvuky_dalsi/karty_mezery`), mix `tools/zvuk_karty_mezery.py` (vybráno podle rozboru: v1, v1, v2, v3, v2, v1 + fxs_*), poslechem neověřeno.
- Testy `foremanBleedingAndWatchtowersTick`, `ratDenAndSkeletonWarlord` (ArchetypeCardsTest).
- EngineSimulation `randomModeCards` (8–10 tis. her na řádek, ±1,1), výhry − 50 % proti prázdné kartě, celá hra / tempo, supernáhodný | vyvážený: Stavbyvedoucí +5,8/+3,2 | +6,1/+3,9 (Záplata +8,5/+4,8 | +9,4/+8,3); Krvácení +11,9/+7,9 | +14,4/+12,3 (Rychlý útok +6,6/+3,8 | +8,1/+6,3); Krysí doupě +8,7/+3,8 | +10,3/+6,6 (Chaotická šipka +13,1/+7,5 | +17,2/+12,2, Kletba cen −1,3/0,0 | +1,4/−1,3); Kostlivý vojevůdce +15,0/+6,2 | +22,5/+12,3 (Válečný pochod +13,7/+7,1 | +20,5/+12,3); Hradní kaple +17,8/+3,6 | +20,2/+6,3 (Zednická rota +18,1/+8,6 | +20,6/+15,4); Strážní věže +7,8/+6,8 | +8,9/+12,1 (Mohutná věž +5,8/+4,0 | +5,4/+7,0).
- 2026-12-05 — Stavbyvedoucí `"178"` hrad +2 → +3 (cards.js, cs/en, CardPresentation, deckbuilder.html, card_data.json, catalog, test). Měření (10 tis. her, ±1,0): proti prázdné kartě +7,8/+6,0 | +9,1/+7,6 (dřív +5,8/+3,2 | +6,1/+3,9), proti Záplatě +0,4/+1,5 | −0,5/−0,7 → vyrovnané. Krvácení beze změny (uživatel).
- 2026-12-06 — Odstraněna Draft aréna (uživatel: offline módy jsou jen Constructed, Super náhodný, roguelike a kampaň + online přes server). Smazány `ArenaDraftScreen.kt` (+ ArenaEndScreen), `ArenaPhase.kt`, `ArenaGameOverDialog`, `MatchMode.ARENA` (stará uložená hra v aréně se při načtení zahodí), počítadlo výher v HUD, 23 textů (`arena*`) v AppStrings/LanguagePack/cs/en. Rozložení bojiště „aréna“ (`ArenaLayout`, `ArenaHand`, `ArenaBanner`, nastavení `arenaLayout`) zůstává – to je vzhled bojiště, ne mód. WiFi hra už v kódu nebyla; smazány zastaralé zmínky a oprávnění `ACCESS_WIFI_STATE`. Wiki: architecture, index, CLAUDE.md, localization.

## [2026-12-06] ingest | Blokace dolů → Kletba (X), pravidlo plných míst
- Uživatel: všechny „zablokuj důl na X kol“ jako Kletba (X); Velká sabotáž = 1 kletba na 2 doly; sdílená 3 místa – plno = nová aura/kletba propadne, stejný druh se obnoví.
- Efekt `BlockMine` a pole `mineBlockedTurns` zrušeny (klient, server, simulace). Nové druhy kleteb `MINE_BLOCK_AURAS`: SHELLING `"021"`, TUNNELS `"061"`, SABOTAGE `"C13"`, QUARRY_WRECK `"C14"`, TREACHERY `"C15"`, GREAT_SABOTAGE `"C16"`. `mineBlockedTurns` je odvozený pohled (HUD); server ho dál posílá kvůli starším klientům.
- `addAura` (klient i server) vrací false a novou auru při plných místech zahodí; AI takové auře dává 0.
- Texty cs/en/CardPresentation, deckbuilder (sim DB ručně – `regen_sim_db.js` končí na neznámých efektech), catalog, test `MineCurseTest`, upraven `aurasCapAtThreeAndRefresh`. Wiki: auras, mines, effects, proposals.
- 2026-12-06 — Z textů ničení dolů (131, C13–C16, cs/en/CardPresentation) odstraněno „(min. 1)“ (uživatel); u přeměny dolu C35 zůstává. EN záloha 131 opravena na útok 9.
- 2026-12-06 — Sabotáž a Zákeřnost: Kletba na novém řádku (uživatel).

## [2026-12-06] ingest | Opravy online hry po kontrole kódu
- Reconnect (Path1 i Path2) přenáší celý záznam hráče – dřív se ztrácel vzhled a u Path2 i pasivní schopnosti.
- Mulligan se po návratu do hry nenuluje (`GAME_MULLIGAN.done`); dřív šlo vyměnit karty podruhé a hra mohla uvíznout.
- `_endGame` a `resendStateTo` vyprázdní frontu paced stavů; starý stav už nepřepíše finální.
- Neplatný balíček odmítnut při `QUEUE_JOIN` (`validateDeckIds`, `ERROR` s `code: DECK_INVALID`), klient se vrátí do lobby s důvodem.
- Neznámá karta (starší klient) = zástupná karta (`unknownCard`, text `onlineUnknownCardDesc`); server posílá `isCombo` v ruce a jméno/cenu v `CARD_LOST`.
- Drobnosti: log Očisty (`CARD_MAP.get`), `MAX_RESOURCE`, jedinečná ID kopií. Wiki: systems/online.

## [2026-12-06] ingest | Šablona Nekromant podle balíčku hráče v telefonu
- Balíček hráče „Nekromant“ (přečten ze snímků obrazovky): oproti šabloně 1× Vyvolání nemrtvých (dřív 2), 2× Bojová taktika (dřív 3), nově 2× Kostlivý vojevůdce `"181"`.
- `EngineSimulation.roundRobinOfPresets`, `ENGINE_SIM_EXTRA_DECK`, 400 her na dvojici, 14 balíčků: hráčův 56,5 %, šablona 48,9 %, vzájemně 53,9 % pro hráčův. Dokončení hry: Nekromant 49 %, Kostěný drak 28 %, Kostlivec 12 %, Kostlivý vojevůdce 2 %.
- `PresetDecks.kt` „💀 Nekromant“ nahrazen hráčovým balíčkem.

## [2026-12-06] ingest | Online: prapory, Hrát znovu, začátek tahu po animacích, přelíznutí, Lich u soupeře
- Prapor: klient posílá `bannerSkin` v JOIN, server ho ověří (`KNOWN_BANNERS`) a posílá `opponentBannerSkin` v MATCH_FOUND a `oppState.bannerSkin` v GAME_STATE (`session.bannerSkin` nastavuje server.js). Dřív si klient soupeřův prapor losoval podle jména (`opponentBannerSkin(seed)`), takže každý viděl jiný; losování zůstává jen pro starší server.
- „Hrát znovu“ po výpadku: ViewModel po obnově hry neměl vybraný balíček (předvýběr běžel jen ve fázi LOBBY) → fronta bez balíčku → náhodný. Předvýběr aktivního balíčku teď v `OnlineMpScreen` běží v každé fázi.
- Začátek tahu: `_advanceTurn(keepLastPlayed = true)` nejdřív pošle stav s účinkem karty a až pak stav nového tahu; klient zprávu se změnou tahu bez nové karty podrží, dokud běží animace (`waitRunningAnimations`). Offline už na animace čekalo (`afterEffects`).
- Přelíznutí: spálená karta jde do `deckBurns` / `deckBurnLog` → `BurnFromDeck` (miniatura hoří u balíčku jako po Likvidaci); offline centrálně v `addCardLog(overdraw = true)`.
- Lich: `CardPreview.oppBoost` / `oppBoostIds` – posílení soupeřových Kostlivců se ukáže i u soupeřových karet (online: zahraná karta a log, offline: karty AI).
- Šablona Nekromant podle balíčku hráče (viz výš). Wiki: systems/online.

## [2026-12-06] art | dávka sinister (tools/art_batch.py)

- Sinister (`"184"`): detail kápě se zlatými pruhy, ze tmy svítí dvě zelené oči, před ní růžová krystalová čepel, pekelné pozadí s lávou a jiskrami (alt 1 „close-up portrait“, krea, varianta 6, seed 82083527738) + reflektor. Podle obrázků hráčovy staré hry; zkoušená úprava s holí v rukou (Qwen Edit, 4 varianty) – hráč nechal originál.
- 512×512 do `res/drawable`, miniatury `server/art/*.webp` 80×112, `artScale = 0.80f` bez posunů ořezu.
- 2026-12-06 — karta Sinister `"184"` (legendární, 9 chaosu): `[ap(10), rcu(), rcu(), rcu()]` – zaútočí za 10, 3 náhodné kletby na soupeře. `RandomCurse` (server `engine.js`, klient `GameLogic.kt`) teď volí přednostně kletbu, kterou soupeř ještě nemá (dřív se mohla opakovat a jen obnovit); test `SinisterTest`. Katalog a deckbuilder (EMBEDDED_CARDS, ART_MAP) přegenerovány; simulátor v deckbuilderu kartu nemá (stejně jako 175–183, `regen_sim_db.js` končí na neznámých efektech). Mechanika zatím bez simulace balancu.
- 2026-12-06 — Sinister `"184"` upraven podle hráče: 6 chaosu, zaútočí za 8. Prokletý idol `"177"` za 2 (dřív 4), Hvězdná observatoř `"162"` za 4 (dřív 3) – simulace šablon Nekromant/Aury (obě mají Observatoř) jsou tím zastaralé. `RANDOM_CURSES` (server i klient) = všech 14 kleteb s hodnotami jejich karet (dřív 4); Sinister dá 3 různé. Dělostřelectvo: Kletba na novém řádku.
- 2026-12-06 — odznaky aur: tik ubere kolo / odznak zmizí až se začátkem animace té aury. Offline `runAuraTicksSeq(before = …)` drží ve zveřejněném snímku předchozí podobu aur, na které tik ještě nedošel; online `staggeredAuras` v `AuraUi.kt` (tiky přijdou ze serveru naráz, animace jdou po 1 s, u mě po banneru „Tvůj tah“).
- 2026-12-06 — animace Sinistera: `storm()` (útok) a po ní 3 víry kleteb `priceTick` nad soupeřovým hradem (fialový, zelený, purpurový), zvukový cue jako Bouře chaosu; `BattleFxTest` (limit 4,5 s) prošel.

## [2026-12-06] art | dávka kletby_aury (tools/art_batch.py)

- Temný kodex: Extreme close-up still life: an ancient heavy black leather grimoire bound with rusted iron chains and a bone clasp lies open on a stone altar in a dark crypt; … (krea, varianta 4, seed 931644698108) + reflektor.
- Prokletá koruna: Low angle close-up of a jagged black iron crown with sharp thorny spikes and deep magenta gems, resting on a cracked skull on a dark pedestal; thick violet curs… (krea, varianta 3, seed 847411188550) + reflektor.
- Válečný kněz: Medium shot from a low angle: a grizzled bald war priest with a thick grey beard and a scar across his cheek, wearing dented chainmail under a white tabard with… (krea, varianta 1, seed 570410351219) + reflektor.
- 512×512 do `res/drawable`, miniatury `server/art/*.webp` 80×112, `artScale = 0.80f` bez posunů ořezu.
- 2026-12-06 — archetyp kleteb a aur: Temný kodex `"185"` (L, 5 chaosu, `aura('CODEX',1,1), rcc(2,true)`), Prokletá koruna `"186"` (L, 7 chaosu, `aura('CROWN',1,2), rcu(), rcc(3,false)`), Válečný kněz `"187"` (E, 5 útoku, `ap(9), rau()`). Trvalé aury CODEX/CROWN (`PERMANENT_AURAS`); kletby, které hráč sešle, jdou přes `castCurse` (server `engine.js`, klient `PlayerState.kt`): +kola z CODEX, ×2 síla s CROWN (kletby na doly sílu nemají). Nový efekt `RandomCurseCards` (count, toHand) – náhodné karty z `curseCardPool` (karty sesílající kletbu, bez 185/186). `RANDOM_AURAS` = všech 11 běžných aur, přednostně nový druh. Simulace (300 her/dvojici, balíček kleteb na kostře AI Chaos): s kodexem a korunou 40,2 %, místo nich 2× Propadlina 37,0 %. Animace: kodex `memory()`, koruna `curse()`, kněz sek + `horn()`. Arty dávka `kletby_aury` (kodex v4, koruna v3, kněz v1). Test `CurseCrownCodexTest`.
- 2026-12-06 — šablona „🕯️ Kletby“ (`PresetDecks.kt`, `presetCurses`): stavební jádro z Aur + Pijavice 2, Prokletí 2, Strážní věže 2, Tunely 1, Mor 1, Temný rituál 2, Temný kodex, Prokletá koruna. Round robin 14 balíčků, 500 her/dvojici: 60,9 % (AI Obránce 79,7 %, Aury 66,7 %), 81 % výher stavbou; vzájemně Aury 46 %, AI Obránce 30 %. Varianty: na kostře AI Chaos 40,2 %, s Ochromením 58,3 %, se Sinisterem a Morem 54,6 %, bez chaosu (Ochromení, Očista, kaple) 56,8 %, Nestabilní vír místo Temného rituálu 54,4 %.
- 2026-12-06 — Momentum `"123"`: náhled poškození v popisu karty v ruce („**(N)**“ = 2 + 4 × útočné karty v tomto tahu + bonus/malus poškození), `CardPreview.attacks` / `dmgBonus`; server posílá v `myState` `attackCardsThisTurn` a `damageBonus`.
- 2026-12-06 — náhled karty v deckbuilderu ukazuje i další krok řetězu vkládaných karet (Prastarý kolos → Probuzení kolosu + Úder kolosu), max 2, nejdřív přímé.
- 2026-12-06 — karty kleteb pro Temný kodex / Prokletou korunu (`curseCardPool`, klient i server): jen karty s „Kletba (X)“ (AddAura na soupeře z CURSE_AURAS); Sinister a Prokletý idol (RandomCurse) už nepadají. Ověřeno: 14 karet = přesně karty s „Kletba (“ v cs.json.
- 2026-12-06 — Kostěný drak: nový řev `kosteny_drak.wav` (Stable Audio 3, dávka `tools/zvuky_batches/kosteny_drak.json`, varianta `rev_hluboky_v4`, nástup v 0,10 s, + fxs_temny), skript `tools/zvuk_kosteny_drak.py [varianta]`; varianty k poslechu `design/zvuky_dalsi/kosteny_drak/poslech.html` (starý zvuk = puvodni.wav). Poslechem neověřeno.
- 2026-12-06 — aury a kletby: limit **3 aury + 3 kletby** zvlášť (klient `hasAuraSlot`, server `addAura`, AI), odznaky ve dvou řadách (aury nahoře, kletby pod nimi, fialový rám s trny). Návrhy rozložení `design/ui_redesign/aury_kletby/` (vybrána A).
- 2026-12-06 — tiky aur na začátku tahu: kolo ubude / odznak zmizí až po dohrání animace dané aury (offline `runAuraTicksSeq` drží i právě tikající auru, online `staggeredAuras`).
- 2026-12-06 — offline: líz z karty zahrané, když ještě čeká/běží animace předchozí karty, počká na konec fronty animací (`BattleFxClock.awaitIdle`). Online beze změny (moje karty se ukazují hned).
- 2026-12-06 — plánovaná údržba serveru: `/admin/maintenance` (in/at/msg/cancel), zpráva MAINTENANCE, fronta se zavře 30 min předem (čekající dostanou ERROR code MAINTENANCE), banner s odpočtem v online lobby, plán v data/maintenance.json. Viz wiki/systems/online.md.
- 2026-12-06 — správa serveru `/admin`: bany (zařízení/přezdívka, důvod, dny; `ERROR code BANNED` v JOIN a QUEUE_JOIN), smazání hráče ze žebříčku, nové sezóny (archiv `/season?n=N`, záloha ratingů, reset, `season` ve WELCOME), údržba i z formuláře. Moduly `server/game/AdminStore.js`, `AdminPage.js`. Otestováno lokálně, nenasazeno.
- 2026-12-06 — balanc kleteb: Pijavice `"176"` 4 magie, `aura('LEECH',3,4,true)` (Kletba (3): ukradne 4 hradu); Krvácení `"179"` 3 útoku, `ap(4), aura('BLEED',3,3,true)`; Strážní věže `"183"` `bw(13), aura('WATCH',2,3,true)`. RANDOM_CURSES (klient i server) s novými hodnotami. Prokletá koruna `"186"` text „Sešle na soupeře kletbu. Zamíchá 3 kletby do balíčku.“
- 2026-12-06 — efekty: Prokletá koruna `cursedCrown()` (zčernalá koruna nad hradem, fialová mlha doteče k soupeři; `res` místo `hp`, jinak se efekt bez poškození přeskočil). Strážní věže: při zahrání jen věžičky, v tiku kletby `watchTick()` – salva šípů z hradby sesílatele na počítadlo útoku oběti, útok ubývá s dopady (`holdRes`/`landRes` v `auraTicks`, odhad ztráty = min(3 nebo 6 s korunou, předchozí útok + důl)).
- 2026-12-06 — plán: friend systém jako v Hearthstone (seznam přátel, 1v1 výzva, textové zprávy) až po přihlášení přes Google – zapsáno v wiki/systems/roadmap-accounts-monetization.md.
- 2026-12-06 — oprava online: po nekombo kartě šlo na pomalejším zařízení (tablet) během animace zahrát další kartu (server ji odmítl, z ruky jen zmizela). Příčina: mezistav z `_advanceTurn(keepLastPlayed)` má `isMyTurn: true` a klient další stav drží do konce animací. Server teď v mezistavu posílá `turnEnding: true`; klient (`OnlineGameState.turnEnding`, `canAct` v OnlineGameScreen) v něm ruku i Konec tahu zamkne a navíc zamkne ruku od odeslání karty do další odpovědi serveru (`handLocked`, pojistka 6 s).
- 2026-12-06 — Velká sabotáž `"C16"`: Kletba (3) → Kletba (2) (`aura('GREAT_SABOTAGE',2,0,true)`, RANDOM_CURSES klient i server).
- 2026-12-06 — Démon `"052"`: poškození hradu −16 → −18 (`ac(18)`).
- 2026-12-06 — návrh (idea): karty archetypů aur a kleteb, které zahrají aury/kletby rovnou z balíčku (jako Mysterious Challenger) – wiki/proposals.md.
- 2026-12-06 — efekty: Krvácení `"179"` a Válečný kněz `"187"` mají červený meč bez toku krve zpět k útočníkovi (nová varianta `slash` kd 7; kd 1 = upíří meč s krádeží hradu, beze změny).
- 2026-12-06 — Pijavice `"176"` za 5 magie (místo 4), Kletba (3): ukradne 4 hradu beze změny.
- 2026-12-06 — návrh (idea): aura imunity vůči kletbám – wiki/proposals.md.
- 2026-12-06 — Krvácení `"179"` za 4 útoku (místo 3), Zaútočí za 4 + Kletba (3): hrad −3 beze změny.
- 2026-12-07 — sim: hráčův balíček Kletby (30 karet z telefonu) 80,9 % v round robinu proti 14 presetům (400 her/dvojici), 41 % výher dokončí kletby. Ablace (600 her): nejvíc táhne Prokletá koruna (−12,5 na kopii) a Pijavice (−11,0), nejméně Temný kodex (−0,9) a Strážní věže (−1,6). Varianty (1000 her): Pijavice za 6 → 77,1 %, Kletba (3) krade 3 → 71,3 %, Kletba (2) krade 4 → 72,3 %; Koruna za 8/9 → 79,1/78,0 %, bez seslání kletby 77,9 % – cena skoro nic nedělá, síla Koruny je ve zdvojení.
- 2026-12-07 — Pijavice `"176"`: Kletba (3): ukradne **3** hradu (místo 4), cena 5; `RANDOM_CURSES` LEECH [3,3] v engine.js i PlayerState.kt. EngineSimulation: kódy `AU.…`, `RCU`, `RCC.n`, ablace bere `ENGINE_SIM_OVERRIDE`.
- 2026-12-07 — sim (randomModeSettings, super, 4000 her): 30/70/40 průměr 34 kol, zboření 60 %, dostavění 13 %, vyšší hrad 25 %; 40/85/40: 48/9/41 %; 50/100/40: 36/6/56 %. Supernáhodný zůstává 30/70/40. Opravena tabulka v win-conditions.md (strop 40, ne 50).
- 2026-12-07 — sim (randomModeSkill, super, 4000 her): skill = plná AI proti AI s 30 % náhodných tahů vyhrává 59,9 % (30/70), 59,6 % (40/85), 61,4 % (50/100) – výška hradu skill skoro nemění; strana, která po 8. kole prohrává o ≥ 15, vyhraje 41–44 % ve všech nastaveních.
- 2026-12-07 — sim (superDeckVariants, 30/70/40, 4000 her): složení supernáhodného balíčku. Dnes (C5 M15 A15 S15; ~14,5 útočných, 12 stavebních z 50): 34,3 kol, zboření 61 / dostavění 13 / vyšší hrad 25 %. Kvóta C5 M5 A20 S20: 34,4 kol, 50/26/23 %. Váha ostatních karet ×0,4: 28,4 kol, 81/8/8 %. ×0,15: 26,6 kol, 90/5/4 %. C5 M5 A20 S20 + ×0,4 (~25 útočných, 21 stavebních): 30,6 kol, 60/26/13 %, comeback 46,8 %, skill 54,7 % (dnes 58,1 %). Při 50/100/40 tatáž varianta: 39,3 kol, 43/18/38 % (dnes 37/5/56 %). Nic ve hře nezměněno; DeckGenerator.buildSuperRandomDeck má volitelné parametry quota a extraWeight jen pro simulaci (výchozí = beze změny).
- 2026-12-07 — sim (superDeckVariants, 50/100/40, 4000 her): kratší balíčky s posunem k útoku/stavbě – 50 karet (C5 M5 A20 S20 ×0,4) 39 kol, 41/19/38 %; 55 karet (C5 M6 A22 S22 ×0,4) 40,6 kol, 55/18/26 %, skill 55 %; 60 karet ×0,25 40 kol, 61/24/15 %. 70 karet uživatel zamítl (hra nekončí).
- 2026-12-07 — sim (superDeckVariants, 55 karet, 50/100/40): páky na skill. Základ 54,9 %; 2 kopie (32 různých karet) 55,2 % a vyšší hrad 44 %; 3 kopie 55,6 %; ruka 5/7 55,3 %; 5/8 54,9 %; 6/8 55,4 %; 2 kopie + 5/8 55,5 % – vše v šumu ±1,6 pb, skill se nehne. Kopie navíc zhoršují konce (víc porovnání hradů). DeckGenerator: volitelný parametr `copies`; EngineSimulation: `startHand`/`maxHand` jako proměnné. Nic ve hře nezměněno.
- 2026-12-07 — sim (randomModeSkill, 50/100/40, 4000 her, plná AI proti AI s 15/30/50 % náhodných tahů): constructed (dva různé presety) 52,0/54,0/56,6 %, mirror (stejný preset) 52,1/55,9/57,0 %, supernáhodný 56,4/59,4/63,9 %. Comeback (prohrává po 8. kole o ≥ 15): constructed 36 %, mirror 35 %, super 46 %. Měřítko je málo citlivé – i AI s polovinou náhodných tahů vyhrává 36–44 %; skill v constructed vyšel nižší než v supernáhodném. EngineSimulation: `ENGINE_SIM_MODE=constructed|mirror`.

## [2026-12-08] fix | AI počítá s aurami: Ochromení a Hvězdná observatoř

- `AiEngine.scoreEffect`: útoky (`AttackPlayer`, `AttackCastle`, `AttackWall`, X-útoky) se hodnotí s modifikátorem tahu `dmgMod = attackBonus − damageMalus` (Krvavý měsíc / Ochromení), stejně jako je uplatňuje `GameLogic`. Útok, který po postihu dá 0, má −8 (karta jen spálí suroviny); oslabený útok přichází o úměrnou část základu. Kontrola smrtícího tahu (`isLethal`) počítá taky s upraveným poškozením.
- `NextCardIsCombo` (Nájezd): 6, když má AI v ruce další hned zahratelnou kartu, jinak 0 (dřív vždy 3).
- Hvězdná observatoř: s rukou, která by na začátku příštího tahu přetekla (ruka po zahrání + líz 1 + líz aury > 7), záporné hodnocení; s 5+ kartami menší.
- Test `AiAuraAwarenessTest` (5).

## [2026-12-08] balance | Prokletá koruna zesílí i aktuální kletby

- Zdvojení síly kleteb Prokletou korunou (`"186"`, aura `CROWN`) se počítá až při tiku kletby, ne při seslání: nová `cursePower(a, caster)` (klient PlayerState.kt, server engine.js) – volají ji `applyAuraTicks` (klient i server), `GameViewModel.runAuraTicksSeq` (offline postupné tiky, log ukazuje zesílenou hodnotu) a Očista při vracení postihu Ochromení (`undoTurnBonus`). `castCurse` už sílu nenásobí (Temný kodex dál přidává kola při seslání).
- Důsledek: koruna zesílí i kletby seslané před ní; když ji soupeř zruší (Očista), kletby tiknou zase základní silou. Uložená `amount` kletby je vždy základní.
- AI: hodnota koruny navíc podle kleteb, které už na soupeři jsou. Test `CurseCrownCodexTest` upraven (+ `crownAlsoStrengthensCursesCastBeforeIt`). Server je potřeba nasadit.

## [2026-12-09] feature | Vibrace při zásahu

- Nový `Haptics.kt`: když na bojišti ubude hrad nebo hradba, telefon zavibruje. Délka a síla rostou s poškozením (`pulse`: 18 + 7 × dmg ms, max 180; amplituda 50 + 14 × dmg, max 255), zásah soupeře je na 60 %, od 15 poškození úder + dozvuk. Víc dopadů do 40 ms = jedna vibrace.
- Napojeno v `battleFxHp` (`hitHaptics`) na zobrazené životy → s efekty v okamžiku dopadu (i postupně u víc zásahů), bez efektů hned; offline i online, včetně tiků kleteb.
- Nastavení „Vibrace při zásahu“ (`GameSettings.haptics`, výchozí zapnuto; při zapnutí ukázková vibrace), texty cs/en, oprávnění `VIBRATE`. Test `HapticsTest` (3).
- Vibrace „ne“ (`Haptics.deny`, dvě krátká ťuknutí): karta tažená nad bojiště, kterou nejde zahrát (chybí suroviny, v tutoriálu jiná karta), se vrací do ruky (`HandDrag.cardDragToPlay`). Řídí se stejným přepínačem.

## [2026-12-09] fix | Odznaky aur: kolo ubylo, vrátilo se a ubylo znovu (offline)

- Příčina: `finishTurn` zveřejnil na začátku tahu AI živé objekty `player`/`ai` (bez `deepCopy`). `staggeredAuras` (AuraUi.kt) si offline pamatoval seznam aur a při dalších snímcích se stejným obsahem ho nevyměnil → držel živé objekty. `generateResources` na začátku hráčova tahu odečetl kola na místě, překreslení pod bannerem „Tvůj tah“ ukázalo −1, první snímek tiku (`runAuraTicksSeq`, drží původní počet) +1 a po animaci znovu −1.
- Oprava: `finishTurn` zveřejňuje `deepCopy()` obou hráčů; `staggeredAuras` offline vrací přímo aktuální `auras` (zapamatovaný seznam jen online).

## [2026-12-09] release | v0.10.12

- versionCode 43, versionName 0.10.12; CHANGELOG: vibrace, aury/kletby 3+3, Prokletá koruna při tiku, úpravy kleteb, AI s aurami, oprava odznaků aur, údržba serveru.
- 2026-12-08 — Efekty: Věčný plamen při zahození (karta vzplane, jiskra k vlastnímu hradu, prstenec = nová aura; `DISCARD_FX`, `eternalEmber`); Válečná rada má efekt podle zvolené možnosti až po výběru (útok za 6 → sek na soupeře, hradby +8 → kůly, útok +5 → roh; `WAR_COUNCIL_FX`, `BattleFxHost.checkWar`), „164“ vyřazena z `CARD_FX`/`CARD_CUES`. Viz [[systems/card-sounds]].
- 2026-12-08 — Zvuky: nové `fxs_roh.wav` (vikinský roh, 2,2 s – všechny efekty s rohem: Rekrut, Polní tábor, Válečný kněz, Válečná rada, Nemrtvá legie), `fxs_zvon.wav` (vyšší zvon, zrychlený 1,15×, 2,35 s), `nahla_smrt.wav` (tmavší úder, 1,45 s; cue "101" (1.10, 0.00)). Nahráno z výstupu PC (loopback, Python `soundcard`), upraveno skriptem (výřez, převzorkování 44,1 kHz, hlasitost, doznění). Originály a nahrávky v `design/zvuky/`. Kostlivý vojevůdce "181": sek sekyrou má zvuk (SEK + TEZKY v 2,1 s, zásah efektu).
- 2026-12-08 — Roh hlasitější (fxs_roh RMS 0,30, ve hře ROH 1,0 / legie 0,8); Lich "175": sek mečem má zvuk (SEK + KOV v 1,9 s, zásah 1,88 s).
- 2026-12-09 — Vibrace: posuvník „Síla vibrací“ v nastavení (`GameSettings.hapticsStrength`, 0–200 %, výchozí 100 %; násobí sílu i délku, ukázka při tažení max 4×/s). Stavba: když mi přibude hrad + hradby ≥ 8 (`Haptics.BUILD_MIN`), tři stoupající ťuknutí (`Haptics.build`). Tiky aur: vibrace až s dopadem animace (`BattleFxHost.hapticAt`, časy `AURA_HIT_S` z testu `BattleFxTest.printAuraTickHits`). Popisek nastavení „Vibrace“.
- 2026-12-09 — Tiky aur: změna životů (hrad, hradby, i přírůstek u Pijavice/Cechu) se na bojišti ukáže až s dopadem animace (`BattleFxHost.auraHolds`, do `hapticAt`); vibrace tím přichází současně s číslem.
- 2026-12-09 — Vibrace stavby v okamžiku dopadu efektu (štít Pevnosti dosedne 0,35 s, kvádr dopadne…): `BattleFxHost.buildImpact` hlídá skok otřesu obrazovky / mé stavby (první 0,12 s se nepočítá, `BUILD_JOLT_SKIP`), síla podle přírůstku hradu + hradeb (`Haptics.impact`, slabší karta = slabší, od 12 s dozvukem). Pak se už nevibruje při ukázání přírůstku. Efekty bez otřesu (Oltář světla, Titán…) vibrují dál při přírůstku (≥ 8). Časy vypíše `BattleFxTest.printBuildImpacts`.
- 2026-12-09 — Vibrace: zničený hrad soupeře se rozpadá s lehkým doznívajícím chvěním ~0,9 s (`Haptics.crumble`, spouští `CrumblingBuilding` při pádu hradu soupeře na 0, začne 0,26 s po vibraci zásahu). Výchozí síla vibrací 35 % (`HAPTICS_DEFAULT` = 0,175); uložené nastavení hráče se nemění.
- 2026-12-09 — Vibrace „šimrání“: když mi přibude surovina (každý dopadlý žeton, přírůstek dolů na začátku tahu), nejslabší ťuknutí (`Haptics.tickle`: PRIMITIVE_LOW_TICK se silou 0,3 × násobek, jinak 12 ms se silou 3–60; bez řízení síly nic). Nepřeruší silnější vibraci (160 ms), nejvýš 1× za 45 ms. Jen rozložení Aréna (`ArenaResources`), jen moje suroviny.
- 2026-12-09 — Chaotická jiskra `"C01"`: nový zvuk ze Sonniss – varianta B ze 4 (g027 praskající výboj + g315 oblouk + g294 třpyt, `map.tsv`, 1,5 s, −12,5 LUFS). Varianty v `design/zvuky/chaoticka_jiskra/`, původní (0,2 s pípnutí, skoro neslyšné) v `design/zvuky/puvodni/`.
- 2026-12-09 — Karty na aury (bez comba): Válečné bubny `"027"` zaútočí za 3 + Aura (2) za kartu ÚTOK útok +2; Válečný zápal `"125"` zaútočí za 5 + Aura (2) za kartu ÚTOK chaos +2; Magický proud `"126"` chaos +3 + Aura (2) za kartu MAGIE chaos +2. Nové aury `DRUMS`/`ZEAL`/`FLOW` (klient + server, `perCardGains`), AI je oceňuje, odznaky, animace žetonů surovin i online, přidány do náhodných aur. Test `PerCardAuraTest`. Viz [[mechanics/auras]].

## [2026-12-10] balance | Vzácnosti 18 karet, odřádkování Vzpomínky a Strategické výstavby

- Nově RARE: Stavbyvedoucí `"178"`, Zoufalý žold `"132"`, Krysí doupě `"180"`, Válečný sekyrník `"017"` (z COMMON); Obranný val `"058"`, Příprava `"129"`, Odraz magie `"C27"`, Válečný pochod `"054"`, Krize zásobování `"070"`, Hradní příkop `"036"`, Entropie `"C02"`, Tunely `"061"` (z EPIC). Nově EPIC: Krvavý pakt `"C48"` (z COMMON), Nepodařený experiment `"C23"`, Vyvolání nemrtvých `"167"`, Krvavý úder `"100"` (z RARE). Nově COMMON: Plamenomet `"053"`, Rychlá hradba `"081"` (z RARE).
- Upraveno ručně (node není): `server/game/cards.js`, `cards.json` (rarity + maxCopies), `deckbuilder.html` EMBEDDED. Katalog a sim DB nepřegenerovány.
- Z COMMON na vyšší vzácnost = max. 2 kopie místo 3: šablona 🔮 Mágik Zoufalý žold 3 → 2, Velká oprava 2 → 3. Uložené balíčky hráčů se 3 kopiemi těchto karet server po nasazení odmítne (`validateDeckIds`).
- Vzpomínka `"110"` a Strategická výstavba `"092"`: zalomení za „**Rozhodnutí:**“ / „Hradby +5.“ (cs, en, CardPresentation).

## [2026-12-10] balance | Chaotická krize = Zamrzlá ekonomika

- Chaotická krize `"C09"` (7 chaosu, legendární): místo „soupeř ztratí 6 od každého zdroje“ **Kletba (2):** žádný soupeřův důl nevyrábí. Nová kletba na doly `FREEZE` (`AURA_FREEZE`) – blokuje doly magie, útoku, kamene i chaosu; klient `MINE_BLOCK_AURAS`/`AURA_SOURCE`, odznak AuraUi (ledově modrá), server engine.js `MINE_BLOCK_AURAS`/`CURSE_AURAS`/`AURA_SOURCE`, cards.js, cards.json, texty cs/en, deckbuilder (EMBEDDED, sim DB). Mezi náhodné kletby (Prokletý idol, Sinister) nepřidána – zůstává jen na kartě.
- Animace: zásah všech čtyř dolů postupně (`mineHit` crystal), zvuk jako Velká sabotáž.
- deckbuilder.html: chyběla definice `MINE_CURSES` (popis kleteb na doly a simulace na ní padaly) – doplněna i s `FREEZE`.
- Test `MineCurseTest.chaosCrisisFreezesAllMinesForTwoTurns`. Server je potřeba nasadit.

## [2026-12-10] feature | Avatary 31–35, kamenné sety hradů 28–30, prapory na hradech

- Avatary `player_icon_31`–`35` (Gorgona, Kamenný golem, Mořská čarodějka, Fénix, Kat): dávka `tools/art_batches/avatary3.json` (14 motivů × 3, přehled `design/art_review/avatary3.png`), vybrané varianty přes reflektor (`art_batch.light`), 400 × 400, `ProfileScreen.AVATARS`/`avatarResId`. Server je bere podle vzoru `player_icon_NN`.
- Kamenné sety bez „fancy“ motivů: dávka `tools/art_batches/sety3_kamenne.json` (6 setů × 3 varianty, přehled `design/art_review/sety3_kamenne.jpg`). Vybrány Normanský (`castle_player_28` + `wall_player21`), Gotický (`29` + `22`), Biskupský (`30` + `23`). Hradby vodorovně staženy na poměr 1,25 (generované 1,4–1,5 by byly na bojišti nízké). `CastleSets.kt`, texty `setNorman/setGothic/setBishop`, whitelist `server.js` (nasadit server), stavy poškození `tools/castle_damage.py`.
- Prapory na hradech: prapor z profilu visí na hradu (soupeř svůj, v kampani prapor lokace). Body `tools/castle_banners.json` (1–2 na hrad, náhled `python tools/castle_banners.py [prapor]` → `design/hrad_prapory/`), `build` → `CastleBannerData.kt`. Vrstva `CastleBanners` (CastleBanners.kt) v `CrumblingBuilding` nad světly, vlní se (síť sdílená s `ArenaBanner` – `bannerMesh`), od stavu poškození 2 se rozplyne. `NewBattlefield(playerBanner, opponentBanner)`. Bez praporů: Citadela, Dračí hrad a Bažiny (prapory mají v artu), replay soupeře.
- Goblinský prapor (žerď uprostřed): prostřední pruh sítě se nehýbe, vlají jen cáry (`isPoleBanner`, dřív se ohýbala celá žerď).
- Prapory na hradech, oprava: body jen na reálných místech (z cimbuří hlavní věže / donjonu uprostřed stěny, nad bránou), `tools/castle_banners.json` má `[u, v, sklon]` – na šikmé stěně je prapor užší (×(1 − 0,7·|sklon|)) a jeho okraje klesají se stěnou (zkosená síť v `CastleBanners`). Náhled s mřížkou: `python tools/castle_banners.py <prapor> grid` → `design/hrad_prapory/mrizka_*.jpg`.
- Stavy poškození setů 28–30: výběr v `castle_damage_pick.json`, hradby ve stavech 2–3 varianta s rozbitou nárožní věží (`castle_damage.py tower`). Pozor: `build` přestavěl i webp starších hradeb (wall_player15–19), vráceno z gitu.

## [2026-12-10] update | Prapory na hradech znovu – podle toho, kde reálně visí
- Každý prapor visí horním okrajem těsně pod cimbuřím / arkýřovou římsou (u nestavebních hradů pod okapem nebo z trámu), uprostřed rovné stěny věže nebo brány a celý leží na zdi; nejvýš 2 na hrad.
- `tools/castle_banners.json`: bod má nově i šířku `[u, v, sklon, šířka]` (výška = 2× šířka), prapor tak odpovídá šířce stěny. `CastleBannerData.kt` generuje `CastleBannerSpot`; `CASTLE_BANNER_W/H` zrušeno.
- Pirátská loď (`castle_player_23`) prapory nemá – má vlastní vlajky na stěžních.
- Nový pomocník `tools/castle_banners_grid.py <složka> [prapor]` – zvětšený hrad s jemnou mřížkou 0.01 pro výběr míst.


## [2026-12-13] feature | Kampaň: citadela 5–10 a Dračí impérium, arty Válečné rady, dosednutí karty

- Kampaň: 16 soupeřů přestavěno (citadela od Temného Válečníka po Temného Pána, celé Dračí impérium) – balíčky, staty, popisy (cs/en, deckbuilder.html). Ručně dělaní soupeři a odměny beze změny. Nový test `EngineSimulation.campaignCurve`, simulace počítá s cílem výstavby každé strany zvlášť. Viz [[systems/campaign]].
- deckbuilder.html: výchozí `aiMaxWall` 50 → 40 (jako v Kotlinu).
- Válečná rada `"164"`: vlastní arty voleb `art_rada_utok`, `art_rada_hradby`, `art_rada_zbrane` (ComfyUI, Krea 2, `darkmage`; u útoku pušky figurek opraveny přes `comfy_edit`; `comfy_art_light`). `WAR_COUNCIL_ARTS` v AiDecisions.kt, server beze změny.
- Tik aur Polní tábor / Nemrtvá legie: střela míří na hradbu nebo hrad podle toho, co opravdu ubylo (`BattleFx.auraTicks`, `attacked()`).
- Návrat tažené karty do ruky: kopie dojede na aktuální místo karty ve vějíři, cestou převezme její velikost a natočení (260 ms) a prolne se s ní (90 ms); `DragGhost.land/landScale/landRot/fade`, `cardDragToPlay(handScale)`. Dřív skončila ve 100 % velikosti bez natočení a přeskočila.
- Přechody obrazovek: `ScreenFade` v MainActivity.kt – stránky menu se prolnou (170 ms, stará zůstane pod novou), hra / výsledek / roguelike se jen rozsvítí z černé. Nová obrazovka bez běžící hry patří do `Screen.isPage`.

## [2026-12-15] lint | Kontrola pokynů pro Clauda (prompt-audit)

- `wiki/CLAUDE.md`: `cards.json` se generuje při buildu (`syncCards`), ne ručně; strom složek bez neexistujících `cards/list.md`, `systems/deck-builder.md`, `raw/`, doplněn `cards/catalog.md` a odkaz na `index.md`; `GameViewModel.kt` (velikost písmen); u kroku Ingest bez odhadu „5–15 stránek“.
- `CLAUDE.md`: styl `herolight` na PC v síti chybí – jeho text se píše do promptu.

## [2026-12-22] fix | Server: odpočet tahu, lhůta na návrat, schopnosti, přihlášení správce; testy serveru

- `GameSession.handleAction`: odmítnutá akce (karta není v ruce, málo surovin, druhé zahození) nebo výjimka zastavila odpočet tahu a nic ho nespustilo – soupeř čekal bez limitu. Nově `_ensureTurnTimer` pokračuje se zbývajícím časem.
- `server.js`: `reconnectDeadline` se při novém zápasu maže (po návratu do jedné hry zbývalo v další jen 5 s místo 60). Stejná pasivní schopnost v JOIN se počítá jednou. `/?key=<klíč>` uloží správcovské cookie (dřív jen `/admin?key=`).
- Rarity z 2026-12-10 doplněny do `server/game/card_data.json` a `cards/catalog.md`, popisy 3 karet v deckbuilder.html (vše přes `tools/regen_*.js` a `card_catalog.js`).
- Testy serveru `server/test/` (`npm test`), viz [[systems/online]].

## [2026-12-22] návrh | Škubnutí při prvním efektu karty

- Rozbor příčin z kódu a postup měření a zahřívacího kola v [[proposals]]. Zatím nic neměřeno ani neimplementováno (telefon je u druhého PC).

## [2026-12-22] výkon | Škubání při otevření Tvorby balíčku

- Příčina: `painterResource`/`imageResource` dekódovaly v hlavním vlákně obrázky zvětšené podle hustoty (pozadí 1700×925, rámy a vzácnosti 800×1195 kvůli odznaku ceny a drahokamu, art v každém řádku balíčku).
- Oprava v `CardBitmapCache.kt`: `rememberNativePainter` (pozadí v původním rozlišení, cache), `region` (jen výřez odznaku a drahokamu), řádky balíčku sdílí bitmapy s dlaždicemi, `PrewarmMenuImages` je načte po startu. Stejně pozadí bojiště a kampaně. Nová velká pozadí kreslit přes `rememberNativePainter`.
- Měřeno na S23, 5 otevření po studeném startu, nejdelší snímek (medián, ms): ladicí 615/458/306/397/259 · perf před 261/170/55/170/54 · perf po 163/63/56/62/53. První otevření občas vyskočí přes 400 ms (i před úpravou), příčina neznámá.
- Baseline profil vlastního kódu vyzkoušen a zahozen: beze změny (262/169/56/175/54), stejně tak plný překlad `cmd package compile -m speed`. Zahřívací kolo pro první efekt ([[proposals]]) se tu neřešilo.

## [2026-12-22] ui | Animace získání aury a kletby

- Odznak se už neobjeví naráz: `Modifier.auraAppear` v `AuraUi.kt` (620 ms) – aura se složí z jisker a vyskočí, kletba dopadne z dvojnásobné velikosti, otřese se a rozletí se fialové střepiny. Aury z obnovené hry a prodloužení běžící aury (jen „+N“) se neanimují.

## [2026-12-22] ui | Bojiště: stavby usazené do scény, nová pozadí

- Příčina „levitování“: stín jen pod rohem, ostře uříznutá pata, barvy mimo scénu, tři pozadí jen 1200×400.
- Pozadí přemalována (Qwen Edit, stejná kompozice kvůli `BattlefieldAmbience`), zbavena mřížky v tmavých místech, zvětšena 4x-UltraSharp na 2688×896: `drawable-nodpi/castle_background*.webp`. Nástroje `tools/bojiste_usazeni_gen.py`, `tools/bojiste_nasad.py`. Původní soubory jsou v gitu.
- `CastleSeat.kt`: podle spodního obrysu každého stavu poškození spočítá stín, sladí barvy, zapustí patu a přidá porost (`seat_<scéna>.webp`). Hodnoty scén (`SceneLook`) generuje `tools/hrady_usazeni.py export` – neupravovat ručně, po změně pozadí spustit znovu. Náhled bez telefonu: `nove`, `zblizka`.
- Dračí impérium používá `castle_background_vulcan`.
- Tablet SM-T515, táž bitva v citadele, perf: medián snímku 27 ms (původní verze 36 ms, ale soupeř v ní zrovna hrál → jen „není to horší“).

## [2026-12-22] ingest | Kampaň: příběh posledních dvou lokací

- Texty `before` / `after` u soupeřů `cit_*` a `drg_*` v `assets/lang/*.json`, úvod `CampaignIntro.kt`, dovětek v `CampaignResultScreen.kt`. Pravidla souboje v úvodu skládá `campaignRules` z dat, nepsat je do popisků. Balíčky a obtížnost beze změny. Viz [[systems/campaign]].

## [2026-12-22] ingest | Nové sety, prapory, ruby a profilovky

- Sety `castle_player_31–34` + `wall_player24–27`; `21`/`14` (Elfí) a `24`/`17` (dřív Houbový, teď Alchymistický) mají nové obrázky pod stejným ID – uživateli se staré nelíbily. Dávky `tools/art_batches/sety4.json`, `vzhledy4.json`, nasazení `tools/nasad_vzhledy4.py`.
- Prapory i na hradbách: body `wall_*` v `tools/castle_banners.json`. Hradby s vlastními prapory (15, 16, bažiny, citadela, drak) je nemají.
- Server: nové ID v seznamech povolených vzhledů (`server.js`) – bez nasazení serveru se soupeři online ukážou výchozí vzhledy.

## [2026-12-22] oprava | Pád při startu, plameny v pustině, ikona karty

- `DesignFrame` (`MainActivity.kt`): okno změřené jako 0×0 dalo poměr NaN → `Corner size in Px can't be negative` a pád ještě před prvním snímkem (vzácně, starší chyba; zachyceno na tabletu 1× z asi 8 startů). Teď se drží poslední nenulová velikost. Po opravě 12 startů bez pádu; stav 0×0 se nedá vyvolat na povel, takže přímo ověřený není.
- `TorchFlame` v pustině posunuté na pochodně nového pozadí (`GameBattlefield.kt`). Po každé změně `castle_background.webp` přeměřit `flames` i `WASTELAND_TORCHES`.
- `card_icon.png` je dvojice rubů (dřív prázdný černý rámeček).
- Zkouška na tabletu: 12 nových staveb na šesti scénách, stupně poškození 0–3 (trosky, stupeň 4, jen v náhledu). Snímek medián 23–28 ms, 95 % do 46 ms, 637–667 snímků za 11 s.

## [2026-12-22] oprava | Levitující sníh u hradu

- Nahlášeno na zimní mapě (Vlčí klan, `castle_player_33`): závěj visela vlevo od hradu. Dvě příčiny v `CastleSeat.kt`: okraj střechy se počítal jako pata a porost se dělal jen pro nepoškozený hrad.
- `contour()` u hradů vynechá skok v obrysu (převis), u hradeb ne – ty jsou odstupňované správně. `Seat.fronts` a `frontY` jsou pro každý stupeň poškození, při změně se prolnou.
- Stejné pravidlo v `tools/hrady_usazeni.py`. Ověřeno v náhledu (stavy 0–4) a testy (136), na tabletu zatím ne.

## [2026-12-22] ingest | Malované textury efektů a Pijavice

- Jednobarevné ovály a obdélníky nahradily obrázky `fx_val`, `fx_hromada` (`earthwork`, `undermine`), `fx_prikop` (`moat`, pruh ohnutý sítí do půlkruhů), `fx_louze` (tůň hydry), `fx_stranka` (`tome`). Zdroje z ComfyUI (krea + darkmage) barví a ořezává `tools/fx_textury.py`; styl darkmage sám barví hlínu i papír do modrozelena.
- Pijavice (176): při zahrání `leechThrow` (`fx_pijavice` letí, zakousne se do hradu a zaleze), sání `leechTick` zůstává jen pro tik kletby.

## [2026-12-22] release | v0.10.13 (versionCode 44)

- Popisek odznaku aury/kletby bere jen část karty od klíčového slova (`auraPart` v `AuraUi.kt`, test `AuraPartTest`).
- Opravené obrázky `citadela_lucistnik`, `citadela_carodej`, `citadela_nekromant`: Qwen Edit celého obrázku, do originálu vložené jen opravené místo s měkkým okrajem (krea inpaint nechával znatelný čtverec).
- Zvýšená verze a uzavřený CHANGELOG. `PROTOCOL_VERSION` beze změny.

## [2026-12-22] fix | Závěje přes hrad na zimní mapě
- `CastleSeat.kt` (`growthOf`) a náhled `tools/hrady_usazeni.py`: trs patří k zemi pod svým středem. Kde stavba sahá blíž k divákovi (přední věž), je trs schovaný za ní; dřív se široká závěj od zadní zdi kreslila i přes věž.
- Zima má strop výšky závěje `top` = 6 % stavby (nezakryje bránu) a nejbližší roh stavby má vlastní trs vždy.
- Kontrola: náhled všech 33 hradů na zimní mapě, 137 testů bez chyby.

## [2026-12-22] change | Limit kol 99 → 60
- `ROUND_LIMIT` v `GameState.kt` a `GameSession.js`, texty pravidel a výsledků v cs/en a `LanguagePack.kt`. Server dřív končil už na začátku 99. kola, teď se poslední kolo dohraje jako offline. Online platí až po nasazení serveru.
- Důvod: nekonečné řetězení Chaotické replikace. Podklad níže.
- `EngineSimulation` (pacing, randomModeSettings) nově vypisuje, kolik her přesáhne 40–99 kol.
- Constructed (14 šablon, 250 her na dvojici): nejdelší hra 41 kol. Super náhodný (6000 her): přes 45 kol 17 %, přes 50 2,6 %, přes 55 0,15 %, přes 60 0,02 %.

## [2026-12-22] balance | Prokletí 3 → 4 magie
- Karta 107 byla na svou cenu moc silná (rozhodnutí autora hry, bez simulace). Efekt beze změny. Přegenerováno: card_data.json, deckbuilder.html, catalog.md, cards.json.

## [2026-12-22] fix | Vysvětlivka kletby
- `curseKeyword` (cs, en, `LanguagePack.kt`) už netvrdí, že kletba zabírá místo pro aury – od 2026-12-06 má každá skupina vlastní 3 místa. Opraveno i v [[mechanics/auras]] a [[mechanics/mines]].
- [[proposals]]: 9 návrhů karet na podporu aur a kleteb (čeká na výběr).

## [2026-12-22] art | dávka aury_kletby_2 (tools/art_batch.py)

- Lovec duší: Side view medium shot of a gaunt hooded hunter in dark red leather drawing a black iron crossbow, a ghostly violet soul being pulled along the bolt like a ribbo… (krea, varianta 2, seed 457029034741) + reflektor.
- Praporečník: Low angle shot of a tall torn golden war banner with a glowing sun emblem planted on a rocky hilltop, held by one armoured soldier seen from behind, radiant gol… (krea, varianta 2, seed 921913142351) + reflektor.
- Runový kameník: Close view of a mason's two sturdy hands with a hammer and a chisel carving a large glowing golden rune into a massive grey stone block, stone chips and golden … (krea, varianta 2, seed 1033071499939) + reflektor.
- Prokletá brána: Frontal wide shot of a massive ancient stone castle gate with a spiked iron portcullis shaped like a snarling fanged mouth, sickly purple curse mist pouring out… (krea, varianta 3, seed 836225668528) + reflektor.
- Kniha kleteb: Top-down macro of an open ancient spell book bound in black cracked leather with iron thorns, bright blue magic flames and three small screaming ghost skulls of… (krea, varianta 1, seed 460560685352) + reflektor.
- Probuzení run: Wide shot of a circle of tall standing stones on a snowy moor at night, every stone covered with blazing bright blue glowing runes, a pillar of blue magic light… (krea, varianta 1, seed 909551166712) + reflektor.
- 512×512 do `res/drawable`, miniatury `server/art/*.webp` 80×112, `artScale = 0.80f` bez posunů ořezu.

## [2026-12-22] feat | Šest karet na podporu aur a kleteb (188–193)
- Lovec duší, Praporečník, Runový kameník, Prokletá brána, Kniha kleteb, Probuzení run; efekty a pravidla v [[mechanics/auras]]. Animace a zvuky z existujících efektů.
- Oprava: Zrcadlo / Klon, který kopíroval prázdné Zrcadlo / Klon, se zacyklil (server i aplikace). Našly to náhodné hry, chyba byla starší než nové karty.
- `tools/regen_sim_db.js` zná i dřív chybějící efekty (Očista, náhodné kletby, Kostlivci do ruky…).
- `EngineSimulation`: kódy `CASTC` (vyber kletbu), `CASTA` (vyber auru), `CASTD` (z balíčku); efekty se ve specifikaci spojují `+`. Opakovaný běh s jinými proměnnými potřebuje `--rerun`.
- Síla v Super náhodném (6000 her, 2 kopie proti prázdné, ±1,3, celá hra / tempo): Lovec duší +14,9 / +7,4 (Kostlivý vojevůdce +12,6 / +6,7, Válečný kněz +10,6 / +6,5), Lovec s útokem 8 +14,4 / +5,0; Runový kameník +11,7 / +7,2 (Cech stavitelů +6,3 / +3,9); Prokletá brána +7,3 / +3,3; Kniha kleteb +5,4 / +2,4 (Kniha zaklínadel +6,6 / +2,4); Praporečník +4,7 / +1,0 (Ogr +7,6 / +4,1); Probuzení run +2,0 / +1,6, za 3 magie +3,7 / +3,6. Karty se zahozením AI podceňuje.

## [2026-12-22] art | dávka aury_kletby_2b (tools/art_batch.py)

- Lovec duší (lucerna): Medium shot of a gaunt hooded hunter in dark red leather raising an iron lantern on a chain, a screaming ghostly violet soul is being sucked into the lantern as… (krea, varianta 1, seed 697909673196) + reflektor.
- Runový kameník (úder): Close side view of a stonemason at work: the left fist holds a short steel chisel upright, the sharp lower end of the chisel stands in a glowing golden rune car… (krea, varianta 3, seed 111361750727) + reflektor.
- 512×512 do `res/drawable`, miniatury `server/art/*.webp` 80×112, `artScale = 0.80f` bez posunů ořezu.

## [2026-12-22] art | dávka aury_kletby_2 (tools/art_batch.py)

- Lovec duší: Side view medium shot of a gaunt hooded hunter in dark red leather drawing a black iron crossbow, a ghostly violet soul being pulled along the bolt like a ribbo… (krea, varianta 5, seed 34526084303) + reflektor.
- 512×512 do `res/drawable`, miniatury `server/art/*.webp` 80×112, `artScale = 0.80f` bez posunů ořezu.

## [2026-12-22] art | Lovec duší a Runový kameník – oprava
- Lovec duší: původní obrázek s tmavou kovovou kuší, `comfy_edit` odstranil jen šipku trčící u hlavy (varianta 6 v dávce `aury_kletby_2`); verze s lucernou a s jednodušší dřevěnou kuší zamítnuty. Runový kameník: nový obrázek (dávka `aury_kletby_2b`, varianta 3), kladivo míří shora na dláto.

## [2026-12-22] art | dávka aury_kletby_2 (tools/art_batch.py)

- Lovec duší: Side view medium shot of a gaunt hooded hunter in dark red leather drawing a black iron crossbow, a ghostly violet soul being pulled along the bolt like a ribbo… (krea, varianta 6, seed 636296358125) + reflektor.
- 512×512 do `res/drawable`, miniatury `server/art/*.webp` 80×112, `artScale = 0.80f` bez posunů ořezu.

## [2026-12-22] change | Praporečník a Probuzení run (uživatel)
- Praporečník (189): útok 6 → 8. Probuzení run (193): zahození zamíchá 2 karty s aurou (dřív kleteb – omyl v zadání). `RandomAuraCard` má `count` a `toHand`.

## [2026-12-22] ui | Tvorba balíčku: miniatury; tlačítka v jednom stylu
- Miniatury v seznamu balíčku: 168 karet má vlastní výřez (`listBiasX/Y`, `listScale` v `CardPresentation.kt`), aby byla vidět hlava / hlavní předmět. `deckListBias` nezmenšuje pod 1 (dřív prázdný okraj). Přehled všech: `python tools/deck_thumbs.py`.
- Všechna tlačítka na `ObsButton` (obsidián a bronz): kampaň, dialogy Tvorby balíčku, rozhodnutí, mulligan, konec hry, log, roguelike, profil, tutoriál. Hlavní akce bronzová (`primary`), nebezpečná červený text. Zůstala tlačítka Arény, hlavního menu a kovaná tlačítka obchodu / online lobby. Smazáno: `FantasyButton.kt`, `PlainButtonWithIcon`, `FilterChip`, `PanelActionBtn`.
- Emoji pryč z tlačítek a hlášek (mulligan, nastavení, log, chybové hlášky serveru).
- Návrhy pozadí Tvorby balíčku: `python tools/deckbuilder_bg.py gen|mock`, ukázky v `design/deckbuilder_pozadi/` – čeká na výběr uživatele.

## [2026-12-22] release | v0.10.14 (versionCode 45)
- Karty 188–193, výřezy miniatur, jednotná tlačítka, limit 60 kol, Prokletí za 4 magie. `PROTOCOL_VERSION` beze změny.

## [2026-12-22] fix | Černé probliknutí při startu hry
- `ScreenFade` (MainActivity.kt): stránka menu zůstane vykreslená pod hrou, dokud se hra nerozsvítí. Dřív byla hra při prvním dlouhém snímku průhledná nad černou (emulátor asi 160 ms). Po „Zkusit znovu“ z výsledku se dál rozsvěcí z černé – výsledek čte soupeře nové hry.

## [2026-12-22] change | Probuzení run ze hry, Rozhodnutí ze 4, vlastní animace nových karet, střed tlačítek bojiště
- Probuzení run (193) nabízí aury z celé hry, ne z balíčku. `fromDeck` a `castChosenAura` (klient) zrušeny, volbu provede `applyEffects`. `DecisionCastAura` nabízí 4 možnosti jako ostatní Rozhodnutí (188, 190, 193); jen při plných místech méně (nabízí se obnovení toho, co na cíli je).
- `BattleFxEffects7.kt`: vlastní animace karet 188–193. Lovec duší: kuše, šíp a duše vytržená z hradu na řetězu; Praporečník: prapor a vojsko; Runový kameník: palička vyseká runy do kamene; Prokletá brána: brána s fialovým světlem a mlhou; Kniha kleteb: tři duše nad knihou, jedna letí do ruky; Probuzení run: tři menhiry a sloup světla.
- Nové sprity `fx_kuse`, `fx_duse`, `fx_brana`, `fx_prapor`, `fx_runak` (ComfyUI krea, složka `fx_aury`; model zimage na serveru už není).
- Tlačítka menu, log a konec tahu posunuta o 6 / 5 dp dolů na střed kamenné zdi (offline i online).
- Návrhy ohraničení hratelných karet a odznaků aur: `tools/ohraniceni_nahled.py` → `design/ohraniceni/prehled.png` (nic nenasazeno).

## [2026-12-22] fix | Zeď bojiště na tabletu, miniatura Rychlé magie
- `ArenaStoneEdge()` (ArenaLayout.kt, offline i online): kamenná zeď se ořezává na herní plochu. Na tabletu přečnívala o 14 dp do černého pruhu, takže tlačítka menu, log a konec tahu neseděla na jejím středu.
- Rychlá magie (037): nový výřez miniatury v seznamu balíčku, je vidět celá hlava komety.
- Probuzení run (193): kratší text „Rozhodnutí: Spusť 1 auru ze hry.“, efekt beze změny.

## [2026-12-22] art | dávka niceni_aur (tools/art_batch.py)

- Bořitel svatyní: Low angle dynamic shot: a hulking barbarian warrior in fur and black iron shoulder plates brings a huge iron maul down onto a small ancient stone shrine, the sh… (krea, varianta 4, seed 98047370769) + reflektor.
- Zloděj run: Extreme close-up macro shot of two hands in worn black leather gloves prying a palm-sized glowing emerald rune stone out of a carved socket in an old stone alta… (krea, varianta 1, seed 539389951518) + reflektor.
- 512×512 do `res/drawable`, miniatury `server/art/*.webp` 80×112, `artScale = 0.80f` bez posunů ořezu.

## [2026-12-22] feat | Karty 194–195, přetahování v Tvorbě balíčku, nové ohraničení

- Karty Bořitel svatyní `"194"` a Zloděj run `"195"` (nový efekt `DecisionStealAura`, klient i server), animace `shrineBreaker()` a `runeThief()` v `BattleFxEffects7.kt`, arty z dávky `tools/art_batches/niceni_aur.json`.
- `DrawAuraCard` (Praporečník) už nemá náhradní lízání: bez karty s aurou v balíčku nelízne nic.
- `DeckDrag.kt`: přetahování karet mezi albem a balíčkem. Pohyb vlevo v albu vždy listuje, i když se karta mezitím zvedla podržením. Nad balíčkem se karta mění v řádek seznamu. Album otočí stránku už po potažení o 15 % šířky (`snapPositionalThreshold`).
- `CardGlow.kt` + `tools/ohraniceni_textury.py`: světlo zespodu místo čar kolem karet; `forgedRing` v `AuraUi.kt`: kovaný prsten odznaků, číslo kol se kreslí nad ním.
- Pozadí Tvorby balíčku `db_bg_kuze.jpg` (dřív `db_bg_obsidian.jpg`, kopie v `design/deckbuilder_pozadi/`).
- `ArenaStoneEdge()`: zeď se ořezává na plochu hry, na tabletu už nepřesahuje do černého pruhu (tlačítka proto vypadala mimo střed).
- `seat_savana.webp` ztlumena (`ztlum()` v `tools/hrady_usazeni.py`): světla porostu 127 → 74, zem kolem má 80. Ostatní scény ladí.

## [2026-12-22] ui+online | Animace po Rozhodnutí, světlo karet, kamínky odznaků, citlivost přetahování
- `BattleFxHost.deciding(mine)`: karta s rozhodovacím efektem (`CardEffect.isDecision`, i přes Zrcadlo/Klon) po dopadu čeká, dokud se vybírá; životy drží, `BattleFxClock.pending` se na tu dobu uvolní. Offline `GameViewModel.decisionOpen`, online `OnlineLobbyViewModel.decisionOpen` / `oppDeciding`. Pojistka `DECISION_MAX_MS` 180 s. Válečná rada (C40) má dál vlastní čekání.
- Server posílá soupeři novou zprávu `OPPONENT_DECIDING` (viz [[systems/online]]); starší klient ji ignoruje, PROTOCOL_VERSION beze změny. **Projeví se až po nasazení serveru.** Test v `session.test.js`; mezi dvěma zařízeními online neověřeno.
- Odznaky aur i kleteb: kamínek v barvě `costType` zdrojové karty (`forgedRing(gem, …)`).
- Ruka: mimo můj tah ztmavené všechny karty. Světlo kreslí `ArenaHand` mimo texturu karty (`cardGlow(color, flow)`, dvě zrcadlené záře se střídají, 5,2 s dokola), karta má jen proužek na hraně (`cardRim`) jako karta na stole. Bez tažení (`dragMode` vypnutý) svítí karta sama, bez pohybu.
- `PlayedCardSlot`: rám z `tools/mini_ramy.py` (`mini_frame_*`), místo rudého obrysu a kroužku ceny.
- `DeckDrag`: podržení 320 ms, karta se zvedne až po 16 dp, vodorovný tah začatý v pásu 16 % výšky karty u mezery mezi řadami listuje oběma směry; z balíčku jen jasným tahem vlevo.

## [2026-12-22] ui | Plynulejší světlo pod kartami v ruce
- `cardGlow(flow)`: dýchání okraje šlo přes velikost zaokrouhlenou na celé pixely → poskakovalo. Teď měřítko ve zlomcích pixelu a záře obíhá kartu ve čtyřech zrcadleních (vždy dvě sousední, cos²/sin²), jádro se kreslí jednou (3 obrázky na kartu místo 4), oběh 7 s. Výpočet snímek po snímku: největší změna proti mediánu 57× → 1,9×.
- Vějíř odhozených karet (`PileCard` i vrchní karta): světlo `cardGlow` + `cardRim` místo obrysu. Offscreen vrstva je až za světlem – předtím ho ořízla na rozměr karty a zbyla jen čára.
- Spálená / ukradená karta z ruky (`FlightOverlay`, duch karty): oranžové / fialové světlo `cardGlow` + `cardRim` místo silného obrysu, u líce i rubu.

## [2026-12-22] ui | Kovaná tlačítka (varianta C, drápy na všech, hlavní akce žár)
- `ForgedUi.kt`: `Modifier.forged(Forged.IDLE/EMBER/OFF)` kreslí devítidílně širokou desku (`btn_kov*`) nebo čtvercovou (`btn_ctverec*`, pod poměr stran 1,6), stín a záři ze skvrny `btn_svit`; `forgedField()` = textové pole bez drápů (`btn_pole`); `ForgedArrow` = hrot místo znaku šipky; `ForgedText` = zlatý přechod a stín jako zvláštní text (stín z TextStyle přebíral barvu přechodu). Textury dělá `tools/tlacitka.py`.
- Drápy přesahují rozměr tlačítka, proto kolem něj nepoužívat `Modifier.alpha` < 1 (ořezává); vypnutý stav je `Forged.OFF`, ne průhlednost.
- `ObsButton`: nové kreslení, verzálky, dlouhý text se zmenší (`shrinkToWidth`), úvodní „←“ je hrot; zrušené parametry `radius` a `disabledAlpha`. `obsidianTile` zrušen, filtry (`IconChip`, `RarityChip`, `CostChip`, `PageArrow`) používají `forged`. Šablony už nejsou `primary`. `ForgedButton` (obchod, online) je jen obal nad `ObsButton`.
- Beze změny: tlačítka na bojišti (`arena_btn_*`), kulaté medailony v menu.
- Panely: `forgedPanel()` (rám s drápy `ram_drapy`, hrany ze zrcadlených dílů) nahradil `obsidianPanel`; řádky balíčku a dlaždice v profilu mají `forgedEdge()` (`ram_tichy`, bez drápů), štítek ×N `forgedField()`. 
- **Malované textury místo hladkých ploch** (uživatel: „zbavit se uhlazených textur“): `obsidianSurface` kreslí přes přechod kresbu kamene `kov_kamen` (bezešvá, pevné měřítko 190 dp, na různých deskách posunutá). Textury `kov_kamen` a `kov_pruh` nesou jen světla a stíny v průhlednosti, takže fungují na jakékoli barvě. Zdroje z krea (seedy v `tools/tlacitka.py`), podklady v `design/tlacitka/podklady/`.
- Nové v `ForgedUi.kt`: `forgedPlate` (štítek, počítadlo), `forgedTag(barva)` (ikony stavu na kartě a v logu), `forgedClaws` (rám s drápy přes obrázek), `forgedDisc` / `forgedHoop` (kroužek pod číslo / kolem portrétu), `forgedGauge` (zkušenosti, questy, suroviny), `forgedGlow`, `drawForgedRod` (oddělovač, pruh „Tvůj tah“), `drawVein` (sloupce mana křivky). Barva v parametru `light` prohřeje kov (vybraná položka = `ForgedWarm`).
- `bronzeRim`, `bronzeCorners`, `drawStatusGlow` a `drawRarityGlow` zrušeny; záře karet kampaně, odměn a karet v katalogu dělá `cardGlow`. Pod zamčenou (průsvitnou) kartou musí být černý podklad, jinak záře prosvítá. Nepoužitý `BuyTile` v obchodě smazán.
- Zůstává hladké: přerušovaný obrys prázdného místa na bojišti a při tažení karty, prstence portrétů na bojišti.
- **Klidná okna (2026-12-22 večer, má přednost před body výše):** v telefonu působil kovový rámeček na každém prvku jako šum. Nově má kov jen okno samo, tlačítka a zapnutý filtr:
  - Profil, Nastavení, Žebříček: `dialogFrame` + `DialogTitle` jako úvod před bossem; Nastavení roluje uvnitř rámu. Pravý sloupec Tvorby balíčku je v `dialogFrame(34.dp)`.
  - Uvnitř okna `calmTray()` = zapuštěné tmavé pole bez rámečku (dlaždice, řádky, složení balíčku); `forgedField` a `forgedPlate` kreslí totéž. Ukazatele, posuvník a rolovací lišta jsou hladké (`drawGauge`), medailony hladký bronzový kroužek (`forgedDisc`).
  - `BronzeDivider` je zase tenká linka s kosočtvercem (kovaný prut se uživateli nelíbil), textura `kov_oddelovac` zrušena.
  - Deska oken a dialogů: vyzkoušena tmavá i světlá, uživatel vybral **světlou** (`mulligan_bronz` beze změny); zkušební přepínač odstraněn.
  - Filtry v Tvorbě balíčku (ploché tmavé čtverečky) se nelíbí. Návrhy A medailony / B skupiny na bronzové desce / C jen ikony: `design/okna/navrh_filtry.png`, zkušební kód `design/okna/filtry_zkouska/`. Vybráno **B**: skupiny (`FilterGroup`), hledání i zámek na `bronzeStrip()` (pruh z `mulligan_bronz` v tenkém rámečku), zapnutý filtr `Forged.EMBER`.
  - Ohraničení obrázku v Tvorbě balíčku: návrhy A tenký kov / B kov s drápy / C bronzová linka v `design/okna/navrh_okraj.png` (zkušební kód `design/okna/okraj_zkouska/`). Vybráno **B** s podmínkou, že sedí přesně: textura má kolem kovu 3 dp průhledný okraj, obrázek proto končí 4 dp od kraje pod kovem (`DbBackground`, obsah odsazen o `DbFrameInset`). Platí i pro odměny v roguelike.
- **Barevné obrysy pryč (2026-12-22):** cíl tažené karty = `cardGlow` kolem místa (slabý v klidu, sílí nad cílem, rudý když nestačí suroviny), placená surovina = světlo pod ikonou, prázdný odhazovací i dobraný balíček = `EmptyCardSlot`. `DialogTitle` dlouhý nadpis zmenší (`shrinkToWidth`).
- **Kletba z Prokleté brány:** efekt `gateCurse()` (`BattleFxEffects7.kt`), spouští `BattleFxHost.gateCurses` – offline podle `PlayerState.gateFired`, online podle nové kletby na tom, kdo hrál kartu (server `gateFired` neposílá). Odznak kletby čeká na dopad (`heldCurses`). Textury `fx_brana`, `fx_brana_hlava` podle artu karty.
- **Otevírání balíčků (`PackOpening.kt`):** pozadí `pack_pozadi`, puklý balíček `pack_puklina` (Qwen Edit z `pack_art`, stejný obrys – odkrývá se maskou ze středu podle držení), paprsky `pack_paprsky`. `makeShards` = Voroného buňky zrcadlené podle spáry, takže polovina od poloviny pukne přesně spárou; po `SPLIT_S` výbuch. Světla se přičítají (`BlendMode.Plus`). Zvuky viz [[systems/card-sounds]].
- **Bublina odměn (`RewardToastOverlay.kt`):** `dialogFrame(26.dp)`, ikona ve `forgedDisc`, nová úroveň s `forgedGlow`. Štítek NOVÁ v balíčku na `bronzeStrip`.
- **Tutoriál:** `forgedGlow` má vyplněný střed, nad kartou ji zakrýval -> karty mají `tutorialCardGlow` (světlo jen kolem, střed vyříznutý).
- **Neviditelná karta po odmítnutém zahrání:** časovač uvolnění `pinnedSources` běžel v `cardDragToPlay` a zanikl, když se tažení vypnulo (další karta do 1,5 s). Přesunut do `FlightOverlayBox`. V Aréně tutoriál pustí k zahrání jen kartu, kterou krok chce.
- **Kampaň:** mapa a lokace sdílejí `CampaignHeader` (pevná výška 72 dp) – různě vysoké hlavičky posouvaly přes `SpaceEvenly` řadu karet o pár pixelů.
- **Fronta karet při lízání (offline):** `PlayQueue.kt` (cena čekajících, co smí do fronty; test `PlayQueueTest`), `GameViewModel.playFromHand` / `runQueue` / `drawingInTurn`; čekající kartu drží `FlightOverlayState.waiting`. V pravidlech zůstává v ruce, dokud se nezahraje – počítá se tedy do limitu ruky. Online beze změny (ruku zamyká server).
- **Verze 0.11.0** (versionCode 46), `PROTOCOL_VERSION` beze změny.
- **Tutoriál (doladění):** `tutorialGlow` je eliptické světlo (obdélník kolem hradu a hradeb rušil), v mulliganu svítí jen karta k výměně, v ruce je barevná jen karta kroku.
- **Balíčky (doladění):** líc karty je složený předem (obrázek po otočení nenaskakuje), záře legendární karty vychází z ní, světlo při puknutí nezhasne.
- **Otevření balíčku bez výbuchu:** `drawShards` = poloviny se rozestoupí (`SPLIT_S` 0,38 s), kusy se uvolňují od spáry a padají na oltář (`ALTAR_DY`), kde vychladnou a zmizí. Nový zvuk `pack_open` / `SoundManager.playPackOpen()`; `pack_burst` už hraje jen `OnlineVersusIntro`. Ztmavení duplikátu má tvar karty.
- [2026-12-23] návrhy | [[navrhy-2026-12-23]]: 18 návrhů, nic není implementováno. Měřeno: velikost zdrojů, vzorek WebP/OGG, šance balíčků, round robin 14 šablon (120 her na dvojici), roguelike 120 runů.

## [2026-12-23] fix | Hudba nehraje přes zvuk jiné aplikace

- `SoundManager`: hudba si žádá audio focus. Když už hraje médium jiné aplikace (`activePlaybackConfigurations` s `USAGE_MEDIA`), nespustí se; zkusí to znovu při návratu do hry nebo při změně hlasitosti hudby z nuly. Hovor nebo jiný přehrávač ji zastaví, po hovoru pokračuje, krátké oznámení ji ztiší (dělá systém).
- Všechny přehrávače hry mají `USAGE_GAME` (`SFX_ATTRS`, `MUSIC_ATTRS`) – nový `MediaPlayer` vytvářet také s nimi, jinak by hra sama sebe považovala za cizí hudbu.
- Sestaveno a testy prošly, na telefonu neověřeno.
- Rozhodnutí k bodům 1–3 v [[navrhy-2026-12-23]]: zmenšení aplikace až před vydáním, šance v balíčku se nemění.

## [2026-12-23] cards | Rarity: 7 karet na epickou, 10 na vzácnou

- Zásada uživatele: epické karty jsou složitější, zajímavější a specifičtější, prosté přidání čísel patří mezi vzácné.
- Vzácná → epická: Lovec duší (188), Runový kameník (190), Kronikář věků (165), Věčný plamen (173), Skrytá bomba (C36), Zamořené krysy (133), Nájezd (C43). Bezedný toulec zůstává vzácný (rozhodnutí uživatele).
- Epická → vzácná: Citadela (032), Královská obnova (085), Pevnost (087), Obranná aliance (062), Zásobník (064), Chaotický štít (C07), Chaos a řád (C11), Zbrojnice (072), Škola magie (073), Válečný trénink (104).
- Obě rarity mají limit 2 kopie, balíčky se nemění. Odvozené soubory přegenerovány skripty (`export_cards_json.js`, `regen_card_data.js`, `regen_deckbuilder_cards.js`, `card_catalog.js`).
- Běžná → vzácná: Chaotická šipka (C45), Zapomenutá poznámka (137), Tajná zásoba (150) – limit klesl ze 3 na 2 kopie, uložený balíček se 3 kopiemi server do online hry nepustí. Vzácná → běžná: Kamenný val (030), Bašta (057) – limit 3 kopie. Ostatní navržené přesuny na běžnou uživatel nechal vzácné.
- Kletby: Kletba cen (121) a Pijavice (176) epické; Strážní věže (183) a Dělostřelectvo (021) vzácné. Prokletí (107) zůstává epické (rozhodnutí uživatele: útok + chaos + ztráta surovin je silné).

## [2026-12-23] ingest | Běžné kletby – Otrávený šíp a Rozbahněná cesta

- `"196"` Otrávený šíp (2 útok, C): `ap(3), aura('BLEED',2,2,true)`. `"197"` Rozbahněná cesta (3 kámen, C): `bw(6), aura('CRIPPLE',2,2,true)` – Kletba (2) podle uživatele. Druhy kleteb jsou stávající (Krvácení, Ochromení), takže odznak ukazuje jejich obrázek; stejný druh se nesčítá, platí vyšší hodnota.
- EngineSimulation `randomModeCards` (6000 her, ±1,3; proti prázdné kartě, celá hra / tempo; supernáhodný | vyvážený): Otrávený šíp +9,1/+6,0 | +12,2/+9,1 (Rychlý útok +5,5/+3,5 | +8,3/+6,3, Krvácení +18,3/+9,1 | +23,1/+14,3); Rozbahněná cesta +4,3/+2,2 | +5,1/+1,9, s Kletbou (1) +3,4/+0,6 | +3,1/+2,6 (Kamenná zeď +4,6/+4,2 | +6,1/+6,2, Základní kámen +5,0/+3,5 | +4,9/+5,4).
- Efekty `poisonArrow()` a `earthwork()` + `mudRoad()` (`BattleFxEffects7.kt`), arty dávka `kletby_2312` (šíp v1, cesta v1, reflektor; první verze zamítnuta, vypadala jako fotka: `art_batch.py` bez `~/Pictures/ComfyWorkflow/styles.json` styl `darkmage` tiše vynechal – styly jsou nově i v `tools/comfy/styles.json` a chybějící styl skript zastaví), zvuky `tools/zvuk_karty_kletby.py`. Na telefonu ani poslechem neověřeno. Test `commonCurses` (ArchetypeCardsTest).
- Měření ceny legendárních (1 kopie, 5000 her, ±1,4, stejné sloupce): Sinister za 6 +8,2/+2,5 | +13,4/+7,6, za 7 +7,0/+2,5 | +11,8/+4,7; Prokletá koruna za 7 +8,8/+0,2 | +16,1/+2,1, za 6 +7,8/+0,5 | +17,8/+1,7, za 5 +8,4/+1,0 | +18,7/+3,7; Temný kodex +1,5/−0,8 | +3,4/−1,8; Chaotická krize −1,2/+0,4 | −0,1/−1,5; Velká sabotáž −0,4/−0,5 | −0,9/+0,6; Bouře chaosu +8,4/+1,8 | +12,9/+7,7. Ceny se zatím nemění.

## [2026-12-23] fx | Animace Otráveného šípu a Rozbahněné cesty

- Otrávený šíp `"196"`: kletba je nově druh `PLAGUE` (Mor) místo `BLEED` – `ap(3), aura('PLAGUE',2,2,true)`. Text, čísla i síla stejné, ale v dalších kolech je zelený jed (`plagueTick`) a odznak Moru místo krve. Běží tedy souběžně s Krvácením, s Morem se nesčítá.
- Rozbahněná cesta `"197"`: `mudRoad()` přepsáno – louže bahna (`fx_louze` přebarvená na hnědou, odlesky), vjede do ní soupeřův zásobovací vůz jako na obrázku karty, zapadne předkem a dvakrát marně protočí kola. Nové sprity `fx_vuz` (bez kol) a `fx_vuz_kolo` (`tools/fx_vuz.py`, krea + darkmage, seed 246613063288). První verze s vojskem (`fx_armada`) zamítnuta – vojsko je okoukané.
- Oba efekty zkontrolovány na snímcích v prohlížeči (přepis do JS nad `design/efekty_karet/ukazka_zdroj.html`), na telefonu ne.

## [2026-12-23] fix | Rám portrétu v úvodu kampaňového souboje

- `CampaignIntro`: obrázek soupeře vyčuhoval zpod rámu. Kov v `ram_drapy` leží 3–7 dp od okraje (vně jsou jen drápy), ale obrázek sahal až k okraji. Rám je teď vně a obrázek o 5 dp menší, takže jeho hrana končí pod kovem.

## [2026-12-23] fix | Kovový rám bez vlnění jasu

- `ram_drapy` a `ram_tichy`: hrana se ve hře skládá ze zrcadlených dílů a světlo uvnitř dílu kolísalo (jas 36→78→36), takže dlouhá hrana pravidelně „blikala“. Nová funkce `even()` v `tools/tlacitka.py` dá hraně po celé délce stejný profil a nechá jen jemnou kresbu; kolísání jasu 20 % → 0 % a 13 % → 0 %. Rohy s drápy beze změny.
- Podklady `design/tlacitka/podklady/` na tomto PC chybí, vyrovnány byly proto přímo hotové webp stejnou funkcí.

## [2026-12-23] fx | Temný kodex se otevírá

- `"185"` pouštěl omylem přesýpací hodiny od Vzpomínky (`memory()`). Nový `darkCodex()` v `BattleFxEffects7.kt`: zavřená kniha se otevře kolem hřbetu, rozsvítí se zelené runy a kruh, 2 karty vylétnou do ruky; 2,55 s. Sprity `fx_kodex`, `fx_kodex_desky` (`tools/fx_kodex.py`, krea + darkmage, seedy 708508883143 a 823552315299).

## [2026-12-23] ui | Ikona poháru a statistiky v profilu

- `trophy_icon.png` nová: starý pohár byl úzký a plný ornamentů, v malém se slil. Nový má široký jasný obrys, je čtvercový (256 px) a zlatý jako `star_icon` (`tools/ikona_pohar.py`, krea + darkmage, seed 886475148843). Platí všude, kde se ikona používá (profil, úkoly, odměny, VS úvod, rogue); reliéf na tlačítku žebříčku (`button_11`) zůstal ze staré.
- `StatTile` v profilu: ikona s číslem na středu dlaždice a popisek na střed pod nimi (dřív popisek vedle ikony, takže jeho délka posouvala každou dlaždici jinam).

## [2026-12-23] audio | Nové zvony ze dvou nahrávek

- `tools/zvuk_zvon.py`: z každé nahrávky uživatele dva po sobě jdoucí údery vcelku i s oběma dozněními (odšuměno, staženo na 3,0 s beze změny výšky). Jasný: Obnova království, Chrám, Renovace, Královská obnova; hluboký: Náhlá smrt, Chaos a řád, Chrám chaosu. `fxs_zvon` = 1 jasný úder, přemíchány i Neprůrazná magie, Oltář světla a Očista. Hradní kaple zůstala (podklad `hradni_kaple_v2.wav` na tomto PC není), legendární odhalení z balíčku také.
- `temple()`: zvon odbíjí 2× místo 3× (0,35 a 1,55 s); u Chrámu odbíjí podle nahrávky (0,35 a 1,82 s, přírůstek hned s prvním úderem) a údery hraje jen zvuk karty (`temple(false)`, cue 0,35), dřív se kryly s údery efektu.
- Hlasitost srovnaná na −13 LUFS, poslechem neověřeno.

## [2026-12-23] feat | Kód balíčku

- `DeckCode.kt`: `DM1-` + za kartu id (3 znaky) a počet (1 znak) + 2 znaky kontrolního součtu. Kód se najde i uvnitř zprávy a malými písmeny. `import()` vynechá nevlastněné kopie, kopie nad limit, pasti a neznámé karty.
- UI: Výběr balíčku → Kód balíčku → Zkopírovat / Vložit (`DeckCodeOverlay`), i pro roguelike; před přepsáním dotaz s výpisem chybějících karet. Kód s víc kartami, než balíček unese, se odmítne. V online lobby tlačítko není.
- Testy `DeckCodeTest`.

## [2026-12-23] ui | Ikona suroviny u ceny, méně pohybu

- `GameSettings.costIcons` (výchozí vypnuto): `CostTypeIcon` vpravo od ceny na kartách v ruce, albu, detailu a miniaturách, ikona i v seznamu balíčku a v logu. Kámen má světlé kolečko.
- `GameSettings.reduceMotion` (výchozí vypnuto): bez otřesů obrazovky a staveb, bez celoobrazovkových záblesků, hodiny menu (pozadí, pochodně) stojí, zlaté karty a záře karet nepulzují. Hodnota otřesu se počítá dál, protože se podle ní časují vibrace.
- `EngineSimulation.deckSearch` umí upravovat i nestavitelské šablony: `ENGINE_SIM_SEARCH_TYPES`, `_MAXDIFF`, `_KEEP`, `_FROM`, `_OUT`, `_FINAL`.
- Zapsána rozhodnutí k návrhům 8 a 10–18 (`wiki/navrhy-2026-12-23.md`); Archmág v `proposals.md` označen jako vyřešený.

## [2026-12-23] balance | Šablony a nové archetypy, AI a Prokletá brána

- `PresetDecks.kt`: upraveny Útočník (6 karet), Chaos (4) a Obránce (5), Sabotér zůstal. Nové: Upíři, Prokletá pevnost, Pekelný nájezd, Hydra, Lovci duší, Krysy a mor, Válečné prapory (21 šablon celkem). AI je v rychlé hře losuje také; do archetypů roguelike soupeřů nepřidány.
- Round robin 21 balíčků, 120 her na dvojici, nová AI: Upíři 73,9 · AI Obránce 73,1 · Aury 66,4 · Pevnost 58,0 · Nájezd 57,8 · Hydra 53,8 · Obránce 48,9 · Lovci 47,1 · Chaos 46,6 · Útočník 43,0 · Krysy 40,9 · Prapory 40,5 · Útočník2 31,4 · Sabotér 20,1.
- Upíři zůstávají silní schválně (uživatel chce hledat příliš silné karty); hlavní podezřelý je Temný přenos (bez dvou kopií −26,5 b.).
- AI: `gatePenalty()` (viz [[systems/ai]]); Pevnost proti staré / nové AI 58,0 / 57,8 %.
- Roguelike, 120 běhů: Učeň 23 %, Rytíř 16 %, Vojevůdce a Noční můra 0 % (ráno 31 / 14 / 0 / 0, rozdíl u Učně na hraně šumu).
- Nabídka šablon má 5 sloupců, aby se 21 tlačítek vešlo na výšku. Na telefonu neověřeno.

## [2026-12-23] release | v0.11.1

- **Verze 0.11.1** (versionCode 47), `PROTOCOL_VERSION` beze změny.

## [2026-12-23] feat | Okno Změny karet, kovaná pečeť, štíty aliance podle artu

- Okno „Změna limitů" je teď **Změny karet**: po aktualizaci ukáže v tvorbě balíčku každou kartu, které se změnila rarita, cena, surovina, síla, Combo nebo účinek. `CardChanges.kt` porovná cards.json s verzí, kterou hráč naposledy odklikl (`filesDir/cards_seen.json`), takže se změny nikam nezapisují ručně. Nové karty se nehlásí.
- Hráč z verze bez uloženého katalogu se porovná s `assets/cards_0_11_0.json` (proto uvidí i rarity z 0.11.1). Čerstvá instalace nehlásí nic.
- „−1" je kovaná pečeť (`RemovedSeal` v `CardChangesOverlay.kt`) místo plochého štítku.
- Oprava: `LIMITS_*_KEY` byly vlastnosti deklarované za `init{}`, v něm tedy null – otisk limitů i hlášení se ukládaly pod stejný prázdný klíč. Teď jsou to konstanty, `migrateLimitKeys()` stará data převede.
- Obranná aliance (062): místo dvou stejných `fx_stit` modrý štít s věží (`fx_stit_vez`) a červený se lvem (`fx_stit_lev`), oba vytažené z artu karty přes Qwen Edit (seedy 925919946641 a 369164828057).
- Ověřeno v emulátoru (přechod ze starých dat, všechny druhy změn, odkliknutí, animace v boji), testy 167/0 chyb.

## [2026-12-23] fix | Online: „Konec combo" bez comba

- `isComboTurn` v `OnlineGameScreen.kt` se řídil jen tím, že poslední karta byla moje. Když soupeř tah přeskočil, zůstala tam karta z minulého tahu. Nově se porovná `playedAtTurn` ze serveru (`myLastPlayTurn`) s aktuálním kolem. Server beze změny.

## [2026-12-23] ui | Online: nové okno statistik hráče

- `OnlinePlayerStatsOverlay` (`GameOverlay.kt`): širší okno, vlevo `ArenaPortrait` + `ArenaBanner`, vpravo dlaždice `StatTile` z profilu, pruh výher a proher `WinLossBar` a pasivní schopnosti s popisem. Nový parametr `bannerSkin`.
- Návrhy zobrazení času tahu a rezervy: `design/cas_tahu/navrhy.png` (A cedulka, B prsten, C tlačítko), vybrána kombinace A + B.

## [2026-12-23] ui | Online: čas tahu a rezerva, stránka „versus"

- Nový `ArenaClock.kt`: `PlayerClock` (čas tahu, rezerva, barva) a `ArenaClock` – oblouk kolem portrétu a cedulka TAH / REZERVA. Hráč mimo tah ukazuje jen rezervu. Podíl se počítá z plných 45 s / 60 s; dřív se po každé zprávě serveru počítal od začátku. Délky musí sedět s `TURN_SECONDS` a `TIMEBANK_SECONDS` v `GameSession.js`.
- Starší rozložení s horní lištou: rezerva má popis („REZERVA 47 s").
- `VsPanel` v `OnlineVersusIntro.kt`: okno `DialogPanel` se jménem na desce, portrét s praporem; výsledky a schopnosti kreslí společný `PlayerStatsBlock` (`GameOverlay.kt`, `compact = true`).
- Nové texty `timerTurn`, `timerReserve` (cs, en).

## [2026-12-23] fix | Online: skákající čas tahu, mód Constructed

- Příčina: `turnNumber` je číslo kola, stejné pro oba hráče. Klient podle něj přiřadil druhému hráči v kole starý `TURN_TIMER` prvního → tah začínal na náhodném čase, klient neposlal `TURN_READY` a server čekal na pojistku 15 s.
- Klient: `TurnTimer`, `withTurnTimer`, `clocks` v `ArenaClock.kt` (párování podle kola i strany). Funguje i se starým serverem.
- Server: `TURN_TIMER` nese `activeSide`; zpožděné stavy comba mají při odeslání aktuální čas. Projeví se až po nasazení serveru.
- Ověřeno: emulátor proti botovi na místní kopii dosavadního serveru (appka strana B), nahrávka obou časů po sekundě; `OnlineClockTest`, 2 testy v `session.test.js`.
- „Rychlý zápas“ → „Constructed“ (versus, statistiky).
- Návrhy umístění času: `design/cas_tahu/umisteni.png`; na zkoušku varianta 3 (společné hodiny uprostřed, `SharedClock`), druhá v pořadí je varianta 1 (medailonky na prstenu).
- Po konci tahu se hodiny hned zastaví (`clockStopAt`), dřív tikaly dál, dokud nový stav čekal na animace.

## [2026-12-23] ui | Změny karet: stálá výška, náznak posouvání všude

- `CardChangesOverlay`: všechny karty mají stejný počet řádků (`lineCount`), okno při posouvání nemění výšku. Řada karet je posunutá o půlku obvyklého volného místa (`centering`), aby byla svisle uprostřed.
- `ScrollRail.kt`: `moreArrows(state)` = ztmavený okraj se zlatou šipkou tam, kde řada pokračuje; `horizontalScrollRail` i pro LazyRow se stejně širokými položkami; `scrollRail(state, reserve = 0.dp)` pro okna, která se rolují jen na malém displeji.
- Doplněno: Změny karet, Rozhodnutí, spálené a ukradené karty, mapa a lokace kampaně, příběh před bojem, bonusy v roguelike, výsledky (kampaň, roguelike, online), detail karty.
- **Pravidlo:** každé nové posuvné místo musí mít `scrollRail` / `horizontalScrollRail` nebo `moreArrows`.

## [2026-12-23] cards | Otrávený šíp má vlastní kletbu POISON

- Dřív sesílal druh `PLAGUE`, takže se ukazoval odznak, název a popis Moru (hrad −3 místo −2) a s Morem se slučoval. Teď vlastní druh `POISON` (2 kola, hrad −2): odznak a log podle karty 196, běží vedle Moru i Krvácení.
- Klient: `PlayerState`, `GameLogic`, `GameViewModel`, `AiEngine`, `AiDecisions`, `AuraUi`, `BattleFxOverlay` (tik zatím stejná animace jako Mor). Server: `cards.js`, `engine.js` – online až po nasazení serveru. Náhodné kletby beze změny.

## [2026-12-23] ui | Detail aury bez vysvětlivky

- `AuraDetail` (`AuraUi.kt`): dole už není vysvětlivka slova Aura/Kletba/Trvalá. Texty `auraKeyword`, `curseKeyword`, `auraKeywordPermanent` odstraněny (cs, en, `LanguagePack`, `AppStrings`).

## [2026-12-23] fx | Svatyně: nová animace

- `shrine()` a `shrineTick()` přesunuty do `BattleFxEffects7.kt`. Svatyňka z artu vyroste před hradbami, zapálí se svíčky, rozzáří krystal, tři světla (kola aury) letí do hradu. Tik: menší svatyňka a jedno světlo.
- Textury `fx_svatyne`, `fx_svatyne_tma` (`tools/fx_svatyne.py`, zdroj `comfy_edit` z `art_svatyne`, seed 628888878900).

## [2026-12-23] fix | Tlačítko „Ukončení hry" jen u skutečného konce

- Server: `GAME_STATE.passEndsGame` (`_passEndsGame` v `GameSession.js`): soupeř už přeskočil s prázdnými balíčky a já v tahu nejednal, nebo jde o poslední tah limitu kol. Se starším serverem pole chybí a tlačítko ukazuje „Ukončit tah".
- Offline: `waitEndsGame`, `aiPassedEmpty` (`GameViewModel.kt`). Změna pravidla: přeskočí-li s prázdnými balíčky nejdřív AI a hned po ní hráč, hra skončí (dřív jen v pořadí hráč → AI). Stejné jako online.

## [2026-12-23] fix | Online: text Rozhodnutí u Magického žolíka a Špehování

- `DECISION_REQUEST` v `OnlineLobbyViewModel.kt` neznal `SmartJoker` a `PeekAndStealHand`, podnapis opakoval nadpis. Záložní text je teď „Vyber jednu možnost".
- **Pravidlo:** nový typ v `DECISION_TYPES` (server) potřebuje text i tady.

## [2026-12-23] ui | Online: čas na medailoncích (varianta 1)

- Společné hodiny uprostřed (`SharedClock`, varianta 3) nahradily medailonky na prstenu: `PortraitClock(clock, me)` a `Medallion` v `ArenaClock.kt`. Kód varianty 3 je odložený v `design/cas_tahu/varianta3_SharedClock.kt.txt`.

## [2026-12-23] ui | Jen Aréna, tažení a ikony vlevo

- Odstraněny volby `dragToPlay`, `cardBadgesLeft`, `arenaLayout` (`GameSettings`, `SettingsScreen`) a klasické rozložení v `GameScreen.kt` a `OnlineGameScreen.kt`. Uložené hodnoty se ignorují.
- Pryč i texty voleb, klasické verze textů tutoriálu a `waitingTurn`, `timerTurn`, `timerReserve`.
- Smazány `NewTopBar` a `NewPanelButton`. `HandPanel`, `NewResourcePanel` a `NewBattlefield(arena = false)` zůstaly jen kvůli `ReplayOverlay`, který se ve hře nikde neotevírá.

## [2026-12-23] cards | Rozbahněná cesta má vlastní kletbu MUD

- Dřív sesílala druh `CRIPPLE`: odznak, název a popis Ochromení (−3 místo −2) a s Ochromením se slučovala. Teď vlastní druh `MUD` (2 kola, poškození −2), běží vedle Ochromení a postihy se sčítají (spolu −5).
- Je v `LINGER_AURAS` (odznak „0" do konce tahu) a `undoTurnBonus` (Očista vrátí jen její postih). Tik `crippleTick(halo, rune)` v barvě bahna. Není v `RANDOM_CURSES`. Online až po nasazení serveru.
- **Pravidlo:** karta s kletbou jiné síly než původní potřebuje vlastní druh, jinak odznak ukazuje cizí kartu.

## [2026-12-23] fix | Odměna po remíze má nadpis Remíza

- `recordGameResult(draw = …)` v `PlayerProfileManager.kt`: bublina odměny po remíze (online i offline) má text `rewardDraw` a ikonu hradu místo „Prohra" s lebkou. Výše odměny je stejná jako za prohru. Offline remízu pozná `GameResult?.isDraw`.

## [2026-12-23] release | v0.11.2

- **Verze 0.11.2** (versionCode 48), `PROTOCOL_VERSION` beze změny. Online kletby `POISON` a `MUD`, `passEndsGame` a nové časovače potřebují nasadit server.

## [2026-12-23] fix | Online: čas soupeře visel na 45 s

- Hlášeno ze zápasu na ostrém serveru. Nový tah stojí, dokud klient hráče na tahu nepošle `TURN_READY` (po animacích). V pomalém emulátoru běží efekty zpomaleně, takže rozhodla až pojistka: změřeno 15,0 s ve dvou tazích, bez animací 2 s.
- Server: `TURN_READY_MAX_MS` 15 → 8 s. Klient: `PlayerClock.waiting` – do rozběhnutí odpočtu je prsten šedý a medailonek s časem tahu se neukazuje.

## [2026-12-23] ui | Prázdná místa pro pasivní schopnosti

- `ArenaStatLine` (`ArenaLayout.kt`) kreslí vždy `PassiveAbility.MAX_ACTIVE` míst; nevyužitá jsou prázdné tmavé kroužky. Lišta je u obou hráčů stejně široká a počet karet v ruce se neposouvá podle počtu schopností. Platí offline i online.

## [2026-12-23] online | Statistiky hráčů jsou po zápase aktuální

- `GAME_OVER` nese `myStats` a `opponentStats` (hodnocení, výhry, prohry, remízy, hry) už se započtenou hrou, i při opětovném poslání po reconnectu (`_statsAfter` v `GameSession.js`). Klient jimi přepíše `matchInfo` a `opponentRating`, takže okno statistik po klepnutí na portrét neukazuje skóre ze začátku zápasu.
- Vyžaduje nasadit server; se starším serverem zůstane skóre ze začátku zápasu. `PROTOCOL_VERSION` beze změny.

## [2026-12-23] sound | Bouře chaosu: skutečný hrom

- `boure_chaosu.wav` (2,6 s) a nový zvuk dopadu `FxSnd.HROM` (`fxs_hrom.wav`, 0,5 s) ze stažených nahrávek blesků (podle názvů souborů z Pixabay). Sestaví je `tools/zvuk_blesky.py`; zdroje jsou v `design/zvuky/blesky` (mimo git).
- `BattleFx.storm` pouští `HROM` u každého z osmi úderů místo elektrického `BLESK`, poslední je nejhlasitější. `CARD_CUES["C06"]` = `cue(0.55, 0.05)`. Ostatní karty mají dál `BLESK`.
- Delší než běžných 1,5 s schválně: efekt trvá 2,5 s.

## [2026-12-23] ingest | 6 praporů a 6 profilovek

- Prapory `banner_spider`, `storm`, `boar`, `hourglass`, `frost`, `scorpion` (každý s jiným spodním střihem) a `player_icon_44`–`49` (kočka, ropucha, šašek, krystaly, lich, pavouk). Dávka `tools/art_batches/vzhledy5.json`, nasazení `tools/nasad_vzhledy5.py`, přehled `design/art_review/vzhledy5.png`. Vybral uživatel; orkyně a paladinka vyřazeny.
- Černý znak na pruhovaném podkladu zaniká (první škorpion) – znak dávat na jednobarevnou látku.
- Server: nové prapory v `KNOWN_BANNERS` – bez nasazení uvidí soupeř online náhodný prapor. Profilovky bere podle vzoru.

## [2026-12-23] art | dávka pavouci (tools/art_batch.py)

- Obří pavouk: Oil painting, low angle view of one colossal hairy black spider climbing over the broken battlements of a stone castle tower at night, its long front legs gripp… (krea, varianta 2, seed 80790453512) + reflektor.
- Pavoučí síť: Oil painting, extreme close-up of a knight's steel sword and gauntlet stuck fast in a thick sticky spider web stretched across a dark stone archway, taut pale s… (krea, varianta 1, seed 651978795280) + reflektor.
- 512×512 do `res/drawable`, miniatury `server/art/*.webp` 80×112, `artScale = 0.80f` bez posunů ořezu.

## [2026-12-23] ingest | Obří pavouk (198) a Pavoučí síť (199)

- Podmínka `OpponentCursed` (server i klient), kletba `WEB` (`webbedTurn`: tah skončí první kartou i po combu; platí i pro rozhodnutí a AI). Efekty `BattleFxEffects8.kt` (`giantSpider` – druhé kousnutí jen s `FxRun.bonus`, `webShot`, `webTick`), sprite `fx_pavouk.webp`.
- Simulace proti prázdné kartě (celá hra / tempo, ±1,3): super náhodný – Obří pavouk +7,9 / +2,8, Pavoučí síť −0,3 / −1,6, Silný úder +11,0 / +6,8. Balanced – pavouk +10,5 / +5,6, síť +1,4 / −4,3, síť za 2 +4,0 / +0,9, síť s útokem 6 +4,5 / −0,3, Silný úder +15,4 / +9,4. Samotná kletba sítě v náhodných balíčcích nemá měřitelnou hodnotu (útok 4 za 3 bez kletby: +1,5 / −3,0).

## [2026-12-23] ui | Log: co karta způsobila, hodnota po zahrání

- `PlayNotes.kt`: `PlaySnapshot` porovná aury před kartou a po ní; `Card.playedValue` nese závorku do slotu, historie i logu. Online posílá server v `lastPlayedCard` pole `pv`, `pvBonus`, `casts`, `gate`, `auras`, `cleansed`; `got` (karty kleteb do ruky) jen majiteli (`_lastPlayedFor`). Karty zamíchané do balíčku se nevypisují nikomu.
- Textové řádky serveru o Nekromantovi a Očistě nahradila poznámka u karty. Vyžaduje nasadit server; `PROTOCOL_VERSION` beze změny.

## [2026-12-24] fix | Online: odhazovací balíček, ukončení tahu, zvuky, Krvavý měsíc
- `OnlineLobbyViewModel`: server posílá `lastPlayedCard` i v dalších stavech (nový tah, po Rozhodnutí). Když ji ve slotu vystřídala ztráta (bomba, Likvidace), klient ji už podruhé neukáže (`shownPlay` = karta + kolo + akce).
- Příčina „nemohu ukončit tah“: tlačítko viselo na `canAct` (tedy i `handLocked`) a klepnutí hned po zahrání karty se ztratilo; odpověď na kartu navíc může stát ve frontě za animacemi. Tlačítko teď řídí `canEnd`; klepnutí počká na odpověď serveru přečtenou hned při přijetí (`cardAnswered`, `serverMayEnd`) a pak odejde `END_TURN`.
- Konec tahu: `endTurnSent` – tlačítko i ruka zhasnou hned po klepnutí, stav nového tahu dál čeká na doběhnutí animací. Zruší ho stav, kde nejsem na tahu, `GAME_ERROR`, nebo 6 s bez odpovědi. Offline `queueEnd`/`endQueued`: konec tahu během dolízávání nebo s připravenými kartami se provede hned po nich.
- Krvavý měsíc `"C49"`: `bloodMoon` (`BattleFxEffects6.kt`), rudé pozadí a měsíc kreslí `BattleFx.drawBack` podle `skyTo`; stejně krátce `moonTick`. Obrázek `fx_mesic.webp` (`tools/fx_mesic.py`).
- Zvuky `sabotaz.wav`, `valecna_rada.wav` nově z nahrávek (`tools/zvuk_karty_2412.py`), poslechem neověřeno.
- Multiplayer: `MpTable` (`OnlineMpScreen.kt`) – všechny fáze před hrou v `dialogFrame` + `DialogTitle` s `centerFill`, místo nadpisu na místě loga (`MenuHeader`/`MenuBody` zrušeny).

## [2026-12-24] fix | Aury za zahranou kartu platí i v „nultém“ kole
- `DRUMS`, `ZEAL`, `FLOW` přidány do `LINGER_AURAS` (klient i server): po odpočtu na 0 zůstanou do konce tahu a dál dávají surovinu. Aura (2) = zbytek tahu zahrání + 2 celé tahy (dřív 1). AI počítá s tahem navíc. Vyžaduje nasadit server.

## [2026-12-24] balance | Pavoučí síť za 2
- `"199"` cena 3 → 2 útoku (rozhodnutí uživatele; v simulaci za 3 slabá, za 2 v pásmu). Vyžaduje nasadit server.

## [2026-12-24] ui | Démon: animace podle obrázku karty
- `"052"`: nový `demon()` v `BattleFxEffects9.kt` (starý pařát v `BattleFxEffects2.kt` smazán, `fx_sparn.webp` už nic nepoužívá). Trhlina před cílem → démon z ní vyroste → zvedne ruce, nad nimi naroste koule ohně → v 2,02 s zásah (65 %), v 2,32 s plameny z paty stavby (100 %) → propadne se. Celkem 3,25 s.
- Obrázky `fx_demon.webp` (póza z karty) a `fx_demon_ruce.webp` (zdvižené ruce) vznikly úpravou artu karty přes `comfy_edit`; zadání `tools/art_batches/fx_demon.json`, výřez `tools/fx_demon.py` (BiRefNet nechával u plamenů kus pozadí).
- Zvuk karty zůstal; smích začíná, když démon vyrůstá ze země (`cue(0.55, 0.35)`).

## [2026-12-24] balance | Bořitel svatyní má Combo
- `"194"`: přidáno Combo, cena 3 a efekty beze změny (rozhodnutí uživatele – byl slabý). Vyžaduje nasadit server.

## [2026-12-24] ui | Krvavé prapory, parťáci kata, animované profilovky, kladivo Bořitele
- Prapory `banner_axes`, `banner_sword`, `banner_bloodhand`, `banner_executioner`, `banner_chalice`, `banner_swords`, `banner_redsword`, `banner_deathhead` a profilovky `player_icon_50`–`52` (ComfyUI krea, `tools/nasad_vzhledy6.py`). Prapory jsou i v `KNOWN_BANNERS` na serveru – vyžaduje nasadit server.
- `AvatarFx.kt` (`AnimatedAvatar`, volá ho `AvatarDisplay`): 27 animovaných profilovek, tabulka `AVATAR_FX`. Typy: `Wave` (plamen na síti), žár `avatar_N_zar` (`FLICKER`/`BREATHE`/`FLASH`), odlesk `avatar_N_lesk` jednou za 8–9,5 s, `Mist` (kouř draka 42, mlha havrana 27). Vrstvy dělá `tools/avatar_fx.py`; další profilovka = řádek tam + řádek v `AVATAR_FX`.
- `shrineBreaker` kreslí `I.kladivo` místo `I.palicka`, zednický zvuk odebrán.

## [2026-12-24] fx | Temný mág a Démon po snímcích, hydra bez trhání krků

- **Snímkové postavy:** `tools/fx_snimky.py` z několika namalovaných póz (klouby zadané ručně) dopočítá mezisnímky do `assets/fx/<jméno>/NN.webp` + `frames.txt`. Ve hře je načítá `FxFrames` (BattleFx.kt) až se začátkem efektu na pozadí a po něm je pustí; v paměti je nejvýš jedna sada (mág 19 MB, démon 31 MB). Kreslí je `FxFigure` s `frameAt` (BattleFxEffects9.kt).
- **Démon (052):** 36 snímků, asi 3 s; v tlamě má oheň a stejné zuby jako na kartě. Staré `fx_demon.webp` a `fx_demon_ruce.webp` smazány.
- **Temný mág (L01):** `BattleFxEffects10.kt`, 24 snímků, 6,5 s (s doletem surovin do 7,8 s – server zastavuje čas soupeře nejvýš na 8 s, delší animace by mu ubírala tah). Temnofialové pozadí s vírem = `voidTo` / `voidX`. Generátor maloval rukám čtyři prsty, proto `tools/fx_mag.py` přesazuje jednu správnou ruku do ostatních póz.
- `FX_HOLD_MAX_MS` 4,5 → 8 s, čekání na předchozí animaci 9 → 12 s; test `BattleFxTest` má pro L01 vlastní limit 7,8 s.
- **Hydra (154):** krk se kreslí na síti, spodních 16 % stojí v ramenou a otáčí se až část nad ním.
- Zadání obrázků: `tools/art_batches/fx_mag.json`, `fx_demon.json`.

## [2026-12-24] ui | Oheň, kouř, světla a blesk na profilovkách; znaky praporů pod jmenovkou

- `tools/avatar_ohen.py`: oheň mága (14) a vikinga (16) = simulace stoupajícího plynu, smyčka 64 snímků v mřížce 8×8 (`avatar_N_ohen`). Obrázky 2, 3, 5, 6, 14 bez namalovaného ohně/kouře/světel = `avatar_N_zaklad`.
- `AvatarFx.kt`: nové `Fire`, `Smoke` (lebky 2, 3, 17), `Embers` (jiskry 14, 16, 17, 34), `lights` (okna hradů 5 a 6 ve čtyřech skupinách, každá svítí a zhasíná po svém), `bolts` (hrad 5, blesk jednou za 15 s, střídají se dva). Plamínky svíček se místo houpání do stran natahují a krčí. Hýbe se 30 z 52 profilovek.
- `tools/banner_emblem_down2.py`: znak posunutý pod jmenovku (kryje horních 21 % praporu) u 21 praporů; sekyra kata, meč a blesk navíc zmenšené na 80–87 %. Původní obrázky nových praporů jsou v `design/prapory_puvodni` (mimo git). **Nový prapor musí mít znak až od 26 % výšky** (135 z 512).

## [2026-12-24] fx | Démon překreslený po vzoru Temného mága

- 36 dopočítaných snímků působilo kostrbatě: polovina póz měla shrbené a polovina vzpřímené tělo a mezisnímky se mezi nimi přelévaly. Teď je 5 póz **stejného těla** (pěsti, řev, ruce nad hlavou, hod, ruce dole), celkem 15 snímků a rychlé přechody.
- **Pravidlo pro snímkové animace:** všechny pózy dělat úpravou jednoho obrázku a měnit jen ruce; mezisnímky jen těsně u póz.
- Vydání 0.11.3 (versionCode 49).

## [2026-12-24] update | Velký úkol: příběh kampaně, Gehenna, ohně, revize kódu

- **Příběh:** `before` / `after` pro všech 60 soupeřů (cs, en), prolog a epilog (`CampaignStory.kt`), poslední strana epilogu je živé menu. Podrobně `systems/campaign.md`.
- **Gehenna** (`loc_gehenna`, 10 soupeřů `geh_*`), vlastní hrad, hradba, bojiště, rub, prapor. `CampaignData.FINAL_BOSS` spouští epilog z `CampaignResultScreen`.
- **Nástup bosse** `BossIntro.kt`: před mulliganem, jen `CampaignOpponent.hasIntro` (bossové lokací a celá Gehenna), klepnutí přeskočí, respektuje omezení pohybu.
- **Pochodně na hradech** `CastleTorches.kt`: body v podílech plátna, oheň z `menu_ohen.webp` v poloviční velikosti, barva podle hradu.
- **Menu:** `TorchFlame.kt` kreslí simulovaný oheň (`tools/menu_ohen.py`) v kované míse.
- **Revize kódu:** opravy serveru a klienta podle CHANGELOGu, 5 nových testů v `server/test/session.test.js`. Server je potřeba znovu nasadit.
- **Návrh matchmakingu** v `design/matchmaking/` – jen návrh, neimplementováno.

## [2026-12-24] ui | Živé obrázky kampaně, zbytek profilovek, web má celou kampaň

- `LivingArt.kt` (`LivingArt(res, modifier, shift, top, live)`): z jasných sytých pixelů obrázku si sama spočítá mapu záře a tu mihotá, k tomu jiskry a pomalé přiblížení. Používají ji karty lokací (`CampaignMapScreen`) a soupeřů (`CampaignLocationScreen`); zamčené a při omezeném pohybu stojí.
- `AvatarFx.kt`: animovaných je všech 52 profilovek. Nové vrstvy dělá konec `tools/avatar_fx.py` (`body` = světlo v prázdných očích, 50 a 52); `Embers` má barvy `hot`/`cold`.
- `BossIntro.kt`: blesky se skládají půlením úsečky (`boltPath`) s větvemi místo hranaté lomené čáry.
- Hrad Gehenny: fialové pochodně u brány a oheň v oku lebky (`CASTLE_TORCHES`), usazení `castle_background_gehenna` v `CastleSeat.kt`. Umístění pochodní zkontrolováno na všech 30 hradech složením mimo hru.
- `tools/regen_deckbuilder_campaign.js`: kampaň v `deckbuilder.html` se generuje z `CampaignData.kt` (6 lokací, 60 soupeřů). Spustit po každé změně soupeřů.

## [2026-12-24] ui | Gehenna dokončená, profilovky bossů, doladěný epilog

- **Profilovky 53–60** = výřezy portrétů bossů Gehenny (`tools/nasad_vzhledy7.py`), svítící místa na konci `tools/avatar_fx.py`, efekty v `AvatarFx.kt`. Server bere každé `player_icon_` s nejvýš dvěma číslicemi, takže se kvůli nim nenasazuje.
- **Hrad a hradba Gehenny** mají stupně poničení (`castle_gehenna_dmg*`, `wall_gehenna_dmg*`, `tools/castle_damage.py`), bojiště `castle_background_gehenna.webp`.
- **Epilog:** `StoryPage.top` drží horní okraj obrazu (tvář pod nadpisem), závěrečné menu má oheň v koších, jiskry jsou měkké. S debug odemčením kampaně jde epilog pustit tlačítkem „Příběh“.
- **Obtížnost:** Rahovarth 60/30, konečná měření v `systems/campaign.md`.

## [2026-12-24] update | Vlastní animace 20 karet (BattleFxEffects11–13)

- **Postavy v pózách** (`tools/fx_pozy.py` → `assets/fx/<jméno>/`, zadání `tools/art_batches/fx_pozy.json`): Sinister 184, Lich 175, Prastarý kolos 140, Archmág 128, Válečný kněz 187, Kostlivý vojevůdce 181, Ogr 047, Berserk 024, Válečný sekyrník 017, Nájezd C43. Dvě až tři pózy téhož těla, mezi nimi jen krátké prolnutí (~0,05–0,1 s); náklon, skok a dopružení počítá kód (`Posed`, `fighter`). Sada zabere 2–3 MB a drží se v paměti jen během efektu.
- **Předměty a místa** (`drawable-nodpi/fx_*.webp`): Prokletý idol 177, Anarchie C12, Prázdná mysl C20, Katedrála 149, Nedobytná pevnost 096, Mor C50, Chaotická krize C09, Velká sabotáž C16, Skrytá bomba C36, Krvácení 179. Svítivé textury na černém (prstenec, runy, rozeta, vlna) převádí na průhlednost `svit()`.
- **Náhled:** `tools/fx_nahled.sh` vykreslí efekty na emulátoru do mřížky snímků (androidTest `FxPreview`, build s `-PfxPreview` = samostatná aplikace `com.example.termiti.fx`).
- **Souřadnice na póze** (oči, hrot zbraně) se měří na plátně nástroje: kotva 500, 900; pak `Posed.at(x, y)`.

## [2026-12-24] fix | Online: ztráta karet až po kartě, která ji způsobila

- Server posílá `CARD_LOST` před `GAME_STATE` se zahranou kartou. Fronta zpráv v `OnlineLobbyViewModel` pak na doběhnutí ztráty čekala, takže moje karty shořely dřív, než se soupeřova karta ukázala. Ztráty způsobené kartou soupeře teď čekají na `lossGate`, který se otevře po zpracování stavu; `waitAnimations` čeká jen na ztráty před ním (`shownLosses`).
- Beze změny: bomby, přelíznutí a ztráty z mých vlastních karet.
- Ověřeno v emulátoru proti místnímu serveru (Prázdná mysl C20 od soupeře).

## [2026-12-24] fix | Obrázky v kampani se netřesou

- `LivingArt.kt`: zrušeno pomalé přibližování (poloha a velikost se zaokrouhlovaly na celé pixely každá zvlášť, obrázek poskakoval) a rychlé mihotání záře. Obrázek stojí, záře pomalu dýchá, jiskry zůstaly.

## [2026-12-24] ui | Zpětná vazba od hráče: osm bodů

- **Vysvětlivky klíčových slov** (`CardKeywords.kt`): `cardKeywords()` je bere z efektů karty a z textu, `KeywordColumn` je kreslí vedle velkého náhledu (`CardFullPreviewOverlay`, tvorba balíčku). Nový efekt s aurou, kletbou nebo rozhodnutím přidat do `CardEffect.keywords()`; hlídá to `CardKeywordsTest` (texty všech karet proti efektům).
- **Odhazovací balíček**: `NewBattlefield(onInspectPile)` → `PilePreviewOverlay` (vrchní karta + nejvýš 6 starších). Tažení vějířem beze změny.
- **Živé ruby karet** (`CardBackFx.kt`, záře `drawable-nodpi/rub_*_zar.webp` z `tools/cardback_fx.py`): `CardBackArt` v profilu, balíčcích a ruce soupeře. Stříbrný rub `frame_8` má jen odlesky, rub bez záznamu v `BACK_FX` stojí. Vypnuto při omezených animacích a na slabém zařízení, mimo výřez se zastaví.
- **Prapory v profilu**: `WavingBanner`, stejná síť jako v Aréně, výchylka větší (dlaždice je malá).
- **Vzhled v profilu**: svislý sloupec druhů vlevo (`LookCategory`), mřížky 5 a 4 sloupce.
- **Kód balíčku**: `DeckCode.nameIn()` čte název z řádku nad kódem; „Balíček N“ se nepřenáší.
- **Zvuky tahu**: `turn_start.wav`, `turn_end.wav` (`tools/zvuk_tah.py`), viz `systems/card-sounds.md`. Vybráno podle rozboru, poslechem neověřeno.
- **Mulligan**: pryč text nad kartami, zůstává „kdo začíná“, čekání na soupeře a nápověda tutoriálu.
- Ověřeno na emulátoru offline; 180 testů prošlo. Online obrazovka používá stejné části, v zápase proti serveru se nezkoušela.

## [2026-12-24] update | Jemnější zvuky tahu

- Začátek tahu: místo rohu jedno tiché cinknutí zvonu (`turn_start.wav`, `tools/zvuk_tah.py`). Konec tahu: běžné kliknutí `menu_tap`, `turn_end.wav` smazán.

## [2026-12-24] update | Démon, Prastarý kolos, vibrace, zvuk tahu

- **Démon (052)**: koule se drží místa mezi dlaněmi na každém snímku (`hold()`, `palmX/palmY` na plátně 880) a letí až od `LET` = 2,05 s; dřív visela na pevném bodě a vyletěla na začátku švihu. Démon stojí dál od stavby, aby bylo let vidět. Zásah zůstal ve 2,24 s. Smích (`CARD_CUES`) má vrchol při řevu v 1,0 s.
- **Prastarý kolos (140)**: zůstává v sedě, póza vstoje (`fx/kolos/01.webp`) smazána, animace je kratší (2,75 s).
- **Vibrace**: `HAPTICS_DEFAULT` 0,35 = 70 %. Kdo si sílu sám nastavil, tomu zůstane.
- **Začátek tahu**: drnknutí harfy místo zvonu.

## [2026-12-25] fix | Lich hledí na soupeře, začátek tahu bez zvuku

- **Lich (175)**: pózy hleděly doleva, i když útok letí doprava. Klid a zvednutá dlaň jsou zrcadlené, napřažená póza vygenerovaná znovu (`fx_lich_r2`, zadání ve `fx_pozy.json`), posunuté body dlaní.
- **Začátek tahu**: zvuk odebrán na přání, `turn_start.wav` smazán. Kandidáti zůstávají v `design/zvuky_dalsi/tah/vyber`.
- **Kostlivý vojevůdce (181)**: jezdec na kostěném koni odebrán (póza se nehýbala), vrácena původní animace: kostlivci ze země a sek mečem. Smazáno `boneWarlord()` a `assets/fx/vojevudce` (v historii commit `51049eb`).

## [2026-12-25] feat | Zahození do strany, vysunutý rub u soupeře, portrét Shadowsoula

- **Zahození (Aréna)**: karta puštěná v pásu ruky vedle vějíře (dál než okraj vějíře + 30 dp, nejméně 150 dp od středu) se zahodí stejně jako dole; rudá záře i u krajů obrazovky, texty `arenaDragDiscard`, `tutDiscardMercDrag`.
- **Tažení karty** (`HandDrag.kt`): počítá se i poloha zvednutí prstu; `drag()` ji vynechával a rychlý švih se vrátil do ruky. Dolní hranice zahození je 42 dp nad okrajem.
- **Ruka soupeře**: zahraná karta se v ní už neodhaluje (offline ani online), `PlayedCardSlot` smazán.
- **Online dotyk karty**: klient posílá `HAND_FOCUS {cardId}` (100 ms prodleva), server soupeři `OPPONENT_FOCUS {idx}` – jen pořadí, ne karta. Nehýbe odpočtem. Server to hlásí polem `handFocus` v `GAME_STATE`, starý server ani klient nic nepozná (PROTOCOL_VERSION beze změny). Potřebuje nasadit server.
- **Shadowsoul**: portrét varianta 3 (kápě, plamen v hrudi), z něj i profilovka 56 a její záře.

## [2026-12-25] feat | Kovárna s kovadlinou, menší Krvácení, barvy lokací, nový Sinister na trůnu

- **Kovárna (161)**: `anvil()` – kovadlina `fx_kovadlina` + kladívko `fx_kladivko` (z obrázku karty, `fx_pozy.json`), společné pro zahrání i tik aury. Náhled tiku: `fx_nahled.sh … 161t`.
- **Krvácení (179)**: dýka 400 → 200, krev, trhliny a otřes úměrně menší.
- **Mapa kampaně**: vlastní rámy `card_frame_gehenna` (temně fialový) a `card_frame_citadel` (černý s rudými drahokamy), `tools/ramy_lokaci.py`.
- **Příběh**: `pribeh_princ` přemalován (dřív anime mladík s bílými vlasy), text „na trůnu“ místo „na schodech“.

## [2026-12-25] feat | Síň soubojů, plná ruka, zvětšení vzhledu, úklid kódu

- **Síň soubojů** (`DuelHall.kt`, návrh `design/matchmaking`): jedna scéna pro lobby, hledání i nález soupeře (stage 1200×540). `LobbyPanel`, `QueuingPanel`, `MatchFoundPanel` smazány. Posledních 5 výsledků v `PlayerProfile.recentOnline` (W/L/D), plní se od této verze.
- **Plná ruka**: všechny karty z Rozhodnutí jdou přes `PlayerState.takeCard()` / `takeCard()` v `GameSession.js`; nevejde-li se karta, končí v odkládacím balíčku. Test v `session.test.js`. Potřebuje nasadit server.
- **Vzhled**: podržení dlaždice zvětší ikonu, hrad s hradbou, rub i prapor (`LookZoom`).
- **Kampaň, výsledek** (`CampaignResultScreen`): rozvržení jako `CampaignIntro`, zrcadlově; poražený portrét zešedne a dostane `MulliganCross`.
- **Písmo**: čísla a počty mají `ObsCinzel` místo systémového písma; věty zůstávají.
- **Tvorba balíčku**: `BronzeMedallion(color)` / `forgedDisc(color)` – kroužek ceny v barvě suroviny.
- **Louče v menu**: mísa s uhlíky nahrazena držákem na zdi (`menu_louc.webp`, krea, seed 915, `tools/menu_ohen.py`).
- **Ogr (047)**: tři pózy se stejným úchopem (palice za hlavou → vpředu → na zemi; zadání níže), předklon od pasu `Pohyb.bow` místo pružení celého těla. Obrázky: Qwen Edit `fx_ogr_n0_v3` (seed 822), `fx_ogr_m1_v3` (4713), `fx_ogr_u2_v2` (601).
- **Nedobytná pevnost (096)**: `stronghold()` (zpevnění hradu i hradby kamenem, pak štít `aegis`) místo vln, zvuk `nedobytna_pevnost.wav` kamenný místo vodního (seed 42). **Kamenická huť (172)**: `quarry()` – krumpáč do kvádru, i při tiku.
- **Demoralizace (068)**: `demoralizace.wav` z ComfyUI (Stable Audio, klesající roh, seed 78).
- **Nepoužívaný kód**: smazáno asi 90 deklarací (~1 900 řádků) – staré HUD, stará ruka, `ReplayOverlay`, stará tlačítka menu, nepoužité barvy. Ponechány plánované (`CARD_BACK_BOSS_REWARDS`, zlaté karty) a ty, které používají testy.
- **Vystředěná čísla**: `ObsNum` = `cinzel_num.ttf` (`tools/pismo_cisla.py`): řádek vysoký jako u Roboto a číslice přesně uprostřed. Čistý Cinzel má řádek 1,348 em a číslice 0,055 em nad středem, čísla v kroužcích proto ujížděla nahoru. Nové číselné texty psát v `ObsNum`, nadpisy v `ObsCinzel`.
- **AI líže před hrou**: stav po líznutí se zveřejní hned a AI čeká `AI_DRAW_MS` = 750 ms (let karty 400 ms).
- **Skrytá bomba (C36)**: bomby letí do balíčku (`deck3()`, polohu dává `BattleFx.deckSrc` z `ArenaDecks`).
- **Louče na výchozím bojišti**: `TorchFlame(holder = false)` – jen oheň, sloupky jsou namalované v pozadí.
- **Tučnost čísel**: `ObsNum` má řezy 600 / 700 / 900 (dřív jen 600, takže Bold i ExtraBold vyšly tence). Ceny na kartách: 11 sp malá karta, 24 sp náhled ve hře, 31 sp náhled v tvorbě balíčku, medailon v seznamu 0,55 průměru, vše ExtraBold (zkoušeno o 20 % menší, vráceno).
- **Smazané nepoužívané obrázky** (39 souborů, asi 15 MB, v gitu do `85da5e6`): staré `bg_*`, `button_*`, `mini_frame_*`, `deckbuild_bg*`, `dialog_frame`, `mulligan_background`, `hand_background`, `menu_bg_mage`, `art_chaos/kamen/utok` a drobnosti. `menu_bg.png` je podklad pro skripty, přesunut do `tools/menu_src/`. Skripty `make_menu_buttons.py`, `grade_ui_textures.py` a `mini_ramy.py` pracovaly s těmito starými soubory.
- **Text**: Neprůrazná magie (`156`) „**Aura (1):** …“ a štítek AURA v popupu odznaku; Věčný plamen (`173`) „Tvé aury (kromě Neprůrazné magie)…“. Mechanika beze změny.
- **Rozhodnutí – náhled hodnoty**: `DecisionOverlay` předává kartám `xPreview` (`cardPreviewInput` + nové `CardPreview.resources`, plní GameScreen i OnlineGameScreen).
- **Klíčové slovo**: `CardEffect.Ward` → AURA (vysvětlivka u velkého náhledu; zachytil `CardKeywordsTest`).
- **Prastarý kolos**: oči v bodě (492, 498) plátna, tmavé důlky, pohyb podle zapření těla.
- **Online, návrat po výpadku**: stav podržený po soupeřově kartě (`handover`) se po `TURN_TIMER` nahradil kopií a kontrola `===` ho už neuvolnila → prázdná ruka a stojící čas do konce tahu (log z tabletu 12:23:38). `processGameMessage` teď bere aktuální `handover` a první stav po návratu (`receivedAt == 0`) nedrží vůbec. Chyba jen v klientu, server se nemění.
- `withValue()` vkládá živou hodnotu před „Zahození:“ (`CardValueTest`).
- **Soupeřova ruka**: `HAND_FOCUS {cardId, mode}` → `OPPONENT_FOCUS {idx, mode}` (look/play/discard; idx −1 s play/discard = karta opravdu odešla, rub počká na let). `GameBattlefield`: `OppFocus`, let `OPP_FLIGHT_MS` z polohy rubu (`OppFrom`), offline i pro zahození AI.
- **Revize připojení**: `WELCOME.inGame`, `GAME_RESUME` (stejná pole jako MATCH_FOUND), `GAME_ERROR.code = GAME_GONE`; server `resumeGame`, rozehraná hra se hledá i podle zařízení, heartbeat 10 s. Klient: `retryAfterLoss`, `queueGen`, `startState` (`GAME_MULLIGAN.start`), kód 4001 při zavření appky. PROTOCOL_VERSION beze změny, starý klient i server fungují dál.
- **Okno hráče**: společný `PlayerInfoPanel` (GameOverlay.kt) pro statistiky v zápase i úvod versus, souměrný podle osy; `PlayerStatsBlock` zrušen, `ArenaPortrait(name = null)` = portrét bez jmenovky.
- **Zahození jen do stran**: `HandDrag.zoneOf` už nemá spodní zónu, záře dole pryč, upravené nápovědy (cs, en, tutoriál, tipy).
- **Ohně v menu**: jeden `MenuTorches` místo osmi kopií výpočtu; velikost jde s obrázkem pozadí (`menuBgHeight`), plamen nepřesáhne horní okraj. Roztažené boční panely místo ořezu na telefonu zkoušeny a zamítnuty – uživateli se líbí oříznuté pozadí.
- **Výpadek jako v Hearthstone**: hra se nezastavuje (`_freeze`/`_thaw`/`TURN_PAUSED` a lhůta na návrat zrušeny). Odpojenému běží tah 45 s a pak jeho rezerva (nejdřív se nečerpala, po zkušebním zápase změněno), po prvním propadlém tahu už jen 15 s, po čtvrtém propadlém se mu rozpadne hrad (`OPPONENT_AWAY`, `missedTurns`, `GAME_OVER.reason = AWAY`). Místo okna přes celou obrazovku značka na portrétu a štítek.
- **Soupeř zahazuje kartu**: rub drží vlevo od hromádky uprostřed (dřív vpravo od ruky, kde zmizel pod soupeřovým panelem).
- **Nasazení serveru**: nový příkaz stahuje jen složku `server` (asi 3 MB místo celého projektu s historií), viz `wiki/systems/online.md`, Deploy / update. Stahování vyzkoušeno, `setup.sh` beze změny.
- **Tvorba balíčku**: přejmenování přesunuto z hlavičky do výběru balíčku (`RenamePencil`, `DeckRenameOverlay` nahoře nad klávesnicí; parametr `DeckPickerOverlay.onRename`, v online lobby není). `StatsHeader` 12,5 sp na střed, počet karet a rozpočet pod nadpisem (`StatsCount`), štítek „aktivní“ vedle počtu karet, `BackHandler` ve výběru. Návrhy polohy Zpět a skrytých filtrů: `design/deckbuilder_zpet_filtry/`.
- **Tvorba balíčku, varianta B** (vybral uživatel): jediná lišta `CatalogTopBar` (Zpět, Filtry s počtem, hledání, strana), `FilterPanel` přes album (zavře ho klepnutí vedle, systémové Zpět i tlačítko), `CatalogBottomBar` a `ResourceTabBar` zrušeny. Zpět vlevo nahoře je cílová poloha i pro ostatní obrazovky, tam zatím jen návrh.
- **Šablony bez emoji**: názvy v `PRESET_DECKS`, `RogueEnemies`, `LanguagePack` a `cs/en.json`; uložené názvy očistí při načtení `withoutPresetEmoji` (vlastní názvy nechá být), test `PresetNameTest`.
- **Mor (C50)**: `plague()` přepsán – díra v patě stavby (`fx_dira.webp`, krea, seed 433613939355), krysy běží do stran a každá třetí leze po zdi, mlha po zemi; havrani (`fx_havran1/2`) smazáni.
- **Texty**: Neprůrazná magie (`156`) „… Nelze prodloužit.“, z Věčného plamene (`173`) odebráno „(kromě Neprůrazné magie)“. Mechanika beze změny.
- **Počítadlo ruky** dole uprostřed: `ArenaHandCount` v `ArenaHand` (nový parametr `maxHand`), vějíř zvednutý o 6 dp; v přiblížené ruce zmizí. V liště u surovin zůstává.
- **Systémové Zpět v tvorbě balíčku**: jeden `BackHandler` v `DeckBuilderScreen` zavírá otevřené okno, jinak se chová jako tlačítko Zpět (včetně dotazu na nedoplněný balíček).
- **Seznam balíčku**: `CostGem` (kámen ceny vyříznutý z rámu karty, `costBadgeBitmap`) místo `BronzeMedallion`; nadpisy a počet ve statistikách mají tmavý obrys (`OutlinedStat`).
- **Mulligan**: karty posunuté o 14 dp nahoru, stejná mezera (28 dp) nad kartami i pod nimi; velikost panelu beze změny.
- **Náhled karty ve hře**: vlevo karty, které karta vytváří (max 2, i řetěz kolosu). Výpočet `spawnedCards` je v `CardKeywords.kt`, společný s tvorbou balíčku; test `SpawnedCardsTest`.
- **Šablona Hydra**: Opevnění (029) → Lich (175), rozhodnutí uživatele (Nekromant zůstává). Simulace celé hry, 400 her na dvojici: původní 53,9 %, bez Opevnění 50,9 %, bez Rychlého útoku 51,4 % (tempo ≤ 12 kol 17,9 / 17,0 / 15,7 %); nejlíp vycházel Lich místo Nekromanta (55,6 % proti 54,3 % v témže běhu).
- **Návrh menu (neimplementováno)**: `design/menu_navrh/` – menu bez postranních sloupců (ikony dole / burger / obchod v seznamu), výběr módu (seznam / dlaždice, Kampaň první) a stránka módu s pravidly a výběrem balíčku místo otazníků. Pozadí rozšířené přes ComfyUI (krea inpaint, seed 149516680085).
- **Hlavní menu 1A** (vybral uživatel): `MenuScreen` bez sloupce hráče a bez Konce, Obchod vlevo dole, Nastavení vpravo dole, verze dole uprostřed. **Výběr módu 2B**: `PlayMenuScreen` = čtyři `ModeTile` (Kampaň první), nadpis na `DialogTitle`, pravidla Kampaně a Roguelike pod otazníkem v rohu dlaždice, ostatní na stránce módu. Nové texty `chooseMode`, `modeSuperRandom`, `mode*Hint`.
- **Pozadí menu přegenerováno a rozděleno na vrstvy** (`tools/menu_scena.py`, `MenuBackground.kt`): scéna 2048×928 (krea, seed 147948803082, koše odebrané přes comfy_edit), vyříznutý mág, runové kolo (krea, seed 875039958637; přičítá se, otáčka 140 s), koš, oheň koše a ohnivé koule (simulace, 64 snímků), světlo koulí na rukou. Mág je vždy uprostřed, koše se na užším displeji posunou dovnitř. Původní rozšíření obrázku mělo viditelné švy, proto celý nový. U podlahy plyne tmavá fialovošedá mlha (`menu_mlha`) ve dvou vrstvách, za mágem a přede vším. Kouř (`menu_smoke`) stoupá z ohně v koších, vedle rukou neměl zdroj. Žhnoucí oči pod kápí jsou odebrané (nelíbily se uživateli). `MenuTorches`, `menu_bg_mage_clean`, `menu_louc`, `menu_icon_door_closed` zrušeny.
- **Rohy obrazovek menu**: společné `MenuBack` (vlevo nahoře) a `MenuWallet` (Profil, Obchod) místo postranních sloupců, které by ležely přes koše; `MenuFrame` má jen `onBack` a volitelnou desku vlevo (hráč v žebříčku).
- **Zvuk seku navíc**: karty 184, 187, 188, 189, 194 nemají `soundResId`, takže `detectCardSound` k efektu na bojišti přidal obecný útok. Nově `sound = CardSound.CARD_PLAY`. U nové útočné karty s vlastním efektem nastav zvuk stejně.
- **Stránka módu 5A** (vybral uživatel, `ModeScreen.kt`): `ConstructedModeScreen` a `SuperRandomModeScreen` nad společným `ModePage` (obraz módu, startovní hodnoty i s pasivními schopnostmi, HRÁT, Pravidla). Constructed má vějíř tří hlavních karet balíčku (`heroCards`: nejvzácnější, pak nejdražší), listování přes `stepDeck` (prázdné sloty přeskočí) a přehled `DeckPickerOverlay`. Hotový ukázaný balíček se hned stává aktivním, rozdělaný ne a HRÁT u něj ukáže hlášku. Tvorba balíčku otevřená odtud se vrací zpět na stránku (`openBuilder` v `MainActivity`). Test `ModeDeckTest`.
- **Kampaň v novém stylu** (`CampaignMapScreen`): lokace jako `LocationTile` nad scénou menu, společný základ dlaždic `SceneTile` (i `ModeTile`). Lokace se soupeři a výsledek boje mají `LocationBackdrop` = bojiště lokace. `bg_campaign` zůstává jen v Roguelike. Karty lokací (`LocationCard`, `CampaignHeader`, `CampaignBackButton`) zrušeny.
- **Sekání při otevření kampaně**: rámy 800×1195 a obrazy šly přes `painterResource`/`imageResource` (zvětšení podle hustoty, přes 30 MB na rám, na hlavním vlákně). Nově `rememberCardBitmap` (zmenšené, na pozadí) i v `LivingArt` a na kartách soupeřů.
- **Rám `forgedClaws`**: lišta leží 3–8 dp od kraje, výplň proto odsadit o `CLAWS_INSET`, jinak obraz přečnívá ven (vějíř balíčku, dlaždice módů, brány v Síni).
- **Stránka módu**: Zpět, Pravidla a HRÁT se skládají až po sloupci s balíčkem, vějíř jinak bral klepnutí na Pravidla. **Síň soubojů**: Zpět přes `MenuBack` vlevo nahoře, prapor hráče v lobby visí níž (`Pillar(top)`), Žebříček pod změnou balíčku.
- **Živé dlaždice módů**: `ModeTile` kreslí obraz přes `LivingArt` (parametr `decode` = na jakou velikost načíst); jiskry se u širokých obrazů berou jen z prostředního čtverce, okraje dlaždice ořízne.
- **Kampaň – široké lokace**: `CampaignMapScreen` má místo šesti úzkých dlaždic `LazyRow` (dlaždice 0,66 výšky × 1,12, obraz přes celou plochu, šipky `moreArrows`). Řada začíná u naposledy otevřené nedohrané lokace, jinak u té na řadě.
- **Roguelike odměna**: `RogueRewardScreen` používá rám `Modifier.dbDeckFrame()` sdílený s Tvorbou balíčku, `DialogTitle` místo volného nadpisu a karty bez obsidiánového panelu; dlaždice bonusů 100×78 dp.
- Vydání 0.12.0 (versionCode 50).
- **Lich (175)**: `fx_kostlivec` hledí doleva (ostatní postavy doprava), `lichKing` proto zrcadlí při `d > 0` a naklání záporným úhlem; dřív kostlivci běželi pozadu z obou stran.
- **Připomínky testera**: `PageNumber` v rohu alba místo čísla v liště; `ArenaMenuButtons` má `fx_kniha` místo nápisu LOG a větší `MenuBarsIcon`; `OpponentInfoOverlay` (GameOverlay.kt) po klepnutí na portrét soupeře v kampani a roguelike, hlavička `InfoHeader` sdílená s oknem hráče; popisy archetypů `rogueDesc*` (cs, en).
- **Krátká jména na bojišti**: pole `short` u `campaignOpponents` a `rogueShortNames` (cs, en), `CampaignOpponent.shortName` v cedulce portrétu; `shrinkToWidth(0.7f)` zmenší i dlouhé přezdívky online. Limit 13 znaků hlídá `OpponentShortNameTest`.
- Ikony na tlačítkách menu a logu o 15 % menší (kniha 27 dp, čárky 20,4×15,3 dp).
- Kampaň: karta soupeře po vyplacení odměny (`CampaignManager.isRewarded`) odměnu neukazuje, popis má místo ní třetí řádek.
- **Zahození po celé výšce kraje**: `DISCARD_SIDE` (1/6 šířky z každé strany), `sideColumn` v `HandDrag.zoneOf`; vedle ruky platí dál širší zóna. Když už zahodit nejde, karta puštěná u kraje nad rukou se zahraje. Záře `ArenaDragHints` přes celou výšku.
- `PageNumber`: strana na jednom řádku („12/32“).
- **Krvavý měsíc (C49)**: výška měsíce `BattleFx.moonUp` oddělená od `sky` – při vyvolání stoupá, dolů nejde; `moonTick` začíná nahoře. `FxPreview` umí `C49t`.
- Odstřelovač (026): text „…znovu poškodí hrad −5“: jsou to dva zásahy, bonus Krvavého měsíce platí pro každý (5+3 a 5+3); efekt beze změny.
- **Odstřelovač – druhý výstřel**: `snipe()` podle `FxRun.bonus` vystřelí 2× po `SNIPE_GAP`, každá rána ukáže svou polovinu poškození, zvuk výstřelu se pustí znovu; `Hold.twice` měří podmínku se surovinami před zaplacením. `FxPreview` má argument `bonus`.
- Vydání 0.12.1 (versionCode 51).

## [2026-12-26] fix | Rozhodnutí: jeden odpočet

- `DecisionOverlay` už neukazuje vlastní odpočet (nadpis ani náhled hry); čas běží u tlačítka konce tahu. `startOnlineDecisionTimer` jen zavře okno po vypršení. Offline zbytky (`decisionSecondsLeft`, `decisionTimerJob`) smazány, nikdy se nenastavovaly.

## [2026-12-26] fix | Pořadí spálených karet online

- Klient: `lossFromOppCard` – i přelíznutí ze soupeřovy karty čeká na `lossGate` (dřív jen ztráty z ruky). `ownCard` + `causedByMe` = soupeřova vlastní ztráta, dřív se ukazovala jako moje. Test `CardLossOrderTest`.
- Server: `_send` řadí `CARD_LOST` do fronty odhalení, když v ní čekají dřívější zahrání; `_pumpRevealQueue` ji pošle hned před jejím stavem. Vyžaduje nasazení serveru, protokol beze změny.

## [2026-12-26] proposal | Únava při prázdném balíčku

- Návrh a simulace v [[proposals]]: líznutí z prázdného balíčku ubere hrad 1, 2, 3…; hry rozhodnuté výškou hradu 13,3 % → 0 %. Hra se nezměnila.

## [2026-12-26] feature | Fatigue (Únava) in offline Constructed

- Trial of the rule from [[proposals]]: draws from an empty deck cost 1, 2, 3… castle. Details in [[mechanics/win-conditions]].
- New card face: `card_frame_fatigue.png` (bone frame, Qwen edit of the stone frame) and `art_unava.png` (skeletal hand holding a blank card; the damage number is drawn on it).
- Fixed on the way: a bomb drawn after choosing a resource in Rozhodnutí now shows its explosion (castle used to drop silently).
- Tests: `FatigueTest`.

## [2026-12-26] update | Fatigue: steeper, black sword, bone outline

- Step 1 → 2 (`FATIGUE_STEP`): −2, −4, −6… First real game took 11–12 rounds after the decks ran out; measurement in [[proposals]].
- Hit effect: the card dissolves into black smoke and a black sword stabs the castle (`BattleFxFatigue.kt`), stronger with the damage.
- Miniature on the empty deck has a bone outline (`FatigueMiniFrame`).

## [2026-12-26] feature | Daily quests: three cards, new types, swap confirmation

- New page [[systems/daily-quests]]. Three painted cards side by side (`QuestCards.kt`), one quest per group, 9 new types, swap only after a warning.
- Fixed: card and damage quests did not count online; quests did not renew while the app stayed open; wrong Czech forms ("Vyhraj 1 her"). Unclaimed finished quests are paid out on the next day.
- Test: `QuestTest`.

## [2026-12-26] update | Profile overview shows the banner

- `OverviewTab` (`ProfileScreen.kt`): the chosen banner hangs on the right over the full height (`WavingBanner(shadow = true)`); portrait, name and 2×2 stat tiles on the left. A first version with the banner behind the portrait was rejected.

## [2026-12-26] update | Mor: thrown dead plague rat

- `plague()` (`BattleFxEffects13.kt`): a dead green rat (`fx_krysa_mrtva.webp`, Krea without the darkmage style) flies from the caster's castle with a slime trail and splats on the target; `goo` = blood splashes recoloured to green. The rats from a hole and `fx_dira.webp` are gone.
- `mor.wav` rebuilt without the squeaking layer. The Mor aura tick is unchanged.
- Vydání 0.12.2 (versionCode 52).
- 2026-12-27 — Simulace pravidla „strop hradu 100, výhra jen zničením“ zapsána v [[proposals]]: hry delší (19,3 → 23,5 kola), 42 % jich končí Únavou, stavební balíčky vyčkávají. Hra se nezměnila.
- 2026-12-27 — Simulace startu 40/20 a 40/25 (hrad/hradby) zapsána v [[proposals]]: výher stavbou o ~3 body méně, zničením o ~3 více, délka hry stejná. Hra se nezměnila.
- 2026-12-27 — Doplněno měření startu 40/25 v [[proposals]]: propadlé hradby stavebních balíčků 16 → 25 %, výhry skupin se posunou jen o ~2 body (neprůkazné). Hra se nezměnila.
- 2026-12-27 — Simulace Upírů (táhnou je krádeže hradu) a karet na boření hradeb zapsány v [[proposals]]. Hra se nezměnila.

## [2026-12-27] fix | Archmág: discount animation ran before the draw (offline)

- Cause: played while the previous card's animation was still pending (Magie → Archmág), the draw waited in `BattleFxClock.awaitIdle()` for all animations including Archmág's own, and `magicDiscount` waited for the drawn cards. The effect's fallback broke the deadlock after about 2.3 s, so the hand was discounted first.
- Fix: `HandDraw` (`BattleFx.kt`) – the draw waits only until the effect asks for cards (`wanted`), the effect waits until the draw ends (`done`). Details in [[mechanics/game-flow]]. Rules unchanged; online and AI timing unchanged.
- Test: `HandDrawOrderTest`.
- 2026-12-27 — Učená AI pro simulace v `tools/ai` (síť, plánování, mulligan, paměť v Super náhodném), popis v [[systems/ai-training]]; závěry o skupinách balíčků v [[proposals]] opraveny. Hra se nezměnila.
- 2026-12-27 — AI pro simulace: učení i na druhém PC, nová síť pro Constructed, hledání dlouhých komb (`beam.js`), poznatky z her s Miracle v [[systems/ai-training]].
- 2026-12-27 — Archmág: cena karty se změní až se zásahem blesku (`HandPrices`, `BattleFx.kt` + `ArenaHand.kt`), offline i online; 2 testy v `HandDrawOrderTest`.
- 2026-12-27 — AI: 5. kolo nasazeno (celkem 50,4 ± 1,7 % proti předchozí = stejně; Miracle rychle 25 ± 3 %, s plánováním 41 ± 5 %); trénink bez dozoru `tools/ai/smycka.js` na 4 PC, převod sítě na nové karty.
- 2026-12-27 — AI: měření stropu na 4 PC (učení ani delší přemýšlení u běžných šablon už nepřidává), rozbor chyb `tools/ai/rozbor.js`, výchozí `prior` 2; viz [[systems/ai-training]].
- 2026-12-27 — AI: kontrola učení (chybné popisky náhodných tahů, kletby a aury ve vstupech, Lich, 38 druhů efektů, konec hry s prázdnými balíčky, propojení `bot.js` s online hrou), 1028 vstupů, učení i s Únavou, nová smyčka `smycka.js`, bez zbytečného zahazování; viz [[systems/ai-training]]. `engine.js` má Únavu za příznakem `fatigueOn` (jen učení), online se nezměnilo.
- 2026-12-27 — Online: výsledek zápasu server drží 4 minuty, dokud ho appka nepotvrdí (`RESULT_ACK`), po návratu se ukáže rovnou a odměna se připíše jednou na `gameId`; viz [[systems/online]].
- 2026-12-27 — Obří pavouk: nový obrázek bez světlého obrysu (`fx_pavouk.webp`, `tools/fx_pavouk.py`).
- 2026-12-27 — AI: smyčka `smycka.js` nasadila síť ve 3. a 4. kole (proti původní 54,2 ± 2,1 %); viz [[systems/ai-training]].

## [2026-12-27] ai | AI ze hry jako měřítko, nové učení včetně Super náhodného

- `tools/ai/hra.js`: přepis AI ze hry (hodnocení karet) pro simulátor; dřívějších 78,6 % bylo jen proti zjednodušenému bodování.
- Série: stejný balíček 68,2 %, různé šablony s prohozením 65,5 %, Super náhodný 51,0 % (nastejno).
- `smycka.js` střídá šablony a Super náhodný, soupeři v učení i AI ze hry, přísnější nasazení. Viz `wiki/systems/ai-training.md`.

## [2026-12-28] feature | DEBUG: okamžitá výhra v kampani

- Tlačítko „DEBUG: výhra“ v úvodu před bojem (mapa i „Další soupeř“ na výsledku) a v nabídce během boje. Ukáže normální výsledek s odměnou, scénkami a mezihrami, ale bez statistik, questů a prohlídky hry.
- `CampaignManager.debugWin` = jen balíček `.debug` (sestavení debug a perf); ve vydané verzi se neukáže. Záložka DEBUG v Profilu se naproti tomu ukazuje i ve vydané verzi.

## [2026-12-28] feature | Ledová okultistka, Viper a sladěné portréty

- Noví soupeři `mra_occultist` (před Mrazivým démonem, na serveru jeho pomocnice) a `kom_viper` (před Orochim, na serveru pavouk; v příběhu mu malý Sinister přišil ocas a považoval ho za hada). Dávka `kampan_doplnky`. Kampaň má 76 soupeřů.
- Král zombií má portrét podle scénky (autor vybral č. 1). Podle portrétů přemalované scénky: Jeskynní netvor, Sabatha, Damien.
- Shadowbeast: zástupné obrazy nahrazené dávkou `kampan_shadowbeast2` (2 2 2 3 4).

## [2026-12-28] design | Návrh nového příběhu kampaně podle serveru Sinister (nic ve hře)
- Návrh `design/pribeh/navrh_kampane.md`: 50 nepřátel v 6 lokacích, zrada Rahovartha až na konci, hráč se stane temným pánem. Čeká na schválení.
- Obrázky: `tools/art_batches/kampan_*.json` (postavy, velké scény, lokace), `scenky_zdroj.py` + `tools/scenky.py` (komiksové scénky, 41 nepřátel), `karty_bossu.json` (18 karet jen pro bosse). Nic není nasazené.
- Karty bossů se do `cards.js` přidají až po nočním učení AI, změna počtu karet by rozbila vstupy sítí.

## [2026-12-28] ai | Přehrávání do konce poráží AI ze hry
- `systems/ai-training.md`: super náhodný asi 70 %, stejný balíček 78,9 ± 4,1 %, bez schopností.

## [2026-12-28] art | Návrh kampaně: hotové obrázky (ve hře nic není)

- 25 nových postav, 18 obrázků ke kartám jen pro bosse, velké scény mezi lokacemi a 41 komiksových scének (72 obrazů). Vybrané varianty: `tools/art_batches/*_vyber.json`, přehledy v `design/art_review/` (`kampan_vyber_postav`, `karty_bossu_vyber`, `kampan_scenky_1–4`).
- `tools/scenky.py`: druhé a třetí obrazy vznikají úpravou předchozího (Qwen). Plátno musí mít stejný poměr stran jako předloha, jinak se obraz ořízne a scénka při přepnutí poskočí. `vysledek <výstup>` složí přehled s texty.
- `tools/kampan_upravy.py`: portál bez cizí lodi a scéna zrady ze scény u ohně. Závěrečná proměna má návrh v oranžové, aby navázala na mága v menu.

## [2026-12-28] ai | Noční učení: oprava kritika a zrychlený hráč

- Nalezena chyba v posilovaném učení: pomocná síť hodnotila hry, na kterých se právě učila. Po opravě se okamžitá síť dostala na 70 % (super náhodný) a 64,5 % (stejný balíček) proti AI ze hry.
- Nový `tools/ai/kritik.js`: `dohra.js` hraje jen pár kol dopředu a zbytek odhadne. Je silnější i mnohem rychlejší, asi 79 % a 74 %. Kontrola skrytých karet: `tools/ai/unik.js`.
- Ve hře se nic nezměnilo. Podrobnosti: [ai-training](systems/ai-training.md).

## [2026-12-28] feature | Nová kampaň: 66 nepřátel, scénky, mezihry a karty bossů

- `CampaignData.kt` a texty cs/en nově podle příběhu serveru Sinister; postup kampaně začíná od nuly. Nové: `CampaignScenes.kt`, skryté lokace po Sinisterovi (Kerning = zasypaný důl a kanály s Astarothem, Síň smrti = aréna podle `Windfall.yml`), 10 meziher, 49 scének, epilog o 5 stranách, test `CampaignDataTest`.
- 20 karet jen pro bosse (B01–B20). Opraveno: záložní `randomDeck` na serveru rozdával i skryté karty (už dřív zamořené krysy a bomby); test na 3000 balíčcích.
- Obtížnost doladěna simulací, čísla v [[systems/campaign]]. Ostrov Thodos má tmavší obraz ve stylu `darkmage`.

## [2026-12-28] feature | Soupeř „Mistr“ v aplikaci, nový název balíčku

- `AiSearch.kt`: silná AI běží v telefonu (skryté WebView, stejná pravidla jako server, dvě sítě). Medián 58 ms na tah, nejvýš 269 ms (100 tahů, SM-S911B). Přepínač Běžný/Mistr u offline her.
- Síla proti AI ze hry (bez schopností): stejný balíček 75,5 ± 1,3 %, prohozené šablony 72,9 ± 1,4 %.
- Soubory `assets/ai/` vyrábí `node tools/ai/telefon.js`; spustit znovu po každé změně karet, pravidel nebo sítí.
- `applicationId` pro vydání je `com.scratch.darkmage` (Google Play nepřijímá `com.example`); testovací build zůstává `com.example.termiti.debug`.

## [2026-12-28] feature | Kampaň: Thodos s brzkým zvratem, Shadowsoul v Kerningu

- Thodos přestavěn: Bash je třetí, po něm mezihra `denik` a boj proti ostrovu (Domobrana, Rybář, Kněz). Goblin Šaman, Berserk a Troll z kampaně odešli, jejich obrázky v projektu zůstaly.
- Podle autora: Thodosané jsou tajní uctívači Sinistera a mají všude jeho obrazy. Bash to chtěl ohlásit na pevnině, proto ho prokleli a vyhnali. Mezihry `hospoda` (obrazy pod plachtou) a `denik` (plachty dole).
- Shadowsoul se přesunul k ostatním elitním bossům Kerningu vedle Kasadyi. Zrada se odhalí po Sitrim, závěr Síně smrti patří Rahovarthovi.
- Nový test hlídá, že soupeř nezačíná na svém cíli hradu (jinak vyhraje v prvním kole). Čísla obtížnosti v [[systems/campaign]].
- Síň smrti přemalovaná podle autora: kostel s malou arénou, dvě klece a lóže, ze které se dívá Rahovarth s Barbasem a Dagonem. Důl v Kerningu má vlastní bojiště `castle_background_dul`. Vybrané varianty nasazuje `tools/kampan_nasad.py <dávka>`.

## [2026-12-28] art | dávka posledni_rodu (tools/art_batch.py)

- Poslední svého rodu: Low angle view from behind of one lone hooded heir with a long torn crimson cloak and a sword resting point down, standing before a line of broken stone statues… (krea, varianta 3, seed 980215703774) + reflektor.
- 512×512 do `res/drawable`, miniatury `server/art/*.webp` 80×112, `artScale = 0.80f` bez posunů ořezu.

## [2026-12-28] feature | Karta „Poslední svého rodu“ (`"200"`)

- 8 kamene, legendární: pokud v lízacím balíčku nejsou dvě stejné karty, nastaví hrad i hradby na hodnoty ze začátku hry, nahoru i dolů. Nová podmínka `UniqueDeck` a efekt `ResetCastleWall`, popis v [[cards/effects]].
- Rozhodnutí autora: „nastav“, ne „doplň“ (silná proti útoku, slabá pro stavitele). Kontroluje se aktuální balíček, prázdný vyhoví. Soupeř ji může pokazit krysami a bombami.
- Měření v Node (AI ze hry na obou stranách, soupeři = šablony, asi 21–23 tisíc her na variantu): balíček bez dvojic 47,8 % s kartou, 43,5 % bez ní; běžné šablony 50,0 % s kartou, 51,1 % bez ní. Cena 7, 8 i 9 vychází stejně.
- Obrázek z dávky `posledni_rodu`, animace a zvuk zatím sdílí se Základním kamenem (`"035"`).
- Sítě Mistra kartu neznají (`tools/ai/features.js` ji vynechává, aby seděl počet vstupů). Zařadit při dalším učení od začátku.

## [2026-12-28] feature | Kampaň: mezihra s Daroxem

- Nová mezihra `darox` po Shadowsoulovi, před Kasadyou (rozhodnutí autora). Podle questu „Temný hlas“: posel se nechal zatknout a nabízí část moci svého pána. Jméno Rahovarth nepadne, zrada zůstává až po Sitrim.
- Předlohy lokací: snímky ze serveru Sinister. Podle nich se malují nové obrazy Thodosu (`kampan_thodos3`) a Kerningu (`kampan_kerning3`), zatím jen návrhy.
- Obraz `mezihra_darox`: varianta 4 z dávky `kampan_darox`, obličej v Qwen nahrazen tmou a rudýma očima podle snímku ze serveru.

## [2026-12-28] update | Rahovarth has two faces

Horned friend on the road, crowned skeleton after the betrayal (user decision after the Gehenna tour). Second page of interlude `zrada` in cs/en, `CampaignScenes.kt` points to `mezihra_zrada_2` (installed, variant v2 chosen by the user, hands are correct). Boss texts mention bony hand and skull.

## [2026-12-28] update | New campaign location Exatram and Tarkan

Source: user's Minecraft tour, Tarkan's books and quests (Exatram, Vševidoucí oko). `loc_exatram` before `loc_sin` with 4 opponents (Banshee and Summoner new, Doomguard and Azazel moved from the volcano, their old scenelets dropped); 68 opponents, 9 locations, 47 scenelets, 15 interludes. Rahovarth's lines from the moved fights went to Infernal and Soulreaper. All pictures installed (batches kampan_exatram, kampan_tarkan, kampan_tarkan2). Not compiled and difficulty not measured (Gradle paused by the user).

## [2026-12-28] update | Přestavba kampaně podle fotek ze serveru

- Nové lokace Mrazivá pustina (`mra_`) a Komnaty zla (`kom_`), nový soupeř Obsidián, boss Dominoru je Postava v kápi. Pryč jsou Thane a Mokřadní Druid, Horník a Kovář jsou už jen v mezihrách. 73 soupeřů, 11 lokací, 21 meziher.
- „Prokletá sopka“ v autorově světě není: lokace `loc_dragon` se jmenuje Gehenna (rudá hora) a `loc_gehenna` Za pekelnou bránou.
- Král zombií má nápis DIE KID, Kasadya dvě scénky (čtyři akolyté, zatím bez druhé fáze boje).
- Bojiště vybírá `campaignBattlefield(id)` v `CampaignScenes.kt`, každý význačný soupeř má vlastní. Podrobnosti v [[systems/campaign]].

## [2026-12-28] art | Bojiště v měřítku hradů

- Připomínka autora: hrad nesmí vypadat jako pro mravence. Nový nástroj `tools/bojiste_kampan.py` složí bojiště s hrady stejně jako hra. Neprošly síně s nábytkem a zdí zblízka (Drakhar, portál, katakomby, obětní síň, Permafrost, Komnaty, kanály, jeskyně, důl, Síň smrti), znovu se malují v dávce `kampan_bojiste`.
- Pravidlo je v [[systems/art-pipeline]].

## [2026-12-28] feature | Shadowbeast jako výzva po kampani

- Lokace `loc_portal`, soupeř `vyz_shadowbeast` (2 fáze), `CampaignScene.end`, `visibleLocations` ve třech krocích. Popis v [[systems/campaign]].
- Obrazy: dávka `kampan_shadowbeast2`; do výběru autora jsou ve hře zástupné výřezy bojiště.

## [2026-12-28] feature | Kasadya má druhou fázi

- `BossPhase`, `PlayerState.nextPhase` / `risen`, `BOSS_RISES`, `GameViewModel.bossRise`, `BossPhaseTest`; popis v [[systems/campaign]]. Obraz s akolyty se přesunul z úvodu doprostřed boje.
- Nový portrét `kasadya_promenena`: dávka `kampan_kasadya2`, autor vybral č. 3.
- Obětní síň nasazená (`kampan_ritual2` č. 1).

## [2026-12-28] art | Nová bojiště a scénky nasazené

- Dávka `kampan_bojiste` (krajiny v měřítku hradů) nahradila 11 bojišť: katakomby, Permafrost, Drakhar, portál, Komnaty zla, kanály, jeskyně, Kasadya, důl, prastaré ruiny a Síň smrti. Barvy země v `sceneLook` jsou změřené nástrojem `tools/bojiste_kampan.py`. Obětní síň: dávka `kampan_ritual2`, čeká na výběr autora.
- Scénky: Král zombií (DIE KID a upadlé čelisti), Lycosa jako skutečný pavouk, Ymir, Stíny pod Dominorem, náhrobek, kocour, Kasadya s akolyty, Morous a Síň smrti podle staré fotky.
- Obtížnost nových soupeřů naladěná, čísla v [[systems/campaign]]. Autor chce teď přednostně grafiku, lokace a příběh.

## [2026-12-28] feature | Nová lokace Draunn a Nightmare v Temném lese

- Podle autorových záběrů ze serveru: `loc_draunn` (Vlkodlak, Zkažený, Hellscream, Demor) mezi Dominorem a Drakharem, `swp_nightmare` po Damienovi. Mezihry `draunn` a `otisk`, skrytá stopa k Rahovarthovi (větší otisk, jablko), popis v [[systems/campaign]].
- Bojiště `draunn`, `draunn_puklina`, `studna` s barvami země v `sceneLook`. Dávky obrazů `kampan_draunn` až `kampan_draunn5`; pečeť a Hellscreamův trůn doupravené přes `scenky.uprav`.
- Celkem 81 soupeřů ve 13 lokacích, `CampaignDataTest` upraven, `deckbuilder.html` přegenerován.
- Autor obrazy ještě neschválil jednotlivě, celou kampaň si projde najednou.

## [2026-12-28] ui | Bojiště: počítadla bez ikonek, konec tahu bez čísla kola

- `ArenaHpMedallion` nemá ikonu hradu a hradby, `ArenaEndTurnButton` nemá parametr `round` a nápis je uprostřed (offline i online).
- Hradby jsou o 24 % větší (`WALL_W`/`WALL_H` 52 × 72 dp v `GameBattlefield.kt`): autor vybral variantu B z `tools/hradby_velikost.py`. Hranice poškození: celá od 37 % maxima, popraskaná od 25 %, pobořená od 12 % (dřív 30 a 15 %). Hradba roste od 85 % velikosti (dřív 70 %) a začíná růst od 37 % životů. Náhled `tools/hradby_stavy.py`; stejné hodnoty jsou v `tools/castle_damage.py`.

## [2026-12-28] ai | Měření sítě běží na Serveru souběžně s učením

- `koordinator.js` umí vlastní úlohu pro jeden PC, `smycka4.js` podle toho měří na Serveru. Popis v [[systems/ai-training]].

## [2026-12-28] feature | Kampaň: Windfall, vchod k Shadowbeastovi a kruh ledových pilířů

- Mezihra `windfall` (přístav pod hradem, bedna jablek), scéna `sc_shadowbeast_0` s cedulí „Vstup zdarma“, nové bojiště `shadowbeast` s vlastním řádkem v `sceneLook`, scéna Ledové okultistky podle záběru ze serveru. Dávka `kampan_windfall`.

## [2026-12-28] fix | Kraje obrazovky nikdy nezahrají kartu

- `dragZone` v `HandDrag.kt`: kraj je zahození po celé výšce, i když už se v kole zahazovalo; karta se vrátí do ruky a telefon zavibruje. Test `DragZoneTest`.

## [2026-12-28] change | Kampaň: Exatram hned za Draunnem a nová Tarkanova linka

- `loc_exatram` je mezi Draunnem a Drakharem (dřív skrytý za Kerningem), soupeři zeslabeni a přeměřeni: Banshee 76, Doomguard 51, Azazel 81, Summoner 59 (150 her).
- Nové mezihry `elmor`, `bratr`, `prosba`; přepsané `erwin`, `chlapci`, `windfall`, `tarkan`, `hlas`, `zrada` (3 strany, vysvětlí větší otisk z Draunnu) a závěr. Azazel už nemluví o Sinisterově smrti. Dávka obrazů `kampan_tarkan3`.

## [2026-12-28] fix | Nový portrét Okultistky z Kerningu

- `sopka_okultistka` měl zdeformovaný úzký obličej; nový portrét (dávka `kampan_okultistka2`) a podle něj přemalované obě scénky `sc_okultistka_1/2`.

## [2026-12-28] feat | Úvodní scénky pro všechny soupeře kampaně

- Každý z 81 soupeřů má před bojem 2–3 obrazy s textem (cs i en); přibylo 109 obrazů `sc_u_*` (13 MB).
- `CampaignScene` už nemá příznak `after`; obrazy po výhře jsou v `end`. Tlačítko Scénka u poraženého soupeře přehraje i je.
- Test `everyOpponentHasTwoIntroPictures`; scénář a nástroj `tools/art_batches/uvodni_scenky.txt`, `tools/uvodni_scenky.py`.

## [2026-12-28] build | Obrázky hry převedeny z PNG do WebP

- 616 PNG v `res/drawable*` (200 MB) → WebP (33 MB), názvy a rozměry beze změny; obrazy v kvalitě 90, průhledné 95, malé a tenké prvky bezeztrátově (`bg_separator` jinak ztrácel barvu). Nástroj `tools/png_webp.py`.
- Nástroje na grafiku čtou a ukládají WebP (`art_batch.py`, `castle_skin.py`, `castle_damage.py` a další); po starším nástroji, který uloží PNG, spustit `png_webp.py`.
- Další rezerva: zvuky ve WAV (284 souborů, 66 MB) a hudba MP3 (42 MB).

## [2026-12-28] build | Zvuky v OGG a úklid nepoužívaných obrázků

- 284 zvukových efektů z WAV (66 MB) do OGG Vorbis, nástroj `tools/wav_ogg.py` (kontrola délky, nástupu a hlasitosti); názvy beze změny, hudba MP3 nedotčena.
- Smazáno 22 nepoužívaných obrázků (stará kampaň, vyřazené scénky, `pribeh_princ`, `pribeh_plast`, `button_6`) a složky `drawable/icons`, `icons_add` (30 PNG, do hry se nedostávaly). Vše zůstává v historii gitu.

## [2026-12-28] feature | Repliky soupeřů během boje

- Všech 81 soupeřů mluví v bublině pod portrétem: začátek, velká rána (dá/dostane), vlastní karta, smrt; Kasadya a Shadowbeast i po povstání. Přednost mají původní hlášky ze serveru.
- `BossTalk.kt`, texty `tools/art_batches/repliky_boje.txt` + `tools/repliky.py`, test `BossTalkTest`. Výsledek po výhře čeká o 2,6 s déle.

## [2026-12-28] fix | Otočené hrady, posuvný výsledek a nová Pijavice

- `castle_citadela`, `castle_player_4` a `castle_player_20` měly bránu vlevo; zrcadleny obrázky i stavy poškození, světla, ohně, prapory a podklady pro `castle_damage.py`. Pravidlo platí dál: brána vpravo, soupeřovu stranu zrcadlí hra.
- `CampaignResultScreen`: obrazovka se neposouvá, posouvá se jen text příběhu v desce.
- `fx_pijavice` překreslená podle karty (`tools/pijavice_fx.py`), `leechThrow` se vlní přes nové `G.wave` (mesh).

## [2026-12-28] fix | Malý nápis Bojuj

- `CampaignIntro` a `CampaignResultScreen`: řada tlačítek se při nedostatku místa zmenší celá (`shrinkToWidth`), ne jen poslední tlačítko; Bojuj má písmo 17 sp.

## [2026-12-28] fix | Bubliny bossů běžnými písmeny

- `BossTalkBubble` používá písmo příběhu místo Cinzelu (ten má jen verzálky).
- Nový `tools/prehled_lokace.py`: očíslovaný přehled lokace (obrazy, texty, hlášky) do `design/prehled/<prefix>.html`.

## [2026-12-28] change | Úvod Thodosu a kontrola logiky celého příběhu

- Úvod lokace (`LOCATION_INTROS`), tlačítko Příběh v lokaci, starý prolog a mezihra `hospoda` zrušeny.
- 49 textů opraveno podle toho, co hráč v tu chvíli ví, a podle `quests.yml` autora (loď bez posádky, lístek za Bashe, Ydrai z mapy v deníku, čtyři mágové od Horníka, Prorokova vize, Rahovarthova proměna).
- Obrazy: v každém domě jen jeden obraz Sinistera a visí na očích; Tarkan má hůl s krystalem místo halapartny; Vzpomínka má vlastní obraz `mezihra_vzpominka`; opraveny `mezihra_prosba`, `mezihra_cela`, Sabatha, Morous u Nybrase.

## [2026-12-29] change | Sinister ve vězení jako dospělý, Tarkan jako přeživší mág

- Podle autora: žádné dětské vězení. Přepsáno 12 textů (Ocelák, `kovar`, `cela`, `prorok`, `erwin`, `bratr`, `chlapci`, `tarkan`, Silvos, Yavimaya, Viper, Seth) v obou jazycích a obrazy `mezihra_cela`, `sc_kovar_1`.
- Sinister má všude zelené oči: portrét v hospodě (`mezihra_hospoda_1`, jen tlumená zelená záře bez zorniček) i malý princ na obraze v Komnatách zla (`mezihra_komnaty`); text `uvod_thodos` upraven.

## [2026-12-29] change | DEBUG: zapomenout postup kampaně, jasnější Drancovač a Rybář

- Profil → DEBUG → Zapomenout postup kampaně (`CampaignManager.debugForget`, dvojí klepnutí): smaže výhry i zhlédnuté scény, vyplacené odměny nechá.
- Texty `gob_looter` a `gob_fisher`: kdo bylo těch dvanáct a proč tě Rybář nechce pustit.
- Oprava: systémové Zpět na výsledku přeskočilo mezihru (třeba Deník po Bashovi). Neviděná mezihra se teď navíc přehraje při vstupu do lokace.
- Sinister u Dragy a po prasknutí pečeti už není rytíř ve zbroji: nové `mezihra_draga` (Temný pán, Baal s Lacielem, zelený obelisk) a `mezihra_pecet` (jeho roucho); text `draga` upřesněn.
- Temný les: Prokletá bludička vyřazena, v příběhu autora není (80 soupeřů).
- Sinister po výhře a v závěru zohavený peklem, stejné roucho jako v boji; dřevěný koník ze závěru pryč, u Erwina vysvětlen.
- Dominor: mezihry `kovar` (okovy) a `cela` zrušeny; Prorok ukáže v tranzu antimagickou zónu se čtyřmi mágy a její prolomení Baalem a Lacielem (`prorok` 3 obrazy). Obsidián už neprozrazuje čtyři mágy předem.

## [2026-12-29] update | Kampaň: revize příběhu a obrazů lokaci po lokaci
- Nová stránka `systems/story-canon.md`: časová osa z quests.yml, co hráč kdy ví, pevný vzhled postav, seznam toho, co v předloze není.
- Texty: pryč dvanáct trosečníků, sto let strážce orbu, „bylo mu sedm“, Tarkanův nápis; nové úvody Temného lesa, Pustiny, Dominoru, Drakharu, Komnat a Gehenny; po nezávislé kontrole opraveno 12 míst (hodiny posílají časem, Obsidián, rod hráče, čeština).
- Obrazy: 112 scén přemalováno a 11 nových úvodních obrazů; Prorokovo vidění, Draga a závěr mají Sinistera v jeho rouchu, Baal, Laciel (čtyři ruce), Erwin a Morous všude stejní; vše podle portrétů postav (`tools/obraz_ref.py`, výběr `tools/art_batches/revize/vyber.json`).
- Karta Rahovartha je zahalená („Temný hlas“), dokud nepadne Sitri.

## [2026-12-29] ai | Noční trénink rady, krok 187

- Proti `hry150n` 53,1 / 55,1 / 53,6 % (stejný balíček / super náhodný / nová karta), nezávisle změřeno. Do hry zatím nenasazeno, viz `wiki/systems/ai-training.md`.

## [2026-12-29] story | Střední část kampaně a hrob

- Smazán hrob v Pustině (`hrob`, `mezihra_hrob.webp`).
- Cesta do pekla podle questů: Catcher → Komnaty → král Guardshire → Therrorkarův odboj. Rahovartha hráč potká až u odboje pod Gehennou (`ohen` je teď 2. strana `uvod_gehenna`), sám řekne, že žil v Elmoru.
- Nit „to nejsem já": Prorok → Tarkan (`bratr`, nová 2. strana) → rub obrazu v Komnatách → Baal → Tarkanovo přiznání.
- Draunn má důvod (démony by si podmanil Sinister), ubrány nápovědy na Rahovartha (klobouk, Demorova „větší ruka"). `zrada`: Rahovarth hráče viděl ve Vševidoucím oku.
- Rahovarth (rozhodnutí autora): od chvíle, kdy mu Sinister dal moc, nemá lidskou tvář; mění podobu i hlas. Řekne to sám u ohně, v `zrada` ukáže tu pravou (lebka).
- Ydrai reaguje na Bashův deník (podle questů). Po Sinisterovi nová 1. strana `kanaly`: odboj slaví, Therrorkar se ptá na hlas, Rahovarth zmizel.

## [2026-12-29] story | Ledový orb, škola dvou bratrů a Tarkanův portál

- Pustina: orb drží oheň pouště, chrání před pohledem Mrazivého démona a u pekelné brány (`brana`) před lávou. Nový závěrečný obraz `sc_mra_orb`.
- Drakhar: učili se tu Tarkan a Sinister (sešit S., třídní kniha, lavice T a S, stránka pro bratra). Nový závěrečný obraz `sc_strazce_3`.
- Portál Shadowbeasta otevřel Tarkan, když hledal bratrovu duši; Denerik ve hře není. `mezihra_portal` a `mezihra_brana` přemalované.
- Exatram: Azazel a Summoner mají méně vtipů.

## [2026-12-29] campaign | Kerning zkrácen na 9 soupeřů

- Na přání autora pryč Krvelačná piraňa, Topivec a Leviatan (data, texty, repliky, obrazy). Kampaň má 77 soupeřů.
- Navázání: za Služebníkem je stoka, Čistič kanálů uvádí Hniláka (`sc_kan_cistic`, dřív obraz u piraně), Sinisterovu sílu pozná hráč u Sabathy.
- Drakhar: Spektrál řekne, že portál do pekla je ze Sinisterova sešitu.

## [2026-12-29] art | Obrazy k orbu, škole a stoce

- Nové závěry `sc_ucen_4` (sešit S) a `sc_spektral_4` (třídní kniha). Přemalované `sc_kan_cistic` (stoka místo piraní), `sc_shadowbeast_0` (Tarkan drží portál), `sc_u_mra_demon_3` (orb pije mráz). Podklad `tools/art_batches/revize/orb_skola2.json`.

## [2026-12-29] story | Revize příběhu šesti kritiky, nová bojiště a obraz kampaně

- Texty (cs i en, `texty_swarm.json`): důvody k soubojům v Pustině a Dominoru, důvod jít do Komnat, Tarkan po Sinisterově smrti, jméno hráče, výplata časové smyčky a Prorokova zakrytého obrazu, epilog 1–5. Vlastní doplňky jsou v `story-canon.md`.
- Bojiště: `castle_background_thodos` (dřív savana), nové `castle_background_komnaty` a `castle_background_sin`. Savana zůstává v běžných hrách.
- Menu: obraz dlaždice Kampaň `kampan_trun` (Sinister na krystalovém trůnu).
- Přemalované vadné scény podle kontroly obrazů (`kritika_swarm.json`).

## [2026-12-29] story | Druhé kolo šesti kritiků

- Známky 8,5 (texty, pět kritiků) a 8 (obrázky). Opravy v `texty_swarm4.json` a epilogu 2–4: Tarkan ví o Erwinově úkolu, král Guardshire neprozrazuje, že Tarkan žije, Sinister výslovně umírá, Erwin reaguje na živého Tarkana, vysvětlené prázdné místo po paměti, Rahovarthova proměna jako odměna.
- Nová bojiště: `trun`, `temny_les`, `orci_tabor`, `podledem` a `ledovy_dul` (Strážce orbu; `winter` zůstává běžným hrám). Opravené scény: `kritika_kolo2.json`.

## [2026-12-29] story | Rozhodnutí autora: Sinisterovo tělo a Rahovarthova kapacita

- Tělo Sinisterovi složili démoni v pekle temnou mocí (`prorok`). Rahovarth neunesl celou Sinisterovu moc, proto se rozlila po světě (`zrada`, `kanaly`, `sin_rahovarth`, epilog 2); pití z dlaně hráče zrušeno.

## [2026-12-29] story | Mezihra Jak vzniklo peklo

- Nová mezihra `peklo` po Kasadye (konec Kerningu) podle předlohy [6249], obrazy `mezihra_mitgard` a `mezihra_peklo`.

## [2026-12-29] story | Tarkanovo očarování a Dragin dopis

- Znamení v dlani je Tarkanovo očarování (`elmor`, epilog 2; místo „prázdného místa“). Nová mezihra `dopis` v Mrazivé pustině, obraz `mezihra_dopis`, výplata v epilogu 4.

## [2026-12-29] story | Thodos přepsaný: zlatá mísa, Bashův emerald a kapitán

- Nové pořadí Drancovač, Průzkumník, Král, Bash, Domobrana, Kněz; Rybář už není soupeř (76 soupeřů). Texty `texty_thodos_misa.json`, obrazy `thodos_misa.json`, `thodos_misa2.json`, `thodos_emerald.json`.
- Dvě nová bojiště: `castle_background_thodos` (přístavní město) a `castle_background_thodos_pobrezi` (pobřeží vraků), dávky `bojiste_thodos2.json` a `bojiste_thodos3.json`.
- Obtížnost přeměřená, čísla v campaign.md.
- Deník mísu nezmiňuje (rozhodnutí autora): Bashe prokleli Thodosané, k čemu mísa je, prozradí až Kněz.

## [2026-12-29] ui | Předmenu Roguelike, bez otazníků u Kampaně a Roguelike

- `RogueModeScreen` v `ModeScreen.kt` (společný `ModePage`): vysvětlivky, Nový run / Pokračovat / Vzdát se, Pravidla. Konec runu a odchod z bitvy se vrací sem. `rulesCampaign` smazán.

## [2026-12-29] story | Temný les po připomínkách autora, Prorok vidí budoucnost

- Imp, Damien (scéna přeměny), Nekromancer (facepalm) a Nightmare (nové texty, vazba na ztracenou paměť). Prorok „vidí, co teprve přijde“, ne minulost.

## [2026-12-29] story | Třetí kolo kritiky (7 kritiků) a nezávislí čtenáři

- Známky: hlasy 8, humor 8, čeština 7,5, detektiv 8, obrazy 7,5, zdravý rozum 7,5, předloha 8. Nezávislí čtenáři bez poznámek: Sonnet 7, Haiku 5, Gemma 4 (místní) 8.
- Texty: `texty_kolo3.json`, `texty_kolo3b.json`, `texty_kolo3c.json`, `texty_nezavisli.json`, 28 hlášek v `repliky_boje.txt`, epilog 1, 2, 4 a 5 (i záloha v `LanguagePack.kt`).
- 24 přemalovaných scén (`kritika_kolo3.json`, výběr `kritika_kolo3_vyber.json`), 22 starých obrazů smazáno. Laciel má po boji jeden obraz místo dvou.
- Dosud nerozhodnuto (autor): vtip s Temným mágem na poslední stránce, Strážce Drakharu jako vetřelec z portálu.

## [2026-12-29] story | Čtvrté a páté kolo kritiky

- Čtvrté kolo: Sonnet 7, Opus 7, tempo 6, hrdinova linka 6, čeština 8,5, angličtina 8. Páté kolo po přepisu: Sonnet 7, Opus 7,5, Haiku 4, kontrola návaznosti 8,5. Cíl 9 zatím nesplněn.
- Hlavní motiv je **jméno hrdiny**: prázdný límec na Thodosu, čárka v seznamu mrtvých, jméno vyslovené v Dominoru, zapomínání u vrat, předání Tarkanovi v epilogu 3.
- **Dragin dopis hraje:** Erwin ho čte a nevěří mu (nová druhá stránka `erwin`), hrdina ho čte nahlas Sinisterovi, král si to v epilogu 4 vyčítá.
- Nová prostřední stránka `tarkan` (obraz `mezihra_tarkan_talir`): „Odpustit ti to dneska neumím. Ale najez se.“
- Rahovartha zničí jeho chamtivost: vytáhne z hrdiny všechnu tmu a neunese ji.
- Nové texty PO u dvanácti soupeřů v Dominoru, Kerningu a Síni smrti, druhý otisk dlaně ve stoce, Morous odemkne vrata.
- Texty: `tools/art_batches/revize/texty_kolo4.json`, `texty_kolo5.json`, `texty_kolo5b.json`; epilog 2 až 5 i v `LanguagePack.kt`; výkřiky v `repliky_boje.txt`.
- Zamítnuto: Tarkan podezírá Rahovartha před Sitrim (autor chce odhalení až po něm).

## [2026-12-29] story | Šesté kolo kritiky a poslední průchod

- Známky: Sonnet 7, Opus 7. Tempo podle střihače: Drakhar 5 → odhad 7, Kerning 5 → odhad 6,5.
- Drakhar: sešit od Učně je věc, o kterou se bojuje, portál zavře hrdina. Kerning: stopa vede od světla přes svíčky a bedny k Daroxovi.
- Princovo tělo vynese hrdina před bránu, lávový orb zhasne s ním, Rahovarthova lež o pečeti je uvěřitelnější, na oslavě zazní „Už je po něm!“ ze vzpomínky.
- Podtitul Sinistera „Pán Gehenny“ (starý prozrazoval konec).
- Texty: `texty_kolo6.json`, `texty_kolo6b.json`, epilog 3 i v `LanguagePack.kt`.

## [2026-12-29] story | Závěr kol kritiky

- Závěrečná známka: čtenář bez znalosti příběhu 7 (Opus), kontrola návaznosti 9. Cíl 9 od nezávislého čtenáře nesplněn, brání mu stavba (délka Kerningu, cesta od princovy smrti ke Zradě).
- Opravy: nový plášť z tábora, Tarkan pro bratra půjde s otcem, dozví se o hlasu, Tarkan slyší o budoucnosti, stránka VELKÉ DVEŘE je spálená, věta v epilogu 2 rozdělená.
- Texty: `texty_kolo7.json`, `texty_kolo8.json`.

## [2026-12-29] ai | Nezávislé srovnání sítě z kroku 303

- Samotná síť poráží `hry150n` v 53,7 / 56,7 / 54,2 % her, celý Mistr s ní ale nynějšího Mistra průkazně neporáží (asi 51,2 ± 1,9 %). Nenasazeno, viz `wiki/systems/ai-training.md`.

## [2026-12-29] ai | Mistr se sítí z kroku 303 v aplikaci

- `telefon.js` balí `hry303.json` + `kritik303.json`, pravidla v `ai.js` jsou nynější (včetně karty 200). Nainstalováno do telefonu.

## [2026-12-29] story | Thodos srozumitelně, popisky soupeřů, text mimo obraz

- Podle připomínek autora přepsány všechny texty Thodosu včetně hlášek v boji a krátké popisky všech 76 soupeřů, česky i anglicky (`texty_thodos2.json`).
- Obrazy: průzkumník má i na portrétu jednu botu, král ji má na levé noze (zrcadlově), Domobrana bez seznamu mrtvých, goblini házejí střepy mísy (`thodos_opravy.json`).
- Text scének je nahoře, u meziher dole vedle tlačítek nebo nahoře vedle nadpisu; tmavý je jen pruh pod textem.

## [2026-12-29] story | Zlatá mísa studí

- Text mezihry `misa`: chlad je jen vlastnost kovu, ale hráči svítí znamení v dlani a má z mísy zvláštní pocit (`texty_misa.json`).

## [2026-12-29] update | Celá kampaň přepsaná srozumitelně

- Podle vzoru Thodosu přepsáno 70 soupeřů, 28 meziher, epilog a hlášky v boji (cs i en): žádné hádanky, důležitá fakta řečená přímo. Úlohy `tools/art_batches/revize/texty_prepis.json`, `texty_prepis2.json`, `texty_prepis3.json`.
- Podle rozboru od ChatGPT jasně řečeno: cesta časem a ztráta vzpomínek, Tarkanova vina za mor v Exatramu, proč Rahovarth posílal démony, k čemu je očarování v epilogu.
- Baal říká naplno, že prince ovládá pečetí; Rahovarth to zapře. Zrada zůstává až po Sitrim.
- Vypuštěno: mlýn a nekrolyti ve Windfallu (čeká na souhlas autora).
- Pět čtenářů (dva hráči, logika, obrazy, angličtina); opraveno mimo jiné: kdo mluví u Shadowbeasta, spálené dopisy Deathhanda, hledání Síně smrti ve Vševidoucím oku, odkud hráč ví o démonově síle, texty mimo obraz (Viper, Baal, Okultistka, Seth, Barbas, Lichův stromek).
- Obrazy: `sc_hornik_2` jeden pár očí, `sc_u_kan_shooter_1/2` zelená záře; u Tarkanova stolu je text nahoře, aby byly vidět talíře.

## [2026-12-29] update | Motivace postav v příběhu

- Podle autora doplněno, co kdo chce: démoni chtějí rozšířit Gehennu na celý svět (Prorok, Therrorkar, Baal, Přízrak, Jak vzniklo peklo), Sinister byl jejich loutka, Tarkan chtěl portálem do Exatramu spojit svět s jiným a teď se schovává a svět té tmy zbavuje, Rahovarth jedná sám z chamtivosti. Úlohy `texty_motivace.json`, `texty_motivace2.json`.
- Temný hlas už neříká, že chce svět zničit, ale podmanit si ho.

## [2026-12-30] fix | Thodos: boty krále, halapartna, scénka po výhře

- `sc_kral_1`: král má jen jednu (levou) botu. `sc_domobrana_nedam`: zmizela halapartna v helmě. Úloha `tools/art_batches/revize/thodos_boty.json`.
- Obraz po výhře se už neukazuje před bojem s dříve poraženým soupeřem (`CampaignIntro.kt`), jen na obrazovce výsledku.
- Kapitán: „plujeme do Ydrai“.

## [2026-12-30] update | Příběh: druhá kontrola od ChatGPT (8/10)

- Opraveny nejasné věty (`tools/art_batches/revize/texty_chatgpt2.json`), hlavně kdo co dělá a koho se věta týká.
- Časová osa: Tarkana vyloučili za portál do Exatramu ještě jako žáka, tedy dřív, než pomohl uvěznit Sinistera.

## [2026-12-30] update | Výsledek kampaně a úvod před bojem bez posuvníku

- `StoryText` (`CampaignIntro.kt`) zmenší písmo ze 14 sp, dokud se text nevejde celý; posuvník zmizel na výsledku i v úvodu.
- Výsledek (`CampaignResultScreen.kt`): širší deska, jméno s podtitulem a odměna každé na jednom řádku.

## [2026-12-30] update | Zlatá mísa pálí

- Podle autora mísa lehce pálí do rukou (dřív studila). Že Kněze nepálí, je naše doplnění. Úloha `texty_misa_pali.json`.

## [2026-12-30] update | Thodos: hrady a bojiště, opravy obrazů, příběh v odstavcích

- Goblinní tábor jako hrad mají jen goblini. Bash: `castle_player_28`, Domobrana: `castle_player_33`, Kněz: `castle_player_31`; každý má vlastní hradbu, rub karet i prapor.
- Nová bojiště `castle_background_thodos_tabor` (goblini) a `castle_background_thodos_jeskyne` (Bash), dávka `bojiste_thodos4.json`; `castle_background_thodos_pobrezi` smazáno.
- Přemalováno: ruce u smaragdu (`mezihra_emerald_dlan`), odplutí z Thodosu (`mezihra_odplouva`: přirozený ostrov, málo střepů), druidi (`mezihra_druidi_dlan`: navíc ruce a hole).
- Draga: démon Sinisterovi položí ruku na záda a něco mu udělá; před smrtí Sinister řekne, že pečeť prolomil a Baal ji opravil (podle předlohy).
- Texty příběhu jsou bez zalomení řádků, každá stránka je jeden odstavec (`texty_odstavce.json`). „Tma do dlaně“ u druidů, Tarkana, Rahovartha a Proroka řečena jednodušeji (`texty_tma.json`).

## [2026-12-30] update | Noční kontrola kampaně: hrady, bojiště, obrazy, texty

- Sedm agentů prošlo všech 248 obrazů, texty a hrady 76 soupeřů; opravy dělány na jednom místě.
- **Hrady podle soupeřů** (`CampaignData.kt`): dřív měly `castle_citadela` čtyři lokace, `castle_hory` a `castle_baziny` dvě. Teď má každá lokace vlastní tvář, viz tabulka v `systems/campaign.md`. Postava v kápi (`dwf_hooded`) má hrad, hradbu, prapor i rub karet hráče (`GameScreen.kt`).
- **Nová bojiště** (`bojiste_noc.json`, `_noc2`, `_noc3`): trůn, Exatram, Dominor, hřbitov Nekromancera, Měsíční studna, dvůr Drakharu, Drakhar, zmrzlá poušť, katakomby, jeskyně Shadowsoula, Draunn, Komnaty zla, Síň smrti a noční Thodos (`thodos_noc`, Kněz). Vize ohnivého světa má `vulcan`, Kukudrap a Hrdlořez `swamp`.
- **Přemalované obrazy**: `tools/art_batches/revize/noc_1.json` až `noc_6.json` (prsty a ruce navíc, věci ve vzduchu, obraz proti textu). Nový obraz `mezihra_draga_2`: démon s rukou na Sinisterových zádech.
- **Texty** (`texty_noc.json`, `texty_noc_draga.json`): jasný mluvčí, dvě řeči za sebou spojené, Rahovarth moc nejdřív dostal a pak ji tajně bral dál, první svět shořel, protože moc nikdo neunesl.

## [2026-12-30] ai | Trénink do kroku 500 a srovnání
- 12 hodin tréninku na Doom a Server; nová síť vyhrává nad `hry303` 51 až 52 % her. Zabalena do aplikace jako `hry454.json` + `kritik454.json`, viz `systems/ai-training.md`.

## [2026-12-30] ui | Obrazovka po prohře v kampani
- Místo prázdné desky hláška soupeře, důvod prohry, kolo a dva ukazatele hradů; portrét má stejný rám jako jinde. Remíza má vlastní nadpis.

## [2026-12-30] story | Druhý posudek ChatGPT (7/10)
- 29 drobných oprav jasnosti (`texty_gpt3.json`). Nepřevzaty rady, které mění děj nebo rozhodnutí autora (DIE KID, „půjčujem“, znamení bere vzpomínky) a vysvětlují pointy.

## [2026-12-30] story | Tempo Drakharu a Komnat zla
- Nová mezihra `sesit` po Stínu zla (5. z 8 soupeřů): Tarkan pozná v sešitě cizí písmo. Dozvuk: Orochi (zelené oči v noci), `chlapci`, `prosba` (písmo bylo Baalovo). Souhlas uživatele 2026-12-30.

## [2026-12-30] story | Druhý názor přes Codex (Astra 6.3)
- `sesit`: Tarkan už neslibuje pátrání, které nikdy nepřijde; `chlapci`: hrdina závěr jen naznačí.

## [2026-12-30] ai | Kontrola tréninku a příběhu od ChatGPT (Astra 6.3)
- `tools/chatgpt.py`: pošle zadání (a obrázky) přes Codex CLI, odpověď uloží do souboru.
- `rada.js`: stejná karta už není mezi možnými tahy dvakrát (dřív 1,4 % rozhodnutí); `site.js` přegenerován.
- Příběh, 18 míst + epilog 3 a 4: hrdina spálí obě kouzla z Bratrova sešitu (MALÉ DVEŘE mu dřív zůstalo), princ odpoví na slib králi („Už to nebolí“), pečeť je na Sinisterových zádech, jasnější věty.

## [2026-12-30] ai | Trénink rovnoměrně ve třech režimech
- `gen.js … vse … hry`: třetina her stejný balíček, třetina Super náhodný, třetina balíček s kartami po jednom kuse (dřív náhodné balíčky, půlka Super). Výpis `rez` = počty her.
- `ENT` 0,002 → 0,005 (víc zkoušení). Obě změny naráz, takže se nepozná, která pomohla.
- Obrázky od ChatGPT se nepoužijí, styl je hrubší než náš; zůstává ComfyUI.

## [2026-12-30] art | Karta Goblina Krále a úpravy obrazů přes ChatGPT
- `goblin_kral.webp` nově (Qwen, `revize/goblin_kral_karta.json`): kormidlo, jen levá bota.
- `sc_lucifer_skvrna` (koruna jako v `sc_lucifer_1`) a `castle_background_ritual` (menší náhrobky): úprava od ChatGPT, vlepené jen změněné místo (`tools/vlepit.py`).

## [2026-12-30] ui | Karta soupeře bez štítku BOSS
- `CampaignLocationScreen.kt`: hlavního soupeře značí legendární rám a červené číslo.

## [2026-12-30] art | Bashova ruka se smaragdem
- `mezihra_emerald_dlan`: úprava od ChatGPT, verzi vybral uživatel; ruka hrdiny je pryč, Bash má ovázané předloktí. `thodos_bash`: odstraněný falešný podpis.
- Poučení: u rukou počítat prsty a zkontrolovat, že při dlani nahoru nejsou vidět nehty.

## [2026-12-30] story | Kontrola celého příběhu 22 rolemi ChatGPT
- Dramaturg 8/10; nálezy ověřené proti textu a obrazům, převzaté jen potvrzené. Texty: `revize/texty_astra3.json`, `texty_astra4.json` a tři hlášky v `repliky_boje.txt`.
- 15 obrazů upravil ChatGPT (`revize/astra_upravy.json`, nový nástroj `tools/astra_upravy.py`), vlepené jen změněné místo (`tools/vlepit.py`).
- Odmítnuto: lebka místo rohaté podoby Rahovartha v Gehenně (proměna je v textu), nápisy v obrazech (hra je dvojjazyčná).
- Návrhy na změnu děje čekají na autora.

## [2026-12-30] story | Rozhodnutí autora po kontrole: dvoje hodiny, Tarkan uprostřed Kerningu
- Cesta v čase chce dvoje hodiny, v této časové ose se našly jen jedny: `portal`, `elmor` (nově 3 stránky), `oko`, epilog 2; do `mezihra_vzpominka` dvoje malé a různé hodiny podle autora: zlaté kapesní a přesýpací (`revize/astra_hodiny.json`).
- `tarkan` přesunutý za Hniláka (nově 4 stránky, první s čističem kanálů), `windfall` navazuje setkáním s Tarkanem. Sethův vzkaz v `hlas`. Hrdlořez: řečeno, kam hrdina jde.
- Texty: `revize/texty_autor5.json`, `texty_autor6.json`; pět rozporů po změnách našel ChatGPT, všechny opravené.

## [2026-12-30] story | Baalova pečeť je moc silná
- Podle autora: `prosba`, `hlas`, `tarkan`, `zrada` (`revize/texty_autor7.json`). Slib „zlomit pečeť“ a výmluva se zámkem jsou pryč.

## [2026-12-30] ui | Oživená bojiště kampaně
- `BattlefieldFx.kt` + data `assets/bojiste_fx.json` (co se kde hýbe, souřadnice 1200×400); místa v 29 malbách změřil ChatGPT, déšť, část blesků a trávu jsme doplnili sami.
- Náhled bez telefonu: `tools/bojiste_fx.py` (kontrola, body, snimky, video) počítá stejné vzorce. Měřeno na S23 (perf, Goblin Král, `thodos_tabor` = nejdražší scéna, klid bez zahrané karty, 10× 9 s): ~120 snímků/s, 0 zaseknutých, medián 13 ms, 99. percentil 15 ms, GPU 6 ms. Tablet neměřený.

## [2026-12-30] ui | Ladicí přehrávač cutscén
- `CutsceneDebug.kt`, Profil → Debug → „Projít všechny cutscény“: číslo stránky, zdroj a jméno obrazu, skok o 10, pamatuje si místo.
- Uživatel odkazuje číslem; dohledání: `python -X utf8 tools/cutscena.py <číslo>…` (stejné pořadí jako `allCutscenes`).
- Desky s textem před bojem a po výhře mají číslo předchozího obrazu a písmeno (8a, 8b); `CampaignIntro` a `CampaignResultScreen` mají pro ně parametr `preview`, který nic nezapisuje.

## [2026-12-30] art | Opravy cutscén podle čísel (2, 5, 6, 8, 10, 14)
- 2: přirozeně ležící ruka hráče. 5 a 14: dlaň se znamením zvednutá, aby ji nezakryl text. 8: goblin přistižený ve stejném záběru jako 7, bez hráče. 10: stejný goblin jako na 9. 6: „zlatou rituální mísu“.
- Zadání `tools/art_batches/revize/{ruka_goblini,dlan_knez,dlan_znameni,jejda,scout_bota}.json`, text `texty_autor8.json`.
- 16 a 17: před jeskyní zůstal jediný táborák (`bash_ohne.json`).
- Znamení v dlani = runa raidó (cesta) podle `pribeh_znameni`, na 5 a 14 stejná; kreslí ji `tools/runa_dlan.py` do čisté dlaně (`dlan_runa.json`). Žádná hvězda.
- 20: Domobrana má normálně dlouhé paže a ukazuje na hráče (`domobrana_ruce.json`).
- Druhá dávka připomínek (27–61): goblini Lapka a Hlídač; „tma“ jako síla v dlani = „temnota“; přidaná strana 4a s runou před Knězem (`ADDED` v `CutsceneDebug.kt`, `PRIDANE` v `tools/cutscena.py`); Imp pálí pro radost, ne za peníze; Damien: spálená zem místo lávy; Nightmare sídlí v katakombách pod Měsíční studnou; Kukudráp s dlouhým á, menší hlava a staré ruce.
- Král zombií bez vtipu s čelistmi a bez jmen Shinta a Zage (karta B02 zůstala); Draga posunutá nad text; Strážce má malý modrý orb na podstavci; Lich chrání zmrzlý stromek; Okultistka bez visaček; dopis od Dragy je zapečetěný, pečeť zlomí až král Erwin; Mrazivý démon 59 a 60 ve stejném záběru jako 58.
- Cesta k Prorokovi: žije v ruinách pod městem, vchod se zavalil, havíři se k nim prokopali z dolu.
- Dominor (64–80): Obsidián drží oba kabáty, havíři jsou v obou obrazech stejní dva muži a krumpáč je o něj opřený; Vůdce orků nový (šedý, holohlavý, bílý otisk dlaně, slepé oko) i na portrétu, důl bez zlatých cihel; Lycosa nemluví; Prorok má fialové roucho s kápí (73, 222); dvojník na 77 a 78 ukazuje dlaň s runou.
- Evelyn byla mocná čarodějka, její moc po smrti přešla na Sinistera a Baal si ho proto vybral (80, 167a).
- Draunn: pod městem byli zavření netvoři, ne démoni (83, 87b, 93a, 207b, 244).
- Draunn (84–93): Vlkodlak je lovec v podzemí bez jablek (nové obrazy i portrét), Zkažený → **Pečetník** bez vtipu s obědem a se správnými proporcemi, Hellscream → **Skalořev** (kamenná maska, jeho řev otevřel puklinu), Rahovarthův otisk má drápy (88, 207b, 244), Demor je netvor.
- Exatram (94–102): pavučiny v domě, Tarkan nejdřív nevěří a ověří si to na svých hodinách (nová strana 96a), Banshee má opravený obličej, Doomguard je zlý lovec přeživších bez vtipu a Azazel jeho střelec.
- Drakhar (108–125): zavřená brána, kostěné prsty učně, srozumitelná hodina u Spektrála, stejné dveře u Temného Strážce, nový Stín zla; přes den cvičili oba bratři, v noci Sinister sám.
- Všech 25 obrazů bez textu má text; `tools/cutscena.py` bez textu hlásí chybějící.
- Vlastní kontrola 126–260: židle zůstala i na 127, Hollow bez mizejícího štítu (176), stejná zeď s tvářemi (217), aréna Agarese stejná na 232 i 233, svíčky u Dagona (239); texty 122, 130, 165, 167 a 175a už neopakují nebo nepopírají, co je vidět.

## [2026-12-30] balance | Lehčí kampaň
- Soupeři kampaně zlehčeni (74 ze 76, beze změny Goblin Lapka a Shadowbeast): první půlka laděná proti balíčku Začátečník, druhá proti průměru šablon. Začátečník předtím po Thodosu skoro nevyhrával. Čísla a postup v [[systems/campaign]], nové měření `ENGINE_SIM_STARTER` a `campaignEase`.

## [2026-12-30] balance | Nový Začátečník, tematické balíčky soupeřů, dřívější růst obtížnosti
- `StarterDeck.kt`: −2 Průzkumník, −1 Rychlý útok, −1 Bojová taktika, +2 Strážní oheň, +2 Otrávený šíp. Uložený balíček shodný se starým složením se při načtení nahradí novým (`OLD_STARTER_DECK`), upravený zůstane.
- Chyba z předchozího zlehčení: společná výplň dávala soupeřům Hlavu hydry, gobliny a ogry. Nově má každý soupeř vlastní výplň (`tools/kampan_motivy.json`), hlídá to `CampaignDataTest`.
- Obtížnost roste od Draunnu (začátek druhé třetiny). Čísla v [[systems/campaign]].

## [2026-12-30] feature | Přechod do další lokace
- `CampaignTravel.kt`: `NextLocationButton` (výsledek po posledním soupeři i vyčištěná lokace) a `LocationTravelScreen` (propálení starého obrazu, číslo kapitoly, název, Vstoupit). Pořadí: mezihra staré lokace → přechod → úvod nové. Po Rahovarthovi se nenabízí, tam je epilog.

## [2026-12-30] design | Návrhy obrazovky prohry
- Tři náhledy v `design/prohra/` (A vítěz, B rozbitá brána, C po bitvě); A a C podle návrhu ChatGPT. Čeká na výběr autora, ve hře nic.

## [2026-12-30] feature | Nová obrazovka prohry
- Autor vybral návrh C: `CampaignDefeat.kt` – bojiště dané bitvy přes trosky vlastního hradu (`prohra_trosky.webp`, výřez `tools/prohra_trosky.py`), medailon a hláška soupeře, jeho hrad ve skutečném stupni poškození. Platí i pro remízu; `CampaignResultScreen` je teď jen výhra.

## [2026-12-30] release | Verze 0.12.3
- `versionCode` 53, CHANGELOG uzavřen pod 0.12.3. `PROTOCOL_VERSION` beze změny.

## [2026-12-30] design | Návrhy nového písma místo Cinzelu
- 12 variant ve skutečném menu (`design/pismo/claude.jpg`, `astra.jpg`), čeká na výběr autora. Vyřazeno kvůli chybějící češtině: Almendra, Almendra SC, Skranji.

## [2026-12-30] fix | Znamení vždy v levé dlani
- Kontrola všech 257 obrazů kampaně. Přemalováno: `uvod_thodos_4` (podle `mezihra_misa`), `uvod_les_2` (i ruka nejstaršího druida), `mezihra_druidi_dlan`, `mezihra_stiny`. Zrcadlově převráceno 8 obrazů, kde znamení bylo v pravé: `sc_v_kapi_1`, `sc_u_dwf_hooded_2/3`, `mezihra_tarkan_2/_dlan/_hodiny`, `mezihra_vrata`, `mezihra_hlas` (runa a ciferníky vráceny). Pravidlo v [[systems/story-canon]].

## [2026-12-30] design | Druhé kolo písem, s texturou
- Autor první kolo odmítl. 12 nových variant s materiálem uvnitř písmen: `design/pismo/claude2.jpg`, `astra2.jpg`, materiály `tools/art_batches/pismo_materialy.json`. Čeká na výběr.

## [2026-12-30] tooling | Simulace kampaně s Mistrem
- `ENGINE_SIM_MISTR=1`: za hráče hraje Mistr ze stejného balíku jako v telefonu (`tools/ai/mistr_radky.js`), soupeř zůstává na běžné AI. Autor chce takhle měřit vždy.

## [2026-12-30] design | Návrh mapy kampaně s body a mlhou
- Jen návrh v `design/mapa/` (Thodos na začátku, rozehraný a odkrytý, světová mapa); ve hře nic. Malby z ComfyUI: `tools/art_batches/mapa_navrh.json`.

## [2026-12-30] feature | Malované mapy kampaně
- Mapa světa a 13 map lokací místo dlaždic a řady karet soupeřů (`CampaignFogMap.kt`, `CampaignMapLayouts.kt`, `mapa_*.webp`, asi 1,8 MB). Mlha jen na mapě světa, v lokacích otazníky; přepínač v ladicím menu pro srovnání. Tři truhly se zlatem.
- Malby z ComfyUI (`tools/art_batches/mapy_a–c.json`, širokoúhlé, `"aspect": "21:9 (Ultrawide)"`, pak 4x-UltraSharp). Pozor: bez `aspect` se maluje čtverec a okraje se oříznou. Kritika od Astry: fajfka místo přeškrtnutí, body vedle míst, ne přes ně.
- Smazáno: karta soupeře a dlaždice lokace, 6 nepoužitých textů.

## [2026-12-30] story | Proč démoni chtějí peklo z celého světa
- Podle autora: viděli tolik zla, že už nepoznají čistou duši, a chtějí vyhladit všechno zlo. Změněno: mezihra `peklo` (3. obraz), Laciel před i po boji, Baal před bojem; doplněno Prorokovo varování hrdinovi.

## [2026-12-30] art | Závěr kampaně: proměna a Sinisterovo tělo
- `pribeh_promena` byl čtverec 496×496 roztažený přes celou šířku (jediný takový mezi celoobrazovkovými). Nový 1344×768 na pláži z předchozího obrazu, znamení jen v levé dlani.
- `pribeh_synove` rozšířen nahoru (text zakrýval tělo), text nahoře na dva kroky: `campaignEpilogue4` a `4b`.
- `CampaignStoryScreen`: strany se stejným obrazem za sebou = obraz stojí a mění se jen text. V přehledu cutscén mají písmeno (254, 254a), čísla se neposunula. `StoryPage.low` = výřez níž.

## [2026-12-30] decision | Mapy lokací odloženy, karty soupeřů zpět
- Autor: mapy lokací jsou proti příběhu velmi nepřesné, nejsou priorita. V lokacích jsou zase karty soupeřů, vlastní mapu má jen Jiná dimenze. Mapa světa s mlhou zůstává, ale i ona se bude opravovat.
- Malby, rozvržení a kód s truhlami: `design/mapa/lokace/`. Smazány truhly a ladicí přepínač mlhy.

## [2026-12-30] art | Široká mapa světa podle připomínek autora
- Tři díly z ComfyUI (`tools/art_batches/svet_siroky.json`), spoje a vrak přes Qwen (`revize/svet_svy.json`, `svet_vrak.json`, `svet_ostrov.json`), dohromady `mapa_svet_1–3.webp` (asi 575 kB). Stará mapa v `design/mapa/stare/`.
- `FogMap`: víc dílů malby, posun do stran, jména měst bez bodu, okno na opačné straně než bod, mlha jen přes viditelnou část.
- Zeměpis zapsán v `systems/campaign.md`, sekce Maps.

## [2026-12-30] ui | Mlha na mapě světa jen před hráčem
- `FogLayer`: svět vlevo od nejdál došlého místa je celý čistý od shora dolů, dřív jen kroužky kolem bodů a cesty. Po dobytí všeho včetně Jiné dimenze (nebo s odemčenou kampaní) mlha zmizí úplně.

## [2026-12-31] art | Skutečné cesty na mapě světa (úpravy od Astry)
- Cesta lesem a přes pustinu, pozvolný sestup k Dominoru místo srázu, skalní hradba k moři mezi Ydrai a Dominorem (můj doplněk, jinak by šlo obejít pustinu), vesnička Elmor, menší portál, cesta ke Komnatám zla, dva visuté mosty přes propast u Gehenny, souvislá cesta až k poslednímu portálu. Useknutá loď u Thodosu pryč.
- Zlatá čára zrušena: namalovaná cesta se jen rozsvítí, body trasy ji přesně sledují.

## [2026-12-31] build | Testovací verze i pro Android 7
- Build `perf` má minSdk 24 (`androidComponents.beforeVariants`), release zůstává na 26. `Haptics`: pod Androidem 8 starší vibrace podle vzoru bez síly, šimrání se vynechá.
- `SoundManager`: pod Androidem 8 starší žádost o zvuk (`requestAudioFocus` s posluchačem), jinak hra na Androidu 7 spadla hned při startu. Adaptivní ikony přesunuty do `mipmap-anydpi-v26`.

## [2026-12-31] art | Mapa světa: místa z příběhu
- Podle autora domalováno (Astra, úpravy výřezů): Thodos kostelík, studna, jeskyně, stany goblinů; Temný les spáleniště, Měsíční studna, katakomby, chaloupka Kukudráp, hřbitov; Mrazivá pustina stan, ledový oltář, hrobka, ruina a srub, trochu sněhu na cestě; Dominor důl s obsidiánem, orčí tábor, jeskyně Lycosy; Draunn puklina; Gehenna tábor odboje, vchod do sopky, dům Rahovartha (rohy, jabloň – náš nápad); vstup do pekla má čtyři stejně velké drápy.
- Exatram už nestojí na silnici: hřbitov má plot a bránu, portál je schovaný vzadu u moře. Síň smrti = vrata ve skále jako v mezihře `oko`, kostel zrušen.
- Kroužky Thodos, Draunn a Exatram posunuty, aby nezakrývaly svá místa.

## [2026-12-31] fix | Paměť na starém Androidu (pád na S8)
- Všechny obrázky přesunuty z `res/drawable` do `res/drawable-nodpi` (zůstala jen `app_icon` a vektory). Do Androidu 8.1 systém obrázky bez kvalifikátoru zvětšoval podle displeje (na S8 3×, tedy 9× víc paměti: jedno pozadí 40–57 MB) a špatně řezal rohy rámů. Od Androidu 9 se nemění nic. Nástroje v `tools/` mají cesty opravené; nové obrázky patří vždy do `drawable-nodpi`.
- `largeHeap` jen pod Androidem 8 (`@bool/velka_pamet`).

## [2026-12-31] balance | Základní karty a Začátečník
- Otrávený šíp (196) a Strážní oheň (160) jsou základní karty (`isBasic`).
- Začátečník: −2 Mobilizace, +2 Zoufalý žold. Neupravené starší balíčky (`OLD_STARTER_DECKS`) se vymění samy. Začátek kampaně je třeba s novým balíčkem přeměřit.

## [2026-12-31] story | Pekelná brána je stavba s krystalem
- `brana` má dvě strany: nový `mezihra_brana_stavba` (stavba s krystalem a čtyřmi drápy jako na mapě) a předělaný `mezihra_brana_lava` (studna plná lávy uvnitř, mříž ve stěně u hladiny). Skok do lávy zůstal, je z předlohy.
- `uvod_thodos_4`: znamení ukazuje hrdina na levé ruce (dřív vyrůstala levá dlaň z pravého ramene).

## [2026-12-31] balance | Méně kradení magie na začátku
- Goblin Lapka: Goblin 2 → 1, +1 Rabování (má jen 16 karet, dva goblini se točili stále dokola). Goblin Hlídač: Goblin 3 → 2, +1 Rabování, 2× Chaotický výměník → 2× Bojová taktika. Goblin Král beze změny (2 ze 30).

## [2026-12-31] ui | Živá mapa světa
- `MapFx.kt` + `assets/mapa_fx.json` (souřadnice v pixelech malby 5840×800): točící se mlýny (`mapa_lopatky.webp`, v malbě jsou mlýny bez lopatek), plyn nad Kerningem, tekoucí láva, odlesky na moři, ohně, fialová a rudá okna, maják, krystal, portál, mraky. Vzorce sdílí s bojišti (`BattlefieldFx.kt`, nové druhy `flow`, `gas`, `shine`, `beam`, `swirl`, `cloud`). Kreslí se jen viditelná část; při omezených animacích se mlýny netočí a zbytek zmizí.
- Mapa: Síň smrti má menší vrata vytesaná ve skále a schody k cestě, u sopky stojí výheň místo gotického portálu, spáleniště v Temném lese žhne. Kroužek Thodosu je nad ostrovem, Temný les níž v lese.
- Karta lokace „Za pekelnou bránou“ (`gehenna.webp`) = stavba s krystalem a čtyřmi drápy.

## [2026-12-31] ui | Mapa světa: hýbe se malba, ptáci, Dominor
- Světelné tečky na lávě, kulaté obláčky plynu a čárkové odlesky zrušeny. Nově `MapMotion.kt` + `tools/mapa_pohyb.py` → `assets/mapa_pohyb.bin`: malba se kreslí po trojúhelnících s posunutou texturou (tok ve dvou prolínaných kopiích, vítr s poryvy, vlajky, lodě). Od Androidu 10.
- Láva překreslená Astrou, schody k Síni smrti užší, Dominor s popraškem sněhu a balistou jako na obrázku lokace.
- Nové obrázky `mapa_racek`, `mapa_havran` (8 fází mávnutí), `mapa_dym`, `mapa_vlnka`; kouř z 32 komínů, racci u Draunnu, Windfallu, Ydrai a Thodosu, havrani u Komnat zla, hřbitova, Kerningu a v horách.

## [2026-12-31] ui | Mapa světa: přiblížení, plynulí ptáci, nové obrázky lokací
- `MapZoom.kt`: dva prsty přiblíží mapu až 2×, jeden prst ji pak posouvá všemi směry. Přiblížená mapa si načte viditelné díly ve dvojnásobném rozlišení (`mapa_svet_ostra_1..3`, jen silnější telefony); body se zvětšují jen o odmocninu.
- Ptáci mají 32 fází mávnutí místo 8 (`tools/ptaci_faze.py`, mezifáze z optického toku; původních 8 je v `design/mapa/ptaci/`). Praporky vlají poloviční rychlostí.
- Malba: menší balista na Dominoru, mezi mořem u Guardshiru a propastí skalní hřbet.
- Obrázky lokací v kroužcích (`lokace_*`, nově i `lokace_portal`) přemalované podle mapy; `gehenna.webp` zůstal.

## [2026-12-31] art | Mapa: Vševidoucí oko, trny v Gehenně, portál do Exatramu; bojiště v hlubinách pekla
- Malba světa: v Gehenně velké zahnuté čedičové trny a na konci spodní cesty Vševidoucí oko (nízký zubatý kamenný prstenec s žhnoucí koulí, stejné jako v `mezihra_oko`). Portál na hřbitově u Elmoru je vyšší a zarostlý popínavou rostlinou. Podle toho i obrázky `lokace_gehenna` a `lokace_exatram`.
- Oprava zdeformovaných domků: města se po dlaždicích 300×136 překreslují Astrou a do ostrých dílů mapy jdou ve skutečném dvojnásobném rozlišení.
- Bojiště „Za pekelnou bránou“: `castle_background_gehenna` = jeskyně s lávopády, `castle_background_trun` (Sinister) = zelená jeskyně s trůnem na schodech. Obě jsou v podzemí, dřív ukazovaly nebe a blesky. Původní obrazy v `design/bojiste_puvodni/`.

## [2026-12-31] story | Kontrola scén 131–260 obraz + text
- Čtyři nezávislé kontroly prošly archy obraz + text. Opraveno 24 stran textu. Hlavní: Sinister leží **před vchodem do pekla** (stavba s krystalem), ne před bránou, ta je ve studni nad lávou; Rahovarth volá **shora**, ne od brány; duchové Deathhanda a Blackhanda nevstávají dvakrát; Hnilák bourá díru ven, zelené světlo teče stokou dál; Shadowbeastův náhrdelník bere hráč a vrátí se s ním k Tarkanovi; deska po Rahovarthovi je v minulém čase, protože ji předchází jeho zánik na obraze.
- Chyba v angličtině: u sedmi soupeřů (Vůdce orků, Učeň, Spektrál, Efrít, Lucifer, Blackhand, Rahovarth) byly věty všech obrázků slepené na prvním a další byly prázdné. Opraveno.

## [2026-12-31] balance | Kampaň: boss je v každé lokaci nejtěžší
- Měřeno Mistrem na straně hráče. Měnily se jen hrady, hradby a jeden důl, balíčky ne. Slabší: Azazel (bez dolu útoku navíc, 44/17), Smrtonoš 38/12, Stín zla 29/11, Viper 34/11, Laciel 30/8, Lucifer 35/14, Jeskynní střelec 30/13, Sabatha 39/16, Nybras 37/14, Dagon 39/16, Sitri 52/26. Silnější bossové: Mrazivý démon 34/12, Vyvolávač 32/12, Stínový Lord 38/16, Flamewaker 42/17, Astaroth 35/12, Rahovarth 61/31.
- Nová tabulka obtížnosti v `systems/campaign.md`.
## [2026-12-31] ai | Mistr má novou síť `hry754`
- Proti `hry454` 52,9 / 50,9 / 50,9 % (stejný balíček / super náhodný / nová karta), viz `systems/ai-training.md`.

## [2026-12-31] art | Mapa: domky ve všech městech, opravy 33 obrazů příběhu
- Dokončeno všech 41 dlaždic (Ydrai, Thodos, Draunn, Elmor, Guardshire, Kerning, Windfall): vchody, okna, střechy, hradby a mola mají čistý tvar, nic se neposunulo. Pohyb malby (`mapa_pohyb.bin`) přepočítán.
- Astra opravila 32 obrazů scén podle kontroly 131–260 a přibyl `sc_kan_cistic_otisk` (otisk Rahovarthovy dlaně ve zdi, mezihra `tarkan`). Hlavní: stejná aréna u Zagana a u zrady, stejná hora v úvodu Gehenny i na oslavě, smrt Blackhanda u brány, Shadowbeast má meč, Tarkan malé hodiny, hrdina všude hladký plášť. Původní obrazy v `design/sceny_puvodni/`.

## [2026-12-31] ai | Mistr má síť `hry935`
- Trénink do 10:57 (kroky 761–958). Proti `hry754` 50,8 ± 0,2 / 49,9 ± 0,4 / 50,5 ± 0,2 % (stejný balíček / super náhodný / nová karta), v žádném režimu není prokazatelně horší. Kritik `kritik935`.

## [2026-12-31] story | Scény oslovují hráče
- Autor: v první scéně na Thodosu nebylo poznat, že na pláži leží hráč. Úvod teď říká „vlna tě smete z paluby“, „ležíš na pláži“, „stahují ti boty“.
- Prošlo se všech 260 obrazů. U 26 stránek (cs i en), kde je hrdina vidět zvenku nebo něco dělá a text to neříkal, je teď oslovení: Kněz a znamení, mísa Krále, Bash, deník, studna, strážný v Ydrai, poušť, Dingo, Draunn, stopy, otisk, Doomguard, dolní dveře, věšák, Infernal, Plaguemaster, Sinister, temný hlas, čistič kanálů, Agares.
- Věšák ve scéně Stínu zla stojí podle obrazu za hráčem, text to teď říká.
- Pravidlo: když je hrdina na obraze zvenku, musí být z textu poznat, že je to hráč („ty“, nebo řeč mířená přímo na něj).

## [2026-12-31] art | Nohy v síti a otočení znamení
- `uvod_thodos_sit`: Astra přemalovala bosé nohy (chodidla, kotníky, lýtka) ve výřezu, zbytek obrazu je původní.
- Znamení ᚱ bylo pootočené o 90° v `uvod_thodos_4` a `pribeh_promena` a pokroucené v `pribeh_postava_kapi`. Překresleno skriptem `tools/runa_dlan.py`.
- Pravidlo: vršek runy míří vždy k prstům, dřík je na straně palce. Zapsáno v `systems/art-pipeline.md`.

## [2026-12-31] art | Nohy Goblin Krále
- Goblin Král má **3 prsty** na noze (podle `sc_kral_1`). V `sc_kral_misa_zlato` měl 4 a obráceně, noha je teď celá za mísou. V `sc_kral_misa_konec` měl 4 na obou, teď 3 (Astra, jen výřezy).
- Rituální mísa je na všech obrazech plná tmavého dýmu, doplněno i v `sc_kral_misa_konec`, kde byla prázdná. Kouří, dokud se u studny nerozbije.

## [2026-12-31] art | Příchod k Dominoru podle mapy
- `mezihra_ymir`: místo pískového hradu uprostřed pouště stojí Dominor podle `lokace_dominor` a mapy (pevnost v úbočí špičaté hory, brána se schody, balista, důl s pavučinami). Z okraje rozmrzlé pouště k němu klesá kamenitá cesta. Ymir zůstal, hrdina má orb na dlani před tělem místo ruky natažené do strany.

## [2026-12-31] art | Obrazy příběhu podle mapy světa
- Porovnáno 31 venkovních obrazů s mapou. Předělané: `uvod_drakhar_1/2` (světlý hrad s kupolí a fialovými okny), `pribeh_boure` (Síň smrti ve skále u Windfallu místo černého hradu), `mezihra_odplouva` (malý Thodos s vesnicí), `mezihra_draunn_sadar` (bílý maják), `mezihra_prorok_cesta` (Kerning s hradbami a zeleným kouřem).
- Mapa světa: mezi hřbitovem a pláží u Ydrai stojí obelisk se zeleným světlem a zbytky bojiště (Draga). Pohyb malby přepočítán.
- `uvod_komnaty` 1: portál do Komnat zla stojí v hradu nad městem, kam ho král hrdinu vezme. Tím sedí cesta na mapě i portál v textu.

## [2026-12-31] release | Verze 0.12.4
- `versionCode` 54, CHANGELOG uzavřen pod 0.12.4. `PROTOCOL_VERSION` beze změny.

## [2026-12-31] art | Hlava Přízraka
- `sc_prizrak_1`, `sc_u_cit_phantom_2`: menší hlava ve velikosti ostatních kostlivců, na prvním obraze zavřená tlama.

## [2026-12-31] art | Seth bez nosu
- `sc_u_kom_seth_2`, `sc_u_kom_seth_3`: místo lidské tváře lebka podle karty `komnaty_seth`; na třetím obraze ztmavený meč.

## [2026-12-31] story | Gehenna and Kerning after the author's remarks #153–#209
- Removed `drg_lucifer` (belongs to Krainir's hell island): data, texts, scenes, `kampan_motivy.json`; 75 opponents. His Rahovarth × Sinister story moved to `drg_abaddon.after`; Abaddon no longer tells on Flamewaker.
- New art and texts: Flamewaker (inside the volcano), Soulreaper (`sc_soulreaper_2` replaces `sc_soulreaper_usazeni`), Corpsemaker (stitched abominations), Deathhand (ash hand, iron gauntlet), Blackhand (his brother's gauntlet). New art: Abaddon, Infernal's bridge, Sinister on the throne, sewer for the Rotter (`sc_kan_cistic*`, `sc_u_kan_rotter_*`), `mezihra_brana_stavba`. Portraits: `sopka_abaddon`, `gehenna_flamewaker`, `gehenna_corpsemaker`.
- `prosba` has two pages (`mezihra_prosba_orb`). `hlas`: the prince is carried out of hell to the entrance of the crystal building.
- Kerning: drug vials + Sinister's power made the sewer monsters (`kanaly`, `kan_sabatha`). Tarkan felt his brother die (`kanaly`, `tarkan`).
- World map: lava bridge under Infernal's gate, Baal's stall by the road; motion regenerated.
- Hands: `sc_plaguemaster_1`, `sc_kan_netvor_spi`, `sc_u_kan_monster_2`, `sc_u_geh_sinister_3`.

## [2026-12-31] story | Shadow Lord and the gate of hell (author picked #172 A)
- `cit_lord`: no longer a headmaster. Black skeleton with sword and shield in leather armour (source: `Stinovy_lord` in DrakharHC.yml), master of the shadows who came from hell through the apprentice's portal; his original three lines are used. New portrait `drakhar_stinovy_lord` (replaces `citadela_pan`), new `sc_u_cit_lord_1`–`3`. `cit_phantom.after` points to the portal, not to the headmaster's office.
- `brana`: the gate lets the hero in because of the dark power absorbed from the demons; the Ice Orb only protects from the lava.

## [2026-12-31] feature | Cloud backup through Play Games (0.12.5, versionCode 55)
- `CloudSave.kt`: automatic Play Games sign-in, one Saved Games snapshot `darkmage_postup` with five preference files (profile, campaign, quests, decks, roguelike). Not included: settings, device id, a match in progress.
- The game never picks between two different progresses by itself, the player does; the rejected one stays in `zaloha_nepouzita.bin`. Backups from a newer app version are neither used nor overwritten.
- Works only under `com.scratch.darkmage` (Google Play build). Test builds have no sign-in.
- Play Console: app in internal testing, Play Games project 339363613373, saved games on, three Android OAuth clients (classic, post-quantum and previous signing key). See [[systems/cloud-save]].

## [2026-12-31] test | Play Games sign-in works in the internal test
- First sign-in failed with `NOT_FOUND`; it worked after the account was added to the Play Games Services testers. The three tester lists are described in [[systems/cloud-save]].

## [2026-12-31] ui | Progress choice window redesigned (0.12.6, versionCode 56)
- `CloudChoiceOverlay` in `SettingsScreen.kt`: one forged panel per progress (portrait, level, stat tiles) with its own button; separate title and warning when the phone has no progress yet.
- Preview in the test build: `adb shell am start -n com.example.termiti.debug/com.example.termiti.MainActivity --ei cloudDemo 1` (one progress) or `2` (both).
- Restore after reinstall confirmed by the user on the Google Play build.

## [2026-12-31] feature | Online multiplayer requires Google sign-in (app side)
- `OnlineMpScreen` shows `SignInPanel` until `CloudSave.onlineAllowed`; a player already inside is not thrown out when sign-in drops. Test builds (`.debug`) cannot sign in and are let through.
- The **server does not verify the account yet**, it still trusts name and device id. See [[systems/roadmap-accounts-monetization]].

## [2026-12-31] feature | Server verifies the Google account (`server/game/GoogleAuth.js`)
- `JOIN` carries a one-time `authCode`; the server exchanges it at Google, reads the Play Games player id and uses `g:<player id>` as the player key (ratings, bans, reconnect). `WELCOME` returns a signed 12-hour pass (`auth`) for reconnects.
- Off until `data/google_secret.txt` exists on the server, so deploying it alone changes nothing. Setup in [[systems/online-accounts]].
- 4 new server tests (58 in total). Not yet tried against the real Google.

## [2026-12-31] test | Google account check confirmed on the live server
- Server rejects a missing and a made-up code. A Constructed match between the Play build (Google account) and `tools/ai/bot.js` (exempt device) finished without errors; the player's rating was saved under a `g:` id.
- The bot needs `BOT_ID` with an id listed in `test_devices.txt`; its default id is public in the repo and must not be exempted.

## [2026-12-31] feature | Free nicknames and fixed player codes (0.12.7)
- The nickname is display only: it can be changed in the profile at any time and need not be unique. The server no longer looks up anyone by nickname (reconnect, second connection, bans with an id).
- `server/game/Players.js`: unique code per account (`data/players.json`), nickname filter (built-in list + optional `data/bad_names.txt`). Code is sent in `WELCOME`, shown in the profile, leaderboard and `/admin`; bans can be given by code.
- Same account on two devices: the older connection gets `REPLACED` and closes with 1000, so the devices do not kick each other in a loop.
- Old improper names show as "Hráč" in the leaderboard. 5 new server tests (63 in total). See [[systems/online-accounts]].
- The filter also uses whole words from `server/game/bad_words.txt` (LDNOOBW cs + en, CC BY 4.0, about 390 entries after leaving out common words).
- Proposal only, not in the game: friends list and match invitation (`design/pratele/navrh.html`). Decided with the user: friends by code, chat later and only after an encrypted connection.

## [2026-12-31] feature | Friends list and unrated match invitations (0.12.8)
- Server: `game/Friends.js` (`data/friends.json`), last seen name/avatar/level in `data/players.json`, second WebSocket per player for presence and invitations, rooms for accepted invitations, `friendly` matches without rating. 5 new tests (68 in total). See [[systems/friends]].
- App: `Friends.kt` (`FriendsLink`, `ServerAuth`), `FriendsScreen.kt`, buttons in the duel hall and on the result panel, invitation dialog over any screen outside a match.
- Own decision: a friendly match pays the offline reward, so friends cannot farm the online one.
- Whole path checked on the tablet against a local copy of the server with a robot friend: request, decline, add by code, invitation, friendly match, reward, rematch. Test build can use another server: `--es server ws://127.0.0.1:8799/lobby` with `adb reverse`.

## [2026-12-31] infra | Encrypted connection prepared
- Address `darkmage-game.duckdns.org` (DuckDNS, points to the game server). `server/tls.sh <domain>` installs Caddy (automatic certificate) in front of port 8765, which stays open for older app versions.
- Server takes the player address from `X-Forwarded-For` only for connections from its own machine, otherwise the per-address limits would count everybody behind Caddy as one. Limit of connections raised to 1000 (two per player). 1 new test (69 in total).
- Next: open ports 80 and 443 at the hosting, run the script, then switch the four addresses in the app to `https`/`wss` and forbid cleartext.

## [2026-12-31] feature | Friends button in the main menu, Goblin Lapka picture
- Medallion `button_9` (handshake, made by Astra from the gear button) left of Settings, badge with the number of waiting requests; opens `Screen.FRIENDS` (sign-in panel when the player is not signed in).
- `sc_u_gob_looter_2`: hands with five fingers, two whole spoons instead of the merged ones (Astra + one spoon turned by hand).
- Test builds (`.debug`) have no Google sign-in button: Play Games works only for the package from Google Play.

## [2026-12-31] ui | Web pages of the server, Militia faces
- New shared look `server/game/Web.js` (`page`, `slab`, `ranking`); textures, avatars and font in `server/web/`, served at `/web/<file>`, copied by `setup.sh`. Used by the leaderboard, seasons, admin, replay list and crash reports; the replay viewer uses the same colours and icons. No emoji.
- `sc_domobrana_1`, `sc_domobrana_nedam`: the man now looks like his portrait (Astra edit); texts `gob_guard` before + scene 1 adjusted to the stern face.

## [2027-01-01] fix | Discarding by drag: one border for the whole height
- `dragZone` had a second, much closer border beside the hand fan; now only the side strip counts at every height (beside the fan the card returns to the hand).
- Side strip `DISCARD_SIDE` 1/6 -> 1/8 of the screen width (25 % narrower); the red glow follows it. Test `DragZoneTest.besideFanIsNotDiscard`.
- Drag hint texts („Do strany – zahodit“, „Zahodit lze jen 1 kartu za kolo“) moved from the bottom (over the hand counter) to the plate at the dragged card; near the top edge the plate is beside the card, and it never leaves the screen.

## [2027-01-01] text | Wording of damage-reducing curses
- „Kletba (2): poškození −3“ read as if the curse dealt 3 damage; now „sníží způsobené poškození o 3“ / "damage dealt is reduced by 3" (163, 197, B03, B13, B19) and the battle log line `logAuraCripple`. Rules unchanged.
- `auraPermanent`: „dokud ji nikdo nezruší“ -> „dokud ji někdo nezruší“.

## [2027-01-01] feature | Encrypted connection (0.12.9)
- `server/tls.sh` run on the live server by the user; certificate valid, renewed by Caddy. App addresses switched to `https://darkmage-game.duckdns.org` / `wss://…/lobby`; release manifest has `usesCleartextTraffic=false`. Updated [[systems/online]].

## [2027-01-01] fix | World map: light in the sea, full screen on tablets
- The torch light of the route was drawn under `MapMotion` (moving water, trees), which covered it in square cells. `MapLife` now draws motion, then the light (`between`), then smoke/birds; the first leg glows only from the Ydrai pier (`MapLayout.sea`).
- `FogMap` fills the whole screen (`LocalScreenSize` from `DesignFrame`), also outside the 19.5:9 frame; header, buttons and the location panel stay in the frame.

## [2027-01-01] feature | Backup server and failover
- New `server/zaloha.sh` (copies every 5 minutes, watchdog with ntfy messages, `prevezmi` / `predej` / `zpet`). Tested with two simulated servers; not yet installed on the real ones. New page [[systems/server-backup]].

## [2027-01-01] refactor | Server renamed from Termiti to Darkmage
- Folder `/opt/darkmage-server`, service `darkmage-lobby`, temporary folder `/tmp/darkmage`. `setup.sh` moves the old `/opt/termiti-server` (data, keys, logs) and removes the old service by itself; it refuses to run when both folders exist.
- Unchanged: GitHub repository name, local project folder, Kotlin namespace, admin cookie.
- `setup.sh` no longer prints the admin key, only the command that shows it.

## [2027-01-01] fix | ws 8.23.4, backups running
- `ws` raised to ^8.23.4 (four remote DoS advisories up to 8.23.3). `setup.sh` installs it because the old version no longer matches `package.json`.
- Both servers renamed; the backup server copies data and watches the main one, ntfy messages arrive. Real failover not rehearsed yet.

## [2027-01-01] feature | Google sign-in mandatory on first start
- Author's decision: sign in once per phone, then offline play is fine. See [[systems/cloud-save]].
- The gate and the profile setup use the current menu lettering (`logo_darkmage_text`); the old `logo_darkmage` left the app.

## [2027-01-01] ui | Online friends count in the menu
- Green badge (top left of the Friends medallion) = friends online or playing, red one (top right) = waiting requests. Preview `--ei friendsDemo 3`.
- Idea for later: Play Asset Delivery before dubbing (a player downloads 164 MB on update; base module limit to be verified).

## [2027-01-01] balance | Friendly matches without rewards
- Author's decision: no XP, gold, quests or statistics for a friendly match. Profile name 35 % smaller (22 → 14.3 sp).

## [2027-01-01] feature | Preset messages in online matches
- `GAME_ACTION EMOTE {id}` → `OPPONENT_EMOTE {id}`; six messages, only the number travels, texts are in the language files (`emote*`). Order is part of the protocol: add new ones at the end and raise `EMOTES`.
- Limits on the server (per player): 5 s apart, 3 per minute, extra ones are dropped. Mute is local and lasts for the match. `GAME_STATE.emotes` tells the app that the server supports it; otherwise the button is hidden. Needs a server deploy.
- UI: `EmotesUi.kt`, icon `fx_chat.webp` (ComfyUI krea + darkmage). Menu counts use the card cost stones (`GemNumber`, `fx_kamen_zeleny.webp` = recoloured attack stone).

## [2027-01-01] feature | Card 201 Krysař (Pied Piper)
- Legendary, 8 chaos, decision: new effect `ExplodeCards` (every 134 in the opponent's hand and deck explodes, -4 castle and -4 walls each, the cards disappear) or shuffle 5 rats into the opponent's deck. The option shows the current number of rats. Own animation and art for the card and both options.
- Ordinary AI, one Velká oprava (084) replaced in "Krysy a mor", against all templates: 43.4 % → 45.4 % (±0.8 each, about 13 700 games). Not measured with Mistr.
- New `tools/ai/nova_karta.js`: extends the nets in place by a new card with the weights of a similar one (201 = 133).

## [2027-01-01] story | Campaign texts rewritten for readability
- Tester's feedback: direct speech, chopped sentences, several facts in one paragraph. Czech texts live in `tools/texty/` and go into the game with `python -X utf8 tools/texty/vloz.py`. Rules and sources: [[systems/campaign]], section Text rules.
- ` || ` in an interlude or epilogue text = next page with the same picture. English split at the same places; its sentences were otherwise not rewritten.
- Language check by ChatGPT (Astra 6.3): about 30 remarks accepted. Kept "zemři, děcko" sign DIE KID as it is painted.

## [2027-01-01] feature | Chat between friends
- `server/game/Chat.js`, client `ChatScreen.kt`. See [[systems/friends]], section Messages between friends. Needs a server deploy; until then the app hides the button (`FRIENDS_OK.chat`).

## [2027-01-01] analysis | Fatigue in the campaign
- Simulated on two PCs for 5 hours, results and recommendation (leave it off) in [[systems/campaign]]. The rule was not changed.

## [2027-01-01] feature | Locked looks and ability levels
- Icons, card backs and banners are locked: three icons, one card back and three banners are free, the rest is a campaign reward or bought for gold and gems (`Looks.kt`, [[systems/looks]]). Default icon is now 19 (hooded man with the rune).
- Passive abilities unlock one by one from level 2 to 20.
- Batch `tools/art_batches/hrady_obyc.json`: candidates for five new ordinary castles; nothing installed yet.
- New icons 54 Sitri, 55 Baal, 57 Deathhand, 58 Flamewaker, 60 Efrít, 61 Stínový bojovník (reward for Shadowbeast) and card back `card_back_duch` (batch `vzhledy8.json`, `tools/nasad_vzhledy8.py`). The server whitelist has the new back, so the server needs an update. Every look has a name (`lookNames`).
- Fix: opening a dialog showed the Android system bars and the Profile/Shop/Settings/Online window behind it shrank. `GameDialog` now hides the bars in its own window and those screens no longer pad for the bars (same as the menu).
- Four more card backs: `brana` (reward for Summoner), `drak_vejce`, `lucerna`, `mura` (batch `ruby9.json`). The wolf card back is gone; the werewolf now uses and gives `card_back_mesic`. A profile with a removed card back falls back to the default one.
- Six ordinary castles (batches `hrady_obyc`, `hrady_obyc2`, `hradby_obyc`, `tools/nasad_hrady_obyc.py`): the first five sets keep their ids with new pictures, `castle_player_35` + `wall_player28` is new. Castles now have locks (3 free, 12 rewards, 12 bought). Server whitelist extended.
- Fix: card backs in the profile were stretched (now 512:832, `CARD_BACK_RATIO`).
- Looks: the lock dialog names the opponent and place only once the player has reached that location; portraits of story characters hide their name until then (Sinister in Gehenna was visible from the start).
- Friends: message bubbles at the bottom left, max 3, tap opens the conversation over any screen.
- Damage stages for the six ordinary castles and their walls (walls: stages 2 and 3 with a ruined corner tower), banners on the new walls. `castle_damage.py build` takes ids; `hrady_usazeni.py export` no longer drops the hand-made campaign scenes.
- Starter deck: 2× Rekrut (109, now a basic card every player owns) instead of 1× Ogr and 1× Magický pramen, 1× Kamenná zeď and 1× Pevnostní hrad instead of 2× Palisáda; an unedited older starter deck is replaced (`StarterDeck.kt`).
- Friend invitation: the deck can be changed in the invitation window, before sending and before accepting.
- Mode selection: new living vortex on the Super random tile (`VortexArt.kt`): two painted vortices (`mod_vir_a/b`) are warped over a mesh (the centre turns faster than the rim, matter is pulled inward) and cross-fade, so there is no seam; lightning and sparks are drawn live and a strike lights up the scene. Art: `tools/art_batches/mod_vir.json`, `tools/mod_vir.py`. Stands still with reduced motion.
- Mode selection: the Campaign tile burns (`ThroneArt.kt`): green fire (the menu fire simulation, tinted), a living flame on each of 17 candles and their light on the stone. Painted flames removed from `kampan_trun.webp` by `tools/kampan_trun.py`.
- Mode tiles and mode pages share living pictures: `ModeArts.kt` (Constructed = card forge `mod_kovarna*`, Roguelike = `ReaperArt` over `art_nahla_smrt`), `ThroneArt.kt`, `VortexArt.kt` (the Super random page has the vortex behind the card fan). The Rules button on the three mode pages and its texts removed; the online hall keeps its own.
- Castles: windows redone on 29 buildings (fewer, aligned in floors). Astra edits the whole picture (`tools/okna_hradu.py`), `tools/okna_vloz.py` pastes only the changed places into the original, so outline and stone stay. Old pictures in `design/hrady_stara_okna`. Damage stages regenerated from the new pictures.

## [2027-01-01] feature | Fatigue in all modes
- Author: turn it on everywhere, for testing. App: all battles; server: `createPlayerState`, SKIP_TURN no longer ends the game, state carries `fatigue`. New server test; online match checked on the tablet against a local server.
- Simulations (`sim.js`, `gen.js`) use Fatigue by default, `unava:false` turns it off. Rules in the online hall mention it. Both servers need an update after push.

## [2027-01-01] feature | Delete a deck in the deck picker
- Bin on each filled tile with a confirmation (`GameViewModel.deleteDeck`, also roguelike decks). Deleting the active deck activates the first other complete one. Test builds: `--ez zaklad true` adds the starter deck to the first free slot.

## [2027-01-01] feature | Player name in the Dominor memory, dialog titles centred
- Author's idea: the voice on the pier calls the player by the profile name. At his request also at the doors of Síň smrti (`oko`), in the epilogue (told to Tarkan, then called and no longer recognised) and after Shadowbeast. `{name}` (`withPlayerName`) works in interludes, openings, the epilogue and the opponents' before/after texts, not in their scenes and battle lines.
- `DialogTitle` moves the text by `titleShift`, so titles with Czech accents sit in the middle of the plaque.

## [2027-01-01] release | 0.12.12 (versionCode 62)
- Damage stages of the 29 castles with new windows regenerated, picks in `castle_damage_pick.json`.
- `uvod_les_2` (#27): left hand with the rune (Astra edit + `runa_dlan.py`), before it was a right hand with a flame. Author's wording in `studna` and `uvod_les`.
- Cutscene player in DEBUG: consecutive pages with the same picture are one scene, the slow zoom does not restart (`CampaignStoryScreen(at=)`).

## [2027-01-01] feature | Encrypted daily server backup to Google Drive
- `darkmage-zaloha disk` / `nahraj` / `obnov` in `server/zaloha.sh`; `setup.sh` now also updates the installed `darkmage-zaloha`. Tested with a stub instead of rclone, the real upload is to be tried on the backup server. See [[systems/server-backup]].

## [2027-01-01] feature | Nové animace legendárek Kámen mudrců a Poslední svého rodu, stránka /soukromi
- `BattleFxEffects14.kt`: `transmute()` (153, 3,25 s) a `lastHeir()` (200, 3,5 s; hrad a hradby naskočí v 2,2 s). Stará `transmute()` z `BattleFxEffects3.kt` odstraněna, 200 už nepoužívá `cornerstone(true)`.
- Skutečně zvolené suroviny: `BattleFxHost.watchConvert/checkConvert` pozná přeměnu ze stavu (jedna surovina klesne, jiná o tolik stoupne), drží počítadla přes `holdRes` a předá `FxRun.conv` = [z, na, kolik]; kusy volají `onConv` → `landRes`. Platí pro hráče, AI i online.
- Sprity `fx_kamen_miska`, `fx_kamen_krystal`, `fx_dedic_a/b`, `fx_predek` vytažené z obrázků karet (comfy_edit + comfy_remove_bg), zpracování `tools/fx_legendy.py`. Plášť se vlní sítí bodů (`G.mesh`).
- `tools/fx_nahled.sh`: `CROP=1` = detail strany hrajícího; jde spustit i na tabletu (`DEV=<sériové číslo>`), balíček `.fx` pak odinstalovat.
- `server/game/Privacy.js` + cesta `/soukromi` (`/privacy`). Kontakt zatím prázdný (`CONTACT`) → stránka vrací 404; čeká na e-mail od uživatele. Zveřejnění souhlasové obrazovky Google totiž vyžaduje adresu webu a zásad.
- Ověřeno na tabletu proti místnímu serveru: přeměna 6 magie → útok (počítadla ubývají a přibývají po kusech), Poslední svého rodu zvedl hrad 9 → 30 a hradby 0 → 15 v okamžiku dopadu. Testy aplikace 55 sad, server 74, bez chyb. Necommitnuto.

## [2027-01-01] fix | Návod na rclone bez `sudo -v`
- `systems/server-backup.md`: `sudo -v` chce na Oracle heslo, které uživatel `ubuntu` nemá; instalace jde bez něj.

## [2027-01-01] feature | Záloha na Google Drive běží, nové přihlášení příkazem `disk`
- Na záložním serveru nastaveno (rclone 1.76.1), první kopie nahraná. Aplikace v Googlu je v režimu Testing.
- `zaloha.sh`: opakované `disk` nabídne nové přihlášení bez zadávání Client ID a secret; zpráva o chybě nahrání říká, co spustit.
- Otevřené body (veřejný e-mail, zkouška obnovy, přepnutí, kopie klíče) sepsány v `systems/server-backup.md`.

## [2027-01-01] feature | Výzvy se statusovými vzhledy, zprávy v zápase, obchod a krystaly
- Nová stránka [[systems/challenges]]. `Challenges.kt`, `GoogleAchievements.kt`, `PlayerProfile.modeWins`, záložka VÝZVY. `castle_player_15` a `card_back_kosti` přesunuté z Nekromanta (ten má dál `banner_skull`).
- Vzhledy: dávka `tools/art_batches/vyzvy.json` (ComfyUI), krev katedrály a oči lebky úprava Astrou, nasazení `tools/nasad_vyzvy.py`. Náhodní soupeři statusové vzhledy nemají.
- Zprávy přátelům v zápase (`ChatPicker`, `FriendsLink.setPlaying`, `GameSettings.matchChat`), rychlé zprávy soupeři přesunuté na vlastní portrét. Viz [[systems/friends]].
- `ShopScreen.kt`: tabulka v rámu. `DailyQuest.kt`: víc krystalů, výpočet `tools/ekonomika.py`.
- DEBUG: `allLooksUnlocked`.

## [2027-01-01] release | 0.12.13 (versionCode 63)
- Balíček ve výzvě příteli se vybírá z nabídky šesti balíčků (`DeckPickerOverlay`), šipky odstraněny. Bubliny v zápase jsou pod portrétem, nejvýš dvě.
- Poškozené podoby hradů 36/37 a hradeb 29/30, prapory na hradbách, červené plameny (na úsporné kvalitě efektů se nekreslí).
- Ověřeno na tabletu proti místnímu serveru: VÝZVY, přepínač vzhledů, nový hrad na bojišti, rozhovor ze zápasu, rychlé zprávy z portrétu, výběr balíčku. Achievementy Google čekají na import v Play Console a na doplnění `GoogleAchievements.IDS`.

## [2027-01-01] feature | Šablona „Poslední z rodu“, Krysař v „Krysy a mor“
- `PresetDecks.kt`: nová šablona s 30 různými kartami kolem 200, losuje ji i soupeř (běžná AI i Mistr); roguelike ne. Krysy a mor: 004 → 201. `tools/ai/telefon.js` spuštěn.
- Výběr karet: 25 tisíc her na krok s náhodnými výplněmi, hraje rychlá síť (`hry935`), pak srovnání variant. Chaos balíčku škodil, doly pomohly nejvíc (70 → 77 %).
- Výsledek proti všem šablonám, s Únavou: rychlá síť 75,7 ± 1,8 % (další nejlepší šablony asi 68 %), Mistr na obou stranách 72,2 ± 5,4 % (349 her). Výměna 200 za Královskou obnovu u sesterské varianty ubrala 2,6 bodu (chyba asi 2,5), karta tedy sama balíček nenese.
- Krysy a mor: 31,2 → 29,2 % (±1,7 každé), rozdíl neprůkazný; pořád mezi nejslabšími.

## [2027-01-01] feature | Filtr sprostých slov v nastavení
- `Chat.js` ukládá a posílá vedle `text` (hvězdičky) i `raw` (původní znění, jen když se liší); nahlášení ukládá původní znění. Aplikace: `GameSettings.matureFilter`, přepínač v Nastavení, `ChatMessage.shown`. Popis v systems/friends.md. Potřebuje aktualizaci obou serverů.

## [2027-01-01] fix | Ban je vidět i v přátelích
- Server důvod posílal, `FriendsLink` ho zahazoval a obrazovka dál ukazovala připojování. Nově `FriendsLink.problem` + `retry()` při otevření přátel. Nahlášené rozhovory na webu správce bez hvězdiček (test v auth.test.js).

## [2027-01-01] feature | Staré účty bez čísla pryč ze žebříčku
- Server s účty ukazuje v žebříčku, počtu hráčů i archivu sezóny jen hráče s kódem (`RatingSystem.accountsOnly`). Záznam zůstává, aby se rating převedl při prvním přihlášení; natrvalo je maže tlačítko v /admin (`deleteold`), kopie v `data/ratings-stare-ucty-<čas>.json`.

## [2027-01-01] feature | Balíčky a čas v záznamech her (web správce)
- `game_start` v záznamu má u hráčů `deck` (počty karet, jen Constructed); `/replays` je zkopíruje jako kód `DM1-…` (`deckCode` v ReplayViewer.js = DeckCode.kt, hlídají to testy na obou stranách). Veřejné `/replay` a `/replay-data` balíčky vynechávají. Čas začátku podle Prahy, řazení podle něj. Zásady soukromí doplněny o balíčky.

## [2027-01-02] feature | Důvod nahlášení
- `CHAT_REPORT {code, reason}`; `reason` INSULT / THREAT / HARASS / SPAM / SCAM / OTHER, neznámý nebo chybějící (starší hra) = null → „neuveden“. Správa důvod ukáže a předvyplní ho do banu.

## [2027-01-02] feature | Online / Nerušit / Offline v přátelích
- `show` v FRIENDS_JOIN a FRIENDS_STATUS, uložené v players.json; `shownStatus` v server.js. Skrytému hráči stojí `lastSeen`. Starší hra vidí „nerušit“ jako online a výzva skončí „nemůže hrát“. V aplikaci `GameSettings.showAs`, tlačítka na obrazovce Přátelé.

## [2027-01-02] feature | Stránka hráče ve správě
- `/admin/player?code=` (`buildPlayerHtml`): profil, statistiky i z minulých sezón, balíčky a zápasy ze záznamů (14 dní), nahlášení na něj i od něj, bany, přátelé. Cizí rozhovory ukazuje jen nahlášené. `bans.json` drží skončené bany rok (`lifted`), `reports.json` vyřízená do 90 dní (`done`).

## [2027-01-02] feature | Vynucené přejmenování s varováním
- Stránka hráče ve správě: akce `rename` → `Players.forceRename` (náhodné jméno, `warns` v players.json). Hra dostane `RENAMED` nebo `FRIENDS_OK.warn` a ukazuje varování do `RENAME_OK`. Původní jméno server u účtu nahrazuje i ve starší hře (`nameFor`).

## [2027-01-02] balance+fx | Krysař za 6, efekt podle volby
- Karta 201: cena 8 → 6 (přání autora). Při zahrání se efekt nespouští; `BattleFxHost.checkWar` po výběru pustí `PIPER_BOOM_FX` (`ratBooms`, jedna rána za krysu, nejvýš 12) nebo `PIPER_RATS_FX` (pozná se podle růstu soupeřova balíčku).

## [2027-01-02] server | Limit webu a stránky z paměti
- `httpAllowed`: 300 bodů/min z jedné IP (soubor 1, stránka 5; `HTTP_PER_IP`), jinak 429. `/` a `/season` se pro veřejnost drží 30 s v paměti (`cachedPage`). Spojení hry (WebSocket) mají vlastní limity a tenhle na ně neplatí.
- Skutečný DDoS z mnoha adres to nezastaví; návrh: vlastní doména + Cloudflare + nová IP před veřejným vydáním.

## [2027-01-02] fix | Záře karet v okně rozhodnutí
- `DecisionOverlay`, `GameOverlay` (ztracené karty): vnitřní odsazení 14 dp v rolovací řadě, `horizontalScroll` ořezával záři po stranách.

## [2027-01-02] ui | Bubliny v chatu a klávesnice
- `ChatScreen`: zprávy na `bronzeStrip` (moje) a kameni s `forgedEdge` (přítel) místo zaoblených ploch s linkou. Panel drží výšku, nad klávesnici se zvedá jen obsah – kámen v `obsidianSurface` závisí na výšce a při změně se posouval.
- Nakonec bez rámečků: `Modifier.paintedStroke` (ForgedUi) = tah malby, který se od pisatele ztrácí do kamene; zprávy téže osoby do 5 minut drží u sebe a čas je jen pod poslední (`sameBreath`). Ukázka: `--ei friendsDemo 5`.

## [2027-01-02] server | Nová úvodní stránka a katalog karet
- Návrh Astra 6.3, zapojení a úpravy Claude. `server/game/WebPages.js`: `buildHome` (představení hry, tři karty, žebříčky) a `buildCards` (`/karty`, hledání a filtry, funguje i bez JS). Styl v `Web.js`.
- `card_data.json` má navíc `desc` (z cs.json) a `hidden` (karty bossů a zamíchané karty – na webu nejsou, prozradily by kampaň). Katalog má 255 karet.
- Obrázky 300×300 `server/web/art_*.webp` (2,7 MB) dělá `tools/web_art.py`; spouštět po nových artech za `regen_card_data.js`. Limit webu 300 → 600 bodů za minutu, katalog sám načte asi 260.

## [2027-01-02] balance | Krysař: měření variant ceny a počtu krys
- Balíček Krysy a mor, 40 452 her, rychlá síť. Běžně: 6/5 27,9 %, 5/5 26,6 %, 5/4 27,2 %, 4/4 28,1 %, Magie místo něj 27,2 % (±1,5). Ve startovní ruce: 6/5 25,5, 5/5 25,9, 5/4 25,7, 4/4 26,9, Magie 29,0. Cena ani počet krys sílu průkazně nemění, karta je slabší než obyčejná Magie.

## [2027-01-02] card | Krysař přepracován, nová karta Výbuch krys (202)
- Návrh Astry, schválil uživatel: Krysař za 5 zamíchá 5 krys soupeři a **Výbuch krys** (2 chaos, jen vložená karta, `ExplodeCards`) hráči. Volba při zahrání zrušena, obrázek `art_krysar_zamichat` smazán.
- Měření (31 291 her, rychlá síť, ±1,8): Krysy a mor 26,6 % → 36,2 %; výbuch za 0: 36,3, za 3: 34,6, dva výbuchy za 2: 36,5. Výbuch padne v 24 % her kolem 19. tahu, průměrně 8 krys.
- Sítě `hry935`/`kritik935` rozšířeny (202 podle 133) bez učení.

## [2027-01-02] text | Kletba snižující útok
- Karty 163, 197, B03, B13, B19 a záznam boje: „útoky způsobují o X menší poškození“ místo „sníží způsobené poškození o X“ (matoucí podle testera).

## [2027-01-02] server | Adresy webu anglicky
- `/cards`, kotvy `#leaderboard`, `#card-<id>`; po akci správce je v adrese jen kód (`?ok=unban`), český text drží server minutu (`flash` v `server.js`). Nová sezóna se potvrzuje `NEW SEASON`.

## [2027-01-02] balance | Krysař míchá 4 krysy místo 5
- Přání uživatele. Měření (27 929 her, ±1,4): Krysy a mor 5 krys 34,3 %, 4 krysy 32,3 %, 3 krysy 30,6 %; s Krysařem ve startovní ruce 38,1 / 32,1 / 27,6 %. Výbuch při 4 krysách odpálí průměrně 7.

## [2027-01-02] deck | Válečné prapory a Krysař
- Válečné prapory: Kostlivec → druhý Průlom (57,7 → 58,9 %, ±1,5). Krysy a mor přejmenovány na **Krysař** (EN Pied Piper), složení od uživatele.
- Síla Krysaře: rychlá síť 15,6–16,5 % (původní složení 33,5 %), Mistr 7 % z 27 her (původní 36 % z 25). Výměny: 2× Krvavý pakt → 2× Mor 23,2 %; k tomu 2× Chaotická přeměna → 2× Krysí doupě a 2× Architekt → 2× Pijavice 31,9 %. Zatím jen návrh.

## [2027-01-02] server | Správcovský klíč
- Přihlášení `POST /admin/login` (formulář, jen z místní brány = https), cookie `Secure`, `?key=` zrušeno, prázdný klíč se ignoruje a vygeneruje se nový, klíč se nevypisuje do logu. Návrat po přihlášení jen na tento web.

## [2027-01-02] release | 0.12.14 (64), Krysař vyladěn
- Šablona Krysař: 2× Krvavý pakt → 2× Mor, 2× Architekt → 2× Pijavice (schválil uživatel); 16 % → 35,2 ± 1,4 % (rychlá síť).

## [2027-01-02] server | Nová správa a přehrávač záznamů
- Návrh Astra 6.3, zapojení a úpravy já: záložky správy, fronta nahlášení, nový přehrávač (`AdminPage.js`, `ReplayViewer.js`, `tools/web_hrady.py`). Kopírování balíčku jen pro správce.
- Oprava: `_handleDecisionResponse` bere jen text (objekt z upravené hry zmrazil zápas). Hlavičky nosniff, X-Frame-Options, Referrer-Policy.

## [2027-01-02] ai | Mistr nehraje karty naprázdno a déle přemýšlí
- `marny()` v `dohra.js`, 256 dohrání místo 64, limit 4,5 s. Proti dřívějšímu nastavení vyhrál 54.1 ± 4.5 % (123 her), ± je jedna směrodatná chyba. V telefonu čas neměřen.
- Kontrola Astra 6.3: opraveno potvrzení rychlého banu (Enter), starší vyřízené případy, klávesnice v přehrávači a další drobnosti.

## [2027-01-02] ai | Mistr hledá jistou výhru
- `tools/ai/vyhra.js` + zapojení v `dohra.js` a `telefon.js`. Čísla v `systems/ai-training.md`. Na tabletu SM-T515 trvá tah při 256 dohráních medián 1,9 s, p90 3,6 s.

## [2027-01-02] ai | Soupeř mění karty na začátku a viditelně přemýšlí, Replikace nekopíruje sebe
- Výměna podle tabulky naučené z ~617 tisíc her, čísla v `systems/ai-training.md`; kód `AiMulligan.kt`, `AiGestures.kt`. Vyzkoušeno na tabletu SM-T515.
- Chaotická replikace (116): další Replikace se nekopíruje, efekt čeká na jinou kartu (server, aplikace, AI, texty cs/en, testy). Server potřebuje aktualizaci.
- Nový `AGENTS.md` (pravidla pro Astru), `tools/tablet.sh`, `tools/sestav.sh`.
