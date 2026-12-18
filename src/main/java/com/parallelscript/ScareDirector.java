package com.parallelscript;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.Blocks;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;

/** «Скрипт» мода: мелкие события + главное событие «Ты здесь не один». */
public final class ScareDirector {
    // ---------- НАСТРОЙКИ ВРЕМЕНИ (20 тиков = 1 секунда) ----------
    /** Мелкие события: раз в 2-7 минут. */
    private static final int RANDOM_MIN = 2400, RANDOM_RANGE = 6000;
    /** Первое «Ты здесь не один» - через 5 минут после входа в мир. */
    private static final int MAIN_FIRST = 6000;
    /** Дальше между сообщениями 10-20 минут. */
    private static final int MAIN_MIN = 12000, MAIN_RANGE = 12000;
    // ---------------------------------------------------------------

    private record Delayed(long at, Runnable run) {}

    private static final Map<UUID, Integer> COOLDOWN = new HashMap<>();
    private static final Map<UUID, Integer> MAIN_COOLDOWN = new HashMap<>();
    private static final Map<UUID, Integer> DREAD = new HashMap<>();
    private static final List<Delayed> QUEUE = new ArrayList<>();

    private static final SoundEvent[] SCARY = {
            SoundEvents.ENTITY_ENDERMAN_STARE, SoundEvents.ENTITY_GHAST_SCREAM,
            SoundEvents.BLOCK_WOODEN_DOOR_OPEN, SoundEvents.BLOCK_CHEST_CLOSE,
            SoundEvents.ENTITY_ZOMBIE_VILLAGER_CONVERTED
    };

    private ScareDirector() {}

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(ScareDirector::tick);
    }

    private static void schedule(MinecraftServer s, long delay, Runnable r) {
        QUEUE.add(new Delayed(s.getTicks() + delay, r));
    }

    private static void tick(MinecraftServer server) {
        long now = server.getTicks();
        if (!QUEUE.isEmpty()) {
            List<Delayed> due = QUEUE.stream().filter(d -> d.at() <= now).toList();
            QUEUE.removeAll(due);
            due.forEach(d -> d.run().run());
        }
        if (now % 20 != 0) return;
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (p.isSpectator()) continue;
            UUID id = p.getUuid();
            Random r = p.getRandom();

            int cd = COOLDOWN.getOrDefault(id, 1200) - 20;
            if (cd > 0) COOLDOWN.put(id, cd);
            else { trigger(p); COOLDOWN.put(id, RANDOM_MIN + r.nextInt(RANDOM_RANGE)); }

            int mc = MAIN_COOLDOWN.getOrDefault(id, MAIN_FIRST) - 20;
            if (mc > 0) MAIN_COOLDOWN.put(id, mc);
            else { notAlone(p); MAIN_COOLDOWN.put(id, MAIN_MIN + r.nextInt(MAIN_RANGE)); }
        }
    }

    // ===================== ГЛАВНОЕ СОБЫТИЕ =====================

    /** «Ты здесь не один» + шаги поверх тяжёлого дыхания + появление монстра. */
    public static void notAlone(ServerPlayerEntity p) {
        MinecraftServer s = p.getServer();
        if (s == null) return;
        p.sendMessage(Text.literal("Ты здесь не один").formatted(Formatting.DARK_RED, Formatting.ITALIC));

        schedule(s, 5, () -> breathing(p));                       // дыхание ~10 секунд
        for (int k = 0; k < 14; k++) {                            // шаги приближаются сзади
            final double dist = 14 - k * 0.85;
            schedule(s, 10 + 10L * k, () -> step(p, dist));
        }
        schedule(s, 60, () -> spawnMonster(p));                   // монстр - на 3-й секунде
    }

    private static void breathing(ServerPlayerEntity p) {
        if (p.isRemoved()) return;
        double yaw = Math.toRadians(p.getYaw() + 180);
        p.getServerWorld().playSound(null,
                p.getX() - Math.sin(yaw) * 1.5, p.getEyeY(), p.getZ() + Math.cos(yaw) * 1.5,
                ParallelScript.BREATHING, SoundCategory.HOSTILE, 1.6f, 1.0f);
    }

    private static void step(ServerPlayerEntity p, double dist) {
        if (p.isRemoved()) return;
        ServerWorld w = p.getServerWorld();
        double yaw = Math.toRadians(p.getYaw() + 180);
        var below = w.getBlockState(p.getBlockPos().down());
        SoundEvent ev = below.isAir() ? SoundEvents.BLOCK_STONE_STEP : below.getSoundGroup().getStepSound();
        w.playSound(null, p.getX() - Math.sin(yaw) * dist, p.getY(), p.getZ() + Math.cos(yaw) * dist,
                ev, SoundCategory.HOSTILE, 1.3f, 0.75f);
    }

    private static void spawnMonster(ServerPlayerEntity p) {
        if (p.isRemoved()) return;
        float roll = p.getRandom().nextFloat();
        if (roll < 0.4f) {
            // watcher за спиной, у стены или дерева
            if (!trySpawn(p, "watcher", 10, 16, true, true)) trySpawn(p, "watcher", 10, 16, true, false);
        } else {
            // stalker или chaser вдали
            String v = roll < 0.7f ? "stalker" : "chaser";
            if (!trySpawn(p, v, 45, 60, false, false) && !trySpawn(p, v, 30, 44, false, false)) {
                trySpawn(p, v, 20, 30, false, false);
            }
        }
    }

    // ===================== МЕЛКИЕ СОБЫТИЯ =====================

    public static void trigger(ServerPlayerEntity p) {
        Random r = p.getRandom();
        int dread = DREAD.merge(p.getUuid(), 1, Integer::sum);
        switch (r.nextInt(6)) {
            case 0 -> distantSound(p);
            case 1 -> footsteps(p);
            case 2 -> torches(p);
            case 3 -> actionBar(p);
            case 4 -> spawnNear(p, "watcher", 28, 40, false);
            default -> {
                if (dread >= 8 && r.nextFloat() < 0.4f) spawnNear(p, "chaser", 16, 24, true);
                else if (dread >= 3) spawnNear(p, "stalker", 18, 26, true);
                else spawnNear(p, "watcher", 28, 40, false);
            }
        }
    }

    private static void distantSound(ServerPlayerEntity p) {
        ServerWorld w = p.getServerWorld();
        Random r = p.getRandom();
        w.playSound(null, p.getX() + r.nextInt(40) - 20, p.getY(), p.getZ() + r.nextInt(40) - 20,
                SCARY[r.nextInt(SCARY.length)], SoundCategory.AMBIENT, 1.5f, 0.5f + r.nextFloat() * 0.4f);
    }

    private static void footsteps(ServerPlayerEntity p) {
        MinecraftServer s = p.getServer();
        for (int i = 0; i < 6; i++) {
            schedule(s, 8L * i, () -> step(p, 6));
        }
    }

    private static void torches(ServerPlayerEntity p) {
        ServerWorld w = p.getServerWorld();
        int n = 0;
        for (BlockPos q : BlockPos.iterateOutwards(p.getBlockPos(), 10, 5, 10)) {
            var s = w.getBlockState(q);
            if (s.isOf(Blocks.TORCH) || s.isOf(Blocks.WALL_TORCH)) {
                w.setBlockState(q, Blocks.AIR.getDefaultState());
                w.playSound(null, q, SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.BLOCKS, 0.6f, 0.8f);
                if (++n >= 4) break;
            }
        }
        if (n == 0) distantSound(p);
    }

    private static void actionBar(ServerPlayerEntity p) {
        String[] lines = {
                "§kxxxx§r  Не оборачивайся  §kxxxx",
                "§kxxxxxxxx§r  Я СМОТРЮ  §kxxxxxxxx",
                "Он уже рядом"
        };
        p.sendMessage(Text.literal(lines[p.getRandom().nextInt(lines.length)]), true);
    }

    // ===================== СПАВН =====================

    public static boolean spawnNear(ServerPlayerEntity p, String variant, double minD, double maxD, boolean behind) {
        return trySpawn(p, variant, minD, maxD, behind, false);
    }

    /**
     * Спавнит существо на расстоянии minD-maxD спереди или сзади игрока.
     * needCover = true: рядом должна быть стена/ствол (полный блок высотой в 2 блока).
     */
    private static boolean trySpawn(ServerPlayerEntity p, String variant, double minD, double maxD,
                                    boolean behind, boolean needCover) {
        ServerWorld w = p.getServerWorld();
        Random r = p.getRandom();
        for (int attempt = 0; attempt < 24; attempt++) {
            double yaw = Math.toRadians(p.getYaw() + (behind ? 180 : 0) + r.nextDouble() * 100 - 50);
            double d = minD + r.nextDouble() * (maxD - minD);
            int x = (int) Math.floor(p.getX() - Math.sin(yaw) * d);
            int z = (int) Math.floor(p.getZ() + Math.cos(yaw) * d);
            BlockPos spot = findSpot(w, x, z, p.getBlockY());
            if (spot == null) continue;
            if (needCover && !hasCover(w, spot)) continue;
            ParallelEntity e = ParallelScript.PARALLEL.create(w);
            if (e == null) return false;
            e.setVariant(variant);
            e.refreshPositionAndAngles(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, p.getYaw() + 180, 0);
            w.spawnEntity(e);
            return true;
        }
        return false;
    }

    private static boolean hasCover(ServerWorld w, BlockPos spot) {
        for (Direction dir : Direction.Type.HORIZONTAL) {
            BlockPos n = spot.offset(dir);
            if (w.getBlockState(n).isFullCube(w, n) && w.getBlockState(n.up()).isFullCube(w, n.up())) {
                return true;
            }
        }
        return false;
    }

    private static BlockPos findSpot(ServerWorld w, int x, int z, int py) {
        if (!w.isChunkLoaded(new BlockPos(x, py, z))) return null;
        for (int dy = 8; dy >= -8; dy--) {
            BlockPos pos = new BlockPos(x, py + dy, z);
            if (w.getBlockState(pos).isAir() && w.getBlockState(pos.up()).isAir()
                    && w.getBlockState(pos.up(2)).isAir()
                    && w.getBlockState(pos.down()).isSolidBlock(w, pos.down())) {
                return pos;
            }
        }
        return null;
    }
}
