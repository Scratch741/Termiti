"""Temný mág: temny_mag.wav (sbor, vrčení, šepot narůstající k úderu) a fxs_temny.wav (poslední rána).
Vrstvy ze Stable Audio: design/zvuky_dalsi/temny_mag_*.wav. Použití: python tools/zvuk_temny_mag.py"""
import wave, numpy as np
D = 'design/zvuky_dalsi/'; R = 'app/src/main/res/raw/'; SR = 44100; HIT = 2.1

def load(n, q=1.0):
    w = wave.open(D + f'temny_mag_{n}.wav'); a = np.frombuffer(w.readframes(w.getnframes()), '<i2').reshape(-1, w.getnchannels()).mean(1) / 32768
    return np.interp(np.arange(0, len(a) - 1, q), np.arange(len(a)), a)      # q < 1 = hlubší a delší

def hp(a, f):                                                                  # reproduktor telefonu hluboké tóny nezahraje
    s = np.fft.rfft(a); fr = np.fft.rfftfreq(len(a), 1 / SR); return np.fft.irfft(s / (1 + (f / np.maximum(fr, 1)) ** 4), len(a))

def env(n, pts): t, v = zip(*pts); return np.interp(np.arange(n) / SR, t, v)

def verb(a, sec, seed):
    r = np.random.default_rng(seed); n = int(sec * SR); ir = r.normal(size=n) * np.exp(-np.arange(n) / n * 5); ir = np.convolve(ir, np.ones(6) / 6, 'same'); ir /= np.sqrt((ir ** 2).sum())
    L = len(a) + n; return np.fft.irfft(np.fft.rfft(a, L) * np.fft.rfft(ir, L), L)

def put(buf, a, t, g, pan=0.0):
    i = int(t * SR); a = a[:max(0, buf.shape[1] - i)]
    buf[0, i:i + len(a)] += a * g * np.sqrt((1 - pan) / 2); buf[1, i:i + len(a)] += a * g * np.sqrt((1 + pan) / 2)

def master(x, db, drive):
    x = np.tanh(x / np.abs(x).max() * drive); k = int(.4 * SR); m = hp(x.mean(0), 150) ** 2
    x *= 10 ** (db / 20) / np.sqrt(np.convolve(m, np.ones(k) / k, 'valid').max())
    c = .89; return c * np.tanh(x / c)

def save(p, x):
    o = wave.open(p, 'wb'); o.setnchannels(x.shape[0]); o.setsampwidth(2); o.setframerate(SR); o.writeframes((x.T * 32767).astype('<i2').tobytes()); o.close()
    print(p, round(x.shape[1] / SR, 2), 's', [int(20 * np.log10(np.sqrt((x[:, i:i + SR // 5] ** 2).mean()) + 1e-5)) for i in range(0, x.shape[1], SR // 5)])

# ── nárůst ──
n = int(3.3 * SR); b = np.zeros((2, n))
put(b, load('b_v4', .84), 0, .75, -.25); put(b, load('b_v2', .8), .05, .5, .3)              # sbor, druhý rozladěný
put(b, hp(load('vrceni_v3', .78), 90), 0, .75); put(b, hp(load('vrceni_v1', .62), 80), .3, .45, -.3)
put(b, verb(load('septani_v4', .92), .7, 1), 0, .4, .7); put(b, verb(load('septani_v1', .74), .7, 2), .25, .4, -.7)   # šepot ze stran
rev = load('uder_v2', .9)[::-1][-int(HIT * SR):]; put(b, rev, HIT - len(rev) / SR, .7)                         # obrácený úder = nasátí
b *= env(n, [(0, .0), (.06, .4), (.5, .5), (1.5, .85), (HIT, 1.0), (HIT + .12, .55), (2.7, .3), (3.3, 0)])
save(R + 'temny_mag.wav', master(b, -14.5, 1.8))
# ── poslední rána ──
n = int(2.0 * SR); h = np.zeros((1, n))
def mono(a, t, g): i = int(t * SR); a = a[:n - i]; h[0, i:i + len(a)] += a * g
mono(load('uder_v2', .78), 0, 1.0); mono(load('uder_v5', 1.0), 0, .6)
w = wave.open(R + 'fxs_vybuch.wav'); v = np.frombuffer(w.readframes(w.getnframes()), '<i2') / 32768; mono(hp(v, 90), 0, .95)
g = hp(load('vrceni_v4', .6), 90); mono(g * env(len(g), [(0, 0), (.05, 1), (.5, .7), (1.4, 0)]), 0, .7)   # zavrčení v dozvuku
s = verb(load('septani_v2', .7), .9, 3)[int(.5 * SR):]; mono(s * env(len(s), [(0, 0), (.4, 1), (1.6, 0)]), .25, .35)
h *= env(n, [(0, 0), (.003, 1), (1.3, 1), (2.0, 0)])
save(R + 'fxs_temny.wav', master(h, -13, 2.2))
