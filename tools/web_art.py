"""Obrázky karet pro web (server/web/art_*.webp, 300×300). Spouštět po nových artech, až po tools/regen_card_data.js."""
import json, os
from PIL import Image
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
cards = json.load(open(ROOT + '/server/game/card_data.json', encoding='utf8'))
arts = {c['art'] for c in cards.values() if not c.get('hidden')}
out = ROOT + '/server/web/'
for f in os.listdir(out):
    if f.startswith('art_') and f[:-5] not in arts: os.remove(out + f)
total = 0
for a in sorted(arts):
    im = Image.open(f'{ROOT}/app/src/main/res/drawable-nodpi/{a}.webp').convert('RGB').resize((300, 300), Image.LANCZOS)
    im.save(f'{out}{a}.webp', 'WEBP', quality=74, method=6); total += os.path.getsize(f'{out}{a}.webp')
print(len(arts), 'obrázků,', total // 1024, 'kB')
