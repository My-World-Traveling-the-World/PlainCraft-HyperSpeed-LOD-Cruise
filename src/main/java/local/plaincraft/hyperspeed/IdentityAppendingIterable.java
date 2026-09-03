package local.plaincraft.hyperspeed;

import java.util.Collections;
import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Objects;

final class IdentityAppendingIterable<T> implements Iterable<T> {
    private final Iterable<? extends T> source;
    private final T required;
    private final Runnable onAppend;

    private IdentityAppendingIterable(
            Iterable<? extends T> source,
            T required,
            Runnable onAppend) {
        this.source = source == null ? Collections.emptyList() : source;
        this.required = Objects.requireNonNull(required);
        this.onAppend = Objects.requireNonNull(onAppend);
    }

    static <T> Iterable<T> wrap(
            Iterable<? extends T> source,
            T required,
            Runnable onAppend) {
        return new IdentityAppendingIterable<>(source, required, onAppend);
    }

    @Override
    public Iterator<T> iterator() {
        Iterator<? extends T> delegate = source.iterator();
        return new Iterator<>() {
            private boolean sawRequired;
            private boolean appended;

            @Override
            public boolean hasNext() {
                return delegate.hasNext() || !sawRequired && !appended;
            }

            @Override
            public T next() {
                if (delegate.hasNext()) {
                    T value = delegate.next();
                    if (value == required) {
                        sawRequired = true;
                    }
                    return value;
                }
                if (!sawRequired && !appended) {
                    appended = true;
                    onAppend.run();
                    return required;
                }
                throw new NoSuchElementException();
            }
        };
    }
}
