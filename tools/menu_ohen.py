"""Pochodně v menu (TorchFlame.kt): louč v kovaném držáku a simulovaný oheň. Spouštět z kořene repa; volitelně cesta náhledu.

Oheň počítá tools/avatar_ohen.py (stoupající horký plyn, smyčka 64 snímků). Výstup: menu_ohen.webp = mřížka 8×8 snímků 168×224,
menu_louc.webp = držák (obrázek z ComfyUI, Pictures/Generated/fx/menu_drzak_v6.png, krea, seed 915).
"""
import os, sys, runpy
sys.argv, arg = [sys.argv[0], '', 'poly'], sys.argv[1:]      # z avatar_ohen jen funkce, nic nepřegenerovat
A = None
src_ = open('tools/avatar_ohen.py', encoding='utf-8').read().split("\nco = sys.argv")[0]
exec(src_)
W, H = 168, 224
z = poly([(30, 214), (52, 200), (84, 196), (116, 200), (138, 214), (120, 226), (48, 226)], 5, W, H + 20)[:H]
T = ohen(W, H, z, 1.12, .80, 21)
o = np.zeros((H * 8, W * 8, 4), 'float32'); m = okraj(W, H) * (1 - r_(np.arange(H)[:, None] + 0., H - 14, H))
for i, t in enumerate(T):
    y, x = i // 8 * H, i % 8 * W; o[y:y + H, x:x + W, :3] = barva(t * 1.04); o[y:y + H, x:x + W, 3] = hladce(t, .09, .23) * m
uloz(o[..., :3], o[..., 3], 'menu_ohen.webp')
im = Image.open(os.path.expanduser('~/Pictures/Generated/fx/menu_drzak_v6.png')).convert('RGBA')
im = im.crop(im.getchannel('A').point(lambda v: 255 if v > 40 else 0).getbbox()); im = im.resize((260, round(260 * im.height / im.width)), Image.LANCZOS)
p = np.array(im).astype('float32'); g = p[..., :3].mean(2, keepdims=True); p[..., :3] = (g + (p[..., :3] - g) * .45) * np.array([1.12, 1.0, .90]); Image.fromarray(p.clip(0, 255).astype('uint8')).save(D + 'menu_louc.webp', quality=92, exact=True); print(im.size)
if arg:
    bg = Image.open('app/src/main/res/drawable/menu_bg_mage_clean.jpg').convert('RGB'); k = 2400 / bg.width; bg = bg.resize((2400, round(bg.height * k)), Image.LANCZOS)
    cx = round(2400 * .1125); V = []
    for i in (0, 6, 12, 18, 26, 34, 42, 50, 58):
        c = bg.copy(); mm = im.resize((150, round(150 * im.height / im.width)), Image.LANCZOS); yb = round(bg.height * .2255) + 6
        f = Image.fromarray(o[i // 8 * H:][:H, i % 8 * W:][:, :W].astype('float32').clip(0, 1e9).astype('uint8')) if False else Image.fromarray(np.dstack([o[i // 8 * H:][:H, i % 8 * W:][:, :W, :3], o[i // 8 * H:][:H, i % 8 * W:][:, :W, 3] * 255]).clip(0, 255).astype('uint8'), 'RGBA')
        c.paste(mm, (cx - 75, yb - mm.height), mm); fy = yb - mm.height + 34; c.paste(f, (cx - W // 2, fy - H), f)
        V.append(np.array(c.crop((cx - 170, 113, cx + 170, 420))))
    Image.fromarray(np.vstack([np.hstack(V[:5]), np.hstack(V[4:9])])).save(arg[0], quality=90)
