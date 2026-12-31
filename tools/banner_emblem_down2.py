"""Druhá dávka posunu znaků na praporech pod jmenovku (první: banner_emblem_down.py). Portrét a jmenovka kryjí horních 21 % (107 z 512).
Látka nad znakem se natáhne, pod ním se stlačí. Příliš dlouhý znak se navíc zmenší (s); aby zůstaly okraje praporu rovné,
zmenšuje se jen střed a látka vedle znaku se roztáhne. Bere původní obrázky: z gitu (REV), nové z design/prapory_puvodni.
Údaje v bodech obrázku 256×512: vršek a spodek znaku, výřez dole[, s, levý a pravý kraj znaku, vnitřní levý a pravý okraj praporu]."""
import io, os, subprocess
import cv2, numpy as np
from PIL import Image
REV, TOP, GAP, ROD = '79acd74', 135, 15, 28
B = dict(axes=(88, 224, 430), bear=(76, 260, 318), black=(120, 248, 335), bloodhand=(68, 240, 385), boar=(72, 246, 470), chalice=(112, 272, 460),
         deathhead=(72, 194, 325), executioner=(50, 290, 315, .8, 52, 208, 44, 216), frost=(70, 234, 480), griffin=(72, 262, 335), hourglass=(84, 194, 305),
         moon=(102, 238, 330), phoenix=(72, 259, 325), redsword=(46, 264, 378), scorpion=(72, 258, 388), skull=(68, 252, 335), spider=(58, 248, 385),
         storm=(62, 312, 378, .87, 18, 202, 13, 212), sword=(50, 360, 396, .8, 80, 174, 46, 204), swords=(64, 278, 352), tower=(94, 234, 345))
for n, q in B.items():
    t, b, v = q[:3]; s, l, r, xl, xr = q[3:] if len(q) > 3 else (1., 100, 156, 40, 216)
    p = f'app/src/main/res/drawable-nodpi/arena_banner_{n}.webp'; o = f'design/prapory_puvodni/arena_banner_{n}.png'
    im = Image.open(o if os.path.exists(o) else io.BytesIO(subprocess.check_output(['git', 'show', f'{REV}:{p}']))).convert('RGBA'); a = np.asarray(im).astype('float32')
    h, w = a.shape[:2]; b2 = TOP + (b - t) * s; v2 = max(v, b2 + GAP); Y = np.arange(h); X = np.arange(w)
    ys = np.interp(Y, [0, ROD, TOP - 2, b2 + 2, v2, h], [0, ROD, t - 2, b + 2, v, h]); c = (l + r) / 2
    xz = np.interp(X, [0, xl, c - (c - l) * s, c + (r - c) * s, xr, w], [0, xl, l, r, xr, w])
    k = np.interp(Y, [TOP - 45, TOP - 4, b2 + 4, b2 + 45], [0, 1, 1, 0]); k = (k * k * (3 - 2 * k))[:, None]
    mx = (X[None] * (1 - k) + xz[None] * k).astype('float32'); my = np.repeat(ys[:, None], w, 1).astype('float32')
    al = a[..., 3:] / 255; z = cv2.remap(np.concatenate([a[..., :3] * al, a[..., 3:]], 2), mx, my, cv2.INTER_CUBIC, borderMode=cv2.BORDER_REPLICATE).clip(0, 255)
    z[..., :3] /= np.maximum(z[..., 3:] / 255, 1e-3); Image.fromarray(z.round().clip(0, 255).astype('uint8'), 'RGBA').save(p, lossless=True)
