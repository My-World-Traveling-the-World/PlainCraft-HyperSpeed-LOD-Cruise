package local.plaincraft.hyperspeed;

/**
 * Pure decision logic for the integrated-server cruise view distance.
 *
 * <p>The cruise profile never touches {@code PlayerList.setViewDistance}, because that call
 * broadcasts {@code ClientboundSetChunkCacheRadiusPacket} and therefore changes the client's
 * effective render distance, which forces Sodium to reload its render section manager and
 * restart its worker threads. Only {@code ServerChunkCache.setViewDistance} is used, which
 * adjusts server-side chunk tracking and tickets without any radius packet.
 */
public final class CruiseServerViewPlan {
    public static final int CRUISE_VIEW_DISTANCE = 3;
    public static final int NORMAL_VIEW_DISTANCE = 6;

    public enum Decision {
        ENGAGE,
        RESTORE
    }

    private CruiseServerViewPlan() {
    }

    /**
     * Decides whether the integrated server should hold the cruise view distance or restore the
     * normal one. Any doubt resolves to {@link Decision#RESTORE}.
     */
    public static Decision decide(
            boolean cruiseRequested,
            boolean tuningEnabled,
            boolean serverAvailable,
            boolean playerAvailable,
            int playerCount) {
        if (!cruiseRequested || !tuningEnabled || !serverAvailable || !playerAvailable) {
            return Decision.RESTORE;
        }
        return playerCount == 1 ? Decision.ENGAGE : Decision.RESTORE;
    }

    /**
     * Returns true when a previously held dimension must be restored to the normal view distance
     * before the new dimension is lowered.
     */
    public static boolean requiresPreviousDimensionRestore(Object previousDimension, Object currentDimension) {
        return previousDimension != null && !previousDimension.equals(currentDimension);
    }

    public static int targetViewDistance(Decision decision) {
        return decision == Decision.ENGAGE ? CRUISE_VIEW_DISTANCE : NORMAL_VIEW_DISTANCE;
    }
}
