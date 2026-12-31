"""Z 8 namalovaných fází mávnutí dopočítá mezifáze (optický tok), ať ptáci na mapě nemávají trhaně.
python tools/ptaci_faze.py <řada8.webp> <výstup.webp> [mezifází=4]"""
import sys, numpy as np, cv2
from PIL import Image
a = np.asarray(Image.open(sys.argv[1]).convert('RGBA')).astype(np.float32); N = int(sys.argv[3]) if len(sys.argv) > 3 else 4; h = a.shape[0]
f = [a[:, i * h:(i + 1) * h] for i in range(8)]; f = [np.dstack([q[..., :3] * q[..., 3:] / 255, q[..., 3]]) for q in f]   # průhlednost předem vynásobená
dis = cv2.DISOpticalFlow_create(cv2.DISOPTICAL_FLOW_PRESET_MEDIUM); Z = 4
g = [cv2.resize((q[..., 3] * .6 + q[..., :3].mean(2) * .4), None, fx=Z, fy=Z).astype(np.uint8) for q in f]
y, x = np.mgrid[0:h * Z, 0:h * Z].astype(np.float32); out = []
for i in range(8):
    j = (i + 1) % 8; A, B = [cv2.resize(q, None, fx=Z, fy=Z, interpolation=cv2.INTER_CUBIC) for q in (f[i], f[j])]
    ab, ba = dis.calc(g[i], g[j], None), dis.calc(g[j], g[i], None)
    for s in range(N):
        t = s / N; p = cv2.remap(A, x - ab[..., 0] * t, y - ab[..., 1] * t, 1); q = cv2.remap(B, x - ba[..., 0] * (1 - t), y - ba[..., 1] * (1 - t), 1)
        w = t * t * (3 - 2 * t); out.append(cv2.resize(p * (1 - w) + q * w, (h, h), interpolation=cv2.INTER_AREA))
o = np.vstack([np.hstack(out[r * 8:r * 8 + 8]) for r in range(N)]); al = o[..., 3:]; o = np.dstack([o[..., :3] * 255 / np.maximum(al, 4), al]).clip(0, 255).astype(np.uint8)
Image.fromarray(o, 'RGBA').save(sys.argv[2], lossless=True)
