"""Kostelní zvon ze dvou nahrávek (jasný: community church clock strikes 7; hluboký: church bell ring downtown).
1) python tools/zvuk_zvon.py uder <jasny.wav> <hluboky.wav>  – vyřízne z nahrávky 2 po sobě jdoucí údery i s oběma dozněními
   (a 1 samotný jasný úder pro animace), odšumí je a zkrátí na 3 s beze změny výšky tónu → design/zvuky/zvon_*.wav   (mp3 se předtím převede na wav)
2) python tools/zvuk_zvon.py  – složí zvuky karet a fxs_zvon. Údery se nelepí, rozestup je z nahrávky."""
import sys, numpy as np
from scipy.io import wavfile
from scipy.ndimage import median_filter, uniform_filter
from scipy.signal import stft, istft, butter, sosfilt
SR = 44100; Z = 'design/zvuky/'; TEMPO = 1.1
def write(p, b): wavfile.write(p, SR, (np.clip(b, -1, 1)*32767).astype('<i2'))
def zkrat(y, delka):
    """Zkrátí jeden úder s dozvukem na [delka] s beze změny výšky (fázový vokodér): prvních 0,12 s beze změny, dozvuk rychleji."""
    n, h = 4096, 512; L = y.shape[1]; N = int(delka*SR); a = int(.12*SR); y = np.pad(y, ((0, 0), (n//2, n*2))); w = np.hanning(n+1)[:n]
    fr = lambda p: np.fft.rfft(y[:, int(p):int(p)+n]*w, axis=1); om = 2*np.pi*h*np.arange(n//2+1)/n
    out = np.zeros((2, N+2*n)); norm = np.zeros(N+2*n); ph = None
    for q in range(0, N+n//2, h):
        src = q if q < a else a+(q-a)*(L-a)/(N-a); src = min(src, L+n//2-h); X = fr(src); m = X.sum(0)
        if ph is None or q < a: ph = np.angle(m)                                         # úder: původní fáze, zůstane ostrý
        else:
            d = np.angle(m)-np.angle(fr(max(0, src-h)).sum(0))-om; ph = ph+om+d-2*np.pi*np.round(d/2/np.pi)
        Y = X*np.exp(1j*(ph-np.angle(m)))                                                # stejné otočení obou kanálů drží stereo
        out[:, q:q+n] += np.fft.irfft(Y, n, axis=1)*w; norm[q:q+n] += w*w
    return (out/np.maximum(norm, .1))[:, n//2:n//2+N]
def uder(path, t0, dur, low, out, na=None):
    sr, x = wavfile.read(path); x = x.astype(float)/32768; x = x if x.ndim > 1 else np.stack([x, x], 1)
    i = int(t0*sr); seg = x[max(0, i-int(.12*sr)):i+int(dur*sr)].T
    f, t, P = stft(seg, sr, nperseg=4096, noverlap=3072); A = np.abs(P).mean(0)
    # podlaha šumu = medián přes sousední frekvence na konci dozvuku; tóny zvonu z ní vyčnívají
    floor = median_filter(np.median(A[:, -max(8, A.shape[1]//4):], 1), 61)[:, None]
    gain = np.clip((uniform_filter(A, (1, 3))/(floor*2.2+1e-9))**2-1, 0, None); gain = gain/(1+gain); gain = np.maximum(gain, .04)
    _, y = istft(P*gain, sr, nperseg=4096, noverlap=3072); y = sosfilt(butter(4, low, 'high', fs=sr, output='sos'), y)
    e = np.abs(y).max(0); on = np.argmax(e > .25*e.max()); y = y[:, max(0, on-int(.004*sr)):]                    # těsně před nástup
    s = TEMPO*sr/SR; n = int((y.shape[1]-1)/s); y = np.stack([np.interp(np.arange(n)*s, np.arange(y.shape[1]), c) for c in y])
    if na:   # dva údery: každý zvlášť, spoj těsně před druhým nástupem
        e = np.abs(y).max(0); e = e[:len(e)//100*100].reshape(-1, 100).max(1); a0 = int(1.2*SR/100); i = a0+int(np.argmax(e[a0:]/np.maximum(uniform_filter(e, 40)[a0-40:len(e)-40], 1e-4)*(e[a0:] > .4*e.max())))
        kl = np.median(e[i-120:i-60])                                                 # klid před úderem; zpět až na začátek náběhu
        while e[i-1] > 2.5*kl: i -= 1
        i = i*100-int(.002*SR); x = int(.004*SR); u = na*i/y.shape[1]*1.0; A = zkrat(y[:, :i-int(.05*SR)], u+x/SR); B = zkrat(y[:, i:], na-u); f = np.linspace(0, 1, x)
        m = A.shape[1]-x; y = np.concatenate([A[:, :m], A[:, m:m+x]*(1-f)+B[:, :x]*f, B[:, x:]], 1); print('druhý úder v %.2f s' % (m/SR))
    k = int(.003*SR); y[:, :k] *= np.linspace(0, 1, k); k = int((.45 if na else .7)*SR); y[:, -k:] *= np.cos(np.linspace(0, np.pi/2, k))**2
    write(out, (y*.9/np.abs(y).max()).T); print(out, '%.2f s' % (y.shape[1]/SR))
if sys.argv[1:2] == ['uder']:
    uder(sys.argv[2], 15.78, 2.7, 200, Z+'zvon_jasny.wav')
    uder(sys.argv[2], 13.2, 5.35, 200, Z+'zvon_jasny_2x.wav', 3.0); uder(sys.argv[3], .2, 5.9, 110, Z+'zvon_hluboky_2x.wav', 3.0); sys.exit()
src = open('tools/zvuk_karty_mezery.py', encoding='utf8').read(); exec(src[:src.index("make('stavbyvedouci'")])   # load(), make(), X()
J, J2, H2 = Z+'zvon_jasny.wav', Z+'zvon_jasny_2x.wav', Z+'zvon_hluboky_2x.wav'
def mix(name, dur, layers, fade, lufs=-13):
    """Jako make(), ale bez tanh na každé vrstvě – ten zvonu srovnal náběh a přidal zkreslení. Vrstva: (soubor, čas, síla, strana)."""
    import pyloudnorm as pl
    n = min(int(dur*SR), max(len(load(l[0]))+int(l[1]*SR) for l in layers)); b = np.zeros((n, 2))
    for p, t, g, pan in layers:
        a = load(p); i = int(t*SR); a = a[:n-i]*g/np.abs(a).max(); b[i:i+len(a)] += a[:, None]*np.array([np.sqrt((1-pan)/2), np.sqrt((1+pan)/2)])
    k = int(fade*SR); b[-k:] *= np.cos(np.linspace(0, np.pi/2, k))[:, None]**2
    m = pl.Meter(SR); w = int(.4*SR); loud = lambda z: max(m.integrated_loudness(z[i:i+w+1]) for i in range(0, n-w-1, int(.1*SR)))
    b *= 10**((lufs-loud(b))/20); a = np.abs(b); b = np.where(a > .6, np.sign(b)*(.6+.32*np.tanh((a-.6)/.32)), b)   # jen nejvyšší špičky
    write(R+name+'.wav', b)
mix('fxs_zvon', 1.7, [(J, 0, 1, 0)], .6, -17)
mix('obnova_kralovstvi', 3.0, [(J2, 0, 1, 0)], .3)
mix('chram', 3.0, [(J2, 0, 1, 0)], .3)
mix('renovace', 3.0, [(J2, 0, 1, 0), (X('zednik'), 0, .5, -.15), (X('zednik'), .6, .45, .15)], .3)
mix('kralovska_obnova', 3.0, [(J2, 0, 1, 0), (X('kamen'), 0, .5, -.15), (X('zednik'), .42, .45, .15)], .3)
mix('nahla_smrt', 3.0, [(H2, 0, 1, 0)], .3)
mix('chaos_a_rad', 3.0, [(H2, 0, 1, 0), (X('temny'), 0, .4, -.2)], .3)
mix('chram_chaosu', 3.0, [(H2, 0, 1, 0), (X('ohen'), 0, .4, .2), (X('ohen'), .8, .3, -.2)], .3)
# karty, kde je zvon jen jemná vrstva (recepty z původních skriptů)
D = 'design/zvuky_dalsi/karty_0105/'; make('neprurazna_magie', 1.8, [(D+'neprurazna_magie_v3.wav', 0, 1, 1, 0), (X('kouzlo'), 0, .45, .9, 0), (X('zvon'), .15, .3, 1.2, .2)], fade=.5)
D = 'design/zvuky_dalsi/karty_archetypy/'; make('oltar_svetla', 2.0, [(D+'oltar_svetla_v2.wav', 0, 1, 1, 0), (X('zare'), 0, .45, 1, -.2), (X('zvon'), .45, .35, 1, .2)], fade=.5)
D = 'design/zvuky_dalsi/karty_aury/'; make('ocista', 1.6, [(D+'ocista_v3.wav', 0, 1, 1, 0), (X('krystal'), .05, .4, 1, -.2), (X('zvon'), .25, .3, 1.1, .2)], fade=.45)
