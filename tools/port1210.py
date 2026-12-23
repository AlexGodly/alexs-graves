"""Makes common/v1210 (Minecraft 1.21.9-1.21.10) from common/v1211. Run tools/port1211.py first."""
import os, re, shutil

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, 'common', 'v1211')
OUT = os.path.join(ROOT, 'common', 'v1210')

OP = 'net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER'
SUBS = [
    # Identifier was ResourceLocation.
    (r'\bnet\.minecraft\.resources\.Identifier\b', 'net.minecraft.resources.ResourceLocation'),
    (r'\bIdentifier\b', 'ResourceLocation'),
    (r'\.id\(\)\.identifier\(\)', '.id().location()'),
    (r'\.dimension\(\)\.identifier\(\)', '.dimension().location()'),
    (r'\.identifier\(\)', '.location()'),
    # Permission levels were plain numbers.
    (r'net\.minecraft\.commands\.Commands\.hasPermission\(new net\.minecraft\.server\.permissions\.PermissionCheck\.Require\(' + re.escape(OP) + r'\)\)', 's -> s.hasPermission(2)'),
    (r'getSource\(\)\.permissions\(\)\.hasPermission\(' + re.escape(OP) + r'\)', 'getSource().hasPermission(2)'),
    (r'\.permissions\(\)\.hasPermission\(' + re.escape(OP) + r'\)', '.hasPermissions(2)'),
    # Game rules
    (r'import net\.minecraft\.world\.level\.gamerules\.GameRules;', 'import net.minecraft.world.level.GameRules;'),
    (r'getGameRules\(\)\.get\(GameRules\.KEEP_INVENTORY\)', 'getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)'),
    (r'getGameRules\(\)\.get\(GameRules\.PLAYERS_SLEEPING_PERCENTAGE\)', 'getGameRules().getInt(GameRules.RULE_PLAYERS_SLEEPING_PERCENTAGE)'),
    (r'getGameRules\(\)\.get\(GameRules\.ADVANCE_TIME\)', 'getGameRules().getBoolean(GameRules.RULE_DAYLIGHT)'),
    # Render types lived in RenderType itself.
    (r'import net\.minecraft\.client\.renderer\.rendertype\.RenderTypes;\n', ''),
    (r'import net\.minecraft\.client\.renderer\.rendertype\.RenderType;', 'import net.minecraft.client.renderer.RenderType;'),
    (r'\bnet\.minecraft\.client\.renderer\.rendertype\.RenderTypes\.', 'net.minecraft.client.renderer.RenderType.'),
    (r'\bRenderTypes\.', 'RenderType.'),
    (r'\bRenderTypes::', 'net.minecraft.client.renderer.RenderType::'),
    # GUI: no outline helper, and buttons drew in renderWidget.
    (r'\bg\.renderOutline\(', 'Theme.outline(g, '),
    (r'void renderContents\(GuiGraphics g, int mx, int my, float pt\)', 'void renderWidget(GuiGraphics g, int mx, int my, float pt)'),
    (r'\bnet\.minecraft\.client\.renderer\.rendertype\.RenderType\b', 'net.minecraft.client.renderer.RenderType'),
    (r'net\.minecraft\.client\.model\.player\.', 'net.minecraft.client.model.'),
]


OUTLINE = '''
    public static void outline(net.minecraft.client.gui.GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y + 1, x + 1, y + h - 1, color);
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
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
            if f == 'Theme.java':
                i = text.rindex('}')
                text = text[:i] + OUTLINE + text[i:]
            if 'ResourceLocation' in text and 'import net.minecraft.resources.ResourceLocation;' not in text and re.search(r'(?<![\w.])ResourceLocation\b', text):
                text = re.sub(r'(package [^;]+;\n)', r'\1\nimport net.minecraft.resources.ResourceLocation;', text, count=1)
            with open(dst, 'w') as fh:
                fh.write(text)
    print('v1210 written')


if __name__ == '__main__':
    main()
