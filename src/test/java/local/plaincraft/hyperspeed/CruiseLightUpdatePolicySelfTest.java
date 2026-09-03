package local.plaincraft.hyperspeed;

public final class CruiseLightUpdatePolicySelfTest {
    private CruiseLightUpdatePolicySelfTest() {
    }

    public static void main(String[] arguments) {
        require(CruiseLightUpdatePolicy.capturesLightRemeshes(
                CruiseResourcePolicy.Stage.PROTECTED));
        require(CruiseLightUpdatePolicy.capturesLightRemeshes(
                CruiseResourcePolicy.Stage.RECOVERY_HOLD));
        require(CruiseLightUpdatePolicy.capturesLightRemeshes(
                CruiseResourcePolicy.Stage.RECOVERY_RAMP));
        require(!CruiseLightUpdatePolicy.capturesLightRemeshes(
                CruiseResourcePolicy.Stage.NORMAL));

        require(!CruiseLightUpdatePolicy.drainsLightRemeshes(
                CruiseResourcePolicy.Stage.PROTECTED));
        require(!CruiseLightUpdatePolicy.drainsLightRemeshes(
                CruiseResourcePolicy.Stage.RECOVERY_HOLD));
        require(CruiseLightUpdatePolicy.drainsLightRemeshes(
                CruiseResourcePolicy.Stage.RECOVERY_RAMP));
        require(CruiseLightUpdatePolicy.drainsLightRemeshes(
                CruiseResourcePolicy.Stage.NORMAL));

        require(CruiseLightUpdatePolicy.isWithinHorizontalRadius(6, -6, 0, 0, 6));
        require(!CruiseLightUpdatePolicy.isWithinHorizontalRadius(7, 0, 0, 0, 6));
        require(CruiseLightUpdatePolicy.isWithinHorizontalRadius(-4, 5, -2, 1, 4));
        System.out.println("CruiseLightUpdatePolicySelfTest passed");
    }

    private static void require(boolean condition) {
        if (!condition) {
            throw new AssertionError("Cruise light update policy invariant failed");
        }
    }
}
