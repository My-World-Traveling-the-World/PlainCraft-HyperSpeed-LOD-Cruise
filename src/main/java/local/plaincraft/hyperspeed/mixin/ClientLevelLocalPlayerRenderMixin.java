package local.plaincraft.hyperspeed.mixin;

import local.plaincraft.hyperspeed.CruiseController;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ClientLevel.class, priority = 1200)
public abstract class ClientLevelLocalPlayerRenderMixin {
    @Inject(method = "entitiesForRendering", at = @At("RETURN"), cancellable = true)
    private void plaincraft$includeFastFlyingLocalPlayer(
            CallbackInfoReturnable<Iterable<Entity>> callback) {
        Iterable<Entity> original = callback.getReturnValue();
        Iterable<Entity> guarded = CruiseController.includeLocalPlayerForRendering(original);
        if (guarded != original) {
            callback.setReturnValue(guarded);
        }
    }
}
