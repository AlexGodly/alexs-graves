"""Makes common/v1171 (Minecraft 1.17.1) from common/v1182. Run tools/port1182.py first."""
import os, re, shutil

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, 'common', 'v1182')
OUT = os.path.join(ROOT, 'common', 'v1171')

SUBS = [
    # Tags were looked up by name from the loaded tag collection.
    (r'import net\.minecraft\.tags\.TagKey;\n', ''),
    (r'private static final TagKey<Block> ORES = TagKey\.create\([^;]*\);',
     'private static final ResourceLocation ORES = new ResourceLocation("c", "ores");'),
    (r's\.is\(ORES\)',
     'java.util.Optional.ofNullable(net.minecraft.tags.SerializationTags.getInstance().getOrEmpty(net.minecraft.core.Registry.BLOCK_REGISTRY).getTag(ORES)).map(s::is).orElse(false)'),
    (r'JsonParser\.parseString\(', 'new JsonParser().parse('),
    (r'JsonParser\.parseString\(', 'new JsonParser().parse('),
    # Forge 1.17 can't ship MixinExtras, so plain Redirects.
    (r'import com\.llamalad7\.mixinextras\.injector\.wrapoperation\.Operation;\n', ''),
    (r'import com\.llamalad7\.mixinextras\.injector\.wrapoperation\.WrapOperation;', 'import org.spongepowered.asm.mixin.injection.Redirect;'),
    (r'@WrapOperation\(', '@Redirect('),
    (r'private boolean alexsGraves\$vampireDay\(Level level, Operation<Boolean> original\) \{\n(\s*)boolean day = original\.call\(level\);',
     r'private boolean alexsGraves$vampireDay(Level level) {\n\1boolean day = level.isDay();'),
    (r'isHoveredOrFocused\(\)', 'isHovered()'),
    # Block entities: save() returned the tag; update packets carried a type number.
    (r'public CompoundTag getUpdateTag\(\) \{.*?\n    \}', 'public CompoundTag getUpdateTag() {\n        return save(new CompoundTag());\n    }'),
    (r'public Packet<ClientGamePacketListener> getUpdatePacket\(\) \{\n\s*return ClientboundBlockEntityDataPacket\.create\(this\);\n    \}',
     'public ClientboundBlockEntityDataPacket getUpdatePacket() {\n        return new ClientboundBlockEntityDataPacket(worldPosition, 127, getUpdateTag());\n    }\n\n'
     '    /** Forge calls this; Fabric gets it from a client mixin. */\n'
     '    public void onDataPacket(net.minecraft.network.Connection net, ClientboundBlockEntityDataPacket pkt) {\n        load(pkt.getTag());\n    }'),
]


FORGE_PLAYER = [
]


def saves(text):
    m = re.search(r'protected void saveAdditional\(CompoundTag tag\) \{\n(\s*)super\.saveAdditional\(tag\);', text)
    if not m:
        return text
    start = text.index('{', m.start())
    depth = 0
    for j in range(start, len(text)):
        if text[j] == '{':
            depth += 1
        elif text[j] == '}':
            depth -= 1
            if depth == 0:
                break
    body = text[m.end():j]
    return (text[:m.start()] + 'public CompoundTag save(CompoundTag tag) {\n' + m.group(1) + 'super.save(tag);'
            + body.rstrip() + '\n' + m.group(1) + 'return tag;\n    ' + text[j:])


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
            text = saves(text)
            with open(dst, 'w') as fh:
                fh.write(text)
    # Forge 1.17 can't ship MixinExtras, so it gets a plain Redirect copy of PlayerMixin.
    # (Fabric keeps WrapOperation: Fabric API redirects the same call.)
    text = open(os.path.join(OUT, 'com/alexgodly/graves/mixin/PlayerMixin.java')).read()
    for a, b in FORGE_PLAYER:
        text = re.sub(a, b, text, flags=re.S)
    dst = os.path.join(ROOT, 'forge-1.17.1/src/main/java/com/alexgodly/graves/mixin/PlayerMixin.java')
    os.makedirs(os.path.dirname(dst), exist_ok=True)
    open(dst, 'w').write(text)
    print('v1171 written')


if __name__ == '__main__':
    main()
