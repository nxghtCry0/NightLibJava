// src/main/java/dev/nightlib/model/NightBinding.java
package dev.nightlib.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;

public final class NightBinding<T> {
    private final Supplier<T> getter;
    private final Consumer<T> setter;
    private final List<Consumer<T>> listeners = new ArrayList<>(2);

    private NightBinding(Supplier<T> getter, Consumer<T> setter) {
        this.getter = Objects.requireNonNull(getter, "getter");
        this.setter = Objects.requireNonNull(setter, "setter");
    }

    public static <T> NightBinding<T> of(Supplier<T> getter, Consumer<T> setter) {
        return new NightBinding<>(getter, setter);
    }

    public static <T> NightBinding<T> value(T initialValue) {
        return value(initialValue, null);
    }

    public static <T> NightBinding<T> value(T initialValue, Consumer<T> onChange) {
        final Object[] box = new Object[]{initialValue};
        @SuppressWarnings("unchecked")
        NightBinding<T> binding = new NightBinding<>(
            () -> (T) box[0],
            next -> box[0] = next
        );
        if (onChange != null) {
            binding.onChange(onChange);
        }
        return binding;
    }

    public T get() {
        return getter.get();
    }

    public void set(T newValue) {
        set(newValue, true);
    }

    public void set(T newValue, boolean notifyListeners) {
        T prev = getter.get();
        setter.accept(newValue);
        if (notifyListeners && !Objects.equals(prev, newValue)) {
            for (Consumer<T> listener : listeners) {
                listener.accept(newValue);
            }
        }
    }

    public NightBinding<T> onChange(Consumer<T> listener) {
        if (listener != null) {
            listeners.add(listener);
        }
        return this;
    }
}
