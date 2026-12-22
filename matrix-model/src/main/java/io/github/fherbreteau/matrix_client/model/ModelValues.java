package io.github.fherbreteau.matrix_client.model;

import java.lang.reflect.Array;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Utilities for immutable values exposed by Matrix model records. */
public final class ModelValues {

    private ModelValues() {
    }

    /**
     * Recursively copies collection values into insertion-ordered immutable collections.
     *
     * @param <T>   the value type
     * @param value the value to copy
     * @return an immutable copy of collection values, or the unchanged scalar
     */
    @SuppressWarnings("unchecked")
    public static <T> T immutableValue(T value) {
        return (T) immutableCopy(value);
    }

    /**
     * Recursively copies supported collection values into immutable insertion-ordered collections.
     *
     * @param value the value to copy
     * @return an immutable copy for collection values, or the original scalar value
     */
    public static Object immutableCopy(Object value) {
        if (value instanceof Map<?, ?> map) {
            Map<Object, Object> copy = new LinkedHashMap<>();
            map.forEach((key, item) -> copy.put(immutableCopy(key), immutableCopy(item)));
            return Collections.unmodifiableMap(copy);
        }
        if (value instanceof List<?> list) {
            List<Object> copy = new ArrayList<>(list.size());
            list.forEach(item -> copy.add(immutableCopy(item)));
            return Collections.unmodifiableList(copy);
        }
        if (value instanceof Set<?> set) {
            Set<Object> copy = new LinkedHashSet<>();
            set.forEach(item -> copy.add(immutableCopy(item)));
            return Collections.unmodifiableSet(copy);
        }
        if (value instanceof Iterable<?> iterable) {
            List<Object> copy = new ArrayList<>();
            iterable.forEach(item -> copy.add(immutableCopy(item)));
            return Collections.unmodifiableList(copy);
        }
        if (value != null && value.getClass().isArray()) {
            List<Object> copy = new ArrayList<>();
            for (int index = 0; index < Array.getLength(value); index++) {
                copy.add(immutableCopy(Array.get(value, index)));
            }
            return Collections.unmodifiableList(copy);
        }
        return value;
    }

    /**
     * Recursively copies a list into an immutable list.
     *
     * @param <T>  the element type
     * @param list the list to copy
     * @return an immutable recursive copy
     */
    @SuppressWarnings("unchecked")
    public static <T> List<T> immutableList(List<T> list) {
        return (List<T>) immutableCopy(list);
    }

    /**
     * Recursively copies a set into an insertion-ordered immutable set.
     *
     * @param <T> the element type
     * @param set the set to copy
     * @return an immutable recursive copy
     */
    @SuppressWarnings("unchecked")
    public static <T> Set<T> immutableSet(Set<T> set) {
        return (Set<T>) immutableCopy(set);
    }

    /**
     * Recursively copies a map into an insertion-ordered immutable map.
     *
     * @param <K> the key type
     * @param <V> the value type
     * @param map the map to copy
     * @return an immutable recursive copy
     */
    @SuppressWarnings("unchecked")
    public static <K, V> Map<K, V> immutableMap(Map<K, V> map) {
        return (Map<K, V>) immutableCopy(map);
    }
}
