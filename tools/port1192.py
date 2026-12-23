"""Makes common/v1192 (Minecraft 1.19-1.19.2) from common/v1194. Run tools/port1194.py first."""
import os, re, shutil

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, 'common', 'v1194')
OUT = os.path.join(ROOT, 'common', 'v1192')

SUBS = [
    # The default skins moved to textures/entity/player/{wide,slim}/ in 1.19.3.
    (r'textures/entity/player/wide/steve\.png', 'textures/entity/steve.png'),
    (r'textures/entity/player/slim/alex\.png', 'textures/entity/alex.png'),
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
    # 1.19.2 damage sources were singletons.
    (r'\.is\(net\.minecraft\.world\.damagesource\.DamageTypes\.(\w+)\)', r' == net.minecraft.world.damagesource.DamageSource.\1'),
    (r'(\w+)\.canBeReplaced\(\)', r'\1.getMaterial().isReplaceable()'),
    (r'BedBlock\.findStandUpPosition\(type, level, pos, state\.getValue\(CoffinBlock\.FACING\), yRot\)', 'BedBlock.findStandUpPosition(type, level, pos, yRot)'),
    (r'slot\.setByPlayer\(', 'slot.set('),
    (r'mc\.options\.updateResourcePacks\(repo\);',
     'mc.options.resourcePacks.clear();\n        for (net.minecraft.server.packs.repository.Pack p : repo.getSelectedPacks())\n            if (!p.isFixedPosition()) mc.options.resourcePacks.add(p.getId());\n        mc.options.save();\n        mc.reloadResourcePacks();'),
    (r'renderAndDecorateItem\(ps, ', 'renderAndDecorateItem('),
    (r'renderGuiItemDecorations\(ps, ', 'renderGuiItemDecorations('),
    (r'(\w+(?:\.\w+\(\))*)\.getCenter\(\)', r'net.minecraft.world.phys.Vec3.atCenterOf(\1)'),
    (r'Font\.DisplayMode\.SEE_THROUGH', 'true'),
    (r'Font\.DisplayMode\.(?:NORMAL|POLYGON_OFFSET)', 'false'),
    # Widgets: plain x/y fields, renderButton, updateNarration.
    (r'public void renderWidget\(com\.mojang\.blaze3d\.vertex\.PoseStack', 'public void renderButton(com.mojang.blaze3d.vertex.PoseStack'),
    (r'protected void updateWidgetNarration\(NarrationElementOutput', 'public void updateNarration(NarrationElementOutput'),
    (r'int x = getX\(\), y = getY\(\)', 'int x = this.x, y = this.y'),
    (r'\b(e|w|b)\.getX\(\)', r'\1.x'),
    (r'\b(e|w|b)\.getY\(\)', r'\1.y'),
    (r'\b(e|w|b)\.setX\(([^;]*)\);', r'\1.x = \2;'),
    (r'\b(e|w|b)\.setY\(([^;]*)\);', r'\1.y = \2;'),
    (r'(?<![\w.])getX\(\)(?=[^;]*(?:width|height|\+ 2|getY))', 'x'),
    (r'(?<![\w.])getY\(\)', 'y'),
    (r'\n\s*(?:\w|\$)+\.setHint\([^;]*\);', ''),
    (r'(\w|\$)(\w*)\.setFocused\((true|false)\)', r'\1\2.setFocus(\3)'),
    # Creative tabs were indexed by number.
    (r'private static CreativeModeTab selectedTab;', 'private static int selectedTab;'),
    (r'selectedTab == null', 'selectedTab < 0'),
    (r'selectedTab\.getDisplayItems\(\)', 'ag$items()'),
    (r'selectedTab\.', 'CreativeModeTab.TABS[selectedTab].'),
    (r'(    @Unique\n    private void ag\$apply\(\))',
     '    @Unique\n    private java.util.List<ItemStack> ag$items() {\n        net.minecraft.core.NonNullList<ItemStack> l = net.minecraft.core.NonNullList.create();\n        CreativeModeTab.TABS[selectedTab].fillItemList(l);\n        return l;\n    }\n\n\\1'),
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
