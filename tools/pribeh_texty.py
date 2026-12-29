"""Přepíše texty kampaně v cs.json a en.json podle zadání, bez přeformátování zbytku souboru.
Zadání = JSON {"o": {"<id soupeře>": {"before": [cs, en], "scene": [[cs, en], …]}}, "m": {"<mezihra>": {"title": [cs, en], "scene": [[cs, en], …]}}, "l": {"<lokace>": {"desc": [cs, en]}}}
Hodnota null u mezihry = smazat; neznámá mezihra se přidá na konec.   python -X utf8 tools/pribeh_texty.py <zadání.json>"""
import json, re, sys
Z = json.load(open(sys.argv[1], encoding='utf-8')); S = {'o': 'campaignOpponents', 'm': 'campaignInterludes', 'l': 'campaignLocations'}
q = lambda s: json.dumps(s, ensure_ascii=False)
for li, lang in enumerate(('cs', 'en')):
    p = f'app/src/main/assets/lang/{lang}.json'; raw = open(p, encoding='utf-8', newline='').read(); nl = '\r\n' if '\r\n' in raw else '\n'; t = raw.replace('\r\n', '\n')
    n0 = json.loads(t)
    for d, sek in S.items():
        for i, v in Z.get(d, {}).items():
            a = t.index(f'\n  "{sek}": {{'); m = re.compile(r'\n    "%s": \{.*?\n    \}(,?)' % re.escape(i), re.S).search(t, a)
            konec = t.index('\n  }', a)
            if m and m.start() > konec: m = None
            arr = lambda xs, ind: '[\n' + ',\n'.join(ind + '  ' + q(x[li]) for x in xs) + '\n' + ind + ']'
            if v is None:
                if m: t = t[:m.start()] + t[m.end():]; t = re.sub(r',(\n  \})', r'\1', t)
                continue
            if not m:
                assert d == 'm', i
                blok = f',\n    "{i}": {{\n      "title": {q(v["title"][li])},\n      "scene": {arr(v["scene"], "      ")}\n    }}'
                t = t[:konec] + blok + t[konec:]; continue
            b = m[0]
            for k, h in v.items():
                if k in ('scene', 'lines'): nb, c = re.subn(r'"%s": \[.*?\n      \]' % k, lambda _: f'"{k}": ' + arr(h, '      '), b, count=1, flags=re.S)
                else: nb, c = re.subn(r'"%s": "(?:[^"\\]|\\.)*"' % k, lambda _: f'"{k}": {q(h[li])}', b, count=1)
                assert c == 1, (lang, i, k); b = nb
            t = t[:m.start()] + b + t[m.end():]
    n1 = json.loads(t); open(p, 'w', encoding='utf-8', newline='').write(t.replace('\n', nl))
    print(lang, 'změněno:', sorted(f'{s}.{k}' for s in S.values() for k in set(n0[s]) | set(n1[s]) if n0[s].get(k) != n1[s].get(k)), 'jinde:', [k for k in n0 if k not in S.values() and n0[k] != n1[k]])
