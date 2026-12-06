"""Řev Kostěného draka (169) z variant Stable Audio 3 (tools/sa3_gen.py tools/zvuky_batches/kosteny_drak.json).
Použití: python tools/zvuk_kosteny_drak.py [varianta]   např. rev_hluboky_v4 (výchozí)
Ořízne ticho tak, aby řev nastoupil v 0,10 s (cue "169" v BattleFxSound.kt = otevření tlamy), přidá chrastění kostí
(fxs_temny), dozvuk doztratí a srovná hlasitost. Spouštět z kořene repa."""
import sys, wave, numpy as np
D = 'design/zvuky_dalsi/kosteny_drak/'; R = 'app/src/main/res/raw/'; SR = 44100
v = sys.argv[1] if len(sys.argv) > 1 else 'rev_hluboky_v4'
def load(p):
    w = wave.open(p); a = np.frombuffer(w.readframes(w.getnframes()), '<i2').reshape(-1, w.getnchannels()) / 32768
    if w.getnchannels() == 1: a = np.repeat(a, 2, 1)
    s = w.getframerate() / SR
    return np.stack([np.interp(np.arange(0, len(a) - 1, s), np.arange(len(a)), a[:, c]) for c in (0, 1)]) if s != 1 else a.T
a = load(D + v + '.wav'); m = a.mean(0)
h = int(.01 * SR); e = np.sqrt(np.convolve(m * m, np.ones(h) / h, 'same')); on = int(np.argmax(e > e.max() * .2))
a = a[:, max(0, on - int(.10 * SR)):]
end = len(e) - int(np.argmax(e[::-1] > e.max() * .03)) - max(0, on - int(.10 * SR))
n = min(a.shape[1], end + int(.35 * SR)); a = a[:, :n]
t = load(R + 'fxs_temny.wav'); t = t[:, :n] * .25; a[:, :t.shape[1]] += t
f = int(.4 * SR); a[:, -f:] *= np.cos(np.linspace(0, np.pi / 2, f)); a[:, :80] *= np.linspace(0, 1, 80)
k = int(.4 * SR); a *= 10 ** (-13 / 20) / np.sqrt(np.convolve((a ** 2).mean(0), np.ones(k) / k, 'valid').max()); a = .89 * np.tanh(a / .89)
o = wave.open(R + 'kosteny_drak.wav', 'wb'); o.setnchannels(2); o.setsampwidth(2); o.setframerate(SR); o.writeframes((a.T * 32767).astype('<i2').tobytes()); o.close()
print(v, '-> kosteny_drak.wav', round(n / SR, 2), 's')
