import sys, os
from PIL import Image
sys.path.insert(0, os.path.dirname(__file__))
import models, coffins
keys = sys.argv[1].split(',') if sys.argv[1] != 'all' else None
ims = []
for s in coffins.COFFINS:
    if keys is None or s['key'] in keys:
        for o in (False, True):
            m = models.Model(); s['build'](m, o); m.finalize(); ims.append(models.render(m, 260))
cols = 6
W = Image.new('RGBA', (260 * cols, 260 * ((len(ims) + cols - 1) // cols)), (34, 38, 48, 255))
for k, im in enumerate(ims):
    W.alpha_composite(im, ((k % cols) * 260, (k // cols) * 260))
W.save('/tmp/fbig.png'); print(len(ims))
