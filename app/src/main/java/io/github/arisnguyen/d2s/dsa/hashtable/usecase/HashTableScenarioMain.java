package io.github.arisnguyen.d2s.dsa.hashtable.usecase;

import java.time.Clock;
import java.util.concurrent.atomic.AtomicInteger;

/** Runnable walk-through of the hash table use cases: sessions, word frequencies and SKU inventory. */
public final class HashTableScenarioMain {
    private HashTableScenarioMain() {
    }

    public static void main(String[] args) {
        sessions();
        wordFrequencies();
        inventory();
    }

    private static void sessions() {
        System.out.println("== Session store ==");
        AtomicInteger sequence = new AtomicInteger();
        SessionStore store = new SessionStore(() -> "sess-" + sequence.incrementAndGet(), Clock.systemUTC());

        Session phone = store.open("alice");
        store.open("alice");
        Session laptop = store.open("bob");
        System.out.println("active: " + store.activeCount());
        System.out.println("lookup " + laptop.id() + " -> " + store.find(laptop.id()).map(Session::userId).orElse("?"));
        System.out.println("alice logs out everywhere: " + store.closeAllFor("alice") + " closed");
        System.out.println("phone session still valid? " + store.find(phone.id()).isPresent());
    }

    private static void wordFrequencies() {
        System.out.println("== Word frequencies ==");
        WordFrequencyCounter counter = new WordFrequencyCounter();
        counter.add("To be, or not to be, that is the question.");
        counter.add("Whether 'tis nobler in the mind to suffer");
        System.out.println(counter.totalWords() + " words, " + counter.distinctWords() + " distinct");
        counter.top(3).forEach(w -> System.out.println(w.word() + " x" + w.count()));
    }

    private static void inventory() {
        System.out.println("== SKU inventory ==");
        SkuInventoryIndex index = new SkuInventoryIndex();
        Sku keyboard = new Sku("KEY-0001");
        Sku mouse = new Sku("MOU-0002");
        index.register(keyboard, "Mechanical keyboard", 12);
        index.register(mouse, "Wireless mouse", 3);

        index.reserve(keyboard, 5);
        index.receive(mouse, 10);
        try {
            index.reserve(mouse, 50);
        } catch (InsufficientStockException e) {
            System.out.println("rejected: " + e.getMessage());
        }
        System.out.println("keyboard: " + index.lookup(keyboard).orElseThrow());
        System.out.println("low stock (<=7): " + index.lowStock(7).size());
    }
}
