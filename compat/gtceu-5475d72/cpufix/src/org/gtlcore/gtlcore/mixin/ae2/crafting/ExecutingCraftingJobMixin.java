package org.gtlcore.gtlcore.mixin.ae2.crafting;

import org.gtlcore.gtlcore.integration.ae2.crafting.ICraftingJobSuspension;

import appeng.crafting.execution.ExecutingCraftingJob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/** AE2 19.2.20 already persists this flag. Both pause controls must use the same value. */
@Mixin(ExecutingCraftingJob.class)
public abstract class ExecutingCraftingJobMixin implements ICraftingJobSuspension {

    @Shadow(remap = false)
    private boolean suspended;

    @Override
    @Unique
    public boolean gtlcore$isJobSuspended() {
        return this.suspended;
    }

    @Override
    @Unique
    public void gtlcore$setJobSuspended(boolean suspended) {
        this.suspended = suspended;
    }
}
