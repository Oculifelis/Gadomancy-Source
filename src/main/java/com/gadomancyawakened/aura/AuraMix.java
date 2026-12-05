package com.gadomancyawakened.aura;

import com.gadomancyawakened.GadomancyAwakened;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;

/**
 * What two running Aura Pylons of different aspects do together where their auras overlap, read from
 * {@code data/<ns>/gadomancyawakened/aura_mix/*.json}. Each file names the two aspects (either order), how close the
 * pylons must stand ({@code distance}, between the blocks under their peaks), how often it pulses and its actions.
 */
public record AuraMix(ResourceKey<IAspect> first, ResourceKey<IAspect> second, int distance, int interval, List<AuraAction> actions) {
    public static final ResourceKey<net.minecraft.core.Registry<AuraMix>> REGISTRY_KEY =
            ResourceKey.createRegistryKey(GadomancyAwakened.id("aura_mix"));

    public static final Codec<AuraMix> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceKey.codec(IAspect.REGISTRY_KEY).fieldOf("first").forGetter(AuraMix::first),
            ResourceKey.codec(IAspect.REGISTRY_KEY).fieldOf("second").forGetter(AuraMix::second),
            Codec.intRange(1, 64).optionalFieldOf("distance", 8).forGetter(AuraMix::distance),
            Codec.intRange(1, 1200).optionalFieldOf("interval", 8).forGetter(AuraMix::interval),
            AuraAction.CODEC.listOf().fieldOf("actions").forGetter(AuraMix::actions)
    ).apply(i, AuraMix::new));

    public boolean matches(ResourceKey<IAspect> a, ResourceKey<IAspect> b) {
        return first.equals(a) && second.equals(b) || first.equals(b) && second.equals(a);
    }

    /** Runs the actions over the overlap box when the pulse falls on this tick. */
    public void pulse(ServerLevel level, AABB overlap, long tick) {
        if (tick % interval != 0) {
            return;
        }
        BlockPos centre = BlockPos.containing(overlap.getCenter());
        int range = Math.max(1, (int) Math.floor(Math.min(overlap.getXsize(), overlap.getZsize()) / 2));
        for (AuraAction action : actions) {
            action.apply(level, centre, range, overlap);
        }
    }
}
