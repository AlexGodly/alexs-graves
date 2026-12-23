package com.alexgodly.graves;


import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A craftable, placeable copy of one grave style, for decorating and for choosing your grave style.
 * Styles with a flat stone face can be written on like a sign.
 */
public class StyleBlock extends HorizontalDirectionalBlock implements EntityBlock {

    @Override
    protected com.mojang.serialization.MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return simpleCodec(p -> new StyleBlock(p, 0));
    }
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
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return StylePicker.shape(style, state.getValue(FACING));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return writable() && Graves.TOMBSTONE_BE != null ? new TombstoneBlockEntity(pos, state) : null;
    }

    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!writable() || !player.getMainHandItem().isEmpty() || player.isShiftKeyDown() || !player.mayBuild()) return InteractionResult.PASS;
        if (!(level.getBlockEntity(pos) instanceof TombstoneBlockEntity)) return InteractionResult.PASS;
        if (level.isClientSide) Graves.openTombstoneEditor.accept(pos);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!writable() || !(level.getBlockEntity(pos) instanceof TombstoneBlockEntity be) || !be.hasText() || !player.mayBuild()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        boolean changed;
        if (stack.getItem() instanceof DyeItem dye) {
            changed = be.color != dye.getDyeColor().getId();
            if (changed) be.color = dye.getDyeColor().getId();
            if (changed) level.playSound(null, pos, SoundEvents.DYE_USE, SoundSource.BLOCKS, 1f, 1f);
        } else if (stack.is(Items.GLOW_INK_SAC)) {
            changed = !be.glow;
            be.glow = true;
            if (changed) level.playSound(null, pos, SoundEvents.GLOW_INK_SAC_USE, SoundSource.BLOCKS, 1f, 1f);
        } else if (stack.is(Items.INK_SAC)) {
            changed = be.glow || be.color != -1;
            be.glow = false;
            be.color = -1;
            if (changed) level.playSound(null, pos, SoundEvents.INK_SAC_USE, SoundSource.BLOCKS, 1f, 1f);
        } else {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!changed) return ItemInteractionResult.CONSUME;
        if (!level.isClientSide) {
            be.sync();
            if (!player.getAbilities().instabuild) stack.shrink(1);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        if (!held.isEmpty()) {
            ItemInteractionResult r = useItemOn(held, state, level, pos, player, hand, hit);
            if (r == ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION) return InteractionResult.PASS;
            if (r != ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION) return r.result();
        }
        return hand == InteractionHand.MAIN_HAND ? useWithoutItem(state, level, pos, player, hit) : InteractionResult.PASS;
    }
}
