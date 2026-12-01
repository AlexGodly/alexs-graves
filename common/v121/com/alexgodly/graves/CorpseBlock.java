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
