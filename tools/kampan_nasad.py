"""Nasadí vybrané varianty dávky art_batch do hry: python tools/kampan_nasad.py <dávka>   (výběr: tools/art_batches/<dávka>_vyber.json = {art: varianta})
Postavy a lokace 496×496, art_boss_* 512×512, scény a scénky 1344×768 (černé pruhy ořízne; sc_x → sc_x_1), bojiště castle_background_* přes 4x-UltraSharp na 2688×896."""
import json, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from PIL import Image
G = os.path.expanduser('~/Pictures/Generated/karty'); OUT = 'app/src/main/res/drawable-nodpi/'
def pruhy(im):
    g = im.convert('L'); w, h = g.size; r = [max(g.crop((0, y, w, y + 1)).getdata()) for y in range(h)]; a, b = 0, h
    while a < h // 4 and r[a] < 12: a += 1
    while b > h * 3 // 4 and r[b - 1] < 12: b -= 1
    if (a, b) == (0, h): return im
    k = round((b - a) * w / h); x = (w - k) // 2; return im.crop((x, a, x + k, b))
def bojiste(src):
    import art_batch as ab
    d = src[:-4] + '_up.png'
    if not os.path.exists(d):
        ab.run({'1': {'class_type': 'LoadImage', 'inputs': {'image': ab.upload(src)}}, '2': {'class_type': 'UpscaleModelLoader', 'inputs': {'model_name': '4x-UltraSharp.safetensors'}},
                '3': {'class_type': 'ImageUpscaleWithModel', 'inputs': {'upscale_model': ['2', 0], 'image': ['1', 0]}},
                '4': {'class_type': 'ImageScale', 'inputs': {'image': ['3', 0], 'upscale_method': 'lanczos', 'width': 2688, 'height': 896, 'crop': 'disabled'}},
                '5': {'class_type': 'SaveImage', 'inputs': {'images': ['4', 0], 'filename_prefix': 'claude/up'}}}, '5', d)
    return Image.open(d).convert('RGB')
def uloz(src, jmeno):
    if jmeno.startswith('castle_background'): im = bojiste(src)
    else:
        im = Image.open(src).convert('RGB'); vel = (512, 512) if jmeno.startswith('art_boss') else (1344, 768) if jmeno.startswith(('sc_', 'mezihra_', 'uvod_', 'pribeh_synove')) else (496, 496)
        if vel[0] > 1000: im = pruhy(im)
        if im.size != vel: im = im.resize(vel, Image.LANCZOS)
    im.save(OUT + jmeno + '.webp', quality=88, method=6); print(jmeno, im.size, os.path.getsize(OUT + jmeno + '.webp') // 1024, 'kB', flush=True)
if __name__ == '__main__':
    b = sys.argv[1]
    for a, v in json.load(open(f'tools/art_batches/{b}_vyber.json', encoding='utf-8')).items(): uloz(f'{G}/{a}/{a}_{b}_v{v}.png', a + ('_1' if a.startswith('sc_') else ''))
