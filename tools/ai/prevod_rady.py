"""python prevod_rady.py <rada|kritik> <vstup.json|.npz> <výstup> <nové karty.json> – přidá do sítě karty, které v době učení nebyly (nets/karty.json = starý seznam), a nové vstupy rady.
Nové řádky vah jsou nulové, takže síť hraje přesně jako dřív a nové karty se teprve doučí. Rozložení: rada D|3N|EX, kritik D|3N|EX|D|3N."""
import sys, os, json, base64, numpy as np
druh, src, out, nk = sys.argv[1:5]; f = np.float32; tu = os.path.dirname(os.path.abspath(__file__))
stare, nove = json.load(open(tu + '/nets/karty.json')), json.load(open(nk)); n0, n1 = len(stare), len(nove['IDS']); ix = [nove['IDS'].index(x) for x in stare]; D, EX1, SL1 = nove['D'], nove['EX'], nove['SLOT']
npz = src.endswith('.npz'); j = dict(np.load(src)) if npz else json.load(open(src)); H = j['H1'] if druh == 'rada' else (len(j['c1']) if npz else len(base64.b64decode(j['c1'])) // 4)
un = lambda k: np.asarray(j[k], f).reshape(-1, H) if npz else np.frombuffer(base64.b64decode(j[k]), f).reshape(-1, H)
def bloky(a, p, zb):   # p řádků beze změny, 3 bloky karet, zb řádků zbytku → totéž s novým seznamem
    r = np.zeros((p + 3 * n1 + zb, H), f); r[:p] = a[:p]; o = p + 3 * n0; r[p + 3 * n1:p + 3 * n1 + len(a) - o] = a[o:]
    for b in range(3): r[[p + b * n1 + i for i in ix]] = a[p + b * n0:p + (b + 1) * n0]
    return r
if druh == 'rada':
    v = {'W1': bloky(un('W1'), D, EX1), 'ES': bloky(un('ES'), 0, SL1 - 3 * n1)}; j['F'] = len(v['W1']); j['SLOT'] = SL1
else:
    a = un('V1'); F0 = D + 3 * n0; e = len(a) - 2 * F0; v = {'V1': np.concatenate([bloky(a[:F0 + e], D, EX1), bloky(a[F0 + e:], D, 0)])}
print(druh, {k: (un(k).shape, x.shape) for k, x in v.items()})
if npz: j.update(v); np.savez(out, **j)
else: j.update({k: base64.b64encode(np.ascontiguousarray(x, f).tobytes()).decode() for k, x in v.items()}); json.dump(j, open(out, 'w'))
