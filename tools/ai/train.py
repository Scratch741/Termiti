"""python train.py <výstup.json> <data1> [data2 …]   – naučí síť odhadovat výhru z dat od gen.js (jen NumPy)."""
import sys, json, base64, time, numpy as np
out, files = sys.argv[1], sys.argv[2:]
M = [np.fromfile(f + '.m').reshape(-1, 3) for f in files]
N3 = 3 * 260; import os; D0 = (os.path.getsize(files[0] + '.x') // len(M[0]) - N3) // 4; F = D0 + N3
plan = np.concatenate([np.full(len(m), np.nanmax(np.abs(m[:, 2])) <= 1) for m in M])   # hry s plánováním: 3. údaj = odhad výhry z dohrání (gen.js … hluboko)
raw = [np.fromfile(f + '.x', np.uint8).reshape(-1, D0 * 4 + N3) for f in files]; XD = np.concatenate([np.ascontiguousarray(r[:, :D0 * 4]).view(np.float32) for r in raw]); XC = np.concatenate([r[:, D0 * 4:] for r in raw]); del raw; M = np.concatenate(M)
SUP = 109; md = os.environ.get('MODE')   # poloha příznaku Super náhodný ve vstupech (2 × PER + 1, viz features.js)
if md: keep = (XD[:, SUP] > .5) == (md == 'super'); XD, XC, M, plan = XD[keep], XC[keep], M[keep], plan[keep]
def get(i): return np.concatenate([XD[i], XC[i].astype(np.float32)], 1)
y = M[:, 0].astype(np.float32); game = M[:, 1].astype(np.int64); base = np.where(plan, 0, M[:, 2]).astype(np.float32); est = np.where(plan, M[:, 2], np.nan).astype(np.float32); hasE = ~np.isnan(est)
rng = np.random.default_rng(1); val = (game * 2654435761 % 1000) < 80; ti, vi = np.where(~val)[0], np.where(val)[0]
H, K = int(os.environ.get('H', 64)), 32
sig = lambda z: 1 / (1 + np.exp(-np.clip(z, -30, 30)))
def auc(z, t):
    m = t != .5; z, t = z[m], t[m]; r = np.empty(len(z)); r[np.argsort(z)] = np.arange(len(z)); p = t.sum(); return (r[t == 1].sum() - p * (p - 1) / 2) / (p * (len(t) - p))
def loss(z, t): p = np.clip(sig(z), 1e-6, 1 - 1e-6); return float(-(t * np.log(p) + (1 - t) * np.log(1 - p)).mean())
# srovnání: ruční bodování převedené na šanci
b = np.clip(base, -200, 200); s, bs = min((loss(b[ti] / k, y[ti]), k) for k in (8, 12, 16, 20, 25, 30, 40, 60)); print(f'vzorku {len(y)}, kontrolnich {len(vi)} | rucni bodovani: chyba {loss(b[vi]/bs, y[vi]):.4f} AUC {auc(b[vi], y[vi]):.4f}', flush=True)
P = [rng.normal(0, .05, (F, H)), np.zeros(H), rng.normal(0, (2 / H) ** .5, (H, K)), np.zeros(K), rng.normal(0, .1, (K, 1)), np.zeros(1)]
P = [p.astype(np.float32) for p in P]
if os.environ.get('INIT'):   # pokračovat od hotové sítě
    j = json.load(open(os.environ['INIT'])); P = [np.frombuffer(base64.b64decode(j[k]), np.float32).reshape(p.shape).copy() for k, p in zip(['W1', 'b1', 'W2', 'b2', 'W3', 'b3'], P)]
LR = float(os.environ.get('LR', 1.5e-3)); m = [np.zeros_like(p) for p in P]; v = [np.zeros_like(p) for p in P]; t = 0
def fwd(x, P): h = np.maximum(x @ P[0] + P[1], 0); k = np.maximum(h @ P[2] + P[3], 0); return h, k, (k @ P[4] + P[5])[:, 0]
pred = lambda idx, P: np.concatenate([fwd(get(idx[i:i + 8192]), P)[2] for i in range(0, len(idx), 8192)])
B, EP, best, bestP, t0 = 1024, int(os.environ.get('EP', 8)), 9, None, time.time(); WD = np.full((F, 1), float(os.environ.get('WD', .3)), np.float32); WD[D0:] = float(os.environ.get('WDK', 3.0))   # jednotlivé karty brzdit víc než souhrnné vlastnosti
DROP_IN, DROP_H = float(os.environ.get('DI', .35)), float(os.environ.get('DH', .25))
TD = float(os.environ.get('TD', 0)); ROLL = float(os.environ.get('ROLL', .7)); mixE = lambda a: np.where(hasE, (1 - ROLL) * y + ROLL * np.nan_to_num(est), a).astype(np.float32); yt = mixE(y); same = np.zeros(len(y), bool); same[:-2] = game[2:] == game[:-2]   # o dva řádky dál = můj další tah
z0 = pred(vi, P); e0 = est[vi][hasE[vi]]; print(f'start: vuci planovani {loss(z0[hasE[vi]], e0) if hasE[vi].any() else 0:.4f} (nejmin mozne {loss(np.log(np.clip(e0,1e-4,1-1e-4)/(1-np.clip(e0,1e-4,1-1e-4))), e0) if hasE[vi].any() else 0:.4f}) AUC {auc(z0, y[vi]):.4f} | odhad sam AUC {auc(np.nan_to_num(est[vi],nan=.5), y[vi]):.4f}', flush=True)
for ep in range(EP):
    if TD and ep >= 3:
        pv = sig(pred(np.arange(len(y)), P)).astype(np.float32); nx = np.where(same)[0]; yt = y.copy()
        for _ in range(1): yt[nx] = (1 - TD) * y[nx] + TD * pv[nx + 2]
        yt = mixE(yt)
    ti = rng.permutation(ti)
    for i in range(0, len(ti) - B + 1, B):
        x, yy = get(ti[i:i + B]), yt[ti[i:i + B]]; x[:, D0:] *= (rng.random((B, F - D0), np.float32) > DROP_IN) / (1 - DROP_IN)
        h = np.maximum(x @ P[0] + P[1], 0) * (rng.random((B, H), np.float32) > DROP_H).astype(np.float32) / (1 - DROP_H); k = np.maximum(h @ P[2] + P[3], 0); z = (k @ P[4] + P[5])[:, 0]; d = ((sig(z) - yy) / B)[:, None].astype(np.float32)
        gk = (d @ P[4].T) * (k > 0); gh = (gk @ P[2].T) * (h > 0); G = [x.T @ gh, gh.sum(0), h.T @ gk, gk.sum(0), k.T @ d, d.sum(0)]
        t += 1; lr = LR * (.5 + .5 * np.cos(np.pi * t / (EP * (len(ti) // B)))) + 2e-5
        for j, g in enumerate(G):
            m[j] = .9 * m[j] + .1 * g; v[j] = .999 * v[j] + .001 * g * g
            P[j] -= (lr * (m[j] / (1 - .9 ** t)) / (np.sqrt(v[j] / (1 - .999 ** t)) + 1e-8)).astype(np.float32)
            if j == 0: P[0] *= 1 - lr * WD
            if j == 2: P[2] *= 1 - lr * .3
    zv = pred(vi, P); l = loss(zv, y[vi]); le = loss(zv[hasE[vi]], est[vi][hasE[vi]]) if hasE[vi].any() else 0; l = l + le; print(f'kolo {ep+1}: vuci planovani {le:.4f} chyba {l:.4f} AUC {auc(zv, y[vi]):.4f} ({time.time()-t0:.0f} s)', flush=True)
    if l < best: best, bestP = l, [p.copy() for p in P]
e = lambda a: base64.b64encode(np.ascontiguousarray(a, np.float32).tobytes()).decode()
json.dump(dict(F=F, H1=H, H2=K, chyba=best, W1=e(bestP[0]), b1=e(bestP[1]), W2=e(bestP[2]), b2=e(bestP[3]), W3=e(bestP[4]), b3=e(bestP[5])), open(out, 'w'))
