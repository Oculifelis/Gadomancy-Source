package com.gadomancyawakened.golem;

import com.gadomancyawakened.aura.AuraPylonBlock;
import com.gadomancyawakened.aura.AuraPylonBlockEntity;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaCapabilities;
import com.leclowndu93150.thaumaturge.api.essentia.IEssentiaStorage;
import com.leclowndu93150.thaumaturge.api.golems.GolemHelper;
import com.leclowndu93150.thaumaturge.api.golems.IGolemAPI;
import com.leclowndu93150.thaumaturge.api.golems.seals.ISealBehavior;
import com.leclowndu93150.thaumaturge.api.golems.seals.ISealEntity;
import com.leclowndu93150.thaumaturge.api.golems.seals.SealArea;
import com.leclowndu93150.thaumaturge.api.golems.tasks.Task;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jspecify.annotations.Nullable;

/**
 * Pylon Tender seal, placed on the base of an Aura Pylon. Golems draw the pylon's aspect from jars in the seal's area
 * and carry it to the base, up to 8 points a trip, whenever the base has room.
 */
public final class PylonTenderBehavior implements ISealBehavior {
    private static final int SCAN_STAGGER = 23;
    private static final int TRIP = 8;
    private static final int XP = 1;

    /** Fetch task id to the jar it draws from. */
    private final Map<Integer, BlockPos> fetches = new HashMap<>();
    /** Pour task id to the trip it finishes. */
    private final Map<Integer, Trip> pours = new HashMap<>();
    private int clock;

    /** The jar leaves its essentia only when the golem reaches the base, so a trip that is broken off loses nothing. */
    private record Trip(UUID golem, BlockPos jar) {
    }

    @Override
    public void tick(ServerLevel level, ISealEntity seal) {
        if (!fetches.isEmpty() || !pours.isEmpty()) {
            return; // one trip at a time keeps two golems from overfilling the base
        }
        AuraPylonBlockEntity base = base(level, seal);
        Holder<IAspect> aspect = base == null ? null : base.aspect();
        if (aspect == null || room(base) <= 0) {
            return;
        }
        BlockPos cell = SealArea.cell(seal, clock++ + SCAN_STAGGER);
        if (cell.equals(seal.pos().pos()) || !level.hasChunkAt(cell) || stock(level, cell, aspect) <= 0) {
            return;
        }
        Task task = Task.atBlock(seal.pos(), cell);
        task.setPriority(seal.priority());
        GolemHelper.addGolemTask(level, task);
        fetches.put(task.id(), cell.immutable());
    }

    private static @Nullable AuraPylonBlockEntity base(Level level, ISealEntity seal) {
        return level.getBlockEntity(seal.pos().pos()) instanceof AuraPylonBlockEntity pylon
                && pylon.part() == AuraPylonBlock.Part.BASE ? pylon : null;
    }

    private static int room(AuraPylonBlockEntity base) {
        return AuraPylonBlockEntity.CAPACITY - base.getEssentiaAmount(Direction.DOWN);
    }

    private static int stock(Level level, BlockPos pos, Holder<IAspect> aspect) {
        IEssentiaStorage jar = level.getCapability(EssentiaCapabilities.STORAGE, pos, Direction.UP);
        return jar == null ? 0 : jar.amount(aspect);
    }

    @Override
    public boolean canPerform(ISealEntity seal, IGolemAPI golem, Task task) {
        Trip trip = pours.get(task.id());
        if (trip != null) {
            return trip.golem().equals(golem.asEntity().getUUID());
        }
        if (fetches.containsKey(task.id())) {
            return true;
        }
        task.end();
        return false;
    }

    @Override
    public boolean completeTask(ServerLevel level, ISealEntity seal, IGolemAPI golem, Task task) {
        task.end();
        AuraPylonBlockEntity base = base(level, seal);
        Holder<IAspect> aspect = base == null ? null : base.aspect();
        Trip trip = pours.remove(task.id());
        if (trip != null) {
            if (aspect != null && pour(level, base, aspect, trip.jar())) {
                golem.addRankXp(XP);
            }
            golem.swingArm();
            return true;
        }
        BlockPos jarPos = fetches.remove(task.id());
        if (jarPos == null || aspect == null || room(base) <= 0 || stock(level, jarPos, aspect) <= 0) {
            return true;
        }
        golem.swingArm();
        Task pour = Task.atBlock(seal.pos(), seal.pos().pos());
        pour.setPriority(seal.priority());
        pour.assignTo(golem.asEntity().getUUID());
        GolemHelper.addGolemTask(level, pour);
        pours.put(pour.id(), new Trip(golem.asEntity().getUUID(), jarPos));
        return true;
    }

    /** Moves one load of the base's own aspect, never more than the base has room for. */
    private static boolean pour(ServerLevel level, AuraPylonBlockEntity base, Holder<IAspect> aspect, BlockPos jarPos) {
        int want = Math.min(TRIP, room(base));
        if (want <= 0 || !level.hasChunkAt(jarPos)) {
            return false;
        }
        IEssentiaStorage jar = level.getCapability(EssentiaCapabilities.STORAGE, jarPos, Direction.UP);
        int got = 0;
        if (jar != null) {
            try (Transaction tx = Transaction.openRoot()) {
                got = jar.extract(aspect, want, tx);
                tx.commit();
            }
        }
        if (got > 0) {
            base.addEssentia(aspect, got, Direction.DOWN);
        }
        return got > 0;
    }

    @Override
    public void onTaskSuspended(ServerLevel level, ISealEntity seal, Task task) {
        fetches.remove(task.id());
        pours.remove(task.id());
    }
}
