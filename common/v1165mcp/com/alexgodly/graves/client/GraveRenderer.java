package com.alexgodly.graves.client;

import java.util.Map;

import com.alexgodly.graves.GraveBlock;
import com.alexgodly.graves.GraveBlockEntity;
import com.alexgodly.graves.GraveStyles;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.util.math.vector.Vector3f;

import net.minecraft.util.text.TextFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.tileentity.TileEntityRenderer;
import net.minecraft.client.renderer.tileentity.SkullTileEntityRenderer;
import net.minecraft.util.Direction;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.block.SkullBlock;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.math.vector.Matrix4f;

/** Draws the owner's head on the grave and their name above it. */
public class GraveRenderer extends TileEntityRenderer<GraveBlockEntity> {
    private final net.minecraft.client.renderer.entity.model.PlayerModel<net.minecraft.entity.LivingEntity> wide, slim;
    private final FontRenderer font;

    public GraveRenderer(net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher d) {
        super(d);
        this.font = Minecraft.getInstance().font;
        this.wide = new net.minecraft.client.renderer.entity.model.PlayerModel<>(0f, false);
        this.slim = new net.minecraft.client.renderer.entity.model.PlayerModel<>(0f, true);
    }

    @Override
    public void render(GraveBlockEntity be, float partialTick, MatrixStack ps, IRenderTypeBuffer buffers, int light, int overlay) {
        BlockState st = be.getBlockState();
        if (!st.hasProperty(GraveBlock.FACING)) return;
        Direction f = st.getValue(GraveBlock.FACING);
        if (st.getBlock() instanceof com.alexgodly.graves.CorpseGraveBlock) {
            boolean buried = st.getValue(com.alexgodly.graves.CorpseGraveBlock.BURIED);
            if (!buried && be.profile != null) renderCorpse(be, f, ps, buffers, light);
            // a corpse next to a grave (be.corpse) leaves the labels to the grave
            if (!be.corpse) labels(be, ps, buffers, light, buried ? 0.75f : 0.95f);
            return;
        }
        int style = st.getValue(GraveBlock.STYLE);
        float[] h = GraveStyles.HEAD[style];
        float s = h[3];

        ps.pushPose();
        ps.translate(0.5, 0, 0.5);
        ps.mulPose(Vector3f.YP.rotationDegrees(-(f.toYRot() + 180f)));
        ps.translate(-0.5, 0, -0.5);
        if (be.corpse && be.profile != null) {
            renderBody(be, ps, buffers, light);
        } else {
            ps.translate(h[0] / 16f - 0.5f * s, h[1] / 16f, h[2] / 16f - 0.5f * s);
            ps.scale(s, s, s);
            SkullTileEntityRenderer.renderSkull(null, 180f, SkullBlock.Types.PLAYER, be.profile == null ? null : be.profile.gameProfile(), 0f, ps, buffers, light);
        }
        ps.popPose();

        labels(be, ps, buffers, light, GraveStyles.LABEL[style]);
    }

    private void labels(GraveBlockEntity be, MatrixStack ps, IRenderTypeBuffer buffers, int light, float y) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || be.getLevel() == null || be.ownerName.isEmpty()) return;
        if (mc.player.distanceToSqr(Vector3d.atCenterOf(be.getBlockPos())) > 20 * 20) return;
        boolean prot = be.protectedUntil > be.getLevel().getGameTime();
        label(ps, buffers, light, y + 0.27f, new net.minecraft.util.text.StringTextComponent(be.ownerName).withStyle(TextFormatting.WHITE));
        label(ps, buffers, light, y, prot
                ? new net.minecraft.util.text.StringTextComponent(be.protectedUntil == Long.MAX_VALUE ? "Closed" : "Protected").withStyle(TextFormatting.YELLOW)
                : new net.minecraft.util.text.StringTextComponent("Open to everyone").withStyle(TextFormatting.GREEN));
    }

    /** A corpse block: lying face up, head at the side away from FACING (where a grave would be), legs toward FACING. */
    private void renderCorpse(GraveBlockEntity be, Direction f, MatrixStack ps, IRenderTypeBuffer buffers, int light) {
        Skins.Skin skin = Skins.of(be.profile.gameProfile());
        net.minecraft.client.renderer.entity.model.PlayerModel<net.minecraft.entity.LivingEntity> model = skin.slim() ? slim : wide;
        model.young = false;
        float k = com.alexgodly.graves.CorpseSize.values()[Math.max(0, Math.min(2, be.corpseSize))].scale;
        ps.pushPose();
        ps.translate(0.5, 0, 0.5);
        ps.mulPose(Vector3f.YP.rotationDegrees(-f.getOpposite().toYRot()));
        ps.translate(0, 0.25 * k, 0.5 - 0.13 - 0.5 * k);
        ps.mulPose(Vector3f.XP.rotationDegrees(90f));
        ps.scale(-k, -k, k);
        model.rightArm.zRot = 0.08f;
        model.leftArm.zRot = -0.08f;
        Skins.render(model, ps, buffers.getBuffer(RenderType.entityTranslucent(skin.texture())), light,
                net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
        model.rightArm.zRot = 0f;
        model.leftArm.zRot = 0f;
        ps.popPose();
    }

    /** The owner's body lying face up, head by the grave, feet pointing out the front. */
    private void renderBody(GraveBlockEntity be, MatrixStack ps, IRenderTypeBuffer buffers, int light) {
        Skins.Skin skin = Skins.of(be.profile.gameProfile());
        net.minecraft.client.renderer.entity.model.PlayerModel<net.minecraft.entity.LivingEntity> model =
                skin.slim() ? slim : wide;
        model.young = false; // a grown-up body, not a baby
        float k = com.alexgodly.graves.CorpseSize.values()[Math.max(0, Math.min(2, be.corpseSize))].scale;
        ps.pushPose();
        ps.translate(0.5, 0.25 * k, 0.12);
        ps.mulPose(Vector3f.XP.rotationDegrees(90f));
        // full player size: the model is 2 blocks tall at scale 1
        ps.scale(-k, -k, k);
        Skins.render(model, ps, buffers.getBuffer(RenderType.entityTranslucent(skin.texture())), light,
                net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
        ps.popPose();
    }

    private void label(MatrixStack ps, IRenderTypeBuffer buffers, int light, float y, ITextComponent text) {
        ps.pushPose();
        ps.translate(0.5, y, 0.5);
        ps.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        ps.scale(0.025f, -0.025f, 0.025f);
        Matrix4f m = ps.last().pose();
        float x = -font.width(text) / 2f;
        int bg = (int) (Minecraft.getInstance().options.getBackgroundOpacity(0.25f) * 255f) << 24;
        font.drawInBatch(text, x, 0, 0xFFFFFFFF, false, m, buffers, false, bg, light);
        ps.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(GraveBlockEntity be) {
        return true;
    }
}
