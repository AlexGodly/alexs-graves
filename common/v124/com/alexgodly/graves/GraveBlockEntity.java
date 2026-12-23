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
    protected void saveAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider reg) {
        super.saveAdditional(tag, reg);
        tag.putInt("grave", graveId);
        if (owner != null) Nbt.store(tag, "owner", net.minecraft.core.UUIDUtil.CODEC, owner);
        tag.putString("name", ownerName);
        tag.putLong("protected", protectedUntil);
        tag.putBoolean("corpse", corpse);
        tag.putInt("csize", corpseSize);
        if (profile != null) {
            Nbt.store(tag, "profile", ResolvableProfile.CODEC, profile);
        }
    }

    @Override
    protected void loadAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider reg) {
        super.loadAdditional(tag, reg);
        graveId = Nbt.intOr(tag, "grave", 0);
        owner = Nbt.read(tag, "owner", net.minecraft.core.UUIDUtil.CODEC).orElse(null);
        ownerName = Nbt.stringOr(tag, "name", "");
        protectedUntil = Nbt.longOr(tag, "protected", 0L);
        corpse = Nbt.boolOr(tag, "corpse", false);
        corpseSize = Nbt.intOr(tag, "csize", 1);
        profile = Nbt.read(tag, "profile", ResolvableProfile.CODEC).orElse(null);
    }

    @Override
    public CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider reg) {
        return saveWithoutMetadata(reg);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
