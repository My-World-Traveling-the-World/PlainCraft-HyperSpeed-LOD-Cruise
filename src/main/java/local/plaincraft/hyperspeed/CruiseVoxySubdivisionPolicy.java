package local.plaincraft.hyperspeed;

public final class CruiseVoxySubdivisionPolicy {
    public static final float MINIMUM_SUBDIVISION_SIZE = 28.0f;
    public static final float MAXIMUM_SUBDIVISION_SIZE = 256.0f;
    public static final float LOW_FPS_INCREASE_STEP = 8.0f;
    public static final float CRITICAL_FPS_INCREASE_STEP = 16.0f;
    public static final float HIGH_FPS_DECREASE_STEP = 4.0f;
    private static final int CRITICAL_FPS_MARGIN = 15;

    public record State(float subdivisionSize, int highFpsSamples) {
    }

    public record Decision(State state, boolean changed, String reason) {
    }

    private CruiseVoxySubdivisionPolicy() {
    }

    public static float target(boolean enabled, float currentValue, float configuredValue) {
        if (!enabled) {
            return currentValue;
        }
        return clamp(configuredValue, MINIMUM_SUBDIVISION_SIZE, MAXIMUM_SUBDIVISION_SIZE);
    }

    public static float cruiseStart(float configuredValue, float minimum, float maximum) {
        float normalizedMinimum = clamp(minimum, MINIMUM_SUBDIVISION_SIZE, MAXIMUM_SUBDIVISION_SIZE);
        float normalizedMaximum = clamp(maximum, normalizedMinimum, MAXIMUM_SUBDIVISION_SIZE);
        return clamp(configuredValue, normalizedMinimum, normalizedMaximum);
    }

    public static Decision adjust(
            State previous,
            int averageFps,
            float minimum,
            float maximum,
            int lowFpsThreshold,
            int highFpsThreshold,
            int highFpsStableSamples) {
        float normalizedMinimum = clamp(minimum, MINIMUM_SUBDIVISION_SIZE, MAXIMUM_SUBDIVISION_SIZE);
        float normalizedMaximum = clamp(maximum, normalizedMinimum, MAXIMUM_SUBDIVISION_SIZE);
        float current = clamp(previous.subdivisionSize(), normalizedMinimum, normalizedMaximum);
        int requiredHighSamples = Math.max(1, highFpsStableSamples);

        if (averageFps <= 0) {
            return decision(previous, current, 0, "invalid-fps");
        }
        if (averageFps < lowFpsThreshold) {
            float step = averageFps < lowFpsThreshold - CRITICAL_FPS_MARGIN
                    ? CRITICAL_FPS_INCREASE_STEP
                    : LOW_FPS_INCREASE_STEP;
            float adjusted = clamp(current + step, normalizedMinimum, normalizedMaximum);
            return decision(previous, adjusted, 0,
                    step == CRITICAL_FPS_INCREASE_STEP ? "critical-fps" : "low-fps");
        }
        if (averageFps > highFpsThreshold) {
            int stableSamples = previous.highFpsSamples() + 1;
            if (stableSamples < requiredHighSamples) {
                return decision(previous, current, stableSamples, "high-fps-observing");
            }
            float adjusted = clamp(current - HIGH_FPS_DECREASE_STEP,
                    normalizedMinimum, normalizedMaximum);
            return decision(previous, adjusted, 0, "high-fps-quality");
        }
        return decision(previous, current, 0, "target-band");
    }

    public static float clamp(float value, float minimum, float maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }

    private static Decision decision(
            State previous,
            float subdivisionSize,
            int highFpsSamples,
            String reason) {
        State next = new State(subdivisionSize, highFpsSamples);
        return new Decision(
                next,
                Float.compare(previous.subdivisionSize(), subdivisionSize) != 0,
                reason);
    }
}
