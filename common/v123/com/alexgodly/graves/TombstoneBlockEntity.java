package com.alexgodly.graves;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** The words written on a placed grave style, like a sign: four lines, a colour and glowing text. */
public class TombstoneBlockEntity extends BlockEntity {
    public static final int LINES = 4, MAX = 40;
    public final String[] lines = {"", "", "", ""};
    /** DyeColor id, or -1 for the stone's own ink (dark on light stone, light on dark stone). */
    public int color = -1;
    public boolean glow;

    public TombstoneBlockEntity(BlockPos pos, BlockState state) {
        super(Graves.TOMBSTONE_BE.get(), pos, state);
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
    protected void saveAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider reg) {
        super.saveAdditional(tag, reg);
        for (int i = 0; i < LINES; i++) tag.putString("line" + i, lines[i]);
        tag.putInt("color", color);
        tag.putBoolean("glow", glow);
    }

    @Override
    protected void loadAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider reg) {
        super.loadAdditional(tag, reg);
        for (int i = 0; i < LINES; i++) lines[i] = Nbt.stringOr(tag, "line" + i, "");
        color = Nbt.intOr(tag, "color", -1);
        glow = Nbt.boolOr(tag, "glow", false);
    }

    @Override
    public CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider reg) {
        return saveWithoutMetadata(reg);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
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
    public static void applyEdit(ServerPlayer p, String json) {
        try {
            JsonObject o = JsonParser.parseString(json).getAsJsonObject();
            BlockPos pos = new BlockPos(o.get("x").getAsInt(), o.get("y").getAsInt(), o.get("z").getAsInt());
            if (p.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 8 * 8) return;
            if (!p.mayBuild() || !(p.level().getBlockEntity(pos) instanceof TombstoneBlockEntity be)) return;
            JsonArray a = o.getAsJsonArray("lines");
            for (int i = 0; i < LINES; i++) {
                String l = i < a.size() ? a.get(i).getAsString() : "";
                l = ChatFormatting.stripFormatting(l).replaceAll("\\p{Cntrl}", "");
                be.lines[i] = l.length() > MAX ? l.substring(0, MAX) : l;
            }
            be.sync();
        } catch (Exception ignored) {
            // a broken message changes nothing
        }
    }
}
