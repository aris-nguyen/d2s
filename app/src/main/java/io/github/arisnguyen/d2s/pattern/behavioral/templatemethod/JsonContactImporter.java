package io.github.arisnguyen.d2s.pattern.behavioral.templatemethod;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses a JSON array of flat objects with string values, for example
 * {@code [{"name":"Ada","email":"ada@x.io"}]}. Hand-rolled to keep the demo
 * dependency free; use a real JSON library in production.
 */
public final class JsonContactImporter extends ContactImporter {
    private static final Pattern OBJECT = Pattern.compile("\\{([^{}]*)}");
    private static final Pattern PAIR = Pattern.compile("\"([^\"]+)\"\\s*:\\s*\"([^\"]*)\"");

    public JsonContactImporter(Consumer<Contact> sink) {
        super(sink);
    }

    @Override
    protected List<RawRecord> parse(String source) {
        String text = source.trim();
        if (!text.startsWith("[") || !text.endsWith("]")) {
            throw new ImportParseException("JSON must be an array of objects");
        }
        List<RawRecord> rows = new ArrayList<>();
        Matcher objects = OBJECT.matcher(text);
        while (objects.find()) {
            Map<String, String> fields = new LinkedHashMap<>();
            Matcher pairs = PAIR.matcher(objects.group(1));
            while (pairs.find()) {
                fields.put(pairs.group(1).toLowerCase(), pairs.group(2));
            }
            rows.add(new RawRecord(rows.size() + 1, fields));
        }
        return rows;
    }
}
