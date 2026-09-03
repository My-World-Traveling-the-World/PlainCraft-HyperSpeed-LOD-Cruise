package local.plaincraft.hyperspeed;

import java.lang.reflect.Field;
import java.util.Locale;

public final class CruiseVoxySubdivisionController {
    private static final String VOXY_CONFIG_CLASS = "me.cortex.voxy.client.config.VoxyConfig";
    private static Field configField;
    private static Field subdivisionField;
    private static boolean applied;
    private static boolean resolutionWarningLogged;
    private static float originalSubdivisionSize = Float.NaN;
    private static float baselineSubdivisionSize = Float.NaN;
    private static float currentSubdivisionSize = Float.NaN;
    private static int sampleTicks;
    private static int sampledFpsCount;
    private static long sampledFpsTotal;
    private static int lastAverageFps = -1;
    private static long adjustmentCount;
    private static boolean waterSeamGuardActive;
    private static float effectiveMaximumSubdivisionSize = Float.NaN;
    private static CruiseVoxySubdivisionPolicy.State dynamicState =
            new CruiseVoxySubdivisionPolicy.State(Float.NaN, 0);

    private CruiseVoxySubdivisionController() {
    }

    public static void engage() {
        CruiseConfig config = CruiseConfig.INSTANCE;
        engage(
                config.tuneVoxySubdivisionDuringCruise,
                config.normalVoxySubdivisionSize,
                config.cruiseVoxySubdivisionSize,
                config.cruiseVoxySubdivisionMinimumSize,
                config.cruiseVoxySubdivisionMaximumSize);
    }

    static void engage(
            boolean enabled,
            float configuredBaseline,
            float configuredSubdivisionSize,
            float configuredMinimum,
            float configuredMaximum) {
        if (!enabled) {
            return;
        }
        try {
            Object voxyConfig = resolveConfig();
            float current = subdivisionField.getFloat(voxyConfig);
            float baseline = CruiseVoxySubdivisionPolicy.target(true, current, configuredBaseline);
            float target = CruiseVoxySubdivisionPolicy.cruiseStart(
                    configuredSubdivisionSize,
                    configuredMinimum,
                    configuredMaximum);
            if (!applied) {
                originalSubdivisionSize = current;
            }
            subdivisionField.setFloat(voxyConfig, target);
            baselineSubdivisionSize = baseline;
            currentSubdivisionSize = target;
            dynamicState = new CruiseVoxySubdivisionPolicy.State(target, 0);
            resetSamples();
            lastAverageFps = -1;
            adjustmentCount = 0L;
            waterSeamGuardActive = false;
            effectiveMaximumSubdivisionSize = configuredMaximum;
            applied = true;
            HyperSpeedCruiseClient.LOGGER.info(
                    "HyperSpeed Voxy subdivision override engaged: {} -> {}, normalBaseline={}, dynamicRange={}-{} (runtime-only, rendererReload=none)",
                    format(originalSubdivisionSize),
                    format(target),
                    format(baseline),
                    format(configuredMinimum),
                    format(configuredMaximum));
        } catch (ReflectiveOperationException | RuntimeException exception) {
            if (!resolutionWarningLogged) {
                resolutionWarningLogged = true;
                HyperSpeedCruiseClient.LOGGER.warn(
                        "Could not apply the HyperSpeed Voxy subdivision override; continuing with Voxy's existing value",
                        exception);
            }
        }
    }

    public static void tick(int fps, boolean waterSeamGuardDetected) {
        CruiseConfig config = CruiseConfig.INSTANCE;
        boolean guardActive = config.protectVoxyWaterLodSeamsDuringCruise
                && waterSeamGuardDetected;
        float effectiveMaximum = guardActive
                ? Math.min(
                        config.cruiseVoxySubdivisionMaximumSize,
                        config.cruiseVoxyWaterSubdivisionMaximumSize)
                : config.cruiseVoxySubdivisionMaximumSize;
        tick(
                fps,
                config.dynamicVoxySubdivisionDuringCruise,
                config.cruiseVoxySubdivisionAdjustmentIntervalTicks,
                config.cruiseVoxySubdivisionMinimumSize,
                effectiveMaximum,
                config.cruiseVoxyLowFpsThreshold,
                config.cruiseVoxyHighFpsThreshold,
                config.cruiseVoxyHighFpsStableSamples,
                guardActive);
    }

    static void tick(
            int fps,
            boolean dynamicEnabled,
            int adjustmentIntervalTicks,
            float minimum,
            float maximum,
            int lowFpsThreshold,
            int highFpsThreshold,
            int highFpsStableSamples) {
        tick(
                fps,
                dynamicEnabled,
                adjustmentIntervalTicks,
                minimum,
                maximum,
                lowFpsThreshold,
                highFpsThreshold,
                highFpsStableSamples,
                false);
    }

    static void tick(
            int fps,
            boolean dynamicEnabled,
            int adjustmentIntervalTicks,
            float minimum,
            float maximum,
            int lowFpsThreshold,
            int highFpsThreshold,
            int highFpsStableSamples,
            boolean waterGuardActive) {
        if (!applied) {
            return;
        }
        waterSeamGuardActive = waterGuardActive;
        effectiveMaximumSubdivisionSize = CruiseVoxySubdivisionPolicy.clamp(
                maximum,
                minimum,
                CruiseVoxySubdivisionPolicy.MAXIMUM_SUBDIVISION_SIZE);
        if (currentSubdivisionSize > effectiveMaximumSubdivisionSize) {
            lastAverageFps = fps;
            CruiseVoxySubdivisionPolicy.Decision waterDecision =
                    new CruiseVoxySubdivisionPolicy.Decision(
                            new CruiseVoxySubdivisionPolicy.State(
                                    effectiveMaximumSubdivisionSize,
                                    0),
                            true,
                            "water-seam-guard");
            applyDecision(
                    waterDecision,
                    fps,
                    minimum,
                    effectiveMaximumSubdivisionSize,
                    lowFpsThreshold,
                    highFpsThreshold);
            resetSamples();
            return;
        }
        if (!dynamicEnabled) {
            return;
        }
        ++sampleTicks;
        if (fps > 0) {
            sampledFpsTotal += fps;
            ++sampledFpsCount;
        }
        if (sampleTicks < adjustmentIntervalTicks) {
            return;
        }

        int averageFps = sampledFpsCount == 0
                ? -1
                : (int) Math.round((double) sampledFpsTotal / sampledFpsCount);
        resetSamples();
        lastAverageFps = averageFps;
        CruiseVoxySubdivisionPolicy.Decision decision = CruiseVoxySubdivisionPolicy.adjust(
                dynamicState,
                averageFps,
                minimum,
                effectiveMaximumSubdivisionSize,
                lowFpsThreshold,
                highFpsThreshold,
                highFpsStableSamples);
        if (!decision.changed()) {
            dynamicState = decision.state();
            return;
        }

        applyDecision(
                decision,
                averageFps,
                minimum,
                effectiveMaximumSubdivisionSize,
                lowFpsThreshold,
                highFpsThreshold);
    }

    private static void applyDecision(
            CruiseVoxySubdivisionPolicy.Decision decision,
            int averageFps,
            float minimum,
            float maximum,
            int lowFpsThreshold,
            int highFpsThreshold) {
        float previous = currentSubdivisionSize;
        try {
            Object voxyConfig = resolveConfig();
            subdivisionField.setFloat(voxyConfig, decision.state().subdivisionSize());
            currentSubdivisionSize = decision.state().subdivisionSize();
            dynamicState = decision.state();
            ++adjustmentCount;
            HyperSpeedCruiseClient.LOGGER.info(
                    "HyperSpeed Voxy subdivision adjusted: fpsAverage={}, reason={}, {} -> {}, targetBand={}-{}, range={}-{}, adjustments={} (rendererReload=none)",
                    averageFps,
                    decision.reason(),
                    format(previous),
                    format(currentSubdivisionSize),
                    lowFpsThreshold,
                    highFpsThreshold,
                    format(minimum),
                    format(maximum),
                    adjustmentCount);
        } catch (ReflectiveOperationException | RuntimeException exception) {
            HyperSpeedCruiseClient.LOGGER.warn(
                    "Could not dynamically adjust the HyperSpeed Voxy subdivision value",
                    exception);
        }
    }

    public static void ensureBaseline(String reason) {
        CruiseConfig config = CruiseConfig.INSTANCE;
        ensureBaseline(
                config.enforceNormalVoxySubdivisionSize,
                config.normalVoxySubdivisionSize,
                reason);
    }

    static void ensureBaseline(boolean enabled, float configuredBaseline, String reason) {
        if (applied || !enabled) {
            return;
        }
        try {
            Object voxyConfig = resolveConfig();
            float current = subdivisionField.getFloat(voxyConfig);
            float target = CruiseVoxySubdivisionPolicy.target(
                    true,
                    current,
                    configuredBaseline);
            if (Float.compare(current, target) == 0) {
                baselineSubdivisionSize = target;
                currentSubdivisionSize = target;
                return;
            }
            subdivisionField.setFloat(voxyConfig, target);
            baselineSubdivisionSize = target;
            currentSubdivisionSize = target;
            HyperSpeedCruiseClient.LOGGER.info(
                    "HyperSpeed Voxy normal subdivision baseline enforced ({}): {} -> {} (rendererReload=none)",
                    reason,
                    format(current),
                    format(target));
        } catch (ReflectiveOperationException | RuntimeException exception) {
            if (!resolutionWarningLogged) {
                resolutionWarningLogged = true;
                HyperSpeedCruiseClient.LOGGER.warn(
                        "Could not enforce the normal-world Voxy subdivision baseline",
                        exception);
            }
        }
    }

    public static void restore(String reason) {
        if (!applied) {
            return;
        }
        float restoreValue = Float.isFinite(baselineSubdivisionSize)
                ? baselineSubdivisionSize
                : CruiseConfig.INSTANCE.normalVoxySubdivisionSize;
        float overriddenValue = currentSubdivisionSize;
        try {
            Object voxyConfig = resolveConfig();
            subdivisionField.setFloat(voxyConfig, restoreValue);
            currentSubdivisionSize = restoreValue;
            HyperSpeedCruiseClient.LOGGER.info(
                    "HyperSpeed Voxy subdivision override restored ({}): {} -> {} (rendererReload=none)",
                    reason,
                    format(overriddenValue),
                    format(restoreValue));
        } catch (ReflectiveOperationException | RuntimeException exception) {
            HyperSpeedCruiseClient.LOGGER.warn(
                    "Could not restore the Voxy subdivision value after HyperSpeed cruise",
                    exception);
        } finally {
            applied = false;
            originalSubdivisionSize = Float.NaN;
            waterSeamGuardActive = false;
            effectiveMaximumSubdivisionSize = Float.NaN;
            dynamicState = new CruiseVoxySubdivisionPolicy.State(restoreValue, 0);
            resetSamples();
        }
    }

    public static boolean isApplied() {
        return applied;
    }

    public static float currentSubdivisionSize() {
        return currentSubdivisionSize;
    }

    public static float originalSubdivisionSize() {
        return originalSubdivisionSize;
    }

    public static float baselineSubdivisionSize() {
        return baselineSubdivisionSize;
    }

    public static int lastAverageFps() {
        return lastAverageFps;
    }

    public static long adjustmentCount() {
        return adjustmentCount;
    }

    public static boolean waterSeamGuardActive() {
        return waterSeamGuardActive;
    }

    public static float effectiveMaximumSubdivisionSize() {
        return effectiveMaximumSubdivisionSize;
    }

    private static Object resolveConfig() throws ReflectiveOperationException {
        if (configField == null || subdivisionField == null) {
            Class<?> type = Class.forName(
                    VOXY_CONFIG_CLASS,
                    true,
                    CruiseVoxySubdivisionController.class.getClassLoader());
            configField = type.getField("CONFIG");
            subdivisionField = type.getField("subDivisionSize");
        }
        Object config = configField.get(null);
        if (config == null) {
            throw new IllegalStateException("VoxyConfig.CONFIG is null");
        }
        return config;
    }

    private static String format(float value) {
        return Float.isFinite(value) ? String.format(Locale.ROOT, "%.2f", value) : "n/a";
    }

    private static void resetSamples() {
        sampleTicks = 0;
        sampledFpsCount = 0;
        sampledFpsTotal = 0L;
    }
}
