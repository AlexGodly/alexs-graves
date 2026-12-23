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


def standing(m, B, L):
    """Standing upright, head hanging forward, arms limp at the sides."""
    x1, x2 = 8 - B.tw / 2, 8 + B.tw / 2
    z1 = 8 - B.td / 2
    leg(m, (8 - B.lw, 0, z1), (8, B.ll, z1 + B.lw), L, 'y', True)
    leg(m, (8, 0, z1), (8 + B.lw, B.ll, z1 + B.lw), L, 'y', True)
    yt = B.ll
    m.box(x1, yt, z1, x2, yt + B.th, z1 + B.td, L.torso)
    top = yt + B.th
    head(m, 8 - B.h / 2, top, z1 - (B.h - B.td) / 2, L, rot=('x', 22.5, (8, top, 8)))
    arm(m, (x1 - B.aw, top - B.al, z1), (x1, top, z1 + B.aw), L, 'y', True)
    arm(m, (x2, top - B.al, z1), (x2 + B.aw, top, z1 + B.aw), L, 'y', True)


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


# ================================================================ PRISONERS (fresh, rotting and skeleton; sitting and hanging)
@corpse('prisoner_corpse', 'Prisoner Corpse', 'horror', C('iron_bars', 'leather'))
def _(m):
    sitting(m, GAUNT, PRISONER, knees_up=True)


@corpse('hanging_prisoner', 'Hanging Prisoner', 'horror', C('chain', 'leather'))
def _(m):
    hanging_wrists(m, GAUNT, PRISONER)


@corpse('rotting_prisoner', 'Rotting Prisoner', 'horror', C('iron_bars', 'rotten_flesh'), gore=1, flies=True)
def _(m):
    sitting(m, GAUNT, PR_ROT, knees_up=True, slump=-22.5)


@corpse('rotting_hanging_prisoner', 'Rotting Hanging Prisoner', 'horror', C('chain', 'rotten_flesh'), gore=1, flies=True)
def _(m):
    hanging_wrists(m, GAUNT, PR_ROT)


@corpse('prisoner_skeleton', 'Prisoner Skeleton', 'spooky', C('iron_bars', 'bone'))
def _(m):
    bones(m, GAUNT, 'sitting')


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


@corpse('rotting_slumped_prisoner', 'Rotting Slumped Prisoner', 'horror', C('cobblestone', 'rotten_flesh'), gore=1, flies=True)
def _(m):
    slumped(m, GAUNT, PR_ROT)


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
    elif pose == 'standing':
        _hung(m, lambda s: standing(s, B, L), k=0.9)
    else:
        slumped(m, B, L)
    return m


# ================================================================ monsters and dungeon horrors
VAMPIRE = Look('face8_vampire', 8, 'skin_vampire', 'cloth_vampire', sleeve='cloth_vampire', sleeve_frac=0.85,
               pants='pants_black', pants_frac=0.75, shoes='shoes')
WEREWOLF = Look('face8_wolf', 8, 'fur', 'rags', sleeve='fur', sleeve_frac=0, pants='rags', pants_frac=0.5, shoes='fur')
WITCH = Look('face8_witch', 8, 'skin_witch', 'cloth_witch', sleeve='cloth_witch', sleeve_frac=0.9,
             pants='cloth_witch', pants_frac=0.9, shoes='pants_black')
WARLOCK = Look('face8_warlock', 8, 'skin_warlock', 'cloth_warlock', sleeve='cloth_warlock', sleeve_frac=0.9,
               pants='cloth_warlock', pants_frac=0.95, shoes='pants_black')
FLAYED = Look('face8_flayed', 8, 'skin_flayed', 'skin_flayed', sleeve_frac=0, pants='skin_flayed', pants_frac=0, shoes='skin_flayed')
HOLLOW = Look('face8_hollow', 8, 'skin_hollow', 'rags', sleeve='rags', sleeve_frac=0.5, pants='rags', pants_frac=0.8, shoes='skin_hollow')
SEWN = Look('face8_rot', 8, 'stitches', 'stitches', sleeve='skin_pale', sleeve_frac=0.5, pants='skin_rot', pants_frac=0.6, shoes='skin_tan')


def _heads(m, tex):
    return [el for el in m.elements if any(t == 'ag:' + tex for t, _ in el['faces'].values())]


def wolfify(m, how='n'):
    """Turns the face8_wolf heads in m into wolf heads: a snout and pointed ears, turned with the head."""
    for el in _heads(m, 'face8_wolf'):
        (x, y, z), (bx, by, bz), rot = el['from'], el['to'], el.get('rot')
        if how == 'up':
            m.box(x + 2, by, z + 0.5, x + 6, by + 3.5, z + 4, 'ag:fur_light', rot=rot)
            m.box(x + 3, by + 3.5, z + 0.5, x + 5, by + 3.6, z + 1.5, 'black_wool', faces='u', rot=rot)
            for ex in (x + 0.5, bx - 2.5):
                m.box(ex, y + 3, bz, ex + 2, y + 4.5, bz + 2.5, 'ag:fur', rot=rot)
        elif how == 'down':
            for ex in (x + 0.5, bx - 2.5):
                m.box(ex, by - 4.5, bz, ex + 2, by - 3, bz + 2.5, 'ag:fur', rot=rot)
        else:
            m.box(x + 2, y + 0.5, z - 3.5, x + 6, y + 3.5, z, 'ag:fur_light', rot=rot)
            m.box(x + 3, y + 2.5, z - 3.6, x + 5, y + 3.5, z - 3.5, 'black_wool', faces='n', rot=rot)
            m.box(x + 2.3, y + 0.5, z - 3.6, x + 5.7, y + 1.2, z - 3.5, 'ag:bone', faces='n', rot=rot)
            for ex in (x + 0.5, bx - 2.5):
                m.box(ex, by, z + 3, ex + 2, by + 2.5, z + 4.5, 'ag:fur', rot=rot)


def witch_hat(m, x, y, z, flat=False):
    """A pointy witch hat; flat=True lies it on the ground beside a body."""
    if flat:
        m.box(x, y, z, x + 11, y + 1, z + 11, 'ag:witch_hat')
        m.box(x + 2.5, y + 1, z + 2.5, x + 8.5, y + 3.5, z + 8.5, 'ag:witch_hat')
        m.box(x + 2.5, y + 1, z + 2.5, x + 8.5, y + 1.8, z + 8.5, 'ag:cloth_purple')
        m.box(x + 5, y + 2, z + 8.5, x + 7.5, y + 4.5, z + 12, 'ag:witch_hat', rot=('y', 22.5, (x + 6, y + 2, z + 8.5)))
        return
    m.box(x - 1.5, y, z - 1.5, x + 9.5, y + 1, z + 9.5, 'ag:witch_hat')
    m.box(x + 1, y + 1, z + 1, x + 7, y + 4, z + 7, 'ag:witch_hat')
    m.box(x + 1, y + 1, z + 1, x + 7, y + 1.8, z + 7, 'ag:cloth_purple')
    m.box(x + 2.5, y + 4, z + 2.5, x + 5.5, y + 6.5, z + 5.5, 'ag:witch_hat', rot=('x', -22.5, (x + 4, y + 4, z + 4)))


def stake(m, x, y, z, h=8):
    m.box(x - 1, y, z - 1, x + 1, y + h, z + 1, 'stripped_oak_log')
    m.box(x - 0.5, y - 1.5, z - 0.5, x + 0.5, y, z + 0.5, 'stripped_oak_log')


def spike(m, x, z, h, tex='iron_block', w=1.5):
    m.box(x - w / 2, 0, z - w / 2, x + w / 2, h - 2, z + w / 2, tex)
    m.box(x - w / 4, h - 2, z - w / 4, x + w / 4, h, z + w / 4, tex)


def guts(m, x, y, z, n=4, seed=1):
    """A coil of guts spilling out at (x, y, z)."""
    for i in range(n):
        dx, dz = ((i * 37 + seed * 11) % 7) - 3, i * 2.2
        m.box(x + dx, y, z + dz, x + dx + 2.5, y + 1.5, z + dz + 2.5, 'ag:guts', rot=('y', (22.5, -22.5, 45, 0)[(i + seed) % 4], (x + dx + 1.25, y, z + dz + 1.25)))


def cape(m, x1, x2, z1, z2, y=0):
    """A cape spread out under a lying body: black outside, red lining."""
    m.box(x1, y, z1, x2, y + 0.5, z2, {'u': 'ag:cape_red', 'side': 'ag:cloth_vampire', 'd': 'ag:cloth_vampire'})
    m.box(x1 - 1, y + 0.5, z2 - 3, x1, y + 6, z2, 'ag:cloth_vampire')
    m.box(x2, y + 0.5, z2 - 3, x2 + 1, y + 6, z2, 'ag:cloth_vampire')


def gibbet(m, y0=4, y1=29):
    """A body-shaped hanging iron cage."""
    for (x, z) in ((3, 3), (12.5, 3), (3, 12.5), (12.5, 12.5)):
        m.box(x, y0, z, x + 0.5, y1, z + 0.5, 'iron_block')
    for y in (y0, (y0 + y1) / 2, y1 - 0.5):
        m.box(3, y, 3, 13, y + 0.5, 3.5, 'iron_block')
        m.box(3, y, 12.5, 13, y + 0.5, 13, 'iron_block')
        m.box(3, y, 3.5, 3.5, y + 0.5, 12.5, 'iron_block')
        m.box(12.5, y, 3.5, 13, y + 0.5, 12.5, 'iron_block')
    m.box(3.5, y0, 3.5, 12.5, y0 + 0.5, 12.5, 'iron_bars', faces='ud')
    m.box(6, y1, 6, 10, y1 + 1, 10, 'iron_block')
    chain(m, 8, 8, y1 + 1, 32)


# ---- vampires
@corpse('staked_vampire', 'Staked Vampire', 'spooky', C('stick', 'red_dye'), gore=1)
def _(m):
    cape(m, 1, 15, -6, 22)
    p = lying(m, PLAYER, VAMPIRE, y=0.5, arms='crossed')
    stake(m, 8, 3, p['zh'] - 3.5, 9)
    m.box(p['x1'] + 1, 4.55, p['zh'] - 6, p['x2'] - 1, 4.55, p['zh'] - 1, 'ag:blood', faces='u', uv=[0, 0, 16, 16])
    blood_pool(m, 0, 4, 16, 20)


@corpse('vampire_in_coffin', 'Vampire in a Coffin', 'spooky', C('dark_oak_planks', 'red_dye'))
def _(m):
    m.box(1, 0, -9, 15, 1, 25, 'dark_oak_planks')
    for (x1, x2) in ((0, 1), (15, 16)):
        m.box(x1, 0, -9, x2, 6, 25, 'dark_oak_planks')
    m.box(1, 0, -10, 15, 6, -9, 'dark_oak_planks')
    m.box(1, 0, 25, 15, 6, 26, 'dark_oak_planks')
    m.box(1, 1, -9, 15, 1.05, 25, 'red_wool', faces='u')
    p = lying(m, PLAYER, VAMPIRE, arms='crossed', y=1)
    stake(m, 8, 4, p['zh'] - 3.5, 8)
    m.box(-2, 0, -12, 1, 14, -10, 'dark_oak_planks', rot=('x', -22.5, (0, 0, -11)))


@corpse('vampire_ashes', 'Vampire Ashes', 'spooky', C('gunpowder', 'red_dye'))
def _(m):
    cape(m, 0, 16, -4, 20)
    m.box(3, 0.5, 4, 13, 2, 16, 'ag:ash')
    m.box(5, 2, 6, 11, 3, 13, 'ag:ash')
    draw_skull(m, 5, 2, 13, size=6)
    stake(m, 11, 1, 4, 8)
    m.flat(-2, -2, 18, 18, 0.03, 'ag:crack', uv=[0, 0, 16, 16])


@corpse('sitting_vampire', 'Sitting Vampire Corpse', 'spooky', C('oak_planks', 'red_dye'), gore=1)
def _(m):
    sitting(m, PLAYER, VAMPIRE, slump=22.5)
    m.box(1.5, 0, 13, 14.5, 16, 15.5, {'n': 'ag:cape_red', 'side': 'ag:cloth_vampire'})
    stake(m, 8, 9, 9.5, 6)
    blood_pool(m, 0, -4, 16, 12)


# ---- werewolves
@corpse('werewolf_corpse', 'Werewolf Corpse', 'horror', C('rabbit_hide', 'iron_sword'), gore=2)
def _(m):
    p = lying(m, PLAYER, WEREWOLF)
    wolfify(m, 'up')
    for (x, z, r) in ((5, p['zt'] + 3, 22.5), (10, p['zt'] + 7, -22.5)):
        m.box(x, 4, z, x + 0.6, 10, z + 0.6, 'iron_block', rot=('x', r, (x, 4, z)))
        m.box(x - 0.6, 9, z - 0.6, x + 1.2, 10.5, z + 1.2, 'white_wool', rot=('x', r, (x, 4, z)))
    m.box(p['x1'] + 0.5, 4, p['zt'] + 1, p['x2'] - 0.5, 4, p['zh'] - 1, 'ag:blood', faces='u', uv=[0, 0, 16, 16])
    blood_pool(m, -2, -2, 18, 18)


@corpse('sitting_werewolf_corpse', 'Sitting Werewolf Corpse', 'horror', C('oak_planks', 'rabbit_hide'), gore=1)
def _(m):
    sitting(m, PLAYER, WEREWOLF, slump=22.5)
    wolfify(m)
    blood_pool(m, 0, -4, 16, 12)


@corpse('chained_werewolf', 'Chained Werewolf', 'horror', C('chain', 'rabbit_hide'), gore=1)
def _(m):
    sub = Model()
    chained_wall(sub, PLAYER, WEREWOLF)
    wolfify(sub)
    m.elements += shifted(sub, -2.6)


@corpse('werewolf_in_trap', 'Werewolf in a Trap', 'horror', C('tripwire_hook', 'rabbit_hide'), gore=2)
def _(m):
    p = lying(m, PLAYER, WEREWOLF, face_up=False)
    wolfify(m, 'down')
    for z in (-8.5, -3.5):
        m.box(1.5, 0, z, 14.5, 0.5, z + 0.5, 'iron_block')
    m.box(1.5, 0, -8.5, 2, 0.5, -3.5, 'iron_block')
    m.box(14, 0, -8.5, 14.5, 0.5, -3.5, 'iron_block')
    for x in range(2, 14, 2):
        m.box(x, 0.5, -6.5, x + 0.5, 3.5, -5.5, 'iron_block', rot=('x', 22.5, (x, 0.5, -6)))
    blood_pool(m, -2, -10, 18, 2)


# ---- witches
@corpse('witch_corpse', 'Witch Corpse', 'spooky', C('glass_bottle', 'purple_dye'))
def _(m):
    p = lying(m, PLAYER, WITCH)
    witch_hat(m, -4, 0, 18, flat=True)
    m.box(13, 0, -10, 14.5, 1.5, 12, 'stripped_oak_log', rot=('y', -22.5, (13.5, 0, 0)))
    m.box(12, 0, -13, 16, 2.5, -9, 'hay_block_side', rot=('y', -22.5, (13.5, 0, 0)))


@corpse('burned_witch', 'Witch Burned at the Stake', 'spooky', C('charcoal', 'purple_dye'))
def _(m):
    m.box(7, 0, 7, 9, 32, 9, 'stripped_oak_log')
    for (x, z, r) in ((1, 2, 22.5), (2, 11, -22.5), (10, 1, 45), (11, 12, 0)):
        m.box(x, 0, z, x + 6, 2, z + 2, 'oak_log', rot=('y', r, (x + 3, 0, z + 1)))
    m.box(2, 0, 2, 14, 0.5, 14, 'coal_block')
    sub = Model()
    hanging_wrists(sub, PLAYER, BURNT, feet=0, beam=False)
    sub2 = Model()
    sub2.elements = [e for e in sub.elements if 'shackle' not in str(e['faces'])]
    for el in sub2.scaled(0.8).elements:
        el['from'] = (el['from'][0], el['from'][1] + 2, el['from'][2] - 1.5)
        el['to'] = (el['to'][0], el['to'][1] + 2, el['to'][2] - 1.5)
        if 'rot' in el:
            ax, ang, o = el['rot']
            el['rot'] = (ax, ang, (o[0], o[1] + 2, o[2] - 1.5))
        m.elements.append(el)
    m.box(4, 12, 5, 12, 13, 7, 'ag:rope')
    m.box(4, 6, 5, 12, 7, 7, 'ag:rope')


@corpse('witch_by_cauldron', 'Witch by a Cauldron', 'spooky', C('cauldron', 'purple_dye'))
def _(m):
    sitting(m, PLAYER, WITCH, slump=22.5)
    witch_hat(m, -3, 0, 0, flat=True)
    m.box(10, 0, -6, 18, 7, 2, {'side': 'cauldron_side', 'u': 'cauldron_top', 'd': 'cauldron_side'})
    m.box(11, 6, -5, 17, 6.5, 1, 'ag:guts', faces='u')


@corpse('hanged_witch', 'Hanged Witch', 'spooky', C('lead', 'purple_dye'))
def _(m):
    def build(s):
        hanging_neck(s, PLAYER, WITCH, beam=False)
        h = _heads(s, 'face8_witch')[0]
        witch_hat(s, h['from'][0], h['to'][1], h['from'][2])
    _hung(m, build, 0.75)
    top = (1 + PLAYER.ll + PLAYER.th + PLAYER.h) * 0.75
    m.box(7.5, top + 2, 7.5, 8.5, 30, 8.5, 'ag:rope')
    m.box(0, 30, 7, 16, 32, 9, 'dark_oak_log')


# ---- warlocks
@corpse('warlock_corpse', 'Warlock Corpse', 'spooky', C('amethyst_shard', 'book'), light=4)
def _(m):
    m.flat(-8, -8, 24, 24, 0.03, 'ag:rune_circle', uv=[0, 0, 16, 16])
    lying(m, PLAYER, WARLOCK, y=0.05)
    m.box(14, 0, -10, 15.5, 1.5, 18, 'dark_oak_log', rot=('y', -22.5, (14.75, 0, 4)))
    m.box(13, 0, 17, 17, 4, 21, 'amethyst_block', rot=('y', -22.5, (14.75, 0, 4)))
    for (x, z) in ((-6, -6), (21, -6), (-6, 21), (21, 21)):
        m.box(x, 0, z, x + 1.5, 3, z + 1.5, 'white_wool')
        m.box(x + 0.6, 3, z + 0.6, x + 0.9, 4, z + 0.9, 'yellow_wool')


@corpse('sitting_warlock', 'Sitting Warlock Corpse', 'spooky', C('oak_planks', 'amethyst_shard'), light=3)
def _(m):
    sitting(m, PLAYER, WARLOCK, slump=22.5)
    m.box(4, 4, 2, 12, 5.5, 8, {'side': 'ag:cloth_warlock', 'u': 'bookshelf', 'd': 'ag:cloth_warlock'})
    m.flat(-4, -6, 20, 18, 0.03, 'ag:rune_circle', uv=[0, 0, 16, 16])


@corpse('sacrificed_warlock', 'Sacrificed Warlock Skeleton', 'spooky', C('crying_obsidian', 'bone'), light=6)
def _(m):
    m.box(0, 0, -6, 16, 6, 22, {'side': 'polished_blackstone', 'u': 'obsidian', 'd': 'polished_blackstone'})
    m.flat(-8, -8, 24, 24, 0.03, 'ag:rune_circle', uv=[0, 0, 16, 16])
    sk = Model()
    bones(sk, GAUNT, 'lying')
    m.elements += shifted(sk, 6.5)
    m.box(3, 6, 4, 13, 7, 14, 'ag:cloth_warlock')
    m.box(2, 6, -5, 4, 9, -3, 'crying_obsidian')
    m.box(12, 6, -5, 14, 9, -3, 'crying_obsidian')


# ---- dungeon horrors (Mine Cells style)
@corpse('gibbet_prisoner', 'Prisoner in a Gibbet', 'horror', C('iron_bars', 'lead'), flies=True)
def _(m):
    gibbet(m)
    sub = Model()
    hanging_neck(sub, GAUNT, PR_ROT, feet=0, beam=False)
    m.elements += shifted(sub, 4.5)


@corpse('gibbet_skeleton', 'Skeleton in a Gibbet', 'spooky', C('iron_bars', 'skeleton_skull'))
def _(m):
    gibbet(m)
    sk = Model()
    bones(sk, GAUNT, 'hanging')
    sk.elements = [e for e in sk.elements if 'chain' not in str(e['faces']) and 'dark_oak_log' not in str(e['faces'])
                   and 'shackle' not in str(e['faces'])]
    m.elements += shifted(sk, 2.5)


@corpse('impaled_prisoner', 'Impaled Prisoner', 'bloody', C('iron_bars', 'redstone'), gore=2, flies=True)
def _(m):
    spike(m, 8, 8, 30, 'dark_oak_log', 2)
    sub = Model()
    lying(sub, GAUNT, PR_ROT, face_up=False)
    for el in shifted(sub, 15):
        el['rot'] = el.get('rot') or ('x', -22.5, (8, 15, 8))
        m.elements.append(el)
    m.box(7, 4, 7, 9, 15, 9, 'ag:blood_drip', faces='nsew', uv=[0, 0, 16, 16])
    blood_pool(m, 0, 0, 16, 16)


@corpse('prisoner_in_stocks', 'Prisoner in the Stocks', 'horror', C('oak_planks', 'chain'))
def _(m):
    for x in (0, 14):
        m.box(x, 0, 3, x + 2, 14, 5, 'dark_oak_log')
    m.box(-1, 9, 3, 17, 13, 5, 'dark_oak_planks')
    L, B = PR_ROT, GAUNT
    head(m, 5, 8, -1, L, rot=('x', 22.5, (8, 11, 2)))
    for x in (1.5, 12.5):
        m.box(x, 10, 1.5, x + 2, 12, 3, L.skin)
    m.box(5, 7, 5, 11, 10, 14, L.torso, rot=('x', -22.5, (8, 9, 5)))
    for x in (5, 9):
        m.box(x, 0, 12, x + 2, 6, 14, L.skin)
        m.box(x, 0, 12, x + 2, 2, 18, L.pants)
    for x in (2, 12):
        m.box(x, 9, 5, x + 2, 11, 11, L.skin, rot=('x', -22.5, (x, 10, 5)))


@corpse('prisoner_on_rack', 'Prisoner on the Rack', 'bloody', C('oak_planks', 'string'), gore=1)
def _(m):
    m.box(0, 6, -10, 16, 8, 26, 'spruce_planks')
    for (x, z) in ((0, -10), (14, -10), (0, 24), (14, 24)):
        m.box(x, 0, z, x + 2, 6, z + 2, 'spruce_log')
    for z in (-11, 25):
        m.box(-1, 7, z - 1, 17, 10, z + 1, 'oak_log')
    sub = Model()
    p = lying(sub, GAUNT, PRISONER, arms='side')
    m.elements += shifted(sub, 8)
    for x in (5, 9):
        m.box(x, 8.5, -10, x + 1, 9.5, p['z0'], 'ag:rope')
    for x in (4, 11):
        m.box(x, 8.5, p['zh'], x + 1, 9.5, 24, 'ag:rope')
    m.box(5, 8, p['zt'] + 1, 11, 8.05 + GAUNT.td, p['zh'] - 1, 'ag:blood', faces='u', uv=[0, 0, 16, 16])


@corpse('iron_maiden_victim', 'Iron Maiden Victim', 'bloody', C('iron_block', 'iron_bars'), gore=2)
def _(m):
    m.box(1, 0, 10, 15, 30, 16, 'iron_block')
    m.box(1, 0, 4, 2, 30, 10, 'iron_block')
    m.box(14, 0, 4, 15, 30, 10, 'iron_block')
    m.box(1, 29, 4, 15, 30, 10, 'iron_block')
    m.box(-13, 0, 3, 1, 30, 4, 'iron_block', rot=('y', -45, (1, 0, 3.5)))
    for y in range(4, 28, 5):
        for x in (4, 8, 12):
            m.box(x - 0.4, y, 9, x + 0.4, y + 0.8, 10, 'iron_block')
    sub = Model()
    hanging_neck(sub, GAUNT, PR_ROT, feet=0, beam=False)
    for el in shifted(sub, 2):
        el['from'] = (el['from'][0], el['from'][1], el['from'][2] + 0.5)
        el['to'] = (el['to'][0], el['to'][1], el['to'][2] + 0.5)
        if 'rot' in el:
            ax, ang, o = el['rot']
            el['rot'] = (ax, ang, (o[0], o[1], o[2] + 0.5))
        m.elements.append(el)
    m.box(4, 4, 7.5, 12, 22, 7.5, 'ag:blood_drip', faces='n', uv=[0, 0, 16, 16])
    blood_pool(m, -2, -2, 18, 12)


@corpse('meat_hook_corpse', 'Corpse on a Meat Hook', 'bloody', C('tripwire_hook', 'rotten_flesh'), gore=2, flies=True)
def _(m):
    m.box(0, 30, 7, 16, 32, 9, 'dark_oak_log')
    chain(m, 8, 8, 24, 30)
    m.box(7.5, 21, 7, 8.5, 24, 8, 'iron_block')
    m.box(7.5, 21, 8, 8.5, 22, 10, 'iron_block')
    def build(s):
        hanging_neck(s, PLAYER, FLAYED, feet=0, beam=False)
    _hung(m, build, 0.75)
    blood_pool(m, 0, 0, 16, 16)


@corpse('ball_and_chain_prisoner', 'Prisoner with a Ball and Chain', 'horror', C('chain', 'iron_block'))
def _(m):
    sitting(m, GAUNT, PRISONER, knees_up=True)
    m.box(1, 0, -2, 6, 5, 3, 'anvil')
    m.box(5, 0.5, 2, 6, 1.5, 10, 'chain', faces='ud', uv=[0, 0, 3, 16])
    m.box(5.5, 0, 8.5, 8, 1.5, 10.5, 'ag:shackle')


@corpse('heads_on_pikes', 'Heads on Pikes', 'bloody', C('stick', 'zombie_head'), gore=2, flies=True)
def _(m):
    for (x, z, h, look, r) in ((3, 4, 22, PR_ROT, 22.5), (12, 6, 26, PRISONER, -22.5), (7, 13, 18, HOLLOW, 0)):
        m.box(x - 0.5, 0, z - 0.5, x + 0.5, h, z + 0.5, 'dark_oak_log')
        n = look.n
        head(m, x - n / 2, h - 1, z - n / 2, look, rot=('y', r, (x, h, z)) if r else None)
        m.box(x - n / 2 + 0.5, h - 2, z - n / 2 + 0.5, x + n / 2 - 0.5, h - 1, z + n / 2 - 0.5, 'ag:gore')
        m.box(x - 0.6, h - 8, z - n / 2 - 0.05, x + 0.6, h - 2, z - n / 2, 'ag:blood_drip', faces='n', uv=[0, 0, 4, 16])
    blood_pool(m, 0, 0, 16, 16)


# ---- gore and nightmares
@corpse('disemboweled_corpse', 'Disemboweled Corpse', 'bloody', C('redstone', 'porkchop'), gore=2, flies=True)
def _(m):
    p = lying(m, PLAYER, HUNTER)
    m.box(p['x1'] + 1, 4, p['zt'] + 1, p['x2'] - 1, 4.6, p['zh'] - 2, 'ag:gore')
    guts(m, p['x1'] + 2, 4.6, p['zt'] + 1, n=4)
    guts(m, 13, 0, p['zt'] - 2, n=5, seed=3)
    blood_pool(m, -2, -4, 18, 20)


@corpse('crawling_torso', 'Crawling Torso', 'bloody', C('redstone', 'leather_leggings'), gore=2, flies=True)
def _(m):
    L, B = ROTTEN, PLAYER
    m.box(4, 0, 4, 12, 4, 16, L.torso)
    head(m, 4, 0.5, 16, L, rot=('x', -22.5, (8, 0.5, 16)))
    for x in (0, 12):
        arm(m, (x, 0, 14), (x + 4, 4, 26), L, 'z', False, rot=('y', 22.5 if x else -22.5, (x + 2, 0, 14)))
    m.box(4.5, 0, 2.5, 11.5, 3.5, 4, 'ag:gore')
    guts(m, 6, 0, -8, n=5, seed=2)
    m.flat(2, -12, 14, 4, 0.05, 'ag:blood_pool', uv=[0, 0, 16, 16])


@corpse('flayed_corpse', 'Flayed Corpse', 'bloody', C('chain', 'porkchop'), gore=2, flies=True)
def _(m):
    _hung(m, lambda s: hanging_wrists(s, PLAYER, FLAYED, beam=False))
    k, B = 0.8, PLAYER
    hy = (2 + B.ll + B.th - B.aw + B.al) * k
    for x in (8 - B.tw / 2 - B.aw / 2, 8 + B.tw / 2 + B.aw / 2):
        chain(m, 8 + (x - 8) * k, 8, hy, 30)
    m.box(0, 30, 6.5, 16, 32, 9.5, 'dark_oak_log')
    blood_pool(m, 0, 0, 16, 16)


@corpse('cut_in_half_corpse', 'Corpse Cut in Half', 'bloody', C('redstone', 'iron_axe', flesh='porkchop'), gore=2, flies=True)
def _(m):
    p = lying(m, PLAYER, TRAVELER, missing=('right_leg', 'left_leg'))
    m.box(4, 0, p['zt'] - 0.5, 12, 4, p['zt'], 'ag:gore')
    leg(m, (2, 0, -14), (6, 4, -2), TRAVELER, 'z', True)
    leg(m, (6.5, 0, -13), (10.5, 4, -1), TRAVELER, 'z', True)
    m.box(2, 0, -2, 10.5, 4, -1.5, 'ag:gore')
    guts(m, 5, 0, -1, n=2, seed=5)
    blood_pool(m, -2, -8, 18, 10)


@corpse('twisted_corpse', 'Twisted Corpse', 'horror', C('ender_pearl', 'rotten_flesh'), gore=1)
def _(m):
    L, B = HOLLOW, PLAYER
    m.box(4, 0, 2, 12, 4, 14, L.torso, rot=('y', 22.5, (8, 0, 8)))
    head(m, 4, 0, 14, L, 'down', rot=('z', 45, (8, 4, 18)))
    arm(m, (0, 0, 10), (4, 4, 22), L, 'z', False, rot=('y', -45, (2, 0, 10)))
    arm(m, (12, 4, 6), (16, 16, 10), L, 'y', False, rot=('z', -45, (12, 4, 8)))
    leg(m, (4, 0, -10), (8, 4, 2), L, 'z', True, rot=('y', 45, (6, 0, 2)))
    leg(m, (8, 4, -2), (12, 16, 2), L, 'y', False, rot=('x', 45, (10, 4, 2)))
    m.flat(-4, -4, 20, 20, 0.03, 'ag:crack', uv=[0, 0, 16, 16])


@corpse('hollow_eyed_hanged', 'Hollow-Eyed Hanged Corpse', 'horror', C('lead', 'ender_eye'))
def _(m):
    _hung(m, lambda s: hanging_neck(s, PLAYER, HOLLOW, beam=False))
    top = (1 + PLAYER.ll + PLAYER.th + PLAYER.h) * 0.8
    m.box(7.5, top - 1, 7.5, 8.5, 30, 8.5, 'ag:rope')
    m.box(0, 30, 7, 16, 32, 9, 'dark_oak_log')


@corpse('stitched_corpse', 'Stitched Corpse', 'horror', C('string', 'rotten_flesh', flesh='leather'), flies=True)
def _(m):
    m.box(-1, 6, -10, 17, 8, 26, 'iron_block')
    for (x, z) in ((0, -9), (14, -9), (0, 23), (14, 23)):
        m.box(x, 0, z, x + 2, 6, z + 2, 'iron_block')
    sub = Model()
    lying(sub, PLAYER, SEWN)
    m.elements += shifted(sub, 8)
    m.box(-2, 8, 18, 1, 9, 24, 'iron_block')
    m.box(-1.5, 9, 22, 0.5, 9.5, 23, 'iron_bars')


@corpse('bloody_body_pile', 'Pile of Body Parts', 'bloody', C('rotten_flesh', 'redstone', flesh='porkchop'), gore=2, flies=True)
def _(m):
    for (x, z, look, r) in ((2, 2, TRAVELER, 22.5), (9, 6, HUNTER, -45), (5, 11, PR_ROT, 0)):
        head(m, x, 0, z, look, 'up' if look.n == 8 else 'upright', rot=('y', r, (x + 4, 0, z + 4)) if r else None)
    arm(m, (-2, 0, 6), (2, 4, 18), FARMER, 'z', True, rot=('y', 22.5, (0, 0, 12)))
    leg(m, (12, 0, -4), (16, 4, 8), SCHOLAR, 'z', True, rot=('y', -22.5, (14, 0, 2)))
    m.box(4, 4, 6, 12, 5.5, 12, 'ag:gore')
    guts(m, 3, 0, -2, n=3, seed=4)
    blood_pool(m, -4, -4, 20, 20)


def mob_item_model(pose, mob):
    """A block-model figure of a mob corpse, for item icons where the real mob model can't be used (Minecraft 26.x)."""
    if mob in ('skeleton', 'stray', 'wither_skeleton', 'bogged'):
        m = Model()
        tex = 'ag:wither_bone' if mob == 'wither_skeleton' else 'ag:bone'
        skull = 'ag:wither_skull' if mob == 'wither_skeleton' else 'ag:skull8'
        bones(m, PLAYER, 'lying' if pose in ('lying', 'face_down') else 'sitting' if pose in ('sitting', 'slumped') else 'hanging',
              tex=tex, skull=skull)
        return m
    look = {'zombie': P_look('rot', 'cloth_cyan', 'pants_blue'), 'husk': P_look('tan', 'cloth_brown', 'pants_brown'),
            'drowned': DROWNED, 'zombie_villager': P_look('rot', 'cloth_brown', 'cloth_brown', sleeve_frac=0.9)}.get(mob, ROTTEN)
    m = Model()
    B = PLAYER
    if pose == 'lying':
        lying(m, B, look)
    elif pose == 'face_down':
        lying(m, B, look, face_up=False)
    elif pose == 'sitting':
        sitting(m, B, look)
    elif pose == 'hanging':
        _hung(m, lambda s: hanging_wrists(s, B, look, beam=False))
        m.box(0, 30, 6.5, 16, 32, 9.5, 'dark_oak_log')
    elif pose == 'hanged':
        _hung(m, lambda s: hanging_neck(s, B, look, beam=False))
        m.box(0, 30, 7, 16, 32, 9, 'dark_oak_log')
    elif pose == 'chained':
        sub = Model()
        chained_wall(sub, B, look)
        m.elements += shifted(sub, -0.6)
    elif pose == 'standing':
        _hung(m, lambda s: standing(s, B, look), k=0.9)
    else:
        slumped(m, B, look)
    return m
