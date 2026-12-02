package io.github.arisnguyen.d2s.pattern.structural.composite;

/** Demo: pricing a nested "work from home" bundle exactly like a single product. */
public class CompositeMain {
    public static void main(String[] args) {
        CatalogItem kit = Bundle.of("Work-from-home kit", "10",
                Product.of("Laptop", "1200"),
                Product.of("Standing desk", "450"),
                Bundle.of("Cable pack", "20", Product.of("HDMI cable", "15"), Product.of("USB-C hub", "60")));

        System.out.println(kit.describe());
        System.out.println("Total: " + kit.price());
    }
}
