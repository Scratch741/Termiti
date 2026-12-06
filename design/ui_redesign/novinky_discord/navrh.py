"""Návrhy: kam na hlavní stranu dát Discord a novinky (patch notes). Jen návrhy – nic z toho není ve hře.
Podklad = snímek hlavní strany z telefonu (podklad.png, 2340×1080). Spouštět z kořene repa:
python design/ui_redesign/novinky_discord/navrh.py"""
from PIL import Image, ImageDraw, ImageFont, ImageFilter
import math, os
SP = os.path.dirname(os.path.abspath(__file__))
base = Image.open(os.path.join(SP, 'podklad.png')).convert('RGBA')
W, H = base.size
G = lambda s: ImageFont.truetype(r'C:\Windows\Fonts\georgiab.ttf', s)
A = lambda s: ImageFont.truetype(r'C:\Windows\Fonts\arialbd.ttf', s)
GOLD = (226, 190, 120); BRONZE = (196, 160, 110); RED = (210, 40, 40); LABEL = (150, 140, 128)

# medailon obchodu jako šablona prázdného kruhu
MED = base.crop((2092 - 72, 395 - 72, 2092 + 72, 395 + 72))

def glyph_scroll(d, cx, cy, s):
    """Svitek s řádky textu (novinky)."""
    w, h = s * 1.0, s * 1.15
    d.rounded_rectangle((cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2), 6, fill=(214, 190, 140), outline=(120, 90, 50), width=3)
    for yy in (cy - h / 2, cy + h / 2):
        d.rounded_rectangle((cx - w / 2 - 8, yy - 9, cx + w / 2 + 8, yy + 9), 9, fill=(190, 160, 110), outline=(110, 80, 45), width=3)
    for i in range(4):
        y = cy - h / 2 + 22 + i * (h - 40) / 3.4
        d.line((cx - w / 2 + 12, y, cx + w / 2 - (12 if i < 3 else 30), y), fill=(110, 80, 50), width=4)

def glyph_chat(d, cx, cy, s):
    """Obecná ikona komunity: bublina se dvěma tečkami (bez loga Discordu – v hře pak oficiální ikona podle jejich pravidel)."""
    w, h = s * 1.25, s * .9
    d.rounded_rectangle((cx - w / 2, cy - h / 2 - 6, cx + w / 2, cy + h / 2 - 6), 22, fill=(120, 130, 230), outline=(60, 60, 140), width=3)
    d.polygon([(cx - w * .18, cy + h / 2 - 8), (cx - w * .32, cy + h / 2 + 16), (cx - w * .02, cy + h / 2 - 8)], fill=(120, 130, 230))
    for dx in (-.2, .2):
        d.ellipse((cx + dx * w - 8, cy - 14, cx + dx * w + 8, cy + 6), fill=(245, 245, 255))

def medallion(glyph, scale=1.0, badge=False):
    m = MED.copy(); d = ImageDraw.Draw(m); c = 72
    d.ellipse((c - 52, c - 52, c + 52, c + 52), fill=(24, 20, 18))
    glyph(d, c, c, 52)
    if badge: dot(d, c + 44, c - 44, 16, '1')
    if scale != 1.0: m = m.resize((int(144 * scale), int(144 * scale)), Image.LANCZOS)
    return m

def dot(d, x, y, r, txt=''):
    d.ellipse((x - r, y - r, x + r, y + r), fill=RED, outline=(255, 220, 200), width=3)
    if txt:
        f = A(int(r * 1.3)); tw = d.textlength(txt, font=f); d.text((x - tw / 2, y - r * .78), txt, font=f, fill=(255, 255, 255))

def label(d, cx, y, txt, size=30, col=LABEL):
    f = A(size); sp = 2
    tw = sum(d.textlength(ch, font=f) for ch in txt) + sp * (len(txt) - 1); x = cx - tw / 2
    for ch in txt: d.text((x, y), ch, font=f, fill=col); x += d.textlength(ch, font=f) + sp

def plaque_text(im, box, icon, txt, badge=False):
    """Text do prázdné ozdobné destičky nad / pod panelem."""
    d = ImageDraw.Draw(im); x0, y0, x1, y1 = box
    glow = Image.new('RGBA', im.size, (0, 0, 0, 0)); ImageDraw.Draw(glow).rounded_rectangle((x0 + 6, y0 + 6, x1 - 6, y1 - 6), 6, fill=(255, 170, 70, 60))
    im.alpha_composite(glow.filter(ImageFilter.GaussianBlur(6)))
    f = G(30); tw = d.textlength(txt, font=f); iw = 44; cx = (x0 + x1) / 2; total = iw + 10 + tw; x = cx - total / 2; cy = (y0 + y1) / 2
    icon(d, x + iw / 2, cy, 26)
    d.text((x + iw + 10, cy - 19), txt, font=f, fill=GOLD, stroke_width=2, stroke_fill=(0, 0, 0))
    if badge: dot(d, x1 - 4, y0 + 4, 13, '1')

def caption(im, title, sub):
    out = Image.new('RGBA', (W, H + 110), (16, 12, 10, 255)); out.alpha_composite(im); d = ImageDraw.Draw(out)
    d.text((40, H + 14), title, font=G(46), fill=(240, 215, 160)); d.text((40, H + 68), sub, font=G(28), fill=(205, 195, 175))
    return out

# ── A: prázdné destičky nad bočními panely ───────────────────────────────────
a = base.copy()
plaque_text(a, (197, 238, 395, 288), glyph_scroll, 'NOVINKY', badge=True)
plaque_text(a, (1995, 238, 2183, 288), glyph_chat, 'DISCORD')
caption(a, 'A – Destičky nad panely', 'Využije dnes prázdné ozdobné destičky: vlevo Novinky (červená tečka = nepřečtené), vpravo Discord. Rozložení menu se nemění.').convert('RGB').save(os.path.join(SP, 'navrh_A_desticky.png'))

# ── B: pravý panel s pěti medailony ──────────────────────────────────────────
b = base.copy(); d = ImageDraw.Draw(b)
d.rectangle((1975, 330, 2190, 935), fill=(19, 15, 12))
items = [(medallion(glyph_scroll, .64, badge=True), 'NOVINKY'), (medallion(glyph_chat, .64), 'DISCORD'),
         (MED.resize((92, 92), Image.LANCZOS), 'OBCHOD'),
         (base.crop((2092 - 72, 598 - 72, 2092 + 72, 598 + 72)).resize((92, 92), Image.LANCZOS), 'NASTAVENÍ'),
         (base.crop((2092 - 72, 800 - 72, 2092 + 72, 800 + 72)).resize((92, 92), Image.LANCZOS), 'KONEC')]
for i, (m, t) in enumerate(items):
    y = 336 + i * 120; b.alpha_composite(m, (2092 - m.size[0] // 2, y)); label(ImageDraw.Draw(b), 2092, y + 92, t, 20)
caption(b, 'B – Pět medailonů vpravo', 'Novinky a Discord jako další dvě tlačítka nad Obchodem; medailony se zmenší, aby se vešly. Vše na jednom místě.').convert('RGB').save(os.path.join(SP, 'navrh_B_medailony.png'))

# ── C: stuha s poslední novinkou pod menu + Discord v rohu ───────────────────
c = base.copy(); d = ImageDraw.Draw(c)
rib = (800, 992, 1580, 1052)
sh = Image.new('RGBA', c.size, (0, 0, 0, 0)); ImageDraw.Draw(sh).rounded_rectangle(rib, 14, fill=(0, 0, 0, 200)); c.alpha_composite(sh.filter(ImageFilter.GaussianBlur(4)))
d.rounded_rectangle(rib, 14, fill=(30, 22, 16, 235), outline=(176, 140, 80), width=3)
glyph_scroll(d, rib[0] + 46, (rib[1] + rib[3]) / 2, 26); dot(d, rib[0] + 70, rib[1] + 12, 11)
d.text((rib[0] + 92, rib[1] + 13), 'Novinky v0.10.12: kletby zvlášť, nové karty  ›', font=G(28), fill=GOLD)
m = medallion(glyph_chat, .7); c.alpha_composite(m, (40, 975 - 10)); label(ImageDraw.Draw(c), 40 + 50, 1072 - 22, '', 1)
ImageDraw.Draw(c).text((150, 1000), 'DISCORD', font=A(26), fill=LABEL)
caption(c, 'C – Stuha s novinkou + Discord v rohu', 'Pod menu jedna řádka s posledním patchem (klik = celé novinky), Discord jako medailon v levém dolním rohu naproti číslu verze.').convert('RGB').save(os.path.join(SP, 'navrh_C_stuha.png'))

# ── D: okno „Co je nového“ po aktualizaci ────────────────────────────────────
dd = base.copy()
dim = Image.new('RGBA', dd.size, (0, 0, 0, 150)); dd.alpha_composite(dim); d = ImageDraw.Draw(dd)
box = (620, 150, 1720, 960)
d.rounded_rectangle(box, 22, fill=(28, 21, 16, 250), outline=(196, 160, 100), width=5)
d.rounded_rectangle((box[0] + 12, box[1] + 12, box[2] - 12, box[3] - 12), 16, outline=(110, 85, 50), width=2)
t = 'CO JE NOVÉHO – v0.10.12'; f = G(48); d.text(((box[0] + box[2]) / 2 - d.textlength(t, font=f) / 2, box[1] + 40), t, font=f, fill=GOLD)
d.line((box[0] + 80, box[1] + 115, box[2] - 80, box[1] + 115), fill=(150, 115, 70), width=2)
lines = [('Kletby a aury', '3 aury a zvlášť 3 kletby, dvě řady odznaků'), ('Nové karty', 'Sinister, Temný kodex, Prokletá koruna, Válečný kněz'),
         ('Online', 'upozornění na údržbu serveru, opravy reconnectu'), ('Opravy', 'líznutí čeká na animace, řev Kostěného draka')]
for i, (h, tx) in enumerate(lines):
    y = box[1] + 150 + i * 120
    d.ellipse((box[0] + 80, y + 12, box[0] + 100, y + 32), fill=(200, 150, 70))
    d.text((box[0] + 120, y), h, font=G(36), fill=(240, 220, 180)); d.text((box[0] + 120, y + 46), tx, font=G(28), fill=(200, 190, 170))
for (bx, txt, col) in ((box[0] + 120, 'Přidej se na Discord', (88, 101, 242)), (box[0] + 600, 'Pokračovat', (120, 80, 40))):
    d.rounded_rectangle((bx, box[3] - 130, bx + 400, box[3] - 50), 14, fill=col, outline=(230, 200, 140), width=3)
    tf = G(32); d.text((bx + 200 - d.textlength(txt, font=tf) / 2, box[3] - 110), txt, font=tf, fill=(255, 250, 240))
caption(dd, 'D – Okno „Co je nového“', 'Ukáže se jednou po aktualizaci (a pak přes Novinky z A/B/C). Obsah ze serveru, takže novinky jdou měnit bez nové verze hry.').convert('RGB').save(os.path.join(SP, 'navrh_D_okno.png'))

ims = [Image.open(os.path.join(SP, n)) for n in ('navrh_A_desticky.png', 'navrh_B_medailony.png', 'navrh_C_stuha.png', 'navrh_D_okno.png')]
w, h = ims[0].size[0] // 2, ims[0].size[1] // 2; o = Image.new('RGB', (w * 2 + 10, h * 2 + 10), (16, 12, 10))
for i, x in enumerate(ims): o.paste(x.resize((w, h), Image.LANCZOS), ((i % 2) * (w + 10), (i // 2) * (h + 10)))
o.save(os.path.join(SP, 'prehled.png')); print('ok')
