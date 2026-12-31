"""Bojiště kampaně složená s hrady jako ve hře (usazení z hrady_usazeni.py, vzhled scény z CastleSeat.kt).
  python tools/bojiste_kampan.py <výstup.jpg> <id nebo id=soubor>…   (id bez castle_background_, soubor = zkoušená varianta)
Vypíše i barvu země u hradů pro sceneLook."""
import sys, os, re
sys.path.insert(0, os.path.dirname(__file__)); _a, sys.argv = sys.argv, ['x', '-']
import hrady_usazeni as h
sys.argv = _a
from PIL import Image, ImageDraw, ImageFont
KT = open(h.ROOT + '/app/src/main/java/com/example/termiti/CastleSeat.kt', encoding='utf-8').read()
ZAKLAD = {v: k for k, v in h.SUF.items()}
HRAD = dict(thodos='player_33', thodos_noc='player_31', thodos_tabor='player_4', thodos_jeskyne='player_28', temny_les='baziny', swamp='baziny', studna='baziny', ritual='player_15', katakomby='player_15',
            permafrost='player_20', ledovy_dul='player_20', podledem='player_20', dominor='hory', orci_tabor='hory', ruiny='player_14', vulcan='player_12', draunn='player_33', draunn_puklina='player_3', exatram='player_29',
            komnaty='player_34', peklo='drak', trun='gehenna', gehenna='gehenna', dul='player_16', kanaly='player_24', jeskyne='player_15', kasadya='gehenna', sin='player_22', shadowbeast='player_18')
S = dict(h.sets); HRAC = ['castle_player_12', 'castle_player_10', 'castle_player_3', 'castle_player_15', 'castle_player_24']
def slozit(i, a):
    k, _, f = a.partition('='); sc = 'castle_background_' + k
    m = re.search(sc + r' -> SceneLook\(R\.drawable\.seat_(\w+), 0x\w+, floatArrayOf\(([^)]*)\), ([\d.]+)f, ([\d.]+)f', KT)
    L = dict(h.LOOK[ZAKLAD[m[1]] if m else 'castle_background_citadela'])
    if m: L.update(tint=tuple(float(x.strip(' f')) for x in m[2].split(',')), sat=float(m[3]), sh=float(m[4]))
    h.LOOK[sc] = L; h._cl.clear(); bg = h.cover(Image.open(f or h.bgpath(sc)).convert('RGB')); g = h.ground_of(bg)
    r = 'castle_' + HRAD.get(k, 'citadela'); l = HRAC[i % len(HRAC)]
    return k, h.seated(sc, bg, (l, S[l]), (r, S[r])), '0x%02X%02X%02X' % tuple(int(v) for v in g)
if __name__ == '__main__':
    A = sys.argv[2:]; w, hh = 1170, 420; out = Image.new('RGB', (2 * w + 10, (len(A) + 1) // 2 * (hh + 10))); d = ImageDraw.Draw(out); F = ImageFont.truetype('C:/Windows/Fonts/segoeuib.ttf', 26)
    for i, a in enumerate(A):
        k, im, g = slozit(i, a); print(k, g, flush=True); im = im.crop((0, 60, 2340, 900)).resize((w, hh), Image.LANCZOS)
        x, y = i % 2 * (w + 10), i // 2 * (hh + 10); out.paste(im, (x, y)); d.text((x + 12, y + 6), k, fill='white', font=F, stroke_width=3, stroke_fill='black')
    out.save(sys.argv[1], quality=90)
