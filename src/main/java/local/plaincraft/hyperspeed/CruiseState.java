package local.plaincraft.hyperspeed;

public final class CruiseState {
    private static volatile boolean active;
    private static volatile boolean cpuProtectionActive;
    private static volatile CruiseResourcePolicy.Stage resourceStage =
            CruiseResourcePolicy.Stage.NORMAL;
    private static volatile long clientTick;
    private static volatile double speedBlocksPerTick;
    private static volatile double directionX = 1.0;
    private static volatile double directionZ;
    private static volatile int directionSector;
    private static volatile int playerChunkX;
    private static volatile int playerChunkZ;
    private static volatile int lastScanCount;
    private static volatile int lastSyncCount;
    private static volatile int lastGenerationCount;
    private static volatile long sodiumTerrainBuildSuppressedFrames;

    private CruiseState() {
    }

    public static void advanceClientTick() {
        ++clientTick;
    }

    public static void updateMotion(double velocityX, double velocityZ, double speed, int chunkX, int chunkZ) {
        speedBlocksPerTick = speed;
        playerChunkX = chunkX;
        playerChunkZ = chunkZ;
        double directionLength = Math.hypot(velocityX, velocityZ);
        if (directionLength > 1.0E-4) {
            double currentX = velocityX / directionLength;
            double currentZ = velocityZ / directionLength;
            double blendedX = directionX * 0.35 + currentX * 0.65;
            double blendedZ = directionZ * 0.35 + currentZ * 0.65;
            double length = Math.hypot(blendedX, blendedZ);
            if (length > 1.0E-4) {
                directionX = blendedX / length;
                directionZ = blendedZ / length;
            }
        }
        directionSector = CruiseCorridor.stabilizeDirectionSector(
                directionSector,
                directionX,
                directionZ,
                CruiseConfig.INSTANCE.turnHysteresisDegrees);
    }

    public static void setActive(boolean value) {
        if (value && !active) {
            sodiumTerrainBuildSuppressedFrames = 0L;
        }
        active = value;
        if (!value) {
            lastScanCount = 0;
            lastSyncCount = 0;
            lastGenerationCount = 0;
        }
    }

    public static boolean isActive() {
        return active;
    }

    public static boolean shouldUseVoxyOnlyTerrain() {
        return CruiseVoxyRenderPolicy.useVoxyOnlyTerrain(
                CruiseConfig.INSTANCE.useVoxyOnlyTerrainDuringCruise,
                active);
    }

    public static boolean shouldPauseSodiumTerrainBuilds() {
        return CruiseSodiumTerrainBuildPolicy.pause(
                CruiseConfig.INSTANCE.pauseSodiumTerrainBuildsDuringVoxyOnly,
                shouldUseVoxyOnlyTerrain());
    }

    public static boolean shouldLockSingleVoxyLod() {
        return active
                && CruiseConfig.INSTANCE.useVoxyOnlyTerrainDuringCruise
                && CruiseConfig.INSTANCE.lockSingleVoxyLodDuringCruise;
    }

    public static int lockedVoxyLodLevel() {
        return CruiseConfig.INSTANCE.cruiseVoxyLockedLodLevel;
    }

    public static void recordSodiumTerrainBuildSuppressedFrame() {
        ++sodiumTerrainBuildSuppressedFrames;
    }

    public static long sodiumTerrainBuildSuppressedFrames() {
        return sodiumTerrainBuildSuppressedFrames;
    }

    public static void setCpuProtectionActive(boolean value) {
        cpuProtectionActive = value;
    }

    public static boolean isCpuProtectionActive() {
        return cpuProtectionActive;
    }

    public static void setResourceStage(CruiseResourcePolicy.Stage value) {
        resourceStage = value == null ? CruiseResourcePolicy.Stage.NORMAL : value;
    }

    public static String resourceStageName() {
        return resourceStage.name();
    }

    public static CruiseResourcePolicy.Stage resourceStage() {
        return resourceStage;
    }

    public static int sodiumBuilderThreadLimit() {
        return CruiseResourcePolicy.sodiumBuilderLimit(resourceStage);
    }

    public static int streamsPrefetchThreadLimit() {
        return CruiseResourcePolicy.streamsPrefetchLimit(resourceStage);
    }

    public static int streamsSamplingThreadLimit() {
        return CruiseResourcePolicy.streamsSamplingLimit(resourceStage);
    }

    public static int streamsUrgentThreadReservation() {
        return CruiseResourcePolicy.STREAMS_URGENT_THREADS;
    }

    public static boolean suppressStreamsSpeculativePrefetch() {
        return CruiseResourcePolicy.suppressStreamsSpeculation(resourceStage);
    }

    public static boolean isScanTick() {
        return active && clientTick % CruiseConfig.INSTANCE.vssScanIntervalTicks == 0;
    }

    /**
     * 地面移动快扫：走路/跑步时也把 VSS 的扫描间隔从原版硬编码的 20 tick 提到
     * {@link CruiseConfig#groundMoveScanIntervalTicks}（默认 5 tick = 0.25 秒）。
     *
     * <p>与巡航的区别：巡航用 {@link #isScanTick()}（间隔 {@code vssScanIntervalTicks}，
     * 默认 1 tick）并额外走「前方走廊」扫描；本方法只改【扫描频率】，不改扫描内容，
     * 因此请求仍然是 VSS 原本的螺旋扫描（全半径），语义最保守。</p>
     *
     * <p>不动时不触发（速度低于阈值），避免站着发呆也刷请求。</p>
     */
    public static boolean isGroundMoveScanTick() {
        if (active) {
            return true;   // 巡航时由 isScanTick 路径接管，这里不干预
        }
        int interval = CruiseConfig.INSTANCE.groundMoveScanIntervalTicks;
        if (interval >= 20) {
            return false;  // 20 = 原版行为，交回 VSS 自己计数
        }
        if (speedBlocksPerTick < CruiseConfig.INSTANCE.groundMoveScanSpeedBlocksPerTick) {
            return false;
        }
        return clientTick % interval == 0;
    }

    public static boolean isGroundMoving() {
        return !active
                && speedBlocksPerTick >= CruiseConfig.INSTANCE.groundMoveScanSpeedBlocksPerTick;
    }

    public static double directionX() {
        return directionX;
    }

    public static double directionZ() {
        return directionZ;
    }

    public static int directionSector() {
        return directionSector;
    }

    public static double speedBlocksPerTick() {
        return speedBlocksPerTick;
    }

    public static int playerChunkX() {
        return playerChunkX;
    }

    public static int playerChunkZ() {
        return playerChunkZ;
    }

    public static void recordScan(int count, int syncCount, int generationCount) {
        lastScanCount = count;
        lastSyncCount = syncCount;
        lastGenerationCount = generationCount;
    }

    public static int lastScanCount() {
        return lastScanCount;
    }

    public static int lastSyncCount() {
        return lastSyncCount;
    }

    public static int lastGenerationCount() {
        return lastGenerationCount;
    }
}
