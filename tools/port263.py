"""Makes common/v263 (Minecraft 26.3) from common/v264. Run after editing v264."""
import os, re, shutil

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, 'common', 'v264')
OUT = os.path.join(ROOT, 'common', 'v263')

SUBS = [
    # Screens: 26.3 still passes mouse position and partial tick to the draw methods.
    (r'public void extractRenderState\(GuiGraphicsExtractor g\) \{\n(\s*)int mx = g\.mouseX\(\), my = g\.mouseY\(\);\n\s*float pt = g\.partialTicks\(\);\n(\s*)super\.extractRenderState\(g\);',
     r'public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {\n\2super.extractRenderState(g, mx, my, pt);'),
    (r'public void extractBackground\(GuiGraphicsExtractor g\) \{', r'public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float pt) {'),
    (r'super\.extractBackground\(g\);', r'super.extractBackground(g, mx, my, pt);'),
    (r'protected void extractLabels\(GuiGraphicsExtractor g\) \{', r'protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {'),
    (r'protected void extractContents\(GuiGraphicsExtractor g\) \{\n(\s*)int mx = g\.mouseX\(\), my = g\.mouseY\(\);',
     r'protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float pt) {'),
    (r'\bisHighlighted\(\)', r'isHovered()'),
    (r'(\w+(?:\.get\(i\))?)\.setVisible\(([^;]+)\);', r'\1.visible = \2;'),
    (r'\b(ag\$search|e|w)\.isVisible\(\)', r'\1.visible'),
    (r'SimpleSoundInstance\.forUI\(SoundEvents\.(\w+), ', r'SimpleSoundInstance.forUI(SoundEvents.\1.value(), '),
    # Block sounds were SoundType constants before 26.4.
    (r'import net\.minecraft\.world\.level\.block\.sounds\.BlockSoundSets;', r'import net.minecraft.world.level.block.SoundType;'),
    (r'\bBlockSoundSets\.', r'SoundType.'),
    (r'net\.minecraft\.world\.level\.block\.sounds\.BlockSoundSet snd = state\.getSounds\(level\);\n(\s*)snd\.placeSound\(\)\.ifPresent\(e -> level\.playSound\(null, pos, e\.value\(\), SoundSource\.BLOCKS, \(snd\.volume\(\) \+ 1f\) / 2f, snd\.pitch\(\) \* 0\.8f\)\);',
     r'net.minecraft.world.level.block.SoundType snd = state.getSoundType();\n\1level.playSound(null, pos, snd.getPlaceSound(), SoundSource.BLOCKS, (snd.getVolume() + 1f) / 2f, snd.getPitch() * 0.8f);'),
    (r'getUpdateTag\(net\.minecraft\.core\.HolderGetter\.Provider reg\)', r'getUpdateTag(net.minecraft.core.HolderLookup.Provider reg)'),
    (r', Slot\.Section\.\w+\)\)', r'))'),
    # Brigadier argument types were used directly before 26.4.
    (r'import net\.minecraft\.commands\.arguments\.IntegerArgument;', r'import com.mojang.brigadier.arguments.IntegerArgumentType;'),
    (r'import net\.minecraft\.commands\.arguments\.StringArgument;', r'import com.mojang.brigadier.arguments.StringArgumentType;'),
    (r'\bIntegerArgument\.', r'IntegerArgumentType.'),
    (r'\bStringArgument\.', r'StringArgumentType.'),
    # Command suggestions were plain lambdas before 26.4.
    (r'\.suggests\(net\.minecraft\.commands\.synchronization\.SuggestionProviders\.serverOnly\(\(server, ctx, b\) -> \{(.*?)\}\)\)', r'.suggests((ctx, b) -> {\1})'),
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
    print('v263 written')


if __name__ == '__main__':
    main()
