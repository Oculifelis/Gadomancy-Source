package com.gadomancyawakened.item;

import com.leclowndu93150.thaumaturge.registry.TTBlocks;
import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Purifying Fluid takes a disguise off, as in the original: disguised armour lying in a source of it fizzes for two to five
 * seconds, then the disguise comes off, the piece used for it drops beside the armour and the fluid is used up. Armour
 * disguised by an older version comes clean too.
 *
 * <p>Adapted from the Gadomancy port by k1ngofpentacles (LGPL-3.0-or-later).
 */
public final class DisguiseRemoval {
    /** Disguised armour lying about, and when its disguise may come off. Nearly always empty. */
    private static final Map<ServerLevel, Map<ItemEntity, Long>> LYING = new WeakHashMap<>();

    private DisguiseRemoval() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((EntityJoinLevelEvent event) -> {
            if (event.getLevel() instanceof ServerLevel level && event.getEntity() instanceof ItemEntity item && Disguise.disguised(item.getItem())) {
                LYING.computeIfAbsent(level, l -> new WeakHashMap<>()).put(item, level.getGameTime() + 40 + level.getRandom().nextInt(60));
            }
        });
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post event) -> {
            if (!LYING.isEmpty() && event.getLevel() instanceof ServerLevel level && level.getGameTime() % 10 == 0) {
                tick(level);
            }
        });
    }

    private static void tick(ServerLevel level) {
        Map<ItemEntity, Long> here = LYING.get(level);
        if (here == null) {
            return;
        }
        for (Iterator<Map.Entry<ItemEntity, Long>> it = here.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<ItemEntity, Long> e = it.next();
            ItemEntity item = e.getKey();
            if (!item.isAlive() || !Disguise.disguised(item.getItem())) {
                it.remove();
                continue;
            }
            BlockPos pos = item.blockPosition();
            BlockState state = level.getBlockState(pos);
            if (!state.is(TTBlocks.PURIFYING_FLUID.get()) || !state.getFluidState().isSource()) {
                continue;
            }
            level.sendParticles(ParticleTypes.BUBBLE_POP, item.getX(), item.getY() + 0.3, item.getZ(), 6, 0.2, 0.1, 0.2, 0.02);
            if (level.getGameTime() >= e.getValue() && !item.hasPickUpDelay()) {
                strip(level, item, pos);
                it.remove();
            }
        }
    }

    private static void strip(ServerLevel level, ItemEntity item, BlockPos pos) {
        ItemStack armour = item.getItem().copy();
        ItemStack piece = Disguise.remove(armour);
        item.setItem(armour);
        if (!piece.isEmpty()) {
            ItemEntity out = new ItemEntity(level, item.getX(), item.getY() + 0.2, item.getZ(), piece);
            out.setDefaultPickUpDelay();
            level.addFreshEntity(out);
        }
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        level.playSound(null, pos, SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE, SoundSource.BLOCKS, 0.6F, 1.2F);
    }
}
