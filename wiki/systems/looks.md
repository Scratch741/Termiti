---
title: Looks and locks
updated: 2027-01-01
---
# Looks and locks (Profile → Look)

Icons, castles, card backs and banners are locked; the table is `LOOK_LOCKS` in `Looks.kt`. An id that is not in the table is free.

- **Free:** icons 19 (default), 1, 7; castles `castle_player` (default), 10, 12; card back `card_back_frame`; banners blue (default), red, green.
- **Campaign reward** (`boss`): first win over that opponent. Not stored anywhere, it follows from `CampaignManager.isDefeated`, so it also works for wins from before the update and resetting the campaign takes it away. Cannot be bought.
- **Bought** (`gold`, `gems`): `PlayerProfile.ownedLooks`, part of the cloud save. 300–600 gold, a mix, or 6–15 gems. The whole campaign gives 124 gems and the daily quests about 3 a day (`tools/ekonomika.py` computes it from the sources).
- **Challenge** (`challenge`): long-term goals, see [[systems/challenges]].

| Look | Free | Campaign | Challenge | Bought |
|---|---|---|---|---|
| Icons (61) | 3 | 26 | 0 | 32 |
| Castles (29) | 3 | 11 | 3 | 12 |
| Card backs (39) | 1 | 16 | 6 | 16 |
| Banners (48) | 3 | 17 | 5 | 23 |

DEBUG tab: the switch „Všechny vzhledy odemčeny“ (`allLooksUnlocked`) opens everything; turning it off puts locked looks back to default.

**UI:** a locked tile is darker with a lock (like a card the player does not own). Tap = `LookLockDialog`: name, bronze divider, then the price (never how much the player has) and a Buy button, or the opponent and place to win. Opponent and place are named only when the player has already reached that location; otherwise the dialog says it comes later in the story, and a portrait named after such an opponent (Sinister, Baal…) hides its name too. A bought look is put on at once. Long press still shows the big picture. A reward shows a bubble after the win.

`PlayerProfileManager.dropLockedLooks()` after start puts locked looks from older profiles back to default. The server does not check ownership. Opponents (AI, campaign) use all looks except the challenge ones.

Adding a look: id to `AVATARS` / `CASTLE_SETS` / `CARD_BACK_SKINS` / `BANNER_SKINS`, a line in `LOOK_LOCKS`, a name (icons: `lookNames` in both languages); `LooksTest` checks ids and opponents.

## Passive ability levels
One ability per level, sorted by level: 2 Pevný hrad, 3 Silné hradby, 4 Magický talent, 5 Bojový výcvik, 6 Kamenný základ, 7 Chaotická mysl, 8 Velká ruka, 10 Nedobytná pevnost, 11 Rychlý tah, 13 Náhodná posila, 14 Útočná posila, 16 Stavební posila, 18 Magická posila, 20 Chaotická posila. Levels 9, 12, 15, 17 and 19 are kept for new abilities. An ability bought earlier stays usable.

## Related pages
- [[systems/challenges]]
- [[systems/campaign]]
- [[systems/art-pipeline]]
