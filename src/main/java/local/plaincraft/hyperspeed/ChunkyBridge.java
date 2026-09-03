package local.plaincraft.hyperspeed;

import java.lang.reflect.Method;

final class ChunkyBridge {
    private static final Method HAS_ACTIVE_TASKS;
    private static final Method STABILIZATION_ACTIVE;
    private static boolean disabled;
    private static long nextCheckTick;
    private static boolean cached;

    static {
        Method hasActiveTasks = null;
        Method stabilizationActive = null;
        try {
            Class<?> controller = Class.forName(
                    "local.plaincraftchunkyautogen.AdaptiveChunkController",
                    false,
                    ChunkyBridge.class.getClassLoader());
            hasActiveTasks = controller.getMethod("hasActiveTasks");
            stabilizationActive = controller.getMethod("postTaskStabilizationActive");
        } catch (ReflectiveOperationException exception) {
            disabled = true;
        }
        HAS_ACTIVE_TASKS = hasActiveTasks;
        STABILIZATION_ACTIVE = stabilizationActive;
    }

    private ChunkyBridge() {
    }

    static boolean isBusy(long clientTick) {
        if (disabled) {
            return false;
        }
        if (clientTick < nextCheckTick) {
            return cached;
        }
        nextCheckTick = clientTick + 5;
        try {
            cached = (boolean) HAS_ACTIVE_TASKS.invoke(null) || (boolean) STABILIZATION_ACTIVE.invoke(null);
        } catch (ReflectiveOperationException | RuntimeException exception) {
            disabled = true;
            cached = false;
            HyperSpeedCruiseClient.LOGGER.warn("Chunky activity bridge disabled", exception);
        }
        return cached;
    }
}
