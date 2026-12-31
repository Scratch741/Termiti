"""Náhled map kampaně s body a cestou, jak je nakreslí hra (telefon 780×360 dp). python -X utf8 tools/mapa_nahled.py <CampaignMapLayouts.kt> <složka maleb> <výstup.jpg> [id…]
Hlásí i body moc blízko sebe, u kraje, pod nadpisem a jména, která se kříží."""
import glob, json, math, re, sys
from PIL import Image, ImageDraw, ImageFont
K, D, OUT, chci = sys.argv[1], sys.argv[2], sys.argv[3], sys.argv[4:]
t = open(K, encoding='utf8').read(); d = open('app/src/main/java/com/example/termiti/CampaignData.kt', encoding='utf8').read()
SVET = 3 * float(re.search(r'WORLD_TILE = ([\d.]+)f', t)[1])
def slep(f):
    a = [Image.open(x).convert('RGB') for x in f]; o = Image.new('RGB', (sum(i.width for i in a), a[0].height)); x = 0
    for i in a: o.paste(i, (x, 0)); x += i.width
    return o
L = json.load(open('app/src/main/assets/lang/cs.json', encoding='utf8')); b = d[d.index('val locations: List'):]
lok, bos = {}, {}
for m in re.finditer(r'\bid = "(\w+)"', b):
    i = m[1]
    if i.startswith('loc_'): lok[i] = []; akt = i
    else: lok[akt].append(i); bos[i] = 'isBoss = true' in b[m.start():m.start() + 420].split('aiCastle')[0]
R = dict(re.findall(r'"(\w+)"\s*-> R\.drawable\.(\w+)', t)); R['loc_portal'] = 'mapa_portal'; R['svet'] = 'mapa_svet'
M = dict(re.findall(r'"(\w+)" to MapLayout\("([^"]+)"\)', t)); M['svet'] = re.search(r'WORLD_MAP = MapLayout\("([^"]+)"\)', t)[1]
loot = re.findall(r'MapLoot\("(\w+)_korist", "(\w+)", ([.\d]+)f, ([.\d]+)f', t)
F = ImageFont.truetype('app/src/main/res/font/cinzel.ttf', 23); s = []
for k in chci or [*lok, 'svet']:
    if k not in M or '//' in M[k]: continue
    sir = k == 'svet'   # mapa světa má tři díly a posouvá se
    W, H = (round(720 * SVET), 720) if sir else (1560, 720); pomer = SVET if sir else 2.2; hm = max(W / pomer, H); wm = hm * pomer
    im = slep([glob.glob(f'{D}/{R[k]}_{n}.*')[0] for n in (1, 2, 3)] if sir else [glob.glob(f'{D}/{R[k]}.*')[0]]).resize((round(wm), round(hm)), Image.LANCZOS).crop((0, round((hm - H) / 2), W, round((hm - H) / 2) + H)); g = ImageDraw.Draw(im)
    P = [(z.strip()[0] == 'o', *map(float, z.strip().lstrip('o').split())) for z in M[k].split('|')]; q = [(x * wm, y * hm + (H - hm) / 2) for _, x, y in P]; c = [q[0]]
    for i in range(1, len(q)):
        a, e, f, h = q[max(i - 2, 0)], q[i - 1], q[i], q[min(i + 1, len(q) - 1)]; p1 = [e[j] + (f[j] - a[j]) / 6 for j in (0, 1)]; p2 = [f[j] - (h[j] - e[j]) / 6 for j in (0, 1)]
        for n in range(1, 13): u = n / 12; v = 1 - u; c.append(tuple(v**3 * e[j] + 3 * v * v * u * p1[j] + 3 * v * u * u * p2[j] + u**3 * f[j] for j in (0, 1)))
    g.line(c, fill='#000', width=11, joint='curve'); g.line(c, fill='#C9974C', width=5, joint='curve')
    N = [z for z, o in zip(q, P) if o[0]]; ids = list(lok) if k == 'svet' else lok[k]
    if len(N) != len(ids): print('POČET', k, len(N), len(ids))
    boxy = []
    for i, (z, o) in enumerate(zip(N, ids)):
        r = 54 if bos.get(o) else 42; g.ellipse([z[0] - r, z[1] - r, z[0] + r, z[1] + r], fill='#14110F', outline='#B98A4A', width=7); jm = L['campaignLocations' if k == 'svet' else 'campaignOpponents'][o]; jm = jm.get('short') or jm['name']
        w = g.textlength(jm, F); rad = [jm] if w < 216 else [' '.join(jm.split()[:(len(jm.split()) + 1) // 2]), ' '.join(jm.split()[(len(jm.split()) + 1) // 2:])]
        for n, x in enumerate(rad): g.text((z[0], z[1] + r + 24 + 24 * n), x, font=F, fill='#FFE2A0', anchor='mm', stroke_width=3, stroke_fill='#000')
        w = max(g.textlength(x, F) for x in rad) / 2; bx = (z[0] - w, z[1] + r + 10, z[0] + w, z[1] + r + 12 + 24 * len(rad)); g.text(z, str(i + 1), font=F, fill='white', anchor='mm')
        if bx[0] < 4 or bx[2] > W - 4 or z[0] - r < 10 or z[0] + r > W - 10: print('KRAJ', k, jm)
        if z[1] - r < 120 and not sir and 430 < z[0] < 1130 or z[1] - r < 118 and (z[0] < 260 or z[0] > W - 260): print('HORNÍ LIŠTA', k, jm, round(z[1] - r))
        if bx[3] > H - 8: print('DOLE', k, jm)
        for j2, (z2, r2, bx2, jm2) in enumerate(boxy):
            if math.dist(z, z2) < r + r2 + 26: print('BLÍZKO', k, jm, jm2)
            if bx[0] < bx2[2] and bx2[0] < bx[2] and bx[1] < bx2[3] and bx2[1] < bx[3]: print('JMÉNA', k, jm, jm2)
            for A, Z, Q in ((bx, z2, r2), (bx2, z, r)):
                if A[0] < Z[0] + Q and Z[0] - Q < A[2] and A[1] < Z[1] + Q and Z[1] - Q < A[3]: print('JMÉNO NA BODU', k, jm, jm2)
        boxy.append((z, r, bx, jm))
    for l, _, x, y in loot:
        if l == k: x, y = float(x) * wm, float(y) * hm + (H - hm) / 2; g.rectangle([x - 26, y - 22, x + 26, y + 22], fill='#8a6420', outline='#FFD98C', width=4)
    if sir:
        for n, x, y in re.findall(r'"(\w+)" to Offset\(([\d.]+)f, ([\d.]+)f\)', t): g.text((float(x) * wm, float(y) * hm), n, font=F, fill='#CFC3AA', anchor='mm', stroke_width=3, stroke_fill='#000')
    g.text((W / 2, 40), k, font=F, fill='white', anchor='mm'); s.append(im if sir else im.resize((1000, 462)))
if len(s) == 1: s[0].save(OUT, quality=88); sys.exit()
s = [x if x.width == 1000 else x.resize((1000, round(1000 * x.height / x.width))) for x in s]
o = Image.new('RGB', (2004, 466 * ((len(s) + 1) // 2)))
for i, x in enumerate(s): o.paste(x, (i % 2 * 1004, i // 2 * 466))
o.save(OUT, quality=88)
