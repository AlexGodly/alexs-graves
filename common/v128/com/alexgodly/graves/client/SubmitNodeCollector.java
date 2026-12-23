package com.alexgodly.graves.client;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.phys.Vec3;

/** Draws straight into the buffers, with the same calls newer versions queue up. */
public final class SubmitNodeCollector {
    private final MultiBufferSource buffers;

    public SubmitNodeCollector(MultiBufferSource buffers) {
        this.buffers = buffers;
    }

    public void submitModel(PosedModel model, PosedModel.Pose pose, PoseStack ps, RenderType type, int light, int overlay, int tint,
                            Object sprite, int outline, Object crumbling) {
        model.setupAnim(pose);
        model.renderToBuffer(ps, buffers.getBuffer(type), light, overlay, tint);
    }

    public void submitNameTag(PoseStack ps, Vec3 at, int y, Component text, boolean seeThrough, int light, double dist, CameraRenderState cam) {
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        ps.pushPose();
        ps.translate(at.x, at.y, at.z);
        ps.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
        ps.scale(0.025f, -0.025f, 0.025f);
        var m = ps.last().pose();
        float x = -font.width(text) / 2f;
        int bg = (int) (mc.options.getBackgroundOpacity(0.25f) * 255f) << 24;
        font.drawInBatch(text, x, y, 0x20FFFFFF, false, m, buffers, Font.DisplayMode.SEE_THROUGH, bg, light);
        font.drawInBatch(text, x, y, 0xFFFFFFFF, false, m, buffers, Font.DisplayMode.NORMAL, 0, light);
        ps.popPose();
    }

    public void submitText(PoseStack ps, float x, float y, FormattedCharSequence line, boolean shadow, Font.DisplayMode mode, int light,
                           int color, int background, int outline) {
        Font font = Minecraft.getInstance().font;
        if (outline != 0) font.drawInBatch8xOutline(line, x, y, color, outline, ps.last().pose(), buffers, light);
        else font.drawInBatch(line, x, y, color, shadow, ps.last().pose(), buffers, mode, background, light);
    }
}
