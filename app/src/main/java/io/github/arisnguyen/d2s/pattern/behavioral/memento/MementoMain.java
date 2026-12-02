package io.github.arisnguyen.d2s.pattern.behavioral.memento;

/** Demo: a document editor with versioned, bounded history. */
public class MementoMain {

    public static void main(String[] args) {
        EditorSession session = new EditorSession(new Editor(), new History(5));
        Editor editor = session.editor();

        editor.setTitle("Release notes");
        editor.insert("Version 1");
        session.commit("first draft");

        editor.insert(" - added search");
        session.commit("added search");

        editor.insert(" - WIP");
        System.out.println("Current: " + editor.content());

        session.undo();
        System.out.println("Undo: " + editor.content());
        session.undo();
        System.out.println("Undo: " + editor.content());
        session.redo();
        System.out.println("Redo: " + editor.content());

        session.versions().forEach(v -> System.out.println("v" + v.version() + " " + v.label()));
    }
}
