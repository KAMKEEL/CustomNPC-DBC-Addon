"""Builds damaged copies of the base world. usage: variants.py <saves dir> <base>"""
import os, re, shutil, sys

saves, base = sys.argv[1:]
src = os.path.join(saves, base)


def variant(name):
    dst = os.path.join(saves, 'fx_' + name)
    if os.path.exists(dst):
        shutil.rmtree(dst)
    shutil.copytree(src, dst)
    return os.path.join(dst, 'customnpcs')


def read(p):
    return open(p, encoding='utf-8').read()


def write(p, t):
    open(p, 'w', encoding='utf-8', newline='\n').write(t)


def sub(p, pattern, repl):
    t, n = re.subn(pattern, repl, read(p), count=1)
    assert n == 1, (p, pattern)
    write(p, t)


j = os.path.join

pd = j(src, 'customnpcs', 'playerdata')
dat = [f for f in os.listdir(pd) if f.endswith('.dat')]
if dat:
    shutil.move(j(pd, dat[0]), j(saves, '..', 'player-' + dat[0]))
dat = [f for f in os.listdir(j(saves, '..')) if f.startswith('player-')][0]

d = variant('dat_player')
for f in os.listdir(j(d, 'playerdata')):
    os.remove(j(d, 'playerdata', f))
shutil.copy(j(saves, '..', dat), j(d, 'playerdata', dat[len('player-'):]))

d = variant('missing_files')
os.remove(j(d, 'customforms', 'fx_parent.json'))
os.remove(j(d, 'customauras', 'fx_secondary.json'))
os.remove(j(d, 'customoutlines', 'fx_outlines', 'fx_full.json'))

d = variant('duplicate_ids')
shutil.copy(j(d, 'customforms', 'fx_default.json'), j(d, 'customforms', 'fx_copy.json'))
shutil.copy(j(d, 'customforms', 'fx_default.json'), j(d, 'customforms', 'fx_forms', 'fx_copy_in_category.json'))
shutil.copy(j(d, 'customauras', 'fx_default.json'), j(d, 'customauras', 'fx_copy.json'))

d = variant('renamed_form')
os.rename(j(d, 'customforms', 'fx_a_target.json'), j(d, 'customforms', 'fx_b_target.json'))

d = variant('broken_maps')
for name in ('customforms', 'customauras', 'customoutlines', 'customskills'):
    p = j(d, name + '.dat')
    b = open(p, 'rb').read()
    open(p, 'wb').write(b[:len(b) // 2])

d = variant('bad_values')
sub(j(d, 'customforms', 'fx_forms', 'fx_full.json'), r'"colorType": *\d+', '"colorType": 99')
sub(j(d, 'customforms', 'fx_child.json'), r'"formSize": *[\d.]+f?', '"formSize": NaNf')

# What 1.2.1 writes after loading and saving the base once
d = variant('lost_stacks')
f = j(d, 'customforms', 'fx_forms', 'fx_full.json')
write(f, re.sub(r'"toFormID": 6', '"toFormID": -1', read(f)))
sub(j(d, 'customforms', 'fx_stacker.json'), r'"fromFormID": 6', '"fromFormID": -1')

d = variant('missing_skill')
os.remove(j(d, 'customskills', 'fx_full.json'))
print(sorted(x for x in os.listdir(saves) if x.startswith('fx_')))
