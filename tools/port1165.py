"""Makes common/v1165 (Minecraft 1.16.5) from common/v1171. Run tools/port1171.py first."""
import os, re, shutil

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, 'common', 'v1171')
OUT = os.path.join(ROOT, 'common', 'v1165')

SUBS = [
    (r'(?<![\w.])addRenderableWidget\(', 'addButton('),
    (r'(\w+)\.getAbilities\(\)', r'\1.abilities'),
    (r'SoundEvents\.(?:DYE_USE|INK_SAC_USE|GLOW_INK_SAC_USE)', 'SoundEvents.BOOK_PAGE_TURN'),
    (r'Items\.GLOW_INK_SAC', 'Items.GLOWSTONE_DUST'),
    (r'SoundEvents\.AMETHYST_BLOCK_CHIME', 'SoundEvents.NOTE_BLOCK_CHIME'),
    (r'InputConstants\.KEY_G', 'org.lwjgl.glfw.GLFW.GLFW_KEY_G'),
    (r'font\.drawInBatch8xOutline\(line, x, y, glowColor\(color\), outline, ps\.last\(\)\.pose\(\), buffers, textLight\);',
     'font.drawInBatch(line, x, y, glowColor(color), false, ps.last().pose(), buffers, false, 0, textLight);'),
    (r'q\.isEmpty\(\) \? m\.getParticleIcon\(\) : q\.get\(0\)\.getSprite\(\)', 'm.getParticleIcon()'),
    (r'(?<![\w.])playerInventoryTitle\b', 'this.inventory.getDisplayName()'),
    (r'import org\.slf4j\.Logger;', 'import org.apache.logging.log4j.Logger;'),
    (r'import org\.slf4j\.LoggerFactory;', 'import org.apache.logging.log4j.LogManager;'),
    (r'LoggerFactory\.getLogger\(', 'LogManager.getLogger('),
    (r'(?:\w+\.)*\w+\.getMinBuildHeight\(\)', '0'),
    (r'(\w+)\.getInventory\(\)', r'\1.inventory'),
    (r'(\w+)\.getYRot\(\)', r'\1.yRot'),
    (r'(\w+)\.getXRot\(\)', r'\1.xRot'),
    (r'(\w+)\.getBlockX\(\)', r'\1.blockPosition().getX()'),
    (r'(\w+)\.getBlockZ\(\)', r'\1.blockPosition().getZ()'),
    (r'ExperienceOrb\.award\(level, c, ([\w.]+)\);',
     r'{ int left = \1; while (left > 0) { int v = ExperienceOrb.getExperienceValue(left); left -= v; level.addFreshEntity(new ExperienceOrb(level, c.x, c.y, c.z, v)); } }'),
    (r'Tag\.TAG_COMPOUND', '10'),
    (r'Tag\.TAG_STRING', '8'),
    (r'(\w+)\.is\((Items\.\w+)\)', r'(\1.getItem() == \2)'),
    (r'ItemStack\.isSameItemSameTags\(([^,]+), ([^)]+)\)', r'(ItemStack.isSame(\1, \2) && ItemStack.tagMatches(\1, \2))'),
    (r'Items\.DEEPSLATE_BRICKS', 'Items.STONE_BRICKS'),
    (r'level\.getGameRules\(\)\.getInt\(GameRules\.RULE_PLAYERS_SLEEPING_PERCENTAGE\)', '100'),
    (r'java\.util\.Optional\.ofNullable\(net\.minecraft\.tags\.SerializationTags[^;]*?\.getTag\(ORES\)\)',
     'java.util.Optional.ofNullable(net.minecraft.tags.BlockTags.getAllTags().getTag(ORES))'),
    (r's\.is\(BlockTags\.MINEABLE_WITH_AXE\) \|\| s\.is\(BlockTags\.MINEABLE_WITH_PICKAXE\)',
     '(s.getMaterial() == net.minecraft.world.level.material.Material.WOOD || s.getMaterial() == net.minecraft.world.level.material.Material.STONE || s.getMaterial() == net.minecraft.world.level.material.Material.METAL)'),
    (r'b\.defaultBlockState\(\)\.is\(BlockTags\.MINEABLE_WITH_PICKAXE\)', '(b.defaultBlockState().getMaterial() == net.minecraft.world.level.material.Material.STONE || b.defaultBlockState().getMaterial() == net.minecraft.world.level.material.Material.METAL)'),
    (r'b\.defaultBlockState\(\)\.is\(BlockTags\.MINEABLE_WITH_AXE\)', '(b.defaultBlockState().getMaterial() == net.minecraft.world.level.material.Material.WOOD)'),
    # Saved data had a name and filled itself in.
    (r'public final class GraveData extends SavedData \{\n', 'public final class GraveData extends SavedData {\n    public GraveData() {\n        super(Graves.MODID);\n    }\n'),
    (r'computeIfAbsent\(t -> load\(t, null\), GraveData::new, Graves\.MODID\)', 'computeIfAbsent(GraveData::new, Graves.MODID)'),
    (r'private static GraveData load\(CompoundTag tag, Object reg\) \{\n(\s*)GraveData d = new GraveData\(\);',
     r'@Override\n    public void load(CompoundTag tag) {\n\1Object reg = null;\n\1GraveData d = this;'),
    (r'\n(\s*)return d;\n    \}\n\}\s*$', '\n    }\n}\n'),
    (r'SkullBlockEntity\.updateGameprofile\(profile, p -> f\.complete\(new Profile\(p\)\)\);',
     'java.util.concurrent.CompletableFuture.runAsync(() -> f.complete(new Profile(SkullBlockEntity.updateGameprofile(profile))));'),
    # Block entities knew nothing of their position when made.
    (r'public (\w+BlockEntity)\(BlockPos pos, BlockState state\) \{\n(\s*)super\(([^;]*?), pos, state\);', r'public \1(BlockState state) {\n\2super(\3);'),
    (r'public BlockEntity newBlockEntity\(BlockPos pos, BlockState state\) \{', 'public BlockEntity newBlockEntity(net.minecraft.world.level.BlockGetter getter) {\n        BlockState state = defaultBlockState();'),
    (r'new (\w+BlockEntity)\(pos, state\)', r'new \1(state)'),
    (r'state\.getBlock\(\) instanceof CoffinBlock c \?', 'state != null && state.getBlock() instanceof CoffinBlock c ?'),
    (r'public void load\(CompoundTag tag\) \{\n(\s*)super\.load\(tag\);', r'public void load(BlockState state, CompoundTag tag) {\n\1super.load(state, tag);'),
    (r'items = NonNullList\.withSize\(getContainerSize\(\), ItemStack\.EMPTY\);',
     'items = NonNullList.withSize((state.getBlock() instanceof CoffinBlock c ? CoffinStyles.ROWS[c.coffin] : 3) * 9, ItemStack.EMPTY);'),
    (r'load\(pkt\.getTag\(\)\);', 'load(getBlockState(), pkt.getTag());'),
    (r'@Override\n(\s*)public net\.minecraft\.world\.phys\.AABB getRenderBoundingBox', r'\n\1public net.minecraft.world.phys.AABB getRenderBoundingBox'),
    # Chest-style opener counting by hand.
    (r'private final ContainerOpenersCounter openers = new ContainerOpenersCounter\(\) \{.*?\n    \};\n',
     'private int openCount;\n'),
    (r'import net\.minecraft\.world\.level\.block\.entity\.ContainerOpenersCounter;\n', ''),
    (r'if \(!remove && !player\.isSpectator\(\)\) openers\.incrementOpeners\(player, getLevel\(\), getBlockPos\(\), getBlockState\(\)\);',
     'if (!remove && !player.isSpectator() && level != null) {\n            if (openCount++ == 0) {\n                level.playSound(null, worldPosition, SoundEvents.CHEST_OPEN, SoundSource.BLOCKS, 0.6f, 0.7f + level.random.nextFloat() * 0.1f);\n                setOpen(getBlockState(), true);\n            }\n        }'),
    (r'if \(!remove && !player\.isSpectator\(\)\) openers\.decrementOpeners\(player, getLevel\(\), getBlockPos\(\), getBlockState\(\)\);',
     'if (!remove && !player.isSpectator() && level != null && openCount > 0) {\n            if (--openCount == 0) {\n                level.playSound(null, worldPosition, SoundEvents.CHEST_CLOSE, SoundSource.BLOCKS, 0.6f, 0.7f + level.random.nextFloat() * 0.1f);\n                setOpen(getBlockState(), false);\n            }\n        }'),
    (r'if \(!remove\) openers\.recheckOpeners\(getLevel\(\), getBlockPos\(\), getBlockState\(\)\);', 'if (!remove && openCount <= 0 && getBlockState().hasProperty(CoffinBlock.OPEN) && getBlockState().getValue(CoffinBlock.OPEN)) setOpen(getBlockState(), false);'),
    # Renderers were classes built from the dispatcher.
    (r'import net\.minecraft\.client\.renderer\.blockentity\.BlockEntityRendererProvider;\n', ''),
    (r'public class (\w+) implements BlockEntityRenderer<(\w+)> \{', r'public class \1 extends BlockEntityRenderer<\2> {'),
    (r'public (\w+Renderer)\(BlockEntityRendererProvider\.Context ctx\) \{\}', r'public \1(net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher d) {\n        super(d);\n    }'),
    (r'public (\w+Renderer)\(BlockEntityRendererProvider\.Context ctx\) \{\n(\s*)this\(ctx\.getModelSet\(\)\);',
     r'public \1(net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher d) {\n\2super(d);\n\2build();'),
    (r'public (\w+Renderer)\(BlockEntityRendererProvider\.Context ctx\) \{', r'public \1(net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher d) {\n        super(d);'),
    (r'ctx\.getFont\(\)', 'Minecraft.getInstance().font'),
    (r'this\.models = SkullBlockRenderer\.createSkullRenderers\(ctx\.getModelSet\(\)\);\n\s*', ''),
    (r'private final Map<SkullBlock\.Type, SkullModelBase> models;\n\s*', ''),
    (r'import net\.minecraft\.client\.model\.SkullModelBase;\n', ''),
    (r'new net\.minecraft\.client\.model\.PlayerModel<>\(ctx\.bakeLayer\(net\.minecraft\.client\.model\.geom\.ModelLayers\.PLAYER\), false\)', 'new net.minecraft.client.model.PlayerModel<>(0f, false)'),
    (r'new net\.minecraft\.client\.model\.PlayerModel<>\(ctx\.bakeLayer\(net\.minecraft\.client\.model\.geom\.ModelLayers\.PLAYER_SLIM\), true\)', 'new net.minecraft.client.model.PlayerModel<>(0f, true)'),
    (r'SkullModelBase model = models\.get\(SkullBlock\.Types\.PLAYER\);\n\s*RenderType rt = SkullBlockRenderer\.getRenderType\(SkullBlock\.Types\.PLAYER, (be\.profile == null \? null : be\.profile\.gameProfile\(\))\);\n(\s*)SkullBlockRenderer\.renderSkull\(null, 180f, 0f, ps, buffers, light, model, rt\);',
     r'SkullBlockRenderer.renderSkull(null, 180f, SkullBlock.Types.PLAYER, \1, 0f, ps, buffers, light);'),
    # Skin corpse models.
    (r'public SkinCorpseRenderer\(net\.minecraft\.client\.model\.geom\.EntityModelSet set\) \{', 'private SkinCorpseRenderer() {\n        super(null);\n        build();\n    }\n\n    private void build() {'),
    (r'new PlayerModel<>\(set\.bakeLayer\(ModelLayers\.PLAYER\), false\)', 'new PlayerModel<>(0f, false)'),
    (r'new PlayerModel<>\(set\.bakeLayer\(ModelLayers\.PLAYER_SLIM\), true\)', 'new PlayerModel<>(0f, true)'),
    (r'(SkeletonModel<[\w.]+>)\(set\.bakeLayer\(ModelLayers\.(?:SKELETON|STRAY|WITHER_SKELETON)\)\)', r'\1()'),
    (r'(SkeletonModel<[\w.]+>)\(set\.bakeLayer\(ModelLayers\.STRAY_OUTER_LAYER\)\)', r'\1(0.25f, true)'),
    (r'(ZombieModel<[\w.]+>)\(set\.bakeLayer\(ModelLayers\.(?:ZOMBIE|HUSK)\)\)', r'\1(0f, false)'),
    (r'(DrownedModel<[\w.]+>)\(set\.bakeLayer\(ModelLayers\.DROWNED\)\)', r'\1(0f, 0f, 64, 64)'),
    (r'(DrownedModel<[\w.]+>)\(set\.bakeLayer\(ModelLayers\.DROWNED_OUTER_LAYER\)\)', r'\1(0.25f, 0f, 64, 64)'),
    (r'(ZombieVillagerModel<[\w.]+>)\(set\.bakeLayer\(ModelLayers\.ZOMBIE_VILLAGER\)\)', r'\1(0f, false)'),
    (r'new PlayerModel<>\(net\.minecraft\.client\.model\.geom\.builders\.LayerDefinition\.create\(\s*PlayerModel\.createMesh\(new net\.minecraft\.client\.model\.geom\.builders\.CubeDeformation\(0\.04f\), (true|false)\), 64, 64\)\.bakeRoot\(\), (?:true|false)\)',
     r'new PlayerModel<>(0.04f, \1)'),
    (r'new SkinCorpseRenderer\(Minecraft\.getInstance\(\)\.getEntityModels\(\)\)', 'new SkinCorpseRenderer()'),
    (r'import net\.minecraft\.client\.model\.geom\.ModelLayers;\n', ''),
    (r'private final ((?:PlayerModel|HumanoidModel)[^;]*);', r'private \1;'),
    # Widgets had no narration yet.
    (r'import net\.minecraft\.client\.gui\.narration\.NarrationElementOutput;\n', ''),
    (r'\n\s*@Override\n\s*public void updateNarration\(NarrationElementOutput out\) \{[^}]*\}\n', '\n'),
    (r'import net\.minecraft\.client\.gui\.components\.CycleButton;\n', ''),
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
    poses = os.path.join(OUT, 'com/alexgodly/graves/client/Poses.java')
    with open(poses, 'w') as fh:
        fh.write('''package com.alexgodly.graves.client;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.client.model.geom.ModelPart;

/** Puts model parts back where they started. */
final class Poses {
    private static final Map<ModelPart, float[]> START = new WeakHashMap<>();

    private Poses() {}

    static void reset(ModelPart p) {
        float[] s = START.computeIfAbsent(p, m -> new float[] {m.x, m.y, m.z, m.xRot, m.yRot, m.zRot});
        p.x = s[0]; p.y = s[1]; p.z = s[2];
        p.xRot = s[3]; p.yRot = s[4]; p.zRot = s[5];
    }
}
''')
    # Forge 1.16.5 compiles against MCP class names and has no MixinExtras.
    import importlib.util
    spec = importlib.util.spec_from_file_location('port1171', os.path.join(ROOT, 'tools/port1171.py'))
    p1171 = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(p1171)
    text = open(os.path.join(OUT, 'com/alexgodly/graves/mixin/PlayerMixin.java')).read()
    for a, b in p1171.FORGE_PLAYER:
        text = re.sub(a, b, text, flags=re.S)
    moj = os.path.join(ROOT, 'forge-1.16.5/moj')
    os.makedirs(os.path.join(moj, 'com/alexgodly/graves/mixin'), exist_ok=True)
    open(os.path.join(moj, 'com/alexgodly/graves/mixin/PlayerMixin.java'), 'w').write(text)
    spec = importlib.util.spec_from_file_location('mcpify', os.path.join(ROOT, 'tools/mcpify.py'))
    mcp = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(mcp)
    table = os.path.join(ROOT, 'tools/classmap1165.txt')
    mcp.main(table, OUT, OUT + 'mcp')
    mcp.main(table, moj, os.path.join(ROOT, 'forge-1.16.5/src/main/java'))
    print('v1165 written')


if __name__ == '__main__':
    main()
