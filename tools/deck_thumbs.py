"""Přehled miniatur karet v seznamu balíčku (Tvorba balíčku) – přesná kopie výřezu z aplikace.

Napodobuje DeckCardRow + deckListArt()/deckListAlignment() (ArtDefaults.kt): okno 72×28 dp,
ContentScale.Crop, zarovnání podle biasu, zvětšení kolem pivotu a ztmavení zleva.

  python tools/deck_thumbs.py [výstupní složka] [id id …]   (bez id = všechny karty)

Vyrobí miniatury_NN.png: vlevo celý art s vyznačeným výřezem, vpravo miniatura.
Nový výřez na kartu: listBiasX / listBiasY / listScale v CardPresentation.kt.
fit(fx, fy, s) spočítá hodnoty pro střed výřezu (fx, fy = 0–1 v artu) a přiblížení s.
"""
import json, os, re, sys
from PIL import Image, ImageDraw, ImageFont
PRES = 'app/src/main/java/com/example/termiti/CardPresentation.kt'
RES = ['app/src/main/res/drawable-nodpi', 'app/src/main/res/drawable-nodpi']
SCALE, BX, BY, W, H = 1.1, 0.0, 0.25, 72, 28

def load():
    cards = {c['id']: c for c in json.load(open('app/src/main/assets/cards.json', encoding='utf-8'))}
    src = open(PRES, encoding='utf-8').read()
    ms = list(re.finditer(r'^        "([^"]+)" to CardPres\(', src, re.M)); out = []
    for i, m in enumerate(ms):
        t = src[m.start():ms[i+1].start() if i+1 < len(ms) else len(src)]
        g = lambda k: (lambda x: float(x[1]) if x else None)(re.search(r'\b' + k + r'\s*=\s*(-?[\d.]+)f', t))
        a = re.search(r'R\.drawable\.(art_\w+)', t)
        out.append(dict(id=m[1], name=cards.get(m[1], {}).get('name', '?'), art=a and a[1],
            s=max(1.0, SCALE * (g('listScale') or g('artScale') or 1)),
            bx=BX + next((v for v in (g('listBiasX'), g('artBiasX')) if v is not None), 0),
            by=BY + next((v for v in (g('listBiasY'), g('artBiasY')) if v is not None), 0),
            own=any(g(k) is not None for k in ('listBiasX', 'listBiasY', 'listScale'))))
    return out

def window(iw, ih, c):
    """Viditelný výřez (x, y, š, v) v pixelech artu."""
    k = max(W / iw, H / ih); px = min(1, max(0, (c['bx'] + 1) / 2)); py = min(1, max(0, (c['by'] + 1) / 2))
    x0 = (iw * k - W) * (c['bx'] + 1) / 2 + W * px * (1 - 1 / c['s'])
    y0 = (ih * k - H) * (c['by'] + 1) / 2 + H * py * (1 - 1 / c['s'])
    return x0 / k, y0 / k, W / c['s'] / k, H / c['s'] / k

def fit(fx, fy, s, r=1.0):
    """Střed (fx, fy) a přiblížení s → (listBiasX, listBiasY, listScale); r = výška/šířka artu."""
    w, h = 1 / s, (H / W) / s / r
    px = 0.5 if s <= 1 else min(1, max(0, (fx - w / 2) / (1 - w))); py = min(1, max(0, (fy - h / 2) / (1 - h)))
    return round(2 * px - 1 - BX, 2), round(2 * py - 1 - BY, 2), round(s / SCALE, 3)

def art(name):
    for d in RES:
        for e in ('png', 'webp', 'jpg'):
            p = f'{d}/{name}.{e}'
            if os.path.exists(p): return Image.open(p).convert('RGB')

def main(out='design/art_review/miniatury', ids=()):
    os.makedirs(out, exist_ok=True); f = ImageFont.truetype('arial.ttf', 15)
    cs = [c for c in load() if c['art'] and (not ids or c['id'] in ids)]
    CW, CH, COLS, N = 390, 172, 4, 32
    for p in range(0, len(cs), N):
        im = Image.new('RGB', (CW * COLS, CH * ((min(N, len(cs) - p) + COLS - 1) // COLS)), (26, 22, 26)); d = ImageDraw.Draw(im)
        for i, c in enumerate(cs[p:p+N]):
            X, Y = i % COLS * CW, i // COLS * CH; a = art(c['art'])
            if a is None: print('chybí', c['art']); continue
            x, y, w, h = window(*a.size, c); k = 148 / max(a.size)
            im.paste(a.resize((round(a.width * k), round(a.height * k))), (X, Y + 20))
            d.rectangle([X + x * k, Y + 20 + y * k, X + (x + w) * k, Y + 20 + (y + h) * k], outline=(255, 255, 0))
            t = a.crop((round(x), round(y), round(x + w), round(y + h))).resize((W * 3, H * 3), Image.LANCZOS)
            m = Image.linear_gradient('L').rotate(90).resize(t.size)
            im.paste(Image.composite(t, Image.new('RGB', t.size, (26, 22, 26)), m), (X + 156, Y + 50))
            d.text((X + 2, Y + 1), f"{c['id']} {c['name']}{' *' if c['own'] else ''}", font=f, fill='white')
        im.save(f'{out}/miniatury_{p//N+1:02d}.png')
    print(len(cs), 'karet')

if __name__ == '__main__': main(*(sys.argv[1:2] or ['design/art_review/miniatury']), ids=sys.argv[2:])
