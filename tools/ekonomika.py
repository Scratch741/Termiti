"""Ekonomika hry: kolik zlata a diamantů stojí vzhledy a schopnosti a kolik jich hráč dostane. Čte přímo zdrojové soubory.
Spuštění: python -X utf8 tools/ekonomika.py [zápasů denně] [podíl výher] [podíl splněných úkolů]"""
import re, sys
from collections import defaultdict
K = 'app/src/main/java/com/example/termiti/'
rd = lambda f: open(K + f, encoding='utf8').read()
her, vyhry, splni = [float(a) for a in sys.argv[1:4]] + [6, .55, .7][len(sys.argv) - 1:]

# ── Ceny vzhledů ──
ceny = defaultdict(lambda: [0, 0, 0])
t = re.sub(r'//.*', '', rd('Looks.kt')).split('LOOK_LOCKS: Map')[1].split('\n)')[0]
for druh, zlato, jen, obe in re.findall(r'(icon|castle|"card_back|"banner)[^,]*? to buy\((?:(\d+)|gems = (\d+))(?:, (\d+))?\)', t):
    c = ceny[druh.strip('"')]; c[0] += 1; c[1] += int(zlato or 0); c[2] += int(jen or obe or 0)
print('Vzhledy ke koupi:')
for d, (n, g, k) in ceny.items(): print(f'  {d:10} {n:3} ks  {g:6} zlata  {k:4} diamantů')
zl, di = sum(c[1] for c in ceny.values()), sum(c[2] for c in ceny.values())
schop = sum(map(int, re.findall(r'goldCost\s*=\s*(\d+)', rd('PassiveAbility.kt'))))
print(f'  celkem {zl} zlata, {di} diamantů; schopnosti {schop} zlata')

# ── Jednorázově: kampaň ──
kg = sum(map(int, re.findall(r'rewardGold = (\d+)', rd('CampaignData.kt')))); kd = sum(map(int, re.findall(r'rewardGems = (\d+)', rd('CampaignData.kt'))))
print(f'Kampaň jednou: {kg} zlata, {kd} diamantů')

# ── Denně: úkoly (skupina → druh → obtížnost, vše stejně pravděpodobné) ──
q = rd('DailyQuest.kt'); skup = dict(re.findall(r'(\w+)\s*\(QuestGroup\.(\w+)', q)); pool = defaultdict(list)
for d, cil, g, x, k in re.findall(r'quest\(QuestType\.(\w+),\s*(\d+),\s*(\d+),\s*(\d+)(?:,\s*gems = (\d+))?\)', q): pool[d].append((int(g), int(x), int(k or 0)))
den = [0, 0, 0]
for s in ('WIN', 'CARDS', 'DEED'):
    ds = [d for d in pool if skup[d] == s]
    for i in range(3): den[i] += sum(sum(o[i] for o in pool[d]) / len(pool[d]) for d in ds) / len(ds)
print(f'Tři úkoly denně: {den[0]:.0f} zlata, {den[1]:.0f} XP, {den[2]:.2f} diamantu')

def dni(podil, kampan):
    """Dny, než hráč vydělá diamanty na všechny vzhledy, a zlato, které za tu dobu získá."""
    lv, xp, g, k, d = 1, 0, kg * kampan, kd * kampan, 0
    while k < di and d < 3000:
        d += 1; xp += den[1] * podil + her * (25 * vyhry + 5 * (1 - vyhry)); g += den[0] * podil + her * (10 * vyhry + 2 * (1 - vyhry)); k += den[2] * podil
        while xp >= (need := 150 if lv <= 5 else 350 if lv <= 15 else 550 if lv <= 30 else 750):
            xp -= need; lv += 1; g += 50 + lv * 5; k += 3 * (lv % 5 == 0)
    return d, int(g), lv
for jm, p in (('splní vše', 1), (f'splní {splni:.0%}', splni)):
    for kamp in (1, 0):
        d, g, lv = dni(p, kamp); print(f'  {jm}, {"po dohrání kampaně" if kamp else "bez kampaně"}: všechny diamantové vzhledy za {d} dní (level {lv}, mezitím {g} zlata)')
