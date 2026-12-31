"""Pohyb malby na mapě světa: spočítá, kam se která část obrazu hýbe, a uloží to pro hru.

python -X utf8 tools/mapa_pohyb.py <malba 5840x800.png> [náhled.png]
Výstup: assets/mapa_pohyb.bin (čte MapMotion.kt). Hra kreslí malbu znovu po trojúhelnících a posouvá v nich, odkud se
bere obraz. Okraje oblastí mají posun nula, proto není vidět šev.
druh 0 = tok (posun za jeden cyklus, dvě kopie se prolínají), 1 = vítr (výkyv), 2 = vlajka, 3 = houpání lodí.
Soubor: int8 druh, int8 díl, int16 perioda*100, int16 vrcholů, int16 indexů, vrcholy (int16 x*4, y*4, int8 a*4, b*4, uint8 fáze, 0), indexy.
"""
import sys, struct
import numpy as np, cv2
W, H, TILE = 5840, 800, 5840 / 3
img = cv2.imread(sys.argv[1]); hsv = cv2.cvtColor(img, cv2.COLOR_BGR2HSV); h, s, v = [hsv[..., i].astype(int) for i in range(3)]
B, G, R = [img[..., i].astype(int) for i in range(3)]
yy, xx = np.mgrid[0:H, 0:W].astype(np.float32)

def poly(*ps):
    m = np.zeros((H, W), np.uint8)
    for p in ps: cv2.fillPoly(m, [np.array(p, np.int32)], 1)
    return m
def smooth(x): x = np.clip(x, 0, 1); return x * x * (3 - 2 * x)
def dist(m): return cv2.distanceTransform(m.astype(np.uint8), cv2.DIST_L2, 5)
def noise(size, seed):
    r = np.random.default_rng(seed).random((int(H / size) + 3, int(W / size) + 3)).astype(np.float32)
    return cv2.resize(r, (W, H), interpolation=cv2.INTER_CUBIC)
def clean(m, o, c, area):
    k = lambda n: cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (n, n))
    m = cv2.morphologyEx(cv2.morphologyEx(m.astype(np.uint8), cv2.MORPH_CLOSE, k(c)), cv2.MORPH_OPEN, k(o))
    n, lab, st, _ = cv2.connectedComponentsWithStats(m); keep = np.isin(lab, [i for i in range(1, n) if st[i, 4] >= area]); return keep.astype(np.uint8)

chunks = []; view = np.zeros((H, W, 3), np.float32)
seam = np.minimum(np.abs(xx - TILE), np.abs(xx - 2 * TILE)); seam = smooth(seam / 16)   # díly mapy jsou samostatné obrázky
taken = np.zeros((H, W), np.uint8); fields = []
def layer(kind, period, cell, ax, ay, phase, col):
    # Kde už se hýbe důležitější vrstva, tam další nesahá – jinak by si navzájem překreslovaly obraz
    global taken
    if taken.any(): k = smooth((dist(1 - taken) - cell) / 12); ax, ay = ax * k, ay * k
    ax, ay = (ax * seam).astype(np.float32), (ay * seam).astype(np.float32)
    taken |= cv2.dilate((np.hypot(ax, ay) > .12).astype(np.uint8), np.ones((cell * 2 + 1,) * 2)); fields.append((kind, period, ax, ay, phase.astype(np.float32)))
    amp = np.hypot(ax, ay); view[..., :] += np.clip(amp / max(amp.max(), 1e-3), 0, 1)[..., None] * np.array(col, np.float32)
    gx, gy = np.arange(0, W + 1, cell), np.arange(0, H + 1, cell)
    X, Y = np.meshgrid(np.clip(gx, 0, W - 1), np.clip(gy, 0, H - 1))
    a, b, p = ax[Y, X], ay[Y, X], phase[Y, X] % 1.0; on = np.hypot(a, b) > .12
    cells = on[:-1, :-1] | on[1:, :-1] | on[:-1, 1:] | on[1:, 1:]
    for t in range(3):
        for x0 in range(int(t * TILE // 240) * 240, int((t + 1) * TILE) + 1, 240):
            js, is_ = np.nonzero(cells); cx = is_ * cell + cell / 2
            sel = (cx >= max(x0, t * TILE)) & (cx < min(x0 + 240, (t + 1) * TILE)); idx = {}; vs = []; ind = []
            for j, i in zip(js[sel], is_[sel]):
                q = []
                for jj, ii in ((j, i), (j, i + 1), (j + 1, i), (j + 1, i + 1)):
                    if (jj, ii) not in idx:
                        idx[jj, ii] = len(vs); vs.append((gx[ii] * 4, gy[jj] * 4, a[jj, ii], b[jj, ii], p[jj, ii]))
                    q.append(idx[jj, ii])
                ind += [q[0], q[1], q[2], q[1], q[3], q[2]]
            if ind: chunks.append((kind, t, period, vs, ind))

# ── Lodě na vlnách ── (střed, poloměry)
ax = np.zeros((H, W), np.float32); ay = ax.copy(); ph = ax.copy()
for x, y, rx, ry in [(540, 465, 62, 74), (735, 575, 70, 66), (2030, 560, 0, 0), (2115, 560, 66, 72), (2240, 640, 46, 60), (4870, 550, 60, 62), (5030, 505, 34, 36), (5085, 560, 50, 52), (5180, 635, 48, 52)]:
    if rx: k = smooth((1 - np.hypot((xx - x) / rx, (yy - y) / ry)) * 2.4); m = k > 0; ay[m] = 2.0 * k[m]; ax[m] = (1.6 * k * (y + ry * .55 - yy) / ry)[m]; ph[m] = (x * .0137) % 1
layer(3, 4.2, 8, ax, ay, ph, (1, 0, 1))

# ── Praporky ── (žerď / závěs x, y → volný konec x, y, šířka)
ax = np.zeros((H, W), np.float32); ay = ax.copy(); ph = ax.copy()
for x0, y0, x1, y1, w in [(3201, 430, 3240, 443, 15), (3283, 394, 3309, 415, 15), (3341, 396, 3365, 400, 13), (3343, 400, 3346, 436, 9), (3297, 486, 3298, 526, 8), (3357, 563, 3357, 606, 15), (3424, 544, 3424, 568, 9), (3544, 466, 3545, 506, 13), (3613, 454, 3613, 490, 9), (3674, 476, 3675, 528, 13), (3643, 532, 3644, 566, 9), (3555, 604, 3555, 632, 9), (543, 403, 558, 414, 9),
                         (4016, 270, 4016, 286, 9), (4117, 270, 4117, 286, 10)]:
    l = np.hypot(x1 - x0, y1 - y0); ux, uy = (x1 - x0) / l, (y1 - y0) / l; t = ((xx - x0) * ux + (yy - y0) * uy) / l; c = np.abs(-(xx - x0) * uy + (yy - y0) * ux)
    k = smooth(t * 1.1 + .08) * smooth((1.28 - t) * 4) * smooth((w * .5 + 6 - c) / 5) * (t > -.05) * min(4.2, l * .11); m = k > 0
    ax[m] = (-uy * k + ux * k * .15)[m]; ay[m] = (ux * k + uy * k * .15)[m]; ph[m] = (t * .95 + x0 * .013)[m]
layer(2, 2.5, 3, ax, ay, ph, (0, .3, 1))

# ── Plameny ── [x, spodek, šířka, výška]
FIRE = [(4256, 108, 84, 100), (4133, 366, 74, 44), (4405, 312, 44, 26), (4068, 298, 24, 32), (2338, 405, 100, 48), (418, 696, 12, 18), (505, 256, 12, 16), (536, 262, 14, 14), (557, 254, 12, 14), (845, 190, 14, 18), (4132, 700, 44, 26), (4228, 700, 44, 26), (1231, 519, 14, 16)]
ax = np.zeros((H, W), np.float32); ay = ax.copy(); wob = noise(14, 9) - .5
for x, y, w, hh in FIRE:
    e = np.maximum(np.abs(xx - x) / (w / 2), np.abs(yy - (y - hh / 2)) / (hh / 2)); k = smooth((1 - e) * 2.6) * hh * .24
    ay -= k; ax += k * wob * 1.1
layer(0, 1.05, 4, ax, ay, noise(26, 10), (1, .8, 0))
# kouř nad sadem a nad sopkou
ax = np.zeros((H, W), np.float32); ay = ax.copy()
for x, y, rx, ry, dx, dy in ((2362, 352, 42, 30, 14, -11), (4180, 160, 16, 26, 3, -10), (4408, 95, 34, 40, 7, -14), (4330, 38, 45, 34, 12, -14), (4180, 38, 45, 34, -8, -12)):
    k = smooth((1 - np.hypot((xx - x) / rx, (yy - y) / ry)) * 1.8); ax += k * dx; ay += k * dy
layer(0, 3.6, 6, ax, ay, noise(50, 11), (.6, .6, .6))

# ── Vír portálu ──
q = np.hypot((xx - 5768) / 40, (yy - 197) / 52); k = smooth((1.12 - q) * 4) * smooth((q - .3) * 4) * 15; L = np.hypot((xx - 5768) / 40, (yy - 197) / 52) + 1e-3
layer(0, 1.9, 5, -(yy - 197) / 52 / L * k * .8, (xx - 5768) / 40 / L * k, noise(40, 13), (.6, 0, 1))

# ── Stromy a obilí ve větru ──
FOREST = [[(480, 230), (560, 205), (640, 235), (760, 225), (800, 270), (840, 290), (770, 320), (765, 360), (780, 375), (700, 385), (610, 330), (560, 300), (590, 270), (480, 262)], [(845, 225), (960, 215), (1010, 240), (985, 310), (930, 390), (840, 375), (800, 330), (860, 295)],
          [(2430, 370), (2490, 362), (2545, 385), (2535, 415), (2440, 420)], [(2360, 565), (2500, 500), (2560, 530), (2550, 560), (2450, 615), (2380, 600)], [(2235, 390), (2270, 380), (2275, 415), (2235, 418)], [(1880, 330), (2090, 290), (2080, 375), (1960, 390), (1890, 380)],
          [(2585, 425), (2630, 420), (2670, 460), (2640, 482), (2600, 460)], [(2960, 545), (3070, 520), (3170, 560), (3180, 610), (3100, 608), (2970, 590)], [(3225, 285), (3420, 272), (3430, 305), (3240, 315)], [(3510, 230), (3540, 235), (3560, 290), (3515, 300)], [(3630, 180), (3650, 180), (3660, 285), (3630, 290)]]
tree = np.zeros((H, W), np.float32)
for p in FOREST: tree = np.maximum(tree, 2.6 * smooth(dist(poly(p)) / 14))
for x, y, hh, w in [(565, 200, 48, 18), (578, 205, 50, 18), (603, 205, 42, 16), (630, 228, 48, 18), (652, 230, 38, 16), (752, 238, 34, 18), (938, 215, 36, 18), (973, 225, 36, 18), (1248, 218, 32, 16), (1185, 262, 44, 20), (1217, 292, 44, 22), (1318, 262, 36, 18), (1387, 212, 28, 16), (1388, 288, 38, 18), (1412, 236, 34, 16), (1436, 230, 40, 16), (1452, 222, 30, 14),
                  (2215, 520, 56, 20), (2068, 408, 46, 24), (4595, 610, 80, 12), (4537, 330, 40, 10), (5052, 310, 42, 9), (5069, 310, 42, 9), (5712, 428, 46, 9), (5702, 428, 34, 9), (4439, 250, 44, 13), (3085, 610, 46, 20), (3160, 612, 50, 20), (4688, 432, 36, 20)]:
    up = np.clip((y - yy) / hh, 0, 1.15); tree = np.maximum(tree, 3.4 * up ** 1.3 * smooth((1.35 - np.abs(xx - x) / w) * 2) * smooth((1.35 - (y - yy) / hh) * 4))
for x, y, rx, ry in ((665, 280, 34, 34), (901, 275, 18, 13), (937, 272, 20, 20), (535, 252, 46, 28), (525, 308, 46, 22)): tree *= smooth((np.hypot((xx - x) / rx, (yy - y) / ry) - 1) * 2.5)   # stavby stojí
layer(1, 3.3, 6, tree, tree * .12, xx / 210 + yy / 300 + noise(30, 12) * .35, (0, .5, 0))
wheat = poly([(5225, 245), (5330, 325), (5340, 350), (5420, 300), (5250, 245)], [(5290, 245), (5370, 222), (5530, 240), (5560, 258), (5450, 278), (5400, 268)], [(5410, 330), (5500, 295), (5600, 262), (5740, 320), (5755, 370), (5690, 395), (5600, 330), (5540, 370), (5490, 410), (5410, 385)])
layer(1, 2.6, 8, 3.2 * smooth(dist(wheat) / 12), np.zeros((H, W), np.float32), xx / 130 - yy / 90, (1, 1, 0))

# ── Láva ── (mapa směrů: nejbližší úsek proudu)
hot = (R > 88) & (R > 1.75 * G) & (R > 2.1 * B) | (R > 170) & (G > 90) & (B < 120)
LAVA = [[(4253, 112), (4251, 150), (4249, 175), (4257, 200), (4268, 243)], [(4263, 108), (4285, 145), (4305, 175), (4345, 215), (4395, 240)], [(4272, 105), (4300, 125), (4330, 155)],
        [(4238, 108), (4222, 140), (4205, 160)], [(4232, 105), (4210, 125), (4196, 150)], [(4210, 190), (4195, 200), (4185, 218)], [(4296, 262), (4252, 288), (4315, 316), (4290, 330), (4230, 340), (4172, 352)], [(4290, 330), (4325, 340), (4355, 347)],
        [(4125, 380), (4145, 392), (4100, 405), (4095, 420), (4150, 440), (4160, 455), (4110, 478), (4165, 496)], [(3917, 500), (3922, 560), (3928, 640), (3935, 700), (3945, 799)], [(4504, 590), (4508, 650), (4515, 695)]]
near = np.full((H, W), 1e9, np.float32); lx = np.zeros((H, W), np.float32); ly = np.zeros((H, W), np.float32)
for line in LAVA:
    for (x0, y0), (x1, y1) in zip(line, line[1:]):
        l = np.hypot(x1 - x0, y1 - y0); ux, uy = (x1 - x0) / l, (y1 - y0) / l
        t = np.clip((xx - x0) * ux + (yy - y0) * uy, 0, l); dd = np.hypot(xx - x0 - t * ux, yy - y0 - t * uy); m = dd < near
        near[m] = dd[m]; lx[m] = ux; ly[m] = uy
stream = clean(hot & (near < 24), 1, 5, 40); lx, ly = [cv2.GaussianBlur(f, (0, 0), 4) for f in (lx, ly)]
A = 15 * smooth(cv2.GaussianBlur(cv2.dilate(stream, np.ones((5, 5))).astype(np.float32), (0, 0), 2.2) * 1.25)
layer(0, 2.6, 4, lx * A, ly * A, noise(60, 8), (1, .4, 0))

# ── Plyn nad Kerningem ──
zone = poly([(4470, 170), (4600, 90), (5060, 90), (5070, 420), (4980, 420), (4960, 460), (4700, 470), (4640, 440), (4470, 440)])
gas = ((h >= 58) & (h <= 88) & (s > 45) & (G > R + 9) & (G >= B) & (v > 52) & (zone > 0)); gas = clean(gas, 7, 9, 500); d = dist(gas)
A = np.minimum(56, d * 2.0); sw = noise(90, 5) - .5
layer(0, 5.5, 8, cv2.GaussianBlur((.55 + sw * 1.5) * A, (0, 0), 3), cv2.GaussianBlur(-(.75 + (noise(80, 6) - .5)) * A, (0, 0), 3), noise(120, 7), (0, 1, 0))

# ── Voda ──
sea = poly([(0, 205), (260, 235), (350, 300), (420, 380), (560, 365), (620, 420), (560, 450), (900, 540), (905, 630), (960, 690), (1300, 720), (1700, 735), (2050, 700), (2050, 640), (1860, 440), (2060, 425), (2230, 440), (2190, 500), (2240, 580), (2370, 620), (2480, 685), (2800, 660), (2960, 610), (3110, 640), (3170, 700), (3480, 745), (3780, 700), (3800, 800), (0, 800)],
           [(4200, 800), (4300, 720), (4480, 720), (4520, 690), (4640, 690), (4800, 650), (4740, 580), (4900, 480), (5010, 440), (5080, 400), (5060, 330), (5140, 270), (5150, 330), (5150, 400), (5040, 460), (5100, 500), (5380, 640), (5400, 700), (5600, 720), (5720, 620), (5760, 480), (5839, 440), (5839, 799)],
           [(5560, 160), (5640, 145), (5720, 145), (5720, 215), (5600, 200)])
teal = ((h >= 80) & (h <= 112) & (s > 70) & (G > R + 4) & (B > R + 6) & (sea > 0)); foam = ((s < 110) & (v > 105) & (B >= R - 6) & (sea > 0))
near = cv2.dilate(teal.astype(np.uint8), np.ones((7, 7))) > 0
water = clean(teal | (foam & near), 5, 5, 260); d = dist(water)
n1, n2 = noise(150, 1) - .5, noise(110, 2) - .5
land = cv2.GaussianBlur(np.minimum(d, 60), (0, 0), 7); gx = cv2.Sobel(land, cv2.CV_32F, 1, 0, ksize=3); gy = cv2.Sobel(land, cv2.CV_32F, 0, 1, ksize=3); L = np.hypot(gx, gy) + 1e-3
shore = np.exp(-d / 26)                                    # u břehu se vlny valí k zemi, dál táhnou s větrem
fx = (.8 + n1 * 1.4) * (1 - shore) - gx / L * shore * .8; fy = (.42 + n2 * 1.6) * (1 - shore) - gy / L * shore * .8
river = poly([(4990, 440), (5060, 400), (5060, 340), (5150, 280), (5150, 330), (5150, 400), (5040, 450)]) > 0
fx = np.where(river, -.45, fx); fy = np.where(river, .8, fy)
fx, fy = [cv2.GaussianBlur(f.astype(np.float32), (0, 0), 5) for f in (fx, fy)]
A = np.minimum(36, d * 1.6)
layer(0, 4.4, 8, fx * A, fy * A, noise(130, 3), (0, 1, 1))

# hřebínky vln pro hru: náhodná místa na volné vodě, dál od sebe
import json
rng = np.random.default_rng(5); free = (d > 13) & (taken * 0 + (np.hypot(fields[-1][2], fields[-1][3]) > 5) > 0); pts = []
for _ in range(60000):
    x, y = rng.integers(8, W - 8), rng.integers(240, H - 6)
    if free[y, x] and all(abs(x - a) > 46 or abs(y - b) > 21 for a, b, _s in pts): pts.append((int(x), int(y), int(9 + 13 * (y / H) ** 2 + rng.integers(0, 13))))
F = 'app/src/main/assets/mapa_fx.json'; e = [json.loads(q.rstrip(',')) for q in open(F, encoding='utf8').read().split('\n')[1:-2]]; e = [q for q in e if q[0] != 'crest'] + [['crest', 'CFE9E6', pts]]
open(F, 'w', encoding='utf8', newline='\n').write('[\n' + ',\n'.join(' ' + json.dumps(q) for q in e) + '\n]\n'); print(len(pts), 'vlnek')

# ── Mraky na obloze ──
sky = [(0, 95), (120, 85), (220, 95), (330, 95), (400, 68), (450, 88), (540, 70), (590, 38), (640, 72), (760, 75), (860, 45), (900, 18), (950, 60), (1050, 55), (1105, 10), (1160, 55), (1300, 60), (1450, 70), (1540, 90), (1590, 95), (1645, 62), (1700, 100), (1760, 145), (1850, 165), (1960, 150), (2080, 145), (2230, 105), (2330, 85), (2390, 48), (2460, 90), (2620, 130), (2760, 130), (2780, 50), (2800, 130), (2850, 120), (2895, 60), (2904, 0), (2912, 60), (2960, 110), (3060, 100), (3140, 105), (3270, 28), (3350, 80), (3440, 110), (3570, 110), (3590, 80), (3612, 15), (3640, 80), (3700, 100), (3800, 85), (4120, 82), (4180, 50), (4200, 0), (4340, 0), (4360, 60), (4500, 82), (4620, 65), (4730, 45), (4800, 62), (4890, 28), (4960, 70), (5040, 50), (5100, 65), (5160, 40), (5230, 65), (5325, 24), (5420, 65), (5560, 75), (5700, 85), (5770, 95), (5785, 60), (5820, 0)]
d = dist(poly([(-9, -60)] + sky + [(5839, 0), (5839, -60)])); d[:2] = d[2]
A = np.minimum(46, np.maximum(d - 3, 0) * 1.5)
top = smooth(yy / 10); layer(0, 17, 16, A * 1.0, A * .06 * top, noise(420, 4), (.5, .4, .2))

with open('app/src/main/assets/mapa_pohyb.bin', 'wb') as f:
    f.write(struct.pack('>i', len(chunks))); tot = 0
    for kind, t, per, vs, ind in chunks:
        assert len(vs) < 32768; tot += len(vs)
        f.write(struct.pack('>bbhhi', kind, t, int(per * 100), len(vs), len(ind)))
        for x, y, a, b, p in vs: f.write(struct.pack('>hhbbBx', x, y, *[int(np.clip(round(float(q) * 2.5), -127, 127)) for q in (a, b)], int(p * 255)))
        f.write(np.array(ind, '>i2').tobytes())
import os; print(len(chunks), 'částí', tot, 'vrcholů', os.path.getsize('app/src/main/assets/mapa_pohyb.bin') // 1024, 'kB')

def frame(im, t, box):
    """Výřez jednoho snímku stejnými vzorci jako MapMotion.kt, pro kontrolu bez telefonu."""
    x0, y0, x1, y1 = box; q_ = np.s_[y0:y1, x0:x1]; out = im[q_].copy(); X, Y = xx[q_], yy[q_]
    look = lambda dx, dy: cv2.remap(im, np.clip(X + dx, 0, W - 1), np.clip(Y + dy, 0, H - 1), cv2.INTER_LINEAR)
    for kind, T, ax, ay, ph in fields:
        ax, ay, ph = ax[q_], ay[q_], ph[q_]; on = np.hypot(ax, ay) > .02
        if not on.any(): continue
        if kind == 0:
            p = ((t / T + ph) % 1).astype(np.float32); q = (p + .5) % 1; w = (1 - np.abs(2 * p - 1))[..., None]
            r = look(-ax * (p - .5), -ay * (p - .5)) * w + look(-ax * (q - .5), -ay * (q - .5)) * (1 - w)
        else:
            u = 2 * np.pi * (t / T - ph)
            k = (np.sin(u) if kind > 1 else (.3 + .7 * np.maximum(0, np.sin(.5 * t - ph * .9)) ** 2) * (np.sin(u) + .35 * np.sin(2.3 * u))).astype(np.float32)
            r = look(-ax * k, -ay * k)
        out[on] = r[on]
    return out.astype(np.uint8)
if len(sys.argv) > 2: cv2.imwrite(sys.argv[2], np.clip(img * .55 + view[..., ::-1] * 120, 0, 255).astype(np.uint8))
if len(sys.argv) > 3:
    from PIL import Image
    for n, box in {'lava': (3860, 0, 4560, 400), 'kerning': (4460, 90, 5160, 620), 'draunn': (2020, 280, 2720, 720), 'guard': (3170, 370, 3720, 660), 'more': (0, 330, 900, 800)}.items():
        g = [Image.fromarray(frame(img, i / 8, box)[..., ::-1]) for i in range(24)]
        g[0].save(f'{sys.argv[3]}/{n}.webp', save_all=True, append_images=g[1:], duration=125, loop=0, quality=70, method=0); np.save(f'{sys.argv[3]}/{n}.npy', np.stack([np.asarray(x) for x in g]))
