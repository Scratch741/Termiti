"""Zvuky karet verze 0.10.3 ze Stable Audio vrstev (design/zvuky_dalsi/karty_0103) + zvuků dopadů fxs_*. Spouštět z kořene repa."""
import wave, numpy as np
D = 'design/zvuky_dalsi/karty_0103/'; R = 'app/src/main/res/raw/'; SR = 44100
def load(p):
    w = wave.open(p); assert w.getsampwidth() == 2
    a = np.frombuffer(w.readframes(w.getnframes()), '<i2').reshape(-1, w.getnchannels()).mean(1) / 32768
    s = w.getframerate() / SR
    return np.interp(np.arange(0, len(a) - 1, s), np.arange(len(a)), a) if s != 1 else a
def make(name, dur, layers, fade=.25, db=-14):
    n = int(dur * SR); b = np.zeros((2, n))
    for p, t, g, q, pan in layers:
        a = load(p); a = np.interp(np.arange(0, len(a) - 1, q), np.arange(len(a)), a)
        a = np.tanh(2 * a / max(1e-6, np.percentile(np.abs(a), 99.7))); i = int(t * SR); a = a[:n - i] * g
        b[0, i:i + len(a)] += a * np.sqrt((1 - pan) / 2); b[1, i:i + len(a)] += a * np.sqrt((1 + pan) / 2)
    f = int(fade * SR); b[:, -f:] *= np.cos(np.linspace(0, np.pi / 2, f)); b[:, :80] *= np.linspace(0, 1, 80)
    k = min(n - 1, int(.4 * SR)); b *= 10 ** (db / 20) / np.sqrt(np.convolve((b ** 2).mean(0), np.ones(k) / k, 'valid').max()); b = .89 * np.tanh(b / .89)
    o = wave.open(R + name + '.wav', 'wb'); o.setnchannels(2); o.setsampwidth(2); o.setframerate(SR); o.writeframes((b.T * 32767).astype('<i2').tobytes()); o.close()
X = lambda s: R + 'fxs_%s.wav' % s
make('prulom', 1.2, [(D + 'prulom_v1.wav', 0, 1, .9, 0), (X('tezky'), 0, .6, 1, 0), (X('kamen'), .12, .5, .85, .3)])
make('zoldnerska_kumpanie', 2.2, [(D + 'zoldnerska_kumpanie_v2.wav', 0, 1, 1, -.2), (D + 'zoldnerska_kumpanie_v2.wav', .25, .55, .9, .35)])
make('lamac_bran', 1.5, [(D + 'lamac_bran_v1.wav', 0, 1, .92, 0), (X('drevo'), .05, .5, .8, -.3)])
make('meteor', 1.3, [(D + 'meteor_v2.wav', 0, 1, .92, 0), (X('vichr'), 0, .7, 1.1, .2), (X('ohen'), .3, .8, .9, -.2)], fade=.12)
make('oblehaci_vez', 1.8, [(D + 'oblehaci_vez_v4.wav', 0, 1, .95, 0), (X('drevo'), .35, .45, .9, -.4), (X('drevo'), .8, .45, .8, .4)])
make('katedrala', 2.7, [(D + 'katedrala_v2.wav', 0, 1, .95, 0)], fade=.7, db=-15)
make('entropicka_vlna', 1.8, [(D + 'entropicka_vlna_v2.wav', 0, 1, .9, 0), (X('vichr'), .05, .7, .9, -.3), (X('blesk'), .35, .5, .8, .3), (X('blesk'), .75, .5, 1, -.3)], fade=.4)
make('temna_trhlina', 2.5, [(D + 'temna_trhlina_v4.wav', 0, 1, .85, 0), (X('temny'), .1, .4, 1, 0)], fade=.5)
make('tajna_zasoba', 1.1, [(D + 'tajna_zasoba_v3.wav', 0, 1, 1, 0), (X('kov'), .5, .25, 1.2, .2)])
