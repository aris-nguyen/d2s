package io.github.arisnguyen.d2s.dsa.tree;

/**
 * Internal tree node. Package-private: callers only ever see stored elements, never the links, so the tree
 * keeps full control of its invariants.
 *
 * @param <T> element type
 */
final class Node<T> {
    T data;
    Node<T> left;
    Node<T> right;

    Node(T data) {
        this.data = data;
    }

    @Override
    public String toString() {
        return String.valueOf(data);
    }
}
