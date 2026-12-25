package com.gadomancyawakened.machine;

import com.gadomancyawakened.GDTags;
import com.leclowndu93150.thaumaturge.api.recipe.DustTrigger;
import com.leclowndu93150.thaumaturge.api.recipe.DustTriggerInput;
import com.leclowndu93150.thaumaturge.content.recipe.dust.DustTriggerFx;
import com.leclowndu93150.thaumaturge.content.recipe.dust.DustTriggerSwapQueue;
import com.leclowndu93150.thaumaturge.registry.TTItems;
import com.leclowndu93150.thaumaturge.registry.TTRecipeTypes;
import com.leclowndu93150.thaumaturge.registry.TTSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The blocks a wand changed in the original and Salis Mundus changes in Thaumaturge: a bookshelf becomes a Thaumonomicon and
 * a cauldron a crucible (block tag {@code gadomancyawakened:claw_salis_targets}). Thaumaturge's wand does nothing to them, so
 * the claw runs Thaumaturge's own Salis Mundus recipe for the block, with its research check. Like the original's wand it
 * costs no vis and uses up no dust.
 *
 * <p>Adapted from the Gadomancy port by k1ngofpentacles (LGPL-3.0-or-later).
 */
public final class SalisTarget implements ClawTarget {
    private static final int SWAP_TICKS = 50;

    @Override
    public boolean matches(Level level, BlockPos pos) {
        return level.getBlockState(pos).is(GDTags.CLAW_SALIS_TARGETS);
    }

    @Override
    public boolean costsVis() {
        return false;
    }

    @Override
    public void strike(ServerLevel level, BlockPos pos, ItemStack wand, ServerPlayer player) {
        apply(level, pos, player);
    }

    /** True when the block's recipe ran: there is one, the player knows it, and it changes one block only. */
    public static boolean apply(ServerLevel level, BlockPos pos, ServerPlayer player) {
        BlockState state = level.getBlockState(pos);
        DustTriggerInput input = new DustTriggerInput(new ItemStack(TTItems.SALIS_MUNDUS.get()), level, pos, state);
        DustTrigger trigger = level.getRecipeManager().getRecipeFor(TTRecipeTypes.DUST_TRIGGER.get(), input, level).map(h -> h.value()).orElse(null);
        if (trigger == null || trigger.isMultiblock() || !trigger.doesPassGate(player)) {
            return false;
        }
        ItemStack result = trigger.assemble(input, level.registryAccess());
        if (result.isEmpty()) {
            return false;
        }
        if (result.getItem() instanceof BlockItem block) {
            DustTriggerSwapQueue.enqueuePlace(level, pos, state, block.getBlock().defaultBlockState(), SWAP_TICKS);
        } else {
            DustTriggerSwapQueue.enqueueDrop(level, pos, state, result, SWAP_TICKS);
        }
        DustTriggerFx.emitBlockSparkles(level, pos, Vec3.atCenterOf(pos).add(0, 0.6, 0));
        level.playSound(null, pos, TTSounds.DUST.get(), SoundSource.BLOCKS, 0.33F, 1.0F);
        return true;
    }
}
