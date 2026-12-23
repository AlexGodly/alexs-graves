"""Coffins, sarcophagi and urns: storage that opens. Every model is built twice: closed and open.
Order matters (saved in worlds): only add at the end.
Sizes: 'small' 9 slots (1 block), 'normal' 27 slots (about 1.5 blocks), 'large' 54 slots (2 blocks).
"""
from models import Model
from styles import R, skull, candle, chain, plant, blood_pool, halo, wings, engrave

COFFINS = []
ROWS = {'small': 1, 'urn': 2, 'normal': 3, 'large': 6, 'vintage': 12}


def coffin(key, name, theme, size, recipe, gore=0, light=0):
    def wrap(fn):
        COFFINS.append(dict(key=key, name=name, theme=theme, size=size, rows=ROWS[size], recipe=recipe, gore=gore,
                            light=light, head=False, build=fn))
        return fn
    return wrap


def K(main, decor, core='chest'):
    """Coffin recipe: a ring of the main material with a decoration on top and a chest (or barrel) inside."""
    return R('ADA|ACA|AAA', {'A': main, 'D': decor, 'C': core})


# ---------------------------------------------------------------- shapes
HEX_NORMAL = [(-5, 5, 4, 12), (5, 15, 2.5, 13.5), (15, 21, 3.5, 12.5)]
HEX_SMALL = [(2, 7, 5, 11), (7, 12, 4, 12), (12, 15, 4.5, 11.5)]
HEX_LARGE = [(-8, 4, 3.5, 12.5), (4, 17, 1.5, 14.5), (17, 24, 3, 13)]


def hex_coffin(m, open_, wood, trim, lining='red_wool', segs=HEX_NORMAL, h=6, lid=None, deco=None):
    """A classic six-sided coffin made of three segments. Open: the lid swings up on its right side."""
    m.coffin_kind = 1
    hinge = max(s[3] for s in segs)
    for (z1, z2, x1, x2) in segs:
        m.box(x1, 0, z1, x2, h, z2, {'side': wood, 'top': lining, 'bottom': wood})
        m.box(x1 - 0.25, 0, z1 - 0.25, x2 + 0.25, 0.75, z2 + 0.25, trim)
    rot = ('z', -45, (hinge, h, 8)) if open_ else None
    for (z1, z2, x1, x2) in segs:
        m.box(x1 - 0.25, h, z1 - 0.25, x2 + 0.25, h + 1.25, z2 + 0.25, lid or wood, rot=rot)
        m.box(x1 + 0.75, h + 1.25, z1 + 0.75, x2 - 0.75, h + 1.75, z2 - 0.75, trim, rot=rot)
    if deco:
        deco(m, h + 1.75, rot)


def casket(m, open_, wood, trim, lining='white_wool', z1=-4, z2=20, x1=2.5, x2=13.5, h=7, handles='gold_block', lid=None, deco=None):
    m.coffin_kind = 1
    m.box(x1, 0, z1, x2, h, z2, {'side': wood, 'top': lining, 'bottom': wood})
    m.box(x1 - 0.3, 0, z1 - 0.3, x2 + 0.3, 1, z2 + 0.3, trim)
    m.box(x1 - 0.3, h - 1, z1 - 0.3, x2 + 0.3, h, z2 + 0.3, trim)
    for z in (z1 + 3, (z1 + z2) / 2 - 1.5, z2 - 6):
        m.box(x1 - 0.8, 3.5, z, x1, 4.3, z + 3, handles)
        m.box(x2, 3.5, z, x2 + 0.8, 4.3, z + 3, handles)
    rot = ('z', -45, (x2 + 0.3, h, 8)) if open_ else None
    m.box(x1 - 0.3, h, z1 - 0.3, x2 + 0.3, h + 1.5, z2 + 0.3, lid or wood, rot=rot)
    m.box(x1 + 0.7, h + 1.5, z1 + 0.7, x2 - 0.7, h + 2.5, z2 - 0.7, lid or wood, rot=rot)
    m.box(x1 + 2, h + 2.5, z1 + 2, x2 - 2, h + 3, z2 - 2, trim, rot=rot)
    if deco:
        deco(m, h + 3, rot)


def sarcophagus(m, open_, stone, trim, carving=None, lining='black_wool', z1=-6, z2=22, x1=1.5, x2=14.5, h=8, deco=None):
    """A stone sarcophagus. Open: the heavy lid is slid half off to the side."""
    m.coffin_kind = 2
    m.box(x1 - 1, 0, z1 - 1, x2 + 1, 1, z2 + 1, trim)
    m.box(x1, 1, z1, x2, h, z2, {'side': stone, 'top': lining, 'bottom': stone})
    m.box(x1 + 0.5, h - 1, z1 + 0.5, x2 - 0.5, h, z2 - 0.5, lining, faces='u')
    if carving:
        if carving == 'ag:crack':
            m.box(x1 + 2, 2, z1 - 0.01, x2 - 2, h - 1, z1 - 0.01, carving, faces='n', uv=[0, 0, 9, 5])
        else:
            engrave(m, 'rip', 8, 2.5, z1 - 0.01, carving)
    rot = ('y', 22.5, (8, h, 8)) if open_ else None
    dx = -6 if open_ else 0
    m.box(x1 - 0.5 + dx, h, z1 - 0.5, x2 + 0.5 + dx, h + 1.5, z2 + 0.5, trim, rot=rot)
    m.box(x1 + 0.5 + dx, h + 1.5, z1 + 0.5, x2 - 0.5 + dx, h + 3, z2 - 0.5, stone, rot=rot)
    m.box(x1 + 3 + dx, h + 3, z1 + 2, x2 - 3 + dx, h + 4, z2 - 2, stone, rot=rot)
    if deco:
        deco(m, h + 4, rot, dx)


def upright(m, open_, wood, trim, lining='red_wool', deco=None):
    """A coffin standing against a wall. Open: the door swings out."""
    m.coffin_kind = 3
    segs = [(0, 8, 4, 12), (8, 22, 2.5, 13.5), (22, 28, 3.5, 12.5)]
    for (y1, y2, x1, x2) in segs:
        m.box(x1, y1, 10.5, x2, y2, 15.5, {'side': wood, 'n': lining, 'top': wood, 'bottom': wood})
    rot = ('y', 45, (13.75, 0, 10.5)) if open_ else None
    for (y1, y2, x1, x2) in segs:
        m.box(x1 - 0.25, y1, 9.25, x2 + 0.25, y2, 10.5, wood, rot=rot)
        m.box(x1 + 0.75, y1 + (0.5 if y1 else 0), 8.75, x2 - 0.75, y2 - 0.5, 9.25, trim, rot=rot)
    if deco:
        deco(m, rot)


def urn(m, open_, body, lid, belly=None, size=1.0):
    def b(x1, y1, z1, x2, y2, z2, t, rot=None):
        c = 8
        m.box(c + (x1 - c) * size, y1 * size, c + (z1 - c) * size, c + (x2 - c) * size, y2 * size, c + (z2 - c) * size, t, rot=rot)
    b(5.5, 0, 5.5, 10.5, 1, 10.5, body)
    b(4.5, 1, 4.5, 11.5, 7, 11.5, belly or body)
    b(5.5, 7, 5.5, 10.5, 9, 10.5, body)
    b(6.5, 9, 6.5, 9.5, 10, 9.5, body)
    rot = ('z', -45, (8 + 2.5 * size, 10 * size, 8)) if open_ else None
    b(5.5, 10, 5.5, 10.5, 11, 10.5, lid, rot)
    b(7.25, 11, 7.25, 8.75, 12, 8.75, lid, rot)


def gold_cross(t='gold_block'):
    def d(m, y, rot):
        m.box(7.5, y, 4, 8.5, y + 0.3, 16, t, rot=rot)
        m.box(5, y, 12, 11, y + 0.3, 13, t, rot=rot)
    return d


# ================================================================ wooden coffins (every wood)
WOODS = [('oak', 'oak_planks', 'stripped_oak_log', 'Oak'), ('spruce', 'spruce_planks', 'stripped_spruce_log', 'Spruce'),
         ('birch', 'birch_planks', 'stripped_birch_log', 'Birch'), ('jungle', 'jungle_planks', 'stripped_jungle_log', 'Jungle'),
         ('acacia', 'acacia_planks', 'stripped_acacia_log', 'Acacia'), ('dark_oak', 'dark_oak_planks', 'stripped_dark_oak_log', 'Dark Oak'),
         ('mangrove', 'mangrove_planks', 'stripped_mangrove_log', 'Mangrove'), ('cherry', 'cherry_planks', 'stripped_cherry_log', 'Cherry'),
         ('bamboo', 'bamboo_planks', 'stripped_bamboo_block', 'Bamboo'), ('crimson', 'crimson_planks', 'stripped_crimson_stem', 'Crimson'),
         ('warped', 'warped_planks', 'stripped_warped_stem', 'Warped')]

for _k, _p, _s, _n in WOODS:
    _theme = 'nether' if _k in ('crimson', 'warped') else 'overworld'
    coffin('%s_coffin' % _k, '%s Coffin' % _n, _theme, 'normal', K(_p, 'bone'))(
        (lambda p, s: (lambda m, o: hex_coffin(m, o, p, s, deco=gold_cross('iron_block'))))(_p, _s))

for _k, _p, _s, _n in WOODS[:6] + [WOODS[7]]:
    coffin('%s_casket' % _k, '%s Casket' % _n, 'overworld', 'large', K(_p, 'gold_ingot'))(
        (lambda p, s: (lambda m, o: casket(m, o, p, s)))(_p, _s))


# ================================================================ small and simple
@coffin('small_coffin', 'Small Coffin', 'simple', 'small', K('oak_planks', 'bone', 'barrel'))
def _(m, o):
    hex_coffin(m, o, 'oak_planks', 'stripped_oak_log', segs=HEX_SMALL, h=4)


@coffin('pet_coffin', 'Pet Coffin', 'simple', 'small', K('spruce_planks', 'lead', 'barrel'))
def _(m, o):
    hex_coffin(m, o, 'spruce_planks', 'stripped_spruce_log', lining='light_blue_wool', segs=HEX_SMALL, h=4)
    if not o:
        m.box(6, 5.75, 6, 10, 6.25, 7, 'ag:bone')
        m.box(5.5, 5.75, 5.5, 6.5, 6.4, 7.5, 'ag:bone')
        m.box(9.5, 5.75, 5.5, 10.5, 6.4, 7.5, 'ag:bone')


@coffin('plain_box_coffin', 'Plain Box Coffin', 'simple', 'normal', K('oak_slab', 'stick'))
def _(m, o):
    casket(m, o, 'oak_planks', 'oak_planks', lining='white_wool', handles='stripped_oak_log', h=6)


@coffin('cardboard_coffin', 'Cardboard Box', 'simple', 'small', K('paper', 'string', 'barrel'))
def _(m, o):
    m.box(3, 0, 2, 13, 7, 14, {'side': 'ag:cloth_brown', 'top': 'ag:cloth_brown', 'bottom': 'ag:cloth_brown'})
    if o:
        m.box(3, 7, 2, 8, 7.3, 14, 'ag:cloth_yellow', rot=('z', 45, (3, 7, 8)))
        m.box(8, 7, 2, 13, 7.3, 14, 'ag:cloth_yellow', rot=('z', -45, (13, 7, 8)))
    else:
        m.box(3, 7, 2, 13, 7.3, 14, 'ag:cloth_yellow')
        m.box(7.5, 7.3, 2, 8.5, 7.4, 14, 'white_wool')


# ================================================================ stone (inspired by The Graveyard's sarcophagus)
@coffin('stone_sarcophagus_coffin', 'Stone Sarcophagus', 'overworld', 'large', K('stone_bricks', 'bone'))
def _(m, o):
    sarcophagus(m, o, 'stone_bricks', 'smooth_stone', carving='ag:engrave')


@coffin('mossy_sarcophagus', 'Mossy Sarcophagus', 'horror', 'large', K('mossy_stone_bricks', 'vine'))
def _(m, o):
    sarcophagus(m, o, 'mossy_stone_bricks', 'mossy_cobblestone', carving='ag:crack')


@coffin('deepslate_sarcophagus', 'Deepslate Sarcophagus', 'overworld', 'large', K('deepslate_tiles', 'bone'))
def _(m, o):
    sarcophagus(m, o, 'deepslate_tiles', 'polished_deepslate', carving='ag:engrave_light')


@coffin('royal_sarcophagus', 'Royal Sarcophagus', 'overworld', 'large', K('quartz_block', 'gold_block'))
def _(m, o):
    def deco(m, y, rot, dx):
        for (x, z) in ((7 + dx, 2), (7 + dx, 12)):
            m.box(x, y, z, x + 2, y + 1, z + 4, 'gold_block', rot=rot)
    sarcophagus(m, o, 'quartz_block_side', 'gold_block', carving='ag:engrave_gold', lining='red_wool', deco=deco)


@coffin('mummy_case', 'Mummy Case', 'spooky', 'normal', K('sandstone', 'lapis_lazuli'))
def _(m, o):
    segs = [(-6, 2, 5, 11), (2, 10, 4, 12), (10, 18, 3, 13), (18, 24, 4.5, 11.5)]
    hex_coffin(m, o, 'cut_sandstone', 'gold_block', lining='ag:bandage', segs=segs, h=5, lid='lapis_block')
    rot = ('z', -45, (13, 5, 8)) if o else None
    m.box(5, 6.75, 18.75, 11, 7.25, 23.25, 'gold_block', rot=rot)
    m.box(6, 7.25, 20.5, 7.5, 7.35, 21.5, 'black_concrete', rot=rot)
    m.box(8.5, 7.25, 20.5, 10, 7.35, 21.5, 'black_concrete', rot=rot)
    for z in (3, 6, 12, 15):
        m.box(4.5, 6.75, z, 11.5, 7.1, z + 1, 'gold_block', rot=rot)


@coffin('sandstone_sarcophagus', 'Desert Sarcophagus', 'overworld', 'large', K('cut_sandstone', 'gold_nugget'))
def _(m, o):
    sarcophagus(m, o, 'cut_sandstone', 'chiseled_sandstone', carving='ag:engrave', lining='ag:bandage')


# ================================================================ themed
@coffin('nether_coffin', 'Nether Coffin', 'nether', 'normal', K('polished_blackstone', 'gold_ingot'), light=10)
def _(m, o):
    def deco(m, y, rot):
        gold_cross('gold_block')(m, y, rot)
        if not o:
            for z in (-3, 18):
                m.cross(8, y, z, 2, 3, 'soul_fire_0', uv=[7, 11, 9, 14])
    hex_coffin(m, o, 'polished_blackstone', 'gilded_blackstone', lining='crimson_nylium', deco=deco)


@coffin('end_coffin', 'End Coffin', 'end', 'normal', K('purpur_block', 'end_rod'), light=8)
def _(m, o):
    def deco(m, y, rot):
        m.box(7.5, y, 0, 8.5, y + 0.5, 15, 'end_rod', rot=rot, uv={'side': [0, 0, 1, 15], 'e': [0, 0, 0.5, 15], 'w': [0, 0, 0.5, 15], 'u': [0, 0, 1, 15], 'd': [0, 0, 1, 15]})
    hex_coffin(m, o, 'purpur_block', 'end_stone_bricks', lining='purple_wool', deco=deco)


@coffin('sky_coffin', 'Sky Coffin', 'aether', 'normal', K('calcite', 'feather'), light=6)
def _(m, o):
    hex_coffin(m, o, 'ag:holystone', 'gold_block', lining='ag:golden_cloud', lid='ag:holystone_bricks')
    if not o:
        halo(m, 8, 9, 18)


@coffin('bloody_coffin', 'Bloody Coffin', 'bloody', 'normal', K('dark_oak_planks', 'redstone'), gore=2)
def _(m, o):
    hex_coffin(m, o, 'dark_oak_planks', 'stripped_dark_oak_log', lining='red_wool')
    m.box(2.4, 0.5, 5, 2.4, 6, 15, 'ag:blood_drip', faces='w', uv=[0, 0, 16, 16])
    m.box(4, 0.5, -5.1, 12, 6, -5.1, 'ag:blood_drip', faces='n', uv=[0, 0, 16, 16])
    blood_pool(m, -2, -8, 18, 24)


@coffin('chained_coffin', 'Chained Coffin', 'horror', 'normal', K('spruce_planks', 'chain'))
def _(m, o):
    hex_coffin(m, o, 'spruce_planks', 'stripped_spruce_log', lining='black_wool')
    if not o:
        for z in (0, 9, 18):
            m.box(2, 0.5, z, 14, 8, z + 1.2, 'ag:shackle', faces='nsu')
        m.box(7, 4, -5.8, 9, 6.5, -5, 'gold_block')
    else:
        for z in (0, 9, 18):
            m.box(1, 0, z - 2, 15, 0.3, z - 1, 'ag:shackle', rot=('y', 22.5, (8, 0, z)))


@coffin('vampire_coffin', 'Vampire Coffin', 'spooky', 'normal', K('black_wool', 'red_wool'), light=4)
def _(m, o):
    def deco(m, y, rot):
        m.box(7.5, y, 5, 8.5, y + 0.3, 15, 'iron_block', rot=rot)
        m.box(5.5, y, 11.5, 10.5, y + 0.3, 12.5, 'iron_block', rot=rot)
    hex_coffin(m, o, 'black_wool', 'red_wool', lining='red_wool', h=7, lid='black_concrete', deco=deco)
    if o:
        candle(m, 14.5, -3, 0, 4, 'red')
        candle(m, 14.5, 18, 0, 3, 'red')


@coffin('skull_coffin', 'Skull Coffin', 'spooky', 'normal', K('bone_block', 'skeleton_skull'))
def _(m, o):
    def deco(m, y, rot):
        if not o:
            skull(m, 6, y, 10, small=True)
    hex_coffin(m, o, 'bone_block_side', 'stripped_dark_oak_log', lining='black_wool', lid='dark_oak_planks', deco=deco)


@coffin('bone_coffin', 'Bone Coffin', 'horror', 'large', K('bone_block', 'bone'))
def _(m, o):
    casket(m, o, 'bone_block_side', 'ag:bone', lining='black_wool', handles='ag:bone', lid='bone_block_side')
    for z in (-3, 18):
        m.box(1.5, 0, z, 14.5, 2, z + 1.5, 'ag:bone')


@coffin('rotten_coffin', 'Rotten Coffin', 'horror', 'normal', K('mossy_cobblestone', 'rotten_flesh'))
def _(m, o):
    hex_coffin(m, o, 'stripped_spruce_log', 'moss_block', lining='rooted_dirt', lid='stripped_spruce_log')
    m.box(2.4, 0.5, 6, 2.4, 6, 14, 'ag:crack', faces='w', uv=[0, 0, 8, 5.5])
    plant(m, 14, -3, 'brown_mushroom', 5, 5)
    plant(m, 1.5, 19, 'red_mushroom', 5, 5)


@coffin('ice_coffin', 'Ice Coffin', 'overworld', 'normal', K('packed_ice', 'snowball'))
def _(m, o):
    hex_coffin(m, o, 'packed_ice', 'blue_ice', lining='snow', lid='ice')


@coffin('glass_coffin', 'Glass Coffin', 'simple', 'normal', K('glass', 'poppy'))
def _(m, o):
    hex_coffin(m, o, 'birch_planks', 'gold_block', lining='white_wool', lid='glass')
    plant(m, 8, 10, 'poppy', 4, 5, 6)


@coffin('iron_coffin', 'Iron Coffin', 'overworld', 'large', K('iron_block', 'iron_bars'))
def _(m, o):
    casket(m, o, 'anvil', 'iron_block', lining='gray_wool', handles='iron_block', lid='anvil')


@coffin('copper_coffin', 'Copper Coffin', 'overworld', 'large', K('copper_block', 'lightning_rod'))
def _(m, o):
    casket(m, o, 'oxidized_copper', 'weathered_cut_copper', lining='green_wool', handles='exposed_copper', lid='oxidized_cut_copper')


@coffin('ender_coffin', 'Ender Coffin', 'end', 'large', K('obsidian', 'ender_eye'), light=6)
def _(m, o):
    def deco(m, y, rot):
        m.box(6.5, y, 7, 9.5, y + 0.5, 9, 'ag:eyes', rot=rot, uv=[8, 6, 11, 8])
    casket(m, o, 'obsidian', 'crying_obsidian', lining='purple_wool', handles='end_rod', deco=deco)


@coffin('pirate_coffin', "Pirate's Coffin", 'overworld', 'normal', K('spruce_planks', 'gold_nugget'))
def _(m, o):
    casket(m, o, 'spruce_planks', 'iron_block', lining='red_wool', handles='iron_block', h=6, z1=-3, z2=19)
    if o:
        for (x, z) in ((5, 2), (8, 8), (6, 13)):
            m.box(x, 6, z, x + 2, 6.8, z + 2, 'gold_block')


@coffin('knight_coffin', "Knight's Coffin", 'overworld', 'large', K('stone_bricks', 'iron_sword'))
def _(m, o):
    def deco(m, y, rot, dx):
        m.box(7.5 + dx, y, -2, 8.5 + dx, y + 0.5, 14, 'iron_block', rot=rot)
        m.box(5 + dx, y, 13, 11 + dx, y + 0.6, 14, 'gold_block', rot=rot)
        m.box(7.5 + dx, y, 14, 8.5 + dx, y + 0.5, 17, 'dark_oak_log', rot=rot)
    sarcophagus(m, o, 'polished_andesite', 'stone_bricks', carving='ag:engrave', deco=deco)


# ================================================================ standing and urns
@coffin('upright_coffin', 'Standing Coffin', 'spooky', 'normal', K('dark_oak_planks', 'stick'))
def _(m, o):
    upright(m, o, 'dark_oak_planks', 'stripped_dark_oak_log')


@coffin('upright_iron_coffin', 'Iron Standing Coffin', 'horror', 'normal', K('iron_block', 'chain'))
def _(m, o):
    upright(m, o, 'anvil', 'iron_block', lining='black_wool')


@coffin('small_urn', 'Small Urn', 'overworld', 'small', K('terracotta', 'bone', 'barrel'))
def _(m, o):
    urn(m, o, 'terracotta', 'terracotta', size=0.8)


@coffin('glazed_urn', 'Glazed Urn', 'overworld', 'urn', K('terracotta', 'lapis_lazuli', 'barrel'))
def _(m, o):
    urn(m, o, 'terracotta', 'blue_glazed_terracotta', belly='blue_glazed_terracotta', size=1.0)


@coffin('golden_urn', 'Golden Urn', 'overworld', 'urn', K('gold_block', 'bone', 'barrel'))
def _(m, o):
    urn(m, o, 'gold_block', 'gold_block', belly='yellow_glazed_terracotta', size=1.0)


@coffin('soul_urn', 'Soul Urn', 'nether', 'urn', K('soul_sand', 'bone', 'barrel'), light=10)
def _(m, o):
    urn(m, o, 'polished_blackstone', 'gilded_blackstone', belly='polished_blackstone_bricks', size=1.0)
    if o:
        m.cross(8, 9, 8, 3, 4, 'soul_fire_0', uv=[6.5, 9, 9.5, 13])


# ================================================================ creative
@coffin('tnt_coffin', 'TNT Coffin', 'simple', 'normal', K('tnt', 'redstone'))
def _(m, o):
    hex_coffin(m, o, 'tnt_side', 'tnt_bottom', lining='red_wool', lid='tnt_top')


@coffin('redstone_coffin', "Redstoner's Coffin", 'overworld', 'normal', K('redstone_block', 'repeater'), light=12)
def _(m, o):
    def deco(m, y, rot):
        m.box(5, y, 6, 11, y + 1.5, 12, 'redstone_lamp_on', rot=rot)
    hex_coffin(m, o, 'smooth_stone', 'redstone_block', lining='black_wool', deco=deco)


@coffin('cake_coffin', 'Cake Coffin', 'simple', 'small', K('cake', 'sugar', 'barrel'))
def _(m, o):
    hex_coffin(m, o, 'cake_side', 'cake_bottom', lining='cake_inner', segs=HEX_SMALL, h=4, lid='cake_top')
    if not o:
        candle(m, 7, 8, 5.75, 3, 'red')


@coffin('gift_coffin', 'Gift Coffin', 'simple', 'normal', K('red_wool', 'gold_nugget'))
def _(m, o):
    casket(m, o, 'red_wool', 'gold_block', lining='white_wool', handles='gold_block', lid='red_wool')
    if not o:
        m.box(7.5, 0, -4.3, 8.5, 10.1, 20.3, 'gold_block')
        m.box(6, 10, 6, 10, 12, 10, 'gold_block', rot=('y', 45, (8, 10, 8)))


@coffin('double_coffin', 'Double Coffin', 'overworld', 'large', K('oak_planks', 'poppy'))
def _(m, o):
    sub = Model()
    hex_coffin(sub, o, 'oak_planks', 'stripped_oak_log', segs=[(-5, 5, 0, 7), (5, 15, -1.5, 8.5), (15, 21, -0.5, 7.5)], h=6)
    sub2 = Model()
    hex_coffin(sub2, o, 'dark_oak_planks', 'stripped_dark_oak_log', segs=[(-5, 5, 9, 16), (5, 15, 8.5, 17.5), (15, 21, 8.5, 16.5)], h=6)
    m.elements += sub.elements + sub2.elements


# ================================================================ any material (any wood or stone, modded too)
# These draw themselves in game with the textures of the block they were crafted from.
# The placeholder textures below only mark which faces take the material ('main') and a darker shade of it ('trim').
MAT_MAIN = {'wood': 'oak_planks', 'stone': 'stone'}
MAT_TRIM = {'wood': 'stripped_oak_log', 'stone': 'smooth_stone'}


def material(key, name, size, kind, core):
    def wrap(fn):
        COFFINS.append(dict(key=key, name=name, theme='simple', size=size, rows=ROWS[size], recipe=None, gore=0,
                            light=0, head=False, build=fn, material=kind, core=core))
        return fn
    return wrap


@material('material_coffin', 'Coffin', 'normal', 'wood', 'chest')
def _(m, o):
    hex_coffin(m, o, MAT_MAIN['wood'], MAT_TRIM['wood'], deco=gold_cross('iron_block'))


@material('material_casket', 'Casket', 'large', 'wood', 'trapped_chest')
def _(m, o):
    casket(m, o, MAT_MAIN['wood'], MAT_TRIM['wood'])


@material('material_sarcophagus', 'Sarcophagus', 'large', 'stone', 'chest')
def _(m, o):
    sarcophagus(m, o, MAT_MAIN['stone'], MAT_TRIM['stone'], carving='ag:engrave')


@material('material_small_coffin', 'Small Coffin', 'small', 'wood', 'barrel')
def _(m, o):
    hex_coffin(m, o, MAT_MAIN['wood'], MAT_TRIM['wood'], segs=HEX_SMALL, h=4)


@material('material_standing_coffin', 'Standing Coffin', 'normal', 'wood', 'ladder')
def _(m, o):
    upright(m, o, MAT_MAIN['wood'], MAT_TRIM['wood'])



# ================================================================ premium vintage coffins (every wood, 108 slots)
# Old-world vampire coffins: polished six-sided body on a silver plinth with claw feet, carved side panels,
# full-length silver carry bars, a three-tier raised lid with corner caps and a silver crest, crimson velvet inside.
VINTAGE_SEGS = [(-8, 2, 3, 13), (2, 18, 1, 15), (18, 24, 2.5, 13.5)]


def vintage(m, open_, wood, trim, metal='iron_block', accent='gold_block', lining='red_wool'):
    m.coffin_kind = 1
    h0, h = 1.5, 8.5
    # plinth and claw feet
    for (z1, z2, x1, x2) in VINTAGE_SEGS:
        m.box(x1 - 0.5, 0.75, z1 - 0.5, x2 + 0.5, h0, z2 + 0.5, metal)
    for (x, z) in ((0.5, 2.5), (14.5, 2.5), (2, -7.5), (13, -7.5), (2.5, 22.5), (12.5, 22.5), (0.5, 15.5), (14.5, 15.5)):
        m.box(x - 0.75, 0, z - 0.75, x + 0.75, 0.75, z + 0.75, accent)
    # body with carved panels
    for (z1, z2, x1, x2) in VINTAGE_SEGS:
        m.box(x1, h0, z1, x2, h, z2, {'side': wood, 'top': lining, 'bottom': wood})
        m.box(x1 - 0.2, h - 1, z1 - 0.2, x2 + 0.2, h - 0.4, z2 + 0.2, trim)
        m.box(x1 - 0.2, h0, z1 - 0.2, x2 + 0.2, h0 + 0.6, z2 + 0.2, trim)
        if z2 - z1 > 8:
            for xx, face in ((x1 - 0.1, 'w'), (x2 + 0.1, 'e')):
                m.box(xx, h0 + 1.6, z1 + 1.5, xx, h - 2, z2 - 1.5, trim, faces=face)
    # pillow (seen when open)
    m.box(4, h - 0.6, 16.5, 12, h - 0.1, 21, 'white_wool', faces='u')
    # carry bars on brackets
    for x, d in ((1 - 0.8, -1), (15 + 0.8, 1)):
        m.box(min(x, x + d * 0.7), 4, -4, max(x, x + d * 0.7), 4.7, 20, metal)
        for z in (-3, 7.5, 18.5):
            m.box(min(x - d * 0.8, x), 3.8, z, max(x - d * 0.8, x), 4.9, z + 1, accent)
    # three-tier lid
    rot = ('z', -45, (15.7, h, 8)) if open_ else None
    for (z1, z2, x1, x2) in VINTAGE_SEGS:
        m.box(x1 - 0.4, h, z1 - 0.4, x2 + 0.4, h + 1, z2 + 0.4, trim, rot=rot)
        m.box(x1 + 0.4, h + 1, z1 + 0.4, x2 - 0.4, h + 2.2, z2 - 0.4, wood, rot=rot)
        m.box(x1 + 1.6, h + 2.2, z1 + 1.4, x2 - 1.6, h + 3, z2 - 1.4, wood, rot=rot)
    m.box(4.5, h + 3, -5, 11.5, h + 3.2, 21, trim, rot=rot)
    # corner caps
    for (x, z) in ((1.5, 2), (14.5, 2), (1.5, 17.5), (14.5, 17.5), (3.5, -7.5), (12.5, -7.5), (3, 23.5), (13, 23.5)):
        m.box(x - 0.6, h + 0.6, z - 0.6, x + 0.6, h + 1.4, z + 0.6, metal, rot=rot)
    # silver crest: a cross with a ring, and a nameplate
    m.box(7.5, h + 3.2, 6, 8.5, h + 3.7, 19, metal, rot=rot)
    m.box(5, h + 3.2, 14.5, 11, h + 3.7, 15.5, metal, rot=rot)
    m.box(6.5, h + 3.2, 13.5, 9.5, h + 3.5, 16.5, accent, rot=rot)
    m.box(6, h + 3.2, -3, 10, h + 3.5, 1, accent, rot=rot)


for _k, _p, _s, _n in WOODS:
    _theme = 'nether' if _k in ('crimson', 'warped') else 'spooky'
    coffin('vintage_%s_coffin' % _k, 'Vintage %s Coffin' % _n, _theme, 'vintage',
           R('PGP|PCP|PCP', {'P': _p, 'G': 'gold_block', 'C': 'chest'}))(
        (lambda p, s: (lambda m, o: vintage(m, o, p, s)))(_p, _s))
