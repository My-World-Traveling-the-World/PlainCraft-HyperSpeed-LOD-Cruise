package local.plaincraft.hyperspeed;

public final class CruiseVoxyRenderPolicy {
    private CruiseVoxyRenderPolicy() {
    }

    public static boolean useVoxyOnlyTerrain(boolean enabled, boolean cruiseActive) {
        return enabled && cruiseActive;
    }
}
