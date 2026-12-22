"""Graveyard decorations: fences, gates, lamps, candles, statues, trees and the rest.

Order matters: a decoration's key is its block id, so keys never change once released.
"""
from models import Model
from styles import R, candle, lantern, chain, plant, skull, rubble, blood_pool, blood_on, wings, mound

DECOR = []


def decor(key, name, theme, recipe, light=0, gore=0, solid=True):
    """solid=False: you walk through it (flowers, candles, cobwebs, bones on the ground)."""
    def wrap(fn):
        DECOR.append(dict(key=key, name=name, theme=theme, recipe=recipe, light=light, gore=gore, solid=solid, build=fn))
        return fn
    return wrap


# ---------------------------------------------------------------- pieces
def spike_bar(m, x, y1, y2, z=7.5, tex='polished_blackstone'):
    m.box(x - 0.5, y1, z, x + 0.5, y2, z + 1, tex)
    m.box(x - 0.3, y2, z + 0.2, x + 0.3, y2 + 1.4, z + 0.8, tex)


def post(m, x, z, h, tex='dark_oak_log', w=2):
    m.box(x - w / 2, 0, z - w / 2, x + w / 2, h, z + w / 2, tex)


def bone(m, x, z, length, along='x', y=0, rot=None):
    t = 'ag:bone'
    if along == 'x':
        m.box(x, y, z, x + length, y + 1, z + 1, t, rot=rot)
        m.box(x - 0.6, y, z - 0.4, x + 0.6, y + 1.3, z + 1.4, t, rot=rot)
        m.box(x + length - 0.6, y, z - 0.4, x + length + 0.6, y + 1.3, z + 1.4, t, rot=rot)
    else:
        m.box(x, y, z, x + 1, y + 1, z + length, t, rot=rot)
        m.box(x - 0.4, y, z - 0.6, x + 1.4, y + 1.3, z + 0.6, t, rot=rot)
        m.box(x - 0.4, y, z + length - 0.6, x + 1.4, y + 1.3, z + length + 0.6, t, rot=rot)


def crow(m, x, y, z):
    """A black crow facing north."""
    m.box(x - 1.5, y, z - 2, x + 1.5, y + 3, z + 2, 'black_wool')          # body
    m.box(x - 1, y + 2.5, z - 3.5, x + 1, y + 4.5, z - 1.5, 'black_wool')  # head
    m.box(x - 0.4, y + 3, z - 4.8, x + 0.4, y + 3.6, z - 3.5, 'coal_block')  # beak
    m.box(x - 1.1, y + 3.6, z - 3, x + 1.1, y + 4.1, z - 2.6, 'redstone_block')  # eyes
    m.box(x - 1, y + 0.5, z + 2, x + 1, y + 1.5, z + 5, 'black_concrete')  # tail
    m.box(x - 2, y + 0.5, z - 1.5, x - 1.5, y + 2.5, z + 2.5, 'black_concrete')  # wings
    m.box(x + 1.5, y + 0.5, z - 1.5, x + 2, y + 2.5, z + 2.5, 'black_concrete')
    m.box(x - 1, y - 1, z - 0.5, x - 0.5, y, z, 'coal_block')             # feet
    m.box(x + 0.5, y - 1, z - 0.5, x + 1, y, z, 'coal_block')


def wax(m, x1, z1, x2, z2):
    m.box(x1, 0, z1, x2, 0.5, z2, 'white_wool')


# ================================================================ FENCES AND GATES
@decor('iron_graveyard_fence', 'Iron Graveyard Fence', 'spooky', R('III|I I|NNN', {'I': 'iron_bars', 'N': 'iron_nugget'}))
def _(m):
    m.box(0, 1, 7.5, 16, 2, 8.5, 'polished_blackstone')
    m.box(0, 11, 7.5, 16, 12, 8.5, 'polished_blackstone')
    for x in (1, 3.5, 6, 8.5, 11, 13.5, 15.5):
        spike_bar(m, min(x, 15.5), 0, 14)
    for x in (4.75, 9.75):  # little curls between the rails
        m.box(x - 1, 5.5, 7.6, x + 1, 7.5, 8.4, 'polished_blackstone')


@decor('iron_graveyard_gate', 'Iron Graveyard Gate', 'spooky', R('NIN|I I|III', {'I': 'iron_bars', 'N': 'iron_nugget'}))
def _(m):
    for x in (0, 14):
        m.box(x, 0, 6.5, x + 2, 26, 9.5, 'polished_blackstone')
        m.box(x - 0.5, 26, 6, x + 2.5, 27, 10, 'polished_blackstone_bricks')
        m.box(x + 0.5, 27, 7, x + 1.5, 29, 9, 'polished_blackstone')
    m.box(2, 1, 7.5, 14, 2, 8.5, 'polished_blackstone')
    m.box(2, 16, 7.5, 14, 17, 8.5, 'polished_blackstone')
    for x in (3, 5, 7, 9, 11, 13):
        spike_bar(m, x, 0, 18 if x in (7, 9) else 17)
    m.box(7.5, 19, 7.6, 8.5, 25, 8.4, 'polished_blackstone')  # cross over the gate
    m.box(5.5, 22, 7.6, 10.5, 23, 8.4, 'polished_blackstone')
    m.box(2, 23, 7.5, 14, 24, 8.5, 'polished_blackstone')


@decor('graveyard_pillar', 'Graveyard Pillar', 'spooky', R('SCS|S S|SSS', {'S': 'stone_bricks', 'C': 'chiseled_stone_bricks'}))
def _(m):
    m.box(3, 0, 3, 13, 2, 13, 'polished_andesite')
    m.box(4, 2, 4, 12, 14, 12, 'mossy_stone_bricks')
    m.box(3, 14, 3, 13, 16, 13, 'polished_andesite')
    m.box(5, 16, 5, 11, 17, 11, 'stone')
    skull(m, 5, 17, 5)


@decor('lantern_pillar', 'Lantern Pillar', 'spooky', R('SLS|S S|SSS', {'S': 'stone_bricks', 'L': 'lantern'}), light=15)
def _(m):
    m.box(3, 0, 3, 13, 2, 13, 'polished_andesite')
    m.box(4, 2, 4, 12, 13, 12, 'cracked_stone_bricks')
    m.box(3, 13, 3, 13, 15, 13, 'polished_andesite')
    lantern(m, 5, 5, 15)


@decor('graveyard_lamp_post', 'Graveyard Lamp Post', 'spooky', R('III|  L|  I', {'I': 'iron_bars', 'L': 'lantern'}), light=15)
def _(m):
    m.box(6, 0, 6, 10, 1, 10, 'polished_blackstone')
    m.box(7, 1, 7, 9, 30, 9, 'polished_blackstone')
    m.box(6.5, 4, 6.5, 9.5, 5, 9.5, 'polished_blackstone_bricks')
    m.box(2, 29, 7.25, 9, 30, 8.75, 'polished_blackstone')
    m.box(2.5, 28, 7.5, 3.5, 29, 8.5, 'chain')
    lantern(m, 0, 5, 19, hang=True)


@decor('soul_lamp_post', 'Soul Lamp Post', 'nether', R('III|  S|  I', {'I': 'iron_bars', 'S': 'soul_lantern'}), light=10)
def _(m):
    m.box(6, 0, 6, 10, 1, 10, 'blackstone')
    m.box(7, 1, 7, 9, 30, 9, 'blackstone')
    m.box(2, 29, 7.25, 9, 30, 8.75, 'blackstone')
    lantern(m, 0, 5, 19, tex='soul_lantern', hang=True)


# ================================================================ CANDLES AND LIGHTS
@decor('candle_cluster', 'Candle Cluster', 'spooky', R('CCC|CWC|   ', {'C': 'candle', 'W': 'white_wool'}), light=12, solid=False)
def _(m):
    wax(m, 3, 3, 13, 13)
    candle(m, 4, 4, 0.5, 6)
    candle(m, 7.5, 3.5, 0.5, 9)
    candle(m, 11, 5, 0.5, 5)
    candle(m, 5, 9, 0.5, 4)
    candle(m, 9, 9.5, 0.5, 7)


@decor('black_candle_cluster', 'Black Candle Cluster', 'horror', R('CCC|CWC|   ', {'C': 'black_candle', 'W': 'black_wool'}), light=12, solid=False)
def _(m):
    m.box(3, 0, 3, 13, 0.5, 13, 'black_wool')
    candle(m, 4, 4, 0.5, 6, 'black')
    candle(m, 7.5, 3.5, 0.5, 9, 'black')
    candle(m, 11, 5, 0.5, 5, 'black')
    candle(m, 5, 9, 0.5, 4, 'black')
    candle(m, 9, 9.5, 0.5, 7, 'black')


@decor('skull_candle', 'Skull Candle', 'horror', R(' C | S | W ', {'C': 'candle', 'S': 'skeleton_skull', 'W': 'white_wool'}), light=10, solid=False)
def _(m):
    skull(m, 5, 0, 5)
    m.box(6.5, 6.6, 6.5, 9.5, 7, 9.5, 'white_wool')  # melted wax
    candle(m, 7, 7, 6.6, 5)


@decor('candle_shrine', 'Memorial Candle Shrine', 'simple', R('CCC|SPS|SSS', {'C': 'candle', 'S': 'smooth_stone', 'P': 'poppy'}), light=13)
def _(m):
    m.box(1, 0, 4, 15, 6, 12, 'smooth_stone')
    m.box(0.5, 6, 3.5, 15.5, 7, 12.5, 'polished_andesite')
    for x, h in ((2, 5), (5, 7), (8.5, 6), (12, 4)):
        candle(m, x, 6, 7, h)
    plant(m, 8, 10.5, 'poppy', 6, 8, 7)


@decor('soul_brazier', 'Soul Brazier', 'nether', R('I I|ISI|BBB', {'I': 'iron_bars', 'S': 'soul_sand', 'B': 'blackstone'}), light=10)
def _(m):
    m.box(4, 0, 4, 12, 1, 12, 'blackstone')
    m.box(7, 1, 7, 9, 8, 9, 'blackstone')
    m.box(3, 8, 3, 13, 9, 13, 'blackstone')
    m.box(3, 9, 3, 13, 11, 4, 'blackstone')
    m.box(3, 9, 12, 13, 11, 13, 'blackstone')
    m.box(3, 9, 4, 4, 11, 12, 'blackstone')
    m.box(12, 9, 4, 13, 11, 12, 'blackstone')
    m.box(4, 9, 4, 12, 10, 12, 'soul_soil')
    m.cross(8, 10, 8, 8, 7, 'soul_fire_0', uv=[4, 9, 12, 16])


# ================================================================ BONES AND SKULLS
@decor('bone_pile', 'Bone Pile', 'horror', R('B B| B |BBB', {'B': 'bone'}), solid=False)
def _(m):
    bone(m, 2, 3, 7)
    bone(m, 9, 2, 6, 'z')
    bone(m, 4, 9, 8, rot=('y', 22.5, (8, 0, 9.5)))
    bone(m, 3, 6, 5, 'z', y=1)
    bone(m, 6, 12, 6, rot=('y', -22.5, (9, 0, 12.5)))
    skull(m, 10, 0, 8, small=True)


@decor('skull_heap', 'Heap of Skulls', 'horror', R('S S|SBS|   ', {'S': 'skeleton_skull', 'B': 'bone_block'}))
def _(m):
    skull(m, 2, 0, 3)
    skull(m, 8, 0, 4)
    skull(m, 5, 5.5, 4)
    skull(m, 5, 0, 9, small=True)
    bone(m, 1, 12, 6)


@decor('skulls_on_pikes', 'Skulls on Pikes', 'horror', R('S S|T T|T T', {'S': 'skeleton_skull', 'T': 'stick'}), gore=1)
def _(m):
    for x, h in ((3, 20), (8, 24), (13, 18)):
        m.box(x - 0.5, 0, 7.5, x + 0.5, h, 8.5, 'dark_oak_log')
        skull(m, x - 2, h - 1, 5, small=True)
        blood_on(m, x - 1, h - 6, x + 1, h - 1, 7.45)


@decor('meat_hook', 'Meat Hook', 'bloody', R(' C | C | I ', {'C': 'chain', 'I': 'iron_ingot'}), gore=2, solid=False)
def _(m):
    m.box(0, 30, 7, 16, 32, 9, 'dark_oak_log')
    chain(m, 8, 8, 16, 30)
    m.box(7.5, 11, 7.5, 8.5, 16, 8.5, 'iron_block')
    m.box(7.5, 10, 6.5, 8.5, 11, 8.5, 'iron_block')
    m.box(7.5, 11, 5.5, 8.5, 13, 6.5, 'iron_block')
    m.box(6, 3, 6, 10, 10, 10, 'ag:flesh')
    blood_on(m, 6, 3, 10, 10, 5.95)
    blood_pool(m, 4, 4, 12, 12)


# ================================================================ STATUES AND MONUMENTS
@decor('tall_celtic_cross', 'Tall Ringed Cross', 'simple', R(' S |SSS|PSP', {'S': 'stone_bricks', 'P': 'polished_andesite'}))
def _(m):
    m.box(3, 0, 5, 13, 3, 11, 'polished_andesite')
    m.box(6.5, 3, 7, 9.5, 28, 9, 'stone')
    m.box(2.5, 18, 7, 13.5, 21, 9, 'stone')
    for x1, y1, x2, y2 in ((4, 15, 12, 16), (4, 23, 12, 24), (4, 15, 5, 24), (11, 15, 12, 24)):
        m.box(x1, y1, 7.2, x2, y2, 8.8, 'stone')
    m.box(7, 6, 6.8, 9, 15, 7, 'mossy_cobblestone', faces='n')


@decor('obelisk', 'Obelisk', 'simple', R(' S | S |SPS', {'S': 'smooth_stone', 'P': 'polished_diorite'}))
def _(m):
    m.box(2, 0, 2, 14, 2, 14, 'polished_diorite')
    m.box(3, 2, 3, 13, 4, 13, 'smooth_stone')
    for i, y in enumerate(range(4, 28, 4)):
        d = i * 0.5
        m.box(4 + d, y, 4 + d, 12 - d, y + 4, 12 - d, 'smooth_stone')
    m.box(6.5, 28, 6.5, 9.5, 30, 9.5, 'smooth_stone')
    m.box(7.25, 30, 7.25, 8.75, 31, 8.75, 'gold_block')


@decor('weeping_angel', 'Weeping Angel Statue', 'simple', R(' F |SSS| S ', {'F': 'feather', 'S': 'stone'}))
def _(m):
    m.box(3, 0, 4, 13, 3, 12, 'cobblestone')
    m.box(5, 3, 6, 11, 16, 10, 'stone')                      # robe
    m.box(4.5, 3, 5.5, 11.5, 8, 10.5, 'stone')
    m.box(5.5, 16, 6.5, 10.5, 21, 9.5, 'stone')              # chest
    m.box(6, 21, 6, 10, 25, 10, 'stone')                     # head, bowed
    m.box(5.5, 18, 3.5, 7.5, 24, 6, 'stone')                 # arms up to the face
    m.box(8.5, 18, 3.5, 10.5, 24, 6, 'stone')
    m.box(6, 21.5, 3, 10, 24.5, 4.5, 'stone')                # hands over the eyes
    wings(m, 8, 13, 10, tex='stone', span=6, h=12)
    m.box(6, 10, 5.9, 10, 14, 6, 'mossy_cobblestone', faces='n')


@decor('memorial_urn', 'Memorial Urn', 'simple', R('P P|SSS| S ', {'P': 'poppy', 'S': 'smooth_stone'}))
def _(m):
    m.box(5, 0, 5, 11, 1, 11, 'polished_andesite')
    m.box(6.5, 1, 6.5, 9.5, 3, 9.5, 'smooth_stone')
    m.box(4.5, 3, 4.5, 11.5, 8, 11.5, 'smooth_stone')
    m.box(4, 8, 4, 12, 9, 12, 'polished_andesite')
    for x, z, t in ((6.5, 6.5, 'poppy'), (9.5, 7, 'oxeye_daisy'), (7, 9.5, 'cornflower'), (9.5, 9.5, 'poppy'), (8, 8, 'allium')):
        plant(m, x, z, t, 6, 9, 8.5)


@decor('mausoleum_door', 'Mausoleum Door', 'spooky', R('SSS|SDS|SDS', {'S': 'stone_bricks', 'D': 'iron_door'}))
def _(m):
    m.box(0, 0, 12, 16, 30, 16, 'stone_bricks')
    m.box(-0.5, 30, 11.5, 16.5, 32, 16, 'chiseled_stone_bricks')
    m.box(3, 0, 11, 13, 24, 12, 'polished_deepslate')        # the door
    m.box(7.9, 0, 10.9, 8.1, 24, 11, 'black_concrete')       # gap between the two doors
    m.box(2, 0, 10.5, 3, 26, 12, 'polished_andesite')
    m.box(13, 0, 10.5, 14, 26, 12, 'polished_andesite')
    m.box(2, 24, 10.5, 14, 26, 12, 'polished_andesite')
    m.box(6, 11, 10.4, 7, 13, 11, 'gold_block')              # handles
    m.box(9, 11, 10.4, 10, 13, 11, 'gold_block')
    m.box(7, 27, 11.4, 9, 29, 11.5, 'gold_block', faces='n')


# ================================================================ GRAVE DIGGING
@decor('fresh_dirt_mound', 'Fresh Dirt Mound', 'overworld', R('   |DSD|DDD', {'D': 'coarse_dirt', 'S': 'wooden_shovel'}))
def _(m):
    mound(m, 'coarse_dirt', 2, 1, 14, 15, 3, top='rooted_dirt')
    m.box(5, 3, 5, 11, 4, 11, 'dirt')


@decor('gravedigger_shovel', "Gravedigger's Shovel", 'overworld', R(' I | S |DDD', {'I': 'iron_ingot', 'S': 'stick', 'D': 'dirt'}))
def _(m):
    m.box(3, 0, 4, 13, 2, 12, 'coarse_dirt')
    m.box(5, 2, 6, 11, 3, 10, 'dirt')
    r = ('z', 22.5, (8, 1, 8))
    m.box(6, 1, 7.5, 10, 7, 8.5, 'iron_block', rot=r)        # blade in the dirt
    m.box(7.5, 7, 7.5, 8.5, 19, 8.5, 'spruce_planks', rot=r)  # handle
    m.box(6.5, 19, 7.5, 9.5, 20, 8.5, 'spruce_planks', rot=r)


@decor('fallen_cross', 'Fallen Cross', 'overworld', R('   |SSS|BSB', {'S': 'stick', 'B': 'oak_planks'}), solid=False)
def _(m):
    m.box(2, 0, 7, 15, 1.5, 9, 'oak_planks', rot=('y', 22.5, (8, 0, 8)))
    m.box(10, 0, 3, 12, 1.5, 13, 'oak_planks', rot=('y', 22.5, (8, 0, 8)))
    plant(m, 4, 12, 'dead_bush', 6, 6)


# ================================================================ TREES AND NATURE
@decor('dead_tree', 'Dead Tree', 'spooky', R(' L |LLL| L ', {'L': 'dark_oak_log'}))
def _(m):
    m.box(5.5, 0, 5.5, 10.5, 20, 10.5, 'dark_oak_log')
    m.box(4.5, 0, 4.5, 11.5, 2, 11.5, 'dark_oak_log')
    m.box(6.5, 20, 6.5, 9.5, 31, 9.5, 'dark_oak_log')
    m.box(10.5, 14, 7, 16, 16, 9, 'dark_oak_log', rot=('z', 22.5, (10.5, 15, 8)))
    m.box(0, 18, 7, 5.5, 20, 9, 'dark_oak_log', rot=('z', -22.5, (5.5, 19, 8)))
    m.box(7, 23, 9.5, 9, 25, 15, 'dark_oak_log', rot=('x', 22.5, (8, 24, 9.5)))
    m.box(7, 26, 1, 9, 27.5, 6.5, 'dark_oak_log', rot=('x', -22.5, (8, 27, 6.5)))


@decor('dead_stump', 'Dead Stump', 'overworld', R('   |LDL|LLL', {'L': 'spruce_log', 'D': 'dead_bush'}))
def _(m):
    m.box(3, 0, 3, 13, 7, 13, {'top': 'spruce_log_top', 'side': 'spruce_log', 'bottom': 'spruce_log_top'})
    m.box(2, 0, 6, 3, 3, 10, 'spruce_log')
    m.box(13, 0, 4, 14, 2, 9, 'spruce_log')
    plant(m, 10, 6, 'dead_bush', 7, 8, 7)
    m.box(4, 7, 9, 7, 8, 12, 'glow_lichen', faces='u')


@decor('wither_rose_bed', 'Wither Rose Bed', 'nether', R('   |WWW|SSS', {'W': 'wither_rose', 'S': 'soul_soil'}), solid=False)
def _(m):
    m.box(1, 0, 1, 15, 1, 15, {'top': 'soul_soil', 'side': 'soul_soil', 'bottom': 'soul_soil'})
    for x, z in ((4, 4), (11, 3.5), (8, 8), (3.5, 12), (12, 12), (7, 13)):
        plant(m, x, z, 'wither_rose', 8, 10, 1)


@decor('rose_bouquet', 'Rose Bouquet', 'simple', R('PPP| S |   ', {'P': 'poppy', 'S': 'string'}), solid=False)
def _(m):
    r = ('x', 45, (8, 1, 8))
    m.box(7.5, 0.5, 2, 8.5, 1.5, 8, 'green_concrete', rot=r)
    for x, t in ((6.5, 'poppy'), (8, 'poppy'), (9.5, 'red_mushroom'), (7.2, 'cornflower'), (8.8, 'oxeye_daisy')):
        plant(m, x, 9, t, 5, 7, 0)
    m.box(7, 0, 7, 9, 1, 8, 'red_wool')


@decor('funeral_wreath', 'Funeral Wreath', 'simple', R('LPL|LSL|LLL', {'L': 'azalea_leaves', 'P': 'poppy', 'S': 'stick'}))
def _(m):
    m.box(4, 0, 9, 5, 14, 10, 'spruce_planks', rot=('x', -22.5, (4.5, 0, 9.5)))
    m.box(11, 0, 9, 12, 14, 10, 'spruce_planks', rot=('x', -22.5, (11.5, 0, 9.5)))
    m.box(7.5, 0, 11, 8.5, 13, 12, 'spruce_planks', rot=('x', 22.5, (8, 0, 11.5)))
    for x1, y1, x2, y2 in ((3, 8, 13, 10), (3, 18, 13, 20), (3, 8, 5, 20), (11, 8, 13, 20)):
        m.box(x1, y1, 7, x2, y2, 9, 'flowering_azalea_leaves')
    for x, y in ((4, 9), (12, 19), (4, 19), (12, 9), (8, 19)):
        m.box(x - 0.8, y - 0.8, 6.6, x + 0.8, y + 0.8, 7, 'red_wool')
    m.box(7, 6, 6.8, 9, 9, 7, 'black_wool', faces='n')  # ribbon


@decor('corner_cobweb', 'Big Cobweb', 'spooky', R('S S| S |S S', {'S': 'string'}), solid=False)
def _(m):
    m.cross(8, 0, 8, 16, 16, 'cobweb', uv=[0, 0, 16, 16])


# ================================================================ SPOOKY EXTRAS
@decor('crow_post', 'Crow on a Post', 'spooky', R(' F | S | S ', {'F': 'feather', 'S': 'stick'}))
def _(m):
    post(m, 8, 8, 14, 'spruce_log', 2)
    m.box(6.5, 14, 6.5, 9.5, 15, 9.5, 'spruce_planks')
    crow(m, 8, 16, 8)


@decor('graveyard_scarecrow', 'Graveyard Scarecrow', 'spooky', R(' P |SHS| S ', {'P': 'carved_pumpkin', 'S': 'stick', 'H': 'hay_block'}))
def _(m):
    m.box(7.5, 0, 7.5, 8.5, 20, 8.5, 'spruce_log')
    m.box(1, 17, 7.5, 15, 18, 8.5, 'spruce_log')
    m.box(5, 9, 6, 11, 19, 10, 'ag:rags')                    # body
    m.box(2, 16, 6.5, 5, 19, 9.5, 'ag:rags')                 # sleeves
    m.box(11, 16, 6.5, 14, 19, 9.5, 'ag:rags')
    m.box(5.5, 7, 6.5, 10.5, 9, 9.5, 'hay_block_side')       # straw
    m.box(1, 15, 7, 2, 16.5, 9, 'hay_block_side')
    m.box(14, 15, 7, 15, 16.5, 9, 'hay_block_side')
    m.box(4.5, 19, 4.5, 11.5, 26, 11.5, {'n': 'carved_pumpkin', 'top': 'pumpkin_top', 'bottom': 'pumpkin_top', 'side': 'pumpkin_side'})
    m.box(4, 26, 4, 12, 27, 12, 'brown_wool')                # hat
    m.box(6, 27, 6, 10, 30, 10, 'brown_wool')
    crow(m, 13, 18.5, 8)


@decor('jack_o_lantern_stake', "Jack o'Lantern Stake", 'spooky', R(' J | S | S ', {'J': 'jack_o_lantern', 'S': 'stick'}), light=15)
def _(m):
    m.box(7.5, 0, 7.5, 8.5, 12, 8.5, 'spruce_log')
    m.box(4, 12, 4, 12, 19, 12, {'n': 'jack_o_lantern', 'top': 'pumpkin_top', 'bottom': 'pumpkin_top', 'side': 'pumpkin_side'})
    m.box(7.5, 19, 7.5, 8.5, 20.5, 8.5, 'spruce_log')


@decor('graveyard_bell', 'Graveyard Bell', 'spooky', R('LLL|LGL|L L', {'L': 'dark_oak_log', 'G': 'gold_ingot'}))
def _(m):
    for x in (1, 13):
        m.box(x, 0, 6.5, x + 2, 24, 9.5, 'dark_oak_log')
    m.box(0, 24, 6, 16, 26, 10, 'dark_oak_planks')
    m.box(6, 26, 6.5, 10, 28, 9.5, 'dark_oak_planks')           # little roof peak
    m.box(7.5, 21, 7.5, 8.5, 24, 8.5, 'chain')
    m.box(5.5, 14, 5.5, 10.5, 21, 10.5, 'gold_block')          # bell
    m.box(4.5, 13, 4.5, 11.5, 14.5, 11.5, 'gold_block')
    m.box(7, 11.5, 7, 9, 13, 9, 'iron_block')                  # clapper


@decor('mourners_bench', "Mourner's Bench", 'simple', R('   |SSS|P P', {'S': 'smooth_stone_slab', 'P': 'polished_andesite'}))
def _(m):
    m.box(0, 6, 3, 16, 8, 13, 'smooth_stone')
    for x in (1, 12):
        m.box(x, 0, 4, x + 3, 6, 12, 'polished_andesite')
    m.box(0, 8, 11.5, 16, 15, 13, 'smooth_stone')
    m.box(0, 15, 11, 16, 16, 13.5, 'polished_andesite')


@decor('headstone_rubble', 'Broken Headstone', 'overworld', R('   |C C|CBC', {'C': 'cobblestone', 'B': 'bone'}), solid=False)
def _(m):
    m.box(4, 0, 9, 12, 5, 11, 'cracked_stone_bricks', rot=('z', 22.5, (4, 0, 10)))
    rubble(m, [(2, 3, 3), (8, 4, 2.5), (11, 9, 3), (6, 12, 2), (12, 2, 1.5)], 'cracked_stone_bricks')
    plant(m, 3, 12, 'dead_bush', 6, 6)


@decor('leaning_coffin_lid', 'Leaning Coffin Lid', 'spooky', R(' P | P |PNP', {'P': 'dark_oak_planks', 'N': 'iron_nugget'}))
def _(m):
    r = ('x', -22.5, (8, 0, 13))
    m.box(4, 0, 12, 12, 24, 14, 'dark_oak_planks', rot=r)
    m.box(3, 15, 12, 13, 21, 14, 'dark_oak_planks', rot=r)
    m.box(7.5, 7, 11.8, 8.5, 20, 12, 'gold_block', rot=r)
    m.box(5.5, 15, 11.8, 10.5, 16, 12, 'gold_block', rot=r)


@decor('ghost_lantern', 'Ghost Lantern', 'spooky', R(' C | S |   ', {'C': 'chain', 'S': 'soul_lantern'}), light=10, solid=False)
def _(m):
    chain(m, 8, 8, 9, 16)
    lantern(m, 5, 5, 0, tex='soul_lantern', hang=True)
    m.cross(8, 9, 8, 6, 6, 'cobweb', uv=[5, 5, 11, 11])


# ================================================================ SKELETONS
def skeleton(m, pose, wither=False):
    """A skeleton made of bones, head to the north. pose: lying, sitting, leaning."""
    bone_t = 'ag:wither_bone' if wither else 'ag:bone'
    sk = 'ag:wither_skull' if wither else 'ag:skull'
    if pose == 'lying':
        skull(m, 5, 0, 0.5, tex=sk, size=5)
        m.box(7.5, 0.5, 5.5, 8.5, 1.5, 13, bone_t)                    # spine
        for i in range(5):                                             # ribs
            m.box(5, 0.3, 6.5 + i * 1.1, 11, 2.3, 7.1 + i * 1.1, bone_t)
        m.box(5.5, 0.3, 12.5, 10.5, 2, 14, bone_t)                     # pelvis
        m.box(3.5, 0.3, 6, 4.5, 1.3, 12, bone_t, rot=('y', -22.5, (4, 0, 6)))   # arms
        m.box(11.5, 0.3, 6, 12.5, 1.3, 12, bone_t, rot=('y', 22.5, (12, 0, 6)))
        m.box(6, 0.3, 14, 7, 1.3, 16, bone_t)                          # legs (out of the block a little)
        m.box(9, 0.3, 14, 10, 1.3, 16, bone_t)
        m.box(5.5, 0, 16, 7.5, 1, 19, bone_t)
        m.box(8.5, 0, 16, 10.5, 1, 19, bone_t)
    elif pose == 'sitting':
        m.box(5.5, 0, 9, 10.5, 2, 11, bone_t)                          # pelvis
        m.box(7.5, 2, 9.5, 8.5, 9, 10.5, bone_t)                       # spine, against the back
        for i in range(4):
            m.box(5, 3.5 + i * 1.3, 8.5, 11, 4.2 + i * 1.3, 10.5, bone_t)
        skull(m, 5, 9, 6.5, tex=sk, size=5)
        m.box(6, 0.3, 2, 7, 1.3, 9, bone_t)                            # legs out in front
        m.box(9, 0.3, 2, 10, 1.3, 9, bone_t)
        m.box(5.5, 0, 0.5, 7.5, 1, 2, bone_t)
        m.box(8.5, 0, 0.5, 10.5, 1, 2, bone_t)
        m.box(3.5, 1, 6, 4.5, 8, 7, bone_t, rot=('x', 22.5, (4, 8, 7)))   # arms hanging
        m.box(11.5, 1, 6, 12.5, 8, 7, bone_t, rot=('x', 22.5, (12, 8, 7)))
    else:  # leaning: standing up against the wall behind it
        r = None  # straight up, back against the wall
        m.box(6, 0, 12.5, 7, 7, 13.5, bone_t, rot=r)                    # legs
        m.box(9, 0, 12.5, 10, 7, 13.5, bone_t, rot=r)
        m.box(5.5, 7, 12, 10.5, 9, 14, bone_t, rot=r)                    # pelvis
        m.box(7.5, 9, 12.5, 8.5, 18, 13.5, bone_t, rot=r)                # spine
        for i in range(4):
            m.box(5, 11 + i * 1.4, 11.5, 11, 11.8 + i * 1.4, 14, bone_t, rot=r)
        m.box(3.5, 9, 12.5, 4.5, 17, 13.5, bone_t, rot=r)                # arms
        m.box(11.5, 9, 12.5, 12.5, 17, 13.5, bone_t, rot=r)
        skull(m, 5.5, 18, 8.8, tex=sk, size=5)
        m.box(7.3, 17, 12.3, 8.7, 18.5, 13.7, bone_t)  # neck


@decor('lying_skeleton', 'Lying Skeleton', 'horror', R('B B|BSB|B B', {'B': 'bone', 'S': 'skeleton_skull'}), solid=False)
def _(m):
    skeleton(m, 'lying')


@decor('sitting_skeleton', 'Sitting Skeleton', 'horror', R(' S |BBB|B B', {'B': 'bone', 'S': 'skeleton_skull'}), solid=False)
def _(m):
    skeleton(m, 'sitting')


@decor('leaning_skeleton', 'Leaning Skeleton', 'horror', R(' S | B |B B', {'B': 'bone', 'S': 'skeleton_skull'}), solid=False)
def _(m):
    skeleton(m, 'leaning')


@decor('wither_skeleton_remains', 'Wither Skeleton Remains', 'nether', R('B B|BSB|B B', {'B': 'bone', 'S': 'wither_skeleton_skull'}), solid=False)
def _(m):
    skeleton(m, 'lying', wither=True)


@decor('wither_bone_pile', 'Wither Bone Pile', 'nether', R('B B| C |BBB', {'B': 'bone', 'C': 'coal'}), solid=False)
def _(m):
    t = 'ag:wither_bone'
    for x, z, ln, along in ((2, 3, 7, 'x'), (9, 2, 6, 'z'), (3, 9, 8, 'x'), (12, 8, 5, 'z')):
        if along == 'x':
            m.box(x, 0, z, x + ln, 1, z + 1, t)
        else:
            m.box(x, 0, z, x + 1, 1, z + ln, t)
    skull(m, 6, 0, 6, small=True, tex='ag:wither_skull')


# ================================================================ BRAZIERS, CANDLES, PILLARS AND CERAMICS
@decor('fire_brazier', 'Fire Brazier', 'spooky', R('I I|ICI|BBB', {'I': 'iron_bars', 'C': 'coal_block', 'B': 'polished_blackstone'}), light=15)
def _(m):
    m.box(4, 0, 4, 12, 1, 12, 'polished_blackstone')
    m.box(7, 1, 7, 9, 8, 9, 'polished_blackstone')
    m.box(3, 8, 3, 13, 9, 13, 'polished_blackstone')
    m.box(3, 9, 3, 13, 11, 4, 'polished_blackstone')
    m.box(3, 9, 12, 13, 11, 13, 'polished_blackstone')
    m.box(3, 9, 4, 4, 11, 12, 'polished_blackstone')
    m.box(12, 9, 4, 13, 11, 12, 'polished_blackstone')
    m.box(4, 9, 4, 12, 10, 12, 'coal_block')
    m.cross(8, 10, 8, 8, 7, 'fire_0', uv=[4, 9, 12, 16])


@decor('candelabra', 'Candelabra', 'spooky', R('CCC| G | G ', {'C': 'candle', 'G': 'gold_ingot'}), light=14)
def _(m):
    g = 'gold_block'
    m.box(5.5, 0, 5.5, 10.5, 1, 10.5, g)
    m.box(7.5, 1, 7.5, 8.5, 13, 8.5, g)
    m.box(3, 12, 7.5, 13, 13, 8.5, g)
    for x in (3, 12):
        m.box(x, 13, 7.5, x + 1, 15, 8.5, g)
        m.box(x - 0.5, 15, 7, x + 1.5, 15.5, 9, g)
    m.box(7, 15, 7, 9, 15.5, 9, g)
    m.box(7.5, 13, 7.5, 8.5, 15, 8.5, g)
    candle(m, 2.5, 7, 15.5, 4)
    candle(m, 11.5, 7, 15.5, 4)
    candle(m, 7, 7, 15.5, 6)


@decor('broken_column', 'Broken Column', 'simple', R(' Q | Q |QQQ', {'Q': 'quartz_pillar'}))
def _(m):
    m.box(2, 0, 2, 14, 2, 14, {'top': 'quartz_block_top', 'side': 'quartz_block_side', 'bottom': 'quartz_block_bottom'})
    m.box(4, 2, 4, 12, 12, 12, {'top': 'quartz_pillar_top', 'side': 'quartz_pillar', 'bottom': 'quartz_pillar_top'})
    m.box(4, 12, 4, 9, 14, 12, {'top': 'quartz_pillar_top', 'side': 'quartz_pillar'})
    m.box(9, 12, 7, 12, 13, 12, {'top': 'quartz_pillar_top', 'side': 'quartz_pillar'})
    m.box(11, 0, 13, 14, 2, 16, 'quartz_pillar', rot=('y', 22.5, (12.5, 0, 14.5)))   # broken piece on the ground
    m.box(5, 9, 3.9, 9, 12, 4, 'moss_block', faces='n')


@decor('ceramic_vase', 'Ceramic Vase', 'simple', R(' T |T T| T ', {'T': 'terracotta'}))
def _(m):
    m.box(5.5, 0, 5.5, 10.5, 1, 10.5, 'red_terracotta')
    m.box(4.5, 1, 4.5, 11.5, 7, 11.5, 'terracotta')
    m.box(5.5, 7, 5.5, 10.5, 9, 10.5, 'red_terracotta')
    m.box(6.5, 9, 6.5, 9.5, 11, 9.5, 'terracotta')
    m.box(6, 11, 6, 10, 12, 10, 'red_terracotta')
    m.box(4.4, 3, 4.4, 11.6, 4, 11.6, 'yellow_terracotta')


@decor('tall_urn', 'Tall Funeral Urn', 'spooky', R('TTT| T |TTT', {'T': 'black_glazed_terracotta'}))
def _(m):
    m.box(5, 0, 5, 11, 1.5, 11, 'polished_blackstone')
    m.box(6.5, 1.5, 6.5, 9.5, 3, 9.5, 'polished_blackstone')
    m.box(4, 3, 4, 12, 12, 12, 'blackstone')
    m.box(5, 12, 5, 11, 15, 11, 'blackstone')
    m.box(4.5, 15, 4.5, 11.5, 16, 11.5, 'polished_blackstone')
    m.box(3.9, 7, 3.9, 12.1, 8, 12.1, 'gold_block')
    m.box(7, 16, 7, 9, 17.5, 9, 'gold_block')


# The textures above must be ones the mod already uses in game.
KNOWN_TEXTURE_CHECK = True
