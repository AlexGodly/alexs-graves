package com.alexgodly.graves;


import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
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

    @Override
    protected com.mojang.serialization.MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return simpleCodec(p -> new CorpseBlock(p, 0));
    }
    public static final net.minecraft.world.level.block.state.properties.EnumProperty<CorpseSize> SIZE =
            net.minecraft.world.level.block.state.properties.EnumProperty.create("size", CorpseSize.class);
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
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, SIZE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    protected ItemInteractionResult useItemOn(net.minecraft.world.item.ItemStack stack, BlockState state,
            net.minecraft.world.level.Level level, BlockPos pos, net.minecraft.world.entity.player.Player player,
            net.minecraft.world.InteractionHand hand, net.minecraft.world.phys.BlockHitResult hit) {
        com.alexgodly.graves.Profile p = SkinCorpseBlock.profileFrom(stack);
        if (p == null || CorpseStyles.SKIN_POSE[corpse] < 0) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide) toSkin(level, pos, state, p, player);
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    protected net.minecraft.world.InteractionResult useWithoutItem(BlockState state, net.minecraft.world.level.Level level, BlockPos pos,
            net.minecraft.world.entity.player.Player player, net.minecraft.world.phys.BlockHitResult hit) {
        if (!player.isShiftKeyDown()) {
            if (!level.isClientSide) {
                CorpseSize next = state.getValue(SIZE).next();
                level.setBlock(pos, state.setValue(SIZE, next), 3);
                player.displayClientMessage(net.minecraft.network.chat.Component.literal("Size: " + next.label()).withStyle(net.minecraft.ChatFormatting.GRAY), true);
            }
            return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (CorpseStyles.SKIN_POSE[corpse] < 0) return net.minecraft.world.InteractionResult.PASS;
        if (!level.isClientSide) toSkin(level, pos, state, new Profile(player.getGameProfile()), player);
        return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Swap this corpse for the player-model version of the same pose, wearing the given skin. */
    private void toSkin(net.minecraft.world.level.Level level, BlockPos pos, BlockState state,
                        com.alexgodly.graves.Profile p, net.minecraft.world.entity.player.Player player) {
        Block target = Graves.SKIN_CORPSE_BLOCKS.get(CorpseStyles.SKIN_POSE[corpse]).get();
        level.setBlock(pos, target.defaultBlockState().setValue(FACING, state.getValue(FACING)), 3);
        if (level.getBlockEntity(pos) instanceof SkinCorpseBlockEntity be) {
            be.original = corpse;
            be.size = state.getValue(SIZE).ordinal();
            be.look = CorpseStyles.SKIN_LOOK[corpse];
            be.hide = CorpseStyles.SKIN_HIDE[corpse];
            be.setProfile(p);
        }
        player.displayClientMessage(net.minecraft.network.chat.Component.literal("Full-size, with your skin. Rotten flesh changes the look, a bone turns it back.")
                .withStyle(net.minecraft.ChatFormatting.GRAY), true);
        level.playSound(null, pos, net.minecraft.sounds.SoundEvents.ARMOR_EQUIP_LEATHER, net.minecraft.sounds.SoundSource.BLOCKS, 1f, 1f);
    }

    @Override
    public void animateTick(BlockState state, net.minecraft.world.level.Level level, BlockPos pos, net.minecraft.util.RandomSource r) {
        if (!CorpseStyles.FLIES[corpse] || r.nextInt(3) != 0) return;
        double x = pos.getX() + 0.2 + r.nextDouble() * 0.6, y = pos.getY() + 0.3 + r.nextDouble() * 0.6, z = pos.getZ() + 0.2 + r.nextDouble() * 0.6;
        level.addParticle(net.minecraft.core.particles.ParticleTypes.MYCELIUM, x, y, z, (r.nextDouble() - 0.5) * 0.04, 0.01, (r.nextDouble() - 0.5) * 0.04);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return shapes[state.getValue(SIZE).ordinal()][state.getValue(FACING).get2DDataValue()];
    }

    private static double clamp(double v) {
        return Math.max(0, Math.min(16, v));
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
