package com.gadomancyawakened.item;

import com.gadomancyawakened.maze.GDMaze;
import com.gadomancyawakened.GDComponents;
import com.gadomancyawakened.GDRegistry;
import com.leclowndu93150.thaumaturge.registry.TTDataComponents;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Two helmet crafts in the grid, both kept as components so nothing is lost:
 * <ul>
 * <li><b>Revealer</b>: a helmet with a Revealing Lens gains Thaumaturge's goggles upgrade (sees nodes and aspects).</li>
 * <li><b>Keeper's Lens</b>: a helmet with a Keeper's Lens shows pylon reach and node drain ({@code keeper_lens}).</li>
 * </ul>
 * Disguises are made by infusion (see {@link DisguiseRecipe}).
 */
public class ArmorRecipe extends CustomRecipe {
    public static final RecipeSerializer<ArmorRecipe> SERIALIZER = new SimpleCraftingRecipeSerializer<>(ArmorRecipe::new);

    public ArmorRecipe(CraftingBookCategory category) {
        super(category);
    }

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
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack out = result(input);
        return out == null ? ItemStack.EMPTY : out;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<ArmorRecipe> getSerializer() {
        return SERIALIZER;
    }
    /** The original's tooltip line on disguised armour: what it looks like, or that it is invisible. */
    public static void onTooltip(net.neoforged.neoforge.event.entity.player.ItemTooltipEvent event) {
        net.minecraft.world.item.Item look = event.getItemStack().get(GDComponents.DISGUISE.get());
        if (look == null) {
            return;
        }
        net.minecraft.network.chat.Component line = look == Items.AIR
                ? net.minecraft.network.chat.Component.translatable("gadomancyawakened.disguise.none")
                : net.minecraft.network.chat.Component.translatable("gadomancyawakened.disguise.item", new ItemStack(look).getHoverName());
        event.getToolTip().add(line.copy().withStyle(net.minecraft.ChatFormatting.GREEN));
    }
}
