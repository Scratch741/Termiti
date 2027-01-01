"""Náhled usazení hradů a hradeb v bojišti – stejné rozměry jako Aréna ve hře (GameBattlefield.kt / CastleDamage.kt).
  python tools/hrady_usazeni.py ted <výstup.jpg>   → všech šest scén v současné podobě"""
import re, os, sys, glob
import numpy as np
from PIL import Image, ImageDraw
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__))); RES = ROOT + '/app/src/main/res/'
W, H, D = 2340, 1080, 2.8125
SCENES = ['castle_background', 'castle_background_goblin', 'castle_background_swamp', 'castle_background_winter', 'castle_background_vulcan', 'castle_background_citadela']
spec = {m[0]: tuple(map(float, m[1:])) for m in re.findall(r'R\.drawable\.(\w+) to DamageSpec\(listOf\([^)]*\), ([\d.]+)f, ([\d.]+)f, ([\d.]+)f', open(ROOT + '/app/src/main/java/com/example/termiti/CastleDamageData.kt', encoding='utf-8').read())}
sets = re.findall(r'CastleSet\("(\w+)", *R\.drawable\.\w+, *"(\w+)"', open(ROOT + '/app/src/main/java/com/example/termiti/CastleSets.kt', encoding='utf-8').read())


def bgpath(n): return (glob.glob(RES + f'drawable*/{n}.webp') + glob.glob(RES + f'drawable*/{n}.png'))[0]


def cover(im, w=W, h=H):
    s = max(w / im.width, h / im.height); im = im.resize((round(im.width * s), round(im.height * s)), Image.BICUBIC)
    x, y = (im.width - w) // 2, (im.height - h) // 2; return im.crop((x, y, x + w, y + h))


def places(w=W, h=H, d=D):
    """(stavba, hráč?, levý okraj, šířka, zem y)"""
    s = 1.45; cw, ww, gap = 110 * s * d, 52 * s * d, 3 * s * d; gy = h - 128 * d; m = 18 * d
    return [('c', True, m, cw, gy), ('w', True, m + cw + gap, ww, gy), ('w', False, w - m - cw - gap - ww, ww, gy), ('c', False, w - m - cw, cw, gy)]


def sprite(name, k, width, flip):
    sd, gv, hv = spec[name]; side = round(width * sd)
    im = Image.open(RES + f'drawable-nodpi/{name}_dmg{k}.webp').convert('RGBA').resize((side, side), Image.LANCZOS)
    return (im.transpose(Image.FLIP_LEFT_RIGHT) if flip else im), gv


def now(bg, L, R, k=0):
    a = np.asarray(bg).astype(float); yy, xx = np.mgrid[0:H, 0:W]
    P = places()
    def ell(cx, cy, r, q, al, mid=None):
        nonlocal a
        t = np.hypot(xx - cx, (yy - cy) / q) / r
        m = np.interp(t, [0, 1] if mid is None else [0, .62, 1], [al, 0] if mid is None else [al, al * .75, 0]); a = a * (1 - m[..., None])
    for c, w in ((P[0], P[1]), (P[3], P[2])):
        l = min(c[2], w[2]); r = max(c[2] + c[3], w[2] + w[3]); ell((l + r) / 2, c[4] - 2 * D, (r - l) * .62, .13, .6)
        ell(c[2] + c[3] / 2, c[4] - 3 * D, c[3] * .5, .16, .8, 1); ell(w[2] + w[3] / 2, w[4] - 3 * D, w[3] * .62, .16, .7, 1)
    im = Image.fromarray(a.clip(0, 255).astype('uint8'))
    for kind, me, x, wd, gy in P:
        n = (L if me else R)[0 if kind == 'c' else 1]; s, gv = sprite(n, k, wd, not me)
        im.paste(s, (round(x + wd / 2 - s.width / 2), round(gy - 2 * wd * spec[n][0] / 470 - gv * s.width)), s)
    return im


if __name__ == '__main__' and sys.argv[1] == 'ted':
    S = dict(sets); pick = [('castle_player_12', 'castle_player_20'), ('castle_player_10', 'castle_player_4'), ('castle_player_3', 'castle_baziny'), ('castle_player_15', 'castle_hory'), ('castle_player_24', 'castle_drak'), ('castle_player', 'castle_citadela')]
    out = Image.new('RGB', (2340, 6 * 560))
    for i, (s, (l, r)) in enumerate(zip(SCENES, pick)):
        out.paste(now(cover(Image.open(bgpath(s)).convert('RGB')), (l, S[l]), (r, S[r])).crop((0, 330, 2340, 880)), (0, i * 560))
    out.save(sys.argv[2], quality=90)


# ── Usazení ───────────────────────────────────────────────────────────────────
from PIL import ImageFilter
GEN = os.path.expanduser('~/Pictures/Generated/usazeni/')
#         trsy (list, varianta), velikost trsu, hustota, barevný nádech stavby (násobek r,g,b), sytost, síla stínu
LOOK = {
 'castle_background':          dict(trs=[('kamen', 1), ('pustina', 1), ('kamen', 2)], size=.075, dens=.95, tint=(1.10, .96, .74), sat=.78, sh=.62, bright=1.0),
 'castle_background_goblin':   dict(trs=[('savana', 1), ('savana', 2)], size=.095, dens=1.35, tint=(1.12, 1.00, .74), sat=.85, sh=.55, bright=1.5, ramp=[(18, 11, 4), (74, 44, 12), (150, 96, 28), (214, 156, 62)]),
 'castle_background_swamp':    dict(trs=[('bazina', 1), ('bazina', 2)], size=.10, dens=1.0, tint=(.74, 1.00, .94), sat=.75, sh=.62, bright=1.25),
 'castle_background_winter':   dict(trs=[('zima', 1), ('zima', 2)], size=.26, dens=1.9, flat=.42, top=.06, dark=(.13, .21, .40), tint=(.86, .97, 1.16), sat=.8, sh=.5, bright=1.0),
 'castle_background_vulcan':   dict(trs=[('kamen', 1), ('kamen', 2)], size=.085, dens=.9, tint=(1.14, .84, .76), sat=.85, sh=.7, bright=1.15),
 'castle_background_citadela': dict(trs=[('citadela', 1), ('citadela', 2)], size=.075, dens=1.3, tint=(.92, 1.0, 1.06), sat=.8, sh=.68, bright=.80)}


def blur(m, r): return np.asarray(Image.fromarray((m.clip(0, 1) * 255).astype('uint8')).filter(ImageFilter.GaussianBlur(r))).astype(float) / 255


def cut_clumps(name, v):
    """Šest trsů z jednoho listu → RGBA s průhledností podle vzdálenosti od pozadí; pata měkce mizí do země."""
    a = np.asarray(Image.open(GEN + f'trs_{name}_{v}.png').convert('RGB')).astype(float) / 255
    dark = a[:20, :20].mean() < .5; bg = np.median(a[:20].reshape(-1, 3), 0)
    if dark: al = np.clip((a.max(-1) - .16) / .25, 0, 1); rgb = a
    else:
        al = np.clip((np.abs(a - bg).max(-1) - .03) / .30, 0, 1)
        rgb = np.clip((a - bg * (1 - al[..., None])) / np.maximum(al[..., None], .05), 0, 1)
    # Barvu okrajů vzít z jádra trsu – odečtené pozadí jinak nechá kolem stébel a kamenů světlý obrys
    core = (al > .93).astype(float); w3 = blur(core, 5); fill = np.dstack([blur(rgb[..., i] * core, 5) for i in range(3)]) / np.maximum(w3, .02)[..., None]
    e = np.clip((.98 - al) / .25, 0, 1)[..., None] * np.clip(w3 * 12, 0, 1)[..., None]; rgb = np.clip(rgb * (1 - e) + fill * e, 0, 1)
    ys = np.where((al > .5).sum(1) > 4)[0]; y0, y1 = max(ys[0] - 30, 0), ys[-1] + 4
    if name == 'zima': y1 = int(ys[0] + (ys[-1] - ys[0]) * .55)
    col = (al[y0:y1] > .5).sum(0); out = []; W0 = a.shape[1]; cell = W0 / 6
    edges = [0] + [int(cell * i - cell * .25 + np.argmin(blur((col / max(col.max(), 1))[None].repeat(3, 0), 3)[1][int(cell * i - cell * .25):int(cell * i + cell * .25)])) for i in range(1, 6)] + [W0]
    for x0, x1 in zip(edges, edges[1:]):
        r, l = rgb[y0:y1, x0:x1], al[y0:y1, x0:x1].copy(); h, w = l.shape
        l *= np.interp(np.arange(h) / h, [0, .80 if name != 'zima' else .45, 1], [1, 1, 0])[:, None]
        u = np.arange(w) / w; l *= np.interp(u, [0, .07, .93, 1], [0, 1, 1, 0])[None]
        if name == 'zima': l *= (.5 - .5 * np.cos(np.pi * np.interp(u, [0, .45, .55, 1], [0, 1, 1, 0])))[None]
        out.append(Image.fromarray((np.dstack([r, l]) * 255).astype('uint8')))
    return out


_cl = {}
def clumps(scene, ground):
    if scene in _cl: return _cl[scene]
    L = []; k = LOOK[scene]
    for n, v in k['trs']:
        for c in cut_clumps(n, v):
            a = np.asarray(c).astype(float); m = a[..., 3] > 128; mean = a[m][:, :3].mean(0)
            tgt = ground * k['bright']; g = (tgt / np.maximum(mean, 8)) ** (1.0 if n != 'zima2' else .35)
            a[..., :3] = (a[..., :3] * g).clip(0, 255)
            if 'ramp' in k:      # barvy přímo z trávy na pozadí: jas trsu → přechod tmavá pata – zlaté špičky
                q = a[..., :3].mean(-1); lo, hi = np.percentile(q[m], [4, 98]); q = ((q - lo) / max(hi - lo, 1)).clip(0, 1) ** 1.25
                q *= np.interp(np.arange(len(q)) / len(q), [0, .5, .85], [1, .85, .5])[:, None]
                for i in range(3): a[..., i] = np.interp(q, np.linspace(0, 1, 4), [c[i] for c in k['ramp']])
            L.append(Image.fromarray(a.astype('uint8')))
    _cl[scene] = L; return L


def contour(al, wall=False):
    """Spodní obrys stavby po sloupcích: y, a platnost (sloupec opravdu stojí na zemi, není to převis)."""
    S = al.shape[0]; op = al > .5; any_ = op.any(0); y = np.where(any_, S - 1 - op[::-1].argmax(0), 0).astype(float)
    f = y.max(); xs = np.where(y > f - S * .012)[0]; xf = xs.mean()
    ok = any_ & (y >= f - .62 * np.abs(np.arange(S) - xf) - S * .035)
    if not wall:            # skok v obrysu hradu = okap nebo trubka ve vzduchu, ne pata
        for d in (1, -1):
            on = x = int(y.argmax())
            while 0 <= x < S:
                if ok[x]:
                    if y[x] >= y[on] - S * .05 - .3 * (abs(x - on) - 1): on = x
                    else: ok[x] = False
                x += d
    y = np.where(ok, y, np.nan); idx = np.where(ok)[0]; y = np.interp(np.arange(S), idx, y[idx])
    k = max(int(S * .012), 1); y = np.convolve(np.pad(y, k, 'edge'), np.ones(2 * k + 1) / (2 * k + 1), 'valid'); ok[:idx[0]] = False; ok[idx[-1] + 1:] = False
    return y, ok, xf


def seat(name, k, width, scene, ground, seed):
    """→ (stín RGBA pod stavbu, upravená stavba, porost před stavbou); plátno se stranou `side` + okraj P, hráčova orientace"""
    L = LOOK[scene]; s, gv = sprite(name, k, width, False); S = s.width; P = S // 3; N = S + 2 * P
    a = np.asarray(s).astype(float) / 255; al = a[..., 3]; y, ok, xf = contour(al, name.startswith('wall')); yy, xx = np.mgrid[0:S, 0:S]
    # stavba: sytost, nádech, špína a odraz země u paty
    rgb = a[..., :3]; lum = (rgb * [.3, .59, .11]).sum(-1, keepdims=True); warm = np.clip((rgb[..., :1] - rgb[..., 2:] - .28) * 4, 0, 1) * np.clip(lum * 3 - .6, 0, 1)
    q = (lum + (rgb - lum) * L['sat']) * np.array(L['tint']); q = q * (1 - warm) + rgb * warm
    up = (y[None] - yy) / S; f = np.interp(up, [0, .02, .16], [.62, .48, 0])[..., None]; gc = ground / 255
    q = q * (1 - f) + (gc * (.35 + 1.1 * lum)) * f * .92
    rng = np.random.default_rng(seed); nz = np.asarray(Image.fromarray((rng.random((S // 9, S // 5)) * 255).astype('uint8')).resize((S, S), Image.BICUBIC)).astype(float) / 255
    al2 = al * np.clip((up - (nz - .35) * .022) / .008, 0, 1)
    body = Image.fromarray((np.dstack([q.clip(0, 1), al2]) * 255).astype('uint8'))
    # stín
    pad = lambda m: np.pad(m, P); band = pad(np.where(ok[None] & (yy > y[None] - S * .05) & (yy < y[None] + S * .006), 1., 0))
    ao = np.maximum(blur(band, S * .010) * .95, blur(np.roll(band, int(S * .012), 0), S * .030) * .85)
    cast = np.zeros((N, N)); 
    for h in range(0, int(S * .62), 2):                    # řez siluety ve výšce h → posun od středu bojiště a k divákovi
        t = h / S; row = np.zeros(S); yi = (y - h).astype(int).clip(0, S - 1); row = al[yi, np.arange(S)] * ok
        dy = (y + h * .20).astype(int) + P; dx = (np.arange(S) - h * .42).astype(int) + P; g = (dx >= 0) & (dx < N) & (dy < N - 2)
        for d in (0, 1, 2): cast[dy[g] + d - 1, dx[g]] = np.maximum(cast[dy[g] + d - 1, dx[g]], row[g] * (1 - t / .62) ** .6)
    cast = blur(cast, S * .014)
    m = 1 - (1 - ao * .86) * (1 - cast * L['sh']); sc = np.array(L.get('dark', gc * .10))
    shadow = Image.fromarray((np.dstack([np.broadcast_to(sc, (N, N, 3)), m.clip(0, .93)]) * 255).astype('uint8'))
    # porost
    front = Image.new('RGBA', (N, N)); cl = clumps(scene, ground); xs = np.where(ok)[0]; x = xs[0] - S * .01; items = []
    while x < xs[-1] + S * .01:
        r = rng.random(); w = S * L['size'] * (.45 + 1.0 * r ** 1.6); xi = int(np.clip(x, xs[0], xs[-1])); items.append((y[xi] + S * (.006 + .012 * rng.random()), x, w, int(rng.integers(len(cl))), rng.random() < .5))
        x += w * (.42 + .75 * rng.random()) / L['dens']
    items.append((y[int(xf)] + S * .012, xf, S * L['size'] * .8, int(rng.integers(len(cl))), False))     # nejbližší roh stavby má trs vždy
    for (yb, x, w, c, fl) in sorted(items):
        im = cl[c]; h = min(w * im.height / im.width * L.get('flat', 1) * (.75 + .5 * rng.random()), S * L.get('top', 1)); im = im.resize((max(int(w), 2), max(int(h), 2)), Image.LANCZOS); im = im.transpose(Image.FLIP_LEFT_RIGHT) if fl else im
        # Trs patří k zemi pod svým středem: kde stavba sahá blíž k divákovi, je za ní schovaný
        ox = int(np.clip(x - w / 2 + P, 0, N - im.width)); q = np.asarray(im).astype(float); near = (y[(ox - P + np.arange(im.width)).clip(xs[0], xs[-1])] - yb) / S
        q[..., 3] *= np.interp(near, [.012, .04], [1, 0])[None]; im = Image.fromarray(q.astype('uint8'))
        front.alpha_composite(im, (ox, int(np.clip(yb - h * .86 + P, 0, N - im.height))))
    return shadow, body, front, P, gv


def seated(scene, bg, L, R, k=0):
    im = bg.convert('RGBA'); lay = []; A = np.asarray(bg).astype(float)
    for n0, (kind, me, x, wd, gy) in enumerate(places()):
        n = (L if me else R)[0 if kind == 'c' else 1]; x0 = int(x); ground = np.median(A[int(gy) - 25:int(gy) + 60, x0:int(x + wd)].reshape(-1, 3), 0)
        sh, b, f, P, gv = seat(n, k, wd, scene, ground, abs(hash((n, 1))) % 9999 if 0 else sum(map(ord, n))); S = b.width
        pos = (round(x + wd / 2 - S / 2), round(gy - 2 * wd * spec[n][0] / 470 - gv * S)); fl = (lambda i: i) if me else (lambda i: i.transpose(Image.FLIP_LEFT_RIGHT))
        lay.append((kind, fl(sh), fl(b), fl(f), pos, P))
    def put(i, x, y):
        t = Image.new('RGBA', im.size); t.paste(i, (x, y)); im.alpha_composite(t)
    for l in lay: put(l[1], l[4][0] - l[5], l[4][1] - l[5])
    for l in sorted(lay, key=lambda l: l[0] == 'w'): put(l[2], *l[4]); put(l[3], l[4][0] - l[5], l[4][1] - l[5])
    return im.convert('RGB')


if __name__ == '__main__' and sys.argv[1] == 'nove':          # nove <výstup> [složka s novými pozadími] [seed]
    from concurrent.futures import ProcessPoolExecutor
    S = dict(sets); pick = [('castle_player_12', 'castle_player_20'), ('castle_player_10', 'castle_player_4'), ('castle_player_3', 'castle_baziny'), ('castle_player_15', 'castle_hory'), ('castle_player_24', 'castle_drak'), ('castle_player', 'castle_citadela')]
    out = Image.new('RGB', (2340, 6 * 560)); sd = sys.argv[3] if len(sys.argv) > 3 else None
    for i, (s, (l, r)) in enumerate(zip(SCENES, pick)):
        p = GEN + f'{s}_{sd}.png'; p = p if sd and os.path.exists(p) else bgpath(s)
        out.paste(seated(s, cover(Image.open(p).convert('RGB')), (l, S[l]), (r, S[r])).crop((0, 330, 2340, 880)), (0, i * 560))
    out.save(sys.argv[2], quality=92)


if __name__ == '__main__' and sys.argv[1] == 'zblizka':       # zblizka <výstup> [seed] – výřezy 1:1 levé a pravé strany
    S = dict(sets); pick = [('castle_player_12', 'castle_player_20'), ('castle_player_10', 'castle_player_4'), ('castle_player_3', 'castle_baziny'), ('castle_player_15', 'castle_hory'), ('castle_player_24', 'castle_drak'), ('castle_player', 'castle_citadela')]
    out = Image.new('RGB', (1500, 6 * 420)); sd = sys.argv[3] if len(sys.argv) > 3 else None
    for i, (s, (l, r)) in enumerate(zip(SCENES, pick)):
        p = GEN + f'{s}_{sd}.png'; p = p if sd and os.path.exists(p) else bgpath(s)
        im = seated(s, cover(Image.open(p).convert('RGB')), (l, S[l]), (r, S[r])); out.paste(im.crop((0, 440, 745, 855)), (0, i * 420)); out.paste(im.crop((1595, 440, 2340, 855)), (755, i * 420))
    out.save(sys.argv[2], quality=92)


SUF = {'castle_background': 'pustina', 'castle_background_goblin': 'savana', 'castle_background_swamp': 'bazina', 'castle_background_winter': 'zima', 'castle_background_vulcan': 'sopka', 'castle_background_citadela': 'citadela'}


def ground_of(im):
    A = np.asarray(im).astype(float); gy = int(places()[0][4]); return np.median(np.concatenate([A[gy - 25:gy + 60, 50:760], A[gy - 25:gy + 60, 1580:2290]], 1).reshape(-1, 3), 0)


def ztlum(im):
    """Porost savany: suchá tráva byla světlejší a sytější než zem kolem → odbarvit, ztmavit a stáhnout světla."""
    a = np.asarray(im.convert('RGBA')).astype(float); c = a[..., :3]; L = (c @ [.3, .59, .11])[..., None]
    c = (L + (c - L) * .72) * .74; L2 = L * .74; k = np.where(L2 > 45, (45 + (L2 - 45) * .6) / np.maximum(L2, 1), 1)
    a[..., :3] = c * k; return Image.fromarray(a.clip(0, 255).astype('uint8'), 'RGBA')


if __name__ == '__main__' and sys.argv[1] == 'export':        # porost do hry (seat_*.webp) + vzhled scén do CastleSeat.kt
    lines = []
    for sc, suf in SUF.items():
        g = ground_of(cover(Image.open(bgpath(sc)).convert('RGB'))); L = LOOK[sc]; cl = clumps(sc, g); cl = (cl * 3)[:12]; CW, RT = 220, 40
        ims = [c.resize((CW, max(round(c.height * CW / c.width), 1)), Image.LANCZOS) for c in cl]; CH = max(round(i.height * .86) for i in ims) + RT
        at = Image.new('RGBA', (CW * 4, CH * 3))
        for i, c in enumerate(ims): at.paste(c.crop((0, 0, CW, min(c.height, round(c.height * .86) + RT))), (i % 4 * CW, i // 4 * CH + CH - RT - round(c.height * .86)))
        if suf == 'savana': at = ztlum(at)
        at.save(RES + f'drawable-nodpi/seat_{suf}.webp', quality=88, method=6)
        t = ', '.join(f'{v}f' for v in L['tint']); flat = f", {L['flat']}f" if 'flat' in L else ''
        dark = ', dark = 0x' + ''.join(f'{int(v * 255):02X}' for v in L['dark']) if 'dark' in L else ''
        lines.append(f"    {'else' if sc == 'castle_background' else 'R.drawable.' + sc} -> SceneLook(R.drawable.seat_{suf}, 0x{int(g[0]):02X}{int(g[1]):02X}{int(g[2]):02X}, floatArrayOf({t}), {L['sat']}f, {L['sh']}f, {L['size']}f, {L['dens']}f{flat}{dark})")
    lines.append(lines.pop(0)); f = ROOT + '/app/src/main/java/com/example/termiti/CastleSeat.kt'; s = open(f, encoding='utf-8', newline='').read(); nl = '\r\n' if '\r\n' in s else '\n'; s = s.replace('\r\n', '\n')
    a = s.index('SceneLook = when (bg) {\n') + len('SceneLook = when (bg) {\n'); b = s.index('\n}', a)
    # ručně přidané scény (bojiště kampaně) a ruční „top“ zůstanou
    key = lambda l: l.split(' -> ')[0].strip(); mine = {key(l) for l in lines}; was = {key(l): l for l in s[a:b].split('\n') if ' -> ' in l}
    lines = [l[:-1] + ', top' + was[key(l)].split(', top')[1] if ', top' in was.get(key(l), '') else l for l in lines]
    lines[-1:-1] = [l for k, l in was.items() if k not in mine]
    s = s[:a] + '\n'.join(lines) + s[b:]; open(f, 'w', encoding='utf-8', newline='').write(s.replace('\n', nl)); print('\n'.join(lines))
