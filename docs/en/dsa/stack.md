# Stack

## 1. Real-world problem

- **Editor undo/redo:** the last edit must be reverted first, and undone edits must be replayable in the opposite order.
- **Bracket validation:** in `{ [ ( ) ] }` each closing bracket must match the most recently opened, still unclosed one.

Both only ever touch the most recent item: last in, first out.

## 2. Structure and why it fits

`ArrayBasedStack<T>` wraps the repository's [`ArrayList`](arraylist.md); the tail of the list is the top of the stack. Pushing and popping at the tail needs no shifting.

```mermaid
classDiagram
    class StackADT~T~ {
        <<interface>>
        push(T)
        pop() T
        top() T
        size() int
        isEmpty() boolean
        clear()
    }
    class ArrayBasedStack~T~ {
        -ArrayList elements
    }
    class UndoManager {
        -StackADT undoStack
        -StackADT redoStack
        +run(EditCommand)
        +undo()
        +redo()
    }
    class EditCommand {
        <<interface>>
        execute()
        undo()
        description() String
    }
    class BracketValidator {
        +validate(String) Result
        +isBalanced(String) boolean
    }
    StackADT <|.. ArrayBasedStack
    UndoManager o-- StackADT
    UndoManager ..> EditCommand
    BracketValidator ..> StackADT
    EditCommand <|.. InsertText
    EditCommand <|.. DeleteText
```

## 3. How it works

- `push` is `elements.addLast`, `pop` is `elements.removeLast`, `top` is `get(size - 1)`.
- `pop()` and `top()` on an empty stack throw `NoSuchElementException("Stack is empty")`. `null` elements are allowed.
- Iteration goes bottom to top and is fail-fast (it is the backing list's iterator).
- `new ArrayBasedStack<>(initialCapacity)` pre-sizes the backing array.

```java
StackADT<String> s = new ArrayBasedStack<>();
s.push("a"); s.push("b");
s.top();  // "b", not removed
s.pop();  // "b"
```

**Undo/redo invariant.** `UndoManager.run(cmd)` executes the command, pushes it on `undoStack` and clears `redoStack` (a new edit kills the redo branch). `undo()` peeks the top, calls `command.undo()`, and only then pops and pushes onto `redoStack`; if the command throws, the stacks are unchanged. `redo()` mirrors this. `run` records nothing if `execute()` throws.

**Bracket algorithm.** Scan left to right; push opening brackets with their index; on a closer, pop and compare. Errors report the offending index: unexpected closer on empty stack, mismatch (`"([)]"`), or unclosed opener left at the end. All other characters are ignored.

## 4. Complexity

| Operation | Cost |
|---|---|
| `push` | amortized O(1) (occasional O(n) resize) |
| `pop`, `top`, `size`, `isEmpty` | O(1) |
| `clear`, full iteration | O(n) |
| `BracketValidator.validate` | O(n) time, O(d) space (d = max nesting depth) |
| `UndoManager.undo` / `redo` | O(1) plus the command's own cost |

## 5. Use-case walkthrough

**Undo** - [`UndoManager.java`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/stack/usecase/UndoManager.java) works with any [`EditCommand`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/stack/usecase/EditCommand.java) (Command pattern). [`InsertText`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/stack/usecase/InsertText.java) and [`DeleteText`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/stack/usecase/DeleteText.java) edit a [`TextDocument`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/stack/usecase/TextDocument.java). `nextUndoDescription()` returns the label for an "Undo ..." menu item; `undo()`/`redo()` throw `IllegalStateException` when there is nothing to do.

**Brackets** - [`BracketValidator.java`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/stack/usecase/BracketValidator.java):

```java
BracketValidator.Result r = BracketValidator.validate("a[(b)}");
// r.valid() == false, r.errorIndex() is the position of '}', r.message() explains it
BracketValidator.isBalanced("{[()]}"); // true
```

A plain counter cannot tell `"([)]"` from `"([])"`; the stack can, because order matters.

Core source: [`ArrayBasedStack.java`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/stack/ArrayBasedStack.java), [`StackADT.java`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/stack/StackADT.java). The stack is also used inside [`BinarySearchTree`](binary-search-tree.md) for iterative traversals.

## 6. Pitfalls / when NOT to use

- Only the top is accessible; if you need the oldest element or random access, use a [queue](queue.md) or [list](arraylist.md).
- Unbounded growth: an undo history never shrinks on its own. Cap `undoDepth()` yourself if edits are unbounded.
- Do not push/pop while iterating the stack (fail-fast iterator).
- The stack does not make commands reversible; `EditCommand.undo()` must exactly invert `execute()`.

## 7. Run it

```bash
./gradlew test --tests ArrayBasedStackTest
./gradlew test --tests ArrayBasedStackBehaviourTest
./gradlew test --tests UndoManagerTest
./gradlew test --tests BracketValidatorTest

# demo
./gradlew classes
java -cp app/build/classes/java/main io.github.arisnguyen.d2s.dsa.stack.usecase.StackMain
```
