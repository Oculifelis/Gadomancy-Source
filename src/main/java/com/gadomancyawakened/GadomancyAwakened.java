package com.gadomancyawakened;

import com.gadomancyawakened.golem.GDGolems;
import com.gadomancyawakened.golem.GolemEvents;
import com.gadomancyawakened.jar.JarEvents;
import com.gadomancyawakened.jar.JarNetworks;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;

/** Gadomancy (GTNH 1.5.17), ported from the Thaumcraft 4 addon to Thaumaturge (NeoForge 26.1.2). */
@Mod(GadomancyAwakened.MODID)
public final class GadomancyAwakened {
    public static final String MODID = "gadomancyawakened";
    /** The mod id before the 2026-11-14 rename; see {@link LegacyIds}. */
    public static final String LEGACY_MODID = "gadomancy";
    public static final Logger LOG = LogUtils.getLogger();

    public GadomancyAwakened(IEventBus modBus, ModContainer container, Dist dist) {
        // Startup switches load here, before anything below decides what to register.
        container.registerConfig(ModConfig.Type.STARTUP, GDSwitches.SPEC);
        container.registerConfig(ModConfig.Type.COMMON, GDConfig.SPEC);
        GDConditions.register(modBus);
        LegacyIds.register(modBus);
        GDGolems.register(modBus); // first: its items join GDRegistry.ITEMS before that registers
        com.gadomancyawakened.maze.GDMaze.register(modBus); // same: before GDRegistry
        GDRegistry.register(modBus);
        GDComponents.register(modBus);
        GDGolems.registerAccessories();
        GolemEvents.register();
        if (GDSwitches.on("remote_jars") || GDSwitches.on("sticky_jars")) {
            JarEvents.register();
        }
        if (GDSwitches.on("arcane_packager")) {
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(com.gadomancyawakened.machine.ArcanePackageItem::hideDisguisedContents);
        }
        if (GDSwitches.on("remote_jars")) {
            JarNetworks.register();
        }
        // Armour already disguised keeps its tooltip line and can still be cleaned when the disguise switch is off.
        com.gadomancyawakened.item.DisguiseRemoval.register();
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(com.gadomancyawakened.item.ArmorRecipe::onTooltip);
        GDDataMaps.register(modBus);
        if (GDSwitches.on("block_protector")) {
            com.gadomancyawakened.machine.Protectors.register();
        }
        com.gadomancyawakened.machine.ClawTarget.register(com.gadomancyawakened.machine.ClawTarget.MATRIX);
        com.gadomancyawakened.machine.ClawTarget.register(new com.gadomancyawakened.machine.SalisTarget());
        com.gadomancyawakened.aura.AuraCoreRitual.register();
        com.gadomancyawakened.aura.CoreResearch.register(modBus);
        com.gadomancyawakened.node.GrowingNodes.register(modBus);
        if (GDSwitches.on("nodes")) {
            com.gadomancyawakened.node.GrowingResearch.register(modBus);
        }
        modBus.addListener((net.neoforged.neoforge.registries.DataPackRegistryEvent.NewRegistry event) ->
                event.dataPackRegistry(com.gadomancyawakened.node.NodeOutcome.REGISTRY_KEY, com.gadomancyawakened.node.NodeOutcome.CODEC));
        // Synced (network codec = the full codec) so the optional JEI plugin can list the auras on a server too.
        modBus.addListener((net.neoforged.neoforge.registries.DataPackRegistryEvent.NewRegistry event) ->
                event.dataPackRegistry(com.gadomancyawakened.aura.AuraEffect.REGISTRY_KEY, com.gadomancyawakened.aura.AuraEffect.CODEC,
                        com.gadomancyawakened.aura.AuraEffect.CODEC));
        modBus.addListener((net.neoforged.neoforge.registries.DataPackRegistryEvent.NewRegistry event) ->
                event.dataPackRegistry(com.gadomancyawakened.aura.AuraMix.REGISTRY_KEY, com.gadomancyawakened.aura.AuraMix.CODEC,
                        com.gadomancyawakened.aura.AuraMix.CODEC));
        if (GDSwitches.on("aura_pylon")) {
            com.gadomancyawakened.aura.LightWards.register();
        }
        SelfTest.register();
        com.gadomancyawakened.effect.GDEffects.register(modBus);
        modBus.addListener(GadomancyAwakened::packs);
        modBus.addListener((net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent event) -> LOG.info(
                "Startup switches off: {}; {} items registered", GDSwitches.off().isEmpty() ? "none" : String.join(", ", GDSwitches.off()),
                net.minecraft.core.registries.BuiltInRegistries.ITEM.keySet().stream().filter(k -> k.getNamespace().equals(MODID)).count()));
        if (dist == Dist.CLIENT) {
            com.gadomancyawakened.client.GDClient.init(modBus);
        }
    }

    /**
     * The original's ancient stone recipes were off by default; here they are a built-in data pack to enable. The Keeper
     * joins Thaumaturge's Eldritch maze through a pack that is always on while the maze switch is on, so turning the
     * switch off leaves Thaumaturge's own maze untouched.
     */
    private static void packs(net.neoforged.neoforge.event.AddPackFindersEvent event) {
        if (event.getPackType() == net.minecraft.server.packs.PackType.SERVER_DATA && GDSwitches.on("maze")) {
            event.addPackFinders(id("resourcepacks_data/keeper_maze"), net.minecraft.server.packs.PackType.SERVER_DATA,
                    net.minecraft.network.chat.Component.translatable("pack.gadomancyawakened.keeper_maze"),
                    net.minecraft.server.packs.repository.PackSource.BUILT_IN, true,
                    net.minecraft.server.packs.repository.Pack.Position.TOP);
        }
        // The sticky trash jar's model points at Thaumaturgic Exploration's trash jar only while that mod is loaded.
        if (event.getPackType() == net.minecraft.server.packs.PackType.CLIENT_RESOURCES && GDSwitches.on("sticky_jars")
                && net.neoforged.fml.ModList.get().isLoaded(com.gadomancyawakened.jar.JarKind.EXPLORATION)) {
            event.addPackFinders(id("resourcepacks/exploration_trash_jar"), net.minecraft.server.packs.PackType.CLIENT_RESOURCES,
                    net.minecraft.network.chat.Component.literal("Gadomancy Awakened: sticky trash jars"),
                    net.minecraft.server.packs.repository.PackSource.BUILT_IN, true,
                    net.minecraft.server.packs.repository.Pack.Position.TOP);
        }
        if (event.getPackType() == net.minecraft.server.packs.PackType.SERVER_DATA) {
            event.addPackFinders(id("resourcepacks_data/ancient_stones"), net.minecraft.server.packs.PackType.SERVER_DATA,
                    net.minecraft.network.chat.Component.translatable("pack.gadomancyawakened.ancient_stones"),
                    net.minecraft.server.packs.repository.PackSource.FEATURE, false,
                    net.minecraft.server.packs.repository.Pack.Position.TOP);
        }
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }

    /** The same path under the old mod id. */
    public static Identifier legacyId(String path) {
        return Identifier.fromNamespaceAndPath(LEGACY_MODID, path);
    }
}
