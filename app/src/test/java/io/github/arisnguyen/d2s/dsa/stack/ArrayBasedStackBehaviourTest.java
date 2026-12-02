package io.github.arisnguyen.d2s.dsa.stack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ConcurrentModificationException;
import java.util.Iterator;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("ArrayBasedStack behaviour")
class ArrayBasedStackBehaviourTest {

    @Test
    @DisplayName("clear empties the stack and allows reuse")
    void clear() {
        ArrayBasedStack<Integer> stack = new ArrayBasedStack<>(2);
        stack.push(1);
        stack.push(2);
        stack.clear();
        assertTrue(stack.isEmpty());
        stack.push(3);
        assertEquals(3, stack.top());
    }

    @Test
    @DisplayName("negative initial capacity is rejected")
    void negativeCapacity() {
        assertThrows(IllegalArgumentException.class, () -> new ArrayBasedStack<>(-1));
    }

    @Test
    @DisplayName("iterator is fail-fast")
    void failFast() {
        ArrayBasedStack<Integer> stack = new ArrayBasedStack<>();
        stack.push(1);
        stack.push(2);
        Iterator<Integer> it = stack.iterator();
        it.next();
        stack.pop();
        assertThrows(ConcurrentModificationException.class, it::next);
    }

    @Test
    @DisplayName("grows far beyond the default capacity")
    void growth() {
        ArrayBasedStack<Integer> stack = new ArrayBasedStack<>();
        for (int i = 0; i < 1000; i++) {
            stack.push(i);
        }
        assertEquals(999, stack.pop());
        assertEquals(999, stack.size());
    }
}
