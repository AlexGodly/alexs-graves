"""Creates neoforge-1.20.2 and neoforge-1.20.4 from the Forge 1.20.1 loader code (early NeoForge kept Forge's API shape)."""
import json, os, re, shutil

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SMOOCH = os.path.join(os.path.dirname(ROOT), 'smooch')
SRC = os.path.join(ROOT, 'forge-1.20.1')

PKG = [
    ('net.minecraftforge.api.distmarker', 'net.neoforged.api.distmarker'),
    ('net.minecraftforge.eventbus.api', 'net.neoforged.bus.api'),
    ('net.minecraftforge.fml', 'net.neoforged.fml'),
    ('import net.minecraftforge.common.MinecraftForge;', 'import net.neoforged.neoforge.common.NeoForge;'),
    ('MinecraftForge.EVENT_BUS', 'NeoForge.EVENT_BUS'),
    ('net.minecraftforge.client', 'net.neoforged.neoforge.client'),
    ('net.minecraftforge.event', 'net.neoforged.neoforge.event'),
    ('net.minecraftforge.network', 'net.neoforged.neoforge.network'),
    ('net.minecraftforge.registries', 'net.neoforged.neoforge.registries'),
    ('net.minecraftforge.common', 'net.neoforged.neoforge.common'),
]
REG = {'BLOCKS': 'BLOCK', 'ITEMS': 'ITEM', 'BLOCK_ENTITY_TYPES': 'BLOCK_ENTITY_TYPE', 'MENU_TYPES': 'MENU',
       'RECIPE_SERIALIZERS': 'RECIPE_SERIALIZER'}

NET_1204 = '''
    /** NeoForge 1.20.4 payloads: wrap our packets so NeoForge can route them. */
    record Wire(Payloads.Payload p) implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
        @Override
        public void write(net.minecraft.network.FriendlyByteBuf b) {
            p.write(b);
        }

        @Override
        public net.minecraft.resources.ResourceLocation id() {
            return p.channel();
        }
    }

    static void network(IEventBus bus) {
        bus.addListener((net.neoforged.neoforge.network.event.RegisterPayloadHandlerEvent e) -> {
            var r = e.registrar(Graves.MODID).versioned("1").optional();
            r.play(Payloads.Action.ID, b -> new Wire(Payloads.Action.read(b)), h -> h.server((w, ctx) -> ctx.workHandler().execute(() ->
                    ctx.player().ifPresent(pl -> { if (pl instanceof ServerPlayer sp) ServerNet.handle(sp, (Payloads.Action) w.p()); }))));
            r.play(Payloads.Menu.ID, b -> new Wire(Payloads.Menu.read(b)), h -> h.client((w, ctx) -> ctx.workHandler().execute(() -> ClientNet.onMenu((Payloads.Menu) w.p()))));
            r.play(Payloads.View.ID, b -> new Wire(Payloads.View.read(b)), h -> h.client((w, ctx) -> ctx.workHandler().execute(() -> ClientNet.onView((Payloads.View) w.p()))));
        });
        Payloads.toClient = (p, pl) -> net.neoforged.neoforge.network.PacketDistributor.PLAYER.with(p).send(new Wire(pl));
    }
'''


def convert(text, ver):
    for a, b in PKG:
        text = text.replace(a, b)
    text = text.replace('id -> new PathPackResources(id, path, false)', 'new PathPackResources.PathResourcesSupplier(path, false)')
    text = text.replace('package com.alexgodly.graves.forge;', 'package com.alexgodly.graves.neoforge;')
    text = text.replace('GravesForgeClient', 'GravesNeoForgeClient').replace('GravesForge', 'GravesNeoForge').replace('ForgeItems', 'NeoForgeItems')
    text = text.replace('import net.neoforged.neoforge.registries.ForgeRegistries;', 'import net.minecraft.core.registries.Registries;')
    text = re.sub(r'ForgeRegistries\.(\w+)', lambda m: 'Registries.' + REG.get(m.group(1), m.group(1)), text)
    text = text.replace('import net.neoforged.neoforge.registries.RegistryObject;\n', '')
    text = re.sub(r'\bRegistryObject<', 'java.util.function.Supplier<', text)
    text = text.replace('RegistryObject::get', 'java.util.function.Supplier::get')
    text = re.sub(r'public GravesNeoForge\(\) \{\n\s*IEventBus bus = FMLJavaModLoadingContext\.get\(\)\.getModEventBus\(\);', 'public GravesNeoForge(IEventBus bus) {', text)
    text = text.replace('import net.neoforged.fml.javafmlmod.FMLJavaModLoadingContext;\n', '')
    text = re.sub(r'DistExecutor\.unsafeRunWhenOn\(Dist\.CLIENT, \(\) -> \(\) -> ([^;]*?)\);', r'if (FMLEnvironment.dist == Dist.CLIENT) \1;', text)
    text = text.replace('import net.neoforged.fml.DistExecutor;\n', '')
    if ver == '1.20.2':
        text = text.replace('import net.neoforged.neoforge.network.NetworkDirection;', 'import net.neoforged.neoforge.network.PlayNetworkDirection;')
        text = text.replace('NetworkDirection.PLAY_TO', 'PlayNetworkDirection.PLAY_TO')
        text = text.replace('ctx.get().getSender()', 'ctx.getSender()').replace('ctx.get().setPacketHandled(true)', 'ctx.setPacketHandled(true)')
        text = text.replace('import net.neoforged.neoforge.network.simple.SimpleChannel;', 'import net.neoforged.neoforge.network.simple.SimpleChannel;')
    else:
        # Drop the SimpleChannel setup; register payloads instead.
        text = re.sub(r'    static final SimpleChannel CHANNEL = .*?;\n', '', text, flags=re.S)
        text = re.sub(r'        CHANNEL\.messageBuilder\(Payloads\.Action\.class.*?\.add\(\);\n.*?\.add\(\);\n.*?\.add\(\);\n', '        network(bus);\n', text, flags=re.S)
        text = re.sub(r'        Payloads\.toClient = \(p, pl\) -> CHANNEL\.send\([^;]*\);\n', '', text)
        text = text.replace('Payloads.toServer = pl -> GravesNeoForge.CHANNEL.sendToServer(pl);',
                            'Payloads.toServer = pl -> net.neoforged.neoforge.network.PacketDistributor.SERVER.noArg().send(new GravesNeoForge.Wire(pl));')
        for imp in ('NetworkRegistry', 'NetworkDirection', 'NetworkEvent', 'simple.SimpleChannel', 'PacketDistributor'):
            text = text.replace('import net.neoforged.neoforge.network.%s;\n' % imp, '')
        if 'public GravesNeoForge(IEventBus bus)' in text:
            i = text.rindex('}')
            text = text[:i] + NET_1204 + text[i:]
    return text


def make(ver):
    d = os.path.join(ROOT, 'neoforge-' + ver)
    shutil.rmtree(d, ignore_errors=True)
    sm = os.path.join(SMOOCH, 'neoforge-' + ver)
    os.makedirs(os.path.join(d, 'src', 'main', 'java', 'com', 'alexgodly', 'graves', 'neoforge'))
    shutil.copytree(os.path.join(sm, 'gradle'), os.path.join(d, 'gradle'))
    for f in ('gradlew', 'gradlew.bat', 'settings.gradle', 'gradle.properties'):
        shutil.copy(os.path.join(sm, f), os.path.join(d, f))
    s = open(os.path.join(d, 'settings.gradle')).read().replace('smooch', 'alexs-graves')
    open(os.path.join(d, 'settings.gradle'), 'w').write(s)
    p = open(os.path.join(d, 'gradle.properties')).read()
    p = re.sub(r'^mod_version=.*$', 'mod_version=1.0.0', p, flags=re.M)
    p = re.sub(r'^cloth_config_version=.*\n', '', p, flags=re.M)
    open(os.path.join(d, 'gradle.properties'), 'w').write(p)
    g = open(os.path.join(sm, 'build.gradle')).read()
    g = g.replace("archivesName = 'smooch'", "archivesName = 'alexs-graves'")
    cv = 'v' + ver.replace('.', '')
    g = re.sub(r"        java\.srcDir '\.\./common/v\w+'\n        resources\.srcDir '\.\./common/assets'\n        if \(cloth_config_version == 'none'\) \{\n.*?\n        \}",
               "        java.srcDir '../common/%s'\n        resources {\n            srcDir '../common/assets'\n            srcDir '../common/data120'\n"
               "            exclude 'data/alexs_graves/recipe/**', 'data/alexs_graves/loot_table/**', 'data/minecraft/tags/block/**'\n        }" % cv, g, flags=re.S)
    g = re.sub(r"\n    if \(cloth_config_version != 'none'\) \{\n.*?\n    \}", '', g, flags=re.S)
    g = g.replace("processResources {", "processResources {\n    duplicatesStrategy = DuplicatesStrategy.INCLUDE", 1)
    g += "\njar {\n    manifest {\n        attributes('MixinConfigs': 'alexs_graves.mixins.json')\n    }\n}\n"
    open(os.path.join(d, 'build.gradle'), 'w').write(g)
    # Loader code
    for f in os.listdir(os.path.join(SRC, 'src', 'main', 'java', 'com', 'alexgodly', 'graves', 'forge')):
        text = convert(open(os.path.join(SRC, 'src', 'main', 'java', 'com', 'alexgodly', 'graves', 'forge', f)).read(), ver)
        name = f.replace('GravesForge', 'GravesNeoForge').replace('ForgeItems', 'NeoForgeItems')
        open(os.path.join(d, 'src', 'main', 'java', 'com', 'alexgodly', 'graves', 'neoforge', name), 'w').write(text)
    # mods.toml
    meta = os.path.join(d, 'src', 'main', 'resources', 'META-INF')
    os.makedirs(meta)
    t = open(os.path.join(SRC, 'src', 'main', 'resources', 'META-INF', 'mods.toml')).read()
    t = re.sub(r'loaderVersion = "[^"]*"', 'loaderVersion = "[1,)"', t)
    t = t.replace('modId = "forge"', 'modId = "neoforge"')
    t = re.sub(r'(modId = "neoforge"\n(?:.*\n)*?versionRange = )"[^"]*"', r'\1"[%s,)"' % ver[2:], t)
    rng = {'1.20.2': '[1.20.2,1.20.3)', '1.20.4': '[1.20.3,1.20.5)'}[ver]
    t = re.sub(r'(modId = "minecraft"\n(?:.*\n)*?versionRange = )"[^"]*"', r'\1"%s"' % rng, t)
    if '[[mixins]]' not in t:
        t = t.replace('[[mods]]', '[[mixins]]\nconfig = "alexs_graves.mixins.json"\n\n[[mods]]', 1)
    open(os.path.join(meta, 'mods.toml'), 'w').write(t)
    for f in os.listdir(os.path.join(SRC, 'src', 'main', 'resources')):
        if f != 'META-INF':
            src = os.path.join(SRC, 'src', 'main', 'resources', f)
            (shutil.copytree if os.path.isdir(src) else shutil.copy)(src, os.path.join(d, 'src', 'main', 'resources', f))
    m = json.load(open(os.path.join(ROOT, 'publish', 'matrix.json')))
    if not any(e['dir'] == 'neoforge-' + ver for e in m):
        m.append({'dir': 'neoforge-' + ver, 'java': 17})
        json.dump(m, open(os.path.join(ROOT, 'publish', 'matrix.json'), 'w'))
    print('made', d)


if __name__ == '__main__':
    for v in ('1.20.2', '1.20.4'):
        make(v)
