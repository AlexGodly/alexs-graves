package com.alexgodly.graves.client;

import com.alexgodly.graves.MobCorpseBlock;
import com.alexgodly.graves.SkinCorpseBlock;
import com.alexgodly.graves.SkinCorpseBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.Vec3;

/** Draws player skin corpses and mob corpses: a real player or mob model in a fixed pose. */
public class SkinCorpseRenderer implements BlockEntityRenderer<SkinCorpseBlockEntity> {
    private static final int[] TINT = {0xFFFFFFFF, 0xFFC8CCD4, 0xFF8FA878, 0xFFFFFFFF, 0xFF5A4A40, 0xFFB8D4EC, 0xFF8FB0A8,
            0xFFFFFFFF, 0xFF3A3A3E, 0xFFC8CCD4, 0xFF8FA878, 0xFFFFFFFF};
    private static final String[] OVER = {null, null, "rot", "blood", "char", "frost", "drowned", null, null, "rags", "rags_rot", "armor"};
    private static final ResourceLocation BONES = tex("bones");
    private static final String[] MOB_TEX = {"skeleton/skeleton", "skeleton/stray", "skeleton/wither_skeleton", "skeleton/bogged",
            "zombie/zombie", "zombie/husk", "zombie/drowned", "zombie_villager/zombie_villager"};
    private static final String[] MOB_OUTER_TEX = {null, "skeleton/stray_overlay", null, "skeleton/bogged_overlay",
            null, null, "zombie/drowned_outer_layer", null};

    public static class State extends BlockEntityRenderState {
        float yRot, scale;
        int pose, hide, look, mob = -1;
        boolean baby, slim;
        RenderType skin;
    }

    private final PosedModel wide, slim, wideOver, slimOver;
    private final PosedModel[] mobs, mobOuter;

    public SkinCorpseRenderer(BlockEntityRendererProvider.Context ctx) {
        this(ctx.getModelSet());
    }

    public SkinCorpseRenderer(EntityModelSet set) {
        wide = new PosedModel(set.bakeLayer(ModelLayers.PLAYER));
        slim = new PosedModel(set.bakeLayer(ModelLayers.PLAYER_SLIM));
        wideOver = new PosedModel(LayerDefinition.create(PlayerModel.createMesh(new CubeDeformation(0.04f), false), 64, 64).bakeRoot());
        slimOver = new PosedModel(LayerDefinition.create(PlayerModel.createMesh(new CubeDeformation(0.04f), true), 64, 64).bakeRoot());
        mobs = new PosedModel[] {new PosedModel(set.bakeLayer(ModelLayers.SKELETON)), new PosedModel(set.bakeLayer(ModelLayers.STRAY)),
                new PosedModel(set.bakeLayer(ModelLayers.WITHER_SKELETON)), new PosedModel(set.bakeLayer(ModelLayers.BOGGED)),
                new PosedModel(set.bakeLayer(ModelLayers.ZOMBIE)), new PosedModel(set.bakeLayer(ModelLayers.HUSK)),
                new PosedModel(set.bakeLayer(ModelLayers.DROWNED)), new PosedModel(set.bakeLayer(ModelLayers.ZOMBIE_VILLAGER))};
        mobOuter = new PosedModel[] {null, new PosedModel(set.bakeLayer(ModelLayers.STRAY_OUTER_LAYER)), null,
                new PosedModel(set.bakeLayer(ModelLayers.BOGGED_OUTER_LAYER)), null, null,
                new PosedModel(set.bakeLayer(ModelLayers.DROWNED_OUTER_LAYER)), null};
    }

    private static ResourceLocation tex(String name) {
        return ResourceLocation.fromNamespaceAndPath("alexs_graves", "textures/entity/corpse/" + name + ".png");
    }

    private static ResourceLocation mobTex(String path) {
        return ResourceLocation.withDefaultNamespace("textures/entity/" + path + ".png");
    }

    public State createRenderState() {
        return new State();
    }

    public void extractRenderState(SkinCorpseBlockEntity be, State s, float pt, Vec3 cam, ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(be, s, crumbling);
        if (!(be.getBlockState().getBlock() instanceof SkinCorpseBlock block)) return;
        Direction f = be.getBlockState().getValue(HorizontalDirectionalBlock.FACING);
        s.yRot = -(f.toYRot() + 180f);
        s.scale = com.alexgodly.graves.CorpseSize.values()[Math.max(0, Math.min(2, be.size))].scale;
        s.baby = be.getBlockState().getValue(SkinCorpseBlock.BABY);
        s.pose = block.pose;
        s.hide = be.hide;
        s.look = Math.max(0, Math.min(TINT.length - 1, be.look));
        s.mob = block instanceof MobCorpseBlock m ? m.mob : -1;
        if (s.mob < 0) {
            if (be.profile != null) {
                var info = Minecraft.getInstance().getSkinManager().getInsecureSkin(be.profile.gameProfile());
                s.skin = net.minecraft.client.renderer.RenderType.entityTranslucent(info.texture());
                s.slim = info.model() == net.minecraft.client.resources.PlayerSkin.Model.SLIM;
            } else {
                s.slim = block.alex;
                s.skin = RenderType.entityTranslucent(ResourceLocation.withDefaultNamespace(
                        block.alex ? "textures/entity/player/slim/alex.png" : "textures/entity/player/wide/steve.png"));
            }
        }
    }

    public void submit(State s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        ps.pushPose();
        ps.translate(0.5, 0, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees(s.yRot));
        draw(s.mob, s.pose, s.hide, s.look, s.baby, s.slim, s.skin, s.scale, ps, out, s.lightCoords);
        ps.popPose();
    }

    private void draw(int mob, int pose, int hide, int look, boolean baby, boolean isSlim, RenderType skin, float k,
                      PoseStack ps, SubmitNodeCollector out, int light) {
        ps.pushPose();
        if (baby) k *= 0.55f;
        if (mob == 2) k *= 1.2f;
        ps.scale(k, k, k);
        PosedModel.place(ps, pose);
        PosedModel.Pose p = new PosedModel.Pose(pose, hide, baby, false);
        if (mob >= 0) {
            int i = Math.min(mobs.length - 1, mob);
            out.submitModel(mobs[i], p, ps, RenderType.entityCutout(mobTex(MOB_TEX[i])), light, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF, null, 0, null);
            if (mobOuter[i] != null) {
                out.submitModel(mobOuter[i], p, ps, RenderType.entityCutout(mobTex(MOB_OUTER_TEX[i])), light, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF, null, 0, null);
            }
        } else {
            PosedModel model = isSlim ? slim : wide;
            if (look == 7 || look == 8) {
                out.submitModel(model, p, ps, RenderType.entityCutout(BONES), light, OverlayTexture.NO_OVERLAY, TINT[look], null, 0, null);
            } else {
                out.submitModel(model, p, ps, skin, light, OverlayTexture.NO_OVERLAY, TINT[look], null, 0, null);
                if (OVER[look] != null) {
                    out.submitModel(isSlim ? slimOver : wideOver, p, ps, RenderType.entityCutout(tex(OVER[look])), light,
                            OverlayTexture.NO_OVERLAY, 0xFFFFFFFF, null, 0, null);
                }
            }
        }
        ps.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(SkinCorpseBlockEntity be) {
        return true;
    }

    @Override
    public void render(SkinCorpseBlockEntity be, float pt, PoseStack ps, net.minecraft.client.renderer.MultiBufferSource buffers, int light, int overlay) {
        Vec3 cam = net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        State s = createRenderState();
        s.lightCoords = light;
        extractRenderState(be, s, pt, cam, null);
        submit(s, ps, new SubmitNodeCollector(buffers), null);
    }
}
