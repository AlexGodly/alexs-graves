"""Finds faces whose texture is stretched or squashed (UV size differs from the face size)."""
import sys, os
sys.path.insert(0, os.path.dirname(__file__))
import models, styles, corpses, coffins
OK_STRETCH = {'ag:blood', 'ag:blood_pool', 'ag:blood_drip', 'ag:crack', 'ag:sheet', 'iron_bars', 'cobweb', 'pink_petals', 'chain'}
def dims(f, a, b):
    dx, dy, dz = b[0]-a[0], b[1]-a[1], b[2]-a[2]
    return {'n': (dx, dy), 's': (dx, dy), 'e': (dz, dy), 'w': (dz, dy), 'u': (dx, dz), 'd': (dx, dz)}[f]
def check(cat, key, m):
    bad = []
    for el in m.elements:
        a, b = el['from'], el['to']
        for f, (t, uv) in el['faces'].items():
            fw, fh = dims(f, a, b)
            uw, uh = abs(uv[2]-uv[0]), abs(uv[3]-uv[1])
            if t in OK_STRETCH:
                continue
            for fd, ud in ((fw, uw), (fh, uh)):
                if fd >= 1 and (ud / fd > 1.5 or ud / fd < 0.67):
                    bad.append((t, f, round(fd, 1), round(ud, 1)))
                    break
    if bad:
        print(f'{cat}:{key}: ' + '; '.join(f'{t} {f} face {fd} uv {ud}' for t, f, fd, ud in bad[:4]) + (f' (+{len(bad)-4})' if len(bad) > 4 else ''))
    return len(bad)
n = 0
for s in styles.STYLES:
    m = models.Model(); s['build'](m); m.finalize(); n += check('grave', s['key'], m)
for s in corpses.CORPSES:
    m = models.Model(); s['build'](m); m.finalize(); n += check('corpse', s['key'], m)
for s in coffins.COFFINS:
    for o in (False, True):
        m = models.Model(); s['build'](m, o); m.finalize(); n += check('coffin' + ('_open' if o else ''), s['key'], m)
print('total stretched faces:', n)
