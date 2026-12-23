"""Makes common/v1192 (Minecraft 1.19-1.19.2) from common/v1194. Run tools/port1194.py first."""
import os, re, shutil

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, 'common', 'v1194')
OUT = os.path.join(ROOT, 'common', 'v1192')

SUBS = [
    # One Registry class held every registry.
    (r'import net\.minecraft\.core\.registries\.BuiltInRegistries;\n', ''),
    (r'import net\.minecraft\.core\.registries\.Registries;\n', ''),
    (r'\b(?:net\.minecraft\.core\.registries\.)?BuiltInRegistries\.', 'net.minecraft.core.Registry.'),
    (r'\bRegistries\.(BLOCK|ITEM|DIMENSION|ENTITY_TYPE)\b', r'net.minecraft.core.Registry.\1_REGISTRY'),
    # Rotations and matrices were Mojang's own maths classes.
    (r'import com\.mojang\.math\.Axis;', 'import com.mojang.math.Vector3f;'),
    (r'\bAxis\.(XP|YP|ZP)\.', r'Vector3f.\1.'),
    (r'import org\.joml\.Matrix4f;', 'import com.mojang.math.Matrix4f;'),
    # No registry lookups needed for items/recipes yet.
    (r'import net\.minecraft\.core\.HolderLookup;\n', ''),
    (r'\bHolderLookup\.Provider\b', 'Object'),
    (r'\.getResultItem\(reg\)', '.getResultItem()'),
    (r'public ItemStack assemble\(CraftingContainer in, RegistryAccess reg\)', 'public ItemStack assemble(CraftingContainer in)'),
    (r'import net\.minecraft\.world\.item\.crafting\.CraftingBookCategory;\n', ''),
    (r'public MaterialCoffinRecipe\(ResourceLocation id, CraftingBookCategory category\) \{\n(\s*)super\(id, category\);', r'public MaterialCoffinRecipe(ResourceLocation id) {\n\1super(id);'),
    (r'new net\.minecraft\.world\.item\.crafting\.SimpleCraftingRecipeSerializer<>\(MaterialCoffinRecipe::new\)', 'new net.minecraft.world.item.crafting.SimpleRecipeSerializer<>(MaterialCoffinRecipe::new)'),
    # Widget tooltips arrived in 1.19.3.
    (r'\n\s*(?:e\.)?setTooltip\(Tooltip\.create\([^;]*\)\);', ''),
    (r'import net\.minecraft\.client\.gui\.components\.Tooltip;\n', ''),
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
    print('v1192 written')


if __name__ == '__main__':
    main()
