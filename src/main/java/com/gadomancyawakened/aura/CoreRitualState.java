package com.gadomancyawakened.aura;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;

/** How far a core has got in its ritual, kept on the core itself so a restart or an unloaded chunk only pauses it. */
public record CoreRitualState(BlockPos centre, int age, int blocks, Map<ResourceKey<IAspect>, Integer> totals) {
    public static final Codec<CoreRitualState> CODEC = RecordCodecBuilder.create(i -> i.group(
            BlockPos.CODEC.fieldOf("centre").forGetter(CoreRitualState::centre),
            Codec.INT.fieldOf("age").forGetter(CoreRitualState::age),
            Codec.INT.fieldOf("blocks").forGetter(CoreRitualState::blocks),
            Codec.unboundedMap(ResourceKey.codec(IAspect.REGISTRY_KEY), Codec.INT).fieldOf("totals").forGetter(CoreRitualState::totals)
    ).apply(i, CoreRitualState::new));
}
