# usage: compare.py <before> <after>   Real differences between two report folders, by name under build/test-reports or by path.
# Clock values may drift, but must have moved.
import sys,glob,os,re
R=os.path.join(os.path.dirname(os.path.abspath(__file__)),'..','..','build','test-reports')
a,b=(x if os.path.isdir(x) else os.path.join(R,x) for x in sys.argv[1:3])
NOISE=('      measuring a field','      world shown','      no answer to the login','      never joined, opening','      frames per second')
CLOCK=[(r'LIVE effects\.Effects\[\d+\]\.duration = (\d+)',35850,35999),(r'LIVE PlayerPersisted\.jrmcEnrgy = (\d+)',35000,40200),
(r'LIVE PlayerPersisted\.jrmcAlCntr = (\d+)',1,16),(r'LIVE PlayerPersisted\.addonFormLevel = ([\d.]+)f',10.5001,10.8),(r'LIVE DBCInfo\.DBCInfo\.FormMastery\[0\]\.Float = ([\d.]+)d',10.5001,10.8),
(r'LIVE PlayerPersisted\.jrmcFormMasteryRacial_Saiyan = "Base,([\d.]+)',0.0001,0.1)]
COMBAT=[(r'pitch=[\d.]+','pitch=*'),(r'(jrmcAttackTimer\b.*)',lambda m:re.sub(r'\d{6,}','*',m.group(1))),(r'(jrmcLastAttacker\b.*)',lambda m:re.sub(r';\d{6,}',';*',m.group(1)))]
def norm(p,bad,energy):
    if not os.path.exists(p): return None
    r=[]
    for l in open(p,encoding='utf-8',errors='replace'):
        if l.startswith(NOISE): continue
        l=re.sub(r'grew -?\d+ MB','grew',l.rstrip())
        if 'combat' in p:
            for k,v in COMBAT: l=re.sub(k,v,l)
        if 's_stack' in p: l=re.sub(r'(FormMastery\[[45]\]\.Float = |addonFormLevel = )(0\.0|0\.02004\d*)([df])$',r'\1<none or one tick>\3',l)
        for k,lo,hi in CLOCK:
            m=re.match(k,l)
            if m:
                if 'jrmcEnrgy' in k: energy.append(float(m.group(1)))
                if not lo<=float(m.group(1))<=hi: bad.append(os.path.basename(p)+' '+l[:160])
                l=l[:m.start(1)]+'<clock>'+l[m.end(1):]; break
        r.append(l)
    return r
n=0; names=sorted({os.path.basename(x) for d in(a,b) for x in glob.glob(d+'/*.txt')})
if not names or (not all('combat' in f for f in names) and len(names)<13): print('ONLY',len(names),'reports'); n+=1
out={a:([],[]),b:([],[])}
for f in names:
    x,y=norm(a+'/'+f,*out[a]),norm(b+'/'+f,*out[b])
    if x is None or y is None: print('MISSING',f,'before' if x is None else 'after'); n+=1; continue
    if not y or y[-1]!='DONE  0 errors': print('NOT DONE',f,y[-1:] ); n+=1
    if x!=y:
        n+=1; print('DIFF',f); sx,sy=set(x),set(y); [print('  -',l[:230]) for l in [l for l in x if l not in sy][:8]]; [print('  +',l[:230]) for l in [l for l in y if l not in sx][:8]]
        if sx==sy: print('  same lines, other order or count')
for d in(a,b):
    bad,en=out[d]
    if en and min(en)>=40200: print('ENERGY never moved in',d); n+=1
new=set(out[b][0])
if d==b and new: print('CLOCK out of range in after:'); [print('  ',l) for l in sorted(new)]; print('   (before had',len(out[a][0]),')')
if d==b and set(out[a][0])!=set(out[b][0]): print('OUT OF RANGE values changed'); n+=1
def counts(d):
    c={}
    for f in('single','server','join','combat'):
        p=f'{d}/{f}.log'
        if os.path.exists(p):
            t=open(p,encoding='utf-8',errors='replace').read()
            for k in('NoClassDefFoundError','ClassNotFoundException','NoSuchMethodError','NoSuchFieldError','InvalidMixin','InjectionError','InvalidInjection','Exception in handlePacket','Mixin apply failed','AbstractMethodError','VerifyError'): c[f,k]=t.count(k)
            c[f,'mixed']=len(set(re.findall(r'Mixing (\S+) from mixins\.npcdbc',t)))
    return c
ca,cb=counts(a),counts(b)
for k in sorted(set(ca)|set(cb)):
    if ca.get(k)!=cb.get(k): print('LOG',*k,ca.get(k),'->',cb.get(k)); n+=1
print('identical' if not n else f'{n} differences')
