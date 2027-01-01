"""Vír na dlaždici Super náhodný (VortexArt.kt): ze dvou namalovaných vírů na černé udělá průhledné vrstvy mod_vir_a/b, ze scény mod_vir_scena.
python tools/mod_vir.py <vír a.png> <vír b.png> <scéna.png>   Zadání obrazů: tools/art_batches/mod_vir.json"""
import sys
import numpy as np, cv2
from PIL import Image
R = 'app/src/main/res/drawable-nodpi/'; N = 640
ss = lambda v, lo, hi: (lambda t: t * t * (3 - 2 * t))(np.clip((v - lo) / (hi - lo), 0, 1))
for k, p in zip('ab', sys.argv[1:3]):
    a = np.asarray(Image.open(p).convert('RGB').resize((N, N), Image.LANCZOS)).astype(np.float32) / 255
    y, x = np.mgrid[:N, :N].astype(np.float32); r = np.hypot(x - N / 2 + .5, y - N / 2 + .5) / (N / 2)
    a = np.clip(a * 1.5, 0, 1) ** .88   # na dlaždici musí svítit, malba je tmavá
    al = ss(cv2.GaussianBlur(a.max(2), (0, 0), 1), .05, .55)
    al = np.maximum(al, .92 * (1 - ss(r, .30, .75)))   # kolem černého středu není vidět skrz
    al *= 1 - ss(r, .84, .99)
    c = np.clip(a / np.maximum(al, .25)[..., None], 0, 1) * (al[..., None] > 0); c = np.where((r < .4)[..., None], a, c)
    Image.fromarray((np.dstack([c, al]) * 255).round().astype(np.uint8)).save(R + f'mod_vir_{k}.webp', quality=88, method=6)
# scéna: plošina výš, ať není celá pod názvem módu; dole dojde do tmy
s = Image.open(sys.argv[3]).convert('RGB').resize((640, 985), Image.LANCZOS); o = Image.new('RGB', (640, 985), (8, 7, 10)); o.paste(s, (0, -140))
v = np.asarray(o).astype(np.float32); m = ss(np.arange(985), 720, 845)[:, None, None]; v = v * (1 - m) + np.array([8, 7, 10]) * m
Image.fromarray(v.round().astype(np.uint8)).save(R + 'mod_vir_scena.webp', quality=86, method=6)
