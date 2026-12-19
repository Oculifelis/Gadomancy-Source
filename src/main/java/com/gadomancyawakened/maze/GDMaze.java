package com.gadomancyawakened.maze;

import com.gadomancyawakened.GDRegistry;
import com.gadomancyawakened.GDSwitches;
import com.gadomancyawakened.GadomancyAwakened;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Maze content: the Keeper (a labyrinth encounter, see {@code thaumaturge/labyrinth_encounter/keeper.json}), the
 * Keeper's Lens it drops and the Eldritch Familiar found in maze chests. Registered before GDRegistry so the items join
 * its item register.
 */
public final class GDMaze {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, GadomancyAwakened.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<KeeperEntity>> KEEPER = GDSwitches.idOn("eldritch_keeper")
            ? ENTITIES.register("eldritch_keeper", () -> EntityType.Builder.<KeeperEntity>of(KeeperEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F).fireImmune().clientTrackingRange(10)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, GadomancyAwakened.id("eldritch_keeper"))))
            : DeferredHolder.create(Registries.ENTITY_TYPE, GadomancyAwakened.id("eldritch_keeper"));

    public static final DeferredItem<Item> KEEPERS_LENS = GDRegistry.item("keepers_lens",
            p -> new Item(p.stacksTo(1).rarity(Rarity.EPIC)));
    public static final DeferredItem<EldritchFamiliarItem> ELDRITCH_FAMILIAR = GDRegistry.item("eldritch_familiar",
            p -> new EldritchFamiliarItem(p.stacksTo(1).rarity(Rarity.EPIC)));

    private GDMaze() {
    }

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        if (!GDSwitches.idOn("eldritch_keeper")) { // isBound() is false until registration runs
            return;
        }
        modBus.addListener((EntityAttributeCreationEvent event) ->
                event.put(KEEPER.get(), KeeperEntity.createKeeperAttributes().build()));
        KeepersLens.register();
    }
}
