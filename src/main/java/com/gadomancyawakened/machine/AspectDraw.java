package com.gadomancyawakened.machine;

import com.leclowndu93150.thaumaturge.api.aspect.AspectCapabilities;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.IAspectSource;
import com.leclowndu93150.thaumaturge.content.effect.EffectDispatch;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

/** Takes essentia out of jars and other sources near a machine, as the original's machines did without tubes. */
final class AspectDraw {
    private AspectDraw() {
    }

    /** Takes one of {@code aspect} from the first source within {@code range} blocks that has it. */
    static boolean one(ServerLevel level, BlockPos pos, int range, Holder<IAspect> aspect) {
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-range, -range, -range), pos.offset(range, range, range))) {
            if (!level.isLoaded(p) || !level.getBlockState(p).hasBlockEntity()
                    || !(level.getCapability(AspectCapabilities.CONTAINER, p, null) instanceof IAspectSource source)
                    || source.isBlocked() || !source.drain(aspect, 1)) {
                continue;
            }
            BlockEntity be = level.getBlockEntity(p);
            if (be != null) {
                be.setChanged();
            }
            EffectDispatch.spawnEssentiaStream(level, Vec3.atCenterOf(p), Vec3.atCenterOf(pos), aspect.value().color(), 0);
            return true;
        }
        return false;
    }
}
