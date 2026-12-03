"""Zvuky karet druhé vlny aur a rozhodnutí (Strážní oheň, Kovárna, Hvězdná observatoř, Propadlina, Ochromení, Válečná rada, Kronikář věků) ze Stable Audio vrstev (design/zvuky_dalsi/karty_aury2) + zvuků dopadů fxs_*. Spouštět z kořene repa."""
import wave, numpy as np
D = 'design/zvuky_dalsi/karty_aury2/'; R = 'app/src/main/res/raw/'; SR = 44100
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
make('strazni_ohen', 1.5, [(D + 'strazni_ohen_v2.wav', 0, 1, 1, 0), (X('ohen'), .05, .5, 1, -.2), (X('zare'), .3, .3, 1, .2)], fade=.4)
make('kovarna', 1.4, [(X('kov'), .05, .9, 1, -.15), (X('kov'), .4, .8, 1.05, .1), (X('kov'), .75, .85, .95, 0), (D + 'kovarna_v3.wav', .2, .6, 1, .2), (X('ohen'), 0, .25, 1, 0)], fade=.35)
make('hvezdna_observator', 1.5, [(D + 'hvezdna_observator_v2.wav', 0, 1, 1, 0), (X('krystal'), .2, .35, 1, -.2), (X('kouzlo'), .8, .3, 1, .2)], fade=.4)
make('propadlina', 1.8, [(D + 'propadlina_v3.wav', 0, 1, 1, 0), (X('tezky'), .05, .5, .9, 0), (X('kamen'), .35, .45, 1, .25)], fade=.5)
make('ochromeni', 1.6, [(D + 'ochromeni_v2.wav', 0, 1, 1, 0), (X('kov'), .25, .45, .9, -.2), (X('kouzlo'), .55, .35, 1, .2)], fade=.45)
make('valecna_rada', 1.5, [(X('roh'), 0, .7, 1, -.15), (D + 'valecna_rada_v2.wav', .15, 1, 1, .1), (X('drevo'), .55, .5, 1, .2)], fade=.4)
make('kronikar_veku', 1.5, [(D + 'kronikar_veku_v2.wav', 0, 1, 1, 0), (X('list'), .1, .4, 1, -.2), (X('kouzlo'), .5, .3, 1, .2)], fade=.4)
