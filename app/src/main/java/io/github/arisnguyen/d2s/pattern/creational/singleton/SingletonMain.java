package io.github.arisnguyen.d2s.pattern.creational.singleton;

/** Demo: components share one configuration registry, one feature-flag store and one audit log. */
public final class SingletonMain {

    private SingletonMain() {
    }

    public static void main(String[] args) {
        ConfigRegistry.getInstance().put("http.timeout.ms", "2500");

        // A different component obtains the registry independently and sees the same state.
        ConfigRegistry other = ConfigRegistry.getInstance();
        System.out.println("Same instance: " + (other == ConfigRegistry.getInstance()));
        System.out.println("Timeout: " + other.getInt("http.timeout.ms", 1000));

        FeatureFlags.INSTANCE.set("new-checkout", true);
        System.out.println("new-checkout enabled: " + FeatureFlags.INSTANCE.isEnabled("new-checkout"));

        AuditLog.getInstance().record("config loaded");
        System.out.println("Audit: " + AuditLog.getInstance().entries());
    }
}
