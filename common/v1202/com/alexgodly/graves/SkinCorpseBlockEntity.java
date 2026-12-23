package com.alexgodly.graves;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Holds the skin (a player profile) and the look (fresh, pale, rotting) of a player skin corpse. */
public class SkinCorpseBlockEntity extends BlockEntity {
    public Profile profile;
    /** SkinCorpseBlock.LOOKS: fresh, pale, rotting, bloody, burnt, frozen, drowned, skeleton, wither skeleton, prisoner, rotting prisoner, knight. */
    public int look;
    /** Missing body parts: 1 head, 2 right arm, 4 left arm, 8 legs. */
    public int hide;
    /** The craftable corpse this came from (-1 = none), restored with a bone. */
    public int original = -1;
    /** CorpseSize ordinal. */
    public int size = 1;

    public SkinCorpseBlockEntity(BlockPos pos, BlockState state) {
        super(Graves.SKIN_CORPSE_BE.get(), pos, state);
    }

    public void setProfile(Profile p) {
        this.profile = p;
        sync();
        if (p != null && !p.isResolved() && level != null && level.getServer() != null) {
            p.resolve(level.getServer()).thenAcceptAsync(r -> {
                this.profile = r;
                sync();
            }, level.getServer());
        }
    }

    public void sync() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("look", look);
        tag.putInt("hide", hide);
        tag.putInt("original", original);
        tag.putInt("size", size);
        if (profile != null) {
            tag.put("profile", profile.save());
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        look = tag.getInt("look");
        hide = tag.getInt("hide");
        original = tag.contains("original") ? tag.getInt("original") : -1;
        size = tag.contains("size") ? tag.getInt("size") : 1;
        profile = tag.contains("profile") ? Profile.load(tag.getCompound("profile")) : null;
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
