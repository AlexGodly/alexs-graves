package com.alexgodly.graves.client;

import com.alexgodly.graves.GraveStyles;
import com.alexgodly.graves.StyleBlock;
import com.alexgodly.graves.TombstoneBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Draws the words on a written grave style, on its flat front face. */
public class TombstoneRenderer implements BlockEntityRenderer<TombstoneBlockEntity> {
    private static final int[] TEXT_COLORS = {0xF0F0F0, 0xF9801D, 0xC74EBD, 0x3AB3DA, 0xFED83D, 0x80C71F, 0xF38BAA, 0x474F52, 0x9D9D97, 0x169C9C, 0x8932B8, 0x3C44AA, 0x835432, 0x5E7C16, 0xB02E26, 0x1D1D21};
    public static class State extends BlockEntityRenderState {
        String[] lines = new String[0];
        int style = -1, color;
        float yRot;
        boolean glow;
    }

    private final Font font;

    public TombstoneRenderer(BlockEntityRendererProvider.Context ctx) {
        this.font = ctx.getFont();
    }

    public State createRenderState() {
        return new State();
    }

    public void extractRenderState(TombstoneBlockEntity be, State s, float pt, Vec3 cam, ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(be, s, crumbling);
        s.style = -1;
        BlockState st = be.getBlockState();
        if (!be.hasText() || !(st.getBlock() instanceof StyleBlock sb) || !sb.writable()) return;
        if (cam.distanceToSqr(Vec3.atCenterOf(be.getBlockPos())) > 32 * 32) return;
        s.style = sb.style;
        Direction f = st.getValue(HorizontalDirectionalBlock.FACING);
        s.yRot = -(f.toYRot() + 180f);
        s.lines = be.lines.clone();
        float[] p = GraveStyles.TEXT[sb.style];
        s.color = be.color >= 0 ? TEXT_COLORS[be.color & 15] : (p[5] > 0.5f ? 0xE6DCC6 : 0x2B2622);
        s.glow = be.glow;
    }

    public void submit(State s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        if (s.style < 0) return;
        float[] p = GraveStyles.TEXT[s.style];
        int n = 0, widest = 1;
        for (int i = 0; i < s.lines.length; i++) {
            if (!s.lines[i].isEmpty()) n = i + 1;
            widest = Math.max(widest, font.width(s.lines[i]));
        }
        if (n == 0) return;
        float w = (p[2] - p[0]) / 16f, h = (p[3] - p[1]) / 16f;
        float k = Math.min(Math.min(w * 0.94f / widest, h * 0.94f / (n * 10f)), 0.0125f);
        ps.pushPose();
        ps.translate(0.5, 0, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees(s.yRot));
        ps.translate(-0.5, 0, -0.5);
        ps.translate((p[0] + p[2]) / 32f, (p[1] + p[3]) / 32f, p[4] / 16f - 0.004f);
        ps.mulPose(Axis.YP.rotationDegrees(180f));
        ps.scale(k, -k, k);
        int light = s.glow ? 0xF000F0 : s.lightCoords;
        int color = s.glow ? glowColor(s.color) : s.color | 0xFF000000;
        int outline = s.glow ? (s.color == 0 ? 0xFFF0EBCC : darker(s.color)) : 0;
        for (int i = 0; i < n; i++) {
            var line = Component.literal(s.lines[i]).getVisualOrderText();
            float x = -font.width(line) / 2f;
            float y = i * 10f - n * 10f / 2f + 1f;
            out.submitText(ps, x, y, line, false, Font.DisplayMode.POLYGON_OFFSET, light, color, 0, outline);
        }
        ps.popPose();
    }

    private static int glowColor(int c) {
        return c == 0x2B2622 ? 0xFFE6DCC6 : c | 0xFF000000;
    }

    private static int darker(int c) {
        int r = (int) (((c >> 16) & 255) * 0.4), g = (int) (((c >> 8) & 255) * 0.4), b = (int) ((c & 255) * 0.4);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    @Override
    public void render(TombstoneBlockEntity be, float pt, PoseStack ps, net.minecraft.client.renderer.MultiBufferSource buffers, int light, int overlay) {
        Vec3 cam = net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        State s = createRenderState();
        s.lightCoords = light;
        extractRenderState(be, s, pt, cam, null);
        submit(s, ps, new SubmitNodeCollector(buffers), null);
    }
}
