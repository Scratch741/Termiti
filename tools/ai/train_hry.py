"""python train_hry.py <výstup.json> <data1> … – jeden krok posilovaného učení rady (rada.js) z her gen.js … hry (PPO: zvolené tahy, které vedly k výhře častěji, než se čekalo, se posílí). INIT = rada, která hry hrála. Jen NumPy."""
import sys, os, json, base64, time, numpy as np
out, files = sys.argv[1], sys.argv[2:]; env = lambda k, d: type(d)(os.environ.get(k, d)); f32 = np.float32
D, N3, EX, SLOT, MD = [int(v) for v in os.environ['ROZMER'].split(',')]; W = (D + EX) * 4 + N3; TW = 5 + MD; F = D + N3 + EX
XD, XC, T, Hh, off, hoff = [], [], [], [], 0, 0; MAX = env('MAX', 600000); VIDI = env('VIDI', 0); VW = D * 4 + N3; OD, OC = [], []   # VIDI: kritik vidí i pozici očima soupeře, rada ne
for f in files:
    try: a = np.fromfile(f + '.s', np.uint8); t = np.fromfile(f + '.t', f32); h = np.fromfile(f + '.h', f32)
    except OSError: continue
    h = h.reshape(-1, 4); n = min(len(a) // W, len(h))
    if VIDI: q = np.fromfile(f + '.v', np.uint8); n = min(n, len(q) // VW); q = q[:n * VW].reshape(-1, VW); OD.append(np.ascontiguousarray(q[:, :D * 4]).view(f32).astype(np.float16)); OC.append(q[:, D * 4:].copy()); del q
    a = a[:n * W].reshape(-1, W); t = t[:len(t) // TW * TW].reshape(-1, TW); t = t[t[:, 0] < n]
    if not n: continue
    XD.append(np.ascontiguousarray(a[:, :(D + EX) * 4]).view(f32)); XC.append(a[:, (D + EX) * 4:]); T.append((t[:, 0].astype(np.int64) + off, t[:, 1].astype(np.int64), t[:, 2] > .5, t[:, 5:])); h = h[:n].astype(np.float64); h[:, 0] += hoff; hoff += 1 << 24; Hh.append(h); off += n
    if off > MAX: break
XD, XC = np.concatenate(XD), np.concatenate(XC); G, slot, vol, MV = (np.concatenate([t[i] for t in T]) for i in range(4)); Hh = np.concatenate(Hh); ns = len(XD); start = np.searchsorted(G, np.arange(ns + 1)); R, L0 = Hh[:, 1].astype(f32), Hh[:, 2].astype(f32)
if VIDI: OD = np.concatenate(OD); OC = np.concatenate(OC)
getv = lambda i: np.concatenate([get(i), OD[i].astype(f32), OC[i].astype(f32)], 1) if VIDI else get(i); FV = F + (D + N3 if VIDI else 0)
get = lambda i: np.concatenate([XD[i][:, :D], XC[i].astype(f32), XD[i][:, D:]], 1)
j = json.load(open(os.environ['INIT'])); un = lambda k: np.frombuffer(base64.b64decode(j[k]), f32).copy(); H, L = j['H1'], j['H2']; rng = np.random.default_rng()
P = dict(W1=un('W1').reshape(F, H), b1=un('b1'), ES=un('ES').reshape(SLOT, H), EM=un('EM').reshape(MD, H), W2=un('W2').reshape(H, L), b2=un('b2'), W3=un('W3').reshape(L, 1))
PODIL, VYN, UTLUM = env('PODIL', 1.), env('VYN', 0.), env('UTLUM', .2); KR = env('KRITIK', ''); HV = env('HV', 64)   # kritik = samostatná síť, která z pozice odhadne výsledek (jen pro učení)
if os.path.exists(KR): z = np.load(KR); P.update({k: z[k] for k in ('V1', 'c1', 'V2', 'c2')})
else: P.update(V1=rng.normal(0, .03, (FV, HV)).astype(f32), c1=np.zeros(HV, f32), V2=rng.normal(0, .05, (HV, 1)).astype(f32), c2=np.zeros(1, f32))
sig = lambda z: 1 / (1 + np.exp(-np.clip(z, -30, 30))); TAU, CLIP, ENT = env('TAU', .03), env('CLIP', .2), env('ENT', .003); LR, LRV, B = env('LR', 3e-4), env('LRV', 1e-3), 2048
def davka(si):
    ln = start[si + 1] - start[si]; r = np.repeat(np.arange(len(si)), ln); return r, np.repeat(start[si] - np.concatenate([[0], np.cumsum(ln)[:-1]]), ln) + np.arange(ln.sum()), np.concatenate([[0], np.cumsum(ln)[:-1]])
m = {k: np.zeros_like(v) for k, v in P.items()}; v2 = {k: np.zeros_like(v) for k, v in P.items()}; cas = dict.fromkeys(P, 0)
def krok(q, g, lr):
    cas[q] += 1; t = cas[q]; m[q] = .9 * m[q] + .1 * g; v2[q] = .999 * v2[q] + .001 * g * g; P[q] -= (lr * (m[q] / (1 - .9 ** t)) / (np.sqrt(v2[q] / (1 - .999 ** t)) + 1e-8)).astype(f32)
def hodnota(X): h = np.maximum(X @ P['V1'] + P['c1'], 0); return h, (h @ P['V2'] + P['c2'])[:, 0]
t0 = time.time(); bce = lambda v, y: float(-(y * np.log(np.clip(v, 1e-6, 1)) + (1 - y) * np.log(np.clip(1 - v, 1e-6, 1))).mean())
# Odhad se dělá před učením kritika, tedy na hrách, které ještě neviděl (jinak si je zapamatuje podle balíčků). NOVY kritik se první krok jen učí a rada se nemění.
NOVY = not os.path.exists(KR); V = np.concatenate([sig(hodnota(getv(np.arange(i, min(ns, i + 8192))))[1]) for i in range(0, ns, 8192)]).astype(f32); poctiva = bce(V, R)
for ep in range(env('EPV', 2)):
    o = rng.permutation(ns)[:int(ns * PODIL)]; ztr = 0   # PODIL = jaká část pozic se kritik učí (pozice téže hry jsou si podobné), VYN = jaká část vstupů se při učení náhodně vynechá
    for i in range(0, len(o) - B + 1, B):
        X = getv(o[i:i + B])
        if VYN: X *= (rng.random(X.shape, f32) >= VYN) / f32(1 - VYN)
        h, z = hodnota(X); y = R[o[i:i + B]]; d = ((sig(z) - y) / B)[:, None].astype(f32); gh = (d @ P['V2'].T) * (h > 0); p = np.clip(sig(z), 1e-6, 1 - 1e-6); ztr += -(y * np.log(p) + (1 - y) * np.log(1 - p)).mean()
        for q, g in (('V1', X.T @ gh), ('c1', gh.sum(0)), ('V2', h.T @ d), ('c2', d.sum(0))): krok(q, g, LRV)
        P['V1'] *= 1 - LRV * UTLUM
    ztr /= max(1, len(o) // B)
# výhoda: GAE po rozhodnutích téhož hráče v téže hře (stavy jsou v souboru za sebou v pořadí hry)
LAM = env('LAM', .95); A = np.zeros(ns, f32); o = np.lexsort((np.arange(ns), Hh[:, 0])); hid = Hh[o, 0]; posl = np.r_[hid[1:] != hid[:-1], True]; dalsi = np.r_[V[o][1:], 0]; delta = np.where(posl, R[o], dalsi) - V[o]
kraj = np.flatnonzero(posl); zac = np.r_[0, kraj[:-1] + 1]; delky = kraj - zac + 1; acc = np.zeros(len(kraj), f32); ao = np.zeros(ns, f32)
for k in range(delky.max()): u = delky > k; ix = kraj[u] - k; acc[u] = delta[ix] + LAM * acc[u]; ao[ix] = acc[u]
A[o] = ao; adv = (A - A.mean()) / (A.std() + 1e-8); kl = ent = zm = 0; nb = 1
for ep in range(0 if NOVY else env('EP', 2)):
    o = rng.permutation(ns); kl = ent = zm = nb = 0
    for i in range(0, ns - B + 1, B):
        si = o[i:i + B]; X = get(si); r, mi, e = davka(si); s = X @ P['W1'] + P['b1']; h = np.maximum(s[r] + P['ES'][slot[mi]] + MV[mi] @ P['EM'], 0); k = np.maximum(h @ P['W2'] + P['b2'], 0); z = (k @ P['W3'])[:, 0] / TAU
        z -= np.maximum.reduceat(z, e)[r]; ex = np.exp(z); p = ex / np.add.reduceat(ex, e)[r]; lp = np.log(np.maximum(p, 1e-12)); vv = vol[mi]; lv = np.zeros(B, f32); lv[r[vv]] = lp[vv]; pom = np.exp(np.clip(lv - L0[si], -10, 10)); a = adv[si]; use = ~(((pom > 1 + CLIP) & (a > 0)) | ((pom < 1 - CLIP) & (a < 0))); w = np.where(use, pom * a, 0)
        Hs = -np.add.reduceat(p * lp, e); g = (-(w[r] * (vv - p)) + ENT * p * (lp + Hs[r])) / TAU / B; g = g.astype(f32)[:, None]
        gk = (g @ P['W3'].T) * (k > 0); gh = (gk @ P['W2'].T) * (h > 0); gs = np.add.reduceat(gh, e, 0); ge = np.zeros_like(P['ES']); np.add.at(ge, slot[mi], gh)
        for q, gg in (('W1', X.T @ gs), ('b1', gs.sum(0)), ('ES', ge), ('EM', MV[mi].T @ gh), ('W2', h.T @ gk), ('b2', gk.sum(0)), ('W3', k.T @ g)): krok(q, gg, LR)
        kl += float((L0[si] - lv).mean()); ent += float(Hs.mean()); zm += float((~use).mean()); nb += 1
    if kl / nb > .05: break
if KR: np.savez(KR, **{k: P[k] for k in ('V1', 'c1', 'V2', 'c2')})
print(f'stavu {ns}, her {len(kraj)}, chyba kritika {poctiva:.4f} (na naučených {ztr:.4f}), posun {kl/nb:.4f}, nahodnost {ent/nb:.3f}, orezano {zm/nb:.2f} ({time.time()-t0:.0f} s)')
json.dump(dict(F=F, SLOT=SLOT, MD=MD, H1=H, H2=L, chyba=0, **{k: base64.b64encode(np.ascontiguousarray(P[k], f32).tobytes()).decode() for k in ('W1', 'b1', 'ES', 'EM', 'W2', 'b2', 'W3')}), open(out, 'w'))
