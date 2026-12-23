package com.alexgodly.graves.client;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.client.renderer.model.ModelRenderer;

/** Puts model parts back where they started. */
final class Poses {
    private static final Map<ModelRenderer, float[]> START = new WeakHashMap<>();

    private Poses() {}

    static void reset(ModelRenderer p) {
        float[] s = START.computeIfAbsent(p, m -> new float[] {m.x, m.y, m.z, m.xRot, m.yRot, m.zRot});
        p.x = s[0]; p.y = s[1]; p.z = s[2];
        p.xRot = s[3]; p.yRot = s[4]; p.zRot = s[5];
    }
}
