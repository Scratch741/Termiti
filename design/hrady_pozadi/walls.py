import blend as B
from blend import *
G='C:/Users/Scratch/Pictures/Generated/ui/skiny/'
src=open('C:/Users/Scratch/AppData/Local/Temp/claude/ea80e39437178693/7e8d2c2c-c21f-4d7d-bd9a-3bfb49449285/scratchpad/blend.py',encoding='utf-8').read()
def gen(name,w,flip):
    im=Image.open(G+name+'.png').convert('RGBA'); im=im.crop(im.getchannel('A').point(lambda v:255*(v>40)).getbbox())
    im=im.resize((w,round(im.height*w/im.width)),Image.LANCZOS)
    a=np.array(im).astype(float); a[...,:3]=np.clip(a[...,:3]*1.35+8,0,255); im=Image.fromarray(a.astype('uint8'))
    return im.transpose(Image.FLIP_LEFT_RIGHT) if flip else im
def curved(bg,im,cx,base,seed):
    """zakřivená pata: stín i porost kopírují spodek sloupec po sloupci"""
    a=np.array(bg).astype(float); s=np.array(im).astype(float); h,w=s.shape[:2]; x0=int(cx-w/2); y0=int(base-h)
    al=s[...,3]/255; rgb=s[...,:3]
    amb=np.median(a[max(0,y0):base+40,max(0,x0):min(W,x0+w)].reshape(-1,3),0); tint=amb/amb.mean()
    warm=np.clip((rgb[...,:1]-rgb[...,2:3]-60)/60,0,1); g=rgb.mean(2,keepdims=True)
    t=rgb*(.62+.38*tint); t=t*.84+g*tint*.16; out=t*(1-warm)+rgb*warm
    bot=np.where(al.max(0)>.5,h-1-np.argmax(al[::-1]>.5,axis=0),0)
    k=np.arange(h)[:,None]; d=(bot[None,:]-k)/h
    out*=1-.4*np.clip(1-d/.22,0,1)[...,None]
    nx=noise(w,30,seed)*.6+noise(w,6,seed+1)*.4
    al2=al*np.clip((bot[None,:]-h*.055*nx-k)/3,0,1)
    # stín na zemi
    L=Image.new('L',(W,H)); al_i=Image.fromarray((al*255).astype('uint8')); L.paste(al_i,(x0,y0+14),al_i); L=np.array(L.filter(ImageFilter.GaussianBlur(14))).astype(float)/255*.75
    a=a*(1-L[...,None])
    X0,X1=max(0,x0),min(W,x0+w); reg=a[y0:y0+h,X0:X1]; A=al2[:,X0-x0:X1-x0,None]; reg[:]=reg*(1-A)+np.clip(out,0,255)[:,X0-x0:X1-x0]*A
    return Image.fromarray(np.clip(a,0,255).astype('uint8'))
def fin(b):
    a=np.array(b).astype(float); y=np.linspace(0,1,H)[:,None,None]; d=np.clip((.24-y)/.24,0,1)*.5+np.clip((y-.66)/.34,0,1)*.55
    return Image.fromarray((a*(1-d)).astype('uint8'))
def sc(bg,kind):
    if kind=='teď': return scene(bg,('castle_player_13','wall_player4'),('castle_player_14','wall_player7'),0)
    b=load_bg(bg)
    for m,(c,wl,st) in enumerate((('castle_player_13','wall_player4','kamen'),('castle_player_14','wall_player7','trn'))):
        X=lambda x:W-x if m else x
        cy=GY-34 if kind!='větší' else GY-10
        cxx=290 if kind=='oblouk' else 258
        b=place(b,sprite(c,430,bool(m)),X(cxx),cy,1,11+m*7,light=.25 if m else -.25)
        if kind=='větší': b=place(b,sprite(wl,225,bool(m)),X(505),GY+8,1,40+m,light=.25 if m else -.25)
        if kind=='oblouk': b=curved(b,gen('hradba_oblouk_'+st+'_v2',560,bool(m)),X(292),GY+44,50+m)
        if kind=='sikmo': b=curved(b,gen('hradba_sikmo_trn_v1' if m else 'hradba_sikmo_trn_v1',520,bool(m)),X(330),GY+60,60+m)
    return fin(b)
D='app/src/main/res/drawable/'
for n,f in (('zima','winter'),('savana','goblin')):
    P=D+f'castle_background_{f}.png'
    sheet([('1 teď',sc(P,'teď')),('2 větší a blíž k hradu',sc(P,'větší')),('3 oblouková hradba s bránou',sc(P,'oblouk')),('4 šikmá hradba s baštou',sc(P,'sikmo'))],f'design/hrady_pozadi/hradba_{n}.png')
