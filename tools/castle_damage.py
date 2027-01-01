"""Stavy poškození setů hrad + hradba (Qwen Edit v ComfyUI na LAN).

  python tools/castle_damage.py base            → základ nových setů (poušť, led, elfové)
  python tools/castle_damage.py gen [id …]      → 4 stavy × 2 varianty do Pictures/Generated/ui/hrad_dmg/<id>/
  python tools/castle_damage.py sheet           → kontrolní archy design/hrad_poskozeni/arch_*.png
  python tools/castle_damage.py build           → drawable-nodpi/<id>_dmg0–4.webp + CastleDamageData.kt
Výběr variant: PICK níž (výchozí 1). Spouštět z kořene repa.
"""
import json, os, random, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import art_batch as ab
import skin_batch as sb
from PIL import Image, ImageDraw

G = os.path.expanduser('~/Pictures/Generated/ui/hrad_dmg').replace(os.sep, '/')
D = 'app/src/main/res/drawable-nodpi'
ND = 'app/src/main/res/drawable-nodpi'

# id → (čím je stavba, materiál, sutiny, záře v ruinách)
ST = ('stone', 'stone blocks', 'orange fire')
SETS = [
    ('castle_player', 'wall_player5', ST), ('castle_player_3', 'wall_player2', ST), ('castle_player_10', 'wall_player3', ST),
    ('castle_player_12', 'wall_player6', ST), ('castle_player_13', 'wall_player4', ST),
    ('castle_player_14', 'wall_player7', ('black volcanic stone', 'black rocks', 'orange fire')),
    ('castle_player_15', 'wall_player8', ('bone and stone', 'broken bones and skulls', 'orange fire')),
    ('castle_player_16', 'wall_player9', ('stone and bronze', 'stone blocks and bent bronze gears', 'orange fire')),
    ('castle_player_17', 'wall_player10', ('timber', 'splintered timber beams and planks', 'orange fire')),
    ('castle_player_18', 'wall_player11', ('violet crystal and stone', 'shattered violet crystal shards and stone', 'violet magical')),
    ('castle_player_19', 'wall_player12', ('sandstone', 'sandstone blocks and blue roof tiles', 'orange fire')),
    ('castle_player_20', 'wall_player13', ('ice and frosted stone', 'broken ice blocks and snow', 'pale blue magical')),
    ('castle_player_21', 'wall_player14', ('pale silver grey stone', 'pale grey stone blocks and broken slate green roof pieces', 'orange fire')),
    ('castle_player_22', 'wall_player15', ('dark grey gothic stone', 'dark stone blocks and broken red roof tiles', 'orange fire')),
    ('castle_player_23', 'wall_player16', ('ship planks and stone', 'splintered ship planks, ropes and stone blocks', 'orange fire')),
    ('castle_player_24', 'wall_player17', ('dark brown brick and green copper', 'brown bricks, bent copper pipes and green copper plates', 'green magical')),
    ('castle_player_25', 'wall_player18', ('ochre sandstone', 'ochre stone blocks', 'orange fire')),
    ('castle_player_26', 'wall_player19', ('stone, white plaster and dark wood', 'broken roof tiles, beams and stones', 'orange fire')),
    ('castle_player_27', 'wall_player20', ('white marble and gold', 'white marble blocks and bent gold pieces', 'orange fire')),
    ('castle_player_28', 'wall_player21', ('grey limestone', 'grey limestone blocks', 'orange fire')),
    ('castle_player_29', 'wall_player22', ('pale grey limestone and dark slate', 'pale stone blocks and broken slate tiles', 'orange fire')),
    ('castle_player_30', 'wall_player23', ('light beige stone and lead grey roofs', 'beige stone blocks and broken roof pieces', 'orange fire')),
    ('castle_player_31', 'wall_player24', ('warm white limestone and red roof tiles', 'white stone blocks and broken red roof tiles', 'orange fire')),
    ('castle_player_32', 'wall_player25', ('dark teal basalt with coral', 'teal rocks and broken coral', 'turquoise magical')),
    ('castle_player_33', 'wall_player26', ('dark granite and pine logs', 'granite stones and splintered logs', 'orange fire')),
    ('castle_player_34', 'wall_player27', ('black slate', 'black slate blocks and broken roof tiles', 'orange fire')),
    ('castle_player_35', 'wall_player28', ('patched stone and wooden planks', 'stone blocks and splintered planks', 'orange fire')),
    ('castle_player_36', 'wall_player29', ('black gothic stone', 'black stone blocks and broken iron spires', 'deep red')),
    ('castle_player_37', 'wall_player30', ('bone and dark rock', 'broken bone pieces and dark rocks', 'deep red')),
    ('castle_player_4', 'wall_goblin', ('wood', 'splintered planks and logs', 'orange fire')),
    ('castle_baziny', 'wall_baziny', ('mossy stone and twisted roots', 'mossy stones and broken roots', 'green magical')),
    ('castle_hory', 'wall_hory', ST), ('castle_citadela', 'wall_citadela', ('dark gothic stone', 'dark stone blocks', 'orange fire')),
    ('castle_drak', 'wall_drak', ('dark stone', 'dark stone blocks and iron', 'orange fire')),
    ('castle_gehenna', 'wall_gehenna', ('black crystal and dark violet stone', 'black crystal shards and dark violet stone blocks', 'violet magical')),
]
VARS = int(os.environ.get('DMG_VARS', 2))     # kolik variant každého stavu
KEEP = 'position, scale, camera angle, lighting, colours and the plain flat grey background'
CP = [
    'Show this exact same building after light siege damage. Keep the same building, ' + KEEP + '. Deep cracks in the {m}, a few broken off pieces at the top, one small tower top or roof damaged, some scorch marks and a few small loose {d} at the base. Nothing else changes. No smoke, no people.',
    'Show this exact same building after moderate siege damage. Keep the same building, same silhouette of the lower half, ' + KEEP + '. The highest tops are broken off into jagged {m}, roofs have holes, one large hole in the front, crumbled edges, cracks, scattered fallen {d} at the base. The building is still mostly standing. No smoke, no people.',
    'Show this exact same building after heavy siege damage. Keep the same building, ' + KEEP + '. The upper parts have collapsed into jagged broken {m} stumps, all roofs are gone, big holes are smashed through the front showing the dark interior with a dim {g} glow inside, broken beams stick out, piles of fallen {d} lie at the base. The entrance and the lower part still stand. No smoke, no people.',
    'This building has been completely destroyed and reduced to a low ruin. Same {m}, same base position and width, same camera angle and lighting, same plain flat grey background. Only a low jagged broken doorway and short stumps of the walls remain, no higher than the bottom third of the original building, half buried in a big heap of broken {d} with a faint {g} glow between them. Everything above is empty plain grey background. No smoke, no people.',
]
WP = [
    'Show this exact same defensive wall after light siege damage. Keep the same wall, ' + KEEP + '. Deep cracks in the {m}, two or three missing pieces on top, chipped edges and a few small loose {d} at the base. Nothing else changes. No smoke, no people.',
    'Show this exact same defensive wall after moderate siege damage. Keep the same wall, same position of the base, scale, camera angle, lighting, colours and the plain flat grey background. The top edge is mostly broken off, one end has lost its top, one ragged hole is smashed through the middle, big cracks, fallen {d} at the base. The wall is still mostly standing. No smoke, no people.',
    'Show this exact same defensive wall after heavy siege damage. Same position and width of the base, scale, camera angle, lighting, colours and the plain flat grey background. The middle of the wall has collapsed into a large jagged breach down to a third of its height, both ends are broken into uneven jagged stumps of different heights, about half of the original height is gone, piles of {d} at the base. No smoke, no fire, no people.',
    'This wall has been completely destroyed and reduced to a low heap of rubble. Same colours and material, same base position and width, same camera angle and lighting, same plain flat grey background. Only a low pile of broken {d} with two very short jagged stumps remains, no higher than the bottom fifth of the original wall. Everything above is empty plain grey background. No smoke, no fire, no people.',
]
# stavy 2 a 3 pro zdi s nárožní věží (v3, příkaz tower) – WP věž nechával celou
TP = {
    2: 'Show this exact same defensive wall after moderate siege damage. Keep the same wall, same position of the base, scale, camera angle, lighting, colours and the plain flat grey background. The top of the big corner tower on the left is smashed: its roof or crown is broken open with jagged edges, pieces are missing and there is a large hole in the upper part of the tower. The wall behind it has a ragged breach, cracks everywhere, the far tower has lost its top, fallen {d} at the base. Still mostly standing. No smoke, no people.',
    3: 'Show this exact same defensive wall after heavy siege damage. Same position and width of the base, scale, camera angle, lighting, colours and the plain flat grey background. The big corner tower on the left has collapsed: its roof, crown and whole upper half are completely gone, only a broken hollow jagged {m} stump of less than half of the original tower height remains. The wall behind it has a large jagged breach, the far tower is a short stump, piles of {d} at the base. Everything above the stumps is empty plain grey background. No smoke, no fire, no people.',
}


# vybrané varianty: (id, stav 1–4) → číslo; výchozí 1
PICK = json.load(open('tools/art_batches/castle_damage_pick.json', encoding='utf-8')) if os.path.exists('tools/art_batches/castle_damage_pick.json') else {}


def qwen(src, prompt, dest, seed=None):
    g = json.load(open('tools/comfy/qwen_edit_api.json', encoding='utf-8'))
    # jméno podle celé cesty – dvě stejně pojmenovaná „s0.png“ se na serveru přepisovala
    import shutil, tempfile
    tmp = os.path.join(tempfile.gettempdir(), src.replace('/', '_').replace(':', '')[-80:])
    shutil.copy(src, tmp)
    g['mcp_img1']['inputs']['image'] = ab.upload(tmp)
    g['459:474']['inputs']['prompt'] = prompt
    g['459:458']['inputs']['seed'] = seed if seed is not None else random.randrange(2 ** 40)
    g['mcp_out']['inputs'].update(width=768, height=768)
    g['461']['inputs']['filename_prefix'] = 'claude/castle_dmg'
    ab.run(g, '461', dest)


def canvas(path):
    """Stavba na plátně 768: výška 680 (nebo šířka 700), pata 52 px nad spodkem. Vrací (RGBA, měřítko)."""
    im = Image.open(path).convert('RGBA')
    s = min(680 / im.height, 700 / im.width)
    im = im.resize((round(im.width * s), round(im.height * s)), Image.LANCZOS)
    o = Image.new('RGBA', (768, 768))
    o.alpha_composite(im, ((768 - im.width) // 2, 728 - im.height))
    return o, s


def grey(im, dest):
    b = Image.new('RGBA', im.size, (128, 128, 128, 255)); b.alpha_composite(im); b.convert('RGB').save(dest)


def ids():
    for c, w, m in SETS:
        yield c, False, m
        yield w, True, m


def gen(only):
    for i, wall, (m, d, g) in ids():
        if only and i not in only: continue
        os.makedirs(f'{G}/{i}', exist_ok=True)
        src = f'{G}/{i}/s0.png'
        grey(canvas(f'{D}/{i}.webp')[0], src)
        for k, p in enumerate((WP if wall else CP), 1):
            for v in range(1, VARS + 1):
                dest = f'{G}/{i}/s{k}_v{v}.png'
                if not os.path.exists(dest):
                    qwen(src, p.format(m=m, d=d, g=g), dest)
        print(i, flush=True)


def tower(only):
    for i, wall, (m, d, g) in ids():
        if not wall or i not in only: continue
        for k, p in TP.items():
            dest = f'{G}/{i}/s{k}_v3.png'
            if not os.path.exists(dest): qwen(f'{G}/{i}/s0.png', p.format(m=m, d=d, g=g), dest)
        print(i, flush=True)


def base():
    S = os.path.expanduser('~/Pictures/Generated/ui/skiny').replace(os.sep, '/')
    rep = 'Keep this exact building, its exact shape, silhouette, proportions, camera angle and position. Make it look like an old weathered real building in a hand-painted fantasy game: rough stone texture, matte surface, soft shadows, slightly muted colours, small windows with warm candle light, no shine, no neon glow. Keep the plain grey background.'
    rw = 'Change the material of this exact wall segment keeping its exact shape, silhouette, proportions, camera angle and position: it is now'
    jobs = [
        ('castle_player_19', f'{S}/castle_desert_v1.png', rep + ' The walls stay light sand yellow sandstone, the domes are faded slate blue with dull brass tips. Bright enough to read clearly.'),
        ('castle_player_20', f'{S}/castle_ice_v2.png', rep + ' The walls stay pale frosty blue-grey ice blocks and stone, thick white snow on the roofs and ledges, icicles. Bright enough to read clearly.'),
        ('castle_player_21', f'{S}/castle_elven_v2.png', rep + ' The walls stay pale ivory white stone, the leaves and leaf roofs are muted moss green, the trunks and roots are grey-brown. Bright enough to read clearly.'),
        ('wall_player12', f'{D}/wall_player4.webp', rw + ' built of weathered light sand yellow sandstone blocks with a small faded slate blue dome with a dull brass tip on each corner, hand-painted fantasy game style, matte, slightly muted. Keep the plain grey background.'),
        ('wall_player13', f'{D}/wall_player3.webp', rw + ' built of rough pale frosty blue-grey ice blocks and stone with thick white snow on the battlements and icicles hanging from the top, hand-painted fantasy game style, matte, muted. Keep the plain grey background.'),
        ('wall_player14', f'{D}/wall_player6.webp', rw + ' built of weathered pale ivory white stone overgrown with thick grey-brown tree roots and muted moss green leaves on top, hand-painted fantasy game style, matte, muted. Keep the plain grey background.'),
    ]
    os.makedirs(f'{G}/base', exist_ok=True)
    for i, src, p in jobs:
        im = Image.open(src).convert('RGBA'); im = im.crop(im.getchannel('A').point(lambda a: 255 if a > 40 else 0).getbbox())
        im.save(f'{G}/base/{i}_src.png'); grey(canvas(f'{G}/base/{i}_src.png')[0], f'{G}/base/{i}_grey.png')
        for v in (1, 2):
            dest = f'{G}/base/{i}_b{v}.png'
            if not os.path.exists(dest): qwen(f'{G}/base/{i}_grey.png', p, dest)
        print(i, flush=True)


def sheet():
    L = list(ids()); per = 6
    for pg in range(0, len(L), per):
        o = Image.new('RGB', (9 * 190, per * 205), (60, 60, 64)); d = ImageDraw.Draw(o)
        for r, (i, wall, _) in enumerate(L[pg:pg + per]):
            fs = ['s0.png'] + [f's{k}_v{v}.png' for k in range(1, 5) for v in (1, 2)]
            for c, f in enumerate(fs):
                p = f'{G}/{i}/{f}'
                if os.path.exists(p): o.paste(Image.open(p).convert('RGB').resize((188, 188), Image.LANCZOS), (c * 190, r * 205 + 15))
                d.text((c * 190 + 3, r * 205 + 2), i if c == 0 else f[:-4], fill='white')
        o.save(f'design/hrad_poskozeni/arch_{pg // per + 1}.png')


def fires(im0, im):
    """Až tři ohniska: kde je v ruině výrazně oranžová / barevná záře. Vrací (u, v, síla)."""
    import numpy as np
    a = np.asarray(im.convert('RGBA').resize((96, 96))).astype(int); b = np.asarray(im0.convert('RGBA').resize((96, 96))).astype(int)
    r, g, bl, al = (a[..., k] for k in range(4))
    hot = ((r > 85) & (r > g * 1.3) & (g > bl * 1.1) & (r - bl > 42) & (al > 150)).astype(float) * (r - bl) * 1.6
    br, bb = b[..., 0], b[..., 2]
    hot[(br > 130) & (br > bb * 1.6)] = 0              # svítilo už v celém hradu (okna, pochodně)
    out = []
    for _ in range(3):
        from PIL import ImageFilter
        h = np.asarray(Image.fromarray(np.clip(hot, 0, 255).astype('uint8')).filter(ImageFilter.GaussianBlur(4))).astype(float)
        y, x = np.unravel_index(h.argmax(), h.shape)
        if h[y, x] < 2.5: break
        out.append((round(float(x + .5) / 96, 2), round(float(y + .5) / 96, 2), round(float(min(1.15, .6 + h[y, x] / 60)), 2)))
        yy, xx = np.ogrid[:96, :96]; hot[(yy - y) ** 2 + (xx - x) ** 2 < 18 ** 2] = 0
    return out


def lights(im):
    """Světla v oknech a pochodně: malé teplé jasné skvrny. Vrací (u, v, poloměr), nejvýš 10."""
    import numpy as np
    n = 256
    a = np.asarray(im.convert('RGBA').resize((n, n), Image.LANCZOS)).astype(int)
    r, g, b, al = (a[..., k] for k in range(4))
    warm = (r > 165) & (g > 80) & (r - b > 85) & (r > g * 1.12) & (al > 200)
    seen = np.zeros_like(warm); out = []
    for y, x in zip(*np.nonzero(warm)):
        if seen[y, x]: continue
        st = [(y, x)]; seen[y, x] = True; pts = []
        while st:
            p, q = st.pop(); pts.append((p, q))
            for dy in (-2, -1, 0, 1, 2):
                for dx in (-2, -1, 0, 1, 2):
                    P, K = p + dy, q + dx
                    if 0 <= P < n and 0 <= K < n and warm[P, K] and not seen[P, K]: seen[P, K] = True; st.append((P, K))
        if 2 <= len(pts) <= 260:
            m = np.mean(pts, axis=0); out.append((len(pts), round((m[1] + .5) / n, 3), round((m[0] + .5) / n, 3), round(min(.03, max(.011, (len(pts) / 3.14) ** .5 / n)), 3)))
    return [t[1:] for t in sorted(out, reverse=True)[:10]]


def build(only=()):
    """S vyjmenovanými id přepíše jen je, bez nich všechny."""
    os.makedirs(ND, exist_ok=True)
    rows = []
    # stavby bez podkladů na tomhle PC: obrázky i řádek zůstanou, jak jsou
    KT = 'app/src/main/java/com/example/termiti/CastleDamageData.kt'
    old = {l.split('R.drawable.')[1].split(' ')[0]: l.rstrip() for l in open(KT, encoding='utf-8') if l.startswith('    R.drawable.')}
    for i, wall, (m, d, glow) in ids():
        if (only and i not in only) or not all(os.path.exists(f'{G}/{i}/s{k}_v{PICK.get(i, [1, 1, 1, 1])[k - 1]}.png') for k in range(1, 5)):
            print('beze změny', i); rows.append(old[i]); continue
        im0, s = canvas(f'{D}/{i}.webp')
        ims = [im0]
        bb0 = im0.getchannel('A').point(lambda a: 255 if a > 60 else 0).getbbox()
        for k in range(1, 5):
            v = PICK.get(i, [1, 1, 1, 1])[k - 1]
            c = f'{G}/{i}/cut{k}_v{v}.png'
            if not os.path.exists(c): sb.cut(f'{G}/{i}/s{k}_v{v}.png', c)
            im = Image.open(c).convert('RGBA')
            bb = im.getchannel('A').point(lambda a: 255 if a > 60 else 0).getbbox()
            dy = bb0[3] - bb[3]
            if k >= 3 and dy > 8:                       # ruina „visela“ výš než pata celé stavby
                t = Image.new('RGBA', im.size); t.paste(im, (0, dy)); im = t
            ims.append(im)
        size = 384 if wall else 640
        for k, im in enumerate(ims):
            im.resize((size, size), Image.LANCZOS).save(f'{ND}/{i}_dmg{k}.webp', quality=88, method=6)
        w0, h0 = Image.open(f'{D}/{i}.webp').size
        # velikost na bojišti: hrad 110 × nejvýš 150 dp, hradba 42 × 58 dp
        f = min(42 / w0, 58 / h0) if wall else min(110 / w0, 150 / h0)
        if wall: f *= 1.32            # široké zdi smí přesáhnout políčko, jinak by byly nízké
        box = 42 if wall else 110
        side = 768 * f / s / box
        def top(im): return im.getchannel('A').point(lambda a: 255 if a > 60 else 0).getbbox()[1]
        H = bb0[3] - bb0[1]
        hs = [round(max(.2, (bb0[3] - top(im)) / H), 2) for im in ims]
        fl = [[], [], [], [], []]
        if not wall:
            fl = [[], []] + [fires(im0, im) for im in ims[2:]]
            fl[2] = fl[2][:1]
            if not fl[3]: fl[3] = [(.5, round((bb0[3] - .42 * (bb0[3] - bb0[1])) / 768, 2), .8)]   # zřícenina vždy doutná
            if not fl[4]: fl[4] = [(.5, round((bb0[3] - .1 * (bb0[3] - bb0[1])) / 768, 2), .6)]
            if glow != 'orange fire': fl = [[]] * 5
        ls = [lights(im) for im in ims[:3]] + [[], []]
        if i in ('wall_goblin', 'wall_player2', 'wall_drak', 'wall_player18', 'wall_player20', 'wall_player9', 'wall_player12', 'castle_player_27'): ls = [[]] * 5      # odlesky dřeva a kamene, ne světla
        rows.append((i, wall, side, bb0[3] / 768, H / 768, hs, fl, ls))
        print(i, round(side, 2), hs, fl, [len(x) for x in ls], flush=True)
    fmt = lambda x: f'{x:.3f}f'
    k = ['package com.example.termiti', '', '// Generuje tools/castle_damage.py build – neupravovat ručně.', '', 'internal val DAMAGE_SPECS: Map<Int, DamageSpec> = mapOf(']
    for row in rows:
        if isinstance(row, str): k.append(row); continue
        i, wall, side, gv, hv, hs, fl, ls = row
        st = ', '.join(f'R.drawable.{i}_dmg{n}' for n in range(5))
        lim, mn, gr = ('listOf(0.37f, 0.25f, 0.12f, 0f)', '0.85f', '0.37f') if wall else ('listOf(0.428f, 0.30f, 0.15f, 0f)', '0.8f', '0.42f')
        pts = lambda L: 'NO_POINTS' if not any(L) else 'listOf(' + ', '.join('emptyList()' if not f else 'listOf(' + ', '.join(f'Triple({fmt(a)}, {fmt(b)}, {fmt(c)})' for a, b, c in f) + ')' for f in L) + ')'
        k.append(f'    R.drawable.{i} to DamageSpec(listOf({st}), {fmt(side)}, {fmt(gv)}, {fmt(hv)}, {lim}, {mn}, {gr}, listOf({", ".join(f"{h}f" for h in hs)}), {pts(fl)}, {pts(ls)}),')
    k.append(')')
    open(KT, 'w', encoding='utf-8', newline='\n').write('\n'.join(k) + '\n')


if __name__ == '__main__':
    {'base': base, 'tower': lambda: tower(sys.argv[2:]), 'gen': lambda: gen(sys.argv[2:]), 'sheet': sheet, 'build': lambda: build(sys.argv[2:])}[sys.argv[1]]()
