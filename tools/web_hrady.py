"""Hrady, hradby a bojiště pro přehrávač zápasů na webu (server/web). Spouštět po změně vzhledů hradů."""
import glob, os, re
from PIL import Image
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC, OUT = ROOT + '/app/src/main/res/drawable-nodpi/', ROOT + '/server/web/'
js = open(ROOT + '/server/server.js', encoding='utf8').read()
block = lambda name: re.findall(r"'(\w+)'", re.search(name + r'[^\[]*\[(.*?)\]', js, re.S).group(1))
total = 0
def save(src, dst, size, q):
    global total
    im = Image.open(SRC + src + '.webp'); im.thumbnail(size, Image.LANCZOS)
    im.save(OUT + dst + '.webp', 'WEBP', quality=q, method=6); total += os.path.getsize(OUT + dst + '.webp')
for f in glob.glob(OUT + 'castle_player*.webp') + glob.glob(OUT + 'wall_player*.webp') + glob.glob(OUT + 'castle_background*.webp'): os.remove(f)
n = 0
for name in block('KNOWN_CASTLE_SKINS') + block('KNOWN_WALL_SKINS'):
    if os.path.exists(SRC + name + '.webp'): save(name, name, (400, 300), 80); n += 1
save('wall_player5', 'wall_player', (400, 300), 80)   # hradba výchozího hradu
for name in block('BATTLE_BACKGROUNDS'): save(name, name, (1800, 600), 72); n += 1
print(n + 1, 'obrázků,', total // 1024, 'kB')
