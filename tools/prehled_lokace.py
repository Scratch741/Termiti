"""Očíslovaný přehled jedné lokace kampaně k procházení: obrazy, texty, hlášky, mezihry.
  python tools/prehled_lokace.py gob → design/prehled/gob.html (obrázky uvnitř souboru)"""
import base64, glob, html, io, json, os, re, sys
from PIL import Image
P = sys.argv[1]; J = 'app/src/main/java/com/example/termiti/'
rd = lambda f: open(f, encoding='utf-8').read()
L = json.loads(rd('app/src/main/assets/lang/cs.json')); O = L['campaignOpponents']; Z = L['campaignInterludes']
SC, DATA, TALK = rd(J + 'CampaignScenes.kt'), rd(J + 'CampaignData.kt'), rd(J + 'BossTalk.kt')
CARD = {**L['cards']}; KARTA = dict(re.findall(r'"(\w+)" to "(\w+)"', TALK[TALK.index('BOSS_CARDS'):]))
def img(n, w):
    f = glob.glob(f'app/src/main/res/drawable*/{n}.webp')
    if not f: return f'<i>chybí {n}</i>'
    im = Image.open(f[0]).convert('RGB'); im.thumbnail((w, w)); b = io.BytesIO(); im.save(b, 'JPEG', quality=84)
    return f'<img src="data:image/jpeg;base64,{base64.b64encode(b.getvalue()).decode()}">'
arts = lambda s: re.findall(r'R\.drawable\.(\w+)', s or '')
t = lambda s: html.escape(s or '').replace('\n', '<br>')
def obrazy(n, a, texty, od=0):
    return '<div class=r>' + ''.join(f'<figure>{img(x, 620)}<figcaption><b>{n}{chr(97 + od + i)}</b> {t(texty[i]) if i < len(texty) and texty[i] else "<em>(bez textu)</em>"}</figcaption></figure>' for i, x in enumerate(a)) + '</div>'
ids = [i for i in re.findall(r'id = "(\w+)"', DATA) if i.startswith(P + '_')]
h, n = [], 0
lok = [l for l in re.split(r'(?=id = "loc_)', DATA) if ids[0] in l][0][6:].split('"')[0]
u = re.search(r'"%s" to Interlude\("(\w+)", "", listOf\((.*?)\)\)' % lok, SC)
if u: n += 1; h.append(f'<section class=m><h2>{n}. Úvod lokace: {t(Z[u[1]]["title"])}</h2>{obrazy(n, arts(u[2]), Z[u[1]]["scene"])}</section>')
for i in ids:
    n += 1; o = O[i]; b = re.search(r'id = "%s".*?cardArt = "(\w+)"' % i, DATA, re.S); m = re.search(r'"%s" to CampaignScene\(listOf\((.*?)\)(?:, end = listOf\((.*?)\))?\)' % i, SC)
    bg = re.search(r'"%s"[^\n]*-> R\.drawable\.(\w+)' % i, SC) or re.search(r'"%s" -> R\.drawable\.(\w+)' % P, SC)
    a, e = arts(m[1]), arts(m[2]); s = o.get('scene', []); q = o['lines']; r = 1 if len(q) > 5 else 0
    kn = CARD[KARTA[i]]['name']; tit = ['Na začátku', 'Když tě zasáhne', 'Když to schytá', 'Když umírá', f'Karta {kn}', 'Po povstání']
    h.append(f'<section><h2>{n}. {t(o["name"])} <small>{t(o["title"])}</small></h2>{obrazy(n, a, s)}<div class=k><div>{img(b[1], 260)}</div><div><p><b>Před bojem:</b> {t(o["before"])}</p><p><b>Po výhře:</b> {t(o["after"])}</p>'
             f'<ul>{"".join(f"<li><span>{t(tit[x])}:</span> {t(y)}</li>" for x, y in enumerate(q))}</ul></div><div>{img(bg[1], 420)}<small>bojiště</small></div></div>'
             + (obrazy(n, e, s[len(a) + r:], len(a)) if e else '') + '</section>')
    for k, art in re.findall(r'Interlude\("(\w+)",\s*"%s",\s*listOf\((.*?)\)\)' % i, SC):
        n += 1; h.append(f'<section class=m><h2>{n}. Mezihra: {t(Z[k]["title"])}</h2>{obrazy(n, arts(art), Z[k]["scene"])}</section>')
os.makedirs('design/prehled', exist_ok=True); f = f'design/prehled/{P}.html'
open(f, 'w', encoding='utf-8', newline='\n').write('''<!doctype html><meta charset=utf-8><title>Přehled lokace</title><style>
body{background:#14110f;color:#eadec8;font:16px/1.5 Georgia,serif;max-width:1180px;margin:0 auto;padding:20px}h2{color:#e8b964;border-bottom:1px solid #5a4326;padding-bottom:6px}h2 small{color:#a8937a;font-size:15px;font-style:italic}
section{margin:0 0 44px}.m{background:#1d1814;padding:6px 18px 14px;border:1px solid #3c2f20}img{width:100%;display:block}.r{display:flex;gap:14px;flex-wrap:wrap}figure{margin:0;flex:1 1 340px;max-width:620px}figcaption{padding:6px 2px}figcaption b{color:#e8b964}
.k{display:grid;grid-template-columns:190px 1fr 280px;gap:18px;margin:14px 0}ul{padding-left:18px;margin:8px 0}li span{color:#a8937a}p{margin:0 0 8px}@media(max-width:800px){.k{grid-template-columns:1fr}}</style>''' + ''.join(h))
print(f, n, round(os.path.getsize(f) / 1e6, 1), 'MB')
