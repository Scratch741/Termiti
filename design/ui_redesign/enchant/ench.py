from PIL import Image, ImageDraw, ImageFont, ImageFilter, ImageChops
import os
SP = os.path.dirname(os.path.abspath(__file__))
R = r"C:\Users\Scratch\AndroidStudioProjects\Termiti\app\src\main\res\drawable"
OUT = r"C:\Users\Scratch\AndroidStudioProjects\Termiti\design\ui_redesign\enchant"
base = Image.open(os.path.join(SP, "e0.png")).convert("RGBA")
F = lambda s: ImageFont.truetype(r"C:\Windows\Fonts\georgiab.ttf", s)

def tile(art, frame, name, turns, w):
    """Zmenšená 'položená' karta: horní část rámu (art + stuha), v kouli zbývající kola."""
    fr = Image.open(os.path.join(R, f"card_frame_{frame}.png")).convert("RGBA").crop((0, 0, 800, 830))
    a = Image.open(os.path.join(R, art)).convert("RGBA").resize((680, 600))
    c = Image.new("RGBA", fr.size, (0, 0, 0, 0)); c.paste(a, (60, 70)); c.alpha_composite(fr)
    d = ImageDraw.Draw(c)
    f = F(72); tw = d.textlength(name, font=f)
    d.text((400 - tw / 2, 690), name, font=f, fill=(245, 235, 215), stroke_width=4, stroke_fill=(0, 0, 0))
    f2 = F(120); t = str(turns); tw = d.textlength(t, font=f2)
    d.text((86 - tw / 2, 16), t, font=f2, fill=(255, 255, 255), stroke_width=5, stroke_fill=(0, 0, 0))
    h = int(w * 830 / 800)
    return c.resize((w, h), Image.LANCZOS)

def shadow(img, pos, r=14, a=170):
    s = Image.new("RGBA", base.size, (0, 0, 0, 0))
    m = img.split()[3].point(lambda v: a if v > 0 else 0)
    blk = Image.new("RGBA", img.size, (0, 0, 0, 255)); blk.putalpha(m)
    s.paste(blk, (pos[0] + 6, pos[1] + 10)); return s.filter(ImageFilter.GaussianBlur(r))

def socket(im, x, y, w, h):
    lay = Image.new("RGBA", im.size, (0, 0, 0, 0)); ImageDraw.Draw(lay).rounded_rectangle((x, y, x + w, y + h), 14, fill=(0, 0, 0, 80), outline=(170, 135, 80, 170), width=3)
    im.alpha_composite(lay); d = ImageDraw.Draw(im)
    f = F(22); t = "volné"; tw = d.textlength(t, font=f)
    d.text((x + w / 2 - tw / 2, y + h / 2 - 12), t, font=f, fill=(190, 160, 110, 200))

LAB = []
def label(im, txt, sub):
    LAB.append((txt, sub)); return
    d = ImageDraw.Draw(im)
    d.rounded_rectangle((870, 1010, 1470, 1075), 12, fill=(10, 8, 6, 215), outline=(176, 140, 80), width=3)
    f = F(34); tw = d.textlength(txt, font=f); d.text((1170 - tw / 2, 1016), txt, font=f, fill=(240, 215, 160))
    f = F(20); tw = d.textlength(sub, font=f); d.text((1170 - tw / 2, 1052), sub, font=f, fill=(200, 190, 170))

# ── A: položené karty (enchant jako v MtG) ───────────────────────────────────
def varA():
    im = base.copy(); W = 158
    mine = [tile("art_valecne_bubny.png", "attack", "Válečné bubny", 1, W), tile("art_vycvikovy_tabor.png", "attack", "Obléhací tábor", 2, W)]
    opp  = [tile("art_kletba_cen.png", "chaos", "Kletba cen", 2, W)]
    h = mine[0].size[1]; y = 410
    xs = [612, 752, 892 - 150]
    xs = [600, 770]
    for i, t in enumerate(mine):
        p = (xs[i], y); im.alpha_composite(shadow(t, p)); im.alpha_composite(t, p)
    socket(im, 886 - 0, y, 0, 0) if False else None
    # třetí slot (volný) – ukazuje strop 3 efektů
    socket(im, 430, y + 6, W - 8, h - 12)
    ox = [1590]
    for i, t in enumerate(opp):
        p = (ox[i], y); im.alpha_composite(shadow(t, p)); im.alpha_composite(t, p)
    socket(im, 1590 - 170, y + 6, W - 8, h - 12); socket(im, 1590 + 170 + 4, y + 6, W - 8, h - 12)
    label(im, "A) Položené karty", "max. 3 sloty na hráče, v kouli zbývající kola, klepnutím celá karta")
    return im

# ── B: odznaky pod panelem karet ──────────────────────────────────────────────
def badge(art, ring, turns, d=74):
    a = Image.open(os.path.join(R, art)).convert("RGBA").resize((d, d))
    m = Image.new("L", (d, d), 0); ImageDraw.Draw(m).ellipse((0, 0, d - 1, d - 1), fill=255)
    out = Image.new("RGBA", (d + 20, d + 20), (0, 0, 0, 0))
    ImageDraw.Draw(out).ellipse((2, 2, d + 17, d + 17), fill=(20, 16, 12, 255), outline=ring, width=5)
    out.paste(a, (10, 10), m)
    dr = ImageDraw.Draw(out); bx, by = d - 8, d - 8
    dr.ellipse((bx, by, bx + 28, by + 28), fill=(15, 12, 10), outline=(230, 200, 140), width=2)
    f = F(20); t = str(turns); tw = dr.textlength(t, font=f); dr.text((bx + 14 - tw / 2, by + 2), t, font=f, fill=(255, 240, 200))
    return out

def varB(aura=False):
    im = base.copy()
    RED = (210, 60, 50); ORG = (230, 120, 40); BLUE = (70, 140, 240)
    if aura:
        # Ledový blok: modrá kopule a jinovatka přes hráčův hrad
        lay = Image.new("RGBA", im.size, (0, 0, 0, 0)); d = ImageDraw.Draw(lay)
        d.ellipse((90, 330, 420, 800), fill=(110, 180, 255, 70), outline=(190, 230, 255, 200), width=5)
        lay = lay.filter(ImageFilter.GaussianBlur(3)); im.alpha_composite(lay)
        g = Image.new("RGBA", im.size, (0, 0, 0, 0)); ImageDraw.Draw(g).ellipse((60, 300, 450, 830), fill=(120, 190, 255, 60))
        im.alpha_composite(g.filter(ImageFilter.GaussianBlur(40)))
        # Válečné bubny u soupeře: rudá záře
        g = Image.new("RGBA", im.size, (0, 0, 0, 0)); ImageDraw.Draw(g).ellipse((1880, 380, 2260, 820), fill=(255, 90, 30, 70))
        im.alpha_composite(g.filter(ImageFilter.GaussianBlur(45)))
    mine = [badge("art_intuice.png" if aura else "art_valecne_bubny.png", BLUE if aura else RED, 1), badge("art_vycvikovy_tabor.png", RED, 2)]
    opp = [badge("art_valecne_bubny.png" if aura else "art_kletba_cen.png", RED if aura else ORG, 1)]
    y = 322
    for i, b in enumerate(mine): im.alpha_composite(b, (300 + i * 100, y))
    for i, b in enumerate(opp): im.alpha_composite(b, (1940 - i * 100, y))
    # popisek po klepnutí
    d = ImageDraw.Draw(im); x0, y0 = 300, 430
    d.polygon([(340, y + 96), (360, y0), (390, y0)], fill=(14, 11, 8, 235))
    d.rounded_rectangle((x0, y0, x0 + 430, y0 + 120), 12, fill=(14, 11, 8, 235), outline=(176, 140, 80), width=3)
    if aura:
        d.text((x0 + 18, y0 + 12), "Ledový blok – 1 kolo", font=F(28), fill=(170, 215, 255))
        d.text((x0 + 18, y0 + 52), "Do tvého dalšího tahu nemůžeš", font=F(22), fill=(225, 215, 195))
        d.text((x0 + 18, y0 + 80), "přijít o hrad ani hradby.", font=F(22), fill=(225, 215, 195))
        label(im, "C) Aura + odznaky", "efekt je vidět přímo na hradu, detail v odznaku")
    else:
        d.text((x0 + 18, y0 + 12), "Válečné bubny – 1 kolo", font=F(28), fill=(255, 190, 150))
        d.text((x0 + 18, y0 + 52), "Za každou další útočnou kartu", font=F(22), fill=(225, 215, 195))
        d.text((x0 + 18, y0 + 80), "tohoto kola útok +2.", font=F(22), fill=(225, 215, 195))
        label(im, "B) Odznaky", "kroužky pod panelem karet, číslo = zbývající kola, klepnutím popis")
    return im

imgs = [varA(), varB(False), varB(True)]
for n, im in zip("ABC", imgs): im.convert("RGB").save(os.path.join(OUT, f"navrh_{n}.png"))
W = 1400; sm = [im.convert("RGB").resize((W, int(W * 1080 / 2340)), Image.LANCZOS) for im in imgs]
HB = 70
m = Image.new("RGB", (W, sum(s.size[1] + HB for s in sm)), (14, 11, 8)); y = 0; dm = ImageDraw.Draw(m)
for s, (t, sub) in zip(sm, LAB):
    dm.text((20, y + 8), t, font=F(32), fill=(240, 215, 160)); dm.text((20 + dm.textlength(t, font=F(32)) + 24, y + 20), sub, font=F(20), fill=(200, 190, 170))
    y += HB; m.paste(s, (0, y)); y += s.size[1]
m.save(os.path.join(OUT, "prehled.png"))
print("ok")
