"""Svatyňka pro kartu Svatyně: rozsvícená a zhasnutá vrstva (v efektu se rozsvěcí). Vstup: průhledné PNG z ComfyUI
(comfy_edit z art_svatyne, seed 628888878900). python tools/fx_svatyne.py <vstup.png> [náhled.png] → drawable-nodpi/fx_svatyne*.webp"""
import sys, numpy as np
from PIL import Image
im = Image.open(sys.argv[1]).convert('RGBA'); a = np.asarray(im).astype(float).copy()
a[..., 3] = np.clip((a[..., 3] - 90) * 1.55, 0, 255)                     # bez světlého lemu z pozadí
lit = Image.fromarray(a.astype('uint8')); bb = Image.fromarray(((a[..., 3] > 40) * 255).astype('uint8')).getbbox(); lit = lit.crop(bb)
W = 420; lit = lit.resize((W, round(lit.height * W / lit.width)), Image.LANCZOS)
q = np.asarray(lit).astype(float).copy(); l = q[..., :3] @ (.3, .59, .11)
d = 78 * (1 - np.exp(-l / 62))                                            # světla stlačená na barvu kamene v šeru
q[..., :3] = np.stack([d * .92 + 5, d * .98 + 6, d * 1.08 + 9], -1)
dark = Image.fromarray(np.clip(q, 0, 255).astype('uint8'))
D = 'app/src/main/res/drawable-nodpi/'
lit.save(D + 'fx_svatyne.webp', quality=88); dark.save(D + 'fx_svatyne_tma.webp', quality=86)
# svíčky (teplé jasné body) a krystal (modrý) v podílech obrázku
p = np.asarray(lit).astype(float); h, w = p.shape[:2]; yy, xx = np.mgrid[0:h, 0:w]
warm = (p[..., 0] > 235) & (p[..., 2] < 190) & (p[..., 3] > 200); blue = (p[..., 2] > 225) & (p[..., 1] > 170) & (p[..., 0] < 190) & (p[..., 3] > 200)
print('rozměr', lit.size, 'krystal (%.3f, %.3f)' % (xx[blue].mean() / w, yy[blue].mean() / h))
for n, m in (('horní L', (yy < h * .68) & (xx < w / 2)), ('horní P', (yy < h * .68) & (xx > w / 2)), ('dolní L', (yy > h * .68) & (xx < w / 2)), ('dolní P', (yy > h * .68) & (xx > w / 2))):
    k = warm & m; print(n, '(%.3f, %.3f)' % (xx[k].mean() / w, yy[k].mean() / h), k.sum())
if len(sys.argv) > 2:
    o = Image.new('RGBA', (900, lit.height + 20), (52, 58, 66, 255)); o.paste(dark, (10, 10), dark); o.paste(lit, (460, 10), lit); o.convert('RGB').save(sys.argv[2])
