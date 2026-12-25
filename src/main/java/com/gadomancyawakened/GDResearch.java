package com.gadomancyawakened;

import com.leclowndu93150.thaumaturge.api.capability.KnowledgeAccess;
import com.leclowndu93150.thaumaturge.api.research.IResearchEntry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;

/** Research checks for things done by hand rather than crafted: binding a machine, starting a core, wearing a familiar. */
public final class GDResearch {
    private GDResearch() {
    }

    /**
     * Whether the player has finished one of this mod's Thaumonomicon entries. An entry a data pack removed cannot be
     * asked for, so it counts as known.
     */
    public static boolean knows(Player player, String entry) {
        ResourceLocation id = GadomancyAwakened.id(entry);
        return entry(player, id) == null || KnowledgeAccess.of(player).isResearchComplete(id);
    }

    /** As {@link #knows}, and tells the player which entry is missing when it is not known. Call on the server. */
    public static boolean require(Player player, String entry) {
        if (knows(player, entry)) {
            return true;
        }
        IResearchEntry missing = entry(player, GadomancyAwakened.id(entry));
        player.displayClientMessage(Component.translatable("gadomancyawakened.research.missing", Component.translatable(missing.nameKey())), true);
        return false;
    }

    private static @org.jetbrains.annotations.Nullable IResearchEntry entry(Player player, ResourceLocation id) {
        return player.registryAccess().lookup(IResearchEntry.REGISTRY_KEY)
                .flatMap(r -> r.get(ResourceKey.create(IResearchEntry.REGISTRY_KEY, id))).map(h -> h.value()).orElse(null);
    }
}
