"""Zvuky karet archetypů Nekromant a Aury (Kostlivec, Vyvolání nemrtvých, Nemrtvá legie, Kostěný drak, Kniha zaklínadel, Svatyně, Kamenická huť, Věčný plamen, Oltář světla)
ze Stable Audio vrstev (design/zvuky_dalsi/karty_archetypy, varianty v1–v3) + zvuků dopadů fxs_*. Spouštět z kořene repa. Poslechem neověřeno – vybrány varianty v2."""
import wave, numpy as np
D = 'design/zvuky_dalsi/karty_archetypy/'; R = 'app/src/main/res/raw/'; SR = 44100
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
make('kostlivec', 1.0, [(D + 'kostlivec_v2.wav', 0, .9, 1, 0), (X('sek'), .3, .7, 1, .15), (X('kov'), .5, .4, 1, -.1)], fade=.3)
make('vyvolani_nemrtvych', 1.8, [(D + 'vyvolani_nemrtvych_v2.wav', 0, 1, 1, 0), (X('temny'), 0, .45, 1, -.2), (X('kouzlo'), .65, .3, 1, .2)], fade=.45)
make('nemrtva_legie', 2.1, [(D + 'nemrtva_legie_v2.wav', 0, 1, 1, 0), (X('temny'), .05, .4, 1, 0), (X('roh'), .5, .3, .85, .2)], fade=.5)
make('kosteny_drak', 3.0, [(D + 'kosteny_drak_v2.wav', 0, 1, 1, 0), (X('ohen'), 1.2, .4, .9, .2)], fade=.6)
make('kniha_zaklinadel', 1.7, [(D + 'kniha_zaklinadel_v2.wav', 0, 1, 1, 0), (X('list'), .05, .5, 1, -.2), (X('krystal'), .75, .3, 1, .2)], fade=.45)
make('svatyne', 1.7, [(D + 'svatyne_v2.wav', 0, 1, 1, 0), (X('krystal'), .1, .4, 1, -.2), (X('kouzlo'), .6, .3, 1, .2)], fade=.45)
make('kamenicka_hut', 1.5, [(D + 'kamenicka_hut_v2.wav', 0, .8, 1, 0), (X('kamen'), .4, .7, 1, -.15), (X('kamen'), .8, .7, .95, .15)], fade=.4)
make('vecny_plamen', 1.9, [(D + 'vecny_plamen_v2.wav', 0, 1, 1, 0), (X('ohen'), 0, .45, 1, -.2), (X('kouzlo'), .5, .3, 1, .2)], fade=.5)
make('oltar_svetla', 2.0, [(D + 'oltar_svetla_v2.wav', 0, 1, 1, 0), (X('zare'), 0, .45, 1, -.2), (X('zvon'), .45, .35, 1, .2)], fade=.5)
