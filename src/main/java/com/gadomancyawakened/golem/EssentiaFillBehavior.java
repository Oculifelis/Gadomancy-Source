package com.gadomancyawakened.golem;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.golems.GolemHelper;
import com.leclowndu93150.thaumaturge.api.golems.IGolemAPI;
import com.leclowndu93150.thaumaturge.api.golems.seals.ISealBehavior;
import com.leclowndu93150.thaumaturge.api.golems.seals.ISealEntity;
import com.leclowndu93150.thaumaturge.api.golems.tasks.Task;
import com.leclowndu93150.thaumaturge.content.essentia.jar.AbstractBlockEntityJar;
import com.leclowndu93150.thaumaturge.content.golem.EntityThaumaturgeGolem;
import com.leclowndu93150.thaumaturge.content.golem.seals.SealEntity;
import com.leclowndu93150.thaumaturge.content.golem.seals.SealHandler;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.Nullable;

/**
 * Essentia Fill seal, placed on a jar. While the jar has room, one golem at a time draws the wanted essentia at an
 * Essentia Draw seal of the same owner and colour and pours it in. The aspect comes from the seal's filter, else the
 * jar's label, else whatever the jar already holds. Only what fits is drawn, and what no longer fits on arrival stays
 * with the golem and goes back to a Draw seal.
 */
public final class EssentiaFillBehavior implements ISealBehavior {
    private static final int INTERVAL = 20;
    private static final int XP = 1;

    /** The one trip under way: a fetch from {@code source}, or a pour when {@code source} is null. */
    private record Trip(Task task, Holder<IAspect> aspect, @Nullable BlockPos source) {
    }

    private @Nullable Trip trip;

    @Override
    public void tick(ServerLevel level, ISealEntity seal) {
        if (level.getGameTime() % INTERVAL != 0 || trip != null && underWay(level, seal, trip)) {
            return; // one trip at a time keeps two golems from fetching for the same room
        }
        if (trip != null) {
            trip.task.end();
            trip = null;
        }
        BlockPos jar = seal.pos().pos();
        for (EntityThaumaturgeGolem golem : CarriedEssentia.carriers(level, seal)) {
            CarriedEssentia load = CarriedEssentia.of(golem);
            Holder<IAspect> aspect = load.isFor(seal) ? load.holder(level) : null;
            if (aspect == null) {
                continue;
            }
            if (CarriedEssentia.reaches(golem, jar) && EssentiaStores.room(level, jar, aspect, load.amount()) > 0) {
                pour(level, seal, golem, aspect);
                return;
            }
            CarriedEssentia.set(golem, load.aspect(), load.amount(), Optional.empty());
        }
        List<Holder<IAspect>> wanted = wanted(level, seal);
        wanted.removeIf(aspect -> EssentiaStores.room(level, jar, aspect, 1) <= 0);
        if (wanted.isEmpty()) {
            return;
        }
        List<EntityThaumaturgeGolem> free = CarriedEssentia.workers(level, seal,
                golem -> CarriedEssentia.of(golem) == null && CarriedEssentia.reaches(golem, jar));
        // A block that a golem nearby can reach comes first, so one out of reach does not hold up the rest.
        if (!fetch(level, seal, wanted, at -> free.stream().anyMatch(golem -> CarriedEssentia.reaches(golem, at)))) {
            fetch(level, seal, wanted, at -> true);
        }
    }

    private boolean fetch(ServerLevel level, ISealEntity seal, List<Holder<IAspect>> wanted, Predicate<BlockPos> reachable) {
        for (Holder<IAspect> aspect : wanted) {
            BlockPos source = source(level, seal, aspect, reachable);
            if (source != null) {
                Task task = Task.atBlock(seal.pos(), source);
                task.setPriority(seal.priority());
                GolemHelper.addGolemTask(level, task);
                trip = new Trip(task, aspect, source);
                return true;
            }
        }
        return false;
    }

    /** False once the task is over, or its golem is gone, can no longer reach the jar or has lost the load. */
    private static boolean underWay(ServerLevel level, ISealEntity seal, Trip trip) {
        if (trip.task.isEnded()) {
            return false;
        }
        if (trip.source != null) {
            UUID claimant = trip.task.isClaimed() ? trip.task.claimant() : null;
            return claimant == null || level.getEntity(claimant) instanceof EntityThaumaturgeGolem golem && golem.isAlive();
        }
        CarriedEssentia load = CarriedEssentia.ofAssigned(level, trip.task);
        return load != null && load.isFor(seal) && level.getEntity(trip.task.assignedGolem()) instanceof EntityThaumaturgeGolem golem
                && CarriedEssentia.reaches(golem, seal.pos().pos());
    }

    private void pour(ServerLevel level, ISealEntity seal, EntityThaumaturgeGolem golem, Holder<IAspect> aspect) {
        Task task = Task.atBlock(seal.pos(), seal.pos().pos());
        task.setPriority(seal.priority());
        task.assignTo(golem.getUUID());
        GolemHelper.addGolemTask(level, task);
        trip = new Trip(task, aspect, null);
    }

    /** The aspects this seal asks for, in order. */
    private static List<Holder<IAspect>> wanted(ServerLevel level, ISealEntity seal) {
        EssentiaFilter filter = EssentiaFilter.of(seal);
        if (filter.picks()) {
            return new ArrayList<>(filter.listed());
        }
        if (!(level.getBlockEntity(seal.pos().pos()) instanceof AbstractBlockEntityJar jar)) {
            return new ArrayList<>();
        }
        ResourceKey<IAspect> key = jar.aspectFilterKey() != null ? jar.aspectFilterKey() : jar.aspectKey();
        Holder<IAspect> aspect = key == null ? null : level.registryAccess().lookupOrThrow(IAspect.REGISTRY_KEY).get(key).orElse(null);
        return aspect == null || !filter.allows(aspect) ? new ArrayList<>() : new ArrayList<>(List.of(aspect));
    }

    /** The nearest block a Draw seal of the same owner and colour offers the aspect from. */
    private static @Nullable BlockPos source(ServerLevel level, ISealEntity seal, Holder<IAspect> aspect, Predicate<BlockPos> reachable) {
        BlockPos jar = seal.pos().pos();
        return SealHandler.getSealsInRange(level, jar, CarriedEssentia.RANGE).stream()
                .filter(draw -> offers(level, seal, draw, aspect))
                .map(draw -> draw.pos().pos())
                .filter(reachable)
                .min(Comparator.comparingDouble(pos -> pos.distSqr(jar)))
                .orElse(null);
    }

    private static boolean offers(ServerLevel level, ISealEntity seal, SealEntity draw, Holder<IAspect> aspect) {
        BlockPos at = draw.pos().pos();
        return draw.behavior() instanceof EssentiaDrawBehavior && !at.equals(seal.pos().pos())
                && Objects.equals(draw.owner(), seal.owner()) && draw.color() == seal.color()
                && level.hasChunkAt(at) && !draw.isStoppedByRedstone(level)
                && EssentiaFilter.of(draw).allows(aspect) && EssentiaStores.stock(level, at, aspect) > 0;
    }

    @Override
    public boolean canPerform(ISealEntity seal, IGolemAPI golem, Task task) {
        if (trip == null || trip.task.id() != task.id()) {
            task.end();
            return false;
        }
        CarriedEssentia load = CarriedEssentia.of(golem.asEntity());
        if (trip.source != null) {
            return load == null && CarriedEssentia.reaches(golem, seal.pos().pos()); // never fetch what it cannot deliver
        }
        UUID carrier = task.assignedGolem();
        return golem.asEntity().getUUID().equals(carrier) && load != null && load.isFor(seal);
    }

    @Override
    public boolean completeTask(ServerLevel level, ISealEntity seal, IGolemAPI golem, Task task) {
        task.end();
        Trip done = trip;
        trip = null;
        if (done == null || done.task.id() != task.id()) {
            return true;
        }
        BlockPos jar = seal.pos().pos();
        CarriedEssentia load = CarriedEssentia.of(golem.asEntity());
        if (done.source == null) {
            if (load != null && load.isFor(seal)) {
                int room = EssentiaStores.room(level, jar, done.aspect, load.amount());
                int went = room <= 0 ? 0 : EssentiaStores.put(level, jar, done.aspect, room, false);
                CarriedEssentia.set(golem.asEntity(), load.aspect(), load.amount() - went, Optional.empty());
                if (went > 0) {
                    golem.addRankXp(XP);
                }
                golem.swingArm();
            }
            return true;
        }
        ResourceKey<IAspect> key = done.aspect.unwrapKey().orElse(null);
        // The Draw seal may have been taken off or stopped while the golem walked.
        if (load != null || key == null || !CarriedEssentia.reaches(golem, jar)
                || SealHandler.getSealsInRange(level, done.source, 0).stream().noneMatch(draw -> offers(level, seal, draw, done.aspect))) {
            return true;
        }
        int want = EssentiaStores.room(level, jar, done.aspect, CarriedEssentia.capacity(level, golem));
        int got = want <= 0 ? 0 : EssentiaStores.take(level, done.source, done.aspect, want, false);
        if (got > 0) {
            CarriedEssentia.set(golem.asEntity(), key, got, Optional.of(seal.pos()));
            golem.swingArm();
            pour(level, seal, (EntityThaumaturgeGolem) golem.asEntity(), done.aspect);
        }
        return true;
    }

    @Override
    public void onTaskSuspended(ServerLevel level, ISealEntity seal, Task task) {
        if (trip != null && trip.task.id() == task.id()) {
            trip = null;
        }
    }
}
