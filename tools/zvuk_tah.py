"""Zvuk začátku tahu – ve hře zatím není (odloženo 25. 12. 2026), tohle připravuje kandidáty. A: měkké drnknutí harfy (tools/zvuky_batches/tah2.json přes tools/sa3_gen.py), o 1,9× výš, aby ho
přehrál reproduktor telefonu. B bubínek, C karty; ukládají se do design/zvuky_dalsi/tah/vyber.
Zamítnuté: válečný roh se zvonem (moc výrazný), samotný zvon. Konec tahu hraje běžné kliknutí menu_tap.
Spouštět z kořene repa."""
import os
import numpy as np, soundfile as sf
D = 'design/zvuky_dalsi/tah/'; V = D + 'vyber/'; os.makedirs(V, exist_ok=True)
def uprav(vstup, vystup, rych, delka, rms):
    a, sr = sf.read(D + vstup, always_2d=True)
    p = np.arange(0, len(a) - 1, rych); a = np.stack([np.interp(p, np.arange(len(a)), a[:, c]) for c in range(a.shape[1])], 1)
    e = np.abs(a).max(1); a = a[max(0, int(np.argmax(e > .06 * e.max())) - int(.004 * sr)):][:int(delka * sr)]      # bez ticha na začátku
    t = np.arange(len(a)) / sr; a *= (np.clip(t / .004, 0, 1) * np.clip((t[-1] - t) / .15, 0, 1))[:, None]
    m = a.mean(1); n = int(.15 * sr); hl = max(np.sqrt((m[i:i + n] ** 2).mean()) for i in range(0, max(1, len(m) - n), n // 3))
    a *= min(rms / hl, .5 / np.abs(a).max()); sf.write(vystup, a, sr, subtype='PCM_16')
    P = np.abs(np.fft.rfft(a.mean(1))) ** 2; f = np.fft.rfftfreq(len(a), 1 / sr)
    print(f'{vystup[-32:]} {len(a) / sr:.2f} s, vrchol {np.abs(a).max():.2f}, teziste {(P * f).sum() / P.sum():.0f} Hz, nad 300 Hz {P[f > 300].sum() / P.sum():.2f}')
uprav('harfa_v1.wav', V + 'A_harfa.wav', 1.9, .8, .075)
uprav('buben_v2.wav', V + 'B_bubinek.wav', 2.2, .4, .09)
uprav('karty_v1.wav', V + 'C_karty.wav', 1.0, .6, .05)
