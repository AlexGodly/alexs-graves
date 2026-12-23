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
# Classic American caskets like the ones in vampire shows: a straight box with a raised base and a crown molding,
# a rounded dome lid split in two (the head half opens), long swing-bar handles down both sides, crimson velvet inside.
def vintage(m, open_, wood, trim, metal='gold_block', lining='ag:velvet_red'):
    m.coffin_kind = 1
    x1, x2, z1, z2 = 1.5, 14.5, -8, 24
    split = 9
    h0, h = 2, 9.5
    # two-step base with brass feet
    m.box(x1 - 0.8, 0, z1 - 0.8, x2 + 0.8, 1, z2 + 0.8, trim)
    m.box(x1 - 0.4, 1, z1 - 0.4, x2 + 0.4, h0, z2 + 0.4, wood)
    for (x, z) in ((x1 - 0.9, z1 - 0.9), (x2 - 0.7, z1 - 0.9), (x1 - 0.9, z2 - 0.7), (x2 - 0.7, z2 - 0.7)):
        m.box(x, 0, z, x + 1.6, 1.4, z + 1.6, metal)
    # body with rounded corners
    m.box(x1, h0, z1 + 1, x2, h, z2 - 1, {'side': wood, 'top': lining, 'bottom': wood})
    m.box(x1 + 1, h0, z1, x2 - 1, h, z2, {'side': wood, 'top': lining, 'bottom': wood})
    # raised side and end panels (moulding frames)
    for xx, f in ((x1 - 0.2, 'w'), (x2 + 0.2, 'e')):
        for (za, zb) in ((z1 + 2, split - 1), (split + 1, z2 - 2)):
            m.box(xx, h0 + 1.2, za, xx, h0 + 1.6, zb, trim, faces=f)
            m.box(xx, h - 2.2, za, xx, h - 1.8, zb, trim, faces=f)
            m.box(xx, h0 + 1.2, za, xx, h - 1.8, za + 0.4, trim, faces=f)
            m.box(xx, h0 + 1.2, zb - 0.4, xx, h - 1.8, zb, trim, faces=f)
    for zz, f in ((z1 - 0.2, 'n'), (z2 + 0.2, 's')):
        m.box(x1 + 2, h0 + 1.2, zz, x2 - 2, h0 + 1.6, zz, trim, faces=f)
        m.box(x1 + 2, h - 2.2, zz, x2 - 2, h - 1.8, zz, trim, faces=f)
    # crown moulding: two bands with a brass pinstripe
    m.box(x1 - 0.5, h - 1.2, z1 - 0.5, x2 + 0.5, h - 0.4, z2 + 0.5, trim)
    m.box(x1 - 0.3, h - 0.4, z1 - 0.3, x2 + 0.3, h, z2 + 0.3, wood)
    m.box(x1 - 0.55, h - 0.9, z1 - 0.55, x2 + 0.55, h - 0.7, z2 + 0.55, metal)
    # swing bars along the sides and at the ends, on brass arms
    for x, side in ((x1 - 1.7, -1), (x2 + 1.0, 1)):
        m.box(x, 5, z1 + 2, x + 0.7, 5.7, z2 - 2, metal)
        for z in (z1 + 3, (z1 + z2) / 2 - 0.5, z2 - 4):
            edge = x1 if side < 0 else x2
            m.box(min(x + 0.35, edge), 4.8, z, max(x + 0.35, edge), 5.9, z + 1, metal)
            m.box(edge - 0.2 if side > 0 else edge - 0.5, 4.3, z - 0.5, edge + 0.5 if side > 0 else edge + 0.2, 6.4, z + 1.5, metal)
    for z, side in ((z1 - 1.7, -1), (z2 + 1.0, 1)):
        m.box(5, 5, z, 11, 5.7, z + 0.7, metal)
        for x in (5.5, 9.5):
            edge = z1 if side < 0 else z2
            m.box(x, 4.8, min(z + 0.35, edge), x + 1, 5.9, max(z + 0.35, edge), metal)
    # velvet inside: tufted floor, padded rim and a pillow
    m.box(x1 + 1, h - 1, split + 0.5, x2 - 1, h - 1, z2 - 1, lining, faces='u')
    m.box(x1 + 0.6, h - 1, split + 0.5, x1 + 1.4, h + 0.2, z2 - 0.6, lining)
    m.box(x2 - 1.4, h - 1, split + 0.5, x2 - 0.6, h + 0.2, z2 - 0.6, lining)
    m.box(4, h - 1, 17, 12, h + 0.8, 22, 'white_wool')
    m.box(4.5, h + 0.8, 17.5, 11.5, h + 1.2, 21.5, 'white_wool')

    def dome(za, zb, rot, head):
        m.box(x1 - 0.4, h, za, x2 + 0.4, h + 1, zb, {'side': trim, 'top': trim, 'bottom': lining}, rot=rot)
        m.box(x1 - 0.45, h + 0.4, za, x2 + 0.45, h + 0.6, zb, metal, rot=rot)
        m.box(x1 + 0.2, h + 1, za + 0.3, x2 - 0.2, h + 2.2, zb - 0.3, wood, rot=rot)
        m.box(x1 + 1.2, h + 2.2, za + 0.8, x2 - 1.2, h + 3.2, zb - 0.8, wood, rot=rot)
        m.box(x1 + 2.6, h + 3.2, za + 1.3, x2 - 2.6, h + 3.9, zb - 1.3, wood, rot=rot)
        m.box(x1 + 4.4, h + 3.9, za + 1.8, x2 - 4.4, h + 4.3, zb - 1.8, wood, rot=rot)
        for (xx, zz) in ((x1 - 0.5, za), (x2 - 0.5, za), (x1 - 0.5, zb - 1), (x2 - 0.5, zb - 1)):
            m.box(xx, h + 0.2, zz, xx + 1, h + 1.2, zz + 1, metal, rot=rot)
        if head:
            m.box(x1 + 0.4, h - 0.01, za + 0.4, x2 - 0.4, h - 0.01, zb - 0.4, lining, faces='d', rot=rot)

    dome(z1 - 0.4, split, None, False)
    dome(split, z2 + 0.4, ('z', -45, (x2 + 0.4, h, 8)) if open_ else None, True)
    m.box(x1 - 0.5, h + 0.3, split - 0.15, x2 + 0.5, h + 1.1, split + 0.15, metal)


for _k, _p, _s, _n in WOODS:
    _theme = 'nether' if _k in ('crimson', 'warped') else 'spooky'
    coffin('vintage_%s_coffin' % _k, 'Vintage %s Coffin' % _n, _theme, 'vintage',
           R('PGP|PCP|PCP', {'P': _p, 'G': 'gold_block', 'C': 'chest'}))(
        (lambda p, s: (lambda m, o: vintage(m, o, p, s)))(_p, _s))



# ================================================================ gothic coffins (every wood and black lacquer, 108 slots)
# A classic six-sided coffin box: thick walls, a gold-leaf inside, and a hinged lid that opens out flat beside it,
# showing black velvet framed in gold.
GOTHIC_SEGS = [(-8, 2, 3.5, 12.5), (2, 10, 2.5, 13.5), (10, 19, 1, 15), (19, 24, 2.5, 13.5)]


def gothic(m, open_, wood, trim, inside='ag:gold_leaf', velvet='ag:velvet_black', metal='gold_block'):
    m.coffin_kind = 1
    h, floor = 7.5, 5
    segs = GOTHIC_SEGS
    # stepped plinth following the shape
    for (z1, z2, x1, x2) in segs:
        m.box(x1 - 0.5, 0, z1 - (0.5 if z1 == segs[0][0] else 0), x2 + 0.5, 0.8, z2 + (0.5 if z2 == segs[-1][1] else 0), trim)
        m.box(x1, 0.8, z1, x2, floor, z2, {'side': wood, 'top': inside, 'bottom': wood})
        # walls: wood outside, gold leaf inside and on top
        m.box(x1, floor, z1, x1 + 1, h, z2, {'side': wood, 'e': inside, 'top': inside})
        m.box(x2 - 1, floor, z1, x2, h, z2, {'side': wood, 'w': inside, 'top': inside})
        # a thin moulding line round the outside
        m.box(x1 - 0.15, 3, z1, x2 + 0.15, 3.4, z2, trim, faces='ew')
    m.box(segs[0][2], floor, segs[0][0], segs[0][3], h, segs[0][0] + 1, {'side': wood, 's': inside, 'top': inside})
    m.box(segs[-1][2], floor, segs[-1][1] - 1, segs[-1][3], h, segs[-1][1], {'side': wood, 'n': inside, 'top': inside})
    m.box(segs[0][2], 3, segs[0][0] - 0.15, segs[0][3], 3.4, segs[0][0], trim, faces='n')
    m.box(segs[-1][2], 3, segs[-1][1], segs[-1][3], 3.4, segs[-1][1] + 0.15, trim, faces='s')
    for a, b in zip(segs, segs[1:]):
        z = a[1]
        for (lo, hi) in ((min(a[2], b[2]), max(a[2], b[2]) + 1), (min(a[3], b[3]) - 1, max(a[3], b[3]))):
            if hi - lo > 1.01:
                m.box(lo, floor, z - 0.5, hi, h, z + 0.5, {'side': wood, 'top': inside})
    # gold beading where the floor meets the walls
    for (z1, z2, x1, x2) in segs:
        m.box(x1 + 1, floor, z1, x1 + 1.4, floor + 0.4, z2, metal)
        m.box(x2 - 1.4, floor, z1, x2 - 1, floor + 0.4, z2, metal)
    # hinges on the right, a latch on the left
    for (z, x) in ((-3, segs[0][3]), (5, segs[1][3]), (14, segs[2][3])):
        m.box(x, h - 1.6, z, x + 0.4, h + 0.2, z + 2, metal)
        m.box(x + 0.4, h - 0.8, z + 0.6, x + 0.7, h + 0.4, z + 1.4, 'iron_block')
    m.box(segs[2][2] - 0.4, h - 2.2, 13.5, segs[2][2], h + 0.4, 15.5, metal)
    m.box(segs[2][2] - 0.6, h - 1.4, 14.1, segs[2][2] - 0.4, h - 0.6, 14.9, 'black_concrete', faces='w')

    def lid(dx, flipped):
        for (z1, z2, x1, x2) in segs:
            xa, xb = (16 - x2, 16 - x1) if flipped else (x1, x2)
            xa, xb = xa + dx, xb + dx
            if flipped:
                # lying open beside the box, showing its velvet lining in a gold frame
                m.box(xa, 0, z1, xb, 1.6, z2, {'side': wood, 'top': velvet, 'bottom': wood})
                m.box(xa, 1.6, z1, xa + 1, 2, z2, inside)
                m.box(xb - 1, 1.6, z1, xb, 2, z2, inside)
            else:
                m.box(xa - 0.3, h, z1, xb + 0.3, h + 1, z2, {'side': trim, 'top': wood, 'bottom': velvet})
                m.box(xa + 0.3, h + 1, z1 + 0.3, xb - 0.3, h + 2, z2 - 0.3, wood)
                m.box(xa + 1.3, h + 2, z1 + 0.6, xb - 1.3, h + 2.7, z2 - 0.6, wood)
        if flipped:
            for z, zz in ((segs[0][0], segs[0][0] + 1), (segs[-1][1] - 1, segs[-1][1])):
                seg = segs[0] if z == segs[0][0] else segs[-1]
                m.box(16 - seg[3] + dx, 1.6, z, 16 - seg[2] + dx, 2, zz, inside)
            for (z, x) in ((-3, segs[0][3]), (5, segs[1][3]), (14, segs[2][3])):
                m.box(16 - x + dx - 0.4, 0.4, z, 16 - x + dx, 1.8, z + 2, metal)
        else:
            # gold cross with a ring, and studs at every corner of the shape
            m.box(7.5, h + 2.7, 1, 8.5, h + 3.2, 21, metal)
            m.box(4.5, h + 2.7, 15, 11.5, h + 3.2, 16, metal)
            m.box(6.5, h + 2.7, 14, 9.5, h + 3.05, 17, metal)
            for (z, x) in ((segs[0][0] + 0.5, segs[0][2] + 0.5), (segs[0][0] + 0.5, segs[0][3] - 1.5),
                           (segs[2][0] + 0.2, segs[2][2] + 0.3), (segs[2][0] + 0.2, segs[2][3] - 1.3),
                           (segs[-1][1] - 1.5, segs[-1][2] + 0.5), (segs[-1][1] - 1.5, segs[-1][3] - 1.5)):
                m.box(x, h + 1, z, x + 1, h + 1.5, z + 1, metal)

    if open_:
        lid(15.5, True)
    else:
        lid(0, False)


GOTHIC = WOODS + [('black', 'ag:black_lacquer', 'black_concrete', 'Black Lacquer')]
for _k, _p, _s, _n in GOTHIC:
    _theme = 'nether' if _k in ('crimson', 'warped') else 'spooky'
    _main = 'black_dye' if _k == 'black' else _p
    coffin('gothic_%s_coffin' % _k, 'Gothic %s Coffin' % _n, _theme, 'vintage',
           R('PNP|PCP|PCP', {'P': _main if _k != 'black' else 'dark_oak_planks', 'N': 'gold_ingot' if _k != 'black' else 'black_dye', 'C': 'chest'}))(
        (lambda p, s: (lambda m, o: gothic(m, o, p, s)))(_p, _s))
