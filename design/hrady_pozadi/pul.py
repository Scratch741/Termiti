s=open('walls.py',encoding='utf-8').read().split("D='app/src")[0]; exec(s)
def sp(bg,kind):
    b=load_bg(bg)
    for m,(c,st) in enumerate((('castle_player_13','kamen'),('castle_player_14','trn'))):
        X=lambda x:W-x if m else x
        b=place(b,sprite(c,430,bool(m)),X(232),GY-34,1,11+m*7,light=.25 if m else -.25)
        if kind=='o': b=curved(b,gen('hradba_oblouk_'+st+'_v2',560,bool(m)),X(292),GY+44,50+m)
        else:
            n={'a':('hradba_pula_kamen_v2','hradba_pula_trn_v2',455,338),'a2':('hradba_pula_kamen_v3','hradba_pula_trn_v3',380,395),'b':('hradba_pulb_kamen_v3','hradba_pulb_trn_v3',455,320)}[kind]
            b=curved(b,gen(n[m],n[2],bool(m)),X(n[3]),GY+(36 if kind!='a2' else 26),50+m)
    return fin(b)
D='app/src/main/res/drawable/'
for n,f in (('zima','winter'),('savana','goblin')):
    P=D+f'castle_background_{f}.png'
    sheet([('A půloblouk: brána + věž',sp(P,'a')),('B půloblouk menší, dál od hradu',sp(P,'a2')),('C půloblouk s baštou v ohybu',sp(P,'b')),('pro srovnání celý oblouk',sp(P,'o'))],f'design/hrady_pozadi/puloblouk_{n}.png')
