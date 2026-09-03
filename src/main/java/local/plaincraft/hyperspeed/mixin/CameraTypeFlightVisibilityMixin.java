package local.plaincraft.hyperspeed.mixin;

import local.plaincraft.hyperspeed.CruiseController;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = CameraType.class, priority = 1000)
public abstract class CameraTypeFlightVisibilityMixin {
    @Shadow
    @Final
    private boolean firstPerson;

    @Inject(method = "isFirstPerson", at = @At("RETURN"), cancellable = true)
    private void plaincraft$keepSelectedThirdPersonDuringFastFlight(
            CallbackInfoReturnable<Boolean> callback) {
        if (!firstPerson && Boolean.TRUE.equals(callback.getReturnValue())) {
            Entity player = Minecraft.getInstance().player;
            if (CruiseController.shouldForceThirdPerson(player)) {
                CruiseController.recordForcedThirdPersonOverride();
                callback.setReturnValue(false);
            }
        }
    }
}
