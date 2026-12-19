package com.gadomancyawakened.item;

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
 * Two armour crafts in the grid, both kept as components so nothing is lost:
 * <ul>
 * <li><b>Revealer</b>: a helmet with a Revealing Lens gains Thaumaturge's goggles upgrade (sees nodes and aspects).</li>
 * <li><b>Keeper's Lens</b>: a helmet with a Keeper's Lens shows pylon reach and node drain ({@code keeper_lens}).</li>
 * <li><b>Disguise</b>: a piece of armour, a slimeball and another piece for the same slot makes the first look like the
 * second; with a potion of invisibility instead it looks like nothing. The look is kept in
 * {@code gadomancyawakened:disguise} (air for nothing) and drawn by the armour layer; armour, slimeball and water bottle
 * take the disguise off.</li>
 * </ul>
 */
public class ArmorRecipe extends CustomRecipe {
    public static final RecipeSerializer<ArmorRecipe> SERIALIZER = new SimpleCraftingRecipeSerializer<>(ArmorRecipe::new);

    public ArmorRecipe(CraftingBookCategory category) {
        super(category);
    }

    private static @Nullable EquipmentSlot armourSlot(ItemStack s) {
        return s.getItem() instanceof ArmorItem a && a.getEquipmentSlot().isArmor() ? a.getEquipmentSlot() : null;
    }

    private static @Nullable ItemStack result(CraftingInput input) {
        ItemStack armour = null;
        ItemStack other = null;
        boolean slime = false;
        for (int i = 0; i < input.size(); i++) {
            ItemStack s = input.getItem(i);
            if (s.isEmpty()) {
                continue;
            }
            if (s.is(Items.SLIME_BALL) && !slime) {
                slime = true;
            } else if (armour == null && armourSlot(s) != null) {
                armour = s;
            } else if (other == null) {
                other = s;
            } else {
                return null;
            }
        }
        if (armour == null || other == null) {
            return null;
        }
        EquipmentSlot worn = armourSlot(armour);
        if (!slime) {
            if (GDRegistry.REVEALING_LENS.isBound() && other.is(GDRegistry.REVEALING_LENS.get()) && worn == EquipmentSlot.HEAD && !armour.has(TTDataComponents.GOGGLES_UPGRADE.get())) {
                ItemStack out = armour.copyWithCount(1);
                out.set(TTDataComponents.GOGGLES_UPGRADE.get(), Unit.INSTANCE);
                return out;
            }
            if (com.gadomancyawakened.maze.GDMaze.KEEPERS_LENS.isBound() && other.is(com.gadomancyawakened.maze.GDMaze.KEEPERS_LENS.get()) && worn == EquipmentSlot.HEAD
                    && !armour.has(GDComponents.KEEPER_LENS.get())) {
                ItemStack out = armour.copyWithCount(1);
                out.set(GDComponents.KEEPER_LENS.get(), Unit.INSTANCE);
                return out;
            }
            return null;
        }
        net.minecraft.world.item.Item look;
        PotionContents potion = other.get(DataComponents.POTION_CONTENTS);
        if (potion != null && (potion.is(Potions.INVISIBILITY) || potion.is(Potions.LONG_INVISIBILITY))) {
            look = Items.AIR;
        } else if (potion != null && potion.is(Potions.WATER)) {
            if (!armour.has(GDComponents.DISGUISE.get())) {
                return null;
            }
            ItemStack out = armour.copyWithCount(1);
            out.remove(GDComponents.DISGUISE.get());
            return out;
        } else if (armourSlot(other) == worn) {
            look = other.getItem();
        } else {
            return null;
        }
        ItemStack out = armour.copyWithCount(1);
        out.set(GDComponents.DISGUISE.get(), look);
        return out;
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
}
