package com.gadomancyawakened.machine;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.essentia.IEssentiaTransport;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;

/** Thaumaturge 1.21.1 uses the same capacity and extraction quotes for its modern and legacy tube APIs. */
public interface MachineEssentiaTransport extends IEssentiaTransport {
    @Override
    int spaceFor(Holder<IAspect> type, Direction face);

    /** Most machines are sinks. The compressor and its output port quote their actual per-aspect stock. */
    default int availableForExtraction(Holder<IAspect> type, Direction face) {
        return 0;
    }

    @Override
    default int addEssentia(Holder<IAspect> type, int amount, Direction face, boolean simulate) {
        if (amount <= 0) return 0;
        return simulate ? Math.min(amount, spaceFor(type, face)) : addEssentia(type, amount, face);
    }

    @Override
    default int takeEssentia(Holder<IAspect> type, int amount, Direction face, boolean simulate) {
        if (amount <= 0) return 0;
        return simulate ? Math.min(amount, availableForExtraction(type, face)) : takeEssentia(type, amount, face);
    }
}
