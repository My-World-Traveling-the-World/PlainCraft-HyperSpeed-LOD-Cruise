package local.plaincraft.hyperspeed;

public final class CruiseWaterSeamPolicy {
    public record State(boolean active, int drySamples) {
    }

    private CruiseWaterSeamPolicy() {
    }

    public static State update(State previous, boolean waterDetected, int exitStableSamples) {
        if (waterDetected) {
            return new State(true, 0);
        }
        if (!previous.active()) {
            return new State(false, 0);
        }
        int drySamples = previous.drySamples() + 1;
        if (drySamples >= Math.max(1, exitStableSamples)) {
            return new State(false, 0);
        }
        return new State(true, drySamples);
    }
}
