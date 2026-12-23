package com.alexgodly.graves;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.Hand;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.ActionResult;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.BlockItemUseContext;
import net.minecraft.item.ItemUseContext;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import net.minecraft.block.HorizontalBlock;
import net.minecraft.block.SoundType;
import net.minecraft.block.BlockState;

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

    private static CompoundNBT data(ItemStack s) {
        CompoundNBT t = s.getTag();
        return t == null ? new CompoundNBT() : t.copy();
    }

    /** -1 = every theme. */
    public static int theme(ItemStack s) {
        CompoundNBT t = data(s);
        return t.contains("theme") ? t.getInt("theme") : -1;
    }

    private static void edit(ItemStack s, java.util.function.Consumer<CompoundNBT> f) {
        f.accept(s.getOrCreateTag());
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

    private boolean allowed(PlayerEntity p) {
        if (p.abilities.instabuild || GravesConfig.get().randomPlacersInSurvival) return true;
        p.displayClientMessage(new net.minecraft.util.text.StringTextComponent("Random placers only work in creative on this server.").withStyle(TextFormatting.RED), true);
        return false;
    }

    @Override
    public ITextComponent getName(ItemStack stack) {
        int t = theme(stack);
        ITextComponent base = new net.minecraft.util.text.StringTextComponent(label);
        return t < 0 ? base : new net.minecraft.util.text.StringTextComponent(label + " (" + themeName(t) + ")");
    }

    @Override
    public ActionResult<ItemStack> use(World level, PlayerEntity player, Hand hand) {
        ItemStack s = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) return ActionResult.pass(s);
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
            player.displayClientMessage(new net.minecraft.util.text.StringTextComponent("Placing from: ").withStyle(TextFormatting.GRAY)
                    .append(new net.minecraft.util.text.StringTextComponent(themeName(nt)).withStyle(TextFormatting.GOLD)), true);
        }
        return ActionResult.sidedSuccess(s, level.isClientSide);
    }

    @Override
    public ActionResultType useOn(ItemUseContext ctx) {
        PlayerEntity player = ctx.getPlayer();
        if (player == null) return ActionResultType.PASS;
        World level = ctx.getLevel();
        ItemStack stack = ctx.getItemInHand();
        BlockItemUseContext place = new BlockItemUseContext(ctx);
        BlockPos pos = place.getClickedPos();
        if (!place.canPlace()) return ActionResultType.FAIL;
        if (level.isClientSide) return ActionResultType.SUCCESS;
        if (!allowed(player)) return ActionResultType.FAIL;
        if (!(player instanceof ServerPlayerEntity sp)) return ActionResultType.FAIL;

        int theme = theme(stack);
        List<Integer> all = pool(theme);
        if (all.isEmpty()) return ActionResultType.FAIL;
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
        if (state.hasProperty(HorizontalBlock.FACING)) {
            state = state.setValue(HorizontalBlock.FACING, place.getHorizontalDirection().getOpposite());
        }
        if (!level.setBlock(pos, state, 11)) return ActionResultType.FAIL;
        SoundType snd = state.getSoundType();
        level.playSound(null, pos, snd.getPlaceSound(), SoundCategory.BLOCKS, (snd.getVolume() + 1f) / 2f, snd.getPitch() * 0.8f);
        final int fp = placed, ft = total;
        edit(stack, tag -> {
            tag.putInt("placed", fp);
            tag.putInt("total", ft);
        });
        sp.displayClientMessage(new net.minecraft.util.text.StringTextComponent(block.getName().getString()).withStyle(TextFormatting.GOLD)
                .append(fp > 0 ? new net.minecraft.util.text.StringTextComponent("  " + fp + " / " + ft).withStyle(TextFormatting.GRAY) : new net.minecraft.util.text.StringTextComponent("")), true);
        if (!player.abilities.instabuild) stack.shrink(1);
        return ActionResultType.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.World ctx, List<ITextComponent> lines, ITooltipFlag flag) {
        lines.add(new net.minecraft.util.text.StringTextComponent("Places a random " + category + " model").withStyle(TextFormatting.GRAY));
        lines.add(new net.minecraft.util.text.StringTextComponent("Theme: ").withStyle(TextFormatting.DARK_GRAY).append(new net.minecraft.util.text.StringTextComponent(themeName(theme(stack))).withStyle(TextFormatting.GOLD)));
        lines.add(new net.minecraft.util.text.StringTextComponent("Sneak + right-click the air to change the theme").withStyle(TextFormatting.DARK_GRAY));
        CompoundNBT t = data(stack);
        if (t.contains("total") && t.getInt("placed") > 0) {
            lines.add(new net.minecraft.util.text.StringTextComponent(t.getInt("placed") + " / " + t.getInt("total") + " placed this round").withStyle(TextFormatting.DARK_AQUA));
        }
    }
}
