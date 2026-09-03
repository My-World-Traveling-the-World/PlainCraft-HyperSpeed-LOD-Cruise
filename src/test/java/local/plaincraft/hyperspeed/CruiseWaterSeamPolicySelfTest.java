package local.plaincraft.hyperspeed;

public final class CruiseWaterSeamPolicySelfTest {
    private CruiseWaterSeamPolicySelfTest() {
    }

    public static void main(String[] args) {
        CruiseWaterSeamPolicy.State state =
                new CruiseWaterSeamPolicy.State(false, 0);
        state = CruiseWaterSeamPolicy.update(state, true, 3);
        require(state.active());
        requireEquals(0, state.drySamples());

        state = CruiseWaterSeamPolicy.update(state, false, 3);
        require(state.active());
        requireEquals(1, state.drySamples());
        state = CruiseWaterSeamPolicy.update(state, false, 3);
        require(state.active());
        requireEquals(2, state.drySamples());
        state = CruiseWaterSeamPolicy.update(state, false, 3);
        require(!state.active());
        requireEquals(0, state.drySamples());

        state = CruiseWaterSeamPolicy.update(state, false, 3);
        require(!state.active());
        state = CruiseWaterSeamPolicy.update(state, true, 3);
        require(state.active());
        state = CruiseWaterSeamPolicy.update(state, false, 1);
        require(!state.active());
    }

    private static void require(boolean condition) {
        if (!condition) {
            throw new AssertionError("Cruise water seam policy self-test failed");
        }
    }

    private static void requireEquals(int expected, int actual) {
        if (expected != actual) {
            throw new AssertionError(
                    "Cruise water seam policy self-test failed: expected="
                            + expected + " actual=" + actual);
        }
    }
}
