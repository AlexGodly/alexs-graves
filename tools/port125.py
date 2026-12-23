"""Makes common/v125 (Minecraft 1.21.5) from common/v128. Run tools/port128.py first."""
import os, re, shutil

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, 'common', 'v128')
OUT = os.path.join(ROOT, 'common', 'v125')

SUBS = [
    (r'ServerLevel level = p\.level\(\);', 'ServerLevel level = p.serverLevel();'),
    # Block entities saved to a CompoundTag with the registries alongside.
    (r'protected void saveAdditional\(net\.minecraft\.world\.level\.storage\.ValueOutput tag\) \{\n(\s*)super\.saveAdditional\(tag\);',
     r'protected void saveAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider reg) {\n\1super.saveAdditional(tag, reg);'),
    (r'protected void loadAdditional\(net\.minecraft\.world\.level\.storage\.ValueInput tag\) \{\n(\s*)super\.loadAdditional\(tag\);',
     r'protected void loadAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider reg) {\n\1super.loadAdditional(tag, reg);'),
    (r'ContainerHelper\.saveAllItems\(tag, items\)', 'ContainerHelper.saveAllItems(tag, items, reg)'),
    (r'ContainerHelper\.loadAllItems\(tag, items\)', 'ContainerHelper.loadAllItems(tag, items, reg)'),
    # GUI: the pose was a 3D PoseStack and tooltips drew straight away.
    (r'\.pose\(\)\.pushMatrix\(\)', '.pose().pushPose()'),
    (r'\.pose\(\)\.popMatrix\(\)', '.pose().popPose()'),
    (r'\.pose\(\)\.translate\(([^;,]+), ([^;,]+)\);', r'.pose().translate(\1, \2, 0);'),
    (r'\.pose\(\)\.scale\(([^;,]+), ([^;,]+)\);', r'.pose().scale(\1, \2, 1);'),
    (r'\bg\.setTooltipForNextFrame\(', 'g.renderTooltip('),
    (r'\bg\.setComponentTooltipForNextFrame\(', 'g.renderComponentTooltip('),
    # Block entity renderers got no camera position.
    (r'public void render\((\w+) be, float pt, PoseStack ps, net\.minecraft\.client\.renderer\.MultiBufferSource buffers, int light, int overlay, Vec3 cam\) \{',
     r'public void render(\1 be, float pt, PoseStack ps, net.minecraft.client.renderer.MultiBufferSource buffers, int light, int overlay) {\n        Vec3 cam = net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();'),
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
    print('v125 written')


if __name__ == '__main__':
    main()
