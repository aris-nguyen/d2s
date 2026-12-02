package io.github.arisnguyen.d2s.dsa.stack;

import java.util.Iterator;
import java.util.NoSuchElementException;

import io.github.arisnguyen.d2s.dsa.list.arraylist.ArrayList;

/**
 * LIFO stack stored in the repository's {@link ArrayList}; the tail of the
 * list is the top of the stack.
 *
 * <p>
 * <b>Problem it solves:</b> remembering things in the reverse order they
 * happened - undo history, pending open brackets, call frames - where only
 * the most recent item is ever touched. Pushing and popping at the tail of a
 * dynamic array needs no shifting and is cache friendly.
 *
 * <p>
 * <b>Complexity</b> (n = size): {@code push} amortized O(1) (occasional O(n)
 * resize); {@code pop}, {@code top}, {@code size}, {@code isEmpty}: O(1);
 * {@code clear}: O(n); iteration: O(n) total.
 *
 * <p>
 * Not thread-safe. The iterator (bottom to top) is fail-fast because it is
 * the backing list's iterator.
 *
 * @param <T> element type; {@code null} elements are allowed
 */
public final class ArrayBasedStack<T> implements StackADT<T> {

    private final ArrayList<T> elements;

    /** Creates an empty stack. */
    public ArrayBasedStack() {
        this.elements = new ArrayList<>();
    }

    /**
     * Creates an empty stack sized for {@code initialCapacity} pushes.
     *
     * @throws IllegalArgumentException if {@code initialCapacity} is negative
     */
    public ArrayBasedStack(int initialCapacity) {
        this.elements = new ArrayList<>(initialCapacity);
    }

    @Override
    public void push(T element) {
        elements.addLast(element);
    }

    @Override
    public T pop() {
        requireNotEmpty();
        return elements.removeLast();
    }

    @Override
    public T top() {
        requireNotEmpty();
        return elements.get(elements.size() - 1);
    }

    @Override
    public int size() {
        return elements.size();
    }

    @Override
    public boolean isEmpty() {
        return elements.isEmpty();
    }

    @Override
    public void clear() {
        elements.clear();
    }

    @Override
    public Iterator<T> iterator() {
        return elements.iterator();
    }

    @Override
    public String toString() {
        return elements.toString();
    }

    private void requireNotEmpty() {
        if (elements.isEmpty()) {
            throw new NoSuchElementException("Stack is empty");
        }
    }
}
