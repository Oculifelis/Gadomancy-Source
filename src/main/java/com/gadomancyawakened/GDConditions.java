package com.gadomancyawakened;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Load condition for the mod's own data, so recipes, loot, tags, data map entries and research follow the startup
 * switches. {@code gadomancyawakened:enabled} holds while every listed id (a path in this mod's namespace) is on; see
 * {@link GDSwitches#idOn}. tools/gate_data.py writes these conditions.
 */
public final class GDConditions {
    private static final DeferredRegister<MapCodec<? extends ICondition>> CODECS =
            DeferredRegister.create(NeoForgeRegistries.Keys.CONDITION_CODECS, GadomancyAwakened.MODID);

    static {
        CODECS.register("enabled", () -> Enabled.CODEC);
    }

    private GDConditions() {
    }

    static void register(IEventBus bus) {
        CODECS.register(bus);
    }

    public record Enabled(List<String> ids) implements ICondition {
        public static final MapCodec<Enabled> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.STRING.listOf().fieldOf("ids").forGetter(Enabled::ids)).apply(i, Enabled::new));

        @Override
        public boolean test(IContext context) {
            return ids.stream().allMatch(GDSwitches::idOn);
        }

        @Override
        public MapCodec<? extends ICondition> codec() {
            return CODEC;
        }
    }
}
