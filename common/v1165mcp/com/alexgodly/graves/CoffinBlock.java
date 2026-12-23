package com.alexgodly.graves;


import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.Direction;
import net.minecraft.world.server.ServerWorld;
import java.util.Random;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.util.ActionResultType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.container.Container;
import net.minecraft.item.BlockItemUseContext;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.HorizontalBlock;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.BlockState;
import net.minecraft.state.StateContainer;
import net.minecraft.state.properties.BlockStateProperties;
import net.minecraft.state.BooleanProperty;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;

/** A coffin or urn you can store things in. */
public class CoffinBlock extends HorizontalBlock implements ITileEntityProvider {
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    public final int coffin;
    private final VoxelShape[] shapes = new VoxelShape[4];

    public CoffinBlock(Properties props, int coffin) {
        super(props);
        this.coffin = coffin;
        for (Direction d : Direction.Plane.HORIZONTAL) shapes[d.get2DDataValue()] = StylePicker.rotated(CoffinStyles.SHAPE[coffin], d);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(OPEN, false));
    }


    @Override
    protected void createBlockStateDefinition(StateContainer.Builder<Block, BlockState> builder) {
        builder.add(FACING, OPEN);
    }

    @Override
    public BlockState getStateForPlacement(BlockItemUseContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public TileEntity newBlockEntity(net.minecraft.world.IBlockReader getter) {
        BlockState state = defaultBlockState();
        return new CoffinBlockEntity(state);
    }

    protected ActionResultType useWithoutItem(BlockState state, World level, BlockPos pos, PlayerEntity player, BlockRayTraceResult hit) {
        if (level.isClientSide) return ActionResultType.SUCCESS;
        if (level.getBlockEntity(pos) instanceof CoffinBlockEntity be) {
            if (player.isShiftKeyDown() && player instanceof net.minecraft.entity.player.ServerPlayerEntity sp
                    && CoffinSleep.tryUse(sp, (ServerWorld) level, pos, state, this, be)) return ActionResultType.CONSUME;
            player.openMenu(be);
        }
        return ActionResultType.CONSUME;
    }

    @Override
    public void onRemove(BlockState state, World level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock())) {
            if (level.getBlockEntity(pos) instanceof CoffinBlockEntity be) {
                InventoryHelper.dropContents(level, pos, be);
                level.updateNeighbourForOutputSignal(pos, this);
            }
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    public void tick(BlockState state, ServerWorld level, BlockPos pos, Random random) {
        if (level.getBlockEntity(pos) instanceof CoffinBlockEntity be) be.recheckOpen();
    }

    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    public int getAnalogOutputSignal(BlockState state, World level, BlockPos pos) {
        return Container.getRedstoneSignalFromBlockEntity(level.getBlockEntity(pos));
    }

    @Override
    public VoxelShape getShape(BlockState state, IBlockReader level, BlockPos pos, ISelectionContext ctx) {
        return shapes[state.getValue(FACING).get2DDataValue()];
    }

    @Override
    public ActionResultType use(BlockState state, World level, BlockPos pos, PlayerEntity player, Hand hand, BlockRayTraceResult hit) {
        return hand == Hand.MAIN_HAND ? useWithoutItem(state, level, pos, player, hit) : ActionResultType.PASS;
    }
}
