package com.alexgodly.graves;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Holds the skin (a player profile) and the look (fresh, pale, rotting) of a player skin corpse. */
public class SkinCorpseBlockEntity extends BlockEntity {
    public ResolvableProfile profile;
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

    public void setProfile(ResolvableProfile p) {
        this.profile = p;
        sync();
        if (p != null && !p.isResolved() && level != null && level.getServer() != null) {
            p.resolve().thenAcceptAsync(r -> {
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
    protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput tag) {
        super.saveAdditional(tag);
        tag.putInt("look", look);
        tag.putInt("hide", hide);
        tag.putInt("original", original);
        tag.putInt("size", size);
        if (profile != null) {
            tag.store("profile", ResolvableProfile.CODEC, profile);
        }
    }

    @Override
    protected void loadAdditional(net.minecraft.world.level.storage.ValueInput tag) {
        super.loadAdditional(tag);
        look = tag.getIntOr("look", 0);
        hide = tag.getIntOr("hide", 0);
        original = tag.getIntOr("original", -1);
        size = tag.getIntOr("size", 1);
        profile = tag.read("profile", ResolvableProfile.CODEC).orElse(null);
    }

    @Override
    protected void applyImplicitComponents(net.minecraft.core.component.DataComponentGetter input) {
        super.applyImplicitComponents(input);
        ResolvableProfile p = input.get(DataComponents.PROFILE);
        if (p != null) this.profile = p;
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder b) {
        super.collectImplicitComponents(b);
        if (profile != null) b.set(DataComponents.PROFILE, profile);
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
