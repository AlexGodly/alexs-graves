package com.alexgodly.graves;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** The storage inside a coffin or urn. The lid opens while someone has it open, like a barrel. */
public class CoffinBlockEntity extends RandomizableContainerBlockEntity {
    private NonNullList<ItemStack> items;
    /** Block id this coffin is made of (any-material coffins only), "" = its default. */
    public String material = "";
    private final ContainerOpenersCounter openers = new ContainerOpenersCounter() {
        @Override
        protected void onOpen(Level level, BlockPos pos, BlockState state) {
            level.playSound(null, pos, SoundEvents.CHEST_OPEN, SoundSource.BLOCKS, 0.6f, 0.7f + level.getRandom().nextFloat() * 0.1f);
            setOpen(state, true);
        }

        @Override
        protected void onClose(Level level, BlockPos pos, BlockState state) {
            level.playSound(null, pos, SoundEvents.CHEST_CLOSE, SoundSource.BLOCKS, 0.6f, 0.7f + level.getRandom().nextFloat() * 0.1f);
            setOpen(state, false);
        }

        @Override
        protected void openerCountChanged(Level level, BlockPos pos, BlockState state, int before, int after) {
        }

        @Override
        protected boolean isOwnContainer(Player player) {
            return player.containerMenu instanceof ChestMenu m && m.getContainer() == CoffinBlockEntity.this
                    || player.containerMenu instanceof BigCoffinMenu b && b.container() == CoffinBlockEntity.this;
        }
    };

    public CoffinBlockEntity(BlockPos pos, BlockState state) {
        super(Graves.COFFIN_BE.get(), pos, state);
        int rows = state.getBlock() instanceof CoffinBlock c ? CoffinStyles.ROWS[c.coffin] : 3;
        items = NonNullList.withSize(rows * 9, ItemStack.EMPTY);
    }

    private int rows() {
        return Math.max(1, items.size() / 9);
    }

    private void setOpen(BlockState state, boolean open) {
        if (level != null && state.hasProperty(CoffinBlock.OPEN)) level.setBlock(worldPosition, state.setValue(CoffinBlock.OPEN, open), 3);
    }

    @Override
    protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput tag) {
        super.saveAdditional(tag);
        if (!trySaveLootTable(tag)) ContainerHelper.saveAllItems(tag, items);
        if (!material.isEmpty()) tag.putString("material", material);
    }

    @Override
    protected void loadAdditional(net.minecraft.world.level.storage.ValueInput tag) {
        super.loadAdditional(tag);
        items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        if (!tryLoadLootTable(tag)) ContainerHelper.loadAllItems(tag, items);
        material = tag.getStringOr("material", "");
    }

    @Override
    protected void applyImplicitComponents(net.minecraft.core.component.DataComponentGetter input) {
        super.applyImplicitComponents(input);
        CustomData d = input.get(DataComponents.CUSTOM_DATA);
        if (d != null) material = d.copyTag().getStringOr("material", "");
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder b) {
        super.collectImplicitComponents(b);
        if (!material.isEmpty()) {
            CompoundTag t = new CompoundTag();
            t.putString("material", material);
            b.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
        }
    }

    @Override
    public CompoundTag getUpdateTag(net.minecraft.core.HolderGetter.Provider reg) {
        CompoundTag t = new CompoundTag();
        if (!material.isEmpty()) t.putString("material", material);
        return t;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** NeoForge: coffins are bigger than one block, so don't hide them too early. */
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition).inflate(1.0);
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
    protected Component getDefaultName() {
        Component n = MaterialCoffins.isMaterial(coffin()) ? MaterialCoffins.name(coffin(), material) : null;
        return n != null ? n : getBlockState().getBlock().getName();
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inv) {
        if (rows() > 6) return new BigCoffinMenu(id, inv, this);
        MenuType<?> type = switch (rows()) {
            case 1 -> MenuType.GENERIC_9x1;
            case 2 -> MenuType.GENERIC_9x2;
            case 3 -> MenuType.GENERIC_9x3;
            case 4 -> MenuType.GENERIC_9x4;
            case 5 -> MenuType.GENERIC_9x5;
            default -> MenuType.GENERIC_9x6;
        };
        return new ChestMenu(type, id, inv, this, Math.min(6, rows()));
    }

    @Override
    public void startOpen(net.minecraft.world.entity.ContainerUser player) {
        if (!remove && !player.getLivingEntity().isSpectator()) openers.incrementOpeners(player.getLivingEntity(), getLevel(), getBlockPos(), getBlockState(), player.getContainerInteractionRange());
    }

    @Override
    public void stopOpen(net.minecraft.world.entity.ContainerUser player) {
        if (!remove && !player.getLivingEntity().isSpectator()) openers.decrementOpeners(player.getLivingEntity(), getLevel(), getBlockPos(), getBlockState());
    }

    public void recheckOpen() {
        if (!remove) openers.recheckOpeners(getLevel(), getBlockPos(), getBlockState());
    }
}
