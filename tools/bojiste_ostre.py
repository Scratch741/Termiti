"""Ostřejší pozadí bojiště (ComfyUI na LAN) → návrhy 3240×1080 do Pictures/Generated/bojiste/<id>/.
  python tools/bojiste_ostre.py <id> "<anglický popis scény>"
a = jen zvětšení (4x-UltraSharp), b / c = zvětšení + přemalování po dlaždicích (Krea, síla .28 / .42),
d, e = celý obrázek přemalovaný (síla .55 / .7) a pak zvětšený a po dlaždicích doostřený."""
import json, os, sys, random
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import art_batch as ab
import numpy as np
from PIL import Image
W, H = 3240, 1080
STYLE = ' Painterly dark fantasy oil painting, crisp sharp detail, fine rock and ground texture, clear edges, high detail. No people, no text.'


def ups(src, dest):
    g = {'1': {'class_type': 'LoadImage', 'inputs': {'image': ab.upload(src)}},
         '2': {'class_type': 'UpscaleModelLoader', 'inputs': {'model_name': '4x-UltraSharp.safetensors'}},
         '3': {'class_type': 'ImageUpscaleWithModel', 'inputs': {'upscale_model': ['2', 0], 'image': ['1', 0]}},
         '4': {'class_type': 'SaveImage', 'inputs': {'images': ['3', 0], 'filename_prefix': 'claude/ups'}}}
    ab.run(g, '4', dest); Image.open(dest).convert('RGB').resize((W, H), Image.LANCZOS).save(dest); return dest


def i2i(src, prompt, denoise, seed, dest):
    w = json.load(open(ab.KREA, encoding='utf-8'))
    for k in ['30:16', '30:17', '30:18', '30:19', '30:20', '30:21', '30:24', '30:27', '30:28', '30:5', '49']: w.pop(k, None)
    w['30:6']['inputs']['text'] = prompt; w['30:23']['inputs']['value'] = False
    w['i1'] = {'class_type': 'LoadImage', 'inputs': {'image': ab.upload(src)}}
    w['i2'] = {'class_type': 'VAEEncode', 'inputs': {'pixels': ['i1', 0], 'vae': ['30:12', 0]}}
    w['30:3']['inputs'].update(seed=seed, denoise=denoise, latent_image=['i2', 0], steps=12)
    w['29']['inputs']['filename_prefix'] = 'claude/bojiste'
    ab.run(w, '29', dest)


def tiles(src, prompt, denoise, dest, tmp):
    """Dlaždice 1216×1080 s překryvem; barvy každé se srovnají s předlohou, aby neujížděly."""
    from PIL import ImageFilter
    im = Image.open(src).convert('RGB').resize((W, H), Image.LANCZOS); big = im.resize((W, 1088), Image.LANCZOS)
    TW = 1216; xs = [0, 1012, W - TW]; acc = np.zeros((1088, W, 3)); ws = np.zeros((1088, W, 1)); seed = 4242
    for n, x in enumerate(xs):
        t = f'{tmp}_t{n}.png'; big.crop((x, 0, x + TW, 1088)).save(t); o = f'{tmp}_o{n}.png'
        i2i(t, prompt, denoise, seed, o); a = Image.open(o).convert('RGB').resize((TW, 1088), Image.LANCZOS)
        lo = lambda q: np.asarray(q.filter(ImageFilter.GaussianBlur(60))).astype(float)
        arr = np.asarray(a).astype(float); arr = arr + (lo(Image.open(t).convert('RGB')) - lo(a))
        m = np.ones(TW); r = np.linspace(0, 1, 200)
        if n: m[:200] = r
        if n < len(xs) - 1: m[-200:] = r[::-1]
        m = np.clip(m, .001, 1)[None, :, None]; acc[:, x:x + TW] += arr * m; ws[:, x:x + TW] += m
    Image.fromarray(np.clip(acc / ws, 0, 255).astype('uint8')).resize((W, H), Image.LANCZOS).save(dest)


def main(i, desc):
    G = os.path.expanduser('~/Pictures/Generated/bojiste/' + i); os.makedirs(G, exist_ok=True)
    src = f'app/src/main/res/drawable-nodpi/{i}.webp'; p = desc + STYLE
    a = f'{G}/a.png'
    if not os.path.exists(a): ups(src, a)
    for k, d in (('b', .28), ('c', .42)):
        if not os.path.exists(f'{G}/{k}.png'): tiles(a, p, d, f'{G}/{k}.png', f'{G}/{k}'); print(k, flush=True)
    s = f'{G}/mid.png'; Image.open(a).resize((2016, 672), Image.LANCZOS).save(s)
    for k, d in (('d', .55), ('e', .7)):
        if os.path.exists(f'{G}/{k}.png'): continue
        i2i(s, p, d, 777, f'{G}/{k}_0.png'); ups(f'{G}/{k}_0.png', f'{G}/{k}_1.png'); tiles(f'{G}/{k}_1.png', p, .28, f'{G}/{k}.png', f'{G}/{k}'); print(k, flush=True)


if __name__ == '__main__': main(sys.argv[1], sys.argv[2])
