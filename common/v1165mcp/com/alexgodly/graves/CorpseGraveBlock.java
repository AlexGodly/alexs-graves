package com.alexgodly.graves;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockReader;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.state.StateContainer;
import net.minecraft.state.BooleanProperty;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;

/**
 * The owner's body lying where they died, holding their items like a grave does. When buried, only a dirt mound shows.
 * The body starts at the side away from FACING and lies toward FACING, so it never reaches into a grave behind it.
 */
public class CorpseGraveBlock extends GraveBlock {
    public static final BooleanProperty BURIED = BooleanProperty.create("buried");
    private static final VoxelShape LYING = Block.box(0, 0, 0, 16, 5, 16);
    private static final VoxelShape MOUND = Block.box(1, 0, 1, 15, 4, 15);

    public CorpseGraveBlock(Properties props) {
        super(props);
        registerDefaultState(defaultBlockState().setValue(BURIED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateContainer.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(BURIED);
    }

    @Override
    public VoxelShape getShape(BlockState state, IBlockReader level, BlockPos pos, ISelectionContext ctx) {
        return state.getValue(BURIED) ? MOUND : LYING;
    }
}
