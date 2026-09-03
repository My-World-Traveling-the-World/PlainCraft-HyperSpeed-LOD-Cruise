package local.plaincraft.hyperspeed.mixin;

import local.plaincraft.hyperspeed.CruiseController;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Slice;

@Mixin(value = LevelRenderer.class, priority = 1200)
public abstract class LevelRendererLocalPlayerSectionMixin {
    @Redirect(
            method = "renderLevel",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/LevelRenderer;isSectionCompiled(Lnet/minecraft/core/BlockPos;)Z"),
            slice = @Slice(
                    from = @At(
                            value = "INVOKE",
                            target = "Lnet/minecraft/client/multiplayer/ClientLevel;entitiesForRendering()Ljava/lang/Iterable;"),
                    to = @At(
                            value = "INVOKE",
                            target = "Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;endLastBatch()V")),
            require = 1)
    private boolean plaincraft$allowFastFlyingLocalPlayerWithoutCompiledSection(
            LevelRenderer renderer,
            BlockPos blockPos) {
        if (CruiseController.shouldBypassLocalPlayerSectionCompilation(blockPos)) {
            CruiseController.recordLocalPlayerSectionBypass();
            return true;
        }
        return renderer.isSectionCompiled(blockPos);
    }
}
