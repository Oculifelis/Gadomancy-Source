package com.gadomancyawakened.familiar;

import com.gadomancyawakened.GDConfig;
import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;

/** The familiar's optional upkeep (see {@link GDConfig}): vis from the aura where its wearer stands keeps it awake. */
final class FamiliarUpkeep {
    private record Watch(long until, boolean awake) {
    }

    private static final Map<Player, Watch> WATCHES = new WeakHashMap<>();

    private FamiliarUpkeep() {
    }

    /** Whether the familiar is awake this tick, paying for the next stretch when the last one has run out. */
    static boolean awake(ServerLevel level, Player player) {
        if (!GDConfig.FAMILIAR_UPKEEP.get() || player.isCreative()) {
            return true;
        }
        long now = level.getGameTime();
        Watch watch = WATCHES.get(player);
        // A watch further ahead than one stretch is left over from another world's clock.
        int longest = Math.max(GDConfig.FAMILIAR_UPKEEP_TICKS.get(), GDConfig.FAMILIAR_RETRY_TICKS.get());
        if (watch == null || now >= watch.until() || watch.until() - now > longest) {
            boolean paid = pay(level, player);
            watch = new Watch(now + (paid ? GDConfig.FAMILIAR_UPKEEP_TICKS.get() : GDConfig.FAMILIAR_RETRY_TICKS.get()), paid);
            WATCHES.put(player, watch);
        }
        return watch.awake();
    }

    private static boolean pay(ServerLevel level, Player player) {
        BlockPos pos = player.blockPosition();
        float vis = GDConfig.FAMILIAR_UPKEEP_VIS.get().floatValue();
        if (AuraHelper.shouldPreserveAura(level, player, pos) || AuraHelper.drainVis(level, pos, vis, true) < vis) {
            return false;
        }
        AuraHelper.drainVis(level, pos, vis, false);
        return true;
    }
}
