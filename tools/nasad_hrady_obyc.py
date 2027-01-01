"""Šest obyčejných hradů z 1. 1. 2027 (dávky hrady_obyc, hrady_obyc2, hradby_obyc): prvních pět setů + castle_player_35.
  python tools/nasad_hrady_obyc.py hrady|zdi   → drawable-nodpi/<id>.webp (460 px vysoké)
Pak castle_damage.py gen/build, hrady_usazeni.py export, castle_banners.py build. Spouštět z kořene repa."""
import os, sys, numpy as np
from PIL import Image
G = os.path.expanduser('~/Pictures/Generated/ui/skiny').replace(os.sep, '/'); D = 'app/src/main/res/drawable-nodpi'
HRADY = {'castle_player': 'obyc_branna_v2', 'castle_player_3': 'obyd_kaple_v3', 'castle_player_10': 'obyc_straz_v1',
         'castle_player_12': 'obyc_ctver_v1', 'castle_player_13': 'obyc_hranol_v2', 'castle_player_35': 'obyd_rozbity_v1'}
ZDI = {'wall_player5': ('zed_branna', 2), 'wall_player2': ('zed_kaple', 1), 'wall_player3': ('zed_straz', 1),
       'wall_player6': ('zed_ctver', 1), 'wall_player4': ('zed_hranol', 2), 'wall_player28': ('zed_rozbity', 2)}
def nasad(src, i, jas=.235):
    im = Image.open(src).convert('RGBA'); a = im.getchannel('A').point(lambda v: 0 if v < 40 else v); im.putalpha(a)
    im = im.crop(a.point(lambda v: 255 if v > 60 else 0).getbbox()); p = np.array(im).astype(float); m = p[..., 3] > 200
    c = p[..., :3] / 255; s = c[m].mean()
    if s < jas - .02:                                    # tmavé hrady z první dávky dorovnat na ostatní, se zachovaným kontrastem
        g = np.log(jas) / np.log(s); c = c ** g; n = c[m].mean(); c = np.clip((c - n) * 1.25 + jas, 0, 1)
    p[..., :3] = c * 255; im = Image.fromarray(p.astype('uint8'), 'RGBA'); w = im.width * 460 / im.height; im = im.resize((round(min(w, max(w * .86, 575))) if 'wall' in i else round(w), 460), Image.LANCZOS)   # dlouhá zeď by na bojišti vyšla nízká
    im.save(f'{D}/{i}.webp', quality=92, method=6); print(i, im.size, round(s, 3), '→', round(c[m].mean(), 3))
if sys.argv[1] == 'hrady': [nasad(f'{G}/{f}.png', i) for i, f in HRADY.items()]
else: [nasad(f'{G}/{f}_v{v}.png', i) for i, (f, v) in ZDI.items()]
