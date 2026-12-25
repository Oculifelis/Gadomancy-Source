package com.gadomancyawakened.item;

import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.recipe.ResearchGate;
import com.leclowndu93150.thaumaturge.content.infusion.InfusionInput;
import com.leclowndu93150.thaumaturge.content.infusion.InfusionJobRecipe;
import com.leclowndu93150.thaumaturge.content.infusion.InfusionRecipeDisplay;
import com.leclowndu93150.thaumaturge.registry.TTRecipeTypes;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * The armour disguise infusion, as in the original: armour on the central pedestal, the listed components and one more item
 * round it, which is a piece for the same slot or a potion of invisibility. The armour comes out as it was, wearing the
 * disguise. The Thaumonomicon shows {@code shown_armor} with {@code shown_look}; a recipe with {@code page_only} is only there
 * to be shown.
 *
 * <p>Adapted from the Gadomancy port by k1ngofpentacles (LGPL-3.0-or-later).
 */
public final class DisguiseRecipe implements InfusionJobRecipe {
    public static final MapCodec<DisguiseRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Ingredient.CODEC.listOf(1, 16).fieldOf("components").forGetter(r -> r.parts),
            AspectList.NON_EMPTY_CODEC.fieldOf("aspects").forGetter(r -> r.aspects),
            ItemStackTemplate.CODEC.fieldOf("shown_armor").forGetter(r -> r.shownArmour),
            ItemStackTemplate.CODEC.fieldOf("shown_look").forGetter(r -> r.shownLook),
            Codec.intRange(0, 100).optionalFieldOf("instability", 0).forGetter(r -> r.instability),
            ResearchGate.CODEC.optionalFieldOf("research").forGetter(r -> r.research),
            Codec.BOOL.optionalFieldOf("page_only", false).forGetter(r -> r.pageOnly)).apply(i, DisguiseRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, DisguiseRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()), r -> r.parts,
            AspectList.STREAM_CODEC, r -> r.aspects,
            ItemStackTemplate.STREAM_CODEC, r -> r.shownArmour,
            ItemStackTemplate.STREAM_CODEC, r -> r.shownLook,
            ByteBufCodecs.VAR_INT, r -> r.instability,
            ByteBufCodecs.optional(ResearchGate.STREAM_CODEC), r -> r.research,
            ByteBufCodecs.BOOL, r -> r.pageOnly, DisguiseRecipe::new);

    public static final RecipeSerializer<DisguiseRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

    private final List<Ingredient> parts;
    private final AspectList aspects;
    private final ItemStackTemplate shownArmour;
    private final ItemStackTemplate shownLook;
    private final int instability;
    private final Optional<ResearchGate> research;
    private final boolean pageOnly;

    public DisguiseRecipe(List<Ingredient> parts, AspectList aspects, ItemStackTemplate shownArmour, ItemStackTemplate shownLook, int instability,
                          Optional<ResearchGate> research, boolean pageOnly) {
        this.parts = List.copyOf(parts);
        this.aspects = aspects;
        this.shownArmour = shownArmour;
        this.shownLook = shownLook;
        this.instability = instability;
        this.research = research;
        this.pageOnly = pageOnly;
    }

    /** The stacks it uses up with the disguise last, or null when they do not make one. */
    private @Nullable List<ItemStack> used(InfusionInput input) {
        if (pageOnly || input.components().size() != parts.size() + 1) {
            return null;
        }
        List<ItemStack> left = new ArrayList<>(input.components());
        List<ItemStack> used = new ArrayList<>();
        for (Ingredient part : parts) {
            int at = -1;
            for (int i = 0; i < left.size() && at < 0; i++) {
                at = part.test(left.get(i)) ? i : -1;
            }
            if (at < 0) {
                return null;
            }
            used.add(left.remove(at).copyWithCount(1));
        }
        if (!Disguise.fits(input.catalyst(), left.get(0))) {
            return null;
        }
        used.add(left.get(0).copyWithCount(1));
        return used;
    }

    @Override
    public boolean matches(InfusionInput input, Level level) {
        return used(input) != null;
    }

    @Override
    public @Nullable List<ItemStack> jobComponents(InfusionInput input) {
        return used(input);
    }

    @Override
    public ItemStack assemble(InfusionInput input) {
        List<ItemStack> used = used(input);
        return used == null ? input.catalyst().copyWithCount(1) : Disguise.apply(input.catalyst(), used.get(used.size() - 1));
    }

    // ---- what the pages show ----

    @Override
    public Ingredient catalyst() {
        return Ingredient.of(shownArmour.create().getItem());
    }

    @Override
    public List<Ingredient> components() {
        List<Ingredient> all = new ArrayList<>(parts);
        all.add(net.neoforged.neoforge.common.crafting.DataComponentIngredient.of(false, shownLook.create()));
        return all;
    }

    @Override
    public AspectList aspects() {
        return aspects;
    }

    @Override
    public int instability() {
        return instability;
    }

    @Override
    public ItemStack resultItem() {
        return Disguise.apply(shownArmour.create(), shownLook.create());
    }

    @Override
    public Optional<ResearchGate> researchGate() {
        return research;
    }

    @Override
    public List<RecipeDisplay> display() {
        return List.of(new InfusionRecipeDisplay(catalyst().display(), components().stream().map(c -> (SlotDisplay) c.display()).toList(), aspects,
                instability, new SlotDisplay.ItemStackSlotDisplay(ItemStackTemplate.fromNonEmptyStack(resultItem()))));
    }

    @Override
    public RecipeSerializer<DisguiseRecipe> getSerializer() {
        return SERIALIZER;
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public RecipeType getType() {
        return TTRecipeTypes.INFUSION.get();
    }

    @Override
    public String group() {
        return "";
    }

    @Override
    public boolean showNotification() {
        return false;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeBookCategory recipeBookCategory() {
        return RecipeBookCategories.CRAFTING_MISC;
    }

    @Override
    public PlacementInfo placementInfo() {
        return PlacementInfo.NOT_PLACEABLE;
    }
}
