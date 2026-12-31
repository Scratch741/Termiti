"""Vyřízne z obrazu trosek šedou mlhu a uloží popředí obrazovky prohry (prohra_trosky.webp).
python -X utf8 tools/prohra_trosky.py <obraz z tools/art_batches/prohra_navrh.json, varianta 3>
Souřadnice míst mlhy (SEM) platí jen pro tento obraz."""
import sys
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
SEM = [(500, 5), (5, 5), (1000, 5), (106, 233), (151, 290), (99, 345), (147, 380), (174, 379), (197, 395), (190, 500), (120, 470), (110, 500), (60, 300), (104, 202), (112, 206), (52, 198), (207, 436)]
im = Image.open(sys.argv[1]).convert('RGB').crop((4, 0, 1020, 585)); a = np.asarray(im).astype(float); b = a[..., 2]
maska = ((b > 98) * 255).astype('uint8'); maska[498:, 578:628] = 0   # čepel meče je světlá jako mlha
bi = Image.fromarray(maska).convert('L')
for s in SEM:
    for d in [(0, 0), (3, 0), (-3, 0), (0, 3), (0, -3)]:
        q = (min(1015, max(0, s[0] + d[0])), max(0, s[1] + d[1]))
        if bi.getpixel(q) == 255: ImageDraw.floodfill(bi, q, 128)
m = Image.fromarray(((np.asarray(bi) == 128) * 255).astype('uint8')).filter(ImageFilter.MaxFilter(9)).filter(ImageFilter.GaussianBlur(1))
k = np.clip((b - 72) / 50, 0, 1); k = k * k * (3 - 2 * k) * (np.asarray(m) / 255.); k[498:, 583:624] = 0
c = np.where(k[..., None] > .02, np.minimum(a, 70), a)
g = c.mean(2, keepdims=True); red = np.clip((c[..., :1] - c[..., 2:]) / 25, 0, 1)
c = c * (.45 + .55 * red) + g * (.55 * (1 - red))   # kámen do neutrální šedé, prapor a žár zůstanou
o = Image.fromarray(np.dstack([c, (1 - k) * 255]).clip(0, 255).astype('uint8'), 'RGBA').resize((1344, 774), Image.LANCZOS)
o.save('app/src/main/res/drawable-nodpi/prohra_trosky.webp', quality=88, method=6)
