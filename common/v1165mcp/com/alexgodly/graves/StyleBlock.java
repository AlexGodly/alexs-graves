package com.alexgodly.graves;


import net.minecraft.util.math.BlockPos;
import net.minecraft.util.Direction;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.Hand;
import net.minecraft.util.ActionResultType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.DyeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.BlockItemUseContext;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.HorizontalBlock;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.BlockState;
import net.minecraft.state.StateContainer;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;

/**
 * A craftable, placeable copy of one grave style, for decorating and for choosing your grave style.
 * Styles with a flat stone face can be written on like a sign.
 */
public class StyleBlock extends HorizontalBlock implements ITileEntityProvider {
    public final int style;

    public StyleBlock(Properties props, int style) {
        super(props);
        this.style = style;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    /** Can players write on this style? */
    public boolean writable() {
        return style >= 0 && style < GraveStyles.COUNT && GraveStyles.TEXT[style].length > 0;
    }


    @Override
    protected void createBlockStateDefinition(StateContainer.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockItemUseContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState state, IBlockReader level, BlockPos pos, ISelectionContext ctx) {
        return StylePicker.shape(style, state.getValue(FACING));
    }

    @Override
    public TileEntity newBlockEntity(net.minecraft.world.IBlockReader getter) {
        BlockState state = defaultBlockState();
        return writable() && Graves.TOMBSTONE_BE != null ? new TombstoneBlockEntity(state) : null;
    }

    protected ActionResultType useWithoutItem(BlockState state, World level, BlockPos pos, PlayerEntity player, BlockRayTraceResult hit) {
        if (!writable() || !player.getMainHandItem().isEmpty() || player.isShiftKeyDown() || !player.mayBuild()) return ActionResultType.PASS;
        if (!(level.getBlockEntity(pos) instanceof TombstoneBlockEntity)) return ActionResultType.PASS;
        if (level.isClientSide) Graves.openTombstoneEditor.accept(pos);
        return ActionResultType.sidedSuccess(level.isClientSide);
    }

    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, World level, BlockPos pos, PlayerEntity player, Hand hand, BlockRayTraceResult hit) {
        if (!writable() || !(level.getBlockEntity(pos) instanceof TombstoneBlockEntity be) || !be.hasText() || !player.mayBuild()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        boolean changed;
        if (stack.getItem() instanceof DyeItem dye) {
            changed = be.color != dye.getDyeColor().getId();
            if (changed) be.color = dye.getDyeColor().getId();
            if (changed) level.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundCategory.BLOCKS, 1f, 1f);
        } else if ((stack.getItem() == Items.GLOWSTONE_DUST)) {
            changed = !be.glow;
            be.glow = true;
            if (changed) level.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundCategory.BLOCKS, 1f, 1f);
        } else if ((stack.getItem() == Items.INK_SAC)) {
            changed = be.glow || be.color != -1;
            be.glow = false;
            be.color = -1;
            if (changed) level.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundCategory.BLOCKS, 1f, 1f);
        } else {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!changed) return ItemInteractionResult.CONSUME;
        if (!level.isClientSide) {
            be.sync();
            if (!player.abilities.instabuild) stack.shrink(1);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public ActionResultType use(BlockState state, World level, BlockPos pos, PlayerEntity player, Hand hand, BlockRayTraceResult hit) {
        ItemStack held = player.getItemInHand(hand);
        if (!held.isEmpty()) {
            ItemInteractionResult r = useItemOn(held, state, level, pos, player, hand, hit);
            if (r == ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION) return ActionResultType.PASS;
            if (r != ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION) return r.result();
        }
        return hand == Hand.MAIN_HAND ? useWithoutItem(state, level, pos, player, hit) : ActionResultType.PASS;
    }
}
