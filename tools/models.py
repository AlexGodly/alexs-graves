"""Small toolkit for building block models in code and rendering preview images of them.

Coordinates are Minecraft model pixels (0-16). A grave faces north: its front is the low-z side.
"""
import json, math, os

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, 'common', 'assets', 'assets', 'alexs_graves')
VANILLA = os.environ.get('VANILLA_TEXTURES', '/tmp/mca/assets/minecraft/textures')

FACES = 'nsewud'
FACE_NAMES = {'n': 'north', 's': 'south', 'e': 'east', 'w': 'west', 'u': 'up', 'd': 'down'}


def tex_id(t):
    if ':' in t:
        ns, p = t.split(':', 1)
        if ns == 'ag':
            return 'alexs_graves:block/' + p
        return t
    return 'minecraft:block/' + t


def tex_file(t):
    ident = tex_id(t)
    ns, p = ident.split(':', 1)
    if ns == 'alexs_graves':
        return os.path.join(ASSETS, 'textures', p + '.png')
    return os.path.join(VANILLA, p + '.png')


def default_uv(f, a, b):
    x1, y1, z1 = a
    x2, y2, z2 = b
    return {
        'n': [16 - x2, 16 - y2, 16 - x1, 16 - y1],
        's': [x1, 16 - y2, x2, 16 - y1],
        'e': [16 - z2, 16 - y2, 16 - z1, 16 - y1],
        'w': [z1, 16 - y2, z2, 16 - y1],
        'u': [x1, z1, x2, z2],
        'd': [x1, 16 - z2, x2, 16 - z1],
    }[f]


def fit_uv(uv):
    """Keep auto UVs inside 0..16 by shifting (or squashing when the face is wider than 16)."""
    out = list(uv)
    for i in (0, 1):
        lo, hi = min(out[i], out[i + 2]), max(out[i], out[i + 2])
        if hi - lo > 16:
            out[i], out[i + 2] = 0, 16
            continue
        shift = 0
        if lo < 0:
            shift = -math.floor(lo / 16) * 16
            if hi + shift > 16:
                shift = -lo
        elif hi > 16:
            shift = -math.ceil((hi - 16) / 16) * 16
            if lo + shift < 0:
                shift = 16 - hi
        out[i] += shift
        out[i + 2] += shift
    return [round(v, 3) for v in out]


class Model:
    def __init__(self):
        self.elements = []
        self.particle = None

    # ---- building blocks -------------------------------------------------
    def box(self, x1, y1, z1, x2, y2, z2, tex, faces=FACES, rot=None, uv=None, shade=True):
        a = (min(x1, x2), min(y1, y2), min(z1, z2))
        b = (max(x1, x2), max(y1, y2), max(z1, z2))
        if uv is None:
            # Longer than a block: split at block borders so the texture repeats like real blocks instead of squashing.
            for ax, (lo, hi) in enumerate(zip(a, b)):
                if hi - lo > 16.001:
                    cuts = [lo] + [c for c in range(int(math.floor(lo / 16)) * 16 + 16, int(math.ceil(hi)), 16) if lo < c < hi] + [hi]
                    low_face, high_face = 'wdn'[ax], 'eus'[ax]
                    last = None
                    for i in range(len(cuts) - 1):
                        na, nb = list(a), list(b)
                        na[ax], nb[ax] = cuts[i], cuts[i + 1]
                        fs = ''.join(f for f in faces if not ((f == low_face and i > 0) or (f == high_face and i < len(cuts) - 2)))
                        last = self.box(*na, *nb, tex, faces=fs, rot=rot, uv=None, shade=shade)
                    return last
        fs = {}
        for f in faces:
            if isinstance(tex, dict):
                t = tex.get(f) or (tex.get('side') if f in 'nsew' else None) or \
                    (tex.get('top') if f == 'u' else None) or (tex.get('bottom') if f == 'd' else None) or tex.get('all')
                if t is None:
                    continue
            else:
                t = tex
            if isinstance(uv, dict):
                u = uv.get(f) or (uv.get('side') if f in 'nsew' else None) or uv.get('all')
            else:
                u = uv
            u = list(u) if u else fit_uv(default_uv(f, a, b))
            fs[f] = (t, u)
        el = {'from': a, 'to': b, 'faces': fs, 'shade': shade}
        if rot:
            axis, angle = rot[0], rot[1]
            origin = rot[2] if len(rot) > 2 else tuple((a[i] + b[i]) / 2 for i in range(3))
            el['rot'] = (axis, angle, origin)
        self.elements.append(el)
        if self.particle is None and not isinstance(tex, dict):
            self.particle = tex
        return el

    def plane_x(self, x1, y1, x2, y2, z, tex, uv=None, rot=None, back=True):
        """A flat picture facing north/south at depth z."""
        return self.box(x1, y1, z, x2, y2, z, tex, faces='ns' if back else 'n', uv=uv, rot=rot)

    def plane_z(self, z1, y1, z2, y2, x, tex, uv=None, rot=None):
        return self.box(x, y1, z1, x, y2, z2, tex, faces='ew', uv=uv, rot=rot)

    def flat(self, x1, z1, x2, z2, y, tex, uv=None, rot=None):
        """A flat decal lying on the ground (or any height)."""
        return self.box(x1, y, z1, x2, y, z2, tex, faces='u', uv=uv, rot=rot)

    def cross(self, cx, y, cz, w, h, tex, uv=None):
        """Two crossed planes like a plant."""
        self.box(cx - w / 2, y, cz, cx + w / 2, y + h, cz, tex, faces='ns', uv=uv, rot=('y', 45, (cx, y, cz)))
        self.box(cx - w / 2, y, cz, cx + w / 2, y + h, cz, tex, faces='ns', uv=uv, rot=('y', -45, (cx, y, cz)))

    def finalize(self):
        """Lift flat decals (carvings, blood, moss) 0.05px off the surface behind them so they never flicker."""
        axis_of = {'n': (2, -1), 's': (2, 1), 'w': (0, -1), 'e': (0, 1), 'd': (1, -1), 'u': (1, 1)}
        solids = [e for e in self.elements if all(abs(e['from'][i] - e['to'][i]) > 1e-6 for i in range(3))]
        layers = {}
        for el in self.elements:
            if len(el['faces']) != 1:
                continue
            f = next(iter(el['faces']))
            ax, sign = axis_of[f]
            if abs(el['from'][ax] - el['to'][ax]) > 1e-6:
                continue
            v = el['from'][ax]
            best = None
            for so in solids:
                if so.get('rot') != el.get('rot'):
                    continue
                face = so['from'][ax] if sign < 0 else so['to'][ax]
                d = (face - v) * (-sign)  # how far the decal already sits in front of that face
                if -1e-6 <= d < 0.05:
                    best = face
            if best is not None:
                layer_key = (ax, sign, round(best, 3), el.get('rot'))
                layers[layer_key] = layers.get(layer_key, 0) + 1
                nv = best + 0.05 * layers[layer_key] * sign
                a, b = list(el['from']), list(el['to'])
                a[ax] = b[ax] = nv
                el['from'], el['to'] = tuple(a), tuple(b)
        return self

    def scaled(self, k):
        """A copy scaled around the bottom centre (8, 0, 8), shrunk if needed to stay inside the model limits."""
        b = self.bounds()
        limit = k
        for v, c in ((b[0], 8), (b[2], 8)):
            if v < c and k * (v - c) + c < -16:
                limit = min(limit, (c + 16) / (c - v))
        for v, c in ((b[3], 8), (b[5], 8)):
            if v > c and k * (v - c) + c > 32:
                limit = min(limit, (32 - c) / (v - c))
        if b[4] * k > 32:
            limit = min(limit, 32 / b[4])
        k = limit
        out = Model()
        out.particle = self.particle
        cl = lambda v: max(-16.0, min(32.0, v))
        f = lambda p: (cl(8 + (p[0] - 8) * k), cl(p[1] * k), cl(8 + (p[2] - 8) * k))
        for el in self.elements:
            e = dict(el)
            e['from'], e['to'] = f(el['from']), f(el['to'])
            if 'rot' in el:
                e['rot'] = (el['rot'][0], el['rot'][1], f(el['rot'][2]))
            out.elements.append(e)
        return out

    # ---- export ----------------------------------------------------------
    def to_json(self):
        texmap, out = {}, []
        def var(t):
            i = tex_id(t)
            if i not in texmap:
                texmap[i] = 't%d' % len(texmap)
            return '#' + texmap[i]
        for el in self.elements:
            e = {'from': [round(v, 3) for v in el['from']], 'to': [round(v, 3) for v in el['to']]}
            if 'rot' in el:
                axis, angle, origin = el['rot']
                e['rotation'] = {'angle': angle, 'axis': axis, 'origin': [round(v, 3) for v in origin]}
            if not el['shade']:
                e['shade'] = False
            e['faces'] = {FACE_NAMES[f]: {'uv': u, 'texture': var(t)} for f, (t, u) in el['faces'].items()}
            out.append(e)
        textures = {v: k for k, v in texmap.items()}
        textures['particle'] = tex_id(self.particle) if self.particle else next(iter(texmap))
        return {
            'parent': 'minecraft:block/block',
            'render_type': 'minecraft:cutout',
            'textures': textures,
            'elements': out,
        }

    # ---- geometry helpers --------------------------------------------------
    def corners(self, el):
        a, b = el['from'], el['to']
        pts = [(x, y, z) for x in (a[0], b[0]) for y in (a[1], b[1]) for z in (a[2], b[2])]
        if 'rot' in el:
            pts = [rotate(p, el['rot']) for p in pts]
        return pts

    def bounds(self):
        xs, ys, zs = [], [], []
        for el in self.elements:
            for p in self.corners(el):
                xs.append(p[0]); ys.append(p[1]); zs.append(p[2])
        return (min(xs), min(ys), min(zs), max(xs), max(ys), max(zs))

    def top_at(self, x1, z1, x2, z2):
        """Highest solid point over a ground rectangle (flat decals count as 0 height)."""
        top = 0
        for el in self.elements:
            pts = self.corners(el)
            ex1, ex2 = min(p[0] for p in pts), max(p[0] for p in pts)
            ez1, ez2 = min(p[2] for p in pts), max(p[2] for p in pts)
            if ex2 <= x1 or ex1 >= x2 or ez2 <= z1 or ez1 >= z2:
                continue
            if set(el['faces']) == {'u'}:
                continue
            top = max(top, max(p[1] for p in pts))
        return top


def rotate(p, rot):
    axis, angle, o = rot
    r = math.radians(angle)
    c, s = math.cos(r), math.sin(r)
    x, y, z = p[0] - o[0], p[1] - o[1], p[2] - o[2]
    if axis == 'x':
        y, z = y * c - z * s, y * s + z * c
    elif axis == 'y':
        x, z = x * c + z * s, -x * s + z * c
    else:
        x, y = x * c - y * s, x * s + y * c
    return (x + o[0], y + o[1], z + o[2])


# ---------------------------------------------------------------------------
# Preview renderer: draws every texel as a small quad, far to near.
_TEX = {}


def _load(t):
    if t not in _TEX:
        from PIL import Image
        im = Image.open(tex_file(t)).convert('RGBA')
        w = im.width
        im = im.crop((0, 0, w, w))  # first frame of animated textures
        _TEX[t] = im
    return _TEX[t]


def face_point(f, a, b, s, t):
    x1, y1, z1 = a
    x2, y2, z2 = b
    dx, dy, dz = x2 - x1, y2 - y1, z2 - z1
    if f == 'n': return (x2 - s * dx, y2 - t * dy, z1)
    if f == 's': return (x1 + s * dx, y2 - t * dy, z2)
    if f == 'e': return (x2, y2 - t * dy, z2 - s * dz)
    if f == 'w': return (x1, y2 - t * dy, z1 + s * dz)
    if f == 'u': return (x1 + s * dx, y2, z1 + t * dz)
    return (x1 + s * dx, y1, z2 - t * dz)


NORMALS = {'n': (0, 0, -1), 's': (0, 0, 1), 'e': (1, 0, 0), 'w': (-1, 0, 0), 'u': (0, 1, 0), 'd': (0, -1, 0)}


def render(model, size=256, yaw=-35, pitch=28, bg=(0, 0, 0, 0), ground=True):
    from PIL import Image, ImageDraw
    yr, pr = math.radians(yaw), math.radians(pitch)

    def view(p):
        x, y, z = p[0] - 8, p[1] - 8, p[2] - 8
        x, z = x * math.cos(yr) - z * math.sin(yr), x * math.sin(yr) + z * math.cos(yr)
        y, z = y * math.cos(pr) + z * math.sin(pr), -y * math.sin(pr) + z * math.cos(pr)
        return -x, y, z  # screen x right, y up, z depth (bigger = farther); east is on the left when looking south

    quads = []
    elements = list(model.elements)
    if ground:
        elements = [{'from': (-4, -0.01, -4), 'to': (20, -0.01, 20),
                     'faces': {'u': ('ag:_ground', [0, 0, 16, 16])}, 'shade': True}] + elements
    for el in elements:
        a, b = el['from'], el['to']
        flat_axis = [i for i in range(3) if abs(a[i] - b[i]) < 1e-6]
        for f, (t, uv) in el['faces'].items():
            if t == 'ag:_ground':
                c = [view(face_point('u', a, b, s, tt)) for s, tt in ((0, 0), (1, 0), (1, 1), (0, 1))]
                quads.append((sum(q[2] for q in c) / 4 + 50, c, (88, 120, 70, 255)))
                continue
            n = NORMALS[f]
            if 'rot' in el:
                o = el['rot'][2]
                n = rotate((n[0] + o[0], n[1] + o[1], n[2] + o[2]), el['rot'])
                n = (n[0] - o[0], n[1] - o[1], n[2] - o[2])
            vn = view((n[0] + 8, n[1] + 8, n[2] + 8))
            if vn[2] > 0 and not flat_axis:
                continue  # facing away
            light = 0.55 + 0.45 * max(0, n[1]) + 0.25 * abs(n[2]) + 0.1 * abs(n[0]) - 0.15 * max(0, -n[1])
            if not el.get('shade', True):
                light = 1.0
            light = min(1.0, light)
            im = _load(t)
            px = im.width / 16.0
            u1, v1, u2, v2 = uv
            nu = max(1, int(round(abs(u2 - u1) * px)))
            nv = max(1, int(round(abs(v2 - v1) * px)))
            for i in range(nu):
                for j in range(nv):
                    uu = u1 + (u2 - u1) * (i + 0.5) / nu
                    vv = v1 + (v2 - v1) * (j + 0.5) / nv
                    col = im.getpixel((min(im.width - 1, int(uu * px)), min(im.height - 1, int(vv * px))))
                    if col[3] < 100:
                        continue
                    pts = []
                    for s, tt in ((i / nu, j / nv), ((i + 1) / nu, j / nv), ((i + 1) / nu, (j + 1) / nv), (i / nu, (j + 1) / nv)):
                        p = face_point(f, a, b, s, tt)
                        if 'rot' in el:
                            p = rotate(p, el['rot'])
                        pts.append(view(p))
                    d = sum(q[2] for q in pts) / 4 - (0.6 if flat_axis else 0)
                    c = (int(col[0] * light), int(col[1] * light), int(col[2] * light), 255)
                    quads.append((d, pts, c))
    quads.sort(key=lambda q: -q[0])
    img = Image.new('RGBA', (size * 2, size * 2), bg)
    dr = ImageDraw.Draw(img)
    sc = size * 2 / 34.0
    for d, pts, c in quads:
        poly = [(size + p[0] * sc, size * 1.25 - p[1] * sc) for p in pts]
        dr.polygon(poly, fill=c, outline=c)
    return img.resize((size, size), Image.LANCZOS)


# ---------------------------------------------------------------------------
# 3D look: flat pictures (plants, chains, cobwebs, carvings) become thin pixel blocks so they look solid from every side.
DECALS = ('engrave', 'crack', 'blood_drip', 'eyes', 'black_concrete')


def _pixels(t):
    """Alpha grid of a texture (first frame), or None for animated textures and missing files."""
    from PIL import Image
    try:
        im = Image.open(tex_file(t)).convert('RGBA')
    except Exception:
        return None
    n = im.width
    frames = [[[im.getpixel((x, f * n + y))[3] > 100 for x in range(n)] for y in range(n)] for f in range(max(1, im.height // n))]
    if any(fr != frames[0] for fr in frames[1:]):
        return None  # animated with a changing outline (fire, kelp): keep it flat
    return n, frames[0]


def extrude_model(model, depth=0.5, decal_depth=0.2):
    """Returns a copy of the model with every upright flat picture turned into pixel strips with thickness.
    Flat things lying on the ground (blood pools) stay flat."""
    out = Model()
    out.particle = model.particle
    changed = False
    for el in model.elements:
        a, b = el['from'], el['to']
        flat_axis = [i for i in range(3) if abs(a[i] - b[i]) < 1e-6]
        faces = el['faces']
        if len(flat_axis) != 1 or flat_axis[0] == 1:
            out.elements.append(el)
            continue
        ax = flat_axis[0]  # 2: picture facing north/south, 0: facing east/west
        front = ('n', 's') if ax == 2 else ('w', 'e')
        f0 = front[0] if front[0] in faces else front[1] if front[1] in faces else None
        if f0 is None:
            out.elements.append(el)
            continue
        t, uv = faces[f0]
        px = _pixels(t)
        if px is None:
            out.elements.append(el)
            rot = el.get('rot')
            if ax == 2 and rot and rot[0] == 'y' and rot[1] == 45:
                # animated plant or flame drawn as an X: add a + so it looks full from every side
                cx, cz = rot[2][0], rot[2][2]
                hw = (b[0] - a[0]) / 2
                out.elements.append({'from': (cx - hw, a[1], cz), 'to': (cx + hw, b[1], cz), 'faces': {'n': faces[f0], 's': faces[f0]},
                                     'shade': el.get('shade', True)})
                out.elements.append({'from': (cx, a[1], cz - hw), 'to': (cx, b[1], cz + hw), 'faces': {'e': faces[f0], 'w': faces[f0]},
                                     'shade': el.get('shade', True)})
                changed = True
            continue
        n, alpha = px
        decal = any(d in tex_id(t) for d in DECALS)
        if decal:
            sign = -1 if f0 in ('n', 'w') else 1   # raise it out of the surface it sits on
            lo, hi = (a[ax] + sign * decal_depth, a[ax]) if sign < 0 else (a[ax], a[ax] + decal_depth)
        else:
            lo, hi = a[ax] - depth / 2, a[ax] + depth / 2
        u1, v1, u2, v2 = uv
        k = n / 16.0
        # the horizontal coordinate along the picture: x for north/south pictures, z for east/west ones
        h = 0 if ax == 2 else 2
        c1, c2 = a[h], b[h]
        # which end of the picture u1 sits at, as seen on face f0 (north and east faces run backwards)
        rev = f0 in ('n', 'e')

        def pos(u):
            s = (u - u1) / (u2 - u1) if u2 != u1 else 0
            return c2 - s * (c2 - c1) if rev else c1 + s * (c2 - c1)

        def ypos(v):
            s = (v - v1) / (v2 - v1) if v2 != v1 else 0
            return b[1] - s * (b[1] - a[1])

        umin, umax = min(u1, u2), max(u1, u2)
        vmin, vmax = min(v1, v2), max(v1, v2)
        for ty in range(int(vmin * k), int(math.ceil(vmax * k))):
            va, vb = max(vmin, ty / k), min(vmax, (ty + 1) / k)
            if vb - va < 1e-4:
                continue
            tx = int(umin * k)
            while tx < int(math.ceil(umax * k)):
                if not (0 <= ty < n and 0 <= tx < n and alpha[ty][tx]):
                    tx += 1
                    continue
                start = tx
                while tx < int(math.ceil(umax * k)) and 0 <= tx < n and alpha[ty][tx]:
                    tx += 1
                ua, ub = max(umin, start / k), min(umax, tx / k)
                p1, p2 = sorted((pos(ua), pos(ub)))
                q1, q2 = sorted((ypos(va), ypos(vb)))
                if p2 - p1 < 1e-4 or q2 - q1 < 1e-4:
                    continue
                # face pictures: front shows the strip, back the same pixels, edges a one-pixel sliver
                uvf = [ua, va, ub, vb]
                uvb = [ub, va, ua, vb]
                edge_lo = [ua, va, min(ua + 1 / k, ub), vb]
                edge_hi = [max(ub - 1 / k, ua), va, ub, vb]
                strip = [ua, va, ub, min(va + 1 / k, vb)]
                fs = {}
                pair = ('n', 's') if ax == 2 else ('w', 'e')
                other = pair[1] if f0 == pair[0] else pair[0]
                fs[f0] = (t, uvf)                       # the side the picture was made to be seen from
                if not decal:
                    fs[other] = (t, uvb)                # the back shows the same pixels in the same places
                if ax == 2:
                    box_a, box_b = (p1, q1, lo), (p2, q2, hi)
                    fs['w'] = (t, edge_hi if rev else edge_lo)
                    fs['e'] = (t, edge_lo if rev else edge_hi)
                else:
                    box_a, box_b = (lo, q1, p1), (hi, q2, p2)
                    fs['n'] = (t, edge_hi if rev else edge_lo)
                    fs['s'] = (t, edge_lo if rev else edge_hi)
                fs['u'] = (t, strip)
                fs['d'] = (t, strip)
                new = {'from': box_a, 'to': box_b, 'faces': {f: (tt, [round(v, 4) for v in u]) for f, (tt, u) in fs.items()},
                       'shade': el.get('shade', True)}
                if 'rot' in el:
                    new['rot'] = el['rot']
                out.elements.append(new)
                changed = True
    return out, changed


# ---------------------------------------------------------------------------
# Flicker: two faces in the same spot, facing the same way, fight over which one is drawn.
_FACE_AXIS = {'u': (1, True), 'd': (1, False), 'n': (2, False), 's': (2, True), 'w': (0, False), 'e': (0, True)}


def fix_flicker(model, eps=0.012):
    """Moves one of every pair of overlapping, same-facing faces outward by a tiny step (inward if it would leave the
    allowed space). Returns how many faces were moved."""
    moved = 0
    for _ in range(6):
        changed = 0
        planes = {}
        for idx, el in enumerate(model.elements):
            rot = repr(el.get('rot'))
            for f in el['faces']:
                ax, hi = _FACE_AXIS[f]
                p = round((el['to'] if hi else el['from'])[ax], 3)
                planes.setdefault((rot, f, p), []).append(idx)
        for (rot, f, p), idxs in planes.items():
            if len(idxs) < 2:
                continue
            ax, hi = _FACE_AXIS[f]
            others = [k for k in range(3) if k != ax]
            for j_pos in range(1, len(idxs)):
                b = model.elements[idxs[j_pos]]
                for i_pos in range(j_pos):
                    a = model.elements[idxs[i_pos]]
                    ov = 1.0
                    for k in others:
                        ov *= max(0.0, min(a['to'][k], b['to'][k]) - max(a['from'][k], b['from'][k]))
                    if ov <= 0.01:
                        continue
                    fr, to = list(b['from']), list(b['to'])
                    flat = abs(fr[ax] - to[ax]) < 1e-6
                    step = eps * (1 + moved % 3)
                    out = step if hi else -step
                    if flat:
                        if -16 <= fr[ax] + out <= 32:
                            fr[ax] += out
                            to[ax] += out
                        else:
                            fr[ax] -= out
                            to[ax] -= out
                    else:
                        c = to if hi else fr
                        if -16 <= c[ax] + out <= 32:
                            c[ax] += out
                        else:
                            c[ax] -= out
                    b['from'], b['to'] = tuple(fr), tuple(to)
                    moved += 1
                    changed += 1
                    break
        if not changed:
            break
    return moved
