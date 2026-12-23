package com.alexgodly.graves.client;

import com.alexgodly.graves.SkinCorpseBlock;
import com.alexgodly.graves.SkinCorpseBlockEntity;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.util.math.vector.Vector3f;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.model.BipedModel;
import net.minecraft.client.renderer.entity.model.PlayerModel;
import net.minecraft.client.renderer.model.ModelRenderer;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.tileentity.TileEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.util.Direction;
import net.minecraft.entity.LivingEntity;
import net.minecraft.block.HorizontalBlock;

/** Draws a player skin corpse: a real player model in a fixed pose. */
public class SkinCorpseRenderer extends TileEntityRenderer<SkinCorpseBlockEntity> {
    /** Per look (SkinCorpseBlock.LOOKS): skin tint and the picture drawn over it (null: none). Skeletons draw bones instead of the skin. */
    private static final int[] TINT = {0xFFFFFFFF, 0xFFC8CCD4, 0xFF8FA878, 0xFFFFFFFF, 0xFF5A4A40, 0xFFB8D4EC, 0xFF8FB0A8,
            0xFFFFFFFF, 0xFF3A3A3E, 0xFFC8CCD4, 0xFF8FA878, 0xFFFFFFFF};
    private static final String[] OVER = {null, null, "rot", "blood", "char", "frost", "drowned", null, null, "rags", "rags_rot", "armor"};
    private static final net.minecraft.util.ResourceLocation BONES = tex("bones");

    private static net.minecraft.util.ResourceLocation tex(String name) {
        return new net.minecraft.util.ResourceLocation("alexs_graves", "textures/entity/corpse/" + name + ".png");
    }
    private static final Skins.Skin STEVE = Skins.STEVE, ALEX = Skins.ALEX;
    private PlayerModel<LivingEntity> wide, slim, wideOver, slimOver;

    /** Vanilla mob models, in MobCorpseBlock.MOBS order, with their textures and optional outer layers. */
    private BipedModel<?>[] mobs, mobOuter;
    private static final String[] MOB_TEX = {"skeleton/skeleton", "skeleton/stray", "skeleton/wither_skeleton", "skeleton/bogged",
            "zombie/zombie", "zombie/husk", "zombie/drowned", "zombie_villager/zombie_villager"};
    private static final String[] MOB_OUTER_TEX = {null, "skeleton/stray_overlay", null, "skeleton/bogged_overlay",
            null, null, "zombie/drowned_outer_layer", null};

    public SkinCorpseRenderer(net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher d) {
        super(d);
        build();
    }

    private SkinCorpseRenderer() {
        super(null);
        build();
    }

    private void build() {
        wide = new PlayerModel<>(0f, false);
        slim = new PlayerModel<>(0f, true);
        mobs = new BipedModel<?>[] {
                new net.minecraft.client.renderer.entity.model.SkeletonModel<net.minecraft.entity.monster.AbstractSkeletonEntity>(),
                new net.minecraft.client.renderer.entity.model.SkeletonModel<net.minecraft.entity.monster.AbstractSkeletonEntity>(),
                new net.minecraft.client.renderer.entity.model.SkeletonModel<net.minecraft.entity.monster.AbstractSkeletonEntity>(),
                null,
                new net.minecraft.client.renderer.entity.model.ZombieModel<net.minecraft.entity.monster.ZombieEntity>(0f, false),
                new net.minecraft.client.renderer.entity.model.ZombieModel<net.minecraft.entity.monster.ZombieEntity>(0f, false),
                new net.minecraft.client.renderer.entity.model.DrownedModel<net.minecraft.entity.monster.DrownedEntity>(0f, 0f, 64, 64),
                new net.minecraft.client.renderer.entity.model.ZombieVillagerModel<net.minecraft.entity.monster.ZombieVillagerEntity>(0f, false)};
        mobOuter = new BipedModel<?>[] {null,
                new net.minecraft.client.renderer.entity.model.SkeletonModel<net.minecraft.entity.monster.AbstractSkeletonEntity>(0.25f, true),
                null,
                null,
                null, null,
                new net.minecraft.client.renderer.entity.model.DrownedModel<net.minecraft.entity.monster.DrownedEntity>(0.25f, 0f, 64, 64),
                null};
        // a hair bigger, so the looks sit on top of the skin without flickering
        wideOver = new PlayerModel<>(0.04f, false);
        slimOver = new PlayerModel<>(0.04f, true);
    }

    private static ModelRenderer[] parts(PlayerModel<LivingEntity> m) {
        return new ModelRenderer[] {m.head, m.hat, m.body, m.jacket, m.rightArm, m.rightSleeve, m.leftArm, m.leftSleeve,
                m.rightLeg, m.rightPants, m.leftLeg, m.leftPants};
    }

    private static void reset(PlayerModel<LivingEntity> m) {
        for (ModelRenderer p : parts(m)) {
            Poses.reset(p);
            p.visible = true;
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
    public void render(SkinCorpseBlockEntity be, float pt, MatrixStack ps, IRenderTypeBuffer buffers, int light, int overlay) {
        if (!(be.getBlockState().getBlock() instanceof SkinCorpseBlock block)) return;
        if (block instanceof com.alexgodly.graves.MobCorpseBlock mob) {
            Direction mf = be.getBlockState().getValue(HorizontalBlock.FACING);
            ps.pushPose();
            ps.translate(0.5, 0, 0.5);
            ps.mulPose(Vector3f.YP.rotationDegrees(-(mf.toYRot() + 180f)));
            float mk = com.alexgodly.graves.CorpseSize.values()[Math.max(0, Math.min(2, be.size))].scale;
            drawMob(mob, be.getBlockState().getValue(SkinCorpseBlock.BABY), mk, ps, buffers, light);
            ps.popPose();
            return;
        }
        Skins.Skin skin = be.profile != null ? Skins.of(be.profile.gameProfile())
                : block.alex ? ALEX : STEVE;
        PlayerModel<LivingEntity> model = skin.slim() ? slim : wide;
        reset(model);
        Direction f = be.getBlockState().getValue(HorizontalBlock.FACING);
        ps.pushPose();
        ps.translate(0.5, 0, 0.5);
        ps.mulPose(Vector3f.YP.rotationDegrees(-(f.toYRot() + 180f)));
        float k = com.alexgodly.graves.CorpseSize.values()[Math.max(0, Math.min(2, be.size))].scale;
        boolean baby = be.getBlockState().getValue(SkinCorpseBlock.BABY);
        if (baby) k *= 0.55f;
        ps.scale(k, k, k);
        pose(ps, model, block.pose);
        // grown-up by default: Minecraft draws a player model as a baby unless told otherwise
        model.young = false;
        if (baby) {
        }
        copyLayers(model);
        if (baby) {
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
            Skins.render(model, ps, buffers.getBuffer(RenderType.entityCutoutNoCull(BONES)), light, OverlayTexture.NO_OVERLAY, TINT[look]);
        } else {
            Skins.render(model, ps, buffers.getBuffer(RenderType.entityTranslucent(skin.texture())), light, OverlayTexture.NO_OVERLAY, TINT[look]);
            if (OVER[look] != null) {
                PlayerModel<LivingEntity> over = model == slim ? slimOver : wideOver;
                over.young = false;
                ModelRenderer[] src = parts(model), dst = parts(over);
                for (int i = 0; i < src.length; i++) {
                    dst[i].copyFrom(src[i]);
                    dst[i].visible = src[i].visible && i % 2 == 0;   // base layer only
                }
                Skins.render(over, ps, buffers.getBuffer(RenderType.entityCutoutNoCull(tex(OVER[look]))), light, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
            }
        }
        ps.popPose();
    }


    /** Puts any humanoid model (player, skeleton, zombie...) into one of the corpse poses. */
    static void pose(MatrixStack ps, BipedModel<?> model, int pose) {
        switch (pose) {
            case 0, 1 -> {
                boolean up = pose == 0;
                ps.translate(0, 0.25, up ? 0.5 : -0.5);
                ps.mulPose(Vector3f.XP.rotationDegrees(up ? 90f : -90f));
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
                ps.mulPose(Vector3f.ZP.rotationDegrees(12f));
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
            case 7 -> {
                // Standing, head hanging, arms limp at the sides.
                ps.scale(-0.9375f, -0.9375f, 0.9375f);
                ps.translate(0, -1.501, 0);
                model.head.xRot = 0.45f;
                model.head.zRot = 0.12f;
                model.rightArm.zRot = 0.06f;
                model.leftArm.zRot = -0.06f;
                model.rightArm.xRot = 0.05f;
                model.leftLeg.xRot = 0.04f;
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
    }

    private void drawMob(com.alexgodly.graves.MobCorpseBlock block, boolean baby, float k, MatrixStack ps, IRenderTypeBuffer buffers, int light) {
        int i = Math.max(0, Math.min(mobs.length - 1, block.mob));
        BipedModel<?> model = mobs[i];
        if (model == null) return;
        ps.pushPose();
        if (baby) k *= 0.55f;
        if (i == 2) k *= 1.2f;   // wither skeletons are taller, like in the game
        ps.scale(k, k, k);
        for (ModelRenderer p : humanoidParts(model)) {
            Poses.reset(p);
            p.visible = true;
        }
        model.young = false;
        pose(ps, model, block.pose);
        model.hat.copyFrom(model.head);
        if (baby) {
        }
        Skins.render(model, ps, buffers.getBuffer(RenderType.entityCutoutNoCull(mobTex(MOB_TEX[i]))), light, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
        BipedModel<?> outer = mobOuter[i];
        if (outer != null) {
            outer.young = false;
            ModelRenderer[] src = humanoidParts(model), dst = humanoidParts(outer);
            for (int j = 0; j < src.length; j++) {
                dst[j].copyFrom(src[j]);
                dst[j].visible = true;
            }
            Skins.render(outer, ps, buffers.getBuffer(RenderType.entityCutoutNoCull(mobTex(MOB_OUTER_TEX[i]))), light, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
        }
        ps.popPose();
    }

    private static ModelRenderer[] humanoidParts(BipedModel<?> m) {
        return new ModelRenderer[] {m.head, m.hat, m.body, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg};
    }

    private static net.minecraft.util.ResourceLocation mobTex(String path) {
        return new net.minecraft.util.ResourceLocation("textures/entity/" + path + ".png");
    }

    private static SkinCorpseRenderer forItems;

    /** Draws a mob corpse item in the inventory, in hand, on the ground and in item frames. */
    public static void renderItem(net.minecraft.item.ItemStack stack, MatrixStack ps, IRenderTypeBuffer buffers, int light, int overlay) {
        if (!(stack.getItem() instanceof net.minecraft.item.BlockItem bi) || !(bi.getBlock() instanceof com.alexgodly.graves.MobCorpseBlock mob)) return;
        if (forItems == null) forItems = new SkinCorpseRenderer();
        net.minecraft.nbt.CompoundNBT bs = stack.getTagElement("BlockStateTag");
        boolean baby = bs != null && "true".equals(bs.getString("baby"));
        ps.pushPose();
        ps.translate(0.5, 0, 0.5);
        forItems.drawMob(mob, baby, 1f, ps, buffers, light);
        ps.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(SkinCorpseBlockEntity be) {
        return true;
    }
}
