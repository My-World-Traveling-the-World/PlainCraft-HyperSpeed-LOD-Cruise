package local.plaincraft.hyperspeed;

public final class CruiseSessionPolicySelfTest {
    private CruiseSessionPolicySelfTest() {
    }

    public static void main(String[] arguments) {
        require(CruiseSessionPolicy.canContinue(true, 0.50, 0.50));
        require(!CruiseSessionPolicy.canContinue(true, 0.49, 0.50));
        require(!CruiseSessionPolicy.canContinue(false, 6.00, 0.50));
        require(!CruiseSessionPolicy.canContinue(true, Double.NaN, 0.50));

        require(CruiseSessionPolicy.canResume(true, true, 0.75, 0.75));
        require(!CruiseSessionPolicy.canResume(true, true, 0.28, 0.75));
        require(!CruiseSessionPolicy.canResume(true, true, 0.17, 0.75));
        require(!CruiseSessionPolicy.canResume(true, false, 6.00, 0.75));
        require(!CruiseSessionPolicy.canResume(false, true, 6.00, 0.75));
        require(!CruiseSessionPolicy.canResume(true, true, Double.POSITIVE_INFINITY, 0.75));
        System.out.println("CruiseSessionPolicySelfTest passed");
    }

    private static void require(boolean condition) {
        if (!condition) {
            throw new AssertionError("Cruise session policy invariant failed");
        }
    }
}
