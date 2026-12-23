package com.alexgodly.graves.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.model.Model;

/** Model.renderToBuffer with a packed ARGB colour (it took four floats before 1.21). */
public final class ModelTint {
    private ModelTint() {}

    public static void render(Model m, PoseStack ps, VertexConsumer vc, int light, int overlay, int argb) {
        float a = ((argb >>> 24) & 255) / 255f, r = ((argb >> 16) & 255) / 255f, g = ((argb >> 8) & 255) / 255f, b = (argb & 255) / 255f;
        m.renderToBuffer(ps, vc, light, overlay, r, g, b, a);
    }
}
