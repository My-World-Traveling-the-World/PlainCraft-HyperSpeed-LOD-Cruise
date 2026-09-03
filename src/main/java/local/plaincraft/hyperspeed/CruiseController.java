package local.plaincraft.hyperspeed;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class CruiseController {
    private static final double MAX_POSITION_SAMPLE_BLOCKS_PER_TICK = 32.0;
    private static final int CLIENT_RENDER_DISTANCE = 6;
    private static final int CRUISE_SERVER_VIEW_DISTANCE = CruiseServerViewPlan.CRUISE_VIEW_DISTANCE;
    private static final int NORMAL_SERVER_VIEW_DISTANCE = CruiseServerViewPlan.NORMAL_VIEW_DISTANCE;

    private enum Phase {
        IDLE,
        ACTIVE,
        RECOVERING
    }

    private static Phase phase = Phase.IDLE;
    private static long clientTick;
    private static int enterCounter;
    private static int exitCounter;
    private static int recoveryStableCounter;
    private static volatile boolean serverProfileApplied;
    private static int serverProfileEpoch;
    private static volatile ResourceKey<Level> cruiseDimension;
    private static volatile int observedPlayerListViewDistance = -1;
    private static volatile int requestedServerViewDistance = CRUISE_SERVER_VIEW_DISTANCE;
    private static volatile int appliedServerViewDistance = -1;
    private static CruiseHighSpeedViewPolicy.State highSpeedViewState =
            new CruiseHighSpeedViewPolicy.State(false, 0);
    private static volatile LocalPlayer observedPlayer;
    private static volatile boolean observedCapabilityFlying;
    private static volatile boolean observedLimitBreak;
    private static volatile boolean observedChunkyBusy;
    private static volatile double observedHorizontalSpeed;
    private static volatile double observedVelocitySpeed;
    private static volatile double observedPositionSpeed;
    private static volatile boolean observedCameraDetached;
    private static volatile double observedCameraDistance;
    private static volatile long lastFlightObservationTick = Long.MIN_VALUE;
    private static LocalPlayer positionSamplePlayer;
    private static boolean positionSampleValid;
    private static double previousPlayerX;
    private static double previousPlayerZ;
    private static double stabilizedHorizontalSpeed;
    private static final AtomicLong modelKeepaliveOverrides = new AtomicLong();
    private static final AtomicLong narrowSpaceOverrides = new AtomicLong();
    private static final AtomicLong forcedThirdPersonOverrides = new AtomicLong();
    private static final AtomicLong noCullingRepairs = new AtomicLong();
    private static final AtomicLong renderIterableAppends = new AtomicLong();
    private static final AtomicLong uncompiledSectionBypasses = new AtomicLong();
    private static final AtomicLong entityCullingKeepalives = new AtomicLong();
    private static final AtomicLong voxyBoundaryWarningsSuppressed = new AtomicLong();
    private static final AtomicLong hugeTreeGenerationsSuppressed = new AtomicLong();
    private static LocalPlayer noCullingPlayer;
    private static boolean noCullingLeaseActive;
    private static boolean noCullingOriginalValue;
    private static boolean noCullingChangedByUs;

    private CruiseController() {
    }

    public static void tick(Minecraft client) {
        CruiseState.advanceClientTick();
        ++clientTick;
        CruiseConfig config = CruiseConfig.INSTANCE;
        LocalPlayer player = client.player;
        if (player == null || client.level == null) {
            restoreLocalPlayerNoCulling();
            clearFlightObservation();
            if (phase != Phase.IDLE) {
                restoreImmediately(client, "world-unavailable");
            }
            return;
        }
        if (phase == Phase.IDLE && clientTick % 20 == 0) {
            CruiseVoxySubdivisionController.ensureBaseline("normal-world");
        }

        Vec3 movement = player.getDeltaMovement();
        double velocitySpeed = Math.hypot(movement.x, movement.z);
        double positionDeltaX = 0.0;
        double positionDeltaZ = 0.0;
        double positionSpeed = 0.0;
        if (positionSampleValid && positionSamplePlayer == player) {
            positionDeltaX = player.getX() - previousPlayerX;
            positionDeltaZ = player.getZ() - previousPlayerZ;
            positionSpeed = Math.hypot(positionDeltaX, positionDeltaZ);
            if (!Double.isFinite(positionSpeed) || positionSpeed > MAX_POSITION_SAMPLE_BLOCKS_PER_TICK) {
                positionDeltaX = 0.0;
                positionDeltaZ = 0.0;
                positionSpeed = 0.0;
            }
        }
        positionSamplePlayer = player;
        positionSampleValid = true;
        previousPlayerX = player.getX();
        previousPlayerZ = player.getZ();

        double measuredSpeed = Math.max(velocitySpeed, positionSpeed);
        stabilizedHorizontalSpeed = CruiseMath.stabilizeSpeed(
                stabilizedHorizontalSpeed,
                measuredSpeed,
                config.speedHoldDecayPerTick);
        double directionX = positionSpeed > velocitySpeed ? positionDeltaX : movement.x;
        double directionZ = positionSpeed > velocitySpeed ? positionDeltaZ : movement.z;
        CruiseState.updateMotion(directionX, directionZ, stabilizedHorizontalSpeed,
                player.getBlockX() >> 4, player.getBlockZ() >> 4);

        boolean chunkyBusy = ChunkyBridge.isBusy(clientTick);
        observeFlight(client, player, stabilizedHorizontalSpeed, velocitySpeed, positionSpeed, chunkyBusy);
        updateLocalPlayerNoCulling(player, config);
        if (!config.enabled) {
            if (phase != Phase.IDLE) {
                restoreImmediately(client, "scheduler-disabled");
            }
            return;
        }

        if (chunkyBusy && phase != Phase.IDLE) {
            restoreImmediately(client, "chunky-pressure");
        }

        boolean cruiseStart = isCruiseStartEligible(stabilizedHorizontalSpeed, chunkyBusy, config);
        boolean flightCapabilityContinuing = WingFlightBridge.isOperational()
                && !chunkyBusy
                && observedCapabilityFlying;
        boolean flightSessionContinuing = CruiseSessionPolicy.canContinue(
                flightCapabilityContinuing,
                stabilizedHorizontalSpeed,
                config.exitSpeedBlocksPerTick);
        boolean flightSessionResuming = CruiseSessionPolicy.canResume(
                flightCapabilityContinuing,
                limitBreakRequirementSatisfied(stabilizedHorizontalSpeed, config),
                stabilizedHorizontalSpeed,
                config.enterSpeedBlocksPerTick);
        if (phase == Phase.ACTIVE) {
            if (flightSessionContinuing) {
                exitCounter = 0;
            } else if (++exitCounter >= config.exitTicks) {
                beginRecovery(client,
                        flightCapabilityContinuing ? "below-exit-speed" : "flight-ended");
            }
            if (phase == Phase.ACTIVE) {
                updateHighSpeedServerView(client, config);
                maintainCruiseProfile(client);
            }
        } else if (phase == Phase.RECOVERING) {
            if (flightSessionResuming) {
                if (++enterCounter >= config.enterTicks) {
                    enterCruise(client);
                }
            } else {
                enterCounter = 0;
                tickRecovery(client);
            }
        } else if (cruiseStart) {
            if (++enterCounter >= config.enterTicks) {
                enterCruise(client);
            }
        } else {
            enterCounter = 0;
        }
        logStandbyTelemetry(config, stabilizedHorizontalSpeed, chunkyBusy);
    }

    public static void onJoin(Minecraft client) {
        CruiseLightUpdateScheduler.resetSession();
        restoreLocalPlayerNoCulling();
        restoreImmediately(client, "join-reset");
        clearFlightObservation();
        modelKeepaliveOverrides.set(0L);
        narrowSpaceOverrides.set(0L);
        forcedThirdPersonOverrides.set(0L);
        noCullingRepairs.set(0L);
        renderIterableAppends.set(0L);
        uncompiledSectionBypasses.set(0L);
        entityCullingKeepalives.set(0L);
        voxyBoundaryWarningsSuppressed.set(0L);
        hugeTreeGenerationsSuppressed.set(0L);
        CruiseVoxySubdivisionController.ensureBaseline("world-join");
    }

    public static void onDisconnect(Minecraft client) {
        if (!client.isSameThread()) {
            client.execute(() -> onDisconnect(client));
            return;
        }
        restoreLocalPlayerNoCulling();
        restoreImmediately(client, "disconnect");
        clearFlightObservation();
        CruiseLightUpdateScheduler.resetSession();
    }

    public static void onClientStopping(Minecraft client) {
        restoreLocalPlayerNoCulling();
        restoreImmediately(client, "client-stopping");
        clearFlightObservation();
        CruiseLightUpdateScheduler.resetSession();
    }

    public static boolean shouldKeepPlayerModelVisible(Entity entity) {
        CruiseConfig config = CruiseConfig.INSTANCE;
        return config.keepPlayerModelVisibleDuringFastFlight
                && isFastFlyingLocalPlayer(entity, config.modelKeepaliveSpeedBlocksPerTick);
    }

    public static boolean shouldForceThirdPerson(Entity entity) {
        CruiseConfig config = CruiseConfig.INSTANCE;
        return config.forceThirdPersonDuringFastFlight
                && isFastFlyingLocalPlayer(entity, config.modelKeepaliveSpeedBlocksPerTick);
    }

    public static Iterable<Entity> includeLocalPlayerForRendering(Iterable<Entity> original) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (!shouldForceLocalPlayerRenderWithoutChunk(player)) {
            return original;
        }
        return IdentityAppendingIterable.wrap(
                original,
                player,
                CruiseController::recordLocalPlayerRenderAppend);
    }

    public static boolean shouldBypassLocalPlayerSectionCompilation(BlockPos blockPos) {
        LocalPlayer player = Minecraft.getInstance().player;
        return blockPos != null
                && player != null
                && blockPos.equals(player.blockPosition())
                && shouldForceLocalPlayerRenderWithoutChunk(player);
    }

    public static void recordPlayerModelKeepalive() {
        modelKeepaliveOverrides.incrementAndGet();
    }

    public static void recordNarrowSpaceOverride() {
        narrowSpaceOverrides.incrementAndGet();
    }

    public static void recordForcedThirdPersonOverride() {
        forcedThirdPersonOverrides.incrementAndGet();
    }

    public static void recordLocalPlayerSectionBypass() {
        uncompiledSectionBypasses.incrementAndGet();
    }

    private static boolean shouldForceLocalPlayerRenderWithoutChunk(Entity entity) {
        CruiseConfig config = CruiseConfig.INSTANCE;
        return config.forceLocalPlayerRenderWithoutChunk
                && shouldKeepPlayerModelVisible(entity);
    }

    private static void recordLocalPlayerRenderAppend() {
        renderIterableAppends.incrementAndGet();
    }

    private static boolean isFastFlyingLocalPlayer(Entity entity, double minimumSpeed) {
        Minecraft client = Minecraft.getInstance();
        return entity != null
                && entity == client.player
                && entity == observedPlayer
                && observedCapabilityFlying
                && observedHorizontalSpeed >= minimumSpeed
                && clientTick - lastFlightObservationTick <= 2L;
    }

    private static void observeFlight(
            Minecraft client,
            LocalPlayer player,
            double speed,
            double velocitySpeed,
            double positionSpeed,
            boolean chunkyBusy) {
        observedPlayer = player;
        observedHorizontalSpeed = speed;
        observedVelocitySpeed = velocitySpeed;
        observedPositionSpeed = positionSpeed;
        observedCameraDetached = client.gameRenderer.getMainCamera().isDetached();
        Vec3 cameraPosition = client.gameRenderer.getMainCamera().getPosition();
        observedCameraDistance = cameraPosition.distanceTo(player.getEyePosition());
        if (!Double.isFinite(observedCameraDistance)) {
            observedCameraDistance = 0.0;
        }
        observedChunkyBusy = chunkyBusy;
        observedCapabilityFlying = false;
        observedLimitBreak = false;
        lastFlightObservationTick = clientTick;
        WingFlightBridge.Observation observation = WingFlightBridge.observe(player);
        observedCapabilityFlying = observation.flying();
        observedLimitBreak = observation.limitBreak();
    }

    private static boolean isCruiseStartEligible(double speed, boolean chunkyBusy, CruiseConfig config) {
        return WingFlightBridge.isOperational()
                && !chunkyBusy
                && observedCapabilityFlying
                && limitBreakRequirementSatisfied(speed, config)
                && speed >= config.enterSpeedBlocksPerTick;
    }

    private static void updateLocalPlayerNoCulling(LocalPlayer player, CruiseConfig config) {
        boolean modelKeepalive = shouldKeepPlayerModelVisible(player);
        if (modelKeepalive
                && config.forceEntityCullingVisibilityDuringFastFlight
                && EntityCullingBridge.forceVisible(player)) {
            entityCullingKeepalives.incrementAndGet();
        }
        boolean shouldApply = config.enabled
                && config.forceLocalPlayerNoCullingDuringFastFlight
                && modelKeepalive;
        if (!shouldApply) {
            restoreLocalPlayerNoCulling();
            return;
        }
        if (noCullingLeaseActive && noCullingPlayer != player) {
            restoreLocalPlayerNoCulling();
        }
        if (!noCullingLeaseActive) {
            noCullingPlayer = player;
            noCullingOriginalValue = player.noCulling;
            noCullingChangedByUs = !player.noCulling;
            noCullingLeaseActive = true;
        }
        if (!player.noCulling) {
            player.noCulling = true;
            noCullingRepairs.incrementAndGet();
        }
    }

    private static void restoreLocalPlayerNoCulling() {
        if (!noCullingLeaseActive) {
            return;
        }
        if (noCullingPlayer != null && noCullingChangedByUs && noCullingPlayer.noCulling) {
            noCullingPlayer.noCulling = noCullingOriginalValue;
        }
        noCullingPlayer = null;
        noCullingLeaseActive = false;
        noCullingOriginalValue = false;
        noCullingChangedByUs = false;
    }

    private static boolean limitBreakRequirementSatisfied(double speed, CruiseConfig config) {
        return !config.requireLimitBreak
                || observedLimitBreak
                || config.allowUltraSpeedWithoutLimitBreak
                && speed >= config.ultraSpeedBypassBlocksPerTick;
    }

    private static void logStandbyTelemetry(CruiseConfig config, double speed, boolean chunkyBusy) {
        if (phase != Phase.IDLE
                || clientTick % config.telemetryIntervalTicks != 0
                || (!observedCapabilityFlying && speed < config.modelKeepaliveSpeedBlocksPerTick)) {
            return;
        }
        HyperSpeedCruiseClient.LOGGER.info(
                "HyperSpeed cruise standby: speed={} velocity={} position={} capabilityFlying={} limitBreak={} chunkyBusy={} cameraDetached={} cameraDistance={} noCullingApplied={} noCullingRepairs={} arm={}/{} reason={} modelKeepalive={} narrowSpaceSuppressed={} thirdPersonForced={} renderListAppends={} sectionBypasses={} entityCullingKeepalives={}",
                format(speed),
                format(observedVelocitySpeed),
                format(observedPositionSpeed),
                observedCapabilityFlying,
                observedLimitBreak,
                chunkyBusy,
                observedCameraDetached,
                format(observedCameraDistance),
                noCullingLeaseActive,
                noCullingRepairs.get(),
                enterCounter,
                config.enterTicks,
                standbyReason(speed, chunkyBusy, config),
                modelKeepaliveOverrides.get(),
                narrowSpaceOverrides.get(),
                forcedThirdPersonOverrides.get(),
                renderIterableAppends.get(),
                uncompiledSectionBypasses.get(),
                entityCullingKeepalives.get());
    }

    private static String standbyReason(double speed, boolean chunkyBusy, CruiseConfig config) {
        if (!WingFlightBridge.isOperational()) {
            return "wing-bridge-unavailable";
        }
        if (chunkyBusy) {
            return "chunky-busy";
        }
        if (!observedCapabilityFlying) {
            return "flight-capability-inactive";
        }
        if (!limitBreakRequirementSatisfied(speed, config)) {
            return "limit-break-missing";
        }
        if (speed < config.enterSpeedBlocksPerTick) {
            return "below-enter-speed";
        }
        return enterCounter < config.enterTicks ? "arming" : "ready";
    }

    private static void clearFlightObservation() {
        observedPlayer = null;
        observedCapabilityFlying = false;
        observedLimitBreak = false;
        observedChunkyBusy = false;
        observedHorizontalSpeed = 0.0;
        observedVelocitySpeed = 0.0;
        observedPositionSpeed = 0.0;
        observedCameraDetached = false;
        observedCameraDistance = 0.0;
        lastFlightObservationTick = Long.MIN_VALUE;
        positionSamplePlayer = null;
        positionSampleValid = false;
        previousPlayerX = 0.0;
        previousPlayerZ = 0.0;
        stabilizedHorizontalSpeed = 0.0;
    }

    private static void enterCruise(Minecraft client) {
        phase = Phase.ACTIVE;
        enterCounter = 0;
        exitCounter = 0;
        recoveryStableCounter = 0;
        CruiseState.setActive(true);
        CruiseState.setCpuProtectionActive(true);
        CruiseState.setResourceStage(CruiseResourcePolicy.Stage.PROTECTED);
        CruiseWaterSeamGuard.reset();
        CruiseVoxySubdivisionController.engage();
        highSpeedViewState = CruiseHighSpeedViewPolicy.update(
                new CruiseHighSpeedViewPolicy.State(false, 0),
                stabilizedHorizontalSpeed,
                CruiseConfig.INSTANCE.highSpeedViewEnterBlocksPerTick,
                CruiseConfig.INSTANCE.highSpeedViewExitBlocksPerTick,
                CruiseConfig.INSTANCE.highSpeedViewExitStableTicks);
        requestedServerViewDistance = CruiseHighSpeedViewPolicy.targetViewDistance(
                highSpeedViewState,
                CruiseConfig.INSTANCE.cruiseServerViewDistance,
                CruiseConfig.INSTANCE.highSpeedServerViewDistance);
        applyClientRenderDistance(client, CLIENT_RENDER_DISTANCE);
        requestIntegratedServerProfile(client, true);
        HyperSpeedCruiseClient.LOGGER.info(
                "HyperSpeed cruise session locked: speed={} velocity={} position={} blocks/tick, terrainRenderer={}, sodiumTerrainBuilds={}, clientRender={} fixed, simulationDistance={} unchanged, playerListViewDistance=untouched, serverChunkCacheTarget={}, chunkCacheRadiusPacket=none, realChunkPrediction=disabled, collisionProbe=disabled, automaticBrake=disabled, VSS corridor={}x{}, resourceStage={}, Sodium={}/16, Streams prefetch={}/8 sampling={}/14 urgent={} speculation={}, lightMeshUpdates=frozen, voxySubdivision={} singleLod={} lockedLod={} dynamic={} range={}-{} targetFps={}-{} waterSeamGuard={} waterSubdivisionMax={}",
                format(CruiseState.speedBlocksPerTick()),
                format(observedVelocitySpeed),
                format(observedPositionSpeed),
                CruiseState.shouldUseVoxyOnlyTerrain() ? "voxy-only" : "sodium+voxy",
                CruiseState.shouldPauseSodiumTerrainBuilds() ? "paused" : "active",
                client.options.renderDistance().get(),
                client.options.simulationDistance().get(),
                requestedServerViewDistance,
                CruiseCorridor.HALF_WIDTH_CHUNKS * 2 + 1,
                CruiseCorridor.FORWARD_CHUNKS,
                CruiseState.resourceStageName(),
                CruiseState.sodiumBuilderThreadLimit(),
                CruiseState.streamsPrefetchThreadLimit(),
                CruiseState.streamsSamplingThreadLimit(),
                CruiseState.streamsUrgentThreadReservation(),
                CruiseState.suppressStreamsSpeculativePrefetch() ? "suppressed" : "enabled",
                format(CruiseVoxySubdivisionController.currentSubdivisionSize()),
                CruiseState.shouldLockSingleVoxyLod(),
                CruiseState.lockedVoxyLodLevel(),
                CruiseConfig.INSTANCE.dynamicVoxySubdivisionDuringCruise,
                format(CruiseConfig.INSTANCE.cruiseVoxySubdivisionMinimumSize),
                format(CruiseConfig.INSTANCE.cruiseVoxySubdivisionMaximumSize),
                CruiseConfig.INSTANCE.cruiseVoxyLowFpsThreshold,
                CruiseConfig.INSTANCE.cruiseVoxyHighFpsThreshold,
                CruiseConfig.INSTANCE.protectVoxyWaterLodSeamsDuringCruise,
                format(CruiseConfig.INSTANCE.cruiseVoxyWaterSubdivisionMaximumSize));
    }

    private static void maintainCruiseProfile(Minecraft client) {
        CruiseConfig config = CruiseConfig.INSTANCE;
        boolean waterSeamGuard = CruiseWaterSeamGuard.tick(client, client.player);
        CruiseVoxySubdivisionController.tick(client.getFps(), waterSeamGuard);
        if (clientTick % 20 == 0) {
            requestIntegratedServerProfile(client, true);
        }
        if (clientTick % config.telemetryIntervalTicks == 0) {
            CruiseLightUpdateScheduler.Snapshot lightUpdates =
                    CruiseLightUpdateScheduler.snapshot();
            HyperSpeedCruiseClient.LOGGER.info(
                    "HyperSpeed cruise telemetry: speed={} velocity={} position={} terrainRenderer={} sodiumTerrainBuildsPaused={} sodiumUpdateFramesSuppressed={} voxySubdivisionOverride={} voxySubdivision={} voxySingleLod={} voxyLockedLod={} voxySubdivisionOriginal={} voxySubdivisionBaseline={} voxySubdivisionFps={} voxySubdivisionAdjustments={} voxySubdivisionTargetBand={}-{} voxySubdivisionRange={}-{} waterSeamGuard={} waterEvidence={}/{} waterBiome={} waterGuardTransitions={} effectiveSubdivisionMax={} cameraDetached={} cameraDistance={} noCullingApplied={} noCullingRepairs={} chunk={},{} sector={} cruiseDimension={} serverChunkCacheTarget={} playerListViewDistance={} simulationDistance=unchanged predictionTickets=disabled collisionProbe=disabled automaticBrake=disabled VSS scan={} sync={} generation={} serverProfile={} chunkyBusy={} resourceStage={} sodiumLimit={} streamsPrefetchLimit={} streamsSamplingLimit={} streamsUrgent={} streamsSpeculation={} lightMeshCapture={} lightMeshQueued={} lightMeshPeak={} lightMeshFrozen={} lightMeshDeduplicated={} lightMeshInitialBuildPasses={} lightMeshDropped={} lightMeshRestored={} modelKeepalive={} narrowSpaceSuppressed={} thirdPersonForced={} renderListAppends={} sectionBypasses={} entityCullingKeepalives={} voxyBoundaryWarningsSuppressed={} hugeTreesSuppressed={}",
                    format(CruiseState.speedBlocksPerTick()),
                    format(observedVelocitySpeed),
                    format(observedPositionSpeed),
                    CruiseState.shouldUseVoxyOnlyTerrain() ? "voxy-only" : "sodium+voxy",
                    CruiseState.shouldPauseSodiumTerrainBuilds(),
                    CruiseState.sodiumTerrainBuildSuppressedFrames(),
                    CruiseVoxySubdivisionController.isApplied(),
                    format(CruiseVoxySubdivisionController.currentSubdivisionSize()),
                    CruiseState.shouldLockSingleVoxyLod(),
                    CruiseState.lockedVoxyLodLevel(),
                    format(CruiseVoxySubdivisionController.originalSubdivisionSize()),
                    format(CruiseVoxySubdivisionController.baselineSubdivisionSize()),
                    CruiseVoxySubdivisionController.lastAverageFps(),
                    CruiseVoxySubdivisionController.adjustmentCount(),
                    config.cruiseVoxyLowFpsThreshold,
                    config.cruiseVoxyHighFpsThreshold,
                    format(config.cruiseVoxySubdivisionMinimumSize),
                    format(config.cruiseVoxySubdivisionMaximumSize),
                    CruiseVoxySubdivisionController.waterSeamGuardActive(),
                    CruiseWaterSeamGuard.waterColumns(),
                    CruiseWaterSeamGuard.sampledColumns(),
                    CruiseWaterSeamGuard.waterBiome(),
                    CruiseWaterSeamGuard.transitions(),
                    format(CruiseVoxySubdivisionController.effectiveMaximumSubdivisionSize()),
                    observedCameraDetached,
                    format(observedCameraDistance),
                    noCullingLeaseActive,
                    noCullingRepairs.get(),
                    CruiseState.playerChunkX(),
                    CruiseState.playerChunkZ(),
                    CruiseState.directionSector(),
                    describeCruiseDimension(),
                    requestedServerViewDistance,
                    observedPlayerListViewDistance,
                    CruiseState.lastScanCount(),
                    CruiseState.lastSyncCount(),
                    CruiseState.lastGenerationCount(),
                    serverProfileApplied,
                    observedChunkyBusy,
                    CruiseState.resourceStageName(),
                    CruiseState.sodiumBuilderThreadLimit(),
                    CruiseState.streamsPrefetchThreadLimit(),
                    CruiseState.streamsSamplingThreadLimit(),
                    CruiseState.streamsUrgentThreadReservation(),
                    CruiseState.suppressStreamsSpeculativePrefetch() ? "suppressed" : "enabled",
                    lightUpdates.captureActive(),
                    lightUpdates.queuedSections(),
                    lightUpdates.peakQueuedSections(),
                    lightUpdates.frozenNotifications(),
                    lightUpdates.deduplicatedNotifications(),
                    lightUpdates.initialBuildPasses(),
                    lightUpdates.droppedSections(),
                    lightUpdates.restoredSections(),
                    modelKeepaliveOverrides.get(),
                    narrowSpaceOverrides.get(),
                    forcedThirdPersonOverrides.get(),
                    renderIterableAppends.get(),
                    uncompiledSectionBypasses.get(),
                    entityCullingKeepalives.get(),
                    voxyBoundaryWarningsSuppressed.get(),
                    hugeTreeGenerationsSuppressed.get());
        }
    }

    private static void updateHighSpeedServerView(Minecraft client, CruiseConfig config) {
        CruiseHighSpeedViewPolicy.State updated = CruiseHighSpeedViewPolicy.update(
                highSpeedViewState,
                stabilizedHorizontalSpeed,
                config.highSpeedViewEnterBlocksPerTick,
                config.highSpeedViewExitBlocksPerTick,
                config.highSpeedViewExitStableTicks);
        highSpeedViewState = updated;
        int target = CruiseHighSpeedViewPolicy.targetViewDistance(
                updated,
                config.cruiseServerViewDistance,
                config.highSpeedServerViewDistance);
        if (target == requestedServerViewDistance) {
            return;
        }
        requestedServerViewDistance = target;
        requestIntegratedServerProfile(client, true);
        HyperSpeedCruiseClient.LOGGER.info(
                "HyperSpeed server view tier changed: speed={}, highSpeedTier={}, serverChunkCacheTarget={}, enterSpeed={}, exitSpeed={}, exitStableTicks={}",
                format(stabilizedHorizontalSpeed),
                updated.highSpeedTier(),
                target,
                format(config.highSpeedViewEnterBlocksPerTick),
                format(config.highSpeedViewExitBlocksPerTick),
                config.highSpeedViewExitStableTicks);
    }

    private static void beginRecovery(Minecraft client, String reason) {
        phase = Phase.RECOVERING;
        enterCounter = 0;
        exitCounter = 0;
        recoveryStableCounter = 0;
        CruiseState.setActive(false);
        CruiseVoxySubdivisionController.restore(reason);
        CruiseWaterSeamGuard.reset();
        CruiseState.setCpuProtectionActive(true);
        CruiseState.setResourceStage(CruiseResourcePolicy.Stage.RECOVERY_HOLD);
        highSpeedViewState = new CruiseHighSpeedViewPolicy.State(false, 0);
        if (requestedServerViewDistance != CruiseConfig.INSTANCE.cruiseServerViewDistance) {
            requestedServerViewDistance = CruiseConfig.INSTANCE.cruiseServerViewDistance;
            requestIntegratedServerProfile(client, true);
        }
        HyperSpeedCruiseClient.LOGGER.info(
                "HyperSpeed cruise released ({}); terrainRenderer=sodium+voxy and Sodium terrain builds restored without renderer reload after {} suppressed update frames, client render remains {} while the cruise dimension keeps ServerChunkCache {} for {} stable ticks before restore to {}; resources and light remeshes hold for {} ticks then ramp (Sodium 8->12, Streams 1/4->4/8, light batch={}/tick)",
                reason,
                CruiseState.sodiumTerrainBuildSuppressedFrames(),
                CLIENT_RENDER_DISTANCE,
                CRUISE_SERVER_VIEW_DISTANCE,
                CruiseConfig.INSTANCE.recoveryStableTicks,
                NORMAL_SERVER_VIEW_DISTANCE,
                CruiseResourcePolicy.RECOVERY_HOLD_TICKS,
                CruiseConfig.INSTANCE.lightMeshRecoveryBatchPerTick);
    }

    private static void tickRecovery(Minecraft client) {
        CruiseConfig config = CruiseConfig.INSTANCE;
        CruiseState.setResourceStage(CruiseResourcePolicy.recoveryStage(recoveryStableCounter));
        if (clientTick % 20 == 0) {
            requestIntegratedServerProfile(client, true);
        }
        if (recoveryStableCounter < config.recoveryStableTicks) {
            ++recoveryStableCounter;
            return;
        }
        applyClientRenderDistance(client, CLIENT_RENDER_DISTANCE);
        requestIntegratedServerProfile(client, false);
        completeRecovery(client);
    }

    private static void completeRecovery(Minecraft client) {
        phase = Phase.IDLE;
        enterCounter = 0;
        recoveryStableCounter = 0;
        CruiseState.setCpuProtectionActive(false);
        CruiseState.setResourceStage(CruiseResourcePolicy.Stage.NORMAL);
        CruiseLightUpdateScheduler.Snapshot lightUpdates = CruiseLightUpdateScheduler.snapshot();
        HyperSpeedCruiseClient.LOGGER.info(
                "HyperSpeed cruise recovery requested: clientRender={}, simulationDistance={} unchanged, playerListViewDistance=untouched, serverChunkCacheTarget={}, chunkCacheRadiusPacket=none, lightMeshQueued={}",
                client.options.renderDistance().get(),
                client.options.simulationDistance().get(),
                NORMAL_SERVER_VIEW_DISTANCE,
                lightUpdates.queuedSections());
    }

    private static void applyClientRenderDistance(Minecraft client, int renderDistance) {
        int renderTarget = Math.max(2, renderDistance);
        if (client.options.renderDistance().get() != renderTarget) {
            client.options.renderDistance().set(renderTarget);
            client.options.broadcastOptions();
        }
    }

    private static void requestIntegratedServerProfile(Minecraft client, boolean active) {
        IntegratedServer server = client.getSingleplayerServer();
        if (server == null) {
            serverProfileApplied = false;
            appliedServerViewDistance = -1;
            cruiseDimension = null;
            observedPlayerListViewDistance = -1;
            return;
        }
        int clientRenderDistance = client.options.renderDistance().get();
        int clientSimulationDistance = client.options.simulationDistance().get();
        int targetViewDistance = requestedServerViewDistance;
        int epoch = ++serverProfileEpoch;
        executeServer(server, () -> applyServerCruiseProfile(
                server,
                epoch,
                active,
                targetViewDistance,
                clientRenderDistance,
                clientSimulationDistance));
    }

    /**
     * Runs on the integrated-server thread only; scheduled through
     * {@link #executeServer(IntegratedServer, Runnable)}.
     */
    private static void applyServerCruiseProfile(
            MinecraftServer server,
            int epoch,
            boolean active,
            int targetViewDistance,
            int clientRenderDistance,
            int clientSimulationDistance) {
        if (epoch != serverProfileEpoch) {
            return;
        }
        PlayerList playerList = server.getPlayerList();
        int playerCount = playerList.getPlayerCount();
        List<ServerPlayer> players = playerList.getPlayers();
        ServerPlayer soloPlayer = players.size() == 1 ? players.get(0) : null;
        CruiseServerViewPlan.Decision decision = CruiseServerViewPlan.decide(
                active,
                CruiseConfig.INSTANCE.tuneIntegratedServer,
                true,
                soloPlayer != null,
                playerCount);
        if (decision == CruiseServerViewPlan.Decision.RESTORE) {
            restoreAllServerLevels(
                    server,
                    restoreReason(active, playerCount, soloPlayer),
                    clientRenderDistance,
                    clientSimulationDistance);
            return;
        }
        engageServerLevel(
                server,
                playerList,
                soloPlayer,
                targetViewDistance,
                clientRenderDistance,
                clientSimulationDistance);
    }

    private static String restoreReason(boolean active, int playerCount, ServerPlayer soloPlayer) {
        if (!active) {
            return "cruise-inactive";
        }
        if (playerCount > 1) {
            return "multiplayer-detected";
        }
        return soloPlayer == null ? "player-unavailable" : "tuning-disabled";
    }

    /**
     * Runs on the integrated-server thread only. Lowers the ServerChunkCache view distance for the
     * dimension the single player currently occupies and restores any previously held dimension.
     * PlayerList.setViewDistance is deliberately never called, so no
     * ClientboundSetChunkCacheRadiusPacket is broadcast and Sodium never reloads.
     */
    private static void engageServerLevel(
            MinecraftServer server,
            PlayerList playerList,
            ServerPlayer soloPlayer,
            int targetViewDistance,
            int clientRenderDistance,
            int clientSimulationDistance) {
        ServerLevel level = soloPlayer == null ? null : soloPlayer.serverLevel();
        if (level == null) {
            restoreAllServerLevels(server, "level-unavailable", clientRenderDistance, clientSimulationDistance);
            return;
        }
        ResourceKey<Level> target = level.dimension();
        ResourceKey<Level> previous = cruiseDimension;
        boolean dimensionChanged = CruiseServerViewPlan.requiresPreviousDimensionRestore(previous, target);
        if (dimensionChanged) {
            ServerLevel previousLevel = server.getLevel(previous);
            if (previousLevel != null) {
                previousLevel.getChunkSource().setViewDistance(NORMAL_SERVER_VIEW_DISTANCE);
            }
            HyperSpeedCruiseClient.LOGGER.info(
                    "HyperSpeed cruise dimension switch: previousDimension={} serverChunkCacheTarget={}, newDimension={}",
                    previous.location(),
                    NORMAL_SERVER_VIEW_DISTANCE,
                    target.location());
        }
        level.getChunkSource().setViewDistance(targetViewDistance);
        cruiseDimension = target;
        observedPlayerListViewDistance = playerList.getViewDistance();
        boolean targetChanged = appliedServerViewDistance != targetViewDistance;
        if (!serverProfileApplied || dimensionChanged || targetChanged) {
            HyperSpeedCruiseClient.LOGGER.info(
                    "HyperSpeed cruise server profile engaged: playerListViewDistance={} untouched, dimension={}, serverChunkCacheTarget={}, clientRender={}, simulationDistance={}, chunkCacheRadiusPacket=none",
                    playerList.getViewDistance(),
                    target.location(),
                    targetViewDistance,
                    clientRenderDistance,
                    clientSimulationDistance);
        }
        serverProfileApplied = true;
        appliedServerViewDistance = targetViewDistance;
    }

    /**
     * Runs on the integrated-server thread only. Restores every loaded dimension to the normal
     * ServerChunkCache view distance and clears the tracked cruise dimension.
     */
    private static void restoreAllServerLevels(
            MinecraftServer server,
            String reason,
            int clientRenderDistance,
            int clientSimulationDistance) {
        int restoredDimensions = 0;
        for (ServerLevel level : server.getAllLevels()) {
            level.getChunkSource().setViewDistance(NORMAL_SERVER_VIEW_DISTANCE);
            ++restoredDimensions;
        }
        boolean wasEngaged = serverProfileApplied || cruiseDimension != null;
        cruiseDimension = null;
        serverProfileApplied = false;
        appliedServerViewDistance = -1;
        PlayerList playerList = server.getPlayerList();
        observedPlayerListViewDistance = playerList.getViewDistance();
        if (wasEngaged) {
            HyperSpeedCruiseClient.LOGGER.info(
                    "HyperSpeed cruise server profile restored ({}): playerListViewDistance={} untouched, restoredDimensions={}, serverChunkCacheTarget={}, clientRender={}, simulationDistance={}, chunkCacheRadiusPacket=none",
                    reason,
                    playerList.getViewDistance(),
                    restoredDimensions,
                    NORMAL_SERVER_VIEW_DISTANCE,
                    clientRenderDistance,
                    clientSimulationDistance);
        }
    }

    private static void restoreImmediately(Minecraft client, String reason) {
        CruiseState.setActive(false);
        CruiseVoxySubdivisionController.restore(reason);
        CruiseWaterSeamGuard.reset();
        CruiseState.setCpuProtectionActive(false);
        CruiseState.setResourceStage(CruiseResourcePolicy.Stage.NORMAL);
        highSpeedViewState = new CruiseHighSpeedViewPolicy.State(false, 0);
        requestedServerViewDistance = CRUISE_SERVER_VIEW_DISTANCE;
        applyClientRenderDistance(client, CLIENT_RENDER_DISTANCE);
        IntegratedServer server = client.getSingleplayerServer();
        if (server != null) {
            int clientRenderDistance = client.options.renderDistance().get();
            int clientSimulationDistance = client.options.simulationDistance().get();
            int epoch = ++serverProfileEpoch;
            executeServer(server, () -> {
                if (epoch == serverProfileEpoch) {
                    restoreAllServerLevels(server, reason, clientRenderDistance, clientSimulationDistance);
                }
            });
        } else {
            serverProfileApplied = false;
            appliedServerViewDistance = -1;
            cruiseDimension = null;
            observedPlayerListViewDistance = -1;
        }
        if (phase != Phase.IDLE) {
            HyperSpeedCruiseClient.LOGGER.info("HyperSpeed cruise reset: {}", reason);
        }
        phase = Phase.IDLE;
        enterCounter = 0;
        exitCounter = 0;
        recoveryStableCounter = 0;
    }

    private static String describeCruiseDimension() {
        ResourceKey<Level> dimension = cruiseDimension;
        return dimension == null ? "none" : dimension.location().toString();
    }

    public static void recordVoxyBoundaryWarningSuppressed() {
        voxyBoundaryWarningsSuppressed.incrementAndGet();
    }

    public static void recordHugeTreeGenerationSuppressed(BlockPos origin) {
        long count = hugeTreeGenerationsSuppressed.incrementAndGet();
        if (count == 1L) {
            HyperSpeedCruiseClient.LOGGER.info(
                    "HyperSpeed blocked new Tan's Huge Trees generation at {}; pre-generated terrain remains unchanged",
                    origin);
        }
    }

    private static String format(double value) {
        return String.format(java.util.Locale.ROOT, "%.2f", value);
    }

    private static void executeServer(IntegratedServer server, Runnable task) {
        try {
            server.execute(task);
        } catch (RuntimeException exception) {
            HyperSpeedCruiseClient.LOGGER.warn("Could not update integrated-server cruise profile", exception);
        }
    }
}
