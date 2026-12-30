package net.minecraft.client.gui.components;

import net.minecraft.network.chat.Component;

/** Only the signatures referenced by CraftingCPUScreenMixin are needed at compile time. */
public class Button extends AbstractWidget {
    public interface OnPress {
        void onPress(Button button);
    }

    public static class Builder {
        public native Builder bounds(int x, int y, int width, int height);
        public native Button build();
    }

    public static native Builder builder(Component message, OnPress onPress);
    public native void setMessage(Component message);
}
