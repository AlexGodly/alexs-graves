import sys, os
sys.path.insert(0, os.path.dirname(__file__))
import models, styles, corpses, coffins
AX = {'n': 2, 's': 2, 'e': 0, 'w': 0, 'u': 1, 'd': 1}
def flats(m):
    out = []
    for el in m.elements:
        if len(el['faces']) != 1: continue
        f = next(iter(el['faces'])); ax = AX[f]
        if abs(el['from'][ax] - el['to'][ax]) > 1e-6: continue
        o = [i for i in range(3) if i != ax]
        out.append((f, round(el['from'][ax], 1), el.get('rot'), (el['from'][o[0]], el['to'][o[0]], el['from'][o[1]], el['to'][o[1]]), el['faces'][f][0]))
    return out
def check(cat, key, m):
    fl = flats(m); bad = []
    for i in range(len(fl)):
        for j in range(i + 1, len(fl)):
            a, b = fl[i], fl[j]
            if a[0] != b[0] or abs(a[1] - b[1]) > 0.06 or a[2] != b[2]: continue
            r1, r2 = a[3], b[3]
            ox = min(r1[1], r2[1]) - max(r1[0], r2[0]); oy = min(r1[3], r2[3]) - max(r1[2], r2[2])
            if ox > 0.2 and oy > 0.2: bad.append((a[4], b[4]))
    if bad: print(f'{cat}:{key}: {bad[:3]}')
    return len(bad)
n = 0
for s in styles.STYLES:
    m = models.Model(); s['build'](m); m.finalize(); n += check('grave', s['key'], m)
for s in corpses.CORPSES:
    m = models.Model(); s['build'](m); m.finalize(); n += check('corpse', s['key'], m)
for s in coffins.COFFINS:
    m = models.Model(); s['build'](m, False); m.finalize(); n += check('coffin', s['key'], m)
print('overlapping decals:', n)
