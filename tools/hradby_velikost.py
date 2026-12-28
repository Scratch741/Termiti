"""Porovnání velikosti hradeb: python tools/hradby_velikost.py <výstup.jpg> <bojiště> <šířka dp>…   (ve hře je teď 52)"""
import sys, os
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import bojiste_kampan as B
from PIL import Image, ImageDraw, ImageFont
h = B.h; puvodni = h.places
def places(ww, w=h.W, hh=h.H, d=h.D):
    s = 1.45; cw, w1, gap = 110 * s * d, ww * s * d, 3 * s * d; gy = hh - 128 * d; m = 18 * d
    return [('c', True, m, cw, gy), ('w', True, m + cw + gap, w1, gy), ('w', False, w - m - cw - gap - w1, w1, gy), ('c', False, w - m - cw, cw, gy)]
out, sc, V = sys.argv[1], sys.argv[2].split(','), [float(x) for x in sys.argv[3:]]
w, hh = 1170, 400; im = Image.new('RGB', (len(sc) * (w + 10), len(V) * (hh + 10))); d = ImageDraw.Draw(im); F = ImageFont.truetype('C:/Windows/Fonts/segoeuib.ttf', 30)
for r, v in enumerate(V):
    h.places = lambda *a, v=v: places(v)
    for c, k in enumerate(sc):
        p = B.slozit(c, k)[1].crop((0, 90, 2340, 890)).resize((w, hh), Image.LANCZOS); im.paste(p, (c * (w + 10), r * (hh + 10)))
        d.text((c * (w + 10) + w // 2, r * (hh + 10) + 26), f'{chr(65 + r)}: ' + ('dnes' if v == 52 else f'{v / 52 * 100 - 100:+.0f} %'), fill='white', font=F, anchor='mm', stroke_width=3, stroke_fill='black')
im.save(out, quality=90)
