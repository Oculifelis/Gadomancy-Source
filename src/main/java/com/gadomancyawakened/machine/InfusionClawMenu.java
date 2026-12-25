package com.gadomancyawakened.machine;

import com.gadomancyawakened.GDRegistry;
import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Infusion Claw menu, after the original's: one wand slot, closed while the claw works, and the "keep usable wand" lock
 * (button 0 off, 1 on).
 */
public class InfusionClawMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public InfusionClawMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(1), new SimpleContainerData(2));
    }

    InfusionClawMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(GDRegistry.INFUSION_CLAW_MENU.get(), id);
        this.container = container;
        this.data = data;
        addSlot(new Slot(container, 0, 80, 32) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return !running() && stack.getItem() instanceof ItemWand;
            }

            @Override
            public boolean mayPickup(Player player) {
                return !running();
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, 142));
        }
        addDataSlots(data);
    }

    public boolean running() {
        return data.get(0) != 0;
    }

    public boolean locked() {
        return data.get(1) != 0;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (!(container instanceof InfusionClawBlockEntity claw) || id < 0 || id > 1) {
            return false;
        }
        claw.setLocked(id == 1);
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem() || running()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (!(index == 0 ? moveItemStackTo(stack, 1, slots.size(), true) : moveItemStackTo(stack, 0, 1, false))) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }
}
