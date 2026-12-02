"""Zvuky karet verze 0.10.5 (Krvavý pakt) ze Stable Audio vrstev (design/zvuky_dalsi/karty_0105) + zvuků dopadů fxs_*. Spouštět z kořene repa."""
import wave, numpy as np
D = 'design/zvuky_dalsi/karty_0105/'; R = 'app/src/main/res/raw/'; SR = 44100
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
make('krvavy_pakt', 1.6, [(D + 'krvavy_pakt_v3.wav', 0, 1, 1, 0), (X('krev'), 0, .5, 1, -.2), (X('ohen'), .45, .7, .9, .2), (X('temny'), .3, .35, 1.1, 0)], fade=.35)
make('ziva_hradba', 1.9, [(D + 'ziva_hradba_v3.wav', 0, 1, .95, 0), (X('tezky'), .05, .6, 1, -.2), (X('kamen'), .25, .55, .9, .3), (X('kamen'), .55, .45, .8, -.3)], fade=.45)
make('nekromant', 1.9, [(D + 'nekromant_v1.wav', 0, 1, .9, 0), (X('temny'), 0, .5, 1, 0), (X('vichr'), .2, .35, 1.1, .2)], fade=.5)
make('kamen_mudrcu', 1.5, [(D + 'kamen_mudrcu_v3.wav', 0, 1, 1, 0), (X('krystal'), .05, .45, 1, -.2), (X('zisk'), .7, .4, 1, .2)], fade=.35)
make('hydra', 1.7, [(D + 'hydra_v2.wav', 0, 1, .9, 0), (X('sek'), .35, .45, .9, .2), (X('krev'), .45, .35, 1, -.2)], fade=.4)
make('hlava_hydry', 1.0, [(D + 'hlava_hydry_v1.wav', 0, 1, 1.05, 0), (X('sek'), .22, .4, 1.1, .2)], fade=.25)
make('neprurazna_magie', 1.8, [(D + 'neprurazna_magie_v3.wav', 0, 1, 1, 0), (X('kouzlo'), 0, .45, .9, 0), (X('zvon'), .15, .3, 1.2, .2)], fade=.5)
