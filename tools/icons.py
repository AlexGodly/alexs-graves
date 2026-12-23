"""Item icons for the mini corpses: each corpse drawn from the angle that shows it best, zoomed in on the body."""
import math
from PIL import Image, ImageFilter
import models


def icon(model, upright, size=32):
    """A 32x32 picture of the model with a dark outline."""
    yaw, pitch = (155, 58) if not upright else (-25, 12)
    big = models.render(model, size=512, yaw=yaw, pitch=pitch, ground=False)
    bb = big.getbbox()
    if not bb:
        return Image.new('RGBA', (size, size), (0, 0, 0, 0))
    w, h = bb[2] - bb[0], bb[3] - bb[1]
    side = max(w, h)
    sq = Image.new('RGBA', (side, side), (0, 0, 0, 0))
    sq.paste(big.crop(bb), ((side - w) // 2, (side - h) // 2))
    inner = size - 2
    small = sq.resize((inner, inner), Image.LANCZOS)
    # keep pixels crisp: solid or empty, no half-transparent fringe
    px = small.load()
    for y in range(inner):
        for x in range(inner):
            r, g, b, a = px[x, y]
            px[x, y] = (r, g, b, 255) if a > 110 else (0, 0, 0, 0)
    out = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    out.paste(small, (1, 1))
    alpha = out.split()[3]
    edge = alpha.filter(ImageFilter.MaxFilter(3))
    outline = Image.new('RGBA', (size, size), (24, 16, 16, 255))
    res = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    res.paste(outline, (0, 0), edge)
    res.paste(out, (0, 0), out)
    return res
