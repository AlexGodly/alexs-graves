"""Makes common/v1206 (Minecraft 1.20.5-1.20.6) from common/v121."""
import os, re, shutil

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, 'common', 'v121')
OUT = os.path.join(ROOT, 'common', 'v1206')

SUBS = [
    # Curse of vanishing was a plain check before enchantments became data.
    (r'import net\.minecraft\.world\.item\.enchantment\.EnchantmentEffectComponents;\n', ''),
    (r'EnchantmentHelper\.has\((\w+), EnchantmentEffectComponents\.PREVENT_EQUIPMENT_DROP\)', r'EnchantmentHelper.hasVanishingCurse(\1)'),
    # Crafting recipes looked at the crafting grid itself.
    (r'import net\.minecraft\.world\.item\.crafting\.CraftingInput;', 'import net.minecraft.world.inventory.CraftingContainer;'),
    (r'\bCraftingInput in\b', 'CraftingContainer in'),
    (r'in\.width\(\)', 'in.getWidth()'),
    (r'in\.height\(\)', 'in.getHeight()'),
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
    # Respawning went through Player before 1.21.
    shutil.copy(os.path.join(ROOT, 'common', 'v120', 'com', 'alexgodly', 'graves', 'mixin', 'ServerPlayerMixin.java'),
                os.path.join(OUT, 'com', 'alexgodly', 'graves', 'mixin', 'ServerPlayerMixin.java'))
    print('v1206 written')


if __name__ == '__main__':
    main()
