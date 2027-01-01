# Campaign

Rebuilt 2026-12-28 after the author's Minecraft server story ("Sinister"). 75 opponents in 13 locations (the last one is an optional challenge): Ostrov Thodos 6, Temný les 7, Mrazivá pustina 5, Dominor 5, Draunn 4, Exatram 4, Drakhar 8, Komnaty zla 5, Gehenna 7 (id `loc_dragon`), Za pekelnou bránou 7 (id `loc_gehenna`), and hidden Kerning 9 and Síň smrti 8. Story proposal and source texts: `design/pribeh/` (not in git).

## Where things live
- `CampaignData.kt`: locations, opponents, decks. The location ids (`loc_goblins` …) and opponent prefixes (`gob`, `swp`, `mra` = Mrazivá pustina, `dwf`, `dra` = Draunn, `cit`, `kom` = Komnaty zla, `drg` = Gehenna, `geh` = Za pekelnou bránou, `kan` = Kerning, `exa`, `sin` = Síň smrti) choose the boss entrance. The battlefield is chosen by `campaignBattlefield(id)` in `CampaignScenes.kt`: an own place first (17 special cases), then the prefix; every new battlefield also needs a line in `sceneLook` (`CastleSeat.kt`).
- `cs.json` / `en.json`: `campaignLocations`, `campaignOpponents` (name, short, title, desc, before, after, scene), `campaignInterludes` (title, scene = pages), `campaignPrologue1–2`, `campaignEpilogue1–5`.
- `CampaignScenes.kt`: which pictures belong to which scenelet and interlude, portraits of the new characters. `CampaignDataTest` checks that pictures, texts in both languages and cards fit together.
- `deckbuilder.html` holds a copy of the opponents: run `node tools/regen_deckbuilder_campaign.js` after every change.
- Pictures: `tools/kampan_obrazky.py` converts the chosen variants (`tools/art_batches/*_vyber.json`) into `drawable-nodpi`.

## Story
**Facts, timeline and fixed looks: [[systems/story-canon]]. Read it before touching any text or picture.** Every location now opens with its own cutscene (`LOCATION_INTROS`; since 2026-12-29 also `uvod_les`, `uvod_pustina`, `uvod_dominor`, `uvod_drakhar`, `uvod_komnaty`, `uvod_gehenna`; `draunn`, `elmor`, `brana`, `kanaly`, `oko` moved there from the interludes). The locked card of `FINAL_BOSS` shows "Temný hlas" (`campaignVoiceName`, portrait `temny_hlas`) until Sitri is defeated.

The player is washed ashore without memory, with a violet mark in the palm. **Thodos (rewritten 2026-12-29 with the author; the latest details are in the last Thodos paragraph of `story-canon.md`):** goblins rob the player on the beach, the Fisherman drives them off and drags the player to the village. The villagers do not send the player after Bash at once, they offer work: goblins stole their golden ritual bowl. Order: Drancovač (purse), Průzkumník (right boot), Goblin Král (left boot and bowl; all goblins flee, nobody dies), interlude `misa` (bowl returned, half of the gold, "one more favor"), Bash, interlude `denik` (diary, emerald in his hand), Domobrana (shocked the player is alive, wants the diary), Kněz (darkness of Bash in the bowl), interlude `studna` (foreign captain moors by chance, is paid with all gold and the emerald; the goblins throw the shards of the broken bowl into the sea). No boarding pass, the Fisherman is not an opponent. Battlefields: goblins and Bash `castle_background_thodos_tabor` (goblin camp by the sea) and `castle_background_thodos_jeskyne` (cave in the cliff), Domobrana and Kněz `castle_background_thodos` (harbour town). The opening has 6 pictures. The name Sinister is first heard from Bash; his diary (`denik`) says who the benefactor is and that the people of Thodos cursed Bash; the bowl is not mentioned there, its purpose is revealed only by the Priest. The player was **alone on the ship**, sent by the Tarkan of the burnt future; `portal` shows an unnamed man with a glowing clock on the pier, `elmor` resolves whose clock it is. The author's `quests.yml` is the authority for story facts. Everyone believes Sinister is the villain. A friendly companion, Rahovarth, joins at the campfire after Drakhar and helps. Sinister falls and turns out to be a prince controlled by Baal; the freed power flies after an unknown voice. Its shards fall all over the world and gather under the city of Kerning: in the buried mine (Jeskynní netvor, Okultistka, Služebník temného hlasu, who breaks the wall into the sewers) and in the sewers, where someone flushed a vial of it (Astaroth). Then come the two elite bosses of Kerning, Shadowsoul and Kasadya, who points to the Hall of Death (`Windfall.yml` on the server), an arena where a voice on a dark balcony sends one elite after another (Agares, Zagan, Barbas, Dagon, Sitri) and the servant Morous opens the gates. The hall is half church, half small arena; Rahovarth, Barbas and Dagon stand above and watch it as a show: Agares and Zagan come out of the two cages, then Barbas and Dagon step down from his side, then Sitri, and at last Rahovarth himself, whose power the player takes over. The voice stays unnamed there. **Exatram and Tarkan (between Kerning and Síň smrti):** Tarkan, Sinister's eldest brother and an outcast hiding in a cave near Windfall, opened a portal to Exatram; he was welcomed there, then our darkness brought a plague and the people became undead. His door asks for a sacrifice (the opposite of greedy Rahovarth). He recognises the mark in the palm: his magic clock sent the player back in time from the burned future (interlude `portal`), only he has not done it yet. The player is NOT from Exatram. Fights: Banshee, Doomguard, Azazel, Summoner. Then the All-Seeing Eye shows the doors near Windfall and Tarkan waits outside with the clock; in the epilogue he winds it up. **Rahovarth's betrayal is revealed only after Sitri – nothing before may hint at it.** In the end the player takes the power, the memory goes for good and the Dark Lord sits on the throne from the main menu. Czech texts never reveal the player's gender.

- **From the forest to hell** (rebuilt after the author's photos, 2026-12-28): Král zombií (DIE KID wall) → Mrazivá pustina, a desert frozen by the Ice Orb (Strážce, Drtikloub and Kosťolam as one fight, Lich, his brother Mrazivý démon; two brothers and unwanted power prepare Sinister and Tarkan) → Dominor (Obsidián under the mine, Vůdce orků, Lycosa, Ocelák, Postava v kápi as boss) → Draunn → Elmor and Exatram → Drakhar → Komnaty zla, where the young prince Sinister made himself companions and locked them up (Silvos, Yavimaya, Orochi, Seth; cages intact and locked; the scratched face on the painting is Tarkan, named on the frame) → Gehenna, the red mountain (there is no "Prokletá sopka" in the author's world) → Za pekelnou bránou.
- **Draunn** (from the author's screenshots, 2026-12-28): a small harbor with apple orchards; an earthquake opened a chasm and the old mages' seal is broken. One opponent per cave: Vlkodlak (lava cave, hides in the orchard), Pečetník and Skalořev (the mages' secret room), Demor (lair full of gold, boss). Smrtka and Predátor were left out (Smrtka looked like Pečetník and Smrtonoš). **Clue to the betrayal, resolved in `zrada`** (Rahovarth's palm melts the same, bigger print into the wall; he had been "feeding" the player): the seal was opened from outside by a bigger hand whose print glows like the player's mark; the last traveler left with a pocketful of apples (the hat hint was removed 2026-12-29 as too obvious); at the campfire Rahovarth offers an apple.
- **Sinister's life (author, 2026-12-29):** Baal's blood seal controls him since early childhood; he grew up, practised dark magic in the Chambers and made his creatures there as a grown prince; then four mages imprisoned him as an ADULT in an anti-magic circle under Dominor; Baal and Laciel broke it and killed three. The fourth is believed to have sacrificed himself; it was Tarkan and he survived (`bratr`). Never a child prison. **Look:** as the dark lord always a navy hooded robe with golden trim, darkness under the hood and green eyes, never a knight in armour; already ruler of hell at the battle of Ydrai (`mezihra_draga`, Baal and Laciel behind him, Draga's green obelisk). His face is seen only after the seal breaks (`mezihra_pecet`, made from his battle picture so the robe is identical): disfigured by hell, but with human eyes. The prison = an antimagic zone held by the four mages' own strength, no shackles, no bars; shown as the Prophet's trance vision (`prorok`: `mezihra_prorok`, `mezihra_cela`, `mezihra_zona`). Clues: three broken staffs at four worn spots in the hall, `erwin` (the eldest never came back from the mountain), the prisoner screams it is not him.
- **Tarkan's line** (reworked 2026-12-28; the eldest son of Erwin, on the server he made the Elmor portal, helped build the portal to the Chambers, was expelled from the magic tower and got a lava orb from Sinister). His theme: he opens doors he cannot close. Steps: `erwin` (three children, the eldest left; no name yet) → `elmor` (first meeting, recognises his clock's mark on the player's palm) → `bratr` (portal closed, says whose brother he is, shows the orb) → `cit_efreet.after` (the page "power cannot be destroyed" is his, stamped EXPELLED) → `kom_silvos.before` and `chlapci` (he built the Chambers for his brother) → `prosba` (gives the orb: show it to him, bring him home; Rahovarth says the seal is too strong for any of them to break and falsely promises to try to save Sinister) → `hlas` (Sinister: "Tarkan still has it?") → `tarkan` (after Hnilák, mid-Kerning since 2026-12-30: the sewer cleaner sends the player to him; three plates; he learns the brother is dead; both think the voice took Rahovarth too; he goes to ask in the harbours) → `windfall` (they meet again) → `oko` (no way back in time, only one clock) → `zrada` → epilogue (tries the single clock in vain; carries Sinister home with Erwin; warms the orb at the gate every winter).
- **Elmor clue:** Rahovarth lived in Elmor before hell (from the server); the empty house has dried apples in the window. No name is given there; at the campfire below Gehenna (`uvod_gehenna`, page 2) Rahovarth says himself that he lived in Elmor.
- **Road to hell (follows `quests.yml`, 2026-12-29):** Drakhar's portal closes → Catcher points to Sinister's chambers above Guardshire (`cit_lord.after`) → the king of Guardshire sends the player to Therrorkar's resistance → Rahovarth is met there, not at Drakhar.
- **"It is not me" thread:** the prisoner screams it (`prorok`) → Tarkan heard it and did not believe him (`bratr`, page 2) → the prince wrote it on the back of the painting (`chlapci`) → Baal's seal → `hlas` → Tarkan admits it (`tarkan`).
- **Nightmare** (`swp_nightmare`, after Damien) sits in the flooded hall under the Moon Well of Handoo and drinks the druids' power.
- **Only in scenes, never fought:** Prorok, král Erwin, Horník, Kovář, Ymir, Draga, Darox, Tarkan, Stíny pod Dominorem. Thane and Mokřadní Druid were removed (Thane is not in the story, the druid belongs to Handoo and says nothing about Sinister).
- **Location openings:** `LOCATION_INTROS` (key = location id) plays once on the first entry (`seen` key `uv_<id>`); the button "Příběh" inside a location replays its opening and the interludes already seen there, the one on the map replays everything. The old prologue before the map is gone. Pictures of the opening: `tools/art_batches/uvod_thodos.json`, `uvod_hospoda.json`, `mezihra_vzpominka.json`, edits in `tools/uvod_thodos.py`.
- **Hidden end:** the locations after `CampaignData.HIDDEN_AFTER` (Sinister) are not on the map until he is defeated (`CampaignData.visibleLocations`). Sinister therefore looks like the final boss.
- **Scenelets** (every opponent): 2–3 comic pictures before the fight (`CampaignScene.art`, minimum checked by `everyOpponentHasTwoIntroPictures`), some also pictures after the win (`CampaignScene.end`, texts come last in `scene`). Played once automatically, then by the "Scénka" button in the intro (for a defeated opponent it replays both parts). Storyboard and tool: `tools/art_batches/uvodni_scenky.txt`, `tools/uvodni_scenky.py`; files `sc_u_<id>_<n>.webp`.
- **Interludes** (19 after fights, incl. `sesit` after the Shadow in Drakhar, 12 openings; new: `windfall` after Kasadya: the harbor master says a decent gentleman rented the whole Hall of Death and had a crate of apples sent there (third apple clue after `draunn` and `uvod_gehenna`); `draunn` after Postava v kápi, `otisk` after Pečetník; `ymir`, `kovar`, `stiny`, `prorok`, `chlapci`; `elmor` after Demor, `bratr` after Summoner, `prosba` after Flamewaker before `brana`; `tarkan` after Hnilák; `windfall` after Kasadya, then `oko`; `darox` after Shadowsoul: the hooded messenger in an unlocked cell offers a share of his unnamed master's power, and must never say the name Rahovarth; Rahovarth travels as a handsome horned man and only in `zrada`, after Sitri, drops the mask: a crowned skeleton as on the Minecraft server, human again for one breath when he dies; two play in a row after Sinister; one has 4 pages): played after the first win over a given opponent, when leaving the result screen. The "Příběh" button on the map replays the prologue, all interludes seen so far and after Rahovarth the epilogue; system Back closes it.
- **Progress** started from zero with this campaign (`defeated_v2`, `prologue_seen_v2`, `seen_scenes`). The list of paid rewards was kept, so opponents with an unchanged id do not pay twice.

## Text rules (2027-01-01)
Czech sources: [uvozovky](https://prirucka.ujc.cas.cz/?id=162), [pomlčka](https://prirucka.ujc.cas.cz/?id=165), [tři tečky](https://prirucka.ujc.cas.cz/?id=166), [čárka v souvětí](https://prirucka.ujc.cas.cz/?id=150).
- Direct speech: `„Přijdu,“ řekl.` / `„Přijdeš?“ zeptal se.` / `„Přijdu,“ řekl, „ale pozdě.“` A gesture is not a way of speaking: "řekne a mávne rukou", not "mávne rukou".
- One thought per page, sentences joined into compound ones, a pronoun only when it is clear who is meant.
- Long text: ` || ` splits it into pages with the same picture. Panels before and after a fight are single, so they cannot be split.
- Edit `tools/texty/mezihry_cs.txt` (one line = one picture) and `souperi_cs.txt`, then `python -X utf8 tools/texty/vloz.py` and `node tools/regen_deckbuilder_campaign.js`. The epilogue is directly in the language files.

## Maps (2026-12-30)
`FogMap` (`CampaignFogMap.kt`) draws the world map (`CampaignMapScreen`, painting in three tiles `mapa_svet_1–3`, 7.3 : 1, about 3.3 phone screens wide, scrolled sideways) and one location, Jiná dimenze (`PortalMap`, `mapa_portal`). **All other locations show the row of opponent cards**: the author found their maps too inaccurate against the story and postponed them (not a priority). The 12 paintings, layouts and code with loot chests are kept outside the app in `design/mapa/lokace/` (local folder, not in git). Without a row in `CampaignData`, towns the hero only passes through have a plain label (`WORLD_TOWNS`: Ydrai, Elmor, Guardshire, Windfall).
- **Positions:** `CampaignMapLayouts.kt`, one string per map ("x y" in fractions, `o` = a point in order, others only bend the path). A new, removed or reordered location needs a change here (`mapsHaveAPointForEachStop`). Preview and collision check: `tools/mapa_nahled.py`. Put the point next to its landmark, not over it.
- **States:** defeated = faded + check, next = glowing, locked = grey ring with "?"; on the world map the unvisited part is under fog (textures: `tools/mapa_mlha.py`).
- **After a win** the path draws itself to the next point (1.3 s, a tap finishes it); the last shown step is kept only in memory. The view follows the path. The panel stands on the opposite side from the chosen point. The fog layer is only as large as the screen (a layer over the whole map would take tens of MB).
- **Zoom:** `MapZoom.kt`, pinch up to 2×; a repaint needs both `mapa_svet_1..3` (2433×1000) and `mapa_svet_ostra_1..3` (3893×1600).
- **Living map:** `MapMotion.kt` moves the painting itself (sea, lava, gas, clouds, flames, trees, wheat, flags, ships) using `assets/mapa_pohyb.bin`, generated by `tools/mapa_pohyb.py <painting.png>` – rerun it after every repaint. It needs Android 10+; older phones only get the drawn effects. `MapFx.kt` then draws the things listed in `assets/mapa_fx.json` (smoke, wave crests, lights, mills, gulls, ravens; pixels of the 5840×800 painting). After repainting a part of the map check the coordinates there; the mills are painted without sails, the game draws them.
- **Geography (author, 2026-12-30):** **every stretch between two locations must be a visible painted road (stones, gravel, sand) one could walk**, and the route points trace it exactly; the game only lights the road up like a torch (`BlendMode.Overlay`), no drawn line. The mountains between Ydrai and Dominor must stay impassable. Thodos = island with a pier and the wreck; Ydrai = harbour, Temný les right behind it; Dominor behind mountains, the only way is a snowy gorge from Mrazivá pustina; Draunn = small town with piers; Elmor = small village by the graveyard next to Draunn, the small Exatram portal is hidden at the far end of the fenced graveyard, never on the road (travellers must not walk into it); a burning crack behind Draunn; Drakhar = school that looks like a huge castle of magic; Guardshire = as large as Kerning, Komnaty zla on the cliff above it; Gehenna = red mountain, cut off by a chasm, reached by a wooden rope bridge, a second one leads to Kerning; "Za pekelnou bránou" = straight down underground, into the building with the crystal and four claws, only hellspawn (and the hero) get in; the four claws are equally big; Gehenna also has the rebels' camp (Therrorkar), a door into the volcano (Flamewaker) and Rahovarth's house; Windfall = harbour town with fields, Síň smrti next to it = big doors in a rock, not a church.

## Boss-only cards
`B01`–`B20` in `cards.js`: `isPlaceholder`, never in collections, offers or random decks; they can be stolen or copied during a battle. Bosses have 1–3 copies instead of ordinary cards. The simulation nets leave them out (`tools/ai/features.js`), so their input size did not change.

## Design style
- One clear idea per opponent (walls, theft, curses, aggression), supported by the deck and at most one or two handicaps.
- Difficulty comes mainly from the deck. A magic-mine handicap leaves the player without income: do not use it.
- Leave out cards the AI only discards. A boss short of chaos never plays his expensive cards (Rahovarth played Ash'tor in'ferno once in five games until his deck got Chaos manufaktura and fewer chaos cards).
- `aiWinTarget` must be above `aiCastle`, otherwise the AI wins in the first round (checked by `CampaignDataTest`).
- With a castle over 45, raise `aiWinTarget` well above it, otherwise the AI wins by building within six rounds (old Temný Čaroděj and Kamenný Kolos).
- Descriptions: up to about 60 characters. Short names for the battle plate: up to 13.

## Difficulty (rebalanced 2026-12-30, second pass)
The campaign is long and most players bring the starter deck „Začátečník“ (`StarterDeck.kt`). Author's decision: easy in the first third, difficulty rises from the **start of the second third** (Draunn), not from the half.

- **Thodos to Dominor** (23 opponents): tuned against the starter deck, 100 % down to about 70 %.
- **Draunn, Exatram**: still the starter deck, about 60 % down to 40 %, so there is no sudden wall.
- **Drakhar onward**: tuned against the average of all 21 templates, 75 % down to about 45 %; the starter deck is no longer enough there. The player has opened packs by then.

The first tuning used the ordinary AI for the player; since 2026-12-30 the player is Mistr (`ENGINE_SIM_MISTR=1`).

**Opponents' decks are thematic.** `tools/kampan_motivy.json` lists for each opponent `vypln` (weaker cards that fit the character, used when a stronger card is taken out) and `nech` (cards that must stay). Rules, guarded by `CampaignDataTest`: no cards that exist only during a match (Hlava hydry 155, bombs, Zamořená krysa), except the bosses' own `B..` cards; the people of Thodos play no goblins or ogres. Kněz has Svatyně, Hradní kaple and Strážní oheň; goblins keep Goblin and Ogr.

`EngineSimulation.eased(o, lv)`: tens of `lv` = how many extra mines are taken away, units 0–5 = castle and walls −9 % each and 2–3 strongest cards swapped each. Shadowbeast is an optional challenge and stays hard.

Player win %, player = **Mistr**, opponent = ordinary AI (measured 2026-12-31, 40–84 games each, error about ±5 to 8). Up to Exatram with the starter deck, from Drakhar on the average of 21 templates. In each location the last boss is the hardest or level with the hardest (within the error):

- **Ostrov Thodos:** Goblin Lapka 100, Goblin Hlídač 98, Goblin Král 90, Bash 78, Domobrana 98, Kněz 80
- **Temný les:** Imp 92, Nekromancer 90, Damien 88, Nightmare 85, Kukudráp 92, Hrdlořez 92, Král zombií 80
- **Mrazivá pustina:** Strážce Ledového orbu 90, Drtikloub a Kosťolam 86, Lich 82, Ledová okultistka 82, Mrazivý démon 58
- **Dominor:** Obsidián 85, Vůdce orků 95, Lycosa 85, Ocelák 95, Postava v kápi 68
- **Draunn:** Vlkodlak 72, Pečetník 86, Skalořev 62, Demor 60
- **Exatram:** Banshee 71, Doomguard 88, Azazel 80, Summoner 52
- **Drakhar:** Učeň Drakharu 88, Spektrál 82, Smrtonoš 74, Temný Strážce 92, Stín zla 61, Efrít 75, Přízrak 76, Stínový Lord 55
- **Komnaty zla:** Silvos 71, Yavimaya 71, Viper 64, Orochi 71, Seth 58
- **Gehenna:** Infernal 74, Soulreaper 68, Abaddon 65, Laciel 66, Baal 70, Flamewaker 51
- **Za pekelnou bránou:** Plaguemaster 64, Hollow 60, Corpsemaker 50, Eternal 69, Deathhand 71, Blackhand 55, Sinister 45
- **Kerning:** Jeskynní střelec 54, Jeskynní netvor 69, Okultistka 61, Služebník temného hlasu 63, Hnilák z kanalizace 55, Sabatha 60, Astaroth 54, Shadowsoul 61, Kasadya 46
- **Síň smrti:** Zatracený 68, Nybras 58, Agares 60, Zagan 60, Barbas 49, Dagon 50, Sitri 46, Rahovarth 45
- **Jiná dimenze:** Shadowbeast –/8 (older measurement)

## Running the simulation
Environment variables for `EngineSimulation.campaignCurve`: `ENGINE_SIM_CAMPAIGN` (location or opponent id prefix, comma separated, or `all`), `ENGINE_SIM_GAMES` (default 200), `ENGINE_SIM_CARDS=1` (card usage), `ENGINE_SIM_STARTER=1` (the player has the starter deck). `EngineSimulation.campaignEase` tries easier variants of the opponents (`ENGINE_SIM_LEVELS="0,2,4"`, output `app/build/engine-ease.txt`). Gradle does not notice changed variables, so run `cleanTestDebugUnitTest` first. Run `./gradlew testDebugUnitTest --tests "*EngineSimulation.campaignCurve"`; output: `app/build/engine-campaign.txt`.

## Fatigue in the campaign (enabled 2027-01-01 for testing)
The author turned it on everywhere to try it. The table was measured with the older starter deck. `EngineSimulation` (Kotlin) still plays without Fatigue; use `tools/ai/kampan.js`.

Second measurement 2027-01-01 (Mistr against the ordinary AI, 60–64 games per cell, error about ±12), player wins without → with Fatigue, in brackets the share of games where the player fell to Fatigue:
- current starter deck: Ocelák 94 → 17 % (80 %), Pečetník 96 → 46 % (54 %), Obsidián 97 → 76 % (24 %)
- templates: Baal 67 → 45 %, Sitri 52 → 32 %, Kasadya 44 → 27 %, Astaroth 48 → 32 %, Plaguemaster 57 → 41 %, Stínový Lord 51 → 42 %

These opponents are not retuned yet.

About 51 800 games in Node (`node tools/ai/arena.js kampan …`, rules of the server, no passive abilities), player = Mistr, all 75 opponents, about 100–140 games per cell (error about ±4.5).

| Player's deck, opponent's AI | without | with Fatigue |
|---|---|---|
| templates, ordinary AI | 71.7 % | 67.9 % |
| templates, Mistr | 73.3 % | 67.7 % |
| starter (to Exatram), ordinary AI | 81.0 % | 75.1 % |
| starter (to Exatram), Mistr | 71.7 % | 66.7 % |

- Fights do not get shorter (18.2 rounds in both cases with templates).
- It hits only long fights, and the player there: opponents have up to 44 cards against 30 and a higher castle. Starter deck: Ocelák 96 → 0 %, Pečetník 75 → 14 %, Obsidián 85 → 53 %. Templates: Kasadya 46 → 25 %, Soulreaper 68 → 43 %. Strážce Ledového orbu is the exception (28 cards, 93 → 96 %).
- By location (ordinary AI): up to Exatram almost no change with templates; Gehenna 63 → 50 %, Kerning 57 → 45 %, Za pekelnou bránou 54 → 48 %.
- **Recommendation: leave it off.** Turning it on would need new tuning of about a dozen opponents. Long fights are better shortened by castle, walls and target.
- Mistr as the opponent is stronger with the starter-deck locations, but weaker than the ordinary AI for many late bosses (player wins against Sitri 44 % → 78 %): the net did not learn their decks and second phases.

## Shadowbeast (optional challenge)
Location `loc_portal` is last in `CampaignData.locations` and appears on the map only after `FINAL_BOSS` (Rahovarth) is defeated; the epilogue still belongs to Rahovarth. Source: the server quest "Temná bytost z jiné dimenze" (Denerik, unknown wizard, portal). Castle 44/20, second phase 28/15 with +1 attack and +1 chaos mine. Not done yet: the three souls that make him immune.

`CampaignScene.end` = pictures after the win in addition to the scene before the battle (seen key `<id>_konec`). Order of texts in `scene`: before the battle, rise, end.

## Second phase (Kasadya, Shadowbeast)
`CampaignOpponent.phase2 = BossPhase(castle, wall, mines)` is copied to `PlayerState.nextPhase`. The setter of `PlayerState.castleHP` handles it: when the castle would reach 0, the boss rises once with `castle`, at least `wall` walls and extra mines, loses all curses and gets `risen = true`. It therefore works for cards, curses, traps and in the simulation, and nothing ends the battle in between. The rest of the killing hit is lost.

- Picture, text and new portrait: `BOSS_RISES` in `CampaignScenes.kt`; the text is the line of the opponent's `scene` right after the pictures before the battle.
- `GameViewModel.bossRise` (COMING locks input, SHOWN shows the picture and then `BossIntro` with the new portrait). The enemy turn waits in `afterEffects` and `runAuraTicksSeq` until the player closes it.
- Saved battles keep `phase` and `risen`; the picture is not repeated after loading.
- Kasadya: castle 44, then 28 with 12 walls and +1 attack mine. Low second castles make her easier, because battles decided by comparing castles go to the player. Compare variants at once with `ENGINE_SIM_PHASES="48/0/0;44/28/12"`.

## Lines during the battle
**Defeat screen** (`CampaignDefeat.kt`, author's pick "C", 2026-12-30): a full scene, no panel. The battlefield of that fight seen over the ruins of the player's castle (`prohra_trosky.webp`, cut out by `tools/prohra_trosky.py`), the opponent's castle in the damage stage it ended with (`damageSpec`), a round portrait with the HIT line, reason (`resultTexts`) and round from `BattleEnd`. A draw uses the same screen with a silver title and no quote. Buttons work at once, nothing waits for the animation. `CampaignResultScreen` is now the victory only.

`BossTalk.kt`: every opponent speaks in a bubble under the portrait; it never blocks input. Moments (`BossCue`, same order as `lines` in cs/en.json): START, HIT (he hurts you), HURT (he takes a big hit), DEATH (you win), CARD (he plays his card), RISE (only bosses with a second phase). Each line once per battle; HIT and HURT also keep a 9 s gap. A big hit = castle −6 or castle and walls −11 together. The result screen waits `BOSS_LAST_WORDS_MS` longer after a win.

- `BOSS_CARDS`: the boss-only card (`B..`) where he has one, otherwise a card that fits him; the test checks it is in his deck. **When a deck changes, check this card too.**
- Edit the texts only in `tools/art_batches/repliky_boje.txt` and run `python tools/repliky.py` (writes both languages and the card map). Quotes from the Sinister server come first. Czech never reveals the player's gender; nothing before Sitri may hint at Rahovarth.

## Boss entrance
`BossIntro.kt` runs before the mulligan for `CampaignOpponent.hasIntro` (location bosses, all of Gehenna and Síň smrti). About 3.4 s, tap skips, reduced motion shows a still picture. The theme (weapons, sparks, lightning, fire, crystals) follows the id prefix.

**Story text placement (2026-12-29):** one-line opponent scenes have the text on top (`scenePage`, exceptions `SCENE_TEXT_LOW`); interludes have it at the bottom beside the buttons, or on top beside the title for pictures in `TEXT_TOP` (`CampaignScenes.kt`). Only the strip behind the text is darkened. Opponent descriptions (`desc`) say who the opponent is, not how strong.

## Hrady soupeřů podle příběhu (2026-12-30)

Číslo = `castle_player_N` s hradbou podle `CastleSets.kt`; nastavuje se blokem `when (it.id)` za seznamem soupeřů lokace v `CampaignData.kt`.

| Lokace | Hrad |
|---|---|
| Thodos | goblini 4 (goblinní tábor), Bash 28, Domobrana 33, Kněz 31 |
| Temný les | baziny; Nekromancer a Král zombií 15 (kosti) |
| Mrazivá pustina | 20 (led) |
| Dominor | hory; Obsidián 14, Ocelák 16, Postava v kápi = hrad hráče |
| Draunn | vlk 33, vězení starých mágů 3 |
| Exatram | 29 (Doomguard a Azazel s praporem Gehenny) |
| Drakhar | citadela |
| Komnaty zla | 34 (temná věž) |
| Gehenna | drak, od brány gehenna |
| Kerning | důl 16, stoka 24, Shadowsoul 15, Kasadya gehenna |
| Síň smrti | 22 (rudý kostel), Sitri 18, Rahovarth gehenna |
| Shadowbeast | 18 (krystal) |

Bojiště = krajina v měřítku hradů: horizont ve 40–50 % výšky, volná zem vpředu, stavby malé a daleko. Náhled s hrady: `python -X utf8 tools/bojiste_kampan.py <výstup.jpg> <id>…`.
