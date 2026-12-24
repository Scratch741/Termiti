"""Nové zvuky Sabotáže a Válečné rady ze skutečných nahrávek (knihovny Sonniss / RPG Sound Pack ve složce
Pictures/Generated/zvuky/knihovny). Předchozí Sabotáž byl 1,4 s plochý elektrický bzukot, Válečná rada
přebuzený roh. Spouštět z kořene repa. Vrstvy se nepřebuzují, jen srovnají na špičku."""
import os, sys, wave, numpy as np
L = os.path.expanduser('~/Pictures/Generated/zvuky/knihovny/'); R = 'app/src/main/res/raw/'; SR = 44100
sys.path.insert(0, L + '_postup')
from audio import read_wav

def cut(name, t0, dur, q=1.0, fi=.004, fo=.08):
    a, sr = read_wav((R + name if name.startswith('fxs_') else L + name) + '.wav', t0 + dur * q + .1)
    a = a[int(t0 * sr):int((t0 + dur * q) * sr)]
    x = np.arange(0, len(a) - 1, q * sr / SR)
    a = np.stack([np.interp(x, np.arange(len(a)), a[:, c]) for c in (0, 1)], 1)
    a /= np.abs(a).max(); n = len(a); i, o = min(n, int(fi * SR)), min(n, int(fo * SR))
    a[:i] *= np.linspace(0, 1, i)[:, None]; a[n - o:] *= np.cos(np.linspace(0, np.pi / 2, o))[:, None]
    return a

def make(name, dur, layers, db):
    n = int(dur * SR); b = np.zeros((n, 2))
    for a, t, gain, pan in layers:
        i = int(t * SR); a = a[:n - i] * gain * np.array([np.sqrt(1 - pan), np.sqrt(1 + pan)]); b[i:i + len(a)] += a
    f = int(.2 * SR); b[-f:] *= np.cos(np.linspace(0, np.pi / 2, f))[:, None]
    k = int(.4 * SR); b *= 10 ** (db / 20) / np.sqrt(np.convolve((b ** 2).mean(1), np.ones(k) / k, 'valid').max())
    b = .89 * np.tanh(b / .89)
    with wave.open(R + name + '.wav', 'wb') as o:
        o.setnchannels(2); o.setsampwidth(2); o.setframerate(SR); o.writeframes((b * 32767).astype('<i2').tobytes())
    e = [20 * np.log10(np.sqrt((b[i:i + SR // 10] ** 2).mean()) + 1e-5) for i in range(0, n, SR // 10)]
    print(name, 'špička %.2f' % np.abs(b).max(), ' '.join('%d' % x for x in e))

# praskání energie v dole (0–0,65 s), v 0,65 s výbuch krystalu: rána do kamene, střepy, vzpěra praskne, suť dosype
make('sabotaz', 1.5, [
    (cut('g027', .62, .7, fi=.25, fo=.12), 0, .38, -.1),
    (cut('g041', 0, .6), .65, 1.0, 0), (cut('g058', 0, 1.0, 1.1, fo=.4), .65, .55, .1),
    (cut('g104', 0, .8, fo=.4), .66, .30, .25), (cut('g059', .48, .35), .80, .45, -.3),
    (cut('g042', .1, .7, fo=.3), .95, .4, .2), (cut('g178', 0, .4), 1.2, .3, -.2)], -13.3)
# rozvinutí mapy, tasení dýky, zabodnutí do stolu (0,6 s), přesun dvou figurek
make('valecna_rada', 1.6, [
    (cut('g094', 1.45, .5, fi=.05, fo=.2), 0, .5, -.2), (cut('r346', 0, .35, fo=.15), .28, .28, .2),
    (cut('g216', 0, .5, fo=.25), .60, 1.0, 0), (cut('fxs_drevo', 0, .35), .60, .8, 0),
    (cut('g285', 0, .2), 1.0, .35, -.35), (cut('g285', 0, .2, .85), 1.22, .4, .35)], -13.3)
