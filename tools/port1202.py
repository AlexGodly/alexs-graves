"""Makes common/v1202 (Minecraft 1.20.2) and common/v1204 (1.20.3-1.20.4) from common/v120."""
import os, re, shutil, sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, 'common', 'v120')
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from port262 import add_codec

SUBS = [
    # Screens draw their own background from 1.20.2.
    (r'\n        renderBackground\(g\);\n(        super\.render\(g, mx, my, pt\);)', r'\n\1'),
    (r'public void renderBackground\(GuiGraphics g\) \{', 'public void renderBackground(GuiGraphics g, int mx, int my, float pt) {'),
    (r'public boolean mouseScrolled\(double mx, double my, double dy\)', 'public boolean mouseScrolled(double mx, double my, double dx, double dy)'),
    (r'super\.mouseScrolled\(mx, my, dy\)', 'super.mouseScrolled(mx, my, dx, dy)'),
    # Saved data factory
    (r'\.computeIfAbsent\(t -> load\(t, null\), GraveData::new, Graves\.MODID\)', '.computeIfAbsent(new SavedData.Factory<>(GraveData::new, t -> load(t, null), null), Graves.MODID)'),
    # Profiles are fetched by name.
    (r'public CompletableFuture<Profile> resolve\(\) \{\n\s*CompletableFuture<Profile> f = new CompletableFuture<>\(\);\n\s*SkullBlockEntity\.updateGameprofile\(profile, p -> f\.complete\(new Profile\(p\)\)\);\n\s*return f;',
     'public CompletableFuture<Profile> resolve(net.minecraft.server.MinecraftServer server) {\n'
     '        if (server.getProfileCache() == null) return CompletableFuture.completedFuture(this);\n'
     '        return server.getProfileCache().getAsync(profile.getName()).thenApplyAsync(o -> o.map(gp -> {\n'
     '            var r = server.getSessionService().fetchProfile(gp.getId(), true);\n'
     '            return new Profile(r != null ? r.profile() : gp);\n'
     '        }).orElse(this), net.minecraft.Util.backgroundExecutor());'),
    (r'p\.resolve\(\)\.thenAcceptAsync\(', 'p.resolve(level.getServer()).thenAcceptAsync('),
    # Recipes come in holders with their id.
    (r'for \(CraftingRecipe h : rm\.getAllRecipesFor\(RecipeType\.CRAFTING\)\) \{\n(\s*)if \(!h\.getId\(\)\.getNamespace\(\)\.equals\(Graves\.MODID\)\) continue;\n(\s*)Entry e = toEntry\(h, reg\);',
     r'for (var holder : rm.getAllRecipesFor(RecipeType.CRAFTING)) {\n\1CraftingRecipe h = holder.value();\n\1if (!holder.id().getNamespace().equals(Graves.MODID)) continue;\n\2Entry e = toEntry(holder.id(), h, reg);'),
    (r'private static Entry toEntry\(CraftingRecipe h, ', 'private static Entry toEntry(ResourceLocation id, CraftingRecipe h, '),
    (r'new Entry\(h\.getId\(\), ', 'new Entry(id, '),
    (r'public MaterialCoffinRecipe\(ResourceLocation id, CraftingBookCategory category\) \{\n(\s*)super\(id, category\);', r'public MaterialCoffinRecipe(CraftingBookCategory category) {\n\1super(category);'),
    # Skins
    (r'Map<MinecraftProfileTexture\.Type, MinecraftProfileTexture> map = mc\.getSkinManager\(\)\.getInsecureSkinInformation\(profile\);.*?return new Skin\(DefaultPlayerSkin\.getDefaultSkin\(id\), "slim"\.equals\(DefaultPlayerSkin\.getSkinModelName\(id\)\)\);',
     'net.minecraft.client.resources.PlayerSkin s = mc.getSkinManager().getInsecureSkin(profile);\n'
     '        return new Skin(s.texture(), s.model() == net.minecraft.client.resources.PlayerSkin.Model.SLIM);'),
]


def write(out, codec):
    shutil.rmtree(out, ignore_errors=True)
    for dp, _, files in os.walk(SRC):
        for f in files:
            src = os.path.join(dp, f)
            dst = os.path.join(out, os.path.relpath(src, SRC))
            os.makedirs(os.path.dirname(dst), exist_ok=True)
            text = open(src).read()
            for a, b in SUBS:
                text = re.sub(a, b, text, flags=re.S)
            if codec:
                text = add_codec(text)
            with open(dst, 'w') as fh:
                fh.write(text)


def main():
    write(os.path.join(ROOT, 'common', 'v1202'), False)
    write(os.path.join(ROOT, 'common', 'v1204'), True)
    print('v1202, v1204 written')


if __name__ == '__main__':
    main()
