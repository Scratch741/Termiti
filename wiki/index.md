# Termiti Wiki — Index

> Page catalog. Update on every ingest or when a new page is created.

## General

| Page | Description | Updated |
|------|-------------|---------|
| [[overview]] | CZ: game overview, loop, platforms, localization | 2026-05-29 |
| [[architecture]] | Tech stack, key files, versioning, Compose gotchas | 2026-05-29 |
| [[navrhy-2026-12-23]] | CZ: 18 návrhů na opravy a vylepšení s naměřenými čísly (velikost APK, balanc, online), čeká na výběr | 2026-12-23 |
| [[proposals]] | Agreed ideas not implemented yet + open decisions (dual-colour cards) | 2026-09-28 |

## Cards

| Page | Description | Updated |
|------|-------------|---------|
| [[cards/types]] | Card types (Útok/Stavba/Magie/Chaos), deriveCardType | 2026-05-21 |
| [[cards/effects]] | CardEffect sealed class — all effects | 2026-05-21 |
| [[cards/decisions]] | Decision cards + AI behavior | 2026-05-29 |

## Mechanics

| Page | Description | Updated |
|------|-------------|---------|
| [[mechanics/game-flow]] | Turn flow, playCard(), finishTurn(), animation timing | 2026-12-27 |
| [[mechanics/resources]] | MAGIC/ATTACK/STONES/CHAOS, steal, drain | 2026-05-21 |
| [[mechanics/mines]] | Mine system, blocking, destruction, card list | 2026-05-21 |
| [[mechanics/combo]] | Combo system, CloneNextPlayed, AI penalty | 2026-05-21 |
| [[mechanics/win-conditions]] | Win conditions, 60-round limit | 2026-05-21 |
| [[mechanics/discard]] | Discard mechanic — alternative effects fired on discard | 2026-07-20 |
| [[mechanics/auras]] | Trvající efekty (aury): Neprůrazná magie, Cech stavitelů, Polní tábor, Krvavý měsíc, Mor; tiky na začátku tahu, max 3, odznaky a kupole | 2026-12-02 |
| [[cards/catalog]] | Výtah všech karet (cena, rarita, popis, body) + poměry efekt/surovina – generuje `tools/card_catalog.js` | 2026-12-02 |

## Systems

| Page | Description | Updated |
|------|-------------|---------|
| [[systems/ai]] | AiEngine scoring, penalties, lethal lookahead, Decision AI | 2026-05-29 |
| [[systems/looks]] | Locked icons, card backs and banners, prices and campaign rewards, ability levels | 2027-01-01 |
| [[systems/ai-training]] | Učená AI pro simulace (`tools/ai`): síť, plánování, mulligan, výsledky a meze | 2026-12-27 |
| [[systems/story-canon]] | Kánon příběhu: časová osa, co hráč kdy ví, pevný vzhled postav, co není v předloze | 2026-12-29 |
| [[systems/online]] | Online multiplayer, GameSession.js, protocol handshake, timebank, server hosting & capacity (load test) | 2026-10-21 |
| [[systems/localization]] | JSON language packs (cs/en), AppStrings, fallback chain | 2026-05-29 |
| [[systems/daily-quests]] | Daily quests: groups, what counts, swap, adding a type | 2027-01-01 |
| [[systems/challenges]] | Long-term challenges with status looks, Google Play Games achievements and their import | 2027-01-01 |
| [[systems/roguelike]] | Roguelike run: difficulties + unlocks, rewards, archetype opponents (RogueEnemyGen), run simulation | 2026-11-05 |
| [[systems/campaign]] | Campaign of 66 opponents: story, scenelets, interludes, hidden end, boss-only cards, difficulty curve, simulation | 2026-12-28 |
| [[systems/art-pipeline]] | Card art: ComfyUI + Claude extension (MCP) tools, darkmage/card style, readability fix (comfy_art_light), file locations | 2026-11-18 |
| [[systems/card-sounds]] | Card play sounds: all 197 cards have `soundResId`; 176 built from sound libraries (Sonniss GDC 2024/2026, RPG Sound Pack CC0), K-weighted loudness −12.5 LUFS, layer map + render script, Sonniss licence vs. public repo, card → source table | 2026-11-22 |
| [[systems/golden-cards]] | Golden animated cards: code effects + layered art (prototype T48 Upír), user decisions, procedure; on hold | 2026-11-18 |
| [[systems/lora-training]] | LoRA training in AI Toolkit on the ComfyUI server: style LoRAs `darkmage_krea2_v1` (Krea 2) and `darkmage_zimage_v1` (Z-Image), dataset, configs, tests, Krea licence, cuDNN fix | 2026-11-20 |
| [[systems/card-animation]] | Card animation: Wan 2.2 I2V 14B in ComfyUI, `tools/animate_card.py`, ping-pong loops; on hold, not in the game | 2026-11-20 |
| [[systems/desk-display]] | ESP32 CYD desk display: `/status` + leaderboards, LVGL UI, build, fonts with Czech diacritics | 2026-10-31 |
| [[systems/cloud-save]] | Play Games sign-in and progress backup: what is saved, when the player chooses, what is missing | 2026-12-31 |
| [[systems/online-accounts]] | Google account check for online play: flow, server files, rollout order, test devices | 2026-12-31 |
| [[systems/server-backup]] | Backup server: data copies every 5 minutes, outage messages, takeover and return | 2027-01-01 |
| [[systems/friends]] | Friends list, blocking and unrated invitations: connection, messages, rooms, limits | 2026-12-31 |
| [[systems/roadmap-accounts-monetization]] | Future plan: Google Play identity → server-side progress → paid packs/gold; open decisions, known server gaps | 2026-10-06 |

## Missing pages (TODO)

- `cards/list.md` — full list of all 176 cards with IDs and effects
- `systems/deck-builder.md` — deck builder, starter deck
- `mechanics/passive-abilities.md` — passive abilities (extra_castle, extra_hand_card)
- `systems/rating.md` — online rating system
- `cards/history.md` — card change log (rarity changes, new cards)
