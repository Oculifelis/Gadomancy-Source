package com.gadomancyawakened.golem;

import com.gadomancyawakened.GDDataMaps;
import com.gadomancyawakened.node.GrowingNodes;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import com.leclowndu93150.thaumaturge.api.golems.IGolemAPI;
import com.leclowndu93150.thaumaturge.api.golems.seals.ISealEntity;
import com.leclowndu93150.thaumaturge.api.golems.seals.SealPos;
import com.leclowndu93150.thaumaturge.api.golems.tasks.Task;
import com.leclowndu93150.thaumaturge.content.golem.EntityThaumaturgeGolem;
import com.leclowndu93150.thaumaturge.content.golem.seals.SealHandler;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.jetbrains.annotations.Nullable;

/**
 * Essentia a golem is carrying for an Essentia Fill seal. It is saved with the golem, so a trip cut short by a restart
 * is finished afterwards. A load with no seal, or whose seal is gone, goes back to an Essentia Draw seal.
 */
public record CarriedEssentia(ResourceKey<IAspect> aspect, int amount, Optional<SealPos> target) {
    /** How far from a seal its golems and its partner seals may be. */
    static final int RANGE = 32;
    private static final int DEFAULT_LOAD = 31;

    static final Codec<CarriedEssentia> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceKey.codec(IAspect.REGISTRY_KEY).fieldOf("aspect").forGetter(CarriedEssentia::aspect),
            Codec.intRange(0, Integer.MAX_VALUE).fieldOf("amount").forGetter(CarriedEssentia::amount),
            SealPos.CODEC.optionalFieldOf("target").forGetter(CarriedEssentia::target)).apply(i, CarriedEssentia::new));

    private static final CarriedEssentia NOTHING = new CarriedEssentia(
            ResourceKey.create(IAspect.REGISTRY_KEY, ResourceLocation.parse("thaumaturge:aqua")), 0, Optional.empty());

    /** Always registered, so golems keep their load in a world where the seals are switched off for a while. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<CarriedEssentia>> TYPE = GrowingNodes.ATTACHMENTS.register(
            "carried_essentia", () -> AttachmentType.builder(() -> NOTHING).serialize(CODEC.fieldOf("load").codec()).build());

    static void init() {
    }

    public static @Nullable CarriedEssentia of(Entity golem) {
        CarriedEssentia load = golem.getExistingData(TYPE).orElse(null);
        return load == null || load.amount <= 0 ? null : load;
    }

    static void set(Entity golem, ResourceKey<IAspect> aspect, int amount, Optional<SealPos> target) {
        if (amount <= 0) {
            golem.removeData(TYPE);
        } else {
            golem.setData(TYPE, new CarriedEssentia(aspect, amount, target));
        }
    }

    /** What a golem of this build carries in one trip, from the {@code golem_essentia_load} data map. */
    static int capacity(ServerLevel level, IGolemAPI golem) {
        var material = golem.properties().material();
        if (material == null) {
            return DEFAULT_LOAD;
        }
        Integer load = GDDataMaps.golemEssentiaLoad(level.registryAccess(), material);
        return load == null ? DEFAULT_LOAD : load;
    }

    @Nullable Holder<IAspect> holder(ServerLevel level) {
        return level.registryAccess().lookupOrThrow(IAspect.REGISTRY_KEY).get(aspect).orElse(null);
    }

    boolean isFor(ISealEntity seal) {
        return target.isPresent() && target.get().equals(seal.pos());
    }

    /** True when no seal this golem can work for is waiting for the load. A seal in an unloaded chunk still counts as waiting. */
    boolean isStray(ServerLevel level, IGolemAPI golem) {
        if (target.isEmpty()) {
            return true;
        }
        BlockPos at = target.get().pos();
        if (!level.hasChunkAt(at)) {
            return false;
        }
        ISealEntity seal = SealHandler.getSealEntity(level, target.get());
        return seal == null || !mayServe(golem, seal) || !reaches(golem, at);
    }

    /** Whether the block lies in the golem's home area. Golems take no work outside it. */
    static boolean reaches(IGolemAPI golem, BlockPos at) {
        return !(golem.asEntity() instanceof Mob mob) || mob.isWithinRestriction(at);
    }

    /** The load of the golem a task was given to, or null when that golem is gone or carries nothing. */
    static @Nullable CarriedEssentia ofAssigned(ServerLevel level, Task task) {
        Entity golem = task.assignedGolem() == null ? null : level.getEntity(task.assignedGolem());
        return golem == null || !golem.isAlive() ? null : of(golem);
    }

    /** Loaded golems near the seal that carry essentia and may work for it. */
    static List<EntityThaumaturgeGolem> carriers(ServerLevel level, ISealEntity seal) {
        return workers(level, seal, golem -> of(golem) != null);
    }

    static List<EntityThaumaturgeGolem> workers(ServerLevel level, ISealEntity seal, Predicate<EntityThaumaturgeGolem> which) {
        return level.getEntitiesOfClass(EntityThaumaturgeGolem.class, new AABB(seal.pos().pos()).inflate(RANGE),
                golem -> golem.isAlive() && mayServe(golem, seal) && which.test(golem));
    }

    private static boolean mayServe(IGolemAPI golem, ISealEntity seal) {
        boolean owned = Objects.equals(golem.ownerIdentity().orElse(null), seal.owner());
        return (owned || !seal.isLocked()) && (golem.color() == 0 || seal.color() == 0 || golem.color() == seal.color());
    }

    /** A golem that dies or is picked up spills its load as flux, as a broken jar does. */
    static void onLeave(EntityLeaveLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof EntityThaumaturgeGolem golem)) {
            return;
        }
        Entity.RemovalReason reason = golem.getRemovalReason();
        if (reason != Entity.RemovalReason.KILLED && reason != Entity.RemovalReason.DISCARDED) {
            return;
        }
        CarriedEssentia load = of(golem);
        if (load != null) {
            BlockPos at = golem.blockPosition();
            golem.removeData(TYPE);
            AuraHelper.addFlux(level, at, load.amount);
        }
    }
}
