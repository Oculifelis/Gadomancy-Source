package com.gadomancyawakened.aura;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/**
 * Lux pylons: monster spawns within the ward's radius (64 in the shipped data) are refused. A ward lapses 16 ticks
 * after its last pulse, as the original cleared its list every 16 server ticks.
 */
public final class LightWards {
    private static final int LAPSE = 16;
    /** Thread safe: monsters are also finalized on world generation threads, while pylons mark wards on the server thread. */
    private static final Map<ServerLevel, Map<Ward, Long>> WARDS = Collections.synchronizedMap(new WeakHashMap<>());

    private record Ward(BlockPos pos, int range) {
    }

    private LightWards() {
    }

    static void mark(ServerLevel level, BlockPos pos, int range) {
        mark(level, pos, range, level.getGameTime());
    }

    static void mark(ServerLevel level, BlockPos pos, int range, long time) {
        WARDS.computeIfAbsent(level, k -> new ConcurrentHashMap<>()).put(new Ward(pos.immutable(), range), time);
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(LightWards::onSpawn);
        // Static, so without this a closed world's wards would stay in memory.
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> WARDS.clear());
    }

    private static void onSpawn(FinalizeSpawnEvent event) {
        if (event.getEntity().getType().getCategory() != MobCategory.MONSTER || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (warded(level, event.getX(), event.getY(), event.getZ())) {
            event.setSpawnCancelled(true);
        }
    }

    /** Whether a live ward covers the point. Lapsed wards, and wards stamped later than the level's time, are dropped. */
    static boolean warded(ServerLevel level, double x, double y, double z) {
        Map<Ward, Long> active = WARDS.get(level);
        if (active == null || active.isEmpty()) {
            return false;
        }
        long now = level.getGameTime();
        active.values().removeIf(t -> now - t > LAPSE || t > now);
        for (Ward w : active.keySet()) {
            if (w.pos().distToCenterSqr(x, y, z) <= (double) w.range() * w.range()) {
                return true;
            }
        }
        return false;
    }
}
