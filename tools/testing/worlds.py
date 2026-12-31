# worlds.py <worktree> : fresh s_* copies of every fixture world in run/saves
import sys,zipfile,shutil,os
w=sys.argv[1]; z=w+'/src/test/resources/fixtures/1.2.1/'; saves=w+'/run/saves/'
os.makedirs(saves,exist_ok=True)
def base(name):
    d=saves+name; shutil.rmtree(d,ignore_errors=True); t=saves+'_x'; shutil.rmtree(t,ignore_errors=True)
    zipfile.ZipFile(z+'base.zip').extractall(t); shutil.move(t+'/base',d); shutil.rmtree(t); return d
for n in ('base','resave','stack','screen','combat','convert','convertplay','convertold'): base('s_'+n)
for n in ('bad_values','broken_maps','dat_player','duplicate_ids','lost_stacks','missing_files','renamed_form'):
    d=base('s_'+n); shutil.rmtree(d+'/customnpcs'); t=saves+'_x'; zipfile.ZipFile(z+n+'.zip').extractall(t)
    src=[os.path.join(r,'customnpcs') for r,ds,_ in os.walk(t) if 'customnpcs' in ds][0]
    shutil.move(src,d+'/customnpcs'); shutil.rmtree(t)
