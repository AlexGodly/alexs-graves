package com.alexgodly.graves;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A decorative corpse. Feet point the way the player was looking when placing it. */
public class CorpseBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<CorpseBlock> CODEC = simpleCodec(p -> new CorpseBlock(p, 0));
    public final int corpse;
    private final VoxelShape[] shapes = new VoxelShape[4];

    public CorpseBlock(Properties props, int corpse) {
        super(props);
        this.corpse = corpse;
        for (Direction d : Direction.Plane.HORIZONTAL) shapes[d.get2DDataValue()] = StylePicker.rotated(CorpseStyles.SHAPE[corpse], d);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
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
    protected net.minecraft.world.ItemInteractionResult useItemOn(net.minecraft.world.item.ItemStack stack, BlockState state,
            net.minecraft.world.level.Level level, BlockPos pos, net.minecraft.world.entity.player.Player player,
            net.minecraft.world.InteractionHand hand, net.minecraft.world.phys.BlockHitResult hit) {
        net.minecraft.world.item.component.ResolvableProfile p = SkinCorpseBlock.profileFrom(stack);
        if (p == null || CorpseStyles.SKIN_POSE[corpse] < 0) return net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide) toSkin(level, pos, state, p, player);
        return net.minecraft.world.ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected net.minecraft.world.InteractionResult useWithoutItem(BlockState state, net.minecraft.world.level.Level level, BlockPos pos,
            net.minecraft.world.entity.player.Player player, net.minecraft.world.phys.BlockHitResult hit) {
        if (!player.isShiftKeyDown() || CorpseStyles.SKIN_POSE[corpse] < 0) return net.minecraft.world.InteractionResult.PASS;
        if (!level.isClientSide) toSkin(level, pos, state, new net.minecraft.world.item.component.ResolvableProfile(player.getGameProfile()), player);
        return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Swap this corpse for the player-model version of the same pose, wearing the given skin. */
    private void toSkin(net.minecraft.world.level.Level level, BlockPos pos, BlockState state,
                        net.minecraft.world.item.component.ResolvableProfile p, net.minecraft.world.entity.player.Player player) {
        Block target = Graves.SKIN_CORPSE_BLOCKS.get(CorpseStyles.SKIN_POSE[corpse]).get();
        level.setBlock(pos, target.defaultBlockState().setValue(FACING, state.getValue(FACING)), 3);
        if (level.getBlockEntity(pos) instanceof SkinCorpseBlockEntity be) {
            be.original = corpse;
            be.look = CorpseStyles.KEYS[corpse].contains("rotting") ? 2 : 0;
            be.setProfile(p);
        }
        player.displayClientMessage(net.minecraft.network.chat.Component.literal("Skin changed. Right-click with a bone to undo.")
                .withStyle(net.minecraft.ChatFormatting.GRAY), true);
        level.playSound(null, pos, net.minecraft.sounds.SoundEvents.ARMOR_EQUIP_LEATHER.value(), net.minecraft.sounds.SoundSource.BLOCKS, 1f, 1f);
    }

    @Override
    public void animateTick(BlockState state, net.minecraft.world.level.Level level, BlockPos pos, net.minecraft.util.RandomSource r) {
        if (!CorpseStyles.FLIES[corpse] || r.nextInt(3) != 0) return;
        double x = pos.getX() + 0.2 + r.nextDouble() * 0.6, y = pos.getY() + 0.3 + r.nextDouble() * 0.6, z = pos.getZ() + 0.2 + r.nextDouble() * 0.6;
        level.addParticle(net.minecraft.core.particles.ParticleTypes.MYCELIUM, x, y, z, (r.nextDouble() - 0.5) * 0.04, 0.01, (r.nextDouble() - 0.5) * 0.04);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return shapes[state.getValue(FACING).get2DDataValue()];
    }
}
