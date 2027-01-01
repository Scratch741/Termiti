# Art pipeline (card illustrations)

> How card art is made: local AI in ComfyUI driven through the Claude extension „Ollama + ComfyUI (LAN)", the unified painterly style, readability fix for small display, and where the files go.

## Content

### Tools (use these – no other image tools)
- **ComfyUI** on the LAN machine `http://192.168.125.140:8188` (Linux, RTX 3080 Ti 12 GB). If VRAM is short, free it with `comfy_free` (ComfyUI usually holds it).
- **Claude extension „Ollama + ComfyUI (LAN)" ≥ 2.6.0** (MCP tools `mcp__Ollama___ComfyUI__LAN___*`). Package in the repo: `tools/mcp/ollama-comfy-lan-2.6.0.mcpb` – install by dragging into Claude → Settings → Extensions, then start a new session (the tool list is read at session start).
  - `comfy_variants` (workflow `krea`) – 4 variants to choose from; `comfy_generate` for a single image.
  - `comfy_edit` – Qwen Image Edit 2.1: fix details (bow, weapon, impact point), relight.
  - `comfy_inpaint` – repaint a part of an image.
  - `comfy_art_light` – „reflektor C": makes the characters readable at card size (see below).
  - `comfy_finalize` (exact size, upscale, name), `comfy_remove_bg` (BiRefNet mask / transparent PNG), `comfy_styles` (saved prompt styles).
- ComfyUI workflow **`Reflektor_C`** (saved in ComfyUI's workflow list; API copy in `tools/comfy/art_reflektor_api.json`) – the same reflector for manual tuning in the ComfyUI UI.

### Style
Styles are saved with `comfy_styles`; they live per PC in `Documents/ComfyWorkflows/styles.json` – set them with the same text on another PC (texts as of 2026-11-18):
- `darkmage` – the painting look, for **every** card:
  > dark fantasy oil painting with visible painterly brushwork, muted dark teal and charcoal palette with warm torchlight accents, moody atmosphere
- `card` – composition for cards **with a character**: centered composition, single clear subject, full figure clearly visible, clean readable silhouette, uncluttered background, no text/border/frame (negative: text, letters, watermark, border, frame, cropped).
- `herolight` – light on the character so it reads at card size (cards with a character):
  > warm rim light on the main character, the character clearly brighter than the dark background, readable silhouette
- Cards whose subject is a **building / object / place** (Opevnění, walls, mines…): only `darkmage`; write the composition into the prompt („the wall is the single clear subject, centered composition, no text…", people only tiny in the background) – `card` / `herolight` push a big figure into the middle, which the user does not want there.
- Do **not** use `darkfantasy` for cards (chunky 3D look, the old style being replaced).
- Describe distinct characters concretely (age, hair, scars, clothing) – generic descriptions give clones.

### Same character in every picture
Use `python -X utf8 tools/obraz_ref.py <job.json>`: reference 1 is the scene to edit, reference 2 the character's portrait; the prompt says which person to redraw exactly as in picture 2. Never describe a known character from memory, that is how Sinister once became a knight. Selection and install: `python -X utf8 tools/revize_nasad.py <key>=<variant>` (record in `tools/art_batches/revize/vyber.json`). Do not queue krea and Qwen jobs at the same time, the GPU then swaps models. Fixed looks: [[systems/story-canon]].

## Variety – every card must be recognisable at a glance (user, 2026-11-19)
Feedback from players: the new arts look great, but in the game they are hard to tell apart – same dark teal background, a dark figure in the middle doing something. Rules for every new or regenerated art:
- **Fewer figures, more objects.** Prefer a macro / still life of the key object when it tells the card (Jed = poison flask, Hod cihlou = hand with a brick). A figure only when the person *is* the card (Ogr, Berserk, Odstřelovač).
- **Vary the framing:** extreme close-up / macro, close-up portrait, medium shot, wide shot, top-down, low angle, silhouette against light. Do not repeat the framing of the cards most often seen next to it.
- **Vary the dominant colour / light** while keeping the painterly `darkmage` brushwork: e.g. green poison glow, red fire, cold blue moonlight, golden dawn, purple magic, misty grey, orange chaos. The dark teal sky is no longer the default – write the palette into the prompt (`darkmage` gives the brushwork; override its teal with the card's own light).
- **Really getting rid of teal (2026-12-28):** the word sits in the `darkmage` style text and "no teal" in a prompt only repeats it. Use `"styles": []`, append "Dark fantasy oil painting with visible painterly brushwork, dramatic light." and name the background colour ("The whole background is painted in …").
- **Runes and symbols:** always look at them closely – Krea once drew a rune resembling a swastika. Ask for a plain round glow, cracks or veins instead of runes.
- **Vary pose and moment:** not always „figure in the centre facing the viewer with a raised weapon“ – side view, from behind, mid-motion, aftermath, hands only, the object in flight.
- **Before generating, check the neighbours:** list the arts already done in the same resource (Útok / Stavba / Magie / Chaos) and pick a framing + colour that is different from them.
- Resource hint is OK but not mandatory: Útok tends to red/orange, Stavba to stone/earth/gold, Magie to blue/purple, Chaos to orange; mix within these.
- **Chaos cards (user, 2026-11-21):** the chaos magic must be unmistakable – bright **orange chaos magic** (crackling orange lightning, orange sparks / smoke / glowing cracks) in every chaos art. Background mostly yellow-orange-red, sometimes alternate with dark teal (then write "strong contrast of glowing orange chaos against cold dark teal"). **No humans** (no faces, no hands) unless the card text explicitly names a person – use objects, creatures, places. Order of work: cheapest to most expensive, in sets of 5 (list in `design/art_review/nepredelane_arty.md`).
- **Magie cards (user, 2026-11-21):** more vibrant than the rest – saturated colours with a strong, glowing **bright blue magic** light as the signature of the resource (write "Vibrant, highly saturated colours, glowing bright blue magic light dominates the image"). Other colours only as accents; magic-paid chaos cards mix the blue with orange chaos.
- **Stavba cards (2026-11-21):** stone / earth / gold, each with a different light and framing; figures only when the card names one, painterly and not in close-up (user rejected realistic close-ups).
- **Důl cards (2026-11-21):** colour by the mine's resource – magic vibrant blue, stone earthy / gold, attack red, chaos orange; small and big versions of the same mine must look clearly different.

### Steps for a new / regenerated card art
1. `comfy_variants`: workflow `krea`, styles `["darkmage", "card", "herolight"]` (character cards) or `["darkmage"]` (buildings / objects), `output_size` `512x512` (generated 1024×1024 and downscaled), `count` 4, `refine_prompt` false, folder `karty/<name>`. The user picks the variant.
2. Fix defects with `comfy_edit` if needed (deformed weapons etc.).
   - **Effects the generator cannot draw** (fire jets, beams, flowing liquids): generate the scene with the device and its pose first, then add the effect with `comfy_edit` – e.g. Plamenomet: krea gave a correct bronze dragon-head siphon with hose and back barrel, but only smoke instead of fire in all 4 variants; Qwen Edit *"Replace the thin smoke coming out of the … nozzle with a long, powerful jet of bright roaring liquid fire that shoots straight from the dragon's mouth and hits the wooden palisade …; keep the soldier, … the composition, the dark teal sky and the painting style unchanged"* (`count` 2) put the jet exactly there.
   - **Many objects in motion** (volleys, swarms): say the direction explicitly – „swarm … in a high arc" gave a fan of arrows bursting upward; „side view, parallel arrows streak diagonally from the upper left to the lower right, all pointing the same direction" worked (Zápalné šípy). Then `comfy_edit` to set all of them on fire.
3. Readability at card size – the dark figures turn into silhouettes when small:
   - most cards: `comfy_art_light` on the chosen image (defaults);
   - always show the user the version with and without the reflector – where the art already has strong own light (Berserk's glowing eyes) the reflector can look too contrasty and the user keeps the plain version;
   - where it looks better (e.g. Silný úder): `comfy_edit` relight first – *"Relight the scene: add a warm rim light along the edges of the <character> and a soft warm key light on <face, hands, …>, so the figure clearly stands out from the darker background. Keep the background dark and moody and keep the original color palette (dark teal and charcoal tones…). Keep the exact composition, characters, poses, painting style and brushwork unchanged."* (`enhance` false, `output_size` 512x512), then `comfy_art_light` with `blend_image` = that result (`blend` 0.8).
   - Do not use `blend_image` to tone down a *local* edit (e.g. weaker glowing eyes): the Qwen output is not pixel-aligned with the original and the mix looks blurry/doubled (Náhlá smrt). Ask Qwen for the milder effect instead („soft, subtle glow, not too bright"). Quantities: „add a few more, about ten" – „many more" overdoes it.
   - Without the palette sentence Qwen tends to repaint skies orange. img2img re-generation (krea, denoise 0.35) does not help (tested). A mask-only brightening („D2") looks cut-out – rejected.
4. Save as `app/src/main/res/drawable-nodpi/art_<name>.webp` (512×512, quality 90; game graphics are WebP, never PNG – after a tool that saves PNG run `python tools/png_webp.py`) and a server thumbnail `server/art/art_<name>.webp` 80×112 (centre crop of the square, same processing).
5. `CardPresentation.kt`: square arts use `artScale = 0.80f` and no `artBiasY`.
6. Log the card in `wiki/log.md` (what it shows, chosen variant, what was fixed).

### Layered art for golden cards (test, `"T48"`) – full procedure in [[systems/golden-cards]]
- Characters: `comfy_remove_bg` on the finished art → `art_<name>_fg.png` (512×512, transparent).
- Background without characters: `comfy_edit` (Qwen) *"Remove the <characters> completely … and fill the space with what is behind them …; keep the moon, …, the exact composition, the color palette and the painting style unchanged. No people."* (`enhance` false, `output_size` 512x512) → `art_<name>_bg.png`. Do not use `comfy_inpaint` for this: it repaints the ground (characters then float) and leaves a dark halo of the mask.
- Glow lost in the cut-out (magic in hands) is drawn in code: `ArtLayers(glowX, glowY, glowColor)` in `CardPresentation.kt`; animation in `GoldenCard.kt`.

### Batch script (no Claude, saves tokens) – `tools/art_batch.py`
Runs the same pipeline straight against the ComfyUI API (`tools/comfy/krea_api.json` = Krea 2 Turbo without prompt refining and without LoRA, `tools/comfy/art_reflektor_api.json` = reflector); style texts come from `~/Pictures/ComfyWorkflow/styles.json` (`darkmage` by default).
1. Write a batch JSON (example `tools/art_batches/vzor.json`): `art` = drawable name, `title`, `prompt` (follow the Variety rules – framing, palette, "no teal"), optional `count` (4), `styles`.
2. `python tools/art_batch.py gen tools/art_batches/<batch>.json [art_x …]` → variants in `Pictures/Generated/karty/<art>/`, overview `design/art_review/<batch>.png` (one row per card, numbered), seeds in `<batch>.seeds.json`. ~25 s per image.
3. Pick numbers, then `python tools/art_batch.py apply tools/art_batches/<batch>.json art_x=2 art_y=4` (`--no-light` = without reflector) → reflector, 512×512 drawable, 80×112 server thumbnail, `CardPresentation.kt` `artScale = 0.80f` without old crop offsets, `card_data.json` regenerated, entry appended to `wiki/log.md`.
- Prompts by a local LLM: `python tools/art_plan.py <batch> <card> [<card> …] [--gen] [--model mimo-v2.6]` (card = id or Czech name). Ollama on this PC (`localhost:11434`, model `mimo-v2.6`, 9B) writes one prompt per card from the English name + effect (`en.json`) following the Variety rules, saves `tools/art_batches/<batch>.json` (edit by hand if needed); `--gen` runs `art_batch.py gen` right away. ComfyUI is on the LAN machine, so the GPUs do not collide. ~50 s per prompt. The model tends to loop and repeat itself → the script limits the answer and keeps only the first prompt; quality is weaker than Claude's (odd details) – check the prompts before generating.
- Edits (Qwen Edit: fix a detail, change background, add effect) are still done through the MCP extension or the ComfyUI UI.
- GPU is shared with Ollama (12 GB): do not run a local LLM during a batch; ComfyUI keeps the model loaded between images.

### Castle and wall skins (2026-11-21)
Battlefield skins (`castle_*`, `wall_*` in `res/drawable-nodpi`) are repainted, not regenerated – the shape must stay so the code (`NewCastleStructure` in `GameBattlefield.kt`) needs no change.
1. `python tools/castle_skin.py prep <dir> castle_x wall_y …` → skin scaled to 460 px height on a grey 512×512 canvas.
2. `comfy_edit` (`enhance` false, `output_size` 512x512): "Repaint this exact castle with higher quality while keeping its exact shape, silhouette, proportions, camera angle, size, position and its original colour scheme: richer hand-painted stone…, warm candle light in windows, subtle warm rim light, deeper shadows… Keep the plain grey background."
3. `comfy_remove_bg`, then `python tools/castle_skin.py final <skin> <alpha.png>` → cropped to the original framing, saved to the drawable.

### Reflektor C (what `comfy_art_light` / `Reflektor_C` do)
gamma 0.80 → S-curve around 0.45 (×1.18) → saturation ×1.15 → elliptical light (half-axes 0.42 × 0.50 of the image) centred on the character: inside brightness ×(1 + 0.28·(1−d²)) and a warm tint, outside darkening up to 22 %. The centre is the centroid of the BiRefNet character mask shifted 0.06 up (legs and cloaks pull the centroid down); a manual centre can be given. Pure GLSL in ComfyUI core (`GLSLShader`), ~1 s per image, deterministic – style and details stay.

### LoRA
- `darkmage_krea2_v1` – style LoRA of these arts for **Krea 2 Turbo**: workflow `krea`, `lora: false`, `loras: [{"name": "aitk/darkmage_krea2_v1/darkmage_krea2_v1.safetensors", "strength": 1.0}]`, prompt `dkmg style, …` + style `darkmage`. Mild boost (contrast, warm accents, detail), but it bakes in the dark teal background. **Not used for now** (user 2026-11-21: results nearly identical to Krea without it) – arts stay Krea + `darkmage` without LoRA. Training, test, licence: [[systems/lora-training]].
- `darkmage_zimage_v1` – the same for **Z-Image Turbo**; Z-Image was deleted from the server (2026-11-20), unusable until re-downloaded.
- `krea2_darkbrush` – older sketchy LoRA for Krea (`comfy_generate` `lora: true`).

## Related pages
- [[systems/lora-training]] — training LoRAs for the card style
- [[architecture]] — where card data and art references live
- [[overview]] — the game

## Changelog
- 2026-11-21: Castle and wall skins section (`tools/castle_skin.py`).
- 2026-11-21: Chaos card rules (orange chaos magic, warm or alternating teal background, no humans unless the card names one); style `herolight` missing on the LAN PC – write its text into the prompt.
- 2026-11-20: LoRA section (`darkmage_zimage_v1`, link to [[systems/lora-training]]).
- 2026-11-19: Batch script `tools/art_batch.py`.
- 2026-11-19: Variety rules (framing, colour, fewer figures) after player feedback.
- 2026-11-18: Page created – tools, style, steps, reflector C, MCP 2.6.0.
- 2026-11-18: Effects the generator cannot draw → add with `comfy_edit` (Plamenomet).
- 2026-11-18: Layered art for golden cards (Upír T48).
- 2026-11-18: Styles split: `darkmage` = look only, `herolight` = light on the character; buildings without `card`.

## Castle sets and damage stages
A castle and its wall form one set (`CastleSets.kt`). Every building has five stages on the same square canvas (intact, cracked, broken, ruin, rubble).
1. Put the intact building to `res/drawable-nodpi/<id>.webp` (460 px high; castle gate towards the right, wall nearer end on the left) and add the pair to `SETS` in `tools/castle_damage.py`.
   - Windows look random? `tools/okna_hradu.py uprava <folder> <id>` (Astra), then `tools/okna_vloz.py <folder> <out> <id>` pastes only the changed places into the original. Do this before the damage stages.
2. `python tools/castle_damage.py gen <id>` (two variants per stage, about 15 s each), then `sheet` and pick variants in `tools/art_batches/castle_damage_pick.json` (default 1). Run one process at a time; background removal alternating with generation swaps big models and is slow.
3. `python tools/castle_damage.py build` writes `drawable-nodpi/<id>_dmg0-4.webp` and `CastleDamageData.kt` (do not edit by hand). With ids (`build <id> …`) it rewrites only those; without ids it re-saves every set.
4. Add the set to `CastleSets.kt`, texts and the server whitelists.

## Battlefield backgrounds and seated buildings
1. `python tools/bojiste_usazeni_gen.py scena` repaints the six scenes (same composition – ambience effects use fixed positions).
2. `python tools/bojiste_nasad.py <seed> [id…]` removes the fine grid Qwen leaves in dark areas, upscales and writes `drawable-nodpi/castle_background*.webp` (2688×896). Upscaling without the smoothing step makes the grid visible.
3. `python tools/hrady_usazeni.py export` rebuilds `seat_*.webp` and the `SceneLook` lines in `CastleSeat.kt`. Needed only after a background change, not for a new castle. Campaign scenes added by hand and `top` are kept. Preview first: `nove <out.jpg>`, `zblizka <out.jpg>`.
4. Per-scene look (`LOOK`): growth, shadow, tint; `ramp` colours growth directly from the scene (savanna).
5. Ground contour (`contour()` in `CastleSeat.kt`, same rule in the tool): a jump in the lower outline of a **castle** is an overhang (eaves, pipe), not its base; walls keep their steps. Growth is placed per damage stage.

New banners on buildings: points in `tools/castle_banners.json` (castles and walls), then `python tools/castle_banners.py build`.

## Battlefields must fit the castles
Castles stand on the battlefield as real buildings (feet at two thirds of the picture height, near both edges), so a background is a landscape, never a room: open flat ground from the upper third down, also at the sides, seen slightly from above; buildings only tiny and far away; no candles, chairs, tables or walls close to the viewer. Good models: `castle_background_winter`, `castle_background_gehenna`, `castle_background_peklo`.

Before installing, compose every candidate with castles and look at it: `python tools/bojiste_kampan.py <out.jpg> <id or id=file>…`. It also prints the ground colour for `sceneLook` in `CastleSeat.kt`.

## Úpravy hotových obrazů přes ChatGPT (od 2026-12-30)
- **Pravidlo: nové obrazy = ComfyUI, úpravy hotových = ChatGPT (Astra).** Nové obrazy dál jen v ComfyUI: ChatGPT maluje hruběji než náš styl. **Úpravy** hotových obrazů ale zvládá dobře a drží kompozici.
- `tools/chatgpt.py <zadání> <odpověď> --obr <náš obraz> [vzor]`; v zadání napsat, že jde o úpravu, co změnit a že zbytek zůstává. Výsledek je v `~/.codex/generated_images`.
- Do hry vlepit jen změněné místo: `tools/vlepit.py <originál> <úprava> <výstup> x0 y0 x1 y1`. Zbytek tak zůstane přesně náš.
- Víc úprav najednou: `tools/astra_upravy.py <zadání.json> <složka>` (4 souběžně, hotové přeskočí), zadání např. `tools/art_batches/revize/astra_upravy.json`.

## Oživení bojišť kampaně
Nové nebo přemalované pozadí `castle_background_<id>` má mít záznam v `app/src/main/assets/bojiste_fx.json`: seznam efektů `fire, light, pulse, smoke, mist, snow, rain, embers, motes, bolt, water, falls, grass, birds, lava` v pixelech obrázku 1200×400 (kreslí `BattlefieldFx.kt`). Kontrola polohy: `python -X utf8 tools/bojiste_fx.py body <výstup.jpg> <id>`, pohyb: `… video <složka> <id>`. Bez záznamu pozadí stojí. Po přemalování pozadí polohy znovu zkontrolovat.

## Znamení v dlani

Runa ᚱ je vždy v **levé** dlani hrdiny, vršek míří **k prstům** a dřík je na straně palce. Nakloní se tedy vždy podle ruky, ne podle obrazu. Generátor ji sám správně neudělá: dokresli ji skriptem `tools/runa_dlan.py` (střed, výška, úhel prstů) a porovnej s `mezihra_misa` a `pribeh_znameni`.
