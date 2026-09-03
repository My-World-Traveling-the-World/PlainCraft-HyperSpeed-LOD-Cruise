package local.plaincraft.hyperspeed;

final class CruiseSessionPolicy {
    private CruiseSessionPolicy() {
    }

    static boolean canContinue(
            boolean flightCapabilityContinuing,
            double speedBlocksPerTick,
            double exitSpeedBlocksPerTick) {
        return flightCapabilityContinuing
                && Double.isFinite(speedBlocksPerTick)
                && speedBlocksPerTick >= exitSpeedBlocksPerTick;
    }

    static boolean canResume(
            boolean flightCapabilityContinuing,
            boolean limitBreakRequirementSatisfied,
            double speedBlocksPerTick,
            double enterSpeedBlocksPerTick) {
        return flightCapabilityContinuing
                && limitBreakRequirementSatisfied
                && Double.isFinite(speedBlocksPerTick)
                && speedBlocksPerTick >= enterSpeedBlocksPerTick;
    }
}
