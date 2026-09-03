package dev.micr.vss.networking.client;

public final class CruiseScanResultFactory {
    private CruiseScanResultFactory() {
    }

    public static Object create(long[] positions, long[] timestamps, int count) {
        return new SpiralScanner.ScanResult(positions, timestamps, count);
    }
}
