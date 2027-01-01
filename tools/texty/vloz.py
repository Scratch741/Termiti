"""Vloží texty kampaně z tools/texty do jazykových souborů.
mezihry_cs.txt = scény příběhu (řádek = obraz, „ || “ = další stránka se stejným obrazem), souperi_cs.txt = text před bojem a po něm,
splity_en.txt = začátky vět, kterými v angličtině začíná další stránka se stejným obrazem (oddělené |).
python -X utf8 tools/texty/vloz.py"""
import json, re, os
T = os.path.dirname(__file__); L = os.path.join(T, '../../app/src/main/assets/lang/')
rd = lambda f: open(os.path.join(T, f), encoding='utf-8').read()

def nahrad(soubor, dvojice):
    p = L + soubor; s = open(p, encoding='utf-8', newline='').read()
    for klic, stary, novy in dvojice:
        if stary == novy: continue
        a, b = json.dumps(stary, ensure_ascii=False), json.dumps(novy, ensure_ascii=False)
        assert a in s, (klic, a[:80]); s = s.replace(a, b, 1)
    json.loads(s); open(p, 'w', encoding='utf-8', newline='').write(s)

cs = json.load(open(L + 'cs.json', encoding='utf-8')); d = []
for blok in re.split(r'^## ', rd('mezihry_cs.txt'), flags=re.M)[1:]:
    k, *r = blok.strip().split('\n'); old = cs['campaignInterludes'][k]['scene']; assert len(old) == len(r), (k, len(old), len(r))
    d += [(k, a, b) for a, b in zip(old, r)]
for blok in re.split(r'^@', rd('souperi_cs.txt'), flags=re.M)[1:]:
    k, b, a = blok.strip().split('\n'); o = cs['campaignOpponents'][k]; d += [(k, o['before'], b), (k, o['after'], a)]
nahrad('cs.json', d)
en = json.load(open(L + 'en.json', encoding='utf-8')); d = []; zbyva = rd('splity_en.txt').strip().split('|')
for k, v in en['campaignInterludes'].items():
    for t in v['scene']:
        n = t
        for z in zbyva[:]:
            i = n.find(' ' + z)
            if i > 0 and not n[:i].endswith('||'): n = n[:i] + ' ||' + n[i:]; zbyva.remove(z)
        r = []; nese = False   # řeč rozdělená mezi dvě stránky: uvozovky se na konci zavřou a na další znovu otevřou
        for c in n.split(' || '):
            c = ('"' if nese else '') + c; nese = c.count('"') % 2 == 1; r.append(c + ('"' if nese else ''))
        d.append((k, t, ' || '.join(r)))
print('nenalezeno:', zbyva); nahrad('en.json', d)
