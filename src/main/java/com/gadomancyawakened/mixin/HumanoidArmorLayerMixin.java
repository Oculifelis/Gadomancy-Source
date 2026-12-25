package com.gadomancyawakened.mixin;

import com.gadomancyawakened.GDComponents;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Draws disguised armour as the piece it was made to look like, or not at all for an invisibility disguise. */
@Mixin(HumanoidArmorLayer.class)
public abstract class HumanoidArmorLayerMixin {
    @ModifyVariable(method = "renderArmorPiece(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;ILnet/minecraft/client/model/HumanoidModel;FFFFFF)V",
            at = @At("STORE"), ordinal = 0, require = 0)
    private ItemStack gadomancyawakened$disguise(ItemStack worn) {
        Item look = worn.get(GDComponents.DISGUISE.get());
        if (look == null) {
            return worn;
        }
        return look == Items.AIR ? ItemStack.EMPTY : worn.transmuteCopy(look, 1);
    }
}
