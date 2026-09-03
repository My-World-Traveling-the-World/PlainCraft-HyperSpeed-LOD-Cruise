package local.plaincraft.hyperspeed;

public final class CruiseHighSpeedViewPolicySelfTest {
    private CruiseHighSpeedViewPolicySelfTest() {
    }

    public static void main(String[] args) {
        CruiseHighSpeedViewPolicy.State state = new CruiseHighSpeedViewPolicy.State(false, 0);
        state = CruiseHighSpeedViewPolicy.update(state, 4.99, 5.0, 4.0, 60);
        require(!state.highSpeedTier(), "The high-speed tier must stay off below the enter threshold.");

        state = CruiseHighSpeedViewPolicy.update(state, 5.0, 5.0, 4.0, 60);
        require(state.highSpeedTier(), "The high-speed tier must engage at 5 blocks per tick.");
        require(CruiseHighSpeedViewPolicy.targetViewDistance(state, 3, 2) == 2,
                "The high-speed tier must target server view distance 2.");

        for (int tick = 0; tick < 59; ++tick) {
            state = CruiseHighSpeedViewPolicy.update(state, 3.99, 5.0, 4.0, 60);
            require(state.highSpeedTier(), "The exit threshold must remain stable for 60 ticks.");
        }
        state = CruiseHighSpeedViewPolicy.update(state, 3.99, 5.0, 4.0, 60);
        require(!state.highSpeedTier(), "The high-speed tier must release after 60 stable ticks.");

        state = CruiseHighSpeedViewPolicy.update(state, 5.2, 5.0, 4.0, 60);
        for (int tick = 0; tick < 30; ++tick) {
            state = CruiseHighSpeedViewPolicy.update(state, 3.5, 5.0, 4.0, 60);
        }
        state = CruiseHighSpeedViewPolicy.update(state, 4.1, 5.0, 4.0, 60);
        require(state.highSpeedTier() && state.belowExitTicks() == 0,
                "Returning above the exit threshold must reset the release counter.");
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
