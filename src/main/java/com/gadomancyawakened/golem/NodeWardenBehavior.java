package com.gadomancyawakened.golem;

import com.leclowndu93150.thaumaturge.api.golems.GolemHelper;
import com.leclowndu93150.thaumaturge.api.golems.IGolemAPI;
import com.leclowndu93150.thaumaturge.api.golems.seals.ISealBehavior;
import com.leclowndu93150.thaumaturge.api.golems.seals.ISealEntity;
import com.leclowndu93150.thaumaturge.api.golems.tasks.Task;
import com.leclowndu93150.thaumaturge.content.aura.node.BlockEntityNode;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Node Warden seal, placed on an aura node. While a golem stands watch the node is warded: other drainers (vortex
 * pulls, wand drains and the like) are turned away and only the seal's owner may draw from it. The watch lapses ten
 * seconds after the last golem finishes its round.
 */
public final class NodeWardenBehavior implements ISealBehavior {
    public static final int WATCH_TICKS = 200;
    private static final int XP = 1;

    private record Ward(long until, UUID owner) {
    }

    private static final Map<Level, Map<BlockPos, Ward>> WARDS = new WeakHashMap<>();

    private int task = -1;

    /** The owner of an active ward on this node, or null when it is not warded. */
    public static @Nullable UUID warden(Level level, BlockPos node) {
        if (!(level instanceof ServerLevel)) return null;
        Map<BlockPos, Ward> wards = WARDS.get(level);
        Ward ward = wards == null ? null : wards.get(node);
        if (ward == null) {
            return null;
        }
        if (ward.until < level.getGameTime()) {
            wards.remove(node);
            return null;
        }
        return ward.owner;
    }

    public static boolean warded(Level level, BlockPos node) {
        return warden(level, node) != null;
    }

    @Override
    public void tick(ServerLevel level, ISealEntity seal) {
        if (task >= 0) {
            return;
        }
        BlockPos node = seal.pos().pos();
        if (!(level.getBlockEntity(node) instanceof BlockEntityNode)) {
            return;
        }
        Ward ward = WARDS.getOrDefault(level, Map.of()).get(node);
        if (ward != null && ward.until - level.getGameTime() > WATCH_TICKS / 2) {
            return; // still well covered
        }
        Task watch = Task.atBlock(seal.pos(), node);
        watch.setPriority(seal.priority());
        GolemHelper.addGolemTask(level, watch);
        task = watch.id();
    }

    @Override
    public boolean canPerform(ISealEntity seal, IGolemAPI golem, Task t) {
        if (t.id() == task) {
            return true;
        }
        t.end();
        return false;
    }

    @Override
    public boolean completeTask(ServerLevel level, ISealEntity seal, IGolemAPI golem, Task t) {
        t.end();
        task = -1;
        BlockPos node = seal.pos().pos();
        if (level.getBlockEntity(node) instanceof BlockEntityNode) {
            WARDS.computeIfAbsent(level, k -> new HashMap<>())
                    .put(node.immutable(), new Ward(level.getGameTime() + WATCH_TICKS, seal.owner()));
            golem.swingArm();
            golem.addRankXp(XP);
        }
        return true;
    }

    @Override
    public void onTaskSuspended(ServerLevel level, ISealEntity seal, Task t) {
        if (t.id() == task) {
            task = -1;
        }
    }

    @Override
    public void onRemoved(ServerLevel level, ISealEntity seal) {
        Map<BlockPos, Ward> wards = WARDS.get(level);
        if (wards != null) {
            wards.remove(seal.pos().pos());
        }
    }
}
