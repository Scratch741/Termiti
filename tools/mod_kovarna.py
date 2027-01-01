"""Obrazy pro Constructed (ModeArts.kt): z malby zmizí namalované jiskry (létají živé); široká scéna pro stránku Super náhodný.
python tools/mod_kovarna.py   Předlohy v design/mod_vir, zadání v tools/art_batches/mod_vir.json"""
import numpy as np, cv2
from PIL import Image
R = 'app/src/main/res/drawable-nodpi/'
def bez_jisker(src, oblasti, out, size):
    a = np.asarray(Image.open('design/mod_vir/' + src).convert('RGB')); f = a.astype(int)
    m = ((f[..., 0] > 62) & (f[..., 0] - f[..., 2] > 34)).astype(np.uint8) * 255; o = np.zeros_like(m)
    for p in oblasti: cv2.fillPoly(o, [np.int32(p)], 255)
    m = cv2.dilate(m & o, np.ones((7, 7), np.uint8)) & o
    Image.fromarray(cv2.inpaint(a, m, 7, cv2.INPAINT_TELEA)).resize(size, Image.LANCZOS).save(R + out, quality=88, method=6)
bez_jisker('con_kovadlina_v2.png', [[(0, 0), (400, 0), (335, 190), (330, 265), (230, 318), (120, 375), (0, 440)]], 'mod_kovarna.webp', (640, 985))
bez_jisker('con_siroka_v2.png', [[(480, 30), (880, 30), (985, 210), (940, 275), (700, 340), (480, 300)]], 'mod_kovarna_s.webp', (1344, 768))
Image.open('design/mod_vir/vir2_siroka_v1.png').convert('RGB').save(R + 'mod_vir_scena_s.webp', quality=86, method=6)
