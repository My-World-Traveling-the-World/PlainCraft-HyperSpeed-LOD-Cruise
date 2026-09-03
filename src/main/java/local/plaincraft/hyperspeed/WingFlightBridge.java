package local.plaincraft.hyperspeed;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Optional;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.player.LocalPlayer;

final class WingFlightBridge {
    private static final Candidate[] CANDIDATES = {
            new Candidate(
                    "wings_ac",
                    "Wings: AC",
                    "official.qinglizuiyue.wingsac.init.ModRegistry",
                    "official.qinglizuiyue.wingsac.flight.FlightCapability",
                    "official.qinglizuiyue.wingsac.flight.WingEnchantments"),
            new Candidate(
                    "fantasticwings",
                    "Fantastic Wings",
                    "fuzs.fantasticwings.init.ModRegistry",
                    "fuzs.fantasticwings.flight.FlightCapability",
                    "fuzs.fantasticwings.flight.WingEnchantments")
    };

    private static volatile Adapter adapter;
    private static volatile boolean initialized;
    private static volatile boolean failed;

    private WingFlightBridge() {
    }

    static Observation observe(LocalPlayer player) {
        Adapter current = resolveAdapter();
        if (current == null) {
            return Observation.NONE;
        }
        try {
            return current.observe(player);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException exception) {
            disable(current, exception);
            return Observation.NONE;
        }
    }

    static boolean isOperational() {
        return resolveAdapter() != null;
    }

    private static Adapter resolveAdapter() {
        if (initialized) {
            return failed ? null : adapter;
        }
        synchronized (WingFlightBridge.class) {
            if (initialized) {
                return failed ? null : adapter;
            }
            FabricLoader loader = FabricLoader.getInstance();
            boolean foundLoadedMod = false;
            for (Candidate candidate : CANDIDATES) {
                if (!loader.isModLoaded(candidate.modId())) {
                    continue;
                }
                foundLoadedMod = true;
                try {
                    adapter = Adapter.create(candidate);
                    initialized = true;
                    HyperSpeedCruiseClient.LOGGER.info(
                            "Wing flight bridge active: {} ({})",
                            candidate.displayName(),
                            candidate.modId());
                    return adapter;
                } catch (ReflectiveOperationException | LinkageError | RuntimeException exception) {
                    HyperSpeedCruiseClient.LOGGER.error(
                            "Could not initialize wing flight bridge for {} ({})",
                            candidate.displayName(),
                            candidate.modId(),
                            exception);
                }
            }
            initialized = true;
            failed = true;
            if (foundLoadedMod) {
                HyperSpeedCruiseClient.LOGGER.error("No loaded wing mod exposed a compatible flight API");
            } else {
                HyperSpeedCruiseClient.LOGGER.warn(
                        "No supported wing mod loaded; expected wings_ac or fantasticwings");
            }
            return null;
        }
    }

    private static void disable(Adapter current, Throwable exception) {
        synchronized (WingFlightBridge.class) {
            if (adapter != current || failed) {
                return;
            }
            failed = true;
            HyperSpeedCruiseClient.LOGGER.error(
                    "Wing flight bridge disabled after runtime failure: {} ({})",
                    current.candidate().displayName(),
                    current.candidate().modId(),
                    exception);
        }
    }

    record Observation(boolean flying, boolean limitBreak) {
        private static final Observation NONE = new Observation(false, false);
    }

    private record Candidate(
            String modId,
            String displayName,
            String registryClass,
            String capabilityClass,
            String enchantmentsClass) {
    }

    private record Adapter(
            Candidate candidate,
            Object capabilityKey,
            Method getIfProvided,
            Method isFlying,
            Method hasLimitBreak) {

        static Adapter create(Candidate candidate) throws ReflectiveOperationException {
            ClassLoader classLoader = WingFlightBridge.class.getClassLoader();
            Class<?> registryClass = Class.forName(candidate.registryClass(), true, classLoader);
            Field capabilityField = registryClass.getField("FLIGHT_CAPABILITY");
            Object capabilityKey = capabilityField.get(null);
            Method getIfProvided = findMethod(capabilityField.getType(), "getIfProvided", 1);

            Class<?> capabilityClass = Class.forName(candidate.capabilityClass(), true, classLoader);
            Method isFlying = capabilityClass.getMethod("isFlying");

            Class<?> enchantmentsClass = Class.forName(candidate.enchantmentsClass(), true, classLoader);
            Method hasLimitBreak = findMethod(enchantmentsClass, "hasLimitBreak", 1);
            return new Adapter(candidate, capabilityKey, getIfProvided, isFlying, hasLimitBreak);
        }

        Observation observe(LocalPlayer player) throws ReflectiveOperationException {
            Object result = this.getIfProvided.invoke(this.capabilityKey, player);
            if (!(result instanceof Optional<?> optional) || optional.isEmpty()) {
                return Observation.NONE;
            }
            Object capability = optional.get();
            boolean flying = Boolean.TRUE.equals(this.isFlying.invoke(capability));
            boolean limitBreak = flying && Boolean.TRUE.equals(this.hasLimitBreak.invoke(null, player));
            return new Observation(flying, limitBreak);
        }

        private static Method findMethod(Class<?> owner, String name, int parameterCount)
                throws NoSuchMethodException {
            for (Method method : owner.getMethods()) {
                if (method.getName().equals(name) && method.getParameterCount() == parameterCount) {
                    return method;
                }
            }
            throw new NoSuchMethodException(owner.getName() + "#" + name + "/" + parameterCount);
        }
    }
}
