package com.gadomancyawakened.golem;

import com.gadomancyawakened.machine.ArcanePackageItem;
import com.gadomancyawakened.machine.ArcanePackagerBlockEntity;
import com.leclowndu93150.thaumaturge.api.golems.GolemHelper;
import com.leclowndu93150.thaumaturge.api.golems.IGolemAPI;
import com.leclowndu93150.thaumaturge.api.golems.seals.ISealBehavior;
import com.leclowndu93150.thaumaturge.api.golems.seals.ISealEntity;
import com.leclowndu93150.thaumaturge.api.golems.seals.SealArea;
import com.leclowndu93150.thaumaturge.api.golems.tasks.Task;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/**
 * Courier seal, placed on the container that should receive goods. Golems take finished Arcane Packages out of the
 * Arcane Packagers in the seal's area, carry them home and unpack them into the container. Whatever does not fit is
 * dropped beside it.
 */
public final class CourierBehavior implements ISealBehavior {
    private static final int SCAN_STAGGER = 17;
    private static final int XP = 1;

    /** Pickup task id to the packager it collects from. */
    private final Map<Integer, BlockPos> pickups = new HashMap<>();
    /** Delivery task id to the golem carrying the package. */
    private final Map<Integer, UUID> deliveries = new HashMap<>();
    private int clock;

    @Override
    public void tick(ServerLevel level, ISealEntity seal) {
        BlockPos cell = SealArea.cell(seal, clock++ + SCAN_STAGGER);
        if (!level.hasChunkAt(cell) || pickups.containsValue(cell) || !hasPackage(level, cell)) {
            return;
        }
        Task task = Task.atBlock(seal.pos(), cell);
        task.setPriority(seal.priority());
        GolemHelper.addGolemTask(level, task);
        pickups.put(task.id(), cell.immutable());
    }

    private static boolean hasPackage(ServerLevel level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof ArcanePackagerBlockEntity packager
                && packager.getItem(ArcanePackagerBlockEntity.OUTPUT).getItem() instanceof ArcanePackageItem;
    }

    @Override
    public boolean canPerform(ISealEntity seal, IGolemAPI golem, Task task) {
        UUID carrier = deliveries.get(task.id());
        if (carrier != null) {
            return carrier.equals(golem.asEntity().getUUID());
        }
        BlockPos at = pickups.get(task.id());
        if (at != null && golem.level() instanceof ServerLevel level && hasPackage(level, at)) {
            ItemStack out = ((ArcanePackagerBlockEntity) level.getBlockEntity(at)).getItem(ArcanePackagerBlockEntity.OUTPUT);
            return golem.hands().room(out) > 0;
        }
        task.end();
        return false;
    }

    @Override
    public boolean completeTask(ServerLevel level, ISealEntity seal, IGolemAPI golem, Task task) {
        if (deliveries.remove(task.id()) != null) {
            deliver(level, seal, golem);
            task.end();
            return true;
        }
        BlockPos at = pickups.remove(task.id());
        task.end();
        if (at == null || !(level.getBlockEntity(at) instanceof ArcanePackagerBlockEntity packager)) {
            return true;
        }
        ItemStack out = packager.getItem(ArcanePackagerBlockEntity.OUTPUT);
        if (!(out.getItem() instanceof ArcanePackageItem) || golem.hands().room(out) <= 0) {
            return true;
        }
        ItemStack left = golem.hands().hold(out.copy());
        packager.setItem(ArcanePackagerBlockEntity.OUTPUT, left);
        packager.setChanged();
        golem.swingArm();
        Task home = Task.atBlock(seal.pos(), seal.pos().pos());
        home.setPriority(seal.priority());
        home.assignTo(golem.asEntity().getUUID());
        GolemHelper.addGolemTask(level, home);
        deliveries.put(home.id(), golem.asEntity().getUUID());
        return true;
    }

    /** Unpacks every package the golem holds into the home container, dropping what does not fit. */
    private static void deliver(ServerLevel level, ISealEntity seal, IGolemAPI golem) {
        BlockPos home = seal.pos().pos();
        ResourceHandler<ItemResource> chest = level.getCapability(Capabilities.Item.BLOCK, home, seal.pos().face());
        for (ItemStack held : List.copyOf(golem.hands().contents())) {
            if (!(held.getItem() instanceof ArcanePackageItem)) {
                continue;
            }
            ItemStack taken = golem.hands().release(held.copy());
            if (taken.isEmpty()) {
                continue;
            }
            for (int n = 0; n < taken.getCount(); n++) {
                taken.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItemCopyStream()
                        .forEach(stack -> store(level, home, chest, stack));
            }
            golem.addRankXp(XP);
        }
        golem.swingArm();
    }

    private static void store(ServerLevel level, BlockPos home, ResourceHandler<ItemResource> chest, ItemStack stack) {
        int moved = 0;
        if (chest != null) {
            try (Transaction tx = Transaction.openRoot()) {
                moved = ResourceHandlerUtil.insertStacking(chest, ItemResource.of(stack), stack.getCount(), tx);
                tx.commit();
            }
        }
        if (moved < stack.getCount()) {
            Containers.dropItemStack(level, home.getX() + 0.5, home.getY() + 1.0, home.getZ() + 0.5,
                    stack.copyWithCount(stack.getCount() - moved));
        }
    }

    @Override
    public void onTaskSuspended(ServerLevel level, ISealEntity seal, Task task) {
        pickups.remove(task.id());
        UUID carrier = deliveries.remove(task.id());
        if (carrier != null && level.getEntity(carrier) instanceof net.minecraft.world.entity.Entity golem) {
            // The carrier was pulled away: its package stays in hand and is unpacked on its next delivery task.
            Task again = Task.atBlock(seal.pos(), seal.pos().pos());
            again.setPriority(seal.priority());
            again.assignTo(carrier);
            GolemHelper.addGolemTask(level, again);
            deliveries.put(again.id(), carrier);
        }
    }
}
