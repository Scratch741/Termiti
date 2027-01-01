"""Nasadí vzhledy za výzvy (dávka tools/art_batches/vyzvy.json, 1. 1. 2027): ruby, prapory, hrady s hradbami.
  python tools/nasad_vyzvy.py ruby|prapory|hrady   (spouštět z kořene repa)
Po rubech tools/cardback_fx.py, po hradech castle_damage.py gen/build a castle_banners.py build."""
import os, sys, cv2, numpy as np
from PIL import Image
G = os.path.expanduser('~/Pictures/Generated/ui/skiny').replace(os.sep, '/'); D = 'app/src/main/res/drawable-nodpi'
RUBY = {'srdce': 2, 'pecet': 1, 'koruna': 3, 'kosa': 3, 'kostky': 3}
PRAPORY = {'kosti': 'kosti2_v1', 'retezy': 'retezy2_v2', 'ruka': 'ruka_v2', 'kosa': 'kosa2_v2', 'mag': 'mag2_v3'}
HRADY = {'castle_player_36': ('katedrala', 9), 'castle_player_37': ('lebka', 9), 'wall_player29': ('zed_kat', 2), 'wall_player30': ('zed_leb', 3)}
def rub(f):
    """Kartu vystřihne jako jeden celek (největší plocha tmavší než pozadí) a roztáhne na 512×832."""
    p = np.array(Image.open(f).convert('RGB')); m = (p.min(2) < 190).astype('uint8')
    m = cv2.morphologyEx(m, cv2.MORPH_OPEN, np.ones((9, 9), 'uint8')); n, lab, st, _ = cv2.connectedComponentsWithStats(m)
    m = (lab == 1 + st[1:, 4].argmax()).astype('uint8'); c, _ = cv2.findContours(m, cv2.RETR_EXTERNAL, cv2.CHAIN_APPROX_NONE)
    m = cv2.drawContours(np.zeros_like(m), c, -1, 255, -1); m = cv2.GaussianBlur(cv2.erode(m, np.ones((5, 5), 'uint8')), (0, 0), .8)
    x, y, w, h = cv2.boundingRect((m > 60).astype('uint8'))
    return Image.fromarray(np.dstack([p, m])[y:y + h, x:x + w], 'RGBA').resize((512, 832), Image.LANCZOS)
def prapor(f):
    im = Image.open(f).convert('RGBA'); p = np.array(im); c = p[..., :3].astype(int)
    modre = (c[..., 2] > 120) & (c[..., 2] - c[..., 0] > 18); h, w = modre.shape; modre[int(h * .12):int(h * .6), int(w * .25):int(w * .75)] = False                                   # zbytky světle modrého pozadí v dírách a na okraji
    p[..., 3][cv2.dilate(modre.astype('uint8'), np.ones((7, 7), 'uint8')) > 0] = 0; im = Image.fromarray(p)
    a = im.getchannel('A').point(lambda v: 0 if v < 24 else v); im.putalpha(a)
    im = im.crop(a.point(lambda v: 255 if v > 60 else 0).getbbox()); k = min(256 / im.width, 512 / im.height)
    im = im.resize((round(im.width * k), round(im.height * k)), Image.LANCZOS); o = Image.new('RGBA', (256, 512)); o.paste(im, ((256 - im.width) // 2, 0)); return o
def stavba(f, i, jas=.235):
    im = Image.open(f).convert('RGBA'); a = im.getchannel('A').point(lambda v: 0 if v < 40 else v); im.putalpha(a)
    im = im.crop(a.point(lambda v: 255 if v > 60 else 0).getbbox()); p = np.array(im).astype(float); m = p[..., 3] > 200; c = p[..., :3] / 255; s = c[m].mean()
    if s < jas - .02: c = c ** (np.log(jas) / np.log(s)); n = c[m].mean(); c = np.clip((c - n) * 1.2 + jas, 0, 1)   # tmavé stavby na bojišti zanikají
    if i == 'wall_player30': h = c.max(2) > .62; g = c.mean(2, keepdims=True); c = np.where(h[..., None], c, (g + (c - g) * .45) * .88)   # hnědé kameny k černé skále pevnosti, kosti zůstanou
    p[..., :3] = c * 255; im = Image.fromarray(p.astype('uint8'), 'RGBA'); w = im.width * 460 / im.height; print(i, round(w), round(s, 3))
    return im.resize((round(min(w, max(w * .86, 575))) if 'wall' in i else round(w), 460), Image.LANCZOS)
if sys.argv[1] == 'ruby': [rub(f'{G}/vyz_{k}_v{v}.png').save(f'{D}/card_back_{k}.webp', quality=92) for k, v in RUBY.items()]
elif sys.argv[1] == 'prapory': [prapor(f'{G}/vyz_b_{v}.png').save(f'{D}/arena_banner_{k}.webp', quality=92) for k, v in PRAPORY.items()]
else: [stavba(f'{G}/vyz_{k}_v{v}.png', i).save(f'{D}/{i}.webp', quality=92, method=6) for i, (k, v) in HRADY.items()]
