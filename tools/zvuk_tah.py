"""Zvuk začátku tahu: jediné tiché cinknutí zvonu (fxs_zvon) s měkkým nástupem a bez ostrých výšek.
Válečný roh se zvonem a září byl moc výrazný (zpětná vazba 24. 12.). Konec tahu hraje běžné kliknutí menu_tap.
Spouštět z kořene repa."""
import numpy as np, soundfile as sf
a, sr = sf.read('app/src/main/res/raw/fxs_zvon.wav', always_2d=True)
a = a[:int(1.1 * sr)]; n = len(a); t = np.arange(n) / sr
S = np.fft.rfft(a, axis=0); f = np.fft.rfftfreq(n, 1 / sr)
a = np.fft.irfft(S / np.sqrt(1 + (f / 2200) ** 4)[:, None], n, axis=0)          # zakulacené výšky
a *= (np.clip(t / .025, 0, 1) * np.exp(-t * 1.6) * np.clip((1.1 - t) / .5, 0, 1))[:, None]
a *= .22 / np.abs(a).max()
sf.write('app/src/main/res/raw/turn_start.wav', a, sr, subtype='PCM_16')
m = a.mean(1); P = np.abs(np.fft.rfft(m)) ** 2
print(f'{n / sr:.2f} s, vrchol {np.abs(a).max():.2f}, rms {np.sqrt((m ** 2).mean()):.3f}, teziste {(P * f).sum() / P.sum():.0f} Hz, nad 300 Hz {P[f > 300].sum() / P.sum():.2f}')
