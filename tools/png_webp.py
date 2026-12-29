"""Převede PNG v res/drawable* na WebP (stejný název i rozměr). Obrazy bez průhlednosti v kvalitě 90,
průhledné 95 s přesnou průhledností; malé a tenké prvky (WebP jim bere barvu) a ty, kde je
rozdíl ve viditelné části znát (PSNR pod mezí), bezeztrátově.
  python tools/png_webp.py [--zkouska]      spustit i po nástroji, který uložil PNG; originály zůstávají v historii gitu"""
import sys, os, io, glob
from concurrent.futures import ProcessPoolExecutor
import numpy as np
from PIL import Image
MEZ = 37.0   # dB, jen pro průhledné obrázky (rámy, ikony, hrady)
def psnr(a, b):
    m = 999.
    for bg in (0, 235):
        v = []
        for i in (a, b):
            x = np.asarray(i.convert('RGBA'), np.float32); al = x[..., 3:] / 255; v.append(x[..., :3] * al + bg * (1 - al)); vid = al[..., 0] > .02
        e = ((v[0] - v[1]) ** 2)[vid].mean(); m = min(m, 99. if e < 1e-6 else 10 * np.log10(65025 / e))
    return float(m)
def enc(im, **k):
    b = io.BytesIO(); im.save(b, 'WEBP', method=4, use_sharp_yuv=True, **k); return b.getvalue()
def jeden(f):
    im = Image.open(f); im.load(); pr = im.mode in ('RGBA', 'LA', 'PA') or 'transparency' in im.info
    im = im.convert('RGBA' if pr else 'RGB')
    if pr and im.getextrema()[3][0] == 255: im = im.convert('RGB'); pr = False
    d = enc(im, quality=95 if pr else 90, alpha_quality=100); p = psnr(im, Image.open(io.BytesIO(d))); druh = 'ztr'
    if pr and p < MEZ or os.path.getsize(f) < 60000 or min(im.size) < 200: d, p, druh = enc(im, lossless=True, quality=60), 99., 'bez'
    o = Image.open(io.BytesIO(d)); assert o.size == im.size
    if '--zkouska' not in sys.argv:
        c = f[:-4] + '.webp'   # případný starší WebP nahradí novější PNG
        open(c, 'wb').write(d); os.remove(f)
    return f, os.path.getsize(f) if os.path.exists(f) else 0, len(d), p, druh, pr
if __name__ == '__main__':
    F = sorted(f for f in glob.glob('app/src/main/res/drawable*/*.png') if not f.endswith('.9.png')); pred = sum(map(os.path.getsize, F))
    with ProcessPoolExecutor(3) as ex: R = list(ex.map(jeden, F, chunksize=4))
    print(len(R), f'{pred/1e6:.1f} MB -> {sum(r[2] for r in R)/1e6:.1f} MB; bezeztrátově', sum(r[4] == 'bez' for r in R), f'({sum(r[2] for r in R if r[4]=="bez")/1e6:.1f} MB)')
    for r in sorted((r for r in R if r[4] == 'ztr'), key=lambda r: r[3])[:12]: print(f'{r[3]:.1f} dB', os.path.basename(r[0]), 'průhledný' if r[5] else '')
