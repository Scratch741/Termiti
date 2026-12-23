"""Bouře chaosu: hrom ze skutečných nahrávek blesků (Pixabay, design/zvuky/blesky).
boure_chaosu.wav = první rána a dunění pod celou bouří (chrysalyn), fxs_hrom.wav = prásknutí jednoho blesku (dragon-studio),
pouští ho BattleFx.storm u každého z osmi úderů. Náhled s oběma: python tools/zvuk_blesky.py nahled.wav [puvodni.wav]
Spouštět z kořene repa (numpy, soundfile)."""
import sys, numpy as np, soundfile as sf
D = 'design/zvuky/blesky/'; R = 'app/src/main/res/raw/'; SR = 44100
def load(p):
    a, r = sf.read(p, always_2d=True); a = a.T if a.shape[1] == 2 else np.repeat(a.T, 2, 0)
    if r == SR: return a
    n = a.shape[1]; m = round(n * SR / r); F = np.fft.rfft(a); return np.fft.irfft(F[:, :m // 2 + 1], m) * m / n
def eq(a, hp=70, tilt=0.0):
    """Hluboké dunění telefon nepřehraje, jen by ubíralo hlasitost; [tilt] dB přidá praskot nad 1,5 kHz."""
    f = np.fft.rfftfreq(a.shape[1], 1 / SR); h = (1 - np.exp(-(f / hp) ** 2)) * 10 ** (tilt / 20 * f ** 2 / (f ** 2 + 1500 ** 2))
    return np.fft.irfft(np.fft.rfft(a) * h, a.shape[1])
def finish(a, fade, db, win=.4):
    a = a.copy(); f = int(fade * SR); a[:, -f:] *= np.cos(np.linspace(0, np.pi / 2, f)) ** 1.5; a[:, :88] *= np.linspace(0, 1, 88)
    f = np.fft.rfftfreq(a.shape[1], 1 / SR); w = np.fft.irfft(np.fft.rfft(a) * (f / np.hypot(f, 60)) ** 2 * 10 ** (4 / 20 * f ** 2 / (f ** 2 + 1500 ** 2)), a.shape[1])   # ~K-vážení
    k = min(a.shape[1] - 1, int(win * SR)); a *= 10 ** (db / 20) / np.sqrt(np.convolve((w ** 2).sum(0) / 2, np.ones(k) / k, 'valid').max())
    return .89 * np.tanh(a / .89)
def save(p, a): sf.write(p, a.T, SR, subtype='PCM_16')
c = load(D + 'chrysalyn-clean-dramatic-lightning-crash-547378.mp3'); d = load(D + 'dragon-studio-lightning-strike-386161.mp3')
i = int(.05 * SR); storm = finish(eq(c, 70, 5)[:, i:i + int(2.6 * SR)], .9, -11.5); save(R + 'boure_chaosu.wav', storm)
i = int(.108 * SR); hrom = finish(eq(d, 90, 2)[:, i:i + int(.5 * SR)], .32, -11.5, .2); save(R + 'fxs_hrom.wav', hrom)
def nahled(p, hlavni, uder, t0, vol):
    """Jako ve hře: hlavní zvuk na 0,75, údery od 0,55 s po 0,17 s."""
    b = np.zeros((2, int(4 * SR)))
    for a, t, g in [(hlavni, t0, .75)] + [(uder, .55 + q * .17 + .02 * (q % 3), vol[q]) for q in range(8)]:
        j = int(t * SR); b[:, j:j + a.shape[1]] += a[:, :b.shape[1] - j] * g
    print(p, 'spicka %.2f' % np.abs(b).max()); save(p, np.clip(b, -1, 1))
for n, a in (('boure', storm), ('hrom', hrom)): print(n, '%.2f s' % (a.shape[1] / SR), 'spicka %.2f' % np.abs(a).max(), 'nejhlasitejsi 5 ms v %.3f s' % (np.argmax(np.convolve((a ** 2).sum(0), np.ones(220), 'valid')) / SR), 'nastup %.3f s' % (np.argmax(np.abs(a).max(0) > .25) / SR))
if len(sys.argv) > 1: nahled(sys.argv[1], storm, hrom, .55 - .05, [.45, .5, .4, .5, .45, .55, .45, .7])
if len(sys.argv) > 2: nahled(sys.argv[2], load(sys.argv[3]), load(R + 'fxs_blesk.wav'), .55 - .19, [.75] * 8)
