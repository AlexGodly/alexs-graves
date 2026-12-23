"""Files for Minecraft 26.x (common/res26): recipes in the new ingredient format, an item definition for every item,
and the classic flat pack's pack.mcmeta. generate.py also writes 26.x replacement models here. Run after generate.py."""
import json, os, shutil

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, 'common', 'assets')
OUT = os.path.join(ROOT, 'common', 'res26')


# Vanilla names that changed after 1.21.1.
ITEM_RENAMES = {'minecraft:chain': 'minecraft:iron_chain'}
TEXTURE_RENAMES = {'minecraft:block/chain': 'minecraft:block/iron_chain',
                   'minecraft:block/quartz_pillar': 'minecraft:block/quartz_pillar_side',
                   'minecraft:block/purpur_pillar': 'minecraft:block/purpur_pillar_side'}


def renamed(text, table):
    for a, b in table.items():
        text = text.replace('"%s"' % a, '"%s"' % b)
    return text


def ing(v):
    if isinstance(v, dict):
        if 'item' in v:
            return v['item']
        if 'tag' in v:
            return '#' + v['tag']
    if isinstance(v, list):
        return [ing(x) for x in v]
    return v


def main():
    rdir = os.path.join(OUT, 'data', 'alexs_graves', 'recipe')
    shutil.rmtree(rdir, ignore_errors=True)
    os.makedirs(rdir)
    n = 0
    for f in os.listdir(os.path.join(SRC, 'data', 'alexs_graves', 'recipe')):
        j = json.load(open(os.path.join(SRC, 'data', 'alexs_graves', 'recipe', f)))
        if 'key' in j:
            j['key'] = {k: ing(v) for k, v in j['key'].items()}
        if 'ingredients' in j:
            j['ingredients'] = [ing(v) for v in j['ingredients']]
        with open(os.path.join(rdir, f), 'w') as fh:
            fh.write(renamed(json.dumps(j, indent=1), ITEM_RENAMES))
        n += 1
    # Models (ours, and the 26.x replacements written by generate.py) that use renamed vanilla textures.
    fixed = 0
    for base in (SRC, OUT):
        mroot = os.path.join(base, 'assets', 'alexs_graves', 'models')
        for dp, _, files in os.walk(mroot):
            for f in files:
                path = os.path.join(dp, f)
                text = open(path).read()
                new = renamed(text, TEXTURE_RENAMES)
                if new != text:
                    out = os.path.join(OUT, os.path.relpath(path, base))
                    os.makedirs(os.path.dirname(out), exist_ok=True)
                    with open(out, 'w') as fh:
                        fh.write(new)
                    fixed += 1
    print('26.x models with renamed textures:', fixed)
    # 1.21.9-1.21.11 already have iron_chain but still the old pillar texture names.
    old = {'minecraft:block/quartz_pillar_side': 'minecraft:block/quartz_pillar', 'minecraft:block/purpur_pillar_side': 'minecraft:block/purpur_pillar'}
    r1219 = os.path.join(ROOT, 'common', 'res1219')
    shutil.rmtree(os.path.join(r1219, 'assets'), ignore_errors=True)
    mroot = os.path.join(OUT, 'assets', 'alexs_graves', 'models')
    n1219 = 0
    for dp, _, files in os.walk(mroot):
        for f in files:
            path = os.path.join(dp, f)
            text = open(path).read()
            new = renamed(text, old)
            if new != text:
                out = os.path.join(r1219, os.path.relpath(path, OUT))
                os.makedirs(os.path.dirname(out), exist_ok=True)
                with open(out, 'w') as fh:
                    fh.write(new)
                n1219 += 1
    print('1.21.9-1.21.11 models with old pillar names:', n1219)
    # 1.21.8 and older: chain was still called chain.
    r128 = os.path.join(ROOT, 'common', 'res128')
    shutil.rmtree(r128, ignore_errors=True)
    older = dict(old)
    older.update({'minecraft:block/iron_chain': 'minecraft:block/chain', 'minecraft:iron_chain': 'minecraft:chain'})
    n128 = 0
    for base in (OUT, r1219):
        for sub in ('assets', 'data'):
            for dp, _, files in os.walk(os.path.join(base, sub)):
                for f in files:
                    path = os.path.join(dp, f)
                    rel = os.path.relpath(path, base)
                    if os.path.exists(os.path.join(r128, rel)):
                        continue
                    src = os.path.join(r1219, rel) if os.path.exists(os.path.join(r1219, rel)) else path
                    text = open(src).read()
                    new = renamed(text, older)
                    if new != text:
                        out = os.path.join(r128, rel)
                        os.makedirs(os.path.dirname(out), exist_ok=True)
                        with open(out, 'w') as fh:
                            fh.write(new)
                        n128 += 1
    print('1.21.8 and older files with old names:', n128)
    # Static 3D item models (no item renderer needed), with pre-26 texture names, for loaders without item renderers.
    items = os.path.join(ROOT, 'common', 'res26items')
    shutil.rmtree(items, ignore_errors=True)
    for base in (OUT, r128):
        mroot = os.path.join(base, 'assets', 'alexs_graves', 'models')
        for dp, _, files in os.walk(mroot):
            for f in files:
                path = os.path.join(dp, f)
                out = os.path.join(items, os.path.relpath(path, base))
                os.makedirs(os.path.dirname(out), exist_ok=True)
                text = renamed(open(path).read(), older)
                with open(out, 'w') as fh:
                    fh.write(text)
    idir = os.path.join(OUT, 'assets', 'alexs_graves', 'items')
    shutil.rmtree(idir, ignore_errors=True)
    os.makedirs(idir)
    for f in os.listdir(os.path.join(SRC, 'assets', 'alexs_graves', 'models', 'item')):
        k = f[:-5]
        with open(os.path.join(idir, f), 'w') as fh:
            json.dump({'model': {'type': 'minecraft:model', 'model': 'alexs_graves:item/' + k}}, fh, indent=1)
    flat = os.path.join(OUT, 'resourcepacks', 'classic_flat')
    os.makedirs(flat, exist_ok=True)
    with open(os.path.join(flat, 'pack.mcmeta'), 'w') as fh:
        json.dump({'pack': {'description': "Alex's Graves: classic flat models (faster)", 'min_format': 82, 'max_format': 2147483647}}, fh, indent=1)
    print('26.x recipes:', n)


if __name__ == '__main__':
    main()
