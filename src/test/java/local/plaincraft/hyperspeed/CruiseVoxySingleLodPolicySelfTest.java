package local.plaincraft.hyperspeed;

public final class CruiseVoxySingleLodPolicySelfTest {
    private CruiseVoxySingleLodPolicySelfTest() {
    }

    public static void main(String[] args) {
        float original = 0.125f;
        assertFloat(original, CruiseVoxySingleLodPolicy.traversalUniform(original, false, 2),
                "disabled lock must preserve Voxy threshold");

        float locked = CruiseVoxySingleLodPolicy.traversalUniform(original, true, 2);
        assertFloat(-3.0f, locked, "LOD 2 must encode as -3");
        assertEquals(2, CruiseVoxySingleLodPolicy.decodeLockedLod(locked), "encoded level");
        assertTrue(CruiseVoxySingleLodPolicy.shouldDescend(4, 0.0f, locked), "LOD 4 must descend");
        assertTrue(CruiseVoxySingleLodPolicy.shouldDescend(3, 0.0f, locked), "LOD 3 must descend");
        assertFalse(CruiseVoxySingleLodPolicy.shouldDescend(2, 999.0f, locked), "LOD 2 must stop");
        assertFalse(CruiseVoxySingleLodPolicy.shouldDescend(1, 999.0f, locked), "finer fallback must stop");

        assertTrue(CruiseVoxySingleLodPolicy.shouldDescend(3, 0.2f, original),
                "normal screen-space traversal must remain active");
        assertFalse(CruiseVoxySingleLodPolicy.shouldDescend(3, 0.1f, original),
                "normal threshold must remain active");

        assertEquals(0, CruiseVoxySingleLodPolicy.decodeLockedLod(
                CruiseVoxySingleLodPolicy.traversalUniform(original, true, -5)), "minimum clamp");
        assertEquals(4, CruiseVoxySingleLodPolicy.decodeLockedLod(
                CruiseVoxySingleLodPolicy.traversalUniform(original, true, 9)), "maximum clamp");

        String source = "header\n" + """
                bool shouldDecend() {
                    return _screenSize > minSSS;
                }
                """ + "footer\n";
        String patched = CruiseVoxySingleLodPolicy.patchTraversalShader(
                "voxy:lod/hierarchical/traversal_dev.comp", source);
        assertTrue(patched.contains("plaincraftTargetLod"), "traversal shader must be patched");
        assertFalse(patched.contains("bool shouldDecend() {\n    return _screenSize > minSSS;"),
                "original traversal body must be replaced");
        assertEquals(source, CruiseVoxySingleLodPolicy.patchTraversalShader("voxy:other.comp", source),
                "unrelated shaders must remain unchanged");

        System.out.println("CruiseVoxySingleLodPolicySelfTest passed");
    }

    private static void assertFloat(float expected, float actual, String label) {
        if (Float.compare(expected, actual) != 0) {
            throw new AssertionError(label + ": expected " + expected + " but got " + actual);
        }
    }

    private static void assertEquals(int expected, int actual, String label) {
        if (expected != actual) {
            throw new AssertionError(label + ": expected " + expected + " but got " + actual);
        }
    }

    private static void assertEquals(String expected, String actual, String label) {
        if (!expected.equals(actual)) {
            throw new AssertionError(label);
        }
    }

    private static void assertTrue(boolean value, String label) {
        if (!value) {
            throw new AssertionError(label);
        }
    }

    private static void assertFalse(boolean value, String label) {
        assertTrue(!value, label);
    }
}
