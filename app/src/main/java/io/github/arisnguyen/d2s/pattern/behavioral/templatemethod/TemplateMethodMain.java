package io.github.arisnguyen.d2s.pattern.behavioral.templatemethod;

import java.util.ArrayList;
import java.util.List;

public final class TemplateMethodMain {
    private TemplateMethodMain() {
    }

    public static void main(String[] args) {
        List<Contact> store = new ArrayList<>();

        ImportReport csv = new CsvContactImporter(store::add).importFrom("""
                name,email
                Ada Lovelace,ADA@Example.com
                ,missing-name@example.com
                Bob,not-an-email
                """);
        System.out.println("CSV: imported " + csv.imported() + "/" + csv.totalRows() + ", errors " + csv.errors());

        ImportReport json = new JsonContactImporter(store::add).importFrom(
                "[{\"name\":\"Grace\",\"email\":\"grace@example.com\"}]");
        System.out.println("JSON: imported " + json.imported() + "/" + json.totalRows());
        System.out.println("Store: " + store);
    }
}
