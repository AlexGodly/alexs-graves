"""Decorative corpses: many poses and conditions. Order matters (saved in worlds): only add at the end.

Bodies are about 3/4 of a player: head 6, torso 6x8x3, arms and legs 3x8x3. A lying body runs
from the feet at the front (low z) to the head at the back (high z) and reaches a little past the block.
"""
from models import Model
from styles import R, skull, candle, chain, plant, blood_pool, mound, rubble, wings, halo

CORPSES = []


def corpse(key, name, theme, recipe, gore=0, light=0):
    def wrap(fn):
        CORPSES.append(dict(key=key, name=name, theme=theme, recipe=recipe, gore=gore, light=light, head=False, build=fn))
        return fn
    return wrap


def C(flavor1, flavor2, flesh='rotten_flesh'):
    """Corpse recipe: two flavour items, rotten flesh and a bone."""
    return R(' F |RBR| G ', {'F': flavor1, 'R': flesh, 'B': 'bone', 'G': flavor2})


# ---------------------------------------------------------------- looks
class Look:
    def __init__(self, face='tan', shirt='blue', pants='pants_blue', shoes='shoes', skin=None, sleeves=None):
        self.face = 'ag:face_' + face
        self.skin = 'ag:skin_' + (skin or {'blonde': 'pale'}.get(face, face))
        self.shirt = shirt if ':' in shirt else 'ag:cloth_' + shirt
        self.sleeve = sleeves or self.shirt
        self.pants = pants if ':' in pants else 'ag:' + pants
        self.shoes = shoes if ':' in shoes else 'ag:' + shoes


HEAD_UP = {'u': [0, 6, 6, 0], 'n': [6, 6, 12, 12], 's': [0, 6, 6, 12], 'e': [6, 6, 12, 12], 'w': [6, 6, 12, 12], 'd': [6, 0, 12, 6]}
HEAD_DOWN = {'u': [6, 0, 12, 6], 'n': [6, 6, 12, 12], 's': [0, 6, 6, 12], 'e': [6, 6, 12, 12], 'w': [6, 6, 12, 12], 'd': [0, 0, 6, 6]}
HEAD_UPRIGHT = {'n': [0, 0, 6, 6], 'u': [0, 6, 6, 12], 's': [6, 0, 12, 6], 'e': [6, 6, 12, 12], 'w': [6, 6, 12, 12], 'd': [6, 6, 12, 12]}


def head(m, x, y, z, look, uv=HEAD_UPRIGHT, rot=None, tex=None):
    m.box(x, y, z, x + 6, y + 6, z + 6, tex or look.face, uv=uv, rot=rot)


def limb(m, a, b, near, far, axis, far_low, rot=None, split=0.5):
    """A box split in two along axis: 'near' (sleeve, trouser) and 'far' (hand, shoe). far_low: far part at the low end."""
    i = 'xyz'.index(axis)
    L = b[i] - a[i]
    cut = a[i] + L * split if far_low else b[i] - L * split
    a1, b1, a2, b2 = list(a), list(b), list(a), list(b)
    if far_low:
        b2[i] = cut
        a1[i] = cut
    else:
        a2[i] = cut
        b1[i] = cut
    m.box(*a1, *b1, near, rot=rot)
    m.box(*a2, *b2, far, rot=rot)


# ---------------------------------------------------------------- poses
def lying(m, look, face_up=True, arms='side', missing=(), cut=False, y=0):
    """Lying flat, feet at the front, head at the back."""
    lz = -3 if cut else 0  # lower half slides forward when cut in half
    head(m, 5, y, 14, look, HEAD_UP if face_up else HEAD_DOWN)
    if cut:
        m.box(5, y, 10, 11, y + 3, 14, look.shirt)
        m.box(5, y, 6 + lz, 11, y + 3, 9.5 + lz, look.shirt)
        m.box(5.2, y, 9.95, 10.8, y + 2.8, 9.95, 'ag:gore', faces='n', uv=[0, 0, 5.6, 2.8])
        m.box(5.2, y, 9.55 + lz, 10.8, y + 2.8, 9.55 + lz, 'ag:gore', faces='s', uv=[0, 0, 5.6, 2.8])
        blood_pool(m, 3, 4 + lz, 13, 13, y + 0.02)
    else:
        m.box(5, y, 6, 11, y + 3, 14, look.shirt)
    if arms == 'side':
        if 'right' not in missing:
            limb(m, (2, y, 6), (5, y + 3, 14), look.sleeve, look.skin, 'z', True)
        if 'left' not in missing:
            limb(m, (11, y, 6), (14, y + 3, 14), look.sleeve, look.skin, 'z', True)
    elif arms == 'crossed':
        m.box(3.5, y, 10, 5, y + 3, 14, look.sleeve)
        m.box(11, y, 10, 12.5, y + 3, 14, look.sleeve)
        m.box(4.5, y + 3, 9, 11.5, y + 4.5, 10.5, look.sleeve)
        m.box(5.5, y + 3.2, 10.5, 10.5, y + 4.6, 12, look.skin)
    elif arms == 'reach':
        limb(m, (2, y, 14), (5, y + 3, 22), look.sleeve, look.skin, 'z', False)
        limb(m, (11, y, 6), (14, y + 3, 14), look.sleeve, look.skin, 'z', True)
    for (x1, x2, side) in ((5, 8, 'right'), (8, 11, 'left')):
        if side + '_leg' in missing:
            continue
        limb(m, (x1, y, -2 + lz), (x2, y + 3, 6 + lz), look.pants, look.shoes, 'z', True, split=0.25)
    for part in missing:
        if part == 'right':
            m.box(2.5, y, 12, 5, y + 2.5, 14, 'ag:gore')
        if part == 'left':
            m.box(11, y, 12, 13.5, y + 2.5, 14, 'ag:gore')
        if part == 'right_leg':
            m.box(5, y, 4.5 + lz, 8, y + 2.5, 6 + lz, 'ag:gore')
        if part == 'left_leg':
            m.box(8, y, 4.5 + lz, 11, y + 2.5, 6 + lz, 'ag:gore')


def sitting(m, look, slump=22.5):
    """Sitting with the back against something behind, legs out to the front."""
    m.box(5, 0, 12, 11, 8, 15, look.shirt, rot=('x', -22.5, (8, 0, 15)))
    head(m, 5, 8.5, 10.5, look, rot=('z', slump, (8, 8.5, 13.5)))
    limb(m, (5, 0, 2), (8, 3, 12), look.pants, look.shoes, 'z', True, split=0.25)
    limb(m, (8, 0, 3), (11, 3, 12), look.pants, look.shoes, 'z', True, split=0.25)
    limb(m, (2, 0, 11.5), (5, 8, 14.5), look.sleeve, look.skin, 'y', True)
    limb(m, (11, 0, 11.5), (14, 8, 14.5), look.sleeve, look.skin, 'y', True)


def upright(m, look, y=2, z=6.5, tilt=22.5, arms_down=True):
    """Standing straight up (used for hanging bodies), facing the front."""
    limb(m, (5, y, z), (8, y + 8, z + 3), look.pants, look.shoes, 'y', True, split=0.25)
    limb(m, (8, y, z), (11, y + 8, z + 3), look.pants, look.shoes, 'y', True, split=0.25)
    m.box(5, y + 8, z, 11, y + 16, z + 3, look.shirt)
    if arms_down:
        limb(m, (2, y + 8, z), (5, y + 16, z + 3), look.sleeve, look.skin, 'y', True)
        limb(m, (11, y + 8, z), (14, y + 16, z + 3), look.sleeve, look.skin, 'y', True)
    head(m, 5, y + 16, z - 1.5, look, rot=('z', tilt, (8, y + 16, z + 1.5)))


def kneeling(m, look):
    """Kneeling, bent forward with the head on the ground."""
    limb(m, (5, 0, 9), (8, 3, 17), look.pants, look.shoes, 'z', False, split=0.25)
    limb(m, (8, 0, 9), (11, 3, 17), look.pants, look.shoes, 'z', False, split=0.25)
    m.box(5, 0, 8, 11, 7, 11, look.pants, rot=('x', -22.5, (8, 0, 11)))
    m.box(5, 4, 2, 11, 7, 10, look.shirt, rot=('x', -22.5, (8, 7, 10)))
    head(m, 5, 0, -2, look, HEAD_DOWN)
    limb(m, (2, 0, 1), (5, 3, 9), look.sleeve, look.skin, 'z', True)
    limb(m, (11, 0, 1), (14, 3, 9), look.sleeve, look.skin, 'z', True)


def draped(m, look, y=12):
    """Hanging over something at height y: head and arms down at the front, legs down at the back."""
    m.box(5, y, 4, 11, y + 3, 12, look.shirt)
    head(m, 5, y - 6, 0, look, HEAD_UPRIGHT, rot=('x', 22.5, (8, y, 3)))
    limb(m, (2, y - 8, 4), (5, y, 7), look.sleeve, look.skin, 'y', True)
    limb(m, (11, y - 8, 4), (14, y, 7), look.sleeve, look.skin, 'y', True)
    limb(m, (5, y - 8, 9), (8, y, 12), look.pants, look.shoes, 'y', True, split=0.25)
    limb(m, (8, y - 8, 9), (11, y, 12), look.pants, look.shoes, 'y', True, split=0.25)


def skeleton(m, tex='ag:bone', skull_tex='ag:skull', pose='lying'):
    if pose == 'lying':
        m.box(5, 0, 14, 11, 6, 20, skull_tex, uv={'u': [0, 6, 6, 0], 'n': [6, 0, 12, 6], 's': [6, 6, 12, 12], 'e': [6, 0, 12, 6], 'w': [6, 0, 12, 6], 'd': [6, 6, 12, 12]})
        m.box(7.5, 0, 5, 8.5, 1, 14, tex)
        for z in (8, 9.5, 11, 12.5):
            m.box(5, 0, z, 11, 2, z + 0.8, tex)
        m.box(5.5, 0, 4.5, 10.5, 1.5, 6, tex)
        for x in (3, 12):
            m.box(x, 0, 6, x + 1, 1, 14, tex)
            m.box(x - 0.5, 0, 5, x + 1.5, 1, 6, tex)
        for x in (6, 9):
            m.box(x, 0, -2, x + 1, 1, 4.5, tex)
            m.box(x - 0.5, 0, -2.5, x + 1.5, 1, -1, tex)
    elif pose == 'sitting':
        m.box(5, 6.5, 10, 11, 12.5, 16, skull_tex, rot=('z', 22.5, (8, 6.5, 13)),
              uv={'n': [0, 0, 6, 6], 'side': [6, 0, 12, 6], 'u': [0, 6, 6, 12], 'd': [6, 6, 12, 12]})
        m.box(7.5, 0, 13, 8.5, 7, 14, tex)
        for yy in (2.5, 4, 5.5):
            m.box(5, yy, 12, 11, yy + 0.8, 15, tex)
        m.box(5.5, 0, 12, 10.5, 1.5, 15, tex)
        for x in (3, 12):
            m.box(x, 0, 12.5, x + 1, 7, 13.5, tex)
        for x in (6, 9):
            m.box(x, 0, 3, x + 1, 1, 13, tex)
            m.box(x - 0.5, 0, 2, x + 1.5, 1.5, 3, tex)
    elif pose == 'hanging':
        m.box(5, 18, 5, 11, 24, 11, skull_tex, rot=('z', 22.5, (8, 18, 8)),
              uv={'n': [0, 0, 6, 6], 'side': [6, 0, 12, 6], 'u': [0, 6, 6, 12], 'd': [6, 6, 12, 12]})
        m.box(7.5, 8, 7.5, 8.5, 18, 8.5, tex)
        for yy in (12, 13.5, 15, 16.5):
            m.box(5, yy, 6.5, 11, yy + 0.8, 9.5, tex)
        m.box(5.5, 8, 6.5, 10.5, 9.5, 9.5, tex)
        for x in (3, 12):
            m.box(x, 9, 7.5, x + 1, 17, 8.5, tex)
        for x in (6, 9):
            m.box(x, 0.5, 7.5, x + 1, 8, 8.5, tex)


def gallows_frame(m, rope_x=8, top=30):
    m.box(13, 0, 7, 15, top, 9, 'dark_oak_log')
    m.box(4, top - 2, 7, 15, top, 9, 'dark_oak_log')
    m.box(11, top - 6, 7.2, 13, top - 2, 8.8, 'dark_oak_log', rot=('z', -45, (13, top - 4, 8)))
    m.box(12, 0, 4, 16, 1, 12, 'dark_oak_planks')


def bloody(m, x1=5, z1=6, x2=11, z2=14, y=3):
    m.box(x1 + 0.2, y, z1 + 0.2, x2 - 0.2, y, z2 - 0.2, 'ag:blood', faces='u', uv=[0, 0, 16, 16])
    blood_pool(m, 1, 1, 15, 15)


LOOKS = {
    'farmer': Look('tan', 'brown', 'pants_blue'),
    'villager': Look('pale', 'green', 'pants_brown'),
    'traveler': Look('dark', 'red', 'pants_black'),
    'noble': Look('blonde', 'purple', 'pants_black'),
    'worker': Look('tan', 'gray', 'pants_blue'),
    'rotten': Look('rot', 'ag:rags', 'ag:rags'),
    'burnt': Look('burnt', 'ag:char', 'ag:char', 'ag:char'),
    'frozen': Look('frozen', 'white', 'pants_blue'),
    'drowned': Look('drown', 'green', 'pants_brown'),
    'mummy': Look('pale', 'ag:bandage', 'ag:bandage', 'ag:bandage', skin='pale'),
}
LOOKS['mummy'].face = 'ag:bandage'
LOOKS['mummy'].skin = 'ag:bandage'


# ================================================================ lying
@corpse('lying_corpse', 'Lying Corpse', 'overworld', C('leather', 'stick'))
def _(m):
    lying(m, LOOKS['farmer'])


@corpse('bloody_corpse', 'Bloody Corpse', 'bloody', C('redstone', 'stick'), gore=2)
def _(m):
    lying(m, LOOKS['traveler'])
    bloody(m)


@corpse('rotting_corpse', 'Rotting Corpse', 'horror', C('rotten_flesh', 'spider_eye'), gore=1)
def _(m):
    lying(m, LOOKS['rotten'])
    m.box(6, 3, 8, 10, 3, 12.5, 'ag:ribs', faces='u', uv=[0, 0, 4, 4.5])
    plant(m, 3, 3, 'brown_mushroom', 5, 5)


@corpse('burnt_corpse', 'Burnt Corpse', 'nether', C('charcoal', 'blaze_powder'))
def _(m):
    lying(m, LOOKS['burnt'])
    m.cross(9, 3, 9, 3, 4, 'fire_0', uv=[6.5, 9, 9.5, 13])
    m.flat(1, 0, 15, 16, 0.03, 'ag:crack', uv=[0, 0, 16, 16])


@corpse('armless_corpse', 'Armless Corpse', 'bloody', C('redstone', 'bone_meal'), gore=2)
def _(m):
    lying(m, LOOKS['worker'], missing=('right',))
    blood_pool(m, 0, 8, 7, 16)
    limb(m, (0.5, 0, 1), (3.5, 3, 9), LOOKS['worker'].sleeve, LOOKS['worker'].skin, 'z', True, rot=('y', 22.5, (2, 0, 5)))


@corpse('legless_corpse', 'Legless Corpse', 'bloody', C('redstone', 'leather_boots'), gore=2)
def _(m):
    lying(m, LOOKS['villager'], missing=('right_leg', 'left_leg'))
    blood_pool(m, 3, 0, 13, 8)


@corpse('cut_in_half', 'Cut in Half', 'bloody', C('iron_sword', 'redstone'), gore=2)
def _(m):
    lying(m, LOOKS['noble'], cut=True)


@corpse('peaceful_corpse', 'Peaceful Corpse', 'overworld', C('poppy', 'white_wool'))
def _(m):
    lying(m, LOOKS['noble'], arms='crossed')
    plant(m, 8, 1, 'poppy', 5, 7, 0)
    plant(m, 3, 15, 'lily_of_the_valley', 5, 7, 0)


@corpse('face_down_corpse', 'Face-Down Corpse', 'overworld', C('leather', 'string'))
def _(m):
    lying(m, LOOKS['traveler'], face_up=False)


@corpse('crawling_corpse', 'Crawling Corpse', 'bloody', C('redstone', 'string'), gore=2)
def _(m):
    lying(m, LOOKS['farmer'], face_up=False, arms='reach')
    m.flat(5, -4, 11, 6, 0.03, 'ag:blood_drip', uv=[0, 0, 16, 16])
    m.flat(3, 1, 13, 15, 0.03, 'ag:blood', uv=[0, 0, 16, 16])


@corpse('rotting_face_down', 'Rotting Face-Down Corpse', 'horror', C('rotten_flesh', 'string'), gore=1)
def _(m):
    lying(m, LOOKS['rotten'], face_up=False)


@corpse('drowned_corpse', 'Drowned Corpse', 'overworld', C('kelp', 'leather'))
def _(m):
    lying(m, LOOKS['drowned'])
    for (x, z) in ((2, 3), (13, 10), (4, 16)):
        m.cross(x, 0, z, 4, 7, 'kelp_plant', uv=[6, 9, 10, 16])
    m.box(5, 3, 7, 11, 3, 13, 'kelp_plant', faces='u', uv=[5, 5, 11, 11])


@corpse('frozen_corpse', 'Frozen Corpse', 'overworld', C('ice', 'snowball'))
def _(m):
    lying(m, LOOKS['frozen'])
    m.box(1, 0, -3, 15, 1, 19, 'snow')
    for (x, z, h, r) in ((2, 2, 6, ('z', 22.5)), (12.5, 9, 7, ('z', -22.5)), (3, 15, 5, ('x', 22.5)), (11, -1, 5, ('x', -22.5))):
        m.box(x, 1, z, x + 2, 1 + h, z + 2, 'blue_ice', rot=(r[0], r[1], (x + 1, 1, z + 1)))
    m.box(4, 3, 6, 12, 4, 11, 'packed_ice')


@corpse('mummy', 'Mummy', 'spooky', C('paper', 'string'))
def _(m):
    m.box(2, 0, -4, 14, 2, 20, 'sandstone_top')
    lying(m, LOOKS['mummy'], arms='crossed', y=2)
    m.box(6, 8, 15.5, 7.5, 8.05, 16.5, 'black_concrete', faces='u')
    m.box(8.5, 8, 15.5, 10, 8.05, 16.5, 'black_concrete', faces='u')


# ================================================================ sitting
@corpse('sitting_corpse', 'Sitting Corpse', 'overworld', C('oak_planks', 'leather'))
def _(m):
    sitting(m, LOOKS['farmer'])


@corpse('bloody_sitting', 'Bloody Sitting Corpse', 'bloody', C('oak_planks', 'redstone'), gore=2)
def _(m):
    sitting(m, LOOKS['worker'])
    m.box(5.2, 1, 11.9, 10.8, 7.5, 11.9, 'ag:blood_drip', faces='n', uv=[0, 0, 16, 16], rot=('x', -22.5, (8, 0, 15)))
    blood_pool(m, 2, 4, 14, 16)


@corpse('rotting_sitting', 'Rotting Sitting Corpse', 'horror', C('oak_planks', 'rotten_flesh'), gore=1)
def _(m):
    sitting(m, LOOKS['rotten'], slump=-22.5)
    m.cross(13, 0, 4, 5, 5, 'cobweb', uv=[5, 5, 11, 11])


@corpse('burnt_sitting', 'Burnt Sitting Corpse', 'nether', C('oak_planks', 'charcoal'))
def _(m):
    sitting(m, LOOKS['burnt'])
    m.flat(0, 0, 16, 16, 0.03, 'ag:crack', uv=[0, 0, 16, 16])


@corpse('dead_miner', 'Dead Miner', 'overworld', C('iron_pickaxe', 'torch'), light=10)
def _(m):
    sitting(m, Look('tan', 'gray', 'pants_blue'), slump=-22.5)
    r = ('z', -22.5, (8, 8.5, 13.5))
    m.box(4.5, 13.5, 10, 11.5, 15, 17, 'ag:cloth_yellow', rot=r)
    m.box(7, 12, 9.6, 9, 14, 10, 'glowstone', rot=r)
    rr = ('y', 22.5, (14, 0, 6))
    m.box(13.5, 0, 2, 14.5, 1, 10, 'stripped_oak_log', rot=rr)
    m.box(11, 0, 1, 17, 1.5, 3, 'iron_block', rot=rr)


@corpse('dead_knight', 'Dead Knight', 'overworld', C('iron_chestplate', 'iron_sword'))
def _(m):
    knight = Look('pale', 'minecraft:block/iron_block', 'minecraft:block/iron_block', 'minecraft:block/anvil', sleeves='minecraft:block/iron_block')
    sitting(m, knight)
    r = ('z', 22.5, (8, 8.5, 13.5))
    m.box(4.5, 8, 10, 11.5, 15, 17, 'iron_block', rot=r)
    m.box(5, 11, 9.8, 11, 12, 10, 'black_concrete', rot=r)
    m.box(2, 0, -1, 4, 1, 9, 'iron_block', rot=('y', -22.5, (3, 0, 4)))
    m.box(0.5, 0, 8, 5.5, 1, 9.5, 'gold_block', rot=('y', -22.5, (3, 0, 4)))


# ================================================================ other poses
@corpse('kneeling_corpse', 'Kneeling Corpse', 'overworld', C('leather', 'cobblestone'))
def _(m):
    kneeling(m, LOOKS['villager'])


@corpse('executed', 'Executed', 'bloody', C('iron_axe', 'redstone'), gore=2)
def _(m):
    kneeling(m, LOOKS['traveler'])
    blood_pool(m, 0, -4, 14, 8)


@corpse('hanged_corpse', 'Hanged Corpse', 'horror', C('lead', 'dark_oak_log'))
def _(m):
    gallows_frame(m)
    m.box(7.5, 24, 7.5, 8.5, 28, 8.5, 'ag:rope')
    upright(m, LOOKS['farmer'], y=2, z=6.5)


@corpse('rotting_hanged', 'Rotting Hanged Corpse', 'horror', C('lead', 'rotten_flesh'), gore=1)
def _(m):
    gallows_frame(m)
    m.box(7.5, 24, 7.5, 8.5, 28, 8.5, 'ag:rope')
    upright(m, LOOKS['rotten'], y=2, z=6.5, tilt=-22.5)
    m.cross(4, 0, 4, 5, 5, 'cobweb', uv=[5, 5, 11, 11])


@corpse('impaled_corpse', 'Impaled Corpse', 'bloody', C('pointed_dripstone', 'redstone'), gore=2)
def _(m):
    m.box(1, 0, 1, 15, 0.5, 15, 'coarse_dirt')
    m.box(7, 0.5, 7, 9, 17, 9, 'stripped_dark_oak_log')
    m.box(7.5, 17, 7.5, 8.5, 19, 8.5, 'stripped_dark_oak_log')
    draped(m, LOOKS['traveler'], y=12)
    m.box(6.98, 6, 6.98, 9.02, 17, 9.02, 'ag:blood_drip', faces='nsew', uv=[4, 0, 6, 11])
    blood_pool(m, 2, 2, 14, 14, 0.55)


@corpse('draped_corpse', 'Draped over a Fence', 'overworld', C('oak_fence', 'leather'))
def _(m):
    for x in (1, 14):
        m.box(x, 0, 7, x + 2, 12, 9, 'oak_planks')
    m.box(0, 9, 7.5, 16, 11, 8.5, 'oak_planks')
    m.box(0, 5, 7.5, 16, 7, 8.5, 'oak_planks')
    draped(m, LOOKS['worker'], y=11)


@corpse('half_buried', 'Half-Buried Corpse', 'horror', C('dirt', 'leather'), gore=1)
def _(m):
    mound(m, 'coarse_dirt', 0, 0, 16, 16, 2.5, top='rooted_dirt')
    look = LOOKS['villager']
    m.box(5, 1, 8, 11, 8, 11, look.shirt, rot=('x', -22.5, (8, 1, 11)))
    head(m, 5, 8, 6.5, look, rot=('z', 22.5, (8, 8, 9.5)))
    limb(m, (11, 4, 8), (14, 13, 11), look.sleeve, look.skin, 'y', False, rot=('z', -22.5, (12.5, 4, 9.5)))
    limb(m, (1.5, 2, 1), (4.5, 4.5, 9), look.sleeve, look.skin, 'z', True)


@corpse('rotting_half_buried', 'Rotting Half-Buried Corpse', 'horror', C('dirt', 'rotten_flesh'), gore=1)
def _(m):
    mound(m, 'coarse_dirt', 0, 0, 16, 16, 2.5, top='rooted_dirt')
    look = LOOKS['rotten']
    m.box(5, 1, 8, 11, 8, 11, look.shirt, rot=('x', 22.5, (8, 1, 11)))
    head(m, 5, 7.5, 9, look, rot=('x', 22.5, (8, 7.5, 12)))
    limb(m, (1, 1, 2), (4, 4, 10), look.sleeve, look.skin, 'z', True)
    limb(m, (12, 1, 2), (15, 4, 10), look.sleeve, look.skin, 'z', True)


@corpse('corpse_in_coffin', 'Corpse in a Coffin', 'overworld', C('dark_oak_planks', 'poppy'))
def _(m):
    m.box(2, 0, -4, 14, 1, 21, 'dark_oak_planks')
    for (x1, x2) in ((1, 2), (14, 15)):
        m.box(x1, 0, -4, x2, 5, 21, 'dark_oak_planks')
    m.box(2, 0, -5, 14, 5, -4, 'dark_oak_planks')
    m.box(2, 0, 21, 14, 5, 22, 'dark_oak_planks')
    m.box(2, 1, -4, 14, 1.05, 21, 'red_wool', faces='u')
    lying(m, LOOKS['noble'], arms='crossed', y=1)
    plant(m, 8, 13, 'poppy', 4, 6, 4.5)


@corpse('covered_body', 'Covered Body', 'simple', C('white_wool', 'iron_ingot'))
def _(m):
    for x in (3, 12):
        for z in (-2, 16):
            m.box(x, 0, z, x + 1, 6, z + 1, 'iron_block')
    m.box(2, 6, -3, 14, 7, 19, 'smooth_stone')
    sheet = Look('pale', 'ag:sheet', 'ag:sheet', 'ag:shoes')
    sheet.face = 'ag:sheet'
    sheet.skin = 'ag:sheet'
    m.box(4.5, 7, -1, 11.5, 10, 18.5, 'ag:sheet')
    m.box(5, 10, 13, 11, 12, 18, 'ag:sheet')
    m.box(5.5, 7.5, -3, 7.5, 10, -1, 'ag:shoes')
    m.box(8.5, 7.5, -3, 10.5, 10, -1, 'ag:shoes')


@corpse('bloody_sheet', 'Bloody Sheet', 'bloody', C('white_wool', 'redstone'), gore=1)
def _(m):
    m.box(1, 0, -3, 15, 0.5, 19, 'stone')
    m.box(3.5, 0.5, -1, 12.5, 3.5, 18.5, 'ag:sheet')
    m.box(5, 3.5, 13, 11, 5.5, 18, 'ag:sheet')
    m.box(4, 3.5, 3, 12, 3.5, 13, 'ag:blood', faces='u', uv=[0, 0, 16, 16])
    m.box(5.5, 0.5, -3, 7.5, 3, -1, 'ag:skin_pale')
    blood_pool(m, 0, 2, 16, 14, 0.55)


@corpse('body_bag', 'Body Bag', 'simple', C('black_wool', 'string'))
def _(m):
    m.box(4, 0, -2, 12, 3, 18, 'ag:bodybag')
    m.box(5, 3, 12.5, 11, 5, 17.5, 'ag:bodybag')
    m.box(4.5, 3, 3, 11.5, 4, 11, 'ag:bodybag')
    m.box(5, 3, -1.5, 7.5, 4.5, 0.5, 'ag:bodybag')
    m.box(8.5, 3, -1.5, 11, 4.5, 0.5, 'ag:bodybag')


# ================================================================ skeletons (inspired by graveyard mods' skeleton decorations)
@corpse('lying_skeleton', 'Lying Skeleton', 'spooky', C('bone', 'skeleton_skull'))
def _(m):
    skeleton(m)


@corpse('sitting_skeleton', 'Sitting Skeleton', 'spooky', C('bone', 'oak_planks'))
def _(m):
    skeleton(m, pose='sitting')


@corpse('hanging_skeleton', 'Hanging Skeleton', 'spooky', C('bone', 'chain'))
def _(m):
    gallows_frame(m)
    chain(m, 8, 8, 24, 28)
    skeleton(m, pose='hanging')


@corpse('wither_skeleton_remains', 'Wither Skeleton Remains', 'nether', C('wither_skeleton_skull', 'coal'))
def _(m):
    skeleton(m, tex='ag:wither_bone', skull_tex='ag:wither_skull')
    m.box(12, 0, 0, 13.5, 1, 12, 'stone', rot=('y', 22.5, (12.75, 0, 6)))
    m.box(10, 0, 9.5, 16, 1.5, 11, 'polished_blackstone', rot=('y', 22.5, (12.75, 0, 6)))


@corpse('wither_sitting', 'Sitting Wither Skeleton', 'nether', C('wither_skeleton_skull', 'blackstone'))
def _(m):
    skeleton(m, tex='ag:wither_bone', skull_tex='ag:wither_skull', pose='sitting')


@corpse('chained_skeleton', 'Chained Skeleton', 'spooky', C('bone', 'iron_bars'))
def _(m):
    m.box(0, 0, 15, 16, 16, 16, 'stone_bricks')
    skeleton(m, pose='sitting')
    for x in (3, 13):
        chain(m, x, 14.5, 6, 14)


@corpse('skeleton_in_coffin', 'Skeleton in a Coffin', 'spooky', C('dark_oak_planks', 'bone'))
def _(m):
    m.box(2, 0, -4, 14, 1, 21, 'spruce_planks')
    for (x1, x2) in ((1, 2), (14, 15)):
        m.box(x1, 0, -4, x2, 5, 21, 'spruce_planks')
    m.box(2, 0, -5, 14, 5, -4, 'spruce_planks')
    m.box(2, 0, 21, 14, 5, 22, 'spruce_planks')
    for el in []:
        pass
    sk = Model()
    skeleton(sk)
    for el in sk.elements:
        a, b = el['from'], el['to']
        el['from'] = (a[0], a[1] + 1, a[2])
        el['to'] = (b[0], b[1] + 1, b[2])
        if 'rot' in el:
            ax, ang, o = el['rot']
            el['rot'] = (ax, ang, (o[0], o[1] + 1, o[2]))
        m.elements.append(el)
    m.cross(3, 1, 2, 4, 4, 'cobweb', uv=[6, 6, 10, 10])


# ================================================================ themed
@corpse('void_touched', 'Void-Touched Corpse', 'end', C('ender_pearl', 'chorus_fruit'), light=5)
def _(m):
    look = Look('pale', 'purple', 'pants_black', skin='frozen')
    lying(m, look)
    m.box(4, 0, -3, 12, 0.5, 19, 'end_stone')
    for (x, z, h) in ((2, 2, 7), (13, 12, 9)):
        m.box(x - 1, 0.5, z - 1, x + 2, 0.5 + h, z + 2, 'chorus_plant')
        m.box(x - 1.5, 0.5 + h, z - 1.5, x + 2.5, 3.5 + h, z + 2.5, 'chorus_flower')


@corpse('fallen_angel', 'Fallen Angel', 'aether', C('feather', 'gold_ingot'), light=6)
def _(m):
    look = Look('pale', 'white', 'ag:cloth_white', 'ag:cloth_white')
    for (x1, x2, a) in ((-5, 5, 22.5), (11, 21, -22.5)):
        m.box(x1, 0, 8, x2, 1, 18, 'ag:feather', rot=('y', a, ((x1 + x2) / 2, 0, 13)))
    lying(m, look, arms='crossed')
    m.box(4, 6.2, 15, 12, 6.8, 16, 'gold_block')
    m.box(4, 6.2, 19, 12, 6.8, 20, 'gold_block')
    m.box(4, 6.2, 16, 5, 6.8, 19, 'gold_block')
    m.box(11, 6.2, 16, 12, 6.8, 19, 'gold_block')


@corpse('witch_corpse', 'Dead Witch', 'spooky', C('glass_bottle', 'purple_wool'))
def _(m):
    look = Look('rot', 'purple', 'pants_black', skin='drown')
    lying(m, look)
    m.box(4, 0, 19, 12, 1, 25, 'black_wool')
    m.box(5.5, 1, 20, 10.5, 4, 24, 'black_wool', rot=('x', 22.5, (8, 1, 22)))
    m.box(2, 0, 0, 4, 3, 2, 'purple_stained_glass')
    m.box(2.5, 3, 0.5, 3.5, 4, 1.5, 'glass')
    m.flat(12, 0, 16, 5, 0.03, 'ag:ectoplasm', uv=[0, 0, 4, 5])


@corpse('pile_of_bodies', 'Pile of Bodies', 'horror', C('rotten_flesh', 'rotten_flesh', flesh='bone_block'), gore=2)
def _(m):
    a = Model()
    lying(a, LOOKS['farmer'])
    b = Model()
    lying(b, LOOKS['rotten'], face_up=False)
    for el in a.elements:
        el['rot'] = el.get('rot') or ('y', 22.5, (8, 0, 8))
        m.elements.append(el)
    for el in b.elements:
        el['from'] = (el['from'][0], el['from'][1] + 3, el['from'][2])
        el['to'] = (el['to'][0], el['to'][1] + 3, el['to'][2])
        if 'rot' in el:
            ax, ang, o = el['rot']
            el['rot'] = (ax, ang, (o[0], o[1] + 3, o[2]))
        else:
            el['rot'] = ('y', -22.5, (8, 3, 8))
        m.elements.append(el)
    blood_pool(m, 0, 0, 16, 16)


# ================================================================ characters
@corpse('fallen_adventurer', 'Fallen Adventurer', 'overworld', C('iron_sword', 'leather'))
def _(m):
    lying(m, Look('tan', 'green', 'pants_brown'))
    m.box(12.5, 0, 15, 17, 5, 20, 'ag:cloth_brown')
    m.box(13, 5, 15.5, 16.5, 6, 19.5, 'ag:cloth_brown')
    m.box(0, 0, 0, 1.5, 1, 9, 'iron_block', rot=('y', 22.5, (1, 0, 5)))
    m.box(-1.5, 0, 8.5, 3, 1.5, 10, 'gold_block', rot=('y', 22.5, (1, 0, 5)))


@corpse('dead_farmer', 'Dead Farmer', 'overworld', C('wheat', 'iron_hoe'))
def _(m):
    lying(m, Look('tan', 'yellow', 'pants_blue'))
    m.box(13, 0, 14, 19, 5, 21, {'side': 'hay_block_side', 'top': 'hay_block_top'}, uv={'side': [0, 0, 6, 5], 'u': [0, 0, 6, 7]})
    m.box(0.5, 0, 0, 1.5, 1, 12, 'stripped_oak_log', rot=('y', -22.5, (1, 0, 6)))
    m.box(-0.5, 0, 11, 3, 1, 12.5, 'iron_block', rot=('y', -22.5, (1, 0, 6)))


@corpse('lost_explorer', 'Lost Explorer', 'overworld', C('map', 'lantern'), light=12)
def _(m):
    lying(m, Look('blonde', 'brown', 'pants_black'), face_up=False)
    from styles import lantern
    lantern(m, 14, -4, 0)
    m.flat(0, 1, 6, 6, 0.05, 'ag:sheet', uv=[0, 0, 6, 5])


@corpse('slain_noble', 'Slain Noble', 'bloody', C('gold_ingot', 'redstone'), gore=2)
def _(m):
    lying(m, LOOKS['noble'])
    bloody(m)
    for (x, z) in ((13, 18), (14.5, 18), (16, 18), (13, 19.5), (16, 19.5)):
        m.box(x, 0, z, x + 1, 2, z + 1, 'gold_block')
    m.box(13, 0, 18, 17, 1, 21, 'gold_block')


@corpse('bedroll_corpse', 'Died in Their Sleep', 'simple', C('red_wool', 'candle'), light=6)
def _(m):
    m.box(2, 0, -3, 14, 0.5, 21, 'red_wool')
    m.box(4, 0.5, 15, 12, 2, 20, 'white_wool')
    lying(m, Look('pale', 'white', 'pants_blue'), y=0.5)
    m.box(3.5, 3.5, 0, 12.5, 4, 11, 'red_wool')
    candle(m, 14.5, 17, 0, 3)


@corpse('grave_digger', 'Grave Digger', 'horror', C('iron_shovel', 'cobblestone'))
def _(m):
    m.box(2, 0, 15, 14, 12, 17, 'cobblestone')
    m.box(3, 12, 15, 13, 13, 17, 'cobblestone')
    sitting(m, Look('dark', 'black', 'pants_black'), slump=-22.5)
    r = ('z', 22.5, (15, 0, 6))
    m.box(14.5, 0, 5.5, 15.5, 12, 6.5, 'stripped_spruce_log', rot=r)
    m.box(13.5, 11, 5, 16.5, 14, 7, 'iron_block', rot=r)
    m.box(0, 0, 4, 5, 2, 10, 'coarse_dirt')
