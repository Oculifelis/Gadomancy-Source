package com.gadomancyawakened.item;

import com.gadomancyawakened.GDComponents;
import com.gadomancyawakened.GadomancyAwakened;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;
import org.jspecify.annotations.Nullable;

/**
 * An armour disguise: the armour's {@code equippable} model is swapped for the other piece's and the armour's own is kept in
 * {@code gadomancyawakened:disguise}; the piece itself is kept in {@code gadomancyawakened:disguise_piece} until the disguise
 * comes off. Armour disguised before 0.9.1.2 has no piece, and gets none back.
 */
public final class Disguise {
    /** Deliberately has no asset file: a missing equipment asset draws nothing, and an empty one fails to load. */
    public static final ResourceKey<EquipmentAsset> INVISIBLE = ResourceKey.create(EquipmentAssets.ROOT_ID, GadomancyAwakened.id("invisible"));

    private Disguise() {
    }

    /** The armour slot a piece is worn in, or null when it is no armour that shows on the wearer. */
    public static @Nullable EquipmentSlot slot(ItemStack stack) {
        Equippable e = stack.get(DataComponents.EQUIPPABLE);
        return e != null && e.slot().isArmor() && e.assetId().isPresent() ? e.slot() : null;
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
        Equippable worn = armour.get(DataComponents.EQUIPPABLE);
        Equippable shown = look.get(DataComponents.EQUIPPABLE);
        boolean gone = invisibility(look);
        if (worn == null || !gone && shown == null) {
            return out;
        }
        out.set(GDComponents.DISGUISE.get(), worn);
        out.set(DataComponents.EQUIPPABLE, new Equippable(worn.slot(), worn.equipSound(), gone ? Optional.of(INVISIBLE) : shown.assetId(),
                worn.cameraOverlay(), worn.allowedEntities(), worn.dispensable(), worn.swappable(), worn.damageOnHurt(), worn.equipOnInteract(),
                worn.canBeSheared(), worn.shearingSound()));
        if (!gone) {
            out.set(GDComponents.DISGUISE_PIECE.get(), ItemContainerContents.fromItems(List.of(look.copyWithCount(1))));
        }
        return out;
    }

    /** Takes the disguise off {@code armour} and returns the piece that was in it, or empty. */
    public static ItemStack remove(ItemStack armour) {
        Equippable own = armour.remove(GDComponents.DISGUISE.get());
        if (own != null) {
            armour.set(DataComponents.EQUIPPABLE, own);
        }
        ItemContainerContents piece = armour.remove(GDComponents.DISGUISE_PIECE.get());
        return piece == null ? ItemStack.EMPTY : piece.copyOne();
    }
}
