"""Vrstvy pro jemné animace profilovek (AvatarFx.kt): drak bez kouře (42), svítící místa (avatar_N_zar) a masky odlesků (avatar_N_lesk). Spouštět z kořene repa."""
import cv2, numpy as np
from PIL import Image
R = 'app/src/main/res/drawable/player_icon_%d.png'; D = 'app/src/main/res/drawable-nodpi/'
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
