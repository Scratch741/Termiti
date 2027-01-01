"""Vloží upravená okna (okna_hradu.py uprava) do původních hradů: jen změněná místa, obrys a zbytek malby zůstává.
python -X utf8 tools/okna_vloz.py <složka s in/out> <kam> [id…]     PUVODNI = obdélníky (1024 plátno), kde zůstane původní malba"""
import sys, os
from concurrent.futures import ProcessPoolExecutor
import numpy as np, cv2
from PIL import Image
sys.path.insert(0, os.path.dirname(__file__))
import castle_damage as cd
PUVODNI = {'castle_drak': [(365, 690, 465, 830), (190, 700, 235, 805), (765, 700, 822, 805)], 'castle_player_21': [(575, 680, 690, 775)]}   # svítící okna draka, oblouk nad dveřmi
def vloz(a):
    D, O, i = a
    src = Image.open(f'{cd.D}/{i}.webp').convert('RGBA'); c, s = cd.canvas(f'{cd.D}/{i}.webp')
    c = np.asarray(c.resize((1024, 1024), Image.LANCZOS)).astype(np.float32); al = c[..., 3:] / 255; A = c[..., :3] * al + 128 * (1 - al)
    B = np.asarray(Image.open(f'{D}/{i}.out.png').convert('RGB')).astype(np.float32)
    g = lambda v: cv2.GaussianBlur(cv2.cvtColor(v.astype(np.uint8), cv2.COLOR_RGB2GRAY), (0, 0), 1.5)
    M = np.eye(2, 3, dtype=np.float32)
    try: _, M = cv2.findTransformECC(g(A), g(B), M, cv2.MOTION_AFFINE, (3, 80, 1e-5), None, 5)
    except cv2.error: pass
    B = cv2.warpAffine(B, M, (1024, 1024), flags=cv2.INTER_CUBIC | cv2.WARP_INVERSE_MAP, borderMode=cv2.BORDER_REPLICATE)
    m = (al[..., 0] > .5).astype(np.float32); lo = lambda v: cv2.GaussianBlur(v * m[..., None], (0, 0), 45) / np.maximum(cv2.GaussianBlur(m, (0, 0), 45), .02)[..., None]
    B = np.clip(B * np.clip(lo(A) / np.maximum(lo(B), 8), .75, 1.33), 0, 255)
    d = np.abs(cv2.GaussianBlur(A, (0, 0), 2.5) - cv2.GaussianBlur(B, (0, 0), 2.5)).max(2) * (cv2.erode(m, np.ones((5, 5))) > 0)
    h = (d > 26).astype(np.uint8); h = cv2.morphologyEx(h, cv2.MORPH_CLOSE, np.ones((9, 9), np.uint8))
    n, l, st, _ = cv2.connectedComponentsWithStats(h)
    h = np.isin(l, [k for k in range(1, n) if st[k, 4] > 70]).astype(np.uint8)
    for x0, y0, x1, y1 in PUVODNI.get(i, []): h[y0:y1, x0:x1] = 0
    k = cv2.GaussianBlur(cv2.dilate(h, cv2.getStructuringElement(2, (17, 17))).astype(np.float32), (0, 0), 3.5)[..., None]
    for x0, y0, x1, y1 in PUVODNI.get(i, []): k[y0:y1, x0:x1] = 0
    r = A * (1 - k) + B * k
    w, hh = round(src.width * s * 4 / 3), round(src.height * s * 4 / 3); x = round(((768 - round(src.width * s)) // 2) * 4 / 3); y = round((728 - round(src.height * s)) * 4 / 3)
    small = np.asarray(Image.fromarray(r.astype(np.uint8)).crop((x, y, x + w, y + hh)).resize(src.size, Image.LANCZOS)).astype(np.float32)
    ks = cv2.resize(k[max(y, 0):y + hh, x:x + w, 0], src.size, interpolation=cv2.INTER_AREA)[..., None]
    o = np.asarray(src).astype(np.float32).copy(); o[..., :3] = o[..., :3] * (1 - ks) + small * ks   # mimo okna zůstávají původní pixely
    Image.fromarray(o.round().astype(np.uint8)).save(f'{O}/{i}.webp', quality=92, method=6)
    return i, float((k > .5).sum() / m.sum()), M[:, 2].round(1).tolist()
if __name__ == '__main__':
    D, O = sys.argv[1:3]; os.makedirs(O, exist_ok=True); L = sys.argv[3:] or sorted(f[:-8] for f in os.listdir(D) if f.endswith('.out.png'))
    with ProcessPoolExecutor(6) as e:
        for r in e.map(vloz, [(D, O, i) for i in L]): print(*r)
