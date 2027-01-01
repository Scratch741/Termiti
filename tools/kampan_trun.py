"""Obraz dlaždice Kampaň bez namalovaných plamenů (ty kreslí ThroneArt.kt živě). Předloha: design/mod_vir/kampan_trun_puvodni.webp.
python tools/kampan_trun.py [náhled.jpg]"""
import sys
import numpy as np, cv2
from PIL import Image
a = np.asarray(Image.open('design/mod_vir/kampan_trun_puvodni.webp').convert('RGB')).astype(np.float32); H, W = a.shape[:2]
# plamínky svíček (pata, výška) – stejné body jako CANDLES v ThroneArt.kt
C = [(26.5,757,16),(44,741,20),(139,722,17),(153,734,13),(82,800,21),(97,822,14),(110,803,15),(257.5,531,15),(245,547,10),(269,547,10),
     (598.5,531,14),(585,545,9),(615,546,9),(639.5,726,14),(672,777,17),(661,801,14),(688,803,16)]
# zelený oheň a jiskry na stěně → barva okolní stěny
r, g, b = a[..., 0], a[..., 1], a[..., 2]; m = np.zeros((H, W), np.uint8)
m[((g - b > 12) & (g > r * .9) & (g > 45)).astype(bool)] = 255
okno = np.zeros_like(m); okno[405:577, 186:312] = 255; okno[405:572, 556:700] = 255
m = cv2.dilate(m & okno, np.ones((5, 5), np.uint8)); m &= okno
svice = np.zeros_like(m)
for x0, x1, y0, y1 in [(241,250,549,577),(253,263,533,577),(264,275,549,577),(580,590,546,577),(595,605,533,577),(611,620,547,577)]: svice[y0:y1, x0:x1] = 255
for x, y, h in C[7:13]: cv2.ellipse(m, (round(x), round(y - h / 2)), (4, round(h / 2) + 3), 0, 0, 360, 255, -1)
m[svice > 0] = 0
stena = ((m == 0) & (np.abs(g - b) < 16) & (g > r + 8) & (g > 38) & (g < 110)).astype(np.float32)   # jen holá zeď, ne trůn ani prapory
n = cv2.GaussianBlur(stena, (0, 0), 22)[..., None]; zed = cv2.GaussianBlur(a * stena[..., None], (0, 0), 22) / np.maximum(n, 1e-3)
rng = np.random.default_rng(3); tah = cv2.GaussianBlur(rng.normal(0, 1, (H, W)).astype(np.float32), (0, 0), sigmaX=2, sigmaY=5); tah *= 3 / tah.std()
k = cv2.GaussianBlur(m.astype(np.float32) / 255, (0, 0), 1.2)[..., None]; k[svice > 0] = 0
a = a * (1 - k) + (zed + tah[..., None]) * k
# ostatní svíčky: plamínek zmizí, kolem zůstane tma
m2 = np.zeros((H, W), np.uint8)
for i, (x, y, h) in enumerate(C):
    if not 7 <= i < 13: cv2.ellipse(m2, (round(x), round(y - h / 2)), (5, round(h / 2) + 3), 0, 0, 360, 255, -1)
a = cv2.inpaint(np.clip(a, 0, 255).astype(np.uint8), m2, 5, cv2.INPAINT_TELEA)
Image.fromarray(a).save('app/src/main/res/drawable-nodpi/kampan_trun.webp', quality=88, method=6)
# co stojí před zeleným ohněm (trůn, svíčky, římsy): kreslí se přes něj, výřez 150–730 × 420–620
f = np.zeros((H * 4, W * 4), np.uint8); q = lambda *v: cv2.fillPoly(f, [np.int32(np.array(v).reshape(-1, 2) * 4)], 255)
q(278,566,280,556,291,555,288,546,297,548,290,516,303,522,298,485,309,488,304,455,312,455,309,424,330,440,330,566)
q(540,440,568,446,560,470,564,472,558,495,563,496,560,507,575,507,570,525,577,526,574,546,580,548,579,560,540,566)
q(330,440,540,440,540,620,330,620)   # mezi opěrkami nesmí být vidět hrana záře
for x0, x1, y0, y1 in [(241,249,548,575),(253,262,532,575),(264,273,548,575),(580.5,589,546,575),(595.5,604,533,575),(612,619,547,575),
                       (226,330,565,620),(150,226,575,620),(540,634,561,620),(634,730,569.5,620)]: q(x0, y0, x1, y0, x1, y1, x0, y1)
f = cv2.resize(f, (W, H), interpolation=cv2.INTER_AREA)
Image.fromarray(np.dstack([a, f])[420:620, 150:730]).save('app/src/main/res/drawable-nodpi/kampan_trun_popredi.webp', quality=90, method=6)
if len(sys.argv) > 1:
    o = np.hstack([cv2.resize(a[y:y + 180, x:x + 180], None, fx=3, fy=3, interpolation=cv2.INTER_CUBIC) for x, y in ((165, 405), (540, 405), (0, 690), (600, 690))]); Image.fromarray(o).save(sys.argv[1])
