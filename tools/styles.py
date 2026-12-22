"""Every grave style: its model, theme, light, gore level and crafting recipe.

Order matters: a style's position is saved in worlds, so new styles are only ever added at the end.
"""
from models import Model

STYLES = []


def style(key, name, theme, recipe, light=0, gore=0, head=True):
    def wrap(fn):
        STYLES.append(dict(key=key, name=name, theme=theme, recipe=recipe, light=light, gore=gore, head=head, build=fn))
        return fn
    return wrap


def R(pattern, keys):
    return (pattern.split('|'), {k: ('minecraft:' + v if ':' not in v else v) for k, v in keys.items()})


# ---------------------------------------------------------------- pieces
ENGRAVE = {'rip': (0, 0, 9, 5), 'cross': (10, 0, 15, 7), 'skull': (0, 6, 5, 11), 'rune': (6, 6, 9, 15),
           'star': (10, 8, 15, 13), 'lines': (0, 12, 9, 16), 'heart': (10, 13, 15, 16)}


def engrave(m, what, cx, y, z, tex='ag:engrave', side='n'):
    """A carving centred on cx, bottom at y, on the north face at depth z (or the south face)."""
    u1, v1, u2, v2 = ENGRAVE[what]
    w, h = u2 - u1, v2 - v1
    m.box(cx - w / 2, y, z, cx + w / 2, y + h, z, tex, faces=side, uv=[u1, v1, u2, v2])


def mound(m, tex, x1=2, z1=1, x2=14, z2=14, h=1.5, top=None, side=None):
    t = {'top': top or tex, 'side': side or tex, 'bottom': tex}
    m.box(x1, 0, z1, x2, h * 0.6, z2, t)
    m.box(x1 + 1, 0, z1 + 1, x2 - 1, h, z2 - 1, t)


def headstone(m, tex, x1=3, x2=13, y=1, h=11, z1=10, z2=12, steps=2, rot=None):
    m.box(x1, y, z1, x2, y + h, z2, tex, rot=rot)
    for i in range(1, steps + 1):
        m.box(x1 + i, y + h, z1, x2 - i, y + h + i, z2, tex, rot=rot)


def skull(m, x, y, z, small=False, tex='ag:skull', rot=None, size=None):
    """A detailed skull facing north: rounded cranium with sutures, two round eye sockets, a heart-shaped nose hole,
    cheekbones and arches, upper teeth, a lower jaw with chin, hinges and teeth. Takes a 6x6x6 space (4x4x4 when small)."""
    wither = 'wither' in tex
    bone = 'ag:wither_skull_bone' if wither else 'ag:skull_bone'
    tooth = 'ag:wither_tooth' if wither else 'ag:tooth'
    dark = 'black_concrete' if wither else 'ag:skull_dark'
    k = size / 6 if size else (4 / 6 if small else 1.0)

    def b(x1, y1, z1, x2, y2, z2, t, faces='nsewud'):
        m.box(x + x1 * k, y + y1 * k, z + z1 * k, x + x2 * k, y + y2 * k, z + z2 * k, t, faces=faces, rot=rot)

    # cranium, built in rounded layers
    b(0.35, 2.6, 1.6, 5.65, 5.6, 5.7, bone)
    b(0.75, 5.6, 1.8, 5.25, 6.2, 5.4, bone)
    b(1.4, 6.2, 2.3, 4.6, 6.6, 4.9, bone)
    b(0.9, 2.9, 5.7, 5.1, 5.3, 6.15, bone)       # back of the head
    b(1.6, 3.3, 6.15, 4.4, 4.9, 6.35, bone)
    b(0.1, 3.0, 2.2, 0.35, 5.0, 5.2, bone)       # sides over the ears
    b(5.65, 3.0, 2.2, 5.9, 5.0, 5.2, bone)
    # forehead and brow
    b(0.6, 4.25, 0.85, 5.4, 5.75, 1.6, bone)
    b(1.0, 5.75, 1.15, 5.0, 6.05, 1.8, bone)
    b(0.65, 4.2, 0.5, 2.55, 4.6, 1.0, bone)      # brow ridges
    b(3.45, 4.2, 0.5, 5.35, 4.6, 1.0, bone)
    # eye sockets: dark backs, then rims with rounded corners
    b(0.85, 2.55, 1.15, 2.55, 4.25, 1.6, dark)
    b(3.45, 2.55, 1.15, 5.15, 4.25, 1.6, dark)
    b(0.45, 2.3, 0.7, 0.85, 4.25, 1.6, bone)     # outer rims
    b(5.15, 2.3, 0.7, 5.55, 4.25, 1.6, bone)
    b(2.55, 2.3, 0.75, 3.45, 4.25, 1.6, bone)    # bridge of the nose between the eyes
    for cx in (0.85, 2.15, 3.45, 4.75):          # round the socket corners
        b(cx, 3.9, 0.9, cx + 0.4, 4.25, 1.6, bone)
        b(cx, 2.55, 0.9, cx + 0.4, 2.85, 1.6, bone)
    # cheekbones, arches, mastoids
    b(0.3, 1.75, 0.75, 2.25, 2.55, 1.9, bone)
    b(3.75, 1.75, 0.75, 5.7, 2.55, 1.9, bone)
    b(-0.05, 1.9, 1.9, 0.45, 2.5, 4.1, bone)
    b(5.55, 1.9, 1.9, 6.05, 2.5, 4.1, bone)
    b(0.35, 1.5, 4.1, 0.95, 2.6, 4.7, bone)
    b(5.05, 1.5, 4.1, 5.65, 2.6, 4.7, bone)
    # nose: a dark hole shaped like an upside-down heart
    b(2.45, 1.75, 1.0, 3.55, 2.3, 1.6, dark)
    b(2.7, 2.3, 1.0, 3.3, 2.6, 1.6, dark)
    b(2.25, 1.75, 0.8, 2.45, 2.55, 1.6, bone)
    b(3.55, 1.75, 0.8, 3.75, 2.55, 1.6, bone)
    b(2.95, 1.75, 0.9, 3.05, 2.3, 1.2, bone)     # little ridge in the middle
    # upper jaw and teeth, with dark gaps between them
    b(1.25, 1.2, 0.7, 4.75, 1.75, 2.6, bone)
    b(1.0, 1.2, 2.6, 5.0, 2.6, 5.7, bone)        # underside of the skull
    b(1.45, 0.62, 0.95, 4.55, 1.2, 1.1, dark)
    for i in range(8):
        b(1.5 + i * 0.385, 0.65, 0.6, 1.82 + i * 0.385, 1.2, 1.0, tooth)
    # lower jaw: chin, sides going back, hinges up to the skull
    b(1.6, 0.0, 0.7, 4.4, 0.6, 1.5, bone)
    b(2.4, -0.05, 0.5, 3.6, 0.45, 0.75, bone)    # chin
    b(1.1, 0.0, 1.0, 1.6, 0.65, 3.5, bone)
    b(4.4, 0.0, 1.0, 4.9, 0.65, 3.5, bone)
    b(1.0, 0.0, 3.0, 1.5, 2.0, 3.8, bone)
    b(4.5, 0.0, 3.0, 5.0, 2.0, 3.8, bone)
    for i in range(7):
        b(1.72 + i * 0.385, 0.6, 0.85, 2.04 + i * 0.385, 0.98, 1.2, tooth)


def candle(m, x, z, y=0, h=4, color='', lit=True):
    c = (color + '_candle') if color else 'candle'
    m.box(x, y, z, x + 2, y + h, z + 2, c, faces='nsewu',
          uv={'side': [0, 8, 2, 8 + min(h, 6)], 'u': [0, 6, 2, 8]})
    m.box(x + 0.5, y + h, z + 1, x + 1.5, y + h + 2, z + 1, c + ('_lit' if lit else ''), faces='ns', uv=[0, 5, 1, 7])
    m.box(x + 1, y + h, z + 0.5, x + 1, y + h + 2, z + 1.5, c + ('_lit' if lit else ''), faces='ew', uv=[0, 5, 1, 7])


def torch(m, x, z, y=0, tex='torch'):
    m.box(x, y, z, x + 2, y + 10, z + 2, tex, faces='nsewu', uv={'side': [7, 6, 9, 16], 'u': [7, 6, 9, 8]})


def lantern(m, x, z, y=0, tex='lantern', hang=False):
    m.box(x, y, z, x + 6, y + 7, z + 6, tex, uv={'side': [0, 2, 6, 9], 'u': [0, 9, 6, 15], 'd': [0, 9, 6, 15]})
    m.box(x + 1, y + 7, z + 1, x + 5, y + 9, z + 5, tex, uv={'side': [1, 0, 5, 2], 'u': [1, 10, 5, 14], 'd': [1, 10, 5, 14]})
    if hang:
        m.box(x + 2, y + 9, z + 3, x + 4, y + 11, z + 3, tex, faces='ns', uv=[11, 1, 13, 3])


def chain(m, x, z, y1, y2):
    h = y2 - y1
    m.box(x - 1.5, y1, z, x + 1.5, y2, z, 'chain', faces='ns', uv=[0, 16 - h, 3, 16], rot=('y', 45, (x, y1, z)))
    m.box(x - 1.5, y1, z, x + 1.5, y2, z, 'chain', faces='ns', uv=[3, 16 - h, 6, 16], rot=('y', -45, (x, y1, z)))


def plant(m, x, z, tex, w=8, h=10, y=0):
    """A flower or small plant (uses the bottom-centre of the texture at 1:1)."""
    m.cross(x, y, z, w, h, tex, uv=[8 - w / 2, 16 - h, 8 + w / 2, 16])


def sword(m, x, y, z, rot=None, blade='iron_block', guard='gold_block', grip='dark_oak_log', along='z'):
    """An upright sword, point down at y."""
    m.box(x - 1, y, z - 0.5, x + 1, y + 9, z + 0.5, blade, rot=rot)
    if along == 'z':
        m.box(x - 3, y + 9, z - 1, x + 3, y + 10, z + 1, guard, rot=rot)
    else:
        m.box(x - 1, y + 9, z - 3, x + 1, y + 10, z + 3, guard, rot=rot)
    m.box(x - 0.5, y + 10, z - 0.5, x + 0.5, y + 13, z + 0.5, grip, rot=rot)
    m.box(x - 1, y + 13, z - 1, x + 1, y + 14, z + 1, guard, rot=rot)


def finger(m, x, y, z, h, tex, rot=None):
    m.box(x, y, z, x + 1, y + h, z + 1, tex, rot=rot)


def hand(m, x, z, y=0, arm=7, skin='ag:zombie_skin', sleeve='ag:rags', lean=None):
    """An arm reaching out of the ground, palm facing north, fingers curled like claws. x,z is the arm's south-west corner."""
    r = ('z', lean, (x + 1.5, y, z + 1.5)) if lean else None
    nail = 'ag:tooth'

    def b(x1, y1, z1, x2, y2, z2, t):
        m.box(x + x1, y + y1, z + z1, x + x2, y + y2, z + z2, t, rot=r)

    # forearm, a little narrower at the wrist, with the wrist bone showing
    b(0.2, 0, 0.45, 2.8, arm - 1, 2.55, skin)
    b(0.4, arm - 1, 0.6, 2.6, arm, 2.4, skin)
    b(2.6, arm - 1.2, 1.2, 2.85, arm - 0.4, 1.8, skin)
    # torn sleeve with ragged strips
    b(-0.3, 0, 0.0, 3.3, 2.6, 3.0, sleeve)
    for sx, sh in ((-0.3, 3.3), (1.2, 3.0), (2.6, 3.6)):
        b(sx, 2.6, 0.0, sx + 0.7, sh, 0.3, sleeve)
    b(0.5, 2.6, 2.7, 1.3, 3.2, 3.0, sleeve)
    # palm and the knuckles on the back of the hand
    t = arm
    b(-0.2, t, 0.75, 3.2, t + 2.6, 2.25, skin)
    for i in range(4):
        b(-0.15 + i * 0.85, t + 2.1, 2.25, 0.55 + i * 0.85, t + 2.7, 2.5, skin)
    # fingers: three segments each, bending forward, nails on the tips
    for i, ln in enumerate((2.4, 2.8, 2.6, 1.9)):
        fx = -0.15 + i * 0.85
        seg = ln / 3
        y0 = t + 2.6
        b(fx, y0, 0.95, fx + 0.7, y0 + seg, 1.95, skin)
        b(fx + 0.02, y0 + seg, 0.55, fx + 0.68, y0 + seg * 2, 1.5, skin)
        b(fx + 0.05, y0 + seg * 2, 0.1, fx + 0.65, y0 + ln, 1.0, skin)
        b(fx + 0.1, y0 + ln - 0.5, 1.0, fx + 0.6, y0 + ln - 0.05, 1.1, nail)
        b(fx + 0.1, y0 + seg * 0.4, 1.95, fx + 0.6, y0 + seg * 0.6, 2.05, skin)   # finger joint crease
    # thumb, sticking out to the side and up
    b(3.2, t + 0.3, 0.9, 3.9, t + 1.6, 1.9, skin)
    b(3.6, t + 1.4, 0.7, 4.3, t + 2.4, 1.7, skin)
    b(3.9, t + 2.3, 0.45, 4.5, t + 3.1, 1.35, skin)
    b(3.95, t + 2.75, 1.35, 4.45, t + 3.05, 1.45, nail)


def bony_hand(m, x, z, y=0, arm=6):
    """A skeleton arm reaching out of the ground: two forearm bones, wrist bones, knuckle bones and jointed fingers."""
    t_ = 'ag:bone'

    def b(x1, y1, z1, x2, y2, z2):
        m.box(x + x1, y + y1, z + z1, x + x2, y + y2, z + z2, t_)

    # radius and ulna, with the knobs at the wrist
    b(0.4, 0, 0.6, 1.1, arm, 1.3)
    b(1.6, 0, 0.7, 2.3, arm, 1.4)
    b(0.25, arm - 0.8, 0.45, 1.25, arm, 1.45)
    b(1.45, arm - 0.8, 0.55, 2.45, arm, 1.55)
    b(0.3, 0, 0.5, 2.4, 0.6, 1.6)
    # wrist bones
    t = arm
    b(0.2, t, 0.6, 2.5, t + 0.6, 1.5)
    b(0.5, t + 0.6, 0.65, 1.3, t + 1.0, 1.45)
    b(1.4, t + 0.6, 0.65, 2.2, t + 1.0, 1.45)
    # knuckle bones fanning out, then three jointed bones per finger
    for i, ln in enumerate((2.2, 2.6, 2.4, 1.8)):
        fx = -0.25 + i * 0.85
        b(fx + 0.2, t + 1.0, 0.8, fx + 0.5, t + 2.4, 1.2)
        b(fx + 0.1, t + 2.3, 0.7, fx + 0.6, t + 2.65, 1.3)          # knuckle
        seg = ln / 3
        y0 = t + 2.65
        b(fx + 0.17, y0, 0.75, fx + 0.53, y0 + seg, 1.15)
        b(fx + 0.12, y0 + seg - 0.1, 0.6, fx + 0.58, y0 + seg + 0.15, 1.15)   # joint
        b(fx + 0.17, y0 + seg, 0.4, fx + 0.53, y0 + seg * 2, 0.8)
        b(fx + 0.12, y0 + seg * 2 - 0.1, 0.25, fx + 0.58, y0 + seg * 2 + 0.15, 0.8)
        b(fx + 0.2, y0 + seg * 2, 0.05, fx + 0.5, y0 + ln, 0.45)
    # thumb
    b(2.4, t + 0.6, 0.8, 2.8, t + 1.6, 1.2)
    b(2.65, t + 1.5, 0.7, 3.15, t + 1.85, 1.3)
    b(2.75, t + 1.85, 0.65, 3.1, t + 2.6, 1.05)
    b(2.95, t + 2.6, 0.45, 3.25, t + 3.2, 0.85)


def blood_pool(m, x1, z1, x2, z2, y=0.05):
    m.flat(x1, z1, x2, z2, y, 'ag:blood_pool', uv=[0, 0, 16, 16])


def blood_on(m, x1, y1, x2, y2, z, side='n'):
    m.box(x1, y1, z, x2, y2, z, 'ag:blood_drip', faces=side, uv=[0, 0, 16, 16])


def wings(m, cx, y, z, tex='ag:feather', span=6, h=9):
    m.box(cx - 1 - span, y, z, cx - 1, y + h, z + 1, tex, rot=('y', -22.5, (cx - 1, y, z)))
    m.box(cx - 1 - span + 1, y - 2, z, cx - 1, y, z + 1, tex, rot=('y', -22.5, (cx - 1, y, z)))
    m.box(cx + 1, y, z, cx + 1 + span, y + h, z + 1, tex, rot=('y', 22.5, (cx + 1, y, z)))
    m.box(cx + 1, y - 2, z, cx + 1 + span - 1, y, z + 1, tex, rot=('y', 22.5, (cx + 1, y, z)))


def halo(m, cx, y, cz, tex='gold_block'):
    m.box(cx - 3, y, cz - 3, cx + 3, y + 1, cz - 2, tex)
    m.box(cx - 3, y, cz + 2, cx + 3, y + 1, cz + 3, tex)
    m.box(cx - 3, y, cz - 2, cx - 2, y + 1, cz + 2, tex)
    m.box(cx + 2, y, cz - 2, cx + 3, y + 1, cz + 2, tex)


def crystal(m, x, z, y, h, tex, lean=None, w=2):
    rot = (lean[0], lean[1], (x + w / 2, y, z + w / 2)) if lean else None
    m.box(x, y, z, x + w, y + h, z + w, tex, rot=rot)
    m.box(x + w / 4, y + h, z + w / 4, x + w * 3 / 4, y + h + w, z + w * 3 / 4, tex, rot=rot)


def rubble(m, pts, tex):
    for i, (x, z, s) in enumerate(pts):
        m.box(x, 0, z, x + s, s * 0.7, z + s, tex, rot=('y', (22.5, -22.5, 45, 0)[i % 4], (x + s / 2, 0, z + s / 2)))


# ================================================================ OVERWORLD (the data pack ones first)
@style('wooden_cross', 'Wooden Cross', 'overworld', R(' S |SBS| D ', {'S': 'stick', 'B': 'bone', 'D': 'coarse_dirt'}))
def _(m):
    mound(m, 'coarse_dirt', 3, 1, 13, 14, 1.5, top='rooted_dirt')
    t = {'side': 'spruce_log', 'top': 'spruce_log_top', 'bottom': 'spruce_log_top'}
    m.box(7, 1, 10, 9, 16, 12, t)
    m.box(3, 10, 10, 13, 12, 12, t)
    for x1, y1, x2, y2 in ((5, 8, 11, 9), (5, 13, 11, 14), (5, 9, 6, 13), (10, 9, 11, 13)):
        m.box(x1, y1, 9.2, x2, y2, 10, 'azalea_leaves')
    m.box(7.5, 12.5, 9, 8.5, 13.5, 9.2, 'poppy', faces='n', uv=[7, 6, 8, 7])
    plant(m, 4.5, 4, 'poppy', 6, 8)


@style('headstone', 'Headstone', 'overworld', R(' S | S |BSB', {'S': 'stone', 'B': 'bone'}))
def _(m):
    mound(m, 'rooted_dirt', 2, 1, 14, 14, 1.2, top='podzol_top', side='rooted_dirt')
    m.box(2, 1, 9, 14, 2, 13, 'stone_bricks')
    headstone(m, 'stone', 3, 13, 2, 10, 10, 12, 2)
    engrave(m, 'rip', 8, 7.5, 9.99)
    engrave(m, 'lines', 8, 3, 9.99)
    plant(m, 4, 4, 'dandelion', 6, 8)
    plant(m, 12, 5, 'cornflower', 6, 9)


@style('mossy_tombstone', 'Mossy Tombstone', 'overworld', R(' M | M |BVB', {'M': 'mossy_cobblestone', 'B': 'bone', 'V': 'vine'}))
def _(m):
    mound(m, 'moss_block', 2, 1, 14, 14, 1.2, side='rooted_dirt')
    r = ('x', 22.5, (8, 1, 11))
    m.box(3, 1, 10, 13, 12, 12, 'mossy_stone_bricks', rot=r)
    m.box(4, 12, 10, 12, 13, 12, 'mossy_stone_bricks', rot=r)
    m.box(3, 11.5, 9.6, 9, 12.2, 12.4, 'moss_block', rot=r)
    m.box(4, 3, 9.99, 12, 11, 9.99, 'ag:crack', faces='n', uv=[0, 4, 8, 12], rot=r)
    rubble(m, [(3, 2, 2), (11, 3, 2), (12, 6, 1.5)], 'mossy_cobblestone')
    plant(m, 6, 3.5, 'brown_mushroom', 6, 6, 1.2)


@style('coffin', 'Coffin', 'overworld', R('PPP|PBP|PPP', {'P': 'dark_oak_planks', 'B': 'bone'}))
def _(m):
    m.box(4, 0, 1, 12, 5, 15, 'dark_oak_planks')
    m.box(3, 0, 9, 13, 5, 13, 'dark_oak_planks')
    m.box(3.5, 5, 1.5, 12.5, 6, 14.5, 'stripped_dark_oak_log')
    m.box(2.5, 5, 8.5, 13.5, 6, 13.5, 'stripped_dark_oak_log')
    m.box(7.5, 6, 4, 8.5, 6.3, 13, 'gold_block')
    m.box(5.5, 6, 9.5, 10.5, 6.3, 10.5, 'gold_block')
    for z in (4, 11):
        m.box(2.3, 2, z, 3, 3, z + 2, 'iron_block')
        m.box(13, 2, z, 13.7, 3, z + 2, 'iron_block')


@style('nether_tombstone', 'Nether Tombstone', 'nether', R(' K | K |BSB', {'K': 'blackstone', 'B': 'bone', 'S': 'soul_sand'}), light=10)
def _(m):
    mound(m, 'soul_soil', 2, 1, 14, 14, 1.2)
    m.box(2, 1, 9, 14, 2.5, 13, 'polished_blackstone_bricks')
    headstone(m, 'polished_blackstone', 3, 13, 2.5, 10, 10, 12, 2)
    m.box(3, 2.5, 9.6, 13, 3.5, 10, 'gilded_blackstone')
    engrave(m, 'skull', 8, 8.6, 9.99, 'ag:engrave_gold')
    engrave(m, 'rip', 8, 3.6, 9.99, 'ag:engrave_gold')
    for x in (3.5, 12.5):
        m.box(x - 1.5, 1.2, 2.5, x + 1.5, 2.2, 5.5, 'soul_soil')
        m.cross(x, 2.2, 4, 3, 4, 'soul_fire_0', uv=[6.5, 9, 9.5, 13])


@style('end_obelisk', 'End Obelisk', 'end', R(' P | P |BEB', {'P': 'purpur_pillar', 'B': 'bone', 'E': 'end_stone_bricks'}), light=6)
def _(m):
    m.box(2, 0, 2, 14, 2, 14, 'end_stone_bricks')
    m.box(4, 2, 4, 12, 4, 12, 'end_stone_bricks')
    m.box(6, 4, 6, 10, 22, 10, {'side': 'purpur_pillar', 'top': 'purpur_pillar_top', 'bottom': 'purpur_pillar_top'})
    m.box(6.5, 22, 6.5, 9.5, 24, 9.5, 'purpur_block')
    m.box(7.25, 24, 7.25, 8.75, 26, 8.75, 'end_rod', uv=[0, 0, 1.5, 2])
    engrave(m, 'star', 8, 14, 5.99, 'ag:engrave_glow')
    engrave(m, 'rune', 8, 4.5, 5.99, 'ag:engrave_glow')


# ---------------------------------------------------------------- more overworld
@style('celtic_cross', 'Celtic Cross', 'overworld', R(' S |SBS| C ', {'S': 'stone', 'B': 'bone', 'C': 'chiseled_stone_bricks'}))
def _(m):
    m.box(3, 0, 8, 13, 2, 14, 'chiseled_stone_bricks')
    m.box(4.5, 2, 9, 11.5, 4, 13, 'stone_bricks')
    m.box(6.5, 4, 10, 9.5, 22, 12, 'stone')
    m.box(2, 14, 10, 14, 17, 12, 'stone')
    for (x1, y1, x2, y2) in ((4, 11, 6.5, 12), (9.5, 11, 12, 12), (4, 19, 6.5, 20), (9.5, 19, 12, 20),
                             (3, 12, 4, 14), (12, 12, 13, 14), (3, 17, 4, 19), (12, 17, 13, 19)):
        m.box(x1, y1, 10.3, x2, y2, 11.7, 'stone')
    engrave(m, 'rune', 8, 4.5, 9.99)
    engrave(m, 'cross', 8, 14.5, 9.99)


@style('stone_angel', 'Stone Angel', 'overworld', R('FCF| C |BSB', {'F': 'feather', 'C': 'calcite', 'B': 'bone', 'S': 'stone_bricks'}))
def _(m):
    m.box(3, 0, 6, 13, 2, 14, 'stone_bricks')
    m.box(4, 2, 7, 12, 6, 13, 'polished_andesite')
    engrave(m, 'lines', 8, 2.5, 6.99)
    m.box(6, 6, 8, 10, 14, 11, 'calcite')
    m.box(5.5, 6, 7.5, 10.5, 8, 11.5, 'calcite')
    m.box(6.5, 14, 8, 9.5, 17, 11, 'calcite')
    m.box(7, 11, 6.5, 9, 13.5, 8, 'calcite')
    wings(m, 8, 9, 11, 'calcite', 6, 8)
    halo(m, 8, 17.8, 9.5)


@style('grand_obelisk', 'Grand Obelisk', 'overworld', R(' A | A |BSB', {'A': 'polished_andesite', 'B': 'bone', 'S': 'stone_bricks'}))
def _(m):
    m.box(1, 0, 1, 15, 2, 15, 'stone_bricks')
    m.box(3, 2, 3, 13, 4, 13, 'stone_bricks')
    m.box(5, 4, 5, 11, 7, 11, 'polished_andesite')
    m.box(6, 7, 6, 10, 26, 10, 'polished_andesite')
    m.box(6.5, 26, 6.5, 9.5, 28, 9.5, 'polished_andesite')
    m.box(7.25, 28, 7.25, 8.75, 29.5, 8.75, 'gold_block')
    engrave(m, 'cross', 8, 16, 5.99)
    engrave(m, 'rip', 8, 8, 5.99)


@style('mausoleum', 'Mausoleum', 'overworld', R('DDD|QBQ|SSS', {'D': 'deepslate_tiles', 'Q': 'quartz_pillar', 'B': 'bone', 'S': 'stone_bricks'}))
def _(m):
    m.box(0, 0, 1, 16, 1, 16, 'stone_bricks')
    m.box(2, 1, 5, 14, 12, 15, 'stone_bricks')
    for x in (1, 13):
        m.box(x, 1, 2, x + 2, 12, 4, {'side': 'quartz_pillar', 'top': 'quartz_pillar_top', 'bottom': 'quartz_pillar_top'})
    m.box(0, 12, 1, 16, 13, 16, 'deepslate_tiles')
    m.box(1, 13, 1, 15, 14, 16, 'deepslate_tiles')
    m.box(3, 14, 1, 13, 15, 16, 'deepslate_tiles')
    m.box(5, 15, 1, 11, 16, 16, 'deepslate_tiles')
    m.box(7, 16, 1, 9, 17, 16, 'deepslate_tiles')
    m.box(5, 1, 4.9, 11, 9, 5, 'black_concrete', faces='n')
    m.box(5, 1, 4.6, 11, 9, 4.6, 'iron_bars', faces='ns', uv=[2, 7, 8, 15])
    m.box(4.5, 9, 4.5, 11.5, 10, 5, 'polished_andesite')
    engrave(m, 'cross', 8, 13.9, 0.99, 'ag:engrave_light')
    m.box(5, 0.5, 0, 11, 1, 1, 'stone_bricks')


@style('fenced_grave', 'Fenced Grave', 'overworld', R('I I|IBI|PSP', {'I': 'iron_bars', 'B': 'bone', 'P': 'podzol', 'S': 'stone'}))
def _(m):
    m.box(1.5, 0, 1.5, 14.5, 1, 14.5, {'top': 'podzol_top', 'side': 'podzol_side', 'bottom': 'dirt'})
    headstone(m, 'andesite', 4, 12, 1, 8, 10, 12, 2)
    engrave(m, 'rip', 8, 5, 9.99)
    for x in (0.5, 15.5):
        m.box(x, 0, 0.5, x, 7, 15.5, 'iron_bars', faces='ew', uv=[0, 9, 15, 16])
    for z in (0.5, 15.5):
        m.box(0.5, 0, z, 15.5, 7, z, 'iron_bars', faces='ns', uv=[0, 9, 15, 16])
    for x in (0, 15):
        for z in (0, 15):
            m.box(x, 0, z, x + 1, 8, z + 1, 'polished_basalt_side')
            m.box(x - 0.25, 8, z - 0.25, x + 1.25, 8.5, z + 1.25, 'iron_block')


@style('flower_grave', 'Flower Grave', 'overworld', R('PDA| C |BRB', {'P': 'poppy', 'D': 'dandelion', 'A': 'allium', 'C': 'polished_diorite', 'B': 'bone', 'R': 'rooted_dirt'}))
def _(m):
    m.box(2, 0, 1, 14, 2, 10, {'top': 'rooted_dirt', 'side': 'mud_bricks', 'bottom': 'dirt'})
    m.box(1.5, 0, 0.5, 14.5, 2.5, 1.5, 'mud_bricks')
    headstone(m, 'polished_diorite', 3, 13, 0, 12, 10, 12, 2)
    engrave(m, 'heart', 8, 8, 9.99)
    engrave(m, 'lines', 8, 3, 9.99)
    for (x, z, t) in ((4, 3, 'poppy'), (7.5, 4.5, 'allium'), (11, 3, 'dandelion'), (5, 7.5, 'oxeye_daisy'),
                      (10.5, 7.5, 'cornflower'), (8, 2, 'lily_of_the_valley')):
        plant(m, x, z, t, 6, 8, 2)


@style('birch_memorial', 'Birch Memorial', 'overworld', R(' L |LBL| D ', {'L': 'birch_log', 'B': 'bone', 'D': 'dirt'}), light=13)
def _(m):
    mound(m, 'dirt', 3, 1, 13, 14, 1.5, top='rooted_dirt')
    t = {'side': 'birch_log', 'top': 'birch_log_top', 'bottom': 'birch_log_top'}
    m.box(6, 1, 10, 8, 18, 12, t)
    m.box(1, 13, 10, 14, 15, 12, t)
    chain(m, 12, 11, 9, 13)
    lantern(m, 9.5, 8.5, 2, hang=False)
    m.box(4, 6, 9.4, 10, 10, 10, 'birch_planks')
    m.box(4, 6.5, 9.39, 10, 9.5, 9.39, 'ag:engrave', faces='n', uv=[0, 12, 6, 15])


@style('warrior_grave', "Warrior's Grave", 'overworld', R(' W |SBS|CCC', {'W': 'iron_sword', 'S': 'shield', 'B': 'bone', 'C': 'cobblestone'}))
def _(m):
    mound(m, 'cobblestone', 2, 2, 14, 14, 2)
    rubble(m, [(2, 3, 3), (10, 2, 3), (3, 10, 3), (11, 10, 3)], 'stone')
    sword(m, 8, 1, 9, rot=('z', 22.5, (8, 1, 9)), along='x')
    m.box(3, 1, 4, 11, 10, 5, 'spruce_planks', rot=('x', -22.5, (7, 1, 4.5)))
    m.box(2.5, 1, 4.4, 11.5, 10.5, 4.6, 'iron_block', faces='ns', rot=('x', -22.5, (7, 1, 4.5)))
    m.box(6, 3, 3.9, 8, 8, 4, 'gold_block', faces='n', rot=('x', -22.5, (7, 1, 4.5)))
    m.box(10, 2, 9, 14, 5, 13, 'iron_block')
    m.box(10.5, 1.5, 8.5, 13.5, 2.5, 13.5, 'iron_block')


@style('miners_grave', "Miner's Grave", 'overworld', R(' P |OBO|DDD', {'P': 'iron_pickaxe', 'O': 'coal_ore', 'B': 'bone', 'D': 'cobbled_deepslate'}), light=13)
def _(m):
    mound(m, 'cobbled_deepslate', 1, 1, 15, 15, 2.5)
    for (x, z, s, t) in ((2, 9, 4, 'coal_ore'), (10, 10, 4, 'iron_ore'), (5, 11, 3, 'deepslate_diamond_ore'), (11, 2, 3, 'copper_ore')):
        m.box(x, 0, z, x + s, s, z + s, t, rot=('y', 22.5, (x + s / 2, 0, z + s / 2)))
    r = ('z', -22.5, (8, 2, 8))
    m.box(7.5, 2, 7.5, 8.5, 14, 8.5, 'stripped_oak_log', rot=r)
    m.box(3, 12, 7, 13, 14, 9, 'iron_block', rot=r)
    m.box(2, 11, 7.25, 3, 13, 8.75, 'iron_block', rot=r)
    m.box(13, 11, 7.25, 14, 13, 8.75, 'iron_block', rot=r)
    lantern(m, 2, 2, 1.5)


@style('sailors_grave', "Sailor's Grave", 'overworld', R(' I |CBC|SSS', {'I': 'iron_block', 'C': 'tube_coral', 'B': 'bone', 'S': 'sand'}))
def _(m):
    mound(m, 'sand', 2, 1, 14, 14, 1.5)
    a = 'anvil'
    m.box(7.25, 1, 10, 8.75, 15, 11.5, a)
    m.box(4, 12.5, 10.25, 12, 13.5, 11.25, a)
    for (x1, y1, x2, y2) in ((6.5, 15, 9.5, 15.75), (6.5, 17.25, 9.5, 18), (6.5, 15.75, 7.25, 17.25), (8.75, 15.75, 9.5, 17.25)):
        m.box(x1, y1, 10.25, x2, y2, 11.25, a)
    m.box(4, 1.5, 10, 12, 3, 11.5, a)
    m.box(3, 1.5, 10, 4.5, 6, 11.5, a, rot=('z', -22.5, (4, 1.5, 10.75)))
    m.box(11.5, 1.5, 10, 13, 6, 11.5, a, rot=('z', 22.5, (12, 1.5, 10.75)))
    chain(m, 4.5, 6.5, 1.4, 12)
    m.box(3, 1.4, 4, 6, 1.45, 9, 'chain', faces='u', uv=[0, 0, 3, 5])
    plant(m, 3.5, 4, 'tube_coral', 6, 7, 1.4)
    plant(m, 12, 4.5, 'fire_coral', 6, 7, 1.4)
    plant(m, 9.5, 3, 'kelp_plant', 4, 8, 1.4)
    m.box(10, 1.4, 6, 12, 2.4, 8, 'prismarine', rot=('y', 22.5, (11, 1.4, 7)))


@style('desert_grave', 'Desert Grave', 'overworld', R(' C |SBS|AAA', {'C': 'cactus', 'S': 'cut_sandstone', 'B': 'bone', 'A': 'sand'}))
def _(m):
    mound(m, 'sand', 1, 1, 15, 15, 1.5)
    m.box(3, 1, 10, 12, 11, 12, {'side': 'cut_sandstone', 'top': 'sandstone_top', 'bottom': 'sandstone_top'})
    m.box(4, 11, 10, 11, 12, 12, 'cut_sandstone')
    engrave(m, 'skull', 7.5, 6, 9.99)
    rubble(m, [(9, 1, 3), (2, 5, 2.5), (11, 12, 2.5)], 'sandstone')
    m.box(12.5, 1, 4, 14.5, 9, 6, {'side': 'cactus_side', 'top': 'cactus_top'}, uv={'side': [1, 1, 3, 9], 'u': [1, 1, 3, 3]})
    m.box(14.5, 4, 4.5, 15.5, 5, 5.5, 'cactus_side', uv=[1, 1, 2, 2])
    m.box(14.5, 5, 4.5, 15.5, 7, 5.5, 'cactus_side', uv={'side': [1, 1, 2, 3], 'u': [1, 1, 2, 2], 'd': [1, 1, 2, 2]})
    plant(m, 3, 12.5, 'dead_bush', 6, 7, 1.2)
    skull(m, 3, 1, 3, small=True, rot=('y', 22.5, (5, 1, 5)))


@style('frozen_grave', 'Frozen Grave', 'overworld', R(' I |PBP|SSS', {'I': 'ice', 'P': 'packed_ice', 'B': 'bone', 'S': 'snow_block'}))
def _(m):
    mound(m, 'snow', 1, 1, 15, 15, 2)
    headstone(m, 'packed_ice', 3, 13, 1, 11, 10, 12, 2)
    m.box(2.5, 13, 9.5, 13.5, 14.2, 12.5, 'snow')
    m.box(3.5, 14.2, 9.5, 12.5, 15, 12.5, 'snow')
    for x, h in ((4, 3), (6, 2), (9, 4), (11.5, 2.5)):
        m.box(x, 12.5 - h, 9.6, x + 1, 12.5, 10.6, 'ice')
    engrave(m, 'rip', 8, 6, 9.99, 'ag:engrave_light')
    crystal(m, 3, 3, 1.5, 4, 'blue_ice', lean=('z', 22.5))
    crystal(m, 11.5, 4, 1.5, 5, 'blue_ice', lean=('x', -22.5))


@style('jungle_idol', 'Jungle Idol', 'overworld', R('LML|EBE|MMM', {'L': 'glow_lichen', 'M': 'mossy_cobblestone', 'E': 'emerald', 'B': 'bone'}), light=4)
def _(m):
    mound(m, 'moss_block', 1, 1, 15, 15, 1.2, side='rooted_dirt')
    # the idol's body; its dark front shows through the carved holes
    m.box(3, 1, 8, 13, 13, 14, {'side': 'mossy_cobblestone', 'n': 'blackstone', 'top': 'mossy_cobblestone'})
    face = 'mossy_cobblestone'
    for (x1, y1, x2, y2) in ((3, 1, 13, 3), (3, 3, 5, 5), (11, 3, 13, 5), (3, 5, 13, 8), (3, 8, 4.5, 9.5),
                             (6.5, 8, 9.5, 9.5), (11.5, 8, 13, 9.5), (3, 9.5, 13, 13)):
        m.box(x1, y1, 7, x2, y2, 8, face)
    m.box(3, 10, 6, 13, 11.5, 7, 'mossy_stone_bricks')          # heavy brow
    m.box(7, 5.5, 6, 9, 9, 7, 'mossy_stone_bricks')              # nose
    for x in (5.25, 10.25):                                      # glowing eyes deep in the sockets
        m.box(x, 8.4, 7.9, x + 0.75, 9.1, 7.9, 'ag:eyes', faces='n', uv=[9, 1, 10, 2], shade=False)
    for x in (5.3, 7.3, 9.3):                                    # jagged teeth
        m.box(x, 4, 7.2, x + 1.2, 5, 7.8, 'bone_block_side')
    for x in (6.2, 8.4):
        m.box(x, 3, 7.2, x + 1.2, 3.8, 7.8, 'bone_block_side')
    m.box(2.5, 13, 7.5, 13.5, 14, 14.5, 'gold_block')            # headband
    m.box(7, 13.2, 7.2, 9, 14.3, 7.5, 'emerald_block')
    for (a, x) in ((0, 6.5), (22.5, 4.5), (-22.5, 8.5), (45, 3), (-45, 10)):
        m.box(x, 14, 11, x + 3, 21, 12, 'flowering_azalea_leaves' if a == 0 else 'azalea_leaves',
              rot=('z', a, (x + 1.5, 14, 11.5)) if a else None)
    m.box(2.99, 1, 8, 2.99, 13, 14, 'glow_lichen', faces='w', uv=[0, 2, 6, 14])
    m.box(13.01, 4, 8, 13.01, 13, 14, 'glow_lichen', faces='e', uv=[4, 3, 10, 12])


@style('torii_shrine', 'Torii Shrine', 'overworld', R('DDD|RBR|CPC', {'D': 'dark_oak_planks', 'R': 'red_terracotta', 'B': 'bone', 'C': 'cherry_planks', 'P': 'pink_petals'}))
def _(m):
    m.box(1, 0, 1, 15, 1, 15, 'cherry_planks')
    for x in (1.5, 12.5):
        m.box(x, 1, 3, x + 2, 16, 5, 'red_terracotta')
        m.box(x - 0.5, 1, 2.5, x + 2.5, 2.5, 5.5, 'dark_oak_planks')
    m.box(0, 16, 2.5, 16, 17.5, 5.5, 'dark_oak_planks')
    m.box(-1, 17.5, 2, 17, 18.5, 6, 'dark_oak_planks')
    m.box(1, 13, 3.5, 15, 14, 4.5, 'red_terracotta')
    m.box(7, 14, 3.5, 9, 16, 4.5, 'red_terracotta')
    headstone(m, 'calcite', 5, 11, 1, 7, 11, 13, 1)
    engrave(m, 'rune', 8, 2.5, 10.99)
    m.flat(1, 6, 7, 12, 1.05, 'pink_petals', uv=[0, 0, 6, 6])
    m.flat(9, 8, 15, 14, 1.05, 'pink_petals', uv=[8, 8, 14, 14])
    candle(m, 3, 10, 1, 3, 'pink')
    candle(m, 11, 10, 1, 4, 'pink')


@style('stone_cairn', 'Stone Cairn', 'overworld', R(' S | C |BAB', {'S': 'stone', 'C': 'cobblestone', 'B': 'bone', 'A': 'andesite'}))
def _(m):
    layers = [(12, 3, 'cobblestone', 0), (10, 3, 'andesite', 22.5), (8, 3, 'stone', -22.5), (6, 2.5, 'tuff', 45), (4, 2, 'cobblestone', 0)]
    y = 0
    for (s, h, t, a) in layers:
        o = (8 - s / 2)
        m.box(o, y, o + 1, o + s, y + h, o + s + 1, t, rot=('y', a, (8, y, 9)) if a else None)
        y += h
    m.box(7, y, 8, 9, y + 3, 10, 'calcite')
    rubble(m, [(1, 1, 2), (13, 2, 2), (12, 13, 2)], 'cobblestone')


@style('runestone', 'Runestone', 'overworld', R(' T | T |BTB', {'T': 'tuff', 'B': 'bone'}))
def _(m):
    mound(m, 'coarse_dirt', 2, 2, 14, 14, 1, top='podzol_top', side='coarse_dirt')
    r = ('z', 0, (8, 0, 11))
    m.box(4, 0, 9, 12, 18, 13, 'tuff')
    m.box(5, 18, 9, 11, 21, 13, 'tuff')
    m.box(6.5, 21, 9.5, 9.5, 22, 12.5, 'tuff')
    engrave(m, 'rune', 6, 9, 8.99)
    engrave(m, 'rune', 10, 9, 8.99)
    m.box(5.5, 2, 8.99, 10.5, 7, 8.99, 'ag:engrave', faces='n', uv=[10, 8, 15, 13])
    m.box(3, 1, 4, 7, 3, 5, 'stripped_spruce_log', rot=('y', 22.5, (5, 1, 4.5)))
    m.box(6, 1, 3.5, 7.5, 4, 5.5, 'iron_block', rot=('y', 22.5, (5, 1, 4.5)))


@style('tree_stump', 'Tree Stump', 'overworld', R(' A |LBL|LLL', {'A': 'iron_axe', 'L': 'oak_log', 'B': 'bone'}))
def _(m):
    m.box(3, 0, 5, 13, 8, 15, {'side': 'oak_log', 'top': 'stripped_oak_log_top', 'bottom': 'oak_log_top'})
    for (x1, z1, x2, z2) in ((1, 8, 3, 11), (13, 9, 15, 12), (6, 3, 9, 5), (9, 15, 12, 16)):
        m.box(x1, 0, z1, x2, 2.5, z2, 'oak_log')
    r = ('x', -22.5, (8, 8, 10))
    m.box(7.5, 8, 9.5, 8.5, 17, 10.5, 'stripped_spruce_log', rot=r)
    m.box(7, 6.5, 8, 9, 10, 12.5, 'iron_block', rot=r)
    engrave(m, 'heart', 8, 3, 4.99)
    plant(m, 3, 3, 'red_mushroom', 6, 6)
    plant(m, 14, 6, 'brown_mushroom', 6, 6)


@style('lantern_post', 'Lantern Post', 'overworld', R(' C |LBL| P ', {'C': 'chain', 'L': 'lantern', 'B': 'bone', 'P': 'dark_oak_fence'}), light=15)
def _(m):
    mound(m, 'coarse_dirt', 3, 3, 13, 14, 1)
    m.box(7, 0, 10, 9, 20, 12, 'dark_oak_log')
    m.box(2, 18, 10.5, 13, 19.5, 11.5, 'dark_oak_log')
    m.box(5, 16, 10.5, 7, 18, 11.5, 'dark_oak_log', rot=('z', -45, (7, 17, 11)))
    chain(m, 3.5, 11, 13, 18)
    lantern(m, 0.5, 8, 6)
    m.box(4, 4, 9.4, 12, 9, 10, 'spruce_planks')
    m.box(4.5, 5, 9.39, 11.5, 8, 9.39, 'ag:engrave', faces='n', uv=[0, 12, 7, 15])


@style('knights_tomb', "Knight's Tomb", 'overworld', R('IWI|ABA|AAA', {'I': 'iron_ingot', 'W': 'iron_sword', 'A': 'polished_andesite', 'B': 'bone'}))
def _(m):
    m.box(2, 0, 1, 14, 1, 15, 'stone_bricks')
    m.box(3, 1, 2, 13, 6, 14, 'polished_andesite')
    m.box(2.5, 6, 1.5, 13.5, 7, 14.5, 'smooth_stone')
    m.box(7, 7, 3, 9, 7.5, 11, 'iron_block')
    m.box(5, 7, 11, 11, 7.8, 12, 'gold_block')
    m.box(7.5, 7, 12, 8.5, 7.6, 14, 'dark_oak_log')
    engrave(m, 'lines', 8, 1.5, 1.99)
    for x in (2.5, 12.5):
        m.box(x, 0, 0.5, x + 1, 6.5, 1.5, 'quartz_pillar')


@style('candle_slab', 'Candle Slab', 'overworld', R('CCC|DBD|DDD', {'C': 'candle', 'D': 'polished_deepslate', 'B': 'bone'}), light=12)
def _(m):
    m.box(2, 0, 1, 14, 2, 15, 'polished_deepslate')
    m.box(1.5, 0, 0.5, 14.5, 1, 15.5, 'deepslate_tiles')
    headstone(m, 'polished_deepslate', 4, 12, 2, 7, 12, 14, 1)
    engrave(m, 'rip', 8, 5.5, 11.99, 'ag:engrave_light')
    for (x, z, h, c) in ((3, 2, 4, ''), (5.5, 3.5, 2, 'black'), (11, 2, 5, ''), (12, 5, 3, 'black'),
                         (3, 8, 3, 'red'), (11.5, 9, 4, ''), (7, 8, 2, 'red')):
        candle(m, x, z, 2, h, c)
    m.flat(2.5, 1.5, 6.5, 5.5, 2.05, 'ag:engrave_light', uv=[0, 12, 4, 16])


@style('royal_tomb', 'Royal Tomb', 'overworld', R('GCG|QBQ|QQQ', {'G': 'gold_ingot', 'C': 'golden_helmet', 'Q': 'quartz_block', 'B': 'bone'}))
def _(m):
    m.box(1, 0, 1, 15, 1, 15, 'quartz_bricks')
    m.box(2, 1, 2, 14, 7, 14, {'side': 'quartz_block_side', 'top': 'quartz_block_top', 'bottom': 'quartz_block_bottom'})
    m.box(1.5, 7, 1.5, 14.5, 8, 14.5, 'gold_block')
    m.box(2, 1, 1.9, 14, 2, 2, 'gold_block', faces='n')
    m.box(5, 8, 5, 11, 9, 11, 'gold_block')
    for (x, z) in ((5, 5), (10, 5), (5, 10), (10, 10), (7.5, 5), (7.5, 10), (5, 7.5), (10, 7.5)):
        m.box(x, 9, z, x + 1, 10.5, z + 1, 'gold_block')
    m.box(7.5, 8.5, 7.5, 8.5, 9.5, 8.5, 'redstone_block')
    engrave(m, 'lines', 8, 2.7, 1.99, 'ag:engrave_gold')
    for x in (1, 14):
        for z in (1, 14):
            m.box(x, 1, z, x + 1, 8, z + 1, 'quartz_pillar')


@style('archers_grave', "Archer's Grave", 'overworld', R('A A|SBS| P ', {'A': 'arrow', 'S': 'string', 'B': 'bone', 'P': 'podzol'}))
def _(m):
    mound(m, 'podzol_top', 2, 1, 14, 14, 1.5, side='rooted_dirt')
    w = 'stripped_oak_log'
    m.box(7.5, 6, 10.5, 8.5, 9, 11.5, 'brown_wool')
    m.box(7.5, 1, 10.5, 8.5, 6, 11.5, w, rot=('z', -22.5, (8, 6, 11)))
    m.box(7.5, 9, 10.5, 8.5, 14, 11.5, w, rot=('z', 22.5, (8, 9, 11)))
    m.box(9.85, 1.5, 11, 9.85, 13.5, 11, 'white_wool', faces='ns', uv=[0, 0, 0.3, 12])
    m.box(9.7, 1.5, 10.9, 10, 13.5, 11.1, 'white_wool')
    for (x, z, a, ax) in ((4, 5, 22.5, 'z'), (11.5, 6, -22.5, 'z'), (6, 3, -22.5, 'x'), (12, 3.5, 22.5, 'x')):
        rr = (ax, a, (x, 1, z))
        m.box(x - 0.5, 1, z - 0.5, x + 0.5, 9, z + 0.5, 'stripped_birch_log', rot=rr)
        m.box(x - 1, 7, z - 0.1, x + 1, 9.5, z + 0.1, 'white_wool', rot=rr)
        m.box(x - 0.1, 7, z - 1, x + 0.1, 9.5, z + 1, 'red_wool', rot=rr)


@style('copper_memorial', 'Copper Memorial', 'overworld', R(' R |CBC| C ', {'R': 'lightning_rod', 'C': 'copper_block', 'B': 'bone'}))
def _(m):
    m.box(3, 0, 6, 13, 2, 14, 'weathered_cut_copper')
    m.box(5, 2, 8, 11, 12, 12, 'exposed_copper')
    m.box(2, 12, 7, 14, 13, 13, 'oxidized_cut_copper')
    m.box(3, 13, 8, 13, 18, 11, 'oxidized_chiseled_copper')
    m.box(7.5, 18, 9, 8.5, 23, 10, 'lightning_rod', uv={'side': [0, 4, 1, 9], 'u': [0, 4, 1, 5], 'd': [0, 4, 1, 5]})
    m.box(7, 23, 8.5, 9, 25, 10.5, 'lightning_rod', uv=[0, 0, 2, 2])
    engrave(m, 'rip', 8, 6, 7.99, 'ag:engrave_light')


@style('amethyst_grave', 'Amethyst Grave', 'overworld', R('AAA|ABA|DDD', {'A': 'amethyst_shard', 'B': 'bone', 'D': 'calcite'}), light=6)
def _(m):
    mound(m, 'calcite', 1, 1, 15, 15, 1.5, top='smooth_basalt', side='calcite')
    headstone(m, 'amethyst_block', 3, 13, 1, 10, 10, 12, 2)
    engrave(m, 'star', 8, 6, 9.99, 'ag:engrave_light')
    for (x, z, h) in ((2.5, 3, 5), (12.5, 3.5, 6), (7, 2.5, 3), (13.5, 12.5, 5)):
        plant(m, x, z, 'amethyst_cluster', 4, h, 1.5)
    m.box(4, 13, 10, 12, 14, 12, 'budding_amethyst')


@style('deep_dark_grave', 'Deep Dark Grave', 'overworld', R('SES|DBD|DDD', {'S': 'sculk', 'E': 'echo_shard', 'D': 'deepslate_tiles', 'B': 'bone'}), light=4)
def _(m):
    mound(m, 'sculk', 1, 1, 15, 15, 1.5, side='cobbled_deepslate')
    headstone(m, 'deepslate_tiles', 3, 13, 1, 11, 10, 12, 2)
    m.box(3, 1, 9.99, 13, 5, 9.99, 'sculk_vein', faces='n', uv=[0, 8, 10, 12])
    engrave(m, 'skull', 8, 6.5, 9.99, 'ag:engrave_glow')
    for (x, z) in ((3, 3), (12, 5), (5, 13.5)):
        m.box(x - 2, 1.5, z - 2, x + 2, 3.5, z + 2, {'side': 'sculk_sensor_side', 'top': 'sculk_sensor_top'}, uv={'side': [0, 8, 4, 10], 'u': [0, 0, 4, 4]})
        m.cross(x, 3.5, z, 4, 4, 'sculk_sensor_tendril_inactive', uv=[2, 0, 6, 4])


@style('pet_grave', 'Pet Grave', 'overworld', R(' S |LBL| D ', {'S': 'stick', 'L': 'lead', 'B': 'bone', 'D': 'dirt'}))
def _(m):
    mound(m, 'dirt', 4, 3, 12, 13, 1.5, top='rooted_dirt')
    m.box(7, 0, 9.5, 9, 9, 10.5, 'oak_log')
    m.box(4, 6, 9, 12, 11, 9.5, 'oak_planks')
    m.box(5.5, 7, 8.99, 10.5, 10, 8.99, 'ag:engrave', faces='n', uv=[10, 13, 15, 16])
    m.box(4.5, 1.5, 4, 11.5, 2.5, 5, 'ag:bone')
    m.box(3.5, 1, 3.5, 5, 3, 5.5, 'ag:bone')
    m.box(11, 1, 3.5, 12.5, 3, 5.5, 'ag:bone')
    m.box(11, 0, 9, 15, 2, 13, {'side': 'red_concrete', 'top': 'red_concrete'})
    m.box(11.5, 1.5, 9.5, 14.5, 1.6, 12.5, 'mud', faces='u')
    plant(m, 3, 10, 'dandelion', 5, 7)


@style('scholars_grave', "Scholar's Grave", 'overworld', R('KCK|LBL|LLL', {'K': 'book', 'C': 'candle', 'L': 'bookshelf', 'B': 'bone'}), light=10)
def _(m):
    m.box(1, 0, 1, 15, 1, 15, 'oak_planks')
    m.box(3, 1, 9, 13, 13, 13, {'side': 'bookshelf', 'top': 'oak_planks', 'bottom': 'oak_planks'})
    m.box(2.5, 13, 8.5, 13.5, 14, 13.5, 'oak_planks')
    for (x, z, w, d, h, t) in ((3, 3, 4, 3, 1, 'red_wool'), (3.3, 3.2, 3.6, 2.6, 1, 'white_wool'), (3, 3, 4, 3, 1, 'blue_wool')):
        pass
    m.box(3, 1, 3, 7, 2, 6, 'red_wool')
    m.box(3.3, 2, 3.3, 6.7, 2.8, 5.7, 'blue_wool')
    m.box(3.2, 2.8, 3.1, 6.8, 3.6, 5.9, 'green_wool')
    m.box(9, 1, 3, 13, 1.6, 6, 'brown_wool')
    m.box(9.3, 1.6, 3.3, 12.7, 1.9, 5.7, 'white_wool')
    candle(m, 4, 10, 14, 3)
    candle(m, 10, 10, 14, 4)
    m.box(11, 1.9, 4, 12, 6, 4.2, 'white_wool', rot=('z', 22.5, (11.5, 2, 4)))


@style('alchemists_grave', "Alchemist's Grave", 'overworld', R('GPG|CBC|SSS', {'G': 'glass_bottle', 'P': 'potion', 'C': 'cauldron', 'B': 'bone', 'S': 'smooth_stone'}), light=8)
def _(m):
    m.box(1, 0, 1, 15, 1, 15, 'smooth_stone')
    headstone(m, 'polished_granite', 3, 13, 1, 9, 11, 13, 2)
    engrave(m, 'star', 8, 6, 10.99)
    m.box(1.5, 1, 2, 8.5, 7, 9, {'side': 'cauldron_side', 'top': 'cauldron_top', 'bottom': 'cauldron_bottom'})
    m.box(2.5, 6.5, 3, 7.5, 6.6, 8, 'ag:ectoplasm', faces='u')
    for (x, z, c) in ((10, 3, 'purple'), (12.5, 5, 'lime'), (10.5, 6.5, 'red')):
        m.box(x, 1, z, x + 2, 3.5, z + 2, c + '_stained_glass')
        m.box(x + 0.5, 3.5, z + 0.5, x + 1.5, 4.5, z + 1.5, 'glass')
        m.box(x + 0.5, 4.5, z + 0.5, x + 1.5, 5, z + 1.5, 'oak_planks')


@style('redstone_grave', "Redstoner's Grave", 'overworld', R('TLT|RBR|SSS', {'T': 'redstone_torch', 'L': 'redstone_lamp', 'R': 'repeater', 'B': 'bone', 'S': 'smooth_stone'}), light=11)
def _(m):
    m.box(1, 0, 1, 15, 1, 15, 'smooth_stone')
    headstone(m, {'side': 'observer_side', 'n': 'observer_front', 'top': 'observer_top'}, 4, 12, 1, 8, 10, 14, 0)
    m.box(4, 9, 10, 12, 15, 14, 'redstone_lamp_on')
    m.box(2, 1, 3, 14, 1.3, 5, 'repeater_on', faces='u', uv=[0, 5, 16, 7])
    torch(m, 2, 10, 1, 'redstone_torch')
    torch(m, 12, 10, 1, 'redstone_torch')
    m.box(6, 1, 6, 10, 1.2, 8, 'redstone_block', faces='u')


@style('blown_up_grave', 'Blown-Up Grave', 'overworld', R('TGT|SBS|GGG', {'T': 'tnt', 'G': 'gravel', 'S': 'stone', 'B': 'bone'}))
def _(m):
    m.box(0, 0, 0, 16, 0.5, 16, 'gravel')
    m.flat(3, 3, 13, 13, 0.55, 'coal_block', uv=[3, 3, 13, 13])
    m.box(3, 0, 10, 13, 5, 12, 'stone')
    m.box(3, 5, 10, 8, 8, 12, 'stone', rot=('z', 22.5, (3, 5, 11)))
    m.box(9, 0, 3, 14, 3, 7, 'stone', rot=('y', 45, (11.5, 0, 5)))
    m.box(2, 0, 3, 5, 2, 6, {'side': 'tnt_side', 'top': 'tnt_top'}, uv={'side': [0, 4, 3, 6], 'u': [0, 0, 3, 3]},
          rot=('y', 22.5, (3.5, 0, 4.5)))
    m.box(11, 0, 12.5, 14, 2, 15, {'side': 'tnt_side', 'top': 'tnt_bottom'}, uv={'side': [6, 6, 9, 8], 'u': [0, 0, 3, 3]})
    m.box(4, 4.9, 9.99, 12, 4.9, 9.99, 'ag:crack', faces='n')
    m.box(3, 0.6, 9.99, 13, 4.9, 9.99, 'ag:crack', faces='n', uv=[0, 0, 10, 4.3])


# ================================================================ NETHER
@style('soul_pyre', 'Soul Pyre', 'nether', R('FFF|PBP|SSS', {'F': 'soul_torch', 'P': 'polished_basalt', 'B': 'bone', 'S': 'soul_soil'}), light=10)
def _(m):
    mound(m, 'soul_soil', 1, 1, 15, 15, 2)
    for i, (x, z) in enumerate(((3, 3), (11, 3), (3, 11), (11, 11))):
        m.box(x, 0, z, x + 2, 8, z + 2, {'side': 'polished_basalt_side', 'top': 'polished_basalt_top'})
        m.cross(x + 1, 8, z + 1, 3, 4, 'soul_fire_0', uv=[6.5, 9, 9.5, 13])
    m.box(4, 2, 5, 12, 3, 6, 'ag:bone', rot=('y', 22.5, (8, 2, 5.5)))
    m.box(4, 3, 8, 12, 4, 9, 'ag:bone', rot=('y', -22.5, (8, 3, 8.5)))
    m.box(5, 4, 6, 11, 5, 7, 'ag:bone', rot=('y', 45, (8, 4, 6.5)))
    m.cross(8, 3, 7.5, 5, 6, 'soul_fire_0', uv=[5.5, 7, 10.5, 13])
    skull(m, 6, 2, 10.5, small=False)


@style('crimson_cross', 'Crimson Cross', 'nether', R(' C |WBW| N ', {'C': 'crimson_stem', 'W': 'nether_wart_block', 'B': 'bone', 'N': 'crimson_nylium'}), light=12)
def _(m):
    m.box(2, 0, 1, 14, 1.5, 14, {'top': 'crimson_nylium', 'side': 'crimson_nylium_side', 'bottom': 'netherrack'})
    t = {'side': 'crimson_stem', 'top': 'crimson_stem_top', 'bottom': 'crimson_stem_top'}
    m.box(7, 1.5, 10, 9, 17, 12, t)
    m.box(3, 11, 10, 13, 13, 12, t)
    m.box(9, 13, 9.5, 12, 15, 12.5, 'nether_wart_block')
    m.box(6.5, 16, 9.5, 9.5, 18, 12.5, 'nether_wart_block')
    m.box(6.5, 8, 9.7, 9.5, 11, 10, 'shroomlight')
    plant(m, 4, 4, 'crimson_fungus', 7, 7, 1.5)
    plant(m, 12, 6, 'crimson_roots', 7, 7, 1.5)
    m.box(4, 1.5, 9, 4, 11, 13, 'weeping_vines_plant', faces='ew', uv=[4, 6, 8, 15.5])


@style('warped_grave', 'Warped Grave', 'nether', R('VVV|SBS| N ', {'V': 'twisting_vines', 'S': 'warped_stem', 'B': 'bone', 'N': 'warped_nylium'}), light=8)
def _(m):
    m.box(1, 0, 1, 15, 1.5, 15, {'top': 'warped_nylium', 'side': 'warped_nylium_side', 'bottom': 'netherrack'})
    headstone(m, 'warped_wart_block', 3, 13, 1.5, 9, 10, 12, 2)
    m.box(3.5, 1.5, 9.5, 12.5, 4, 12.5, {'side': 'warped_stem', 'top': 'warped_stem_top'})
    engrave(m, 'skull', 8, 6, 9.99, 'ag:engrave_light')
    for (x, z, h) in ((2, 9, 12), (14, 11, 14), (14.5, 3, 7)):
        m.cross(x, 1.5, z, 4, h, 'twisting_vines_plant', uv=[6, 16 - h, 10, 16])
    m.box(10, 13, 9.5, 13, 14, 12.5, 'shroomlight')
    plant(m, 4.5, 13.5, 'warped_fungus', 7, 7, 1.5)


@style('basalt_pillar', 'Basalt Pillar', 'nether', R(' A |MBM|KKK', {'A': 'basalt', 'M': 'magma_block', 'B': 'bone', 'K': 'blackstone'}), light=9)
def _(m):
    m.box(1, 0, 1, 15, 1, 15, 'magma')
    rubble(m, [(1.5, 2, 3), (11, 1.5, 3.5), (2, 11.5, 3), (12, 12, 2.5)], 'blackstone')
    m.box(4, 0, 6, 12, 14, 14, {'side': 'basalt_side', 'top': 'basalt_top'})
    m.box(5, 14, 7, 11, 20, 13, {'side': 'basalt_side', 'top': 'basalt_top'})
    m.box(6, 20, 8, 10, 23, 12, {'side': 'basalt_side', 'top': 'basalt_top'}, rot=('z', 22.5, (8, 20, 10)))
    m.box(4, 3, 5.99, 12, 11, 5.99, 'ag:crack', faces='n', uv=[2, 2, 10, 10])
    m.box(6, 4, 5.9, 10, 9, 6, 'magma')
    engrave(m, 'skull', 8, 14.5, 6.99, 'ag:engrave_red')


@style('piglin_tomb', 'Golden Hoard', 'nether', R('GGG|KBK|KKK', {'G': 'gold_ingot', 'K': 'polished_blackstone_bricks', 'B': 'bone'}), light=3)
def _(m):
    m.box(1, 0, 2, 15, 2, 15, 'polished_blackstone_bricks')
    m.box(2, 2, 8, 14, 12, 13, 'polished_blackstone_bricks')
    m.box(3, 12, 8, 13, 14, 13, 'gilded_blackstone')
    m.box(5, 14, 9, 11, 15, 12, 'gold_block')
    for (x1, x2) in ((2, 3), (13, 14)):
        m.box(x1, 2, 7, x2, 12, 8, 'gold_block')
    for (x, z, s) in ((3, 3, 2), (5, 4, 1.5), (4, 2.5, 1), (10, 3, 2), (11.5, 5, 1.5), (8, 5.5, 1)):
        m.box(x, 2, z, x + s, 2 + s * 0.6, z + s, 'gold_block', rot=('y', 22.5, (x + s / 2, 2, z + s / 2)))
    sword(m, 4.5, 2, 6.5, rot=('z', 22.5, (4.5, 2, 6.5)), blade='gold_block', guard='polished_blackstone', grip='crimson_stem')
    sword(m, 11.5, 2, 6.5, rot=('z', -22.5, (11.5, 2, 6.5)), blade='gold_block', guard='polished_blackstone', grip='crimson_stem')
    engrave(m, 'skull', 8, 7, 7.99, 'ag:engrave_gold')


@style('wither_altar', 'Wither Altar', 'nether', R('WWW|SBS| S ', {'W': 'wither_skeleton_skull', 'S': 'soul_sand', 'B': 'bone'}), light=2)
def _(m):
    m.box(1, 0, 1, 15, 1, 15, 'soul_soil')
    m.box(6, 1, 8, 10, 6, 12, 'soul_sand')
    m.box(1, 6, 8, 15, 10, 12, 'soul_sand')
    for x in (1.5, 6, 10.5):
        skull(m, x, 10, 7.5, tex='ag:wither_skull', small=False) if x == 6 else skull(m, x, 10, 8, small=True, tex='ag:wither_skull')
    m.box(2, 1, 3, 14, 1.05, 7, 'ag:crack', faces='u')
    plant(m, 3, 4, 'wither_rose', 6, 8, 1)
    plant(m, 13, 4.5, 'wither_rose', 6, 8, 1)


@style('fortress_grave', 'Fortress Grave', 'nether', R('FNF|NBN|NNN', {'F': 'nether_brick_fence', 'N': 'nether_bricks', 'B': 'bone'}), light=14)
def _(m):
    m.box(0, 0, 1, 16, 2, 15, 'nether_bricks')
    headstone(m, 'nether_bricks', 3, 13, 2, 10, 10, 13, 0)
    m.box(2, 12, 9.5, 14, 13, 13.5, 'chiseled_nether_bricks')
    for x in (3, 7, 11):
        m.box(x, 13, 10, x + 2, 15, 13, 'nether_bricks')
    m.box(4, 3, 9.99, 12, 11, 9.99, 'chiseled_nether_bricks', faces='n', uv=[4, 4, 12, 12])
    for x in (0.5, 12.5):
        m.box(x, 2, 2.5, x + 3, 4, 5.5, 'nether_bricks')
        m.box(x + 1, 4, 3.5, x + 2, 7, 4.5, 'nether_bricks')
        m.box(x, 7, 2.5, x + 3, 8, 5.5, 'nether_bricks')
        m.cross(x + 1.5, 8, 4, 3, 4, 'fire_0', uv=[6.5, 9, 9.5, 13])


# ================================================================ END
@style('end_crystal_shrine', 'End Crystal Shrine', 'end', R('GEG|OBO|OOO', {'G': 'glass', 'E': 'end_crystal', 'O': 'obsidian', 'B': 'bone'}), light=12, head=(3.5, 8, 4))
def _(m):
    m.box(1, 0, 1, 15, 2, 15, 'end_stone_bricks')
    m.box(3, 2, 3, 13, 8, 13, 'obsidian')
    m.box(5, 8, 5, 11, 10, 11, 'bedrock')
    m.box(5, 11.5, 5, 11, 17.5, 11, 'glass', rot=('y', 45, (8, 14.5, 8)))
    m.box(6, 12.5, 6, 10, 16.5, 10, 'purple_stained_glass', rot=('x', 45, (8, 14.5, 8)))
    m.box(7, 13.5, 7, 9, 15.5, 9, 'magenta_glazed_terracotta', rot=('z', 45, (8, 14.5, 8)))
    engrave(m, 'star', 8, 3.5, 2.99, 'ag:engrave_glow')


@style('chorus_grave', 'Chorus Grave', 'end', R('CFC|PBP|EEE', {'C': 'chorus_fruit', 'F': 'chorus_flower', 'P': 'purpur_block', 'B': 'bone', 'E': 'end_stone'}), light=4)
def _(m):
    mound(m, 'end_stone', 1, 1, 15, 15, 1.5)
    headstone(m, 'purpur_block', 3, 12, 1, 10, 10, 12, 2)
    engrave(m, 'rune', 7.5, 3, 9.99, 'ag:engrave_glow')
    for (x, y, z, h) in ((12, 1, 4, 10), (12, 11, 4, 0), (3, 1, 4, 6)):
        if h:
            m.box(x, y, z, x + 3, y + h, z + 3, 'chorus_plant')
    m.box(9, 7, 4, 12, 10, 7, 'chorus_plant')
    m.box(12, 11, 4, 15, 14, 7, 'chorus_flower')
    m.box(8.5, 10, 4, 11.5, 13, 7, 'chorus_flower')
    m.box(3, 7, 4, 6, 10, 7, 'chorus_flower')
    m.box(13, 1, 12, 15, 4, 14, 'chorus_plant')


@style('void_monolith', 'Void Monolith', 'end', R('OEO|OBO|OCO', {'O': 'obsidian', 'E': 'ender_eye', 'B': 'bone', 'C': 'crying_obsidian'}), light=7)
def _(m):
    m.box(1, 0, 3, 15, 1, 15, 'end_stone_bricks')
    m.box(3, 1, 5, 13, 2.5, 13, 'obsidian')
    m.box(5, 2.5, 7, 11, 22, 11, 'obsidian')
    m.box(5.5, 22, 7.5, 10.5, 24, 10.5, 'obsidian')
    m.box(6.5, 24, 8.5, 9.5, 25.5, 9.5, 'obsidian')
    # carved eye: dark socket, purple iris, black pupil
    m.box(5.5, 13, 6.7, 10.5, 18, 7, 'black_concrete')
    m.box(6, 13.5, 6.5, 10, 17.5, 6.7, 'purple_concrete', shade=False)
    m.box(6.5, 14, 6.4, 9.5, 17, 6.5, 'magenta_concrete', shade=False)
    m.box(7.5, 14, 6.2, 8.5, 17, 6.4, 'black_concrete')
    m.box(5, 18, 6.5, 11, 19, 7, 'crying_obsidian')
    m.box(5, 12, 6.5, 11, 13, 7, 'crying_obsidian')
    # tears running down from the eye
    for (x, y) in ((6.5, 7), (9, 9.5)):
        m.box(x, y, 6.85, x + 0.5, 12, 6.95, 'purple_concrete', shade=False)
    # obsidian shards floating around it
    for (x, y, z, s, a) in ((1.5, 12, 7, 1.5, 45), (13, 17, 8.5, 1.5, 22.5), (2.5, 20, 10, 1, -22.5), (12.5, 8, 10.5, 1.5, 45)):
        m.box(x, y, z, x + s, y + s, z + s, 'crying_obsidian' if s < 1.5 else 'obsidian', rot=('y', a, (x + s / 2, y, z + s / 2)))


@style('shulker_coffin', 'Shulker Coffin', 'end', R('SSS|PBP|PPP', {'S': 'shulker_shell', 'P': 'purpur_block', 'B': 'bone'}), head=(8, 6.2, 3.5))
def _(m):
    m.box(2, 0, 1, 14, 6, 15, 'purpur_block')
    m.box(2.5, 6, 1.5, 13.5, 6.2, 14.5, 'end_stone', faces='u')
    m.box(1.5, 6, 1, 14.5, 10, 15, 'purpur_pillar', rot=('x', -22.5, (8, 6, 15)))
    m.box(5, 2, 0.99, 11, 4, 0.99, 'ag:eyes', faces='n', uv=[8, 6, 14, 8])
    m.box(5, 4, 0.98, 11, 6, 0.98, 'ag:eyes', faces='n', uv=[8, 8, 14, 10])


@style('dragons_rest', "Dragon's Rest", 'end', R('RDR|EBE|EEE', {'R': 'end_rod', 'D': 'dragon_breath', 'E': 'end_stone_bricks', 'B': 'bone'}), light=10)
def _(m):
    m.box(1, 0, 1, 15, 3, 15, 'end_stone_bricks')
    m.box(3, 3, 3, 13, 5, 13, 'purpur_block')
    for (s, y) in ((6, 5), (8, 6), (8, 9), (6, 11), (4, 12.5), (2, 13.5)):
        o = 8 - s / 2
        m.box(o, y, o, o + s, y + (3 if s == 8 else 1.5), o + s, 'dragon_egg')
    for (x, z) in ((1.5, 1.5), (13.5, 1.5), (1.5, 13.5), (13.5, 13.5)):
        m.box(x, 3, z, x + 1, 13, z + 1, 'end_rod', uv={'side': [0, 0, 1, 10], 'u': [0, 0, 1, 1], 'd': [0, 0, 1, 1]})
        m.box(x - 0.5, 3, z - 0.5, x + 1.5, 4, z + 1.5, 'end_rod', uv={'side': [2, 2, 4, 3], 'u': [2, 0, 4, 2], 'd': [2, 0, 4, 2]})
    engrave(m, 'star', 8, 0.5, 0.99, 'ag:engrave_glow')


# ================================================================ SKY REALM (Aether style, original textures)
@style('cloud_grave', 'Golden Cloud Grave', 'aether', R('FLF|CBC|CCC', {'F': 'feather', 'L': 'birch_log', 'C': 'white_wool', 'B': 'bone'}), light=6)
def _(m):
    for (x1, y1, z1, x2, y2, z2) in ((1, 0, 2, 15, 3, 14), (2, 3, 3, 9, 5, 12), (8, 3, 4, 14, 4.5, 13), (0, 1, 5, 3, 3, 11),
                                     (13, 1, 4, 16, 3.5, 10), (4, 0.5, 0, 12, 2.5, 2)):
        m.box(x1, y1, z1, x2, y2, z2, 'ag:golden_cloud')
    t = 'ag:skyroot_log'
    m.box(7, 4, 9, 9, 18, 11, t)
    m.box(3, 13, 9, 13, 15, 11, t)
    m.box(5, 9, 8.5, 11, 12, 9, 'ag:skyroot_planks')
    m.box(5.5, 9.5, 8.49, 10.5, 11.5, 8.49, 'ag:engrave_gold', faces='n', uv=[0, 12, 5, 14])
    halo(m, 8, 19, 10)


@style('holystone_shrine', 'Holystone Shrine', 'aether', R('AGA|HBH|HHH', {'A': 'glowstone_dust', 'G': 'gold_ingot', 'H': 'calcite', 'B': 'bone'}), light=9)
def _(m):
    m.box(1, 0, 1, 15, 2, 15, 'ag:holystone_bricks')
    headstone(m, 'ag:holystone', 3, 13, 2, 10, 10, 12, 2)
    m.box(2.5, 2, 9.5, 13.5, 3, 12.5, 'ag:holystone_bricks')
    engrave(m, 'cross', 8, 5, 9.99, 'ag:engrave_gold')
    for (x, z, h, l) in ((2.5, 3, 5, ('z', 22.5)), (12, 3, 6, ('z', -22.5)), (12.5, 13, 4, ('x', 22.5)), (2, 13, 5, None)):
        crystal(m, x, z, 2, h, 'ag:ambrosium', lean=l, w=2)
    halo(m, 8, 16, 11)


@style('winged_pillar', 'Winged Pillar', 'aether', R('FGF|FHF|HBH', {'F': 'feather', 'G': 'gold_block', 'H': 'calcite', 'B': 'bone'}), light=4)
def _(m):
    m.box(2, 0, 4, 14, 2, 14, 'ag:blue_cloud')
    m.box(4, 2, 6, 12, 4, 12, 'ag:holystone_bricks')
    m.box(5.5, 4, 7.5, 10.5, 18, 10.5, 'ag:holystone')
    m.box(5, 18, 7, 11, 19.5, 11, 'gold_block')
    wings(m, 8, 9, 9.5, 'ag:feather', 7, 9)
    halo(m, 8, 21, 9)
    engrave(m, 'heart', 8, 12, 7.49, 'ag:engrave_gold')


@style('sky_temple', 'Sky Temple', 'aether', R('HHH|PBP|CCC', {'H': 'smooth_quartz', 'P': 'quartz_pillar', 'B': 'bone', 'C': 'white_wool'}), light=12)
def _(m):
    m.box(0, 0, 0, 16, 2, 16, 'ag:white_cloud')
    m.box(1, 2, 1, 15, 3, 15, 'ag:holystone_bricks')
    for (x, z) in ((1.5, 1.5), (12.5, 1.5), (1.5, 12.5), (12.5, 12.5)):
        m.box(x, 3, z, x + 2, 13, z + 2, 'ag:holystone')
        m.box(x - 0.5, 12, z - 0.5, x + 2.5, 13, z + 2.5, 'gold_block')
    m.box(0.5, 13, 0.5, 15.5, 14, 15.5, 'ag:holystone_bricks')
    m.box(2, 14, 2, 14, 15, 14, 'ag:holystone_bricks')
    m.box(5, 15, 5, 11, 16, 11, 'gold_block')
    m.box(6, 3, 6, 10, 5, 10, 'ag:holystone_bricks')
    m.box(6.5, 7, 6.5, 9.5, 10, 9.5, 'ag:ambrosium', rot=('y', 45, (8, 8, 8)))


@style('skyroot_grave', 'Skyroot Grave', 'aether', R(' L |PBP|CCC', {'L': 'birch_log', 'P': 'birch_planks', 'B': 'bone', 'C': 'light_blue_wool'}))
def _(m):
    for (x1, y1, z1, x2, y2, z2) in ((1, 0, 1, 15, 2, 15), (3, 2, 2, 13, 3, 14), (0, 0.5, 4, 2, 2, 11), (14, 0.5, 6, 16, 2.5, 12)):
        m.box(x1, y1, z1, x2, y2, z2, 'ag:blue_cloud')
    m.box(3, 3, 9, 13, 11, 11, 'ag:skyroot_planks')
    m.box(4, 11, 9, 12, 12, 11, 'ag:skyroot_planks')
    m.box(2, 3, 8.5, 3.5, 13, 11.5, 'ag:skyroot_log')
    m.box(12.5, 3, 8.5, 14, 13, 11.5, 'ag:skyroot_log')
    engrave(m, 'rip', 8, 6, 8.99, 'ag:engrave_gold')
    for (x, z) in ((4, 4), (11, 5)):
        m.box(x, 3, z, x + 1, 7, z + 0.2, 'ag:feather', rot=('z', 22.5, (x, 3, z)))


# ================================================================ BLOODY
@style('bloody_headstone', 'Bloody Headstone', 'bloody', R('RSR|RBR|SSS', {'R': 'redstone', 'S': 'cobblestone', 'B': 'bone'}), gore=2)
def _(m):
    mound(m, 'coarse_dirt', 2, 1, 14, 14, 1.2, top='rooted_dirt')
    headstone(m, 'cobblestone', 3, 13, 1, 11, 10, 12, 2)
    m.box(3, 1, 9.99, 13, 12, 9.99, 'ag:crack', faces='n', uv=[3, 0, 13, 11])
    blood_on(m, 3, 4, 13, 14, 9.98)
    engrave(m, 'rip', 8, 6, 9.97, 'ag:engrave_red')
    blood_pool(m, 3, 2, 13, 10, 1.25)
    m.box(4, 1.2, 3, 7, 1.3, 6, 'ag:blood', faces='u')


@style('butchers_block', "Butcher's Block", 'bloody', R('IRI|LBL|LLL', {'I': 'iron_ingot', 'R': 'rotten_flesh', 'L': 'oak_log', 'B': 'bone'}), gore=2)
def _(m):
    m.box(3, 0, 4, 13, 9, 14, {'side': 'oak_log', 'top': 'stripped_oak_log_top'})
    m.box(3.2, 9, 4.2, 12.8, 9.05, 13.8, 'ag:blood', faces='u')
    blood_on(m, 3, 0, 13, 9, 3.99)
    r = ('x', -22.5, (6, 9, 9))
    m.box(4, 8, 8.5, 10, 13, 9.5, 'iron_block', rot=r)
    m.box(9, 12, 8.5, 9.5, 13, 9.5, 'iron_block', rot=r)
    m.box(10, 9.5, 8.7, 14, 10.5, 9.3, 'dark_oak_log', rot=r)
    m.box(4, 9, 10, 7, 11, 12.5, 'ag:flesh')
    m.box(4.3, 11, 10.3, 6.7, 11.3, 12.2, 'ag:bone')
    m.box(9, 9, 11, 11.5, 10.5, 13, 'ag:gore')
    blood_pool(m, 0, 0, 10, 6)
    m.box(12, 0, 0.5, 15, 2.5, 3, 'ag:flesh', rot=('y', 22.5, (13.5, 0, 1.75)))


@style('impaled', 'Impaled', 'bloody', R('I I|IBI| I ', {'I': 'iron_bars', 'B': 'bone'}), gore=2)
def _(m):
    mound(m, 'coarse_dirt', 1, 1, 15, 15, 1.2, top='rooted_dirt')
    for (x, z, h, rot) in ((7, 9, 18, None), (3, 5, 12, ('z', 22.5)), (11.5, 4, 14, ('z', -22.5))):
        rr = (rot[0], rot[1], (x + 1, 1, z + 1)) if rot else None
        m.box(x, 1, z, x + 2, 1 + h, z + 2, 'stripped_dark_oak_log', rot=rr)
        m.box(x + 0.5, 1 + h, z + 0.5, x + 1.5, 3 + h, z + 1.5, 'stripped_dark_oak_log', rot=rr)
        m.box(x - 0.01, h - 4, z - 0.01, x + 2.01, 3 + h, z + 2.01, 'ag:blood_drip', faces='nsew', uv=[4, 0, 6, 7 + 0], rot=rr)
    skull(m, 5, 13, 7, small=False)
    m.box(5, 12.6, 7, 11, 13, 13, 'ag:gore')
    blood_pool(m, 3, 4, 13, 14, 1.25)


@style('guillotine', 'Guillotine', 'bloody', R('LIL|L L|PBP', {'L': 'dark_oak_log', 'I': 'iron_block', 'P': 'dark_oak_planks', 'B': 'bone'}), gore=2)
def _(m):
    m.box(0, 0, 3, 16, 2, 13, 'dark_oak_planks')
    for x in (2, 12):
        m.box(x, 2, 7, x + 2, 24, 9, 'dark_oak_log')
        m.box(x - 0.5, 2, 5, x + 2.5, 3, 11, 'dark_oak_log')
    m.box(1, 24, 6.5, 15, 26, 9.5, 'dark_oak_log')
    m.box(4, 18, 7.5, 12, 22, 8.5, 'iron_block', rot=('z', 22.5, (8, 20, 8)))
    m.box(4, 22, 7.6, 12, 23, 8.4, 'dark_oak_planks')
    m.box(4, 5, 7, 12, 8, 9, 'dark_oak_planks')
    m.box(7, 5.5, 6.9, 9, 7.5, 6.9, 'black_concrete', faces='n')
    m.box(4, 2, 0, 9, 6, 4, {'side': 'barrel_side', 'top': 'barrel_top_open'})
    m.flat(4.5, 0.5, 8.5, 3.5, 5.9, 'ag:blood_pool', uv=[2, 2, 14, 14])
    blood_on(m, 4, 0, 12, 8, 6.99)
    blood_pool(m, 3, 3, 13, 12, 2.05)


@style('meat_hooks', 'Meat Hooks', 'bloody', R('LCL|RBR|L L', {'L': 'spruce_log', 'C': 'chain', 'R': 'rotten_flesh', 'B': 'bone'}), gore=2)
def _(m):
    for x in (1, 13):
        m.box(x, 0, 7, x + 2, 20, 9, 'spruce_log')
    m.box(0, 18, 6.5, 16, 20, 9.5, 'spruce_log')
    for (x, l) in ((5, 6), (10.5, 9)):
        chain(m, x, 8, 18 - l, 18)
        m.box(x - 0.5, 18 - l - 2, 7.5, x + 0.5, 18 - l, 8.5, 'iron_block')
        m.box(x - 2, 18 - l - 9, 6.5, x + 2, 18 - l - 2, 9.5, 'ag:flesh')
        m.box(x - 1, 18 - l - 3, 7, x + 1, 18 - l - 1.5, 9, 'ag:bone')
        m.box(x - 2.01, 18 - l - 9, 6.49, x + 2.01, 18 - l - 2, 9.51, 'ag:blood_drip', faces='nsew', uv=[0, 0, 4, 7])
    blood_pool(m, 2, 3, 14, 13)
    m.box(7, 0, 9, 9, 1, 13, 'ag:gore')


@style('blood_altar', 'Blood Altar', 'bloody', R('CRC|KBK|KKK', {'C': 'red_candle', 'R': 'redstone_block', 'K': 'polished_blackstone', 'B': 'bone'}), light=8, gore=2)
def _(m):
    m.box(2, 0, 3, 14, 6, 13, 'polished_blackstone')
    m.box(1, 6, 2, 15, 7.5, 14, 'polished_blackstone_bricks')
    m.box(1.2, 7.5, 2.2, 14.8, 7.55, 13.8, 'ag:blood_pool', faces='u', uv=[0, 0, 16, 16])
    blood_on(m, 2, 0, 14, 6, 2.99)
    skull(m, 5, 7.5, 7, small=False, rot=('y', 22.5, (8, 7.5, 10)))
    m.box(10, 7.5, 4, 14, 8, 5, 'iron_block', rot=('y', 45, (11, 7.5, 4.5)))
    for (x, z) in ((1.5, 2.5), (12.5, 2.5), (1.5, 11.5), (12.5, 11.5)):
        candle(m, x, z, 7.5, 3, 'red')
    blood_pool(m, 0, 0, 16, 4)


# ================================================================ HORROR
@style('reaching_hand', 'Reaching Hand', 'horror', R(' R |DBD|DDD', {'R': 'rotten_flesh', 'D': 'coarse_dirt', 'B': 'bone'}), gore=1)
def _(m):
    mound(m, 'coarse_dirt', 1, 1, 15, 15, 2, top='rooted_dirt')
    headstone(m, 'cobblestone', 4, 12, 0, 9, 12, 14, 1, rot=('x', -22.5, (8, 0, 13)))
    hand(m, 6.5, 5.5, 1, 6, lean=-22.5)
    rubble(m, [(4, 4, 2), (10, 7, 2), (5, 9, 1.5)], 'dirt')


@style('clawing_hands', 'Clawing Hands', 'horror', R('R R|PBP|DDD', {'R': 'rotten_flesh', 'P': 'oak_planks', 'D': 'dirt', 'B': 'bone'}), gore=1)
def _(m):
    mound(m, 'dirt', 0, 0, 16, 16, 2, top='rooted_dirt')
    m.box(2, 1.5, 7, 9, 2.5, 9, 'oak_planks', rot=('y', 22.5, (5.5, 2, 8)))
    m.box(8, 1.5, 11, 14, 2.5, 12.5, 'oak_planks', rot=('y', -45, (11, 2, 11.5)))
    hand(m, 2.5, 3, 1, 5, lean=22.5, skin='ag:pale_skin')
    hand(m, 10, 4, 1, 7, lean=-22.5, skin='ag:pale_skin')
    m.box(1, 0, 11, 6, 3, 14, 'dirt', rot=('y', 22.5, (3.5, 0, 12.5)))


@style('skeleton_hand', 'Skeleton Hand', 'horror', R(' B |BSB|GGG', {'B': 'bone', 'S': 'skeleton_skull', 'G': 'gravel'}))
def _(m):
    mound(m, 'gravel', 1, 1, 15, 15, 1.5)
    bony_hand(m, 9, 6, 1, 7)
    skull(m, 3, 0.3, 6, small=False, rot=('z', -22.5, (6, 0.3, 9)))
    m.box(2, 1, 11, 12, 2, 12, 'ag:bone', rot=('y', 22.5, (7, 1, 11.5)))
    m.box(10, 1, 2, 14, 2, 3, 'ag:bone', rot=('y', -45, (12, 1, 2.5)))


@style('open_grave', 'Open Grave', 'horror', R('S D|DBD|DDD', {'S': 'iron_shovel', 'D': 'coarse_dirt', 'B': 'bone'}))
def _(m):
    m.box(4, 0, 2, 12, 0.1, 13, 'black_concrete', faces='u')
    for (x1, z1, x2, z2) in ((1, 0, 15, 2), (1, 13, 15, 16), (1, 2, 4, 13), (12, 2, 15, 13)):
        m.box(x1, 0, z1, x2, 2.5, z2, {'side': 'coarse_dirt', 'top': 'rooted_dirt'})
    m.box(12, 2.5, 3, 16, 5, 10, 'coarse_dirt')
    m.box(13, 5, 4, 16, 6.5, 8, 'coarse_dirt')
    m.box(4, 0.1, 2, 4, 2.5, 13, 'dirt', faces='e')
    m.box(12, 0.1, 2, 12, 2.5, 13, 'dirt', faces='w')
    m.box(4, 0.1, 13, 12, 2.5, 13, 'dirt', faces='n')
    headstone(m, 'andesite', 4, 12, 2.5, 8, 13.5, 15.5, 1)
    engrave(m, 'rip', 8, 6, 13.49)
    r = ('z', -22.5, (14, 5, 6))
    m.box(13.5, 5, 5.5, 14.5, 15, 6.5, 'stripped_spruce_log', rot=r)
    m.box(12.5, 3, 5, 15.5, 6, 7, 'iron_block', rot=r)


@style('iron_maiden', 'Iron Maiden', 'horror', R('III|IBI|III', {'I': 'iron_block', 'B': 'bone'}), gore=1)
def _(m):
    m.box(1, 0, 4, 15, 1, 15, 'polished_deepslate')
    m.box(3, 1, 9, 13, 22, 14, 'polished_blackstone_bricks')
    m.box(4, 22, 9.5, 12, 24, 13.5, 'chiseled_polished_blackstone')
    m.box(3.5, 1, 8.9, 12.5, 22, 9, 'black_concrete', faces='n')
    for y in (4, 8, 12, 16):
        for x in (5, 8, 11):
            m.box(x - 0.5, y, 7, x + 0.5, y + 1, 9, 'iron_block')
    r = ('y', -45, (3, 1, 9))
    m.box(3, 1, 8, 13, 22, 9, 'chiseled_polished_blackstone', rot=r)
    blood_on(m, 3.5, 1, 12.5, 14, 8.95)
    blood_pool(m, 2, 2, 12, 9, 1.05)


@style('gibbet_cage', 'Gibbet Cage', 'horror', R('LLL|CBL| SL', {'L': 'dark_oak_log', 'C': 'chain', 'S': 'skeleton_skull', 'B': 'bone'}))
def _(m):
    m.box(13, 0, 6, 15, 26, 8, 'dark_oak_log')
    m.box(3, 24, 6, 15, 26, 8, 'dark_oak_log')
    m.box(11, 20, 6.2, 13, 24, 7.8, 'dark_oak_log', rot=('z', -45, (13, 22, 7)))
    chain(m, 6, 7, 20, 24.01)
    m.box(2, 8, 3, 10, 20, 11, 'iron_bars', faces='nsew', uv=[0, 4, 8, 16])
    m.box(2, 8, 3, 10, 8.5, 11, 'iron_block', faces='ud')
    m.box(2, 19.5, 3, 10, 20, 11, 'iron_block', faces='ud')
    skull(m, 3.5, 8.5, 4.5, small=False, rot=('y', 22.5, (6.5, 8.5, 7.5)))
    m.box(4, 12, 6, 8, 13, 7, 'ag:bone')
    m.box(13, 0, 2, 16, 2, 12, 'dark_oak_planks')
    rubble(m, [(1, 1, 2), (4, 12, 2)], 'ag:bone')


@style('ritual_circle', 'Ritual Circle', 'horror', R('CRC|RBR|CRC', {'C': 'black_candle', 'R': 'redstone', 'B': 'bone'}), light=9, gore=1)
def _(m):
    m.box(0, 0, 0, 16, 0.5, 16, 'polished_blackstone')
    m.flat(0.5, 0.5, 15.5, 15.5, 0.55, 'ag:engrave_red', uv=[0, 0, 15, 15])
    for i, (x, z) in enumerate(((7, 0.5), (13, 3), (13, 11), (7, 13.5), (1, 11), (1, 3))):
        candle(m, x, z, 0.5, 2 + (i % 3), 'black')
    m.box(5, 0.5, 5, 11, 2, 11, 'polished_blackstone_bricks')
    skull(m, 5, 2, 5)
    m.box(4.5, 0.6, 4.5, 11.5, 0.65, 11.5, 'ag:blood', faces='u')


@style('watching_stone', 'Watching Stone', 'horror', R('ESE|SBS|SSS', {'E': 'spider_eye', 'S': 'cobbled_deepslate', 'B': 'bone'}), light=5)
def _(m):
    mound(m, 'cobbled_deepslate', 1, 1, 15, 15, 1.2, top='mud')
    headstone(m, 'cobbled_deepslate', 2, 14, 1, 15, 9, 13, 2)
    for (x, y, k) in ((3.5, 11, 0), (8.5, 12.5, 0), (5.5, 6.5, 0), (9.5, 3, 0), (3, 2.5, 0)):
        m.box(x, y, 8.99, x + 6, y + 2, 8.99, 'ag:eyes', faces='n', uv=[0, 0, 6, 2])
        m.box(x, y - 2, 8.98, x + 6, y, 8.98, 'ag:eyes', faces='n', uv=[0, 2, 6, 4])
    m.box(2, 1, 8.97, 14, 16, 8.97, 'ag:crack', faces='n', uv=[2, 0, 14, 15])


@style('buried_alive', 'Buried Alive', 'horror', R('PRP|PBP|DDD', {'P': 'spruce_planks', 'R': 'rotten_flesh', 'D': 'dirt', 'B': 'bone'}), gore=1)
def _(m):
    mound(m, 'dirt', 0, 0, 16, 16, 1.5, top='rooted_dirt')
    m.box(3, 0, 3, 13, 3, 15, 'spruce_planks', rot=('x', -22.5, (8, 0, 15)))
    m.box(2, 3, 2, 14, 4, 14, 'stripped_spruce_log', rot=('x', -45, (8, 3, 14)))
    hand(m, 4, 5, 2, 5, skin='ag:pale_skin', lean=22.5)
    m.box(9, 2, 4, 12, 7, 5, 'ag:pale_skin', rot=('z', -22.5, (10.5, 2, 4.5)))
    for dx in (0, 1, 2):
        m.box(9.3 + dx, 7, 4.2, 10 + dx, 9, 4.8, 'ag:pale_skin', rot=('z', -22.5, (10.5, 2, 4.5)))


@style('flesh_mound', 'Flesh Mound', 'horror', R('EFE|FBF|FFF', {'E': 'spider_eye', 'F': 'rotten_flesh', 'B': 'bone'}), gore=2)
def _(m):
    for (x1, y1, z1, x2, y2, z2) in ((1, 0, 2, 15, 4, 15), (3, 4, 4, 13, 8, 13), (5, 8, 6, 11, 11, 11), (0, 0, 5, 3, 3, 11), (13, 0, 4, 16, 2, 12)):
        m.box(x1, y1, z1, x2, y2, z2, 'ag:flesh')
    for (x, y, z, s) in ((4, 2, 1.99, 1), (9, 5, 3.99, 1), (6, 8.5, 5.99, 1), (11, 1.5, 1.99, 1)):
        m.box(x, y, z, x + 6, y + 2, z, 'ag:eyes', faces='n', uv=[0, 0, 6, 2])
        m.box(x, y - 2, z - 0.01, x + 6, y, z - 0.01, 'ag:eyes', faces='n', uv=[0, 2, 6, 4])
    m.box(6, 11, 8, 7, 14, 9, 'ag:bone', rot=('z', 22.5, (6.5, 11, 8.5)))
    m.box(9, 10, 7, 10, 13, 8, 'ag:bone', rot=('x', -22.5, (9.5, 10, 7.5)))
    blood_pool(m, 0, 0, 16, 16, 0.02)


# ================================================================ SPOOKY
@style('pumpkin_grave', 'Pumpkin Grave', 'spooky', R(' J |SBS|SSS', {'J': 'jack_o_lantern', 'S': 'stone', 'B': 'bone'}), light=15)
def _(m):
    mound(m, 'podzol_top', 2, 1, 14, 14, 1.2, side='rooted_dirt')
    headstone(m, 'stone', 3, 13, 1, 9, 10, 12, 0)
    engrave(m, 'rip', 8, 4.5, 9.99)
    m.box(3, 10, 6, 13, 20, 16, {'n': 'jack_o_lantern', 'side': 'pumpkin_side', 'top': 'pumpkin_top'},
          uv={'n': [3, 3, 13, 13], 'side': [3, 3, 13, 13], 'u': [3, 3, 13, 13]})
    m.box(7.5, 20, 10.5, 8.5, 22, 11.5, 'oak_log')
    m.box(3, 1, 2, 7, 5, 6, {'side': 'pumpkin_side', 'top': 'pumpkin_top'}, uv={'side': [6, 6, 10, 10], 'u': [6, 6, 10, 10]})
    m.box(10, 1, 3, 13, 4, 6, {'side': 'pumpkin_side', 'top': 'pumpkin_top'}, uv={'side': [6, 6, 9, 9], 'u': [6, 6, 9, 9]})


@style('ghost_grave', 'Ghost Grave', 'spooky', R('WPW|SBS|SSS', {'W': 'white_wool', 'P': 'phantom_membrane', 'S': 'stone', 'B': 'bone'}), light=7)
def _(m):
    mound(m, 'coarse_dirt', 2, 1, 14, 14, 1.2, top='podzol_top')
    headstone(m, 'mossy_stone_bricks', 3, 13, 1, 9, 11, 13, 2)
    engrave(m, 'rip', 8, 5, 10.99)
    m.box(4, 8, 4, 12, 15, 9, {'n': 'ag:ghost', 'side': 'ag:white_cloud', 'top': 'ag:white_cloud', 'bottom': 'ag:white_cloud'},
          uv={'n': [0, 0, 8, 7], 'e': [0, 0, 5, 7], 'w': [0, 0, 5, 7], 's': [0, 0, 8, 7], 'u': [0, 0, 8, 5], 'd': [0, 0, 8, 5]}, shade=False)
    m.box(4.5, 15, 4.5, 11.5, 16.5, 8.5, 'ag:white_cloud', shade=False)
    for i, x in enumerate((4, 6.5, 9)):
        m.box(x, 5 + (i % 2), 5, x + 3, 8, 8, 'ag:white_cloud', shade=False)
    m.box(1.5, 10, 5.5, 4, 11.5, 7, 'ag:white_cloud', shade=False, rot=('z', 22.5, (4, 10.5, 6)))
    m.box(12, 10, 5.5, 14.5, 11.5, 7, 'ag:white_cloud', shade=False, rot=('z', -22.5, (12, 10.5, 6)))


@style('witchs_grave', "Witch's Grave", 'spooky', R('PHP|CBC|SSS', {'P': 'purple_wool', 'H': 'cauldron', 'C': 'black_wool', 'B': 'bone', 'S': 'stone_bricks'}), light=6)
def _(m):
    mound(m, 'mud', 1, 1, 15, 15, 1.2)
    headstone(m, 'stone_bricks', 3, 13, 1, 9, 11, 13, 1)
    engrave(m, 'star', 8, 4, 10.99)
    m.box(1.5, 11, 9.5, 14.5, 11.8, 14.5, 'black_wool')
    m.box(4.5, 11.8, 10, 11.5, 14, 14, 'black_wool')
    m.box(4.4, 11.8, 9.9, 11.6, 12.6, 14.1, 'purple_wool')
    m.box(5.5, 14, 11, 10, 16, 13.5, 'black_wool', rot=('z', -22.5, (8, 14, 12)))
    m.box(7, 16, 11.5, 9.5, 18, 13, 'black_wool', rot=('z', -45, (8, 16, 12)))
    m.box(2, 1, 2, 8, 6, 8, {'side': 'cauldron_side', 'top': 'cauldron_top', 'bottom': 'cauldron_bottom'}, uv={'side': [0, 4, 6, 9], 'u': [0, 0, 6, 6]})
    m.box(2.5, 5.5, 2.5, 7.5, 5.6, 7.5, 'ag:ectoplasm', faces='u')
    m.cross(5, 0, 5, 6, 3, 'fire_0', uv=[5, 13, 11, 16])
    r = ('z', 22.5, (12, 1, 4))
    m.box(11.5, 1, 3.5, 12.5, 13, 4.5, 'stripped_spruce_log', rot=r)
    m.box(10.5, 1, 3, 13.5, 4, 5, 'hay_block_side', rot=r)


@style('spider_grave', 'Spider Grave', 'spooky', R('W W|EBE|SSS', {'W': 'cobweb', 'E': 'spider_eye', 'S': 'stone', 'B': 'bone'}))
def _(m):
    mound(m, 'coarse_dirt', 1, 1, 15, 15, 1.2)
    headstone(m, 'cracked_stone_bricks', 3, 13, 1, 11, 10, 12, 2)
    engrave(m, 'skull', 8, 6, 9.99)
    m.cross(3, 10, 11, 6, 6, 'cobweb', uv=[5, 5, 11, 11])
    m.cross(14, 1, 12.5, 5, 5, 'cobweb', uv=[5, 5, 10, 10])
    m.box(8, 1, 3, 13, 3, 7, 'black_wool')
    m.box(12, 1.5, 3.5, 14.5, 3, 6.5, 'black_wool')
    for i, x in enumerate((8.5, 10, 11.5)):
        m.box(x, 1, 1.5, x + 0.6, 3.5, 3, 'black_wool', rot=('x', 22.5, (x, 3, 3)))
        m.box(x, 1, 7, x + 0.6, 3.5, 8.5, 'black_wool', rot=('x', -22.5, (x, 3, 7)))
    m.box(12.5, 2, 3.49, 14.5, 3, 3.49, 'redstone_block', faces='n')


@style('scarecrow', 'Scarecrow', 'spooky', R(' P |HBH| S ', {'P': 'carved_pumpkin', 'H': 'hay_block', 'B': 'bone', 'S': 'stick'}))
def _(m):
    mound(m, 'coarse_dirt', 3, 3, 13, 14, 1, top='rooted_dirt')
    m.box(7.5, 0, 10, 8.5, 9, 11, 'stripped_spruce_log')
    m.box(5, 9, 8.5, 11, 17, 12.5, 'ag:rags')
    m.box(5, 9, 8.4, 11, 11, 12.6, 'hay_block_side')
    m.box(0, 14, 9.5, 16, 15, 11, 'stripped_spruce_log')
    m.box(0.5, 13, 9, 4, 15.5, 11.5, 'ag:rags')
    m.box(12, 13, 9, 15.5, 15.5, 11.5, 'ag:rags')
    m.box(-0.5, 12, 9.5, 0.5, 15, 11, 'hay_block_side')
    m.box(15.5, 12, 9.5, 16.5, 15, 11, 'hay_block_side')
    m.box(3.5, 17, 6, 12.5, 26, 15, {'n': 'carved_pumpkin', 'side': 'pumpkin_side', 'top': 'pumpkin_top'},
          uv={'n': [3.5, 3.5, 12.5, 12.5], 'side': [3.5, 3.5, 12.5, 12.5], 'u': [3.5, 3.5, 12.5, 12.5]})
    m.box(2.5, 26, 5, 13.5, 26.8, 16, 'brown_wool')
    m.box(5, 26.8, 8, 11, 29, 13, 'brown_wool')


@style('hollow_tree', 'Hollow Tree', 'spooky', R(' L |LBL|DLD', {'L': 'dark_oak_log', 'B': 'bone', 'D': 'coarse_dirt'}), light=8)
def _(m):
    mound(m, 'coarse_dirt', 1, 1, 15, 15, 1, top='podzol_top')
    t = {'side': 'dark_oak_log', 'top': 'dark_oak_log_top'}
    m.box(5, 0, 7, 11, 16, 13, t)
    m.box(6, 1, 6.9, 10, 7, 7, 'black_concrete', faces='n')
    m.box(6.5, 4, 6.8, 9.5, 5, 6.8, 'ag:eyes', faces='n', uv=[9, 1, 12, 2])
    m.box(4, 12, 9, 8, 14, 11, t, rot=('z', 45, (6, 13, 10)))
    m.box(0, 16, 9, 6, 18, 11, t, rot=('z', -22.5, (5, 16, 10)))
    m.box(9, 14, 8, 15, 16, 10, t, rot=('z', 22.5, (10, 15, 9)))
    m.box(12, 17, 8, 16, 18.5, 9.5, t, rot=('z', 45, (13, 17, 9)))
    m.box(6, 16, 8, 9, 22, 11, t, rot=('x', -22.5, (7.5, 16, 9.5)))
    chain(m, 2.5, 10, 9, 15.5)
    lantern(m, 0, 7, 2, tex='soul_lantern')
    for (x1, z1, x2, z2) in ((3, 8, 5, 12), (11, 9, 13, 12), (6, 13, 10, 15)):
        m.box(x1, 0, z1, x2, 2, z2, t)


# ================================================================ EXTRAS
@style('skull_pile', 'Skull Pile', 'horror', R('SSS|SBS|BBB', {'S': 'skeleton_skull', 'B': 'bone'}))
def _(m):
    m.box(1, 0, 1, 15, 0.5, 15, 'gravel')
    pts = [(1, 0, 3, 0), (5.5, 0, 2, 22.5), (10, 0, 3, -22.5), (2, 0, 8.5, 45), (7, 0, 8, 0), (11, 0, 9, 22.5),
           (3.5, 5.5, 5, -22.5), (8.5, 5.5, 5.5, 22.5), (6, 5.5, 9.5, 0), (6, 11, 6.5, 22.5)]
    for (x, y, z, a) in pts:
        skull(m, x, y, z, rot=('y', a, (x + 3, y, z + 3)) if a else None)
    m.box(1, 0.5, 12, 15, 1.5, 13, 'ag:bone', rot=('y', 22.5, (8, 0.5, 12.5)))
    m.box(12, 0.5, 1, 13, 1.5, 7, 'ag:bone', rot=('y', -22.5, (12.5, 0.5, 4)))


@style('ribcage', 'Giant Ribcage', 'horror', R('B B|BSB|BBB', {'B': 'bone_block', 'S': 'skeleton_skull'}), head=(8, 2.5, 4.5))
def _(m):
    mound(m, 'coarse_dirt', 0, 0, 16, 16, 1, top='podzol_top')
    m.box(7, 0.5, 0, 9, 2.5, 16, 'ag:bone')
    for z in (2, 5.5, 9, 12.5):
        m.box(1, 0, z, 3, 10, z + 1.5, 'ag:bone', rot=('z', -22.5, (2, 0, z)))
        m.box(13, 0, z, 15, 10, z + 1.5, 'ag:bone', rot=('z', 22.5, (14, 0, z)))
        m.box(3, 10, z, 6.5, 12, z + 1.5, 'ag:bone', rot=('z', -22.5, (5, 10, z)))
        m.box(9.5, 10, z, 13, 12, z + 1.5, 'ag:bone', rot=('z', 22.5, (11, 10, z)))
    skull(m, 5, 0.5, -1.5, small=False, rot=('x', 22.5, (8, 0.5, 1.5)))


@style('broken_statue', 'Broken Statue', 'overworld', R('C C|CBC|SSS', {'C': 'chiseled_stone_bricks', 'S': 'stone_bricks', 'B': 'bone'}))
def _(m):
    mound(m, 'moss_block', 1, 1, 15, 15, 1, side='rooted_dirt')
    m.box(3, 0, 7, 13, 3, 14, 'stone_bricks')
    m.box(5, 3, 8, 11, 10, 12, 'cracked_stone_bricks')
    m.box(4.5, 10, 8.5, 6.5, 13, 11.5, 'cracked_stone_bricks')
    m.box(9, 10, 8.5, 11, 12, 11.5, 'cracked_stone_bricks')
    m.box(3, 0.5, 1.5, 7, 4.5, 5.5, 'stone', rot=('y', 22.5, (5, 0.5, 3.5)))
    m.box(9, 0.5, 2, 15, 2, 4, 'cracked_stone_bricks', rot=('y', -22.5, (12, 0.5, 3)))
    m.box(11, 0.5, 4.5, 13, 5.5, 6.5, 'cracked_stone_bricks', rot=('z', 45, (12, 0.5, 5.5)))
    m.box(5, 3, 7.99, 11, 9, 7.99, 'ag:crack', faces='n', uv=[3, 3, 9, 9])
    m.box(4.5, 9.5, 8, 11.5, 10.5, 12.5, 'moss_block')


# ================================================================ SIMPLE
@style('plain_slab', 'Plain Slab', 'simple', R('   | B |SSS', {'B': 'bone', 'S': 'smooth_stone'}))
def _(m):
    m.box(3, 0, 2, 13, 1.5, 14, 'smooth_stone')


@style('small_headstone', 'Small Headstone', 'simple', R('   | S | B ', {'S': 'stone', 'B': 'bone'}))
def _(m):
    headstone(m, 'stone', 5, 11, 0, 6, 10, 12, 1)


@style('square_headstone', 'Square Headstone', 'simple', R(' A | A | B ', {'A': 'polished_andesite', 'B': 'bone'}))
def _(m):
    m.box(3, 0, 9, 13, 1, 13, 'stone_bricks')
    m.box(4, 1, 10, 12, 10, 12, 'polished_andesite')


@style('stick_cross', 'Stick Cross', 'simple', R(' S |SBS| S ', {'S': 'stick', 'B': 'bone'}))
def _(m):
    m.box(7.5, 0, 10, 8.5, 10, 11, 'stripped_oak_log')
    m.box(5, 7, 10, 11, 8, 11, 'stripped_oak_log')
    m.box(7.3, 6.8, 9.8, 8.7, 8.2, 11.2, 'brown_wool')


@style('plank_marker', 'Plank Marker', 'simple', R(' P | P | B ', {'P': 'oak_planks', 'B': 'bone'}))
def _(m):
    m.box(5.5, 0, 10, 10.5, 8, 11, 'oak_planks')
    m.box(6.5, 8, 10, 9.5, 9, 11, 'oak_planks')


@style('dirt_mound', 'Dirt Mound', 'simple', R('   | B |DDD', {'B': 'bone', 'D': 'dirt'}))
def _(m):
    mound(m, 'dirt', 3, 2, 13, 14, 2.5, top='rooted_dirt')
    plant(m, 10.5, 5, 'poppy', 6, 8, 2.5)


@style('stone_pile', 'Stone Pile', 'simple', R('   |CBC|CCC', {'C': 'cobblestone', 'B': 'bone'}))
def _(m):
    rubble(m, [(3, 6, 4), (8, 8, 4), (5, 10, 3.5), (6.5, 6.5, 3)], 'cobblestone')
    m.box(6, 2.5, 7.5, 9, 5, 10.5, 'cobblestone', rot=('y', 22.5, (7.5, 2.5, 9)))


@style('simple_cross', 'Simple Cross', 'simple', R(' S |SBS| S ', {'S': 'stone', 'B': 'bone'}))
def _(m):
    m.box(7, 0, 10, 9, 13, 12, 'stone')
    m.box(4, 8, 10, 12, 10, 12, 'stone')


@style('flat_plaque', 'Flat Plaque', 'simple', R('   | B |DDD', {'B': 'bone', 'D': 'polished_deepslate'}))
def _(m):
    m.box(4, 0, 4, 12, 0.75, 11, 'polished_deepslate')
    m.flat(5.5, 5.5, 10.5, 9.5, 0.8, 'ag:engrave_light', uv=[0, 12, 5, 16])


@style('brick_marker', 'Brick Marker', 'simple', R(' S | K | B ', {'S': 'smooth_stone', 'K': 'bricks', 'B': 'bone'}))
def _(m):
    m.box(6, 0, 9, 10, 10, 13, 'bricks')
    m.box(5.5, 10, 8.5, 10.5, 11, 13.5, 'smooth_stone')


@style('marker_post', 'Marker Post', 'simple', R('PPP| F | B ', {'P': 'oak_planks', 'F': 'oak_fence', 'B': 'bone'}))
def _(m):
    m.box(7, 0, 10, 9, 12, 12, 'oak_planks')
    m.box(3, 7, 9, 13, 11, 10, 'oak_planks')
    m.box(4, 7.5, 8.95, 13, 10.5, 8.95, 'ag:engrave', faces='n', uv=[0, 12, 9, 15])


@style('wooden_box', 'Wooden Box', 'simple', R('PPP|PBP|   ', {'P': 'spruce_planks', 'B': 'bone'}))
def _(m):
    m.box(4, 0, 4, 12, 6, 12, 'spruce_planks')
    for y in (0.5, 5):
        m.box(3.8, y, 3.8, 12.2, y + 0.5, 12.2, 'stripped_dark_oak_log')


@style('iron_plate', 'Iron Plate', 'simple', R('III| I | B ', {'I': 'iron_ingot', 'B': 'bone'}))
def _(m):
    m.box(7.5, 0, 10.5, 8.5, 7, 11.5, 'anvil')
    m.box(4, 6, 10, 12, 11, 11, 'iron_block')
    engrave(m, 'lines', 8, 6.5, 9.99)


@style('flower_pot_grave', 'Flower Pot Grave', 'simple', R(' F | P |SBS', {'F': 'poppy', 'P': 'flower_pot', 'S': 'smooth_stone', 'B': 'bone'}))
def _(m):
    m.box(4, 0, 5, 12, 1, 12, 'smooth_stone')
    m.box(6, 1, 6.5, 10, 5, 10.5, 'flower_pot', uv=[5, 10, 9, 14])
    m.box(6.5, 4.5, 7, 9.5, 4.6, 10, 'dirt', faces='u')
    plant(m, 8, 8.5, 'poppy', 6, 8, 4.6)


@style('candle_stone', 'Candle Stone', 'simple', R(' C | S | B ', {'C': 'candle', 'S': 'stone', 'B': 'bone'}), light=6)
def _(m):
    headstone(m, 'stone', 5, 11, 0, 5, 9, 12, 1)
    candle(m, 7, 10, 6, 3)


@style('concrete_block', 'Concrete Block', 'simple', R(' C | C |GBG', {'C': 'light_gray_concrete', 'G': 'gray_concrete', 'B': 'bone'}))
def _(m):
    m.box(3, 0, 9, 13, 1, 13, 'gray_concrete')
    m.box(4, 1, 10, 12, 10, 12, 'light_gray_concrete')
    engrave(m, 'rip', 8, 5, 9.99)


@style('bone_marker', 'Bone Marker', 'simple', R(' B | B |DDD', {'B': 'bone', 'D': 'coarse_dirt'}))
def _(m):
    mound(m, 'coarse_dirt', 4, 4, 12, 13, 1.2)
    r = ('z', 22.5, (8, 1, 8.5))
    m.box(7.5, 0, 8, 8.5, 9, 9, 'ag:bone', rot=r)
    m.box(6.5, 9, 7.5, 8, 10.5, 9.5, 'ag:bone', rot=r)
    m.box(8, 9, 7.5, 9.5, 10.5, 9.5, 'ag:bone', rot=r)


@style('sign_grave', 'Sign Grave', 'simple', R('PPP|PPP|DBD', {'P': 'oak_planks', 'D': 'dirt', 'B': 'bone'}))
def _(m):
    mound(m, 'dirt', 3, 1, 13, 14, 1.2, top='rooted_dirt')
    m.box(7.5, 0, 10, 8.5, 7, 11, 'stripped_oak_log')
    m.box(3, 6, 10, 13, 12, 11, 'oak_planks')
    m.box(3.5, 7, 9.95, 12.5, 11, 9.95, 'ag:engrave', faces='n', uv=[0, 12, 9, 16])


@style('mini_cairn', 'Mini Cairn', 'simple', R(' S | A |BTB', {'S': 'stone', 'A': 'andesite', 'T': 'tuff', 'B': 'bone'}))
def _(m):
    m.box(5, 0, 8, 11, 2.5, 13, 'tuff', rot=('y', 22.5, (8, 0, 10.5)))
    m.box(6, 2.5, 8.5, 10, 4.5, 12, 'andesite', rot=('y', -22.5, (8, 2.5, 10.25)))
    m.box(7, 4.5, 9.5, 9, 6, 11, 'stone')


@style('banner_pole', 'Banner Pole', 'simple', R(' WW| SW| B ', {'W': 'red_wool', 'S': 'stick', 'B': 'bone'}))
def _(m):
    mound(m, 'dirt', 5, 6, 11, 14, 1, top='rooted_dirt')
    m.box(7.5, 0, 10, 8.5, 18, 11, 'stripped_spruce_log')
    m.box(8.5, 11, 10.25, 14, 17, 10.75, 'red_wool')
    m.box(8.5, 17, 10, 14.5, 17.5, 11, 'stripped_spruce_log')


@style('lonely_cross', 'Lonely Cross', 'simple', R(' L |LBL|FL ', {'L': 'dark_oak_log', 'B': 'bone', 'F': 'poppy'}))
def _(m):
    t = {'side': 'dark_oak_log', 'top': 'dark_oak_log_top', 'bottom': 'dark_oak_log_top'}
    m.box(6.5, 0, 9.5, 9.5, 14, 12.5, t)
    m.box(1.5, 8.5, 9.75, 14.5, 11, 12.25, t)
    m.box(6, 13, 9, 10, 17, 13, 'dark_oak_log', rot=('z', 22.5, (8, 15, 11)))
    m.box(6.5, 16.5, 9.5, 9.5, 18, 12.5, 'dark_oak_log', rot=('z', 45, (8, 17, 11)))
    # a real 3D poppy
    g = 'green_concrete'
    m.box(3.5, 0, 4, 4.5, 7, 5, g, rot=('z', -22.5, (4, 0, 4.5)))
    m.box(1.5, 2, 3.5, 3.5, 2.8, 5.5, g, rot=('z', 22.5, (3.5, 2.4, 4.5)))
    m.box(4.5, 3, 3.5, 6.5, 3.8, 5.5, g, rot=('z', -22.5, (4.5, 3.4, 4.5)))
    cx, cy, cz = 5.2, 6.5, 4.5
    m.box(cx - 2, cy, cz - 2, cx + 2, cy + 3, cz + 2, 'red_concrete')
    m.box(cx - 3, cy + 0.5, cz - 1, cx + 3, cy + 2.5, cz + 1, 'red_concrete')
    m.box(cx - 1, cy + 0.5, cz - 3, cx + 1, cy + 2.5, cz + 3, 'red_concrete')
    m.box(cx - 0.75, cy + 3, cz - 0.75, cx + 0.75, cy + 3.2, cz + 0.75, 'black_concrete')
    for (x, z, tx) in ((11.5, 5, 'wheat_stage7'), (3, 11, 'wheat_stage6')):
        m.cross(x, 0, z, 4, 6, tx, uv=[6, 10, 10, 16])


# ================================================================ INSPIRED BY CLASSIC GRAVEYARD MODS (own designs)
@style('stone_sarcophagus', 'Stone Sarcophagus', 'overworld', R('SSS|SBS|CCC', {'S': 'smooth_stone', 'B': 'bone', 'C': 'chiseled_stone_bricks'}))
def _(m):
    m.box(2, 0, 1, 14, 1, 15, 'chiseled_stone_bricks')
    m.box(3, 1, 2, 13, 6, 14, 'stone_bricks')
    m.box(2.5, 6, 1.5, 13.5, 7.5, 14.5, 'smooth_stone')
    m.box(4, 7.5, 3, 12, 8.5, 13, 'smooth_stone')
    m.box(6, 8.5, 10, 10, 10, 13, 'smooth_stone')
    engrave(m, 'cross', 8, 0.5, 1.95, 'ag:engrave')


@style('ossuary_wall', 'Ossuary Wall', 'horror', R('SKS|KBK|KKK', {'S': 'skeleton_skull', 'K': 'bone_block', 'B': 'bone'}))
def _(m):
    m.box(0, 0, 10, 16, 16, 15, {'side': 'bone_block_side', 'top': 'bone_block_top'})
    for (x, y) in ((1, 1.5), (6, 1.5), (11, 1.5), (3.5, 6.5), (8.5, 6.5), (1, 11.5), (6, 11.5), (11, 11.5)):
        m.box(x - 0.5, y - 0.5, 9.95, x + 4.5, y + 4.5, 9.95, 'black_concrete', faces='n')
        skull(m, x, y, 7.5, small=True)
    m.box(0, 0, 0, 16, 0.5, 10, 'gravel')


@style('brazier_grave', 'Brazier Grave', 'spooky', R('F F|IBI|SSS', {'F': 'soul_campfire', 'I': 'iron_bars', 'B': 'bone', 'S': 'stone_bricks'}), light=13)
def _(m):
    mound(m, 'coarse_dirt', 2, 1, 14, 14, 1.2)
    headstone(m, 'stone_bricks', 4, 12, 1, 10, 10, 12, 2)
    engrave(m, 'skull', 8, 6, 9.99)
    for x in (0.5, 12.5):
        m.box(x + 1, 0, 2.5, x + 2, 6, 3.5, 'anvil')
        m.box(x, 6, 1, x + 3, 7, 5, 'anvil')
        m.box(x - 0.5, 7, 0.5, x + 3.5, 8.5, 5.5, 'anvil')
        m.cross(x + 1.5, 8.5, 3, 3, 4, 'soul_fire_0', uv=[6.5, 9, 9.5, 13])


@style('urn_shrine', 'Urn Shrine', 'overworld', R(' U |TBT|SSS', {'U': 'decorated_pot', 'T': 'terracotta', 'B': 'bone', 'S': 'smooth_stone'}))
def _(m):
    m.box(3, 0, 5, 13, 5, 13, 'smooth_stone')
    m.box(2.5, 5, 4.5, 13.5, 6, 13.5, 'polished_andesite')
    m.box(5.5, 6, 6.5, 10.5, 12, 11.5, 'terracotta')
    m.box(5, 7.5, 6, 11, 10, 12, 'orange_glazed_terracotta', uv={'side': [0, 0, 6, 2.5], 'u': [0, 0, 6, 6], 'd': [0, 0, 6, 6]})
    m.box(6.5, 12, 7.5, 9.5, 13, 10.5, 'terracotta')
    m.box(6, 13, 7, 10, 14, 11, 'terracotta')
    for (x, z) in ((1, 1), (12, 1.5)):
        m.box(x, 0, z, x + 3, 3.5, z + 3, 'terracotta')
        m.box(x + 0.5, 3.5, z + 0.5, x + 2.5, 4.5, z + 2.5, 'terracotta')
    engrave(m, 'lines', 8, 0.8, 4.95)


@style('raven_perch', 'Raven Perch', 'spooky', R(' F |SBS| S ', {'F': 'feather', 'S': 'stone', 'B': 'bone'}))
def _(m):
    mound(m, 'podzol_top', 2, 1, 14, 14, 1.2, side='rooted_dirt')
    headstone(m, 'cobblestone', 3, 13, 1, 10, 10, 12, 1)
    engrave(m, 'rip', 8, 5, 9.99)
    # a black bird sitting on top
    b = 'black_wool'
    m.box(5.5, 12, 9.5, 9.5, 15, 12.5, b)
    m.box(4.5, 14, 10, 6.5, 16.5, 12, b)
    m.box(3.5, 15, 10.5, 4.5, 15.8, 11.5, 'yellow_terracotta')
    m.box(4.6, 15.3, 9.95, 5.4, 16, 9.95, 'ag:eyes', faces='n', uv=[1, 1, 2, 2], shade=False)
    m.box(9.5, 12.5, 10, 12.5, 13.5, 12, b, rot=('z', -22.5, (9.5, 13, 11)))
    m.box(6, 12.2, 9.3, 9, 14.5, 9.5, 'gray_wool')
    m.box(6, 12.2, 12.5, 9, 14.5, 12.7, 'gray_wool')


@style('gallows', 'Gallows', 'horror', R('LLL|LR | LB', {'L': 'dark_oak_log', 'R': 'lead', 'B': 'bone'}))
def _(m):
    m.box(0, 0, 2, 16, 2, 14, 'dark_oak_planks')
    m.box(12, 2, 7, 14, 26, 9, 'dark_oak_log')
    m.box(3, 24, 7, 14, 26, 9, 'dark_oak_log')
    m.box(10, 20, 7.2, 12, 24, 8.8, 'dark_oak_log', rot=('z', -45, (12, 22, 8)))
    m.box(5.5, 14, 7.5, 6.5, 24, 8.5, 'ag:rope')
    for (x1, y1, x2, y2) in ((4, 10, 8, 11), (4, 13, 8, 14), (4, 11, 5, 13), (7, 11, 8, 13)):
        m.box(x1, y1, 7.5, x2, y2, 8.5, 'ag:rope')
    m.box(3, 2, 6, 9, 4, 10, 'oak_planks')


@style('mushroom_grave', 'Mushroom Grave', 'overworld', R('RBR| D |DDD', {'R': 'red_mushroom', 'B': 'bone', 'D': 'mycelium'}))
def _(m):
    m.box(1, 0, 1, 15, 1.5, 15, {'top': 'mycelium_top', 'side': 'mycelium_side', 'bottom': 'dirt'})
    headstone(m, 'mossy_cobblestone', 4, 12, 1.5, 8, 11, 13, 1)
    m.box(2, 1.5, 4, 4, 9, 6, 'mushroom_stem')
    m.box(-1, 9, 1, 7, 12, 9, 'red_mushroom_block')
    m.box(0, 12, 2, 6, 13, 8, 'red_mushroom_block')
    m.box(12, 1.5, 5, 13.5, 6, 6.5, 'mushroom_stem')
    m.box(10, 6, 3, 15.5, 7.5, 8.5, 'brown_mushroom_block')
    plant(m, 8, 3.5, 'red_mushroom', 6, 6, 1.5)
    plant(m, 13.5, 12, 'brown_mushroom', 6, 6, 1.5)


@style('pedestal_grave', 'Pedestal Grave', 'overworld', R(' G | Q |BSB', {'G': 'glass', 'Q': 'quartz_pillar', 'B': 'bone', 'S': 'stone_bricks'}))
def _(m):
    m.box(3, 0, 3, 13, 2, 13, 'stone_bricks')
    m.box(4, 2, 4, 12, 3, 12, 'polished_andesite')
    m.box(5.5, 3, 5.5, 10.5, 12, 10.5, {'side': 'quartz_pillar', 'top': 'quartz_pillar_top'})
    m.box(4.5, 12, 4.5, 11.5, 13, 11.5, 'polished_andesite')
    m.box(6, 13, 6, 10, 17, 10, 'light_blue_stained_glass', rot=('y', 45, (8, 15, 8)))
    engrave(m, 'rip', 8, 5.5, 5.45)


@style('bone_staff', 'Bone Staff', 'horror', R(' S | B | B ', {'S': 'wither_skeleton_skull', 'B': 'bone'}), light=4)
def _(m):
    mound(m, 'soul_soil', 3, 3, 13, 14, 1.2)
    r = ('x', -22.5, (8, 0, 9))
    m.box(7.5, 0, 8.5, 8.5, 16, 9.5, 'ag:bone', rot=r)
    for y in (4, 8, 12):
        m.box(7, y, 8, 9, y + 1, 10, 'ag:bone', rot=r)
    m.box(5, 16, 6, 11, 22, 12, 'ag:wither_skull', rot=r,
          uv={'n': [0, 0, 6, 6], 'side': [6, 0, 12, 6], 'u': [0, 6, 6, 12], 'd': [6, 6, 12, 12]})
    m.box(6.3, 18.5, 5.9, 7.3, 19.5, 5.9, 'ag:eyes', faces='n', uv=[7, 6, 8, 7], shade=False, rot=r)
    m.box(8.7, 18.5, 5.9, 9.7, 19.5, 5.9, 'ag:eyes', faces='n', uv=[7, 6, 8, 7], shade=False, rot=r)
    rubble(m, [(3, 3, 2), (11, 4, 2)], 'ag:bone')


@style('crypt_stairs', 'Crypt Stairs', 'horror', R('SSS|S S|SBS', {'S': 'stone_bricks', 'B': 'bone'}), light=9)
def _(m):
    m.box(0, 0, 0, 16, 1, 16, 'stone_bricks')
    m.box(1, 1, 9, 15, 13, 16, 'mossy_stone_bricks')
    m.box(0, 13, 8.5, 16, 15, 16, 'stone_bricks')
    m.box(4, 1, 8.9, 12, 10, 9, 'black_concrete', faces='n')
    m.box(3, 10, 8, 13, 11, 9, 'chiseled_stone_bricks')
    for i, z in enumerate((5, 6.5, 8)):
        m.box(4, 0.99 - i * 0.33, z - 1.5, 12, 1.01 - i * 0.33, z, 'stone_bricks', faces='u')
    torch(m, 1.5, 6, 1, 'soul_torch')
    torch(m, 12.5, 6, 1, 'soul_torch')
    engrave(m, 'skull', 8, 13.5, 8.45)


@style('wither_bones', 'Wither Bone Pile', 'nether', R('W W|BBB|SSS', {'W': 'wither_skeleton_skull', 'B': 'bone', 'S': 'soul_soil'}))
def _(m):
    m.box(1, 0, 1, 15, 1, 15, 'soul_soil')
    for i, (x, z, a) in enumerate(((2, 4, 22.5), (6, 7, -22.5), (3, 10, 45), (9, 3, 0), (8, 11, 22.5), (11, 6, -45))):
        m.box(x, 1 + (i % 2), z, x + 6, 2 + (i % 2), z + 1, 'ag:wither_bone', rot=('y', a, (x + 3, 1, z)) if a else None)
    skull(m, 5, 1, 4, tex='ag:wither_skull')
    skull(m, 9.5, 2, 9, small=True, tex='ag:wither_skull', rot=('y', -22.5, (11.5, 2, 11)))


# ================================================================ CLASSIC HEADSTONE SET (5 shapes x 5 materials)
MATERIALS = [
    ('stone', 'Stone', 'stone', 'stone', 'ag:engrave'),
    ('cobblestone', 'Cobblestone', 'cobblestone', 'cobblestone', 'ag:engrave'),
    ('wooden', 'Wooden', 'oak_planks', 'oak_planks', 'ag:engrave'),
    ('golden', 'Golden', 'gold_block', 'gold_ingot', 'ag:engrave'),
    ('deepslate', 'Deepslate', 'polished_deepslate', 'polished_deepslate', 'ag:engrave_light'),
]


def _classic(shape, mat, tex, ink):
    def build(m):
        if shape == 'upright':
            m.box(3, 0, 9, 13, 1, 13, tex)
            headstone(m, tex, 4, 12, 1, 10, 10, 12, 2)
            engrave(m, 'rip', 8, 6.5, 9.99, ink)
            engrave(m, 'lines', 8, 2, 9.99, ink)
        elif shape == 'slanted':
            m.box(3, 0, 5, 13, 1.5, 14, tex)
            r = ('x', 22.5, (8, 1.5, 13))
            m.box(4, 1.5, 9, 12, 8, 13, tex, rot=r)
            m.box(3.5, 2.5, 8.99, 12.5, 7.5, 8.99, ink, faces='n', uv=[0, 0, 9, 5], rot=r)
        elif shape == 'cross':
            m.box(4, 0, 9, 12, 2, 13, tex)
            m.box(7, 2, 10, 9, 15, 12, tex)
            m.box(4, 10, 10, 12, 12, 12, tex)
        elif shape == 'wall':
            m.box(2, 2, 14.5, 14, 14, 16, tex)
            m.box(3, 13, 14, 13, 15, 16, tex)
            m.box(1.5, 1.5, 14, 14.5, 2.5, 16, tex)
            engrave(m, 'cross', 8, 7, 14.49, ink)
            engrave(m, 'lines', 8, 3, 14.49, ink)
        else:  # gravel grave bed
            m.box(3, 0, 1, 13, 1.5, 12, 'gravel')
            m.box(4, 1.5, 2, 12, 2.2, 11, 'gravel')
            m.box(2.5, 0, 0.5, 13.5, 1, 12.5, tex)
            headstone(m, tex, 4, 12, 0, 10, 12, 14, 2)
            engrave(m, 'rip', 8, 5, 11.99, ink)
    return build


SHAPES = [
    ('upright', 'Upright Headstone', ' M |MMM|B B'),
    ('slanted', 'Slanted Headstone', '  M| MM|BMM'),
    ('cross', 'Cross Headstone', ' M |MMM| MB'),
    ('wall', 'Wall Headstone', 'MMM|MBM|   '),
    ('gravel', 'Gravel Grave', ' M |GGG|BGB'),
]
for _shape, _sname, _pat in SHAPES:
    for _key, _mname, _tex, _item, _ink in MATERIALS:
        _keys = {'M': _item, 'B': 'bone'}
        if 'G' in _pat:
            _keys['G'] = 'gravel'
        style('%s_%s' % (_key, _shape + ('_grave' if _shape == 'gravel' else '_headstone')), '%s %s' % (_mname, _sname), 'overworld', R(_pat, _keys))(_classic(_shape, _key, _tex, _ink))
