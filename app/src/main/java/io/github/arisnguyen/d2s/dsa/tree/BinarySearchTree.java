package io.github.arisnguyen.d2s.dsa.tree;

import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;

import io.github.arisnguyen.d2s.dsa.list.arraylist.ArrayList;
import io.github.arisnguyen.d2s.dsa.queue.LinkedListQueue;
import io.github.arisnguyen.d2s.dsa.queue.QueueADT;
import io.github.arisnguyen.d2s.dsa.stack.ArrayBasedStack;
import io.github.arisnguyen.d2s.dsa.stack.StackADT;

/**
 * Unbalanced binary search tree: every node's left subtree holds smaller elements and its right subtree larger
 * ones, so an in-order walk yields the elements in ascending order.
 * <p>
 * Problem it solves: an always-sorted collection with cheap updates that can answer ordered queries:
 * nearest neighbours ({@link #floor}, {@link #ceiling}, {@link #lower}, {@link #higher}), interval queries
 * ({@link #range}) and top-N ({@link #largest}, via reverse in-order traversal) without sorting on every read.
 * <p>
 * All operations are iterative, so even a degenerate (sorted-insertion) tree of millions of nodes cannot
 * overflow the call stack. The tree is <em>not</em> self-balancing: height is O(log n) for random insertion
 * order but O(n) for sorted input.
 * <p>
 * Complexity (h = height, k = result size): {@code add/remove/contains/floor/ceiling/lower/higher/findMin/
 * findMax} O(h); {@code range} O(h + k); {@code largest(n)} O(h + n); {@code height} and full traversal O(n).
 *
 * @param <T> element type
 */
public final class BinarySearchTree<T extends Comparable<T>> implements TreeADT<T> {

    private Node<T> root;
    private int size;
    private int modificationCount;

    public BinarySearchTree() {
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
    public void clear() {
        root = null;
        size = 0;
        modificationCount++;
    }

    @Override
    public int height() {
        if (root == null) {
            return 0;
        }
        QueueADT<Node<T>> level = new LinkedListQueue<>();
        level.enQueue(root);
        int height = 0;
        while (!level.isEmpty()) {
            height++;
            for (int remaining = level.size(); remaining > 0; remaining--) {
                Node<T> node = level.deQueue();
                if (node.left != null) {
                    level.enQueue(node.left);
                }
                if (node.right != null) {
                    level.enQueue(node.right);
                }
            }
        }
        return height;
    }

    @Override
    public boolean contains(T element) {
        Objects.requireNonNull(element, "element must not be null");
        Node<T> curr = root;
        while (curr != null) {
            int cmp = element.compareTo(curr.data);
            if (cmp == 0) {
                return true;
            }
            curr = cmp < 0 ? curr.left : curr.right;
        }
        return false;
    }

    @Override
    public boolean add(T element) {
        Objects.requireNonNull(element, "element must not be null");
        if (root == null) {
            root = new Node<>(element);
        } else {
            Node<T> curr = root;
            while (true) {
                int cmp = element.compareTo(curr.data);
                if (cmp == 0) {
                    return false;
                }
                Node<T> next = cmp < 0 ? curr.left : curr.right;
                if (next == null) {
                    if (cmp < 0) {
                        curr.left = new Node<>(element);
                    } else {
                        curr.right = new Node<>(element);
                    }
                    break;
                }
                curr = next;
            }
        }
        size++;
        modificationCount++;
        return true;
    }

    @Override
    public boolean remove(T element) {
        Objects.requireNonNull(element, "element must not be null");
        Node<T> parent = null;
        Node<T> curr = root;
        while (curr != null) {
            int cmp = element.compareTo(curr.data);
            if (cmp == 0) {
                break;
            }
            parent = curr;
            curr = cmp < 0 ? curr.left : curr.right;
        }
        if (curr == null) {
            return false;
        }

        if (curr.left != null && curr.right != null) {
            // Replace the payload with the in-order successor, then unlink the successor (it has no left child).
            Node<T> successorParent = curr;
            Node<T> successor = curr.right;
            while (successor.left != null) {
                successorParent = successor;
                successor = successor.left;
            }
            curr.data = successor.data;
            replaceChild(successorParent, successor, successor.right);
        } else {
            replaceChild(parent, curr, curr.left != null ? curr.left : curr.right);
        }
        size--;
        modificationCount++;
        return true;
    }

    /** Re-links {@code parent} (or the root when null) from {@code oldChild} to {@code newChild}. */
    private void replaceChild(Node<T> parent, Node<T> oldChild, Node<T> newChild) {
        if (parent == null) {
            root = newChild;
        } else if (parent.left == oldChild) {
            parent.left = newChild;
        } else {
            parent.right = newChild;
        }
    }

    /** @throws NoSuchElementException when the tree is empty */
    public T findMin() {
        if (isEmpty()) {
            throw new NoSuchElementException("Tree is empty");
        }
        Node<T> curr = root;
        while (curr.left != null) {
            curr = curr.left;
        }
        return curr.data;
    }

    /** @throws NoSuchElementException when the tree is empty */
    public T findMax() {
        if (isEmpty()) {
            throw new NoSuchElementException("Tree is empty");
        }
        Node<T> curr = root;
        while (curr.right != null) {
            curr = curr.right;
        }
        return curr.data;
    }

    @Override
    public Optional<T> floor(T element) {
        Objects.requireNonNull(element, "element must not be null");
        Node<T> best = null;
        Node<T> curr = root;
        while (curr != null) {
            int cmp = element.compareTo(curr.data);
            if (cmp == 0) {
                return Optional.of(curr.data);
            }
            if (cmp < 0) {
                curr = curr.left;
            } else {
                best = curr;
                curr = curr.right;
            }
        }
        return best == null ? Optional.empty() : Optional.of(best.data);
    }

    @Override
    public Optional<T> ceiling(T element) {
        Objects.requireNonNull(element, "element must not be null");
        Node<T> best = null;
        Node<T> curr = root;
        while (curr != null) {
            int cmp = element.compareTo(curr.data);
            if (cmp == 0) {
                return Optional.of(curr.data);
            }
            if (cmp > 0) {
                curr = curr.right;
            } else {
                best = curr;
                curr = curr.left;
            }
        }
        return best == null ? Optional.empty() : Optional.of(best.data);
    }

    @Override
    public Optional<T> lower(T element) {
        Objects.requireNonNull(element, "element must not be null");
        Node<T> best = null;
        Node<T> curr = root;
        while (curr != null) {
            if (element.compareTo(curr.data) > 0) {
                best = curr;
                curr = curr.right;
            } else {
                curr = curr.left;
            }
        }
        return best == null ? Optional.empty() : Optional.of(best.data);
    }

    @Override
    public Optional<T> higher(T element) {
        Objects.requireNonNull(element, "element must not be null");
        Node<T> best = null;
        Node<T> curr = root;
        while (curr != null) {
            if (element.compareTo(curr.data) < 0) {
                best = curr;
                curr = curr.left;
            } else {
                curr = curr.right;
            }
        }
        return best == null ? Optional.empty() : Optional.of(best.data);
    }

    @Override
    public ArrayList<T> range(T from, T to) {
        Objects.requireNonNull(from, "from must not be null");
        Objects.requireNonNull(to, "to must not be null");
        if (from.compareTo(to) > 0) {
            throw new IllegalArgumentException("from (" + from + ") must not be greater than to (" + to + ")");
        }

        ArrayList<T> result = new ArrayList<>();
        StackADT<Node<T>> stack = new ArrayBasedStack<>();
        Node<T> curr = root;
        while (curr != null || !stack.isEmpty()) {
            while (curr != null) {
                if (from.compareTo(curr.data) <= 0) {
                    stack.push(curr);
                    curr = curr.left;
                } else {
                    // curr and its whole left subtree are below the range
                    curr = curr.right;
                }
            }
            if (stack.isEmpty()) {
                break;
            }
            Node<T> node = stack.pop();
            if (node.data.compareTo(to) > 0) {
                break;
            }
            result.add(node.data);
            curr = node.right;
        }
        return result;
    }

    @Override
    public ArrayList<T> largest(int n) {
        if (n < 0) {
            throw new IllegalArgumentException("n must not be negative but was " + n);
        }
        ArrayList<T> result = new ArrayList<>();
        Iterator<T> descending = traverse(TreeTraversalOrder.REVERSE_IN_ORDER);
        while (result.size() < n && descending.hasNext()) {
            result.add(descending.next());
        }
        return result;
    }

    @Override
    public Iterator<T> traverse(TreeTraversalOrder order) {
        Objects.requireNonNull(order, "order must not be null");
        return switch (order) {
            case PRE_ORDER -> new PreOrderIterator();
            case IN_ORDER -> new InOrderIterator(false);
            case REVERSE_IN_ORDER -> new InOrderIterator(true);
            case POST_ORDER -> new PostOrderIterator();
            case LEVEL_ORDER -> new LevelOrderIterator();
        };
    }

    @Override
    public Iterator<T> iterator() {
        return traverse(TreeTraversalOrder.IN_ORDER);
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("[");
        Iterator<T> iterator = iterator();
        while (iterator.hasNext()) {
            sb.append(iterator.next());
            if (iterator.hasNext()) {
                sb.append(", ");
            }
        }
        return sb.append("]").toString();
    }

    private void checkConcurrentModification(int expectedModCount) {
        if (modificationCount != expectedModCount) {
            throw new ConcurrentModificationException("Tree was modified during iteration");
        }
    }

    private class PreOrderIterator implements Iterator<T> {
        private final int expectedModCount = modificationCount;
        private final StackADT<Node<T>> stack = new ArrayBasedStack<>();

        PreOrderIterator() {
            if (root != null) {
                stack.push(root);
            }
        }

        @Override
        public boolean hasNext() {
            checkConcurrentModification(expectedModCount);
            return !stack.isEmpty();
        }

        @Override
        public T next() {
            if (!hasNext()) {
                throw new NoSuchElementException("No more elements in traversal");
            }
            Node<T> node = stack.pop();
            if (node.right != null) {
                stack.push(node.right);
            }
            if (node.left != null) {
                stack.push(node.left);
            }
            return node.data;
        }
    }

    /** In-order walk; {@code descending} mirrors it to visit the largest element first. */
    private class InOrderIterator implements Iterator<T> {
        private final int expectedModCount = modificationCount;
        private final StackADT<Node<T>> stack = new ArrayBasedStack<>();
        private final boolean descending;
        private Node<T> curr = root;

        InOrderIterator(boolean descending) {
            this.descending = descending;
        }

        @Override
        public boolean hasNext() {
            checkConcurrentModification(expectedModCount);
            return curr != null || !stack.isEmpty();
        }

        @Override
        public T next() {
            if (!hasNext()) {
                throw new NoSuchElementException("No more elements in traversal");
            }
            while (curr != null) {
                stack.push(curr);
                curr = descending ? curr.right : curr.left;
            }
            Node<T> node = stack.pop();
            curr = descending ? node.left : node.right;
            return node.data;
        }
    }

    private class PostOrderIterator implements Iterator<T> {
        private final int expectedModCount = modificationCount;
        private final StackADT<Node<T>> output = new ArrayBasedStack<>();

        PostOrderIterator() {
            StackADT<Node<T>> pending = new ArrayBasedStack<>();
            if (root != null) {
                pending.push(root);
                while (!pending.isEmpty()) {
                    Node<T> node = pending.pop();
                    output.push(node);
                    if (node.left != null) {
                        pending.push(node.left);
                    }
                    if (node.right != null) {
                        pending.push(node.right);
                    }
                }
            }
        }

        @Override
        public boolean hasNext() {
            checkConcurrentModification(expectedModCount);
            return !output.isEmpty();
        }

        @Override
        public T next() {
            if (!hasNext()) {
                throw new NoSuchElementException("No more elements in traversal");
            }
            return output.pop().data;
        }
    }

    private class LevelOrderIterator implements Iterator<T> {
        private final int expectedModCount = modificationCount;
        private final QueueADT<Node<T>> queue = new LinkedListQueue<>();

        LevelOrderIterator() {
            if (root != null) {
                queue.enQueue(root);
            }
        }

        @Override
        public boolean hasNext() {
            checkConcurrentModification(expectedModCount);
            return !queue.isEmpty();
        }

        @Override
        public T next() {
            if (!hasNext()) {
                throw new NoSuchElementException("No more elements in traversal");
            }
            Node<T> curr = queue.deQueue();
            if (curr.left != null) {
                queue.enQueue(curr.left);
            }
            if (curr.right != null) {
                queue.enQueue(curr.right);
            }
            return curr.data;
        }
    }
}
