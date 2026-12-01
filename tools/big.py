import sys, os
from PIL import Image, ImageDraw
sys.path.insert(0, os.path.dirname(__file__))
import models, styles
keys = sys.argv[1].split(',')
yaw = float(sys.argv[2]) if len(sys.argv) > 2 else -35
ims = []
for s in styles.STYLES:
    if s['key'] in keys:
        m = models.Model(); s['build'](m); m.finalize(); ims.append(models.render(m, 400, yaw=yaw))
W = Image.new('RGBA', (400 * min(4, len(ims)), 400 * ((len(ims) + 3) // 4)), (34, 38, 48, 255))
for k, im in enumerate(ims):
    W.alpha_composite(im, ((k % 4) * 400, (k // 4) * 400))
W.save('/tmp/big.png')
