package com.gadomancyawakened.mixin;

import net.minecraft.world.entity.monster.Creeper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The creeper's fuse, which only the creeper itself can change. */
@Mixin(Creeper.class)
public interface CreeperAccessor {
    @Accessor("swell")
    int gadomancyawakened$getSwell();

    @Accessor("swell")
    void gadomancyawakened$setSwell(int swell);
}
