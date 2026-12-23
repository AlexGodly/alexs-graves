package com.alexgodly.graves;


import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.Direction;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.ActionResultType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import net.minecraft.block.ContainerBlock;
import net.minecraft.block.Block;
import net.minecraft.block.HorizontalBlock;
import net.minecraft.block.BlockRenderType;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.BlockState;
import net.minecraft.state.StateContainer;
import net.minecraft.state.DirectionProperty;
import net.minecraft.state.IntegerProperty;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;

/** The grave placed where a player died. It cannot be broken: it is opened by right-clicking. */
public class GraveBlock extends ContainerBlock {
    public static final DirectionProperty FACING = HorizontalBlock.FACING;
    public static final IntegerProperty STYLE = IntegerProperty.create("style", 0, GraveStyles.COUNT - 1);


    public GraveBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(STYLE, 0));
    }


    @Override
    protected void createBlockStateDefinition(StateContainer.Builder<Block, BlockState> builder) {
        builder.add(FACING, STYLE);
    }

    @Override
    public BlockRenderType getRenderShape(BlockState state) {
        return BlockRenderType.MODEL;
    }

    @Override
    public VoxelShape getShape(BlockState state, IBlockReader level, BlockPos pos, ISelectionContext ctx) {
        return StylePicker.shape(state.getValue(STYLE), state.getValue(FACING));
    }

    @Override
    public TileEntity newBlockEntity(net.minecraft.world.IBlockReader getter) {
        BlockState state = defaultBlockState();
        return new GraveBlockEntity(state);
    }

    protected ActionResultType useWithoutItem(BlockState state, World level, BlockPos pos, PlayerEntity player, BlockRayTraceResult hit) {
        if (level.isClientSide) return ActionResultType.SUCCESS;
        if (player instanceof ServerPlayerEntity sp && level.getBlockEntity(pos) instanceof GraveBlockEntity be) {
            GraveManager.use(sp, be);
        }
        return ActionResultType.CONSUME;
    }

    @Override
    public ActionResultType use(BlockState state, World level, BlockPos pos, PlayerEntity player, Hand hand, BlockRayTraceResult hit) {
        return hand == Hand.MAIN_HAND ? useWithoutItem(state, level, pos, player, hit) : ActionResultType.PASS;
    }
}
