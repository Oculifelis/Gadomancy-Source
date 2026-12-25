package com.gadomancyawakened.familiar;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import java.util.Map;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;

/**
 * Where a familiar's vis comes from: the first wand that can pay the whole cost, looking through the inventory from its
 * last slot to its first as the original did, then the off hand, then anything worn in a Curios slot.
 */
public final class FamiliarVis {
    private FamiliarVis() {
    }

    /** True when some wand can pay; the vis is only taken when {@code apply} is true. */
    public static boolean pay(Player player, Map<ResourceKey<IAspect>, Integer> cost, boolean apply) {
        Inventory inventory = player.getInventory();
        for (int slot = Inventory.INVENTORY_SIZE - 1; slot >= 0; slot--) {
            if (pays(inventory.getItem(slot), player, cost, apply)) {
                return true;
            }
        }
        if (pays(player.getOffhandItem(), player, cost, apply)) {
            return true;
        }
        return CuriosApi.getCuriosInventory(player)
                .map(worn -> worn.findFirstCurio(stack -> pays(stack, player, cost, apply)).isPresent()).orElse(false);
    }

    private static boolean pays(ItemStack stack, Player player, Map<ResourceKey<IAspect>, Integer> cost, boolean apply) {
        return stack.getItem() instanceof ItemWand && WandVisHelper.payCosts(stack, player, cost, apply, true);
    }
}
