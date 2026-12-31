"""Textury mlhy na mapě kampaně: mapa_mlha.webp (bezešvé mraky) a mapa_dira.webp (roztřepená díra). python tools/mapa_mlha.py <složka>"""
import sys
import numpy as np
from PIL import Image
r = np.random.default_rng(4)
def sum_(w, h, p=1.9):
    """Šum 1/f přes Fourierovu řadu: navazuje sám na sebe."""
    fx = np.fft.fftfreq(w) * w; fy = np.fft.fftfreq(h) * h * (w / h) * 1.0
    f = np.hypot(fx[None], fy[:, None]); f[0, 0] = 1
    a = np.fft.ifft2(np.fft.fft2(r.standard_normal((h, w))) / np.maximum(f, 2.2) ** p).real
    a = (a - a.mean()) / a.std(); return np.clip(a * .22 + .5, 0, 1)
W, H = 1024, 512
n, n2 = sum_(W, H), sum_(W, H, 1.6)
v = np.clip(.62 * n + .38 * n2, 0, 1)
hrana = np.clip(.5 + (np.roll(v, -5, 0) - np.roll(v, 5, 0)) * 7, 0, 1)     # světlo shora na chuchvalcích
c = np.array([20, 27, 34]) + v[..., None] ** 1.5 * np.array([72, 82, 92]) + (hrana[..., None] - .5) * np.array([20, 22, 23])
Image.fromarray(c.clip(0, 255).astype('uint8')).save(sys.argv[1] + '/mapa_mlha.webp', quality=82)
N = 256; y, x = np.mgrid[0:N, 0:N] / (N - 1) * 2 - 1; d = np.hypot(x, y)
m = sum_(N, N, 2.6) - .5; m2 = sum_(N, N, 2.0) - .5
a = np.clip((.86 + m * .42 + m2 * .16 - d) / .62, 0, 1); a = a * a * (3 - 2 * a) * np.clip((1 - d) / .25, 0, 1)
Image.fromarray(np.dstack([np.full((N, N, 3), 255), a * 255]).astype('uint8'), 'RGBA').save(sys.argv[1] + '/mapa_dira.webp', quality=85)
