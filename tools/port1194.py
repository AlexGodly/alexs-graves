"""Makes common/v1194 (Minecraft 1.19.4) from common/v120. GuiGraphics comes from tools/shim1194."""
import os, re, shutil

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, 'common', 'v120')
OUT = os.path.join(ROOT, 'common', 'v1194')
SHIM = os.path.join(ROOT, 'tools', 'shim1194')

SUBS = [
    (r'import net\.minecraft\.client\.gui\.GuiGraphics;', 'import com.alexgodly.graves.client.GuiGraphics;'),
    # Entities exposed their level as a field.
    (r'\b(p|e|player|minecraft\.player|friend|asker|sp|target)\.level\(\)', r'\1.level'),
    (r'\bp\.serverLevel\(\)', 'p.getLevel()'),
    (r'\.onGround\(\)', '.isOnGround()'),
    (r'DamageTypes\.FELL_OUT_OF_WORLD', 'DamageTypes.OUT_OF_WORLD'),
    (r'\.sendSuccess\(\(\) -> ', '.sendSuccess('),
    (r'(?<![.\w])renderTooltip\(g, mx, my\)', 'renderTooltip(ps, mx, my)'),
    # Creative tabs were not in a registry: recognise ours by their title.
    (r'ResourceLocation id = BuiltInRegistries\.CREATIVE_MODE_TAB\.getKey\(selectedTab\);\n(\s*)return id != null && id\.getNamespace\(\)\.equals\(Graves\.MODID\);',
     r'return selectedTab.getDisplayName().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t\n\1        && t.getKey().startsWith("itemGroup." + Graves.MODID);'),
]


def overrides(text):
    # Vanilla screen methods took a PoseStack: wrap it for the body, and pass it on to super.
    def fix(m):
        indent, head, name, rest = m.group(1), m.group(2), m.group(3), m.group(4)
        return '%s@Override\n%s%s %s(com.mojang.blaze3d.vertex.PoseStack ps%s) {\n%s    GuiGraphics g = new GuiGraphics(ps);' % (
            indent, indent, head, name, rest, indent)
    text = re.sub(r'( *)@Override\n\s*((?:public|protected) void) (\w+)\(GuiGraphics g((?:, [^)]*)?)\) \{', fix, text)
    text = text.replace('protected void renderWidget(com.mojang.blaze3d.vertex.PoseStack ps', 'public void renderWidget(com.mojang.blaze3d.vertex.PoseStack ps')
    text = re.sub(r'super\.(render|renderBackground|renderWidget|renderBg|renderLabels)\(g\b', r'super.\1(ps', text)
    text = re.sub(r'(?<![.\w])(renderBackground)\(g\)', r'\1(ps)', text)
    return text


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
            text = overrides(text)
            with open(dst, 'w') as fh:
                fh.write(text)
    for f in os.listdir(SHIM):
        shutil.copy(os.path.join(SHIM, f), os.path.join(OUT, 'com', 'alexgodly', 'graves', 'client', f))
    print('v1194 written')


if __name__ == '__main__':
    main()
