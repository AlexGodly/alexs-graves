package com.alexgodly.graves.client;

import com.alexgodly.graves.GraveBlock;
import com.alexgodly.graves.GraveBlockEntity;
import com.alexgodly.graves.GraveStyles;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The owner's head on top of the grave (or their whole body lying in front of it), with name and protection labels. */
public class GraveRenderer implements BlockEntityRenderer<GraveBlockEntity> {
    public static class State extends BlockEntityRenderState {
        float yRot, bodyScale;
        int style = -1;
        boolean body, slim, labels, prot, closed, corpse, buried;
        float corpseYRot;
        RenderType skin;
        String owner = "";
    }

    private final PosedModel wide, slim;

    public GraveRenderer(BlockEntityRendererProvider.Context ctx) {
        wide = new PosedModel(ctx.bakeLayer(ModelLayers.PLAYER));
        slim = new PosedModel(ctx.bakeLayer(ModelLayers.PLAYER_SLIM));
    }

    public State createRenderState() {
        return new State();
    }

    public void extractRenderState(GraveBlockEntity be, State s, float pt, Vec3 cam, ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(be, s, crumbling);
        BlockState st = be.getBlockState();
        s.style = st.hasProperty(GraveBlock.FACING) ? st.getValue(GraveBlock.STYLE) : -1;
        if (s.style < 0) return;
        Direction f = st.getValue(GraveBlock.FACING);
        s.yRot = -(f.toYRot() + 180f);
        s.corpse = st.getBlock() instanceof com.alexgodly.graves.CorpseGraveBlock;
        s.buried = s.corpse && st.getValue(com.alexgodly.graves.CorpseGraveBlock.BURIED);
        s.corpseYRot = -f.getOpposite().toYRot();
        boolean paired = s.corpse && be.corpse;
        s.body = !s.corpse && be.corpse && be.profile != null;
        s.bodyScale = com.alexgodly.graves.CorpseSize.values()[Math.max(0, Math.min(2, be.corpseSize))].scale;
        if (be.profile != null) {
            var info = Minecraft.getInstance().getSkinManager().getInsecureSkin(be.profile.gameProfile());
            s.skin = net.minecraft.client.renderer.RenderType.entityTranslucent(info.texture());
            s.slim = info.model() == net.minecraft.client.resources.PlayerSkin.Model.SLIM;
        } else {
            s.skin = RenderType.entityTranslucent(ResourceLocation.withDefaultNamespace("textures/entity/player/wide/steve.png"));
            s.slim = false;
        }
        s.owner = be.ownerName;
        s.labels = !paired && !be.ownerName.isEmpty() && be.getLevel() != null && cam.distanceToSqr(Vec3.atCenterOf(be.getBlockPos())) <= 20 * 20;
        s.prot = be.getLevel() != null && be.protectedUntil > be.getLevel().getGameTime();
        s.closed = be.protectedUntil == Long.MAX_VALUE;
    }

    public void submit(State s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        if (s.style < 0) return;
        PosedModel model = s.slim ? slim : wide;
        if (s.corpse) {
            if (!s.buried) {
                // head at the side the corpse faces away from (where a grave would be), legs toward FACING
                float k = s.bodyScale;
                ps.pushPose();
                ps.translate(0.5, 0, 0.5);
                ps.mulPose(Axis.YP.rotationDegrees(s.corpseYRot));
                ps.translate(0, 0.25 * k, 0.5 - 0.13 - 0.5 * k);
                ps.mulPose(Axis.XP.rotationDegrees(90f));
                ps.scale(-k, -k, k);
                out.submitModel(model, new PosedModel.Pose(0, 0, false, false), ps, s.skin, s.lightCoords, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF, null, 0, null);
                ps.popPose();
            }
            if (s.labels) labels(s, ps, out, cam, s.buried ? 0.75f : 0.95f);
            return;
        }
        float[] h = GraveStyles.HEAD[s.style];
        ps.pushPose();
        ps.translate(0.5, 0, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees(s.yRot));
        ps.translate(-0.5, 0, -0.5);
        if (s.body) {
            float k = s.bodyScale;
            ps.pushPose();
            ps.translate(0.5, 0.25 * k, 0.12);
            ps.mulPose(Axis.XP.rotationDegrees(90f));
            ps.scale(-k, -k, k);
            out.submitModel(model, new PosedModel.Pose(-1, 0, false, false), ps, s.skin, s.lightCoords, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF, null, 0, null);
            ps.popPose();
        } else {
            float k = h[3];
            ps.pushPose();
            ps.translate(h[0] / 16f, h[1] / 16f, h[2] / 16f);
            ps.scale(-k, -k, k);
            out.submitModel(model, new PosedModel.Pose(-1, 2 | 4 | 8 | 16, false, false), ps, s.skin, s.lightCoords, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF, null, 0, null);
            ps.popPose();
        }
        ps.popPose();
        if (s.labels) labels(s, ps, out, cam, GraveStyles.LABEL[s.style]);
    }

    private static void labels(State s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam, float y) {
        out.submitNameTag(ps, new Vec3(0.5, y + 0.27f, 0.5), 0,
                Component.literal(s.owner).withStyle(ChatFormatting.WHITE), false, s.lightCoords, 0.0, cam);
        out.submitNameTag(ps, new Vec3(0.5, y, 0.5), 0, s.prot
                ? Component.literal(s.closed ? "Closed" : "Protected").withStyle(ChatFormatting.YELLOW)
                : Component.literal("Open to everyone").withStyle(ChatFormatting.GREEN), false, s.lightCoords, 0.0, cam);
    }

    @Override
    public boolean shouldRenderOffScreen(GraveBlockEntity be) {
        return true;
    }

    @Override
    public void render(GraveBlockEntity be, float pt, PoseStack ps, net.minecraft.client.renderer.MultiBufferSource buffers, int light, int overlay) {
        Vec3 cam = net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        State s = createRenderState();
        s.lightCoords = light;
        extractRenderState(be, s, pt, cam, null);
        submit(s, ps, new SubmitNodeCollector(buffers), null);
    }
}
