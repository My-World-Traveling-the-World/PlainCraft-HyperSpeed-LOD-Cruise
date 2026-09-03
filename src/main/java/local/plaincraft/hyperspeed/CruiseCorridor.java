package local.plaincraft.hyperspeed;

/** Builds the fixed, forward-only collision and LOD corridor. */
public final class CruiseCorridor {
    public static final int FORWARD_CHUNKS = 6;
    public static final int HALF_WIDTH_CHUNKS = 1;
    public static final int CHUNK_COUNT = FORWARD_CHUNKS * (HALF_WIDTH_CHUNKS * 2 + 1);

    private static final int[] FORWARD_X = {1, 1, 0, -1, -1, -1, 0, 1};
    private static final int[] FORWARD_Z = {0, 1, 1, 1, 0, -1, -1, -1};

    private CruiseCorridor() {
    }

    public static long[] chunkPositions(int playerChunkX, int playerChunkZ, double directionX, double directionZ) {
        return chunkPositions(playerChunkX, playerChunkZ, nearestDirectionSector(directionX, directionZ));
    }

    public static long[] chunkPositions(int playerChunkX, int playerChunkZ, int directionSector) {
        int direction = Math.floorMod(directionSector, FORWARD_X.length);
        int forwardX = FORWARD_X[direction];
        int forwardZ = FORWARD_Z[direction];
        int leftX = -forwardZ;
        int leftZ = forwardX;
        long[] positions = new long[CHUNK_COUNT];
        int index = 0;
        for (int forward = 1; forward <= FORWARD_CHUNKS; ++forward) {
            int centerX = playerChunkX + forwardX * forward;
            int centerZ = playerChunkZ + forwardZ * forward;
            for (int lateral = -HALF_WIDTH_CHUNKS; lateral <= HALF_WIDTH_CHUNKS; ++lateral) {
                positions[index++] = pack(centerX + leftX * lateral, centerZ + leftZ * lateral);
            }
        }
        return positions;
    }

    static int nearestDirectionSector(double directionX, double directionZ) {
        if (!Double.isFinite(directionX) || !Double.isFinite(directionZ)
                || Math.hypot(directionX, directionZ) < 1.0E-4) {
            return 0;
        }
        double sector = Math.atan2(directionZ, directionX) / (Math.PI / 4.0);
        return Math.floorMod((int) Math.round(sector), 8);
    }

    static int stabilizeDirectionSector(
            int currentSector,
            double directionX,
            double directionZ,
            double hysteresisDegrees) {
        int current = Math.floorMod(currentSector, FORWARD_X.length);
        if (!Double.isFinite(directionX) || !Double.isFinite(directionZ)
                || Math.hypot(directionX, directionZ) < 1.0E-4) {
            return current;
        }
        double angle = Math.atan2(directionZ, directionX);
        double center = current * (Math.PI / 4.0);
        double delta = Math.atan2(Math.sin(angle - center), Math.cos(angle - center));
        double clampedHysteresis = Math.max(0.0, Math.min(20.0, hysteresisDegrees));
        double switchThreshold = Math.PI / 8.0 + Math.toRadians(clampedHysteresis);
        if (Math.abs(delta) <= switchThreshold) {
            return current;
        }
        return nearestDirectionSector(directionX, directionZ);
    }

    static int forwardX(int directionSector) {
        return FORWARD_X[Math.floorMod(directionSector, FORWARD_X.length)];
    }

    static int forwardZ(int directionSector) {
        return FORWARD_Z[Math.floorMod(directionSector, FORWARD_Z.length)];
    }

    public static long pack(int chunkX, int chunkZ) {
        return (long) chunkX << 32 | (long) chunkZ & 0xFFFFFFFFL;
    }
}
