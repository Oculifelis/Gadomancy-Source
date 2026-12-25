package com.gadomancyawakened.node;

import com.gadomancyawakened.GadomancyAwakened;
import com.leclowndu93150.thaumaturge.api.capability.IPlayerKnowledge;
import com.leclowndu93150.thaumaturge.api.capability.KnowledgeAccess;
import com.leclowndu93150.thaumaturge.api.research.IResearchEntry;
import com.leclowndu93150.thaumaturge.api.research.ResearchUnlockConditions;
import com.leclowndu93150.thaumaturge.content.research.ResearchManager;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

/**
 * What a growing node teaches those who watch it. As in the original nobody can study these four pages at a desk: one is
 * given when a node starts to grow nearby, the others when it is seen to grow, to eat another node and to strike someone.
 * Knowing all of them opens Secrets of Growth, which is researched as usual.
 *
 * <p>Adapted from the Gadomancy port by k1ngofpentacles (LGPL-3.0-or-later).
 */
public final class GrowingResearch {
    public static final ResourceLocation GROWING = GadomancyAwakened.id("growing_nodes");
    public static final ResourceLocation GROWTH = GadomancyAwakened.id("growing_growth");
    public static final ResourceLocation ATTACK = GadomancyAwakened.id("growing_attack");
    public static final ResourceLocation AGGRESSION = GadomancyAwakened.id("growing_aggression");
    static final double GROWING_RANGE = 12;
    static final double GROWTH_RANGE = 6;
    static final double ATTACK_RANGE = 16;
    static final double AGGRESSION_RANGE = 6;

    private GrowingResearch() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> List.of(GROWING, GROWTH, ATTACK, AGGRESSION).forEach(entry ->
                ResearchUnlockConditions.register(entry, (player, knowledge) -> false,
                        Component.translatable("gadomancyawakened.research.witness")))));
    }

    /** Gives the page to everyone within {@code range} of the node who knows what leads up to it. */
    static void witness(ServerLevel level, BlockPos node, ResourceLocation entry, double range) {
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, new AABB(node).inflate(range))) {
            learn(player, entry);
        }
    }

    /** True when the player learned it just now. */
    public static boolean learn(ServerPlayer player, ResourceLocation id) {
        IPlayerKnowledge knowledge = KnowledgeAccess.of(player);
        if (knowledge.isResearchComplete(id)) {
            return false;
        }
        IResearchEntry entry = player.registryAccess().lookup(IResearchEntry.REGISTRY_KEY)
                .flatMap(r -> r.get(ResourceKey.create(IResearchEntry.REGISTRY_KEY, id))).map(h -> h.value()).orElse(null);
        return entry != null && ResearchManager.parentsSatisfied(knowledge, entry) && ResearchManager.complete(player, id);
    }
}
