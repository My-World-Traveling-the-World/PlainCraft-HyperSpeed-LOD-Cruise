package local.plaincraft.hyperspeed.mixin;

import local.plaincraft.hyperspeed.CruiseLightUpdateScheduler;
import net.minecraft.client.multiplayer.ClientChunkCache;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.SectionPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = ClientChunkCache.class, priority = 1200)
public abstract class ClientChunkCacheLightUpdateMixin {
    @Redirect(
            method = "onLightUpdate",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/LevelRenderer;setSectionDirty(III)V"))
    private void plaincraft$deferBuiltSectionLightRemesh(
            LevelRenderer renderer,
            int sectionX,
            int sectionY,
            int sectionZ) {
        if (!CruiseLightUpdateScheduler.interceptLightUpdate(
                SectionPos.of(sectionX, sectionY, sectionZ))) {
            renderer.setSectionDirty(sectionX, sectionY, sectionZ);
        }
    }
}
