"""Převede WAV v res/raw na OGG Vorbis (stejný název, kvalita ~q8) a zkontroluje délku, nástup a hlasitost.
Spustit po každém nástroji na zvuky, který uložil WAV (dva soubory stejného jména = chyba sestavení).
  python tools/wav_ogg.py [--zkouska]      originály zůstávají v historii gitu"""
import sys, os, glob
import numpy as np, soundfile as sf
from concurrent.futures import ProcessPoolExecutor
def nastup(m, r):   # první místo nad 5 % špičky, ms
    a = np.abs(m); return 1000 * int(np.argmax(a > a.max() * .05)) / r
def jeden(f):
    x, r = sf.read(f, always_2d=True, dtype='float32'); c = f[:-4] + '.ogg'; t = c + '.tmp'
    with sf.SoundFile(t, 'w', r, x.shape[1], format='OGG', subtype='VORBIS', compression_level=.2) as o:
        for i in range(0, len(x), 4096): o.write(x[i:i + 4096])   # po blocích: velký zápis Vorbisu v libsndfile padá
    y, r2 = sf.read(t, always_2d=True, dtype='float32'); a, b = x.mean(1), y.mean(1); n = min(len(a), len(b))
    rms = lambda v: 20 * np.log10(np.sqrt((v ** 2).mean()) + 1e-9)
    v = (os.path.basename(f), os.path.getsize(f), os.path.getsize(t), 1000 * (len(b) - len(a)) / r, nastup(b, r) - nastup(a, r), rms(b) - rms(a), rms(b[:n] - a[:n]) - rms(a), r == r2 and x.shape[1] == y.shape[1])
    if '--zkouska' in sys.argv: os.remove(t)
    else: os.replace(t, c); os.remove(f)
    return v
if __name__ == '__main__':
    F = sorted(glob.glob('app/src/main/res/raw/*.wav'))
    with ProcessPoolExecutor(4) as ex: V = list(ex.map(jeden, F, chunksize=8))
    print(len(V), f'{sum(v[1] for v in V)/1e6:.1f} MB -> {sum(v[2] for v in V)/1e6:.1f} MB; formát sedí', all(v[7] for v in V))
    for k, jm in ((3, 'délka ms'), (4, 'nástup ms'), (5, 'hlasitost dB')): print(jm, 'nejhorší', [(v[0], round(float(v[k]), 2)) for v in sorted(V, key=lambda v: -abs(v[k]))[:4]])
    print('zkreslení dB (míň = líp)', [(v[0], round(float(v[6]), 1)) for v in sorted(V, key=lambda v: -v[6])[:6]])
