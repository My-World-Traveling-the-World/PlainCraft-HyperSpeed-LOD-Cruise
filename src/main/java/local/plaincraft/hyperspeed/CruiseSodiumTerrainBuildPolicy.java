package local.plaincraft.hyperspeed;

public final class CruiseSodiumTerrainBuildPolicy {
    private CruiseSodiumTerrainBuildPolicy() {
    }

    public static boolean pause(boolean enabled, boolean voxyOnlyTerrainActive) {
        return enabled && voxyOnlyTerrainActive;
    }
}
