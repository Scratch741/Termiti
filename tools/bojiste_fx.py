"""Náhled a kontrola oživených bojišť (assets/bojiste_fx.json). Stejné vzorce jako BattlefieldFx.kt.
  python -X utf8 tools/bojiste_fx.py kontrola
  python -X utf8 tools/bojiste_fx.py body <výstup.jpg> <id>…       značky efektů přes malbu
  python -X utf8 tools/bojiste_fx.py snimky <výstup.jpg> <id>…     malba a vedle ní snímek se silným okamžikem
  python -X utf8 tools/bojiste_fx.py video <složka> <id>…          pohyblivý .webp (5 s)"""
import sys, json, math, random, os
from concurrent.futures import ProcessPoolExecutor
import numpy as np
from PIL import Image, ImageDraw, ImageFont
J = 'app/src/main/assets/bojiste_fx.json'; W, H = 1200, 400; TAU = 2 * math.pi; sin, cos = math.sin, math.cos
POCET = dict(fire=3, light=3, pulse=3, smoke=5, mist=3, snow=1, rain=2, embers=5, motes=3, bolt=3, water=0, falls=4, grass=0, birds=5, lava=0)
HOT, FL = (255, 226, 160), (255, 122, 43)
def bg(k, w=W): return Image.open(f'app/src/main/res/drawable-nodpi/castle_background_{k}.webp').convert('RGB').resize((w, w // 3), Image.LANCZOS)
def roz(e):
    n = [v for v in e[1:] if isinstance(v, (int, float))]; c = [v for v in e[1:] if isinstance(v, str)]; p = [v for v in e[1:] if isinstance(v, list)]
    return e[0], n, tuple(bytes.fromhex(c[0])) if c else (255, 255, 255), p[0] if p else []
def kontrola():
    D = json.load(open(J, encoding='utf8')); ch = 0
    for k, a in D.items():
        assert os.path.exists(f'app/src/main/res/drawable-nodpi/castle_background_{k}.webp'), k
        cena = 0
        for e in a:
            K, n, c, p = roz(e); bad = K not in POCET or len(n) != POCET[K] or (K in ('water', 'grass') and len(p) < 3) or (K == 'lava' and any(len(q) != 3 for q in p))
            if bad: ch += 1; print('CHYBA', k, e)
            cena += dict(fire=9, light=1, pulse=1, smoke=5, mist=5, bolt=1, falls=17).get(K, len(p) if K == 'lava' else 0) + (n[4] if K == 'embers' and not bad else 0)
            if K in ('water', 'grass'): xs, ys = zip(*p); cena += (max(xs) - min(xs)) * (max(ys) - min(ys)) / 144 * .7
        print(f'{k:16} efektů {len(a):3}  kreslení ~{cena:.0f}')
    print('chyb', ch); return ch
class P:
    def __init__(s, k): s.o = np.asarray(bg(k), np.float32); s.a = s.o.copy()
    def el(s, x, y, rx, ry, c, al, plus=False):
        al = min(al, 1)
        if al <= .005 or rx <= 0 or ry <= 0: return
        x0, x1, y0, y1 = max(0, int(x - rx)), min(W, int(x + rx) + 2), max(0, int(y - ry)), min(H, int(y + ry) + 2)
        if x0 >= x1 or y0 >= y1: return
        yy, xx = np.mgrid[y0:y1, x0:x1]; m = np.clip(1 - np.hypot((xx - x) / rx, (yy - y) / ry), 0, 1)[..., None] * al; v = s.a[y0:y1, x0:x1]
        s.a[y0:y1, x0:x1] = np.minimum(255, v + np.array(c) * m) if plus else v * (1 - m) + np.array(c) * m
    def dot(s, x, y, r, c, al): s.st(x - .01, y, x + .01, y, 2 * r, c, al)
    def st(s, x0, y0, x1, y1, w, c, al):
        al = min(al, 1)
        if al <= .005: return
        a, b, d, e = int(min(x0, x1) - w - 1), int(max(x0, x1) + w + 2), int(min(y0, y1) - w - 1), int(max(y0, y1) + w + 2); a, b, d, e = max(0, a), min(W, b), max(0, d), min(H, e)
        if a >= b or d >= e: return
        yy, xx = np.mgrid[d:e, a:b]; L = max(1e-6, (x1 - x0) ** 2 + (y1 - y0) ** 2); t = np.clip(((xx - x0) * (x1 - x0) + (yy - y0) * (y1 - y0)) / L, 0, 1)
        m = np.clip(w / 2 + .5 - np.hypot(xx - x0 - t * (x1 - x0), yy - y0 - t * (y1 - y0)), 0, 1)[..., None] * min(1, w) * al; s.a[d:e, a:b] = s.a[d:e, a:b] * (1 - m) + np.array(c) * m
    def sway(s, p, t, sila):
        im = Image.new('L', (W, H)); ImageDraw.Draw(im).polygon([tuple(q) for q in p], fill=255); M = np.asarray(im) > 0
        x0, x1, y0, y1 = int(min(q[0] for q in p)), int(max(q[0] for q in p)), int(min(q[1] for q in p)), int(max(q[1] for q in p)); y = y0
        while y < y1:
            h = min(6, y1 - y); amp = (1.6 + 3.4 * min(1, max(0, (y - 190) / 160))) * sila; x = x0
            while x < x1:
                w = min(24, x1 - x); g = .6 + .4 * sin(t * .9 - x / 260); dx = amp * g * (sin(t * 2.6 - x / 150 + y / 37) + .35 * sin(t * 5.3 - x / 60 + y / 11)); a = np.arange(max(0, x + round(dx)), min(W, x + w + 1 + round(dx)))
                if len(a): z = np.clip(a - dx, 0, W - 1.001); f = (z % 1)[None, :, None]; i = z.astype(int); r = s.o[y:y + h, i] * (1 - f) + s.o[y:y + h, i + 1] * f; m = M[y:y + h, a][..., None]; s.a[y:y + h, a] = np.where(m, r, s.a[y:y + h, a])
                x += 24
            y += 6
rise = lambda p: min(1, p / .15) * (1 - p)
edge = lambda p: min(1, p / .12) * min(1, (1 - p) / .12)
def snimek(k, t, blesk=None, E=None):
    s = P(k)
    for j, e in enumerate(E if E is not None else json.load(open(J, encoding='utf8'))[k]):
        K, n, c, p = roz(e); R = random.Random(len(k) * 1000 + j); ph = R.random() * TAU; q6 = lambda m: [[R.random() for _ in range(6)] for _ in range(int(m))]
        L = lambda x, y, r, c, a: s.el(x, y, r, r, c, a, True)
        G = lambda x, y, r, c, a: s.el(x, y, r, r, c, a)
        if K == 'fire':
            x, y, r = n; f = .5 + .22 * sin(t * 7.1 + ph) + .16 * sin(t * 12.7 + ph * 2) + .1 * sin(t * 19.3 + ph * 3); L(x, y, r * (2.4 + .6 * f), FL, .14 + .22 * f)
            for i in range(4): q = (t * (1.1 + .13 * i) + i * .25 + ph) % 1; L(x + sin(ph + i * 2.4 + t * 3) * r * .35 * (1 - q), y + r * (.5 - 1.7 * q), r * (.75 - .45 * q), HOT if i % 2 else FL, .45 * rise(q))
            if r >= 6:
                for i in range(4): q = (t / 2.1 + i * .27 + ph) % 1; s.dot(x + sin(i * 2.4 + ph + q * 6) * r * (.4 + .8 * q), y - r * (.6 + 3.4 * q), .9, HOT, .85 * rise(q))
        elif K == 'light': f = .5 + .25 * sin(t * 2.3 + ph) + .15 * sin(t * 5.9 + ph * 2) + .1 * sin(t * 11.3 + ph * 3); L(n[0], n[1], n[2] * (1.7 + .5 * f), c, .08 + .4 * f)
        elif K == 'pulse': f = .5 + .35 * sin(t * 1.1 + ph) + .15 * sin(t * 2.7 + ph * 2); L(n[0], n[1], n[2] * (1.5 + .4 * f), c, .05 + .24 * f)
        elif K == 'smoke':
            for i in range(5): q = (t / 7.5 + ph + i / 5) % 1; G(n[0] + (n[3] * 1.1 * q + sin(q * 5.2 + ph + i) * n[3] * .35) * q, n[1] - n[2] * q, n[3] * (.5 + 1.2 * q), c, .42 * n[4] * rise(q))
        elif K == 'mist':
            h = (n[1] - n[0]) / 2
            for i in range(5): q = (t * (.011 + .004 * (i % 3)) + i * .2 + ph) % 1; s.el(-200 + 1600 * q, n[0] + h * (.7 + .6 * (i * .37 % 1)) + sin(t * .3 + i) * 2, 170 + 40 * (i % 2), h, c, .36 * n[2] * edge(q))
        elif K == 'snow':
            for q in q6(n[0]): d = q[0] ** 2; s.dot((q[3] * 1300 + t * (14 + 40 * d + q[2] * 18) + sin(t * (.6 + q[4] * 1.6) + q[5] * TAU) * (3 + q[4] * 9)) % 1300 - 50, (q[1] * 440 + t * (22 + 50 * d + q[2] * 14)) % 440 - 20, .7 + 1.7 * d, (255,) * 3, .28 + .5 * d)
        elif K == 'rain':
            for q in q6(n[0]): v = 420 + 260 * q[0]; l = 10 + 14 * q[0]; y = (q[1] * 440 + t * v) % 440 - 20; x = (q[2] * 1300 - t * v * .16) % 1300 - 50; s.st(x, y, x - l * .16, y + l, .5 + .4 * q[0], (207, 220, 232), (.22 + .32 * q[0]) * n[1])
        elif K == 'embers':
            for q in q6(n[4]): z = (t / (2.6 + q[2] * 4.5) + q[3]) % 1; x = n[0] + q[0] * (n[1] - n[0]) + (-10 + 34 * q[4]) * z + sin(t * (1 + q[5] * 2.2) + q[4] * TAU) * 7 * z; y = n[2] + q[1] * (n[3] - n[2]) - (45 + 90 * q[5]) * z; a = rise(z) * (1 - z); L(x, y, 2.6 + 3 * q[4], c, .5 * a); s.dot(x, y, .7 + .8 * q[4], HOT, .95 * a)
        elif K == 'motes':
            for q in q6(n[2]): z = (t * (.015 + .02 * q[0]) + q[1]) % 1; G(-20 + 1240 * z, n[0] + q[2] * (n[1] - n[0]) + sin(t * (.5 + q[3] * 1.2) + q[4] * TAU) * (3 + 8 * q[5]), 1.4 + 1.8 * q[5], c, (.25 + .3 * q[0]) * edge(z))
        elif K == 'bolt':
            T = 11 + 1.4 * ph; z = t + T * .55; o = int(z / T); q = z - o * T
            if blesk is not None: q = blesk
            if q < .55:
                a = 1 if q < .07 else .25 if q < .13 else .9 if q < .2 else .9 * (.55 - q) / .35; r = random.Random(o * 31 + j); s.el(n[0], n[1] + (n[2] - n[1]) * .3, 300, 110, c, .38 * a); x = n[0] - 45 + 90 * r.random(); y = n[1]; dy = (n[2] - n[1]) / 9; bw = min(1, max(.55, dy * 9 / 120))
                def B(x0, y0, x1, y1, w, a): s.st(x0, y0, x1, y1, 6 * w, c, .18 * a); s.st(x0, y0, x1, y1, 2.6 * w, c, .5 * a); s.st(x0, y0, x1, y1, w, (255,) * 3, a)
                for i in range(9):
                    X, Y = x + (r.random() - .45) * dy * 1.7, y + dy; B(x, y, X, Y, bw * (1 - .05 * i), a)
                    if r.random() < .35: B(X, Y, X + r.choice((-1, 1)) * dy * (.6 + .9 * r.random()), Y + dy * 1.3, .45 * bw, a * .7)
                    x, y = X, Y
        elif K == 'water':
            s.sway(p, t, 1.1); im = Image.new('L', (W, H)); ImageDraw.Draw(im).polygon([tuple(v) for v in p], fill=255); xs, ys = zip(*p); A, B_, C, D = min(xs), max(xs), min(ys), max(ys); m = min(26, max(8, int((B_ - A) * (D - C) / 900)))
            for _ in range(400):
                x, y, a, b = A + R.random() * (B_ - A), C + R.random() * (D - C), R.random(), R.random()
                if m and 0 <= x < W and 0 <= y < H and im.getpixel((int(x), int(y))): m -= 1; v = max(0, sin(t * (.7 + a) + b * TAU)) ** 2; w = 2.5 + 5 * a; x += sin(t * .5 + b * TAU) * 4; s.st(x - w, y, x + w, y, .7, c, .55 * v)
        elif K == 'falls':
            h = n[2] - n[1]
            for q in q6(14): z = (t * (.55 + .35 * q[0]) * min(1.6, max(.5, 90 / h)) + q[1]) % 1; x = n[0] + (q[2] - .5) * n[3]; y = n[1] + h * z * z; s.st(x, y, x, min(n[2], y + h * (.08 + .12 * z)), .5 + .6 * q[3], c, .38 * edge(z))
            for i in range(3): z = (t / 3.2 + i / 3) % 1; s.el(n[0] + (i - 1) * n[3] * .6, n[2] - 5 * z, n[3] * (.8 + 1.4 * z) + 4, 4 + 6 * z, c, .26 * rise(z))
        elif K == 'grass': s.sway(p, t, .7)
        elif K == 'birds':
            for i in range(int(n[4])): a = t * (.32 + .05 * (i % 5)) + i * 1.05; z = .55 + .45 * (i * .37 % 1); x, y = n[0] + cos(a) * n[2] * z, n[1] + sin(a) * n[3] * z + sin(a * 2.3) * 2; w = sin(t * 9 + i) * .9; s.st(x - 2.4, y - .5 + w, x, y, .7, (11, 10, 16), .8); s.st(x, y, x + 2.4, y - .5 + w, .7, (11, 10, 16), .8)
        elif K == 'lava':
            for i, q in enumerate(p): f = .5 + .35 * sin(t * (.8 + .07 * i) + i * 2.1 + ph) + .15 * sin(t * 2.9 + i); L(q[0], q[1], q[2] * (1 + .25 * f), c, .06 + .22 * f)
    return Image.fromarray(np.clip(s.a, 0, 255).astype(np.uint8))
def popis(im, x): ImageDraw.Draw(im).text((8, 4), x, fill='yellow', font=ImageFont.truetype('C:/Windows/Fonts/segoeuib.ttf', 22), stroke_width=2, stroke_fill='black'); return im
def body(k):
    im = bg(k); d = ImageDraw.Draw(im); B = dict(fire='orange', light='yellow', pulse='magenta', smoke='white', falls='cyan', bolt='red', birds='lime')
    for e in json.load(open(J, encoding='utf8'))[k]:
        K, n, c, p = roz(e)
        if K in ('fire', 'light', 'pulse'): x, y, r = n; d.ellipse((x - r, y - r, x + r, y + r), outline=B[K])
        elif K == 'smoke': d.line((n[0], n[1], n[0], n[1] - n[2]), fill='white'); d.line((n[0] - n[3], n[1], n[0] + n[3], n[1]), fill='white')
        elif K in ('falls', 'bolt'): d.line((n[0], n[1], n[0], n[2]), fill=B[K], width=2)
        elif K == 'birds': d.ellipse((n[0] - n[2], n[1] - n[3], n[0] + n[2], n[1] + n[3]), outline='lime')
        elif K in ('mist', 'motes'): d.line((0 if K == 'mist' else 12, n[0], 0 if K == 'mist' else 12, n[1]), fill='white' if K == 'mist' else 'yellow', width=5)
        elif K == 'embers': d.rectangle((n[0], n[2], n[1], n[3]), outline='red')
        elif K in ('water', 'grass'): d.polygon([tuple(q) for q in p], outline='cyan' if K == 'water' else 'lime')
        elif K == 'lava': [d.ellipse((x - r, y - r, x + r, y + r), outline='red') for x, y, r in p]
    return popis(im, k)
def dvoj(k): im = Image.new('RGB', (2 * W + 4, H)); im.paste(popis(bg(k), k), (0, 0)); im.paste(snimek(k, 7.3, .02), (W + 4, 0)); return im
def video(a):
    k, sl = a; T = json.load(open(J, encoding='utf8'))[k]; ma = any(e[0] == 'bolt' for e in T); f = [snimek(k, 3 + i / 12, max(0, i / 12 - 2) if ma and i >= 24 else 9).crop((170, 0, 1030, 397)) for i in range(60)]
    f[0].save(f'{sl}/{k}.webp', save_all=True, append_images=f[1:], duration=83, loop=0, quality=80); return k
if __name__ == '__main__':
    c = sys.argv[1]
    if c == 'kontrola': sys.exit(kontrola())
    I = sys.argv[3:]
    with ProcessPoolExecutor(6) as ex:
        if c == 'video': os.makedirs(sys.argv[2], exist_ok=True); print(*ex.map(video, [(k, sys.argv[2]) for k in I]))
        else:
            r = list(ex.map(dict(body=body, snimky=dvoj)[c], I)); o = Image.new('RGB', (r[0].width, len(r) * (H + 4)))
            for i, m in enumerate(r): o.paste(m, (0, i * (H + 4)))
            o.save(sys.argv[2], quality=88)
