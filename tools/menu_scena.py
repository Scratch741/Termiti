"""Vrstvy pozadí menu (MenuBackground.kt). Spouštět z kořene repa: python tools/menu_scena.py [náhled.jpg]

Zdroje z ComfyUI (Pictures/Generated): menu_novy_edit.png (scéna bez košů, 2048×928), menu_novy_mag2.png (vyříznutý mág s trůnem),
menu_novy_kos.png (koš, 3× zvětšený), menu_kolo_v2.png (runové kolo na černé). Oheň počítá tools/avatar_ohen.py (smyčka 64 snímků).
"""
import os, sys
sys.argv, arg = [sys.argv[0], '', 'poly'], sys.argv[1:]
exec(open('tools/avatar_ohen.py', encoding='utf-8').read().split("\nco = sys.argv")[0])
G = os.path.expanduser('~/Pictures/Generated/'); ot = lambda n, m: Image.open(G + n).convert(m)
bg = ot('menu_novy_edit.png', 'RGB'); print(bg.size); bg = bg.resize((2048, 928), Image.LANCZOS); bg.save(D + 'menu_scena.webp', quality=92)
mag = ot('menu_novy_mag2.png', 'RGBA').resize((2048, 928), Image.LANCZOS).crop((460, 190, 1600, 928)); mag.save(D + 'menu_mag.webp', quality=93)
# koš: zpátky na měřítko scény, bez zbytků pozadí nad mísou
kos = np.array(ot('menu_novy_kos.png', 'RGBA').resize((300, 428), Image.LANCZOS)); kos[:54, :, 3] = 0
kos = Image.fromarray(kos); kos.save(D + 'menu_kos.webp', quality=95)
# runové kolo: přičítá se ke scéně, proto bez průhlednosti a s opravdu černým pozadím
k = np.array(ot('menu_kolo_v2.png', 'RGB')).astype('float32'); Y, X = np.mgrid[0:1024, 0:1024]; o = np.clip(k[..., 0] - k[..., 2] - 40, 0, None)
ys, xs = np.where(k.max(2) > 120); cx, cy = (np.percentile(xs, .5) + np.percentile(xs, 99.5)) / 2, (np.percentile(ys, .5) + np.percentile(ys, 99.5)) / 2; print('stred kola', cx, cy)
r = np.hypot(X - cx, Y - cy); k = np.clip((k - 22) * 255 / 233, 0, 255) * np.array([1., .70, .36]) * (r_(r, 270, 300) * r_(506 - r, 0, 40))[..., None]
kolo = np.zeros((1024, 1024, 3), 'float32'); M = np.float32([[1, 0, 511.5 - cx], [0, 1, 511.5 - cy]]); kolo = cv2.warpAffine(k, M, (1024, 1024))
kolo = Image.fromarray(kolo.astype('uint8')).resize((768, 768), Image.LANCZOS); kolo.save(D + 'menu_kolo.webp', quality=92)
# oheň z mísy koše
W, H = 200, 248
z = poly([(26, 236), (52, 222), (100, 217), (148, 222), (174, 236), (150, 250), (50, 250)], 6, W, H + 20)[:H]
T = ohen(W, H, z, .92, 1.22, 33)
o = np.zeros((H * 8, W * 8, 4), 'float32'); ry = np.arange(H)[:, None] + 0.; m = okraj(W, H) * hladce(ry, 0, 70) * (1 - hladce(ry, H - 30, H - 6))   # k hornímu okraji a do paty se ztrácí
zar = hladce(ry, H - 62, H - 26) * (z > .05)                                                            # u paty žádné díry, jen žár
for i, t in enumerate(T):
    t = np.maximum(t, zar * cv2.GaussianBlur(z, (0, 0), 5) * .62)
    y, x = i // 8 * H, i % 8 * W; o[y:y + H, x:x + W, :3] = barva(t * 1.04); o[y:y + H, x:x + W, 3] = hladce(t, .09, .23) * m
uloz(o[..., :3], o[..., 3], 'menu_ohen_misa.webp'); misa, MW, MH = o, W, H

# ohnivá koule nad dlaní: plná koule s vířícími žilami, z jejího okraje stoupají plameny; střed koule je v (CX, CY) snímku
W,H=168,248; CX,CY,R=84,186,33
Y,X=np.mgrid[0:H,0:W].astype('float32'); d=np.hypot(X-CX,Y-CY)
z=((1-hladce(d,R-2,R+8))*hladce(d,R-14,R-6)).astype('float32')
T=ohen(W,H,z,.86,1.12,7)
ST=[(0,(120,22,4)),(.2,(196,52,8)),(.42,(246,112,18)),(.64,(255,176,48)),(.84,(255,226,120)),(1.,(255,250,214))]
xs=[x for x,_ in ST]; barvy=lambda t:np.dstack([np.interp(t,xs,[c[i] for _,c in ST]) for i in range(3)])
o=np.zeros((H*8,W*8,4),'float32'); m=okraj(W,H)*hladce(Y,0,60)*(1-hladce(d,R+14,R+26)*(Y>CY))
# plná koule: vířící žíly na povrchu (harmonické násobky 3, takže se smyčka uzavře), světlý střed a lem
RK=31.; xk,yk=(X-CX)/RK,(Y-CY)/RK; rk=np.hypot(xk,yk); zk=np.sqrt(np.clip(1-rk**2,0,1))
nk=.45; y2=yk*np.cos(nk)-zk*np.sin(nk); z2=yk*np.sin(nk)+zk*np.cos(nk)                      # osa nakloněná k divákovi
lat=np.arcsin(np.clip(y2,-1,1)); lon=np.arctan2(xk,z2); kryt=1-hladce(rk,.90,1.04)
def koule(i):
    f=2*np.pi*i/N; L3=3*(lon-f/3)
    w=L3+1.5*np.sin(2.6*lat+f)+.9*np.sin(L3+4.2*lat-f)
    v1=1-np.abs(np.sin(w*.5+2.4*lat)); v2=1-np.abs(np.sin(w+1.9*np.sin(3.1*lat-f)+1.))
    zily=.62*v1**2+.38*v2**3
    return cv2.GaussianBlur(np.clip(.30+.74*zily+.42*np.exp(-(rk/.46)**2)+.34*hladce(rk,.70,.98),0,1).astype('float32'),(0,0),1.1)
for i,t in enumerate(T):
    t=cv2.GaussianBlur(t,(0,0),.7); p=np.clip(t*.82,0,1.); a=hladce(p,.10,.40)*m
    k=koule(i); p=p*(1-kryt)+np.maximum(k,p*.75)*kryt; a=np.maximum(a,kryt)
    y,x=i//8*H,i%8*W; o[y:y+H,x:x+W,:3]=barvy(np.clip(p,0,1)); o[y:y+H,x:x+W,3]=a
uloz(o[..., :3], o[..., 3], 'menu_koule.webp')

# mlha u podlahy: tmavá fialovošedá, ve směru x bezešvá (kód ji nechá ve dvou vrstvách plynout), nahoře i dole se rozplývá
def mlha(W, H):
    r = np.random.default_rng(11)
    def sum_(sx, sy):
        g = r.random((sy + 3, sx)).astype('float32'); g = np.hstack([g[:, -2:], g, g[:, :2]]); c = W / sx
        b = cv2.resize(g, (round(c * (sx + 4)), max(H, round(c * (sy + 3)))), interpolation=cv2.INTER_CUBIC); return b[:H, round(2 * c):][:, :W]
    fbm = lambda: sum(.52 ** i * sum_(k, max(2, k // 3)) for i, k in enumerate((4, 8, 16, 32, 64))) / sum(.52 ** i for i in range(5))
    n = fbm(); wx, wy = (fbm() - .5) * 150, (fbm() - .5) * 90; Y, X = np.mgrid[0:H, 0:W].astype('float32')
    n = cv2.remap(np.hstack([n] * 3), X + wx + W, np.clip(Y + wy, 0, H - 1), cv2.INTER_LINEAR); n = (n - n.min()) / (n.max() - n.min()); y = Y / H
    a = np.clip((n - .22) / .5, 0, 1) ** 1.1 * np.clip(y / .60, 0, 1) ** 1.4 * .72 + .28 * np.clip((y - .30) / .40, 0, 1)
    a *= 1 - np.clip((y - .78) / .22, 0, 1) ** 2 * (3 - 2 * np.clip((y - .78) / .22, 0, 1))
    return Image.fromarray(np.dstack([(.72 + .28 * n)[..., None] * np.array([108, 97, 128.]), a * 255]).clip(0, 255).astype('uint8'), 'RGBA')
mlha(1024, 256).save(D + 'menu_mlha.webp', quality=90)

# světlo koulí na rukou (přičítá se): výřezy rukou HAND_RECTS vedle sebe, prosvětlené teple podle vzdálenosti od koule
KOULE = [(572, 456), (1482, 458)]; RUCE = [(470, 455, 160, 145), (1434, 455, 155, 145)]
full = np.zeros((928, 2048, 4), 'float32'); full[190:928, 460:1600] = np.array(mag); YY, XX = np.mgrid[0:928, 0:2048].astype('float32'); sv = np.zeros((145, 315, 3), 'float32')
for (bx, by), (x, y, w, h), sx in zip(KOULE, RUCE, (0, 160)):
    f = np.exp(-(np.hypot(XX - bx, YY - by) / 82) ** 2) * full[..., 3] / 255
    q = (np.clip(full[..., :3].mean(2) * 3.4, 0, 235) * f)[y:y + h, x:x + w] * okraj(w, h); sv[:h, sx:sx + w] = q[..., None] * np.array([1., .52, .16])
Image.fromarray(sv.clip(0, 255).astype('uint8')).save(D + 'menu_ruce.webp', quality=94)
if arg:
    c = np.array(bg).astype('float32')
    KX, KY, R = 1035, 400, 385; kk = np.array(kolo.rotate(-20, Image.BICUBIC).resize((2 * R, 2 * R), Image.LANCZOS)).astype('float32')
    y0 = max(0, KY - R); c[y0:KY + R, KX - R:KX + R] += kk[y0 - KY + R:] * .8
    c = Image.fromarray(c.clip(0, 255).astype('uint8')); c.paste(mag, (460, 190), mag)
    at = Image.open('app/src/main/res/drawable-nodpi/menu_bg_crystals.webp').convert('RGBA')
    old = [(582,105,35,90),(558,195,26,65),(557,303,33,89),(577,424,24,55),(1100,86,35,68),(1140,185,27,74),(1145,302,40,97),(1149,419,26,61)]
    new = [(618,60),(548,150),(640,268),(498,292),(1402,66),(1478,150),(1398,276),(1530,292)]
    for (x, y, w, h), n in zip(old, new):
        s = at.crop((x - 557, y - 86, x - 557 + w, y - 86 + h)); s = s.resize((round(w * 1.1), round(h * 1.1)), Image.LANCZOS); c.paste(s, n, s)
    c.paste(kos, (130, 500), kos); km = kos.transpose(0); c.paste(km, (1622, 500), km)
    def snimek(o, i, W, H): q = o[i // 8 * H:][:H, i % 8 * W:][:, :W].copy(); q[..., 3] *= 255; return Image.fromarray(q.clip(0, 255).astype('uint8'), 'RGBA')
    for i, x in ((5, 279), (40, 1773)): f = snimek(misa, i, MW, MH).resize((190, 236), Image.LANCZOS); c.paste(f, (x - 95, 584 - 236), f)
    for i, (bx, by), (x, y, w, h), sx in zip((20, 52), KOULE, RUCE, (0, 160)):
        q = np.array(c).astype('float32'); q[y:y + h, x:x + w] += sv[:h, sx:sx + w]; c = Image.fromarray(q.clip(0, 255).astype('uint8'))
        f = snimek(o, i, W, H).resize((148, 218), Image.LANCZOS); c.paste(f, (round(bx - CX * .88), round(by - CY * .88)), f)
    c.save(arg[0], quality=92)
