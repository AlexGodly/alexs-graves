"""Data for Minecraft 1.20.5-1.20.6 (common/data1206): the 1.21 data with the older plural folder names."""
import os, shutil

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, 'common', 'assets', 'data')
OUT = os.path.join(ROOT, 'common', 'data1206', 'data')
RENAMES = {'recipe': 'recipes', 'loot_table': 'loot_tables', 'advancement': 'advancements', 'predicate': 'predicates',
           'item_modifier': 'item_modifiers', 'function': 'functions', 'structure': 'structures'}
TAGS = {'block': 'blocks', 'item': 'items', 'entity_type': 'entity_types', 'fluid': 'fluids', 'game_event': 'game_events'}


def main():
    shutil.rmtree(os.path.dirname(OUT), ignore_errors=True)
    n = 0
    for ns in os.listdir(SRC):
        for top in os.listdir(os.path.join(SRC, ns)):
            src = os.path.join(SRC, ns, top)
            if top == 'tags':
                for t in os.listdir(src):
                    shutil.copytree(os.path.join(src, t), os.path.join(OUT, ns, 'tags', TAGS.get(t, t)))
            else:
                shutil.copytree(src, os.path.join(OUT, ns, RENAMES.get(top, top)))
            n += 1
    print('1.20.6 data folders:', n)


if __name__ == '__main__':
    main()
