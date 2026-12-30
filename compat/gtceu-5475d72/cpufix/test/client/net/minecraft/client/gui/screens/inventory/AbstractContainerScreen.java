package net.minecraft.client.gui.screens.inventory;

import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

/** Compile-time signatures for a dedicated-server classpath. */
public abstract class AbstractContainerScreen<T extends AbstractContainerMenu> {
    protected final T menu;

    protected AbstractContainerScreen(T menu, Inventory inventory, Component title) {
        this.menu = menu;
    }

    protected native <W extends GuiEventListener> W addRenderableWidget(W widget);
}
