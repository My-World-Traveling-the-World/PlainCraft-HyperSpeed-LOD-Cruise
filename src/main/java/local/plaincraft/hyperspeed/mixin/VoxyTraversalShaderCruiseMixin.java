package local.plaincraft.hyperspeed.mixin;

import local.plaincraft.hyperspeed.CruiseVoxySingleLodPolicy;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "me.cortex.voxy.client.core.gl.shader.ShaderLoader", remap = false)
abstract class VoxyTraversalShaderCruiseMixin {
    @Inject(method = "parse", at = @At("RETURN"), cancellable = true, require = 1, remap = false)
    private static void plaincraft$patchSingleLodTraversal(
            String id,
            CallbackInfoReturnable<String> callback) {
        callback.setReturnValue(CruiseVoxySingleLodPolicy.patchTraversalShader(id, callback.getReturnValue()));
    }
}
