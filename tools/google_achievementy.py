"""Balíček achievementů pro hromadné nahrání do Play Console (Play Games Services → Achievements → Import achievements).
  python -X utf8 tools/google_achievementy.py
→ design/google_achievementy/achievementy_cs.zip (výchozí jazyk hry čeština) a achievementy_en.zip (výchozí angličtina).
ID výzev a cíle odpovídají CHALLENGES v Challenges.kt (nástroj to kontroluje). Po založení vložit ID do GoogleAchievements.IDS.
Pravidla: CSV bez hlavičky a bez čárek v textech, body po 5 (celkem nejvýš 2000), ikony 512 × 512 bez průhlednosti."""
import io, os, re, zipfile
from PIL import Image, ImageDraw, ImageFilter
D = 'app/src/main/res/drawable-nodpi/'; OUT = 'design/google_achievementy'
# id: (obrázek, cíl, body, název cs, popis cs, název en, popis en) – názvy jsou jiné než vzhledy, popis = podmínka
A = {
    'win1':    ('card_back_frame', 1, 5, 'První krev', 'Vyhraj první hru', 'First Blood', 'Win your first game'),
    'onl1':    ('arena_banner_swords', 1, 10, 'Tváří v tvář', 'Vyhraj první online hru', 'Face to Face', 'Win your first online game'),
    'account': ('arena_banner_mag', 1, 5, 'Zapsáno temnotou', 'Propoj hru s účtem Google', 'Bound to Darkness', 'Link the game to your Google account'),
    'king':    ('arena_banner_goblins', 1, 15, 'Král je mrtev', 'Poraz krále goblinů v kampani', 'The King Is Dead', 'Defeat the Goblin King in the campaign'),
    'rogue1':  ('card_back_lucerna', 1, 20, 'Učeň podzemí', 'Dokonči Roguelike na obtížnost Učeň', 'Apprentice of the Depths', 'Complete Roguelike on Apprentice'),
    'win100':  ('arena_banner_kosti', 100, 30, 'Sto padlých věží', 'Vyhraj 100 her', 'A Hundred Fallen Towers', 'Win 100 games'),
    'win500':  ('card_back_kosti', 500, 60, 'Sběratel kostí', 'Vyhraj 500 her', 'Bone Collector', 'Win 500 games'),
    'win1000': ('castle_player_15', 1000, 100, 'Pán kostěného hradu', 'Vyhraj 1000 her', 'Lord of the Bone Castle', 'Win 1000 games'),
    'win2000': ('card_back_srdce', 2000, 150, 'Srdce válečníka', 'Vyhraj 2000 her', 'Heart of War', 'Win 2000 games'),
    'win5000': ('castle_player_36', 5000, 200, 'Krvavý vládce', 'Vyhraj 5000 her', 'Blood Sovereign', 'Win 5000 games'),
    'con100':  ('arena_banner_retezy', 100, 40, 'Mistr balíčku', 'Vyhraj 100 her v Constructed', 'Deck Master', 'Win 100 Constructed games'),
    'con1000': ('card_back_pecet', 1000, 120, 'Zpečetěno krví', 'Vyhraj 1000 her v Constructed', 'Sealed in Blood', 'Win 1000 Constructed games'),
    'sup100':  ('arena_banner_ruka', 100, 40, 'Pán náhody', 'Vyhraj 100 her v Super náhodném', 'Master of Chance', 'Win 100 Super Random games'),
    'sup1000': ('card_back_koruna', 1000, 120, 'Koruna chaosu', 'Vyhraj 1000 her v Super náhodném', 'Crown of Chaos', 'Win 1000 Super Random games'),
    'onl50':   ('arena_banner_kosa', 50, 40, 'Postrach arény', 'Vyhraj 50 online her', 'Terror of the Arena', 'Win 50 online games'),
    'onl250':  ('card_back_kosa', 250, 100, 'Kosa bere všechny', 'Vyhraj 250 online her', 'The Scythe Takes All', 'Win 250 online games'),
    'onl1000': ('castle_player_37', 1000, 180, 'Legenda arény', 'Vyhraj 1000 online her', 'Legend of the Arena', 'Win 1000 online games'),
    'rogue':   ('card_back_kostky', 1, 100, 'Vládce nočních můr', 'Dokonči Roguelike na obtížnost Noční můra', 'Ruler of Nightmares', 'Complete Roguelike on Nightmare'),
}
def ikona(jm):
    """Vzhled na temném poli se žárem za ním; důležité drží uprostřed, Google rohy ořezává do kruhu."""
    im = Image.open(D + jm + '.webp').convert('RGBA'); im = im.crop(im.getchannel('A').point(lambda v: 255 if v > 60 else 0).getbbox())
    o = Image.new('RGB', (512, 512), (20, 15, 17)); g = Image.new('L', (512, 512)); ImageDraw.Draw(g).ellipse((96, 96, 416, 416), fill=190)
    o.paste((150, 44, 22), (0, 0), g.filter(ImageFilter.GaussianBlur(62)))
    # v malém kolečku musí být vidět motiv: prapor a rub přes celou výšku, prapor posunutý na svůj znak
    v, stred = (660, .42) if 'banner' in jm else (600, .5) if 'card' in jm else (430, .5)
    im = im.resize((round(im.width * v / im.height), v), Image.LANCZOS); o.paste(im, ((512 - im.width) // 2, round(256 - v * stred)), im); return o
def main():
    kt = open('app/src/main/java/com/example/termiti/Challenges.kt', encoding='utf-8').read()
    hra = {m[0]: int(m[1] or 1) for m in re.findall(r'Challenge\("(\w+)",\s*ChallengeGoal\.\w+(?:, (\d+))?', kt)}
    assert hra == {k: v[1] for k, v in A.items()}, 'Výzvy ve hře a tady se liší'
    assert sum(v[2] for v in A.values()) <= 2000 and not any(',' in t for v in A.values() for t in v[3:])
    os.makedirs(OUT, exist_ok=True); ik = {k: ikona(v[0]) for k, v in A.items()}
    for jazyk, druhy, n, j in (('cs', 'en-US', 3, 5), ('en', 'cs-CZ', 5, 3)):
        with zipfile.ZipFile(f'{OUT}/achievementy_{jazyk}.zip', 'w', zipfile.ZIP_DEFLATED) as z:
            meta = ''.join(f'{v[n]},{v[n + 1]},{v[1] > 1},{v[1] if v[1] > 1 else ""},Revealed,{v[2]},{i}\n' for i, v in enumerate(A.values(), 1))
            z.writestr('AchievementsMetadata.csv', meta)
            z.writestr('AchievementsLocalizations.csv', ''.join(f'{v[n]},{v[j]},{v[j + 1]},{druhy}\n' for v in A.values()))
            z.writestr('AchievementsIconsMappings.csv', ''.join(f'{v[n]},{k}.png\n' for k, v in A.items()))
            for k, im in ik.items():
                b = io.BytesIO(); im.save(b, 'PNG', optimize=True); assert b.tell() < 1e6; z.writestr(f'{k}.png', b.getvalue())
    W = 200; p = Image.new('RGB', (W * 6, W * 3))
    for i, im in enumerate(ik.values()): p.paste(im.resize((W, W), Image.LANCZOS), (i % 6 * W, i // 6 * W))
    p.save(f'{OUT}/ikony.jpg', quality=90); print(len(A), 'achievementů,', sum(v[2] for v in A.values()), 'bodů')
main()
