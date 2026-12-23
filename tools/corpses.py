"""Decorative corpses, in two families:
  - Player corpses: the exact Minecraft player body (head 8, body 8x12x4, arms and legs 4x12x4), full size.
  - Prisoners: gaunt bodies in rags (inspired by the corpse, rotting corpse and skeleton decorations of
    dungeon mods like Mine Cells), each as a fresh corpse, a rotting corpse and a skeleton.
Order matters (saved in worlds): only add at the end.
"""
from models import Model
from styles import R, chain, plant, blood_pool, rubble, skull as draw_skull

CORPSES = []


def corpse(key, name, theme, recipe, gore=0, light=0, flies=False):
    def wrap(fn):
        CORPSES.append(dict(key=key, name=name, theme=theme, recipe=recipe, gore=gore, light=light, head=False,
                            flies=flies, build=fn))
        return fn
    return wrap


def C(f1, f2, flesh='rotten_flesh'):
    return R(' F |RBR| G ', {'F': f1, 'R': flesh, 'B': 'bone', 'G': f2})


# ---------------------------------------------------------------- bodies
class Body:
    """Proportions in pixels. h head, tw/th/td torso width/height/depth, aw arm width, al arm length, lw leg width, ll leg length."""
    def __init__(self, h, tw, th, td, aw, al, lw, ll):
        self.h, self.tw, self.th, self.td, self.aw, self.al, self.lw, self.ll = h, tw, th, td, aw, al, lw, ll


PLAYER = Body(8, 8, 12, 4, 4, 12, 4, 12)
GAUNT = Body(6, 6, 9, 3, 2, 10, 2, 10)


class Look:
    def __init__(self, face, size, skin, torso, sleeve=None, sleeve_frac=0.35, pants=None, pants_frac=0.75, shoes=None):
        t = lambda x: x if (x is None or ':' in x) else 'ag:' + x
        self.face, self.n = t(face), size
        self.skin, self.torso = t(skin), t(torso)
        self.sleeve = t(sleeve) or self.skin
        self.sleeve_frac = sleeve_frac
        self.pants = t(pants) or self.skin
        self.pants_frac = pants_frac
        self.shoes = t(shoes) or self.skin


def head_uv(n, how):
    face, back, top, side = [0, 0, n, n], [n, 0, 2 * n, n], [0, n, n, 2 * n], [n, n, 2 * n, 2 * n]
    if how == 'up':      # lying on its back, top of the head toward +z
        return {'u': [0, n, n, 0], 's': top, 'd': back, 'n': side, 'e': side, 'w': side}
    if how == 'down':    # lying face down
        return {'u': [n, n, 2 * n, 0], 's': top, 'd': face, 'n': side, 'e': side, 'w': side}
    return {'n': face, 's': back, 'u': top, 'd': side, 'e': side, 'w': side}


def head(m, x, y, z, L, how='upright', rot=None, tex=None):
    n = L.n
    m.box(x, y, z, x + n, y + n, z + n, tex or L.face, uv=head_uv(n, how), rot=rot)


def limb(m, a, b, near, far, axis, far_low, near_frac, rot=None):
    i = 'xyz'.index(axis)
    Ln = b[i] - a[i]
    cut = b[i] - Ln * near_frac if far_low else a[i] + Ln * near_frac
    a1, b1, a2, b2 = list(a), list(b), list(a), list(b)
    if far_low:
        a1[i], b2[i] = cut, cut
    else:
        b1[i], a2[i] = cut, cut
    if near_frac > 0:
        m.box(*a1, *b1, near, rot=rot)
    if near_frac < 1:
        m.box(*a2, *b2, far, rot=rot)


def arm(m, a, b, L, axis, hand_low, rot=None):
    limb(m, a, b, L.sleeve, L.skin, axis, hand_low, L.sleeve_frac, rot)


def leg(m, a, b, L, axis, foot_low, rot=None):
    limb(m, a, b, L.pants, L.shoes, axis, foot_low, L.pants_frac, rot)


# ---------------------------------------------------------------- poses
def lying(m, B, L, face_up=True, y=0, missing=(), arms='side'):
    total = B.ll + B.th + B.h
    z0 = 8 - total / 2
    zt = z0 + B.ll
    zh = zt + B.th
    x1, x2 = 8 - B.tw / 2, 8 + B.tw / 2
    if 'head' not in missing:
        head(m, 8 - B.h / 2, y, zh, L, 'up' if face_up else 'down')
    m.box(x1, y, zt, x2, y + B.td, zh, L.torso)
    if arms == 'side':
        if 'right_arm' not in missing:
            arm(m, (x1 - B.aw, y, zh - B.al), (x1, y + B.aw, zh), L, 'z', True)
        if 'left_arm' not in missing:
            arm(m, (x2, y, zh - B.al), (x2 + B.aw, y + B.aw, zh), L, 'z', True)
    elif arms == 'crossed':
        arm(m, (x1 - B.aw * 0.6, y, zh - B.al * 0.5), (x1, y + B.aw, zh), L, 'z', True)
        arm(m, (x2, y, zh - B.al * 0.5), (x2 + B.aw * 0.6, y + B.aw, zh), L, 'z', True)
        m.box(x1, y + B.td, zh - B.al * 0.55, x2, y + B.td + B.aw * 0.6, zh - B.al * 0.3, L.sleeve)
        m.box(x1 + 1, y + B.td + 0.2, zh - B.al * 0.3, x2 - 1, y + B.td + B.aw * 0.65, zh - B.al * 0.1, L.skin)
    if 'right_leg' not in missing:
        leg(m, (8 - B.lw, y, z0), (8, y + B.lw, zt), L, 'z', True)
    if 'left_leg' not in missing:
        leg(m, (8, y, z0), (8 + B.lw, y + B.lw, zt), L, 'z', True)
    return dict(z0=z0, zt=zt, zh=zh, x1=x1, x2=x2)


def sitting(m, B, L, knees_up=False, slump=-22.5, wall=15.5):
    """Back against a wall at z=wall, facing the front."""
    zb = wall - B.td
    yb = B.lw if not knees_up else 0.5
    lean = None
    x1, x2 = 8 - B.tw / 2, 8 + B.tw / 2
    m.box(x1, yb, zb, x2, yb + B.th, wall, L.torso, rot=lean)
    top = yb + B.th
    hy = top - 0.5
    hz = zb - (B.h - B.td) / 2 - 0.5
    head(m, 8 - B.h / 2, hy, hz, L, rot=('x', slump, (8, hy, hz + B.h / 2)))
    arm(m, (x1 - B.aw, top - B.al, zb), (x1, top, zb + B.aw), L, 'y', True, rot=lean)
    arm(m, (x2, top - B.al, zb), (x2 + B.aw, top, zb + B.aw), L, 'y', True, rot=lean)
    if not knees_up:
        leg(m, (8 - B.lw, 0, zb - B.ll), (8, B.lw, zb), L, 'z', True)
        leg(m, (8, 0, zb - B.ll + 1), (8 + B.lw, B.lw, zb), L, 'z', True)
    else:
        th = B.ll * 0.55
        for lx in (8 - B.lw - 0.5, 8 + 0.5):
            hip = (lx + B.lw / 2, 0.5, zb)
            m.box(lx, 0.5, zb - th, lx + B.lw, 0.5 + B.lw, zb, L.pants if L.pants_frac >= 0.6 else L.skin, rot=('x', 45, hip))
            kz, ky = zb - th * 0.707, 0.5 + th * 0.707
            leg(m, (lx, 0, kz - B.lw), (lx + B.lw, ky + B.lw * 0.7, kz), L, 'y', True)


def hanging_wrists(m, B, L, feet=2, beam=True):
    """Hanging by the wrists from chains, arms straight up, head bowed."""
    x1, x2 = 8 - B.tw / 2, 8 + B.tw / 2
    z1 = 8 - B.td / 2
    leg(m, (8 - B.lw, feet, z1), (8, feet + B.ll, z1 + B.lw), L, 'y', True)
    leg(m, (8, feet, z1), (8 + B.lw, feet + B.ll, z1 + B.lw), L, 'y', True)
    yt = feet + B.ll
    m.box(x1, yt, z1, x2, yt + B.th, z1 + B.td, L.torso)
    top = yt + B.th
    head(m, 8 - B.h / 2, top, z1 - (B.h - B.td) / 2, L, rot=('x', -22.5, (8, top, 8)))
    ys = top - B.aw
    arm(m, (x1 - B.aw, ys, z1), (x1, ys + B.al, z1 + B.aw), L, 'y', False)
    arm(m, (x2, ys, z1), (x2 + B.aw, ys + B.al, z1 + B.aw), L, 'y', False)
    hy = ys + B.al
    for x in (x1 - B.aw / 2, x2 + B.aw / 2):
        m.box(x - B.aw / 2 - 0.3, hy - 1.5, z1 - 0.3, x + B.aw / 2 + 0.3, hy - 0.5, z1 + B.aw + 0.3, 'ag:shackle')
        if beam:
            chain(m, x, z1 + B.aw / 2, hy, 30)
    if beam:
        m.box(0, 30, 6.5, 16, 32, 9.5, 'dark_oak_log')


def hanging_neck(m, B, L, feet=1, beam=True):
    x1, x2 = 8 - B.tw / 2, 8 + B.tw / 2
    z1 = 8 - B.td / 2
    leg(m, (8 - B.lw, feet, z1), (8, feet + B.ll, z1 + B.lw), L, 'y', True)
    leg(m, (8, feet + 1, z1), (8 + B.lw, feet + 1 + B.ll, z1 + B.lw), L, 'y', True)
    yt = feet + B.ll
    m.box(x1, yt, z1, x2, yt + B.th, z1 + B.td, L.torso)
    top = yt + B.th
    head(m, 8 - B.h / 2, top, z1 - (B.h - B.td) / 2, L, rot=('z', 22.5, (8, top, 8)))
    arm(m, (x1 - B.aw, top - B.al, z1), (x1, top, z1 + B.aw), L, 'y', True)
    arm(m, (x2, top - B.al, z1), (x2 + B.aw, top, z1 + B.aw), L, 'y', True)
    if beam:
        m.box(7.5, top + B.h - 1, 7.5, 8.5, 30, 8.5, 'ag:rope')
        m.box(0, 30, 7, 16, 32, 9, 'dark_oak_log')


def chained_wall(m, B, L, wall=15.5):
    """Standing against a wall, arms chained up and out, head hanging."""
    zb = wall - B.td
    x1, x2 = 8 - B.tw / 2, 8 + B.tw / 2
    feet = 0.5
    leg(m, (8 - B.lw - 0.5, feet, zb), (8 - 0.5, feet + B.ll, zb + B.lw), L, 'y', True)
    leg(m, (8 + 0.5, feet, zb), (8 + B.lw + 0.5, feet + B.ll, zb + B.lw), L, 'y', True)
    yt = feet + B.ll
    m.box(x1, yt, zb, x2, yt + B.th, wall, L.torso)
    top = yt + B.th
    head(m, 8 - B.h / 2, top - 1, zb - (B.h - B.td) / 2 - 1, L, rot=('x', -22.5, (8, top, wall - B.td / 2)))
    ys = top - B.aw
    for (xa, xb, a, sx) in ((x1 - B.aw, x1, 45, x1), (x2, x2 + B.aw, -45, x2)):
        o = (sx, ys + B.aw / 2, zb)
        arm(m, (xa, ys, zb), (xb, ys + B.al, zb + B.aw), L, 'y', False, rot=('z', a, o))
    reach = B.al * 0.707
    for (sx, d) in ((x1, -1), (x2, 1)):
        hx, hy = sx + d * (reach + B.aw / 2 * 0.3), ys + B.aw / 2 + reach
        m.box(hx - 1.5, hy - 1.5, wall - 1, hx + 1.5, hy + 1.5, wall, 'ag:shackle')
    m.box(0, 0, wall, 16, 32, 16, 'stone_bricks')


def slumped(m, B, L, wall=15.5):
    """Sitting with knees up, folded forward over them, head down."""
    zb = wall - B.td
    x1, x2 = 8 - B.tw / 2, 8 + B.tw / 2
    fold = ('x', -45, (8, 0.5, zb + B.td / 2))
    m.box(x1, 0.5, zb, x2, 0.5 + B.th, wall - 0.5, L.torso, rot=fold)
    th = B.ll * 0.55
    for lx in (8 - B.lw - 0.5, 8 + 0.5):
        hip = (lx + B.lw / 2, 0.5, zb)
        m.box(lx, 0.5, zb - th, lx + B.lw, 0.5 + B.lw, zb, L.pants if L.pants_frac >= 0.6 else L.skin, rot=('x', 45, hip))
        kz, ky = zb - th * 0.707, 0.5 + th * 0.707
        leg(m, (lx, 0, kz - B.lw), (lx + B.lw, ky + B.lw * 0.7, kz), L, 'y', True)
    hz = zb - B.th * 0.707 + B.td * 0.3
    hy = 0.5 + B.th * 0.707 - B.h * 0.6
    head(m, 8 - B.h / 2, hy, hz - B.h / 2, L, rot=('x', -45, (8, hy, hz)))
    for (xa, xb) in ((x1 - B.aw, x1), (x2, x2 + B.aw)):
        arm(m, (xa, 0, zb - B.al * 0.8), (xb, B.aw, zb), L, 'z', True)


# ---------------------------------------------------------------- skeletons with the same proportions
def bones(m, B, pose, tex='ag:bone', skull=None, wall=15.5):
    player = B is PLAYER
    bw = 2 if player else 1
    sk = skull or ('ag:skull8' if player else 'ag:skull')
    n = B.h
    if player:
        suv = {'n': [0, 0, 8, 8], 'side': [8, 8, 16, 16], 'u': [8, 8, 16, 16], 'd': [8, 8, 16, 16]}
        up = {'u': [0, 8, 8, 0], 'side': [8, 8, 16, 16], 'd': [8, 8, 16, 16]}
    else:
        suv = {'n': [0, 0, 6, 6], 'side': [6, 0, 12, 6], 'u': [0, 6, 6, 12], 'd': [6, 6, 12, 12]}
        up = {'u': [0, 6, 6, 0], 'side': [6, 0, 12, 6], 'd': [6, 6, 12, 12]}
    if pose == 'lying':
        total = B.ll + B.th + B.h
        z0 = 8 - total / 2
        zt, zh = z0 + B.ll, z0 + B.ll + B.th
        m.box(8 - n / 2, 0, zh, 8 + n / 2, n, zh + n, sk, uv=up)
        m.box(8 - bw / 2, 0, zt, 8 + bw / 2, bw, zh, tex)
        for k in range(4):
            z = zh - 1.5 - k * (B.th * 0.18)
            m.box(8 - B.tw / 2, 0, z - bw * 0.5, 8 + B.tw / 2, bw * 1.2, z, tex)
        m.box(8 - B.tw / 2 + 0.5, 0, zt, 8 + B.tw / 2 - 0.5, bw * 1.2, zt + bw, tex)
        for x in (8 - B.tw / 2 - B.aw / 2, 8 + B.tw / 2 + B.aw / 2):
            m.box(x - bw / 2, 0, zh - B.al, x + bw / 2, bw, zh, tex)
        for x in (8 - B.lw / 2, 8 + B.lw / 2):
            m.box(x - bw / 2, 0, z0, x + bw / 2, bw, zt, tex)
            m.box(x - bw, 0, z0, x + bw, bw, z0 + bw * 1.5, tex)
    else:
        if pose == 'sitting':
            zb = wall - B.td
            base, top = 0.5, 0.5 + B.th
            zc = zb + B.td / 2
        else:
            zb = 8 - B.td / 2
            base = 2 + B.ll
            top = base + B.th
            zc = 8
        draw_skull(m, 8 - n / 2, top, zc - n / 2, tex=sk if 'wither' in sk else 'ag:skull', rot=('x', -22.5, (8, top, zc)), size=n)
        m.box(8 - bw / 2, base, zc - bw / 2, 8 + bw / 2, top, zc + bw / 2, tex)
        for k in range(4):
            y = top - 1.5 - k * (B.th * 0.17)
            m.box(8 - B.tw / 2, y - bw * 0.5, zc - B.td / 2, 8 + B.tw / 2, y, zc + B.td / 2, tex)
        m.box(8 - B.tw / 2 + 0.5, base, zc - B.td / 2, 8 + B.tw / 2 - 0.5, base + bw, zc + B.td / 2, tex)
        if pose == 'sitting':
            for x in (8 - B.tw / 2 - B.aw / 2, 8 + B.tw / 2 + B.aw / 2):
                m.box(x - bw / 2, top - B.al, zc - bw / 2, x + bw / 2, top, zc + bw / 2, tex)
            th = B.ll * 0.55
            for x in (8 - B.lw / 2 - 0.5, 8 + B.lw / 2 + 0.5):
                m.box(x - bw / 2, base, zb - th, x + bw / 2, base + bw, zb, tex, rot=('x', 45, (x, base, zb)))
                kz, ky = zb - th * 0.707, base + th * 0.707
                m.box(x - bw / 2, 0, kz - bw, x + bw / 2, ky + bw, kz, tex)
                m.box(x - bw, 0, kz - bw * 2.5, x + bw, bw, kz, tex)
        else:
            ys = top - B.aw
            for x in (8 - B.tw / 2 - B.aw / 2, 8 + B.tw / 2 + B.aw / 2):
                m.box(x - bw / 2, ys, zc - bw / 2, x + bw / 2, ys + B.al, zc + bw / 2, tex)
                m.box(x - B.aw / 2 - 0.3, ys + B.al - 1.5, zc - B.aw / 2 - 0.3, x + B.aw / 2 + 0.3, ys + B.al - 0.5, zc + B.aw / 2 + 0.3, 'ag:shackle')
                chain(m, x, zc, ys + B.al, 30)
            for x in (8 - B.lw / 2, 8 + B.lw / 2):
                m.box(x - bw / 2, 2, zc - bw / 2, x + bw / 2, base, zc + bw / 2, tex)
            m.box(0, 30, 6.5, 16, 32, 9.5, 'dark_oak_log')


# ---------------------------------------------------------------- looks
def P_look(face, shirt, pants='pants_blue', shoes='shoes', skin=None, sleeve_frac=0.35, pants_frac=0.75):
    sk = skin or {'blonde': 'pale'}.get(face, face)
    return Look('face8_' + face, 8, 'skin_' + sk, shirt, sleeve=shirt, sleeve_frac=sleeve_frac, pants=pants, pants_frac=pants_frac, shoes=shoes)


TRAVELER = P_look('tan', 'cloth_red', 'pants_black')
FARMER = P_look('blonde', 'cloth_yellow', 'pants_blue')
SCHOLAR = P_look('pale', 'cloth_purple', 'pants_black', sleeve_frac=0.85)
HUNTER = P_look('dark', 'cloth_green', 'pants_brown')
ROTTEN = P_look('rot', 'rags', 'rags')
BURNT = P_look('burnt', 'char', 'char', 'char')
FROZEN = P_look('frozen', 'cloth_white', 'pants_blue')
KNIGHT = Look('face8_pale', 8, 'skin_pale', 'minecraft:block/iron_block', sleeve='minecraft:block/iron_block', sleeve_frac=1,
              pants='minecraft:block/iron_block', pants_frac=0.75, shoes='minecraft:block/anvil')

STEVE = P_look('steve', 'cloth_cyan', 'pants_blue', skin='steve')
ALEX = P_look('alex', 'cloth_lime', 'pants_brown', skin='alex')
SLIM = Body(8, 8, 12, 4, 3, 12, 4, 12)

PRISONER = Look('face_pr', 6, 'pr_skin', 'pr_torso', sleeve_frac=0, pants='loincloth', pants_frac=0.3)
PR_ROT = Look('face_pr_rot', 6, 'pr_rot_skin', 'pr_rot_torso', sleeve_frac=0, pants='rags', pants_frac=0.3)


def shifted(src, dy):
    for el in src.elements:
        el['from'] = (el['from'][0], el['from'][1] + dy, el['from'][2])
        el['to'] = (el['to'][0], el['to'][1] + dy, el['to'][2])
        if 'rot' in el:
            ax, ang, o = el['rot']
            el['rot'] = (ax, ang, (o[0], o[1] + dy, o[2]))
    return src.elements


# ================================================================ PLAYER-SHAPED CORPSES (exact player body)
@corpse('player_corpse', 'Player Corpse', 'overworld', C('leather', 'stick'))
def _(m):
    lying(m, PLAYER, TRAVELER)


@corpse('player_corpse_face_down', 'Player Corpse (Face Down)', 'overworld', C('leather', 'string'))
def _(m):
    lying(m, PLAYER, HUNTER, face_up=False)


@corpse('sitting_player_corpse', 'Sitting Player Corpse', 'overworld', C('oak_planks', 'leather'))
def _(m):
    sitting(m, PLAYER, FARMER)


@corpse('peaceful_player_corpse', 'Peaceful Player Corpse', 'overworld', C('poppy', 'white_wool'))
def _(m):
    lying(m, PLAYER, SCHOLAR, arms='crossed')
    plant(m, 1.5, 2, 'poppy', 5, 7)


@corpse('bloody_player_corpse', 'Bloody Player Corpse', 'bloody', C('redstone', 'stick'), gore=2)
def _(m):
    p = lying(m, PLAYER, TRAVELER)
    m.box(p['x1'] + 0.3, 4, p['zt'] + 0.3, p['x2'] - 0.3, 4, p['zh'] - 0.3, 'ag:blood', faces='u', uv=[0, 0, 16, 16])
    blood_pool(m, -2, 0, 18, 18)


@corpse('headless_player_corpse', 'Headless Player Corpse', 'bloody', C('redstone', 'iron_axe'), gore=2)
def _(m):
    p = lying(m, PLAYER, HUNTER, missing=('head',))
    m.box(5, 0, p['zh'], 11, 3, p['zh'] + 1, 'ag:gore')
    blood_pool(m, 0, 8, 16, 24)


@corpse('rotting_player_corpse', 'Rotting Player Corpse', 'horror', C('rotten_flesh', 'spider_eye'), gore=1, flies=True)
def _(m):
    p = lying(m, PLAYER, ROTTEN)
    m.box(p['x1'] + 1.5, 4, p['zt'] + 4, p['x2'] - 1.5, 4, p['zh'] - 1, 'ag:ribs', faces='u', uv=[0, 0, 5, 7])


@corpse('burnt_player_corpse', 'Burnt Player Corpse', 'nether', C('charcoal', 'blaze_powder'))
def _(m):
    lying(m, PLAYER, BURNT)
    m.flat(-2, -4, 18, 20, 0.03, 'ag:crack', uv=[0, 0, 16, 16])


@corpse('frozen_player_corpse', 'Frozen Player Corpse', 'overworld', C('ice', 'snowball'))
def _(m):
    lying(m, PLAYER, FROZEN, y=1)
    m.box(0, 0, -8, 16, 1, 24, 'snow')
    for (x, z, h, r) in ((0, 0, 7, 22.5), (13.5, 14, 8, -22.5), (1, 20, 5, 22.5)):
        m.box(x, 1, z, x + 2.5, 1 + h, z + 2.5, 'blue_ice', rot=('z', r, (x + 1.25, 1, z + 1.25)))


@corpse('fallen_knight', 'Fallen Knight', 'overworld', C('iron_chestplate', 'iron_sword'))
def _(m):
    p = lying(m, PLAYER, KNIGHT)
    m.box(3.5, 0, p['zh'] - 0.5, 12.5, 9, p['zh'] + 8.5, 'iron_block')
    m.box(4, 9, p['zh'] + 1, 12, 9.05, p['zh'] + 2, 'black_concrete', faces='u')
    m.box(13.5, 0, -6, 15.5, 1, 10, 'iron_block')
    m.box(12, 0, 9, 17, 1.5, 10.5, 'gold_block')
    m.box(14, 0, 10.5, 15, 1, 13.5, 'dark_oak_log')


@corpse('player_skeleton', 'Player Skeleton', 'spooky', C('bone', 'skeleton_skull'))
def _(m):
    bones(m, PLAYER, 'lying')


@corpse('sitting_player_skeleton', 'Sitting Player Skeleton', 'spooky', C('bone', 'oak_planks'))
def _(m):
    bones(m, PLAYER, 'sitting')
    m.box(0, 0, 15.5, 16, 24, 16, 'stone_bricks')


# ================================================================ PRISONERS (fresh, rotting and skeleton; sitting and hanging)
@corpse('prisoner_corpse', 'Prisoner Corpse', 'horror', C('iron_bars', 'leather'))
def _(m):
    sitting(m, GAUNT, PRISONER, knees_up=True)
    m.box(0, 0, 15.5, 16, 20, 16, 'stone_bricks')


@corpse('hanging_prisoner', 'Hanging Prisoner', 'horror', C('chain', 'leather'))
def _(m):
    hanging_wrists(m, GAUNT, PRISONER)


@corpse('rotting_prisoner', 'Rotting Prisoner', 'horror', C('iron_bars', 'rotten_flesh'), gore=1, flies=True)
def _(m):
    sitting(m, GAUNT, PR_ROT, knees_up=True, slump=-22.5)
    m.box(0, 0, 15.5, 16, 20, 16, 'mossy_stone_bricks')


@corpse('rotting_hanging_prisoner', 'Rotting Hanging Prisoner', 'horror', C('chain', 'rotten_flesh'), gore=1, flies=True)
def _(m):
    hanging_wrists(m, GAUNT, PR_ROT)


@corpse('prisoner_skeleton', 'Prisoner Skeleton', 'spooky', C('iron_bars', 'bone'))
def _(m):
    bones(m, GAUNT, 'sitting')
    m.box(0, 0, 15.5, 16, 20, 16, 'stone_bricks')


@corpse('hanging_prisoner_skeleton', 'Hanging Prisoner Skeleton', 'spooky', C('chain', 'bone'))
def _(m):
    bones(m, GAUNT, 'hanging')


@corpse('chained_prisoner', 'Chained Prisoner', 'horror', C('chain', 'iron_ingot'))
def _(m):
    chained_wall(m, GAUNT, PRISONER)


@corpse('rotting_chained_prisoner', 'Rotting Chained Prisoner', 'horror', C('chain', 'spider_eye'), gore=1, flies=True)
def _(m):
    chained_wall(m, GAUNT, PR_ROT)


@corpse('slumped_prisoner', 'Slumped Prisoner', 'horror', C('cobblestone', 'leather'))
def _(m):
    slumped(m, GAUNT, PRISONER)
    m.box(0, 0, 15.5, 16, 20, 16, 'cobblestone')


@corpse('rotting_slumped_prisoner', 'Rotting Slumped Prisoner', 'horror', C('cobblestone', 'rotten_flesh'), gore=1, flies=True)
def _(m):
    slumped(m, GAUNT, PR_ROT)
    m.box(0, 0, 15.5, 16, 20, 16, 'mossy_cobblestone')


@corpse('hanged_prisoner', 'Hanged Prisoner', 'horror', C('lead', 'leather'))
def _(m):
    hanging_neck(m, GAUNT, PRISONER)


@corpse('rotting_hanged_prisoner', 'Rotting Hanged Prisoner', 'horror', C('lead', 'rotten_flesh'), gore=1, flies=True)
def _(m):
    hanging_neck(m, GAUNT, PR_ROT)


@corpse('lying_prisoner', 'Lying Prisoner', 'horror', C('hay_block', 'leather'))
def _(m):
    m.box(0, 0, -6, 16, 0.5, 22, 'hay_block_top')
    lying(m, GAUNT, PRISONER, y=0.5)


@corpse('rotting_lying_prisoner', 'Rotting Lying Prisoner', 'horror', C('hay_block', 'rotten_flesh'), gore=1, flies=True)
def _(m):
    m.box(0, 0, -6, 16, 0.5, 22, 'hay_block_top')
    lying(m, GAUNT, PR_ROT, y=0.5, face_up=False)


@corpse('lying_prisoner_skeleton', 'Lying Prisoner Skeleton', 'spooky', C('hay_block', 'bone'))
def _(m):
    m.box(0, 0, -6, 16, 0.5, 22, 'hay_block_top')
    sk = Model()
    bones(sk, GAUNT, 'lying')
    m.elements += shifted(sk, 0.5)


@corpse('caged_prisoner', 'Caged Prisoner', 'horror', C('iron_bars', 'chain'))
def _(m):
    m.box(1, 3, 1, 15, 3.5, 15, 'anvil', faces='ud')
    m.box(1, 3.5, 1, 15, 26, 15, 'iron_bars', faces='nsew', uv=[1, 0, 15, 16])
    m.box(1, 25.5, 1, 15, 26, 15, 'anvil', faces='ud')
    chain(m, 8, 8, 26, 32)
    sub = Model()
    sitting(sub, GAUNT, PRISONER, knees_up=True, wall=13)
    m.elements += shifted(sub, 3.5)


@corpse('wither_prisoner_skeleton', 'Wither Prisoner Skeleton', 'nether', C('chain', 'wither_skeleton_skull'))
def _(m):
    bones(m, GAUNT, 'hanging', tex='ag:wither_bone', skull='ag:wither_skull')


@corpse('pile_of_prisoners', 'Pile of Prisoners', 'horror', C('rotten_flesh', 'rotten_flesh', flesh='bone_block'), gore=1, flies=True)
def _(m):
    a, b = Model(), Model()
    lying(a, GAUNT, PRISONER)
    lying(b, GAUNT, PR_ROT, face_up=False)
    for el in a.elements:
        el['rot'] = el.get('rot') or ('y', 22.5, (8, 0, 8))
        m.elements.append(el)
    for el in shifted(b, 3):
        el['rot'] = el.get('rot') or ('y', -22.5, (8, 3, 8))
        m.elements.append(el)
    rubble(m, [(1, 1, 2), (13, 12, 2)], 'ag:bone')


# ================================================================ more player-shaped corpses
DROWNED = P_look('frozen', 'cloth_green', 'pants_brown', skin='drown')


@corpse('bloody_sitting_player', 'Bloody Sitting Player Corpse', 'bloody', C('oak_planks', 'redstone'), gore=2)
def _(m):
    sitting(m, PLAYER, TRAVELER)
    m.box(4.3, 4.5, 11.45, 11.7, 15.5, 11.45, 'ag:blood_drip', faces='n', uv=[0, 0, 16, 16])
    blood_pool(m, -1, -2, 17, 16)


@corpse('rotting_sitting_player', 'Rotting Sitting Player Corpse', 'horror', C('oak_planks', 'rotten_flesh'), gore=1, flies=True)
def _(m):
    sitting(m, PLAYER, ROTTEN, slump=22.5)
    m.box(0, 0, 15.5, 16, 24, 16, 'mossy_cobblestone')


@corpse('burnt_sitting_player', 'Burnt Sitting Player Corpse', 'nether', C('oak_planks', 'charcoal'))
def _(m):
    sitting(m, PLAYER, BURNT)
    m.flat(-2, -4, 18, 18, 0.03, 'ag:crack', uv=[0, 0, 16, 16])


@corpse('armless_player_corpse', 'Armless Player Corpse', 'bloody', C('redstone', 'bone_meal'), gore=2)
def _(m):
    p = lying(m, PLAYER, FARMER, missing=('right_arm',))
    m.box(0.5, 0, p['zh'] - 3, 4, 3, p['zh'], 'ag:gore')
    blood_pool(m, -6, 4, 6, 22)
    arm(m, (-6, 0, -6), (-2, 4, 6), FARMER, 'z', True, rot=('y', 22.5, (-4, 0, 0)))


@corpse('legless_player_corpse', 'Legless Player Corpse', 'bloody', C('redstone', 'leather_boots'), gore=2)
def _(m):
    p = lying(m, PLAYER, SCHOLAR, missing=('right_leg', 'left_leg'))
    m.box(4, 0, p['zt'] - 1, 12, 3.5, p['zt'], 'ag:gore')
    blood_pool(m, 0, -8, 16, 6)


@corpse('drowned_player_corpse', 'Drowned Player Corpse', 'overworld', C('kelp', 'leather'))
def _(m):
    lying(m, PLAYER, DROWNED)
    for (x, z) in ((-1, 0), (16, 12), (1, 22)):
        m.cross(x, 0, z, 4, 8, 'kelp_plant', uv=[6, 8, 10, 16])


@corpse('player_in_coffin', 'Player in a Coffin', 'overworld', C('dark_oak_planks', 'poppy'))
def _(m):
    m.box(1, 0, -9, 15, 1, 25, 'dark_oak_planks')
    for (x1, x2) in ((0, 1), (15, 16)):
        m.box(x1, 0, -9, x2, 6, 25, 'dark_oak_planks')
    m.box(1, 0, -10, 15, 6, -9, 'dark_oak_planks')
    m.box(1, 0, 25, 15, 6, 26, 'dark_oak_planks')
    m.box(1, 1, -9, 15, 1.05, 25, 'red_wool', faces='u')
    lying(m, PLAYER, SCHOLAR, arms='crossed', y=1)


@corpse('covered_player', 'Covered Player Body', 'simple', C('white_wool', 'iron_ingot'))
def _(m):
    m.box(3, 0, -8, 13, 5, 24, 'ag:sheet')
    m.box(4, 5, 16, 12, 9, 24, 'ag:sheet')
    m.box(4, 5, 4, 12, 6, 16, 'ag:sheet')
    m.box(4, 0, -10, 7.8, 4, -8, 'ag:shoes')
    m.box(8.2, 0, -10, 12, 4, -8, 'ag:shoes')


# ================================================================ player-shaped hanging, chained and slumped
# A full-height player hanging under a beam doesn't fit in a block model, so the body is drawn at 80%
# and the chains, rope and beam are added at full size afterwards.
def _hung(m, build, k=0.8):
    sub = Model()
    build(sub)
    m.elements += sub.scaled(k).elements


@corpse('hanging_player_corpse', 'Hanging Player Corpse', 'horror', C('chain', 'white_wool'))
def _(m):
    _hung(m, lambda s: hanging_wrists(s, PLAYER, TRAVELER, beam=False))
    k, B = 0.8, PLAYER
    hy = (2 + B.ll + B.th - B.aw + B.al) * k
    for x in (8 - B.tw / 2 - B.aw / 2, 8 + B.tw / 2 + B.aw / 2):
        chain(m, 8 + (x - 8) * k, 8, hy, 30)
    m.box(0, 30, 6.5, 16, 32, 9.5, 'dark_oak_log')


@corpse('hanged_player_corpse', 'Hanged Player Corpse', 'horror', C('lead', 'white_wool'))
def _(m):
    _hung(m, lambda s: hanging_neck(s, PLAYER, HUNTER, beam=False))
    top = (1 + PLAYER.ll + PLAYER.th + PLAYER.h) * 0.8
    m.box(7.5, top - 1, 7.5, 8.5, 30, 8.5, 'ag:rope')
    m.box(0, 30, 7, 16, 32, 9, 'dark_oak_log')


@corpse('chained_player_corpse', 'Chained Player Corpse', 'horror', C('chain', 'stone_bricks'))
def _(m):
    sub = Model()
    chained_wall(sub, PLAYER, FARMER)
    m.elements += shifted(sub, -0.6)


@corpse('slumped_player_corpse', 'Slumped Player Corpse', 'overworld', C('cobblestone', 'white_wool'))
def _(m):
    slumped(m, PLAYER, SCHOLAR)
    m.box(0, 0, 15.5, 16, 24, 16, 'cobblestone')


def skin_item_model(pose, alex):
    """The model shown in the inventory and in your hand for a Steve or Alex corpse."""
    m = Model()
    B, L = (SLIM, ALEX) if alex else (PLAYER, STEVE)
    if pose in ('hanging', 'hanged', 'chained'):
        B = PLAYER   # arms up to the chains: slim arms would reach past the top of the model
    if pose == 'lying':
        lying(m, B, L)
    elif pose == 'face_down':
        lying(m, B, L, face_up=False)
    elif pose == 'sitting':
        sitting(m, B, L)
    elif pose == 'hanging':
        _hung(m, lambda s: hanging_wrists(s, B, L, beam=False))
        hy = (2 + B.ll + B.th - B.aw + B.al) * 0.8
        for x in (8 - B.tw / 2 - B.aw / 2, 8 + B.tw / 2 + B.aw / 2):
            chain(m, 8 + (x - 8) * 0.8, 8, hy, 30)
        m.box(0, 30, 6.5, 16, 32, 9.5, 'dark_oak_log')
    elif pose == 'hanged':
        _hung(m, lambda s: hanging_neck(s, B, L, beam=False))
        top = (1 + B.ll + B.th + B.h) * 0.8
        m.box(7.5, top - 1, 7.5, 8.5, 30, 8.5, 'ag:rope')
        m.box(0, 30, 7, 16, 32, 9, 'dark_oak_log')
    elif pose == 'chained':
        sub = Model()
        chained_wall(sub, B, L)
        m.elements += shifted(sub, -0.6)
    else:
        slumped(m, B, L)
        m.box(0, 0, 15.5, 16, 24, 16, 'cobblestone')
    return m
