"""Zvuky efektů z ComfyUI (Stable Audio) → res/raw/fxs_*.wav: ořez nástupu, hlasitost podle nejhlasitějších 100 ms.
Použití: python tools/fx_sounds_ai.py [název…]  (zdroje v ~/Pictures/Generated/zvuky/fx)"""
import os, sys, wave, numpy as np
G = os.path.expanduser('~/Pictures/Generated/zvuky/fx/')
# název: (varianta, ořez od s, cílová hlasitost dBFS[, rychlost – nižší = hlubší a delší])
S = {'zvon': (1, 0, -17, .42), 'roh': (2, 0, -16, .62), 'drevo': (2, .03, -17), 'zednik': (1, 0, -19), 'voda': (3, .1, -17), 'vichr': (2, .12, -17), 'zare': (2, 0, -18), 'list': (2, .16, -19), 'jerab': (2, 0, -19), 'sek': (2, 0, -17, .6)}
for n, (v, t, db, *q) in S.items():
    if sys.argv[1:] and n not in sys.argv[1:]: continue
    w = wave.open(G + f'fxs_{n}_v{v}.wav'); sr = w.getframerate(); ch = w.getnchannels()
    a = np.frombuffer(w.readframes(w.getnframes()), '<i2').reshape(-1, ch).mean(1) / 32768
    a = a[int(t * sr):]
    if q: a = np.interp(np.arange(0, len(a) - 1, q[0]), np.arange(len(a)), a)
    h = int(sr / 90); a = a - np.convolve(a, np.ones(h) / h, 'same')       # bez hlubokého hučení
    f = int(.004 * sr); a[:f] *= np.linspace(0, 1, f)
    k = int(.1 * sr); r = np.sqrt(max(np.convolve(a ** 2, np.ones(k) / k, 'valid')))
    x = a * 10 ** (db / 20) / r; c = .89; hi = np.abs(x) > c * .6
    x[hi] = np.sign(x[hi]) * (c * .6 + c * .4 * np.tanh((np.abs(x[hi]) - c * .6) / (c * .4)))
    o = wave.open(f'app/src/main/res/raw/fxs_{n}.wav', 'wb'); o.setnchannels(1); o.setsampwidth(2); o.setframerate(sr); o.writeframes((x * 32767).astype('<i2').tobytes()); o.close()
    sp = np.abs(np.fft.rfft(a)); fr = np.fft.rfftfreq(len(a), 1 / sr); print(n, round(len(x) / sr, 2), 's, těžiště', int((sp * fr).sum() / sp.sum()), 'Hz, špičky', [int(q) for q in fr[np.argsort(sp)[-4:]]])
