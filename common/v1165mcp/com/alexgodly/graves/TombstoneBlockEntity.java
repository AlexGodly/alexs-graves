package com.alexgodly.graves;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.IPacket;
import net.minecraft.client.network.play.IClientPlayNetHandler;
import net.minecraft.network.play.server.SUpdateTileEntityPacket;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.BlockState;

/** The words written on a placed grave style, like a sign: four lines, a colour and glowing text. */
public class TombstoneBlockEntity extends TileEntity {
    public static final int LINES = 4, MAX = 40;
    public final String[] lines = {"", "", "", ""};
    /** DyeColor id, or -1 for the stone's own ink (dark on light stone, light on dark stone). */
    public int color = -1;
    public boolean glow;

    public TombstoneBlockEntity(BlockState state) {
        super(Graves.TOMBSTONE_BE.get());
    }

    public boolean hasText() {
        for (String l : lines) if (!l.isEmpty()) return true;
        return false;
    }

    public void sync() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override
    public CompoundNBT save(CompoundNBT tag) {
        super.save(tag);
        for (int i = 0; i < LINES; i++) tag.putString("line" + i, lines[i]);
        tag.putInt("color", color);
        tag.putBoolean("glow", glow);
        return tag;
    }

    @Override
    public void load(BlockState state, CompoundNBT tag) {
        super.load(state, tag);
        for (int i = 0; i < LINES; i++) lines[i] = tag.getString("line" + i);
        color = tag.contains("color") ? tag.getInt("color") : -1;
        glow = tag.getBoolean("glow");
    }

    @Override
    public CompoundNBT getUpdateTag() {
        return save(new CompoundNBT());
    }

    @Override
    public SUpdateTileEntityPacket getUpdatePacket() {
        return new SUpdateTileEntityPacket(worldPosition, 127, getUpdateTag());
    }

    /** Forge calls this; Fabric gets it from a client mixin. */
    public void onDataPacket(net.minecraft.network.NetworkManager net, SUpdateTileEntityPacket pkt) {
        load(getBlockState(), pkt.getTag());
    }

    /** Text the client sends for the editor: {"x":..,"y":..,"z":..,"lines":[...]}. */
    public static String editJson(BlockPos pos, String[] lines) {
        JsonObject o = new JsonObject();
        o.addProperty("x", pos.getX());
        o.addProperty("y", pos.getY());
        o.addProperty("z", pos.getZ());
        JsonArray a = new JsonArray();
        for (String l : lines) a.add(l);
        o.add("lines", a);
        return o.toString();
    }

    /** A player saved the editor. Checked on the server: they must be close and the block must still be a writable grave. */
    public static void applyEdit(ServerPlayerEntity p, String json) {
        try {
            JsonObject o = new JsonParser().parse(json).getAsJsonObject();
            BlockPos pos = new BlockPos(o.get("x").getAsInt(), o.get("y").getAsInt(), o.get("z").getAsInt());
            if (p.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 8 * 8) return;
            if (!p.mayBuild() || !(p.level.getBlockEntity(pos) instanceof TombstoneBlockEntity be)) return;
            JsonArray a = o.getAsJsonArray("lines");
            for (int i = 0; i < LINES; i++) {
                String l = i < a.size() ? a.get(i).getAsString() : "";
                l = TextFormatting.stripFormatting(l).replaceAll("\\p{Cntrl}", "");
                be.lines[i] = l.length() > MAX ? l.substring(0, MAX) : l;
            }
            be.sync();
        } catch (Exception ignored) {
            // a broken message changes nothing
        }
    }
}
