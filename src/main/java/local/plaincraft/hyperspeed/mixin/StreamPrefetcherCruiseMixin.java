package local.plaincraft.hyperspeed.mixin;

import dev.streamsreflowing.core.RiverEngine;
import dev.streamsreflowing.core.plate.PlateKey;
import dev.streamsreflowing.core.river.RiverFlowField;
import local.plaincraft.hyperspeed.CruiseState;
import local.plaincraft.hyperspeed.StreamsRuntimeBridge;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "dev.streamsreflowing.worldgen.StreamPrefetcher", remap = false)
abstract class StreamPrefetcherCruiseMixin {
    @Inject(method = "onServerTick", at = @At("HEAD"), remap = false, require = 1)
    private static void plaincraft$applyLimitBeforeTick(
            MinecraftServer server, CallbackInfo callbackInfo) {
        StreamsRuntimeBridge.applyCruiseLimit();
    }

    @Inject(method = "onServerTick", at = @At("RETURN"), remap = false, require = 1)
    private static void plaincraft$applyLimitAfterTick(
            MinecraftServer server, CallbackInfo callbackInfo) {
        StreamsRuntimeBridge.applyCruiseLimit();
    }

    @Inject(method = "submitGridBuild", at = @At("HEAD"), cancellable = true,
            remap = false, require = 1)
    private static void plaincraft$suppressSpeculativeGridBuild(
            net.minecraft.server.level.ServerLevel level,
            RiverEngine engine,
            RiverFlowField.BiomeClass biome,
            RiverFlowField.OrientationField orientation,
            boolean flag,
            int x,
            int z,
            boolean urgent,
            Runnable completion,
            CallbackInfo callbackInfo) {
        if (!urgent && CruiseState.suppressStreamsSpeculativePrefetch()) {
            callbackInfo.cancel();
        }
    }
}
