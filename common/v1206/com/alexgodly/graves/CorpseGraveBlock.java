package com.alexgodly.graves;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The owner's body lying where they died, holding their items like a grave does. When buried, only a dirt mound shows.
 * The body starts at the side away from FACING and lies toward FACING, so it never reaches into a grave behind it.
 */
public class CorpseGraveBlock extends GraveBlock {
    public static final BooleanProperty BURIED = BooleanProperty.create("buried");
    private static final VoxelShape LYING = Block.box(0, 0, 0, 16, 5, 16);
    private static final VoxelShape MOUND = Block.box(1, 0, 1, 15, 4, 15);

    public static final com.mojang.serialization.MapCodec<CorpseGraveBlock> CODEC = simpleCodec(CorpseGraveBlock::new);

    @Override
    protected com.mojang.serialization.MapCodec<? extends net.minecraft.world.level.block.BaseEntityBlock> codec() {
        return CODEC;
    }

    public CorpseGraveBlock(Properties props) {
        super(props);
        registerDefaultState(defaultBlockState().setValue(BURIED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(BURIED);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(BURIED) ? MOUND : LYING;
    }
}
