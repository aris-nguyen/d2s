package io.github.arisnguyen.d2s.dsa.list.arraylist.usecase;

/** Demo: a customer fills a cart, edits it and browses it page by page. */
public final class ShoppingCartMain {

    private ShoppingCartMain() {
    }

    public static void main(String[] args) {
        ShoppingCart cart = new ShoppingCart();
        cart.addItem(new CartItem("KB-01", "Mechanical keyboard", 8_999, 1));
        cart.addItem(new CartItem("MS-02", "Wireless mouse", 2_499, 1));
        cart.addItem(new CartItem("CB-03", "USB-C cable", 799, 2));
        cart.addItem(new CartItem("MN-04", "27in monitor", 24_900, 1));
        cart.addItem(new CartItem("CB-03", "USB-C cable", 799, 1)); // merges into the existing line
        cart.addItem(new CartItem("HD-05", "USB hub", 1_999, 1));

        System.out.println("Lines: " + cart.lineCount() + ", units: " + cart.unitCount());
        System.out.println("Total: " + money(cart.totalCents()));

        cart.updateQuantity("MS-02", 2);
        cart.removeItem("HD-05");
        System.out.println("After edits, total: " + money(cart.totalCents()));

        int pageSize = 2;
        Page<CartItem> page = cart.page(0, pageSize);
        while (true) {
            System.out.println("Page " + (page.pageNumber() + 1) + "/" + page.totalPages());
            for (CartItem line : page.items()) {
                System.out.println("  " + line.name() + " x" + line.quantity() + " = " + money(line.lineTotalCents()));
            }
            if (!page.hasNext()) {
                break;
            }
            page = cart.page(page.pageNumber() + 1, pageSize);
        }
    }

    private static String money(long cents) {
        return String.format("$%d.%02d", cents / 100, cents % 100);
    }
}
