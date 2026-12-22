"""Textury podsvícení karet a kroužků aur/kleteb (varianty B a C z tools/ohraniceni_nahled.py).

  python tools/ohraniceni_textury.py   → app/src/main/res/drawable-nodpi/

card_glow       bílá nerovná záře zpod karty; barvu dává aplikace (Modifier.cardGlow). Okraj = 16 % šířky karty.
card_glow_core  úzké světlé jádro záře u hrany karty
ring_aura       kovaný kroužek aury (barevný kamínek kreslí aplikace)
ring_curse      kovaný kroužek kletby s nepravidelnými hroty
ring_curse_glow fialové praskliny v kovu (pulzují)
"""
import math
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
OUT = 'app/src/main/res/drawable-nodpi/'
rng = np.random.default_rng(3)

def noise(w, h, z):
    n = Image.fromarray((rng.random((max(2, h // z), max(2, w // z))) * 255).astype('uint8')).resize((w, h), Image.BICUBIC)
    return np.asarray(n) / 255.
def save(name, rgb, a):
    im = np.dstack([np.broadcast_to(rgb, a.shape + (3,)), a[..., None]])
    Image.fromarray((np.clip(im, 0, 1) * 255).astype('uint8'), 'RGBA').save(OUT + name + '.webp', lossless=True, exact=True); print(name, a.shape[::-1])

# ── Záře karty: karta 200×280 px, okraj 32 px ──
CW, CH, M = 200, 280, 32; w, h = CW + 2 * M, CH + 2 * M
def rr(grow, blur):
    k = Image.new('L', (w * 2, h * 2)); g = M - grow
    ImageDraw.Draw(k).rounded_rectangle([g * 2, g * 2, (w - g) * 2 - 1, (h - g) * 2 - 1], 20, fill=255)
    return np.asarray(k.resize((w, h), Image.LANCZOS).filter(ImageFilter.GaussianBlur(blur))) / 255.
n = .45 + .9 * noise(w, h, 24) * (.7 + .5 * noise(w, h, 7))
y, x = np.mgrid[0:h, 0:w]; edge = np.minimum.reduce([x, y, w - 1 - x, h - 1 - y]) / 10.       # u okraje textury do nuly
fade = np.clip(edge, 0, 1)
save('card_glow', np.ones(3), rr(4, 10) * n * np.linspace(.65, 1.25, h)[:, None] * 1.15 * fade)
save('card_glow_core', np.ones(3), rr(1, 3) * n * .5 * fade)

# ── Kroužky: poloměr odznaku 116 px, textura 340 px (= 58,6 dp při poloměru 20 dp) ──
S, R = 340, 116
y, x = np.mgrid[0:S, 0:S]; dx, dy = x - S / 2 + .5, y - S / 2 + .5; r = np.hypot(dx, dy); an = np.arctan2(dy, dx)
disc = lambda q: np.clip(q - r + .5, 0, 1)
def metal(m, base):
    soft = np.asarray(Image.fromarray((m * 255).astype('uint8')).filter(ImageFilter.GaussianBlur(3.2))) / 255.; gy, gx = np.gradient(soft)
    lit = np.clip(.5 + (gx * .6 + gy) * 6.4, 0, 1); v = (.35 + .95 * lit) * (.6 + .75 * (noise(S, S, 6) * .6 + noise(S, S, 28) * .4))
    return np.clip(np.array(base) / 255. * v[..., None], 0, 1)
spike = np.zeros_like(r)
for i in range(9):
    t = i / 9 * 2 * math.pi - math.pi / 2 + rng.uniform(-.09, .09); L = rng.uniform(22, 38); d = np.abs((an - t + math.pi) % (2 * math.pi) - math.pi)
    spike = np.maximum(spike, np.clip(R + L * (1 - d / .17) - r + .5, 0, 1) * (d < .17))
for name, sp, base in (('ring_aura', 0, (120, 100, 78)), ('ring_curse', spike, (96, 86, 98))):
    ring = np.clip(np.maximum(disc(R + 2), sp) - disc(R - 18), 0, 1)
    shade = np.maximum(.5 * np.clip((R + 32 - r) / 28, 0, 1) * (r > R - 18), .6 * np.clip((r - R * .6) / (R * .3), 0, 1) * disc(R - 16))   # stín pod a uvnitř
    a = ring + shade * (1 - ring); save(name, metal(ring, base) * (ring / np.maximum(a, 1e-6))[..., None], a)
    if name == 'ring_curse':
        cr = np.clip(1 - np.abs(noise(S, S, 26) - .5) * 26, 0, 1) * ring * .8; save('ring_curse_glow', np.array((190, 90, 255)) / 255., cr)
