"""Nové pozadí bojiště (Krea, 2016×672) → Pictures/Generated/bojiste/<id>/n1.png…
  python tools/bojiste_nove.py gen <id> <dávka.json>   → návrhy + design/bojiste_ostre/<id>_nove.jpg
  python tools/bojiste_nove.py fin <id> <dávka.json> 2 5   → vybrané do 3240×1080 (zvětšení + doostření po dlaždicích) jako N<číslo>.png
Dávka: {"tail": společný konec popisu, "fine": popis pro doostření, "items": [{"prompt", "seed", "denoise"}]} – denoise = z rozmazaného originálu (stejné barvy a rozvržení)."""
import json, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import art_batch as ab, bojiste_ostre as bo
from PIL import Image, ImageDraw, ImageFont, ImageFilter
cmd, i, batch = sys.argv[1:4]; B = json.load(open(batch, encoding='utf-8')); G = os.path.expanduser('~/Pictures/Generated/bojiste/' + i); os.makedirs(G, exist_ok=True)


def puvodni(i):
    return next(p for p in (f'app/src/main/res/drawable-nodpi/{i}.webp', f'design/hrady_pozadi/puvodni_plane/{i}.png') if os.path.exists(p))


def t2i(prompt, seed, dest):
    w = json.load(open(ab.KREA, encoding='utf-8'))
    for k in ['30:16', '30:17', '30:18', '30:19', '30:20', '30:21', '30:24', '30:27', '30:28', '49']: w.pop(k, None)
    w['30:6']['inputs']['text'] = prompt; w['30:23']['inputs']['value'] = False; w['30:5']['inputs'].update(width=B.get('w', 2016), height=B.get('w', 2016) // 3)
    w['30:3']['inputs'].update(seed=seed, steps=10); w['29']['inputs']['filename_prefix'] = 'claude/bojiste'; ab.run(w, '29', dest)


if cmd == 'gen':
    blur = f'{G}/blur.png'; Image.open(puvodni(i)).convert('RGB').resize((2016, 672), Image.LANCZOS).filter(ImageFilter.GaussianBlur(10)).save(blur)
    for n, it in enumerate(B['items'], B.get('from', 1)):
        d = f'{G}/n{n}.png'
        if os.path.exists(d): continue
        p = it['prompt'] + ' ' + B['tail']
        if it.get('denoise'): bo.i2i(blur, p, it['denoise'], it['seed'], d)
        else: t2i(p, it['seed'], d)
        print(n, flush=True)
    F = ImageFont.truetype('arial.ttf', 40); N = len(B['items']); o = Image.new('RGB', (2 * 1000, (N + 1) // 2 * 334))
    for q in range(N):
        n = q + B.get('from', 1)
        t = Image.open(f'{G}/n{n}.png').convert('RGB').resize((998, 332), Image.LANCZOS); ImageDraw.Draw(t).text((12, 6), str(n), font=F, fill='white', stroke_width=3, stroke_fill='black'); o.paste(t, (q % 2 * 1000, q // 2 * 334))
    o.save(f'design/bojiste_ostre/{i}_nove{B.get("from", "")}.jpg', quality=90)
else:
    for n in sys.argv[4:]:
        bo.ups(f'{G}/n{n}.png', f'{G}/u{n}.png'); bo.tiles(f'{G}/u{n}.png', B['fine'] + bo.STYLE, .25, f'{G}/N{n}.png', f'{G}/N{n}'); print(n, flush=True)
