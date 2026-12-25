package com.gadomancyawakened.golem;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaCapabilities;
import com.leclowndu93150.thaumaturge.api.essentia.IItemEssentia;
import com.leclowndu93150.thaumaturge.api.golems.seals.ISealEntity;
import com.leclowndu93150.thaumaturge.api.golems.seals.ISealFilter;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;

/** A seal's item filter read as aspects: phials, crystals and jars in its slots stand for the essentia they hold. */
record EssentiaFilter(Set<Holder<IAspect>> listed, boolean blacklist) {
    static EssentiaFilter of(ISealEntity seal) {
        Set<Holder<IAspect>> listed = new LinkedHashSet<>();
        ISealFilter filter = seal.filter().orElse(null);
        if (filter == null) {
            return new EssentiaFilter(listed, false);
        }
        for (ItemStack stack : filter.stacks()) {
            IItemEssentia held = stack.isEmpty() ? null : stack.getCapability(EssentiaCapabilities.CONTAINER);
            if (held != null) {
                listed.addAll(held.getAspects().aspects());
            }
        }
        return new EssentiaFilter(listed, filter.isBlacklist());
    }

    /** An empty filter lets everything through. */
    boolean allows(Holder<IAspect> aspect) {
        return listed.isEmpty() || listed.contains(aspect) != blacklist;
    }

    boolean picks() {
        return !blacklist && !listed.isEmpty();
    }
}
