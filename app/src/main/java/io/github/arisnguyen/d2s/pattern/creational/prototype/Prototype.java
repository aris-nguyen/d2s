package io.github.arisnguyen.d2s.pattern.creational.prototype;

/**
 * Prototype contract: an object that can produce an independent deep copy of itself.
 *
 * <p>Used instead of {@link Cloneable}/{@code Object.clone()}, which is shallow by default, throws
 * checked exceptions and bypasses constructors.
 *
 * @param <T> the concrete type returned by {@link #copy()}
 */
public interface Prototype<T extends Prototype<T>> {

    /** Returns a deep copy: mutating the copy must never affect the original, and vice versa. */
    T copy();
}
