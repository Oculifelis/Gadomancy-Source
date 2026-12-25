package com.gadomancyawakened.effect;

import com.leclowndu93150.thaumaturge.content.taint.ecology.TaintBiomeManager;
import com.leclowndu93150.thaumaturge.content.taint.flux.BlockFluxGas;
import com.leclowndu93150.thaumaturge.registry.TTBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;

/**
 * The original's ExplosionHelper.taintplosion: a blast that breaks no blocks, then {@code spots} random air blocks within
 * {@code size} fill with flux goo (below the centre) or flux gas (level and above). With {@code taintBiome} each spot
 * turns its column to Tainted Lands one time in {@code chance} (Thaumaturge's taint rules and its taint-off setting apply).
 */
public final class Taintplosion {
    /** Flux amount of each goo or gas block, the original's metadata 8 (the fullest). */
    private static final int FLUX = 8;

    private Taintplosion() {
    }

    /** The original's short form: strength 3, size 10, 80 spots. */
    public static void blast(ServerLevel level, BlockPos at, boolean taintBiome, int chance) {
        blast(level, at, taintBiome, chance, 3.0F, 10, 80);
    }

    public static void blast(ServerLevel level, BlockPos at, boolean taintBiome, int chance, float strength, int size, int spots) {
        int odds = Math.max(1, chance);
        if (strength > 0) {
            level.explode(null, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, strength, Level.ExplosionInteraction.NONE);
        }
        RandomSource r = level.getRandom();
        for (int i = 0; i < spots; i++) {
            BlockPos p = at.offset(r.nextInt(size) - r.nextInt(size), r.nextInt(size) - r.nextInt(size), r.nextInt(size) - r.nextInt(size));
            if (!level.isLoaded(p)) {
                continue;
            }
            if (level.getBlockState(p).isAir()) {
                level.setBlock(p, p.getY() < at.getY() ? TTBlocks.FLUX_GOO.get().withFluxAmount(FLUX) : BlockFluxGas.gasBlockState(FLUX), 3);
            }
            if (taintBiome && r.nextInt(odds) == 0) {
                TaintBiomeManager.taintColumn(level, p);
            }
        }
    }
}
