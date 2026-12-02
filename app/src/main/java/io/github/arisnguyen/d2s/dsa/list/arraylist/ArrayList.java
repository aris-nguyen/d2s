package io.github.arisnguyen.d2s.dsa.list.arraylist;

import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Objects;

/**
 * Resizable array-backed list.
 *
 * <p>
 * <b>Problem it solves:</b> a sequence that must be read by position very
 * often (a shopping-cart line, row N of a catalog page) but changes
 * comparatively rarely. Contiguous storage gives O(1) random access and
 * excellent cache locality; the price is O(n) shifting for inserts/removals
 * away from the tail.
 *
 * <p>
 * <b>Complexity</b> (n = size):
 * <ul>
 * <li>{@code get}, {@code set}, {@code size}, {@code isEmpty}: O(1)</li>
 * <li>{@code add}/{@code addLast}: amortized O(1) (capacity grows by 1.5x)</li>
 * <li>{@code addFirst}, {@code add(index, e)}, {@code removeFirst},
 * {@code removeAt}: O(n) element shifting</li>
 * <li>{@code removeLast}: O(1)</li>
 * <li>{@code indexOf}, {@code contains}, {@code remove(Object)}: O(n)</li>
 * <li>{@code clear}: O(n) (nulls slots so elements can be collected)</li>
 * <li>{@code ensureCapacity}, {@code trimToSize}: O(n) at most</li>
 * </ul>
 *
 * <p>
 * Not thread-safe. Iterators are fail-fast.
 *
 * @param <T> element type
 */
public final class ArrayList<T> implements ArrayListADT<T> {

    private static final int DEFAULT_CAPACITY = 10;
    private static final int MAX_CAPACITY = Integer.MAX_VALUE - 8;

    private Object[] elements;
    private int size;
    private int modCount;

    /** Creates an empty list with initial capacity 10. */
    public ArrayList() {
        this(DEFAULT_CAPACITY);
    }

    /**
     * Creates an empty list.
     *
     * @param capacity initial capacity, must be &gt;= 0
     * @throws IllegalArgumentException if {@code capacity} is negative
     */
    public ArrayList(int capacity) {
        if (capacity < 0) {
            throw new IllegalArgumentException("Capacity cannot be negative: " + capacity);
        }
        this.elements = new Object[capacity];
    }

    @Override
    public int size() {
        return size;
    }

    @Override
    public boolean isEmpty() {
        return size == 0;
    }

    @Override
    public T get(int index) {
        checkElementIndex(index);
        return elementAt(index);
    }

    @Override
    public void set(int index, T element) {
        checkElementIndex(index);
        elements[index] = element;
    }

    @Override
    public void clear() {
        for (int i = 0; i < size; i++) {
            elements[i] = null;
        }
        size = 0;
        modCount++;
    }

    /** Appends {@code data}; same as {@link #addLast(Object)}. */
    public void add(T data) {
        addLast(data);
    }

    @Override
    public void addFirst(T data) {
        add(0, data);
    }

    @Override
    public void addLast(T data) {
        add(size, data);
    }

    @Override
    public void add(int index, T data) {
        if (index < 0 || index > size) {
            throw new IndexOutOfBoundsException("Index: " + index + ", size: " + size);
        }
        if (size == elements.length) {
            growTo(size + 1);
        }
        System.arraycopy(elements, index, elements, index + 1, size - index);
        elements[index] = data;
        size++;
        modCount++;
    }

    @Override
    public T removeFirst() {
        if (isEmpty()) {
            throw new NoSuchElementException("List is empty");
        }
        return removeAt(0);
    }

    @Override
    public T removeLast() {
        if (isEmpty()) {
            throw new NoSuchElementException("List is empty");
        }
        return removeAt(size - 1);
    }

    @Override
    public T removeAt(int index) {
        checkElementIndex(index);
        T removed = elementAt(index);
        System.arraycopy(elements, index + 1, elements, index, size - index - 1);
        elements[--size] = null;
        modCount++;
        return removed;
    }

    @Override
    public boolean remove(Object object) {
        int index = indexOf(object);
        if (index < 0) {
            return false;
        }
        removeAt(index);
        return true;
    }

    @Override
    public int indexOf(Object object) {
        for (int i = 0; i < size; i++) {
            if (Objects.equals(object, elements[i])) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public boolean contains(Object object) {
        return indexOf(object) >= 0;
    }

    /**
     * Guarantees room for at least {@code minCapacity} elements so a bulk load
     * triggers a single reallocation.
     *
     * @throws IllegalArgumentException if {@code minCapacity} is negative
     */
    public void ensureCapacity(int minCapacity) {
        if (minCapacity < 0) {
            throw new IllegalArgumentException("Capacity cannot be negative: " + minCapacity);
        }
        if (minCapacity > elements.length) {
            growTo(minCapacity);
        }
    }

    /** Shrinks the backing array to the current size to release unused memory. */
    public void trimToSize() {
        if (size < elements.length) {
            Object[] trimmed = new Object[size];
            System.arraycopy(elements, 0, trimmed, 0, size);
            elements = trimmed;
        }
    }

    /** Current length of the backing array (&gt;= {@link #size()}). */
    public int capacity() {
        return elements.length;
    }

    @Override
    public Iterator<T> iterator() {
        return new Iterator<>() {
            private int cursor;
            private final int expectedModCount = modCount;

            @Override
            public boolean hasNext() {
                return cursor < size;
            }

            @Override
            public T next() {
                if (modCount != expectedModCount) {
                    throw new ConcurrentModificationException("List modified during iteration");
                }
                if (!hasNext()) {
                    throw new NoSuchElementException("No more elements");
                }
                return elementAt(cursor++);
            }
        };
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < size; i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(elements[i]);
        }
        return sb.append(']').toString();
    }

    @SuppressWarnings("unchecked")
    private T elementAt(int index) {
        return (T) elements[index];
    }

    private void checkElementIndex(int index) {
        if (index < 0 || index >= size) {
            throw new IndexOutOfBoundsException("Index: " + index + ", size: " + size);
        }
    }

    private void growTo(int minCapacity) {
        if (minCapacity > MAX_CAPACITY || minCapacity < 0) {
            throw new IllegalStateException("Requested capacity exceeds maximum: " + minCapacity);
        }
        int current = elements.length;
        long preferred = Math.max((long) current + (current >> 1), 1L);
        int newCapacity = (int) Math.min(Math.max(preferred, minCapacity), MAX_CAPACITY);
        Object[] grown = new Object[newCapacity];
        System.arraycopy(elements, 0, grown, 0, size);
        elements = grown;
    }
}
