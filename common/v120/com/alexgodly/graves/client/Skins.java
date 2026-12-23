package com.alexgodly.graves.client;

import java.util.Map;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.ResourceLocation;

/** Player skins and model drawing for 1.20.1 (no PlayerSkin record, colours as floats). */
public final class Skins {
    private Skins() {}

    public record Skin(ResourceLocation texture, boolean slim) {}

    public static final Skin STEVE = new Skin(new ResourceLocation("textures/entity/player/wide/steve.png"), false);
    public static final Skin ALEX = new Skin(new ResourceLocation("textures/entity/player/slim/alex.png"), true);

    public static Skin of(GameProfile profile) {
        Minecraft mc = Minecraft.getInstance();
        Map<MinecraftProfileTexture.Type, MinecraftProfileTexture> map = mc.getSkinManager().getInsecureSkinInformation(profile);
        MinecraftProfileTexture t = map.get(MinecraftProfileTexture.Type.SKIN);
        if (t != null) {
            return new Skin(mc.getSkinManager().registerTexture(t, MinecraftProfileTexture.Type.SKIN), "slim".equals(t.getMetadata("model")));
        }
        java.util.UUID id = UUIDUtil.getOrCreatePlayerUUID(profile);
        return new Skin(DefaultPlayerSkin.getDefaultSkin(id), "slim".equals(DefaultPlayerSkin.getSkinModelName(id)));
    }

    /** Model.renderToBuffer with a packed ARGB colour. */
    public static void render(Model m, PoseStack ps, VertexConsumer vc, int light, int overlay, int argb) {
        float a = ((argb >>> 24) & 255) / 255f, r = ((argb >> 16) & 255) / 255f, g = ((argb >> 8) & 255) / 255f, b = (argb & 255) / 255f;
        m.renderToBuffer(ps, vc, light, overlay, r, g, b, a);
    }
}
