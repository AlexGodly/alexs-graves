"""Draws the mod's own 16x16 textures. Run: python3 tools/textures.py"""
import os, random
from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))),
                   'common', 'assets', 'assets', 'alexs_graves', 'textures', 'block')


def clamp(v):
    return max(0, min(255, int(v)))


def noise(base, var, seed, spots=None):
    r = random.Random(seed)
    im = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            d = r.uniform(-var, var)
            c = [clamp(base[i] + d) for i in range(3)]
            if spots and r.random() < spots[0]:
                c = [clamp(spots[1][i] + r.uniform(-var / 2, var / 2)) for i in range(3)]
            im.putpixel((x, y), (*c, 255))
    return im


def art(im, x0, y0, rows, pal):
    for j, row in enumerate(rows):
        for i, ch in enumerate(row):
            if ch in pal and pal[ch] is not None:
                im.putpixel((x0 + i, y0 + j), pal[ch])


def planks(base, seed):
    r = random.Random(seed)
    im = noise(base, 10, seed)
    for y in range(16):
        for x in range(16):
            c = im.getpixel((x, y))
            if y % 4 == 3:
                c = tuple(clamp(v * 0.72) for v in c[:3]) + (255,)
            elif r.random() < 0.18:
                c = tuple(clamp(v * 0.88) for v in c[:3]) + (255,)
            im.putpixel((x, y), c)
    for row in range(4):
        x = r.randrange(16)
        for y in range(row * 4, row * 4 + 3):
            c = im.getpixel((x, y))
            im.putpixel((x, y), tuple(clamp(v * 0.75) for v in c[:3]) + (255,))
    return im


def log(base, seed):
    r = random.Random(seed)
    im = noise(base, 8, seed)
    for x in range(16):
        k = 0.8 if x % 3 == 0 else 1.0
        for y in range(16):
            c = im.getpixel((x, y))
            if r.random() < 0.1:
                k2 = 0.7
            else:
                k2 = k
            im.putpixel((x, y), tuple(clamp(v * k2) for v in c[:3]) + (255,))
    return im


def splatter(seed, color, dark, amount, drips=False):
    r = random.Random(seed)
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for _ in range(amount):
        cx, cy = r.gauss(8, 3), r.gauss(8, 3)
        rad = r.uniform(0.8, 2.6)
        for y in range(16):
            for x in range(16):
                if (x - cx) ** 2 + (y - cy) ** 2 <= rad * rad:
                    im.putpixel((x, y), color if r.random() > 0.25 else dark)
    for _ in range(amount):
        x, y = r.randrange(16), r.randrange(16)
        im.putpixel((x, y), dark)
    if drips:
        for _ in range(5):
            x = r.randrange(1, 15)
            for y in range(0, r.randrange(4, 15)):
                im.putpixel((x, y), color if y % 3 else dark)
    return im


def main():
    os.makedirs(OUT, exist_ok=True)
    T = {}

    # Carvings for gravestones, drawn on a clear background so they can sit on any stone.
    rip = ['XX..X.XX.', 'X.X.X.X.X', 'XX..X.XX.', 'X.X.X.X..', 'X.X.X.X..']
    cross = ['..X..', '..X..', 'XXXXX', '..X..', '..X..', '..X..', '..X..']
    skull = ['.XXX.', 'XXXXX', 'X.X.X', 'XXXXX', '.X.X.']
    rune = ['X.X', 'XX.', 'X..', 'X.X', '.XX', '..X', 'X.X', 'XX.', 'X.X']
    star = ['..X..', '.XXX.', 'XXXXX', '.XXX.', '..X..']
    lines = ['XXXXXXX..', '.........', 'XXXXX.XX.', '.........']
    heart = ['XX.XX', 'XXXXX', 'XXXXX', '.XXX.', '..X..']
    for name, ink in (('engrave', (52, 50, 54, 255)), ('engrave_gold', (240, 196, 60, 255)),
                      ('engrave_glow', (200, 120, 255, 255)), ('engrave_light', (232, 228, 214, 255)),
                      ('engrave_red', (150, 10, 12, 255))):
        im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
        p = {'X': ink}
        art(im, 0, 0, rip, p)
        art(im, 10, 0, cross, p)
        art(im, 0, 6, skull, p)
        art(im, 6, 6, rune, p)
        art(im, 10, 8, star, p)
        art(im, 0, 12, lines, p)
        art(im, 10, 13, heart[:3], p)
        T[name] = im

    # Skull and bones.
    im = noise((226, 220, 196), 10, 11)
    pal = {'W': (232, 227, 204, 255), 'S': (196, 190, 164, 255), '.': (28, 22, 22, 255), 'k': (82, 70, 62, 255)}
    art(im, 0, 0, ['WWWWWW', 'WWWWWW', 'W..W..'[:0] + 'W.WW.W', 'W.WW.W', 'WWkkWW', 'SkSkSk'], pal)
    art(im, 12, 0, ['WWWW', '.WW.', 'WkkW', 'kSkS'], pal)
    T['skull'] = im
    w = noise((52, 54, 56), 8, 13)
    art(w, 0, 0, ['WWWWWW', 'WWWWWW', 'W.WW.W', 'W.WW.W', 'WWkkWW', 'SkSkSk'],
        {'W': (60, 62, 64, 255), 'S': (44, 46, 48, 255), '.': (8, 8, 10, 255), 'k': (24, 24, 26, 255)})
    art(w, 12, 0, ['WWWW', '.WW.', 'WkkW', 'kSkS'],
        {'W': (60, 62, 64, 255), 'S': (44, 46, 48, 255), '.': (8, 8, 10, 255), 'k': (24, 24, 26, 255)})
    T['wither_skull'] = w
    T['bone'] = noise((222, 216, 192), 12, 12, (0.08, (196, 188, 160)))

    # Blood.
    T['blood'] = splatter(21, (140, 8, 10, 255), (96, 4, 6, 255), 9)
    T['blood_drip'] = splatter(22, (150, 10, 12, 255), (100, 4, 6, 255), 4, drips=True)
    pool = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    r = random.Random(23)
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) / 7.6) ** 2 + ((y - 7.5) / 6.4) ** 2 + r.uniform(-0.18, 0.18)
            if d < 1:
                c = (120, 6, 8, 255) if r.random() > 0.15 else (160, 16, 18, 255)
                if d < 0.15 and r.random() < 0.4:
                    c = (190, 40, 40, 255)
                pool.putpixel((x, y), c)
    T['blood_pool'] = pool
    T['flesh'] = noise((168, 60, 58), 18, 24, (0.15, (120, 24, 26)))
    T['gore'] = noise((130, 16, 18), 16, 25, (0.12, (200, 150, 140)))

    # Skin for hands and bodies coming out of the ground.
    T['zombie_skin'] = noise((84, 128, 64), 16, 31, (0.15, (58, 90, 44)))
    T['pale_skin'] = noise((196, 186, 170), 12, 32, (0.1, (170, 156, 140)))
    rope = noise((150, 118, 74), 10, 34)
    for y in range(16):
        for x in range(16):
            if (x + y) % 3 == 0:
                rope.putpixel((x, y), (110, 84, 50, 255))
    T['rope'] = rope
    T['rags'] = noise((92, 74, 56), 14, 33, (0.2, (64, 50, 38)))

    # Ghost and spooky bits.
    g = noise((232, 238, 246), 8, 41, (0.08, (200, 212, 230)))
    art(g, 0, 0, ['........', '........', '.KK..KK.', '.KK..KK.', '.KK..KK.', '...KK...', '...KK...', '........'],
        {'K': (20, 20, 30, 255)})
    T['ghost'] = g
    eye = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    art(eye, 0, 0, ['.RRRR.', 'RRKKRR', 'RRKKRR', '.RRRR.'], {'R': (220, 20, 20, 255), 'K': (20, 0, 0, 255)})
    art(eye, 8, 0, ['.YYYY.', 'YYKKYY', 'YYKKYY', '.YYYY.'], {'Y': (250, 220, 40, 255), 'K': (20, 10, 0, 255)})
    art(eye, 0, 6, ['.GGGG.', 'GGKKGG', 'GGKKGG', '.GGGG.'], {'G': (110, 255, 140, 255), 'K': (0, 20, 0, 255)})
    art(eye, 8, 6, ['.PPPP.', 'PPKKPP', 'PPKKPP', '.PPPP.'], {'P': (220, 120, 255, 255), 'K': (20, 0, 30, 255)})
    T['eyes'] = eye
    T['ectoplasm'] = noise((120, 230, 130), 22, 42, (0.1, (190, 255, 190)))
    crack = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for (x, y) in [(3, 0), (3, 1), (4, 2), (4, 3), (5, 4), (4, 5), (5, 6), (6, 7), (7, 7), (6, 8), (6, 9),
                   (11, 4), (11, 5), (12, 6), (11, 7), (12, 8), (13, 9), (13, 10), (9, 12), (10, 13), (10, 14), (11, 15),
                   (2, 11), (3, 12), (3, 13), (7, 8), (8, 9)]:
        crack.putpixel((x, y), (40, 38, 40, 255))
    T['crack'] = crack

    # Sky realm materials (original textures, made for this mod).
    T['holystone'] = noise((214, 218, 214), 10, 51, (0.1, (178, 186, 182)))
    T['holystone_bricks'] = T['holystone'].copy()
    for y in range(16):
        for x in range(16):
            if y % 8 == 7 or (x % 8 == (0 if (y // 8) % 2 == 0 else 4)):
                T['holystone_bricks'].putpixel((x, y), (160, 166, 162, 255))
    T['skyroot_planks'] = planks((170, 180, 156), 52)
    T['skyroot_log'] = log((120, 128, 108), 53)
    T['golden_cloud'] = noise((252, 222, 120), 14, 54, (0.2, (255, 240, 180)))
    T['blue_cloud'] = noise((170, 210, 252), 12, 55, (0.2, (210, 232, 255)))
    T['white_cloud'] = noise((240, 244, 250), 8, 56, (0.2, (255, 255, 255)))
    amb = noise((255, 226, 90), 20, 57, (0.25, (255, 250, 190)))
    T['ambrosium'] = amb
    feather = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    r = random.Random(58)
    for y in range(16):
        for x in range(16):
            if (x + y) % 5 == 0:
                feather.putpixel((x, y), (196, 204, 214, 255))
            else:
                v = r.randint(232, 252)
                feather.putpixel((x, y), (v, v, min(255, v + 4), 255))
    T['feather'] = feather

    # ---- corpse textures
    SKINS = {'tan': (198, 150, 112), 'pale': (226, 196, 172), 'dark': (120, 82, 58), 'rot': (118, 138, 96),
             'burnt': (44, 36, 32), 'frozen': (176, 206, 226), 'drown': (150, 170, 176), 'steve': (184, 134, 100), 'alex': (232, 186, 146)}
    HAIR = {'tan': (88, 58, 36), 'pale': (30, 26, 24), 'dark': (24, 20, 18), 'rot': (52, 46, 38),
            'burnt': (20, 16, 14), 'frozen': (220, 232, 244), 'drown': (60, 70, 52), 'blonde': (214, 178, 96)}
    for k, c in SKINS.items():
        T['skin_' + k] = noise(c, 9, sum(map(ord, k)), (0.08, tuple(max(0, v - 25) for v in c)))
    for name, (sk, hr) in {'tan': ('tan', 'tan'), 'pale': ('pale', 'pale'), 'dark': ('dark', 'dark'), 'blonde': ('pale', 'blonde'),
                           'rot': ('rot', 'rot'), 'burnt': ('burnt', 'burnt'), 'frozen': ('frozen', 'frozen'), 'drown': ('drown', 'drown')}.items():
        sc, hc = SKINS[sk], HAIR[hr]
        im = noise(hc, 10, 300 + len(name))
        skin = noise(sc, 8, 400 + len(name))
        for y in range(6):
            for x in range(6):
                im.putpixel((x, y), skin.getpixel((x, y)))
                im.putpixel((6 + x, 6 + y), skin.getpixel((6 + x, 6 + y)) if y > 1 else im.getpixel((6 + x, 6 + y)))
        dark = (40, 22, 22, 255) if sk != 'burnt' else (140, 30, 20, 255)
        eye = (230, 230, 230, 255) if sk == 'burnt' else (50, 34, 30, 255)
        art(im, 0, 0, ['HHHHHH', 'H....H', '.EE.EE'[:0] + '.e..e.', '......', '..mm..', '......'],
            {'H': (*hc, 255), 'e': eye, 'm': dark})
        if sk == 'rot':
            art(im, 0, 0, ['......', '......', '.e..e.', '...g..', '.mmmm.', '..g...'], {'e': (200, 210, 120, 255), 'm': (30, 20, 20, 255), 'g': (90, 110, 60, 255)})
        T['face_' + name] = im
    CLOTH = {'blue': (58, 96, 160), 'red': (150, 44, 40), 'green': (70, 110, 60), 'brown': (110, 80, 50), 'gray': (110, 110, 116),
             'white': (230, 230, 226), 'black': (36, 36, 40), 'purple': (96, 60, 130), 'yellow': (196, 160, 60),
             'cyan': (0, 160, 170), 'lime': (104, 164, 64)}
    for k, c in CLOTH.items():
        T['cloth_' + k] = noise(c, 10, 500 + len(k), (0.1, tuple(max(0, v - 30) for v in c)))
    T['pants_blue'] = noise((44, 56, 96), 8, 601)
    T['pants_black'] = noise((32, 32, 36), 6, 602)
    T['pants_brown'] = noise((86, 64, 44), 8, 603)
    T['shoes'] = noise((52, 40, 32), 6, 604)
    T['wither_bone'] = noise((54, 56, 58), 8, 610)
    T['char'] = noise((30, 26, 24), 10, 605, (0.12, (110, 40, 20)))
    band = noise((214, 200, 168), 10, 606)
    for y in range(16):
        if y % 3 == 0:
            for x in range(16):
                band.putpixel((x, y), (170, 156, 124, 255))
    T['bandage'] = band
    sheet = noise((236, 236, 232), 5, 607)
    for x in range(16):
        if x % 5 == 2:
            for y in range(16):
                sheet.putpixel((x, y), (214, 214, 210, 255))
    T['sheet'] = sheet
    bag = noise((26, 28, 30), 6, 608)
    for x in range(16):
        bag.putpixel((x, 7), (150, 150, 156, 255))
    T['bodybag'] = bag
    ribs = noise((120, 30, 30), 14, 609)
    for y in range(0, 16, 3):
        for x in range(1, 15):
            ribs.putpixel((x, y), (224, 216, 192, 255))
    T['ribs'] = ribs

    # ---- player-size heads (8x8 regions: face, back, top, side)
    def face8(skin, hair, rows, seed, extra=None):
        im = noise(hair, 9, seed)
        sk = noise(skin, 7, seed + 1)
        sh = tuple(max(0, v - 30) for v in skin)
        pal = {'H': None, 'S': None, 'K': (36, 24, 22, 255), 'N': (*sh, 255), 'M': (90, 30, 30, 255),
               'W': (226, 226, 210, 255), 'P': (30, 30, 40, 255), 'Y': (210, 200, 90, 255), 'R': (130, 20, 20, 255)}
        if extra:
            pal.update(extra)
        for j, row in enumerate(rows):
            for i, ch in enumerate(row):
                if ch == 'S':
                    im.putpixel((i, j), sk.getpixel((i, j)))
                elif pal.get(ch):
                    im.putpixel((i, j), pal[ch])
        side = ['HHHHHHHH', 'HHHHHHHH', 'HSSSSSSH', 'SSSSSSSH', 'SSSSSSSH', 'SSSSSSSS', 'SSSSSSSS', 'SSSSSSSS']
        for j, row in enumerate(side):
            for i, ch in enumerate(row):
                if ch == 'S':
                    im.putpixel((8 + i, 8 + j), sk.getpixel((8 + i, 8 + j)))
        for i in range(8):
            im.putpixel((8 + i, 7), sk.getpixel((8 + i, 7)))
        return im
    DEAD = ['HHHHHHHH', 'HHHHHHHH', 'HSSSSSSH', 'SSSSSSSS', 'SKKSSKKS', 'SSSNNSSS', 'SSMMMMSS', 'SSSSSSSS']
    STARE = ['HHHHHHHH', 'HHHHHHHH', 'HSSSSSSH', 'SSSSSSSS', 'SWPSSPWS', 'SSSNNSSS', 'SSSMMSSS', 'SSSMMSSS']
    ROT = ['HHHHHHHH', 'HHHSHHHH', 'HSSSSSRH', 'SSSSSSSS', 'SYPSSPYS', 'SSSNKSSS', 'SKMMMMKS', 'SSRSSSSS']
    for name, skin, hair, rows in (('tan', (198, 150, 112), (88, 58, 36), DEAD), ('pale', (226, 196, 172), (40, 30, 26), STARE),
                                   ('dark', (120, 82, 58), (24, 20, 18), DEAD), ('blonde', (222, 186, 150), (214, 178, 96), STARE),
                                   ('rot', (118, 138, 96), (52, 46, 38), ROT), ('burnt', (44, 36, 32), (20, 16, 14), STARE),
                                   ('frozen', (176, 206, 226), (220, 232, 244), DEAD), ('steve', (184, 134, 100), (60, 40, 22), DEAD),
                                   ('alex', (232, 186, 146), (226, 122, 40), DEAD)):
        T['face8_' + name] = face8(skin, hair, rows, 700 + len(name) * 7)
    # ---- monsters: vampire, werewolf, witch, warlock and the really nasty ones
    VAMP = ['HHHHHHHH', 'HHHSSHHH', 'HSSSSSSH', 'SSSSSSSS', 'SWRSSRWS', 'SSSNNSSS', 'SSWMMWSS', 'SSSWWSSS']
    WOLF = ['HHHHHHHH', 'HHHHHHHH', 'HSSSSSSH', 'HYKSSKYH', 'SSSSSSSS', 'SSSSSSSS', 'SSSSSSSS', 'SSSSSSSS']
    WITCH = ['HHHHHHHH', 'HHHHHHHH', 'HSSSSSSH', 'SKKSSKKS', 'SSSNNSSS', 'SSSNNSGS', 'SSMMMMSS', 'SSSSSSSS']
    HOOD = ['HHHHHHHH', 'HHHHHHHH', 'HHSSSSHH', 'HSSSSSSH', 'HSGSSGSH', 'HSSSSSSH', 'HHSSSSHH', 'HHSSSSHH']
    FLAY = ['SSSSSSSS', 'SNSNSNSS', 'SSSSSSSS', 'SWPSSPWS', 'SSSKKSSS', 'SSSSSSSS', 'SWWWWWWS', 'SKKKKKKS']
    HOLLOW = ['HHHHHHHH', 'HHHHHHHH', 'HSSSSSSH', 'SKKSSKKS', 'SKKSSKKS', 'SSSSSSSS', 'SKKKKKKS', 'SSKKKKSS']
    for name, skin, hair, rows, extra in (
            ('vampire', (232, 230, 236), (22, 20, 26), VAMP, None),
            ('wolf', (150, 136, 120), (92, 80, 70), WOLF, {'Y': (230, 190, 40, 255), 'K': (20, 16, 14, 255)}),
            ('witch', (132, 162, 102), (44, 30, 54), WITCH, {'G': (84, 110, 60, 255)}),
            ('warlock', (22, 16, 28), (46, 26, 64), HOOD, {'G': (196, 90, 255, 255)}),
            ('flayed', (158, 48, 44), (120, 30, 30), FLAY, {'N': (110, 24, 24, 255)}),
            ('hollow', (192, 190, 186), (18, 18, 20), HOLLOW, {'K': (6, 6, 8, 255)})):
        T['face8_' + name] = face8(skin, hair, rows, 770 + len(name) * 5, extra)
    T['skin_vampire'] = noise((232, 230, 236), 6, 780)
    T['skin_witch'] = noise((132, 162, 102), 9, 781, (0.06, (100, 130, 74)))
    T['skin_warlock'] = noise((84, 78, 92), 8, 782)
    T['skin_hollow'] = noise((192, 190, 186), 7, 783, (0.05, (150, 150, 150)))
    fl = noise((150, 40, 38), 10, 784)
    rr = random.Random(795)
    for x in range(16):
        if x % 3 == 0:
            for y in range(16):
                fl.putpixel((x, y), (104, 20, 22, 255))
        elif x % 3 == 1:
            for y in range(16):
                if rr.random() < 0.35:
                    fl.putpixel((x, y), (186, 70, 64, 255))
    for x in range(16):
        if rr.random() < 0.3:
            fl.putpixel((x, rr.randrange(16)), (220, 200, 176, 255))
    T['skin_flayed'] = fl
    T['fur'] = noise((98, 86, 76), 16, 785, (0.18, (64, 56, 50)))
    T['fur_light'] = noise((150, 136, 120), 12, 786, (0.12, (120, 108, 94)))
    T['cloth_vampire'] = noise((26, 24, 30), 6, 787, (0.05, (60, 14, 20)))
    T['cape_red'] = noise((120, 14, 22), 8, 788, (0.08, (86, 8, 14)))
    wr = noise((58, 30, 72), 9, 789, (0.08, (40, 20, 50)))
    T['cloth_witch'] = wr
    wl = noise((30, 20, 40), 7, 790)
    for x in range(16):
        wl.putpixel((x, 15), (190, 150, 60, 255))
        wl.putpixel((x, 0), (190, 150, 60, 255))
    T['cloth_warlock'] = wl
    T['witch_hat'] = noise((30, 24, 36), 6, 791, (0.06, (58, 30, 72)))
    T['ash'] = noise((70, 68, 66), 14, 792, (0.2, (120, 116, 110)))
    gu = noise((196, 98, 110), 14, 793)
    for y in range(16):
        for x in range(16):
            if ((x - 8) ** 2 + (y % 6 - 3) ** 2 * 3) % 11 < 2:
                gu.putpixel((x, y), (130, 40, 52, 255))
    T['guts'] = gu
    T['stitches'] = noise((150, 140, 120), 10, 794)
    st = T['stitches']
    for y in range(16):
        st.putpixel((8, y), (40, 30, 24, 255))
        if y % 3 == 0:
            st.putpixel((7, y), (40, 30, 24, 255))
            st.putpixel((9, y), (40, 30, 24, 255))
    gl = noise((206, 164, 84), 12, 796, (0.12, (236, 200, 120)))
    for y in range(16):
        if y % 5 == 0:
            for x in range(16):
                gl.putpixel((x, y), (176, 136, 64, 255))
    T['gold_leaf'] = gl
    def tufted(base, dark, button, seed):
        im = noise(base, 7, seed)
        for y in range(16):
            for x in range(16):
                d = (x + y) % 8, (x - y) % 8
                if d[0] == 0 or d[1] == 0:
                    im.putpixel((x, y), (*dark, 255))
        for (x, y) in ((0, 0), (8, 0), (4, 4), (12, 4), (0, 8), (8, 8), (4, 12), (12, 12)):
            im.putpixel((x, y), (*button, 255))
        return im
    T['velvet_red'] = tufted((150, 22, 34), (96, 10, 20), (226, 190, 110), 798)
    T['velvet_black'] = tufted((34, 30, 38), (14, 12, 16), (206, 164, 84), 799)
    T['black_lacquer'] = noise((24, 22, 26), 5, 797, (0.05, (46, 44, 50)))
    q = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    art(q, 0, 0, ['................',
                  '.....oooooo.....',
                  '....oGGGGGGo....',
                  '...oGGYoooGGo...',
                  '...oGGo...oGGo..',
                  '....oo....oGGo..',
                  '.........oGGo...',
                  '........oGGo....',
                  '.......oGGo.....',
                  '.......oGGo.....',
                  '........oo......',
                  '................',
                  '.......oGGo.....',
                  '.......oGGo.....',
                  '........oo......',
                  '................'],
        {'o': (92, 58, 12, 255), 'G': (232, 184, 50, 255), 'Y': (255, 236, 140, 255)})
    T['question'] = q
    rc = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if 6.6 < d < 7.6 or 4.2 < d < 4.9 or (d < 4.2 and (x == 7 or x == 8 or y == 7 or y == 8) and d > 1.2):
                rc.putpixel((x, y), (176, 70, 236, 255))
            elif 4.9 <= d <= 6.6 and (x + y * 3) % 5 == 0:
                rc.putpixel((x, y), (120, 40, 170, 255))
    T['rune_circle'] = rc
    sk8 = noise((226, 220, 196), 8, 720)
    art(sk8, 0, 0, ['WWWWWWWW', 'WWWWWWWW', 'WWWWWWWW', 'W..WW..W', 'W..WW..W', 'WWW..WWW', 'WSkSkSkW', '.WWWWWW.'],
        {'W': (232, 227, 204, 255), 'S': (196, 190, 164, 255), '.': (28, 22, 22, 255), 'k': (82, 70, 62, 255)})
    T['skull8'] = sk8
    # ---- prisoners (gaunt, ragged)
    T['pr_skin'] = noise((172, 170, 166), 10, 730, (0.12, (140, 138, 136)))
    tor = noise((168, 166, 160), 9, 731)
    for y in range(2, 14, 2):
        for x in range(16):
            if x not in (7, 8):
                tor.putpixel((x, y), (128, 124, 120, 255))
    T['pr_torso'] = tor
    T['loincloth'] = noise((92, 74, 52), 12, 732, (0.18, (60, 46, 32)))
    T['pr_rot_skin'] = noise((112, 124, 96), 12, 733, (0.18, (70, 60, 50)))
    rt = noise((110, 120, 92), 10, 734)
    for y in range(2, 14, 2):
        for x in range(3, 13):
            if x not in (7, 8):
                rt.putpixel((x, y), (214, 206, 180, 255))
            if y % 4 == 0 and x in (5, 10):
                rt.putpixel((x, y + 1), (120, 20, 20, 255))
    T['pr_rot_torso'] = rt
    for name, skin, hair, rows in (
            ('pr', (172, 170, 166), (44, 40, 36), ['HHSHHS', 'SNSSNS', 'KKSSKK', 'SSNSSS', 'SSMMSS', 'SSSSSS']),
            ('pr_rot', (112, 124, 96), (40, 36, 30), ['HSSHSR', 'SKSSKS', 'YKSSKY', 'SSKSSS', 'SKMMKS', 'SSSSRS'])):
        im = noise(hair, 8, 740 + len(name))
        sk = noise(skin, 8, 750 + len(name))
        pal = {'K': (24, 20, 20, 255), 'N': tuple(max(0, v - 30) for v in skin) + (255,), 'M': (50, 20, 20, 255),
               'Y': (200, 190, 80, 255), 'R': (130, 20, 20, 255)}
        for j, row in enumerate(rows):
            for i, ch in enumerate(row):
                if ch == 'S':
                    im.putpixel((i, j), sk.getpixel((i, j)))
                elif ch in pal:
                    im.putpixel((i, j), pal[ch])
        for y in range(6):
            for x in range(6):
                if y > 1:
                    im.putpixel((6 + x, 6 + y), sk.getpixel((6 + x, 6 + y)))
        T['face_' + name] = im
    teeth = noise((228, 222, 196), 6, 770)
    for x in range(0, 16, 2):
        for y in range(16):
            teeth.putpixel((x, y), (120, 106, 90, 255))
    T['teeth'] = teeth
    wt = noise((70, 72, 74), 6, 771)
    for x in range(0, 16, 2):
        for y in range(16):
            wt.putpixel((x, y), (20, 20, 22, 255))
    T['wither_teeth'] = wt
    for name, base, line in (('skull_bone', (226, 218, 190), (176, 166, 140)), ('wither_skull_bone', (66, 68, 70), (34, 34, 36))):
        sb = noise(base, 8, 773 + len(name))
        for y in range(16):
            for x in range(16):
                c = sb.getpixel((x, y))
                k = 1.0 - 0.18 * (y / 15)
                sb.putpixel((x, y), tuple(clamp(v * k) for v in c[:3]) + (255,))
        for (x, y) in [(7, 0), (8, 1), (7, 2), (8, 3), (7, 4), (3, 2), (4, 3), (5, 3), (10, 3), (11, 3), (12, 2)]:
            sb.putpixel((x, y), (*line, 255))
        T[name] = sb
    T['tooth'] = noise((242, 238, 222), 5, 776)
    T['wither_tooth'] = noise((96, 98, 100), 5, 777)
    T['skull_dark'] = noise((26, 20, 18), 4, 772)
    T['shackle'] = noise((70, 70, 74), 8, 760)

    icon = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    art(icon, 0, 0, [
        '................',
        '.....GGGGGG.....',
        '....GSSSSSSG....',
        '...GSSWWWWSSG...',
        '...GSWSSSSWSG...',
        '...GSSSSSWSSG...',
        '...GSSSSWSSSG...',
        '...GSSSWSSSSG...',
        '...GSSSWSSSSG...',
        '...GSSSSSSSSG...',
        '...GSSSWSSSSG...',
        '...GSSSSSSSSG...',
        '..DDDDDDDDDDDD..',
        '.DMMDMMMDMMDMMD.',
        '..DDDDDDDDDDDD..',
        '................'],
        {'G': (70, 70, 76, 255), 'S': (150, 150, 158, 255), 'W': (255, 214, 60, 255), 'D': (88, 62, 40, 255), 'M': (120, 160, 70, 255)})
    os.makedirs(os.path.join(os.path.dirname(OUT), 'item'), exist_ok=True)
    icon.save(os.path.join(os.path.dirname(OUT), 'item', 'random_grave.png'))
    ic = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    art(ic, 0, 0, [
        '................',
        '................',
        '..........WWWW..',
        '..........WWWW..',
        '.....HHH..WW....',
        '....HSSSH.WW....',
        '....HSESH.......',
        '....HSSSH.......',
        '.....SSS........',
        '...CCCCCCCCCPPP.',
        '..SCCCCCCCCCPPPB',
        '...CCCCCCCCCPPP.',
        '................',
        '..DDDDDDDDDDDDD.',
        '................',
        '................'],
        {'H': (70, 46, 30, 255), 'S': (206, 160, 120, 255), 'E': (40, 30, 30, 255), 'C': (60, 96, 160, 255),
         'P': (44, 56, 96, 255), 'B': (52, 40, 32, 255), 'D': (88, 62, 40, 255), 'W': (255, 214, 60, 255)})
    ic.save(os.path.join(os.path.dirname(OUT), 'item', 'random_corpse.png'))
    sc = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    art(sc, 0, 0, [
        '................',
        '................',
        '....HHHH........',
        '....HSSH........',
        '....SESE........',
        '....SSSS........',
        '...CCCCCCCCCCPP.',
        '..SCCCCCCCCCCPPB',
        '..SCCCCCCCCCCPPB',
        '...CCCCCCCCCCPP.',
        '................',
        '.DDDDDDDDDDDDDD.',
        '................',
        '................',
        '................',
        '................'],
        {'H': (60, 40, 24, 255), 'S': (206, 160, 120, 255), 'E': (40, 30, 30, 255), 'C': (60, 170, 170, 255),
         'P': (60, 60, 140, 255), 'B': (70, 70, 70, 255), 'D': (88, 62, 40, 255)})
    sc.save(os.path.join(os.path.dirname(OUT), 'item', 'skin_corpse.png'))
    rc = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    art(rc, 0, 0, [
        '................',
        '..........WWWW..',
        '..........WWWW..',
        '...PPPPPP.WW....',
        '..PPPPPPPPWW....',
        '.PPPPGPPPPPP....',
        '.PPPGGGPPPPPPP..',
        '.PPPPGPPPPPPPPP.',
        '..PPPPPPPPPPPP..',
        '...PPPPPPPPPP...',
        '..DDDDDDDDDDDD..',
        '..DDDDDDDDDDDD..',
        '................',
        '................',
        '................',
        '................'],
        {'P': (120, 80, 48, 255), 'G': (240, 196, 60, 255), 'D': (80, 52, 30, 255), 'W': (255, 214, 60, 255)})
    rc.save(os.path.join(os.path.dirname(OUT), 'item', 'random_coffin.png'))
    rd = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    art(rd, 0, 0, [
        '..........WWWW..',
        '..........WWWW..',
        '..F...F...WW....',
        '.FFF.FFF..WW....',
        '..I...I...F.....',
        '..I...I..FFF..O.',
        '..I...I...I..OYO',
        'IIIIIIIIIIIII.Y.',
        '..I...I...I..CCC',
        '..I...I...I..CCC',
        '..I...I...I..CCC',
        'IIIIIIIIIIIIICCC',
        '..I...I...I..CCC',
        '..I...I...I..CCC',
        '.DDDDDDDDDDDDDDD',
        '................'],
        {'I': (44, 44, 50, 255), 'F': (70, 70, 78, 255), 'W': (255, 214, 60, 255), 'D': (88, 62, 40, 255),
         'C': (232, 226, 206, 255), 'Y': (255, 236, 140, 255), 'O': (255, 160, 40, 255)})
    rd.save(os.path.join(os.path.dirname(OUT), 'item', 'random_decor.png'))
    for name, im in T.items():
        im.save(os.path.join(OUT, name + '.png'))
    print('textures:', len(T))
    corpse_looks()


if __name__ == '__main__':
    main()


# ---------------------------------------------------------------------------
# Looks for the full-size player corpses: drawn over the player's own skin (64x64 skin layout).
SKIN_PARTS = {  # base layer of each body part: (x, y, w, h, d) = box width, height, depth in the skin layout
    'head': (0, 0, 8, 8, 8), 'body': (16, 16, 8, 12, 4), 'rarm': (40, 16, 4, 12, 4),
    'larm': (32, 48, 4, 12, 4), 'rleg': (0, 16, 4, 12, 4), 'lleg': (16, 48, 4, 12, 4)}


def part_faces(part):
    """Rectangles (x, y, w, h) of a part's six faces: top, bottom, right, front, left, back."""
    x, y, w, h, d = SKIN_PARTS[part]
    return {'top': (x + d, y, w, d), 'bottom': (x + d + w, y, w, d), 'right': (x, y + d, d, h),
            'front': (x + d, y + d, w, h), 'left': (x + d + w, y + d, d, h), 'back': (x + 2 * d + w, y + d, w, h)}


def skin_overlay(name, seed, paint):
    im = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
    r = random.Random(seed)
    for part in SKIN_PARTS:
        for face, rect in part_faces(part).items():
            paint(im, r, part, face, rect)
    out = os.path.join(os.path.dirname(OUT), 'entity', 'corpse')
    os.makedirs(out, exist_ok=True)
    im.save(os.path.join(out, name + '.png'))


def _splats(im, r, rect, cols, n, rad=(0.6, 1.8), fill=1.0):
    x0, y0, w, h = rect
    for _ in range(n):
        cx, cy, rr = r.uniform(x0, x0 + w), r.uniform(y0, y0 + h), r.uniform(*rad)
        for y in range(y0, y0 + h):
            for x in range(x0, x0 + w):
                if (x + 0.5 - cx) ** 2 + (y + 0.5 - cy) ** 2 <= rr * rr and r.random() < fill:
                    im.putpixel((x, y), r.choice(cols))


def corpse_looks():
    blood = [(120, 8, 8, 255), (150, 14, 12, 255), (90, 4, 6, 255), (170, 24, 20, 230)]

    def p_blood(im, r, part, face, rect):
        _splats(im, r, rect, blood, {'head': 3, 'body': 6}.get(part, 3), (0.7, 2.2))
        if face in ('front', 'back', 'right', 'left'):
            x0, y0, w, h = rect
            for _ in range(2):   # drips running down
                x = r.randrange(x0, x0 + w)
                for y in range(y0, y0 + r.randrange(2, h)):
                    im.putpixel((x, y), blood[y % 3])
    skin_overlay('blood', 11, p_blood)

    def p_char(im, r, part, face, rect):
        _splats(im, r, rect, [(28, 22, 20, 255), (40, 30, 26, 255), (18, 14, 12, 255)], 10, (0.8, 2.4), 0.9)
        _splats(im, r, rect, [(255, 120, 20, 255), (220, 70, 10, 255)], 2, (0.3, 0.7))   # embers
    skin_overlay('char', 12, p_char)

    def p_frost(im, r, part, face, rect):
        _splats(im, r, rect, [(220, 240, 255, 230), (190, 225, 250, 200), (255, 255, 255, 240)], 5, (0.6, 1.8), 0.8)
        if face == 'top':
            x0, y0, w, h = rect
            for x in range(x0, x0 + w):
                im.putpixel((x, y0 + r.randrange(0, max(1, h))), (240, 250, 255, 255))
    skin_overlay('frost', 13, p_frost)

    def p_drowned(im, r, part, face, rect):
        _splats(im, r, rect, [(60, 110, 100, 200), (40, 90, 85, 200), (90, 140, 120, 180)], 5, (0.8, 2.0), 0.8)
        if part in ('body', 'rleg', 'lleg') and face in ('front', 'back'):
            x0, y0, w, h = rect
            x = r.randrange(x0, x0 + w)
            for y in range(y0, y0 + h):
                im.putpixel((min(x0 + w - 1, max(x0, x + (y % 3 == 0) * r.choice((-1, 1)))), y), (50, 120, 40, 255))   # kelp strand
    skin_overlay('drowned', 14, p_drowned)

    rot = [(80, 110, 50, 255), (60, 90, 40, 255), (100, 120, 60, 255), (50, 40, 30, 255), (140, 30, 30, 255)]

    def p_rot(im, r, part, face, rect):
        _splats(im, r, rect, rot, 6, (0.6, 1.9), 0.85)
    skin_overlay('rot', 15, p_rot)

    cloth = [(96, 76, 52, 255), (84, 66, 44, 255), (110, 88, 60, 255), (70, 54, 36, 255)]

    def rags(im, r, part, face, rect, rotten=False):
        x0, y0, w, h = rect
        if part in ('body', 'rleg', 'lleg') or (part in ('rarm', 'larm') and face != 'bottom'):
            cut = h if part == 'body' else (h * 2 // 3 if part in ('rleg', 'lleg') else 4)
            if face in ('top',) and part != 'body':
                cut = h
            for y in range(y0, y0 + h):
                for x in range(x0, x0 + w):
                    edge = (y - y0) >= cut - r.randrange(0, 3)
                    if not edge:
                        im.putpixel((x, y), r.choice(cloth))
        if rotten:
            _splats(im, r, rect, rot, 4, (0.6, 1.6), 0.8)
    skin_overlay('rags', 16, lambda im, r, p, f, rc: rags(im, r, p, f, rc))
    skin_overlay('rags_rot', 17, lambda im, r, p, f, rc: rags(im, r, p, f, rc, True))

    def p_armor(im, r, part, face, rect):
        x0, y0, w, h = rect
        steel, dark, light = (168, 170, 176, 255), (110, 112, 120, 255), (210, 212, 218, 255)
        for y in range(y0, y0 + h):
            for x in range(x0, x0 + w):
                if part == 'head' and face == 'front' and y0 + 3 <= y <= y0 + 4 and x0 + 1 <= x <= x0 + w - 2:
                    im.putpixel((x, y), (20, 20, 24, 255))      # visor slit
                    continue
                if part in ('rarm', 'larm') and face != 'top' and y >= y0 + h - 3:
                    continue                                       # bare hands
                c = steel
                if x == x0 or y == y0:
                    c = light
                elif x == x0 + w - 1 or y == y0 + h - 1 or (y - y0) % 4 == 3:
                    c = dark
                im.putpixel((x, y), c)
    skin_overlay('armor', 18, p_armor)

    bone, bone_d, dark = (226, 220, 200, 255), (190, 182, 160, 255), (36, 30, 26, 255)

    def p_bones(im, r, part, face, rect):
        x0, y0, w, h = rect
        put = lambda x, y, c: im.putpixel((x0 + x, y0 + y), c)
        if part == 'head':
            for y in range(h):
                for x in range(w):
                    put(x, y, bone if (x + y) % 5 else bone_d)
            if face == 'front':
                for x, y in ((1, 2), (2, 2), (1, 3), (2, 3), (5, 2), (6, 2), (5, 3), (6, 3), (1, 4), (6, 4)):
                    put(x, y, dark)                                 # eye sockets
                for x, y in ((3, 4), (4, 4), (3, 5), (4, 5)):
                    put(x, y, dark if (x, y) != (3, 5) and (x, y) != (4, 5) else bone_d)
                for x in range(1, 7):
                    put(x, 6, dark if x % 2 else bone)              # teeth
                for x in range(2, 6):
                    put(x, 7, dark)
            return
        if part == 'body':
            if face in ('top', 'bottom'):
                for x in range(w):
                    for y in range(h):
                        if x in (3, 4) or (face == 'bottom' and y in (1, 2)):
                            put(x, y, bone)
                return
            for y in range(h):
                for x in range(w):
                    spine = face in ('front', 'back') and x in (w // 2 - 1, w // 2)
                    rib = y in (1, 3, 5, 7) and face in ('front', 'back', 'right', 'left')
                    pelvis = y >= h - 3 and face in ('front', 'back') and not (y == h - 1 and x in (w // 2 - 1, w // 2))
                    if spine or rib or pelvis:
                        put(x, y, bone if not (rib and x % 3 == 0) else bone_d)
            return
        # arms and legs: one bone down the middle of each side, knobs at the joints
        mid = (w // 2 - 1, w // 2) if w >= 4 else (w // 2,)
        for y in range(h):
            for x in range(w):
                joint = y in (0, h // 2, h // 2 - 1, h - 1)
                if x in mid or (joint and face not in ('top', 'bottom')):
                    put(x, y, bone if not joint else bone_d)
        if face in ('top', 'bottom'):
            for y in range(h):
                for x in range(w):
                    if 1 <= x <= w - 2 and 1 <= y <= h - 2:
                        put(x, y, bone)
    skin_overlay('bones', 19, p_bones)
