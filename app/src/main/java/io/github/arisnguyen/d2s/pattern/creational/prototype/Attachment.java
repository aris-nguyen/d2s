package io.github.arisnguyen.d2s.pattern.creational.prototype;

import java.util.Objects;

/**
 * A file attached to a template. Deliberately a mutable class (not a record) holding a mutable
 * array, so that a correct deep copy of {@link DocumentTemplate} has real work to do.
 */
public final class Attachment implements Prototype<Attachment> {

    private String fileName;
    private byte[] content;

    public Attachment(String fileName, byte[] content) {
        this.fileName = requireName(fileName);
        this.content = Objects.requireNonNull(content, "content must not be null").clone();
    }

    public String fileName() {
        return fileName;
    }

    public void rename(String newName) {
        this.fileName = requireName(newName);
    }

    /** Returns a defensive copy of the content. */
    public byte[] content() {
        return content.clone();
    }

    public void replaceContent(byte[] newContent) {
        this.content = Objects.requireNonNull(newContent, "content must not be null").clone();
    }

    @Override
    public Attachment copy() {
        return new Attachment(fileName, content);
    }

    private static String requireName(String name) {
        Objects.requireNonNull(name, "fileName must not be null");
        if (name.isBlank()) {
            throw new IllegalArgumentException("fileName must not be blank");
        }
        return name;
    }
}
