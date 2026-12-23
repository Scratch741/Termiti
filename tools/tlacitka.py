"""Textury kovaných tlačítek (varianta C, drápy na všech).  python tools/tlacitka.py
Zdroje: design/tlacitka/podklady/btn_kov_cut.png (krea seed 5203), btn_ctverec_cut.png (krea seed 6306)."""
import cv2, numpy as np
from PIL import Image, ImageDraw, ImageFilter
S = 'design/tlacitka/podklady/'; O = 'app/src/main/res/drawable-nodpi/'
def arr(im): return np.asarray(im).astype('f')/255
def img(a): return Image.fromarray((np.clip(a, 0, 1)*255).astype('uint8'), 'RGBA')
def ember(im, mx=72, my=66, ch=8):
    """Hlavní akce: tentýž kámen rozžhavený zevnitř."""
    a = arr(im).copy(); h, w = a.shape[:2]; m = Image.new('L', (w, h))
    ImageDraw.Draw(m).polygon([(mx+ch, my), (w-mx-ch, my), (w-mx, my+ch), (w-mx, h-my-ch), (w-mx-ch, h-my), (mx+ch, h-my), (mx, h-my-ch), (mx, my+ch)], fill=255)
    m = arr(m.filter(ImageFilter.GaussianBlur(h*.025)))[..., None]; lum = a[..., :3].mean(2); base = cv2.GaussianBlur(lum, (0, 0), h*.05)
    crack = np.clip((lum-base)*9, 0, 1); cg = cv2.GaussianBlur(crack, (0, 0), h*.02); y, x = np.mgrid[0:h, 0:w]
    heat = np.exp(-(((x-w/2)/(w*.42))**2+((y-h*.62)/(h*.42))**2))[..., None]; tone = np.clip(.35+lum/np.maximum(base, .02)*.65, .3, 1.6)[..., None]
    fill = (np.array((.13, .025, .02))+heat*np.array((.38, .085, .02)))*tone+crack[..., None]*np.array((.75, .40, .12))+cg[..., None]*np.array((.32, .09, .02))
    a[..., :3] = a[..., :3]*(1-m)+np.clip(fill, 0, 1)*m; return img(a)
def active(im):
    """Zapnutý filtr: žár jen od rámu, střed tmavý kvůli ikoně."""
    b = arr(im).copy(); h, w = b.shape[:2]; y, x = np.mgrid[0:h, 0:w]; d = np.minimum.reduce([x, y, w-1-x, h-1-y]).astype('f')-h*.135
    ins = np.clip(d/(h*.04)+.5, 0, 1)[..., None]; g = np.exp(-np.clip(d, 0, None)/(h*.085)); lum = b[..., :3].mean(2)
    crack = np.clip((lum-cv2.GaussianBlur(lum, (0, 0), h*.05))*8, 0, 1)
    fill = np.stack([.105+.62*g**1.2, .03+.20*g**1.5, .025+.03*g], -1)+crack[..., None]*np.array([.45, .17, .04])*(.3+g[..., None])
    b[..., :3] = b[..., :3]*(1-ins)+np.clip(fill, 0, 1)*ins; b[..., :3] *= 1+(1-ins)*np.array([.75, .42, .15]); return img(b)
def quiet(sq):
    """Textové pole: rovné lišty téhož rámu bez drápů."""
    W = sq.width; a = arr(sq)[int(W*.42):int(W*.58), :, 3].mean(0); e0 = int(np.argmax(a > .5)); t = int(W*.092)+4; k = W-2*e0
    b = sq.crop((int(W*.33), e0, int(W*.67), e0+t)).resize((k, t)); out = sq.crop((int(W*.25),)*2+(int(W*.75),)*2).resize((k, k))
    for r, s in enumerate((1, .86, .72, .86)):
        m = Image.new('L', (k, t)); ImageDraw.Draw(m).polygon([(0, 0), (k, 0), (k-t, t), (t, t)], fill=255)
        c = Image.new('RGBA', (k, k)); c.paste(b, (0, 0), m); c = arr(c.rotate(90*r)).copy(); c[..., :3] *= s; out.alpha_composite(img(c))
    return out
def save(im, n, h): im = im.resize((round(im.width*h/im.height), h), Image.LANCZOS); im.save(O+n+'.webp', quality=92, method=6); print(n, im.size)
kov = Image.open(S+'btn_kov_cut.png').convert('RGBA').crop((57, 37, 1479, 476))
sq = Image.open(S+'btn_ctverec_cut.png').convert('RGBA'); sq = sq.crop(sq.getchannel('A').point(lambda v: 255*(v > 60)).getbbox()); sq = sq.resize((sq.width,)*2)
save(kov, 'btn_kov', 144); save(ember(kov), 'btn_kov_zar', 144); save(sq, 'btn_ctverec', 144); save(active(sq), 'btn_ctverec_zar', 144); save(quiet(sq), 'btn_pole', 128)
def hollow(im, inner):
    """Jen rám: vnitřek průhledný (výplň panelu nebo obrázek karty je pod ním)."""
    a = arr(im).copy(); h, w = a.shape[:2]; y, x = np.mgrid[0:h, 0:w]; d = np.minimum.reduce([x, y, w-1-x, h-1-y]).astype('f')-h*inner
    a[..., 3] *= 1-np.clip(d/(h*.012)+.5, 0, 1); return img(a)
def soft(a, s, ax):
    """Gaussovo rozmazání podél jedné osy (bez cv2)."""
    n = max(1, int(s*3)); k = np.exp(-(np.arange(-n, n+1)/s)**2/2); k /= k.sum()
    return np.apply_along_axis(lambda v: np.convolve(np.pad(v, n, 'edge'), k, 'valid'), ax, a)
def even(im, share, blend, keep=.45):
    """Hrany rámu se ve hře skládají ze zrcadlených dílů (ForgedUi.forgedFrame), takže každý přechod světla v dílu dělá
    na dlouhé hraně pravidelnou vlnu. Hrana proto dostane po celé délce stejný profil a z malby zůstane jen jemná kresba.
    [share] = podíl rohu (stejný jako ve forgedFrame), [blend] = jak velký kus rohu se do profilu prolne."""
    im = im.resize((im.width,)*2); a = arr(im).copy(); s = a.shape[0]; c = round(s*share); n = s-2*c; bl = max(1, int(c*blend))
    for side in range(4):
        q = np.rot90(a, side); e = q[:c, c:s-c].copy(); e[..., :3] *= e[..., 3:]                  # průhlednost předem vynásobená
        lum = soft(soft(e[..., :3].mean(-1), 2, 0), 2, 1); ridge = soft(lum.argmax(0).astype('f'), 3, 0); mid = np.median(ridge)
        sh = np.clip(ridge-mid, -c*.08, c*.08); rows = np.arange(c)                              # hřeben světla do roviny
        e = np.stack([np.stack([np.interp(rows+sh[x], rows, e[:, x, k]) for k in range(4)], -1) for x in range(n)], 1)
        prof = e.mean(1, keepdims=True); L = e[..., :3].mean(-1); base = soft(L, n*.035, 1)
        d = np.clip((L-base)/(prof[..., :3].mean(-1)+.04), -.6, .6); d -= d.mean(0, keepdims=True)
        out = np.repeat(prof, n, 1); out[..., :3] *= 1+keep*d[..., None]
        q[:c, c:s-c, 3] = out[..., 3]; q[:c, c:s-c, :3] = out[..., :3]/np.maximum(out[..., 3:], .02)
        flat = prof[:, 0].copy(); flat[:, :3] /= np.maximum(flat[:, 3:], .02)
        for i in range(bl):
            k = 1-(i+.5)/bl; k = k*k*(3-2*k)
            for x in (c-1-i, s-c+i): q[:c, x] = q[:c, x]*(1-k)+flat*k
    return img(a)
save(even(hollow(sq, .135), .27, .05), 'ram_drapy', 256); save(even(hollow(quiet(sq), .105), .2, .4), 'ram_tichy', 160)
# měkká skvrna: obarvená slouží jako stín i jako záře žáru (okraj 32 px = přesah)
m = Image.new('L', (128, 128)); ImageDraw.Draw(m).rounded_rectangle([32, 32, 95, 95], 6, fill=255); m = m.filter(ImageFilter.GaussianBlur(10))
g = Image.new('RGBA', (128, 128), (255, 255, 255, 0)); g.putalpha(m); g.save(O+'btn_svit.webp', lossless=True, exact=True)
# ── Plochy a drobnosti (krea seedy: deska 7102, kroužek 7203, jezdec 7400, pruh 7500) ──
def detail(g, dark, light, tint):
    """Kresba k položení přes libovolnou barvu: tmavá místa = černá, světlá = [tint], síla v průhlednosti (kladné/záporné g)."""
    out = np.zeros(g.shape+(4,), 'f'); out[..., :3] = np.where(g[..., None] > 0, np.array(tint, 'f'), 0)
    out[..., 3] = np.where(g > 0, np.clip(g*light, 0, 1), np.clip(-g*dark, 0, 1)); return img(out)
k = Image.open(S+'deska_kamen_v3.png').convert('L').crop((40, 40, 984, 984)).resize((640, 640), Image.LANCZOS)
g = arr(k); g = g-cv2.GaussianBlur(g, (0, 0), 90); g /= g.std()
t = np.linspace(0, np.pi/2, 128)   # bezešvé opakování: okraj se prolne s protější stranou
for _ in 0, 1: g = np.concatenate([g[:128]*np.sin(t)[:, None]+g[512:]*np.cos(t)[:, None], g[128:512]]).T
im = detail(np.clip(g, -3, 3), .15, .035, (1, .86, .70)); im.save(O+'kov_kamen.webp', quality=90, method=6, exact=True)
p = Image.open(S+'pruh_v1.png').convert('L').crop((40, 66, 1496, 176)).resize((848, 64), Image.LANCZOS)
g = arr(p); g -= np.median(g); im = detail(g, 1.5, 1.25, (1, .95, .84)); im.save(O+'kov_pruh.webp', quality=90, method=6, exact=True)
def lift(im, k): a = arr(im).copy(); a[..., :3] = np.clip(a[..., :3]*k, 0, 1); return img(a)
def cut(n): im = Image.open(S+n).convert('RGBA'); return im.crop(im.getchannel('A').point(lambda v: 255*(v > 60)).getbbox())
r = lift(cut('krouzek_cut.png').resize((768, 768)), 1.25); save(r, 'kov_krouzek', 192)
a = arr(r).copy(); y, x = np.mgrid[0:768, 0:768]; d = np.hypot(x-383.5, y-383.5); claw = arr(r)[..., 3]*0
for cx, cy in ((384, 60), (384, 708), (60, 384), (708, 384)): claw = np.maximum(claw, np.clip((74-np.hypot(x-cx, y-cy))/4, 0, 1))
a[..., 3] *= np.maximum(np.clip((d-258)/5, 0, 1), claw); save(img(a), 'kov_prsten', 192)
save(cut('jezdec_cut.png').resize((640, 640)), 'kov_jezdec', 160)
