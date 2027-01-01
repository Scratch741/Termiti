"""Okna hradů přes ChatGPT (Astra): posudek a úprava. Pracuje s hradem na šedém plátně 1024×1024 (castle_damage.canvas).
python -X utf8 tools/okna_hradu.py posudek|uprava <složka> [id…]   (úprava bere <složka>/<id>.plan.txt, když je)"""
import sys, os, re, subprocess
from concurrent.futures import ThreadPoolExecutor
from PIL import Image
sys.path.insert(0, os.path.dirname(__file__))
import castle_damage as cd
co, D = sys.argv[1:3]; os.makedirs(D, exist_ok=True)
T = open('app/src/main/java/com/example/termiti/CastleSets.kt', encoding='utf-8').read()
L = sys.argv[3:] or re.findall(r'CastleSet\("(\w+)"', T)
PRAVIDLA = '''Okna musí vypadat, jako by je navrhl stavitel, ne náhoda:
- každá část stavby (věž, křídlo, brána) má jasná patra; okna jednoho patra jsou ve stejné výšce podél perspektivy zdi a nad sebou na společných svislých osách,
- v jedné části stavby mají okna stejný tvar a velikost; střílny jen tam, kde dávají smysl (věže, přízemí, vedle brány),
- okno nesedí na rohu, na opěráku, v římse ani těsně u hrany; nad branou je nejvýš jedno pořádné okno,
- každé okno má čistý kamenný rám a sedí v perspektivě své zdi,
- OKEN JE MÁLO: velké plochy zdi zůstanou holé, na jedné stěně jedné části stavby je nejvýš jedno až dvě okna,
- rámy jsou nenápadné, ze stejného kamene jako zeď, sešlé a malované stejně měkce; tmavá okna jsou hluboká a skoro černá,
- svítí jen několik oken: tlumená tmavě oranžová záře zevnitř, uprostřed světlejší, ke krajům přechází do hnědé tmy, přes ni tenký tmavý kříž rámu a slabý odlesk na ostění; nikdy ne plochá žlutá výplň; žádné svíčky ani plamínky v okně nebo na parapetu.'''
def zdroj(i):
    p = f'{D}/{i}.in.png'
    if not os.path.exists(p):
        im, _ = cd.canvas(f'{cd.D}/{i}.webp'); g = Image.new('RGBA', im.size, (128, 128, 128, 255)); g.alpha_composite(im); g.convert('RGB').resize((1024, 1024), Image.LANCZOS).save(p)
    return p
def ptej(i, text, pripona):
    z, o = f'{D}/{i}.{pripona}.zadani.txt', f'{D}/{i}.{pripona}.txt'
    open(z, 'w', encoding='utf-8').write(text)
    subprocess.run([sys.executable, '-X', 'utf8', os.path.join(os.path.dirname(__file__), 'chatgpt.py'), z, o, '--obr', zdroj(i)], capture_output=True)
    return open(o, encoding='utf-8').read().strip() if os.path.exists(o) else ''
def posudek(i):
    if os.path.exists(f'{D}/{i}.posudek.txt'): return
    r = ptej(i, f'''Na obrázku je hrad do karetní hry (temné fantasy). Posuď JEN okna a střílny, nic nekresli.
{PRAVIDLA}
Odpověz česky přesně takto, stručně:
ZNÁMKA: 1 (okna jsou v pořádku) až 5 (úplně náhodná)
CHYBY: co konkrétně nesedí a kde
PLÁN: kolik oken, kde a jaká mají být po opravě (po částech stavby), co odstranit
Když stavba záměrně nemá běžná okna (lebky, krystaly, trosky), nenuť jí je.''', 'posudek')
    print(i, r.split('\n')[0] if r else 'NIC', flush=True)
def uprava(i):
    out = f'{D}/{i}.out.png'
    if os.path.exists(out): return
    plan = f'{D}/{i}.plan.txt'; plan = open(plan, encoding='utf-8').read() if os.path.exists(plan) else ''
    for _ in 1, 2:
        r = ptej(i, f'''Tohle je ÚPRAVA hotového obrazu, ne nový obraz. Použij nástroj na obrázky v režimu úprav. Zachovej přesně obrys stavby, tvar, velikost a polohu, zdivo, střechy, bránu, barvy, světlo, způsob malby i prázdné šedé pozadí. Nic nedoostřuj.
ZMĚŇ POUZE OKNA A STŘÍLNY: nepatřičné zazdi stejným zdivem a ostatní přelož podle pravidel.
{PRAVIDLA}
{plan}
Nakonec napiš jen úplnou cestu k výslednému souboru.''', 'uprava')
        try: Image.open(r.split('\n')[-1].strip().strip('`')).convert('RGB').resize((1024, 1024), Image.LANCZOS).save(out); print('ok', i, flush=True); return
        except Exception as e: print('znovu', i, e, flush=True)
with ThreadPoolExecutor(4) as e: list(e.map({'posudek': posudek, 'uprava': uprava}[co], L))
