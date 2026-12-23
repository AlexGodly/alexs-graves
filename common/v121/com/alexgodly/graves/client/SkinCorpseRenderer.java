package com.alexgodly.graves.client;

import com.alexgodly.graves.SkinCorpseBlock;
import com.alexgodly.graves.SkinCorpseBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;

/** Draws a player skin corpse: a real player model in a fixed pose. */
public class SkinCorpseRenderer implements BlockEntityRenderer<SkinCorpseBlockEntity> {
    /** Per look (SkinCorpseBlock.LOOKS): skin tint and the picture drawn over it (null: none). Skeletons draw bones instead of the skin. */
    private static final int[] TINT = {0xFFFFFFFF, 0xFFC8CCD4, 0xFF8FA878, 0xFFFFFFFF, 0xFF5A4A40, 0xFFB8D4EC, 0xFF8FB0A8,
            0xFFFFFFFF, 0xFF3A3A3E, 0xFFC8CCD4, 0xFF8FA878, 0xFFFFFFFF};
    private static final String[] OVER = {null, null, "rot", "blood", "char", "frost", "drowned", null, null, "rags", "rags_rot", "armor"};
    private static final net.minecraft.resources.ResourceLocation BONES = tex("bones");

    private static net.minecraft.resources.ResourceLocation tex(String name) {
        return net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("alexs_graves", "textures/entity/corpse/" + name + ".png");
    }
    private static final PlayerSkin STEVE = new PlayerSkin(
            net.minecraft.resources.ResourceLocation.withDefaultNamespace("textures/entity/player/wide/steve.png"), null, null, null, PlayerSkin.Model.WIDE, true);
    private static final PlayerSkin ALEX = new PlayerSkin(
            net.minecraft.resources.ResourceLocation.withDefaultNamespace("textures/entity/player/slim/alex.png"), null, null, null, PlayerSkin.Model.SLIM, true);
    private final PlayerModel<LivingEntity> wide, slim, wideOver, slimOver;

    public SkinCorpseRenderer(BlockEntityRendererProvider.Context ctx) {
        wide = new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER), false);
        slim = new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        // a hair bigger, so the looks sit on top of the skin without flickering
        wideOver = new PlayerModel<>(net.minecraft.client.model.geom.builders.LayerDefinition.create(
                PlayerModel.createMesh(new net.minecraft.client.model.geom.builders.CubeDeformation(0.04f), false), 64, 64).bakeRoot(), false);
        slimOver = new PlayerModel<>(net.minecraft.client.model.geom.builders.LayerDefinition.create(
                PlayerModel.createMesh(new net.minecraft.client.model.geom.builders.CubeDeformation(0.04f), true), 64, 64).bakeRoot(), true);
    }

    private static ModelPart[] parts(PlayerModel<LivingEntity> m) {
        return new ModelPart[] {m.head, m.hat, m.body, m.jacket, m.rightArm, m.rightSleeve, m.leftArm, m.leftSleeve,
                m.rightLeg, m.rightPants, m.leftLeg, m.leftPants};
    }

    private static void reset(PlayerModel<LivingEntity> m) {
        for (ModelPart p : parts(m)) {
            p.resetPose();
            p.visible = true;
            p.xScale = p.yScale = p.zScale = 1f;
        }
    }

    private static void copyLayers(PlayerModel<LivingEntity> m) {
        m.hat.copyFrom(m.head);
        m.jacket.copyFrom(m.body);
        m.rightSleeve.copyFrom(m.rightArm);
        m.leftSleeve.copyFrom(m.leftArm);
        m.rightPants.copyFrom(m.rightLeg);
        m.leftPants.copyFrom(m.leftLeg);
    }

    @Override
    public void render(SkinCorpseBlockEntity be, float pt, PoseStack ps, MultiBufferSource buffers, int light, int overlay) {
        if (!(be.getBlockState().getBlock() instanceof SkinCorpseBlock block)) return;
        PlayerSkin skin = be.profile != null ? Minecraft.getInstance().getSkinManager().getInsecureSkin(be.profile.gameProfile())
                : block.alex ? ALEX : STEVE;
        PlayerModel<LivingEntity> model = skin.model() == PlayerSkin.Model.SLIM ? slim : wide;
        reset(model);
        Direction f = be.getBlockState().getValue(HorizontalDirectionalBlock.FACING);
        ps.pushPose();
        ps.translate(0.5, 0, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees(-(f.toYRot() + 180f)));
        float k = com.alexgodly.graves.CorpseSize.values()[Math.max(0, Math.min(2, be.size))].scale;
        boolean baby = be.getBlockState().getValue(SkinCorpseBlock.BABY);
        if (baby) k *= 0.55f;
        ps.scale(k, k, k);
        switch (block.pose) {
            case 0, 1 -> {
                boolean up = block.pose == 0;
                ps.translate(0, 0.25, up ? 0.5 : -0.5);
                ps.mulPose(Axis.XP.rotationDegrees(up ? 90f : -90f));
                // full player size, the same as the craftable player corpses
                ps.scale(-1f, -1f, 1f);
                model.rightArm.zRot = 0.08f;
                model.leftArm.zRot = -0.08f;
            }
            case 2 -> {
                ps.translate(0, 0, 0.2);
                ps.scale(-0.95f, -0.95f, 0.95f);
                ps.translate(0, -1.501 + 0.62, 0);
                model.rightLeg.xRot = model.leftLeg.xRot = -1.4137f;
                model.rightLeg.yRot = 0.3142f;
                model.leftLeg.yRot = -0.3142f;
                model.head.xRot = 0.6f;
                model.head.zRot = 0.15f;
                model.rightArm.xRot = -0.25f;
                model.leftArm.xRot = -0.1f;
                model.rightArm.zRot = 0.1f;
                model.leftArm.zRot = -0.1f;
            }
            case 3 -> {
                ps.scale(-0.85f, -0.85f, 0.85f);
                ps.translate(0, -1.501 - 0.06, 0);
                model.rightArm.xRot = model.leftArm.xRot = (float) Math.PI;
                model.rightArm.zRot = -0.12f;
                model.leftArm.zRot = 0.12f;
                model.head.xRot = 0.55f;
                model.rightLeg.xRot = 0.05f;
                model.leftLeg.xRot = -0.05f;
            }
            case 5 -> {
                // Chained to the wall behind: standing, arms up and out to the shackles, head hanging.
                ps.translate(0, 0, 0.3);
                ps.scale(-0.9f, -0.9f, 0.9f);
                ps.translate(0, -1.501, 0);
                model.rightArm.zRot = 2.36f;
                model.leftArm.zRot = -2.36f;
                model.head.xRot = 0.55f;
                model.head.zRot = 0.12f;
                model.rightLeg.zRot = 0.08f;
                model.leftLeg.zRot = -0.08f;
            }
            case 6 -> {
                // Slumped against the wall: sitting, leaning to one side, head on the chest, arms limp.
                ps.translate(0, 0, 0.2);
                ps.mulPose(Axis.ZP.rotationDegrees(12f));
                ps.scale(-0.95f, -0.95f, 0.95f);
                ps.translate(0, -1.501 + 0.62, 0);
                model.rightLeg.xRot = model.leftLeg.xRot = -1.4137f;
                model.rightLeg.yRot = 0.2f;
                model.leftLeg.yRot = -0.2f;
                model.head.xRot = 0.95f;
                model.head.zRot = -0.25f;
                model.rightArm.xRot = 0.05f;
                model.leftArm.xRot = 0.05f;
                model.rightArm.zRot = 0.04f;
                model.leftArm.zRot = -0.04f;
            }
            default -> {
                ps.scale(-0.9f, -0.9f, 0.9f);
                ps.translate(0, -1.501 - 0.06, 0);
                model.head.zRot = 0.4f;
                model.head.xRot = 0.2f;
                model.rightArm.zRot = 0.05f;
                model.leftArm.zRot = -0.05f;
                model.rightLeg.xRot = 0.08f;
            }
        }
        // grown-up by default: Minecraft draws a player model as a baby unless told otherwise
        model.young = false;
        if (baby) {
            model.head.xScale = model.head.yScale = model.head.zScale = 1.45f;
        }
        copyLayers(model);
        if (baby) {
            model.hat.xScale = model.hat.yScale = model.hat.zScale = 1.45f;
        }
        int look = Math.max(0, Math.min(TINT.length - 1, be.look));
        boolean head = (be.hide & 1) == 0, rArm = (be.hide & 2) == 0, lArm = (be.hide & 4) == 0, legs = (be.hide & 8) == 0;
        model.head.visible = model.hat.visible = head;
        model.rightArm.visible = model.rightSleeve.visible = rArm;
        model.leftArm.visible = model.leftSleeve.visible = lArm;
        model.rightLeg.visible = model.rightPants.visible = model.leftLeg.visible = model.leftPants.visible = legs;
        if (look == 7 || look == 8) {
            // a skeleton: bones only, with gaps between them
            model.hat.visible = model.jacket.visible = model.rightSleeve.visible = model.leftSleeve.visible = false;
            model.rightPants.visible = model.leftPants.visible = false;
            model.renderToBuffer(ps, buffers.getBuffer(RenderType.entityCutoutNoCull(BONES)), light, OverlayTexture.NO_OVERLAY, TINT[look]);
        } else {
            model.renderToBuffer(ps, buffers.getBuffer(RenderType.entityTranslucent(skin.texture())), light, OverlayTexture.NO_OVERLAY, TINT[look]);
            if (OVER[look] != null) {
                PlayerModel<LivingEntity> over = model == slim ? slimOver : wideOver;
                over.young = false;
                ModelPart[] src = parts(model), dst = parts(over);
                for (int i = 0; i < src.length; i++) {
                    dst[i].copyFrom(src[i]);
                    dst[i].xScale = src[i].xScale;
                    dst[i].yScale = src[i].yScale;
                    dst[i].zScale = src[i].zScale;
                    dst[i].visible = src[i].visible && i % 2 == 0;   // base layer only
                }
                over.renderToBuffer(ps, buffers.getBuffer(RenderType.entityCutoutNoCull(tex(OVER[look]))), light, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
            }
        }
        ps.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(SkinCorpseBlockEntity be) {
        return true;
    }
}
