"""Úvodní scénky soupeřů (min. 2 obrazy před bojem), zdroj tools/art_batches/uvodni_scenky.txt, výběr uvodni_scenky_vyber.json {"id": {"n": v}}.
  python tools/uvodni_scenky.py maluj [id…]       – domaluje obrazy, jejichž předloha je vybraná (P = portrét, S = stávající, N = předchozí obraz)
  python tools/uvodni_scenky.py prehled <výstup> <pořadí 1-3> [id…]"""
import sys, os, re, json, glob
sys.path.insert(0, os.path.dirname(__file__))
from PIL import Image, ImageDraw
J = 'app/src/main/java/com/example/termiti/'; V = 'tools/art_batches/uvodni_scenky_vyber.json'
G = os.path.expanduser('~/Pictures/Generated/karty/uvodni'); os.makedirs(G, exist_ok=True)
H = 'a figure in a plain black medieval hooded travelling cloak seen from behind, face not visible'
STYL = ' One single wide cinematic scene, grim dark fantasy oil painting with visible painterly brushwork, muted palette, dramatic light, no cartoon, no anime, no text, no letters, no border, no frame.'
def nacti():
    S, k = {}, None
    for r in open('tools/art_batches/uvodni_scenky.txt', encoding='utf-8'):
        r = r.strip()
        if not r or r[0] == '#': continue
        if r[0] == '@': k = r[1:]; S[k] = []; continue
        S[k].append([x.strip() for x in r.split('|')])
        assert len(S[k][-1]) == 4, r
    return S
def res(n): return (glob.glob(f'app/src/main/res/drawable*/{n}.*') or [None])[0]
def portret(i):
    t = open(J + 'CampaignData.kt', encoding='utf-8').read(); a = re.search(r'id = "%s".*?cardArt = "(\w+)"' % i, t, re.S)[1]
    for f in glob.glob(J + '*.kt'):
        m = re.search(r'"%s"\s*(?:to|->)\s*R\.drawable\.(\w+)' % a, open(f, encoding='utf-8').read())
        if m: return res(m[1])
def stavajici(i):
    c = open(J + 'CampaignScenes.kt', encoding='utf-8').read(); return res(re.search(r'"%s" to CampaignScene\(\w+, listOf\(R\.drawable\.(\w+)' % i, c)[1])
def soubor(i, n, v): return f'{G}/{i}_{n}_v{v}.png'
def vybery(): return json.load(open(V)) if os.path.exists(V) else {}
def obraz(S, W, i, n):   # vybraný obraz č. n (1…) nebo None
    if S[i][n - 1][0] == 'S': return stavajici(i)
    v = W.get(i, {}).get(str(n)); return soubor(i, n, v) if v else None
if __name__ == '__main__':
    S, W = nacti(), vybery()
    if sys.argv[1] == 'maluj':
        import scenky as K
        for i in sys.argv[2:] or S:
            for n, (z, p, _, _) in enumerate(S[i], 1):
                if z == 'S' or W.get(i, {}).get(str(n)): continue
                src = portret(i) if z == 'P' else obraz(S, W, i, n - 1)
                if not src: continue
                p = p.replace('{H}', H); zad = p[0].upper() + p[1:] + '.' + (STYL if z == 'P' else K.DRZ)
                for v in (1, 2):
                    if not os.path.exists(soubor(i, n, v)): print(i, n, v, flush=True); K.uprav(src, zad, soubor(i, n, v))
        print('hotovo')
    else:
        n = int(sys.argv[3]); L = [i for i in (sys.argv[4:] or S) if len(S[i]) >= n and os.path.exists(soubor(i, n, 1))]; w, h = 480, 274
        im = Image.new('RGB', (4 * w, -(-len(L) // 2) * h)); d = ImageDraw.Draw(im)
        for k, i in enumerate(L):
            for v in (1, 2):
                x, y = (k % 2 * 2 + v - 1) * w, k // 2 * h
                if os.path.exists(soubor(i, n, v)): im.paste(Image.open(soubor(i, n, v)).convert('RGB').resize((w - 3, h - 3)), (x, y))
                d.text((x + 4, y + 3), f'{i} {n} v{v}', fill='white')
        im.save(sys.argv[2], quality=87); print(len(L))
