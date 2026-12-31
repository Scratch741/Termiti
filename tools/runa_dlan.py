"""Znamení v dlani hráče: runa raidó (ᚱ, cesta), všude stejná jako na pribeh_znameni. Namaluje ji do obrazu s čistou dlaní.
  python -X utf8 tools/runa_dlan.py <obraz> <výstup> <x> <y> <výška> <naklonění ve stupních>   (střed runy v pixelech, kladné = doprava)
  Vršek runy míří vždy k PRSTŮM: prsty nahoru = 0, prsty doprava = 90. Přepínač --smaz na konci nejdřív zamaluje starou svítící runu."""
import sys, math, random
from PIL import Image, ImageDraw, ImageFilter, ImageChops
src, out = sys.argv[1:3]; x, y, h, uhel = map(float, sys.argv[3:7]); K = 4
a = Image.open(src).convert('RGB')
if '--smaz' in sys.argv:
    import cv2, numpy as np
    n = np.array(a); r = int(h * .85); X, Y = int(x) - r, int(y) - r; v = n[Y:Y + 2 * r, X:X + 2 * r].copy(); j = v.min(2).astype(int)
    m = (j - cv2.medianBlur(v, max(3, int(h * .7) | 1)).min(2) > 18) & (v[..., 2].astype(int) > v[..., 0].astype(int) - 5) & (v[..., 2] > 125)
    m = cv2.dilate(m.astype(np.uint8) * 255, np.ones((3, 3), np.uint8), iterations=max(1, round(h / 16)))
    n[Y:Y + 2 * r, X:X + 2 * r] = cv2.inpaint(v, m, 3, cv2.INPAINT_TELEA); a = Image.fromarray(n)
W, H = a.size; rnd = random.Random(7); c, s = math.cos(math.radians(uhel)), math.sin(math.radians(uhel))
def bod(u, v): u *= h; v *= h; return x + u * c - v * s, y + u * s + v * c
TAHY = [((-.24, -.5), (-.24, .5)), ((-.24, -.47), (.28, -.22)), ((.28, -.22), (-.24, .06)), ((-.2, .03), (.3, .5))]
def vrstva(sirka):   # tahy štětcem: nestejně silné, k okrajům užší
    m = Image.new('L', (int(W), int(H)), 0); x0, y0, x1, y1 = int(x - h), int(y - h), int(x + h), int(y + h)
    t = Image.new('L', ((x1 - x0) * K, (y1 - y0) * K), 0); d = ImageDraw.Draw(t)
    for p, q in TAHY:
        (ax, ay), (bx, by) = bod(*p), bod(*q)
        for i in range(61):
            f = i / 60; r = sirka * h * (.75 + .25 * math.sin(math.pi * f)) * rnd.uniform(.85, 1.1) / 2; px, py = (ax + (bx - ax) * f - x0) * K, (ay + (by - ay) * f - y0) * K; d.ellipse([px - r * K, py - r * K, px + r * K, py + r * K], fill=255)
    m.paste(t.resize((x1 - x0, y1 - y0), Image.LANCZOS), (x0, y0)); return m
def sviti(img, maska, barva, sila): return ImageChops.screen(img, Image.composite(Image.new('RGB', a.size, tuple(int(v * sila) for v in barva)), Image.new('RGB', a.size), maska))
m = vrstva(.1)
a = sviti(a, m.filter(ImageFilter.GaussianBlur(h * .3)).point(lambda v: min(255, int(v * 2.2))), (120, 50, 230), .75)
a = sviti(a, m.filter(ImageFilter.GaussianBlur(h * .08)), (150, 80, 255), .9)
a = Image.composite(Image.new('RGB', a.size, (226, 196, 255)), a, vrstva(.085).point(lambda v: int(v * .92)))
a.save(out, **(dict(quality=90, method=6) if out.endswith('webp') else {})); print(out)
