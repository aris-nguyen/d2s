package io.github.arisnguyen.d2s.pattern.behavioral.templatemethod;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Template Method: contact import pipeline")
class TemplateMethodTest {

    private final List<Contact> store = new ArrayList<>();

    @BeforeEach
    void clear() {
        store.clear();
    }

    @Nested
    @DisplayName("CSV source")
    class Csv {
        @Test
        @DisplayName("valid rows are normalised and loaded")
        void loadsValidRows() {
            ImportReport report = new CsvContactImporter(store::add).importFrom(
                    "name,email\nAda , ADA@Example.com\nGrace,grace@example.com\n");

            assertEquals(2, report.imported());
            assertFalse(report.hasErrors());
            assertEquals(new Contact("Ada", "ada@example.com"), store.get(0));
        }

        @Test
        @DisplayName("bad rows are reported with row numbers and do not stop the import")
        void reportsErrors() {
            ImportReport report = new CsvContactImporter(store::add).importFrom(
                    "name,email\n,a@b.com\nBob,nope\nOk,ok@b.com\n");

            assertEquals(3, report.totalRows());
            assertEquals(1, report.imported());
            assertEquals(List.of(1, 2), report.errors().stream().map(ImportReport.RowError::rowNumber).toList());
            assertEquals("name is required", report.errors().get(0).message());
            assertTrue(report.errors().get(1).message().contains("invalid email"));
        }

        @Test
        @DisplayName("an empty source aborts the import")
        void emptySource() {
            assertThrows(ImportParseException.class, () -> new CsvContactImporter(store::add).importFrom("  \n"));
        }
    }

    @Nested
    @DisplayName("JSON source")
    class Json {
        @Test
        @DisplayName("same pipeline, different parser")
        void loadsJson() {
            ImportReport report = new JsonContactImporter(store::add).importFrom(
                    "[{\"name\":\"Ada\",\"email\":\"Ada@x.io\"},{\"name\":\"\",\"email\":\"b@x.io\"}]");

            assertEquals(2, report.totalRows());
            assertEquals(1, report.imported());
            assertEquals(List.of(new Contact("Ada", "ada@x.io")), store);
            assertEquals(2, report.errors().get(0).rowNumber());
        }

        @Test
        @DisplayName("non-array JSON aborts the import")
        void malformed() {
            assertThrows(ImportParseException.class, () -> new JsonContactImporter(store::add).importFrom("{}"));
        }
    }

    @Nested
    @DisplayName("hooks and failure handling")
    class Hooks {
        @Test
        @DisplayName("subclasses can override validate and add before/after hooks")
        void customHooks() {
            List<String> calls = new ArrayList<>();
            ContactImporter importer = new CsvContactImporter(store::add) {
                @Override
                protected void beforeImport() {
                    calls.add("before");
                }

                @Override
                protected void validate(RawRecord row) {
                    super.validate(row);
                    if (!row.get("email").endsWith("@corp.com")) {
                        throw new IllegalArgumentException("only corp.com allowed");
                    }
                }

                @Override
                protected void afterImport(ImportReport report) {
                    calls.add("after:" + report.imported());
                }
            };

            ImportReport report = importer.importFrom("name,email\nA,a@corp.com\nB,b@other.com\n");

            assertEquals(List.of("before", "after:1"), calls);
            assertEquals("only corp.com allowed", report.errors().get(0).message());
        }

        @Test
        @DisplayName("a sink failure becomes a row error")
        void sinkFailure() {
            ImportReport report = new CsvContactImporter(c -> {
                throw new IllegalStateException("duplicate " + c.email());
            }).importFrom("name,email\nA,a@b.com\n");

            assertEquals(0, report.imported());
            assertEquals("duplicate a@b.com", report.errors().get(0).message());
        }

        @Test
        @DisplayName("null arguments are rejected")
        void nulls() {
            assertThrows(NullPointerException.class, () -> new CsvContactImporter(null));
            assertThrows(NullPointerException.class, () -> new CsvContactImporter(store::add).importFrom(null));
        }

        @Test
        @DisplayName("report errors are defensively copied")
        void reportImmutable() {
            ImportReport report = new ImportReport(0, 0, new ArrayList<>());
            assertThrows(UnsupportedOperationException.class, () -> report.errors().add(new ImportReport.RowError(1, "x")));
        }
    }
}
