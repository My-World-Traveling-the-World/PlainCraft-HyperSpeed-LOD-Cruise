package local.plaincraft.hyperspeed;

/** Pure hysteresis for the server-only high-speed view-distance tier. */
public final class CruiseHighSpeedViewPolicy {
    private CruiseHighSpeedViewPolicy() {
    }

    public record State(boolean highSpeedTier, int belowExitTicks) {
    }

    public static State update(
            State previous,
            double speedBlocksPerTick,
            double enterSpeedBlocksPerTick,
            double exitSpeedBlocksPerTick,
            int exitStableTicks) {
        if (!previous.highSpeedTier()) {
            return speedBlocksPerTick >= enterSpeedBlocksPerTick
                    ? new State(true, 0)
                    : new State(false, 0);
        }
        if (speedBlocksPerTick >= exitSpeedBlocksPerTick) {
            return new State(true, 0);
        }
        int stableTicks = previous.belowExitTicks() + 1;
        return stableTicks >= exitStableTicks
                ? new State(false, 0)
                : new State(true, stableTicks);
    }

    public static int targetViewDistance(State state, int cruiseViewDistance, int highSpeedViewDistance) {
        return state.highSpeedTier() ? highSpeedViewDistance : cruiseViewDistance;
    }
}
