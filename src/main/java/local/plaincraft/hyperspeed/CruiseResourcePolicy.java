package local.plaincraft.hyperspeed;

public final class CruiseResourcePolicy {
    public static final int RECOVERY_HOLD_TICKS = 100;
    public static final int STREAMS_URGENT_THREADS = 2;

    public enum Stage {
        NORMAL,
        PROTECTED,
        RECOVERY_HOLD,
        RECOVERY_RAMP
    }

    private CruiseResourcePolicy() {
    }

    public static Stage recoveryStage(int elapsedTicks) {
        return elapsedTicks < RECOVERY_HOLD_TICKS
                ? Stage.RECOVERY_HOLD
                : Stage.RECOVERY_RAMP;
    }

    public static int sodiumBuilderLimit(Stage stage) {
        return switch (stage) {
            case PROTECTED, RECOVERY_HOLD -> 8;
            case RECOVERY_RAMP -> 12;
            case NORMAL -> 16;
        };
    }

    public static int streamsPrefetchLimit(Stage stage) {
        return switch (stage) {
            case PROTECTED, RECOVERY_HOLD -> 1;
            case RECOVERY_RAMP -> 4;
            case NORMAL -> 8;
        };
    }

    public static int streamsSamplingLimit(Stage stage) {
        return switch (stage) {
            case PROTECTED, RECOVERY_HOLD -> 4;
            case RECOVERY_RAMP -> 8;
            case NORMAL -> 14;
        };
    }

    public static boolean suppressStreamsSpeculation(Stage stage) {
        return stage == Stage.PROTECTED || stage == Stage.RECOVERY_HOLD;
    }
}
