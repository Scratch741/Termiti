"""Vyšlapaná zem kolem hradu a hradby v novém pozadí (Qwen Edit jen ve výřezu, prolnutí měkkou maskou).
  python tools/bojiste_plac.py <id> <číslo> "<popis země>" [r,g,b předkresleného oválu] → Pictures/Generated/bojiste/<id>/n<číslo>p.png
Místa odpovídají Aréně 2340×1080 (hrad x 360, hradba x 660, zem y 737)."""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import json, art_batch as ab, numpy as np
from PIL import Image, ImageFilter
i, n, desc = sys.argv[1:4]
G = os.path.expanduser('~/Pictures/Generated/bojiste/' + i); im = Image.open(f'{G}/n{n}.png').convert('RGB'); W, H = im.size
k = 1080 / H; off = (round(W * k) - 2340) / 2
X = lambda x: (x + off) / k
cx, cy, rx, ry = X(505), 742 / k, 330 / k, 74 / k          # oválný plac pod hradem i hradbou
CW, CH = 1088, 576; out = im.copy(); rng = np.random.default_rng(5)



def qwen(src, prompt, dest):
    g = json.load(open('tools/comfy/qwen_edit_api.json', encoding='utf-8'))
    g['mcp_img1']['inputs']['image'] = ab.upload(src); g['459:474']['inputs']['prompt'] = prompt; g['459:458']['inputs']['seed'] = 4711
    g['mcp_out']['inputs'].update(width=CW, height=CH); g['461']['inputs']['filename_prefix'] = 'claude/plac'; ab.run(g, '461', dest)


def ell(x0, y0, mx, soft, grow=1.0):
    yy, xx = np.mgrid[0:CH, 0:CW]; xx = xx + x0; yy = yy + y0
    d = np.hypot((xx - mx) / (rx * grow), (yy - cy) / (ry * grow))
    q = np.asarray(Image.fromarray((rng.random((18, 34)) * 255).astype('uint8')).resize((CW, CH), Image.BICUBIC)).astype(float) / 255   # roztřepený okraj
    return np.clip((1.06 + (q - .5) * .5 - d) / soft, 0, 1)


for side in (0, 1):
    mx = W - cx if side else cx; x0 = int(min(max(mx - CW / 2, 0), W - CW)); y0 = int(min(cy - CH * .55, H - CH))
    c = im.crop((x0, y0, x0 + CW, y0 + CH)); a = np.asarray(c).astype(float); m = ell(x0, y0, mx, .5)[..., None]
    ref = np.median(a[ell(x0, y0, mx, .3)> .6], 0)
    col = np.array([float(v) for v in sys.argv[4].split(',')]) if len(sys.argv) > 4 else ref * np.array([1.22, 1.08, .92]) + 6
    lum = np.asarray(c.convert('L').filter(ImageFilter.GaussianBlur(2))).astype(float)[..., None]; lum = .75 + .25 * lum / (lum.mean() + 1)
    nz = np.asarray(Image.fromarray((rng.random((CH // 4, CW // 2)) * 255).astype('uint8')).resize((CW, CH), Image.BICUBIC)).astype(float)[..., None] / 255 - .5
    p = a * (1 - m * .9) + (col * lum * (1 + nz * .35)) * m * .9
    t = f'{G}/plac_{n}_{side}.png'; Image.fromarray(np.clip(p, 0, 255).astype('uint8')).save(t); o = t[:-4] + 'o.png'
    qwen(t, desc, o); b = np.asarray(Image.open(o).convert('RGB').resize((CW, CH), Image.LANCZOS)).astype(float)
    lo = lambda z: np.asarray(Image.fromarray(np.clip(z, 0, 255).astype('uint8')).filter(ImageFilter.GaussianBlur(50))).astype(float)
    b = b + lo(p) - lo(b)
    m2 = ell(x0, y0, mx, .6, 1.22)[..., None]; m2 = np.asarray(Image.fromarray((m2[..., 0] * 255).astype('uint8')).filter(ImageFilter.GaussianBlur(8))).astype(float)[..., None] / 255
    out.paste(Image.fromarray(np.clip(a * (1 - m2) + b * m2, 0, 255).astype('uint8')), (x0, y0))
out.save(f'{G}/n{n}p.png')
