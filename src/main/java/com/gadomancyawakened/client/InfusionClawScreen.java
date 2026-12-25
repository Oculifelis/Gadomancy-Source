package com.gadomancyawakened.client;

import com.gadomancyawakened.machine.InfusionClawMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Infusion Claw screen, in the packager's panels: the wand slot, shaded while the claw works, and the lock box. */
public class InfusionClawScreen extends AbstractContainerScreen<InfusionClawMenu> {
    private static final int LABEL = 0xFF3A2F24;
    private static final int WORKING = 0x80602020;
    private Button lock;

    public InfusionClawScreen(InfusionClawMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 166);
        inventoryLabelY = imageHeight - 94;
    }

    @Override
    protected void init() {
        super.init();
        lock = addRenderableWidget(Button.builder(Component.empty(), b -> {
            if (minecraft != null && minecraft.gameMode != null) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, menu.locked() ? 0 : 1);
            }
        }).bounds(leftPos + 8, topPos + 54, 14, 14).build());
        lock.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("gadomancyawakened.claw.keep_wand.tooltip")));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractBackground(g, mouseX, mouseY, a);
        int x = leftPos;
        int y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, ArcanePackagerScreen.EDGE_DARK);
        g.fill(x + 1, y + 1, x + imageWidth - 1, y + imageHeight - 1, ArcanePackagerScreen.EDGE_LIGHT);
        g.fill(x + 2, y + 2, x + imageWidth - 2, y + imageHeight - 2, ArcanePackagerScreen.PANEL);
        for (Slot slot : menu.slots) {
            g.fill(x + slot.x - 1, y + slot.y - 1, x + slot.x + 17, y + slot.y + 17, ArcanePackagerScreen.SLOT);
            g.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, ArcanePackagerScreen.SLOT_INNER);
        }
        if (menu.running()) {
            g.fill(x + 80, y + 32, x + 96, y + 48, WORKING);
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        super.extractLabels(g, mouseX, mouseY);
        g.text(font, Component.translatable("gadomancyawakened.claw.keep_wand"), 26, 57, LABEL, false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        lock.setMessage(Component.literal(menu.locked() ? "✓" : ""));
        super.extractRenderState(g, mouseX, mouseY, a);
    }
}
