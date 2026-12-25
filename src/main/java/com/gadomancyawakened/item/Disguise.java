package com.gadomancyawakened.item;

import com.gadomancyawakened.GDComponents;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.ItemContainerContents;
import org.jetbrains.annotations.Nullable;

/**
 * An armour disguise: the item the armour is drawn as is kept in {@code gadomancyawakened:disguise} (air for nothing) and the
 * piece itself in {@code gadomancyawakened:disguise_piece} until the disguise comes off. Armour disguised before 0.9.1.2 has
 * no piece, and gets none back.
 */
public final class Disguise {
    private Disguise() {
    }

    /** The armour slot a piece is worn in, or null when it is no armour. */
    public static @Nullable EquipmentSlot slot(ItemStack stack) {
        return stack.getItem() instanceof ArmorItem a && a.getEquipmentSlot().isArmor() ? a.getEquipmentSlot() : null;
    }

    public static boolean disguised(ItemStack stack) {
        return stack.has(GDComponents.DISGUISE.get());
    }

    public static boolean invisibility(ItemStack stack) {
        PotionContents potion = stack.get(DataComponents.POTION_CONTENTS);
        // A bottle, thrown or not: tipped arrows carry the same contents.
        return stack.getItem() instanceof net.minecraft.world.item.PotionItem && potion != null && (potion.is(Potions.INVISIBILITY) || potion.is(Potions.LONG_INVISIBILITY));
    }

    /** Whether {@code look} can disguise {@code armour}: a piece for the same slot or an invisibility potion, neither disguised. */
    public static boolean fits(ItemStack armour, ItemStack look) {
        EquipmentSlot slot = slot(armour);
        return slot != null && !disguised(armour) && !disguised(look) && (invisibility(look) || slot(look) == slot);
    }

    /** {@code armour} made to look like {@code look}, which is kept inside it unless it is a potion. */
    public static ItemStack apply(ItemStack armour, ItemStack look) {
        ItemStack out = armour.copyWithCount(1);
        boolean gone = invisibility(look);
        out.set(GDComponents.DISGUISE.get(), gone ? Items.AIR : look.getItem());
        if (!gone) {
            out.set(GDComponents.DISGUISE_PIECE.get(), ItemContainerContents.fromItems(List.of(look.copyWithCount(1))));
        }
        return out;
    }

    /** Takes the disguise off {@code armour} and returns the piece that was in it, or empty. */
    public static ItemStack remove(ItemStack armour) {
        armour.remove(GDComponents.DISGUISE.get());
        ItemContainerContents piece = armour.remove(GDComponents.DISGUISE_PIECE.get());
        return piece == null ? ItemStack.EMPTY : piece.copyOne();
    }
}
