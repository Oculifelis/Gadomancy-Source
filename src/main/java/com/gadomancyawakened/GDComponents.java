package com.gadomancyawakened;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Unit;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Gadomancy's item data components (the original's item NBT flags). */
public final class GDComponents {
    public static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, GadomancyAwakened.MODID);

    /** A growing node's state while the node sits in a jar (on the jar block entity and on the jar item). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.gadomancyawakened.node.GrowingNodes.State>> GROWING_NODE =
            COMPONENTS.registerComponentType("growing_node", b -> b.persistent(com.gadomancyawakened.node.GrowingNodes.State.CODEC));

    /** The remote jar network a jar or jar item belongs to. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<UUID>> JAR_NETWORK = COMPONENTS.registerComponentType("jar_network",
            b -> b.persistent(UUIDUtil.CODEC).networkSynchronized(UUIDUtil.STREAM_CODEC));

    /** Marks a jar item as sticky: it can be placed on walls and ceilings. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> STICKY = COMPONENTS.registerComponentType("sticky",
            b -> b.persistent(Unit.CODEC).networkSynchronized(net.minecraft.network.codec.StreamCodec.unit(Unit.INSTANCE)));

    /** An arcane package that shows as a plain package, hiding what is inside. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> DISGUISED = COMPONENTS.registerComponentType("disguised",
            b -> b.persistent(Unit.CODEC).networkSynchronized(net.minecraft.network.codec.StreamCodec.unit(Unit.INSTANCE)));

    /** A helmet fitted with the Keeper's Lens: shows pylon reach and node drain. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> KEEPER_LENS = COMPONENTS.registerComponentType("keeper_lens",
            b -> b.persistent(Unit.CODEC).networkSynchronized(net.minecraft.network.codec.StreamCodec.unit(Unit.INSTANCE)));

    /** The primal an aura core was attuned to; absent on a blank core. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ResourceKey<IAspect>>> CORE_ASPECT = COMPONENTS.registerComponentType("core_aspect",
            b -> b.persistent(ResourceKey.codec(IAspect.REGISTRY_KEY)).networkSynchronized(ResourceKey.streamCodec(IAspect.REGISTRY_KEY)));

    /** A core's unfinished attunement, so it goes on after a restart. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.gadomancyawakened.aura.CoreRitualState>> CORE_RITUAL =
            COMPONENTS.registerComponentType("core_ritual", b -> b.persistent(com.gadomancyawakened.aura.CoreRitualState.CODEC));

    /** An ethereal familiar's aspect and augment levels. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.gadomancyawakened.familiar.FamiliarData>> FAMILIAR =
            COMPONENTS.registerComponentType("familiar", b -> b.persistent(com.gadomancyawakened.familiar.FamiliarData.CODEC)
                    .networkSynchronized(com.gadomancyawakened.familiar.FamiliarData.STREAM_CODEC));

    /** Which augment an augment rune teaches, and at what level. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.gadomancyawakened.familiar.AugmentRune.Rune>> AUGMENT =
            COMPONENTS.registerComponentType("augment", b -> b.persistent(com.gadomancyawakened.familiar.AugmentRune.Rune.CODEC)
                    .networkSynchronized(com.gadomancyawakened.familiar.AugmentRune.Rune.STREAM_CODEC));

    /** The armour piece a disguised piece is drawn as; air draws nothing. Purifying Fluid takes the disguise off. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.world.item.Item>> DISGUISE =
            COMPONENTS.registerComponentType("disguise", b -> b.persistent(net.minecraft.core.registries.BuiltInRegistries.ITEM.byNameCodec())
                    .networkSynchronized(ByteBufCodecs.registry(Registries.ITEM)));

    /** The piece (one stack) that went into an armour disguise, given back when Purifying Fluid takes the disguise off. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.world.item.component.ItemContainerContents>> DISGUISE_PIECE =
            COMPONENTS.registerComponentType("disguise_piece", b -> b.persistent(net.minecraft.world.item.component.ItemContainerContents.CODEC)
                    .networkSynchronized(net.minecraft.world.item.component.ItemContainerContents.STREAM_CODEC));

    /** What an essentia package holds: one aspect, up to 64. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.gadomancyawakened.machine.EssentiaPackageItem.Packed>> PACKED_ESSENTIA =
            COMPONENTS.registerComponentType("packed_essentia", b -> b.persistent(com.gadomancyawakened.machine.EssentiaPackageItem.Packed.CODEC)
                    .networkSynchronized(com.gadomancyawakened.machine.EssentiaPackageItem.Packed.STREAM_CODEC));

    private GDComponents() {
    }

    static void register(IEventBus bus) {
        COMPONENTS.register(bus);
    }
}
