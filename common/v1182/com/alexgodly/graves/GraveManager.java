package com.alexgodly.graves;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import com.alexgodly.graves.Profile;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Making, opening, sharing and expiring graves. */
public final class GraveManager {
    public enum Mode { OWNER, ANYONE, LOOT, ADMIN }

    private GraveManager() {}

    public static long now(MinecraftServer server) {
        return server.overworld().getGameTime();
    }

    // ------------------------------------------------------------------ death

    /** Called from the player's death, right before vanilla would drop the inventory. */
    public static void onDeath(ServerPlayer p) {
        GravesConfig cfg = GravesConfig.get();
        ServerLevel level = p.getLevel();
        if (!cfg.enabled || level.getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY) || p.isSpectator()) return;
        if (cfg.disabledDimensions.contains(level.dimension().location().toString())) return;
        boolean inVoid = p.getY() < level.getMinBuildHeight()
                || (p.getLastDamageSource() != null && p.getLastDamageSource() == net.minecraft.world.damagesource.DamageSource.OUT_OF_WORLD);
        boolean inLava = p.isInLava() || p.isOnFire() && p.getLastDamageSource() != null
                && (p.getLastDamageSource() == net.minecraft.world.damagesource.DamageSource.LAVA
                || p.getLastDamageSource() == net.minecraft.world.damagesource.DamageSource.IN_FIRE
                || p.getLastDamageSource() == net.minecraft.world.damagesource.DamageSource.ON_FIRE);
        if ((inVoid || inLava) && cfg.loseItemsInLavaOrVoid) return;
        MinecraftServer server = level.getServer();
        GraveData data = GraveData.get(server);

        GraveRecord g = new GraveRecord();
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.isEmpty()) continue;
            if (EnchantmentHelper.hasVanishingCurse(s)) {
                inv.setItem(i, ItemStack.EMPTY); // curse of vanishing
                continue;
            }
            if (cfg.itemsNeverInGraves.contains(net.minecraft.core.Registry.ITEM.getKey(s.getItem()).toString())) continue;
            g.items.add(new GraveRecord.Entry("inv:" + i, s.copy()));
            inv.setItem(i, ItemStack.EMPTY);
        }
        Compat.collect(p, g);

        g.xpLevel = p.experienceLevel;
        g.xpProgress = p.experienceProgress;
        g.xpTotal = totalXp(p);
        g.xpVanilla = Math.min(p.experienceLevel * 7, 100);
        if (g.items.isEmpty() && g.xpTotal <= 0) return;
        // vanilla must not drop the XP again
        p.experienceLevel = 0;
        p.experienceProgress = 0;
        p.totalExperience = 0;

        long now = now(server);
        g.id = data.nextId++;
        g.owner = p.getUUID();
        g.ownerName = p.getGameProfile().getName();
        g.dimension = level.dimension().location().toString();
        g.created = now;
        g.protectedUntil = cfg.protectionMinutes > 0 ? now + cfg.protectionMinutes * 1200L : 0;
        g.expiresAt = cfg.expireMinutes > 0 ? now + cfg.expireMinutes * 1200L : 0;
        g.deathMessage = p.getCombatTracker().getDeathMessage().getString();
        g.style = StylePicker.pick(level, data.styles.getOrDefault(p.getUUID(), 0));
        g.pos = placeFor(p, level, inVoid, inLava);

        g.marker = Math.max(0, Math.min(2, cfg.deathMarker));
        g.buried = g.marker == 1 ? cfg.buryCorpseOnly : g.marker == 2 && cfg.buryCorpseWithGrave;
        g.profile = new Profile(p.getGameProfile());
        placeMarkers(level, g, g.pos, p.getDirection().getOpposite());
        data.graves.put(g.id, g);
        enforceLimit(server, data, p.getUUID());
        data.trimHistory(p.getUUID());
        data.setDirty();
        level.playSound(null, g.pos, SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 0.6f, 0.6f);

        if (cfg.deathMessage) {
            p.sendMessage(prefix().append(gray(g.marker == 1 ? "Your items are safe with your body at " : "Your items are safe in a grave at "))
                    .append(coords(g)).append(gray(" (" + dimName(g.dimension) + "). "))
                    .append(button("My graves", "/graves list", "Show your graves", ChatFormatting.AQUA)), net.minecraft.Util.NIL_UUID);
        }
    }

    private static int totalXp(ServerPlayer p) {
        int lvl = p.experienceLevel, total = 0;
        for (int i = 0; i < lvl; i++) total += xpForLevel(i);
        return total + Math.round(p.experienceProgress * xpForLevel(lvl));
    }

    private static int xpForLevel(int level) {
        if (level >= 30) return 112 + (level - 30) * 9;
        if (level >= 15) return 37 + (level - 15) * 5;
        return 7 + level * 2;
    }

    /** Last safe ground each player stood on (dimension + position), for the nearest-safe-spot setting and void deaths. */
    private static final Map<UUID, Map.Entry<String, BlockPos>> LAST_SAFE = new java.util.concurrent.ConcurrentHashMap<>();

    /** Remember where each player last stood on safe ground. */
    public static void trackSafeGround(MinecraftServer server) {
        if (server.getTickCount() % 10 != 0) return;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.isOnGround() && !p.isInLava() && !p.isSpectator() && p.getY() >= p.level.getMinBuildHeight()) {
                LAST_SAFE.put(p.getUUID(), Map.entry(p.level.dimension().location().toString(), p.blockPosition()));
            }
        }
    }

    private static BlockPos placeFor(ServerPlayer p, ServerLevel level, boolean inVoid, boolean inLava) {
        GravesConfig cfg = GravesConfig.get();
        Map.Entry<String, BlockPos> safe = LAST_SAFE.get(p.getUUID());
        boolean safeHere = safe != null && safe.getKey().equals(level.dimension().location().toString());
        if ((inVoid || inLava) && cfg.nearestSafeSpot && safeHere) {
            return findSpot(level, safe.getValue());
        }
        if (inVoid) {
            int y = safeHere ? safe.getValue().getY() : level.getMinBuildHeight() + 1;
            BlockPos pos = new BlockPos(p.getBlockX(), Math.max(level.getMinBuildHeight() + 1, Math.min(level.getMaxBuildHeight() - 2, y)), p.getBlockZ());
            support(level, pos);
            return pos;
        }
        if (inLava) {
            BlockPos pos = p.blockPosition();
            pos = new BlockPos(pos.getX(), Math.max(level.getMinBuildHeight() + 1, Math.min(level.getMaxBuildHeight() - 2, pos.getY())), pos.getZ());
            BlockState here = level.getBlockState(pos);
            if (!(here.isAir() || here.getMaterial().isReplaceable())) pos = findSpot(level, pos);
            support(level, pos);
            return pos;
        }
        return findSpot(level, p.blockPosition());
    }

    /**
     * Put the grave and/or corpse of g at pos. The grave faces "facing"; a corpse next to a grave lies away from it,
     * so the two never overlap.
     */
    static void placeMarkers(ServerLevel level, GraveRecord g, BlockPos pos, net.minecraft.core.Direction facing) {
        g.pos = pos;
        g.corpsePos = null;
        if (g.marker == 1) {
            placeCorpse(level, g, pos, corpseDirection(level, pos, facing));
            return;
        }
        BlockState state = Graves.GRAVE_BLOCK.get().defaultBlockState()
                .setValue(GraveBlock.FACING, facing)
                .setValue(GraveBlock.STYLE, g.style);
        level.setBlock(pos, state, 3);
        fill(level, pos, g);
        if (g.marker == 2) {
            for (net.minecraft.core.Direction d : new net.minecraft.core.Direction[] {facing, facing.getClockWise(), facing.getCounterClockWise(), facing.getOpposite()}) {
                BlockPos at = pos.relative(d);
                if (corpseFits(level, at, d)) {
                    placeCorpse(level, g, at, d);
                    g.corpsePos = at;
                    break;
                }
            }
        }
    }

    private static void placeCorpse(ServerLevel level, GraveRecord g, BlockPos at, net.minecraft.core.Direction d) {
        BlockState body = Graves.CORPSE_GRAVE_BLOCK.get().defaultBlockState()
                .setValue(GraveBlock.FACING, d)
                .setValue(CorpseGraveBlock.BURIED, g.buried);
        level.setBlock(at, body, 3);
        fill(level, at, g);
        // a corpse next to a grave leaves the name labels to the grave
        if (g.marker == 2 && level.getBlockEntity(at) instanceof GraveBlockEntity be) {
            be.corpse = true;
            be.sync();
        }
    }

    private static void fill(ServerLevel level, BlockPos at, GraveRecord g) {
        if (level.getBlockEntity(at) instanceof GraveBlockEntity be) {
            be.graveId = g.id;
            be.owner = g.owner;
            be.ownerName = g.ownerName;
            be.profile = g.profile;
            be.corpse = false;
            be.corpseSize = Math.max(0, Math.min(2, GravesConfig.get().corpseSize));
            be.protectedUntil = g.closed ? Long.MAX_VALUE : g.protectedUntil;
            be.sync();
        }
    }

    /** Room for a corpse at "at", lying toward d: free and on solid ground, and nothing solid where its legs go. */
    private static boolean corpseFits(ServerLevel level, BlockPos at, net.minecraft.core.Direction d) {
        BlockState here = level.getBlockState(at);
        if (!(here.isAir() || here.getMaterial().isReplaceable()) || !level.getFluidState(at).isEmpty()) return false;
        if (!level.getBlockState(at.below()).isFaceSturdy(level, at.below(), net.minecraft.core.Direction.UP)) return false;
        BlockPos legs = at.relative(d);
        return !level.getBlockState(legs).isCollisionShapeFullBlock(level, legs);
    }

    /** Which way a corpse on its own lies: the way it faces if its legs have room, otherwise the first side that does. */
    private static net.minecraft.core.Direction corpseDirection(ServerLevel level, BlockPos pos, net.minecraft.core.Direction facing) {
        for (net.minecraft.core.Direction d : new net.minecraft.core.Direction[] {facing, facing.getClockWise(), facing.getCounterClockWise(), facing.getOpposite()}) {
            BlockPos legs = pos.relative(d);
            if (!level.getBlockState(legs).isCollisionShapeFullBlock(level, legs)) return d;
        }
        return facing;
    }

    /** Put a block under the grave when it would sit in lava or over nothing. */
    private static void support(ServerLevel level, BlockPos pos) {
        BlockPos below = pos.below();
        BlockState b = level.getBlockState(below);
        if (b.isAir() || b.getMaterial().isReplaceable() || level.getFluidState(below).is(net.minecraft.tags.FluidTags.LAVA)) {
            ResourceLocation id = ResourceLocation.tryParse(GravesConfig.get().supportBlock);
            net.minecraft.world.level.block.Block block = id == null ? null : net.minecraft.core.Registry.BLOCK.getOptional(id).orElse(null);
            if (block == null || block == net.minecraft.world.level.block.Blocks.AIR) block = net.minecraft.world.level.block.Blocks.COBBLESTONE;
            level.setBlock(below, block.defaultBlockState(), 3);
        }
    }

    /** A free spot near the death position that is not in the void, in lava or in the air. */
    static BlockPos findSpot(ServerLevel level, BlockPos start) {
        int min = level.getMinBuildHeight() + 1, max = level.getMaxBuildHeight() - 2;
        BlockPos.MutableBlockPos pos = start.mutable();
        pos.setY(Math.max(min, Math.min(max, pos.getY())));
        for (int i = 0; i < 128 && pos.getY() < max && level.getFluidState(pos).is(net.minecraft.tags.FluidTags.LAVA); i++) pos.move(0, 1, 0);
        if (GravesConfig.get().placeOnGround) {
            for (int i = 0; i < 128 && pos.getY() > min; i++) {
                BlockPos below = pos.below();
                BlockState b = level.getBlockState(below);
                if (!(b.isAir() || (b.getMaterial().isReplaceable() && !level.getFluidState(below).is(net.minecraft.tags.FluidTags.LAVA)))) break;
                pos.move(0, -1, 0);
            }
        }
        for (int i = 0; i < 64 && pos.getY() < max; i++) {
            BlockState s = level.getBlockState(pos);
            if (s.isAir() || s.getMaterial().isReplaceable()) return pos.immutable();
            pos.move(0, 1, 0);
        }
        return pos.immutable();
    }

    private static void enforceLimit(MinecraftServer server, GraveData data, UUID owner) {
        int max = GravesConfig.get().maxGravesPerPlayer;
        if (max <= 0) return;
        List<GraveRecord> mine = new ArrayList<>();
        for (GraveRecord g : data.of(owner)) if (g.isActive()) mine.add(g);
        for (int i = 0; i < mine.size() - max; i++) expire(server, mine.get(i), true);
    }

    // ------------------------------------------------------------------ using a grave

    public static void use(ServerPlayer p, GraveBlockEntity be) {
        MinecraftServer server = p.getServer();
        GraveData data = GraveData.get(server);
        GraveRecord g = data.graves.get(be.graveId);
        if (g == null || !g.isActive()) {
            p.level.removeBlock(be.getBlockPos(), false);
            p.sendMessage(prefix().append(gray("This grave was already emptied.")), net.minecraft.Util.NIL_UUID);
            return;
        }
        UUID me = p.getUUID();
        boolean owner = me.equals(g.owner);
        if (p.isShiftKeyDown() && (owner || p.hasPermissions(2) || accessMode(p, g) != null)) {
            com.alexgodly.graves.net.ServerNet.sendView(p, g);
        } else if (owner) {
            claim(server, g, p, Mode.OWNER);
        } else if (g.loot.contains(me)) {
            claim(server, g, p, Mode.LOOT);
        } else if (g.carry.contains(me) || g.carryAll && g.isProtected(now(server))) {
            carry(server, g, p);
        } else if (!g.isProtected(now(server))) {
            claim(server, g, p, Mode.ANYONE);
        } else {
            long mins = (g.protectedUntil - now(server)) / 1200 + 1;
            p.sendMessage(prefix().append(gray("This is " + g.ownerName + "'s grave. " + (g.closed ? "They closed it to everyone else. "
                    : "It is protected for about " + mins + " more min. ")))
                    .append(button("Ask for access", "/graves ask " + g.id, "Ask " + g.ownerName + " to let you carry or collect it", ChatFormatting.AQUA)), net.minecraft.Util.NIL_UUID);
            p.level.playSound(null, be.getBlockPos(), SoundEvents.CHEST_LOCKED, SoundSource.BLOCKS, 0.7f, 1f);
        }
    }

    /** Give everything in grave g to player p. */
    public static void claim(MinecraftServer server, GraveRecord g, ServerPlayer p, Mode mode) {
        GravesConfig cfg = GravesConfig.get();
        Inventory inv = p.getInventory();
        List<ItemStack> overflow = new ArrayList<>();
        for (GraveRecord.Entry e : g.items) {
            ItemStack s = e.stack().copy();
            if (e.slot().startsWith("inv:")) {
                int slot = Integer.parseInt(e.slot().substring(4));
                if (slot < inv.getContainerSize() && inv.getItem(slot).isEmpty()) {
                    inv.setItem(slot, s);
                    continue;
                }
            } else if (Compat.restore(p, e.slot(), s)) {
                continue;
            }
            overflow.add(s);
        }
        for (ItemStack s : overflow) {
            if (!inv.add(s) && !s.isEmpty()) p.drop(s, false);
        }
        int xp = cfg.exactXp ? g.xpTotal : g.xpVanilla;
        GraveData data = GraveData.get(server);
        if (mode == Mode.LOOT) {
            if (xp > 0 && g.owner != null) data.owedXp.merge(g.owner, xp, Integer::sum);
        } else if (xp > 0) {
            p.giveExperiencePoints(xp);
        }
        g.items.clear();
        g.state = switch (mode) {
            case OWNER -> GraveRecord.State.CLAIMED;
            case ANYONE -> GraveRecord.State.TAKEN;
            case LOOT -> GraveRecord.State.COLLECTED;
            case ADMIN -> GraveRecord.State.RESTORED;
        };
        removeBlock(server, g);
        data.setDirty();
        p.level.playSound(null, p.blockPosition(), SoundEvents.CHEST_OPEN, SoundSource.PLAYERS, 0.8f, 0.8f);
        if (mode == Mode.OWNER || mode == Mode.ADMIN) {
            p.sendMessage(prefix().append(new net.minecraft.network.chat.TextComponent("You got your items back.").withStyle(ChatFormatting.GREEN)), net.minecraft.Util.NIL_UUID);
        } else {
            p.sendMessage(prefix().append(new net.minecraft.network.chat.TextComponent(mode == Mode.LOOT
                    ? "You collected " + g.ownerName + "'s items. Remember to give them back!"
                    : "You collected " + g.ownerName + "'s grave.").withStyle(ChatFormatting.GREEN)), net.minecraft.Util.NIL_UUID);
            tell(server, g.owner, prefix().append(new net.minecraft.network.chat.TextComponent(p.getGameProfile().getName()
                    + (mode == Mode.LOOT ? " collected your grave for you. You get the XP back automatically." : " collected your grave.")).withStyle(ChatFormatting.YELLOW)));
            payOwedXp(server);
        }
    }

    /** A friend with carry access picks the grave up as a sealed item. */
    public static void carry(MinecraftServer server, GraveRecord g, ServerPlayer friend) {
        ItemStack sealed = SealedGraveItem.create(g);
        if (!friend.getInventory().add(sealed)) friend.drop(sealed, false);
        g.state = GraveRecord.State.CARRIED;
        removeBlock(server, g);
        GraveData.get(server).setDirty();
        friend.sendMessage(prefix().append(new net.minecraft.network.chat.TextComponent("You picked up " + g.ownerName + "'s " + (g.marker == 1 ? "corpse" : "grave")
                + ". Give it to them (only they can open it), or place it down anywhere.").withStyle(ChatFormatting.GREEN)), net.minecraft.Util.NIL_UUID);
        tell(server, g.owner, prefix().append(new net.minecraft.network.chat.TextComponent(friend.getGameProfile().getName() + " is carrying your grave to you.").withStyle(ChatFormatting.YELLOW)));
    }

    /** Owner right-clicks a sealed grave. Returns true when the item should be used up. */
    public static boolean openSealed(ServerPlayer p, int id, UUID owner) {
        GraveData data = GraveData.get(p.getServer());
        GraveRecord g = data.graves.get(id);
        if (owner != null && !owner.equals(p.getUUID())) {
            p.sendMessage(prefix().append(new net.minecraft.network.chat.TextComponent("Only " + (g != null ? g.ownerName : "its owner") + " can open this grave.").withStyle(ChatFormatting.RED)), net.minecraft.Util.NIL_UUID);
            return false;
        }
        if (g == null || g.state != GraveRecord.State.CARRIED) {
            p.sendMessage(prefix().append(new net.minecraft.network.chat.TextComponent("This grave no longer exists.").withStyle(ChatFormatting.RED)), net.minecraft.Util.NIL_UUID);
            return true;
        }
        claim(p.getServer(), g, p, Mode.OWNER);
        return true;
    }

    /** Someone places a carried grave or corpse at pos. Returns true when the item should be used up. */
    public static boolean placeCarried(ServerPlayer p, int id, BlockPos pos, net.minecraft.core.Direction facing) {
        MinecraftServer server = p.getServer();
        GraveData data = GraveData.get(server);
        GraveRecord g = data.graves.get(id);
        if (g == null || g.state != GraveRecord.State.CARRIED) {
            p.sendMessage(prefix().append(new net.minecraft.network.chat.TextComponent("This grave no longer exists.").withStyle(ChatFormatting.RED)), net.minecraft.Util.NIL_UUID);
            return true;
        }
        ServerLevel level = p.getLevel();
        BlockState here = level.getBlockState(pos);
        if (!(here.isAir() || here.getMaterial().isReplaceable())) return false;
        g.dimension = level.dimension().location().toString();
        g.state = GraveRecord.State.WAITING;
        placeMarkers(level, g, pos, facing);
        data.setDirty();
        level.playSound(null, pos, SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 0.6f, 0.6f);
        if (!p.getUUID().equals(g.owner)) {
            tell(server, g.owner, prefix().append(new net.minecraft.network.chat.TextComponent(p.getGameProfile().getName() + " put your " + (g.marker == 1 ? "corpse" : "grave") + " down at ").withStyle(ChatFormatting.YELLOW))
                    .append(coords(g)).append(gray(" (" + dimName(g.dimension) + ").")));
        }
        return true;
    }

    /** Owner switches whether anyone can open the grave: open now, or closed until they open it again. */
    public static void toggleOpen(MinecraftServer server, GraveRecord g) {
        if (!g.isProtected(now(server))) {
            g.closed = true;
            syncBlocks(server, g);
            GraveData.get(server).setDirty();
        } else {
            openToAll(server, g);
        }
    }

    /** Owner switches whether anyone may pick the grave up and carry it. */
    public static void toggleCarryAll(MinecraftServer server, GraveRecord g) {
        g.carryAll = !g.carryAll;
        GraveData.get(server).setDirty();
    }

    /** Owner answers a request: 0 = deny, 1 = let carry, 2 = let collect. */
    public static void answer(MinecraftServer server, GraveRecord g, UUID who, int how) {
        String name = g.requests.remove(who);
        if (name == null) name = "";
        if (how == 1) g.carry.add(who);
        if (how == 2) g.loot.add(who);
        GraveData.get(server).setDirty();
        tell(server, who, prefix().append(new net.minecraft.network.chat.TextComponent(how == 0 ? "Your request for grave #" + g.id + " was denied."
                : how == 1 ? "You can now pick up grave #" + g.id + " and carry it to " + g.ownerName + "."
                : "You can now collect the items from grave #" + g.id + ".").withStyle(how == 0 ? ChatFormatting.RED : ChatFormatting.GREEN)));
    }

    /** How player p may open grave g right now, or null when they may not. */
    public static Mode accessMode(ServerPlayer p, GraveRecord g) {
        if (!g.isActive()) return null;
        UUID me = p.getUUID();
        if (me.equals(g.owner)) return Mode.OWNER;
        if (g.loot.contains(me)) return Mode.LOOT;
        if (!g.isProtected(now(p.getServer())) && !g.carry.contains(me)) return Mode.ANYONE;
        return null;
    }

    /** Close enough to take things out of the grave (same dimension, within 8 blocks). */
    public static boolean near(ServerPlayer p, GraveRecord g) {
        return p.level.dimension().location().toString().equals(g.dimension)
                && p.blockPosition().distSqr(g.pos) <= 64;
    }

    /** Take a single stack out of a grave. The grave closes when it is empty. */
    public static void takeOne(MinecraftServer server, GraveRecord g, ServerPlayer p, int index, Mode mode) {
        if (index < 0 || index >= g.items.size()) return;
        GraveRecord.Entry e = g.items.remove(index);
        ItemStack s = e.stack().copy();
        boolean placed = false;
        if (mode == Mode.OWNER && e.slot().startsWith("inv:")) {
            int slot = Integer.parseInt(e.slot().substring(4));
            Inventory inv = p.getInventory();
            if (slot < inv.getContainerSize() && inv.getItem(slot).isEmpty()) {
                inv.setItem(slot, s);
                placed = true;
            }
        } else if (mode == Mode.OWNER) {
            placed = Compat.restore(p, e.slot(), s);
        }
        if (!placed && !p.getInventory().add(s) && !s.isEmpty()) p.drop(s, false);
        GraveData.get(server).setDirty();
        p.level.playSound(null, p.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.4f, 1.2f);
        if (g.items.isEmpty()) claim(server, g, p, mode);
    }

    public static boolean canTeleport(ServerPlayer p, GraveRecord g) {
        return p.hasPermissions(2) || (GravesConfig.get().playersCanTeleport && p.getUUID().equals(g.owner));
    }

    public static void teleport(ServerPlayer p, GraveRecord g) {
        ServerLevel level = level(p.getServer(), g.dimension);
        if (level == null) return;
        p.teleportTo(level, g.pos.getX() + 0.5, g.pos.getY() + 1, g.pos.getZ() + 0.5, p.getYRot(), p.getXRot());
    }

    public static void openToAll(MinecraftServer server, GraveRecord g) {
        g.protectedUntil = 0;
        g.closed = false;
        syncBlocks(server, g);
        GraveData.get(server).setDirty();
    }

    /** Send the protection state to the grave and corpse blocks. */
    static void syncBlocks(MinecraftServer server, GraveRecord g) {
        ServerLevel level = level(server, g.dimension);
        if (level == null) return;
        for (BlockPos at : new BlockPos[] {g.pos, g.corpsePos}) {
            if (at != null && level.isLoaded(at) && level.getBlockEntity(at) instanceof GraveBlockEntity be && be.graveId == g.id) {
                be.protectedUntil = g.closed ? Long.MAX_VALUE : g.protectedUntil;
                be.sync();
            }
        }
    }

    // ------------------------------------------------------------------ timers

    public static void tick(MinecraftServer server) {
        trackSafeGround(server);
        CoffinSleep.tick(server);
        if (server.getTickCount() % 20 != 0) return;
        GraveData data = GraveData.get(server);
        long now = now(server);
        for (GraveRecord g : new ArrayList<>(data.graves.values())) {
            if (g.isActive() && g.expiresAt > 0 && now >= g.expiresAt) expire(server, g, GravesConfig.get().dropItemsOnExpire);
        }
        if (!data.owedXp.isEmpty()) payOwedXp(server);
    }

    static void payOwedXp(MinecraftServer server) {
        GraveData data = GraveData.get(server);
        Iterator<Map.Entry<UUID, Integer>> it = data.owedXp.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Integer> e = it.next();
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            if (p == null || !p.isAlive()) continue;
            p.giveExperiencePoints(e.getValue());
            p.sendMessage(prefix().append(new net.minecraft.network.chat.TextComponent("You got the XP from your grave back.").withStyle(ChatFormatting.GREEN)), net.minecraft.Util.NIL_UUID);
            it.remove();
            data.setDirty();
        }
    }

    public static void expire(MinecraftServer server, GraveRecord g, boolean dropItems) {
        ServerLevel level = level(server, g.dimension);
        if (dropItems && level != null && level.isLoaded(g.pos)) {
            Vec3 c = Vec3.atCenterOf(g.pos);
            for (GraveRecord.Entry e : g.items) {
                ItemEntity ie = new ItemEntity(level, c.x, c.y, c.z, e.stack().copy());
                level.addFreshEntity(ie);
            }
            if (g.xpVanilla > 0) ExperienceOrb.award(level, c, g.xpVanilla);
        }
        g.items.clear();
        g.state = GraveRecord.State.EXPIRED;
        removeBlock(server, g);
        GraveData.get(server).setDirty();
        tell(server, g.owner, prefix().append(new net.minecraft.network.chat.TextComponent("Your grave at " + g.pos.getX() + " " + g.pos.getY() + " " + g.pos.getZ() + " expired.").withStyle(ChatFormatting.YELLOW)));
    }

    public static void removeBlock(MinecraftServer server, GraveRecord g) {
        ServerLevel level = level(server, g.dimension);
        if (level == null) return;
        for (BlockPos at : new BlockPos[] {g.pos, g.corpsePos}) {
            if (at != null && level.isLoaded(at) && level.getBlockEntity(at) instanceof GraveBlockEntity be && be.graveId == g.id) {
                level.removeBlock(at, false);
            }
        }
    }

    // ------------------------------------------------------------------ chat helpers

    public static void view(ServerPlayer p, GraveRecord g) {
        p.sendMessage(prefix().append(new net.minecraft.network.chat.TextComponent("Grave #" + g.id + " of " + g.ownerName).withStyle(ChatFormatting.GOLD))
                .append(gray(" • " + g.stackCount() + " stacks • " + g.xpLevel + " levels")), net.minecraft.Util.NIL_UUID);
        if (!g.deathMessage.isEmpty()) p.sendMessage(new net.minecraft.network.chat.TextComponent("  " + g.deathMessage).withStyle(ChatFormatting.DARK_GRAY), net.minecraft.Util.NIL_UUID);
        for (GraveRecord.Entry e : g.items) {
            ItemStack s = e.stack();
            p.sendMessage(new net.minecraft.network.chat.TextComponent("  " + s.getCount() + "× ").withStyle(ChatFormatting.GRAY)
                    .append(s.getHoverName().copy().withStyle(st -> st.withColor(ChatFormatting.WHITE)
                            .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_ITEM, new HoverEvent.ItemStackInfo(s))))), net.minecraft.Util.NIL_UUID);
        }
    }

    public static ServerLevel level(MinecraftServer server, String dim) {
        ResourceLocation id = ResourceLocation.tryParse(dim);
        return id == null ? null : server.getLevel(ResourceKey.create(net.minecraft.core.Registry.DIMENSION_REGISTRY, id));
    }

    public static void tell(MinecraftServer server, UUID who, Component msg) {
        if (who == null) return;
        ServerPlayer p = server.getPlayerList().getPlayer(who);
        if (p != null) p.sendMessage(msg, net.minecraft.Util.NIL_UUID);
    }

    public static MutableComponent prefix() {
        return new net.minecraft.network.chat.TextComponent("☠ ").withStyle(ChatFormatting.DARK_GRAY)
                .append(new net.minecraft.network.chat.TextComponent("Graves").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                .append(new net.minecraft.network.chat.TextComponent(" » ").withStyle(ChatFormatting.DARK_GRAY));
    }

    public static MutableComponent gray(String s) {
        return new net.minecraft.network.chat.TextComponent(s).withStyle(ChatFormatting.GRAY);
    }

    public static MutableComponent button(String label, String command, String hover, ChatFormatting color) {
        return new net.minecraft.network.chat.TextComponent("[" + label + "]").withStyle(s -> s.withColor(color)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new net.minecraft.network.chat.TextComponent(hover))));
    }

    public static MutableComponent coords(GraveRecord g) {
        return new net.minecraft.network.chat.TextComponent(g.pos.getX() + " " + g.pos.getY() + " " + g.pos.getZ()).withStyle(s -> s.withColor(ChatFormatting.YELLOW)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/graves tp " + g.id))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new net.minecraft.network.chat.TextComponent("Click to teleport here (admins only)"))));
    }

    public static String dimName(String dim) {
        return dim.startsWith("minecraft:") ? dim.substring(10).replace('_', ' ') : dim;
    }

    public static boolean isGrave(Level level, BlockPos pos) {
        return level.getBlockState(pos).getBlock() instanceof GraveBlock;
    }
}
