package com.alexgodly.graves;

import java.util.Optional;

import com.alexgodly.graves.mixin.PlayerAccessor;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Sleeping in coffins: lie down with sneak + empty hand. Everything here is controlled by the coffin settings. */
public final class CoffinSleep {
    private CoffinSleep() {}

    public static boolean isCoffin(Level level, BlockPos pos) {
        return pos != null && level.getBlockState(pos).getBlock() instanceof CoffinBlock;
    }

    /** Is this entity lying in a coffin right now? */
    public static boolean inCoffin(LivingEntity e) {
        return e.isSleeping() && e.getSleepingPos().map(p -> isCoffin(e.level, p)).orElse(false);
    }

    /** Can this coffin be slept in with the current settings? */
    public static boolean sleepable(CoffinBlock c, CoffinBlockEntity be) {
        GravesConfig cfg = GravesConfig.get();
        if (!cfg.coffinSleep) return false;
        int kind = CoffinStyles.SLEEP[c.coffin];
        if (kind == 0 || cfg.coffinsNoSleep.contains(CoffinStyles.KEYS[c.coffin])) return false;
        if (be != null && MaterialCoffins.isMaterial(c.coffin) && !be.material.isEmpty()) {
            kind = MaterialCoffins.isStone(MaterialCoffins.block(be.material, c.coffin)) ? 2 : 1;
        }
        return cfg.coffinSleepKinds == 0 || cfg.coffinSleepKinds == kind;
    }

    /** The head of the sleeper points to the narrow end at the back of the coffin. */
    public static Direction headDirection(BlockState state) {
        return state.getValue(CoffinBlock.FACING).getOpposite();
    }

    /** Lie in the coffin, low inside it, so a closing lid covers you. */
    public static Vec3 lyingPos(BlockPos pos, BlockState state) {
        Direction d = headDirection(state);
        return new Vec3(pos.getX() + 0.5 + d.getStepX() * 0.55, pos.getY() + 0.07, pos.getZ() + 0.5 + d.getStepZ() * 0.55);
    }

    /** Where you stand up: next to the coffin when there is room, else on top of it. */
    public static Vec3 standUp(EntityType<?> type, Level level, BlockPos pos, BlockState state, float yRot) {
        Optional<Vec3> v = BedBlock.findStandUpPosition(type, level, pos, yRot);
        return v.orElseGet(() -> new Vec3(pos.getX() + 0.5, pos.getY() + 0.75, pos.getZ() + 0.5));
    }

    /** Sneak + empty hand on a coffin. Returns false when this coffin can't be slept in (then it just opens). */
    public static boolean tryUse(ServerPlayer p, ServerLevel level, BlockPos pos, BlockState state, CoffinBlock c, CoffinBlockEntity be) {
        if (!sleepable(c, be)) return false;
        GravesConfig cfg = GravesConfig.get();
        if (cfg.coffinLidMustBeOpen && !state.getValue(CoffinBlock.OPEN)) {
            level.setBlock(pos, state.setValue(CoffinBlock.OPEN, true), 3);
            level.playSound(null, pos, SoundEvents.CHEST_OPEN, SoundSource.BLOCKS, 0.6f, 0.6f);
            p.displayClientMessage(new net.minecraft.network.chat.TextComponent("You slide the lid off. Sneak + use again to lie down.").withStyle(ChatFormatting.GRAY), true);
            return true;
        }
        if (p.isSleeping() || !p.isAlive()) return true;
        if (!level.dimensionType().natural() && !cfg.coffinVampire) {
            p.displayClientMessage(new net.minecraft.network.chat.TranslatableComponent("block.minecraft.bed.no_sleep"), true);
            return true;
        }
        if (p.position().distanceToSqr(Vec3.atCenterOf(pos)) > 9.0) {
            p.displayClientMessage(new net.minecraft.network.chat.TranslatableComponent("block.minecraft.bed.too_far_away"), true);
            return true;
        }
        if (cfg.coffinSetSpawn) p.setRespawnPosition(level.dimension(), pos, p.getYRot(), false, true);
        boolean day = level.isDay();
        if (cfg.coffinVampire ? !day : day) {
            p.displayClientMessage(cfg.coffinVampire
                    ? new net.minecraft.network.chat.TextComponent("Vampires only rest in coffins during the day.")
                    : new net.minecraft.network.chat.TranslatableComponent("block.minecraft.bed.no_sleep"), true);
            return true;
        }
        if (!p.isCreative()) {
            Vec3 v = Vec3.atBottomCenterOf(pos);
            if (!level.getEntitiesOfClass(Monster.class, new AABB(v.x - 8, v.y - 5, v.z - 8, v.x + 8, v.y + 5, v.z + 8),
                    m -> m.isPreventingPlayerRest(p)).isEmpty()) {
                p.displayClientMessage(new net.minecraft.network.chat.TranslatableComponent("block.minecraft.bed.not_safe"), true);
                return true;
            }
        }
        if (p.isPassenger()) p.stopRiding();
        p.startSleeping(pos);
        ((PlayerAccessor) p).alexsGraves$setSleepCounter(0);
        if (cfg.coffinLidCloses && state.getValue(CoffinBlock.OPEN)) level.setBlock(pos, state.setValue(CoffinBlock.OPEN, false), 3);
        else if (!cfg.coffinLidCloses && !state.getValue(CoffinBlock.OPEN)) level.setBlock(pos, state.setValue(CoffinBlock.OPEN, true), 3);
        level.playSound(null, pos, SoundEvents.CHEST_CLOSE, SoundSource.BLOCKS, 0.6f, 0.5f);
        level.updateSleepingPlayerList();
        return true;
    }

    /** Vanilla skips to morning only for players that "slept long enough". Coffins skip on their own terms. */
    public static boolean countsForVanillaSkip(Player p) {
        GravesConfig cfg = GravesConfig.get();
        return cfg.coffinSkipNight && !cfg.coffinVampire;
    }

    /** Vampire mode: enough players resting in coffins during the day skips to nightfall. */
    public static void tick(MinecraftServer server) {
        GravesConfig cfg = GravesConfig.get();
        if (!cfg.coffinSleep || !cfg.coffinVampire || !cfg.coffinSkipNight) return;
        for (ServerLevel level : server.getAllLevels()) {
            if (!level.isDay() || level.players().isEmpty()) continue;
            int total = 0, resting = 0;
            for (ServerPlayer p : level.players()) {
                if (p.isSpectator()) continue;
                total++;
                if (inCoffin(p) && p.getSleepTimer() >= 100) resting++;
            }
            if (resting == 0) continue;
            int pct = level.getGameRules().getInt(GameRules.RULE_PLAYERS_SLEEPING_PERCENTAGE);
            int need = Math.max(1, (int) Math.ceil(total * pct / 100.0));
            if (resting < need) continue;
            if (level.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT)) {
                long t = level.getDayTime();
                long base = t - Math.floorMod(t, 24000L);
                long target = base + 13000L;
                if (target <= t) target += 24000L;
                level.setDayTime(target);
            }
            for (ServerPlayer p : level.players()) {
                if (inCoffin(p)) p.stopSleepInBed(false, true);
            }
        }
    }
}
