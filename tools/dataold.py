"""For Minecraft versions older than 1.19.4: drop recipes that use items the game doesn't have yet,
and point models at textures that do exist.

    python3 tools/dataold.py 1.19.2 vanilla-list.txt

The list holds asset/data paths from the vanilla jar (one per line). Writes common/drop<tag>.txt and
common/tex<tag>/ (model overrides).
"""
import glob, json, os, re, shutil, sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
FALLBACK = [
    ('stripped_', 'block/stripped_oak_log'), ('planks', 'block/oak_planks'), ('_log', 'block/oak_log'),
    ('_stem', 'block/oak_log'), ('leaves', 'block/oak_leaves'), ('petals', 'block/pink_tulip'),
    ('candle', 'block/white_wool'), ('copper', 'block/orange_terracotta'), ('amethyst', 'block/purple_terracotta'),
    ('deepslate', 'block/stone'), ('tuff', 'block/andesite'), ('calcite', 'block/diorite'),
    ('sculk', 'block/black_concrete'), ('mud', 'block/brown_terracotta'), ('moss', 'block/green_wool'),
    ('azalea', 'block/oak_leaves'), ('lichen', 'block/vine'), ('chain', 'block/iron_bars'),
    ('basalt', 'block/stone'), ('blackstone', 'block/stone'), ('soul', 'block/sand'),
    ('crimson', 'block/nether_bricks'), ('warped', 'block/nether_bricks'), ('nylium', 'block/netherrack'),
    ('', 'block/stone'),
]


def main(mc, listfile):
    tag = mc.replace('.', '')
    have = set(l.strip() for l in open(listfile) if l.strip())
    tex = {p[len('assets/minecraft/textures/'):-4] for p in have if p.startswith('assets/minecraft/textures/')}
    names = {p.split('/')[-1][:-5] for p in have if p.startswith('assets/minecraft/models/item/')}

    drop = []
    for root in ('common/assets', 'common/data120'):
        for f in glob.glob(os.path.join(ROOT, root, 'data/**/*.json'), recursive=True):
            rel = os.path.relpath(f, os.path.join(ROOT, root))
            if '/recipes/' not in rel and '/tags/' not in rel:
                continue
            ids = re.findall(r'"(?:item|id|result|base|addition|template|ingredient)"\s*:\s*"minecraft:([a-z0-9_]+)"', open(f).read())
            if '/tags/' in rel:
                ids = re.findall(r'"minecraft:([a-z0-9_]+)"', open(f).read())
            ids = [i for i in ids if not i.startswith('crafting') and i not in ('smelting', 'blasting', 'smoking', 'campfire_cooking', 'stonecutting', 'smithing')]
            missing = [i for i in ids if i not in names]
            if missing:
                drop.append(rel)

    out = os.path.join(ROOT, 'common', 'tex' + tag)
    shutil.rmtree(out, ignore_errors=True)
    changed = 0
    for f in glob.glob(os.path.join(ROOT, 'common/assets/assets/alexs_graves/models/**/*.json'), recursive=True):
        text = open(f).read()
        model = json.loads(text)
        dirty = False
        for k, v in (model.get('textures') or {}).items():
            if not isinstance(v, str) or not v.startswith('minecraft:'):
                continue
            t = v[len('minecraft:'):]
            if t in tex:
                continue
            name = t.split('/')[-1]
            for key, repl in FALLBACK:
                if key in name and repl in tex:
                    model['textures'][k] = 'minecraft:' + repl
                    dirty = True
                    break
        if dirty:
            new = json.dumps(model, indent=2)
            rel = os.path.relpath(f, os.path.join(ROOT, 'common/assets'))
            os.makedirs(os.path.dirname(os.path.join(out, rel)), exist_ok=True)
            open(os.path.join(out, rel), 'w').write(new)
            changed += 1
    with open(os.path.join(ROOT, 'common', 'drop' + tag + '.txt'), 'w') as fh:
        fh.write('\n'.join(sorted(set(drop))) + '\n')
    print(f'{mc}: {len(set(drop))} recipes/tags dropped, {changed} models remapped')


if __name__ == '__main__':
    main(sys.argv[1], sys.argv[2])
