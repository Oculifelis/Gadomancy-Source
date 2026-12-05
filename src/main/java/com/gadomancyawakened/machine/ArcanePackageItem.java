package com.gadomancyawakened.machine;

import com.gadomancyawakened.GDComponents;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.world.item.TooltipFlag;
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

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        if (stack.has(GDComponents.DISGUISED.get())) return;
        int count = 0;
        for (ItemStack content : stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItems()) {
            if (++count <= 5) lines.add(Component.translatable("container.shulkerBox.itemCount", content.getHoverName(), content.getCount()));
        }
        if (count > 5) lines.add(Component.translatable("container.shulkerBox.more", count - 5).withStyle(ChatFormatting.ITALIC));
    }

    @Override
    public Component getName(ItemStack stack) {
        return stack.has(GDComponents.DISGUISED.get()) ? Component.translatable("item.thaumaturge.loot_bag_common") : super.getName(stack);
    }

    @Override
    public net.minecraft.world.InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyStream().map(ItemStack::copy)
                    .forEach(s -> player.spawnAtLocation(s));
            level.playSound(null, player.blockPosition(), SoundEvents.BUNDLE_DROP_CONTENTS, SoundSource.PLAYERS, 0.75F, 1.0F);
            stack.consume(1, player);
        }
        return net.minecraft.world.InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
