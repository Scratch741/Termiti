"""Pomocná mřížka pro výběr míst praporů: holý hrad (bez praporů), oříznutý a zvětšený, jemná mřížka 0.01.
  python tools/castle_banners_grid.py <výstupní_složka> [prapor] – s praporem včetně praporů z castle_banners.json"""
import json, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import castle_damage as cd
import castle_banners as cb
from PIL import Image, ImageDraw, ImageFont
A = cb.A
B = Image.open(f'app/src/main/res/drawable-nodpi/arena_{sys.argv[2]}.webp').convert('RGBA') if len(sys.argv) > 2 else None
out = sys.argv[1]; os.makedirs(out, exist_ok=True)
F = ImageFont.truetype('arial.ttf', 15)
for i in A:
    im, _ = cd.canvas(f'{cd.D}/{i}.png')
    x0, y0, x1, y1 = im.getbbox()
    if B: cb.compose(im, A[i], B)
    S = 1000 / (y1 - y0)
    g = Image.new('RGBA', im.size, (95, 95, 95, 255)); g.alpha_composite(im)
    c = g.crop((x0 - 10, y0 - 10, x1 + 10, y1 + 10)).resize((round((x1 - x0 + 20) * S), round((y1 - y0 + 20) * S)), Image.LANCZOS)
    d = ImageDraw.Draw(c)
    def X(u): return (u * 768 - x0 + 10) * S
    def Y(v): return (v * 768 - y0 + 10) * S
    for q in range(101):
        u = q / 100; major = q % 5 == 0
        if 0 <= X(u) <= c.width:
            d.line([(X(u), 0), (X(u), c.height)], fill=(255, 255, 0, 255) if q % 10 == 0 else ((200, 200, 0, 160) if major else (120, 120, 60, 90)))
            if major: d.text((X(u) + 2, 2), f'{u:.2f}', fill='yellow', font=F)
        if 0 <= Y(u) <= c.height:
            d.line([(0, Y(u)), (c.width, Y(u))], fill=(0, 255, 255, 255) if q % 10 == 0 else ((0, 200, 200, 160) if major else (60, 120, 120, 90)))
            if major: d.text((2, Y(u) + 2), f'{u:.2f}', fill='cyan', font=F)
    c.convert('RGB').save(f'{out}/{i}.jpg', quality=85); print(i, c.size)
