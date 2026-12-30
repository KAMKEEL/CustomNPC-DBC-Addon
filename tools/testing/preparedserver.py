import sys,zipfile,os,shutil
z,d,old,new=sys.argv[1:5]
w=os.path.join(d,'world'); assert not os.path.exists(w),'world exists'
with zipfile.ZipFile(z) as f: names=f.namelist(); f.extractall(w)
# player files move to the UUID an offline-mode server gives this name
for r,_,fs in os.walk(w):
    for n in fs:
        if old in n: os.rename(os.path.join(r,n),os.path.join(r,n.replace(old,new))); print('renamed',os.path.relpath(os.path.join(r,n),w))
print(sorted({n.split('/')[0] for n in names}))
