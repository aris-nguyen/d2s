package io.github.arisnguyen.d2s.dsa.list.linkedlist.doubly.usecase;

/** Demo: browse, go back, take a different branch and watch forward history vanish. */
public final class BrowserHistoryMain {

    private BrowserHistoryMain() {
    }

    public static void main(String[] args) {
        BrowserHistory browser = new BrowserHistory(50, new HistoryEntry("https://example.com", "Home"));
        browser.visit(new HistoryEntry("https://example.com/shop", "Shop"));
        browser.visit(new HistoryEntry("https://example.com/shop/shoes", "Shoes"));
        System.out.println("On: " + browser.current().title());

        browser.back();
        browser.back();
        System.out.println("Back twice: " + browser.current().title() + ", can go forward: " + browser.canGoForward());

        browser.forward();
        System.out.println("Forward once: " + browser.current().title());

        browser.visit(new HistoryEntry("https://example.com/blog", "Blog"));
        System.out.println("Visited Blog; can go forward: " + browser.canGoForward() + ", pages kept: " + browser.size());
        System.out.println("Back: " + browser.back().orElseThrow().title());
    }
}
