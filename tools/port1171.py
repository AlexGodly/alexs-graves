"""Makes common/v1171 (Minecraft 1.17.1) from common/v1182. Run tools/port1182.py first."""
import os, re, shutil

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, 'common', 'v1182')
OUT = os.path.join(ROOT, 'common', 'v1171')

SUBS = [
    # Tags were looked up by name from the loaded tag collection.
    (r'import net\.minecraft\.tags\.TagKey;\n', ''),
    (r'private static final TagKey<Block> ORES = TagKey\.create\([^;]*\);',
     'private static final ResourceLocation ORES = new ResourceLocation("c", "ores");'),
    (r's\.is\(ORES\)',
     '(net.minecraft.tags.SerializationTags.getInstance().getOrEmpty(net.minecraft.core.Registry.BLOCK_REGISTRY).getTag(ORES) instanceof net.minecraft.tags.Tag<Block> ores && s.is(ores))'),
]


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
            with open(dst, 'w') as fh:
                fh.write(text)
    print('v1171 written')


if __name__ == '__main__':
    main()
