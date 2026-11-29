"""Dávková výroba vzhledů (prapory, avatary, hrady, zdi) přes ComfyUI – Krea + BiRefNet.

  python tools/skin_batch.py gen tools/art_batches/<dávka>.json [id …]
  → varianty do Pictures/Generated/ui/skiny/<id>_v<N>.png (průhledné, kromě "cut": false)

Položka: {"id", "prompt", "size": [š, v], "count": 3, "cut": true}. Spouštět z kořene repa.
"""
import json, os, sys, random
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import art_batch as ab
from PIL import Image

OUT = os.path.expanduser('~/Pictures/Generated/ui/skiny')


def generate(prompt, seed, w, h, dest):
    g = json.load(open(ab.KREA, encoding='utf-8'))
    for k in ['30:16', '30:17', '30:18', '30:19', '30:20', '30:21', '30:24', '30:27', '30:28', '49']:
        g.pop(k, None)
    g['30:6']['inputs']['text'] = prompt
    g['30:23']['inputs']['value'] = False
    g['30:3']['inputs']['seed'] = seed
    g['30:5']['inputs'].update(width=w, height=h)
    g['29']['inputs']['filename_prefix'] = 'claude/skin'
    ab.run(g, '29', dest)


def cut(src, dest):
    g = {'1': {'class_type': 'LoadImage', 'inputs': {'image': ab.upload(src)}},
         '2': {'class_type': 'LoadBackgroundRemovalModel', 'inputs': {'bg_removal_name': 'birefnet.safetensors'}},
         '3': {'class_type': 'RemoveBackground', 'inputs': {'bg_removal_model': ['2', 0], 'image': ['1', 0]}},
         '4': {'class_type': 'MaskToImage', 'inputs': {'mask': ['3', 0]}},
         '5': {'class_type': 'SaveImage', 'inputs': {'images': ['4', 0], 'filename_prefix': 'claude/skin_mask'}}}
    ab.run(g, '5', dest + '.mask.png')
    im = Image.open(src).convert('RGB')
    m = Image.open(dest + '.mask.png').convert('L').resize(im.size)
    im.putalpha(m); im.save(dest); os.remove(dest + '.mask.png')


if __name__ == '__main__':
    batch = json.load(open(sys.argv[2], encoding='utf-8')); only = set(sys.argv[3:])
    os.makedirs(OUT, exist_ok=True)
    for it in batch:
        if only and it['id'] not in only:
            continue
        w, h = it.get('size', [1024, 1024])
        for v in range(1, it.get('count', 3) + 1):
            dest = f"{OUT}/{it['id']}_v{v}.png"
            if os.path.exists(dest):
                continue
            is_cut = it.get('cut', True)
            raw = f"{OUT}/raw_{it['id']}_v{v}.png" if is_cut else dest
            seed = random.randrange(2 ** 40)
            generate(it['prompt'], seed, w, h, raw)
            if is_cut:
                cut(raw, dest)
            print(it['id'], v, seed, flush=True)
