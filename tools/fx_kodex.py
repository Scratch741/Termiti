"""Temný kodex: otevřená kniha a desky (krea + darkmage, seedy 708508883143 a 823552315299), průhledná PNG z ComfyUI.
python tools/fx_kodex.py <fx_kodex_v2.png> <fx_kodex_desky_v4.png> → drawable-nodpi/fx_kodex.webp, fx_kodex_desky.webp"""
import sys, numpy as np
from PIL import Image
def load(p, size=None):
    a = np.asarray(Image.open(p).convert('RGBA')).astype(float).copy()
    a[..., 3] = np.clip((a[..., 3]-110)*1.76, 0, 255)                                      # bez světlého lemu z pozadí
    rune = np.clip((a[..., 1]-a[..., [0, 2]].max(-1)-18)/30, 0, 1)[..., None]              # zelené runy svítí, zbytek jen projasnit
    a[..., :3] = (a[..., :3]*1.75+(8, 9, 9))*(1-rune)+(a[..., :3]*(1.0, 1.35, 1.0)+(10, 25, 12))*rune
    im = Image.fromarray(np.clip(a, 0, 255).astype('uint8')); im = im.crop(im.getchannel('A').point(lambda v: 255*(v > 60)).getbbox())
    return im.resize(size or (round(im.width*320/im.height), 320), Image.LANCZOS)
k = load(sys.argv[1]); k = k.resize((k.width//2*2, 320)); d = load(sys.argv[2], (k.width//2, 320))   # desky přesně na půlku knihy
for n, im in ('fx_kodex', k), ('fx_kodex_desky', d): im.save(f'app/src/main/res/drawable-nodpi/{n}.webp', quality=88, method=6); print(n, im.size)
