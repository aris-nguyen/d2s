package io.github.arisnguyen.d2s.dsa.tree.usecase;

/** Runnable walk-through of the search tree use cases: price-range search and a game leaderboard. */
public final class TreeScenarioMain {
    private TreeScenarioMain() {
    }

    public static void main(String[] args) {
        catalog();
        leaderboard();
    }

    private static void catalog() {
        System.out.println("== Product catalog ==");
        ProductCatalog catalog = new ProductCatalog();
        catalog.add(new Product("P-100", "USB cable", 899));
        catalog.add(new Product("P-200", "Keyboard", 4_999));
        catalog.add(new Product("P-300", "Monitor", 19_999));
        catalog.add(new Product("P-400", "Headset", 4_999));
        catalog.add(new Product("P-500", "Webcam", 7_999));

        System.out.println("between 40.00 and 100.00:");
        catalog.searchByPrice(4_000, 10_000).forEach(p -> System.out.println("  " + p));
        System.out.println("best for 60.00: " + catalog.bestWithinBudget(6_000).orElse(null));
        System.out.println("cheapest from 100.00: " + catalog.cheapestAtLeast(10_000).orElse(null));
    }

    private static void leaderboard() {
        System.out.println("== Leaderboard ==");
        Leaderboard board = new Leaderboard();
        board.submit("zoe", 1_200);
        board.submit("li", 3_400);
        board.submit("max", 3_400);
        board.submit("ana", 2_000);
        board.submit("zoe", 5_000);

        int place = 1;
        for (ScoreEntry entry : board.top(3))
            System.out.println(place++ + ". " + entry.player() + " " + entry.score());
        System.out.println("ana is rank " + board.rankOf("ana").orElse(-1));
    }
}
