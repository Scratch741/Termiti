"""Převod vybraných obrázků nové kampaně do hry: python tools/kampan_obrazky.py
Zdroj ~/Pictures/Generated/karty, výběr tools/art_batches/{kampan_postavy,kampan_opravy3,kampan_sceny,karty_bossu,scenky}_vyber.json.
Postavy a lokace 496×496, karty 512×512, scény a scénky 1344×768, vše webp do drawable-nodpi. Scénky: sc_<id>_<n>."""
import json, os, sys
sys.path.insert(0, os.path.dirname(__file__))
from PIL import Image
import scenky
G = os.path.expanduser('~/Pictures/Generated/karty'); B = 'tools/art_batches/'; OUT = 'app/src/main/res/drawable-nodpi/'
nacti = lambda n: json.load(open(B + n + '_vyber.json', encoding='utf-8'))
soubet = 0
def uloz(src, jmeno, vel, q):
    global soubet
    im = Image.open(src).convert('RGB'); vel = vel or im.size
    if im.size != vel: im = im.resize(vel, Image.LANCZOS)
    im.save(OUT + jmeno + '.webp', quality=q, method=6); soubet += os.path.getsize(OUT + jmeno + '.webp')
o3 = nacti('kampan_opravy3')
for i, v in {**nacti('kampan_postavy'), **{k: x for k, x in o3.items() if not k.startswith('boss_')}}.items():
    uloz(f'{G}/{i}/{i}_kampan_{"opravy3" if i in o3 else "postavy"}_v{v}.png', i, (496, 496), 88)
for i, v in {**nacti('karty_bossu'), 'boss_shinta_zage': 0}.items():
    uloz(f'{G}/{i}/{i}_kampan_opravy3_v{o3[i]}.png' if i in o3 else f'{G}/{i}/{i}_karty_bossu_v{v}.png', 'art_' + i, (512, 512), 90)
for i, v in nacti('kampan_sceny').items():
    f = f'{G}/{i}/{v}.png' if isinstance(v, str) else f'{G}/{i}/{i}_kampan_sceny_v{v}.png'
    uloz(f, i, (496, 496) if i.startswith('lokace_') else (1344, 768), 84)
n = 0
for i, vs in scenky.nacti().items():
    for k, v in enumerate(vs): uloz(scenky.soubor(i, k + 1, v), f'sc_{i}_{k + 1}', (1344, 768), 80); n += 1
print('scének', n, 'celkem MB', round(soubet / 1e6, 1))
