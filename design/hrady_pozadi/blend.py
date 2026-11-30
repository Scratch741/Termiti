import sys, os
import numpy as np
from PIL import Image, ImageFilter, ImageDraw, ImageFont
os.chdir('C:/Users/Scratch/AndroidStudioProjects/Termiti')
S = 'C:/Users/Scratch/AppData/Local/Temp/claude/ea80e39437178693/7e8d2c2c-c21f-4d7d-bd9a-3bfb49449285/scratchpad/'
W, H = 2340, 1080
GY = 737
ND = 'app/src/main/res/drawable-nodpi/'


def load_bg(p):
    im = Image.open(p).convert('RGB'); s = max(W / im.width, H / im.height)
    im = im.resize((round(im.width * s), round(im.height * s)), Image.LANCZOS)
    x = (im.width - W) // 2; y = (im.height - H) // 2
    return im.crop((x, y, x + W, y + H))


def sprite(name, h, flip):
    im = Image.open(ND + name + '_dmg0.webp').convert('RGBA'); im = im.crop(im.getbbox())
    im = im.resize((round(im.width * h / im.height), h), Image.LANCZOS)
    return im.transpose(Image.FLIP_LEFT_RIGHT) if flip else im


def blur(a, r):
    return np.array(Image.fromarray(np.clip(a, 0, 255).astype('uint8')).filter(ImageFilter.GaussianBlur(r))).astype(float)


def noise(n, sc, seed):
    r = np.random.default_rng(seed); k = max(2, n // sc)
    return np.interp(np.arange(n), np.linspace(0, n, k), r.random(k))


def place(bg, im, cx, base, mode, seed, light=0):
    a = np.array(bg).astype(float); s = np.array(im).astype(float); h, w = s.shape[:2]
    x0 = int(cx - w / 2); y0 = int(base - h); rgb = s[..., :3]; al = s[..., 3] / 255
    if mode == 0:     # jak je to teď: měkká elipsa a nálepka
        yy, xx = np.mgrid[0:H, 0:W]; e = np.clip(1 - np.hypot((xx - cx) / (w * .75), (yy - base) / (w * .1)), 0, 1) * .7
        a *= (1 - e[..., None])
        reg = a[y0:y0 + h, x0:x0 + w]; reg[:] = reg * (1 - al[..., None]) + rgb * al[..., None]
        return Image.fromarray(a.astype('uint8'))
    sink = int(h * .045); base += sink; y0 += sink
    X0, X1 = max(0, x0), min(W, x0 + w); sx0, sx1 = X0 - x0, X0 - x0 + (X1 - X0)
    around = a[max(0, y0):min(H, y0 + h + 60), max(0, x0 - 120):min(W, x0 + w + 120)]
    amb = np.median(around.reshape(-1, 3), 0); ground = np.median(a[base - 10:base + 70, max(0, x0 - 60):min(W, x0 + w + 60)].reshape(-1, 3), 0)
    lum = amb.mean() + 1e-6; tint = amb / lum
    # 1) barva a kontrast prostředí (okna a ohně zůstanou teplé)
    g = rgb.mean(2, keepdims=True); warm = np.clip((rgb[..., :1] - rgb[..., 2:3] - 75) / 60, 0, 1) * np.clip((rgb[..., :1] - 120) / 60, 0, 1)
    t = rgb * (.62 + .38 * tint) ; t = t * .84 + (g * tint) * .16
    target = np.clip(lum * .9 + 22, 50, 130); cur = (g[..., 0] * al).sum() / (al.sum() + 1); t = (t - cur) * .94 + cur * np.clip(.7 + .3 * target / cur, .78, 1.12)
    out = t * (1 - warm) + rgb * warm
    yy = np.linspace(0, 1, h)[:, None, None]
    # 2) zastínění paty a barva země odražená zespodu
    ao = np.clip((yy - .62) / .38, 0, 1) ** 1.6
    out = out * (1 - .42 * ao) + ground * .20 * ao
    # 3) opar: spodek se ztrácí do země a vzduchu, nahoře čistá kresba
    haze = np.clip((yy - .45) / .55, 0, 1) ** 2 * .10 + .03
    far = np.percentile(around.reshape(-1, 3), 75, 0)
    out = out * (1 - haze) + far * haze
    # 4) protisvětlo: pozadí se „přelije“ přes hranu obrysu
    ed = np.clip(al - np.array(Image.fromarray((al * 255).astype('uint8')).filter(ImageFilter.GaussianBlur(7))).astype(float) / 255, 0, 1) * 2.2
    up = np.clip(1.2 - np.linspace(0, 1, h) * 1.3, 0, 1)[:, None]
    B = blur(a, 16)[max(0, y0):y0 + h, X0:X1]
    wrap = np.zeros_like(out); wrap[:, sx0:sx1] = B
    k = (ed * up)[..., None]
    out = out + wrap * k * .16
    # 5) pata se rozplyne nerovnou hranou (tráva, sníh, suť)
    nx = noise(w, 26, seed) * .6 + noise(w, 7, seed + 1) * .4
    edge = h * (1 - .02 - .035 * nx)
    ya = np.arange(h)[:, None]; fade = np.clip((edge[None, :] - ya) / (h * .012) + 1, 0, 1)
    al2 = al * fade
    # stíny: kontaktní a dlouhý vržený dopředu
    yy2, xx2 = np.mgrid[0:H, 0:W]
    e1 = np.clip(1 - np.hypot((xx2 - cx) / (w * .60), (yy2 - base + h * .02) / (h * .075)), 0, 1) ** .8 * .62
    sh = np.zeros((H, W)); sil = np.array(Image.fromarray((al * 255).astype('uint8')).resize((int(w * 1.06), int(h * .34))).transpose(Image.FLIP_TOP_BOTTOM)).astype(float) / 255
    sy = base - int(h * .05); sx = int(cx - sil.shape[1] / 2)
    sil *= np.linspace(.6, 0, sil.shape[0])[:, None]
    for r in range(sil.shape[0]):
        yy_ = sy + r
        if 0 <= yy_ < H:
            off = int(light * r); l = max(0, sx + off); rr = min(W, sx + off + sil.shape[1])
            if rr > l: sh[yy_, l:rr] = sil[r, l - sx - off:rr - sx - off]
    sh = np.array(Image.fromarray((sh * 255).astype('uint8')).filter(ImageFilter.GaussianBlur(9))).astype(float) / 255
    m = np.clip(e1 + sh * .75, 0, .8)[..., None]
    a = a * (1 - m) + (ground * .16) * m
    Y0, Y1 = max(0, y0), min(H, y0 + h)
    reg = a[Y0:Y1, X0:X1]; A = al2[Y0 - y0:Y1 - y0, sx0:sx1, None]; reg[:] = reg * (1 - A) + np.clip(out, 0, 255)[Y0 - y0:Y1 - y0, sx0:sx1] * A
    # 6) závoj u země před hradem
    v = np.clip(1 - np.hypot((xx2 - cx) / (w * .85), (yy2 - base) / (h * .13)), 0, 1) ** 1.5 * .10
    a = a * (1 - v[..., None]) + (far * .55 + ground * .45) * v[..., None]
    # 7) porost / suť před patou: kus země z popředí téhož pozadí, horní hrana nerovná
    fw = int(w * 1.25); fx0 = max(0, int(cx - fw / 2)); fx1 = min(W, int(cx + fw / 2)); n = fx1 - fx0
    src = np.array(bg).astype(float); dy = int(h * .10) + 18
    top = base - h * .055 * (.15 + .5 * noise(n, 40, seed + 3) + .35 * noise(n, 5, seed + 4)) * (1 - np.abs(np.linspace(-1, 1, n)) ** 3)
    ys = np.arange(H)[:, None]; m = np.clip((ys - top[None, :]) / 3, 0, 1) * np.clip((base + h * .05 - ys) / (h * .05), 0, 1)
    m *= np.clip((1 - np.abs(np.linspace(-1, 1, n))) * 5, 0, 1)[None, :]
    sh_src = np.roll(src, -dy, 0)[:, fx0:fx1] * .82
    a[:, fx0:fx1] = a[:, fx0:fx1] * (1 - m[..., None] * .9) + sh_src * m[..., None] * .9
    return Image.fromarray(np.clip(a, 0, 255).astype('uint8'))


def scene(bgp, ps, es, mode, gy=GY):
    b = load_bg(bgp)
    for i, (n, h, x, f) in enumerate([(ps[0], 430, 258, False), (ps[1], 140, 556, False), (es[0], 430, W - 258, True), (es[1], 140, W - 556, True)]):
        b = place(b, sprite(n, h, f), x, gy, mode, 11 + i * 7, light=-.25 if x < W / 2 else .25)
    # ztmavení krajů jako ve hře
    a = np.array(b).astype(float); y = np.linspace(0, 1, H)[:, None, None]
    d = np.clip((.24 - y) / .24, 0, 1) * .5 + np.clip((y - .66) / .34, 0, 1) * .55
    return Image.fromarray((a * (1 - d)).astype('uint8'))


def sheet(rows, dest, w=1500):
    f = ImageFont.truetype('C:/Windows/Fonts/segoeuib.ttf', 34); ims = []
    for t, im in rows:
        im = im.crop((0, 170, W, 900)); im = im.resize((w, round(im.height * w / W)), Image.LANCZOS); d = ImageDraw.Draw(im); d.rectangle((0, 0, 30 + 19 * len(t), 52), fill=(0, 0, 0)); d.text((14, 4), t, fill='white', font=f); ims.append(im)
    o = Image.new('RGB', (w, sum(i.height + 6 for i in ims))); y = 0
    for i in ims: o.paste(i, (0, y)); y += i.height + 6
    o.save(dest)


if __name__ == '__main__':
    D = 'app/src/main/res/drawable/'
    a = ('castle_player', 'wall_player5'); b = ('castle_player_14', 'wall_player7'); c = ('castle_player_13', 'wall_player4'); e = ('castle_player_19', 'wall_player12')
    sheet([('1 teď', scene(D + 'castle_background_winter.png', a, b, 0)), ('2 jen kód', scene(D + 'castle_background_winter.png', a, b, 1))], S + 'bl_zima.png')
    sheet([('1 teď', scene(D + 'castle_background_goblin.png', c, e, 0)), ('2 jen kód', scene(D + 'castle_background_goblin.png', c, e, 1))], S + 'bl_sav.png')
