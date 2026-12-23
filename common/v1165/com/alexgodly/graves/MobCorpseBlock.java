package com.alexgodly.graves;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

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

    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if ((stack.getItem() == Items.EGG)) {
            boolean baby = !state.getValue(BABY);
            if (!level.isClientSide) {
                level.setBlock(pos, state.setValue(BABY, baby), 3);
                player.displayClientMessage(new net.minecraft.network.chat.TextComponent(baby ? "Baby." : "Grown-up.").withStyle(ChatFormatting.GRAY), true);
                level.playSound(null, pos, SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.BLOCKS, 1f, 1f);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof SkinCorpseBlockEntity be)) return InteractionResult.PASS;
        if (!level.isClientSide) {
            be.size = (be.size + 1) % 3;
            be.sync();
            player.displayClientMessage(new net.minecraft.network.chat.TextComponent("Size: " + CorpseSize.values()[be.size].label()).withStyle(ChatFormatting.GRAY), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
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
