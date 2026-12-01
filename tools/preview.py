import sys, os
from PIL import Image, ImageDraw, ImageFont
sys.path.insert(0, os.path.dirname(__file__))
import models, styles
only = sys.argv[1:] 
out = []
missing=set()
for i, s in enumerate(styles.STYLES):
    if only and s['key'] not in only: continue
    m = models.Model(); s['build'](m); m.finalize()
    for el in m.elements:
        for f,(t,u) in el['faces'].items():
            if not os.path.exists(models.tex_file(t)): missing.add(t)
    if missing: continue
    out.append((i, s, models.render(m, 200)))
print('missing', missing)
cols = 10
W = Image.new('RGBA', (cols*200, ((len(out)+cols-1)//cols)*222), (34, 38, 48, 255))
d = ImageDraw.Draw(W)
try: font = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf', 13)
except: font = None
for k,(i,s,im) in enumerate(out):
    x, y = (k%cols)*200, (k//cols)*222
    W.alpha_composite(im, (x, y))
    d.text((x+6, y+202), f"{i}. {s['name']}", fill=(235,235,235), font=font)
W.save('/tmp/preview.png'); print(len(out))
