# usage: obfgame.py <our release jar> <out name> <cnpc|nocnpc|clientcnpc|servercnpc|noaddon> [stay seconds]
# noaddon: the server has DBC but neither our mod nor Crystal's, and must turn the client away.
# The release jar in a real, obfuscated game: a server with the 1.2.1 base world, and a client that joins it.
# Run through release.sh, which makes the classpaths and checks the settings.
import sys,os,shutil,subprocess,time,glob,re
ROOT=os.path.abspath(os.path.join(os.path.dirname(os.path.abspath(__file__)),'..','..')).replace('\\','/')+'/'
jar,name,mode=sys.argv[1:4]; stay=int(sys.argv[4]) if len(sys.argv)>4 else 30
GH=os.environ.get('GRADLE_USER_HOME') or os.path.expanduser('~/.gradle')
J=os.environ['JAVA8']; CNPC=os.environ['CNPC_JAR']
OBF=ROOT+'build/test-reports/obf/'
D=OBF+'run-'+name; assert not os.path.exists(D),'choose a new name'
V=re.search(r'(?m)^crystalVersion\s*=\s*(\S+)',open(ROOT+'gradle.properties').read()).group(1)
mods=[jar]+[ROOT+'lib/'+x for x in('JRMCore-v1.3.51.jar','DragonBlockC-v1.4.85.jar','JBRA-Client-v1.6.52.jar','JFamilyC-v1.2.18.jar')]
mods+=open(OBF+'mods.txt').read().split('\n')
for g,a in(('com/crystalgraphics','crystalgraphics'),('com/crystalgraphics','crystalgraphics-joml'),('com/crystalgui','crystalgui')):
    mods.append(f'{GH}/crystal/{V}/maven/{g}/{a}/{V}/{a}-{V}.jar')
for s in('client','server'):
    os.makedirs(f'{D}/{s}/mods')
    plain=mode=='noaddon' and s=='server'
    for m in [m for m in mods if not(plain and(m==jar or '/crystal/' in m))]+([CNPC] if mode in('cnpc',s+'cnpc') else []):
        n=os.path.basename(m); shutil.copy(m,f'{D}/{s}/mods/'+('+'+n if 'unimixins' in n else n))
O='55aa1ede-1517-348f-a14e-160da783ec73'; N='92d74dda-76fe-332c-b669-d0daddfb7952'
subprocess.check_call([sys.executable,'-I',ROOT+'tools/testing/preparedserver.py',ROOT+'src/test/resources/fixtures/1.2.1/base.zip',D+'/server',O,N],stdout=subprocess.DEVNULL)
os.rename(D+'/server/world',D+'/server/w'); os.rename(D+'/server/w/base',D+'/server/world')
for p in glob.glob(D+'/server/world/customnpcs/playerdata/*.json'):
    t=open(p,encoding='utf-8').read().replace(O,N); open(p,'w',encoding='utf-8',newline='').write(t)
shutil.copy(ROOT+'run/server/eula.txt',D+'/server')
open(D+'/server/server.properties','w').write('online-mode=false\nserver-port=25588\nserver-ip=127.0.0.1\nlevel-name=world\nmax-tick-time=-1\n')
cp=lambda s:os.pathsep.join(open(f'{OBF}cp-{s}.txt').read().split('\n'))
q=['-Dnpcdbc.testrun='+ROOT,'-Dfml.ignoreInvalidMinecraftCertificates=true','-Dfml.queryResult=confirm','-Dmixin.debug.verbose=true']
sl,cl=open(D+'/server.log','w'),open(D+'/client.log','w')
def wait(f,pat,t,*ps):
    e=time.time()+t
    while time.time()<e:
        if re.search(pat,open(f,errors='replace').read()): return True
        if any(p.poll() is not None for p in ps): return False
        time.sleep(1)
    return False
srv=subprocess.Popen([J,'-Xmx2G',*q,'-cp',cp('Server'),'cpw.mods.fml.relauncher.ServerLaunchWrapper','nogui'],cwd=D+'/server',stdin=subprocess.PIPE,stdout=sl,stderr=subprocess.STDOUT); cli=None
try:
    print('server started',wait(D+'/server.log',r'Done \(',180,srv))
    if srv.poll() is None:
        cli=subprocess.Popen([J,'-Xmx3G',*q,'-Djava.library.path='+ROOT+'run/natives/lwjgl2','-cp',cp('Client'),'net.minecraft.launchwrapper.Launch','--tweakClass','cpw.mods.fml.common.launcher.FMLTweaker','--version','1.7.10','--username','FixturePlayer','--accessToken','0','--userProperties','{}','--assetIndex','1.7.10','--assetsDir',GH+'/caches/retro_futura_gradle/assets','--gameDir',D+'/client','--server','127.0.0.1','--port','25588'],cwd=D+'/client',stdout=cl,stderr=subprocess.STDOUT)
        if mode=='noaddon':
            print('client refused',wait(D+'/client.log',r'Rejecting connection SERVER: .*npcdbc',300,cli,srv)); time.sleep(stay)
        else:
            print('client joined',wait(D+'/server.log','FixturePlayer joined the game',300,cli,srv)); time.sleep(stay)
        print('client alive',cli.poll() is None,'server alive',srv.poll() is None,'left early','FixturePlayer left the game' in open(D+'/server.log',errors='replace').read())
finally:
    if cli and cli.poll() is None: cli.kill(); cli.wait(); time.sleep(3)
    if srv.poll() is None:
        try: srv.communicate(b'stop\n',timeout=60)
        except Exception: srv.kill()
print('server exit',srv.poll())
for f in('server','client'):
    if not os.path.exists(f'{D}/{f}.log'): continue
    t=open(f'{D}/{f}.log',errors='replace').read()
    print(f,{k:len(re.findall(k,t)) for k in('NoClassDefFoundError','ClassNotFoundException','NoSuchMethodError','NoSuchFieldError','AbstractMethodError','InvalidMixin','InjectionError','InvalidInjection','Mixin apply failed','Exception in','Reference map','DecoderException','NullPointerException','Abstract packet is null')},'mixed',len(set(re.findall(r'Mixing (\S+) from mixins\.npcdbc',t))),'crash reports',len(glob.glob(f'{D}/{f}/crash-reports/*')))
