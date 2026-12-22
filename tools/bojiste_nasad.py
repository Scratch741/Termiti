"""Nasadí přemalovaná pozadí (bojiste_usazeni_gen.py scena) do hry: 4x-UltraSharp → 2688×896 webp v drawable-nodpi.
  python tools/bojiste_nasad.py <seed> [id…]   – původní soubory uloží do design/hrady_pozadi/puvodni_2026-12-22/"""
import os, sys, shutil, glob
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import art_batch as ab
from PIL import Image, ImageFilter
G = os.path.expanduser('~/Pictures/Generated/usazeni'); R = 'app/src/main/res/'; O = 'design/hrady_pozadi/puvodni_2026-12-22'; os.makedirs(O, exist_ok=True)
IDS = sys.argv[2:] or ['castle_background', 'castle_background_goblin', 'castle_background_swamp', 'castle_background_winter', 'castle_background_vulcan', 'castle_background_citadela']
for i in IDS:
    d = f'{G}/up_{i}_{sys.argv[1]}.png'
    if not os.path.exists(d):
        src = f'{G}/hladke_{i}_{sys.argv[1]}.png'      # Qwen nechává v tmavých místech jemnou mřížku, UltraSharp by ji zvýraznil
        im = Image.open(f'{G}/{i}_{sys.argv[1]}.png').convert('RGB'); lum = im.convert('L').point(lambda v: 255 if v < 40 else max(0, int(255 - (v - 40) * 3.2)))
        Image.composite(im.filter(ImageFilter.GaussianBlur(1.25)), im.filter(ImageFilter.GaussianBlur(.6)), lum.filter(ImageFilter.GaussianBlur(4))).save(src)
        g = {'1': {'class_type': 'LoadImage', 'inputs': {'image': ab.upload(src)}},
             '2': {'class_type': 'UpscaleModelLoader', 'inputs': {'model_name': '4x-UltraSharp.safetensors'}},
             '3': {'class_type': 'ImageUpscaleWithModel', 'inputs': {'upscale_model': ['2', 0], 'image': ['1', 0]}},
             '4': {'class_type': 'ImageScale', 'inputs': {'image': ['3', 0], 'upscale_method': 'lanczos', 'width': 2688, 'height': 896, 'crop': 'disabled'}},
             '5': {'class_type': 'SaveImage', 'inputs': {'images': ['4', 0], 'filename_prefix': 'claude/up'}}}
        ab.run(g, '5', d)
    for p in glob.glob(R + f'drawable*/{i}.png') + glob.glob(R + f'drawable*/{i}.webp'):
        if not os.path.exists(f'{O}/{os.path.basename(p)}'): shutil.copy(p, O)
        os.remove(p)
    Image.open(d).convert('RGB').save(R + f'drawable-nodpi/{i}.webp', quality=88, method=6); print(i, os.path.getsize(R + f'drawable-nodpi/{i}.webp'), flush=True)
