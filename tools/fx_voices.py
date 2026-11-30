import zipfile,glob,io,sys,wave
sys.path.insert(0,'C:/Users/Scratch/Pictures/Generated/zvuky/knihovny/_postup')
import numpy as np,soundfile as sf
from audio import read_wav,resample,loudness_max,events
L='C:/Users/Scratch/Pictures/Generated/zvuky/knihovny/'
for z in glob.glob('C:/Users/Scratch/Downloads/Sonniss*2026*1of5.zip'):
    Z=zipfile.ZipFile(z)
    for n in Z.namelist():
        if 'Male Adventurer, Active Yell 19' in n: open('snd/yell.wav','wb').write(Z.read(n))
        if 'Ai yah' in n: open('snd/aiyah.wav','wb').write(Z.read(n))
SR=44100
def get(p,t=0,ln=2,rate=1,db=0):
    a,sr=read_wav(p,60); m=resample(a[int(t*sr):int((t+ln)*sr)],int(sr*rate),SR).mean(1)
    on=np.nonzero(abs(m)>abs(m).max()*.06)[0][0]; m=m[max(0,on-100):]; return m/abs(m).max()*10**(db/20)
def fin(name,layers,ln,lufs=-12.5,fadein=.002):
    o=np.zeros((int(ln*SR),2))
    for m,off,pan in layers:
        i=int(off*SR); k=min(len(m),len(o)-i); o[i:i+k,0]+=m[:k]*(1-max(0,pan)); o[i:i+k,1]+=m[:k]*(1+min(0,pan))
    g=10**((lufs-loudness_max(o,SR))/20); g=min(g,10**(5/20)/abs(o).max()); o*=g; c=10**(-1/20);k=c*.6;h=abs(o)>k; o[h]=np.sign(o[h])*(k+(c-k)*np.tanh((abs(o[h])-k)/(c-k)))
    f=int(.2*SR); o[-f:]*=(.5+.5*np.cos(np.linspace(0,np.pi,f)))[:,None]; q=int(fadein*SR); o[:q]*=np.linspace(0,1,q)[:,None]
    w=wave.open('C:/Users/Scratch/AndroidStudioProjects/Termiti/app/src/main/res/raw/'+name+'.wav','wb'); w.setnchannels(2);w.setsampwidth(2);w.setframerate(SR);w.writeframes((o*32767).astype('<i2').tobytes());w.close()
    m=o.mean(1); n=441; e=np.sqrt((m[:len(m)//n*n].reshape(-1,n)**2).mean(1)); e/=e.max(); print(name,len(m)/SR,'pk',e.argmax()*.01,''.join(' .:-=+*#%@'[min(9,int(e[i:i+5].max()*9.99))] for i in range(0,len(e),5)),round(loudness_max(o,SR),1))
def info(p):
    a,sr=read_wav(p); print(p,len(a)/sr,[(round(s,2),round(e,2),round(q)) for s,e,q in events(a,sr)])
info('snd/yell.wav'); info('snd/aiyah.wav')
y='snd/yell.wav'
# pokřik: víc mužů najednou + roh + dupnutí
v=[(get(y,0,2,r,db),off,pan) for r,db,off,pan in [(.84,0,.06,0),(.78,-3,.1,-.5),(.9,-3,.08,.5),(.72,-6,.14,.2),(.96,-7,.12,-.3),(.8,-8,.2,.4)]]
v+=[(get(L+'g097.wav',.2,1.5,1,-9),0,0),(get(L+'g031.wav',0,.9,1,-8),.04,0)]
fin('valecny_pokrik',v,1.4)
# prokletí: šepot, který sílí, pak dutá rána a zlověstné vytí
w=get(L+'g297.wav',.1,1.2,.8); n=len(w); w=w*np.linspace(.35,1,n)
h=get(L+'g297.wav',.1,1.0,.62,-5); 
fin('prokleti',[(w,0,-.5),(h[::-1],.05,.5),(get(L+'g031.wav',0,1.0,.8,0),.75,0),(get(L+'g331.wav',0,1.5,.62,-4),.75,0),(get(L+'g257.wav',4.3,1.5,.9,-8),0,0)],1.8)
# krysy: pískot + cupitání
sq=L+'g301.wav'; info(sq); info(L+'g192.wav')
rng=np.random.default_rng(3); lay=[]
for i in range(9): lay.append((get(sq,0,.5,float(rng.uniform(.8,1.5)),float(rng.uniform(-9,-2)))[:int(.25*SR)],float(.05+i*.11+rng.uniform(0,.05)),float(rng.uniform(-.7,.7))))
for i in range(22): 
    t=get(L+'g216.wav',.01+[0,.61,1.29,1.95][i%4],.12,float(rng.uniform(1.6,2.2)),-9); lay.append((t,i*.05,float(rng.uniform(-.6,.6))))
fin('fxs_krysy',lay,1.4,-15)
