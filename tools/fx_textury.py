"""Textury efektů kreslených dřív jen barvou (val, krtčí hromada, příkop, slizká louže, stránka) a pijavice → drawable-nodpi/fx_*.webp
  python tools/fx_textury.py [náhled.jpg]     zdroje: ~/Pictures/Generated/fx/<název>_v<N>.png (ComfyUI, krea + darkmage)"""
import os, sys
import numpy as np
from PIL import Image, ImageFilter
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__))); GEN = os.path.expanduser('~/Pictures/Generated/fx/')
HLINA = [(16, 10, 6), (70, 47, 29), (138, 100, 64), (214, 176, 124)]
PERGAMEN = [(38, 24, 12), (128, 96, 58), (206, 176, 124), (242, 224, 182)]


def load(n): return np.asarray(Image.open(GEN + n + '.png').convert('RGBA')).astype(float)
def crop(a):
    m = a[..., 3] > 40; y = np.where(m.any(1))[0]; x = np.where(m.any(0))[0]; return a[y[0]:y[-1] + 1, x[0]:x[-1] + 1].copy()
def ramp(a, cols, mix=.85, g=1.0):
    """Jas → barvy z přechodu; [mix] = kolik z původní barvy zmizí."""
    l = a[..., :3] @ [.3, .59, .11]; lo, hi = np.percentile(l[a[..., 3] > 200], [2, 99]); q = ((l - lo) / (hi - lo)).clip(0, 1) ** g
    r = np.dstack([np.interp(q, np.linspace(0, 1, 4), [c[i] for c in cols]) for i in range(3)]); a[..., :3] = a[..., :3] * (1 - mix) + r * mix; return a
def gain(a, k, add=(0, 0, 0)): a[..., :3] = (a[..., :3] * np.array(k) + np.array(add)).clip(0, 255); return a
def edge(a, n=7):
    """Ubere [n] px okraje – jinak kolem kresby zůstane světlý lem z pozadí."""
    m = Image.fromarray(a[..., 3].astype('uint8')).filter(ImageFilter.MinFilter(n)).filter(ImageFilter.GaussianBlur(1.2)); a[..., 3] = np.asarray(m).astype(float); return a
def foot(a, part=.16):
    """Spodní okraj měkce mizí do země."""
    h = a.shape[0]; a[..., 3] *= np.interp(np.arange(h) / h, [0, 1 - part, 1], [1, 1, 0])[:, None]; return a
def band(a, top, bot, f):
    a = a[int(a.shape[0] * top):int(a.shape[0] * bot)].copy(); h = a.shape[0]; a[..., 3] = 255 * np.interp(np.arange(h) / h, [0, f, 1 - f, 1], [0, 1, 1, 0])[:, None]; return a


OUT = {'val': (lambda: foot(ramp(crop(edge(load('val_v4'))), HLINA, .7, .8)), 640),
       'hromada': (lambda: foot(ramp(crop(edge(load('kopecek_v1'))), HLINA, .85, .8)), 480),
       'prikop': (lambda: gain(band(load('voda_v2'), .10, .93, .12), (1.35, 1.35, 1.45), (4, 6, 8)), 768),
       'louze': (lambda: gain(crop(edge(load('louze_v2'), 9)), (1.0, 1.25, .7)), 640),
       'stranka': (lambda: ramp(crop(edge(load('stranka_v2'), 5)), PERGAMEN, .95, .75), 260),
       'pijavice': (lambda: gain(crop(edge(load('pijavice_v1'), 5)), (1.9, 1.15, 1.2), (10, 2, 4)), 420)}
if __name__ == '__main__':
    im = {}
    for n, (f, w) in OUT.items():
        i = Image.fromarray(f().astype('uint8')); i = i.resize((w, round(i.height * w / i.width)), Image.LANCZOS)
        i.save(f'{ROOT}/app/src/main/res/drawable-nodpi/fx_{n}.webp', quality=88, method=6); im[n] = i; print(n, i.size)
    if len(sys.argv) > 1:
        W = Image.new('RGB', (1500, 700), (62, 72, 66)); x = y = h = 0
        for i in im.values():
            if x + i.width > 1500: x = 0; y += h + 10; h = 0
            W.paste(i, (x, y), i); x += i.width + 15; h = max(h, i.height)
        W.save(sys.argv[1], quality=92)
