"""Podklady pro usazení hradů (ComfyUI na LAN) → Pictures/Generated/usazeni/.
  python tools/bojiste_usazeni_gen.py scena [id…]   – pozadí přemalované ve 2048×688 (stejná kompozice, čistá zem pod hrady)
  python tools/bojiste_usazeni_gen.py trs [id…]     – trsy trávy, závěje, kameny k patě staveb (na bílém / černém pozadí)"""
import json, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import art_batch as ab
from PIL import Image
G = os.path.expanduser('~/Pictures/Generated/usazeni'); os.makedirs(G, exist_ok=True)
RES = 'app/src/main/res/'
KEEP = ('Keep exactly the same composition, camera, horizon, colours, light and the position of every object, path and river. Repaint the whole picture as a crisp high resolution '
        'painterly dark fantasy matte painting with fine sharp detail everywhere, no blur, no smudges. ')
SCENE = {
 'castle_background': ('drawable-nodpi/castle_background.webp', 'The ground is dry cracked earth lit by warm golden light from the clouds. Lower left and lower right: the same cracked earth continues naturally, with small stones, dry roots and sparse dead grass tufts, no dark stains, empty, nothing standing there. Keep the burning torches.'),
 'castle_background_goblin': ('drawable-nodpi/castle_background_goblin.webp', 'Golden dry savanna grass with individual blades. Lower left and lower right: gently flattened golden grass with patches of dry trampled earth and small stones that blend naturally into the grass, no dark stains, empty, nothing standing there.'),
 'castle_background_swamp': ('drawable-nodpi/castle_background_swamp.webp', 'Misty green swamp. Lower left and lower right: firm mossy ground with short lush grass, small ferns and wet stones that blends naturally into the surroundings, clearly lit by the pale teal moonlight, no black areas, empty, nothing standing there.'),
 'castle_background_winter': ('drawable-nodpi/castle_background_winter.webp', 'Snow field. Lower left and lower right: clean natural rippled snow with soft blue shadows, a few half buried stones and dry grass stalks instead of the grey brown smudges, empty, nothing standing there.'),
 'castle_background_vulcan': ('drawable-nodpi/castle_background_vulcan.webp', 'Volcanic plain. Lower left and lower right: solid dark basalt slabs with ash, small sharp rocks and thin glowing cracks, softly lit by orange light, no blurred stains, empty, nothing standing there.'),
 'castle_background_citadela': ('drawable-nodpi/castle_background_citadela.webp', 'Gloomy meadow. Lower left and lower right: the same grey green meadow grass continues naturally with small stones and a few low tufts instead of the brown smudges, softly lit by moonlight, empty, nothing standing there.')}
W = 'on a plain pure white background, no shadow, no text'
B = 'on a plain pure black background, no text'
TRS = {
 'pustina': f'A horizontal row of six separate small low clumps of dead dry brown grass with little stones and crumbled dry earth at their roots, wide low clumps, side view, painterly, muted brown, {W}',
 'savana': f'A horizontal row of six separate low wide tufts of golden dry savanna grass, thin individual blades leaning in the wind, side view, painterly, ochre and brown, {W}',
 'bazina': f'A horizontal row of six separate low wide clumps of dark green swamp grass, moss and small ferns, thin individual blades, side view, painterly, deep teal green, {W}',
 'zima': f'A horizontal row of six separate low wide soft snow drifts, smooth rounded mounds of snow piled up, side view, painterly, cold pale blue shading, {B}',
 'zima2': f'A horizontal row of six separate small clumps of dry grass stalks and small dark stones partly covered by fresh snow, side view, painterly, {W}',
 'sopka': f'A horizontal row of six separate low wide piles of small sharp black basalt rocks and dark ash, side view, painterly, dark charcoal with faint reddish edges, {W}',
 'citadela': f'A horizontal row of six separate low wide tufts of grey green meadow grass, thin individual blades, side view, painterly, desaturated dark olive, {W}',
 'kamen': f'A horizontal row of six separate small low piles of weathered grey fieldstones and gravel with a little earth, side view, painterly, neutral grey, {W}'}


def scena(i, seed):
    d = f'{G}/{i}_{seed}.png'
    if os.path.exists(d): return
    src, t = SCENE[i]; tmp = f'{G}/src_{i}.png'; Image.open(RES + src).convert('RGB').resize((2048, 688), Image.LANCZOS).save(tmp)
    g = json.load(open('tools/comfy/qwen_edit_api.json', encoding='utf-8'))
    g['mcp_img1']['inputs']['image'] = ab.upload(tmp); g['459:474']['inputs']['prompt'] = KEEP + t; g['459:458']['inputs']['seed'] = seed
    g['mcp_out']['inputs'].update(width=2048, height=688); g['459:456']['inputs'].update(width=2048, height=688); g['459:458']['inputs']['latent_image'] = ['459:456', 0]; g['461']['inputs']['filename_prefix'] = 'claude/usaz'; ab.run(g, '461', d, 1500)


def main():
    kind, only = sys.argv[1], sys.argv[2:]
    if kind == 'scena':
        for seed in (11, 12):
            for i in SCENE:
                if not only or i in only: scena(i, seed); print(i, seed, flush=True)
    else:
        for i, p in TRS.items():
            for s in (1, 2):
                d = f'{G}/trs_{i}_{s}.png'
                if (not only or i in only) and not os.path.exists(d): ab.krea(p, 900 + s, d, '21:9 (Ultrawide)', (1536, 640), 1); print(i, s, flush=True)


main()
