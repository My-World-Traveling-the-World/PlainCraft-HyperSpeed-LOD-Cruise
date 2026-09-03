package local.plaincraft.hyperspeed;

public final class CruiseSodiumTerrainBuildPolicySelfTest {
    private CruiseSodiumTerrainBuildPolicySelfTest() {
    }

    public static void main(String[] args) {
        require(!CruiseSodiumTerrainBuildPolicy.pause(false, false));
        require(!CruiseSodiumTerrainBuildPolicy.pause(false, true));
        require(!CruiseSodiumTerrainBuildPolicy.pause(true, false));
        require(CruiseSodiumTerrainBuildPolicy.pause(true, true));
    }

    private static void require(boolean condition) {
        if (!condition) {
            throw new AssertionError("Cruise Sodium terrain build policy self-test failed");
        }
    }
}
