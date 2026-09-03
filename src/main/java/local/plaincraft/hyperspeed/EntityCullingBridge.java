package local.plaincraft.hyperspeed;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.entity.Entity;

final class EntityCullingBridge {
    private static final String MOD_ID = "entityculling";
    private static final String CULLABLE_CLASS =
            "dev.tr7zw.entityculling.versionless.access.Cullable";
    private static volatile boolean initialized;
    private static volatile Class<?> cullableClass;
    private static volatile MethodHandle setCulled;
    private static volatile MethodHandle setOutOfCamera;
    private static volatile boolean failureLogged;

    private EntityCullingBridge() {
    }

    static boolean forceVisible(Entity entity) {
        initialize();
        Class<?> currentClass = cullableClass;
        MethodHandle currentSetCulled = setCulled;
        MethodHandle currentSetOutOfCamera = setOutOfCamera;
        if (entity == null
                || currentClass == null
                || currentSetCulled == null
                || currentSetOutOfCamera == null
                || !currentClass.isInstance(entity)) {
            return false;
        }
        try {
            currentSetCulled.invoke(entity, false);
            currentSetOutOfCamera.invoke(entity, false);
            return true;
        } catch (Throwable throwable) {
            if (!failureLogged) {
                failureLogged = true;
                HyperSpeedCruiseClient.LOGGER.warn(
                        "Could not keep the local player visible to EntityCulling; compatibility bridge disabled",
                        throwable);
            }
            cullableClass = null;
            setCulled = null;
            setOutOfCamera = null;
            return false;
        }
    }

    private static void initialize() {
        if (initialized) {
            return;
        }
        synchronized (EntityCullingBridge.class) {
            if (initialized) {
                return;
            }
            initialized = true;
            if (!FabricLoader.getInstance().isModLoaded(MOD_ID)) {
                return;
            }
            try {
                Class<?> type = Class.forName(
                        CULLABLE_CLASS,
                        false,
                        EntityCullingBridge.class.getClassLoader());
                MethodHandles.Lookup lookup = MethodHandles.publicLookup();
                cullableClass = type;
                setCulled = lookup.findVirtual(
                        type,
                        "setCulled",
                        MethodType.methodType(void.class, boolean.class));
                setOutOfCamera = lookup.findVirtual(
                        type,
                        "setOutOfCamera",
                        MethodType.methodType(void.class, boolean.class));
                HyperSpeedCruiseClient.LOGGER.info(
                        "EntityCulling local-player visibility bridge active");
            } catch (Throwable throwable) {
                if (!failureLogged) {
                    failureLogged = true;
                    HyperSpeedCruiseClient.LOGGER.warn(
                            "EntityCulling is loaded but its local-player visibility bridge could not initialize",
                            throwable);
                }
                cullableClass = null;
                setCulled = null;
                setOutOfCamera = null;
            }
        }
    }
}
