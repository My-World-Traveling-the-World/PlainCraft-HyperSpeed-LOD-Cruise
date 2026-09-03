package local.plaincraft.hyperspeed.mixin;

import local.plaincraft.hyperspeed.CruiseState;
import local.plaincraft.hyperspeed.CruiseVoxySingleLodPolicy;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Pseudo
@Mixin(targets = "me.cortex.voxy.client.core.rendering.hierachical.HierarchicalOcclusionTraverser", remap = false)
abstract class VoxyTraversalUniformCruiseMixin {
    @ModifyArg(
            method = "uploadUniform",
            at = @At(
                    value = "INVOKE",
                    target = "Lorg/lwjgl/system/MemoryUtil;memPutFloat(JF)V",
                    ordinal = 0),
            index = 1,
            require = 1,
            remap = false)
    private float plaincraft$lockCruiseLod(float original) {
        return CruiseVoxySingleLodPolicy.traversalUniform(
                original,
                CruiseState.shouldLockSingleVoxyLod(),
                CruiseState.lockedVoxyLodLevel());
    }
}
