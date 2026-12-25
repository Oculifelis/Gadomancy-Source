package com.gadomancyawakened.machine;

import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.IAspectContainer;
import net.minecraft.core.Holder;

/**
 * What goggles and the thaumometer read off a machine. It gives nothing and takes nothing, and it is no essentia source,
 * so an infusion never drains a machine through it.
 */
public record Readout(AspectList aspects) implements IAspectContainer {
    @Override
    public boolean accepts(Holder<IAspect> aspect) {
        return false;
    }

    @Override
    public AspectList getAspects() {
        return aspects;
    }

    @Override
    public void setAspects(AspectList ignored) {
    }

    @Override
    public int fill(Holder<IAspect> aspect, int amount) {
        return amount;
    }

    @Override
    public boolean drain(Holder<IAspect> aspect, int amount) {
        return false;
    }

    /** A machine with something to read off. */
    public interface Source {
        /** What to show for this block, on either side. */
        AspectList readout();
    }
}
