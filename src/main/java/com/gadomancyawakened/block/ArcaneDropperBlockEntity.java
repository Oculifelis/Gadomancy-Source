package com.gadomancyawakened.block;

import com.gadomancyawakened.GDRegistry;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

/**
 * Arcane Dropper: the dropped items in the 3x3x3 area two blocks in front of it act as its inventory. Pipes, hoppers
 * and golems can take items from that area, and anything put in is dropped out of the dropper's face. One slot per
 * item entity (up to 27) plus ten empty slots for insertion, as in the original.
 *
 * <p>Dropped items count as thrown by whoever placed the dropper while that player is online, so a crucible brews
 * them with that player's research.
 */
public class ArcaneDropperBlockEntity extends BlockEntity {
    static final int ENTITY_SLOTS = 27;
    static final int SLOTS = ENTITY_SLOTS + 10;

    private final @Nullable ItemEntity[] bound = new ItemEntity[SLOTS];
    private int signal;
    private @Nullable UUID placer;

    private final Slots handler = new Slots();

    private final class Slots extends ItemStackHandler {
        Slots() {
            super(SLOTS);
        }

        ItemStack raw(int index) {
            return stacks.get(index);
        }

        void setQuietly(int index, ItemStack stack) {
            stacks.set(index, stack);
        }

        @Override
        public ItemStack getStackInSlot(int index) {
            refresh(index);
            return super.getStackInSlot(index);
        }

        @Override
        public ItemStack insertItem(int index, ItemStack stack, boolean simulate) {
            refresh(index);
            return super.insertItem(index, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int index, int amount, boolean simulate) {
            refresh(index);
            return super.extractItem(index, amount, simulate);
        }

        @Override
        protected void onContentsChanged(int index) {
            applyToWorld(index, stacks.get(index));
        }
    }

    public ArcaneDropperBlockEntity(BlockPos pos, BlockState state) {
        super(GDRegistry.ARCANE_DROPPER_BE.get(), pos, state);
    }

    public IItemHandler handler() {
        return handler;
    }

    int signal() {
        return signal;
    }

    private Direction facing() {
        return getBlockState().getValue(ArcaneDropperBlock.FACING);
    }

    /** The 3x3x3 area centred two blocks in front of the dropper. */
    public AABB area() {
        Vec3 centre = Vec3.atCenterOf(worldPosition.relative(facing(), 2));
        return AABB.ofSize(centre, 3, 3, 3);
    }

    public void setPlacer(@Nullable UUID player) {
        placer = player;
        setChanged();
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        placer = tag.hasUUID("placer") ? tag.getUUID("placer") : null;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (placer != null) {
            tag.putUUID("placer", placer);
        }
    }

    /** Brings one slot back in line with its item entity, which may have been picked up or merged since. */
    private void refresh(int index) {
        ItemEntity entity = bound[index];
        if (entity == null) {
            return;
        }
        if (entity.isRemoved() || entity.getItem().isEmpty()) {
            bound[index] = null;
            setSlot(index, ItemStack.EMPTY);
        } else if (!ItemStack.matches(entity.getItem(), handler.raw(index))) {
            setSlot(index, entity.getItem());
        }
    }

    private void setSlot(int index, ItemStack stack) {
        handler.setQuietly(index, stack.copy());
    }

    /** A committed change to a slot: shrink, grow or remove its item entity, or drop a new one out of the face. */
    private void applyToWorld(int index, ItemStack now) {
        if (level == null || level.isClientSide()) {
            return;
        }
        ItemEntity entity = bound[index];
        boolean alive = entity != null && !entity.isRemoved();
        if (now.isEmpty()) {
            if (alive) {
                entity.discard();
            }
            bound[index] = null;
        } else if (alive && ItemStack.isSameItemSameComponents(entity.getItem(), now)) {
            entity.setItem(now.copy());
        } else {
            if (alive) {
                entity.discard();
            }
            bound[index] = drop(now.copy());
        }
        setChanged();
    }

    private ItemEntity drop(ItemStack stack) {
        Direction side = facing();
        Vec3 at = Vec3.atCenterOf(worldPosition).add(side.getStepX() * 0.5, side.getStepY() * 0.5 - 0.25, side.getStepZ() * 0.5);
        ItemEntity entity = new ItemEntity(level, at.x, at.y, at.z, stack);
        entity.setDeltaMovement(side.getStepX() * 0.1, side.getStepY() * 0.1, side.getStepZ() * 0.1);
        entity.setPickUpDelay(3);
        if (placer != null && level instanceof ServerLevel server) {
            ServerPlayer online = server.getServer().getPlayerList().getPlayer(placer);
            if (online != null) {
                entity.setThrower(online);
            }
        }
        level.addFreshEntity(entity);
        return entity;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ArcaneDropperBlockEntity be) {
        List<ItemEntity> found = level.getEntitiesOfClass(ItemEntity.class, be.area(), Entity::isAlive);
        float fill = 0;
        for (int i = 0; i < SLOTS; i++) {
            ItemEntity entity = i < ENTITY_SLOTS && i < found.size() ? found.get(i) : null;
            be.bound[i] = entity;
            ItemStack stack = entity == null ? ItemStack.EMPTY : entity.getItem();
            be.setSlot(i, stack);
            if (!stack.isEmpty()) {
                fill += stack.getCount() / (float) stack.getMaxStackSize();
            }
        }
        int newSignal = fill <= 0 ? 0 : 1 + (int) (fill / SLOTS * 14);
        if (newSignal != be.signal) {
            be.signal = newSignal;
            level.updateNeighbourForOutputSignal(pos, state.getBlock());
        }
    }
}
