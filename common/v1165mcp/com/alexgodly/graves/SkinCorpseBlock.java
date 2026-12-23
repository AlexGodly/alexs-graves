package com.alexgodly.graves;

import java.util.Optional;

import com.mojang.authlib.properties.PropertyMap;

import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.Direction;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.Hand;
import net.minecraft.util.ActionResultType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import com.alexgodly.graves.Profile;
import net.minecraft.item.BlockItemUseContext;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.HorizontalBlock;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.BlockState;
import net.minecraft.state.StateContainer;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShapes;
import net.minecraft.util.math.shapes.VoxelShape;

/**
 * A corpse drawn with a real player model and any player's skin.
 * PlayerEntity head or name tag: use that player's skin. Sneak with an empty hand: your own skin. Rotten flesh: change the look.
 */
public class SkinCorpseBlock extends HorizontalBlock implements ITileEntityProvider {
    public static final String[] POSES = {"lying", "face_down", "sitting", "hanging", "hanged", "chained", "slumped", "standing"};
    public static final String[] LOOKS = {"Fresh", "Pale", "Rotting", "Bloody", "Burnt", "Frozen", "Drowned", "Skeleton", "Wither skeleton",
            "Prisoner", "Rotting prisoner", "Knight"};
    /** A baby-sized player (big head, small body) instead of a grown-up one. */
    public static final net.minecraft.state.BooleanProperty BABY =
            net.minecraft.state.BooleanProperty.create("baby");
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
    protected void createBlockStateDefinition(StateContainer.Builder<Block, BlockState> builder) {
        builder.add(FACING, BABY);
    }

    @Override
    public BlockState getStateForPlacement(BlockItemUseContext ctx) {
        BlockState st = defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        net.minecraft.nbt.CompoundNBT bs = ctx.getItemInHand().getTagElement("BlockStateTag");
        return bs != null && "true".equals(bs.getString("baby")) ? st.setValue(BABY, true) : st;
    }

    @Override
    public TileEntity newBlockEntity(net.minecraft.world.IBlockReader getter) {
        BlockState state = defaultBlockState();
        return new SkinCorpseBlockEntity(state);
    }

    @Override
    public VoxelShape getShape(BlockState state, IBlockReader level, BlockPos pos, ISelectionContext ctx) {
        return pose <= 1 ? Block.box(0, 0, 0, 16, 5, 16) : pose == 2 || pose == 6 ? Block.box(2, 0, 0, 14, 14, 16) : pose == 7 ? Block.box(3, 0, 3, 13, 16, 13) : VoxelShapes.block();
    }

    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, World level, BlockPos pos, PlayerEntity player,
                                              Hand hand, BlockRayTraceResult hit) {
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

    protected ActionResultType useWithoutItem(BlockState state, World level, BlockPos pos, PlayerEntity player, BlockRayTraceResult hit) {
        if (!(level.getBlockEntity(pos) instanceof SkinCorpseBlockEntity be)) return ActionResultType.PASS;
        if (!player.isShiftKeyDown()) {
            if (!level.isClientSide) {
                be.size = (be.size + 1) % 3;
                be.sync();
                player.displayClientMessage(new net.minecraft.util.text.StringTextComponent("Size: " + CorpseSize.values()[be.size].label()).withStyle(TextFormatting.GRAY), true);
            }
            return ActionResultType.sidedSuccess(level.isClientSide);
        }
        if (!level.isClientSide) {
            be.setProfile(new Profile(player.getGameProfile()));
            player.displayClientMessage(new net.minecraft.util.text.StringTextComponent("Now wearing your skin.").withStyle(TextFormatting.GRAY), true);
            level.playSound(null, pos, SoundEvents.ARMOR_EQUIP_LEATHER, SoundCategory.BLOCKS, 1f, 1f);
        }
        return ActionResultType.sidedSuccess(level.isClientSide);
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

    private static ItemInteractionResult done(World level, BlockPos pos, PlayerEntity player, String msg) {
        if (!level.isClientSide) {
            player.displayClientMessage(new net.minecraft.util.text.StringTextComponent(msg).withStyle(TextFormatting.GRAY), true);
            level.playSound(null, pos, SoundEvents.ARMOR_EQUIP_LEATHER, SoundCategory.BLOCKS, 1f, 1f);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** The baby version of a Steve or Alex corpse item, for the creative tab. */
    public static ItemStack babyStack(net.minecraft.item.Item item) {
        ItemStack s = new ItemStack(item);
        s.getOrCreateTagElement("BlockStateTag").putString("baby", "true");
        s.setHoverName(new net.minecraft.util.text.StringTextComponent("Baby ").append(new net.minecraft.util.text.TranslationTextComponent(item.getDescriptionId())).withStyle(st -> st.withItalic(false)));
        return s;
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
