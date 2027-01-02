# Z her s náhodnou výměnou (vymena_data.js) spočítá, kolik šance na výhru přidá karta v ruce na začátku.
# python -X utf8 vymena_uc.py <karty.json> <vystup.json> <data...>
# Nechat/vrátit se losovalo, takže (nechal − ½) nezávisí na síle balíčku. Vrácená karta = náhodná karta ze zbytku balíčku.
import sys,json,numpy as np
from collections import Counter
karty=json.load(open(sys.argv[1],encoding='utf-8'));out=sys.argv[2];ids=sorted(karty);ix={c:i for i,c in enumerate(ids)};N=len(ids)
RES=['MAGIC','ATTACK','STONES','CHAOS']
def skup(c):   # společné vlastnosti: karta s málo daty se drží svých příbuzných
    k=karty[c];v=np.zeros(20);co=k['c'] or 0;v[min(co,9)]=1;v[10]=k['k'];v[11]=1 if k['m'] else 0;v[12]=(1 if k['m'] else 0)*co;v[13+RES.index(k['t'])]=1 if k['t'] in RES else 0
    f=' '.join(k['f']);v[17]='Attack' in f;v[18]='Castle' in f and 'Attack' not in f;v[19]='Draw' in f or 'AddResource' in f;return v
G=np.array([skup(c) for c in ids]);KO=['dvojice','stejny dul','dalsi doly','zacina*cena','ostatni cena*cena'];NK=len(KO)
def kon(h,i,prvni):
    c=h[i][0];k=karty[c];o=[x[0] for j,x in enumerate(h) if j!=i];m=set(k['m']);co=(k['c'] or 0)
    return [1 if c in o else 0,1 if any(m&set(karty[x]['m']) for x in o) else 0,sum(1 for x in o if karty[x]['m']) if m else 0,prvni*(co-3)/3,(sum((karty[x]['c'] or 0) for x in o)/len(o)-3)*(co-3)/9]
D=[g for f in sys.argv[3:] for g in json.load(open(f))];rng=np.random.default_rng(1);rng.shuffle(D);n=len(D)
X=np.zeros((n,N+NK),np.float32);y=np.zeros(n,np.float32);cnt=Counter()
for r,g in enumerate(D):
    y[r]=g['w']-.5
    for s,z in((1,g['a']),(-1,g['b'])):
        h,d,p=z;w=s/len(d);q=0
        for i,(c,k) in enumerate(h):
            e=s*(k-.5);q+=k-.5;cnt[c]+=1;X[r,ix[c]]+=e;X[r,N:]+=e*np.array(kon(h,i,p))
        for c in d:X[r,ix[c]]-=w*q
y-=y.mean()
def fit(X,y,la,lb=300.):   # v = G·g + u, u tažené k nule
    Z=np.hstack([X[:,:N]@G,X[:,:N],X[:,N:]]).astype(np.float64);reg=np.r_[np.full(20,20.),np.full(N,la),np.full(NK,lb)]
    b=np.linalg.solve(Z.T@Z+np.diag(reg),Z.T@y);return np.r_[G@b[:20]+b[20:20+N],b[20+N:]]
best=None
for la in(300,1000,3000,10000,30000):
    e=0
    for f in range(5):
        t=np.arange(n)%5==f;b=fit(X[~t],y[~t],la);e+=((y[t]-X[t]@b)**2).sum()
    r2=1-e/(y**2).sum();print('hladkost',la,'R2 %.5f'%r2)
    if best is None or r2>best[0]:best=(r2,la)
b=fit(X,y,best[1]);h1=fit(X[::2],y[::2],best[1]);h2=fit(X[1::2],y[1::2],best[1]);m=[i for i in range(N) if cnt[ids[i]]>50]
print('her',n,'shoda polovin r=%.2f'%np.corrcoef(h1[m],h2[m])[0,1],'| souvislosti',dict(zip(KO,(b[N:]*100).round(2))))
o=sorted(m,key=lambda i:-b[i]);f=lambda i:'%+.1f %s (%s%s%s)'%(b[i]*100,karty[ids[i]]['n'],karty[ids[i]]['c'],karty[ids[i]]['t'][0],' důl' if karty[ids[i]]['m'] else '')
print('NECHAT:',', '.join(map(f,o[:25])));print('VRÁTIT:',', '.join(map(f,o[-25:])))
print('doly:',', '.join(f(i) for i in o if karty[ids[i]]['m']))
json.dump({'karty':{ids[i]:round(float(b[i])*100,2) for i in range(N)},'kon':[round(float(x)*100,2) for x in b[N:]]},open(out,'w'))
