package com.alexgodly.graves;


import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.world.World;
import net.minecraft.item.ItemStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.Direction;
import net.minecraft.item.BlockItemUseContext;
import net.minecraft.world.IBlockReader;
import net.minecraft.block.Block;
import net.minecraft.block.HorizontalBlock;
import net.minecraft.block.BlockState;
import net.minecraft.state.StateContainer;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;

/** A decorative corpse. Feet point the way the player was looking when placing it. */
public class CorpseBlock extends HorizontalBlock {
    public static final net.minecraft.state.EnumProperty<CorpseSize> SIZE =
            net.minecraft.state.EnumProperty.create("size", CorpseSize.class);
    public final int corpse;
    private final VoxelShape[][] shapes = new VoxelShape[3][4];

    public CorpseBlock(Properties props, int corpse) {
        super(props);
        this.corpse = corpse;
        for (CorpseSize size : CorpseSize.values()) {
            double[] s = CorpseStyles.SHAPE[corpse];
            float k = size.scale;
            double[] sc = {clamp(8 + (s[0] - 8) * k), 0, clamp(8 + (s[2] - 8) * k), clamp(8 + (s[3] - 8) * k), clamp(s[4] * k), clamp(8 + (s[5] - 8) * k)};
            for (Direction d : Direction.Plane.HORIZONTAL) shapes[size.ordinal()][d.get2DDataValue()] = StylePicker.rotated(sc, d);
        }
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(SIZE, CorpseSize.NORMAL));
    }


    @Override
    protected void createBlockStateDefinition(StateContainer.Builder<Block, BlockState> builder) {
        builder.add(FACING, SIZE);
    }

    @Override
    public BlockState getStateForPlacement(BlockItemUseContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    protected ItemInteractionResult useItemOn(net.minecraft.item.ItemStack stack, BlockState state,
            net.minecraft.world.World level, BlockPos pos, net.minecraft.entity.player.PlayerEntity player,
            net.minecraft.util.Hand hand, net.minecraft.util.math.BlockRayTraceResult hit) {
        com.alexgodly.graves.Profile p = SkinCorpseBlock.profileFrom(stack);
        if (p == null || CorpseStyles.SKIN_POSE[corpse] < 0) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide) toSkin(level, pos, state, p, player);
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    protected net.minecraft.util.ActionResultType useWithoutItem(BlockState state, net.minecraft.world.World level, BlockPos pos,
            net.minecraft.entity.player.PlayerEntity player, net.minecraft.util.math.BlockRayTraceResult hit) {
        if (!player.isShiftKeyDown()) {
            if (!level.isClientSide) {
                CorpseSize next = state.getValue(SIZE).next();
                level.setBlock(pos, state.setValue(SIZE, next), 3);
                player.displayClientMessage(new net.minecraft.util.text.StringTextComponent("Size: " + next.label()).withStyle(net.minecraft.util.text.TextFormatting.GRAY), true);
            }
            return net.minecraft.util.ActionResultType.sidedSuccess(level.isClientSide);
        }
        if (CorpseStyles.SKIN_POSE[corpse] < 0) return net.minecraft.util.ActionResultType.PASS;
        if (!level.isClientSide) toSkin(level, pos, state, new Profile(player.getGameProfile()), player);
        return net.minecraft.util.ActionResultType.sidedSuccess(level.isClientSide);
    }

    /** Swap this corpse for the player-model version of the same pose, wearing the given skin. */
    private void toSkin(net.minecraft.world.World level, BlockPos pos, BlockState state,
                        com.alexgodly.graves.Profile p, net.minecraft.entity.player.PlayerEntity player) {
        Block target = Graves.SKIN_CORPSE_BLOCKS.get(CorpseStyles.SKIN_POSE[corpse]).get();
        level.setBlock(pos, target.defaultBlockState().setValue(FACING, state.getValue(FACING)), 3);
        if (level.getBlockEntity(pos) instanceof SkinCorpseBlockEntity be) {
            be.original = corpse;
            be.size = state.getValue(SIZE).ordinal();
            be.look = CorpseStyles.SKIN_LOOK[corpse];
            be.hide = CorpseStyles.SKIN_HIDE[corpse];
            be.setProfile(p);
        }
        player.displayClientMessage(new net.minecraft.util.text.StringTextComponent("Full-size, with your skin. Rotten flesh changes the look, a bone turns it back.")
                .withStyle(net.minecraft.util.text.TextFormatting.GRAY), true);
        level.playSound(null, pos, net.minecraft.util.SoundEvents.ARMOR_EQUIP_LEATHER, net.minecraft.util.SoundCategory.BLOCKS, 1f, 1f);
    }

    @Override
    public void animateTick(BlockState state, net.minecraft.world.World level, BlockPos pos, java.util.Random r) {
        if (!CorpseStyles.FLIES[corpse] || r.nextInt(3) != 0) return;
        double x = pos.getX() + 0.2 + r.nextDouble() * 0.6, y = pos.getY() + 0.3 + r.nextDouble() * 0.6, z = pos.getZ() + 0.2 + r.nextDouble() * 0.6;
        level.addParticle(net.minecraft.particles.ParticleTypes.MYCELIUM, x, y, z, (r.nextDouble() - 0.5) * 0.04, 0.01, (r.nextDouble() - 0.5) * 0.04);
    }

    @Override
    public VoxelShape getShape(BlockState state, IBlockReader level, BlockPos pos, ISelectionContext ctx) {
        return shapes[state.getValue(SIZE).ordinal()][state.getValue(FACING).get2DDataValue()];
    }

    private static double clamp(double v) {
        return Math.max(0, Math.min(16, v));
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
