# Campaign

Rebuilt 2026-12-28 after the author's Minecraft server story ("Sinister"). 81 opponents in 13 locations (the last one is an optional challenge): Ostrov Thodos 7, Temný les 8, Mrazivá pustina 5, Dominor 5, Draunn 4, Drakhar 8, Komnaty zla 5, Gehenna 7 (id `loc_dragon`), Za pekelnou bránou 7 (id `loc_gehenna`), and hidden Kerning 12, Exatram 4 and Síň smrti 8. Story proposal and source texts: `design/pribeh/` (not in git).

## Where things live
- `CampaignData.kt`: locations, opponents, decks. The location ids (`loc_goblins` …) and opponent prefixes (`gob`, `swp`, `mra` = Mrazivá pustina, `dwf`, `dra` = Draunn, `cit`, `kom` = Komnaty zla, `drg` = Gehenna, `geh` = Za pekelnou bránou, `kan` = Kerning, `exa`, `sin` = Síň smrti) choose the boss entrance. The battlefield is chosen by `campaignBattlefield(id)` in `CampaignScenes.kt`: an own place first (17 special cases), then the prefix; every new battlefield also needs a line in `sceneLook` (`CastleSeat.kt`).
- `cs.json` / `en.json`: `campaignLocations`, `campaignOpponents` (name, short, title, desc, before, after, scene), `campaignInterludes` (title, scene = pages), `campaignPrologue1–2`, `campaignEpilogue1–5`.
- `CampaignScenes.kt`: which pictures belong to which scenelet and interlude, portraits of the new characters. `CampaignDataTest` checks that pictures, texts in both languages and cards fit together.
- `deckbuilder.html` holds a copy of the opponents: run `node tools/regen_deckbuilder_campaign.js` after every change.
- Pictures: `tools/kampan_obrazky.py` converts the chosen variants (`tools/art_batches/*_vyber.json`) into `drawable-nodpi`.

## Story
The player is washed ashore without memory, with a violet mark in the palm. **Early twist on Thodos:** the friendly villagers send the player after Bash (third opponent); the whole island secretly worships Sinister and has his paintings in the tavern, the church and the houses. In interlude `hospoda` they are covered with sheets ("we are whitewashing"). Bash wanted to tell the mainland, so the villagers cursed him and drove him into the cave. After his death the interlude `denik` shows the diary and the uncovered paintings. The player turns against the island (Domobrana, Rybář, Kněz), the goblins give the ship's wheel back and the player sails away. Everyone believes Sinister is the villain. A friendly companion, Rahovarth, joins at the campfire after Drakhar and helps. Sinister falls and turns out to be a prince controlled by Baal; the freed power flies after an unknown voice. Its shards fall all over the world and gather under the city of Kerning: in the buried mine (Jeskynní netvor, Okultistka, Služebník temného hlasu, who breaks the wall into the sewers) and in the sewers, where someone flushed a vial of it (Astaroth). Then come the two elite bosses of Kerning, Shadowsoul and Kasadya, who points to the Hall of Death (`Windfall.yml` on the server), an arena where a voice on a dark balcony sends one elite after another (Agares, Zagan, Barbas, Dagon, Sitri) and the servant Morous opens the gates. The hall is half church, half small arena; Rahovarth, Barbas and Dagon stand above and watch it as a show: Agares and Zagan come out of the two cages, then Barbas and Dagon step down from his side, then Sitri, and at last Rahovarth himself, whose power the player takes over. The voice stays unnamed there. **Exatram and Tarkan (between Kerning and Síň smrti):** Tarkan, Sinister's eldest brother and an outcast hiding in a cave near Windfall, opened a portal to Exatram; he was welcomed there, then our darkness brought a plague and the people became undead. His door asks for a sacrifice (the opposite of greedy Rahovarth). He recognises the mark in the palm: his magic clock sent the player back in time from the burned future (interlude `portal`), only he has not done it yet. The player is NOT from Exatram. Fights: Banshee, Doomguard, Azazel, Summoner. Then the All-Seeing Eye shows the doors near Windfall and Tarkan waits outside with the clock; in the epilogue he winds it up. **Rahovarth's betrayal is revealed only after Sitri – nothing before may hint at it.** In the end the player takes the power, the memory goes for good and the Dark Lord sits on the throne from the main menu. Czech texts never reveal the player's gender.

- **From the forest to hell** (rebuilt after the author's photos, 2026-12-28): Král zombií (DIE KID wall) → Mrazivá pustina, a desert frozen by the Ice Orb (Strážce, Drtikloub and Kosťolam as one fight, Lich, his brother Mrazivý démon; two brothers and unwanted power prepare Sinister and Tarkan) → Dominor (Obsidián under the mine, Vůdce orků, Lycosa, Ocelák, Postava v kápi as boss) → Draunn → Drakhar → Komnaty zla, where little Sinister made himself friends and locked them up (Silvos, Yavimaya, Orochi, Seth; cages intact and locked; the scratched face on the painting is Tarkan, never said) → Gehenna, the red mountain (there is no "Prokletá sopka" in the author's world) → Za pekelnou bránou.
- **Draunn** (from the author's screenshots, 2026-12-28): a small harbor with apple orchards; an earthquake opened a chasm and the old mages' seal is broken. One opponent per cave: Vlkodlak (lava cave, hides in the orchard), Zkažený and Hellscream (the mages' secret room), Demor (lair full of gold, boss). Smrtka and Predátor were left out (Smrtka looked like Zkažený and Smrtonoš). **Hidden clue to the betrayal, never explained in the text:** the seal was opened from outside by a hand with the player's mark, only bigger; the last traveler took apples and kept his hat on; at the campfire Rahovarth offers an apple of the kind that grows in Draunn.
- **Nightmare** (`swp_nightmare`, after Damien) sits in the flooded hall under the Moon Well of Handoo and drinks the druids' power.
- **Only in scenes, never fought:** Prorok, král Erwin, Horník, Kovář, Ymir, Draga, Darox, Tarkan, Stíny pod Dominorem. Thane and Mokřadní Druid were removed (Thane is not in the story, the druid belongs to Handoo and says nothing about Sinister).
- **Hidden end:** the locations after `CampaignData.HIDDEN_AFTER` (Sinister) are not on the map until he is defeated (`CampaignData.visibleLocations`). Sinister therefore looks like the final boss.
- **Scenelets** (most opponents): 1–3 comic pictures before the fight, or after the win (`CampaignScene.after`). Played once automatically, then by the "Scénka" button in the intro.
- **Interludes** (24; new: `windfall` after Kasadya, before `tarkan`: the harbor master says a decent gentleman rented the whole Hall of Death and had a crate of apples sent there (third apple clue after `draunn` and `ohen`); `draunn` after Postava v kápi, `otisk` after Zkažený; `hrob`, a nameless grave as a quiet homage, `ymir`, `kovar`, `stiny`, `prorok`, `chlapci`; `tarkan` after Kasadya and `oko` after Summoner; `darox` after Shadowsoul: the hooded messenger in an unlocked cell offers a share of his unnamed master's power, and must never say the name Rahovarth; Rahovarth travels as a handsome horned man and only in `zrada`, after Sitri, drops the mask: a crowned skeleton as on the Minecraft server, human again for one breath when he dies; two play in a row after Sinister; one has 4 pages): played after the first win over a given opponent, when leaving the result screen. The "Příběh" button on the map replays the prologue, all interludes seen so far and after Rahovarth the epilogue; system Back closes it.
- **Progress** started from zero with this campaign (`defeated_v2`, `prologue_seen_v2`, `seen_scenes`). The list of paid rewards was kept, so opponents with an unchanged id do not pay twice.

## Boss-only cards
`B01`–`B20` in `cards.js`: `isPlaceholder`, never in collections, offers or random decks; they can be stolen or copied during a battle. Bosses have 1–3 copies instead of ordinary cards. The simulation nets leave them out (`tools/ai/features.js`), so their input size did not change.

## Design style
- One clear idea per opponent (walls, theft, curses, aggression), supported by the deck and at most one or two handicaps.
- Difficulty comes mainly from the deck. A magic-mine handicap leaves the player without income: do not use it.
- Leave out cards the AI only discards. A boss short of chaos never plays his expensive cards (Rahovarth played Ash'tor in'ferno once in five games until his deck got Chaos manufaktura and fewer chaos cards).
- `aiWinTarget` must be above `aiCastle`, otherwise the AI wins in the first round (checked by `CampaignDataTest`).
- With a castle over 45, raise `aiWinTarget` well above it, otherwise the AI wins by building within six rounds (old Temný Čaroděj and Kamenný Kolos).
- Descriptions: up to about 60 characters. Short names for the battle plate: up to 13.

## Difficulty (player win %, 3 best templates of 21, 60 games each, 2026-12-28)
The player is played by the ordinary in-game AI without passive abilities, so use the numbers only to compare opponents.

- **Ostrov Thodos:** Goblin Průzkumník 100, Goblin Drancovač 96, Bash 81, Domobrana 97, Goblin Král 98, Rybář 91, Kněz 85
- **Temný les:** Imp 77, Nekromancer 75, Damien 86, Nightmare 93, Kukudrap 95, Hrdlořez 79, Prokletá bludička 80, Král zombií 71
- **Mrazivá pustina:** Strážce Ledového orbu 95, Drtikloub a Kosťolam 61, Lich 77, Ledová okultistka 66, Mrazivý démon 63
- **Dominor:** Obsidián 97, Vůdce orků 96, Lycosa 44, Ocelák 73, Postava v kápi 49
- **Draunn:** Vlkodlak 90, Zkažený 100, Hellscream 82, Demor 57 (100 games; Zkažený is too easy, left for the later deck tuning)
- **Drakhar:** Učeň Drakharu 48, Spektrál 83, Smrtonoš 59, Temný Strážce 59, Stín zla 55, Efrít 53, Přízrak 46, Stínový Lord 37
- **Komnaty zla:** Silvos 54, Yavimaya 61, Viper 67, Orochi 63, Seth 46
- **Gehenna:** Infernal 44, Soulreaper 39, Lucifer 36, Abaddon 34, Laciel 24, Baal 21, Flamewaker 32
- **Za pekelnou bránou:** Plaguemaster 37, Hollow 25, Corpsemaker 27, Eternal 33, Deathhand 34, Blackhand 21, Sinister 26
- **Kerning:** Jeskynní střelec 65, Jeskynní netvor 35, Okultistka 44, Služebník temného hlasu 35, Krvelačná piraňa 53, Topivec 50, Leviatan 39, Hnilák z kanalizace 35, Sabatha 40, Astaroth 28, Shadowsoul 27, Kasadya 33 (with the second phase; 28 without it in the same run, 150 games)
- **Exatram:** Banshee 64, Doomguard 39, Azazel 42, Summoner 38
- **Síň smrti:** Zatracený 32, Nybras 30, Agares 39, Zagan 32, Barbas 36, Dagon 27, Sitri 23, Rahovarth 23
- **Jiná dimenze:** Shadowbeast 35 (100 games; 18 % of games end by comparing castles, where defensive decks win)

## Running the simulation
Environment variables for `EngineSimulation.campaignCurve`: `ENGINE_SIM_CAMPAIGN` (location or opponent id prefix, comma separated, or `all`), `ENGINE_SIM_GAMES` (default 200), `ENGINE_SIM_CARDS=1` (card usage). Run `./gradlew testDebugUnitTest --tests "*EngineSimulation.campaignCurve"`; output: `app/build/engine-campaign.txt`.

## Shadowbeast (optional challenge)
Location `loc_portal` is last in `CampaignData.locations` and appears on the map only after `FINAL_BOSS` (Rahovarth) is defeated; the epilogue still belongs to Rahovarth. Source: the server quest "Temná bytost z jiné dimenze" (Denerik, unknown wizard, portal). Castle 44/20, second phase 28/15 with +1 attack and +1 chaos mine. Not done yet: the three souls that make him immune.

`CampaignScene.end` = pictures after the win in addition to the scene before the battle (seen key `<id>_konec`). Order of texts in `scene`: before the battle, rise, end.

## Second phase (Kasadya, Shadowbeast)
`CampaignOpponent.phase2 = BossPhase(castle, wall, mines)` is copied to `PlayerState.nextPhase`. The setter of `PlayerState.castleHP` handles it: when the castle would reach 0, the boss rises once with `castle`, at least `wall` walls and extra mines, loses all curses and gets `risen = true`. It therefore works for cards, curses, traps and in the simulation, and nothing ends the battle in between. The rest of the killing hit is lost.

- Picture, text and new portrait: `BOSS_RISES` in `CampaignScenes.kt`; the text is the line of the opponent's `scene` right after the pictures before the battle.
- `GameViewModel.bossRise` (COMING locks input, SHOWN shows the picture and then `BossIntro` with the new portrait). The enemy turn waits in `afterEffects` and `runAuraTicksSeq` until the player closes it.
- Saved battles keep `phase` and `risen`; the picture is not repeated after loading.
- Kasadya: castle 44, then 28 with 12 walls and +1 attack mine. Low second castles make her easier, because battles decided by comparing castles go to the player. Compare variants at once with `ENGINE_SIM_PHASES="48/0/0;44/28/12"`.

## Boss entrance
`BossIntro.kt` runs before the mulligan for `CampaignOpponent.hasIntro` (location bosses, all of Gehenna and Síň smrti). About 3.4 s, tap skips, reduced motion shows a still picture. The theme (weapons, sparks, lightning, fire, crystals) follows the id prefix.
