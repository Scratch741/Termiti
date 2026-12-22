"""Pozadí Tvorby balíčku: 8 témat (Krea na LAN) a věrný náhled přes snímek obrazovky.

  python tools/deckbuilder_bg.py gen [téma…]          → design/deckbuilder_pozadi/<téma>_<n>.png
  python tools/deckbuilder_bg.py mock <snímek.png>    → náhledy <téma>_<n>_nahled.jpg + prehled.jpg

Snímek musí být z emulátoru 2340×1080 s původním pozadím puvodni_obsidian.jpg (maska rozhraní = rozdíl proti němu).
"""
import glob, os, sys, random
sys.path.insert(0, os.path.dirname(__file__))
import art_batch as ab
from PIL import Image, ImageChops, ImageDraw, ImageFilter, ImageEnhance

OUT = 'design/deckbuilder_pozadi'
END = (', dark fantasy oil painting, visible loose brushstrokes, moody low key lighting, very dark and calm, low contrast, '
       'soft even surface in the middle, details only near the edges, no people, no text, no letters, no cards, no frame, no border')
T = {
 '1_stul_maga': 'Top-down view of a dark old oak table of a dark mage, worn wood grain, melted candles with small warm flames in the corners, scattered parchment edges, a brass compass and a raven feather at the far edges',
 '2_knihovna': 'Straight frontal view of a huge ancient library wall, rows of dark leather grimoires on black wooden shelves, deep shadow, faint warm candle glow from the left and right edge, some bronze fittings',
 '3_kuze_bronz': 'Top-down view of a large sheet of very dark brown worn leather stretched on a table, subtle embossed gothic ornament, blackened bronze corner fittings and rivets at the edges, faint warm light from the top left',
 '4_runova_deska': 'Straight frontal view of a massive dark slate stone slab with a large faint carved magic circle and shallow runes, weathered cracks, a very dim teal glow deep in the carvings, dust and cold mist at the bottom',
 '5_mapa': 'Top-down view of a huge old war map of a dark fantasy kingdom painted on darkened brown parchment, faint mountains, rivers and small castles, burnt edges, dim candlelight from one corner',
 '6_krypta': 'Interior of a gothic crypt with dark stone arches and columns, empty middle, rows of small candles far at the left and right edge, thin cold teal mist on the floor, deep shadows',
 '7_samet': 'Large dark crimson and black velvet tapestry hanging in heavy soft folds, faint tarnished gold embroidery of a gothic ornament, dim warm light from above, black shadows at the sides',
 '8_vez_maga': 'Interior of a dark mage tower study at night, blurred far background, tall gothic window with a pale moon at the far right edge, shelves with bottles and crystals in shadow at the far left edge, empty dark stone wall in the middle',
}

def gen(only):
    os.makedirs(OUT, exist_ok=True)
    for k, p in T.items():
        if only and k not in only: continue
        for n in (1, 2):
            s = random.randrange(10**12)
            ab.krea(p + END, s, f'{OUT}/{k}_{n}.png', aspect='16:9 (Widescreen)', size=(1700, 956), mp=2)
            print(k, n, s, flush=True)

def cover(im, w, h):
    r = max(w / im.width, h / im.height)
    im = im.resize((round(im.width * r), round(im.height * r)), Image.LANCZOS)
    x, y = (im.width - w) // 2, (im.height - h) // 2
    return im.crop((x, y, x + w, y + h))

def tone(im, target=30):
    """Ztmaví na klidnou úroveň a stáhne kraje, ať karty a text vyniknou."""
    from PIL import ImageStat
    m = ImageStat.Stat(im.convert('L')).mean[0]
    im = ImageEnhance.Brightness(im).enhance(min(1.0, target / m))
    return im

def mock(shot):
    s = Image.open(shot).convert('RGB'); w, h = s.size
    old = cover(Image.open(f'{OUT}/puvodni_obsidian.jpg').convert('RGB'), w, h)
    d = ImageChops.difference(s, old).convert('L').filter(ImageFilter.GaussianBlur(1.2)).point(lambda v: 255 if v > 9 else 0)
    d = d.filter(ImageFilter.MaxFilter(5)).filter(ImageFilter.MinFilter(5)).filter(ImageFilter.GaussianBlur(1))
    # Tmavé plochy rozhraní mají skoro barvu pozadí → rozdíl je nenajde, doplní se natvrdo (snímek 2340×1080)
    r = ImageDraw.Draw(d)
    R = [(1440, 160, 2284, 484), (88, 17, 296, 89), (1439, 17, 1831, 89), (1849, 20, 1915, 86), (776, 993, 1168, 1062), (1197, 993, 1266, 1062), (1324, 510, 1385, 571)]
    R += [(1434, y, 2289, min(y + 71, 1059)) for y in range(557, 1060, 82)]
    R += [(x, 14, x + 77, 90) for x in (416, 508, 600, 692, 784, 915, 1007, 1099, 1191)] + [(88 + round(79 * i), 993, 157 + round(79 * i), 1062) for i in range(8)]
    R += [(x + 9, y + 9, x + 274, y + 386) for x in (99, 402, 706, 1009) for y in (142, 543)]
    for q in R: r.rounded_rectangle(q, 12, fill=255)
    rows = []
    for f in sorted(glob.glob(f'{OUT}/[0-9]_*_[0-9].png')):
        b = tone(cover(Image.open(f).convert('RGB'), w, h))
        m = Image.composite(s, b, d); g = f[:-4] + '_nahled.jpg'; m.save(g, quality=90); rows.append((os.path.basename(f)[:-4], m))
    W, H = 936, 432
    sh = Image.new('RGB', (W * 2, (H + 30) * ((len(rows) + 1) // 2)), (18, 18, 18))
    for i, (n, m) in enumerate(rows):
        x, y = i % 2 * W, i // 2 * (H + 30)
        sh.paste(m.resize((W, H), Image.LANCZOS), (x, y + 30)); ImageDraw.Draw(sh).text((x + 8, y + 4), n, fill='white', font=ab.font(20))
    sh.save(f'{OUT}/prehled.jpg', quality=88)

if __name__ == '__main__':
    gen(sys.argv[2:]) if sys.argv[1] == 'gen' else mock(sys.argv[2])
