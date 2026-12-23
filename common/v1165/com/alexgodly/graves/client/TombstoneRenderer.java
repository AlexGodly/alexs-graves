package com.alexgodly.graves.client;

import com.alexgodly.graves.GraveStyles;
import com.alexgodly.graves.StyleBlock;
import com.alexgodly.graves.TombstoneBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Draws the words on a written grave style, on its flat front face. */
public class TombstoneRenderer implements BlockEntityRenderer<TombstoneBlockEntity> {
    private final Font font;

    public TombstoneRenderer(BlockEntityRendererProvider.Context ctx) {
        this.font = ctx.getFont();
    }

    @Override
    public void render(TombstoneBlockEntity be, float pt, PoseStack ps, MultiBufferSource buffers, int light, int overlay) {
        if (!be.hasText()) return;
        BlockState st = be.getBlockState();
        if (!(st.getBlock() instanceof StyleBlock sb) || !sb.writable()) return;
        float[] p = GraveStyles.TEXT[sb.style];
        if (Minecraft.getInstance().player != null
                && Minecraft.getInstance().player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(be.getBlockPos())) > 32 * 32) return;
        Direction f = st.getValue(HorizontalDirectionalBlock.FACING);
        int n = 0;
        int widest = 1;
        for (int i = 0; i < be.lines.length; i++) {
            if (!be.lines[i].isEmpty()) n = i + 1;
            widest = Math.max(widest, font.width(be.lines[i]));
        }
        float w = (p[2] - p[0]) / 16f, h = (p[3] - p[1]) / 16f;
        float k = Math.min(Math.min(w * 0.94f / widest, h * 0.94f / (n * 10f)), 0.0125f);
        int color = be.color >= 0 ? DyeColor.byId(be.color).getTextColor() : (p[5] > 0.5f ? 0xE6DCC6 : 0x2B2622);

        ps.pushPose();
        ps.translate(0.5, 0, 0.5);
        ps.mulPose(Vector3f.YP.rotationDegrees(-(f.toYRot() + 180f)));
        ps.translate(-0.5, 0, -0.5);
        ps.translate((p[0] + p[2]) / 32f, (p[1] + p[3]) / 32f, p[4] / 16f - 0.004f);
        ps.mulPose(Vector3f.YP.rotationDegrees(180f));
        ps.scale(k, -k, k);
        int textLight = be.glow ? 0xF000F0 : light;
        for (int i = 0; i < n; i++) {
            FormattedCharSequence line = new net.minecraft.network.chat.TextComponent(be.lines[i]).getVisualOrderText();
            float x = -font.width(line) / 2f;
            float y = i * 10f - n * 10f / 2f + 1f;
            if (be.glow) {
                int outline = color == 0 ? 0xF0EBCC : darker(color);
                font.drawInBatch8xOutline(line, x, y, glowColor(color), outline, ps.last().pose(), buffers, textLight);
            } else {
                font.drawInBatch(line, x, y, color, false, ps.last().pose(), buffers, false, 0, textLight);
            }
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
}
