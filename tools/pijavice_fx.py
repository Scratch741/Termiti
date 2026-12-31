"""Pijavice pro animaci podle obrázku karty (art_pijavice): celé tělo na černé, z toho průhledný fx_pijavice.webp.
  python tools/pijavice_fx.py gen      → ~/Pictures/Generated/ui/pijavice/v<n>.png
  python tools/pijavice_fx.py uloz <n> → drawable-nodpi/fx_pijavice.webp"""
import json, os, random, sys
sys.path.insert(0, 'tools')
import art_batch as ab, skin_batch as sb
from PIL import Image
G = os.path.expanduser('~/Pictures/Generated/ui/pijavice').replace(os.sep, '/')
P = ('Show only this creature, removed from the tower, as a complete full body game sprite on a plain flat pure black background. The whole long eel-like leech body is visible '
     'horizontally in side view, with its long tapering tail ending on the left and its head on the right, the body slightly arched. Keep the exact same head as in the picture: '
     'glowing pale blue ghostly skin, red glowing eyes, wide open round mouth with long sharp fangs facing right. Keep the small wavy tentacles, the glowing blue runes along the body '
     'and the red glowing cracks inside. Same painterly dark fantasy oil painting style. No tower, no stones, no text, nothing else.')
if sys.argv[1] == 'gen':
    os.makedirs(G, exist_ok=True); src = G + '/karta.png'
    Image.open('app/src/main/res/drawable-nodpi/art_pijavice.webp').convert('RGB').resize((1024, 1024), Image.LANCZOS).save(src)
    for v in range(1, 5):
        g = json.load(open('tools/comfy/qwen_edit_api.json', encoding='utf-8'))
        g['mcp_img1']['inputs']['image'] = ab.upload(src); g['459:474']['inputs']['prompt'] = P; g['459:458']['inputs']['seed'] = random.randrange(2 ** 40)
        g['459:456']['inputs'].update(width=1360, height=768); g['mcp_out']['inputs'].update(width=1344, height=768); g['461']['inputs']['filename_prefix'] = 'claude/pijavice'
        ab.run(g, '461', f'{G}/v{v}.png'); print(v, flush=True)
else:
    v = sys.argv[2]; sb.cut(f'{G}/v{v}.png', f'{G}/cut{v}.png'); im = Image.open(f'{G}/cut{v}.png')
    # tělo podle masky, záře a tykadla podle jasu na černé (barva se vydělí průhledností, ať nejsou tmavé okraje)
    import numpy as np
    q = np.asarray(im).astype(float); rgb, m = q[..., :3], q[..., 3] / 255; lum = np.clip((rgb.max(-1) / 255 - .04) * 1.25, 0, 1)
    from PIL import ImageDraw      # tmavá tlama není díra: co není spojené s okrajem, je tělo
    body = Image.fromarray(((np.maximum(m, lum) > .35) * 255).astype('uint8')).copy(); ImageDraw.floodfill(body, (0, 0), 128)
    m = np.maximum(m, (np.asarray(body) == 0) * 1.0)
    al = np.maximum(m, lum); k = np.where(m > .9, 1, np.maximum(al, .05))[..., None]
    im = Image.fromarray(np.dstack([np.clip(rgb / k, 0, 255), al * 255]).astype('uint8'), 'RGBA')
    im = im.crop(im.getchannel('A').point(lambda a: 255 if a > 24 else 0).getbbox()); im = im.resize((480, round(im.height * 480 / im.width)), Image.LANCZOS)
    im.save('app/src/main/res/drawable-nodpi/fx_pijavice.webp', quality=92, method=6); print(im.size)
