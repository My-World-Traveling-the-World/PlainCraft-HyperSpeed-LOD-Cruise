package local.plaincraft.hyperspeed;

import me.cortex.voxy.client.config.VoxyConfig;

public final class CruiseVoxySubdivisionPolicySelfTest {
    private CruiseVoxySubdivisionPolicySelfTest() {
    }

    public static void main(String[] args) {
        requireEquals(28.0f, CruiseVoxySubdivisionPolicy.target(false, 28.0f, 64.0f));
        requireEquals(64.0f, CruiseVoxySubdivisionPolicy.target(true, 28.0f, 64.0f));
        requireEquals(28.0f, CruiseVoxySubdivisionPolicy.target(true, 64.0f, 1.0f));
        requireEquals(256.0f, CruiseVoxySubdivisionPolicy.target(true, 64.0f, 512.0f));
        requireEquals(96.0f, CruiseVoxySubdivisionPolicy.cruiseStart(96.0f, 64.0f, 128.0f));
        requireEquals(64.0f, CruiseVoxySubdivisionPolicy.cruiseStart(32.0f, 64.0f, 128.0f));
        requireEquals(128.0f, CruiseVoxySubdivisionPolicy.cruiseStart(256.0f, 64.0f, 128.0f));
        requireEquals(96.0f, CruiseVoxySubdivisionPolicy.cruiseStart(96.0f, 80.0f, 180.0f));
        requireEquals(80.0f, CruiseVoxySubdivisionPolicy.cruiseStart(64.0f, 80.0f, 180.0f));
        requireEquals(180.0f, CruiseVoxySubdivisionPolicy.cruiseStart(256.0f, 80.0f, 180.0f));

        CruiseVoxySubdivisionPolicy.State state =
                new CruiseVoxySubdivisionPolicy.State(96.0f, 0);
        CruiseVoxySubdivisionPolicy.Decision decision = adjust(state, 39);
        requireEquals(112.0f, decision.state().subdivisionSize());
        require(decision.changed());
        requireEquals("critical-fps", decision.reason());

        decision = adjust(decision.state(), 50);
        requireEquals(120.0f, decision.state().subdivisionSize());
        requireEquals("low-fps", decision.reason());

        decision = adjust(decision.state(), 70);
        requireEquals(120.0f, decision.state().subdivisionSize());
        require(!decision.changed());
        requireEquals("target-band", decision.reason());

        decision = adjust(decision.state(), 100);
        requireEquals(120.0f, decision.state().subdivisionSize());
        requireEquals(1, decision.state().highFpsSamples());
        decision = adjust(decision.state(), 100);
        requireEquals(2, decision.state().highFpsSamples());
        decision = adjust(decision.state(), 100);
        requireEquals(116.0f, decision.state().subdivisionSize());
        requireEquals(0, decision.state().highFpsSamples());
        requireEquals("high-fps-quality", decision.reason());

        VoxyConfig.CONFIG.subDivisionSize = 98.0f;
        CruiseVoxySubdivisionController.ensureBaseline(true, 64.0f, "self-test-baseline");
        requireEquals(64.0f, VoxyConfig.CONFIG.subDivisionSize);

        VoxyConfig.CONFIG.subDivisionSize = 98.0f;
        CruiseVoxySubdivisionController.engage(true, 64.0f, 96.0f, 64.0f, 128.0f);
        requireEquals(96.0f, VoxyConfig.CONFIG.subDivisionSize);
        require(CruiseVoxySubdivisionController.isApplied());
        requireEquals(98.0f, CruiseVoxySubdivisionController.originalSubdivisionSize());
        for (int tick = 0; tick < 20; ++tick) {
            CruiseVoxySubdivisionController.tick(
                    39,
                    true,
                    20,
                    64.0f,
                    128.0f,
                    55,
                    85,
                    3);
        }
        requireEquals(112.0f, VoxyConfig.CONFIG.subDivisionSize);
        requireEquals(39, CruiseVoxySubdivisionController.lastAverageFps());
        requireEquals(1L, CruiseVoxySubdivisionController.adjustmentCount());
        CruiseVoxySubdivisionController.restore("self-test");
        requireEquals(64.0f, VoxyConfig.CONFIG.subDivisionSize);
        require(!CruiseVoxySubdivisionController.isApplied());

        VoxyConfig.CONFIG.subDivisionSize = 80.0f;
        CruiseVoxySubdivisionController.engage(true, 80.0f, 96.0f, 80.0f, 180.0f);
        CruiseVoxySubdivisionController.tick(
                100,
                true,
                20,
                80.0f,
                80.0f,
                55,
                85,
                3,
                true);
        requireEquals(80.0f, VoxyConfig.CONFIG.subDivisionSize);
        require(CruiseVoxySubdivisionController.waterSeamGuardActive());
        requireEquals(80.0f,
                CruiseVoxySubdivisionController.effectiveMaximumSubdivisionSize());
        requireEquals(1L, CruiseVoxySubdivisionController.adjustmentCount());
        CruiseVoxySubdivisionController.restore("water-seam-self-test");
        requireEquals(80.0f, VoxyConfig.CONFIG.subDivisionSize);
        require(!CruiseVoxySubdivisionController.isApplied());

        VoxyConfig.CONFIG.subDivisionSize = 80.0f;
        CruiseVoxySubdivisionController.engage(true, 80.0f, 180.0f, 180.0f, 180.0f);
        for (int tick = 0; tick < 40; ++tick) {
            CruiseVoxySubdivisionController.tick(
                    20,
                    false,
                    20,
                    180.0f,
                    180.0f,
                    55,
                    85,
                    3,
                    false);
        }
        requireEquals(180.0f, VoxyConfig.CONFIG.subDivisionSize);
        requireEquals(0L, CruiseVoxySubdivisionController.adjustmentCount());
        require(!CruiseVoxySubdivisionController.waterSeamGuardActive());
        CruiseVoxySubdivisionController.restore("fixed-180-self-test");
        requireEquals(80.0f, VoxyConfig.CONFIG.subDivisionSize);
    }

    private static CruiseVoxySubdivisionPolicy.Decision adjust(
            CruiseVoxySubdivisionPolicy.State state,
            int fps) {
        return CruiseVoxySubdivisionPolicy.adjust(state, fps, 64.0f, 128.0f, 55, 85, 3);
    }

    private static void requireEquals(float expected, float actual) {
        if (Float.compare(expected, actual) != 0) {
            throw new AssertionError(
                    "Cruise Voxy subdivision policy self-test failed: expected="
                            + expected + " actual=" + actual);
        }
    }

    private static void require(boolean condition) {
        if (!condition) {
            throw new AssertionError("Cruise Voxy subdivision controller self-test failed");
        }
    }

    private static void requireEquals(int expected, int actual) {
        if (expected != actual) {
            throw new AssertionError(
                    "Cruise Voxy subdivision policy self-test failed: expected="
                            + expected + " actual=" + actual);
        }
    }

    private static void requireEquals(long expected, long actual) {
        if (expected != actual) {
            throw new AssertionError(
                    "Cruise Voxy subdivision policy self-test failed: expected="
                            + expected + " actual=" + actual);
        }
    }

    private static void requireEquals(String expected, String actual) {
        if (!expected.equals(actual)) {
            throw new AssertionError(
                    "Cruise Voxy subdivision policy self-test failed: expected="
                            + expected + " actual=" + actual);
        }
    }
}
