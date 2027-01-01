---
title: Challenges and Google achievements
updated: 2027-01-01
---
# Challenges and Google achievements

Long-term goals with status looks: dark, bone and blood card backs, banners and castles that cannot be bought.

## Content

### Table (`CHALLENGES` in `Challenges.kt`)
| Goal | Reward |
|---|---|
| Google account linked | banner Temný mág |
| 100 / 500 / 1000 / 2000 / 5000 wins (any mode) | banner `kosti` / back `card_back_kosti` / castle 15 Kostěný / back `srdce` / castle 36 Krvavá katedrála |
| 100 / 1000 Constructed wins | banner `retezy` / back `pecet` |
| 100 / 1000 Super Random wins | banner `ruka` / back `koruna` |
| 50 / 250 / 1000 online wins | banner `kosa` / back `kosa` / castle 37 Pevnost z lebky |
| Roguelike on Nightmare | back `kostky` |

- Nothing about a finished challenge is stored: it follows from the profile (`winsOffline + winsOnline`, `modeWins`, `rogueCleared`) and from `CloudSave.registered`. `modeWins` has been counted since 0.12.13; total and online wins include older games.
- Friendly matches and the campaign do not count (same as the profile statistics). Constructed and Super Random count offline and online wins together.
- `STATUS_LOOKS` are never given to random opponents.
- Four more challenges have no look (first win, first online win, Goblin King, Roguelike on Apprentice). They exist only as Google achievements.
- UI: profile tab VÝZVY (`ChallengeTab`), tap = enlarged reward. `LookLockDialog` shows the condition and progress. A bubble announces a finished challenge (`announceChallenges`).

### Google Play Games achievements
- `GoogleAchievements.kt` sends progress after each win and with each cloud sync (`setSteps` / `unlock`). `IDS` is empty until the achievements exist in Play Console; without an id nothing is sent.
- `python -X utf8 tools/google_achievementy.py` builds import packages in `design/google_achievementy/` (not in git): 18 achievements, names cs + en, icons 512×512. Import: Play Console → Play Games Services → Achievements → Import achievements. Use the package whose language is the default language of the game project.
- Then Get resources gives the ids for `IDS`. Once published, an achievement cannot be deleted.
- [Google's rules](https://developer.android.com/games/pgs/achievements): points in multiples of 5, at most 200 each and 2000 in total.

### Adding a challenge
Line in `CHALLENGES`, look id in its list (see [[systems/looks]]), name in `lookNames`, server whitelist in `server.js`, line in `google_achievementy.py` (the tool checks that both tables match).

## Related pages
- [[systems/looks]]
- [[systems/daily-quests]]
- [[systems/cloud-save]]
