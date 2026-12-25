"""cinzel_num.ttf = Cinzel s řádkem jako Roboto (výška 1,172 em) a verzálkami i číslicemi přesně uprostřed řádku.
Původní cinzel.ttf má řádek vyšší a číslice o 0,055 em nad středem – čísla v kroužcích pak ujíždějí nahoru.
Spouštět z kořene repa: python tools/pismo_cisla.py (potřebuje fonttools)."""
from fontTools.ttLib import TTFont
D = 'app/src/main/res/font/'; t = TTFont(D + 'cinzel.ttf'); up, dn = 943, 229          # (up − dn) / 2 = 357 = střed číslic 0–714
h, o = t['hhea'], t['OS/2']; h.ascent, h.descent, h.lineGap = up, -dn, 0
o.sTypoAscender, o.sTypoDescender, o.sTypoLineGap, o.usWinAscent, o.usWinDescent = up, -dn, 0, up, dn
if 'MVAR' in t: del t['MVAR']
for n in t['name'].names:
    if n.nameID in (1, 4, 6, 16): n.string = n.toUnicode().replace('Cinzel', 'CinzelNum')
t.save(D + 'cinzel_num.ttf')
