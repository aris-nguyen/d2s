package io.github.arisnguyen.d2s.dsa.stack.usecase;

/** Demo: an editor session with undo/redo, then bracket validation of snippets. */
public final class StackMain {

    private StackMain() {
    }

    public static void main(String[] args) {
        TextDocument document = new TextDocument();
        UndoManager editor = new UndoManager();

        editor.run(new InsertText(document, 0, "Hello world"));
        editor.run(new InsertText(document, 5, ","));
        editor.run(new DeleteText(document, 7, 5));
        System.out.println("Text: " + document);

        editor.undo();
        System.out.println("Undo delete: " + document);
        editor.undo();
        System.out.println("Undo again: " + document);
        editor.redo();
        System.out.println("Redo: " + document + ", next undo: " + editor.nextUndoDescription());

        editor.run(new InsertText(document, document.length(), "!"));
        System.out.println("New edit cleared redo history: canRedo=" + editor.canRedo());

        String[] snippets = { "if (a[0] > {1}) { run(); }", "foo(bar[1)]", "{ [ ( ) ] ", "x + y)" };
        for (String snippet : snippets) {
            System.out.println("\"" + snippet + "\" -> " + BracketValidator.validate(snippet).message());
        }
    }
}
