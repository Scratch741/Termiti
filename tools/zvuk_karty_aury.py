"""Zvuky karet s trvajícím efektem (Cech stavitelů, Polní tábor, Krvavý měsíc, Mor, Očista) ze Stable Audio vrstev (design/zvuky_dalsi/karty_aury) + zvuků dopadů fxs_*. Spouštět z kořene repa."""
import wave, numpy as np
D = 'design/zvuky_dalsi/karty_aury/'; R = 'app/src/main/res/raw/'; SR = 44100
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
make('cech_stavitelu', 1.7, [(D + 'cech_stavitelu_v1.wav', 0, 1, 1, 0), (X('zednik'), .1, .7, 1, -.2), (X('jerab'), .35, .5, 1, .25), (X('tezky'), .75, .6, .9, 0)], fade=.4)
make('polni_tabor', 1.7, [(D + 'polni_tabor_v3.wav', 0, 1, 1, 0), (X('roh'), 0, .45, 1, -.2), (X('ohen'), .3, .35, 1, .3), (X('sip'), .6, .4, .9, .2)], fade=.4)
make('krvavy_mesic', 1.8, [(D + 'krvavy_mesic_v1.wav', 0, 1, 1, 0), (X('temny'), 0, .45, .9, 0), (X('kov'), .5, .35, 1.1, .25), (X('krev'), .7, .3, 1, -.2)], fade=.5)
make('mor', 1.8, [(D + 'mor_v1.wav', 0, 1, 1, 0), (X('temny'), .2, .35, 1, .2)], fade=.5)  # bez pískání: letí mrtvá krysa, svist a rozprsknutí pouští efekt
make('ocista', 1.6, [(D + 'ocista_v3.wav', 0, 1, 1, 0), (X('krystal'), .05, .4, 1, -.2), (X('zvon'), .25, .3, 1.1, .2)], fade=.45)
