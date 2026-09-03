package local.plaincraft.hyperspeed.mixin;

import local.plaincraft.hyperspeed.CruiseState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(targets = "dev.streamsreflowing.core.grid.LowResGrid", remap = false)
abstract class LowResGridCruiseMixin {
    @ModifyVariable(
            method = "a(I)V",
            at = @At("HEAD"),
            argsOnly = true,
            index = 0,
            remap = false,
            require = 1)
    private static int plaincraft$limitSamplingThreads(int requested) {
        return Math.max(1, Math.min(requested, CruiseState.streamsSamplingThreadLimit()));
    }
}
