package local.plaincraft.hyperspeed;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public final class IdentityAppendingIterableSelfTest {
    private IdentityAppendingIterableSelfTest() {
    }

    public static void main(String[] arguments) {
        Object required = new Object();
        AtomicInteger appendCount = new AtomicInteger();

        List<Object> present = collect(IdentityAppendingIterable.wrap(
                List.of(new Object(), required, new Object()),
                required,
                appendCount::incrementAndGet));
        require(identityCount(present, required) == 1);
        require(appendCount.get() == 0);

        List<Object> missing = collect(IdentityAppendingIterable.wrap(
                List.of(new Object(), new Object()),
                required,
                appendCount::incrementAndGet));
        require(identityCount(missing, required) == 1);
        require(missing.get(missing.size() - 1) == required);
        require(appendCount.get() == 1);

        Iterator<Object> empty = IdentityAppendingIterable.wrap(
                List.of(),
                required,
                appendCount::incrementAndGet).iterator();
        require(empty.hasNext());
        require(empty.hasNext());
        require(empty.next() == required);
        require(!empty.hasNext());
        require(appendCount.get() == 2);

        Object equalButDifferent = new String("player");
        Object requiredString = new String("player");
        List<Object> identitySensitive = collect(IdentityAppendingIterable.wrap(
                List.of(equalButDifferent),
                requiredString,
                appendCount::incrementAndGet));
        require(identitySensitive.size() == 2);
        require(identitySensitive.get(1) == requiredString);
        require(appendCount.get() == 3);
        System.out.println("IdentityAppendingIterableSelfTest passed");
    }

    private static List<Object> collect(Iterable<Object> values) {
        List<Object> result = new ArrayList<>();
        values.forEach(result::add);
        return result;
    }

    private static int identityCount(List<Object> values, Object target) {
        int count = 0;
        for (Object value : values) {
            if (value == target) {
                ++count;
            }
        }
        return count;
    }

    private static void require(boolean condition) {
        if (!condition) {
            throw new AssertionError("Identity-appending iterable invariant failed");
        }
    }
}
