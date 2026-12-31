"""Nasadí vzhledy z 22. 12. 2026 (dávky sety4, vzhledy4): výběr variant → výřez (BiRefNet / bílé pozadí) → res/drawable.
  python tools/nasad_vzhledy4.py   (z kořene repa)"""
import os, sys, shutil
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import skin_batch as sb, cutout_white as cw
from PIL import Image
S = sb.OUT.replace(os.sep, '/'); D = 'app/src/main/res/drawable-nodpi'; O = 'design/hrad_poskozeni/puvodni_2026-12-22'; os.makedirs(O, exist_ok=True)
SETS = {'elf': (1, 2, 'castle_player_21', 'wall_player14'), 'alchymie': (1, 1, 'castle_player_24', 'wall_player17'), 'templ': (1, 2, 'castle_player_31', 'wall_player24'),
        'krak': (1, 1, 'castle_player_32', 'wall_player25'), 'vlk': (1, 1, 'castle_player_33', 'wall_player26'), 'havran': (2, 1, 'castle_player_34', 'wall_player27')}
BAN = {'phoenix': 2, 'skull': 2, 'bear': 3, 'moon': 3, 'griffin': 2, 'tower': 2}
BACK = {'vlk': 1, 'mesic': 2, 'draci_oko': 1, 'krystal': 2, 'strom': 1, 'maska': 1}


def cut(name):
    c = f'{S}/cut_{name}.png'
    if not os.path.exists(c): sb.cut(f'{S}/{name}.png', c)
    im = Image.open(c).convert('RGBA'); a = im.getchannel('A').point(lambda v: 0 if v < 24 else v); im.putalpha(a)
    return im.crop(a.point(lambda v: 255 if v > 60 else 0).getbbox())


if __name__ == '__main__':
    for k, (h, z, ci, wi) in SETS.items():
        for part, v, i in (('hrad', h, ci), ('zed', z, wi)):
            im = cut(f'set4_{k}_{part}_v{v}'); f = f'{D}/{i}.png'
            if os.path.exists(f) and not os.path.exists(f'{O}/{i}.png'): shutil.copy(f, O)
            im.resize((round(im.width * 460 / im.height), 460), Image.LANCZOS).save(f, optimize=True)
    for k, v in BAN.items():
        im = cut(f'banner_{k}_v{v}'); h = min(512, round(im.height * 256 / im.width)); o = Image.new('RGBA', (256, 512))
        o.paste(im.resize((256, h), Image.LANCZOS)); o.save(f'{D}/arena_banner_{k}.png', optimize=True); print(k, h)
    for k, v in BACK.items(): cw.cutout(f'{S}/card_back_{k}_v{v}.png', f'{D}/card_back_{k}.png', 512, 832, stretch=True)
