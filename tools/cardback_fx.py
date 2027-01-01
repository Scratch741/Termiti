"""Přisvícení pro živé ruby karet (CardBackFx.kt): drawable-nodpi/rub_<jméno>_zar.webp (256×416), u frame_4 navíc
rub_frame_4_blesk.webp. Kreslí se přičítáním přes rub, takže stačí vybrat svítící pixely a přidat záři.
Souřadnice jsou v obrázku 512×832. Spouštět z kořene repa; [složka] = kam uložit kontrolní přehled."""
import sys, cv2, numpy as np
from PIL import Image
R = 'app/src/main/res/drawable-nodpi/card_back_%s.webp'; D = 'app/src/main/res/drawable-nodpi/'
yy, xx = np.mgrid[0:832, 0:512].astype('float32'); r_ = lambda v, a, b: np.clip((v - a) / (b - a), 0, 1); HOT = []
def kde(obl, feather=6):
    m = np.zeros((832, 512), 'float32')
    for o in obl: m = np.maximum(m, ((xx - o[0]) ** 2 + (yy - o[1]) ** 2 < o[2] ** 2) if len(o) == 3 else ((xx > o[0]) & (xx < o[2]) & (yy > o[1]) & (yy < o[3])))
    return cv2.GaussianBlur(m, (0, 0), feather)
def save(c, jm):
    c = np.clip(c, 0, 255); a = c.max(2) / 255; rgb = c / np.maximum(a, 1e-3)[..., None]
    im = np.dstack([np.clip(rgb, 0, 255), a * 255]).astype('uint8'); im = np.array(Image.fromarray(im, 'RGBA').resize((256, 416), Image.LANCZOS))
    Image.fromarray(im, 'RGBA').save(D + f'rub_{jm}.webp', quality=88, exact=True); HOT.append((jm, c))
def zar(n, vyber, obl, sila=.6, halo=1.0, jm=None):
    p = np.array(Image.open(R % n).convert('RGB')).astype('float32'); m = vyber(p[..., 0], p[..., 1], p[..., 2]) * kde(obl); c = p * m[..., None]
    save(c * sila + (cv2.GaussianBlur(c, (0, 0), 7) * .7 + cv2.GaussianBlur(c, (0, 0), 24) * 1.2) * halo, jm or n + '_zar')
def body(n, barva, mista):
    """Světlo tam, kde na obrázku žádné není (prázdné oči): (x, y, šířka, výška)."""
    m = np.zeros((832, 512), 'float32')
    for x, y, w, h in mista: d = np.hypot((xx - x) / w, (yy - y) / h); m = np.maximum(m, np.exp(-(d * 1.5) ** 2) + .33 * np.exp(-(d * .55) ** 2))
    m = np.clip(m, 0, 1); j = r_(m, .8, 1.0)[..., None]; save((np.array(barva, 'float32') * (1 - j) + np.array([255, 246, 220], 'float32') * j) * m[..., None], n + '_zar')
S = (256, 415)
svetla = lambda k=60: (lambda r, g, b: r_(np.maximum(np.maximum(r, g), b), 90, 210) * r_(np.maximum(np.maximum(r, g), b) - np.minimum(np.minimum(r, g), b), k * .4, k * 1.4))
modra = lambda r, g, b: r_(b, 110, 210) * r_(b - r, 35, 100); zelena = lambda r, g, b: r_(g, 80, 180) * r_(g - r, 10, 70)
ohen = lambda r, g, b: r_(r, 130, 220) * r_(r - b, 70, 150); fialova = lambda r, g, b: r_(b, 100, 200) * r_(b - g, 40, 100)
zar('baziny', zelena, [(*S, 96)], .5); zar('citadela', fialova, [(256, 415, 120)], .5); zar('draci_oko', ohen, [(256, 417, 99)], .35, .7)
zar('drak', ohen, [(180, 170, 330, 510)], .5); zar('fenix', ohen, [(80, 180, 430, 640)], .35, .6); zar('frame', modra, [(256, 405, 98)], .7, 1.3)
zar('frame_3', zelena, [(256, 415, 48)], .8, 1.6); zar('frame_4', modra, [(256, 415, 66)], .7, 1.4); zar('frame_4', lambda r, g, b: r_(b, 70, 130) * r_(b - r, 28, 62), [(60, 60, 452, 772)], 1.6, 1.0, 'frame_4_blesk')
zar('frame_5', fialova, [(256, 415, 100)], .5, 1.1); zar('frame_6', modra, [(256, 415, 105)], .5, .9); zar('frame_7', zelena, [(256, 415, 92)], .7, 1.3)
zar('gehenna', lambda r, g, b: r_(r, 100, 210) * r_(r - g, 60, 130), [(70, 90, 442, 742)], .5, 1.0); zar('goblin', zelena, [(256, 415, 96)], .5, 1.0)
zar('had', zelena, [(256, 415, 62)], .8, 1.5); zar('havran', lambda r, g, b: r_((r + g + b) / 3, 120, 200), [(256, 375, 112)], .25, .8)
zar('hodiny', ohen, [(195, 330, 317, 550)], .5, .8); zar('kraken', lambda r, g, b: r_((r + g + b) / 3, 110, 190), [(256, 415, 48)], .5, 1.4)
zar('krystal', fialova, [(120, 220, 392, 610)], .4, .8); zar('mag', ohen, [(40, 60, 472, 772)], .6, 1.0)
zar('mesic', lambda r, g, b: r_((r + g + b) / 3, 120, 200), [(90, 180, 420, 510)], .25, .9); zar('ruze', lambda r, g, b: r_(r, 110, 220) * r_(r - g, 60, 130), [(120, 230, 392, 500)], .35, .7)
zar('sever', modra, [(60, 160, 452, 670)], 1.0, 1.4); zar('slunce', lambda r, g, b: r_(r, 170, 235) * r_(r - b, 80, 160), [(256, 415, 190)], .35, .7)
zar('strom', lambda r, g, b: r_(g, 140, 220) * r_(g - r, 5, 50), [(70, 200, 442, 620)], .4, .9); zar('trpaslik', modra, [(130, 290, 382, 540)], .6, 1.2)
zar('duch', zelena, [(150, 85, 362, 465)], .35, .7)
zar('brana', fialova, [(188, 200, 330, 545)], .35, .6); zar('drak_vejce', ohen, [(258, 410, 92)], .35, .9)
zar('lucerna', lambda r, g, b: r_(g, 110, 210) * r_(g - b, 30, 100), [(178, 325, 334, 495)], .5, 1.1); zar('mura', ohen, [(256, 430, 190)], .6, .9)
krev = lambda r, g, b: r_(r, 90, 190) * r_(r - g, 40, 110)   # ruby za výzvy
zar('srdce', krev, [(120, 200, 392, 620)], .6, 1.1); zar('pecet', krev, [(256, 415, 150)], .45, .7); zar('kosa', krev, [(70, 230, 442, 560)], .4, .8); zar('kostky', krev, [(60, 90, 452, 742)], .6, 1.0)
body('koruna', (255, 50, 20), [(205, 478, 26, 20), (283, 478, 26, 20)]); body('kosti', (70, 190, 255), [(190, 460, 24, 20), (322, 460, 24, 20)]); body('maska', (255, 120, 40), [(196, 389, 24, 12), (312, 389, 24, 12)])
if len(sys.argv) > 1:
    W, H = 200, 325; im = Image.new('RGB', (W * 10, H * 6))
    for i, (jm, c) in enumerate(HOT):
        n = jm.rsplit('_', 1)[0]; p = np.array(Image.open(R % n).convert('RGB')).astype('float32')
        for k, q in enumerate((p, np.clip(p + c * .8, 0, 255))): im.paste(Image.fromarray(q.astype('uint8')).resize((W, H)), (i % 10 * W, (i // 10 * 2 + k) * H))
    im.save(sys.argv[1] + '/zare.jpg', quality=88)
