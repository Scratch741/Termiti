"""Nasadí krvavé prapory z 24. 12. 2026 (ComfyUI krea, Pictures/Generated/ui/skiny) → res/drawable. Spouštět z kořene repa."""
import os, cv2, numpy as np
from PIL import Image
S = os.path.expanduser('~/Pictures/Generated/ui/skiny').replace(os.sep, '/'); D = 'app/src/main/res/drawable-nodpi'
# id praporu: soubor
BAN = {'axes': 'axes_v2', 'sword': 'bloodsword_v2', 'bloodhand': 'bloodhand_v2', 'executioner': 'executioner_v1', 'chalice': 'chalice_v2',
       'swords': 'swords_v1', 'redsword': 'bloodsword2_v1', 'deathhead': 'executioner2_v1'}
CISTIT = {'sword': .6, 'redsword': .6}   # od jaké výšky dolů zprůhlednit světlé zbytky pozadí v trhlinách
ZKRATIT = {'sword': (.56, .80)}                           # pruh holé látky, který se vyřízne (moc dlouhý prapor)
for k, f in BAN.items():
    im = Image.open(f'{S}/banner_{f}.png').convert('RGBA'); im.putalpha(im.getchannel('A').point(lambda v: 0 if v < 24 else v))
    p = np.array(im.crop(im.getchannel('A').point(lambda v: 255 if v > 60 else 0).getbbox())); h, w = p.shape[:2]
    if k in CISTIT:
        r = p[int(CISTIT[k] * h):]; c = r[..., :3].astype(int); m = (c.min(2) > 110) & (c.max(2) - c.min(2) < 30)
        r[..., 3][cv2.dilate(m.astype('uint8'), np.ones((5, 5))) > 0] = 0
    if k in ZKRATIT:   # plynulé prolnutí 60 řádků v místě švu
        a, b = (int(q * h) for q in ZKRATIT[k]); n = 60; t = np.linspace(0, 1, n)[:, None, None]
        p = np.concatenate([p[:a], (p[a:a + n] * (1 - t) + p[b:b + n] * t).astype('uint8'), p[b + n:]])
    im = Image.fromarray(p); q = im.height / im.width
    bw = 256 if q < 2.3 else min(256, round(512 / q * 1.12)); bh = min(512, round(bw * q))   # dlouhé radši užší než zploštělé
    o = Image.new('RGBA', (256, 512)); o.paste(im.resize((bw, bh), Image.LANCZOS), ((256 - bw) // 2, 0)); o.save(f'{D}/arena_banner_{k}.png', optimize=True); print(k, bw, bh)
# profilovky ve stylu kata (player_icon_35): celé v jedné barvě
for n, f in {50: 'avatar6_pytel_v2', 51: 'avatar6_porcelan_v1', 52: 'avatar6_oni_v1'}.items():
    Image.open(f'{S}/{f}.png').convert('RGB').resize((400, 400), Image.LANCZOS).save(f'{D}/player_icon_{n}.png', optimize=True)
