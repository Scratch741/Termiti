"""Krátké zvuky dopadů pro efekty karet (res/raw/fxs_*.wav), z knihovny nahrávek.
Použití: python tools/fx_sounds.py <knihovny>   (složka s g###.wav a _postup/audio.py)
Vrstva: (zdroj, od s, délka s, posun s, zesílení dB, rychlost). Začátek se ořízne na nástup."""
import sys, os, wave
import numpy as np
LIB = sys.argv[1]
sys.path.insert(0, os.path.join(LIB, '_postup'))
from audio import read_wav, resample, loudness_max
SR = 44100
S = {
    'sip':     ([('g216', .61, .26, 0, 0, 1.35), ('g041', 0, .2, 0, -9, 1.2)], -16),
    'ohen':    ([('g289', .55, .7, 0, 0, 1.15), ('g244', 3.6, .8, .02, -2, 1), ('g216', 2.56, .2, 0, -4, 1.1)], -15),
    'vybuch':  ([('g057', .05, 1.1, 0, 0, 1.1)], -13),
    'kamen':   ([('g041', 0, .6, 0, 0, 1), ('g042', 0, .5, .03, -3, 1)], -14),
    'tezky':   ([('g031', 0, .8, 0, 0, 1.15), ('g042', 0, .7, .01, 3, .9)], -13),
    'kov':     ([('g302', .12, .35, 0, 0, 1), ('g117', .08, .4, 0, -2, 1.1), ('g041', 0, .3, 0, -6, 1.1)], -15),
    'krev':    ([('g079', 4.8, .5, 0, 0, 1), ('g298', 0, .3, 0, -8, 1.1)], -16),
    'blesk':   ([('g027', 1.1, .5, 0, 0, 1.1), ('g038', .0, .4, 0, -12, 1.2)], -14),
    'krystal': ([('g254', 1.88, .3, 0, 0, 1.25), ('g041', 0, .25, 0, -6, 1.2)], -15),
    'kouzlo':  ([('g261', .12, 1.5, 0, 0, 1.1)], -17),
    'zisk':    ([('g294', .9, .35, 0, 0, 1.6), ('g302', .12, .2, 0, -14, 1.6)], -22),
    'svist':   ([('g282', 0, .25, 0, 0, 1.4)], -19),
}
for name, (ls, lufs) in S.items():
    out = np.zeros(int(1.6 * SR))
    for sid, t, ln, off, db, rate in ls:
        a, sr = read_wav(os.path.join(LIB, sid + '.wav'), max_seconds=20)
        m = resample(a[int(t * sr):int((t + ln) * sr)], int(sr * rate), SR).mean(1)
        on = np.nonzero(np.abs(m) > np.abs(m).max() * .12)[0][0]
        m = m[max(0, on - int(.004 * SR)):] * 10 ** (db / 20) / (np.sqrt((m ** 2).mean()) + 1e-9)
        n = len(m); f = min(n // 2, int(.12 * SR))
        m[:int(.002 * SR)] *= np.linspace(0, 1, int(.002 * SR)); m[-f:] *= .5 + .5 * np.cos(np.linspace(0, np.pi, f))
        o = int(off * SR); out[o:o + n] += m
    out = out[:np.nonzero(np.abs(out) > 0)[0][-1] + 1]
    g = 10 ** ((lufs - loudness_max(np.stack([out, out], 1), SR)) / 20)
    g = min(g, 10 ** (5 / 20) / np.abs(out).max())     # limiter smí stlačit špičky nejvýš o 6 dB
    x = out * g; c = 10 ** (-1 / 20); k = c * .6; hi = np.abs(x) > k
    x[hi] = np.sign(x[hi]) * (k + (c - k) * np.tanh((np.abs(x[hi]) - k) / (c - k)))
    w = wave.open('app/src/main/res/raw/fxs_%s.wav' % name, 'wb'); w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR)
    w.writeframes((x * 32767).astype('<i2').tobytes()); w.close()
    e = np.abs(x); print(name, round(len(x) / SR, 2), 's, špička', round(float(e.argmax()) / SR, 3), 's, LUFS', round(loudness_max(np.stack([x, x], 1), SR), 1))
