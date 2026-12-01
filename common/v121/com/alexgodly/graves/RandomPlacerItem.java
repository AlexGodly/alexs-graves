package com.alexgodly.graves;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Places a random model from a group (all grave styles, later corpses, coffins...).
 * Sneak + right-click in the air picks which theme it draws from.
 * With no-repeat on, it goes through every model once before starting a new round.
 */
public class RandomPlacerItem extends Item {
    private final String category;
    private final String label;
    private final Supplier<List<Supplier<Block>>> blocks;
    private final int[] themes;
    private final int[] gore;

    public RandomPlacerItem(Properties props, String category, String label, Supplier<List<Supplier<Block>>> blocks, int[] themes, int[] gore) {
        super(props);
        this.category = category;
        this.label = label;
        this.blocks = blocks;
        this.themes = themes;
        this.gore = gore;
    }

    private static CompoundTag data(ItemStack s) {
        CustomData d = s.get(DataComponents.CUSTOM_DATA);
        return d == null ? new CompoundTag() : d.copyTag();
    }

    /** -1 = every theme. */
    public static int theme(ItemStack s) {
        CompoundTag t = data(s);
        return t.contains("theme") ? t.getInt("theme") : -1;
    }

    private static void edit(ItemStack s, java.util.function.Consumer<CompoundTag> f) {
        CustomData.update(DataComponents.CUSTOM_DATA, s, f);
    }

    private static String themeName(int t) {
        if (t < 0) return "All";
        String n = GraveStyles.THEMES[t];
        return n.equals("aether") ? "Sky" : Character.toUpperCase(n.charAt(0)) + n.substring(1);
    }

    private List<Integer> pool(int theme) {
        List<Integer> out = new ArrayList<>();
        int n = blocks.get().size();
        for (int i = 0; i < n; i++) {
            if (theme >= 0 && themes[i] != theme) continue;
            if (gore[i] > GravesConfig.get().goreLevel) continue;
            if (category.equals("grave") && GravesConfig.get().disabledStyles.contains(GraveStyles.KEYS[i])) continue;
            out.add(i);
        }
        return out;
    }

    private boolean allowed(Player p) {
        if (p.getAbilities().instabuild || GravesConfig.get().randomPlacersInSurvival) return true;
        p.displayClientMessage(Component.literal("Random placers only work in creative on this server.").withStyle(ChatFormatting.RED), true);
        return false;
    }

    @Override
    public Component getName(ItemStack stack) {
        int t = theme(stack);
        Component base = Component.literal(label);
        return t < 0 ? base : Component.literal(label + " (" + themeName(t) + ")");
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack s = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) return InteractionResultHolder.pass(s);
        if (!level.isClientSide) {
            int t = theme(s);
            int next = t;
            for (int k = 0; k < GraveStyles.THEMES.length + 1; k++) {
                next = next + 1 >= GraveStyles.THEMES.length ? -1 : next + 1;
                if (next < 0 || !pool(next).isEmpty()) break;
            }
            final int nt = next;
            edit(s, tag -> {
                if (nt < 0) tag.remove("theme"); else tag.putInt("theme", nt);
                tag.remove("placed");
                tag.remove("total");
            });
            player.displayClientMessage(Component.literal("Placing from: ").withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(themeName(nt)).withStyle(ChatFormatting.GOLD)), true);
        }
        return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Player player = ctx.getPlayer();
        if (player == null) return InteractionResult.PASS;
        Level level = ctx.getLevel();
        ItemStack stack = ctx.getItemInHand();
        BlockPlaceContext place = new BlockPlaceContext(ctx);
        BlockPos pos = place.getClickedPos();
        if (!place.canPlace()) return InteractionResult.FAIL;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!allowed(player)) return InteractionResult.FAIL;
        if (!(player instanceof ServerPlayer sp)) return InteractionResult.FAIL;

        int theme = theme(stack);
        List<Integer> all = pool(theme);
        if (all.isEmpty()) return InteractionResult.FAIL;
        int pick;
        int placed, total = all.size();
        if (GravesConfig.get().randomPlacersNoRepeat) {
            GraveData data = GraveData.get(sp.server);
            String key = sp.getUUID() + "|" + category + "|" + theme;
            List<Integer> bag = data.bags.computeIfAbsent(key, k -> new ArrayList<>());
            bag.retainAll(all);
            if (bag.isEmpty()) {
                bag.addAll(all);
                Collections.shuffle(bag, new java.util.Random(level.random.nextLong()));
            }
            pick = bag.remove(0);
            placed = total - bag.size();
            data.setDirty();
        } else {
            pick = all.get(level.random.nextInt(all.size()));
            placed = 0;
        }
        Block block = blocks.get().get(pick).get();
        BlockState state = block.defaultBlockState();
        if (state.hasProperty(HorizontalDirectionalBlock.FACING)) {
            state = state.setValue(HorizontalDirectionalBlock.FACING, place.getHorizontalDirection().getOpposite());
        }
        if (!level.setBlock(pos, state, 11)) return InteractionResult.FAIL;
        SoundType snd = state.getSoundType();
        level.playSound(null, pos, snd.getPlaceSound(), SoundSource.BLOCKS, (snd.getVolume() + 1f) / 2f, snd.getPitch() * 0.8f);
        final int fp = placed, ft = total;
        edit(stack, tag -> {
            tag.putInt("placed", fp);
            tag.putInt("total", ft);
        });
        sp.displayClientMessage(Component.literal(block.getName().getString()).withStyle(ChatFormatting.GOLD)
                .append(fp > 0 ? Component.literal("  " + fp + " / " + ft).withStyle(ChatFormatting.GRAY) : Component.empty()), true);
        if (!player.getAbilities().instabuild) stack.shrink(1);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.literal("Places a random " + category + " model").withStyle(ChatFormatting.GRAY));
        lines.add(Component.literal("Theme: ").withStyle(ChatFormatting.DARK_GRAY).append(Component.literal(themeName(theme(stack))).withStyle(ChatFormatting.GOLD)));
        lines.add(Component.literal("Sneak + right-click the air to change the theme").withStyle(ChatFormatting.DARK_GRAY));
        CompoundTag t = data(stack);
        if (t.contains("total") && t.getInt("placed") > 0) {
            lines.add(Component.literal(t.getInt("placed") + " / " + t.getInt("total") + " placed this round").withStyle(ChatFormatting.DARK_AQUA));
        }
    }
}
