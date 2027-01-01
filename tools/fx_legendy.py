"""Sprity animací Kamene mudrců a Posledního svého rodu: ořez, zmenšení, rozdělení kamene na misku a krystal.
Zdroj: ~/Pictures/Generated/fx_legendy/*_cut.png (comfy_edit z obrázků karet + comfy_remove_bg)."""
import os, numpy as np
from PIL import Image, ImageDraw, ImageFilter
G = os.path.expanduser('~/Pictures/Generated/fx_legendy/'); R = 'app/src/main/res/drawable-nodpi/'
def orez(im):
    a = np.asarray(im)[..., 3] > 24; y = np.where(a.any(1))[0]; x = np.where(a.any(0))[0]
    return im.crop((x[0], y[0], x[-1] + 1, y[-1] + 1))
def lem(im, r=3):
    """Světlý lem po šedém pozadí: krajní pixely dostanou barvu z vnitřku postavy."""
    a = np.asarray(im).astype(float); u = np.asarray(Image.fromarray((a[..., 3] > 250).astype('uint8') * 255).filter(ImageFilter.MinFilter(2 * r + 1))) / 255.0
    b = lambda x: np.asarray(Image.fromarray(np.clip(x, 0, 255).astype('uint8')).filter(ImageFilter.GaussianBlur(5))).astype(float)
    w = b(u * 255) / 255; c = np.stack([b(a[..., i] * u) for i in range(3)], -1) / np.maximum(w, .02)[..., None]
    sat = a[..., :3].max(-1) - a[..., :3].min(-1); kraj = (u < .5) & (w > .03) & (sat < 60) & (a[..., :3].mean(-1) > 90)
    a[..., :3] = np.where(kraj[..., None], c, a[..., :3]); a[..., 3] = np.where((u < .5) & (w <= .03) & (sat < 60) & (a[..., :3].mean(-1) > 120), 0, a[..., 3])
    return Image.fromarray(a.astype('uint8'))
def uloz(im, n, h):
    im = im.resize((round(im.width * h / im.height), h), Image.LANCZOS); im.save(f'{R}fx_{n}.webp', quality=88, method=6, alpha_quality=95); print(n, im.size)
for n, h in (('dedic_a', 560), ('dedic_b', 330), ('predek', 420)):
    im = orez(Image.open(f'{G}{n}_cut.png').convert('RGBA'))
    if n != 'predek':      # čepel je šedá schválně, lem se čistí jen vlevo od ní
        x = int(im.width * (.66 if n == 'dedic_a' else .76)); im.paste(lem(im).crop((0, 0, x, im.height)), (0, 0))
        if n == 'dedic_a': o = orez(Image.open(f'{G}{n}_cut.png').convert('RGBA')); im.paste(o.crop((0, 0, im.width, int(im.height * .36))), (0, 0))
    uloz(im, n, h)
im = Image.open(G + 'kamen_cut.png').convert('RGBA'); k = im.width / 768
# obrys krystalu; dole ho ukrajuje přední hrana misky
pts = [(382, 114), (440, 156), (478, 190), (499, 272), (484, 340), (464, 384), (456, 432), (430, 438), (386, 441), (345, 438), (318, 430), (298, 378), (286, 340), (268, 272), (302, 196), (334, 156)]
m = Image.new('L', im.size, 0); ImageDraw.Draw(m).polygon([(x * k, y * k) for x, y in pts], fill=255); m = m.filter(ImageFilter.GaussianBlur(1.2 * k))
a = np.asarray(im).astype(float); mm = np.asarray(m) / 255.0
kr = a.copy(); kr[..., 3] *= mm
mi = a.copy(); yy = np.arange(im.height)[:, None] / k; xx = np.arange(im.width)[None] / k
uvnitr = ((xx - 387) / 112) ** 2 + ((yy - 402) / 37) ** 2 < 1      # vnitřek misky pod krystalem
mi[..., :3] = np.where((uvnitr & (mm > .02))[..., None], [46, 16, 8], mi[..., :3]); mi[..., 3] = np.where(uvnitr, mi[..., 3], mi[..., 3] * (1 - mm))
mi[..., 3] = np.where((yy < 366) | ((yy < 400) & (((xx - 387) / 131) ** 2 + ((yy - 402) / 40) ** 2 > 1)), 0, mi[..., 3])
mi = Image.fromarray(mi.astype('uint8')); kr = Image.fromarray(kr.astype('uint8'))
b = orez(im); x0, y0 = [np.where((np.asarray(im)[..., 3] > 24).any(i))[0][0] for i in (0, 1)]
box = (x0, y0, x0 + b.width, y0 + b.height)
uloz(mi.crop(box), 'kamen_miska', 420); uloz(kr.crop(box), 'kamen_krystal', 420)   # stejné plátno → kreslí se přes sebe
