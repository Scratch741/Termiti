"""Úpravy našich hotových obrazů přes ChatGPT (chatgpt.py). Zadání: {"drawable": [[předlohy], "co změnit"]}.
python -X utf8 tools/astra_upravy.py <zadání.json> <výstupní složka> [klíč…]   → <klíč>.png ve stejném rozměru jako originál; hotové přeskočí."""
import sys, os, json, glob, subprocess
from concurrent.futures import ThreadPoolExecutor
from PIL import Image
J = json.load(open(sys.argv[1], encoding='utf-8')); D = sys.argv[2]; os.makedirs(D, exist_ok=True)
Z = '''Tohle je ÚPRAVA hotového obrazu (první obrázek), ne nový obraz. Použij nástroj na obrázky v režimu úprav. %sZachovej přesně výřez, kompozici, postavy, barvy, světlo a způsob malby: hladké měkké přechody, tlumené barvy, hrany rozpuštěné ve tmě, žádné hrubé suché tahy ani doostření. Ruce musí mít pět správně dlouhých prstů. Žádný text ani podpis.
ZMĚŇ POUZE TOTO: %s
Nakonec napiš jen úplnou cestu k výslednému souboru.'''
f = lambda n: glob.glob(f'app/src/main/res/drawable*/{n}.webp')[0]
def jedna(k):
    out = f'{D}/{k}.png'
    if os.path.exists(out): return
    ref, co = J[k]; open(f'{D}/{k}.txt', 'w', encoding='utf-8').write(Z % ('Druhý obrázek je jen vzor. ' if ref else '', co))
    for _ in 1, 2:
        subprocess.run([sys.executable, '-X', 'utf8', os.path.join(os.path.dirname(__file__), 'chatgpt.py'), f'{D}/{k}.txt', f'{D}/{k}.out', '--obr', f(k)] + [f(r) for r in ref], capture_output=True)
        try: p = open(f'{D}/{k}.out', encoding='utf-8').read().strip().strip('`'); Image.open(p).convert('RGB').resize(Image.open(f(k)).size, Image.LANCZOS).save(out); print('ok', k, flush=True); return
        except Exception as e: print('znovu', k, e, flush=True)
with ThreadPoolExecutor(4) as e: list(e.map(jedna, sys.argv[3:] or J))
