"""Makes common/v123 (Minecraft 1.21.2-1.21.3) from common/v124. Run tools/port124.py first."""
import os, re, shutil

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, 'common', 'v124')
OUT = os.path.join(ROOT, 'common', 'v123')

SUBS = [
    # Ingredient.items() was a list.
    (r'\bing\.items\(\)\.map\(', 'ing.items().stream().map('),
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
    print('v123 written')


if __name__ == '__main__':
    main()
