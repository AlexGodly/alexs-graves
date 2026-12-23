"""Rewrites Mojang class names to the MCP class names Forge 1.16.5 compiles against.

    python3 tools/mcpify.py tools/classmap1165.txt <src dir> <out dir>

Method and field names stay as they are (Forge's official mappings cover those).
"""
import os, re, shutil, sys


def load(path):
    table = {}
    for line in open(path):
        a, b = line.split()
        table[a] = b
    return table


def convert(text, table):
    # descriptors in mixin strings: Lnet/minecraft/...;
    def desc(m):
        name = m.group(1).replace('/', '.')
        return 'L' + table.get(name, name).replace('.', '/') + ';'
    text = re.sub(r'L(net/minecraft/[\w/$]+);', desc, text)
    text = re.sub(r'L(com/mojang/[\w/$]+);', desc, text)

    imported = set(re.findall(r'^import ((?:net\.minecraft|com\.mojang)\.[\w.]+);', text, re.M))
    # fully qualified names, longest first (inner classes written with dots)
    full = sorted(table.items(), key=lambda kv: -len(kv[0]))
    for a, b in full:
        dotted_a, dotted_b = a.replace('$', '.'), b.replace('$', '.')
        if dotted_a in text:
            text = re.sub(r'(?<![\w.])' + re.escape(dotted_a) + r'\b', dotted_b, text)
    # short names of imported classes, and their inner classes
    for imp in imported:
        if imp not in table:
            continue
        new = table[imp]
        short_a, short_b = imp.rsplit('.', 1)[1], new.rsplit('.', 1)[1]
        for a, b in table.items():
            if a.startswith(imp + '$'):
                ia, ib = a[len(imp) + 1:].replace('$', '.'), b[len(new) + 1:].replace('$', '.')
                if ia != ib:
                    text = re.sub(r'(?<![\w.])' + re.escape(short_a + '.' + ia) + r'\b', short_a + '.' + ib, text)
        if short_a != short_b:
            text = re.sub(r'(?<![\w."])' + short_a + r'\b', short_b, text)
    return text


def main(mapfile, src, dst):
    table = load(mapfile)
    shutil.rmtree(dst, ignore_errors=True)
    for root, _, files in os.walk(src):
        for f in files:
            p = os.path.join(root, f)
            out = os.path.join(dst, os.path.relpath(p, src))
            os.makedirs(os.path.dirname(out), exist_ok=True)
            if f.endswith('.java'):
                open(out, 'w').write(convert(open(p).read(), table))
            else:
                shutil.copy(p, out)


if __name__ == '__main__':
    main(*sys.argv[1:4])
