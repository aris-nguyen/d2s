package io.github.arisnguyen.d2s.pattern.behavioral.visitor;

/**
 * Operation over every {@link CartItem} type, producing a result of type {@code R}.
 * Stateless visitors that return their result are reusable and thread-safe.
 *
 * @param <R> result type of the operation
 */
public interface CartItemVisitor<R> {
    R visitBook(CartItem.Book book);

    R visitElectronic(CartItem.Electronic electronic);

    R visitFood(CartItem.Food food);
}
