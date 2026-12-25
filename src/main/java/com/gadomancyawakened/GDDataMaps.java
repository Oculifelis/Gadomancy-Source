package com.gadomancyawakened;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.golems.parts.GolemMaterial;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

/** Data maps Gadomancy reads; values live in {@code data/gadomancyawakened/data_maps/block/}. */
public final class GDDataMaps {
    /** How much a block helps a Book of Knowledge study (bookshelf 1, another book 2, as in the original). */
    public static final DataMapType<Block, Integer> KNOWLEDGE = DataMapType.builder(GadomancyAwakened.id("knowledge"), Registries.BLOCK,
            Codec.intRange(0, 64)).build();

    /**
     * Blocks that can attune an aura core: the whole vis a wand pays to start, and the core's starting primal weights
     * (a single-aspect cluster gave its aspect 60 in the original).
     */
    public record CoreSource(Map<ResourceKey<IAspect>, Integer> cost, Map<ResourceKey<IAspect>, Integer> weights) {
        static final Codec<Map<ResourceKey<IAspect>, Integer>> AMOUNTS = Codec.unboundedMap(ResourceKey.codec(IAspect.REGISTRY_KEY), Codec.INT);
        public static final Codec<CoreSource> CODEC = RecordCodecBuilder.create(i -> i.group(
                AMOUNTS.fieldOf("cost").forGetter(CoreSource::cost),
                AMOUNTS.fieldOf("weights").forGetter(CoreSource::weights)).apply(i, CoreSource::new));
    }

    public static final DataMapType<Block, CoreSource> AURA_CORE_SOURCE = DataMapType.builder(GadomancyAwakened.id("aura_core_source"),
            Registries.BLOCK, CoreSource.CODEC).build();

    /**
     * Vis a wand pays to form a multiblock, keyed by the block clicked: the Aura Pylon, the Essentia Compressor and the
     * Node Manipulator. A block with no entry forms for free (see {@link #payToForm}). Amounts are whole vis.
     */
    public static final DataMapType<Block, Map<ResourceKey<IAspect>, Integer>> FORM_COST = DataMapType.builder(
            GadomancyAwakened.id("form_cost"), Registries.BLOCK, CoreSource.AMOUNTS).build();

    /** The block's binding cost, ready for a wand to pay. */
    public static Map<ResourceKey<IAspect>, Integer> formCost(Block block) {
        Map<ResourceKey<IAspect>, Integer> cost = block.builtInRegistryHolder().getData(FORM_COST);
        return cost == null ? Map.of() : centivis(cost);
    }

    /** Takes a multiblock's binding cost from a wand; true when it was paid or there is none. */
    public static boolean payToForm(net.minecraft.world.item.ItemStack wand, net.minecraft.world.entity.player.Player player, Block block) {
        Map<ResourceKey<IAspect>, Integer> cost = formCost(block);
        return cost.isEmpty() || com.leclowndu93150.thaumaturge.content.wands.WandVisHelper.payCosts(wand, player, cost, true, false);
    }

    /** Whole vis, as the data files and the Thaumonomicon give it, in the hundredths a wand counts in. */
    public static Map<ResourceKey<IAspect>, Integer> centivis(Map<ResourceKey<IAspect>, Integer> vis) {
        Map<ResourceKey<IAspect>, Integer> out = new java.util.LinkedHashMap<>();
        vis.forEach((aspect, amount) -> out.put(aspect, amount * 100));
        return out;
    }

    /**
     * Blocks a Rift Key can be used on, with the whole vis a wand pays to tear the rift open. Only blocks listed here are
     * eldritch-touched enough to hold a rift.
     */
    public record RiftAnchor(Map<ResourceKey<IAspect>, Integer> cost) {
        public static final Codec<RiftAnchor> CODEC = RecordCodecBuilder.create(i -> i.group(
                CoreSource.AMOUNTS.fieldOf("cost").forGetter(RiftAnchor::cost)).apply(i, RiftAnchor::new));
    }

    public static final DataMapType<Block, RiftAnchor> RIFT_ANCHOR = DataMapType.builder(GadomancyAwakened.id("rift_anchor"),
            Registries.BLOCK, RiftAnchor.CODEC).build();

    /**
     * Items that work as a Node Manipulator lens: the least each primal must hold before it works, how long one change
     * takes, and which node outcomes it may roll (none listed means all of them).
     */
    public record ManipulatorLens(int minStore, int workTicks, List<ResourceLocation> outcomes) {
        public static final Codec<ManipulatorLens> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(1, 120).optionalFieldOf("min_store", 70).forGetter(ManipulatorLens::minStore),
                Codec.intRange(20, 72000).optionalFieldOf("work_ticks", 300).forGetter(ManipulatorLens::workTicks),
                ResourceLocation.CODEC.listOf().optionalFieldOf("outcomes", List.of()).forGetter(ManipulatorLens::outcomes))
                .apply(i, ManipulatorLens::new));
    }

    public static final DataMapType<Item, ManipulatorLens> MANIPULATOR_LENS = DataMapType.builder(GadomancyAwakened.id("manipulator_lens"),
            Registries.ITEM, ManipulatorLens.CODEC).synced(ManipulatorLens.CODEC, false).build();

    public static Optional<ManipulatorLens> lens(net.minecraft.world.item.ItemStack stack) {
        return Optional.ofNullable(stack.getItemHolder().getData(MANIPULATOR_LENS));
    }

    /**
     * Jar tiers: how much essentia a Gadomancy jar block holds, and whether it voids what does not fit (as the void jar
     * does). The Remote, Thaumium Remote and Void Remote Jars read this.
     */
    public record JarTier(int capacity, boolean voids) {
        public static final Codec<JarTier> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(1, 1_000_000).fieldOf("capacity").forGetter(JarTier::capacity),
                Codec.BOOL.optionalFieldOf("voids", false).forGetter(JarTier::voids)).apply(i, JarTier::new));
    }

    public static final DataMapType<Block, JarTier> JAR_TIER = DataMapType.builder(GadomancyAwakened.id("jar_tier"),
            Registries.BLOCK, JarTier.CODEC).synced(JarTier.CODEC, false).build();

    /**
     * Node Stabiliser upkeep: how much Ordo it pays each period, how long a period lasts in ticks, and how much Ordo
     * it can hold.
     */
    public record Stabiliser(int ordoPerPeriod, int capacity, int periodTicks) {
        public static final Codec<Stabiliser> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(0, 1024).optionalFieldOf("ordo_per_period", 1).forGetter(Stabiliser::ordoPerPeriod),
                Codec.intRange(1, 4096).optionalFieldOf("capacity", 16).forGetter(Stabiliser::capacity),
                Codec.intRange(20, 720000).optionalFieldOf("period_ticks", 1200).forGetter(Stabiliser::periodTicks))
                .apply(i, Stabiliser::new));
    }

    public static final DataMapType<Block, Stabiliser> NODE_STABILISER = DataMapType.builder(GadomancyAwakened.id("node_stabiliser"),
            Registries.BLOCK, Stabiliser.CODEC).build();

    /**
     * Aura Pylon upgrades, slotted into the core under the peak: multipliers on the aura's reach ({@code range}), on
     * how fast it burns essentia ({@code use}) and on the time between pulses ({@code interval}; 0.5 pulses twice as
     * often).
     */
    public record AuraUpgrade(float range, float use, float interval) {
        public static final Codec<AuraUpgrade> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.floatRange(0.1f, 8f).optionalFieldOf("range", 1f).forGetter(AuraUpgrade::range),
                Codec.floatRange(0f, 16f).optionalFieldOf("use", 1f).forGetter(AuraUpgrade::use),
                Codec.floatRange(0.05f, 16f).optionalFieldOf("interval", 1f).forGetter(AuraUpgrade::interval))
                .apply(i, AuraUpgrade::new));

        public static final AuraUpgrade NONE = new AuraUpgrade(1f, 1f, 1f);
    }

    public static final DataMapType<Item, AuraUpgrade> AURA_UPGRADE = DataMapType.builder(GadomancyAwakened.id("aura_upgrade"),
            Registries.ITEM, AuraUpgrade.CODEC).synced(AuraUpgrade.CODEC, false).build();

    public static Optional<AuraUpgrade> auraUpgrade(net.minecraft.world.item.ItemStack stack) {
        return stack.isEmpty() ? Optional.empty() : Optional.ofNullable(stack.getItemHolder().getData(AURA_UPGRADE));
    }

    /** The most essentia a golem of a material carries in one trip for the essentia seals; 31 where nothing is listed. */
    public static final DataMapType<GolemMaterial, Integer> GOLEM_ESSENTIA_LOAD = DataMapType.builder(
            GadomancyAwakened.id("golem_essentia_load"), GolemMaterial.REGISTRY_KEY, Codec.intRange(1, 100000)).build();

    public static @org.jetbrains.annotations.Nullable Integer golemEssentiaLoad(net.minecraft.core.RegistryAccess access, GolemMaterial material) {
        return access.registryOrThrow(GolemMaterial.REGISTRY_KEY).wrapAsHolder(material).getData(GOLEM_ESSENTIA_LOAD);
    }

    private GDDataMaps() {
    }

    public static void register(IEventBus bus) {
        bus.addListener((RegisterDataMapTypesEvent event) -> {
            event.register(KNOWLEDGE);
            event.register(AURA_CORE_SOURCE);
            event.register(FORM_COST);
            event.register(RIFT_ANCHOR);
            event.register(MANIPULATOR_LENS);
            event.register(JAR_TIER);
            event.register(NODE_STABILISER);
            event.register(AURA_UPGRADE);
            event.register(GOLEM_ESSENTIA_LOAD);
        });
    }
}
