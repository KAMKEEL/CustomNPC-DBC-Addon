import os, sys, zipfile, shutil
sys.path.insert(0, os.path.dirname(__file__)); import nbt
saves, out, reports = sys.argv[1:]
base = os.path.join(saves, 'npcdbc_1_2_1'); os.makedirs(out, exist_ok=True)
def add(z, root, rel, prefix):
    p = os.path.join(root, rel)
    if os.path.isfile(p): fs = [p]
    else: fs = sorted(os.path.join(d, f) for d, _, n in os.walk(p) for f in n)
    for f in fs: z.writestr(zipfile.ZipInfo(prefix + '/' + os.path.relpath(f, root).replace('\\', '/'), (2026, 1, 1, 0, 0, 0)), open(f, 'rb').read(), zipfile.ZIP_DEFLATED)
regions = []
for f in os.listdir(os.path.join(base, 'region')):
    k = set(); nbt.keys(nbt.region(os.path.join(base, 'region', f)), k)
    if k & {'DBCDisplay', 'Items', 'RPGCore'}: regions.append('region/' + f)
print('regions kept', regions)
with zipfile.ZipFile(os.path.join(out, 'base.zip'), 'w') as z:
    for r in ['level.dat', 'customnpcs', 'playerdata'] + regions: add(z, base, r, 'base')
for d in sorted(os.listdir(saves)):
    if d.startswith('fx_'):
        with zipfile.ZipFile(os.path.join(out, d[3:] + '.zip'), 'w') as z: add(z, os.path.join(saves, d), 'customnpcs', d[3:])
shutil.copy(os.path.join(reports, 'npcdbc_1_2_1-create.txt'), os.path.join(out, 'base-report.txt'))
for f in sorted(os.listdir(out)): print(f, os.path.getsize(os.path.join(out, f)))
