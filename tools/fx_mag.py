"""Temný mág (L01): 6 namalovaných póz -> plynulá animace (assets/fx/mag). Zadání póz: tools/art_batches/fx_mag.json.

Spouštět z kořene repa. Klouby jsou v souřadnicích plátna 800×900, kotva = spodní cíp roucha.
"""
import math, sys
import cv2
import numpy as np
from fx_snimky import G, vyrez, usad, uloz
W, H, KOTVA, k = 800, 900, (380, 880), .70
K = dict(zkrizene=('g5_v1', 512), rozpazeni=('g1_v1', 512), vzyvani=('g2_v2', 512), vypad1=('g3_v1', 512), vypad2=('g6_v2', 512), uder=('g7_v2', 378))
R = {n: vyrez(G + f'fx_mag_{f}.png', gain=3.)[1].astype(np.float32) for n, (f, x) in K.items()}

# Generátor maloval většině rukou jen čtyři prsty. Správná je pravá ruka z dvojitého úderu – přesadí se do ostatních póz.
def maska(tvar, body, mekko=2.):
    m = np.zeros(tvar[:2], np.float32); cv2.fillPoly(m, [np.array(body, np.int32)], 1.); return cv2.GaussianBlur(m, (0, 0), mekko)[..., None]
RUKA = [(692, 352), (740, 345), (757, 305), (785, 288), (852, 288), (852, 428), (800, 428), (768, 396), (735, 390), (692, 388)]
PRST = [(783, 350), (800, 340), (850, 344), (850, 366), (800, 368), (783, 364)]                                   # prostředník téže ruky
DARCE = R['uder'].copy()
def presad(cil, body, odkud, kam, uhel, m, zrcadlo=False, zar=1.):
    """Díl dárce (polygon) otočí kolem bodu odkud, zvětší a položí do bodu kam."""
    d = DARCE * maska(DARCE.shape, body); c, s_ = math.cos(math.radians(uhel)) * m, math.sin(math.radians(uhel)) * m; z = -1 if zrcadlo else 1
    M = np.array([[c * z, -s_ * z, 0], [s_, c, 0]], np.float32); M[:, 2] = np.array(kam) - M[:, :2] @ np.array(odkud)
    d = cv2.warpAffine(d, M, (cil.shape[1], cil.shape[0]), flags=cv2.INTER_AREA); d[..., :3] = np.minimum(d[..., :3] * zar, d[..., 3:])
    if body is RUKA:                                                                                              # žhavá záře kolem ruky
        h = cv2.GaussianBlur(d[..., 3], (0, 0), 9)[..., None] * .45; h = np.concatenate([h, h * .45, h * .08, h * .75], 2); cil = h + cil * (1 - h[..., 3:] / 255)
    return d + cil * (1 - d[..., 3:] / 255)
def bez(cil, body): return cil * (1 - maska(cil.shape, body, 1.5))
R['rozpazeni'] = presad(presad(bez(bez(R['rozpazeni'], [(756, 240), (960, 240), (960, 393), (786, 393), (756, 372)]), [(303, 240), (100, 240), (100, 389), (274, 389), (303, 372)]),
                               RUKA, (694, 370), (748, 370), -24, .88, zar=1.45), RUKA, (694, 370), (312, 368), -24, .88, True, zar=1.45)
R['vypad1'] = presad(bez(R['vypad1'], [(790, 200), (1000, 200), (1000, 380), (792, 380)]), RUKA, (694, 370), (780, 300), -5, .95, zar=1.45)
R['vypad2'] = presad(R['vypad2'], PRST, (785, 357), (400, 379), 3, .82, zar=1.35)
R['uder'] = presad(R['uder'], PRST, (785, 357), (662, 372), 14, 1.12)
F = {n: usad(R[n], (x, 1225), k, W, H, KOTVA) for n, (f, x) in K.items()}
# l, r = rameno, loket, zápěstí, prsty, cíp rukávu (l = vlevo na obrázku)
P = dict(
    zkrizene=dict(hood=(395, 92), face=(425, 160), collar=(410, 215), belt=(415, 310), panel=(425, 600), l=[(310, 210), (310, 320), (395, 245), (335, 215), (320, 480)], r=[(470, 205), (480, 310), (435, 245), (465, 220), (480, 480)]),
    rozpazeni=dict(hood=(395, 90), face=(420, 155), collar=(415, 205), belt=(415, 310), panel=(425, 605), l=[(310, 205), (270, 270), (235, 285), (165, 250), (240, 510)], r=[(450, 205), (510, 265), (555, 280), (620, 250), (545, 520)]),
    vzyvani=dict(hood=(400, 168), face=(412, 215), collar=(410, 245), belt=(415, 345), panel=(425, 610), l=[(350, 240), (300, 280), (305, 170), (310, 60), (285, 400)], r=[(450, 240), (510, 280), (500, 170), (492, 80), (505, 400)]),
    vypad1=dict(hood=(395, 90), face=(430, 160), collar=(420, 210), belt=(430, 310), panel=(440, 625), l=[(320, 250), (295, 370), (275, 420), (265, 460), (285, 500)], r=[(390, 215), (480, 235), (565, 235), (645, 220), (535, 395)]),
    vypad2=dict(hood=(395, 92), face=(420, 155), collar=(415, 205), belt=(415, 315), panel=(425, 605), l=[(305, 210), (245, 310), (275, 300), (325, 272), (245, 480)], r=[(450, 215), (510, 240), (560, 215), (630, 165), (560, 440)]),
    uder=dict(hood=(440, 92), face=(480, 165), collar=(465, 215), belt=(465, 360), panel=(445, 610), hl=((260, 500), (130, 640)), l=[(380, 215), (450, 280), (510, 275), (600, 240), (300, 340)], r=[(500, 220), (560, 270), (630, 275), (700, 270), (530, 400)]))
def usecky(p):
    o = [(p['hood'], p['face']), (p['face'], p['collar']), (p['collar'], p['belt']), (p['belt'], p['panel']), (p['panel'], (385, 870)), p.get('hl', ((290, 500), (200, 650))), ((490, 500), (520, 650)), (p['l'][0], p['r'][0])]
    for s in 'lr': q = p[s]; o += [(q[0], q[1]), (q[1], q[2]), (q[2], q[3]), (q[2], q[4])]
    return o
L = {n: usecky(p) for n, p in P.items()}; Q = [.2, .4, .6, .8]; T = [.33, .67]
uloz('mag', F, L, [('zkrizene', 'rozpazeni', [.13, .87]), ('rozpazeni', 'vzyvani', Q), ('vzyvani', 'vypad1', T), ('vypad1', 'vypad2', T), ('vypad2', 'vzyvani', T),
                   ('vzyvani', 'uder', [.2, .86]), ('uder', 'rozpazeni', [.15, .85])], KOTVA, nahled=sys.argv[1] if len(sys.argv) > 1 else None)
