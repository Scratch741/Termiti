"""python rozsir.py <rada.json> <výstup.json> <H1> <H2> – zvětší radu (rada.js) beze změny hry: nové neurony mají náhodné vstupy a skoro nulové výstupy, učení je pak začne používat."""
import sys, json, base64, numpy as np
j = json.load(open(sys.argv[1])); H, L = int(sys.argv[3]), int(sys.argv[4]); h, l = j['H1'], j['H2']; f = np.float32; rng = np.random.default_rng(7)
un = lambda k, s: np.frombuffer(base64.b64decode(j[k]), f).reshape(s)
def sirsi(a, n, s): b = rng.normal(0, s, (a.shape[0], n)).astype(f); b[:, :a.shape[1]] = a; return b
W1, ES, EM = (un(k, (-1, h)) for k in ('W1', 'ES', 'EM')); W2, W3 = un('W2', (h, l)), un('W3', (l, 1))
N = dict(W1=sirsi(W1, H, W1.std()), ES=sirsi(ES, H, ES.std()), EM=sirsi(EM, H, EM.std()), b1=np.r_[un('b1', -1), np.zeros(H - h, f)], b2=np.r_[un('b2', -1), np.zeros(L - l, f)])
w2 = np.zeros((H, L), f); w2[:h, :l] = W2; w2[:h, l:] = rng.normal(0, W2.std(), (h, L - l)); w2[h:, l:] = rng.normal(0, W2.std(), (H - h, L - l))   # nové → staré = 0, hra se nezmění
w3 = np.zeros((L, 1), f); w3[:l] = W3; w3[l:, 0] = rng.normal(0, 1e-3, L - l); w2[h:, :l] = 0; N.update(W2=w2, W3=w3)
json.dump({**{k: v for k, v in j.items() if k not in N}, 'H1': H, 'H2': L, **{k: base64.b64encode(np.ascontiguousarray(v, f).tobytes()).decode() for k, v in N.items()}}, open(sys.argv[2], 'w')); print('ok', H, L)
