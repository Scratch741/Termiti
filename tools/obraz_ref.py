"""Úprava obrazu podle více předloh (Qwen Image 2.1 v ComfyUI) – aby postava vypadala ve všech obrazech stejně.
Zadání = JSON {"klíč": {"ref": ["předloha 1", "předloha 2"…], "p": "prompt", "n": 2, "w": 1344, "h": 768}}
  předloha = název obrázku ze hry (bez .webp), nebo cesta k souboru; ref 1 = obraz, který se upravuje, další = vzor postavy.
Spuštění z kořene repa:  python -X utf8 tools/obraz_ref.py <zadání.json> [klíč…]
Výstup: ~/Pictures/Generated/karty/revize/<klíč>_v<k>.png; hotové soubory se přeskakují."""
import sys, os, json, glob, random, hashlib
sys.path.insert(0, os.path.dirname(__file__)); import art_batch as ab
from PIL import Image
G = os.path.expanduser('~/Pictures/Generated/karty/revize'); STYL = ' Dark fantasy oil painting, visible thick brush strokes, painterly, muted dark colors, dramatic light. No text, no letters.'
_up = {}
def cesta(r):
    if os.path.exists(r): return r
    f = glob.glob(f'app/src/main/res/drawable*/{r}.webp')
    if not f: raise SystemExit('chybí předloha ' + r)
    return f[0]
def nahraj(r):
    c = cesta(r); h = hashlib.md5(open(c, 'rb').read()).hexdigest()[:12]
    if h not in _up:
        t = os.path.join(os.environ.get('TEMP', '.'), f'ref_{h}.png'); Image.open(c).convert('RGB').save(t); _up[h] = ab.upload(t)
    return _up[h]
def uprav(refs, p, dest, w=1344, h=768):
    g = json.load(open('tools/comfy/qwen_edit_api.json', encoding='utf-8')); t = g['459:474']['inputs']
    for i, r in enumerate(refs, 1):
        k = f'mcp_img{i}'; g[k] = {'class_type': 'LoadImage', 'inputs': {'image': nahraj(r)}}; t[f'images.image_{i}'] = [k, 0]
    t['prompt'] = p; g['459:458']['inputs']['seed'] = random.randrange(2 ** 40)
    W, H = (w + 31) // 32 * 32, (h + 31) // 32 * 32
    g['459:456']['inputs'].update(width=W, height=H); g['mcp_out']['inputs'].update(width=w, height=h)
    g['461']['inputs']['filename_prefix'] = 'claude/revize'; ab.run(g, '461', dest, timeout=1200)
if __name__ == '__main__':
    Z = json.load(open(sys.argv[1], encoding='utf-8'))
    for k in sys.argv[2:] or Z:
        z = Z[k]
        for v in range(1, z.get('n', 2) + 1):
            d = f'{G}/{k}_v{v}.png'
            if os.path.exists(d): continue
            try: uprav(z['ref'], z['p'] + z.get('styl', STYL), d, z.get('w', 1344), z.get('h', 768)); print(k, v, flush=True)
            except Exception as e: print('CHYBA', k, v, e, flush=True)
    print('hotovo')
