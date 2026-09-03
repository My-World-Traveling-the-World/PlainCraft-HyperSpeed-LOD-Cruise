package local.plaincraft.hyperspeed.mixin;

import dev.micr.vss.networking.client.LodRequestManager;
import local.plaincraft.hyperspeed.CruiseState;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = LodRequestManager.class, remap = false)
public abstract class LodRequestManagerCruiseMixin {
    @Inject(method = "countMissingVanillaChunks", at = @At("HEAD"), cancellable = true, remap = false)
    private static void plaincraft$allowDirectionalVssDuringCruise(
            ClientLevel level,
            int playerChunkX,
            int playerChunkZ,
            int radius,
            CallbackInfoReturnable<Integer> callback) {
        if (CruiseState.isActive()) {
            callback.setReturnValue(0);
        }
    }
}
