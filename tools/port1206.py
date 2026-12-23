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
    # ResourceLocation had constructors.
    (r'\b(?:net\.minecraft\.resources\.)?ResourceLocation\.fromNamespaceAndPath\(', 'new net.minecraft.resources.ResourceLocation('),
    (r'\b(?:net\.minecraft\.resources\.)?ResourceLocation\.(?:withDefaultNamespace|parse)\(', 'new net.minecraft.resources.ResourceLocation('),
    # Model colours were four floats.
    (r'\b(\w+)\.renderToBuffer\(ps, ', r'ModelTint.render(\1, ps, '),
    # Vertices were written field by field and ended explicitly.
    (r'vc\.addVertex\(pose, ', 'vc.vertex(pose.pose(), '),
    (r'\.setColor\(', '.color('),
    (r'\.setUv\(', '.uv('),
    (r'\.setOverlay\(', '.overlayCoords('),
    (r'\.setLight\(', '.uv2('),
    (r'\.setNormal\(pose, ([^;]*)\);', r'.normal(pose, \1).endVertex();'),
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
    for f in os.listdir(os.path.join(ROOT, 'tools', 'shim1206')):
        shutil.copy(os.path.join(ROOT, 'tools', 'shim1206', f), os.path.join(OUT, 'com', 'alexgodly', 'graves', 'client', f))
    # Respawning went through Player before 1.21.
    shutil.copy(os.path.join(ROOT, 'common', 'v120', 'com', 'alexgodly', 'graves', 'mixin', 'ServerPlayerMixin.java'),
                os.path.join(OUT, 'com', 'alexgodly', 'graves', 'mixin', 'ServerPlayerMixin.java'))
    print('v1206 written')


if __name__ == '__main__':
    main()
