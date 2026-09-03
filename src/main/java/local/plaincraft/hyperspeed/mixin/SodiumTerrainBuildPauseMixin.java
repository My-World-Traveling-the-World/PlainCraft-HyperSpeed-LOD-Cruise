package local.plaincraft.hyperspeed.mixin;

import local.plaincraft.hyperspeed.CruiseState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.RenderSectionManager", remap = false)
abstract class SodiumTerrainBuildPauseMixin {
    @Inject(
            method = "updateChunks(Z)V",
            at = @At("HEAD"),
            cancellable = true,
            require = 1,
            remap = false)
    private void plaincraft$pauseTerrainBuildSubmission(
            boolean updateImmediately,
            CallbackInfo callback) {
        if (!CruiseState.shouldPauseSodiumTerrainBuilds()) {
            return;
        }
        CruiseState.recordSodiumTerrainBuildSuppressedFrame();
        callback.cancel();
    }
}
