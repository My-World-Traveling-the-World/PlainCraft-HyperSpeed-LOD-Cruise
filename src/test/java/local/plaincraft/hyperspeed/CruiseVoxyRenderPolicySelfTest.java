package local.plaincraft.hyperspeed;

public final class CruiseVoxyRenderPolicySelfTest {
    private CruiseVoxyRenderPolicySelfTest() {
    }

    public static void main(String[] arguments) {
        require(!CruiseVoxyRenderPolicy.useVoxyOnlyTerrain(false, false));
        require(!CruiseVoxyRenderPolicy.useVoxyOnlyTerrain(false, true));
        require(!CruiseVoxyRenderPolicy.useVoxyOnlyTerrain(true, false));
        require(CruiseVoxyRenderPolicy.useVoxyOnlyTerrain(true, true));
        System.out.println("CruiseVoxyRenderPolicySelfTest passed");
    }

    private static void require(boolean condition) {
        if (!condition) {
            throw new AssertionError("Cruise Voxy render policy invariant failed");
        }
    }
}
