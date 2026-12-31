"""Oheň, kouř, světla a blesk profilovek (AvatarFx.kt). Spouštět z kořene repa; volitelně cesta náhledu.

Oheň je simulace horkého stoupajícího plynu (rychlost + teplota, tlak přes FFT), obarvená barvami obrázku a složená
do smyčky 64 snímků: avatar_N_ohen.webp = mřížka 8×8. Obrázky bez namalovaného ohně/kouře: avatar_N_zaklad.webp.
"""
import sys
import cv2, numpy as np
from PIL import Image
R = 'app/src/main/res/drawable-nodpi/player_icon_%d.webp'; D = 'app/src/main/res/drawable-nodpi/'
src = lambda n: np.array(Image.open(R % n).convert('RGB')).astype('float32')
r_ = lambda v, a, b: np.clip((v - a) / (b - a), 0, 1)
hladce = lambda v, a, b: (lambda q: q * q * (3 - 2 * q))(r_(v, a, b))
def poly(pts, feather, w=400, h=400):
    m = np.zeros((h, w), 'uint8'); cv2.fillPoly(m, [np.array(pts, 'int32')], 255); return cv2.GaussianBlur(m, (0, 0), feather).astype('float32') / 255
def uloz(rgb, a, name): Image.fromarray(np.dstack([np.clip(rgb, 0, 255), np.clip(a, 0, 1) * 255]).astype('uint8'), 'RGBA').save(D + name, quality=90, exact=True)
def zaklad(n, p): Image.fromarray(np.clip(p, 0, 255).astype('uint8')).save(D + f'avatar_{n}_zaklad.webp', quality=93)
def zahlad(p, hole, blur=6):
    """Domaluje díru z okolí a rozmaže ji, ať nezůstanou šmouhy."""
    b = cv2.inpaint(p.astype('uint8'), (hole > 0).astype('uint8'), 5, cv2.INPAINT_TELEA).astype('float32'); k = cv2.GaussianBlur((hole > 0).astype('float32'), (0, 0), 2)[..., None]
    return b * (1 - k) + (cv2.GaussianBlur(b, (0, 0), blur) + np.random.default_rng(1).normal(0, 1.6, b.shape)) * k

N = 64
def ohen(w, h, zdroj, sila=1., chlad=1., seed=1, vitr=0.):
    """Teplota ohně: N snímků w×h ve smyčce. zdroj = maska 0–1, kde hoří."""
    s = 1.5; W, H = int(w * s), int(h * s); rng = np.random.default_rng(seed); src_ = cv2.resize(zdroj.astype('float32'), (W, H))
    u = np.zeros((H, W), 'float32'); v = u.copy(); T = u.copy(); X, Y = np.meshgrid(np.arange(W, dtype='float32'), np.arange(H, dtype='float32'))
    kx = np.fft.rfftfreq(W) * 2 * np.pi; ky = np.fft.fftfreq(H) * 2 * np.pi; K2 = kx[None] ** 2 + ky[:, None] ** 2; K2[0, 0] = 1
    adv = lambda f, k=1.: cv2.remap(f, X - u * k, Y - v * k, cv2.INTER_CUBIC, borderMode=cv2.BORDER_CONSTANT)
    PRE, BL = 150, 20; out = []
    sum_ = [cv2.resize(rng.random((H // 12 + 200, W // 12 + 2)).astype('float32'), (W, (H // 12 + 200) * 12), interpolation=cv2.INTER_CUBIC) for _ in range(2)]
    for i in range(PRE + N + BL):
        y0 = int(i * 5.5) % (sum_[0].shape[0] - H); n = sum_[0][y0:y0 + H] ; n2 = sum_[1][(y0 // 2):(y0 // 2) + H]
        T = np.maximum(T, src_ * hladce(n, .22, .75) * (1.05 + .25 * np.sin(i * .37)))
        v -= (T * .62 * sila); u += (n2 - .5) * .55 * (T > .05) + vitr * T
        # víry: drží jazyky ostré
        c = cv2.Sobel(v, cv2.CV_32F, 1, 0, scale=.125) - cv2.Sobel(u, cv2.CV_32F, 0, 1, scale=.125); m = np.abs(c)
        gx = cv2.Sobel(m, cv2.CV_32F, 1, 0, scale=.125); gy = cv2.Sobel(m, cv2.CV_32F, 0, 1, scale=.125); L = np.hypot(gx, gy) + 1e-4
        u += gy / L * c * .5; v -= gx / L * c * .5
        # tlak: plyn se nesmí hromadit
        div = (np.roll(u, -1, 1) - np.roll(u, 1, 1) + np.roll(v, -1, 0) - np.roll(v, 1, 0)) * .5
        p = np.fft.irfft2(-np.fft.rfft2(div - src_ * .05) / K2, s=(H, W)).astype('float32')
        u -= (np.roll(p, -1, 1) - np.roll(p, 1, 1)) * .5; v -= (np.roll(p, -1, 0) - np.roll(p, 1, 0)) * .5
        hl = lambda f, q: cv2.GaussianBlur(f, (0, 0), q); u, v, T = hl(adv(u), .75) * .985, hl(adv(v), .75) * .985, np.clip(hl(adv(T), .48), 0, 1.4)
        T = np.clip(T * (1 - .012 * chlad) - .011 * chlad, 0, 1.4)
        if i >= PRE: out.append(cv2.resize(T, (w, h), interpolation=cv2.INTER_AREA))
    for i in range(BL): q = (i + 1) / (BL + 1); out[i] = out[i] * q + out[N + i] * (1 - q)       # navázání smyčky
    return out[:N]
STUPNE = [(0, (96, 26, 12)), (.18, (158, 48, 18)), (.36, (214, 84, 26)), (.56, (240, 132, 44)), (.76, (252, 190, 92)), (1., (255, 236, 176))]
def barva(T):
    """Teplota → barvy obrázku; měkké schody dělají tahy štětcem."""
    q = T * 6; T = .55 * T + .45 * (np.floor(q) + hladce(q % 1, .25, .75)) / 6
    xs = [x for x, _ in STUPNE]; return np.dstack([np.interp(T, xs, [c[i] for _, c in STUPNE]) for i in range(3)])
def list_(n, T, maska, prah=(.10, .24)):
    h, w = T[0].shape; o = np.zeros((h * 8, w * 8, 4), 'float32')
    for i, t in enumerate(T): y, x = i // 8 * h, i % 8 * w; o[y:y + h, x:x + w, :3] = barva(t); o[y:y + h, x:x + w, 3] = hladce(t, *prah) * maska
    uloz(o[..., :3], o[..., 3], f'avatar_{n}_ohen.webp'); return o
okraj = lambda w, h: np.minimum.reduce([r_(np.arange(w)[None] + 0., 0, 10) * np.ones((h, 1)), r_(w - 1 - np.arange(w)[None] + 0., 0, 8) * np.ones((h, 1)), r_(np.arange(h)[:, None] + 0., 0, 26) * np.ones((1, w))])

def mag14():
    p = src(14); r, g, b = p[..., 0], p[..., 1], p[..., 2]
    teple = r_(r - b, 28, 60) * poly([(0, 0), (112, 0), (124, 60), (122, 120), (118, 150), (112, 188), (104, 214), (96, 226), (20, 226), (0, 190)], 1)
    hole = cv2.dilate((teple > .2).astype('uint8'), np.ones((7, 7))) * (np.arange(400)[:, None] < 212)
    zaklad(14, zahlad(p, hole, 9))
    w, h = 136, 232                                                                                   # oheň hoří z dlaně, prsty zůstávají před ním
    z = poly([(34, 214), (58, 204), (84, 206), (104, 218), (96, 252), (70, 264), (46, 250)], 5, w, h + 40)[:h]
    T = ohen(w, h, z, 1.05, .82, 3)
    prsty = poly([(24, 204), (44, 198), (50, 214), (58, 206), (74, 204), (78, 222), (88, 222), (98, 226), (96, 262), (20, 262)], 1.2, w, h + 40)[:h] * r_(150 - r[:h, :w], 0, 40)
    prsty = np.maximum(cv2.GaussianBlur(prsty.astype('float32'), (0, 0), .8), r_(np.arange(h)[:, None] + 0., h - 22, h) * np.ones((1, w)))
    return list_(14, T, okraj(w, h) * (1 - prsty))
def viking16():
    p = src(16); w, h = 150, 190; z = poly([(20, 178), (60, 170), (104, 172), (118, 184), (112, 189), (20, 189)], 5, w, h)
    T = ohen(w, h, z, .95, .95, 8)
    vpredu = poly([(150, 0), (102, 0), (104, 50), (120, 88), (150, 100), (140, 140), (134, 168), (112, 178), (90, 182), (50, 170), (30, 190), (150, 190)], 1.5, w, h)
    return list_(16, T, okraj(w, h) * (1 - vpredu))
def lebky():
    p = src(2); a = r_(p.mean(2), 22, 40) * poly([(30, 0), (190, 0), (180, 40), (150, 90), (130, 128), (112, 134), (96, 132), (84, 160), (72, 150), (62, 115), (36, 90)], 2)
    zaklad(2, zahlad(p, cv2.dilate((a > .12).astype('uint8'), np.ones((7, 7))), 7))
    p = src(3); hole = ((poly([(52, 0), (175, 0), (150, 44), (118, 66), (104, 88), (96, 122), (90, 142), (84, 168), (48, 130)], 1) > .5) | (poly([(236, 0), (400, 0), (400, 110), (300, 116), (285, 92), (262, 76), (240, 66)], 1) > .5)).astype('uint8')
    zaklad(3, zahlad(p, hole, 9))
def hrady():
    for n, sever in ((5, 60), (6, 45)):
        p = src(n); r, g, b = p[..., 0], p[..., 1], p[..., 2]; m = r_(r - b, 12, sever) * r_(r, 70, 130)
        if n == 6: m *= poly([(60, 60), (340, 60), (375, 230), (375, 262), (55, 262), (55, 200)], 1) * (1 - poly([(0, 190), (62, 190), (62, 300), (0, 300)], 1)) * (1 - poly([(308, 170), (400, 170), (400, 236), (308, 214)], 1)) * (1 - poly([(120, 70), (138, 70), (138, 108), (120, 108)], 1)) * (1 - poly([(292, 130), (304, 130), (304, 170), (292, 170)], 1)) * (1 - poly([(66, 118), (96, 118), (96, 138), (66, 138)], 1))
        if n == 5: m *= 1 - poly([(210, 232), (260, 236), (270, 262), (210, 262)], 1)
        ok = cv2.dilate((m > .25).astype('uint8'), np.ones((2, 2))); cnt, lab, st, _ = cv2.connectedComponentsWithStats(cv2.dilate(ok, np.ones((3, 3))))
        tma = p * np.array([.20, .24, .42]) * m[..., None] + p * (1 - m[..., None]); zaklad(n, tma)
        rng = np.random.default_rng(n); sk = rng.permutation(np.arange(cnt) % 4); o = np.zeros((800, 800, 4), 'float32')
        for s in range(4):                                                                             # okna ve 4 skupinách, každá svítí po svém
            c = np.maximum(p - tma, 0) * ((sk[lab] == s) & (lab > 0))[..., None]; c = c + cv2.GaussianBlur(c, (0, 0), 3) * .9 + cv2.GaussianBlur(c, (0, 0), 11) * 1.2
            a = np.clip(c.max(2) / 255, 0, 1); y, x = s // 2 * 400, s % 2 * 400; o[y:y + 400, x:x + 400] = np.dstack([c / np.maximum(a, 1e-3)[..., None], a])
        uloz(o[..., :3], o[..., 3], f'avatar_{n}_svetla.webp'); print(n, 'oken', cnt - 1)
def blesky():
    p = src(5); nebe = poly([(0, 0), (400, 0), (400, 275), (345, 262), (318, 240), (300, 196), (283, 236), (272, 160), (243, 118), (232, 160), (216, 118), (212, 80), (190, 18), (178, 70), (168, 118), (164, 140), (146, 90), (136, 136), (114, 125), (96, 215), (0, 250)], 1.5)
    for v, (x0, x1, y1, seed) in enumerate(((272, 322, 236, 4), (84, 52, 214, 11))):
        rng = np.random.default_rng(seed); B = np.zeros((1600, 1600), 'float32')
        def cara(a, c, sirka, hl):
            pts = [np.array(a, 'float32'), np.array(c, 'float32')]; d = np.linalg.norm(pts[1] - pts[0]) * .13
            for _ in range(6):
                q = [pts[0]]
                for i in range(len(pts) - 1): mid = (pts[i] + pts[i + 1]) / 2 + rng.normal(0, d, 2) * (1, .45); q += [mid, pts[i + 1]]
                pts = q; d *= .52
            for i in range(len(pts) - 1): cv2.line(B, tuple(int(z * 64) for z in pts[i] * 1), tuple(int(z * 64) for z in pts[i + 1]), hl, max(1, int(round(sirka * (1 - .55 * i / len(pts)) * 4))), cv2.LINE_AA, 4)
            return pts
        h = cara((x0, -4), (x1, y1), 2.1, 1.)
        for i in (14, 25, 38): e = h[i] + np.array([rng.choice([-1, 1]) * rng.uniform(26, 52), rng.uniform(30, 60)]); cara(h[i], e, 1.0, .75)
        B = cv2.resize(B, (400, 400), interpolation=cv2.INTER_AREA); g3, g12 = cv2.GaussianBlur(B, (0, 0), 3), cv2.GaussianBlur(B, (0, 0), 13)
        yy, xx = np.mgrid[0:400, 0:400]; near = np.exp(-((xx - (x0 + x1) / 2) ** 2 / 130 ** 2 + (yy - 60) ** 2 / 150 ** 2))
        mraky = r_(p.mean(2), 22, 120) ** .8 * near * 1.25                                            # mraky kolem blesku se rozsvítí zevnitř
        c = np.dstack([B * 255 + g3 * 300 + g12 * 260 + mraky * 120, B * 255 + g3 * 330 + g12 * 340 + mraky * 160, B * 255 + g3 * 460 + g12 * 620 + mraky * 235]) * nebe[..., None] + p * .35 * near[..., None] * (1 - nebe[..., None])
        a = np.clip(c.max(2) / 255, 0, 1); uloz(c / np.maximum(a, 1e-3)[..., None], a, f'avatar_5_blesk{v + 1}.webp')

co = sys.argv[2:] or ['mag14', 'viking16', 'lebky', 'hrady', 'blesky']
for c in co: globals()[c]()
if len(sys.argv) > 1:
    im = lambda n, k: np.array(Image.open(D + f'avatar_{n}_{k}.webp').convert('RGBA')).astype('float32')
    def dej(b, s, x=0, y=0, add=False, k=1.):
        b = b.copy(); h, w = s.shape[:2]; a = s[..., 3:] / 255 * k; q = b[y:y + h, x:x + w, :3]; b[y:y + h, x:x + w, :3] = np.clip(q + s[..., :3] * a, 0, 255) if add else q * (1 - a) + s[..., :3] * a; return b
    V = []; b = im(14, 'zaklad'); f = im(14, 'ohen')
    for i in (0, 4, 8, 12, 20, 28, 36, 44, 52, 60): V.append(dej(b, f[i // 8 * 232:][:232, i % 8 * 136:][:, :136])[:270, :200])
    V = [np.pad(v, ((0, 0), (0, 0), (0, 0))) for v in V]; o1 = np.hstack(V[:10])
    b = src(16); f = im(16, 'ohen'); o2 = np.hstack([dej(np.dstack([b, b[..., 0] * 0 + 255]), f[i // 8 * 190:][:190, i % 8 * 150:][:, :150], 0, 15)[:300, :300] for i in (0, 12, 24, 40, 52, 60)])
    b5 = im(5, 'zaklad'); l5 = im(5, 'svetla'); q5 = b5
    for s in range(4): q5 = dej(q5, l5[s // 2 * 400:][:400, s % 2 * 400:][:, :400], add=True, k=(1, 1, .2, 1)[s])
    b6 = im(6, 'zaklad'); l6 = im(6, 'svetla'); q6 = b6
    for s in range(4): q6 = dej(q6, l6[s // 2 * 400:][:400, s % 2 * 400:][:, :400], add=True, k=1)
    o3 = np.hstack([im(2, 'zaklad'), im(3, 'zaklad'), q5, q6, dej(q5, im(5, 'blesk1'), add=True), dej(q5, im(5, 'blesk2'), add=True)])
    pad = lambda o: np.pad(o[..., :3], ((0, 4), (0, 2400 - o.shape[1]), (0, 0)))
    Image.fromarray(np.vstack([pad(o1), pad(o2), pad(o3)]).astype('uint8')).save(sys.argv[1], quality=90)
