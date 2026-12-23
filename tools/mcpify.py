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
    # fully qualified names in one pass (inner classes written with dots)
    fq = {a.replace('$', '.'): b.replace('$', '.') for a, b in table.items()}
    pat = re.compile(r'(?<![\w.])((?:net\.minecraft|com\.mojang)(?:\.\w+)+)')

    def fq_sub(m):
        name = m.group(1)
        # longest known prefix that is a class
        parts = name.split('.')
        for i in range(len(parts), 1, -1):
            head = '.'.join(parts[:i])
            if head in fq:
                return fq[head] + ('.' + '.'.join(parts[i:]) if i < len(parts) else '')
        return name
    text = pat.sub(fq_sub, text)
    # short names of imported classes (and Outer.Inner) in one pass
    short = {}
    for imp in imported:
        if imp not in table:
            continue
        new = table[imp]
        sa, sb = imp.rsplit('.', 1)[1], new.rsplit('.', 1)[1]
        for a, b in table.items():
            if a.startswith(imp + '$'):
                ia, ib = a[len(imp) + 1:].replace('$', '.'), b[len(new) + 1:].replace('$', '.')
                if ia != ib:
                    short[sa + '.' + ia] = sb + '.' + ib
        if sa != sb:
            short[sa] = sb
    if short:
        keys = sorted(short, key=len, reverse=True)
        sp = re.compile(r'(?<![\w."])(' + '|'.join(re.escape(k) for k in keys) + r')\b')
        lines = text.split('\n')
        lines = [l if l.startswith('import ') or l.startswith('package ') else sp.sub(lambda m: short[m.group(1)], l) for l in lines]
        text = '\n'.join(lines)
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
