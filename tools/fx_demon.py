"""Démon (052): 5 namalovaných póz stejného těla -> animace (assets/fx/demon). Zadání póz: tools/art_batches/fx_demon.json.

Spouštět z kořene repa. Klouby jsou v souřadnicích plátna 800×900, kotva = spodek plamenů. Kde by se ruce při dopočítání
přelévaly přes tělo, jsou jen snímky těsně u póz a pohyb obstará rychlý přechod (stejně jako u Temného mága).
"""
import sys
import numpy as np
from fx_snimky import G, vyrez, usad, uloz
W, H, KOTVA, k = 800, 900, (380, 880), .70
K = dict(pesti='p2_v2', rev='p1_v2', vzhuru='c_v2', hod='p3_v1', dole='p0_v2')

def poza(n):
    im, p = vyrez(G + f'fx_demon_{n}.png'); a = p[..., 3] / 255; y1 = np.percentile(np.where(a > .5)[0], 99.9)   # spodek plamenů a jejich žhavý střed
    hot = (im[..., 0] > 240) & (im[..., 1] > 170) & (im[..., 2] < 190) & (np.arange(im.shape[0])[:, None] > y1 - 130) & (a > .6)
    return usad(p, (np.median(np.where(hot)[1]), y1), k, W, H, KOTVA)
# a–d = rohy (vnější oblouk, kořen), k = kořen nosu, e = brada; l, r = rameno, loket, zápěstí, drápy (l = vlevo na obrázku)
P = dict(
    pesti=dict(a=(285, 250), b=(370, 295), c=(510, 265), d=(460, 295), k=(420, 320), e=(420, 420), hrud=(400, 510), pas=(365, 680), l=[(265, 380), (195, 570), (340, 450), (370, 400)], r=[(500, 390), (570, 580), (470, 450), (460, 410)]),
    rev=dict(a=(285, 280), b=(365, 325), c=(500, 285), d=(455, 325), k=(415, 348), e=(408, 450), hrud=(395, 530), pas=(362, 690), l=[(250, 440), (150, 510), (110, 360), (75, 250)], r=[(500, 440), (610, 540), (660, 370), (700, 260)]),
    vzhuru=dict(a=(285, 295), b=(365, 340), c=(500, 300), d=(455, 340), k=(415, 362), e=(410, 455), hrud=(392, 540), pas=(362, 690), l=[(230, 420), (180, 340), (265, 190), (285, 90)], r=[(510, 410), (620, 330), (545, 190), (525, 90)]),
    hod=dict(a=(258, 262), b=(340, 310), c=(480, 270), d=(430, 310), k=(415, 340), e=(408, 410), hrud=(408, 530), pas=(410, 700), l=[(245, 400), (420, 430), (640, 350), (760, 300)], r=[(460, 360), (560, 310), (660, 230), (740, 215)]),
    dole=dict(a=(283, 262), b=(365, 310), c=(508, 275), d=(455, 310), k=(418, 330), e=(415, 425), hrud=(398, 520), pas=(365, 690), l=[(265, 420), (165, 560), (165, 680), (170, 800)], r=[(510, 420), (610, 550), (625, 660), (620, 800)]))
def usecky(p):
    o = [(p['a'], p['b']), (p['b'], p['k']), (p['c'], p['d']), (p['d'], p['k']), (p['k'], p['e']), (p['e'], p['hrud']), (p['hrud'], p['pas']), (p['pas'], (380, 870)), ((260, 700), (300, 850)), ((490, 700), (450, 850)), (p['l'][0], p['r'][0])]
    for s in 'lr': q = p[s]; o += [(q[0], q[1]), (q[1], q[2]), (q[2], q[3])]
    return o
F = {n: poza(f) for n, f in K.items()}; L = {n: usecky(p) for n, p in P.items()}
uloz('demon', F, L, [('pesti', 'rev', [.12, .88]), ('rev', 'vzhuru', [.2, .4, .6, .8]), ('vzhuru', 'hod', [.18, .86]), ('hod', 'dole', [.14, .86])], KOTVA, nahled=sys.argv[1] if len(sys.argv) > 1 else None)
