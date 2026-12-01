import sys, os
from PIL import Image
sys.path.insert(0, os.path.dirname(__file__))
import models, corpses
keys = sys.argv[1].split(',') if len(sys.argv) > 1 and sys.argv[1] != 'all' else None
yaw = float(sys.argv[2]) if len(sys.argv) > 2 else -35
ims = []
for s in corpses.CORPSES:
    if keys is None or s['key'] in keys:
        m = models.Model(); s['build'](m); m.finalize(); ims.append(models.render(m, 300, yaw=yaw))
cols = 4
W = Image.new('RGBA', (300 * cols, 300 * ((len(ims) + cols - 1) // cols)), (34, 38, 48, 255))
for k, im in enumerate(ims):
    W.alpha_composite(im, ((k % cols) * 300, (k // cols) * 300))
W.save('/tmp/cbig.png'); print(len(ims))
