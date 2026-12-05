package com.gadomancyawakened.machine;

import com.gadomancyawakened.GDComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;

/** An arcane package: use it to unpack every stack it holds (vanilla's container component) at your feet. */
public class ArcanePackageItem extends Item {
    public ArcanePackageItem(Properties properties) {
        super(properties);
    }

    public static void hideDisguisedContents(net.neoforged.neoforge.event.entity.player.ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.getItem() instanceof ArcanePackageItem && stack.has(GDComponents.DISGUISED.get())) {
            stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY)
                    .addToTooltip(event.getContext(), event.getToolTip()::remove, event.getFlags(), stack);
        }
    }

    @Override
    public Component getName(ItemStack stack) {
        return stack.has(GDComponents.DISGUISED.get()) ? Component.translatable("item.thaumaturge.loot_bag_common") : super.getName(stack);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItemCopyStream()
                    .forEach(s -> player.spawnAtLocation((net.minecraft.server.level.ServerLevel) level, s));
            level.playSound(null, player.blockPosition(), SoundEvents.BUNDLE_DROP_CONTENTS, SoundSource.PLAYERS, 0.75F, 1.0F);
            stack.consume(1, player);
        }
        return InteractionResult.SUCCESS;
    }
}
