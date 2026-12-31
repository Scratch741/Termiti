"""Návrhy pozadí z tools/bojiste_ostre.py ve velikosti telefonu (2340×1080, Aréna) s hrady.
  python tools/bojiste_nahled.py <id>  → design/bojiste_ostre/<id>_<písmeno>.jpg, <id>_prehled.jpg, <id>_vyrez.jpg"""
import os, sys
from PIL import Image, ImageDraw, ImageFont
i = sys.argv[1]; W, H, GY = 2340, 1080, 737
G = os.path.expanduser('~/Pictures/Generated/bojiste/' + i); O = 'design/bojiste_ostre'; ND = 'app/src/main/res/drawable-nodpi/'
os.makedirs(O, exist_ok=True); F = ImageFont.truetype('arial.ttf', 44)


def puvodni(i):
    return next(p for p in (f'app/src/main/res/drawable-nodpi/{i}.webp', f'design/hrady_pozadi/puvodni_plane/{i}.png') if os.path.exists(p))


def spr(n, h, flip):
    im = Image.open(ND + n + '_dmg0.webp').convert('RGBA'); im = im.crop(im.getbbox()); im = im.resize((round(im.width * h / im.height), h), Image.LANCZOS)
    return im.transpose(Image.FLIP_LEFT_RIGHT) if flip else im


def phone(path):
    im = Image.open(path).convert('RGB'); s = max(W / im.width, H / im.height)
    im = im.resize((round(im.width * s), round(im.height * s)), Image.BILINEAR); x = (im.width - W) // 2; im = im.crop((x, 0, x + W, H))
    for f in (False, True):
        for n, h, cx in (('castle_player', 470, 360), ('wall_player5', 215, 660)):
            q = spr(n, h, f); im.paste(q, ((W - cx if f else cx) - q.width // 2, GY - q.height), q)
    return im


A = sys.argv[2:]          # čísla návrhů z bojiste_nove.py; bez nich písmena z bojiste_ostre.py
find = lambda k: next((p for p in (f'{G}/N{k}.png', f'{G}/n{k}.png', f'{G}/{k}.png') if os.path.exists(p)), None)
L = [('0', puvodni(i))] + [(k, find(k)) for k in (A or 'abcdef') if find(k)]
ov = Image.new('RGB', (2 * 1170, (len(L) + 1) // 2 * 540)); cut = Image.new('RGB', (3 * 700, (len(L) + 2) // 3 * 500))
for n, (k, p) in enumerate(L):
    f = phone(p); f.save(f'{O}/{i}_{k}.jpg', quality=90); lab = 'teď' if k == '0' else k.upper()
    t = f.resize((1170, 540), Image.LANCZOS); ImageDraw.Draw(t).text((20, 10), lab, font=F, fill='white', stroke_width=3, stroke_fill='black'); ov.paste(t, (n % 2 * 1170, n // 2 * 540))
    c = f.crop((560, 500, 1260, 1000)); ImageDraw.Draw(c).text((15, 8), lab, font=F, fill='white', stroke_width=3, stroke_fill='black'); cut.paste(c, (n % 3 * 700, n // 3 * 500))
ov.save(f'{O}/{i}_prehled{"_" + A[0] if A else ""}.jpg', quality=90); cut.save(f'{O}/{i}_vyrez{"_" + A[0] if A else ""}.jpg', quality=92)
