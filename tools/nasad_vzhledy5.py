"""Nasadí vzhledy z 23. 12. 2026 (dávka vzhledy5): 6 praporů a 6 profilovek → res/drawable. Spouštět z kořene repa."""
import os, cv2, numpy as np
from PIL import Image
S = os.path.expanduser('~/Pictures/Generated/ui/skiny').replace(os.sep, '/'); D = 'app/src/main/res/drawable-nodpi'
BAN = {'spider': 1, 'storm': 2, 'boar': 1, 'hourglass': 2, 'frost': 2, 'scorpion': 2}
# zbytky světlého pozadí v dírách látky: oblast (podíl výřezu), kde se světlé nebarevné pixely zprůhlední
CISTIT = {'spider': (.45, .70, .82, .82), 'hourglass': (.38, 0, .62, .075)}
# profilovka: (soubor, varianta, výřez x0, y0, strana) v podílech obrázku
AV = {44: ('kocka', 2, 0, 0, 1), 45: ('zaba', 2, .13, .12, .76), 46: ('sasek', 2, 0, 0, 1), 47: ('krystal', 1, .13, .06, .78), 48: ('lich', 1, 0, 0, 1), 49: ('pavouk', 2, 0, 0, 1)}
for k, v in BAN.items():
    im = Image.open(f'{S}/banner_{k}_v{v}.png').convert('RGBA'); a = im.getchannel('A').point(lambda v: 0 if v < 24 else v); im.putalpha(a)
    im = im.crop(a.point(lambda v: 255 if v > 60 else 0).getbbox())
    if k in CISTIT:
        x0, y0, x1, y1 = CISTIT[k]; p = np.array(im); h, w = p.shape[:2]; r = p[int(y0 * h):int(y1 * h), int(x0 * w):int(x1 * w)]
        c = r[..., :3].astype(int); m = (c.min(2) > 150) & (c.max(2) - c.min(2) < 30)
        m2 = cv2.dilate(m.astype('uint8'), np.ones((7, 7))) > 0   # o 3 px šířeji kvůli okraji
        r[..., 3][m2] = 0; im = Image.fromarray(p)
    h = min(512, round(im.height * 256 / im.width)); o = Image.new('RGBA', (256, 512)); o.paste(im.resize((256, h), Image.LANCZOS)); o.save(f'{D}/arena_banner_{k}.png', optimize=True)
for n, (k, v, x, y, s) in AV.items():
    im = Image.open(f'{S}/avatar5_{k}_v{v}.png').convert('RGB'); w = im.width
    im.crop([round(q * w) for q in (x, y, x + s, y + s)]).resize((400, 400), Image.LANCZOS).save(f'{D}/player_icon_{n}.png', optimize=True)
