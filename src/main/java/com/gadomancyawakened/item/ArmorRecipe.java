package com.gadomancyawakened.item;

import com.gadomancyawakened.maze.GDMaze;
import com.gadomancyawakened.GDComponents;
import com.gadomancyawakened.GDRegistry;
import com.gadomancyawakened.GadomancyAwakened;
import com.leclowndu93150.thaumaturge.registry.TTDataComponents;
import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * Two helmet crafts in the grid, both kept as components so nothing is lost:
 * <ul>
 * <li><b>Revealer</b>: a helmet with a Revealing Lens gains Thaumaturge's goggles upgrade (sees nodes and aspects).</li>
 * <li><b>Keeper's Lens</b>: a helmet with a Keeper's Lens shows pylon reach and node drain ({@code keeper_lens}).</li>
 * </ul>
 * Disguises are made by infusion (see {@link DisguiseRecipe}).
 */
public class ArmorRecipe extends CustomRecipe {
    public static final ArmorRecipe INSTANCE = new ArmorRecipe();
    public static final RecipeSerializer<ArmorRecipe> SERIALIZER = new RecipeSerializer<>(MapCodec.unit(INSTANCE),
            StreamCodec.<RegistryFriendlyByteBuf, ArmorRecipe>unit(INSTANCE));
    private static @Nullable ItemStack result(CraftingInput input) {
        ItemStack helmet = null;
        ItemStack lens = null;
        for (int i = 0; i < input.size(); i++) {
            ItemStack s = input.getItem(i);
            if (s.isEmpty()) {
                continue;
            }
            if (helmet == null && Disguise.slot(s) == EquipmentSlot.HEAD) {
                helmet = s;
            } else if (lens == null) {
                lens = s;
            } else {
                return null;
            }
        }
        if (helmet == null || lens == null) {
            return null;
        }
        if (GDRegistry.REVEALING_LENS.isBound() && lens.is(GDRegistry.REVEALING_LENS.get()) && !helmet.has(TTDataComponents.GOGGLES_UPGRADE.get())) {
            ItemStack out = helmet.copyWithCount(1);
            out.set(TTDataComponents.GOGGLES_UPGRADE.get(), Unit.INSTANCE);
            return out;
        }
        if (GDMaze.KEEPERS_LENS.isBound() && lens.is(GDMaze.KEEPERS_LENS.get()) && !helmet.has(GDComponents.KEEPER_LENS.get())) {
            ItemStack out = helmet.copyWithCount(1);
            out.set(GDComponents.KEEPER_LENS.get(), Unit.INSTANCE);
            return out;
        }
        return null;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return result(input) != null;
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        ItemStack out = result(input);
        return out == null ? ItemStack.EMPTY : out;
    }

    @Override
    public RecipeSerializer<ArmorRecipe> getSerializer() {
        return SERIALIZER;
    }
    /** One armour item per slot and look, to name a disguise in the tooltip (the first registered, so vanilla first). */
    private static java.util.@Nullable Map<String, net.minecraft.world.item.Item> looks;

    private static net.minecraft.world.item.@Nullable Item lookOf(EquipmentSlot slot, ResourceKey<EquipmentAsset> asset) {
        if (looks == null) {
            java.util.Map<String, net.minecraft.world.item.Item> map = new java.util.HashMap<>();
            for (net.minecraft.world.item.Item item : net.minecraft.core.registries.BuiltInRegistries.ITEM) {
                Equippable e = item.components().get(DataComponents.EQUIPPABLE);
                if (e != null && e.slot().isArmor() && e.assetId().isPresent()) {
                    map.putIfAbsent(e.slot().getName() + "|" + e.assetId().get().identifier(), item);
                }
            }
            looks = map;
        }
        return looks.get(slot.getName() + "|" + asset.identifier());
    }

    /** The original's tooltip line on disguised armour: what it looks like, or that it is invisible. */
    public static void onTooltip(net.neoforged.neoforge.event.entity.player.ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        Equippable worn = stack.get(DataComponents.EQUIPPABLE);
        if (!stack.has(GDComponents.DISGUISE.get()) || worn == null || worn.assetId().isEmpty()) {
            return;
        }
        net.minecraft.network.chat.Component line;
        if (worn.assetId().get().equals(Disguise.INVISIBLE)) {
            line = net.minecraft.network.chat.Component.translatable("gadomancyawakened.disguise.none");
        } else {
            net.minecraft.world.item.Item look = lookOf(worn.slot(), worn.assetId().get());
            if (look == null) {
                return;
            }
            line = net.minecraft.network.chat.Component.translatable("gadomancyawakened.disguise.item", new ItemStack(look).getHoverName());
        }
        event.getToolTip().add(line.copy().withStyle(net.minecraft.ChatFormatting.GREEN));
    }
}
