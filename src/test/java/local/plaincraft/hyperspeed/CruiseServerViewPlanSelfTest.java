package local.plaincraft.hyperspeed;

public final class CruiseServerViewPlanSelfTest {
    private CruiseServerViewPlanSelfTest() {
    }

    public static void main(String[] arguments) {
        checkConstants();
        checkDecisions();
        checkDimensionRestore();
        checkTargets();
        System.out.println("CruiseServerViewPlanSelfTest passed");
    }

    private static void checkConstants() {
        expect(CruiseServerViewPlan.CRUISE_VIEW_DISTANCE == 3,
                "cruise view distance must stay 3");
        expect(CruiseServerViewPlan.NORMAL_VIEW_DISTANCE == 6,
                "normal view distance must stay 6");
    }

    private static void checkDecisions() {
        expect(CruiseServerViewPlan.decide(true, true, true, true, 1)
                        == CruiseServerViewPlan.Decision.ENGAGE,
                "single player cruise must engage");
        expect(CruiseServerViewPlan.decide(false, true, true, true, 1)
                        == CruiseServerViewPlan.Decision.RESTORE,
                "inactive cruise must restore");
        expect(CruiseServerViewPlan.decide(true, false, true, true, 1)
                        == CruiseServerViewPlan.Decision.RESTORE,
                "disabled integrated-server tuning must restore");
        expect(CruiseServerViewPlan.decide(true, true, false, true, 1)
                        == CruiseServerViewPlan.Decision.RESTORE,
                "missing server must restore");
        expect(CruiseServerViewPlan.decide(true, true, true, false, 1)
                        == CruiseServerViewPlan.Decision.RESTORE,
                "missing player must restore");
        expect(CruiseServerViewPlan.decide(true, true, true, true, 2)
                        == CruiseServerViewPlan.Decision.RESTORE,
                "multiplayer must restore");
        expect(CruiseServerViewPlan.decide(true, true, true, true, 0)
                        == CruiseServerViewPlan.Decision.RESTORE,
                "empty server must restore");
    }

    private static void checkDimensionRestore() {
        expect(!CruiseServerViewPlan.requiresPreviousDimensionRestore(null, "minecraft:overworld"),
                "no previous dimension needs no restore");
        expect(!CruiseServerViewPlan.requiresPreviousDimensionRestore(
                        "minecraft:overworld", "minecraft:overworld"),
                "same dimension needs no restore");
        expect(CruiseServerViewPlan.requiresPreviousDimensionRestore(
                        "minecraft:overworld", "minecraft:the_nether"),
                "changed dimension must restore the previous one");
        expect(CruiseServerViewPlan.requiresPreviousDimensionRestore("minecraft:overworld", null),
                "losing the current dimension must restore the previous one");
    }

    private static void checkTargets() {
        expect(CruiseServerViewPlan.targetViewDistance(CruiseServerViewPlan.Decision.ENGAGE) == 3,
                "engage target must be 3");
        expect(CruiseServerViewPlan.targetViewDistance(CruiseServerViewPlan.Decision.RESTORE) == 6,
                "restore target must be 6");
    }

    private static void expect(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
