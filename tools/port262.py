"""Makes common/v262 (Minecraft 26.2) from common/v263. Run tools/port263.py first."""
import os, re, shutil

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, 'common', 'v263')
OUT = os.path.join(ROOT, 'common', 'v262')

SUBS = [
    (r'\.placeItemBackInInventory\(([^;]*?), net\.minecraft\.util\.Prediction\.SERVER_ONLY\);', r'.placeItemBackInInventory(\1);'),
    (r'p\.drop\(out, false, net\.minecraft\.util\.Prediction\.SERVER_ONLY\)', r'p.drop(out, false, false)'),
    (r'PushReaction\.IMMOVEABLE', r'PushReaction.BLOCK'),
    (r'\bps\.rotate\(', r'ps.mulPose('),
    (r'(out\.submitModel\([^;]*?), null, 0\);', r'\1, null, 0, null);'),
]

# Blocks had to say how to rebuild themselves from properties before 26.3.
CODEC = '''
    @Override
    protected com.mojang.serialization.MapCodec<? extends {base}> codec() {{
        return simpleCodec({make});
    }}
'''


def add_codec(text):
    m = re.search(r'public class (\w+) extends (HorizontalDirectionalBlock|BaseEntityBlock)\b[^{]*\{\n', text)
    if not m:
        return text
    name, base = m.group(1), m.group(2)
    make = name + '::new' if name == 'GraveBlock' else 'p -> new %s(p, 0)' % name
    return text[:m.end()] + CODEC.format(base=base, make=make) + text[m.end():]


def main():
    shutil.rmtree(OUT, ignore_errors=True)
    for dp, _, files in os.walk(SRC):
        for f in files:
            src = os.path.join(dp, f)
            dst = os.path.join(OUT, os.path.relpath(src, SRC))
            os.makedirs(os.path.dirname(dst), exist_ok=True)
            text = open(src).read()
            for a, b in SUBS:
                text = re.sub(a, b, text, flags=re.S)
            text = add_codec(text)
            with open(dst, 'w') as fh:
                fh.write(text)
    print('v262 written')


if __name__ == '__main__':
    main()
