"""Nasadí vzhledy z 1. 1. 2027 (dávky vzhledy8, ruby9…): profilovky 54, 55, 57, 58, 60, 61 a ruby v RUBY.
Pak pustit tools/avatar_fx.py a tools/cardback_fx.py. Spouštět z kořene repa."""
import os, cv2, numpy as np
from PIL import Image
G = os.path.expanduser('~/Pictures/Generated/ui/skiny').replace(os.sep, '/'); D = 'app/src/main/res/drawable-nodpi'
AV = {54: 'sitri_v3', 55: 'baal_v1', 57: 'deathhand_v2', 58: 'flamewaker_v1', 60: 'efrit_v3', 61: 'bestie_v3'}
RUBY = {'duch': 'rub8_duch_v1', 'brana': 'rub9_brana_v1', 'drak_vejce': 'rub9_drak_v1', 'lucerna': 'rub9_lucerna_v1', 'mura': 'rub9_mura_v2'}
for n, f in AV.items():
    im = Image.open(f'{G}/av8_{f}.png').convert('RGB').resize((400, 400), Image.LANCZOS)
    im.save(f'{D}/player_icon_{n}.webp', quality=92); im.resize((96, 96), Image.LANCZOS).save(f'server/web/player_icon_{n}.webp', quality=85)
def rub(f):
    """Kartu vystřihne jako jeden celek (největší souvislá plocha tmavší než pozadí) a roztáhne na 512×832."""
    p = np.array(Image.open(f).convert('RGB')); m = (p.min(2) < 190).astype('uint8')
    m = cv2.morphologyEx(m, cv2.MORPH_OPEN, np.ones((9, 9), 'uint8')); n, lab, st, _ = cv2.connectedComponentsWithStats(m)
    m = (lab == 1 + st[1:, 4].argmax()).astype('uint8'); c, _ = cv2.findContours(m, cv2.RETR_EXTERNAL, cv2.CHAIN_APPROX_NONE)
    m = cv2.drawContours(np.zeros_like(m), c, -1, 255, -1); m = cv2.GaussianBlur(cv2.erode(m, np.ones((5, 5), 'uint8')), (0, 0), .8)
    x, y, w, h = cv2.boundingRect((m > 60).astype('uint8'))
    return Image.fromarray(np.dstack([p, m])[y:y + h, x:x + w], 'RGBA').resize((512, 832), Image.LANCZOS)
for k, f in RUBY.items(): rub(f'{G}/{f}.png').save(f'{D}/card_back_{k}.webp', quality=92)
