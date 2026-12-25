package com.gadomancyawakened.block;

import com.gadomancyawakened.GDRegistry;
import java.lang.ref.WeakReference;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.jspecify.annotations.Nullable;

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

    // Overlapping droppers must see the same pending extraction from an item entity.
    private static final Map<ItemEntity, EntitySlot> WORLD_SLOTS = new WeakHashMap<>();

    private static final class EntitySlot extends ItemStacksResourceHandler {
        private final WeakReference<ItemEntity> entity;
        private ItemStack observed = ItemStack.EMPTY;

        EntitySlot(ItemEntity entity) {
            super(1);
            this.entity = new WeakReference<>(entity);
        }

        void refresh(ItemStack actual) {
            // During a transaction the entity still has its last committed stack.
            if (!ItemStack.matches(observed, actual)) {
                observed = actual.copy();
                stacks.set(0, observed);
            }
        }

        @Override
        protected void onContentsChanged(int index, ItemStack before) {
            ItemEntity item = entity.get();
            if (item != null && item.isAlive()) {
                observed = stacks.get(0).copy();
                if (observed.isEmpty()) item.discard();
                else item.setItem(observed.copy());
            }
        }
    }

    private final class Slots extends ItemStacksResourceHandler {
        Slots() {
            super(SLOTS);
        }

        private @Nullable EntitySlot worldSlot(int index) {
            ItemEntity item = bound[index];
            if (item == null || !item.isAlive()) return null;
            EntitySlot slot = WORLD_SLOTS.computeIfAbsent(item, EntitySlot::new);
            slot.refresh(item.getItem());
            return slot;
        }

        @Override
        public ItemResource getResource(int index) {
            EntitySlot slot = worldSlot(index);
            return slot == null ? super.getResource(index) : slot.getResource(0);
        }

        @Override
        public long getAmountAsLong(int index) {
            EntitySlot slot = worldSlot(index);
            return slot == null ? super.getAmountAsLong(index) : slot.getAmountAsLong(0);
        }

        @Override
        public int insert(int index, ItemResource resource, int amount, TransactionContext tx) {
            EntitySlot slot = worldSlot(index);
            return slot == null ? super.insert(index, resource, amount, tx) : slot.insert(0, resource, amount, tx);
        }

        @Override
        public int extract(int index, ItemResource resource, int amount, TransactionContext tx) {
            EntitySlot slot = worldSlot(index);
            return slot == null ? super.extract(index, resource, amount, tx) : slot.extract(0, resource, amount, tx);
        }

        @Override
        protected void onContentsChanged(int index, ItemStack before) {
            ItemStack inserted = stacks.get(index);
            if (!inserted.isEmpty()) {
                bound[index] = drop(inserted);
                stacks.set(index, ItemStack.EMPTY);
            }
        }
    }

    public ArcaneDropperBlockEntity(BlockPos pos, BlockState state) {
        super(GDRegistry.ARCANE_DROPPER_BE.get(), pos, state);
    }

    public ResourceHandler<ItemResource> handler() {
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
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        placer = input.read("placer", UUIDUtil.CODEC).orElse(null);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.storeNullable("placer", UUIDUtil.CODEC, placer);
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
