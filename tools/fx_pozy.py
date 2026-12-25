"""Postavy v pár čistých pózách pro efekty karet (assets/fx/<jméno>/NN.webp + frames.txt, čte FxFrames v BattleFx.kt).

Každá póza vznikla úpravou jednoho obrázku přes comfy_edit (zadání tools/art_batches/fx_pozy.json) a výřezem přes
comfy_remove_bg (~/Pictures/Generated/fx/cut_*.png). Mezisnímky nejsou: mezi pózami se ve hře rychle prolne a tělo dopruží.
Spouštět z kořene repa: python tools/fx_pozy.py [jméno…]
"""
import os, sys
import cv2
import numpy as np
from PIL import Image
G = os.path.expanduser('~/Pictures/Generated/fx/'); OUT = 'app/src/main/assets/fx/'; RES = 'app/src/main/res/drawable-nodpi/'

def vzdal(im, bg): return ((bg - im) / bg).max(2)

def nacti(jm, puv, bile=False):
    """Výřez bez světlého lemu. [bile] = postava má vlastní bílé plochy (vous, tabard), ty se nesmí proděravět."""
    im = np.asarray(Image.open(G + jm + '.png').convert('RGBA')).astype(np.float32).copy(); a = im[..., 3]
    src = np.asarray(Image.open(G + puv + '.png').convert('RGB')).astype(np.float32); bg = np.median(np.concatenate([src[:12].reshape(-1, 3), src[:, :12].reshape(-1, 3)]), 0)
    d = vzdal(src, bg); sat = src.max(2) - src.min(2); barva = np.clip((d - .05) * 2.6, 0, 1) * 255
    kraj = cv2.dilate((a < 90).astype(np.uint8), np.ones((11, 11), np.uint8)) > 0                      # jen pruh u obrysu
    if bile == "vlasy": pass                                                                              # bílé vlasy na světlém pozadí: jen výřez
    elif bile: a = np.where(kraj & (sat < 14), np.minimum(a, np.maximum(barva, np.clip((np.abs(src - bg).max(2) - 8) * 12, 0, 255))), a)
    else: a = np.where(kraj, np.minimum(a, barva), a)
    n, lab, st, _ = cv2.connectedComponentsWithStats((np.abs(src - bg).max(2) < 9).astype(np.uint8))      # uzavřené díry (mezi pažemi)
    velke = np.isin(lab, [i for i in range(1, n) if st[i, 4] > 500]).astype(np.uint8)
    a = np.where(cv2.dilate(velke, np.ones((5, 5), np.uint8)) > 0, np.minimum(a, barva), a)
    modra = (src[..., 2] - src[..., 0] > 14) & (src[..., 2] > 150)                                        # duchovní oheň: poloprůhledná záře
    if modra.sum() > 3000: a = np.where(modra & (cv2.GaussianBlur(modra.astype(np.float32), (0, 0), 6) > .15), np.clip((d - .03) * 1.5, 0, 1) * 255, a)
    q = np.maximum(a / 255, .06)[..., None]; im[..., :3] = np.where(a[..., None] > 250, src, np.clip((src - bg * (1 - q)) / q, 0, 255)); im[..., 3] = a
    return im

def kotva(im, pas=.03, do=None):
    """Střed spodku postavy (nohy / cíp roucha); [do] = hledat jen vlevo od tohoto x (zbraň na zemi se nepočítá)."""
    ys, xs = np.where(im[:, :do, 3] > 128); y1 = np.percentile(ys, 99.95); m = ys > y1 - im.shape[0] * pas
    return (xs[m].min() + xs[m].max()) / 2, y1

# jméno: [(výřez, původní obrázek, měřítko, posun x v bodech plátna)], cílová výška první pózy, bílé plochy
S = dict(
    sinister=([('cut_sinister0', 'fx_sinister_g0_v1', 1, 0), ('cut_sinister1', 'fx_sinister_p1_v1', 1.2, 0), ('cut_sinister2', 'fx_sinister_p2_v1', 1, 0)], 660, False),
    lich=([('cut_lichr0', 'fx_lich_r0', 1, 0), ('cut_lichr1', 'fx_lich_r1', 1, 0), ('cut_lichr2', 'fx_lich_r2_v1', 1, 0)], 660, True),   # r0, r1 = zrcadlené g0_v1, p1_v1: hledí doprava
    kolos=([('cut_kolos0', 'fx_kolos_g0', 1, 0), ('cut_kolos1', 'fx_kolos_p1_v1', 1, 0)], 520, False),
    archmag=([('cut_archmag0', 'fx_archmag_g0_v1', 1, 0), ('cut_archmag1', 'fx_archmag_p1_v1', .93, 0)], 640, "vlasy"),
    knez=([('cut_knez0', 'fx_knez_g0_v1', 1, 0), ('cut_knez1', 'fx_knez_p1_v1', 1, 0), ('cut_knez2', 'fx_knez_p2_v2', 1, 0)], 620, True),
    ogr=([('cut_ogrn0', 'fx_ogr_n0_v3', 1, 0), ('cut_ogrn1', 'fx_ogr_m1_v3', 1, 0), ('cut_ogrn2', 'fx_ogr_u2_v2', 1, 0, 780)], 690, False),   # palice za hlavou → vpředu → na zemi, úchop vždy za konec
    berserk=([('cut_berserk0', 'fx_berserk_g0_v1', 1, 0), ('cut_berserk1', 'fx_berserk_p1_v2', 1, -126)], 600, False),
    sekyrnik=([('cut_sekyrnik0', 'fx_sekyrnik_g0_v1', 1, 80), ('cut_sekyrnik1', 'fx_sekyrnik_p1_v2', 1, 0)], 600, False),
    najezd=([('cut_najezd0', 'fx_najezd_g0_v2', 1, 0), ('cut_najezd1', 'fx_najezd_p1_v1', 1, 195)], 520, False),
)
# výřez, výsledný fx_*.webp, šířka, původní obrázek
PREDMETY = [('cut_strep', 'strep', 110, 'fx_strep_g0'), ('cut_idol', 'idol', 330, 'fx_idol_g0'), ('cut_trun', 'trun', 220, 'fx_trun_g0'), ('cut_mozek', 'mozek', 420, 'fx_mozek_g0'),
            ('cut_bomba', 'bomba', 260, 'fx_bomba_g0'), ('cut_dyka', 'dyka', 460, 'fx_dyka_g0_v1'), ('cut_sud', 'sud', 220, 'fx_sud_g0'), ('cut_kovadlina', 'kovadlina', 420, 'fx_kovadlina_g0_v2'), ('cut_kladivko', 'kladivko', 320, 'fx_kladivko_g0_v1'), ('cut_havran0', 'havran1', 260, 'fx_havran_g0'), ('cut_havran1', 'havran2', 230, 'fx_havran_p1_v1')]

# svítivé textury na černém: zdroj, výsledný fx_*.webp, výřez (zlomky x0 y0 x1 y1), šířka
SVITIVE = [('fx_prsten_g0', 'prsten', (0, 0, 1, 1), 512), ('fx_rozeta_g0', 'rozeta', (.18, .18, .82, .82), 420),
           ('fx_runy_p1', 'runa1', (.57, .11, .83, .45), 96), ('fx_runy_g0', 'runa2', (.57, .11, .83, .45), 96), ('fx_runy_p1', 'runa3', (.57, .50, .83, .87), 96)]

def svit(zdroj, vystup, vyrez, w):
    im = Image.open(G + zdroj + '.png').convert('RGB'); W, H = im.size; im = im.crop((int(vyrez[0] * W), int(vyrez[1] * H), int(vyrez[2] * W), int(vyrez[3] * H))); im = im.resize((w, round(im.height * w / im.width)), Image.LANCZOS)
    a = np.asarray(im).astype(np.float32); m = np.clip(a.max(2) * 1.15 - 10, 0, 255); rgb = np.clip(a * 255 / np.maximum(a.max(2), 1)[..., None], 0, 255)
    Image.fromarray(np.dstack([rgb, m]).astype('uint8'), 'RGBA').save(RES + f'fx_{vystup}.webp', quality=86, method=6); print(vystup, im.size)

def sada(jm):
    pozy, vyska, bile = S[jm]; d = OUT + jm + '/'; os.makedirs(d, exist_ok=True); rows = []; k0 = None; px = 0
    for f in os.listdir(d): os.remove(d + f)
    for i, (f, puv, m, dx, *do) in enumerate(pozy):
        im = nacti(f, puv, bile); ax, ay = kotva(im, do=do[0] if do else None); ys, xs = np.where(im[..., 3] > 24)
        if k0 is None: k0 = vyska / (ys.max() - ys.min())
        k = k0 * m; x0, x1, y0, y1 = xs.min(), xs.max() + 1, ys.min(), ys.max() + 1; w, h = round((x1 - x0) * k), round((y1 - y0) * k)
        p = im[y0:y1, x0:x1]; a = p[..., 3:] / 255; p = np.dstack([p[..., :3] * a, p[..., 3]])                       # zmenšení s předem násobenou průhledností
        q = np.dstack([np.asarray(Image.fromarray(p[..., c]).resize((w, h), Image.LANCZOS)) for c in range(4)]); a = np.clip(q[..., 3:], 0, 255)
        o = np.dstack([np.clip(q[..., :3] * 255 / np.maximum(a, 1), 0, 255), a]).astype('uint8'); Image.fromarray(o, 'RGBA').save(d + f'{i:02d}.webp', quality=86, method=6)
        rows.append(f'{(x0 - ax) * k + 500 + dx:.0f} {(y0 - ay) * k + 900:.0f} {w} {h}'); px += w * h
    open(d + 'frames.txt', 'w').write('\n'.join(['500 900 ' + str(len(rows))] + rows) + '\n')
    print(jm, rows, f'{px * 4 / 1e6:.1f} MB v paměti')

def predmet(jm, vystup, w, puv):
    """Samostatný předmět: výřez → drawable-nodpi/fx_<vystup>.webp o šířce w."""
    im = Image.fromarray(nacti(jm, puv).astype('uint8'), 'RGBA'); im = im.crop(im.getchannel('A').point(lambda v: 255 if v > 24 else 0).getbbox()); im = im.resize((w, round(im.height * w / im.width)), Image.LANCZOS)
    im.save(RES + f'fx_{vystup}.webp', quality=86, method=6); print(vystup, im.size)

if __name__ == '__main__':
    for n in [a for a in sys.argv[1:] if a in S] or (S if len(sys.argv) == 1 else []): sada(n)
    if 'predmety' in sys.argv or len(sys.argv) == 1:
        for a in PREDMETY: predmet(*a)
    if 'svitive' in sys.argv or len(sys.argv) == 1:
        for a in SVITIVE: svit(*a)
