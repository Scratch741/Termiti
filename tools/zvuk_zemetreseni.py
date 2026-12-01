"""Velké zemětřesení: dunění s kamením, praskání země a tři údery zřícení (0,75 / 1,0 / 1,25 s – jako v BattleFx.quake).
Vrstvy v design/zvuky_dalsi/zemetreseni_* (Stable Audio) + původní nahrávka jako hluboký základ. Spouštět z kořene repa."""
import wave, numpy as np
D = 'design/zvuky_dalsi/'; SR = 44100; n = int(2.7 * SR); b = np.zeros((2, n))
def load(p):
    w = wave.open(p); assert w.getsampwidth() == 2
    a = np.frombuffer(w.readframes(w.getnframes()), '<i2').reshape(-1, w.getnchannels()).mean(1) / 32768
    return a, w.getframerate()
def put(p, t, g, pan=0.0, q=1.0, hp=0):
    a, r = load(p); s = q * r / SR; a = np.interp(np.arange(0, len(a) - 1, s), np.arange(len(a)), a)
    if hp: F = np.fft.rfftfreq(len(a), 1 / SR); a = np.fft.irfft(np.fft.rfft(a) * (1 - np.exp(-(F / hp) ** 2)), len(a))
    a = np.tanh(2.2 * a / np.percentile(np.abs(a), 99.7)) / 1.0   # ostré špičky dolů, tělo nahoru
    i = int(t * SR); a = a[:n - i] * g; b[0, i:i + len(a)] += a * np.sqrt((1 - pan) / 2); b[1, i:i + len(a)] += a * np.sqrt((1 + pan) / 2)
put(D + 'velke_zemetreseni_puvodni.wav', .72, .5)
put(D + 'zemetreseni_duneni_v2.wav', 0, .42, -.3, .8, 120); put(D + 'zemetreseni_duneni_v3.wav', .3, .4, .35, .72, 120)
for i, t in enumerate((.02, .2, .4, .58)): put(D + 'zemetreseni_praskani_v2.wav', t, .3 + .05 * i, -.5 + .3 * i, .75 + .1 * (i % 2), 150)
for (v, t, g, p, q) in ((1, .74, .75, 0, .8), (5, .99, .7, -.35, .72), (4, 1.24, .95, .3, .66)): put(D + 'zemetreseni_zriceni_v%d.wav' % v, t, g, p, q, 70)
f = int(.5 * SR); b[:, -f:] *= np.cos(np.linspace(0, np.pi / 2, f)); b[:, :int(.04 * SR)] *= np.linspace(0, 1, int(.04 * SR))
k = int(.4 * SR); b *= 10 ** (-12 / 20) / np.sqrt(np.convolve((b ** 2).mean(0), np.ones(k) / k, 'valid').max()); b = .89 * np.tanh(b / .89)
o = wave.open('app/src/main/res/raw/velke_zemetreseni.wav', 'wb'); o.setnchannels(2); o.setsampwidth(2); o.setframerate(SR); o.writeframes((b.T * 32767).astype('<i2').tobytes()); o.close()
