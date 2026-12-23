"""Makes common/v261 (Minecraft 26.1) from common/v262. Run tools/port262.py first."""
import os, re, shutil

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, 'common', 'v262')
OUT = os.path.join(ROOT, 'common', 'v261')

SUBS = [
    (r'\b(Minecraft\.getInstance\(\)|minecraft|mc)\.gui\.setScreen\(', r'\1.setScreen('),
    (r'\b(mc|minecraft)\.gui\.screen\(\)', r'\1.screen'),
    (r'(, false, s\.lightCoords), cam\);', r'\1, 0.0, cam);'),
    (r'new BlockEntityType<>\(', r'blockEntityType('),
]

# The block entity type constructor is private in 26.1, so build it the way vanilla does.
MAKER = '''
    @SuppressWarnings("unchecked")
    private static <T extends net.minecraft.world.level.block.entity.BlockEntity> BlockEntityType<T> blockEntityType(
            java.util.function.BiFunction<net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState, T> make, Set<Block> blocks) {
        try {
            Class<?> supplier = Class.forName("net.minecraft.world.level.block.entity.BlockEntityType$BlockEntitySupplier");
            Object factory = java.lang.reflect.Proxy.newProxyInstance(supplier.getClassLoader(), new Class<?>[]{supplier}, (proxy, method, args) -> {
                if (method.getName().equals("create")) return make.apply((net.minecraft.core.BlockPos) args[0], (net.minecraft.world.level.block.state.BlockState) args[1]);
                if (method.getName().equals("hashCode")) return System.identityHashCode(proxy);
                if (method.getName().equals("equals")) return proxy == args[0];
                return "BlockEntitySupplier";
            });
            var c = BlockEntityType.class.getDeclaredConstructor(supplier, Set.class);
            c.setAccessible(true);
            return (BlockEntityType<T>) c.newInstance(factory, blocks);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not create block entity type", e);
        }
    }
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
            if f == 'Content.java':
                i = text.rindex('}')
                text = text[:i] + MAKER + text[i:]
            with open(dst, 'w') as fh:
                fh.write(text)
    print('v261 written')


if __name__ == '__main__':
    main()
