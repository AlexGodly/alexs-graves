"""Turns the generated 1.21 data files (common/assets/data) into the 1.20.1 layout (common/data120/data):
plural folder names, recipe results as {"item": ...}, copy_nbt instead of copy_components, and nothing
that needs 1.21 items (bogged) or item components (baby recipes). Run after generate.py."""
import json, os, shutil

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, 'common', 'assets', 'data')
OUT = os.path.join(ROOT, 'common', 'data120')
FOLDERS = {'recipe': 'recipes', 'loot_table': 'loot_tables', 'block': 'blocks', 'item': 'items'}
NBT = {'minecraft:custom_data': [('material', 'BlockEntityTag.material')],
       'minecraft:profile': [('profile', 'BlockEntityTag.profile')]}


def convert_path(rel):
    parts = rel.split(os.sep)
    # data/<ns>/<kind>/...  and  data/<ns>/tags/<kind>/...
    if len(parts) > 1 and parts[1] in FOLDERS:
        parts[1] = FOLDERS[parts[1]]
    if len(parts) > 2 and parts[1] == 'tags' and parts[2] in FOLDERS:
        parts[2] = FOLDERS[parts[2]]
    return os.sep.join(parts)


def fix_loot(j):
    for pool in j.get('pools', []):
        for e in pool.get('entries', []):
            fs = []
            for f in e.get('functions', []):
                if f.get('function') == 'minecraft:copy_components':
                    ops = [{'source': s, 'target': t, 'op': 'replace'} for c in f['include'] for s, t in NBT.get(c, [])]
                    if ops:
                        fs.append({'function': 'minecraft:copy_nbt', 'source': 'block_entity', 'ops': ops})
                else:
                    fs.append(f)
            if fs:
                e['functions'] = fs
            else:
                e.pop('functions', None)
    return j


def main():
    shutil.rmtree(OUT, ignore_errors=True)
    n = 0
    for dp, _, files in os.walk(SRC):
        for f in files:
            src = os.path.join(dp, f)
            rel = os.path.relpath(src, SRC)
            text = open(src).read()
            j = json.loads(text)
            if os.sep + 'tags' + os.sep in os.sep + rel:
                j['values'] = [v for v in j['values'] if 'bogged' not in json.dumps(v)]
            elif 'bogged' in text or 'bogged' in f:
                continue
            kind = rel.split(os.sep)[1] if len(rel.split(os.sep)) > 1 else ''
            if kind == 'recipe':
                r = j.get('result')
                if isinstance(r, dict):
                    if 'components' in r:
                        continue
                    j['result'] = {'item': r['id'], 'count': r.get('count', 1)}
            elif kind == 'loot_table':
                j = fix_loot(j)
            dst = os.path.join(OUT, 'data', convert_path(rel))
            os.makedirs(os.path.dirname(dst), exist_ok=True)
            with open(dst, 'w') as fh:
                json.dump(j, fh, indent=1)
            n += 1
    with open(os.path.join(OUT, 'pack.mcmeta'), 'w') as fh:
        json.dump({'pack': {'pack_format': 15, 'description': "Alex's Graves"}}, fh, indent=1)
    flat = os.path.join(OUT, 'resourcepacks', 'classic_flat')
    os.makedirs(flat, exist_ok=True)
    with open(os.path.join(flat, 'pack.mcmeta'), 'w') as fh:
        json.dump({'pack': {'pack_format': 15, 'description': "Alex's Graves: classic flat models (faster)"}}, fh, indent=1)
    print('1.20.1 data files:', n)


if __name__ == '__main__':
    main()
