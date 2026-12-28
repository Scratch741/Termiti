"""python train_rada.py <výstup.json> <data1> [data2 …] – naučí radu (rada.js) z dat gen.js … dohra: o kolik je tah lepší než tah AI ze hry. Jen NumPy."""
import sys, os, json, base64, time, numpy as np
out, files = sys.argv[1], sys.argv[2:]; env = lambda k, d: type(d)(os.environ.get(k, d))
D, N3, EX, SLOT, MD = [int(v) for v in os.environ['ROZMER'].split(',')]; W = (D + EX) * 4 + N3; TW = 5 + MD
XD, XC, T, G, off = [], [], [], [], 0
for f in files:
    try: a = np.fromfile(f + '.s', np.uint8); t = np.fromfile(f + '.t', np.float32)
    except OSError: continue
    a = a[:len(a) // W * W].reshape(-1, W); t = t[:len(t) // TW * TW].reshape(-1, TW).copy(); n = len(a); t = t[t[:, 0] < n]
    if not n: continue
    XD.append(np.ascontiguousarray(a[:, :(D + EX) * 4]).view(np.float32)); XC.append(a[:, (D + EX) * 4:]); t[:, 0] += 0; G.append(t[:, 0].astype(np.int64) + off); T.append(t); off += n
XD, XC, T, G = map(np.concatenate, (XD, XC, T, G)); F = D + N3 + EX; ns = len(XD)
o = np.argsort(G, kind='stable'); T, G = T[o], G[o]; start = np.searchsorted(G, np.arange(ns + 1))
slot = T[:, 1].astype(np.int64); d = T[:, 2]; cnt = T[:, 3]; ja = T[:, 4] > .5; MV = T[:, 5:]
def get(i): return np.concatenate([XD[i][:, :D], XC[i].astype(np.float32), XD[i][:, D:]], 1)
rng = np.random.default_rng(env('SEED', 1)); blok = np.arange(ns) // 400; val = (blok * 2654435761 % 1000) < 60; ti, vi = np.where(~val)[0], np.where(val)[0]   # kontrola po celých blocích her
H, L = env('H', 128), 32
P = dict(W1=rng.normal(0, .05, (F, H)), b1=np.zeros(H), ES=rng.normal(0, .05, (SLOT, H)), EM=rng.normal(0, .05, (MD, H)), W2=rng.normal(0, (2 / H) ** .5, (H, L)), b2=np.zeros(L), W3=rng.normal(0, .05, (L, 1))); P = {k: v.astype(np.float32) for k, v in P.items()}
if os.environ.get('INIT'):
    j = json.load(open(os.environ['INIT'])); P = {k: np.frombuffer(base64.b64decode(j[k]), np.float32).reshape(v.shape).copy() for k, v in P.items()}
def davka(si):
    ln = start[si + 1] - start[si]; r = np.repeat(np.arange(len(si)), ln); mi = np.repeat(start[si] - np.concatenate([[0], np.cumsum(ln)[:-1]]), ln) + np.arange(ln.sum()); return r, mi
def fwd(X, r, mi, P, mask=None):
    s = X @ P['W1'] + P['b1']; z1 = s[r] + P['ES'][slot[mi]] + MV[mi] @ P['EM']; h = np.maximum(z1, 0)
    if mask is not None: h = h * mask[r]
    k = np.maximum(h @ P['W2'] + P['b2'], 0); return h, k, (k @ P['W3'])[:, 0], z1
def rozdil(z, r, mi, n):   # odečti hodnotu tahu AI ze hry
    b = np.zeros(n, np.float32); j = ja[mi]; b[r[j]] = z[j]; return z - b[r], b
def zkus(P, idx):
    e = w = 0; zisk = moz = cel = 0
    for i in range(0, len(idx), 2048):
        si = idx[i:i + 2048]; r, mi = davka(si); z = fwd(get(si), r, mi, P)[2]; a, _ = rozdil(z, r, mi, len(si)); q = ~ja[mi]; e += (cnt[mi][q] * (a[q] - d[mi][q]) ** 2).sum(); w += cnt[mi][q].sum()
        o = np.lexsort((a, r)); last = np.r_[r[o][1:] != r[o][:-1], True]; b = o[last]; use = a[b] > .01; zisk += np.where(use, d[mi][b], 0).sum(); cel += len(b); moz += use.sum()
    return e / w, zisk / cel, moz / cel
m = {k: np.zeros_like(v) for k, v in P.items()}; v2 = {k: np.zeros_like(v) for k, v in P.items()}; t = 0; EP, B, LR = env('EP', 8), 512, env('LR', 1.5e-3); wd = env('WD', .2); DI = env('DI', .3); DH = env('DH', .15); best = 1e9; t0 = time.time(); steps = EP * (len(ti) // B)
nul = float((cnt[~ja] * d[~ja] ** 2).sum() / cnt[~ja].sum()); print(f'stavu {ns}, tahu {len(T)}, nulova chyba {nul:.5f}, sum mereni asi {float((cnt[~ja]*.5/np.maximum(cnt[~ja],1)).sum()/cnt[~ja].sum()):.5f}', flush=True)
for ep in range(EP):
    ti = rng.permutation(ti)
    for i in range(0, len(ti) - B + 1, B):
        si = ti[i:i + B]; X = get(si); X[:, D:D + N3] *= (rng.random((B, N3), np.float32) > DI) / (1 - DI); r, mi = davka(si); mask = (rng.random((B, H), np.float32) > DH).astype(np.float32) / (1 - DH)
        h, k, z, _ = fwd(X, r, mi, P, mask); a, _ = rozdil(z, r, mi, B); wq = cnt[mi] / 32 * ~ja[mi]; g = (wq * (a - d[mi]) * 2 / B).astype(np.float32); j = ja[mi]; g[j] = -np.bincount(r, g, B)[r[j]]   # tah AI ze hry nese opačný součet
        g = g[:, None]; gk = (g @ P['W3'].T) * (k > 0); gh = (gk @ P['W2'].T) * (h > 0) * mask[r]; gs = np.zeros((B, H), np.float32); np.add.at(gs, r, gh) if False else None
        e = np.flatnonzero(np.r_[True, r[1:] != r[:-1]]); gs[r[e]] = np.add.reduceat(gh, e, 0); ge = np.zeros_like(P['ES']); np.add.at(ge, slot[mi], gh)
        Gd = dict(W1=X.T @ gs, b1=gs.sum(0), ES=ge, EM=MV[mi].T @ gh, W2=h.T @ gk, b2=gk.sum(0), W3=k.T @ g); t += 1; lr = LR * (.5 + .5 * np.cos(np.pi * t / steps)) + 1e-5
        for q, gg in Gd.items():
            m[q] = .9 * m[q] + .1 * gg; v2[q] = .999 * v2[q] + .001 * gg * gg; P[q] -= (lr * (m[q] / (1 - .9 ** t)) / (np.sqrt(v2[q] / (1 - .999 ** t)) + 1e-8)).astype(np.float32)
            if q in ('W1', 'ES', 'W2'): P[q] *= 1 - lr * wd
    e, zisk, podil = zkus(P, vi); print(f'kolo {ep+1}: chyba {e:.5f} zisk na rozhodnuti {100*zisk:.2f} % zmenenych tahu {100*podil:.0f} % ({time.time()-t0:.0f} s)', flush=True)
    if e < best: best = e; bp = {k: v.copy() for k, v in P.items()}
json.dump(dict(F=F, SLOT=SLOT, MD=MD, H1=H, H2=L, chyba=float(best), **{k: base64.b64encode(np.ascontiguousarray(v, np.float32).tobytes()).decode() for k, v in bp.items()}), open(out, 'w'))
