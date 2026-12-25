package com.gadomancyawakened.golem;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaCapabilities;
import com.leclowndu93150.thaumaturge.api.essentia.IEssentiaStorage;
import com.leclowndu93150.thaumaturge.content.essentia.jar.AbstractBlockEntityJar;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jspecify.annotations.Nullable;

/** Reads, fills and draws from any block with essentia storage, whichever of its sides offers it. */
final class EssentiaStores {
    private EssentiaStores() {
    }

    private static @Nullable IEssentiaStorage side(Level level, BlockPos pos, Direction side) {
        return level.getCapability(EssentiaCapabilities.STORAGE, pos, side);
    }

    /** The block's essentia storage, or null; the top is asked first since that is where a jar opens. */
    static @Nullable IEssentiaStorage of(Level level, BlockPos pos) {
        IEssentiaStorage top = side(level, pos, Direction.UP);
        if (top != null) {
            return top;
        }
        for (Direction side : Direction.values()) {
            IEssentiaStorage storage = side(level, pos, side);
            if (storage != null) {
                return storage;
            }
        }
        return null;
    }

    static int stock(Level level, BlockPos pos, Holder<IAspect> aspect) {
        return take(level, pos, aspect, Integer.MAX_VALUE, true);
    }

    /** How much of the aspect fits without any of it being voided, up to {@code most}. */
    static int room(Level level, BlockPos pos, Holder<IAspect> aspect, int most) {
        int limit = level.getBlockEntity(pos) instanceof AbstractBlockEntityJar jar ? Math.min(most, jar.capacity() - jar.amount()) : most;
        return limit <= 0 ? 0 : put(level, pos, aspect, limit, true);
    }

    /** Draws up to {@code amount} and returns what came out; a simulated draw changes nothing. */
    static int take(Level level, BlockPos pos, Holder<IAspect> aspect, int amount, boolean simulate) {
        for (Direction side : Direction.values()) {
            IEssentiaStorage storage = side(level, pos, side);
            if (storage == null) {
                continue;
            }
            try (Transaction tx = Transaction.openRoot()) {
                int got = storage.extract(aspect, amount, tx);
                if (got > 0) {
                    if (!simulate) {
                        tx.commit();
                    }
                    return got;
                }
            }
        }
        return 0;
    }

    /** Pours up to {@code amount} in and returns what went in; a simulated pour changes nothing. */
    static int put(Level level, BlockPos pos, Holder<IAspect> aspect, int amount, boolean simulate) {
        for (Direction side : Direction.values()) {
            IEssentiaStorage storage = side(level, pos, side);
            if (storage == null) {
                continue;
            }
            try (Transaction tx = Transaction.openRoot()) {
                int went = storage.insert(aspect, amount, tx);
                if (went > 0) {
                    if (!simulate) {
                        tx.commit();
                    }
                    return went;
                }
            }
        }
        return 0;
    }
}
