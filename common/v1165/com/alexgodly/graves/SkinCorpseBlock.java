package com.alexgodly.graves;

import java.util.Optional;

import com.mojang.authlib.properties.PropertyMap;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import com.alexgodly.graves.Profile;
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
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A corpse drawn with a real player model and any player's skin.
 * Player head or name tag: use that player's skin. Sneak with an empty hand: your own skin. Rotten flesh: change the look.
 */
public class SkinCorpseBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final String[] POSES = {"lying", "face_down", "sitting", "hanging", "hanged", "chained", "slumped", "standing"};
    public static final String[] LOOKS = {"Fresh", "Pale", "Rotting", "Bloody", "Burnt", "Frozen", "Drowned", "Skeleton", "Wither skeleton",
            "Prisoner", "Rotting prisoner", "Knight"};
    /** A baby-sized player (big head, small body) instead of a grown-up one. */
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty BABY =
            net.minecraft.world.level.block.state.properties.BooleanProperty.create("baby");
    public final int pose;
    /** Without a player skin it shows Alex (slim arms) instead of Steve. */
    public final boolean alex;

    public SkinCorpseBlock(Properties props, int pose) {
        this(props, pose, false);
    }

    public SkinCorpseBlock(Properties props, int pose, boolean alex) {
        super(props);
        this.pose = pose;
        this.alex = alex;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(BABY, false));
    }


    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, BABY);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockState st = defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        net.minecraft.nbt.CompoundTag bs = ctx.getItemInHand().getTagElement("BlockStateTag");
        return bs != null && "true".equals(bs.getString("baby")) ? st.setValue(BABY, true) : st;
    }

    @Override
    public BlockEntity newBlockEntity(net.minecraft.world.level.BlockGetter getter) {
        BlockState state = defaultBlockState();
        return new SkinCorpseBlockEntity(state);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return pose <= 1 ? Block.box(0, 0, 0, 16, 5, 16) : pose == 2 || pose == 6 ? Block.box(2, 0, 0, 14, 14, 16) : pose == 7 ? Block.box(3, 0, 3, 13, 16, 13) : Shapes.block();
    }

    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof SkinCorpseBlockEntity be)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        Profile prof = profileFrom(stack);
        if (prof != null) {
            if (!level.isClientSide) be.setProfile(prof);
            return done(level, pos, player, "Skin changed.");
        }
        if ((stack.getItem() == Items.BONE) && be.original >= 0 && be.original < CorpseStyles.COUNT) {
            if (!level.isClientSide) {
                level.setBlock(pos, Graves.CORPSE_BLOCKS.get(be.original).get().defaultBlockState().setValue(FACING, state.getValue(FACING))
                        .setValue(CorpseBlock.SIZE, CorpseSize.values()[Math.max(0, Math.min(2, be.size))]), 3);
            }
            return done(level, pos, player, "Back to normal.");
        }
        if ((stack.getItem() == Items.EGG)) {
            boolean baby = !state.getValue(BABY);
            if (!level.isClientSide) level.setBlock(pos, state.setValue(BABY, baby), 3);
            return done(level, pos, player, baby ? "Baby." : "Grown-up.");
        }
        if ((stack.getItem() == Items.ROTTEN_FLESH)) {
            if (!level.isClientSide) {
                be.look = (be.look + 1) % LOOKS.length;
                be.sync();
            }
            return done(level, pos, player, "Look: " + LOOKS[(be.look + (level.isClientSide ? 1 : 0)) % LOOKS.length]);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof SkinCorpseBlockEntity be)) return InteractionResult.PASS;
        if (!player.isShiftKeyDown()) {
            if (!level.isClientSide) {
                be.size = (be.size + 1) % 3;
                be.sync();
                player.displayClientMessage(new net.minecraft.network.chat.TextComponent("Size: " + CorpseSize.values()[be.size].label()).withStyle(ChatFormatting.GRAY), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!level.isClientSide) {
            be.setProfile(new Profile(player.getGameProfile()));
            player.displayClientMessage(new net.minecraft.network.chat.TextComponent("Now wearing your skin.").withStyle(ChatFormatting.GRAY), true);
            level.playSound(null, pos, SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.BLOCKS, 1f, 1f);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** A skin from a player head or a name tag with a player's name, or null. */
    public static Profile profileFrom(ItemStack stack) {
        if ((stack.getItem() == Items.PLAYER_HEAD)) return Profile.fromHead(stack);
        if ((stack.getItem() == Items.NAME_TAG) && stack.hasCustomHoverName()) {
            String name = stack.getHoverName().getString().trim();
            if (name.matches("[A-Za-z0-9_]{1,16}")) return Profile.named(name);
        }
        return null;
    }

    private static ItemInteractionResult done(Level level, BlockPos pos, Player player, String msg) {
        if (!level.isClientSide) {
            player.displayClientMessage(new net.minecraft.network.chat.TextComponent(msg).withStyle(ChatFormatting.GRAY), true);
            level.playSound(null, pos, SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.BLOCKS, 1f, 1f);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** The baby version of a Steve or Alex corpse item, for the creative tab. */
    public static ItemStack babyStack(net.minecraft.world.item.Item item) {
        ItemStack s = new ItemStack(item);
        s.getOrCreateTagElement("BlockStateTag").putString("baby", "true");
        s.setHoverName(new net.minecraft.network.chat.TextComponent("Baby ").append(new net.minecraft.network.chat.TranslatableComponent(item.getDescriptionId())).withStyle(st -> st.withItalic(false)));
        return s;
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
