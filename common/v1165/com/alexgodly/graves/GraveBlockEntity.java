package com.alexgodly.graves;

import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Links the block to its grave record and carries what the client needs to draw it. */
public class GraveBlockEntity extends BlockEntity {
    public int graveId;
    public UUID owner;
    public String ownerName = "";
    public Profile profile;
    /** World game time (overworld) when protection ends. */
    public long protectedUntil;
    /** Draw the owner's body lying in front of the grave. */
    public boolean corpse;
    /** CorpseSize ordinal of that body. */
    public int corpseSize = 1;

    public GraveBlockEntity(BlockState state) {
        super(Graves.GRAVE_BE.get());
    }

    public void sync() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        super.save(tag);
        tag.putInt("grave", graveId);
        if (owner != null) tag.putUUID("owner", owner);
        tag.putString("name", ownerName);
        tag.putLong("protected", protectedUntil);
        tag.putBoolean("corpse", corpse);
        tag.putInt("csize", corpseSize);
        if (profile != null) {
            tag.put("profile", profile.save());
        }
        return tag;
    }

    @Override
    public void load(BlockState state, CompoundTag tag) {
        super.load(state, tag);
        graveId = tag.getInt("grave");
        if (tag.hasUUID("owner")) owner = tag.getUUID("owner");
        ownerName = tag.getString("name");
        protectedUntil = tag.getLong("protected");
        corpse = tag.getBoolean("corpse");
        corpseSize = tag.contains("csize") ? tag.getInt("csize") : 1;
        if (tag.contains("profile")) {
            profile = Profile.load(tag.getCompound("profile"));
        }
    }

    @Override
    public CompoundTag getUpdateTag() {
        return save(new CompoundTag());
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return new ClientboundBlockEntityDataPacket(worldPosition, 127, getUpdateTag());
    }

    /** Forge calls this; Fabric gets it from a client mixin. */
    public void onDataPacket(net.minecraft.network.Connection net, ClientboundBlockEntityDataPacket pkt) {
        load(getBlockState(), pkt.getTag());
    }
}
