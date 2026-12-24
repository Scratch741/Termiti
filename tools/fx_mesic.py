"""Krvavý měsíc pro efekt karty C49: vyřízne kotouč z obrázku ComfyUI (krea, seed 390470293471) na průhledné pozadí."""
import os
from PIL import Image, ImageDraw, ImageFilter
import numpy as np
im = Image.open(os.path.expanduser('~/Pictures/Generated/fx/fx_mesic_v2.png')).convert('RGB')
a = np.asarray(im).astype(int); m = a[..., 0] > 70
ys, xs = np.where(m); x0, x1 = np.percentile(xs, [.05, 99.95]); y0, y1 = np.percentile(ys, [.05, 99.95])
cx, cy, r = (x0 + x1) / 2, (y0 + y1) / 2, (x1 - x0 + y1 - y0) / 4 - 5
print(cx, cy, r)
mask = Image.new('L', im.size); ImageDraw.Draw(mask).ellipse([cx - r, cy - r, cx + r, cy + r], fill=255)
im.putalpha(mask.filter(ImageFilter.GaussianBlur(2.5)))
p = r + 8; im.crop([int(cx - p), int(cy - p), int(cx + p), int(cy + p)]).resize((420, 420), Image.LANCZOS).save('app/src/main/res/drawable-nodpi/fx_mesic.webp', quality=88)
