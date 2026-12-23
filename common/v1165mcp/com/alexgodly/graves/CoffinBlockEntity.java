package com.alexgodly.graves;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.NonNullList;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.IPacket;
import net.minecraft.client.network.play.IClientPlayNetHandler;
import net.minecraft.network.play.server.SUpdateTileEntityPacket;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.inventory.ItemStackHelper;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.container.Container;
import net.minecraft.inventory.container.ChestContainer;
import net.minecraft.inventory.container.ContainerType;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.tileentity.LockableLootTileEntity;
import net.minecraft.block.BlockState;

/** The storage inside a coffin or urn. The lid opens while someone has it open, like a barrel. */
public class CoffinBlockEntity extends LockableLootTileEntity {
    private NonNullList<ItemStack> items;
    /** Block id this coffin is made of (any-material coffins only), "" = its default. */
    public String material = "";
    private int openCount;

    public CoffinBlockEntity(BlockState state) {
        super(Graves.COFFIN_BE.get());
        int rows = state != null && state.getBlock() instanceof CoffinBlock c ? CoffinStyles.ROWS[c.coffin] : 3;
        items = NonNullList.withSize(rows * 9, ItemStack.EMPTY);
    }

    private int rows() {
        return Math.max(1, items.size() / 9);
    }

    private void setOpen(BlockState state, boolean open) {
        if (level != null && state.hasProperty(CoffinBlock.OPEN)) level.setBlock(worldPosition, state.setValue(CoffinBlock.OPEN, open), 3);
    }

    @Override
    public CompoundNBT save(CompoundNBT tag) {
        super.save(tag);
        if (!trySaveLootTable(tag)) ItemStackHelper.saveAllItems(tag, items);
        if (!material.isEmpty()) tag.putString("material", material);
        return tag;
    }

    @Override
    public void load(BlockState state, CompoundNBT tag) {
        super.load(state, tag);
        items = NonNullList.withSize((state.getBlock() instanceof CoffinBlock c ? CoffinStyles.ROWS[c.coffin] : 3) * 9, ItemStack.EMPTY);
        if (!tryLoadLootTable(tag)) ItemStackHelper.loadAllItems(tag, items);
        material = tag.getString("material");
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

    /** NeoForge: coffins are bigger than one block, so don't hide them too early. */
    public net.minecraft.util.math.AxisAlignedBB getRenderBoundingBox() {
        return new net.minecraft.util.math.AxisAlignedBB(worldPosition).inflate(1.0);
    }

    public int coffin() {
        return getBlockState().getBlock() instanceof CoffinBlock c ? c.coffin : -1;
    }

    @Override
    public int getContainerSize() {
        return items.size();
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> list) {
        items = list;
    }

    @Override
    protected ITextComponent getDefaultName() {
        ITextComponent n = MaterialCoffins.isMaterial(coffin()) ? MaterialCoffins.name(coffin(), material) : null;
        return n != null ? n : getBlockState().getBlock().getName();
    }

    @Override
    protected Container createMenu(int id, PlayerInventory inv) {
        if (rows() > 6) return new BigCoffinMenu(id, inv, this);
        ContainerType<?> type = switch (rows()) {
            case 1 -> ContainerType.GENERIC_9x1;
            case 2 -> ContainerType.GENERIC_9x2;
            case 3 -> ContainerType.GENERIC_9x3;
            case 4 -> ContainerType.GENERIC_9x4;
            case 5 -> ContainerType.GENERIC_9x5;
            default -> ContainerType.GENERIC_9x6;
        };
        return new ChestContainer(type, id, inv, this, Math.min(6, rows()));
    }

    @Override
    public void startOpen(PlayerEntity player) {
        if (!remove && !player.isSpectator() && level != null) {
            if (openCount++ == 0) {
                level.playSound(null, worldPosition, SoundEvents.CHEST_OPEN, SoundCategory.BLOCKS, 0.6f, 0.7f + level.random.nextFloat() * 0.1f);
                setOpen(getBlockState(), true);
            }
        }
    }

    @Override
    public void stopOpen(PlayerEntity player) {
        if (!remove && !player.isSpectator() && level != null && openCount > 0) {
            if (--openCount == 0) {
                level.playSound(null, worldPosition, SoundEvents.CHEST_CLOSE, SoundCategory.BLOCKS, 0.6f, 0.7f + level.random.nextFloat() * 0.1f);
                setOpen(getBlockState(), false);
            }
        }
    }

    public void recheckOpen() {
        if (!remove && openCount <= 0 && getBlockState().hasProperty(CoffinBlock.OPEN) && getBlockState().getValue(CoffinBlock.OPEN)) setOpen(getBlockState(), false);
    }
}
