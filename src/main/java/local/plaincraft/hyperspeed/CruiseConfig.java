package local.plaincraft.hyperspeed;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

public final class CruiseConfig {
    private static final int CURRENT_CONFIG_VERSION = 21;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FabricLoader.getInstance().getConfigDir()
            .resolve("plaincraft-hyperspeed-lod-cruise.json");

    public static CruiseConfig INSTANCE = new CruiseConfig();

    public int configVersion;
    public boolean enabled = true;
    public boolean requireLimitBreak = true;
    public double enterSpeedBlocksPerTick = 0.75;
    public double exitSpeedBlocksPerTick = 0.5;
    public int enterTicks = 2;
    public int exitTicks = 10;
    public boolean keepPlayerModelVisibleDuringFastFlight = true;
    public double modelKeepaliveSpeedBlocksPerTick = 1.0;
    public boolean forceThirdPersonDuringFastFlight = true;
    public boolean forceLocalPlayerNoCullingDuringFastFlight = true;
    public boolean forceLocalPlayerRenderWithoutChunk = true;
    public boolean forceEntityCullingVisibilityDuringFastFlight = true;
    public boolean allowUltraSpeedWithoutLimitBreak = true;
    public double ultraSpeedBypassBlocksPerTick = 4.0;
    public double speedHoldDecayPerTick = 0.94;
    public boolean tuneClientRenderDistance = true;
    public int cruiseRenderDistance = 3;
    public boolean tuneIntegratedServer = true;
    public int cruiseServerViewDistance = 3;
    public int highSpeedServerViewDistance = 2;
    public double highSpeedViewEnterBlocksPerTick = 5.0;
    public double highSpeedViewExitBlocksPerTick = 4.0;
    public int highSpeedViewExitStableTicks = 60;
    public int cruiseServerSimulationDistance = 6;
    public double unreadyChunkSpeedCapBlocksPerTick = 0.35;
    public int readinessProbeChunks = 8;
    public double readinessSafetyBlocks = 8.0;
    public int readinessReactionTicks = 6;
    public double minimumCruiseSpeedBlocksPerTick = 1.0;
    public double readinessBrakeStrength = 0.25;
    public int predictionTicks = 12;
    public int lookaheadSafetyChunks = 4;
    public int minimumLookaheadChunks = 6;
    public int maximumLookaheadChunks = 6;
    public int corridorHalfWidthChunks = 1;
    public double turnHysteresisDegrees = 7.5;
    public int vssScanIntervalTicks = 1;
    public int vssScanBudget = 18;
    public int vssGenerationConcurrency = 8;
    public int vssSyncConcurrency = 8;
    public int vssRequestsPerTick = 18;
    /**
     * 地面移动（走路/跑步，非飞行非巡航）时的 VSS 扫描间隔，单位 tick。
     *
     * <p>背景：VSS 的 {@code SpiralScanner.advanceScanTick()} 硬编码每 20 tick（1 秒）
     * 才扫描一次新暴露的区块（字节码实证：{@code if (++scanTickCounter < 20) return false;}）。
     * 这造成「跑图时 LOD 慢一拍」——跑到新位置后最多要等 1 秒才被发现并请求，
     * 叠加传输与摄入，累计 2~6 秒才渲染出来。真机日志印证：稳态下
     * {@code vssRequestRate} 与 {@code vssReceiveRate} 都是 7/s（供需已匹配），
     * 说明瓶颈不是服务端供给，而是客户端【发现新需求】的频率。</p>
     *
     * <p>巡航（飞行）路径已由 {@link #vssScanIntervalTicks} 覆盖（默认 1 tick，
     * 见 SpiralScannerCruiseMixin），但地面移动不触发巡航，只能用默认的 20 tick。
     * 本项补上地面移动的快扫。取值默认 5（0.25 秒）；设回 20 即完全恢复原版行为。</p>
     */
    public int groundMoveScanIntervalTicks = 5;
    /**
     * 触发地面快扫所需的最低速度（格/tick）。默认 0.05（=1 格/秒）。
     * 走路约 0.2、跑步约 0.28，都远高于阈值；站着不动时不额外扫描。
     */
    public double groundMoveScanSpeedBlocksPerTick = 0.05;
    public int recoveryStableTicks = 200;
    public int restoreStepTicks = 10;
    public int restoreViewStep = 2;
    public int restoreSimulationStep = 1;
    public int telemetryIntervalTicks = 100;
    public boolean freezeClientLightMeshUpdatesDuringCruise = true;
    public int lightMeshRetainRadiusChunks = 6;
    public int lightMeshRecoveryBatchPerTick = 12;
    public int lightMeshQueueLimit = 8192;
    public int lightMeshPruneIntervalTicks = 20;
    public boolean useVoxyOnlyTerrainDuringCruise = true;
    public boolean pauseSodiumTerrainBuildsDuringVoxyOnly = true;
    public boolean enforceNormalVoxySubdivisionSize = true;
    public float normalVoxySubdivisionSize = 80.0f;
    public boolean tuneVoxySubdivisionDuringCruise = true;
    public boolean dynamicVoxySubdivisionDuringCruise = false;
    public float cruiseVoxySubdivisionSize = 180.0f;
    public float cruiseVoxySubdivisionMinimumSize = 180.0f;
    public float cruiseVoxySubdivisionMaximumSize = 180.0f;
    public boolean lockSingleVoxyLodDuringCruise = true;
    public int cruiseVoxyLockedLodLevel = 2;
    public int cruiseVoxyLowFpsThreshold = 55;
    public int cruiseVoxyHighFpsThreshold = 85;
    public int cruiseVoxySubdivisionAdjustmentIntervalTicks = 20;
    public int cruiseVoxyHighFpsStableSamples = 3;
    public boolean protectVoxyWaterLodSeamsDuringCruise = false;
    public float cruiseVoxyWaterSubdivisionMaximumSize = 180.0f;
    public int voxyWaterSeamSampleIntervalTicks = 5;
    public int voxyWaterSeamRequiredWaterColumns = 5;
    public int voxyWaterSeamExitStableSamples = 8;

    private CruiseConfig() {
    }

    public static synchronized void load() {
        CruiseConfig loaded = null;
        if (Files.exists(PATH)) {
            try (BufferedReader reader = Files.newBufferedReader(PATH)) {
                loaded = GSON.fromJson(reader, CruiseConfig.class);
            } catch (Exception exception) {
                HyperSpeedCruiseClient.LOGGER.warn("Could not read {}, using defaults", PATH, exception);
            }
        }
        if (loaded != null) {
            INSTANCE = loaded;
        }
        INSTANCE.migrate();
        INSTANCE.validate();
        save();
    }

    public static synchronized void save() {
        try {
            Files.createDirectories(PATH.getParent());
            try (BufferedWriter writer = Files.newBufferedWriter(PATH)) {
                GSON.toJson(INSTANCE, writer);
            }
        } catch (Exception exception) {
            HyperSpeedCruiseClient.LOGGER.warn("Could not save {}", PATH, exception);
        }
    }

    private void validate() {
        enterSpeedBlocksPerTick = clamp(enterSpeedBlocksPerTick, 0.5, 128.0);
        exitSpeedBlocksPerTick = clamp(exitSpeedBlocksPerTick, 0.25, enterSpeedBlocksPerTick);
        enterTicks = clamp(enterTicks, 1, 200);
        exitTicks = clamp(exitTicks, 1, 400);
        modelKeepaliveSpeedBlocksPerTick = clamp(modelKeepaliveSpeedBlocksPerTick, 0.25, 128.0);
        ultraSpeedBypassBlocksPerTick = clamp(ultraSpeedBypassBlocksPerTick, enterSpeedBlocksPerTick, 128.0);
        speedHoldDecayPerTick = clamp(speedHoldDecayPerTick, 0.5, 0.999);
        cruiseRenderDistance = clamp(cruiseRenderDistance, 3, 8);
        cruiseServerViewDistance = clamp(cruiseServerViewDistance, 2, 8);
        highSpeedServerViewDistance = clamp(
                highSpeedServerViewDistance, 2, cruiseServerViewDistance);
        highSpeedViewEnterBlocksPerTick = clamp(
                highSpeedViewEnterBlocksPerTick, enterSpeedBlocksPerTick, 128.0);
        highSpeedViewExitBlocksPerTick = clamp(
                highSpeedViewExitBlocksPerTick,
                enterSpeedBlocksPerTick,
                highSpeedViewEnterBlocksPerTick);
        highSpeedViewExitStableTicks = clamp(highSpeedViewExitStableTicks, 1, 400);
        cruiseServerSimulationDistance = clamp(cruiseServerSimulationDistance, 5, 32);
        unreadyChunkSpeedCapBlocksPerTick = clamp(unreadyChunkSpeedCapBlocksPerTick, 0.1, 1.0);
        readinessProbeChunks = clamp(readinessProbeChunks, 3, 16);
        readinessSafetyBlocks = clamp(readinessSafetyBlocks, 0.0, 48.0);
        readinessReactionTicks = clamp(readinessReactionTicks, 2, 40);
        minimumCruiseSpeedBlocksPerTick = clamp(minimumCruiseSpeedBlocksPerTick,
                unreadyChunkSpeedCapBlocksPerTick, 8.0);
        readinessBrakeStrength = clamp(readinessBrakeStrength, 0.05, 1.0);
        predictionTicks = clamp(predictionTicks, 2, 40);
        lookaheadSafetyChunks = clamp(lookaheadSafetyChunks, 0, 16);
        minimumLookaheadChunks = CruiseCorridor.FORWARD_CHUNKS;
        maximumLookaheadChunks = CruiseCorridor.FORWARD_CHUNKS;
        corridorHalfWidthChunks = CruiseCorridor.HALF_WIDTH_CHUNKS;
        turnHysteresisDegrees = clamp(turnHysteresisDegrees, 0.0, 20.0);
        vssScanIntervalTicks = clamp(vssScanIntervalTicks, 1, 10);
        // 允许 1~20：20 即完全等同于 VSS 原版行为（每 20 tick 扫一次）。
        groundMoveScanIntervalTicks = clamp(groundMoveScanIntervalTicks, 1, 20);
        groundMoveScanSpeedBlocksPerTick = clamp(groundMoveScanSpeedBlocksPerTick, 0.0, 4.0);
        vssScanBudget = CruiseCorridor.CHUNK_COUNT;
        vssGenerationConcurrency = clamp(vssGenerationConcurrency, 1, 32);
        vssSyncConcurrency = clamp(vssSyncConcurrency, 1, 64);
        vssRequestsPerTick = CruiseCorridor.CHUNK_COUNT;
        recoveryStableTicks = clamp(recoveryStableTicks, 0, 400);
        restoreStepTicks = clamp(restoreStepTicks, 1, 100);
        restoreViewStep = clamp(restoreViewStep, 1, 8);
        restoreSimulationStep = clamp(restoreSimulationStep, 1, 8);
        telemetryIntervalTicks = clamp(telemetryIntervalTicks, 20, 1200);
        lightMeshRetainRadiusChunks = clamp(lightMeshRetainRadiusChunks, 2, 12);
        lightMeshRecoveryBatchPerTick = clamp(lightMeshRecoveryBatchPerTick, 1, 64);
        lightMeshQueueLimit = clamp(lightMeshQueueLimit, 256, 32768);
        lightMeshPruneIntervalTicks = clamp(lightMeshPruneIntervalTicks, 1, 100);
        normalVoxySubdivisionSize = clamp(
                normalVoxySubdivisionSize,
                CruiseVoxySubdivisionPolicy.MINIMUM_SUBDIVISION_SIZE,
                CruiseVoxySubdivisionPolicy.MAXIMUM_SUBDIVISION_SIZE);
        cruiseVoxySubdivisionMinimumSize = clamp(
                cruiseVoxySubdivisionMinimumSize,
                CruiseVoxySubdivisionPolicy.MINIMUM_SUBDIVISION_SIZE,
                CruiseVoxySubdivisionPolicy.MAXIMUM_SUBDIVISION_SIZE);
        cruiseVoxySubdivisionMaximumSize = clamp(
                cruiseVoxySubdivisionMaximumSize,
                cruiseVoxySubdivisionMinimumSize,
                CruiseVoxySubdivisionPolicy.MAXIMUM_SUBDIVISION_SIZE);
        cruiseVoxySubdivisionSize = clamp(
                cruiseVoxySubdivisionSize,
                cruiseVoxySubdivisionMinimumSize,
                cruiseVoxySubdivisionMaximumSize);
        cruiseVoxyLockedLodLevel = clamp(
                cruiseVoxyLockedLodLevel,
                CruiseVoxySingleLodPolicy.MINIMUM_LOD_LEVEL,
                CruiseVoxySingleLodPolicy.MAXIMUM_LOD_LEVEL);
        cruiseVoxyLowFpsThreshold = clamp(cruiseVoxyLowFpsThreshold, 20, 240);
        cruiseVoxyHighFpsThreshold = clamp(
                cruiseVoxyHighFpsThreshold,
                cruiseVoxyLowFpsThreshold + 5,
                360);
        cruiseVoxySubdivisionAdjustmentIntervalTicks = clamp(
                cruiseVoxySubdivisionAdjustmentIntervalTicks, 5, 200);
        cruiseVoxyHighFpsStableSamples = clamp(cruiseVoxyHighFpsStableSamples, 1, 20);
        cruiseVoxyWaterSubdivisionMaximumSize = clamp(
                cruiseVoxyWaterSubdivisionMaximumSize,
                cruiseVoxySubdivisionMinimumSize,
                cruiseVoxySubdivisionMaximumSize);
        voxyWaterSeamSampleIntervalTicks = clamp(voxyWaterSeamSampleIntervalTicks, 1, 40);
        voxyWaterSeamRequiredWaterColumns = clamp(voxyWaterSeamRequiredWaterColumns, 1, 9);
        voxyWaterSeamExitStableSamples = clamp(voxyWaterSeamExitStableSamples, 1, 40);
    }

    private void migrate() {
        if (configVersion >= CURRENT_CONFIG_VERSION) {
            return;
        }
        int previousVersion = configVersion;
        if (Double.compare(enterSpeedBlocksPerTick, 8.0) == 0) {
            enterSpeedBlocksPerTick = 3.0;
        }
        if (Double.compare(exitSpeedBlocksPerTick, 5.0) == 0) {
            exitSpeedBlocksPerTick = 1.5;
        }
        if (enterTicks == 10) {
            enterTicks = 6;
        }
        if (previousVersion < 5) {
            forceLocalPlayerNoCullingDuringFastFlight = true;
        }
        if (previousVersion < 6) {
            forceLocalPlayerRenderWithoutChunk = true;
            forceEntityCullingVisibilityDuringFastFlight = true;
        }
        if (previousVersion < 7) {
            minimumLookaheadChunks = CruiseCorridor.FORWARD_CHUNKS;
            maximumLookaheadChunks = CruiseCorridor.FORWARD_CHUNKS;
            corridorHalfWidthChunks = CruiseCorridor.HALF_WIDTH_CHUNKS;
            vssScanBudget = CruiseCorridor.CHUNK_COUNT;
            vssRequestsPerTick = CruiseCorridor.CHUNK_COUNT;
        }
        if (previousVersion < 8) {
            tuneClientRenderDistance = false;
            cruiseRenderDistance = Math.max(3, cruiseRenderDistance);
            turnHysteresisDegrees = 7.5;
            recoveryStableTicks = 80;
        }
        if (previousVersion < 9) {
            enterSpeedBlocksPerTick = 0.75;
            exitSpeedBlocksPerTick = 0.5;
            enterTicks = 2;
            exitTicks = 10;
            tuneClientRenderDistance = true;
            cruiseRenderDistance = 3;
            tuneIntegratedServer = true;
            cruiseServerViewDistance = 3;
            cruiseServerSimulationDistance = 3;
            unreadyChunkSpeedCapBlocksPerTick = 0.35;
            recoveryStableTicks = 200;
        }
        if (previousVersion < 10) {
            cruiseServerSimulationDistance = 6;
        }
        if (previousVersion < 11) {
            readinessProbeChunks = 8;
            readinessSafetyBlocks = 8.0;
            readinessReactionTicks = 6;
            minimumCruiseSpeedBlocksPerTick = 1.0;
            readinessBrakeStrength = 0.25;
        }
        if (previousVersion < 12) {
            highSpeedServerViewDistance = 2;
            highSpeedViewEnterBlocksPerTick = 5.0;
            highSpeedViewExitBlocksPerTick = 4.0;
            highSpeedViewExitStableTicks = 60;
        }
        if (previousVersion < 13) {
            freezeClientLightMeshUpdatesDuringCruise = true;
            lightMeshRetainRadiusChunks = 6;
            lightMeshRecoveryBatchPerTick = 12;
            lightMeshQueueLimit = 8192;
            lightMeshPruneIntervalTicks = 20;
        }
        if (previousVersion < 14) {
            useVoxyOnlyTerrainDuringCruise = true;
        }
        if (previousVersion < 15) {
            pauseSodiumTerrainBuildsDuringVoxyOnly = true;
        }
        if (previousVersion < 16) {
            tuneVoxySubdivisionDuringCruise = true;
            cruiseVoxySubdivisionSize = 64.0f;
        }
        if (previousVersion < 17) {
            enforceNormalVoxySubdivisionSize = true;
            normalVoxySubdivisionSize = 64.0f;
            tuneVoxySubdivisionDuringCruise = true;
            dynamicVoxySubdivisionDuringCruise = true;
            cruiseVoxySubdivisionSize = 96.0f;
            cruiseVoxySubdivisionMinimumSize = 64.0f;
            cruiseVoxySubdivisionMaximumSize = 128.0f;
            cruiseVoxyLowFpsThreshold = 55;
            cruiseVoxyHighFpsThreshold = 85;
            cruiseVoxySubdivisionAdjustmentIntervalTicks = 20;
            cruiseVoxyHighFpsStableSamples = 3;
        }
        if (previousVersion < 18) {
            protectVoxyWaterLodSeamsDuringCruise = true;
            cruiseVoxyWaterSubdivisionMaximumSize = 64.0f;
            voxyWaterSeamSampleIntervalTicks = 5;
            voxyWaterSeamRequiredWaterColumns = 5;
            voxyWaterSeamExitStableSamples = 8;
        }
        if (previousVersion < 19) {
            normalVoxySubdivisionSize = 80.0f;
            cruiseVoxySubdivisionSize = 96.0f;
            cruiseVoxySubdivisionMinimumSize = 80.0f;
            cruiseVoxySubdivisionMaximumSize = 180.0f;
            cruiseVoxyWaterSubdivisionMaximumSize = 80.0f;
        }
        if (previousVersion < 20) {
            dynamicVoxySubdivisionDuringCruise = false;
            cruiseVoxySubdivisionSize = 180.0f;
            cruiseVoxySubdivisionMinimumSize = 180.0f;
            cruiseVoxySubdivisionMaximumSize = 180.0f;
            protectVoxyWaterLodSeamsDuringCruise = false;
            cruiseVoxyWaterSubdivisionMaximumSize = 180.0f;
        }
        if (previousVersion < 21) {
            lockSingleVoxyLodDuringCruise = true;
            cruiseVoxyLockedLodLevel = 2;
        }
        configVersion = CURRENT_CONFIG_VERSION;
        HyperSpeedCruiseClient.LOGGER.info(
                "Migrated HyperSpeed cruise config {}->{}: enterSpeed={}, exitSpeed={}, enterTicks={}, corridor={}x{}, readinessProbe={}, reactionTicks={}, brakeStrength={}, clientRenderTuning={}, recoveryStableTicks={}, turnHysteresisDegrees={}, localPlayerNoCulling={}, renderWithoutChunk={}, entityCullingKeepalive={}, lightMeshFreeze={}, lightMeshBatch={}, voxyOnlyTerrain={}, pauseSodiumTerrainBuilds={}, normalVoxySubdivision={}, tuneVoxySubdivision={}, dynamicVoxySubdivision={}, cruiseVoxySubdivision={}, cruiseVoxyRange={}-{}, singleVoxyLod={}, lockedVoxyLod={}, cruiseVoxyTargetFps={}-{}, waterSeamGuard={}, waterSubdivisionMax={}, waterSampleInterval={}, waterRequiredColumns={}, waterExitSamples={}",
                previousVersion,
                configVersion,
                enterSpeedBlocksPerTick,
                exitSpeedBlocksPerTick,
                enterTicks,
                CruiseCorridor.HALF_WIDTH_CHUNKS * 2 + 1,
                CruiseCorridor.FORWARD_CHUNKS,
                readinessProbeChunks,
                readinessReactionTicks,
                readinessBrakeStrength,
                tuneClientRenderDistance,
                recoveryStableTicks,
                turnHysteresisDegrees,
                forceLocalPlayerNoCullingDuringFastFlight,
                forceLocalPlayerRenderWithoutChunk,
                forceEntityCullingVisibilityDuringFastFlight,
                freezeClientLightMeshUpdatesDuringCruise,
                lightMeshRecoveryBatchPerTick,
                useVoxyOnlyTerrainDuringCruise,
                pauseSodiumTerrainBuildsDuringVoxyOnly,
                normalVoxySubdivisionSize,
                tuneVoxySubdivisionDuringCruise,
                dynamicVoxySubdivisionDuringCruise,
                cruiseVoxySubdivisionSize,
                cruiseVoxySubdivisionMinimumSize,
                cruiseVoxySubdivisionMaximumSize,
                lockSingleVoxyLodDuringCruise,
                cruiseVoxyLockedLodLevel,
                cruiseVoxyLowFpsThreshold,
                cruiseVoxyHighFpsThreshold,
                protectVoxyWaterLodSeamsDuringCruise,
                cruiseVoxyWaterSubdivisionMaximumSize,
                voxyWaterSeamSampleIntervalTicks,
                voxyWaterSeamRequiredWaterColumns,
                voxyWaterSeamExitStableSamples);
    }

    private static int clamp(int value, int minimum, int maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }

    private static double clamp(double value, double minimum, double maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }

    private static float clamp(float value, float minimum, float maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }
}
