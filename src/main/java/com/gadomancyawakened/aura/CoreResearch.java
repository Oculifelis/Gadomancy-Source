package com.gadomancyawakened.aura;

import com.gadomancyawakened.GDComponents;
import com.gadomancyawakened.GDRegistry;
import com.gadomancyawakened.GadomancyAwakened;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.capability.KnowledgeAccess;
import com.leclowndu93150.thaumaturge.api.research.ResearchUnlockConditions;
import com.leclowndu93150.thaumaturge.content.research.ResearchManager;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * What each attuned core teaches. As in the original, the four devices built round an attuned core can only be researched
 * by someone who has held that core: Fire for the Aura Pylon, Order for the Book of Knowledge, Water for the Essentia
 * Compressor and Air for the Arcane Packager. Research already started or finished is not affected.
 */
public final class CoreResearch {
    private static final Map<String, ResourceKey<IAspect>> NEEDS = Map.of(
            "aura_pylon", TTAspects.IGNIS, "knowledge_book", TTAspects.ORDO,
            "essentia_compressor", TTAspects.AQUA, "arcane_packager", TTAspects.AER);

    private CoreResearch() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> NEEDS.forEach((entry, primal) ->
                ResearchUnlockConditions.register(GadomancyAwakened.id(entry), ResearchUnlockConditions.Condition.requiresComplete(key(primal)),
                        Component.translatable("gadomancyawakened.research.needs_core",
                                Component.translatable("aspect." + primal.location().getNamespace() + "." + primal.location().getPath()))))));
        NeoForge.EVENT_BUS.addListener((ItemEntityPickupEvent.Post event) -> {
            if (event.getPlayer() instanceof ServerPlayer player) {
                held(player, event.getOriginalStack());
            }
        });
        // Cores a player already carries count as held, so nobody has to drop one to go on.
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                    held(player, player.getInventory().getItem(i));
                }
            }
        });
    }

    /** The research key that marks a primal's core as held. */
    public static ResourceLocation key(ResourceKey<IAspect> primal) {
        return GadomancyAwakened.id("core/" + primal.location().getPath());
    }

    /** Notes the core in this stack as held, if it is an attuned one. */
    public static void held(ServerPlayer player, ItemStack stack) {
        ResourceKey<IAspect> primal = stack.is(GDRegistry.AURA_CORE.get()) ? stack.get(GDComponents.CORE_ASPECT.get()) : null;
        if (primal != null && !KnowledgeAccess.of(player).isResearchComplete(key(primal))) {
            ResearchManager.complete(player, key(primal));
        }
    }
}
