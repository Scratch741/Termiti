"""Komiksové scénky kampaně. Zdroj tools/art_batches/scenky_zdroj.py, výběr variant scenky_vyber.json {"id": [v1, v2, v3]}.
  python tools/scenky.py dalsi [id…]   – vyrobí 2./3. obraz (úprava vybraného předchozího, 3 varianty) tam, kde je předchozí vybraný a tenhle ještě chybí
  python tools/scenky.py vysledek <výstup bez přípony> – vybrané obrazy všech scének s texty
  python tools/scenky.py prehled <obraz 1-3> <výstup.jpg> [id…]"""
import sys, os, json, glob, random
sys.path.insert(0, os.path.dirname(__file__)); import art_batch as ab
from PIL import Image, ImageDraw
G = os.path.expanduser('~/Pictures/Generated/karty'); B = 'tools/art_batches/'
S = {x['id']: x for x in json.load(open(B + 'scenky.json', encoding='utf-8'))}
nacti = lambda: json.load(open(B + 'scenky_vyber.json')) if os.path.exists(B + 'scenky_vyber.json') else {}
def soubor(i, n, v):   # varianta 11–13 = opravený první obraz
    if n > 1: return f'{G}/sc_{i}/obr{n}_v{v}.png'
    return f'{G}/sc_{i}/sc_{i}_scenky_1_v{v}.png' if v < 10 else f'{G}/sc_{i}/obr1_v{v - 10}.png'
def uprav(src, prompt, dest):
    g = json.load(open('tools/comfy/qwen_edit_api.json', encoding='utf-8'))
    g['mcp_img1']['inputs']['image'] = ab.upload_jako(src) if hasattr(ab, 'upload_jako') else nahraj(src)
    g['459:474']['inputs']['prompt'] = prompt; g['459:458']['inputs']['seed'] = random.randrange(2 ** 40)
    g['459:456']['inputs'].update(width=1360, height=768)   # plátno ve stejném poměru jako předloha, jinak se obraz ořízne
    g['mcp_out']['inputs'].update(width=1344, height=768); g['461']['inputs']['filename_prefix'] = 'claude/scenky'; ab.run(g, '461', dest)
def nahraj(src):   # jméno podle celé cesty, ať se na serveru nepřepisují
    import shutil, tempfile
    t = os.path.join(tempfile.gettempdir(), src.replace('\\', '_').replace('/', '_').replace(':', '')[-80:]); shutil.copy(src, t); return ab.upload(t)
OPR = {  # opravy prvního obrazu: id → (varianta, zadání)
 'bash': (1, 'Remove the big dark silhouette of the man standing on the right side in the foreground completely; only dark empty cave rock is there. Keep the hooded figure on the left and the crowd with torches at the entrance.'),
 'soulreaper': (1, 'Replace the glowing thing on the plate with a small simple pale blue wisp of flame, just a teardrop-shaped ghostly flame, no body, no limbs, no face.'),
 'ucen': (1, 'Change the clothes of the young man: he now wears a plain ragged ash-grey hooded robe without any crest, without tie and without red color, the deep hood covers his hair, his face is pale and gaunt, he looks like a grim young occult student.'),
 'rahovarth': (2, 'His arms, hands, neck and face are now covered with many glowing cracks like breaking porcelain, bright violet light bursts out of the cracks, he stares down at his own hands in shock and fear, mouth slightly open.')}
DRZ = ' Keep the exact same place, camera angle, composition, all other characters and objects, lighting, colors and painting style unchanged. No text.'
if __name__ == '__main__':
    if sys.argv[1] == 'opravy':
        for i, (v, p) in OPR.items():
            for k in (1, 2, 3):
                d = soubor(i, 1, k + 10)
                if not os.path.exists(d): print(i, 'oprava', k, flush=True); uprav(soubor(i, 1, v), p + DRZ, d)
        print('hotovo opravy')
    elif sys.argv[1] == 'dalsi':
        V = nacti()
        for i in sys.argv[2:] or list(S):
            o = S[i]['obrazy']; v = V.get(i, [])
            n = len(v) + 1
            if not v or n > len(o) or 0 in v: continue
            for k in (1, 2, 3):
                d = soubor(i, n, k)
                if os.path.exists(d): continue
                print(i, n, k, flush=True); uprav(soubor(i, 1 if i == 'spektral' else n - 1, 1 and v[0 if i == 'spektral' else n - 2]), o[n - 1]['p'] + DRZ, d)
        print('hotovo')
    elif sys.argv[1] == 'vysledek':
        from PIL import ImageFont
        import textwrap
        V = nacti(); w, h, c = 480, 274, 58; f, b = (ImageFont.truetype('C:/Windows/Fonts/' + x, 17) for x in ('segoeui.ttf', 'segoeuib.ttf')); L = list(S.values()); st = 11
        for a in range(0, len(L), st):
            Q = L[a:a + st]; m = max(len(o['obrazy']) for o in Q); im = Image.new('RGB', (m * w, len(Q) * (h + c)), (18, 16, 14)); d = ImageDraw.Draw(im)
            for r, o in enumerate(Q):
                for k, x in enumerate(o['obrazy']):
                    y = r * (h + c); im.paste(Image.open(soubor(o['id'], k + 1, V[o['id']][k])).convert('RGB').resize((w - 4, h)), (k * w, y)); tx = x['cs']
                    if not k: d.text((8, y + h + 4), o['jmeno'], fill=(230, 190, 110), font=b)
                    d.text((k * w + 8 + (d.textlength(o['jmeno'], font=b) + 12 if not k else 0), y + h + 4), '\n'.join(textwrap.wrap(tx, 40 if not k else 54)[:2]), fill=(225, 220, 210), font=f)
            im.save(f'{sys.argv[2]}_{a // st + 1}.jpg', quality=88)
        print('ok')
    else:
        n, out = int(sys.argv[2]), sys.argv[3]; R = [i for i in (sys.argv[4:] or S) if os.path.exists(soubor(i, n, 1))]; w, h = 448, 256
        im = Image.new('RGB', (3 * w, len(R) * h)); d = ImageDraw.Draw(im)
        for r, i in enumerate(R):
            for k in (1, 2, 3):
                if os.path.exists(soubor(i, n, k)): im.paste(Image.open(soubor(i, n, k)).convert('RGB').resize((w, h)), ((k - 1) * w, r * h))
            d.rectangle((0, r * h, 110, r * h + 14), fill=0); d.text((3, r * h + 1), i, fill='white')
        im.save(out, quality=88); print(R)
