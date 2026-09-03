package local.plaincraft.hyperspeed.mixin;

import dev.micr.vss.networking.client.CruiseScanResultFactory;
import dev.micr.vss.networking.payloads.SessionConfigS2CPayload;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.function.LongPredicate;
import local.plaincraft.hyperspeed.CruiseCorridor;
import local.plaincraft.hyperspeed.CruiseConfig;
import local.plaincraft.hyperspeed.CruiseState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "dev.micr.vss.networking.client.SpiralScanner", remap = false)
abstract class SpiralScannerCruiseMixin {
    @Shadow
    private int confirmedRing;
    @Shadow
    private int scanRing;
    @Shadow
    private int scanTickCounter;
    @Shadow
    private int lastBudget;
    @Shadow
    private int lastSyncQueued;
    @Shadow
    private int lastGenQueued;
    @Shadow
    private long[] posBuf;
    @Shadow
    private long[] tsBuf;

    @Inject(method = "advanceScanTick", at = @At("HEAD"), cancellable = true, remap = false)
    private void plaincraft$scanEveryCruiseTick(CallbackInfoReturnable<Boolean> callback) {
        if (CruiseState.isActive()) {
            callback.setReturnValue(CruiseState.isScanTick());
        }
    }

    @Inject(method = "resetScanCounter", at = @At("HEAD"), cancellable = true, remap = false)
    private void plaincraft$avoidTwentyTickMovementDelay(CallbackInfo callback) {
        if (CruiseState.isActive()) {
            confirmedRing = 0;
            scanTickCounter = 19;
            callback.cancel();
        }
    }

    @Inject(method = "scan", at = @At("HEAD"), cancellable = true, remap = false)
    private void plaincraft$scanDirectionalCorridor(
            int playerChunkX,
            int playerChunkZ,
            int viewDistance,
            Long2LongOpenHashMap columnTimestamps,
            LongOpenHashSet dirtyColumns,
            LongOpenHashSet rateLimitRetryPositions,
            LongOpenHashSet validatedThisSession,
            LongPredicate isInFlight,
            SessionConfigS2CPayload sessionConfig,
            int budget,
            CallbackInfoReturnable<Object> callback) {
        if (!CruiseState.isActive()) {
            return;
        }
        CruiseConfig config = CruiseConfig.INSTANCE;
        int effectiveBudget = Math.min(CruiseCorridor.CHUNK_COUNT, config.vssScanBudget);
        if (posBuf.length < effectiveBudget) {
            posBuf = new long[effectiveBudget];
            tsBuf = new long[effectiveBudget];
        }
        long[] corridor = CruiseCorridor.chunkPositions(
                playerChunkX,
                playerChunkZ,
                CruiseState.directionSector());
        int generationCap = Math.min(
                sessionConfig.generationConcurrencyLimitPerPlayer() * 4,
                config.vssGenerationConcurrency * 4);
        int count = 0;
        int syncQueued = 0;
        int generationQueued = 0;

        for (long packed : corridor) {
            if (count >= effectiveBudget || isInFlight.test(packed)) {
                continue;
            }
            long stored = columnTimestamps.get(packed);
            long timestamp;
            if (stored == -1L) {
                timestamp = -1L;
            } else if (stored == 0L && sessionConfig.generationEnabled()) {
                if (generationQueued >= generationCap) {
                    continue;
                }
                timestamp = 0L;
            } else if (dirtyColumns.contains(packed) || rateLimitRetryPositions.contains(packed)) {
                timestamp = stored;
            } else {
                if (stored <= 0L || validatedThisSession.contains(packed)) {
                    continue;
                }
                timestamp = stored;
            }
            posBuf[count] = packed;
            tsBuf[count] = timestamp;
            ++count;
            if (timestamp == 0L) {
                ++generationQueued;
            } else {
                ++syncQueued;
            }
        }

        confirmedRing = 0;
        scanRing = CruiseCorridor.FORWARD_CHUNKS;
        lastBudget = effectiveBudget;
        lastSyncQueued = syncQueued;
        lastGenQueued = generationQueued;
        CruiseState.recordScan(count, syncQueued, generationQueued);
        callback.setReturnValue(CruiseScanResultFactory.create(posBuf, tsBuf, count));
    }

}
