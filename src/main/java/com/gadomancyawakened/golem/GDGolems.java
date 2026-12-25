package com.gadomancyawakened.golem;

import com.gadomancyawakened.GDRegistry;
import com.gadomancyawakened.GDSwitches;
import com.gadomancyawakened.GadomancyAwakened;
import com.leclowndu93150.thaumaturge.api.golems.accessory.GolemAccessories;
import com.leclowndu93150.thaumaturge.api.golems.accessory.GolemAccessory;
import com.leclowndu93150.thaumaturge.api.golems.parts.GolemMaterial;
import com.leclowndu93150.thaumaturge.api.golems.seals.SealFilterMode;
import com.leclowndu93150.thaumaturge.api.golems.seals.SealType;
import com.leclowndu93150.thaumaturge.content.essentia.jar.AbstractBlockEntityJar;
import com.leclowndu93150.thaumaturge.content.golem.ItemSealPlacer;
import com.leclowndu93150.thaumaturge.registry.TTBlocks;
import com.leclowndu93150.thaumaturge.registry.TTGolemTraits;
import com.leclowndu93150.thaumaturge.registry.TTItems;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Gadomancy's extra golem type as a Thaumaturge golem material, built in the golem press like the others.
 * Silverwood is quick and light with average durability and self-repair (TC4: 20 hp, 9 armour, speed 0.38,
 * strength 1). GTNH 1.5.17 leaves the Obsidian golem commented out, so it is not ported.
 *
 * <p>TC4 golem cores and upgrades map onto Thaumaturge's TC6 golems: the Break core becomes a seal (a tooled breaker),
 * while the Bodyguard core and the Runic Shield upgrade, which belong to the golem rather than a place, become
 * accessories put on by using the item on a golem (bound through Thaumaturge's {@code golem_accessory} data map).
 */
public final class GDGolems {
    public static final DeferredRegister<GolemMaterial> MATERIALS = DeferredRegister.create(GolemMaterial.REGISTRY_KEY, GadomancyAwakened.MODID);

    public static final DeferredHolder<GolemMaterial, GolemMaterial> SILVERWOOD = material("silverwood",
            () -> new GolemMaterial(List.of(GadomancyAwakened.id("golem_silverwood")),
                    ResourceLocation.parse("thaumaturge:textures/block/plank_silverwood.png"), 0xD9E4E6, 12, 5, 1,
                    () -> new ItemStack(TTBlocks.LOG_SILVERWOOD.get()), () -> new ItemStack(TTItems.MECHANISM_SIMPLE.get()),
                    List.of(TTGolemTraits.LIGHT, TTGolemTraits.REPAIR)));

    /** Void-Touched: heavily armoured, heals in the dark and shrugs off flux and warp effects (see GolemEvents). */
    public static final DeferredHolder<GolemMaterial, GolemMaterial> VOID_TOUCHED = material("void_touched",
            () -> new GolemMaterial(List.of(GadomancyAwakened.id("golem_void_touched")),
                    ResourceLocation.parse("thaumaturge:textures/block/metal_void.png"), 0x2A1F3D, 24, 16, 5,
                    () -> new ItemStack(GDRegistry.VOID_ELEMENT.get()), () -> new ItemStack(TTItems.MECHANISM_COMPLEX.get()),
                    List.of(TTGolemTraits.ARMORED, TTGolemTraits.FIREPROOF)));

    /** Eldritch Stone: very slow (GolemEvents slows it by 40%) and very strong, carved from maze stone. */
    public static final DeferredHolder<GolemMaterial, GolemMaterial> ELDRITCH_STONE = material("eldritch_stone",
            () -> new GolemMaterial(List.of(GadomancyAwakened.id("golem_eldritch_stone")),
                    ResourceLocation.parse("thaumaturge:textures/block/eldritch_stone.png"), 0x3B3F4A, 40, 12, 9,
                    () -> new ItemStack(TTItems.ELDRITCH_STONE.get()), () -> new ItemStack(TTItems.MECHANISM_COMPLEX.get()),
                    List.of(TTGolemTraits.HEAVY, TTGolemTraits.BRUTAL, TTGolemTraits.BLASTPROOF)));

    public static final DeferredRegister<SealType> SEALS = DeferredRegister.create(SealType.REGISTRY_KEY, GadomancyAwakened.MODID);

    public static final DeferredItem<ItemSealPlacer> SEAL_BREAK = GDRegistry.item("seal_break",
            p -> new ItemSealPlacer(GadomancyAwakened.id("break"), p.stacksTo(16)));
    public static final DeferredHolder<SealType, SealType> BREAK = seal("break",
            () -> SealType.builder(ToolBreakBehavior::new).filter(9, SealFilterMode.PLAIN).area().placer(SEAL_BREAK).build());

    public static final DeferredItem<ItemSealPlacer> SEAL_COURIER = GDRegistry.item("seal_courier",
            p -> new ItemSealPlacer(GadomancyAwakened.id("courier"), p.stacksTo(16)));
    public static final DeferredHolder<SealType, SealType> COURIER = seal("courier",
            () -> SealType.builder(CourierBehavior::new).area().placer(SEAL_COURIER).build());
    public static final DeferredItem<ItemSealPlacer> SEAL_PYLON_TENDER = GDRegistry.item("seal_pylon_tender",
            p -> new ItemSealPlacer(GadomancyAwakened.id("pylon_tender"), p.stacksTo(16)));
    public static final DeferredHolder<SealType, SealType> PYLON_TENDER = seal("pylon_tender",
            () -> SealType.builder(PylonTenderBehavior::new).area().placer(SEAL_PYLON_TENDER).build());
    public static final DeferredItem<ItemSealPlacer> SEAL_NODE_WARDEN = GDRegistry.item("seal_node_warden",
            p -> new ItemSealPlacer(GadomancyAwakened.id("node_warden"), p.stacksTo(16)));
    public static final DeferredHolder<SealType, SealType> NODE_WARDEN = seal("node_warden",
            () -> SealType.builder(NodeWardenBehavior::new).placer(SEAL_NODE_WARDEN).build());

    public static final DeferredItem<ItemSealPlacer> SEAL_ESSENTIA_DRAW = GDRegistry.item("seal_essentia_draw",
            p -> new ItemSealPlacer(GadomancyAwakened.id("essentia_draw"), p.stacksTo(16)));
    public static final DeferredHolder<SealType, SealType> ESSENTIA_DRAW = seal("essentia_draw",
            () -> SealType.builder(EssentiaDrawBehavior::new).filter(9, SealFilterMode.PLAIN)
                    .placement((level, pos, face) -> EssentiaStores.of(level, pos) != null).placer(SEAL_ESSENTIA_DRAW).build());
    public static final DeferredItem<ItemSealPlacer> SEAL_ESSENTIA_FILL = GDRegistry.item("seal_essentia_fill",
            p -> new ItemSealPlacer(GadomancyAwakened.id("essentia_fill"), p.stacksTo(16)));
    public static final DeferredHolder<SealType, SealType> ESSENTIA_FILL = seal("essentia_fill",
            () -> SealType.builder(EssentiaFillBehavior::new).filter(9, SealFilterMode.PLAIN)
                    .placement((level, pos, face) -> level.getBlockEntity(pos) instanceof AbstractBlockEntityJar).placer(SEAL_ESSENTIA_FILL).build());

    public static final GolemAccessory RUNIC_SHIELDING = new GolemAccessory(GadomancyAwakened.id("runic_shielding"), GolemAccessory.Group.NONE,
            0, 1.0F, 1.0F, 1.0F, 0, false, Optional.of(new GolemAccessoryBehaviors.RunicShield()));
    public static final GolemAccessory BODYGUARD = new GolemAccessory(GadomancyAwakened.id("bodyguard"), new GolemAccessory.Group(GadomancyAwakened.id("core")),
            0, 1.0F, 1.0F, 1.0F, 0, true, Optional.of(new GolemAccessoryBehaviors.Bodyguard()));

    public static final DeferredItem<Item> RUNIC_SHIELDING_ITEM = GDRegistry.item("runic_shielding", p -> new Item(p.stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<Item> BODYGUARD_ITEM = GDRegistry.item("bodyguard_badge", p -> new Item(p.stacksTo(1).rarity(Rarity.UNCOMMON)));

    private GDGolems() {
    }

    public static void register(IEventBus bus) {
        MATERIALS.register(bus);
        SEALS.register(bus);
        CarriedEssentia.init();
        if (GDSwitches.on("essentia_seals")) {
            NeoForge.EVENT_BUS.addListener(CarriedEssentia::onLeave);
        }
    }

    /** Accessories live in a plain map in Thaumaturge, filled during common setup. */
    public static void registerAccessories() {
        if (GDSwitches.on("runic_shielding")) {
            GolemAccessories.register(RUNIC_SHIELDING);
        }
        if (GDSwitches.on("bodyguard")) {
            GolemAccessories.register(BODYGUARD);
        }
    }

    private static DeferredHolder<GolemMaterial, GolemMaterial> material(String name, java.util.function.Supplier<GolemMaterial> make) {
        return GDSwitches.idOn(name) ? MATERIALS.register(name, make) : DeferredHolder.create(GolemMaterial.REGISTRY_KEY, GadomancyAwakened.id(name));
    }

    private static DeferredHolder<SealType, SealType> seal(String name, java.util.function.Supplier<SealType> make) {
        return GDSwitches.idOn(name) ? SEALS.register(name, make) : DeferredHolder.create(SealType.REGISTRY_KEY, GadomancyAwakened.id(name));
    }
}
