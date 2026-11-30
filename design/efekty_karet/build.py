# Sestaví ukazka.html (klikací ukázka efektů karet) z ukazka_zdroj.html a spritů.
import base64, io, json, os
M = os.path.dirname(os.path.abspath(__file__))
ND = os.path.join(M, '../../app/src/main/res/drawable-nodpi')
uri = lambda f: 'data:image/webp;base64,' + base64.b64encode(open(f, 'rb').read()).decode()
A = {f[3:-5]: uri(os.path.join(M, 'sprity', f)) for f in sorted(os.listdir(os.path.join(M, 'sprity'))) if f.startswith('fx_')}
for n in ('castle_player', 'castle_player_3', 'wall_player5', 'wall_player2'):
    for s in range(5):
        A[f'{n}_dmg{s}'] = uri(os.path.join(ND, f'{n}_dmg{s}.webp'))
s = io.open(os.path.join(M, 'ukazka_zdroj.html'), encoding='utf-8').read()
s = s.replace('/*ASSETS*/null', json.dumps(A)).replace('/*SPECS*/null', open(os.path.join(M, 'specs.json')).read())
io.open(os.path.join(M, 'ukazka.html'), 'w', encoding='utf-8').write(s)
print(len(s) // 1024, 'kB')
