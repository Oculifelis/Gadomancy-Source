package com.gadomancyawakened.aura;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;

/**
 * Lux pylons: monster spawns within the ward's radius (64 in the shipped data) are refused. A ward lapses 16 ticks
 * after its last pulse, as the original cleared its list every 16 server ticks.
 */
public final class LightWards {
    private static final int LAPSE = 16;
    private static final Map<ServerLevel, Map<Ward, Long>> WARDS = new WeakHashMap<>();

    private record Ward(BlockPos pos, int range) {
    }

    private LightWards() {
    }

    static void mark(ServerLevel level, BlockPos pos, int range) {
        WARDS.computeIfAbsent(level, k -> new HashMap<>()).put(new Ward(pos.immutable(), range), level.getGameTime());
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(LightWards::onSpawn);
    }

    private static void onSpawn(FinalizeSpawnEvent event) {
        if (WARDS.isEmpty() || event.getEntity().getType().getCategory() != MobCategory.MONSTER
                || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        Map<Ward, Long> active = WARDS.get(level);
        if (active == null) {
            return;
        }
        long now = level.getGameTime();
        active.values().removeIf(t -> now - t > LAPSE);
        for (Ward w : active.keySet()) {
            if (w.pos().distToCenterSqr(event.getX(), event.getY(), event.getZ()) <= (double) w.range() * w.range()) {
                event.setSpawnCancelled(true);
                return;
            }
        }
    }
}
