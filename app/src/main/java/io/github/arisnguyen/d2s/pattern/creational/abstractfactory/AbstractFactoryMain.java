package io.github.arisnguyen.d2s.pattern.creational.abstractfactory;

/** Demo: the same archiver code runs on AWS and GCP just by changing the injected kit. */
public final class AbstractFactoryMain {

    private AbstractFactoryMain() {
    }

    public static void main(String[] args) {
        for (CloudProvider provider : CloudProvider.values()) {
            DocumentArchiver archiver = new DocumentArchiver(CloudKits.forProvider(provider), "acme-invoices", "invoice-events");
            archiver.archive("inv-1001", "Invoice total: 42.00");
            System.out.println(archiver.provider() + " -> " + archiver.read("inv-1001").orElseThrow()
                    + " | event: " + archiver.nextEvent().orElseThrow());
        }
    }
}
