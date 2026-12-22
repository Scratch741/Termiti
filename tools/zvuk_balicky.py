"""Zvuky otevírání balíčků z knihovny nahrávek (Sonniss GDC, RPG Sound Pack) – nahrazuje pack_render.py z knihovny.

Hlasitost se měří až nad 200 Hz: hloubky reproduktor telefonu nezahraje, takže dunivý zvuk by jinak vyšel moc tichý.
Spuštění z kořene repa: python tools/zvuk_balicky.py [složka knihovny]
"""
import os, sys, wave, numpy as np
LIB = sys.argv[1] if len(sys.argv) > 1 else 'C:/Users/Scratch/Pictures/Generated/zvuky/knihovny'
sys.path.insert(0, LIB + '/_postup')
from audio import read_wav, resample, loudness_max
R = 'app/src/main/res/raw/'; SR = 44100

def band(a, lo=0, hi=1e9):
    F = np.fft.rfft(a, axis=0); f = np.fft.rfftfreq(len(a), 1 / SR)
    g = 1 / np.sqrt(1 + (lo / np.maximum(f, 1)) ** 8) / np.sqrt(1 + (f / hi) ** 8)
    return np.fft.irfft(F * g[:, None], len(a), axis=0)
def ld(n, start=0., dur=None, db=0., pitch=1., fin=.002, fout=.08, lo=0, hi=1e9):
    """Výřez nahrávky, srovnaný na stejnou špičku; db = hlasitost vrstvy ve směsi."""
    a, sr = read_wav(f'{LIB}/{n}.wav', max_seconds=40); a = a[int(start * sr):]
    if dur: a = a[:int(dur * pitch * sr) + 1]
    a = resample(a, int(sr * pitch), SR); a = band(a, lo, hi); a = a / np.percentile(np.abs(a), 99.8) * 10 ** (db / 20)
    n1, n2 = int(fin * SR), min(len(a), int(fout * SR)); a[:n1] *= np.linspace(0, 1, n1)[:, None]; a[-n2:] *= np.cos(np.linspace(0, np.pi / 2, n2))[:, None] ** 2
    return a
def make(name, lufs, *layers, fout=.15, dur=None):
    m = np.zeros((max(int(t * SR) + len(a) for t, a in layers), 2))
    for t, a in layers: i = int(t * SR); m[i:i + len(a)] += a
    if dur: m = m[:int(dur * SR)]
    k = min(len(m), int(fout * SR)); m[-k:] *= np.cos(np.linspace(0, np.pi / 2, k))[:, None] ** 2
    m *= 10 ** ((lufs - loudness_max(band(m, 200), SR)) / 20); m = .89 * np.tanh(m / .89)
    w = wave.open(R + name + '.wav', 'wb'); w.setnchannels(2); w.setsampwidth(2); w.setframerate(SR); w.writeframes((m * 32767).astype('<i2').tobytes()); w.close()
    e = 20 * np.log10(np.sqrt(np.add.reduceat(m.mean(1) ** 2, np.arange(0, len(m), SR // 10)) / (SR // 10)) + 1e-6)
    print(name.ljust(20), '%.2f s' % (len(m) / SR), ' '.join('%d' % v for v in e))

# Koupě: hrst mincí
make('pack_buy', -20, (0, ld('r368', hi=8000)), (.12, ld('r367', db=-4, hi=8000)))
# Držení: kov pod tlakem, stoupá až do roztržení (HOLD_TO_OPEN_MS)
make('pack_charge', -19, (0, ld('g118', 1.55, 1.0, fin=.12, fout=.02)), (0, ld('g116', .5, 1.0, db=-15, fin=.6, fout=.02)), fout=.02)
# Tři pukliny, každá větší
make('pack_crack_1', -22, (0, ld('g041', 0, .35, db=-2, pitch=1.15)), (0, ld('g155', 0, .2, db=-14)))
make('pack_crack_2', -20, (0, ld('g254', .5, .45, lo=120)), (0, ld('g155', 1.76, .25, db=-10)))
make('pack_crack_3', -18, (0, ld('g253', .25, .7, lo=100)), (.02, ld('g041', 0, .5, db=-3)), (0, ld('g155', 3.55, .3, db=-8)))
# Výbuch (úvod online zápasu): puklý kov a kámen, tlaková vlna, padající úlomky a uvolněné kouzlo
make('pack_burst', -11.5, (0, ld('g256', .32, 1.7)), (0, ld('g155', 0, .4, db=-5)), (0, ld('g031', 0, 1.6, db=-5, fout=.6)), (.05, ld('g115', db=-3)),
     (.05, ld('g270', .35, 1.2, db=-7)), (.22, ld('g294', .55, 1.7, db=-5, fout=.6)), (.42, ld('g043', db=-9)), (.6, ld('g041', db=-13)), fout=.5)
# Otevření balíčku: puknutí, uvolněné kouzlo a kusy dopadající na oltář (bez tlakové vlny)
make('pack_open', -17.5, (0, ld('g256', .32, .9, db=-2, fout=.4)), (0, ld('g155', 0, .3, db=-9)), (.08, ld('g294', .55, 1.7, db=-3, fin=.08, fout=.6)),
     (.75, ld('g043', db=-13)), (.95, ld('g041', db=-15)), fout=.5)
# Otočení: tlustá karta
for i, p in enumerate((.72, .8, .66), 1): make(f'pack_flip_{i}', -20, (0, ld('g286', pitch=p, hi=7000)), (.02, ld('g275', 0, .3, db=-12, lo=150, hi=6000)), fout=.05)
# Napětí končí přesně s odhalením: epická 0,78 s, legendární 1,07 s
make('pack_tension_short', -20, (0, ld('g118', 1.79, .78, fin=.15, fout=.02)), fout=.02)
make('pack_tension_long', -18, (0, ld('g118', 1.5, 1.07, fin=.2, fout=.02)), (.2, ld('g067', 5.2, .87, db=-7, fin=.3, fout=.02)), fout=.02)
# Odhalení podle vzácnosti
make('pack_reveal_rare', -18, (0, ld('g261', .6, 1.5, fout=.5)), (0, ld('r341', db=-9)), fout=.4)
make('pack_reveal_epic', -14.5, (0, ld('g277', .8, 1.7, fout=.6)), (0, ld('g294', .55, 1.7, db=-4, fout=.6)), (0, ld('g281', .25, 1.6, db=-7, fout=.6)), (0, ld('g041', db=-9)), fout=.6)
make('pack_reveal_legend', -11.5, (0, ld('g125', 0, 3.4, db=-2, fout=1.2)), (0, ld('g311', .35, 3.0, db=-1, fin=.05, fout=1.4)), (0, ld('g031', 0, 2, db=-5, fout=.8)),
     (.08, ld('g294', .55, 1.8, db=-6, fout=.7)), (.12, ld('g306', 1.5, 2.6, db=-6, fout=1.0)), fout=1.0)
# Duplikát se sype na prach
make('pack_dust', -22, (0, ld('g290', 1.05, 1.2, hi=8000, fin=.05, fout=.5)), fout=.4)
