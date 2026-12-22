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
             'burnt': (44, 36, 32), 'frozen': (176, 206, 226), 'drown': (150, 170, 176)}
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
             'white': (230, 230, 226), 'black': (36, 36, 40), 'purple': (96, 60, 130), 'yellow': (196, 160, 60)}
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
                                   ('frozen', (176, 206, 226), (220, 232, 244), DEAD)):
        T['face8_' + name] = face8(skin, hair, rows, 700 + len(name) * 7)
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


if __name__ == '__main__':
    main()
