package com.gadomancyawakened.aura;

import com.gadomancyawakened.GadomancyAwakened;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.capability.KnowledgeAccess;
import com.leclowndu93150.thaumaturge.content.research.ResearchManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;

/**
 * The original's AuraResearchManager: a player near a working pylon who has the Aura Pylons research learns what that
 * aspect's aura does. The aura_pylon entry shows one addendum per aura, each needing {@code gadomancyawakened:aura/<aspect>}.
 */
public final class AuraResearch {
    static final ResourceLocation PYLONS = GadomancyAwakened.id("aura_pylon");

    private AuraResearch() {
    }

    public static ResourceLocation key(ResourceKey<IAspect> aspect) {
        return GadomancyAwakened.id("aura/" + aspect.location().getPath());
    }

    /** Every player within the aura's reach who can learn it does. */
    static void distribute(ServerLevel level, ResourceKey<IAspect> aspect, AABB box) {
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, box)) {
            tryUnlock(player, aspect);
        }
    }

    /** True when the player newly learned this aura. */
    public static boolean tryUnlock(ServerPlayer player, ResourceKey<IAspect> aspect) {
        var knowledge = KnowledgeAccess.of(player);
        ResourceLocation key = key(aspect);
        if (!knowledge.isResearchComplete(PYLONS) || knowledge.isResearchComplete(key) || !ResearchManager.complete(player, key)) {
            return false;
        }
        ResourceLocation id = aspect.location();
        player.sendSystemMessage(Component.translatable("gadomancyawakened.aura.discovered",
                Component.translatable("aspect." + id.getNamespace() + "." + id.getPath())).withStyle(ChatFormatting.DARK_PURPLE));
        return true;
    }
}
