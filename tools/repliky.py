"""Repliky soupeřů v boji: tools/art_batches/repliky_boje.txt → "lines" u soupeřů v cs.json a en.json (jde pustit opakovaně)
a karty s hláškou → mapa BOSS_CARDS v BossTalk.kt.
  python tools/repliky.py"""
import re, json
S, C, k = {}, {}, None
for r in open('tools/art_batches/repliky_boje.txt', encoding='utf8'):
    r = r.strip()
    if not r or r[0] == '#': continue
    if r[0] == '@': k = r[1:]; S[k] = []; continue
    if r[0] == '*': C[k], r = r[1:].strip().split(' | ', 1)
    a = [x.strip() for x in r.split(' | ')]; assert len(a) == 2, r; S[k].append(a)
for n, L in enumerate(('cs', 'en')):
    p = f'app/src/main/assets/lang/{L}.json'; s = open(p, encoding='utf8', newline='').read(); crlf = '\r\n' in s; s = s.replace('\r\n', '\n')
    od = s.index('"campaignOpponents"')
    for i, x in S.items():
        m = re.compile(r'^    "%s": \{\n.*?^    \}(,?)\n' % i, re.M | re.S).search(s, od)
        b = re.sub(r',\n      "lines": \[.*?\n      \]', '', m[0], flags=re.S)
        t = '"lines": [\n        ' + ',\n        '.join(json.dumps(y[n], ensure_ascii=False) for y in x) + '\n      ]'
        b = re.sub(r'\n    \}(,?)\n$', lambda q: ',\n      ' + t + '\n    }' + q[1] + '\n', b); s = s[:m.start()] + b + s[m.end():]
    d = json.loads(s)['campaignOpponents']; assert all(d[i]['lines'] == [y[n] for y in x] for i, x in S.items())
    open(p, 'w', encoding='utf8', newline='').write(s.replace('\n', '\r\n') if crlf else s); print(L, len(S))
p = 'app/src/main/java/com/example/termiti/BossTalk.kt'; s = open(p, encoding='utf8').read()
m = re.search(r'(BOSS_CARDS[^\n]*mapOf\(\n).*?(\n\))', s, re.S); I = [f'"{i}" to "{c}"' for i, c in C.items()]
s = s[:m.end(1)] + ',\n'.join('    ' + ', '.join(I[n:n + 5]) for n in range(0, len(I), 5)) + s[m.start(2):]
open(p, 'w', encoding='utf8', newline='\n').write(s); print('karty', len(C))
