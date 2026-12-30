package net.minecraft.client.gui.components;

import net.minecraft.client.gui.components.events.GuiEventListener;

/** Minimal headless widget for the CPU screen test. Never included in GTLCore. */
public class AbstractWidget implements GuiEventListener {
    public boolean visible = true;
    public boolean active = true;

    public native int getWidth();
    public native int getHeight();
    public native int getX();
    public native int getY();
    public native void setWidth(int width);
    public native void setHeight(int height);
    public native void setX(int x);
    public native void setY(int y);
}
