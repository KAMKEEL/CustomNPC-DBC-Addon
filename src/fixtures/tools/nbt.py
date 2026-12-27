import gzip, zlib, struct, sys, os, re, json
class R:
    def __init__(s,b): s.b=b; s.p=0
    def u(s,f):
        v=struct.unpack_from('>'+f,s.b,s.p)[0]; s.p+=struct.calcsize('>'+f); return v
    def st(s):
        n=s.u('H'); v=s.b[s.p:s.p+n].decode('utf-8','replace'); s.p+=n; return v
    def pay(s,t):
        if t==1: return s.u('b')
        if t==2: return s.u('h')
        if t==3: return s.u('i')
        if t==4: return s.u('q')
        if t==5: return round(s.u('f'),6)
        if t==6: return s.u('d')
        if t==7: n=s.u('i'); return [s.u('b') for _ in range(n)]
        if t==8: return s.st()
        if t==9:
            k=s.u('b'); n=s.u('i'); return [s.pay(k) for _ in range(n)]
        if t==10:
            d={}
            while True:
                k=s.u('b')
                if k==0: return d
                n=s.st(); d[n]=s.pay(k)
        if t==11: n=s.u('i'); return [s.u('i') for _ in range(n)]
        raise ValueError(t)
def parse(b):
    r=R(b); t=r.u('b'); r.st(); return r.pay(t)
def region(p):
    b=open(p,'rb').read(); out=[]
    for i in range(1024):
        o=struct.unpack_from('>I',b,i*4)[0]>>8 if len(b)>=8192 else 0
        if o:
            n,c=struct.unpack_from('>IB',b,o*4096); out.append(parse(zlib.decompress(b[o*4096+5:o*4096+4+n])))
    return out
def load(p):
    if p.endswith('.mca'): return region(p)
    b=open(p,'rb').read()
    if p.endswith(('.dat','.dat_old')):
        return parse(gzip.decompress(b) if b[:2]==b'\x1f\x8b' else b)
    return None
def keys(o,acc):
    if isinstance(o,dict):
        for k,v in o.items(): acc.add(k); keys(v,acc)
    elif isinstance(o,list):
        for v in o:
            if isinstance(v,(dict,list)): keys(v,acc)
def worldkeys(w):
    acc=set()
    for d,_,fs in os.walk(w):
        for f in fs:
            p=os.path.join(d,f)
            if f.endswith('.json'): acc|=set(re.findall(r'"([^"\n]+)"\s*:',open(p,encoding='utf-8').read()))
            else:
                try: o=load(p)
                except Exception as e: print('unreadable',p,e); continue
                keys(o,acc)
    return acc
if __name__=='__main__':
    acc=worldkeys(sys.argv[1]); miss={}
    for root in sys.argv[2:]:
        for d,_,fs in os.walk(root):
            for f in fs:
                if not f.endswith('.java'): continue
                t=open(os.path.join(d,f),encoding='utf-8').read()
                for m in re.finditer(r'^(?!\s*//).*\.set(?:Integer|String|Float|Boolean|Tag|Byte|Double|ByteArray|IntArray|Long|Short)\(\s*"([^"]+)"\s*,',t,re.M):
                    if m[1] not in acc: miss.setdefault(f,set()).add(m[1])
    print(len(acc),'distinct keys in world')
    for f in sorted(miss): print(f,sorted(miss[f]))
