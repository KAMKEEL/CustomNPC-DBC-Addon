import sys,glob,os,re,xml.etree.ElementTree as X
o,w=sys.argv[1:3]
bad=0
for f in sorted(glob.glob(o+'/*.txt')):
    t=open(f,encoding='utf-8',errors='replace').read().splitlines()
    bad+=not t or t[-1]!='DONE  0 errors'
    print(os.path.basename(f),len(t),'lines',sum(l.startswith('OK') for l in t),'OK |',t[-1] if t else 'EMPTY'); [print('   ',l[:220]) for l in t if l.startswith('ERROR')]
r=[X.parse(f).getroot() for f in glob.glob(w+'/build/test-results/test/*.xml')+glob.glob(w+'/*/build/test-results/test/*.xml')]
print('unit',sum(int(x.get('tests')) for x in r),'failed',sum(int(x.get('failures'))+int(x.get('errors')) for x in r))
for n in ('single','server','join'):
    t=open(o+f'/{n}.log',encoding='utf-8',errors='replace').read()
    c={k:len(re.findall(k,t)) for k in ('NoClassDefFoundError','ClassNotFoundException','InvalidMixin','InjectionError','Mixing \\S+ from mixins.npcdbc','Exception in handlePacket','InvalidInjection')}
    print(n,c,re.findall('BUILD \\w+',t))
    bad+='BUILD SUCCESSFUL' not in t
bad+=len(glob.glob(o+'/*.txt'))<13 or any(int(x.get('failures'))+int(x.get('errors')) for x in r)
sys.exit(1 if bad else 0)
