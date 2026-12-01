"""Goblin šaman: hlas (RPG Sound Pack, CC0), kostěné chrastítko a buben. Vrstvy v design/zvuky_dalsi/saman_*."""
import wave, numpy as np
D = 'design/zvuky_dalsi/saman_'; SR = 44100; n = int(1.5 * SR); b = np.zeros((2, n))
def put(name, t, g, pan=0.0, q=1.0, end=None):
    w = wave.open(D + name + '.wav'); assert w.getsampwidth() == 2; a = np.frombuffer(w.readframes(w.getnframes()), '<i2').reshape(-1, w.getnchannels()).mean(1) / 32768
    s = q * w.getframerate() / SR; a = np.interp(np.arange(0, len(a) - 1, s), np.arange(len(a)), a); a = a / np.abs(a).max()
    if end: a = a[:int(end * SR)]; f = int(.06 * SR); a[-f:] *= np.linspace(1, 0, f)
    i = int(t * SR); a = a[:n - i] * g; b[0, i:i + len(a)] += a * np.sqrt((1 - pan) / 2); b[1, i:i + len(a)] += a * np.sqrt((1 + pan) / 2)
put('hlas_cc0', 0, .85, 0, .95, .6)
put('buben_v4', .46, 1.0, 0, .7); put('buben_v4', .98, .45, 0, .8)                       # hůl o zem
for i, (t, g) in enumerate([(.02, .3), (.2, .32), (.5, .5), (.68, .42), (.86, .36), (1.0, .28), (1.14, .2)]): put('chrastitko_v%d' % (3 + i % 2), t, g, .45 if i % 2 else -.45, .55 + .03 * (i % 3))
f = int(.15 * SR); b[:, -f:] *= np.cos(np.linspace(0, np.pi / 2, f))
k = int(.4 * SR); b *= 10 ** (-14 / 20) / np.sqrt(np.convolve((b ** 2).mean(0), np.ones(k) / k, 'valid').max()); b = .89 * np.tanh(b / .89)
o = wave.open('app/src/main/res/raw/goblin_saman.wav', 'wb'); o.setnchannels(2); o.setsampwidth(2); o.setframerate(SR); o.writeframes((b.T * 32767).astype('<i2').tobytes()); o.close()
