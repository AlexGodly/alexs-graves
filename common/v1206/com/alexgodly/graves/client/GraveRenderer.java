package com.alexgodly.graves.client;

import java.util.Map;

import com.alexgodly.graves.GraveBlock;
import com.alexgodly.graves.GraveBlockEntity;
import com.alexgodly.graves.GraveStyles;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.SkullModelBase;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.SkullBlockRenderer;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Draws the owner's head on the grave and their name above it. */
public class GraveRenderer implements BlockEntityRenderer<GraveBlockEntity> {
    private final Map<SkullBlock.Type, SkullModelBase> models;
    private final net.minecraft.client.model.PlayerModel<net.minecraft.world.entity.LivingEntity> wide, slim;
    private final Font font;

    public GraveRenderer(BlockEntityRendererProvider.Context ctx) {
        this.models = SkullBlockRenderer.createSkullRenderers(ctx.getModelSet());
        this.font = ctx.getFont();
        this.wide = new net.minecraft.client.model.PlayerModel<>(ctx.bakeLayer(net.minecraft.client.model.geom.ModelLayers.PLAYER), false);
        this.slim = new net.minecraft.client.model.PlayerModel<>(ctx.bakeLayer(net.minecraft.client.model.geom.ModelLayers.PLAYER_SLIM), true);
    }

    @Override
    public void render(GraveBlockEntity be, float partialTick, PoseStack ps, MultiBufferSource buffers, int light, int overlay) {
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
        ps.mulPose(Axis.YP.rotationDegrees(-(f.toYRot() + 180f)));
        ps.translate(-0.5, 0, -0.5);
        if (be.corpse && be.profile != null) {
            renderBody(be, ps, buffers, light);
        } else {
            ps.translate(h[0] / 16f - 0.5f * s, h[1] / 16f, h[2] / 16f - 0.5f * s);
            ps.scale(s, s, s);
            SkullModelBase model = models.get(SkullBlock.Types.PLAYER);
            RenderType rt = SkullBlockRenderer.getRenderType(SkullBlock.Types.PLAYER, be.profile);
            SkullBlockRenderer.renderSkull(null, 180f, 0f, ps, buffers, light, model, rt);
        }
        ps.popPose();

        labels(be, ps, buffers, light, GraveStyles.LABEL[style]);
    }

    private void labels(GraveBlockEntity be, PoseStack ps, MultiBufferSource buffers, int light, float y) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || be.getLevel() == null || be.ownerName.isEmpty()) return;
        if (mc.player.distanceToSqr(Vec3.atCenterOf(be.getBlockPos())) > 20 * 20) return;
        boolean prot = be.protectedUntil > be.getLevel().getGameTime();
        label(ps, buffers, light, y + 0.27f, Component.literal(be.ownerName).withStyle(ChatFormatting.WHITE));
        label(ps, buffers, light, y, prot
                ? Component.literal(be.protectedUntil == Long.MAX_VALUE ? "Closed" : "Protected").withStyle(ChatFormatting.YELLOW)
                : Component.literal("Open to everyone").withStyle(ChatFormatting.GREEN));
    }

    /** A corpse block: lying face up, head at the side away from FACING (where a grave would be), legs toward FACING. */
    private void renderCorpse(GraveBlockEntity be, Direction f, PoseStack ps, MultiBufferSource buffers, int light) {
        net.minecraft.client.resources.PlayerSkin skin = Minecraft.getInstance().getSkinManager().getInsecureSkin(be.profile.gameProfile());
        net.minecraft.client.model.PlayerModel<net.minecraft.world.entity.LivingEntity> model =
                skin.model() == net.minecraft.client.resources.PlayerSkin.Model.SLIM ? slim : wide;
        model.young = false;
        float k = com.alexgodly.graves.CorpseSize.values()[Math.max(0, Math.min(2, be.corpseSize))].scale;
        ps.pushPose();
        ps.translate(0.5, 0, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees(-f.getOpposite().toYRot()));
        ps.translate(0, 0.25 * k, 0.5 - 0.13 - 0.5 * k);
        ps.mulPose(Axis.XP.rotationDegrees(90f));
        ps.scale(-k, -k, k);
        model.rightArm.zRot = 0.08f;
        model.leftArm.zRot = -0.08f;
        ModelTint.render(model, ps, buffers.getBuffer(RenderType.entityTranslucent(skin.texture())), light,
                net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, -1);
        model.rightArm.zRot = 0f;
        model.leftArm.zRot = 0f;
        ps.popPose();
    }

    /** The owner's body lying face up, head by the grave, feet pointing out the front. */
    private void renderBody(GraveBlockEntity be, PoseStack ps, MultiBufferSource buffers, int light) {
        net.minecraft.client.resources.PlayerSkin skin = Minecraft.getInstance().getSkinManager().getInsecureSkin(be.profile.gameProfile());
        net.minecraft.client.model.PlayerModel<net.minecraft.world.entity.LivingEntity> model =
                skin.model() == net.minecraft.client.resources.PlayerSkin.Model.SLIM ? slim : wide;
        model.young = false; // a grown-up body, not a baby
        float k = com.alexgodly.graves.CorpseSize.values()[Math.max(0, Math.min(2, be.corpseSize))].scale;
        ps.pushPose();
        ps.translate(0.5, 0.25 * k, 0.12);
        ps.mulPose(Axis.XP.rotationDegrees(90f));
        // full player size: the model is 2 blocks tall at scale 1
        ps.scale(-k, -k, k);
        ModelTint.render(model, ps, buffers.getBuffer(RenderType.entityTranslucent(skin.texture())), light,
                net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, -1);
        ps.popPose();
    }

    private void label(PoseStack ps, MultiBufferSource buffers, int light, float y, Component text) {
        ps.pushPose();
        ps.translate(0.5, y, 0.5);
        ps.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        ps.scale(0.025f, -0.025f, 0.025f);
        Matrix4f m = ps.last().pose();
        float x = -font.width(text) / 2f;
        int bg = (int) (Minecraft.getInstance().options.getBackgroundOpacity(0.25f) * 255f) << 24;
        font.drawInBatch(text, x, 0, 0xFFFFFFFF, false, m, buffers, Font.DisplayMode.NORMAL, bg, light);
        ps.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(GraveBlockEntity be) {
        return true;
    }
}
