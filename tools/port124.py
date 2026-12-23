"""Makes common/v124 (Minecraft 1.21.2-1.21.4) from common/v125. Run tools/port125.py first."""
import os, re, shutil

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, 'common', 'v125')
OUT = os.path.join(ROOT, 'common', 'v124')
SHIM = os.path.join(ROOT, 'tools', 'shim124')

V = r'(\w+(?:\(\))?)'
SUBS = [
    # NBT getters returned plain values before 1.21.5.
    (V + r'\.getIntOr\(', r'Nbt.intOr(\1, '),
    (V + r'\.getLongOr\(', r'Nbt.longOr(\1, '),
    (V + r'\.getFloatOr\(', r'Nbt.floatOr(\1, '),
    (V + r'\.getBooleanOr\(', r'Nbt.boolOr(\1, '),
    (r'\b(l|list)\.getStringOr\((\w+), ""\)', r'\1.getString(\2)'),
    (r'd\.copyTag\(\)\.getStringOr\(', 'Nbt.stringOr(d.copyTag(), '),
    (V + r'\.getStringOr\(', r'Nbt.stringOr(\1, '),
    (r'(\w+)\.store\("(\w+)", ([\w.]+CODEC), ', r'Nbt.store(\1, "\2", \3, '),
    (r'(\w+)\.read\("(\w+)", ([\w.]+CODEC)\)', r'Nbt.read(\1, "\2", \3)'),
    (r'\.getListOrEmpty\("(carry|loot)"\)', r'.getList("\1", 8)'),
    (r'\.getListOrEmpty\(("\w+")\)', r'.getList(\1, 10)'),
    (r'\b(list)\.getCompoundOrEmpty\((\w+)\)', r'\1.getCompound(\2)'),
    (r'\.getCompoundOrEmpty\(', '.getCompound('),
    (r'\.keySet\(\)', '.getAllKeys()'),
    (r'\.getIntArray\(([^)]*)\)\.orElse\(new int\[0\]\)', r'.getIntArray(\1)'),
    # Saved data used a factory and a file name.
    (r'private static final net\.minecraft\.world\.level\.saveddata\.SavedDataType<GraveData> TYPE = new net\.minecraft\.world\.level\.saveddata\.SavedDataType<>\(\s*Graves\.MODID \+ "_graves", GraveData::new, CODEC, null\);',
     'private static final SavedData.Factory<GraveData> TYPE = new SavedData.Factory<>(GraveData::new, GraveData::load, null);'),
    (r'\.getDataStorage\(\)\.computeIfAbsent\(TYPE\)', '.getDataStorage().computeIfAbsent(TYPE, Graves.MODID + "_graves")'),
    (r'    private static final com\.mojang\.serialization\.Codec<GraveData> CODEC = [^\n]*\n', ''),
    # Chat events were classes with an action.
    (r'new HoverEvent\.ShowText\(', 'new HoverEvent(HoverEvent.Action.SHOW_TEXT, '),
    (r'new HoverEvent\.ShowItem\((\w+)\)', r'new HoverEvent(HoverEvent.Action.SHOW_ITEM, new HoverEvent.ItemStackInfo(\1))'),
    (r'new ClickEvent\.RunCommand\(', 'new ClickEvent(ClickEvent.Action.RUN_COMMAND, '),
    (r'\bisBrightOutside\(\)', 'isDay()'),
    # Tooltips were a list.
    (r'carriedTooltip\(ItemStack stack, java\.util\.function\.Consumer<Component> lines\)', r'carriedTooltip(ItemStack stack, java.util.List<Component> lines)'),
    (r'appendHoverText\(ItemStack stack, Item\.TooltipContext ctx, net\.minecraft\.world\.item\.component\.TooltipDisplay display, java\.util\.function\.Consumer<Component> lines, TooltipFlag flag\)',
     'appendHoverText(ItemStack stack, Item.TooltipContext ctx, java.util.List<Component> lines, TooltipFlag flag)'),
    (r'\blines\.accept\(', 'lines.add('),
    (r'super\.appendHoverText\(stack, ctx, display, lines, flag\)', 'super.appendHoverText(stack, ctx, lines, flag)'),
    # Components applied to block entities
    (r'applyImplicitComponents\(net\.minecraft\.core\.component\.DataComponentGetter input\)', 'applyImplicitComponents(BlockEntity.DataComponentInput input)'),
    # Block entity renderers got no camera position.
    (r'public void render\((\w+) be, float pt, PoseStack ps, net\.minecraft\.client\.renderer\.MultiBufferSource buffers, int light, int overlay, Vec3 cam\) \{',
     r'public void render(\1 be, float pt, PoseStack ps, net.minecraft.client.renderer.MultiBufferSource buffers, int light, int overlay) {\n        Vec3 cam = net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();'),
    # Removal: onRemove dropped the contents.
    (r'protected void affectNeighborsAfterRemoval\(BlockState state, ServerLevel level, BlockPos pos, boolean moved\) \{\n\s*net\.minecraft\.world\.Containers\.updateNeighboursAfterDestroy\(state, level, pos\);\n\s*\}',
     'protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {\n'
     '        net.minecraft.world.Containers.dropContentsOnDestroy(state, newState, level, pos);\n'
     '        super.onRemove(state, level, pos, newState, moved);\n    }'),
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
            if 'Nbt.' in text and 'package com.alexgodly.graves;' not in text:
                text = re.sub(r'(package [^;]+;\n)', r'\1\nimport com.alexgodly.graves.Nbt;', text, count=1)
            if 'BlockEntity.DataComponentInput' in text and 'import net.minecraft.world.level.block.entity.BlockEntity;' not in text:
                text = re.sub(r'(package [^;]+;\n)', r'\1\nimport net.minecraft.world.level.block.entity.BlockEntity;', text, count=1)
            with open(dst, 'w') as fh:
                fh.write(text)
    for f in os.listdir(SHIM):
        shutil.copy(os.path.join(SHIM, f), os.path.join(OUT, 'com', 'alexgodly', 'graves', f))
    print('v124 written')


if __name__ == '__main__':
    main()
