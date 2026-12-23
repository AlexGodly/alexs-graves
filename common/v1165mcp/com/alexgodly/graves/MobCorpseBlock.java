package com.alexgodly.graves;

import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.Hand;
import net.minecraft.util.ActionResultType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.world.World;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockRayTraceResult;

/** A corpse drawn with a real vanilla mob model (skeleton, zombie and friends) in one of the corpse poses. */
public class MobCorpseBlock extends SkinCorpseBlock {
    public static final String[] MOBS = {"skeleton", "stray", "wither_skeleton", "bogged", "zombie", "husk", "drowned", "zombie_villager"};
    public static final String[] MOB_NAMES = {"Skeleton", "Stray", "Wither Skeleton", "Bogged", "Zombie", "Husk", "Drowned", "Zombie Villager"};
    /** Mobs that have babies in vanilla, so they also get a baby version in the creative tab. */
    public static boolean hasBaby(int mob) {
        return mob >= 4;
    }

    public final int mob;

    public MobCorpseBlock(Properties props, int pose, int mob) {
        super(props, pose, false);
        this.mob = mob;
    }

    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, World level, BlockPos pos, PlayerEntity player,
                                              Hand hand, BlockRayTraceResult hit) {
        if ((stack.getItem() == Items.EGG)) {
            boolean baby = !state.getValue(BABY);
            if (!level.isClientSide) {
                level.setBlock(pos, state.setValue(BABY, baby), 3);
                player.displayClientMessage(new net.minecraft.util.text.StringTextComponent(baby ? "Baby." : "Grown-up.").withStyle(TextFormatting.GRAY), true);
                level.playSound(null, pos, SoundEvents.ARMOR_EQUIP_LEATHER, SoundCategory.BLOCKS, 1f, 1f);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    protected ActionResultType useWithoutItem(BlockState state, World level, BlockPos pos, PlayerEntity player, BlockRayTraceResult hit) {
        if (!(level.getBlockEntity(pos) instanceof SkinCorpseBlockEntity be)) return ActionResultType.PASS;
        if (!level.isClientSide) {
            be.size = (be.size + 1) % 3;
            be.sync();
            player.displayClientMessage(new net.minecraft.util.text.StringTextComponent("Size: " + CorpseSize.values()[be.size].label()).withStyle(TextFormatting.GRAY), true);
        }
        return ActionResultType.sidedSuccess(level.isClientSide);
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
