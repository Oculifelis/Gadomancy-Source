package com.gadomancyawakened.jar;

import com.gadomancyawakened.GDComponents;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.recipe.IArcaneCraftingInput;
import com.leclowndu93150.thaumaturge.api.recipe.ResearchGate;
import com.leclowndu93150.thaumaturge.content.recipe.SimpleRecipeSerializer;
import com.leclowndu93150.thaumaturge.content.recipe.workbench.ArcaneCraftingRecipe;
import com.leclowndu93150.thaumaturge.content.recipe.workbench.ArcaneShapedCraftingRecipe;
import com.leclowndu93150.thaumaturge.content.recipe.workbench.ArcaneShapedRecipePattern;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Unit;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * Making a jar sticky, at the arcane workbench as in the original: a jar with a slimeball right below it and nothing else
 * becomes the same jar, contents and all, with the {@code gadomancyawakened:sticky} mark. A sticky jar cannot be done
 * again. It is Thaumaturge's own shaped arcane recipe with its own type, so the Thaumonomicon and JEI draw it as one;
 * the result in the file is only what they show.
 *
 * <p>Adapted from the Gadomancy port by k1ngofpentacles (LGPL-3.0-or-later).
 */
public final class StickyJarRecipe extends ArcaneShapedCraftingRecipe {
    public static final MapCodec<StickyJarRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.STRING.optionalFieldOf("group", "").forGetter(r -> r.group),
            ExtraCodecs.POSITIVE_INT.fieldOf("vis").forGetter(r -> r.vis),
            ResearchGate.CODEC.optionalFieldOf("research").forGetter(r -> r.gate),
            ArcaneCraftingRecipe.PRIMAL_ASPECTS_CODEC.fieldOf("crystals").forGetter(r -> r.aspects),
            ArcaneShapedRecipePattern.MAP_CODEC.forGetter(r -> r.pattern),
            ItemStack.CODEC.fieldOf("result").forGetter(StickyJarRecipe::result)).apply(i, StickyJarRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, StickyJarRecipe> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, r -> r.group,
            ByteBufCodecs.VAR_INT, r -> r.vis,
            ByteBufCodecs.optional(ResearchGate.STREAM_CODEC), r -> r.gate,
            AspectList.STREAM_CODEC, r -> r.aspects,
            ArcaneShapedRecipePattern.STREAM_CODEC, r -> r.pattern,
            ItemStack.STREAM_CODEC, StickyJarRecipe::result, StickyJarRecipe::new);

    public static final RecipeSerializer<StickyJarRecipe> SERIALIZER = new SimpleRecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

    public StickyJarRecipe(String group, int vis, Optional<ResearchGate> gate, AspectList crystals, ArcaneShapedRecipePattern pattern,
                           ItemStack result) {
        super(group, vis, gate, crystals, pattern, result);
    }

    @Override
    public RecipeSerializer<StickyJarRecipe> getSerializer() {
        return SERIALIZER;
    }

    /** The jar in the grid, or empty when none of the ingredients is a jar that can still be made sticky. */
    private static ItemStack jar(IArcaneCraftingInput input) {
        for (int slot = 0; slot < input.size(); slot++) {
            ItemStack stack = input.getItem(slot);
            if (JarEvents.kindOf(stack) != null) {
                return stack.has(GDComponents.STICKY.get()) ? ItemStack.EMPTY : stack;
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean matches(IArcaneCraftingInput input, Level level) {
        return super.matches(input, level) && !jar(input).isEmpty();
    }

    @Override
    public ItemStack assemble(IArcaneCraftingInput input, HolderLookup.Provider registries) {
        ItemStack jar = jar(input);
        if (jar.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack out = jar.copyWithCount(1);
        out.set(GDComponents.STICKY.get(), Unit.INSTANCE);
        return out;
    }
}
