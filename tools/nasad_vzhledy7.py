"""Profilovky 53–60: výřezy portrétů bossů Gehenny (gehenna_*.png). Pak pustit tools/avatar_fx.py. Spouštět z kořene repa."""
from PIL import Image
D = 'app/src/main/res/drawable-nodpi/'
# číslo: (portrét, výřez v mřížce 300×300)
AV={53:('sinister',(15,0,285,270)),54:('sitri',(68,5,275,212)),55:('lycosa',(40,40,245,245)),56:('shadowsoul',(14,3,264,253)),57:('deathhand',(18,0,240,222)),58:('flamewaker',(45,5,275,235)),59:('kasadya',(10,0,296,286)),60:('zombie_kral',(75,35,225,185))}
for n, (f, b) in AV.items():
    im = Image.open(f'{D}gehenna_{f}.png').convert('RGB'); k = im.width / 300
    im.crop(tuple(round(v * k) for v in b)).resize((400, 400), Image.LANCZOS).save(f'{D}player_icon_{n}.png', optimize=True)
