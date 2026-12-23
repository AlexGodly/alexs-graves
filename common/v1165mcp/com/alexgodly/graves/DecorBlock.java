package com.alexgodly.graves;


import net.minecraft.util.math.BlockPos;
import net.minecraft.util.Direction;
import net.minecraft.item.BlockItemUseContext;
import net.minecraft.world.IBlockReader;
import net.minecraft.block.Block;
import net.minecraft.block.HorizontalBlock;
import net.minecraft.block.BlockState;
import net.minecraft.state.StateContainer;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShapes;
import net.minecraft.util.math.shapes.VoxelShape;

/** A graveyard decoration: fences, gates, lamps, candles, statues, trees and the rest. */
public class DecorBlock extends HorizontalBlock {
    private static final VoxelShape[][] SHAPES = new VoxelShape[DecorStyles.COUNT][4];

    static {
        for (int i = 0; i < DecorStyles.COUNT; i++) {
            for (Direction d : Direction.Plane.HORIZONTAL) SHAPES[i][d.get2DDataValue()] = StylePicker.rotated(DecorStyles.SHAPE[i], d);
        }
    }

    public final int decor;

    public DecorBlock(Properties props, int decor) {
        super(props);
        this.decor = decor;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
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
        return SHAPES[decor][state.getValue(FACING).get2DDataValue()];
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, IBlockReader level, BlockPos pos, ISelectionContext ctx) {
        return DecorStyles.SOLID[decor] ? getShape(state, level, pos, ctx) : VoxelShapes.empty();
    }
}
