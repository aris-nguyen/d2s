# Template Method

## 1. Real-world problem

A CRM must import contacts from CSV files and from JSON payloads. The flow is identical: parse the input, validate each row, normalise it, store it, and report which rows failed. Only parsing differs per format. Copy-pasting the loop into each importer duplicates the error handling and invites drift.

## 2. Intent

Define the skeleton of an algorithm in a base class and let subclasses fill in specific steps without changing the algorithm's structure.

## 3. Structure

```mermaid
classDiagram
    class ContactImporter {
        <<abstract>>
        +importFrom(String) ImportReport
        #parse(String)* List~RawRecord~
        #validate(RawRecord)
        #transform(RawRecord) Contact
        #beforeImport()
        #afterImport(ImportReport)
    }
    class CsvContactImporter {
        #parse(String) List~RawRecord~
    }
    class JsonContactImporter {
        #parse(String) List~RawRecord~
    }
    class RawRecord {
        <<record>>
    }
    class Contact {
        <<record>>
    }
    class ImportReport {
        <<record>>
    }
    ContactImporter <|-- CsvContactImporter
    ContactImporter <|-- JsonContactImporter
    ContactImporter ..> RawRecord
    ContactImporter ..> Contact
    ContactImporter ..> ImportReport
```

| GoF role | Member |
|---|---|
| AbstractClass | `ContactImporter` |
| Template method | `importFrom(String)` (`public final`) |
| Primitive operation (required) | `parse(String)` (abstract) |
| Hooks (optional, with defaults) | `validate`, `transform`, `beforeImport`, `afterImport` |
| ConcreteClass | `CsvContactImporter`, `JsonContactImporter` |

```mermaid
sequenceDiagram
    participant C as Client
    participant I as ContactImporter (template)
    participant S as Subclass
    C->>I: importFrom(source)
    I->>S: beforeImport()
    I->>S: parse(source)
    loop each RawRecord
        I->>S: validate(row)
        I->>S: transform(row)
        I->>I: sink.accept(contact)
    end
    I->>S: afterImport(report)
    I-->>C: ImportReport
```

## 4. Implementation walkthrough

The template method is `final`, so subclasses cannot reorder or skip steps. It also owns the error policy: one bad row never aborts the import.

```java
public final ImportReport importFrom(String source) {
    beforeImport();
    List<RawRecord> rows = List.copyOf(parse(source));
    for (RawRecord row : rows) {
        try {
            validate(row);
            sink.accept(transform(row));
            imported++;
        } catch (IllegalArgumentException | IllegalStateException e) {
            errors.add(new ImportReport.RowError(row.rowNumber(), e.getMessage()));
        }
    }
    ...
}
```

`parse` is the single abstract step. `CsvContactImporter` reads the header line and maps each following line to a `RawRecord`; `JsonContactImporter` uses two regexes for a flat array of string-valued objects (a deliberately tiny parser, not a general JSON library). A structurally broken source throws `ImportParseException` before any row is processed.

`validate` (non-blank name, one `@` in the email) and `transform` (trim, lowercase the email) have sensible defaults, and `beforeImport` / `afterImport` are empty hooks. Subclasses override only what they need; the test overrides `validate` to allow only `corp.com` and uses the hooks to record calls. The destination is injected as a `Consumer<Contact>` sink, so a failing sink (`IllegalStateException`, such as a duplicate) is reported as a row error as well.

## 5. Usage example

From `TemplateMethodMain`:

```java
List<Contact> store = new ArrayList<>();
ImportReport csv = new CsvContactImporter(store::add).importFrom("""
        name,email
        Ada Lovelace,ADA@Example.com
        ,missing-name@example.com
        Bob,not-an-email
        """);
// imported 1/3, errors: row 2 "name is required", row 3 "invalid email: 'not-an-email'"

ImportReport json = new JsonContactImporter(store::add).importFrom(
        "[{\"name\":\"Grace\",\"email\":\"grace@example.com\"}]");
```

## 6. Trade-offs and pitfalls

- Inheritance couples subclasses to the base class: a changed hook contract can break every subclass. Keep hooks few and document their contract.
- Overriding a hook such as `validate` without calling `super.validate` silently drops the default checks; the test calls `super` first.
- Only `IllegalArgumentException` and `IllegalStateException` are turned into row errors; other exceptions abort the import, which is a deliberate line between bad data and bugs.
- Row numbers are 1-based data rows, not physical line numbers (the CSV header is not counted).
- Do NOT use it when variation is better expressed by composition (pass a `Parser` object), or when there is just one implementation.
- Related: Strategy (composition instead of inheritance), Factory Method (`parse` is a kind of factory step), Hook methods.

## 7. Source and tests

- Source: [`templatemethod/`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/templatemethod/)
- Demo: [`TemplateMethodMain`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/templatemethod/TemplateMethodMain.java)
- Test: [`TemplateMethodTest`](../../../../app/src/test/java/io/github/arisnguyen/d2s/pattern/behavioral/templatemethod/TemplateMethodTest.java)

```bash
./gradlew test --tests TemplateMethodTest
```
