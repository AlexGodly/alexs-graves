package com.alexgodly.graves.client;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.alexgodly.graves.CoffinBlock;
import com.alexgodly.graves.CoffinBlockEntity;
import com.alexgodly.graves.CoffinStyles;
import com.alexgodly.graves.Graves;
import com.alexgodly.graves.MaterialCoffins;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Vector3f;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Draws the any-material coffins with the textures of the block they were made from, so any wood or stone
 * (modded too) looks right. The shapes come from assets/alexs_graves/geo/<key>(_open).txt, made by tools/generate.py.
 */
public class MaterialCoffinRenderer implements BlockEntityRenderer<CoffinBlockEntity> {
    /** One face: box from/to (pixels), direction, uv, texture ("M" material, "T" darker material, else a texture id), rotation. */
    private record Face(float[] box, int dir, float[] uv, String tex, char axis, float angle, float[] origin) {}

    private static final Map<String, List<Face>> GEO = new HashMap<>();
    private static final RandomSource RAND = RandomSource.create();
    private static final float TRIM = 0.72f;

    public MaterialCoffinRenderer(BlockEntityRendererProvider.Context ctx) {}

    private static List<Face> geo(String name) {
        return GEO.computeIfAbsent(name, n -> {
            List<Face> out = new ArrayList<>();
            try (InputStream in = MaterialCoffinRenderer.class.getResourceAsStream("/assets/" + Graves.MODID + "/geo/" + n + ".txt")) {
                if (in == null) return out;
                BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                String line;
                while ((line = r.readLine()) != null) {
                    String[] p = line.trim().split(" ");
                    if (p.length < 17) continue;
                    float[] box = new float[6];
                    for (int i = 0; i < 6; i++) box[i] = Float.parseFloat(p[i]) / 16f;
                    float[] uv = {Float.parseFloat(p[7]) / 16f, Float.parseFloat(p[8]) / 16f, Float.parseFloat(p[9]) / 16f, Float.parseFloat(p[10]) / 16f};
                    float[] o = {Float.parseFloat(p[14]) / 16f, Float.parseFloat(p[15]) / 16f, Float.parseFloat(p[16]) / 16f};
                    out.add(new Face(box, Integer.parseInt(p[6]), uv, p[11], p[12].charAt(0), Float.parseFloat(p[13]), o));
                }
            } catch (Exception e) {
                Graves.LOG.warn("Could not read coffin shape {}", n, e);
            }
            return out;
        });
    }

    private static TextureAtlasSprite spriteOf(Block b) {
        BlockState s = b.defaultBlockState();
        BakedModel m = Minecraft.getInstance().getBlockRenderer().getBlockModel(s);
        RAND.setSeed(42L);
        List<BakedQuad> q = m.getQuads(s, Direction.NORTH, RAND);
        if (q.isEmpty()) {
            RAND.setSeed(42L);
            q = m.getQuads(s, null, RAND);
        }
        return q.isEmpty() ? m.getParticleIcon() : q.get(0).getSprite();
    }

    @Override
    public void render(CoffinBlockEntity be, float pt, PoseStack ps, MultiBufferSource buffers, int light, int overlay) {
        BlockState st = be.getBlockState();
        if (!(st.getBlock() instanceof CoffinBlock c) || !MaterialCoffins.isMaterial(c.coffin)) return;
        draw(c.coffin, MaterialCoffins.block(be.material, c.coffin), st.getValue(CoffinBlock.OPEN), st.getValue(HorizontalDirectionalBlock.FACING),
                ps, buffers, light, overlay);
    }

    @Override
    public boolean shouldRenderOffScreen(CoffinBlockEntity be) {
        return true;
    }

    /** The item in hand, in the inventory and in item frames. */
    public static void renderItem(ItemStack stack, PoseStack ps, MultiBufferSource buffers, int light, int overlay) {
        if (!(stack.getItem() instanceof com.alexgodly.graves.CoffinItem item)) return;
        int c = item.index();
        if (!MaterialCoffins.isMaterial(c)) return;
        draw(c, MaterialCoffins.block(MaterialCoffins.materialOf(stack), c), false, Direction.NORTH, ps, buffers, light, overlay);
    }

    public static void draw(int coffin, Block material, boolean open, Direction facing, PoseStack ps, MultiBufferSource buffers, int light, int overlay) {
        List<Face> faces = geo(CoffinStyles.KEYS[coffin] + (open ? "_open" : ""));
        if (faces.isEmpty()) return;
        TextureAtlasSprite main = spriteOf(material);
        var atlas = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS);
        VertexConsumer vc = buffers.getBuffer(Sheets.cutoutBlockSheet());
        ps.pushPose();
        ps.translate(0.5, 0, 0.5);
        ps.mulPose(Vector3f.YP.rotationDegrees(-(facing.toYRot() + 180f)));
        ps.translate(-0.5, 0, -0.5);
        for (Face f : faces) {
            TextureAtlasSprite sprite;
            float shade = 1f;
            if (f.tex.equals("M")) {
                sprite = main;
            } else if (f.tex.equals("T")) {
                sprite = main;
                shade = TRIM;
            } else {
                ResourceLocation rl = ResourceLocation.tryParse(f.tex);
                sprite = atlas.apply(rl == null ? new ResourceLocation("block/stone") : rl);
            }
            boolean rotated = f.axis != '-' && f.angle != 0;
            if (rotated) {
                ps.pushPose();
                ps.translate(f.origin[0], f.origin[1], f.origin[2]);
                ps.mulPose(switch (f.axis) {
                    case 'x' -> Vector3f.XP.rotationDegrees(f.angle);
                    case 'y' -> Vector3f.YP.rotationDegrees(f.angle);
                    default -> Vector3f.ZP.rotationDegrees(f.angle);
                });
                ps.translate(-f.origin[0], -f.origin[1], -f.origin[2]);
            }
            quad(vc, ps.last(), f, sprite, shade, light, overlay);
            if (rotated) ps.popPose();
        }
        ps.popPose();
    }

    /** Corner order and uv order match vanilla's FaceBakery, so faces look like they would in a block model. */
    private static void quad(VertexConsumer vc, PoseStack.Pose pose, Face f, TextureAtlasSprite s, float shade, int light, int overlay) {
        float x1 = f.box[0], y1 = f.box[1], z1 = f.box[2], x2 = f.box[3], y2 = f.box[4], z2 = f.box[5];
        float[][] p = switch (f.dir) {
            case 0 -> new float[][] {{x1, y1, z2}, {x1, y1, z1}, {x2, y1, z1}, {x2, y1, z2}};
            case 1 -> new float[][] {{x1, y2, z1}, {x1, y2, z2}, {x2, y2, z2}, {x2, y2, z1}};
            case 2 -> new float[][] {{x2, y2, z1}, {x2, y1, z1}, {x1, y1, z1}, {x1, y2, z1}};
            case 3 -> new float[][] {{x1, y2, z2}, {x1, y1, z2}, {x2, y1, z2}, {x2, y2, z2}};
            case 4 -> new float[][] {{x1, y2, z1}, {x1, y1, z1}, {x1, y1, z2}, {x1, y2, z2}};
            default -> new float[][] {{x2, y2, z2}, {x2, y1, z2}, {x2, y1, z1}, {x2, y2, z1}};
        };
        Direction d = Direction.from3DDataValue(f.dir);
        float u1 = s.getU(f.uv[0] * 16f), v1 = s.getV(f.uv[1] * 16f), u2 = s.getU(f.uv[2] * 16f), v2 = s.getV(f.uv[3] * 16f);
        float[][] uv = {{u1, v1}, {u1, v2}, {u2, v2}, {u2, v1}};
        for (int i = 0; i < 4; i++) {
            vc.vertex(pose.pose(), p[i][0], p[i][1], p[i][2])
                    .color(shade, shade, shade, 1f)
                    .uv(uv[i][0], uv[i][1])
                    .overlayCoords(overlay)
                    .uv2(light)
                    .normal(pose.normal(), d.getStepX(), d.getStepY(), d.getStepZ())
                    .endVertex();
        }
    }
}
