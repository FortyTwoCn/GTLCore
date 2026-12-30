package org.gtlcore.gtlcore.integration.ae2.crafting;

public final class CraftingJobSuspensionState {

    // AE2 19.2.20 registers "toggleScheduling" in the same menu.
    public static final String ACTION_TOGGLE_SCHEDULING = "gtlcore_toggleJobSuspended";
    public static final String NBT_SUSPENDED = "suspended";
    public static final short GUI_SYNC_SUSPENDED = 10;
    public static final short GUI_SYNC_AVAILABLE = 11;

    private CraftingJobSuspensionState() {}

    public static boolean toggled(boolean suspended) {
        return !suspended;
    }
}
