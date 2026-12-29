"""Zmenšené rámy pro kartu, kterou soupeř ukáže v ruce (PlayedCardSlot).

  python tools/mini_ramy.py   → app/src/main/res/drawable-nodpi/mini_frame_*.webp

Z rámu karty (card_frame_*) se vyřízne stuha a textové pole, takže ilustrace jde přes celou kartu,
a medailon ceny se zvětší, aby byl čitelný i na malé kartě (střed 18,5 % / 13,5 %, průměr 38 % šířky).
"""
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
RES = 'app/src/main/res/'
W, H = 800, 1195
for n in ('magic', 'attack', 'chaos', 'stones'):
    src = Image.open(f'{RES}drawable/card_frame_{n}.webp').convert('RGBA'); f = src.copy()
    # Boky v místě stuhy a hrotů: kus rámu z výšky ilustrace, svisle zrcadlený (navazuje na sebe)
    strip = src.crop((0, 330, W, 600)).transpose(Image.FLIP_TOP_BOTTOM)
    m = Image.new('L', strip.size, 255); ImageDraw.Draw(m).rectangle([0, 250, W, 270], fill=0); m = m.filter(ImageFilter.GaussianBlur(6))
    f.paste(strip, (0, 600), m)
    a = np.asarray(f).copy()
    a[600:870, 74:728, 3] = 0                                   # stuha pryč
    hole = Image.new('L', (W, H)); ImageDraw.Draw(hole).polygon([(74, 560), (728, 560), (728, 1060), (672, 1122), (130, 1122), (74, 1060)], fill=255)
    a[..., 3] = np.minimum(a[..., 3], 255 - np.asarray(hole))   # textové pole pryč
    f = Image.fromarray(a, 'RGBA')
    # Medailon 1,75×, se stínem na ilustraci
    c = src.crop((0, 0, 176, 210)); k = Image.new('L', c.size); ImageDraw.Draw(k).ellipse([-3, 4, 173, 180], fill=255)
    c.putalpha(Image.fromarray(np.minimum(np.asarray(c)[..., 3], np.asarray(k.filter(ImageFilter.GaussianBlur(1.5))))))
    c = c.resize((int(176 * 1.75), int(210 * 1.75)), Image.LANCZOS)
    sh = Image.new('RGBA', (W, H)); ImageDraw.Draw(sh).ellipse([-10, 0, 316, 330], fill=(0, 0, 0, 190))
    f = Image.alpha_composite(f, sh.filter(ImageFilter.GaussianBlur(12)))
    top = Image.new('RGBA', (W, H)); top.paste(c, (0, 0)); f = Image.alpha_composite(f, top)
    f.resize((264, 376), Image.LANCZOS).save(f'{RES}drawable-nodpi/mini_frame_{n}.webp', quality=92, method=6)
