# Daily quests

> Three quests a day on their own profile tab: one per group, one swap a day after a confirmation.

## Content

### Rules
- One quest from each `QuestGroup`: **WIN** (any mode, online, campaign, roguelike), **CARDS** (any, attack, building, magic, chaos, mine, combo), **DEED** (castle damage, building castle + wall, finished matches). The type is drawn first, then its difficulty (`rollQuest`), so types with more templates are not more likely.
- **Swap:** one unfinished quest a day, always for a different type of the same group (`QuestManager.reroll`). `SwapDialog` warns first (lost progress, once a day).
- **New day:** server time (`/time`), offline fallback 21 h. Checked at app start and when the profile opens (`QuestManager.refresh`). Finished but unclaimed quests are paid out automatically.
- **Gems:** wins always pay 1–3, other types only in the harder version (1–2), about 3 a day for all three quests (before 2027-01-01 only 0.4). Check with `tools/ekonomika.py`: after the campaign all gem looks take about 28–39 days.
- Rewards and targets: `QUEST_POOL` in `DailyQuest.kt`. A harder template of a type always pays more (`QuestTest`).

### What counts
| Hook | Called from | Quests |
|---|---|---|
| `onGameEnd(win, online)` | `PlayerProfileManager.recordGameResult` (every mode; losses count for finished matches) | wins, online wins, finished matches |
| `onCampaignWin`, `onRogueWin` | `MainActivity` | campaign, roguelike battles |
| `onCardPlayed(type, combo)` | offline `GameViewModel.playCard`; online `OnlineLobbyViewModel` on `GAME_STATE` with my new `lastPlayedCard` | card quests |
| `onCardResult(damage, built)` | same places: castle / wall difference caused by the card | castle damage, building |

Not counted: effects that land later (aura ticks, effects after a Rozhodnutí choice) and, online, combo given by another card (the client only sees the card's own combo).

### Adding a type
1. `QuestType` (group, painting from `res/drawable-nodpi`), templates in `QUEST_POOL`, `label()`.
2. Text in `cs.json`, `en.json`, `LanguagePack.kt`, `AppStrings.kt`; number forms separated by `|` (`pluralText`: Czech 1 / 2–4 / 5+, English 1 / other).
3. Hook in `QuestManager`. Enum names are stored on the device: do not rename them.

UI: `QuestCards.kt` (`QuestTab`), the second tab (opens first when a reward is waiting) of `ProfileScreen.kt`.

## Related pages
- [[systems/localization]]
- [[systems/roguelike]]
- [[systems/campaign]]

## History
- 2027-01-01: More gems; quests already drawn get the new reward (`withCurrentReward`).
- 2026-12-26: Page created with the redesign (three cards, 9 new types, swap confirmation, online counting).
