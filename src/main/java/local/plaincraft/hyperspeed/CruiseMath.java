package local.plaincraft.hyperspeed;

public final class CruiseMath {
    private CruiseMath() {
    }

    public static double stabilizeSpeed(double previousSpeed, double measuredSpeed, double decayPerTick) {
        double safePrevious = Double.isFinite(previousSpeed) ? Math.max(0.0, previousSpeed) : 0.0;
        double safeMeasured = Double.isFinite(measuredSpeed) ? Math.max(0.0, measuredSpeed) : 0.0;
        return Math.max(safeMeasured, safePrevious * decayPerTick);
    }
}
