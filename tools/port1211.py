"""Makes common/v1211 (Minecraft 1.21.11) from common/v261. Run tools/port261.py first."""
import os, re, shutil

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, 'common', 'v261')
OUT = os.path.join(ROOT, 'common', 'v1211')

G = r'GuiGraphics g'
SUBS = [
    # 26.1 renamed GuiGraphics and the draw/render methods (see the 26.1 notes); these go back.
    (r'import net\.minecraft\.client\.gui\.GuiGraphicsExtractor;', 'import net.minecraft.client.gui.GuiGraphics;'),
    (r'\bGuiGraphicsExtractor\b', 'GuiGraphics'),
    (r'\bg\.text\(', 'g.drawString('),
    (r'\bg\.centeredText\(', 'g.drawCenteredString('),
    (r'\bg\.textWithBackdrop\(', 'g.drawStringWithBackdrop('),
    (r'\bg\.item\(', 'g.renderItem('),
    (r'\bg\.fakeItem\(', 'g.renderFakeItem('),
    (r'\bg\.itemDecorations\(', 'g.renderItemDecorations('),
    (r'\bg\.outline\(', 'g.renderOutline('),
    (r'\bg\.horizontalLine\(', 'g.hLine('),
    (r'\bg\.verticalLine\(', 'g.vLine('),
    (r'\bg\.tooltip\(', 'g.renderTooltip('),
    (r'void extractRenderState\(GuiGraphics g, int mx, int my, float pt\)', 'void render(GuiGraphics g, int mx, int my, float pt)'),
    (r'super\.extractRenderState\(g, mx, my, pt\)', 'super.render(g, mx, my, pt)'),
    (r'void extractBackground\(GuiGraphics g, int mx, int my, float pt\)', 'void renderBackground(GuiGraphics g, int mx, int my, float pt)'),
    (r'super\.extractBackground\(g, mx, my, pt\)', 'super.renderBackground(g, mx, my, pt)'),
    (r'void extractLabels\(GuiGraphics g, int mx, int my\)', 'void renderLabels(GuiGraphics g, int mx, int my)'),
    (r'void extractContents\(GuiGraphics g, int mx, int my, float pt\)', 'void renderContents(GuiGraphics g, int mx, int my, float pt)'),
    (r'void extractWidgetRenderState\(GuiGraphics g', 'void renderWidget(GuiGraphics g'),
    (r'(\w+)\.extractRenderState\(g, ', r'\1.render(g, '),
    (r'import net\.minecraft\.client\.renderer\.state\.level\.CameraRenderState;', 'import net.minecraft.client.renderer.state.CameraRenderState;'),
    # Messages
    (r'new HoverEvent\.ShowItem\(net\.minecraft\.world\.item\.ItemStackTemplate\.fromNonEmptyStack\((\w+)\)\)', r'new HoverEvent.ShowItem(\1)'),
    # Saved data
    (r'net\.minecraft\.resources\.Identifier\.fromNamespaceAndPath\(Graves\.MODID, "graves"\), GraveData::new, CODEC, null\)', r'Graves.MODID + "_graves", GraveData::new, CODEC, null)'),
    (r'server\.getDataStorage\(\)', 'server.overworld().getDataStorage()'),
    # Day/night: one shared day time before world clocks.
    (r'var clock = level\.registryAccess\(\)\.getOrThrow\(net\.minecraft\.world\.clock\.WorldClocks\.OVERWORLD\);\n\s*long t = level\.getOverworldClockTime\(\);', 'long t = level.getDayTime();'),
    (r'level\.clockManager\(\)\.addTicks\(clock, \(int\) \(target - t\)\);', 'level.setDayTime(target);'),
    # Recipes
    (r'public ItemStack assemble\(CraftingInput in\)', 'public ItemStack assemble(CraftingInput in, net.minecraft.core.HolderLookup.Provider reg)'),
    (r'\.assemble\(CraftingInput\.EMPTY\)', '.assemble(CraftingInput.EMPTY, net.minecraft.core.RegistryAccess.EMPTY)'),
    (r'public MaterialCoffinRecipe\(\) \{\n\s*super\(\);', 'public MaterialCoffinRecipe() {\n        super(CraftingBookCategory.MISC);'),
    (r'return new net\.minecraft\.world\.item\.crafting\.RecipeSerializer<>\(com\.mojang\.serialization\.MapCodec\.unit\(MaterialCoffinRecipe\.INSTANCE\), net\.minecraft\.network\.codec\.StreamCodec\.unit\(MaterialCoffinRecipe\.INSTANCE\)\);',
     'return new net.minecraft.world.item.crafting.CustomRecipe.Serializer<>(c -> MaterialCoffinRecipe.INSTANCE);'),
    # Dyes were items, not a component.
    (r'net\.minecraft\.world\.item\.DyeColor dyeColor = stack\.get\(net\.minecraft\.core\.component\.DataComponents\.DYE\);',
     'net.minecraft.world.item.DyeColor dyeColor = stack.getItem() instanceof net.minecraft.world.item.DyeItem dye ? dye.getDyeColor() : null;'),
]


MAKER = '''
    /** Builds a block entity type; set by the loader. */
    public interface TypeMaker {
        <T extends net.minecraft.world.level.block.entity.BlockEntity> BlockEntityType<T> make(
                java.util.function.BiFunction<net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState, T> make, Set<Block> blocks);
    }

    public static TypeMaker TYPES;

    private static <T extends net.minecraft.world.level.block.entity.BlockEntity> BlockEntityType<T> blockEntityType(
            java.util.function.BiFunction<net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState, T> make, Set<Block> blocks) {
        return TYPES.make(make, blocks);
    }
'''


def overlay(text):
    # sendOverlayMessage(x) -> displayClientMessage(x, true), matching the brackets.
    out, i = [], 0
    key = '.sendOverlayMessage('
    while True:
        j = text.find(key, i)
        if j < 0:
            out.append(text[i:])
            return ''.join(out)
        out.append(text[i:j] + '.displayClientMessage(')
        k, depth = j + len(key), 1
        while depth:
            c = text[k]
            depth += c == '(' or 0
            depth -= c == ')' or 0
            k += 1
        out.append(text[j + len(key):k - 1] + ', true)')
        i = k


BIG_SCREEN = [
    (r'super\(menu, inv, title, ([^;]*?), ([^;]*?)\);\n', r'super(menu, inv, title);\n        imageWidth = \1;\n        imageHeight = \2;\n'),
    (r'public void renderBackground\(GuiGraphics g, int mx, int my, float pt\) \{\n\s*super\.renderBackground\(g, mx, my, pt\);', 'protected void renderBg(GuiGraphics g, float pt, int mx, int my) {'),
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
            text = overlay(text)
            if f == 'Content.java':
                # The loader builds block entity types (the constructor is private and names differ at runtime).
                text = re.sub(r'\n    @SuppressWarnings\("unchecked"\)\n    private static <T extends net\.minecraft\.world\.level\.block\.entity\.BlockEntity> BlockEntityType<T> blockEntityType\(.*?\n    }\n', MAKER, text, flags=re.S)
            if f == 'BigCoffinScreen.java':
                for a, b in BIG_SCREEN:
                    text = re.sub(a, b, text, flags=re.S)
            with open(dst, 'w') as fh:
                fh.write(text)
    print('v1211 written')


if __name__ == '__main__':
    main()
