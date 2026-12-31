"""Posune znak praporu níž, aby ho nezakrýval portrét se jmenovkou (kryjí horních 21 % praporu).
Látka nad znakem se natáhne, pod ním se stlačí, znak sám se nedeformuje.
Údaje jsou v jednotkách výšky 360: (vršek znaku, spodek znaku, hrot výřezu). Bere obrázky z revize REV."""
import io, subprocess, sys
import numpy as np
from PIL import Image
REV = '1ba3c8d'
TOP, GAP, ROD = 95, 13, 20
B = dict(eye=(57,152,248), raven=(55,163,205), lion=(51,177,232), stag=(56,190,230), serpent=(53,191,230),
         kraken=(52,185,230), rose=(53,161,223), sun=(53,161,219), wolf=(81,172,208))
for n, (t, b, v) in B.items():
    p = f'app/src/main/res/drawable-nodpi/arena_banner_{n}.webp'
    im = Image.open(io.BytesIO(subprocess.check_output(['git', 'show', f'{REV}:{p}']))).convert('RGBA')
    a = np.asarray(im).astype(float); h = a.shape[0]; s = h / 360
    d = TOP - t; v2 = max(v, b + d + GAP)
    y = np.interp(np.arange(h), np.array([0, ROD, t - 2 + d, b + 2 + d, v2, 360]) * s, np.array([0, ROD, t - 2, b + 2, v, 360]) * s)
    al = a[..., 3:] / 255; pm = np.concatenate([a[..., :3] * al, a[..., 3:]], 2)
    i = np.clip(np.floor(y).astype(int), 0, h - 1); j = np.minimum(i + 1, h - 1); f = (y - i)[:, None, None].clip(0, 1)
    o = pm[i] * (1 - f) + pm[j] * f
    o[..., :3] /= np.maximum(o[..., 3:] / 255, 1e-3)
    Image.fromarray(o.round().clip(0, 255).astype('uint8'), 'RGBA').save(p, lossless=True)
