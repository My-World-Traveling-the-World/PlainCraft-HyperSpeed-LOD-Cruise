package local.plaincraft.hyperspeed.mixin;

import local.plaincraft.hyperspeed.CruiseController;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = "me.cortex.voxy.client.core.rendering.ChunkBoundRenderer", remap = false)
abstract class VoxyChunkBoundWarningGuardMixin {
    @Redirect(
            method = "_remPos(J)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lme/cortex/voxy/common/Logger;warn([Ljava/lang/Object;)V"),
            require = 0,
            remap = false)
    private void plaincraft$suppressMissingChunkWarning(Object[] message) {
        CruiseController.recordVoxyBoundaryWarningSuppressed();
    }

    @Redirect(
            method = "_addPos(J)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lme/cortex/voxy/common/Logger;warn([Ljava/lang/Object;)V"),
            require = 0,
            remap = false)
    private void plaincraft$suppressDuplicateChunkWarning(Object[] message) {
        CruiseController.recordVoxyBoundaryWarningSuppressed();
    }
}
