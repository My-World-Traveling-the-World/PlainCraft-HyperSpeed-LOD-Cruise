package local.plaincraft.hyperspeed.mixin;

import local.plaincraft.hyperspeed.CruiseController;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.github.leawind.thirdperson.ThirdPersonStatus", remap = false)
public abstract class LeawindFlightVisibilityMixin {
    @Inject(
            method = "shouldRenderCameraEntity",
            at = @At("RETURN"),
            cancellable = true,
            require = 0,
            remap = false)
    private static void plaincraft$keepFastFlyingPlayerVisible(
            float partialTick,
            CallbackInfoReturnable<Boolean> callback) {
        if (Boolean.FALSE.equals(callback.getReturnValue())) {
            Entity player = Minecraft.getInstance().player;
            if (CruiseController.shouldKeepPlayerModelVisible(player)) {
                CruiseController.recordPlayerModelKeepalive();
                callback.setReturnValue(true);
            }
        }
    }

    @Inject(
            method = "calcIsInNarrowSpace",
            at = @At("HEAD"),
            cancellable = true,
            require = 0,
            remap = false)
    private static void plaincraft$ignoreFalseNarrowSpaceDuringFastFlight(
            Entity entity,
            CallbackInfoReturnable<Boolean> callback) {
        if (CruiseController.shouldKeepPlayerModelVisible(entity)) {
            CruiseController.recordNarrowSpaceOverride();
            callback.setReturnValue(false);
        }
    }
}
