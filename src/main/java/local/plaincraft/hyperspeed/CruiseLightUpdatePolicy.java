package local.plaincraft.hyperspeed;

public final class CruiseLightUpdatePolicy {
    private CruiseLightUpdatePolicy() {
    }

    public static boolean capturesLightRemeshes(CruiseResourcePolicy.Stage stage) {
        return stage == CruiseResourcePolicy.Stage.PROTECTED
                || stage == CruiseResourcePolicy.Stage.RECOVERY_HOLD
                || stage == CruiseResourcePolicy.Stage.RECOVERY_RAMP;
    }

    public static boolean drainsLightRemeshes(CruiseResourcePolicy.Stage stage) {
        return stage == CruiseResourcePolicy.Stage.RECOVERY_RAMP
                || stage == CruiseResourcePolicy.Stage.NORMAL;
    }

    public static boolean isWithinHorizontalRadius(
            int sectionX,
            int sectionZ,
            int playerChunkX,
            int playerChunkZ,
            int radiusChunks) {
        return Math.max(
                Math.abs(sectionX - playerChunkX),
                Math.abs(sectionZ - playerChunkZ)) <= Math.max(0, radiusChunks);
    }
}
