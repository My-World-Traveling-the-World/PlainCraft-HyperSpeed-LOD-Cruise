package local.plaincraft.hyperspeed;

import java.util.Iterator;
import java.util.LinkedHashSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.SectionPos;

public final class CruiseLightUpdateScheduler {
    private static final LinkedHashSet<Long> PENDING_SECTIONS = new LinkedHashSet<>();

    private static ClientLevel trackedLevel;
    private static CruiseResourcePolicy.Stage lastStage = CruiseResourcePolicy.Stage.NORMAL;
    private static long frozenNotifications;
    private static long deduplicatedNotifications;
    private static long initialBuildPasses;
    private static long droppedSections;
    private static long restoredSections;
    private static int peakQueuedSections;
    private static long schedulerTick;
    private static boolean drainWasPending;

    private CruiseLightUpdateScheduler() {
    }

    public static synchronized boolean interceptLightUpdate(SectionPos sectionPos) {
        Minecraft client = Minecraft.getInstance();
        CruiseConfig config = CruiseConfig.INSTANCE;
        CruiseResourcePolicy.Stage stage = CruiseState.resourceStage();
        if (!config.enabled
                || !config.freezeClientLightMeshUpdatesDuringCruise
                || !CruiseLightUpdatePolicy.capturesLightRemeshes(stage)
                || client.level == null
                || client.player == null
                || !client.isSameThread()) {
            return false;
        }

        trackLevel(client.level);
        int retainRadius = retainRadius(client, config);
        if (!CruiseLightUpdatePolicy.isWithinHorizontalRadius(
                sectionPos.x(),
                sectionPos.z(),
                client.player.getBlockX() >> 4,
                client.player.getBlockZ() >> 4,
                retainRadius)) {
            ++frozenNotifications;
            ++droppedSections;
            return true;
        }

        if (!isSectionBuilt(client, sectionPos)) {
            ++initialBuildPasses;
            return false;
        }

        ++frozenNotifications;
        long packed = sectionPos.asLong();
        if (!PENDING_SECTIONS.add(packed)) {
            ++deduplicatedNotifications;
            return true;
        }
        trimToLimit(config.lightMeshQueueLimit);
        peakQueuedSections = Math.max(peakQueuedSections, PENDING_SECTIONS.size());
        drainWasPending = true;
        return true;
    }

    public static synchronized void tick(Minecraft client) {
        ++schedulerTick;
        if (client.level == null || client.player == null) {
            discardPending();
            trackedLevel = null;
            lastStage = CruiseResourcePolicy.Stage.NORMAL;
            return;
        }

        trackLevel(client.level);
        CruiseConfig config = CruiseConfig.INSTANCE;
        CruiseResourcePolicy.Stage stage = CruiseState.resourceStage();
        logStageTransition(stage, config);
        if (schedulerTick % config.lightMeshPruneIntervalTicks == 0L) {
            pruneOutsideCurrentRadius(client, config);
        }
        if (CruiseLightUpdatePolicy.drainsLightRemeshes(stage)) {
            drainPending(client, config.lightMeshRecoveryBatchPerTick, config);
        }
        lastStage = stage;
    }

    public static synchronized void resetSession() {
        PENDING_SECTIONS.clear();
        trackedLevel = null;
        lastStage = CruiseResourcePolicy.Stage.NORMAL;
        frozenNotifications = 0L;
        deduplicatedNotifications = 0L;
        initialBuildPasses = 0L;
        droppedSections = 0L;
        restoredSections = 0L;
        peakQueuedSections = 0;
        schedulerTick = 0L;
        drainWasPending = false;
    }

    public static synchronized Snapshot snapshot() {
        return new Snapshot(
                CruiseLightUpdatePolicy.capturesLightRemeshes(CruiseState.resourceStage()),
                PENDING_SECTIONS.size(),
                peakQueuedSections,
                frozenNotifications,
                deduplicatedNotifications,
                initialBuildPasses,
                droppedSections,
                restoredSections);
    }

    private static void trackLevel(ClientLevel level) {
        if (trackedLevel == level) {
            return;
        }
        discardPending();
        trackedLevel = level;
    }

    private static void trimToLimit(int queueLimit) {
        Iterator<Long> iterator = PENDING_SECTIONS.iterator();
        while (PENDING_SECTIONS.size() > queueLimit && iterator.hasNext()) {
            iterator.next();
            iterator.remove();
            ++droppedSections;
        }
    }

    private static void pruneOutsideCurrentRadius(Minecraft client, CruiseConfig config) {
        int playerChunkX = client.player.getBlockX() >> 4;
        int playerChunkZ = client.player.getBlockZ() >> 4;
        int radius = retainRadius(client, config);
        Iterator<Long> iterator = PENDING_SECTIONS.iterator();
        while (iterator.hasNext()) {
            long packed = iterator.next();
            if (!CruiseLightUpdatePolicy.isWithinHorizontalRadius(
                    SectionPos.x(packed),
                    SectionPos.z(packed),
                    playerChunkX,
                    playerChunkZ,
                    radius)) {
                iterator.remove();
                ++droppedSections;
            }
        }
    }

    private static void drainPending(Minecraft client, int batchSize, CruiseConfig config) {
        int playerChunkX = client.player.getBlockX() >> 4;
        int playerChunkZ = client.player.getBlockZ() >> 4;
        int radius = retainRadius(client, config);
        int restoredThisTick = 0;
        Iterator<Long> iterator = PENDING_SECTIONS.iterator();
        while (iterator.hasNext() && restoredThisTick < batchSize) {
            long packed = iterator.next();
            iterator.remove();
            int sectionX = SectionPos.x(packed);
            int sectionY = SectionPos.y(packed);
            int sectionZ = SectionPos.z(packed);
            if (!CruiseLightUpdatePolicy.isWithinHorizontalRadius(
                    sectionX,
                    sectionZ,
                    playerChunkX,
                    playerChunkZ,
                    radius)) {
                ++droppedSections;
                continue;
            }
            SectionPos sectionPos = SectionPos.of(packed);
            if (!isSectionBuilt(client, sectionPos)) {
                ++droppedSections;
                continue;
            }
            client.levelRenderer.setSectionDirty(sectionX, sectionY, sectionZ);
            ++restoredThisTick;
            ++restoredSections;
        }
        if (drainWasPending && PENDING_SECTIONS.isEmpty()) {
            drainWasPending = false;
            HyperSpeedCruiseClient.LOGGER.info(
                    "HyperSpeed client light remesh queue drained: restored={}, dropped={}, frozenNotifications={}, deduplicated={}",
                    restoredSections,
                    droppedSections,
                    frozenNotifications,
                    deduplicatedNotifications);
        }
    }

    private static boolean isSectionBuilt(Minecraft client, SectionPos sectionPos) {
        try {
            return client.levelRenderer.isSectionCompiled(sectionPos.origin());
        } catch (RuntimeException exception) {
            return false;
        }
    }

    private static int retainRadius(Minecraft client, CruiseConfig config) {
        return Math.min(
                Math.max(2, client.options.renderDistance().get()),
                config.lightMeshRetainRadiusChunks);
    }

    private static void discardPending() {
        droppedSections += PENDING_SECTIONS.size();
        PENDING_SECTIONS.clear();
        drainWasPending = false;
    }

    private static void logStageTransition(
            CruiseResourcePolicy.Stage stage,
            CruiseConfig config) {
        if (stage == lastStage || !config.freezeClientLightMeshUpdatesDuringCruise) {
            return;
        }
        if (stage == CruiseResourcePolicy.Stage.PROTECTED) {
            HyperSpeedCruiseClient.LOGGER.info(
                    "HyperSpeed client light remesh freeze engaged: light data and first chunk builds remain active; built-section light remeshes are deferred");
        } else if (stage == CruiseResourcePolicy.Stage.RECOVERY_RAMP) {
            HyperSpeedCruiseClient.LOGGER.info(
                    "HyperSpeed client light remesh recovery ramp started: queued={}, batchPerTick={}",
                    PENDING_SECTIONS.size(),
                    config.lightMeshRecoveryBatchPerTick);
        } else if (stage == CruiseResourcePolicy.Stage.NORMAL && !PENDING_SECTIONS.isEmpty()) {
            HyperSpeedCruiseClient.LOGGER.info(
                    "HyperSpeed client light remesh freeze released with {} queued sections; staged draining continues",
                    PENDING_SECTIONS.size());
        }
    }

    public record Snapshot(
            boolean captureActive,
            int queuedSections,
            int peakQueuedSections,
            long frozenNotifications,
            long deduplicatedNotifications,
            long initialBuildPasses,
            long droppedSections,
            long restoredSections) {
    }
}
