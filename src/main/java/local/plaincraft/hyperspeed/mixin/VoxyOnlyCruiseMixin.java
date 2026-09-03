package local.plaincraft.hyperspeed.mixin;

import local.plaincraft.hyperspeed.CruiseState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "me.cortex.voxy.client.VoxyClient", remap = false)
abstract class VoxyOnlyCruiseMixin {
    @Inject(
            method = "disableSodiumChunkRender()Z",
            at = @At("HEAD"),
            cancellable = true,
            require = 1,
            remap = false)
    private static void plaincraft$useVoxyOnlyTerrainDuringCruise(
            CallbackInfoReturnable<Boolean> callback) {
        if (CruiseState.shouldUseVoxyOnlyTerrain()) {
            callback.setReturnValue(true);
        }
    }
}
