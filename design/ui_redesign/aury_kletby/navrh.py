"""Návrh: aury a kletby zvlášť, každých max 3 na hráče. Podklad = snímek bojiště z telefonu (podklad.png).
Spouštět: python design/ui_redesign/aury_kletby/navrh.py (z kořene repa)."""
from PIL import Image, ImageDraw, ImageFont, ImageFilter
import math, os
SP = os.path.dirname(os.path.abspath(__file__))
R = os.path.join(SP, '..', '..', '..', 'app', 'src', 'main', 'res', 'drawable')
base = Image.open(os.path.join(SP, 'podklad.png')).convert('RGBA')
W, H = base.size
F = lambda s: ImageFont.truetype(r'C:\Windows\Fonts\georgiab.ttf', s)
FS = lambda s: ImageFont.truetype(r'C:\Windows\Fonts\seguisym.ttf', s)

# hráč: aury Kovárna, Svatyně, Lich(∞); kletby na něm Mor, Pijavice, Strážní věže
P_AURY = [('art_kovarna', 0xE07A2A, 2), ('art_svatyne', 0x5AA0FF, 3), ('art_lich', 0x8EC8FF, None)]
P_KLET = [('art_mor', 0x8FCB4A, 2), ('art_pijavice', 0xE0485A, 3), ('art_strazni_veze', 0xE07050, 1)]
# soupeř: aury Temný kodex(∞), Oltář světla; kletby Krvácení, Prokletí, Ochromení
O_AURY = [('art_temny_kodex', 0x5ADC82, None), ('art_oltar_svetla', 0xFFE6A0, 2)]
O_KLET = [('art_krvaceni', 0xC81E28, 1), ('art_prokleti', 0xB46EFF, 2), ('art_ochromeni', 0x6E9CFF, 1)]

def rgb(c, a=255): return ((c >> 16) & 255, (c >> 8) & 255, c & 255, a)

def badge(art, col, turns, d, curse):
    """Odznak: kruhový art; aura = zlatý dvojitý rám, kletba = fialový rám s trny a fialovou září."""
    pad = int(d * .28); S = d + 2 * pad; im = Image.new('RGBA', (S, S), (0, 0, 0, 0)); c = S / 2; r = d / 2
    glow = Image.new('RGBA', (S, S), (0, 0, 0, 0)); g = ImageDraw.Draw(glow)
    g.ellipse((c - r - 8, c - r - 8, c + r + 8, c + r + 8), fill=(150, 60, 230, 170) if curse else rgb(col, 110))
    im.alpha_composite(glow.filter(ImageFilter.GaussianBlur(9)))
    dr = ImageDraw.Draw(im)
    if curse:   # trny
        for i in range(10):
            a = i / 10 * 2 * math.pi - math.pi / 2; w = .2
            pts = [(c + math.cos(a) * (r + 13), c + math.sin(a) * (r + 13)),
                   (c + math.cos(a - w) * (r - 2), c + math.sin(a - w) * (r - 2)), (c + math.cos(a + w) * (r - 2), c + math.sin(a + w) * (r - 2))]
            dr.polygon(pts, fill=(58, 20, 78, 255), outline=(176, 110, 255, 255))
    dr.ellipse((c - r, c - r, c + r, c + r), fill=(18, 14, 20, 255))
    a = Image.open(os.path.join(R, art + '.png')).convert('RGBA').resize((int(d * .86), int(d * .86)), Image.LANCZOS)
    m = Image.new('L', a.size, 0); ImageDraw.Draw(m).ellipse((0, 0, a.size[0] - 1, a.size[1] - 1), fill=255)
    im.paste(a, (int(c - a.size[0] / 2), int(c - a.size[1] / 2)), m)
    if curse:
        dr.ellipse((c - r, c - r, c + r, c + r), outline=(150, 70, 230, 255), width=5)
        dr.ellipse((c - r + 6, c - r + 6, c + r - 6, c + r - 6), outline=rgb(col, 230), width=3)
    else:
        dr.ellipse((c - r, c - r, c + r, c + r), outline=(226, 190, 110, 255), width=5)
        dr.ellipse((c - r + 6, c - r + 6, c + r - 6, c + r - 6), outline=rgb(col, 230), width=3)
    b = d * .2; bx, by = c + r * .72, c + r * .72
    dr.ellipse((bx - b, by - b, bx + b, by + b), fill=(15, 12, 10, 255), outline=(176, 110, 255) if curse else (230, 200, 140), width=3)
    t = '∞' if turns is None else str(turns); f = FS(int(b * 1.35)) if turns is None else F(int(b * 1.25))
    tw = dr.textlength(t, font=f); bb = dr.textbbox((0, 0), t, font=f)
    dr.text((bx - tw / 2, by - (bb[1] + bb[3]) / 2), t, font=f, fill=(255, 245, 225))
    return im, pad

def ghost(im, x, y, d, curse):
    o = Image.new('RGBA', im.size, (0, 0, 0, 0)); dr = ImageDraw.Draw(o)
    dr.ellipse((x, y, x + d, y + d), fill=(0, 0, 0, 70), outline=(150, 90, 210, 120) if curse else (200, 170, 110, 120), width=3)
    im.alpha_composite(o)

def put(im, items, x, y, d, gap, curse, right=False, vertical=False, slots=3):
    """Položí odznaky od (x, y); right = řadí se zprava doleva (soupeř), vertical = sloupec."""
    for i in range(slots):
        step = i * (d + gap)
        px = x if vertical else (x - d - step if right else x + step)
        py = y + step if vertical else y
        if i < len(items):
            b, pad = badge(*items[i], d, curse); im.alpha_composite(b, (int(px - pad), int(py - pad)))
        else: ghost(im, px, py, d, curse)

def caption(im, title, sub):
    out = Image.new('RGBA', (W, H + 110), (16, 12, 10, 255)); out.alpha_composite(im)
    dr = ImageDraw.Draw(out); f = F(46); dr.text((40, H + 14), title, font=f, fill=(240, 215, 160))
    dr.text((40, H + 68), sub, font=F(28), fill=(205, 195, 175))
    return out

def tag(im, x, y, txt, curse, right=False):
    dr = ImageDraw.Draw(im); f = F(24); tw = dr.textlength(txt, font=f)
    if right: x -= tw
    dr.text((x, y), txt, font=f, fill=(196, 140, 255) if curse else (232, 200, 130), stroke_width=3, stroke_fill=(0, 0, 0))

D = 104
# A – dvě řady pod lištou: nahoře aury, pod nimi kletby
a = base.copy()
put(a, P_AURY, 300, 335, D, 14, False); put(a, P_KLET, 300, 465, D, 14, True)
put(a, O_AURY, 2045, 335, D, 14, False, right=True); put(a, O_KLET, 2045, 465, D, 14, True, right=True)
caption(a, 'A – Dvě řady', 'Pod lištou karet: nahoře tvé aury (zlatý rám), pod nimi kletby na tobě (fialový rám s trny). Prázdné místo = volný slot.').convert('RGB').save(os.path.join(SP, 'navrh_A_dve_rady.png'))

# B – jedna řada pod balíčkem: aury | kletby, menší odznaky
b = base.copy(); d2 = 88; x0 = 290; y0 = 392
put(b, P_AURY, x0, y0, d2, 10, False); sx = x0 + 3 * (d2 + 10) + 8
ImageDraw.Draw(b).line((sx, y0 + 6, sx, y0 + d2 - 6), fill=(200, 170, 110), width=3)
put(b, P_KLET, sx + 18, y0, d2, 10, True)
x1 = 2050; put(b, O_AURY, x1, y0, d2, 10, False, right=True); sx = x1 - 3 * (d2 + 10) - 8
ImageDraw.Draw(b).line((sx, y0 + 6, sx, y0 + d2 - 6), fill=(200, 170, 110), width=3)
put(b, O_KLET, sx - 18, y0, d2, 10, True, right=True)
caption(b, 'B – Jedna řada s předělem', 'Šest menších odznaků v řadě: aury vně, kletby blíž ke středu. Nejméně zabere na výšku, ale řada je dlouhá.').convert('RGB').save(os.path.join(SP, 'navrh_B_jedna_rada.png'))

# C – aury pod lištou jako dnes, kletby jako sloupec u hradu (mezi hradem a hradbou), s fialovým oparem
c = base.copy(); d3 = 92
haze = Image.new('RGBA', c.size, (0, 0, 0, 0)); hd = ImageDraw.Draw(haze)
for cx in (432, 1912): hd.ellipse((cx - 95, 430, cx + 95, 820), fill=(120, 40, 190, 70))
c.alpha_composite(haze.filter(ImageFilter.GaussianBlur(40)))
put(c, P_AURY, 300, 335, D, 14, False); put(c, P_KLET, 432 - d3 / 2, 470, d3, 14, True, vertical=True)
put(c, O_AURY, 2045, 335, D, 14, False, right=True); put(c, O_KLET, 1912 - d3 / 2, 470, d3, 14, True, vertical=True)
caption(c, 'C – Kletby visí na hradu', 'Aury zůstávají pod lištou jako dnes, kletby jsou sloupec mezi hradem a hradbou ve fialovém oparu – je vidět, koho tíží.').convert('RGB').save(os.path.join(SP, 'navrh_C_u_hradu.png'))

# přehled
ims = [Image.open(os.path.join(SP, n)) for n in ('navrh_A_dve_rady.png', 'navrh_B_jedna_rada.png', 'navrh_C_u_hradu.png')]
w, h = ims[0].size[0] // 2, ims[0].size[1] // 2; o = Image.new('RGB', (w, h * 3 + 20), (16, 12, 10))
for i, x in enumerate(ims): o.paste(x.resize((w, h), Image.LANCZOS), (0, i * (h + 10)))
o.save(os.path.join(SP, 'prehled.png'))
print('ok')
