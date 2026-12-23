"""Makes common/v128 (Minecraft 1.21.6-1.21.8) from common/v1210. Run tools/port1210.py first.

1.21.8 still draws block entities straight away instead of collecting render states, so the renderers keep their shape
and a few small classes from tools/shim128 stand in for the newer ones."""
import os, re, shutil

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, 'common', 'v1210')
OUT = os.path.join(ROOT, 'common', 'v128')
SHIM = os.path.join(ROOT, 'tools', 'shim128')

SUBS = [
    # Render state shims live in our client package.
    (r'import net\.minecraft\.client\.renderer\.SubmitNodeCollector;\n', ''),
    (r'import net\.minecraft\.client\.renderer\.blockentity\.state\.BlockEntityRenderState;\n', ''),
    (r'import net\.minecraft\.client\.renderer\.feature\.ModelFeatureRenderer;\n', ''),
    (r'import net\.minecraft\.client\.renderer\.state\.CameraRenderState;\n', ''),
    (r'import net\.minecraft\.world\.entity\.player\.PlayerModelType;\n', ''),
    (r'implements BlockEntityRenderer<(\w+), \w+\.State>', r'implements BlockEntityRenderer<\1>'),
    (r'    @Override\n(    public State createRenderState\(\))', r'\1'),
    (r'    @Override\n(    public void extractRenderState\()', r'\1'),
    (r'    @Override\n(    public void submit\(State)', r'\1'),
    (r'\bctx\.font\(\)', 'ctx.getFont()'),
    (r'\bctx\.entityModelSet\(\)', 'ctx.getModelSet()'),
    # Skins
    (r'var info = Minecraft\.getInstance\(\)\.playerSkinRenderCache\(\)\.getOrDefault\((\w+(?:\.\w+)?)\);\n(\s*)(\w+)\.skin = info\.renderType\(\);\n\s*(\w+)\.slim = info\.playerSkin\(\)\.model\(\) == PlayerModelType\.SLIM;',
     r'var info = Minecraft.getInstance().getSkinManager().getInsecureSkin(\1.gameProfile());\n\2\3.skin = net.minecraft.client.renderer.RenderType.entityTranslucent(info.texture());\n\2\4.slim = info.model() == net.minecraft.client.resources.PlayerSkin.Model.SLIM;'),
    # Models were not generic.
    (r'public class PosedModel extends Model<PosedModel\.Pose>', 'public class PosedModel extends Model'),
    (r'    @Override\n    public void setupAnim\(Pose p\) \{\n        resetPose\(\);', '    public void setupAnim(Pose p) {\n        root().getAllParts().forEach(ModelPart::resetPose);'),
    # Profiles
    (r'\.getGameProfile\(\)\.name\(\)', '.getGameProfile().getName()'),
    (r'net\.minecraft\.world\.item\.component\.ResolvableProfile\.createResolved\(([^;]*?\.getGameProfile\(\))\)', r'new net.minecraft.world.item.component.ResolvableProfile(\1)'),
    (r'net\.minecraft\.world\.item\.component\.ResolvableProfile\.createUnresolved\((\w+)\)',
     r'new net.minecraft.world.item.component.ResolvableProfile(java.util.Optional.of(\1), java.util.Optional.empty(), new com.mojang.authlib.properties.PropertyMap())'),
    # Containers were opened by players.
    (r'public void startOpen\(net\.minecraft\.world\.entity\.ContainerUser player\) \{\n(\s*)if \(!remove && !player\.getLivingEntity\(\)\.isSpectator\(\)\) openers\.incrementOpeners\(player\.getLivingEntity\(\), getLevel\(\), getBlockPos\(\), getBlockState\(\), player\.getContainerInteractionRange\(\)\);',
     r'public void startOpen(Player player) {\n\1if (!remove && !player.isSpectator()) openers.incrementOpeners(player, getLevel(), getBlockPos(), getBlockState());'),
    (r'public void stopOpen\(net\.minecraft\.world\.entity\.ContainerUser player\) \{\n(\s*)if \(!remove && !player\.getLivingEntity\(\)\.isSpectator\(\)\) openers\.decrementOpeners\(player\.getLivingEntity\(\),',
     r'public void stopOpen(Player player) {\n\1if (!remove && !player.isSpectator()) openers.decrementOpeners(player,'),
    (r'protected int getAnalogOutputSignal\(BlockState state, Level level, BlockPos pos, net\.minecraft\.core\.Direction dir\)', 'protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos)'),
    (r'\.noCollision\(\)', '.noCollission()'),
    # Input used plain numbers.
    (r'public boolean mouseClicked\(net\.minecraft\.client\.input\.MouseButtonEvent ev, boolean dbl\) \{\n\s*double mx = ev\.x\(\), my = ev\.y\(\);\n\s*int button = ev\.button\(\);',
     'public boolean mouseClicked(double mx, double my, int button) {'),
    (r'super\.mouseClicked\(ev, dbl\)', 'super.mouseClicked(mx, my, button)'),
    (r'public boolean keyPressed\(net\.minecraft\.client\.input\.KeyEvent ev\) \{\n\s*int key = ev\.key\(\), mods = ev\.modifiers\(\);',
     'public boolean keyPressed(int key, int scan, int mods) {'),
    (r'super\.keyPressed\(ev\)', 'super.keyPressed(key, scan, mods)'),
    (r'public void onPress\(net\.minecraft\.client\.input\.InputWithModifiers input\)', 'public void onPress()'),
    (r'private void ag\$key\(net\.minecraft\.client\.input\.KeyEvent ev, ', 'private void ag$key(int key, int scan, int mods, '),
    (r'ev\.key\(\) != InputConstants\.KEY_ESCAPE', 'key != InputConstants.KEY_ESCAPE'),
    (r'(ag\$search|search)\.keyPressed\(ev\)', r'\1.keyPressed(key, scan, mods)'),
    (r'private void ag\$char\(net\.minecraft\.client\.input\.CharacterEvent ev, ', 'private void ag$char(char c, int mods, '),
    (r'ag\$search\.charTyped\(ev\)', 'ag$search.charTyped(c, mods)'),
    (r'net\.minecraft\.client\.Minecraft\.getInstance\(\)\.hasShiftDown\(\)', 'net.minecraft.client.gui.screens.Screen.hasShiftDown()'),
    (r'\bminecraft\.hasShiftDown\(\)', 'hasShiftDown()'),
    # Key categories were translation keys.
    (r'public static final KeyMapping\.Category CATEGORY = KeyMapping\.Category\.register\([^;]*\);', 'public static final String CATEGORY = "key.categories.alexs_graves";'),
]

RENDER = '''
    @Override
    public void render({be} be, float pt, PoseStack ps, net.minecraft.client.renderer.MultiBufferSource buffers, int light, int overlay, Vec3 cam) {{
        State s = createRenderState();
        s.lightCoords = light;
        extractRenderState(be, s, pt, cam, null);
        submit(s, ps, new SubmitNodeCollector(buffers), null);
    }}
'''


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
            m = re.search(r'implements BlockEntityRenderer<(\w+)> \{\n', text)
            if m and 'SubmitNodeCollector' in text:
                i = text.rindex('}')
                text = text[:i] + RENDER.format(be=m.group(1)) + text[i:]
            if 'startOpen(Player player)' in text and 'import net.minecraft.world.entity.player.Player;' not in text:
                text = re.sub(r'(package [^;]+;\n)', r'\1\nimport net.minecraft.world.entity.player.Player;', text, count=1)
            with open(dst, 'w') as fh:
                fh.write(text)
    for f in os.listdir(SHIM):
        shutil.copy(os.path.join(SHIM, f), os.path.join(OUT, 'com', 'alexgodly', 'graves', 'client', f))
    print('v128 written')


if __name__ == '__main__':
    main()
