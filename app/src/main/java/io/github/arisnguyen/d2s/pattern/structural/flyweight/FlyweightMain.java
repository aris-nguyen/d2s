package io.github.arisnguyen.d2s.pattern.structural.flyweight;

/** Demo: 10,000 markers share just two style instances. */
public class FlyweightMain {
    public static void main(String[] args) {
        var factory = new MarkerStyleFactory();
        var layer = new MapLayer(factory);

        for (int i = 0; i < 10_000; i++) {
            boolean cafe = i % 2 == 0;
            layer.add(10 + i * 0.0001, 106 + i * 0.0001, "POI " + i,
                    cafe ? "cafe" : "atm", cafe ? "#8B4513" : "#1E90FF", 24);
        }

        System.out.println("Markers: " + layer.markers().size());
        System.out.println("Style instances: " + layer.distinctStyleInstances());
        System.out.printf("Reuse ratio: %.4f%n", factory.reuseRatio());
    }
}
