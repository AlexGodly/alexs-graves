"""Files for Minecraft 26.x (common/res26): recipes in the new ingredient format, an item definition for every item,
and the classic flat pack's pack.mcmeta. generate.py also writes 26.x replacement models here. Run after generate.py."""
import json, os, shutil

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, 'common', 'assets')
OUT = os.path.join(ROOT, 'common', 'res26')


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
            json.dump(j, fh, indent=1)
        n += 1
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
        json.dump({'pack': {'description': "Alex's Graves: classic flat models (faster)", 'min_format': 15, 'max_format': 2147483647}}, fh, indent=1)
    print('26.x recipes:', n)


if __name__ == '__main__':
    main()
