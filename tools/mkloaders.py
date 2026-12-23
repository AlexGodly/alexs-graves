"""Creates the NeoForge and Forge build folders for Minecraft 1.21.2-1.21.11 from the 26.3 ones and the Smooch templates."""
import json, os, re, shutil, sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SMOOCH = os.path.join(os.path.dirname(ROOT), 'smooch')

# folder version -> (common source, minecraft range for the toml, extra resource folders)
VERSIONS = {
    '1.21.3': ('v124', '[1.21.2,1.21.4)', ['res1219', 'res128']),
    '1.21.4': ('v124', '[1.21.4,1.21.5)', ['res1219', 'res128']),
    '1.21.5': ('v125', '[1.21.5,1.21.6)', ['res1219', 'res128']),
    '1.21.8': ('v128', '[1.21.6,1.21.9)', ['res1219', 'res128']),
    '1.21.10': ('v1210', '[1.21.9,1.21.11)', ['res1219']),
    '1.21.11': ('v1211', '[1.21.11,1.21.12)', ['res1219']),
}

TYPES = '''        Content.TYPES = new Content.TypeMaker() {
            @Override
            public <T extends net.minecraft.world.level.block.entity.BlockEntity> net.minecraft.world.level.block.entity.BlockEntityType<T> make(
                    java.util.function.BiFunction<net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState, T> make,
                    java.util.Set<net.minecraft.world.level.block.Block> blocks) {
                return new net.minecraft.world.level.block.entity.BlockEntityType<>(make::apply, blocks);
            }
        };
'''


def resources_block(extra):
    dirs = ['common/assets', 'common/res26'] + ['common/' + e for e in extra]
    src = '\n'.join("            srcDir '../%s'" % d for d in dirs)
    later = {d: dirs[i + 1:] for i, d in enumerate(dirs)}
    lines = []
    for d, rest in later.items():
        if rest:
            cond = ' || '.join("new File(file('../%s'), it.path).exists()" % r for r in rest)
            lines.append("        if (it.file.path.contains('%s') && (%s)) it.exclude()" % (d, cond))
    each = '    eachFile {\n' + '\n'.join(lines) + '\n    }'
    return src + "\n            exclude 'pack.mcmeta'", each


def gradle(loader, ver, src, extra):
    base = open(os.path.join(ROOT, loader + '-26.3', 'build.gradle')).read()
    sm = open(os.path.join(SMOOCH, '%s-%s' % (loader, ver), 'build.gradle')).read()
    plugins = re.search(r'plugins \{.*?\n\}', sm, re.S).group(0)
    base = re.sub(r'plugins \{.*?\n\}', plugins, base, count=1, flags=re.S)
    base = base.replace('JavaLanguageVersion.of(25)', 'JavaLanguageVersion.of(21)')
    if loader == 'forge':
        base = base.replace('minecraft {\n\n}', "minecraft {\n    mappings channel: 'official', version: minecraft_version\n}")
    res_src, each = resources_block(extra)
    base = re.sub(r"        java\.srcDir '\.\./common/v\w+'\n        resources \{\n.*?\n        \}",
                  "        java.srcDir '../common/%s'\n        resources {\n%s\n        }" % (src, res_src), base, count=1, flags=re.S)
    base = re.sub(r"    def res26 = file\('\.\./common/res26'\)\n    eachFile \{[^\n]*\}", each, base, count=1)
    return base


def java_fix(text, ver, loader):
    old = ver in ('1.21.3', '1.21.4', '1.21.5', '1.21.8', '1.21.10')
    if old:
        text = text.replace('net.minecraft.resources.Identifier', 'net.minecraft.resources.ResourceLocation')
    if 'Content.blocks(r)' in text or 'Content.Reg r = new Content.Reg()' in text:
        text = text.replace('        Graves.init(', TYPES + '        Graves.init(', 1)
    if loader == 'neoforge' and ver in ('1.21.3', '1.21.4', '1.21.5'):
        text = text.replace('Payloads.toServer = ClientPacketDistributor::sendToServer;', 'Payloads.toServer = p -> net.neoforged.neoforge.network.PacketDistributor.sendToServer(p);')
        text = text.replace('import net.neoforged.neoforge.client.network.ClientPacketDistributor;\n', '')
    return text


def make(loader, ver):
    src, rng, extra = VERSIONS[ver]
    d = os.path.join(ROOT, '%s-%s' % (loader, ver))
    shutil.rmtree(d, ignore_errors=True)
    shutil.copytree(os.path.join(ROOT, loader + '-26.3'), d, ignore=shutil.ignore_patterns('build', '.gradle'))
    with open(os.path.join(d, 'build.gradle'), 'w') as fh:
        fh.write(gradle(loader, ver, src, extra))
    props = open(os.path.join(SMOOCH, '%s-%s' % (loader, ver), 'gradle.properties')).read()
    mine = open(os.path.join(d, 'gradle.properties')).read()
    for k in ('minecraft_version', 'neo_version', 'forge_version'):
        m = re.search(r'^%s=(.*)$' % k, props, re.M)
        if m:
            mine = re.sub(r'^%s=.*$' % k, '%s=%s' % (k, m.group(1)), mine, flags=re.M)
    with open(os.path.join(d, 'gradle.properties'), 'w') as fh:
        fh.write(mine)
    for w in ('gradle-wrapper.properties', 'gradle-wrapper.jar'):
        shutil.copy(os.path.join(SMOOCH, '%s-%s' % (loader, ver), 'gradle', 'wrapper', w), os.path.join(d, 'gradle', 'wrapper', w))
    toml = os.path.join(d, 'src', 'main', 'resources', 'META-INF', 'neoforge.mods.toml' if loader == 'neoforge' else 'mods.toml')
    t = open(toml).read()
    t = re.sub(r'(modId = "minecraft"\n(?:.*\n)*?versionRange = )"[^"]*"', r'\1"%s"' % rng, t)
    t = t.replace('"[66,)"', '"[@MAJOR@,)"')
    if loader == 'neoforge':
        t = re.sub(r'(modId = "neoforge"\n(?:.*\n)*?versionRange = )"[^"]*"', r'\1"[1,)"', t)
    with open(toml, 'w') as fh:
        fh.write(t)
    for dp, _, files in os.walk(os.path.join(d, 'src', 'main', 'java')):
        for f in files:
            p = os.path.join(dp, f)
            text = java_fix(open(p).read(), ver, loader)
            with open(p, 'w') as fh:
                fh.write(text)
    return '%s-%s' % (loader, ver)


if __name__ == '__main__':
    made = [make(l, v) for v in (sys.argv[2:] or VERSIONS) for l in (sys.argv[1].split(',') if len(sys.argv) > 1 else ('neoforge', 'forge'))]
    p = os.path.join(ROOT, 'publish', 'matrix.json')
    m = json.load(open(p))
    have = {e['dir'] for e in m}
    for d in made:
        if d not in have:
            m.append({'dir': d, 'java': 21})
    json.dump(m, open(p, 'w'))
    print(made)
