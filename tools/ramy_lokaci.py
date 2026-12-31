"""Rámy karet lokací kampaně přebarvené z rámů karet: Gehenna temně fialová (z magie), Temná citadela černá ocel s rudými
drahokamy (z kamene a útoku). Spouštět z kořene repa: python tools/ramy_lokaci.py"""
import numpy as np
from PIL import Image
D = 'app/src/main/res/drawable-nodpi/card_frame_%s.webp'
m = Image.open(D % 'magic').convert('RGBA'); h = np.asarray(m.convert('RGB').convert('HSV')).astype(float).copy()
h[..., 0] = np.where(h[..., 1] > 40, (h[..., 0] + 44) % 256, h[..., 0]); h[..., 1] *= .82; h[..., 2] *= .80
g = Image.fromarray(np.clip(h, 0, 255).astype('uint8'), 'HSV').convert('RGB'); g.putalpha(m.getchannel('A')); g.save(D % 'gehenna', lossless=True)

kamen, utok = (np.asarray(Image.open(D % n).convert('RGBA')).astype(float).copy() for n in ('stones', 'attack'))
v = kamen[..., :3].mean(2, keepdims=True) / 255; kamen[..., :3] = np.clip(255 * v ** 1.25 * .62 * np.array([1.03, .98, 1.0]), 0, 255)
yy, xx = np.mgrid[0:kamen.shape[0], 0:kamen.shape[1]]; k = np.zeros(xx.shape)
for x, y, r in ((84, 90, 70), (400, 48, 42), (62, 1135, 55), (738, 1135, 55)): k = np.maximum(k, np.clip((r - np.hypot(xx - x, yy - y)) / 12, 0, 1))   # drahokamy
k = (k * np.clip((utok[..., :3].max(2) - utok[..., :3].min(2) - 40) / 60, 0, 1))[..., None]
kamen[..., :3] = kamen[..., :3] * (1 - k) + utok[..., :3] * .78 * k; Image.fromarray(kamen.astype('uint8'), 'RGBA').save(D % 'citadel', lossless=True)
