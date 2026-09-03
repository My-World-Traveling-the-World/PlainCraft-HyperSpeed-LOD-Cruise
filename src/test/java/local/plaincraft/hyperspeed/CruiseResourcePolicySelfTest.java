package local.plaincraft.hyperspeed;

public final class CruiseResourcePolicySelfTest {
    private CruiseResourcePolicySelfTest() {
    }

    public static void main(String[] arguments) {
        require(CruiseResourcePolicy.recoveryStage(0)
                == CruiseResourcePolicy.Stage.RECOVERY_HOLD);
        require(CruiseResourcePolicy.recoveryStage(99)
                == CruiseResourcePolicy.Stage.RECOVERY_HOLD);
        require(CruiseResourcePolicy.recoveryStage(100)
                == CruiseResourcePolicy.Stage.RECOVERY_RAMP);

        require(CruiseResourcePolicy.sodiumBuilderLimit(
                CruiseResourcePolicy.Stage.PROTECTED) == 8);
        require(CruiseResourcePolicy.sodiumBuilderLimit(
                CruiseResourcePolicy.Stage.RECOVERY_RAMP) == 12);
        require(CruiseResourcePolicy.sodiumBuilderLimit(
                CruiseResourcePolicy.Stage.NORMAL) == 16);

        require(CruiseResourcePolicy.streamsPrefetchLimit(
                CruiseResourcePolicy.Stage.PROTECTED) == 1);
        require(CruiseResourcePolicy.streamsPrefetchLimit(
                CruiseResourcePolicy.Stage.RECOVERY_RAMP) == 4);
        require(CruiseResourcePolicy.streamsPrefetchLimit(
                CruiseResourcePolicy.Stage.NORMAL) == 8);

        require(CruiseResourcePolicy.streamsSamplingLimit(
                CruiseResourcePolicy.Stage.PROTECTED) == 4);
        require(CruiseResourcePolicy.streamsSamplingLimit(
                CruiseResourcePolicy.Stage.RECOVERY_RAMP) == 8);
        require(CruiseResourcePolicy.streamsSamplingLimit(
                CruiseResourcePolicy.Stage.NORMAL) == 14);

        require(CruiseResourcePolicy.suppressStreamsSpeculation(
                CruiseResourcePolicy.Stage.PROTECTED));
        require(CruiseResourcePolicy.suppressStreamsSpeculation(
                CruiseResourcePolicy.Stage.RECOVERY_HOLD));
        require(!CruiseResourcePolicy.suppressStreamsSpeculation(
                CruiseResourcePolicy.Stage.RECOVERY_RAMP));
        System.out.println("CruiseResourcePolicySelfTest passed");
    }

    private static void require(boolean condition) {
        if (!condition) {
            throw new AssertionError("Cruise resource policy invariant failed");
        }
    }
}
