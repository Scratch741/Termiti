"""Strategická výstavba: pokládání kvádrů a trámů (bez melodie) z fxs_*. Údery paličky pouští efekt sám."""
import wave, numpy as np
R = 'app/src/main/res/raw/'; SR = 44100; n = int(1.5 * SR); b = np.zeros((2, n))
def put(name, t, g, pan=0.0, q=1.0):
    w = wave.open(R + f'fxs_{name}.wav'); a = np.frombuffer(w.readframes(w.getnframes()), '<i2').reshape(-1, w.getnchannels()).mean(1) / 32768
    assert w.getframerate() == SR; a = np.interp(np.arange(0, len(a) - 1, q), np.arange(len(a)), a); i = int(t * SR); a = a[:n - i] * g
    b[0, i:i + len(a)] += a * np.sqrt((1 - pan) / 2); b[1, i:i + len(a)] += a * np.sqrt((1 + pan) / 2)
put('drevo', 0, .8, -.3, .85); put('kamen', .08, .7, .2, .9); put('drevo', .36, .7, .35, .95); put('kamen', .40, .6, -.25, 1.05)
put('kamen', .64, .7, .1, .85); put('drevo', .68, .5, -.1, .75)
put('tezky', .95, .9, 0, .9); put('kamen', .95, .9, 0, .75)          # poslední kvádr dosedne
f = int(.15 * SR); b[:, -f:] *= np.cos(np.linspace(0, np.pi / 2, f))
k = int(.4 * SR); b *= 10 ** (-14 / 20) / np.sqrt(np.convolve((b ** 2).mean(0), np.ones(k) / k, 'valid').max()); b = .89 * np.tanh(b / .89)
o = wave.open(R + 'strategicka_vystavba.wav', 'wb'); o.setnchannels(2); o.setsampwidth(2); o.setframerate(SR); o.writeframes((b.T * 32767).astype('<i2').tobytes()); o.close()
