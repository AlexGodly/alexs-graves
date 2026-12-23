"""Writes every grave style into the mod: block models, block states, item models, recipes, loot tables,
language names and the GraveStyles.java table.
Needs the vanilla textures (the vanilla-tex workflow puts them on the vanilla-tex branch):
VANILLA_TEXTURES=<that checkout>/assets/minecraft/textures python3 tools/generate.py"""
import json, math, os, shutil, sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import models, styles, textures, corpses, coffins, decor, icons

ROOT = models.ROOT
RES = os.path.join(ROOT, 'common', 'assets')
A = os.path.join(RES, 'assets', 'alexs_graves')
D = os.path.join(RES, 'data')
JAVA = os.path.join(ROOT, 'common', 'v121', 'com', 'alexgodly', 'graves', 'GraveStyles.java')
ROT = {'north': 0, 'east': 90, 'south': 180, 'west': 270}
THEMES = ['overworld', 'nether', 'end', 'aether', 'bloody', 'horror', 'spooky', 'simple']
# Built-in resource pack with the classic flat models (the mod's "3D models" setting switches it on when turned off).
FLAT = os.path.join(RES, 'resourcepacks', 'classic_flat')
# Files that replace the normal ones on Minecraft 26.x (see tools/data26.py).
R26 = os.path.join(os.path.dirname(RES), 'res26')


def write_model(cat, name, m, json_model=None):
    """Writes a block model in its 3D form; when that differs, the flat original goes into the classic flat pack."""
    models.fix_flicker(m)
    e, changed = models.extrude_model(m)
    models.fix_flicker(e)
    for el in e.elements:
        assert all(-16 <= a <= 32 for a in el['from'] + el['to']), (name, el['from'], el['to'])
    write(os.path.join(A, 'models', 'block', cat, name + '.json'), e.to_json())
    if changed:
        write(os.path.join(FLAT, 'assets', 'alexs_graves', 'models', 'block', cat, name + '.json'), m.to_json())


def write_text(path, text):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        f.write(text)


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump(obj, f, indent=1)
        f.write('\n')


def skin_pose(k):
    if 'pile' in k or k in ('player_skeleton', 'lying_prisoner_skeleton'):
        return 0
    if k == 'wither_prisoner_skeleton':
        return 4
    if k in ('prisoner_skeleton', 'sitting_player_skeleton'):
        return 2
    if 'hanged' in k:
        return 4
    if 'chained' in k:
        return 5
    if 'slumped' in k:
        return 6
    if 'hanging' in k:
        return 3
    if 'sitting' in k or 'caged' in k or k == 'prisoner_corpse' or k == 'rotting_prisoner':
        return 2
    if 'face_down' in k:
        return 1
    return 0


SKIN_POSES = ['lying', 'face_down', 'sitting', 'hanging', 'hanged', 'chained', 'slumped', 'standing']
# Looks of the full-size player corpses (SkinCorpseBlock.LOOKS has the names, in this order).
SKIN_LOOKS = ['fresh', 'pale', 'rotting', 'bloody', 'burnt', 'frozen', 'drowned', 'skeleton', 'wither_skeleton', 'prisoner',
              'rotting_prisoner', 'knight']


def skin_look(k):
    if 'wither' in k and 'skeleton' in k:
        return 8
    if 'skeleton' in k:
        return 7
    if 'prisoner' in k or 'caged' in k:
        return 10 if 'rotting' in k else 9
    for word, look in (('rotting', 2), ('burnt', 4), ('frozen', 5), ('drowned', 6), ('knight', 11), ('peaceful', 1),
                       ('bloody', 3), ('headless', 3), ('armless', 3), ('legless', 3)):
        if word in k:
            return look
    return 0


def skin_hide(k):
    """Body parts the full-size corpse is missing: 1 head, 2 right arm, 4 left arm, 8 both legs."""
    return (1 if 'headless' in k else 0) | (6 if 'armless' in k else 0) | (8 if 'legless' in k else 0)
SKIN_NAMES = ['Lying', 'Face Down', 'Sitting', 'Hanging', 'Hanged', 'Chained', 'Slumped', 'Standing']
SKIN_RECIPES = [('leather', 'stick'), ('leather', 'string'), ('leather', 'oak_planks'), ('leather', 'chain'), ('leather', 'lead'),
                ('leather', 'stone_bricks'), ('leather', 'cobblestone'), ('leather', 'oak_fence')]


def head_spot(m):
    """Lowest free place in front for the owner's head (4px cube)."""
    best = None
    for z in (3.5, 2.5, 5, 2, 7):
        for x in (8, 5, 11, 3.5, 12.5, 2.5, 13.5):
            y = 0.0
            for _ in range(20):
                moved = False
                for el in m.elements:
                    pts = m.corners(el)
                    ex1, ex2 = min(p[0] for p in pts), max(p[0] for p in pts)
                    ey1, ey2 = min(p[1] for p in pts), max(p[1] for p in pts)
                    ez1, ez2 = min(p[2] for p in pts), max(p[2] for p in pts)
                    if any(abs(el['from'][i] - el['to'][i]) < 1e-6 for i in range(3)):
                        continue  # flat things (plants, carvings, blood) don't block the head
                    if ex2 <= x - 2 or ex1 >= x + 2 or ez2 <= z - 2 or ez1 >= z + 2:
                        continue
                    if ey1 < y + 4 and ey2 > y + 0.01:
                        y = ey2
                        moved = True
                if not moved:
                    break
            cand = (round(y, 2), abs(x - 8) + abs(z - 3.5), x, z)
            if best is None or cand < best:
                best = cand
    return best[2], best[0], best[3]


def _rot(v, r):
    """Minecraft's item rotation: Z first, then Y, then X (JOML rotationXYZ)."""
    x, y, z = v
    rx, ry, rz = (math.radians(a) for a in r)
    x, y = x * math.cos(rz) - y * math.sin(rz), x * math.sin(rz) + y * math.cos(rz)
    x, z = x * math.cos(ry) + z * math.sin(ry), -x * math.sin(ry) + z * math.cos(ry)
    y, z = y * math.cos(rx) - z * math.sin(rx), y * math.sin(rx) + z * math.cos(rx)
    return x, y, z


def _fit(m, rot, target, cap, base=(0, 0, 0)):
    """A display transform that turns the model by rot and sizes it to fill `target` pixels, centred."""
    pts = []
    for el in m.elements:
        a, b = el['from'], el['to']
        for x in (a[0], b[0]):
            for y in (a[1], b[1]):
                for z in (a[2], b[2]):
                    pts.append(_rot((x - 8, y - 8, z - 8), rot))
    if not pts:
        return {'rotation': list(rot), 'translation': list(base), 'scale': [cap] * 3}
    xs, ys = [p[0] for p in pts], [p[1] for p in pts]
    w, h = max(xs) - min(xs), max(ys) - min(ys)
    s = min(cap, target / max(w, h, 1))
    cx, cy = (max(xs) + min(xs)) / 2, (max(ys) + min(ys)) / 2
    t = [round(base[0] - cx * s, 2), round(base[1] - cy * s, 2), round(base[2], 2)]
    t = [max(-80, min(80, v)) for v in t]
    return {'rotation': list(rot), 'translation': t, 'scale': [round(s, 3)] * 3}


def display(m, lying=False):
    """Inventory, hand, ground and item frame views that show the whole model big and centred."""
    gui = (55, 225, 0) if lying else (25, 205, 0)
    return {
        'gui': _fit(m, gui, 15, 0.9),
        'ground': _fit(m, (0, 0, 0), 7, 0.5, (0, 3, 0)),
        'fixed': _fit(m, (0, 180, 0), 13, 0.9),
        'thirdperson_righthand': _fit(m, (75, 45, 0), 9, 0.6, (0, 2.5, 0)),
        'thirdperson_lefthand': _fit(m, (75, 45, 0), 9, 0.6, (0, 2.5, 0)),
        'firstperson_righthand': _fit(m, (0, 45, 0), 11, 0.7),
        'firstperson_lefthand': _fit(m, (0, 225, 0), 11, 0.7)}


def text_plate(m):
    """Where text can be written on a grave: the biggest clear front (north) face, avoiding carvings.
    Returns (x1, y1, x2, y2, z, light) in pixels, light = 1 when the stone is dark and needs light text, or None."""
    solids = [e for e in m.elements if 'rot' not in e and 'n' in e['faces'] and all(e['to'][i] - e['from'][i] > 0.01 for i in range(3))]
    best = None
    for el in solids:
        x1, y1, z1 = el['from']
        x2, y2, z2 = el['to']
        w, h = x2 - x1, y2 - y1
        if w < 5 or h < 5 or y1 > 5 or z2 - z1 > 6 or w / h > 4 or h / w > 4:
            continue  # only upright, slab-like stones near the ground
        hidden = 0.0
        for o in solids:
            if o is el or o['to'][2] > z1 + 0.01 or o['to'][2] < z1 - 8:
                continue
            ox = max(0, min(x2, o['to'][0]) - max(x1, o['from'][0]))
            oy = max(0, min(y2, o['to'][1]) - max(y1, o['from'][1]))
            hidden += ox * oy
        if hidden > 0.3 * w * h:
            continue
        cand = (w * h, -z1, el)
        if best is None or cand[:2] > best[:2]:
            best = cand
    if best is None or best[0] < 20:
        return None
    el = best[2]
    x1, y1, z1 = el['from']
    x2, y2 = el['to'][0], el['to'][1]
    taken = []
    for d in m.elements:
        if abs(d['from'][2] - d['to'][2]) < 1e-6 and 'n' in d['faces'] and z1 - 0.7 <= d['from'][2] <= z1 + 0.01:
            if d['to'][0] > x1 + 0.5 and d['from'][0] < x2 - 0.5:
                taken.append((d['from'][1], d['to'][1]))
    lo, hi = y1 + 0.5, y2 - 0.5
    gaps, cur = [], lo
    for a, b in sorted(taken):
        if a > cur:
            gaps.append((cur, min(a, hi)))
        cur = max(cur, b)
    if cur < hi:
        gaps.append((cur, hi))
    gaps = [g for g in gaps if g[1] - g[0] >= 3]
    gy1, gy2 = max(gaps, key=lambda g: g[1] - g[0]) if gaps else (lo, hi)
    tex = el['faces']['n'][0]
    light = 0
    try:
        from PIL import Image
        im = Image.open(models.tex_file(tex)).convert('RGB').crop((0, 0, 16, 16))
        px = [im.getpixel((x, y)) for y in range(16) for x in range(16)]
        lum = sum(0.299 * r + 0.587 * g + 0.114 * b for r, g, b in px) / len(px) / 255
        light = 1 if lum < 0.38 else 0
    except Exception:
        pass
    return (round(x1 + 0.5, 2), round(gy1, 2), round(x2 - 0.5, 2), round(gy2, 2), round(z1, 3), light)


def main():
    textures.main()
    # clean old generated files
    for p in (os.path.join(A, 'models', 'block'), os.path.join(A, 'models', 'item'), os.path.join(A, 'blockstates')):
        if os.path.isdir(p):
            for f in os.listdir(p):
                fp = os.path.join(p, f)
                if os.path.isdir(fp):
                    shutil.rmtree(fp)
                elif f not in ('sealed_grave.json', 'random_grave.json', 'random_corpse.json', 'skin_corpse.json', 'random_coffin.json', 'random_decor.json'):
                    os.remove(fp)
    for p in (os.path.join(D, 'alexs_graves', 'recipe'), os.path.join(D, 'alexs_graves', 'loot_table'), FLAT, os.path.join(R26, 'assets')):
        shutil.rmtree(p, ignore_errors=True)
    write(os.path.join(FLAT, 'pack.mcmeta'), {'pack': {'pack_format': 34, 'description': "Alex's Graves: classic flat models (faster)"}})

    lang = json.load(open(os.path.join(A, 'lang', 'en_us.json')))
    lang = {k: v for k, v in lang.items() if not k.startswith('block.alexs_graves.') or k == 'block.alexs_graves.grave'}
    grave_variants = {}
    seen_recipes = {}
    keys = []
    rows_by = {'grave': [], 'corpse': []}
    for cat, lst in (('grave', styles.STYLES), ('corpse', corpses.CORPSES)):
      rows = rows_by[cat]
      for i, s in enumerate(lst):
          k = s['key']
          assert k not in keys, k
          keys.append(k)
          assert s['theme'] in THEMES, s['theme']
          m = models.Model()
          s['build'](m)
          m.finalize()
          for el in m.elements:
              for a in el['from'] + el['to']:
                  assert -16 <= a <= 32, (k, a)
              if 'rot' in el:
                  assert el['rot'][1] in (0, 22.5, -22.5, 45, -45), (k, el['rot'])
              for f, (t, uv) in el['faces'].items():
                  assert os.path.exists(models.tex_file(t)) or not os.path.isdir(models.VANILLA) and 'alexs_graves:' not in models.tex_id(t), (k, t)
                  assert all(0 <= v <= 16 for v in uv), (k, t, uv)
          write_model(cat, k, m)
          if cat == 'corpse':
              variants = {}
              for size, scale in (('small', 0.7), ('normal', 1.0), ('large', 1.3)):
                  name = k if size == 'normal' else k + '_' + size
                  if size != 'normal':
                      sm = m.scaled(scale)
                      for el in sm.to_json()['elements']:
                          assert all(-16 <= a <= 32 for a in el['from'] + el['to']), (name, el['from'], el['to'])
                      write_model(cat, name, sm)
                  for f, r in ROT.items():
                      variants['facing=%s,size=%s' % (f, size)] = dict({'model': 'alexs_graves:block/corpse/' + name}, **({'y': r} if r else {}))
              write(os.path.join(A, 'blockstates', k + '.json'), {'variants': variants})
          else:
              write(os.path.join(A, 'blockstates', k + '.json'), {'variants': {
                  'facing=' + f: dict({'model': 'alexs_graves:block/%s/' % cat + k}, **({'y': r} if r else {})) for f, r in ROT.items()}})
          bb = m.bounds()
          write(os.path.join(A, 'models', 'item', k + '.json'), {'parent': 'alexs_graves:block/%s/' % cat + k,
                                                                'display': display(m, lying=cat == 'corpse' and bb[4] - bb[1] <= 14)})
          for f, r in ROT.items():
              if cat != 'grave':
                  break
              grave_variants['facing=%s,style=%d' % (f, i)] = dict({'model': 'alexs_graves:block/%s/' % cat + k}, **({'y': r} if r else {}))
          lang['block.alexs_graves.' + k] = s['name']
          # recipe
          pattern, ing = s['recipe']
          assert len(pattern) == 3 and all(len(r) == 3 for r in pattern), k
          assert set(''.join(pattern)) - {' '} <= set(ing), (k, 'pattern uses a key with no item')
          assert any('bone' in v or 'skull' in v for v in ing.values()), k
          sig = json.dumps([pattern, sorted(ing.items())])
          canon = tuple(''.join(ing.get(c, '_') + '|' for c in row) for row in pattern)
          mirror = tuple(''.join(ing.get(c, '_') + '|' for c in row[::-1]) for row in pattern)
          assert canon not in seen_recipes and mirror not in seen_recipes, (k, seen_recipes.get(canon), seen_recipes.get(mirror))
          seen_recipes[canon] = k
          write(os.path.join(D, 'alexs_graves', 'recipe', k + '.json'), {
              'type': 'minecraft:crafting_shaped', 'category': 'building', 'group': 'alexs_graves_' + cat,
              'pattern': pattern, 'key': {c: {'item': v} for c, v in ing.items()},
              'result': {'id': 'alexs_graves:' + k, 'count': 1}})
          write(os.path.join(D, 'alexs_graves', 'loot_table', 'blocks', k + '.json'), {
              'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{'type': 'minecraft:item', 'name': 'alexs_graves:' + k}],
                                                    'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
          b = m.bounds()
          x1, y1, z1 = max(0, b[0]), max(0, b[1]), max(0, b[2])
          x2, y2, z2 = min(16, b[3]), min(16, max(b[4], 2)), min(16, b[5])
          hx, hy, hz = s['head'] if isinstance(s['head'], tuple) else (head_spot(m) if cat == 'grave' else (8, 0, 8))
          rows.append(dict(k=k, name=s['name'], theme=THEMES.index(s['theme']), light=s['light'], gore=s['gore'], flies=s.get('flies', False),
                           head=(hx, hy, hz), label=round(max(1.0, b[4] / 16 + 0.3), 2), text=text_plate(m) if cat == 'grave' else None,
                           shape=[round(v, 2) for v in (x1, 0, z1, x2, y2, z2)]))
    write(os.path.join(A, 'blockstates', 'grave.json'), {'variants': grave_variants})
    crows = []
    for i, s in enumerate(coffins.COFFINS):
        k = s['key']
        assert k not in keys, k
        keys.append(k)
        variants = {}
        for open_ in (False, True):
            m = models.Model()
            s['build'](m, open_)
            m.finalize()
            for el in m.elements:
                for a in el['from'] + el['to']:
                    assert -16 <= a <= 32, (k, a)
                if 'rot' in el:
                    assert el['rot'][1] in (0, 22.5, -22.5, 45, -45), (k, el['rot'])
                for f, (t, uv) in el['faces'].items():
                    assert os.path.exists(models.tex_file(t)) or not os.path.isdir(models.VANILLA) and 'alexs_graves:' not in models.tex_id(t), (k, t)
            name = k + ('_open' if open_ else '')
            if s.get('material'):
                main_t = models.tex_id(coffins.MAT_MAIN[s['material']])
                trim_t = models.tex_id(coffins.MAT_TRIM[s['material']])
                models.fix_flicker(m)
                lines = []
                for el in m.elements:
                    rot = el.get('rot')
                    for f, (t, uv) in el['faces'].items():
                        ti = models.tex_id(t)
                        role = 'M' if ti == main_t else 'T' if ti == trim_t else ti
                        vals = list(el['from']) + list(el['to']) + ['dunswe'.index(f)] + list(uv) + [role]
                        vals += [rot[0], rot[1]] + list(rot[2]) if rot else ['-', 0, 0, 0, 0]
                        lines.append(' '.join(('%g' % round(v, 4)) if isinstance(v, (int, float)) else v for v in vals))
                write_text(os.path.join(A, 'geo', name + '.txt'), '\n'.join(lines) + '\n')
                write(os.path.join(A, 'models', 'block', 'coffin', name + '.json'), {'textures': {'particle': main_t}})
                e26, _ = models.extrude_model(m)
                models.fix_flicker(e26)
                write(os.path.join(R26, 'assets', 'alexs_graves', 'models', 'block', 'coffin', name + '.json'), e26.to_json())
            else:
                write_model('coffin', name, m)
            for f, r in ROT.items():
                variants['facing=%s,open=%s' % (f, 'true' if open_ else 'false')] = dict({'model': 'alexs_graves:block/coffin/' + name}, **({'y': r} if r else {}))
            if not open_:
                closed = m
                b = m.bounds()
                sleep = getattr(m, 'coffin_kind', 0) if s['size'] in ('normal', 'large', 'vintage') else 0
                sleep = 0 if sleep == 3 else sleep
        write(os.path.join(A, 'blockstates', k + '.json'), {'variants': variants})
        write(os.path.join(A, 'models', 'item', k + '.json'), {'parent': 'minecraft:builtin/entity' if s.get('material') else 'alexs_graves:block/coffin/' + k,
                                                              **({'gui_light': 'side', 'textures': {'particle': models.tex_id(coffins.MAT_MAIN[s['material']])}} if s.get('material') else {}),
                                                              'display': display(closed)})
        if s.get('material'):
            write(os.path.join(R26, 'assets', 'alexs_graves', 'models', 'item', k + '.json'),
                  {'parent': 'alexs_graves:block/coffin/' + k, 'display': display(closed)})
        if s.get('material'):
            lang['block.alexs_graves.' + k] = s['name'] + ' (Any Wood or Stone)'
            lang['block.alexs_graves.' + k + '.of'] = '%s ' + s['name']
            write(os.path.join(D, 'alexs_graves', 'loot_table', 'blocks', k + '.json'), {
                'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{'type': 'minecraft:item', 'name': 'alexs_graves:' + k,
                    'functions': [{'function': 'minecraft:copy_components', 'source': 'block_entity', 'include': ['minecraft:custom_data']}]}],
                    'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
            x1, z1 = max(0, b[0]), max(0, b[2])
            x2, y2, z2 = min(16, b[3]), min(16, max(b[4], 2)), min(16, b[5])
            crows.append(dict(k=k, name=s['name'], theme=THEMES.index(s['theme']), light=0, gore=0, rows=s['rows'],
                              shape=[round(v, 2) for v in (x1, 0, z1, x2, y2, z2)], material=1 if s['material'] == 'wood' else 2, core=s['core'], sleep=sleep))
            continue
        lang['block.alexs_graves.' + k] = s['name']
        pattern, ing = s['recipe']
        assert set(''.join(pattern)) - {' '} <= set(ing), (k, 'pattern uses a key with no item')
        canon = tuple(''.join(ing.get(c, '_') + '|' for c in row) for row in pattern)
        mirror = tuple(''.join(ing.get(c, '_') + '|' for c in row[::-1]) for row in pattern)
        assert canon not in seen_recipes and mirror not in seen_recipes, (k, seen_recipes.get(canon), seen_recipes.get(mirror))
        seen_recipes[canon] = k
        write(os.path.join(D, 'alexs_graves', 'recipe', k + '.json'), {
            'type': 'minecraft:crafting_shaped', 'category': 'building', 'group': 'alexs_graves_coffin',
            'pattern': pattern, 'key': {c: {'item': v} for c, v in ing.items()},
            'result': {'id': 'alexs_graves:' + k, 'count': 1}})
        write(os.path.join(D, 'alexs_graves', 'loot_table', 'blocks', k + '.json'), {
            'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{'type': 'minecraft:item', 'name': 'alexs_graves:' + k}],
                                                  'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
        x1, z1 = max(0, b[0]), max(0, b[2])
        x2, y2, z2 = min(16, b[3]), min(16, max(b[4], 2)), min(16, b[5])
        crows.append(dict(k=k, name=s['name'], theme=THEMES.index(s['theme']), light=s['light'], gore=s['gore'], rows=s['rows'],
                          shape=[round(v, 2) for v in (x1, 0, z1, x2, y2, z2)], sleep=sleep))
    # ---------------------------------------------------------------- decorations
    known = set(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'known_vanilla.txt')).read().split())
    drows = []
    for s in decor.DECOR:
        k = s['key']
        assert k not in keys, k
        keys.append(k)
        assert s['theme'] in THEMES, s['theme']
        m = models.Model()
        s['build'](m)
        m.finalize()
        for el in m.elements:
            for a in el['from'] + el['to']:
                assert -16 <= a <= 32, (k, a)
            if 'rot' in el:
                assert el['rot'][1] in (0, 22.5, -22.5, 45, -45), (k, el['rot'])
            for f, (t, uv) in el['faces'].items():
                ti = models.tex_id(t)
                if ti.startswith('minecraft:block/'):
                    assert ti[16:] in known, (k, 'texture not known to work in game', ti)
                else:
                    assert os.path.exists(models.tex_file(t)), (k, t)
        write_model('decor', k, m)
        write(os.path.join(A, 'blockstates', k + '.json'), {'variants': {
            'facing=' + f: dict({'model': 'alexs_graves:block/decor/' + k}, **({'y': r} if r else {})) for f, r in ROT.items()}})
        b = m.bounds()
        write(os.path.join(A, 'models', 'item', k + '.json'), {'parent': 'alexs_graves:block/decor/' + k, 'display': display(m)})
        lang['block.alexs_graves.' + k] = s['name']
        pattern, ing = s['recipe']
        assert len(pattern) == 3 and all(len(r) == 3 for r in pattern), k
        assert set(''.join(pattern)) - {' '} <= set(ing), (k, 'pattern uses a key with no item')
        canon = tuple(''.join(ing.get(c, '_') + '|' for c in row) for row in pattern)
        mirror = tuple(''.join(ing.get(c, '_') + '|' for c in row[::-1]) for row in pattern)
        assert canon not in seen_recipes and mirror not in seen_recipes, (k, seen_recipes.get(canon), seen_recipes.get(mirror))
        seen_recipes[canon] = k
        write(os.path.join(D, 'alexs_graves', 'recipe', k + '.json'), {
            'type': 'minecraft:crafting_shaped', 'category': 'building', 'group': 'alexs_graves_decor',
            'pattern': pattern, 'key': {c: {'item': v} for c, v in ing.items()},
            'result': {'id': 'alexs_graves:' + k, 'count': 1}})
        write(os.path.join(D, 'alexs_graves', 'loot_table', 'blocks', k + '.json'), {
            'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{'type': 'minecraft:item', 'name': 'alexs_graves:' + k}],
                                                  'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
        x1, z1 = max(0, b[0]), max(0, b[2])
        x2, y2, z2 = min(16, b[3]), min(16, max(b[4], 2)), min(16, b[5])
        drows.append(dict(k=k, name=s['name'], theme=THEMES.index(s['theme']), light=s['light'], gore=s['gore'], solid=s['solid'],
                          shape=[round(v, 2) for v in (x1, 0, z1, x2, y2, z2)]))
    lang['itemGroup.alexs_graves.decor'] = "Alex's Graves: Graveyard Decor"
    lang['item.alexs_graves.random_decor'] = 'Random Decoration'
    write(os.path.join(D, 'alexs_graves', 'recipe', 'material_coffin.json'), {'type': 'alexs_graves:material_coffin', 'category': 'misc'})
    lang['tooltip.alexs_graves.material'] = 'Made of %s'
    lang['tooltip.alexs_graves.material_recipe'] = 'Craft with 8 of any wood or stone block around a %s'
    lang['itemGroup.alexs_graves.coffins'] = "Alex's Graves: Coffins & Urns"
    lang['item.alexs_graves.random_coffin'] = 'Random Coffin'
    for i, pose in enumerate(SKIN_POSES):
        sm = models.Model()
        if pose == 'hanging':
            sm.box(0, 30, 6.5, 16, 32, 9.5, 'dark_oak_log')
            for x in (3, 13):
                styles.chain(sm, x, 8, 26, 30)
        elif pose == 'hanged':
            sm.box(0, 30, 6.5, 16, 32, 9.5, 'dark_oak_log')
            sm.box(7.5, 26, 7.5, 8.5, 30, 8.5, 'ag:rope')
        elif pose == 'chained':
            pass
            for x in (-3.5, 19.5):
                sm.box(x - 1.5, 24.5, 14.5, x + 1.5, 27.5, 15.5, 'ag:shackle')
        elif pose == 'slumped':
            pass
        mj = sm.to_json() if sm.elements else {'parent': 'minecraft:block/block', 'textures': {'particle': 'alexs_graves:block/skin_tan'}, 'elements': []}
        f1, f2 = SKIN_RECIPES[i]
        for who, k in (('Steve', 'skin_corpse_' + pose), ('Alex', 'alex_corpse_' + pose)):
            if sm.elements:
                write_model('corpse', k, sm)
            else:
                write(os.path.join(A, 'models', 'block', 'corpse', k + '.json'), mj)
            write(os.path.join(A, 'blockstates', k + '.json'), {'variants': {
                'facing=' + f: dict({'model': 'alexs_graves:block/corpse/' + k}, **({'y': r} if r else {})) for f, r in ROT.items()}})
            im = corpses.skin_item_model(pose, who == 'Alex')
            im.finalize()
            write_model('corpse', k + '_item', im)
            write(os.path.join(A, 'models', 'item', k + '.json'), {'parent': 'alexs_graves:block/corpse/' + k + '_item',
                                                                    'display': display(im, lying=pose in ('lying', 'face_down'))})
            lang['block.alexs_graves.' + k] = '%s Corpse (%s)' % (who, SKIN_NAMES[i])
            write(os.path.join(D, 'alexs_graves', 'loot_table', 'blocks', k + '.json'), {
                'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{'type': 'minecraft:item', 'name': 'alexs_graves:' + k,
                    'functions': [{'function': 'minecraft:copy_components', 'source': 'block_entity', 'include': ['minecraft:profile']}]}],
                    'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
            keys.append(k)
        # Steve: armor stand, bone and two materials. Alex: a Steve corpse with orange dye, and back with light blue dye.
        write(os.path.join(D, 'alexs_graves', 'recipe', 'skin_corpse_' + pose + '.json'), {
            'type': 'minecraft:crafting_shaped', 'category': 'building', 'group': 'alexs_graves_skin_corpse',
            'pattern': [' A ', 'FBF', ' G '], 'key': {'A': {'item': 'minecraft:armor_stand'}, 'F': {'item': 'minecraft:' + f1},
                                                    'B': {'item': 'minecraft:bone'}, 'G': {'item': 'minecraft:' + f2}},
            'result': {'id': 'alexs_graves:skin_corpse_' + pose, 'count': 1}})
        write(os.path.join(D, 'alexs_graves', 'recipe', 'alex_corpse_' + pose + '.json'), {
            'type': 'minecraft:crafting_shapeless', 'category': 'building', 'group': 'alexs_graves_alex_corpse',
            'ingredients': [{'item': 'alexs_graves:skin_corpse_' + pose}, {'item': 'minecraft:orange_dye'}],
            'result': {'id': 'alexs_graves:alex_corpse_' + pose, 'count': 1}})
        write(os.path.join(D, 'alexs_graves', 'recipe', 'skin_corpse_' + pose + '_from_alex.json'), {
            'type': 'minecraft:crafting_shapeless', 'category': 'building', 'group': 'alexs_graves_skin_corpse',
            'ingredients': [{'item': 'alexs_graves:alex_corpse_' + pose}, {'item': 'minecraft:light_blue_dye'}],
            'result': {'id': 'alexs_graves:skin_corpse_' + pose, 'count': 1}})
    # Corpses drawn with the real vanilla mob models. Recipe: the Steve corpse of that pose plus something from the mob.
    MOBS = [('skeleton', 'Skeleton', 'arrow'), ('stray', 'Stray', 'snowball'), ('wither_skeleton', 'Wither Skeleton', 'coal'),
            ('bogged', 'Bogged', 'brown_mushroom'), ('zombie', 'Zombie', 'rotten_flesh'), ('husk', 'Husk', 'sand'),
            ('drowned', 'Drowned', 'kelp'), ('zombie_villager', 'Zombie Villager', 'emerald')]
    for mob, mname, extra in MOBS:
        for i, pose in enumerate(SKIN_POSES):
            k = '%s_corpse_%s' % (mob, pose)
            write(os.path.join(A, 'models', 'block', 'corpse', k + '.json'),
                  {'parent': 'minecraft:block/block', 'textures': {'particle': 'minecraft:block/bone_block_side' if 'skeleton' in mob or mob in ('stray', 'bogged')
                                                                    else 'alexs_graves:block/zombie_skin'}, 'elements': []})
            write(os.path.join(A, 'blockstates', k + '.json'), {'variants': {
                'facing=' + f: dict({'model': 'alexs_graves:block/corpse/' + k}, **({'y': r} if r else {})) for f, r in ROT.items()}})
            im = corpses.skin_item_model(pose, False)
            if mob == 'wither_skeleton':
                im = im.scaled(1.2)
            fig = corpses.mob_item_model(pose, mob)
            fig.finalize()
            e26, _ = models.extrude_model(fig)
            models.fix_flicker(e26)
            write(os.path.join(R26, 'assets', 'alexs_graves', 'models', 'block', 'corpse', k + '_item.json'), e26.to_json())
            write(os.path.join(R26, 'assets', 'alexs_graves', 'models', 'item', k + '.json'),
                  {'parent': 'alexs_graves:block/corpse/' + k + '_item', 'display': display(fig, lying=pose in ('lying', 'face_down'))})
            write(os.path.join(A, 'models', 'item', k + '.json'), {'parent': 'minecraft:builtin/entity', 'gui_light': 'front',
                                                                    'textures': {'particle': 'minecraft:block/bone_block_side'},
                                                                    'display': display(im, lying=pose in ('lying', 'face_down'))})
            lang['block.alexs_graves.' + k] = '%s Corpse (%s)' % (mname, SKIN_NAMES[i])
            write(os.path.join(D, 'alexs_graves', 'loot_table', 'blocks', k + '.json'), {
                'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{'type': 'minecraft:item', 'name': 'alexs_graves:' + k}],
                    'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
            write(os.path.join(D, 'alexs_graves', 'recipe', k + '.json'), {
                'type': 'minecraft:crafting_shapeless', 'category': 'building', 'group': 'alexs_graves_mob_corpse',
                'ingredients': [{'item': 'alexs_graves:skin_corpse_' + pose}, {'item': 'minecraft:' + extra}],
                'result': {'id': 'alexs_graves:' + k, 'count': 1}})
            keys.append(k)
    # Baby versions: any Steve, Alex or baby-capable mob corpse with an egg.
    baby_keys = ['skin_corpse_' + p for p in SKIN_POSES] + ['alex_corpse_' + p for p in SKIN_POSES] + \
                ['%s_corpse_%s' % (mob, p) for mob, _, _ in MOBS[4:] for p in SKIN_POSES]
    for k in baby_keys:
        write(os.path.join(D, 'alexs_graves', 'recipe', k + '_baby.json'), {
            'type': 'minecraft:crafting_shapeless', 'category': 'building', 'group': 'alexs_graves_baby_corpse',
            'ingredients': [{'item': 'alexs_graves:' + k}, {'item': 'minecraft:egg'}],
            'result': {'id': 'alexs_graves:' + k, 'count': 1, 'components': {
                'minecraft:block_state': {'baby': 'true'},
                'minecraft:item_name': json.dumps(['Baby ', {'translate': 'block.alexs_graves.' + k}])}}})
    # The random pickers: a rabbit's foot for luck, plus what they pick from.
    for k, ing in (('random_grave', ['minecraft:cobblestone', 'minecraft:bone']), ('random_corpse', ['minecraft:rotten_flesh', 'minecraft:bone']),
                   ('random_coffin', ['#minecraft:planks', 'minecraft:chest']), ('random_decor', ['minecraft:torch', 'minecraft:bone'])):
        write(os.path.join(D, 'alexs_graves', 'recipe', k + '.json'), {
            'type': 'minecraft:crafting_shapeless', 'category': 'building',
            'ingredients': [{'tag': i[1:]} if i.startswith('#') else {'item': i} for i in ing + ['minecraft:rabbit_foot']],
            'result': {'id': 'alexs_graves:' + k, 'count': 1}})
    lang['tooltip.alexs_graves.mob_corpse'] = 'The real mob model. Empty hand: size. Egg: baby or grown-up.'
    lang['tooltip.alexs_graves.skin'] = 'Real player model. Empty hand: size. Egg: baby or grown-up. Player head or name tag: that skin. Sneak + empty hand: your skin. Rotten flesh: look. Bone: back to the mini corpse.'
    lang['tooltip.alexs_graves.corpse'] = 'Mini corpse. Empty hand: change size. Player head, name tag or sneak + empty hand: switch to the full-size player model with that skin, keeping its pose and look.'
    write(os.path.join(A, 'models', 'item', 'sealed_grave.json'), json.load(open(os.path.join(A, 'models', 'item', 'sealed_grave.json')))
          if os.path.exists(os.path.join(A, 'models', 'item', 'sealed_grave.json')) else {'parent': 'minecraft:item/generated'})
    # The random pickers: a small version of what they pick, with a big gold question mark floating over it.
    def question(m, y=17):
        m.box(3, y, 8, 13, y + 10, 8, 'ag:question', faces='ns', uv=[3, 1, 13, 15])

    rm = {}
    g = models.Model()
    g.box(2, 0, 4.5, 14, 2, 11.5, 'stone_bricks')
    g.box(3.5, 2, 6.5, 12.5, 12, 9.5, 'stone')
    g.box(4.5, 12, 6.5, 11.5, 13.5, 9.5, 'stone')
    g.box(6, 13.5, 6.5, 10, 14.5, 9.5, 'stone')
    g.box(5, 4, 6.45, 11, 10, 6.45, 'ag:engrave', faces='n', uv=[0, 0, 16, 16])
    question(g)
    rm['random_grave'] = g
    c = models.Model()
    c.box(4, 0, 1, 12, 4, 15, 'ag:sheet')
    c.box(5, 4, 9, 11, 7, 15, 'ag:sheet')
    c.box(5, 4, 2, 11, 5, 9, 'ag:sheet')
    c.box(4.2, 0, 0, 7.6, 3, 1, 'ag:shoes')
    c.box(8.4, 0, 0, 11.8, 3, 1, 'ag:shoes')
    c.flat(2, 0, 14, 16, 0.03, 'ag:blood_pool', uv=[0, 0, 16, 16])
    question(c, 10)
    rm['random_corpse'] = c
    f = models.Model()
    for (z1, z2, x1, x2) in ((1, 5, 5, 11), (5, 11, 3.5, 12.5), (11, 15, 4.5, 11.5)):
        f.box(x1, 0, z1, x2, 4, z2, {'side': 'dark_oak_planks', 'top': 'red_wool', 'bottom': 'dark_oak_planks'})
        f.box(x1 - 0.25, 4, z1 - 0.25, x2 + 0.25, 5, z2 + 0.25, 'dark_oak_planks')
    f.box(7.5, 5, 3, 8.5, 5.3, 13, 'gold_block')
    f.box(5.5, 5, 9.5, 10.5, 5.3, 10.5, 'gold_block')
    question(f, 8)
    rm['random_coffin'] = f
    d = models.Model()
    styles.skull(d, 4, 0, 4, size=8)
    d.box(7, 8, 7, 9, 12, 9, 'white_wool')
    d.box(7.75, 12, 7.75, 8.25, 13, 8.25, 'black_wool')
    question(d, 15)
    rm['random_decor'] = d
    for k, m_ in rm.items():
        m_.finalize()
        write_model('random', k, m_)
        write(os.path.join(A, 'models', 'item', k + '.json'), {'parent': 'alexs_graves:block/random/' + k, 'display': display(m_)})
    lang['item.alexs_graves.random_grave'] = 'Random Grave'
    lang['item.alexs_graves.random_corpse'] = 'Random Corpse'
    lang['itemGroup.alexs_graves.corpses'] = "Alex's Graves: Corpses"
    lang['itemGroup.alexs_graves'] = "Alex's Graves: Grave Styles"
    lang['tooltip.alexs_graves.style'] = 'Right-click in the air to make this your grave style'
    lang['tooltip.alexs_graves.engrave'] = 'Placed: right-click with an empty hand to write on it. Dye colours the words, a glow ink sac makes them glow'
    lang['tooltip.alexs_graves.theme'] = 'Theme: %s'
    write(os.path.join(A, 'lang', 'en_us.json'), dict(sorted(lang.items())))
    write(os.path.join(D, 'minecraft', 'tags', 'block', 'mineable', 'pickaxe.json'),
          {'replace': False, 'values': ['alexs_graves:' + k for k in keys]})
    write(os.path.join(D, 'minecraft', 'tags', 'block', 'mineable', 'axe.json'),
          {'replace': False, 'values': ['alexs_graves:' + k for k in keys]})

    rows = rows_by['grave']
    def farr(vals):
        return ', '.join(('%sf' % (('%g' % v) if v != int(v) else '%d' % v)) for v in vals)
    j = []
    j.append('package com.alexgodly.graves;\n')
    j.append('// Generated by tools/generate.py from tools/styles.py. Edit the styles there, not here.\n')
    j.append('/** Every grave style, in saved order. Models: assets/alexs_graves/models/block/grave/<key>.json */')
    j.append('public final class GraveStyles {')
    j.append('    public static final int COUNT = %d;' % len(rows))
    j.append('    public static final String[] THEMES = {%s};' % ', '.join('"%s"' % t for t in THEMES))
    j.append('    public static final int OVERWORLD = 0, NETHER = 1, END = 2, AETHER = 3, BLOODY = 4, HORROR = 5, SPOOKY = 6, SIMPLE = 7;')
    j.append('    public static final String[] KEYS = {%s};' % ', '.join('"%s"' % r['k'] for r in rows))
    j.append('    public static final String[] NAMES = {%s};' % ', '.join(json.dumps(r['name']) for r in rows))
    j.append('    public static final int[] THEME = {%s};' % ', '.join(str(r['theme']) for r in rows))
    j.append('    public static final int[] LIGHT = {%s};' % ', '.join(str(r['light']) for r in rows))
    j.append('    /** 0 = clean, 1 = a little blood, 2 = gory. */')
    j.append('    public static final int[] GORE = {%s};' % ', '.join(str(r['gore']) for r in rows))
    j.append('    /** Owner head position for a grave facing north: x, y, z (pixels, centre of the head) and scale. */')
    j.append('    public static final float[][] HEAD = {')
    for r in rows:
        j.append('        {%s, 0.5f},' % farr(r['head']))
    j.append('    };')
    j.append('    /** Where players can write on a placed grave style, facing north: x1, y1, x2, y2, z (pixels), light text (1) or dark (0). Empty: no room. */')
    j.append('    public static final float[][] TEXT = {')
    for r in rows:
        j.append('        {%s},' % (farr(r['text']) if r['text'] else ''))
    j.append('    };')
    j.append('    /** Height of the floating name, in blocks. */')
    j.append('    public static final float[] LABEL = {%s};' % farr([r['label'] for r in rows]))
    j.append('    /** Outline box for a grave facing north, in pixels: x1, y1, z1, x2, y2, z2. */')
    j.append('    public static final double[][] SHAPE = {')
    for r in rows:
        j.append('        {%s},' % ', '.join('%g' % v for v in r['shape']))
    j.append('    };')
    j.append('''
    private GraveStyles() {}

    public static int byKey(String key) {
        for (int i = 0; i < COUNT; i++) if (KEYS[i].equals(key)) return i;
        return -1;
    }
}''')
    with open(JAVA, 'w') as f:
        f.write('\n'.join(j) + '\n')
    print('styles:', len(rows))
    cr = rows_by['corpse']
    c = ['package com.alexgodly.graves;', '',
         '// Generated by tools/generate.py from tools/corpses.py. Edit the corpses there, not here.', '',
         '/** Every decorative corpse, in saved order. Models: assets/alexs_graves/models/block/corpse/<key>.json */',
         'public final class CorpseStyles {',
         '    public static final int COUNT = %d;' % len(cr),
         '    public static final String[] KEYS = {%s};' % ', '.join('"%s"' % r['k'] for r in cr),
         '    public static final String[] NAMES = {%s};' % ', '.join(json.dumps(r['name']) for r in cr),
         '    /** Theme index into GraveStyles.THEMES. */',
         '    public static final int[] THEME = {%s};' % ', '.join(str(r['theme']) for r in cr),
         '    public static final int[] LIGHT = {%s};' % ', '.join(str(r['light']) for r in cr),
         '    public static final int[] GORE = {%s};' % ', '.join(str(r['gore']) for r in cr),
         '    /** Pose of the player-skin version (SkinCorpseBlock.POSES), -1 = no skin version. */',
         '    public static final int[] SKIN_POSE = {%s};' % ', '.join(str(skin_pose(r['k'])) for r in cr),
         '    /** Look of the full-size version (SkinCorpseBlock.LOOKS). */',
         '    public static final int[] SKIN_LOOK = {%s};' % ', '.join(str(skin_look(r['k'])) for r in cr),
         '    /** Parts the full-size version is missing: 1 head, 2 right arm, 4 left arm, 8 legs. */',
         '    public static final int[] SKIN_HIDE = {%s};' % ', '.join(str(skin_hide(r['k'])) for r in cr),
         '    /** Rotting corpses give off flies. */',
         '    public static final boolean[] FLIES = {%s};' % ', '.join('true' if r['flies'] else 'false' for r in cr),
         '    public static final double[][] SHAPE = {']
    for r in cr:
        c.append('        {%s},' % ', '.join('%g' % v for v in r['shape']))
    c += ['    };', '', '    private CorpseStyles() {}', '}', '']
    with open(JAVA.replace('GraveStyles.java', 'CorpseStyles.java'), 'w') as f:
        f.write('\n'.join(c))
    print('corpses:', len(cr))
    c = ['package com.alexgodly.graves;', '',
         '// Generated by tools/generate.py from tools/coffins.py. Edit the coffins there, not here.', '',
         '/** Every coffin and urn, in saved order. Models: assets/alexs_graves/models/block/coffin/<key>(_open).json */',
         'public final class CoffinStyles {',
         '    public static final int COUNT = %d;' % len(crows),
         '    public static final String[] KEYS = {%s};' % ', '.join('"%s"' % r['k'] for r in crows),
         '    public static final String[] NAMES = {%s};' % ', '.join(json.dumps(r['name']) for r in crows),
         '    public static final int[] THEME = {%s};' % ', '.join(str(r['theme']) for r in crows),
         '    public static final int[] LIGHT = {%s};' % ', '.join(str(r['light']) for r in crows),
         '    public static final int[] GORE = {%s};' % ', '.join(str(r['gore']) for r in crows),
         '    /** Storage rows of 9 slots. */',
         '    public static final int[] ROWS = {%s};' % ', '.join(str(r['rows']) for r in crows),
         '    /** 0 = fixed look, 1 = any material (wood by default), 2 = any material (stone by default). */',
         '    public static final int[] MATERIAL = {%s};' % ', '.join(str(r.get('material', 0)) for r in crows),
         '    /** Can be slept in: 0 = no, 1 = wooden coffin or casket, 2 = stone sarcophagus. */',
         '    public static final int[] SLEEP = {%s};' % ', '.join(str(r['sleep']) for r in crows),
         '    /** Item in the middle of the any-material recipe ("" for fixed coffins). */',
         '    public static final String[] CORE = {%s};' % ', '.join('"%s"' % r.get('core', '') for r in crows),
         '    public static final double[][] SHAPE = {']
    for r in crows:
        c.append('        {%s},' % ', '.join('%g' % v for v in r['shape']))
    c += ['    };', '', '    private CoffinStyles() {}', '}', '']
    with open(JAVA.replace('GraveStyles.java', 'CoffinStyles.java'), 'w') as f:
        f.write('\n'.join(c))
    print('coffins:', len(crows))
    c = ['package com.alexgodly.graves;', '',
         '// Generated by tools/generate.py from tools/decor.py. Edit the decorations there, not here.', '',
         '/** Every graveyard decoration, in saved order. Models: assets/alexs_graves/models/block/decor/<key>.json */',
         'public final class DecorStyles {',
         '    public static final int COUNT = %d;' % len(drows),
         '    public static final String[] KEYS = {%s};' % ', '.join('"%s"' % r['k'] for r in drows),
         '    public static final String[] NAMES = {%s};' % ', '.join(json.dumps(r['name']) for r in drows),
         '    public static final int[] THEME = {%s};' % ', '.join(str(r['theme']) for r in drows),
         '    public static final int[] LIGHT = {%s};' % ', '.join(str(r['light']) for r in drows),
         '    public static final int[] GORE = {%s};' % ', '.join(str(r['gore']) for r in drows),
         '    /** false: you walk through it. */',
         '    public static final boolean[] SOLID = {%s};' % ', '.join('true' if r['solid'] else 'false' for r in drows),
         '    public static final double[][] SHAPE = {']
    for r in drows:
        c.append('        {%s},' % ', '.join('%g' % v for v in r['shape']))
    c += ['    };', '', '    private DecorStyles() {}', '}', '']
    with open(JAVA.replace('GraveStyles.java', 'DecorStyles.java'), 'w') as f:
        f.write('\n'.join(c))
    print('decorations:', len(drows))


if __name__ == '__main__':
    main()
    import data120
    data120.main()
    import data26
    data26.main()
    import data1206
    data1206.main()
