package com.alexgodly.graves;

import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Links the block to its grave record and carries what the client needs to draw it. */
public class GraveBlockEntity extends BlockEntity {
    public int graveId;
    public UUID owner;
    public String ownerName = "";
    public ResolvableProfile profile;
    /** World game time (overworld) when protection ends. */
    public long protectedUntil;
    /** Draw the owner's body lying in front of the grave. */
    public boolean corpse;
    /** CorpseSize ordinal of that body. */
    public int corpseSize = 1;

    public GraveBlockEntity(BlockPos pos, BlockState state) {
        super(Graves.GRAVE_BE.get(), pos, state);
    }

    public void sync() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider reg) {
        super.saveAdditional(tag, reg);
        tag.putInt("grave", graveId);
        if (owner != null) tag.putUUID("owner", owner);
        tag.putString("name", ownerName);
        tag.putLong("protected", protectedUntil);
        tag.putBoolean("corpse", corpse);
        tag.putInt("csize", corpseSize);
        if (profile != null) {
            ResolvableProfile.CODEC.encodeStart(NbtOps.INSTANCE, profile).result().ifPresent(p -> tag.put("profile", p));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider reg) {
        super.loadAdditional(tag, reg);
        graveId = tag.getInt("grave");
        if (tag.hasUUID("owner")) owner = tag.getUUID("owner");
        ownerName = tag.getString("name");
        protectedUntil = tag.getLong("protected");
        corpse = tag.getBoolean("corpse");
        corpseSize = tag.contains("csize") ? tag.getInt("csize") : 1;
        if (tag.contains("profile")) {
            profile = ResolvableProfile.CODEC.parse(NbtOps.INSTANCE, tag.get("profile")).result().orElse(null);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider reg) {
        return saveWithoutMetadata(reg);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
