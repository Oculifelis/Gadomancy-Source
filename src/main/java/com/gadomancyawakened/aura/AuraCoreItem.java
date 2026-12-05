package com.gadomancyawakened.aura;

import com.gadomancyawakened.GDComponents;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Aura Core: blank until attuned by {@link AuraCoreRitual}; its primal is the {@code gadomancyawakened:core_aspect} component. */
public class AuraCoreItem extends Item {
    public AuraCoreItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, java.util.List<Component> tooltipLines, TooltipFlag flag) {
        Consumer<Component> out = tooltipLines::add;
        ResourceKey<IAspect> aspect = stack.get(GDComponents.CORE_ASPECT.get());
        out.accept(aspect == null ? Component.translatable("gadomancyawakened.aura_core.blank").withStyle(ChatFormatting.GRAY)
                : Component.translatable("aspect." + aspect.location().getNamespace() + "." + aspect.location().getPath())
                        .withStyle(ChatFormatting.GOLD));
    }
}
