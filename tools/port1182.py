"""Makes common/v1182 (Minecraft 1.18.2) from common/v1192. Run tools/port1192.py first."""
import os, re, shutil

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, 'common', 'v1192')
OUT = os.path.join(ROOT, 'common', 'v1182')

SUBS = [
    (r'import net\.minecraft\.util\.RandomSource;', 'import java.util.Random;'),
    (r'net\.minecraft\.util\.RandomSource', 'java.util.Random'),
    (r'RandomSource\.create\(\)', 'new Random()'),
    (r'\bRandomSource\b', 'Random'),
    (r'import net\.minecraft\.core\.UUIDUtil;\n', ''),
    (r'UUIDUtil\.getOrCreatePlayerUUID\(', 'net.minecraft.world.entity.player.Player.createPlayerUUID('),
    # Chat components were classes of their own.
    (r'(?:net\.minecraft\.network\.chat\.)?Component\.literal\(', 'new net.minecraft.network.chat.TextComponent('),
    (r'(?:net\.minecraft\.network\.chat\.)?Component\.translatable\(', 'new net.minecraft.network.chat.TranslatableComponent('),
    (r'(?:net\.minecraft\.network\.chat\.)?Component\.empty\(\)', 'new net.minecraft.network.chat.TextComponent("")'),
    (r'import net\.minecraft\.network\.chat\.contents\.TranslatableContents;\n', ''),
    (r'\.getContents\(\) instanceof (?:net\.minecraft\.network\.chat\.contents\.)?TranslatableContents ', ' instanceof net.minecraft.network.chat.TranslatableComponent '),
    (r'Items\.MUD_BRICKS', 'Items.BRICKS'),
    (r'(?<![\w.])rebuildWidgets\(\);', 'this.init(this.minecraft, this.width, this.height);'),
    # ModelPart had no scale or saved starting pose yet.
    (r'(\w+(?:\.\w+)*)\.resetPose\(\);', r'Poses.reset(\1);'),
    (r'\n[^\n]*\.xScale = [^\n]*\.zScale = [^;]*;', ''),
    (r'\n[^\n]*\.[xyz]Scale = [^\n]*\.[xyz]Scale;', ''),
]


def close_paren(text, i):
    """Index of the ')' matching the '(' at text[i]."""
    depth = 0
    j = i
    in_str = False
    while j < len(text):
        ch = text[j]
        if in_str:
            if ch == '\\':
                j += 2
                continue
            if ch == '"':
                in_str = False
        elif ch == '"':
            in_str = True
        elif ch == '(':
            depth += 1
        elif ch == ')':
            depth -= 1
            if depth == 0:
                return j
        j += 1
    raise ValueError('unbalanced')


def messages(text):
    """sendSystemMessage(c): players take a sender id, command sources use sendSuccess."""
    out = []
    pos = 0
    for m in re.finditer(r'([\w$]+(?:\(\))?)\.sendSystemMessage\(', text):
        if m.start() < pos:
            continue
        recv = m.group(1)
        open_i = m.end() - 1
        close_i = close_paren(text, open_i)
        args = text[open_i + 1:close_i]
        out.append(text[pos:m.start()])
        if recv in ('s', 'src', 'source') or recv.endswith('getSource()'):
            out.append(f'{recv}.sendSuccess({args}, false)')
        else:
            out.append(f'{recv}.sendMessage({args}, net.minecraft.Util.NIL_UUID)')
        pos = close_i + 1
    out.append(text[pos:])
    return ''.join(out)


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
            text = messages(text)
            with open(dst, 'w') as fh:
                fh.write(text)
    shim = os.path.join(OUT, 'com/alexgodly/graves/client')
    with open(os.path.join(shim, 'Poses.java'), 'w') as fh:
        fh.write('''package com.alexgodly.graves.client;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;

/** Puts model parts back where they started (ModelPart.resetPose arrived in 1.19). */
final class Poses {
    private static final Map<ModelPart, PartPose> START = new WeakHashMap<>();

    private Poses() {}

    static void reset(ModelPart p) {
        PartPose start = START.computeIfAbsent(p, ModelPart::storePose);
        p.loadPose(start);
    }
}
''')
    g = os.path.join(shim, 'GuiGraphics.java')
    text = open(g).read().rstrip()
    assert text.endswith('}')
    text = text[:-1] + '''
    public void enableScissor(int x1, int y1, int x2, int y2) {
        var w = mc.getWindow();
        double s = w.getGuiScale();
        RenderSystem.enableScissor((int) (x1 * s), (int) (w.getHeight() - y2 * s),
                (int) Math.max(0, (x2 - x1) * s), (int) Math.max(0, (y2 - y1) * s));
    }

    public void disableScissor() {
        RenderSystem.disableScissor();
    }
}
'''
    open(g, 'w').write(text)
    print('v1182 written')


if __name__ == '__main__':
    main()
