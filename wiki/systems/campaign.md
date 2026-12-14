# Campaign opponents

Data: `CampaignData.kt` (5 locations × 10 opponents). Names and descriptions shown in the game come from `campaignOpponents` in `cs.json` / `en.json`; `deckbuilder.html` holds a copy of the data. Player starts with castle 30, walls 15, plus the opponent's handicap.

## Who made what
- Goblins, swamp, dwarves and citadel 1–4 (up to Černokněžník): hand-made by the author. Do not change without asking.
- Citadel 5–10 and Dragon Empire 1–10: rebuilt 2026-12-13 in the same style.

## Design style
- One clear idea per opponent (walls, theft, curses, aggression), supported by the deck and at most one or two handicaps.
- Difficulty comes mainly from the deck, less from handicaps. No magic-mine handicap: it left the player without magic income.
- Leave out cards the AI only discards (Hydra, Žoldnéřská skupina, Mohutná věž, Cech, Nedobytná pevnost).
- With a castle over 50, raise `aiWinTarget` as well, otherwise the AI wins by building within a few rounds.
- Descriptions: up to about 60 characters (the card shows 2 lines). Rewards have their own chips.

## Difficulty (player win %, 3 best templates of 14, 300 games each, 2026-12-13)
The player is played by the AI without passive abilities, so use the numbers only to compare opponents.

| Citadel | % | Dragon Empire | % |
|---|---|---|---|
| Stínový Rytíř | 56 | Dračí Strážce | 39 |
| Temný Lučištník | 47 | Dračí Šaman | 37 |
| Temný Čaroděj | 8 | Dračí Jezdec | 36 |
| Černokněžník | 5 | Entropický Sabotér | 40 |
| Temný Válečník | 58 | Starý Wyrm | 33 |
| Temný Strážce | 52 | Dračí Generál | 21 |
| Sabotér | 48 | Jedovatý Drak | 19 |
| Ohnivý Drak | 40 | Dračí Tyran | 22 |
| Temný Generál | 37 | Dračí Archon | 17 |
| Temný Pán | 20 | Dračí Císař | 8 |

Hand-made opponents that stand out as very hard: Temný Čaroděj (castle 45, default AI target 60, wins by building in about 6 rounds), Černokněžník, Pán Mlhy (6 %), Kamenný Kolos (8 %).

## Running the simulation
Environment variables for `EngineSimulation.campaignCurve`: `ENGINE_SIM_CAMPAIGN` (location or opponent id prefix, comma separated, or `all`), `ENGINE_SIM_GAMES` (default 200), `ENGINE_SIM_CARDS=1` (card usage). Run `./gradlew testDebugUnitTest --tests "*EngineSimulation.campaignCurve"`; output: `app/build/engine-campaign.txt`.
