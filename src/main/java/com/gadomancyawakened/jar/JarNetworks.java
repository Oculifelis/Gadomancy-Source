package com.gadomancyawakened.jar;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.content.essentia.jar.AbstractBlockEntityJar;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.Holder;
import net.minecraft.server.MinecraftServer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Remote jar networks, as in the original: linked jars re-register themselves while loaded, and every 3 server ticks
 * each network moves one essentia between compatible jars with the largest difference in stored amount, when that
 * difference exceeds one. Jars therefore even out at about 6.7 essentia a second per network, across any distance or
 * dimension, while their chunks are loaded. The network map is not saved: the jars themselves carry their network id.
 */
public final class JarNetworks {
    private static final int PERIOD = 3;
    private static final Map<UUID, Set<AbstractBlockEntityJar>> NETWORKS = new HashMap<>();

    private JarNetworks() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(JarNetworks::onServerTick);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> NETWORKS.clear());
    }

    static void join(UUID network, AbstractBlockEntityJar jar) {
        NETWORKS.computeIfAbsent(network, k -> new LinkedHashSet<>()).add(jar);
    }

    static void leave(UUID network, AbstractBlockEntityJar jar) {
        Set<AbstractBlockEntityJar> jars = NETWORKS.get(network);
        if (jars != null) {
            jars.remove(jar);
            if (jars.isEmpty()) {
                NETWORKS.remove(network);
            }
        }
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % PERIOD != 0) {
            return;
        }
        for (Iterator<Set<AbstractBlockEntityJar>> it = NETWORKS.values().iterator(); it.hasNext(); ) {
            Set<AbstractBlockEntityJar> jars = it.next();
            jars.removeIf(jar -> jar.isRemoved() || jar.getLevel() == null || !jar.getLevel().isLoaded(jar.getBlockPos()));
            if (jars.isEmpty()) {
                it.remove();
                continue;
            }
            equalise(jars);
        }
    }

    private static void equalise(Set<AbstractBlockEntityJar> jars) {
        if (jars.size() < 2) return;
        Map<ResourceKey<IAspect>, AbstractBlockEntityJar> fullest = new LinkedHashMap<>();
        Map<ResourceKey<IAspect>, AbstractBlockEntityJar> emptiest = new HashMap<>();
        AbstractBlockEntityJar unfilteredEmpty = null;
        for (AbstractBlockEntityJar jar : jars) {
            ResourceKey<IAspect> aspect = jar.aspectKey();
            if (jar.amount() > 0 && aspect != null) {
                fullest.merge(aspect, jar, (a, b) -> a.amount() >= b.amount() ? a : b);
            }
            if (jar.amount() >= jar.capacity()) continue;
            ResourceKey<IAspect> filter = jar.aspectFilterKey();
            if (jar.amount() > 0 && filter != null && !filter.equals(aspect)) continue;
            ResourceKey<IAspect> accepts = jar.amount() > 0 ? aspect : filter;
            if (accepts == null) unfilteredEmpty = jar;
            else emptiest.merge(accepts, jar, (a, b) -> a.amount() <= b.amount() ? a : b);
        }
        AbstractBlockEntityJar source = null;
        AbstractBlockEntityJar target = null;
        int largestGap = 1;
        for (var entry : fullest.entrySet()) {
            var low = emptiest.get(entry.getKey());
            if (unfilteredEmpty != null && (low == null || low.amount() > 0)) low = unfilteredEmpty;
            if (low == null) continue;
            int gap = entry.getValue().amount() - low.amount();
            if (gap > largestGap) {
                source = entry.getValue();
                target = low;
                largestGap = gap;
            }
        }
        if (source == null) return;
        Holder<IAspect> aspect = source.getEssentiaType(null);
        // Network transfers are internal, including wall-mounted jars. fill returns the refused remainder.
        if (aspect != null && source.drain(aspect, 1) && target.fill(aspect, 1) != 0) {
            source.fill(aspect, 1);
        }
    }
}
