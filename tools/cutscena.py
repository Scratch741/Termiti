"""Co je cutscéna číslo N z ladicího přehrávače (Profil → Debug). Pořadí jako allCutscenes v CutsceneDebug.kt.
  python -X utf8 tools/cutscena.py 57 58a    (bez čísel vypíše vše; 58a, 58b = text na desce před bojem a po něm)"""
import re, json, sys
K = 'app/src/main/java/com/example/termiti/'; r = lambda f: open(K + f, encoding='utf8').read(); T = r('CampaignScenes.kt'); C = r('CampaignData.kt')
L = json.load(open('app/src/main/assets/lang/cs.json', encoding='utf8')); D = lambda x: re.findall(r'drawable\.(\w+)', x or '')
S = {m[1]: D(m[2]) for m in re.finditer(r'"(\w+)" to CampaignScene\((.*)\)', T)}; E = {m[1]: D(m[2]) for m in re.finditer(r'"(\w+)" to CampaignScene\(.*?end = listOf\((.*?)\)', T)}
R = {m[1]: m[2] for m in re.finditer(r'"(\w+)" to BossRise\(R\.drawable\.(\w+)', T)}
I = [(m[1], m[2], D(m[3])) for m in re.finditer(r'^    Interlude\("(\w+)",\s*"(\w+)",\s*listOf\((.*)\)\)', T, re.M)]; U = {m[1]: (m[2], D(m[3])) for m in re.finditer(r'"(loc_\w+)" to Interlude\("(\w+)", "", listOf\((.*)\)\)', T)}
out = []
def pribeh(i, a, t=None):
    t = t or L['campaignInterludes'][i]['scene']; assert len(a) == len(t), (i, len(a), len(t)); out.extend((f'{i} {n + 1}/{len(a)}', x, t[n]) for n, x in enumerate(a))
for i in re.findall(r'\bid = "(\w+)"', C[C.index('val locations: List'):]):
    if i in U: pribeh(*U[i])
    if i.startswith('loc_'): continue
    e = E.get(i, []); s = S.get(i, []); a = s[:len(s) - len(e)] + ([R[i]] if i in R else []) + e; t = L['campaignOpponents'].get(i, {}).get('scene', [])
    o = L['campaignOpponents'].get(i, {}); k = len(s) - len(e); deska = lambda co, kdy: out.append((f'{i} {kdy}', None, o[co])) if (o.get(co) or '').strip() else None
    if not k: deska('before', 'před bojem')
    for n, x in enumerate(a):
        out.append((f'{i} {n + 1}/{len(a)}', x, t[n] if n < len(t) else ''))
        if n + 1 == k: deska('before', 'před bojem')
    deska('after', 'po boji')
    for j, po, b in I:
        if po == i: pribeh(j, b)
    if i == 'sin_rahovarth': pribeh('epilog', D(re.search(r'fun epiloguePages.*?\n\)', r('CampaignStory.kt'), re.S)[0]) + ['menu'], [L['strings'][f'campaignEpilogue{n}'] for n in ('1', '2', '3', '4', '4b', '5')])
PRIDANE = {'pribeh_znameni', 'mezihra_tarkan_hodiny', 'mezihra_brana_stavba'}   # stejně jako ADDED v CutsceneDebug.kt
C2 = {}; n = p = 0; minuly = None   # číslo → stránka; desky mají číslo předchozího obrazu a písmeno
for z in out:
    if z[1] and z[1] not in PRIDANE and z[1] != minuly: n += 1; p = 0; C2[str(n)] = z
    else: C2[f'{n}{"abcdef"[p]}'] = (z[0], z[1] or 'deska', z[2]); p += 1
    minuly = z[1]   # stejný obraz na další straně (jen jiný text) se čísluje písmenem
if __name__ == '__main__':
    for c in sys.argv[1:] or C2: print(c, *C2[c], sep=' | ')
    print('celkem', n, 'obrazů,', len(C2) - n, 'desek')
