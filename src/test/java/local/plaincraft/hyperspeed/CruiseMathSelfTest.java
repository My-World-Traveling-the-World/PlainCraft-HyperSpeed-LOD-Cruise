package local.plaincraft.hyperspeed;

public final class CruiseMathSelfTest {
    private CruiseMathSelfTest() {
    }

    public static void main(String[] arguments) {
        long[] eastCorridor = CruiseCorridor.chunkPositions(100, -20, 1.0, 0.0);
        require(eastCorridor.length == CruiseCorridor.CHUNK_COUNT);
        require(unique(eastCorridor));
        require(eastCorridor[0] == CruiseCorridor.pack(101, -21));
        require(eastCorridor[17] == CruiseCorridor.pack(106, -19));
        long[] diagonalCorridor = CruiseCorridor.chunkPositions(0, 0, 1.0, 1.0);
        require(diagonalCorridor.length == CruiseCorridor.CHUNK_COUNT);
        require(unique(diagonalCorridor));
        require(CruiseCorridor.nearestDirectionSector(1.0, 0.0) == 0);
        require(CruiseCorridor.nearestDirectionSector(1.0, 1.0) == 1);
        require(CruiseCorridor.stabilizeDirectionSector(0, polarX(29.0), polarZ(29.0), 7.5) == 0);
        require(CruiseCorridor.stabilizeDirectionSector(0, polarX(31.0), polarZ(31.0), 7.5) == 1);
        require(CruiseCorridor.stabilizeDirectionSector(1, polarX(16.0), polarZ(16.0), 7.5) == 1);
        require(CruiseCorridor.stabilizeDirectionSector(1, polarX(14.0), polarZ(14.0), 7.5) == 0);
        long[] northCorridor = CruiseCorridor.chunkPositions(20, 30, 2);
        require(northCorridor[0] == CruiseCorridor.pack(21, 31));
        require(northCorridor[17] == CruiseCorridor.pack(19, 36));
        require(close(CruiseMath.stabilizeSpeed(6.0, 0.0, 0.94), 5.64));
        require(close(CruiseMath.stabilizeSpeed(2.0, 6.0, 0.94), 6.0));
        require(close(CruiseMath.stabilizeSpeed(Double.NaN, 4.0, 0.94), 4.0));
        double heldSpeed = 6.0;
        for (int tick = 0; tick < 20; ++tick) {
            heldSpeed = CruiseMath.stabilizeSpeed(heldSpeed, 0.0, 0.94);
        }
        require(heldSpeed > 1.5);
        System.out.println("CruiseMathSelfTest passed");
    }

    private static void require(boolean condition) {
        if (!condition) {
            throw new AssertionError("Cruise math invariant failed");
        }
    }

    private static boolean close(double first, double second) {
        return Math.abs(first - second) < 1.0E-9;
    }

    private static boolean unique(long[] values) {
        for (int left = 0; left < values.length; ++left) {
            for (int right = left + 1; right < values.length; ++right) {
                if (values[left] == values[right]) {
                    return false;
                }
            }
        }
        return true;
    }

    private static double polarX(double degrees) {
        return Math.cos(Math.toRadians(degrees));
    }

    private static double polarZ(double degrees) {
        return Math.sin(Math.toRadians(degrees));
    }
}
