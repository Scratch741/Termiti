"""Vlepí do našeho obrazu jen upravené místo z cizí úpravy (ChatGPT, Qwen), zbytek zůstane z originálu.
python -X utf8 tools/vlepit.py <originál.webp> <úprava.png> <výstup> x0 y0 x1 y1 [rozmazání okraje]   (souřadnice v originálu)"""
import sys
from PIL import Image, ImageDraw, ImageFilter
o, u, out = sys.argv[1:4]; x0, y0, x1, y1 = map(int, sys.argv[4:8]); r = int(sys.argv[8]) if len(sys.argv) > 8 else 14
a = Image.open(o).convert('RGB'); b = Image.open(u).convert('RGB').resize(a.size, Image.LANCZOS); W, H = a.size
# okraj obrazu se nerozmazává, jen vnitřní hrany
P = 4 * r; m = Image.new('L', (W + 2 * P, H + 2 * P), 0)
q = lambda v, k, d: v + P - (P if k and v <= 0 else 0) + (P if not k and v >= d else 0)
ImageDraw.Draw(m).rectangle([q(x0, 1, W), q(y0, 1, H), q(x1, 0, W), q(y1, 0, H)], fill=255)
m = m.filter(ImageFilter.GaussianBlur(r)).crop((P, P, P + W, P + H))
v = Image.composite(b, a, m); v.save(out, **(dict(quality=90, method=6) if out.endswith('webp') else {})); print(out, v.size)
