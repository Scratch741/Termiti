"""Náhled variant ohraničení karet a odznaků aur/kleteb (design/ohraniceni). Karty se vystřihnou ze snímku Tvorby balíčku.
   python tools/ohraniceni_nahled.py <snímek 2340x1080 z Tvorby balíčku>"""
import sys, math
import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont
RES = 'app/src/main/res/drawable-nodpi/'
rng = np.random.default_rng(3)
shot = Image.open(sys.argv[1]).convert('RGB')
CARDS = [(706, 142), (402, 142), (402, 542), (706, 542)]          # levý horní roh karet na snímku
CW, CH, M = 283, 394, 46
F = lambda s: ImageFont.truetype('C:/Windows/Fonts/georgiab.ttf', s)

def noise(w, h, z):
    n = Image.fromarray((rng.random((max(2, h // z), max(2, w // z))) * 255).astype('uint8')).resize((w, h), Image.BICUBIC)
    return np.asarray(n) / 255.
def rr(w, h, m, r, grow=0):
    k = Image.new('L', (w * 2, h * 2)); ImageDraw.Draw(k).rounded_rectangle([(m - grow) * 2, (m - grow) * 2, (w - m + grow) * 2 - 1, (h - m + grow) * 2 - 1], r * 2, fill=255)
    return k.resize((w, h), Image.LANCZOS)
def arr(i): return np.asarray(i).astype(float) / 255.
def mix(b, c, a): a = np.clip(a, 0, 1)[..., None]; return b * (1 - a) + np.array(c) / 255. * a
def scr(b, c, a): a = np.clip(a, 0, 1)[..., None]; return 1 - (1 - b) * (1 - np.array(c) / 255. * a)
def metal(mask, base, w, h, z=3):
    """Kovový proužek: osvětlení shora podle sklonu hrany + nerovnosti."""
    soft = arr(mask.filter(ImageFilter.GaussianBlur(1.6))); gy, gx = np.gradient(soft)
    lit = np.clip(.5 + (gx * .6 + gy) * 3.2, 0, 1); n = noise(w, h, z) * .6 + noise(w, h, 14) * .4
    v = (.35 + .95 * lit) * (.6 + .75 * n)
    return np.clip(np.array(base) / 255. * v[..., None], 0, 1)

GOLD, YEL, GRN = (212, 168, 67), (255, 214, 40), (77, 184, 110)
def card(img, bg, var, st):
    w, h = CW + 2 * M, CH + 2 * M; b = arr(bg); full = rr(w, h, M, 14); fa = arr(full)
    col = [None, (214, 160, 84), (255, 140, 52), (120, 190, 110)][st]
    if st and var in (2, 4):                                      # světlo zpod karty
        big = rr(w, h, M, 14, 5).filter(ImageFilter.GaussianBlur(15 if var == 2 else 11)); n = .45 + .9 * noise(w, h, 34) * (.7 + .5 * noise(w, h, 9))
        yy = np.linspace(.65, 1.25, h)[:, None]; b = scr(b, col, arr(big) * n * yy * (1.15 if var == 2 else .8))
        b = scr(b, (255, 236, 200), arr(rr(w, h, M, 14, 1).filter(ImageFilter.GaussianBlur(4))) * n * .5)
    else: b = b * (1 - .55 * arr(rr(w, h, M, 14, 4).filter(ImageFilter.GaussianBlur(8)))[..., None])
    c = np.zeros((h, w, 3)); c[M:M + CH, M:M + CW] = arr(img)
    if st == 0 and var: g = c.mean(2, keepdims=True); c = (g * .35 + c * .65) * .68
    if st and var in (3, 4):                                      # rozžhavený vlastní rám
        inner = arr(rr(w, h, M + 25, 10).filter(ImageFilter.GaussianBlur(5))); ring = np.clip(1 - inner, 0, 1)
        lum = c.mean(2); det = np.clip((lum - .1) * 3.2, 0, 1); n = .55 + .7 * noise(w, h, 40)
        c = scr(c, col, ring * det * n * 1.15); c = scr(c, (255, 232, 190), ring * np.clip((lum - .3) * 2.6, 0, 1) * n * .7); c = scr(c, col, ring * .13)
    b = b * (1 - fa[..., None]) + c * fa[..., None]
    if st and var == 0:
        o = np.clip(fa - arr(rr(w, h, M + 4, 11)), 0, 1); b = mix(b, [0, GOLD, YEL, GRN][st], o)
    if st and var == 1:                                           # kovaný proužek
        out = rr(w, h, M, 15, 4); o = np.clip(arr(out) - arr(rr(w, h, M + 4, 11)), 0, 1); mk = Image.fromarray((o * 255).astype('uint8'))
        b = b * (1 - .8 * np.clip(arr(rr(w, h, M, 16, 6)) - fa, 0, 1)[..., None])
        base = [0, (190, 142, 78), (255, 186, 92), (112, 168, 128)][st]; b = b * (1 - o[..., None]) + metal(mk, base, w, h) * o[..., None]
    return Image.fromarray((np.clip(b, 0, 1) * 255).astype('uint8'))

BADGE = [('art_kovarna', (255, 140, 60), 0), ('art_svatyne', (90, 160, 255), 0), ('art_mor', (110, 200, 70), 1), ('art_krvaceni', (220, 50, 60), 1)]
def badge(name, col, curse, var, bg):
    S = 170; b = arr(bg.resize((S, S))); y, x = np.mgrid[0:S, 0:S]; dx, dy = x - S / 2 + .5, y - S / 2 + .5; r = np.hypot(dx, dy); an = np.arctan2(dy, dx); R = 58
    disc = lambda q: np.clip(q - r + .5, 0, 1)
    b = b * (1 - .5 * np.clip((R + 16 - r) / 14, 0, 1)[..., None])
    a = Image.open(RES + name + ('.webp')).convert('RGB') if __import__('os').path.exists(RES.replace('-nodpi','') + name + '.webp') else Image.open(RES.replace('-nodpi','') + name + '.webp').convert('RGB')
    q = int(R * 1.72); a = a.resize((q, q), Image.LANCZOS); art = np.zeros((S, S, 3)); o = (S - q) // 2; art[o:o + q, o:o + q] = arr(a)
    if var == 0:
        if curse:
            b = mix(b, (140, 60, 230), .3 * disc(R + 14)); I = Image.fromarray((b * 255).astype('uint8')); d = ImageDraw.Draw(I)
            for i in range(10):
                t = i / 10 * 2 * math.pi - math.pi / 2; P = [(S / 2 + math.cos(t + e) * (R + g), S / 2 + math.sin(t + e) * (R + g)) for e, g in ((0, 14), (-.2, -3), (.2, -3))]; d.polygon(P, fill=(58, 20, 78), outline=(176, 110, 255))
            b = arr(I)
        b = mix(b, (18, 14, 20), disc(R)); b = mix(b, col, disc(R) - disc(R - 7.5)); 
        if curse: b = mix(b, (150, 70, 230), disc(R) - disc(R - 4.5))
        k = disc(R * .86)[..., None]; b = b * (1 - k) + art * k
    else:
        spike = np.zeros_like(r)
        if curse:                                                 # nepravidelné kované hroty
            for i in range(9):
                t = i / 9 * 2 * math.pi - math.pi / 2 + rng.uniform(-.09, .09); L = rng.uniform(11, 19); dd = np.abs((an - t + math.pi) % (2 * math.pi) - math.pi)
                spike = np.maximum(spike, np.clip((R + L * (1 - dd / .17) - r) * 1.0 + .5, 0, 1) * (dd < .17))
        ring = np.clip(np.maximum(disc(R + 1), spike) - disc(R - 9), 0, 1); mk = Image.fromarray((ring * 255).astype('uint8'))
        base = (96, 86, 98) if curse else (186, 138, 78)
        if var in (2, 3) and not curse: base = (120, 100, 78)
        k = disc(R - 7)[..., None]; b = b * (1 - k) + art * k
        if var in (2, 4): b = scr(b, col, np.clip((r - R * .42) / (R * .46), 0, 1) ** 2 * disc(R - 8) * (.55 + .5 * np.clip(dy / R, -1, 1)) * .95)
        else: b = b * (1 - (.6 * np.clip((r - R * .6) / (R * .3), 0, 1) * disc(R - 8))[..., None])
        b = b * (1 - ring[..., None]) + metal(mk, base, S, S) * ring[..., None]
        if var == 3:                                              # barva jen v prasklinách kovu / v drahokamu
            if curse:
                cr = np.abs(noise(S, S, 13) - .5); b = scr(b, (190, 90, 255), np.clip(1 - cr * 16, 0, 1) * ring * 1.2)
            else:
                g = np.hypot(dx, dy + R - 3); b = mix(b, (30, 22, 18), np.clip(11 - g, 0, 1)); b = mix(b, tuple(int(v * .8) for v in col), np.clip(8.5 - g, 0, 1)); b = scr(b, (255, 255, 255), np.clip(1 - np.hypot(dx + 2.5, dy + R) / 4, 0, 1))
        if var == 4 and curse: b = scr(b, (150, 70, 230), np.clip(1 - np.abs(r - R - 6) / 16, 0, 1) * .22)
    I = Image.fromarray((np.clip(b, 0, 1) * 255).astype('uint8')); d = ImageDraw.Draw(I); cx = cy = S / 2 + 42
    d.ellipse([cx - 25, cy - 25, cx + 25, cy + 25], fill=(15, 12, 10), outline=(230, 200, 140) if var == 0 else (150, 112, 66), width=3); d.text((cx, cy), '3', font=F(32), fill=(255, 240, 200), anchor='mm'); return I

NAMES = [('TEĎ', 'plochá čára, syté barvy'), ('A  Kovaný proužek', 'bronz se světlem a nerovnostmi'), ('B  Světlo zpod karty', 'žádná čára, jen teplá záře'), ('C  Rozžhavený rám', 'rozsvítí se kresba rámu karty'), ('D  Rám + slabé světlo', 'B a C dohromady')]
cw, ch = CW + 2 * M, CH + 2 * M; W = 360 + 4 * cw + 2 * 190 + 30; rows = []
scene = Image.open(RES + 'castle_background_goblin.webp' if __import__('os').path.exists(RES + 'castle_background_goblin.webp') else RES + 'castle_background_goblin.png').convert('RGB')
sw, sh = scene.size; scene = scene.crop((0, int(sh * .5), sw, sh)).resize((W, ch), Image.LANCZOS).point(lambda v: int(v * .62))
S = Image.new('RGB', (W, 70 + 5 * ch), (16, 13, 12)); d = ImageDraw.Draw(S)
for i, t in enumerate(('nehratelná', 'hratelná', 'hratelná s Combo', 'splněná podmínka')): d.text((360 + i * cw + cw / 2, 38), t, font=F(27), fill=(222, 196, 146), anchor='mm')
d.text((360 + 4 * cw + 190, 38), 'aury a kletby', font=F(27), fill=(222, 196, 146), anchor='mm')
for v, (n, s) in enumerate(NAMES):
    y = 70 + v * ch; S.paste(scene, (0, y)); d.rectangle([0, y, 350, y + ch], fill=(16, 13, 12)); d.text((20, y + ch / 2 - 22), n, font=F(29), fill=(240, 214, 160), anchor='lm'); d.text((20, y + ch / 2 + 20), s, font=F(19), fill=(170, 150, 120), anchor='lm')
    for i, (cx, cy) in enumerate(CARDS):
        X = 360 + i * cw; S.paste(card(shot.crop((cx, cy, cx + CW, cy + CH)), scene.crop((X, 0, X + cw, ch)), v, i), (X, y))
    for i, (a, c, k) in enumerate(BADGE):
        X = 360 + 4 * cw + 10 + (i % 2) * 190; Y = 60 + (i // 2) * 190; S.paste(badge(a, c, k, v, scene.crop((X, Y, X + 170, Y + 170))), (X, y + Y))
S.save('design/ohraniceni/prehled.png'); print(S.size)
