package com.gadomancyawakened.machine;

import com.leclowndu93150.thaumaturge.content.infusion.BlockEntityInfusionMatrix;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Something the Infusion Claw can work on: the block right below it. Another mod can {@link #register} its own. */
public interface ClawTarget {
    List<ClawTarget> TARGETS = new CopyOnWriteArrayList<>();

    static void register(ClawTarget target) {
        TARGETS.add(target);
    }

    static @Nullable ClawTarget at(Level level, BlockPos pos) {
        for (ClawTarget target : TARGETS) {
            if (target.matches(level, pos)) {
                return target;
            }
        }
        return null;
    }

    boolean matches(Level level, BlockPos pos);

    /** Whether a strike takes vis from the claw's wand. */
    default boolean costsVis() {
        return true;
    }

    /** Whether it is at work now, for the claw's comparator and to tell whether a strike started something. */
    default boolean working(Level level, BlockPos pos) {
        return false;
    }

    /** One strike in the name of {@code player}, who has the owner's research but may be a stand-in for an owner who is offline. */
    void strike(ServerLevel level, BlockPos pos, ItemStack wand, ServerPlayer player);

    /** Makes what the strike started less stable by this much. */
    default void unsettle(ServerLevel level, BlockPos pos, int amount) {
    }

    /** The runic matrix: the strike is a wand used on it. */
    ClawTarget MATRIX = new ClawTarget() {
        @Override
        public boolean matches(Level level, BlockPos pos) {
            return level.getBlockEntity(pos) instanceof BlockEntityInfusionMatrix;
        }

        @Override
        public boolean working(Level level, BlockPos pos) {
            return level.getBlockEntity(pos) instanceof BlockEntityInfusionMatrix matrix && matrix.isCrafting();
        }

        @Override
        public void strike(ServerLevel level, BlockPos pos, ItemStack wand, ServerPlayer player) {
            if (level.getBlockEntity(pos) instanceof BlockEntityInfusionMatrix matrix) {
                matrix.onCasterRightClick(level, wand, player, pos, Direction.UP, InteractionHand.MAIN_HAND);
            }
        }

        @Override
        public void unsettle(ServerLevel level, BlockPos pos, int amount) {
            if (level.getBlockEntity(pos) instanceof BlockEntityInfusionMatrix matrix) {
                InfusionClawBlockEntity.addInstability(level, matrix, amount);
            }
        }
    };
}
