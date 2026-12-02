package io.github.arisnguyen.d2s.pattern.behavioral.templatemethod;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Parses CSV with a header line. Deliberately minimal: comma separator, no
 * quoting or escaping, blank lines skipped.
 */
public class CsvContactImporter extends ContactImporter {

    public CsvContactImporter(Consumer<Contact> sink) {
        super(sink);
    }

    @Override
    protected List<RawRecord> parse(String source) {
        List<String> lines = source.lines().filter(l -> !l.isBlank()).toList();
        if (lines.isEmpty()) {
            throw new ImportParseException("CSV is empty: header line required");
        }
        String[] header = lines.get(0).split(",", -1);
        for (int i = 0; i < header.length; i++) {
            header[i] = header[i].trim().toLowerCase();
        }
        List<RawRecord> rows = new ArrayList<>();
        for (int i = 1; i < lines.size(); i++) {
            String[] cells = lines.get(i).split(",", -1);
            Map<String, String> fields = new LinkedHashMap<>();
            for (int c = 0; c < header.length && c < cells.length; c++) {
                fields.put(header[c], cells[c]);
            }
            rows.add(new RawRecord(i, fields));
        }
        return rows;
    }
}
