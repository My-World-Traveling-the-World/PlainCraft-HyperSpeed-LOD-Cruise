package local.plaincraft.hyperspeed.mixin;

import dev.baimiao.vsspatch.client.VssPacingState;
import local.plaincraft.hyperspeed.CruiseConfig;
import local.plaincraft.hyperspeed.CruiseState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = VssPacingState.class, remap = false)
public abstract class VssPacingStateCruiseMixin {
    @Inject(method = "capRequestsPerTick", at = @At("HEAD"), cancellable = true, remap = false)
    private static void plaincraft$useCruiseRequestBudget(
            int originalLimit,
            CallbackInfoReturnable<Integer> callback) {
        if (CruiseState.isActive()) {
            callback.setReturnValue(Math.min(originalLimit, CruiseConfig.INSTANCE.vssRequestsPerTick));
        }
    }

    @Inject(method = "capGenerationConcurrency", at = @At("HEAD"), cancellable = true, remap = false)
    private static void plaincraft$useCruiseGenerationBudget(
            int originalLimit,
            CallbackInfoReturnable<Integer> callback) {
        if (CruiseState.isActive()) {
            callback.setReturnValue(Math.min(originalLimit, CruiseConfig.INSTANCE.vssGenerationConcurrency));
        }
    }

    @Inject(method = "capSyncConcurrency", at = @At("HEAD"), cancellable = true, remap = false)
    private static void plaincraft$useCruiseSyncBudget(
            int originalLimit,
            CallbackInfoReturnable<Integer> callback) {
        if (CruiseState.isActive()) {
            callback.setReturnValue(Math.min(originalLimit, CruiseConfig.INSTANCE.vssSyncConcurrency));
        }
    }
}
