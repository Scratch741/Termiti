"""Vzhled hradby podle životů: původní a dnešní hranice poškození a růst.  python tools/hradby_stavy.py <výstup.jpg>"""
import sys, os
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__))); _a, sys.argv = sys.argv, ['x', '-']
import hrady_usazeni as h
sys.argv = _a
from PIL import Image, ImageDraw, ImageFont
MAX = 40; HP = [40, 30, 20, 15, 12, 9, 6, 3, 0]; D = h.D
#        název, hranice stavů 0–3, nejmenší velikost, odkud roste
V = [('Dřív', (.37, .30, .15, 0), .70, .30), ('Ve hře', (.37, .25, .12, 0), .85, .37)]
F = lambda s: ImageFont.truetype('C:/Windows/Fonts/segoeuib.ttf', s)
cw, rh = 250, 330; W = ['wall_player5', 'wall_player6']; im = Image.new('RGB', (cw * len(HP), rh * len(V) * len(W)), (58, 52, 40)); d = ImageDraw.Draw(im)
for wi, w in enumerate(W):
    for r, (nm, lim, mn, gf) in enumerate(V):
        y0 = (wi * len(V) + r) * rh; d.rectangle((0, y0, im.width, y0 + rh - 4), fill=(66, 60, 46) if r else (48, 43, 35))
        for c, hp in enumerate(HP):
            f = hp / MAX; k = 4 if hp <= 0 else next((i for i, l in enumerate(lim) if f >= l), 4); z = mn + (1 - mn) * min(max((f - gf) / (1 - gf), 0), 1)
            s, gv = h.sprite(w, k, 52 * 1.45 * D * z, False); s = s.convert('RGBA'); im.paste(s, (round(c * cw + cw / 2 - s.width / 2), round(y0 + rh - 40 - gv * s.height)), s)
            d.text((c * cw + cw / 2, y0 + rh - 20), f'{hp}', fill=(255, 226, 168), font=F(26), anchor='mm')
        d.text((10, y0 + 6), nm, fill='white', font=F(28), stroke_width=2, stroke_fill='black')
im.save(sys.argv[1], quality=90)
