"""Vrstvy pro jemné animace profilovek (AvatarFx.kt): drak bez kouře (42), svítící místa (avatar_N_zar) a masky odlesků (avatar_N_lesk). Spouštět z kořene repa."""
import cv2, numpy as np
from PIL import Image
R = 'app/src/main/res/drawable-nodpi/player_icon_%d.webp'; D = 'app/src/main/res/drawable-nodpi/'
src = lambda n: np.array(Image.open(R % n).convert('RGB')).astype('float32')
def poly(pts, feather):
    m = np.zeros((400, 400), 'uint8'); cv2.fillPoly(m, [np.array(pts, 'int32')], 255); return cv2.GaussianBlur(m, (0, 0), feather).astype('float32') / 255
def save(rgb, a, name): Image.fromarray(np.dstack([np.clip(rgb, 0, 255), np.clip(a, 0, 1) * 255]).astype('uint8'), 'RGBA').save(D + name, quality=90, exact=True)
# 42 drak: obrázek domalovaný bez kouře (kouř kreslí AvatarFx.kt z fx_kour1–4)
p = src(42); lum = p.mean(2); sat = p.max(2) - p.min(2)
reg = poly([(262, 0), (400, 0), (400, 185), (352, 215), (345, 240), (306, 242), (302, 205), (304, 120), (270, 60)], 3)
a = np.clip((lum - 30) / 62, 0, 1) * np.clip((46 - sat) / 20, 0, 1) * reg; a = cv2.GaussianBlur(a, (0, 0), 1.0)
hole = cv2.dilate((a > .06).astype('uint8'), np.ones((9, 9))) | (poly([(302, 196), (330, 188), (344, 214), (344, 238), (316, 242), (304, 226)], 1) > .4).astype('uint8'); base = cv2.inpaint(p.astype('uint8'), hole, 6, cv2.INPAINT_TELEA)
soft = cv2.GaussianBlur(base, (0, 0), 5); k = (cv2.GaussianBlur(hole.astype('float32'), (0, 0), 2) * (np.arange(400)[:, None] < 190))[..., None]
base = base * (1 - k) + soft * k; Image.fromarray(base.astype('uint8')).save(D + 'avatar_42_zaklad.webp', quality=92)

yy, xx = np.mgrid[0:400, 0:400].astype('float32')
def oblast(obl, feather=3):
    """Obdélníky (x0, y0, x1, y1) nebo kruhy (x, y, r); None = celý obrázek."""
    if obl is None: return np.ones((400, 400), 'float32')
    m = np.zeros((400, 400), 'float32')
    for o in obl:
        m = np.maximum(m, ((xx - o[0]) ** 2 + (yy - o[1]) ** 2 < o[2] ** 2) if len(o) == 3 else ((xx > o[0]) & (xx < o[2]) & (yy > o[1]) & (yy < o[3])))
    return cv2.GaussianBlur(m, (0, 0), feather)
r_ = lambda v, a, b: np.clip((v - a) / (b - a), 0, 1)
def zar(n, vyber, obl=None, halo=1.0, sila=.8):
    """Přisvícení: vybrané pixely ve vlastní barvě + měkká záře kolem. Kreslí se přičítáním, takže stačí obrázek nehýbat."""
    p = src(n); m = vyber(p[..., 0], p[..., 1], p[..., 2]) * oblast(obl); c = p * m[..., None]
    c = c * sila + (cv2.GaussianBlur(c, (0, 0), 5) * .8 + cv2.GaussianBlur(c, (0, 0), 16) * 1.3) * halo
    a = np.clip(c.max(2) / 255, 0, 1); save(c / np.maximum(a, 1e-3)[..., None], a, f'avatar_{n}_zar.webp')
def lesk(n, m): save(np.full((400, 400, 3), 255, 'float32'), m, f'avatar_{n}_lesk.webp')
ohen = lambda r, g, b: r_(r, 130, 215) * r_(r - b, 70, 140)            # oranžová a žlutá
modra = lambda r, g, b: r_(b, 120, 210) * r_(b - r, 45, 100)
fialova = lambda r, g, b: r_(b, 120, 200) * r_(b - g, 45, 95)
zelena = lambda r, g, b: r_(g, 80, 170) * r_(g - b, 25, 80)
# ohně a svíčky
p = src(44); d = np.hypot(xx - 36, yy - 195); w = r_(p[..., 0] - p[..., 2], 12, 70) / (1 + (d / 95) ** 2)
c = np.dstack([w * 1.0, w * .52, w * .16]) * 255; a = c.max(2) / 255; save(c / np.maximum(a, 1e-3)[..., None], a, 'avatar_44_zar.webp')   # kam dopadá světlo svíčky
zar(34, lambda r, g, b: r_(g, 130, 230) * r_(r - b, 60, 150), None, .5, .35); zar(2, lambda r, g, b: r_(r, 170, 235), [(96, 160, 24)], 1.6, .4)
zar(16, ohen, [(0, 40, 142, 235), (300, 215, 365, 275)], .8, .5); zar(18, ohen, [(130, 195, 270, 290), (90, 285, 330, 352)], 1.0, .6)
# žhnoucí oči, praskliny, láva
zar(32, ohen, None, 1.0, .5); zar(4, ohen, None, 1.0, .6); zar(13, ohen, None, 1.1, .7); zar(22, ohen, None, .9, .5)
cerv = lambda r, g, b: r_(r, 80, 200) * r_(r - g, 60, 130)
zar(3, cerv, None, 1.3, .8); zar(49, cerv, [(172, 152, 25), (231, 152, 25), (133, 118, 13), (267, 118, 13), (122, 158, 11), (279, 158, 11)], 1.5, 1.0)
# magie
zar(43, lambda r, g, b: r_(g, 150, 235) * r_(g - r, 60, 140), [(233, 197, 20)], 2.2, .9); zar(25, zelena, [(0, 300, 400, 400), (145, 150, 255, 290)], .8, .5)
zar(24, zelena, [(187, 158, 28), (277, 160, 18)], 1.4, .8); zar(28, lambda r, g, b: r_(g, 150, 220) * r_(g - b, 60, 130), [(163, 178, 16), (243, 177, 16)], 2.2, .9)
zar(31, lambda r, g, b: r_(g, 170, 230) * r_(g - r, 60, 130), [(128, 182, 180, 205), (226, 182, 278, 205)], 1.4, .6)
zar(7, fialova, [(60, 50, 95, 118), (25, 185, 78, 265), (345, 118, 395, 172), (300, 272, 352, 352), (90, 342, 116, 382), (166, 139, 16), (233, 139, 16)], 1.5, .7)
zar(9, modra, [(165, 137, 16), (239, 137, 16)], 2.0, .9); zar(19, modra, [(140, 200, 260, 335)], 1.3, .6)
zar(48, lambda r, g, b: r_(b, 130, 220) * r_(b - r, 80, 140), [(150, 178, 212, 218), (190, 150, 245, 195), (235, 100, 300, 160)], 1.8, .9)
zar(38, lambda r, g, b: np.maximum(r_((r + g + b) / 3, 105, 165) * r_(b - g, 18, 58), r_((r + g + b) / 3, 190, 230)), [(200, 86, 46)], 1.5, .55)
# odlesky
p = src(35); b = poly([(0, 148), (84, 111), (103, 116), (106, 190), (84, 186), (64, 184), (42, 204), (29, 240), (19, 278), (6, 238), (0, 200)], .8); lesk(35, b * np.clip((p[..., 0] - 60) / 120, .15, 1))
p = src(45); lesk(45, poly([(202, 18), (300, 18), (302, 62), (286, 84), (226, 93), (203, 50)], 1) * r_(p[..., 0] - p[..., 2], 15, 60) * r_(p[..., 0], 70, 150))
p = src(47); lesk(47, oblast([(55, 5, 325, 330)]) * r_(p.max(2), 120, 200) * r_(p.max(2) - p.min(2), 10, 60) + oblast([(55, 5, 325, 330)]) * r_(p.min(2), 170, 220) * .6)
p = src(9); lesk(9, modra(p[..., 0], p[..., 1], p[..., 2]) * r_(p[..., 1], 150, 210) * oblast([(40, 15, 380, 265)]) * (1 - oblast([(130, 118, 275, 330)])))
# 27 havran: pták zvlášť, aby mlha tekla za ním
b = np.maximum(poly([(0, 50), (150, 105), (160, 60), (240, 60), (250, 105), (400, 50), (400, 190), (385, 197), (330, 215), (320, 242), (290, 242), (270, 228), (248, 228), (246, 250), (320, 308), (285, 318), (268, 345), (212, 382), (165, 355), (122, 318), (88, 306), (152, 250), (152, 228), (140, 226), (125, 238), (95, 243), (80, 218), (20, 202), (0, 190)], 1.5), 0)
save(src(27), b, 'avatar_27_telo.webp')

# ── Zbytek profilovek (2026-12-24) ──
cervo = lambda r, g, b: r_(r, 95, 200) * r_(r - np.maximum(g, b), 45, 120)
oci = lambda r, g, b: r_(np.maximum(np.maximum(r, g), b), 95, 200) * r_(np.maximum(np.maximum(r, g), b) - np.minimum(np.minimum(r, g), b), 35, 100)
zar(1, cervo, [(200, 200, 95)], 1.6, .7)
zar(8, oci, [(175, 171, 13), (212, 171, 13), (189, 330, 15)], 2.2, .9)
zar(10, ohen, [(125, 270, 330, 400), (160, 165, 15), (241, 165, 15)], 1.1, .5)
zar(11, ohen, [(0, 110, 90, 400), (60, 280, 400, 400), (300, 150, 400, 400), (180, 137, 17), (262, 142, 22)], .9, .5)
zar(12, oci, [(156, 151, 16), (247, 148, 16)], 2.4, 1.0); zar(15, cervo, [(167, 146, 18), (232, 146, 18)], 2.4, 1.0)
zar(20, lambda r, g, b: np.maximum(ohen(r, g, b), modra(r, g, b)), [(88, 200, 275, 345)], 1.2, .7)
zar(21, lambda r, g, b: r_(b, 130, 220) * r_(b - r, 25, 90), [(162, 182, 24), (240, 182, 24)], 2.0, .9)
zar(23, cervo, [(162, 181, 20), (241, 181, 20)], 2.2, .9); zar(29, cervo, [(154, 167, 17), (221, 166, 17), (177, 380, 17)], 2.0, .9)
zar(26, ohen, None, .5, .35); zar(30, lambda r, g, b: r_(b, 100, 200) * r_(b - r, 30, 95), [(158, 160, 315, 280)], 1.7, .8)
zar(33, lambda r, g, b: r_(g, 120, 220) * r_(g - r, 70, 150), [(70, 5, 195, 98), (262, 8, 325, 92), (209, 148, 17), (272, 145, 17), (141, 228, 20), (0, 290, 130, 400)], 1.0, .6)
zar(36, lambda r, g, b: r_(g, 90, 190), [(156, 155, 27), (246, 155, 27)], 1.8, .6); zar(40, ohen, [(105, 150, 300, 315)], 1.5, .8)
def body(n, barva, kde):
    """Světlo tam, kde na obrázku žádné není (prázdné oči): měkké body (x, y, r)."""
    m = np.zeros((400, 400), 'float32')
    for x, y, r in kde: d = np.hypot(xx - x, yy - y); m = np.maximum(m, np.clip(np.exp(-(d / (r * .55)) ** 2) + .38 * np.exp(-(d / (r * 1.7)) ** 2), 0, 1))
    jadro = r_(m, .75, 1.0)[..., None]; c = np.array(barva, 'float32') * (1 - jadro) + np.array([255, 244, 214], 'float32') * jadro; save(c, m, f'avatar_{n}_zar.webp')
body(50, (255, 120, 20), [(162, 148, 13), (246, 141, 13)]); body(52, (255, 60, 70), [(178, 152, 9), (236, 149, 9)])
p = src(46); lesk(46, oblast([(141, 107, 17), (338, 172, 17), (66, 242, 17)], 1.5) * r_(p[..., 0], 70, 160))
p = src(50); lesk(50, poly([(10, 100), (60, 45), (135, 40), (130, 62), (75, 70), (45, 115), (55, 175), (85, 215), (75, 235), (25, 180)], 1.5) * r_(p[..., 0], 110, 190))
p = src(51); lesk(51, r_(p[..., 2], 125, 215))
p = src(52); lesk(52, poly([(186, 360), (300, 200), (338, 60), (362, 38), (366, 80), (350, 200), (232, 392), (190, 392)], 1.5) * r_(p[..., 0], 120, 220))

# ── Bossové Gehenny (2026-12-24) ──
zar(53, lambda r, g, b: np.maximum(r_(g, 80, 180) * r_(g - r, 30, 90) * (yy < 150), r_(r, 120, 220) * r_(r - g, 50, 120) * (yy > 170)), [(180, 115, 15), (222, 115, 15), (174, 183, 228, 400)], 1.3, .6)
zar(54, cervo, [(174, 170, 17), (276, 187, 15)], 2.4, 1.0)
zar(55, cervo, [(147, 143, 20), (231, 142, 23), (125, 160, 14), (259, 163, 15), (159, 174, 13), (207, 174, 13), (155, 210, 14), (230, 208, 17), (245, 240, 10)], 1.8, .9)
zar(56, lambda r, g, b: r_(b, 130, 220), [(191, 125, 24), (256, 125, 24), (222, 345, 62), (45, 128, 26), (368, 137, 24)], 1.6, .7)
zar(57, lambda r, g, b: r_((r + g + b) / 3, 150, 235), [(0, 0, 205, 400), (285, 20, 400, 130)], .5, .3)
zar(58, ohen, None, 1.0, .5); zar(59, lambda r, g, b: r_(r, 150, 235) * r_(r - b, 95, 175), None, 1.0, .6)
body(60, (170, 255, 60), [(187, 140, 9), (214, 140, 9)])
