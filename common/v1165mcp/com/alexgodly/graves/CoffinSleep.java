package com.alexgodly.graves;

import java.util.Optional;

import com.alexgodly.graves.mixin.PlayerAccessor;

import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.Direction;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.monster.MonsterEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;
import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.vector.Vector3d;

/** Sleeping in coffins: lie down with sneak + empty hand. Everything here is controlled by the coffin settings. */
public final class CoffinSleep {
    private CoffinSleep() {}

    public static boolean isCoffin(World level, BlockPos pos) {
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
    public static Vector3d lyingPos(BlockPos pos, BlockState state) {
        Direction d = headDirection(state);
        return new Vector3d(pos.getX() + 0.5 + d.getStepX() * 0.55, pos.getY() + 0.07, pos.getZ() + 0.5 + d.getStepZ() * 0.55);
    }

    /** Where you stand up: next to the coffin when there is room, else on top of it. */
    public static Vector3d standUp(EntityType<?> type, World level, BlockPos pos, BlockState state, float yRot) {
        Optional<Vector3d> v = BedBlock.findStandUpPosition(type, level, pos, yRot);
        return v.orElseGet(() -> new Vector3d(pos.getX() + 0.5, pos.getY() + 0.75, pos.getZ() + 0.5));
    }

    /** Sneak + empty hand on a coffin. Returns false when this coffin can't be slept in (then it just opens). */
    public static boolean tryUse(ServerPlayerEntity p, ServerWorld level, BlockPos pos, BlockState state, CoffinBlock c, CoffinBlockEntity be) {
        if (!sleepable(c, be)) return false;
        GravesConfig cfg = GravesConfig.get();
        if (cfg.coffinLidMustBeOpen && !state.getValue(CoffinBlock.OPEN)) {
            level.setBlock(pos, state.setValue(CoffinBlock.OPEN, true), 3);
            level.playSound(null, pos, SoundEvents.CHEST_OPEN, SoundCategory.BLOCKS, 0.6f, 0.6f);
            p.displayClientMessage(new net.minecraft.util.text.StringTextComponent("You slide the lid off. Sneak + use again to lie down.").withStyle(TextFormatting.GRAY), true);
            return true;
        }
        if (p.isSleeping() || !p.isAlive()) return true;
        if (!level.dimensionType().natural() && !cfg.coffinVampire) {
            p.displayClientMessage(new net.minecraft.util.text.TranslationTextComponent("block.minecraft.bed.no_sleep"), true);
            return true;
        }
        if (p.position().distanceToSqr(Vector3d.atCenterOf(pos)) > 9.0) {
            p.displayClientMessage(new net.minecraft.util.text.TranslationTextComponent("block.minecraft.bed.too_far_away"), true);
            return true;
        }
        if (cfg.coffinSetSpawn) p.setRespawnPosition(level.dimension(), pos, p.yRot, false, true);
        boolean day = level.isDay();
        if (cfg.coffinVampire ? !day : day) {
            p.displayClientMessage(cfg.coffinVampire
                    ? new net.minecraft.util.text.StringTextComponent("Vampires only rest in coffins during the day.")
                    : new net.minecraft.util.text.TranslationTextComponent("block.minecraft.bed.no_sleep"), true);
            return true;
        }
        if (!p.isCreative()) {
            Vector3d v = Vector3d.atBottomCenterOf(pos);
            if (!level.getEntitiesOfClass(MonsterEntity.class, new AxisAlignedBB(v.x - 8, v.y - 5, v.z - 8, v.x + 8, v.y + 5, v.z + 8),
                    m -> m.isPreventingPlayerRest(p)).isEmpty()) {
                p.displayClientMessage(new net.minecraft.util.text.TranslationTextComponent("block.minecraft.bed.not_safe"), true);
                return true;
            }
        }
        if (p.isPassenger()) p.stopRiding();
        p.startSleeping(pos);
        ((PlayerAccessor) p).alexsGraves$setSleepCounter(0);
        if (cfg.coffinLidCloses && state.getValue(CoffinBlock.OPEN)) level.setBlock(pos, state.setValue(CoffinBlock.OPEN, false), 3);
        else if (!cfg.coffinLidCloses && !state.getValue(CoffinBlock.OPEN)) level.setBlock(pos, state.setValue(CoffinBlock.OPEN, true), 3);
        level.playSound(null, pos, SoundEvents.CHEST_CLOSE, SoundCategory.BLOCKS, 0.6f, 0.5f);
        level.updateSleepingPlayerList();
        return true;
    }

    /** Vanilla skips to morning only for players that "slept long enough". Coffins skip on their own terms. */
    public static boolean countsForVanillaSkip(PlayerEntity p) {
        GravesConfig cfg = GravesConfig.get();
        return cfg.coffinSkipNight && !cfg.coffinVampire;
    }

    /** Vampire mode: enough players resting in coffins during the day skips to nightfall. */
    public static void tick(MinecraftServer server) {
        GravesConfig cfg = GravesConfig.get();
        if (!cfg.coffinSleep || !cfg.coffinVampire || !cfg.coffinSkipNight) return;
        for (ServerWorld level : server.getAllLevels()) {
            if (!level.isDay() || level.players().isEmpty()) continue;
            int total = 0, resting = 0;
            for (ServerPlayerEntity p : level.players()) {
                if (p.isSpectator()) continue;
                total++;
                if (inCoffin(p) && p.getSleepTimer() >= 100) resting++;
            }
            if (resting == 0) continue;
            int pct = 100;
            int need = Math.max(1, (int) Math.ceil(total * pct / 100.0));
            if (resting < need) continue;
            if (level.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT)) {
                long t = level.getDayTime();
                long base = t - Math.floorMod(t, 24000L);
                long target = base + 13000L;
                if (target <= t) target += 24000L;
                level.setDayTime(target);
            }
            for (ServerPlayerEntity p : level.players()) {
                if (inCoffin(p)) p.stopSleepInBed(false, true);
            }
        }
    }
}
