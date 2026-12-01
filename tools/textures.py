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
    for name, im in T.items():
        im.save(os.path.join(OUT, name + '.png'))
    print('textures:', len(T))


if __name__ == '__main__':
    main()
