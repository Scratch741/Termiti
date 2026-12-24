"""Plynulé animace postav pro efekty karet: z několika namalovaných póz dopočítá mezisnímky.

Pózy se malují přes comfy_edit (Qwen Image Edit) na světlém jednolitém pozadí. Každé se ručně zadají klouby
(úsečky), obrázky se podle nich ohnou (Beier–Neely) a uprostřed přechodu se rychle prolnou, takže se končetiny
opravdu hýbou. Výstup: assets/fx/<jméno>/NN.webp + frames.txt (čte ho FxFrames v BattleFx.kt).
Použití viz fx_demon.py a fx_mag.py.
"""
import os
from concurrent.futures import ThreadPoolExecutor
import cv2
import numpy as np
from PIL import Image, ImageFilter
G = os.path.expanduser('~/Pictures/Generated/fx/')
OUT = 'app/src/main/assets/fx/'

def vyrez(path, thr=.07, gain=2.3):
    """Odečte světlé jednolité pozadí podle barvy; vrací původní RGB, předem násobené RGBA."""
    im = np.asarray(Image.open(path).convert('RGB')).astype(float)
    bg = np.median(np.concatenate([im[:12].reshape(-1, 3), im[:, :12].reshape(-1, 3), im[:, -12:].reshape(-1, 3)]), 0)
    d = ((bg - im) / bg).max(2); a = np.clip((d - thr) * gain, 0, 1)
    fg = np.clip((im - bg * (1 - a[..., None])) / np.maximum(a[..., None], .02), 0, 255)
    m = Image.fromarray((a * 255).astype('uint8')); so = np.asarray(m.filter(ImageFilter.MaxFilter(3)).filter(ImageFilter.MinFilter(5))) / 255.
    a = np.maximum(a, np.where(so > .9, so, 0)); a[np.asarray(m.filter(ImageFilter.BoxBlur(6))) < 10] = 0
    return im, np.dstack([fg * a[..., None], a * 255]).astype('float32')

def usad(p, bod, k, W, H, kotva):
    """Zmenší pózu k-krát a posadí její bod na kotvu plátna."""
    return cv2.warpAffine(p, np.float32([[k, 0, kotva[0] - bod[0] * k], [0, k, kotva[1] - bod[1] * k]]), (W, H), flags=cv2.INTER_AREA)

def mapa(Ld, Ls, W, H, a=6., b=1.6, p=.25, st=4):
    y, x = np.mgrid[0:H:st, 0:W:st].astype('float32'); sx = np.zeros_like(x); sy = np.zeros_like(x); sw = np.zeros_like(x)
    for (P, Q), (P2, Q2) in zip(Ld, Ls):
        P, Q, P2, Q2 = [np.array(v, 'float32') for v in (P, Q, P2, Q2)]
        d = Q - P; L = max(np.hypot(*d), 1); d2 = Q2 - P2; L2 = max(np.hypot(*d2), 1)
        u = ((x - P[0]) * d[0] + (y - P[1]) * d[1]) / L ** 2; v = ((x - P[0]) * -d[1] + (y - P[1]) * d[0]) / L
        uc = np.clip(u, 0, 1); dist = np.hypot(x - P[0] - uc * d[0], y - P[1] - uc * d[1]); w = (L ** p / (a + dist)) ** (b * 2)
        sx += w * (P2[0] + u * d2[0] - v * d2[1] / L2); sy += w * (P2[1] + u * d2[1] + v * d2[0] / L2); sw += w
    return cv2.resize(sx / sw, (W, H)), cv2.resize(sy / sw, (W, H))

def mezi(IA, IB, LA, LB, t, lo=.44, hi=.56):
    H, W = IA.shape[:2]; L = [[np.array(p) * (1 - t) + np.array(q) * t for p, q in zip(l, m)] for l, m in zip(LA, LB)]
    w = np.clip((t - lo) / (hi - lo), 0, 1); o = 0
    for I, Ls, q in ((IA, LA, 1 - w), (IB, LB, w)):
        if q > 0: o = o + q * cv2.remap(I, *mapa(L, Ls, W, H), cv2.INTER_LINEAR, borderValue=0)
    return o

def uloz(jmeno, F, L, kroky, kotva, s=.75, nahled=None):
    """kroky = [(z, do, [podíly mezisnímků])]; s = zmenšení proti plátnu. Vypíše, na kterém snímku začíná která póza."""
    out, start = [], []
    for a, b, ts in kroky:
        start.append(len(out)); out.append(F[a]); out += [mezi(F[a], F[b], L[a], L[b], t) for t in ts]
    out.append(F[kroky[-1][1]]); start.append(len(out) - 1)
    d = OUT + jmeno + '/'; os.makedirs(d, exist_ok=True)
    for f in os.listdir(d): os.remove(d + f)
    pool = ThreadPoolExecutor(6); rows = [f'{kotva[0]} {kotva[1]} {len(out)}']; px = 0
    for i, f in enumerate(out):
        ys, xs = np.where(f[..., 3] > 10); x0, y0, x1, y1 = max(xs.min() - 2, 0), max(ys.min() - 2, 0), xs.max() + 3, ys.max() + 3
        c = f[y0:y1, x0:x1]; h, w = c.shape[:2]; c = cv2.resize(c, (round(w * s), round(h * s)), interpolation=cv2.INTER_AREA)
        a = c[..., 3:]; c = np.dstack([np.clip(c[..., :3] * 255 / np.maximum(a, 1), 0, 255), a]).clip(0, 255).astype('uint8'); px += c.shape[0] * c.shape[1]
        pool.submit(Image.fromarray(c, 'RGBA').save, d + f'{i:02d}.webp', quality=84, method=4); rows.append(f'{x0} {y0} {w} {h}')
    pool.shutdown(); open(d + 'frames.txt', 'w', newline='\n').write('\n'.join(rows) + '\n')
    print(jmeno, len(out), 'snímků, pózy začínají na', start, f'{px * 4 / 1e6:.0f} MB v paměti,', sum(os.path.getsize(d + f) for f in os.listdir(d)) // 1024, 'kB')
    if nahled:
        t = [cv2.resize((np.array([80, 55, 48]) * (1 - f[..., 3:] / 255) + f[..., :3]).clip(0, 255).astype('uint8'), None, fx=.33, fy=.33, interpolation=cv2.INTER_AREA) for f in out]
        while len(t) % 9: t.append(t[0] * 0)
        Image.fromarray(np.vstack([np.hstack(t[i:i + 9]) for i in range(0, len(t), 9)])).save(nahled, quality=88)
