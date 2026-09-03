package local.plaincraft.hyperspeed;

public final class CruiseVoxySingleLodPolicy {
    public static final int MINIMUM_LOD_LEVEL = 0;
    public static final int MAXIMUM_LOD_LEVEL = 4;
    private static final String TRAVERSAL_SHADER_ID = "voxy:lod/hierarchical/traversal_dev.comp";
    private static final String ORIGINAL_DESCENT = """
            bool shouldDecend() {
                return _screenSize > minSSS;
            }
            """;
    private static final String LOCKED_DESCENT = """
            bool shouldDecend() {
                if (minSSS < 0.0f) {
                    uint plaincraftTargetLod = uint(clamp(int((-minSSS) - 1.0f), 0, 4));
                    return node22.lodLevel > plaincraftTargetLod;
                }
                return _screenSize > minSSS;
            }
            """;

    private CruiseVoxySingleLodPolicy() {
    }

    public static float traversalUniform(float original, boolean lockEnabled, int lodLevel) {
        if (!lockEnabled) {
            return original;
        }
        return -(clampLodLevel(lodLevel) + 1.0f);
    }

    public static int decodeLockedLod(float uniform) {
        if (uniform >= 0.0f) {
            return -1;
        }
        return clampLodLevel((int) ((-uniform) - 1.0f));
    }

    public static boolean shouldDescend(int currentLod, float screenSize, float uniform) {
        int lockedLod = decodeLockedLod(uniform);
        if (lockedLod >= 0) {
            return currentLod > lockedLod;
        }
        return screenSize > uniform;
    }

    public static String patchTraversalShader(String id, String source) {
        if (!TRAVERSAL_SHADER_ID.equals(id)) {
            return source;
        }
        if (source == null || !source.contains(ORIGINAL_DESCENT)) {
            throw new IllegalStateException("Voxy traversal shader descent function did not match 0.2.15-beta");
        }
        return source.replace(ORIGINAL_DESCENT, LOCKED_DESCENT);
    }

    private static int clampLodLevel(int lodLevel) {
        return Math.max(MINIMUM_LOD_LEVEL, Math.min(MAXIMUM_LOD_LEVEL, lodLevel));
    }
}
