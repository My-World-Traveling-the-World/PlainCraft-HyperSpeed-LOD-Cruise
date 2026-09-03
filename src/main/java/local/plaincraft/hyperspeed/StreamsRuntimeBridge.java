package local.plaincraft.hyperspeed;

import java.lang.reflect.Field;
import java.util.concurrent.ThreadPoolExecutor;

/** Runtime bridge for StreamsReflowing 2.12+, whose private names are obfuscated. */
public final class StreamsRuntimeBridge {
    private static final String PREFETCHER = "dev.streamsreflowing.worldgen.StreamPrefetcher";
    private static final int MIN_POOL_SIZE = 1;
    private static volatile Field prefetchPool;
    private static volatile boolean lookupComplete;

    private StreamsRuntimeBridge() {
    }

    public static void applyCruiseLimit() {
        ThreadPoolExecutor pool = findPrefetchPool();
        if (pool == null) {
            return;
        }
        int target = Math.max(MIN_POOL_SIZE,
                Math.min(64, CruiseState.streamsPrefetchThreadLimit()));
        resize(pool, target);
    }

    public static void clearPending() {
        try {
            Class<?> owner = Class.forName(PREFETCHER, false,
                    StreamsRuntimeBridge.class.getClassLoader());
            owner.getMethod("clearPending").invoke(null);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException ignored) {
            // Streams is optional; a missing or changed API must not break the client.
        }
    }

    private static ThreadPoolExecutor findPrefetchPool() {
        Field cached = prefetchPool;
        if (cached != null) {
            try {
                return (ThreadPoolExecutor) cached.get(null);
            } catch (IllegalAccessException | RuntimeException ignored) {
                prefetchPool = null;
            }
        }
        if (lookupComplete) {
            return null;
        }
        synchronized (StreamsRuntimeBridge.class) {
            if (lookupComplete) {
                return null;
            }
            try {
                Class<?> owner = Class.forName(PREFETCHER, false,
                        StreamsRuntimeBridge.class.getClassLoader());
                Field candidate = null;
                for (Field field : owner.getDeclaredFields()) {
                    if (!ThreadPoolExecutor.class.isAssignableFrom(field.getType())) {
                        continue;
                    }
                    field.setAccessible(true);
                    ThreadPoolExecutor pool = (ThreadPoolExecutor) field.get(null);
                    // Streams has a two-thread urgent pool and a larger prefetch pool.
                    if (pool != null && pool.getMaximumPoolSize() > 2) {
                        candidate = field;
                        break;
                    }
                }
                prefetchPool = candidate;
            } catch (ReflectiveOperationException | LinkageError | RuntimeException ignored) {
                prefetchPool = null;
            } finally {
                lookupComplete = true;
            }
            try {
                return prefetchPool == null ? null : (ThreadPoolExecutor) prefetchPool.get(null);
            } catch (IllegalAccessException | RuntimeException ignored) {
                return null;
            }
        }
    }

    private static void resize(ThreadPoolExecutor pool, int target) {
        try {
            int maximum = pool.getMaximumPoolSize();
            if (target >= maximum) {
                pool.setMaximumPoolSize(target);
                pool.setCorePoolSize(target);
            } else {
                pool.setCorePoolSize(target);
                pool.setMaximumPoolSize(target);
            }
        } catch (IllegalArgumentException | SecurityException ignored) {
            // A concurrent Streams shutdown or pool replacement is harmless.
        }
    }
}
