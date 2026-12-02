package io.github.arisnguyen.d2s.dsa.tree;

/** Visiting order of a tree traversal. */
public enum TreeTraversalOrder {
    PRE_ORDER,
    /** Ascending order for a search tree. */
    IN_ORDER,
    /** Descending order for a search tree (right, node, left). */
    REVERSE_IN_ORDER,
    POST_ORDER,
    LEVEL_ORDER
}
