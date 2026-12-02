# Memento

## 1. Real-world problem

A document editor needs undo/redo and named versions ("first draft", "added search"). Exposing the editor's fields so a history class can copy and restore them would break encapsulation, and letting callers edit saved versions would corrupt history.

## 2. Intent

Capture and externalise an object's internal state, without violating encapsulation, so the object can be restored to that state later.

## 3. Structure

```mermaid
classDiagram
    class Editor {
        -title String
        -content String
        -cursor int
        +snapshot(String) Memento
        +restore(Memento)
    }
    class Memento {
        <<interface>>
        +version() int
        +label() String
        +savedAt() Instant
    }
    class State {
        <<private record>>
        title, content, cursor
    }
    class History {
        -versions List
        -current int
        +commit(Memento)
        +undo() Optional
        +redo() Optional
    }
    class EditorSession {
        +commit(String) Memento
        +undo() boolean
        +redo() boolean
    }
    Editor ..> Memento : creates
    Memento <|.. State
    Editor +-- State
    History o-- Memento
    EditorSession --> Editor
    EditorSession --> History
```

| GoF role | Class |
|---|---|
| Originator | `Editor` |
| Memento | `Memento` (narrow public interface) implemented by the private record `Editor.State` |
| Caretaker | `History`, driven by `EditorSession` |

## 4. Implementation walkthrough

The key idea is the narrow/wide interface split. Outside code sees `Memento`, which exposes only metadata (`version`, `label`, `savedAt`). The state itself lives in a private nested record that only `Editor` can read:

```java
public Memento snapshot(String label) {
    return new State(nextVersion++, label, clock.instant(), title, content, cursor);
}
public void restore(Memento memento) {
    if (!(memento instanceof State state)) {
        throw new IllegalArgumentException("Foreign memento: " + memento);
    }
    title = state.title(); content = state.content(); cursor = state.cursor();
}
```

`State` is a record of immutable `String`s and ints, so a snapshot cannot be altered after the fact. A memento from anywhere else (the test uses an anonymous `Memento`) is rejected as "foreign".

`History` is a bounded linear timeline with a `current` index. `commit` discards any redo branch and drops the oldest version when `capacity` is exceeded:

```java
versions.subList(current + 1, versions.size()).clear();
versions.add(memento);
if (versions.size() > capacity) versions.remove(0);
current = versions.size() - 1;
```

`undo()` and `redo()` just move the index and return the target memento as an `Optional` (empty at either end). `EditorSession` ties the two together: its constructor commits an `"initial"` snapshot so the very first state is always reachable, and `undo`/`redo` call `editor.restore(...)`.

## 5. Usage example

From `MementoMain`:

```java
EditorSession session = new EditorSession(new Editor(), new History(5));
Editor editor = session.editor();
editor.setTitle("Release notes");
editor.insert("Version 1");
session.commit("first draft");
editor.insert(" - added search");
session.commit("added search");
editor.insert(" - WIP");        // uncommitted
session.undo();                  // back to "Version 1 - added search"
session.undo();                  // back to "Version 1"
session.redo();                  // forward again
```

Note that the uncommitted " - WIP" edit is not in any memento and is lost on the first undo; commit before you want to be able to return.

## 6. Trade-offs and pitfalls

- Memory: every snapshot copies the full state. The `History` capacity bounds this; for big documents prefer deltas (Command-based undo).
- Java has no `friend`, so encapsulation relies on a private nested type plus an `instanceof` check, not on the compiler preventing every misuse.
- Committing after an undo deletes the redo branch (covered by the `branchDiscard` test). That is standard linear-history behaviour but can surprise users.
- `History` and `Editor` are not thread-safe.
- Do NOT use it when the state is huge and changes are small, or when the object can be rebuilt cheaply from other data.
- Related: Command (reverse operations instead of saving state; they often work together), Iterator (a cursor can snapshot its position), Prototype.

## 7. Source and tests

- Source: [`memento/`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/memento/)
- Demo: [`MementoMain`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/memento/MementoMain.java)
- Test: [`MementoTest`](../../../../app/src/test/java/io/github/arisnguyen/d2s/pattern/behavioral/memento/MementoTest.java)

```bash
./gradlew test --tests MementoTest
```
