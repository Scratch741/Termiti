"""Vůz pro Rozbahněnou cestu: korba a kola zvlášť (kola se v efektu točí). Vstup: průhledné PNG z ComfyUI (krea + darkmage,
seed 246613063288). python tools/fx_vuz.py <fx_vuz_v1.png> [náhled.png] → drawable-nodpi/fx_vuz.webp, fx_vuz_kolo.webp"""
import sys, numpy as np
from PIL import Image
im = np.asarray(Image.open(sys.argv[1]).convert('RGBA')).astype(float)
H, W = im.shape[:2]; yy, xx = np.mgrid[0:H, 0:W]
def wheel(cx, cy, r):
    """Střed a poloměr upřesní podle spodního a bočních okrajů kola."""
    a = im[..., 3] > 128
    col = np.where(a[:, int(cx) - 3:int(cx) + 3].any(1))[0].max()               # spodek
    row = lambda x0, x1: np.where(a[int(cy) + 30, x0:x1])[0] + x0
    return cx, col - r, r
K = [tuple(float(v) for v in k.split(',')) for k in (sys.argv[3:5] or ['309,639,171', '753,681,129'])]
K = [wheel(*k) for k in K]; print('kola', K)
# kolo: spodní polovina má mezery průhledné → horní se udělá jejím otočením o 180°
cx, cy, r = K[0]; n = int(r * 2 + 8); c = Image.fromarray(im.astype('uint8')).crop((round(cx - n / 2), round(cy - n / 2), round(cx - n / 2) + n, round(cy - n / 2) + n))
q = np.asarray(c).astype(float).copy(); up = q[::-1, ::-1]; m = n // 2; q[:m] = up[:m]
yq, xq = np.mgrid[0:n, 0:n]; q[..., 3] *= np.clip(r + 3 - np.hypot(xq - n / 2 + .5, yq - n / 2 + .5), 0, 1)
im[..., 3] = np.clip((im[..., 3] - 110) * 1.76, 0, 255)                          # bez světlého lemu z pozadí
body = im.copy()
for (x, y, rr) in K:                                                            # pod koly tma pod korbou, dole nic
    d = np.hypot(xx - x, yy - y) < rr + 5
    top = d & (yy < y - rr * .12); body[top, :3] = (16, 13, 12); body[top, 3] = np.minimum(body[top, 3], 235); body[d & ~top, 3] = 0
def tone(a, sail):
    a = a.copy(); l = a[..., :3].mean(-1)
    if sail:                                                                    # plachta: zelenošedá → režné plátno
        g = np.clip((a[..., 1] - a[..., 0] - 3) / 10, 0, 1) * np.clip((520 - yy) / 60, 0, 1)
        t = np.stack([l * 2.35 + 14, l * 2.0 + 10, l * 1.5 + 6], -1); a[..., :3] = a[..., :3] * (1 - g[..., None]) + t * g[..., None]
        a[..., :3] = np.where(g[..., None] > .5, a[..., :3], a[..., :3] * (1.75, 1.5, 1.3) + (8, 5, 2))
    else: a[..., :3] = a[..., :3] * (1.9, 1.6, 1.35) + (10, 6, 3)
    return Image.fromarray(np.clip(a, 0, 255).astype('uint8'))
b = tone(body, True); k = tone(q, False); bb = Image.fromarray(im.astype('uint8')).getbbox(); b = b.crop(bb)
s = 560 / b.width; D = 'app/src/main/res/drawable-nodpi/'
b2 = b.resize((560, round(b.height * s)), Image.LANCZOS); k2 = k.resize((160, 160), Image.LANCZOS)
b2.save(D + 'fx_vuz.webp', quality=88); k2.save(D + 'fx_vuz_kolo.webp', quality=88)
bw, bh = b.size
print('poměr výšky %.4f' % (bh / bw), 'kola (x, y, průměr v podílu šířky):', [tuple(round(v / bw, 4) for v in (x - bb[0], y - bb[1], 2 * rr + 8)) for x, y, rr in K])
if len(sys.argv) > 2:
    o = Image.new('RGBA', (1180, 460), (70, 62, 52, 255)); o.paste(b2, (0, 20), b2); o.paste(k2, (600, 20), k2)
    t = b2.copy()
    for ang, (x, y, rr) in zip((20, 40), K):
        z = round((2 * rr + 8) * s); w = k2.rotate(ang, Image.BICUBIC).resize((z, z)); t.alpha_composite(w, (max(0, round((x - bb[0]) * s - z / 2)), min(t.height - z, round((y - bb[1]) * s - z / 2))))
    o.paste(t, (600, 20), t); o.save(sys.argv[2])
